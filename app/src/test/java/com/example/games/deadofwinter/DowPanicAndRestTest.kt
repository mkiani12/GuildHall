package com.example.games.deadofwinter

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowPanicDeck
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowDieInstance
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.components.DowInjurySeverity
import com.example.games.deadofwinter.ui.components.computeInjuryProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DowPanicAndRestTest {

    @Test
    fun panicDeckTriggersWhenNoiseExceedsThresholdAndResolvesConsequence() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 1101L, crossroadsEnabled = false, variants = listOf(DowVariant.PANIC.name)),
            sessionId = "dow_panic_unit",
        )
        val p1 = base.players.first()
        val searcher = p1.survivors.first().copy(locationId = DowBoard.HOSPITAL)
        val highDie = DowDieInstance(id = "die_search_6", kindId = "standard_d6", faceId = "6", rank = 6, spent = false)
        val hospital = (base.locations[DowBoard.HOSPITAL] ?: DowLocationState(DowBoard.HOSPITAL)).copy(noise = 1)
        val police = (base.locations[DowBoard.POLICE] ?: DowLocationState(DowBoard.POLICE)).copy(noise = 2)

        val prepared = base.copy(
            activePlayerIndex = 0,
            players = listOf(
                p1.copy(
                    survivors = listOf(searcher) + p1.survivors.drop(1),
                    dice = listOf(highDie),
                    unusedDice = listOf(6),
                ),
            ) + base.players.drop(1),
            locations = base.locations + (DowBoard.HOSPITAL to hospital) + (DowBoard.POLICE to police),
        )
        assertEquals(3, DowPanicDeck.totalNoise(prepared))
        assertNull(prepared.activePanic)

        // Search with +1 noise -> aggregate noise hits 4 (NOISE_THRESHOLD) -> Panic arms!
        val searchOutcome = DowEngine.applyAction(
            prepared,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.SEARCH,
                survivorId = searcher.instanceId,
                dieId = highDie.id,
                noise = 0,
            ),
        )
        assertTrue(searchOutcome.accepted)
        val noiseOutcome = DowEngine.applyAction(
            searchOutcome.state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.REPEAT_SEARCH,
                survivorId = searcher.instanceId,
            ),
        )
        assertTrue(noiseOutcome.errorMessage, noiseOutcome.accepted)

        val keepOutcome = DowEngine.applyAction(
            noiseOutcome.state,
            DowAction(
                senderId = p1.id,
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = 0,
            ),
        )
        assertTrue(keepOutcome.accepted)
        assertEquals(4, DowPanicDeck.totalNoise(keepOutcome.state))
        assertNotNull("Expected Panic to arm at noise threshold 4", keepOutcome.state.activePanic)
        assertFalse(keepOutcome.state.activePanic!!.drawn)

        // Normal actions like END_TURN are blocked until Panic is drawn & resolved
        val blockedEnd = DowEngine.applyAction(
            keepOutcome.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.END_TURN),
        )
        assertFalse(blockedEnd.accepted)

        // Draw the top Panic card
        val drawOutcome = DowEngine.applyAction(
            keepOutcome.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.DRAW_PANIC_CARD),
        )
        assertTrue(drawOutcome.accepted)
        val activePanic = requireNotNull(drawOutcome.state.activePanic)
        assertTrue(activePanic.drawn)
        val drawnCardId = activePanic.cardId
        assertNotNull(DowPanicDeck.cardById(drawnCardId))

        // Resolve the Panic consequence
        val resolveOutcome = DowEngine.applyAction(
            drawOutcome.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_PANIC, optionIndex = 0),
        )
        assertTrue(resolveOutcome.accepted)
        assertNull(resolveOutcome.state.activePanic)
        assertTrue(drawnCardId in resolveOutcome.state.panicDiscard)
        assertEquals(
            4 - DowPanicDeck.NOISE_CLEARED_ON_RESOLVE,
            DowPanicDeck.totalNoise(resolveOutcome.state),
        )
        assertTrue(resolveOutcome.state.log.any { it.category == "PANIC" })
    }

    @Test
    fun colonySurvivorRestToggleHealsOneWoundPerTurnAndUpdatesInjuryProfile() {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 1102L, crossroadsEnabled = false, variants = listOf(DowVariant.REST.name)),
            sessionId = "dow_rest_unit",
        )
        val p1 = base.players.first()
        val colonySurv = p1.survivors[0].copy(locationId = DowBoard.COLONY_ID, wounds = 2, frostbite = 0)
        val outskirtsSurv = p1.survivors[1].copy(locationId = DowBoard.SCHOOL, wounds = 1, frostbite = 0)
        val prepared = base.copy(
            activePlayerIndex = 0,
            players = listOf(p1.copy(survivors = listOf(colonySurv, outskirtsSurv))) + base.players.drop(1),
        )

        val beforeProfile = computeInjuryProfile(colonySurv)
        assertEquals(DowInjurySeverity.CRITICAL, beforeProfile.severity)

        // Outskirts survivor cannot rest outside The Colony
        val rejectOutskirts = DowEngine.applyAction(
            prepared,
            DowAction(senderId = p1.id, actionType = DowActionTypes.TOGGLE_REST, survivorId = outskirtsSurv.instanceId),
        )
        assertFalse(rejectOutskirts.accepted)

        // Toggle Rest ON for Colony survivor -> heals 1 wound immediately & reduces crimson overlay intensity
        val restOn = DowEngine.applyAction(
            prepared,
            DowAction(senderId = p1.id, actionType = DowActionTypes.TOGGLE_REST, survivorId = colonySurv.instanceId),
        )
        assertTrue(restOn.accepted)
        val healedSurv = restOn.state.playerById(p1.id)!!.survivorById(colonySurv.instanceId)!!
        assertTrue(healedSurv.isResting)
        assertTrue(healedSurv.restedThisTurn)
        assertEquals(1, healedSurv.wounds)
        val afterProfile = computeInjuryProfile(healedSurv)
        assertEquals(DowInjurySeverity.INJURED, afterProfile.severity)
        assertTrue(afterProfile.crimsonWashAlpha < beforeProfile.crimsonWashAlpha)

        // Toggling OFF and back ON in the same turn must NOT heal a second wound
        val restOff = DowEngine.applyAction(
            restOn.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.TOGGLE_REST, survivorId = colonySurv.instanceId),
        )
        val restOnAgain = DowEngine.applyAction(
            restOff.state,
            DowAction(senderId = p1.id, actionType = DowActionTypes.TOGGLE_REST, survivorId = colonySurv.instanceId),
        )
        assertEquals(1, restOnAgain.state.playerById(p1.id)!!.survivorById(colonySurv.instanceId)!!.wounds)

        // Advance through P1 end turn -> P2 end turn -> Colony Phase -> next Round P1 turn
        // Survivor still has isResting=true and automatically heals their last wound on the new turn!
        val afterP1 = DowEngine.applyAction(restOnAgain.state, DowAction(senderId = p1.id, actionType = DowActionTypes.END_TURN)).state
        val afterP2 = DowEngine.applyAction(afterP1, DowAction(senderId = "p2", actionType = DowActionTypes.END_TURN)).state
        val nextRound = DowEngine.applyAction(afterP2, DowAction(senderId = p1.id, actionType = DowActionTypes.RESOLVE_COLONY_PHASE)).state
        // If P2 became first player on round 2, end P2's turn so P1 starts their turn
        val onP1Turn = if (nextRound.activePlayer()?.id == p1.id) {
            nextRound
        } else {
            DowEngine.applyAction(nextRound, DowAction(senderId = "p2", actionType = DowActionTypes.END_TURN)).state
        }
        val fullyHealed = onP1Turn.playerById(p1.id)!!.survivorById(colonySurv.instanceId)!!
        assertEquals(0, fullyHealed.wounds)
        assertEquals(DowInjurySeverity.HEALTHY, computeInjuryProfile(fullyHealed).severity)
    }
}
