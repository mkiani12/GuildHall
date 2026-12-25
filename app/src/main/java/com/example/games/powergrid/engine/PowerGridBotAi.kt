package com.example.games.powergrid.engine

import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridResource
import kotlin.math.max
import kotlin.math.min

/** Deterministic Power Grid bot: evaluates plants, fuel needs and cheapest network links. */
object PowerGridBotAi {
    fun currentActorId(state: PowerGridMatchState): String? {
        if (state.pendingDiscardPlayerId != null) return state.pendingDiscardPlayerId
        return when (state.phase) {
            PowerGridPhase.AUCTION -> state.auction?.currentBidderId ?: state.currentPhasePlayerId()
            else -> state.currentPhasePlayerId()
        }
    }

    fun chooseAction(state: PowerGridMatchState): PowerGridAction? {
        if (state.phase == PowerGridPhase.GAME_OVER) return null
        val actorId = currentActorId(state) ?: return null
        val actor = state.playerById(actorId) ?: return null
        if (!actor.isBot) return null
        if (state.pendingDiscardPlayerId == actor.id) {
            val lowest = actor.plants.minByOrNull { owned ->
                PowerGridPlantCatalog.plantById(owned.plantId)?.number ?: Int.MAX_VALUE
            } ?: return null
            return PowerGridAction.DiscardPlant(actor.id, lowest.plantId)
        }
        return when (state.phase) {
            PowerGridPhase.AUCTION -> chooseAuctionAction(state, actor)
            PowerGridPhase.BUY_RESOURCES -> chooseBuyAction(state, actor)
            PowerGridPhase.BUILD_NETWORK -> chooseBuildAction(state, actor)
            PowerGridPhase.BUREAUCRACY -> PowerGridAction.ResolveBureaucracy(actor.id)
            PowerGridPhase.GAME_OVER -> null
        }
    }

    private fun chooseAuctionAction(state: PowerGridMatchState, actor: PowerGridPlayer): PowerGridAction? {
        val level = actor.botLevel.coerceIn(1, 3)
        val auction = state.auction
        if (auction != null) {
            val plant = PowerGridPlantCatalog.plantById(auction.plantId) ?: return PowerGridAction.PassBid(actor.id)
            val rawCeiling = when (level) {
                1 -> plant.number + plant.production + 1
                3 -> plant.number + plant.production * 2 + 8
                else -> plant.number + plant.production * 2 + 2
            }
            val ceiling = min(actor.money, rawCeiling)
            return if (auction.highBid + 1 <= ceiling && actor.money >= auction.highBid + 1) {
                PowerGridAction.RaiseBid(actor.id, auction.highBid + 1)
            } else {
                PowerGridAction.PassBid(actor.id)
            }
        }
        val maxPlants = com.example.games.powergrid.model.PowerGridRules.maxPlantsForPlayerCount(state.players.size)
        if (actor.plants.size >= maxPlants) {
            return PowerGridAction.PassAuction(actor.id)
        }
        val market = state.marketCurrent.mapNotNull { id -> PowerGridPlantCatalog.plantById(id)?.let { it to PowerGridEngine.minBidFor(state, it) } }
            .filter { it.second <= actor.money }
        if (market.isEmpty()) return PowerGridAction.PassAuction(actor.id)
        val chosen = if (state.round == 1 && actor.plants.isEmpty()) {
            market.minByOrNull { it.second }
        } else {
            market.maxByOrNull { (plant, minBid) ->
                when (level) {
                    1 -> plant.production * 8 + plant.number - minBid
                    3 -> plant.production * 16 + plant.number - minBid
                    else -> plant.production * 12 + plant.number - minBid
                }
            }
        } ?: return PowerGridAction.PassAuction(actor.id)
        return PowerGridAction.StartAuction(actor.id, chosen.first.id)
    }

