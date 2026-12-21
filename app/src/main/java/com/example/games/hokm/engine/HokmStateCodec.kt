package com.example.games.hokm.engine

import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmTrumpMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON codec for Hokm match state and remote action envelopes
 * across Local persistence, Nearby P2P packets, and Firestore Online Rooms.
 */
object HokmStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(HokmMatchState::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        com.squareup.moshi.Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )

    fun encodeState(state: HokmMatchState): String = stateAdapter.toJson(state)

    fun decodeState(json: String?): HokmMatchState? {
        if (json.isNullOrBlank()) return null
        return runCatching { stateAdapter.fromJson(json) }.getOrNull()
    }

    /**
     * Redacts other players' private hands and undealt remaining cards before sending over Nearby P2P.
     */
    fun encodeRedactedState(state: HokmMatchState, recipientSeat: Int?): String {
        val redacted = state.copy(
            pendingDealHands = emptyList(),
            players = state.players.map { player ->
                if (recipientSeat != null && player.seat == recipientSeat) {
                    player
                } else {
                    player.copy(
                        hand = player.hand.mapIndexed { idx, _ ->
                            com.example.games.hokm.model.HokmCard(
                                id = "HIDDEN_${player.seat}_$idx",
                                suit = com.example.games.hokm.model.HokmSuit.CLUBS,
                                rank = com.example.games.hokm.model.HokmRank.TWO,
                            )
                        },
                    )
                }
            },
        )
        return encodeState(redacted)
    }

    fun encodeActionJson(action: HokmAction): String =
        mapAdapter.toJson(encodeActionPayload(action))

    fun decodeActionJson(json: String?): HokmAction? {
        if (json.isNullOrBlank()) return null
        val map = runCatching { mapAdapter.fromJson(json) }.getOrNull() ?: return null
        return decodeActionPayload(map)
    }

    fun encodeBoardMap(state: HokmMatchState): Map<String, Any> = mapOf(
        "stateJson" to encodeRedactedState(state, recipientSeat = null),
        "revision" to state.revision,
        "roundNumber" to state.roundNumber,
        "phase" to state.phase.name,
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: HokmMatchState,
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

    fun decodeBoardMap(map: Map<String, Any?>?): HokmMatchState? {
        val raw = map?.get("stateJson") as? String ?: return null
        return decodeState(raw)
    }

    fun encodeActionPayload(action: HokmAction): Map<String, Any> = when (action) {
        HokmAction.ConfirmHakemDraw -> mapOf("kind" to "CONFIRM_HAKEM_DRAW")
        is HokmAction.DeclareTrump -> mapOf(
            "kind" to "DECLARE_TRUMP",
            "seat" to action.seat,
            "mode" to action.mode.id,
        )
        is HokmAction.PlayCard -> mapOf(
            "kind" to "PLAY_CARD",
            "seat" to action.seat,
            "cardId" to action.cardId,
        )
        is HokmAction.DecideBaam -> mapOf(
            "kind" to "DECIDE_BAAM",
            "seat" to action.seat,
            "pushForBaam" to action.pushForBaam,
        )
        HokmAction.NextHand -> mapOf("kind" to "NEXT_HAND")
        is HokmAction.SetSeatDisconnected -> mapOf(
            "kind" to "SET_DISCONNECTED",
            "playerId" to action.playerId,
            "disconnected" to action.disconnected,
        )
        is HokmAction.ReclaimSeat -> mapOf(
            "kind" to "RECLAIM_SEAT",
            "playerId" to action.playerId,
        )
    }

    fun decodeActionPayload(payload: Map<String, Any?>?): HokmAction? {
        if (payload == null) return null
        return when (payload["kind"] as? String) {
            "CONFIRM_HAKEM_DRAW" -> HokmAction.ConfirmHakemDraw
            "DECLARE_TRUMP" -> {
                val seat = (payload["seat"] as? Number)?.toInt() ?: return null
                val mode = HokmTrumpMode.fromId(payload["mode"] as? String) ?: return null
                HokmAction.DeclareTrump(seat = seat, mode = mode)
            }
            "PLAY_CARD" -> {
                val seat = (payload["seat"] as? Number)?.toInt() ?: return null
                val cardId = payload["cardId"] as? String ?: return null
                HokmAction.PlayCard(seat = seat, cardId = cardId)
            }
            "DECIDE_BAAM" -> {
                val seat = (payload["seat"] as? Number)?.toInt() ?: return null
                val push = payload["pushForBaam"] as? Boolean ?: false
                HokmAction.DecideBaam(seat = seat, pushForBaam = push)
            }
            "NEXT_HAND" -> HokmAction.NextHand
            "SET_DISCONNECTED" -> {
                val playerId = payload["playerId"] as? String ?: return null
                val disconnected = payload["disconnected"] as? Boolean ?: true
                HokmAction.SetSeatDisconnected(playerId = playerId, disconnected = disconnected)
            }
            "RECLAIM_SEAT" -> {
                val playerId = payload["playerId"] as? String ?: return null
                HokmAction.ReclaimSeat(playerId = playerId)
            }
            else -> null
        }
    }
}
