package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = VioletPrimary,
    onPrimary = Color.White,
    primaryContainer = TerminalAccentContainer,
    onPrimaryContainer = LavenderAccent,
    secondary = SignalBlue,
    onSecondary = ObsidianBase,
    secondaryContainer = TelemetryBlueMuted,
    onSecondaryContainer = SignalBlue,
    tertiary = ChampagneAccent,
    onTertiary = ObsidianBase,
    tertiaryContainer = Color(0xFF262019),
    onTertiaryContainer = ChampagneAccent,
    background = ObsidianBase,
    onBackground = TextPrimary,
    surface = ObsidianCard,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBase,
    surfaceContainerLow = ObsidianSecondary,
    surfaceContainer = ObsidianCard,
    surfaceContainerHigh = ObsidianElevated,
    surfaceContainerHighest = ObsidianHighest,
    outline = ObsidianBorder,
    outlineVariant = ObsidianDivider,
    error = LossRed,
    onError = Color.White,
    errorContainer = LossRedMuted,
    onErrorContainer = LossRed
)

private val ObsidianLightColorScheme = lightColorScheme(
    primary = LightVioletPrimary,
    onPrimary = Color.White,
    primaryContainer = LightVioletContainer,
    onPrimaryContainer = LightVioletPrimary,
    secondary = Color(0xFF2563EB),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDBEAFE),
    onSecondaryContainer = Color(0xFF1D4ED8),
    tertiary = Color(0xFF92713A),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF6EFE2),
    onTertiaryContainer = Color(0xFF6B5023),
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = LightSurface,
    surfaceContainerLow = LightSecondary,
    surfaceContainer = LightSurface,
    surfaceContainerHigh = LightSurfaceHigh,
    surfaceContainerHighest = LightSurfaceHighest,
    outline = LightOutline,
    outlineVariant = LightDivider,
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFFB91C1C)
)

val EdgePrinterShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

data class EdgePrinterDisplayPrefs(
    val compactDensity: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val reducedMotion: Boolean = false,
    val isDark: Boolean = true
)

val LocalDisplayPrefs = staticCompositionLocalOf { EdgePrinterDisplayPrefs() }

@Composable
fun EdgePrinterTheme(
    darkTheme: Boolean = true,
    compactDensity: Boolean = false,
    hapticsEnabled: Boolean = true,
    reducedMotion: Boolean = false,
    content: @Composable () -> Unit
) {
    val prefs = EdgePrinterDisplayPrefs(
        compactDensity = compactDensity,
        hapticsEnabled = hapticsEnabled,
        reducedMotion = reducedMotion,
        isDark = darkTheme
    )
    CompositionLocalProvider(LocalDisplayPrefs provides prefs) {
        MaterialTheme(
            colorScheme = if (darkTheme) ObsidianDarkColorScheme else ObsidianLightColorScheme,
            typography = AppTypography,
            shapes = EdgePrinterShapes,
            content = content
        )
    }
}

@Composable
fun BacktestJournalTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) = EdgePrinterTheme(darkTheme = darkTheme, content = content)
