package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.QuizHistoryEntity
import com.example.domain.model.CognitiveAxisScore
import com.example.ui.theme.CyberCyan
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GoldYellow
import com.example.ui.theme.LastSecondCrimson
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalReducedMotion
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.SuccessGreen
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-FPS Animated Circular Countdown Timer:
 * - Isolated composable scope so timer ticks only redraw this ring, NOT the whole QuizScreen.
 * - Smoothly interpolates Green/Cyan -> Amber -> Crimson Red.
 * - Activates heartbeat pulse when remainingSeconds <= 3 ("Last Second" adrenaline mode).
 */
@Composable
fun CircularCountdownTimer(
    remainingSeconds: Int,
    totalSeconds: Int,
    isPaused: Boolean = false,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val reducedMotion = LocalReducedMotion.current
    val safeTotal = totalSeconds.coerceAtLeast(1)
    val rawProgress = (remainingSeconds.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
    val isLastSecond = !isPaused && remainingSeconds in 1..3

    val animatedSweep by animateFloatAsState(
        targetValue = rawProgress * 360f,
        animationSpec = tween(durationMillis = if (reducedMotion) 0 else 450, easing = LinearEasing),
        label = "timer_sweep"
    )

    val targetRingColor = when {
        isPaused -> MaterialTheme.colorScheme.outline
        remainingSeconds <= 3 || rawProgress <= 0.2f -> LastSecondCrimson
        rawProgress <= 0.5f -> GoldYellow
        else -> SuccessGreen
    }
    val ringColor by animateColorAsState(
        targetValue = targetRingColor,
        animationSpec = tween(durationMillis = 300),
        label = "timer_color"
    )

    val pulseScale = if (isLastSecond && !reducedMotion) {
        val inf = rememberInfiniteTransition(label = "last_second_pulse")
        val s by inf.animateFloat(
            initialValue = 1.0f,
            targetValue = 1.09f,
            animationSpec = infiniteRepeatable(
                animation = tween(320, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "pulse_scale"
        )
        s
    } else 1f

    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Box(
        modifier = modifier
            .size(size)
            .scale(pulseScale)
            .testTag("circular_countdown_timer"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 7.dp.toPx()
            val inset = strokePx / 2f + 2.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            if (isLastSecond) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(LastSecondCrimson.copy(alpha = 0.24f), Color.Transparent)
                    ),
                    radius = this.size.minDimension / 2f
                )
            }

            // Track ring
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active animated ring
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = animatedSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (isPaused) "⏸" else "$remainingSeconds",
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp
                ),
                color = ringColor
            )
            Text(
                text = if (isPaused) "متوقف" else "ثانية",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 10.sp
            )
        }
    }
}

private data class FireworkParticle(
    val originXFrac: Float,
    val originYFrac: Float,
    val angleRad: Float,
    val speedFrac: Float,
    val radiusDp: Float,
    val color: Color
)

/**
 * Lightweight 60 FPS Fireworks & Confetti Celebration Canvas Overlay.
 * Triggered by incrementing [burstKey] (0 = hidden). Automatically disabled if Reduce Motion is active.
 */
