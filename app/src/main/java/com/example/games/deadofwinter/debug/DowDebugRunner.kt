package com.example.games.deadofwinter.debug

import com.example.games.deadofwinter.engine.DowBotAi
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import kotlin.random.Random

data class DowDebugSimulationResult(
    val state: DowGameState,
    val steps: Int,
    val rejected: Int,
    val ended: Boolean,
    val rejections: List<String>,
)

/** Deterministic bot-driven full-game runner for debug mode and automated playthrough tests. */
object DowDebugRunner {
    fun simulateToEnd(
        initial: DowGameState,
        seed: Long = 12_345L,
        maxSteps: Int = 2_600,
    ): DowDebugSimulationResult {
        val originalBots = initial.players.associate { it.id to it.isBot }
        // Let the AI drive every seat for the simulation; restore human/bot flags on the result.
        var current = initial.copy(players = initial.players.map { it.copy(isBot = true) })
        var steps = 0
        var rejected = 0
        val rejections = mutableListOf<String>()
        DowDebug.log(
            DowDebugCategory.SCENARIO,
            "Autoplay start: ${current.sessionId}",
            "scenario=${current.mainObjectiveId} round=${current.round}/${current.maxRounds} players=${current.players.size}",
        )
        while (!current.isOver() && steps < maxSteps) {
            val action = DowBotAi.chooseNextAction(current, Random(seed + steps * 31L))
            if (action == null) {
                rejections += "#$steps no AI action for ${current.phase} active=${current.activePlayer()?.id}"
                rejected++
                val fallback = fallbackAction(current)
                if (fallback == null) break
                val outcome = DowEngine.applyAction(current, fallback, Random(seed + steps * 131L + 7))
                if (outcome.accepted) current = outcome.state else break
                steps++
                continue
            }
            val outcome = DowEngine.applyAction(current, action, Random(seed + steps * 97L + 13))
            if (outcome.accepted) {
                current = outcome.state
            } else {
                rejected++
                rejections += "#$steps ${action.actionType} by ${action.senderId}: ${outcome.errorMessage}"
                val fallback = fallbackAction(current)
                if (fallback == null) break
                val fallbackOutcome = DowEngine.applyAction(current, fallback, Random(seed + steps * 131L + 17))
                if (fallbackOutcome.accepted) {
                    current = fallbackOutcome.state
                } else {
                    rejections += "#$steps fallback failed: ${fallbackOutcome.errorMessage}"
                    break
                }
            }
            steps++
        }
        val restored = current.copy(
            players = current.players.map { p -> p.copy(isBot = originalBots[p.id] ?: p.isBot) },
        )
        DowDebug.log(
            DowDebugCategory.SCENARIO,
            "Autoplay finish: ${if (restored.isOver()) restored.victoryType else "STEP_CAP"}",
            "steps=$steps rejected=$rejected round=${restored.round}/${restored.maxRounds} " +
                "morale=${restored.colony.morale} winners=${restored.winnerIds} " +
                (rejections.takeLast(3).joinToString(" | ").takeIf { it.isNotBlank() } ?: ""),
        )
        return DowDebugSimulationResult(
            state = restored,
            steps = steps,
            rejected = rejected,
            ended = restored.isOver(),
            rejections = rejections,
        )
    }

    private fun fallbackAction(state: DowGameState): DowAction? {
        val active = state.activePlayer() ?: return null
        state.pendingExile?.waitingFor?.firstOrNull()?.let { voter ->
            return DowAction(senderId = voter, actionType = DowActionTypes.CAST_EXILE_VOTE, voteYes = false)
        }
        state.pendingBite?.let { pending ->
            return DowAction(
                senderId = pending.waitingForPlayerId ?: pending.targetPlayerId,
                actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
                biteChoice = "KILL",
            )
        }
        state.activeCrossroads?.let { activeCard ->
            return DowAction(
                senderId = activeCard.playerId,
                actionType = DowActionTypes.RESOLVE_CROSSROADS,
                optionIndex = 0,
                survivorId = state.playerById(activeCard.playerId)?.livingSurvivors()?.firstOrNull()?.instanceId,
            )
        }
        state.pendingSearch?.let { pending ->
            return DowAction(senderId = pending.playerId, actionType = DowActionTypes.RESOLVE_SEARCH, keepIndex = 0)
        }
        state.pendingScavenge?.let { pending ->
            return DowAction(senderId = pending.playerId, actionType = DowActionTypes.RESOLVE_SCAVENGER_GEAR, keepIndex = 0)
        }
        state.activePanic?.let { panic ->
            return if (!panic.drawn) {
                DowAction(senderId = panic.triggeredByPlayerId.ifBlank { active.id }, actionType = DowActionTypes.DRAW_PANIC_CARD)
            } else {
                DowAction(senderId = panic.triggeredByPlayerId.ifBlank { active.id }, actionType = DowActionTypes.RESOLVE_PANIC, optionIndex = 0)
            }
        }
        return when (state.phaseEnum()) {
            DowPhase.COLONY_PHASE -> DowAction(
                senderId = state.firstPlayer()?.id ?: active.id,
                actionType = DowActionTypes.RESOLVE_COLONY_PHASE,
            )
            DowPhase.PLAYER_TURNS -> DowAction(senderId = active.id, actionType = DowActionTypes.END_TURN)
            DowPhase.GAME_OVER -> null
        }
    }
}
