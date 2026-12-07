package com.namii.app.core.notifications.domain.repositories

import com.namii.app.core.notifications.domain.model.NotificationDestination

interface LocalNotificationNotifier {
    fun createChannel()
    fun showContactMessageNotification(
        title: String,
        body: String,
        destination: NotificationDestination.ContactMessages
    )
    fun clearAllNotifications()
}
