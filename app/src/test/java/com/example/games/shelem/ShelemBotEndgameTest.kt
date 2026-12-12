package com.example.games.shelem

import com.example.games.shelem.engine.ShelemBotEngine
import com.example.games.shelem.engine.ShelemBotHeuristics
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemBidEntry
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPartnerState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Individual endgame awareness for 3P/5P bots.
 *
 * The winning condition is personal: a rival one strong round from the target changes what a
 * bid is worth. These tests pin the public heuristics (not hidden hands) that make a hard bot
 * spoil a cheap rival contract, protect a clear lead, add showdown pressure, avoid a dangerous
 * 5P partner and refuse to partner a rival who is already closing on the match.
 */
class ShelemBotEndgameTest {

    private fun config(count: Int, target: Int = 430) = ShelemLobbyConfig(
        rules = ShelemRules(
            playerCount = ShelemPlayerCount.fromSeats(count),
            deckVariant = ShelemDeckVariant.JOKERS,
            targetScore = target,
            freezeRuleEnabled = true,
        ),
        seats = (0 until count).map { index ->
            ShelemSeatDraft(
                id = "p$index",
                name = "P$index",
                isBot = true,
                difficulty = ShelemDifficulty.HARD,
            )
        },
        mode = ShelemPlayMode.PASS_AND_PLAY,
    )

    private fun match(count: Int, seed: Long): ShelemMatchState = ShelemEngine.createMatch(
        config = config(count),
        sessionId = "shelem_endgame_bot_${count}_$seed",
        random = Random(seed),
    )

    private fun auction(
        state: ShelemMatchState,
        seat: Int,
        scores: List<Int>,
        bidder: Int,
        current: Int,
        trailingPass: Int? = null,
    ): ShelemMatchState {
        val bids = buildList {
            if (trailingPass != null) {
                add(ShelemBidEntry(seat = trailingPass, passed = true, sequence = 0))
            }
            add(ShelemBidEntry(seat = bidder, amount = current, sequence = size))
        }
        return state.copy(
            phase = ShelemPhase.BIDDING,
            currentSeat = seat,
            seatScores = scores,
            declarerSeat = null,
            partnerSeat = null,
            bidding = ShelemBiddingState(
                currentSeat = seat,
                highestBid = current,
                highestBidderSeat = bidder,
                bids = bids,
                minimumBid = state.rules.minimumBid,
                bidStep = state.rules.bidStep,
            ),
        )
    }

