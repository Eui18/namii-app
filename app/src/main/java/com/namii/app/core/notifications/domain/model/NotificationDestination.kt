package com.namii.app.core.notifications.domain.model

import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.UserRole

sealed interface NotificationDestination {
    data class ContactMessages(
        val establishmentId: Int?,
        val messageId: Int?
    ) : NotificationDestination
}

sealed interface PendingNotificationAction {
    data object None : PendingNotificationAction
    data class NavigateToSellerMessages(
        val destination: NotificationDestination.ContactMessages
    ) : PendingNotificationAction
    data object RequireSellerLogin : PendingNotificationAction
    data object Discard : PendingNotificationAction
}

object NotificationNavigationResolver {
    fun resolve(
        pending: NotificationDestination?,
        session: AuthSession?
    ): PendingNotificationAction {
        val destination = pending ?: return PendingNotificationAction.None
        return when (session?.user?.role) {
            UserRole.VENDEDOR -> when (destination) {
                is NotificationDestination.ContactMessages ->
                    PendingNotificationAction.NavigateToSellerMessages(destination)
            }
            null -> PendingNotificationAction.RequireSellerLogin
            UserRole.CLIENTE -> PendingNotificationAction.Discard
        }
    }
}
