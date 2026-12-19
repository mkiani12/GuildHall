package com.example.games.hearts.ui.components

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import com.example.core.cards.GuildCardKind as ShelemCardKind
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.GuildRank as ShelemRank
import com.example.core.cards.GuildSuit as ShelemSuit

/**
 * Maps standard 52-card Hearts objects to GuildHall's luxury Persian Royal Court
 * playing card renderer (100% opaque faces, bold gilded legal highlight, smooth
 * spring-animated two-row / single-row hand layout).
 */
fun HeartsSuit.toShelemSuit(): ShelemSuit = when (this) {
    HeartsSuit.CLUBS -> ShelemSuit.CLUBS
    HeartsSuit.DIAMONDS -> ShelemSuit.DIAMONDS
    HeartsSuit.HEARTS -> ShelemSuit.HEARTS
    HeartsSuit.SPADES -> ShelemSuit.SPADES
}

fun HeartsRank.toShelemRank(): ShelemRank = when (this) {
    HeartsRank.ZERO -> ShelemRank.TWO
    HeartsRank.TWO -> ShelemRank.TWO
    HeartsRank.THREE -> ShelemRank.THREE
    HeartsRank.FOUR -> ShelemRank.FOUR
    HeartsRank.FIVE -> ShelemRank.FIVE
    HeartsRank.SIX -> ShelemRank.SIX
    HeartsRank.SEVEN -> ShelemRank.SEVEN
    HeartsRank.EIGHT -> ShelemRank.EIGHT
    HeartsRank.NINE -> ShelemRank.NINE
    HeartsRank.TEN -> ShelemRank.TEN
    HeartsRank.JACK -> ShelemRank.JACK
    HeartsRank.QUEEN -> ShelemRank.QUEEN
    HeartsRank.KING -> ShelemRank.KING
    HeartsRank.ACE -> ShelemRank.ACE
}

fun HeartsCard.toRenderCard(): ShelemCard = when {
    isBlackJokerClubZero -> ShelemCard(
        id = id,
        kind = ShelemCardKind.JOKER_BLACK,
        suit = ShelemSuit.CLUBS,
        rank = null,
    )
    isRedJokerDiamondZero -> ShelemCard(
        id = id,
        kind = ShelemCardKind.JOKER_RED,
        suit = ShelemSuit.DIAMONDS,
        rank = null,
    )
    else -> ShelemCard(
        id = id,
        kind = ShelemCardKind.STANDARD,
        suit = suit.toShelemSuit(),
        rank = rank.toShelemRank(),
    )
}
