package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized Imperial Ruby Crimson & Antique Gold Persian silk carpet palette for Hearts Royal (4P).
 * Zero hardcoded hex colors exist inside Hearts Composables — all UI chrome reads from
 * [MaterialTheme.colorScheme] and these semantic parlor tokens.
 */
object HeartsPalette {
    // Imperial Ruby Crimson Persian Silk Carpet backdrop & chandelier vignette
    val RubyCarpetBase = Color(0xFF28070F)
    val RubyCarpetGlow = Color(0x528A1530)
    val RubyCarpetVignette = Color(0xBD120307)

    // Translucent HUD pills, floating docks & seat medallions tailored to ruby silk
    val HudPillDark = Color(0xDA23070E)
    val HudPillChip = Color(0xE23B0C18)
    val HudPillBorder = Color(0x90E2B54E)
    val DockGlassBg = Color(0xF021060D)
    val SeatCardIdle = Color(0xD8290811)
    val SeatCardActive = Color(0xEE541022)
    val HandoverScrim = Color(0xF7160308)

    // Hearts Gameplay Accents
    val HeartsBrokenBg = Color(0xEE6D0C1E)
    val HeartsBrokenAccent = Color(0xFFFF5E7E)
    val QueenSpadesBg = Color(0xF21E113A)
    val QueenSpadesAccent = Color(0xFFC084FC)
    val JackDiamondsBg = Color(0xEE0B3A4A)
    val JackDiamondsAccent = Color(0xFF38BDF8)
    val MoonShootBg = Color(0xF5191642)
    val MoonShootAccent = Color(0xFFFFE27A)
    val PassSelectGold = Color(0xFFF5C451)
    val CleanHandEmerald = Color(0xFF34D399)
}
