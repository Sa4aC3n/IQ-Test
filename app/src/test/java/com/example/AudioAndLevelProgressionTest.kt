package com.example

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import android.os.Looper
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.LayoutDirection
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.LevelProgressEntity
import com.example.data.local.UserProfileEntity
import com.example.data.questionBank.QuestionRepository
import com.example.data.repository.AppRepository
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.LevelCompletionOutcome
import com.example.domain.model.Question
import com.example.domain.model.QuestionAnswerResult
import com.example.domain.model.QuizCategory
import com.example.domain.model.QuizGameMode
import com.example.ui.MainViewModel
import com.example.ui.QuizSessionState
import com.example.ui.ScreenDestination
import com.example.ui.screens.LevelsScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EkhtabirZakaakTheme
import com.example.util.GameSoundEffect
import com.example.util.SoundEffectsManager
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h740dp-xxhdpi")
class AudioAndLevelProgressionTest {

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
    fun bundledOggAudioAssets_allExistWithValidOggVorbisHeadersAndAntiRepeatRandomization() {
        val manager = SoundEffectsManager(app)
        try {
            val allResIds = (manager.rawResourcePools.values.flatten() + manager.thinkingLoopResources).distinct()
            assertTrue("Must bundle >= 20 OGG audio clips locally", allResIds.size >= 20)

            for (resId in allResIds) {
                app.resources.openRawResource(resId).use { input ->
                    val header = ByteArray(64)
                    val read = input.read(header)
                    assertTrue("Raw resource $resId must be non-empty", read >= 36)
                    val ascii = String(header, 0, read, Charsets.ISO_8859_1)
                    assertTrue("Resource $resId must start with OggS container", ascii.startsWith("OggS"))
                    assertTrue("Resource $resId must contain Vorbis codec stream", ascii.contains("vorbis"))
                }
            }

            // Every GameSoundEffect has a mapped raw OGG pool
            GameSoundEffect.entries.forEach { effect ->
                val pool = manager.rawResourcePools[effect]
                assertTrue("Effect $effect must map to at least one bundled OGG", !pool.isNullOrEmpty())
            }

            // Anti-repeat randomization: never pick the exact same index twice in a row when poolSize > 1
            val rng = Random(42)
            for (effect in listOf(
                GameSoundEffect.CORRECT_ANSWER,
                GameSoundEffect.WRONG_ANSWER,
                GameSoundEffect.QUESTION_START,
                GameSoundEffect.VICTORY
            )) {
                val poolSize = manager.rawResourcePools[effect]!!.size
                assertTrue(poolSize >= 2)
                var prev = -1
                repeat(40) {
                    val picked = manager.pickVariationIndex(effect, poolSize, rng)
                    assertTrue(picked in 0 until poolSize)
                    assertNotEquals("Must not repeat identical clip twice in a row for $effect", prev, picked)
                    prev = picked
                }
            }

            // Audio preferences & lifecycle controls never throw
            manager.configure(sfxEnabled = true, sfxVolume = 0.8f, musicEnabled = true, musicVolume = 0.5f, masterMuted = false)
            manager.play(GameSoundEffect.CORRECT_ANSWER)
            manager.startThinkingLoop()
            manager.pauseThinkingLoop()
            manager.resumeThinkingLoop()
            manager.stopQuestionAudio()
            manager.configure(sfxEnabled = false, sfxVolume = 0f, musicEnabled = false, musicVolume = 0f, masterMuted = true)
            manager.play(GameSoundEffect.VICTORY)
            assertFalse(manager.isThinkingLoopPlaying.value)
        } finally {
            manager.release()
        }
    }

