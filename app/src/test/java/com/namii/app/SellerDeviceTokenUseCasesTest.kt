package com.namii.app

import com.namii.app.core.network.ConnectivityMonitor
import com.namii.app.core.network.ObserveConnectivityUseCase
import com.namii.app.core.notifications.data.PendingNotificationNavigation
import com.namii.app.core.notifications.domain.model.NotificationDestination
import com.namii.app.core.notifications.domain.model.PendingNotificationAction
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.core.notifications.domain.usecases.ConsumePendingNotificationUseCase
import com.namii.app.core.notifications.domain.usecases.ObservePendingNotificationUseCase
import com.namii.app.core.notifications.domain.usecases.RegisterSellerDeviceUseCase
import com.namii.app.core.notifications.domain.usecases.SyncSellerDeviceTokenUseCase
import com.namii.app.core.notifications.domain.usecases.UnregisterSellerDeviceUseCase
import com.namii.app.core.navigation.MainAppViewModel
import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.AuthUser
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import com.namii.app.features.auth.domain.usecases.LogoutSellerUseCase
import com.namii.app.features.auth.domain.usecases.ObserveSessionExpiredUseCase
import com.namii.app.features.auth.domain.usecases.ObserveSessionUseCase
import com.namii.app.features.client.establishments.domain.entities.Establishment
import com.namii.app.features.client.favorites.domain.repositories.FavoritesRepository
import com.namii.app.features.client.favorites.domain.usecases.ClearFavoritesCacheUseCase
import com.namii.app.features.client.favorites.domain.usecases.GetFavoritesUseCase
import com.namii.app.features.client.favorites.domain.usecases.ObserveFavoriteIdsUseCase
import com.namii.app.features.client.favorites.domain.usecases.ToggleFavoriteUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SellerDeviceTokenUseCasesTest {

    private class FakeAuthRepository(initial: AuthSession? = null) : AuthRepository {
        override val sessionFlow = MutableStateFlow(initial)
        override val sessionExpiredFlow = MutableSharedFlow<Unit>()
        val events = mutableListOf<String>()

        override suspend fun loginClient(email: String, password: String): Result<AuthSession> =
            error("Not used")

        override suspend fun registerClient(
            name: String,
            email: String,
            password: String,
            confirmPassword: String
        ): Result<AuthSession> = error("Not used")

        override suspend fun loginSeller(email: String, password: String): Result<AuthSession> =
            error("Not used")

        override suspend fun registerSeller(
            name: String,
            email: String,
            password: String,
            confirmPassword: String
        ): Result<AuthSession> = error("Not used")

        override fun logout() {
            events += "logout"
            sessionFlow.value = null
        }
    }

    private class FakePushTokenProvider(var token: String? = "fcm_valid_token_1234567890") : PushTokenProvider {
        var calls = 0
        override suspend fun getCurrentToken(): String? {
            calls++
            return token
        }
    }

    private class FakeDeviceTokenRepository(
        private val authRepository: FakeAuthRepository? = null
    ) : DeviceTokenRepository {
        val registered = mutableListOf<Pair<String, String>>()
        val unregistered = mutableListOf<Pair<String, String>>()
        var failUnregister = false
        var unregisterDelayMs = 0L
        var sessionWasPresentDuringUnregister = false

        override suspend fun registerToken(token: String, platform: String): Result<Unit> {
            registered += token to platform
            return Result.success(Unit)
        }

        override suspend fun unregisterToken(jwtToken: String, fcmToken: String): Result<Unit> {
            sessionWasPresentDuringUnregister = authRepository?.sessionFlow?.value != null
            authRepository?.events?.add("unregister:$jwtToken:$fcmToken")
            if (unregisterDelayMs > 0L) {
                delay(unregisterDelayMs)
            }
            if (failUnregister) {
                return Result.failure(Exception("Error de red"))
            }
            unregistered += jwtToken to fcmToken
            return Result.success(Unit)
        }
    }

    private class FakeFavoritesRepository : FavoritesRepository {
        override val favoriteIdsFlow: StateFlow<Set<Int>> = MutableStateFlow(emptySet())
        override suspend fun getFavorites(): Result<List<Establishment>> = Result.success(emptyList())
        override suspend fun toggleFavorite(establishmentId: Int): Result<Boolean> = Result.success(true)
        override fun clearLocalCache() = Unit
    }

    private class FakeConnectivityMonitor : ConnectivityMonitor {
        override val isOnline: Flow<Boolean> = flowOf(true)
    }

    private val sellerSession = AuthSession(
        token = "jwt_seller_abc",
        user = AuthUser(id = 7, name = "Vendedor", email = "v@namii.com", role = UserRole.VENDEDOR)
    )

    private val clientSession = AuthSession(
        token = "jwt_client_xyz",
        user = AuthUser(id = 3, name = "Cliente", email = "c@namii.com", role = UserRole.CLIENTE)
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun sellerSessionWithTokenRegistersDeviceOnce() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider("fcm_token_seller_001")
        val deviceRepo = FakeDeviceTokenRepository()
        val useCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(listOf("fcm_token_seller_001" to "ANDROID"), deviceRepo.registered)
    }

    @Test
    fun clientOrGuestSessionNeverCallsDeviceEndpoint() = runTest {
        val tokenProvider = FakePushTokenProvider("fcm_token_001")
        val deviceRepo = FakeDeviceTokenRepository()

        val clientAuth = FakeAuthRepository(clientSession)
        RegisterSellerDeviceUseCase(clientAuth, tokenProvider, deviceRepo)()
        SyncSellerDeviceTokenUseCase(clientAuth, deviceRepo)("fcm_renewed_002")

        val guestAuth = FakeAuthRepository(null)
        RegisterSellerDeviceUseCase(guestAuth, tokenProvider, deviceRepo)()
        SyncSellerDeviceTokenUseCase(guestAuth, deviceRepo)("fcm_renewed_003")

        assertTrue(deviceRepo.registered.isEmpty())
        assertEquals(0, tokenProvider.calls)
    }

    @Test
    fun nullTokenWhenFirebaseNotConfiguredDoesNotCallApiOrFail() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider(null)
        val deviceRepo = FakeDeviceTokenRepository()
        val useCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(1, tokenProvider.calls)
        assertTrue(deviceRepo.registered.isEmpty())
    }

    @Test
    fun logoutUnregistersWithExplicitJwtBeforeClearingSession() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider("fcm_active_999")
        val deviceRepo = FakeDeviceTokenRepository(authRepo)
        val unregisterUseCase = UnregisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo)
        val logoutSellerUseCase = LogoutSellerUseCase(authRepo, unregisterUseCase)

        logoutSellerUseCase()

        assertTrue(deviceRepo.sessionWasPresentDuringUnregister)
        assertEquals(
            listOf("unregister:jwt_seller_abc:fcm_active_999", "logout"),
            authRepo.events
        )
        assertNull(authRepo.sessionFlow.value)
    }

    @Test
    fun logoutStillClearsLocalSessionWhenDeleteFailsOrTimesOut() = runTest {
        val authRepoFail = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider("fcm_active_999")
        val failingDeviceRepo = FakeDeviceTokenRepository(authRepoFail).apply {
            failUnregister = true
        }
        LogoutSellerUseCase(
            authRepoFail,
            UnregisterSellerDeviceUseCase(authRepoFail, tokenProvider, failingDeviceRepo)
        )()
        assertNull(authRepoFail.sessionFlow.value)

        val authRepoSlow = FakeAuthRepository(sellerSession)
        val slowDeviceRepo = FakeDeviceTokenRepository(authRepoSlow).apply {
            unregisterDelayMs = 10_000L
        }
        LogoutSellerUseCase(
            authRepoSlow,
            UnregisterSellerDeviceUseCase(authRepoSlow, tokenProvider, slowDeviceRepo)
        )(timeoutMs = 100L)
        assertNull(authRepoSlow.sessionFlow.value)
    }

    @Test
    fun pendingDestinationRulesHandleSellerGuestAndClientInMainAppViewModel() = runTest {
        val authRepo = FakeAuthRepository(null)
        val tokenProvider = FakePushTokenProvider("fcm_vm_token")
        val deviceRepo = FakeDeviceTokenRepository()
        val pendingNav = PendingNotificationNavigation()
        val favRepo = FakeFavoritesRepository()

        val vm = MainAppViewModel(
            observeSessionUseCase = ObserveSessionUseCase(authRepo),
            observeSessionExpiredUseCase = ObserveSessionExpiredUseCase(authRepo),
            observeConnectivityUseCase = ObserveConnectivityUseCase(FakeConnectivityMonitor()),
            getFavoritesUseCase = GetFavoritesUseCase(favRepo),
            observeFavoriteIdsUseCase = ObserveFavoriteIdsUseCase(favRepo),
            toggleFavoriteUseCase = ToggleFavoriteUseCase(favRepo),
            clearFavoritesCacheUseCase = ClearFavoritesCacheUseCase(favRepo),
            registerSellerDeviceUseCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo),
            observePendingNotificationUseCase = ObservePendingNotificationUseCase(pendingNav),
            consumePendingNotificationUseCase = ConsumePendingNotificationUseCase(pendingNav)
        )

        val destination = NotificationDestination.ContactMessages(establishmentId = 9, messageId = 41)
        pendingNav.submit(destination)

        // Sin sesión: requiere login de vendedor y conserva el destino pendiente
        assertEquals(PendingNotificationAction.RequireSellerLogin, vm.pendingNotificationAction.value)
        assertEquals(destination, pendingNav.pendingDestination.value)

        // Al iniciar sesión como VENDEDOR: registra token y resuelve navegación a mensajes
        authRepo.sessionFlow.value = sellerSession
        assertEquals(listOf("fcm_vm_token" to "ANDROID"), deviceRepo.registered)
        assertEquals(
            PendingNotificationAction.NavigateToSellerMessages(destination),
            vm.pendingNotificationAction.value
        )

        // Al consumir tras navegar: se limpia el destino
        vm.consumePendingNotification()
        assertNull(pendingNav.pendingDestination.value)
        assertEquals(PendingNotificationAction.None, vm.pendingNotificationAction.value)

        // Con sesión de CLIENTE: descarta sin navegar a vistas del vendedor
        authRepo.sessionFlow.value = clientSession
        pendingNav.submit(destination)
        assertEquals(PendingNotificationAction.Discard, vm.pendingNotificationAction.value)
        vm.consumePendingNotification()
        assertNull(pendingNav.pendingDestination.value)
    }
}
