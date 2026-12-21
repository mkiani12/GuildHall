package com.example.games.wingspan.model

import com.example.core.theme.WingspanArtPalette

/**
 * Wingspan — core data model.
 * Base game + European, Oceania, Asia and Americas expansions.
 */
enum class FoodType(val key: String) {
    INVERTEBRATE("invertebrate"),
    SEED("seed"),
    FISH("fish"),
    FRUIT("fruit"),
    RODENT("rodent"),
    NECTAR("nectar"),
}

enum class Habitat(val key: String) {
    FOREST("forest"),
    GRASSLAND("grassland"),
    WETLAND("wetland"),
}

enum class NestType {
    BOWL, CAVITY, GROUND, PLATFORM, STAR,
}

enum class BirdColor {
    BROWN, BLUE, GREEN, RED, YELLOW, PURPLE, WHITE, BLACK,
}

enum class WingspanExpansion(val key: String, val titleEn: String, val titleFa: String) {
    EUROPEAN("european", "European Expansion", "بسته اروپا"),
    OCEANIA("oceania", "Oceania Expansion", "بسته اقیانوسیه"),
    ASIA("asia", "Asia Expansion", "بسته آسیا"),
    AMERICAS("americas", "Americas Expansion", "بسته آمریکا"),
}

enum class PowerTrigger(val key: String) {
    WHEN_PLAYED("when_played"),   // white
    ACTIVATED("activated"),       // brown
    ROUND_END("round_end"),       // teal
    GAME_END("game_end"),         // yellow
}

enum class PowerEffect {
    GAIN_FOOD,
    LAY_EGG,
    DRAW_CARD,
    CACHE_FOOD,
    TUCK_CARD,
    SCORE_VP,
}

data class BirdPower(
    val trigger: PowerTrigger,
    val effect: PowerEffect,
    val amount: Int = 1,
    val foodType: FoodType? = null,
) {
    companion object {
        val NONE = BirdPower(PowerTrigger.ACTIVATED, PowerEffect.SCORE_VP, 0)
    }
}

data class BirdCard(
    val id: String,
    val nameEn: String,
    val scientificName: String,
    val expansion: WingspanExpansion?,
    val habitats: List<Habitat>,
    val foodCost: Map<FoodType, Int>,
    val nest: NestType,
    val eggLimit: Int,
    val wingspanCm: Int,
    val points: Int,
    val color: BirdColor,
    val power: BirdPower,
) {
    val foodCostTotal: Int get() = foodCost.values.sum()
    val isBase: Boolean get() = expansion == null
}

data class BonusCard(
    val id: String,
    val category: BonusCategory,
    val pointsPerMatch: Int = 1,
    val expansion: WingspanExpansion? = null,
)

enum class BonusCategory {
    FOREST_BIRDS,
    GRASSLAND_BIRDS,
    WETLAND_BIRDS,
    CAVITY_NESTS,
    BOWL_NESTS,
    PLATFORM_NESTS,
    GROUND_NESTS,
    LARGE_WINGSPAN,
    SMALL_WINGSPAN,
    HIGH_EGG_LIMIT,
    STAR_NESTS,
    FIVE_EGG_BIRDS,
}

enum class RoundGoalType {
    BIRDS_IN_FOREST,
    BIRDS_IN_GRASSLAND,
    BIRDS_IN_WETLAND,
    EGGS_IN_FOREST,
    EGGS_IN_GRASSLAND,
    EGGS_IN_WETLAND,
    BIRDS_WITH_EGGS,
    NEST_BOWL,
    NEST_CAVITY,
    NEST_GROUND,
    NEST_PLATFORM,
    NEST_STAR,
    TOTAL_BIRDS,
    LARGE_WINGSPAN_BIRDS,
}

enum class GoalScoringMode {
    /** Green side: majority scoring (1st 5, 2nd 2, 3rd 1, ties split and round down). */
    GREEN_MAJORITY,
    /** Blue side: 1 point per target item, capped at 5. */
    BLUE_PER_TARGET,
}

data class RoundGoal(
    val type: RoundGoalType,
    val mode: GoalScoringMode,
)

data class PlacedBird(
    val id: String,
    val cardId: String,
    val eggs: Int = 0,
    val cachedFood: Int = 0,
    val tuckedCards: Int = 0,
) {
    val storedPoints: Int get() = cachedFood + tuckedCards
}

data class WingspanPlayer(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorHex: Long,
    val isBot: Boolean,
    val botLevel: Int = 2,
    val food: Map<FoodType, Int> = emptyMap(),
    val hand: List<String> = emptyList(),
    val bonusCard: BonusCard? = null,
    val birds: Map<Habitat, List<PlacedBird>> = Habitat.entries.associateWith { emptyList() },
    val turnsTakenThisRound: Int = 0,
    val roundGoalPoints: Int = 0,
    val nectarSpent: Map<Habitat, Int> = Habitat.entries.associateWith { 0 },
    val tuckedExtraPoints: Int = 0,
) {
    fun foodCount(type: FoodType): Int = food[type] ?: 0
    fun totalFood(): Int = food.values.sum()
    fun row(habitat: Habitat): List<PlacedBird> = birds[habitat] ?: emptyList()
    fun rowCount(habitat: Habitat): Int = row(habitat).size
    fun allPlaced(): List<PlacedBird> = Habitat.entries.flatMap { row(it) }
    fun totalBirds(): Int = allPlaced().size
    fun totalEggs(): Int = allPlaced().sumOf { it.eggs }
    fun totalCachedFood(): Int = allPlaced().sumOf { it.cachedFood }
    fun totalTucked(): Int = allPlaced().sumOf { it.tuckedCards }
    fun nectarFor(habitat: Habitat): Int = nectarSpent[habitat] ?: 0
    fun hasBirdInAllHabitats(): Boolean = Habitat.entries.all { rowCount(it) > 0 }
}

