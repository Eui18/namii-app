package com.namii.app.core.hardware.actuator.data

import com.namii.app.core.hardware.actuator.domain.ActuatorRepository
import javax.inject.Inject

class ActuatorRepositoryImpl @Inject constructor(
    private val dataSource: VibratorDataSource
) : ActuatorRepository {

    override fun isVibrationAvailable(): Boolean = dataSource.isAvailable()

    override fun vibrate(durationMs: Long): Result<Unit> = runCatching {
        dataSource.vibrateOneShot(durationMs)
    }

    override fun vibratePattern(pattern: LongArray): Result<Unit> = runCatching {
        dataSource.vibratePattern(pattern)
    }

    override fun cancel() {
        dataSource.cancel()
    }
}