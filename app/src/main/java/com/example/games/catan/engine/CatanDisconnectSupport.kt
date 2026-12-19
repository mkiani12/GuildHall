package com.example.games.catan.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.catan.model.CatanGameState

/**
 * Standardized GuildHall 90-second disconnect grace window -> Smart Bot takeover -> seamless human reclaim.
 * Delegates timer math and lifecycle policy to [DisconnectGraceCore].
 */
object CatanDisconnectSupport {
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

    fun evaluateTimeouts(
        state: CatanGameState,
        records: Map<String, DisconnectRecord>,
        nowMs: Long,
    ): Pair<CatanGameState, Map<String, DisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records.mapValues { (_, r) -> DisconnectGraceCore.Record(r.playerId, r.disconnectedAtMs) },
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = true,
        )
        var updatedState = state
        for (pid in eval.newlyExpiredPlayerIds) {
            val player = updatedState.playerById(pid)
            if (player != null && !player.isBot && !player.disconnectedBotTakeover) {
                updatedState = updatedState.copy(
                    players = updatedState.players.map {
                        if (it.id == pid) it.copy(disconnectedBotTakeover = true) else it
                    },
                    revision = updatedState.revision + 1,
                )
            }
        }
        val remaining = eval.updatedRecords.mapValues { (_, r) -> DisconnectRecord(r.playerId, r.disconnectedAtMs) }
        return updatedState to remaining
    }

    fun markReconnected(
        state: CatanGameState,
        records: Map<String, DisconnectRecord>,
        playerId: String,
    ): Pair<CatanGameState, Map<String, DisconnectRecord>> {
        val nextRecords = records - playerId
        val player = state.playerById(playerId)
        val nextState = if (player != null && player.disconnectedBotTakeover) {
            state.copy(
                players = state.players.map {
                    if (it.id == playerId) it.copy(disconnectedBotTakeover = false) else it
                },
                revision = state.revision + 1,
            )
        } else {
            state
        }
        return nextState to nextRecords
    }
}
