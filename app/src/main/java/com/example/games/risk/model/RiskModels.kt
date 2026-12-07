package com.example.games.risk.model

import androidx.compose.runtime.Immutable
import com.example.core.multiplayer.model.GameMode
import com.squareup.moshi.JsonClass

enum class RiskPhase {
    SETUP_CLAIM,
    SETUP_REINFORCE,
    SETUP_CAPITALS,
    REINFORCE,
    STARTING_MANEUVER,
    ATTACK,
    OCCUPY,
    PLACE_AIRFIELD,
    FORTIFY,
    GAME_OVER,
}

enum class RiskVictoryMode {
    WORLD_DOMINATION,
    SECRET_MISSIONS,
    REVISED_COMMAND_ROOM,
}

enum class RiskSetupStyle {
    AUTO_DEAL,
    MANUAL_DRAFT,
}

/**
 * Physical per-player troop miniature supply cap.
 * 0 = unlimited; 80 = official 2008 Revised Edition box; 180 = Classic box.
 */
enum class RiskTroopLimitMode(
    val limitPerPlayer: Int,
) {
    UNLIMITED(0),
    OFFICIAL_REVISED_80(80),
    OFFICIAL_CLASSIC_180(180);

    companion object {
        fun fromLimit(limit: Int): RiskTroopLimitMode =
            entries.firstOrNull { it.limitPerPlayer == limit } ?: UNLIMITED

        fun fromNameSafe(name: String?): RiskTroopLimitMode =
            entries.firstOrNull { it.name == name } ?: UNLIMITED
    }
}

/**
 * Complete lobby configuration for a Risk match, shared across Pass-and-Play, Nearby, and Online modes.
 */
@Immutable
@JsonClass(generateAdapter = true)
data class RiskMatchOptions(
    val victoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
    val setupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
    val revisedStaticSetup: Boolean = false,
    val troopLimitMode: RiskTroopLimitMode = RiskTroopLimitMode.UNLIMITED,
    val botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    val preparationStageEnabled: Boolean = false,
) {
    val troopLimitPerPlayer: Int
        get() = troopLimitMode.limitPerPlayer

    fun normalized(): RiskMatchOptions {
        val isRevised = victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM
        return copy(
            revisedStaticSetup = isRevised && revisedStaticSetup,
            setupStyle = if (isRevised && revisedStaticSetup) {
                RiskSetupStyle.AUTO_DEAL
            } else {
                setupStyle
            },
        )
    }

    fun toBoardStateEntries(): Map<String, Any> {
        val safe = normalized()
        return mapOf(
            BOARD_STATE_PREP_KEY to safe.preparationStageEnabled,
            BOARD_STATE_VICTORY_KEY to safe.victoryMode.name,
            BOARD_STATE_SETUP_KEY to safe.setupStyle.name,
            BOARD_STATE_STATIC_SETUP_KEY to safe.revisedStaticSetup,
            BOARD_STATE_TROOP_LIMIT_KEY to safe.troopLimitMode.name,
            BOARD_STATE_BOT_DIFFICULTY_KEY to safe.botDifficulty.name,
        )
    }

    companion object {
        const val BOARD_STATE_PREP_KEY = "prepEnabled"
        const val BOARD_STATE_VICTORY_KEY = "riskVictoryMode"
        const val BOARD_STATE_SETUP_KEY = "riskSetupStyle"
        const val BOARD_STATE_STATIC_SETUP_KEY = "riskRevisedStaticSetup"
        const val BOARD_STATE_TROOP_LIMIT_KEY = "riskTroopLimitMode"
        const val BOARD_STATE_BOT_DIFFICULTY_KEY = "riskBotDifficulty"

        fun fromBoardState(rawBoardState: Map<String, Any>): RiskMatchOptions {
            val victory = RiskVictoryMode.entries.firstOrNull {
                it.name == (rawBoardState[BOARD_STATE_VICTORY_KEY] as? String)
            } ?: RiskVictoryMode.WORLD_DOMINATION
            val setup = RiskSetupStyle.entries.firstOrNull {
                it.name == (rawBoardState[BOARD_STATE_SETUP_KEY] as? String)
            } ?: RiskSetupStyle.AUTO_DEAL
            val staticSetup = (rawBoardState[BOARD_STATE_STATIC_SETUP_KEY] as? Boolean) == true
            val limit = RiskTroopLimitMode.fromNameSafe(
                rawBoardState[BOARD_STATE_TROOP_LIMIT_KEY] as? String,
            )
            val difficulty = RiskBotDifficulty.fromNameSafe(
                rawBoardState[BOARD_STATE_BOT_DIFFICULTY_KEY] as? String,
            )
            val prep = (rawBoardState[BOARD_STATE_PREP_KEY] as? Boolean) == true
            return RiskMatchOptions(
                victoryMode = victory,
                setupStyle = setup,
                revisedStaticSetup = staticSetup,
                troopLimitMode = limit,
                botDifficulty = difficulty,
                preparationStageEnabled = prep,
            ).normalized()
        }
    }
}

