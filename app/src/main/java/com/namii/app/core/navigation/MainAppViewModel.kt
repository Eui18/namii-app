package com.namii.app.core.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.namii.app.core.network.ObserveConnectivityUseCase
import com.namii.app.core.notifications.domain.model.NotificationNavigationResolver
import com.namii.app.core.notifications.domain.model.PendingNotificationAction
import com.namii.app.core.notifications.domain.usecases.CleanupStaleSellerTokenUseCase
import com.namii.app.core.notifications.domain.usecases.ConsumePendingNotificationUseCase
import com.namii.app.core.notifications.domain.usecases.ObservePendingNotificationUseCase
import com.namii.app.core.notifications.domain.usecases.RegisterSellerDeviceUseCase
import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.usecases.ObserveSessionExpiredUseCase
import com.namii.app.features.auth.domain.usecases.ObserveSessionUseCase
import com.namii.app.features.auth.presentation.viewmodels.PendingAuthAction
import com.namii.app.features.client.favorites.domain.usecases.ClearFavoritesCacheUseCase
import com.namii.app.features.client.favorites.domain.usecases.GetFavoritesUseCase
import com.namii.app.features.client.favorites.domain.usecases.ObserveFavoriteIdsUseCase
import com.namii.app.features.client.favorites.domain.usecases.ToggleFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MainAppViewModel @Inject constructor(
    private val observeSessionUseCase: ObserveSessionUseCase,
    observeSessionExpiredUseCase: ObserveSessionExpiredUseCase,
    observeConnectivityUseCase: ObserveConnectivityUseCase,
    private val getFavoritesUseCase: GetFavoritesUseCase,
    private val observeFavoriteIdsUseCase: ObserveFavoriteIdsUseCase,
    private val toggleFavoriteUseCase: ToggleFavoriteUseCase,
    private val clearFavoritesCacheUseCase: ClearFavoritesCacheUseCase,
    private val registerSellerDeviceUseCase: RegisterSellerDeviceUseCase,
    private val cleanupStaleSellerTokenUseCase: CleanupStaleSellerTokenUseCase,
    observePendingNotificationUseCase: ObservePendingNotificationUseCase,
    private val consumePendingNotificationUseCase: ConsumePendingNotificationUseCase
) : ViewModel() {

    private val _pendingRating = MutableStateFlow<Pair<Int, Int>?>(null) // establishmentId to stars
    val pendingRating: StateFlow<Pair<Int, Int>?> = _pendingRating.asStateFlow()

    val currentSession: StateFlow<AuthSession?> = observeSessionUseCase()

    val sessionExpired: Flow<Unit> = observeSessionExpiredUseCase()

    val isOnline: StateFlow<Boolean> = observeConnectivityUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val pendingNotificationAction: StateFlow<PendingNotificationAction> = combine(
        observePendingNotificationUseCase(),
        observeSessionUseCase()
    ) { pending, session ->
        NotificationNavigationResolver.resolve(pending, session)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = NotificationNavigationResolver.resolve(
            observePendingNotificationUseCase().value,
            observeSessionUseCase().value
        )
    )

    val isSellerLoggedIn: Boolean
        get() = observeSessionUseCase().value?.user?.role == UserRole.VENDEDOR

    init {
        viewModelScope.launch {
            observeSessionUseCase().collect { session ->
                if (session == null) {
                    clearFavoritesCacheUseCase()
                } else if (session.user.role == UserRole.CLIENTE) {
                    getFavoritesUseCase()
                }
            }
        }

        viewModelScope.launch {
            combine(
                observeSessionUseCase()
                    .map { session -> session?.let { it.user.id to it.user.role } }
                    .distinctUntilChanged(),
                observeConnectivityUseCase().distinctUntilChanged()
            ) { userInfo, online ->
                userInfo to online
            }
                .collect { (userInfo, online) ->
                    val role = userInfo?.second
                    if (role == UserRole.VENDEDOR) {
                        if (online) {
                            runCatching { registerSellerDeviceUseCase() }
                        }
                    } else {
                        runCatching { cleanupStaleSellerTokenUseCase() }
                    }
                }
        }
    }

    fun handleAuthCompleted(action: PendingAuthAction?, onMessage: (String) -> Unit) {
        viewModelScope.launch {
            getFavoritesUseCase()
            when (action) {
                is PendingAuthAction.ToggleFavorite -> {
                    val alreadySaved = observeFavoriteIdsUseCase().value.contains(action.establishmentId)
                    if (!alreadySaved) {
                        toggleFavoriteUseCase(action.establishmentId).fold(
                            onSuccess = {
                                onMessage("${action.establishmentName} guardado en favoritos")
                            },
                            onFailure = { err ->
                                onMessage(err.message ?: "No se pudo guardar en favoritos")
                            }
                        )
                    } else {
                        onMessage("${action.establishmentName} ya estaba en tus favoritos")
                    }
                }
                is PendingAuthAction.RateEstablishment -> {
                    _pendingRating.value = action.establishmentId to action.stars
                }
                PendingAuthAction.OpenFavorites, null -> Unit
            }
        }
    }

    fun consumePendingRating() {
        _pendingRating.value = null
    }

    fun consumePendingNotification() {
        consumePendingNotificationUseCase()
    }
}
