package com.example.util

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

class AudioHapticService(context: Context) {

    @Volatile
    private var toneGenerator: ToneGenerator? = null

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private fun ensureToneGenerator(): ToneGenerator? {
        val current = toneGenerator
        if (current != null) return current
        return synchronized(this) {
            toneGenerator ?: runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            }.getOrNull().also { toneGenerator = it }
        }
    }

    private fun playTone(enabled: Boolean, toneType: Int, durationMs: Int) {
        if (!enabled) return
        runCatching {
            ensureToneGenerator()?.startTone(toneType, durationMs)
        }
    }

    fun playCorrectSound(enabled: Boolean) = playTone(enabled, ToneGenerator.TONE_PROP_BEEP2, 180)
    fun playWrongSound(enabled: Boolean) = playTone(enabled, ToneGenerator.TONE_PROP_NACK, 250)
    fun playLevelUpSound(enabled: Boolean) = playTone(enabled, ToneGenerator.TONE_PROP_PROMPT, 300)
    fun playTimerWarningSound(enabled: Boolean) = playTone(enabled, ToneGenerator.TONE_PROP_BEEP, 80)
    fun playCelebrationSound(enabled: Boolean) = playTone(enabled, ToneGenerator.TONE_PROP_ACK, 400)

    fun vibrateSuccess(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(80, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(80)
            }
        }
    }

    fun vibrateFailure(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            val timings = longArrayOf(0, 70, 50, 90)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    fun vibrateLevelUp(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            val timings = longArrayOf(0, 100, 50, 100, 50, 150)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    fun release() {
        synchronized(this) {
            runCatching { toneGenerator?.release() }
            toneGenerator = null
        }
    }
}
