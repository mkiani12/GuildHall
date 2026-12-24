package com.example.games.chinatown.model

import com.squareup.moshi.JsonClass

typealias GameMode = com.example.core.multiplayer.model.GameMode

enum class GamePhase(val displayTitle: String, val shortHint: String) {
    DEAL_LOTS("Year Lot Selection", "Select your building plots to claim"),
    DRAW_SHOPS("Draw Shop Tiles", "Draw business tiles from the linen bag"),
    TRADE("Trade Desk", "Negotiate cash, lots, and shop tiles"),
    BUILD("Build Businesses", "Place shop tiles on your vacant plots"),
    INCOME("Year-End Ledger", "Collect payouts for every business chain"),
    GAME_OVER("Final Standings", "Year 6 complete — count your fortune"),
}

enum class BusinessType(
    val displayName: String,
    val shortCode: String,
    val maxSize: Int,
    val tileCount: Int,
    val colorHex: Long,
) {
    // Size 3 businesses (6 tiles each = 18 tiles)
    PHOTO_STUDIO("Photo Studio", "PHO", 3, 6, 0xFF4E6E81L),
    TEA_HOUSE("Tea House", "TEA", 3, 6, 0xFF2D7D5AL),
    SEAFOOD("Seafood", "SEA", 3, 6, 0xFF195E83L),

    // Size 4 businesses (7 tiles each = 21 tiles)
    JEWELLERY("Jewellery", "JEW", 4, 7, 0xFF7B4B94L),
    TROPICAL_FISH("Tropical Fish", "FSH", 4, 7, 0xFF1F8A9CL),
    FLORIST("Florist", "FLR", 4, 7, 0xFFC75B7AL),

    // Size 5 businesses (8 tiles each = 24 tiles)
    TAKE_OUT("Take Out", "TKO", 5, 8, 0xFFD47A2CL),
    LAUNDRY("Laundry", "LND", 5, 8, 0xFF3E64A8L),
    DIM_SUM("Dim Sum", "DIM", 5, 8, 0xFFB84A39L),

    // Size 6 businesses (9 tiles each = 27 tiles)
    ANTIQUES("Antiques", "ANT", 6, 9, 0xFF8A6525L),
    FACTORY("Factory", "FAC", 6, 9, 0xFF5A524CL),
    RESTAURANT("Restaurant", "RST", 6, 9, 0xFFA31C1CL);

    companion object {
        fun fromNameSafe(raw: String?): BusinessType? =
            entries.firstOrNull { it.name == raw }
    }
}

enum class TradeStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
    COUNTERED,
    CANCELLED,
}

@JsonClass(generateAdapter = true)
data class LotSpec(
    val lotId: Int,
    val blockId: Int,
    val blockName: String,
    val gridCol: Int,
    val gridRow: Int,
)

@JsonClass(generateAdapter = true)
data class LotState(
    val lotId: Int,
    val ownerId: String? = null,
    val businessType: String? = null, // BusinessType.name or null
)

@JsonClass(generateAdapter = true)
data class PlayerState(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val cash: Int = 50_000,
    val dealtLotIds: List<Int> = emptyList(),
    val pendingKeptLotIds: List<Int> = emptyList(),
    val lotSelectionDone: Boolean = false,
    val shopsDrawnThisYear: Boolean = false,
    val shopHand: List<String> = emptyList(), // List of BusinessType.name
    val doneTrading: Boolean = false,
    val doneBuilding: Boolean = false,
    val lastRoundIncome: Int = 0,
    val dealsClosed: Int = 0,
    val cashSpentInTrades: Int = 0,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val botDifficulty: String? = null,
    val botPersona: String? = null,
    val diplomacyTrust: Map<String, Int> = emptyMap(),
    val disconnectedAtEpochMs: Long? = null,
    val replacedByBotFromHuman: Boolean = false,
    val hostKicked: Boolean = false,
) {
    fun botDifficultyEnum(): ChinatownBotDifficulty =
        ChinatownBotDifficulty.fromNameSafe(botDifficulty)

    fun botPersonaEnum(): ChinatownBotPersona =
        ChinatownBotPersona.fromNameSafe(botPersona)
}

