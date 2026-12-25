package com.example.games.deadofwinter.model

import androidx.compose.runtime.Immutable
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.core.multiplayer.model.GameMode
import com.squareup.moshi.JsonClass
/**
 * Dead of Winter: A Crossroads Game — digital table adaptation for GuildHall.
 *
 * All persisted state is intentionally primitive-friendly (String enums, Lists, Maps) so it can
 * travel through Moshi JSON for local saves / Nearby Connections and through the flattened
 * Firestore board map without custom converters.
 */

enum class DowSet(val labelEn: String, val labelFa: String) {
    BASE("Dead of Winter", "زمستان مردگان"),
    LONG_NIGHT("The Long Night", "شب طولانی"),
    WARRING_COLONIES("Warring Colonies", "مستعمره‌های متخاصم"),
    PROMO("Promos", "کارت‌های ویژه"),
}

enum class DowSymbol { FOOD, FUEL, MEDICINE, TOOL, WEAPON, SURVIVOR, BULLET, JUNK }

enum class DowPhase { PLAYER_TURNS, COLONY_PHASE, GAME_OVER }

enum class DowVictoryType {
    MAIN_OBJECTIVE,
    COLONY_COLLAPSED,
    ROUNDS_EXHAUSTED,
    RIVAL_COLONY,
    ABANDONED,
}

enum class DowBotDifficulty(val labelEn: String, val labelFa: String) {
    EASY("Easy", "آسان"),
    MEDIUM("Medium", "متوسط"),
    HARD("Hard", "سخت");

