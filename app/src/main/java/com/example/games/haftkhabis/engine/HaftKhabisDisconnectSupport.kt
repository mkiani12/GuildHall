package com.example.games.haftkhabis.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.haftkhabis.model.HaftKhabisMatchState

typealias HaftKhabisDisconnectRecord = DisconnectGraceCore.Record

/**
 * Standardized GuildHall 90-second disconnect grace -> Smart Bot takeover -> seamless human reclaim
 * for Haft Khabis Nearby and Online sessions, backed by [DisconnectGraceCore].
 */
object HaftKhabisDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markDisconnected(
        records: Map<String, HaftKhabisDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, HaftKhabisDisconnectRecord> =
        DisconnectGraceCore.markDisconnected(records, playerId, nowMs)

    fun evaluateTimeouts(
        state: HaftKhabisMatchState,
        records: Map<String, HaftKhabisDisconnectRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<HaftKhabisMatchState, Map<String, HaftKhabisDisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records,
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = false,
        )
        if (eval.newlyExpiredPlayerIds.isEmpty()) return state to records

        var changed = false
        val updatedPlayers = state.players.map { p ->
            if (p.playerId in eval.newlyExpiredPlayerIds && !p.isBot && !p.botTakeoverActive) {
                changed = true
                p.copy(connected = false, botTakeoverActive = true)
            } else {
                p
            }
        }
        val updatedState = if (changed) {
            state.copy(players = updatedPlayers, stateVersion = state.stateVersion + 1L)
        } else {
            state
        }
        return updatedState to eval.updatedRecords
    }

    fun markReconnected(
        state: HaftKhabisMatchState,
        records: Map<String, HaftKhabisDisconnectRecord>,
        playerId: String,
    ): Pair<HaftKhabisMatchState, Map<String, HaftKhabisDisconnectRecord>> {
        val cleaned = DisconnectGraceCore.markReconnected(records, playerId)
        var changed = false
        val updatedPlayers = state.players.map { p ->
            if (p.playerId == playerId && (!p.connected || p.botTakeoverActive)) {
                changed = true
                p.copy(connected = true, botTakeoverActive = false)
            } else {
                p
            }
        }
        val updatedState = if (changed) {
            state.copy(players = updatedPlayers, stateVersion = state.stateVersion + 1L)
        } else {
            state
        }
        return updatedState to cleaned
    }
}
