package com.example.games.powergrid.engine

import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.model.PowerGridFabledCard
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import kotlin.math.max

/** Deterministic resource-market slot arithmetic (price -> available units). */
object PowerGridMarket {
    /** Per-price slot capacity, accounting for map-specific reserves (e.g. USA low-price coal). */
    fun slotCapacity(
        resource: PowerGridResource,
        price: Int,
        rules: PowerGridMapRules = PowerGridMapRules(),
    ): Int {
        val base = PowerGridRules.maxFuelPerPriceSlot(resource)
        return if (resource == PowerGridResource.COAL && price in 1..4 && rules.coalExtraLowSlotCapacity > 0) {
            base + rules.coalExtraLowSlotCapacity
        } else {
            base
        }
    }

    fun initialResourceSlots(
        map: PowerGridMap,
        modules: Set<PowerGridModule>,
        fabledCard: PowerGridFabledCard?,
    ): Map<PowerGridResource, Map<Int, Int>> {
        val rules = PowerGridMapCatalog.specFor(map).rules
        val slots = PowerGridResource.entries.associateWith { resource ->
            val initial = when (resource) {
                PowerGridResource.COAL -> (1..8).associateWith { 3 }
                PowerGridResource.OIL -> (3..8).associateWith { 3 }
                PowerGridResource.GARBAGE -> (7..8).associateWith { 3 }
                PowerGridResource.URANIUM -> mapOf(14 to 1, 16 to 1)
            }.toMutableMap()
            initial
        }.toMutableMap()

        fun addCheap(resource: PowerGridResource, count: Int) {
            if (count <= 0) return
            val maxPrice = PowerGridRules.maxFuelPriceSlots(resource)
            val mapSlots = slots.getValue(resource).toMutableMap()
            var remaining = count
            for (price in 1..maxPrice) {
                if (remaining <= 0) break
                val perSlot = slotCapacity(resource, price, rules)
                val current = mapSlots[price] ?: 0
                if (current < perSlot) {
                    val add = minOf(remaining, perSlot - current)
                    mapSlots[price] = current + add
                    remaining -= add
                }
            }
            slots[resource] = mapSlots
        }

        fun removeCheap(resource: PowerGridResource, count: Int) {
            if (count <= 0) return
            val mapSlots = slots.getValue(resource).toMutableMap()
            var remaining = count
            for (price in mapSlots.keys.sorted()) {
                if (remaining <= 0) break
                val current = mapSlots[price] ?: 0
                val take = minOf(remaining, current)
                if (take > 0) {
                    val next = current - take
                    if (next <= 0) mapSlots.remove(price) else mapSlots[price] = next
                    remaining -= take
                }
            }
            slots[resource] = mapSlots
        }

        fun applyDelta(resource: PowerGridResource, delta: Int) {
            if (delta > 0) addCheap(resource, delta) else removeCheap(resource, -delta)
        }

        applyDelta(PowerGridResource.COAL, rules.coalStartDelta)
        applyDelta(PowerGridResource.OIL, rules.oilStartDelta)
        applyDelta(PowerGridResource.GARBAGE, rules.garbageStartDelta)
        applyDelta(PowerGridResource.URANIUM, rules.uraniumStartDelta)
        if (rules.biogas && rules.garbageStartDelta <= 0) {
            addCheap(PowerGridResource.GARBAGE, 9)
        }
        fabledCard?.startingResourceBonus?.forEach { (resource, amount) ->
            addCheap(resource, amount)
        }
        return slots.mapValues { (_, mapSlots) -> mapSlots.filterValues { it > 0 } }
    }

