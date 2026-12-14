package com.example.jamaicandominoes.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val JamaicanDarkColorScheme = darkColorScheme(
    primary = JamaicanGold,
    onPrimary = CharcoalSurface,
    primaryContainer = MahoganyLight,
    onPrimaryContainer = WarmCreamText,
    secondary = JamaicanGreenLight,
    onSecondary = CharcoalSurface,
    secondaryContainer = Color(0xFF163D26),
    onSecondaryContainer = WarmCreamText,
    tertiary = CrimsonCaseBright,
    onTertiary = WarmCreamText,
    background = CharcoalSurface,
    onBackground = WarmCreamText,
    surface = CharcoalCard,
    onSurface = WarmCreamText,
    surfaceVariant = MahoganyDark,
    onSurfaceVariant = MutedSandText,
    outline = Color(0xFF5D4638),
)

@Composable
fun JamaicanDominoesTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = JamaicanDarkColorScheme,
        typography = Typography,
        content = content,
    )
}
