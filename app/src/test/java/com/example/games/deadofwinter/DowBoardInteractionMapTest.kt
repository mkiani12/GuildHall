package com.example.games.deadofwinter

import com.example.games.deadofwinter.engine.DowColonyPhaseStep
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.ui.components.DowBoardAnimZone
import com.example.games.deadofwinter.ui.components.DowBoardEmphasis
import com.example.games.deadofwinter.ui.components.DowBoardInteractionMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure coverage for the board-animation interaction map (no Android framework needed). */
class DowBoardInteractionMapTest {

    /**
     * Every constant declared in [DowActionTypes]. The size assertion is the exhaustiveness
     * tripwire: when a new constant is added, this list (and the map) must grow with it.
     */
    private val allActionTypes: List<String> = listOf(
        DowActionTypes.MOVE,
        DowActionTypes.ATTACK_ZOMBIE,
        DowActionTypes.ATTACK_SURVIVOR,
        DowActionTypes.SEARCH,
        DowActionTypes.RESOLVE_SEARCH,
        DowActionTypes.REPEAT_SEARCH,
        DowActionTypes.BARRICADE,
        DowActionTypes.CLEAN_WASTE,
        DowActionTypes.ATTRACT,
        DowActionTypes.PLAY_ITEM,
        DowActionTypes.ADD_TO_CRISIS,
        DowActionTypes.SPEND_FOOD,
        DowActionTypes.USE_ABILITY,
        DowActionTypes.HAND_OFF,
        DowActionTypes.REQUEST_CARD,
        DowActionTypes.RESPOND_CARD_REQUEST,
        DowActionTypes.VOTE_TO_EXILE,
        DowActionTypes.CAST_EXILE_VOTE,
        DowActionTypes.RESOLVE_CROSSROADS,
        DowActionTypes.BUILD_IMPROVEMENT,
        DowActionTypes.CONTAIN_RAXXON,
        DowActionTypes.ATTACK_BANDIT,
        DowActionTypes.RAID_RAXXON,
        DowActionTypes.END_TURN,
        DowActionTypes.RESOLVE_COLONY_PHASE,
        DowActionTypes.HEARTBEAT,
        DowActionTypes.DISCONNECT,
        DowActionTypes.RECLAIM_SEAT,
        DowActionTypes.CHOOSE_BITE_SPREAD,
        DowActionTypes.DRAW_PANIC_CARD,
        DowActionTypes.RESOLVE_PANIC,
        DowActionTypes.TOGGLE_REST,
        DowActionTypes.DRAW_SCAVENGER_GEAR,
        DowActionTypes.RESOLVE_SCAVENGER_GEAR,
    )

    @Test
    fun everyActionTypeHasAPlanWithAHoldInsideThePacingWindow() {
        assertEquals("all DowActionTypes constants must be listed", 34, allActionTypes.size)
        allActionTypes.forEach { actionType ->
            val plan = DowBoardInteractionMap.planFor(actionType)
            assertTrue("$actionType hold was ${plan.holdMs}ms", plan.holdMs in 800L..1_600L)
        }
    }

