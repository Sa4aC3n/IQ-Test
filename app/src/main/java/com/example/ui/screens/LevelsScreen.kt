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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.LevelProgressEntity
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.CampaignLevelSpec
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SuccessGreenContainerDark

@Composable
fun LevelsScreen(
    levelProgressList: List<LevelProgressEntity>,
    onSelectLevel: (levelNumber: Int) -> Unit,
    onLockedLevelClick: (CampaignLevelSpec) -> Unit,
    onBack: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val gradientColors = LocalThemeGradient.current
    val levels = ProgressionEngine.campaignLevels

    val progressByNumber = remember(levelProgressList) {
        levelProgressList.associateBy { it.levelNumber }
    }

    val completedCount = remember(progressByNumber) {
        levels.count { progressByNumber[it.levelNumber]?.isCompleted == true }
    }
    val totalStarsEarned = remember(progressByNumber) {
        levels.sumOf { progressByNumber[it.levelNumber]?.starsEarned ?: 0 }
    }
    val maxStars = levels.size * 3
    val currentActiveLevel = remember(progressByNumber) {
        levels.firstOrNull { spec ->
            val p = progressByNumber[spec.levelNumber]
            val unlocked = (spec.levelNumber == 1) || (p?.isUnlocked == true)
            unlocked && (p?.isCompleted != true)
        }?.levelNumber ?: levels.lastOrNull { spec ->
            (spec.levelNumber == 1) || (progressByNumber[spec.levelNumber]?.isUnlocked == true)
        }?.levelNumber ?: 1
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("levels_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "العودة",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.size(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "رحلة المستويات 🗺️",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.testTag("levels_screen_title")
                    )
                    Text(
                        text = "أكمل كل مستوى لفتح التحدي الأعلى وجمع ٣٠ نجمة",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(innerPadding)
                .navigationBarsPadding()
                .testTag("levels_lazy_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Campaign Overview Progress Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.2.dp,
                        Brush.linearGradient(
                            listOf(
                                gradientColors.first().copy(alpha = 0.5f),
                                gradientColors.last().copy(alpha = 0.25f)
                            )
                        )
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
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
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "التقدم العام في الرحلة",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "أنجزت $completedCount من ${levels.size} مستويات",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(GoldYellow.copy(alpha = 0.2f))
                                        .padding(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = "⭐ $totalStarsEarned / $maxStars",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                                    )
                                }
                            }

                            val progressFrac = (completedCount.toFloat() / levels.size.coerceAtLeast(1).toFloat())
                                .coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { progressFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )

                            val activeSpec = ProgressionEngine.getCampaignLevel(currentActiveLevel)
                            Button(
                                onClick = { onSelectLevel(currentActiveLevel) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("continue_current_level_button")
                            ) {
                                Text(
                                    text = "تابع اللعب — المستوى $currentActiveLevel: ${activeSpec?.titleAr ?: ""}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                            }
                        }
                    }
                }
            }

            // 10 Structured Progressive Level Cards
            items(levels, key = { it.levelNumber }) { spec ->
                val progress = progressByNumber[spec.levelNumber]
                val isUnlocked = (spec.levelNumber == 1) || (progress?.isUnlocked == true)
                val isCompleted = progress?.isCompleted == true
                val isCurrent = isUnlocked && spec.levelNumber == currentActiveLevel
                val stars = progress?.starsEarned ?: 0
                val bestPct = progress?.bestPercentage ?: 0

                LevelCardItem(
                    spec = spec,
                    isUnlocked = isUnlocked,
                    isCompleted = isCompleted,
                    isCurrent = isCurrent,
                    starsEarned = stars,
                    bestPercentage = bestPct,
                    isDark = isDark,
                    onClick = {
                        if (isUnlocked) {
                            onSelectLevel(spec.levelNumber)
                        } else {
                            onLockedLevelClick(spec)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun LevelCardItem(
    spec: CampaignLevelSpec,
    isUnlocked: Boolean,
    isCompleted: Boolean,
    isCurrent: Boolean,
    starsEarned: Int,
    bestPercentage: Int,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(spec.accentColorHex)
    val completedBg = if (isDark) SuccessGreenContainerDark.copy(alpha = 0.35f) else SuccessGreenContainer.copy(alpha = 0.45f)
    val cardBg = when {
        !isUnlocked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        isCurrent -> MaterialTheme.colorScheme.surface
        isCompleted -> completedBg
        else -> MaterialTheme.colorScheme.surface
    }
    val borderColor = when {
        !isUnlocked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        isCurrent -> accent
        isCompleted -> SuccessGreen.copy(alpha = 0.65f)
        else -> accent.copy(alpha = 0.45f)
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (isCurrent) 2.dp else 1.2.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isCurrent) 4.dp else if (isUnlocked) 2.dp else 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isUnlocked) 1f else 0.72f)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("level_card_${spec.levelNumber}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Level Number & Icon Orb
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (isUnlocked) accent.copy(alpha = if (isDark) 0.28f else 0.16f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isUnlocked) {
                        Text(text = spec.iconEmoji, fontSize = 24.sp)
                    } else {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "مقفل",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "المستوى ${spec.levelNumber}: ${spec.titleAr}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (isCompleted) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = "مكتمل",
                                tint = SuccessGreen,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = spec.subtitleAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Status Pill
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            when {
                                !isUnlocked -> MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                isCurrent -> accent
                                isCompleted -> SuccessGreen
                                else -> accent.copy(alpha = 0.2f)
                            }
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = when {
                            !isUnlocked -> "مقفل 🔒"
                            isCurrent -> "الحالي ✨"
                            isCompleted -> "مكتمل ✅"
                            else -> "متاح"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            !isUnlocked -> MaterialTheme.colorScheme.onSurfaceVariant
                            isCurrent || isCompleted -> Color.White
                            else -> accent
                        }
                    )
                }
            }

            // Metadata Row: Question Count, Pass Condition, Stars & Best %
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "📋 ${spec.questionCount} أسئلة",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "• 🎯 اجتياز ${spec.passThresholdPct}٪+",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (bestPercentage > 0) {
                        Text(
                            text = "• 🏆 $bestPercentage٪",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 3-Star Row
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (star in 1..3) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = if (star <= starsEarned) GoldYellow else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Lock Requirement Hint OR Action Bar
            if (!isUnlocked) {
                val prevSpec = ProgressionEngine.getCampaignLevel(spec.levelNumber - 1)
                Text(
                    text = "🔒 أكمل المستوى ${spec.levelNumber - 1} بنسبة ${prevSpec?.passThresholdPct ?: 60}٪ على الأقل لفتح هذا المستوى",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isCompleted) "مكافأة أول إنجاز تم تحصيلها • يمكنك تحسين نجومك"
                        else "🎁 مكافأة أول إنجاز: +${spec.firstClearXpBonus} XP",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = if (isCompleted) SuccessGreen else accent,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Button(
                        onClick = onClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCurrent) accent else MaterialTheme.colorScheme.primaryContainer,
                            contentColor = if (isCurrent) Color.White else MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .testTag("level_start_${spec.levelNumber}")
                    ) {
                        Text(
                            text = if (isCompleted) "إعادة اللعب 🔄" else "ابدأ الآن ▶️",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
