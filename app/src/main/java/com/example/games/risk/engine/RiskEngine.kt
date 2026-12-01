package com.example.games.risk.engine

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionOutcome
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskPendingOccupy
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskReinforcementPlacement
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskVictoryMode
import java.util.UUID
import kotlin.random.Random

/**
 * Pure, deterministic Risk: Global Conquest rules engine.
 * Covers:
 * - 2-6 player setup (Auto-Deal or Classic Manual Claim Draft)
 * - Classic reinforcement formula (max(3, territories / 3) + controlled Continent bonuses)
 * - Classic escalating Territory Card trade-ins (4, 6, 8, 10, 12, 15, 20, 25...) + matching +2 bonus
 * - Mandatory trade-in at 5+ cards & mid-turn spoils trade-in at 6+ cards
 * - Manual dice volley combat (1-3 atk vs 1-2 def, ties go to defender) + Auto-Blitz
 * - Post-conquest troop occupation + elimination spoils
 * - Contiguous-empire BFS Fortify
 * - World Domination and Secret Missions victory evaluation
 */
object RiskEngine {

    const val MAX_HAND_BEFORE_FORCED_TRADE = 5
    const val MATCHING_CARD_TERRITORY_BONUS = 2
    const val RECONNECT_GRACE_MS = 90_000L // 1 minute 30 seconds
    const val BOT_REASON_DISCONNECT_TIMEOUT = "DISCONNECT_TIMEOUT"
    const val BOT_REASON_HOST_KICKED = "HOST_KICKED"

    fun startingArmiesPerPlayer(playerCount: Int): Int = when (playerCount.coerceIn(2, 6)) {
        2 -> 40
        3 -> 35
        4 -> 30
        5 -> 25
        else -> 20
    }

    /**
     * Classic escalating Risk set bonus ladder:
     * Set #1 -> 4, #2 -> 6, #3 -> 8, #4 -> 10, #5 -> 12, #6 -> 15, #7 -> 20, #8 -> 25, ... (+5 each)
     */
    fun nextCardSetBonus(setsAlreadyTraded: Int): Int {
        val nextIndex = setsAlreadyTraded + 1
        return when (nextIndex) {
            1 -> 4
            2 -> 6
            3 -> 8
            4 -> 10
            5 -> 12
            else -> 15 + (nextIndex - 6) * 5
        }
    }

    fun createNewMatch(
        seats: List<LobbySeat>,
        mode: GameMode,
        victoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
        setupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
        defaultBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
        sessionId: String = "risk_${UUID.randomUUID().toString().take(8)}",
        random: Random = Random.Default,
    ): RiskGameState {
        require(seats.size in 2..6) { "Risk supports 2 to 6 players." }
        val startArmies = startingArmiesPerPlayer(seats.size)
        val shuffledMissions = RiskWorldAtlas.secretMissions.shuffled(random)
        val cardDeck = RiskWorldAtlas.buildStandardCardDeck().shuffled(random)

        val basePlayers = seats.mapIndexed { idx, seat ->
            val resolvedDifficulty = seat.botDifficulty?.let { RiskBotDifficulty.fromNameSafe(it).name }
                ?: defaultBotDifficulty.name
            RiskPlayerState(
                id = seat.id,
                name = seat.name.ifBlank { "Commander ${idx + 1}" },
                colorIndex = seat.colorIndex.coerceIn(0, 5),
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                botDifficulty = resolvedDifficulty,
                originalHumanSeat = !seat.isBot,
                reinforcementsRemaining = startArmies,
                secretMissionId = if (victoryMode == RiskVictoryMode.SECRET_MISSIONS) {
                    shuffledMissions[idx % shuffledMissions.size].id
                } else null,
            )
        }

        if (setupStyle == RiskSetupStyle.MANUAL_DRAFT) {
            val emptyTerritories = RiskWorldAtlas.territories.associate { t ->
                t.id to RiskTerritoryState(territoryId = t.id, ownerId = null, armies = 0)
            }
            return RiskGameState(
                sessionId = sessionId,
                mode = mode.name,
                victoryMode = victoryMode.name,
                setupStyle = setupStyle.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                phase = RiskPhase.SETUP_CLAIM.name,
                revision = 1,
                players = basePlayers,
                territories = emptyTerritories,
                cardDeck = cardDeck,
                defaultBotDifficulty = defaultBotDifficulty.name,
                battleLog = listOf(
                    RiskLogEntry(
                        id = "log_start",
                        turn = 1,
                        summary = "Classic Draft started — claim unclaimed territories around the globe.",
                        category = "INFO",
                    )
                ),
            )
        }

        // AUTO_DEAL: deal all 42 territories round-robin with 1 army each, then distribute
        // remaining starting armies evenly across each player's territories so Turn 1 opens directly in REINFORCE!
        val shuffledTerritoryIds = RiskWorldAtlas.territories.map { it.id }.shuffled(random)
        val territoriesMap = mutableMapOf<String, RiskTerritoryState>()
        val remainingPool = basePlayers.associate { it.id to startArmies }.toMutableMap()

        shuffledTerritoryIds.forEachIndexed { idx, tid ->
            val owner = basePlayers[idx % basePlayers.size]
            territoriesMap[tid] = RiskTerritoryState(territoryId = tid, ownerId = owner.id, armies = 1)
            remainingPool[owner.id] = ((remainingPool[owner.id] ?: 0) - 1).coerceAtLeast(0)
        }

        for (p in basePlayers) {
            val ownedIds = territoriesMap.values.filter { it.ownerId == p.id }.map { it.territoryId }
            var left = remainingPool[p.id] ?: 0
            while (left > 0 && ownedIds.isNotEmpty()) {
                val pickId = ownedIds[random.nextInt(ownedIds.size)]
                val cur = territoriesMap[pickId]!!
                territoriesMap[pickId] = cur.copy(armies = cur.armies + 1)
                left--
            }
        }

        val initialPlayers = basePlayers.mapIndexed { idx, p ->
            val controlledContinents = controlledContinentsFor(territoriesMap, p.id).size
            val turnReinforcements = if (idx == 0) {
                calculateTurnReinforcements(territoriesMap, p.id).total
            } else 0
            p.copy(
                reinforcementsRemaining = turnReinforcements,
                continentsHeldPeak = controlledContinents,
            )
        }

        return RiskGameState(
            sessionId = sessionId,
            mode = mode.name,
            victoryMode = victoryMode.name,
            setupStyle = setupStyle.name,
            turnNumber = 1,
            activePlayerIndex = 0,
            phase = RiskPhase.REINFORCE.name,
            revision = 1,
            players = initialPlayers,
            territories = territoriesMap,
            cardDeck = cardDeck,
            defaultBotDifficulty = defaultBotDifficulty.name,
            battleLog = listOf(
                RiskLogEntry(
                    id = "log_start",
                    turn = 1,
                    summary = "${initialPlayers.first().name} takes command for Turn 1.",
                    category = "INFO",
                )
            ),
        )
    }

