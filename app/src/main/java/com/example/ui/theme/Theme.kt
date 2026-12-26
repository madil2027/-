package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.domain.ThemeMode

private val MihrabDarkColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = Color(0xFF1F1604),
    primaryContainer = GoldContainer,
    onPrimaryContainer = GoldBright,
    secondary = EmeraldAccent,
    onSecondary = Color(0xFF042220),
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = EmeraldGlow,
    tertiary = TwilightCopper,
    onTertiary = Color(0xFF281006),
    background = CelestialBg,
    onBackground = IvoryText,
    surface = CelestialSurface,
    onSurface = IvoryText,
    surfaceVariant = CelestialSurfaceHigh,
    onSurfaceVariant = MistText,
    surfaceContainerLowest = CelestialBg,
    surfaceContainerLow = CelestialSurface,
    surfaceContainer = CelestialSurfaceHigh,
    surfaceContainerHigh = CelestialSurfaceHighest,
    outline = CelestialBorder,
    outlineVariant = CelestialBorder.copy(alpha = 0.55f),
    error = ErrorCoral,
    onError = Color(0xFF2A0907)
)

private val MihrabLightColorScheme = lightColorScheme(
    primary = DeepEmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = DeepEmeraldContainer,
    onPrimaryContainer = Color(0xFF062C2D),
    secondary = BrassGoldSecondary,
    onSecondary = Color.White,
    secondaryContainer = BrassGoldContainer,
    onSecondaryContainer = Color(0xFF3E2904),
    tertiary = TerracottaTertiary,
    onTertiary = Color.White,
    background = ParchmentBg,
    onBackground = InkText,
    surface = ParchmentSurface,
    onSurface = InkText,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = StoneText,
    surfaceContainerLowest = ParchmentSurface,
    surfaceContainerLow = ParchmentBg,
    surfaceContainer = ParchmentSurfaceHigh,
    surfaceContainerHigh = Color(0xFFE4DAC6),
    outline = ParchmentBorder,
    outlineVariant = ParchmentBorder.copy(alpha = 0.65f),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val MihrabShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MihrabTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val colors = if (isDark) MihrabDarkColorScheme else MihrabLightColorScheme

    // Enforce crisp right-to-left layout direction for Arabic UI across all devices
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colors,
            typography = MihrabTypography,
            shapes = MihrabShapes,
            content = content
        )
    }
}
