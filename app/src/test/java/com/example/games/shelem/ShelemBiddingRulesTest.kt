package com.example.games.shelem

import com.example.games.shelem.model.ShelemBidDraft
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelemBiddingRulesTest {

    private val fourClassic = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC)
    private val fiveJokers = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS)

    @Test
    fun openingDraftStartsAtTheTableMinimum() {
        val draft = ShelemBiddingRules.open(fourClassic, 0)
        assertEquals(100, draft.value)
        assertEquals(0, draft.minIndex)
        assertEquals(fourClassic.validBidAmounts.lastIndex, draft.maxIndex)
        assertTrue(draft.canIncrease)
        assertFalse(draft.canDecrease)
        assertFalse(draft.isSlam)
    }

    @Test
    fun customStartingBidIsRespectedOnThreeAndFivePlayerTables() {
        // Four-player tables sync the opening bid to the deck, so the lobby
        // value only applies to the 3P/5P modes.
        val threePlayer = ShelemRules(ShelemPlayerCount.THREE, startingBid = 110)
        assertEquals(110, ShelemBiddingRules.open(threePlayer, 0).value)
        assertEquals(110, ShelemBiddingRules.openingAmount(threePlayer))

        val fivePlayer = ShelemRules(ShelemPlayerCount.FIVE, startingBid = 110)
        assertEquals(110, ShelemBiddingRules.open(fivePlayer, 0).value)
        assertEquals(110, ShelemBiddingRules.openingAmount(fivePlayer))
    }

    @Test
    fun nextMinimumIsCurrentHighestPlusStep() {
        val draft = ShelemBiddingRules.open(fourClassic, 130)
        assertEquals(135, draft.value)
        assertEquals(135, draft.minimumAmount)
        assertTrue(draft.isAtMinimum)
        assertFalse(draft.canDecrease)
        assertEquals(135, ShelemBiddingRules.nextMinimumAmount(fourClassic, 130))
    }

    @Test
    fun nonAlignedHighestSnapsToTheNextLegalAmount() {
        val draft = ShelemBiddingRules.open(fourClassic, 132)
        assertEquals(135, draft.value)
        assertTrue(draft.value > 132)
        assertEquals(0, draft.value % fourClassic.bidStep)
    }

    @Test
    fun decreaseCannotGoBelowTheTurnMinimum() {
        val raised = ShelemBiddingRules.open(fourClassic, 130).increase().increase()
        assertEquals(145, raised.value)

        val lowered = raised.decrease()
        assertEquals(140, lowered.value)

        val floor = lowered.decrease()
        assertEquals(135, floor.value)
        assertEquals(135, floor.minimumAmount)

        // Decrementing again is a no-op: the floor only exists to let the
        // player change their mind before confirming, never to bid under it.
        val belowFloor = floor.decrease()
        assertEquals(135, belowFloor.value)
        assertEquals(floor, belowFloor)
    }

    @Test
    fun increaseStopsAtTheTableTotal() {
        var cursor = ShelemBiddingRules.open(fourClassic, 0)
        repeat(100) { cursor = cursor.increase() }
        assertEquals(fourClassic.maxBid, cursor.value)
        assertTrue(cursor.isAtMaximum)
        assertTrue(cursor.isSlam)
        assertFalse(cursor.canIncrease)
        assertEquals(cursor, cursor.increase())
    }

    @Test
    fun shelemShortcutOnlyMovesTheCursorUntilConfirmed() {
        val draft = ShelemBiddingRules.setToSlam(
            ShelemBiddingRules.open(fourClassic, 100),
        )
        assertEquals(fourClassic.slamBid, draft.value)
        assertTrue(draft.isSlam)

        val bidding = ShelemBiddingState(
            currentSeat = 0,
            highestBid = 100,
            highestBidderSeat = 1,
        )
        assertTrue(ShelemBiddingRules.canSubmit(draft, fourClassic, bidding, 0, canAct = true))
        assertFalse(ShelemBiddingRules.canSubmit(draft, fourClassic, bidding, 0, canAct = false))
    }

    @Test
    fun confirmIsLegalAtEveryRungOfTheLadder() {
        val amounts = fourClassic.validBidAmounts
        amounts.forEachIndexed { index, amount ->
            val previous = if (index == 0) 0 else amounts[index - 1]
            val bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = previous,
                highestBidderSeat = if (index == 0) null else 1,
            )
            val draft = ShelemBiddingRules.open(fourClassic, previous)
            assertEquals(amount, draft.value)
            assertTrue(
                "amount $amount should be confirmable",
                ShelemBiddingRules.canSubmit(draft, fourClassic, bidding, seat = 0, canAct = true),
            )
        }
    }

    @Test
    fun confirmRejectsAStaleDraftBelowTheHighestBid() {
        val bidding = ShelemBiddingState(
            currentSeat = 0,
            highestBid = 200,
            highestBidderSeat = 1,
        )
        val stale = ShelemBidDraft(
            amounts = fourClassic.validBidAmounts,
            minIndex = 0,
            maxIndex = fourClassic.validBidAmounts.lastIndex,
            index = 0,
        )
        assertFalse(ShelemBiddingRules.canSubmit(stale, fourClassic, bidding, 0, canAct = true))
    }

    @Test
    fun confirmRejectsAWrongTurnOrPassedSeat() {
        val draft = ShelemBiddingRules.open(fourClassic, 0)
        val wrongTurn = ShelemBiddingState(currentSeat = 1)
        assertFalse(ShelemBiddingRules.canSubmit(draft, fourClassic, wrongTurn, 0, canAct = true))

        val passed = ShelemBiddingState(currentSeat = 0, passedSeats = setOf(0))
        assertFalse(ShelemBiddingRules.canSubmit(draft, fourClassic, passed, 0, canAct = true))

        assertFalse(ShelemBiddingRules.canSubmit(draft, fourClassic, null, 0, canAct = true))
    }

    @Test
    fun draftIsUnavailableWhenTheStepIsNotPositive() {
        val broken = ShelemRules(bidStep = 0)
        val draft = ShelemBiddingRules.open(broken, 0)
        assertTrue(draft.isEmpty)
        assertEquals(0, draft.value)
        assertFalse(draft.isWithinBounds)
        assertFalse(draft.canIncrease)
        assertFalse(draft.canDecrease)
        assertEquals(draft, draft.increase())
        assertEquals(draft, draft.decrease())
        assertNull(draft.minimumAmount)
        assertNull(draft.maximumAmount)
        assertEquals(draft, draft.setToSlam())
        assertFalse(
            ShelemBiddingRules.canSubmit(
                draft,
                broken,
                ShelemBiddingState(currentSeat = 0),
                0,
                canAct = true,
            ),
        )
        assertNull(ShelemBiddingRules.nextMinimumAmount(broken, 0))
    }

    @Test
    fun noLegalRaiseAtTheCeilingLeavesConfirmDisabled() {
        val draft = ShelemBiddingRules.open(fourClassic, fourClassic.maxBid)
        assertFalse(draft.isWithinBounds)
        assertNull(draft.minimumAmount)
        assertEquals(fourClassic.maxBid, draft.value)
        assertFalse(draft.canIncrease)
        assertFalse(draft.canDecrease)

        val bidding = ShelemBiddingState(
            currentSeat = 0,
            highestBid = fourClassic.maxBid,
            highestBidderSeat = 1,
        )
        assertFalse(ShelemBiddingRules.canSubmit(draft, fourClassic, bidding, 0, canAct = true))
    }

    @Test
    fun passIsDisabledForTheHighestBidderAndPassedSeats() {
        val bidding = ShelemBiddingState(
            currentSeat = 2,
            highestBid = 130,
            highestBidderSeat = 2,
        )
        assertFalse(ShelemBiddingRules.passEnabled(bidding, 2, canAct = true))
        assertFalse(ShelemBiddingRules.passEnabled(bidding, 2, canAct = false))

        // Wrong seat for the current turn.
        assertFalse(ShelemBiddingRules.passEnabled(bidding, 1, canAct = true))

        val otherTurn = bidding.copy(currentSeat = 1)
        assertTrue(ShelemBiddingRules.passEnabled(otherTurn, 1, canAct = true))

        val passed = otherTurn.copy(passedSeats = setOf(1))
        assertFalse(ShelemBiddingRules.passEnabled(passed, 1, canAct = true))

        assertFalse(ShelemBiddingRules.passEnabled(null, 1, canAct = true))
    }

    @Test
    fun passIsOpenBeforeTheFirstBid() {
        val bidding = ShelemBiddingState(currentSeat = 0)
        assertTrue(ShelemBiddingRules.passEnabled(bidding, 0, canAct = true))
    }

    @Test
    fun fivePlayerCeilingIsTheTableTotal() {
        val draft = ShelemBiddingRules.open(fiveJokers, 210)
        assertEquals(215, draft.value)
        assertTrue(draft.isAtMaximum)
        assertTrue(draft.isSlam)
        assertEquals(fiveJokers.slamBid, draft.value)
        assertEquals(215, fiveJokers.maxBid)
    }

    @Test
    fun resetReturnsToTheTurnMinimum() {
        val open = ShelemBiddingRules.open(fourClassic, 150)
        val raised = open.increase().increase()
        assertEquals(165, raised.value)
        assertEquals(155, open.value)
        val reset = ShelemBiddingRules.reset(raised)
        assertEquals(open.minIndex, reset.index)
        assertEquals(open.value, reset.value)
    }

    @Test
    fun threePlayerLadderEndsAtTheCustomTableTotal() {
        val rules = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS)
        assertEquals(220, ShelemBiddingRules.maximumAmount(rules))
        val draft = ShelemBiddingRules.open(rules, 205)
        assertEquals(210, draft.value)
        assertEquals(215, draft.increase().value)
        assertEquals(220, draft.increase().increase().value)
        assertFalse(draft.increase().increase().canIncrease)
    }
}
