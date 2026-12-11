package com.example.games.shelem

import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemBotHeuristics
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Individual 3P/5P card play: the second defender is a scoring rival, not a partner.
 * A defender may overtake a fellow defender's point trick, and may risk a 5/10/Ace lead
 * that is not proven safe, but only sometimes.
 */
class ShelemIndividualCardPlayTest {

    private fun config(count: Int) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = ShelemDeckVariant.JOKERS,
        ),
        seats = (0 until count).map { index ->
            ShelemSeatDraft(
                id = "p$index",
                name = "P$index",
                isBot = true,
                difficulty = ShelemDifficulty.MEDIUM,
            )
        },
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    private fun card(suit: ShelemSuit, rank: ShelemRank) = ShelemCard.standard(suit, rank)

    @Test
    fun onlyTheDeclaringPartnerIsAScoringAllyInIndividualModes() {
        val three = ShelemEngine.createMatch(config(3), "ally-3p", random = Random(1))
        val t3 = three.copy(
            declarerSeat = 0,
            players = three.players.map { player ->
                player.copy(teamId = if (player.seat == 0) 0 else 1)
            },
        )
        assertFalse(ShelemBotHeuristics.isScoringAlly(t3, 1, 2))
        assertFalse(ShelemBotHeuristics.isScoringAlly(t3, 0, 1))

        val four = ShelemEngine.createMatch(config(4), "ally-4p", random = Random(2))
        assertTrue(ShelemBotHeuristics.isScoringAlly(four, 0, 2))

        val five = ShelemEngine.createMatch(config(5), "ally-5p", random = Random(3))
        val t5 = five.copy(
            declarerSeat = 0,
            partnerSeat = 1,
            players = five.players.map { player ->
                player.copy(teamId = if (player.seat <= 1) 0 else 1)
            },
        )
        assertTrue("the recruited partner shares the declaring contract", ShelemBotHeuristics.isScoringAlly(t5, 0, 1))
        assertFalse("the second defender is a scoring rival", ShelemBotHeuristics.isScoringAlly(t5, 2, 3))
    }

    @Test
    fun aDefenderOvertakesAFellowDefendersPointTrickWhenLastToPlay() {
        val base = ShelemEngine.createMatch(config(3), "overtake-3p", random = Random(4))
        val declarer = base.playerAt(0)!!.copy(teamId = 0, hand = listOf(card(ShelemSuit.SPADES, ShelemRank.THREE)))
        val firstDefender = base.playerAt(1)!!.copy(teamId = 1, hand = emptyList())
        val secondDefender = base.playerAt(2)!!.copy(
            teamId = 1,
            hand = listOf(
                card(ShelemSuit.HEARTS, ShelemRank.ACE),
                card(ShelemSuit.HEARTS, ShelemRank.TWO),
            ),
        )
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2),
            plays = listOf(
                ShelemPlay(0, card(ShelemSuit.HEARTS, ShelemRank.TEN)),
                ShelemPlay(1, card(ShelemSuit.HEARTS, ShelemRank.KING)),
            ),
            leadSuit = ShelemSuit.HEARTS,
            specialLead = false,
        )
        val state = base.copy(
            phase = ShelemPhase.PLAYING,
            currentSeat = 2,
            declarerSeat = 0,
            partnerSeat = null,
            solo = true,
            teamScores = listOf(0, 0),
            players = listOf(declarer, firstDefender, secondDefender),
            currentTrick = trick,
            trumpSuit = ShelemSuit.SPADES,
            firstLeadPending = false,
        )

        // The other defender is winning with the King over a 10. The bot can take the
        // trick with the Ace; under the old team logic it would duck with the 2.
        val chosenId = ShelemBotEngine.chooseCard(state, 2, Random(5))
        assertEquals(card(ShelemSuit.HEARTS, ShelemRank.ACE).id, chosenId)
    }

    @Test
    fun aDefenderOnlySometimesRisksAnUnsafeTenLead() {
        val base = ShelemEngine.createMatch(config(3), "risky-lead-3p", random = Random(6))
        val declarer = base.playerAt(0)!!.copy(
            teamId = 0,
            hand = listOf(card(ShelemSuit.HEARTS, ShelemRank.THREE)),
        )
        val firstDefender = base.playerAt(1)!!.copy(
            teamId = 1,
            hand = listOf(card(ShelemSuit.HEARTS, ShelemRank.KING)),
        )
        val secondDefender = base.playerAt(2)!!.copy(
            teamId = 1,
            hand = listOf(
                card(ShelemSuit.HEARTS, ShelemRank.TEN),
                card(ShelemSuit.HEARTS, ShelemRank.TWO),
            ),
        )
        val state = base.copy(
            phase = ShelemPhase.PLAYING,
            currentSeat = 2,
            declarerSeat = 0,
            partnerSeat = null,
            solo = true,
            players = listOf(declarer, firstDefender, secondDefender),
            currentTrick = null,
            trumpSuit = ShelemSuit.SPADES,
            firstLeadPending = false,
        )

        val ten = card(ShelemSuit.HEARTS, ShelemRank.TEN).id
        val two = card(ShelemSuit.HEARTS, ShelemRank.TWO).id
        var tens = 0
        var twos = 0
        (0..200).forEach { seed ->
            val chosen = ShelemBotEngine.chooseCard(state, 2, Random(seed.toLong()))
            when (chosen) {
                ten -> tens++
                two -> twos++
            }
        }
        assertTrue("the unsafe 10 must be tried sometimes", tens > 0)
        assertTrue("the safe low lead must still be the usual choice", twos > tens)
    }
}
