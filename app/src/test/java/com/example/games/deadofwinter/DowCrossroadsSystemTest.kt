package com.example.games.deadofwinter

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowCrossroadsEngine
import com.example.games.deadofwinter.engine.DowCrossroadsTriggerContext
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowTriggerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class DowCrossroadsSystemTest {

    private fun sampleMatch(seed: Long = 101L) = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1),
            LobbySeat("p3", "Cora", 2),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = true, matureContentEnabled = true),
        sessionId = "dow_crossroads_test",
        random = Random(seed),
    )

    @Test
    fun locationSpecificCrossroadsOnlyTriggersAtMatchingSite() {
        val base = sampleMatch()
        val littleSurvivors = DowContent.crossroadsById("little_survivors")!!

        val wrongSite = DowCrossroadsEngine.evaluateActionTrigger(
            state = base,
            card = littleSurvivors,
            context = DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.MOVE,
                actionType = "MOVE",
                locationId = DowBoard.HOSPITAL,
            ),
        )
        assertFalse("Little Survivors must not trigger at Hospital", wrongSite.matched)

        val rightSite = DowCrossroadsEngine.evaluateActionTrigger(
            state = base,
            card = littleSurvivors,
            context = DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.MOVE,
                actionType = "MOVE",
                locationId = DowBoard.SCHOOL,
            ),
        )
        assertTrue("Little Survivors must trigger on Move to School", rightSite.matched)
    }

    @Test
    fun resourceAndNoiseCriteriaGateCrossroadsAccurately() {
        val base = sampleMatch()
        val hunger = DowContent.crossroadsById("hunger")!!
        val hunted = DowContent.crossroadsById("hunted")!!
        val abandoned = DowContent.crossroadsById("abandoned_crib")!!

        val withFood = base.copy(colony = base.colony.copy(food = 3))
        assertFalse(
            DowCrossroadsEngine.evaluateActionTrigger(
                withFood,
                hunger,
                DowCrossroadsTriggerContext(DowTriggerType.START_TURN, "START_TURN"),
            ).matched,
        )

        val noFood = base.copy(colony = base.colony.copy(food = 0))
        assertTrue(
            DowCrossroadsEngine.evaluateActionTrigger(
                noFood,
                hunger,
                DowCrossroadsTriggerContext(DowTriggerType.START_TURN, "START_TURN"),
            ).matched,
        )

        assertFalse(
            DowCrossroadsEngine.evaluateActionTrigger(
                base,
                hunted,
                DowCrossroadsTriggerContext(DowTriggerType.SEARCH, "SEARCH", locationId = DowBoard.GROCERY, noiseAdded = 0),
            ).matched,
        )
        assertTrue(
            DowCrossroadsEngine.evaluateActionTrigger(
                base,
                hunted,
                DowCrossroadsTriggerContext(DowTriggerType.SEARCH, "SEARCH", locationId = DowBoard.GROCERY, noiseAdded = 1),
            ).matched,
        )

        val noHelpless = base.copy(colony = base.colony.copy(helpless = 0, helplessPeople = emptyList()))
        assertFalse(
            DowCrossroadsEngine.evaluateActionTrigger(
                noHelpless,
                abandoned,
                DowCrossroadsTriggerContext(DowTriggerType.CLEAN_WASTE, "CLEAN_WASTE", locationId = DowBoard.COLONY_ID),
            ).matched,
        )
        val withHelpless = base.copy(colony = base.colony.copy(helpless = 2, helplessPeople = emptyList()))
        assertTrue(
            DowCrossroadsEngine.evaluateActionTrigger(
                withHelpless,
                abandoned,
                DowCrossroadsTriggerContext(DowTriggerType.CLEAN_WASTE, "CLEAN_WASTE", locationId = DowBoard.COLONY_ID),
            ).matched,
        )
    }

    @Test
    fun playItemFoodCriteriaAndUntriggeredDeckReturnWork() {
        val base = sampleMatch()
        val spoiled = DowContent.crossroadsById("spoiled")!!

        assertFalse(
            DowCrossroadsEngine.evaluateActionTrigger(
                base,
                spoiled,
                DowCrossroadsTriggerContext(DowTriggerType.PLAY_ITEM, "PLAY_ITEM", playedItemSymbols = listOf(DowSymbol.FUEL)),
            ).matched,
        )
        assertTrue(
            DowCrossroadsEngine.evaluateActionTrigger(
                base,
                spoiled,
                DowCrossroadsTriggerContext(DowTriggerType.PLAY_ITEM, "PLAY_ITEM", playedItemSymbols = listOf(DowSymbol.FOOD)),
            ).matched,
        )

        // Ending a turn without triggering the drawn Crossroads returns it to the bottom of the deck.
        val armed = base.copy(
            activeCrossroads = null,
            drawnCrossroadsId = "book_of_the_dead",
            crossroadsDeck = listOf("car_crash", "music"),
        )
        val activeId = armed.activePlayer()!!.id
        val ended = DowEngine.applyAction(
            armed,
            DowAction(senderId = activeId, actionType = DowActionTypes.END_TURN),
            random = Random(7L),
        )
        assertTrue(ended.accepted)
        assertTrue(
            "Untriggered watch card should cycle back into crossroadsDeck",
            "book_of_the_dead" in ended.state.crossroadsDeck,
        )
    }

    @Test
    fun drawOrEvaluateCrossroadsWatchDrawsAndTriggersWhenCriteriaMatch() {
        val base = sampleMatch().copy(
            activeCrossroads = null,
            drawnCrossroadsId = null,
            crossroadsDeck = listOf("christmas", "car_crash"),
        )
        val outcome = DowEngine.drawOrEvaluateCrossroadsWatch(base, rng = Random(9L))
        assertTrue(outcome.accepted)
        assertEquals("christmas", outcome.triggeredCrossroadsId)
        assertNotNull(outcome.state.activeCrossroads)
        assertEquals("christmas", outcome.state.activeCrossroads?.cardId)

        // When top card requires a specific move not yet taken, it arms as Watch Card without firing immediately.
        val waitState = base.copy(
            activeCrossroads = null,
            drawnCrossroadsId = null,
            crossroadsDeck = listOf("little_survivors", "christmas"),
        )
        val armedOutcome = DowEngine.drawOrEvaluateCrossroadsWatch(waitState, rng = Random(9L))
        assertTrue(armedOutcome.accepted)
        assertEquals("little_survivors", armedOutcome.state.drawnCrossroadsId)
        assertNull("Location-gated card should remain armed without firing prematurely", armedOutcome.state.activeCrossroads)
    }

    @Test
    fun singlePlayerCrossroadsOnlyAllowsTheActivePlayerToResolve() {
        val base = sampleMatch()
        val active = DowActiveCrossroads("christmas", base.players[0].id, "START_TURN")
        val state = base.copy(activeCrossroads = active)
        val rejected = DowEngine.applyAction(
            state,
            DowAction(senderId = base.players[1].id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 0),
            Random(3L),
        )
        assertFalse("Only the triggering player resolves a single-chooser Crossroads", rejected.accepted)
        val resolved = DowEngine.applyAction(
            state,
            DowAction(senderId = base.players[0].id, actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 0),
            Random(3L),
        )
        assertTrue(resolved.accepted)
        assertNull(resolved.state.activeCrossroads)
        val record = resolved.state.crossroadsHistory.last()
        assertFalse(record.viaVote)
        assertEquals("christmas", record.cardId)
        assertEquals(0, record.optionIndex)
        assertNull("Crossroads resolution is public information now", resolved.state.log.last { it.category == "CROSSROADS" }.privateToPlayerId)
    }

    @Test
    fun votingCrossroadsCollectsEveryBallotThenResolvesMajorityWithPublicHistory() {
        val base = sampleMatch()
        val card = DowContent.crossroadsById("outsiders")!!
        assertTrue("outsiders must be a voting Crossroads", card.vote)
        val voters = base.players.map { it.id }
        val active = DowActiveCrossroads(
            cardId = card.id,
            playerId = base.players[0].id,
            triggeredByAction = "MOVE",
            waitingFor = voters,
        )
        var state = base.copy(activeCrossroads = active)

        fun cast(voterId: String, option: Int) {
            val outcome = DowEngine.applyAction(
                state,
                DowAction(
                    senderId = voterId,
                    actionType = DowActionTypes.RESOLVE_CROSSROADS,
                    optionIndex = option,
                    survivorId = state.playerById(voterId)?.livingSurvivors()?.firstOrNull()?.instanceId,
                ),
                Random(5L),
            )
            assertTrue("Vote by $voterId must be accepted", outcome.accepted)
            state = outcome.state
        }

        cast(voters[0], 0)
        assertNotNull("Vote remains open until every eligible player votes", state.activeCrossroads)
        assertEquals(voters.drop(1), state.crossroadsWaitingFor(state.activeCrossroads!!))
        val duplicate = DowEngine.applyAction(
            state,
            DowAction(senderId = voters[0], actionType = DowActionTypes.RESOLVE_CROSSROADS, optionIndex = 1),
            Random(5L),
        )
        assertFalse("A player cannot vote twice in the same Crossroads", duplicate.accepted)

        cast(voters[1], 1)
        assertNotNull(state.activeCrossroads)
        cast(voters[2], 0)
        assertNull("Crossroads resolves after the final ballot", state.activeCrossroads)

        val record = state.crossroadsHistory.last()
        assertTrue(record.viaVote)
        assertEquals(0, record.optionIndex)
        assertEquals(mapOf(voters[0] to 0, voters[1] to 1, voters[2] to 0), record.votes)
        assertEquals(3, record.voterNames.size)
        assertEquals(1, state.crossroadsDiscard.count { it == card.id })
        val resolutionLog = state.log.last { it.category == "CROSSROADS" }
        assertNull(resolutionLog.privateToPlayerId)
        assertTrue(resolutionLog.summary.contains("vote", ignoreCase = true))
        assertTrue(resolutionLog.summary.contains("won", ignoreCase = true))
    }
}