@JsonClass(generateAdapter = true)
data class TradeOffer(
    val offerId: String,
    val fromPlayerId: String,
    val toPlayerId: String,
    val offeredCash: Int = 0,
    val offeredLots: List<Int> = emptyList(),
    val offeredShops: List<String> = emptyList(),
    val requestedCash: Int = 0,
    val requestedLots: List<Int> = emptyList(),
    val requestedShops: List<String> = emptyList(),
    val status: String = TradeStatus.PENDING.name,
    val createdYear: Int = 1,
    val offerIntent: String? = null,
    val counteringOfferId: String? = null,
) {
    fun offerIntentEnum(): TradeOfferIntent? =
        TradeOfferIntent.fromNameSafe(offerIntent)
}

@JsonClass(generateAdapter = true)
data class LedgerEvent(
    val id: String,
    val year: Int,
    val summary: String,
    val category: String = "INFO", // TRADE, BUILD, INCOME, INFO
)

@JsonClass(generateAdapter = true)
data class BusinessChainSummary(
    val ownerId: String,
    val businessType: String,
    val lotIds: List<Int>,
    val blockId: Int,
    val complete: Boolean,
    val payout: Int,
)

@JsonClass(generateAdapter = true)
data class StagedBuildPlacement(
    val playerId: String,
    val lotId: Int,
    val businessType: String,
)

@JsonClass(generateAdapter = true)
data class GameState(
    val sessionId: String,
    val mode: String = GameMode.PASS_AND_PLAY.name,
    val year: Int = 1,
    val phase: String = GamePhase.DEAL_LOTS.name,
    val revision: Int = 0,
    val players: List<PlayerState> = emptyList(),
    val boardLots: Map<String, LotState> = emptyMap(), // key = lotId.toString() for Moshi & Firestore parity
    val lotDeck: List<Int> = emptyList(),
    val discardLotDeck: List<Int> = emptyList(),
    val shopBag: List<String> = emptyList(),
    val tradeOffers: List<TradeOffer> = emptyList(),
    val ledger: List<LedgerEvent> = emptyList(),
    val activeTurnPlayerIndex: Int = 0,
    val stagedBuilds: List<StagedBuildPlacement> = emptyList(),
) {
    fun phaseEnum(): GamePhase =
        GamePhase.entries.firstOrNull { it.name == phase } ?: GamePhase.DEAL_LOTS

    fun modeEnum(): GameMode =
        GameMode.entries.firstOrNull { it.name == mode } ?: GameMode.PASS_AND_PLAY

    fun lot(lotId: Int): LotState = boardLots[lotId.toString()] ?: LotState(lotId)

    fun playerById(id: String): PlayerState? = players.firstOrNull { it.id == id }

    fun stagedBuildsFor(playerId: String): List<StagedBuildPlacement> =
        stagedBuilds.filter { it.playerId == playerId }

    fun buildingPlacementStateFor(playerId: String): BuildingPlacementState =
        BuildingPlacementState.fromStagedBuilds(stagedBuilds, playerId)
}

typealias LobbySeat = com.example.core.multiplayer.model.LobbySeat

@JsonClass(generateAdapter = true)
data class PlayerAction(
    val actionId: String,
    val senderId: String,
    val actionType: String,
    val keptLotIds: List<Int> = emptyList(),
    val targetLotId: Int? = null,
    val shopType: String? = null,
    val tradeOffer: TradeOffer? = null,
    val tradeOfferId: String? = null,
    val acceptTrade: Boolean = false,
    val doneFlag: Boolean = true,
    val undoAll: Boolean = false,
)

object ActionTypes {
    const val KEEP_LOTS = "KEEP_LOTS"
    const val DRAW_SHOPS = "DRAW_SHOPS"
    const val PROPOSE_TRADE = "PROPOSE_TRADE"
    const val RESPOND_TRADE = "RESPOND_TRADE"
    const val TOGGLE_DONE_TRADING = "TOGGLE_DONE_TRADING"
    const val PLACE_SHOP = "PLACE_SHOP"
    const val UNDO_BUILD = "UNDO_BUILD"
    const val TOGGLE_DONE_BUILDING = "TOGGLE_DONE_BUILDING"
    const val ADVANCE_INCOME = "ADVANCE_INCOME"
    const val CHINATOWN_HEARTBEAT = "CHINATOWN_HEARTBEAT"
    const val CHINATOWN_DISCONNECT = "CHINATOWN_DISCONNECT"
    const val CHINATOWN_RECLAIM_SEAT = "CHINATOWN_RECLAIM_SEAT"
}
