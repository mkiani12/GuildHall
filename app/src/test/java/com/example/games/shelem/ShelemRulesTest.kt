package com.example.games.shelem

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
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
    fun targetScoresScaleWithTheTablePointPool() {
        // 2x / 4x / 6x the live points: a joker table carries 35 more points than classic,
        // so its long match is 1200 on four players instead of 990.
        assertEquals(
            listOf(330, 660, 990),
            ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC).recommendedTargetScores,
        )
        assertEquals(
            listOf(400, 800, 1200),
            ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS).recommendedTargetScores,
        )
        assertEquals(
            listOf(350, 700, 1050),
            ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.CLASSIC).recommendedTargetScores,
        )
        assertEquals(
            listOf(430, 860, 1290),
            ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS).recommendedTargetScores,
        )
        assertEquals(
            listOf(360, 720, 1080),
            ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.CLASSIC).recommendedTargetScores,
        )
        assertEquals(
            listOf(430, 860, 1290),
            ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS).recommendedTargetScores,
        )
    }

    @Test
    fun fourPlayerOpeningBidFollowsTheDeckWhileThreeAndFiveStayConfigurable() {
        val fourClassic = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC)
        val fourJokers = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
        assertEquals(100, fourClassic.minimumBid)
        assertEquals(120, fourJokers.minimumBid)
        assertEquals(listOf(120, 125, 130), fourJokers.validBidAmounts.take(3))

        // A lobby value never leaks into a four-player table.
        val fourWithLobbyValue = ShelemRules(
            ShelemPlayerCount.FOUR,
            ShelemDeckVariant.JOKERS,
            startingBid = 95,
        )
        assertEquals(120, fourWithLobbyValue.minimumBid)

        // Three- and five-player tables still honour the configured value.
        assertEquals(
            110,
            ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS, startingBid = 110).minimumBid,
        )
        assertEquals(
            105,
            ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS, startingBid = 105).minimumBid,
        )
    }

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
        assertEquals(105, fourJoker.doubleNegativeDefendingThreshold)

        // Custom 3-player: 54 cards, 16 + 6 widow, 16 played tricks, no phantom discard trick.
        assertEquals(215, threeJoker.totalPoints)
        assertEquals(54, threeJoker.deckSize)
        assertEquals(16, threeJoker.cardsPerPlayer)
        assertEquals(6, threeJoker.widowSize)
        assertEquals(16, threeJoker.totalTrickCount)
        assertEquals(110, threeJoker.doubleNegativeOpponentThreshold)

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

    @Test
    fun playerSortedHandGroupsBySuitAceDownToTwoWithSpecialsFirst() {
        val unsorted = listOf(
            ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TWO),
            ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.KING),
            ShelemCard.JOKER_BLACK,
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.FIVE),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.ACE),
            ShelemCard.BARCODE,
            ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE),
            ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.QUEEN),
            ShelemCard.JOKER_RED,
            ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TEN),
            ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.JACK),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.KING),
        )
        val player = com.example.games.shelem.model.ShelemPlayer(
            seat = 0,
            id = "p0",
            name = "Kiana",
            teamId = 0,
            hand = unsorted,
        )
        assertEquals(
            listOf(
                ShelemCard.BARCODE.id,
                ShelemCard.JOKER_RED.id,
                ShelemCard.JOKER_BLACK.id,
                ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.ACE).id,
                ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.KING).id,
                ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.FIVE).id,
                ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE).id,
                ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.KING).id,
                ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.QUEEN).id,
                ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.JACK).id,
                ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TEN).id,
                ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TWO).id,
            ),
            player.sortedHand.map { it.id },
        )
    }

    @Test
    fun specialCardsNeverSatisfyFollowSuitAndOnlyLedSuitIsLegal() {
        val ledSuit = ShelemSuit.HEARTS
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val clubTwo = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)
        val hand = listOf(ShelemCard.JOKER_BLACK, ShelemCard.JOKER_RED, heartAce, clubTwo)

        assertTrue(ShelemRulesText.mustFollowSuit(hand, ledSuit, specialLead = false))
        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(ShelemCard.JOKER_BLACK, hand, ledSuit, specialLead = false),
        )
        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(ShelemCard.JOKER_RED, hand, ledSuit, specialLead = false),
        )
        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(clubTwo, hand, ledSuit, specialLead = false),
        )
        assertTrue(
            ShelemRulesText.canPlayOnLedTrick(heartAce, hand, ledSuit, specialLead = false),
        )
        assertEquals(
            listOf(heartAce.id),
            ShelemRulesText.legalFollowCards(hand, ledSuit, specialLead = false).map { it.id },
        )
    }

    @Test
    fun specialsFollowATrickLedInTrumpButNotInAnotherSuit() {
        val spadeKing = ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.KING)
        val heartTwo = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.TWO)
        val hand = listOf(ShelemCard.JOKER_RED, spadeKing, heartTwo)

        // Spades are trump: leading a spade means a joker is a legal trump follow.
        assertTrue(
            ShelemRulesText.canPlayOnLedTrick(
                ShelemCard.JOKER_RED,
                hand,
                ShelemSuit.SPADES,
                specialLead = false,
                trumpSuit = ShelemSuit.SPADES,
            ),
        )
        assertEquals(
            listOf(ShelemCard.JOKER_RED.id, spadeKing.id).sorted(),
            ShelemRulesText.legalFollowCards(
                hand,
                ShelemSuit.SPADES,
                specialLead = false,
                trumpSuit = ShelemSuit.SPADES,
            ).map { it.id }.sorted(),
        )

        // Leading a non-trump suit still forces the suit: the joker stays out.
        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(
                ShelemCard.JOKER_RED,
                hand,
                ShelemSuit.HEARTS,
                specialLead = false,
                trumpSuit = ShelemSuit.SPADES,
            ),
        )
    }

    @Test
    fun voidHandCanPlaySpecialAndSpecialLedTricksAllowAnything() {
        val clubTwo = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)
        val voidHand = listOf(ShelemCard.JOKER_BLACK, clubTwo)
        assertFalse(ShelemRulesText.mustFollowSuit(voidHand, ShelemSuit.HEARTS, specialLead = false))
        assertTrue(
            ShelemRulesText.canPlayOnLedTrick(ShelemCard.JOKER_BLACK, voidHand, ShelemSuit.HEARTS, specialLead = false),
        )
        assertEquals(voidHand, ShelemRulesText.legalFollowCards(voidHand, ShelemSuit.HEARTS, false))

        // A special-led trick has no led suit, so any card may follow.
        val freeHand = listOf(ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE), ShelemCard.JOKER_RED)
        assertFalse(ShelemRulesText.mustFollowSuit(freeHand, leadSuit = null, specialLead = true))
        assertTrue(ShelemRulesText.canPlayOnLedTrick(ShelemCard.JOKER_RED, freeHand, null, specialLead = true))
        assertEquals(freeHand, ShelemRulesText.legalFollowCards(freeHand, null, specialLead = true))
    }

    @Test
    fun fivePlayerBarcodeNeverSatisfiesFollowSuit() {
        val spadeTen = ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TEN)
        val clubTwo = ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)
        val hand = listOf(ShelemCard.BARCODE, spadeTen, clubTwo)

        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(ShelemCard.BARCODE, hand, ShelemSuit.SPADES, specialLead = false),
        )
        assertEquals(
            listOf(spadeTen.id),
            ShelemRulesText.legalFollowCards(hand, ShelemSuit.SPADES, specialLead = false).map { it.id },
        )

        // Void in the led suit: the Barcode is a legal special play.
        val voidHand = listOf(ShelemCard.BARCODE, clubTwo)
        assertTrue(
            ShelemRulesText.canPlayOnLedTrick(ShelemCard.BARCODE, voidHand, ShelemSuit.SPADES, specialLead = false),
        )
    }

    @Test
    fun aSpecialCardWithAStraySuitStillNeverFollows() {
        // Defensive rule: decoded/legacy states must not let a special card
        // masquerade as the led suit just because it carries a suit id.
        val straySuitJoker = ShelemCard(
            id = "JOKER_RED_STRAY",
            kind = ShelemCardKind.JOKER_RED,
            suit = ShelemSuit.HEARTS,
        )
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val hand = listOf(straySuitJoker, heartAce)

        assertTrue(ShelemRulesText.mustFollowSuit(hand, ShelemSuit.HEARTS, specialLead = false))
        assertFalse(
            ShelemRulesText.canPlayOnLedTrick(straySuitJoker, hand, ShelemSuit.HEARTS, specialLead = false),
        )
        assertEquals(
            listOf(heartAce.id),
            ShelemRulesText.legalFollowCards(hand, ShelemSuit.HEARTS, specialLead = false).map { it.id },
        )
    }

    @Test
    fun openingLeadMustBeSuitCardUnlesFivePlayerSoloDeclaredHokm() {
        val heartAce = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE)
        val spadeTwo = ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TWO)
        val hand = listOf(ShelemCard.JOKER_BLACK, heartAce, spadeTwo)

        // Normal table: Hokm is not declared, so only a suit card may open.
        assertFalse(ShelemRulesText.canLeadOpening(ShelemCard.JOKER_BLACK, hand, declaredTrumpSuit = null))
        assertTrue(ShelemRulesText.canLeadOpening(heartAce, hand, declaredTrumpSuit = null))

        // Five-player solo: lead the declared Hokm when held.
        assertTrue(ShelemRulesText.canLeadOpening(spadeTwo, hand, declaredTrumpSuit = ShelemSuit.SPADES))
        assertFalse(ShelemRulesText.canLeadOpening(heartAce, hand, declaredTrumpSuit = ShelemSuit.SPADES))
        assertFalse(ShelemRulesText.canLeadOpening(ShelemCard.JOKER_BLACK, hand, declaredTrumpSuit = ShelemSuit.SPADES))

        // A solo declarer void in the declared Hokm may open with anything.
        val voidHokm = listOf(ShelemCard.JOKER_BLACK, heartAce)
        assertTrue(ShelemRulesText.canLeadOpening(ShelemCard.JOKER_BLACK, voidHokm, ShelemSuit.SPADES))
    }

    @Test
    fun freezeRuleZeroesDefendingPointsAtGoalMinus200WhileAllowingDeclaringAndPenalties() {
        val rules4p = ShelemRules(
            playerCount = ShelemPlayerCount.FOUR,
            deckVariant = ShelemDeckVariant.CLASSIC,
            targetScore = 1000,
            freezeRuleEnabled = true,
        )
        assertEquals(800, rules4p.freezeThreshold)
        assertFalse(rules4p.isFrozen(795))
        assertTrue(rules4p.isFrozen(800))

        // Build a deterministic 4P final trick state where Team 1 (defending) is frozen at 820
        val cfg4p = com.example.games.shelem.model.ShelemLobbyConfig(
            rules = rules4p,
            seats = List(4) { i ->
                com.example.games.shelem.model.ShelemSeatDraft(id = "p$i", name = "P$i", isBot = false)
            },
            mode = com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY,
        )
        var state = com.example.games.shelem.engine.ShelemEngine.createMatch(cfg4p, "freeze_4p", random = kotlin.random.Random(101))
        val declarer = state.bidding!!.currentSeat
        val declaringTeam = declarer % 2
        val defendingTeam = 1 - declaringTeam
        state = com.example.games.shelem.engine.ShelemEngine.placeBid(state, declarer, 110).state
        var guard = 0
        while (state.phase == com.example.games.shelem.model.ShelemPhase.BIDDING && guard++ < 15) {
            val s = state.currentSeat ?: break
            if (s == declarer) break
            state = com.example.games.shelem.engine.ShelemEngine.passBid(state, s).state
        }
        state = com.example.games.shelem.engine.ShelemEngine.discardWidow(
            state,
            declarer,
            com.example.games.shelem.engine.ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        // Burial now starts play directly; the first suit lead names Hokm.
        assertEquals(com.example.games.shelem.model.ShelemPhase.PLAYING, state.phase)
        assertTrue(state.firstLeadPending)
        assertTrue(state.trumpSuit == null)

        // Place defendingTeam at 820 (frozen!) and declaringTeam at 400
        val preScores = MutableList(2) { 400 }
        preScores[defendingTeam] = 820
        state = state.copy(teamScores = preScores)

        // Play all tricks out
        guard = 0
        while (state.phase == com.example.games.shelem.model.ShelemPhase.PLAYING && guard++ < 200) {
            val s = state.currentSeat ?: break
            val card = com.example.games.shelem.engine.ShelemBotEngine.chooseCard(state, s, kotlin.random.Random(202)) ?: break
            state = com.example.games.shelem.engine.ShelemEngine.playCard(state, s, card).state
        }
        val summary = state.lastRoundSummary!!
        // Defending team was frozen so defending points must not be added (0 delta)
        assertEquals(0, summary.teamScoreDelta[defendingTeam])
        assertEquals(820, state.teamScore(defendingTeam))
        assertEquals(defendingTeam, summary.frozenBlockedTeam)
        // Declaring team delta must still be non-zero (either made or penalized)
        assertTrue(summary.teamScoreDelta[declaringTeam] != 0)

        // Now test 5P: frozen partner on declaring side STILL scores, while frozen defender gets 0
        val rules5p = ShelemRules(
            playerCount = ShelemPlayerCount.FIVE,
            deckVariant = ShelemDeckVariant.JOKERS,
            targetScore = 1000,
            freezeRuleEnabled = true,
        )
        val cfg5p = com.example.games.shelem.model.ShelemLobbyConfig(
            rules = rules5p,
            seats = List(5) { i ->
                com.example.games.shelem.model.ShelemSeatDraft(id = "f$i", name = "F$i", isBot = false)
            },
            mode = com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY,
        )
        var s5 = com.example.games.shelem.engine.ShelemEngine.createMatch(cfg5p, "freeze_5p", random = kotlin.random.Random(303))
        val dec5 = s5.bidding!!.currentSeat
        val partner5 = (dec5 + 1) % 5
        val frozenDefender5 = (dec5 + 2) % 5
        s5 = com.example.games.shelem.engine.ShelemEngine.placeBid(s5, dec5, 100).state
        guard = 0
        while (s5.phase == com.example.games.shelem.model.ShelemPhase.BIDDING && guard++ < 15) {
            val s = s5.currentSeat ?: break
            if (s == dec5) break
            s5 = com.example.games.shelem.engine.ShelemEngine.passBid(s5, s).state
        }
        s5 = com.example.games.shelem.engine.ShelemEngine.proposePartner(s5, dec5, partner5).state
        s5 = com.example.games.shelem.engine.ShelemEngine.respondPartner(s5, partner5, true).state
        s5 = com.example.games.shelem.engine.ShelemEngine.discardWidow(
            s5,
            dec5,
            com.example.games.shelem.engine.ShelemBotEngine.chooseDiscard(s5, dec5),
        ).state
        // Five-player Partner uses the first-lead Hokm rule, not an explicit declaration.
        assertEquals(com.example.games.shelem.model.ShelemPhase.PLAYING, s5.phase)
        assertTrue(s5.firstLeadPending)

        val initialSeatScores = MutableList(5) { 300 }
        initialSeatScores[partner5] = 850        // Frozen, but on DECLARING side -> still scores/penalizes!
        initialSeatScores[frozenDefender5] = 850 // Frozen on DEFENDING side -> 0 pts!
        s5 = s5.copy(seatScores = initialSeatScores)

        guard = 0
        while (s5.phase == com.example.games.shelem.model.ShelemPhase.PLAYING && guard++ < 250) {
            val s = s5.currentSeat ?: break
            val card = com.example.games.shelem.engine.ShelemBotEngine.chooseCard(s5, s, kotlin.random.Random(404)) ?: break
            s5 = com.example.games.shelem.engine.ShelemEngine.playCard(s5, s, card).state
        }
        val summary5 = s5.lastRoundSummary!!
        assertEquals(0, summary5.seatScoreDeltas[frozenDefender5])
        assertTrue(frozenDefender5 in summary5.frozenBlockedSeats)
        // Partner on declaring side was NOT blocked by freeze
        assertFalse(partner5 in summary5.frozenBlockedSeats)
        assertTrue(summary5.seatScoreDeltas[partner5] != 0)
    }
}
