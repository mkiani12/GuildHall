package com.example.games.mars.model

/**
 * Official Terraforming Mars card tags (Base Game + Corporate Era).
 */
enum class MarsTag {
    BUILDING,
    SPACE,
    SCIENCE,
    POWER,
    EARTH,
    JOVIAN,
    PLANT,
    MICROBE,
    ANIMAL,
    CITY,
    EVENT,
    WILD,
}

enum class MarsCardCategory {
    ACTIVE_BLUE,
    AUTOMATED_GREEN,
    EVENT_RED,
    PRELUDE_PINK,
}

enum class MarsExpansionOrigin {
    BASE,
    CORPORATE_ERA,
    PRELUDE,
    PROMO,
    COLONIES,
    VENUS_NEXT,
    TURMOIL,
    PRELUDE_2,
}

enum class MarsResourceType {
    MC,
    STEEL,
    TITANIUM,
    PLANTS,
    ENERGY,
    HEAT,
}

/**
 * Special resources that accumulate on blue active project cards.
 */
enum class CardResourceType {
    NONE,
    MICROBE,
    ANIMAL,
    SCIENCE,
    FIGHTER,
    ASTEROID,
}

/**
 * All tile types that can be placed on Mars (and off-board orbital colonies).
 */
enum class MarsTileType {
    OCEAN,
    GREENERY,
    CITY,
    CAPITAL,
    COMMERCIAL_DISTRICT,
    ECOLOGICAL_ZONE,
    INDUSTRIAL_CENTER,
    LAVA_FLOWS,
    MINING_AREA,
    MINING_RIGHTS,
    MOHOLE_AREA,
    NATURAL_PRESERVE,
    NUCLEAR_ZONE,
    RESTRICTED_AREA,
}

enum class HexBonus {
    STEEL,
    TITANIUM,
    PLANT,
    CARD,
}

data class MarsHexSpace(
    val id: String,
    val q: Int,
    val r: Int,
    val row: Int,
    val col: Int,
    val name: String = "",
    val isOceanReserved: Boolean = false,
    val isNoctisReserved: Boolean = false,
    val isVolcanic: Boolean = false,
    val isOffBoard: Boolean = false,
    val bonuses: List<HexBonus> = emptyList(),
    val tileType: MarsTileType? = null,
    val ownerId: String? = null,
    val landClaimedBy: String? = null,
) {
    val isEmpty: Boolean get() = tileType == null
    val isCityTile: Boolean get() = tileType == MarsTileType.CITY || tileType == MarsTileType.CAPITAL
    val isGreeneryTile: Boolean get() = tileType == MarsTileType.GREENERY
    val isOceanTile: Boolean get() = tileType == MarsTileType.OCEAN
}

enum class MarsMilestone {
    TERRAFORMER, // TR >= 35
    MAYOR,       // >= 3 City tiles on Mars
    GARDENER,    // >= 3 Greenery tiles on Mars
    BUILDER,     // >= 8 Building tags in play
    PLANNER,     // >= 16 cards in hand
}

enum class MarsAward {
    LANDLORD,    // Most owned tiles on Mars
    BANKER,      // Highest M€ production
    SCIENTIST,   // Most Science tags in play
    THERMALIST,  // Most Heat resources
    MINER,       // Most Steel + Titanium resources
}

enum class MarsStandardProject(val baseCost: Int) {
    SELL_PATENTS(0),
    POWER_PLANT(11),
    ASTEROID(14),
    AQUIFER(18),
    GREENERY(23),
    CITY(25),
}

enum class MarsPhase {
    MARS_CORP_SELECT,
    MARS_PRELUDE,
    MARS_RESEARCH_DRAFT,
    MARS_RESEARCH_BUY,
    MARS_ACTION,
    MARS_PRODUCTION,
    MARS_FINAL_GREENERY,
    MARS_GAME_OVER,
}

enum class MarsPlayMode {
    SOLO_14_GEN,
    PASS_AND_PLAY,
    NEARBY_LOCAL,
    ONLINE,
}

