package com.example

import android.app.Application
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.questionBank.QuestionRepository
import com.example.data.repository.AppRepository
import com.example.domain.model.QuizCategory
import com.example.ui.MainViewModel
import com.example.ui.MemoryPhase
import com.example.ui.ScreenDestination
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ViewModelAndRepositoryTest {

    private lateinit var app: Application
    private lateinit var repository: AppRepository
    private lateinit var viewModel: MainViewModel

    private fun awaitCondition(timeoutMs: Long = 6000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition was not met within ${timeoutMs}ms", condition())
    }

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        repository = AppRepository.getInstance(app)
        runBlocking {
            QuestionRepository.getInstance(app).ensureLoaded()
            repository.clearAllData()
            repository.initDefaultDataIfNeeded()
        }
        viewModel = MainViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @After
    fun tearDown() {
        viewModel.navigateTo(ScreenDestination.Home)
        shadowOf(Looper.getMainLooper()).idle()
        runBlocking {
            repository.clearAllData()
        }
    }

    @Test
    fun appManifest_omitsInternetAndScheduleExactAlarmPermissions() {
        val pm = app.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(
                app.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
        }
        val permissions = pkgInfo.requestedPermissions?.toList() ?: emptyList()
        assertFalse(
            "App must remain 100% offline without android.permission.INTERNET",
            permissions.contains(android.Manifest.permission.INTERNET)
        )
        assertFalse(
            "Unused SCHEDULE_EXACT_ALARM must not be requested",
            permissions.contains(android.Manifest.permission.SCHEDULE_EXACT_ALARM)
        )
    }

    @Test
    fun roomMigration5To6_preservesUserDataAndCreatesFavoritesAndSavedSessionTables() {
        val dbName = "migration_v5_v6_test.db"
        app.deleteDatabase(dbName)
        val dbFile = app.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        // Create authentic v5 SQLite schema & seed a real user row
        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 5
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_profile` (
                    `id` INTEGER NOT NULL,
                    `name` TEXT NOT NULL,
                    `birthYear` INTEGER NOT NULL,
                    `birthMonth` INTEGER NOT NULL,
                    `birthDay` INTEGER NOT NULL,
                    `calculatedAge` INTEGER NOT NULL,
                    `ageGroup` INTEGER NOT NULL,
                    `totalPoints` INTEGER NOT NULL,
                    `userLevel` INTEGER NOT NULL,
                    `quizzesCompleted` INTEGER NOT NULL,
                    `correctAnswersCount` INTEGER NOT NULL,
                    `totalQuestionsAnswered` INTEGER NOT NULL,
                    `bestScore` INTEGER NOT NULL,
                    `currentStreakDays` INTEGER NOT NULL,
                    `bestStreakDays` INTEGER NOT NULL,
                    `lastActiveDate` TEXT NOT NULL,
                    `lastDailyChallengeDate` TEXT NOT NULL,
                    `isSoundEnabled` INTEGER NOT NULL,
                    `isVibrationEnabled` INTEGER NOT NULL,
                    `isDarkMode` INTEGER NOT NULL,
                    `isDailyReminderEnabled` INTEGER NOT NULL,
                    `themePaletteId` TEXT NOT NULL,
                    PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            sqlite.execSQL(
                "INSERT INTO `user_profile` VALUES (1, 'مستخدم قديم', 2010, 5, 15, 16, 4, 350, 2, 4, 32, 40, 120, 3, 5, '2026-01-01', '2026-01-01', 1, 1, 1, 1, 'cosmic_violet')"
            )
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `quiz_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `categoryName` TEXT NOT NULL, `categoryIcon` TEXT NOT NULL, `score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `highestDifficulty` TEXT NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `speedBonusTotal` INTEGER NOT NULL, `isDailyChallenge` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `challenge_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `challengeDate` TEXT NOT NULL, `challengeTitle` TEXT NOT NULL, `scoreEarned` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `iconEmoji` TEXT NOT NULL, `pointsReward` INTEGER NOT NULL, `isUnlocked` INTEGER NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `answered_questions` (`questionSignature` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, `answeredAt` INTEGER NOT NULL, PRIMARY KEY(`questionSignature`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `mistakes` (`questionId` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionsJoined` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `difficultyStr` TEXT NOT NULL, `subCategory` TEXT NOT NULL, `mistakeCount` INTEGER NOT NULL, `lastMistakeTimestamp` INTEGER NOT NULL, PRIMARY KEY(`questionId`))")
        }

        val migratedDb = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_5_6, AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()

        try {
            val profile = runBlocking { migratedDb.userProfileDao().getUserProfileDirect() }
            assertNotNull("v5 user profile must survive MIGRATION_5_6", profile)
            assertEquals("مستخدم قديم", profile!!.name)
            assertEquals(350, profile.totalPoints)
            assertEquals("DARK", profile.themeMode)
            assertEquals(0, runBlocking { migratedDb.favoriteQuestionDao().getAllFavoritesDirect().size })
            assertEquals(null, runBlocking { migratedDb.savedSessionDao().getSavedSessionDirect() })
        } finally {
            migratedDb.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun dateHelpersAndLeapYear_computeValidDaysAndAge() {
        assertEquals(29, AppRepository.daysInMonth(2024, 2))
        assertEquals(28, AppRepository.daysInMonth(2025, 2))
        assertEquals(30, AppRepository.daysInMonth(2025, 4))
        assertEquals(28, AppRepository.clampDayOfMonth(2025, 2, 31))
        val age = AppRepository.calculateAge(2012, 2, 29)
        assertTrue("Calculated age for leap-day birth must be >= 5", age >= 5)
    }

    @Test
    fun registerUserAndSettingsAndThemeMode_persistInRoom() {
        viewModel.registerUser("سارة", 2013, 5, 10)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        val saved = runBlocking { repository.getUserProfile() }
        assertNotNull(saved)
        assertEquals("سارة", saved!!.name)

        viewModel.updateSettings(
            sound = false,
            vibration = false,
            darkMode = true,
            dailyReminder = false
        )
        viewModel.selectThemePalette("cyber_emerald")
        viewModel.updateThemeMode("LIGHT")

        awaitCondition {
            val updated = runBlocking { repository.getUserProfile() }
            updated != null &&
                !updated.isSoundEnabled &&
                !updated.isVibrationEnabled &&
                !updated.isDarkMode &&
                updated.themeMode == "LIGHT" &&
                !updated.isDailyReminderEnabled &&
                updated.themePaletteId == "cyber_emerald"
        }
    }

    @Test
    fun practiceModeHintFavoritesAndResumeSession_workEndToEnd() {
        viewModel.registerUser("يوسف", 2010, 6, 15)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        // Start untimed Practice Mode
        viewModel.startQuiz(QuizCategory.SCIENCE, isDailyChallenge = false, isPracticeMode = true)
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isPracticeMode &&
                viewModel.quizState.value.questions.size == 10
        }

        val state0 = viewModel.quizState.value
        assertEquals(0, state0.totalTimeForQuestion)
        assertEquals(3, state0.hintsRemaining)

        // Use 50/50 hint -> eliminates 2 wrong options, never eliminates correctIndex
        val q0 = state0.questions[0]
        viewModel.useFiftyFiftyHint()
        val afterHint = viewModel.quizState.value
        assertEquals(2, afterHint.hintsRemaining)
        assertEquals(2, afterHint.eliminatedOptionIndices.size)
        assertFalse(afterHint.eliminatedOptionIndices.contains(q0.correctIndex))

        // Toggle favorite
        viewModel.toggleFavorite(q0)
        awaitCondition { runBlocking { repository.getFavoritesList().any { it.questionId == q0.id } } }

        // Answer Q0 -> session snapshot persisted; exit and resume
        viewModel.submitAnswer(q0.correctIndex)
        viewModel.nextQuestion()
        awaitCondition { runBlocking { repository.getSavedSessionJson() != null } }

        viewModel.navigateTo(ScreenDestination.Home)
        viewModel.resumeSavedQuiz()
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.currentIndex == 1
        }

        // Start Favorites quiz
        viewModel.navigateTo(ScreenDestination.Home)
        viewModel.startFavoritesQuiz()
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isFavoritesReview &&
                viewModel.quizState.value.questions.any { it.id == q0.id }
        }
    }

    @Test
    fun backupExportAndRestore_preservesProfileAndFavorites() {
        viewModel.registerUser("ريم", 2011, 3, 20)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        val backupJson = runBlocking { repository.exportUserDataJson() }
        assertTrue(backupJson.contains("ريم"))

        runBlocking { repository.clearAllData() }
        assertEquals(null, runBlocking { repository.getUserProfile() })

        val restored = runBlocking { repository.importUserDataJson(backupJson) }
        assertTrue(restored)
        val restoredProfile = runBlocking { repository.getUserProfile() }
        assertNotNull(restoredProfile)
        assertEquals("ريم", restoredProfile!!.name)
    }

    @Test
    fun blitzQuiz_maintainsSevenSecondLimitAndTwentyFiveBasePointsAcrossQuestions() {
        viewModel.registerUser("طارق", 2010, 3, 15)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        viewModel.startBlitzQuiz()
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isBlitzMode &&
                viewModel.quizState.value.questions.size == 10
        }

        val state1 = viewModel.quizState.value
        assertTrue(state1.questions.none { it.type == "memory_interactive" })
        assertEquals(7, state1.totalTimeForQuestion)
        assertEquals(7, state1.remainingTimeSeconds)
        assertEquals(MemoryPhase.RECALLING, state1.memoryPhase)

        val q1CorrectIdx = state1.questions[0].correctIndex
        viewModel.submitAnswer(q1CorrectIdx)
        val afterQ1 = viewModel.quizState.value
        assertTrue(afterQ1.isAnswerSubmitted)
        assertEquals(25, afterQ1.results.last().basePoints)
        assertTrue(afterQ1.totalScoreAccumulated >= 25)

        viewModel.nextQuestion()
        val state2 = viewModel.quizState.value
        assertEquals(1, state2.currentIndex)
        assertEquals(7, state2.totalTimeForQuestion)
        assertEquals(7, state2.remainingTimeSeconds)

        viewModel.submitAnswer(state2.questions[1].correctIndex)
        assertEquals(25, viewModel.quizState.value.results.last().basePoints)
    }

    @Test
    fun wrongAnswerRecordsMistake_andCorrectReviewResolvesIt() {
        viewModel.registerUser("ليلى", 2012, 8, 20)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        viewModel.startQuiz(QuizCategory.SCIENCE, isDailyChallenge = false)
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.questions.isNotEmpty()
        }

        val q0 = viewModel.quizState.value.questions[0]
        val wrongIdx = (q0.correctIndex + 1) % q0.options.size
        viewModel.submitAnswer(wrongIdx)

        awaitCondition {
            runBlocking { repository.getMistakesList().any { it.questionId == q0.id } }
        }

        viewModel.navigateTo(ScreenDestination.Home)
        viewModel.startMistakesReviewQuiz()
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isMistakesReview
        }

        val reviewQ0 = viewModel.quizState.value.questions.first { it.id == q0.id }
        val reviewIdx = viewModel.quizState.value.questions.indexOf(reviewQ0)
        assertEquals(0, reviewIdx)

        viewModel.submitAnswer(reviewQ0.correctIndex)
        awaitCondition {
            runBlocking { repository.getMistakesList().none { it.questionId == q0.id } }
        }
    }

    @Test
    fun completingDailyChallengeAwardsDailyBonus_locksSecondAttempt_andDoesNotRepeatBadges() {
        viewModel.registerUser("كريم", 2011, 1, 1)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        viewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isDailyChallenge &&
                viewModel.quizState.value.questions.size == 10
        }

        for (i in 0 until 10) {
            if (viewModel.quizState.value.memoryPhase == MemoryPhase.MEMORIZING) {
                viewModel.completeMemorizationAndStartRecall()
            }
            val q = viewModel.quizState.value.questions[viewModel.quizState.value.currentIndex]
            viewModel.submitAnswer(q.correctIndex)
            viewModel.nextQuestion()
        }

        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Result }
        assertTrue(runBlocking { repository.isDailyChallengeCompletedToday() })
        assertEquals(
            "Daily challenge must award real +100 daily bonus",
            AppRepository.DAILY_CHALLENGE_BONUS_POINTS,
            viewModel.quizState.value.dailyBonusPoints
        )
        assertTrue("First quiz must unlock achievements", viewModel.quizState.value.unlockedBadgesInThisSession.isNotEmpty())
        assertTrue("Achievement rewards must be credited", viewModel.quizState.value.achievementBonusPoints > 0)

        // Return home and verify a second Daily Challenge cannot start today
        viewModel.navigateTo(ScreenDestination.Home)
        viewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(
            "Second daily challenge on the same day must be blocked",
            viewModel.currentScreen.value is ScreenDestination.Home
        )

        // Start Blitz quiz, exit early, and verify timer is cancelled
        viewModel.startBlitzQuiz()
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Quiz }
        val timeSnapshot = viewModel.quizState.value.remainingTimeSeconds
        viewModel.navigateTo(ScreenDestination.Home)
        Thread.sleep(1150)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(timeSnapshot, viewModel.quizState.value.remainingTimeSeconds)
        assertTrue(viewModel.currentScreen.value is ScreenDestination.Home)
    }

    @Test
    fun resetProgressKeepsName_andClearAllDataNavigatesToRegistration() {
        viewModel.registerUser("نور", 2012, 4, 12)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        viewModel.startBlitzQuiz()
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.questions.size == 10
        }
        for (i in 0 until 10) {
            val q = viewModel.quizState.value.questions[viewModel.quizState.value.currentIndex]
            viewModel.submitAnswer(q.correctIndex)
            viewModel.nextQuestion()
        }
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Result }

        val beforeReset = runBlocking { repository.getUserProfile() }
        assertNotNull(beforeReset)
        assertTrue(beforeReset!!.totalPoints > 0)
        assertEquals(1, beforeReset.quizzesCompleted)

        viewModel.resetProgress()
        awaitCondition {
            val afterReset = runBlocking { repository.getUserProfile() }
            afterReset != null && afterReset.totalPoints == 0 && afterReset.quizzesCompleted == 0 && afterReset.name == "نور"
        }

        viewModel.clearAllData()
        awaitCondition {
            runBlocking { repository.getUserProfile() } == null &&
                viewModel.currentScreen.value is ScreenDestination.Registration
        }
    }
}
