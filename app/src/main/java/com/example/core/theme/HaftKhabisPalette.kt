package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized Imperial Emerald-Teal & Antique Gold Persian silk carpet palette
 * for Haft Khabis Royal (هفت خبیث سلطنتی, 2–5 players).
 *
 * Distinct from Shelem (deep royal forest green), Hokm (royal sapphire), and
 * Hearts (imperial ruby crimson). Zero hardcoded hex colors exist inside UI Composables.
 */
object HaftKhabisPalette {
    // Imperial Emerald-Teal Persian Silk Carpet backdrop & warm golden vignette
    val EmeraldCarpetBase = Color(0xFF042420)
    val EmeraldCarpetGlow = Color(0x4A0F766E)
    val EmeraldCarpetVignette = Color(0xBF021412)

    // Translucent HUD pills, floating docks & seat medallions tailored to emerald-teal silk
    val HudPillDark = Color(0xDC05221E)
    val HudPillChip = Color(0xE40A3832)
    val HudPillBorder = Color(0x96E2B54E)
    val DockGlassBg = Color(0xF205201D)
    val SeatCardIdle = Color(0xD8062924)
    val SeatCardActive = Color(0xEE0F4C44)
    val HandoverScrim = Color(0xF7031614)

    // Special Card & Action Accents
    val SevenPenaltyBg = Color(0xF06B1022)
    val SevenPenaltyAccent = Color(0xFFFF6B7A)
    val TwoTargetBg = Color(0xF04E2A06)
    val TwoTargetAccent = Color(0xFFFFB74D)
    val EightBonusBg = Color(0xF00B4A3A)
    val EightBonusAccent = Color(0xFF34D399)
    val TenReverseBg = Color(0xF0103854)
    val TenReverseAccent = Color(0xFF38BDF8)
    val AceSkipBg = Color(0xF0321B54)
    val AceSkipAccent = Color(0xFFC084FC)
    val JackWildBg = Color(0xF23F2E05)
    val JackWildAccent = Color(0xFFF5C451)

    // Tak-Kart (Last Card) Call & Catch Accents
    val TakKartSafeBg = Color(0xEE0A4D3C)
    val TakKartSafeAccent = Color(0xFF5EEAD4)
    val TakKartCatchBg = Color(0xF27C1D1D)
    val TakKartCatchAccent = Color(0xFFFCA5A5)
}