    fun replenishCounts(
        map: PowerGridMap,
        playerCount: Int,
        step: Int,
        fabledCard: PowerGridFabledCard?,
    ): Map<PowerGridResource, Int> {
        val rules = PowerGridMapCatalog.specFor(map).rules
        val safePlayers = playerCount.coerceIn(2, 6)
        val clampedStep = step.coerceIn(1, 3)
        val base = when (clampedStep) {
            1 -> mapOf(
                PowerGridResource.COAL to safePlayers,
                PowerGridResource.OIL to max(1, safePlayers - 1),
                PowerGridResource.GARBAGE to max(1, safePlayers - 2),
                PowerGridResource.URANIUM to max(1, safePlayers - 3),
            )
            2 -> mapOf(
                PowerGridResource.COAL to safePlayers + 2,
                PowerGridResource.OIL to safePlayers + 1,
                PowerGridResource.GARBAGE to safePlayers,
                PowerGridResource.URANIUM to max(2, safePlayers - 2),
            )
            else -> mapOf(
                PowerGridResource.COAL to safePlayers + 3,
                PowerGridResource.OIL to safePlayers + 2,
                PowerGridResource.GARBAGE to safePlayers + 1,
                PowerGridResource.URANIUM to max(3, safePlayers - 1),
            )
        }.toMutableMap()
        if (rules.resourceScarcity) {
            PowerGridResource.entries.forEach { base[it] = max(0, (base[it] ?: 0) - 1) }
        }
        if (clampedStep in 1..2 && rules.coalEarlyReplenishBonus > 0) {
            base[PowerGridResource.COAL] = (base[PowerGridResource.COAL] ?: 0) + rules.coalEarlyReplenishBonus
        }
        if (clampedStep >= 2 && rules.uraniumStep2Bonus > 0) {
            base[PowerGridResource.URANIUM] = (base[PowerGridResource.URANIUM] ?: 0) + rules.uraniumStep2Bonus
        }
        fabledCard?.let { card ->
            base[PowerGridResource.COAL] = max(0, (base[PowerGridResource.COAL] ?: 0) + card.coalReplenishDelta)
            base[PowerGridResource.OIL] = max(0, (base[PowerGridResource.OIL] ?: 0) + card.oilReplenishDelta)
            base[PowerGridResource.GARBAGE] = max(0, (base[PowerGridResource.GARBAGE] ?: 0) + card.garbageReplenishDelta)
            base[PowerGridResource.URANIUM] = max(0, (base[PowerGridResource.URANIUM] ?: 0) + card.uraniumReplenishDelta)
        }
        // Germany Energiewende / Nuclear Phase-Out: once Step 3 starts, uranium stops refilling.
        if (rules.uraniumStep3PhaseOut && clampedStep >= 3) {
            base[PowerGridResource.URANIUM] = 0
        }
        return base
    }

    /** Refills from the highest-priced empty spaces downward, matching Power Grid's market. */
    fun replenish(
        slots: Map<PowerGridResource, Map<Int, Int>>,
        counts: Map<PowerGridResource, Int>,
        rules: PowerGridMapRules = PowerGridMapRules(),
    ): Map<PowerGridResource, Map<Int, Int>> {
        val result = slots.mapValues { (_, value) -> value.toMutableMap() }.toMutableMap()
        for ((resource, amount) in counts) {
            if (amount <= 0) continue
            val maxPrice = PowerGridRules.maxFuelPriceSlots(resource)
            val mapSlots = result.getOrPut(resource) { mutableMapOf() }
            var remaining = amount
            for (price in maxPrice downTo 1) {
                if (remaining <= 0) break
                val perSlot = slotCapacity(resource, price, rules)
                val current = mapSlots[price] ?: 0
                if (current < perSlot) {
                    val add = minOf(remaining, perSlot - current)
                    mapSlots[price] = current + add
                    remaining -= add
                }
            }
        }
        return result.mapValues { (_, value) -> value.filterValues { it > 0 } }
    }

    /** Buys [quantity] units from the cheapest available spaces; returns updated slots + unit cost. */
    fun buy(
        slots: Map<PowerGridResource, Map<Int, Int>>,
        resource: PowerGridResource,
        quantity: Int,
        surchargePerUnit: Int = 0,
    ): Pair<Map<Int, Int>, Int>? {
        if (quantity <= 0) return slots[resource].orEmpty() to 0
        val mapSlots = slots[resource].orEmpty().toMutableMap()
        var remaining = quantity
        var cost = 0
        for (price in mapSlots.keys.sorted()) {
            if (remaining <= 0) break
            val available = mapSlots[price] ?: 0
            val take = minOf(remaining, available)
            if (take > 0) {
                cost += take * (price + surchargePerUnit)
                val left = available - take
                if (left <= 0) mapSlots.remove(price) else mapSlots[price] = left
                remaining -= take
            }
        }
        if (remaining > 0) return null
        return mapSlots.filterValues { it > 0 } to cost
    }

    fun availableUnits(slots: Map<Int, Int>?): Int = slots?.values?.sum() ?: 0

    fun cheapestPrice(slots: Map<Int, Int>?): Int? =
        slots?.entries?.filter { it.value > 0 }?.minOfOrNull { it.key }

    fun maxPrice(slots: Map<Int, Int>?): Int? =
        slots?.entries?.filter { it.value > 0 }?.maxOfOrNull { it.key }
}
