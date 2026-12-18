package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Vintage Gilded Nautical Cartography palette for Catan Classic in GuildHall.
 * Centralized here so all Catan UI composables contain zero hardcoded hex literals.
 */
object CatanPalette {
    // Deep nautical ocean & heirloom sea chart tones
    val OceanDeep = Color(0xFF0A243A)
    val OceanMid = Color(0xFF123856)
    val OceanShallow = Color(0xFF1D5275)
    val OceanCurrentLine = Color(0xFF2B6B91)
    val OceanCoastalFoam = Color(0xFF8BC4D8)
    val CompassGold = Color(0xFFD9AE4E)
    val CompassGoldMuted = Color(0xFF8C6B2D)
    val BrassFrameOuter = Color(0xFF3E2914)
    val BrassFrameInner = Color(0xFFC59636)
    val SandCoastBorder = Color(0xFFD9C396)

    // 6 Terrain Biome Pigments (fill, highlight, detail ink)
    val ForestFill = Color(0xFF1F4E35)
    val ForestHighlight = Color(0xFF2E6B47)
    val ForestCanopy = Color(0xFF123422)

    val HillsFill = Color(0xFF9C462A)
    val HillsHighlight = Color(0xFFC0613E)
    val HillsDetail = Color(0xFF6A2916)

    val PastureFill = Color(0xFF5D8F3E)
    val PastureHighlight = Color(0xFF7CB253)
    val PastureDetail = Color(0xFF3F6828)

    val FieldsFill = Color(0xFFC99628)
    val FieldsHighlight = Color(0xFFE5B94A)
    val FieldsDetail = Color(0xFF8F6412)

    val MountainsFill = Color(0xFF56606C)
    val MountainsHighlight = Color(0xFF768291)
    val MountainsSnow = Color(0xFFEAEEF2)

    val DesertFill = Color(0xFFCFA972)
    val DesertHighlight = Color(0xFFE4C692)
    val DesertDetail = Color(0xFF9F7A46)

    val GoldRiverFill = Color(0xFFB5821A)
    val GoldRiverHighlight = Color(0xFFF6D265)
    val GoldRiverWater = Color(0xFF287C9C)
    val GoldRiverShimmer = Color(0xFFFFF2B2)

    // Resource Card & Badge Accents
    val ResLumber = Color(0xFF225C3B)
    val ResBrick = Color(0xFFA94326)
    val ResWool = Color(0xFF5E943D)
    val ResGrain = Color(0xFFC9911D)
    val ResOre = Color(0xFF535E6B)

    // Embossed Number Chits & Harbors
    val ChitParchment = Color(0xFFF6EBD2)
    val ChitBorder = Color(0xFF8A6938)
    val ChitInk = Color(0xFF231710)
    val ChitHotRed = Color(0xFFB71C1C)
    val HarborDockWood = Color(0xFF6B4728)
    val HarborSailIvory = Color(0xFFFBF4E4)
    val ShipHullDark = Color(0xFF432814)
    val ShipHullTrim = Color(0xFFB38232)
    val ShipSailShade = Color(0xFFE4D3B1)
    val ShipWakeFoam = Color(0xFFBCE6F2)
    val HarborActiveAura = Color(0xFFFFD86B)
    val HarborMasterTeal = Color(0xFF1F8E8A)

    // Robber Figurine, Longest Road Glow, Pip Heatmap & Pin Confirmation
    val RobberBody = Color(0xFF241E24)
    val RobberRim = Color(0xFF8E7B90)
    val RobberGlow = Color(0xFFE53935)
    val LegalBuildGlow = Color(0xFFFFD54F)
    val LegalBuildFill = Color(0xFF2A1D0A)
    val RolledHexHalo = Color(0xFFFFE082)
    val LongestRoadGlow = Color(0xFFFFD54F)
    val LongestRoadCore = Color(0xFFFFF3C4)
    val HeatmapPeak = Color(0xFF27C281)
    val HeatmapHigh = Color(0xFFE9B93B)
    val HeatmapMedium = Color(0xFFD97828)
    val HeatmapLow = Color(0xFF6B7B8C)
    val PinConfirmBrass = Color(0xFFFFE082)
    val WeatherCloudMist = Color(0xFFE6F4FA)
    val DiceIvory = Color(0xFFFAF2DF)
    val DiceIvoryEdge = Color(0xFFCBB68E)
    val DicePipInk = Color(0xFF1F1611)
    val DiceCrimson = Color(0xFFA82020)

