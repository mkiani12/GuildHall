package com.example.games.risk.engine

import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskBotMindState
import com.example.games.risk.model.RiskBotPivotReason
import com.example.games.risk.model.RiskBotStrategicPlan
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskVictoryMode
import kotlin.math.roundToInt

/**
 * Purely internal strategic thinking engine for Risk AI commanders.
 *
 * Zero UI prompts, pacts, or notifications are exposed: bots read the live board and combat
 * history (`recentAggression`), remember trust and grudges across turns (`RiskBotMindState`),
 * form quiet coalitions against runaway leaders (including reciprocating with cooperative humans),
 * hold those alignments steadily via hysteresis while the threat lasts, and betray partners or
 * pivot coalitions whenever power shifts, victory strikes open, or a truce is broken.
 */
object RiskBotDiplomacy {

    data class PlayerPowerProfile(
        val playerId: String,
        val armies: Int,
        val territories: Int,
        val reinforcementIncome: Int,
        val continentsHeld: Int,
        val cardsCount: Int,
        val totalStars: Int,
        val claimedObjectivesCount: Int,
        val bestUnclaimedObjectiveProgress: Float,
        val controlsHomeCapital: Boolean,
        val isImminentWinThreat: Boolean,
        val threatScore: Float,
        val powerShare: Float,
    )

    data class PowerAnalysis(
        val profiles: Map<String, PlayerPowerProfile>,
        val ranked: List<PlayerPowerProfile>,
        val totalThreat: Float,
        val averageThreat: Float,
    ) {
        val leader: PlayerPowerProfile? get() = ranked.firstOrNull()
    }

    sealed interface TacitAllyDecision {
        data object KeepTacitAlly : TacitAllyDecision
        data class QuietPivot(val reasonCode: String) : TacitAllyDecision
        data class BetrayNow(val reasonCode: String, val tacticalBonus: Int) : TacitAllyDecision
    }

