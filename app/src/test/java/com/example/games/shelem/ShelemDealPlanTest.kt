package com.example.games.shelem

import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.ui.screens.shelemDealPlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Block-deal order and timing for the portrait stage.
 *
 * The plan is one block per seat in counter-clockwise order from the seat left
 * of the dealer, then the widow. It is presentational: the engine's round-robin
 * distribution is unchanged.
 */
class ShelemDealPlanTest {

    private fun rules(count: ShelemPlayerCount, variant: ShelemDeckVariant) =
        ShelemRules(playerCount = count, deckVariant = variant)

    @Test
    fun fourPlayerOrderStartsLeftOfTheDealer() {
        val plan = shelemDealPlan(
            token = "hand-1",
            dealerSeat = 0,
            seatCount = 4,
            viewerSeat = 0,
            rules = rules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
        )
        val seats = plan.steps.filterNot { it.isWidow }.map { it.seat }
        assertEquals(listOf(1, 2, 3, 0), seats)
        assertTrue(plan.steps.filterNot { it.isWidow }.all { it.count == 12 })
        assertTrue(plan.steps.last().isWidow)
        assertEquals(4, plan.steps.last().count)
        assertEquals(1105, plan.totalMs)
        // The viewer is the last block: 3 * 175ms + 184ms into the clock.
        assertEquals(709, plan.localRevealAtMs)
        assertTrue(plan.totalMs <= 1200)
    }

    @Test
    fun threePlayerJokersDealsSixteenPlusSix() {
        val plan = shelemDealPlan(
            token = "hand-2",
            dealerSeat = 2,
            seatCount = 3,
            viewerSeat = 0,
            rules = rules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS),
        )
        assertEquals(listOf(0, 1, 2), plan.steps.filterNot { it.isWidow }.map { it.seat })
        assertTrue(plan.steps.filterNot { it.isWidow }.all { it.count == 16 })
        assertEquals(6, plan.steps.last().count)
        assertEquals(1070, plan.totalMs)
        assertEquals(184, plan.localRevealAtMs)
        assertTrue(plan.totalMs <= 1200)
    }

    @Test
    fun fivePlayerJokersDealsTenPlusFive() {
        val plan = shelemDealPlan(
            token = "hand-3",
            dealerSeat = 4,
            seatCount = 5,
            viewerSeat = 4,
            rules = rules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
        )
        assertEquals(listOf(0, 1, 2, 3, 4), plan.steps.filterNot { it.isWidow }.map { it.seat })
        assertTrue(plan.steps.filterNot { it.isWidow }.all { it.count == 10 })
        assertEquals(5, plan.steps.last().count)
        assertEquals(1130, plan.totalMs)
        // The viewer is the last block: 4 * 150ms + 184ms.
        assertEquals(784, plan.localRevealAtMs)
        assertTrue(plan.totalMs <= 1200)
    }

    @Test
    fun everyTableSizeStaysInsideTheDealBudget() {
        for (count in ShelemPlayerCount.entries) {
            for (variant in ShelemDeckVariant.entries) {
                val plan = shelemDealPlan(
                    token = "hand-$count-$variant",
                    dealerSeat = 0,
                    seatCount = count.seats,
                    viewerSeat = 0,
                    rules = rules(count, variant),
                )
                assertTrue(
                    "$count $variant total ${plan.totalMs}ms",
                    plan.totalMs <= 1200,
                )
                assertEquals(
                    count.seats + 1,
                    plan.steps.size,
                )
                assertEquals(
                    rules(count, variant).widowSize,
                    plan.steps.last().count,
                )
            }
        }
    }

    @Test
    fun revealedOrderSeesTheOpenerFirstWhenTheViewerIsTheOpener() {
        // Dealer 3 means seat 0 opens in a four-player ring.
        val plan = shelemDealPlan(
            token = "hand-4",
            dealerSeat = 3,
            seatCount = 4,
            viewerSeat = 0,
            rules = rules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
        )
        assertEquals(0, plan.steps.first().seat)
        assertEquals(0, plan.steps.indexOfFirst { it.seat == 0 })
        assertEquals(184, plan.localRevealAtMs)
    }
}
