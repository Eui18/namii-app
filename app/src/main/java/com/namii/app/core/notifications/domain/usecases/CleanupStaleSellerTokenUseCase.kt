package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import javax.inject.Inject

class CleanupStaleSellerTokenUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val pushTokenProvider: PushTokenProvider,
    private val cleanupRepository: DeviceTokenCleanupRepository,
    private val localNotificationNotifier: LocalNotificationNotifier
) {
    suspend operator fun invoke() {
        val session = authRepository.sessionFlow.value
        if (session?.user?.role == UserRole.VENDEDOR) {
            return
        }

        localNotificationNotifier.clearAllNotifications()

        val shouldRevoke = cleanupRepository.hasPendingCleanup() ||
            (session?.user?.role == UserRole.CLIENTE && cleanupRepository.getRegisteredSellerToken() != null)

        if (!shouldRevoke) return

        val revoked = runCatching { pushTokenProvider.revokeCurrentToken() }.getOrDefault(false)
        if (revoked) {
            cleanupRepository.clearPendingCleanup()
            cleanupRepository.clearRegisteredSellerToken()
        }
    }
}
