package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class RegisterSellerDeviceUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val pushTokenProvider: PushTokenProvider,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val cleanupRepository: DeviceTokenCleanupRepository
) {
    suspend operator fun invoke(): Result<Unit> {
        val session = authRepository.sessionFlow.value
        if (session == null || session.user.role != UserRole.VENDEDOR) {
            return Result.success(Unit)
        }

        val token = try {
            pushTokenProvider.getCurrentToken()?.trim()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (token.isNullOrEmpty()) {
            return Result.success(Unit)
        }

        return deviceTokenRepository.registerToken(token = token, platform = "ANDROID").onSuccess {
            cleanupRepository.clearPendingCleanup()
            cleanupRepository.saveRegisteredSellerToken(token)
        }
    }
}
