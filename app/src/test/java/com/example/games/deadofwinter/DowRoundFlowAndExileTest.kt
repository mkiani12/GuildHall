package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowVariant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DowRoundFlowAndExileTest {

    private fun sampleSeats(): List<LobbySeat> = listOf(
        LobbySeat("p1", "Aria", 0, host = true),
        LobbySeat("p2", "Bram", 1),
        LobbySeat("p3", "Cora", 2),
    )

    @Test
    fun projectMoraleRiskDetectsImpendingCollapseWhenMoraleLowOrProjectedToZero() {
        val base = DowEngine.createNewMatch(
            seats = sampleSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 808L),
            sessionId = "dow_morale_risk_test",
        )

        // Comfortable morale with plenty of food & met crisis
        val safeState = base.copy(
            colony = base.colony.copy(morale = 7, food = 8, waste = emptyList()),
            currentCrisisId = null,
        )
        val safeProjection = DowColonyFlowEngine.projectMoraleRisk(safeState)
        assertFalse(safeProjection.isCollapseImminent)
        assertEquals(0, safeProjection.totalProjectedDrop)
        assertEquals(7, safeProjection.projectedMorale)

        // Low morale + starvation + waste overflow -> imminent end-of-game collapse (projected 0)
        val crisisFailMorale = base.currentCrisis()?.failureMorale ?: 1
        val dangerState = base.copy(
            colony = base.colony.copy(
                morale = 2,
                food = 0,
                waste = List(10) { "junk_$it" },
            ),
            crisisContributions = emptyList(),
        )
        val dangerProjection = DowColonyFlowEngine.projectMoraleRisk(dangerState)
        assertTrue(dangerProjection.isCollapseImminent)
        assertTrue(dangerProjection.starvationRisk >= 1)
        assertEquals(1, dangerProjection.wasteRisk)
        assertEquals(crisisFailMorale, dangerProjection.crisisRisk)
        assertEquals(0, dangerProjection.projectedMorale)
    }

    @Test
    fun buildTurnOrderTracksFirstPlayerActiveDoneAndNextUpThroughRound() {
        var state = DowEngine.createNewMatch(
            seats = sampleSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 909L),
            sessionId = "dow_turn_flow_test",
        ).copy(activeCrossroads = null)

        val initialOrder = DowColonyFlowEngine.buildTurnOrder(state)
        assertEquals(3, initialOrder.size)
        assertTrue(initialOrder[0].isFirstPlayer)
        assertTrue(initialOrder[0].isActive)
        assertTrue(initialOrder[1].isNextUp)
        assertEquals(initialOrder[1].player.id, DowColonyFlowEngine.nextTurnPlayer(state)?.id)

        // First player ends turn -> slot 0 becomes ACTED, slot 1 becomes ACTIVE, slot 2 becomes UP NEXT
        val afterFirst = DowEngine.applyAction(
            state,
            DowAction(senderId = initialOrder[0].player.id, actionType = DowActionTypes.END_TURN),
        )
        assertTrue(afterFirst.accepted)
        state = afterFirst.state.copy(activeCrossroads = null)

        val midOrder = DowColonyFlowEngine.buildTurnOrder(state)
        assertTrue(midOrder[0].hasActedThisRound)
        assertTrue(midOrder[1].isActive)
        assertTrue(midOrder[2].isNextUp)

        // Remaining players end turn -> transitions cleanly to COLONY_PHASE
        state = DowEngine.applyAction(
            state,
            DowAction(senderId = midOrder[1].player.id, actionType = DowActionTypes.END_TURN),
        ).state.copy(activeCrossroads = null)
        state = DowEngine.applyAction(
            state,
            DowAction(senderId = midOrder[2].player.id, actionType = DowActionTypes.END_TURN),
        ).state.copy(activeCrossroads = null)

        assertEquals(DowPhase.COLONY_PHASE, state.phaseEnum())
        assertNull(DowColonyFlowEngine.nextTurnPlayer(state))
        assertTrue(DowColonyFlowEngine.buildTurnOrder(state).all { it.hasActedThisRound })
    }

    @Test
    fun moraleDropTriggersExileAlertAndEmergencyExileVoteBanishesSuspectWithVerdict() {
        val base = DowEngine.createNewMatch(
            seats = sampleSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                variants = listOf(DowVariant.BETRAYAL.name, DowVariant.MORALE_EXILE_TRIAL.name),
                randomSeed = 1010L,
            ),
            sessionId = "dow_exile_flow_test",
        ).copy(activeCrossroads = null)

        val beforeDrop = base.copy(colony = base.colony.copy(morale = 5))
        val afterDrop = beforeDrop.copy(
            colony = beforeDrop.colony.copy(morale = 3),
            log = beforeDrop.log + com.example.games.deadofwinter.model.DowLogEntry(
                id = "log_morale_hit",
                round = beforeDrop.round,
                summary = "Crisis failed (-2 morale)",
                category = "MORALE",
            ),
        )

        val alert = DowColonyFlowEngine.detectMoraleTargetAlert(beforeDrop, afterDrop, viewerId = "p1")
        assertNotNull(alert)
        assertEquals(5, alert!!.previousMorale)
        assertEquals(3, alert.newMorale)
        assertTrue(alert.reason.contains("Crisis failed"))

        // Emergency MORALE_TARGETED exile vote starts a multi-player council ballot
        val initiate = DowEngine.applyAction(
            afterDrop,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.VOTE_TO_EXILE,
                targetPlayerId = "p2",
                exileReason = "MORALE_TARGETED",
            ),
        )
        assertTrue(initiate.accepted)
        val pending = initiate.state.pendingExile
        assertNotNull(pending)
        assertEquals("MORALE_TARGETED", pending!!.reason)
        assertEquals("p2", pending.targetPlayerId)

        // Remaining voters vote: p2 votes Stay, p3 votes Exile -> 2 Exile vs 1 Stay -> p2 is exiled!
        val afterP2 = DowEngine.applyAction(
            initiate.state,
            DowAction(senderId = "p2", actionType = DowActionTypes.CAST_EXILE_VOTE, voteYes = false),
        )
        assertTrue(afterP2.accepted)
        assertNotNull(afterP2.state.pendingExile)

        val afterP3 = DowEngine.applyAction(
            afterP2.state,
            DowAction(senderId = "p3", actionType = DowActionTypes.CAST_EXILE_VOTE, voteYes = true),
        )
        assertTrue(afterP3.accepted)
        assertNull(afterP3.state.pendingExile)

        val verdict = afterP3.exileVerdict
        assertNotNull(verdict)
        assertTrue(verdict!!.exiled)
        assertEquals(2, verdict.yesVotes)
        assertEquals(1, verdict.noVotes)

        val exiledPlayer = afterP3.state.playerById("p2")!!
        assertTrue(exiledPlayer.isExiled)
        assertNotNull(exiledPlayer.exileObjectiveId)
        assertTrue(exiledPlayer.livingSurvivors().none { it.locationId == DowBoard.COLONY_ID })

        // The log keeps the exile itself and appends the public verdict in the game's own wording.
        assertTrue(afterP3.state.log.any { it.summary.contains("is exiled into the snow") })
        val expectedVerdict = if (exiledPlayer.isBetrayer) {
            "Exile verdict: ${exiledPlayer.name} was the Betrayer."
        } else {
            "Exile verdict: ${exiledPlayer.name} was not the Betrayer."
        }
        assertTrue(afterP3.state.log.any { it.summary == expectedVerdict })
    }

    @Test
    fun moraleDropDoesNotSummonTrialWithoutTheHouseRule() {
        val base = DowEngine.createNewMatch(
            seats = sampleSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 1011L),
            sessionId = "dow_no_morale_trial",
        ).copy(activeCrossroads = null, activePlayerIndex = 0)
        val beforeDrop = base.copy(colony = base.colony.copy(morale = 5))
        val afterDrop = beforeDrop.copy(
            colony = beforeDrop.colony.copy(morale = 3),
            log = beforeDrop.log + com.example.games.deadofwinter.model.DowLogEntry(
                id = "log_morale_hit_default_table",
                round = beforeDrop.round,
                summary = "Crisis failed (-2 morale)",
                category = "MORALE",
            ),
        )

        // The default betrayal table has no automatic trial on morale loss.
        assertNull(DowColonyFlowEngine.detectMoraleTargetAlert(beforeDrop, afterDrop, viewerId = "p1"))

        // A MORALE_TARGETED vote cannot bypass the turn restriction either.
        val outcome = DowEngine.applyAction(
            afterDrop,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.VOTE_TO_EXILE,
                targetPlayerId = "p2",
                exileReason = "MORALE_TARGETED",
            ),
        )
        assertFalse(outcome.accepted)
        assertNull(outcome.state.pendingExile)
    }

    @Test
    fun onlyTheActivePlayerCanOpenAnExileCouncil() {
        val state = DowEngine.createNewMatch(
            seats = sampleSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 1012L),
            sessionId = "dow_active_exile_only",
        ).copy(activeCrossroads = null, activePlayerIndex = 0)
        val active = state.activePlayer()!!
        val inactive = state.players.first { it.id != active.id }

        assertTrue(DowColonyFlowEngine.canCallExileCouncil(state, active.id))
        assertFalse(DowColonyFlowEngine.canCallExileCouncil(state, inactive.id))

        // The engine rejects a manual call from an inactive player...
        val rejected = DowEngine.applyAction(
            state,
            DowAction(senderId = inactive.id, actionType = DowActionTypes.VOTE_TO_EXILE, targetPlayerId = active.id),
        )
        assertFalse(rejected.accepted)
        assertNull(rejected.state.pendingExile)

        // ...and accepts the active player's call.
        val accepted = DowEngine.applyAction(
            state,
            DowAction(senderId = active.id, actionType = DowActionTypes.VOTE_TO_EXILE, targetPlayerId = inactive.id),
        )
        assertTrue(accepted.accepted)
        assertNotNull(accepted.state.pendingExile)
    }
}
