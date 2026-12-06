package com.namii.app.core.notifications.domain.repositories

interface DeviceTokenRepository {
    suspend fun registerToken(token: String, platform: String = "ANDROID"): Result<Unit>
    suspend fun unregisterToken(jwtToken: String, fcmToken: String): Result<Unit>
}
