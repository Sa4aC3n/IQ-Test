package com.example.data.repository

import android.content.Context
import androidx.room.Room
import com.example.data.local.AchievementEntity
import com.example.data.local.AnsweredQuestionEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.FavoriteQuestionEntity
import com.example.data.local.MistakeEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.SavedQuizSessionEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class QuizCompletionReward(
    val unlockedBadges: List<String>,
    val dailyBonusPoints: Int,
    val achievementBonusPoints: Int
)

class AppRepository private constructor(context: Context) {

    private val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "ekhtabir_zakaak_db"
    )
        .addMigrations(AppDatabase.MIGRATION_5_6)
        .build()

    private val userProfileDao = db.userProfileDao()
    private val quizHistoryDao = db.quizHistoryDao()
    private val challengeHistoryDao = db.challengeHistoryDao()
    private val achievementDao = db.achievementDao()
    private val mistakeDao = db.mistakeDao()
    private val answeredQuestionDao = db.answeredQuestionDao()
    private val favoriteQuestionDao = db.favoriteQuestionDao()
    private val savedSessionDao = db.savedSessionDao()

    val userProfileFlow: Flow<UserProfileEntity?> = userProfileDao.getUserProfile()
    val quizHistoryFlow: Flow<List<QuizHistoryEntity>> = quizHistoryDao.getAllHistory()
    val challengeHistoryFlow: Flow<List<ChallengeHistoryEntity>> = challengeHistoryDao.getAllChallenges()
    val achievementsFlow: Flow<List<AchievementEntity>> = achievementDao.getAllAchievements()
    val mistakesFlow: Flow<List<MistakeEntity>> = mistakeDao.getAllMistakes()
    val favoritesFlow: Flow<List<FavoriteQuestionEntity>> = favoriteQuestionDao.getAllFavorites()
    val savedSessionFlow: Flow<SavedQuizSessionEntity?> = savedSessionDao.observeSavedSession()

    suspend fun initDefaultDataIfNeeded() = withContext(Dispatchers.IO) {
        achievementDao.insertDefaultAchievements(QuestionBank.defaultAchievements)
    }

    suspend fun getUserProfile(): UserProfileEntity? = withContext(Dispatchers.IO) {
        userProfileDao.getUserProfileDirect()
    }

    suspend fun createOrUpdateProfile(
        name: String,
        birthYear: Int,
        birthMonth: Int,
        birthDay: Int
    ): UserProfileEntity = withContext(Dispatchers.IO) {
        val safeDay = clampDayOfMonth(birthYear, birthMonth, birthDay)
        val age = calculateAge(birthYear, birthMonth, safeDay)
        val ageGroup = AgeGroupTier.fromAge(age).levelNumber
        val todayStr = getTodayDateString()

        val existing = userProfileDao.getUserProfileDirect()
        val profile = existing?.copy(
            name = name,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = safeDay,
            calculatedAge = age,
            ageGroup = ageGroup
        ) ?: UserProfileEntity(
            id = 1,
            name = name,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = safeDay,
            calculatedAge = age,
            ageGroup = ageGroup,
            lastActiveDate = todayStr,
            themeMode = "SYSTEM"
        )

        userProfileDao.insertOrUpdateProfile(profile)
        initDefaultDataIfNeeded()
        profile
    }

    suspend fun updateSettings(
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        darkMode: Boolean,
        dailyReminderEnabled: Boolean = true,
        themeMode: String? = null
    ) = withContext(Dispatchers.IO) {
        userProfileDao.updatePreferencesColumns(
            sound = soundEnabled,
            vibration = vibrationEnabled,
            dailyReminder = dailyReminderEnabled
        )
        if (themeMode != null) {
            updateThemeMode(themeMode)
        }
    }

    suspend fun updateThemeMode(themeMode: String) = withContext(Dispatchers.IO) {
        val normalized = when (themeMode.uppercase(Locale.US)) {
            "LIGHT", "DARK", "SYSTEM" -> themeMode.uppercase(Locale.US)
            else -> "SYSTEM"
        }
        userProfileDao.updateThemeModeColumn(
            themeMode = normalized,
            isDarkMode = normalized == "DARK"
        )
    }

    suspend fun updateThemePalette(paletteId: String) = withContext(Dispatchers.IO) {
        userProfileDao.updateThemePaletteColumn(paletteId = paletteId)
    }

    suspend fun isDailyChallengeCompletedToday(): Boolean = withContext(Dispatchers.IO) {
        val todayStr = getTodayDateString()
        val challenge = challengeHistoryDao.getChallengeForDate(todayStr)
        if (challenge != null) return@withContext true
        val profile = userProfileDao.getUserProfileDirect()
        profile?.lastDailyChallengeDate == todayStr
    }

    suspend fun recordQuizCompletion(
        categoryName: String,
        categoryIcon: String,
        earnedScore: Int,
        totalQuestions: Int,
        correctCount: Int,
        highestDifficulty: String,
        timeSpentSeconds: Int,
        speedBonusTotal: Int,
        isDailyChallenge: Boolean
    ): List<String> = recordQuizCompletionWithRewards(
        categoryName = categoryName,
        categoryIcon = categoryIcon,
        earnedScore = earnedScore,
        totalQuestions = totalQuestions,
        correctCount = correctCount,
        highestDifficulty = highestDifficulty,
        timeSpentSeconds = timeSpentSeconds,
        speedBonusTotal = speedBonusTotal,
        isDailyChallenge = isDailyChallenge
    ).unlockedBadges

    suspend fun recordQuizCompletionWithRewards(
        categoryName: String,
        categoryIcon: String,
        earnedScore: Int,
        totalQuestions: Int,
        correctCount: Int,
        highestDifficulty: String,
        timeSpentSeconds: Int,
        speedBonusTotal: Int,
        isDailyChallenge: Boolean
    ): QuizCompletionReward = withContext(Dispatchers.IO) {
        val currentProfile = userProfileDao.getUserProfileDirect()
            ?: return@withContext QuizCompletionReward(emptyList(), 0, 0)
        val todayStr = getTodayDateString()

        // 1. Calculate streak
        var currentStreak = currentProfile.currentStreakDays
        var bestStreak = currentProfile.bestStreakDays
        val lastActive = currentProfile.lastActiveDate

        if (lastActive.isNotEmpty() && lastActive != todayStr) {
            if (isYesterdayDate(lastActive)) {
                currentStreak += 1
            } else {
                currentStreak = 1
            }
        }
        if (currentStreak > bestStreak) {
            bestStreak = currentStreak
        }

        // Award the advertised +100 bonus once per daily challenge completion
        val dailyBonus = if (isDailyChallenge) DAILY_CHALLENGE_BONUS_POINTS else 0
        val sessionTotalScore = earnedScore + dailyBonus

        val basePointsAfterQuiz = currentProfile.totalPoints + sessionTotalScore
        val newQuizzesCount = currentProfile.quizzesCompleted + 1
        val newCorrectCount = currentProfile.correctAnswersCount + correctCount
        val newTotalQuestions = currentProfile.totalQuestionsAnswered + totalQuestions
        val newBestScore = maxOf(currentProfile.bestScore, sessionTotalScore)

        // 2. Evaluate and unlock achievements ONLY if not previously unlocked (updatedRows > 0)
        val newlyUnlockedBadges = mutableListOf<String>()
        var achievementBonusPoints = 0

        suspend fun tryUnlock(id: String, displayName: String) {
            val updatedRows = achievementDao.unlockAchievement(id)
            if (updatedRows > 0) {
                newlyUnlockedBadges.add(displayName)
                val entity = achievementDao.getAchievementById(id)
                achievementBonusPoints += entity?.pointsReward ?: 0
            }
        }

        tryUnlock("first_quiz", "الخطوة الأولى 🐣")

        if (correctCount == totalQuestions && totalQuestions > 0) {
            tryUnlock("perfect_score", "العلامة الكاملة 💯")
        }
        if (speedBonusTotal >= 50) {
            tryUnlock("speed_demon", "سرعة البرق ⚡")
        }
        if (currentStreak >= 3) {
            tryUnlock("streak_3", "شعلة الحماس 🔥")
        }
        if (isDailyChallenge) {
            tryUnlock("daily_master", "بطل التحدي اليومي 🏆")
        }
        if (highestDifficulty == "للعباقرة") {
            tryUnlock("genius_level", "العقل المفكر 🧠")
        }
        if (basePointsAfterQuiz + achievementBonusPoints >= 1000) {
            tryUnlock("scholar_1000", "خزانة المعرفة ⭐")
        }

        val finalTotalPoints = basePointsAfterQuiz + achievementBonusPoints
        val newUserLevel = calculateUserLevel(finalTotalPoints)

        val updatedProfile = currentProfile.copy(
            totalPoints = finalTotalPoints,
            userLevel = newUserLevel,
            quizzesCompleted = newQuizzesCount,
            correctAnswersCount = newCorrectCount,
            totalQuestionsAnswered = newTotalQuestions,
            bestScore = newBestScore,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            lastActiveDate = todayStr,
            lastDailyChallengeDate = if (isDailyChallenge) todayStr else currentProfile.lastDailyChallengeDate
        )

        userProfileDao.insertOrUpdateProfile(updatedProfile)

        // 3. Insert into History
        quizHistoryDao.insertHistory(
            QuizHistoryEntity(
                categoryName = categoryName,
                categoryIcon = categoryIcon,
                score = sessionTotalScore,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                highestDifficulty = highestDifficulty,
                timeSpentSeconds = timeSpentSeconds,
                speedBonusTotal = speedBonusTotal,
                isDailyChallenge = isDailyChallenge
            )
        )

        if (isDailyChallenge) {
            challengeHistoryDao.insertChallenge(
                ChallengeHistoryEntity(
                    challengeDate = todayStr,
                    challengeTitle = "تحدي اليوم الذكي ($categoryName)",
                    scoreEarned = sessionTotalScore,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    timeSpentSeconds = timeSpentSeconds,
                    isCompleted = true
                )
            )
        }

        QuizCompletionReward(
            unlockedBadges = newlyUnlockedBadges,
            dailyBonusPoints = dailyBonus,
            achievementBonusPoints = achievementBonusPoints
        )
    }

    suspend fun recordMistake(question: Question) = withContext(Dispatchers.IO) {
        val existing = mistakeDao.getMistakeById(question.id)
        val count = (existing?.mistakeCount ?: 0) + 1
        val optionsSerialized = encodeOptions(question.options)
        val entity = MistakeEntity(
            questionId = question.id,
            questionText = question.questionText,
            optionsJoined = optionsSerialized,
            correctIndex = question.correctIndex,
            explanation = question.explanation,
            categoryId = question.category.name,
            difficultyStr = question.difficulty.name,
            subCategory = question.subCategory,
            mistakeCount = count,
            lastMistakeTimestamp = System.currentTimeMillis()
        )
        mistakeDao.insertOrUpdateMistake(entity)
    }

    suspend fun resolveMistake(questionId: String) = withContext(Dispatchers.IO) {
        mistakeDao.deleteMistake(questionId)
    }

    suspend fun getMistakesList(): List<MistakeEntity> = withContext(Dispatchers.IO) {
        mistakeDao.getAllMistakesDirect()
    }

    suspend fun toggleFavorite(question: Question): Boolean = withContext(Dispatchers.IO) {
        val currentlyFav = favoriteQuestionDao.isFavorite(question.id)
        if (currentlyFav) {
            favoriteQuestionDao.deleteFavorite(question.id)
            false
        } else {
            favoriteQuestionDao.insertFavorite(
                FavoriteQuestionEntity(
                    questionId = question.id,
                    questionText = question.questionText,
                    optionsJson = encodeOptions(question.options),
                    correctIndex = question.correctIndex,
                    explanation = question.explanation,
                    categoryId = question.category.name,
                    difficultyStr = question.difficulty.name,
                    subCategory = question.subCategory,
                    savedAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun getFavoritesList(): List<FavoriteQuestionEntity> = withContext(Dispatchers.IO) {
        favoriteQuestionDao.getAllFavoritesDirect()
    }

    suspend fun saveActiveSessionJson(sessionJson: String) = withContext(Dispatchers.IO) {
        savedSessionDao.saveSession(
            SavedQuizSessionEntity(id = 1, sessionJson = sessionJson, savedAt = System.currentTimeMillis())
        )
    }

    suspend fun getSavedSessionJson(): String? = withContext(Dispatchers.IO) {
        savedSessionDao.getSavedSessionDirect()?.sessionJson
    }

    suspend fun clearSavedSession() = withContext(Dispatchers.IO) {
        savedSessionDao.clearSession()
    }

    suspend fun getAnsweredSignatures(): Set<String> = withContext(Dispatchers.IO) {
        answeredQuestionDao.getAllSignatures().toSet()
    }

    suspend fun recordAnsweredSignature(signature: String, isCorrect: Boolean) = withContext(Dispatchers.IO) {
        answeredQuestionDao.insertAnswered(
            AnsweredQuestionEntity(
                questionSignature = signature,
                isCorrect = isCorrect
            )
        )
    }

    suspend fun resetProgress() = withContext(Dispatchers.IO) {
        val currentProfile = userProfileDao.getUserProfileDirect() ?: return@withContext
        val resetProfile = currentProfile.copy(
            totalPoints = 0,
            userLevel = 1,
            quizzesCompleted = 0,
            correctAnswersCount = 0,
            totalQuestionsAnswered = 0,
            bestScore = 0,
            currentStreakDays = 1,
            bestStreakDays = 1,
            lastDailyChallengeDate = ""
        )
        userProfileDao.insertOrUpdateProfile(resetProfile)
        quizHistoryDao.clearHistory()
        challengeHistoryDao.clearChallenges()
        achievementDao.clearAchievements()
        achievementDao.insertDefaultAchievements(QuestionBank.defaultAchievements)
        mistakeDao.clearMistakes()
        answeredQuestionDao.clearAnswered()
        favoriteQuestionDao.clearFavorites()
        savedSessionDao.clearSession()
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        userProfileDao.clearProfile()
        quizHistoryDao.clearHistory()
        challengeHistoryDao.clearChallenges()
        achievementDao.clearAchievements()
        mistakeDao.clearMistakes()
        answeredQuestionDao.clearAnswered()
        favoriteQuestionDao.clearFavorites()
        savedSessionDao.clearSession()
    }

    /**
     * Local offline JSON backup export (no cloud, user-controlled via SAF).
     */
    suspend fun exportUserDataJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("backupSchemaVersion", 1)
        root.put("exportedAt", System.currentTimeMillis())

        userProfileDao.getUserProfileDirect()?.let { p ->
            root.put(
                "profile",
                JSONObject().apply {
                    put("name", p.name)
                    put("birthYear", p.birthYear)
                    put("birthMonth", p.birthMonth)
                    put("birthDay", p.birthDay)
                    put("calculatedAge", p.calculatedAge)
                    put("ageGroup", p.ageGroup)
                    put("totalPoints", p.totalPoints)
                    put("userLevel", p.userLevel)
                    put("quizzesCompleted", p.quizzesCompleted)
                    put("correctAnswersCount", p.correctAnswersCount)
                    put("totalQuestionsAnswered", p.totalQuestionsAnswered)
                    put("bestScore", p.bestScore)
                    put("currentStreakDays", p.currentStreakDays)
                    put("bestStreakDays", p.bestStreakDays)
                    put("lastActiveDate", p.lastActiveDate)
                    put("lastDailyChallengeDate", p.lastDailyChallengeDate)
                    put("isSoundEnabled", p.isSoundEnabled)
                    put("isVibrationEnabled", p.isVibrationEnabled)
                    put("isDarkMode", p.isDarkMode)
                    put("isDailyReminderEnabled", p.isDailyReminderEnabled)
                    put("themePaletteId", p.themePaletteId)
                    put("themeMode", p.themeMode)
                }
            )
        }

        val histArr = JSONArray()
        quizHistoryDao.getAllHistoryDirect().forEach { h ->
            histArr.put(
                JSONObject().apply {
                    put("categoryName", h.categoryName)
                    put("categoryIcon", h.categoryIcon)
                    put("score", h.score)
                    put("totalQuestions", h.totalQuestions)
                    put("correctCount", h.correctCount)
                    put("highestDifficulty", h.highestDifficulty)
                    put("timeSpentSeconds", h.timeSpentSeconds)
                    put("speedBonusTotal", h.speedBonusTotal)
                    put("isDailyChallenge", h.isDailyChallenge)
                    put("timestamp", h.timestamp)
                }
            )
        }
        root.put("quizHistory", histArr)

        val favArr = JSONArray()
        favoriteQuestionDao.getAllFavoritesDirect().forEach { f ->
            favArr.put(
                JSONObject().apply {
                    put("questionId", f.questionId)
                    put("questionText", f.questionText)
                    put("optionsJson", f.optionsJson)
                    put("correctIndex", f.correctIndex)
                    put("explanation", f.explanation)
                    put("categoryId", f.categoryId)
                    put("difficultyStr", f.difficultyStr)
                    put("subCategory", f.subCategory)
                    put("savedAt", f.savedAt)
                }
            )
        }
        root.put("favorites", favArr)

        root.toString(2)
    }

    /**
     * Restores local user backup JSON safely after structural validation.
     */
    suspend fun importUserDataJson(json: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val root = JSONObject(json)
            if (!root.has("profile")) return@withContext false
            val pObj = root.getJSONObject("profile")
            val name = pObj.optString("name", "").trim()
            if (name.isEmpty()) return@withContext false

            val birthYear = pObj.optInt("birthYear", 2010)
            val birthMonth = pObj.optInt("birthMonth", 1).coerceIn(1, 12)
            val birthDay = clampDayOfMonth(birthYear, birthMonth, pObj.optInt("birthDay", 1))
            val age = calculateAge(birthYear, birthMonth, birthDay)

            val restoredProfile = UserProfileEntity(
                id = 1,
                name = name,
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay,
                calculatedAge = age,
                ageGroup = AgeGroupTier.fromAge(age).levelNumber,
                totalPoints = pObj.optInt("totalPoints", 0).coerceAtLeast(0),
                userLevel = pObj.optInt("userLevel", 1).coerceIn(1, 5),
                quizzesCompleted = pObj.optInt("quizzesCompleted", 0).coerceAtLeast(0),
                correctAnswersCount = pObj.optInt("correctAnswersCount", 0).coerceAtLeast(0),
                totalQuestionsAnswered = pObj.optInt("totalQuestionsAnswered", 0).coerceAtLeast(0),
                bestScore = pObj.optInt("bestScore", 0).coerceAtLeast(0),
                currentStreakDays = pObj.optInt("currentStreakDays", 1).coerceAtLeast(1),
                bestStreakDays = pObj.optInt("bestStreakDays", 1).coerceAtLeast(1),
                lastActiveDate = pObj.optString("lastActiveDate", ""),
                lastDailyChallengeDate = pObj.optString("lastDailyChallengeDate", ""),
                isSoundEnabled = pObj.optBoolean("isSoundEnabled", true),
                isVibrationEnabled = pObj.optBoolean("isVibrationEnabled", true),
                isDarkMode = pObj.optBoolean("isDarkMode", false),
                isDailyReminderEnabled = pObj.optBoolean("isDailyReminderEnabled", true),
                themePaletteId = pObj.optString("themePaletteId", "cognitive_navy"),
                themeMode = pObj.optString("themeMode", "SYSTEM")
            )
            userProfileDao.insertOrUpdateProfile(restoredProfile)
            initDefaultDataIfNeeded()

            if (root.has("quizHistory")) {
                val arr = root.getJSONArray("quizHistory")
                quizHistoryDao.clearHistory()
                for (i in 0 until arr.length()) {
                    val h = arr.getJSONObject(i)
                    quizHistoryDao.insertHistory(
                        QuizHistoryEntity(
                            categoryName = h.optString("categoryName", "اختبار شامل"),
                            categoryIcon = h.optString("categoryIcon", "✨"),
                            score = h.optInt("score", 0),
                            totalQuestions = h.optInt("totalQuestions", 0),
                            correctCount = h.optInt("correctCount", 0),
                            highestDifficulty = h.optString("highestDifficulty", "سهل"),
                            timeSpentSeconds = h.optInt("timeSpentSeconds", 0),
                            speedBonusTotal = h.optInt("speedBonusTotal", 0),
                            isDailyChallenge = h.optBoolean("isDailyChallenge", false),
                            timestamp = h.optLong("timestamp", System.currentTimeMillis())
                        )
                    )
                }
            }

            if (root.has("favorites")) {
                val arr = root.getJSONArray("favorites")
                favoriteQuestionDao.clearFavorites()
                for (i in 0 until arr.length()) {
                    val f = arr.getJSONObject(i)
                    val qId = f.optString("questionId", "")
                    if (qId.isNotBlank()) {
                        favoriteQuestionDao.insertFavorite(
                            FavoriteQuestionEntity(
                                questionId = qId,
                                questionText = f.optString("questionText", ""),
                                optionsJson = f.optString("optionsJson", "[]"),
                                correctIndex = f.optInt("correctIndex", 0),
                                explanation = f.optString("explanation", ""),
                                categoryId = f.optString("categoryId", "COMPREHENSIVE"),
                                difficultyStr = f.optString("difficultyStr", "MEDIUM"),
                                subCategory = f.optString("subCategory", ""),
                                savedAt = f.optLong("savedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val DAILY_CHALLENGE_BONUS_POINTS = 100

        @Volatile
        private var INSTANCE: AppRepository? = null

        fun getInstance(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = AppRepository(context)
                INSTANCE = instance
                instance
            }
        }

        fun encodeOptions(options: List<String>): String {
            return JSONArray(options).toString()
        }

        fun decodeOptions(serialized: String): List<String> {
            val trimmed = serialized.trim()
            if (trimmed.startsWith("[")) {
                try {
                    val arr = JSONArray(trimmed)
                    return List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotBlank() }
                } catch (_: Exception) {
                    // Fallback to legacy delimiter below
                }
            }
            return serialized.split("||").filter { it.isNotBlank() }
        }

        fun daysInMonth(year: Int, month: Int): Int {
            val safeMonth = month.coerceIn(1, 12)
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, safeMonth - 1)
                set(Calendar.DAY_OF_MONTH, 1)
            }
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun clampDayOfMonth(year: Int, month: Int, day: Int): Int {
            return day.coerceIn(1, daysInMonth(year, month))
        }

        fun calculateAge(year: Int, month: Int, day: Int): Int {
            val today = Calendar.getInstance()
            val safeMonth = month.coerceIn(1, 12)
            val safeDay = clampDayOfMonth(year, safeMonth, day)

            var age = today.get(Calendar.YEAR) - year
            val currentMonth = today.get(Calendar.MONTH) + 1
            val currentDay = today.get(Calendar.DAY_OF_MONTH)
            if (currentMonth < safeMonth || (currentMonth == safeMonth && currentDay < safeDay)) {
                age--
            }
            return maxOf(5, age)
        }

        fun calculateUserLevel(totalPoints: Int): Int {
            return when {
                totalPoints >= 7000 -> 5
                totalPoints >= 3500 -> 4
                totalPoints >= 1500 -> 3
                totalPoints >= 500 -> 2
                else -> 1
            }
        }

        fun getUserLevelTitle(level: Int): Pair<String, String> {
            return when (level) {
                5 -> "مستوى ٥: عبقري أسطوري" to "🏆 أعلى درجات المعرفة والحكمة"
                4 -> "مستوى ٤: عالم بارع" to "🔥 قدرات فكرية متقدمة"
                3 -> "مستوى ٣: مفكر ذكي" to "🧠 سرعة بديهة واستنتاج رائع"
                2 -> "مستوى ٢: باحث نشيط" to "⭐ شغف بالتعلم وتطور مستمر"
                else -> "مستوى ١: مبتدئ واعد" to "🐣 بداية رحلة الذكاء والمعرفة"
            }
        }

        fun getLevelProgress(totalPoints: Int): Triple<Int, Int, Float> {
            val (minPts, maxPts) = when {
                totalPoints >= 7000 -> 7000 to 10000
                totalPoints >= 3500 -> 3500 to 7000
                totalPoints >= 1500 -> 1500 to 3500
                totalPoints >= 500 -> 500 to 1500
                else -> 0 to 500
            }
            val range = (maxPts - minPts).coerceAtLeast(1)
            val currentInLevel = (totalPoints - minPts).coerceAtLeast(0)
            val fraction = (currentInLevel.toFloat() / range.toFloat()).coerceIn(0f, 1f)
            return Triple(totalPoints, maxPts, fraction)
        }

        fun getTodayDateString(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date())
        }

        private fun isYesterdayDate(dateStr: String): Boolean {
            return try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val parsedDate = sdf.parse(dateStr) ?: return false
                val cal1 = Calendar.getInstance()
                cal1.add(Calendar.DAY_OF_YEAR, -1)
                val cal2 = Calendar.getInstance()
                cal2.time = parsedDate
                cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                    cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
            } catch (_: Exception) {
                false
            }
        }
    }
}
