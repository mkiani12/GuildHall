package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized Royal Sapphire & Antique Gold Persian silk carpet palette for Hokm (4P).
 * Zero hardcoded hex colors exist inside Hokm Composables — all UI chrome reads from
 * [MaterialTheme.colorScheme] and these semantic parlor tokens.
 */
object HokmPalette {
    // Royal Sapphire Persian Silk Carpet backdrop & parlor chandelier atmosphere
    val SapphireCarpetBase = Color(0xFF07142B)
    val SapphireCarpetGlow = Color(0x52174082)
    val SapphireCarpetVignette = Color(0xBA040B18)

    // Translucent HUD pills, docks & seat medallions tailored to royal sapphire silk
    val HudPillDark = Color(0xD608162E)
    val HudPillChip = Color(0xE00C2246)
    val HudPillBorder = Color(0x8CE0B44C)
    val DockGlassBg = Color(0xEE071630)
    val SeatCardIdle = Color(0xD40A1C3A)
    val SeatCardActive = Color(0xEC143466)
    val HandoverScrim = Color(0xF6050F21)

    // Team & Role Accents
    val TeamAGold = Color(0xFFF5C451)
    val TeamBAzure = Color(0xFF5EEAD4)
    val HakemCrownGold = Color(0xFFFFD66B)
    val PartnerTeal = Color(0xFF34D399)

    // Special Hokm Event Alerts (Kot, Hakem Koti, Baam, Saras/Naras)
    val KotAmberBg = Color(0xEE5C3608)
    val KotAmberAccent = Color(0xFFFFC857)
    val HakemKotiCrimsonBg = Color(0xF26D101B)
    val HakemKotiCrimsonAccent = Color(0xFFFF6B7A)
    val BaamRoyalBg = Color(0xF51A1344)
    val BaamRoyalAccent = Color(0xFFFFE07A)
    val SarasCyan = Color(0xFF38BDF8)
    val NarasRose = Color(0xFFF472B6)
}
