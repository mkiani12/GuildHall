package com.example.games.shelem

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSuit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelemRulesTest {

    @Test
    fun specialCardsOutrankNormalTrumpsInTheCorrectOrder() {
        val barcode = ShelemCard.BARCODE
        val red = ShelemCard.JOKER_RED
        val black = ShelemCard.JOKER_BLACK
        val trumpAce = ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.ACE)
        val plays = listOf(
            ShelemPlay(0, trumpAce),
            ShelemPlay(1, black),
            ShelemPlay(2, red),
            ShelemPlay(3, barcode),
        )
        val winner = ShelemRulesText.trickWinner(
            plays = plays,
            leadSuit = ShelemSuit.SPADES,
            specialLead = false,
            trumpSuit = ShelemSuit.SPADES,
        )
        assertEquals(3, winner?.seat)
        assertEquals(25, barcode.points)
        assertEquals(20, red.points)
        assertEquals(15, black.points)
    }

    @Test
    fun barcodeIsOnlyDealtInFivePlayerTables() {
        val fourJoker = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.JOKERS,
        )
        val fiveJoker = ShelemRules(
            playerCount = ShelemPlayerCount.FIVE,
            deckVariant = ShelemDeckVariant.JOKERS,
        )
        assertFalse(ShelemDeck.cardsFor(fourJoker).any { it.id == ShelemCard.BARCODE.id })
        assertTrue(ShelemDeck.cardsFor(fiveJoker).any { it.id == ShelemCard.BARCODE.id })
        assertEquals(200, fourJoker.totalPoints)
        assertEquals(215, fiveJoker.totalPoints)
    }

    @Test
    fun customTablePointTotalsAndThresholdsAreExact() {
        val fourClassic = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC)
        val fourJoker = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
        val threeJoker = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS)
        val fiveJoker = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS)

        assertEquals(165, fourClassic.totalPoints)
        assertEquals(13, fourClassic.totalTrickCount)
        assertEquals(85, fourClassic.doubleNegativeCardThreshold)

        assertEquals(200, fourJoker.totalPoints)
        assertEquals(54, fourJoker.deckSize)
        assertEquals(6, fourJoker.widowSize)

        // Custom 3-player: 54 cards, 16 + 6 widow, 16 played tricks, no phantom discard trick.
        assertEquals(215, threeJoker.totalPoints)
        assertEquals(54, threeJoker.deckSize)
        assertEquals(16, threeJoker.cardsPerPlayer)
        assertEquals(6, threeJoker.widowSize)
        assertEquals(16, threeJoker.totalTrickCount)
        assertEquals(115, threeJoker.doubleNegativeOpponentThreshold)

        // Custom 5-player: 55 cards, 10 + 5 widow, Barcode, phantom discard trick.
        assertEquals(215, fiveJoker.totalPoints)
        assertEquals(55, fiveJoker.deckSize)
        assertEquals(10, fiveJoker.cardsPerPlayer)
        assertEquals(5, fiveJoker.widowSize)
        assertEquals(11, fiveJoker.totalTrickCount)
        assertNotNull(fiveJoker.totalPoints)
    }

    @Test
    fun cardIdsRoundTripForEveryCardIncludingSpecials() {
        val deck = ShelemDeck.cardsFor(
            ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
        )
        assertEquals(55, deck.size)
        deck.forEach { card ->
            assertEquals(card, ShelemCard.fromId(card.id))
        }
    }
}
