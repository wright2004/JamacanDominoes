package com.example.jamaicandominoes.theme

import androidx.compose.ui.graphics.Color

// Jamaican Veranda Wood & Gold Palette
val MahoganyDark = Color(0xFF2B140C)
val MahoganyMid = Color(0xFF472315)
val MahoganyLight = Color(0xFF633420)
val TeakHighlight = Color(0xFF7B4429)

// Classic Crimson Domino Box Accent (inspired by user's red hinged case)
val CrimsonCaseDark = Color(0xFF7B111E)
val CrimsonCaseMid = Color(0xFFA8192A)
val CrimsonCaseBright = Color(0xFFC82337)

// Warm Ivory Tournament Dominoes (matched to reference photo)
val IvoryTop = Color(0xFFFAF5E6)
val IvoryCenter = Color(0xFFF3EAD3)
val IvoryBottom = Color(0xFFE9DCBC)
val IvoryWall = Color(0xFFCDBFA0)
val IvoryWallShadow = Color(0xFFB3A382)
val PipBlack = Color(0xFF141414)
val DividerBlack = Color(0xFF191919)

// Jamaican Flag-Inspired Accents (subtle, classy)
val JamaicanGold = Color(0xFFF4C430)
val JamaicanGoldDark = Color(0xFFC99812)
val JamaicanGreen = Color(0xFF1E8449)
val JamaicanGreenLight = Color(0xFF2ECC71)
val CharcoalSurface = Color(0xFF1A1412)
val CharcoalCard = Color(0xFF261D19)
val WarmCreamText = Color(0xFFF7F0DF)
val MutedSandText = Color(0xFFC8BAA4)

// Coaching quality colors
val QualityBest = Color(0xFF2ECC71)
val QualityGood = Color(0xFF5DADE2)
val QualityRisky = Color(0xFFF39C12)
val QualityBlunder = Color(0xFFE74C3C)

// Optional color-coded pips (accessibility toggle; classic black is default)
fun pipColorForValue(value: Int, useColorPips: Boolean): Color {
    if (!useColorPips) return PipBlack
    return when (value) {
        1 -> Color(0xFF1B4F72)
        2 -> Color(0xFF1E8449)
        3 -> Color(0xFFB71C1C)
        4 -> Color(0xFF6C3483)
        5 -> Color(0xFFD35400)
        6 -> Color(0xFF141414)
        else -> PipBlack
    }
}
