package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DailyMissionEntity
import com.example.data.local.LevelProgressEntity
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.AppRepository
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.QuizCategory
import com.example.ui.ScreenDestination
import com.example.ui.components.CategoryGameCard
import com.example.ui.components.CognitiveRadarMatrix
import com.example.ui.components.GameModeCard
import com.example.ui.components.StatBadge
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.AppIcons
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.GoldYellowContainerDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    userProfile: UserProfileEntity?,
    isDailyChallengeCompleted: Boolean = false,
    mistakesCount: Int = 0,
    favoritesCount: Int = 0,
    hasSavedSession: Boolean = false,
    lastQuiz: QuizHistoryEntity? = null,
    historyList: List<QuizHistoryEntity> = emptyList(),
    todayMissions: List<DailyMissionEntity> = emptyList(),
    levelProgressList: List<LevelProgressEntity> = emptyList(),
    categoryCounts: Map<QuizCategory, Int> = emptyMap(),
    currentScreen: ScreenDestination,
    onStartQuiz: (category: QuizCategory, isDaily: Boolean) -> Unit,
    onOpenLevelsMap: () -> Unit = {},
    onStartCurrentLevel: () -> Unit = {},
    onStartPracticeQuiz: () -> Unit = {},
    onStartBlitzQuiz: () -> Unit = {},
    onStartBossBattle: () -> Unit = {},
    onStartTimeWarp: () -> Unit = {},
    onStartFriendChallenge: (code: String?) -> Unit = {},
    onStartMistakesReview: () -> Unit = {},
    onStartFavoritesQuiz: () -> Unit = {},
    onResumeSavedQuiz: () -> Unit = {},
    onDiscardSavedSession: () -> Unit = {},
    onClaimMission: (missionKey: String) -> Unit = {},
    onNavigateTab: (ScreenDestination) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val gradientColors = LocalThemeGradient.current
    val profile = userProfile ?: UserProfileEntity(
        name = "البطل الذكي",
        birthYear = 2012,
        birthMonth = 1,
        birthDay = 1,
        calculatedAge = 12,
        ageGroup = 3
    )

    val ageTier = remember(profile.calculatedAge) { AgeGroupTier.fromAge(profile.calculatedAge) }
    val todayStr = remember { AppRepository.getTodayDateString() }
    val isDailyCompletedToday = isDailyChallengeCompleted || (profile.lastDailyChallengeDate == todayStr)

    val levelStatus = remember(profile.xp, profile.correctAnswersCount, profile.totalQuestionsAnswered, profile.quizzesCompleted) {
        ProgressionEngine.computeLevelStatus(
            xp = maxOf(profile.xp, profile.totalPoints),
            totalCorrect = profile.correctAnswersCount,
            totalAnswered = profile.totalQuestionsAnswered,
            quizzesCompleted = profile.quizzesCompleted
        )
    }
    val league = remember(profile.xp, profile.totalPoints, profile.correctAnswersCount, profile.totalQuestionsAnswered) {
        ProgressionEngine.computeLeague(
            xp = maxOf(profile.xp, profile.totalPoints),
            totalCorrect = profile.correctAnswersCount,
            totalAnswered = profile.totalQuestionsAnswered
        )
    }

    val bestScoreByCategory = remember(historyList) {
        historyList.groupBy { it.categoryName }.mapValues { (_, list) -> list.maxOf { it.score } }
    }

    var showFriendDialog by remember { mutableStateOf(false) }
    var friendCodeInput by remember { mutableStateOf("") }

    if (showFriendDialog) {
        AlertDialog(
            onDismissRequest = { showFriendDialog = false },
            title = { Text("🤝 تحدي صديق بنفس الأسئلة", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "أنشئ كود تحدٍ جديد وشاركه مع صديقك ليلعب نفس الـ 10 أسئلة بالضبط دون إنترنت، أو أدخل كود صديقك هنا:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { friendCodeInput = it.uppercase().take(9) },
                        label = { Text("كود التحدي (اختياري، مثال: IQ-7K4M2P)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = friendCodeInput.trim().ifBlank { null }
                        showFriendDialog = false
                        friendCodeInput = ""
                        onStartFriendChallenge(cleaned)
                    },
                    modifier = Modifier.testTag("start_friend_seed_confirm")
                ) {
                    Text(if (friendCodeInput.isBlank()) "إنشاء كود وبدء اللعب 🚀" else "بدء تحدي الكود ⚔️")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFriendDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    val categories = remember {
        listOf(
            QuizCategory.INTELLIGENCE,
            QuizCategory.MEMORY,
            QuizCategory.RELIGION,
            QuizCategory.MATH,
            QuizCategory.SCIENCE,
            QuizCategory.GENERAL,
            QuizCategory.HISTORY,
            QuizCategory.GEOGRAPHY,
            QuizCategory.ARABIC_LANG
        )
    }

    val statBlueBg = if (isDark) Color(0xFF1E3A5F) else Color(0xFFD1E1FF)
    val statBlueFg = if (isDark) Color(0xFFDBEAFE) else Color(0xFF001D36)
    val statGoldBg = if (isDark) GoldYellowContainerDark else Color(0xFFFEF3C7)
    val statGoldFg = if (isDark) Color(0xFFFDE68A) else Color(0xFF78350F)

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp
            ) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )

                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Home,
                    onClick = { onNavigateTab(ScreenDestination.Home) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "الرئيسية") },
                    label = { Text("الرئيسية") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_home")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Rewards,
                    onClick = { onNavigateTab(ScreenDestination.Rewards) },
                    icon = { Icon(AppIcons.MilitaryTech, contentDescription = "الساحة") },
                    label = { Text("الساحة") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_rewards")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.History,
                    onClick = { onNavigateTab(ScreenDestination.History) },
                    icon = { Icon(AppIcons.History, contentDescription = "السجل") },
                    label = { Text("السجل") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_history")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.Settings,
                    onClick = { onNavigateTab(ScreenDestination.Settings) },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "الإعدادات") },
                    label = { Text("الإعدادات") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_settings")
                )
            }
        }
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 18.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // 1. Futuristic Hero Player HUD + Prominent Play Now CTA
            item(span = { GridItemSpan(2) }) {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.3.dp,
                        Brush.linearGradient(listOf(gradientColors.first().copy(alpha = 0.5f), gradientColors.last().copy(alpha = 0.25f)))
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 5.dp else 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SubtleGeometricOrnament(
                            modifier = Modifier.matchParentSize(),
                            tint = gradientColors.first(),
                            alpha = if (isDark) 0.08f else 0.05f
                        )
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(gradientColors)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = levelStatus.current.iconEmoji, fontSize = 27.sp)
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مرحباً، ${profile.name} 👋",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "مستوى ${levelStatus.current.level}: ${levelStatus.current.nameAr} • ${league.iconEmoji} ${league.titleAr}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // Streak Flame Pill
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = AppIcons.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.size(3.dp))
                                        Text(
                                            text = "${profile.currentStreakDays}ي",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            // 10-Level XP & Accuracy-Gate Progress
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = levelStatus.next?.let { "القادم: ${it.nameAr} (دقة ${it.minAccuracyPct}٪+)" }
                                            ?: "👑 القمة العليا: سيد العقول",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${levelStatus.currentXp} / ${levelStatus.next?.requiredXp ?: levelStatus.currentXp} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { levelStatus.xpProgressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }

                            // Quick Stats Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBadge(
                                    icon = "⚡",
                                    title = "الخبرة XP",
                                    value = "${levelStatus.currentXp}",
                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                StatBadge(
                                    icon = "🎯",
                                    title = "الدقة",
                                    value = "${levelStatus.currentAccuracyPct}٪",
                                    backgroundColor = statBlueBg,
                                    contentColor = statBlueFg,
                                    modifier = Modifier.weight(1f)
                                )
                                StatBadge(
                                    icon = "🏆",
                                    title = "الأفضل",
                                    value = "${profile.bestScore}",
                                    backgroundColor = statGoldBg,
                                    contentColor = statGoldFg,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Hero Primary CTA Button (Most Prominent Action)
                            Button(
                                onClick = { onStartQuiz(QuizCategory.COMPREHENSIVE, false) },
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("mixed_quiz_button")
                            ) {
                                Text(
                                    text = "ابدأ اللعب الآن — اختبار ذكاء شامل 🚀",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                            }

                            if (lastQuiz != null) {
                                val lastPct = if (lastQuiz.totalQuestions > 0) (lastQuiz.correctCount * 100) / lastQuiz.totalQuestions else 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "آخر تحدٍ: ${lastQuiz.categoryIcon} ${lastQuiz.categoryName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${lastQuiz.correctCount}/${lastQuiz.totalQuestions} ($lastPct٪)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1.5. Structured Campaign Levels Progression Card (رحلة المستويات 1..10)
            item(span = { GridItemSpan(2) }) {
                val levelsCompleted = levelProgressList.count { it.isCompleted }
                val totalLevels = ProgressionEngine.campaignLevels.size
                val starsEarned = levelProgressList.sumOf { it.starsEarned }
                val nextPlayable = levelProgressList
                    .firstOrNull { it.isUnlocked && !it.isCompleted }?.levelNumber
                    ?: levelProgressList.lastOrNull { it.isUnlocked }?.levelNumber
                    ?: 1
                val nextSpec = ProgressionEngine.getCampaignLevel(nextPlayable)

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.4.dp,
                        Brush.linearGradient(listOf(SuccessGreen.copy(alpha = 0.7f), ElectricBlue.copy(alpha = 0.5f)))
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("campaign_levels_home_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(SuccessGreen.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = nextSpec?.iconEmoji ?: "🗺️", fontSize = 22.sp)
                                }
                                Column {
                                    Text(
                                        text = "رحلة المستويات المتدرجة 🗺️",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "المستوى الحالي: $nextPlayable (${nextSpec?.titleAr ?: "المبتدئ"}) • ⭐ $starsEarned/${totalLevels * 3}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessGreen.copy(alpha = 0.18f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "$levelsCompleted/$totalLevels",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { (levelsCompleted.toFloat() / totalLevels.coerceAtLeast(1)).coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = SuccessGreen,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onStartCurrentLevel,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SuccessGreen,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(44.dp)
                                    .testTag("start_current_level_home_button")
                            ) {
                                Text(
                                    text = "تابع المستوى $nextPlayable ▶️",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenLevelsMap,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("open_levels_home_button")
                            ) {
                                Text(
                                    text = "المستويات 🗺️",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }

            // 2. Resume Interrupted Quiz Banner
            if (hasSavedSession) {
                item(span = { GridItemSpan(2) }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "⏯️", fontSize = 24.sp)
                                Spacer(modifier = Modifier.size(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "لديك اختبار غير مكتمل",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "استكمل من نفس السؤال دون فقدان تقدمك",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onDiscardSavedSession,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("تجاهل")
                                }
                                Button(
                                    onClick = onResumeSavedQuiz,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1.4f)
                                        .testTag("resume_saved_quiz_button")
                                ) {
                                    Text("استكمال الآن ▶️", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Daily Missions Interactive Strip
            if (todayMissions.isNotEmpty()) {
                item(span = { GridItemSpan(2) }) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("daily_missions_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "📋 المهام اليومية",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val doneCount = todayMissions.count { it.isCompleted }
                                Text(
                                    text = "مكتمل $doneCount/${todayMissions.size}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            todayMissions.forEach { mission ->
                                val frac = (mission.currentProgress.toFloat() / mission.targetCount.coerceAtLeast(1)).coerceIn(0f, 1f)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(text = mission.iconEmoji, fontSize = 20.sp)
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = mission.description,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        LinearProgressIndicator(
                                            progress = { frac },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp)),
                                            color = if (mission.isCompleted) SuccessGreen else MaterialTheme.colorScheme.primary,
                                            trackColor = MaterialTheme.colorScheme.surface
                                        )
                                    }
                                    when {
                                        mission.isClaimed -> Text(
                                            text = "✅",
                                            fontSize = 18.sp
                                        )
                                        mission.isCompleted -> Button(
                                            onClick = { onClaimMission(mission.missionKey) },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("claim_mission_${mission.missionType}")
                                        ) {
                                            Text("+${mission.xpReward} XP", fontSize = 11.sp, color = Color.White, fontWeight = FontWeight.Bold)
                                        }
                                        else -> Text(
                                            text = "${mission.currentProgress}/${mission.targetCount}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Unified Special Game Modes Hub (Fixes Screenshot 1 completely!)
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "أوضاع اللعب والتحديات الخاصة 🎮",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Daily Brain Challenge
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "التحدي اليومي الموحّد",
                    description = if (isDailyCompletedToday) "أحسنت! أنجزت تحدي اليوم، عُد غداً لتحدٍ جديد ومكافآت إضافية."
                    else "نفس الـ ١٠ أسئلة لجميع المشاركين اليوم مع مكافأة +100 نقطة وشارة يومية!",
                    iconEmoji = if (isDailyCompletedToday) "✅" else "🎯",
                    accentStart = Color(0xFFD97706),
                    accentEnd = Color(0xFFF59E0B),
                    badgeText = if (isDailyCompletedToday) "مكتمل اليوم" else "+100 نقطة وXP",
                    difficultyLabel = "⚖️ متدرج",
                    durationLabel = "⏱️ ~4 د",
                    questionCountLabel = "📋 10 أسئلة",
                    ctaLabel = if (isDailyCompletedToday) "أكملت تحدي اليوم 🔥" else "ابدأ التحدي اليومي",
                    enabled = !isDailyCompletedToday,
                    testTagName = "daily_challenge_button",
                    onClick = { onStartQuiz(QuizCategory.COMPREHENSIVE, true) }
                )
            }

            // Blitz Neural Challenge (Screenshot 1 FIXED!)
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "ومضات الاسترجاع الفائق",
                    description = "تحدٍ عصبي سريع: استرجع الإجابة الصحيحة في ٧ ثوانٍ فقط لكل سؤال لتفعيل البديهة الخاطفة!",
                    iconEmoji = "⚡",
                    accentStart = Color(0xFFEA580C),
                    accentEnd = Color(0xFFF59E0B),
                    badgeText = "سرعة قصوى ٧ث",
                    difficultyLabel = "🔥 صعب",
                    durationLabel = "⏱️ 70 ثانية",
                    questionCountLabel = "📋 10 أسئلة",
                    personalBestLabel = if (profile.bestScore > 0) "🏆 أفضل: ${profile.bestScore}" else null,
                    ctaLabel = "انطلق للومضات ⚡",
                    testTagName = "blitz_quiz_button",
                    onClick = onStartBlitzQuiz
                )
            }

            // Boss Challenge (معركة العقل)
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "معركة العقل — تحدي الزعيم",
                    description = "٤ مراحل متصاعدة الصعوبة تنتهي بمواجهة الزعيم الأسطوري! حقق ٦ من ٨ للفوز بـ +150 XP.",
                    iconEmoji = "🐉",
                    accentStart = NeonPurple,
                    accentEnd = Color(0xFFEC4899),
                    badgeText = if (profile.bossesDefeated > 0) "انتصارات: ${profile.bossesDefeated} 🏆" else "مكافأة +150 XP",
                    difficultyLabel = "🟣 خبير ← عبقري",
                    durationLabel = "⏱️ ~3 د",
                    questionCountLabel = "⚔️ 8 مراحل",
                    ctaLabel = "خُض معركة الزعيم ⚔️",
                    testTagName = "boss_battle_button",
                    onClick = onStartBossBattle
                )
            }

            // Time Warp Challenge (تقلّص الزمن)
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "تحدي تقلّص الزمن (Time Warp)",
                    description = "تحدٍ اختياري مشوّق تتقلص فيه مدة الإجابة تدريجياً من 20ث إلى 15ث ثم 10ث ثم 7 ثوانٍ!",
                    iconEmoji = "⏳",
                    accentStart = ElectricBlue,
                    accentEnd = CyberCyan,
                    badgeText = "20ث ← 15ث ← 10ث ← 7ث",
                    difficultyLabel = "📈 متصاعد",
                    durationLabel = "⏱️ ~2 د",
                    questionCountLabel = "📋 10 أسئلة",
                    ctaLabel = "ابدأ تقلّص الزمن ⏳",
                    testTagName = "time_warp_button",
                    onClick = onStartTimeWarp
                )
            }

            // Friend Seed Challenge (تحدي صديق بنفس الأسئلة)
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "تحدي صديق بنفس الأسئلة",
                    description = "أنشئ كود تحدٍ مشترك أو أدخل كود صديقك للعب نفس المجموعة بالضبط ومقارنة النتيجة دون إنترنت.",
                    iconEmoji = "🤝",
                    accentStart = Color(0xFF0D9488),
                    accentEnd = SuccessGreen,
                    badgeText = "محلي بكود مشترك",
                    difficultyLabel = "⚖️ عادل 100%",
                    durationLabel = "⏱️ ~4 د",
                    questionCountLabel = "📋 10 أسئلة",
                    ctaLabel = "إنشاء / إدخال كود التحدي 🤝",
                    testTagName = "friend_challenge_button",
                    onClick = { showFriendDialog = true }
                )
            }

            // Practice Mode
            item(span = { GridItemSpan(2) }) {
                GameModeCard(
                    title = "وضع التدريب الهادئ (بلا مؤقت)",
                    description = "تدرّب وتعلّم بهدوء مع الشروحات الفورية والتلميحات دون أي ضغط زمني.",
                    iconEmoji = "🧘",
                    accentStart = Color(0xFF4F46E5),
                    accentEnd = Color(0xFF6366F1),
                    badgeText = "بلا مؤقت",
                    difficultyLabel = "🟢 مريح",
                    questionCountLabel = "📋 10 أسئلة",
                    ctaLabel = "ابدأ التدريب الهادئ 🧘",
                    testTagName = "practice_quiz_button",
                    onClick = onStartPracticeQuiz
                )
            }

            // Mistakes Review & Favorites (only shown when > 0)
            if (mistakesCount > 0) {
                item(span = { GridItemSpan(2) }) {
                    GameModeCard(
                        title = "مراجعة وتصحيح الأخطاء",
                        description = "تدرّب على الأسئلة التي أخطأت فيها سابقاً لتثبيت المعلومة وإزالتها من قائمة الأخطاء.",
                        iconEmoji = "🎯",
                        accentStart = Color(0xFF0F766E),
                        accentEnd = CyberCyan,
                        badgeText = "$mistakesCount أسئلة تنتظرك",
                        ctaLabel = "راجع أخطاءك الآن 🎯",
                        testTagName = "mistakes_review_button",
                        onClick = onStartMistakesReview
                    )
                }
            }

            if (favoritesCount > 0) {
                item(span = { GridItemSpan(2) }) {
                    GameModeCard(
                        title = "الأسئلة المفضلة المحفوظة",
                        description = "استعرض وتدرّب على الأسئلة المميزة التي حفظتها بعلامة المفضلة.",
                        iconEmoji = "⭐",
                        accentStart = Color(0xFFB45309),
                        accentEnd = GoldYellow,
                        badgeText = "$favoritesCount سؤال محفوظ",
                        ctaLabel = "ابدأ مراجعة المفضلة ⭐",
                        testTagName = "favorites_review_button",
                        onClick = onStartFavoritesQuiz
                    )
                }
            }

            // 5. Upgraded Neural Intelligence Profile + Brain Evolution Map + Intelligence Signature (Screenshot 2 FIXED!)
            item(span = { GridItemSpan(2) }) {
                CognitiveRadarMatrix(
                    userProfile = profile,
                    historyList = historyList,
                    mistakesCount = mistakesCount,
                    onStartRecommendedCategory = { cat -> onStartQuiz(cat, false) }
                )
            }

            // 6. 9 Uniform Category Game Cards
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "اختر مجال التحدي 📚",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
            }

            items(categories) { cat ->
                CategoryGameCard(
                    category = cat,
                    questionCount = categoryCounts[cat] ?: 0,
                    bestScoreForCategory = bestScoreByCategory[cat.titleAr],
                    onClick = { onStartQuiz(cat, false) }
                )
            }
        }
    }
}