    @Test
    fun everyActionTypeMapsToItsExpectedBoardZone() {
        val expectedZones = mapOf(
            DowActionTypes.MOVE to DowBoardAnimZone.LOCATION,
            DowActionTypes.ATTACK_ZOMBIE to DowBoardAnimZone.LOCATION,
            DowActionTypes.ATTACK_SURVIVOR to DowBoardAnimZone.LOCATION,
            DowActionTypes.ATTACK_BANDIT to DowBoardAnimZone.LOCATION,
            DowActionTypes.SEARCH to DowBoardAnimZone.LOCATION,
            DowActionTypes.RESOLVE_SEARCH to DowBoardAnimZone.LOCATION,
            DowActionTypes.REPEAT_SEARCH to DowBoardAnimZone.LOCATION,
            DowActionTypes.BARRICADE to DowBoardAnimZone.LOCATION,
            DowActionTypes.ATTRACT to DowBoardAnimZone.LOCATION,
            DowActionTypes.PLAY_ITEM to DowBoardAnimZone.LOCATION,
            DowActionTypes.USE_ABILITY to DowBoardAnimZone.LOCATION,
            DowActionTypes.HAND_OFF to DowBoardAnimZone.LOCATION,
            DowActionTypes.REQUEST_CARD to DowBoardAnimZone.LOCATION,
            DowActionTypes.RESPOND_CARD_REQUEST to DowBoardAnimZone.LOCATION,
            DowActionTypes.TOGGLE_REST to DowBoardAnimZone.LOCATION,
            DowActionTypes.DRAW_SCAVENGER_GEAR to DowBoardAnimZone.LOCATION,
            DowActionTypes.RESOLVE_SCAVENGER_GEAR to DowBoardAnimZone.LOCATION,
            DowActionTypes.CHOOSE_BITE_SPREAD to DowBoardAnimZone.LOCATION,
            DowActionTypes.CONTAIN_RAXXON to DowBoardAnimZone.LOCATION,
            DowActionTypes.RAID_RAXXON to DowBoardAnimZone.LOCATION,
            DowActionTypes.CLEAN_WASTE to DowBoardAnimZone.WASTE,
            DowActionTypes.ADD_TO_CRISIS to DowBoardAnimZone.CRISIS_SLOT,
            DowActionTypes.SPEND_FOOD to DowBoardAnimZone.PANTRY,
            DowActionTypes.BUILD_IMPROVEMENT to DowBoardAnimZone.OBJECTIVE,
            DowActionTypes.DRAW_PANIC_CARD to DowBoardAnimZone.MORALE_RAIL,
            DowActionTypes.RESOLVE_PANIC to DowBoardAnimZone.MORALE_RAIL,
            DowActionTypes.VOTE_TO_EXILE to DowBoardAnimZone.COLONY_OCCUPANTS,
            DowActionTypes.CAST_EXILE_VOTE to DowBoardAnimZone.COLONY_OCCUPANTS,
            DowActionTypes.END_TURN to DowBoardAnimZone.ROUND_TRACK,
            DowActionTypes.RESOLVE_COLONY_PHASE to DowBoardAnimZone.COLONY_FLOOR,
            DowActionTypes.RESOLVE_CROSSROADS to DowBoardAnimZone.NONE,
            DowActionTypes.HEARTBEAT to DowBoardAnimZone.NONE,
            DowActionTypes.DISCONNECT to DowBoardAnimZone.NONE,
            DowActionTypes.RECLAIM_SEAT to DowBoardAnimZone.NONE,
        )
        assertEquals("expected one zone per constant", allActionTypes.size, expectedZones.size)
        expectedZones.forEach { (actionType, zone) ->
            assertEquals("$actionType zone", zone, DowBoardInteractionMap.planFor(actionType).zone)
        }
    }

    @Test
    fun emphasisMatchesInteractionSeverity() {
        val expected = mapOf(
            DowActionTypes.MOVE to DowBoardEmphasis.PULSE,
            DowActionTypes.SEARCH to DowBoardEmphasis.PULSE,
            DowActionTypes.ATTACK_ZOMBIE to DowBoardEmphasis.FLASH,
            DowActionTypes.CHOOSE_BITE_SPREAD to DowBoardEmphasis.FLASH,
            DowActionTypes.RAID_RAXXON to DowBoardEmphasis.FLASH,
            DowActionTypes.CLEAN_WASTE to DowBoardEmphasis.SWEEP,
            DowActionTypes.ADD_TO_CRISIS to DowBoardEmphasis.FLIGHT,
            DowActionTypes.SPEND_FOOD to DowBoardEmphasis.FLIGHT,
            DowActionTypes.BUILD_IMPROVEMENT to DowBoardEmphasis.STAMP,
            DowActionTypes.VOTE_TO_EXILE to DowBoardEmphasis.STAMP,
            DowActionTypes.RESOLVE_PANIC to DowBoardEmphasis.PULSE,
            DowActionTypes.END_TURN to DowBoardEmphasis.PULSE,
            DowActionTypes.RESOLVE_COLONY_PHASE to DowBoardEmphasis.FLASH,
            DowActionTypes.RESOLVE_CROSSROADS to DowBoardEmphasis.PULSE,
            DowActionTypes.HEARTBEAT to DowBoardEmphasis.NONE,
        )
        expected.forEach { (actionType, emphasis) ->
            assertEquals(
                "$actionType emphasis",
                emphasis,
                DowBoardInteractionMap.planFor(actionType).emphasis,
            )
        }
    }

