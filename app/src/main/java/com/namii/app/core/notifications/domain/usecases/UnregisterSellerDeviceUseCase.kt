package com.namii.app.core.notifications.domain.usecases

import com.namii.app.core.notifications.domain.repositories.DeviceTokenCleanupRepository
import com.namii.app.core.notifications.domain.repositories.DeviceTokenRepository
import com.namii.app.core.notifications.domain.repositories.PushTokenProvider
import com.namii.app.features.auth.domain.entities.AuthSession
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import kotlinx.coroutines.CancellationException
import javax.inject.Inject

class UnregisterSellerDeviceUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val pushTokenProvider: PushTokenProvider,
    private val deviceTokenRepository: DeviceTokenRepository,
    private val cleanupRepository: DeviceTokenCleanupRepository
) {
    suspend operator fun invoke(
        sessionOverride: AuthSession? = authRepository.sessionFlow.value
    ): Result<Unit> {
        val session = sessionOverride
        if (session == null || session.user.role != UserRole.VENDEDOR || session.token.isBlank()) {
            return Result.success(Unit)
        }

        val fcmToken = try {
            pushTokenProvider.getCurrentToken()?.trim()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: cleanupRepository.getRegisteredSellerToken()

        if (fcmToken.isNullOrEmpty()) {
            return Result.success(Unit)
        }

        return deviceTokenRepository.unregisterToken(
            jwtToken = session.token,
            fcmToken = fcmToken
        )
    }
}