    private fun chooseBuyAction(state: PowerGridMatchState, actor: PowerGridPlayer): PowerGridAction {
        val purchases = chooseFuelPurchases(state, actor)
        return if (purchases.isEmpty()) {
            PowerGridAction.SkipBuy(actor.id)
        } else {
            PowerGridAction.BuyResources(actor.id, purchases, marketChoice = 0)
        }
    }

    private fun chooseFuelPurchases(
        state: PowerGridMatchState,
        player: PowerGridPlayer,
    ): Map<PowerGridResource, Int> {
        val rules = PowerGridMapCatalog.specFor(state.map).rules
        val surcharge = rules.resourcePurchaseSurcharge
        val cashReserve = when (player.botLevel.coerceIn(1, 3)) {
            1 -> 15
            3 -> 2
            else -> 5
        }
        val budget = max(0, player.money - cashReserve)
        val purchases = mutableMapOf<PowerGridResource, Int>()
        for (owned in player.plants) {
            val plant = PowerGridPlantCatalog.plantById(owned.plantId) ?: continue
            if (plant.type.isRenewable) continue
            val storedCompatible = owned.stored.filterKeys { plant.type.accepts(it) }.values.sum()
            var needed = max(0, plant.resourceCost - storedCompatible)
            if (needed <= 0) continue
            val options = PowerGridResource.entries
                .filter { plant.type.accepts(it) }
                .sortedBy { resource ->
                    PowerGridMarket.cheapestPrice(state.resourceSlots[resource]) ?: Int.MAX_VALUE
                }
            for (resource in options) {
                if (needed <= 0) break
                val available = PowerGridMarket.availableUnits(state.resourceSlots[resource])
                val maxQty = min(needed, available)
                for (qty in maxQty downTo 1) {
                    val tentative = purchases.toMutableMap()
                    tentative[resource] = (tentative[resource] ?: 0) + qty
                    if (PowerGridNetwork.storeResources(player, tentative, state.modules) == null) continue
                    val cost = costOf(state, tentative, surcharge)
                    if (cost <= budget) {
                        purchases.clear()
                        purchases.putAll(tentative)
                        needed -= qty
                        break
                    }
                }
            }
        }
        return purchases
    }

    private fun costOf(
        state: PowerGridMatchState,
        purchases: Map<PowerGridResource, Int>,
        surcharge: Int,
    ): Int {
        val slots = state.resourceSlots.toMutableMap()
        var cost = 0
        for ((resource, qty) in purchases) {
            val result = PowerGridMarket.buy(slots, resource, qty, surcharge) ?: return Int.MAX_VALUE
            slots[resource] = result.first
            cost += result.second
        }
        return cost
    }

    private fun chooseBuildAction(state: PowerGridMatchState, actor: PowerGridPlayer): PowerGridAction {
        if (actor.id in state.endedBuildPlayers) {
            return PowerGridAction.EndBuildTurn(actor.id)
        }
        val legal = PowerGridNetwork.legalBuildOptions(state, actor)
            .filter { it.legal && it.cost <= actor.money }
            .let { options ->
                if (actor.botLevel.coerceIn(1, 3) == 1) {
                    val affordable = options.filter { it.cost <= max(10, actor.money / 2) }
                    affordable.ifEmpty { options }
                } else {
                    options
                }
            }
        val chosen = when (actor.botLevel.coerceIn(1, 3)) {
            3 -> legal.maxWithOrNull(
                compareBy<PowerGridBuildOption> { it.slotCost - it.connectionCost }
                    .thenByDescending { it.cost }
                    .thenBy { it.cityId },
            )
            else -> legal.minWithOrNull(
                compareBy<PowerGridBuildOption> { it.cost }
                    .thenBy { if (it.newNetwork) 1 else 0 }
                    .thenBy { it.cityId },
            )
        }
        return if (chosen != null) {
            PowerGridAction.BuildCity(actor.id, chosen.cityId, chosen.newNetwork)
        } else {
            PowerGridAction.EndBuildTurn(actor.id)
        }
    }
}
