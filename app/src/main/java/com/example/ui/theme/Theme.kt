package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val TerminalDarkColorScheme = darkColorScheme(
    primary = TerminalAccent,
    onPrimary = TerminalOnAccent,
    primaryContainer = TerminalAccentContainer,
    onPrimaryContainer = TerminalAccent,
    secondary = TelemetryBlue,
    onSecondary = TerminalBg,
    secondaryContainer = TelemetryBlueMuted,
    onSecondaryContainer = TelemetryBlue,
    tertiary = WarningAmber,
    onTertiary = TerminalBg,
    tertiaryContainer = WarningAmberMuted,
    onTertiaryContainer = WarningAmber,
    background = TerminalBg,
    onBackground = TextPrimary,
    surface = TerminalSurface,
    onSurface = TextPrimary,
    surfaceVariant = TerminalSurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = TerminalBg,
    surfaceContainerLow = TerminalSurface,
    surfaceContainer = TerminalSurface,
    surfaceContainerHigh = TerminalSurfaceHigh,
    surfaceContainerHighest = TerminalSurfaceHighest,
    outline = TerminalOutline,
    outlineVariant = TerminalOutlineSubtle,
    error = LossRed,
    onError = TextPrimary,
    errorContainer = LossRedMuted,
    onErrorContainer = LossRed
)

private val TerminalLightColorScheme = lightColorScheme(
    primary = LightAccent,
    onPrimary = Color.White,
    primaryContainer = LightAccentContainer,
    onPrimaryContainer = LightAccent,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0369A1),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFFB45309),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightBg,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFFB91C1C)
)

val TerminalShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun BacktestJournalTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) TerminalDarkColorScheme else TerminalLightColorScheme,
        typography = AppTypography,
        shapes = TerminalShapes,
        content = content
    )
}
