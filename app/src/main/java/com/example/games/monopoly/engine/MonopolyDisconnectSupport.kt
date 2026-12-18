package com.example.games.monopoly.engine

import com.example.games.monopoly.model.MonopolyGameState

data class MonopolyDisconnectRecord(
    val playerId: String,
    val disconnectedAtMs: Long,
    val botTakeoverActive: Boolean = false,
)

/**
 * Standard GuildHall 90-second disconnect grace manager for Online & Nearby Monopoly matches.
 */
object MonopolyDisconnectSupport {
    const val RECONNECT_GRACE_MS = 90_000L

    fun markDisconnected(
        records: Map<String, MonopolyDisconnectRecord>,
        playerId: String,
        nowMs: Long = System.currentTimeMillis(),
    ): Map<String, MonopolyDisconnectRecord> {
        if (playerId in records) return records
        return records + (playerId to MonopolyDisconnectRecord(playerId, nowMs, false))
    }

    fun markReconnected(
        state: MonopolyGameState,
        records: Map<String, MonopolyDisconnectRecord>,
        playerId: String,
    ): Pair<MonopolyGameState, Map<String, MonopolyDisconnectRecord>> {
        val cleaned = records - playerId
        val updatedState = state.copy(
            players = state.players.map { p ->
                if (p.id == playerId && p.disconnectedBotTakeover) {
                    p.copy(disconnectedBotTakeover = false)
                } else {
                    p
                }
            },
        )
        return updatedState to cleaned
    }

    fun evaluateTimeouts(
        state: MonopolyGameState,
        records: Map<String, MonopolyDisconnectRecord>,
        nowMs: Long = System.currentTimeMillis(),
    ): Pair<MonopolyGameState, Map<String, MonopolyDisconnectRecord>> {
        if (records.isEmpty()) return state to records
        val updatedRecords = records.toMutableMap()
        val takeoverIds = mutableSetOf<String>()

        for ((id, rec) in records) {
            if (!rec.botTakeoverActive && (nowMs - rec.disconnectedAtMs) >= RECONNECT_GRACE_MS) {
                updatedRecords[id] = rec.copy(botTakeoverActive = true)
                takeoverIds.add(id)
            }
        }
        if (takeoverIds.isEmpty()) return state to records

        val updatedState = state.copy(
            players = state.players.map { p ->
                if (p.id in takeoverIds && !p.isBot && !p.bankrupt) {
                    p.copy(disconnectedBotTakeover = true)
                } else {
                    p
                }
            },
            revision = state.revision + 1,
        )
        return updatedState to updatedRecords
    }

    fun remainingGraceSeconds(
        record: MonopolyDisconnectRecord,
        nowMs: Long = System.currentTimeMillis(),
    ): Int {
        val remainingMs = (RECONNECT_GRACE_MS - (nowMs - record.disconnectedAtMs)).coerceAtLeast(0L)
        return ((remainingMs + 999L) / 1000L).toInt()
    }
}
