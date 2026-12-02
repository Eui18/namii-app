package com.namii.app.core.hardware.actuator.domain.usecases

import com.namii.app.core.hardware.actuator.domain.ActuatorRepository
import javax.inject.Inject

class VibrateSuccessUseCase @Inject constructor(
    private val repository: ActuatorRepository
) {
    operator fun invoke(): Result<Unit> = repository.vibrate(SUCCESS_DURATION_MS)

    private companion object {
        const val SUCCESS_DURATION_MS = 60L
    }
}

class VibrateErrorUseCase @Inject constructor(
    private val repository: ActuatorRepository
) {
    operator fun invoke(): Result<Unit> = repository.vibratePattern(ERROR_PATTERN)

    private companion object {
        val ERROR_PATTERN = longArrayOf(0L, 70L, 60L, 70L)
    }
}

class CancelVibrationUseCase @Inject constructor(
    private val repository: ActuatorRepository
) {
    operator fun invoke() = repository.cancel()
}