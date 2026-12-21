package com.example.games.shelem.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemMatchState

/**
 * 90-second disconnect grace, automatic Smart Bot takeover, and seamless human seat
 * reclamation for Shelem Nearby and Online sessions, matching GuildHall's platform standard.
 */
object ShelemDisconnectSupport {

    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markPlayerDisconnected(
        state: ShelemMatchState,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        var changed = false
        val updated = state.players.map { player ->
            if (player.id == playerId && !player.isBot && player.disconnectedAtEpochMs == null) {
                changed = true
                player.copy(disconnectedAtEpochMs = nowMs)
            } else {
                player
            }
        }
        return if (!changed) {
            state
        } else {
            state.copy(
                players = updated,
                revision = state.revision + 1,
                updatedAtEpochMs = nowMs,
            )
        }
    }

    fun markPlayerReconnected(
        state: ShelemMatchState,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        var changed = false
        val updated = state.players.map { player ->
            if (player.id == playerId && (player.disconnectedAtEpochMs != null || player.replacedByBotFromHuman)) {
                changed = true
                player.copy(
                    isBot = false,
                    disconnectedAtEpochMs = null,
                    replacedByBotFromHuman = false,
                )
            } else {
                player
            }
        }
        return if (!changed) {
            state
        } else {
            state.copy(
                players = updated,
                revision = state.revision + 1,
                updatedAtEpochMs = nowMs,
            )
        }
    }

    fun processExpiredDisconnects(
        state: ShelemMatchState,
        nowMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState {
        var changed = false
        val updated = state.players.map { player ->
            val disconnectedAt = player.disconnectedAtEpochMs
            if (!player.isBot && DisconnectGraceCore.hasGraceExpired(disconnectedAt, nowMs, RECONNECT_GRACE_MS)) {
                changed = true
                player.copy(
                    isBot = true,
                    difficulty = ShelemDifficulty.MEDIUM,
                    disconnectedAtEpochMs = null,
                    replacedByBotFromHuman = true,
                )
            } else {
                player
            }
        }
        return if (!changed) {
            state
        } else {
            state.copy(
                players = updated,
                revision = state.revision + 1,
                updatedAtEpochMs = nowMs,
            )
        }
    }

    fun reclaimSeatFromBot(
        state: ShelemMatchState,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): ShelemMatchState = markPlayerReconnected(state, playerId, nowMs)
}
