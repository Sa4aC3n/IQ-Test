package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.generator.QuestionEngine
import com.example.data.local.AchievementEntity
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.DailyMissionEntity
import com.example.data.local.FavoriteQuestionEntity
import com.example.data.local.HallOfFameEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.MistakeEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.questionBank.PackImportResult
import com.example.data.questionBank.QuestionPackInfo
import com.example.data.questionBank.QuestionRepository
import com.example.data.repository.AppRepository
import com.example.data.repository.QuestionBank
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.LeagueTier
import com.example.domain.model.LevelCompletionOutcome
import com.example.domain.model.Question
import com.example.domain.model.QuestionAnswerResult
import com.example.domain.model.QuizCategory
import com.example.domain.model.QuizEvaluation
import com.example.domain.model.QuizGameMode
import com.example.util.AudioHapticService
import com.example.util.DailyNotificationHelper
import com.example.util.DailyReminderScheduler
import com.example.util.GameSoundEffect
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.ceil

sealed interface ScreenDestination {
    data object Splash : ScreenDestination
    data object Registration : ScreenDestination
    data object Home : ScreenDestination
    data object Levels : ScreenDestination
    data class Quiz(val category: QuizCategory, val isDailyChallenge: Boolean = false) : ScreenDestination
    data class Result(val historyId: Long = 0) : ScreenDestination
    data object Rewards : ScreenDestination
    data object History : ScreenDestination
    data object Settings : ScreenDestination
    data object ProfileEdit : ScreenDestination
}

enum class MemoryPhase {
    MEMORIZING,
    RECALLING
}

