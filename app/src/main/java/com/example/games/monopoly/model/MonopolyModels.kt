package com.example.games.monopoly.model

import com.squareup.moshi.JsonClass

enum class MonopolyPhase {
    ROLL_DICE,
    RESOLVE_SPACE,
    AUCTION,
    MANAGE_TURN,
    DEBT_RECOVERY,
    GAME_OVER,
}

enum class MonopolyColorGroup(
    val titleEn: String,
    val titleFa: String,
    val houseCost: Int,
    val expectedCount: Int,
) {
    BROWN("Brown", "قهوه‌ای", 50, 2),
    LIGHT_BLUE("Light Blue", "آبی روشن", 50, 3),
    PINK("Orchid Pink", "صورتی", 100, 3),
    ORANGE("Amber Orange", "نارنجی", 100, 3),
    RED("Crimson Red", "قرمز", 150, 3),
    YELLOW("Ochre Yellow", "زرد", 150, 3),
    GREEN("Emerald Green", "سبز", 200, 3),
    DARK_BLUE("Royal Blue", "آبی تیره", 200, 2),
    RAILROAD("Railroad", "راه‌آهن", 0, 4),
    UTILITY("Utility", "تأسیسات", 0, 2),
    NONE("Special", "ویژه", 0, 0);

    fun isBuildableStreet(): Boolean = houseCost > 0
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
}

enum class MonopolySpaceType {
    GO,
    PROPERTY,
    RAILROAD,
    UTILITY,
    COMMUNITY_CHEST,
    CHANCE,
    INCOME_TAX,
    LUXURY_TAX,
    JAIL,
    FREE_PARKING,
    GO_TO_JAIL,
}

enum class MonopolyToken(val labelEn: String, val labelFa: String, val symbol: String) {
    TOP_HAT("Top Hat", "کلاه سیلندری", "🎩"),
    BRASS_CAR("Brass Car", "خودرو برنجی", "🚗"),
    POCKET_WATCH("Pocket Watch", "ساعت جیبی", "⌚"),
    BATTLESHIP("Battleship", "نبردناو", "⛵"),
    COMPASS("Compass", "قطب‌نما", "🧭"),
    IMPERIAL_CROWN("Imperial Crown", "تاج سلطنتی", "👑");

    fun label(isPersian: Boolean): String = if (isPersian) labelFa else labelEn

    companion object {
        fun forSeat(index: Int): MonopolyToken = entries[index.mod(entries.size)]
    }
}

enum class MonopolyCardDeck {
    CHANCE,
    COMMUNITY_CHEST,
}

enum class MonopolyBotDifficulty {
    CASUAL,
    STRATEGIC,
    TYCOON,
}

@JsonClass(generateAdapter = true)
data class MonopolyMatchConfig(
    val auctionsEnabled: Boolean = true,
    val freeParkingJackpotEnabled: Boolean = false,
    val doubleGoBonusEnabled: Boolean = false,
    val startingCash: Int = 1500,
    val botDifficulty: String = MonopolyBotDifficulty.STRATEGIC.name,
) {
    fun botDifficultyEnum(): MonopolyBotDifficulty =
        runCatching { MonopolyBotDifficulty.valueOf(botDifficulty) }
            .getOrDefault(MonopolyBotDifficulty.STRATEGIC)
}

@JsonClass(generateAdapter = true)
data class MonopolyPropertyState(
    val spaceIndex: Int,
    val ownerId: String? = null,
    /** 0 = unimproved, 1..4 = houses, 5 = hotel */
    val buildingLevel: Int = 0,
    val mortgaged: Boolean = false,
)

@JsonClass(generateAdapter = true)
data class MonopolyPlayerState(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val seatIndex: Int = 0,
    val token: String = MonopolyToken.TOP_HAT.name,
    val isBot: Boolean = false,
    val cash: Int = 1500,
    val position: Int = 0,
    val inJail: Boolean = false,
    val jailTurns: Int = 0,
    val getOutOfJailCards: Int = 0,
    val jailCardDecks: List<String> = emptyList(),
    val bankrupt: Boolean = false,
    val disconnectedBotTakeover: Boolean = false,
    // Career/Achievement match stats
    val auctionsWon: Int = 0,
    val tradesCompleted: Int = 0,
    val rentCollected: Int = 0,
    val highestHotelsOwned: Int = 0,
    val everMortgaged: Boolean = false,
    val propertiesBought: Int = 0,
) {
    fun tokenEnum(): MonopolyToken =
        runCatching { MonopolyToken.valueOf(token) }.getOrDefault(MonopolyToken.forSeat(seatIndex))
}

@JsonClass(generateAdapter = true)
data class MonopolyAuctionState(
    val spaceIndex: Int,
    val highestBid: Int = 0,
    val highestBidderId: String? = null,
    val activeBidderIds: List<String> = emptyList(),
    val currentTurnBidderId: String? = null,
    val initiatorPlayerId: String? = null,
    val isBankruptcyLiquidation: Boolean = false,
    val pendingLiquidationSpaces: List<Int> = emptyList(),
    val bidHistory: List<String> = emptyList(),
    val postLiquidationReturnPhase: String? = null,
    val postLiquidationDebtorWasActive: Boolean = true,
    val postLiquidationCollectCreditorId: String? = null,
    val postLiquidationCollectAmount: Int = 0,
    val postLiquidationCollectReasonEn: String = "",
    val postLiquidationCollectReasonFa: String = "",
    val postLiquidationRemainingCollectDebtorIds: List<String> = emptyList(),
    val payEachCreditorBalances: Map<String, Int> = emptyMap(),
)

