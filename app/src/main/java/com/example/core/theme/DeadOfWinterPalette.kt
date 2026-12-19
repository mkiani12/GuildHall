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

    // Colony floor-plan board pigments (original art, photo-composition only)
    val ColonyFloor = Color(0xFF4A5A70)
    val ColonyFloorLight = Color(0xFF5B6E86)
    val ColonyWall = Color(0xFFD9D2BF)
    val ColonyInkPanel = Color(0xFF20242B)

    // Grocery storefront vector illustration pigments (original art, photo-composition only)
    val StorefrontBrick = Color(0xFF6E4A38)
    val StorefrontBrickDark = Color(0xFF503428)
    val StorefrontBrickLight = Color(0xFF8A5F47)
    val StorefrontMortar = Color(0xFF3E2A22)
    val StorefrontTrim = Color(0xFFD8CDB4)
    val StorefrontSignRed = Color(0xFF8E2F2A)
    val StorefrontAwning = Color(0xFF7D2E2E)
    val StorefrontGlass = Color(0xFF1C2732)
    val StorefrontGlow = Color(0xFFE8B968)
    val WinterSkyTop = Color(0xFFAEBCC6)
    val WinterSkyBottom = Color(0xFFDDE5E8)
    val WinterSkyline = Color(0xFF93A2AD)
    val CautionTape = Color(0xFFD9B32C)
    val StreetSnow = Color(0xFFE8EEF1)
    val StreetSnowShadow = Color(0xFFC3D2DA)
    val DriedBlood = Color(0xFF4A2018)

    // Distinct tabletop standee colors for up to 5 players
    val PlayerStandeeColors: List<Color> = listOf(
        Color(0xFFC43B3B), // Crimson coat
        Color(0xFF2B7BB9), // Glacier cobalt
        Color(0xFF2F8A61), // Pine green
        Color(0xFFD18E28), // Lantern ochre
        Color(0xFF814BA6), // Dusk plum
    )

    // Item card illustration pigments
    val ItemSnowDrift = Color(0xFFE9EEF2)
    val ItemFoodSkyTop = Color(0xFF35424B)
    val ItemFoodSkyBottom = Color(0xFF6E7B72)
    val ItemFoodBody = Color(0xFFB8C1A6)
    val ItemFoodHighlight = Color(0xFFE5E9D6)
    val ItemFuelSkyTop = Color(0xFF3A342B)
    val ItemFuelSkyBottom = Color(0xFF6B5C46)
    val ItemFuelBody = Color(0xFFC0603A)
    val ItemFuelHighlight = Color(0xFFE8A075)
    val ItemMedicineSkyTop = Color(0xFF2F3F45)
    val ItemMedicineSkyBottom = Color(0xFF5C7B7B)
    val ItemMedicineBody = Color(0xFFDDE7E4)
    val ItemMedicineHighlight = Color(0xFFFFFFFF)
    val ItemWeaponSkyTop = Color(0xFF2C2F35)
    val ItemWeaponSkyBottom = Color(0xFF575B63)
    val ItemWeaponInk = Color(0xFF1A1D21)
    val ItemWeaponBody = Color(0xFF4A4F57)
    val ItemWeaponHighlight = Color(0xFF9AA2AC)
    val ItemToolSkyTop = Color(0xFF33403C)
    val ItemToolSkyBottom = Color(0xFF5D6F65)
    val ItemToolBody = Color(0xFF8A8F94)
    val ItemToolHighlight = Color(0xFFCED4D8)
    val ItemBulletSkyTop = Color(0xFF3B352C)
    val ItemBulletSkyBottom = Color(0xFF6E604A)
    val ItemBulletBody = Color(0xFFC9A24A)
    val ItemBulletHighlight = Color(0xFFF0DA9A)
    val ItemBulletGlow = Color(0xFFE3C270)
    val ItemSurvivorSkyTop = Color(0xFF30353F)
    val ItemSurvivorSkyBottom = Color(0xFF5F6874)
    val ItemSurvivorBody = Color(0xFF7A8A99)
    val ItemSurvivorHighlight = Color(0xFFBFC9D2)
    val ItemExperimentSkyTop = Color(0xFF2E2A3A)
    val ItemExperimentSkyBottom = Color(0xFF5D4E70)
    val ItemExperimentBody = Color(0xFF9ED7C4)
    val ItemExperimentHighlight = Color(0xFFD8F3E8)
    val ItemJunkSkyTop = Color(0xFF34312C)
    val ItemJunkSkyBottom = Color(0xFF645E54)
    val ItemJunkBody = Color(0xFF8C8478)
    val ItemJunkHighlight = Color(0xFFC4BCAE)

    // Illustrated survivor portrait pigments
    val PortraitSkyTop = Color(0xFF3A4A57)
    val PortraitSkyBottom = Color(0xFF8FA6B2)
    val PortraitSunGlow = Color(0xFFF3E3C3)
    val PortraitSnowMist = Color(0xFFE7EEF3)
    val PortraitEyeInk = Color(0xFF2A211C)
    val PortraitMouthInk = Color(0xFF5A3A32)

    val PortraitSkinTones: List<Color> = listOf(
        Color(0xFFF1C9A5),
        Color(0xFFE0AE83),
        Color(0xFFC68B63),
        Color(0xFF9A6A4A),
        Color(0xFF6F4A33),
    )

    val PortraitHairColors: List<Color> = listOf(
        Color(0xFF2B211C),
        Color(0xFF4A342A),
        Color(0xFF6E4A2E),
        Color(0xFF8C8C8C),
        Color(0xFFB9935A),
    )

    val PortraitCoatColors: List<Color> = listOf(
        Color(0xFF3E4A3A),
        Color(0xFF2F3D4A),
        Color(0xFF5A3E32),
        Color(0xFF3A3A3E),
        Color(0xFF6B5B45),
    )

    val PortraitScarfColors: List<Color> = listOf(
        Color(0xFF8E3B3B),
        Color(0xFF3C5C6B),
        Color(0xFF7A6A3A),
        Color(0xFF4A3C5A),
    )

    // Light-mode frosted overlay, focus pulse & bot action stage tokens
    val FrostedPulseSurfaceLight = Color(0xF6F4F9FD)
    val FrostedStageSurfaceLight = Color(0xFFF3F8FC)
    val FrostedStageInsetLight = Color(0xFFE3EEF6)
    val FrostedStageBorderLight = Color(0xFFB3CADB)
    val FrostedHeadlineInkLight = Color(0xFF102231)
    val FrostedSubtitleInkLight = Color(0xFF2D5976)
    val FrostedDetailInkLight = Color(0xFF335974)
    val FrostedTrackBlueLight = Color(0xFF2E6B8A)
    val FrostedMoveAccentLight = Color(0xFF256A8A)
    val FrostedCrimsonInkLight = Color(0xFF6B1019)
    val FrostedGoldInkLight = Color(0xFF6B4C08)
    val FrostedLocationInkLight = Color(0xFF1A3448)

    fun standeeColor(index: Int): Color =
        PlayerStandeeColors[Math.floorMod(index, PlayerStandeeColors.size)]
}
