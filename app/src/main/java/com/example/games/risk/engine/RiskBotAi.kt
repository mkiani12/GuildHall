package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase
import kotlin.random.Random

/**
 * Tactical AI commander for Risk: Global Conquest.
 * Evaluates continent completion, border threats, favorable attack ratios,
 * card trade-ins, occupation balance, and front-line fortification.
 */
object RiskBotAi {

    fun chooseNextAction(state: RiskGameState, random: Random = Random.Default): RiskAction? {
        val active = state.activePlayer() ?: return null
        if (active.isEliminated || state.phaseEnum() == RiskPhase.GAME_OVER) return null

        return when (state.phaseEnum()) {
            RiskPhase.SETUP_CLAIM -> pickSetupClaim(state, active.id, random)
            RiskPhase.SETUP_REINFORCE -> pickReinforceAction(state, active.id, singleArmy = true)
            RiskPhase.REINFORCE -> pickReinforceOrTrade(state, active.id)
            RiskPhase.OCCUPY -> pickOccupyAction(state, active.id)
            RiskPhase.ATTACK -> pickAttackOrAdvance(state, active.id)
            RiskPhase.FORTIFY -> pickFortifyOrEndTurn(state, active.id)
            RiskPhase.GAME_OVER -> null
        }
    }

    private fun pickSetupClaim(state: RiskGameState, botId: String, random: Random): RiskAction? {
        val unclaimed = state.territories.values.filter { it.ownerId == null }.map { it.territoryId }
        if (unclaimed.isEmpty()) return null
        // Prefer small continents (Australia, South America) or neighbors of owned territories
        val preferred = unclaimed.maxByOrNull { tid ->
            val def = RiskWorldAtlas.byId[tid]!!
            val ownedInContinent = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
                .count { state.territories[it.id]?.ownerId == botId }
            val smallContinentBonus = when (def.continent) {
                RiskContinent.AUSTRALIA -> 4
                RiskContinent.SOUTH_AMERICA -> 3
                else -> 1
            }
            ownedInContinent * 3 + smallContinentBonus + random.nextInt(2)
        } ?: unclaimed.first()

        return RiskAction(
            senderId = botId,
            actionType = RiskActionTypes.CLAIM_TERRITORY,
            territoryId = preferred,
        )
    }

    private fun pickReinforceOrTrade(state: RiskGameState, botId: String): RiskAction? {
        val bot = state.playerById(botId) ?: return null
        val ownedIds = state.territories.values.filter { it.ownerId == botId }.map { it.territoryId }.toSet()
        // Mandatory trade at 5+, or proactive trade when holding 4+ cards with a valid set
        if (bot.cards.size >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE || bot.cards.size >= 4) {
            val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
            if (bestSet != null) {
                return RiskAction(
                    senderId = botId,
                    actionType = RiskActionTypes.TRADE_CARDS,
                    cardIds = bestSet.map { it.id },
                )
            }
        }
        if (bot.reinforcementsRemaining <= 0) {
            return RiskAction(
                senderId = botId,
                actionType = RiskActionTypes.CONFIRM_REINFORCE,
            )
        }
        return pickReinforceAction(state, botId, singleArmy = false)
    }

    private fun pickReinforceAction(state: RiskGameState, botId: String, singleArmy: Boolean): RiskAction? {
        val bot = state.playerById(botId) ?: return null
        if (bot.reinforcementsRemaining <= 0) return null
        val owned = state.territories.values.filter { it.ownerId == botId }
        if (owned.isEmpty()) return null

        // Prioritize front-line border territories bordering weaker enemies or nearly-complete continents
        val target = owned.maxByOrNull { t ->
            val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull 0
            val enemyNeighbors = def.neighbors.mapNotNull { state.territories[it] }
                .filter { it.ownerId != null && it.ownerId != botId }
            if (enemyNeighbors.isEmpty()) return@maxByOrNull -100
            val weakestEnemy = enemyNeighbors.minOf { it.armies }
            val continentDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
            val continentProgress = continentDefs.count { state.territories[it.id]?.ownerId == botId }
            val continentUrgency = if (continentProgress >= continentDefs.size - 2) 15 else 0
            (t.armies - weakestEnemy).coerceIn(-6, 10) + enemyNeighbors.size * 2 + continentUrgency
        } ?: owned.first()

        val amount = if (singleArmy) 1 else bot.reinforcementsRemaining.coerceAtMost(3)
        return RiskAction(
            senderId = botId,
            actionType = RiskActionTypes.PLACE_TROOPS,
            territoryId = target.territoryId,
            count = amount,
        )
    }

