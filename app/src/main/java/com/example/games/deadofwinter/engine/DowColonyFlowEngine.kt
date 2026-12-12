package com.example.games.deadofwinter.engine

import androidx.compose.runtime.Immutable
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowVariant

/**
 * Projected Colony Phase Morale impact & end-of-game (Morale = 0) collapse trigger assessment.
 */
@Immutable
data class DowMoraleRiskProjection(
    val currentMorale: Int,
    val foodNeeded: Int,
    val foodAvailable: Int,
    val starvationRisk: Int,
    val wasteRisk: Int,
    val crisisRisk: Int,
    val totalProjectedDrop: Int,
    val projectedMorale: Int,
    val exiledInnocentsCount: Int,
    val isCollapseImminent: Boolean,
    val isWatchLevel: Boolean,
)

/**
 * Ordered player slot in the current round's turn flow queue.
 */
@Immutable
data class DowTurnSlot(
    val player: DowPlayerState,
    val orderIndex: Int,
    val isFirstPlayer: Boolean,
    val isActive: Boolean,
    val hasActedThisRound: Boolean,
    val isNextUp: Boolean,
)

/**
 * Suspect assessment shown inside the Colony Council Exile Voting Overlay.
 */
@Immutable
data class DowExileSuspectSummary(
    val player: DowPlayerState,
    val suspicionHeat: Int,
    val isTopSuspect: Boolean,
    val hasContributedToCrisis: Boolean,
    val reasonTag: String,
)

/**
 * Captures a Colony Morale drop event that automatically summons the Exile Voting Overlay
 * so the group can debate and vote to banish a suspected betrayer.
 */
@Immutable
data class DowMoraleTargetAlert(
    val previousMorale: Int,
    val newMorale: Int,
    val reason: String,
    val round: Int,
    val suspectedPlayerId: String?,
)

/**
 * Pure domain helpers for the Colony Hub Round-Based Event & Turn-Flow Tracker
 * and the Morale-Targeted Exile Council mechanic.
 */
object DowColonyFlowEngine {

    /**
     * Projects the Colony Phase Morale penalties and determines whether the
     * end-of-game Morale = 0 trigger is imminent.
     */
    fun projectMoraleRisk(state: DowGameState): DowMoraleRiskProjection {
        val currentMorale = state.colony.morale
        val foodNeeded = DowEngine.requiredFood(state)
        val foodAvailable = state.colony.food
        val starvationRisk = if (foodAvailable < foodNeeded) state.colony.starvation + 1 else 0
        val wasteRisk = state.colony.waste.size / 10
        val crisis = state.currentCrisis()
        val contributedCount = state.crisisContributions.sumOf { it.itemIds.size }
        val crisisNeeded = DowEngine.crisisNeeded(state)
        val crisisRisk = if (crisis != null && contributedCount < crisisNeeded) crisis.failureMorale else 0

        val totalProjectedDrop = starvationRisk + wasteRisk + crisisRisk
        val projectedMorale = (currentMorale - totalProjectedDrop).coerceAtLeast(0)
        val exiledInnocentsCount = state.players.count { it.isExiled && !it.isBetrayer }

        val isCollapseImminent = currentMorale <= 2 || projectedMorale <= 0
        val isWatchLevel = !isCollapseImminent && (currentMorale <= 4 || totalProjectedDrop > 0 || exiledInnocentsCount >= 1)

        return DowMoraleRiskProjection(
            currentMorale = currentMorale,
            foodNeeded = foodNeeded,
            foodAvailable = foodAvailable,
            starvationRisk = starvationRisk,
            wasteRisk = wasteRisk,
            crisisRisk = crisisRisk,
            totalProjectedDrop = totalProjectedDrop,
            projectedMorale = projectedMorale,
            exiledInnocentsCount = exiledInnocentsCount,
            isCollapseImminent = isCollapseImminent,
            isWatchLevel = isWatchLevel,
        )
    }

    /**
     * Returns all non-eliminated players ordered around the table starting from [DowGameState.firstPlayerIndex],
     * tagged with First Player, Active Turn, Completed, and Next Up states.
     */
    fun buildTurnOrder(state: DowGameState): List<DowTurnSlot> {
        if (state.players.isEmpty()) return emptyList()
        val count = state.players.size
        val start = state.firstPlayerIndex.coerceIn(0, count - 1)
        val orderedLiving = (0 until count)
            .map { offset -> (start + offset) % count }
            .map { state.players[it] }
            .filter { !it.isEliminated }

        val activeId = state.activePlayer()?.id
        val completed = state.turnsCompletedThisRound.coerceIn(0, orderedLiving.size)
        val activeSlotIdx = orderedLiving.indexOfFirst { it.id == activeId }

        return orderedLiving.mapIndexed { idx, player ->
            val isActive = state.phaseEnum() == DowPhase.PLAYER_TURNS && player.id == activeId
            val hasActed = when (state.phaseEnum()) {
                DowPhase.COLONY_PHASE, DowPhase.GAME_OVER -> true
                DowPhase.PLAYER_TURNS -> idx < completed
            }
            val isNextUp = state.phaseEnum() == DowPhase.PLAYER_TURNS &&
                !isActive &&
                !hasActed &&
                activeSlotIdx >= 0 &&
                idx == activeSlotIdx + 1

            DowTurnSlot(
                player = player,
                orderIndex = idx,
                isFirstPlayer = idx == 0,
                isActive = isActive,
                hasActedThisRound = hasActed,
                isNextUp = isNextUp,
            )
        }
    }

