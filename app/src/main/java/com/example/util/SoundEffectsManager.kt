package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import androidx.annotation.RawRes
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class GameSoundEffect(
    val titleAr: String,
    val emoji: String
) {
    CORRECT_ANSWER("الإجابة الصحيحة", "✅"),
    WRONG_ANSWER("الإجابة الخاطئة", "❌"),
    ANSWER_SELECT("اختيار الإجابة", "👆"),
    QUESTION_START("ظهور السؤال", "✨"),
    QUESTION_REVEAL("كشف الإجابة", "🔍"),
    COUNTDOWN_TICK("تكة العد التنازلي", "⏱️"),
    LAST_SECOND_HEARTBEAT("العد التنازلي العاجل", "💓"),
    TIME_UP("انتهاء الوقت", "⏰"),
    DRUM_ROLL("قرع الطبول للترقب", "🥁"),
    LEVEL_COMPLETE("إكمال المستوى", "🎖️"),
    LEVEL_UP("ترقية المستوى", "⬆️"),
    ACHIEVEMENT_UNLOCKED("فتح إنجاز جديد", "🏅"),
    NEW_RECORD("رقم قياسي جديد", "📈"),
    VICTORY("الفوز والتصفيق", "🏆"),
    GAME_OVER("محاولة جديدة / خسارة", "💪"),
    BUTTON_CLICK("نقرة زر", "🔘"),
    FIREWORKS("الألعاب النارية", "🎆"),
    RANK_PROMOTION("صعود الدوري", "👑")
}

/**
 * Offline-First Premium Game Audio Engine:
 * - SoundPool (USAGE_GAME / CONTENT_TYPE_SONIFICATION) for ultra-low-latency short OGG SFX.
 * - MediaPlayer seamless looping for background suspense/thinking audio (thinking_loop.ogg / _2.ogg).
 * - Anti-repeat randomized variation pools so repeated events sound fresh and organic.
 * - Strict anti-overlap & question-audio cancellation when answering, pausing, or navigating.
 * - Android AudioFocus management + Silent/Vibrate mode awareness + safe lifecycle teardown.
 */
class SoundEffectsManager(context: Context) {

    private val appContext: Context = context.applicationContext

    private val audioManager: AudioManager? = runCatching {
        appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }.getOrNull()