    private fun pickAttackOrAdvance(state: RiskGameState, botId: String): RiskAction {
        val bot = state.playerById(botId) ?: return RiskAction(senderId = botId, actionType = RiskActionTypes.END_ATTACK)
        val ownedIds = state.territories.values.filter { it.ownerId == botId }.map { it.territoryId }.toSet()

        // Mid-turn forced spoils trade at 6+ cards
        if (bot.cards.size >= 6) {
            val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
            if (bestSet != null) {
                return RiskAction(
                    senderId = botId,
                    actionType = RiskActionTypes.TRADE_CARDS,
                    cardIds = bestSet.map { it.id },
                )
            }
        }

        // Find best favorable attack (at least +2 advantage, or +1 if we haven't earned a card yet this turn)
        var bestPair: Pair<String, String>? = null
        var bestScore = Int.MIN_VALUE

        for (origin in state.territories.values) {
            if (origin.ownerId != botId || origin.armies < 3) continue
            val targets = RiskEngine.validAttackTargets(state, botId, origin.territoryId)
            for (targetId in targets) {
                val enemy = state.territories[targetId] ?: continue
                val ratioOk = origin.armies >= enemy.armies + 2 ||
                    (!state.conqueredTerritoryThisTurn && origin.armies >= enemy.armies + 1 && origin.armies >= 4)
                if (!ratioOk) continue

                val targetDef = RiskWorldAtlas.byId[targetId]!!
                val enemyOwner = enemy.ownerId
                // Extra incentive to break an enemy-held continent or finish our own!
                val breaksEnemyContinent = enemyOwner != null &&
                    RiskEngine.controlledContinentsFor(state.territories, enemyOwner).contains(targetDef.continent)
                val continentDefs = RiskWorldAtlas.territoriesByContinent[targetDef.continent].orEmpty()
                val myInContinent = continentDefs.count { state.territories[it.id]?.ownerId == botId }
                val finishesContinent = myInContinent == continentDefs.size - 1

                val score = (origin.armies - enemy.armies) * 3 +
                    (if (finishesContinent) 25 else 0) +
                    (if (breaksEnemyContinent) 18 else 0) +
                    (if (enemy.armies == 1) 5 else 0)

                if (score > bestScore) {
                    bestScore = score
                    bestPair = origin.territoryId to targetId
                }
            }
        }

        return if (bestPair != null) {
            val originArmies = state.territories[bestPair.first]?.armies ?: 3
            RiskAction(
                senderId = botId,
                actionType = RiskActionTypes.BLITZ,
                fromId = bestPair.first,
                toId = bestPair.second,
                attackDice = (originArmies - 1).coerceIn(1, 3),
                stopAtArmies = 1,
            )
        } else {
            RiskAction(senderId = botId, actionType = RiskActionTypes.END_ATTACK)
        }
    }

    private fun pickOccupyAction(state: RiskGameState, botId: String): RiskAction? {
        val pending = state.pendingOccupy ?: return null
        val fromDef = RiskWorldAtlas.byId[pending.fromTerritoryId]
        val fromHasEnemies = fromDef?.neighbors.orEmpty().any { n ->
            val owner = state.territories[n]?.ownerId
            owner != null && owner != botId
        }
        val moveCount = if (!fromHasEnemies) {
            pending.maxArmies // Safe interior origin — push all armies to the new front!
        } else {
            ((pending.minArmies + pending.maxArmies) / 2).coerceIn(pending.minArmies, pending.maxArmies)
        }
        return RiskAction(
            senderId = botId,
            actionType = RiskActionTypes.OCCUPY,
            count = moveCount,
        )
    }

    private fun pickFortifyOrEndTurn(state: RiskGameState, botId: String): RiskAction {
        // Move surplus armies from safe interior territories to the front line
        val owned = state.territories.values.filter { it.ownerId == botId }
        val safeOrigins = owned.filter { t ->
            t.armies >= 2 && RiskWorldAtlas.byId[t.territoryId]?.neighbors.orEmpty().all { n ->
                state.territories[n]?.ownerId == botId
            }
        }.sortedByDescending { it.armies }

        for (origin in safeOrigins) {
            val reachable = RiskEngine.reachableFortifyTargets(state, botId, origin.territoryId)
            val frontTarget = reachable.firstOrNull { destId ->
                RiskWorldAtlas.byId[destId]?.neighbors.orEmpty().any { n ->
                    val owner = state.territories[n]?.ownerId
                    owner != null && owner != botId
                }
            }
            if (frontTarget != null) {
                return RiskAction(
                    senderId = botId,
                    actionType = RiskActionTypes.FORTIFY,
                    fromId = origin.territoryId,
                    toId = frontTarget,
                    count = origin.armies - 1,
                )
            }
        }
        return RiskAction(senderId = botId, actionType = RiskActionTypes.SKIP_FORTIFY)
    }
}
