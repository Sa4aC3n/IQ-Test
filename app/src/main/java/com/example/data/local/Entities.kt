package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String,
    val birthYear: Int,
    val birthMonth: Int,
    val birthDay: Int,
    val calculatedAge: Int,
    val ageGroup: Int, // 1: 5-7, 2: 8-10, 3: 11-13, 4: 14-17, 5: 18+
    val totalPoints: Int = 0,
    val userLevel: Int = 1, // 1 to 10 (المبتدئ إلى سيد العقول)
    val quizzesCompleted: Int = 0,
    val correctAnswersCount: Int = 0,
    val totalQuestionsAnswered: Int = 0,
    val bestScore: Int = 0,
    val currentStreakDays: Int = 1,
    val bestStreakDays: Int = 1,
    val lastActiveDate: String = "", // YYYY-MM-DD
    val lastDailyChallengeDate: String = "", // YYYY-MM-DD
    val isSoundEnabled: Boolean = true,
    val isVibrationEnabled: Boolean = true,
    val isDarkMode: Boolean = false,
    val isDailyReminderEnabled: Boolean = true,
    val themePaletteId: String = "cognitive_navy",
    val themeMode: String = "SYSTEM", // "SYSTEM", "LIGHT", "DARK"
    // v7 Next-Gen Progression, Audio & Gamification Fields
    val xp: Int = 0,
    val soundVolume: Float = 0.85f,
    val isAmbientMusicEnabled: Boolean = true,
    val currentAnswerStreak: Int = 0,
    val bestAnswerStreak: Int = 0,
    val bossesDefeated: Int = 0,
    val lastSecondSaves: Int = 0,
    val dailyChallengesCompleted: Int = 0,
    // v8 Full Game Audio System Fields
    val musicVolume: Float = 0.55f,
    val isMasterMuted: Boolean = false
)

@Entity(tableName = "quiz_history")
data class QuizHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryName: String,
    val categoryIcon: String,
    val score: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val highestDifficulty: String,
    val timeSpentSeconds: Int,
    val speedBonusTotal: Int,
    val isDailyChallenge: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "challenge_history")
data class ChallengeHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val challengeDate: String, // YYYY-MM-DD
    val challengeTitle: String,
    val scoreEarned: Int,
    val totalQuestions: Int,
    val correctCount: Int,
    val timeSpentSeconds: Int,
    val isCompleted: Boolean = true,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "achievements")
data class AchievementEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val iconEmoji: String,
    val pointsReward: Int,
    val isUnlocked: Boolean = false,
    val unlockedAt: Long = 0L
)

@Entity(tableName = "mistakes")
data class MistakeEntity(
    @PrimaryKey val questionId: String,
    val questionText: String,
    val optionsJoined: String,
    val correctIndex: Int,
    val explanation: String,
    val categoryId: String,
    val difficultyStr: String,
    val subCategory: String = "",
    val mistakeCount: Int = 1,
    val lastMistakeTimestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "answered_questions")
data class AnsweredQuestionEntity(
    @PrimaryKey val questionSignature: String,
    val isCorrect: Boolean,
    val answeredAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "favorite_questions")
data class FavoriteQuestionEntity(
    @PrimaryKey val questionId: String,
    val questionText: String,
    val optionsJson: String,
    val correctIndex: Int,
    val explanation: String,
    val categoryId: String,
    val difficultyStr: String,
    val subCategory: String = "",
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "saved_session")
data class SavedQuizSessionEntity(
    @PrimaryKey val id: Int = 1,
    val sessionJson: String,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_missions")
data class DailyMissionEntity(
    @PrimaryKey val missionKey: String, // e.g. "2026-12-28_answer_20"
    val dateKey: String, // YYYY-MM-DD
    val missionType: String, // "ANSWER_20", "COMPLETE_3", "ACCURACY_90", "HARD_OR_BOSS"
    val title: String,
    val description: String,
    val iconEmoji: String,
    val targetCount: Int,
    val currentProgress: Int = 0,
    val xpReward: Int = 60,
    val isCompleted: Boolean = false,
    val isClaimed: Boolean = false
)

@Entity(tableName = "hall_of_fame")
data class HallOfFameEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val playerName: String,
    val modeLabel: String,
    val score: Int,
    val xpEarned: Int,
    val accuracyPercent: Int,
    val avgResponseSec: Float,
    val levelReached: Int,
    val leagueId: String,
    val challengeCode: String = "",
    val isFriendRecord: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val isUnlocked: Boolean = false,
    val isCompleted: Boolean = false,
    val starsEarned: Int = 0,
    val bestPercentage: Int = 0,
    val bestScore: Int = 0,
    val attemptsCount: Int = 0,
    val completionRewardClaimed: Boolean = false,
    val completedAt: Long = 0L
)
