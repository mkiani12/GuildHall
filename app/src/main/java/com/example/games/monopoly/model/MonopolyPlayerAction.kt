package com.example.games.monopoly.model

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Network-serializable player action intent for Nearby P2P and Online Firestore rooms.
 */
@JsonClass(generateAdapter = true)
data class MonopolyPlayerAction(
    val type: String, // ROLL_DICE, PAY_BAIL, USE_JAIL_CARD, BUY, DECLINE, BID, PASS_AUCTION, BUILD, SELL, MORTGAGE, UNMORTGAGE, PROPOSE_TRADE, RESPOND_TRADE, SETTLE_DEBT, BANKRUPTCY, END_TURN
    val playerId: String = "",
    val spaceIndex: Int = -1,
    val amount: Int = 0,
    val accept: Boolean = false,
    val targetPlayerId: String = "",
    val offerSpaces: List<Int> = emptyList(),
    val requestSpaces: List<Int> = emptyList(),
    val offerCash: Int = 0,
    val requestCash: Int = 0,
    val offerJailCards: Int = 0,
    val requestJailCards: Int = 0,
) {
    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        private val adapter = moshi.adapter(MonopolyPlayerAction::class.java)

        fun toJson(action: MonopolyPlayerAction): String = adapter.toJson(action)
        fun fromJson(json: String?): MonopolyPlayerAction? =
            if (json.isNullOrBlank()) null else runCatching { adapter.fromJson(json) }.getOrNull()

        fun toMap(action: MonopolyPlayerAction): Map<String, Any> = mapOf(
            "type" to action.type,
            "playerId" to action.playerId,
            "spaceIndex" to action.spaceIndex,
            "amount" to action.amount,
            "accept" to action.accept,
            "targetPlayerId" to action.targetPlayerId,
            "offerSpaces" to action.offerSpaces,
            "requestSpaces" to action.requestSpaces,
            "offerCash" to action.offerCash,
            "requestCash" to action.requestCash,
            "offerJailCards" to action.offerJailCards,
            "requestJailCards" to action.requestJailCards,
        )

        fun fromMap(map: Map<String, Any?>?): MonopolyPlayerAction? {
            if (map == null) return null
            val type = map["type"] as? String ?: return null
            fun intList(key: String): List<Int> =
                (map[key] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
            return MonopolyPlayerAction(
                type = type,
                playerId = map["playerId"] as? String ?: "",
                spaceIndex = (map["spaceIndex"] as? Number)?.toInt() ?: -1,
                amount = (map["amount"] as? Number)?.toInt() ?: 0,
                accept = map["accept"] as? Boolean ?: false,
                targetPlayerId = map["targetPlayerId"] as? String ?: "",
                offerSpaces = intList("offerSpaces"),
                requestSpaces = intList("requestSpaces"),
                offerCash = (map["offerCash"] as? Number)?.toInt() ?: 0,
                requestCash = (map["requestCash"] as? Number)?.toInt() ?: 0,
                offerJailCards = (map["offerJailCards"] as? Number)?.toInt() ?: 0,
                requestJailCards = (map["requestJailCards"] as? Number)?.toInt() ?: 0,
            )
        }
    }
}
