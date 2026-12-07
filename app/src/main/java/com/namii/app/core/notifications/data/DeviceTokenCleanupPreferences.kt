package com.namii.app.core.notifications.data

import android.content.Context
import androidx.core.content.edit
import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceTokenCleanupPreferences @Inject constructor(
    @param:ApplicationContext context: Context
) : DeviceTokenCleanupRepository {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun saveRegisteredSellerToken(token: String) {
        prefs.edit { putString(KEY_SELLER_TOKEN, token) }
    }

    override fun getRegisteredSellerToken(): String? {
        return prefs.getString(KEY_SELLER_TOKEN, null)?.takeIf { it.isNotBlank() }
    }

    override fun clearRegisteredSellerToken() {
        prefs.edit { remove(KEY_SELLER_TOKEN) }
    }

    override fun markPendingCleanup() {
        prefs.edit { putBoolean(KEY_PENDING_CLEANUP, true) }
    }

    override fun hasPendingCleanup(): Boolean {
        return prefs.getBoolean(KEY_PENDING_CLEANUP, false)
    }

    override fun clearPendingCleanup() {
        prefs.edit { putBoolean(KEY_PENDING_CLEANUP, false) }
    }

    private companion object {
        const val PREFS_NAME = "namii_push_cleanup_prefs"
        const val KEY_SELLER_TOKEN = "last_seller_fcm_token"
        const val KEY_PENDING_CLEANUP = "pending_fcm_token_cleanup"
    }
}
