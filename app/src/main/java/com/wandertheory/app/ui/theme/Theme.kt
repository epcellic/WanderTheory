package com.wandertheory.app.ui.theme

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    SYSTEM,
    DARK,
    LIGHT;

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

@Immutable
data class WanderPalette(
    val isDark: Boolean,
    val background: Color,
    val backgroundDeep: Color,
    val ambientGlowTop: Color,
    val ambientGlowBottom: Color,
    val glassSurface: Color,
    val glassSurfaceStrong: Color,
    val glassSurfaceElevated: Color,
    val glassBorder: Color,
    val glassSpecularTop: Color,
    val primary: Color,
    val primaryContainer: Color,
    val onPrimary: Color,
    val secondary: Color,
    val tertiary: Color,
    val sunsetPeach: Color,
    val emerald: Color,
    val error: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outline: Color,
    val navBarBackground: Color,
    val cardShareTop: Color,
    val cardShareBottom: Color
)

val DarkWanderPalette = WanderPalette(
    isDark = true,
    background = Color(0xFF0E0D22),
    backgroundDeep = Color(0xFF090818),
    ambientGlowTop = Color(0x387D86F9),
    ambientGlowBottom = Color(0x22FFB964),
    glassSurface = Color(0xCC1E1D3B),
    glassSurfaceStrong = Color(0xE615142C),
    glassSurfaceElevated = Color(0xCC27264A),
    glassBorder = Color(0x99464770),
    glassSpecularTop = Color(0x3DBEC2FF),
    primary = Color(0xFFBEC2FF),
    primaryContainer = Color(0xFF7D86F9),
    onPrimary = Color(0xFF131A93),
    secondary = Color(0xFFC0C3F5),
    tertiary = Color(0xFFFFB964),
    sunsetPeach = Color(0xFFF2B07E),
    emerald = Color(0xFF2E9E7B),
    error = Color(0xFFFFB4AB),
    onSurface = Color(0xFFF1EFFF),
    onSurfaceVariant = Color(0xFFC6C5D5),
    outline = Color(0xFF908F9F),
    navBarBackground = Color(0xEB15142C),
    cardShareTop = Color(0xFF1C1B3A),
    cardShareBottom = Color(0xFF0F0E26)
)

val LightWanderPalette = WanderPalette(
    isDark = false,
    background = Color(0xFFF3F4FC),
    backgroundDeep = Color(0xFFE9EBFA),
    ambientGlowTop = Color(0x307D86F9),
    ambientGlowBottom = Color(0x28FFB964),
    glassSurface = Color(0xE6FFFFFF),
    glassSurfaceStrong = Color(0xF5FFFFFF),
    glassSurfaceElevated = Color(0xFFF7F8FF),
    glassBorder = Color(0xCCD5D8F0),
    glassSpecularTop = Color(0xFFFFFFFF),
    primary = Color(0xFF4951C2),
    primaryContainer = Color(0xFF5F68E2),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF5A5E8C),
    tertiary = Color(0xFFC97814),
    sunsetPeach = Color(0xFFD98743),
    emerald = Color(0xFF1F8A68),
    error = Color(0xFFBA1A1A),
    onSurface = Color(0xFF171830),
    onSurfaceVariant = Color(0xFF5B5D7A),
    outline = Color(0xFF8C8FA8),
    navBarBackground = Color(0xF2FFFFFF),
    cardShareTop = Color(0xFFFFFFFF),
    cardShareBottom = Color(0xFFEEF0FC)
)

val LocalWanderPalette = staticCompositionLocalOf { DarkWanderPalette }

private val WanderTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 28.sp,
        lineHeight = 36.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.2).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Bold
    ),
    bodyLarge = TextStyle(
        fontSize = 16.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.Medium
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp
    )
)

@Composable
fun WanderTheoryTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = if (isDark) DarkWanderPalette else LightWanderPalette

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = Color(0xFF0B0D3B),
            secondary = palette.secondary,
            tertiary = palette.tertiary,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.background,
            onSurface = palette.onSurface,
            surfaceVariant = palette.glassSurfaceElevated,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            error = palette.error
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = Color.White,
            secondary = palette.secondary,
            tertiary = palette.tertiary,
            background = palette.background,
            onBackground = palette.onSurface,
            surface = palette.background,
            onSurface = palette.onSurface,
            surfaceVariant = palette.glassSurfaceElevated,
            onSurfaceVariant = palette.onSurfaceVariant,
            outline = palette.outline,
            error = palette.error
        )
    }

    CompositionLocalProvider(LocalWanderPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WanderTypography,
            content = content
        )
    }
}
