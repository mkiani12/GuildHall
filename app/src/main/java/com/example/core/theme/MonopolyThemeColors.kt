package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Dedicated Vintage Gilded Parlor palette tokens for Monopoly Classic.
 * Centralized in `com.example.core.theme` to enforce zero hardcoded hex colors in UI composables.
 */
object MonopolyPalette {
    // Classic Atlantic City color groups — rich enamel parlor pigments
    val GroupBrown = Color(0xFF7D4827)
    val GroupLightBlue = Color(0xFF5FA6CF)
    val GroupPink = Color(0xFFC23D79)
    val GroupOrange = Color(0xFFDF7A1E)
    val GroupRed = Color(0xFFC42622)
    val GroupYellow = Color(0xFFE0B21E)
    val GroupGreen = Color(0xFF1A8254)
    val GroupDarkBlue = Color(0xFF1F4296)

    // Special space pigments
    val RailroadSlate = Color(0xFF332D2A)
    val UtilityBrass = Color(0xFF937338)
    val ChanceAmber = Color(0xFFD06A18)
    val CommunityChestTeal = Color(0xFF1D6E7D)
    val TaxCrimson = Color(0xFF992622)
    val JailIron = Color(0xFF433A34)
    val GoEmerald = Color(0xFF1B7650)
    val FreeParkingGold = Color(0xFFC9931E)

    // Heirloom Walnut Frame & Brass Hardware
    val BoardWoodOuter = Color(0xFF2B1810)
    val BoardWoodMid = Color(0xFF4A2B1B)
    val BoardWoodBevel = Color(0xFF6B4128)
    val BrassHighlight = Color(0xFFF6DC8E)
    val BrassMid = Color(0xFFD6A53B)
    val BrassDark = Color(0xFF8C641D)

    // Parlor Center Velvet Felt & Iconic Diagonal Ribbon
    val BoardCenterFeltLight = Color(0xFF1F4236)
    val BoardCenterFelt = Color(0xFF153128)
    val BoardCenterFeltDeep = Color(0xFF0D201A)
    val BoardFeltVignette = Color(0xFF081410)
    val BannerLacquerStart = Color(0xFFA81D1A)
    val BannerLacquerEnd = Color(0xFF7A1210)

    // Tactile Parchment Tiles & Grid
    val BoardTileParchmentLight = Color(0xFFFAF2E1)
    val BoardTileParchment = Color(0xFFF3E7CE)
    val BoardTileParchmentEdge = Color(0xFFE5D4B3)
    val BoardTileCornerLight = Color(0xFFF6E9CD)
    val BoardTileCorner = Color(0xFFEAD7B2)
    val BoardTileMortgaged = Color(0xFFD6C9B2)
    val BoardGridInk = Color(0xFF3A281E)
    val BoardFiligreeGold = Color(0xFFD9A93E)
    val BoardHighlightGlow = Color(0xFFF5CC58)
    val BoardTradeSelectBlue = Color(0xFF2E7BC7)

    // Special Vector Illustration Pigments
    val JailCellCopperLight = Color(0xFFEB984E)
    val JailCellCopper = Color(0xFFCA6B22)
    val CardDeckChestTop = Color(0xFF1F7484)
    val CardDeckChestEdge = Color(0xFF134853)
    val CardDeckChanceTop = Color(0xFFD26D1B)
    val CardDeckChanceEdge = Color(0xFF8A410E)
    val ElectricBulbGold = Color(0xFFF0BE3B)
    val WaterDropletTeal = Color(0xFF39A0BD)
    val DiamondFacetLight = Color(0xFFCDEEF7)
    val DiamondFacetDeep = Color(0xFF498DA8)

    // Miniature 3D Buildings, Dice & Tokens
    val HouseEmerald = Color(0xFF1D8852)
    val HouseRoofHighlight = Color(0xFF40B879)
    val HouseWallShadow = Color(0xFF105733)
    val HotelCrimson = Color(0xFFC2241F)
    val HotelRoofHighlight = Color(0xFFE54B45)
    val HotelWallShadow = Color(0xFF7D1411)
    val DiceIvory = Color(0xFFFCF6E8)
    val DiceIvoryShade = Color(0xFFE6D6B8)
    val DicePipInk = Color(0xFF231814)
    val DiceAceCrimson = Color(0xFFA81E1A)
    val MortgagedStampRed = Color(0xFF9E2622)
    val TokenSpecularWhite = Color(0xFFFFFFFF)
    val TokenShadowInk = Color(0xFF120B08)

    // Rent Heatmap Danger Scale, Wealth Chart & Table Popups
    val HeatmapLow = Color(0xFF1F9B65)
    val HeatmapModerate = Color(0xFFDF9820)
    val HeatmapHigh = Color(0xFFDC5A1E)
    val HeatmapLethal = Color(0xFFC62424)
    val WealthCashEmerald = Color(0xFF249464)
    val WealthEquityGold = Color(0xFFD8A236)
    val WealthBarTrack = Color(0xFF231915)
    val PopupGainGreen = Color(0xFF1D8A58)
    val PopupLossCrimson = Color(0xFFB82522)
    val BanterParchment = Color(0xFFFAF0DA)
    val BanterBorderBrass = Color(0xFFC89A3C)

    // 6 distinct gilded player colors (extends GuildHall's 5 ClanColors for 6P Monopoly)
    val PlayerSeatColors: List<Color> = listOf(
        Color(0xFFC42020), // 0: Crimson
        Color(0xFF1A7A5A), // 1: Emerald
        Color(0xFF1D569C), // 2: Sapphire
        Color(0xFFD48E10), // 3: Amber Gold
        Color(0xFF7A3285), // 4: Royal Plum
        Color(0xFF248582), // 5: Peacock Teal
    )

    fun seatColor(index: Int): Color =
        PlayerSeatColors[index.coerceIn(0, PlayerSeatColors.lastIndex)]
}
