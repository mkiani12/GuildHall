package com.example.games.haftkhabis.engine

import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON serialization & privacy-redaction codec for Haft Khabis Royal.
 *
 * - Full JSON encode/decode for local auto-save, Nearby P2P, & Firestore state sync.
 * - Per-seat redacted encoding for Nearby P2P guests (other players' hands and
 *   face-down draw stock are redacted to preserve card counts without leaking identities).
 */
object HaftKhabisStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(HaftKhabisMatchState::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )

    fun encodeFullState(state: HaftKhabisMatchState): String = stateAdapter.toJson(state)

    fun decodeState(raw: String?): HaftKhabisMatchState? {
        if (raw.isNullOrBlank()) return null
        return runCatching { stateAdapter.fromJson(raw) }.getOrNull()
    }

    fun encodeRedactedState(state: HaftKhabisMatchState, viewerSeat: Int): String {
        val redactedPlayers = state.players.map { player ->
            if (player.seat == viewerSeat) {
                player
            } else {
                // Keep exact hand size without revealing card identities
                player.copy(
                    hand = List(player.hand.size) {
                        HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.TWO)
                    },
                )
            }
        }
        val redactedStock = List(state.drawStock.size) {
            HaftKhabisCard(HaftKhabisSuit.SPADES, HaftKhabisRank.TWO)
        }
        val safeDiscard = state.discardPile.takeLast(1)
        val isMatchOver = state.phase == com.example.games.haftkhabis.model.HaftKhabisPhase.MATCH_OVER
        val safeDrawnPlayable = if (isMatchOver || viewerSeat == state.currentSeat) {
            state.drawnPlayableCardId
        } else {
            null
        }
        val redacted = state.copy(
            players = redactedPlayers,
            drawStock = redactedStock,
            discardPile = safeDiscard,
            drawnPlayableCardId = safeDrawnPlayable,
        )
        return encodeFullState(redacted)
    }

    fun encodeAction(action: HaftKhabisAction): String = encodeOnlineActionPayload(action)

    fun decodeAction(raw: String?): HaftKhabisAction? = decodeOnlineActionPayload(raw)

    /**
     * Compact JSON action serializer for Nearby P2P & Firestore `OnlineActionEnvelope`.
     */
    fun encodeOnlineActionPayload(action: HaftKhabisAction): String =
        mapAdapter.toJson(encodeActionPayloadMap(action))

    fun decodeOnlineActionPayload(raw: String?): HaftKhabisAction? {
        if (raw.isNullOrBlank()) return null
        val payload = runCatching { mapAdapter.fromJson(raw) }.getOrNull() ?: return null
        return decodeActionPayloadMap(payload)
    }

    fun encodeBoardMap(state: HaftKhabisMatchState): Map<String, Any> = mapOf(
        "stateJson" to encodeRedactedState(state, viewerSeat = -1),
        "roundNumber" to state.roundNumber,
        "phase" to state.phase.name,
        "playerCount" to state.seatCount,
        "matchMode" to state.rules.matchMode.name,
        "activeSuit" to state.activeSuit.name,
        "pendingDrawPenalty" to state.pendingDrawPenalty,
        "stateVersion" to state.stateVersion,
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: HaftKhabisMatchState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> {
        val seatByUid = state.players.associate { it.playerId to it.seat }
        return memberUids
            .filter { it.isNotBlank() && !it.startsWith("bot_") }
            .distinct()
            .associateWith { uid ->
                val json = if (uid == hostUid) {
                    encodeFullState(state)
                } else {
                    encodeRedactedState(state, viewerSeat = seatByUid[uid] ?: -1)
                }
                mapOf(
                    "stateJson" to json,
                    "roundNumber" to state.roundNumber,
                    "phase" to state.phase.name,
                    "playerCount" to state.seatCount,
                    "matchMode" to state.rules.matchMode.name,
                    "activeSuit" to state.activeSuit.name,
                    "pendingDrawPenalty" to state.pendingDrawPenalty,
                    "stateVersion" to state.stateVersion,
                )
            }
    }

    fun decodeBoardMap(rawBoardState: Map<String, Any?>?): HaftKhabisMatchState? {
        val raw = rawBoardState?.get("stateJson") as? String ?: return null
        return decodeState(raw)
    }

    fun encodeActionPayloadMap(action: HaftKhabisAction): Map<String, Any> = when (action) {
        is HaftKhabisAction.PlayCard -> mapOf("op" to "PLAY_CARD", "seat" to action.seat, "cardId" to action.cardId)
        is HaftKhabisAction.DrawFromStock -> mapOf("op" to "DRAW", "seat" to action.seat)
        is HaftKhabisAction.PassAfterDraw -> mapOf("op" to "PASS_DRAW", "seat" to action.seat)
        is HaftKhabisAction.EndBonusPlay -> mapOf("op" to "END_BONUS", "seat" to action.seat)
        is HaftKhabisAction.ChooseSuit -> mapOf("op" to "CHOOSE_SUIT", "seat" to action.seat, "suit" to action.suit.name)
        is HaftKhabisAction.ChooseTarget -> mapOf("op" to "CHOOSE_TARGET", "seat" to action.seat, "targetSeat" to action.targetSeat)
        is HaftKhabisAction.DeclareTakKart -> mapOf("op" to "TAK_KART", "seat" to action.seat)
        is HaftKhabisAction.CatchTakKart -> mapOf("op" to "CATCH_TAK_KART", "catcherSeat" to action.catcherSeat, "targetSeat" to action.targetSeat)
        is HaftKhabisAction.NextRound -> mapOf("op" to "NEXT_ROUND")
    }

    fun decodeActionPayloadMap(payload: Map<String, Any?>?): HaftKhabisAction? {
        if (payload == null) return null
        val op = payload["op"] as? String ?: return null
        val seat = (payload["seat"] as? Number)?.toInt() ?: 0
        return when (op) {
            "PLAY_CARD" -> {
                val cardId = payload["cardId"] as? String ?: return null
                HaftKhabisAction.PlayCard(seat, cardId)
            }
            "DRAW" -> HaftKhabisAction.DrawFromStock(seat)
            "PASS_DRAW" -> HaftKhabisAction.PassAfterDraw(seat)
            "END_BONUS" -> HaftKhabisAction.EndBonusPlay(seat)
            "CHOOSE_SUIT" -> {
                val suitName = payload["suit"] as? String ?: return null
                val suit = HaftKhabisSuit.entries.firstOrNull { it.name == suitName } ?: return null
                HaftKhabisAction.ChooseSuit(seat, suit)
            }
            "CHOOSE_TARGET" -> {
                val targetSeat = (payload["targetSeat"] as? Number)?.toInt() ?: return null
                HaftKhabisAction.ChooseTarget(seat, targetSeat)
            }
            "TAK_KART" -> HaftKhabisAction.DeclareTakKart(seat)
            "CATCH_TAK_KART" -> {
                val catcherSeat = (payload["catcherSeat"] as? Number)?.toInt() ?: seat
                val targetSeat = (payload["targetSeat"] as? Number)?.toInt() ?: return null
                HaftKhabisAction.CatchTakKart(catcherSeat, targetSeat)
            }
            "NEXT_ROUND" -> HaftKhabisAction.NextRound
            else -> null
        }
    }

    fun buildSummaryMap(state: HaftKhabisMatchState): Map<String, Any> {
        val scoresJson = state.players.joinToString(prefix = "[", postfix = "]") { it.totalPoints.toString() }
        return mapOf(
            "roundNumber" to state.roundNumber,
            "phase" to state.phase.name,
            "playerCount" to state.seatCount,
            "matchMode" to state.rules.matchMode.name,
            "activeSuit" to state.activeSuit.name,
            "pendingDrawPenalty" to state.pendingDrawPenalty,
            "scoresJson" to scoresJson,
        )
    }
}
