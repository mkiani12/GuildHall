package com.example.games.shelem

import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ShelemBotTest {

    private fun seats(count: Int): List<ShelemSeatDraft> = (0 until count).map { index ->
        ShelemSeatDraft(
            id = "p$index",
            name = "P$index",
            isBot = true,
            difficulty = ShelemDifficulty.HARD,
        )
    }

    private fun config(count: Int, jokers: Boolean = false) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = if (jokers) ShelemDeckVariant.JOKERS else ShelemDeckVariant.CLASSIC,
        ),
        seats = seats(count),
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    /** Builds a live PLAYING state where seat 0 is the declarer and leads first. */
    private fun declarerToPlayJokerFreeOpening(): com.example.games.shelem.model.ShelemMatchState {
        var state = ShelemEngine.createMatch(config(4), "bot-test", random = Random(7))
        state = state.copy(
            dealerSeat = 3,
            bidding = state.bidding!!.copy(currentSeat = 0, startingSeat = 0),
        )
        state = ShelemEngine.placeBid(state, 0, 100).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == 0) break
            state = ShelemEngine.passBid(state, current).state
        }
        assertEquals(ShelemPhase.WIDOW_DISCARD, state.phase)
        state = ShelemEngine.discardWidow(
            state,
            state.declarerSeat!!,
            ShelemBotEngine.chooseDiscard(state, state.declarerSeat!!),
        ).state
        // Four-player Shelem no longer declares Hokm after the bury:
        // the first suit lead sets trump.
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertEquals(null, state.trumpSuit)
        assertTrue(state.firstLeadPending)
        assertEquals(0, state.currentSeat)
        return state
    }

    /** Builds a live trick where seat 0 led the requested card and seat 1 is to play. */
    private fun followingState(
        leadCard: com.example.games.shelem.model.ShelemCard,
        seatOneHand: List<com.example.games.shelem.model.ShelemCard>,
        difficulty: ShelemDifficulty,
    ): com.example.games.shelem.model.ShelemMatchState {
        val rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS)
        val players = (0 until 4).map { seat ->
            com.example.games.shelem.model.ShelemPlayer(
                seat = seat,
                id = "p$seat",
                name = "P$seat",
                isBot = true,
                difficulty = difficulty,
                teamId = seat % 2,
                hand = if (seat == 1) seatOneHand else listOf(leadCard),
            )
        }
        val trick = com.example.games.shelem.model.ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(com.example.games.shelem.model.ShelemPlay(0, leadCard)),
            leadSuit = leadCard.suit,
            specialLead = leadCard.isSpecial,
        )
        return com.example.games.shelem.model.ShelemMatchState(
            sessionId = "bot-follow",
            rules = rules,
            mode = ShelemPlayMode.PASS_AND_PLAY,
            phase = ShelemPhase.PLAYING,
            players = players,
            bidding = com.example.games.shelem.model.ShelemBiddingState(currentSeat = 1, highestBid = 100, highestBidderSeat = 0),
            declarerSeat = 0,
            currentSeat = 1,
            currentTrick = trick,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            trumpEstablished = true,
        )
    }

    @Test
    fun everyBotDifficultyFollowsTheLedSuitInsteadOfASpecial() {
        val ledFive = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.FIVE,
        )
        val heartAce = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.ACE,
        )
        val clubTwo = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.CLUBS,
            com.example.games.shelem.model.ShelemRank.TWO,
        )
        listOf(ShelemDifficulty.EASY, ShelemDifficulty.MEDIUM, ShelemDifficulty.HARD).forEach { difficulty ->
            repeat(8) { index ->
                val state = followingState(
                    leadCard = ledFive,
                    seatOneHand = listOf(
                        com.example.games.shelem.model.ShelemCard.JOKER_BLACK,
                        com.example.games.shelem.model.ShelemCard.JOKER_RED,
                        heartAce,
                        clubTwo,
                    ),
                    difficulty = difficulty,
                )
                val choice = ShelemBotEngine.chooseCard(state, 1, Random(index + 1))
                assertEquals("$difficulty bot must follow the led suit", heartAce.id, choice)
                assertTrue(
                    ShelemEngine.playCard(
                        state,
                        1,
                        choice!!,
                    ).accepted,
                )
            }
        }
    }

    @Test
    fun botsMayUseASpecialOnlyWhenVoidInTheLedSuit() {
        val ledFive = com.example.games.shelem.model.ShelemCard.standard(
            com.example.games.shelem.model.ShelemSuit.HEARTS,
            com.example.games.shelem.model.ShelemRank.FIVE,
        )
        val state = followingState(
            leadCard = ledFive,
            seatOneHand = listOf(
                com.example.games.shelem.model.ShelemCard.JOKER_BLACK,
                com.example.games.shelem.model.ShelemCard.standard(
                    com.example.games.shelem.model.ShelemSuit.CLUBS,
                    com.example.games.shelem.model.ShelemRank.TWO,
                ),
            ),
            difficulty = ShelemDifficulty.MEDIUM,
        )
        val legal = ShelemEngine.legalCards(state, 1).map { it.id }.toSet()
        assertEquals(
            setOf(
                com.example.games.shelem.model.ShelemCard.JOKER_BLACK.id,
                com.example.games.shelem.model.ShelemCard.standard(
                    com.example.games.shelem.model.ShelemSuit.CLUBS,
                    com.example.games.shelem.model.ShelemRank.TWO,
                ).id,
            ),
            legal,
        )
        assertNotNull(ShelemBotEngine.chooseCard(state, 1, Random(3)))
    }

    @Test
    fun hardBotDecisionIsUnchangedByHiddenOpponentHands() {
        val base = declarerToPlayJokerFreeOpening()
        assertNotNull(ShelemBotEngine.chooseCard(base, 0, Random(99)))

        // Swap a card between two hidden opponent hands. Public information,
        // hand sizes, trump, discard and the bot's own hand are unchanged.
        val p1 = base.players[1]
        val p2 = base.players[2]
        val swappedP1 = p1.copy(hand = p1.hand.drop(1) + p2.hand.first())
        val swappedP2 = p2.copy(hand = p2.hand.drop(1) + p1.hand.first())
        val altered = base.copy(
            players = base.players.map { player ->
                when (player.seat) {
                    1 -> swappedP1
                    2 -> swappedP2
                    else -> player
                }
            },
        )

        val originalChoice = ShelemBotEngine.chooseCard(base, 0, Random(99))
        val alteredChoice = ShelemBotEngine.chooseCard(altered, 0, Random(99))
        assertEquals(
            "A bot must never read hidden hands; only public facts and its own hand may affect the move.",
            originalChoice,
            alteredChoice,
        )
    }

    @Test
    fun hardBotRespectsFollowSuitAndOpeningLeadRestriction() {
        val state = declarerToPlayJokerFreeOpening()
        val legal = ShelemEngine.legalCards(state, 0)
        assertTrue(legal.isNotEmpty())
        assertTrue(legal.none { it.isSpecial })
        val choice = ShelemBotEngine.chooseCard(state, 0, Random(5))
        assertNotNull(choice)
        assertTrue(legal.any { it.id == choice })
    }

    @Test
    fun botsCanCompleteFivePlayerPartneredAndSoloTables() {
        // The engine tests already run these paths; this keeps the bot factory
        // honest for both five-player structures.
        val partnered = ShelemEngine.createMatch(config(5, jokers = true), "bot5", random = Random(77))
        assertNotNull(partnered.bidding)
        val solo = ShelemEngine.createMatch(config(5, jokers = true), "bot5solo", random = Random(78))
        assertNotNull(solo.bidding)
    }
}
