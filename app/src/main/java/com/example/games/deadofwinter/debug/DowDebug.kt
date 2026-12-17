package com.example.games.deadofwinter.debug

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionOutcome
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Subsystems that can be logged independently from the in-app Debug Mode panel. */
enum class DowDebugCategory(val label: String) {
    ENGINE("Engine"),
    ACTION("Actions"),
    ABILITY("Abilities"),
    ITEM("Items"),
    CRISIS("Crisis"),
    CROSSROADS("Crossroads"),
    BOT("Bot AI"),
    DICE("Dice / Exposure"),
    STATE("State snapshots"),
    UI("UI events"),
    STORY("Story popups"),
    EXPOSURE("Exposure overlay"),
    SCENARIO("Scenarios"),
    NAV("Navigation"),
    PERF("Performance"),
}

data class DowDebugEntry(
    val seq: Long,
    val elapsedMs: Long,
    val timestamp: String,
    val category: DowDebugCategory,
    val message: String,
    val details: String = "",
)

/**
 * In-memory, per-subsystem debug logger for Dead of Winter.
 *
 * Available in debug builds (and in unit tests). Every subsystem writes through [log]; each
 * [DowDebugCategory] can be toggled independently from the in-app debug panel, and the ring
 * buffer can be exported to clipboard or a file for bug reports.
 */
object DowDebug {
    private const val TAG = "DowDebug"
    private const val MAX_ENTRIES = 1_500
    private val startedAtNanos = System.nanoTime()
    private val clockFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val lock = Any()
    private val entries = ArrayDeque<DowDebugEntry>()
    private var nextSeq = 0L

    val isDebugBuild: Boolean get() = BuildConfig.DEBUG

    private val _enabled = MutableStateFlow(BuildConfig.DEBUG)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _categoryStates = MutableStateFlow(DowDebugCategory.entries.associateWith { true })
    val categoryStates: StateFlow<Map<DowDebugCategory, Boolean>> = _categoryStates.asStateFlow()

