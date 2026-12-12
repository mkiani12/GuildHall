package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBotActionKind
import com.example.games.deadofwinter.engine.DowColonyPhaseSequence
import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowColonyReport
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPendingExile
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.viewmodel.HeartsPassSwapAnimation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DowPacingAndHeartsFlightTest {

    private fun createSoloPlusBotsMatch(): DowGameState {
        val seats = listOf(
            LobbySeat(id = "human_1", name = "Alex", colorIndex = 0, host = true, isBot = false),
            LobbySeat(id = "bot_1", name = "Winter Bot", colorIndex = 1, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
            LobbySeat(id = "bot_2", name = "Quiet Bot", colorIndex = 2, isBot = true, botDifficulty = DowBotDifficulty.MEDIUM.name),
        )
        return DowEngine.createNewMatch(
            seats = seats,
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 42L),
            defaultBotDifficulty = DowBotDifficulty.MEDIUM,
            sessionId = "test_dow_pacing",
        )
    }

    @Test
    fun exileVotePausesAllBotsUntilHumanCastsBallot() {
        val base = createSoloPlusBotsMatch()
        val withPendingHuman = base.copy(
            pendingExile = DowPendingExile(
                targetPlayerId = "bot_2",
                initiatorId = "bot_1",
                votes = mapOf("bot_1" to true),
                waitingFor = listOf("human_1", "bot_2"),
            ),
        )

        assertTrue(DowPacingDirector.isWaitingOnHumanExileVote(withPendingHuman))
        assertFalse(DowPacingDirector.canBotCastExileVoteNow(withPendingHuman))
        assertTrue(
            DowPacingDirector.shouldPauseBotLoop(
                state = withPendingHuman,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )

        // After the human casts their ballot, bots unlock and reveal their votes!
        val afterHumanVoted = withPendingHuman.copy(
            pendingExile = withPendingHuman.pendingExile!!.copy(
                votes = mapOf("bot_1" to true, "human_1" to false),
                waitingFor = listOf("bot_2"),
            ),
        )
        assertFalse(DowPacingDirector.isWaitingOnHumanExileVote(afterHumanVoted))
        assertTrue(DowPacingDirector.canBotCastExileVoteNow(afterHumanVoted))
        assertFalse(
            DowPacingDirector.shouldPauseBotLoop(
                state = afterHumanVoted,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )
    }

    @Test
    fun modalPauseGateBlocksBotsBehindVerdictColonyCrisisAndManualExile() {
        val state = createSoloPlusBotsMatch().copy(activePlayerIndex = 1)
        assertFalse(
            DowPacingDirector.shouldPauseBotLoop(
                state = state,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )
        assertTrue(
            DowPacingDirector.shouldPauseBotLoop(
                state = state,
                privacyCurtainOpen = false,
                colonySequenceActive = true,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )
        assertTrue(
            DowPacingDirector.shouldPauseBotLoop(
                state = state,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = true,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )
        assertTrue(
            DowPacingDirector.shouldPauseBotLoop(
                state = state,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = true,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = false,
                activeBotBeatPlaying = false,
            ),
        )
        assertTrue(
            DowPacingDirector.shouldPauseBotLoop(
                state = state,
                privacyCurtainOpen = false,
                colonySequenceActive = false,
                colonyReportOpen = false,
                starvationOverlayOpen = false,
                crisisOverlayOpen = false,
                moraleExilePromptOpen = false,
                exileVerdictOpen = false,
                manualExileOverlayOpen = true,
                activeBotBeatPlaying = false,
            ),
        )
    }

    @Test
    fun colonyPhaseSequenceAdvancesThroughAllFiveSteps() {
        var seq: DowColonyPhaseSequence? = DowColonyPhaseSequence(
            id = 1L,
            report = DowColonyReport(foodPaid = 2, wasteCount = 3, crisisPoints = 3, zombiesAdded = 4),
        )
        val visited = mutableListOf<DowColonyPhaseStep>()
        while (seq != null) {
            visited += seq.step
            seq = seq.advanceOrNull()
        }
        assertEquals(
            listOf(
                DowColonyPhaseStep.FOOD,
                DowColonyPhaseStep.WASTE,
                DowColonyPhaseStep.CRISIS,
                DowColonyPhaseStep.ZOMBIES,
                DowColonyPhaseStep.ROUND_ADVANCE,
            ),
            visited,
        )
    }

    @Test
    fun resolveColonyPhasePopulatesDetailedStepBreakdown() {
        val base = createSoloPlusBotsMatch().copy(
            phase = DowPhase.COLONY_PHASE.name,
            colony = createSoloPlusBotsMatch().colony.copy(food = 10),
        )
        val outcome = DowEngine.applyAction(
            base,
            DowAction(senderId = "human_1", actionType = DowActionTypes.RESOLVE_COLONY_PHASE),
        )
        assertTrue(outcome.accepted)
        val report = outcome.colonyReport
        assertNotNull(report)
        assertEquals(1, report!!.completedRound)
        assertTrue(report.nextRound >= 1)
        assertTrue(report.zombiesAdded >= 0)
        assertTrue(report.nextFirstPlayerName.isNotBlank() || outcome.gameEnded)
    }

    @Test
    fun botMoveExtractsAnimatedBeatWithOriginAndDestination() {
        val state = createSoloPlusBotsMatch().copy(activePlayerIndex = 1)
        val bot = state.players[1]
        val survivor = bot.livingSurvivors().first()
        val destId = DowBoard.HOSPITAL
        val moveAction = DowAction(
            senderId = bot.id,
            actionType = DowActionTypes.MOVE,
            survivorId = survivor.instanceId,
            destinationId = destId,
        )
        val outcome = DowEngine.applyAction(state, moveAction)
        assertTrue(outcome.accepted)
        val beat = DowPacingDirector.extractBotActionBeat(state, moveAction, outcome)
        assertNotNull(beat)
        assertEquals(DowBotActionKind.MOVE, beat!!.kind)
        assertEquals(DowBoard.COLONY_ID, beat.originLocationId)
        assertEquals(destId, beat.destinationLocationId)
        assertEquals(setOf(DowBoard.COLONY_ID, destId), beat.highlightedLocationIds())
        assertTrue(DowPacingDirector.botTurnDelayMs(animationsEnabled = false, isColonyPhase = false) < DowPacingDirector.botTurnDelayMs(animationsEnabled = true, isColonyPhase = false))
    }

    @Test
    fun heartsPassFlightLegsCoverAllTenCancellingSeatsAccurately() {
        val legs10 = HeartsPassSwapAnimation.buildFlightLegs(
            direction = HeartsPassDirection.RIGHT_2,
            seatCount = 10,
            cardCount = 2,
        )
        assertEquals(10, legs10.size)
        assertEquals(10, legs10.map { it.fromSeat }.toSet().size)
        assertEquals(10, legs10.map { it.toSeat }.toSet().size)
        legs10.forEach { leg ->
            assertEquals(2, leg.cardCount)
            assertEquals(HeartsPassDirection.RIGHT_2.recipientSeat(leg.fromSeat, 10), leg.toSeat)
        }

        val holdLegs = HeartsPassSwapAnimation.buildFlightLegs(
            direction = HeartsPassDirection.HOLD,
            seatCount = 6,
            cardCount = 4,
        )
        assertTrue(holdLegs.isEmpty())
    }
}
