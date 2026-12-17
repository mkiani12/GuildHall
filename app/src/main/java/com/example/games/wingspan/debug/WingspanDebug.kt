package com.example.games.wingspan.debug

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.ActionResult
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Subsystems that can be filtered independently in the Wingspan debug panel. */
enum class WingspanDebugCategory(val label: String) {
    ENGINE("Engine"),
    ACTION("Actions"),
    ROUND("Rounds"),
    SCORING("Scoring"),
    BOT("Bot AI"),
    DICE("Dice"),
    UI("UI events"),
    SCENARIO("Scenarios"),
    NAV("Navigation"),
    INVARIANT("Invariants"),
    PERF("Performance"),
}

data class WingspanDebugEntry(
    val seq: Long,
    val elapsedMs: Long,
    val timestamp: String,
    val category: WingspanDebugCategory,
    val message: String,
    val details: String = "",
)

data class WingspanDebugIssue(
    val seq: Long,
    val code: String,
    val message: String,
    val details: String = "",
    val timestamp: String = "",
)

/**
 * In-memory per-subsystem debug logger and invariant watchdog for Wingspan.
 * Mirrors Dead of Winter's DowDebug contract: category toggles, ring buffer, issue collection,
 * clipboard/file export and a debug-build guarded [log] entry point.
 */
object WingspanDebug {
    private const val TAG = "WingspanDebug"
    private const val MAX_ENTRIES = 2_000
    private const val MAX_ISSUES = 250
    private val startedAtNanos = System.nanoTime()
    private val clockFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val lock = Any()
    private val entries = ArrayDeque<WingspanDebugEntry>()
    private var nextSeq = 0L

    val isDebugBuild: Boolean get() = BuildConfig.DEBUG

    private val _enabled = MutableStateFlow(BuildConfig.DEBUG)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _categoryStates = MutableStateFlow(WingspanDebugCategory.entries.associateWith { true })
    val categoryStates: StateFlow<Map<WingspanDebugCategory, Boolean>> = _categoryStates.asStateFlow()

    private val _verboseState = MutableStateFlow(false)
    val verboseState: StateFlow<Boolean> = _verboseState.asStateFlow()

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private val _panelTabRequest = MutableStateFlow<String?>(null)
    val panelTabRequest: StateFlow<String?> = _panelTabRequest.asStateFlow()