enum class RiskObjectiveTier(val titleEn: String, val titleFa: String) {
    MINOR("Minor Objective", "هدف فرعی"),
    MAJOR("Major Objective", "هدف اصلی");

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
}

enum class RiskObjectiveType(
    val tier: RiskObjectiveTier,
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
) {
    // --- 6 Official Minor Objectives ---
    CONTROL_NORTH_AMERICA(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Control North America",
        titleFa = "کنترل آمریکای شمالی",
        descEn = "Control all 9 territories of North America.",
        descFa = "هر ۹ سرزمین آمریکای شمالی را تحت کنترل بگیرید.",
    ),
    CONTROL_EUROPE(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Control Europe",
        titleFa = "کنترل اروپا",
        descEn = "Control all 7 territories of Europe.",
        descFa = "هر ۷ سرزمین اروپا را تحت کنترل بگیرید.",
    ),
    CONTROL_ASIA(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Control Asia",
        titleFa = "کنترل آسیا",
        descEn = "Control all 12 territories of Asia.",
        descFa = "هر ۱۲ سرزمین آسیا را تحت کنترل بگیرید.",
    ),
    CONTROL_8_CITIES(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Control 8 Cities",
        titleFa = "کنترل ۸ شهر",
        descEn = "Control at least 8 Cities or Capitals on the world map.",
        descFa = "حداقل ۸ شهر یا پایتخت را در نقشه جهان در اختیار بگیرید.",
    ),
    CONTROL_1_ENEMY_CAPITAL(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Capture 1 Enemy Capital",
        titleFa = "تصرف ۱ پایتخت دشمن",
        descEn = "Control at least 1 enemy commander's Home Capital.",
        descFa = "حداقل ۱ پایتخت متعلق به فرماندهان حریف را تصرف کنید.",
    ),
    CONQUER_4_CITIES_IN_TURN(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Blitz 4 Cities in 1 Turn",
        titleFa = "فتح ۴ شهر در ۱ نوبت",
        descEn = "Conquer 4 Cities or Capitals during a single turn.",
        descFa = "در طول یک نوبت ۴ شهر یا پایتخت را فتح کنید.",
    ),

    // --- 6 Official Major Objectives (+ 2-player balanced substitute) ---
    CONTROL_18_TERRITORIES(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Control 18 Territories",
        titleFa = "کنترل ۱۸ سرزمین",
        descEn = "Control at least 18 territories across the globe.",
        descFa = "حداقل ۱۸ سرزمین را در سراسر جهان تحت کنترل بگیرید.",
    ),
    CONTROL_2_CONTINENTS(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Control 2 Continents",
        titleFa = "کنترل ۲ قاره",
        descEn = "Control at least 2 complete continents simultaneously.",
        descFa = "به‌طور هم‌زمان حداقل ۲ قاره کامل را کنترل کنید.",
    ),
    CONTROL_2_ENEMY_CAPITALS(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Capture 2 Enemy Capitals",
        titleFa = "تصرف ۲ پایتخت دشمن",
        descEn = "Control at least 2 enemy commanders' Home Capitals.",
        descFa = "حداقل ۲ پایتخت متعلق به فرماندهان حریف را تصرف کنید.",
    ),
    CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Capital & 14 Territories",
        titleFa = "پایتخت دشمن و ۱۴ سرزمین",
        descEn = "Control the enemy Capital and at least 14 territories.",
        descFa = "پایتخت دشمن و حداقل ۱۴ سرزمین را هم‌زمان در اختیار بگیرید.",
    ),
    CONQUER_10_TERRITORIES_IN_TURN(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Conquer 10 Territories in 1 Turn",
        titleFa = "فتح ۱۰ سرزمین در ۱ نوبت",
        descEn = "Conquer at least 10 territories during a single turn.",
        descFa = "در طول یک نوبت حداقل ۱۰ سرزمین جدید فتح کنید.",
    ),
    CONQUER_CONTINENT_IN_TURN(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Sweep a Continent in 1 Turn",
        titleFa = "فتح یک قاره در ۱ نوبت",
        descEn = "Conquer an entire continent that you had 0 territories in at turn start.",
        descFa = "قاره‌ای را که در شروع نوبت هیچ سرزمینی در آن نداشتید به‌طور کامل فتح کنید.",
    ),
    CONTROL_11_CITIES(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Control 11 Cities",
        titleFa = "کنترل ۱۱ شهر",
        descEn = "Control at least 11 Cities or Capitals on the world map.",
        descFa = "حداقل ۱۱ شهر یا پایتخت را در نقشه جهان تحت کنترل بگیرید.",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn

    companion object {
        val minorPool: List<RiskObjectiveType> = entries.filter { it.tier == RiskObjectiveTier.MINOR }
        val majorPoolMulti: List<RiskObjectiveType> = listOf(
            CONTROL_18_TERRITORIES,
            CONTROL_2_CONTINENTS,
            CONTROL_2_ENEMY_CAPITALS,
            CONQUER_10_TERRITORIES_IN_TURN,
            CONQUER_CONTINENT_IN_TURN,
            CONTROL_11_CITIES,
        )
        val majorPoolTwoPlayer: List<RiskObjectiveType> = listOf(
            CONTROL_18_TERRITORIES,
            CONTROL_2_CONTINENTS,
            CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES,
            CONQUER_10_TERRITORIES_IN_TURN,
            CONQUER_CONTINENT_IN_TURN,
            CONTROL_11_CITIES,
        )

        fun fromNameSafe(raw: String?): RiskObjectiveType =
            entries.firstOrNull { it.name == raw } ?: CONTROL_18_TERRITORIES
    }
}

