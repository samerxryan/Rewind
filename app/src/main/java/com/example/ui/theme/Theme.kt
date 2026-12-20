package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class RetroBeatPalette(
    val themeStyle: AppThemeStyle = AppThemeStyle.PURPLE_NEON,
    val background: Color = OledBlack,
    val secondaryBackground: Color = CharcoalBlack,
    val surface: Color = DarkGraphite,
    val surfaceElevated: Color = ElevatedGraphite,
    val accent: Color = ElectricPurple,
    val secondaryAccent: Color = NeonViolet,
    val highlight: Color = CyberMagenta,
    val textPrimary: Color = Color.White,
    val textSecondary: Color = MutedGrey,
    val chassisTop: Color = Color(0xFF24212B),
    val chassisBottom: Color = Color(0xFF0D0C10),
    val chassisRim: Color = Color(0xFF3E384B),
    val screenBg: Color = Color(0xFF09070D),
    val border: Color = Color(0xFF2C2936),
    val dynamicArtworkAccent: Color? = null
)

val LocalRetroBeatPalette = staticCompositionLocalOf { RetroBeatPalette() }

val RetroBeatShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun RetroBeatTheme(
    themeStyle: AppThemeStyle = AppThemeStyle.PURPLE_NEON,
    accentOverride: Color? = null,
    dynamicArtworkColor: Color? = null,
    fontPreset: FontStylePreset = FontStylePreset.MODERN_TECH,
    content: @Composable () -> Unit
) {
    val activeAccent = accentOverride ?: themeStyle.primaryAccent
    val palette = RetroBeatPalette(
        themeStyle = themeStyle,
        background = themeStyle.background,
        secondaryBackground = themeStyle.secondaryBackground,
        surface = themeStyle.surface,
        surfaceElevated = themeStyle.surfaceElevated,
        accent = activeAccent,
        secondaryAccent = themeStyle.secondaryAccent,
        highlight = themeStyle.highlight,
        textPrimary = themeStyle.textPrimary,
        textSecondary = themeStyle.textSecondary,
        chassisTop = themeStyle.chassisTop,
        chassisBottom = themeStyle.chassisBottom,
        chassisRim = themeStyle.chassisRim,
        screenBg = themeStyle.screenBg,
        border = themeStyle.chassisRim.copy(alpha = 0.45f),
        dynamicArtworkAccent = dynamicArtworkColor
    )

    val colorScheme = darkColorScheme(
        primary = activeAccent,
        onPrimary = Color(0xFF09070D),
        primaryContainer = activeAccent.copy(alpha = 0.22f),
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.secondaryAccent,
        onSecondary = Color.White,
        secondaryContainer = palette.surfaceElevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.highlight,
        background = palette.background,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        outline = palette.border,
        outlineVariant = palette.border.copy(alpha = 0.5f)
    )

    CompositionLocalProvider(LocalRetroBeatPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildRetroBeatTypography(fontPreset),
            shapes = RetroBeatShapes,
            content = content
        )
    }
}
