package com.example.games.hokm.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.hokm.model.HokmMatchState

typealias HokmDisconnectRecord = DisconnectGraceCore.Record

/**
 * Standardized GuildHall 90-second disconnect grace -> Smart Bot takeover -> seamless human reclaim
 * for Persian Hokm Nearby and Online sessions, backed by [DisconnectGraceCore].
 */
object HokmDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markDisconnected(
        records: Map<String, HokmDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, HokmDisconnectRecord> =
        DisconnectGraceCore.markDisconnected(records, playerId, nowMs)

    fun evaluateTimeouts(
        state: HokmMatchState,
        records: Map<String, HokmDisconnectRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<HokmMatchState, Map<String, HokmDisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records,
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = false,
        )
        if (eval.newlyExpiredPlayerIds.isEmpty()) return state to records

        var updated = state
        for (pid in eval.newlyExpiredPlayerIds) {
            updated = HokmEngine.reduce(
                state = updated,
                action = HokmAction.SetSeatDisconnected(playerId = pid, disconnected = true),
                nowEpochMs = nowMs,
            ).state
        }
        return updated to eval.updatedRecords
    }

    fun markReconnected(
        state: HokmMatchState,
        records: Map<String, HokmDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<HokmMatchState, Map<String, HokmDisconnectRecord>> {
        val cleaned = DisconnectGraceCore.markReconnected(records, playerId)
        val restored = HokmEngine.reduce(
            state = state,
            action = HokmAction.SetSeatDisconnected(playerId = playerId, disconnected = false),
            nowEpochMs = nowMs,
        ).state
        return restored to cleaned
    }
}