enum class RiskRewardType(
    val tier: RiskObjectiveTier,
    val titleEn: String,
    val titleFa: String,
    val shortBadgeEn: String,
    val shortBadgeFa: String,
    val descEn: String,
    val descFa: String,
) {
    // --- 4 Official Minor Rewards ---
    MINOR_AIRFIELD(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Defense Airfield",
        titleFa = "فرودگاه دفاعی",
        shortBadgeEn = "Def Airfield +1",
        shortBadgeFa = "فرودگاه دفاع +۱",
        descEn = "Place an Airfield on an owned territory: +1 to your highest Defense die there & in adjacent territories.",
        descFa = "یک فرودگاه در سرزمین خود بسازید: ۱+ به بالاترین تاس دفاع در آنجا و سرزمین‌های مجاور.",
    ),
    GUARANTEED_CARD(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Guaranteed Supply Card",
        titleFa = "کارت تدارکاتی تضمینی",
        shortBadgeEn = "Free Card/Turn",
        shortBadgeFa = "کارت رایگان/نوبت",
        descEn = "Draw 1 Star Risk Card at the end of every turn, even without conquering a territory.",
        descFa = "در پایان هر نوبت حتی بدون فتح سرزمین جدید، ۱ کارت ستاره‌دار دریافت کنید.",
    ),
    STARTING_MANEUVER(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Starting Maneuver",
        titleFa = "مانور آغازین",
        shortBadgeEn = "Pre-Attack Move",
        shortBadgeFa = "مانور پیش از حمله",
        descEn = "Perform a free connected troop maneuver right after Reinforce, before your Attacks begin.",
        descFa = "بلافاصله پس از تقویت و پیش از شروع حملات، یک جابه‌جایی رایگان بین سرزمین‌های متصل انجام دهید.",
    ),
    ADDITIONAL_MANEUVER(
        tier = RiskObjectiveTier.MINOR,
        titleEn = "Additional Maneuver",
        titleFa = "مانور اضافی",
        shortBadgeEn = "2× Fortify",
        shortBadgeFa = "۲× استحکامات",
        descEn = "Perform up to 2 Fortify troop maneuvers at the end of every turn instead of 1.",
        descFa = "در پایان هر نوبت به‌جای ۱ حرکت، تا ۲ مانور استحکامات انجام دهید.",
    ),

    // --- 4 Official Major Rewards ---
    MAJOR_COMMAND_AIRFIELD(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Command Airfield",
        titleFa = "فرودگاه فرماندهی",
        shortBadgeEn = "Cmd Airfield +1",
        shortBadgeFa = "فرودگاه فرماندهی +۱",
        descEn = "Place a Command Airfield on an owned territory: +1 to your highest Attack AND Defense die there & in adjacent territories.",
        descFa = "فرودگاه فرماندهی بسازید: ۱+ به بالاترین تاس حمله و دفاع در آنجا و سرزمین‌های مجاور.",
    ),
    BONUS_ATTACK_DIE(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Bonus Attack Die",
        titleFa = "تاس حمله اضافی",
        shortBadgeEn = "+1 Atk Die",
        shortBadgeFa = "۱+ تاس حمله",
        descEn = "Roll 1 extra Attack die on every combat volley and keep your highest dice.",
        descFa = "در هر راند حمله یک تاس اضافه بریزید و بالاترین اعداد را نگه دارید.",
    ),
    BONUS_DEFENSE_DIE(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "Bonus Defense Die",
        titleFa = "تاس دفاع اضافی",
        shortBadgeEn = "+1 Def Die",
        shortBadgeFa = "۱+ تاس دفاع",
        descEn = "Roll 1 extra Defense die whenever attacked and keep your highest dice.",
        descFa = "در هر دفاع یک تاس اضافه بریزید و بالاترین اعداد را نگه دارید.",
    ),
    EXTRA_TWO_TROOPS(
        tier = RiskObjectiveTier.MAJOR,
        titleEn = "+2 Troops Every Turn",
        titleFa = "۲+ سرباز در هر نوبت",
        shortBadgeEn = "+2 Troops/Turn",
        shortBadgeFa = "۲+ سرباز/نوبت",
        descEn = "Permanently receive +2 bonus reinforcement troops at the start of every turn.",
        descFa = "در شروع هر نوبت به‌طور دائمی ۲ سرباز تقویتی اضافی دریافت کنید.",
    );

    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
    fun shortBadge(isPersian: Boolean): String = if (isPersian) shortBadgeFa else shortBadgeEn
    fun description(isPersian: Boolean): String = if (isPersian) descFa else descEn

    companion object {
        val minorRewards: List<RiskRewardType> = entries.filter { it.tier == RiskObjectiveTier.MINOR }
        val majorRewards: List<RiskRewardType> = entries.filter { it.tier == RiskObjectiveTier.MAJOR }

        fun fromNameSafe(raw: String?): RiskRewardType =
            entries.firstOrNull { it.name == raw } ?: EXTRA_TWO_TROOPS
    }
}

