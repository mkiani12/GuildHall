package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsMatchState
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON codec for Hearts match state and remote action envelopes
 * across Local persistence, Nearby P2P packets, and Firestore Online Rooms.
 */
object HeartsStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(HeartsMatchState::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )

    fun encodeState(state: HeartsMatchState): String = stateAdapter.toJson(state)

    fun decodeState(json: String?): HeartsMatchState? {
        if (json.isNullOrBlank()) return null
        return runCatching { stateAdapter.fromJson(json) }.getOrNull()
    }

    /**
     * Redacts other players' private hands and unrevealed pass card selections before sending over Nearby P2P.
     */
    fun encodeRedactedState(state: HeartsMatchState, recipientSeat: Int?): String {
        val redacted = state.copy(
            drawStock = state.drawStock.mapIndexed { idx, _ ->
                com.example.games.hearts.model.HeartsCard(
                    id = "HIDDEN_$idx",
                    suit = com.example.games.hearts.model.HeartsSuit.CLUBS,
                    rank = com.example.games.hearts.model.HeartsRank.TWO,
                )
            },
            players = state.players.map { player ->
                if (recipientSeat != null && player.seat == recipientSeat) {
                    player
                } else {
                    val passCount = state.passCardCount
                    player.copy(
                        hand = player.hand.mapIndexed { idx, _ ->
                            com.example.games.hearts.model.HeartsCard(
                                id = "HIDDEN_${player.seat}_$idx",
                                suit = com.example.games.hearts.model.HeartsSuit.CLUBS,
                                rank = com.example.games.hearts.model.HeartsRank.TWO,
                            )
                        },
                        // Keep submission status count opaque without leaking actual card IDs
                        pendingPassCardIds = if (player.hasSubmittedPassFor(passCount)) List(passCount) { "?" } else emptyList(),
                        receivedPassCardIds = emptyList(),
                    )
                }
            },
        )
        return encodeState(redacted)
    }

    fun encodeActionJson(action: HeartsAction): String =
        mapAdapter.toJson(encodeActionPayload(action))

    fun decodeActionJson(json: String?): HeartsAction? {
        if (json.isNullOrBlank()) return null
        val map = runCatching { mapAdapter.fromJson(json) }.getOrNull() ?: return null
        return decodeActionPayload(map)
    }

    fun encodeBoardMap(state: HeartsMatchState): Map<String, Any> = mapOf(
        "stateJson" to encodeRedactedState(state, recipientSeat = null),
        "revision" to state.revision,
        "roundNumber" to state.roundNumber,
        "phase" to state.phase.name,
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: HeartsMatchState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> {
        val seatByUid = state.players.associate { it.id to it.seat }
        return memberUids
            .filter { it.isNotBlank() && !it.startsWith("bot_") }
            .distinct()
            .associateWith { uid ->
                val json = if (uid == hostUid) {
                    encodeState(state)
                } else {
                    encodeRedactedState(state, recipientSeat = seatByUid[uid])
                }
                mapOf(
                    "stateJson" to json,
                    "revision" to state.revision,
                    "roundNumber" to state.roundNumber,
                    "phase" to state.phase.name,
                )
            }
    }

    fun decodeBoardMap(map: Map<String, Any?>?): HeartsMatchState? {
        val raw = map?.get("stateJson") as? String ?: return null
        return decodeState(raw)
    }

    fun encodeActionPayload(action: HeartsAction): Map<String, Any> = when (action) {
        is HeartsAction.SubmitPass -> mapOf(
            "kind" to "SUBMIT_PASS",
            "seat" to action.seat,
            "cardIds" to action.cardIds,
        )
        is HeartsAction.PlayCard -> mapOf(
            "kind" to "PLAY_CARD",
            "seat" to action.seat,
            "cardId" to action.cardId,
        )
        is HeartsAction.ResolveMoon -> mapOf(
            "kind" to "RESOLVE_MOON",
            "seat" to action.seat,
            "subtractFromSelf" to action.subtractFromSelf,
        )
        HeartsAction.NextHand -> mapOf("kind" to "NEXT_HAND")
        is HeartsAction.SetSeatDisconnected -> mapOf(
            "kind" to "SET_DISCONNECTED",
            "playerId" to action.playerId,
            "disconnected" to action.disconnected,
        )
        is HeartsAction.ReclaimSeat -> mapOf(
            "kind" to "RECLAIM_SEAT",
            "playerId" to action.playerId,
        )
    }

    fun decodeActionPayload(map: Map<String, Any?>?): HeartsAction? {
        if (map == null) return null
        val kind = map["kind"] as? String ?: return null
        return when (kind) {
            "SUBMIT_PASS" -> {
                val seat = (map["seat"] as? Number)?.toInt() ?: return null
                val ids = (map["cardIds"] as? List<*>)?.mapNotNull { it as? String } ?: return null
                HeartsAction.SubmitPass(seat, ids)
            }
            "PLAY_CARD" -> {
                val seat = (map["seat"] as? Number)?.toInt() ?: return null
                val cardId = map["cardId"] as? String ?: return null
                HeartsAction.PlayCard(seat, cardId)
            }
            "RESOLVE_MOON" -> {
                val seat = (map["seat"] as? Number)?.toInt() ?: return null
                val sub = map["subtractFromSelf"] as? Boolean ?: false
                HeartsAction.ResolveMoon(seat, sub)
            }
            "NEXT_HAND" -> HeartsAction.NextHand
            "SET_DISCONNECTED" -> {
                val pid = map["playerId"] as? String ?: return null
                val disc = map["disconnected"] as? Boolean ?: true
                HeartsAction.SetSeatDisconnected(pid, disc)
            }
            "RECLAIM_SEAT" -> {
                val pid = map["playerId"] as? String ?: return null
                HeartsAction.ReclaimSeat(pid)
            }
            else -> null
        }
    }
}
