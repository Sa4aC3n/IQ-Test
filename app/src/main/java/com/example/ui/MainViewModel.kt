package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.generator.QuestionEngine
import com.example.data.local.AchievementEntity
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.FavoriteQuestionEntity
import com.example.data.local.MistakeEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.questionBank.PackImportResult
import com.example.data.questionBank.QuestionPackInfo
import com.example.data.questionBank.QuestionRepository
import com.example.data.repository.AppRepository
import com.example.data.repository.QuestionBank
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.Question
import com.example.domain.model.QuestionAnswerResult
import com.example.domain.model.QuizCategory
import com.example.domain.model.QuizEvaluation
import com.example.util.AudioHapticService
import com.example.util.DailyNotificationHelper
import com.example.util.DailyReminderScheduler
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
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface ScreenDestination {
    data object Splash : ScreenDestination
    data object Registration : ScreenDestination
    data object Home : ScreenDestination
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
    val category: QuizCategory = QuizCategory.COMPREHENSIVE,
    val isDailyChallenge: Boolean = false,
    val isPracticeMode: Boolean = false,
    val isFavoritesReview: Boolean = false,
    val questions: List<Question> = emptyList(),
    val currentIndex: Int = 0,
    val currentDifficulty: DifficultyLevel = DifficultyLevel.EASY,
    val consecutiveCorrect: Int = 0,
    val consecutiveWrong: Int = 0,
    val highestDifficultyReached: DifficultyLevel = DifficultyLevel.EASY,
    val remainingTimeSeconds: Int = 30,
    val totalTimeForQuestion: Int = 30,
    val isAnswerSubmitted: Boolean = false,
    val selectedOptionIndex: Int? = null,
    val isTimedOut: Boolean = false,
    val results: List<QuestionAnswerResult> = emptyList(),
    val totalScoreAccumulated: Int = 0,
    val dailyBonusPoints: Int = 0,
    val achievementBonusPoints: Int = 0,
    val adaptiveMessage: String? = null,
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
    val eliminatedOptionIndices: Set<Int> = emptySet()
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

    init {
        viewModelScope.launch {
            repository.initDefaultDataIfNeeded()
            val profile = repository.getUserProfile()
            if (profile?.isDailyReminderEnabled != false) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            }
        }
        // Load modular JSON question packs asynchronously off the Main Thread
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

    fun navigateTo(destination: ScreenDestination) {
        if (destination !is ScreenDestination.Quiz) {
            startSessionJob?.cancel()
            timerJob?.cancel()
        }
        _currentScreen.value = destination
    }

    /**
     * Clean back-stack navigation so pressing Back returns logically instead of abruptly exiting.
     * Returns true if handled, false if the Activity should finish.
     */
    fun navigateBack(): Boolean {
        return when (_currentScreen.value) {
            is ScreenDestination.ProfileEdit -> {
                navigateTo(ScreenDestination.Settings)
                true
            }
            is ScreenDestination.Settings,
            is ScreenDestination.Rewards,
            is ScreenDestination.History,
            is ScreenDestination.Result -> {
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
            repository.updateSettings(sound, vibration, darkMode, dailyReminder)
            if (dailyReminder) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            } else {
                DailyReminderScheduler.cancelDailyReminder(getApplication())
            }
        }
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
    // QUIZ MODES: STANDARD, PRACTICE, BLITZ, MISTAKES, FAVORITES, RESUME
    // ==========================================

    fun startBlitzQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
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
                category = QuizCategory.COMPREHENSIVE,
                isDailyChallenge = false,
                isPracticeMode = false,
                isBlitzMode = true,
                isMistakesReview = false,
                isFavoritesReview = false,
                questions = blitzQuestions,
                currentIndex = 0,
                currentDifficulty = DifficultyLevel.HARD,
                highestDifficultyReached = DifficultyLevel.HARD,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                results = emptyList(),
                totalScoreAccumulated = 0,
                adaptiveMessage = "⚡ وضع ومضات الاسترجاع الفائق: لديك ٧ ثوانٍ فقط لكل سؤال لتشغيل سرعة البديهة!",
                isQuizFinished = false,
                questionStartTimestampMs = System.currentTimeMillis(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION,
                eliminatedOptionIndices = emptySet()
            )

            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startQuiz(
        category: QuizCategory,
        isDailyChallenge: Boolean = false,
        isPracticeMode: Boolean = false
    ) {
        startSessionJob?.cancel()
        timerJob?.cancel()
        startSessionJob = viewModelScope.launch {
            startQuizInternal(category, isDailyChallenge, isPracticeMode)
        }
    }

    private suspend fun startQuizInternal(
        category: QuizCategory,
        isDailyChallenge: Boolean,
        isPracticeMode: Boolean = false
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

        val initialDifficulty = when (AgeGroupTier.fromAge(userAge)) {
            AgeGroupTier.JUNIOR -> DifficultyLevel.EASY
            AgeGroupTier.YOUNG -> DifficultyLevel.EASY
            AgeGroupTier.INTERMEDIATE -> DifficultyLevel.MEDIUM
            AgeGroupTier.ADVANCED -> DifficultyLevel.MEDIUM
            AgeGroupTier.GENIUS -> DifficultyLevel.HARD
        }

        val sessionQuestions = if (isDailyChallenge) {
            questionRepository.getDailyChallengeQuestions(
                userAge = userAge,
                initialDifficulty = initialDifficulty,
                excludedSignatures = answeredSigs
            )
        } else {
            // Balanced difficulty progression across the 10-question session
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

        _quizState.value = QuizSessionState(
            category = category,
            isDailyChallenge = isDailyChallenge,
            isPracticeMode = isPracticeMode,
            isBlitzMode = false,
            isMistakesReview = false,
            isFavoritesReview = false,
            questions = sessionQuestions,
            currentIndex = 0,
            currentDifficulty = firstQuestion.difficulty,
            highestDifficultyReached = firstQuestion.difficulty,
            remainingTimeSeconds = timeLimit,
            totalTimeForQuestion = timeLimit,
            isAnswerSubmitted = false,
            selectedOptionIndex = null,
            isTimedOut = false,
            results = emptyList(),
            totalScoreAccumulated = 0,
            adaptiveMessage = if (isPracticeMode) "🧘 وضع التدريب الهادئ: بلا مؤقت زمني للتركيز والتعلم العميق." else null,
            isQuizFinished = false,
            questionStartTimestampMs = System.currentTimeMillis(),
            hintsRemaining = DEFAULT_HINTS_PER_SESSION,
            eliminatedOptionIndices = emptySet()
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
                category = QuizCategory.COMPREHENSIVE,
                isDailyChallenge = false,
                isPracticeMode = false,
                isBlitzMode = false,
                isMistakesReview = true,
                isFavoritesReview = false,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = firstQuestion.difficulty,
                highestDifficultyReached = firstQuestion.difficulty,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                results = emptyList(),
                totalScoreAccumulated = 0,
                adaptiveMessage = "🎯 اختبار مراجعة الأخطاء: فرصة ذهبية لإتقان الأسئلة السابقة!",
                isQuizFinished = false,
                questionStartTimestampMs = System.currentTimeMillis(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION,
                eliminatedOptionIndices = emptySet()
            )

            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            persistActiveSessionSnapshot()
            startQuestionTimer()
        }
    }

    fun startFavoritesQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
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
                category = QuizCategory.COMPREHENSIVE,
                isDailyChallenge = false,
                isPracticeMode = true,
                isBlitzMode = false,
                isMistakesReview = false,
                isFavoritesReview = true,
                questions = questionsList,
                currentIndex = 0,
                currentDifficulty = firstQuestion.difficulty,
                highestDifficultyReached = firstQuestion.difficulty,
                remainingTimeSeconds = 0,
                totalTimeForQuestion = 0,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                results = emptyList(),
                totalScoreAccumulated = 0,
                adaptiveMessage = "⭐ تدريب الأسئلة المفضلة (${questionsList.size} أسئلة)",
                isQuizFinished = false,
                questionStartTimestampMs = System.currentTimeMillis(),
                hintsRemaining = DEFAULT_HINTS_PER_SESSION,
                eliminatedOptionIndices = emptySet()
            )
            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            startQuestionTimer()
        }
    }

    fun resumeSavedQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        startSessionJob = viewModelScope.launch {
            val json = repository.getSavedSessionJson() ?: return@launch
            val restored = deserializeSessionSnapshot(json)
            if (restored == null || restored.questions.isEmpty() || restored.currentIndex >= restored.questions.size) {
                repository.clearSavedSession()
                return@launch
            }
            _quizState.value = restored.copy(
                questionStartTimestampMs = System.currentTimeMillis()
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
        if (state.isAnswerSubmitted || state.memoryPhase == MemoryPhase.MEMORIZING) return
        if (state.hintsRemaining <= 0 || state.eliminatedOptionIndices.isNotEmpty()) return
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val wrongIndices = currentQ.options.indices.filter { it != currentQ.correctIndex }
        if (wrongIndices.size < 2) return
        val toEliminate = wrongIndices.shuffled().take(2).toSet()
        _quizState.value = state.copy(
            hintsRemaining = state.hintsRemaining - 1,
            eliminatedOptionIndices = toEliminate
        )
    }

    private fun startQuestionTimer() {
        timerJob?.cancel()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val memChallenge = currentQ.memoryChallenge

        if (memChallenge != null && currentQ.type == "memory_interactive") {
            val memDuration = memChallenge.displayDurationSeconds.coerceAtLeast(3)
            _quizState.value = state.copy(
                memoryPhase = MemoryPhase.MEMORIZING,
                memoryCountdownRemaining = memDuration,
                memoryTotalCountdown = memDuration
            )
            timerJob = viewModelScope.launch {
                var memRemaining = memDuration
                while (memRemaining > 0) {
                    delay(1000)
                    memRemaining--
                    _quizState.value = _quizState.value.copy(memoryCountdownRemaining = memRemaining)
                }
                completeMemorizationAndStartRecall()
            }
        } else {
            _quizState.value = state.copy(
                memoryPhase = MemoryPhase.RECALLING,
                questionStartTimestampMs = System.currentTimeMillis()
            )
            if (!state.isPracticeMode) {
                startRecallTimer()
            }
        }
    }

    fun completeMemorizationAndStartRecall() {
        timerJob?.cancel()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val timeLimit = when {
            state.isPracticeMode -> 0
            state.isBlitzMode -> BLITZ_TIME_LIMIT_SECONDS
            else -> currentQ.difficulty.timeLimitSeconds
        }

        _quizState.value = state.copy(
            memoryPhase = MemoryPhase.RECALLING,
            remainingTimeSeconds = timeLimit,
            totalTimeForQuestion = timeLimit,
            questionStartTimestampMs = System.currentTimeMillis()
        )
        if (!state.isPracticeMode) {
            startRecallTimer()
        }
    }

    private fun startRecallTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            if (_quizState.value.questionStartTimestampMs == 0L) {
                _quizState.value = _quizState.value.copy(questionStartTimestampMs = System.currentTimeMillis())
            }
            var remaining = _quizState.value.remainingTimeSeconds

            while (remaining > 0) {
                delay(1000)
                if (_quizState.value.isAnswerSubmitted) {
                    return@launch
                }
                remaining--
                val soundEnabled = userProfile.value?.isSoundEnabled ?: true
                if (remaining in 1..4) {
                    audioHaptic.playTimerWarningSound(soundEnabled)
                }
                _quizState.value = _quizState.value.copy(remainingTimeSeconds = remaining)
            }

            if (!_quizState.value.isAnswerSubmitted) {
                handleTimeout()
            }
        }
    }

    private fun handleTimeout() {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.questions.isEmpty()) return

        val currentQ = state.questions[state.currentIndex]
        val soundEnabled = userProfile.value?.isSoundEnabled ?: true
        val vibEnabled = userProfile.value?.isVibrationEnabled ?: true

        audioHaptic.playWrongSound(soundEnabled)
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
            difficultyAtTime = state.currentDifficulty
        )

        val newConsecutiveWrong = state.consecutiveWrong + 1
        var newDifficulty = state.currentDifficulty
        var adaptiveMsg: String? = null

        if (newConsecutiveWrong >= 2) {
            newDifficulty = state.currentDifficulty.prevLevel()
            adaptiveMsg = "💪 لا بأس، قمنا بتعديل الصعوبة لمساعدتك على التركيز!"
        }

        val updatedResults = state.results + resultRecord
        val avgSec = if (updatedResults.isNotEmpty()) updatedResults.map { it.timeSpentSeconds }.average().toFloat() else 0f

        _quizState.value = state.copy(
            isAnswerSubmitted = true,
            isTimedOut = true,
            selectedOptionIndex = null,
            consecutiveCorrect = 0,
            consecutiveWrong = newConsecutiveWrong,
            currentDifficulty = newDifficulty,
            adaptiveMessage = adaptiveMsg,
            results = updatedResults,
            averageResponseTimeSeconds = avgSec,
            lastSpeedTitleAr = "⏱️ انتهى الوقت المحدد"
        )
        persistActiveSessionSnapshot()
    }

    fun submitAnswer(optionIndex: Int) {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.questions.isEmpty()) return
        if (optionIndex in state.eliminatedOptionIndices) return

        timerJob?.cancel()

        val currentQ = state.questions[state.currentIndex]
        val isCorrect = (optionIndex == currentQ.correctIndex)

        val now = System.currentTimeMillis()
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
            audioHaptic.playCorrectSound(soundEnabled)
            audioHaptic.vibrateSuccess(vibEnabled)
            newConsecutiveCorrect++
            newConsecutiveWrong = 0

            if (newConsecutiveCorrect >= 3) {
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

            if (newConsecutiveWrong >= 2) {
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
            difficultyAtTime = state.currentDifficulty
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
            currentDifficulty = newDifficulty,
            highestDifficultyReached = highestDiff,
            adaptiveMessage = adaptiveMsg,
            totalScoreAccumulated = state.totalScoreAccumulated + earnedForQuestion,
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
        val nextIdx = state.currentIndex + 1

        if (nextIdx < state.questions.size) {
            val nextQ = state.questions[nextIdx]
            val timeLimit = when {
                state.isPracticeMode -> 0
                state.isBlitzMode -> BLITZ_TIME_LIMIT_SECONDS
                else -> nextQ.difficulty.timeLimitSeconds
            }

            _quizState.value = state.copy(
                currentIndex = nextIdx,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                adaptiveMessage = null,
                eliminatedOptionIndices = emptySet(),
                questionStartTimestampMs = System.currentTimeMillis()
            )
            persistActiveSessionSnapshot()
            startQuestionTimer()
        } else {
            finishQuiz()
        }
    }

    private fun finishQuiz() {
        timerJob?.cancel()
        val state = _quizState.value
        val totalQuestions = state.questions.size
        val correctCount = state.results.count { it.isCorrect }
        val totalScore = state.totalScoreAccumulated
        val speedBonusSum = state.results.sumOf { it.speedBonus }
        val totalTime = state.results.sumOf { it.timeSpentSeconds }
        val evaluation = QuizEvaluation.calculate(correctCount, totalQuestions)

        val soundEnabled = userProfile.value?.isSoundEnabled ?: true
        audioHaptic.playCelebrationSound(soundEnabled)

        val avgSpeed = if (state.results.isNotEmpty()) state.results.map { it.timeSpentSeconds }.average().toFloat() else 0f
        val accuracy = if (totalQuestions > 0) (correctCount.toFloat() / totalQuestions) else 0f

        val coachAdvice = when {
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
            val reward = repository.recordQuizCompletionWithRewards(
                categoryName = state.category.titleAr,
                categoryIcon = state.category.iconEmoji,
                earnedScore = totalScore,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                highestDifficulty = state.highestDifficultyReached.titleAr,
                timeSpentSeconds = totalTime,
                speedBonusTotal = speedBonusSum,
                isDailyChallenge = state.isDailyChallenge
            )

            _quizState.value = state.copy(
                isQuizFinished = true,
                evaluation = evaluation,
                totalScoreAccumulated = totalScore + reward.dailyBonusPoints + reward.achievementBonusPoints,
                dailyBonusPoints = reward.dailyBonusPoints,
                achievementBonusPoints = reward.achievementBonusPoints,
                unlockedBadgesInThisSession = reward.unlockedBadges,
                cognitiveCoachAdvice = coachAdvice
            )
            _currentScreen.value = ScreenDestination.Result()
        }
    }

    private fun persistActiveSessionSnapshot() {
        val state = _quizState.value
        if (state.isQuizFinished || state.questions.isEmpty() || state.questions.any { it.type == "memory_interactive" }) {
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val json = serializeSessionSnapshot(state)
                repository.saveActiveSessionJson(json)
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
                }
            )
        }
        return JSONObject().apply {
            put("category", state.category.name)
            put("isDailyChallenge", state.isDailyChallenge)
            put("isPracticeMode", state.isPracticeMode)
            put("isBlitzMode", state.isBlitzMode)
            put("isMistakesReview", state.isMistakesReview)
            put("isFavoritesReview", state.isFavoritesReview)
            put("currentIndex", state.currentIndex)
            put("currentDifficulty", state.currentDifficulty.name)
            put("highestDifficultyReached", state.highestDifficultyReached.name)
            put("remainingTimeSeconds", state.remainingTimeSeconds)
            put("totalTimeForQuestion", state.totalTimeForQuestion)
            put("isAnswerSubmitted", state.isAnswerSubmitted)
            put("selectedOptionIndex", state.selectedOptionIndex ?: -1)
            put("totalScoreAccumulated", state.totalScoreAccumulated)
            put("hintsRemaining", state.hintsRemaining)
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
                    difficultyAtTime = runCatching { DifficultyLevel.valueOf(rObj.optString("difficultyAtTime", "MEDIUM")) }.getOrDefault(DifficultyLevel.MEDIUM)
                )
            )
        }
        val sel = root.optInt("selectedOptionIndex", -1)
        QuizSessionState(
            category = runCatching { QuizCategory.valueOf(root.getString("category")) }.getOrDefault(QuizCategory.COMPREHENSIVE),
            isDailyChallenge = root.optBoolean("isDailyChallenge", false),
            isPracticeMode = root.optBoolean("isPracticeMode", false),
            isBlitzMode = root.optBoolean("isBlitzMode", false),
            isMistakesReview = root.optBoolean("isMistakesReview", false),
            isFavoritesReview = root.optBoolean("isFavoritesReview", false),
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
            hintsRemaining = root.optInt("hintsRemaining", DEFAULT_HINTS_PER_SESSION)
        )
    }.getOrNull()
}