@Immutable
@JsonClass(generateAdapter = true)
data class RiskObjectiveCard(
    val id: String,
    val tier: String, // RiskObjectiveTier.name
    val type: String, // RiskObjectiveType.name
    val rewardType: String, // RiskRewardType.name (hidden in UI until claimedByPlayerId != null)
    val claimedByPlayerId: String? = null,
    val claimedTurn: Int? = null,
) {
    val isClaimed: Boolean get() = claimedByPlayerId != null
    fun tierEnum(): RiskObjectiveTier =
        RiskObjectiveTier.entries.firstOrNull { it.name == tier } ?: RiskObjectiveTier.MINOR
    fun typeEnum(): RiskObjectiveType = RiskObjectiveType.fromNameSafe(type)
    fun rewardEnum(): RiskRewardType = RiskRewardType.fromNameSafe(rewardType)
}

@Immutable
@JsonClass(generateAdapter = true)
data class RiskAirfieldToken(
    val territoryId: String,
    val ownerId: String,
    val isMajorCommandAirfield: Boolean,
)

enum class RiskBotDifficulty(
    val titleEn: String,
    val titleFa: String,
    val descEn: String,
    val descFa: String,
) {
    EASY(
        titleEn = "Easy",
        titleFa = "آسان",
        descEn = "Cautious attacks, slow to react to leaders, predictable fronts",
        descFa = "حملات محتاطانه، واکنش دیرهنگام به صدرنشین و جبهه‌های قابل‌پیش‌بینی",
    ),
    MEDIUM(
        titleEn = "Medium",
        titleFa = "متوسط",
        descEn = "Calculated odds, teams up against leaders & pivots when power shifts",
        descFa = "محاسبه شانس نبرد، همسویی ضد صدرنشین و تغییر موضع در چرخش قدرت",
    ),
    HARD(
        titleEn = "Hard",
        titleFa = "سخت",
        descEn = "Master strategist: exact odds, dynamic coalitions, traps & ruthless betrayals",
        descFa = "استراتژیست حرفه‌ای: شانس نبرد دقیق، ائتلاف پویا و خیانت حساب‌شده",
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
    val stars: Int = 1, // 1 or 2 stars in Revised Edition (2008)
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
    // Revised Edition (2008) per-player progression & per-turn tracking
    val claimedObjectiveIds: List<String> = emptyList(),
    val activeRewards: List<String> = emptyList(), // List<RiskRewardType.name>
    val fortifiesRemainingThisTurn: Int = 1,
    val citiesConqueredThisTurn: Int = 0,
    val territoriesConqueredThisTurn: Int = 0,
    val startingZeroContinents: List<String> = emptyList(), // RiskContinent.name list with 0 territories at turn start
    val hasClaimedObjectiveThisTurn: Boolean = false,
) {
    fun botDifficultyEnum(): RiskBotDifficulty = RiskBotDifficulty.fromNameSafe(botDifficulty)
    fun hasReward(reward: RiskRewardType): Boolean = reward.name in activeRewards
    fun rewardEnums(): List<RiskRewardType> = activeRewards.map { RiskRewardType.fromNameSafe(it) }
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
data class RiskBattleRoundRoll(
    val round: Int,
    val attackerDice: List<Int>,
    val defenderDice: List<Int>,
    val attackerLosses: Int,
    val defenderLosses: Int,
    val attackerArmiesAfter: Int,
    val defenderArmiesAfter: Int,
    val attackerRolledDice: List<Int> = emptyList(),
    val defenderRolledDice: List<Int> = emptyList(),
    val attackerKeptCount: Int = 0,
    val defenderKeptCount: Int = 0,
    val attackerBonusApplied: Int = 0,
    val defenderBonusApplied: Int = 0,
) {
    fun allAttackerRolledDice(): List<Int> = attackerRolledDice.ifEmpty { attackerDice }
    fun allDefenderRolledDice(): List<Int> = defenderRolledDice.ifEmpty { defenderDice }
    fun effectiveAttackerKeptCount(): Int = attackerKeptCount.takeIf { it > 0 } ?: attackerDice.size
    fun effectiveDefenderKeptCount(): Int = defenderKeptCount.takeIf { it > 0 } ?: defenderDice.size
}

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
    val attackerModifiers: List<String> = emptyList(),
    val defenderModifiers: List<String> = emptyList(),
    val requestedMaxRounds: Int? = null,
    val roundRolls: List<RiskBattleRoundRoll> = emptyList(),
    val attackerRolledDice: List<Int> = emptyList(),
    val defenderRolledDice: List<Int> = emptyList(),
    val attackerKeptCount: Int = 0,
    val defenderKeptCount: Int = 0,
    val attackerBonusApplied: Int = 0,
    val defenderBonusApplied: Int = 0,
) {
    fun allAttackerRolledDice(): List<Int> = attackerRolledDice.ifEmpty { attackerDice }
    fun allDefenderRolledDice(): List<Int> = defenderRolledDice.ifEmpty { defenderDice }
    fun effectiveAttackerKeptCount(): Int = attackerKeptCount.takeIf { it > 0 } ?: attackerDice.size
    fun effectiveDefenderKeptCount(): Int = defenderKeptCount.takeIf { it > 0 } ?: defenderDice.size
}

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
    val category: String = "INFO", // INFO, REINFORCE, BATTLE, CONQUEST, MOVE, CARD, OBJECTIVE, VICTORY
)

