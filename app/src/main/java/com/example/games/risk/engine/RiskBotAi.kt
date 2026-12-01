package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskSecretMissionDef
import com.example.games.risk.model.RiskVictoryMode
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 3-tier Tactical AI Commander for Risk: Global Conquest.
 *
 * - [RiskBotDifficulty.EASY]: Casual & forgiving. Adds randomized noise, waits until forced 5-card
 *   trade-ins, attacks cautiously without deep strategic focus, and spreads garrisons loosely.
 * - [RiskBotDifficulty.MEDIUM]: Solid Risk fundamentals. Pursues continent bonuses, trades sets at
 *   4+ cards, breaks rival continents, and shifts interior surplus to front lines.
 * - [RiskBotDifficulty.HARD]: Grand-strategy commander.
 *   * Secret Mission aware (focuses target continents, 18x2 garrisons, or target-color eliminations)
 *   * Continent Chokepoint defense (reinforces & fortifies critical inter-continental borders)
 *   * Targeted elimination hunting (hunts weakened rivals holding 3+ War Cards to trigger card cascades)
 *   * Probabilistic expected-value combat evaluation (exploits 3v2/3v1 edge, avoids overextending)
 *   * Threat-weighted occupy garrison splits & optimal front-line fortification.
 */
object RiskBotAi {

    /** Inter-continental chokepoints / gateways critical for holding continent bonuses. */
    private val chokepointIds: Set<String> = setOf(
        "alaska",
        "greenland",
        "central_america",
        "venezuela",
        "brazil",
        "iceland",
        "western_europe",
        "southern_europe",
        "ukraine",
        "north_africa",
        "egypt",
        "east_africa",
        "ural",
        "afghanistan",
        "middle_east",
        "siam",
        "kamchatka",
        "indonesia",
    )

    fun chooseNextAction(state: RiskGameState, random: Random = Random.Default): RiskAction? {
        val active = state.activePlayer() ?: return null
        if (active.isEliminated || state.phaseEnum() == RiskPhase.GAME_OVER) return null
        val difficulty = active.botDifficultyEnum()

        return when (state.phaseEnum()) {
            RiskPhase.SETUP_CLAIM -> pickSetupClaim(state, active, difficulty, random)
            RiskPhase.SETUP_REINFORCE -> pickReinforceAction(state, active, difficulty, singleArmy = true, random = random)
            RiskPhase.REINFORCE -> pickReinforceOrTrade(state, active, difficulty, random)
            RiskPhase.OCCUPY -> pickOccupyAction(state, active, difficulty, random)
            RiskPhase.ATTACK -> pickAttackOrAdvance(state, active, difficulty, random)
            RiskPhase.FORTIFY -> pickFortifyOrEndTurn(state, active, difficulty, random)
            RiskPhase.GAME_OVER -> null
        }
    }

    // ==================== SETUP CLAIM ====================

