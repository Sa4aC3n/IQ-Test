package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.UserProfileEntity
import com.example.ui.theme.LocalThemeGradient
import kotlin.math.cos
import kotlin.math.sin

data class CognitiveDimension(
    val titleAr: String,
    val iconEmoji: String,
    val scoreRatio: Float, // 0.0 to 1.0
    val scorePercent: Int
)

/**
 * رادار الذكاء العصبي الخماسي التفاعلي (Neural Cognitive Radar).
 * يحسب ويعرض القوى الإدراكية الخمس للمستخدم استناداً إلى بياناته الحقيقية في قاعدة البيانات:
 * 1. سرعة الاسترجاع
 * 2. الذاكرة العاملة
 * 3. المرونة الذهنية
 * 4. الدقة والاستنتاج
 * 5. الثبات والتركيز
 */
@Composable
fun CognitiveRadarMatrix(
    userProfile: UserProfileEntity?,
    mistakesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val profile = userProfile ?: UserProfileEntity(
        name = "البطل الذكي",
        birthYear = 2012,
        birthMonth = 1,
        birthDay = 1,
        calculatedAge = 12,
        ageGroup = 3
    )

    // حساب المعايير الخمسة من قاعدة البيانات الحقيقية
    val accuracyRatio = if (profile.totalQuestionsAnswered > 0) {
        (profile.correctAnswersCount.toFloat() / profile.totalQuestionsAnswered.toFloat()).coerceIn(0.2f, 1f)
    } else 0.5f

    val speedRatio = when {
        profile.bestScore >= 180 -> 0.95f
        profile.bestScore >= 120 -> 0.85f
        profile.bestScore >= 60 -> 0.70f
        profile.quizzesCompleted > 0 -> 0.60f
        else -> 0.45f
    }

    val memoryRatio = if (profile.quizzesCompleted > 0) {
        val base = 0.5f + (profile.quizzesCompleted.coerceAtMost(20) * 0.02f)
        (base - (mistakesCount.coerceAtMost(10) * 0.02f)).coerceIn(0.35f, 0.95f)
    } else 0.50f

    val agilityRatio = ((profile.quizzesCompleted.toFloat() / 15f).coerceIn(0.35f, 0.95f))

    val focusRatio = ((profile.currentStreakDays.toFloat() / 7f).coerceIn(0.40f, 0.98f))

    val dimensions = remember(accuracyRatio, speedRatio, memoryRatio, agilityRatio, focusRatio) {
        listOf(
            CognitiveDimension("سرعة الاسترجاع", "⚡", speedRatio, (speedRatio * 100).toInt()),
            CognitiveDimension("الذاكرة العاملة", "🧩", memoryRatio, (memoryRatio * 100).toInt()),
            CognitiveDimension("المرونة والبديهة", "🔄", agilityRatio, (agilityRatio * 100).toInt()),
            CognitiveDimension("الدقة والمنطق", "🎯", accuracyRatio, (accuracyRatio * 100).toInt()),
            CognitiveDimension("الثبات والتركيز", "🔥", focusRatio, (focusRatio * 100).toInt())
        )
    }

    // حساب مؤشر القوة الذهنية BPI (Brain Power Index)
    val avgScore = dimensions.map { it.scoreRatio }.average().toFloat()
    val brainPowerIndex = 85 + (avgScore * 40).toInt()

    val (bpiRankTitle, bpiRankEmoji) = when {
        brainPowerIndex >= 120 -> "عبقري استرجاع فائق" to "🚀"
        brainPowerIndex >= 110 -> "مفكر تحليلي متقدم" to "🧠"
        brainPowerIndex >= 100 -> "عقل متوقد ونشط" to "💡"
        else -> "طاقة ذهنية صاعدة" to "🌱"
    }

    val gradientColors = LocalThemeGradient.current

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    gradientColors.first().copy(alpha = 0.4f),
                    gradientColors.last().copy(alpha = 0.15f)
                )
            )
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            SubtleGeometricOrnament(
                modifier = Modifier.matchParentSize(),
                tint = gradientColors.first(),
                alpha = 0.05f
            )

            Column(modifier = Modifier.padding(20.dp)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "مصفوفة الذكاء العصبي 5D", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(text = bpiRankEmoji, fontSize = 20.sp)
                        }
                        Text(
                            text = "مؤشر تدريب تحفيزي للأداء داخل التطبيق (ليس قياسًا طبيًا لـ IQ)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // BPI Quotient Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        gradientColors.first().copy(alpha = 0.2f),
                                        gradientColors.last().copy(alpha = 0.2f)
                                    )
                                )
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "$brainPowerIndex BPI",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = gradientColors.first()
                            )
                            Text(
                                text = bpiRankTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // The 5-Axis Radar Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val primaryColor = gradientColors.first()
                    val secondaryColor = gradientColors.last()

                    Canvas(
                        modifier = Modifier
                            .size(170.dp)
                    ) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension / 2f * 0.85f
                        val numAxes = 5

                        // 1. رسم الشباك الخماسية المتحدة المركز (Concentric Web Grid)
                        val gridSteps = listOf(0.25f, 0.50f, 0.75f, 1.0f)
                        gridSteps.forEach { step ->
                            val gridPath = Path()
                            val r = maxRadius * step
                            for (i in 0 until numAxes) {
                                val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                                val x = center.x + (r * cos(angle)).toFloat()
                                val y = center.y + (r * sin(angle)).toFloat()
                                if (i == 0) gridPath.moveTo(x, y) else gridPath.lineTo(x, y)
                            }
                            gridPath.close()
                            drawPath(
                                path = gridPath,
                                color = primaryColor.copy(alpha = 0.12f),
                                style = Stroke(width = 1.dp.toPx())
                            )
                        }

                        // 2. رسم المحاور الشعاعية الـ 5
                        for (i in 0 until numAxes) {
                            val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                            val x = center.x + (maxRadius * cos(angle)).toFloat()
                            val y = center.y + (maxRadius * sin(angle)).toFloat()
                            drawLine(
                                color = primaryColor.copy(alpha = 0.15f),
                                start = center,
                                end = Offset(x, y),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        // 3. مضلع الذكاء العصبي للمستخدم (User Radar Polygon)
                        val userPath = Path()
                        val nodePoints = mutableListOf<Offset>()

                        for (i in 0 until numAxes) {
                            val ratio = dimensions[i].scoreRatio
                            val r = maxRadius * ratio
                            val angle = (i * 2 * Math.PI / numAxes) - (Math.PI / 2)
                            val x = center.x + (r * cos(angle)).toFloat()
                            val y = center.y + (r * sin(angle)).toFloat()
                            nodePoints.add(Offset(x, y))
                            if (i == 0) userPath.moveTo(x, y) else userPath.lineTo(x, y)
                        }
                        userPath.close()

                        // تعبئة داخلية مشعة بتدرج لوني فخم
                        drawPath(
                            path = userPath,
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = 0.40f),
                                    secondaryColor.copy(alpha = 0.15f)
                                ),
                                center = center,
                                radius = maxRadius
                            ),
                            style = Fill
                        )

                        // إطار مضلع الذكاء
                        drawPath(
                            path = userPath,
                            brush = Brush.linearGradient(listOf(primaryColor, secondaryColor)),
                            style = Stroke(width = 2.5.dp.toPx())
                        )

                        // نقاط العقد المشعة (Glowing Nodes)
                        nodePoints.forEach { pt ->
                            drawCircle(
                                color = primaryColor,
                                radius = 4.dp.toPx(),
                                center = pt
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 2.dp.toPx(),
                                center = pt
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Breakdown Pills (العناصر الخمسة ونسبها الحية)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dimensions.take(3).forEach { dim ->
                        DimensionPill(dim, modifier = Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    dimensions.drop(3).forEach { dim ->
                        DimensionPill(dim, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun DimensionPill(
    dim: CognitiveDimension,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = dim.iconEmoji, fontSize = 12.sp)
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = dim.titleAr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Text(
                text = "${dim.scorePercent}٪",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}
