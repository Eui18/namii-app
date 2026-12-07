package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.model.IncomingPushParser
import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import javax.inject.Inject

class HandleIncomingPushMessageUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val localNotificationNotifier: LocalNotificationNotifier,
    private val pushTokenProvider: PushTokenProvider,
    private val cleanupRepository: DeviceTokenCleanupRepository
) {
    suspend operator fun invoke(
        data: Map<String, String?>?,
        notificationTitle: String? = null,
        notificationBody: String? = null
    ): Boolean {
        val currentRole = authRepository.sessionFlow.value?.user?.role
        if (currentRole != UserRole.VENDEDOR) {
            // Defensa en profundidad: nunca exponer notificaciones de vendedor a CLIENTE o sin sesión.
            localNotificationNotifier.clearAllNotifications()
            if (cleanupRepository.hasPendingCleanup() || cleanupRepository.getRegisteredSellerToken() != null) {
                val revoked = runCatching { pushTokenProvider.revokeCurrentToken() }.getOrDefault(false)
                if (revoked) {
                    cleanupRepository.clearPendingCleanup()
                    cleanupRepository.clearRegisteredSellerToken()
                } else {
                    cleanupRepository.markPendingCleanup()
                }
            }
            return false
        }

        val parsed = IncomingPushParser.parseContactNotification(
            data = data,
            notificationTitle = notificationTitle,
            notificationBody = notificationBody
        ) ?: return false

        localNotificationNotifier.showContactMessageNotification(
            title = parsed.title,
            body = parsed.body,
            destination = parsed.destination
        )
        return true
    }
}
