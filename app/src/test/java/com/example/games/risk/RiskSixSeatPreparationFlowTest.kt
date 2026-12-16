package com.example.games.risk

import android.app.Application
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.core.preparation.PreparationPhase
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
class RiskSixSeatPreparationFlowTest {

    @Test
    fun sixSeatDraftKeepsChosenColorTurnOrderFooterAndMapOwnershipThroughLaunch() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = RiskSessionViewModel(app)
        vm.addPassAndPlaySeat()
        vm.addPassAndPlaySeat()
        vm.addPassAndPlaySeat()
        assertEquals(6, vm.uiState.value.passAndPlaySeats.size)
        vm.setPreparationStageEnabled(true)
        vm.startPassAndPlayMatch()

        val prepBefore = vm.uiState.value.activePreparation
        assertNotNull(prepBefore)
        assertNotNull(vm.uiState.value.gameState)
        val boardBefore = vm.uiState.value.gameState!!
        val coloredRegionsBefore = boardBefore.territories.mapValues { (_, t) ->
            t.ownerId?.let { boardBefore.playerById(it)?.colorIndex }
        }

        // Resolve the dice roll-off (including any tie brackets).
        var guard = 0
        while (vm.uiState.value.activePreparation?.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && guard++ < 40) {
            val prep = vm.uiState.value.activePreparation!!
            val pendingHumans = prep.seats.filter {
                !it.isBot && prep.canSeatRoll(it.seatId)
            }
            if (pendingHumans.isNotEmpty()) {
                pendingHumans.forEach { vm.rollPreparationDie(it.seatId) }
            } else {
                // Let bot roll timers fire.
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(400))
                val updated = vm.uiState.value.activePreparation!!
                if (updated.phaseEnum() == PreparationPhase.DICE_ROLL_OFF && updated.seats.none {
                        !it.isBot && updated.canSeatRoll(it.seatId)
                    }) {
                    // Tied bots need another round; advance their timers.
                    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(800))
                }
            }
        }

        var prep = vm.uiState.value.activePreparation!!
        assertEquals(PreparationPhase.COLOR_DRAFT, prep.phaseEnum())
        val human = prep.seats.first { !it.isBot }
        var humanPickedColor: Int? = null
        var picks = 0
        while (vm.uiState.value.activePreparation?.phaseEnum() == PreparationPhase.COLOR_DRAFT && picks++ < 30) {
            val cur = vm.uiState.value.activePreparation!!
            val active = cur.activePickerSeatId ?: break
            val picker = cur.seatById(active) ?: break
            if (picker.isBot) {
                shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
                if (vm.uiState.value.activePreparation?.revision == cur.revision) {
                    // Safety: bot may not have scheduled; nudge timers.
                    shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(500))
                    if (vm.uiState.value.activePreparation?.revision == cur.revision) break
                }
            } else {
                // Human deliberately drafts another commander's current lobby color when possible.
                val available = cur.availableColors()
                val chosen = available.firstOrNull { it.colorIndex != picker.initialColorIndex }
                    ?: available.first()
                if (active == human.seatId && humanPickedColor == null) {
                    humanPickedColor = chosen.colorIndex
                }
                vm.pickPreparationColor(active, chosen.colorIndex)
            }
        }

        prep = vm.uiState.value.activePreparation!!
        assertEquals(PreparationPhase.ORDER_REVEAL, prep.phaseEnum())
        val expectedColors = prep.seats.associate { it.seatId to it.chosenColorIndex!! }
        assertEquals("All six colors must be unique", 6, expectedColors.values.toSet().size)
        humanPickedColor?.let { chosen ->
            assertEquals("Human must own the color they picked", chosen, expectedColors[human.seatId])
        }

        val reveal = vm.uiState.value.gameState!!
        val expectedOrder = prep.seatsInFinalTurnOrder().map { it.seatId }
        assertEquals("Roster/footer order must match first player to last player", expectedOrder, reveal.players.map { it.id })
        expectedOrder.forEachIndexed { idx, seatId ->
            assertEquals("Turn order #${idx + 1}", prep.seatById(seatId)!!.finalTurnOrder, idx + 1)
            assertEquals("Color for $seatId at reveal", expectedColors[seatId], reveal.playerById(seatId)!!.colorIndex)
        }
        assertEquals(
            "Map color distribution must not change",
            coloredRegionsBefore,
            reveal.territories.mapValues { (_, t) ->
                t.ownerId?.let { reveal.playerById(it)?.colorIndex }
            },
        )
        assertTrue("Footer order must match final turn order", expectedOrder == reveal.players.map { it.id })

        val expectedBeforeLaunch = reveal.players.map { it.id to it.colorIndex }
        val ownershipReveal = reveal.territories.mapValues { it.value.ownerId }
        vm.launchPreparedMatch()
        assertNull(vm.uiState.value.activePreparation)
        val launched = vm.uiState.value.gameState!!
        assertEquals("Turn order must not shift at launch", expectedBeforeLaunch, launched.players.map { it.id to it.colorIndex })
        assertEquals("Map ownership/colors must not shift at launch", ownershipReveal, launched.territories.mapValues { it.value.ownerId })
        assertEquals(
            "Map color distribution must not shift at launch",
            coloredRegionsBefore,
            launched.territories.mapValues { (_, t) ->
                t.ownerId?.let { launched.playerById(it)?.colorIndex }
            },
        )
        expectedColors.forEach { (seatId, color) ->
            assertEquals("Launched color for $seatId", color, launched.playerById(seatId)!!.colorIndex)
        }
    }
}