    private val _issues = MutableStateFlow<List<WingspanDebugIssue>>(emptyList())
    val issues: StateFlow<List<WingspanDebugIssue>> = _issues.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        runCatching { Log.i(TAG, "debug logging ${if (enabled) "enabled" else "disabled"}") }
    }

    fun isEnabled(): Boolean = _enabled.value && isDebugBuild

    fun setCategoryEnabled(category: WingspanDebugCategory, enabled: Boolean) {
        _categoryStates.value = _categoryStates.value + (category to enabled)
    }

    fun setAllCategories(enabled: Boolean) {
        _categoryStates.value = WingspanDebugCategory.entries.associateWith { enabled }
    }

    fun setVerboseStateSnapshots(enabled: Boolean) {
        _verboseState.value = enabled
    }

    fun log(category: WingspanDebugCategory, message: String, details: String = "") {
        if (!isEnabled() || _categoryStates.value[category] == false) return
        val nowNanos = System.nanoTime()
        val entry: WingspanDebugEntry
        synchronized(lock) {
            val seq = ++nextSeq
            entry = WingspanDebugEntry(
                seq = seq,
                elapsedMs = (nowNanos - startedAtNanos) / 1_000_000L,
                timestamp = clockFormat.format(Date()),
                category = category,
                message = message,
                details = details,
            )
            if (entries.size >= MAX_ENTRIES) entries.removeFirst()
            entries.addLast(entry)
            _version.value = seq
        }
        if (isDebugBuild) {
            val line = "[${category.label}] $message" + if (details.isNotBlank()) " | ${details.replace("\n", " || ")}" else ""
            runCatching { Log.d(TAG, line.take(3_800)) }
        }
    }

    fun logUi(event: String, details: String = "") {
        log(WingspanDebugCategory.UI, event, details)
    }

    fun reportIssue(code: String, message: String, details: String = "") {
        val issue = WingspanDebugIssue(
            seq = 0L,
            code = code,
            message = message,
            details = details,
            timestamp = clockFormat.format(Date()),
        )
        synchronized(lock) {
            val existing = _issues.value
            if (existing.any { it.code == code && it.message == message }) return
            val seq = (existing.lastOrNull()?.seq ?: 0L) + 1L
            _issues.value = (existing + issue.copy(seq = seq)).takeLast(MAX_ISSUES)
        }
        log(WingspanDebugCategory.INVARIANT, "ISSUE[$code] $message", details)
        if (isDebugBuild) {
            runCatching { Log.w(TAG, "ISSUE[$code] $message ${details.take(800)}") }
        }
    }

    fun describeAction(action: WingspanAction): String = when (action) {
        is WingspanAction.PlayBird -> "PlayBird(${action.cardId} → ${action.habitat.name})"
        is WingspanAction.GainFood -> "GainFood(dice=${action.dieIndices}, discard=${action.discardCardId ?: "-"})"
        is WingspanAction.LayEggs -> "LayEggs(alloc=${action.allocations}, extra=${action.payFoodForExtra})"
        is WingspanAction.DrawCards -> "DrawCards(tray=${action.trayCardIds}, discardEgg=${action.discardEggForExtra})"
    }

    fun logAction(
        stateBefore: WingspanMatchState,
        action: WingspanAction,
        result: ActionResult,
        playerIndex: Int,
        durationMs: Long = 0L,
        source: String = "ui",
    ) {
        if (!isEnabled()) return
        val actor = stateBefore.players.getOrNull(playerIndex)?.name ?: "?"
        val status = if (result.ok) "ACCEPTED" else "REJECTED"
        val details = buildString {
            append("source=$source actor=$actor($playerIndex) action=${describeAction(action)}")
            if (durationMs > 0) append(" took=${durationMs}ms")
            if (!result.ok) append("\nerror=${result.error}")
            if (result.ok) {
                if (result.message.isNotBlank()) append("\nresult=${result.message}")
                val after = result.state
                if (after.round != stateBefore.round) {
                    val rr = after.roundGoalResults.lastOrNull()
                    append("\nroundEnded: ${stateBefore.round} → ${after.round} goal=")
                    append(rr?.goal?.type ?: "?")
                    append(" counts=${rr?.countsByPlayer} points=${rr?.pointsByPlayer}")
                }
                if (after.phase == GamePhase.GAME_OVER && stateBefore.phase != GamePhase.GAME_OVER) {
                    val scores = WingspanEngine.scoreMatch(after)
                    append("\nGAME_OVER standings=")
                    append(scores.joinToString { "#${it.rank} ${it.playerName}=${it.total}" })
                    append(" breakdown=")
                    append(
                        scores.joinToString("; ") {
                            "${it.playerName}:birds=${it.birdPoints},eggs=${it.eggPoints},cached=${it.cachedFoodPoints}," +
                                "tucked=${it.tuckedPoints},bonus=${it.bonusPoints},goals=${it.roundGoalPoints}," +
                                "nectar=${it.nectarPoints},duet=${it.duetBonus},powers=${it.extraPoints},food=${it.unusedFood}"
                        }
                    )
                }
                append("\nstate: ").append(stateSummary(after))
                if (_verboseState.value) append("\n").append(stateDetails(after))
            }
        }
        val headline = "$status ${describeAction(action)} — $actor" +
            (result.error?.takeIf { !result.ok }?.let { " — $it" } ?: "")
        log(WingspanDebugCategory.ACTION, headline, details)
        if (result.ok) {
            val after = result.state
            if (after.round != stateBefore.round) {
                log(
                    WingspanDebugCategory.ROUND,
                    "Round ${stateBefore.round} → ${after.round} (${after.phase})",
                    "goalResults=${after.roundGoalResults.joinToString { "R${it.round}:${it.goal.type}/${it.goal.mode} ${it.pointsByPlayer}" }}",
                )
            }
            if (after.phase == GamePhase.GAME_OVER && stateBefore.phase != GamePhase.GAME_OVER) {
                log(
                    WingspanDebugCategory.SCORING,
                    "Final standings",
                    WingspanEngine.scoreMatch(after).joinToString(" | ") {
                        "#${it.rank} ${it.playerName} ${it.total} VP (birds ${it.birdPoints}, eggs ${it.eggPoints}, cached ${it.cachedFoodPoints}, tucked ${it.tuckedPoints}, bonus ${it.bonusPoints}, goals ${it.roundGoalPoints}, nectar ${it.nectarPoints}, duet ${it.duetBonus}, powers ${it.extraPoints}, unusedFood ${it.unusedFood})"
                    },
                )
            }
        }
    }

    fun stateSummary(state: WingspanMatchState): String = buildString {
        append("match=${state.matchId.take(12)} round=${state.round}/4 phase=${state.phase} ")
        append("current=${state.currentPlayer.name}[${state.currentPlayerIndex}], ")
        append("action#=${state.actionCounter} goal=${state.currentRoundGoal.type}/${state.currentRoundGoal.mode} ")
        append("deck=${state.deck.size} tray=${state.tray.size}/${state.traySize} discard=${state.discard.size} ")
        append("feeder=${state.feeder.joinToString(",") { it.name.take(4) }} ")
        append("exp=${state.expansions.joinToString(",") { it.name.take(4) }.ifEmpty { "BASE" }}")
    }

    fun stateDetails(state: WingspanMatchState): String = buildString {
        appendLine(stateSummary(state))
        state.players.forEachIndexed { idx, p ->
            appendLine(
                "P$idx ${p.name}${if (p.isBot) "(BOT)" else ""} turns=${p.turnsTakenThisRound}/${state.turnsPerPlayerThisRound} " +
                    "food=${p.food.filterValues { it > 0 }} hand=${p.hand} " +
                    "bonus=${p.bonusCard?.id ?: "-"} roundGoalPts=${p.roundGoalPoints} extraVp=${p.tuckedExtraPoints} " +
                    "nectar=${p.nectarSpent}"
            )
            Habitat.entries.forEach { h ->
                val row = p.row(h).joinToString(" ") { pb ->
                    val card = WingspanCatalog.birdsById[pb.cardId]
                    "${pb.cardId}[e${pb.eggs}/${card?.eggLimit ?: "?"},c${pb.cachedFood},t${pb.tuckedCards}]"
                }
                appendLine("  ${h.name}: $row")
            }
        }
        appendLine("roundGoals=${state.roundGoals.mapIndexed { i, g -> "R${i + 1}:${g.type}/${g.mode}" }}")
        appendLine("roundResults=${state.roundGoalResults.joinToString { "R${it.round} ${it.goal.type} ${it.pointsByPlayer}" }}")
        append("scores=").append(
            WingspanEngine.scoreMatch(state).joinToString(" | ") {
                "#${it.rank} ${it.playerName}=${it.total}(birds=${it.birdPoints},eggs=${it.eggPoints},cached=${it.cachedFoodPoints},tucked=${it.tuckedPoints},bonus=${it.bonusPoints},goals=${it.roundGoalPoints},nectar=${it.nectarPoints},duet=${it.duetBonus},extra=${it.extraPoints},food=${it.unusedFood})"
            }
        )
    }

    /**
     * Validates every rule-state invariant the UI depends on. Returns the list of newly found
     * violations (also recorded via [reportIssue]).
     */
    fun checkInvariants(state: WingspanMatchState, origin: String): List<String> {
        val violations = mutableListOf<String>()
        fun flag(code: String, message: String, details: String = "") {
            violations += "$code: $message"
            reportIssue(code, message, "origin=$origin $details")
        }
        val catalog = WingspanCatalog.birdsById
        if (state.players.isEmpty() || state.players.size > 5) {
            flag("PLAYER_COUNT", "Player count out of range: ${state.players.size}")
        }
        if (state.round !in 1..WingspanRules.ROUNDS) {
            flag("ROUND_RANGE", "Round out of range: ${state.round}")
        }
        if (state.currentPlayerIndex !in state.players.indices) {
            flag("CURRENT_PLAYER", "currentPlayerIndex out of range: ${state.currentPlayerIndex}")
        }
        if (state.roundGoals.size != WingspanRules.ROUNDS) {
            flag("ROUND_GOALS", "Expected 4 round goals, got ${state.roundGoals.size}")
        }
        if (state.tray.size > state.traySize) {
            flag("TRAY_SIZE", "Tray ${state.tray.size} exceeds traySize ${state.traySize}")
        }
        if (state.feeder.isEmpty() || state.feeder.size > 5) {
            flag("FEEDER_SIZE", "Feeder size invalid: ${state.feeder.size}")
        }
        if (!state.nectarEnabled && state.feeder.any { it == FoodType.NECTAR }) {
            flag("FEEDER_NECTAR", "Nectar die in feeder while nectar is disabled")
        }
        val allCardIds = (state.deck + state.tray + state.discard + state.players.flatMap { it.hand }).filter { it !in catalog }
        if (allCardIds.isNotEmpty()) {
            flag("UNKNOWN_CARD", "Unknown card ids in decks/hands: ${allCardIds.distinct()}")
        }
        state.players.forEach { p ->
            val badFood = p.food.filterValues { it < 0 }
            if (badFood.isNotEmpty()) flag("NEGATIVE_FOOD", "${p.name} has negative food $badFood")
            val unknownHand = p.hand.filter { it !in catalog }
            if (unknownHand.isNotEmpty()) flag("UNKNOWN_HAND", "${p.name} hand has unknown cards $unknownHand")
            if (p.bonusCard == null) flag("NO_BONUS", "${p.name} has no bonus card")
            val seenIds = mutableSetOf<String>()
            Habitat.entries.forEach { h ->
                val row = p.row(h)
                if (row.size > WingspanRules.MAX_BIRDS_PER_HABITAT) {
                    flag("ROW_OVERFLOW", "${p.name} ${h.name} has ${row.size} birds")
                }
                row.forEach { pb ->
                    if (!seenIds.add(pb.id)) flag("DUP_PLACED_ID", "${p.name} duplicate placed bird id ${pb.id}")
                    val card = catalog[pb.cardId]
                    if (card == null) {
                        flag("UNKNOWN_PLACED", "${p.name} placed unknown card ${pb.cardId}")
                    } else {
                        if (h !in card.habitats) {
                            flag("WRONG_HABITAT", "${p.name} ${card.nameEn} placed in ${h.name} but habitats=${card.habitats}")
                        }
                        if (pb.eggs < 0 || pb.eggs > card.eggLimit) {
                            flag("EGG_LIMIT", "${p.name} ${card.nameEn} has ${pb.eggs}/${card.eggLimit} eggs")
                        }
                    }
                    if (pb.cachedFood < 0) flag("NEGATIVE_CACHED", "${p.name} ${pb.cardId} cached=${pb.cachedFood}")
                    if (pb.tuckedCards < 0) flag("NEGATIVE_TUCKED", "${p.name} ${pb.cardId} tucked=${pb.tuckedCards}")
                }
            }
            if (p.roundGoalPoints < 0) flag("NEGATIVE_GOAL_PTS", "${p.name} roundGoalPoints=${p.roundGoalPoints}")
            if (p.turnsTakenThisRound < 0) flag("NEGATIVE_TURNS", "${p.name} turnsTaken=${p.turnsTakenThisRound}")
        }
        return violations
    }

    fun snapshot(): List<WingspanDebugEntry> = synchronized(lock) { entries.toList() }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            _version.value++
        }
        _issues.value = emptyList()
    }

    fun requestPanel(tab: String = "STATE") {
        _panelTabRequest.value = tab
    }

    fun clearPanelRequest() {
        _panelTabRequest.value = null
    }

    fun resetForTests() {
        clear()
        _enabled.value = isDebugBuild
        _categoryStates.value = WingspanDebugCategory.entries.associateWith { true }
        _verboseState.value = false
        _panelTabRequest.value = null
    }

    fun exportText(): String = buildString {
        appendLine("=== Wingspan Debug Log ===")
        appendLine("exported=${clockFormat.format(Date())} entries=${snapshot().size} issues=${_issues.value.size}")
        snapshot().forEach { e ->
            append("[+${e.elapsedMs}ms][${e.category.label}] ${e.message}")
            if (e.details.isNotBlank()) append(" :: ${e.details.replace("\n", " | ")}")
            appendLine()
        }
        if (_issues.value.isNotEmpty()) {
            appendLine("=== ISSUES ===")
            _issues.value.forEach { i -> appendLine("#${i.seq} [${i.code}] ${i.message} :: ${i.details}") }
        }
    }

    fun writeExportFile(context: Context): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "wingspan_debug").apply { mkdirs() }
        val file = File(dir, "wingspan_debug_${System.currentTimeMillis()}.log")
        file.writeText(exportText())
        return file
    }
}
