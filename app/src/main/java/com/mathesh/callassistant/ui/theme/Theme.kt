package com.mathesh.callassistant.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    secondary = EmeraldGreen,
    onSecondary = Color.White,
    background = DarkNavy,
    surface = CardBackground,
    onBackground = TextWhite,
    onSurface = TextWhite,
    error = CoralRed
)

@Composable
fun MatheshCallAssistantTheme(
    darkTheme: Boolean = true, // default to sleek modern dark theme
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}