    /** Computes deterministic power & threat rankings for all living commanders. */
    fun analyzePowerProfiles(state: RiskGameState): PowerAnalysis {
        val living = state.players.filter { !it.isEliminated }
        if (living.isEmpty()) {
            return PowerAnalysis(emptyMap(), emptyList(), 0f, 0f)
        }
        val isRevised = state.isRevisedMode()
        val totalArmiesOnBoard = state.territories.values.sumOf { it.armies }.coerceAtLeast(1)

        val rawScores = living.map { p ->
            val terrs = RiskEngine.territoryCountFor(state, p.id)
            val armies = RiskEngine.totalArmiesFor(state, p.id)
            val breakdown = RiskEngine.calculateTurnReinforcements(state, p.id)
            val continents = breakdown.continentBonuses.size
            val totalStars = p.cards.sumOf { it.stars.coerceIn(1, 2) }
            val controlsCap = !isRevised || RiskEngine.controlsHomeCapital(state, p.id)
            val citiesAndCaps = if (isRevised) RiskEngine.countCitiesAndCapitalsFor(state, p.id) else 0
            val armyShare = armies.toFloat() / totalArmiesOnBoard.toFloat()

            val bestObjProgress = if (isRevised) {
                state.objectives
                    .filter { !it.isClaimed }
                    .maxOfOrNull { obj ->
                        val (cur, tgt) = RiskEngine.objectiveProgress(state, p.id, obj)
                        (cur.toFloat() / tgt.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                    } ?: 0f
            } else 0f

            val imminentWin = if (isRevised) {
                (p.claimedObjectiveIds.size >= 2 && controlsCap) || p.claimedObjectiveIds.size >= 3
            } else {
                terrs >= 26 || (terrs >= 21 && armyShare >= 0.44f) || (continents >= 2 && armyShare >= 0.40f)
            }

            val rawThreat = if (isRevised) {
                val closeObjSpike = if (p.claimedObjectiveIds.size >= 1 && bestObjProgress >= 0.75f) {
                    14f * bestObjProgress
                } else 0f
                armies * 1.3f +
                    terrs * 2.0f +
                    citiesAndCaps * 3.5f +
                    breakdown.total * 2.8f +
                    continents * 12f +
                    totalStars * 2.2f +
                    p.claimedObjectiveIds.size * 32f +
                    closeObjSpike +
                    (if (!controlsCap && p.claimedObjectiveIds.isNotEmpty()) -10f else 0f)
            } else {
                armies * 1.4f +
                    terrs * 2.4f +
                    breakdown.total * 3.0f +
                    continents * 14f +
                    p.cards.size * 4.5f
            }.coerceAtLeast(1f)

            PlayerPowerProfile(
                playerId = p.id,
                armies = armies,
                territories = terrs,
                reinforcementIncome = breakdown.total,
                continentsHeld = continents,
                cardsCount = p.cards.size,
                totalStars = totalStars,
                claimedObjectivesCount = p.claimedObjectiveIds.size,
                bestUnclaimedObjectiveProgress = bestObjProgress,
                controlsHomeCapital = controlsCap,
                isImminentWinThreat = imminentWin,
                threatScore = rawThreat,
                powerShare = 0f,
            )
        }

        val totalThreat = rawScores.sumOf { it.threatScore.toDouble() }.toFloat().coerceAtLeast(1f)
        val avgThreat = totalThreat / living.size.toFloat()
        val withShares = rawScores
            .map { it.copy(powerShare = it.threatScore / totalThreat) }
            .sortedByDescending { it.threatScore }

        return PowerAnalysis(
            profiles = withShares.associateBy { it.playerId },
            ranked = withShares,
            totalThreat = totalThreat,
            averageThreat = avgThreat,
        )
    }

    fun sharedBorderCount(state: RiskGameState, playerAId: String, playerBId: String): Int {
        var edges = 0
        for (t in state.territories.values) {
            if (t.ownerId != playerAId) continue
            val neighbors = RiskWorldAtlas.byId[t.territoryId]?.neighbors.orEmpty()
            edges += neighbors.count { state.territories[it]?.ownerId == playerBId }
        }
        return edges
    }

    /** Sum of movable attacking armies [fromPlayerId] currently stations adjacent to [toPlayerId]. */
    fun borderPressure(state: RiskGameState, fromPlayerId: String, toPlayerId: String): Int {
        var pressure = 0
        for (t in state.territories.values) {
            if (t.ownerId != fromPlayerId || t.armies < 2) continue
            val neighbors = RiskWorldAtlas.byId[t.territoryId]?.neighbors.orEmpty()
            if (neighbors.any { state.territories[it]?.ownerId == toPlayerId }) {
                pressure += (t.armies - 1)
            }
        }
        return pressure
    }

    /**
     * Detects when [partnerId] is massing suspicious forces exclusively on [botId]'s frontier or
     * stacking overwhelming forces next to a chokepoint or Home Capital held by [botId].
     */
    fun detectSuspiciousBuildup(
        state: RiskGameState,
        botId: String,
        partnerId: String,
        partnerTacitAllies: Set<String> = emptySet(),
    ): Boolean {
        val botCap = if (state.isRevisedMode()) state.capitals[botId] else null
        val botContinents = RiskEngine.controlledContinentsFor(state.territories, botId).toSet()

        for (t in state.territories.values) {
            if (t.ownerId != partnerId || t.armies < 4) continue
            val neighbors = RiskWorldAtlas.byId[t.territoryId]?.neighbors.orEmpty()
            val botNeighbors = neighbors.mapNotNull { nid ->
                state.territories[nid]?.takeIf { it.ownerId == botId }
            }
            if (botNeighbors.isEmpty()) continue

            val nonBotEnemyNeighbors = neighbors.count { nid ->
                val owner = state.territories[nid]?.ownerId
                owner != null && owner != partnerId && owner != botId && owner !in partnerTacitAllies
            }
            if (nonBotEnemyNeighbors == 0 && t.armies >= 6) {
                return true
            }

            val protectsVital = botNeighbors.any { bn ->
                bn.territoryId == botCap ||
                    bn.territoryId in RiskBotAi.chokepointIds ||
                    RiskWorldAtlas.byId[bn.territoryId]?.continent in botContinents
            }
            val myAdjMax = botNeighbors.maxOfOrNull { it.armies } ?: 0
            if (protectsVital && t.armies >= (myAdjMax * 1.6f + 3).toInt()) {
                return true
            }
        }
        return false
    }

    /**
     * Returns [bot]'s active mind for this turn if already evaluated at [state.turnNumber],
     * otherwise recomputes [refreshBotMind].
     */
    fun effectiveBotMind(state: RiskGameState, bot: RiskPlayerState): RiskBotMindState {
        val existing = state.botMinds[bot.id]
        if (existing != null && existing.lastEvaluatedTurn == state.turnNumber) {
            return existing
        }
        return refreshBotMind(state, bot)
    }

    /**
     * Silently evaluates the board, recent turn aggression (from both humans and bots), trust/grudges,
     * personal winning plan, existing tacit coalition status, and betrayal opportunities.
     * Typically invoked at the start of [bot]'s turn, holding steady with hysteresis unless conditions shift.
     */
    fun refreshBotMind(state: RiskGameState, bot: RiskPlayerState): RiskBotMindState {
        val prevMind = state.botMinds[bot.id] ?: RiskBotMindState(botId = bot.id)
        if (bot.isEliminated) {
            return prevMind.copy(
                tacitAllyIds = emptyList(),
                focusEnemyId = null,
                betrayalTargetId = null,
                lastEvaluatedTurn = state.turnNumber,
            )
        }

        val living = state.players.filter { !it.isEliminated }
        val livingIds = living.map { it.id }.toSet()
        if (livingIds.size <= 2) {
            val soleEnemyId = livingIds.firstOrNull { it != bot.id }
            return RiskBotMindState(
                botId = bot.id,
                strategicPlan = RiskBotStrategicPlan.MATCH_WINNING_PUSH,
                focusEnemyId = soleEnemyId,
                tacitAllyIds = emptyList(),
                alignmentFormedTurn = 0,
                lastEvaluatedTurn = state.turnNumber,
                trustByPlayer = prevMind.trustByPlayer.filterKeys { it in livingIds },
                betrayalTargetId = null,
                lastPivotReason = RiskBotPivotReason.FINAL_SHOWDOWN,
                grudgeUntilTurn = emptyMap(),
            )
        }

        val difficulty = bot.botDifficultyEnum()
        val analysis = analyzePowerProfiles(state)
        val botProfile = analysis.profiles[bot.id] ?: return prevMind.copy(lastEvaluatedTurn = state.turnNumber)
        val leader = analysis.leader

        // Step A: Observe recent real combat across the table to update trust & grudges
        val botSeatIdx = state.players.indexOfFirst { it.id == bot.id }
        val relevantAggression = state.recentAggression.filter { agg ->
            if (agg.turn > state.turnNumber) return@filter false
            if (prevMind.lastEvaluatedTurn <= 0) {
                agg.turn >= (state.turnNumber - 2).coerceAtLeast(1)
            } else {
                val atkSeatIdx = state.players.indexOfFirst { it.id == agg.attackerId }
                agg.turn > prevMind.lastEvaluatedTurn ||
                    (agg.turn == prevMind.lastEvaluatedTurn && atkSeatIdx > botSeatIdx)
            }
        }

        val topNonBotThreatId = analysis.ranked.firstOrNull { it.playerId != bot.id }?.playerId
        val updatedTrust = prevMind.trustByPlayer
            .filterKeys { it in livingIds && it != bot.id }
            .toMutableMap()
        val updatedGrudges = prevMind.grudgeUntilTurn
            .filter { (pid, untilTurn) -> pid in livingIds && pid != bot.id && untilTurn >= state.turnNumber }
            .toMutableMap()

        val directHitAttackers = mutableSetOf<String>()
        val aggressionByAttacker = relevantAggression.groupBy { it.attackerId }

        for ((actorId, entries) in aggressionByAttacker) {
            if (actorId == bot.id || actorId !in livingIds) continue
            val hitsOnMe = entries.filter { it.defenderId == bot.id }
            if (hitsOnMe.isNotEmpty()) {
                directHitAttackers.add(actorId)
                val severity = hitsOnMe.sumOf {
                    it.attacksCount * 6 +
                        it.territoriesTaken * 12 +
                        (if (it.brokeContinent) 24 else 0) +
                        (if (it.hitCapitalOrCity) 18 else 0)
                }
                val extraTrucePenalty = if (actorId in prevMind.tacitAllyIds) 32 else 0
                val prevTrust = updatedTrust[actorId] ?: 0
                updatedTrust[actorId] = (prevTrust - severity - extraTrucePenalty).coerceIn(-100, 100)

                val grudgeDuration = when (difficulty) {
                    RiskBotDifficulty.HARD -> if (actorId in prevMind.tacitAllyIds) 6 else 4
                    RiskBotDifficulty.MEDIUM -> if (actorId in prevMind.tacitAllyIds) 4 else 3
                    RiskBotDifficulty.EASY -> 2
                }
                val newUntil = state.turnNumber + grudgeDuration
                updatedGrudges[actorId] = maxOf(updatedGrudges[actorId] ?: 0, newUntil)
            } else if (topNonBotThreatId != null && actorId != topNonBotThreatId) {
                val hitsOnLeader = entries.filter { it.defenderId == topNonBotThreatId }
                if (hitsOnLeader.isNotEmpty()) {
                    val helpPoints = hitsOnLeader.sumOf {
                        it.attacksCount * 4 +
                            it.territoriesTaken * 9 +
                            (if (it.brokeContinent) 18 else 0) +
                            (if (it.hitCapitalOrCity) 14 else 0)
                    }.coerceAtMost(36)
                    val borderRespect = if (sharedBorderCount(state, bot.id, actorId) > 0) 8 else 0
                    val multiplier = if ((updatedGrudges[actorId] ?: 0) >= state.turnNumber) 0.5f else 1.0f
                    val gain = ((helpPoints + borderRespect) * multiplier).roundToInt()
                    val prevTrust = updatedTrust[actorId] ?: 0
                    updatedTrust[actorId] = (prevTrust + gain).coerceIn(-100, 100)
                }
            }
        }

        // Ongoing quiet-border trust for respected tacit partners; suspicion drop on border massing
        for (prevAllyId in prevMind.tacitAllyIds) {
            if (prevAllyId !in livingIds || prevAllyId in directHitAttackers) continue
            val buildup = difficulty != RiskBotDifficulty.EASY &&
                detectSuspiciousBuildup(state, bot.id, prevAllyId, state.botMinds[prevAllyId]?.tacitAllyIds.orEmpty().toSet())
            val prevTrust = updatedTrust[prevAllyId] ?: 0
            updatedTrust[prevAllyId] = if (buildup) {
                (prevTrust - 26).coerceIn(-100, 100)
            } else {
                (prevTrust + 4).coerceIn(-100, 100)
            }
        }

        // Mild decay toward 0 for silent non-involved commanders
        for (p in living) {
            if (p.id == bot.id || p.id in directHitAttackers || p.id in prevMind.tacitAllyIds) continue
            val cur = updatedTrust[p.id] ?: 0
            if (cur != 0 && p.id !in aggressionByAttacker) {
                updatedTrust[p.id] = (cur * 0.9f).roundToInt()
            }
        }

        // Step B & C: Evaluate existing tacit partners for HOLD vs BETRAYAL vs QUIET PIVOT
        val retainedAllies = mutableListOf<String>()
        var betrayalTargetId: String? = null
        var pivotReason = prevMind.lastPivotReason
        var bestBetrayalScore = Int.MIN_VALUE

        val candidatePrevAllies = prevMind.tacitAllyIds.filter { it in livingIds && it != bot.id }
        for (allyId in candidatePrevAllies) {
            val status = evaluateTacitAllyStatus(
                state = state,
                bot = bot,
                allyId = allyId,
                difficulty = difficulty,
                mind = prevMind.copy(trustByPlayer = updatedTrust, grudgeUntilTurn = updatedGrudges),
                analysis = analysis,
                hitByAllyThisWindow = allyId in directHitAttackers,
            )
            when (status) {
                TacitAllyDecision.KeepTacitAlly -> {
                    retainedAllies.add(allyId)
                    if (betrayalTargetId == null) {
                        pivotReason = RiskBotPivotReason.HOLD_COALITION
                    }
                }
                is TacitAllyDecision.QuietPivot -> {
                    pivotReason = status.reasonCode
                }
                is TacitAllyDecision.BetrayNow -> {
                    if (status.tacticalBonus > bestBetrayalScore) {
                        bestBetrayalScore = status.tacticalBonus
                        betrayalTargetId = allyId
                        pivotReason = status.reasonCode
                    }
                }
            }
        }

        // Step D: Check if a dominant rival warrants forming / expanding a tacit coalition
        var focusEnemyId: String? = when {
            betrayalTargetId != null && (
                pivotReason == RiskBotPivotReason.ALLY_BECAME_LEADER ||
                    pivotReason == RiskBotPivotReason.TRUCE_BROKEN_BY_PARTNER ||
                    pivotReason == RiskBotPivotReason.BORDER_BUILDUP
                ) -> betrayalTargetId
            retainedAllies.isNotEmpty() -> prevMind.focusEnemyId?.takeIf { it in livingIds && it !in retainedAllies && it != bot.id }
            else -> null
        }

        val maxTacitAllies = if (difficulty == RiskBotDifficulty.HARD && livingIds.size >= 5) 2 else 1
        val botIsDominant = botProfile.isImminentWinThreat ||
            botProfile.powerShare >= 0.40f ||
            (difficulty != RiskBotDifficulty.EASY && leader?.playerId == bot.id && botProfile.powerShare >= 0.36f)

        val highestNonAllyThreat = analysis.ranked.firstOrNull { p ->
            p.playerId != bot.id && p.playerId !in retainedAllies
        }

        val threatTriggered = highestNonAllyThreat != null && isThreatThresholdMet(
            enemy = highestNonAllyThreat,
            botProfile = botProfile,
            leader = leader,
            averageThreat = analysis.averageThreat,
            difficulty = difficulty,
        )

        var newAlignmentFormedTurn = if (retainedAllies.isEmpty()) 0 else prevMind.alignmentFormedTurn

        if (!botIsDominant && highestNonAllyThreat != null && threatTriggered) {
            if (focusEnemyId == null || betrayalTargetId == null) {
                focusEnemyId = highestNonAllyThreat.playerId
            }

            if (retainedAllies.size < maxTacitAllies) {
                val chosenPartner = pickBestCoalitionPartner(
                    state = state,
                    bot = bot,
                    enemy = highestNonAllyThreat,
                    botProfile = botProfile,
                    analysis = analysis,
                    difficulty = difficulty,
                    excludedIds = retainedAllies.toSet() + setOfNotNull(bot.id, highestNonAllyThreat.playerId, betrayalTargetId),
                    trustByPlayer = updatedTrust,
                    grudgeUntilTurn = updatedGrudges,
                    recentHitters = directHitAttackers,
                )
                if (chosenPartner != null) {
                    retainedAllies.add(chosenPartner.partnerId)
                    focusEnemyId = highestNonAllyThreat.playerId
                    if (newAlignmentFormedTurn == 0) {
                        newAlignmentFormedTurn = state.turnNumber
                    }
                    if (betrayalTargetId == null) {
                        pivotReason = chosenPartner.reasonCode
                    }
                }
            }
        } else if (betrayalTargetId != null) {
            focusEnemyId = betrayalTargetId
        } else if (focusEnemyId == null && highestNonAllyThreat != null) {
            focusEnemyId = highestNonAllyThreat.playerId
        }

        // Determine high-level personal winning plan
        val strategicPlan = determineStrategicPlan(
            state = state,
            bot = bot,
            botProfile = botProfile,
            focusEnemy = focusEnemyId?.let { analysis.profiles[it] },
            threatTriggered = threatTriggered,
            hasTacitAllies = retainedAllies.isNotEmpty(),
            tacitAllies = retainedAllies.toSet(),
        )

        return RiskBotMindState(
            botId = bot.id,
            strategicPlan = strategicPlan,
            focusEnemyId = focusEnemyId,
            tacitAllyIds = retainedAllies.distinct(),
            alignmentFormedTurn = newAlignmentFormedTurn,
            lastEvaluatedTurn = state.turnNumber,
            trustByPlayer = updatedTrust,
            betrayalTargetId = betrayalTargetId,
            lastPivotReason = pivotReason,
            grudgeUntilTurn = updatedGrudges,
        )
    }

    /**
     * Mid-turn check invoked during [RiskPhase.ATTACK] so if the bot just neutralized the leader or
     * opened an immediate winning strike after capturing a territory, it can pivot without waiting a turn.
     */
    fun evaluateMidTurnBetrayal(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
        difficulty: RiskBotDifficulty,
        mind: RiskBotMindState,
    ): TacitAllyDecision {
        if (allyId !in mind.tacitAllyIds) return TacitAllyDecision.KeepTacitAlly
        if (mind.betrayalTargetId == allyId) {
            val bonus = when (mind.lastPivotReason) {
                RiskBotPivotReason.WINNING_STRIKE -> 95
                RiskBotPivotReason.ALLY_BECAME_LEADER -> 60
                RiskBotPivotReason.OPPORTUNISTIC_BETRAYAL -> 60
                else -> 50
            }
            return TacitAllyDecision.BetrayNow(mind.lastPivotReason, bonus)
        }
        val analysis = analyzePowerProfiles(state)
        return evaluateTacitAllyStatus(
            state = state,
            bot = bot,
            allyId = allyId,
            difficulty = difficulty,
            mind = mind,
            analysis = analysis,
            hitByAllyThisWindow = false,
        )
    }

    /**
     * Immediately updates affected bots' internal minds when a real attack lands on the board:
     * - If a partner attacks a bot, that bot clears its truce, drops trust, and sets a grudge.
     * - If a bot executes an attack against a tacit ally or betrayalTarget, the truce clears cleanly.
     */
    fun recordAttackReaction(
        state: RiskGameState,
        attackerId: String,
        defenderId: String,
        brokeContinent: Boolean,
        hitCapitalOrCity: Boolean,
        territoriesTaken: Int,
    ): Map<String, RiskBotMindState> {
        if (state.botMinds.isEmpty()) return state.botMinds
        val severity = 10 + territoriesTaken * 10 + (if (brokeContinent) 20 else 0) + (if (hitCapitalOrCity) 14 else 0)

        return state.botMinds.mapValues { (botId, mind) ->
            when (botId) {
                defenderId -> {
                    val botDifficulty = state.playerById(botId)?.botDifficultyEnum() ?: RiskBotDifficulty.MEDIUM
                    val grudgeTurns = when (botDifficulty) {
                        RiskBotDifficulty.HARD -> 6
                        RiskBotDifficulty.MEDIUM -> 4
                        RiskBotDifficulty.EASY -> 2
                    }
                    val wasTacitAlly = attackerId in mind.tacitAllyIds
                    val curTrust = mind.trustByPlayer[attackerId] ?: 0
                    val nextTrust = minOf(curTrust - severity - (if (wasTacitAlly) 25 else 0), -20).coerceIn(-100, 100)
                    mind.copy(
                        tacitAllyIds = mind.tacitAllyIds.filterNot { it == attackerId },
                        trustByPlayer = mind.trustByPlayer + (attackerId to nextTrust),
                        grudgeUntilTurn = mind.grudgeUntilTurn + (
                            attackerId to maxOf(mind.grudgeUntilTurn[attackerId] ?: 0, state.turnNumber + grudgeTurns)
                            ),
                        lastPivotReason = if (wasTacitAlly) RiskBotPivotReason.TRUCE_BROKEN_BY_PARTNER else mind.lastPivotReason,
                    )
                }
                attackerId -> {
                    if (defenderId in mind.tacitAllyIds || defenderId == mind.betrayalTargetId) {
                        mind.copy(
                            tacitAllyIds = mind.tacitAllyIds.filterNot { it == defenderId },
                            betrayalTargetId = if (mind.betrayalTargetId == defenderId) null else mind.betrayalTargetId,
                        )
                    } else mind
                }
                else -> mind
            }
        }
    }

    private data class CoalitionCandidateScore(
        val partnerId: String,
        val reasonCode: String,
    )

    private fun isThreatThresholdMet(
        enemy: PlayerPowerProfile,
        botProfile: PlayerPowerProfile,
        leader: PlayerPowerProfile?,
        averageThreat: Float,
        difficulty: RiskBotDifficulty,
    ): Boolean = when (difficulty) {
        RiskBotDifficulty.EASY ->
            enemy.powerShare >= 0.46f || enemy.isImminentWinThreat
        RiskBotDifficulty.MEDIUM ->
            enemy.powerShare >= 0.36f ||
                enemy.threatScore >= averageThreat * 1.28f ||
                enemy.claimedObjectivesCount >= 2 ||
                enemy.isImminentWinThreat
        RiskBotDifficulty.HARD ->
            enemy.powerShare >= 0.32f ||
                enemy.threatScore >= averageThreat * 1.18f ||
                enemy.isImminentWinThreat ||
                (
                    leader?.playerId == enemy.playerId &&
                        enemy.continentsHeld >= 1 &&
                        enemy.threatScore > botProfile.threatScore * 1.20f
                    )
    }

    private fun pickBestCoalitionPartner(
        state: RiskGameState,
        bot: RiskPlayerState,
        enemy: PlayerPowerProfile,
        botProfile: PlayerPowerProfile,
        analysis: PowerAnalysis,
        difficulty: RiskBotDifficulty,
        excludedIds: Set<String>,
        trustByPlayer: Map<String, Int>,
        grudgeUntilTurn: Map<String, Int>,
        recentHitters: Set<String>,
    ): CoalitionCandidateScore? {
        val killTargetId = secretMissionKillTargetId(state, bot)
        val botHomeCap = if (state.isRevisedMode()) state.capitals[bot.id] else null

        var bestPartner: RiskPlayerState? = null
        var bestScore = Int.MIN_VALUE
        var bestReciprocated = false
        var bestUnderdogPair = false

        for (candidate in state.players) {
            if (candidate.isEliminated || candidate.id in excludedIds) continue
            if (killTargetId == candidate.id) continue
            if (botHomeCap != null && state.territories[botHomeCap]?.ownerId == candidate.id) continue

            val candProfile = analysis.profiles[candidate.id] ?: continue

            // Don't align with another runaway leader
            val partnerRunawayLimit = if (difficulty == RiskBotDifficulty.EASY) 0.48f else 0.38f
            if (candProfile.powerShare >= partnerRunawayLimit ||
                (difficulty != RiskBotDifficulty.EASY && candProfile.isImminentWinThreat && candProfile.playerId == analysis.leader?.playerId)
            ) {
                continue
            }

            // Respect active grudges & very recent direct attacks unless the enemy is about to win right now
            val underGrudge = (grudgeUntilTurn[candidate.id] ?: 0) >= state.turnNumber
            if ((underGrudge || candidate.id in recentHitters) && !enemy.isImminentWinThreat) continue

            val isWeakPinata = if (state.isRevisedMode()) {
                candProfile.totalStars >= 6 && candProfile.territories <= 4 && candProfile.armies <= 10
            } else {
                candProfile.cardsCount >= 3 && candProfile.territories <= 4 && candProfile.armies <= 10
            }
            if (difficulty != RiskBotDifficulty.EASY && isWeakPinata && !enemy.isImminentWinThreat) continue

            var score = when {
                enemy.isImminentWinThreat -> 30
                enemy.powerShare >= 0.38f -> 18
                else -> 10
            }

            // Two underdogs pooling strength to check a dominant player
            val isUnderdogPair = botProfile.threatScore < enemy.threatScore && candProfile.threatScore < enemy.threatScore
            if (isUnderdogPair) {
                score += 14
                if (botProfile.threatScore + candProfile.threatScore >= enemy.threatScore * 0.90f) {
                    score += 8
                }
            }

            // Frontline leverage against the common threat + quiet shared flank
            val candEnemyPressure = borderPressure(state, candidate.id, enemy.playerId)
            score += (candEnemyPressure * 2).coerceAtMost(22)
            if (sharedBorderCount(state, candidate.id, enemy.playerId) > 0) score += 6

            val mutualBorders = sharedBorderCount(state, bot.id, candidate.id)
            score += (mutualBorders * 3).coerceAtMost(14)

            // Reciprocity from observed combat (critical for Human <-> Bot tacit cooperation!)
            val attackedLeaderRecently = state.recentAggression.any { agg ->
                agg.attackerId == candidate.id &&
                    agg.defenderId == enemy.playerId &&
                    agg.turn >= (state.turnNumber - 2).coerceAtLeast(1)
            }
            val reciprocatedCleanly = attackedLeaderRecently && candidate.id !in recentHitters
            if (reciprocatedCleanly) score += 20

            val trust = trustByPlayer[candidate.id] ?: 0
            score += (trust / 4).coerceIn(-25, 20)

            // Natural convergence if another bot is already targeting the same leader
            if (candidate.isBot && state.botMinds[candidate.id]?.focusEnemyId == enemy.playerId) {
                score += 10
            }

            val contPenalty = proposerBlocksContinentPenalty(state, bot.id, candidate.id, difficulty)
            score -= if (enemy.isImminentWinThreat) contPenalty / 2 else contPenalty
            if (candProfile.powerShare < 0.09f) score -= 14

            if (score > bestScore) {
                bestScore = score
                bestPartner = candidate
                bestReciprocated = reciprocatedCleanly
                bestUnderdogPair = isUnderdogPair
            }
        }

        val threshold = when (difficulty) {
            RiskBotDifficulty.EASY -> 40
            RiskBotDifficulty.MEDIUM -> 24
            RiskBotDifficulty.HARD -> 18
        }
        val partner = bestPartner ?: return null
        if (bestScore < threshold) return null

        val reason = when {
            state.isRevisedMode() && (enemy.isImminentWinThreat || enemy.claimedObjectivesCount >= 2) ->
                RiskBotPivotReason.CONTAIN_OBJECTIVES
            bestReciprocated -> RiskBotPivotReason.RECIPROCAL_TRUCE
            bestUnderdogPair -> RiskBotPivotReason.TWO_WEAK_VS_STRONG
            else -> RiskBotPivotReason.CONTAIN_LEADER
        }
        return CoalitionCandidateScore(partner.id, reason)
    }

    private fun evaluateTacitAllyStatus(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
        difficulty: RiskBotDifficulty,
        mind: RiskBotMindState,
        analysis: PowerAnalysis,
        hitByAllyThisWindow: Boolean,
    ): TacitAllyDecision {
        val ally = state.playerById(allyId)
        if (ally == null || ally.isEliminated) {
            return TacitAllyDecision.QuietPivot(RiskBotPivotReason.THREAT_NEUTRALIZED)
        }
        val botProfile = analysis.profiles[bot.id] ?: return TacitAllyDecision.KeepTacitAlly
        val allyProfile = analysis.profiles[allyId] ?: return TacitAllyDecision.KeepTacitAlly
        val leader = analysis.leader

        // 1. WINNING_STRIKE: Immediate match-winning, home capital recapture, or 3rd objective strike
        val winningStrikeProb = bestWinningStrikeOddsAgainst(state, bot, allyId)
        val winningProbGate = when (difficulty) {
            RiskBotDifficulty.HARD -> 0.42f
            RiskBotDifficulty.MEDIUM -> 0.52f
            RiskBotDifficulty.EASY -> 0.68f
        }
        if (winningStrikeProb >= winningProbGate) {
            val directOneStepWin = RiskEngine.territoryCountFor(state, allyId) == 1 && state.livingPlayerCount() == 2
            val isRevisedHomeWin = state.isRevisedMode() &&
                bot.claimedObjectiveIds.size >= 3 &&
                !RiskEngine.controlsHomeCapital(state, bot.id)
            if (difficulty != RiskBotDifficulty.EASY || directOneStepWin || isRevisedHomeWin) {
                return TacitAllyDecision.BetrayNow(RiskBotPivotReason.WINNING_STRIKE, tacticalBonus = 95)
            }
        }

        // 2. TRUCE_BROKEN_BY_PARTNER: Partner attacked bot or active grudge exists
        val thirdPartyImminentWin = analysis.ranked.any { other ->
            other.playerId != bot.id && other.playerId != allyId && other.isImminentWinThreat
        }
        val underGrudge = (mind.grudgeUntilTurn[allyId] ?: 0) >= state.turnNumber
        if (hitByAllyThisWindow || (underGrudge && !thirdPartyImminentWin)) {
            val bestHit = bestAttackOddsBetween(state, bot, allyId)
            return if (bestHit >= 0.55f) {
                TacitAllyDecision.BetrayNow(RiskBotPivotReason.TRUCE_BROKEN_BY_PARTNER, tacticalBonus = 52)
            } else {
                TacitAllyDecision.QuietPivot(RiskBotPivotReason.TRUCE_BROKEN_BY_PARTNER)
            }
        }

        // 3. ALLY_BECAME_LEADER: Former partner surged into #1 threat — betray or pivot against them!
        val leaderShareGate = when (difficulty) {
            RiskBotDifficulty.HARD -> 0.36f
            RiskBotDifficulty.MEDIUM -> 0.41f
            RiskBotDifficulty.EASY -> 0.50f
        }
        val focusProfile = mind.focusEnemyId?.takeIf { it != allyId && it != bot.id }?.let { analysis.profiles[it] }
        val allyOvertookFocus = focusProfile != null &&
            allyProfile.playerId == leader?.playerId &&
            allyProfile.threatScore > focusProfile.threatScore * 1.15f &&
            allyProfile.threatScore > botProfile.threatScore * 1.28f

        val allyIsRunaway = allyProfile.playerId == leader?.playerId && (
            allyProfile.powerShare >= leaderShareGate ||
                allyProfile.isImminentWinThreat ||
                (allyProfile.continentsHeld >= 2 && allyProfile.threatScore > botProfile.threatScore * 1.35f) ||
                allyOvertookFocus
            )
        if (allyIsRunaway) {
            val counterGate = when (difficulty) {
                RiskBotDifficulty.HARD -> 0.48f
                RiskBotDifficulty.MEDIUM -> 0.56f
                RiskBotDifficulty.EASY -> 0.68f
            }
            val bestHit = bestAttackOddsBetween(state, bot, allyId)
            if (bestHit >= counterGate) {
                return TacitAllyDecision.BetrayNow(RiskBotPivotReason.ALLY_BECAME_LEADER, tacticalBonus = 60)
            }
            if (difficulty == RiskBotDifficulty.HARD ||
                (difficulty == RiskBotDifficulty.MEDIUM && allyProfile.powerShare >= 0.45f)
            ) {
                return TacitAllyDecision.QuietPivot(RiskBotPivotReason.ALLY_BECAME_LEADER)
            }
        }

        // 4. BORDER_BUILDUP: Partner stacks menacingly on bot's border
        val buildupDetected = when (difficulty) {
            RiskBotDifficulty.HARD -> detectSuspiciousBuildup(
                state, bot.id, allyId, state.botMinds[allyId]?.tacitAllyIds.orEmpty().toSet(),
            )
            RiskBotDifficulty.MEDIUM -> borderPressure(state, allyId, bot.id) >= 8 &&
                detectSuspiciousBuildup(state, bot.id, allyId, state.botMinds[allyId]?.tacitAllyIds.orEmpty().toSet())
            RiskBotDifficulty.EASY -> false
        }
        if (buildupDetected) {
            val bestHit = bestAttackOddsBetween(state, bot, allyId)
            return if (bestHit >= 0.58f) {
                TacitAllyDecision.BetrayNow(RiskBotPivotReason.BORDER_BUILDUP, tacticalBonus = 45)
            } else {
                TacitAllyDecision.QuietPivot(RiskBotPivotReason.BORDER_BUILDUP)
            }
        }

        // 5. BOXED_IN: No non-allied targets remain adjacent
        if (!hasAnyAttackableNonAllyTarget(state, bot, mind.tacitAllyIds.toSet())) {
            return if (difficulty != RiskBotDifficulty.EASY && bestAttackOddsBetween(state, bot, allyId) >= 0.58f) {
                TacitAllyDecision.BetrayNow(RiskBotPivotReason.BOXED_IN, tacticalBonus = 32)
            } else {
                TacitAllyDecision.QuietPivot(RiskBotPivotReason.BOXED_IN)
            }
        }

        val thirdPartyImminentOrDominant = analysis.ranked.any { other ->
            other.playerId != bot.id &&
                other.playerId != allyId &&
                (other.isImminentWinThreat || (other.powerShare >= 0.40f && other.threatScore > botProfile.threatScore * 1.12f))
        }

        // 6. THREAT_NEUTRALIZED: The common enemy collapsed and no other dominant threat took over
        val focusNeutralized = !thirdPartyImminentOrDominant && (
            focusProfile == null ||
                (
                    focusProfile.powerShare < 0.20f &&
                        !focusProfile.isImminentWinThreat &&
                        focusProfile.continentsHeld == 0 &&
                        focusProfile.threatScore < botProfile.threatScore * 1.05f
                    )
            )
        if (focusNeutralized) {
            if (difficulty == RiskBotDifficulty.EASY) {
                return if (state.turnNumber >= mind.alignmentFormedTurn + 2) {
                    TacitAllyDecision.QuietPivot(RiskBotPivotReason.THREAT_NEUTRALIZED)
                } else {
                    TacitAllyDecision.KeepTacitAlly
                }
            }
            val blocksOrWeak = allyBlocksImportantCompletion(state, bot, allyId, maxMissing = 2) ||
                isWeakCardPinata(state, allyProfile)
            if (blocksOrWeak && bestAttackOddsBetween(state, bot, allyId) >= 0.62f) {
                return TacitAllyDecision.BetrayNow(RiskBotPivotReason.THREAT_NEUTRALIZED, tacticalBonus = 44)
            }
            return TacitAllyDecision.QuietPivot(RiskBotPivotReason.THREAT_NEUTRALIZED)
        }

        // 7. OPPORTUNISTIC_BETRAYAL: Never backstab while a 3rd party demands containment
        if (thirdPartyImminentOrDominant) {
            return TacitAllyDecision.KeepTacitAlly
        }

        if (state.turnNumber > mind.alignmentFormedTurn) {
            if (difficulty != RiskBotDifficulty.EASY &&
                isWeakCardPinata(state, allyProfile) &&
                bestAttackOddsBetween(state, bot, allyId) >= 0.64f
            ) {
                return TacitAllyDecision.BetrayNow(RiskBotPivotReason.OPPORTUNISTIC_BETRAYAL, tacticalBonus = 62)
            }

            if (difficulty == RiskBotDifficulty.HARD &&
                allyProfile.threatScore < botProfile.threatScore * 0.88f &&
                allyExposesHighValueFinish(state, bot, allyId, minWinProb = 0.68f)
            ) {
                return TacitAllyDecision.BetrayNow(RiskBotPivotReason.OPPORTUNISTIC_BETRAYAL, tacticalBonus = 45)
            }
        }

        // 8. HYSTERESIS: Common threat still warrants cooperation — hold the coalition steady!
        val keepFloor = when (difficulty) {
            RiskBotDifficulty.HARD -> 0.24f
            RiskBotDifficulty.MEDIUM -> 0.26f
            RiskBotDifficulty.EASY -> 0.34f
        }
        val focusStillThreatens = focusProfile != null && (
            focusProfile.isImminentWinThreat ||
                focusProfile.powerShare >= keepFloor ||
                (focusProfile.playerId == leader?.playerId && focusProfile.threatScore > botProfile.threatScore * 1.08f)
            )
        return if (focusStillThreatens || thirdPartyImminentOrDominant) {
            TacitAllyDecision.KeepTacitAlly
        } else {
            TacitAllyDecision.QuietPivot(RiskBotPivotReason.THREAT_NEUTRALIZED)
        }
    }

    private fun isWeakCardPinata(state: RiskGameState, profile: PlayerPowerProfile): Boolean =
        profile.territories <= 3 && profile.armies <= 9 && (
            if (state.isRevisedMode()) profile.totalStars >= 6 else profile.cardsCount >= 3
            )

    private fun determineStrategicPlan(
        state: RiskGameState,
        bot: RiskPlayerState,
        botProfile: PlayerPowerProfile,
        focusEnemy: PlayerPowerProfile?,
        threatTriggered: Boolean,
        hasTacitAllies: Boolean,
        tacitAllies: Set<String>,
    ): String {
        val controlsCap = !state.isRevisedMode() || RiskEngine.controlsHomeCapital(state, bot.id)
        val closeRevisedWin = state.isRevisedMode() && (
            (bot.claimedObjectiveIds.size >= 2 && botProfile.bestUnclaimedObjectiveProgress >= 0.80f) ||
                (bot.claimedObjectiveIds.size >= 3 && !controlsCap)
            )
        if (botProfile.isImminentWinThreat || botProfile.powerShare >= 0.44f || closeRevisedWin) {
            return RiskBotStrategicPlan.MATCH_WINNING_PUSH
        }
        if (threatTriggered || hasTacitAllies || focusEnemy?.isImminentWinThreat == true) {
            return RiskBotStrategicPlan.CONTAIN_LEADER
        }
        val hasWeakCardTarget = state.players.any { p ->
            !p.isEliminated &&
                p.id != bot.id &&
                p.id !in tacitAllies &&
                RiskEngine.territoryCountFor(state, p.id) <= 4 &&
                RiskEngine.totalArmiesFor(state, p.id) <= 10 &&
                (if (state.isRevisedMode()) p.cards.sumOf { it.stars } >= 6 else p.cards.size >= 3)
        }
        if (hasWeakCardTarget) return RiskBotStrategicPlan.KILL_WEAK_CARDS
        if ((state.isRevisedMode() && botProfile.bestUnclaimedObjectiveProgress >= 0.55f) ||
            state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS
        ) {
            return RiskBotStrategicPlan.OBJECTIVE_PUSH
        }
        val closeContinent = RiskContinent.entries.any { cont ->
            val defs = RiskWorldAtlas.territoriesByContinent[cont].orEmpty()
            val missing = defs.count { state.territories[it.id]?.ownerId != bot.id }
            missing in 1..2
        }
        if (closeContinent || botProfile.continentsHeld >= 1) {
            return RiskBotStrategicPlan.CONTINENT_PLAY
        }
        return RiskBotStrategicPlan.BALANCED_EXPANSION
    }

    private fun secretMissionKillTargetId(state: RiskGameState, bot: RiskPlayerState): String? {
        if (state.victoryModeEnum() != RiskVictoryMode.SECRET_MISSIONS) return null
        val mission = bot.secretMissionId?.let { RiskWorldAtlas.missionById[it] } ?: return null
        if (mission.kind != RiskMissionKind.ELIMINATE_TARGET_OR_24) return null
        val color = mission.targetColorIndex ?: return null
        return state.players.firstOrNull { !it.isEliminated && it.id != bot.id && it.colorIndex == color }?.id
    }

    private fun proposerBlocksContinentPenalty(
        state: RiskGameState,
        botId: String,
        partnerId: String,
        difficulty: RiskBotDifficulty,
    ): Int {
        var maxPenalty = 0
        for (cont in RiskContinent.entries) {
            val defs = RiskWorldAtlas.territoriesByContinent[cont].orEmpty()
            val missing = defs.filter { state.territories[it.id]?.ownerId != botId }
            if (missing.isEmpty()) continue
            val heldByPartner = missing.count { state.territories[it.id]?.ownerId == partnerId }
            if (heldByPartner == 0) continue
            val penalty = when {
                missing.size == 1 && heldByPartner == 1 -> 22
                missing.size <= 2 && heldByPartner == missing.size -> if (difficulty == RiskBotDifficulty.HARD) 16 else 10
                else -> 0
            }
            if (penalty > maxPenalty) maxPenalty = penalty
        }
        return maxPenalty
    }

    private fun bestAttackOddsBetween(
        state: RiskGameState,
        bot: RiskPlayerState,
        defenderId: String,
    ): Float {
        var best = 0f
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            val targets = RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)
            for (tid in targets) {
                val target = state.territories[tid] ?: continue
                if (target.ownerId != defenderId) continue
                val prob = RiskBotAi.conquestProbabilityForAttack(state, bot, origin.armies, target)
                if (prob > best) best = prob
            }
        }
        return best
    }

    private fun bestWinningStrikeOddsAgainst(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
    ): Float {
        val isRevised = state.isRevisedMode()
        val botHomeCap = if (isRevised) state.capitals[bot.id] else null
        val botTerrCount = RiskEngine.territoryCountFor(state, bot.id)
        val allyTerrCount = RiskEngine.territoryCountFor(state, allyId)
        val mission = if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
            bot.secretMissionId?.let { RiskWorldAtlas.missionById[it] }
        } else null
        val missionKillTarget = secretMissionKillTargetId(state, bot)
        val heldContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()

        var best = 0f
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            for (tid in RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)) {
                val target = state.territories[tid] ?: continue
                if (target.ownerId != allyId) continue

                val isLastEnemy = allyTerrCount == 1 && state.livingPlayerCount() == 2
                val isHomeCapWin = isRevised && tid == botHomeCap && bot.claimedObjectiveIds.size >= 3
                val clinches3rdObj = isRevised &&
                    !bot.hasClaimedObjectiveThisTurn &&
                    bot.claimedObjectiveIds.size >= 2 &&
                    RiskEngine.controlsHomeCapital(state, bot.id) &&
                    attackClinchesUnclaimedObjective(state, bot, tid, heldContinents)

                val clinchesMission = if (mission != null) {
                    val targetDef = RiskWorldAtlas.byId[tid]
                    val contDefs = targetDef?.let { RiskWorldAtlas.territoriesByContinent[it.continent].orEmpty() }.orEmpty()
                    val finishesCont = contDefs.isNotEmpty() && contDefs.count { state.territories[it.id]?.ownerId != bot.id } == 1
                    when (mission.kind) {
                        RiskMissionKind.CONTROL_24_TERRITORIES -> botTerrCount == 23
                        RiskMissionKind.ELIMINATE_TARGET_OR_24 -> (allyId == missionKillTarget && allyTerrCount == 1) || botTerrCount == 23
                        RiskMissionKind.CONQUER_TWO_CONTINENTS -> finishesCont &&
                            targetDef!!.continent in mission.requiredContinents &&
                            mission.requiredContinents.all { c -> c == targetDef.continent || c in heldContinents }
                        RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD -> finishesCont &&
                            (targetDef!!.continent in mission.requiredContinents || mission.requiredContinents.all { it in heldContinents }) &&
                            (heldContinents + targetDef.continent).size >= 3
                        RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES -> false
                    }
                } else false

                if (isLastEnemy || isHomeCapWin || clinches3rdObj || clinchesMission) {
                    val prob = RiskBotAi.conquestProbabilityForAttack(state, bot, origin.armies, target)
                    if (prob > best) best = prob
                }
            }
        }
        return best
    }

    private fun allyBlocksImportantCompletion(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
        maxMissing: Int,
    ): Boolean {
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 3) continue
            for (tid in RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)) {
                val target = state.territories[tid] ?: continue
                if (target.ownerId != allyId) continue
                val def = RiskWorldAtlas.byId[tid] ?: continue
                val contDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
                val missing = contDefs.count { state.territories[it.id]?.ownerId != bot.id }
                if (missing in 1..maxMissing && def.continent.bonusArmies >= 2) return true
            }
        }
        return false
    }

    private fun allyExposesHighValueFinish(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
        minWinProb: Float,
    ): Boolean {
        val heldContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id).toSet()
        val homeCap = if (state.isRevisedMode()) state.capitals[bot.id] else null
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 3) continue
            for (tid in RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)) {
                val target = state.territories[tid] ?: continue
                if (target.ownerId != allyId) continue
                val prob = RiskBotAi.conquestProbabilityForAttack(state, bot, origin.armies, target)
                if (prob < minWinProb) continue
                val def = RiskWorldAtlas.byId[tid] ?: continue
                val contDefs = RiskWorldAtlas.territoriesByContinent[def.continent].orEmpty()
                val finishesValuableContinent = contDefs.count { state.territories[it.id]?.ownerId != bot.id } == 1 &&
                    def.continent.bonusArmies >= 3
                val isHomeCap = state.isRevisedMode() && tid == homeCap
                val clinchesObjective = state.isRevisedMode() &&
                    !bot.hasClaimedObjectiveThisTurn &&
                    attackClinchesUnclaimedObjective(state, bot, tid, heldContinents)
                if (finishesValuableContinent || isHomeCap || clinchesObjective) return true
            }
        }
        return false
    }

    private fun hasAnyAttackableNonAllyTarget(
        state: RiskGameState,
        bot: RiskPlayerState,
        tacitAllies: Set<String>,
    ): Boolean {
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            for (tid in RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)) {
                val owner = state.territories[tid]?.ownerId ?: continue
                if (owner !in tacitAllies) return true
            }
        }
        return false
    }

    fun attackClinchesUnclaimedObjective(
        state: RiskGameState,
        bot: RiskPlayerState,
        targetId: String,
        heldContinents: Set<RiskContinent>,
    ): Boolean {
        if (!state.isRevisedMode() || bot.hasClaimedObjectiveThisTurn) return false
        val targetDef = RiskWorldAtlas.byId[targetId] ?: return false
        val contDefs = RiskWorldAtlas.territoriesByContinent[targetDef.continent].orEmpty()
        val finishesCont = contDefs.isNotEmpty() && contDefs.count { state.territories[it.id]?.ownerId != bot.id } == 1
        val terrCount = RiskEngine.territoryCountFor(state, bot.id)
        val cityCapCount = RiskEngine.countCitiesAndCapitalsFor(state, bot.id)
        val targetIsCityOrCap = state.isCityOrCapital(targetId)
        val targetIsEnemyCap = state.capitals.entries.any { (orig, cid) -> orig != bot.id && cid == targetId }
        val enemyCapsNow = RiskEngine.countEnemyCapitalsControlled(state, bot.id)

        return state.objectives.any { obj ->
            if (obj.isClaimed) return@any false
            when (obj.typeEnum()) {
                RiskObjectiveType.CONTROL_NORTH_AMERICA -> finishesCont && targetDef.continent == RiskContinent.NORTH_AMERICA
                RiskObjectiveType.CONTROL_EUROPE -> finishesCont && targetDef.continent == RiskContinent.EUROPE
                RiskObjectiveType.CONTROL_ASIA -> finishesCont && targetDef.continent == RiskContinent.ASIA
                RiskObjectiveType.CONTROL_8_CITIES -> targetIsCityOrCap && cityCapCount + 1 >= 8
                RiskObjectiveType.CONTROL_11_CITIES -> targetIsCityOrCap && cityCapCount + 1 >= 11
                RiskObjectiveType.CONQUER_4_CITIES_IN_TURN -> targetIsCityOrCap && bot.citiesConqueredThisTurn + 1 >= 4
                RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL -> targetIsEnemyCap && enemyCapsNow + 1 >= 1
                RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS -> targetIsEnemyCap && enemyCapsNow + 1 >= 2
                RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES -> {
                    val capsAfter = enemyCapsNow + (if (targetIsEnemyCap) 1 else 0)
                    val terrsAfter = terrCount + 1
                    capsAfter >= 1 && terrsAfter >= 14
                }
                RiskObjectiveType.CONTROL_18_TERRITORIES -> terrCount + 1 >= 18
                RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN -> bot.territoriesConqueredThisTurn + 1 >= 10
                RiskObjectiveType.CONTROL_2_CONTINENTS -> finishesCont && heldContinents.size + 1 >= 2
                RiskObjectiveType.CONQUER_CONTINENT_IN_TURN -> finishesCont &&
                    targetDef.continent.name in bot.startingZeroContinents
            }
        }
    }
}
