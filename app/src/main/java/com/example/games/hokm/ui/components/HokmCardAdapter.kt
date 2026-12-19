package com.example.games.hokm.ui.components

import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmSuit
import com.example.core.cards.GuildCardKind as ShelemCardKind
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.GuildRank as ShelemRank
import com.example.core.cards.GuildSuit as ShelemSuit

/**
 * Maps Hokm standard 52-card objects to GuildHall's luxury Persian Royal Court
 * playing card renderer (Shah / Bibi / Sarbaz portraits, opaque bold legal highlights,
 * and smooth spring-animated two-row / single-row hand layout).
 */
fun HokmSuit.toShelemSuit(): ShelemSuit = when (this) {
    HokmSuit.CLUBS -> ShelemSuit.CLUBS
    HokmSuit.DIAMONDS -> ShelemSuit.DIAMONDS
    HokmSuit.HEARTS -> ShelemSuit.HEARTS
    HokmSuit.SPADES -> ShelemSuit.SPADES
}

fun HokmRank.toShelemRank(): ShelemRank = when (this) {
    HokmRank.TWO -> ShelemRank.TWO
    HokmRank.THREE -> ShelemRank.THREE
    HokmRank.FOUR -> ShelemRank.FOUR
    HokmRank.FIVE -> ShelemRank.FIVE
    HokmRank.SIX -> ShelemRank.SIX
    HokmRank.SEVEN -> ShelemRank.SEVEN
    HokmRank.EIGHT -> ShelemRank.EIGHT
    HokmRank.NINE -> ShelemRank.NINE
    HokmRank.TEN -> ShelemRank.TEN
    HokmRank.JACK -> ShelemRank.JACK
    HokmRank.QUEEN -> ShelemRank.QUEEN
    HokmRank.KING -> ShelemRank.KING
    HokmRank.ACE -> ShelemRank.ACE
}

fun HokmCard.toRenderCard(): ShelemCard = ShelemCard(
    id = id,
    kind = ShelemCardKind.STANDARD,
    suit = suit.toShelemSuit(),
    rank = rank.toShelemRank(),
)
