package com.namii.app.core.notifications.domain.repositories

interface DeviceTokenCleanupRepository {
    fun saveRegisteredSellerToken(token: String)
    fun getRegisteredSellerToken(): String?
    fun clearRegisteredSellerToken()
    fun markPendingCleanup()
    fun hasPendingCleanup(): Boolean
    fun clearPendingCleanup()
}
