package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskSecretMissionDef
import com.example.games.risk.model.RiskVictoryMode
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * 3-tier Tactical AI Commander for Risk: Global Conquest (Classic, Secret Missions, & Revised Edition 2008).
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
            RiskPhase.SETUP_CAPITALS -> pickCapitalPlacement(state, active, difficulty, random)
            RiskPhase.REINFORCE -> pickReinforceOrTrade(state, active, difficulty, random)
            RiskPhase.STARTING_MANEUVER -> pickStartingManeuver(state, active, difficulty, random)
            RiskPhase.OCCUPY -> pickOccupyAction(state, active, difficulty, random)
            RiskPhase.ATTACK -> pickAttackOrAdvance(state, active, difficulty, random)
            RiskPhase.PLACE_AIRFIELD -> pickAirfieldPlacement(state, active, difficulty, random)
            RiskPhase.FORTIFY -> pickFortifyOrEndTurn(state, active, difficulty, random)
            RiskPhase.GAME_OVER -> null
        }
    }

    // ==================== REVISED EDITION: CAPITAL & AIRFIELD PLACEMENT ====================

    private fun pickCapitalPlacement(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        val owned = state.territories.values.filter { it.ownerId == bot.id }
        if (owned.isEmpty()) return null
        val nonCities = owned.filter { !state.isCityTerritory(it.territoryId) && it.territoryId !in state.capitals.values }
        val candidates = if (nonCities.isNotEmpty()) nonCities else owned.filter { it.territoryId !in state.capitals.values }
        if (candidates.isEmpty()) return null

        val chosen = when (difficulty) {
            RiskBotDifficulty.EASY -> candidates[random.nextInt(candidates.size)]
            RiskBotDifficulty.MEDIUM -> candidates.maxByOrNull { t ->
                val def = RiskWorldAtlas.byId[t.territoryId]
                val friendlyNeighbors = def?.neighbors?.count { state.territories[it]?.ownerId == bot.id } ?: 0
                t.armies * 3 + friendlyNeighbors * 4 + random.nextInt(4)
            } ?: candidates.first()
            RiskBotDifficulty.HARD -> candidates.maxByOrNull { t ->
                val def = RiskWorldAtlas.byId[t.territoryId]
                val friendlyNeighbors = def?.neighbors?.count { state.territories[it]?.ownerId == bot.id } ?: 0
                val enemyThreat = enemyThreatAround(state, bot.id, t.territoryId)
                val continentOwned = def?.let { d ->
                    RiskWorldAtlas.territoriesByContinent[d.continent].orEmpty().count { state.territories[it.id]?.ownerId == bot.id }
                } ?: 0
                val interiorBonus = if (enemyThreat == 0) 14 else 0
                val nearbyCities = def?.neighbors?.count { state.isCityTerritory(it) } ?: 0
                t.armies * 5 + friendlyNeighbors * 6 + continentOwned * 3 + interiorBonus + nearbyCities * 2 - enemyThreat * 2
            } ?: candidates.first()
        }

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.PLACE_CAPITAL,
            territoryId = chosen.territoryId,
        )
    }

    private fun pickAirfieldPlacement(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        val owned = state.territories.values.filter { it.ownerId == bot.id }
        if (owned.isEmpty()) return null
        val isMajor = state.pendingAirfieldIsMajor == true
        val homeCapitalId = state.capitals[bot.id]

        val chosen = when (difficulty) {
            RiskBotDifficulty.EASY -> owned[random.nextInt(owned.size)]
            else -> owned.maxByOrNull { t ->
                val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull Int.MIN_VALUE
                val enemyThreat = enemyThreatAround(state, bot.id, t.territoryId)
                val adjacentEnemyTargets = def.neighbors.count { n ->
                    val o = state.territories[n]?.ownerId
                    o != null && o != bot.id
                }
                val adjacentEnemyCitiesOrCaps = def.neighbors.count { n ->
                    val o = state.territories[n]?.ownerId
                    o != null && o != bot.id && state.isCityOrCapital(n)
                }
                val homeCapBonus = if (!isMajor && (t.territoryId == homeCapitalId || (homeCapitalId != null && RiskWorldAtlas.areNeighbors(t.territoryId, homeCapitalId)))) 30 else 0
                val cityBonus = if (state.isCityOrCapital(t.territoryId)) 14 else 0
                val chokeBonus = if (t.territoryId in chokepointIds) 12 else 0
                val existingPenalty = if (state.airfieldAt(t.territoryId)?.ownerId == bot.id) -40 else 0
                if (isMajor) {
                    // Command Airfield (+1 Atk & Def): put on strongest frontline staging hub
                    t.armies * 3 + adjacentEnemyTargets * 10 + adjacentEnemyCitiesOrCaps * 14 + cityBonus + chokeBonus + existingPenalty
                } else {
                    // Defense Airfield (+1 Def): protect Home Capital, threatened Cities, and chokepoints
                    homeCapBonus + enemyThreat * 3 + cityBonus + chokeBonus + (if (adjacentEnemyTargets > 0) 10 else 0) + existingPenalty
                }
            } ?: owned.first()
        }

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.PLACE_AIRFIELD,
            territoryId = chosen.territoryId,
        )
    }

    private fun pickStartingManeuver(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction {
        val move = chooseBestFortifyMove(state, bot, difficulty, random)
        return if (move != null) {
            RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = move.first,
                toId = move.second,
                count = move.third,
            )
        } else {
            RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_STARTING_MANEUVER)
        }
    }

    private fun pickBestClaimableObjective(state: RiskGameState, bot: RiskPlayerState): RiskAction? {
        if (!state.isRevisedMode() || bot.hasClaimedObjectiveThisTurn) return null
        val claimable = RiskEngine.claimableObjectivesFor(state, bot.id)
        if (claimable.isEmpty()) return null
        // Prefer Major Objectives first (stronger hidden rewards)
        val pick = claimable.sortedByDescending { if (it.tierEnum() == RiskObjectiveTier.MAJOR) 2 else 1 }.first()
        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.CLAIM_OBJECTIVE,
            objectiveId = pick.id,
        )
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
        // Claim an already-fulfilled Revised Objective immediately if eligible
        pickBestClaimableObjective(state, bot)?.let { return it }

        if (state.isRevisedMode()) {
            val totalStars = bot.cards.sumOf { it.stars.coerceIn(1, 2) }
            val homeCapLost = !RiskEngine.controlsHomeCapital(state, bot.id)
            val closeToWin = bot.claimedObjectiveIds.size >= 2
            val shouldTradeStars = when (difficulty) {
                RiskBotDifficulty.EASY -> totalStars >= 4
                RiskBotDifficulty.MEDIUM -> totalStars >= 6 || (totalStars >= 4 && (homeCapLost || closeToWin))
                RiskBotDifficulty.HARD -> totalStars >= 8 || (totalStars >= 5 && (homeCapLost || closeToWin)) || totalStars >= 10
            }
            if (shouldTradeStars) {
                val maxCap = when (difficulty) {
                    RiskBotDifficulty.EASY -> 5
                    RiskBotDifficulty.MEDIUM -> 8
                    RiskBotDifficulty.HARD -> RiskEngine.REVISED_MAX_TRADE_STARS
                }
                val bestStarCards = RiskEngine.findBestRevisedStarCards(bot.cards, maxStars = maxCap)
                if (bestStarCards != null) {
                    return RiskAction(
                        senderId = bot.id,
                        actionType = RiskActionTypes.TRADE_CARDS,
                        cardIds = bestStarCards.map { it.id },
                    )
                }
            }
        } else {
            val ownedIds = state.territories.values
                .filter { it.ownerId == bot.id }
                .map { it.territoryId }
                .toSet()

            val shouldConsiderTrade = when (difficulty) {
                RiskBotDifficulty.EASY -> bot.cards.size >= RiskEngine.MAX_HAND_BEFORE_FORCED_TRADE
                RiskBotDifficulty.MEDIUM -> bot.cards.size >= 4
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

        val isRevised = state.isRevisedMode()
        val homeCapitalId = if (isRevised) state.capitals[bot.id] else null
        val objectiveContinents = if (isRevised) revisedObjectiveContinents(state) else emptySet()
        val wantsCities = isRevised && state.objectives.any {
            !it.isClaimed && it.typeEnum() in setOf(
                RiskObjectiveType.CONTROL_8_CITIES,
                RiskObjectiveType.CONTROL_11_CITIES,
                RiskObjectiveType.CONQUER_4_CITIES_IN_TURN,
            )
        }
        val wantsEnemyCaps = isRevised && state.objectives.any {
            !it.isClaimed && it.typeEnum() in setOf(
                RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL,
                RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS,
                RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES,
            )
        }

        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet() + objectiveContinents
        val missionTargetPlayerId = missionTargetPlayerId(state, bot, mission)
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val lucrativeElimTargets = lucrativeEliminationTargetIds(state, bot.id)
        val targetContinent = bestExpansionContinent(state, bot.id, missionContinents)

        val target = owned.maxByOrNull { t ->
            val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull Int.MIN_VALUE
            val enemyNeighbors = def.neighbors.mapNotNull { state.territories[it] }
                .filter { it.ownerId != null && it.ownerId != bot.id }

            if (enemyNeighbors.isEmpty()) {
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
                    val capBonus = if (t.territoryId == homeCapitalId && totalEnemyArmies > t.armies) 8 else 0
                    enemyNeighbors.size * 2 + capBonus + random.nextInt(14)
                }

                RiskBotDifficulty.MEDIUM -> {
                    val continentUrgency = if (myInContinent >= continentDefs.size - 2) 15 else 0
                    val homeCapDefense = if (t.territoryId == homeCapitalId && totalEnemyArmies >= t.armies) 22 else 0
                    val bordersCityOrCap = if (isRevised && enemyNeighbors.any { state.isCityOrCapital(it.territoryId) }) 14 else 0
                    (t.armies - weakestEnemy).coerceIn(-6, 10) +
                        enemyNeighbors.size * 2 +
                        continentUrgency +
                        homeCapDefense +
                        bordersCityOrCap +
                        random.nextInt(3)
                }

                RiskBotDifficulty.HARD -> {
                    var score = 0

                    // 0. Revised Edition: Protect own Home Capital (especially critical near 3 Objectives!)
                    if (isRevised && t.territoryId == homeCapitalId) {
                        val urgency = if (bot.claimedObjectiveIds.size >= 2) 48 else 26
                        val deficit = (totalEnemyArmies - t.armies).coerceAtLeast(0)
                        score += urgency + deficit * 5
                    }
                    // Revised Edition: Stage armies adjacent to stolen Home Capital or Enemy Capitals/Cities
                    if (isRevised) {
                        if (homeCapitalId != null && enemyNeighbors.any { it.territoryId == homeCapitalId }) {
                            score += 56
                        }
                        if (enemyNeighbors.any { state.isAnyCapital(it.territoryId) }) {
                            score += if (wantsEnemyCaps) 38 else 20
                        }
                        if (enemyNeighbors.any { state.isCityTerritory(it.territoryId) }) {
                            score += if (wantsCities) 26 else 14
                        }
                        if (state.isCityTerritory(t.territoryId) && totalEnemyArmies > t.armies) {
                            score += 16
                        }
                    }

                    // 1. Defend borders/chokepoints of continents we ALREADY control!
                    if (def.continent in controlledContinents) {
                        val deficit = (totalEnemyArmies - t.armies).coerceAtLeast(0)
                        score += 24 + deficit * 4 + (if (def.id in chokepointIds) 12 else 0)
                    }

                    // 2. Build spearhead to complete our best target continent (or Mission/Objective continent)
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
                        score += 24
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
        // Revised Edition: claim any fulfilled Objective immediately!
        pickBestClaimableObjective(state, bot)?.let { return it }

        val ownedIds = state.territories.values
            .filter { it.ownerId == bot.id }
            .map { it.territoryId }
            .toSet()

        if (!state.isRevisedMode()) {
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
        }

        val isRevised = state.isRevisedMode()
        val homeCapitalId = if (isRevised) state.capitals[bot.id] else null
        val objectiveContinents = if (isRevised) revisedObjectiveContinents(state) else emptySet()
        val wantsCities = isRevised && state.objectives.any {
            !it.isClaimed && it.typeEnum() in setOf(
                RiskObjectiveType.CONTROL_8_CITIES,
                RiskObjectiveType.CONTROL_11_CITIES,
                RiskObjectiveType.CONQUER_4_CITIES_IN_TURN,
            )
        }
        val wantsEnemyCaps = isRevised && state.objectives.any {
            !it.isClaimed && it.typeEnum() in setOf(
                RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL,
                RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS,
                RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES,
            )
        }

        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet() + objectiveContinents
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

            val isDefendingHeldContinent = originDef.continent in controlledContinents &&
                originDef.id in chokepointIds
            val isHomeCapitalOrigin = isRevised && origin.territoryId == homeCapitalId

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

                val isTargetOwnStolenCap = isRevised && targetId == homeCapitalId
                val isTargetEnemyCap = isRevised && state.isAnyCapital(targetId) && !isTargetOwnStolenCap
                val isTargetCity = isRevised && state.isCityTerritory(targetId)

                // Account for Capital 3-die defense & enemy Airfield +1 defense when evaluating effective enemy strength
                val defHardnessExtra = if (isRevised) {
                    (if (state.isAnyCapital(targetId) && enemy.armies >= 3) 2 else 0) +
                        (if (enemyOwner != null && RiskEngine.hasDefenseAirfieldSupport(state, enemyOwner, targetId)) 2 else 0) -
                        (if (RiskEngine.hasAttackAirfieldSupport(state, bot.id, targetId)) 1 else 0)
                } else 0
                val effectiveEnemyStrength = (enemy.armies + defHardnessExtra).coerceAtLeast(1)

                val attackAllowed = when (difficulty) {
                    RiskBotDifficulty.EASY -> {
                        if (state.conqueredTerritoryThisTurn && random.nextInt(100) < 40) {
                            false
                        } else {
                            origin.armies >= 3 && origin.armies >= enemy.armies + 3
                        }
                    }

                    RiskBotDifficulty.MEDIUM -> {
                        origin.armies >= 3 && (
                            origin.armies >= effectiveEnemyStrength + 2 ||
                                (!state.conqueredTerritoryThisTurn && origin.armies >= enemy.armies + 1 && origin.armies >= 4) ||
                                (isTargetOwnStolenCap && origin.armies >= enemy.armies + 1)
                            )
                    }

                    RiskBotDifficulty.HARD -> {
                        val effectiveAttackers = origin.armies - 1
                        val strongRatio = when {
                            effectiveEnemyStrength == 1 -> effectiveAttackers >= 2
                            effectiveEnemyStrength == 2 -> effectiveAttackers >= 4
                            else -> effectiveAttackers.toFloat() >= effectiveEnemyStrength * 1.25f + 1.2f
                        }
                        val highValueStrike = finishesContinent ||
                            breaksEnemyContinent ||
                            isEliminationStrike ||
                            enemyOwner == missionTargetPlayerId ||
                            isTargetOwnStolenCap ||
                            (isTargetEnemyCap && wantsEnemyCaps) ||
                            (isTargetCity && wantsCities)
                        val cardGrab = !state.conqueredTerritoryThisTurn && effectiveAttackers >= effectiveEnemyStrength + 1
                        val guardOriginOk = (!isDefendingHeldContinent && !isHomeCapitalOrigin) ||
                            origin.armies >= effectiveEnemyStrength + 4 ||
                            finishesContinent ||
                            isTargetOwnStolenCap
                        (strongRatio || (highValueStrike && effectiveAttackers >= effectiveEnemyStrength + 1) || cardGrab) && guardOriginOk
                    }
                }

                if (!attackAllowed) continue

                val score = when (difficulty) {
                    RiskBotDifficulty.EASY -> {
                        (origin.armies - enemy.armies) * 2 + (if (isTargetCity) 4 else 0) + random.nextInt(12)
                    }

                    RiskBotDifficulty.MEDIUM -> {
                        (origin.armies - effectiveEnemyStrength) * 3 +
                            (if (finishesContinent) 25 else 0) +
                            (if (breaksEnemyContinent) 18 else 0) +
                            (if (isTargetOwnStolenCap) 45 else 0) +
                            (if (isTargetEnemyCap) 22 else 0) +
                            (if (isTargetCity) 14 else 0) +
                            (if (enemy.armies == 1) 5 else 0)
                    }

                    RiskBotDifficulty.HARD -> {
                        val oddsEdge = ((origin.armies - 1) - effectiveEnemyStrength) * 4
                        val finishBonus = if (finishesContinent) 55 + targetDef.continent.bonusArmies * 6 else 0
                        val targetContBonus = if (targetDef.continent == targetContinent) {
                            16 + myInTargetContinent * 3
                        } else 0
                        val missionContBonus = if (targetDef.continent in missionContinents) 30 else 0
                        val breakBonus = if (breaksEnemyContinent) 34 + targetDef.continent.bonusArmies * 5 else 0
                        val revisedTargetBonus = when {
                            isTargetOwnStolenCap -> 85
                            isTargetEnemyCap && wantsEnemyCaps -> 52
                            isTargetEnemyCap -> 26
                            isTargetCity && wantsCities -> 30
                            isTargetCity -> 16
                            else -> 0
                        }
                        val elimBonus = when {
                            enemyOwner == missionTargetPlayerId -> 50
                            isEliminationStrike && enemyCardsCount >= 3 -> 48 + enemyCardsCount * 8
                            enemyOwner in lucrativeElimTargets -> 28
                            else -> 0
                        }
                        val firstCardBonus = if (!state.conqueredTerritoryThisTurn && enemy.armies <= 2) 18 else 0
                        val overextendPenalty = if ((isDefendingHeldContinent || isHomeCapitalOrigin) && origin.armies < effectiveEnemyStrength + 6) -16 else 0
                        oddsEdge + finishBonus + targetContBonus + missionContBonus + breakBonus + revisedTargetBonus + elimBonus + firstCardBonus + overextendPenalty
                    }
                }

                if (score > bestScore) {
                    bestScore = score
                    bestOriginId = origin.territoryId
                    bestTargetId = targetId
                    bestKeepFloor = when {
                        difficulty == RiskBotDifficulty.HARD && (isDefendingHeldContinent || isHomeCapitalOrigin) ->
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
                val originIsChokepoint = pending.fromTerritoryId in chokepointIds || state.isAnyCapital(pending.fromTerritoryId)
                val destIsChokepoint = pending.toTerritoryId in chokepointIds || state.isAnyCapital(pending.toTerritoryId)

                when {
                    fromThreat == 0 -> {
                        if (mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES) {
                            (pending.maxArmies - 1).coerceIn(pending.minArmies, pending.maxArmies)
                        } else {
                            pending.maxArmies
                        }
                    }
                    toThreat == 0 -> pending.minArmies
                    else -> {
                        val weightedFrom = fromThreat + (if (originIsChokepoint) 5 else 0)
                        val weightedTo = toThreat + (if (destIsChokepoint) 5 else 0)
                        val toShare = weightedTo.toFloat() / (weightedFrom + weightedTo).coerceAtLeast(1)
                        val totalMovable = pending.maxArmies + 1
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
        // Revised Edition: claim any fulfilled Objective before ending turn!
        pickBestClaimableObjective(state, bot)?.let { return it }

        if (difficulty == RiskBotDifficulty.EASY && random.nextInt(100) < 45) {
            return RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_FORTIFY)
        }

        val move = chooseBestFortifyMove(state, bot, difficulty, random)
        return if (move != null) {
            RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.FORTIFY,
                fromId = move.first,
                toId = move.second,
                count = move.third,
            )
        } else {
            RiskAction(senderId = bot.id, actionType = RiskActionTypes.SKIP_FORTIFY)
        }
    }

    private fun chooseBestFortifyMove(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): Triple<String, String, Int>? {
        val owned = state.territories.values.filter { it.ownerId == bot.id }
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val homeCapitalId = if (state.isRevisedMode()) state.capitals[bot.id] else null

        if (difficulty != RiskBotDifficulty.HARD) {
            val safeOrigins = owned.filter { t ->
                t.armies >= 2 && enemyThreatAround(state, bot.id, t.territoryId) == 0 && t.territoryId != homeCapitalId
            }.sortedByDescending { it.armies }

            for (origin in safeOrigins) {
                val reachable = RiskEngine.reachableFortifyTargets(state, bot.id, origin.territoryId)
                val frontTarget = reachable.maxByOrNull { destId ->
                    val threat = enemyThreatAround(state, bot.id, destId)
                    threat + (if (destId == homeCapitalId && threat > 0) 20 else 0)
                }?.takeIf { enemyThreatAround(state, bot.id, it) > 0 }

                if (frontTarget != null) {
                    val moveCount = if (difficulty == RiskBotDifficulty.EASY) {
                        ((origin.armies - 1) / 2).coerceAtLeast(1)
                    } else {
                        origin.armies - 1
                    }
                    return Triple(origin.territoryId, frontTarget, moveCount)
                }
            }
            return null
        }

        var bestMove: Triple<String, String, Int>? = null
        var bestValue = 0

        val candidateOrigins = owned.filter { t ->
            t.armies >= 2 && enemyThreatAround(state, bot.id, t.territoryId) == 0 && t.territoryId != homeCapitalId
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
                val homeCapBonus = if (destId == homeCapitalId) 36 else 0
                val cityBonus = if (state.isRevisedMode() && state.isCityOrCapital(destId)) 14 else 0
                val chokeBonus = if (destId in chokepointIds) 10 else 0
                val value = movable * 4 + deficit * 3 + heldChokepointBonus + homeCapBonus + cityBonus + chokeBonus
                if (value > bestValue) {
                    bestValue = value
                    bestMove = Triple(origin.territoryId, destId, movable)
                }
            }
        }
        return bestMove
    }

    // ==================== STRATEGIC HELPERS ====================

    private fun revisedObjectiveContinents(state: RiskGameState): Set<RiskContinent> =
        state.objectives.filter { !it.isClaimed }.mapNotNull { obj ->
            when (obj.typeEnum()) {
                RiskObjectiveType.CONTROL_NORTH_AMERICA -> RiskContinent.NORTH_AMERICA
                RiskObjectiveType.CONTROL_EUROPE -> RiskContinent.EUROPE
                RiskObjectiveType.CONTROL_ASIA -> RiskContinent.ASIA
                else -> null
            }
        }.toSet()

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
            if (owned == defs.size) return@maxByOrNull -1000
            val missing = defs.size - owned
            val ratio = (owned.toFloat() / defs.size.coerceAtLeast(1) * 40f).roundToInt()
            val enemyArmiesInCont = defs
                .mapNotNull { state.territories[it.id] }
                .filter { it.ownerId != botId }
                .sumOf { it.armies }
            val missionBonus = if (cont in missionContinents) 35 else 0
            val citiesInCont = if (state.isRevisedMode()) {
                defs.count { state.isCityOrCapital(it.id) } * 3
            } else 0
            ratio + cont.bonusArmies * 4 + missionBonus + citiesInCont - missing * 4 - (enemyArmiesInCont / 3)
        } ?: RiskContinent.AUSTRALIA
    }
}