@Immutable
@JsonClass(generateAdapter = true)
data class RiskReinforcementPlacement(
    val territoryId: String,
    val count: Int,
)

/** Internal strategic posture names stored silently inside each bot commander's mind. */
object RiskBotStrategicPlan {
    const val MATCH_WINNING_PUSH = "MATCH_WINNING_PUSH"
    const val CONTAIN_LEADER = "CONTAIN_LEADER"
    const val OBJECTIVE_PUSH = "OBJECTIVE_PUSH"
    const val CONTINENT_PLAY = "CONTINENT_PLAY"
    const val KILL_WEAK_CARDS = "KILL_WEAK_CARDS"
    const val BALANCED_EXPANSION = "BALANCED_EXPANSION"
}

/** Internal reasons explaining why a bot formed, held, or betrayed a tacit alignment. */
object RiskBotPivotReason {
    const val CONTAIN_LEADER = "CONTAIN_LEADER"
    const val CONTAIN_OBJECTIVES = "CONTAIN_OBJECTIVES"
    const val TWO_WEAK_VS_STRONG = "TWO_WEAK_VS_STRONG"
    const val RECIPROCAL_TRUCE = "RECIPROCAL_TRUCE"
    const val HOLD_COALITION = "HOLD_COALITION"
    const val ALLY_BECAME_LEADER = "ALLY_BECAME_LEADER"
    const val WINNING_STRIKE = "WINNING_STRIKE"
    const val THREAT_NEUTRALIZED = "THREAT_NEUTRALIZED"
    const val OPPORTUNISTIC_BETRAYAL = "OPPORTUNISTIC_BETRAYAL"
    const val TRUCE_BROKEN_BY_PARTNER = "TRUCE_BROKEN_BY_PARTNER"
    const val BORDER_BUILDUP = "BORDER_BUILDUP"
    const val BOXED_IN = "BOXED_IN"
    const val FINAL_SHOWDOWN = "FINAL_SHOWDOWN"
}

