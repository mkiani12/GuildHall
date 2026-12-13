package com.example.games.deadofwinter.engine

import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowGameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Three transports, one canonical JSON representation:
 *  - local saved match: [stateToJson] / [stateFromJson]
 *  - Nearby Connections: the same JSON, gzip-compressed by the shared transport
 *  - Firestore: a single JSON string inside the room's boardState map (well below 1 MiB)
 */
object DowStateCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(DowGameState::class.java)
    private val actionAdapter = moshi.adapter(DowAction::class.java)

    fun stateToJson(state: DowGameState): String = stateAdapter.toJson(state)
    fun stateFromJson(json: String): DowGameState? =
        runCatching { stateAdapter.fromJson(json) }.getOrNull()?.let { DowEngine.migrateState(it) }
    fun actionToJson(action: DowAction): String = actionAdapter.toJson(action)
    fun actionFromJson(json: String): DowAction? = runCatching { actionAdapter.fromJson(json) }.getOrNull()

    fun encodeStateToFirestoreMap(state: DowGameState): Map<String, Any> = mapOf(
        "dowStateJson" to stateToJson(state),
        "sessionId" to state.sessionId,
        "round" to state.round,
        "phase" to state.phase,
        "revision" to state.revision,
    )

    fun decodeStateFromFirestoreMap(
        sessionId: String,
        turnNumber: Int,
        phase: String,
        revision: Int,
        map: Map<String, Any?>,
    ): DowGameState? {
        val json = map["dowStateJson"] as? String ?: return null
        return stateFromJson(json)?.let { decoded ->
            // Room metadata is authoritative for transport freshness.
            decoded.copy(
                sessionId = sessionId.ifBlank { decoded.sessionId },
                round = turnNumber.coerceAtLeast(1),
                phase = phase.ifBlank { decoded.phase },
                revision = revision,
            )
        }
    }

    fun encodeActionPayload(action: DowAction): Map<String, Any> = mapOf(
        "json" to actionToJson(action),
    )

    fun decodeAction(
        actionId: String,
        senderUid: String,
        actionType: String,
        payload: Map<String, Any?>,
    ): DowAction {
        val json = payload["json"] as? String
        if (json != null) {
            actionFromJson(json)?.let { return it.copy(actionId = actionId, senderId = senderUid) }
        }
        return DowAction(
            actionId = actionId,
            senderId = senderUid,
            actionType = actionType,
            survivorId = payload["survivorId"] as? String,
            targetPlayerId = payload["targetPlayerId"] as? String,
            targetSurvivorId = payload["targetSurvivorId"] as? String,
            locationId = payload["locationId"] as? String,
            destinationId = payload["destinationId"] as? String,
            dieIndex = (payload["dieIndex"] as? Number)?.toInt() ?: -1,
            secondDieIndex = (payload["secondDieIndex"] as? Number)?.toInt() ?: -1,
            dieIndices = (payload["dieIndices"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?: emptyList(),
            itemId = payload["itemId"] as? String,
            cardIds = (payload["cardIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            noise = (payload["noise"] as? Number)?.toInt() ?: 0,
            keepIndex = (payload["keepIndex"] as? Number)?.toInt() ?: 0,
            optionIndex = (payload["optionIndex"] as? Number)?.toInt() ?: -1,
            voteYes = payload["voteYes"] as? Boolean ?: false,
            entranceIndex = (payload["entranceIndex"] as? Number)?.toInt() ?: -1,
            amount = (payload["amount"] as? Number)?.toInt() ?: 0,
            dieId = payload["dieId"] as? String,
            biteChoice = payload["biteChoice"] as? String,
            autoPick = payload["autoPick"] as? Boolean ?: true,
        )
    }
}
