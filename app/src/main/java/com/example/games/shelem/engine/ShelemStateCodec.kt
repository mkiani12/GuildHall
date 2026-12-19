package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemSuit
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Serialization for local saves and Firestore's generic rawBoardState channel.
 *
 * The whole state is stored as one JSON string inside the board map. That
 * keeps hands, trick history, bidding and the bot-visible public log in one
 * atomic document while still being readable by the shared online layer.
 */
object ShelemStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(ShelemMatchState::class.java)
    private val mapAdapter = moshi.adapter<Map<String, Any?>>(
        Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java),
    )

    fun encodeJson(state: ShelemMatchState): String =
        stateAdapter.toJson(state)

    /**
     * Network snapshot for one nearby seat: only that player's hand is
     * serialized. Opponents keep their hand counts via opaque placeholder
     * cards, the face-down widow is hidden at the start of the hand, and the
     * declarer's buried widow is removed until scoring.
     *
     * The original dealt widow is deliberately empty here until the hand is
     * scored: it may only be rendered in the end-of-hand summary.
     */
    fun encodeRedactedJson(state: ShelemMatchState, viewerSeat: Int?): String {
        val revealed = state.phase == com.example.games.shelem.model.ShelemPhase.HAND_SCORING ||
            state.phase == com.example.games.shelem.model.ShelemPhase.MATCH_OVER
        val discardIds = state.discard.map { it.id }.toSet()
        fun hiddenCard(seat: Int, index: Int, prefix: String = "HIDDEN"): com.example.games.shelem.model.ShelemCard =
            com.example.games.shelem.model.ShelemCard(
                id = "${prefix}_${seat}_$index",
                kind = com.example.games.shelem.model.ShelemCardKind.STANDARD,
                suit = com.example.games.shelem.model.ShelemSuit.CLUBS,
                rank = com.example.games.shelem.model.ShelemRank.TWO,
            )
        val redactedPlayers = state.players.map { player ->
            val hideHand = player.seat != viewerSeat
            val hideBuried = player.seat == state.declarerSeat &&
                viewerSeat != state.declarerSeat &&
                !revealed
            player.copy(
                hand = if (hideHand) {
                    List(player.hand.size) { index -> hiddenCard(player.seat, index) }
                } else {
                    player.hand
                },
                captured = if (hideBuried) {
                    player.captured.filterNot { it.id in discardIds }
                } else {
                    player.captured
                },
            )
        }
        val redacted = state.copy(
            players = redactedPlayers,
            // The facedown widow is never serialized before scoring; only its
            // card count survives as opaque placeholders.
            widow = if (revealed || state.widow.isEmpty()) {
                state.widow
            } else {
                state.widow.mapIndexed { index, _ -> hiddenCard(-1, index, "HIDDEN_WIDOW") }
            },
            dealtWidow = if (revealed) state.dealtWidow else emptyList(),
            widowPickedCardIds = if (revealed || viewerSeat == state.declarerSeat) {
                state.widowPickedCardIds
            } else {
                emptySet()
            },
            discard = if (revealed || viewerSeat == state.declarerSeat) state.discard else emptyList(),
            widowCardIds = if (viewerSeat == state.declarerSeat) state.widowCardIds else emptyList(),
        )
        return encodeJson(redacted)
    }

    fun decodeJson(json: String): ShelemMatchState? =
        runCatching { stateAdapter.fromJson(json) }.getOrNull()

    fun encodeBoardMap(state: ShelemMatchState): Map<String, Any> = mapOf(
        "stateJson" to encodeRedactedJson(state, viewerSeat = null),
        "round" to state.roundNumber,
        "phase" to state.phase.name,
        "revision" to state.revision,
        "declarerSeat" to (state.declarerSeat ?: -1),
        "currentSeat" to (state.currentSeat ?: -1),
        "team0" to state.teamScores.getOrElse(0) { 0 },
        "team1" to state.teamScores.getOrElse(1) { 0 },
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: ShelemMatchState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> {
        val seatByUid = state.players.associate { it.id to it.seat }
        return memberUids
            .filter { it.isNotBlank() && !it.startsWith("bot_") }
            .distinct()
            .associateWith { uid ->
                val json = if (uid == hostUid) {
                    encodeJson(state)
                } else {
                    encodeRedactedJson(state, viewerSeat = seatByUid[uid])
                }
                mapOf(
                    "stateJson" to json,
                    "round" to state.roundNumber,
                    "phase" to state.phase.name,
                    "revision" to state.revision,
                    "declarerSeat" to (state.declarerSeat ?: -1),
                    "currentSeat" to (state.currentSeat ?: -1),
                    "team0" to state.teamScores.getOrElse(0) { 0 },
                    "team1" to state.teamScores.getOrElse(1) { 0 },
                )
            }
    }

    fun decodeBoardMap(map: Map<String, Any?>): ShelemMatchState? {
        val json = map["stateJson"] as? String ?: return null
        return decodeJson(json)
    }

    fun encodeActionJson(action: ShelemAction): String =
        mapAdapter.toJson(encodeAction(action))

    fun decodeActionJson(raw: String?): ShelemAction? =
        raw?.takeIf { it.isNotBlank() }
            ?.let { runCatching { mapAdapter.fromJson(it) }.getOrNull() }
            ?.let(::decodeAction)

    fun encodeAction(action: ShelemAction): Map<String, Any> = buildMap {
        put("type", action.actionType())
        action.seat?.let { put("seat", it) }
        when (action) {
            is ShelemAction.Bid -> put("amount", action.amount)
            is ShelemAction.ProposePartner -> put("candidateSeat", action.candidateSeat)
            is ShelemAction.RespondPartner -> put("accept", action.accept)
            is ShelemAction.DiscardWidow -> put("cardIds", action.cardIds)
            is ShelemAction.DeclareTrump -> put("suit", action.suit.name)
            is ShelemAction.PlayCard -> put("cardId", action.cardId)
            is ShelemAction.Pass,
            is ShelemAction.GoSolo,
            ShelemAction.NextHand,
            ShelemAction.Redeal,
            -> Unit
        }
    }

    fun decodeAction(map: Map<String, Any?>): ShelemAction? {
        val type = map["type"] as? String ?: return null
        val seat = (map["seat"] as? Number)?.toInt()
        return when (type) {
            "BID" -> {
                val amount = (map["amount"] as? Number)?.toInt()
                if (seat == null || amount == null) null else ShelemAction.Bid(seat, amount)
            }
            "PASS" -> seat?.let(ShelemAction::Pass)
            "PROPOSE_PARTNER" -> {
                val candidate = (map["candidateSeat"] as? Number)?.toInt()
                if (seat == null || candidate == null) null else ShelemAction.ProposePartner(seat, candidate)
            }
            "RESPOND_PARTNER" -> {
                val accept = map["accept"] as? Boolean
                if (seat == null || accept == null) null else ShelemAction.RespondPartner(seat, accept)
            }
            "GO_SOLO" -> seat?.let(ShelemAction::GoSolo)
            "DISCARD_WIDOW" -> {
                val ids = (map["cardIds"] as? List<*>)?.mapNotNull { it as? String }
                if (seat == null || ids == null) null else ShelemAction.DiscardWidow(seat, ids)
            }
            "DECLARE_TRUMP" -> {
                val suit = ShelemSuit.fromId(
                    (map["suit"] as? String)?.takeIf { it.length == 1 }
                        ?: (map["suit"] as? String)?.let { name ->
                            ShelemSuit.entries.firstOrNull { it.name == name }?.id
                        },
                )
                if (seat == null || suit == null) null else ShelemAction.DeclareTrump(seat, suit)
            }
            "PLAY_CARD" -> {
                val cardId = map["cardId"] as? String
                if (seat == null || cardId == null) null else ShelemAction.PlayCard(seat, cardId)
            }
            "NEXT_HAND" -> ShelemAction.NextHand
            "REDEAL" -> ShelemAction.Redeal
            else -> null
        }
    }

    private fun ShelemAction.actionType(): String = when (this) {
        is ShelemAction.Bid -> "BID"
        is ShelemAction.Pass -> "PASS"
        is ShelemAction.ProposePartner -> "PROPOSE_PARTNER"
        is ShelemAction.RespondPartner -> "RESPOND_PARTNER"
        is ShelemAction.GoSolo -> "GO_SOLO"
        is ShelemAction.DiscardWidow -> "DISCARD_WIDOW"
        is ShelemAction.DeclareTrump -> "DECLARE_TRUMP"
        is ShelemAction.PlayCard -> "PLAY_CARD"
        ShelemAction.NextHand -> "NEXT_HAND"
        ShelemAction.Redeal -> "REDEAL"
    }
}
