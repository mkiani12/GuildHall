package com.example.games.risk

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.preparation.PreparationPhase
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.viewmodel.RiskSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RiskPreparedLaunchRegressionTest {

    @Test
    fun preparedColorDraftSurvivesLaunchingThePassAndPlayMatch() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        // Make all three default seats human so the draft is fully synchronous.
        vm.togglePassAndPlaySeatBot("rp2")
        vm.togglePassAndPlaySeatBot("rp3")
        // Give each seat a distinct lobby color before the draft.
        vm.cyclePassAndPlaySeatColor("rp2")
        vm.cyclePassAndPlaySeatColor("rp3")
        vm.setPreparationStageEnabled(true)
        vm.startPassAndPlayMatch()

        var guard = 0
        while (vm.uiState.value.activePreparation?.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && guard++ < 20) {
            val pending = vm.uiState.value.activePreparation!!.seats.any {
                !it.isBot && it.currentRoundRoll == null && it.seatId in vm.uiState.value.activePreparation!!.activeBrackets.flatMap { b -> b.seatIds }
            }
            if (!pending) {
                // Roll tied bracket seat-by-seat.
                val prep = vm.uiState.value.activePreparation!!
                val ids = prep.activeBrackets.flatMap { it.seatIds }
                ids.forEach { vm.rollPreparationDie(it) }
            } else {
                vm.rollAllPendingPreparationDice()
            }
        }

        var picks = 0
        while (picks++ < 10) {
            val prep = vm.uiState.value.activePreparation ?: break
            if (prep.phaseEnum() != PreparationPhase.COLOR_DRAFT) break
            val pickerId = prep.activePickerSeatId ?: break
            val color = prep.selectableColorsFor(pickerId).first().colorIndex
            vm.pickPreparationColor(pickerId, color)
        }

        val finalPrep = vm.uiState.value.activePreparation
        assertNotNull("Draft should reach ORDER_REVEAL", finalPrep)
        assertEquals(PreparationPhase.ORDER_REVEAL, finalPrep!!.phaseEnum())
        val expectedColors = finalPrep.seats.associate { it.seatId to it.chosenColorIndex!! }
        val ownershipBefore = vm.uiState.value.gameState!!.territories.mapValues { it.value.ownerId }

        vm.launchPreparedMatch()
        assertNull(vm.uiState.value.activePreparation)
        val state = vm.uiState.value.gameState
        assertNotNull("Game should be live", state)
        assertEquals(3, state!!.players.size)
        expectedColors.forEach { (seatId, color) ->
            assertEquals("Color for $seatId was scrambled", color, state.playerById(seatId)!!.colorIndex)
        }
        assertEquals(expectedColors.size, state.players.map { it.colorIndex }.toSet().size)
        assertEquals("Board ownership should stay on the same map", ownershipBefore, state.territories.mapValues { it.value.ownerId })
        assertEquals(true, state.battleLog.any { it.id.startsWith("log_prep_") })

        val roundTrip = com.example.games.risk.engine.RiskStateCodec.stateFromJson(
            com.example.games.risk.engine.RiskStateCodec.stateToJson(state)
        )!!
        expectedColors.forEach { (seatId, color) ->
            assertEquals("JSON color for $seatId", color, roundTrip.playerById(seatId)!!.colorIndex)
        }
        val firestoreMap = com.example.games.risk.engine.RiskStateCodec.encodeStateToFirestoreMap(state)
        val firestoreRoundTrip = com.example.games.risk.engine.RiskStateCodec.decodeStateFromFirestoreMap(
            sessionId = state.sessionId,
            turnNumber = state.turnNumber,
            phase = state.phase,
            revision = state.revision,
            map = firestoreMap,
        )!!
        expectedColors.forEach { (seatId, color) ->
            assertEquals("Firestore color for $seatId", color, firestoreRoundTrip.playerById(seatId)!!.colorIndex)
        }
    }

    @Test
    fun preparedColorDraftWithBotsSurvivesLaunchingTheMatch() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        vm.setPreparationStageEnabled(true)
        vm.startPassAndPlayMatch()

        var guard = 0
        while (vm.uiState.value.activePreparation?.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && guard++ < 30) {
            vm.rollAllPendingPreparationDice()
        }
        guard = 0
        while (guard++ < 30) {
            val prep = vm.uiState.value.activePreparation ?: break
            if (prep.phaseEnum() != PreparationPhase.COLOR_DRAFT) break
            val picker = prep.seats.firstOrNull { it.seatId == prep.activePickerSeatId }
            if (picker?.isBot == true) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
            } else {
                vm.pickPreparationColor(
                    picker!!.seatId,
                    prep.selectableColorsFor(picker.seatId).first().colorIndex,
                )
            }
        }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))

        val finalPrep = vm.uiState.value.activePreparation
        assertNotNull("Draft should reach ORDER_REVEAL", finalPrep)
        assertEquals(PreparationPhase.ORDER_REVEAL, finalPrep!!.phaseEnum())
        val expectedColors = finalPrep.seats.associate { it.seatId to it.chosenColorIndex!! }
        val boardBeforeLaunch = vm.uiState.value.gameState!!
        val ownershipBefore = boardBeforeLaunch.territories.mapValues { it.value.ownerId }
        expectedColors.forEach { (seatId, color) ->
            assertEquals("Live board preview for $seatId", color, boardBeforeLaunch.playerById(seatId)!!.colorIndex)
        }

        vm.launchPreparedMatch()
        val state = vm.uiState.value.gameState!!
        expectedColors.forEach { (seatId, color) ->
            assertEquals("Color for $seatId was scrambled", color, state.playerById(seatId)!!.colorIndex)
        }
        assertEquals("Board ownership should stay on the same map", ownershipBefore, state.territories.mapValues { it.value.ownerId })
        assertEquals(true, state.battleLog.any { it.id.startsWith("log_prep_") })
    }

    @Test
    fun staticRevisedDraftPreviewMatchesTheLaunchedChartBoard() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        vm.togglePassAndPlaySeatBot("rp2")
        vm.togglePassAndPlaySeatBot("rp3")
        vm.setVictoryMode(RiskVictoryMode.REVISED_COMMAND_ROOM)
        vm.setRevisedStaticSetup(true)
        vm.setPreparationStageEnabled(true)
        vm.startPassAndPlayMatch()

        var guard = 0
        while (vm.uiState.value.activePreparation?.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && guard++ < 20) {
            val prep = vm.uiState.value.activePreparation!!
            val pending = prep.seats.any {
                !it.isBot && it.currentRoundRoll == null &&
                    it.seatId in prep.activeBrackets.flatMap { b -> b.seatIds }
            }
            if (!pending) {
                prep.activeBrackets.flatMap { it.seatIds }.forEach { vm.rollPreparationDie(it) }
            } else {
                vm.rollAllPendingPreparationDice()
            }
        }

        // Every commander confirms a legal selectable color (own lobby color) while the
        // reserved-color rule keeps the other waiting seats' colors untouched.
        while (true) {
            val prep = vm.uiState.value.activePreparation ?: break
            if (prep.phaseEnum() != PreparationPhase.COLOR_DRAFT) break
            val pickerId = prep.activePickerSeatId ?: break
            val color = prep.selectableColorsFor(pickerId).firstOrNull()?.colorIndex ?: break
            vm.pickPreparationColor(pickerId, color)
        }

        val revealPrep = vm.uiState.value.activePreparation
        assertNotNull("Draft should reach ORDER_REVEAL", revealPrep)
        assertEquals(PreparationPhase.ORDER_REVEAL, revealPrep!!.phaseEnum())
        val revealBoard = vm.uiState.value.gameState!!
        val revealOwners = revealBoard.territories.mapValues { it.value.ownerId to it.value.armies }
        val revealColors = revealBoard.players.map { it.id to it.colorIndex }
        val revealOrder = revealBoard.players.map { it.id }
        val revealCapitals = revealBoard.capitals

        vm.launchPreparedMatch()
        val launched = vm.uiState.value.gameState!!
        assertEquals("Turn order should not change at Start", revealOrder, launched.players.map { it.id })
        assertEquals("Colors should not change at Start", revealColors, launched.players.map { it.id to it.colorIndex })
        assertEquals("Static chart territories should not move at Start", revealOwners, launched.territories.mapValues { it.value.ownerId to it.value.armies })
        assertEquals("Static chart capitals should not move at Start", revealCapitals, launched.capitals)

        val blueSlotOwner = launched.players.first { it.colorIndex == 2 }
        assertEquals(1, blueSlotOwner.cards.size)
    }

    @Test
    fun fullSixSeatLobbySwapsColorsInsteadOfIgnoringTheTap() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        vm.addPassAndPlaySeat()
        vm.addPassAndPlaySeat()
        vm.addPassAndPlaySeat()
        val before = vm.uiState.value.passAndPlaySeats
        assertEquals(6, before.size)
        assertEquals(6, before.map { it.colorIndex }.toSet().size)

        val first = before.first()
        val nextColor = (first.colorIndex + 1) % 6
        val swapPartnerId = before.first { it.colorIndex == nextColor }.id
        vm.cyclePassAndPlaySeatColor(first.id)
        val after = vm.uiState.value.passAndPlaySeats
        assertEquals(nextColor, after.first { it.id == first.id }.colorIndex)
        assertEquals(first.colorIndex, after.first { it.id == swapPartnerId }.colorIndex)
        assertEquals(6, after.map { it.colorIndex }.toSet().size)

        // Cycling again keeps rotating without ever duplicating a color.
        vm.cyclePassAndPlaySeatColor(first.id)
        val again = vm.uiState.value.passAndPlaySeats
        assertEquals(6, again.map { it.colorIndex }.toSet().size)
        assertEquals(
            before.map { it.id }.toSet(),
            again.map { it.id }.toSet(),
        )
    }
    @Test
    fun preparedOverrideLaunchKeepsDraftedOrderForStaticRevisedSetup() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        vm.setVictoryMode(RiskVictoryMode.REVISED_COMMAND_ROOM)
        vm.setRevisedStaticSetup(true)
        val finalSeats = listOf(
            LobbySeat("p3", "Commander C", 2, ready = true, host = false, avatarId = 2, isBot = false),
            LobbySeat("p2", "Commander B", 1, ready = true, host = false, avatarId = 1, isBot = false),
            LobbySeat("p1", "Commander A", 0, ready = true, host = true, avatarId = 0, isBot = false),
        )
        vm.startPassAndPlayMatch(overrideSeats = finalSeats)
        val launched = vm.uiState.value.gameState
        assertNotNull(launched)
        assertEquals(RiskPhase.REINFORCE.name, launched!!.phase)
        assertEquals(listOf("p3", "p2", "p1"), launched.players.map { it.id })
        assertEquals(listOf(2, 1, 0), launched.players.map { it.colorIndex })
        assertTrue(launched.players.first().reinforcementsRemaining > 0)
        // p3 drafted Cobalt (BLUE chart slot), which carries the single printed starting card.
        assertEquals(1, launched.playerById("p3")!!.cards.size)
    }

}