data class RoundGoalResult(
    val round: Int,
    val goal: RoundGoal,
    val countsByPlayer: Map<String, Int>,
    val pointsByPlayer: Map<String, Int>,
)

data class WingspanLogEntry(
    val id: Int,
    val round: Int,
    val actorName: String,
    val messageEn: String,
    val messageFa: String = "",
    val tone: LogTone = LogTone.INFO,
)

enum class LogTone {
    INFO,
    ACTION,
    POWER,
    ROUND,
    SCORING,
    SYSTEM,
}

enum class GamePhase {
    PLAYING,
    GAME_OVER,
}

data class WingspanMatchState(
    val matchId: String,
    val seed: Long,
    val expansions: Set<WingspanExpansion>,
    val players: List<WingspanPlayer>,
    val deck: List<String>,
    val tray: List<String>,
    val discard: List<String>,
    val feeder: List<FoodType>,
    val round: Int = 1,
    val roundGoals: List<RoundGoal>,
    val roundGoalResults: List<RoundGoalResult> = emptyList(),
    val firstPlayerIndex: Int = 0,
    val currentPlayerIndex: Int = 0,
    val actionCounter: Int = 0,
    val phase: GamePhase = GamePhase.PLAYING,
    val log: List<WingspanLogEntry> = emptyList(),
) {
    val nectarEnabled: Boolean
        get() = WingspanExpansion.OCEANIA in expansions || WingspanExpansion.AMERICAS in expansions
    val nectarMajorityScoringEnabled: Boolean
        get() = WingspanExpansion.OCEANIA in expansions
    val traySize: Int
        get() = 3 +
            (if (WingspanExpansion.ASIA in expansions) 1 else 0) +
            (if (WingspanExpansion.AMERICAS in expansions) 1 else 0)
    val currentPlayer: WingspanPlayer
        get() = players[currentPlayerIndex.coerceIn(0, players.lastIndex)]
    val currentRoundGoal: RoundGoal
        get() = roundGoals[(round - 1).coerceIn(0, roundGoals.lastIndex)]
    val turnsPerPlayerThisRound: Int
        get() = WingspanRules.requiredTurnsForRound(round)

    fun playerById(id: String): WingspanPlayer? = players.firstOrNull { it.id == id }
}

/** Sealed player actions accepted by [com.example.games.wingspan.engine.WingspanEngine.applyAction]. */
sealed interface WingspanAction {
    data class PlayBird(val cardId: String, val habitat: Habitat) : WingspanAction
    data class GainFood(
        val dieIndices: List<Int> = emptyList(),
        val discardCardId: String? = null,
    ) : WingspanAction

    data class LayEggs(
        val allocations: Map<String, Int> = emptyMap(),
        val payFoodForExtra: Boolean = false,
    ) : WingspanAction

    data class DrawCards(
        val trayCardIds: List<String> = emptyList(),
        val discardEggForExtra: Boolean = false,
    ) : WingspanAction
}

data class ActionResult(
    val ok: Boolean,
    val state: WingspanMatchState,
    val message: String = "",
    val error: String? = null,
)

data class PlayerScore(
    val playerId: String,
    val playerName: String,
    val birdPoints: Int,
    val eggPoints: Int,
    val cachedFoodPoints: Int,
    val tuckedPoints: Int,
    val bonusPoints: Int,
    val roundGoalPoints: Int,
    val nectarPoints: Int,
    val duetBonus: Int,
    val extraPoints: Int,
    val total: Int,
    val unusedFood: Int,
    val rank: Int = 1,
)

data class SeatConfig(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorHex: Long = WingspanArtPalette.DEFAULT_SEAT_COLOR_HEX,
    val isBot: Boolean = false,
    val botLevel: Int = 2,
)

/** Static rule helpers shared by engine, bots and UI. */
object WingspanRules {
    const val MAX_BIRDS_PER_HABITAT = 5
    const val ROUNDS = 4
    val ROUND_TURNS = listOf(8, 7, 6, 5)
    val MAJORITY_POINTS = listOf(5, 2, 1)
    val NECTAR_MAJORITY_POINTS = listOf(5, 2)
    const val BLUE_GOAL_CAP = 5

    fun requiredTurnsForRound(round: Int): Int =
        ROUND_TURNS[(round - 1).coerceIn(0, ROUND_TURNS.lastIndex)]

    /** Food / egg / card payout for a habitat row holding [birdCount] birds. */
    fun actionStrength(birdCount: Int): Int = when (birdCount.coerceIn(0, MAX_BIRDS_PER_HABITAT)) {
        0 -> 1
        1 -> 2
        2 -> 2
        3 -> 3
        4 -> 3
        else -> 4
    }

    /** Slots with 2 or 4 birds allow the optional +1 (discard card / pay food / discard egg). */
    fun optionalExtraAvailable(birdCount: Int): Boolean = birdCount == 2 || birdCount == 4

    fun eggCostForSlot(existingBirdsInRow: Int): Int = existingBirdsInRow.coerceIn(0, 4)

    fun baseFoodSet(): Set<FoodType> = setOf(
        FoodType.INVERTEBRATE,
        FoodType.SEED,
        FoodType.FISH,
        FoodType.FRUIT,
        FoodType.RODENT,
    )

    fun allFoods(nectarEnabled: Boolean): List<FoodType> =
        if (nectarEnabled) FoodType.entries.toList() else baseFoodSet().toList()
}
