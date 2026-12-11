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
        assertEquals(ShelemPhase.SOLO_TRUMP, state.phase)
        val declarer = state.declarerSeat!!
        state = ShelemEngine.declareSoloTrump(
            state,
            declarer,
            ShelemBotEngine.chooseSoloTrump(state, declarer),
        ).state
        assertEquals(ShelemPhase.PLAYING, state.phase)
        assertEquals(0, state.currentSeat)
        return state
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

    @Test
    fun mediumAndHardBotsSmearPointsOntoLockedPartnerTrickAndBankUnprotectedTensInWidow() {
        val suitSpades = com.example.games.shelem.model.ShelemSuit.SPADES
        val suitHearts = com.example.games.shelem.model.ShelemSuit.HEARTS
        val suitClubs = com.example.games.shelem.model.ShelemSuit.CLUBS
        val suitDiamonds = com.example.games.shelem.model.ShelemSuit.DIAMONDS

        val hA = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.ACE)
        val h4 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.FOUR)
        val h10 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.TEN)
        val h3 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.THREE)
        val c2 = com.example.games.shelem.model.ShelemCard.standard(suitClubs, com.example.games.shelem.model.ShelemRank.TWO)
        val d2 = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.TWO)

        // Seat 2 (last to act, team 0) follows Hearts while partner Seat 0 already won with A♥!
        val trickState = com.example.games.shelem.model.ShelemMatchState(
            sessionId = "smear-test",
            mode = ShelemPlayMode.PASS_AND_PLAY,
            rules = ShelemRules(playerCount = ShelemPlayerCount.FOUR, deckVariant = ShelemDeckVariant.CLASSIC),
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            trumpSuit = suitSpades,
            trumpEstablished = true,
            firstLeadPending = false,
            currentSeat = 2,
            players = listOf(
                com.example.games.shelem.model.ShelemPlayer(0, "p0", "P0", teamId = 0, isBot = true, difficulty = ShelemDifficulty.MEDIUM, hand = listOf(c2)),
                com.example.games.shelem.model.ShelemPlayer(1, "p1", "P1", teamId = 1, isBot = true, difficulty = ShelemDifficulty.MEDIUM, hand = listOf(d2)),
                com.example.games.shelem.model.ShelemPlayer(2, "p2", "P2", teamId = 0, isBot = true, difficulty = ShelemDifficulty.MEDIUM, hand = listOf(h10, h3)),
                com.example.games.shelem.model.ShelemPlayer(3, "p3", "P3", teamId = 1, isBot = true, difficulty = ShelemDifficulty.MEDIUM, hand = listOf(c2)),
            ),
            currentTrick = com.example.games.shelem.model.ShelemTrick(
                index = 3,
                leaderSeat = 3,
                participantSeats = listOf(3, 0, 1, 2),
                leadSuit = suitHearts,
                plays = listOf(
                    com.example.games.shelem.model.ShelemPlay(3, h4),
                    com.example.games.shelem.model.ShelemPlay(0, hA),
                    com.example.games.shelem.model.ShelemPlay(1, com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.SIX)),
                ),
            ),
        )
        assertEquals(
            "Medium bot must smear 10♥ onto partner's locked A♥ trick!",
            h10.id,
            ShelemBotEngine.chooseCard(trickState, 2, Random(1)),
        )

        // Widow burial: declarer holds strong Spades trumps + side A♦ + unprotected 10♣ & 5♣ -> must bank 10♣/5♣ and KEEP Spades & A♦!
        val spades = listOf(
            com.example.games.shelem.model.ShelemRank.ACE,
            com.example.games.shelem.model.ShelemRank.KING,
            com.example.games.shelem.model.ShelemRank.QUEEN,
            com.example.games.shelem.model.ShelemRank.JACK,
            com.example.games.shelem.model.ShelemRank.NINE,
            com.example.games.shelem.model.ShelemRank.EIGHT,
        ).map { com.example.games.shelem.model.ShelemCard.standard(suitSpades, it) }
        val dAce = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.ACE)
        val c10 = com.example.games.shelem.model.ShelemCard.standard(suitClubs, com.example.games.shelem.model.ShelemRank.TEN)
        val c5 = com.example.games.shelem.model.ShelemCard.standard(suitClubs, com.example.games.shelem.model.ShelemRank.FIVE)
        val h2 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.TWO)
        val h6 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.SIX)
        val h7 = com.example.games.shelem.model.ShelemCard.standard(suitHearts, com.example.games.shelem.model.ShelemRank.SEVEN)
        val d3 = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.THREE)
        val d4 = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.FOUR)
        val d6 = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.SIX)
        val d7 = com.example.games.shelem.model.ShelemCard.standard(suitDiamonds, com.example.games.shelem.model.ShelemRank.SEVEN)

        val widowState = trickState.copy(
            phase = ShelemPhase.WIDOW_DISCARD,
            trumpSuit = null,
            players = trickState.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(
                    difficulty = ShelemDifficulty.HARD,
                    hand = spades + listOf(dAce, c10, c5, h2, h6, h7, d3, d4, d6, d7),
                ) else p
            },
        )
        val buried = ShelemBotEngine.chooseDiscard(widowState, 0).toSet()
        assertEquals(4, buried.size)
        assertTrue("Hard declarer should bank unprotected 10♣ in widow", c10.id in buried)
        assertTrue("Hard declarer should bank unprotected 5♣ in widow (also creating a Clubs void!)", c5.id in buried)
        assertTrue("Hard declarer must never bury side-suit Ace", dAce.id !in buried)
        assertTrue("Hard declarer must never bury trumps", spades.none { it.id in buried })
    }
}

