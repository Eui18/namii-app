package com.namii.app.core.notifications.domain.repositories

import com.namii.app.core.notifications.domain.model.NotificationDestination
import kotlinx.coroutines.flow.StateFlow

interface PendingNotificationRepository {
    val pendingDestination: StateFlow<NotificationDestination?>
    fun submit(destination: NotificationDestination?)
    fun consume()
}
