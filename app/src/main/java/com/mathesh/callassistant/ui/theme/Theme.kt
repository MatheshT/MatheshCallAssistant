package com.mathesh.callassistant.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

private val BrutalLightColorScheme = lightColorScheme(
    primary = BrutalBlue,
    onPrimary = Color(0xFF111111),
    secondary = BrutalLime,
    onSecondary = Color(0xFF111111),
    background = LightBrutalPalette.canvas,
    surface = LightBrutalPalette.surface,
    onBackground = LightBrutalPalette.textPrimary,
    onSurface = LightBrutalPalette.textPrimary,
    error = BrutalRed
)

private val BrutalDarkColorScheme = darkColorScheme(
    primary = BrutalYellow,
    onPrimary = Color(0xFF111111),
    secondary = BrutalLime,
    onSecondary = Color(0xFF111111),
    background = DarkBrutalPalette.canvas,
    surface = DarkBrutalPalette.surface,
    onBackground = DarkBrutalPalette.textPrimary,
    onSurface = DarkBrutalPalette.textPrimary,
    error = BrutalRed
)

@Composable
fun MatheshCallAssistantTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkBrutalPalette else LightBrutalPalette
    val colorScheme = if (darkTheme) BrutalDarkColorScheme else BrutalLightColorScheme

    CompositionLocalProvider(LocalBrutalPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
