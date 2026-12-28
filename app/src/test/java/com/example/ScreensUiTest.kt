package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.local.UserProfileEntity
import com.example.data.questionBank.QuestionPackInfo
import com.example.domain.model.DifficultyLevel
import com.example.domain.model.MemoryChallengeData
import com.example.domain.model.Question
import com.example.domain.model.QuestionAnswerResult
import com.example.domain.model.QuizCategory
import com.example.ui.MemoryPhase
import com.example.ui.QuizSessionState
import com.example.ui.ScreenDestination
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.EkhtabirZakaakTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w412dp-h915dp-xxhdpi")
class ScreensUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun registrationScreen_validatesNonBlankNameAndSubmitsProfile() {
        var savedName: String? = null
        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    RegistrationScreen(
                        onSaveProfile = { name, _, _, _ -> savedName = name }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("register_button").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("name_input").performTextReplacement("أحمد")
        composeTestRule.onNodeWithTag("register_button").performScrollTo().assertIsEnabled().performClick()

        assertEquals("أحمد", savedName)
    }

    @Test
    fun quizScreen_positionMemoryGrid_rendersLeftAndRightPhysicallyCorrectInRtlLayout() {
        val posQuestion = Question(
            id = "pos_rtl_test",
            questionText = "في أي زاوية ظهر الرمز 💎؟",
            options = listOf("أعلى اليمين ↗️", "أعلى اليسار ↖️", "أسفل اليمين ↘️", "أسفل اليسار ↙️"),
            correctIndex = 1,
            explanation = "أعلى اليسار",
            category = QuizCategory.MEMORY,
            difficulty = DifficultyLevel.EASY,
            minAge = 8,
            maxAge = 15,
            type = "memory_interactive",
            memoryChallenge = MemoryChallengeData(
                memoryType = "position",
                itemsToMemorize = listOf("💎", "أعلى اليسار ↖️"),
                displayDurationSeconds = 4,
                promptQuestion = "احفظ الموضع",
                gridPositionIndex = 1 // 1 == Top-Left
            )
        )

        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    QuizScreen(
                        quizState = QuizSessionState(
                            category = QuizCategory.MEMORY,
                            questions = listOf(posQuestion),
                            currentIndex = 0,
                            memoryPhase = MemoryPhase.MEMORIZING,
                            memoryCountdownRemaining = 4,
                            memoryTotalCountdown = 4
                        ),
                        onSubmitAnswer = {},
                        onNextQuestion = {},
                        onExitQuiz = {}
                    )
                }
            }
        }

        val topLeftBounds = composeTestRule.onNodeWithTag("memory_grid_cell_1").getUnclippedBoundsInRoot()
        val topRightBounds = composeTestRule.onNodeWithTag("memory_grid_cell_0").getUnclippedBoundsInRoot()
        val bottomLeftBounds = composeTestRule.onNodeWithTag("memory_grid_cell_3").getUnclippedBoundsInRoot()
        val bottomRightBounds = composeTestRule.onNodeWithTag("memory_grid_cell_2").getUnclippedBoundsInRoot()

        assertTrue(
            "Top-Left cell (1) must remain physically left of Top-Right cell (0) inside RTL layout",
            topLeftBounds.left < topRightBounds.left
        )
        assertTrue(
            "Bottom-Left cell (3) must remain physically left of Bottom-Right cell (2) inside RTL layout",
            bottomLeftBounds.left < bottomRightBounds.left
        )
        composeTestRule.onNode(
            hasText("💎") and hasAnyAncestor(hasTestTag("memory_grid_cell_1")),
            useUnmergedTree = true
        ).assertIsDisplayed()
        composeTestRule.onNode(
            hasText("💎") and hasAnyAncestor(hasTestTag("memory_grid_cell_0")),
            useUnmergedTree = true
        ).assertDoesNotExist()
    }

    @Test
    fun quizScreen_practiceModeFavoriteAndHintControlsInvokeCallbacks() {
        var hintClicked = false
        var favoriteToggledId: String? = null
        val q = Question(
            id = "q_ui_1",
            questionText = "ما حاصل 7 × 8؟",
            options = listOf("54", "56", "64", "48"),
            correctIndex = 1,
            explanation = "7 × 8 = 56",
            category = QuizCategory.MATH,
            difficulty = DifficultyLevel.EASY,
            minAge = 7,
            maxAge = 99
        )

        composeTestRule.setContent {
            EkhtabirZakaakTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    QuizScreen(
                        quizState = QuizSessionState(
                            category = QuizCategory.MATH,
                            isPracticeMode = true,
                            questions = listOf(q),
                            currentIndex = 0,
                            hintsRemaining = 3
                        ),
                        onSubmitAnswer = {},
                        onNextQuestion = {},
                        onExitQuiz = {},
                        onToggleFavorite = { favoriteToggledId = it.id },
                        onUseHint = { hintClicked = true }
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("وضع التدريب الهادئ", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("quiz_favorite_button").performClick()
        composeTestRule.onNodeWithTag("quiz_hint_button").performClick()

        assertEquals("q_ui_1", favoriteToggledId)
        assertTrue(hintClicked)
    }

    @Test
    fun resultScreen_showsBreakdownReviewAccordionBonusAndDisclaimer() {
        val sampleQ = Question(
            id = "res_q1",
            questionText = "ما عاصمة مصر؟",
            options = listOf("القاهرة", "الرياض", "تونس", "عمّان"),
            correctIndex = 0,
            explanation = "القاهرة هي عاصمة جمهورية مصر العربية.",
            category = QuizCategory.GEOGRAPHY,
            difficulty = DifficultyLevel.EASY,
            minAge = 6,
            maxAge = 99
        )
        val modeState = QuizSessionState(
            category = QuizCategory.COMPREHENSIVE,
            isDailyChallenge = true,
            questions = listOf(sampleQ),
            results = listOf(
                QuestionAnswerResult(
                    question = sampleQ,
                    selectedIndex = 0,
                    isCorrect = true,
                    timeSpentSeconds = 3,
                    basePoints = 10,
                    speedBonus = 5,
                    difficultyAtTime = DifficultyLevel.EASY
                )
            ),
            totalScoreAccumulated = 115,
            dailyBonusPoints = 100,
            averageResponseTimeSeconds = 0f
        )

        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ResultScreen(
                        quizState = modeState,
                        remainingMistakesCount = 0,
                        onPlayAgain = {},
                        onGoHome = {}
                    )
                }
            }
        }

        composeTestRule.onNodeWithText("0.0", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("2.8", substring = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("+100", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_review_questions").performScrollTo().performClick()
        composeTestRule.onNodeWithText("ما عاصمة مصر؟", substring = true).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("share_result_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("play_again_button").performScrollTo().assertTextContains("تدريب شامل إضافي", substring = true)
    }

    @Test
    fun resultScreen_blitzAndMistakesReviewButtonsShowContextualLabels() {
        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ResultScreen(
                        quizState = QuizSessionState(
                            category = QuizCategory.COMPREHENSIVE,
                            isBlitzMode = true
                        ),
                        remainingMistakesCount = 0,
                        onPlayAgain = {},
                        onGoHome = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("play_again_button").performScrollTo().assertTextContains("ومضة فائقة جديدة", substring = true)
    }

    @Test
    fun resultScreen_mistakesReviewShowsRemainingMistakesLabelWhenMistakesRemain() {
        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    ResultScreen(
                        quizState = QuizSessionState(
                            category = QuizCategory.COMPREHENSIVE,
                            isMistakesReview = true
                        ),
                        remainingMistakesCount = 2,
                        onPlayAgain = {},
                        onGoHome = {}
                    )
                }
            }
        }
        composeTestRule.onNodeWithTag("play_again_button").performScrollTo().assertTextContains("مراجعة الأخطاء المتبقية", substring = true)
    }

    @Test
    fun settingsScreen_opensAboutTermsPrivacyPopups_selectsPaletteAndThemeMode_andHandlesIntentsSafely() {
        var selectedPalette: String? = null
        var selectedThemeMode: String? = null
        var importPackTriggered = false
        var exportBackupTriggered = false
        val sampleProfile = UserProfileEntity(
            name = "عمر",
            birthYear = 2012,
            birthMonth = 1,
            birthDay = 1,
            calculatedAge = 12,
            ageGroup = 3,
            themeMode = "SYSTEM"
        )
        val packs = listOf(
            QuestionPackInfo("pack_iq_1000", "حزمة الذكاء", "iq-quiz-1000.json", 999, false)
        )

        composeTestRule.setContent {
            EkhtabirZakaakTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    SettingsScreen(
                        userProfile = sampleProfile,
                        currentScreen = ScreenDestination.Settings,
                        packSummaries = packs,
                        onNavigateTab = {},
                        onNavigateToEditProfile = {},
                        onUpdateSettings = { _, _, _, _ -> },
                        onUpdateThemeMode = { selectedThemeMode = it },
                        onSelectThemePalette = { selectedPalette = it },
                        onExportBackupClick = { exportBackupTriggered = true },
                        onImportQuestionPackClick = { importPackTriggered = true },
                        onResetProgress = {},
                        onClearAllData = {}
                    )
                }
            }
        }

        // Theme palette selection
        composeTestRule.onNodeWithText("الزمرد الذكي").performScrollTo().performClick()
        assertEquals("cyber_emerald", selectedPalette)

        // 3-Way ThemeMode selection
        composeTestRule.onNodeWithTag("theme_mode_dark").performScrollTo().performClick()
        assertEquals("DARK", selectedThemeMode)

        // Offline Pack Import & Backup Export SAF buttons
        composeTestRule.onNodeWithTag("btn_import_question_pack").performScrollTo().performClick()
        assertTrue(importPackTriggered)
        composeTestRule.onNodeWithTag("btn_export_backup").performScrollTo().performClick()
        assertTrue(exportBackupTriggered)

        // About popup + version matches BuildConfig
        composeTestRule.onNodeWithTag("btn_about_app_card").performScrollTo().performClick()
        composeTestRule.onNodeWithText("عن تطبيق اختبر ذكاءك").assertIsDisplayed()
        composeTestRule.onNodeWithText("الإصدار: ${BuildConfig.VERSION_NAME}", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("إغلاق").performClick()

        // Safe intent handling in headless environment (no ActivityNotFoundException crash)
        composeTestRule.onNodeWithTag("btn_update_app_card").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_share_app_card").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("btn_rate_app_card").performScrollTo().performClick()

        // Legal popups: Terms & Privacy
        composeTestRule.onNodeWithTag("legal_terms_row").performScrollTo().performClick()
        composeTestRule.onNodeWithText("١. ترخيص الاستخدام الشخصي:", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("موافق وإغلاق").performClick()

        composeTestRule.onNodeWithTag("legal_privacy_row").performScrollTo().performClick()
        composeTestRule.onNodeWithText("سياسة الخصوصية وأمان البيانات").assertIsDisplayed()
        composeTestRule.onNodeWithText("فهمت ذلك").performClick()
    }
}