/**
 * Passive turn-by-turn aggression summary observed directly from real Risk battles on the board,
 * allowing bots to notice both human and bot players sparing them or punching a common leader.
 */
@Immutable
@JsonClass(generateAdapter = true)
data class RiskTurnAggression(
    val attackerId: String,
    val defenderId: String,
    val turn: Int,
    val attacksCount: Int = 1,
    val defenderArmiesLost: Int = 0,
    val territoriesTaken: Int = 0,
    val brokeContinent: Boolean = false,
    val hitCapitalOrCity: Boolean = false,
)

/** Persistent internal strategic state ("mind") carried across turns by each AI commander. */
@Immutable
@JsonClass(generateAdapter = true)
data class RiskBotMindState(
    val botId: String,
    val strategicPlan: String = RiskBotStrategicPlan.BALANCED_EXPANSION,
    val focusEnemyId: String? = null,
    val tacitAllyIds: List<String> = emptyList(),
    val alignmentFormedTurn: Int = 0,
    val lastEvaluatedTurn: Int = 0,
    val trustByPlayer: Map<String, Int> = emptyMap(),
    val betrayalTargetId: String? = null,
    val lastPivotReason: String = "",
    val grudgeUntilTurn: Map<String, Int> = emptyMap(),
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
    // Revised Edition (2008) world features & objectives
    val cityTerritoryIds: List<String> = emptyList(),
    val capitals: Map<String, String> = emptyMap(), // originalOwnerPlayerId -> territoryId
    val airfields: List<RiskAirfieldToken> = emptyList(),
    val objectives: List<RiskObjectiveCard> = emptyList(),
    val pendingAirfieldIsMajor: Boolean? = null,
    val phaseBeforeAirfield: String? = null,
    val revisedStaticSetup: Boolean = false,
    val troopLimitPerPlayer: Int = 0,
    // Synced live attack selection so remote players with Auto-Zoom ON follow the attacker's focus
    val activeAttackOriginId: String? = null,
    val activeAttackTargetId: String? = null,
    // Internal bot strategic thinking state & observed board aggression history (never exposed in UI)
    val botMinds: Map<String, RiskBotMindState> = emptyMap(),
    val recentAggression: List<RiskTurnAggression> = emptyList(),
) {
    fun phaseEnum(): RiskPhase =
        RiskPhase.entries.firstOrNull { it.name == phase } ?: RiskPhase.REINFORCE

    fun modeEnum(): GameMode =
        GameMode.entries.firstOrNull { it.name == mode } ?: GameMode.PASS_AND_PLAY

    fun victoryModeEnum(): RiskVictoryMode =
        RiskVictoryMode.entries.firstOrNull { it.name == victoryMode } ?: RiskVictoryMode.WORLD_DOMINATION

    fun isRevisedMode(): Boolean = victoryModeEnum() == RiskVictoryMode.REVISED_COMMAND_ROOM

    fun setupStyleEnum(): RiskSetupStyle =
        RiskSetupStyle.entries.firstOrNull { it.name == setupStyle } ?: RiskSetupStyle.AUTO_DEAL

    fun defaultBotDifficultyEnum(): RiskBotDifficulty =
        RiskBotDifficulty.fromNameSafe(defaultBotDifficulty)

    fun troopLimitModeEnum(): RiskTroopLimitMode =
        RiskTroopLimitMode.fromLimit(troopLimitPerPlayer)

    fun hasTroopSupplyLimit(): Boolean = troopLimitPerPlayer > 0

    fun totalDeployedTroops(playerId: String): Int =
        territories.values
            .asSequence()
            .filter { it.ownerId == playerId }
            .sumOf { it.armies }

    fun totalAllocatedTroops(playerId: String): Int {
        val pendingPool = playerById(playerId)?.reinforcementsRemaining?.coerceAtLeast(0) ?: 0
        return totalDeployedTroops(playerId) + pendingPool
    }

    fun remainingTroopSupplyForDraft(playerId: String): Int {
        if (troopLimitPerPlayer <= 0) return Int.MAX_VALUE
        val allocated = totalAllocatedTroops(playerId)
        return (troopLimitPerPlayer - allocated).coerceAtLeast(0)
    }

    fun remainingTroopSupplyOnBoard(playerId: String): Int {
        if (troopLimitPerPlayer <= 0) return Int.MAX_VALUE
        val deployed = totalDeployedTroops(playerId)
        return (troopLimitPerPlayer - deployed).coerceAtLeast(0)
    }

    fun activePlayer(): RiskPlayerState? = players.getOrNull(activePlayerIndex)

    fun playerById(id: String?): RiskPlayerState? = players.firstOrNull { it.id == id }

    fun livingPlayerCount(): Int = players.count { !it.isEliminated }

    fun botMindOf(botId: String): RiskBotMindState? = botMinds[botId]

    fun recentAttacksBetween(attackerId: String, defenderId: String, sinceTurn: Int): List<RiskTurnAggression> =
        recentAggression.filter {
            it.attackerId == attackerId && it.defenderId == defenderId && it.turn >= sinceTurn
        }

    fun isCityTerritory(territoryId: String): Boolean = territoryId in cityTerritoryIds

    fun capitalOriginalOwnerOf(territoryId: String): String? =
        capitals.entries.firstOrNull { it.value == territoryId }?.key

    fun isAnyCapital(territoryId: String): Boolean = capitals.values.contains(territoryId)

    fun isCityOrCapital(territoryId: String): Boolean =
        isCityTerritory(territoryId) || isAnyCapital(territoryId)

    fun airfieldAt(territoryId: String): RiskAirfieldToken? =
        airfields.firstOrNull { it.territoryId == territoryId }
}