    @Test
    fun aDangerousRivalHoldingACheapContractIsSpoiled() {
        val state = match(3, 31L)
        val seat = 0
        val rival = 1
        val dangerous = auction(state, seat, listOf(0, 260, 100), rival, 140)
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = dangerous,
            seat = seat,
            estimate = 95,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue(plan.active)
        assertTrue("a frozen/near-target rival on a cheap contract must be raised", plan.spoilRival)
        assertEquals(2, plan.comfortBonusSteps)
        assertTrue(plan.withdrawReliefSteps >= 2)
        assertTrue(plan.extraBluffChance > 0f)

        // Same auction, harmless rival: no spoiler bid.
        val safe = auction(state, seat, listOf(0, 80, 100), rival, 140)
        val safePlan = ShelemBotHeuristics.endgameBidPlan(
            state = safe,
            seat = seat,
            estimate = 95,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertFalse(safePlan.spoilRival)

        // A second close rival is just as dangerous even when another seat has more points.
        val secondDanger = auction(state, seat, listOf(0, 260, 240), 2, 140)
        val secondPlan = ShelemBotHeuristics.endgameBidPlan(
            state = secondDanger,
            seat = seat,
            estimate = 95,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue(secondPlan.spoilRival)
    }

    @Test
    fun aClearLeaderProtectsTheLeadInsteadOfGambling() {
        val state = match(3, 32L)
        val leading = auction(state, 0, listOf(320, 100, 120), 1, 140)
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = leading,
            seat = 0,
            estimate = 95,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue(plan.protectLead)
        assertEquals(0, plan.comfortBonusSteps)
        assertEquals(0f, plan.extraBluffChance)
    }

    @Test
    fun aNegativeScoreBotCreatesItsOwnScoringChance() {
        val state = match(3, 38L)
        val behind = auction(state, 0, listOf(-50, 100, 50), 1, 120)
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = behind,
            seat = 0,
            estimate = 90,
            current = 120,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue("a last-place bot must gamble for points", plan.comfortBonusSteps >= 1)
        assertTrue(plan.extraBluffChance > 0f)
        assertTrue(plan.withdrawReliefSteps >= 1)
    }

    @Test
    fun showdownAddsBluffPressureEvenWithoutACurrentBid() {
        val state = match(3, 33L)
        val showdown = state.copy(
            phase = ShelemPhase.BIDDING,
            currentSeat = 0,
            seatScores = listOf(0, 250, 80),
            bidding = ShelemBiddingState(
                currentSeat = 0,
                minimumBid = state.rules.minimumBid,
                bidStep = state.rules.bidStep,
            ),
        )
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = showdown,
            seat = 0,
            estimate = 95,
            current = 0,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue(plan.showdown)
        assertTrue(plan.extraBluffChance > 0f)
        assertTrue(plan.withdrawReliefSteps >= 1)
    }

    @Test
    fun aThreePlayerBotOutOfTheRaceStepsAsideForTheLowerBidder() {
        val state = match(3, 39L)
        // Even a maximum round leaves the bot behind: there is no winning path.
        val kingmaker = auction(state, 0, listOf(-100, 350, 120), 2, 140)
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = kingmaker,
            seat = 0,
            estimate = 120,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertTrue("the out-of-race bot should let the lower player's cheap contract stand", plan.kingmakerPass)

        // If the leader is the one bidding, the bot must still fight the cheap contract.
        val leaderBidding = auction(state, 0, listOf(-100, 350, 120), 1, 140)
        val leaderPlan = ShelemBotHeuristics.endgameBidPlan(
            state = leaderBidding,
            seat = 0,
            estimate = 120,
            current = 140,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertFalse(leaderPlan.kingmakerPass)
        assertTrue(leaderPlan.spoilRival)
    }

    @Test
    fun aSuddenHighBidAfterFoldsIsTreatedAsAPossibleBluff() {
        val state = match(3, 37L)
        val seat = 0
        val bidding = ShelemBiddingState(
            currentSeat = seat,
            highestBid = 160,
            highestBidderSeat = 1,
            bids = listOf(
                ShelemBidEntry(seat = 1, amount = 100, sequence = 0),
                ShelemBidEntry(seat = 2, passed = true, sequence = 1),
                ShelemBidEntry(seat = 1, amount = 160, sequence = 2),
                ShelemBidEntry(seat = 2, passed = true, sequence = 3),
            ),
            minimumBid = state.rules.minimumBid,
            bidStep = state.rules.bidStep,
        )
        val suspicious = state.copy(
            phase = ShelemPhase.BIDDING,
            currentSeat = seat,
            seatScores = listOf(100, 150, 80),
            bidding = bidding,
        )
        val plan = ShelemBotHeuristics.endgameBidPlan(
            state = suspicious,
            seat = seat,
            estimate = 155,
            current = 160,
            step = state.rules.bidStep,
            trailingPasses = 1,
        )
        assertTrue("a six-step leap after a fold is not automatically believed", plan.callBluff)

        val gradual = suspicious.copy(
            bidding = bidding.copy(
                highestBid = 120,
                bids = listOf(
                    ShelemBidEntry(seat = 1, amount = 100, sequence = 0),
                    ShelemBidEntry(seat = 2, passed = true, sequence = 1),
                    ShelemBidEntry(seat = 1, amount = 120, sequence = 2),
                ),
            ),
        )
        val gradualPlan = ShelemBotHeuristics.endgameBidPlan(
            state = gradual,
            seat = seat,
            estimate = 155,
            current = 120,
            step = state.rules.bidStep,
            trailingPasses = 0,
        )
        assertFalse(gradualPlan.callBluff)
    }

    @Test
    fun hardBotBidsOverItsComfortToBlockADangerousRival() {
        val state = match(3, 34L)
        // Keep the dangerous rival on seat 1 and pick the weaker of the other two seats.
        val seat = listOf(0, 2).minBy {
            ShelemBotHeuristics.estimatedContractValue(
                state.playerAt(it)!!.hand,
                state.rules,
                ShelemDifficulty.HARD,
            )
        }
        val rival = 1
        val third = listOf(0, 1, 2).first { it != seat && it != rival }
        val safe = auction(state, seat, listOf(0, 0, 0), rival, 140, trailingPass = third)
        val dangerous = auction(state, seat, listOf(0, 260, 100), rival, 140, trailingPass = third)

        val safeBid = ShelemBotEngine.chooseBid(safe, seat, Random(7))
        val dangerBid = ShelemBotEngine.chooseBid(dangerous, seat, Random(7))
        assertTrue("the spoiler line must stay in the auction", dangerBid != null)
        assertTrue("it must raise above the rival's 140", dangerBid!! >= 150)
        if (safeBid != null) {
            assertTrue("blocking must not be cheaper than the normal line", dangerBid >= safeBid)
        }
    }

    @Test
    fun fivePlayerHardBotAvoidsAPartnerWhoIsClosingOnTheTarget() {
        val base = match(5, 35L)
        // Keep the declarer's hand modest so the solo escape does not trigger.
        val declarer = base.playerAt(0)!!.copy(
            hand = base.playerAt(0)!!.hand.sortedBy { it.normalStrength }.take(10),
        )
        val state = base.copy(
            phase = ShelemPhase.PARTNER_SELECTION,
            declarerSeat = 0,
            partnerSeat = null,
            seatScores = listOf(0, 260, 50, 40, 30),
            players = listOf(declarer) + base.players.drop(1).mapIndexed { index, player ->
                player.copy(bid = 100 - index * 10)
            },
            partnerState = ShelemPartnerState(declarerSeat = 0),
        )
        val partner = ShelemBotEngine.choosePartnerCandidate(state, 0)
        assertNotEquals("the near-target rival must not be recruited", 1, partner)
        assertEquals("the safest useful partner wins the ranking", 2, partner)
    }

    @Test
    fun fivePlayerMediumBotAvoidsAFrozenPartnerWithASmallBid() {
        val base = match(5, 37L)
        val declarer = base.playerAt(0)!!.copy(difficulty = ShelemDifficulty.MEDIUM)
        val state = base.copy(
            phase = ShelemPhase.PARTNER_SELECTION,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            seatScores = listOf(0, 230, 40, 30, 20),
            players = listOf(declarer) + base.players.drop(1).mapIndexed { index, player ->
                player.copy(
                    difficulty = ShelemDifficulty.MEDIUM,
                    bid = when (index) {
                        // The frozen rival is deliberately the cheapest bidder.
                        0 -> 100
                        1 -> 120
                        2 -> 110
                        else -> 100
                    },
                )
            },
            partnerState = ShelemPartnerState(declarerSeat = 0),
        )

        val partner = ShelemBotEngine.choosePartnerCandidate(state, 0)
        assertNotEquals("a frozen rival must never receive the declaring share", 1, partner)
        assertEquals("the strongest safe bid should be recruited instead", 2, partner)
    }

    @Test
    fun fivePlayerMediumBotGoesSoloWhenEveryPartnerIsFrozen() {
        val base = match(5, 38L)
        val declarer = base.playerAt(0)!!.copy(difficulty = ShelemDifficulty.MEDIUM)
        val state = base.copy(
            phase = ShelemPhase.PARTNER_SELECTION,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            seatScores = listOf(0, 230, 240, 250, 260),
            players = listOf(declarer) + base.players.drop(1).map { player ->
                player.copy(difficulty = ShelemDifficulty.MEDIUM, bid = 100)
            },
            partnerState = ShelemPartnerState(declarerSeat = 0),
        )

        assertNull(
            "with every eligible partner frozen the bot must go solo",
            ShelemBotEngine.choosePartnerCandidate(state, 0),
        )
    }

    @Test
    fun fivePlayerHardBotRefusesToPartnerADangerousDeclarer() {
        val base = match(5, 36L)
        val state = base.copy(
            phase = ShelemPhase.PARTNER_SELECTION,
            declarerSeat = 1,
            seatScores = listOf(0, 270, 40, 30, 20),
            partnerState = ShelemPartnerState(declarerSeat = 1),
        )
        assertFalse(ShelemBotEngine.respondToPartnerRequest(state, 2, Random(3)))
    }
}
