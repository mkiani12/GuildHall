package com.example.games.powergrid.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.powergrid.model.PowerGridMatchState

/**
 * Standardized GuildHall 90-second disconnect grace window -> Smart Bot takeover -> seamless
 * human reclaim. Delegates all timer math and expiry policy to [DisconnectGraceCore].
 */
object PowerGridDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    data class DisconnectRecord(
        val playerId: String,
        val disconnectedAtMs: Long,
    )

    fun markDisconnected(
        records: Map<String, DisconnectRecord>,
        playerId: String,
        nowMs: Long,
    ): Map<String, DisconnectRecord> {
        val next = DisconnectGraceCore.markDisconnected(
            records = records.mapValues { (_, r) -> DisconnectGraceCore.Record(r.playerId, r.disconnectedAtMs) },
            playerId = playerId,
            nowMs = nowMs,
        )
        return next.mapValues { (_, r) -> DisconnectRecord(r.playerId, r.disconnectedAtMs) }
    }

    fun disconnectRemainingSeconds(
        records: Map<String, DisconnectRecord>,
        playerId: String,
        nowMs: Long,
    ): Int? {
        val record = records[playerId] ?: return null
        return DisconnectGraceCore.remainingGraceSeconds(record.disconnectedAtMs, nowMs, RECONNECT_GRACE_MS)
    }

    fun evaluateTimeouts(
        state: PowerGridMatchState,
        records: Map<String, DisconnectRecord>,
        nowMs: Long,
    ): Pair<PowerGridMatchState, Map<String, DisconnectRecord>> {
        val evaluation = DisconnectGraceCore.evaluateTimeouts(
            records = records.mapValues { (_, r) -> DisconnectGraceCore.Record(r.playerId, r.disconnectedAtMs) },
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = true,
        )
        var updated = state
        for (playerId in evaluation.newlyExpiredPlayerIds) {
            val player = updated.playerById(playerId)
            if (player != null && !player.isBot) {
                updated = updated.copy(
                    players = updated.players.map {
                        if (it.id == playerId) it.copy(isBot = true) else it
                    },
                )
            }
        }
        val remaining = evaluation.updatedRecords.mapValues { (_, r) -> DisconnectRecord(r.playerId, r.disconnectedAtMs) }
        return updated to remaining
    }

    fun markReconnected(
        state: PowerGridMatchState,
        records: Map<String, DisconnectRecord>,
        playerId: String,
        restoreHumanSeat: Boolean = true,
    ): Pair<PowerGridMatchState, Map<String, DisconnectRecord>> {
        val nextRecords = records - playerId
        val player = state.playerById(playerId)
        val nextState = if (restoreHumanSeat && player != null && player.isBot) {
            state.copy(
                players = state.players.map {
                    if (it.id == playerId) it.copy(isBot = false) else it
                },
            )
        } else {
            state
        }
        return nextState to nextRecords
    }
}