    data class ReinforcementBreakdown(
        val baseFromTerritories: Int,
        val continentBonuses: Map<RiskContinent, Int>,
    ) {
        val continentTotal: Int get() = continentBonuses.values.sum()
        val total: Int get() = baseFromTerritories + continentTotal
    }

    fun calculateTurnReinforcements(
        territories: Map<String, RiskTerritoryState>,
        playerId: String,
    ): ReinforcementBreakdown {
        val ownedCount = territories.values.count { it.ownerId == playerId }
        val base = (ownedCount / 3).coerceAtLeast(3)
        val continents = controlledContinentsFor(territories, playerId)
            .associateWith { it.bonusArmies }
        return ReinforcementBreakdown(baseFromTerritories = base, continentBonuses = continents)
    }

    fun controlledContinentsFor(
        territories: Map<String, RiskTerritoryState>,
        playerId: String,
    ): List<RiskContinent> {
        return RiskContinent.entries.filter { continent ->
            val defs = RiskWorldAtlas.territoriesByContinent[continent].orEmpty()
            defs.isNotEmpty() && defs.all { def -> territories[def.id]?.ownerId == playerId }
        }
    }

    fun territoryCountFor(state: RiskGameState, playerId: String): Int =
        state.territories.values.count { it.ownerId == playerId }

    fun totalArmiesFor(state: RiskGameState, playerId: String): Int =
        state.territories.values.filter { it.ownerId == playerId }.sumOf { it.armies }

    fun isValidCardSet(cards: List<RiskCard>): Boolean {
        if (cards.size != 3) return false
        val types = cards.map { it.typeEnum() }
        val wildCount = types.count { it == RiskCardType.WILD }
        if (wildCount >= 1) return true
        val nonWild = types.filter { it != RiskCardType.WILD }
        val distinct = nonWild.toSet()
        return distinct.size == 1 || distinct.size == 3
    }

    fun findBestTradeableSet(cards: List<RiskCard>, ownedTerritoryIds: Set<String>): List<RiskCard>? {
        if (cards.size < 3) return null
        var bestSet: List<RiskCard>? = null
        var bestScore = -1
        for (i in 0 until cards.size - 2) {
            for (j in i + 1 until cards.size - 1) {
                for (k in j + 1 until cards.size) {
                    val candidate = listOf(cards[i], cards[j], cards[k])
                    if (isValidCardSet(candidate)) {
                        val hasOwnedMatch = candidate.any { it.territoryId != null && it.territoryId in ownedTerritoryIds }
                        val wildPenalty = candidate.count { it.typeEnum() == RiskCardType.WILD }
                        val score = (if (hasOwnedMatch) 10 else 0) - wildPenalty
                        if (score > bestScore) {
                            bestScore = score
                            bestSet = candidate
                        }
                    }
                }
            }
        }
        return bestSet
    }

    /**
     * Returns all friendly territory IDs reachable from [fromTerritoryId] through
     * contiguous territories owned by [playerId] (excluding [fromTerritoryId]).
     */
    fun reachableFortifyTargets(
        state: RiskGameState,
        playerId: String,
        fromTerritoryId: String,
    ): Set<String> {
        val origin = state.territories[fromTerritoryId] ?: return emptySet()
        if (origin.ownerId != playerId || origin.armies < 2) return emptySet()
        val visited = mutableSetOf(fromTerritoryId)
        val queue = ArrayDeque<String>()
        queue.add(fromTerritoryId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val neighbors = RiskWorldAtlas.byId[cur]?.neighbors.orEmpty()
            for (n in neighbors) {
                if (n !in visited && state.territories[n]?.ownerId == playerId) {
                    visited.add(n)
                    queue.add(n)
                }
            }
        }
        visited.remove(fromTerritoryId)
        return visited
    }

    fun validAttackTargets(state: RiskGameState, playerId: String, fromTerritoryId: String): List<String> {
        val origin = state.territories[fromTerritoryId] ?: return emptyList()
        if (origin.ownerId != playerId || origin.armies < 2) return emptyList()
        return RiskWorldAtlas.byId[fromTerritoryId]?.neighbors.orEmpty().filter { nId ->
            val target = state.territories[nId]
            target != null && target.ownerId != null && target.ownerId != playerId
        }
    }

