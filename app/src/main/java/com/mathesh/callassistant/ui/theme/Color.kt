package com.mathesh.callassistant.ui.theme

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val BrutalYellow = Color(0xFFFFE600)
val BrutalLime = Color(0xFF86EFAC)
val BrutalGreen = Color(0xFF22C55E)
val BrutalCyan = Color(0xFF67E8F9)
val BrutalBlue = Color(0xFF60A5FA)
val BrutalRed = Color(0xFFFF5C5C)
val BrutalOrange = Color(0xFFFF9F1C)
val BrutalViolet = Color(0xFFD8B4FE)
val BrutalPink = Color(0xFFFF8FAB)

// Legacy aliases kept for compatibility
val BrandBlue = BrutalBlue
val BrandCyan = BrutalCyan
val EmeraldGreen = BrutalGreen
val CoralRed = BrutalRed
val AccentAmber = BrutalOrange
val DarkNavy = Color(0xFF121212)
val CardBackground = Color(0xFFFFFFFF)
val CardBackgroundElevated = Color(0xFFF3EFE0)
val TextWhite = Color(0xFF111111)
val TextMuted = Color(0xFF525252)

data class BrutalPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val border: Color,
    val shadow: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val LightBrutalPalette = BrutalPalette(
    isDark = false,
    canvas = Color(0xFFFFF8E7),
    surface = Color(0xFFFFFFFF),
    surfaceAlt = Color(0xFFF4EBD0),
    border = Color(0xFF111111),
    shadow = Color(0xFF111111),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF404040)
)

val DarkBrutalPalette = BrutalPalette(
    isDark = true,
    canvas = Color(0xFF121216),
    surface = Color(0xFF1E1E26),
    surfaceAlt = Color(0xFF2A2A35),
    border = Color(0xFFFFE600),
    shadow = Color(0xFF000000),
    textPrimary = Color(0xFFFAFAFA),
    textSecondary = Color(0xFFBDBDBD)
)

val LocalBrutalPalette = staticCompositionLocalOf { LightBrutalPalette }
