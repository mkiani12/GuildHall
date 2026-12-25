package com.example.core.preparation

import com.example.core.profile.PlayerNameUtils
import com.example.core.registry.GameCatalog
import com.example.core.multiplayer.model.LobbySeat
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID
import kotlin.random.Random

enum class PreparationPhase {
    DICE_ROLL_OFF,
    COLOR_DRAFT,
    ORDER_REVEAL,
}

@JsonClass(generateAdapter = true)
data class PreparationColorOption(
    val colorIndex: Int,
    val nameEn: String,
    val nameFa: String,
    val colorHex: Long,
) {
    fun name(isPersian: Boolean): String = if (isPersian) nameFa else nameEn
}

@JsonClass(generateAdapter = true)
data class PreparationSeatState(
    val seatId: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val host: Boolean = false,
    val botDifficulty: String? = null,
    val onlineUid: String? = null,
    val initialColorIndex: Int = 0,
    val rollHistory: List<Int> = emptyList(),
    val currentRoundRoll: Int? = null,
    val resolvedPickRank: Int? = null,
    val chosenColorIndex: Int? = null,
    val finalTurnOrder: Int? = null,
)

@JsonClass(generateAdapter = true)
data class PreparationTieBracket(
    val startRank: Int,
    val endRank: Int,
    val seatIds: List<String>,
)

@JsonClass(generateAdapter = true)
data class GamePreparationState(
    val prepId: String,
    val gameId: String,
    val mode: String,
    val phase: String = PreparationPhase.DICE_ROLL_OFF.name,
    val roundNumber: Int = 1,
    val revision: Int = 1,
    val seats: List<PreparationSeatState>,
    val activeBrackets: List<PreparationTieBracket>,
    val activePickerSeatId: String? = null,
    val colorPalette: List<PreparationColorOption>,
    val lastEventEn: String = "",
    val lastEventFa: String = "",
) {
    fun phaseEnum(): PreparationPhase =
        PreparationPhase.entries.firstOrNull { it.name == phase } ?: PreparationPhase.DICE_ROLL_OFF

    fun seatById(id: String): PreparationSeatState? =
        seats.firstOrNull { it.seatId == id }

    fun canSeatRoll(seatId: String): Boolean {
        if (phaseEnum() != PreparationPhase.DICE_ROLL_OFF) return false
        if (activeBrackets.none { seatId in it.seatIds }) return false
        return seatById(seatId)?.currentRoundRoll == null
    }

    fun canSeatPickColor(seatId: String): Boolean {
        if (phaseEnum() != PreparationPhase.COLOR_DRAFT) return false
        return activePickerSeatId == seatId && seatById(seatId)?.chosenColorIndex == null
    }

    fun takenColorIndices(): Set<Int> =
        seats.mapNotNull { it.chosenColorIndex }.toSet()

    fun availableColors(): List<PreparationColorOption> {
        val taken = takenColorIndices()
        return colorPalette.filter { it.colorIndex !in taken }
    }

    /** Colors the active picker may choose: every color nobody has locked in yet. */
    fun selectableColorsFor(seatId: String): List<PreparationColorOption> {
        val seat = seatById(seatId) ?: return emptyList()
        if (seat.chosenColorIndex != null) return emptyList()
        return availableColors()
    }

    fun isColorSelectableBy(seatId: String, colorIndex: Int): Boolean {
        if (phaseEnum() != PreparationPhase.COLOR_DRAFT) return false
        val seat = seatById(seatId) ?: return false
        if (seat.chosenColorIndex != null) return false
        return colorIndex !in takenColorIndices()
    }

    fun colorOptionFor(colorIndex: Int?): PreparationColorOption? =
        colorIndex?.let { idx -> colorPalette.firstOrNull { it.colorIndex == idx } }

    fun seatsInPickOrder(): List<PreparationSeatState> =
        seats.sortedWith(
            compareBy<PreparationSeatState> { it.resolvedPickRank ?: Int.MAX_VALUE }
                .thenBy { it.name },
        )

    fun seatsInFinalTurnOrder(): List<PreparationSeatState> =
        seats.sortedWith(
            compareBy<PreparationSeatState> { it.finalTurnOrder ?: Int.MAX_VALUE }
                .thenBy { it.resolvedPickRank ?: Int.MAX_VALUE },
        )

    fun lastEvent(isPersian: Boolean): String =
        if (isPersian && lastEventFa.isNotBlank()) lastEventFa else lastEventEn

    /**
     * Stable "self" seat for pass-and-play draft UI.
     *
     * Once a human locks a color, keep binding the HUD/self summaries to that seat while later
     * commanders draft so the chosen color never appears to flip to the next human's default
     * color. Before the first human pick (and during dice roll-off) it follows the active human
     * picker, falling back to the first human seat.
     */
    fun passAndPlaySelfSeatId(): String? {
        val activeHuman = activePickerSeatId?.takeIf { id -> seatById(id)?.isBot == false }
        val lastChosenHuman = seats
            .filter { !it.isBot && it.chosenColorIndex != null }
            .maxByOrNull { it.resolvedPickRank ?: Int.MIN_VALUE }
        val firstHuman = seats.firstOrNull { !it.isBot }?.seatId
        return when (phaseEnum()) {
            PreparationPhase.COLOR_DRAFT, PreparationPhase.ORDER_REVEAL ->
                lastChosenHuman?.seatId ?: activeHuman ?: firstHuman
            else -> activeHuman ?: lastChosenHuman?.seatId ?: firstHuman
        }
    }
}