    // Development Card Types
    val DevKnightAccent = Color(0xFF8E2424)
    val DevVictoryAccent = Color(0xFFC5931E)
    val DevProgressAccent = Color(0xFF1F6E54)

    // Parlor UI Surfaces & Badges
    val RailSurface = Color(0xFF191311)
    val RailSurfaceDeep = Color(0xFF120D0B)
    val RailCardSurface = Color(0xFF241B18)
    val RailCardElevated = Color(0xFF2F231F)
    val ParlorParchment = Color(0xFFF5E9D0)
    val ParlorParchmentLight = Color(0xFFFCF4E2)
    val ParlorParchmentDeep = Color(0xFFE7D4AE)
    val ParlorParchmentCard = Color(0xFFF0DFBC)
    val ParlorInk = Color(0xFF231712)
    val ParlorSepiaSubtext = Color(0xFF624933)
    val ParlorBrassRule = Color(0xFFA97C32)
    val WaxSealCrimson = Color(0xFF9C1D1D)
    val WaxSealCrimsonDeep = Color(0xFF6B1010)
    val WaxSealGold = Color(0xFFF3CF72)
    val WarmIvory = Color(0xFFF6EFE2)
    val WarmSubtext = Color(0xFFCBBBA4)
    val PositiveEmerald = Color(0xFF2E8B63)
    val PositiveEmeraldDark = Color(0xFF1A5A3E)
    val WarningAmber = Color(0xFFD98B26)
    val DangerCrimson = Color(0xFFC93A3A)
    val OceanWaveGlint = Color(0xFF4C8FB3)
    val WoodTrunk = Color(0xFF4A2E19)
    val HexInnerShadow = Color(0xFF0E0A07)
    val HexTopSpecular = Color(0xFFFFF4D6)

    // Robber Raid Shockwave, Knight Charge & Table Popups
    val RaidShockwaveCrimson = Color(0xFFE53935)
    val RaidShadowWash = Color(0xFF1A0A0D)
    val KnightLanceGold = Color(0xFFFFE082)
    val KnightCrestRoyal = Color(0xFF1F4E8C)
    val KnightBannerDeep = Color(0xFF12253E)
    val PopupGainEmerald = Color(0xFF258E62)
    val PopupRaidCrimson = Color(0xFFC93434)
    val BanterCardBg = Color(0xFF1E1612)

    // 6 Player Piece Colors (high contrast on terrain — supports 3-6 player games)
    val PlayerPieceColors = listOf(
        Color(0xFFD32F2F), // 0: Crimson
        Color(0xFF1E6BB8), // 1: Royal Sapphire
        Color(0xFFE09F1F), // 2: Burnished Amber
        Color(0xFFF3ECE0), // 3: Carved Ivory
        Color(0xFF7B3FA0), // 4: Imperial Violet
        Color(0xFF198A7E), // 5: Verdigris Teal
    )

    val PlayerPieceBorderColors = listOf(
        Color(0xFF5C0B0B),
        Color(0xFF0A2A4D),
        Color(0xFF5B3B05),
        Color(0xFF3E3026),
        Color(0xFF331447),
        Color(0xFF0A3C37),
    )

    fun playerPieceColor(colorIndex: Int): Color =
        PlayerPieceColors[colorIndex.coerceIn(0, PlayerPieceColors.lastIndex)]

    fun playerPieceBorder(colorIndex: Int): Color =
        PlayerPieceBorderColors[colorIndex.coerceIn(0, PlayerPieceBorderColors.lastIndex)]
}
