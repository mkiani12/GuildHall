package com.example.games.deadofwinter

import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.ui.components.DowBotActionMotion
import com.example.games.deadofwinter.ui.components.dowBotActionMotion
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DowBotActionMotionTest {

    private val expected = mapOf(
        DowActionTypes.MOVE to DowBotActionMotion.SLIDE,
        DowActionTypes.ATTRACT to DowBotActionMotion.SLIDE,
        DowActionTypes.ATTACK_ZOMBIE to DowBotActionMotion.STRIKE,
        DowActionTypes.ATTACK_SURVIVOR to DowBotActionMotion.STRIKE,
        DowActionTypes.ATTACK_BANDIT to DowBotActionMotion.STRIKE,
        DowActionTypes.CHOOSE_BITE_SPREAD to DowBotActionMotion.STRIKE,
        DowActionTypes.SEARCH to DowBotActionMotion.SCAN,
        DowActionTypes.RESOLVE_SEARCH to DowBotActionMotion.SCAN,
        DowActionTypes.REPEAT_SEARCH to DowBotActionMotion.SCAN,
        DowActionTypes.DRAW_SCAVENGER_GEAR to DowBotActionMotion.SCAN,
        DowActionTypes.RESOLVE_SCAVENGER_GEAR to DowBotActionMotion.SCAN,
        DowActionTypes.BARRICADE to DowBotActionMotion.BUILD,
        DowActionTypes.BUILD_IMPROVEMENT to DowBotActionMotion.BUILD,
        DowActionTypes.CLEAN_WASTE to DowBotActionMotion.SWEEP,
        DowActionTypes.PLAY_ITEM to DowBotActionMotion.POP,
        DowActionTypes.SPEND_FOOD to DowBotActionMotion.POP,
        DowActionTypes.USE_ABILITY to DowBotActionMotion.POP,
        DowActionTypes.TOGGLE_REST to DowBotActionMotion.POP,
        DowActionTypes.HAND_OFF to DowBotActionMotion.TRANSFER,
        DowActionTypes.REQUEST_CARD to DowBotActionMotion.TRANSFER,
        DowActionTypes.RESPOND_CARD_REQUEST to DowBotActionMotion.TRANSFER,
        DowActionTypes.VOTE_TO_EXILE to DowBotActionMotion.TRANSFER,
        DowActionTypes.CAST_EXILE_VOTE to DowBotActionMotion.TRANSFER,
        DowActionTypes.ADD_TO_CRISIS to DowBotActionMotion.PULSE,
        DowActionTypes.RESOLVE_CROSSROADS to DowBotActionMotion.PULSE,
        DowActionTypes.CONTAIN_RAXXON to DowBotActionMotion.PULSE,
        DowActionTypes.RAID_RAXXON to DowBotActionMotion.PULSE,
        DowActionTypes.END_TURN to DowBotActionMotion.PULSE,
        DowActionTypes.RESOLVE_COLONY_PHASE to DowBotActionMotion.PULSE,
        DowActionTypes.DRAW_PANIC_CARD to DowBotActionMotion.PULSE,
        DowActionTypes.RESOLVE_PANIC to DowBotActionMotion.PULSE,
        DowActionTypes.HEARTBEAT to DowBotActionMotion.PULSE,
        DowActionTypes.DISCONNECT to DowBotActionMotion.PULSE,
        DowActionTypes.RECLAIM_SEAT to DowBotActionMotion.PULSE,
    )

    @Test
    fun everyDeclaredActionTypeHasADeliberateScene() {
        // Reflection keeps this test honest when a new engine action type is added.
        val declared = DowActionTypes::class.java.declaredFields
            .filter { it.type == String::class.java }
            .map { it.get(null) as String }
        val missing = declared.filterNot { it in expected }
        assertTrue("No animation mapped for: $missing", missing.isEmpty())
        expected.forEach { (type, motion) ->
            assertEquals("Wrong scene for $type", motion, dowBotActionMotion(type))
        }
    }

    @Test
    fun everyKnownActionAvoidsTheFallbackScene() {
        expected.keys.forEach { type ->
            assertTrue("$type fell through to the fallback scene", dowBotActionMotion(type) != DowBotActionMotion.SPARKLE)
        }
        assertEquals(DowBotActionMotion.SPARKLE, dowBotActionMotion("DOW_UNKNOWN_ACTION"))
    }

    @Test
    fun everySceneHoldsForAnExtraSecond() {
        assertEquals(1_000L, DowBotPacing.ANIMATION_DELAY_MS)
        assertEquals(1_900L, DowBotPacing.ACTION_ANIMATION_MS)
        assertEquals(2_500L, DowBotPacing.beatMs())
        assertEquals(2_000L, DowBotPacing.BOT_THINKING_MS)
    }
}