    @Test
    fun roomMigration7To8_preservesV7DataAddsAudioColumnsAndUnlocksLevel1() {
        val dbName = "migration_v7_v8_test.db"
        app.deleteDatabase(dbName)
        val dbFile = app.getDatabasePath(dbName)
        dbFile.parentFile?.mkdirs()

        SQLiteDatabase.openOrCreateDatabase(dbFile, null).use { sqlite ->
            sqlite.version = 7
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
                    `themePaletteId` TEXT NOT NULL, `themeMode` TEXT NOT NULL,
                    `xp` INTEGER NOT NULL, `soundVolume` REAL NOT NULL, `isAmbientMusicEnabled` INTEGER NOT NULL,
                    `currentAnswerStreak` INTEGER NOT NULL, `bestAnswerStreak` INTEGER NOT NULL,
                    `bossesDefeated` INTEGER NOT NULL, `lastSecondSaves` INTEGER NOT NULL,
                    `dailyChallengesCompleted` INTEGER NOT NULL, PRIMARY KEY(`id`)
                )
                """.trimIndent()
            )
            sqlite.execSQL(
                "INSERT INTO `user_profile` VALUES (1, 'بطل الإصدار السابع', 2008, 3, 21, 18, 5, 1450, 4, 9, 75, 90, 260, 5, 7, '2026-12-28', '2026-12-28', 1, 1, 1, 1, 'cognitive_navy', 'DARK', 1600, 0.9, 1, 3, 9, 2, 4, 3)"
            )
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `quiz_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `categoryName` TEXT NOT NULL, `categoryIcon` TEXT NOT NULL, `score` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `highestDifficulty` TEXT NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `speedBonusTotal` INTEGER NOT NULL, `isDailyChallenge` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `challenge_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `challengeDate` TEXT NOT NULL, `challengeTitle` TEXT NOT NULL, `scoreEarned` INTEGER NOT NULL, `totalQuestions` INTEGER NOT NULL, `correctCount` INTEGER NOT NULL, `timeSpentSeconds` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `achievements` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `iconEmoji` TEXT NOT NULL, `pointsReward` INTEGER NOT NULL, `isUnlocked` INTEGER NOT NULL, `unlockedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `answered_questions` (`questionSignature` TEXT NOT NULL, `isCorrect` INTEGER NOT NULL, `answeredAt` INTEGER NOT NULL, PRIMARY KEY(`questionSignature`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `mistakes` (`questionId` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionsJoined` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `difficultyStr` TEXT NOT NULL, `subCategory` TEXT NOT NULL, `mistakeCount` INTEGER NOT NULL, `lastMistakeTimestamp` INTEGER NOT NULL, PRIMARY KEY(`questionId`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `favorite_questions` (`questionId` TEXT NOT NULL, `questionText` TEXT NOT NULL, `optionsJson` TEXT NOT NULL, `correctIndex` INTEGER NOT NULL, `explanation` TEXT NOT NULL, `categoryId` TEXT NOT NULL, `difficultyStr` TEXT NOT NULL, `subCategory` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`questionId`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `saved_session` (`id` INTEGER NOT NULL, `sessionJson` TEXT NOT NULL, `savedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `daily_missions` (`missionKey` TEXT NOT NULL, `dateKey` TEXT NOT NULL, `missionType` TEXT NOT NULL, `title` TEXT NOT NULL, `description` TEXT NOT NULL, `iconEmoji` TEXT NOT NULL, `targetCount` INTEGER NOT NULL, `currentProgress` INTEGER NOT NULL, `xpReward` INTEGER NOT NULL, `isCompleted` INTEGER NOT NULL, `isClaimed` INTEGER NOT NULL, PRIMARY KEY(`missionKey`))")
            sqlite.execSQL("CREATE TABLE IF NOT EXISTS `hall_of_fame` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playerName` TEXT NOT NULL, `modeLabel` TEXT NOT NULL, `score` INTEGER NOT NULL, `xpEarned` INTEGER NOT NULL, `accuracyPercent` INTEGER NOT NULL, `avgResponseSec` REAL NOT NULL, `levelReached` INTEGER NOT NULL, `leagueId` TEXT NOT NULL, `challengeCode` TEXT NOT NULL, `isFriendRecord` INTEGER NOT NULL, `timestamp` INTEGER NOT NULL)")
        }

        val db = Room.databaseBuilder(app, AppDatabase::class.java, dbName)
            .addMigrations(AppDatabase.MIGRATION_7_8)
            .allowMainThreadQueries()
            .build()
        try {
            val profile = runBlocking { db.userProfileDao().getUserProfileDirect() }
            assertNotNull(profile)
            assertEquals("بطل الإصدار السابع", profile!!.name)
            assertEquals(1600, profile.xp)
            assertEquals(0.55f, profile.musicVolume, 0.01f)
            assertFalse(profile.isMasterMuted)

            val lvl1 = runBlocking { db.levelProgressDao().getLevelDirect(1) }
            assertNotNull("Level 1 must be seeded during MIGRATION_7_8", lvl1)
            assertTrue("Level 1 must be unlocked after migration", lvl1!!.isUnlocked)
        } finally {
            db.close()
            app.deleteDatabase(dbName)
        }
    }

    @Test
    fun levelProgression_locksUnreachedLevels_failsWithoutUnlock_passesAndAdvancesDirectlyToNextLevelWithoutGoingHome() {
        val vm = MainViewModel(app)
        vm.registerUser("أحمد", 2009, 5, 10)
        awaitCondition { vm.currentScreen.value is ScreenDestination.Home }

        // 1. Level 1 unlocked, Level 2 locked -> trying to open Level 2 must be blocked!
        assertTrue(runBlocking { repository.isLevelUnlocked(1) })
        assertFalse(runBlocking { repository.isLevelUnlocked(2) })

        var lockedWarning: String? = null
        vm.startCampaignLevel(2) { msg -> lockedWarning = msg }
        awaitCondition { lockedWarning != null }
        assertTrue("Attempting locked Level 2 must stay off Quiz", vm.currentScreen.value is ScreenDestination.Home)

        // 2. Fail Level 1 (4/10 = 40% < 60%) -> Level 2 must remain LOCKED!
        vm.startCampaignLevel(1)
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.activeLevelNumber == 1 &&
                vm.quizState.value.questions.size == 10
        }
        for (i in 0 until 10) {
            val q = vm.quizState.value.questions[vm.quizState.value.currentIndex]
            val idx = if (i < 4) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.submitAnswer(idx)
            vm.nextQuestion()
        }
        awaitCondition { vm.currentScreen.value is ScreenDestination.Result }
        val failOutcome = vm.quizState.value.levelOutcome
        assertNotNull(failOutcome)
        assertFalse("40% must fail Level 1", failOutcome!!.passed)
        assertEquals(0, failOutcome.starsEarned)
        assertFalse("Level 2 must remain locked after failing Level 1", runBlocking { repository.isLevelUnlocked(2) })

        // 3. Retry Level 1 & Pass with 9/10 (90% -> 3 stars) -> unlocks Level 2, awards first-clear XP ONCE
        vm.retryCurrentQuiz()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.activeLevelNumber == 1 &&
                vm.quizState.value.currentIndex == 0 &&
                vm.quizState.value.results.isEmpty()
        }
        for (i in 0 until 10) {
            val q = vm.quizState.value.questions[vm.quizState.value.currentIndex]
            val idx = if (i < 9) q.correctIndex else (q.correctIndex + 1) % q.options.size
            vm.submitAnswer(idx)
            // Rapid double-tap on last question must NOT double-finish or double-reward!
            vm.nextQuestion()
            if (i == 9) vm.nextQuestion()
        }
        awaitCondition { vm.currentScreen.value is ScreenDestination.Result }
        val passOutcome = vm.quizState.value.levelOutcome!!
        assertTrue(passOutcome.passed)
        assertEquals(3, passOutcome.starsEarned)
        assertTrue(passOutcome.newlyUnlockedNextLevel)
        assertEquals(2, passOutcome.nextLevelNumber)
        assertEquals(ProgressionEngine.getCampaignLevel(1)!!.firstClearXpBonus, passOutcome.firstClearBonusXp)
        assertTrue("Level 2 must now be unlocked in Room", runBlocking { repository.isLevelUnlocked(2) })

        val xpBeforeNext = runBlocking { repository.getUserProfile() }!!.xp
        val historyCountAfterL1 = runBlocking { repository.getAllLevelProgress().first { it.levelNumber == 1 }.attemptsCount }
        assertEquals("Exactly 2 attempts (1 fail + 1 pass) — no double completion!", 2, historyCountAfterL1)

        // 4. Advance directly to Level 2 -> MUST go straight to Quiz(level 2), NEVER Home, preserving total XP!
        Thread.sleep(460) // past double-tap debounce window
        vm.advanceToNextLevel()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.activeLevelNumber == 2 &&
                vm.quizState.value.currentIndex == 0 &&
                vm.quizState.value.results.isEmpty()
        }
        assertEquals(10, vm.quizState.value.questions.size)
        assertEquals(xpBeforeNext, runBlocking { repository.getUserProfile() }!!.xp)

        // 5. Mid-level interruption & restore preserves activeLevelNumber == 2
        val q2_0 = vm.quizState.value.questions[0]
        vm.submitAnswer(q2_0.correctIndex)
        vm.nextQuestion()
        awaitCondition { runBlocking { repository.getSavedSessionJson() != null } }

        vm.navigateTo(ScreenDestination.Home)
        vm.resumeSavedQuiz()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.activeLevelNumber == 2 &&
                vm.quizState.value.currentIndex == 1
        }

        // 6. Replaying Level 1 must NOT award firstClearBonusXp a second time!
        val replayOutcome = runBlocking { repository.recordLevelCompletion(1, 10, 10, 200) }!!
        assertEquals("First-clear bonus must never be duplicated on replay", 0, replayOutcome.firstClearBonusXp)
        assertFalse("Level 2 was already unlocked, not newly unlocked", replayOutcome.newlyUnlockedNextLevel)
        assertTrue(replayOutcome.nextLevelIsUnlocked)

        // 7. Final Level (Level 10) edge case: no next level 11, marks isFinalLevel = true
        val finalOutcome = runBlocking { repository.recordLevelCompletion(10, 9, 10, 350) }!!
        assertTrue(finalOutcome.passed)
        assertTrue(finalOutcome.isFinalLevel)
        assertNull(finalOutcome.nextLevelNumber)
    }

    @Test
    fun standardCategoryQuiz_advancesDirectlyToStage2WithoutReturningHome() {
        val vm = MainViewModel(app)
        vm.registerUser("سلمى", 2010, 2, 5)
        awaitCondition { vm.currentScreen.value is ScreenDestination.Home }

        vm.startQuiz(QuizCategory.SCIENCE, isDailyChallenge = false)
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.category == QuizCategory.SCIENCE &&
                vm.quizState.value.categoryStageNumber == 1
        }
        for (i in 0 until 10) {
            val q = vm.quizState.value.questions[vm.quizState.value.currentIndex]
            vm.submitAnswer(q.correctIndex)
            vm.nextQuestion()
        }
        awaitCondition { vm.currentScreen.value is ScreenDestination.Result }

        Thread.sleep(460)
        vm.advanceToNextLevel()
        awaitCondition {
            vm.currentScreen.value is ScreenDestination.Quiz &&
                vm.quizState.value.category == QuizCategory.SCIENCE &&
                vm.quizState.value.categoryStageNumber == 2 &&
                vm.quizState.value.currentIndex == 0
        }
    }

    @Test
    fun uiScreens_levelsScreenResultNextLevelAndAudioStudioSettingsRenderAndDebounceCorrectly() {
        var screenMode = 0
        var selectedUnlockedLevel = 0
        var tappedLockedLevel = 0
        var nextLevelClicks = 0
        var previewedEffect: GameSoundEffect? = null
        var thinkingPreviewToggled = false

        val progress = ProgressionEngine.campaignLevels.map { spec ->
            LevelProgressEntity(
                levelNumber = spec.levelNumber,
                isUnlocked = spec.levelNumber <= 2,
                isCompleted = spec.levelNumber == 1,
                starsEarned = if (spec.levelNumber == 1) 3 else 0,
                bestPercentage = if (spec.levelNumber == 1) 90 else 0
            )
        }

        val sampleQ = Question(
            id = "lvl_ui_1",
            questionText = "كم يساوي 12 × 5؟",
            options = listOf("50", "60", "65", "55"),
            correctIndex = 1,
            explanation = "12 × 5 = 60",
            category = QuizCategory.MATH,
            difficulty = DifficultyLevel.EASY,
            minAge = 7,
            maxAge = 99
        )
        val passedState = QuizSessionState(
            gameMode = QuizGameMode.LEVEL_CAMPAIGN,
            activeLevelNumber = 1,
            levelTitleAr = "المستوى 1: بوابة المبتدئ",
            levelOutcome = LevelCompletionOutcome(
                levelNumber = 1,
                levelTitleAr = "بوابة المبتدئ",
                passed = true,
                starsEarned = 3,
                percentage = 90,
                passThresholdPct = 60,
                nextLevelNumber = 2,
                nextLevelTitleAr = "طريق المستكشف",
                newlyUnlockedNextLevel = true,
                nextLevelIsUnlocked = true,
                firstClearBonusXp = 60,
                isFinalLevel = false
            ),
            questions = listOf(sampleQ),
            results = listOf(QuestionAnswerResult(sampleQ, 1, true, 3, 10, 5, DifficultyLevel.EASY, 20, false)),
            totalScoreAccumulated = 180,
            finalXpEarned = 220,
            isQuizFinished = true
        )

        val profile = UserProfileEntity(
            name = "مختبر",
            birthYear = 2010,
            birthMonth = 1,
            birthDay = 1,
            calculatedAge = 16,
            ageGroup = 4,
            isSoundEnabled = true,
            soundVolume = 0.85f,
            isAmbientMusicEnabled = true,
            musicVolume = 0.55f,
            isMasterMuted = false
        )

        var activeUi by mutableIntStateOf(screenMode)

        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    when (activeUi) {
                        0 -> LevelsScreen(
                            levelProgressList = progress,
                            onSelectLevel = { selectedUnlockedLevel = it },
                            onLockedLevelClick = { tappedLockedLevel = it.levelNumber },
                            onBack = {}
                        )
                        1 -> ResultScreen(
                            quizState = passedState,
                            userProfile = profile,
                            onPlayAgain = {},
                            onNextLevel = { nextLevelClicks++ },
                            onOpenLevelsMap = {},
                            onGoHome = {}
                        )
                        else -> SettingsScreen(
                            userProfile = profile,
                            currentScreen = ScreenDestination.Settings,
                            isThinkingLoopPlaying = false,
                            onNavigateTab = {},
                            onNavigateToEditProfile = {},
                            onUpdateSettings = { _, _, _, _ -> },
                            onPreviewSoundEffect = { previewedEffect = it },
                            onToggleThinkingLoopPreview = { thinkingPreviewToggled = true },
                            onResetProgress = {},
                            onClearAllData = {}
                        )
                    }
                }
            }
        }

        // 1. LevelsScreen: unlocked Level 2 launches; locked Level 3 invokes locked handler
        composeTestRule.onNodeWithTag("levels_screen_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("levels_lazy_list").performScrollToNode(hasTestTag("level_card_2"))
        composeTestRule.onNodeWithTag("level_start_2").performClick()
        assertEquals(2, selectedUnlockedLevel)
        composeTestRule.onNodeWithTag("levels_lazy_list").performScrollToNode(hasTestTag("level_card_3"))
        composeTestRule.onNodeWithTag("level_card_3").performClick()
        assertEquals(3, tappedLockedLevel)

        // 2. ResultScreen: shows "انتقل إلى المستوى التالي", debounces double-click strictly to 1
        composeTestRule.runOnIdle { activeUi = 1 }
        composeTestRule.onNodeWithTag("level_outcome_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("next_level_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("next_level_button").performClick()
        composeTestRule.onNodeWithTag("next_level_button").performClick()
        assertEquals("Rapid double-click on Next Level button must fire strictly once", 1, nextLevelClicks)

        // 3. SettingsScreen Audio Studio: Master Mute, Music Volume, Preview Studio
        composeTestRule.runOnIdle { activeUi = 2 }
        composeTestRule.onNodeWithTag("switch_master_mute").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("slider_music_volume").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_sound_previews").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("preview_sfx_thinking_loop").performScrollTo().performClick()
        assertTrue(thinkingPreviewToggled)
        composeTestRule.onNodeWithTag("preview_sfx_correct_answer").performScrollTo().performClick()
        assertEquals(GameSoundEffect.CORRECT_ANSWER, previewedEffect)
    }
}
