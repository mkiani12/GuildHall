package com.example.games.risk.ui.components

import androidx.compose.runtime.Immutable
import com.example.core.multiplayer.model.GameMode
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskPhase

/**
 * Transient on-map FX payload emitted whenever an enemy commander (bot or remote rival)
 * reinforces or fortifies an owned territory so other players can clearly see the buildup.
 */
@Immutable
data class RiskTerritoryChargeEvent(
    val eventId: String,
    val playerId: String,
    val playerName: String,
    val playerColorIndex: Int,
    val territoryId: String,
    val addedArmies: Int,
    val totalAddedThisTurnOnTerritory: Int,
    val resultingArmies: Int,
    val fromTerritoryId: String? = null,
    val turnNumber: Int = 1,
)

/**
 * Pure deterministic diff detector inspecting consecutive [RiskGameState] snapshots to detect
 * non-combat army buildups (`PLACE_TROOPS`, `FORTIFY`, `STARTING_MANEUVER`) performed by enemies.
 */
object RiskTerritoryChargeDetector {

    fun detectEnemyCharge(
        prev: RiskGameState?,
        next: RiskGameState,
        localPlayerId: String?,
        previousTurnCharges: Map<String, Int>,
    ): RiskTerritoryChargeEvent? {
        if (prev == null || prev.sessionId != next.sessionId) return null
        if (next.phaseEnum() == RiskPhase.GAME_OVER) return null
        // Combat conquers, occupation advances, and failed skirmishes already trigger combat FX
        if (next.lastBattleReport != prev.lastBattleReport) return null
        if (prev.phaseEnum() == RiskPhase.OCCUPY) return null

        var bestTerritoryId: String? = null
        var bestOwnerId: String? = null
        var bestDelta = 0
        var bestResultingArmies = 0

        for ((tid, nextTerr) in next.territories) {
            val ownerId = nextTerr.ownerId ?: continue
            val prevTerr = prev.territories[tid] ?: continue
            // Territory claims from neutral are setup picks, not charging an existing territory
            if (prevTerr.ownerId != ownerId) continue
            val delta = nextTerr.armies - prevTerr.armies
            if (delta > bestDelta) {
                bestDelta = delta
                bestTerritoryId = tid
                bestOwnerId = ownerId
                bestResultingArmies = nextTerr.armies
            }
        }

        val targetId = bestTerritoryId ?: return null
        val actorId = bestOwnerId ?: return null
        val owner = next.playerById(actorId) ?: return null

        val isEnemyForLocal = when (next.modeEnum()) {
            GameMode.PASS_AND_PLAY -> owner.isBot
            GameMode.NEARBY_LOCAL, GameMode.ONLINE -> owner.id != localPlayerId
        }
        if (!isEnemyForLocal) return null

        // Check if this army increase came from an enemy Fortify / Starting Maneuver transfer
        val fromTerritoryId = next.territories.entries.firstOrNull { (tid, nextTerr) ->
            if (tid == targetId || nextTerr.ownerId != actorId) return@firstOrNull false
            val prevTerr = prev.territories[tid] ?: return@firstOrNull false
            prevTerr.ownerId == actorId && (prevTerr.armies - nextTerr.armies) == bestDelta
        }?.key

        val sameActiveTurn = prev.activePlayer()?.id == actorId &&
            (fromTerritoryId != null || (next.activePlayer()?.id == actorId && prev.turnNumber == next.turnNumber))
        val priorTotal = if (sameActiveTurn) (previousTurnCharges[targetId] ?: 0) else 0

        return RiskTerritoryChargeEvent(
            eventId = "charge_${next.revision}_${owner.id}_$targetId",
            playerId = owner.id,
            playerName = owner.name,
            playerColorIndex = owner.colorIndex,
            territoryId = targetId,
            addedArmies = bestDelta,
            totalAddedThisTurnOnTerritory = priorTotal + bestDelta,
            resultingArmies = bestResultingArmies,
            fromTerritoryId = fromTerritoryId,
            turnNumber = prev.turnNumber,
        )
    }

    /**
     * Ensures charge shockwave/bubble canvas effects render ONLY while the currently active event
     * matches the rendered event and animation progress has not completed. Prevents frozen rings
     * or halos if an animation coroutine is cancelled mid-flight by combat or turn transitions.
     */
    fun isChargeFxRenderable(
        activeEvent: RiskTerritoryChargeEvent?,
        renderedEvent: RiskTerritoryChargeEvent?,
        progress: Float,
    ): Boolean =
        activeEvent != null &&
            renderedEvent != null &&
            activeEvent.eventId == renderedEvent.eventId &&
            progress >= 0f &&
            progress < 0.995f
}
