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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import com.example.domain.model.QuizEvaluation
import com.example.ui.QuizSessionState
import com.example.ui.components.StatBadge
import com.example.ui.components.SubtleGeometricOrnament
import com.example.ui.theme.AppIcons
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedContainer
import com.example.ui.theme.ErrorRedContainerDark
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenContainer
import com.example.ui.theme.SuccessGreenContainerDark

@Composable
fun ResultScreen(
    quizState: QuizSessionState,
    remainingMistakesCount: Int = 0,
    onPlayAgain: () -> Unit,
    onGoHome: () -> Unit
) {
    val context = LocalContext.current
    val isDark = LocalIsDarkTheme.current
    val totalQuestions = quizState.questions.size
    val correctCount = quizState.results.count { it.isCorrect }
    val wrongCount = (totalQuestions - correctCount).coerceAtLeast(0)
    val totalPoints = quizState.totalScoreAccumulated
    val totalSpeedBonus = quizState.results.sumOf { it.speedBonus }
    val totalTimeSeconds = quizState.results.sumOf { it.timeSpentSeconds }

    val evaluation = quizState.evaluation ?: QuizEvaluation.calculate(correctCount, totalQuestions)
    var showReviewList by remember { mutableStateOf(false) }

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
        Spacer(modifier = Modifier.height(16.dp))

        // Evaluation Emoji Badge
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            GoldYellow.copy(alpha = 0.35f),
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            Color.Transparent
                        )
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(text = evaluation.ratingEmoji, fontSize = 48.sp)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = evaluation.ratingTitle,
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
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Score Card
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
                    text = "النقاط المكتسبة في هذا التحدي",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "+$totalPoints",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 38.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = "⭐", fontSize = 28.sp)
                }

                if (totalSpeedBonus > 0) {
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

                Spacer(modifier = Modifier.height(18.dp))

                // Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatBadge(
                        icon = "🎯",
                        title = "نسبة الدقة",
                        value = "${evaluation.percentage}٪",
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        icon = "✅",
                        title = "صحيح / خطأ",
                        value = "$correctCount / $wrongCount",
                        backgroundColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.5f),
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    StatBadge(
                        icon = "⏱️",
                        title = "الوقت",
                        value = "$totalTimeSeconds ث",
                        backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Cognitive Speed & Rapid Retrieval Meter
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
                        Text(text = "⚡", fontSize = 26.sp)
                        Spacer(modifier = Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مؤشر سرعة استرجاع البيانات والبديهة",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                            val avgSecStr = if (quizState.averageResponseTimeSeconds > 0f) {
                                String.format(java.util.Locale.US, "%.1f", quizState.averageResponseTimeSeconds)
                            } else {
                                "0.0"
                            }
                            Text(
                                text = "معدل سرعة الاستجابة: $avgSecStr ثانية لكل سؤال • ${quizState.rapidRetrievalCount} استرجاع فائق 🚀",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Per-Category Performance Analysis
        if (categoryBreakdown.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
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

        // Expandable Full Q&A Review Card
        if (quizState.results.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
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
                                        text = if (res.isCorrect) "✅ إجابتك: $selectedLabel"
                                        else "❌ إجابتك: $selectedLabel",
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

        // Smart Local Cognitive AI Coach Card
        quizState.cognitiveCoachAdvice?.let { advice ->
            Spacer(modifier = Modifier.height(16.dp))
            val gradientColors = LocalThemeGradient.current
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.5.dp,
                    Brush.linearGradient(
                        listOf(gradientColors.first(), gradientColors.last())
                    )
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

        // Unlocked Badges (if any)
        if (quizState.unlockedBadgesInThisSession.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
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

        Spacer(modifier = Modifier.height(24.dp))

        // Action Buttons
        val replayLabel = when {
            quizState.isBlitzMode -> "ومضة فائقة جديدة ⚡"
            quizState.isPracticeMode -> "جلسة تدريب جديدة 🧘"
            quizState.isMistakesReview && remainingMistakesCount > 0 -> "مراجعة الأخطاء المتبقية 🎯"
            quizState.isDailyChallenge -> "تدريب شامل إضافي ✨"
            else -> "إعادة التحدي 🔄"
        }

        Button(
            onClick = onPlayAgain,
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

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    val shareText = buildString {
                        append("🧠 حققت نتيجة ${evaluation.percentage}% ($correctCount/$totalQuestions) في تطبيق «اختبر ذكاءك»!\n")
                        append("⭐ النقاط المكتسبة: +$totalPoints نقطة\n")
                        append("🏆 التقييم: ${evaluation.ratingTitle} ${evaluation.ratingEmoji}\n")
                        append("📚 القسم: ${quizState.category.titleAr}")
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
                onClick = onGoHome,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("go_home_button")
            ) {
                Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("الرئيسية", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Honest Non-Clinical Disclaimer
        Text(
            text = "ملاحظة: هذه النتائج مؤشرات تدريبية وتعليمية لقياس سرعة البديهة والتطور داخل التطبيق، وليست تشخيصاً علمياً أو طبياً لمعدل الذكاء (IQ).",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))
    }
}
