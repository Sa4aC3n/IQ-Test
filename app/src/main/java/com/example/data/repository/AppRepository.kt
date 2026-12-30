package com.example.data.repository

import android.content.Context
import androidx.room.Room
import com.example.data.local.AnsweredQuestionEntity
import com.example.data.local.AppDatabase
import com.example.data.local.ChallengeHistoryEntity
import com.example.data.local.DailyMissionEntity
import com.example.data.local.FavoriteQuestionEntity
import com.example.data.local.HallOfFameEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.MistakeEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.SavedQuizSessionEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.LeagueTier
import com.example.domain.model.LevelCompletionOutcome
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
    val achievementBonusPoints: Int,
    val xpEarnedTotal: Int = 0,
    val previousBestScore: Int = 0,
    val isNewRecord: Boolean = false,
    val leveledUpTo: Int? = null,
    val promotedToLeague: LeagueTier? = null,
    val bossVictoryBonusXp: Int = 0
)

class AppRepository private constructor(context: Context) {

    private val db = Room.databaseBuilder(
        context.applicationContext,
        AppDatabase::class.java,
        "ekhtabir_zakaak_db"
    )
        .addMigrations(AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
        .build()

    private val userProfileDao = db.userProfileDao()
    private val quizHistoryDao = db.quizHistoryDao()
    private val challengeHistoryDao = db.challengeHistoryDao()
    private val achievementDao = db.achievementDao()
    private val mistakeDao = db.mistakeDao()
    private val answeredQuestionDao = db.answeredQuestionDao()
    private val favoriteQuestionDao = db.favoriteQuestionDao()
    private val savedSessionDao = db.savedSessionDao()
    private val dailyMissionDao = db.dailyMissionDao()
    private val hallOfFameDao = db.hallOfFameDao()
    private val levelProgressDao = db.levelProgressDao()

    val userProfileFlow: Flow<UserProfileEntity?> = userProfileDao.getUserProfile()
    val quizHistoryFlow: Flow<List<QuizHistoryEntity>> = quizHistoryDao.getAllHistory()
    val challengeHistoryFlow: Flow<List<ChallengeHistoryEntity>> = challengeHistoryDao.getAllChallenges()
    val achievementsFlow = achievementDao.getAllAchievements()
    val mistakesFlow: Flow<List<MistakeEntity>> = mistakeDao.getAllMistakes()
    val favoritesFlow: Flow<List<FavoriteQuestionEntity>> = favoriteQuestionDao.getAllFavorites()
    val savedSessionFlow: Flow<SavedQuizSessionEntity?> = savedSessionDao.observeSavedSession()
    val hallOfFameFlow: Flow<List<HallOfFameEntity>> = hallOfFameDao.observeEntries()
    val levelProgressFlow: Flow<List<LevelProgressEntity>> = levelProgressDao.observeAllLevels()

    fun todayMissionsFlow(dateKey: String = getTodayDateString()): Flow<List<DailyMissionEntity>> =
        dailyMissionDao.observeMissionsForDate(dateKey)

    suspend fun initDefaultDataIfNeeded() = withContext(Dispatchers.IO) {
        achievementDao.insertDefaultAchievements(QuestionBank.defaultAchievements)
        ensureTodayMissionsSeeded()
        ensureLevelsSeeded()
    }

    suspend fun ensureLevelsSeeded() = withContext(Dispatchers.IO) {
        val defaults = ProgressionEngine.campaignLevels.map { spec ->
            LevelProgressEntity(
                levelNumber = spec.levelNumber,
                isUnlocked = (spec.levelNumber == 1)
            )
        }
        levelProgressDao.insertIgnoreLevels(defaults)
        // Guarantee Level 1 is always unlocked even if corrupted
        val lvl1 = levelProgressDao.getLevelDirect(1)
        if (lvl1 != null && !lvl1.isUnlocked) {
            levelProgressDao.upsertLevel(lvl1.copy(isUnlocked = true))
        }
    }

    suspend fun getAllLevelProgress(): List<LevelProgressEntity> = withContext(Dispatchers.IO) {
        ensureLevelsSeeded()
        levelProgressDao.getAllLevelsDirect()
    }

    suspend fun getLevelProgress(levelNumber: Int): LevelProgressEntity? = withContext(Dispatchers.IO) {
        ensureLevelsSeeded()
        levelProgressDao.getLevelDirect(levelNumber)
    }

    suspend fun isLevelUnlocked(levelNumber: Int): Boolean = withContext(Dispatchers.IO) {
        if (levelNumber == 1) return@withContext true
        ensureLevelsSeeded()
        levelProgressDao.getLevelDirect(levelNumber)?.isUnlocked == true
    }

    suspend fun getNextPlayableLevelNumber(): Int = withContext(Dispatchers.IO) {
        ensureLevelsSeeded()
        val all = levelProgressDao.getAllLevelsDirect()
        val firstIncompleteUnlocked = all.firstOrNull { it.isUnlocked && !it.isCompleted }
        firstIncompleteUnlocked?.levelNumber
            ?: all.lastOrNull { it.isUnlocked }?.levelNumber
            ?: 1
    }

    /**
     * Atomically records a campaign level attempt, updates stars/best accuracy/best score,
     * awards first-clear XP bonus strictly once, and unlocks levelNumber + 1 upon passing.
     */
    suspend fun recordLevelCompletion(
        levelNumber: Int,
        correctCount: Int,
        totalQuestions: Int,
        scoreEarned: Int
    ): LevelCompletionOutcome? = withContext(Dispatchers.IO) {
        val spec = ProgressionEngine.getCampaignLevel(levelNumber) ?: return@withContext null
        ensureLevelsSeeded()

        val percentage = if (totalQuestions > 0) {
            ((correctCount.toDouble() / totalQuestions.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        } else 0
        val passed = ProgressionEngine.isLevelPassed(percentage, spec.passThresholdPct)
        val starsEarned = ProgressionEngine.calculateLevelStars(percentage, spec.passThresholdPct)

        val existing = levelProgressDao.getLevelDirect(levelNumber)
            ?: LevelProgressEntity(levelNumber = levelNumber, isUnlocked = (levelNumber == 1))

        val shouldGrantFirstClearBonus = passed && !existing.completionRewardClaimed
        val grantedBonusXp = if (shouldGrantFirstClearBonus) spec.firstClearXpBonus else 0

        val updatedCurrent = existing.copy(
            isUnlocked = true,
            isCompleted = existing.isCompleted || passed,
            starsEarned = maxOf(existing.starsEarned, starsEarned),
            bestPercentage = maxOf(existing.bestPercentage, percentage),
            bestScore = maxOf(existing.bestScore, scoreEarned),
            attemptsCount = existing.attemptsCount + 1,
            completionRewardClaimed = existing.completionRewardClaimed || shouldGrantFirstClearBonus,
            completedAt = if (passed && existing.completedAt == 0L) System.currentTimeMillis() else existing.completedAt
        )
        levelProgressDao.upsertLevel(updatedCurrent)

        if (grantedBonusXp > 0) {
            val profile = userProfileDao.getUserProfileDirect()
            if (profile != null) {
                val newXp = profile.xp + grantedBonusXp
                val newPts = profile.totalPoints + grantedBonusXp
                val newLvl = ProgressionEngine.computeLevelStatus(
                    xp = newXp,
                    totalCorrect = profile.correctAnswersCount,
                    totalAnswered = profile.totalQuestionsAnswered,
                    quizzesCompleted = profile.quizzesCompleted
                ).current.level
                userProfileDao.insertOrUpdateProfile(
                    profile.copy(xp = newXp, totalPoints = newPts, userLevel = newLvl)
                )
            }
        }

        val nextSpec = ProgressionEngine.getNextCampaignLevel(levelNumber)
        var newlyUnlockedNext = false
        var nextIsUnlocked = false

        if (nextSpec != null) {
            val nextExisting = levelProgressDao.getLevelDirect(nextSpec.levelNumber)
                ?: LevelProgressEntity(levelNumber = nextSpec.levelNumber, isUnlocked = false)
            if (passed && !nextExisting.isUnlocked) {
                levelProgressDao.upsertLevel(nextExisting.copy(isUnlocked = true))
                newlyUnlockedNext = true
                nextIsUnlocked = true
            } else {
                nextIsUnlocked = nextExisting.isUnlocked
            }
        }

        LevelCompletionOutcome(
            levelNumber = spec.levelNumber,
            levelTitleAr = spec.titleAr,
            passed = passed,
            starsEarned = starsEarned,
            percentage = percentage,
            passThresholdPct = spec.passThresholdPct,
            nextLevelNumber = nextSpec?.levelNumber,
            nextLevelTitleAr = nextSpec?.titleAr,
            newlyUnlockedNextLevel = newlyUnlockedNext,
            nextLevelIsUnlocked = nextIsUnlocked,
            firstClearBonusXp = grantedBonusXp,
            isFinalLevel = nextSpec == null
        )
    }

    suspend fun ensureTodayMissionsSeeded(dateKey: String = getTodayDateString()) = withContext(Dispatchers.IO) {
        val defaults = listOf(
            DailyMissionEntity(
                missionKey = "${dateKey}_answer_20",
                dateKey = dateKey,
                missionType = "ANSWER_20",
                title = "تحدي المعرفة السريع",
                description = "أجب عن ٢٠ سؤالاً اليوم",
                iconEmoji = "📝",
                targetCount = 20,
                xpReward = 80
            ),
            DailyMissionEntity(
                missionKey = "${dateKey}_complete_3",
                dateKey = dateKey,
                missionType = "COMPLETE_3",
                title = "المثابرة الذهنية",
                description = "أكمل ٣ اختبارات اليوم",
                iconEmoji = "🎮",
                targetCount = 3,
                xpReward = 100
            ),
            DailyMissionEntity(
                missionKey = "${dateKey}_accuracy_90",
                dateKey = dateKey,
                missionType = "ACCURACY_90",
                title = "قناص الدقة اليومي",
                description = "حقق دقة ٩٠٪ أو أعلى في اختبار واحد",
                iconEmoji = "🎯",
                targetCount = 1,
                xpReward = 120
            ),
            DailyMissionEntity(
                missionKey = "${dateKey}_hard_or_boss",
                dateKey = dateKey,
                missionType = "HARD_OR_BOSS",
                title = "شجاعة التحدي",
                description = "أكمل اختباراً صعباً أو معركة الزعيم",
                iconEmoji = "🐉",
                targetCount = 1,
                xpReward = 140
            )
        )
        dailyMissionDao.insertMissions(defaults)
    }

    suspend fun getTodayMissions(dateKey: String = getTodayDateString()): List<DailyMissionEntity> =
        withContext(Dispatchers.IO) {
            ensureTodayMissionsSeeded(dateKey)
            dailyMissionDao.getMissionsForDateDirect(dateKey)
        }

    suspend fun claimMissionReward(missionKey: String): Int = withContext(Dispatchers.IO) {
        val updated = dailyMissionDao.claimMission(missionKey)
        if (updated <= 0) return@withContext 0
        val mission = dailyMissionDao.getMissionsForDateDirect(getTodayDateString())
            .firstOrNull { it.missionKey == missionKey } ?: return@withContext 0
        val profile = userProfileDao.getUserProfileDirect() ?: return@withContext 0
        val newXp = profile.xp + mission.xpReward
        val newPoints = profile.totalPoints + mission.xpReward
        val newLevel = ProgressionEngine.computeLevelStatus(
            xp = newXp,
            totalCorrect = profile.correctAnswersCount,
            totalAnswered = profile.totalQuestionsAnswered,
            quizzesCompleted = profile.quizzesCompleted
        ).current.level
        userProfileDao.insertOrUpdateProfile(
            profile.copy(xp = newXp, totalPoints = newPoints, userLevel = newLevel)
        )
        mission.xpReward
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
        val safeMonth = birthMonth.coerceIn(1, 12)
        val safeDay = clampDayOfMonth(birthYear, safeMonth, birthDay)
        val age = calculateAge(birthYear, safeMonth, safeDay)
        val tier = AgeGroupTier.fromAge(age)
        val existing = userProfileDao.getUserProfileDirect()

        val profile = existing?.copy(
            name = name,
            birthYear = birthYear,
            birthMonth = safeMonth,
            birthDay = safeDay,
            calculatedAge = age,
            ageGroup = tier.levelNumber
        ) ?: UserProfileEntity(
            id = 1,
            name = name,
            birthYear = birthYear,
            birthMonth = safeMonth,
            birthDay = safeDay,
            calculatedAge = age,
            ageGroup = tier.levelNumber,
            lastActiveDate = getTodayDateString(),
            themePaletteId = "cognitive_navy",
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

    suspend fun updateSoundVolume(volume: Float) = withContext(Dispatchers.IO) {
        userProfileDao.updateSoundVolumeColumn(volume.coerceIn(0f, 1f))
    }

    suspend fun updateAudioPreferences(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float,
        masterMuted: Boolean
    ) = withContext(Dispatchers.IO) {
        userProfileDao.updateAudioPreferencesColumns(
            sfxEnabled = sfxEnabled,
            sfxVolume = sfxVolume.coerceIn(0f, 1f),
            musicEnabled = musicEnabled,
            musicVolume = musicVolume.coerceIn(0f, 1f),
            masterMuted = masterMuted
        )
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
        isDailyChallenge: Boolean,
        sessionXpEarned: Int = 0,
        maxAnswerStreakInSession: Int = 0,
        endingAnswerStreak: Int = 0,
        lastSecondSavesInSession: Int = 0,
        isBossBattle: Boolean = false,
        bossDefeated: Boolean = false,
        modeLabel: String = categoryName,
        challengeCode: String = ""
    ): QuizCompletionReward = withContext(Dispatchers.IO) {
        val currentProfile = userProfileDao.getUserProfileDirect()
            ?: return@withContext QuizCompletionReward(emptyList(), 0, 0)
        val todayStr = getTodayDateString()
        val oldLevel = currentProfile.userLevel
        val oldLeague = ProgressionEngine.computeLeague(
            xp = currentProfile.xp,
            totalCorrect = currentProfile.correctAnswersCount,
            totalAnswered = currentProfile.totalQuestionsAnswered
        )

        // 1. Streak days calculation
        var currentStreak = currentProfile.currentStreakDays
        var bestStreak = currentProfile.bestStreakDays
        val lastActive = currentProfile.lastActiveDate
        if (lastActive.isNotEmpty() && lastActive != todayStr) {
            currentStreak = if (isYesterdayDate(lastActive)) currentStreak + 1 else 1
        }
        if (currentStreak > bestStreak) bestStreak = currentStreak

        // 2. Score & XP bonuses
        val dailyBonus = if (isDailyChallenge) DAILY_CHALLENGE_BONUS_POINTS else 0
        val sessionTotalScore = earnedScore + dailyBonus
        val previousBestScore = currentProfile.bestScore
        val isNewRecord = sessionTotalScore > previousBestScore && sessionTotalScore > 0
        val newRecordXp = if (isNewRecord && currentProfile.quizzesCompleted > 0) ProgressionEngine.NEW_RECORD_XP_BONUS else 0
        val bossBonusXp = if (isBossBattle && bossDefeated) ProgressionEngine.BOSS_VICTORY_XP_BONUS else 0
        val completionXp = if (totalQuestions > 0) 20 else 0
        val baseSessionXp = if (sessionXpEarned > 0) sessionXpEarned else (correctCount * 15)
        val totalSessionXpBeforeBadges = baseSessionXp + completionXp + dailyBonus + newRecordXp + bossBonusXp

        val basePointsAfterQuiz = currentProfile.totalPoints + sessionTotalScore
        val newQuizzesCount = currentProfile.quizzesCompleted + 1
        val newCorrectCount = currentProfile.correctAnswersCount + correctCount
        val newTotalQuestions = currentProfile.totalQuestionsAnswered + totalQuestions
        val newBestScore = maxOf(previousBestScore, sessionTotalScore)
        val newBestAnswerStreak = maxOf(currentProfile.bestAnswerStreak, maxAnswerStreakInSession)
        val newBossesDefeated = currentProfile.bossesDefeated + if (isBossBattle && bossDefeated) 1 else 0
        val newLastSecondSaves = currentProfile.lastSecondSaves + lastSecondSavesInSession
        val newDailyCount = currentProfile.dailyChallengesCompleted + if (isDailyChallenge) 1 else 0
        val sessionAccuracyPct = if (totalQuestions > 0) ((correctCount.toDouble() / totalQuestions) * 100.0).toInt() else 0

        // 3. Evaluate & unlock achievements (strictly once via updatedRows > 0)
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
        if (newCorrectCount >= 10) tryUnlock("ten_correct", "بداية الإتقان ✅")
        if (newCorrectCount >= 100) tryUnlock("hundred_correct", "الموسوعة الحية 📚")
        if (sessionAccuracyPct >= 90 && totalQuestions >= 5) tryUnlock("accuracy_90", "قناص الدقة 🎯")
        if (correctCount == totalQuestions && totalQuestions > 0) tryUnlock("perfect_score", "العلامة الكاملة 💯")
        if (speedBonusTotal >= 50) tryUnlock("speed_demon", "سرعة البرق ⚡")
        if (currentStreak >= 3) tryUnlock("streak_3", "شعلة الحماس 🔥")
        if (isDailyChallenge) tryUnlock("daily_master", "بطل التحدي اليومي 🏆")
        if (newDailyCount >= 7) tryUnlock("daily_7", "بطل الأسبوع 🗓️")
        if (isNewRecord && currentProfile.quizzesCompleted > 0) tryUnlock("first_record", "محطم الأرقام 📈")
        if (newLastSecondSaves > 0) tryUnlock("last_second_hero", "منقذ الثانية الأخيرة ⏱️")
        if (newBossesDefeated > 0) tryUnlock("boss_slayer", "قاهر الزعماء 🐉")
        if (highestDifficulty == "للعباقرة" || highestDifficulty == "خبير") tryUnlock("genius_level", "العقل المفكر 🧠")
        if (basePointsAfterQuiz + achievementBonusPoints >= 1000) tryUnlock("scholar_1000", "خزانة المعرفة ⭐")

        val finalTotalPoints = basePointsAfterQuiz + achievementBonusPoints
        val finalXp = currentProfile.xp + totalSessionXpBeforeBadges + achievementBonusPoints

        val newLevelStatus = ProgressionEngine.computeLevelStatus(
            xp = finalXp,
            totalCorrect = newCorrectCount,
            totalAnswered = newTotalQuestions,
            quizzesCompleted = newQuizzesCount
        )
        val newUserLevel = newLevelStatus.current.level
        if (newUserLevel >= 5) tryUnlock("pro_tier", "مستوى المحترف 🏅")

        val newLeague = ProgressionEngine.computeLeague(
            xp = finalXp,
            totalCorrect = newCorrectCount,
            totalAnswered = newTotalQuestions
        )
        if (newLeague == LeagueTier.ELITE) tryUnlock("elite_league", "نخبة العقول 👑")

        val updatedProfile = currentProfile.copy(
            totalPoints = finalTotalPoints,
            xp = finalXp,
            userLevel = newUserLevel,
            quizzesCompleted = newQuizzesCount,
            correctAnswersCount = newCorrectCount,
            totalQuestionsAnswered = newTotalQuestions,
            bestScore = newBestScore,
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            lastActiveDate = todayStr,
            lastDailyChallengeDate = if (isDailyChallenge) todayStr else currentProfile.lastDailyChallengeDate,
            currentAnswerStreak = endingAnswerStreak,
            bestAnswerStreak = newBestAnswerStreak,
            bossesDefeated = newBossesDefeated,
            lastSecondSaves = newLastSecondSaves,
            dailyChallengesCompleted = newDailyCount
        )
        userProfileDao.insertOrUpdateProfile(updatedProfile)

        // 4. Insert Quiz History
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

        // 5. Record verified local Hall of Fame entry
        if (totalQuestions > 0) {
            val avgSec = if (totalQuestions > 0) timeSpentSeconds.toFloat() / totalQuestions.toFloat() else 0f
            hallOfFameDao.insertEntry(
                HallOfFameEntity(
                    playerName = updatedProfile.name,
                    modeLabel = modeLabel,
                    score = sessionTotalScore,
                    xpEarned = totalSessionXpBeforeBadges + achievementBonusPoints,
                    accuracyPercent = sessionAccuracyPct,
                    avgResponseSec = avgSec,
                    levelReached = newUserLevel,
                    leagueId = newLeague.id,
                    challengeCode = challengeCode,
                    isFriendRecord = false
                )
            )
        }

        // 6. Update today's Daily Missions progress
        updateDailyMissionsAfterQuiz(
            dateKey = todayStr,
            questionsAnswered = totalQuestions,
            accuracyPct = sessionAccuracyPct,
            isHardOrBoss = isBossBattle || highestDifficulty == "صعب" || highestDifficulty == "خبير" || highestDifficulty == "للعباقرة"
        )

        QuizCompletionReward(
            unlockedBadges = newlyUnlockedBadges,
            dailyBonusPoints = dailyBonus,
            achievementBonusPoints = achievementBonusPoints,
            xpEarnedTotal = totalSessionXpBeforeBadges + achievementBonusPoints,
            previousBestScore = previousBestScore,
            isNewRecord = isNewRecord,
            leveledUpTo = if (newUserLevel > oldLevel) newUserLevel else null,
            promotedToLeague = if (newLeague.ordinal > oldLeague.ordinal) newLeague else null,
            bossVictoryBonusXp = bossBonusXp
        )
    }

    private suspend fun updateDailyMissionsAfterQuiz(
        dateKey: String,
        questionsAnswered: Int,
        accuracyPct: Int,
        isHardOrBoss: Boolean
    ) {
        ensureTodayMissionsSeeded(dateKey)
        val missions = dailyMissionDao.getMissionsForDateDirect(dateKey)
        for (m in missions) {
            if (m.isCompleted) continue
            val delta = when (m.missionType) {
                "ANSWER_20" -> questionsAnswered
                "COMPLETE_3" -> 1
                "ACCURACY_90" -> if (accuracyPct >= 90 && questionsAnswered >= 5) 1 else 0
                "HARD_OR_BOSS" -> if (isHardOrBoss) 1 else 0
                else -> 0
            }
            if (delta > 0) {
                val nextProg = (m.currentProgress + delta).coerceAtMost(m.targetCount)
                dailyMissionDao.updateMission(
                    m.copy(
                        currentProgress = nextProg,
                        isCompleted = nextProg >= m.targetCount
                    )
                )
            }
        }
    }

    suspend fun addFriendChallengeRecord(
        friendName: String,
        challengeCode: String,
        score: Int,
        accuracyPercent: Int
    ) = withContext(Dispatchers.IO) {
        val cleanName = friendName.trim().take(30)
        if (cleanName.isEmpty()) return@withContext
        hallOfFameDao.insertEntry(
            HallOfFameEntity(
                playerName = cleanName,
                modeLabel = "تحدي صديق ($challengeCode)",
                score = score.coerceAtLeast(0),
                xpEarned = score.coerceAtLeast(0),
                accuracyPercent = accuracyPercent.coerceIn(0, 100),
                avgResponseSec = 0f,
                levelReached = 1,
                leagueId = LeagueTier.GOLD.id,
                challengeCode = challengeCode,
                isFriendRecord = true
            )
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
            xp = 0,
            userLevel = 1,
            quizzesCompleted = 0,
            correctAnswersCount = 0,
            totalQuestionsAnswered = 0,
            bestScore = 0,
            currentStreakDays = 1,
            bestStreakDays = 1,
            lastDailyChallengeDate = "",
            currentAnswerStreak = 0,
            bestAnswerStreak = 0,
            bossesDefeated = 0,
            lastSecondSaves = 0,
            dailyChallengesCompleted = 0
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
        dailyMissionDao.clearMissions()
        hallOfFameDao.clearEntries()
        levelProgressDao.clearLevels()
        ensureTodayMissionsSeeded()
        ensureLevelsSeeded()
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
        dailyMissionDao.clearMissions()
        hallOfFameDao.clearEntries()
        levelProgressDao.clearLevels()
    }

    /**
     * Local offline JSON backup export (no cloud, user-controlled via SAF).
     */
    suspend fun exportUserDataJson(): String = withContext(Dispatchers.IO) {
        val root = JSONObject()
        root.put("backupSchemaVersion", 3)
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
                    put("xp", p.xp)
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
                    put("soundVolume", p.soundVolume.toDouble())
                    put("isAmbientMusicEnabled", p.isAmbientMusicEnabled)
                    put("musicVolume", p.musicVolume.toDouble())
                    put("isMasterMuted", p.isMasterMuted)
                    put("isVibrationEnabled", p.isVibrationEnabled)
                    put("isDarkMode", p.isDarkMode)
                    put("isDailyReminderEnabled", p.isDailyReminderEnabled)
                    put("themePaletteId", p.themePaletteId)
                    put("themeMode", p.themeMode)
                    put("bestAnswerStreak", p.bestAnswerStreak)
                    put("bossesDefeated", p.bossesDefeated)
                    put("lastSecondSaves", p.lastSecondSaves)
                    put("dailyChallengesCompleted", p.dailyChallengesCompleted)
                }
            )
        }

        val levelsArr = JSONArray()
        levelProgressDao.getAllLevelsDirect().forEach { lp ->
            levelsArr.put(
                JSONObject().apply {
                    put("levelNumber", lp.levelNumber)
                    put("isUnlocked", lp.isUnlocked)
                    put("isCompleted", lp.isCompleted)
                    put("starsEarned", lp.starsEarned)
                    put("bestPercentage", lp.bestPercentage)
                    put("bestScore", lp.bestScore)
                    put("attemptsCount", lp.attemptsCount)
                    put("completionRewardClaimed", lp.completionRewardClaimed)
                    put("completedAt", lp.completedAt)
                }
            )
        }
        root.put("levelProgress", levelsArr)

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
     * Restores local user backup JSON safely after structural validation (supports schema v1 & v2).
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
            val totalPoints = pObj.optInt("totalPoints", 0).coerceAtLeast(0)
            val xp = pObj.optInt("xp", totalPoints).coerceAtLeast(0)

            val restoredProfile = UserProfileEntity(
                id = 1,
                name = name,
                birthYear = birthYear,
                birthMonth = birthMonth,
                birthDay = birthDay,
                calculatedAge = age,
                ageGroup = AgeGroupTier.fromAge(age).levelNumber,
                totalPoints = totalPoints,
                xp = xp,
                userLevel = pObj.optInt("userLevel", 1).coerceIn(1, 10),
                quizzesCompleted = pObj.optInt("quizzesCompleted", 0).coerceAtLeast(0),
                correctAnswersCount = pObj.optInt("correctAnswersCount", 0).coerceAtLeast(0),
                totalQuestionsAnswered = pObj.optInt("totalQuestionsAnswered", 0).coerceAtLeast(0),
                bestScore = pObj.optInt("bestScore", 0).coerceAtLeast(0),
                currentStreakDays = pObj.optInt("currentStreakDays", 1).coerceAtLeast(1),
                bestStreakDays = pObj.optInt("bestStreakDays", 1).coerceAtLeast(1),
                lastActiveDate = pObj.optString("lastActiveDate", ""),
                lastDailyChallengeDate = pObj.optString("lastDailyChallengeDate", ""),
                isSoundEnabled = pObj.optBoolean("isSoundEnabled", true),
                soundVolume = pObj.optDouble("soundVolume", 0.85).toFloat().coerceIn(0f, 1f),
                isAmbientMusicEnabled = pObj.optBoolean("isAmbientMusicEnabled", true),
                musicVolume = pObj.optDouble("musicVolume", 0.55).toFloat().coerceIn(0f, 1f),
                isMasterMuted = pObj.optBoolean("isMasterMuted", false),
                isVibrationEnabled = pObj.optBoolean("isVibrationEnabled", true),
                isDarkMode = pObj.optBoolean("isDarkMode", false),
                isDailyReminderEnabled = pObj.optBoolean("isDailyReminderEnabled", true),
                themePaletteId = pObj.optString("themePaletteId", "cognitive_navy"),
                themeMode = pObj.optString("themeMode", "SYSTEM"),
                bestAnswerStreak = pObj.optInt("bestAnswerStreak", 0).coerceAtLeast(0),
                bossesDefeated = pObj.optInt("bossesDefeated", 0).coerceAtLeast(0),
                lastSecondSaves = pObj.optInt("lastSecondSaves", 0).coerceAtLeast(0),
                dailyChallengesCompleted = pObj.optInt("dailyChallengesCompleted", 0).coerceAtLeast(0)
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
            if (root.has("levelProgress")) {
                val arr = root.getJSONArray("levelProgress")
                levelProgressDao.clearLevels()
                for (i in 0 until arr.length()) {
                    val lp = arr.getJSONObject(i)
                    val num = lp.optInt("levelNumber", 0)
                    if (num in 1..ProgressionEngine.campaignLevels.size) {
                        levelProgressDao.upsertLevel(
                            LevelProgressEntity(
                                levelNumber = num,
                                isUnlocked = lp.optBoolean("isUnlocked", num == 1) || num == 1,
                                isCompleted = lp.optBoolean("isCompleted", false),
                                starsEarned = lp.optInt("starsEarned", 0).coerceIn(0, 3),
                                bestPercentage = lp.optInt("bestPercentage", 0).coerceIn(0, 100),
                                bestScore = lp.optInt("bestScore", 0).coerceAtLeast(0),
                                attemptsCount = lp.optInt("attemptsCount", 0).coerceAtLeast(0),
                                completionRewardClaimed = lp.optBoolean("completionRewardClaimed", false),
                                completedAt = lp.optLong("completedAt", 0L)
                            )
                        )
                    }
                }
                ensureLevelsSeeded()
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

        fun encodeOptions(options: List<String>): String = JSONArray(options).toString()

        fun decodeOptions(serialized: String): List<String> {
            val trimmed = serialized.trim()
            if (trimmed.startsWith("[")) {
                try {
                    val arr = JSONArray(trimmed)
                    return List(arr.length()) { idx -> arr.optString(idx, "") }.filter { it.isNotBlank() }
                } catch (_: Exception) {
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

        fun clampDayOfMonth(year: Int, month: Int, day: Int): Int =
            day.coerceIn(1, daysInMonth(year, month))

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
            return ProgressionEngine.levels.lastOrNull { totalPoints >= it.requiredXp }?.level ?: 1
        }

        fun getUserLevelTitle(level: Int): Pair<String, String> {
            val spec = ProgressionEngine.getLevelSpec(level)
            return "مستوى ${spec.level}: ${spec.nameAr}" to "${spec.iconEmoji} ${spec.subtitleAr}"
        }

        fun getLevelProgress(totalPoints: Int): Triple<Int, Int, Float> {
            val current = ProgressionEngine.levels.lastOrNull { totalPoints >= it.requiredXp } ?: ProgressionEngine.levels.first()
            val next = ProgressionEngine.levels.getOrNull(current.level)
            val maxPts = next?.requiredXp ?: (current.requiredXp + 3000)
            val span = (maxPts - current.requiredXp).coerceAtLeast(1)
            val fraction = if (next == null) 1f else ((totalPoints - current.requiredXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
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
