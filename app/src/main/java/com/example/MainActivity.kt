package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.repository.AppRepository
import com.example.domain.model.QuizCategory
import com.example.ui.MainViewModel
import com.example.ui.ScreenDestination
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.RewardsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.EkhtabirZakaakTheme
import com.example.util.DailyNotificationHelper

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyNotificationHelper.createNotificationChannel(this)

        val openDailyChallenge = intent?.getBooleanExtra(DailyNotificationHelper.EXTRA_OPEN_DAILY_CHALLENGE, false) ?: false

        setContent {
            val mainViewModel: MainViewModel = viewModel()
            val userProfile by mainViewModel.userProfile.collectAsState()
            val quizHistory by mainViewModel.quizHistory.collectAsState()
            val challengeHistory by mainViewModel.challengeHistory.collectAsState()
            val achievements by mainViewModel.achievements.collectAsState()
            val currentScreen by mainViewModel.currentScreen.collectAsState()
            val quizState by mainViewModel.quizState.collectAsState()
            val isDailyCompletedToday by mainViewModel.isDailyChallengeCompletedToday.collectAsState()
            val mistakes by mainViewModel.mistakes.collectAsState()

            // Request Notification Permission on Android 13+ (Tiramisu)
            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { /* permission result handled */ }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            var handledDailyNotificationExtra by rememberSaveable { mutableStateOf(false) }

            // Handle direct navigation to daily challenge when opened from notification
            LaunchedEffect(openDailyChallenge, userProfile, isDailyCompletedToday) {
                val profile = userProfile
                if (openDailyChallenge && !handledDailyNotificationExtra && profile != null) {
                    handledDailyNotificationExtra = true
                    val alreadyDoneToday = isDailyCompletedToday ||
                        (profile.lastDailyChallengeDate == AppRepository.getTodayDateString())
                    if (!alreadyDoneToday) {
                        mainViewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
                    } else {
                        mainViewModel.navigateTo(ScreenDestination.Home)
                    }
                }
            }

            val isDarkTheme = userProfile?.isDarkMode ?: isSystemInDarkTheme()
            val currentPaletteId = userProfile?.themePaletteId ?: "cosmic_violet"

            EkhtabirZakaakTheme(paletteId = currentPaletteId, darkTheme = isDarkTheme) {
                // Ensure RTL Layout for Arabic UI
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when (val screen = currentScreen) {
                            is ScreenDestination.Splash -> {
                                SplashScreen(
                                    userProfile = userProfile,
                                    onNavigateToHome = { mainViewModel.navigateTo(ScreenDestination.Home) },
                                    onNavigateToRegistration = { mainViewModel.navigateTo(ScreenDestination.Registration) }
                                )
                            }

                            is ScreenDestination.Registration -> {
                                RegistrationScreen(
                                    isEditing = false,
                                    onSaveProfile = { name, year, month, day ->
                                        mainViewModel.registerUser(name, year, month, day)
                                    }
                                )
                            }

                            is ScreenDestination.ProfileEdit -> {
                                RegistrationScreen(
                                    initialName = userProfile?.name ?: "",
                                    initialYear = userProfile?.birthYear ?: 2012,
                                    initialMonth = userProfile?.birthMonth ?: 6,
                                    initialDay = userProfile?.birthDay ?: 15,
                                    isEditing = true,
                                    onSaveProfile = { name, year, month, day ->
                                        mainViewModel.registerUser(name, year, month, day)
                                    },
                                    onBack = { mainViewModel.navigateTo(ScreenDestination.Settings) }
                                )
                            }

                            is ScreenDestination.Home -> {
                                HomeScreen(
                                    userProfile = userProfile,
                                    isDailyChallengeCompleted = isDailyCompletedToday,
                                    mistakesCount = mistakes.size,
                                    currentScreen = currentScreen,
                                    onStartQuiz = { category, isDaily ->
                                        mainViewModel.startQuiz(category, isDaily)
                                    },
                                    onStartBlitzQuiz = {
                                        mainViewModel.startBlitzQuiz()
                                    },
                                    onStartMistakesReview = {
                                        mainViewModel.startMistakesReviewQuiz()
                                    },
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) }
                                )
                            }

                            is ScreenDestination.Quiz -> {
                                QuizScreen(
                                    quizState = quizState,
                                    onSubmitAnswer = { optionIdx -> mainViewModel.submitAnswer(optionIdx) },
                                    onNextQuestion = { mainViewModel.nextQuestion() },
                                    onExitQuiz = { mainViewModel.navigateTo(ScreenDestination.Home) },
                                    onSkipMemorization = { mainViewModel.completeMemorizationAndStartRecall() }
                                )
                            }

                            is ScreenDestination.Result -> {
                                ResultScreen(
                                    quizState = quizState,
                                    remainingMistakesCount = mistakes.size,
                                    onPlayAgain = {
                                        when {
                                            quizState.isBlitzMode -> mainViewModel.startBlitzQuiz()
                                            quizState.isMistakesReview && mistakes.isNotEmpty() -> mainViewModel.startMistakesReviewQuiz()
                                            quizState.isDailyChallenge -> mainViewModel.startQuiz(
                                                category = QuizCategory.COMPREHENSIVE,
                                                isDailyChallenge = false
                                            )
                                            else -> mainViewModel.startQuiz(
                                                category = quizState.category,
                                                isDailyChallenge = false
                                            )
                                        }
                                    },
                                    onGoHome = { mainViewModel.navigateTo(ScreenDestination.Home) }
                                )
                            }

                            is ScreenDestination.Rewards -> {
                                RewardsScreen(
                                    userProfile = userProfile,
                                    achievements = achievements,
                                    currentScreen = currentScreen,
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) }
                                )
                            }

                            is ScreenDestination.History -> {
                                HistoryScreen(
                                    userProfile = userProfile,
                                    historyList = quizHistory,
                                    challengeList = challengeHistory,
                                    currentScreen = currentScreen,
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) }
                                )
                            }

                            is ScreenDestination.Settings -> {
                                SettingsScreen(
                                    userProfile = userProfile,
                                    currentScreen = currentScreen,
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) },
                                    onNavigateToEditProfile = { mainViewModel.navigateTo(ScreenDestination.ProfileEdit) },
                                    onUpdateSettings = { sound, vib, dark, dailyReminder ->
                                        mainViewModel.updateSettings(sound, vib, dark, dailyReminder)
                                    },
                                    onSelectThemePalette = { paletteId ->
                                        mainViewModel.selectThemePalette(paletteId)
                                    },
                                    onTestNotification = { mainViewModel.triggerTestNotification() },
                                    onPlayReminderSound = { mainViewModel.playTestReminderSound() },
                                    onResetProgress = { mainViewModel.resetProgress() },
                                    onClearAllData = { mainViewModel.clearAllData() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
