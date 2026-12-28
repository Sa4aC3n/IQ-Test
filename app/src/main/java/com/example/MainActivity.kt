package com.example

import android.Manifest
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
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
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()
    private val dailyNotificationTrigger = MutableStateFlow(0)

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(DailyNotificationHelper.EXTRA_OPEN_DAILY_CHALLENGE, false)) {
            dailyNotificationTrigger.value = dailyNotificationTrigger.value + 1
        }
    }

    override fun onStop() {
        super.onStop()
        // Automatically pause active timed quiz on backgrounding so the user never loses unfair seconds
        if (mainViewModel.currentScreen.value is ScreenDestination.Quiz) {
            mainViewModel.pauseQuiz()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        DailyNotificationHelper.createNotificationChannel(this)

        if (intent?.getBooleanExtra(DailyNotificationHelper.EXTRA_OPEN_DAILY_CHALLENGE, false) == true) {
            dailyNotificationTrigger.value = 1
        }

        setContent {
            val userProfile by mainViewModel.userProfile.collectAsState()
            val quizHistory by mainViewModel.quizHistory.collectAsState()
            val challengeHistory by mainViewModel.challengeHistory.collectAsState()
            val achievements by mainViewModel.achievements.collectAsState()
            val currentScreen by mainViewModel.currentScreen.collectAsState()
            val quizState by mainViewModel.quizState.collectAsState()
            val isDailyCompletedToday by mainViewModel.isDailyChallengeCompletedToday.collectAsState()
            val mistakes by mainViewModel.mistakes.collectAsState()
            val favoriteQuestionIds by mainViewModel.favoriteQuestionIds.collectAsState()
            val hasSavedSession by mainViewModel.hasSavedSession.collectAsState()
            val todayMissions by mainViewModel.todayMissions.collectAsState()
            val hallOfFame by mainViewModel.hallOfFame.collectAsState()
            val categoryCounts by mainViewModel.categoryQuestionCounts.collectAsState()
            val packSummaries by mainViewModel.packSummaries.collectAsState()
            val notificationTriggerCount by dailyNotificationTrigger.collectAsState()

            val notificationPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    !DailyNotificationHelper.hasNotificationPermission(this@MainActivity)
                ) {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            // SAF Launcher: Export local user backup JSON
            val exportBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                mainViewModel.exportUserBackup { json ->
                    if (json == null) {
                        Toast.makeText(this@MainActivity, "تعذر تجهيز النسخة الاحتياطية.", Toast.LENGTH_SHORT).show()
                        return@exportUserBackup
                    }
                    val ok = runCatching {
                        contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                            stream.flush()
                        } != null
                    }.getOrDefault(false)
                    Toast.makeText(
                        this@MainActivity,
                        if (ok) "تم حفظ النسخة الاحتياطية بنجاح ✅" else "فشل حفظ الملف، حاول مرة أخرى.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            // SAF Launcher: Import local user backup JSON
            val importBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val json = runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (json.isNullOrBlank()) {
                    Toast.makeText(this@MainActivity, "تعذر قراءة ملف النسخة الاحتياطية.", Toast.LENGTH_SHORT).show()
                    return@rememberLauncherForActivityResult
                }
                mainViewModel.importUserBackup(json) { ok ->
                    Toast.makeText(
                        this@MainActivity,
                        if (ok) "تمت استعادة بياناتك بنجاح ✅" else "ملف النسخة الاحتياطية غير صالح.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            // SAF Launcher: Import local JSON question pack
            val importPackLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri ->
                if (uri == null) return@rememberLauncherForActivityResult
                val json = runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()
                if (json.isNullOrBlank()) {
                    Toast.makeText(this@MainActivity, "تعذر قراءة ملف حزمة الأسئلة.", Toast.LENGTH_SHORT).show()
                    return@rememberLauncherForActivityResult
                }
                val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "حزمة محلية"
                mainViewModel.importLocalQuestionPack(fileName, json) { result ->
                    val message = if (result.addedCount > 0) {
                        "تمت إضافة ${result.addedCount} سؤال جديد ✅ (مكرر: ${result.duplicateCount}، مرفوض: ${result.rejectedCount})"
                    } else {
                        result.messageAr.ifBlank { "لم يتم العثور على أسئلة جديدة صالحة في الملف." }
                    }
                    Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                }
            }

            var lastHandledTrigger by rememberSaveable { mutableIntStateOf(0) }

            LaunchedEffect(notificationTriggerCount, userProfile, isDailyCompletedToday) {
                val profile = userProfile
                if (notificationTriggerCount > lastHandledTrigger && profile != null) {
                    lastHandledTrigger = notificationTriggerCount
                    val alreadyDoneToday = isDailyCompletedToday ||
                        (profile.lastDailyChallengeDate == AppRepository.getTodayDateString())
                    if (!alreadyDoneToday) {
                        mainViewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = true)
                    } else {
                        mainViewModel.navigateTo(ScreenDestination.Home)
                    }
                }
            }

            val shouldInterceptBack = currentScreen is ScreenDestination.ProfileEdit ||
                currentScreen is ScreenDestination.Settings ||
                currentScreen is ScreenDestination.Rewards ||
                currentScreen is ScreenDestination.History ||
                currentScreen is ScreenDestination.Result
            BackHandler(enabled = shouldInterceptBack) {
                mainViewModel.navigateBack()
            }

            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (userProfile?.themeMode?.uppercase()) {
                "DARK" -> true
                "LIGHT" -> false
                "SYSTEM" -> systemDark
                else -> userProfile?.isDarkMode ?: systemDark
            }
            val currentPaletteId = userProfile?.themePaletteId ?: "cognitive_navy"

            LaunchedEffect(isDarkTheme) {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            EkhtabirZakaakTheme(paletteId = currentPaletteId, darkTheme = isDarkTheme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        when (currentScreen) {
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
                                    favoritesCount = favoriteQuestionIds.size,
                                    hasSavedSession = hasSavedSession,
                                    lastQuiz = quizHistory.firstOrNull(),
                                    historyList = quizHistory,
                                    todayMissions = todayMissions,
                                    categoryCounts = categoryCounts,
                                    currentScreen = currentScreen,
                                    onStartQuiz = { category, isDaily ->
                                        mainViewModel.startQuiz(category, isDaily)
                                    },
                                    onStartPracticeQuiz = {
                                        mainViewModel.startQuiz(QuizCategory.COMPREHENSIVE, isDailyChallenge = false, isPracticeMode = true)
                                    },
                                    onStartBlitzQuiz = { mainViewModel.startBlitzQuiz() },
                                    onStartBossBattle = { mainViewModel.startBossBattleQuiz() },
                                    onStartTimeWarp = { mainViewModel.startTimeWarpQuiz() },
                                    onStartFriendChallenge = { code -> mainViewModel.startFriendSeedChallenge(code) },
                                    onStartMistakesReview = { mainViewModel.startMistakesReviewQuiz() },
                                    onStartFavoritesQuiz = { mainViewModel.startFavoritesQuiz() },
                                    onResumeSavedQuiz = { mainViewModel.resumeSavedQuiz() },
                                    onDiscardSavedSession = { mainViewModel.discardSavedSession() },
                                    onClaimMission = { missionKey ->
                                        mainViewModel.claimDailyMission(missionKey) { rewarded ->
                                            if (rewarded > 0) {
                                                Toast.makeText(
                                                    this@MainActivity,
                                                    "تم استلام +$rewarded XP بنجاح! 🎁",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) }
                                )
                            }

                            is ScreenDestination.Quiz -> {
                                QuizScreen(
                                    quizState = quizState,
                                    favoriteQuestionIds = favoriteQuestionIds,
                                    onSubmitAnswer = { optionIdx -> mainViewModel.submitAnswer(optionIdx) },
                                    onNextQuestion = { mainViewModel.nextQuestion() },
                                    onExitQuiz = { mainViewModel.navigateTo(ScreenDestination.Home) },
                                    onSkipMemorization = { mainViewModel.completeMemorizationAndStartRecall() },
                                    onToggleFavorite = { q -> mainViewModel.toggleFavorite(q) },
                                    onUseHint = { mainViewModel.useFiftyFiftyHint() },
                                    onPauseQuiz = { mainViewModel.pauseQuiz() },
                                    onResumeQuiz = { mainViewModel.resumeQuiz() },
                                    onDismissBossIntro = { mainViewModel.dismissBossIntro() }
                                )
                            }

                            is ScreenDestination.Result -> {
                                ResultScreen(
                                    quizState = quizState,
                                    userProfile = userProfile,
                                    remainingMistakesCount = mistakes.size,
                                    onPlayAgain = {
                                        when {
                                            quizState.isBlitzMode -> mainViewModel.startBlitzQuiz()
                                            quizState.isBossBattle -> mainViewModel.startBossBattleQuiz()
                                            quizState.isTimeWarpMode -> mainViewModel.startTimeWarpQuiz()
                                            quizState.challengeCode.isNotBlank() -> mainViewModel.startFriendSeedChallenge(null)
                                            quizState.isPracticeMode -> mainViewModel.startQuiz(
                                                category = quizState.category,
                                                isDailyChallenge = false,
                                                isPracticeMode = true
                                            )
                                            quizState.isMistakesReview && mistakes.isNotEmpty() -> mainViewModel.startMistakesReviewQuiz()
                                            quizState.isFavoritesReview && favoriteQuestionIds.isNotEmpty() -> mainViewModel.startFavoritesQuiz()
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
                                    onReviewMistakes = { mainViewModel.startMistakesReviewQuiz() },
                                    onRecordFriendScore = { name, code, score, acc ->
                                        mainViewModel.recordFriendChallengeResult(name, code, score, acc)
                                    },
                                    onGoHome = { mainViewModel.navigateTo(ScreenDestination.Home) }
                                )
                            }

                            is ScreenDestination.Rewards -> {
                                RewardsScreen(
                                    userProfile = userProfile,
                                    achievements = achievements,
                                    hallOfFame = hallOfFame,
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
                                    packSummaries = packSummaries,
                                    onNavigateTab = { dest -> mainViewModel.navigateTo(dest) },
                                    onNavigateToEditProfile = { mainViewModel.navigateTo(ScreenDestination.ProfileEdit) },
                                    onUpdateSettings = { sound, vib, dark, dailyReminder ->
                                        mainViewModel.updateSettings(sound, vib, dark, dailyReminder)
                                    },
                                    onUpdateSoundVolume = { vol ->
                                        mainViewModel.updateSoundVolume(vol)
                                    },
                                    onUpdateThemeMode = { mode ->
                                        mainViewModel.updateThemeMode(mode)
                                    },
                                    onSelectThemePalette = { paletteId ->
                                        mainViewModel.selectThemePalette(paletteId)
                                    },
                                    onTestNotification = {
                                        val shown = mainViewModel.triggerTestNotification()
                                        if (!shown) {
                                            Toast.makeText(
                                                this@MainActivity,
                                                "يرجى تفعيل صلاحية الإشعارات للتطبيق من إعدادات الهاتف.",
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    onPlayReminderSound = { mainViewModel.playTestReminderSound() },
                                    onExportBackupClick = {
                                        exportBackupLauncher.launch("iq_test_backup_${AppRepository.getTodayDateString()}.json")
                                    },
                                    onImportBackupClick = {
                                        importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
                                    onImportQuestionPackClick = {
                                        importPackLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                    },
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
