package com.example.games.shelem

import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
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
 * In 3P/5P each defender owns the points they personally captured. The old allocator
 * summed the defending side and split it evenly, so a defender who took nothing could
 * gain the same as the defender who took every point card.
 */
class ShelemIndividualScoringTest {

    private fun config(count: Int) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = ShelemDeckVariant.JOKERS,
        ),
        seats = (0 until count).map { index ->
            ShelemSeatDraft("p$index", "P$index", isBot = true, difficulty = ShelemDifficulty.HARD)
        },
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    private fun trick(index: Int, winner: Int, seats: Int) = ShelemTrick(
        index = index,
        leaderSeat = winner,
        participantSeats = (0 until seats).toList(),
        leadSuit = ShelemSuit.HEARTS,
        winnerSeat = winner,
        points = 15,
    )

    private fun card(rank: ShelemRank) = ShelemCard.standard(ShelemSuit.HEARTS, rank)

    @Test
    fun aMadeIndividualContractPaysTheBidToEachDeclaringSeat() {
        assertEquals(
            120,
            ShelemEngine.individualDeclaringSeatDelta(
                bid = 120,
                slam = false,
                contractMade = true,
                doubleNegative = false,
            ),
        )
        assertEquals(
            645,
            ShelemEngine.individualDeclaringSeatDelta(
                bid = 215,
                slam = true,
                contractMade = true,
                doubleNegative = false,
            ),
        )
    }

    @Test
    fun aNormalBidSweepPaysDoubleTheBidAndOnlyAPartneredBelowHalfDoubles() {
        assertEquals(
            240,
            ShelemEngine.individualDeclaringSeatDelta(
                bid = 120,
                slam = false,
                contractMade = true,
                doubleNegative = false,
                earned = 220,
                totalPoints = 220,
                sweptAllPoints = true,
            ),
        )
        assertEquals(
            -120,
            ShelemEngine.individualDeclaringSeatDelta(
                bid = 120,
                slam = false,
                contractMade = false,
                doubleNegative = false,
            ),
        )
        assertEquals(
            -240,
            ShelemEngine.individualDeclaringSeatDelta(
                bid = 120,
                slam = false,
                contractMade = false,
                doubleNegative = true,
            ),
        )
    }

    @Test
    fun threePlayerBidsOf110OrMoreCanBeDoublePenalized() {
        val four = ShelemEngine.createMatch(config(4), "double-4p", random = Random(21))
        val three = ShelemEngine.createMatch(config(3), "double-3p", random = Random(22))
        val five = ShelemEngine.createMatch(config(5), "double-5p", random = Random(23))
        val threeAt110 = three.copy(bidding = requireNotNull(three.bidding).copy(highestBid = 110))
        val threeAt105 = three.copy(bidding = requireNotNull(three.bidding).copy(highestBid = 105))
        val partnered = five.copy(declarerSeat = 0, partnerSeat = 1, solo = false)
        val solo = five.copy(declarerSeat = 0, partnerSeat = null, solo = true)

        assertTrue(ShelemEngine.doubleNegativeApplies(four, contractMade = false, defendingEarned = 105))
        assertTrue("3P bid 110 is eligible", ShelemEngine.doubleNegativeApplies(threeAt110, contractMade = false, defendingEarned = 115))
        assertFalse("3P bid below 110 is exempt", ShelemEngine.doubleNegativeApplies(threeAt105, contractMade = false, defendingEarned = 115))
        assertFalse("3P needs defenders above half", ShelemEngine.doubleNegativeApplies(threeAt110, contractMade = false, defendingEarned = 110))
        assertFalse("3P made contract never doubles", ShelemEngine.doubleNegativeApplies(threeAt110, contractMade = true, defendingEarned = 115))
        assertFalse("5P solo has no partner to double", ShelemEngine.doubleNegativeApplies(solo, contractMade = false, defendingEarned = 110))
        val soloSuperShelem = solo.copy(bidding = requireNotNull(solo.bidding).copy(highestBid = 215))
        assertTrue(
            "5P solo Super Shelem doubles below half",
            ShelemEngine.doubleNegativeApplies(soloSuperShelem, contractMade = false, defendingEarned = 110),
        )
        assertFalse(
            "5P solo Super Shelem with declaring side still above half stays single",
            ShelemEngine.doubleNegativeApplies(soloSuperShelem, contractMade = false, defendingEarned = 105),
        )
        assertTrue(ShelemEngine.doubleNegativeApplies(partnered, contractMade = false, defendingEarned = 110))
        assertFalse(ShelemEngine.doubleNegativeApplies(partnered, contractMade = true, defendingEarned = 200))
    }

    @Test
    fun threePlayerDefendersKeepExactlyWhatTheyCaptured() {
        val base = ShelemEngine.createMatch(config(3), "individual-scoring-3p", random = Random(11))
        val p0 = base.playerAt(0)!!.copy(teamId = 0)
        val p1 = base.playerAt(1)!!.copy(teamId = 1, captured = listOf(card(ShelemRank.TEN)))
        val p2 = base.playerAt(2)!!.copy(teamId = 1, captured = listOf(card(ShelemRank.FIVE)))
        val state = base.copy(
            declarerSeat = 0,
            partnerSeat = null,
            solo = true,
            players = listOf(p0, p1, p2),
            completedTricks = listOf(trick(0, 1, 3), trick(1, 1, 3), trick(2, 2, 3)),
        )

        assertEquals(20, ShelemEngine.seatEarnedPoints(state, 1)) // 10 card + 2 tricks
        assertEquals(10, ShelemEngine.seatEarnedPoints(state, 2)) // 5 card + 1 trick
        val deltas = ShelemEngine.allocateSeatDeltas(
            state = state,
            declaringSeatDelta = 0,
            declaringTeam = 0,
        )
        assertEquals(20, deltas[1])
        assertEquals(10, deltas[2])
        // The old even split would have handed both defenders 15.
        assertEquals(30, deltas[1] + deltas[2])
    }

    @Test
    fun fivePlayerDefendersAreNotPooledEither() {
        val base = ShelemEngine.createMatch(config(5), "individual-scoring-5p", random = Random(12))
        val declarer = base.playerAt(0)!!.copy(teamId = 0)
        val partner = base.playerAt(1)!!.copy(teamId = 0)
        val d1 = base.playerAt(2)!!.copy(teamId = 1, captured = listOf(card(ShelemRank.TEN)))
        val d2 = base.playerAt(3)!!.copy(teamId = 1, captured = listOf(card(ShelemRank.FIVE)))
        val d3 = base.playerAt(4)!!.copy(teamId = 1, captured = listOf(card(ShelemRank.ACE)))
        val state = base.copy(
            declarerSeat = 0,
            partnerSeat = 1,
            solo = false,
            players = listOf(declarer, partner, d1, d2, d3),
            completedTricks = listOf(
                trick(0, 2, 5),
                trick(1, 2, 5),
                trick(2, 3, 5),
                trick(3, 4, 5),
            ),
        )

        assertEquals(20, ShelemEngine.seatEarnedPoints(state, 2)) // 10 + 2 tricks
        assertEquals(10, ShelemEngine.seatEarnedPoints(state, 3)) // 5 + 1 trick
        assertEquals(15, ShelemEngine.seatEarnedPoints(state, 4)) // 10 + 1 trick
        val deltas = ShelemEngine.allocateSeatDeltas(
            state = state,
            declaringSeatDelta = 120,
            declaringTeam = 0,
        )
        assertEquals(listOf(20, 10, 15), listOf(deltas[2], deltas[3], deltas[4]))
    }
}
