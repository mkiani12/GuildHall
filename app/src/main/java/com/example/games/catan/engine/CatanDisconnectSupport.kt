package com.example.games.catan.engine

import com.example.games.catan.model.CatanGameState

/**
 * Standardized GuildHall 90-second disconnect grace window -> Smart Bot takeover -> seamless human reclaim.
 */
object CatanDisconnectSupport {
    const val RECONNECT_GRACE_MS: Long = 90_000L

    data class DisconnectRecord(
        val playerId: String,
        val disconnectedAtMs: Long,
    )

    fun markDisconnected(
        records: Map<String, DisconnectRecord>,
        playerId: String,
        nowMs: Long,
    ): Map<String, DisconnectRecord> {
        if (playerId in records) return records
        return records + (playerId to DisconnectRecord(playerId, nowMs))
    }

    fun evaluateTimeouts(
        state: CatanGameState,
        records: Map<String, DisconnectRecord>,
        nowMs: Long,
    ): Pair<CatanGameState, Map<String, DisconnectRecord>> {
        var updatedState = state
        val remaining = records.toMutableMap()

        for ((pid, record) in records) {
            if (nowMs - record.disconnectedAtMs >= RECONNECT_GRACE_MS) {
                val player = updatedState.playerById(pid)
                if (player != null && !player.isBot && !player.disconnectedBotTakeover) {
                    updatedState = updatedState.copy(
                        players = updatedState.players.map {
                            if (it.id == pid) it.copy(disconnectedBotTakeover = true) else it
                        },
                        revision = updatedState.revision + 1,
                    )
                }
                remaining.remove(pid)
            }
        }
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