object RiskActionTypes {
    const val CLAIM_TERRITORY = "RISK_CLAIM_TERRITORY"
    const val PLACE_CAPITAL = "RISK_PLACE_CAPITAL"
    const val PLACE_TROOPS = "RISK_PLACE_TROOPS"
    const val UNDO_REINFORCE = "RISK_UNDO_REINFORCE"
    const val CONFIRM_REINFORCE = "RISK_CONFIRM_REINFORCE"
    const val TRADE_CARDS = "RISK_TRADE_CARDS"
    const val SKIP_STARTING_MANEUVER = "RISK_SKIP_STARTING_MANEUVER"
    const val SELECT_ATTACK_FOCUS = "RISK_SELECT_ATTACK_FOCUS"
    const val ATTACK = "RISK_ATTACK"
    const val BLITZ = "RISK_BLITZ"
    const val OCCUPY = "RISK_OCCUPY"
    const val END_ATTACK = "RISK_END_ATTACK"
    const val CLAIM_OBJECTIVE = "RISK_CLAIM_OBJECTIVE"
    const val PLACE_AIRFIELD = "RISK_PLACE_AIRFIELD"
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
    val maxRounds: Int? = null,
    val cardIds: List<String> = emptyList(),
    val objectiveId: String? = null,
    val manualAttackerDice: List<Int> = emptyList(),
    val manualDefenderDice: List<Int> = emptyList(),
    val autoFinalize: Boolean = true,
)

/**
 * Side-effect summary emitted by RiskEngine after applying an action so ViewModels can
 * update Daily Missions, sound effects, objective reveals, and battle visual cues accurately.
 */
data class RiskActionOutcome(
    val state: RiskGameState,
    val accepted: Boolean = true,
    val errorMessage: String? = null,
    val battleReport: RiskBattleReport? = null,
    val territoryConqueredId: String? = null,
    val cardSetTraded: Boolean = false,
    val continentsBonusEarnedCount: Int = 0,
    val claimedObjective: RiskObjectiveCard? = null,
    val newlyFinished: Boolean = false,
)
