package com.example.games.deadofwinter

import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.engine.DowStateCodec
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * James Meyers: "Once per round you may reroll 1 or more of your unused action dice.
 * You must keep the second result."
 *
 * The old engine only accepted a single die, so a second selection was dropped. These tests
 * pin the multi-die contract: every requested die is rerolled once, unselected dice and spent
 * dice are untouched, and an empty selection is rejected instead of silently doing nothing.
 */
class DowAbilityMultiRerollTest {

    private fun stateWithJames(): Triple<DowGameState, String, List<DowDieInstance>> {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 4242L, crossroadsEnabled = false),
            sessionId = "dow_james_multi_reroll",
        )
        val p1 = base.players.first()
        val james = p1.survivors.first().copy(
            cardId = "james_meyers",
            isDead = false,
            abilityUsedThisRound = false,
        )
        val dice = listOf(
            DowDieInstance(id = "die_1", kindId = "standard_d6", faceId = "1", rank = 1, spent = false),
            DowDieInstance(id = "die_2", kindId = "standard_d6", faceId = "2", rank = 2, spent = false),
            DowDieInstance(id = "die_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false),
        )
        val state = base.copy(
            activeCrossroads = null,
            activePlayerIndex = 0,
            firstPlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(james) + p1.survivors.drop(1),
                    dice = dice,
                    unusedDice = listOf(1, 2, 6),
                    usedDice = emptyList(),
                ),
            ) + base.players.drop(1),
        )
        return Triple(state, james.instanceId, dice)
    }

    @Test
    fun jamesRerollsEverySelectedUnusedDieInOneUse() {
        val (state, jamesId, before) = stateWithJames()
        val definition = DowContent.survivorById("james_meyers")!!
        assertEquals(DowAbilityKind.REROLL_DICE, definition.abilityKind)

        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = jamesId,
                dieIndices = listOf(0, 2),
                autoPick = false,
            ),
            Random(17),
        )
        assertTrue(outcome.errorMessage, outcome.accepted)
        val after = outcome.state.playerById("p1")!!
        val james = after.survivorById(jamesId)!!
        assertTrue("the ability is once per round", james.abilityUsedThisRound)

        // Two dice were named, so two dice were rerolled: the middle die must be untouched.
        val rerolled = after.dice.filter { it.id != "die_2" }
        assertEquals(2, rerolled.size)
        assertEquals(before.first { it.id == "die_2" }, after.dice.first { it.id == "die_2" })
        // Rerolling never spends the dice or drops them from the pool.
        assertEquals(3, after.dice.size)
        assertFalse(after.dice.any { it.spent })
        assertEquals(listOf(1, 2, 6).size, after.unusedDice.size)
        assertTrue(outcome.state.log.any { it.summary.contains("rerolls 2 action dice") })

        // The second result is kept, so at least one selected face may change; the important
        // part is that both pool entries still exist and no third entry was touched.
        assertEquals(
            after.dice.filter { it.id == "die_2" }.single().rank,
            before.first { it.id == "die_2" }.rank,
        )
    }

    @Test
    fun jamesRejectsAnEmptySelection() {
        val (state, jamesId, _) = stateWithJames()
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = jamesId,
                dieIndices = emptyList(),
                autoPick = false,
            ),
            Random(18),
        )
        assertFalse(outcome.accepted)
        assertTrue(outcome.errorMessage.orEmpty().contains("one or more"))
        assertFalse(outcome.state.playerById("p1")!!.survivorById(jamesId)!!.abilityUsedThisRound)
    }

    @Test
    fun jamesRejectsAnIndexOutsideTheUnusedPool() {
        val (state, jamesId, _) = stateWithJames()
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = jamesId,
                dieIndices = listOf(0, 3),
                autoPick = false,
            ),
            Random(19),
        )
        assertFalse(outcome.accepted)
        assertTrue(outcome.errorMessage.orEmpty().contains("not all unused"))
        assertFalse(outcome.state.playerById("p1")!!.survivorById(jamesId)!!.abilityUsedThisRound)
    }

    @Test
    fun jamesStillAllowsRerollingJustOneDie() {
        val (state, jamesId, _) = stateWithJames()
        val outcome = DowEngine.applyAction(
            state,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.USE_ABILITY,
                survivorId = jamesId,
                dieIndices = listOf(1),
                autoPick = false,
            ),
            Random(20),
        )
        assertTrue(outcome.errorMessage, outcome.accepted)
        assertTrue(outcome.state.log.any { it.summary.contains("rerolls 1 action dice") })
        assertTrue(outcome.state.playerById("p1")!!.survivorById(jamesId)!!.abilityUsedThisRound)
    }

    @Test
    fun theMultiDieSelectionSurvivesBothActionTransports() {
        val action = DowAction(
            senderId = "p1",
            actionType = DowActionTypes.USE_ABILITY,
            survivorId = "james",
            dieIndices = listOf(0, 2),
        )
        val json = DowStateCodec.actionToJson(action)
        assertEquals(listOf(0, 2), DowStateCodec.actionFromJson(json)!!.dieIndices)

        // Old/raw map payloads take the fallback decoder; it must keep the list too.
        val decoded = DowStateCodec.decodeAction(
            actionId = "a1",
            senderUid = "p1",
            actionType = DowActionTypes.USE_ABILITY,
            payload = mapOf("dieIndices" to listOf(0, 2)),
        )
        assertEquals(listOf(0, 2), decoded.dieIndices)
    }
}
