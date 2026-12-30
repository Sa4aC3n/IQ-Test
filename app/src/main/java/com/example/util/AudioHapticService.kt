package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.flow.StateFlow

/**
 * Unified Audio + Haptic Experience Coordinator backed by SoundEffectsManager
 * (SoundPool for short OGG SFX + MediaPlayer for seamless background thinking loops).
 */
class AudioHapticService(context: Context) {

    val soundManager = SoundEffectsManager(context)
    val isThinkingLoopPlaying: StateFlow<Boolean> = soundManager.isThinkingLoopPlaying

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
        soundManager.configure(
            sfxEnabled = enabled,
            sfxVolume = volume
        )
    }

    fun configureAudio(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float,
        masterMuted: Boolean
    ) {
        soundManager.configure(
            sfxEnabled = sfxEnabled,
            sfxVolume = sfxVolume,
            musicEnabled = musicEnabled,
            musicVolume = musicVolume,
            masterMuted = masterMuted
        )
    }

    fun playEffect(effect: GameSoundEffect, enabled: Boolean, volume: Float = soundManager.volume) {
        soundManager.play(effect, enabledOverride = enabled, volumeOverride = volume)
    }

    fun previewEffect(effect: GameSoundEffect) {
        soundManager.play(effect, enabledOverride = true, volumeOverride = soundManager.volume.coerceAtLeast(0.55f), isPreview = true)
    }

    fun toggleThinkingLoopPreview(): Boolean = soundManager.toggleThinkingLoopPreview()

    fun startThinkingLoop() = soundManager.startThinkingLoop(forcePreview = false)
    fun pauseThinkingLoop() = soundManager.pauseThinkingLoop()
    fun resumeThinkingLoop() = soundManager.resumeThinkingLoop()
    fun stopThinkingLoop() = soundManager.stopThinkingLoop()
    fun stopQuestionAudio() = soundManager.stopQuestionAudio()
    fun stopAllAudio() = soundManager.stopAllAudio()

    fun playCorrectSound(enabled: Boolean) = soundManager.play(GameSoundEffect.CORRECT_ANSWER, enabled)
    fun playWrongSound(enabled: Boolean) = soundManager.play(GameSoundEffect.WRONG_ANSWER, enabled)
    fun playAnswerSelectSound(enabled: Boolean) = soundManager.play(GameSoundEffect.ANSWER_SELECT, enabled)
    fun playQuestionStartSound(enabled: Boolean) = soundManager.play(GameSoundEffect.QUESTION_START, enabled)
    fun playAnswerRevealSound(enabled: Boolean) = soundManager.play(GameSoundEffect.QUESTION_REVEAL, enabled)
    fun playDrumRollSound(enabled: Boolean) = soundManager.play(GameSoundEffect.DRUM_ROLL, enabled)
    fun playLevelCompleteSound(enabled: Boolean) = soundManager.play(GameSoundEffect.LEVEL_COMPLETE, enabled)
    fun playLevelUpSound(enabled: Boolean) = soundManager.play(GameSoundEffect.LEVEL_UP, enabled)
    fun playTimerWarningSound(enabled: Boolean) = soundManager.play(GameSoundEffect.COUNTDOWN_TICK, enabled)
    fun playLastSecondHeartbeat(enabled: Boolean) = soundManager.play(GameSoundEffect.LAST_SECOND_HEARTBEAT, enabled)
    fun playTimeUpSound(enabled: Boolean) = soundManager.play(GameSoundEffect.TIME_UP, enabled)
    fun playCelebrationSound(enabled: Boolean) = soundManager.play(GameSoundEffect.VICTORY, enabled)
    fun playGameOverSound(enabled: Boolean) = soundManager.play(GameSoundEffect.GAME_OVER, enabled)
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
