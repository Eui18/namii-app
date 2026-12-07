package com.namii.app.core.notifications.domain.model

import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.UserRole

sealed interface NotificationDestination {
    data class ContactMessages(
        val establishmentId: Int?,
        val messageId: Int?
    ) : NotificationDestination
}

data class IncomingContactNotification(
    val title: String,
    val body: String,
    val destination: NotificationDestination.ContactMessages
)

object IncomingPushParser {
    const val TYPE_CONTACT_MESSAGE = "CONTACT_MESSAGE"
    const val KEY_TYPE = "type"
    const val KEY_ESTABLISHMENT_ID = "establishmentId"
    const val KEY_MESSAGE_ID = "messageId"
    const val KEY_TITLE = "title"
    const val KEY_BODY = "body"
    const val DEFAULT_TITLE = "Nuevo mensaje en tu negocio"

    fun parseDestination(data: Map<String, String?>?): NotificationDestination? {
        if (data.isNullOrEmpty()) return null
        val type = data[KEY_TYPE]?.trim()
        return when (type) {
            TYPE_CONTACT_MESSAGE -> NotificationDestination.ContactMessages(
                establishmentId = data[KEY_ESTABLISHMENT_ID]?.trim()?.toIntOrNull(),
                messageId = data[KEY_MESSAGE_ID]?.trim()?.toIntOrNull()
            )
            else -> null
        }
    }

    fun parseContactNotification(
        data: Map<String, String?>?,
        notificationTitle: String? = null,
        notificationBody: String? = null
    ): IncomingContactNotification? {
        val destination = parseDestination(data)
        if (destination !is NotificationDestination.ContactMessages) return null

        val body = notificationBody?.takeIf { it.isNotEmpty() }
            ?: data?.get(KEY_BODY)?.takeIf { it.isNotEmpty() }
            ?: return null

        val title = notificationTitle?.takeIf { it.isNotEmpty() }
            ?: data?.get(KEY_TITLE)?.takeIf { it.isNotEmpty() }
            ?: DEFAULT_TITLE

        return IncomingContactNotification(
            title = title,
            body = body,
            destination = destination
        )
    }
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
