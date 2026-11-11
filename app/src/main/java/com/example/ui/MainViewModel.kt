package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AchievementEntity
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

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
    MEMORIZING, // Displaying items to memorize
    RECALLING   // Items hidden, question & answers active
}

data class QuizSessionState(
    val category: QuizCategory = QuizCategory.COMPREHENSIVE,
    val isDailyChallenge: Boolean = false,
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
    val cognitiveCoachAdvice: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    companion object {
        const val BLITZ_TIME_LIMIT_SECONDS = 7
        const val BLITZ_BASE_POINTS = 25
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

    val mistakes: StateFlow<List<com.example.data.local.MistakeEntity>> = repository.mistakesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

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
            // Schedule reminder if enabled
            val profile = repository.getUserProfile()
            if (profile?.isDailyReminderEnabled != false) {
                DailyReminderScheduler.scheduleDailyReminder(getApplication())
            }
        }
    }

    fun navigateTo(destination: ScreenDestination) {
        if (destination !is ScreenDestination.Quiz) {
            startSessionJob?.cancel()
            timerJob?.cancel()
        }
        _currentScreen.value = destination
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

    fun triggerTestNotification() {
        DailyReminderScheduler.triggerTestNotification(getApplication())
    }

    fun playTestReminderSound() {
        DailyNotificationHelper.playPreviewSound(getApplication())
    }

    fun selectThemePalette(paletteId: String) {
        viewModelScope.launch {
            repository.updateThemePalette(paletteId)
        }
    }

    fun startBlitzQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        startSessionJob = viewModelScope.launch {
            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 10
            val answeredSigs = repository.getAnsweredSignatures()

            val nonInteractivePool = questionRepository.getAllQuestions()
                .filter { it.type != "memory_interactive" }

            val ageAppropriate = nonInteractivePool.filter { q ->
                userAge in q.minAge..q.maxAge || (userAge >= 18 && q.minAge <= userAge && q.maxAge >= 99)
            }.ifEmpty { nonInteractivePool }

            val unseenAgeAppropriate = ageAppropriate.filter { q ->
                !answeredSigs.contains(com.example.data.generator.QuestionEngine.computeQuestionSignature(q.questionText))
            }

            val selectedQuestions = mutableListOf<Question>()
            selectedQuestions.addAll(unseenAgeAppropriate.shuffled().take(10))
            if (selectedQuestions.size < 10) {
                val usedIds = selectedQuestions.map { it.id }.toSet()
                selectedQuestions.addAll(
                    ageAppropriate.filter { it.id !in usedIds }.shuffled().take(10 - selectedQuestions.size)
                )
            }
            if (selectedQuestions.size < 10) {
                val usedIds = selectedQuestions.map { it.id }.toSet()
                selectedQuestions.addAll(
                    nonInteractivePool.filter { it.id !in usedIds }.shuffled().take(10 - selectedQuestions.size)
                )
            }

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
                isBlitzMode = true,
                isMistakesReview = false,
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
                adaptiveMessage = "⚡ وضع ومضات الاسترجاع الفائق: لديك ٧ ثوانٍ فقط لكل سؤال لتشغيل سرعة البديهة والتركيز الفائق!",
                isQuizFinished = false,
                questionStartTimestampMs = System.currentTimeMillis()
            )

            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            startQuestionTimer()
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
    // QUIZ FLOW & ADAPTIVE LOGIC
    // ==========================================

    fun startQuiz(category: QuizCategory, isDailyChallenge: Boolean = false) {
        startSessionJob?.cancel()
        timerJob?.cancel()
        startSessionJob = viewModelScope.launch {
            startQuizInternal(category, isDailyChallenge)
        }
    }

    private suspend fun startQuizInternal(category: QuizCategory, isDailyChallenge: Boolean) {
        if (isDailyChallenge && repository.isDailyChallengeCompletedToday()) {
            if (_currentScreen.value is ScreenDestination.Splash) {
                _currentScreen.value = ScreenDestination.Home
            }
            return
        }

        val profile = userProfile.value ?: repository.getUserProfile()
        val userAge = profile?.calculatedAge ?: 10
        val answeredSigs = repository.getAnsweredSignatures()

        // Initial difficulty baseline according to user age group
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
            val questionsList = mutableListOf<Question>()
            val askedIds = mutableSetOf<String>()
            val currentDiff = initialDifficulty

            for (i in 0 until 10) {
                val candidates = questionRepository.getCandidateQuestions(
                    userAge = userAge,
                    category = category,
                    targetDifficulty = currentDiff,
                    excludedIds = askedIds,
                    excludedSignatures = answeredSigs
                )
                val picked = candidates.randomOrNull()
                    ?: com.example.data.generator.QuestionEngine.generateDynamicQuestion(category, userAge, currentDiff)
                questionsList.add(picked)
                askedIds.add(picked.id)
            }

            if (questionsList.isEmpty()) {
                questionsList.addAll(questionRepository.getAllQuestions().take(10))
            }
            questionsList
        }

        val firstQuestion = sessionQuestions.firstOrNull() ?: QuestionBank.allQuestions.first()
        val timeLimit = firstQuestion.difficulty.timeLimitSeconds

        _quizState.value = QuizSessionState(
            category = category,
            isDailyChallenge = isDailyChallenge,
            isBlitzMode = false,
            isMistakesReview = false,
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
            adaptiveMessage = null,
            isQuizFinished = false,
            questionStartTimestampMs = System.currentTimeMillis()
        )

        _currentScreen.value = ScreenDestination.Quiz(category, isDailyChallenge)
        startQuestionTimer()
    }

    fun startMistakesReviewQuiz() {
        startSessionJob?.cancel()
        timerJob?.cancel()
        startSessionJob = viewModelScope.launch {
            val mistakesList: List<com.example.data.local.MistakeEntity> = repository.getMistakesList()
            if (mistakesList.isEmpty()) {
                startQuizInternal(QuizCategory.COMPREHENSIVE, isDailyChallenge = false)
                return@launch
            }

            val profile = userProfile.value ?: repository.getUserProfile()
            val userAge = profile?.calculatedAge ?: 10

            val questionsList: List<Question> = mistakesList.take(10).mapNotNull { m: com.example.data.local.MistakeEntity ->
                val opts = m.optionsJoined.split("||").filter { it.isNotBlank() }
                if (opts.size < 2) return@mapNotNull null
                val cat = try {
                    QuizCategory.valueOf(m.categoryId)
                } catch (_: Exception) {
                    QuizCategory.COMPREHENSIVE
                }
                val diff = try {
                    DifficultyLevel.valueOf(m.difficultyStr)
                } catch (_: Exception) {
                    DifficultyLevel.MEDIUM
                }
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
                isBlitzMode = false,
                isMistakesReview = true,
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
                questionStartTimestampMs = System.currentTimeMillis()
            )

            _currentScreen.value = ScreenDestination.Quiz(QuizCategory.COMPREHENSIVE, false)
            startQuestionTimer()
        }
    }

    private fun startQuestionTimer() {
        timerJob?.cancel()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val memChallenge = currentQ.memoryChallenge

        if (memChallenge != null && currentQ.type == "memory_interactive") {
            // Phase 1: Memorization countdown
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
            startRecallTimer()
        }
    }

    fun completeMemorizationAndStartRecall() {
        timerJob?.cancel()
        val state = _quizState.value
        val currentQ = state.questions.getOrNull(state.currentIndex) ?: return
        val timeLimit = if (state.isBlitzMode) BLITZ_TIME_LIMIT_SECONDS else currentQ.difficulty.timeLimitSeconds

        _quizState.value = state.copy(
            memoryPhase = MemoryPhase.RECALLING,
            remainingTimeSeconds = timeLimit,
            totalTimeForQuestion = timeLimit,
            questionStartTimestampMs = System.currentTimeMillis()
        )
        startRecallTimer()
    }

    private fun startRecallTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            if (_quizState.value.questionStartTimestampMs == 0L) {
                _quizState.value = _quizState.value.copy(questionStartTimestampMs = System.currentTimeMillis())
            }
            val totalTime = _quizState.value.totalTimeForQuestion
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
                com.example.data.generator.QuestionEngine.computeQuestionSignature(currentQ.questionText),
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
    }

    fun submitAnswer(optionIndex: Int) {
        val state = _quizState.value
        if (state.isAnswerSubmitted || state.questions.isEmpty()) return

        timerJob?.cancel()

        val currentQ = state.questions[state.currentIndex]
        val isCorrect = (optionIndex == currentQ.correctIndex)
        val timeSpent = (state.totalTimeForQuestion - state.remainingTimeSeconds).coerceAtLeast(1)

        val now = System.currentTimeMillis()
        val startMs = state.questionStartTimestampMs
        val responseMs = if (startMs > 0L) (now - startMs).coerceAtLeast(150L) else (timeSpent * 1000L)
        val speedTitle = when {
            responseMs < 2500L -> "⚡ استرجاع فائق (خارق)"
            responseMs < 5000L -> "🚀 سرعة بديهة ممتازة"
            responseMs < 10000L -> "🧠 استرجاع تحليلي متزن"
            else -> "⏱️ تفكير متأنٍ"
        }
        val isRapid = (responseMs < 3500L)

        val soundEnabled = userProfile.value?.isSoundEnabled ?: true
        val vibEnabled = userProfile.value?.isVibrationEnabled ?: true

        // Speed bonus: up to 50% extra if answered quickly
        val effectiveBasePoints = if (state.isBlitzMode) BLITZ_BASE_POINTS else currentQ.difficulty.basePoints
        val speedRatio = (state.remainingTimeSeconds.toFloat() / state.totalTimeForQuestion.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        val speedBonus = if (isCorrect) (effectiveBasePoints * 0.5f * speedRatio).toInt() else 0
        val earnedForQuestion = if (isCorrect) effectiveBasePoints + speedBonus else 0

        var newConsecutiveCorrect = state.consecutiveCorrect
        var newConsecutiveWrong = state.consecutiveWrong
        var newDifficulty = state.currentDifficulty
        var adaptiveMsg: String? = null

        viewModelScope.launch {
            val sig = com.example.data.generator.QuestionEngine.computeQuestionSignature(currentQ.questionText)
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

            // 3 consecutive correct -> step up difficulty!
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

            // 2 consecutive wrong -> step down difficulty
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
    }

    fun nextQuestion() {
        val state = _quizState.value
        val nextIdx = state.currentIndex + 1

        if (nextIdx < state.questions.size) {
            val nextQ = state.questions[nextIdx]
            val timeLimit = if (state.isBlitzMode) BLITZ_TIME_LIMIT_SECONDS else nextQ.difficulty.timeLimitSeconds

            _quizState.value = state.copy(
                currentIndex = nextIdx,
                remainingTimeSeconds = timeLimit,
                totalTimeForQuestion = timeLimit,
                isAnswerSubmitted = false,
                selectedOptionIndex = null,
                isTimedOut = false,
                adaptiveMessage = null,
                questionStartTimestampMs = System.currentTimeMillis()
            )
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
            accuracy >= 0.9f && avgSpeed <= 3.5f ->
                "🚀 تشخيص الذكاء العصبي الاستثنائي: أظهرت توافقاً مبهراً بين الدقة وسرعة الاسترجاع الفائقة! تشابكاتك العصبية في أعلى جاهزية."
            accuracy >= 0.8f && avgSpeed > 5.0f ->
                "🧠 تشخيص التحليل المتزن: عمق معرفي ممتاز ودقة متزنة. الخطوة التالية هي تحفيز سرعة الاسترجاع البديهي لتقليص زمن الإجابة."
            accuracy < 0.6f && avgSpeed <= 2.5f ->
                "⚡ تشخيص الاندفاع المعرفي: سرعة رد فعلك خارقة ولكنها سبقت المعالجة المنطقية، التريث ثانية واحدة سيرفع دقة نتائجك بنسبة ملحوظة."
            state.isBlitzMode ->
                "🔥 أداء بطل ومضات الاسترجاع: تدريب الاستجابة تحت الضغط العالي يرفع مناعة التفكير والبديهة العصبية بنجاح."
            else ->
                "💡 تقرير التطور الذهني: أداء طيب ومؤشرات واعدة في ربط المفاهيم، استمر في التحديات لترسيخ سعة الذاكرة العاملة."
        }

        viewModelScope.launch {
            val unlockedBadges = repository.recordQuizCompletion(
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
                unlockedBadgesInThisSession = unlockedBadges,
                cognitiveCoachAdvice = coachAdvice
            )
            _currentScreen.value = ScreenDestination.Result()
        }
    }
}
