package com.example.games.wingspan.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.wingspan.model.WingspanMatchState

/**
 * Standardized GuildHall 90-second disconnect grace window -> Smart Bot takeover -> seamless human reclaim.
 * Delegates timer math and lifecycle policy to [DisconnectGraceCore].
 */
object WingspanDisconnectSupport {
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
        val rec = records[playerId] ?: return null
        return DisconnectGraceCore.remainingGraceSeconds(rec.disconnectedAtMs, nowMs, RECONNECT_GRACE_MS)
    }

    /**
     * Advances disconnect records; when a player's 90-second grace expires their seat flips to
     * Smart Bot control by setting `isBot = true` on the immutable match state.
     */
    fun evaluateTimeouts(
        state: WingspanMatchState,
        records: Map<String, DisconnectRecord>,
        nowMs: Long,
    ): Pair<WingspanMatchState, Map<String, DisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records.mapValues { (_, r) -> DisconnectGraceCore.Record(r.playerId, r.disconnectedAtMs) },
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = true,
        )
        var updatedState = state
        for (pid in eval.newlyExpiredPlayerIds) {
            val player = updatedState.playerById(pid)
            if (player != null && !player.isBot) {
                updatedState = updatedState.copy(
                    players = updatedState.players.map {
                        if (it.id == pid) it.copy(isBot = true) else it
                    },
                )
            }
        }
        val remaining = eval.updatedRecords.mapValues { (_, r) -> DisconnectRecord(r.playerId, r.disconnectedAtMs) }
        return updatedState to remaining
    }

    /**
     * Clears a player's grace record and restores local human control after a Smart Bot takeover.
     */
    fun markReconnected(
        state: WingspanMatchState,
        records: Map<String, DisconnectRecord>,
        playerId: String,
        restoreHumanSeat: Boolean = true,
    ): Pair<WingspanMatchState, Map<String, DisconnectRecord>> {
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
