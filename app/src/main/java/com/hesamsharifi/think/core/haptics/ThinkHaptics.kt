package com.hesamsharifi.think.core.haptics

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * API 24-compatible haptic feedback service respecting the persisted vibration setting.
 */
class ThinkHaptics(
    context: Context,
    private val isEnabledProvider: () -> Boolean
) {
    private val appContext = context.applicationContext

    private fun vibratorOrNull(): Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun vibrateLight() {
        pulse(durationMs = 22L, amplitude = 90)
    }

    fun vibrateCorrect() {
        pulse(durationMs = 35L, amplitude = 130)
    }

    fun vibrateError() {
        if (!isEnabledProvider()) return
        val vibrator = vibratorOrNull() ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0L, 45L, 45L, 65L)
                val amplitudes = intArrayOf(0, 180, 0, 180)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0L, 45L, 45L, 65L), -1)
            }
        }
    }

    private fun pulse(durationMs: Long, amplitude: Int) {
        if (!isEnabledProvider()) return
        val vibrator = vibratorOrNull() ?: return
        if (!vibrator.hasVibrator()) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, amplitude))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        }
    }
}
