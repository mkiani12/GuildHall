package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskBotMindState
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskSecretMissionDef
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.random.Random

typealias RiskSmartBotEngine = RiskBotAi

/**
 * 3-tier Tactical AI Commander for Risk: Global Conquest (Classic, Secret Missions, & Revised Edition 2008).
 * Features exact Risk dice-probability combat evaluation, full 13-objective / 5-mission planning,
 * multi-hop BFS frontier spearheading, and rational alliance/betrayal diplomacy via [RiskBotDiplomacy].
 */
object RiskBotAi {

    /** Inter-continental chokepoints / gateways critical for holding continent bonuses. */
    internal val chokepointIds: Set<String> = setOf(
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

    enum class StakesTier {
        MATCH_WINNING,
        STOP_IMMINENT_LOSS,
        OBJECTIVE_CLINCH,
        OBJECTIVE_PROGRESS,
        STANDARD_EXPANSION,
    }

    private data class TacticalGoalTarget(
        val territoryId: String,
        val weight: Int,
    )

    // Exact single-round Risk outcome distributions: (P(atk loses all dice), P(split 1-1), P(def loses all dice))
    // 3v2: P(def -2)=0.3717, P(1-1)=0.3358, P(atk -2)=0.2926
    // 3v1: P(def -1)=0.6597, P(atk -1)=0.3403
    // 2v2: P(def -2)=0.2276, P(1-1)=0.3241, P(atk -2)=0.4483
    // 2v1: P(def -1)=0.5787, P(atk -1)=0.4213
    // 1v2: P(def -1)=0.2546, P(atk -1)=0.7454
    // 1v1: P(def -1)=0.4167, P(atk -1)=0.5833
    private const val DP_CAP = 24
    private val conquerProbDp: Array<FloatArray> by lazy { buildConquerProbDp() }

    private fun buildConquerProbDp(): Array<FloatArray> {
        // table[movableAttackers][defenders], where movableAttackers = originArmies - 1
        val table = Array(DP_CAP + 1) { FloatArray(DP_CAP + 1) }
        for (a in 1..DP_CAP) {
            table[a][0] = 1.0f
        }
        for (a in 1..DP_CAP) {
            for (d in 1..DP_CAP) {
                val atkDice = a.coerceAtMost(3)
                val defDice = d.coerceAtMost(2)
                table[a][d] = when {
                    atkDice == 3 && defDice == 2 ->
                        0.371656f * table[a][d - 2] +
                            0.335777f * table[a - 1][d - 1] +
                            0.292567f * table[a - 2][d]
                    atkDice == 3 && defDice == 1 ->
                        0.659722f * table[a][d - 1] +
                            0.340278f * table[a - 1][d]
                    atkDice == 2 && defDice == 2 ->
                        0.227623f * table[a][d - 2] +
                            0.324074f * table[a - 1][d - 1] +
                            0.448302f * table[a - 2][d]
                    atkDice == 2 && defDice == 1 ->
                        0.578704f * table[a][d - 1] +
                            0.421296f * table[a - 1][d]
                    atkDice == 1 && defDice == 2 ->
                        0.254630f * table[a][d - 1] +
                            0.745370f * table[a - 1][d]
                    else ->
                        0.416667f * table[a][d - 1] +
                            0.583333f * table[a - 1][d]
                }.coerceIn(0f, 1f)
            }
        }
        return table
    }

    /**
     * Returns the probability (0f..1f) that [attackersTotalArmies] (leaving 1 garrison behind)
     * conquers [defendersArmies], accounting for Revised Edition combat modifiers.
     */
    fun estimateConquestProbability(
        attackersTotalArmies: Int,
        defendersArmies: Int,
        atkBonusDie: Boolean = false,
        defBonusDie: Boolean = false,
        isCapital3d: Boolean = false,
        atkAirfield: Boolean = false,
        defAirfield: Boolean = false,
    ): Float {
        val movable = (attackersTotalArmies - 1).coerceAtLeast(0)
        if (movable <= 0) return 0f
        if (defendersArmies <= 0) return 1f

        val modBoost = (if (atkBonusDie) 0.14f else 0f) +
            (if (atkAirfield) 0.16f else 0f) -
            (if (isCapital3d && defendersArmies >= 3) 0.16f else 0f) -
            (if (defBonusDie) 0.14f else 0f) -
            (if (defAirfield) 0.16f else 0f)

        val baseProb = if (movable <= DP_CAP && defendersArmies <= DP_CAP) {
            conquerProbDp[movable][defendersArmies]
        } else {
            // Normal approximation for large stacks: 3v2 loses ~0.921 atk vs 1.079 def per round (~1.17:1 edge)
            val effRatio = (movable * 1.15f) - defendersArmies
            val scale = sqrt((movable + defendersArmies).toFloat().coerceAtLeast(1f)) * 0.85f
            val z = (effRatio / scale).coerceIn(-6f, 6f)
            (1f / (1f + exp(-1.7f * z))).coerceIn(0.01f, 0.99f)
        }
        // Modifiers matter strongly near even odds and taper naturally toward 0/1 extremes
        val taper = 4f * baseProb * (1f - baseProb)
        return (baseProb + modBoost * (0.35f + 0.65f * taper)).coerceIn(0.01f, 0.99f)
    }

    internal fun conquestProbabilityForAttack(
        state: RiskGameState,
        bot: RiskPlayerState,
        attackerTotalArmies: Int,
        target: RiskTerritoryState,
    ): Float {
        val isRevised = state.isRevisedMode()
        val defenderId = target.ownerId
        val defenderState = defenderId?.let { state.playerById(it) }
        return estimateConquestProbability(
            attackersTotalArmies = attackerTotalArmies,
            defendersArmies = target.armies,
            atkBonusDie = isRevised && bot.hasReward(RiskRewardType.BONUS_ATTACK_DIE),
            defBonusDie = isRevised && defenderState?.hasReward(RiskRewardType.BONUS_DEFENSE_DIE) == true,
            isCapital3d = isRevised && state.isAnyCapital(target.territoryId) && target.armies >= 3,
            atkAirfield = isRevised && RiskEngine.hasAttackAirfieldSupport(state, bot.id, target.territoryId),
            defAirfield = isRevised && defenderId != null && RiskEngine.hasDefenseAirfieldSupport(state, defenderId, target.territoryId),
        )
    }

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
                val enemyThreat = rawEnemyThreatAround(state, bot.id, t.territoryId)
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
        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)