    private val _verboseState = MutableStateFlow(false)
    val verboseState: StateFlow<Boolean> = _verboseState.asStateFlow()

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private val _panelTabRequest = MutableStateFlow<String?>(null)
    val panelTabRequest: StateFlow<String?> = _panelTabRequest.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        runCatching { Log.i(TAG, "debug logging ${if (enabled) "enabled" else "disabled"}") }
    }

    fun isEnabled(): Boolean = _enabled.value && isDebugBuild

    fun isCategoryEnabled(category: DowDebugCategory): Boolean =
        _categoryStates.value[category] ?: true

    fun setCategoryEnabled(category: DowDebugCategory, enabled: Boolean) {
        _categoryStates.value = _categoryStates.value + (category to enabled)
    }

    fun setAllCategories(enabled: Boolean) {
        _categoryStates.value = DowDebugCategory.entries.associateWith { enabled }
    }

    fun setVerboseStateSnapshots(enabled: Boolean) {
        _verboseState.value = enabled
    }

    fun log(
        category: DowDebugCategory,
        message: String,
        details: String = "",
    ) {
        if (!isEnabled() || !isCategoryEnabled(category)) return
        val nowNanos = System.nanoTime()
        val entry: DowDebugEntry
        synchronized(lock) {
            val seq = ++nextSeq
            entry = DowDebugEntry(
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
            val line = "[${category.label}] $message" + if (details.isNotBlank()) " | $details" else ""
            // android.util.Log is a stub in plain JVM unit tests; never let logging break the game.
            runCatching { Log.d(TAG, line.take(3_500)) }
        }
    }

    fun logAction(
        stateBefore: DowGameState,
        action: DowAction,
        outcome: DowActionOutcome,
        durationMs: Long = 0L,
    ) {
        if (!isEnabled()) return
        if (action.actionType == DowActionTypes.HEARTBEAT) return
        val specialized = categoryForAction(action.actionType)
        val accepted = if (outcome.accepted) "ACCEPTED" else "REJECTED"
        val actor = stateBefore.playerById(action.senderId)?.name ?: action.senderId
        val actionDetails = buildString {
            append("type=${action.actionType}")
            append(" actor=$actor(${action.senderId})")
            action.survivorId?.let { append(" survivor=$it") }
            action.targetPlayerId?.let { append(" targetPlayer=$it") }
            action.targetSurvivorId?.let { append(" targetSurvivor=$it") }
            action.locationId?.let { append(" location=$it") }
            action.destinationId?.let { append(" destination=$it") }
            action.itemId?.let { append(" item=$it") }
            if (action.cardIds.isNotEmpty()) append(" cards=${action.cardIds}")
            if (action.dieIndex >= 0) append(" dieIndex=${action.dieIndex}")
            if (action.dieIndices.isNotEmpty()) append(" dieIndices=${action.dieIndices}")
            action.noise.takeIf { it != 0 }?.let { append(" noise=$it") }
            action.amount.takeIf { it != 0 }?.let { append(" amount=$it") }
            action.optionIndex.takeIf { it >= 0 }?.let { append(" option=$it") }
            if (action.voteYes) append(" vote=YES")
            if (action.entranceIndex >= 0) append(" entrance=${action.entranceIndex}")
            if (action.biteChoice != null) append(" bite=${action.biteChoice}")
            if (action.exileReason != null) append(" exileReason=${action.exileReason}")
            if (durationMs > 0) append(" took=${durationMs}ms")
        }
        val details = buildString {
            append(actionDetails)
            if (!outcome.accepted) {
                append("\nerror=${outcome.errorMessage}")
            } else {
                outcome.errorMessage?.let { append("\nerror=$it") }
                if (outcome.rolls.isNotEmpty()) {
                    append("\nrolls=")
                    append(outcome.rolls.joinToString("; ") { roll ->
                        "${roll.label}:${roll.values.joinToString(",")}/${roll.face ?: "-"}"
                    })
                }
                if (outcome.searchCards.isNotEmpty()) append("\nsearchCards=${outcome.searchCards}")
                if (outcome.triggeredCrossroadsId != null) append("\ncrossroads=${outcome.triggeredCrossroadsId}")
                if (outcome.gameEnded) append("\ngameEnded=true type=${outcome.state.victoryType} winners=${outcome.state.winnerIds}")
                val logs = outcome.newLogEntries.ifEmpty { outcome.state.log.takeLast(1) }
                logs.lastOrNull()?.let { append("\nlog=${it.summary}") }
                append(
                    "\nstate=round:${outcome.state.round} phase:${outcome.state.phase} " +
                        "morale:${outcome.state.colony.morale} food:${outcome.state.colony.food} " +
                        "waste:${outcome.state.colony.waste.size} zombies:${totalZombies(outcome.state)} " +
                        "rev:${outcome.state.revision}",
                )
                if (_verboseState.value) {
                    append("\nstateJson=${DowStateCodec.stateToJson(outcome.state)}")
                }
            }
        }
        val headline = "$accepted ${action.actionType} — $actor" +
            (outcome.errorMessage?.takeIf { !outcome.accepted }?.let { " — $it" } ?: "")
        log(DowDebugCategory.ACTION, headline, details)
        if (specialized != DowDebugCategory.ACTION) {
            log(specialized, headline, details)
        }
        if (_verboseState.value && outcome.accepted) {
            log(
                DowDebugCategory.STATE,
                "After ${action.actionType} (rev ${outcome.state.revision})",
                DowStateCodec.stateToJson(outcome.state),
            )
        }
    }

    fun categoryForAction(actionType: String): DowDebugCategory = when (actionType) {
        DowActionTypes.USE_ABILITY -> DowDebugCategory.ABILITY
        DowActionTypes.PLAY_ITEM,
        DowActionTypes.SPEND_FOOD,
        DowActionTypes.HAND_OFF,
        DowActionTypes.REQUEST_CARD,
        DowActionTypes.RESPOND_CARD_REQUEST,
        DowActionTypes.DRAW_SCAVENGER_GEAR,
        DowActionTypes.RESOLVE_SCAVENGER_GEAR,
        -> DowDebugCategory.ITEM
        DowActionTypes.ADD_TO_CRISIS,
        DowActionTypes.RESOLVE_COLONY_PHASE,
        DowActionTypes.DRAW_PANIC_CARD,
        DowActionTypes.RESOLVE_PANIC,
        -> DowDebugCategory.CRISIS
        DowActionTypes.RESOLVE_CROSSROADS -> DowDebugCategory.CROSSROADS
        DowActionTypes.ATTACK_ZOMBIE,
        DowActionTypes.ATTACK_SURVIVOR,
        DowActionTypes.ATTACK_BANDIT,
        DowActionTypes.CHOOSE_BITE_SPREAD,
        DowActionTypes.DRAW_PANIC_CARD,
        DowActionTypes.DRAW_SCAVENGER_GEAR,
        -> DowDebugCategory.DICE
        else -> DowDebugCategory.ACTION
    }

    private fun totalZombies(state: DowGameState): Int =
        state.colony.entranceZombies.sum() +
            state.locations.values.sumOf { it.zombies + it.specialZombies + it.bandits } +
            (state.raxxon?.specialZombies ?: 0)

    fun snapshot(): List<DowDebugEntry> = synchronized(lock) { entries.toList() }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            _version.value++
        }
    }

    fun requestPanel(tab: String = "STATE") {
        _panelTabRequest.value = tab
    }

    fun clearPanelRequest() {
        _panelTabRequest.value = null
    }

    /** Restores deterministic defaults between debug instrumentation tests. */
    fun resetForTests() {
        clear()
        _enabled.value = isDebugBuild
        _categoryStates.value = DowDebugCategory.entries.associateWith { true }
        _verboseState.value = false
        _panelTabRequest.value = null
    }

    fun exportText(): String = buildString {
        appendLine("=== Dead of Winter Debug Log ===")
        appendLine("exported=${clockFormat.format(Date())} entries=${snapshot().size}")
        snapshot().forEach { e ->
            append("[+${e.elapsedMs}ms][${e.category.label}] ${e.message}")
            if (e.details.isNotBlank()) append(" :: ${e.details.replace("\n", " | ")}")
            appendLine()
        }
    }

    fun writeExportFile(context: Context): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "dow_debug").apply { mkdirs() }
        val file = File(dir, "dow_debug_${System.currentTimeMillis()}.log")
        file.writeText(exportText())
        return file
    }
}
