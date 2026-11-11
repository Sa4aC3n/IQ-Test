package com.example

import android.app.Application
import android.content.pm.PackageManager
import android.os.Build
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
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

    private fun awaitCondition(timeoutMs: Long = 5000L, condition: () -> Boolean) {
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
        QuestionRepository.getInstance(app)
        runBlocking {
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
    fun appManifest_doesNotRequestInternetPermission_confirmingOfflineDesign() {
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
    }

    @Test
    fun registerUserAndSettingsAndPalette_persistInRoom() {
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

        awaitCondition {
            val updated = runBlocking { repository.getUserProfile() }
            updated != null &&
                !updated.isSoundEnabled &&
                !updated.isVibrationEnabled &&
                updated.isDarkMode &&
                !updated.isDailyReminderEnabled &&
                updated.themePaletteId == "cyber_emerald"
        }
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

        // Answer Q1 correctly
        val q1CorrectIdx = state1.questions[0].correctIndex
        viewModel.submitAnswer(q1CorrectIdx)
        val afterQ1 = viewModel.quizState.value
        assertTrue(afterQ1.isAnswerSubmitted)
        assertEquals(25, afterQ1.results.last().basePoints)
        assertTrue(afterQ1.totalScoreAccumulated >= 25)

        // Advance to Q2 -> must still keep 7s limit
        viewModel.nextQuestion()
        val state2 = viewModel.quizState.value
        assertEquals(1, state2.currentIndex)
        assertEquals(7, state2.totalTimeForQuestion)
        assertEquals(7, state2.remainingTimeSeconds)

        // Answer Q2 correctly -> still 25 base points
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

        // Exit quiz and start Mistakes Review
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
    fun completingDailyChallengeLocksSecondAttemptSameDay_andExitCancelsTimer() {
        viewModel.registerUser("كريم", 2011, 1, 1)
        awaitCondition { viewModel.currentScreen.value is ScreenDestination.Home }

        viewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
        awaitCondition {
            viewModel.currentScreen.value is ScreenDestination.Quiz &&
                viewModel.quizState.value.isDailyChallenge &&
                viewModel.quizState.value.questions.size == 10
        }

        // Complete all 10 questions rapidly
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

        // Return home and verify a second Daily Challenge cannot start today
        viewModel.navigateTo(ScreenDestination.Home)
        viewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
        Thread.sleep(150)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(
            "Second daily challenge on the same day must be blocked",
            viewModel.currentScreen.value is ScreenDestination.Home
        )

        // Start normal quiz with 7s Blitz timer, exit early, and verify screen does not change or time out later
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

        // Finish one quick Blitz quiz to populate points & history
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