@Composable
fun FireworksOverlay(
    burstKey: Int,
    isGrandCelebration: Boolean = false,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current
    if (burstKey <= 0 || reducedMotion) return

    val progress = remember(burstKey) { Animatable(0f) }
    val particles = remember(burstKey, isGrandCelebration) {
        val rng = Random(burstKey * 9973 + if (isGrandCelebration) 17 else 3)
        val palette = listOf(SuccessGreen, GoldYellow, CyberCyan, ElectricBlue, NeonPurple, Color(0xFFFB7185))
        val centers = if (isGrandCelebration) {
            listOf(0.25f to 0.28f, 0.75f to 0.26f, 0.50f to 0.18f)
        } else {
            listOf(0.50f to 0.30f)
        }
        val countPerCenter = if (isGrandCelebration) 26 else 22
        buildList {
            for ((cx, cy) in centers) {
                repeat(countPerCenter) { i ->
                    val angle = ((2.0 * PI * i) / countPerCenter + rng.nextDouble(-0.18, 0.18)).toFloat()
                    add(
                        FireworkParticle(
                            originXFrac = cx,
                            originYFrac = cy,
                            angleRad = angle,
                            speedFrac = 0.14f + rng.nextFloat() * 0.24f,
                            radiusDp = 2.5f + rng.nextFloat() * 3.5f,
                            color = palette[i % palette.size]
                        )
                    )
                }
            }
        }
    }

    LaunchedEffect(burstKey) {
        progress.snapTo(0f)
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = if (isGrandCelebration) 1350 else 850, easing = FastOutSlowInEasing)
        )
    }

    val p = progress.value
    if (p >= 0.99f) return

    Canvas(modifier = modifier.fillMaxSize()) {
        val alpha = (1f - p).coerceIn(0f, 1f)
        val gravity = p * p * size.height * 0.12f
        val maxSpan = size.minDimension

        for (pt in particles) {
            val ox = size.width * pt.originXFrac
            val oy = size.height * pt.originYFrac
            val dist = pt.speedFrac * maxSpan * p
            val x = ox + cos(pt.angleRad) * dist
            val y = oy + sin(pt.angleRad) * dist + gravity
            val rad = pt.radiusDp.dp.toPx() * (1f - p * 0.45f)

            drawCircle(
                color = pt.color.copy(alpha = alpha),
                radius = rad,
                center = Offset(x, y)
            )
            // Subtle spark tail
            val tailDist = (dist - 12.dp.toPx()).coerceAtLeast(0f)
            val tx = ox + cos(pt.angleRad) * tailDist
            val ty = oy + sin(pt.angleRad) * tailDist + gravity * 0.85f
            drawLine(
                color = pt.color.copy(alpha = alpha * 0.45f),
                start = Offset(tx, ty),
                end = Offset(x, y),
                strokeWidth = (rad * 0.7f).coerceAtLeast(1f)
            )
        }
    }
}

/**
 * Brain Evolution Map (خريطة تطور العقل):
 * Layered 3D-feel neural cortex visualization whose 5 illuminated lobes light up
 * dynamically in proportion to the player's real mastery across Memory, Speed, Logic, Math & Focus.
 */
