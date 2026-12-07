package com.namii.app

import com.namii.app.core.network.ConnectivityMonitor
import com.namii.app.core.network.ObserveConnectivityUseCase
import com.namii.app.core.notifications.data.PendingNotificationNavigation
import com.namii.app.core.notifications.domain.model.NotificationDestination
import com.namii.app.core.notifications.domain.model.PendingNotificationAction
import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.core.notifications.domain.usecases.CleanupStaleSellerTokenUseCase
import com.namii.app.core.notifications.domain.usecases.ConsumePendingNotificationUseCase
import com.namii.app.core.notifications.domain.usecases.HandleIncomingPushMessageUseCase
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
import org.junit.Assert.assertFalse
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
        var revokeCalls = 0
        var revokeResult = true

        override suspend fun getCurrentToken(): String? {
            calls++
            return token
        }

        override suspend fun revokeCurrentToken(): Boolean {
            revokeCalls++
            return revokeResult
        }
    }

    private class FakeDeviceTokenCleanupRepository(
        initialSavedToken: String? = null,
        initialPendingCleanup: Boolean = false
    ) : DeviceTokenCleanupRepository {
        var savedToken: String? = initialSavedToken
        var pendingCleanup: Boolean = initialPendingCleanup

        override fun saveRegisteredSellerToken(token: String) {
            savedToken = token
        }

        override fun getRegisteredSellerToken(): String? = savedToken

        override fun clearRegisteredSellerToken() {
            savedToken = null
        }

        override fun markPendingCleanup() {
            pendingCleanup = true
        }

        override fun hasPendingCleanup(): Boolean = pendingCleanup

        override fun clearPendingCleanup() {
            pendingCleanup = false
        }
    }

    private data class ShownNotification(
        val title: String,
        val body: String,
        val destination: NotificationDestination.ContactMessages
    )

    private class FakeLocalNotificationNotifier : LocalNotificationNotifier {
        val shown = mutableListOf<ShownNotification>()
        var clearAllCalls = 0

        override fun createChannel() = Unit

        override fun showContactMessageNotification(
            title: String,
            body: String,
            destination: NotificationDestination.ContactMessages
        ) {
            shown += ShownNotification(title = title, body = body, destination = destination)
        }

        override fun clearAllNotifications() {
            clearAllCalls++
            shown.clear()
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

    private class FakeConnectivityMonitor(initialOnline: Boolean = true) : ConnectivityMonitor {
        val onlineFlow = MutableStateFlow(initialOnline)
        override val isOnline: Flow<Boolean> = onlineFlow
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
        val cleanupRepo = FakeDeviceTokenCleanupRepository(initialPendingCleanup = true)
        val useCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(listOf("fcm_token_seller_001" to "ANDROID"), deviceRepo.registered)
        assertEquals("fcm_token_seller_001", cleanupRepo.savedToken)
        assertFalse(cleanupRepo.pendingCleanup)
    }

    @Test
    fun clientOrGuestSessionNeverCallsDeviceEndpoint() = runTest {
        val tokenProvider = FakePushTokenProvider("fcm_token_001")
        val deviceRepo = FakeDeviceTokenRepository()
        val cleanupRepo = FakeDeviceTokenCleanupRepository()

        val clientAuth = FakeAuthRepository(clientSession)
        RegisterSellerDeviceUseCase(clientAuth, tokenProvider, deviceRepo, cleanupRepo)()
        SyncSellerDeviceTokenUseCase(clientAuth, deviceRepo, cleanupRepo)("fcm_renewed_002")

        val guestAuth = FakeAuthRepository(null)
        RegisterSellerDeviceUseCase(guestAuth, tokenProvider, deviceRepo, cleanupRepo)()
        SyncSellerDeviceTokenUseCase(guestAuth, deviceRepo, cleanupRepo)("fcm_renewed_003")

        assertTrue(deviceRepo.registered.isEmpty())
        assertEquals(0, tokenProvider.calls)
        assertNull(cleanupRepo.savedToken)
    }

    @Test
    fun nullTokenWhenFirebaseNotConfiguredDoesNotCallApiOrFail() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider(null)
        val deviceRepo = FakeDeviceTokenRepository()
        val cleanupRepo = FakeDeviceTokenCleanupRepository()
        val useCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo)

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
        val cleanupRepo = FakeDeviceTokenCleanupRepository(initialSavedToken = "fcm_active_999")
        val notifier = FakeLocalNotificationNotifier()
        val unregisterUseCase = UnregisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo)
        val logoutSellerUseCase = LogoutSellerUseCase(
            authRepo,
            unregisterUseCase,
            tokenProvider,
            cleanupRepo,
            notifier
        )

        logoutSellerUseCase()

        assertTrue(deviceRepo.sessionWasPresentDuringUnregister)
        assertEquals(
            listOf("unregister:jwt_seller_abc:fcm_active_999", "logout"),
            authRepo.events
        )
        assertNull(authRepo.sessionFlow.value)
        assertFalse(cleanupRepo.pendingCleanup)
        assertNull(cleanupRepo.savedToken)
        assertEquals(1, notifier.clearAllCalls)
    }

    @Test
    fun logoutStillClearsLocalSessionAndRevokesOrMarksCleanupWhenDeleteFailsOrTimesOut() = runTest {
        val authRepoFail = FakeAuthRepository(sellerSession)
        val tokenProviderFail = FakePushTokenProvider("fcm_active_999").apply { revokeResult = true }
        val cleanupFail = FakeDeviceTokenCleanupRepository(initialSavedToken = "fcm_active_999")
        val notifierFail = FakeLocalNotificationNotifier()
        val failingDeviceRepo = FakeDeviceTokenRepository(authRepoFail).apply {
            failUnregister = true
        }
        LogoutSellerUseCase(
            authRepoFail,
            UnregisterSellerDeviceUseCase(authRepoFail, tokenProviderFail, failingDeviceRepo, cleanupFail),
            tokenProviderFail,
            cleanupFail,
            notifierFail
        )()
        assertNull(authRepoFail.sessionFlow.value)
        assertEquals(1, tokenProviderFail.revokeCalls)
        assertFalse(cleanupFail.pendingCleanup)
        assertNull(cleanupFail.savedToken)
        assertEquals(1, notifierFail.clearAllCalls)

        val authRepoSlow = FakeAuthRepository(sellerSession)
        val tokenProviderOffline = FakePushTokenProvider("fcm_active_999").apply { revokeResult = false }
        val cleanupSlow = FakeDeviceTokenCleanupRepository(initialSavedToken = "fcm_active_999")
        val notifierSlow = FakeLocalNotificationNotifier()
        val slowDeviceRepo = FakeDeviceTokenRepository(authRepoSlow).apply {
            unregisterDelayMs = 10_000L
        }
        LogoutSellerUseCase(
            authRepoSlow,
            UnregisterSellerDeviceUseCase(authRepoSlow, tokenProviderOffline, slowDeviceRepo, cleanupSlow),
            tokenProviderOffline,
            cleanupSlow,
            notifierSlow
        )(timeoutMs = 100L)
        assertNull(authRepoSlow.sessionFlow.value)
        assertEquals(1, tokenProviderOffline.revokeCalls)
        assertTrue(cleanupSlow.pendingCleanup)
        assertEquals(1, notifierSlow.clearAllCalls)
    }

    @Test
    fun incomingMessageWithActiveVendorSessionShowsNotification() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider("fcm_seller_tok")
        val cleanupRepo = FakeDeviceTokenCleanupRepository(initialSavedToken = "fcm_seller_tok")
        val notifier = FakeLocalNotificationNotifier()
        val handler = HandleIncomingPushMessageUseCase(authRepo, notifier, tokenProvider, cleanupRepo)

        val shownFromNotification = handler(
            data = mapOf("type" to "CONTACT_MESSAGE", "establishmentId" to "14", "messageId" to "87"),
            notificationTitle = "Nuevo mensaje en tu negocio",
            notificationBody = "Juan: ¿Tienen mesas?"
        )
        val shownFromDataOnly = handler(
            data = mapOf(
                "type" to "CONTACT_MESSAGE",
                "establishmentId" to "14",
                "messageId" to "88",
                "title" to "Nuevo mensaje",
                "body" to "Sofía: ¿Abren hoy?"
            )
        )

        assertTrue(shownFromNotification)
        assertTrue(shownFromDataOnly)
        assertEquals(2, notifier.shown.size)
        assertEquals("Juan: ¿Tienen mesas?", notifier.shown[0].body)
        assertEquals(87, notifier.shown[0].destination.messageId)
        assertEquals("Sofía: ¿Abren hoy?", notifier.shown[1].body)
        assertEquals(88, notifier.shown[1].destination.messageId)
        assertEquals(0, tokenProvider.revokeCalls)
    }

    @Test
    fun incomingMessageWithActiveClientSessionNeverShowsNotification() = runTest {
        val authRepo = FakeAuthRepository(clientSession)
        val tokenProvider = FakePushTokenProvider("fcm_stale_seller_tok").apply { revokeResult = true }
        val cleanupRepo = FakeDeviceTokenCleanupRepository(initialPendingCleanup = true)
        val notifier = FakeLocalNotificationNotifier()
        val handler = HandleIncomingPushMessageUseCase(authRepo, notifier, tokenProvider, cleanupRepo)

        val shown = handler(
            data = mapOf(
                "type" to "CONTACT_MESSAGE",
                "establishmentId" to "14",
                "messageId" to "89",
                "body" to "Contenido confidencial de vendedor"
            ),
            notificationTitle = "Nuevo mensaje en tu negocio",
            notificationBody = "Contenido confidencial de vendedor"
        )

        assertFalse(shown)
        assertTrue(notifier.shown.isEmpty())
        assertEquals(1, notifier.clearAllCalls)
        assertEquals(1, tokenProvider.revokeCalls)
        assertFalse(cleanupRepo.pendingCleanup)
    }

    @Test
    fun incomingMessageWithoutSessionNeverShowsNotification() = runTest {
        val authRepo = FakeAuthRepository(null)
        val tokenProvider = FakePushTokenProvider("fcm_stale_seller_tok")
        val cleanupRepo = FakeDeviceTokenCleanupRepository()
        val notifier = FakeLocalNotificationNotifier()
        val handler = HandleIncomingPushMessageUseCase(authRepo, notifier, tokenProvider, cleanupRepo)

        val shown = handler(
            data = mapOf("type" to "CONTACT_MESSAGE", "establishmentId" to "14", "messageId" to "90"),
            notificationTitle = "Nuevo mensaje en tu negocio",
            notificationBody = "Mensaje privado"
        )

        assertFalse(shown)
        assertTrue(notifier.shown.isEmpty())
        assertEquals(1, notifier.clearAllCalls)
    }

    @Test
    fun afterDeleteFailureDuringOfflineLogout_clientLoginRevokesPendingTokenAndBlocksMessages_whileVendorReRegistersAndReceives() = runTest {
        val authRepo = FakeAuthRepository(sellerSession)
        val tokenProvider = FakePushTokenProvider("fcm_shared_device_tok").apply { revokeResult = false }
        val deviceRepo = FakeDeviceTokenRepository(authRepo).apply { failUnregister = true }
        val cleanupRepo = FakeDeviceTokenCleanupRepository()
        val notifier = FakeLocalNotificationNotifier()
        val connectivityMonitor = FakeConnectivityMonitor(initialOnline = false)
        val pendingNav = PendingNotificationNavigation()
        val favRepo = FakeFavoritesRepository()

        val registerSellerDeviceUseCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo)
        val cleanupUseCase = CleanupStaleSellerTokenUseCase(authRepo, tokenProvider, cleanupRepo, notifier)
        val handleIncomingUseCase = HandleIncomingPushMessageUseCase(authRepo, notifier, tokenProvider, cleanupRepo)

        // 1. Vendedor registró su token previamente
        cleanupRepo.saveRegisteredSellerToken("fcm_shared_device_tok")

        // 2. Vendedor cierra sesión sin red: falla DELETE y también falla revocación offline
        val logoutUseCase = LogoutSellerUseCase(
            authRepo,
            UnregisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo),
            tokenProvider,
            cleanupRepo,
            notifier
        )
        logoutUseCase()
        assertNull(authRepo.sessionFlow.value)
        assertTrue(cleanupRepo.pendingCleanup)

        // 3. Inicia sesión un CLIENTE y posteriormente vuelve la red
        val vm = MainAppViewModel(
            observeSessionUseCase = ObserveSessionUseCase(authRepo),
            observeSessionExpiredUseCase = ObserveSessionExpiredUseCase(authRepo),
            observeConnectivityUseCase = ObserveConnectivityUseCase(connectivityMonitor),
            getFavoritesUseCase = GetFavoritesUseCase(favRepo),
            observeFavoriteIdsUseCase = ObserveFavoriteIdsUseCase(favRepo),
            toggleFavoriteUseCase = ToggleFavoriteUseCase(favRepo),
            clearFavoritesCacheUseCase = ClearFavoritesCacheUseCase(favRepo),
            registerSellerDeviceUseCase = registerSellerDeviceUseCase,
            cleanupStaleSellerTokenUseCase = cleanupUseCase,
            observePendingNotificationUseCase = ObservePendingNotificationUseCase(pendingNav),
            consumePendingNotificationUseCase = ConsumePendingNotificationUseCase(pendingNav)
        )

        tokenProvider.revokeResult = true
        authRepo.sessionFlow.value = clientSession
        connectivityMonitor.onlineFlow.value = true

        assertTrue(deviceRepo.registered.isEmpty())
        assertTrue(tokenProvider.revokeCalls >= 2)
        assertFalse(cleanupRepo.pendingCleanup)
        assertNull(cleanupRepo.savedToken)

        // Mensaje tardío mientras CLIENTE está activo se descarta
        val clientShown = handleIncomingUseCase(
            data = mapOf("type" to "CONTACT_MESSAGE", "establishmentId" to "7", "messageId" to "91"),
            notificationTitle = "Nuevo mensaje",
            notificationBody = "Cliente de negocio"
        )
        assertFalse(clientShown)
        assertTrue(notifier.shown.isEmpty())
        assertFalse(vm.isSellerLoggedIn)

        // 4. Si posteriormente inicia sesión un VENDEDOR legítimo, registra token y recibe notificaciones
        tokenProvider.token = "fcm_new_seller_tok"
        authRepo.sessionFlow.value = sellerSession
        assertEquals(listOf("fcm_new_seller_tok" to "ANDROID"), deviceRepo.registered)
        assertEquals("fcm_new_seller_tok", cleanupRepo.savedToken)
        assertTrue(vm.isSellerLoggedIn)

        val vendorShown = handleIncomingUseCase(
            data = mapOf("type" to "CONTACT_MESSAGE", "establishmentId" to "7", "messageId" to "92"),
            notificationTitle = "Nuevo mensaje",
            notificationBody = "Pedido confirmado"
        )
        assertTrue(vendorShown)
        assertEquals(1, notifier.shown.size)
        assertEquals("Pedido confirmado", notifier.shown[0].body)
    }

    @Test
    fun pendingDestinationRulesHandleSellerGuestAndClientInMainAppViewModel() = runTest {
        val authRepo = FakeAuthRepository(null)
        val tokenProvider = FakePushTokenProvider("fcm_vm_token")
        val deviceRepo = FakeDeviceTokenRepository()
        val cleanupRepo = FakeDeviceTokenCleanupRepository()
        val notifier = FakeLocalNotificationNotifier()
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
            registerSellerDeviceUseCase = RegisterSellerDeviceUseCase(authRepo, tokenProvider, deviceRepo, cleanupRepo),
            cleanupStaleSellerTokenUseCase = CleanupStaleSellerTokenUseCase(authRepo, tokenProvider, cleanupRepo, notifier),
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
