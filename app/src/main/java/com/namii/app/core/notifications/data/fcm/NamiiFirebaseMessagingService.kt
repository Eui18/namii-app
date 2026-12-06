package com.namii.app.core.notifications.data.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.namii.app.core.di.IoDispatcher
import com.namii.app.core.notifications.data.NotificationConstants
import com.namii.app.core.notifications.data.NotificationPayloadParser
import com.namii.app.core.notifications.domain.model.NotificationDestination
import com.namii.app.core.notifications.domain.repositories.LocalNotificationNotifier
import com.namii.app.core.notifications.domain.usecases.SyncSellerDeviceTokenUseCase
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class NamiiFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var syncSellerDeviceTokenUseCase: SyncSellerDeviceTokenUseCase

    @Inject
    lateinit var localNotificationNotifier: LocalNotificationNotifier

    @Inject
    lateinit var authRepository: AuthRepository

    private var serviceScope: CoroutineScope? = null

    override fun onCreate() {
        super.onCreate()
        serviceScope = CoroutineScope(SupervisorJob() + ioDispatcher)
    }

    override fun onDestroy() {
        serviceScope?.cancel()
        serviceScope = null
        super.onDestroy()
    }

    @Suppress("DEPRECATION")
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        dispatchTokenSync(token)
    }

    override fun onRegistered(token: String) {
        super.onRegistered(token)
        dispatchTokenSync(token)
    }

    private fun dispatchTokenSync(token: String) {
        serviceScope?.launch {
            runCatching { syncSellerDeviceTokenUseCase(token) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val currentRole = authRepository.sessionFlow.value?.user?.role
        if (currentRole == UserRole.CLIENTE) {
            return
        }

        val destination = NotificationPayloadParser.parseDataMap(message.data)
        if (destination !is NotificationDestination.ContactMessages) {
            return
        }

        val title = message.notification?.title ?: NotificationConstants.DEFAULT_TITLE
        val body = message.notification?.body ?: return

        localNotificationNotifier.showContactMessageNotification(
            title = title,
            body = body,
            destination = destination
        )
    }
}
