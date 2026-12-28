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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.data.repository.AppRepository
import com.example.domain.model.AgeGroupTier
import com.example.domain.model.QuizCategory
import com.example.ui.ScreenDestination
import com.example.ui.components.CognitiveRadarMatrix
import com.example.ui.components.StatBadge
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.AppIcons
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.GoldYellowContainerDark
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.SuccessGreen

@Composable
fun HomeScreen(
    userProfile: UserProfileEntity?,
    isDailyChallengeCompleted: Boolean = false,
    mistakesCount: Int = 0,
    favoritesCount: Int = 0,
    hasSavedSession: Boolean = false,
    lastQuiz: QuizHistoryEntity? = null,
    categoryCounts: Map<QuizCategory, Int> = emptyMap(),
    currentScreen: ScreenDestination,
    onStartQuiz: (category: QuizCategory, isDaily: Boolean) -> Unit,
    onStartPracticeQuiz: () -> Unit = {},
    onStartBlitzQuiz: () -> Unit = {},
    onStartMistakesReview: () -> Unit = {},
    onStartFavoritesQuiz: () -> Unit = {},
    onResumeSavedQuiz: () -> Unit = {},
    onDiscardSavedSession: () -> Unit = {},
    onNavigateTab: (ScreenDestination) -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val profile = userProfile ?: UserProfileEntity(
        name = "البطل الذكي",
        birthYear = 2012,
        birthMonth = 1,
        birthDay = 1,
        calculatedAge = 12,
        ageGroup = 3
    )

    val ageTier = remember(profile.calculatedAge) {
        AgeGroupTier.fromAge(profile.calculatedAge)
    }

    val todayStr = remember { AppRepository.getTodayDateString() }
    val isDailyCompletedToday = isDailyChallengeCompleted || (profile.lastDailyChallengeDate == todayStr)

    val (_, maxPts, levelFraction) = remember(profile.totalPoints) {
        AppRepository.getLevelProgress(profile.totalPoints)
    }

    val (levelTitle, _) = remember(profile.userLevel) {
        AppRepository.getUserLevelTitle(profile.userLevel)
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

    val warmBannerBg = if (isDark) GoldYellowContainerDark else Color(0xFFFEF3C7)
    val warmBannerTitle = if (isDark) Color(0xFFFDE68A) else Color(0xFF92400E)
    val warmBannerBody = if (isDark) Color(0xFFFCD34D) else Color(0xFFB45309)
    val dailyCardBg = when {
        isDailyCompletedToday -> MaterialTheme.colorScheme.surface
        isDark -> GoldYellowContainerDark.copy(alpha = 0.65f)
        else -> Color(0xFFFFFBEB)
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
                    icon = { Icon(AppIcons.MilitaryTech, contentDescription = "المكافآت") },
                    label = { Text("المكافآت") },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav_rewards")
                )
                NavigationBarItem(
                    selected = currentScreen is ScreenDestination.History,
                    onClick = { onNavigateTab(ScreenDestination.History) },
                    icon = { Icon(AppIcons.History, contentDescription = "الإحصائيات") },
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
                bottom = innerPadding.calculateBottomPadding() + 16.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Header Profile Card
            item(span = { GridItemSpan(2) }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SubtleGeometricOrnament(
                            modifier = Modifier.matchParentSize(),
                            tint = MaterialTheme.colorScheme.primary,
                            alpha = 0.05f
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Avatar with Age Group emoji
                                Box(
                                    modifier = Modifier
                                        .size(54.dp)
                                        .clip(CircleShape)
                                        .background(Color(ageTier.badgeColor).copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = ageTier.iconEmoji, fontSize = 28.sp)
                                }

                                Spacer(modifier = Modifier.size(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "مرحباً، ${profile.name} 👋",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${profile.calculatedAge} سنة • ",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = ageTier.titleAr,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color(ageTier.badgeColor)
                                        )
                                    }
                                }

                                // Streak Pill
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
                                        Spacer(modifier = Modifier.size(4.dp))
                                        Text(
                                            text = "${profile.currentStreakDays} يوم",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Level & XP Bar
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = levelTitle,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "${profile.totalPoints} / $maxPts نقطة",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            LinearProgressIndicator(
                                progress = { levelFraction },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            // Stats Summary Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StatBadge(
                                    icon = "⭐",
                                    title = "النقاط",
                                    value = "${profile.totalPoints}",
                                    backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                StatBadge(
                                    icon = "🎮",
                                    title = "الاختبارات",
                                    value = "${profile.quizzesCompleted}",
                                    backgroundColor = statBlueBg,
                                    contentColor = statBlueFg,
                                    modifier = Modifier.weight(1f)
                                )
                                StatBadge(
                                    icon = "🏆",
                                    title = "أعلى رقم",
                                    value = "${profile.bestScore}",
                                    backgroundColor = statGoldBg,
                                    contentColor = statGoldFg,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Last Quiz Quick Summary Pill
                            if (lastQuiz != null) {
                                Spacer(modifier = Modifier.height(12.dp))
                                val lastPct = if (lastQuiz.totalQuestions > 0) {
                                    (lastQuiz.correctCount * 100) / lastQuiz.totalQuestions
                                } else 0
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "آخر اختبار: ${lastQuiz.categoryIcon} ${lastQuiz.categoryName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${lastQuiz.correctCount}/${lastQuiz.totalQuestions} ($lastPct٪)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Resume Interrupted Quiz Banner
            if (hasSavedSession) {
                item(span = { GridItemSpan(2) }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "⏯️", fontSize = 26.sp)
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "لديك اختبار غير مكتمل",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "استكمل من حيث توقفت دون فقدان تقدمك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = onDiscardSavedSession,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text("تجاهل", style = MaterialTheme.typography.labelMedium)
                                }
                                Button(
                                    onClick = onResumeSavedQuiz,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("resume_saved_quiz_button")
                                ) {
                                    Text("استكمال", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Futuristic 5D Cognitive Radar Matrix
            item(span = { GridItemSpan(2) }) {
                CognitiveRadarMatrix(
                    userProfile = profile,
                    mistakesCount = mistakesCount
                )
            }

            // Daily Challenge Card & Encouragement Section
            item(span = { GridItemSpan(2) }) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isDailyCompletedToday) {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = warmBannerBg),
                            border = BorderStroke(1.dp, GoldYellow.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = "💡", fontSize = 24.sp)
                                Spacer(modifier = Modifier.size(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "رسالة تشجيعية: تحدي اليوم بانتظارك!",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = warmBannerTitle
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "لم تكمل تحديك اليومي بعد! حافظ على سلسلة انتصاراتك (${profile.currentStreakDays} أيام 🔥) واكسب 100 نقطة إضافية الآن.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = warmBannerBody
                                    )
                                }
                            }
                        }
                    }

                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = dailyCardBg),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(enabled = !isDailyCompletedToday) {
                                onStartQuiz(QuizCategory.COMPREHENSIVE, true)
                            }
                            .testTag("daily_challenge_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDailyCompletedToday) SuccessGreen.copy(alpha = 0.2f)
                                        else GoldYellow.copy(alpha = 0.25f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isDailyCompletedToday) "✅" else "🎯",
                                    fontSize = 24.sp
                                )
                            }

                            Spacer(modifier = Modifier.size(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "التحدي اليومي",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(GoldYellow.copy(alpha = 0.22f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "+100 إضافية",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = warmBannerBody
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (isDailyCompletedToday) "أحسنت! أكملت تحدي اليوم، عُد غداً للمزيد 🔥"
                                    else "١٠ أسئلة ذكية مخصصة لعمرك لاختبار سرعة بديهتك",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.size(8.dp))

                            if (!isDailyCompletedToday) {
                                Button(
                                    onClick = { onStartQuiz(QuizCategory.COMPREHENSIVE, true) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFD97706),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Text("ابدأ", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Quick Play Mixed Quiz Banner
            item(span = { GridItemSpan(2) }) {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onStartQuiz(QuizCategory.COMPREHENSIVE, false) }
                        .testTag("mixed_quiz_button")
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "✨", fontSize = 24.sp)
                        }

                        Spacer(modifier = Modifier.size(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "اختبار شامل ومختلط",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "مزيج متكامل من جميع العلوم والذكاء",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }

            // Practice Mode (Untimed Calm Training) Card
            item(span = { GridItemSpan(2) }) {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onStartPracticeQuiz() }
                        .testTag("practice_quiz_button")
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "🧘", fontSize = 22.sp)
                        }
                        Spacer(modifier = Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "وضع التدريب الهادئ (بلا مؤقت)",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "تعلّم وتدرّب بهدوء مع الشروحات الفورية دون ضغط الوقت",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Futuristic Blitz Neural Challenge Card
            item(span = { GridItemSpan(2) }) {
                val gradientColors = LocalThemeGradient.current
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFF59E0B), gradientColors.first())
                        )
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { onStartBlitzQuiz() }
                        .testTag("blitz_quiz_button")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SubtleGeometricOrnament(
                            modifier = Modifier.matchParentSize(),
                            tint = Color(0xFFF59E0B),
                            alpha = 0.05f
                        )
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(warmBannerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "⚡", fontSize = 26.sp)
                            }

                            Spacer(modifier = Modifier.size(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "ومضات الاسترجاع الفائق",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(warmBannerBg)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "سرعة قصوى ٧ث",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = warmBannerBody
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "تحدي عصبي متقدم: استرجع الإجابة الصحيحة في أقل من ٧ ثوانٍ لتشغيل البديهة الخاطفة!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.size(8.dp))

                            Button(
                                onClick = onStartBlitzQuiz,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFFD97706),
                                    contentColor = Color.White
                                )
                            ) {
                                Text("انطلق ⚡", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // Smart Mistakes Review Banner
            if (mistakesCount > 0) {
                item(span = { GridItemSpan(2) }) {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onStartMistakesReview() }
                            .testTag("mistakes_review_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "🎯", fontSize = 22.sp)
                            }

                            Spacer(modifier = Modifier.size(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "مراجعة وتصحيح الأخطاء",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.tertiary)
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = "$mistakesCount أسئلة",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onTertiary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "تدرّب على الأسئلة التي أخطأت فيها سابقاً لتثبيت المعرفة والتفوق",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }

                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Favorites Review Banner
            if (favoritesCount > 0) {
                item(span = { GridItemSpan(2) }) {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, GoldYellow.copy(alpha = 0.5f)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onStartFavoritesQuiz() }
                            .testTag("favorites_review_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(warmBannerBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "⭐", fontSize = 20.sp)
                            }
                            Spacer(modifier = Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "الأسئلة المفضلة ($favoritesCount)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "راجع الأسئلة التي حفظتها في أي وقت",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = GoldYellow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                }
            }

            // Category Section Title
            item(span = { GridItemSpan(2) }) {
                Text(
                    text = "اختر مجال التحدي 📚",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                )
            }

            // 9 Category Grid Items
            items(categories) { cat ->
                val countForCategory = categoryCounts[cat] ?: 0
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onStartQuiz(cat, false) }
                        .testTag("category_${cat.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(cat.lightColor).copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = cat.iconEmoji, fontSize = 24.sp)
                            }
                            if (countForCategory > 0) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "$countForCategory سؤال",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Text(
                            text = cat.titleAr,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Text(
                            text = cat.descriptionAr,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}
