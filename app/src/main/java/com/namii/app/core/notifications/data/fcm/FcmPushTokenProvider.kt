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
        val messaging = try {
            FirebaseMessaging.getInstance()
        } catch (_: IllegalStateException) {
            // Firebase no está inicializado (ej. sin google-services.json todavía)
            return null
        } catch (_: Exception) {
            return null
        }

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
}
