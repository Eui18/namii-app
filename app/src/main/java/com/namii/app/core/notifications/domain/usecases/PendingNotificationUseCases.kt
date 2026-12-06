package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.model.NotificationDestination
import com.namii.app.core.notifications.domain.repositories.PendingNotificationRepository
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObservePendingNotificationUseCase @Inject constructor(
    private val repository: PendingNotificationRepository
) {
    operator fun invoke(): StateFlow<NotificationDestination?> = repository.pendingDestination
}

class ConsumePendingNotificationUseCase @Inject constructor(
    private val repository: PendingNotificationRepository
) {
    operator fun invoke() = repository.consume()
}
