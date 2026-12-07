package com.example.core.theme

import androidx.compose.ui.graphics.Color

// GuildHall Global Vintage Lacquer, Imperial Jade & Burnished Gold Palette
val LacquerRed = Color(0xFFA31C1C)
val LacquerRedDark = Color(0xFF7D1111)
val LacquerRedContainer = Color(0xFFF6D6D2)
val OnLacquerRed = Color(0xFFFFF8EE)

val ImperialJade = Color(0xFF1B6B52)
val ImperialJadeLight = Color(0xFF2B8A6B)
val ImperialJadeContainer = Color(0xFFCDE9DE)
val OnImperialJade = Color(0xFFF4FBF8)

val BurnishedGold = Color(0xFFC9931A)
val BurnishedGoldBright = Color(0xFFE7B842)
val BurnishedGoldContainer = Color(0xFFF7E7BE)
val OnBurnishedGold = Color(0xFF241800)

val RicePaperBackground = Color(0xFFF6EFE2)
val ParchmentSurface = Color(0xFFEFE5D2)
val IvoryCardSurface = Color(0xFFFBF7EF)
val ArchivalStone = Color(0xFFE3D5BC)
val HairlineSepia = Color(0xFFD0BFA0)

val MahoganyInk = Color(0xFF1D1412)
val EspressoText = Color(0xFF2A1D19)
val MutedSepiaText = Color(0xFF6B584C)

// Physical Tabletop Board Pigments
val BoardWoodFrame = Color(0xFF2C1B15)
val BoardWoodHighlight = Color(0xFF472C22)
val StreetAsphalt = Color(0xFF3E3A36)
val StreetAsphaltLight = Color(0xFF4D4842)
val StreetCenterlineYellow = Color(0xFFD9B45A)
val SidewalkSandstone = Color(0xFFE7DAC2)
val SidewalkBevelShadow = Color(0xFFC0AE8E)
val ColumbusParkGrass = Color(0xFF537B50)
val ColumbusParkFoliage = Color(0xFF3A5E39)
val ChathamPlazaStone = Color(0xFFC9B99B)

// Dark-tabletop chrome tones
val DarkLacquerBg = Color(0xFF160F0E)
val DarkLacquerSurface = Color(0xFF221816)
val DarkLacquerSurfaceVariant = Color(0xFF30221E)
val DarkOutlineSepia = Color(0xFF5A483E)
val DarkOutlineVariantSepia = Color(0xFF3E302A)
val DarkGoldContainer = Color(0xFF3D2D12)
val WarmIvoryText = Color(0xFFF5EBDC)
val WarmSepiaSubtext = Color(0xFFCBBAA6)
val LacquerRedBright = Color(0xFFE04B46)
val LacquerRedDarkContainer = Color(0xFF5D1717)
val ImperialJadeBright = Color(0xFF34A681)
val ImperialJadeDarkContainer = Color(0xFF154737)
val DarkOnSecondaryDeep = Color(0xFF062118)

// 5 High-Contrast Clan Colors (Colorblind-considered)
val ClanColors = listOf(
    Color(0xFFB71C1C), // 0: Crimson Dragon
    Color(0xFF1B6B52), // 1: Imperial Jade
    Color(0xFF1D4E89), // 2: Harbor Cobalt
    Color(0xFFC4840E), // 3: Ochre Gold
    Color(0xFF6A2C70), // 4: Orchid Plum
)

val ClanNames = listOf(
    "Crimson",
    "Jade",
    "Cobalt",
    "Gold",
    "Plum",
)

fun clanColor(colorIndex: Int): Color {
    return ClanColors[colorIndex.coerceIn(0, ClanColors.lastIndex)]
}