    private fun pickSetupClaim(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        val unclaimed = state.territories.values.filter { it.ownerId == null }.map { it.territoryId }
        if (unclaimed.isEmpty()) return null

        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet()

        val preferred = unclaimed.maxByOrNull { tid ->
            val def = RiskWorldAtlas.byId[tid]!!
            val continentDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
            val ownedInContinent = continentDefs.count { state.territories[it.id]?.ownerId == bot.id }
            val enemyInContinent = continentDefs.count {
                val o = state.territories[it.id]?.ownerId
                o != null && o != bot.id
            }
            val adjacentOwned = def.neighbors.count { state.territories[it]?.ownerId == bot.id }

            when (difficulty) {
                RiskBotDifficulty.EASY -> {
                    ownedInContinent * 2 + random.nextInt(9)
                }

                RiskBotDifficulty.MEDIUM -> {
                    val smallBonus = when (def.continent) {
                        RiskContinent.AUSTRALIA -> 5
                        RiskContinent.SOUTH_AMERICA -> 4
                        RiskContinent.AFRICA -> 2
                        else -> 1
                    }
                    ownedInContinent * 3 + adjacentOwned * 2 + smallBonus + random.nextInt(3)
                }

                RiskBotDifficulty.HARD -> {
                    val uncontestedBonus = if (enemyInContinent == 0) 6 else -enemyInContinent * 2
                    val continentValue = when (def.continent) {
                        RiskContinent.AUSTRALIA -> 9
                        RiskContinent.SOUTH_AMERICA -> 8
                        RiskContinent.NORTH_AMERICA -> 5
                        RiskContinent.AFRICA -> 5
                        RiskContinent.EUROPE -> 3
                        RiskContinent.ASIA -> 1
                    }
                    val missionBonus = if (def.continent in missionContinents) 14 else 0
                    val chokeBonus = if (tid in chokepointIds) 4 else 0
                    // Block rival who is about to lock down a small continent uncontested
                    val rivalLockThreat = continentDefs
                        .mapNotNull { state.territories[it.id]?.ownerId }
                        .filter { it != bot.id }
                        .groupingBy { it }
                        .eachCount()
                        .values
                        .maxOrNull() ?: 0
                    val blockBonus = if (rivalLockThreat >= continentDefs.size - 1) 12 else 0

                    ownedInContinent * 5 +
                        adjacentOwned * 3 +
                        uncontestedBonus +
                        continentValue +
                        missionBonus +
                        chokeBonus +
                        blockBonus +
                        random.nextInt(2)
                }
            }
        } ?: unclaimed.first()

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.CLAIM_TERRITORY,
            territoryId = preferred,
        )
    }

    // ==================== REINFORCE & CARD TRADE ====================

    private fun pickReinforceOrTrade(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        val ownedIds = state.territories.values
            .filter { it.ownerId == bot.id }
            .map { it.territoryId }
            .toSet()

        val shouldConsiderTrade = when (difficulty) {
            // Easy waits until forced at 5+ cards
            RiskBotDifficulty.EASY -> bot.cards.size >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE
            // Medium trades proactively at 4+ cards
            RiskBotDifficulty.MEDIUM -> bot.cards.size >= 4
            // Hard trades at 4+, or at 3 cards when the escalating ladder is high or a matching +2 owned card exists
            RiskBotDifficulty.HARD -> {
                val nextBonus = RiskEngine.nextCardSetBonus(state.setsTradedCount)
                val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
                val hasOwnedBonus = bestSet?.any { it.territoryId != null && it.territoryId in ownedIds } == true
                bot.cards.size >= 4 || (bestSet != null && (nextBonus >= 8 || hasOwnedBonus))
            }
        }

        if (shouldConsiderTrade) {
            val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
            if (bestSet != null) {
                return RiskAction(
                    senderId = bot.id,
                    actionType = RiskActionTypes.TRADE_CARDS,
                    cardIds = bestSet.map { it.id },
                )
            }
        }

        if (bot.reinforcementsRemaining <= 0) {
            return RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.CONFIRM_REINFORCE,
            )
        }

        return pickReinforceAction(state, bot, difficulty, singleArmy = false, random = random)
    }

    private fun pickReinforceAction(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        singleArmy: Boolean,
        random: Random,
    ): RiskAction? {
        if (bot.reinforcementsRemaining <= 0) return null
        val owned = state.territories.values.filter { it.ownerId == bot.id }
        if (owned.isEmpty()) return null

        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet()
        val missionTargetPlayerId = missionTargetPlayerId(state, bot, mission)
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val lucrativeElimTargets = lucrativeEliminationTargetIds(state, bot.id)
        val targetContinent = bestExpansionContinent(state, bot.id, missionContinents)

        val target = owned.maxByOrNull { t ->
            val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull Int.MIN_VALUE
            val enemyNeighbors = def.neighbors.mapNotNull { state.territories[it] }
                .filter { it.ownerId != null && it.ownerId != bot.id }

            if (enemyNeighbors.isEmpty()) {
                // Interior territory: only relevant in Hard if Secret Mission needs 18 territories with 2+ armies
                return@maxByOrNull if (
                    difficulty == RiskBotDifficulty.HARD &&
                    mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES &&
                    t.armies == 1
                ) {
                    24
                } else {
                    -200
                }
            }

            val totalEnemyArmies = enemyNeighbors.sumOf { it.armies }
            val weakestEnemy = enemyNeighbors.minOf { it.armies }
            val continentDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
            val myInContinent = continentDefs.count { state.territories[it.id]?.ownerId == bot.id }

            when (difficulty) {
                RiskBotDifficulty.EASY -> {
                    enemyNeighbors.size * 2 + random.nextInt(14)
                }

                RiskBotDifficulty.MEDIUM -> {
                    val continentUrgency = if (myInContinent >= continentDefs.size - 2) 15 else 0
                    (t.armies - weakestEnemy).coerceIn(-6, 10) +
                        enemyNeighbors.size * 2 +
                        continentUrgency +
                        random.nextInt(3)
                }

                RiskBotDifficulty.HARD -> {
                    var score = 0

                    // 1. Defend borders/chokepoints of continents we ALREADY control!
                    if (def.continent in controlledContinents) {
                        val deficit = (totalEnemyArmies - t.armies).coerceAtLeast(0)
                        score += 24 + deficit * 4 + (if (def.id in chokepointIds) 12 else 0)
                    }

                    // 2. Build spearhead to complete our best target continent (or Secret Mission continent)
                    val neighborsInTargetContinent = enemyNeighbors.filter {
                        RiskWorldAtlas.byId[it.territoryId]?.continent == targetContinent
                    }
                    if (neighborsInTargetContinent.isNotEmpty()) {
                        val missingInTarget = RiskWorldAtlas.territoriesByContinent[targetContinent].orEmpty()
                            .count { state.territories[it.id]?.ownerId != bot.id }
                        score += when {
                            missingInTarget == 1 -> 44
                            missingInTarget == 2 -> 32
                            else -> 18
                        }
                    }
                    if (def.continent in missionContinents && myInContinent < continentDefs.size) {
                        score += 22
                    }

                    // 3. Stage armies next to a weakened rival for card-looting elimination or Secret Mission kill
                    val bordersElimTarget = enemyNeighbors.any {
                        it.ownerId in lucrativeElimTargets || it.ownerId == missionTargetPlayerId
                    }
                    if (bordersElimTarget) {
                        score += 36
                    }

                    // 4. Break an opponent's held continent bonus immediately
                    val breaksRivalContinent = enemyNeighbors.any { en ->
                        val enOwner = en.ownerId ?: return@any false
                        val enCont = RiskWorldAtlas.byId[en.territoryId]?.continent ?: return@any false
                        RiskEngine.controlledContinentsFor(state.territories, enOwner).contains(enCont)
                    }
                    if (breaksRivalContinent) {
                        score += 26
                    }

                    // 5. Secret mission: 18 territories with 2+ armies
                    if (mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES && t.armies == 1) {
                        score += 28
                    }

                    // 6. Prefer concentrating into a viable strike stack rather than scattering 1-army fronts
                    val strikeMomentum = (t.armies - weakestEnemy).coerceIn(-4, 14) * 2
                    val threatPressure = (totalEnemyArmies - t.armies).coerceIn(-6, 12)
                    score + strikeMomentum + threatPressure + (if (def.id in chokepointIds) 6 else 0)
                }
            }
        } ?: owned.first()

        val amount = when {
            singleArmy -> 1
            difficulty == RiskBotDifficulty.EASY -> bot.reinforcementsRemaining.coerceAtMost(2)
            difficulty == RiskBotDifficulty.MEDIUM -> bot.reinforcementsRemaining.coerceAtMost(3)
            else -> {
                // Hard concentrates reinforcements cleanly into key spearheads (up to 5 per click, or 1 for 18x2 mission)
                if (mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES && target.armies == 1) {
                    1
                } else {
                    bot.reinforcementsRemaining.coerceAtMost(5)
                }
            }
        }

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.PLACE_TROOPS,
            territoryId = target.territoryId,
            count = amount,
        )
    }

    // ==================== ATTACK & BLITZ ====================

    private fun pickAttackOrAdvance(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction {
        val ownedIds = state.territories.values
            .filter { it.ownerId == bot.id }
            .map { it.territoryId }
            .toSet()

        // Mid-turn forced spoils trade at 6+ cards (or 5+ on Hard so bot snowballs immediately!)
        val midTurnTradeThreshold = if (difficulty == RiskBotDifficulty.HARD) 5 else 6
        if (bot.cards.size >= midTurnTradeThreshold) {
            val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
            if (bestSet != null) {
                return RiskAction(
                    senderId = bot.id,
                    actionType = RiskActionTypes.TRADE_CARDS,
                    cardIds = bestSet.map { it.id },
                )
            }
        }

        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet()
        val missionTargetPlayerId = missionTargetPlayerId(state, bot, mission)
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val lucrativeElimTargets = lucrativeEliminationTargetIds(state, bot.id)
        val targetContinent = bestExpansionContinent(state, bot.id, missionContinents)

        var bestOriginId: String? = null
        var bestTargetId: String? = null
        var bestScore = Int.MIN_VALUE
        var bestKeepFloor = 1

        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            val originDef = RiskWorldAtlas.byId[origin.territoryId] ?: continue
            val targets = RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)
            if (targets.isEmpty()) continue

            // On Hard, don't empty a vital chokepoint defending a controlled continent unless huge surplus
            val isDefendingHeldContinent = originDef.continent in controlledContinents &&
                originDef.id in chokepointIds

            for (targetId in targets) {
                val enemy = state.territories[targetId] ?: continue
                val targetDef = RiskWorldAtlas.byId[targetId] ?: continue
                val enemyOwner = enemy.ownerId

                val enemyTerritoriesCount = if (enemyOwner != null) {
                    RiskEngine.territoryCountFor(state, enemyOwner)
                } else 99
                val enemyCardsCount = enemyOwner?.let { state.playerById(it)?.cards?.size } ?: 0
                val isEliminationStrike = enemyOwner != null && enemyTerritoriesCount <= 2
                val breaksEnemyContinent = enemyOwner != null &&
                    RiskEngine.controlledContinentsFor(state.territories, enemyOwner).contains(targetDef.continent)

                val continentDefs = RiskWorldAtlas.territoriesByContinent[targetDef.continent].orEmpty()
                val myInTargetContinent = continentDefs.count { state.territories[it.id]?.ownerId == bot.id }
                val finishesContinent = myInTargetContinent == continentDefs.size - 1

                val attackAllowed = when (difficulty) {
                    RiskBotDifficulty.EASY -> {
                        // Easy is hesitant & stops early after earning 1 card, or attacks only with +3 surplus
                        if (state.conqueredTerritoryThisTurn && random.nextInt(100) < 40) {
                            false
                        } else {
                            origin.armies >= 3 && origin.armies >= enemy.armies + 3
                        }
                    }

                    RiskBotDifficulty.MEDIUM -> {
                        origin.armies >= 3 && (
                            origin.armies >= enemy.armies + 2 ||
                                (!state.conqueredTerritoryThisTurn && origin.armies >= enemy.armies + 1 && origin.armies >= 4)
                            )
                    }

                    RiskBotDifficulty.HARD -> {
                        val effectiveAttackers = origin.armies - 1
                        val strongRatio = when {
                            enemy.armies == 1 -> effectiveAttackers >= 2 // 2v1 or 3v1 strongly favors attacker
                            enemy.armies == 2 -> effectiveAttackers >= 4
                            else -> effectiveAttackers.toFloat() >= enemy.armies * 1.25f + 1.2f
                        }
                        val highValueStrike = finishesContinent ||
                            breaksEnemyContinent ||
                            isEliminationStrike ||
                            enemyOwner == missionTargetPlayerId
                        val cardGrab = !state.conqueredTerritoryThisTurn && effectiveAttackers >= enemy.armies + 1
                        (strongRatio || (highValueStrike && effectiveAttackers >= enemy.armies + 1) || cardGrab) &&
                            (!isDefendingHeldContinent || origin.armies >= enemy.armies + 4 || finishesContinent)
                    }
                }

                if (!attackAllowed) continue

                val score = when (difficulty) {
                    RiskBotDifficulty.EASY -> {
                        (origin.armies - enemy.armies) * 2 + random.nextInt(12)
                    }

                    RiskBotDifficulty.MEDIUM -> {
                        (origin.armies - enemy.armies) * 3 +
                            (if (finishesContinent) 25 else 0) +
                            (if (breaksEnemyContinent) 18 else 0) +
                            (if (enemy.armies == 1) 5 else 0)
                    }

                    RiskBotDifficulty.HARD -> {
                        val oddsEdge = ((origin.armies - 1) - enemy.armies) * 4
                        val finishBonus = if (finishesContinent) 55 + targetDef.continent.bonusArmies * 6 else 0
                        val targetContBonus = if (targetDef.continent == targetContinent) {
                            16 + myInTargetContinent * 3
                        } else 0
                        val missionContBonus = if (targetDef.continent in missionContinents) 30 else 0
                        val breakBonus = if (breaksEnemyContinent) 34 + targetDef.continent.bonusArmies * 5 else 0
                        val elimBonus = when {
                            enemyOwner == missionTargetPlayerId -> 50
                            isEliminationStrike && enemyCardsCount >= 3 -> 48 + enemyCardsCount * 8
                            enemyOwner in lucrativeElimTargets -> 28
                            else -> 0
                        }
                        val firstCardBonus = if (!state.conqueredTerritoryThisTurn && enemy.armies <= 2) 18 else 0
                        val overextendPenalty = if (isDefendingHeldContinent && origin.armies < enemy.armies + 6) -16 else 0
                        oddsEdge + finishBonus + targetContBonus + missionContBonus + breakBonus + elimBonus + firstCardBonus + overextendPenalty
                    }
                }

                if (score > bestScore) {
                    bestScore = score
                    bestOriginId = origin.territoryId
                    bestTargetId = targetId
                    bestKeepFloor = when {
                        difficulty == RiskBotDifficulty.HARD && isDefendingHeldContinent ->
                            ((origin.armies - enemy.armies - 1).coerceIn(1, 3))
                        else -> 1
                    }
                }
            }
        }

        if (bestOriginId != null && bestTargetId != null) {
            val originArmies = state.territories[bestOriginId]?.armies ?: 3
            return RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.BLITZ,
                fromId = bestOriginId,
                toId = bestTargetId,
                attackDice = (originArmies - 1).coerceIn(1, 3),
                stopAtArmies = bestKeepFloor,
            )
        }

        return RiskAction(senderId = bot.id, actionType = RiskActionTypes.END_ATTACK)
    }

    // ==================== OCCUPY ====================

    private fun pickOccupyAction(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        val pending = state.pendingOccupy ?: return null
        if (pending.minArmies >= pending.maxArmies) {
            return RiskAction(senderId = bot.id, actionType = RiskActionTypes.OCCUPY, count = pending.minArmies)
        }

        val fromThreat = enemyThreatAround(state, bot.id, pending.fromTerritoryId)
        val toThreat = enemyThreatAround(state, bot.id, pending.toTerritoryId)

        val moveCount = when (difficulty) {
            RiskBotDifficulty.EASY -> {
                random.nextInt(pending.minArmies, pending.maxArmies + 1)
            }

            RiskBotDifficulty.MEDIUM -> {
                if (fromThreat == 0) {
                    pending.maxArmies
                } else {
                    ((pending.minArmies + pending.maxArmies) / 2).coerceIn(pending.minArmies, pending.maxArmies)
                }
            }

            RiskBotDifficulty.HARD -> {
                val mission = activeSecretMission(state, bot)
                val originIsChokepoint = pending.fromTerritoryId in chokepointIds
                val destIsChokepoint = pending.toTerritoryId in chokepointIds

                when {
                    // Origin is now completely safe interior — push entire spearhead forward!
                    // (Except leave 2 if Secret Mission requires 18 territories with 2+ armies.)
                    fromThreat == 0 -> {
                        if (mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES) {
                            (pending.maxArmies - 1).coerceIn(pending.minArmies, pending.maxArmies)
                        } else {
                            pending.maxArmies
                        }
                    }
                    // Destination is safe interior — keep minimal garrison there and hold the frontier at origin
                    toThreat == 0 -> pending.minArmies
                    // Both territories face enemies: split proportionally to threat + chokepoint weight
                    else -> {
                        val weightedFrom = fromThreat + (if (originIsChokepoint) 4 else 0)
                        val weightedTo = toThreat + (if (destIsChokepoint) 4 else 0)
                        val toShare = weightedTo.toFloat() / (weightedFrom + weightedTo).coerceAtLeast(1)
                        val totalMovable = pending.maxArmies + 1 // total armies available across both minus 1
                        val desiredMove = (totalMovable * toShare).roundToInt()
                        desiredMove.coerceIn(pending.minArmies, pending.maxArmies)
                    }
                }
            }
        }

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.OCCUPY,
            count = moveCount,
        )
    }

    // ==================== FORTIFY ====================

    private fun pickFortifyOrEndTurn(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction {
        if (difficulty == RiskBotDifficulty.EASY && random.nextInt(100) < 45) {
            return RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_FORTIFY)
        }

        val owned = state.territories.values.filter { it.ownerId == bot.id }
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()

        if (difficulty != RiskBotDifficulty.HARD) {
            // Easy & Medium: move surplus from safe interior to any bordering front territory
            val safeOrigins = owned.filter { t ->
                t.armies >= 2 && enemyThreatAround(state, bot.id, t.territoryId) == 0
            }.sortedByDescending { it.armies }

            for (origin in safeOrigins) {
                val reachable = RiskEngine.reachableFortifyTargets(state, bot.id, origin.territoryId)
                val frontTarget = reachable.maxByOrNull { destId ->
                    enemyThreatAround(state, bot.id, destId)
                }?.takeIf { enemyThreatAround(state, bot.id, it) > 0 }

                if (frontTarget != null) {
                    val moveCount = if (difficulty == RiskBotDifficulty.EASY) {
                        ((origin.armies - 1) / 2).coerceAtLeast(1)
                    } else {
                        origin.armies - 1
                    }
                    return RiskAction(
                        senderId = bot.id,
                        actionType = RiskActionTypes.FORTIFY,
                        fromId = origin.territoryId,
                        toId = frontTarget,
                        count = moveCount,
                    )
                }
            }
            return RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_FORTIFY)
        }

        // HARD: Evaluate every reachable fortify pair (safe interior -> most exposed chokepoint/front)
        var bestMove: Triple<String, String, Int>? = null
        var bestValue = 0

        val candidateOrigins = owned.filter { t ->
            t.armies >= 2 && enemyThreatAround(state, bot.id, t.territoryId) == 0
        }.sortedByDescending { it.armies }

        for (origin in candidateOrigins) {
            val reachable = RiskEngine.reachableFortifyTargets(state, bot.id, origin.territoryId)
            if (reachable.isEmpty()) continue
            val movable = origin.armies - 1

            for (destId in reachable) {
                val destThreat = enemyThreatAround(state, bot.id, destId)
                if (destThreat <= 0) continue
                val destState = state.territories[destId] ?: continue
                val destDef = RiskWorldAtlas.byId[destId] ?: continue

                val deficit = (destThreat - destState.armies).coerceAtLeast(0)
                val heldChokepointBonus = if (destDef.continent in controlledContinents && destId in chokepointIds) 28 else 0
                val chokeBonus = if (destId in chokepointIds) 10 else 0
                val value = movable * 4 + deficit * 3 + heldChokepointBonus + chokeBonus
                if (value > bestValue) {
                    bestValue = value
                    bestMove = Triple(origin.territoryId, destId, movable)
                }
            }
        }

        return if (bestMove != null) {
            RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = bestMove.first,
                toId = bestMove.second,
                count = bestMove.third,
            )
        } else {
            RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_FORTIFY)
        }
    }

    // ==================== STRATEGIC HELPERS ====================

    private fun enemyThreatAround(state: RiskGameState, botId: String, territoryId: String): Int {
        val def = RiskWorldAtlas.byId[territoryId] ?: return 0
        return def.neighbors.mapNotNull { state.territories[it] }
            .filter { it.ownerId != null && it.ownerId != botId }
            .sumOf { it.armies }
    }

    private fun activeSecretMission(state: RiskGameState, bot: RiskPlayerState): RiskSecretMissionDef? {
        if (state.victoryModeEnum() != RiskVictoryMode.SECRET_MISSIONS) return null
        return bot.secretMissionId?.let { RiskWorldAtlas.missionById[it] }
    }

    private fun missionTargetPlayerId(
        state: RiskGameState,
        bot: RiskPlayerState,
        mission: RiskSecretMissionDef?,
    ): String? {
        if (mission?.kind != RiskMissionKind.ELIMINATE_TARGET_OR_24) return null
        val targetColor = mission.targetColorIndex ?: return null
        return state.players
            .firstOrNull { !it.isEliminated && it.id != bot.id && it.colorIndex == targetColor }
            ?.id
    }

    /** Identifies weakened opponents holding 3+ War Cards who are ripe for elimination card looting. */
    private fun lucrativeEliminationTargetIds(state: RiskGameState, botId: String): Set<String> {
        return state.players
            .filter { p ->
                !p.isEliminated &&
                    p.id != botId &&
                    p.cards.size >= 3 &&
                    RiskEngine.territoryCountFor(state, p.id) <= 4 &&
                    RiskEngine.totalArmiesFor(state, p.id) <= 10
            }
            .map { it.id }
            .toSet()
    }

    /** Picks the highest-value uncompleted continent to focus expansion on. */
    private fun bestExpansionContinent(
        state: RiskGameState,
        botId: String,
        missionContinents: Set<RiskContinent>,
    ): RiskContinent {
        return RiskContinent.entries.maxByOrNull { cont ->
            val defs = RiskWorldAtlas.territoriesByContinent[cont].orEmpty()
            val owned = defs.count { state.territories[it.id]?.ownerId == botId }
            if (owned == defs.size) return@maxByOrNull -1000 // already controlled
            val missing = defs.size - owned
            val ratio = (owned.toFloat() / defs.size.coerceAtLeast(1) * 40f).roundToInt()
            val enemyArmiesInCont = defs
                .mapNotNull { state.territories[it.id] }
                .filter { it.ownerId != botId }
                .sumOf { it.armies }
            val missionBonus = if (cont in missionContinents) 35 else 0
            ratio + cont.bonusArmies * 4 + missionBonus - missing * 4 - (enemyArmiesInCont / 3)
        } ?: RiskContinent.AUSTRALIA
    }
}
