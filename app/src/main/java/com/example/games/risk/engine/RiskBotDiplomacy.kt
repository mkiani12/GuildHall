package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskAlliancePact
import com.example.games.risk.model.RiskAllianceProposal
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskDiplomacyReason
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskVictoryMode

/**
 * Deterministic strategic diplomacy & betrayal evaluator for Risk AI commanders.
 *
 * Bots form alliances only when an opponent's power or objective pace threatens the table,
 * choose partners with real border leverage against that threat, accept/decline human or bot
 * proposals rationally, and pivot or betray allies strictly on concrete game-state shifts.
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

    sealed interface BetrayalDecision {
        data object KeepAlliance : BetrayalDecision
        data class DissolvePeacefully(val reasonCode: String) : BetrayalDecision
        data class BetrayNow(val reasonCode: String, val tacticalBonus: Int) : BetrayalDecision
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

            val imminentWin = if (isRevised) {
                (p.claimedObjectiveIds.size >= 2 && controlsCap) || p.claimedObjectiveIds.size >= 3
            } else {
                terrs >= 26 || (terrs >= 21 && armyShare >= 0.44f) || (continents >= 2 && armyShare >= 0.40f)
            }

            val rawThreat = if (isRevised) {
                armies * 1.3f +
                    terrs * 2.0f +
                    citiesAndCaps * 3.5f +
                    breakdown.total * 2.8f +
                    continents * 12f +
                    totalStars * 2.2f +
                    p.claimedObjectiveIds.size * 32f +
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
     * Detects when [allyId] is massing suspicious forces exclusively on [botId]'s frontier or
     * overwhelming a chokepoint / Home Capital held by [botId]. Used by HARD commanders.
     */
    fun detectSuspiciousBuildup(state: RiskGameState, botId: String, allyId: String): Boolean {
        val botCap = if (state.isRevisedMode()) state.capitals[botId] else null
        val botContinents = RiskEngine.controlledContinentsFor(state.territories, botId).toSet()

        for (t in state.territories.values) {
            if (t.ownerId != allyId || t.armies < 4) continue
            val neighbors = RiskWorldAtlas.byId[t.territoryId]?.neighbors.orEmpty()
            val botNeighbors = neighbors.mapNotNull { nid ->
                state.territories[nid]?.takeIf { it.ownerId == botId }
            }
            if (botNeighbors.isEmpty()) continue

            val nonBotEnemyNeighbors = neighbors.count { nid ->
                val owner = state.territories[nid]?.ownerId
                owner != null && owner != allyId && owner != botId && !state.areAllied(allyId, owner)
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

    /** Evaluates an incoming alliance proposal for [bot] deterministically. */
    fun chooseProposalResponse(
        state: RiskGameState,
        bot: RiskPlayerState,
        proposal: RiskAllianceProposal,
    ): RiskAction {
        val difficulty = bot.botDifficultyEnum()
        val proposer = state.playerById(proposal.fromPlayerId)
        val analysis = analyzePowerProfiles(state)
        val botProfile = analysis.profiles[bot.id]
        val proposerProfile = proposer?.let { analysis.profiles[it.id] }
        val leader = analysis.leader

        val decline = { reason: String ->
            RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.RESPOND_ALLIANCE,
                proposalId = proposal.id,
                accept = false,
                reasonCode = reason,
            )
        }

        if (state.livingPlayerCount() < 3 || proposer == null || proposer.isEliminated || proposer.id == bot.id || botProfile == null || proposerProfile == null) {
            return decline(proposal.reasonCode)
        }

        // Never ally with Secret Mission assassination target or someone holding our Home Capital
        if (secretMissionKillTargetId(state, bot) == proposer.id) {
            return decline(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)
        }
        if (state.isRevisedMode()) {
            val homeCap = state.capitals[bot.id]
            if (homeCap != null && state.territories[homeCap]?.ownerId == proposer.id) {
                return decline(RiskDiplomacyReason.WINNING_STRIKE)
            }
        }

        val activeAllyCap = if (difficulty == RiskBotDifficulty.HARD && state.livingPlayerCount() >= 5) 2 else 1
        if (state.alliesOf(bot.id).size >= activeAllyCap) {
            return decline(RiskDiplomacyReason.SECURE_FLANK)
        }

        val commonEnemy = resolveCommonEnemyProfile(state, analysis, bot.id, proposer.id, proposal.targetPlayerId)
            ?: return decline(RiskDiplomacyReason.THREAT_NEUTRALIZED)

        // Reject runaway leaders asking for protection
        val runawayLimit = if (difficulty == RiskBotDifficulty.EASY) 0.48f else 0.38f
        if (proposerProfile.powerShare >= runawayLimit ||
            (difficulty != RiskBotDifficulty.EASY && proposerProfile.isImminentWinThreat && proposerProfile.playerId == leader?.playerId)
        ) {
            return decline(RiskDiplomacyReason.ALLY_BECAME_LEADER)
        }

        // Strong HARD/MEDIUM leader won't chain itself to a pact unnecessarily
        if (difficulty == RiskBotDifficulty.HARD && (botProfile.isImminentWinThreat || botProfile.powerShare >= 0.46f)) {
            return decline(RiskDiplomacyReason.WINNING_STRIKE)
        }
        if (difficulty == RiskBotDifficulty.MEDIUM && botProfile.powerShare >= 0.48f) {
            return decline(RiskDiplomacyReason.WINNING_STRIKE)
        }

        // Reject weakened card-pinatas unless a 3rd party is about to win
        val isProposerLootPinata = if (state.isRevisedMode()) {
            proposerProfile.totalStars >= 6 && proposerProfile.territories <= 4 && proposerProfile.armies <= 10
        } else {
            proposerProfile.cardsCount >= 3 && proposerProfile.territories <= 4 && proposerProfile.armies <= 10
        }
        if (difficulty != RiskBotDifficulty.EASY && isProposerLootPinata && !commonEnemy.isImminentWinThreat) {
            return decline(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)
        }

        // Betrayal memory
        val betrayedMeRecently = when (difficulty) {
            RiskBotDifficulty.HARD -> state.hasBetrayed(proposer.id, bot.id)
            RiskBotDifficulty.MEDIUM -> state.hasBetrayed(proposer.id, bot.id, withinTurns = 4)
            RiskBotDifficulty.EASY -> state.hasBetrayed(proposer.id, bot.id, withinTurns = 3)
        }
        if (betrayedMeRecently && !commonEnemy.isImminentWinThreat) {
            return decline(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)
        }
        if (difficulty == RiskBotDifficulty.HARD && state.betrayalCountBy(proposer.id) >= 2 && commonEnemy.powerShare < 0.42f) {
            return decline(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL)
        }

        var score = 0
        score += when {
            commonEnemy.isImminentWinThreat -> 38
            commonEnemy.powerShare >= 0.36f -> 26
            commonEnemy.powerShare >= 0.28f -> 14
            commonEnemy.threatScore > botProfile.threatScore * 1.15f -> 10
            else -> -8
        }

        val pressureOnEnemy = borderPressure(state, proposer.id, commonEnemy.playerId)
        score += (pressureOnEnemy * 2).coerceAtMost(18)
        if (sharedBorderCount(state, proposer.id, commonEnemy.playerId) > 0) score += 6

        val mutualBorders = sharedBorderCount(state, bot.id, proposer.id)
        score += (mutualBorders * 3).coerceAtMost(14)

        val botContinents = RiskEngine.controlledContinentsFor(state.territories, bot.id)
        if (botContinents.isNotEmpty()) score += 8

        score += if (proposerProfile.powerShare >= 0.16f) 8 else if (proposerProfile.powerShare < 0.10f) -10 else 0

        val continentPenalty = proposerBlocksContinentPenalty(state, bot.id, proposer.id, difficulty)
        score -= continentPenalty

        score -= state.betrayalCountBy(proposer.id) * 18
        if (difficulty == RiskBotDifficulty.MEDIUM && state.hasBetrayed(proposer.id, bot.id)) {
            score -= 12
        }

        val threshold = when (difficulty) {
            RiskBotDifficulty.EASY -> 8
            RiskBotDifficulty.MEDIUM -> 18
            RiskBotDifficulty.HARD -> 22
        }
        return if (score >= threshold) {
            RiskAction(
                senderId = bot.id,
                actionType = RiskActionTypes.RESPOND_ALLIANCE,
                proposalId = proposal.id,
                accept = true,
                reasonCode = proposal.reasonCode,
            )
        } else {
            decline(proposal.reasonCode)
        }
    }

    /**
     * Proposes at most 1 smart alliance per turn when a rival poses a concrete threat and a capable
     * partner shares leverage against that threat.
     */
    fun chooseAllianceProposal(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
    ): RiskAction? {
        if (state.livingPlayerCount() < 3) return null
        if (state.lastProposalTurnByPlayer[bot.id] == state.turnNumber) return null
        if (state.allianceProposals.any { it.fromPlayerId == bot.id || it.toPlayerId == bot.id }) return null

        val maxPacts = if (difficulty == RiskBotDifficulty.HARD && state.livingPlayerCount() >= 5) 2 else 1
        if (state.alliesOf(bot.id).size >= maxPacts) return null

        val analysis = analyzePowerProfiles(state)
        val botProfile = analysis.profiles[bot.id] ?: return null
        val leader = analysis.leader ?: return null

        // Dominant leader doesn't initiate anti-leader pacts
        if (botProfile.isImminentWinThreat || botProfile.powerShare >= 0.42f) return null
        if (difficulty != RiskBotDifficulty.EASY && leader.playerId == bot.id && botProfile.powerShare >= 0.37f) {
            return null
        }

        // Highest-threat non-allied rival
        val enemy = analysis.ranked.firstOrNull { p ->
            p.playerId != bot.id && !state.areAllied(bot.id, p.playerId)
        } ?: return null

        val threatTriggered = when (difficulty) {
            RiskBotDifficulty.EASY -> enemy.powerShare >= 0.48f || enemy.isImminentWinThreat
            RiskBotDifficulty.MEDIUM -> enemy.powerShare >= 0.38f ||
                enemy.threatScore >= analysis.averageThreat * 1.32f ||
                enemy.claimedObjectivesCount >= 2 ||
                enemy.isImminentWinThreat
            RiskBotDifficulty.HARD -> enemy.powerShare >= 0.34f ||
                enemy.threatScore >= analysis.averageThreat * 1.22f ||
                enemy.isImminentWinThreat ||
                (enemy.playerId == leader.playerId && enemy.continentsHeld >= 1 && enemy.threatScore > botProfile.threatScore * 1.25f)
        }
        if (!threatTriggered) return null

        val killTargetId = secretMissionKillTargetId(state, bot)
        val botHomeCap = if (state.isRevisedMode()) state.capitals[bot.id] else null

        var bestPartnerId: String? = null
        var bestScore = Int.MIN_VALUE

        for (candidate in state.players) {
            if (candidate.isEliminated || candidate.id == bot.id || candidate.id == enemy.playerId) continue
            if (state.areAllied(bot.id, candidate.id)) continue
            if ((state.diplomacyCooldowns["${bot.id}->${candidate.id}"] ?: 0) > state.turnNumber) continue
            if (killTargetId == candidate.id) continue
            if (botHomeCap != null && state.territories[botHomeCap]?.ownerId == candidate.id) continue

            val betrayedBotTooRecently = when (difficulty) {
                RiskBotDifficulty.HARD -> state.hasBetrayed(candidate.id, bot.id)
                RiskBotDifficulty.MEDIUM -> state.hasBetrayed(candidate.id, bot.id, withinTurns = 5)
                RiskBotDifficulty.EASY -> state.hasBetrayed(candidate.id, bot.id, withinTurns = 3)
            }
            if (betrayedBotTooRecently && !enemy.isImminentWinThreat) continue

            val candProfile = analysis.profiles[candidate.id] ?: continue
            var score = when {
                enemy.isImminentWinThreat -> 26
                enemy.powerShare >= 0.40f -> 16
                else -> 10
            }

            val candEnemyPressure = borderPressure(state, candidate.id, enemy.playerId)
            score += (candEnemyPressure * 2).coerceAtMost(22)
            if (sharedBorderCount(state, candidate.id, enemy.playerId) > 0) score += 6

            val mutualBorders = sharedBorderCount(state, bot.id, candidate.id)
            score += (mutualBorders * 3).coerceAtMost(14)

            score -= state.betrayalCountBy(candidate.id) * 16
            score -= if (candProfile.powerShare >= 0.16f) 0 else 8
            if (candProfile.powerShare >= 0.16f) score += 6
            score -= proposerBlocksContinentPenalty(state, bot.id, candidate.id, difficulty)

            if (score > bestScore) {
                bestScore = score
                bestPartnerId = candidate.id
            }
        }

        val threshold = when (difficulty) {
            RiskBotDifficulty.EASY -> 42
            RiskBotDifficulty.MEDIUM -> 28
            RiskBotDifficulty.HARD -> 22
        }
        val chosenPartnerId = bestPartnerId ?: return null
        if (bestScore < threshold) return null

        val reason = when {
            state.isRevisedMode() && (enemy.isImminentWinThreat || enemy.claimedObjectivesCount >= 2) ->
                RiskDiplomacyReason.CONTAIN_OBJECTIVES
            sharedBorderCount(state, bot.id, chosenPartnerId) >= 3 && enemy.powerShare < 0.38f ->
                RiskDiplomacyReason.SECURE_FLANK
            else -> RiskDiplomacyReason.STOP_LEADER
        }

        return RiskAction(
            senderId = bot.id,
            actionType = RiskActionTypes.PROPOSE_ALLIANCE,
            toId = chosenPartnerId,
            targetPlayerId = enemy.playerId,
            reasonCode = reason,
        )
    }

    /**
     * Checks whether [bot] should cleanly dissolve any active alliance before combat (without
     * triggering an unprovoked betrayal attack in the same turn).
     */
    fun chooseAllianceDissolution(
        state: RiskGameState,
        bot: RiskPlayerState,
        difficulty: RiskBotDifficulty,
    ): RiskAction? {
        for (pact in state.alliances) {
            val allyId = pact.partnerOf(bot.id) ?: continue
            val decision = evaluateBetrayalDecision(state, bot, allyId, difficulty, pact)
            if (decision is BetrayalDecision.DissolvePeacefully) {
                return RiskAction(
                    senderId = bot.id,
                    actionType = RiskActionTypes.BREAK_ALLIANCE,
                    toId = allyId,
                    reasonCode = decision.reasonCode,
                )
            }
        }
        return null
    }

    /**
     * Evaluates whether [bot] should keep, peacefully dissolve, or betray an active pact with [allyId]
     * based on objective wins, leadership shifts, border buildup, threat neutralization, or high-EV loot.
     */
    fun evaluateBetrayalDecision(
        state: RiskGameState,
        bot: RiskPlayerState,
        allyId: String,
        difficulty: RiskBotDifficulty,
        knownPact: RiskAlliancePact? = state.allianceBetween(bot.id, allyId),
    ): BetrayalDecision {
        val pact = knownPact ?: return BetrayalDecision.KeepAlliance
        val ally = state.playerById(allyId)
        if (ally == null || ally.isEliminated) {
            return BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.THREAT_NEUTRALIZED)
        }

        val analysis = analyzePowerProfiles(state)
        val botProfile = analysis.profiles[bot.id] ?: return BetrayalDecision.KeepAlliance
        val allyProfile = analysis.profiles[allyId] ?: return BetrayalDecision.KeepAlliance
        val leader = analysis.leader

        // 1. WINNING_STRIKE: Immediate 1-step win, Secret Mission win, Home Capital reclaim, or 3rd Objective clinch
        val winningStrikeProb = bestWinningStrikeOddsAgainst(state, bot, allyId)
        val winningProbGate = when (difficulty) {
            RiskBotDifficulty.HARD -> 0.45f
            RiskBotDifficulty.MEDIUM -> 0.55f
            RiskBotDifficulty.EASY -> 0.70f
        }
        if (winningStrikeProb >= winningProbGate) {
            val directOneStepWin = RiskEngine.territoryCountFor(state, allyId) == 1 && state.livingPlayerCount() == 2
            val isRevisedHomeWin = state.isRevisedMode() && bot.claimedObjectiveIds.size >= 3 && !RiskEngine.controlsHomeCapital(state, bot.id)
            if (difficulty != RiskBotDifficulty.EASY || directOneStepWin || isRevisedHomeWin) {
                return BetrayalDecision.BetrayNow(RiskDiplomacyReason.WINNING_STRIKE, tacticalBonus = 95)
            }
        }

        // 2. ALLY_BECAME_LEADER: Pact partner overtook the board as the dominant threat
        val leaderShareGate = when (difficulty) {
            RiskBotDifficulty.HARD -> 0.38f
            RiskBotDifficulty.MEDIUM -> 0.43f
            RiskBotDifficulty.EASY -> 0.52f
        }
        val allyIsRunaway = allyProfile.playerId == leader?.playerId && (
            allyProfile.powerShare >= leaderShareGate ||
                allyProfile.isImminentWinThreat ||
                (allyProfile.continentsHeld >= 2 && allyProfile.threatScore > botProfile.threatScore * 1.45f)
            )
        if (allyIsRunaway) {
            val counterGate = when (difficulty) {
                RiskBotDifficulty.HARD -> 0.50f
                RiskBotDifficulty.MEDIUM -> 0.58f
                RiskBotDifficulty.EASY -> 0.68f
            }
            val bestHit = bestAttackOddsBetween(state, bot, allyId)
            if (bestHit >= counterGate) {
                return BetrayalDecision.BetrayNow(RiskDiplomacyReason.ALLY_BECAME_LEADER, tacticalBonus = 55)
            }
            if (difficulty == RiskBotDifficulty.HARD || (difficulty == RiskBotDifficulty.MEDIUM && allyProfile.powerShare >= 0.48f)) {
                return BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.ALLY_BECAME_LEADER)
            }
        }

        // 3. BORDER_BUILDUP: HARD commanders preemptively counter an ally massing exclusively on their border
        if (difficulty == RiskBotDifficulty.HARD && detectSuspiciousBuildup(state, bot.id, allyId)) {
            val bestHit = bestAttackOddsBetween(state, bot, allyId)
            return if (bestHit >= 0.62f) {
                BetrayalDecision.BetrayNow(RiskDiplomacyReason.BORDER_BUILDUP, tacticalBonus = 42)
            } else {
                BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.BORDER_BUILDUP)
            }
        }

        // Defer voluntary pivots until after the turn the pact was formed
        if (state.turnNumber <= pact.formedTurn) {
            return BetrayalDecision.KeepAlliance
        }

        val thirdPartyImminentOrDominant = analysis.ranked.any { other ->
            other.playerId != bot.id &&
                other.playerId != allyId &&
                (other.isImminentWinThreat || (other.powerShare >= 0.42f && other.threatScore > botProfile.threatScore * 1.12f))
        }

        // 4. BOXED_IN / THREAT_NEUTRALIZED
        val hasViableNonAllyTargets = hasAnyAttackableNonAllyTarget(state, bot)
        if (!hasViableNonAllyTargets) {
            return if (difficulty != RiskBotDifficulty.EASY && bestAttackOddsBetween(state, bot, allyId) >= 0.60f) {
                BetrayalDecision.BetrayNow(RiskDiplomacyReason.BOXED_IN, tacticalBonus = 30)
            } else {
                BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.BOXED_IN)
            }
        }

        val pactTargetProfile = pact.targetPlayerId?.let { analysis.profiles[it] }
        val threatNeutralized = !thirdPartyImminentOrDominant && (
            pactTargetProfile == null ||
                (pactTargetProfile.powerShare < 0.16f && !pactTargetProfile.isImminentWinThreat && pactTargetProfile.continentsHeld == 0)
            )
        if (threatNeutralized) {
            if (difficulty == RiskBotDifficulty.EASY) {
                return if (state.turnNumber >= pact.formedTurn + 2) {
                    BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.THREAT_NEUTRALIZED)
                } else {
                    BetrayalDecision.KeepAlliance
                }
            }
            if (allyBlocksImportantCompletion(state, bot, allyId, maxMissing = 2) && bestAttackOddsBetween(state, bot, allyId) >= 0.65f) {
                return BetrayalDecision.BetrayNow(RiskDiplomacyReason.THREAT_NEUTRALIZED, tacticalBonus = 36)
            }
            return BetrayalDecision.DissolvePeacefully(RiskDiplomacyReason.THREAT_NEUTRALIZED)
        }

        // 5. OPPORTUNISTIC_BETRAYAL: Never backstab while a 3rd party needs containing
        if (thirdPartyImminentOrDominant) {
            return BetrayalDecision.KeepAlliance
        }

        // Crippled ally carrying 3+ cards or 6+ stars
        val allyIsWeakPinata = allyProfile.territories <= 3 && allyProfile.armies <= 8 && (
            if (state.isRevisedMode()) allyProfile.totalStars >= 6 else allyProfile.cardsCount >= 3
            )
        if (difficulty != RiskBotDifficulty.EASY && allyIsWeakPinata && bestAttackOddsBetween(state, bot, allyId) >= 0.68f) {
            return BetrayalDecision.BetrayNow(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL, tacticalBonus = 60)
        }

        // HARD opportunism: weaker ally leaves a high-value continent completion (+3), Capital, or objective open
        if (difficulty == RiskBotDifficulty.HARD &&
            allyProfile.threatScore < botProfile.threatScore * 0.85f &&
            allyExposesHighValueFinish(state, bot, allyId, minWinProb = 0.72f)
        ) {
            return BetrayalDecision.BetrayNow(RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL, tacticalBonus = 40)
        }

        return BetrayalDecision.KeepAlliance
    }

    private fun resolveCommonEnemyProfile(
        state: RiskGameState,
        analysis: PowerAnalysis,
        botId: String,
        proposerId: String,
        requestedTargetId: String?,
    ): PlayerPowerProfile? {
        val explicit = requestedTargetId?.takeIf { tid ->
            tid != botId && tid != proposerId && analysis.profiles[tid] != null
        }?.let { analysis.profiles[it] }
        if (explicit != null) return explicit

        return analysis.ranked.firstOrNull { p ->
            p.playerId != botId && p.playerId != proposerId && !state.areAllied(botId, p.playerId)
        } ?: analysis.ranked.firstOrNull { p ->
            p.playerId != botId && p.playerId != proposerId
        }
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
        proposerId: String,
        difficulty: RiskBotDifficulty,
    ): Int {
        var maxPenalty = 0
        for (cont in RiskContinent.entries) {
            val defs = RiskWorldAtlas.territoriesByContinent[cont].orEmpty()
            val missing = defs.filter { state.territories[it.id]?.ownerId != botId }
            if (missing.isEmpty()) continue
            val heldByProposer = missing.count { state.territories[it.id]?.ownerId == proposerId }
            if (heldByProposer == 0) continue
            val penalty = when {
                missing.size == 1 && heldByProposer == 1 -> 22
                missing.size <= 2 && heldByProposer == missing.size -> if (difficulty == RiskBotDifficulty.HARD) 16 else 10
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

    private fun hasAnyAttackableNonAllyTarget(state: RiskGameState, bot: RiskPlayerState): Boolean {
        for (origin in state.territories.values) {
            if (origin.ownerId != bot.id || origin.armies < 2) continue
            for (tid in RiskEngine.validAttackTargets(state, bot.id, origin.territoryId)) {
                val owner = state.territories[tid]?.ownerId ?: continue
                if (!state.areAllied(bot.id, owner)) return true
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
