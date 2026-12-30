package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserProfileEntity
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.QuizEvaluation
import com.example.domain.model.QuizGameMode
import com.example.ui.QuizSessionState
import com.example.ui.components.FireworksOverlay
import com.example.ui.components.StatBadge
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.ErrorRedContainerDark
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SuccessGreenContainerDark

@Composable
fun ResultScreen(
    quizState: QuizSessionState,
    userProfile: UserProfileEntity? = null,
    remainingMistakesCount: Int = 0,
    onPlayAgain: () -> Unit,
    onNextLevel: (() -> Unit)? = null,
    onOpenLevelsMap: (() -> Unit)? = null,
    onReviewMistakes: (() -> Unit)? = null,
    onRecordFriendScore: ((friendName: String, code: String, score: Int, accuracyPct: Int) -> Unit)? = null,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val totalQuestions = quizState.questions.size
    val correctCount = quizState.results.count { it.isCorrect }
    val unansweredCount = quizState.results.count { it.selectedIndex < 0 }
    val wrongCount = (quizState.results.count { !it.isCorrect && it.selectedIndex >= 0 }).coerceAtLeast(0)
    val totalPoints = quizState.totalScoreAccumulated
    val totalSpeedBonus = quizState.results.sumOf { it.speedBonus }
    val totalTimeSeconds = quizState.results.sumOf { it.timeSpentSeconds }
    val xpGained = if (quizState.finalXpEarned > 0) quizState.finalXpEarned else quizState.sessionXpAccumulated

    val evaluation = quizState.evaluation ?: QuizEvaluation.calculate(correctCount, totalQuestions)
    val levelOutcome = quizState.levelOutcome
    var showReviewList by remember { mutableStateOf(false) }
    var showFriendCompareDialog by remember { mutableStateOf(false) }
    var friendName by remember { mutableStateOf("") }
    var friendScoreStr by remember { mutableStateOf("") }
    var friendAccStr by remember { mutableStateOf("") }
    var navActionConsumed by remember(
        quizState.activeLevelNumber,
        quizState.categoryStageNumber,
        quizState.isQuizFinished,
        quizState.totalScoreAccumulated
    ) { mutableStateOf(false) }

    val canAdvanceToNextLevel = onNextLevel != null && when {
        levelOutcome != null -> levelOutcome.nextLevelNumber != null && (levelOutcome.passed || levelOutcome.nextLevelIsUnlocked)
        quizState.activeLevelNumber == null && quizState.gameMode == QuizGameMode.STANDARD -> evaluation.percentage >= 60
        else -> false
    }

    val earnedStarsDisplay = levelOutcome?.starsEarned ?: ProgressionEngine.calculateLevelStars(evaluation.percentage, 60)

    val levelStatus = remember(userProfile) {
        val p = userProfile
        ProgressionEngine.computeLevelStatus(
            xp = maxOf(p?.xp ?: 0, p?.totalPoints ?: 0),
            totalCorrect = p?.correctAnswersCount ?: correctCount,
            totalAnswered = p?.totalQuestionsAnswered ?: totalQuestions,
            quizzesCompleted = p?.quizzesCompleted ?: 1
        )
    }

    val shouldCelebrate = (levelOutcome == null || levelOutcome.passed) &&
        (evaluation.percentage >= 75 || quizState.isNewRecord || quizState.bossDefeated || quizState.leveledUpTo != null || levelOutcome?.passed == true)

    val categoryBreakdown = remember(quizState.results) {
        quizState.results
            .groupBy { it.question.category }
            .map { (cat, list) ->
                val ok = list.count { it.isCorrect }
                Triple(cat, ok, list.size)
            }
            .sortedByDescending { it.third }
    }

    val successBg = if (isDark) SuccessGreenContainerDark else SuccessGreenContainer
    val successText = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
    val errorBg = if (isDark) ErrorRedContainerDark else ErrorRedContainer
    val errorText = if (isDark) Color(0xFFFECACA) else Color(0xFF991B1B)

    if (showFriendCompareDialog && onRecordFriendScore != null) {
        AlertDialog(
            onDismissRequest = { showFriendCompareDialog = false },
            title = { Text("🤝 مقارنة وحفظ نتيجة صديقك", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "أدخل نتيجة صديقك لنفس الكود (${quizState.challengeCode}) لإضافتها إلى قاعة الأبطال ومقارنتها بنتيجتك:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = friendName,
                        onValueChange = { friendName = it },
                        label = { Text("اسم الصديق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = friendScoreStr,
                        onValueChange = { friendScoreStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("نقاط الصديق") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = friendAccStr,
                        onValueChange = { friendAccStr = it.filter { ch -> ch.isDigit() } },
                        label = { Text("دقة الصديق (0..100%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val s = friendScoreStr.toIntOrNull() ?: 0
                        val a = friendAccStr.toIntOrNull() ?: 0
                        if (friendName.isNotBlank()) {
                            onRecordFriendScore(friendName, quizState.challengeCode, s, a)
                            Toast.makeText(context, "تم حفظ نتيجة ${friendName.trim()} في قاعة الأبطال 🏆", Toast.LENGTH_SHORT).show()
                        }
                        showFriendCompareDialog = false
                    }
                ) {
                    Text("حفظ ومقارنة")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFriendCompareDialog = false }) {
                    Text("إلغاء")
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // Completed Level / Stage Banner & 3-Star Progression Feedback
            if (levelOutcome != null || quizState.levelTitleAr.isNotBlank()) {
                val lvlTitle = levelOutcome?.let { "المستوى ${it.levelNumber}: ${it.levelTitleAr}" }
                    ?: quizState.levelTitleAr
                val isPassed = levelOutcome?.passed ?: (evaluation.percentage >= 60)

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isPassed) successBg.copy(alpha = 0.72f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    border = BorderStroke(
                        1.4.dp,
                        if (isPassed) SuccessGreen.copy(alpha = 0.7f)
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .testTag("level_outcome_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = lvlTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = if (isPassed) successText else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (star in 1..3) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = if (star <= earnedStarsDisplay) GoldYellow
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                        val statusBannerText = when {
                            levelOutcome != null && levelOutcome.passed && levelOutcome.isFinalLevel ->
                                "👑 تهانينا الأسطورية! أتممت جميع مستويات رحلة الذكاء بنجاح!"
                            levelOutcome != null && levelOutcome.newlyUnlockedNextLevel ->
                                "🔓 رائع! تم فتح المستوى ${levelOutcome.nextLevelNumber}: ${levelOutcome.nextLevelTitleAr}"
                            levelOutcome != null && levelOutcome.passed && levelOutcome.nextLevelNumber != null ->
                                "✅ اجتزت المستوى بنجاح! جاهز للانتقال إلى المستوى ${levelOutcome.nextLevelNumber}"
                            levelOutcome != null && !levelOutcome.passed ->
                                "🔒 تحتاج ${levelOutcome.passThresholdPct}٪ على الأقل لفتح المستوى التالي (حققت ${levelOutcome.percentage}٪)"
                            isPassed ->
                                "✅ أحسنت! جاهز للانتقال إلى المرحلة ${quizState.categoryStageNumber + 1}"
                            else ->
                                "💪 حقّق 60٪ على الأقل للانتقال للمرحلة الأعلى"
                        }
                        Text(
                            text = statusBannerText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isPassed) successText else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (levelOutcome != null && levelOutcome.firstClearBonusXp > 0) {
                            Text(
                                text = "🎁 مكافأة أول إنجاز للمستوى: +${levelOutcome.firstClearBonusXp} XP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                            )
                        }
                    }
                }
            }

            // Victory / Boss / New Record Top Badges
            if (quizState.isBossBattle) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (quizState.bossDefeated) NeonPurple else MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = if (quizState.bossDefeated) "🐉 انتصار أسطوري! هزمت الزعيم (+${quizState.bossVictoryBonusXp} XP)"
                        else "⚔️ مواجهة قوية! حاول مجدداً لهزيمة الزعيم",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (quizState.bossDefeated) Color.White else MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            if (quizState.isNewRecord) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GoldYellow.copy(alpha = 0.25f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                        .testTag("new_record_banner")
                ) {
                    Text(
                        text = "🏆 رقم قياسي شخصي جديد! (السابق: ${quizState.previousBestScore})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (isDark) Color(0xFFFDE68A) else Color(0xFFB45309)
                    )
                }
            }

            quizState.leveledUpTo?.let { newLvl ->
                val spec = ProgressionEngine.getLevelSpec(newLvl)
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(SuccessGreen.copy(alpha = 0.22f))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "🎉 ترقية مستوى! وصلت إلى المستوى $newLvl: ${spec.nameAr} ${spec.iconEmoji}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
                    )
                }
            }

            quizState.promotedToLeague?.let { newLeague ->
                Box(
                    modifier = Modifier
                        .padding(bottom = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "${newLeague.iconEmoji} صعود تنافسي! تأهّلت إلى ${newLeague.titleAr}",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            // Evaluation Emoji Orb
            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                GoldYellow.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(text = if (quizState.bossDefeated) "👑" else evaluation.ratingEmoji, fontSize = 48.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (quizState.bossDefeated) "نصر في معركة العقل!" else evaluation.ratingTitle,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = evaluation.motivationalMessage,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Main Score & XP Card
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "النقاط والخبرة المكتسبة",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "+$totalPoints ⭐",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (xpGained > 0) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessGreen.copy(alpha = 0.18f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "+$xpGained XP ⚡",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                    color = if (isDark) Color(0xFFA7F3D0) else Color(0xFF065F46)
                                )
                            }
                        }
                    }

                    if (totalSpeedBonus > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "منها $totalSpeedBonus نقطة مكافأة سرعة بديهة ⚡",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
                        )
                    }

                    if (quizState.dailyBonusPoints > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🎁 +${quizState.dailyBonusPoints} نقطة مكافأة إكمال التحدي اليومي",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = SuccessGreen
                        )
                    }

                    if (quizState.achievementBonusPoints > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "🏅 +${quizState.achievementBonusPoints} نقطة مكافأة أوسمة جديدة",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }

                    quizState.previousAttemptAccuracyPct?.let { prevPct ->
                        val delta = evaluation.percentage - prevPct
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = when {
                                delta > 0 -> "📈 تحسن بنسبة +$delta٪ مقارنة بآخر محاولة ($prevPct٪)"
                                delta == 0 -> "⚖️ نفس دقة آخر محاولة ($prevPct٪) — ثبات ممتاز"
                                else -> "📊 آخر محاولة كانت $prevPct٪ — استمر بالتدريب للتفوق!"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (delta >= 0) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stats Row 1: Accuracy, Correct, Wrong, Unanswered
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatBadge(
                            icon = "🎯",
                            title = "الدقة",
                            value = "${evaluation.percentage}٪",
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            icon = "✅",
                            title = "صحيح",
                            value = "$correctCount",
                            backgroundColor = successBg.copy(alpha = 0.7f),
                            contentColor = successText,
                            modifier = Modifier.weight(1f)
                        )
                        StatBadge(
                            icon = "❌",
                            title = "خطأ / وقت",
                            value = "$wrongCount / $unansweredCount",
                            backgroundColor = errorBg.copy(alpha = 0.6f),
                            contentColor = errorText,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Level Progress Mini-Bar
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${levelStatus.current.iconEmoji} مستوى ${levelStatus.current.level}: ${levelStatus.current.nameAr}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${levelStatus.currentXp} / ${levelStatus.next?.requiredXp ?: levelStatus.currentXp} XP",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { levelStatus.xpProgressFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surface
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Speed & Rapid Retrieval Box
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "⚡", fontSize = 24.sp)
                            Spacer(modifier = Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "سرعة الاستجابة والبديهة ($totalTimeSeconds ث إجمالاً)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                val avgSecStr = if (quizState.averageResponseTimeSeconds > 0f) {
                                    String.format(java.util.Locale.US, "%.1f", quizState.averageResponseTimeSeconds)
                                } else {
                                    "0.0"
                                }
                                Text(
                                    text = "متوسط الاستجابة: $avgSecStr ث/سؤال • ${quizState.rapidRetrievalCount} استرجاع فائق • أفضل سلسلة: ${quizState.maxAnswerStreak} 🔥",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Friend Seed Challenge Comparison Card
            if (quizState.challengeCode.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "🤝 كود تحدي الأصدقاء: ${quizState.challengeCode}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = "شارك هذا الكود مع صديقك ليلعب نفس الـ $totalQuestions أسئلة بالضبط ثم قارنا النتيجة!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                        if (onRecordFriendScore != null) {
                            OutlinedButton(
                                onClick = { showFriendCompareDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("تسجيل ومقارنة نتيجة صديقك 🏆")
                            }
                        }
                    }
                }
            }

            // Per-Category Performance Breakdown
            if (categoryBreakdown.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "📊 تحليل الأداء حسب التصنيف",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        categoryBreakdown.forEach { (cat, ok, total) ->
                            val frac = if (total > 0) ok.toFloat() / total.toFloat() else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${cat.iconEmoji} ${cat.titleAr}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "$ok / $total (${(frac * 100).toInt()}٪)",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { frac },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = if (frac >= 0.7f) SuccessGreen else MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Expandable Full Q&A Review Accordion
            if (quizState.results.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showReviewList = !showReviewList }
                                .padding(vertical = 4.dp)
                                .testTag("toggle_review_questions"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "📝 مراجعة الأسئلة والإجابات (${quizState.results.size})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = if (showReviewList) AppIcons.ExpandLess else AppIcons.ExpandMore,
                                contentDescription = if (showReviewList) "إخفاء المراجعة" else "عرض المراجعة",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(visible = showReviewList) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                quizState.results.forEachIndexed { idx, res ->
                                    val q = res.question
                                    val selectedLabel = if (res.selectedIndex in q.options.indices) {
                                        q.options[res.selectedIndex]
                                    } else {
                                        "انتهى الوقت دون إجابة"
                                    }
                                    val correctLabel = q.options.getOrElse(q.correctIndex) { "" }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (res.isCorrect) successBg.copy(alpha = 0.55f) else errorBg.copy(alpha = 0.55f))
                                            .padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "${idx + 1}. ${q.questionText}",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (res.isCorrect) "✅ إجابتك: $selectedLabel" else "❌ إجابتك: $selectedLabel",
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (res.isCorrect) successText else errorText
                                        )
                                        if (!res.isCorrect) {
                                            Text(
                                                text = "✔️ الإجابة الصحيحة: $correctLabel",
                                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                color = successText
                                            )
                                        }
                                        if (q.explanation.isNotBlank()) {
                                            HorizontalDivider(
                                                modifier = Modifier.padding(vertical = 4.dp),
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                                            )
                                            Text(
                                                text = "💡 ${q.explanation}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Local Cognitive AI Coach Card
            quizState.cognitiveCoachAdvice?.let { advice ->
                Spacer(modifier = Modifier.height(14.dp))
                val gradientColors = LocalThemeGradient.current
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        1.5.dp,
                        Brush.linearGradient(listOf(gradientColors.first(), gradientColors.last()))
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        SubtleGeometricOrnament(
                            modifier = Modifier.matchParentSize(),
                            tint = gradientColors.first(),
                            alpha = 0.05f
                        )
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(gradientColors.first().copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(text = "🧠", fontSize = 18.sp)
                                }
                                Spacer(modifier = Modifier.size(10.dp))
                                Text(
                                    text = "المحلل الإدراكي الذكي (Cognitive Coach)",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = gradientColors.first()
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = advice,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                lineHeight = 22.sp
                            )
                        }
                    }
                }
            }

            // Unlocked Badges
            if (quizState.unlockedBadgesInThisSession.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = AppIcons.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.size(8.dp))
                            Text(
                                text = "أوسمة وإنجازات تم فتحها! 🎖️",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        quizState.unlockedBadgesInThisSession.forEach { badgeName ->
                            Text(
                                text = "• $badgeName",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Primary Action Buttons
            val replayLabel = when {
                quizState.activeLevelNumber != null -> "إعادة المحاولة 🔄"
                quizState.isBlitzMode -> "ومضة فائقة جديدة ⚡"
                quizState.isBossBattle -> "معركة زعيم جديدة 🐉"
                quizState.isTimeWarpMode -> "جولة تقلّص زمن جديدة ⏳"
                quizState.isPracticeMode -> "جلسة تدريب جديدة 🧘"
                quizState.isMistakesReview && remainingMistakesCount > 0 -> "مراجعة الأخطاء المتبقية 🎯"
                quizState.isDailyChallenge -> "تدريب شامل إضافي ✨"
                else -> "إعادة المحاولة 🔄"
            }

            val nextAction = onNextLevel
            if (canAdvanceToNextLevel && nextAction != null) {
                val nextButtonText = when {
                    levelOutcome?.nextLevelNumber != null ->
                        "انتقل إلى المستوى التالي (المستوى ${levelOutcome.nextLevelNumber})"
                    else ->
                        "انتقل إلى المستوى التالي (المرحلة ${quizState.categoryStageNumber + 1})"
                }
                Button(
                    onClick = {
                        if (!navActionConsumed) {
                            navActionConsumed = true
                            nextAction()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("next_level_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = nextButtonText,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedButton(
                    onClick = {
                        if (!navActionConsumed) {
                            navActionConsumed = true
                            onPlayAgain()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("play_again_button")
                ) {
                    Icon(AppIcons.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(replayLabel, fontWeight = FontWeight.Bold)
                }
            } else {
                Button(
                    onClick = {
                        if (!navActionConsumed) {
                            navActionConsumed = true
                            onPlayAgain()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("play_again_button")
                ) {
                    Icon(AppIcons.Replay, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(replayLabel, fontWeight = FontWeight.Bold)
                }
            }

            if (quizState.activeLevelNumber != null && onOpenLevelsMap != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        if (!navActionConsumed) {
                            navActionConsumed = true
                            onOpenLevelsMap()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("open_levels_map_button")
                ) {
                    Text("🗺️ عرض خريطة المستويات", fontWeight = FontWeight.Bold)
                }
            }

            if (remainingMistakesCount > 0 && !quizState.isMistakesReview && onReviewMistakes != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onReviewMistakes,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("result_review_mistakes_button")
                ) {
                    Text("🎯 مراجعة الأخطاء ($remainingMistakesCount أسئلة)", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val shareText = buildString {
                            append("🧠 حققت نتيجة ${evaluation.percentage}% ($correctCount/$totalQuestions) في تطبيق «اختبر ذكاءك»!\n")
                            append("⭐ النقاط: +$totalPoints | ⚡ الخبرة: +$xpGained XP\n")
                            append("🏆 التقييم: ${evaluation.ratingTitle} ${evaluation.ratingEmoji}\n")
                            if (quizState.challengeCode.isNotBlank()) {
                                append("🤝 كود التحدي المشترك: ${quizState.challengeCode} (جرب نفس الأسئلة!)\n")
                            }
                            append("📚 الوضع: ${quizState.gameMode.titleAr}")
                        }
                        try {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "نتيجتي في اختبر ذكاءك 🧠")
                                putExtra(Intent.EXTRA_TEXT, shareText)
                            }
                            val chooser = Intent.createChooser(intent, "مشاركة النتيجة").apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(chooser)
                        } catch (_: Exception) {
                            Toast.makeText(context, "لا يوجد تطبيق متاح للمشاركة على هذا الجهاز.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("share_result_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("مشاركة النتيجة", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        if (!navActionConsumed) {
                            navActionConsumed = true
                            onGoHome()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("go_home_button")
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("العودة إلى الرئيسية", fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "ملاحظة: هذه النتائج مؤشرات تدريبية وتعليمية لقياس سرعة البديهة والتطور داخل التطبيق، وليست تشخيصاً علمياً أو طبياً لمعدل الذكاء (IQ).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))
        }

        if (shouldCelebrate) {
            FireworksOverlay(burstKey = 1, isGrandCelebration = true)
        }
    }
}