@Composable
fun BrainEvolutionMapCanvas(
    axes: List<CognitiveAxisScore>,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val memory = axes.find { it.id == "memory" }?.ratio ?: 0.5f
    val speed = axes.find { it.id == "speed" }?.ratio ?: 0.5f
    val logic = axes.find { it.id == "logic" }?.ratio ?: 0.5f
    val math = axes.find { it.id == "math" }?.ratio ?: 0.5f
    val focus = axes.find { it.id == "focus" }?.ratio ?: 0.5f

    val regions = remember(memory, speed, logic, math, focus) {
        listOf(
            Triple(Offset(0.32f, 0.34f), Color(0xFF3B82F6), logic),   // Frontal Logic
            Triple(Offset(0.68f, 0.34f), Color(0xFF06B6D4), math),    // Parietal Math
            Triple(Offset(0.26f, 0.62f), Color(0xFF8B5CF6), memory),  // Temporal Memory
            Triple(Offset(0.74f, 0.62f), Color(0xFFF59E0B), speed),   // Motor/Speed
            Triple(Offset(0.50f, 0.50f), Color(0xFF10B981), focus)    // Core Focus
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(190.dp)
            .testTag("brain_evolution_map"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(210.dp, 180.dp)) {
            val w = size.width
            val h = size.height

            // Outer 3D-feel dual-hemisphere silhouette
            val leftLobe = Path().apply {
                moveTo(w * 0.49f, h * 0.14f)
                cubicTo(w * 0.18f, h * 0.10f, w * 0.08f, h * 0.38f, w * 0.14f, h * 0.62f)
                cubicTo(w * 0.18f, h * 0.84f, w * 0.36f, h * 0.88f, w * 0.49f, h * 0.82f)
                close()
            }
            val rightLobe = Path().apply {
                moveTo(w * 0.51f, h * 0.14f)
                cubicTo(w * 0.82f, h * 0.10f, w * 0.92f, h * 0.38f, w * 0.86f, h * 0.62f)
                cubicTo(w * 0.82f, h * 0.84f, w * 0.64f, h * 0.88f, w * 0.51f, h * 0.82f)
                close()
            }

            val baseFill = if (isDark) Color(0xFF172542) else Color(0xFFEFF6FF)
            val outlineColor = if (isDark) CyberCyan.copy(alpha = 0.45f) else ElectricBlue.copy(alpha = 0.35f)

            drawPath(leftLobe, color = baseFill, style = Fill)
            drawPath(rightLobe, color = baseFill, style = Fill)
            drawPath(leftLobe, color = outlineColor, style = Stroke(width = 2.dp.toPx()))
            drawPath(rightLobe, color = outlineColor, style = Stroke(width = 2.dp.toPx()))

            // Synaptic network lines connecting active cortical regions
            for (i in regions.indices) {
                val p1 = Offset(w * regions[i].first.x, h * regions[i].first.y)
                for (j in i + 1 until regions.size) {
                    val p2 = Offset(w * regions[j].first.x, h * regions[j].first.y)
                    val energy = ((regions[i].third + regions[j].third) / 2f).coerceIn(0.15f, 1f)
                    drawLine(
                        color = CyberCyan.copy(alpha = energy * 0.42f),
                        start = p1,
                        end = p2,
                        strokeWidth = (1.2f + energy * 1.4f).dp.toPx()
                    )
                }
            }

            // Glowing 3D-feel illuminated cortical orbs
            for ((fracOffset, col, ratio) in regions) {
                val pt = Offset(w * fracOffset.x, h * fracOffset.y)
                val glowRadius = (18f + ratio * 24f).dp.toPx()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(col.copy(alpha = 0.18f + ratio * 0.45f), Color.Transparent),
                        center = pt,
                        radius = glowRadius
                    ),
                    radius = glowRadius,
                    center = pt
                )
                drawCircle(
                    color = col.copy(alpha = 0.45f + ratio * 0.55f),
                    radius = (6f + ratio * 5f).dp.toPx(),
                    center = pt
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = 2.5.dp.toPx(),
                    center = pt
                )
            }
        }
    }
}

/**
 * Personal Progress Timeline Chart (Accuracy % over recent sessions) for HistoryScreen.
 */
@Composable
fun PersonalProgressTimelineChart(
    historyList: List<QuizHistoryEntity>,
    modifier: Modifier = Modifier
) {
    val points = remember(historyList) {
        historyList.take(12).reversed().map { h ->
            if (h.totalQuestions > 0) (h.correctCount.toFloat() / h.totalQuestions.toFloat()).coerceIn(0f, 1f)
            else 0f
        }
    }
    if (points.size < 2) return

    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(130.dp)
            .testTag("progress_timeline_chart")
    ) {
        val padX = 14.dp.toPx()
        val padY = 14.dp.toPx()
        val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
        val chartH = (size.height - padY * 2f).coerceAtLeast(1f)

        // Horizontal reference lines (25%, 50%, 75%, 100%)
        listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { frac ->
            val y = padY + chartH * (1f - frac)
            drawLine(gridColor, Offset(padX, y), Offset(padX + chartW, y), strokeWidth = 1.dp.toPx())
        }

        val stepX = chartW / (points.size - 1).coerceAtLeast(1)
        val coords = points.mapIndexed { idx, v ->
            Offset(padX + idx * stepX, padY + chartH * (1f - v))
        }

        val areaPath = Path().apply {
            moveTo(coords.first().x, padY + chartH)
            coords.forEach { lineTo(it.x, it.y) }
            lineTo(coords.last().x, padY + chartH)
            close()
        }
        drawPath(
            path = areaPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.30f), Color.Transparent),
                startY = padY,
                endY = padY + chartH
            )
        )

        val linePath = Path().apply {
            coords.forEachIndexed { idx, pt ->
                if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
            }
        }
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
        )

        coords.forEach { pt ->
            drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = pt)
            drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
        }
    }
}
