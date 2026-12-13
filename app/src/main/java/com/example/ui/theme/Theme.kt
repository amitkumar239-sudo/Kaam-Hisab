package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = BrandTeal,
    onPrimary = Color.White,
    primaryContainer = BrandTealContainer,
    onPrimaryContainer = BrandTealDark,
    secondary = MarigoldGold,
    onSecondary = Color.White,
    secondaryContainer = MarigoldContainer,
    onSecondaryContainer = Color(0xFF4A2800),
    tertiary = PaidLeaveBlue,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = InkText,
    surface = CreamSurface,
    onSurface = InkText,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = OutlineWarm,
    error = AbsentRed,
    onError = Color.White,
    errorContainer = AbsentContainerLight,
    onErrorContainer = AbsentRed,
)

private val DarkColors = darkColorScheme(
    primary = BrandTealLight,
    onPrimary = Color(0xFF003730),
    primaryContainer = BrandTealContainerDark,
    onPrimaryContainer = BrandTealContainer,
    secondary = MarigoldGoldLight,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = MarigoldContainerDark,
    onSecondaryContainer = MarigoldContainer,
    tertiary = PaidLeaveBlueBright,
    onTertiary = Color(0xFF002B66),
    background = SlateBackground,
    onBackground = SlateText,
    surface = SlateSurface,
    onSurface = SlateText,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = OutlineSlate,
    error = AbsentRedBright,
    onError = Color.White,
    errorContainer = AbsentContainerDark,
    onErrorContainer = Color(0xFFFECACA),
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

@Composable
fun KaamHisabTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