    fun applyAction(
        state: RiskGameState,
        action: RiskAction,
        random: Random = Random.Default,
    ): RiskActionOutcome {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Match is already finished.")
        }
        val active = state.activePlayer()
            ?: return RiskActionOutcome(state, accepted = false, errorMessage = "No active player.")
        if (action.senderId.isNotBlank() && action.senderId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "It is ${active.name}'s turn.")
        }

        return when (action.actionType) {
            RiskActionTypes.CLAIM_TERRITORY -> handleClaimTerritory(state, active, action.territoryId)
            RiskActionTypes.PLACE_TROOPS -> handlePlaceTroops(state, active, action.territoryId, action.count, action.autoFinalize)
            RiskActionTypes.UNDO_REINFORCE -> handleUndoReinforce(state, active, undoAll = action.count < 0)
            RiskActionTypes.CONFIRM_REINFORCE -> handleConfirmReinforce(state, active)
            RiskActionTypes.TRADE_CARDS -> handleTradeCards(state, active, action.cardIds)
            RiskActionTypes.ATTACK -> handleAttack(
                state = state,
                active = active,
                fromId = action.fromId,
                toId = action.toId,
                requestedDice = action.attackDice,
                blitz = false,
                stopAt = 1,
                random = random,
                manualAttackerDice = action.manualAttackerDice,
                manualDefenderDice = action.manualDefenderDice,
            )
            RiskActionTypes.BLITZ -> handleAttack(
                state = state,
                active = active,
                fromId = action.fromId,
                toId = action.toId,
                requestedDice = action.attackDice,
                blitz = true,
                stopAt = action.stopAtArmies,
                random = random,
            )
            RiskActionTypes.OCCUPY -> handleOccupy(state, active, action.count)
            RiskActionTypes.END_ATTACK -> handleEndAttack(state, active)
            RiskActionTypes.FORTIFY -> handleFortify(state, active, action.fromId, action.toId, action.count)
            RiskActionTypes.SKIP_FORTIFY, RiskActionTypes.END_TURN -> handleEndTurn(state, active, random)
            else -> RiskActionOutcome(state, accepted = false, errorMessage = "Unknown Risk action: ${action.actionType}")
        }
    }

    private fun handleClaimTerritory(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.SETUP_CLAIM) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in territory claim phase.")
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select a territory.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != null) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Territory is already claimed.")
        }
        if (active.reinforcementsRemaining <= 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No armies remaining to place.")
        }

        val updatedTerritories = state.territories + (tId to tState.copy(ownerId = active.id, armies = 1))
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = p.reinforcementsRemaining - 1) else p
        }
        val allClaimed = updatedTerritories.values.none { it.ownerId == null }
        val nextIndex = nextLivingPlayerIndex(updatedPlayers, state.activePlayerIndex)
        val nextPhase = when {
            !allClaimed -> RiskPhase.SETUP_CLAIM
            updatedPlayers.any { it.reinforcementsRemaining > 0 } -> RiskPhase.SETUP_REINFORCE
            else -> RiskPhase.REINFORCE
        }

        val finalPlayers = if (nextPhase == RiskPhase.REINFORCE) {
            val firstTurnIdx = 0
            val bonus = calculateTurnReinforcements(updatedTerritories, updatedPlayers[firstTurnIdx].id).total
            updatedPlayers.mapIndexed { idx, p ->
                if (idx == firstTurnIdx) p.copy(reinforcementsRemaining = bonus) else p
            }
        } else updatedPlayers

        val nextState = state.copy(
            territories = updatedTerritories,
            players = finalPlayers,
            activePlayerIndex = if (nextPhase == RiskPhase.REINFORCE) 0 else nextIndex,
            phase = nextPhase.name,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} claimed ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (+1 army).",
                "REINFORCE",
            ),
        )
        return RiskActionOutcome(nextState)
    }

    private fun handlePlaceTroops(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
        requestedCount: Int,
        autoFinalize: Boolean = true,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        if (phase != RiskPhase.REINFORCE && phase != RiskPhase.SETUP_REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot deploy troops during $phase.")
        }
        if (phase == RiskPhase.REINFORCE && active.cards.size >= MAX_HAND_BEFORE_FORCED_TRADE) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "You hold ${active.cards.size} War Cards — trade a set before deploying!",
            )
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Choose an owned territory.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You can only reinforce your own territories.")
        }
        if (active.reinforcementsRemaining <= 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No reinforcements remaining.")
        }

        val countToPlace = if (phase == RiskPhase.SETUP_REINFORCE) {
            1
        } else {
            requestedCount.coerceIn(1, active.reinforcementsRemaining)
        }

        val updatedTerritories = state.territories + (tId to tState.copy(armies = tState.armies + countToPlace))
        val remaining = active.reinforcementsRemaining - countToPlace
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = remaining) else p
        }

        if (phase == RiskPhase.SETUP_REINFORCE) {
            val setupLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} reinforced ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (+1 setup army).",
                "REINFORCE",
            )
            val anyLeft = updatedPlayers.any { it.reinforcementsRemaining > 0 }
            if (!anyLeft) {
                val firstBonus = calculateTurnReinforcements(updatedTerritories, updatedPlayers.first().id).total
                val readyPlayers = updatedPlayers.mapIndexed { idx, p ->
                    if (idx == 0) p.copy(reinforcementsRemaining = firstBonus) else p
                }
                return RiskActionOutcome(
                    state.copy(
                        territories = updatedTerritories,
                        players = readyPlayers,
                        activePlayerIndex = 0,
                        phase = RiskPhase.REINFORCE.name,
                        revision = state.revision + 1,
                        turnReinforcements = emptyList(),
                        battleLog = appendLog(
                            setupLog,
                            state.turnNumber,
                            "Setup complete — ${readyPlayers.first().name} receives +$firstBonus Turn 1 reinforcements.",
                            "INFO",
                        ),
                    )
                )
            }
            // Advance to next player who still has setup armies left
            var idx = (state.activePlayerIndex + 1) % updatedPlayers.size
            repeat(updatedPlayers.size) {
                if (updatedPlayers[idx].reinforcementsRemaining > 0) return@repeat
                idx = (idx + 1) % updatedPlayers.size
            }
            return RiskActionOutcome(
                state.copy(
                    territories = updatedTerritories,
                    players = updatedPlayers,
                    activePlayerIndex = idx,
                    revision = state.revision + 1,
                    battleLog = setupLog,
                )
            )
        }

        // Standard REINFORCE phase
        val shouldAdvance = remaining == 0 && autoFinalize
        val nextPhase = if (shouldAdvance) RiskPhase.ATTACK else RiskPhase.REINFORCE
        val updatedHistory = if (shouldAdvance) {
            emptyList()
        } else {
            state.turnReinforcements + RiskReinforcementPlacement(territoryId = tId, count = countToPlace)
        }
        val nextState = state.copy(
            territories = updatedTerritories,
            players = updatedPlayers,
            phase = nextPhase.name,
            revision = state.revision + 1,
            turnReinforcements = updatedHistory,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} deployed +$countToPlace to ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (${tState.armies + countToPlace} total).",
                "REINFORCE",
            ),
        )
        return RiskActionOutcome(nextState)
    }

    private fun handleUndoReinforce(
        state: RiskGameState,
        active: RiskPlayerState,
        undoAll: Boolean,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Undo is only available during Reinforce phase.")
        }
        if (state.turnReinforcements.isEmpty()) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No reinforcement placements to undo.")
        }

        val toRevert = if (undoAll) state.turnReinforcements else listOf(state.turnReinforcements.last())
        val remainingHistory = if (undoAll) emptyList() else state.turnReinforcements.dropLast(1)

        val mutableTerritories = state.territories.toMutableMap()
        var totalRestored = 0
        for (placement in toRevert.asReversed()) {
            val cur = mutableTerritories[placement.territoryId]
                ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot revert unknown territory.")
            if (cur.ownerId != active.id || cur.armies - placement.count < 1) {
                return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot undo troop placement below 1 army.")
            }
            mutableTerritories[placement.territoryId] = cur.copy(armies = cur.armies - placement.count)
            totalRestored += placement.count
        }

        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = p.reinforcementsRemaining + totalRestored) else p
        }
        val logText = if (undoAll) {
            "${active.name} reverted all $totalRestored reinforcement armies for this turn."
        } else {
            val last = toRevert.first()
            val tName = RiskWorldAtlas.byId[last.territoryId]?.nameEn ?: last.territoryId
            "${active.name} undid +${last.count} reinforcement on $tName."
        }
        return RiskActionOutcome(
            state.copy(
                territories = mutableTerritories,
                players = updatedPlayers,
                turnReinforcements = remainingHistory,
                revision = state.revision + 1,
                battleLog = appendLog(state.battleLog, state.turnNumber, logText, "REINFORCE"),
            )
        )
    }

    private fun handleConfirmReinforce(
        state: RiskGameState,
        active: RiskPlayerState,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Reinforce phase.")
        }
        if (active.cards.size >= MAX_HAND_BEFORE_FORCED_TRADE) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "You hold ${active.cards.size} War Cards — trade a set before attacking!",
            )
        }
        if (active.reinforcementsRemaining > 0) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "Deploy all ${active.reinforcementsRemaining} remaining armies before attacking.",
            )
        }
        return RiskActionOutcome(
            state.copy(
                phase = RiskPhase.ATTACK.name,
                turnReinforcements = emptyList(),
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    state.turnNumber,
                    "${active.name} finalized reinforcements and opened Attack phase.",
                    "INFO",
                ),
            )
        )
    }

    private fun handleTradeCards(
        state: RiskGameState,
        active: RiskPlayerState,
        cardIds: List<String>,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        val midTurnForcedTrade = phase == RiskPhase.ATTACK && active.cards.size >= 6
        if (phase != RiskPhase.REINFORCE && !midTurnForcedTrade) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Trade cards during Reinforce phase.")
        }
        val distinctIds = cardIds.distinct()
        if (distinctIds.size != 3) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Select exactly 3 War Cards.")
        }
        val chosen = distinctIds.mapNotNull { id -> active.cards.firstOrNull { it.id == id } }
        if (chosen.size != 3 || !isValidCardSet(chosen)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Cards must be 3 of a kind or 1 of each type.")
        }

        val setBonus = nextCardSetBonus(state.setsTradedCount)
        // Classic rule: if player owns a territory depicted on one of the traded cards, +2 armies on that territory
        val matchingTerritoryId = chosen.firstOrNull { c ->
            c.territoryId != null && state.territories[c.territoryId]?.ownerId == active.id
        }?.territoryId

        val updatedTerritories = if (matchingTerritoryId != null) {
            val cur = state.territories[matchingTerritoryId]!!
            state.territories + (matchingTerritoryId to cur.copy(armies = cur.armies + MATCHING_CARD_TERRITORY_BONUS))
        } else {
            state.territories
        }

        val remainingHand = active.cards.filterNot { it.id in distinctIds }
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) {
                p.copy(
                    cards = remainingHand,
                    reinforcementsRemaining = p.reinforcementsRemaining + setBonus,
                    cardSetsTraded = p.cardSetsTraded + 1,
                )
            } else p
        }

        val matchNote = if (matchingTerritoryId != null) {
            " (+$MATCHING_CARD_TERRITORY_BONUS on ${RiskWorldAtlas.byId[matchingTerritoryId]?.nameEn})"
        } else ""

        // If this was a mid-turn forced spoils trade during ATTACK, temporarily step to REINFORCE to place spoils
        val nextPhase = if (midTurnForcedTrade && remainingHand.size < MAX_HAND_BEFORE_FORCED_TRADE) {
            RiskPhase.REINFORCE
        } else phase

        val nextState = state.copy(
            territories = updatedTerritories,
            players = updatedPlayers,
            discardPile = state.discardPile + chosen,
            setsTradedCount = state.setsTradedCount + 1,
            phase = nextPhase.name,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} traded a War Card set for +$setBonus armies$matchNote.",
                "CARD",
            ),
        )
        return RiskActionOutcome(nextState, cardSetTraded = true)
    }

    private fun handleAttack(
        state: RiskGameState,
        active: RiskPlayerState,
        fromId: String?,
        toId: String?,
        requestedDice: Int,
        blitz: Boolean,
        stopAt: Int,
        random: Random,
        manualAttackerDice: List<Int> = emptyList(),
        manualDefenderDice: List<Int> = emptyList(),
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Attacks are only allowed in Attack phase.")
        }
        if (active.cards.size >= 6) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You hold ${active.cards.size} War Cards — trade a set first!")
        }
        val fId = fromId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select attacking territory.")
        val tId = toId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select target enemy territory.")
        if (!RiskWorldAtlas.areNeighbors(fId, tId)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Territories are not adjacent.")
        }

        val fromState = state.territories[fId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid origin.")
        val toState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid target.")
        if (fromState.ownerId != active.id || fromState.armies < 2) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Need at least 2 armies to attack.")
        }
        val defenderId = toState.ownerId
        if (defenderId == null || defenderId == active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Target must be an enemy territory.")
        }

        val usingManualDice = !blitz && (manualAttackerDice.isNotEmpty() || manualDefenderDice.isNotEmpty())
        if (usingManualDice) {
            val maxAtkDice = (fromState.armies - 1).coerceIn(1, 3)
            val expectedDefDice = toState.armies.coerceIn(1, 2)
            if (manualAttackerDice.size !in 1..maxAtkDice || manualAttackerDice.any { it !in 1..6 }) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Enter 1–$maxAtkDice attacker dice with values 1–6.",
                )
            }
            if (manualDefenderDice.size != expectedDefDice || manualDefenderDice.any { it !in 1..6 }) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Enter $expectedDefDice defender dice with values 1–6.",
                )
            }
        }

        var atkArmies = fromState.armies
        var defArmies = toState.armies
        var totalAtkLosses = 0
        var totalDefLosses = 0
        var lastAtkDice = emptyList<Int>()
        var lastDefDice = emptyList<Int>()
        var rounds = 0
        val minKeep = stopAt.coerceIn(1, atkArmies - 1)

        do {
            val atkRoll: List<Int>
            val defRoll: List<Int>
            if (usingManualDice) {
                atkRoll = manualAttackerDice.sortedDescending()
                defRoll = manualDefenderDice.sortedDescending()
            } else {
                val atkDiceCount = if (blitz) {
                    (atkArmies - minKeep).coerceIn(1, 3)
                } else {
                    requestedDice.coerceIn(1, (atkArmies - 1).coerceAtMost(3))
                }
                val defDiceCount = defArmies.coerceIn(1, 2)
                atkRoll = List(atkDiceCount) { random.nextInt(1, 7) }.sortedDescending()
                defRoll = List(defDiceCount) { random.nextInt(1, 7) }.sortedDescending()
            }
            lastAtkDice = atkRoll
            lastDefDice = defRoll
            rounds++

            val pairs = minOf(atkRoll.size, defRoll.size)
            for (i in 0 until pairs) {
                if (atkRoll[i] > defRoll[i]) {
                    defArmies--
                    totalDefLosses++
                } else {
                    atkArmies--
                    totalAtkLosses++
                }
            }
        } while (blitz && defArmies > 0 && atkArmies > minKeep)

        val conquered = defArmies <= 0
        val battleReport = RiskBattleReport(
            attackerId = active.id,
            defenderId = defenderId,
            fromTerritoryId = fId,
            toTerritoryId = tId,
            attackerDice = lastAtkDice,
            defenderDice = lastDefDice,
            attackerLosses = totalAtkLosses,
            defenderLosses = totalDefLosses,
            conquered = conquered,
            wasBlitz = blitz,
            roundsFought = rounds,
        )

        val fromName = RiskWorldAtlas.byId[fId]?.nameEn ?: fId
        val toName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId
        val diceSummary = "[${lastAtkDice.joinToString(",")}] vs [${lastDefDice.joinToString(",")}]"

        if (!conquered) {
            val updatedTerritories = state.territories + mapOf(
                fId to fromState.copy(armies = atkArmies),
                tId to toState.copy(armies = defArmies),
            )
            val summary = when {
                blitz -> "${active.name} Quick-Blitzed $toName from $fromName ($rounds rounds, last $diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
                usingManualDice -> "${active.name} attacked $toName from $fromName (Manual $diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
                else -> "${active.name} attacked $toName from $fromName ($diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
            }
            val nextState = state.copy(
                territories = updatedTerritories,
                lastBattleReport = battleReport,
                revision = state.revision + 1,
                battleLog = appendLog(state.battleLog, state.turnNumber, summary, "BATTLE"),
            )
            return RiskActionOutcome(nextState, battleReport = battleReport)
        }

        // Conquered!
        val minAdvance = lastAtkDice.size.coerceAtMost((atkArmies - 1).coerceAtLeast(1))
        val maxAdvance = (atkArmies - 1).coerceAtLeast(1)

        // Update territories immediately to new owner with 0 pending occupation if choice exists,
        // or auto-move if minAdvance == maxAdvance!
        val autoMoveAll = minAdvance == maxAdvance
        val movedNow = if (autoMoveAll) maxAdvance else minAdvance
        val tempTerritories = state.territories + mapOf(
            fId to fromState.copy(armies = atkArmies - movedNow),
            tId to toState.copy(ownerId = active.id, armies = movedNow),
        )

        // Check if defender was eliminated!
        val defenderStillAlive = tempTerritories.values.any { it.ownerId == defenderId }
        val defenderState = state.playerById(defenderId)
        val spoilsCards = if (!defenderStillAlive && defenderState != null) defenderState.cards else emptyList()

        val controlledNow = controlledContinentsFor(tempTerritories, active.id).size
        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                active.id -> p.copy(
                    cards = p.cards + spoilsCards,
                    territoriesConquered = p.territoriesConquered + 1,
                    battlesWon = p.battlesWon + 1,
                    continentsHeldPeak = maxOf(p.continentsHeldPeak, controlledNow),
                )
                defenderId -> if (!defenderStillAlive) {
                    p.copy(isEliminated = true, cards = emptyList(), eliminatedByPlayerId = active.id)
                } else p
                else -> p
            }
        }

        val logMsg = buildString {
            append("${active.name} conquered $toName from $fromName")
            if (blitz && rounds > 1) append(" in a $rounds-round Quick-Blitz")
            append(" ($diceSummary, -$totalAtkLosses atk, -$totalDefLosses def)!")
            if (!defenderStillAlive && defenderState != null) {
                append(" ${defenderState.name} eliminated")
                if (spoilsCards.isNotEmpty()) append(" (+${spoilsCards.size} War Cards)")
                append("!")
            }
        }

        val baseConquestState = state.copy(
            territories = tempTerritories,
            players = updatedPlayers,
            conqueredTerritoryThisTurn = true,
            lastBattleReport = battleReport,
            revision = state.revision + 1,
            battleLog = appendLog(state.battleLog, state.turnNumber, logMsg, "CONQUEST"),
        )

        // Check immediate Victory before asking for occupation slider!
        val victory = checkVictory(baseConquestState, active.id)
        if (victory != null) {
            val wonState = baseConquestState.copy(
                phase = RiskPhase.GAME_OVER.name,
                pendingOccupy = null,
                winnerId = victory.winnerId,
                winReasonEn = victory.reasonEn,
                winReasonFa = victory.reasonFa,
                battleLog = appendLog(baseConquestState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
            )
            return RiskActionOutcome(
                state = wonState,
                battleReport = battleReport,
                territoryConqueredId = tId,
                newlyFinished = true,
            )
        }

        val finalState = if (autoMoveAll) {
            baseConquestState.copy(
                phase = RiskPhase.ATTACK.name,
                pendingOccupy = null,
            )
        } else {
            // Revert temp movedNow back to hold in pendingOccupy until player slides
            val preOccupyTerritories = state.territories + mapOf(
                fId to fromState.copy(armies = atkArmies),
                tId to toState.copy(ownerId = active.id, armies = 0),
            )
            baseConquestState.copy(
                territories = preOccupyTerritories,
                phase = RiskPhase.OCCUPY.name,
                pendingOccupy = RiskPendingOccupy(
                    fromTerritoryId = fId,
                    toTerritoryId = tId,
                    minArmies = minAdvance,
                    maxArmies = maxAdvance,
                ),
            )
        }

        return RiskActionOutcome(
            state = finalState,
            battleReport = battleReport,
            territoryConqueredId = tId,
        )
    }

    private fun handleOccupy(
        state: RiskGameState,
        active: RiskPlayerState,
        requestedCount: Int,
    ): RiskActionOutcome {
        val pending = state.pendingOccupy
        if (state.phaseEnum() != RiskPhase.OCCUPY || pending == null) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No pending conquest occupation.")
        }
        val moveCount = requestedCount.coerceIn(pending.minArmies, pending.maxArmies)
        val fromState = state.territories[pending.fromTerritoryId]!!
        val toState = state.territories[pending.toTerritoryId]!!
        val updatedTerritories = state.territories + mapOf(
            pending.fromTerritoryId to fromState.copy(armies = fromState.armies - moveCount),
            pending.toTerritoryId to toState.copy(ownerId = active.id, armies = moveCount),
        )
        val fromName = RiskWorldAtlas.byId[pending.fromTerritoryId]?.nameEn ?: pending.fromTerritoryId
        val toName = RiskWorldAtlas.byId[pending.toTerritoryId]?.nameEn ?: pending.toTerritoryId
        val nextState = state.copy(
            territories = updatedTerritories,
            pendingOccupy = null,
            phase = RiskPhase.ATTACK.name,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} advanced $moveCount armies from $fromName into $toName.",
                "MOVE",
            ),
        )
        // Re-check victory (e.g., "18 territories with 2+ armies each" Secret Mission can trigger on occupy!)
        val victory = checkVictory(nextState, active.id)
        if (victory != null) {
            return RiskActionOutcome(
                state = nextState.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(nextState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
            )
        }
        return RiskActionOutcome(nextState)
    }

    private fun handleEndAttack(
        state: RiskGameState,
        active: RiskPlayerState,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Attack phase.")
        }
        if (active.cards.size >= 6) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Trade a War Card set before ending Attack.")
        }
        return RiskActionOutcome(
            state.copy(
                phase = RiskPhase.FORTIFY.name,
                revision = state.revision + 1,
            )
        )
    }

    private fun handleFortify(
        state: RiskGameState,
        active: RiskPlayerState,
        fromId: String?,
        toId: String?,
        requestedCount: Int,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.FORTIFY) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Fortify phase.")
        }
        val fId = fromId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select source territory.")
        val tId = toId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select destination territory.")
        val reachable = reachableFortifyTargets(state, active.id, fId)
        if (tId !in reachable) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Destination must be connected through your territories.")
        }
        val fromState = state.territories[fId]!!
        val toState = state.territories[tId]!!
        val moveCount = requestedCount.coerceIn(1, (fromState.armies - 1).coerceAtLeast(1))
        val updatedTerritories = state.territories + mapOf(
            fId to fromState.copy(armies = fromState.armies - moveCount),
            tId to toState.copy(armies = toState.armies + moveCount),
        )
        val fromName = RiskWorldAtlas.byId[fId]?.nameEn ?: fId
        val toName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId
        val fortifiedState = state.copy(
            territories = updatedTerritories,
            fortifiedThisTurn = true,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} fortified $toName from $fromName (+$moveCount armies).",
                "MOVE",
            ),
        )
        // Check Secret Mission victory (e.g. 18 territories with >= 2 armies)
        val victory = checkVictory(fortifiedState, active.id)
        if (victory != null) {
            return RiskActionOutcome(
                state = fortifiedState.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(fortifiedState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
            )
        }
        return handleEndTurn(fortifiedState, active, Random.Default)
    }

    private fun handleEndTurn(
        state: RiskGameState,
        active: RiskPlayerState,
        random: Random,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        if (phase != RiskPhase.FORTIFY && phase != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Finish reinforcing before ending turn.")
        }
        // Award 1 War Card if at least 1 territory was conquered this turn
        var deck = state.cardDeck
        var discard = state.discardPile
        var earnedCard: RiskCard? = null
        if (state.conqueredTerritoryThisTurn) {
            if (deck.isEmpty() && discard.isNotEmpty()) {
                deck = discard.shuffled(random)
                discard = emptyList()
            }
            if (deck.isNotEmpty()) {
                earnedCard = deck.first()
                deck = deck.drop(1)
            }
        }

        val playersAfterCard = state.players.map { p ->
            if (p.id == active.id && earnedCard != null) {
                p.copy(cards = p.cards + earnedCard)
            } else p
        }

        val nextIdx = nextLivingPlayerIndex(playersAfterCard, state.activePlayerIndex)
        val wrapped = nextIdx <= state.activePlayerIndex
        val nextTurn = if (wrapped) state.turnNumber + 1 else state.turnNumber
        val nextPlayer = playersAfterCard[nextIdx]
        val breakdown = calculateTurnReinforcements(state.territories, nextPlayer.id)
        val controlledContinentsCount = breakdown.continentBonuses.size

        val playersForNextTurn = playersAfterCard.mapIndexed { idx, p ->
            if (idx == nextIdx) {
                p.copy(
                    reinforcementsRemaining = breakdown.total,
                    continentsHeldPeak = maxOf(p.continentsHeldPeak, controlledContinentsCount),
                )
            } else p
        }

        val cardNote = if (earnedCard != null) " (${active.name} earned 1 War Card)" else ""
        val nextState = state.copy(
            turnNumber = nextTurn,
            activePlayerIndex = nextIdx,
            phase = RiskPhase.REINFORCE.name,
            players = playersForNextTurn,
            cardDeck = deck,
            discardPile = discard,
            conqueredTerritoryThisTurn = false,
            fortifiedThisTurn = false,
            pendingOccupy = null,
            turnReinforcements = emptyList(),
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                nextTurn,
                "${nextPlayer.name}'s turn (+${breakdown.total} reinforcements)$cardNote.",
                "INFO",
            ),
        )
        return RiskActionOutcome(
            state = nextState,
            continentsBonusEarnedCount = controlledContinentsCount,
        )
    }

    data class VictoryCheckResult(
        val winnerId: String,
        val reasonEn: String,
        val reasonFa: String,
    )

    fun checkVictory(state: RiskGameState, candidatePlayerId: String): VictoryCheckResult? {
        val living = state.players.filter { !it.isEliminated }
        if (living.size == 1) {
            val champ = living.first()
            return VictoryCheckResult(
                winnerId = champ.id,
                reasonEn = "${champ.name} achieved Total World Domination!",
                reasonFa = "${champ.name} به سلطه کامل جهانی دست یافت!",
            )
        }
        val candidate = state.playerById(candidatePlayerId) ?: return null
        if (candidate.isEliminated) return null

        val ownedCount = territoryCountFor(state, candidate.id)
        if (ownedCount >= RiskWorldAtlas.territories.size) {
            return VictoryCheckResult(
                winnerId = candidate.id,
                reasonEn = "${candidate.name} conquered all 42 territories!",
                reasonFa = "${candidate.name} هر ۴۲ سرزمین جهان را فتح کرد!",
            )
        }

        if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
            val mission = candidate.secretMissionId?.let { RiskWorldAtlas.missionById[it] } ?: return null
            if (isSecretMissionFulfilled(state, candidate, mission)) {
                return VictoryCheckResult(
                    winnerId = candidate.id,
                    reasonEn = "${candidate.name} completed Secret Mission: ${mission.titleEn}!",
                    reasonFa = "${candidate.name} مأموریت مخفی «${mission.titleFa}» را کامل کرد!",
                )
            }
        }
        return null
    }

    fun isSecretMissionFulfilled(
        state: RiskGameState,
        player: RiskPlayerState,
        mission: com.example.games.risk.model.RiskSecretMissionDef,
    ): Boolean {
        val ownedTerritories = state.territories.values.filter { it.ownerId == player.id }
        val controlledContinents = controlledContinentsFor(state.territories, player.id).toSet()
        return when (mission.kind) {
            RiskMissionKind.CONQUER_TWO_CONTINENTS ->
                mission.requiredContinents.all { it in controlledContinents }

            RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD ->
                mission.requiredContinents.all { it in controlledContinents } &&
                    controlledContinents.size >= mission.requiredContinents.size + 1

            RiskMissionKind.CONTROL_24_TERRITORIES ->
                ownedTerritories.size >= 24

            RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES ->
                ownedTerritories.count { it.armies >= 2 } >= 18

            RiskMissionKind.ELIMINATE_TARGET_OR_24 -> {
                val targetColor = mission.targetColorIndex
                val targetPlayer = state.players.firstOrNull { it.colorIndex == targetColor && it.id != player.id }
                if (targetPlayer == null) {
                    ownedTerritories.size >= 24
                } else if (targetPlayer.isEliminated) {
                    if (targetPlayer.eliminatedByPlayerId == player.id) true else ownedTerritories.size >= 24
                } else {
                    false
                }
            }
        }
    }

    private fun nextLivingPlayerIndex(players: List<RiskPlayerState>, currentIndex: Int): Int {
        if (players.isEmpty()) return 0
        var idx = (currentIndex + 1) % players.size
        repeat(players.size) {
            if (!players[idx].isEliminated) return idx
            idx = (idx + 1) % players.size
        }
        return currentIndex
    }

    // ==================== DISCONNECT GRACE, KICK-TO-BOT & SEAT RECLAIM ====================

    /**
     * Marks a human commander as disconnected and starts the 1:30 (90s) reconnect grace window.
     * No-op if the player is already eliminated, already a bot, or already counting down.
     */
    fun markPlayerDisconnected(
        state: RiskGameState,
        playerId: String,
        nowEpochMs: Long,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated || target.isBot || target.disconnectedAtEpochMs != null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = nowEpochMs) else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} disconnected — 1:30 window to reconnect before Bot takeover.",
                "INFO",
            ),
        )
    }

    /**
     * Clears a player's reconnect countdown if they return within the 1:30 grace window.
     */
    fun markPlayerReconnected(
        state: RiskGameState,
        playerId: String,
    ): RiskGameState {
        val target = state.playerById(playerId) ?: return state
        if (target.disconnectedAtEpochMs == null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = null) else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} reconnected and resumed command.",
                "INFO",
            ),
        )
    }

    /**
     * Converts a human seat into an AI Bot (either after 1:30 disconnect expiry or explicit Host kick).
     * Inherits the match's [RiskGameState.defaultBotDifficulty] unless already configured.
     */
    fun replacePlayerWithBot(
        state: RiskGameState,
        playerId: String,
        reason: String = BOT_REASON_HOST_KICKED,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated || target.isBot) return state

        val diff = state.defaultBotDifficultyEnum()
        val reasonText = if (reason == BOT_REASON_DISCONNECT_TIMEOUT) {
            "${target.name}'s reconnect timer expired — ${diff.titleEn} Bot took command."
        } else {
            "Host replaced ${target.name} with a ${diff.titleEn} Bot."
        }

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    p.copy(
                        isBot = true,
                        botDifficulty = diff.name,
                        originalHumanSeat = true,
                        disconnectedAtEpochMs = null,
                        replacedByBotReason = reason,
                    )
                } else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(state.battleLog, state.turnNumber, reasonText, "INFO"),
        )
    }

    /**
     * Allows a returning human commander whose seat was converted to a Bot to reclaim control.
     */
    fun reclaimSeatFromBot(
        state: RiskGameState,
        playerId: String,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated) return state
        val needsReclaim = target.isBot && (target.originalHumanSeat || target.replacedByBotReason != null)
        if (!needsReclaim && target.disconnectedAtEpochMs == null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    p.copy(
                        isBot = false,
                        disconnectedAtEpochMs = null,
                        replacedByBotReason = null,
                    )
                } else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} reclaimed command from the Bot!",
                "INFO",
            ),
        )
    }

    /**
     * Evaluates all disconnected human seats against [RECONNECT_GRACE_MS] and automatically
     * converts any seat whose 1:30 grace period has elapsed into a Bot.
     */
    fun processExpiredDisconnects(
        state: RiskGameState,
        nowEpochMs: Long,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val expiredIds = state.players
            .filter { !it.isEliminated && !it.isBot && it.disconnectedAtEpochMs != null && (nowEpochMs - it.disconnectedAtEpochMs) >= RECONNECT_GRACE_MS }
            .map { it.id }
        if (expiredIds.isEmpty()) return state

        var updated = state
        for (pid in expiredIds) {
            updated = replacePlayerWithBot(updated, pid, BOT_REASON_DISCONNECT_TIMEOUT)
        }
        return updated
    }

    private fun appendLog(
        log: List<RiskLogEntry>,
        turn: Int,
        summary: String,
        category: String,
    ): List<RiskLogEntry> = (log + RiskLogEntry(
        id = "rlog_${UUID.randomUUID().toString().take(8)}",
        turn = turn,
        summary = summary,
        category = category,
    )).takeLast(120)
}
