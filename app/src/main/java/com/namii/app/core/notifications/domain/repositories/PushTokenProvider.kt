package com.namii.app.core.notifications.domain.repositories

interface PushTokenProvider {
    suspend fun getCurrentToken(): String?
    suspend fun revokeCurrentToken(): Boolean
}