    /** Returns the player who will act next when the current player ends their turn, or null if Colony Phase is next. */
    fun nextTurnPlayer(state: DowGameState): DowPlayerState? {
        if (state.phaseEnum() != DowPhase.PLAYER_TURNS) return null
        return buildTurnOrder(state).firstOrNull { it.isNextUp }?.player
    }

    /** Returns public + viewer-private log entries for the current round, newest first. */
    fun roundEvents(state: DowGameState, viewerId: String?): List<DowLogEntry> {
        return state.log
            .filter { entry ->
                entry.round == state.round &&
                    (entry.privateToPlayerId == null || entry.privateToPlayerId == viewerId)
            }
            .reversed()
    }

    /**
     * Whether this player may open the Exile Council on their own initiative. Calling a banishment
     * is a turn action: only the active player during the player-turns phase can start one.
     * Crossroads and the opt-in morale trial are the documented exceptions and reach the vote
     * through their own mechanics.
     */
    fun canCallExileCouncil(state: DowGameState, viewerId: String?): Boolean {
        if (state.isOver() || state.isCoop() || state.settings.isPrisonersDilemma()) return false
        if (state.phaseEnum() != DowPhase.PLAYER_TURNS) return false
        if (state.pendingExile != null) return false
        val viewer = state.playerById(viewerId) ?: return false
        if (viewer.isExiled || viewer.isEliminated) return false
        if (state.activePlayer()?.id != viewer.id) return false
        return state.players.any { it.id != viewer.id && !it.isExiled && !it.isEliminated }
    }

    /**
     * Ranks all eligible colony members who can be accused in an Exile Council vote,
     * surfacing suspicion heat and Crisis participation without ever leaking the secret Betrayer flag.
     */
    fun rankExileSuspects(
        state: DowGameState,
        viewerId: String?,
    ): List<DowExileSuspectSummary> {
        val contributors = state.crisisContributions.map { it.playerId }.toSet()
        val eligible = state.players.filter { candidate ->
            !candidate.isEliminated && !candidate.isExiled && candidate.id != viewerId
        }
        if (eligible.isEmpty()) return emptyList()

        val scored = eligible.map { candidate ->
            val maxBotSuspicion = state.botMinds
                .filterKeys { it != candidate.id }
                .values
                .maxOfOrNull { it.suspicions[candidate.id] ?: 0 }
                ?: 0
            val contributed = candidate.id in contributors
            val recentIncident = state.log.takeLast(6).any { entry ->
                entry.privateToPlayerId == null &&
                    (entry.category == "MORALE" || entry.category == "ATTACK" || entry.category == "VOTE") &&
                    entry.summary.contains(candidate.name, ignoreCase = true)
            }
            val heat = (maxBotSuspicion + (if (!contributed && state.turnsCompletedThisRound > 0) 1 else 0) + (if (recentIncident) 2 else 0))
                .coerceAtLeast(0)
            val reasonTag = when {
                maxBotSuspicion >= 3 -> "HIGH_SUSPICION"
                recentIncident -> "RECENT_INCIDENT"
                !contributed && state.currentCrisisId != null -> "NO_CRISIS_AID"
                else -> "COLONY_MEMBER"
            }
            DowExileSuspectSummary(
                player = candidate,
                suspicionHeat = heat,
                isTopSuspect = false,
                hasContributedToCrisis = contributed,
                reasonTag = reasonTag,
            )
        }.sortedByDescending { it.suspicionHeat }

        val topHeat = scored.firstOrNull()?.suspicionHeat ?: 0
        return scored.mapIndexed { idx, summary ->
            summary.copy(isTopSuspect = idx == 0 && topHeat > 0)
        }
    }

    /**
     * Detects when Colony Morale dropped between [previous] and [next] in a Betrayal-enabled match,
     * generating a [DowMoraleTargetAlert] that automatically summons the Exile Voting Overlay.
     */
    fun detectMoraleTargetAlert(
        previous: DowGameState?,
        next: DowGameState,
        viewerId: String?,
    ): DowMoraleTargetAlert? {
        if (previous == null) return null
        if (next.sessionId != previous.sessionId) return null
        if (next.isOver() || next.colony.morale <= 0) return null
        if (next.colony.morale >= previous.colony.morale) return null
        if (next.isCoop() || next.settings.isPrisonersDilemma()) return null
        // The automatic morale trial is a house rule, not the default table.
        if (!next.settings.hasVariant(DowVariant.MORALE_EXILE_TRIAL)) return null
        if (next.pendingExile != null) return null
        val eligible = rankExileSuspects(next, viewerId)
        if (eligible.isEmpty()) return null

        val moraleLog = next.log.lastOrNull { it.category == "MORALE" && it.privateToPlayerId == null }
        val reason = moraleLog?.summary ?: "Colony Morale dropped from ${previous.colony.morale} to ${next.colony.morale}"
        val topSuspectId = eligible.firstOrNull()?.player?.id
        return DowMoraleTargetAlert(
            previousMorale = previous.colony.morale,
            newMorale = next.colony.morale,
            reason = reason,
            round = next.round,
            suspectedPlayerId = topSuspectId,
        )
    }
}
