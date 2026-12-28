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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AchievementEntity
import com.example.data.local.HallOfFameEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.LeagueTier
import com.example.ui.ScreenDestination
import com.example.ui.components.CognitivePassportCard
import com.example.ui.theme.AppIcons
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.SuccessGreen

@Composable
fun RewardsScreen(
    userProfile: UserProfileEntity?,
    achievements: List<AchievementEntity>,
    hallOfFame: List<HallOfFameEntity> = emptyList(),
    currentScreen: ScreenDestination,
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

    val effectiveXp = maxOf(profile.xp, profile.totalPoints)
    val levelStatus = remember(effectiveXp, profile.correctAnswersCount, profile.totalQuestionsAnswered, profile.quizzesCompleted) {
        ProgressionEngine.computeLevelStatus(
            xp = effectiveXp,
            totalCorrect = profile.correctAnswersCount,
            totalAnswered = profile.totalQuestionsAnswered,
            quizzesCompleted = profile.quizzesCompleted
        )
    }
    val currentLeague = remember(effectiveXp, profile.correctAnswersCount, profile.totalQuestionsAnswered) {
        ProgressionEngine.computeLeague(
            xp = effectiveXp,
            totalCorrect = profile.correctAnswersCount,
            totalAnswered = profile.totalQuestionsAnswered
        )
    }

    var selectedSection by remember { mutableIntStateOf(0) } // 0 = Achievements & Levels, 1 = Leagues, 2 = Hall of Fame
    var timeFilter by remember { mutableIntStateOf(3) } // 0 = Daily, 1 = Weekly, 2 = Monthly, 3 = All-Time

    val filteredHallOfFame = remember(hallOfFame, timeFilter) {
        val now = System.currentTimeMillis()
        val cutoff = when (timeFilter) {
            0 -> now - 24L * 3600L * 1000L
            1 -> now - 7L * 24L * 3600L * 1000L
            2 -> now - 30L * 24L * 3600L * 1000L
            else -> 0L
        }
        hallOfFame.filter { it.timestamp >= cutoff }
    }

    val unlockedCount = achievements.count { it.isUnlocked }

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
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 18.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Futuristic Cognitive Passport
            item {
                CognitivePassportCard(userProfile = profile)
            }

            // Arena Section Tabs: Achievements / Leagues / Hall of Fame
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            "🏅 الإنجازات" to 0,
                            "👑 الدوريات" to 1,
                            "🏆 قاعة الأبطال" to 2
                        )
                        tabs.forEach { (label, idx) ->
                            val active = selectedSection == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                    .clickable { selectedSection = idx }
                                    .padding(vertical = 10.dp)
                                    .testTag("arena_tab_$idx"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            when (selectedSection) {
                0 -> {
                    // 10-Level Progression & Accuracy Gate Card
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "مستوى ${levelStatus.current.level}: ${levelStatus.current.nameAr}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = levelStatus.current.subtitleAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(52.dp)
                                            .clip(CircleShape)
                                            .background(Color(levelStatus.current.colorHex).copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = levelStatus.current.iconEmoji, fontSize = 26.sp)
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { levelStatus.xpProgressFraction },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(levelStatus.current.colorHex),
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )

                                levelStatus.next?.let { nextSpec ->
                                    Text(
                                        text = "شروط الترقية إلى «${nextSpec.nameAr}» (${nextSpec.iconEmoji}):",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${if (levelStatus.meetsNextXp) "✅" else "⏳"} الخبرة: ${levelStatus.currentXp} / ${nextSpec.requiredXp} XP",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (levelStatus.meetsNextXp) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${if (levelStatus.meetsNextAccuracy) "✅" else "⏳"} الحد الأدنى للدقة: ${levelStatus.currentAccuracyPct}٪ / ${nextSpec.minAccuracyPct}٪",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (levelStatus.meetsNextAccuracy) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "${if (levelStatus.meetsNextQuizzes) "✅" else "⏳"} الاختبارات المكتملة: ${levelStatus.currentQuizzes} / ${nextSpec.minQuizzes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (levelStatus.meetsNextQuizzes) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } ?: Text(
                                    text = "👑 وصلت إلى القمة العليا: سيد العقول (المستوى ١٠)!",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = GoldYellow
                                )
                            }
                        }
                    }

                    // Achievements Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "أوسمة الإنجاز والندرة 🎖️",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "المفتوح: $unlockedCount / ${achievements.size}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    items(achievements) { badge ->
                        val rarity = ProgressionEngine.achievementRarity(badge.id)
                        val rarityColor = Color(rarity.colorHex)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (badge.isUnlocked) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (badge.isUnlocked) rarityColor.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            ),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (badge.isUnlocked) 2.dp else 0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (badge.isUnlocked) rarityColor.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = if (badge.isUnlocked) badge.iconEmoji else "🔒", fontSize = 24.sp)
                                }

                                Spacer(modifier = Modifier.size(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = badge.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = if (badge.isUnlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(rarityColor.copy(alpha = if (isDark) 0.28f else 0.14f))
                                                .padding(horizontal = 6.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = rarity.titleAr,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isDark) Color.White else rarityColor,
                                                fontSize = 10.sp
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = badge.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Spacer(modifier = Modifier.size(8.dp))

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(
                                            if (badge.isUnlocked) SuccessGreen.copy(alpha = 0.16f)
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                        )
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "+${badge.pointsReward} XP",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (badge.isUnlocked) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // 6 Competitive Leagues Tab
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.5.dp, Color(currentLeague.colorHex).copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = currentLeague.iconEmoji, fontSize = 36.sp)
                                    Spacer(modifier = Modifier.size(12.dp))
                                    Column {
                                        Text(
                                            text = "دوريك الحالي: ${currentLeague.titleAr}",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = currentLeague.rewardDescAr,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                currentLeague.nextLeague()?.let { nextL ->
                                    Text(
                                        text = "الصعود إلى ${nextL.titleAr} ${nextL.iconEmoji}: يتطلب ${nextL.minXp} XP ودقة ${nextL.minAccuracyPct}٪+",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    items(LeagueTier.entries) { tier ->
                        val isCurrent = tier == currentLeague
                        val isReached = tier.ordinal <= currentLeague.ordinal
                        val accent = Color(tier.colorHex)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = if (isCurrent) accent.copy(alpha = if (isDark) 0.24f else 0.12f)
                                else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(if (isCurrent) 2.dp else 1.dp, accent.copy(alpha = if (isCurrent) 0.8f else 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(text = tier.iconEmoji, fontSize = 28.sp)
                                Spacer(modifier = Modifier.size(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tier.titleAr + if (isCurrent) " (أنت هنا)" else "",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "الشرط: ${tier.minXp} XP • دقة ${tier.minAccuracyPct}٪+ • ${tier.rewardDescAr}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = if (isReached) "✅" else "🔒",
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                }

                else -> {
                    // Hall of Fame & Local Verified Leaderboard
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "🏛️ قاعة أبطال العقول — الترتيب الموثّق",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "يعرض أعلى أرقامك التاريخية ونتائج تحديات الأصدقاء الموثقة محلياً على جهازك (لا توجد حسابات وهمية أو ترتيب عالمي زائف).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // Daily / Weekly / Monthly / All-Time Filter Chips
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf("يومي" to 0, "أسبوعي" to 1, "شهري" to 2, "إجمالي" to 3).forEach { (lbl, idx) ->
                                val active = timeFilter == idx
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                                        .clickable { timeFilter = idx }
                                        .padding(vertical = 8.dp)
                                        .testTag("leaderboard_filter_$idx"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = lbl,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (filteredHallOfFame.isEmpty()) {
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = "🏛️", fontSize = 40.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = "لا توجد أرقام مسجلة في هذه الفترة بعد",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                    Text(
                                        text = "أكمل اختباراً لتخليد رقمك القياسي في قاعة أبطال العقول!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        itemsIndexed(filteredHallOfFame) { rankIdx, entry ->
                            val rankBadge = when (rankIdx) {
                                0 -> "🥇"
                                1 -> "🥈"
                                2 -> "🥉"
                                else -> "#${rankIdx + 1}"
                            }
                            val entryLeague = LeagueTier.fromId(entry.leagueId)
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = if (rankIdx == 0) BorderStroke(1.5.dp, GoldYellow.copy(alpha = 0.7f)) else null,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = rankBadge,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                                        )
                                    }
                                    Spacer(modifier = Modifier.size(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${entry.playerName} ${if (entry.isFriendRecord) "(صديق 🤝)" else ""}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${entry.modeLabel} • دقة ${entry.accuracyPercent}٪ • ${entryLeague.iconEmoji} م${entry.levelReached}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(GoldYellow.copy(alpha = 0.2f))
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = "${entry.score} ⭐",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                            color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
