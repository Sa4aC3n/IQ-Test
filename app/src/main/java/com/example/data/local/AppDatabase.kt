package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getUserProfileDirect(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateProfile(profile: UserProfileEntity)

    @Update
    suspend fun updateProfile(profile: UserProfileEntity)

    @Query(
        "UPDATE user_profile SET isSoundEnabled = :sound, isVibrationEnabled = :vibration, " +
            "isDailyReminderEnabled = :dailyReminder WHERE id = 1"
    )
    suspend fun updatePreferencesColumns(
        sound: Boolean,
        vibration: Boolean,
        dailyReminder: Boolean
    )

    @Query("UPDATE user_profile SET soundVolume = :volume WHERE id = 1")
    suspend fun updateSoundVolumeColumn(volume: Float)

    @Query(
        "UPDATE user_profile SET isSoundEnabled = :sfxEnabled, soundVolume = :sfxVolume, " +
            "isAmbientMusicEnabled = :musicEnabled, musicVolume = :musicVolume, " +
            "isMasterMuted = :masterMuted WHERE id = 1"
    )
    suspend fun updateAudioPreferencesColumns(
        sfxEnabled: Boolean,
        sfxVolume: Float,
        musicEnabled: Boolean,
        musicVolume: Float,
        masterMuted: Boolean
    )

    @Query("UPDATE user_profile SET themeMode = :themeMode, isDarkMode = :isDarkMode WHERE id = 1")
    suspend fun updateThemeModeColumn(themeMode: String, isDarkMode: Boolean)

    @Query("UPDATE user_profile SET themePaletteId = :paletteId WHERE id = 1")
    suspend fun updateThemePaletteColumn(paletteId: String)

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

@Dao
interface QuizHistoryDao {
    @Query("SELECT * FROM quiz_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<QuizHistoryEntity>>

    @Query("SELECT * FROM quiz_history ORDER BY timestamp DESC")
    suspend fun getAllHistoryDirect(): List<QuizHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: QuizHistoryEntity)

    @Query("DELETE FROM quiz_history")
    suspend fun clearHistory()
}

@Dao
interface ChallengeHistoryDao {
    @Query("SELECT * FROM challenge_history ORDER BY timestamp DESC")
    fun getAllChallenges(): Flow<List<ChallengeHistoryEntity>>

    @Query("SELECT * FROM challenge_history ORDER BY timestamp DESC")
    suspend fun getAllChallengesDirect(): List<ChallengeHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChallenge(challenge: ChallengeHistoryEntity)

    @Query("SELECT * FROM challenge_history WHERE challengeDate = :date LIMIT 1")
    suspend fun getChallengeForDate(date: String): ChallengeHistoryEntity?

    @Query("DELETE FROM challenge_history")
    suspend fun clearChallenges()
}

@Dao
interface AchievementDao {
    @Query("SELECT * FROM achievements")
    fun getAllAchievements(): Flow<List<AchievementEntity>>

    @Query("SELECT * FROM achievements")
    suspend fun getAllAchievementsDirect(): List<AchievementEntity>

    @Query("SELECT * FROM achievements WHERE id = :id LIMIT 1")
    suspend fun getAchievementById(id: String): AchievementEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultAchievements(achievements: List<AchievementEntity>)

    /**
     * Returns the number of rows updated (1 if newly unlocked, 0 if already unlocked).
     */
    @Query("UPDATE achievements SET isUnlocked = 1, unlockedAt = :timestamp WHERE id = :id AND isUnlocked = 0")
    suspend fun unlockAchievement(id: String, timestamp: Long = System.currentTimeMillis()): Int

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()
}

@Dao
interface MistakeDao {
    @Query("SELECT * FROM mistakes ORDER BY lastMistakeTimestamp DESC")
    fun getAllMistakes(): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes ORDER BY lastMistakeTimestamp DESC")
    suspend fun getAllMistakesDirect(): List<MistakeEntity>

    @Query("SELECT * FROM mistakes WHERE questionId = :questionId LIMIT 1")
    suspend fun getMistakeById(questionId: String): MistakeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateMistake(mistake: MistakeEntity)

    @Query("DELETE FROM mistakes WHERE questionId = :questionId")
    suspend fun deleteMistake(questionId: String)

    @Query("DELETE FROM mistakes")
    suspend fun clearMistakes()
}

@Dao
interface AnsweredQuestionDao {
    @Query("SELECT questionSignature FROM answered_questions")
    suspend fun getAllSignatures(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAnswered(answered: AnsweredQuestionEntity)

    @Query("DELETE FROM answered_questions")
    suspend fun clearAnswered()
}

@Dao
interface FavoriteQuestionDao {
    @Query("SELECT * FROM favorite_questions ORDER BY savedAt DESC")
    fun getAllFavorites(): Flow<List<FavoriteQuestionEntity>>

    @Query("SELECT * FROM favorite_questions ORDER BY savedAt DESC")
    suspend fun getAllFavoritesDirect(): List<FavoriteQuestionEntity>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_questions WHERE questionId = :questionId)")
    suspend fun isFavorite(questionId: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteQuestionEntity)

    @Query("DELETE FROM favorite_questions WHERE questionId = :questionId")
    suspend fun deleteFavorite(questionId: String)

    @Query("DELETE FROM favorite_questions")
    suspend fun clearFavorites()
}

@Dao
interface SavedSessionDao {
    @Query("SELECT * FROM saved_session WHERE id = 1 LIMIT 1")
    fun observeSavedSession(): Flow<SavedQuizSessionEntity?>

    @Query("SELECT * FROM saved_session WHERE id = 1 LIMIT 1")
    suspend fun getSavedSessionDirect(): SavedQuizSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveSession(session: SavedQuizSessionEntity)

    @Query("DELETE FROM saved_session")
    suspend fun clearSession()
}

@Dao
interface DailyMissionDao {
    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY missionKey ASC")
    fun observeMissionsForDate(dateKey: String): Flow<List<DailyMissionEntity>>

    @Query("SELECT * FROM daily_missions WHERE dateKey = :dateKey ORDER BY missionKey ASC")
    suspend fun getMissionsForDateDirect(dateKey: String): List<DailyMissionEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMissions(missions: List<DailyMissionEntity>)

    @Update
    suspend fun updateMission(mission: DailyMissionEntity)

    @Query("UPDATE daily_missions SET isClaimed = 1 WHERE missionKey = :missionKey AND isCompleted = 1 AND isClaimed = 0")
    suspend fun claimMission(missionKey: String): Int

    @Query("DELETE FROM daily_missions WHERE dateKey < :cutoffDate")
    suspend fun deleteOldMissions(cutoffDate: String)

    @Query("DELETE FROM daily_missions")
    suspend fun clearMissions()
}

@Dao
interface HallOfFameDao {
    @Query("SELECT * FROM hall_of_fame ORDER BY score DESC, accuracyPercent DESC, timestamp DESC LIMIT 100")
    fun observeEntries(): Flow<List<HallOfFameEntity>>

    @Query("SELECT * FROM hall_of_fame ORDER BY score DESC, accuracyPercent DESC, timestamp DESC LIMIT 100")
    suspend fun getEntriesDirect(): List<HallOfFameEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntry(entry: HallOfFameEntity)

    @Query("DELETE FROM hall_of_fame")
    suspend fun clearEntries()
}

@Dao
interface LevelProgressDao {
    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    fun observeAllLevels(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    suspend fun getAllLevelsDirect(): List<LevelProgressEntity>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getLevelDirect(levelNumber: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnoreLevels(levels: List<LevelProgressEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevel(level: LevelProgressEntity)

    @Query("DELETE FROM level_progress")
    suspend fun clearLevels()
}

@Database(
    entities = [
        UserProfileEntity::class,
        QuizHistoryEntity::class,
        ChallengeHistoryEntity::class,
        AchievementEntity::class,
        MistakeEntity::class,
        AnsweredQuestionEntity::class,
        FavoriteQuestionEntity::class,
        SavedQuizSessionEntity::class,
        DailyMissionEntity::class,
        HallOfFameEntity::class,
        LevelProgressEntity::class
    ],
    version = 8,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun quizHistoryDao(): QuizHistoryDao
    abstract fun challengeHistoryDao(): ChallengeHistoryDao
    abstract fun achievementDao(): AchievementDao
    abstract fun mistakeDao(): MistakeDao
    abstract fun answeredQuestionDao(): AnsweredQuestionDao
    abstract fun favoriteQuestionDao(): FavoriteQuestionDao
    abstract fun savedSessionDao(): SavedSessionDao
    abstract fun dailyMissionDao(): DailyMissionDao
    abstract fun hallOfFameDao(): HallOfFameDao
    abstract fun levelProgressDao(): LevelProgressDao

    companion object {
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE user_profile ADD COLUMN themeMode TEXT NOT NULL DEFAULT 'SYSTEM'"
                )
                db.execSQL(
                    "UPDATE user_profile SET themeMode = CASE WHEN isDarkMode = 1 THEN 'DARK' ELSE 'SYSTEM' END"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `favorite_questions` (
                        `questionId` TEXT NOT NULL,
                        `questionText` TEXT NOT NULL,
                        `optionsJson` TEXT NOT NULL,
                        `correctIndex` INTEGER NOT NULL,
                        `explanation` TEXT NOT NULL,
                        `categoryId` TEXT NOT NULL,
                        `difficultyStr` TEXT NOT NULL,
                        `subCategory` TEXT NOT NULL,
                        `savedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`questionId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_session` (
                        `id` INTEGER NOT NULL,
                        `sessionJson` TEXT NOT NULL,
                        `savedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN xp INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE user_profile SET xp = totalPoints WHERE xp = 0 AND totalPoints > 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN soundVolume REAL NOT NULL DEFAULT 0.85")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN isAmbientMusicEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN currentAnswerStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN bestAnswerStreak INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN bossesDefeated INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN lastSecondSaves INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN dailyChallengesCompleted INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_missions` (
                        `missionKey` TEXT NOT NULL,
                        `dateKey` TEXT NOT NULL,
                        `missionType` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `iconEmoji` TEXT NOT NULL,
                        `targetCount` INTEGER NOT NULL,
                        `currentProgress` INTEGER NOT NULL,
                        `xpReward` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `isClaimed` INTEGER NOT NULL,
                        PRIMARY KEY(`missionKey`)
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hall_of_fame` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `playerName` TEXT NOT NULL,
                        `modeLabel` TEXT NOT NULL,
                        `score` INTEGER NOT NULL,
                        `xpEarned` INTEGER NOT NULL,
                        `accuracyPercent` INTEGER NOT NULL,
                        `avgResponseSec` REAL NOT NULL,
                        `levelReached` INTEGER NOT NULL,
                        `leagueId` TEXT NOT NULL,
                        `challengeCode` TEXT NOT NULL,
                        `isFriendRecord` INTEGER NOT NULL,
                        `timestamp` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN musicVolume REAL NOT NULL DEFAULT 0.55")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN isMasterMuted INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `level_progress` (
                        `levelNumber` INTEGER NOT NULL,
                        `isUnlocked` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `starsEarned` INTEGER NOT NULL,
                        `bestPercentage` INTEGER NOT NULL,
                        `bestScore` INTEGER NOT NULL,
                        `attemptsCount` INTEGER NOT NULL,
                        `completionRewardClaimed` INTEGER NOT NULL,
                        `completedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`levelNumber`)
                    )
                    """.trimIndent()
                )
                // Always guarantee Level 1 is unlocked after migration
                db.execSQL(
                    "INSERT OR IGNORE INTO `level_progress` VALUES (1, 1, 0, 0, 0, 0, 0, 0, 0)"
                )
            }
        }
    }
}
