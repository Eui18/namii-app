package com.namii.app.core.notifications.data.fcm

import com.google.firebase.messaging.FirebaseMessaging
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class FcmPushTokenProvider @Inject constructor() : PushTokenProvider {

    @Suppress("DEPRECATION")
    override suspend fun getCurrentToken(): String? {
        val messaging = getMessagingOrNull() ?: return null

        return try {
            suspendCancellableCoroutine { cont ->
                messaging.token
                    .addOnSuccessListener { token ->
                        if (cont.isActive) {
                            cont.resume(token?.trim()?.takeIf { it.isNotEmpty() })
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) {
                            cont.resume(null)
                        }
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) {
                            cont.resume(null)
                        }
                    }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun revokeCurrentToken(): Boolean {
        val messaging = getMessagingOrNull() ?: return false

        return try {
            suspendCancellableCoroutine { cont ->
                messaging.deleteToken()
                    .addOnSuccessListener {
                        if (cont.isActive) {
                            cont.resume(true)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) {
                            cont.resume(false)
                        }
                    }
                    .addOnCanceledListener {
                        if (cont.isActive) {
                            cont.resume(false)
                        }
                    }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun getMessagingOrNull(): FirebaseMessaging? {
        return try {
            FirebaseMessaging.getInstance()
        } catch (_: IllegalStateException) {
            null
        } catch (_: Exception) {
            null
        }
    }
}
