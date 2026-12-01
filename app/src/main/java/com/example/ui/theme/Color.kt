package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// shadcn/ui Zinc + EdgeBook Violet/Indigo Design Tokens (Dark Default)
val ObsidianBase = Color(0xFF09090B)       // zinc-950
val ObsidianSecondary = Color(0xFF0E0E12)  // zinc-950/900
val ObsidianCard = Color(0xFF121216)       // shadcn card dark
val ObsidianElevated = Color(0xFF18181D)   // zinc-900
val ObsidianHighest = Color(0xFF22222A)    // zinc-800/900
val ObsidianBorder = Color(0xFF27272A)     // zinc-800 crisp 1dp border
val ObsidianDivider = Color(0xFF1E1E24)

val VioletPrimary = Color(0xFF8B5CF6)      // violet-500
val VioletDeep = Color(0xFF6D28D9)         // violet-700
val LavenderAccent = Color(0xFFA78BFA)     // violet-400
val SignalBlue = Color(0xFF38BDF8)         // sky-400
val ChampagneAccent = Color(0xFFE4D4B4)

val TextPrimary = Color(0xFFFAFAFA)        // zinc-50
val TextSecondary = Color(0xFFA1A1AA)      // zinc-400
val TextMuted = Color(0xFF71717A)          // zinc-500

// daisyUI / shadcn Semantic Outcome Tokens
val ProfitGreen = Color(0xFF10B981)        // emerald-500
val ProfitGreenMuted = Color(0xFF09261E)
val LossRed = Color(0xFFF43F5E)            // rose-500
val LossRedMuted = Color(0xFF2D1219)
val WarningAmber = Color(0xFFF59E0B)       // amber-500
val WarningAmberMuted = Color(0xFF2B1F0A)

// shadcn/ui Clean Light Theme Tokens
val LightBg = Color(0xFFFAFAFA)            // zinc-50
val LightSecondary = Color(0xFFF4F4F5)     // zinc-100
val LightSurface = Color(0xFFFFFFFF)       // white
val LightSurfaceHigh = Color(0xFFF4F4F5)   // zinc-100
val LightSurfaceHighest = Color(0xFFE4E4E7)// zinc-200
val LightOutline = Color(0xFFE4E4E7)       // zinc-200 crisp 1dp border
val LightDivider = Color(0xFFF0F0F3)
val LightTextPrimary = Color(0xFF09090B)   // zinc-950
val LightTextSecondary = Color(0xFF52525B) // zinc-600
val LightVioletPrimary = Color(0xFF6D28D9)
val LightVioletContainer = Color(0xFFEDE9FE)

// Compose Brush Gradients
val HeroDarkGradientBrush = Brush.linearGradient(
    colors = listOf(Color(0xFF0C0C10), Color(0xFF13111C), Color(0xFF1B1429))
)

val SelectedAccentGradientBrush = Brush.horizontalGradient(
    colors = listOf(VioletPrimary, VioletDeep)
)

val DarkMetalGradientBrush = Brush.verticalGradient(
    colors = listOf(Color(0xFF16161D), Color(0xFF101015))
)

// Semantic aliases preserved for existing callers
val TerminalBg = ObsidianBase
val TerminalSurface = ObsidianCard
val TerminalSurfaceHigh = ObsidianElevated
val TerminalSurfaceHighest = ObsidianHighest
val TerminalOutline = ObsidianBorder
val TerminalOutlineSubtle = ObsidianDivider
val TerminalAccent = VioletPrimary
val TerminalAccentContainer = Color(0xFF1E1736)
val TerminalOnAccent = Color(0xFFFAFAFA)
val TelemetryBlue = SignalBlue
val TelemetryBlueMuted = Color(0xFF0F2438)
val NeutralViolet = LavenderAccent
