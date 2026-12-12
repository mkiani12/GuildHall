package com.example.core.theme

import androidx.compose.ui.graphics.Color

/**
 * Centralized tabletop felt, mahogany rail, gilded filigree, playing card stock,
 * and special-card pigments for Shelem (3–5 players).
 *
 * All UI chrome (lobbies, headers, dialogs, sheets, buttons) reads from [MaterialTheme.colorScheme]
 * and [LocalIsDarkTheme] for full GuildHall Light/Dark parity. Physical Persian emerald parlor
 * felt, gilded card faces, Joker/Barcode art, and table seat indicators read exclusively from
 * this palette so zero hardcoded hex colors exist inside Composables.
 */
object ShelemPalette {
    // Persian emerald parlor velvet felt (default) & alternate table finishes
    val EmeraldFeltDeep = Color(0xFF06271D)
    val EmeraldFeltMid = Color(0xFF0B3D2D)
    val EmeraldFeltLight = Color(0xFF135540)
    val EmeraldFeltHighlight = Color(0xFF1D6E54)
    val EmeraldFeltShadow = Color(0xFF03150F)

    // Alternate finishes preserved from ShelemTableTheme (all zero-loss customizable in Match Settings)
    val RoyalSapphireDeep = Color(0xFF0A1B33)
    val RoyalSapphireMid = Color(0xFF122E54)
    val RoyalSapphireLight = Color(0xFF1E4476)

    val PersianRubyDeep = Color(0xFF2B0B10)
    val PersianRubyMid = Color(0xFF47121A)
    val PersianRubyLight = Color(0xFF661D28)

    val ObsidianParlorDeep = Color(0xFF0F1317)
    val ObsidianParlorMid = Color(0xFF1A2028)
    val ObsidianParlorLight = Color(0xFF27303B)

    // Carved walnut / mahogany table rail & brass trim
    val WalnutRailDark = Color(0xFF1C100B)
    val WalnutRailMid = Color(0xFF2E1B12)
    val WalnutRailHighlight = Color(0xFF4B2E1E)
    val FiligreeGold = Color(0xFFE0B44C)
    val FiligreeGoldBright = Color(0xFFF6D67A)
    val FiligreeGoldMuted = Color(0xFF9C7B32)
    val BrassGlow = Color(0xFFFFE59A)

    // Luxury gilded parlor playing cards (warm ivory stock + ink)
    val CardIvoryTop = Color(0xFFFFFCF3)
    val CardIvoryBottom = Color(0xFFF3E8D0)
    val CardIvoryBorder = Color(0xFFD4BE8E)
    val CardIvoryInnerFrame = Color(0xFFC8A44D)
    val CardShadow = Color(0x99000000)

    // Classic alternate card finish (crisp linen)
    val CardLinenTop = Color(0xFFFFFFFF)
    val CardLinenBottom = Color(0xFFF1EFEA)
    val CardLinenBorder = Color(0xFFC7C2B8)

    // Midnight alternate card finish (gilded obsidian parlor deck)
    val CardObsidianTop = Color(0xFF232933)
    val CardObsidianBottom = Color(0xFF161A21)
    val CardObsidianBorder = Color(0xFFB59246)
    val CardObsidianInk = Color(0xFFF7EEDB)

    // Card back lacquer & filigree
    val CardBackCrimson = Color(0xFF6A1419)
    val CardBackEmerald = Color(0xFF0C3A2B)
    val CardBackNavy = Color(0xFF142A4A)
    val CardBackPattern = Color(0xFFE4BC5C)

    // Suit & special trump inks
    val SuitCrimson = Color(0xFFB81E24)
    val SuitCrimsonBright = Color(0xFFE33B42)
    val SuitObsidian = Color(0xFF16181D)
    val SuitCharcoal = Color(0xFF2B3038)

    // Special high-value Shelem cards
    val JokerBlackBg = Color(0xFF1A1E26)
    val JokerBlackAccent = Color(0xFFE8C468)
    val JokerRedBg = Color(0xFF541016)
    val JokerRedAccent = Color(0xFFFFD37A)
    val BarcodeBg = Color(0xFF102A3A)
    val BarcodeAccent = Color(0xFF5EEAD4)
    val BarcodeStripe = Color(0xFFF8E19C)

    // Tactical state indicators on the felt
    val LegalGlowGold = Color(0xFFFFD66B)
    val SelectedLiftCyan = Color(0xFF5CE1B8)
    val DeclarerCrownGold = Color(0xFFF5C451)
    val PartnerEmerald = Color(0xFF34D399)
    val DefenderRose = Color(0xFFE8606A)
    val DoubleNegDanger = Color(0xFFE03E47)
    val DoubleNegSafe = Color(0xFF34D399)
    val DoubleNegWarn = Color(0xFFF5A623)
    val AlertBrokenBg = Color(0xEE5C1219)
    val AlertDoubleBg = Color(0xF57A0B14)

    // Optional Freezing ("Yakh") rule frost accents
    val FrozenIceAccent = Color(0xFF7DD3FC)
    val FrozenIceBg = Color(0xCC0C2E42)
    val FrozenIceBorder = Color(0xCC38BDF8)

    // Auction bidding plaques (bold leader vs visible prior bids)
    val BidLeaderBg = Color(0xFFF5C451)
    val BidLeaderText = Color(0xFF1A1206)
    val BidPriorBg = Color(0xD90E2E24)

    // Royal Amethyst Persian Carpet atmosphere & vignette
    val RoyalCarpetBase = Color(0xFF1F0C2E)
    val RoyalCarpetPlumGlow = Color(0x55471968)
    val RoyalCarpetVignette = Color(0xB810051A)

    // Opaque playable-card bold emphasis tokens (zero alpha transparency on unplayable cards)
    val PlayableCardTopSheen = Color(0xFFFFE28A)
    val PlayableCardGlowShadow = Color(0xCCFFD66B)
    val UnplayableCardMutedBorder = Color(0xFF9E927B)
    val UnplayableCardScrim = Color(0xFF0A080C)

    // Scrims & translucent table surfaces
    val HudPillDark = Color(0xCC071C15)
    val HudPillBorder = Color(0x88E0B44C)
    val DockGlassBg = Color(0xEA081E17)
    val OverlayScrim = Color(0xB804100C)
    val HandoverScrim = Color(0xF5051610)
    val SeatCardIdle = Color(0xCC0A251C)
    val SeatCardActive = Color(0xE6144232)
    val SeatCardPassed = Color(0x99121B18)

    // Distinct 5-seat ring accents (for 3P, 4P, 5P)
    val SeatAccents: List<Color> = listOf(
        Color(0xFFF5C451), // Seat 0 - Royal Gold
        Color(0xFF34D399), // Seat 1 - Persian Jade
        Color(0xFF60A5FA), // Seat 2 - Lapis Azure
        Color(0xFFF472B6), // Seat 3 - Rose Quartz
        Color(0xFFA78BFA), // Seat 4 - Imperial Amethyst
    )

    fun seatAccent(seatIndex: Int): Color =
        SeatAccents[Math.floorMod(seatIndex, SeatAccents.size)]
}