object PreparationActionTypes {
    const val ROLL_DIE = "ROLL_DIE"
    const val PICK_COLOR = "PICK_COLOR"
}

@JsonClass(generateAdapter = true)
data class GamePreparationAction(
    val actionId: String = UUID.randomUUID().toString(),
    val seatId: String,
    val type: String,
    val colorIndex: Int? = null,
    val expectedRound: Int? = null,
)

/**
 * Pure, host-authoritative Game Preparation state machine shared across Risk, Terraforming Mars,
 * and Chinatown 1965:
 * 1. All players roll a d6 (`DICE_ROLL_OFF`). Highest roller wins Pick #1, down to lowest roller (#N).
 *    Tied players re-roll strictly inside their own rank bracket until every pick rank is unique.
 * 2. Players pick their game color from Pick #1 down to Pick #N (`COLOR_DRAFT`). Any color not
 *    yet locked in may be chosen; a chosen color is permanently locked to its picker. Taking a
 *    waiting commander's current color swaps the two colors immediately so every team always has
 *    a unique, stable color.
 * 3. Final gameplay turn order is the exact inverse of color pick order (`ORDER_REVEAL`):
 *    last player to choose a color plays 1st; first player to choose a color plays last.
 */
object GamePreparationEngine {

    fun colorPaletteForGame(gameId: String): List<PreparationColorOption> = when (gameId) {
        GameCatalog.RISK_ID -> listOf(
            PreparationColorOption(0, "Crimson", "سرخ لاکی", 0xFFB71C1CL),
            PreparationColorOption(1, "Jade", "یشمی", 0xFF1B6B52L),
            PreparationColorOption(2, "Cobalt", "کبالت", 0xFF1D5293L),
            PreparationColorOption(3, "Amber", "کهربایی", 0xFFC98A12L),
            PreparationColorOption(4, "Plum", "ارغوانی", 0xFF743282L),
            PreparationColorOption(5, "Copper", "مسی", 0xFF9E5128L),
        )
        GameCatalog.MARS_ID -> listOf(
            PreparationColorOption(0, "Copper", "مسی", 0xFFE08E45L),
            PreparationColorOption(1, "Cerulean", "آسمانی", 0xFF3FA9F5L),
            PreparationColorOption(2, "Emerald", "زمردی", 0xFF4CC97EL),
            PreparationColorOption(3, "Crimson", "سرخ", 0xFFE05263L),
            PreparationColorOption(4, "Violet", "بنفش", 0xFFB07CE8L),
        )
        GameCatalog.DEAD_OF_WINTER_ID -> listOf(
            // Must match DeadOfWinterPalette.PlayerStandeeColors order and hex values so a color
            // chosen in the draft is the exact standee color shown in the match.
            PreparationColorOption(0, "Crimson", "سرخ", 0xFFC43B3BL),
            PreparationColorOption(1, "Cobalt", "کبالت", 0xFF2B7BB9L),
            PreparationColorOption(2, "Pine", "کاج", 0xFF2F8A61L),
            PreparationColorOption(3, "Ochre", "خردلی", 0xFFD18E28L),
            PreparationColorOption(4, "Plum", "ارغوانی", 0xFF814BA6L),
        )
        GameCatalog.POWERGRID_ID -> listOf(
            // Matches PowerGridPalette.SEAT_COLOR_HEX so drafted colors carry into the match.
            PreparationColorOption(0, "Copper", "مسی", 0xFFE08A3CL),
            PreparationColorOption(1, "Teal", "سبزآبی", 0xFF3C9AA3L),
            PreparationColorOption(2, "Signal Red", "سرخ", 0xFFD94F45L),
            PreparationColorOption(3, "Violet", "بنفش", 0xFF8E6CC7L),
            PreparationColorOption(4, "Jade", "یشمی", 0xFF6DA34DL),
            PreparationColorOption(5, "Brass", "برنجی", 0xFFD9B44AL),
        )
        else -> listOf(
            PreparationColorOption(0, "Crimson", "سرخ", 0xFFB71C1CL),
            PreparationColorOption(1, "Jade", "یشمی", 0xFF1B6B52L),
            PreparationColorOption(2, "Cobalt", "کبالت", 0xFF1D4E89L),
            PreparationColorOption(3, "Gold", "طلایی", 0xFFC4840EL),
            PreparationColorOption(4, "Plum", "ارغوانی", 0xFF6A2C70L),
        )
    }

