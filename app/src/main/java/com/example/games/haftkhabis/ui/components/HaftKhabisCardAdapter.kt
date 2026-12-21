package com.example.games.haftkhabis.ui.components

import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.example.core.cards.GuildCardKind as ShelemCardKind
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.GuildRank as ShelemRank
import com.example.core.cards.GuildSuit as ShelemSuit

fun HaftKhabisSuit.toShelemSuit(): ShelemSuit = when (this) {
    HaftKhabisSuit.CLUBS -> ShelemSuit.CLUBS
    HaftKhabisSuit.DIAMONDS -> ShelemSuit.DIAMONDS
    HaftKhabisSuit.HEARTS -> ShelemSuit.HEARTS
    HaftKhabisSuit.SPADES -> ShelemSuit.SPADES
}

fun HaftKhabisRank.toShelemRank(): ShelemRank = when (this) {
    HaftKhabisRank.TWO -> ShelemRank.TWO
    HaftKhabisRank.THREE -> ShelemRank.THREE
    HaftKhabisRank.FOUR -> ShelemRank.FOUR
    HaftKhabisRank.FIVE -> ShelemRank.FIVE
    HaftKhabisRank.SIX -> ShelemRank.SIX
    HaftKhabisRank.SEVEN -> ShelemRank.SEVEN
    HaftKhabisRank.EIGHT -> ShelemRank.EIGHT
    HaftKhabisRank.NINE -> ShelemRank.NINE
    HaftKhabisRank.TEN -> ShelemRank.TEN
    HaftKhabisRank.JACK -> ShelemRank.JACK
    HaftKhabisRank.QUEEN -> ShelemRank.QUEEN
    HaftKhabisRank.KING -> ShelemRank.KING
    HaftKhabisRank.ACE -> ShelemRank.ACE
}

fun HaftKhabisCard.toRenderCard(): ShelemCard = ShelemCard(
    id = id,
    kind = ShelemCardKind.STANDARD,
    suit = suit.toShelemSuit(),
    rank = rank.toShelemRank(),
)
