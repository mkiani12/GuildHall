package com.example.games.powergrid.engine

import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridPlant

/**
 * Mutable working copy of the power-plant market while an engine action is being reduced.
 * The immutable state is rebuilt from this workspace at the end of every action.
 */
internal class PowerGridMarketWorkspace(
    deck: List<String>,
    current: List<String>,
    future: List<String>,
    step: Int,
    pendingStep3: Boolean,
    private val rules: PowerGridMapRules,
    private val seed: Long = 0L,
    private val shuffleNonce: Int = 0,
) {
    val deck: MutableList<String> = deck.toMutableList()
    val current: MutableList<String> = current.toMutableList()
    val future: MutableList<String> = future.toMutableList()
    var step: Int = step
    var pendingStep3: Boolean = pendingStep3

    private fun plantNumber(id: String): Int =
        if (id == PowerGridPlant.STEP3_CARD_ID) Int.MAX_VALUE
        else PowerGridPlantCatalog.plantById(id)?.number ?: Int.MAX_VALUE

    private fun drawRawCard(): String? =
        if (deck.isNotEmpty()) deck.removeAt(0) else null

    private fun enterStep3Now(pool: MutableList<String>) {
        step = 3
        pendingStep3 = false
        pool.removeAll { it == PowerGridPlant.STEP3_CARD_ID }
        deck.removeAll { it == PowerGridPlant.STEP3_CARD_ID }
        val lowest = pool.minByOrNull { plantNumber(it) }
        if (lowest != null) pool.remove(lowest)
        // Official Step 3 rule: shuffle the remaining draw deck (including cards cycled below Step 3).
        if (deck.size > 1) {
            deck.shuffle(kotlin.random.Random(seed xor (shuffleNonce.toLong() * 31L + 0x53544550L)))
        }
        while (pool.size < 6) {
            val next = drawRawCard() ?: break
            if (next != PowerGridPlant.STEP3_CARD_ID) pool += next
        }
        val sorted = pool.sortedBy { plantNumber(it) }
        current.clear()
        future.clear()
        current += sorted.take(6)
        if (sorted.size > 6) {
            deck.addAll(0, sorted.drop(6))
        }
    }

    /**
     * Re-sorts the current/future market, draws replacements, and handles Step 3.
     * During an active Auction phase ([deferStep3UntilAuctionEnd] = true), drawing the Step 3 card
     * places it in the highest future slot and defers the Step 3 transition until the Auction phase ends.
     */
    fun sortAndFill(deferStep3UntilAuctionEnd: Boolean = false) {
        val hadStep3InMarket = PowerGridPlant.STEP3_CARD_ID in current || PowerGridPlant.STEP3_CARD_ID in future
        val pool = (current + future).filter { it != PowerGridPlant.STEP3_CARD_ID }.toMutableList()
        current.clear()
        future.clear()
        if (step >= 3) {
            while (pool.size < 6) {
                val next = drawRawCard() ?: break
                if (next != PowerGridPlant.STEP3_CARD_ID) pool += next
            }
            pool.sortBy { plantNumber(it) }
            current += pool.take(6)
            if (pool.size > 6) {
                deck.addAll(0, pool.drop(6))
            }
            return
        }
        val currentSize = rules.marketCurrentSize
        val futureSize = rules.marketFutureSize
        val totalSlots = currentSize + futureSize
        if (hadStep3InMarket) pendingStep3 = true

        val targetRealCards = if (deferStep3UntilAuctionEnd && pendingStep3) totalSlots - 1 else totalSlots
        while (pool.size < targetRealCards) {
            val next = drawRawCard() ?: break
            if (next == PowerGridPlant.STEP3_CARD_ID) {
                pendingStep3 = true
                if (deferStep3UntilAuctionEnd) {
                    // Step 3 occupies the highest future slot for the remainder of the auction phase.
                    break
                }
                continue
            }
            pool += next
        }
        if (pendingStep3 && !deferStep3UntilAuctionEnd) {
            enterStep3Now(pool)
            return
        }
        pool.sortBy { plantNumber(it) }
        current += pool.take(currentSize)
        val remainingFuture = pool.drop(currentSize).take(if (pendingStep3) (futureSize - 1).coerceAtLeast(0) else futureSize)
        future += remainingFuture
        if (pendingStep3) {
            future += PowerGridPlant.STEP3_CARD_ID
        }
    }

    /** Finalizes a Step 3 card that was revealed during the Auction phase. */
    fun applyStep3IfPending() {
        if (!pendingStep3 || step >= 3) return
        val pool = (current + future).filter { it != PowerGridPlant.STEP3_CARD_ID }.toMutableList()
        enterStep3Now(pool)
    }

    fun discardLowestAndReplace(deferStep3UntilAuctionEnd: Boolean = false) {
        val realCurrent = current.filter { it != PowerGridPlant.STEP3_CARD_ID }
        val lowest = realCurrent.minByOrNull { plantNumber(it) } ?: return
        current.remove(lowest)
        sortAndFill(deferStep3UntilAuctionEnd = deferStep3UntilAuctionEnd)
    }

    /** Official Bureaucracy market update: Steps 1-2 cycle highest future plant under the deck (below STEP3); Step 3 removes lowest. */
    fun refreshAtBureaucracyEnd() {
        if (step >= 3) {
            discardLowestAndReplace(deferStep3UntilAuctionEnd = false)
            return
        }
        val realFuture = future.filter { it != PowerGridPlant.STEP3_CARD_ID }
        val highest = realFuture.maxByOrNull { plantNumber(it) } ?: return
        future.remove(highest)
        // Place at the very bottom of the draw stack (after STEP3_CARD_ID) so Bureaucracy advances toward Step 3.
        deck.add(highest)
        sortAndFill(deferStep3UntilAuctionEnd = false)
    }

    fun enforceCityCountDiscard(maxCities: Int, deferStep3UntilAuctionEnd: Boolean = false) {
        var guard = 0
        while (guard < 50) {
            val realCurrent = current.filter { it != PowerGridPlant.STEP3_CARD_ID }
            val lowest = realCurrent.minByOrNull { plantNumber(it) } ?: break
            if (plantNumber(lowest) > maxCities) break
            discardLowestAndReplace(deferStep3UntilAuctionEnd = deferStep3UntilAuctionEnd)
            guard++
        }
    }

    fun applyDiscardsAtAuctionEnd() {
        repeat(rules.marketDiscardCount.coerceAtLeast(1)) {
            discardLowestAndReplace(deferStep3UntilAuctionEnd = false)
        }
    }

    fun currentPlants(): List<String> = current.filter { it != PowerGridPlant.STEP3_CARD_ID }
}