data class QuizSessionState(
    val gameMode: QuizGameMode = QuizGameMode.STANDARD,
    val category: QuizCategory = QuizCategory.COMPREHENSIVE,
    val isDailyChallenge: Boolean = false,
    val isPracticeMode: Boolean = false,
    val isFavoritesReview: Boolean = false,
    val isBossBattle: Boolean = false,
    val isTimeWarpMode: Boolean = false,
    val showBossIntro: Boolean = false,
    val bossDefeated: Boolean = false,
    val challengeCode: String = "",
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val currentDifficulty: DifficultyLevel = DifficultyLevel.EASY,
    val consecutiveCorrect: Int = 0,
    val consecutiveWrong: Int = 0,
    val answerStreak: Int = 0,
    val maxAnswerStreak: Int = 0,
    val lastSecondSavesCount: Int = 0,
    val highestDifficultyReached: DifficultyLevel = DifficultyLevel.EASY,
    val remainingTimeSeconds: Int = 30,
    val totalTimeForQuestion: Int = 30,
    val isPaused: Boolean = false,
    val isAnswerSubmitted: Boolean = false,
    val selectedOptionIndex: Int? = null,
    val isTimedOut: Boolean = false,
    val results: List<QuestionAnswerResult> = emptyList(),
    val totalScoreAccumulated: Int = 0,
    val sessionXpAccumulated: Int = 0,
    val finalXpEarned: Int = 0,
    val dailyBonusPoints: Int = 0,
    val achievementBonusPoints: Int = 0,
    val bossVictoryBonusXp: Int = 0,
    val previousBestScore: Int = 0,
    val previousAttemptAccuracyPct: Int? = null,
    val isNewRecord: Boolean = false,
    val leveledUpTo: Int? = null,
    val promotedToLeague: LeagueTier? = null,
    val adaptiveMessage: String? = null,
    val encouragementMessage: String? = null,
    val streakMilestoneMessage: String? = null,
    val lastQuestionWasLastSecondSave: Boolean = false,
    val lastQuestionXpEarned: Int = 0,
    val fireworksBurstKey: Int = 0,
    val isQuizFinished: Boolean = false,
    val evaluation: QuizEvaluation? = null,
    val unlockedBadgesInThisSession: List<String> = emptyList(),
    val memoryPhase: MemoryPhase = MemoryPhase.RECALLING,
    val memoryCountdownRemaining: Int = 0,
    val memoryTotalCountdown: Int = 0,
    val questionStartTimestampMs: Long = 0L,
    val lastResponseTimeMs: Long = 0L,
    val lastSpeedTitleAr: String = "",
    val averageResponseTimeSeconds: Float = 0f,
    val rapidRetrievalCount: Int = 0,
    val isBlitzMode: Boolean = false,
    val isMistakesReview: Boolean = false,
    val cognitiveCoachAdvice: String? = null,
    val hintsRemaining: Int = 3,
    val eliminatedOptionIndices: Set<Int> = emptySet(),
    val activeLevelNumber: Int? = null,
    val levelTitleAr: String = "",
    val levelPassThresholdPct: Int = 60,
    val levelOutcome: LevelCompletionOutcome? = null,
    val categoryStageNumber: Int = 1
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val BLITZ_TIME_LIMIT_SECONDS = 7
        const val BLITZ_BASE_POINTS = 25
        const val DEFAULT_HINTS_PER_SESSION = 3
    }

    private val repository = AppRepository.getInstance(application)
    private val questionRepository = QuestionRepository.getInstance(application)
    val audioHaptic = AudioHapticService(application)

    val userProfile: StateFlow<UserProfileEntity?> = repository.userProfileFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val quizHistory: StateFlow<List<QuizHistoryEntity>> = repository.quizHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val challengeHistory: StateFlow<List<ChallengeHistoryEntity>> = repository.challengeHistoryFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val achievements: StateFlow<List<AchievementEntity>> = repository.achievementsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val mistakes: StateFlow<List<MistakeEntity>> = repository.mistakesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<FavoriteQuestionEntity>> = repository.favoritesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todayMissions: StateFlow<List<DailyMissionEntity>> = repository.todayMissionsFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val hallOfFame: StateFlow<List<HallOfFameEntity>> = repository.hallOfFameFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val levelProgressList: StateFlow<List<LevelProgressEntity>> = repository.levelProgressFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val isThinkingLoopPlaying: StateFlow<Boolean> = audioHaptic.isThinkingLoopPlaying

    val favoriteQuestionIds: StateFlow<Set<String>> = favorites
        .map { list -> list.map { it.questionId }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val hasSavedSession: StateFlow<Boolean> = repository.savedSessionFlow
        .map { it != null && it.sessionJson.isNotBlank() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isQuestionBankReady: StateFlow<Boolean> = questionRepository.isLoaded
    val packSummaries: StateFlow<List<QuestionPackInfo>> = questionRepository.packSummaries

    val categoryQuestionCounts: StateFlow<Map<QuizCategory, Int>> = combine(
        questionRepository.isLoaded,
        questionRepository.packSummaries,
        userProfile
    ) { loaded, _, profile ->
        if (!loaded) emptyMap()
        else questionRepository.getCategoryQuestionCounts(profile?.calculatedAge ?: 12)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val isDailyChallengeCompletedToday: StateFlow<Boolean> = combine(challengeHistory, userProfile) { challenges, profile ->
        val today = AppRepository.getTodayDateString()
        challenges.any { it.challengeDate == today } || profile?.lastDailyChallengeDate == today
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    private val _currentScreen = MutableStateFlow<ScreenDestination>(ScreenDestination.Splash)
    val currentScreen: StateFlow<ScreenDestination> = _currentScreen.asStateFlow()

    private val _quizState = MutableStateFlow(QuizSessionState())
    val quizState: StateFlow<QuizSessionState> = _quizState.asStateFlow()

    private var timerJob: Job? = null
    private var startSessionJob: Job? = null
    private var persistSnapshotJob: Job? = null
    private val snapshotMutex = Mutex()
    private var timerDeadlineElapsedMs: Long = 0L
    private var pausedRemainingMs: Long = 0L
    private val sessionFinishGuard = AtomicBoolean(false)
    private var lastLevelLaunchMonoMs: Long = 0L

    private fun monotonicNowMs(): Long = System.nanoTime() / 1_000_000L

    init {
        viewModelScope.launch {
            repository.initDefaultDataIfNeeded()
            val profile = repository.getUserProfile()
            if (profile != null) {
                audioHaptic.configureAudio(
                    sfxEnabled = profile.isSoundEnabled,
                    sfxVolume = profile.soundVolume,
                    musicEnabled = profile.isAmbientMusicEnabled,
                    musicVolume = profile.musicVolume,
                    masterMuted = profile.isMasterMuted
                )
            }
            if (profile?.isDailyReminderEnabled != false) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            }
        }
        viewModelScope.launch {
            userProfile.collect { p ->
                if (p != null) {
                    audioHaptic.configureAudio(
                        sfxEnabled = p.isSoundEnabled,
                        sfxVolume = p.soundVolume,
                        musicEnabled = p.isAmbientMusicEnabled,
                        musicVolume = p.musicVolume,
                        masterMuted = p.isMasterMuted
                    )
                }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            questionRepository.ensureLoaded()
        }
    }

    override fun onCleared() {
        super.onCleared()
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.release()
        DailyNotificationHelper.stopPreviewSound()
    }

    fun onAppBackgrounded() {
        audioHaptic.pauseThinkingLoop()
        if (_currentScreen.value is ScreenDestination.Quiz) {
            pauseQuiz()
        } else {
            audioHaptic.stopThinkingLoop()
        }
    }

    fun onAppForegrounded() {
        val state = _quizState.value
        if (_currentScreen.value is ScreenDestination.Quiz &&
            !state.isPaused &&
            !state.isQuizFinished &&
            !state.isAnswerSubmitted &&
            !state.showBossIntro &&
            state.memoryPhase == MemoryPhase.RECALLING
        ) {
            audioHaptic.resumeThinkingLoop()
        }
    }

    fun navigateTo(destination: ScreenDestination) {
        if (destination !is ScreenDestination.Quiz) {
            startSessionJob?.cancel()
            timerJob?.cancel()
            audioHaptic.stopQuestionAudio()
        }
        if (_currentScreen.value is ScreenDestination.Settings && destination !is ScreenDestination.Settings) {
            audioHaptic.stopThinkingLoop()
            DailyNotificationHelper.stopPreviewSound()
        }
        _currentScreen.value = destination
    }

    fun navigateBack(): Boolean {
        return when (_currentScreen.value) {
            is ScreenDestination.ProfileEdit -> {
                navigateTo(ScreenDestination.Settings)
                true
            }
            is ScreenDestination.Result -> {
                if (_quizState.value.activeLevelNumber != null) {
                    navigateTo(ScreenDestination.Levels)
                } else {
                    navigateTo(ScreenDestination.Home)
                }
                true
            }
            is ScreenDestination.Levels,
            is ScreenDestination.Settings,
            is ScreenDestination.Rewards,
            is ScreenDestination.History -> {
                navigateTo(ScreenDestination.Home)
                true
            }
            else -> false
        }
    }

    fun registerUser(name: String, birthYear: Int, birthMonth: Int, birthDay: Int) {
        viewModelScope.launch {
            val savedProfile = repository.createOrUpdateProfile(
                name = name.trim(),
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay
            )
            if (savedProfile.isDailyReminderEnabled) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            } else {
                DailyReminderScheduler.cancelDailyReminder(getApplication())
            }
            _currentScreen.value = ScreenDestination.Home
        }
    }

    fun updateSettings(sound: Boolean, vibration: Boolean, darkMode: Boolean, dailyReminder: Boolean = true) {
        viewModelScope.launch {
            audioHaptic.configureAudio(sound, userProfile.value?.soundVolume ?: 0.85f)
            repository.updateSettings(sound, vibration, darkMode, dailyReminder)
            if (dailyReminder) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            } else {
                DailyReminderScheduler.cancelDailyReminder(getApplication())
            }
        }
    }

    fun updateSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        val p = userProfile.value
        audioHaptic.configureAudio(
            sfxEnabled = p?.isSoundEnabled ?: true,
            sfxVolume = clamped,
            musicEnabled = p?.isAmbientMusicEnabled ?: true,
            musicVolume = p?.musicVolume ?: 0.55f,
            masterMuted = p?.isMasterMuted ?: false
        )
        viewModelScope.launch {
            repository.updateSoundVolume(clamped)
        }
    }

    fun updateAudioPreferences(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float,
        masterMuted: Boolean
    ) {
        val safeSfx = sfxVolume.coerceIn(0f, 1f)
        val safeMusic = musicVolume.coerceIn(0f, 1f)
        audioHaptic.configureAudio(
            sfxEnabled = sfxEnabled,
            sfxVolume = safeSfx,
            musicEnabled = musicEnabled,
            musicVolume = safeMusic,
            masterMuted = masterMuted
        )
        viewModelScope.launch {
            repository.updateAudioPreferences(
                sfxEnabled = sfxEnabled,
                sfxVolume = safeSfx,
                musicEnabled = musicEnabled,
                musicVolume = safeMusic,
                masterMuted = masterMuted
            )
        }
    }

    fun previewSoundEffect(effect: GameSoundEffect) {
        audioHaptic.previewEffect(effect)
    }

    fun toggleThinkingLoopPreview(): Boolean {
        return audioHaptic.toggleThinkingLoopPreview()
    }

    fun playButtonClickSound() {
        audioHaptic.playButtonClick(userProfile.value?.isSoundEnabled ?: true)
    }

    fun updateThemeMode(themeMode: String) {
        viewModelScope.launch {
            repository.updateThemeMode(themeMode)
        }
    }

    fun triggerTestNotification(): Boolean {
        return DailyNotificationHelper.showDailyReminderNotification(getApplication())
    }

    fun playTestReminderSound() {
        DailyNotificationHelper.playPreviewSound(getApplication())
    }

    fun selectThemePalette(paletteId: String) {
        viewModelScope.launch {
            repository.updateThemePalette(paletteId)
        }
    }

    fun toggleFavorite(question: Question) {
        viewModelScope.launch {
            repository.toggleFavorite(question)
        }
    }

    fun claimDailyMission(missionKey: String, onClaimed: (Int) -> Unit = {}) {
        viewModelScope.launch {
            val rewarded = repository.claimMissionReward(missionKey)
            if (rewarded > 0) {
                audioHaptic.playAchievementSound(userProfile.value?.isSoundEnabled ?: true)
            }
            onClaimed(rewarded)
        }
    }

    fun recordFriendChallengeResult(friendName: String, code: String, score: Int, accuracyPct: Int) {
        viewModelScope.launch {
            repository.addFriendChallengeRecord(friendName, code, score, accuracyPct)
        }
    }

    fun exportUserBackup(onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val json = runCatching { repository.exportUserDataJson() }.getOrNull()
            onResult(json)
        }
    }

    fun importUserBackup(json: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.importUserDataJson(json)
            onResult(ok)
        }
    }

    fun importLocalQuestionPack(displayName: String, json: String, onResult: (PackImportResult) -> Unit) {
        viewModelScope.launch {
            val result = questionRepository.importLocalPackFromJson(displayName, json)
            onResult(result)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repository.resetProgress()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _currentScreen.value = ScreenDestination.Registration
        }
    }

    // ==========================================
    // PAUSE & RESUME (MONOTONIC WALL-CLOCK SAFE)
    // ==========================================

    fun pauseQuiz() {
        val state = _quizState.value
        if (state.isPaused || state.isQuizFinished || state.isAnswerSubmitted) return
        timerJob?.cancel()
        audioHaptic.pauseThinkingLoop()
        val now = SystemClock.elapsedRealtime()
        pausedRemainingMs = if (timerDeadlineElapsedMs > now) {
            timerDeadlineElapsedMs - now
        } else {
            state.remainingTimeSeconds * 1000L
        }
        _quizState.value = state.copy(isPaused = true)
    }

    fun resumeQuiz() {
        val state = _quizState.value
        if (!state.isPaused || state.isQuizFinished) return
        _quizState.value = state.copy(isPaused = false)
        if (state.isAnswerSubmitted) return
        if (state.isPracticeMode) {
            audioHaptic.startThinkingLoop()
            return
        }

        if (state.memoryPhase == MemoryPhase.MEMORIZING) {
            val secLeft = ceil(pausedRemainingMs / 1000.0).toInt().coerceAtLeast(1)
            startMemorizationCountdown(secLeft)
        } else {
            audioHaptic.resumeThinkingLoop()
            if (!audioHaptic.isThinkingLoopPlaying.value) {
                audioHaptic.startThinkingLoop()
            }
            startRecallTimer(pausedRemainingMs.coerceAtLeast(1000L))
        }
    }

    // ==========================================
    // CAMPAIGN LEVELS PROGRESSION (UNLOCKED SEQUENTIAL LEVELS 1..10)
    // ==========================================

    fun startCurrentCampaignLevel() {
        viewModelScope.launch {
            val nextPlayable = repository.getNextPlayableLevelNumber()
            startCampaignLevel(nextPlayable)
        }
    }

    fun startCampaignLevel(
        levelNumber: Int,
        onLocked: ((String) -> Unit)? = null
    ) {
        val now = monotonicNowMs()
        if (lastLevelLaunchMonoMs > 0L && now - lastLevelLaunchMonoMs < 350L &&
            _currentScreen.value is ScreenDestination.Quiz &&
            _quizState.value.activeLevelNumber == levelNumber
        ) {
            return
        }
        val spec = ProgressionEngine.getCampaignLevel(levelNumber)
        if (spec == null) {
            onLocked?.invoke("لا يوجد مستوى بهذا الرقم.")
            return
        }

        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()

        startSessionJob = viewModelScope.launch {
            repository.ensureLevelsSeeded()
            val unlocked = repository.isLevelUnlocked(levelNumber)
            if (!unlocked) {
                val prevSpec = ProgressionEngine.getCampaignLevel(levelNumber - 1)
                val reqPct = prevSpec?.passThresholdPct ?: 60
                onLocked?.invoke("هذا المستوى مقفل 🔒 — أكمل المستوى ${levelNumber - 1} بنسبة $reqPct٪ على الأقل لفتحه.")
                return@launch
            }

            lastLevelLaunchMonoMs = monotonicNowMs()
            sessionFinishGuard.set(false)
            questionRepository.ensureLoaded()
            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 12
            val answeredSigs = repository.getAnsweredSignatures().toMutableSet()
            val askedIds = mutableSetOf<String>()
            val questionsList = mutableListOf<Question>()

            for (targetDiff in spec.difficultyPlan) {
                val candidates = questionRepository.getCandidateQuestions(
                    userAge = userAge,
                    category = QuizCategory.COMPREHENSIVE,
                    targetDifficulty = targetDiff,
                    excludedIds = askedIds,
                    excludedSignatures = answeredSigs
                ).filter { it.type != "memory_interactive" }

                val fallbackCandidates = if (candidates.isEmpty()) {
                    questionRepository.getCandidateQuestions(
                        userAge = userAge,
                        category = QuizCategory.COMPREHENSIVE,
                        targetDifficulty = targetDiff,
                        excludedIds = askedIds,
                        excludedSignatures = emptySet()
                    ).filter { it.type != "memory_interactive" }
                } else candidates

                val picked = (fallbackCandidates.randomOrNull()
                    ?: QuestionEngine.generateDynamicQuestion(QuizCategory.COMPREHENSIVE, userAge, targetDiff))
                    .shuffledOptions()
                questionsList.add(picked)
                askedIds.add(picked.id)
                answeredSigs.add(QuestionEngine.computeQuestionSignature(picked.questionText))
            }

            val firstQ = questionsList.firstOrNull() ?: QuestionBank.allQuestions.first()
            val timeLimit = firstQ.difficulty.timeLimitSeconds

            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.LEVEL_CAMPAIGN,
                category = QuizCategory.COMPREHENSIVE,
                activeLevelNumber = spec.levelNumber,
                levelTitleAr = "المستوى ${spec.levelNumber}: ${spec.titleAr}",
                levelPassThresholdPct = spec.passThresholdPct,
                levelOutcome = null,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = firstQ.difficulty,
                highestDifficultyReached = firstQ.difficulty,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isPaused = false,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                results = emptyList(),
                totalScoreAccumulated = 0,
                sessionXpAccumulated = 0,
                adaptiveMessage = "${spec.iconEmoji} المستوى ${spec.levelNumber}: ${spec.titleAr} — حقّق ${spec.passThresholdPct}٪ لفتح المستوى التالي!",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    /**
     * Seamlessly advances directly from ResultScreen into the next Level or Category Stage
     * without ever bouncing back to Home. Guarded against double-taps & locked/out-of-bounds levels.
     */
    fun advanceToNextLevel(onUnavailable: ((String) -> Unit)? = null) {
        val now = monotonicNowMs()
        if (lastLevelLaunchMonoMs > 0L && now - lastLevelLaunchMonoMs < 350L) return
        val state = _quizState.value
        audioHaptic.playButtonClick(userProfile.value?.isSoundEnabled ?: true)

        val activeLvl = state.activeLevelNumber
        if (activeLvl != null) {
            val nextSpec = ProgressionEngine.getNextCampaignLevel(activeLvl)
            if (nextSpec == null) {
                onUnavailable?.invoke("👑 أحسنت! لقد أكملت آخر مستوى متاح في رحلة المستويات.")
                return
            }
            startCampaignLevel(nextSpec.levelNumber, onLocked = onUnavailable)
            return
        }

        // Standard Category Stage progression: smoothly advance to Stage N + 1 in the same category!
        if (state.gameMode == QuizGameMode.STANDARD) {
            lastLevelLaunchMonoMs = now
            startQuiz(
                category = state.category,
                isDailyChallenge = false,
                isPracticeMode = false,
                categoryStageNumber = state.categoryStageNumber + 1
            )
        }
    }

    fun retryCurrentQuiz() {
        val state = _quizState.value
        audioHaptic.playButtonClick(userProfile.value?.isSoundEnabled ?: true)
        val activeLvl = state.activeLevelNumber
        if (activeLvl != null) {
            startCampaignLevel(activeLvl)
            return
        }
        when {
            state.isBlitzMode -> startBlitzQuiz()
            state.isBossBattle -> startBossBattleQuiz()
            state.isTimeWarpMode -> startTimeWarpQuiz()
            state.challengeCode.isNotBlank() -> startFriendSeedChallenge(null)
            state.isPracticeMode -> startQuiz(
                category = state.category,
                isDailyChallenge = false,
                isPracticeMode = true
            )
            state.isMistakesReview && mistakes.value.isNotEmpty() -> startMistakesReviewQuiz()
            state.isFavoritesReview && favoriteQuestionIds.value.isNotEmpty() -> startFavoritesQuiz()
            state.isDailyChallenge -> startQuiz(
                category = QuizCategory.COMPREHENSIVE,
                isDailyChallenge = false
            )
            else -> startQuiz(
                category = state.category,
                isDailyChallenge = false,
                categoryStageNumber = state.categoryStageNumber
            )
        }
    }

    // ==========================================
    // GAME MODES: STANDARD, DAILY, PRACTICE, BLITZ, BOSS, TIME WARP, FRIEND SEED, MISTAKES, FAVORITES
    // ==========================================

    fun startBlitzQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 10
            val answeredSigs = repository.getAnsweredSignatures()

            val nonInteractivePool = questionRepository.getAllQuestions()
                .filter { it.type != "memory_interactive" }

            val ageAppropriate = nonInteractivePool.filter { q ->
                userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
            }.ifEmpty { nonInteractivePool }

            val unseenAgeAppropriate = ageAppropriate.filter { q ->
                !answeredSigs.contains(QuestionEngine.computeQuestionSignature(q.questionText))
            }

            val selectedQuestions = mutableListOf<Question>()
            val usedIds = mutableSetOf<String>()
            val usedSignatures = mutableSetOf<String>()

            fun appendDistinctFrom(pool: List<Question>) {
                for (q in pool.shuffled()) {
                    if (selectedQuestions.size >= 10) break
                    val sig = QuestionEngine.computeQuestionSignature(q.questionText)
                    if (usedIds.add(q.id) && usedSignatures.add(sig)) {
                        selectedQuestions.add(q)
                    }
                }
            }

            appendDistinctFrom(unseenAgeAppropriate)
            if (selectedQuestions.size < 10) appendDistinctFrom(ageAppropriate)
            if (selectedQuestions.size < 10) appendDistinctFrom(nonInteractivePool)

            val blitzQuestions = selectedQuestions
                .ifEmpty {
                    QuestionBank.allQuestions
                        .filter { it.type != "memory_interactive" }
                        .take(10)
                }
                .map { it.shuffledOptions() }

            val timeLimit = BLITZ_TIME_LIMIT_SECONDS
            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.BLITZ,
                category = QuizCategory.COMPREHENSIVE,
                isBlitzMode = true,
                questions = blitzQuestions,
                currentIndex = 0,
                currentDifficulty = DifficultyLevel.HARD,
                highestDifficultyReached = DifficultyLevel.HARD,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                adaptiveMessage = "⚡ وضع ومضات الاسترجاع الفائق: ٧ ثوانٍ فقط لكل سؤال لتشغيل سرعة البديهة!",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startBossBattleQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 14
            val answeredSigs = repository.getAnsweredSignatures().toMutableSet()
            val askedIds = mutableSetOf<String>()

            val plan = ProgressionEngine.bossBattleDifficultyPlan
            val questionsList = mutableListOf<Question>()
            for (targetDiff in plan) {
                val candidates = questionRepository.getCandidateQuestions(
                    userAge = userAge,
                    category = QuizCategory.COMPREHENSIVE,
                    targetDifficulty = targetDiff,
                    excludedIds = askedIds,
                    excludedSignatures = answeredSigs
                ).filter { it.type != "memory_interactive" }
                val picked = (candidates.randomOrNull()
                    ?: QuestionEngine.generateDynamicQuestion(QuizCategory.INTELLIGENCE, userAge, targetDiff))
                    .copy(difficulty = targetDiff)
                    .shuffledOptions()
                questionsList.add(picked)
                askedIds.add(picked.id)
                answeredSigs.add(QuestionEngine.computeQuestionSignature(picked.questionText))
            }

            val first = questionsList.first()
            val timeLimit = 22
            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.BOSS_BATTLE,
                category = QuizCategory.INTELLIGENCE,
                isBossBattle = true,
                showBossIntro = true,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = first.difficulty,
                highestDifficultyReached = first.difficulty,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                adaptiveMessage = "🐉 معركة العقل: اجتز ٤ مراحل متصاعدة (٦ من ٨ على الأقل) لهزيمة الزعيم!",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = 2
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.INTELLIGENCE, false)
        }
    }

    fun dismissBossIntro() {
        val state = _quizState.value
        if (!state.showBossIntro) return
        _quizState.value = state.copy(
            showBossIntro = false,
            questionStartTimestampMs = SystemClock.elapsedRealtime()
        )
        persistActiveSessionSnapshot()
        startQuestionTimer()
    }

    fun startTimeWarpQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 12
            val answeredSigs = repository.getAnsweredSignatures().toMutableSet()
            val askedIds = mutableSetOf<String>()
            val questionsList = mutableListOf<Question>()

            val diffs = listOf(
                DifficultyLevel.EASY, DifficultyLevel.EASY,
                DifficultyLevel.MEDIUM, DifficultyLevel.MEDIUM, DifficultyLevel.MEDIUM,
                DifficultyLevel.HARD, DifficultyLevel.HARD, DifficultyLevel.HARD,
                DifficultyLevel.EXPERT, DifficultyLevel.GENIUS
            )
            for (d in diffs) {
                val candidates = questionRepository.getCandidateQuestions(
                    userAge = userAge,
                    category = QuizCategory.COMPREHENSIVE,
                    targetDifficulty = d,
                    excludedIds = askedIds,
                    excludedSignatures = answeredSigs
                ).filter { it.type != "memory_interactive" }
                val picked = (candidates.randomOrNull()
                    ?: QuestionEngine.generateDynamicQuestion(QuizCategory.COMPREHENSIVE, userAge, d))
                    .shuffledOptions()
                questionsList.add(picked)
                askedIds.add(picked.id)
                answeredSigs.add(QuestionEngine.computeQuestionSignature(picked.questionText))
            }

            val firstLimit = ProgressionEngine.timeWarpSecondsForIndex(0)
            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.TIME_WARP,
                category = QuizCategory.COMPREHENSIVE,
                isTimeWarpMode = true,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = questionsList.first().difficulty,
                highestDifficultyReached = questionsList.first().difficulty,
                remainingTimeSeconds = firstLimit,
                totalTimeForQuestion = firstLimit,
                adaptiveMessage = "⏳ تحدي تقلّص الزمن: الوقت يتناقص تدريجياً 20ث ← 15ث ← 10ث ← 7ث!",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startFriendSeedChallenge(rawCode: String? = null) {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val code = rawCode?.let { ProgressionEngine.normalizeChallengeCode(it) }
                ?: ProgressionEngine.generateFriendChallengeCode()
            val seed = ProgressionEngine.seedFromCode(code)
            val seededQuestions = questionRepository.getSeededQuestions(seed, count = 10)
            if (seededQuestions.isEmpty()) return@launch

            val first = seededQuestions.first()
            val timeLimit = first.difficulty.timeLimitSeconds
            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.FRIEND_SEED,
                category = QuizCategory.COMPREHENSIVE,
                challengeCode = code,
                questions = seededQuestions,
                currentIndex = 0,
                currentDifficulty = first.difficulty,
                highestDifficultyReached = first.difficulty,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                adaptiveMessage = "🤝 تحدي الأصدقاء المشترك — الكود: $code (نفس الأسئلة بالضبط!)",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = 2
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startQuiz(
        category: QuizCategory,
        isDailyChallenge: Boolean = false,
        isPracticeMode: Boolean = false,
        categoryStageNumber: Int = 1
    ) {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            startQuizInternal(category, isDailyChallenge, isPracticeMode, categoryStageNumber.coerceAtLeast(1))
        }
    }

    private suspend fun startQuizInternal(
        category: QuizCategory,
        isDailyChallenge: Boolean,
        isPracticeMode: Boolean = false,
        categoryStageNumber: Int = 1
    ) {
        questionRepository.ensureLoaded()

        if (isDailyChallenge && repository.isDailyChallengeCompletedToday()) {
            if (_currentScreen.value is ScreenDestination.Splash) {
                _currentScreen.value = ScreenDestination.Home
            }
            return
        }

        val profile = userProfile.value ?: repository.getUserProfile()
        val userAge = profile?.calculatedAge ?: 10
        val answeredSigs = repository.getAnsweredSignatures()

        val baseDifficulty = when (AgeGroupTier.fromAge(userAge)) {
            AgeGroupTier.JUNIOR -> DifficultyLevel.EASY
            AgeGroupTier.YOUNG -> DifficultyLevel.EASY
            AgeGroupTier.INTERMEDIATE -> DifficultyLevel.MEDIUM
            AgeGroupTier.ADVANCED -> DifficultyLevel.MEDIUM
            AgeGroupTier.GENIUS -> DifficultyLevel.HARD
        }
        // Escalate difficulty smoothly when advancing across category stages (Stage 1 -> Stage 2 -> Stage 3+)
        val initialDifficulty = when {
            categoryStageNumber >= 4 -> DifficultyLevel.GENIUS
            categoryStageNumber == 3 -> baseDifficulty.nextLevel().nextLevel()
            categoryStageNumber == 2 -> baseDifficulty.nextLevel()
            else -> baseDifficulty
        }

        val sessionQuestions = if (isDailyChallenge) {
            // Deterministic shared date seed so all players on the same date face the same Daily Brain Challenge!
            val dateSeed = ProgressionEngine.seedFromCode("DAILY-${AppRepository.getTodayDateString()}")
            questionRepository.getSeededQuestions(dateSeed, count = 10)
                .ifEmpty {
                    questionRepository.getDailyChallengeQuestions(
                        userAge = userAge,
                        initialDifficulty = initialDifficulty,
                        excludedSignatures = answeredSigs
                    )
                }
        } else {
            val targetPlan = buildDifficultyProgressionPlan(initialDifficulty)
            val questionsList = mutableListOf<Question>()
            val askedIds = mutableSetOf<String>()
            val sessionSignatures = answeredSigs.toMutableSet()

            for (i in 0 until 10) {
                val targetDiff = targetPlan[i]
                val candidates = questionRepository.getCandidateQuestions(
                    userAge = userAge,
                    category = category,
                    targetDifficulty = targetDiff,
                    excludedIds = askedIds,
                    excludedSignatures = sessionSignatures
                )
                val picked = (candidates.randomOrNull()
                    ?: QuestionEngine.generateDynamicQuestion(category, userAge, targetDiff)).shuffledOptions()
                questionsList.add(picked)
                askedIds.add(picked.id)
                sessionSignatures.add(QuestionEngine.computeQuestionSignature(picked.questionText))
            }

            if (questionsList.isEmpty()) {
                questionsList.addAll(questionRepository.getAllQuestions().take(10).map { it.shuffledOptions() })
            }
            questionsList
        }

        val firstQuestion = sessionQuestions.firstOrNull() ?: QuestionBank.allQuestions.first()
        val timeLimit = if (isPracticeMode) 0 else firstQuestion.difficulty.timeLimitSeconds
        val mode = when {
            isDailyChallenge -> QuizGameMode.DAILY_CHALLENGE
            isPracticeMode -> QuizGameMode.PRACTICE
            else -> QuizGameMode.STANDARD
        }

        _quizState.value = QuizSessionState(
            gameMode = mode,
            category = category,
            isDailyChallenge = isDailyChallenge,
            isPracticeMode = isPracticeMode,
            categoryStageNumber = categoryStageNumber,
            levelTitleAr = if (mode == QuizGameMode.STANDARD) "${category.titleAr} — المرحلة $categoryStageNumber" else "",
            questions = sessionQuestions,
            currentIndex = 0,
            currentDifficulty = firstQuestion.difficulty,
            highestDifficultyReached = firstQuestion.difficulty,
            remainingTimeSeconds = timeLimit,
            totalTimeForQuestion = timeLimit,
            adaptiveMessage = when {
                isPracticeMode -> "🧘 وضع التدريب الهادئ: بلا مؤقت زمني للتركيز والتعلم العميق."
                mode == QuizGameMode.STANDARD && categoryStageNumber > 1 ->
                    "🚀 انتقلت إلى المرحلة $categoryStageNumber في «${category.titleAr}» بتحدٍ أعلى!"
                else -> null
            },
            questionStartTimestampMs = SystemClock.elapsedRealtime(),
            hintsRemaining = DEFAULT_HINTS_PER_SESSION
        )

        _currentScreen.value = ScreenDestination.Quiz(category, isDailyChallenge)
        persistActiveSessionSnapshot()
        startQuestionTimer()
    }

    private fun buildDifficultyProgressionPlan(base: DifficultyLevel): List<DifficultyLevel> {
        val prev = base.prevLevel()
        val next = base.nextLevel()
        return listOf(prev, prev, base, base, base, base, next, next, next, next.nextLevel())
    }

    fun startMistakesReviewQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val mistakesList: List<MistakeEntity> = repository.getMistakesList()
            if (mistakesList.isEmpty()) {
                startQuizInternal(QuizCategory.COMPREHENSIVE, isDailyChallenge = false)
                return@launch
            }

            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 10

            val questionsList: List<Question> = mistakesList.take(10).mapNotNull { m ->
                val opts = AppRepository.decodeOptions(m.optionsJoined)
                if (opts.size < 2) return@mapNotNull null
                val cat = runCatching { QuizCategory.valueOf(m.categoryId) }.getOrDefault(QuizCategory.COMPREHENSIVE)
                val diff = runCatching { DifficultyLevel.valueOf(m.difficultyStr) }.getOrDefault(DifficultyLevel.MEDIUM)
                val safeCorrectIndex = m.correctIndex.coerceIn(0, opts.size - 1)
                Question(
                    id = m.questionId,
                    questionText = m.questionText,
                    options = opts,
                    correctIndex = safeCorrectIndex,
                    explanation = m.explanation,
                    category = cat,
                    difficulty = diff,
                    minAge = userAge - 2,
                    maxAge = userAge + 5,
                    subCategory = m.subCategory,
                    source = "mistake_review"
                ).shuffledOptions()
            }

            if (questionsList.isEmpty()) {
                startQuizInternal(QuizCategory.COMPREHENSIVE, isDailyChallenge = false)
                return@launch
            }

            val firstQuestion = questionsList.first()
            val timeLimit = firstQuestion.difficulty.timeLimitSeconds

            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.MISTAKES_REVIEW,
                category = QuizCategory.COMPREHENSIVE,
                isMistakesReview = true,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = firstQuestion.difficulty,
                highestDifficultyReached = firstQuestion.difficulty,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                adaptiveMessage = "🎯 اختبار مراجعة الأخطاء: فرصة ذهبية لإتقان الأسئلة السابقة!",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION
            )

            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startFavoritesQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            questionRepository.ensureLoaded()
            val favs = repository.getFavoritesList()
            if (favs.isEmpty()) {
                startQuizInternal(QuizCategory.COMPREHENSIVE, isDailyChallenge = false)
                return@launch
            }

            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 12

            val questionsList = favs.take(15).mapNotNull { f ->
                val opts = AppRepository.decodeOptions(f.optionsJson)
                if (opts.size < 2) return@mapNotNull null
                val cat = runCatching { QuizCategory.valueOf(f.categoryId) }.getOrDefault(QuizCategory.COMPREHENSIVE)
                val diff = runCatching { DifficultyLevel.valueOf(f.difficultyStr) }.getOrDefault(DifficultyLevel.MEDIUM)
                Question(
                    id = f.questionId,
                    questionText = f.questionText,
                    options = opts,
                    correctIndex = f.correctIndex.coerceIn(0, opts.size - 1),
                    explanation = f.explanation,
                    category = cat,
                    difficulty = diff,
                    minAge = userAge - 2,
                    maxAge = userAge + 5,
                    subCategory = f.subCategory,
                    source = "favorites"
                ).shuffledOptions()
            }

            if (questionsList.isEmpty()) {
                startQuizInternal(QuizCategory.COMPREHENSIVE, isDailyChallenge = false)
                return@launch
            }

            val firstQuestion = questionsList.first()
            _quizState.value = QuizSessionState(
                gameMode = QuizGameMode.FAVORITES_REVIEW,
                category = QuizCategory.COMPREHENSIVE,
                isPracticeMode = true,
                isFavoritesReview = true,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = firstQuestion.difficulty,
                highestDifficultyReached = firstQuestion.difficulty,
                remainingTimeSeconds = 0,
                totalTimeForQuestion = 0,
                adaptiveMessage = "⭐ تدريب الأسئلة المفضلة (${questionsList.size} أسئلة)",
                questionStartTimestampMs = SystemClock.elapsedRealtime(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            startQuestionTimer()
        }
    }

    fun resumeSavedQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        sessionFinishGuard.set(false)
        startSessionJob = viewModelScope.launch {
            persistSnapshotJob?.join()
            val json = repository.getSavedSessionJson() ?: return@launch
            val restored = deserializeSessionSnapshot(json)
            if (restored == null || restored.questions.isEmpty() || restored.currentIndex >= restored.questions.size) {
                repository.clearSavedSession()
                return@launch
            }
            _quizState.value = restored.copy(
                isPaused = false,
                questionStartTimestampMs = SystemClock.elapsedRealtime()
            )
            _currentScreen.value = ScreenDestination.Quiz(restored.category, restored.isDailyChallenge)
            if (!restored.isAnswerSubmitted) {
                startQuestionTimer()
            }
        }
    }

    fun discardSavedSession() {
        viewModelScope.launch {
            repository.clearSavedSession()
        }
    }

    fun useFiftyFiftyHint() {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.isPaused || state.memoryPhase == MemoryPhase.MEMORIZING) return
        if (state.hintsRemaining <= 0 || state.eliminatedOptionIndices.isNotEmpty()) return
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val wrongIndices = currentQ.options.indices.filter { it != currentQ.correctIndex }
        if (wrongIndices.size < 2) return
        val toEliminate = wrongIndices.shuffled().take(2).toSet()
        audioHaptic.playButtonClick(userProfile.value?.isSoundEnabled ?: true)
        _quizState.value = state.copy(
            hintsRemaining = state.hintsRemaining - 1,
            eliminatedOptionIndices = toEliminate
        )
    }

    private fun startQuestionTimer() {
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val memChallenge = currentQ.memoryChallenge
        val soundEnabled = userProfile.value?.isSoundEnabled ?: true

        audioHaptic.playQuestionStartSound(soundEnabled)

        if (memChallenge != null && currentQ.type == "memory_interactive") {
            val memDuration = memChallenge.displayDurationSeconds.coerceAtLeast(3)
            _quizState.value = state.copy(
                memoryPhase = MemoryPhase.MEMORIZING,
                memoryCountdownRemaining = memDuration,
                memoryTotalCountdown = memDuration
            )
            startMemorizationCountdown(memDuration)
        } else {
            _quizState.value = state.copy(
                memoryPhase = MemoryPhase.RECALLING,
                questionStartTimestampMs = SystemClock.elapsedRealtime()
            )
            if (!state.isPaused && !state.isAnswerSubmitted) {
                audioHaptic.startThinkingLoop()
            }
            if (!state.isPracticeMode && state.totalTimeForQuestion > 0) {
                startRecallTimer(state.remainingTimeSeconds * 1000L)
            }
        }
    }

    private fun startMemorizationCountdown(durationSeconds: Int) {
        timerJob?.cancel()
        timerDeadlineElapsedMs = SystemClock.elapsedRealtime() + durationSeconds * 1000L
        timerJob = viewModelScope.launch {
            var lastRendered = durationSeconds
            while (true) {
                delay(200)
                if (_quizState.value.isPaused) return@launch
                val remMs = timerDeadlineElapsedMs - SystemClock.elapsedRealtime()
                val remSec = ceil(remMs / 1000.0).toInt().coerceAtLeast(0)
                if (remSec != lastRendered) {
                    lastRendered = remSec
                    _quizState.value = _quizState.value.copy(memoryCountdownRemaining = remSec)
                }
                if (remMs <= 0L) break
            }
            completeMemorizationAndStartRecall()
        }
    }

    fun completeMemorizationAndStartRecall() {
        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val timeLimit = resolveQuestionTimeLimit(state, state.currentIndex, currentQ)

        _quizState.value = state.copy(
            memoryPhase = MemoryPhase.RECALLING,
            remainingTimeSeconds = timeLimit,
            totalTimeForQuestion = timeLimit,
            questionStartTimestampMs = SystemClock.elapsedRealtime()
        )
        audioHaptic.playAnswerRevealSound(userProfile.value?.isSoundEnabled ?: true)
        if (!state.isPaused && !state.isAnswerSubmitted) {
            audioHaptic.startThinkingLoop()
        }
        if (!state.isPracticeMode && timeLimit > 0) {
            startRecallTimer(timeLimit * 1000L)
        }
    }

    private fun resolveQuestionTimeLimit(state: QuizSessionState, idx: Int, question: Question): Int = when {
        state.isPracticeMode -> 0
        state.isBlitzMode -> BLITZ_TIME_LIMIT_SECONDS
        state.isTimeWarpMode -> ProgressionEngine.timeWarpSecondsForIndex(idx)
        state.isBossBattle -> when {
            idx <= 1 -> 22
            idx <= 3 -> 20
            idx <= 5 -> 18
            else -> 15
        }
        else -> question.difficulty.timeLimitSeconds
    }

    private fun startRecallTimer(durationMs: Long) {
        timerJob?.cancel()
        val safeDuration = durationMs.coerceAtLeast(1000L)
        timerDeadlineElapsedMs = SystemClock.elapsedRealtime() + safeDuration
        timerJob = viewModelScope.launch {
            if (_quizState.value.questionStartTimestampMs == 0L) {
                _quizState.value = _quizState.value.copy(questionStartTimestampMs = SystemClock.elapsedRealtime())
            }
            var lastSecondRendered = ceil(safeDuration / 1000.0).toInt()

            while (true) {
                delay(200)
                val current = _quizState.value
                if (current.isAnswerSubmitted || current.isPaused) return@launch

                val remMs = timerDeadlineElapsedMs - SystemClock.elapsedRealtime()
                val remSec = ceil(remMs / 1000.0).toInt().coerceAtLeast(0)

                if (remSec != lastSecondRendered) {
                    lastSecondRendered = remSec
                    val soundEnabled = userProfile.value?.isSoundEnabled ?: true
                    val vibEnabled = userProfile.value?.isVibrationEnabled ?: true
                    when (remSec) {
                        in 1..ProgressionEngine.LAST_SECOND_THRESHOLD_SEC -> {
                            audioHaptic.playLastSecondHeartbeat(soundEnabled)
                            audioHaptic.vibrateTick(vibEnabled)
                        }
                        4, 5 -> {
                            audioHaptic.playTimerWarningSound(soundEnabled)
                        }
                    }
                    _quizState.value = _quizState.value.copy(remainingTimeSeconds = remSec)
                }

                if (remMs <= 0L) break
            }

            if (!_quizState.value.isAnswerSubmitted && !_quizState.value.isPaused) {
                handleTimeout()
            }
        }
    }

    private fun handleTimeout() {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.questions.isEmpty()) return

        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()

        val currentQ = state.questions[state.currentIndex]
        val soundEnabled = userProfile.value?.isSoundEnabled ?: true
        val vibEnabled = userProfile.value?.isVibrationEnabled ?: true

        audioHaptic.playTimeUpSound(soundEnabled)
        audioHaptic.vibrateFailure(vibEnabled)

        viewModelScope.launch {
            repository.recordMistake(currentQ)
            repository.recordAnsweredSignature(
                QuestionEngine.computeQuestionSignature(currentQ.questionText),
                false
            )
        }

        val effectiveBasePoints = if (state.isBlitzMode) BLITZ_BASE_POINTS else currentQ.difficulty.basePoints
        val resultRecord = QuestionAnswerResult(
            question = currentQ,
            selectedIndex = -1,
            isCorrect = false,
            timeSpentSeconds = state.totalTimeForQuestion,
            basePoints = effectiveBasePoints,
            speedBonus = 0,
            difficultyAtTime = state.currentDifficulty,
            xpEarned = 0,
            isLastSecondSave = false
        )

        val newConsecutiveWrong = state.consecutiveWrong + 1
        var newDifficulty = state.currentDifficulty
        var adaptiveMsg: String? = null
        if (newConsecutiveWrong >= 2 && !state.isBossBattle) {
            newDifficulty = state.currentDifficulty.prevLevel()
            adaptiveMsg = "💪 لا بأس، قمنا بتعديل الصعوبة لمساعدتك على التركيز!"
        }

        val updatedResults = state.results + resultRecord
        val avgSec = updatedResults.map { it.timeSpentSeconds }.average().toFloat()

        _quizState.value = state.copy(
            isAnswerSubmitted = true,
            isTimedOut = true,
            selectedOptionIndex = null,
            consecutiveCorrect = 0,
            consecutiveWrong = newConsecutiveWrong,
            answerStreak = 0,
            currentDifficulty = newDifficulty,
            adaptiveMessage = adaptiveMsg,
            encouragementMessage = "انتهى الوقت! استعد بقوة للسؤال التالي.",
            streakMilestoneMessage = null,
            lastQuestionWasLastSecondSave = false,
            lastQuestionXpEarned = 0,
            results = updatedResults,
            averageResponseTimeSeconds = avgSec,
            lastSpeedTitleAr = "⏱️ انتهى الوقت المحدد"
        )
        persistActiveSessionSnapshot()
    }

    fun submitAnswer(optionIndex: Int) {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.isPaused || state.questions.isEmpty()) return
        if (optionIndex in state.eliminatedOptionIndices) return

        timerJob?.cancel()
        // Immediately stop thinking loop & countdown audio before validating and playing result audio
        audioHaptic.stopQuestionAudio()

        val currentQ = state.questions[state.currentIndex]
        val isCorrect = (optionIndex == currentQ.correctIndex)

        val now = SystemClock.elapsedRealtime()
        val startMs = state.questionStartTimestampMs
        val elapsedSec = if (startMs > 0L) ((now - startMs) / 1000L).toInt().coerceAtLeast(1) else 1
        val timeSpent = if (state.isPracticeMode) {
            elapsedSec
        } else {
            (state.totalTimeForQuestion - state.remainingTimeSeconds).coerceAtLeast(1)
        }
        val responseMs = if (startMs > 0L) (now - startMs).coerceAtLeast(150L) else (timeSpent * 1000L)
        val speedTitle = when {
            state.isPracticeMode -> "🧘 وضع التدريب الحر"
            responseMs < 2500L -> "⚡ استرجاع فائق (خارق)"
            responseMs < 5000L -> "🚀 سرعة بديهة ممتازة"
            responseMs < 10000L -> "🧠 استرجاع تحليلي متزن"
            else -> "⏱️ تفكير متأنٍ"
        }
        val isRapid = !state.isPracticeMode && (responseMs < 3500L)

        val soundEnabled = userProfile.value?.isSoundEnabled ?: true
        val vibEnabled = userProfile.value?.isVibrationEnabled ?: true

        val effectiveBasePoints = if (state.isBlitzMode) BLITZ_BASE_POINTS else currentQ.difficulty.basePoints
        val speedBonus = if (isCorrect && !state.isPracticeMode && state.totalTimeForQuestion > 0) {
            val speedRatio = (state.remainingTimeSeconds.toFloat() / state.totalTimeForQuestion.toFloat()).coerceIn(0f, 1f)
            (effectiveBasePoints * 0.5f * speedRatio).toInt()
        } else 0
        val earnedForQuestion = if (isCorrect) effectiveBasePoints + speedBonus else 0

        val newAnswerStreak = if (isCorrect) state.answerStreak + 1 else 0
        val newMaxAnswerStreak = maxOf(state.maxAnswerStreak, newAnswerStreak)
        val (questionXp, isLastSecondSave) = ProgressionEngine.calculateQuestionXp(
            isCorrect = isCorrect,
            difficulty = state.currentDifficulty,
            remainingSeconds = state.remainingTimeSeconds,
            totalSeconds = state.totalTimeForQuestion,
            isPracticeMode = state.isPracticeMode,
            newAnswerStreak = newAnswerStreak
        )
        val streakMilestone = if (isCorrect) ProgressionEngine.streakMilestoneLabel(newAnswerStreak) else null
        val encouragement = ProgressionEngine.pickEncouragement(isCorrect, state.currentIndex + state.totalScoreAccumulated)

        var newConsecutiveCorrect = state.consecutiveCorrect
        var newConsecutiveWrong = state.consecutiveWrong
        var newDifficulty = state.currentDifficulty
        var adaptiveMsg: String? = null

        viewModelScope.launch {
            val sig = QuestionEngine.computeQuestionSignature(currentQ.questionText)
            repository.recordAnsweredSignature(sig, isCorrect)
            if (isCorrect) {
                repository.resolveMistake(currentQ.id)
            } else {
                repository.recordMistake(currentQ)
            }
        }

        if (isCorrect) {
            if (streakMilestone != null || isLastSecondSave) {
                audioHaptic.playFireworksSound(soundEnabled)
            } else {
                audioHaptic.playCorrectSound(soundEnabled)
            }
            audioHaptic.vibrateSuccess(vibEnabled)
            newConsecutiveCorrect++
            newConsecutiveWrong = 0

            if (newConsecutiveCorrect >= 3 && !state.isBossBattle) {
                newDifficulty = state.currentDifficulty.nextLevel()
                newConsecutiveCorrect = 0
                audioHaptic.playLevelUpSound(soundEnabled)
                audioHaptic.vibrateLevelUp(vibEnabled)
                adaptiveMsg = "🔥 رائع ومبهر! سلسلة إجابات صحيحة، تم رفع مستوى التحدي!"
            }
        } else {
            audioHaptic.playWrongSound(soundEnabled)
            audioHaptic.vibrateFailure(vibEnabled)
            newConsecutiveWrong++
            newConsecutiveCorrect = 0

            if (newConsecutiveWrong >= 2 && !state.isBossBattle) {
                newDifficulty = state.currentDifficulty.prevLevel()
                newConsecutiveWrong = 0
                adaptiveMsg = "💪 لا تقلق، قمنا بتعديل الصعوبة لتسهيل التحدي والتعلم!"
            }
        }

        val highestDiff = if (newDifficulty.basePoints > state.highestDifficultyReached.basePoints) {
            newDifficulty
        } else {
            state.highestDifficultyReached
        }

        val resultRecord = QuestionAnswerResult(
            question = currentQ,
            selectedIndex = optionIndex,
            isCorrect = isCorrect,
            timeSpentSeconds = timeSpent,
            basePoints = effectiveBasePoints,
            speedBonus = speedBonus,
            difficultyAtTime = state.currentDifficulty,
            xpEarned = questionXp,
            isLastSecondSave = isLastSecondSave
        )

        val updatedResults = state.results + resultRecord
        val avgSec = updatedResults.map { it.timeSpentSeconds }.average().toFloat()
        val newRapidCount = state.rapidRetrievalCount + if (isCorrect && isRapid) 1 else 0

        _quizState.value = state.copy(
            isAnswerSubmitted = true,
            isTimedOut = false,
            selectedOptionIndex = optionIndex,
            consecutiveCorrect = newConsecutiveCorrect,
            consecutiveWrong = newConsecutiveWrong,
            answerStreak = newAnswerStreak,
            maxAnswerStreak = newMaxAnswerStreak,
            lastSecondSavesCount = state.lastSecondSavesCount + if (isLastSecondSave) 1 else 0,
            currentDifficulty = newDifficulty,
            highestDifficultyReached = highestDiff,
            adaptiveMessage = adaptiveMsg,
            encouragementMessage = encouragement,
            streakMilestoneMessage = streakMilestone,
            lastQuestionWasLastSecondSave = isLastSecondSave,
            lastQuestionXpEarned = questionXp,
            fireworksBurstKey = if (isCorrect) state.fireworksBurstKey + 1 else state.fireworksBurstKey,
            totalScoreAccumulated = state.totalScoreAccumulated + earnedForQuestion,
            sessionXpAccumulated = state.sessionXpAccumulated + questionXp,
            results = updatedResults,
            lastResponseTimeMs = responseMs,
            lastSpeedTitleAr = speedTitle,
            averageResponseTimeSeconds = avgSec,
            rapidRetrievalCount = newRapidCount
        )
        persistActiveSessionSnapshot()
    }

    fun nextQuestion() {
        val state = _quizState.value
        if (state.isQuizFinished) return
        audioHaptic.stopQuestionAudio()
        val nextIdx = state.currentIndex + 1

        if (nextIdx < state.questions.size) {
            val nextQ = state.questions[nextIdx]
            val timeLimit = resolveQuestionTimeLimit(state, nextIdx, nextQ)
            val nextDiff = if (state.isBossBattle || state.activeLevelNumber != null) nextQ.difficulty else state.currentDifficulty

            _quizState.value = state.copy(
                currentIndex = nextIdx,
                currentDifficulty = nextDiff,
                highestDifficultyReached = if (nextDiff.basePoints > state.highestDifficultyReached.basePoints) nextDiff else state.highestDifficultyReached,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isPaused = false,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                adaptiveMessage = null,
                encouragementMessage = null,
                streakMilestoneMessage = null,
                lastQuestionWasLastSecondSave = false,
                lastQuestionXpEarned = 0,
                eliminatedOptionIndices = emptySet(),
                questionStartTimestampMs = SystemClock.elapsedRealtime()
            )
            persistActiveSessionSnapshot()
            startQuestionTimer()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        val state = _quizState.value
        // Strictly idempotent: prevent double-scoring, double-rewards, or double level unlock on rapid taps
        if (state.isQuizFinished || !sessionFinishGuard.compareAndSet(false, true)) return

        timerJob?.cancel()
        audioHaptic.stopQuestionAudio()

        val totalQuestions = state.questions.size
        val correctCount = state.results.count { it.isCorrect }
        val totalScore = state.totalScoreAccumulated
        val speedBonusSum = state.results.sumOf { it.speedBonus }
        val totalTime = state.results.sumOf { it.timeSpentSeconds }
        val evaluation = QuizEvaluation.calculate(correctCount, totalQuestions)

        val prevAttempt = quizHistory.value.firstOrNull()
        val prevAttemptAccuracy = prevAttempt?.let {
            if (it.totalQuestions > 0) ((it.correctCount.toDouble() / it.totalQuestions) * 100).toInt() else null
        }

        val bossDefeated = state.isBossBattle && totalQuestions > 0 && correctCount >= ceil(totalQuestions * 0.75).toInt()
        val avgSpeed = if (state.results.isNotEmpty()) state.results.map { it.timeSpentSeconds }.average().toFloat() else 0f
        val accuracy = if (totalQuestions > 0) (correctCount.toFloat() / totalQuestions) else 0f

        val coachAdvice = when {
            state.activeLevelNumber != null && evaluation.percentage >= state.levelPassThresholdPct ->
                "🌟 أحسنت! اجتزت ${state.levelTitleAr} بنجاح واستعد للانتقال مباشرة إلى التحدي الأعلى!"
            state.activeLevelNumber != null ->
                "💪 محاولة جيدة في ${state.levelTitleAr}! تحتاج ${state.levelPassThresholdPct}٪ على الأقل لفتح المستوى التالي — راجع أخطاءك وأعد المحاولة الآن."
            state.isBossBattle && bossDefeated ->
                "🐉 انتصار ساحق في معركة العقل! أثبتّ قدرة ذهنية عالية تحت الضغط المتصاعد."
            state.isBossBattle ->
                "⚔️ مواجهة شجاعة أمام الزعيم! راجع الأسئلة الخاطئة أدناه وعُد أقوى للجولة القادمة."
            state.isTimeWarpMode ->
                "⏳ أداء مذهل في تقلّص الزمن! التكيف مع تناقص الثواني يرفع مرونة الدماغ وسرعة القرار."
            state.isPracticeMode ->
                "🧘 جلسة تدريب موفقة: التعلم الهادئ بدون ضغط الوقت يرسّخ الفهم ويعزز استيعاب المفاهيم."
            accuracy >= 0.9f && avgSpeed <= 3.5f ->
                "🚀 أداء تدريبي استثنائي: أظهرت توافقاً مبهراً بين الدقة العالية وسرعة الاستجابة!"
            accuracy >= 0.8f && avgSpeed > 5.0f ->
                "🧠 تحليل متزن ودقيق: عمق معرفي ممتاز. يمكنك الآن تجربة وضع الومضات لتسريع البديهة."
            accuracy < 0.6f && avgSpeed <= 2.5f ->
                "⚡ توازن السرعة والدقة: سرعة استجابتك عالية جداً؛ التريث ثانية إضافية سيرفع دقتك بوضوح."
            state.isBlitzMode ->
                "🔥 أداء قوي في ومضات الاسترجاع: التدريب تحت ضغط 7 ثوانٍ يرفع حدة التركيز والانتباه."
            else ->
                "💡 تقرير التطور التدريبي: أداء طيب ومؤشرات واعدة، راجع الأسئلة الخاطئة أدناه لتثبيت المعلومة."
        }

        viewModelScope.launch {
            repository.clearSavedSession()
            val historyLabel = if (state.levelTitleAr.isNotBlank()) state.levelTitleAr else state.category.titleAr
            val reward = repository.recordQuizCompletionWithRewards(
                categoryName = historyLabel,
                categoryIcon = if (state.activeLevelNumber != null) {
                    ProgressionEngine.getCampaignLevel(state.activeLevelNumber)?.iconEmoji ?: "🗺️"
                } else state.category.iconEmoji,
                earnedScore = totalScore,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                highestDifficulty = state.highestDifficultyReached.titleAr,
                timeSpentSeconds = totalTime,
                speedBonusTotal = speedBonusSum,
                isDailyChallenge = state.isDailyChallenge,
                sessionXpEarned = state.sessionXpAccumulated,
                maxAnswerStreakInSession = state.maxAnswerStreak,
                endingAnswerStreak = state.answerStreak,
                lastSecondSavesInSession = state.lastSecondSavesCount,
                isBossBattle = state.isBossBattle,
                bossDefeated = bossDefeated,
                modeLabel = if (state.activeLevelNumber != null) state.levelTitleAr else state.gameMode.titleAr,
                challengeCode = state.challengeCode
            )

            // Record Campaign Level Progression & Unlock Next Level atomically before rendering ResultScreen
            val levelOutcome = state.activeLevelNumber?.let { lvlNum ->
                repository.recordLevelCompletion(
                    levelNumber = lvlNum,
                    correctCount = correctCount,
                    totalQuestions = totalQuestions,
                    scoreEarned = totalScore
                )
            }

            val soundEnabled = userProfile.value?.isSoundEnabled ?: true
            when {
                levelOutcome != null && !levelOutcome.passed -> audioHaptic.playGameOverSound(soundEnabled)
                levelOutcome != null && (levelOutcome.isFinalLevel || levelOutcome.starsEarned == 3) ->
                    audioHaptic.playCelebrationSound(soundEnabled)
                levelOutcome != null && levelOutcome.passed -> audioHaptic.playLevelCompleteSound(soundEnabled)
                reward.promotedToLeague != null -> audioHaptic.playRankPromotionSound(soundEnabled)
                reward.leveledUpTo != null -> audioHaptic.playLevelUpSound(soundEnabled)
                reward.isNewRecord -> audioHaptic.playNewRecordSound(soundEnabled)
                reward.unlockedBadges.isNotEmpty() -> audioHaptic.playAchievementSound(soundEnabled)
                evaluation.percentage < 40 -> audioHaptic.playGameOverSound(soundEnabled)
                else -> audioHaptic.playCelebrationSound(soundEnabled)
            }

            val firstClearBonus = levelOutcome?.firstClearBonusXp ?: 0

            _quizState.value = state.copy(
                isQuizFinished = true,
                bossDefeated = bossDefeated,
                evaluation = evaluation,
                levelOutcome = levelOutcome,
                totalScoreAccumulated = totalScore + reward.dailyBonusPoints + reward.achievementBonusPoints + firstClearBonus,
                finalXpEarned = reward.xpEarnedTotal + firstClearBonus,
                dailyBonusPoints = reward.dailyBonusPoints,
                achievementBonusPoints = reward.achievementBonusPoints,
                bossVictoryBonusXp = reward.bossVictoryBonusXp,
                previousBestScore = reward.previousBestScore,
                previousAttemptAccuracyPct = prevAttemptAccuracy,
                isNewRecord = reward.isNewRecord,
                leveledUpTo = reward.leveledUpTo,
                promotedToLeague = reward.promotedToLeague,
                unlockedBadgesInThisSession = reward.unlockedBadges,
                cognitiveCoachAdvice = coachAdvice
            )
            lastLevelLaunchMonoMs = 0L
            _currentScreen.value = ScreenDestination.Result()
        }
    }

    private fun persistActiveSessionSnapshot() {
        val snapshot = _quizState.value
        if (snapshot.isQuizFinished || snapshot.questions.isEmpty() || snapshot.questions.any { it.type == "memory_interactive" }) {
            return
        }
        val serialized = runCatching { serializeSessionSnapshot(snapshot) }.getOrNull() ?: return
        persistSnapshotJob?.cancel()
        persistSnapshotJob = viewModelScope.launch(Dispatchers.IO) {
            snapshotMutex.withLock {
                if (!_quizState.value.isQuizFinished) {
                    runCatching {
                        repository.saveActiveSessionJson(serialized)
                    }
                }
            }
        }
    }

    private fun serializeSessionSnapshot(state: QuizSessionState): String {
        val qArr = JSONArray()
        state.questions.forEach { q ->
            qArr.put(
                JSONObject().apply {
                    put("id", q.id)
                    put("questionText", q.questionText)
                    put("options", JSONArray(q.options))
                    put("correctIndex", q.correctIndex)
                    put("explanation", q.explanation)
                    put("category", q.category.name)
                    put("difficulty", q.difficulty.name)
                    put("minAge", q.minAge)
                    put("maxAge", q.maxAge)
                    put("subCategory", q.subCategory)
                    put("source", q.source)
                }
            )
        }
        val rArr = JSONArray()
        state.results.forEach { r ->
            rArr.put(
                JSONObject().apply {
                    put("questionId", r.question.id)
                    put("selectedIndex", r.selectedIndex)
                    put("isCorrect", r.isCorrect)
                    put("timeSpentSeconds", r.timeSpentSeconds)
                    put("basePoints", r.basePoints)
                    put("speedBonus", r.speedBonus)
                    put("difficultyAtTime", r.difficultyAtTime.name)
                    put("xpEarned", r.xpEarned)
                    put("isLastSecondSave", r.isLastSecondSave)
                }
            )
        }
        return JSONObject().apply {
            put("gameMode", state.gameMode.name)
            put("category", state.category.name)
            put("isDailyChallenge", state.isDailyChallenge)
            put("isPracticeMode", state.isPracticeMode)
            put("isBlitzMode", state.isBlitzMode)
            put("isBossBattle", state.isBossBattle)
            put("isTimeWarpMode", state.isTimeWarpMode)
            put("isMistakesReview", state.isMistakesReview)
            put("isFavoritesReview", state.isFavoritesReview)
            put("challengeCode", state.challengeCode)
            put("currentIndex", state.currentIndex)
            put("currentDifficulty", state.currentDifficulty.name)
            put("highestDifficultyReached", state.highestDifficultyReached.name)
            put("remainingTimeSeconds", state.remainingTimeSeconds)
            put("totalTimeForQuestion", state.totalTimeForQuestion)
            put("isAnswerSubmitted", state.isAnswerSubmitted)
            put("selectedOptionIndex", state.selectedOptionIndex ?: -1)
            put("totalScoreAccumulated", state.totalScoreAccumulated)
            put("sessionXpAccumulated", state.sessionXpAccumulated)
            put("answerStreak", state.answerStreak)
            put("maxAnswerStreak", state.maxAnswerStreak)
            put("hintsRemaining", state.hintsRemaining)
            put("activeLevelNumber", state.activeLevelNumber ?: -1)
            put("levelTitleAr", state.levelTitleAr)
            put("levelPassThresholdPct", state.levelPassThresholdPct)
            put("categoryStageNumber", state.categoryStageNumber)
            put("questions", qArr)
            put("results", rArr)
        }.toString()
    }

    private fun deserializeSessionSnapshot(json: String): QuizSessionState? = runCatching {
        val root = JSONObject(json)
        val qArr = root.getJSONArray("questions")
        val questions = mutableListOf<Question>()
        for (i in 0 until qArr.length()) {
            val o = qArr.getJSONObject(i)
            val optsArr = o.getJSONArray("options")
            val opts = List(optsArr.length()) { idx -> optsArr.getString(idx) }
            questions.add(
                Question(
                    id = o.getString("id"),
                    questionText = o.getString("questionText"),
                    options = opts,
                    correctIndex = o.getInt("correctIndex").coerceIn(0, (opts.size - 1).coerceAtLeast(0)),
                    explanation = o.optString("explanation", ""),
                    category = runCatching { QuizCategory.valueOf(o.getString("category")) }.getOrDefault(QuizCategory.COMPREHENSIVE),
                    difficulty = runCatching { DifficultyLevel.valueOf(o.getString("difficulty")) }.getOrDefault(DifficultyLevel.MEDIUM),
                    minAge = o.optInt("minAge", 5),
                    maxAge = o.optInt("maxAge", 99),
                    subCategory = o.optString("subCategory", ""),
                    source = o.optString("source", "fixed")
                )
            )
        }
        val byId = questions.associateBy { it.id }
        val rArr = root.optJSONArray("results") ?: JSONArray()
        val results = mutableListOf<QuestionAnswerResult>()
        for (i in 0 until rArr.length()) {
            val rObj = rArr.getJSONObject(i)
            val q = byId[rObj.getString("questionId")] ?: continue
            results.add(
                QuestionAnswerResult(
                    question = q,
                    selectedIndex = rObj.optInt("selectedIndex", -1),
                    isCorrect = rObj.optBoolean("isCorrect", false),
                    timeSpentSeconds = rObj.optInt("timeSpentSeconds", 1),
                    basePoints = rObj.optInt("basePoints", 10),
                    speedBonus = rObj.optInt("speedBonus", 0),
                    difficultyAtTime = runCatching { DifficultyLevel.valueOf(rObj.optString("difficultyAtTime", "MEDIUM")) }.getOrDefault(DifficultyLevel.MEDIUM),
                    xpEarned = rObj.optInt("xpEarned", 0),
                    isLastSecondSave = rObj.optBoolean("isLastSecondSave", false)
                )
            )
        }
        val sel = root.optInt("selectedOptionIndex", -1)
        val savedLevelNum = root.optInt("activeLevelNumber", -1)
        QuizSessionState(
            gameMode = runCatching { QuizGameMode.valueOf(root.optString("gameMode", "STANDARD")) }.getOrDefault(QuizGameMode.STANDARD),
            category = runCatching { QuizCategory.valueOf(root.getString("category")) }.getOrDefault(QuizCategory.COMPREHENSIVE),
            isDailyChallenge = root.optBoolean("isDailyChallenge", false),
            isPracticeMode = root.optBoolean("isPracticeMode", false),
            isBlitzMode = root.optBoolean("isBlitzMode", false),
            isBossBattle = root.optBoolean("isBossBattle", false),
            isTimeWarpMode = root.optBoolean("isTimeWarpMode", false),
            isMistakesReview = root.optBoolean("isMistakesReview", false),
            isFavoritesReview = root.optBoolean("isFavoritesReview", false),
            challengeCode = root.optString("challengeCode", ""),
            questions = questions,
            currentIndex = root.optInt("currentIndex", 0).coerceIn(0, (questions.size - 1).coerceAtLeast(0)),
            currentDifficulty = runCatching { DifficultyLevel.valueOf(root.optString("currentDifficulty", "MEDIUM")) }.getOrDefault(DifficultyLevel.MEDIUM),
            highestDifficultyReached = runCatching { DifficultyLevel.valueOf(root.optString("highestDifficultyReached", "MEDIUM")) }.getOrDefault(DifficultyLevel.MEDIUM),
            remainingTimeSeconds = root.optInt("remainingTimeSeconds", 30),
            totalTimeForQuestion = root.optInt("totalTimeForQuestion", 30),
            isAnswerSubmitted = root.optBoolean("isAnswerSubmitted", false),
            selectedOptionIndex = if (sel >= 0) sel else null,
            results = results,
            totalScoreAccumulated = root.optInt("totalScoreAccumulated", 0),
            sessionXpAccumulated = root.optInt("sessionXpAccumulated", 0),
            answerStreak = root.optInt("answerStreak", 0),
            maxAnswerStreak = root.optInt("maxAnswerStreak", 0),
            hintsRemaining = root.optInt("hintsRemaining", DEFAULT_HINTS_PER_SESSION),
            activeLevelNumber = if (savedLevelNum > 0) savedLevelNum else null,
            levelTitleAr = root.optString("levelTitleAr", ""),
            levelPassThresholdPct = root.optInt("levelPassThresholdPct", 60),
            categoryStageNumber = root.optInt("categoryStageNumber", 1).coerceAtLeast(1)
        )
    }.getOrNull()
}
