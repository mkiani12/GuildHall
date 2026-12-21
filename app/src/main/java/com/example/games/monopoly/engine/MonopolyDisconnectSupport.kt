package com.example.games.monopoly.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.games.monopoly.model.MonopolyGameState

typealias MonopolyDisconnectRecord = DisconnectGraceCore.Record

/**
 * Standard GuildHall 90-second disconnect grace manager for Online & Nearby Monopoly matches.
 * Delegates timer math and lifecycle transitions to [DisconnectGraceCore].
 */
object MonopolyDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS

    fun markDisconnected(
        records: Map<String, MonopolyDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, MonopolyDisconnectRecord> =
        DisconnectGraceCore.markDisconnected(records, playerId, nowMs)

    fun markReconnected(
        state: MonopolyGameState,
        records: Map<String, MonopolyDisconnectRecord>,
        playerId: String,
    ): Pair<MonopolyGameState, Map<String, MonopolyDisconnectRecord>> {
        val cleaned = DisconnectGraceCore.markReconnected(records, playerId)
        var changed = false
        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId && p.disconnectedBotTakeover) {
                changed = true
                p.copy(disconnectedBotTakeover = false)
            } else {
                p
            }
        }
        val updatedState = if (changed) {
            state.copy(
                players = updatedPlayers,
                revision = state.revision + 1,
            )
        } else {
            state
        }
        return updatedState to cleaned
    }

    fun evaluateTimeouts(
        state: MonopolyGameState,
        records: Map<String, MonopolyDisconnectRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<MonopolyGameState, Map<String, MonopolyDisconnectRecord>> {
        val eval = DisconnectGraceCore.evaluateTimeouts(
            records = records,
            nowMs = nowMs,
            gracePeriodMs = RECONNECT_GRACE_MS,
            removeOnExpire = false,
        )
        if (eval.newlyExpiredPlayerIds.isEmpty()) return state to records

        val updatedState = state.copy(
            players = state.players.map { p ->
                if (p.id in eval.newlyExpiredPlayerIds && !p.isBot && !p.bankrupt) {
                    p.copy(disconnectedBotTakeover = true)
                } else {
                    p
                }
            },
            revision = state.revision + 1,
        )
        return updatedState to eval.updatedRecords
    }

    fun remainingGraceSeconds(
        record: MonopolyDisconnectRecord,
        nowMs: Long = System.currentTimeMillis(),
    ): Int = DisconnectGraceCore.remainingGraceSeconds(record.disconnectedAtMs, nowMs, RECONNECT_GRACE_MS)
}
