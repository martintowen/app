package com.aday.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Immutable
data class AdayColors(
    val background: Color,
    val surface: Color,
    val drawerSurface: Color,
    val boxBackground: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val highlightBg: Color,
    val accent: Color,
    val danger: Color
)

private val LightAdayColors = AdayColors(
    background = Color(0xFFF7F6F3),
    surface = Color(0xFFFFFFFF),
    drawerSurface = Color(0xFFFAF9F6),
    boxBackground = Color(0xFFFBFBFA),
    border = Color(0xFFE3E1DA),
    borderStrong = Color(0xFFC8C5BC),
    textPrimary = Color(0xFF1F1F1D),
    textSecondary = Color(0xFF66645E),
    textMuted = Color(0xFFA09D95),
    highlightBg = Color(0xFFE4E7EE),
    accent = Color(0xFF475569),
    danger = Color(0xFFB91C1C)
)

private val DarkAdayColors = AdayColors(
    background = Color(0xFF181818),
    surface = Color(0xFF202020),
    drawerSurface = Color(0xFF1D1D1D),
    boxBackground = Color(0xFF232323),
    border = Color(0xFF323232),
    borderStrong = Color(0xFF4A4A4A),
    textPrimary = Color(0xFFE8E6E1),
    textSecondary = Color(0xFF9E9C95),
    textMuted = Color(0xFF66645F),
    highlightBg = Color(0xFF2D323B),
    accent = Color(0xFF94A3B8),
    danger = Color(0xFFEF4444)
)

val LocalAdayColors = staticCompositionLocalOf { LightAdayColors }

private val AdayTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

object AdayTheme {
    val colors: AdayColors
        @Composable
        get() = LocalAdayColors.current
}

@Composable
fun AdayTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val adayColors = if (useDark) DarkAdayColors else LightAdayColors
    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = adayColors.accent,
            background = adayColors.background,
            surface = adayColors.surface,
            onPrimary = Color.Black,
            onBackground = adayColors.textPrimary,
            onSurface = adayColors.textPrimary,
            outline = adayColors.border
        )
    } else {
        lightColorScheme(
            primary = adayColors.accent,
            background = adayColors.background,
            surface = adayColors.surface,
            onPrimary = Color.White,
            onBackground = adayColors.textPrimary,
            onSurface = adayColors.textPrimary,
            outline = adayColors.border
        )
    }

    CompositionLocalProvider(LocalAdayColors provides adayColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = AdayTypography,
            content = content
        )
    }
}
