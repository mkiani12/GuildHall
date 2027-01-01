package com.example.games.deadofwinter

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

/**
 * Travel and fuel safety: a full destination must be rejected before anything is spent, and a
 * fuel card must only ever leave the hand as part of a real MOVE.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DowTravelSafetyTest {

    private val fuelCardId: String = DowContent.items
        .first { it.playEffect == DowPlayEffect.FUEL_MOVE }
        .id

    private fun match(seed: Long = 9101L): DowGameState = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Bram", 1),
            LobbySeat("p3", "Cora", 2),
            LobbySeat("p4", "Dane", 3),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = seed, crossroadsEnabled = false),
        sessionId = "dow_travel_safety_$seed",
    ).copy(activePlayerIndex = 0)

    /** Moves the first [count] survivors owned by players other than p1 into [locationId]. */
    private fun fillWithOtherPlayers(state: DowGameState, locationId: String, count: Int): DowGameState {
        var remaining = count
        val players = state.players.mapIndexed { index, player ->
            if (index == 0) {
                player
            } else {
                player.copy(
                    survivors = player.survivors.map { survivor ->
                        if (remaining > 0) {
                            remaining--
                            survivor.copy(locationId = locationId)
                        } else {
                            survivor
                        }
                    },
                )
            }
        }
        return state.copy(players = players)
    }

    private fun giveFuel(state: DowGameState, playerId: String): DowGameState {
        val players = state.players.map { player ->
            if (player.id == playerId) {
                player.copy(hand = player.hand.filterNot { it == fuelCardId } + fuelCardId)
            } else {
                player
            }
        }
        return state.copy(players = players)
    }

    @Test
    fun movingIntoFullLocationIsRejectedAndConsumesNoFuelDieOrFreeMove() {
        val base = match(seed = 9101L)
        val mover = base.playerById("p1")!!.livingSurvivors().first()
        val prepared = giveFuel(fillWithOtherPlayers(base, DowBoard.HOSPITAL, 4), "p1").let { state ->
            state.copy(
                activePlayerIndex = 0,
                players = state.players.map { player ->
                    if (player.id == "p1") player.copy(freeMoves = 1) else player
                },
            )
        }
        assertEquals(4, prepared.occupiedSurvivorSpaces(DowBoard.HOSPITAL))
        assertEquals(4, DowEngine.survivorCapacityAt(DowBoard.HOSPITAL))

        val outcome = DowEngine.applyAction(
            prepared,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.MOVE,
                survivorId = mover.instanceId,
                destinationId = DowBoard.HOSPITAL,
                itemId = fuelCardId,
                autoPick = false,
            ),
            Random(1234L),
        )

        assertFalse("A full location must reject the move", outcome.accepted)
        assertTrue(outcome.errorMessage.orEmpty(), outcome.errorMessage.orEmpty().contains("full", ignoreCase = true))
        assertTrue(outcome.errorMessage.orEmpty(), outcome.errorMessage.orEmpty().contains("4/4"))

        val after = outcome.state.playerById("p1")!!
        assertEquals("Fuel must stay in hand", 1, after.hand.count { it == fuelCardId })
        assertEquals("A free move must not be spent", 1, after.freeMoves)
        assertEquals("No die may be consumed", prepared.playerById("p1")!!.dice, after.dice)
        assertEquals(prepared.playerById("p1")!!.unusedDice, after.unusedDice)
        assertEquals(DowBoard.COLONY_ID, after.survivorById(mover.instanceId)!!.locationId)
        assertFalse(after.survivorById(mover.instanceId)!!.movedThisTurn)
        assertFalse(outcome.state.colony.waste.contains(fuelCardId))
    }

    @Test
    fun fuelMoveIntoValidLocationConsumesCardAndMoves() {
        val base = giveFuel(match(seed = 9102L), "p1")
        val mover = base.playerById("p1")!!.livingSurvivors().first()
        val destination = DowBoard.HOSPITAL
        assertFalse(DowEngine.destinationIsFull(base, destination))

        val outcome = DowEngine.applyAction(
            base,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.MOVE,
                survivorId = mover.instanceId,
                destinationId = destination,
                itemId = fuelCardId,
                autoPick = false,
            ),
            Random(2222L),
        )

        assertTrue(outcome.errorMessage.orEmpty(), outcome.accepted)
        val after = outcome.state.playerById("p1")!!
        val moved = after.survivorById(mover.instanceId)!!
        assertEquals(destination, moved.locationId)
        assertTrue(moved.movedThisTurn)
        assertEquals("The fuel card must leave the hand", 0, after.hand.count { it == fuelCardId })
        assertTrue("The fuel card must reach the waste pile", outcome.state.colony.waste.contains(fuelCardId))
        assertEquals(0, after.freeMoves)
        assertTrue("Fuel travel must skip the Exposure roll", outcome.rolls.isEmpty())
    }

    @Test
    fun playingFuelWithNoLegalDestinationIsRejectedAndCardStaysInHand() {
        val base = giveFuel(fillWithOtherPlayers(match(seed = 9103L), DowBoard.HOSPITAL, 4), "p1")
        val mover = base.playerById("p1")!!.livingSurvivors().first()
        // Keep only the full Hospital in play: the Colony is the survivor's current location and
        // every other destination is unknown, so there is genuinely nowhere to travel.
        val prepared = base.copy(
            activePlayerIndex = 0,
            locations = mapOf(DowBoard.HOSPITAL to base.locations.getValue(DowBoard.HOSPITAL)),
        )
        val p1 = prepared.playerById("p1")!!
        assertTrue(
            "Precondition: no legal destination remains",
            DowEngine.legalMoveDestinations(prepared, p1, p1.survivorById(mover.instanceId)!!).isEmpty(),
        )

        val outcome = DowEngine.applyAction(
            prepared,
            DowAction(
                senderId = "p1",
                actionType = DowActionTypes.PLAY_ITEM,
                itemId = fuelCardId,
                targetSurvivorId = mover.instanceId,
                autoPick = false,
            ),
            Random(3333L),
        )

        assertFalse("Playing fuel with nowhere to travel must be rejected", outcome.accepted)
        assertTrue(
            outcome.errorMessage.orEmpty(),
            outcome.errorMessage.orEmpty().contains("fuel card was not spent", ignoreCase = true),
        )
        val after = outcome.state.playerById("p1")!!
        assertEquals("The card must stay in hand", 1, after.hand.count { it == fuelCardId })
        assertEquals(0, after.freeMoves)
        assertFalse(outcome.state.colony.waste.contains(fuelCardId))
        assertEquals(DowBoard.COLONY_ID, after.survivorById(mover.instanceId)!!.locationId)
        assertFalse(after.survivorById(mover.instanceId)!!.movedThisTurn)
    }

    @Test
    fun legalTravelWithNoPreselectedSurvivorUsesFirstLivingSurvivor() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        vm.setCrossroadsEnabled(false)
        // Huang Fen (Warring Colonies) cannot move without Fuel, and random setup can deal him
        // as the first living survivor; exclude that set so this no-preselection travel path
        // always tests a survivor who can make an ordinary move.
        vm.toggleSet(DowSet.WARRING_COLONIES)
        vm.startPassAndPlayMatch(
            overrideSeats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
        )

        val state = requireNotNull(vm.uiState.value.gameState) { "Match did not start" }
        val viewer = requireNotNull(state.playerById(vm.uiState.value.viewingPlayerId))
        assertNull("Nothing is preselected", vm.uiState.value.selectedSurvivorId)
        val acting = viewer.livingSurvivors().first()
        val destination = DowEngine.legalMoveDestinations(state, viewer, acting).firstOrNull()
        assertNotNull("Precondition: a legal travel destination exists", destination)

        vm.moveSelected(destination!!)

        val after = requireNotNull(vm.uiState.value.gameState)
        val moved = requireNotNull(after.playerById(viewer.id)!!.survivorById(acting.instanceId))
        assertEquals(destination, moved.locationId)
        assertTrue("The first living survivor must be the one that travelled", moved.movedThisTurn)
    }
}
