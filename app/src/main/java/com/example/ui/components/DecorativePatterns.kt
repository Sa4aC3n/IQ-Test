package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalThemeGradient
import kotlin.math.cos
import kotlin.math.sin

/**
 * لمسة فنية من الزخارف الهندسية المستقبلية الخفيفة جداً.
 * مصممة بشفافية متوازنة (alpha 0.04 إلى 0.08) لإضفاء لمسة جمالية راقية
 * دون أن تشغل المستخدم أو تؤثر على وضوح وقراءة النصوص والأرقام نهائياً.
 */
@Composable
fun SubtleGeometricOrnament(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    alpha: Float = 0.06f
) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        val strokeColor = tint.copy(alpha = alpha)
        val strokeWidth = 1.2.dp.toPx()

        // 1. الزخرفة الزاوية العليا اليسرى
        val centerTopLeft = Offset(width * 0.12f, height * 0.25f)
        val radius1 = width.coerceAtMost(height) * 0.28f

        // 8-point geometric star rosette
        val path1 = Path()
        val points = 8
        val innerRadius = radius1 * 0.5f
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) radius1 else innerRadius
            val angle = i * Math.PI / points
            val x = centerTopLeft.x + (r * cos(angle)).toFloat()
            val y = centerTopLeft.y + (r * sin(angle)).toFloat()
            if (i == 0) path1.moveTo(x, y) else path1.lineTo(x, y)
        }
        path1.close()
        drawPath(path1, color = strokeColor, style = Stroke(width = strokeWidth))

        // 2. شبكة خطوط عصبية مستقبلية ناعمة في الزاوية السفلى اليمنى
        val centerBottomRight = Offset(width * 0.88f, height * 0.75f)
        val radius2 = width.coerceAtMost(height) * 0.32f

        val path2 = Path()
        for (i in 0 until points * 2) {
            val r = if (i % 2 == 0) radius2 else innerRadius * 0.9f
            val angle = (i * Math.PI / points) + (Math.PI / 8)
            val x = centerBottomRight.x + (r * cos(angle)).toFloat()
            val y = centerBottomRight.y + (r * sin(angle)).toFloat()
            if (i == 0) path2.moveTo(x, y) else path2.lineTo(x, y)
        }
        path2.close()
        drawPath(path2, color = strokeColor, style = Stroke(width = strokeWidth))

        // خطوط رابطة شبكية هادئة
        drawLine(
            color = strokeColor.copy(alpha = alpha * 0.6f),
            start = Offset(0f, height * 0.35f),
            end = Offset(width * 0.4f, 0f),
            strokeWidth = strokeWidth
        )
        drawLine(
            color = strokeColor.copy(alpha = alpha * 0.6f),
            start = Offset(width * 0.6f, height),
            end = Offset(width, height * 0.65f),
            strokeWidth = strokeWidth
        )
    }
}

/**
 * بطاقة عصرية متطورة مدمج بها تدرج لوني فائق النعومة وزخارف هادئة جداً.
 */
@Composable
fun FuturisticCard(
    modifier: Modifier = Modifier,
    shapeRadius: Dp = 22.dp,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    elevation: Dp = 2.dp,
    showOrnament: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val gradientColors = LocalThemeGradient.current
    val borderBrush = Brush.linearGradient(
        colors = listOf(
            gradientColors.first().copy(alpha = 0.35f),
            gradientColors.last().copy(alpha = 0.15f)
        )
    )

    Card(
        shape = RoundedCornerShape(shapeRadius),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = BorderStroke(1.dp, borderBrush),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(shapeRadius))
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (showOrnament) {
                SubtleGeometricOrnament(
                    modifier = Modifier.matchParentSize(),
                    tint = gradientColors.first()
                )
            }
            content()
        }
    }
}