@JsonClass(generateAdapter = true)
data class MonopolyDebtState(
    val debtorId: String,
    val creditorId: String? = null, // null = Bank
    val amount: Int,
    val reasonEn: String,
    val reasonFa: String,
    val returnPhase: String = MonopolyPhase.MANAGE_TURN.name,
    val pendingMoveSteps: Int = 0,
    val payEachOtherAmount: Int = 0,
    val remainingCollectDebtorIds: List<String> = emptyList(),
    val isRentDebt: Boolean = false,
) {
    fun reason(isPersian: Boolean): String = if (isPersian) reasonFa else reasonEn
}

@JsonClass(generateAdapter = true)
data class MonopolyTradeOffer(
    val id: String,
    val fromPlayerId: String,
    val toPlayerId: String,
    val offerSpaces: List<Int> = emptyList(),
    val requestSpaces: List<Int> = emptyList(),
    val offerCash: Int = 0,
    val requestCash: Int = 0,
    val offerJailCards: Int = 0,
    val requestJailCards: Int = 0,
    val status: String = "PENDING", // PENDING, ACCEPTED, DECLINED, CANCELLED
)

@JsonClass(generateAdapter = true)
data class MonopolyDrawnCard(
    val deck: String,
    val cardId: String,
    val titleEn: String,
    val titleFa: String,
    val bodyEn: String,
    val bodyFa: String,
    val drawnByPlayerId: String,
    val seq: Int,
) {
    fun deckEnum(): MonopolyCardDeck =
        runCatching { MonopolyCardDeck.valueOf(deck) }.getOrDefault(MonopolyCardDeck.CHANCE)

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun body(isPersian: Boolean): String = if (isPersian) bodyFa else bodyEn
}

enum class MonopolyTransactionKind {
    TRADE,
    MORTGAGE,
    UNMORTGAGE,
    AUCTION_BID,
    AUCTION_WIN,
    FEE_SETTLEMENT,
}

@JsonClass(generateAdapter = true)
data class MonopolyTransactionRecord(
    val seq: Int,
    val round: Int,
    val kind: String,
    val actorId: String,
    val counterpartyId: String? = null,
    val spaceIndices: List<Int> = emptyList(),
    val amount: Int = 0,
    val summaryEn: String,
    val summaryFa: String,
    val detailEn: String = "",
    val detailFa: String = "",
) {
    fun kindEnum(): MonopolyTransactionKind =
        runCatching { MonopolyTransactionKind.valueOf(kind) }.getOrDefault(MonopolyTransactionKind.TRADE)

    fun summary(isPersian: Boolean): String = if (isPersian) summaryFa else summaryEn
    fun detail(isPersian: Boolean): String = if (isPersian) detailFa else detailEn
}

@JsonClass(generateAdapter = true)
data class MonopolyLogEntry(
    val seq: Int,
    val round: Int,
    val textEn: String,
    val textFa: String,
    val actorId: String? = null,
) {
    fun text(isPersian: Boolean): String = if (isPersian) textFa else textEn
}

@JsonClass(generateAdapter = true)
data class MonopolyGameState(
    val matchId: String = "monopoly_local",
    val config: MonopolyMatchConfig = MonopolyMatchConfig(),
    val players: List<MonopolyPlayerState> = emptyList(),
    val properties: Map<Int, MonopolyPropertyState> = emptyMap(),
    val activePlayerIndex: Int = 0,
    val roundNumber: Int = 1,
    val phase: String = MonopolyPhase.ROLL_DICE.name,
    val lastDie1: Int = 1,
    val lastDie2: Int = 1,
    val lastRollSeq: Int = 0,
    val consecutiveDoubles: Int = 0,
    val extraRollPending: Boolean = false,
    val bankHousesRemaining: Int = 32,
    val bankHotelsRemaining: Int = 12,
    val freeParkingPot: Int = 0,
    val chanceDeck: List<String> = emptyList(),
    val communityChestDeck: List<String> = emptyList(),
    val lastDrawnCard: MonopolyDrawnCard? = null,
    val activeAuction: MonopolyAuctionState? = null,
    val pendingDebt: MonopolyDebtState? = null,
    val pendingTrade: MonopolyTradeOffer? = null,
    val winnerId: String? = null,
    val movementFromSpace: Int = 0,
    val movementToSpace: Int = 0,
    val movementPlayerId: String? = null,
    val movementSeq: Int = 0,
    val logs: List<MonopolyLogEntry> = emptyList(),
    val transactions: List<MonopolyTransactionRecord> = emptyList(),
    val revision: Int = 0,
    val rngSeed: Long = 1935L,
) {
    fun phaseEnum(): MonopolyPhase =
        runCatching { MonopolyPhase.valueOf(phase) }.getOrDefault(MonopolyPhase.ROLL_DICE)

    val activePlayer: MonopolyPlayerState?
        get() = players.getOrNull(activePlayerIndex)

    fun playerById(id: String?): MonopolyPlayerState? =
        if (id == null) null else players.firstOrNull { it.id == id }

    val activeNonBankruptPlayers: List<MonopolyPlayerState>
        get() = players.filter { !it.bankrupt }
}
