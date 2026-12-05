package com.noscroll.app.ui.theme

import android.provider.Settings
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
data class NoScrollColors(
    val isDark: Boolean,
    val background: Color,
    val surfaceLow: Color,
    val surface: Color,
    val surfaceHigh: Color,
    val hairlineBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val onAccent: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val spotlight: Color,
)

private val ObsidianDarkColors = NoScrollColors(
    isDark = true,
    background = Color(0xFF090C0B),
    surfaceLow = Color(0xFF101513),
    surface = Color(0xFF151C19),
    surfaceHigh = Color(0xFF1D2723),
    hairlineBorder = Color(0xFF25332D),
    textPrimary = Color(0xFFF1F5F3),
    textSecondary = Color(0xFF94A39C),
    textTertiary = Color(0xFF62706A),
    accent = Color(0xFF34D399),
    accentSoft = Color(0xFF102820),
    onAccent = Color(0xFF052017),
    warning = Color(0xFFFBBF24),
    warningSoft = Color(0xFF29210E),
    danger = Color(0xFFF87171),
    dangerSoft = Color(0xFF2B1414),
    spotlight = Color(0x2834D399),
)

private val WarmPaperLightColors = NoScrollColors(
    isDark = false,
    background = Color(0xFFF7F6F2),
    surfaceLow = Color(0xFFFFFFFF),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFECEBE4),
    hairlineBorder = Color(0xFFE2E1D8),
    textPrimary = Color(0xFF111614),
    textSecondary = Color(0xFF55615B),
    textTertiary = Color(0xFF7D8983),
    accent = Color(0xFF059669),
    accentSoft = Color(0xFFE6F6EF),
    onAccent = Color(0xFFFFFFFF),
    warning = Color(0xFFB45309),
    warningSoft = Color(0xFFFEF3C7),
    danger = Color(0xFFDC2626),
    dangerSoft = Color(0xFFFEE2E2),
    spotlight = Color(0x1E059669),
)

val LocalNoScrollColors = staticCompositionLocalOf { ObsidianDarkColors }

object MotionTokens {
    const val MICRO_MS = 100
    const val STATE_MS = 280
    const val SPARK_MS = 420

    fun <T> calmSpring() = spring<T>(
        dampingRatio = 0.86f,
        stiffness = 380f,
    )

    fun <T> tactileSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
}

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

private val NoScrollTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontSize = 19.sp,
        lineHeight = 25.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 21.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp,
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 17.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
    ),
)

@Composable
fun NoScrollTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val tokens = if (darkTheme) ObsidianDarkColors else WarmPaperLightColors

    val materialColors = if (darkTheme) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceHigh,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.hairlineBorder,
            outlineVariant = tokens.hairlineBorder,
            error = tokens.danger,
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.onAccent,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.surfaceHigh,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.hairlineBorder,
            outlineVariant = tokens.hairlineBorder,
            error = tokens.danger,
        )
    }

    CompositionLocalProvider(LocalNoScrollColors provides tokens) {
        MaterialTheme(
            colorScheme = materialColors,
            typography = NoScrollTypography,
            content = content,
        )
    }
}

object NoScrollPalette {
    val current: NoScrollColors
        @Composable get() = LocalNoScrollColors.current
}