        val chosen = when (difficulty) {
            RiskBotDifficulty.EASY -> owned[random.nextInt(owned.size)]
            else -> owned.maxByOrNull { t ->
                val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull Int.MIN_VALUE
                val trustedThreat = trustedEnemyThreatAround(state, bot, t.territoryId, difficulty, mind)
                val adjacentEnemyTargets = def.neighbors.count { n ->
                    val o = state.territories[n]?.ownerId
                    o != null && o != bot.id && !isQuietTacitAlly(state, bot, o, difficulty, mind)
                }
                val adjacentEnemyCitiesOrCaps = def.neighbors.count { n ->
                    val o = state.territories[n]?.ownerId
                    o != null && o != bot.id && !isQuietTacitAlly(state, bot, o, difficulty, mind) && state.isCityOrCapital(n)
                }
                val homeCapBonus = if (!isMajor && (t.territoryId == homeCapitalId || (homeCapitalId != null && RiskWorldAtlas.areNeighbors(t.territoryId, homeCapitalId)))) 30 else 0
                val cityBonus = if (state.isCityOrCapital(t.territoryId)) 14 else 0
                val chokeBonus = if (t.territoryId in chokepointIds) 12 else 0
                val existingPenalty = if (state.airfieldAt(t.territoryId)?.ownerId == bot.id) -40 else 0
                if (isMajor) {
                    t.armies * 3 + adjacentEnemyTargets * 10 + adjacentEnemyCitiesOrCaps * 14 + cityBonus + chokeBonus + existingPenalty
                } else {
                    homeCapBonus + trustedThreat * 3 + cityBonus + chokeBonus + (if (adjacentEnemyTargets > 0) 10 else 0) + existingPenalty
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
                RiskBotDifficulty.EASY -> ownedInContinent * 2 + random.nextInt(9)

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

    // ==================== REINFORCE, DIPLOMACY & CARD TRADE ====================

    private fun pickReinforceOrTrade(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        random: Random,
    ): RiskAction? {
        pickBestClaimableObjective(state, bot)?.let { return it }

        val analysis = RiskBotDiplomacy.analyzePowerProfiles(state)
        val leaderThreat = analysis.leader
        val stopImminentLoss = leaderThreat != null &&
            leaderThreat.playerId != bot.id &&
            leaderThreat.isImminentWinThreat

        val canReceiveSupply = state.remainingTroopSupplyForDraft(bot.id) > 0
        if (canReceiveSupply) {
            if (state.isRevisedMode()) {
                val totalStars = bot.cards.sumOf { it.stars.coerceIn(1, 2) }
                val homeCapLost = !RiskEngine.controlsHomeCapital(state, bot.id)
                val closeToWin = bot.claimedObjectiveIds.size >= 2
                val shouldTradeStars = when (difficulty) {
                    RiskBotDifficulty.EASY -> totalStars >= 4
                    RiskBotDifficulty.MEDIUM -> totalStars >= 6 || (totalStars >= 4 && (homeCapLost || closeToWin || stopImminentLoss))
                    RiskBotDifficulty.HARD -> totalStars >= 8 || (totalStars >= 5 && (homeCapLost || closeToWin || stopImminentLoss)) || totalStars >= 10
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
                    RiskBotDifficulty.MEDIUM -> bot.cards.size >= 4 || (bot.cards.size >= 3 && stopImminentLoss)
                    RiskBotDifficulty.HARD -> {
                        val nextBonus = RiskEngine.nextCardSetBonus(state.setsTradedCount)
                        val bestSet = RiskEngine.findBestTradeableSet(bot.cards, ownedIds)
                        val hasOwnedBonus = bestSet?.any { it.territoryId != null && it.territoryId in ownedIds } == true
                        val killTargetId = missionTargetPlayerId(state, bot, activeSecretMission(state, bot))
                        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)
                        val imminentMissionOrElim = stopImminentLoss || killTargetId != null || lucrativeEliminationTargetIds(state, bot.id, mind).isNotEmpty()
                        bot.cards.size >= 4 || (bestSet != null && (nextBonus >= 8 || hasOwnedBonus || imminentMissionOrElim))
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
        val mission = activeSecretMission(state, bot)
        val objectiveContinents = if (isRevised) revisedObjectiveContinents(state) else emptySet()
        val missionContinents = mission?.requiredContinents.orEmpty().toSet() + objectiveContinents
        val missionTargetPlayerId = missionTargetPlayerId(state, bot, mission)
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)
        val lucrativeElimTargets = lucrativeEliminationTargetIds(state, bot.id, mind)
        val targetContinent = bestExpansionContinent(state, bot.id, missionContinents)
        val focusTargets = focusTargetsFor(state, mind)
        val betrayalTargetId = mind.betrayalTargetId
        val goalTargets = if (difficulty != RiskBotDifficulty.EASY) {
            buildGoalTargets(state, bot, difficulty, mission, missionTargetPlayerId, homeCapitalId, mind)
        } else emptyList()
        val analysis = RiskBotDiplomacy.analyzePowerProfiles(state)
        val imminentLeaderId = analysis.leader?.takeIf {
            it.playerId != bot.id && it.isImminentWinThreat
        }?.playerId

        val target = owned.maxByOrNull { t ->
            val def = RiskWorldAtlas.byId[t.territoryId] ?: return@maxByOrNull Int.MIN_VALUE
            val allEnemyNeighbors = def.neighbors.mapNotNull { state.territories[it] }
                .filter { it.ownerId != null && it.ownerId != bot.id }

            if (allEnemyNeighbors.isEmpty()) {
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

            val nonTrustedNeighbors = allEnemyNeighbors.filter { en ->
                val o = en.ownerId ?: return@filter false
                !isQuietTacitAlly(state, bot, o, difficulty, mind)
            }
            val trustedThreat = trustedEnemyThreatAround(state, bot, t.territoryId, difficulty, mind)
            val weakestNonTrusted = nonTrustedNeighbors.minOfOrNull { it.armies }
                ?: allEnemyNeighbors.minOf { it.armies }
            val continentDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
            val myInContinent = continentDefs.count { state.territories[it.id]?.ownerId == bot.id }
            val bordersBetrayalTarget = betrayalTargetId != null && allEnemyNeighbors.any { it.ownerId == betrayalTargetId }

            when (difficulty) {
                RiskBotDifficulty.EASY -> {
                    val capBonus = if (t.territoryId == homeCapitalId && trustedThreat > t.armies) 10 else 0
                    val activeFrontBonus = if (nonTrustedNeighbors.isNotEmpty()) nonTrustedNeighbors.size * 2 else -25
                    activeFrontBonus + capBonus + random.nextInt(12)
                }

                RiskBotDifficulty.MEDIUM -> {
                    val continentUrgency = if (myInContinent >= continentDefs.size - 2) 15 else 0
                    val homeCapDefense = if (t.territoryId == homeCapitalId && trustedThreat >= t.armies) 26 else 0
                    val bordersCityOrCap = if (isRevised && nonTrustedNeighbors.any { state.isCityOrCapital(it.territoryId) }) 14 else 0
                    val pactStage = if (nonTrustedNeighbors.any { it.ownerId in focusTargets }) 18 else 0
                    val betrayalStage = if (bordersBetrayalTarget) 24 else 0
                    val allyOnlyPenalty = if (nonTrustedNeighbors.isEmpty()) -80 else 0
                    val stepGoalBonus = bestPathBonusFromOrigin(state, bot.id, t.territoryId, goalTargets, maxHops = 3) / 2
                    (t.armies - weakestNonTrusted).coerceIn(-6, 10) +
                        nonTrustedNeighbors.size * 2 +
                        continentUrgency +
                        homeCapDefense +
                        bordersCityOrCap +
                        pactStage +
                        betrayalStage +
                        stepGoalBonus +
                        allyOnlyPenalty +
                        random.nextInt(2)
                }

                RiskBotDifficulty.HARD -> {
                    var score = 0
                    if (nonTrustedNeighbors.isEmpty()) {
                        // Stage on a tacit ally border only if preparing a betrayal
                        score -= if (bordersBetrayalTarget) 0 else 75
                    }
                    if (bordersBetrayalTarget) {
                        score += 38
                    }

                    // 0. Home Capital defense & recapture spearhead
                    if (isRevised && t.territoryId == homeCapitalId) {
                        val urgency = if (bot.claimedObjectiveIds.size >= 2) 52 else 28
                        val deficit = (trustedThreat - t.armies).coerceAtLeast(0)
                        score += urgency + deficit * 5
                    }
                    if (isRevised && homeCapitalId != null && allEnemyNeighbors.any { it.territoryId == homeCapitalId }) {
                        score += 62
                    }

                    // 1. Defend borders/chokepoints of held continents against non-trusted rivals
                    if (def.continent in controlledContinents && nonTrustedNeighbors.isNotEmpty()) {
                        val deficit = (trustedThreat - t.armies).coerceAtLeast(0)
                        score += 24 + deficit * 4 + (if (def.id in chokepointIds) 12 else 0)
                    }

                    // 2. Spearhead completion of target continent or Mission/Objective continents
                    val neighborsInTargetContinent = nonTrustedNeighbors.filter {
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
                    if (def.continent in missionContinents && myInContinent < continentDefs.size && nonTrustedNeighbors.isNotEmpty()) {
                        score += 24
                    }

                    // 3. Coordinated Coalition Target, Imminent Leader Stopper & Elimination Staging
                    if (nonTrustedNeighbors.any { it.ownerId in focusTargets }) score += 28
                    if (imminentLeaderId != null && nonTrustedNeighbors.any { it.ownerId == imminentLeaderId }) score += 42
                    if (nonTrustedNeighbors.any { it.ownerId in lucrativeElimTargets || it.ownerId == missionTargetPlayerId }) {
                        score += 36
                    }

                    // 4. Break a non-trusted opponent's held continent immediately
                    val breaksRivalContinent = nonTrustedNeighbors.any { en ->
                        val enOwner = en.ownerId ?: return@any false
                        val enCont = RiskWorldAtlas.byId[en.territoryId]?.continent ?: return@any false
                        RiskEngine.controlledContinentsFor(state.territories, enOwner).contains(enCont)
                    }
                    if (breaksRivalContinent) score += 28

                    // 5. BFS Multi-hop Objective/Mission/City Goal Approach
                    score += bestPathBonusFromOrigin(state, bot.id, t.territoryId, goalTargets, maxHops = 4)

                    // 6. Secret mission: 18 territories with 2+ armies
                    if (mission?.kind == RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES && t.armies == 1) {
                        score += 28
                    }

                    val strikeMomentum = (t.armies - weakestNonTrusted).coerceIn(-4, 14) * 2
                    val threatPressure = (trustedThreat - t.armies).coerceIn(-6, 12)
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
                    bot.reinforcementsRemaining.coerceAtMost(6)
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
        pickBestClaimableObjective(state, bot)?.let { return it }

        val ownedIds = state.territories.values
            .filter { it.ownerId == bot.id }
            .map { it.territoryId }
            .toSet()

        if (!state.isRevisedMode() && state.remainingTroopSupplyForDraft(bot.id) > 0) {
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
        val mission = activeSecretMission(state, bot)
        val missionContinents = mission?.requiredContinents.orEmpty().toSet() + objectiveContinents
        val missionTargetPlayerId = missionTargetPlayerId(state, bot, mission)
        val controlledContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)
        val lucrativeElimTargets = lucrativeEliminationTargetIds(state, bot.id, mind)
        val targetContinent = bestExpansionContinent(state, bot.id, missionContinents)
        val focusTargets = focusTargetsFor(state, mind)
        val partnerActiveTargets = mind.tacitAllyIds.flatMap { allyId ->
            state.recentAggression
                .filter { it.attackerId == allyId && it.turn >= (state.turnNumber - 1).coerceAtLeast(1) }
                .map { it.defenderId }
        }.toSet()
        val analysis = RiskBotDiplomacy.analyzePowerProfiles(state)
        val myTerrCount = ownedIds.size
        val livingCount = state.livingPlayerCount()
        val goalTargets = if (difficulty != RiskBotDifficulty.EASY) {
            buildGoalTargets(state, bot, difficulty, mission, missionTargetPlayerId, homeCapitalId, mind)
        } else emptyList()

        // Cache live mid-turn betrayal evaluation for any active tacit partner
        val allyDecisions = mind.tacitAllyIds.associateWith { allyId ->
            RiskBotDiplomacy.evaluateMidTurnBetrayal(state, bot, allyId, difficulty, mind)
        }

        var bestOriginId: String? = null
        var bestTargetId: String? = null
        var bestScore = Int.MIN_VALUE
        var bestKeepFloor = 1

        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            val originDef = RiskWorldAtlas.byId[origin.territoryId] ?: continue
            val targets = RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)
            if (targets.isEmpty()) continue

            val isDefendingHeldContinent = originDef.continent in controlledContinents && originDef.id in chokepointIds
            val isHomeCapitalOrigin = isRevised && origin.territoryId == homeCapitalId

            for (targetId in targets) {
                val enemy = state.territories[targetId] ?: continue
                val targetDef = RiskWorldAtlas.byId[targetId] ?: continue
                val enemyOwner = enemy.ownerId ?: continue

                var betrayalBonus = 0
                if (enemyOwner == mind.betrayalTargetId) {
                    betrayalBonus = if (difficulty == RiskBotDifficulty.EASY) 30 else 58
                } else if (enemyOwner in mind.tacitAllyIds) {
                    when (val decision = allyDecisions[enemyOwner]) {
                        is RiskBotDiplomacy.TacitAllyDecision.BetrayNow -> {
                            betrayalBonus = decision.tacticalBonus
                        }
                        else -> continue
                    }
                }

                val enemyTerritoriesCount = RiskEngine.territoryCountFor(state, enemyOwner)
                val enemyProfile = analysis.profiles[enemyOwner]
                val enemyCardsCount = state.playerById(enemyOwner)?.cards?.size ?: 0
                val isEliminationStrike = enemyTerritoriesCount <= 2
                val enemyHeldContinents = RiskEngine.controlledContinentsFor(state.territories, enemyOwner)
                val breaksEnemyContinent = targetDef.continent in enemyHeldContinents

                val continentDefs = RiskWorldAtlas.territoriesByContinent[targetDef.continent].orEmpty()
                val myInTargetContinent = continentDefs.count { state.territories[it.id]?.ownerId == bot.id }
                val finishesContinent = myInTargetContinent == continentDefs.size - 1

                val isTargetOwnStolenCap = isRevised && targetId == homeCapitalId
                val isTargetEnemyCap = isRevised && state.isAnyCapital(targetId) && !isTargetOwnStolenCap
                val isTargetCity = isRevised && state.isCityTerritory(targetId)

                val isMatchWinning = checkIsMatchWinningAttack(
                    state = state,
                    bot = bot,
                    targetId = targetId,
                    enemyOwner = enemyOwner,
                    enemyTerrCount = enemyTerritoriesCount,
                    livingCount = livingCount,
                    myTerrCount = myTerrCount,
                    heldContinents = controlledContinents,
                    finishesContinent = finishesContinent,
                    isOwnHomeCap = isTargetOwnStolenCap,
                    mission = mission,
                    missionTargetPlayerId = missionTargetPlayerId,
                )

                val clinchesObjOrMission = isMatchWinning ||
                    RiskBotDiplomacy.attackClinchesUnclaimedObjective(state, bot, targetId, controlledContinents) ||
                    (finishesContinent && targetDef.continent in missionContinents) ||
                    (isEliminationStrike && enemyOwner == missionTargetPlayerId) ||
                    isTargetOwnStolenCap

                val stopsImminentLeader = enemyProfile != null &&
                    enemyProfile.isImminentWinThreat &&
                    (breaksEnemyContinent || isTargetEnemyCap || isTargetCity || targetDef.id in chokepointIds || enemyTerritoriesCount <= 4)

                val goalWeightForTarget = goalTargets.firstOrNull { it.territoryId == targetId }?.weight ?: 0
                val isObjectiveProgress = goalWeightForTarget >= 18 ||
                    finishesContinent ||
                    breaksEnemyContinent ||
                    isEliminationStrike ||
                    enemyOwner in lucrativeElimTargets ||
                    enemyOwner == missionTargetPlayerId ||
                    targetDef.continent == targetContinent

                val stakes = when {
                    isMatchWinning -> StakesTier.MATCH_WINNING
                    stopsImminentLeader -> StakesTier.STOP_IMMINENT_LOSS
                    clinchesObjOrMission -> StakesTier.OBJECTIVE_CLINCH
                    isObjectiveProgress -> StakesTier.OBJECTIVE_PROGRESS
                    else -> StakesTier.STANDARD_EXPANSION
                }

                val winProb = conquestProbabilityForAttack(state, bot, origin.armies, enemy)
                val firstCardGrab = !state.conqueredTerritoryThisTurn &&
                    (!isRevised || !bot.hasReward(RiskRewardType.GUARANTEED_CARD))
                val pincerPartnerActive = enemyOwner in focusTargets && enemyOwner in partnerActiveTargets
                val coordinatedReduction = when {
                    enemyOwner == mind.betrayalTargetId -> 0.05f
                    pincerPartnerActive && difficulty != RiskBotDifficulty.EASY -> 0.06f
                    enemyOwner in focusTargets -> 0.04f
                    else -> 0f
                }
                val requiredProb = (minWinProbFor(difficulty, stakes, firstCardGrab) - coordinatedReduction)
                    .coerceAtLeast(0.18f)

                if (winProb < requiredProb) continue

                val guardOk = when {
                    stakes == StakesTier.MATCH_WINNING || stakes == StakesTier.STOP_IMMINENT_LOSS -> true
                    !isDefendingHeldContinent && !isHomeCapitalOrigin -> true
                    stakes == StakesTier.OBJECTIVE_CLINCH && winProb >= requiredProb + 0.08f -> true
                    else -> origin.armies >= enemy.armies + 4 && winProb >= 0.72f
                }
                if (!guardOk) continue

                val stepBonus = if (difficulty != RiskBotDifficulty.EASY) {
                    bestPathBonusFromTarget(targetId, goalTargets)
                } else 0

                val coordinatedBonus = if (enemyOwner in focusTargets) {
                    val baseCoop = when (difficulty) {
                        RiskBotDifficulty.HARD -> 34
                        RiskBotDifficulty.MEDIUM -> 22
                        RiskBotDifficulty.EASY -> 10
                    }
                    baseCoop + if (pincerPartnerActive && difficulty != RiskBotDifficulty.EASY) 16 else 0
                } else 0

                val score = when (difficulty) {
                    RiskBotDifficulty.EASY -> {
                        val mildCardStopPenalty = if (state.conqueredTerritoryThisTurn && stakes == StakesTier.STANDARD_EXPANSION) -20 else 0
                        (winProb * 30f).roundToInt() +
                            (if (isMatchWinning) 80 else 0) +
                            (if (clinchesObjOrMission) 35 else 0) +
                            (if (finishesContinent) 20 else 0) +
                            (if (isTargetOwnStolenCap) 40 else 0) +
                            coordinatedBonus +
                            betrayalBonus +
                            mildCardStopPenalty +
                            random.nextInt(10)
                    }

                    RiskBotDifficulty.MEDIUM -> {
                        ((winProb - 0.50f) * 45f).roundToInt() +
                            (if (isMatchWinning) 180 else 0) +
                            (if (stopsImminentLeader) 85 else 0) +
                            (if (clinchesObjOrMission) 65 else 0) +
                            (if (finishesContinent) 36 else 0) +
                            (if (breaksEnemyContinent) 26 else 0) +
                            (if (isTargetOwnStolenCap) 70 else 0) +
                            (if (isTargetEnemyCap) 26 else 0) +
                            (if (isTargetCity) 16 else 0) +
                            coordinatedBonus +
                            stepBonus +
                            goalWeightForTarget +
                            betrayalBonus +
                            (if (firstCardGrab && enemy.armies <= 2) 16 else 0)
                    }

                    RiskBotDifficulty.HARD -> {
                        val probScore = ((winProb - 0.45f) * 52f).roundToInt() +
                            ((origin.armies - 1 - enemy.armies).coerceIn(-2, 10) * 2)
                        val stakesScore = when (stakes) {
                            StakesTier.MATCH_WINNING -> 220
                            StakesTier.STOP_IMMINENT_LOSS -> 125
                            StakesTier.OBJECTIVE_CLINCH -> 88
                            StakesTier.OBJECTIVE_PROGRESS -> 26
                            StakesTier.STANDARD_EXPANSION -> 0
                        }
                        val finishBonus = if (finishesContinent) 55 + targetDef.continent.bonusArmies * 6 else 0
                        val targetContBonus = if (targetDef.continent == targetContinent) 16 + myInTargetContinent * 3 else 0
                        val missionContBonus = if (targetDef.continent in missionContinents) 28 else 0
                        val breakBonus = if (breaksEnemyContinent) 36 + targetDef.continent.bonusArmies * 5 else 0
                        val elimBonus = when {
                            enemyOwner == missionTargetPlayerId -> 50
                            isEliminationStrike && enemyCardsCount >= 3 -> 48 + enemyCardsCount * 8
                            enemyOwner in lucrativeElimTargets -> 28
                            else -> 0
                        }
                        val cardGrabBonus = if (firstCardGrab && enemy.armies <= 2) 18 else 0
                        val overextendPenalty = if (
                            (isDefendingHeldContinent || isHomeCapitalOrigin) &&
                            stakes == StakesTier.STANDARD_EXPANSION &&
                            origin.armies < enemy.armies + 6
                        ) -18 else 0

                        probScore +
                            stakesScore +
                            finishBonus +
                            targetContBonus +
                            missionContBonus +
                            breakBonus +
                            elimBonus +
                            goalWeightForTarget +
                            stepBonus +
                            coordinatedBonus +
                            betrayalBonus +
                            cardGrabBonus +
                            overextendPenalty
                    }
                }

                if (score > bestScore) {
                    bestScore = score
                    bestOriginId = origin.territoryId
                    bestTargetId = targetId
                    bestKeepFloor = when {
                        stakes == StakesTier.MATCH_WINNING ||
                            stakes == StakesTier.STOP_IMMINENT_LOSS ||
                            stakes == StakesTier.OBJECTIVE_CLINCH -> 1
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

    internal fun minWinProbFor(
        difficulty: RiskBotDifficulty,
        stakes: StakesTier,
        firstCardGrab: Boolean = false,
    ): Float = when (stakes) {
        StakesTier.MATCH_WINNING -> when (difficulty) {
            RiskBotDifficulty.HARD -> 0.22f
            RiskBotDifficulty.MEDIUM -> 0.35f
            RiskBotDifficulty.EASY -> 0.50f
        }
        StakesTier.STOP_IMMINENT_LOSS -> when (difficulty) {
            RiskBotDifficulty.HARD -> 0.30f
            RiskBotDifficulty.MEDIUM -> 0.42f
            RiskBotDifficulty.EASY -> 0.58f
        }
        StakesTier.OBJECTIVE_CLINCH -> when (difficulty) {
            RiskBotDifficulty.HARD -> 0.42f
            RiskBotDifficulty.MEDIUM -> 0.52f
            RiskBotDifficulty.EASY -> 0.64f
        }
        StakesTier.OBJECTIVE_PROGRESS -> when (difficulty) {
            RiskBotDifficulty.HARD -> 0.55f
            RiskBotDifficulty.MEDIUM -> 0.62f
            RiskBotDifficulty.EASY -> 0.72f
        }
        StakesTier.STANDARD_EXPANSION -> when (difficulty) {
            RiskBotDifficulty.HARD -> if (firstCardGrab) 0.52f else 0.66f
            RiskBotDifficulty.MEDIUM -> if (firstCardGrab) 0.60f else 0.72f
            RiskBotDifficulty.EASY -> 0.78f
        }
    }

    private fun checkIsMatchWinningAttack(
        state: RiskGameState,
        bot: RiskPlayerState,
        targetId: String,
        enemyOwner: String,
        enemyTerrCount: Int,
        livingCount: Int,
        myTerrCount: Int,
        heldContinents: Set<RiskContinent>,
        finishesContinent: Boolean,
        isOwnHomeCap: Boolean,
        mission: RiskSecretMissionDef?,
        missionTargetPlayerId: String?,
    ): Boolean {
        if (livingCount == 2 && enemyTerrCount == 1) return true
        if (state.isRevisedMode()) {
            if (isOwnHomeCap && bot.claimedObjectiveIds.size >= 3) return true
            if (!bot.hasClaimedObjectiveThisTurn &&
                bot.claimedObjectiveIds.size >= 2 &&
                RiskEngine.controlsHomeCapital(state, bot.id) &&
                RiskBotDiplomacy.attackClinchesUnclaimedObjective(state, bot, targetId, heldContinents)
            ) {
                return true
            }
            return false
        }
        if (mission != null) {
            val targetDef = RiskWorldAtlas.byId[targetId]
            return when (mission.kind) {
                RiskMissionKind.CONTROL_24_TERRITORIES -> myTerrCount == 23
                RiskMissionKind.ELIMINATE_TARGET_OR_24 ->
                    (enemyOwner == missionTargetPlayerId && enemyTerrCount == 1) || myTerrCount == 23
                RiskMissionKind.CONQUER_TWO_CONTINENTS -> finishesContinent &&
                    targetDef != null &&
                    targetDef.continent in mission.requiredContinents &&
                    mission.requiredContinents.all { c -> c == targetDef.continent || c in heldContinents }
                RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD -> finishesContinent &&
                    targetDef != null &&
                    (targetDef.continent in mission.requiredContinents || mission.requiredContinents.all { it in heldContinents }) &&
                    (heldContinents + targetDef.continent).size >= 3
                RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES -> false
            }
        }
        return false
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

        val mission = activeSecretMission(state, bot)
        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)
        val fromThreat = trustedEnemyThreatAround(state, bot, pending.fromTerritoryId, difficulty, mind)
        val toThreat = trustedEnemyThreatAround(state, bot, pending.toTerritoryId, difficulty, mind)
        val fromFollowUp = followUpAttackValue(state, bot, pending.fromTerritoryId, difficulty, mind)
        val toFollowUp = followUpAttackValue(state, bot, pending.toTerritoryId, difficulty, mind)

        val moveCount = when (difficulty) {
            RiskBotDifficulty.EASY -> {
                if (fromThreat == 0) pending.maxArmies else random.nextInt(pending.minArmies, pending.maxArmies + 1)
            }

            RiskBotDifficulty.MEDIUM -> {
                when {
                    fromThreat == 0 -> pending.maxArmies
                    toFollowUp > fromFollowUp + 1 ->
                        (pending.maxArmies * 0.85f).roundToInt().coerceIn(pending.minArmies, pending.maxArmies)
                    else -> ((pending.minArmies + pending.maxArmies) / 2).coerceIn(pending.minArmies, pending.maxArmies)
                }
            }

            RiskBotDifficulty.HARD -> {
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
                    toFollowUp > fromFollowUp + 2 && pending.maxArmies >= pending.minArmies + 2 -> {
                        val leaveForOrigin = if (originIsChokepoint) 2 else 1
                        (pending.maxArmies - (leaveForOrigin - 1)).coerceIn(pending.minArmies, pending.maxArmies)
                    }
                    toThreat == 0 && toFollowUp == 0 -> pending.minArmies
                    else -> {
                        val weightedFrom = fromThreat + (if (originIsChokepoint) 5 else 0) + fromFollowUp
                        val weightedTo = toThreat + (if (destIsChokepoint) 5 else 0) + toFollowUp * 2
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
        val mind = RiskBotDiplomacy.effectiveBotMind(state, bot)
        val focusTargets = focusTargetsFor(state, mind)

        if (difficulty != RiskBotDifficulty.HARD) {
            val safeOrigins = owned.filter { t ->
                t.armies >= 2 &&
                    trustedEnemyThreatAround(state, bot, t.territoryId, difficulty, mind) == 0 &&
                    t.territoryId != homeCapitalId
            }.sortedByDescending { it.armies }

            for (origin in safeOrigins) {
                val reachable = RiskEngine.reachableFortifyTargets(state, bot.id, origin.territoryId)
                val frontTarget = reachable.maxByOrNull { destId ->
                    val threat = trustedEnemyThreatAround(state, bot, destId, difficulty, mind)
                    val facesFocusTarget = RiskWorldAtlas.byId[destId]?.neighbors.orEmpty()
                        .any { state.territories[it]?.ownerId in focusTargets }
                    threat + (if (destId == homeCapitalId && threat > 0) 20 else 0) + (if (facesFocusTarget) 12 else 0)
                }?.takeIf { trustedEnemyThreatAround(state, bot, it, difficulty, mind) > 0 }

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
            t.armies >= 2 &&
                trustedEnemyThreatAround(state, bot, t.territoryId, difficulty, mind) == 0 &&
                t.territoryId != homeCapitalId
        }.sortedByDescending { it.armies }

        for (origin in candidateOrigins) {
            val reachable = RiskEngine.reachableFortifyTargets(state, bot.id, origin.territoryId)
            if (reachable.isEmpty()) continue
            val movable = origin.armies - 1

            for (destId in reachable) {
                val destThreat = trustedEnemyThreatAround(state, bot, destId, difficulty, mind)
                if (destThreat <= 0) continue
                val destState = state.territories[destId] ?: continue
                val destDef = RiskWorldAtlas.byId[destId] ?: continue

                val deficit = (destThreat - destState.armies).coerceAtLeast(0)
                val heldChokepointBonus = if (destDef.continent in controlledContinents && destId in chokepointIds) 28 else 0
                val homeCapBonus = if (destId == homeCapitalId) 36 else 0
                val cityBonus = if (state.isRevisedMode() && state.isCityOrCapital(destId)) 14 else 0
                val chokeBonus = if (destId in chokepointIds) 10 else 0
                val facesFocusTarget = RiskWorldAtlas.byId[destId]?.neighbors.orEmpty()
                    .any { state.territories[it]?.ownerId in focusTargets }
                val pactFrontBonus = if (facesFocusTarget) 20 else 0
                val value = movable * 4 + deficit * 3 + heldChokepointBonus + homeCapBonus + cityBonus + chokeBonus + pactFrontBonus
                if (value > bestValue) {
                    bestValue = value
                    bestMove = Triple(origin.territoryId, destId, movable)
                }
            }
        }
        return bestMove
    }

    // ==================== OBJECTIVE, DIPLOMACY & PATHFINDING HELPERS ====================

    private fun isQuietTacitAlly(
        state: RiskGameState,
        bot: RiskPlayerState,
        otherPlayerId: String,
        difficulty: RiskBotDifficulty,
        mind: RiskBotMindState,
    ): Boolean {
        if (otherPlayerId !in mind.tacitAllyIds) return false
        if (otherPlayerId == mind.betrayalTargetId) return false
        if (difficulty == RiskBotDifficulty.HARD &&
            RiskBotDiplomacy.detectSuspiciousBuildup(
                state,
                bot.id,
                otherPlayerId,
                state.botMinds[otherPlayerId]?.tacitAllyIds.orEmpty().toSet(),
            )
        ) {
            return false
        }
        return RiskBotDiplomacy.evaluateMidTurnBetrayal(state, bot, otherPlayerId, difficulty, mind) is
            RiskBotDiplomacy.TacitAllyDecision.KeepTacitAlly
    }

    private fun focusTargetsFor(state: RiskGameState, mind: RiskBotMindState): Set<String> =
        setOfNotNull(mind.focusEnemyId, mind.betrayalTargetId)
            .filter { tid -> state.playerById(tid)?.isEliminated == false }
            .toSet()

    private fun rawEnemyThreatAround(state: RiskGameState, botId: String, territoryId: String): Int {
        val def = RiskWorldAtlas.byId[territoryId] ?: return 0
        return def.neighbors.mapNotNull { state.territories[it] }
            .filter { it.ownerId != null && it.ownerId != botId }
            .sumOf { it.armies }
    }

    private fun trustedEnemyThreatAround(
        state: RiskGameState,
        bot: RiskPlayerState,
        territoryId: String,
        difficulty: RiskBotDifficulty,
        mind: RiskBotMindState,
    ): Int {
        val def = RiskWorldAtlas.byId[territoryId] ?: return 0
        return def.neighbors.mapNotNull { state.territories[it] }
            .filter { n ->
                val owner = n.ownerId ?: return@filter false
                owner != bot.id && !isQuietTacitAlly(state, bot, owner, difficulty, mind)
            }
            .sumOf { it.armies }
    }

    private fun followUpAttackValue(
        state: RiskGameState,
        bot: RiskPlayerState,
        territoryId: String,
        difficulty: RiskBotDifficulty,
        mind: RiskBotMindState,
    ): Int {
        val neighbors = RiskWorldAtlas.byId[territoryId]?.neighbors.orEmpty()
        var value = 0
        for (nid in neighbors) {
            val nt = state.territories[nid] ?: continue
            val owner = nt.ownerId ?: continue
            if (owner == bot.id) continue
            if (isQuietTacitAlly(state, bot, owner, difficulty, mind)) continue
            value += when {
                state.isRevisedMode() && state.isAnyCapital(nid) -> 4
                state.isRevisedMode() && state.isCityTerritory(nid) -> 3
                nt.armies <= 2 -> 2
                else -> 1
            }
        }
        return value
    }

    private fun buildGoalTargets(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
        mission: RiskSecretMissionDef?,
        missionTargetPlayerId: String?,
        homeCapitalId: String?,
        mind: RiskBotMindState,
    ): List<TacticalGoalTarget> {
        val targets = mutableMapOf<String, Int>()
        fun addWeight(tid: String, w: Int) {
            val cur = targets[tid] ?: 0
            if (w > cur) targets[tid] = w
        }

        if (state.isRevisedMode()) {
            // Reclaim own stolen Home Capital!
            if (homeCapitalId != null && state.territories[homeCapitalId]?.ownerId != bot.id) {
                addWeight(homeCapitalId, 90)
            }

            val myTerrCount = RiskEngine.territoryCountFor(state, bot.id)
            val myCities = RiskEngine.countCitiesAndCapitalsFor(state, bot.id)
            val myEnemyCaps = RiskEngine.countEnemyCapitalsControlled(state, bot.id)

            for (obj in state.objectives) {
                if (obj.isClaimed) continue
                when (obj.typeEnum()) {
                    RiskObjectiveType.CONTROL_NORTH_AMERICA ->
                        addContinentGoalTargets(state, bot.id, RiskContinent.NORTH_AMERICA, baseWeight = 36, ::addWeight)
                    RiskObjectiveType.CONTROL_EUROPE ->
                        addContinentGoalTargets(state, bot.id, RiskContinent.EUROPE, baseWeight = 36, ::addWeight)
                    RiskObjectiveType.CONTROL_ASIA ->
                        addContinentGoalTargets(state, bot.id, RiskContinent.ASIA, baseWeight = 32, ::addWeight)
                    RiskObjectiveType.CONTROL_8_CITIES -> {
                        val urgency = if (myCities >= 6) 46 else 26
                        state.cityTerritoryIds.forEach { cid ->
                            if (state.territories[cid]?.ownerId != bot.id) addWeight(cid, urgency)
                        }
                        state.capitals.values.forEach { cid ->
                            if (state.territories[cid]?.ownerId != bot.id) addWeight(cid, urgency + 6)
                        }
                    }
                    RiskObjectiveType.CONTROL_11_CITIES -> {
                        val urgency = if (myCities >= 8) 52 else 28
                        state.cityTerritoryIds.forEach { cid ->
                            if (state.territories[cid]?.ownerId != bot.id) addWeight(cid, urgency)
                        }
                        state.capitals.values.forEach { cid ->
                            if (state.territories[cid]?.ownerId != bot.id) addWeight(cid, urgency + 6)
                        }
                    }
                    RiskObjectiveType.CONQUER_4_CITIES_IN_TURN -> {
                        val w = if (bot.citiesConqueredThisTurn >= 2) 56 else 24
                        state.cityTerritoryIds.forEach { cid ->
                            if (state.territories[cid]?.ownerId != bot.id) addWeight(cid, w)
                        }
                    }
                    RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL -> {
                        state.capitals.entries.forEach { (orig, cid) ->
                            if (orig != bot.id && state.territories[cid]?.ownerId != bot.id) addWeight(cid, 52)
                        }
                    }
                    RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS -> {
                        val w = if (myEnemyCaps >= 1) 60 else 44
                        state.capitals.entries.forEach { (orig, cid) ->
                            if (orig != bot.id && state.territories[cid]?.ownerId != bot.id) addWeight(cid, w)
                        }
                    }
                    RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES -> {
                        state.capitals.entries.forEach { (orig, cid) ->
                            if (orig != bot.id && state.territories[cid]?.ownerId != bot.id) {
                                addWeight(cid, if (myTerrCount >= 12) 64 else 42)
                            }
                        }
                        if (myTerrCount < 14) {
                            addSoftTerritoryGoalTargets(state, bot.id, baseWeight = 22, ::addWeight)
                        }
                    }
                    RiskObjectiveType.CONTROL_18_TERRITORIES -> {
                        val w = if (myTerrCount >= 14) 36 else 20
                        addSoftTerritoryGoalTargets(state, bot.id, baseWeight = w, ::addWeight)
                    }
                    RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN -> {
                        val w = if (bot.territoriesConqueredThisTurn >= 5) 42 else 18
                        addSoftTerritoryGoalTargets(state, bot.id, baseWeight = w, ::addWeight)
                    }
                    RiskObjectiveType.CONTROL_2_CONTINENTS -> {
                        val bestCont = bestExpansionContinent(state, bot.id, emptySet())
                        addContinentGoalTargets(state, bot.id, bestCont, baseWeight = 34, ::addWeight)
                    }
                    RiskObjectiveType.CONQUER_CONTINENT_IN_TURN -> {
                        bot.startingZeroContinents.forEach { cName ->
                            val cont = RiskContinent.entries.firstOrNull { it.name == cName } ?: return@forEach
                            val defs = RiskWorldAtlas.territoriesByContinent[cont].orEmpty()
                            val enemyArmies = defs.sumOf { d -> state.territories[d.id]?.armies ?: 0 }
                            if (defs.size <= 6 && enemyArmies <= 14) {
                                addContinentGoalTargets(state, bot.id, cont, baseWeight = 28, ::addWeight)
                            }
                        }
                    }
                }
            }
        } else if (mission != null) {
            when (mission.kind) {
                RiskMissionKind.CONQUER_TWO_CONTINENTS,
                RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD -> {
                    mission.requiredContinents.forEach { c ->
                        addContinentGoalTargets(state, bot.id, c, baseWeight = 40, ::addWeight)
                    }
                }
                RiskMissionKind.CONTROL_24_TERRITORIES ->
                    addSoftTerritoryGoalTargets(state, bot.id, baseWeight = 26, ::addWeight)
                RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES ->
                    addSoftTerritoryGoalTargets(state, bot.id, baseWeight = 22, ::addWeight)
                RiskMissionKind.ELIMINATE_TARGET_OR_24 -> {
                    if (missionTargetPlayerId != null) {
                        state.territories.values.forEach { t ->
                            if (t.ownerId == missionTargetPlayerId) addWeight(t.territoryId, 48)
                        }
                    } else {
                        addSoftTerritoryGoalTargets(state, bot.id, baseWeight = 24, ::addWeight)
                    }
                }
            }
        }

        // Remove targets owned by quiet tacit partners unless buildup/betrayal is triggered
        return targets.entries.mapNotNull { (tid, w) ->
            val owner = state.territories[tid]?.ownerId ?: return@mapNotNull null
            if (owner == bot.id || isQuietTacitAlly(state, bot, owner, difficulty, mind)) null
            else TacticalGoalTarget(tid, w)
        }
    }

    private fun addContinentGoalTargets(
        state: RiskGameState,
        botId: String,
        continent: RiskContinent,
        baseWeight: Int,
        addWeight: (String, Int) -> Unit,
    ) {
        val defs = RiskWorldAtlas.territoriesByContinent[continent].orEmpty()
        val missing = defs.filter { state.territories[it.id]?.ownerId != botId }
        if (missing.isEmpty()) return
        val urgencyBoost = when (missing.size) {
            1 -> 26
            2 -> 14
            3 -> 6
            else -> 0
        }
        missing.forEach { def -> addWeight(def.id, baseWeight + urgencyBoost) }
    }

    private fun addSoftTerritoryGoalTargets(
        state: RiskGameState,
        botId: String,
        baseWeight: Int,
        addWeight: (String, Int) -> Unit,
    ) {
        state.territories.values.forEach { t ->
            if (t.ownerId != null && t.ownerId != botId && t.armies <= 2) {
                addWeight(t.territoryId, baseWeight + (if (t.armies == 1) 8 else 0))
            }
        }
    }

    /** Computes unweighted shortest hop count (up to [maxHops]) from [startId] to [goalId] over the 42-node atlas. */
    private fun shortestHopDistance(startId: String, goalId: String, maxHops: Int): Int? {
        if (startId == goalId) return 0
        val visited = hashSetOf(startId)
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(startId to 0)
        while (queue.isNotEmpty()) {
            val (cur, dist) = queue.removeFirst()
            if (dist >= maxHops) continue
            for (n in RiskWorldAtlas.byId[cur]?.neighbors.orEmpty()) {
                if (n == goalId) return dist + 1
                if (visited.add(n)) {
                    queue.add(n to dist + 1)
                }
            }
        }
        return null
    }

    private fun bestPathBonusFromOrigin(
        state: RiskGameState,
        botId: String,
        originId: String,
        goals: List<TacticalGoalTarget>,
        maxHops: Int,
    ): Int {
        if (goals.isEmpty()) return 0
        var best = 0
        for (goal in goals) {
            if (state.territories[goal.territoryId]?.ownerId == botId) continue
            val hops = shortestHopDistance(originId, goal.territoryId, maxHops) ?: continue
            val score = (goal.weight / hops.coerceAtLeast(1)).coerceAtMost(32)
            if (score > best) best = score
        }
        return best
    }

    private fun bestPathBonusFromTarget(
        targetId: String,
        goals: List<TacticalGoalTarget>,
    ): Int {
        if (goals.isEmpty()) return 0
        var best = 0
        for (goal in goals) {
            if (goal.territoryId == targetId) continue // Direct goal weight already added separately
            val hops = shortestHopDistance(targetId, goal.territoryId, maxHops = 2) ?: continue
            val score = (goal.weight / (hops + 1)).coerceAtMost(24)
            if (score > best) best = score
        }
        return best
    }

    private fun revisedObjectiveContinents(state: RiskGameState): Set<RiskContinent> =
        state.objectives.filter { !it.isClaimed }.mapNotNull { obj ->
            when (obj.typeEnum()) {
                RiskObjectiveType.CONTROL_NORTH_AMERICA -> RiskContinent.NORTH_AMERICA
                RiskObjectiveType.CONTROL_EUROPE -> RiskContinent.EUROPE
                RiskObjectiveType.CONTROL_ASIA -> RiskContinent.ASIA
                else -> null
            }
        }.toSet()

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
    private fun lucrativeEliminationTargetIds(
        state: RiskGameState,
        botId: String,
        mind: RiskBotMindState,
    ): Set<String> {
        return state.players
            .filter { p ->
                !p.isEliminated &&
                    p.id != botId &&
                    (p.id !in mind.tacitAllyIds || p.id == mind.betrayalTargetId) &&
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
