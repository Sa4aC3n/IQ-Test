package com.example

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.HallOfFameEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.questionBank.QuestionRepository
import com.example.data.repository.AppRepository
import com.example.data.repository.QuestionBank
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.LeagueTier
import com.example.domain.model.Question
import com.example.domain.model.QuestionAnswerResult
import com.example.domain.model.QuizCategory
import com.example.domain.model.QuizGameMode
import com.example.ui.MainViewModel
import com.example.ui.QuizSessionState
import com.example.ui.ScreenDestination
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EkhtabirZakaakTheme
import com.example.util.GameSoundEffect
import com.example.util.SoundEffectsManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h640dp-xxhdpi")
class NextGenGamingTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var repository: AppRepository

    private fun awaitCondition(timeoutMs: Long = 6000L, condition: () -> Boolean) {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            if (condition()) return
            Thread.sleep(20)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue("Condition not met within ${timeoutMs}ms", condition())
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
    }

    @After
    fun tearDown() {
        runBlocking { repository.clearAllData() }
    }

    @Test
    fun progressionEngine_enforcesAccuracyGateAcross10LevelsAndBalancedXpAndLeagues() {
        // High XP alone with low accuracy (30%) MUST NOT advance past Level 1
        val gatedLowAcc = ProgressionEngine.computeLevelStatus(
            xp = 5000,
            totalCorrect = 30,
            totalAnswered = 100,
            quizzesCompleted = 20
        )
        assertEquals("Accuracy gate must prevent leveling on points alone", 1, gatedLowAcc.current.level)
        assertFalse(gatedLowAcc.meetsNextAccuracy)

        // Meeting XP + Accuracy (88%) + Quizzes (60) reaches Level 10 ("سيد العقول")
        val master = ProgressionEngine.computeLevelStatus(
            xp = 15000,
            totalCorrect = 528,
            totalAnswered = 600,
            quizzesCompleted = 60
        )
        assertEquals(10, master.current.level)
        assertEquals("سيد العقول", master.current.nameAr)
        assertEquals(LeagueTier.ELITE, ProgressionEngine.computeLeague(15000, 528, 600))

        // Streak XP cap <= 20 & Last Second Save (+15 XP)
        assertEquals(20, ProgressionEngine.calculateStreakXpBonus(50))
        val (xpLastSec, isLastSec) = ProgressionEngine.calculateQuestionXp(
            isCorrect = true,
            difficulty = DifficultyLevel.MEDIUM,
            remainingSeconds = 2,
            totalSeconds = 20,
            isPracticeMode = false,
            newAnswerStreak = 3
        )
        assertTrue(isLastSec)
        assertTrue("Last second save must grant base + streak + 15 XP", xpLastSec >= 18 + 5 + 15)

        // Time Warp shrinking curve: 20 -> 15 -> 10 -> 7
        assertEquals(20, ProgressionEngine.timeWarpSecondsForIndex(0))
        assertEquals(15, ProgressionEngine.timeWarpSecondsForIndex(3))
        assertEquals(10, ProgressionEngine.timeWarpSecondsForIndex(6))
        assertEquals(7, ProgressionEngine.timeWarpSecondsForIndex(9))
    }

    @Test
    fun soundEffectsManager_synthesizesAll12EffectsCleanlyAndReleasesSafely() {
        val manager = SoundEffectsManager(app)
        try {
            GameSoundEffect.entries.forEach { effect ->
                val pcm = manager.buildWaveform(effect, 0.85f)
                assertTrue("Effect $effect waveform must not be empty", pcm.isNotEmpty())
                val silentPcm = manager.buildWaveform(effect, 0f)
                assertTrue("Volume 0 must produce silent samples", silentPcm.all { it.toInt() == 0 })
            }
            // Should never throw in headless/Robolectric runtime
            manager.isSoundEnabled = false
            manager.play(GameSoundEffect.CORRECT_ANSWER)
            manager.isSoundEnabled = true
            manager.play(GameSoundEffect.BUTTON_CLICK)
        } finally {
            manager.release()
        }
    }

    @Test
    fun roomMigration6To7_preservesV6DataAndCreatesMissionsAndHallOfFame() {
        val dbName = "migration_v6_v7_test.db"
        app.deleteDatabase(dbName)
        val dbFile = app.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 6
            sqlite.execSQL(
                """
                CREATE TABLE IF NOT EXISTS `user_profile` (
                    `id` INTEGER NOT NULL, `name` TEXT NOT NULL, `birthYear` INTEGER NOT NULL,
                    `birthMonth` INTEGER NOT NULL, `birthDay` INTEGER NOT NULL, `calculatedAge` INTEGER NOT NULL,
                    `ageGroup` INTEGER NOT NULL, `totalPoints` INTEGER NOT NULL, `userLevel` INTEGER NOT NULL,
                    `quizzesCompleted` INTEGER NOT NULL, `correctAnswersCount` INTEGER NOT NULL,
                    `totalQuestionsAnswered` INTEGER NOT NULL, `bestScore` INTEGER NOT NULL,
                    `currentStreakDays` INTEGER NOT NULL, `bestStreakDays` INTEGER NOT NULL,
                    `lastActiveDate` TEXT NOT NULL, `lastDailyChallengeDate` TEXT NOT NULL,
                    `isSoundEnabled` INTEGER NOT NULL, `isVibrationEnabled` INTEGER NOT NULL,
                    `isDarkMode` INTEGER NOT NULL, `isDailyReminderEnabled` INTEGER NOT NULL,
                    `themePaletteId` TEXT NOT NULL, `themeMode` TEXT NOT NULL, PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            sqlite.execSQL(
                "INSERT INTO `user_profile` VALUES (1, 'بطل الإصدار السادس', 2009, 4, 10, 17, 4, 920, 3, 6, 48, 60, 180, 4, 6, '2026-12-27', '2026-12-27', 1, 1, 0, 1, 'cognitive_navy', 'SYSTEM')"
            )
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `quiz_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `categoryName` TEXT NOT NULL, `categoryIcon` TEXT NOT NULL, `score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `highestDifficulty` TEXT NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `speedBonusTotal` INTEGER NOT NULL, `isDailyChallenge` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `challenge_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `challengeDate` TEXT NOT NULL, `challengeTitle` TEXT NOT NULL, `scoreEarned` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `iconEmoji` TEXT NOT NULL, `pointsReward` INTEGER NOT NULL, `isUnlocked` INTEGER NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `answered_questions` (`questionSignature` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, `answeredAt` INTEGER NOT NULL, PRIMARY KEY(`questionSignature`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `mistakes` (`questionId` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionsJoined` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `difficultyStr` TEXT NOT NULL, `subCategory` TEXT NOT NULL, `mistakeCount` INTEGER NOT NULL, `lastMistakeTimestamp` INTEGER NOT NULL, PRIMARY KEY(`questionId`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `favorite_questions` (`questionId` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionsJson` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `difficultyStr` TEXT NOT NULL, `subCategory` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`questionId`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `saved_session` (`id` INTEGER NOT NULL, `sessionJson` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
        }

        val db = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_6_7, AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()
        try {
            val migrated = runBlocking { db.userProfileDao().getUserProfileDirect() }
            assertNotNull(migrated)
            assertEquals("بطل الإصدار السادس", migrated!!.name)
            assertEquals("Existing totalPoints must backfill XP", 920, migrated.xp)
            assertEquals(0.85f, migrated.soundVolume, 0.01f)
            assertEquals(0, runBlocking { db.hallOfFameDao().getEntriesDirect().size })
            assertEquals(0, runBlocking { db.dailyMissionDao().getMissionsForDateDirect("2026-12-28").size })
        } finally {
            db.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun deterministicFriendSeedChallenge_generatesIdenticalQuestionsAcrossCalls() {
        val repo = QuestionRepository.getInstance(app)
        runBlocking { repo.ensureLoaded() }
        val code = ProgressionEngine.normalizeChallengeCode("iq-7k4m2p")!!
        assertEquals("IQ-7K4M2P", code)
        val seed = ProgressionEngine.seedFromCode(code)

        val runA = repo.getSeededQuestions(seed, 10)
        val runB = repo.getSeededQuestions(seed, 10)
        assertEquals(10, runA.size)
        assertEquals(runA.map { it.id }, runB.map { it.id })
        assertEquals(runA.map { it.options }, runB.map { it.options })
    }

    @Test
    fun bossBattleTimeWarpPauseResumeAndMissions_workEndToEndInViewModel() {
        val vm = MainViewModel(app)
        vm.registerUser("مازن", 2008, 7, 15)
        awaitCondition { vm.currentScreen.value is ScreenDestination.Home }

        // 1. Boss Battle: intro -> dismiss -> pause/resume -> complete 8/8 -> boss defeated +150 XP
        vm.startBossBattleQuiz()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.isBossBattle &&
                vm.quizState.value.showBossIntro &&
                vm.quizState.value.questions.size == 8
        }
        vm.dismissBossIntro()
        assertFalse(vm.quizState.value.showBossIntro)

        // Pause & Resume guard
        vm.pauseQuiz()
        assertTrue(vm.quizState.value.isPaused)
        val q0 = vm.quizState.value.questions[0]
        vm.submitAnswer(q0.correctIndex) // Must be ignored while paused!
        assertFalse(vm.quizState.value.isAnswerSubmitted)
        vm.resumeQuiz()
        assertFalse(vm.quizState.value.isPaused)

        for (i in 0 until 8) {
            val q = vm.quizState.value.questions[vm.quizState.value.currentIndex]
            vm.submitAnswer(q.correctIndex)
            // Double-tap lock check
            vm.submitAnswer((q.correctIndex + 1) % q.options.size)
            assertEquals(i + 1, vm.quizState.value.results.size)
            vm.nextQuestion()
        }

        awaitCondition { vm.currentScreen.value is ScreenDestination.Result }
        assertTrue(vm.quizState.value.bossDefeated)
        assertEquals(ProgressionEngine.BOSS_VICTORY_XP_BONUS, vm.quizState.value.bossVictoryBonusXp)

        // Daily missions updated (HARD_OR_BOSS & ACCURACY_90 completed!)
        val missions = runBlocking { repository.getTodayMissions() }
        val bossMission = missions.first { it.missionType == "HARD_OR_BOSS" }
        assertTrue("HARD_OR_BOSS daily mission must complete after Boss Battle", bossMission.isCompleted)
        val claimedXp = runBlocking { repository.claimMissionReward(bossMission.missionKey) }
        assertEquals(bossMission.xpReward, claimedXp)

        // 2. Time Warp: shrinking timer curve
        vm.navigateTo(ScreenDestination.Home)
        vm.startTimeWarpQuiz()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.isTimeWarpMode &&
                vm.quizState.value.questions.size == 10
        }
        assertEquals(20, vm.quizState.value.totalTimeForQuestion)
        // Advance to Q3 (index 2 -> 15s)
        repeat(2) {
            val cur = vm.quizState.value.questions[vm.quizState.value.currentIndex]
            vm.submitAnswer(cur.correctIndex)
            vm.nextQuestion()
        }
        assertEquals(15, vm.quizState.value.totalTimeForQuestion)
        vm.navigateTo(ScreenDestination.Home)
    }

    @Test
    fun compact360dpRtlScreens_renderFixedBlitzMatrixCircularTimerArenaAndVolumeSlider() {
        val sampleProfile = UserProfileEntity(
            name = "مستخدم شاشة صغيرة",
            birthYear = 2010,
            birthMonth = 2,
            birthDay = 14,
            calculatedAge = 16,
            ageGroup = 4,
            totalPoints = 1200,
            xp = 1200,
            userLevel = 4,
            quizzesCompleted = 8,
            correctAnswersCount = 68,
            totalQuestionsAnswered = 80,
            bestScore = 240,
            soundVolume = 0.75f
        )
        val sampleHistory = listOf(
            QuizHistoryEntity(categoryName = "ذكاء ومنطق", categoryIcon = "🧠", score = 180, totalQuestions = 10, correctCount = 8, highestDifficulty = "صعب", timeSpentSeconds = 60, speedBonusTotal = 30),
            QuizHistoryEntity(categoryName = "رياضيات وحساب", categoryIcon = "🔢", score = 210, totalQuestions = 10, correctCount = 9, highestDifficulty = "خبير", timeSpentSeconds = 55, speedBonusTotal = 40)
        )
        val sampleHall = listOf(
            HallOfFameEntity(playerName = "مستخدم شاشة صغيرة", modeLabel = "معركة العقل", score = 240, xpEarned = 320, accuracyPercent = 90, avgResponseSec = 3.2f, levelReached = 4, leagueId = "silver")
        )

        var activeScreen by androidx.compose.runtime.mutableIntStateOf(0)
        var pausedCalled = false
        val q = Question(
            id = "q_compact_1",
            questionText = "ما العدد التالي في المتتالية: 2، 6، 12، 20، ؟",
            options = listOf("28", "30", "32", "36"),
            correctIndex = 1,
            explanation = "الفروق تتزايد (+4، +6، +8، +10) لذا 20 + 10 = 30.",
            category = QuizCategory.INTELLIGENCE,
            difficulty = DifficultyLevel.EXPERT,
            minAge = 10,
            maxAge = 99
        )

        val quizRuleState = QuizSessionState(
            gameMode = QuizGameMode.TIME_WARP,
            category = QuizCategory.INTELLIGENCE,
            isTimeWarpMode = true,
            questions = listOf(q),
            currentIndex = 0,
            currentDifficulty = DifficultyLevel.EXPERT,
            remainingTimeSeconds = 3,
            totalTimeForQuestion = 10
        )

        composeTestRule.setContent {
            EkhtabirZakaakTheme(darkTheme = (activeScreen % 2 == 0)) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    when (activeScreen) {
                        0 -> HomeScreen(
                            userProfile = sampleProfile,
                            historyList = sampleHistory,
                            currentScreen = ScreenDestination.Home,
                            onStartQuiz = { _, _ -> },
                            onNavigateTab = {}
                        )
                        1 -> QuizScreen(
                            quizState = quizRuleState,
                            onSubmitAnswer = {},
                            onNextQuestion = {},
                            onExitQuiz = {},
                            onPauseQuiz = { pausedCalled = true }
                        )
                        2 -> RewardsScreen(
                            userProfile = sampleProfile,
                            achievements = QuestionBank.defaultAchievements,
                            hallOfFame = sampleHall,
                            currentScreen = ScreenDestination.Rewards,
                            onNavigateTab = {}
                        )
                        3 -> HistoryScreen(
                            userProfile = sampleProfile,
                            historyList = sampleHistory,
                            currentScreen = ScreenDestination.History,
                            onNavigateTab = {}
                        )
                        4 -> SettingsScreen(
                            userProfile = sampleProfile,
                            currentScreen = ScreenDestination.Settings,
                            onNavigateTab = {},
                            onNavigateToEditProfile = {},
                            onUpdateSettings = { _, _, _, _ -> },
                            onResetProgress = {},
                            onClearAllData = {}
                        )
                        else -> ResultScreen(
                            quizState = QuizSessionState(
                                gameMode = QuizGameMode.BOSS_BATTLE,
                                isBossBattle = true,
                                bossDefeated = true,
                                bossVictoryBonusXp = 150,
                                isNewRecord = true,
                                previousBestScore = 180,
                                finalXpEarned = 260,
                                totalScoreAccumulated = 240,
                                questions = listOf(q),
                                results = listOf(
                                    QuestionAnswerResult(q, 1, true, 4, 40, 10, DifficultyLevel.EXPERT, 45, false)
                                )
                            ),
                            userProfile = sampleProfile,
                            onPlayAgain = {},
                            onGoHome = {}
                        )
                    }
                }
            }
        }

        // 1. HomeScreen on 360dp Dark Mode RTL
        composeTestRule.onNodeWithTag("mixed_quiz_button").assertIsDisplayed()

        // 2. QuizScreen with Circular Countdown Timer, Pause & Last Second UI
        composeTestRule.runOnIdle { activeScreen = 1 }
        composeTestRule.onNodeWithTag("circular_countdown_timer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("quiz_pause_button").performClick()
        assertTrue(pausedCalled)
        composeTestRule.onNodeWithText("تحدي آخر ثانية", substring = true).assertIsDisplayed()

        // 3. Arena / RewardsScreen (3 Tabs: Achievements, Leagues, Hall of Fame)
        composeTestRule.runOnIdle { activeScreen = 2 }
        composeTestRule.onNodeWithTag("arena_tab_1").performClick()
        composeTestRule.onNodeWithText("الدوري البرونزي", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("arena_tab_2").performClick()
        composeTestRule.onNodeWithText("قاعة أبطال العقول", substring = true).assertIsDisplayed()

        // 4. HistoryScreen Timeline Chart
        composeTestRule.runOnIdle { activeScreen = 3 }
        composeTestRule.onNodeWithTag("progress_timeline_chart").assertIsDisplayed()

        // 5. SettingsScreen Volume Slider
        composeTestRule.runOnIdle { activeScreen = 4 }
        composeTestRule.onNodeWithTag("slider_sound_volume").performScrollTo().assertIsDisplayed()

        // 6. ResultScreen New Record + Boss Victory
        composeTestRule.runOnIdle { activeScreen = 5 }
        composeTestRule.onNodeWithTag("new_record_banner").assertIsDisplayed()
    }
}
