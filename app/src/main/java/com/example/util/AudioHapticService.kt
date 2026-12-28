package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Unified Audio + Haptic Experience Coordinator backed by SoundEffectsManager.
 * Preserves all existing method names while adding volume, Last-Second heartbeat,
 * Fireworks, Achievement, Victory, New Record, and Rank Promotion effects.
 */
class AudioHapticService(context: Context) {

    val soundManager = SoundEffectsManager(context)

    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    fun configureAudio(enabled: Boolean, volume: Float) {
        soundManager.isSoundEnabled = enabled
        soundManager.volume = volume.coerceIn(0f, 1f)
    }

    fun playEffect(effect: GameSoundEffect, enabled: Boolean, volume: Float = soundManager.volume) {
        soundManager.play(effect, enabledOverride = enabled, volumeOverride = volume)
    }

    fun playCorrectSound(enabled: Boolean) = soundManager.play(GameSoundEffect.CORRECT_ANSWER, enabled)
    fun playWrongSound(enabled: Boolean) = soundManager.play(GameSoundEffect.WRONG_ANSWER, enabled)
    fun playLevelUpSound(enabled: Boolean) = soundManager.play(GameSoundEffect.LEVEL_UP, enabled)
    fun playTimerWarningSound(enabled: Boolean) = soundManager.play(GameSoundEffect.COUNTDOWN_TICK, enabled)
    fun playLastSecondHeartbeat(enabled: Boolean) = soundManager.play(GameSoundEffect.LAST_SECOND_HEARTBEAT, enabled)
    fun playTimeUpSound(enabled: Boolean) = soundManager.play(GameSoundEffect.TIME_UP, enabled)
    fun playCelebrationSound(enabled: Boolean) = soundManager.play(GameSoundEffect.VICTORY, enabled)
    fun playFireworksSound(enabled: Boolean) = soundManager.play(GameSoundEffect.FIREWORKS, enabled)
    fun playAchievementSound(enabled: Boolean) = soundManager.play(GameSoundEffect.ACHIEVEMENT_UNLOCKED, enabled)
    fun playNewRecordSound(enabled: Boolean) = soundManager.play(GameSoundEffect.NEW_RECORD, enabled)
    fun playRankPromotionSound(enabled: Boolean) = soundManager.play(GameSoundEffect.RANK_PROMOTION, enabled)
    fun playButtonClick(enabled: Boolean) = soundManager.play(GameSoundEffect.BUTTON_CLICK, enabled)

    fun vibrateTick(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(25, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(25)
            }
        }
    }

    fun vibrateSuccess(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(70, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(70)
            }
        }
    }

    fun vibrateFailure(enabled: Boolean) {
        if (!enabled) return
        val vib = vibrator ?: return
        runCatching {
            val timings = longArrayOf(0, 60, 45, 80)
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
            val timings = longArrayOf(0, 90, 45, 90, 45, 140)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        }
    }

    fun release() {
        soundManager.release()
    }
}
