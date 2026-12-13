package com.example.games.deadofwinter

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.*
import com.example.games.deadofwinter.viewmodel.DowPresentationGate
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.*
import org.junit.Test

class DowPresentationGateTest {
    private fun ui() = DowUiState(gameState = DowEngine.createNewMatch(
        seats = listOf(LobbySeat("human", "Human", 0, host = true), LobbySeat("bot", "Bot", 1, isBot = true)),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = 41L), sessionId = "pacing",
    ))

    @Test fun humanVoteStopsBotsEvenInFastMode() {
        val ui = ui().copy(animationsEnabled = false)
        val state = requireNotNull(ui.gameState)
        val ballot = DowPendingExile("bot", "bot", waitingFor = listOf("human", "bot"))
        assertTrue(DowPresentationGate.blocksBots(ui.copy(gameState = state.copy(pendingExile = ballot))))
        assertFalse(DowPresentationGate.blocksBots(ui.copy(gameState = state.copy(pendingExile = ballot.copy(waitingFor = listOf("bot"))))))
    }

    @Test fun visibleActionMustFinishBeforeBoardAdvances() {
        val ui = ui().copy(botActionNotices = listOf(DowBotActionNotice(1, "Bot", "Move", "حرکت")))
        assertTrue(DowPresentationGate.blocksBots(ui))
        assertFalse(DowPresentationGate.blocksBots(ui.copy(animationsEnabled = false)))
    }

    @Test fun reportsSequenceAndInspectionsPauseBots() {
        val ui = ui().copy(animationsEnabled = false)
        assertTrue(DowPresentationGate.blocksBots(ui.copy(colonyReport = DowColonyReport())))
        assertTrue(DowPresentationGate.blocksBots(ui.copy(colonyPhaseSequence = DowColonyPhaseSequence(1L, DowColonyReport()))))
        assertTrue(DowPresentationGate.blocksBots(ui.copy(crisisBoardOverlayRound = 1)))
        assertTrue(DowPresentationGate.blocksBots(ui.copy(presentationPaused = true)))
        assertFalse(DowPresentationGate.blocksBots(ui))
    }

    @Test fun humanCrossroadsCannotBeSkippedByActiveBot() {
        val ui = ui()
        val state = requireNotNull(ui.gameState)
        assertTrue(DowPresentationGate.blocksBots(ui.copy(gameState = state.copy(
            activeCrossroads = DowActiveCrossroads("card", "human", DowActionTypes.MOVE),
        ))))
    }

    @Test fun starvationCollapseOnlyPresentsTheFoodStep() {
        val base = requireNotNull(ui().gameState)
        val colony = base.copy(
            phase = DowPhase.COLONY_PHASE.name,
            currentCrisisId = null,
            players = base.players.map { player -> player.copy(survivors = player.survivors.map {
                it.copy(locationId = com.example.games.deadofwinter.data.DowBoard.COLONY_ID)
            }) },
            colony = base.colony.copy(food = 0, morale = 1, starvation = 0, improvements = emptyList()),
        )
        val outcome = DowEngine.applyAction(colony, DowAction(senderId = "human", actionType = DowActionTypes.RESOLVE_COLONY_PHASE))
        assertTrue(outcome.accepted)
        assertTrue(outcome.state.isOver())
        val report = requireNotNull(outcome.colonyReport)
        assertEquals(1, report.completedSteps)
        assertEquals(1, report.frames.size)
        assertEquals(outcome.state, report.frames.single())
    }
}
