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

    fun toRedactedJson(state: MonopolyGameState): String = toJson(
        state.copy(
            chanceDeck = emptyList(),
            communityChestDeck = emptyList(),
            rngSeed = 0L,
        )
    )

    fun toFirestoreBoardState(state: MonopolyGameState): Map<String, Any> = mapOf(
        "engine" to "monopoly_classic",
        "stateJson" to toRedactedJson(state),
        "roundNumber" to state.roundNumber,
        "phase" to state.phase,
        "revision" to state.revision,
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: MonopolyGameState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            val json = if (uid == hostUid) toJson(state) else toRedactedJson(state)
            mapOf(
                "engine" to "monopoly_classic",
                "stateJson" to json,
                "roundNumber" to state.roundNumber,
                "phase" to state.phase,
                "revision" to state.revision,
            )
        }

    fun fromFirestoreBoardState(boardState: Map<String, Any?>?): MonopolyGameState? {
        val raw = boardState?.get("stateJson") as? String ?: return null
        return fromJson(raw)
    }
}
