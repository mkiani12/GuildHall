package com.example.games.wingspan.debug

import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.ActionResult
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanMatchState

data class WingspanDebugSimulationResult(
    val state: WingspanMatchState,
    val steps: Int,
    val rejected: Int,
    val ended: Boolean,
    val rejections: List<String>,
    val issues: List<String> = emptyList(),
)

/**
 * Deterministic bot-driven step/runner for debug autoplay and automated full-game playthroughs.
 * Every step is applied through the same public [WingspanEngine.applyAction] pipeline the live UI
 * uses, with rejection fallbacks, invariant checks and debug logging.
 */
object WingspanDebugRunner {

    /**
     * Plays one action for the current player (human or bot seat) using the smart bot AI.
     * Returns the applied result, or null when the match is already over.
     */
    fun stepOnce(
        state: WingspanMatchState,
        source: String = "debug",
    ): ActionResult? {
        if (state.phase != GamePhase.PLAYING) return null
        val actorIndex = state.currentPlayerIndex
        val actor = state.players.getOrNull(actorIndex)
        val action = WingspanBotAi.chooseAction(state)
        val t0 = System.nanoTime()
        var chosenAction: WingspanAction? = action
        var result: ActionResult? = if (action != null) {
            WingspanEngine.applyAction(state, action)
        } else {
            null
        }
        if (result == null || !result.ok) {
            val reason = result?.error ?: "Bot returned no action"
            WingspanDebug.reportIssue(
                code = "ACTION_REJECTED",
                message = "${actor?.name ?: "?"} ${action?.let { WingspanDebug.describeAction(it) } ?: "null action"} rejected: $reason",
                details = WingspanDebug.stateSummary(state),
            )
            // Fallbacks in order of guaranteed legality.
            val fallbacks = listOf(
                WingspanAction.GainFood(),
                WingspanAction.DrawCards(),
                WingspanAction.LayEggs(),
            )
            for (fallback in fallbacks) {
                val res = WingspanEngine.applyAction(state, fallback)
                if (res.ok) {
                    chosenAction = fallback
                    result = res
                    break
                }
            }
        }
        if (result == null || !result.ok) {
            val error = result?.error ?: "No legal fallback action"
            WingspanDebug.reportIssue(
                code = "NO_LEGAL_ACTION",
                message = "No legal action available for ${actor?.name ?: "?"}: $error",
                details = WingspanDebug.stateSummary(state),
            )
            return null
        }
        val durationMs = (System.nanoTime() - t0) / 1_000_000L
        WingspanDebug.logAction(
            stateBefore = state,
            action = chosenAction ?: WingspanAction.GainFood(),
            result = result,
            playerIndex = actorIndex,
            durationMs = durationMs,
            source = source,
        )
        if (durationMs > 120L) {
            WingspanDebug.log(
                WingspanDebugCategory.PERF,
                "Slow action apply ${durationMs}ms",
                WingspanDebug.describeAction(chosenAction ?: WingspanAction.GainFood()),
            )
        }
        WingspanDebug.checkInvariants(result.state, origin = "$source#${state.actionCounter + 1}")
        return result
    }

    /** Runs a full game in memory with the bot AI driving every seat (no UI pacing). */
    fun simulateToEnd(
        initial: WingspanMatchState,
        maxSteps: Int = 4_000,
        source: String = "offline_sim",
    ): WingspanDebugSimulationResult {
        var current = initial
        var steps = 0
        var rejected = 0
        val rejections = mutableListOf<String>()
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Offline autoplay start",
            WingspanDebug.stateSummary(initial),
        )
        val issuesBefore = WingspanDebug.issues.value.size
        while (current.phase == GamePhase.PLAYING && steps < maxSteps) {
            val res = stepOnce(current, source = source)
            if (res == null) {
                rejected += 1
                rejections += "#$steps no legal action"
                break
            }
            if (!res.ok) {
                rejected += 1
                rejections += "#$steps ${res.error}"
            }
            current = res.state
            steps += 1
        }
        val allIssues = WingspanDebug.issues.value.drop(issuesBefore).map { "[${it.code}] ${it.message}" }
        WingspanDebug.log(
            WingspanDebugCategory.SCENARIO,
            "Offline autoplay finish: ${current.phase}",
            "steps=$steps rejected=$rejected round=${current.round} " +
                WingspanEngine.scoreMatch(current).joinToString { "#${it.rank} ${it.playerName}=${it.total}" } +
                if (allIssues.isNotEmpty()) " issues=${allIssues.takeLast(5)}" else "",
        )
        return WingspanDebugSimulationResult(
            state = current,
            steps = steps,
            rejected = rejected,
            ended = current.phase == GamePhase.GAME_OVER,
            rejections = rejections,
            issues = allIssues,
        )
    }
}
