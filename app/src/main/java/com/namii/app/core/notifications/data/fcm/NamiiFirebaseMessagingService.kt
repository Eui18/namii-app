package com.namii.app.core.notifications.data.fcm

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.namii.app.core.di.IoDispatcher
import com.namii.app.core.notifications.domain.usecases.HandleIncomingPushMessageUseCase
import com.namii.app.core.notifications.domain.usecases.SyncSellerDeviceTokenUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import javax.inject.Inject

@AndroidEntryPoint
class NamiiFirebaseMessagingService : FirebaseMessagingService() {

    @Inject
    @IoDispatcher
    lateinit var ioDispatcher: CoroutineDispatcher

    @Inject
    lateinit var syncSellerDeviceTokenUseCase: SyncSellerDeviceTokenUseCase

    @Inject
    lateinit var handleIncomingPushMessageUseCase: HandleIncomingPushMessageUseCase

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
        runBlocking(ioDispatcher) {
            runCatching {
                handleIncomingPushMessageUseCase(
                    data = message.data,
                    notificationTitle = message.notification?.title,
                    notificationBody = message.notification?.body
                )
            }
        }
    }
}
