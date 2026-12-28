package com.example.ui.theme

import android.provider.Settings
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

enum class AppThemePalette(
    val id: String,
    val titleAr: String,
    val subtitleAr: String,
    val iconEmoji: String,
    val primaryColorLight: Color,
    val primaryColorDark: Color,
    val secondaryColorLight: Color,
    val secondaryColorDark: Color,
    val gradientColors: List<Color>
) {
    COGNITIVE_NAVY(
        id = "cognitive_navy",
        titleAr = "الأزرق الذكي",
        subtitleAr = "أزرق كهربائي وسيان مستقبلي",
        iconEmoji = "🧠",
        primaryColorLight = Color(0xFF1E3A8A),
        primaryColorDark = Color(0xFF60A5FA),
        secondaryColorLight = Color(0xFF0891B2),
        secondaryColorDark = Color(0xFF22D3EE),
        gradientColors = listOf(Color(0xFF2563EB), Color(0xFF06B6D4))
    ),
    COSMIC_VIOLET(
        id = "cosmic_violet",
        titleAr = "البنفسج الكوني",
        subtitleAr = "إبداع وخيال علمي",
        iconEmoji = "🔮",
        primaryColorLight = Color(0xFF6750A4),
        primaryColorDark = Color(0xFFD0BCFF),
        secondaryColorLight = Color(0xFF7C3AED),
        secondaryColorDark = Color(0xFFC4B5FD),
        gradientColors = listOf(Color(0xFF6750A4), Color(0xFF8B5CF6))
    ),
    CYBER_EMERALD(
        id = "cyber_emerald",
        titleAr = "الزمرد الذكي",
        subtitleAr = "صفاء ذهني وتركيز",
        iconEmoji = "🌿",
        primaryColorLight = Color(0xFF059669),
        primaryColorDark = Color(0xFF34D399),
        secondaryColorLight = Color(0xFF0D9488),
        secondaryColorDark = Color(0xFF2DD4BF),
        gradientColors = listOf(Color(0xFF059669), Color(0xFF0D9488))
    ),
    OCEAN_SAPPHIRE(
        id = "ocean_sapphire",
        titleAr = "أزرق الفضاء",
        subtitleAr = "هدوء وسرعة بديهة",
        iconEmoji = "🌊",
        primaryColorLight = Color(0xFF0284C7),
        primaryColorDark = Color(0xFF38BDF8),
        secondaryColorLight = Color(0xFF2563EB),
        secondaryColorDark = Color(0xFF60A5FA),
        gradientColors = listOf(Color(0xFF0284C7), Color(0xFF2563EB))
    ),
    ROYAL_AMBER(
        id = "royal_amber",
        titleAr = "الذهب الملكي",
        subtitleAr = "حكمة ووقار معرفي",
        iconEmoji = "👑",
        primaryColorLight = Color(0xFFD97706),
        primaryColorDark = Color(0xFFFBBF24),
        secondaryColorLight = Color(0xFFB45309),
        secondaryColorDark = Color(0xFFF59E0B),
        gradientColors = listOf(Color(0xFFD97706), Color(0xFFB45309))
    ),
    SUNSET_ROSE(
        id = "sunset_rose",
        titleAr = "ياقوت الغروب",
        subtitleAr = "شغف وطاقة متقدة",
        iconEmoji = "🌅",
        primaryColorLight = Color(0xFFE11D48),
        primaryColorDark = Color(0xFFFB7185),
        secondaryColorLight = Color(0xFFEA580C),
        secondaryColorDark = Color(0xFFFB923C),
        gradientColors = listOf(Color(0xFFE11D48), Color(0xFFF97316))
    );

    fun buildLightColorScheme(): ColorScheme {
        return lightColorScheme(
            primary = primaryColorLight,
            onPrimary = Color.White,
            primaryContainer = primaryColorLight.copy(alpha = 0.14f),
            onPrimaryContainer = primaryColorLight,
            secondary = secondaryColorLight,
            onSecondary = Color.White,
            secondaryContainer = secondaryColorLight.copy(alpha = 0.14f),
            onSecondaryContainer = secondaryColorLight,
            tertiary = TertiaryLight,
            onTertiary = OnTertiaryLight,
            tertiaryContainer = TertiaryContainerLight,
            onTertiaryContainer = OnTertiaryContainerLight,
            background = BackgroundLight,
            onBackground = OnBackgroundLight,
            surface = SurfaceLight,
            onSurface = OnSurfaceLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceVariant = OnSurfaceVariantLight,
            outline = OutlineLight,
            error = ErrorRed,
            onError = Color.White,
            errorContainer = ErrorRedContainer,
            onErrorContainer = OnErrorRedContainer
        )
    }

    fun buildDarkColorScheme(): ColorScheme {
        return darkColorScheme(
            primary = primaryColorDark,
            onPrimary = Color(0xFF071226),
            primaryContainer = primaryColorLight.copy(alpha = 0.36f),
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = secondaryColorDark,
            onSecondary = Color(0xFF071226),
            secondaryContainer = secondaryColorLight.copy(alpha = 0.32f),
            onSecondaryContainer = Color(0xFFF8FAFC),
            tertiary = TertiaryDark,
            onTertiary = OnTertiaryDark,
            tertiaryContainer = TertiaryContainerDark,
            onTertiaryContainer = OnTertiaryContainerDark,
            background = BackgroundDark,
            onBackground = OnBackgroundDark,
            surface = SurfaceDark,
            onSurface = OnSurfaceDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = OnSurfaceVariantDark,
            outline = OutlineDark,
            error = Color(0xFFF87171),
            onError = Color(0xFF450A0A),
            errorContainer = ErrorRedContainerDark,
            onErrorContainer = OnErrorRedContainerDark
        )
    }

    companion object {
        fun fromId(id: String): AppThemePalette {
            return entries.find { it.id == id } ?: COGNITIVE_NAVY
        }
    }
}

val LocalThemeGradient = staticCompositionLocalOf<List<Color>> {
    AppThemePalette.COGNITIVE_NAVY.gradientColors
}

val LocalIsDarkTheme = staticCompositionLocalOf { false }

val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun EkhtabirZakaakTheme(
    paletteId: String = "cognitive_navy",
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val reducedMotion = remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
    val palette = AppThemePalette.fromId(paletteId)
    val colorScheme = if (darkTheme) palette.buildDarkColorScheme() else palette.buildLightColorScheme()

    CompositionLocalProvider(
        LocalThemeGradient provides palette.gradientColors,
        LocalIsDarkTheme provides darkTheme,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