enum class MarsLogCategory {
    GENERATION,
    CORPORATION,
    CARD_PLAYED,
    CARD_ACTION,
    STANDARD_PROJECT,
    TILE_PLACED,
    CONVERSION,
    MILESTONE_AWARD,
    ATTACK,
    GLOBAL_BONUS,
    RESEARCH_PASS,
}

data class MarsLogEntry(
    val id: Int = 0,
    val generation: Int = 1,
    val category: MarsLogCategory = MarsLogCategory.GENERATION,
    val actorPlayerId: String? = null,
    val actorName: String = "",
    val actorColorHex: Long = 0xFFD27D46L,
    val titleEn: String = "",
    val titleFa: String = "",
    val detailEn: String = "",
    val detailFa: String = "",
    val cardId: String? = null,
    val secondaryCardId: String? = null,
    val corporationId: String? = null,
    val paidCostMc: Int? = null,
    val paymentSummary: String = "",
    val targetPlayerName: String = "",
    val hexLabel: String = "",
    val deltasSummary: String = "",
) {
    fun title(isPersian: Boolean): String = if (isPersian && titleFa.isNotBlank()) titleFa else titleEn
    fun detail(isPersian: Boolean): String = if (isPersian && detailFa.isNotBlank()) detailFa else detailEn
}

data class MarsResourceBundle(
    val mc: Int = 0,
    val steel: Int = 0,
    val titanium: Int = 0,
    val plants: Int = 0,
    val energy: Int = 0,
    val heat: Int = 0,
) {
    operator fun get(type: MarsResourceType): Int = when (type) {
        MarsResourceType.MC -> mc
        MarsResourceType.STEEL -> steel
        MarsResourceType.TITANIUM -> titanium
        MarsResourceType.PLANTS -> plants
        MarsResourceType.ENERGY -> energy
        MarsResourceType.HEAT -> heat
    }

    fun add(type: MarsResourceType, delta: Int, minVal: Int = 0): MarsResourceBundle = when (type) {
        MarsResourceType.MC -> copy(mc = (mc + delta).coerceAtLeast(minVal))
        MarsResourceType.STEEL -> copy(steel = (steel + delta).coerceAtLeast(minVal))
        MarsResourceType.TITANIUM -> copy(titanium = (titanium + delta).coerceAtLeast(minVal))
        MarsResourceType.PLANTS -> copy(plants = (plants + delta).coerceAtLeast(minVal))
        MarsResourceType.ENERGY -> copy(energy = (energy + delta).coerceAtLeast(minVal))
        MarsResourceType.HEAT -> copy(heat = (heat + delta).coerceAtLeast(minVal))
    }

    fun plus(other: MarsResourceBundle, mcMin: Int = 0, otherMin: Int = 0): MarsResourceBundle =
        MarsResourceBundle(
            mc = (mc + other.mc).coerceAtLeast(mcMin),
            steel = (steel + other.steel).coerceAtLeast(otherMin),
            titanium = (titanium + other.titanium).coerceAtLeast(otherMin),
            plants = (plants + other.plants).coerceAtLeast(otherMin),
            energy = (energy + other.energy).coerceAtLeast(otherMin),
            heat = (heat + other.heat).coerceAtLeast(otherMin),
        )
}

data class MarsPayment(
    val mc: Int = 0,
    val steel: Int = 0,
    val titanium: Int = 0,
    val heat: Int = 0,
    val psychrophilesMicrobes: Int = 0,
)

enum class MarsPromptKind {
    PLACE_TILE,
    PLACE_OCEAN,
    CHOOSE_TARGET_PLAYER_RESOURCE,
    CHOOSE_TARGET_PLAYER_PRODUCTION,
    CHOOSE_CARD_FOR_RESOURCE,
    COPY_BUILDING_PRODUCTION,
    SELL_PATENTS,
    SELECT_CARD_TO_DISCARD_FOR_DRAW,
    LAND_CLAIM,
    ELECTRO_CATAPULT_SELL,
    PLAY_CARD_FROM_PRELUDE,
    CHOOSE_VALLEY_TRUST_PRELUDE,
    CHOOSE_FREE_AWARD,
    CHOOSE_ROBINSON_PRODUCTION,
    CHOOSE_OPTION,
    CHOOSE_KEEP_CARDS,
    CHOOSE_REFRESH_ACTION_CARD,
}

