package com.namii.app.features.auth.domain.usecases

import com.namii.app.core.notifications.domain.usecases.UnregisterSellerDeviceUseCase
import com.namii.app.features.auth.domain.entities.UserRole
import com.namii.app.features.auth.domain.repositories.AuthRepository
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject

class LogoutSellerUseCase @Inject constructor(
    private val authRepository: AuthRepository,
    private val unregisterSellerDeviceUseCase: UnregisterSellerDeviceUseCase
) {
    suspend operator fun invoke(timeoutMs: Long = 5_000L) {
        val currentSession = authRepository.sessionFlow.value
        try {
            if (currentSession != null && currentSession.user.role == UserRole.VENDEDOR) {
                withTimeoutOrNull(timeoutMs) {
                    runCatching {
                        unregisterSellerDeviceUseCase(currentSession)
                    }
                }
            }
        } finally {
            authRepository.logout()
        }
    }
}
