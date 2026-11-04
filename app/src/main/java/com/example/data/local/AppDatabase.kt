package com.example.data.local

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Update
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

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}

@Dao
interface QuizHistoryDao {
    @Query("SELECT * FROM quiz_history ORDER BY timestamp DESC")
    fun getAllHistory(): Flow<List<QuizHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: QuizHistoryEntity)

    @Query("DELETE FROM quiz_history")
    suspend fun clearHistory()
}

@Dao
interface ChallengeHistoryDao {
    @Query("SELECT * FROM challenge_history ORDER BY timestamp DESC")
    fun getAllChallenges(): Flow<List<ChallengeHistoryEntity>>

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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaultAchievements(achievements: List<AchievementEntity>)

    @Query("UPDATE achievements SET isUnlocked = 1, unlockedAt = :timestamp WHERE id = :id AND isUnlocked = 0")
    suspend fun unlockAchievement(id: String, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM achievements")
    suspend fun clearAchievements()
}

@Dao
interface MistakeDao {
    @Query("SELECT * FROM mistakes ORDER BY lastMistakeTimestamp DESC")
    fun getAllMistakes(): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes ORDER BY lastMistakeTimestamp DESC")
    suspend fun getAllMistakesDirect(): List<MistakeEntity>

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

@Database(
    entities = [
        UserProfileEntity::class,
        QuizHistoryEntity::class,
        ChallengeHistoryEntity::class,
        AchievementEntity::class,
        MistakeEntity::class,
        AnsweredQuestionEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun quizHistoryDao(): QuizHistoryDao
    abstract fun challengeHistoryDao(): ChallengeHistoryDao
    abstract fun achievementDao(): AchievementDao
    abstract fun mistakeDao(): MistakeDao
    abstract fun answeredQuestionDao(): AnsweredQuestionDao
}