    @Test
    fun everyColonyStepMapsToItsOwnZoneAndPacingRange() {
        val expected = mapOf(
            DowColonyPhaseStep.FOOD to (DowBoardAnimZone.PANTRY to DowBoardEmphasis.FLIGHT),
            DowColonyPhaseStep.WASTE to (DowBoardAnimZone.WASTE to DowBoardEmphasis.SWEEP),
            DowColonyPhaseStep.CRISIS to (DowBoardAnimZone.CRISIS_SLOT to DowBoardEmphasis.STAMP),
            DowColonyPhaseStep.ZOMBIES to (DowBoardAnimZone.COLONY_DOORS to DowBoardEmphasis.SLAM),
            DowColonyPhaseStep.ROUND_ADVANCE to (DowBoardAnimZone.ROUND_TRACK to DowBoardEmphasis.PULSE),
        )
        assertEquals("all colony steps must be listed", DowColonyPhaseStep.entries.size, expected.size)
        val plans = DowColonyPhaseStep.entries.map { step ->
            val plan = DowBoardInteractionMap.planForColonyStep(step)
            val (zone, emphasis) = expected.getValue(step)
            assertEquals("$step zone", zone, plan.zone)
            assertEquals("$step emphasis", emphasis, plan.emphasis)
            assertTrue("$step hold was ${plan.holdMs}ms", plan.holdMs in 1_200L..1_600L)
            plan
        }
        assertEquals(
            "colony steps must animate distinct zones",
            plans.size,
            plans.map { it.zone }.toSet().size,
        )
    }

    @Test
    fun onlyColonyInstrumentsReportAsColonyInstruments() {
        val instruments = setOf(
            DowActionTypes.END_TURN,
            DowActionTypes.RESOLVE_COLONY_PHASE,
            DowActionTypes.CLEAN_WASTE,
            DowActionTypes.ADD_TO_CRISIS,
            DowActionTypes.SPEND_FOOD,
            DowActionTypes.VOTE_TO_EXILE,
            DowActionTypes.CAST_EXILE_VOTE,
            DowActionTypes.DRAW_PANIC_CARD,
            DowActionTypes.RESOLVE_PANIC,
        )
        allActionTypes.forEach { actionType ->
            if (actionType in instruments) {
                assertTrue(actionType, DowBoardInteractionMap.isColonyInstrument(actionType))
            } else {
                assertFalse(actionType, DowBoardInteractionMap.isColonyInstrument(actionType))
            }
        }
        assertFalse(DowBoardInteractionMap.isColonyInstrument("DOW_UNKNOWN_ACTION"))
    }

    @Test
    fun unknownActionTypesFallBackToAQuietNonePlan() {
        val plan = DowBoardInteractionMap.planFor("DOW_NOT_A_REAL_ACTION")
        assertEquals(DowBoardAnimZone.NONE, plan.zone)
        assertEquals(DowBoardEmphasis.NONE, plan.emphasis)
        assertTrue(plan.holdMs in 800L..1_600L)
    }
}
