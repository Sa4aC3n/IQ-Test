package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class GameSoundEffect {
    CORRECT_ANSWER,
    WRONG_ANSWER,
    COUNTDOWN_TICK,
    LAST_SECOND_HEARTBEAT,
    TIME_UP,
    LEVEL_UP,
    ACHIEVEMENT_UNLOCKED,
    NEW_RECORD,
    VICTORY,
    BUTTON_CLICK,
    FIREWORKS,
    RANK_PROMOTION
}

/**
 * Centralized, zero-bloat procedural Audio Experience Manager:
 * - Synthesizes crisp, short original PCM chimes/arpeggios/heartbeats on demand (no heavy audio files).
 * - Runs asynchronously on a single dedicated audio worker thread (zero Main Thread I/O or overlap).
 * - Respects user mute toggle, independent volume (0f..1f), and Android device Silent/Vibrate ringer mode.
 * - Releases resources cleanly on lifecycle teardown.
 */
class SoundEffectsManager(context: Context) {

    private val audioManager: AudioManager? = runCatching {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "iq-sound-fx").apply { isDaemon = true }
    }

    private val released = AtomicBoolean(false)
    private val lastPlayTimeMs = AtomicLong(0L)

    @Volatile
    private var activeTrack: AudioTrack? = null

    @Volatile
    var isSoundEnabled: Boolean = true

    @Volatile
    var volume: Float = 0.85f

    private val sampleRate = 22050

    fun play(effect: GameSoundEffect, enabledOverride: Boolean? = null, volumeOverride: Float? = null) {
        if (released.get()) return
        val enabled = enabledOverride ?: isSoundEnabled
        if (!enabled) return
        val vol = (volumeOverride ?: volume).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        if (isDeviceMuted()) return

        // Anti-overlap throttle for rapid ticks/clicks (major celebration sounds always preempt cleanly)
        val now = System.currentTimeMillis()
        val minGapMs = when (effect) {
            GameSoundEffect.BUTTON_CLICK, GameSoundEffect.COUNTDOWN_TICK -> 90L
            GameSoundEffect.LAST_SECOND_HEARTBEAT -> 250L
            else -> 40L
        }
        val prev = lastPlayTimeMs.get()
        if (now - prev < minGapMs && (effect == GameSoundEffect.BUTTON_CLICK || effect == GameSoundEffect.COUNTDOWN_TICK)) {
            return
        }
        lastPlayTimeMs.set(now)

        runCatching {
            executor.execute {
                if (released.get()) return@execute
                playSynthesized(effect, vol)
            }
        }
    }

    fun isDeviceMuted(): Boolean {
        val am = audioManager ?: return false
        return runCatching {
            val ringer = am.ringerMode
            ringer == AudioManager.RINGER_MODE_SILENT || ringer == AudioManager.RINGER_MODE_VIBRATE
        }.getOrDefault(false)
    }

    private fun playSynthesized(effect: GameSoundEffect, vol: Float) {
        val pcm = buildWaveform(effect, vol)
        if (pcm.isEmpty()) return

        runCatching {
            stopActiveTrack()
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(pcm.size * 2)

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            if (track.state != AudioTrack.STATE_INITIALIZED) {
                track.release()
                return
            }

            activeTrack = track
            track.write(pcm, 0, pcm.size)
            track.play()
        }
    }

    private fun stopActiveTrack() {
        val prev = activeTrack ?: return
        activeTrack = null
        runCatching {
            if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) {
                prev.stop()
            }
            prev.release()
        }
    }

    internal fun buildWaveform(effect: GameSoundEffect, vol: Float): ShortArray {
        val notes: List<Pair<Double, Int>> = when (effect) {
            GameSoundEffect.CORRECT_ANSWER -> listOf(523.25 to 75, 659.25 to 80, 783.99 to 130)
            GameSoundEffect.WRONG_ANSWER -> listOf(330.0 to 110, 261.63 to 150) // Gentle encouraging dip
            GameSoundEffect.COUNTDOWN_TICK -> listOf(880.0 to 38)
            GameSoundEffect.LAST_SECOND_HEARTBEAT -> listOf(140.0 to 65, 0.0 to 45, 118.0 to 85)
            GameSoundEffect.TIME_UP -> listOf(440.0 to 110, 349.23 to 110, 293.66 to 170)
            GameSoundEffect.LEVEL_UP -> listOf(523.25 to 70, 659.25 to 70, 783.99 to 75, 1046.5 to 170)
            GameSoundEffect.ACHIEVEMENT_UNLOCKED -> listOf(587.33 to 70, 880.0 to 90, 1174.66 to 150)
            GameSoundEffect.NEW_RECORD -> listOf(523.25 to 65, 659.25 to 65, 783.99 to 65, 987.77 to 75, 1046.5 to 180)
            GameSoundEffect.VICTORY -> listOf(523.25 to 80, 659.25 to 80, 783.99 to 80, 1046.5 to 110, 783.99 to 75, 1046.5 to 200)
            GameSoundEffect.BUTTON_CLICK -> listOf(720.0 to 26)
            GameSoundEffect.FIREWORKS -> listOf(987.77 to 50, 1318.51 to 55, 1567.98 to 95)
            GameSoundEffect.RANK_PROMOTION -> listOf(440.0 to 70, 554.37 to 70, 659.25 to 80, 880.0 to 180)
        }

        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val buffer = ShortArray(totalSamples)
        var cursor = 0
        val gain = (Short.MAX_VALUE * 0.42 * vol.toDouble()).coerceIn(0.0, Short.MAX_VALUE.toDouble())

        for ((freq, durationMs) in notes) {
            val count = (sampleRate * durationMs) / 1000
            for (i in 0 until count) {
                if (cursor >= buffer.size) break
                if (freq <= 0.0) {
                    buffer[cursor++] = 0
                    continue
                }
                val t = i.toDouble() / sampleRate.toDouble()
                val norm = i.toDouble() / count.coerceAtLeast(1).toDouble()
                // Smooth attack + exponential decay envelope prevents pops/clicks
                val attack = (norm / 0.08).coerceAtMost(1.0)
                val decay = exp(-3.4 * norm)
                val env = attack * decay
                // Soft fundamental + warm 2nd harmonic
                val sample = (sin(2.0 * PI * freq * t) * 0.8 + sin(4.0 * PI * freq * t) * 0.2) * env * gain
                buffer[cursor++] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return buffer
    }

    fun release() {
        if (released.compareAndSet(false, true)) {
            stopActiveTrack()
            runCatching { executor.shutdownNow() }
        }
    }
}
