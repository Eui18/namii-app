package com.namii.app.features.auth.domain.usecases

import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.core.notifications.domain.usecases.UnregisterSellerDeviceUseCase
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class LogoutSellerUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val unregisterSellerDeviceUseCase: UnregisterSellerDeviceUseCase,
    private val pushTokenProvider: PushTokenProvider,
    private val cleanupRepository: DeviceTokenCleanupRepository,
    private val localNotificationNotifier: LocalNotificationNotifier
) {
    suspend operator fun invoke(timeoutMs: Long = 5_000L) {
        val currentSession = authRepository.sessionFlow.value
        localNotificationNotifier.clearAllNotifications()
        try {
            if (currentSession != null && currentSession.user.role == UserRole.VENDEDOR) {
                val unregisterResult = withTimeoutOrNull(timeoutMs) {
                    runCatching { unregisterSellerDeviceUseCase(currentSession) }
                        .getOrElse { Result.failure(it) }
                }

                if (unregisterResult != null && unregisterResult.isSuccess) {
                    cleanupRepository.clearPendingCleanup()
                    cleanupRepository.clearRegisteredSellerToken()
                } else {
                    // Si el DELETE falló o venció el timeout, marcamos limpieza pendiente
                    // e intentamos revocar el token local en FCM inmediatamente.
                    cleanupRepository.markPendingCleanup()
                    val revoked = withTimeoutOrNull(3_000L) {
                        runCatching { pushTokenProvider.revokeCurrentToken() }.getOrDefault(false)
                    } ?: false
                    if (revoked) {
                        cleanupRepository.clearPendingCleanup()
                        cleanupRepository.clearRegisteredSellerToken()
                    }
                }
            }
        } finally {
            authRepository.logout()
        }
    }
}
