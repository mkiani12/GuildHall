package com.example.games.chinatown.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LedgerEvent
import com.example.games.chinatown.model.PlayerState
import java.util.UUID

/**
 * Pure deterministic disconnect-grace, Smart Bot takeover, human seat reclaim,
 * and canonical tie-breaker ranking helpers for Chinatown 1965.
 */
object ChinatownDisconnectSupport {

    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun rankPlayers(state: GameState): List<PlayerState> {
        val chainsByOwner = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .filter { it.complete }
            .groupBy { it.ownerId }
            .mapValues { it.value.size }
        return state.players.sortedWith(
            compareByDescending<PlayerState> { it.cash }
                .thenByDescending { chainsByOwner[it.id] ?: 0 }
                .thenByDescending { player ->
                    state.boardLots.values.count { it.ownerId == player.id }
                },
        )
    }

    fun markPlayerDisconnected(
        state: GameState,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): GameState {
        if (state.phaseEnum() == GamePhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isBot || target.disconnectedAtEpochMs != null) return state
        return state.copy(
            revision = state.revision + 1,
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = nowMs) else p
            },
            ledger = (state.ledger + LedgerEvent(
                id = "ct_dc_y${state.year}_r${state.revision + 1}_$playerId",
                year = state.year,
                summary = "${target.name} disconnected (1:30 grace countdown started).",
                category = "INFO",
            )).takeLast(60),
        )
    }

    fun markPlayerReconnected(
        state: GameState,
        playerId: String,
    ): GameState {
        val target = state.playerById(playerId) ?: return state
        if (target.disconnectedAtEpochMs == null) return state
        return state.copy(
            revision = state.revision + 1,
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = null) else p
            },
            ledger = (state.ledger + LedgerEvent(
                id = "ct_rc_y${state.year}_r${state.revision + 1}_$playerId",
                year = state.year,
                summary = "${target.name} reconnected to Mott Street.",
                category = "INFO",
            )).takeLast(60),
        )
    }

    fun processExpiredDisconnects(
        state: GameState,
        nowMs: Long = System.currentTimeMillis(),
        gracePeriodMs: Long = RECONNECT_GRACE_MS,
    ): GameState {
        if (state.phaseEnum() == GamePhase.GAME_OVER) return state
        var working = state
        for (player in state.players) {
            val droppedAt = player.disconnectedAtEpochMs ?: continue
            if (!player.isBot && DisconnectGraceCore.hasGraceExpired(droppedAt, nowMs, gracePeriodMs)) {
                working = ChinatownEngine.replacePlayerWithBot(
                    state = working,
                    playerId = player.id,
                    reason = "${player.name} timed out (1:30) — Smart Bot took over their empire.",
                )
            }
        }
        return working
    }
}
