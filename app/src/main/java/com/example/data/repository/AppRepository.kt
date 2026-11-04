package com.example.data.repository

import android.content.Context
import androidx.room.Room
import com.example.data.local.AnsweredQuestionEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.MistakeEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.Question
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AppRepository private constructor(context: Context) {

    private val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "ekhtabir_zakaak_db"
    ).fallbackToDestructiveMigration().build()

    private val userProfileDao = db.userProfileDao()
    private val quizHistoryDao = db.quizHistoryDao()
    private val challengeHistoryDao = db.challengeHistoryDao()
    private val achievementDao = db.achievementDao()
    private val mistakeDao = db.mistakeDao()
    private val answeredQuestionDao = db.answeredQuestionDao()

    val userProfileFlow: Flow<UserProfileEntity?> = userProfileDao.getUserProfile()
    val quizHistoryFlow: Flow<List<QuizHistoryEntity>> = quizHistoryDao.getAllHistory()
    val challengeHistoryFlow: Flow<List<ChallengeHistoryEntity>> = challengeHistoryDao.getAllChallenges()
    val achievementsFlow = achievementDao.getAllAchievements()
    val mistakesFlow: Flow<List<MistakeEntity>> = mistakeDao.getAllMistakes()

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
        val age = calculateAge(birthYear, birthMonth, birthDay)
        val ageGroup = AgeGroupTier.fromAge(age).levelNumber
        val todayStr = getTodayDateString()

        val existing = userProfileDao.getUserProfileDirect()
        val profile = existing?.copy(
            name = name,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            calculatedAge = age,
            ageGroup = ageGroup
        ) ?: UserProfileEntity(
            id = 1,
            name = name,
            birthYear = birthYear,
            birthMonth = birthMonth,
            birthDay = birthDay,
            calculatedAge = age,
            ageGroup = ageGroup,
            lastActiveDate = todayStr
        )

        userProfileDao.insertOrUpdateProfile(profile)
        initDefaultDataIfNeeded()
        profile
    }

    suspend fun updateSettings(
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
        darkMode: Boolean,
        dailyReminderEnabled: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val profile = userProfileDao.getUserProfileDirect() ?: return@withContext
        userProfileDao.insertOrUpdateProfile(
            profile.copy(
                isSoundEnabled = soundEnabled,
                isVibrationEnabled = vibrationEnabled,
                isDarkMode = darkMode,
                isDailyReminderEnabled = dailyReminderEnabled
            )
        )
    }

    suspend fun updateThemePalette(paletteId: String) = withContext(Dispatchers.IO) {
        val profile = userProfileDao.getUserProfileDirect() ?: return@withContext
        userProfileDao.insertOrUpdateProfile(
            profile.copy(themePaletteId = paletteId)
        )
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
    ): List<String> = withContext(Dispatchers.IO) {
        val unlockedAchievements = mutableListOf<String>()
        val currentProfile = userProfileDao.getUserProfileDirect() ?: return@withContext emptyList()
        val todayStr = getTodayDateString()

        // 1. Calculate streak
        var currentStreak = currentProfile.currentStreakDays
        var bestStreak = currentProfile.bestStreakDays
        val lastActive = currentProfile.lastActiveDate

        if (lastActive.isNotEmpty() && lastActive != todayStr) {
            val isYesterday = isYesterdayDate(lastActive)
            if (isYesterday) {
                currentStreak += 1
            } else {
                currentStreak = 1
            }
        }
        if (currentStreak > bestStreak) {
            bestStreak = currentStreak
        }

        val newTotalPoints = currentProfile.totalPoints + earnedScore
        val newQuizzesCount = currentProfile.quizzesCompleted + 1
        val newCorrectCount = currentProfile.correctAnswersCount + correctCount
        val newTotalQuestions = currentProfile.totalQuestionsAnswered + totalQuestions
        val newBestScore = maxOf(currentProfile.bestScore, earnedScore)
        val newUserLevel = calculateUserLevel(newTotalPoints)

        val updatedProfile = currentProfile.copy(
            totalPoints = newTotalPoints,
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

        // 2. Insert into History
        quizHistoryDao.insertHistory(
            QuizHistoryEntity(
                categoryName = categoryName,
                categoryIcon = categoryIcon,
                score = earnedScore,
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
                    scoreEarned = earnedScore,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    timeSpentSeconds = timeSpentSeconds,
                    isCompleted = true
                )
            )
        }

        // 3. Evaluate and unlock achievements
        // "first_quiz"
        achievementDao.unlockAchievement("first_quiz")
        unlockedAchievements.add("الخطوة الأولى 🐣")

        // "perfect_score"
        if (correctCount == totalQuestions && totalQuestions > 0) {
            achievementDao.unlockAchievement("perfect_score")
            unlockedAchievements.add("العلامة الكاملة 💯")
        }

        // "speed_demon"
        if (speedBonusTotal >= 50) {
            achievementDao.unlockAchievement("speed_demon")
            unlockedAchievements.add("سرعة البرق ⚡")
        }

        // "streak_3"
        if (currentStreak >= 3) {
            achievementDao.unlockAchievement("streak_3")
            unlockedAchievements.add("شعلة الحماس 🔥")
        }

        // "daily_master"
        if (isDailyChallenge) {
            achievementDao.unlockAchievement("daily_master")
            unlockedAchievements.add("بطل التحدي اليومي 🏆")
        }

        // "genius_level"
        if (highestDifficulty == "للعباقرة") {
            achievementDao.unlockAchievement("genius_level")
            unlockedAchievements.add("العقل المفكر 🧠")
        }

        // "scholar_1000"
        if (newTotalPoints >= 1000) {
            achievementDao.unlockAchievement("scholar_1000")
            unlockedAchievements.add("خزانة المعرفة ⭐")
        }

        unlockedAchievements
    }

    suspend fun recordMistake(question: Question) = withContext(Dispatchers.IO) {
        val existingList = mistakeDao.getAllMistakesDirect()
        val existing = existingList.find { it.questionId == question.id }
        val count = (existing?.mistakeCount ?: 0) + 1
        val entity = MistakeEntity(
            questionId = question.id,
            questionText = question.questionText,
            optionsJoined = question.options.joinToString("||"),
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
            lastDailyChallengeDate = ""
        )
        userProfileDao.insertOrUpdateProfile(resetProfile)
        quizHistoryDao.clearHistory()
        challengeHistoryDao.clearChallenges()
        achievementDao.clearAchievements()
        achievementDao.insertDefaultAchievements(QuestionBank.defaultAchievements)
        mistakeDao.clearMistakes()
        answeredQuestionDao.clearAnswered()
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        userProfileDao.clearProfile()
        quizHistoryDao.clearHistory()
        challengeHistoryDao.clearChallenges()
        achievementDao.clearAchievements()
        mistakeDao.clearMistakes()
        answeredQuestionDao.clearAnswered()
    }

    companion object {
        @Volatile
        private var INSTANCE: AppRepository? = null

        fun getInstance(context: Context): AppRepository {
            return INSTANCE ?: synchronized(this) {
                val instance = AppRepository(context)
                INSTANCE = instance
                instance
            }
        }

        fun calculateAge(year: Int, month: Int, day: Int): Int {
            val today = Calendar.getInstance()
            val dob = Calendar.getInstance().apply {
                set(year, month - 1, day)
            }
            var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
            if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
                age--
            }
            return maxOf(5, age) // Minimum 5 years old supported
        }

        fun calculateUserLevel(totalPoints: Int): Int {
            return when {
                totalPoints >= 7000 -> 5 // عبقري أسطوري
                totalPoints >= 3500 -> 4 // عالم بارع
                totalPoints >= 1500 -> 3 // مفكر ذكي
                totalPoints >= 500 -> 2  // باحث نشيط
                else -> 1                // مبتدئ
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
            try {
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val parsedDate = sdf.parse(dateStr) ?: return false
                val cal1 = Calendar.getInstance()
                cal1.add(Calendar.DAY_OF_YEAR, -1)
                val cal2 = Calendar.getInstance()
                cal2.time = parsedDate
                return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
                        cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
            } catch (_: Exception) {
                return false
            }
        }
    }
}