data class MarsPendingPrompt(
    val kind: MarsPromptKind,
    val playerId: String,
    val sourceCardId: String = "",
    val tileType: MarsTileType? = null,
    val remainingCount: Int = 1,
    val validHexIds: List<String> = emptyList(),
    val targetResourceType: MarsResourceType? = null,
    val targetAmount: Int = 0,
    val cardResourceType: CardResourceType = CardResourceType.NONE,
    val candidateCardIds: List<String> = emptyList(),
    val titleEn: String = "",
    val titleFa: String = "",
    val optional: Boolean = false,
)

data class MarsPlayerState(
    val seatIndex: Int,
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorHex: Long = 0xFFE08E45L,
    val isBot: Boolean = false,
    val onlineUid: String? = null,
    val disconnectedAtEpochMs: Long? = null,
    val replacedByBotFromHuman: Boolean = false,
    val hostKicked: Boolean = false,
    val corporationId: String = "",
    val tr: Int = 20,
    val resources: MarsResourceBundle = MarsResourceBundle(),
    val production: MarsResourceBundle = MarsResourceBundle(),
    val handCardIds: List<String> = emptyList(),
    val playedCardIds: List<String> = emptyList(),
    val playedEventIds: List<String> = emptyList(),
    val cardResources: Map<String, Int> = emptyMap(),
    val usedActionCardIds: Set<String> = emptySet(),
    val passedThisGeneration: Boolean = false,
    val trRaisedThisGeneration: Boolean = false,
    val specialDesignNextBonus: Int = 0,
    val indenturedWorkersDiscount: Int = 0,
    val actionsTakenThisTurn: Int = 0,
    // Setup & Research Draft buffers
    val offeredCorpIds: List<String> = emptyList(),
    val offeredCardIds: List<String> = emptyList(),
    val offeredPreludeIds: List<String> = emptyList(),
    val pendingPreludeIds: List<String> = emptyList(),
    val corpFirstActionDone: Boolean = false,
    val draftPackIds: List<String> = emptyList(),
    val draftPickedIds: List<String> = emptyList(),
    val draftSubmittedPickId: String? = null,
    val setupConfirmed: Boolean = false,
    val researchConfirmed: Boolean = false,
    val finalGreeneryDone: Boolean = false,
)

data class MarsVpBreakdown(
    val playerId: String,
    val playerName: String,
    val corporationId: String,
    val colorHex: Long,
    val trVp: Int,
    val milestoneVp: Int,
    val awardVp: Int,
    val greeneryVp: Int,
    val cityVp: Int,
    val cardVp: Int,
    val totalVp: Int,
    val tieBreakerMc: Int,
    val rank: Int,
)

data class MarsPendingAwardUndo(
    val playerId: String = "",
    val milestone: MarsMilestone? = null,
    val award: MarsAward? = null,
    val payment: MarsPayment = MarsPayment(),
    val logEntryId: Int = 0,
    val plainLogLine: String = "",
)

