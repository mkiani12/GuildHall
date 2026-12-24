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
) {
    val deck: MutableList<String> = deck.toMutableList()
    val current: MutableList<String> = current.toMutableList()
    val future: MutableList<String> = future.toMutableList()
    var step: Int = step
    var pendingStep3: Boolean = pendingStep3

    private fun plantNumber(id: String): Int =
        if (id == PowerGridPlant.STEP3_CARD_ID) Int.MAX_VALUE
        else PowerGridPlantCatalog.plantById(id)?.number ?: Int.MAX_VALUE

    private fun drawPlantCard(): String? {
        while (deck.isNotEmpty()) {
            val id = deck.removeAt(0)
            if (id == PowerGridPlant.STEP3_CARD_ID) {
                pendingStep3 = true
                continue
            }
            return id
        }
        return null
    }

    /** Re-sorts the current/future market, draws replacements, and expands on Step 3. */
    fun sortAndFill() {
        val pool = (current + future).filter { it != PowerGridPlant.STEP3_CARD_ID }.toMutableList()
        current.clear()
        future.clear()
        val currentSize = if (step >= 3) 6 else rules.marketCurrentSize
        val futureSize = if (step >= 3) 0 else rules.marketFutureSize
        while (pool.size < currentSize + futureSize) {
            val next = drawPlantCard() ?: break
            pool += next
        }
        if (pendingStep3 && step < 3) {
            step = 3
            pendingStep3 = false
            val lowest = pool.minByOrNull { plantNumber(it) }
            if (lowest != null) pool.remove(lowest)
            while (pool.size < 6) {
                val next = drawPlantCard() ?: break
                pool += next
            }
            val sorted = pool.sortedBy { plantNumber(it) }
            current += sorted.take(6)
            if (sorted.size > 6) {
                // Preserve any overflow card on top of the draw stack instead of silently dropping it.
                deck.addAll(0, sorted.drop(6))
            }
            future.clear()
            return
        }
        pool.sortBy { plantNumber(it) }
        current += pool.take(currentSize)
        future += pool.drop(currentSize).take(futureSize)
    }

    fun discardLowestAndReplace() {
        if (current.isEmpty()) return
        val lowest = current.minByOrNull { plantNumber(it) } ?: return
        current.remove(lowest)
        sortAndFill()
    }

    /** Official Bureaucracy market update: Steps 1-2 cycle highest future plant under the deck; Step 3 removes lowest. */
    fun refreshAtBureaucracyEnd() {
        if (step >= 3) {
            discardLowestAndReplace()
            return
        }
        val highest = future.maxByOrNull { plantNumber(it) } ?: return
        future.remove(highest)
        val step3Idx = deck.indexOf(PowerGridPlant.STEP3_CARD_ID)
        if (step3Idx >= 0) {
            deck.add(step3Idx, highest)
        } else {
            deck.add(highest)
        }
        sortAndFill()
    }

    fun enforceCityCountDiscard(maxCities: Int) {
        var guard = 0
        while (guard < 50 && current.isNotEmpty() && deck.isNotEmpty()) {
            val lowest = current.minByOrNull { plantNumber(it) } ?: break
            if (plantNumber(lowest) > maxCities) break
            discardLowestAndReplace()
            guard++
        }
    }

    fun applyDiscardsAtAuctionEnd() {
        repeat(rules.marketDiscardCount.coerceAtLeast(1)) {
            discardLowestAndReplace()
        }
    }

    fun currentPlants(): List<String> = current.filter { it != PowerGridPlant.STEP3_CARD_ID }
}
