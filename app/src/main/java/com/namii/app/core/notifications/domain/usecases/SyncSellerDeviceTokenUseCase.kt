package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import javax.inject.Inject

class SyncSellerDeviceTokenUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val cleanupRepository: DeviceTokenCleanupRepository
) {
    suspend operator fun invoke(newToken: String): Result<Unit> {
        val session = authRepository.sessionFlow.value
        if (session == null || session.user.role != UserRole.VENDEDOR) {
            return Result.success(Unit)
        }

        val cleaned = newToken.trim()
        if (cleaned.isEmpty()) {
            return Result.success(Unit)
        }

        return deviceTokenRepository.registerToken(token = cleaned, platform = "ANDROID").onSuccess {
            cleanupRepository.clearPendingCleanup()
            cleanupRepository.saveRegisteredSellerToken(cleaned)
        }
    }
}