    fun createPreparation(
        gameId: String,
        mode: String,
        seats: List<LobbySeat>,
        prepId: String = "prep_${UUID.randomUUID().toString().take(8)}",
    ): GamePreparationState {
        require(seats.size >= 2) { "Preparation stage requires at least 2 players." }
        val normalizedSeats = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )
        val palette = colorPaletteForGame(gameId)
        val prepSeats = normalizedSeats.mapIndexed { idx, s ->
            PreparationSeatState(
                seatId = s.id,
                name = s.name,
                avatarId = s.avatarId,
                isBot = s.isBot,
                host = s.host,
                botDifficulty = s.botDifficulty,
                onlineUid = s.onlineUid,
                initialColorIndex = s.colorIndex.coerceIn(0, palette.lastIndex),
            )
        }
        return GamePreparationState(
            prepId = prepId,
            gameId = gameId,
            mode = mode,
            phase = PreparationPhase.DICE_ROLL_OFF.name,
            roundNumber = 1,
            revision = 1,
            seats = prepSeats,
            activeBrackets = listOf(
                PreparationTieBracket(
                    startRank = 1,
                    endRank = prepSeats.size,
                    seatIds = prepSeats.map { it.seatId },
                ),
            ),
            activePickerSeatId = null,
            colorPalette = palette,
            lastEventEn = "Each player rolls a die — highest picks color #1; ties roll again.",
            lastEventFa = "هر بازیکن یک تاس می‌ریزد — بیشترین عدد نفر اولِ انتخاب رنگ است؛ تساوی‌ها دوباره تاس می‌ریزند.",
        )
    }

    fun rollDie(
        state: GamePreparationState,
        seatId: String,
        forcedRoll: Int? = null,
        random: Random = Random.Default,
    ): Result<GamePreparationState> {
        if (state.phaseEnum() != PreparationPhase.DICE_ROLL_OFF) {
            return Result.failure(IllegalStateException("Dice roll-off is already complete."))
        }
        if (state.activeBrackets.none { seatId in it.seatIds }) {
            return Result.failure(IllegalArgumentException("Seat $seatId is not waiting to roll in this bracket."))
        }
        val seat = state.seatById(seatId)
            ?: return Result.failure(IllegalArgumentException("Unknown seat $seatId."))
        if (seat.currentRoundRoll != null) {
            return Result.failure(IllegalStateException("${seat.name} already rolled this round."))
        }

        val die = forcedRoll?.coerceIn(1, 6) ?: (random.nextInt(6) + 1)
        val updatedSeats = state.seats.map { s ->
            if (s.seatId == seatId) {
                s.copy(
                    currentRoundRoll = die,
                    rollHistory = s.rollHistory + die,
                )
            } else {
                s
            }
        }

        val seatMap = updatedSeats.associateBy { it.seatId }
        val activeSeatIds = state.activeBrackets.flatMap { it.seatIds }
        val allActiveRolled = activeSeatIds.all { seatMap[it]?.currentRoundRoll != null }

        if (!allActiveRolled) {
            return Result.success(
                state.copy(
                    revision = state.revision + 1,
                    seats = updatedSeats,
                    lastEventEn = "${seat.name} rolled a $die.",
                    lastEventFa = "${seat.name} عدد $die آورد.",
                ),
            )
        }

        return resolveCompletedRollRound(
            previousState = state,
            rolledSeats = updatedSeats,
            lastRollerName = seat.name,
            lastDie = die,
        )
    }

    private fun resolveCompletedRollRound(
        previousState: GamePreparationState,
        rolledSeats: List<PreparationSeatState>,
        lastRollerName: String,
        lastDie: Int,
    ): Result<GamePreparationState> {
        val seatById = rolledSeats.associateBy { it.seatId }.toMutableMap()
        val nextBrackets = mutableListOf<PreparationTieBracket>()

        for (bracket in previousState.activeBrackets.sortedBy { it.startRank }) {
            var rankCursor = bracket.startRank
            for (dieFace in 6 downTo 1) {
                val matchingIds = bracket.seatIds.filter { seatById[it]?.currentRoundRoll == dieFace }
                if (matchingIds.isEmpty()) continue
                if (matchingIds.size == 1) {
                    val winnerId = matchingIds.first()
                    val existing = seatById[winnerId] ?: continue
                    seatById[winnerId] = existing.copy(resolvedPickRank = rankCursor)
                    rankCursor += 1
                } else {
                    val endRank = rankCursor + matchingIds.size - 1
                    nextBrackets.add(
                        PreparationTieBracket(
                            startRank = rankCursor,
                            endRank = endRank,
                            seatIds = matchingIds,
                        ),
                    )
                    matchingIds.forEach { tiedId ->
                        val existing = seatById[tiedId]
                        if (existing != null) {
                            seatById[tiedId] = existing.copy(
                                resolvedPickRank = null,
                                currentRoundRoll = null,
                            )
                        }
                    }
                    rankCursor += matchingIds.size
                }
            }
        }

        val resolvedSeats = rolledSeats.map { seatById[it.seatId] ?: it }

        if (nextBrackets.isNotEmpty()) {
            val tiedNames = nextBrackets.flatMap { it.seatIds }
                .mapNotNull { seatById[it]?.name }
                .joinToString(", ")
            val nextRound = previousState.roundNumber + 1
            return Result.success(
                previousState.copy(
                    phase = PreparationPhase.DICE_ROLL_OFF.name,
                    roundNumber = nextRound,
                    revision = previousState.revision + 1,
                    seats = resolvedSeats,
                    activeBrackets = nextBrackets,
                    lastEventEn = "$lastRollerName rolled $lastDie. Tie detected ($tiedNames) — roll again in Round $nextRound!",
                    lastEventFa = "$lastRollerName عدد $lastDie آورد. تساوی بین ($tiedNames) — تاس مجدد در دور $nextRound!",
                ),
            )
        }

        val firstPicker = resolvedSeats.minByOrNull { it.resolvedPickRank ?: Int.MAX_VALUE }
        return Result.success(
            previousState.copy(
                phase = PreparationPhase.COLOR_DRAFT.name,
                revision = previousState.revision + 1,
                seats = resolvedSeats,
                activeBrackets = emptyList(),
                activePickerSeatId = firstPicker?.seatId,
                lastEventEn = "$lastRollerName rolled $lastDie. All ranks settled — ${firstPicker?.name ?: "Pick #1"} picks color #1!",
                lastEventFa = "$lastRollerName عدد $lastDie آورد. رتبه‌ها مشخص شد — ${firstPicker?.name ?: "نفر اول"} اولین رنگ را انتخاب می‌کند!",
            ),
        )
    }

    fun rollAllPendingInRound(
        state: GamePreparationState,
        random: Random = Random.Default,
    ): Result<GamePreparationState> {
        if (state.phaseEnum() != PreparationPhase.DICE_ROLL_OFF) {
            return Result.failure(IllegalStateException("Not in dice roll-off phase."))
        }
        val startingRound = state.roundNumber
        var cur = state
        val pendingIds = cur.activeBrackets
            .flatMap { it.seatIds }
            .filter { cur.seatById(it)?.currentRoundRoll == null }
        if (pendingIds.isEmpty()) {
            return Result.failure(IllegalStateException("No unrolled seats in Round $startingRound."))
        }
        for (sid in pendingIds) {
            if (cur.phaseEnum() != PreparationPhase.DICE_ROLL_OFF || cur.roundNumber != startingRound) break
            cur = rollDie(cur, sid, random = random).getOrThrow()
        }
        return Result.success(cur)
    }

    fun pickColor(
        state: GamePreparationState,
        seatId: String,
        colorIndex: Int,
    ): Result<GamePreparationState> {
        if (state.phaseEnum() != PreparationPhase.COLOR_DRAFT) {
            return Result.failure(IllegalStateException("Not currently in color draft phase."))
        }
        if (state.activePickerSeatId != seatId) {
            return Result.failure(IllegalStateException("It is not $seatId's turn to pick a color."))
        }
        val colorOption = state.colorOptionFor(colorIndex)
            ?: return Result.failure(IllegalArgumentException("Invalid color index $colorIndex."))
        if (colorIndex in state.takenColorIndices()) {
            return Result.failure(IllegalStateException("Color ${colorOption.nameEn} is already taken."))
        }
        val picker = state.seatById(seatId)
            ?: return Result.failure(IllegalArgumentException("Unknown seat $seatId."))

        // If the picker takes a color currently held by another waiting commander, swap the two
        // colors immediately: the picker gets the chosen color and that commander takes the
        // picker's previous color, keeping every team's color unique and instantaneously settled.
        val pickerPreviousColor = picker.initialColorIndex.coerceIn(0, 5)
        val waitingHolder = state.seats.firstOrNull { seat ->
            seat.seatId != seatId &&
                seat.chosenColorIndex == null &&
                seat.initialColorIndex == colorIndex
        }
        val didSwap = waitingHolder != null && pickerPreviousColor != colorIndex
        val updatedSeats = state.seats.map { s ->
            when {
                s.seatId == seatId -> s.copy(chosenColorIndex = colorIndex)
                didSwap && s.seatId == waitingHolder?.seatId ->
                    s.copy(initialColorIndex = pickerPreviousColor)
                else -> s
            }
        }
        val swappedNameEn = state.colorOptionFor(pickerPreviousColor)?.nameEn.orEmpty()
        val swappedNameFa = state.colorOptionFor(pickerPreviousColor)?.nameFa.orEmpty()
        val swapNoteEn = if (didSwap) {
            " ${waitingHolder?.name} swapped to $swappedNameEn."
        } else {
            ""
        }
        val swapNoteFa = if (didSwap) {
            " ${waitingHolder?.name} به $swappedNameFa تغییر کرد."
        } else {
            ""
        }

        val nextPicker = updatedSeats
            .filter { it.chosenColorIndex == null }
            .minByOrNull { it.resolvedPickRank ?: Int.MAX_VALUE }

        if (nextPicker != null) {
            return Result.success(
                state.copy(
                    revision = state.revision + 1,
                    seats = updatedSeats,
                    activePickerSeatId = nextPicker.seatId,
                    lastEventEn = "${picker.name} chose ${colorOption.nameEn}.$swapNoteEn ${nextPicker.name} picks next (#${nextPicker.resolvedPickRank}).",
                    lastEventFa = "${picker.name} رنگ ${colorOption.nameFa} را انتخاب کرد.$swapNoteFa نوبت انتخاب ${nextPicker.name} (#${nextPicker.resolvedPickRank}).",
                ),
            )
        }

        val totalPlayers = updatedSeats.size
        val finalizedSeats = updatedSeats.map { s ->
            val pickRank = s.resolvedPickRank ?: totalPlayers
            s.copy(finalTurnOrder = (totalPlayers - pickRank) + 1)
        }
        val firstPlayer = finalizedSeats.minByOrNull { it.finalTurnOrder ?: Int.MAX_VALUE }
        val lastPlayer = finalizedSeats.maxByOrNull { it.finalTurnOrder ?: Int.MIN_VALUE }

        return Result.success(
            state.copy(
                phase = PreparationPhase.ORDER_REVEAL.name,
                revision = state.revision + 1,
                seats = finalizedSeats,
                activePickerSeatId = null,
                lastEventEn = "${picker.name} chose ${colorOption.nameEn} last.$swapNoteEn ${firstPlayer?.name} starts 1st; ${lastPlayer?.name} plays last!",
                lastEventFa = "${picker.name} آخرین نفر (${colorOption.nameFa}) را انتخاب کرد.$swapNoteFa ${firstPlayer?.name} بازی را شروع می‌کند و ${lastPlayer?.name} نفر آخر است!",
            ),
        )
    }

    fun applyAction(
        state: GamePreparationState,
        action: GamePreparationAction,
        random: Random = Random.Default,
    ): Result<GamePreparationState> = when (action.type) {
        PreparationActionTypes.ROLL_DIE -> {
            if (action.expectedRound != null && action.expectedRound != state.roundNumber) {
                Result.failure(IllegalStateException("Stale roll action for round ${action.expectedRound}."))
            } else {
                rollDie(state, action.seatId, random = random)
            }
        }
        PreparationActionTypes.PICK_COLOR -> {
            val cIdx = action.colorIndex
                ?: return Result.failure(IllegalArgumentException("Missing colorIndex."))
            pickColor(state, action.seatId, cIdx)
        }
        else -> Result.failure(IllegalArgumentException("Unknown preparation action type ${action.type}."))
    }

    fun nextBotAction(
        state: GamePreparationState,
        random: Random = Random.Default,
    ): GamePreparationAction? = when (state.phaseEnum()) {
        PreparationPhase.DICE_ROLL_OFF -> {
            val activeSeatIds = state.activeBrackets.flatMap { it.seatIds }.toSet()
            val bot = state.seats.firstOrNull {
                it.isBot && it.seatId in activeSeatIds && it.currentRoundRoll == null
            } ?: return null
            GamePreparationAction(
                seatId = bot.seatId,
                type = PreparationActionTypes.ROLL_DIE,
                expectedRound = state.roundNumber,
            )
        }
        PreparationPhase.COLOR_DRAFT -> {
            val activeId = state.activePickerSeatId ?: return null
            val bot = state.seatById(activeId)?.takeIf { it.isBot && it.chosenColorIndex == null }
                ?: return null
            val available = state.availableColors()
            // Keep the bot's initial lobby color when still free; otherwise prefer a color not
            // currently held by another waiting commander so fewer colors are displaced, and
            // finally fall back to the first unclaimed palette color deterministically.
            val heldByWaiting = state.seats
                .filter { it.chosenColorIndex == null && it.seatId != bot.seatId }
                .map { it.initialColorIndex }
                .toSet()
            val preferred = available.firstOrNull { it.colorIndex == bot.initialColorIndex }
                ?: available.firstOrNull { it.colorIndex !in heldByWaiting }
                ?: available.firstOrNull()
                ?: return null
            GamePreparationAction(
                seatId = bot.seatId,
                type = PreparationActionTypes.PICK_COLOR,
                colorIndex = preferred.colorIndex,
            )
        }
        PreparationPhase.ORDER_REVEAL -> null
    }

    fun autoAdvanceBots(
        initialState: GamePreparationState,
        random: Random = Random.Default,
    ): GamePreparationState {
        var cur = initialState
        var guard = 0
        while (guard < 64) {
            val botAction = nextBotAction(cur, random) ?: break
            cur = applyAction(cur, botAction, random).getOrElse { break }
            guard++
        }
        return cur
    }

    fun buildFinalOrderedSeats(state: GamePreparationState): List<LobbySeat> {
        require(state.phaseEnum() == PreparationPhase.ORDER_REVEAL) {
            "Preparation must finish ORDER_REVEAL before building final seats."
        }
        return state.seatsInFinalTurnOrder().map { s ->
            LobbySeat(
                id = s.seatId,
                name = s.name,
                colorIndex = s.chosenColorIndex ?: s.initialColorIndex,
                ready = true,
                host = s.host,
                avatarId = s.avatarId,
                isBot = s.isBot,
                botDifficulty = s.botDifficulty,
                onlineUid = s.onlineUid,
            )
        }
    }
}

object GamePreparationCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(GamePreparationState::class.java)
    private val actionAdapter = moshi.adapter(GamePreparationAction::class.java)

    fun encodeState(state: GamePreparationState): String = stateAdapter.toJson(state)
    fun encodeStateForNearby(state: GamePreparationState): String =
        stateAdapter.toJson(state.copy(seats = state.seats.map { it.copy(onlineUid = null) }))
    fun sanitizeStateJsonForNearby(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val decoded = decodeState(raw) ?: return null
        return encodeStateForNearby(decoded)
    }
    fun decodeState(raw: String): GamePreparationState? = runCatching { stateAdapter.fromJson(raw) }.getOrNull()
    fun encodeAction(action: GamePreparationAction): String = actionAdapter.toJson(action)
    fun decodeAction(raw: String): GamePreparationAction? = runCatching { actionAdapter.fromJson(raw) }.getOrNull()
}
