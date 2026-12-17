package com.example.games.wingspan.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.profile.UserPreferencesStore
import com.example.games.wingspan.debug.WingspanDebug
import com.example.games.wingspan.debug.WingspanDebugCategory
import com.example.games.wingspan.debug.WingspanDebugRunner
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.ActionResult
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanMatchState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class WingspanSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorHex: Long,
    val isBot: Boolean,
    val botLevel: Int = 2,
)

data class WingspanUiState(
    val localPlayerName: String = "Naturalist",
    val localAvatarId: Int = 0,
    val expansions: Set<WingspanExpansion> = emptySet(),
    val seats: List<WingspanSeatDraft> = defaultSeats(),
    val matchState: WingspanMatchState? = null,
    val isBotThinking: Boolean = false,
    val lastError: String? = null,
    val lastMessage: String? = null,
    // Debug engine state (debug builds only).
    val debugScenarioId: String? = null,
    val debugAutoplayActive: Boolean = false,
    val debugAutoplaySpeedMs: Long = 90L,
    val debugStepsPlayed: Int = 0,
    val debugRejected: Int = 0,
    val debugLastSummary: String? = null,
) {
    companion object {
        val SEAT_COLORS = listOf(
            0xFF2F7D5B, // forest emerald
            0xFFC17A3A, // amber
            0xFF3D7EA6, // teal blue
            0xFF9C4A63, // berry
            0xFFB08A2E, // gold
        )
        val BOT_NAMES = listOf("Aria", "Bram", "Cora", "Dax", "Elin")

        fun defaultSeats(): List<WingspanSeatDraft> = List(3) { index ->
            WingspanSeatDraft(
                id = "ws_$index",
                name = if (index == 0) "Naturalist" else BOT_NAMES[index - 1],
                avatarId = (index * 6) % 30,
                colorHex = SEAT_COLORS[index % SEAT_COLORS.size],
                isBot = index != 0,
                botLevel = 2,
            )
        }
    }
}

/**
 * Wingspan session coordinator: setup (expansions / seats), local pass-and-play with smart bots,
 * and automatic bot turn pacing.
 */
class WingspanSessionViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = UserPreferencesStore(application)
    private var botJob: Job? = null
    private var debugAutoplayJob: Job? = null

    private val _uiState = MutableStateFlow(WingspanUiState())
    val uiState: StateFlow<WingspanUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val name = runCatching { prefs.displayName.first() }.getOrNull()
            if (!name.isNullOrBlank()) {
                updateLocalNameInternal(name)
            }
        }
    }

    private fun updateLocalNameInternal(name: String) {
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = name) else seat
            }
            state.copy(localPlayerName = name, seats = seats)
        }
    }

    fun syncProfile(name: String, avatarId: Int) {
        _uiState.update { state ->
            if (state.localPlayerName == name && state.localAvatarId == avatarId) return@update state
            if (state.debugScenarioId != null) {
                // Debug scenarios own the seat names/avatars; don't overwrite them mid-playtest.
                return@update state.copy(localPlayerName = name, localAvatarId = avatarId)
            }
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(name = name, avatarId = avatarId) else seat
            }
            state.copy(localPlayerName = name, localAvatarId = avatarId, seats = seats)
        }
    }

    fun toggleExpansion(expansion: WingspanExpansion) {
        _uiState.update { state ->
            val next = state.expansions.toMutableSet()
            if (!next.add(expansion)) next.remove(expansion)
            state.copy(expansions = next, lastError = null)
        }
    }

    fun selectAllExpansions() {
        _uiState.update { it.copy(expansions = WingspanExpansion.entries.toSet()) }
    }

    fun setExpansions(expansions: Set<WingspanExpansion>) {
        _uiState.update { it.copy(expansions = expansions, lastError = null) }
    }

    fun setPlayerCount(count: Int) {
        val safe = count.coerceIn(1, 5)
        _uiState.update { state ->
            val existing = state.seats
            val seats = List(safe) { index ->
                existing.getOrNull(index) ?: WingspanSeatDraft(
                    id = "ws_$index",
                    name = if (index == 0) state.localPlayerName else WingspanUiState.BOT_NAMES[(index - 1) % WingspanUiState.BOT_NAMES.size],
                    avatarId = if (index == 0) state.localAvatarId else (index * 6) % 30,
                    colorHex = WingspanUiState.SEAT_COLORS[index % WingspanUiState.SEAT_COLORS.size],
                    isBot = index != 0,
                    botLevel = 2,
                )
            }.mapIndexed { idx, seat ->
                if (idx == 0) seat.copy(isBot = false, name = state.localPlayerName, avatarId = state.localAvatarId) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun updateSeatName(index: Int, name: String) {
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(name = name.take(18)) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun toggleSeatBot(index: Int) {
        if (index == 0) return
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) {
                    val nextBot = !seat.isBot
                    val fallbackName = "Player ${idx + 1}"
                    val botName = WingspanUiState.BOT_NAMES[(idx - 1) % WingspanUiState.BOT_NAMES.size]
                    seat.copy(
                        isBot = nextBot,
                        name = if (nextBot && seat.name.startsWith("Player ")) botName else if (!nextBot && seat.name == botName) fallbackName else seat.name,
                    )
                } else seat
            }
            state.copy(seats = seats)
        }
    }

    fun cycleSeatBotDifficulty(index: Int) {
        _uiState.update { state ->
            val seats = state.seats.mapIndexed { idx, seat ->
                if (idx == index) seat.copy(botLevel = if (seat.botLevel >= 2) 1 else seat.botLevel + 1) else seat
            }
            state.copy(seats = seats)
        }
    }

    fun startMatch() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        val state = _uiState.value
        val seatConfigs = state.seats.mapIndexed { idx, seat ->
            SeatConfig(
                id = seat.id,
                name = seat.name.ifBlank { "Player ${idx + 1}" },
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                botLevel = seat.botLevel,
            )
        }
        val match = WingspanEngine.createMatch(
            matchId = UUID.randomUUID().toString(),
            seed = System.currentTimeMillis() xor matchIdHash(UUID.randomUUID().toString()),
            expansions = state.expansions,
            seats = seatConfigs,
        )
        _uiState.update {
            it.copy(
                matchState = match,
                isBotThinking = false,
                lastError = null,
                lastMessage = "Expedition started.",
                debugScenarioId = null,
                debugAutoplayActive = false,
                debugStepsPlayed = 0,
                debugRejected = 0,
                debugLastSummary = null,
            )
        }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Match created",
            WingspanDebug.stateSummary(match),
        )
        WingspanDebug.checkInvariants(match, origin = "startMatch")
        scheduleBotTurnsIfNeeded()
    }

    private fun matchIdHash(raw: String): Long = raw.hashCode().toLong() * 2_654_435_761L

    fun performAction(action: WingspanAction) {
        val current = _uiState.value.matchState ?: return
        if (current.phase != GamePhase.PLAYING) return
        if (current.currentPlayer.isBot) return
        if (_uiState.value.debugAutoplayActive) return
        val startedAt = System.nanoTime()
        val result = WingspanEngine.applyAction(current, action)
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
        WingspanDebug.logAction(
            stateBefore = current,
            action = action,
            result = result,
            playerIndex = current.currentPlayerIndex,
            durationMs = elapsedMs,
            source = "human_ui",
        )
        if (!result.ok) {
            _uiState.update { it.copy(lastError = result.error, lastMessage = null) }
            return
        }
        WingspanDebug.checkInvariants(result.state, origin = "human_ui#${current.actionCounter + 1}")
        _uiState.update {
            it.copy(
                matchState = result.state,
                lastError = null,
                lastMessage = result.message.ifBlank { null },
            )
        }
        scheduleBotTurnsIfNeeded()
    }

    fun clearFeedback() {
        _uiState.update { it.copy(lastError = null, lastMessage = null) }
    }

    private fun scheduleBotTurnsIfNeeded() {
        botJob?.cancel()
        if (_uiState.value.debugAutoplayActive) return
        botJob = viewModelScope.launch {
            while (true) {
                val snapshot = _uiState.value.matchState ?: break
                if (snapshot.phase != GamePhase.PLAYING) break
                if (!snapshot.currentPlayer.isBot) break
                if (_uiState.value.debugAutoplayActive) break
                _uiState.update { it.copy(isBotThinking = true) }
                delay(650L)
                if (_uiState.value.debugAutoplayActive) break
                val latest = _uiState.value.matchState ?: break
                if (latest.phase != GamePhase.PLAYING || !latest.currentPlayer.isBot) break
                val action = WingspanBotAi.chooseAction(latest)
                val startedAt = System.nanoTime()
                val result = if (action != null) {
                    WingspanEngine.applyAction(latest, action)
                } else {
                    null
                }
                var chosenAction: WingspanAction? = action
                val resolved = if (result != null && result.ok) {
                    result
                } else {
                    WingspanDebug.reportIssue(
                        code = "BOT_ACTION_REJECTED",
                        message = "${latest.currentPlayer.name} ${action?.let { WingspanDebug.describeAction(it) } ?: "null"} rejected: ${result?.error ?: "no action"}",
                        details = WingspanDebug.stateSummary(latest),
                    )
                    // Guaranteed-safe fallback: gain food, then draw a card.
                    val fallback = WingspanEngine.applyAction(latest, WingspanAction.GainFood())
                    if (fallback.ok) {
                        chosenAction = WingspanAction.GainFood()
                        fallback
                    } else {
                        chosenAction = WingspanAction.DrawCards()
                        WingspanEngine.applyAction(latest, WingspanAction.DrawCards())
                    }
                }
                if (!resolved.ok) {
                    WingspanDebug.reportIssue(
                        code = "BOT_NO_LEGAL_ACTION",
                        message = "Bot turn failed with no legal fallback: ${resolved.error}",
                        details = WingspanDebug.stateSummary(latest),
                    )
                    _uiState.update { it.copy(isBotThinking = false, lastError = resolved.error) }
                    break
                }
                val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000L
                WingspanDebug.logAction(
                    stateBefore = latest,
                    action = chosenAction ?: WingspanAction.GainFood(),
                    result = resolved,
                    playerIndex = latest.currentPlayerIndex,
                    durationMs = elapsedMs,
                    source = "bot_ui",
                )
                WingspanDebug.checkInvariants(resolved.state, origin = "bot_ui#${latest.actionCounter + 1}")
                _uiState.update {
                    it.copy(
                        matchState = resolved.state,
                        lastMessage = resolved.message.ifBlank { it.lastMessage },
                    )
                }
            }
            _uiState.update { it.copy(isBotThinking = false) }
        }
    }

    // -----------------------------------------------------------------------
    // Debug engine (debug builds): scenarios, live step, live autoplay
    // -----------------------------------------------------------------------

    fun loadDebugScenario(id: String): Boolean {
        if (!WingspanDebug.isDebugBuild) return false
        val scenario = WingspanDebugScenarios.build(id) ?: run {
            WingspanDebug.log(WingspanDebugCategory.SCENARIO, "Unknown scenario: $id")
            _uiState.update { it.copy(lastError = "Unknown debug scenario: $id") }
            return false
        }
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        val state = scenario.state
        val scenarioSeats = state.players.mapIndexed { idx, p ->
            WingspanSeatDraft(
                id = "ws_$idx",
                name = p.name,
                avatarId = p.avatarId,
                colorHex = p.colorHex,
                isBot = p.isBot,
                botLevel = p.botLevel,
            )
        }
        _uiState.update {
            it.copy(
                matchState = state,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                debugScenarioId = id,
                debugAutoplayActive = false,
                debugStepsPlayed = 0,
                debugRejected = 0,
                debugLastSummary = null,
                expansions = state.expansions,
                seats = scenarioSeats,
            )
        }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Loaded scenario $id — ${scenario.info.titleEn}",
            WingspanDebug.stateSummary(state),
        )
        WingspanDebug.checkInvariants(state, origin = "scenario:$id")
        return true
    }

    /** Plays a single bot-driven action on the live UI table. */
    fun debugStepOnce(): ActionResult? {
        if (!WingspanDebug.isDebugBuild) return null
        val current = _uiState.value.matchState ?: return null
        if (current.phase != GamePhase.PLAYING) return null
        val result = WingspanDebugRunner.stepOnce(current, source = "debug_step") ?: return null
        _uiState.update {
            it.copy(
                matchState = result.state,
                isBotThinking = false,
                lastError = if (result.ok) null else result.error,
                lastMessage = result.message.ifBlank { null },
                debugStepsPlayed = it.debugStepsPlayed + 1,
                debugRejected = it.debugRejected + if (result.ok) 0 else 1,
            )
        }
        return result
    }

    /**
     * Runs the current table to GAME_OVER with the smart bot AI, updating the live UI state after
     * every single action so round banners, dialogs, logs and the final ceremony all render.
     */
    fun debugAutoPlayToEnd(speedMs: Long = _uiState.value.debugAutoplaySpeedMs) {
        if (!WingspanDebug.isDebugBuild) return
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        val initial = _uiState.value.matchState ?: return
        if (initial.phase != GamePhase.PLAYING) {
            WingspanDebug.log(WingspanDebugCategory.SCENARIO, "Autoplay skipped: match already over")
            return
        }
        val delayMs = speedMs.coerceIn(10L, 2_000L)
        _uiState.update {
            it.copy(
                debugAutoplayActive = true,
                debugAutoplaySpeedMs = delayMs,
                isBotThinking = false,
                lastError = null,
            )
        }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Live autoplay start",
            "speed=${delayMs}ms " + WingspanDebug.stateSummary(initial),
        )
        debugAutoplayJob = viewModelScope.launch {
            var steps = 0
            var rejected = 0
            try {
                while (_uiState.value.debugAutoplayActive) {
                    val latest = _uiState.value.matchState ?: break
                    if (latest.phase != GamePhase.PLAYING) break
                    val result = WingspanDebugRunner.stepOnce(latest, source = "ui_autoplay")
                    if (result == null) {
                        rejected += 1
                        WingspanDebug.reportIssue(
                            code = "AUTOPLAY_STALLED",
                            message = "Autoplay stalled at ${WingspanDebug.stateSummary(latest)}",
                        )
                        break
                    }
                    if (!result.ok) rejected += 1
                    steps += 1
                    _uiState.update {
                        it.copy(
                            matchState = result.state,
                            debugStepsPlayed = it.debugStepsPlayed + 1,
                            debugRejected = it.debugRejected + if (result.ok) 0 else 1,
                            lastMessage = result.message.ifBlank { it.lastMessage },
                            lastError = null,
                        )
                    }
                    delay(delayMs)
                }
            } finally {
                val finalState = _uiState.value.matchState
                val over = finalState?.phase == GamePhase.GAME_OVER
                val summary = if (finalState != null) {
                    "steps=$steps rejected=$rejected phase=${finalState.phase} round=${finalState.round} " +
                        "scores=" + WingspanEngine.scoreMatch(finalState).joinToString { "#${it.rank} ${it.playerName}=${it.total}" } +
                        " issues=${WingspanDebug.issues.value.takeLast(6).joinToString("; ") { "[${it.code}] ${it.message}" }}"
                } else {
                    "steps=$steps rejected=$rejected state=null"
                }
                WingspanDebug.log(
                    WingspanDebugCategory.SCENARIO,
                    if (over) "Live autoplay finished: GAME_OVER" else "Live autoplay stopped",
                    summary,
                )
                _uiState.update {
                    it.copy(
                        debugAutoplayActive = false,
                        isBotThinking = false,
                        debugLastSummary = summary,
                    )
                }
            }
        }
    }

    fun debugStopAutoPlay() {
        if (!WingspanDebug.isDebugBuild) return
        debugAutoplayJob?.cancel()
        debugAutoplayJob = null
        _uiState.update { it.copy(debugAutoplayActive = false) }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Live autoplay stopped by user",
            WingspanDebug.stateSummary(_uiState.value.matchState ?: return),
        )
    }

    fun setDebugAutoplaySpeed(speedMs: Long) {
        _uiState.update { it.copy(debugAutoplaySpeedMs = speedMs.coerceIn(10L, 2_000L)) }
    }

    fun leaveMatch() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        debugAutoplayJob = null
        _uiState.update {
            it.copy(
                matchState = null,
                isBotThinking = false,
                lastError = null,
                lastMessage = null,
                debugAutoplayActive = false,
                debugScenarioId = null,
                debugLastSummary = null,
            )
        }
    }

    override fun onCleared() {
        botJob?.cancel()
        debugAutoplayJob?.cancel()
        super.onCleared()
    }
}
