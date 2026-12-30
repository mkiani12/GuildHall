package com.example.games.powergrid.engine

import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridOwnedPlant
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridPlantType
import com.example.games.powergrid.model.PowerGridPowerPlan
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import kotlin.math.max
import kotlin.math.min

data class PowerGridBuildOption(
    val cityId: String,
    val cityName: String,
    val legal: Boolean,
    val cost: Int = 0,
    val connectionCost: Int = 0,
    val slotCost: Int = 0,
    val pathCityIds: List<String> = emptyList(),
    val newNetwork: Boolean = false,
    val reason: String? = null,
)

/** Network-building, fuel-storage and bureaucracy power-plan calculations. */
object PowerGridNetwork {
    fun edgeCostDelta(state: PowerGridMatchState): Int =
        if (com.example.games.powergrid.model.PowerGridModule.FABLED in state.modules) {
            PowerGridPlantCatalog.fabledCardById(state.fabledCardId)?.connectionCostDelta ?: 0
        } else {
            0
        }

    fun buildOption(
        state: PowerGridMatchState,
        player: PowerGridPlayer,
        cityId: String,
        startNewNetwork: Boolean = false,
    ): PowerGridBuildOption {
        val graph = PowerGridMapGraph.forMap(state.map)
        val rules = graph.spec.rules
        val city = graph.cityById[cityId]
            ?: return PowerGridBuildOption(cityId, cityId, false, reason = "Unknown city")
        if (state.activeRegionIndices.isNotEmpty() && city.regionIndex !in state.activeRegionIndices) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "Region is inactive for this player count")
        }
        if (cityId in player.cities) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "Already connected")
        }
        val houseCount = state.cityHouseCount(cityId)
        if (houseCount >= state.step || houseCount >= 3) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "No city slot available in Step ${state.step}")
        }
        if (city.external && state.step < rules.externalCitiesFromStep) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "External city opens in Step ${rules.externalCitiesFromStep}")
        }
        val slotCost = 10 + 5 * houseCount
        val delta = edgeCostDelta(state)
        if (player.cities.isEmpty()) {
            return PowerGridBuildOption(
                cityId = cityId,
                cityName = city.name,
                legal = true,
                cost = slotCost,
                connectionCost = 0,
                slotCost = slotCost,
                pathCityIds = listOf(cityId),
                newNetwork = false,
            )
        }
        val ownedGroups = graph.networkGroupsOwned(player.cities)
        val targetGroup = city.networkId
        if (targetGroup in ownedGroups) {
            val path = graph.shortestPath(player.cities, cityId, delta, state.activeRegionIndices)
                ?: return PowerGridBuildOption(cityId, city.name, false, reason = "No route from your grid")
            return PowerGridBuildOption(
                cityId = cityId,
                cityName = city.name,
                legal = true,
                cost = path.cost + slotCost,
                connectionCost = path.cost,
                slotCost = slotCost,
                pathCityIds = path.cityIds,
                newNetwork = false,
            )
        }
        if (!startNewNetwork) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "Requires starting a new grid")
        }
        if (rules.maxNetworks <= 1 || ownedGroups.size >= rules.maxNetworks) {
            return PowerGridBuildOption(cityId, city.name, false, reason = "This map does not allow another network")
        }
        val connectionCost = (rules.secondNetworkBaseCost + delta).coerceAtLeast(0)
        return PowerGridBuildOption(
            cityId = cityId,
            cityName = city.name,
            legal = true,
            cost = connectionCost + slotCost,
            connectionCost = connectionCost,
            slotCost = slotCost,
            pathCityIds = listOf(cityId),
            newNetwork = true,
        )
    }

    fun buildOptions(
        state: PowerGridMatchState,
        player: PowerGridPlayer,
        startNewNetwork: Boolean = false,
    ): List<PowerGridBuildOption> =
        PowerGridMapGraph.forMap(state.map).cities.map { city ->
            buildOption(state, player, city.id, startNewNetwork)
        }

    fun legalBuildOptions(state: PowerGridMatchState, player: PowerGridPlayer): List<PowerGridBuildOption> =
        buildOptions(state, player, startNewNetwork = false).filter { it.legal } +
            buildOptions(state, player, startNewNetwork = true).filter { it.legal && it.newNetwork }

    fun maxStorageForPlant(plant: PowerGridPlant, modules: Set<PowerGridModule>): Int =
        capacityOf(plant, modules)

    private fun capacityOf(plant: PowerGridPlant, modules: Set<PowerGridModule>): Int {
        if (plant.type.isRenewable) return 0
        val base = plant.resourceCost * 2
        val warehouse = if (PowerGridModule.ROHSTOFFLAGER in modules) 2 else 0
        return (base + warehouse).coerceAtLeast(0)
    }

    /**
     * Rebalances all stored fuel (existing + additions) across compatible owned plants.
     * Returns null when the purchase exceeds combined storage.
     */
    fun storeResources(
        player: PowerGridPlayer,
        additions: Map<PowerGridResource, Int>,
        modules: Set<PowerGridModule>,
    ): PowerGridPlayer? {
        val existing = PowerGridResource.entries.associateWith { resource ->
            player.plants.sumOf { it.stored[resource] ?: 0 }
        }
        val totals = PowerGridResource.entries.associateWith { resource ->
            (existing[resource] ?: 0) + (additions[resource] ?: 0)
        }.filterValues { it > 0 }
        if (totals.values.any { it < 0 }) return null

        val plants = player.plants.mapNotNull { owned ->
            val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@mapNotNull null
            Triple(owned, plant, capacityOf(plant, modules))
        }
        val coalCap = plants.filter { it.second.type == PowerGridPlantType.COAL }.sumOf { it.third }
        val oilCap = plants.filter { it.second.type == PowerGridPlantType.OIL }.sumOf { it.third }
        val garbageCap = plants.filter { it.second.type == PowerGridPlantType.GARBAGE }.sumOf { it.third }
        val uraniumCap = plants.filter { it.second.type == PowerGridPlantType.URANIUM }.sumOf { it.third }
        val hybridCap = plants.filter { it.second.type == PowerGridPlantType.HYBRID }.sumOf { it.third }

        val coal = totals[PowerGridResource.COAL] ?: 0
        val oil = totals[PowerGridResource.OIL] ?: 0
        val garbage = totals[PowerGridResource.GARBAGE] ?: 0
        val uranium = totals[PowerGridResource.URANIUM] ?: 0
        if (garbage > garbageCap || uranium > uraniumCap) return null
        if (coal > coalCap + hybridCap || oil > oilCap + hybridCap) return null
        if (coal + oil > coalCap + oilCap + hybridCap) return null

        val newPlants = player.plants.associate { it.plantId to it.copy(stored = emptyMap()) }.toMutableMap()
        val plantById = player.plants.associateBy { it.plantId }

        fun fill(resource: PowerGridResource, amount: Int, type: PowerGridPlantType): Int {
            var remaining = amount
            for (owned in player.plants) {
                if (remaining <= 0) break
                val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: continue
                if (plant.type != type) continue
                val cap = capacityOf(plant, modules)
                val storedNow = newPlants.getValue(owned.plantId).stored
                val current = storedNow[resource] ?: 0
                val currentTotal = storedNow.values.sum()
                val add = min(remaining, cap - currentTotal)
                if (add > 0) {
                    val nextStored = newPlants.getValue(owned.plantId).stored.toMutableMap()
                    nextStored[resource] = current + add
                    newPlants[owned.plantId] = newPlants.getValue(owned.plantId).copy(stored = nextStored)
                    remaining -= add
                }
            }
            return remaining
        }

        val coalToDedicated = min(coal, coalCap)
        val oilToDedicated = min(oil, oilCap)
        var coalLeft = fill(PowerGridResource.COAL, coalToDedicated, PowerGridPlantType.COAL)
        var oilLeft = fill(PowerGridResource.OIL, oilToDedicated, PowerGridPlantType.OIL)
        val garbageLeft = fill(PowerGridResource.GARBAGE, garbage, PowerGridPlantType.GARBAGE)
        val uraniumLeft = fill(PowerGridResource.URANIUM, uranium, PowerGridPlantType.URANIUM)
        coalLeft += coal - coalToDedicated
        oilLeft += oil - oilToDedicated
        if (garbageLeft > 0 || uraniumLeft > 0) return null
        val hybridCoalLeft = fill(PowerGridResource.COAL, coalLeft, PowerGridPlantType.HYBRID)
        val hybridOilLeft = fill(PowerGridResource.OIL, oilLeft, PowerGridPlantType.HYBRID)
        if (hybridCoalLeft > 0 || hybridOilLeft > 0) return null

        // Ensure no plant lost its identity if catalog lookup skipped something.
        val rebuilt = player.plants.map { owned ->
            newPlants[owned.plantId] ?: owned.copy(stored = emptyMap())
        }
        if (rebuilt.size != plantById.size) return null
        return player.copy(plants = rebuilt)
    }

    fun plantIsRunnable(owned: PowerGridOwnedPlant, plant: PowerGridPlant): Boolean {
        if (plant.type.isRenewable) return true
        val stored = owned.stored.filterKeys { plant.type.accepts(it) }.values.sum()
        return stored >= plant.resourceCost
    }

    fun effectiveProduction(owned: PowerGridOwnedPlant, plant: PowerGridPlant): Int =
        (plant.production + owned.umspannwerkBonus + owned.storageTokens).coerceAtLeast(0)

    fun burnForPlant(owned: PowerGridOwnedPlant, plant: PowerGridPlant): Map<PowerGridResource, Int> {
        if (plant.type.isRenewable) return emptyMap()
        var remaining = plant.resourceCost
        val burn = mutableMapOf<PowerGridResource, Int>()
        for (resource in PowerGridResource.entries) {
            if (remaining <= 0) break
            if (!plant.type.accepts(resource)) continue
            val available = owned.stored[resource] ?: 0
            val take = min(remaining, available)
            if (take > 0) {
                burn[resource] = take
                remaining -= take
            }
        }
        return burn
    }

    /**
     * Validates a player-chosen Bureaucracy production selection ([activatedPlantIds] and optional
     * per-plant [fuelBurnByPlant] for hybrid fuel mix choices). Returns Pair(plan, error).
     */
    fun validateCustomPowerPlan(
        player: PowerGridPlayer,
        activatedPlantIds: List<String>,
        fuelBurnByPlant: Map<String, Map<PowerGridResource, Int>> = emptyMap(),
        poweredCitiesOverride: Int? = null,
    ): Pair<PowerGridPowerPlan?, String?> {
        if (activatedPlantIds.size != activatedPlantIds.distinct().size) {
            return null to "Duplicate power plant selected."
        }
        var totalCapacity = 0
        val totalBurn = mutableMapOf<PowerGridResource, Int>()
        for (plantId in activatedPlantIds) {
            val owned = player.ownedPlant(plantId)
                ?: return null to "You do not own plant $plantId."
            val plant = PowerGridPlantCatalog.plantById(plantId)
                ?: return null to "Unknown power plant $plantId."
            if (!plantIsRunnable(owned, plant)) {
                return null to "Plant #${plant.number} does not have enough stored fuel."
            }
            val customBurn = fuelBurnByPlant[plantId]
            val burn = if (customBurn != null) {
                if (plant.type.isRenewable) {
                    if (customBurn.values.any { it != 0 }) {
                        return null to "Renewable plant #${plant.number} does not burn fuel."
                    }
                    emptyMap()
                } else {
                    var sum = 0
                    for ((res, qty) in customBurn) {
                        if (qty < 0) return null to "Fuel burn cannot be negative."
                        if (qty > 0 && !plant.type.accepts(res)) {
                            return null to "Plant #${plant.number} cannot burn ${res.name.lowercase()}."
                        }
                        if (qty > (owned.stored[res] ?: 0)) {
                            return null to "Not enough ${res.name.lowercase()} stored on plant #${plant.number}."
                        }
                        sum += qty
                    }
                    if (sum != plant.resourceCost) {
                        return null to "Plant #${plant.number} requires exactly ${plant.resourceCost} fuel."
                    }
                    customBurn.filterValues { it > 0 }
                }
            } else {
                burnForPlant(owned, plant)
            }
            burn.forEach { (res, qty) ->
                totalBurn[res] = (totalBurn[res] ?: 0) + qty
            }
            totalCapacity += effectiveProduction(owned, plant)
        }
        val maxPowerable = min(player.cityCount, totalCapacity)
        val powered = if (poweredCitiesOverride != null) {
            if (poweredCitiesOverride < 0 || poweredCitiesOverride > maxPowerable) {
                return null to "Cannot power $poweredCitiesOverride cities (max $maxPowerable)."
            }
            poweredCitiesOverride
        } else {
            maxPowerable
        }
        val effectivePlantIds = if (powered == 0) emptyList() else activatedPlantIds
        val effectiveBurn = if (powered == 0) emptyMap() else totalBurn
        return PowerGridPowerPlan(
            playerId = player.id,
            activatedPlantIds = effectivePlantIds,
            resourcesToBurn = effectiveBurn,
            poweredCities = powered,
            payout = PowerGridRules.payoutForCities(powered),
        ) to null
    }

    /**
     * Chooses the optimal subset of runnable plants (maximizing powered cities, then minimizing
     * total fuel burned so renewables are preferred over burning fuel unnecessarily).
     */
    fun powerPlan(state: PowerGridMatchState, player: PowerGridPlayer): PowerGridPowerPlan {
        val cityCount = player.cityCount
        if (cityCount <= 0) {
            return PowerGridPowerPlan(player.id, emptyList(), emptyMap(), 0, PowerGridRules.payoutForCities(0))
        }
        data class Candidate(val owned: PowerGridOwnedPlant, val plant: PowerGridPlant, val production: Int, val fuelCost: Int)

        val runnable = player.plants.mapNotNull { owned ->
            val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@mapNotNull null
            if (!plantIsRunnable(owned, plant)) return@mapNotNull null
            val production = effectiveProduction(owned, plant)
            if (production <= 0) return@mapNotNull null
            val fuelCost = if (plant.type.isRenewable) 0 else plant.resourceCost
            Candidate(owned, plant, production, fuelCost)
        }

        // Player owns at most 3-4 plants (<= 16 subsets); exhaustive subset search is O(1) and optimal.
        var bestSubset: List<Candidate> = emptyList()
        var bestPowered = 0
        var bestFuel = Int.MAX_VALUE
        var bestPlantCount = Int.MAX_VALUE
        val subsetCount = 1 shl runnable.size.coerceAtMost(10)
        for (mask in 0 until subsetCount) {
            var cap = 0
            var fuel = 0
            var count = 0
            for (i in runnable.indices) {
                if ((mask and (1 shl i)) != 0) {
                    cap += runnable[i].production
                    fuel += runnable[i].fuelCost
                    count++
                }
            }
            val powered = min(cityCount, cap)
            val better = powered > bestPowered ||
                (powered == bestPowered && fuel < bestFuel) ||
                (powered == bestPowered && fuel == bestFuel && count < bestPlantCount)
            if (better) {
                bestPowered = powered
                bestFuel = fuel
                bestPlantCount = count
                bestSubset = runnable.filterIndexed { i, _ -> (mask and (1 shl i)) != 0 }
            }
        }
        val burn = mutableMapOf<PowerGridResource, Int>()
        for (candidate in bestSubset) {
            burnForPlant(candidate.owned, candidate.plant).forEach { (resource, qty) ->
                burn[resource] = (burn[resource] ?: 0) + qty
            }
        }
        return PowerGridPowerPlan(
            playerId = player.id,
            activatedPlantIds = bestSubset.map { it.owned.plantId },
            resourcesToBurn = burn,
            poweredCities = bestPowered,
            payout = PowerGridRules.payoutForCities(bestPowered),
        )
    }

    fun applyPowerPlan(
        player: PowerGridPlayer,
        plan: PowerGridPowerPlan,
        modules: Set<PowerGridModule>,
        fuelBurnByPlant: Map<String, Map<PowerGridResource, Int>> = emptyMap(),
    ): PowerGridPlayer {
        val activated = if (plan.poweredCities <= 0) emptySet() else plan.activatedPlantIds.toSet()
        val updatedPlants = if (activated.isEmpty()) {
            player.plants
        } else {
            player.plants.map { owned ->
                if (owned.plantId !in activated) return@map owned
                val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: return@map owned
                val burn = fuelBurnByPlant[owned.plantId] ?: burnForPlant(owned, plant)
                val nextStored = owned.stored.toMutableMap()
                burn.forEach { (resource, qty) ->
                    val left = (nextStored[resource] ?: 0) - qty
                    if (left <= 0) nextStored.remove(resource) else nextStored[resource] = left
                }
                owned.copy(stored = nextStored.filterValues { it > 0 })
            }
        }
        val shareDividend = if (PowerGridModule.STOCK_COMPANIES in modules) {
            player.shares * PowerGridRules.SHARE_DIVIDEND
        } else {
            0
        }
        val income = plan.payout + shareDividend
        return player.copy(
            money = player.money + income,
            plants = updatedPlants,
            lastPoweredCities = plan.poweredCities,
            lastIncome = income,
            totalIncomeEarned = player.totalIncomeEarned + income,
        )
    }
}