    companion object {
        fun fromNameSafe(raw: String?): DowBotDifficulty =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class DowModule(val labelEn: String, val labelFa: String) {
    RAXXON("Raxxon", "راکسون"),
    IMPROVEMENTS("Improvements", "بهسازی‌ها"),
    BANDITS("Bandits", "راهزنان"),
    RANDOM_ITEMS("Random Items", "کالاهای تصادفی"),
}

enum class DowVariant(val labelEn: String, val labelFa: String) {
    BETRAYAL("Possible Betrayer", "خیانتکار احتمالی"),
    COOP("Full Co-op", "همکاری کامل"),
    PRISONERS_DILEMMA("Prisoner's Dilemma (2P)", "دوراهی زندانی (۲ نفره)"),
    PLAYER_ELIMINATION("Player Elimination", "حذف بازیکن"),
    HARDCORE("Hardcore Objective", "هدف سخت‌گیرانه"),
    DESPAIR("Despair Tokens", "نشانه‌های ناامیدی"),
    FIRST_PLAYER_VOTE("First Player Vote", "رأی نفر اول"),
    LONE_WOLF("Lone Wolf", "گرگ تنها"),
    /** House rule: a morale drop automatically convenes an emergency exile trial. Off by default. */
    MORALE_EXILE_TRIAL("Morale Exile Trial", "دادگاه تبعید روحیه"),
    PANIC("Panic Deck", "دسته کارت وحشت"),
    REST("Rest at Colony", "استراحت در کلنی"),
}

enum class DowAbilityKind {
    NONE,
    FREE_BARRICADE,
    KILL_ZOMBIES,
    HEAL_WOUND,
    REMOVE_DESPAIR,
    GAIN_FOOD,
    EXTRA_MOVE,
    REROLL_DIE,
    REROLL_DICE,
    DRAW_ITEM,
    ATTACK_NO_EXPOSURE,
    MOVE_NO_EXPOSURE,
    BITE_TO_WOUND,
    BITE_SPREAD_IMMUNE,
    BITE_SPREAD_IGNORED,
    EXPOSURE_FACE_OVERRIDE,
    SEARCH_EXTRA,
    INFLUENCE_BONUS,
    FOOD_UPKEEP,
    CRISIS_STUDY,
    PROTECT_AT_LOCATION,
    BANDIT_HUNTER,
    RAXXON_SPECIALIST,
    CLEAN_WASTE_BONUS,
    REMOVE_NOISE,
    GAIN_MORALE,
    SACRIFICE_MORALE,
    FROSTBITE_TO_WOUND,
    IMPROVEMENT,
    INSPECT_HAND,
    STEAL_CARD,
    MOVE_ZOMBIES,
    GIFT_EXCHANGE,
    FLAVOR,
}

enum class DowItemKind { JUNK, FOOD, FUEL, MEDICINE, WEAPON, TOOL, SURVIVOR, BULLET, EXPERIMENT }

enum class DowPlayEffect {
    NONE,
    ADD_FOOD,
    HEAL_WOUND,
    REMOVE_DESPAIR,
    REMOVE_WASTE,
    GAIN_MORALE,
    ADD_BARRICADE,
    KILL_ZOMBIE,
    ADD_SURVIVOR,
    ADD_HELPLESS,
    DRAW_ITEM,
    GAIN_ACTION_DIE,
    FUEL_MOVE,
    ATTACK_BONUS,
}

enum class DowTriggerType { START_TURN, MOVE, SEARCH, ATTACK, BARRICADE, CLEAN_WASTE, PLAY_ITEM, CRISIS, COLONY_PHASE, ANY }

enum class DowEffectType {
    NOTHING,
    MORALE,
    FOOD,
    ZOMBIES_LOCATION,
    ZOMBIES_COLONY,
    HELPLESS,
    WOUND_RANDOM,
    WOUND_ALL,
    EXPOSURE,
    EXPOSURE_ALL,
    ADD_ITEM,
    ADD_SURVIVOR,
    REMOVE_ZOMBIES,
    WASTE,
    DESPAIR,
    NOISE,
    BARRICADE,
    ACTION_DICE,
    KILL_SURVIVOR,
    EXILE_TARGET,
    REMOVE_WASTE,
    REMOVE_DESPAIR,
    RAISE_MORALE,
}

enum class DowGoalType {
    KILL_ZOMBIES,
    BUILD_BARRICADES,
    BANK_FOOD,
    COLLECT_SYMBOLS,
    SURVIVE_ROUNDS,
    POPULATION,
    SEARCHES,
    CLEAN_WASTE,
    MORALE_AT_LEAST,
    EXILE_BETRAYER,
    COLONY_FAILED,
    SURVIVOR_DEATHS,
    CRISIS_FAILURES,
    WASTE_CARDS,
    BETRAYAL_AND_SURVIVE,
    RIVAL_MORALE,
    MAIN_OBJECTIVE,
    ZOMBIES_LOCATION,
    FOOD_HELD,
}

enum class DowExposureFace { BLANK, WOUND, FROSTBITE, BITTEN }

@Immutable
@JsonClass(generateAdapter = true)
data class DowGameSettings(
    val includedSets: List<String> = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
    val modules: List<String> = emptyList(),
    val variants: List<String> = emptyList(),
    val scenarioId: String? = null,
    val crossroadsEnabled: Boolean = true,
    val matureContentEnabled: Boolean = false,
    val betrayalGuaranteed: Boolean = true,
    val actionFocusEnabled: Boolean = true,
    val defaultBotDifficulty: String = DowBotDifficulty.MEDIUM.name,
    val randomSeed: Long = 0L,
) {
    fun hasSet(set: DowSet): Boolean = includedSets.any { it.equals(set.name, ignoreCase = true) }
    fun hasModule(module: DowModule): Boolean = modules.any { it.equals(module.name, ignoreCase = true) }
    fun hasVariant(variant: DowVariant): Boolean = variants.any { it.equals(variant.name, ignoreCase = true) }
    fun isCoop(): Boolean = hasVariant(DowVariant.COOP)
    fun isLoneWolf(): Boolean = hasVariant(DowVariant.LONE_WOLF)
    fun isHardcore(): Boolean = hasVariant(DowVariant.HARDCORE)
    fun isPrisonersDilemma(): Boolean = hasVariant(DowVariant.PRISONERS_DILEMMA)
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowPlayerStats(
    val turnsTaken: Int = 0,
    val moves: Int = 0,
    val searches: Int = 0,
    val itemsFound: Int = 0,
    val itemsPlayed: Int = 0,
    val barricadesBuilt: Int = 0,
    val zombiesKilled: Int = 0,
    val survivorsKilled: Int = 0,
    val survivorsLost: Int = 0,
    val survivorsRecruited: Int = 0,
    val woundsTaken: Int = 0,
    val woundsHealed: Int = 0,
    val frostbiteTaken: Int = 0,
    val despairTaken: Int = 0,
    val crisisCardsAdded: Int = 0,
    val crisisGoodCards: Int = 0,
    val crisisBadCards: Int = 0,
    val foodAdded: Int = 0,
    val wasteCleaned: Int = 0,
    val abilitiesUsed: Int = 0,
    val exileVotesCast: Int = 0,
    val betrayalActions: Int = 0,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowPlayerState(
    val id: String,
    val name: String,
    val colorIndex: Int,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val botDifficulty: String = DowBotDifficulty.MEDIUM.name,
    val originalHumanSeat: Boolean = false,
    val disconnectedAtEpochMs: Long? = null,
    val replacedByBotReason: String? = null,
    val isEliminated: Boolean = false,
    val isExiled: Boolean = false,
    val exileObjectiveId: String? = null,
    val isLoneWolf: Boolean = false,
    val survivors: List<DowSurvivorState> = emptyList(),
    val hand: List<String> = emptyList(),
    val equipped: List<String> = emptyList(),
    val secretObjectiveId: String? = null,
    val isBetrayer: Boolean = false,
    val unusedDice: List<Int> = emptyList(),
    val usedDice: List<Int> = emptyList(),
    val freeMoves: Int = 0,
    val votedThisTurn: Boolean = false,
    /** One formal card request per turn: once asked, the requester cannot ask again. */
    val requestedThisTurn: Boolean = false,
    val privateIntel: List<String> = emptyList(),
    val stats: DowPlayerStats = DowPlayerStats(),
    val dice: List<DowDieInstance> = emptyList(),
) {
    fun botDifficultyEnum(): DowBotDifficulty = DowBotDifficulty.fromNameSafe(botDifficulty)
    fun livingSurvivors(): List<DowSurvivorState> = survivors.filter { !it.isDead }
    fun survivorById(id: String?): DowSurvivorState? = survivors.firstOrNull { it.instanceId == id }
    fun leader(): DowSurvivorState? = survivors.firstOrNull { it.isLeader && !it.isDead }
    fun totalInfluence(): Int = livingSurvivors().sumOf { it.influenceOrDefault() }
    fun unspentDice(): List<DowDieInstance> = dice.filter { !it.spent }
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowSurvivorState(
    val instanceId: String,
    val cardId: String,
    val locationId: String,
    val wounds: Int = 0,
    val frostbite: Int = 0,
    val despair: Int = 0,
    val equippedItemIds: List<String> = emptyList(),
    val isLeader: Boolean = false,
    val movedThisTurn: Boolean = false,
    val abilityUsedThisRound: Boolean = false,
    /** Once-per-game abilities (Fernanda Suarez) never reset when action dice are rolled. */
    val abilityUsedThisGame: Boolean = false,
    val isDead: Boolean = false,
    val influence: Int = 0,
    val woundLimit: Int = 3,
    val isResting: Boolean = false,
    val restedThisTurn: Boolean = false,
) {
    fun totalWounds(): Int = wounds + frostbite + despair
    fun isAlive(): Boolean = !isDead && totalWounds() < woundLimit.coerceAtLeast(1)
    fun influenceOrDefault(): Int = influence
    /** True when one more wound token would kill this survivor. */
    fun isAtDeathThreshold(): Boolean = totalWounds() >= woundLimit.coerceAtLeast(1) - 1
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowLocationState(
    val id: String,
    val zombies: Int = 0,
    val barricades: Int = 0,
    val noise: Int = 0,
    val specialZombies: Int = 0,
    val bandits: Int = 0,
    val itemDeck: List<String> = emptyList(),
    val itemDiscard: List<String> = emptyList(),
    val traps: Int = 0,
    val exposureDieKind: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowImprovementState(
    val improvementId: String,
    val advancement: Int = 0,
    val completed: Boolean = false,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowColonyState(
    val morale: Int = 6,
    val food: Int = 0,
    val starvation: Int = 0,
    val helpless: Int = 0,
    val waste: List<String> = emptyList(),
    val entranceZombies: List<Int> = List(6) { 0 },
    val entranceBarricades: List<Int> = List(6) { 0 },
    val improvements: List<DowImprovementState> = emptyList(),
    val bullets: Int = 0,
    val explosionMarkers: Int = 0,
    val helplessPeople: List<DowHelplessState> = emptyList(),
    val exposureDieKind: String? = null,
    val noise: Int = 0,
) {
    /**
     * Number of named people in the care corner. Falls back to the legacy `helpless` mirror when
     * an old save has no named tokens yet.
     */
    fun inCareCount(): Int =
        if (helplessPeople.isNotEmpty()) helplessPeople.count { it.status == "IN_CARE" } else helpless.coerceAtLeast(0)
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowRaxxonState(
    val experimentDeck: List<String> = emptyList(),
    val currentExperimentId: String? = null,
    val containmentCode: List<Int> = emptyList(),
    val placedDice: List<Int> = emptyList(),
    val specialZombies: Int = 0,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowLoneWolfState(
    val morale: Int = 4,
    val food: Int = 0,
    val waste: List<String> = emptyList(),
    val missionIds: List<String> = emptyList(),
    val completedMissions: Int = 0,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowCrisisContribution(
    val playerId: String,
    val itemIds: List<String> = emptyList(),
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowPendingSearch(
    val playerId: String,
    val survivorId: String,
    val locationId: String,
    val drawnItemIds: List<String>,
    val noiseAdded: Int,
    /** Extra cards revealed by a SEARCH_EXTRA survivor ability (e.g. Andrew Evans at Grocery). */
    val abilityExtraCount: Int = 0,
    /** Instance id of the survivor whose ability granted the extra card(s), for UI/story clarity. */
    val abilitySurvivorId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowPendingExile(
    val targetPlayerId: String,
    val initiatorId: String,
    val votes: Map<String, Boolean> = emptyMap(),
    val waitingFor: List<String> = emptyList(),
    val reason: String = "SUSPICION",
)

/**
 * A formal table request: one player asks another for a card. The target picks the card to
 * hand over (or declines). The card goes to the requester's hand; equipped cards are unequipped.
 */
@Immutable
@JsonClass(generateAdapter = true)
data class DowPendingCardRequest(
    val requesterId: String,
    val requesterSurvivorId: String,
    val targetPlayerId: String,
    val locationId: String,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowRngState(
    val seed: Long = 0L,
    val draws: Long = 0L,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowDieInstance(
    val id: String,
    val kindId: String,
    val faceId: String,
    val rank: Int,
    val spent: Boolean = false,
    val origin: String = "TURN_ROLL",
    val ownerSurvivorId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowPendingBite(
    val locationId: String,
    val sourceSurvivorId: String,
    val sourceKindId: String,
    val targetPlayerId: String,
    val targetSurvivorId: String,
    val depth: Int = 1,
    val waitingForPlayerId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowHelplessState(
    val instanceId: String,
    val nameEn: String,
    val nameFa: String,
    val portraitSeed: Int,
    val arrivedRound: Int = 1,
    val takenInByPlayerId: String? = null,
    val sourceCardId: String? = null,
    val status: String = "IN_CARE",
)

/** Original names for the colony care corner; no copyrighted card text or names. */
object DowHelplessPool {
    val names: List<Pair<String, String>> = listOf(
        "Ada Whitfield" to "آدا ویتفیلد",
        "Milton Reyes" to "میلتون ریس",
        "Cora Bell" to "کورا بل",
        "Emmett Shaw" to "امت شاو",
        "Iris Nakamura" to "آیریس ناکامورا",
        "Walter Boone" to "والتر بون",
        "Nellie Frost" to "نلی فراست",
        "August Pike" to "آگوست پایک",
        "Ruth Okafor" to "روث اوکافور",
        "Silas Vance" to "سایلاس ونس",
        "Dora Lindqvist" to "دورا لیندکویست",
        "Henry Calloway" to "هنری کالووی",
        "Mabel Ortiz" to "میبل اورتیز",
        "Stanley Krupa" to "استنلی کروپا",
        "Vera Haddad" to "ورا حداد",
        "Amos Petrov" to "آموس پتروف",
    )

    fun forIndex(index: Int): Pair<String, String> = names[Math.floorMod(index, names.size)]

    fun portraitSeedFor(index: Int): Int = 7000 + Math.floorMod(index, names.size) * 37

    fun instanceIdFor(index: Int): String = "hl_$index"
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowActiveCrossroads(
    val cardId: String,
    val playerId: String,
    val triggeredByAction: String,
    /** voterPlayerId -> optionIndex for Crossroads cards resolved by table vote. */
    val votes: Map<String, Int> = emptyMap(),
    /** Players who still need to cast a vote; empty for single-chooser Crossroads cards. */
    val waitingFor: List<String> = emptyList(),
    /** Triggering survivor instance ID captured at Crossroads trigger time. */
    val triggerSurvivorId: String? = null,
    /** Triggering location ID captured at Crossroads trigger time. */
    val triggerLocationId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowCrossroadsResolutionRecord(
    val id: String,
    val round: Int,
    val cardId: String,
    val actorPlayerId: String,
    val actorName: String,
    val optionIndex: Int,
    val optionLabelEn: String,
    val optionLabelFa: String,
    val resultEn: String,
    val resultFa: String,
    val viaVote: Boolean = false,
    val votes: Map<String, Int> = emptyMap(),
    val voterNames: Map<String, String> = emptyMap(),
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowActivePanic(
    val cardId: String? = null,
    val triggeredAtNoise: Int = 4,
    val triggeredByPlayerId: String = "",
    val drawn: Boolean = false,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowLogEntry(
    val id: String,
    val round: Int,
    val summary: String,
    val category: String = "INFO",
    val privateToPlayerId: String? = null,
    val key: String? = null,
    val args: List<String> = emptyList(),
    /** Player whose action produced this entry, when attributable. */
    val actorPlayerId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowDiceRoll(
    val label: String,
    val values: List<Int> = emptyList(),
    val face: String? = null,
    val survivorId: String? = null,
    val playerId: String? = null,
    val dieKind: String = "",
    val sides: Int = 0,
    val faceId: String? = null,
    val rank: Int? = null,
    val spreadDepth: Int = 0,
    val targetSurvivorId: String? = null,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowBotMindState(
    val suspicions: Map<String, Int> = emptyMap(),
    val trust: Map<String, Int> = emptyMap(),
    val targetExileId: String? = null,
    val coverScore: Int = 0,
    val sabotageCount: Int = 0,
    val lastSabotageRound: Int = -1,
    val lastPublicAccusationRound: Int = -1,
    val betrayalRevealed: Boolean = false,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowNoiseDieRoll(
    val id: String = "",
    val round: Int = 1,
    val locationId: String = "",
    val playerName: String = "",
    val actorPlayerId: String = "",
    val keptItemId: String = "",
    val dieValue: Int = 6,
    val noiseTokensUsed: Int = 0,
    val zombieLured: Boolean = false,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowPendingScavenge(
    val playerId: String,
    val survivorId: String,
    val drawnItemIds: List<String> = emptyList(),
    val dieValueSpent: Int = 3,
)

object DowCrisisOutcomeTypes {
    const val PREVENTED = "PREVENTED"
    const val BONUS = "BONUS"
    const val FAILED = "FAILED"
}

object DowMoraleSourceTypes {
    const val CRISIS = "CRISIS"
    const val STARVATION = "STARVATION"
    const val WASTE = "WASTE"
    const val SURVIVOR_DEATH = "SURVIVOR_DEATH"
    const val CROSSROADS = "CROSSROADS"
    const val PANIC = "PANIC"
    const val IMPROVEMENT = "IMPROVEMENT"
    const val EXILE = "EXILE"
    const val OTHER = "OTHER"
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowCrisisResolutionRecord(
    val id: String = "",
    val round: Int = 1,
    val crisisId: String = "",
    val titleEn: String = "",
    val titleFa: String = "",
    val score: Int = 0,
    val needed: Int = 1,
    val outcome: String = DowCrisisOutcomeTypes.PREVENTED,
    val moraleDelta: Int = 0,
    val moraleAfter: Int = 0,
    val zombiesAdded: Int = 0,
    val wasteAdded: Int = 0,
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowMoraleEventRecord(
    val id: String = "",
    val round: Int = 1,
    val delta: Int = 0,
    val moraleBefore: Int = 0,
    val moraleAfter: Int = 0,
    val source: String = DowMoraleSourceTypes.OTHER,
    val reasonEn: String = "",
    val reasonFa: String = "",
)

@Immutable
@JsonClass(generateAdapter = true)
data class DowGameState(
    val sessionId: String,
    val mode: String = GameMode.PASS_AND_PLAY.name,
    val revision: Int = 0,
    val settings: DowGameSettings = DowGameSettings(),
    val round: Int = 1,
    val maxRounds: Int = 6,
    val phase: String = DowPhase.PLAYER_TURNS.name,
    val activePlayerIndex: Int = 0,
    val firstPlayerIndex: Int = 0,
    val players: List<DowPlayerState> = emptyList(),
    val colony: DowColonyState = DowColonyState(),
    val locations: Map<String, DowLocationState> = emptyMap(),
    val survivorDeck: List<String> = emptyList(),
    val survivorDiscard: List<String> = emptyList(),
    val crisisDeck: List<String> = emptyList(),
    val crisisDiscard: List<String> = emptyList(),
    val currentCrisisId: String? = null,
    val crisisContributions: List<DowCrisisContribution> = emptyList(),
    val crossroadsDeck: List<String> = emptyList(),
    val crossroadsDiscard: List<String> = emptyList(),
    val crossroadsHistory: List<DowCrossroadsResolutionRecord> = emptyList(),
    val drawnCrossroadsId: String? = null,
    val activeCrossroads: DowActiveCrossroads? = null,
    val pendingSearch: DowPendingSearch? = null,
    /**
     * Per-turn repeat-search ledger. Keys are `"<playerId>|<locationId>"`; the value is the number
     * of extra (free) draws already taken after the first die-spending search there this turn.
     * A key is present with `0` as soon as the first search starts, so null means "no search yet".
     * Cleared at the end/start of the player's turn and at every round transition. DowStateCodec's
     * reflective Moshi adapter serializes this field automatically.
     */
    val repeatSearchDraws: Map<String, Int> = emptyMap(),
    val pendingExile: DowPendingExile? = null,
    val pendingCardRequest: DowPendingCardRequest? = null,
    val mainObjectiveId: String = "we_need_more_samples",
    val exiledObjectiveDeck: List<String> = emptyList(),
    val raxxon: DowRaxxonState? = null,
    val loneWolf: DowLoneWolfState? = null,
    val botMinds: Map<String, DowBotMindState> = emptyMap(),
    val log: List<DowLogEntry> = emptyList(),
    val eventFeed: List<DowDiceRoll> = emptyList(),
    val winnerIds: List<String> = emptyList(),
    val victoryType: String? = null,
    val victoryTitleEn: String? = null,
    val victoryTitleFa: String? = null,
    val victorySummaryEn: String? = null,
    val victorySummaryFa: String? = null,
    val nextSurvivorSeq: Int = 0,
    val crisisFailures: Int = 0,
    val itemsPlayedTotal: Int = 0,
    val totalSurvivorsLost: Int = 0,
    val totalHelplessLost: Int = 0,
    val colonyZombieEntranceCursor: Int = 0,
    val turnsCompletedThisRound: Int = 0,
    val schemaVersion: Int = 0,
    val diceProfile: String = "STANDARD",
    val rng: DowRngState = DowRngState(),
    val pendingBite: DowPendingBite? = null,
    val nextDieSeq: Int = 0,
    val nextLogSeq: Int = 0,
    val rollFeed: List<DowDiceRoll> = emptyList(),
    val nextHelplessSeq: Int = 0,
    val panicDeck: List<String> = emptyList(),
    val panicDiscard: List<String> = emptyList(),
    val activePanic: DowActivePanic? = null,
    val lastNoiseDieRoll: DowNoiseDieRoll? = null,
    val scavengerDeck: List<String> = emptyList(),
    val pendingScavenge: DowPendingScavenge? = null,
    val crisisHistory: List<DowCrisisResolutionRecord> = emptyList(),
    val moraleHistory: List<DowMoraleEventRecord> = emptyList(),
) {
    fun phaseEnum(): DowPhase = DowPhase.entries.firstOrNull { it.name == phase } ?: DowPhase.PLAYER_TURNS
    fun modeEnum(): GameMode = GameMode.entries.firstOrNull { it.name == mode } ?: GameMode.PASS_AND_PLAY
    fun victoryTypeEnum(): DowVictoryType? = DowVictoryType.entries.firstOrNull { it.name == victoryType }
    fun activePlayer(): DowPlayerState? = players.getOrNull(activePlayerIndex)
    fun firstPlayer(): DowPlayerState? = players.getOrNull(firstPlayerIndex)
    fun playerById(id: String?): DowPlayerState? = players.firstOrNull { it.id == id }
    fun livingPlayers(): List<DowPlayerState> = players.filter { !it.isEliminated }
    fun isCoop(): Boolean = settings.isCoop()
    fun isBetrayalEnabled(): Boolean = !settings.isCoop()
    fun mainObjective(): DowObjectiveDef = DowContent.mainObjectiveById(mainObjectiveId)
    fun currentCrisis(): DowCrisisDef? = currentCrisisId?.let(DowContent::crisisById)
    fun activeCrossroadsCard(): DowCrossroadsDef? = activeCrossroads?.let { DowContent.crossroadsById(it.cardId) }
    fun crossroadsIsVote(active: DowActiveCrossroads): Boolean =
        DowContent.crossroadsById(active.cardId)?.vote == true

    /** Eligible voters who still owe a ballot in an active voting Crossroads card. */
    fun crossroadsWaitingFor(active: DowActiveCrossroads): List<String> {
        val card = DowContent.crossroadsById(active.cardId) ?: return emptyList()
        if (!card.vote) return emptyList()
        val eligible = players.filter { !it.isEliminated && !it.isExiled }.map { it.id }
        return if (active.waitingFor.isNotEmpty()) {
            active.waitingFor.filter { it in eligible }
        } else {
            eligible.filter { it !in active.votes.keys }
        }
    }
    fun allSurvivors(): List<Pair<DowPlayerState, DowSurvivorState>> =
        players.flatMap { p -> p.survivors.map { p to it } }
    fun survivorsAt(locationId: String): List<Pair<DowPlayerState, DowSurvivorState>> =
        allSurvivors().filter { it.second.locationId == locationId && !it.second.isDead }
    fun occupiedSurvivorSpaces(locationId: String): Int {
        val active = survivorsAt(locationId).size
        return if (locationId == DowBoard.COLONY_ID) active + colony.inCareCount() else active
    }
    fun survivorCard(cardId: String?): DowSurvivorDef? = cardId?.let(DowContent::survivorById)
    fun itemDef(itemId: String?): DowItemDef? = itemId?.let(DowContent::itemById)
    fun isOver(): Boolean = phaseEnum() == DowPhase.GAME_OVER
}

object DowActionTypes {
    const val MOVE = "DOW_MOVE"
    const val ATTACK_ZOMBIE = "DOW_ATTACK_ZOMBIE"
    const val ATTACK_SURVIVOR = "DOW_ATTACK_SURVIVOR"
    const val SEARCH = "DOW_SEARCH"
    const val RESOLVE_SEARCH = "DOW_RESOLVE_SEARCH"

    /** Free repeat draw at an outskirt location after the first die-spending search resolved. */
    const val REPEAT_SEARCH = "DOW_REPEAT_SEARCH"
    const val BARRICADE = "DOW_BARRICADE"
    const val CLEAN_WASTE = "DOW_CLEAN_WASTE"
    const val ATTRACT = "DOW_ATTRACT"
    const val PLAY_ITEM = "DOW_PLAY_ITEM"
    const val ADD_TO_CRISIS = "DOW_ADD_TO_CRISIS"
    const val SPEND_FOOD = "DOW_SPEND_FOOD"
    const val USE_ABILITY = "DOW_USE_ABILITY"
    const val HAND_OFF = "DOW_HAND_OFF"
    const val REQUEST_CARD = "DOW_REQUEST_CARD"
    const val RESPOND_CARD_REQUEST = "DOW_RESPOND_CARD_REQUEST"
    const val VOTE_TO_EXILE = "DOW_VOTE_TO_EXILE"
    const val CAST_EXILE_VOTE = "DOW_CAST_EXILE_VOTE"
    const val RESOLVE_CROSSROADS = "DOW_RESOLVE_CROSSROADS"
    const val BUILD_IMPROVEMENT = "DOW_BUILD_IMPROVEMENT"
    const val CONTAIN_RAXXON = "DOW_CONTAIN_RAXXON"
    const val ATTACK_BANDIT = "DOW_ATTACK_BANDIT"
    const val RAID_RAXXON = "DOW_RAID_RAXXON"
    const val END_TURN = "DOW_END_TURN"
    const val RESOLVE_COLONY_PHASE = "DOW_RESOLVE_COLONY_PHASE"
    const val HEARTBEAT = "DOW_HEARTBEAT"
    const val DISCONNECT = "DOW_DISCONNECT"
    const val RECLAIM_SEAT = "DOW_RECLAIM_SEAT"
    const val CHOOSE_BITE_SPREAD = "DOW_CHOOSE_BITE_SPREAD"
    const val DRAW_PANIC_CARD = "DOW_DRAW_PANIC_CARD"
    const val RESOLVE_PANIC = "DOW_RESOLVE_PANIC"
    const val TOGGLE_REST = "DOW_TOGGLE_REST"
    const val DRAW_SCAVENGER_GEAR = "DOW_DRAW_SCAVENGER_GEAR"
    const val RESOLVE_SCAVENGER_GEAR = "DOW_RESOLVE_SCAVENGER_GEAR"
}

/** Contract shared by the engine, view model and search card for repeat location searches. */
object DowSearchRequests {
    /** Total draws (first die-spending search + free repeats) allowed per player/location/turn. */
    const val MAX_DRAWS_PER_LOCATION = 4

    /**
     * Sentinel passed through the legacy `(survivorId, noise)` search callback to request the free
     * repeat-draw path. Real noise boosts are 0..2, so a negative value is unambiguous.
     */
    const val REPEAT_NOISE_SENTINEL = -1
}

@Immutable
@JsonClass(generateAdapter = true)
data class DowAction(
    val actionId: String = "",
    val senderId: String = "",
    val actionType: String,
    val survivorId: String? = null,
    val targetPlayerId: String? = null,
    val targetSurvivorId: String? = null,
    val locationId: String? = null,
    val destinationId: String? = null,
    val dieIndex: Int = -1,
    val secondDieIndex: Int = -1,
    /** Indices into the player's unspent dice for abilities that reroll several dice at once. */
    val dieIndices: List<Int> = emptyList(),
    val itemId: String? = null,
    val cardIds: List<String> = emptyList(),
    val noise: Int = 0,
    val keepIndex: Int = 0,
    val amount: Int = 0,
    val optionIndex: Int = -1,
    val voteYes: Boolean = false,
    val entranceIndex: Int = -1,
    val autoFinalize: Boolean = true,
    val dieId: String? = null,
    val biteChoice: String? = null,
    val autoPick: Boolean = true,
    val exileReason: String? = null,
    val equipImmediately: Boolean = false,
    /** Explicit opt-in for optional once-per-round search abilities (e.g. Jenny Clark). */
    val useAbilityBonus: Boolean = false,
)

@Immutable
data class DowActionOutcome(
    val state: DowGameState,
    val accepted: Boolean = true,
    val errorMessage: String? = null,
    val rolls: List<DowDiceRoll> = emptyList(),
    val searchCards: List<String> = emptyList(),
    val triggeredCrossroadsId: String? = null,
    val gameEnded: Boolean = false,
    val newLogEntries: List<DowLogEntry> = emptyList(),
    val colonyReport: DowColonyReport? = null,
    val exileVerdict: DowExileVerdict? = null,
)

enum class DowStoryPhase { PRE_ROLL, RESULT }

/**
 * Story-driven action moment shown after ANY accepted action (local human, bot, or remote player).
 * Actions that roll exposure play a spoiler-free [DowStoryPhase.PRE_ROLL] card (4 s), then the
 * d12 roll(s), then the [DowStoryPhase.RESULT] card (4 s). Other actions show the result directly
 * for 7 seconds. Carries actor/target tokens, bilingual copy, deltas and dice results.
 */
@Immutable
data class DowActionStory(
    val id: Long,
    val actionType: String,
    val actorName: String,
    val actorColorIndex: Int,
    val actorIsBot: Boolean = false,
    val actorIsLocal: Boolean = false,
    val survivorCardId: String? = null,
    val survivorNameEn: String? = null,
    val survivorNameFa: String? = null,
    val targetSurvivorCardId: String? = null,
    val targetColorIndex: Int = 0,
    val fromLocationId: String? = null,
    val toLocationId: String? = null,
    val labelEn: String,
    val labelFa: String,
    val headlineEn: String,
    val headlineFa: String,
    val detailEn: String = "",
    val detailFa: String = "",
    val itemId: String? = null,
    val foundItemId: String? = null,
    val privateToPlayerId: String? = null,
    val rollSummaryEn: String = "",
    val rollSummaryFa: String = "",
    /** Raw exposure-die rolls for this action, replayed as d12 cinematics AFTER the story card. */
    val exposureRolls: List<DowDiceRoll> = emptyList(),
    /** Presentation phase for actions that roll exposure; direct-result stories use RESULT. */
    val phase: DowStoryPhase = DowStoryPhase.RESULT,
    /** Spoiler-free in-progress statement shown before the d12 roll. */
    val introHeadlineEn: String = "",
    val introHeadlineFa: String = "",
    val introDetailEn: String = "",
    val introDetailFa: String = "",
    /** Public red-flag result line for a spreading bite chain and who must choose next. */
    val biteAlertEn: String = "",
    val biteAlertFa: String = "",
    val zombiesDelta: Int = 0,
    val woundsDelta: Int = 0,
    val frostbiteDelta: Int = 0,
    val moraleDelta: Int = 0,
    val barricadesDelta: Int = 0,
    val wasteDelta: Int = 0,
    val foodDelta: Int = 0,
    val cardsAdded: Int = 0,
)

/**
 * One accepted bot action, surfaced to a lone human in pass-and-play so they can
 * follow what the bots did. Only used when exactly one human is at the table.
 */
@Immutable
data class DowBotActionNotice(
    val id: Long,
    val playerName: String,
    val labelEn: String,
    val labelFa: String,
    val detailEn: String = "",
    val detailFa: String = "",
    val actionType: String = "",
    val fromLocationId: String? = null,
    val toLocationId: String? = null,
    val zombiesDelta: Int = 0,
    val woundsDelta: Int = 0,
    val moraleDelta: Int = 0,
    val barricadesDelta: Int = 0,
    val wasteDelta: Int = 0,
    val foodDelta: Int = 0,
    val itemId: String? = null,
    val survivorCardId: String? = null,
    val playerColorIndex: Int = 0,
)

@Immutable
data class DowColonyReport(
    val completedSteps: Int = 6,
    /** Immutable board snapshots after each resolved step; presentation only. */
    val frames: List<DowGameState> = emptyList(),
    val foodPaid: Int = 0,
    val foodRequired: Int = 0,
    val foodAvailableBefore: Int = 0,
    val mouthsToFeed: Int = 0,
    val starved: Boolean = false,
    val starvationTokensAfter: Int = 0,
    val starvationMoraleLost: Int = 0,
    val wasteCount: Int = 0,
    val wasteMoraleLost: Int = 0,
    val crisisTitleEn: String = "",
    val crisisTitleFa: String = "",
    val crisisPoints: Int = 0,
    val crisisNeeded: Int = 0,
    val crisisPrevented: Boolean = false,
    val crisisBonus: Boolean = false,
    val crisisMoraleDelta: Int = 0,
    val zombiesAdded: Int = 0,
    val colonyZombiesAdded: Int = 0,
    val locationZombiesAdded: Map<String, Int> = emptyMap(),
    val survivorsLost: Int = 0,
    val objectiveCompleted: Boolean = false,
    val roundAdvanced: Boolean = false,
    val completedRound: Int = 1,
    val nextRound: Int = 1,
    val maxRounds: Int = 6,
    val nextFirstPlayerName: String = "",
    val moraleAfter: Int = 0,
    val summary: String = "",
)

/**
 * Final tallied ballot verdict returned immediately when an Exile Council vote resolves.
 */
@Immutable
data class DowExileVerdict(
    val targetPlayerId: String,
    val targetPlayerName: String,
    val exiled: Boolean,
    val yesVotes: Int,
    val noVotes: Int,
    val moraleCollapsedFromInnocents: Boolean,
    val votes: Map<String, Boolean>,
)

// ---------------------------------------------------------------------------
// Static content models (not serialized inside game state; looked up by id).
// ---------------------------------------------------------------------------

@Immutable
data class DowSurvivorDef(
    val id: String,
    val name: String,
    val nameFa: String = name,
    val role: String,
    val roleFa: String = role,
    val influence: Int,
    val attack: Int,
    val search: Int,
    val set: DowSet,
    val abilityKind: DowAbilityKind = DowAbilityKind.NONE,
    val abilityValue: Int = 1,
    val abilityText: String = "",
    val abilityTextFa: String = "",
    val abilityCost: Int = 0,
    val abilityOncePerRound: Boolean = true,
    val passive: Boolean = false,
    val tags: List<String> = emptyList(),
    val woundLimit: Int = 3,
    val portraitSeed: Int = id.hashCode(),
    val exposureDieKind: String? = null,
    val frostbitePolicy: String = POLICY_STANDARD,
    val bitePolicy: String = POLICY_STANDARD,
    val biteSpreadPolicy: String = POLICY_STANDARD,
    val exposureFaceOverride: Map<String, String> = emptyMap(),
    val exposureOverrideCause: String = "MOVE",
    /** True when using this ability requires choosing an item card from the player's hand. */
    val abilityNeedsCard: Boolean = false,
    /** Optional required item kind for the chosen ability card (null = any non-experiment card). */
    val abilityCardKind: DowItemKind? = null,
) {
    /**
     * True only for abilities that are manually activated through USE_ABILITY. Automatic/passive
     * abilities (search bonuses, exposure overrides, attack/move without exposure, etc.) trigger
     * from their own game rule and must not show a Use Ability action or consume a use.
     */
    val isManualAbility: Boolean
        get() = !passive && if (abilityKind == DowAbilityKind.ATTACK_NO_EXPOSURE) {
            abilityCost > 0
        } else {
            when (abilityKind) {
                DowAbilityKind.FREE_BARRICADE,
                DowAbilityKind.KILL_ZOMBIES,
                DowAbilityKind.HEAL_WOUND,
                DowAbilityKind.REMOVE_DESPAIR,
                DowAbilityKind.GAIN_FOOD,
                DowAbilityKind.GAIN_MORALE,
                DowAbilityKind.SACRIFICE_MORALE,
                DowAbilityKind.EXTRA_MOVE,
                DowAbilityKind.REROLL_DIE,
                DowAbilityKind.REROLL_DICE,
                DowAbilityKind.DRAW_ITEM,
                DowAbilityKind.CRISIS_STUDY,
                DowAbilityKind.REMOVE_NOISE,
                DowAbilityKind.IMPROVEMENT,
                DowAbilityKind.INSPECT_HAND,
                DowAbilityKind.STEAL_CARD,
                DowAbilityKind.MOVE_ZOMBIES,
                DowAbilityKind.GIFT_EXCHANGE -> true
                else -> false
            }
        }

    companion object {
        const val POLICY_STANDARD = "STANDARD"
        const val POLICY_TO_WOUND = "TO_WOUND"
        const val POLICY_IGNORED = "IGNORED"
        const val POLICY_IMMUNE = "IMMUNE"
    }
}

/** True when this survivor's manual ability cannot be used again (once/round or once/game). */
fun DowSurvivorDef.isAbilitySpent(survivor: DowSurvivorState): Boolean =
    if (id == "fernanda_suarez") {
        survivor.abilityUsedThisGame
    } else {
        abilityOncePerRound && survivor.abilityUsedThisRound
    }

@Immutable
data class DowItemDef(
    val id: String,
    val name: String,
    val nameFa: String = name,
    val set: DowSet,
    val deck: String,
    val kind: DowItemKind,
    val symbols: List<DowSymbol> = emptyList(),
    val playEffect: DowPlayEffect = DowPlayEffect.NONE,
    val effectValue: Int = 1,
    val text: String = "",
    val textFa: String = text,
    val equippable: Boolean = false,
    val attackBonus: Int = 0,
    val searchBonus: Int = 0,
    val influenceBonus: Int = 0,
    val equipText: String = "",
    val equipTextFa: String = equipText,
    val oncePerRound: Boolean = false,
    val tags: List<String> = emptyList(),
    /** Equipped weapon: attacks made by this survivor do not roll the exposure die. */
    val attackNoExposure: Boolean = false,
)

@Immutable
data class DowGoalDef(
    val type: DowGoalType,
    val target: Int,
    val symbols: List<DowSymbol> = emptyList(),
    val descriptionEn: String = "",
    val descriptionFa: String = "",
    val atMost: Boolean = false,
)

@Immutable
data class DowObjectiveDef(
    val id: String,
    val set: DowSet,
    val titleEn: String,
    val titleFa: String,
    val narrativeEn: String,
    val narrativeFa: String,
    val startingMorale: Int = 6,
    val rounds: Int = 6,
    val startZombiesColony: Int = 2,
    val startZombiesLocations: Int = 2,
    val goal: DowGoalDef,
    val hardcoreGoal: DowGoalDef = goal,
    val hardcoreMorale: Int = (startingMorale - 1).coerceAtLeast(3),
    val setupEn: String = "",
    val setupFa: String = "",
    val module: DowModule? = null,
    val tags: List<String> = emptyList(),
)

@Immutable
data class DowSecretObjectiveDef(
    val id: String,
    val set: DowSet,
    val titleEn: String,
    val titleFa: String,
    val narrativeEn: String,
    val narrativeFa: String,
    val goal: DowGoalDef,
    val isBetrayal: Boolean = false,
    val requiresMainObjective: Boolean = true,
    val maxMorale: Int? = null,
    val module: DowModule? = null,
    val exiled: Boolean = false,
    val tags: List<String> = emptyList(),
)

@Immutable
data class DowCrisisDef(
    val id: String,
    val set: DowSet,
    val titleEn: String,
    val titleFa: String,
    val narrativeEn: String,
    val narrativeFa: String,
    val preventSymbols: List<DowSymbol>,
    val failureMorale: Int = 1,
    val failureZombiesColony: Int = 0,
    val failureZombiesLocations: Int = 0,
    val failureDespair: Int = 0,
    val failureBandits: Int = 0,
    val failureWaste: Int = 0,
    val bonusMorale: Int = 1,
    val module: DowModule? = null,
    val tags: List<String> = emptyList(),
)

@Immutable
data class DowEffectDef(
    val type: DowEffectType,
    val value: Int = 1,
    val locationScope: String = "ACTIVE",
    val playerScope: String = "ACTIVE",
    val symbol: DowSymbol? = null,
)

@Immutable
data class DowCrossroadsOptionDef(
    val labelEn: String,
    val labelFa: String,
    val resultEn: String,
    val resultFa: String,
    val effects: List<DowEffectDef> = emptyList(),
)

@Immutable
data class DowCrossroadsDef(
    val id: String,
    val set: DowSet,
    val titleEn: String,
    val titleFa: String,
    val triggerType: DowTriggerType,
    val triggerEn: String,
    val triggerFa: String,
    val narrativeEn: String,
    val narrativeFa: String,
    val options: List<DowCrossroadsOptionDef>,
    val vote: Boolean = false,
    val mature: Boolean = false,
    val module: DowModule? = null,
)

@Immutable
data class DowImprovementDef(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val textEn: String,
    val textFa: String,
    val requiredAdvancement: Int = 2,
    val effect: String,
    val value: Int = 1,
)

@Immutable
data class DowExperimentDef(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val textEn: String,
    val textFa: String,
    val zombies: Int = 1,
    val wounds: Int = 0,
)

@Immutable
data class DowLocationDef(
    val id: String,
    val nameEn: String,
    val nameFa: String,
    val subtitleEn: String,
    val subtitleFa: String,
    val deck: String,
    val survivorCapacity: Int = 4,
    val zombieCapacity: Int = 3,
    val accent: Long = 0xFF6B7C8FL,
    val icon: String = "BUILDING",
    val searchable: Boolean = true,
    val set: DowSet = DowSet.BASE,
    val module: DowModule? = null,
    val descriptionEn: String = "",
    val descriptionFa: String = "",
)

@Immutable
data class DowSecretObjectiveEvaluation(
    val objective: DowSecretObjectiveDef,
    val progress: Int,
    val target: Int,
    val mainObjectiveComplete: Boolean,
    val complete: Boolean,
)

@Immutable
data class DowMainObjectiveEvaluation(
    val objective: DowObjectiveDef,
    val progress: Int,
    val target: Int,
    val complete: Boolean,
)
