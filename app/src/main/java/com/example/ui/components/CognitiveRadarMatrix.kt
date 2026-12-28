package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuizHistoryEntity
import com.example.data.local.UserProfileEntity
import com.example.domain.engine.ProgressionEngine
import com.example.domain.model.CognitiveAxisScore
import com.example.domain.model.QuizCategory
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalThemeGradient
import kotlin.math.cos
import kotlin.math.sin

/**
 * Upgraded Neural Intelligence Profile, Brain Evolution Map & Intelligence Signature Card:
 * - Fixes all narrow-screen BPI badge & percentage wrapping glitches (verified for 360dp+ RTL).
 * - Displays 7 real performance axes with sample size & confidence level + non-clinical disclaimer.
 * - Toggles smoothly between 5D/7D Radar and Illuminated Brain Evolution Map.
 * - Shows Intelligence Signature & Local Offline Brain Coach training plan.
 */
@Composable
fun CognitiveRadarMatrix(
    userProfile: UserProfileEntity?,
    historyList: List<QuizHistoryEntity> = emptyList(),
    mistakesCount: Int = 0,
    onStartRecommendedCategory: ((QuizCategory) -> Unit)? = null,
    modifier: Modifier = Modifier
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

    val snapshot = remember(profile, historyList, mistakesCount) {
        ProgressionEngine.buildNeuralProfile(profile, historyList, mistakesCount)
    }
    var viewTab by remember { mutableIntStateOf(0) } // 0 = Radar, 1 = Brain Evolution Map
    val gradientColors = LocalThemeGradient.current

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDark) 4.dp else 2.dp),
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    gradientColors.first().copy(alpha = 0.5f),
                    gradientColors.last().copy(alpha = 0.2f)
                )
            )
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("neural_intelligence_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            SubtleGeometricOrnament(
                modifier = Modifier.matchParentSize(),
                tint = gradientColors.first(),
                alpha = if (isDark) 0.07f else 0.045f
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Fixed Responsive Header Row (Title weight(1f) + Non-collapsing BPI Badge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مصفوفة الذكاء العصبي ${snapshot.rankEmoji}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "عينة: ${snapshot.sampleSizeQuestions} سؤال • ${snapshot.confidenceLabelAr}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Non-collapsing BPI Pill (guaranteed min width & single-line number)
                    Box(
                        modifier = Modifier
                            .widthIn(min = 96.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        gradientColors.first().copy(alpha = if (isDark) 0.35f else 0.16f),
                                        gradientColors.last().copy(alpha = if (isDark) 0.25f else 0.12f)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${snapshot.brainPowerIndex} BPI",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = if (isDark) Color.White else gradientColors.first(),
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = snapshot.rankTitleAr,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 10.sp
                            )
                        }
                    }
                }

                // Mode Switcher: Radar vs Brain Evolution Map
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf("📡 الرادار العصبي" to 0, "🧠 خريطة تطور العقل" to 1).forEach { (label, idx) ->
                        val active = viewTab == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                                .clickable { viewTab = idx }
                                .padding(vertical = 8.dp)
                                .testTag("neural_tab_$idx"),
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

                // Visualization Area
                if (viewTab == 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val primaryColor = gradientColors.first()
                        val secondaryColor = gradientColors.last()
                        val axes = snapshot.axes
                        val numAxes = axes.size

                        Canvas(modifier = Modifier.size(180.dp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension / 2f * 0.86f

                            listOf(0.25f, 0.50f, 0.75f, 1.0f).forEach { step ->
                                val gridPath = Path()
                                val r = maxRadius * step
                                for (i in 0 until numAxes) {
                                    val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                                    val x = center.x + (r * cos(angle)).toFloat()
                                    val y = center.y + (r * sin(angle)).toFloat()
                                    if (i == 0) gridPath.moveTo(x, y) else gridPath.lineTo(x, y)
                                }
                                gridPath.close()
                                drawPath(gridPath, color = primaryColor.copy(alpha = 0.16f), style = Stroke(width = 1.dp.toPx()))
                            }

                            for (i in 0 until numAxes) {
                                val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                                val x = center.x + (maxRadius * cos(angle)).toFloat()
                                val y = center.y + (maxRadius * sin(angle)).toFloat()
                                drawLine(primaryColor.copy(alpha = 0.18f), center, Offset(x, y), strokeWidth = 1.dp.toPx())
                            }

                            val userPath = Path()
                            val nodePoints = mutableListOf<Offset>()
                            for (i in 0 until numAxes) {
                                val r = maxRadius * axes[i].ratio
                                val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                                val pt = Offset(center.x + (r * cos(angle)).toFloat(), center.y + (r * sin(angle)).toFloat())
                                nodePoints.add(pt)
                                if (i == 0) userPath.moveTo(pt.x, pt.y) else userPath.lineTo(pt.x, pt.y)
                            }
                            userPath.close()

                            drawPath(
                                path = userPath,
                                brush = Brush.radialGradient(
                                    colors = listOf(primaryColor.copy(alpha = 0.42f), secondaryColor.copy(alpha = 0.14f)),
                                    center = center,
                                    radius = maxRadius
                                ),
                                style = Fill
                            )
                            drawPath(
                                path = userPath,
                                brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
                                style = Stroke(width = 2.5.dp.toPx())
                            )
                            nodePoints.forEach { pt ->
                                drawCircle(color = primaryColor, radius = 4.2.dp.toPx(), center = pt)
                                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
                            }
                        }
                    }
                } else {
                    BrainEvolutionMapCanvas(axes = snapshot.axes)
                }

                // Clean 2-Column Responsive Axis Breakdown (ZERO wrapping of percentages!)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    snapshot.axes.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { axis ->
                                AxisMetricCard(axis = axis, modifier = Modifier.weight(1f))
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Intelligence Signature & Local Offline Brain Coach Box
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.55f else 0.65f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = snapshot.signatureTitleAr,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = snapshot.signatureSummaryAr,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "🤖 مدرب العقل المحلي: ${snapshot.weeklyTrainingTipAr}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (onStartRecommendedCategory != null) {
                        OutlinedButton(
                            onClick = { onStartRecommendedCategory(snapshot.recommendedCategory) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "تدرّب الآن: ${snapshot.recommendedCategory.iconEmoji} ${snapshot.recommendedCategory.titleAr}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                // Honest Non-Clinical Disclaimer
                Text(
                    text = "مؤشر تدريبي تحفيزي مبني على نتائجك الفعلية داخل التطبيق فقط، ولا يُعد قياساً طبياً أو اختبار IQ سريرياً معتمداً.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun AxisMetricCard(
    axis: CognitiveAxisScore,
    modifier: Modifier = Modifier
) {
    val accent = Color(axis.colorHex)
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${axis.iconEmoji} ${axis.titleAr}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "${axis.percent}٪",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = accent,
                maxLines = 1,
                softWrap = false
            )
        }
        LinearProgressIndicator(
            progress = { axis.ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = accent,
            trackColor = MaterialTheme.colorScheme.surface
        )
    }
}
