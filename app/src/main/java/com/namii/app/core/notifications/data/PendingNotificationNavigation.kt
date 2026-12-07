package com.namii.app.core.notifications.data

import com.namii.app.core.notifications.domain.model.NotificationDestination
import com.namii.app.core.notifications.domain.repositories.PendingNotificationRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PendingNotificationNavigation @Inject constructor() : PendingNotificationRepository {

    private val _pendingDestination = MutableStateFlow<NotificationDestination?>(null)
    override val pendingDestination: StateFlow<NotificationDestination?> = _pendingDestination.asStateFlow()

    override fun submit(destination: NotificationDestination?) {
        if (destination != null) {
            _pendingDestination.value = destination
        }
    }

    override fun consume() {
        _pendingDestination.value = null
    }
}
