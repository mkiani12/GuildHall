package com.example.games.risk.model

import androidx.compose.runtime.Immutable
import com.example.games.chinatown.model.GameMode
import com.squareup.moshi.JsonClass

enum class RiskPhase {
    SETUP_CLAIM,
    SETUP_REINFORCE,
    REINFORCE,
    ATTACK,
    OCCUPY,
    FORTIFY,
    GAME_OVER,
}

enum class RiskVictoryMode {
    WORLD_DOMINATION,
    SECRET_MISSIONS,
}

enum class RiskSetupStyle {
    AUTO_DEAL,
    MANUAL_DRAFT,
}

enum class RiskBotDifficulty(
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
) {
    EASY(
        titleEn = "Easy",
        titleFa = "آسان",
        descEn = "Relaxed pace with cautious, forgiving moves",
        descFa = "آرام و محتاط، مناسب برای بازی سبک",
    ),
    MEDIUM(
        titleEn = "Medium",
        titleFa = "متوسط",
        descEn = "Balanced continent control and steady attacks",
        descFa = "متعادل در فتح قاره‌ها و حملات حساب‌شده",
    ),
    HARD(
        titleEn = "Hard",
        titleFa = "سخت",
        descEn = "Ruthless chokepoint defense, mission hunting & card sweeps",
        descFa = "هوشمند در دفاع گلوگاه‌ها، مأموریت‌ها و شکار کارت‌ها",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn

    companion object {
        fun fromNameSafe(raw: String?): RiskBotDifficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class RiskContinent(
    val id: String,
    val bonusArmies: Int,
    val titleEn: String,
    val titleFa: String,
    val tintHex: Long,
) {
    NORTH_AMERICA("north_america", 5, "North America", "آمریکای شمالی", 0xFFD99B29L),
    SOUTH_AMERICA("south_america", 2, "South America", "آمریکای جنوبی", 0xFFC85A32L),
    EUROPE("europe", 5, "Europe", "اروپا", 0xFF3E6FA8L),
    AFRICA("africa", 3, "Africa", "آفریقا", 0xFF9C6D3BL),
    ASIA("asia", 7, "Asia", "آسیا", 0xFF2E8562L),
    AUSTRALIA("australia", 2, "Australia", "استرالیا", 0xFF8C4B7EL);

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
}

enum class RiskCardType(val titleEn: String, val titleFa: String) {
    INFANTRY("Infantry", "پیاده‌نظام"),
    CAVALRY("Cavalry", "سواره‌نظام"),
    ARTILLERY("Artillery", "توپخانه"),
    WILD("Wild", "کارت آزاد");

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
}

@Immutable
data class MapPoint(val x: Float, val y: Float)

@Immutable
data class RiskTerritoryDef(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val continent: RiskContinent,
    val center: MapPoint,
    val polygon: List<MapPoint>,
    val neighbors: List<String>,
) {
    fun name(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
}

@Immutable
data class SeaLaneDef(
    val fromId: String,
    val toId: String,
    val isWrapAround: Boolean = false,
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskCard(
    val id: String,
    val territoryId: String?, // null for WILD cards
    val type: String, // RiskCardType.name
) {
    fun typeEnum(): RiskCardType =
        RiskCardType.entries.firstOrNull { it.name == type } ?: RiskCardType.INFANTRY
}

enum class RiskMissionKind {
    CONQUER_TWO_CONTINENTS,
    CONQUER_TWO_CONTINENTS_PLUS_THIRD,
    CONTROL_24_TERRITORIES,
    CONTROL_18_WITH_TWO_ARMIES,
    ELIMINATE_TARGET_OR_24,
}

@Immutable
data class RiskSecretMissionDef(
    val id: String,
    val kind: RiskMissionKind,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
    val requiredContinents: List<RiskContinent> = emptyList(),
    val targetColorIndex: Int? = null,
) {
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn
}

@Immutable
@JsonClass(generateAdapter = true)
data class RiskPlayerState(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val botDifficulty: String = RiskBotDifficulty.MEDIUM.name,
    val originalHumanSeat: Boolean = false,
    val disconnectedAtEpochMs: Long? = null,
    val replacedByBotReason: String? = null, // "DISCONNECT_TIMEOUT" or "HOST_KICKED"
    val isEliminated: Boolean = false,
    val reinforcementsRemaining: Int = 0,
    val cards: List<RiskCard> = emptyList(),
    val secretMissionId: String? = null,
    val eliminatedByPlayerId: String? = null,
    val territoriesConquered: Int = 0,
    val battlesWon: Int = 0,
    val continentsHeldPeak: Int = 0,
    val cardSetsTraded: Int = 0,
) {
    fun botDifficultyEnum(): RiskBotDifficulty = RiskBotDifficulty.fromNameSafe(botDifficulty)
}

@Immutable
@JsonClass(generateAdapter = true)
data class RiskTerritoryState(
    val territoryId: String,
    val ownerId: String? = null,
    val armies: Int = 0,
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskBattleReport(
    val attackerId: String,
    val defenderId: String,
    val fromTerritoryId: String,
    val toTerritoryId: String,
    val attackerDice: List<Int>,
    val defenderDice: List<Int>,
    val attackerLosses: Int,
    val defenderLosses: Int,
    val conquered: Boolean,
    val wasBlitz: Boolean = false,
    val roundsFought: Int = 1,
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskPendingOccupy(
    val fromTerritoryId: String,
    val toTerritoryId: String,
    val minArmies: Int,
    val maxArmies: Int,
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskLogEntry(
    val id: String,
    val turn: Int,
    val summary: String,
    val category: String = "INFO", // INFO, REINFORCE, BATTLE, CONQUEST, MOVE, CARD, VICTORY
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskReinforcementPlacement(
    val territoryId: String,
    val count: Int,
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskGameState(
    val sessionId: String,
    val mode: String = GameMode.PASS_AND_PLAY.name,
    val victoryMode: String = RiskVictoryMode.WORLD_DOMINATION.name,
    val setupStyle: String = RiskSetupStyle.AUTO_DEAL.name,
    val turnNumber: Int = 1,
    val activePlayerIndex: Int = 0,
    val phase: String = RiskPhase.REINFORCE.name,
    val revision: Int = 0,
    val players: List<RiskPlayerState> = emptyList(),
    val territories: Map<String, RiskTerritoryState> = emptyMap(),
    val cardDeck: List<RiskCard> = emptyList(),
    val discardPile: List<RiskCard> = emptyList(),
    val setsTradedCount: Int = 0,
    val conqueredTerritoryThisTurn: Boolean = false,
    val fortifiedThisTurn: Boolean = false,
    val pendingOccupy: RiskPendingOccupy? = null,
    val lastBattleReport: RiskBattleReport? = null,
    val winnerId: String? = null,
    val winReasonEn: String? = null,
    val winReasonFa: String? = null,
    val battleLog: List<RiskLogEntry> = emptyList(),
    val turnReinforcements: List<RiskReinforcementPlacement> = emptyList(),
    val defaultBotDifficulty: String = RiskBotDifficulty.MEDIUM.name,
) {
    fun phaseEnum(): RiskPhase =
        RiskPhase.entries.firstOrNull { it.name == phase } ?: RiskPhase.REINFORCE

    fun modeEnum(): GameMode =
        GameMode.entries.firstOrNull { it.name == mode } ?: GameMode.PASS_AND_PLAY

    fun victoryModeEnum(): RiskVictoryMode =
        RiskVictoryMode.entries.firstOrNull { it.name == victoryMode } ?: RiskVictoryMode.WORLD_DOMINATION

    fun setupStyleEnum(): RiskSetupStyle =
        RiskSetupStyle.entries.firstOrNull { it.name == setupStyle } ?: RiskSetupStyle.AUTO_DEAL

    fun defaultBotDifficultyEnum(): RiskBotDifficulty =
        RiskBotDifficulty.fromNameSafe(defaultBotDifficulty)

    fun activePlayer(): RiskPlayerState? = players.getOrNull(activePlayerIndex)

    fun playerById(id: String?): RiskPlayerState? = players.firstOrNull { it.id == id }
}

object RiskActionTypes {
    const val CLAIM_TERRITORY = "RISK_CLAIM_TERRITORY"
    const val PLACE_TROOPS = "RISK_PLACE_TROOPS"
    const val UNDO_REINFORCE = "RISK_UNDO_REINFORCE"
    const val CONFIRM_REINFORCE = "RISK_CONFIRM_REINFORCE"
    const val TRADE_CARDS = "RISK_TRADE_CARDS"
    const val ATTACK = "RISK_ATTACK"
    const val BLITZ = "RISK_BLITZ"
    const val OCCUPY = "RISK_OCCUPY"
    const val END_ATTACK = "RISK_END_ATTACK"
    const val FORTIFY = "RISK_FORTIFY"
    const val SKIP_FORTIFY = "RISK_SKIP_FORTIFY"
    const val END_TURN = "RISK_END_TURN"
    const val HEARTBEAT = "RISK_HEARTBEAT"
    const val DISCONNECT = "RISK_DISCONNECT"
    const val RECLAIM_SEAT = "RISK_RECLAIM_SEAT"
}

@Immutable
@JsonClass(generateAdapter = true)
data class RiskAction(
    val actionId: String = "",
    val senderId: String = "",
    val actionType: String,
    val territoryId: String? = null,
    val fromId: String? = null,
    val toId: String? = null,
    val count: Int = 1,
    val attackDice: Int = 3,
    val stopAtArmies: Int = 1,
    val cardIds: List<String> = emptyList(),
    val manualAttackerDice: List<Int> = emptyList(),
    val manualDefenderDice: List<Int> = emptyList(),
    val autoFinalize: Boolean = true,
)

/**
 * Side-effect summary emitted by RiskEngine after applying an action so ViewModels can
 * update Daily Missions, sound effects, and battle visual cues accurately.
 */
data class RiskActionOutcome(
    val state: RiskGameState,
    val accepted: Boolean = true,
    val errorMessage: String? = null,
    val battleReport: RiskBattleReport? = null,
    val territoryConqueredId: String? = null,
    val cardSetTraded: Boolean = false,
    val continentsBonusEarnedCount: Int = 0,
    val newlyFinished: Boolean = false,
)