    private val loaderExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "iq-audio-loader").apply { isDaemon = true }
    }

    private val released = AtomicBoolean(false)
    private val lastPlayTimeMs = AtomicLong(0L)
    private val lastMajorOutcomeStreamId = AtomicInteger(0)
    private val activeQuestionStreams = CopyOnWriteArrayList<Int>()
    private val loadedSoundIds = ConcurrentHashMap.newKeySet<Int>()
    private val soundIdByEffect = ConcurrentHashMap<GameSoundEffect, List<Int>>()
    private val lastVariationByEffect = ConcurrentHashMap<GameSoundEffect, Int>()

    private val loopLock = Any()
    private val thinkingGeneration = AtomicInteger(0)
    private var thinkingPlayer: MediaPlayer? = null
    private var thinkingWasPausedByLifecycle = false
    private var thinkingIsPreviewMode = false
    private var lastThinkingVariation = -1

    private val _isThinkingLoopPlaying = MutableStateFlow(false)
    val isThinkingLoopPlaying: StateFlow<Boolean> = _isThinkingLoopPlaying.asStateFlow()

    private var audioFocusRequest: AudioFocusRequest? = null
    private var hasAudioFocus = false
    private val focusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                stopThinkingLoop()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                pauseThinkingLoopInternal(byLifecycle = true)
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                synchronized(loopLock) {
                    val ducked = (musicVolume * 0.28f).coerceIn(0f, 1f)
                    runCatching { thinkingPlayer?.setVolume(ducked, ducked) }
                }
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                synchronized(loopLock) {
                    val vol = effectiveMusicVolume()
                    runCatching { thinkingPlayer?.setVolume(vol, vol) }
                }
                if (thinkingWasPausedByLifecycle) {
                    resumeThinkingLoop()
                }
            }
        }
    }

    private val soundPool: SoundPool? = runCatching {
        SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
            .apply {
                setOnLoadCompleteListener { _, sampleId, status ->
                    if (status == 0) {
                        loadedSoundIds.add(sampleId)
                    }
                }
            }
    }.getOrNull()

    @Volatile
    var isSoundEnabled: Boolean = true

    @Volatile
    var volume: Float = 0.85f

    @Volatile
    var isMusicEnabled: Boolean = true

    @Volatile
    var musicVolume: Float = 0.55f

    @Volatile
    var isMasterMuted: Boolean = false

    private val sampleRate = 22050

    /**
     * Maps every audio event to 1..3 bundled OGG raw resources for randomized non-repetitive playback.
     */
    internal val rawResourcePools: Map<GameSoundEffect, List<Int>> = mapOf(
        GameSoundEffect.CORRECT_ANSWER to listOf(
            R.raw.answer_correct,
            R.raw.answer_correct_2,
            R.raw.answer_correct_3
        ),
        GameSoundEffect.WRONG_ANSWER to listOf(
            R.raw.answer_wrong,
            R.raw.answer_wrong_2,
            R.raw.answer_wrong_3
        ),
        GameSoundEffect.ANSWER_SELECT to listOf(R.raw.answer_select),
        GameSoundEffect.QUESTION_START to listOf(
            R.raw.question_start,
            R.raw.question_start_2
        ),
        GameSoundEffect.QUESTION_REVEAL to listOf(R.raw.question_reveal),
        GameSoundEffect.COUNTDOWN_TICK to listOf(R.raw.timer_tick),
        GameSoundEffect.LAST_SECOND_HEARTBEAT to listOf(R.raw.timer_urgent),
        GameSoundEffect.TIME_UP to listOf(R.raw.timer_end),
        GameSoundEffect.DRUM_ROLL to listOf(R.raw.drum_roll),
        GameSoundEffect.LEVEL_COMPLETE to listOf(R.raw.level_complete),
        GameSoundEffect.LEVEL_UP to listOf(R.raw.level_complete),
        GameSoundEffect.ACHIEVEMENT_UNLOCKED to listOf(R.raw.achievement),
        GameSoundEffect.NEW_RECORD to listOf(R.raw.victory_2, R.raw.achievement),
        GameSoundEffect.VICTORY to listOf(R.raw.victory, R.raw.victory_2),
        GameSoundEffect.GAME_OVER to listOf(R.raw.game_over),
        GameSoundEffect.BUTTON_CLICK to listOf(R.raw.button_click),
        GameSoundEffect.FIREWORKS to listOf(R.raw.answer_correct_3, R.raw.achievement),
        GameSoundEffect.RANK_PROMOTION to listOf(R.raw.victory, R.raw.level_complete)
    )

    internal val thinkingLoopResources: List<Int> = listOf(
        R.raw.thinking_loop,
        R.raw.thinking_loop_2
    )

    init {
        preloadAllShortEffects()
    }

    private fun preloadAllShortEffects() {
        val pool = soundPool ?: return
        runCatching {
            loaderExecutor.execute {
                if (released.get()) return@execute
                val loadedByRes = mutableMapOf<Int, Int>()
                for ((effect, resList) in rawResourcePools) {
                    if (released.get()) return@execute
                    val ids = resList.mapNotNull { resId ->
                        loadedByRes[resId] ?: runCatching {
                            pool.load(appContext, resId, 1)
                        }.getOrNull()?.takeIf { it > 0 }?.also { loadedByRes[resId] = it }
                    }
                    if (ids.isNotEmpty()) {
                        soundIdByEffect[effect] = ids
                    }
                }
            }
        }
    }

    fun configure(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean = this.isMusicEnabled,
        musicVolume: Float = this.musicVolume,
        masterMuted: Boolean = this.isMasterMuted
    ) {
        this.isSoundEnabled = sfxEnabled
        this.volume = sfxVolume.coerceIn(0f, 1f)
        this.isMusicEnabled = musicEnabled
        this.musicVolume = musicVolume.coerceIn(0f, 1f)
        this.isMasterMuted = masterMuted

        if (masterMuted || (!musicEnabled && !thinkingIsPreviewMode)) {
            stopThinkingLoop()
        } else {
            synchronized(loopLock) {
                val vol = effectiveMusicVolume()
                runCatching { thinkingPlayer?.setVolume(vol, vol) }
            }
        }
    }

    /**
     * Anti-repeat randomized picker: never picks the same index twice in a row when poolSize > 1.
     */
    internal fun pickVariationIndex(
        effect: GameSoundEffect,
        poolSize: Int,
        random: Random = Random.Default
    ): Int {
        if (poolSize <= 1) return 0
        val prev = lastVariationByEffect[effect]
        var next = random.nextInt(poolSize)
        if (prev != null && next == prev) {
            next = (prev + 1 + random.nextInt(poolSize - 1)) % poolSize
        }
        lastVariationByEffect[effect] = next
        return next
    }

    fun play(
        effect: GameSoundEffect,
        enabledOverride: Boolean? = null,
        volumeOverride: Float? = null,
        isPreview: Boolean = false
    ) {
        if (released.get()) return
        if (!isPreview && isMasterMuted) return
        val enabled = enabledOverride ?: isSoundEnabled
        if (!isPreview && !enabled) return
        val vol = (volumeOverride ?: volume).coerceIn(0f, 1f)
        if (vol <= 0.01f) return
        if (!isPreview && isDeviceMuted()) return

        val now = System.currentTimeMillis()
        val minGapMs = when (effect) {
            GameSoundEffect.BUTTON_CLICK, GameSoundEffect.ANSWER_SELECT -> 70L
            GameSoundEffect.COUNTDOWN_TICK -> 120L
            GameSoundEffect.LAST_SECOND_HEARTBEAT -> 240L
            else -> 35L
        }
        val prev = lastPlayTimeMs.get()
        if (!isPreview && now - prev < minGapMs &&
            (effect == GameSoundEffect.BUTTON_CLICK || effect == GameSoundEffect.COUNTDOWN_TICK)
        ) {
            return
        }
        lastPlayTimeMs.set(now)

        val pool = soundPool ?: return
        val ids = soundIdByEffect[effect] ?: return
        if (ids.isEmpty()) return

        val variationIdx = pickVariationIndex(effect, ids.size)
        val soundId = ids[variationIdx]

        // Prevent overlapping sounds cleanly:
        // Major outcomes preempt previous major outcome + cancel lingering question ticks/drum-roll
        val isMajorOutcome = effect in setOf(
            GameSoundEffect.CORRECT_ANSWER,
            GameSoundEffect.WRONG_ANSWER,
            GameSoundEffect.TIME_UP,
            GameSoundEffect.LEVEL_COMPLETE,
            GameSoundEffect.LEVEL_UP,
            GameSoundEffect.ACHIEVEMENT_UNLOCKED,
            GameSoundEffect.NEW_RECORD,
            GameSoundEffect.VICTORY,
            GameSoundEffect.GAME_OVER,
            GameSoundEffect.RANK_PROMOTION,
            GameSoundEffect.FIREWORKS
        )
        val isQuestionTransient = effect in setOf(
            GameSoundEffect.QUESTION_START,
            GameSoundEffect.QUESTION_REVEAL,
            GameSoundEffect.COUNTDOWN_TICK,
            GameSoundEffect.LAST_SECOND_HEARTBEAT,
            GameSoundEffect.DRUM_ROLL,
            GameSoundEffect.ANSWER_SELECT
        )

        if (isMajorOutcome) {
            stopActiveQuestionSfxStreams()
            val prevMajor = lastMajorOutcomeStreamId.getAndSet(0)
            if (prevMajor != 0) {
                runCatching { pool.stop(prevMajor) }
            }
        }

        // Only play if SoundPool has finished decoding the OGG buffer
        if (loadedSoundIds.isNotEmpty() && !loadedSoundIds.contains(soundId)) {
            return
        }

        val priority = if (isMajorOutcome) 2 else 1
        val streamId = runCatching {
            pool.play(soundId, vol, vol, priority, 0, 1.0f)
        }.getOrDefault(0)

        if (streamId != 0) {
            if (isMajorOutcome) {
                lastMajorOutcomeStreamId.set(streamId)
            } else if (isQuestionTransient) {
                activeQuestionStreams.add(streamId)
                if (activeQuestionStreams.size > 8) {
                    activeQuestionStreams.removeAt(0)
                }
            }
        }
    }

    /**
     * Starts the seamless background suspense/thinking loop if enabled and not already running.
     * Avoids restarting unnecessarily when already playing.
     */
    fun startThinkingLoop(forcePreview: Boolean = false) {
        if (released.get()) return
        if (!forcePreview && (isMasterMuted || !isMusicEnabled || isDeviceMuted())) return
        val vol = if (forcePreview) musicVolume.coerceAtLeast(0.45f) else effectiveMusicVolume()
        if (vol <= 0.01f) return

        synchronized(loopLock) {
            val existing = thinkingPlayer
            if (existing != null && !forcePreview) {
                val playing = runCatching { existing.isPlaying }.getOrDefault(false)
                if (playing) {
                    // Already playing cleanly — do not restart unnecessarily!
                    runCatching { existing.setVolume(vol, vol) }
                    return
                }
            }
            stopThinkingLoopLocked()
        }

        val gen = thinkingGeneration.incrementAndGet()
        val resId = pickThinkingLoopRes()
        _isThinkingLoopPlaying.value = true

        // Offload MediaPlayer creation off Main Thread so UI & quiz transitions stay 60fps
        runCatching {
            loaderExecutor.execute {
                if (released.get() || thinkingGeneration.get() != gen) return@execute
                if (!forcePreview && (isMasterMuted || !isMusicEnabled || isDeviceMuted())) {
                    _isThinkingLoopPlaying.value = false
                    return@execute
                }
                val player = runCatching {
                    MediaPlayer.create(appContext, resId)?.apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        isLooping = true
                        setVolume(vol, vol)
                    }
                }.getOrNull()

                synchronized(loopLock) {
                    if (released.get() || thinkingGeneration.get() != gen || player == null) {
                        runCatching { player?.release() }
                        if (thinkingGeneration.get() == gen) {
                            _isThinkingLoopPlaying.value = false
                        }
                        return@synchronized
                    }
                    stopThinkingLoopLocked(incrementGen = false)
                    requestTransientAudioFocus()
                    val started = runCatching {
                        player.start()
                        true
                    }.getOrDefault(false)
                    if (started) {
                        thinkingPlayer = player
                        thinkingWasPausedByLifecycle = false
                        thinkingIsPreviewMode = forcePreview
                        _isThinkingLoopPlaying.value = true
                    } else {
                        runCatching { player.release() }
                        abandonAudioFocus()
                        _isThinkingLoopPlaying.value = false
                    }
                }
            }
        }.onFailure {
            _isThinkingLoopPlaying.value = false
        }
    }

    @RawRes
    internal fun pickThinkingLoopRes(random: Random = Random.Default): Int {
        if (thinkingLoopResources.size <= 1) return thinkingLoopResources.first()
        var idx = random.nextInt(thinkingLoopResources.size)
        if (idx == lastThinkingVariation) {
            idx = (lastThinkingVariation + 1) % thinkingLoopResources.size
        }
        lastThinkingVariation = idx
        return thinkingLoopResources[idx]
    }

    fun toggleThinkingLoopPreview(): Boolean {
        return if (_isThinkingLoopPlaying.value) {
            stopThinkingLoop()
            false
        } else {
            startThinkingLoop(forcePreview = true)
            _isThinkingLoopPlaying.value
        }
    }

    fun pauseThinkingLoop() {
        pauseThinkingLoopInternal(byLifecycle = true)
    }

    private fun pauseThinkingLoopInternal(byLifecycle: Boolean) {
        synchronized(loopLock) {
            val player = thinkingPlayer ?: return
            val playing = runCatching { player.isPlaying }.getOrDefault(false)
            if (playing) {
                runCatching { player.pause() }
                if (byLifecycle) {
                    thinkingWasPausedByLifecycle = true
                }
                _isThinkingLoopPlaying.value = false
            }
        }
    }

    fun resumeThinkingLoop() {
        if (released.get() || isMasterMuted || (!isMusicEnabled && !thinkingIsPreviewMode) || isDeviceMuted()) {
            return
        }
        synchronized(loopLock) {
            val player = thinkingPlayer ?: return
            if (!thinkingWasPausedByLifecycle) return
            val vol = effectiveMusicVolume()
            if (vol <= 0.01f) return
            runCatching {
                requestTransientAudioFocus()
                player.setVolume(vol, vol)
                player.start()
                thinkingWasPausedByLifecycle = false
                _isThinkingLoopPlaying.value = true
            }
        }
    }

    fun stopThinkingLoop() {
        synchronized(loopLock) {
            stopThinkingLoopLocked()
        }
    }

    private fun stopThinkingLoopLocked(incrementGen: Boolean = true) {
        if (incrementGen) {
            thinkingGeneration.incrementAndGet()
        }
        val player = thinkingPlayer
        thinkingPlayer = null
        thinkingWasPausedByLifecycle = false
        thinkingIsPreviewMode = false
        _isThinkingLoopPlaying.value = false
        if (player != null) {
            runCatching {
                if (player.isPlaying) player.stop()
            }
            runCatching { player.reset() }
            runCatching { player.release() }
        }
        abandonAudioFocus()
    }

    /**
     * Immediately stops all active question audio: thinking loop + countdown/question SFX streams.
     */
    fun stopQuestionAudio() {
        stopThinkingLoop()
        stopActiveQuestionSfxStreams()
    }

    private fun stopActiveQuestionSfxStreams() {
        val pool = soundPool ?: return
        val snapshot = activeQuestionStreams.toList()
        activeQuestionStreams.clear()
        for (streamId in snapshot) {
            runCatching { pool.stop(streamId) }
        }
    }

    fun stopAllAudio() {
        stopQuestionAudio()
        val pool = soundPool
        val major = lastMajorOutcomeStreamId.getAndSet(0)
        if (pool != null && major != 0) {
            runCatching { pool.stop(major) }
        }
    }

    private fun effectiveMusicVolume(): Float {
        if (isMasterMuted || !isMusicEnabled) return 0f
        return musicVolume.coerceIn(0f, 1f)
    }

    private fun requestTransientAudioFocus() {
        val am = audioManager ?: return
        if (hasAudioFocus) return
        runCatching {
            val result = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK
                )
            }
            hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        }
    }

    private fun abandonAudioFocus() {
        val am = audioManager ?: return
        if (!hasAudioFocus) return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(focusChangeListener)
            }
        }
        hasAudioFocus = false
    }

    fun isDeviceMuted(): Boolean {
        val am = audioManager ?: return false
        return runCatching {
            val ringer = am.ringerMode
            ringer == AudioManager.RINGER_MODE_SILENT || ringer == AudioManager.RINGER_MODE_VIBRATE
        }.getOrDefault(false)
    }

    /**
     * Kept for deterministic unit-test verification and diagnostic waveform generation.
     */
    internal fun buildWaveform(effect: GameSoundEffect, vol: Float): ShortArray {
        val notes: List<Pair<Double, Int>> = when (effect) {
            GameSoundEffect.CORRECT_ANSWER -> listOf(523.25 to 75, 659.25 to 80, 783.99 to 130)
            GameSoundEffect.WRONG_ANSWER -> listOf(330.0 to 110, 261.63 to 150)
            GameSoundEffect.ANSWER_SELECT -> listOf(740.0 to 45)
            GameSoundEffect.QUESTION_START -> listOf(587.33 to 60, 880.0 to 90)
            GameSoundEffect.QUESTION_REVEAL -> listOf(659.25 to 60, 987.77 to 110)
            GameSoundEffect.COUNTDOWN_TICK -> listOf(880.0 to 38)
            GameSoundEffect.LAST_SECOND_HEARTBEAT -> listOf(140.0 to 65, 0.0 to 45, 118.0 to 85)
            GameSoundEffect.TIME_UP -> listOf(440.0 to 110, 349.23 to 110, 293.66 to 170)
            GameSoundEffect.DRUM_ROLL -> listOf(200.0 to 50, 210.0 to 50, 220.0 to 60)
            GameSoundEffect.LEVEL_COMPLETE,
            GameSoundEffect.LEVEL_UP -> listOf(523.25 to 70, 659.25 to 70, 783.99 to 75, 1046.5 to 170)
            GameSoundEffect.ACHIEVEMENT_UNLOCKED -> listOf(587.33 to 70, 880.0 to 90, 1174.66 to 150)
            GameSoundEffect.NEW_RECORD -> listOf(523.25 to 65, 659.25 to 65, 783.99 to 65, 987.77 to 75, 1046.5 to 180)
            GameSoundEffect.VICTORY -> listOf(523.25 to 80, 659.25 to 80, 783.99 to 80, 1046.5 to 110, 783.99 to 75, 1046.5 to 200)
            GameSoundEffect.GAME_OVER -> listOf(392.0 to 100, 349.23 to 100, 293.66 to 140)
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
                val attack = (norm / 0.08).coerceAtMost(1.0)
                val decay = exp(-3.4 * norm)
                val env = attack * decay
                val sample = (sin(2.0 * PI * freq * t) * 0.8 + sin(4.0 * PI * freq * t) * 0.2) * env * gain
                buffer[cursor++] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
        }
        return buffer
    }

    fun release() {
        if (released.compareAndSet(false, true)) {
            stopAllAudio()
            runCatching { soundPool?.release() }
            loadedSoundIds.clear()
            soundIdByEffect.clear()
            runCatching { loaderExecutor.shutdownNow() }
        }
    }
}