data class MarsMatchState(
    val matchId: String = "",
    val mode: MarsPlayMode = MarsPlayMode.PASS_AND_PLAY,
    val corporateEra: Boolean = true,
    val preludeEnabled: Boolean = false,
    val bonusExpansionsEnabled: Boolean = false,
    val draftEnabled: Boolean = true,
    val generation: Int = 1,
    val maxSoloGenerations: Int = 14,
    val temperature: Int = -30, // -30..+8 step 2 (19 steps)
    val oxygen: Int = 0,        // 0..14 step 1 (14 steps)
    val oceansPlaced: Int = 0,  // 0..9
    val firstPlayerIndex: Int = 0,
    val activePlayerIndex: Int = 0,
    val phase: MarsPhase = MarsPhase.MARS_CORP_SELECT,
    val hexes: List<MarsHexSpace> = emptyList(),
    val deckIds: List<String> = emptyList(),
    val discardIds: List<String> = emptyList(),
    val preludeDeckIds: List<String> = emptyList(),
    val preludeDiscardIds: List<String> = emptyList(),
    val players: List<MarsPlayerState> = emptyList(),
    val claimedMilestones: Map<MarsMilestone, String> = emptyMap(),
    val fundedAwards: List<MarsAward> = emptyList(),
    val pendingTurnAwardUndos: List<MarsPendingAwardUndo> = emptyList(),
    val pendingPrompt: MarsPendingPrompt? = null,
    val queuedPrompts: List<MarsPendingPrompt> = emptyList(),
    val turnLog: List<String> = emptyList(),
    val structuredLog: List<MarsLogEntry> = emptyList(),
    val revision: Int = 0,
    val seed: Long = 0L,
    val soloVictory: Boolean? = null,
    val finalStandings: List<MarsVpBreakdown> = emptyList(),
    val mandatoryFirstActionPending: Boolean = false,
) {
    val isSolo: Boolean
        get() = mode == MarsPlayMode.SOLO_14_GEN || players.size == 1

    val isTerraformingComplete: Boolean
        get() = temperature >= 8 && oxygen >= 14 && oceansPlaced >= 9

    val activePlayer: MarsPlayerState?
        get() = players.getOrNull(activePlayerIndex)

    fun playerById(id: String): MarsPlayerState? = players.firstOrNull { it.id == id }
    fun hexById(id: String): MarsHexSpace? = hexes.firstOrNull { it.id == id }
}

enum class MarsActionKind {
    CONFIRM_CORP_AND_CARDS,
    PLAY_PRELUDE_CARD,
    PICK_DRAFT_CARD,
    CONFIRM_RESEARCH_BUY,
    PLAY_PROJECT_CARD,
    ACTIVATE_CARD_ACTION,
    USE_STANDARD_PROJECT,
    CONVERT_PLANTS_TO_GREENERY,
    CONVERT_HEAT_TO_TEMP,
    CLAIM_MILESTONE,
    FUND_AWARD,
    UNDO_MILESTONE_OR_AWARD,
    RESOLVE_HEX_PROMPT,
    RESOLVE_TARGET_PLAYER_PROMPT,
    RESOLVE_CARD_PROMPT,
    RESOLVE_AWARD_PROMPT,
    RESOLVE_PRODUCTION_PROMPT,
    RESOLVE_OPTION_PROMPT,
    RESOLVE_KEEP_CARDS_PROMPT,
    RESOLVE_REFRESH_ACTION_PROMPT,
    RESOLVE_SELL_PATENTS,
    RESOLVE_ELECTRO_CATAPULT,
    SKIP_OPTIONAL_PROMPT,
    END_TURN,
    PASS_GENERATION,
    FINISH_FINAL_GREENERY,
}

data class MarsPlayerAction(
    val kind: MarsActionKind,
    val playerId: String,
    val corporationId: String? = null,
    val cardId: String? = null,
    val cardIds: List<String> = emptyList(),
    val preludeIds: List<String> = emptyList(),
    val payment: MarsPayment? = null,
    val standardProject: MarsStandardProject? = null,
    val milestone: MarsMilestone? = null,
    val award: MarsAward? = null,
    val hexId: String? = null,
    val targetPlayerId: String? = null,
    val resourceChoice: MarsResourceType? = null,
)

data class MarsSeatConfig(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorHex: Long = 0xFFE08E45L,
    val isBot: Boolean = false,
    val onlineUid: String? = null,
)

object MarsLifecycleActionTypes {
    const val HEARTBEAT = "MARS_HEARTBEAT"
    const val DISCONNECT = "MARS_DISCONNECT"
    const val RECLAIM_SEAT = "MARS_RECLAIM_SEAT"
}
