package com.example.games.hearts.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.hearts.model.HeartsMatchState

typealias HeartsDisconnectRecord = DisconnectGraceCore.Record

/**
 * Standardized GuildHall 90-second disconnect grace -> Smart Bot takeover -> seamless human reclaim
 * for Hearts Nearby and Online sessions, backed by [DisconnectGraceCore].
 */
object HeartsDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markDisconnected(
        records: Map<String, HeartsDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, HeartsDisconnectRecord> =
        DisconnectGraceCore.markDisconnected(records, playerId, nowMs)

    fun evaluateTimeouts(
        state: HeartsMatchState,
        records: Map<String, HeartsDisconnectRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<HeartsMatchState, Map<String, HeartsDisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records,
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = false,
        )
        if (eval.newlyExpiredPlayerIds.isEmpty()) return state to records

        var updated = state
        for (pid in eval.newlyExpiredPlayerIds) {
            updated = HeartsEngine.reduce(
                state = updated,
                action = HeartsAction.SetSeatDisconnected(playerId = pid, disconnected = true),
                nowEpochMs = nowMs,
            ).state
        }
        return updated to eval.updatedRecords
    }

    fun markReconnected(
        state: HeartsMatchState,
        records: Map<String, HeartsDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<HeartsMatchState, Map<String, HeartsDisconnectRecord>> {
        val cleaned = DisconnectGraceCore.markReconnected(records, playerId)
        val restored = HeartsEngine.reduce(
            state = state,
            action = HeartsAction.SetSeatDisconnected(playerId = playerId, disconnected = false),
            nowEpochMs = nowMs,
        ).state
        return restored to cleaned
    }
}
