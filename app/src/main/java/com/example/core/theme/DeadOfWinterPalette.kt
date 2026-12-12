package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized tabletop board, card, dice, and token pigments for Dead of Winter.
 *
 * UI chrome (lobbies, headers, dialogs, tabs, buttons) uses [MaterialTheme.colorScheme]
 * and [LocalIsDarkTheme] for full GuildHall Light/Dark parity. Physical tabletop components
 * (the snow-swept Colony Board, weathered parchment cards, Action Dice, 12-sided Exposure Die,
 * and hazard tokens) read their pigments exclusively from this palette.
 */
object DeadOfWinterPalette {
    // Tabletop & winter board surfaces
    val FrostTableNight = Color(0xFF101720)
    val FrostTableSlate = Color(0xFF192431)
    val FrostTableBorder = Color(0xFF394B5E)
    val SnowdriftPaper = Color(0xFFF2EDE2)
    val SnowdriftPaperEdge = Color(0xFFD7CEBC)
    val WeatheredCardDark = Color(0xFF232C37)
    val WeatheredInk = Color(0xFF1E1B18)
    val WeatheredInkMuted = Color(0xFF5A5248)
    val GlacierIce = Color(0xFF8CC8E8)
    val GlacierIceDeep = Color(0xFF285873)

    // Physical card headers & stock accents
    val SurvivorHeaderSlate = Color(0xFF2D3C4E)
    val CrisisHeaderCrimson = Color(0xFF7D1919)
    val CrossroadsHeaderAmber = Color(0xFF6B461B)
    val SecretHeaderObsidian = Color(0xFF1B1924)
    val BetrayerCrimson = Color(0xFFB52222)
    val ExilePurple = Color(0xFF643B78)

    // Hazard, combat & status tokens
    val BiohazardCrimson = Color(0xFFC92A2A)
    val BiohazardDark = Color(0xFF4F1010)
    val FrostbiteCyan = Color(0xFF22A6D4)
    val FrostbiteDeep = Color(0xFF104963)
    val DespairViolet = Color(0xFF7D4B9E)
    val BarricadeTimber = Color(0xFFB8742A)
    val BarricadeTimberDark = Color(0xFF5E3912)
    val NoiseAmber = Color(0xFFE09F24)
    val MoraleHeart = Color(0xFFD63B3B)
    val MoraleSafeJade = Color(0xFF2B8A68)
    val WasteMoss = Color(0xFF5D6B3B)
    val StarvationRust = Color(0xFF8C341E)

    // Item symbol pigments
    val SymbolFood = Color(0xFF4B8B3B)
    val SymbolFuel = Color(0xFFD4881C)
    val SymbolMedicine = Color(0xFF1E8E8E)
    val SymbolTool = Color(0xFF5B6D82)
    val SymbolWeapon = Color(0xFFB83227)
    val SymbolSurvivor = Color(0xFF3A78B5)
    val SymbolBullet = Color(0xFF9C7B24)
    val SymbolJunk = Color(0xFF756C63)

    // Action dice & 12-sided Exposure Die
    val ActionDieIvory = Color(0xFFF6F0E4)
    val ActionDieBorder = Color(0xFFB8A98E)
    val ActionDiePip = Color(0xFF1B1917)
    val ActionDieSpent = Color(0xFF4A535E)
    val ExposureDieCrimson = Color(0xFF9B1C1C)
    val ExposureDieGold = Color(0xFFE3B24C)

    // Distinct tabletop standee colors for up to 5 players
    val PlayerStandeeColors: List<Color> = listOf(
        Color(0xFFC43B3B), // Crimson coat
        Color(0xFF2B7BB9), // Glacier cobalt
        Color(0xFF2F8A61), // Pine green
        Color(0xFFD18E28), // Lantern ochre
        Color(0xFF814BA6), // Dusk plum
    )

    fun standeeColor(index: Int): Color =
        PlayerStandeeColors[Math.floorMod(index, PlayerStandeeColors.size)]
}
