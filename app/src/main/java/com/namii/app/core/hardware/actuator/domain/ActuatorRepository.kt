package com.namii.app.core.hardware.actuator.domain

interface ActuatorRepository {
    fun isVibrationAvailable(): Boolean
    fun vibrate(durationMs: Long): Result<Unit>
    fun vibratePattern(pattern: LongArray): Result<Unit>
    fun cancel()
}