package com.namii.app.core.hardware.actuator.data

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class VibratorDataSource @Inject constructor(
    @ApplicationContext context: Context
) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun isAvailable(): Boolean = vibrator?.hasVibrator() == true

    fun vibrateOneShot(durationMs: Long) {
        val device = requireVibrator()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            device.vibrate(
                VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            @Suppress("DEPRECATION")
            device.vibrate(durationMs)
        }
    }

    fun vibratePattern(pattern: LongArray) {
        val device = requireVibrator()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            device.vibrate(VibrationEffect.createWaveform(pattern, NO_REPEAT))
        } else {
            @Suppress("DEPRECATION")
            device.vibrate(pattern, NO_REPEAT)
        }
    }

    fun cancel() {
        vibrator?.cancel()
    }

    private fun requireVibrator(): Vibrator {
        return vibrator?.takeIf { it.hasVibrator() }
            ?: throw IllegalStateException("Este dispositivo no tiene vibrador")
    }

    private companion object {
        const val NO_REPEAT = -1
    }
}