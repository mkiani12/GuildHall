package com.example.games.monopoly.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi codec for local auto-save snapshots, Nearby P2P sync, and Firestore `boardState` transport.
 */
object MonopolyStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(MonopolyGameState::class.java)

    fun toJson(state: MonopolyGameState): String = stateAdapter.toJson(state)

    fun fromJson(json: String?): MonopolyGameState? {
        if (json.isNullOrBlank()) return null
        return runCatching { stateAdapter.fromJson(json) }.getOrNull()
    }

    fun toFirestoreBoardState(state: MonopolyGameState): Map<String, Any> = mapOf(
        "engine" to "monopoly_classic",
        "stateJson" to toJson(state),
        "roundNumber" to state.roundNumber,
        "phase" to state.phase,
        "revision" to state.revision,
    )

    fun fromFirestoreBoardState(boardState: Map<String, Any?>?): MonopolyGameState? {
        val raw = boardState?.get("stateJson") as? String ?: return null
        return fromJson(raw)
    }
}
