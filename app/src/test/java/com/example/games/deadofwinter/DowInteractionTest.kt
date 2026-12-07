package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPendingExile
import com.example.games.deadofwinter.model.DowPendingSearch
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.DowVictoryType
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w915dp-h412dp-xxhdpi")
class DowInteractionTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val application: Application = ApplicationProvider.getApplicationContext()

    @Suppress("UNCHECKED_CAST")
    private fun setState(vm: DowSessionViewModel, state: DowUiState) {
        val field = DowSessionViewModel::class.java.getDeclaredField("_uiState")
        field.isAccessible = true
        (field.get(vm) as MutableStateFlow<DowUiState>).value = state
    }

    private fun humanState(seed: Int = 1): com.example.games.deadofwinter.model.DowGameState =
        DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p0", "Reza", 0, isBot = false),
                LobbySeat("p1", "Mina", 1, isBot = false),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.IMPROVEMENTS.name, DowModule.BANDITS.name),
                variants = listOf(DowVariant.BETRAYAL.name),
                scenarioId = "home_sweet_home",
                crossroadsEnabled = true,
            ),
            random = Random(seed),
        )

    private fun render(vm: DowSessionViewModel, onExit: () -> Unit = {}) {
        composeRule.setContent {
            val ui by vm.uiState.collectAsState()
            GuildHallTheme {
                DowMatchWorkspaceScreen(
                    uiState = ui,
                    nearbyState = com.example.core.multiplayer.nearby.NearbyConnectionUiState(),
                    strings = DowStrings(false),
                    viewModel = vm,
                    soundEnabled = true,
                    onToggleSound = {},
                    onExitToHub = onExit,
                )
            }
        }
    }

    @Test
    fun endTurnAdvancesToTheNextHuman() {
        val vm = DowSessionViewModel(application)
        val state = humanState(2)
        val activeId = state.activePlayer()!!.id
        setState(
            vm,
            DowUiState(
                localPlayerId = activeId,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = activeId,
            ),
        )
        render(vm)
        composeRule.onNodeWithText("End Turn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        // Unspent action dice make the deck ask for a second tap before the turn ends.
        composeRule.onNodeWithText("End Turn").performClick()
        composeRule.waitForIdle()
        val next = vm.uiState.value.gameState
        assertTrue(next != null)
        assertTrue(next!!.activePlayer()!!.id != activeId || next.phaseEnum() == DowPhase.COLONY_PHASE)
    }

    @Test
    fun handAndCrisisDialogsOpen() {
        val vm = DowSessionViewModel(application)
        val state = humanState(3)
        val activeId = state.activePlayer()!!.id
        setState(
            vm,
            DowUiState(
                localPlayerId = activeId,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = activeId,
            ),
        )
        render(vm)
        composeRule.onNodeWithText("Item").performClick()
        composeRule.onNodeWithText("Hand & Equipment").assertIsDisplayed()
    }

    @Test
    fun crossroadsStoryCanBeResolved() {
        val vm = DowSessionViewModel(application)
        val base = humanState(4)
        val active = base.activePlayer()!!
        val card = DowContent.crossroads.first { it.triggerType.name == "START_TURN" }
        val state = base.copy(
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = card.id,
                playerId = active.id,
                triggeredByAction = "START_TURN",
            ),
            drawnCrossroadsId = card.id,
        )
        setState(
            vm,
            DowUiState(
                localPlayerId = active.id,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = active.id,
            ),
        )
        render(vm)
        composeRule.onNodeWithText(card.titleEn).assertIsDisplayed()
        composeRule.onAllNodesWithText("Choose")[0].performClick()
        composeRule.waitForIdle()
        assertNull(vm.uiState.value.gameState?.activeCrossroads)
    }

    @Test
    fun pendingSearchShowsCardsAndKeepsOne() {
        val vm = DowSessionViewModel(application)
        val base = humanState(5)
        val active = base.activePlayer()!!
        val survivor = active.livingSurvivors().first()
        val drawn = base.locations.values.first { it.itemDeck.isNotEmpty() }.itemDeck.take(2)
        val state = base.copy(
            pendingSearch = DowPendingSearch(
                playerId = active.id,
                survivorId = survivor.instanceId,
                locationId = base.locations.keys.first(),
                drawnItemIds = drawn,
                noiseAdded = 0,
            ),
        )
        setState(
            vm,
            DowUiState(
                localPlayerId = active.id,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = active.id,
            ),
        )
        render(vm)
        composeRule.onNodeWithText("Search result").assertIsDisplayed()
        val handBefore = active.hand.size
        // The drawer lifts a card on the first tap and keeps it on the second.
        composeRule.onAllNodesWithText(DowContent.itemById(drawn.first())!!.name)[0].performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText(DowContent.itemById(drawn.first())!!.name)[0].performClick()
        composeRule.waitForIdle()
        assertNull(vm.uiState.value.gameState?.pendingSearch)
        assertEquals(handBefore + 1, vm.uiState.value.gameState?.playerById(active.id)?.hand?.size)
    }

    @Test
    fun pendingBiteCanBeAnsweredWithoutSoftLock() {
        val vm = DowSessionViewModel(application)
        val base = humanState(9)
        val active = base.activePlayer()!!
        val source = active.livingSurvivors().first()
        val withBite = DowEngine.beginBiteSpread(base, active.id, source.instanceId)
        val pending = withBite.pendingBite
        assertNotNull("Expected a spread candidate at the colony", pending)
        val waiting = pending!!.waitingForPlayerId ?: pending.targetPlayerId
        setState(
            vm,
            DowUiState(
                localPlayerId = waiting,
                localDisplayName = base.playerById(waiting)?.name ?: "Reza",
                gameState = withBite,
                viewingPlayerId = waiting,
            ),
        )
        vm.chooseBiteSpread(DowBiteChoice.KILL)
        assertNull(vm.uiState.value.gameState?.pendingBite)
    }

    @Test
    fun exileVoteDialogCastsNoVote() {
        val vm = DowSessionViewModel(application)
        val base = humanState(6)
        val voter = base.players.first()
        val target = base.players.last()
        val state = base.copy(
            pendingExile = DowPendingExile(
                targetPlayerId = target.id,
                initiatorId = target.id,
                votes = emptyMap(),
                waitingFor = listOf(voter.id),
            ),
        )
        setState(
            vm,
            DowUiState(
                localPlayerId = voter.id,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = voter.id,
            ),
        )
        render(vm)
        composeRule.onNodeWithText("KEEP THEM").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        val after = vm.uiState.value.gameState
        assertTrue(after != null)
        assertTrue(after!!.pendingExile == null || after.pendingExile?.votes?.isNotEmpty() == true)
    }

    @Test
    fun victoryOverlayAppearsAtGameOver() {
        val vm = DowSessionViewModel(application)
        val base = humanState(7)
        val winner = base.players.first()
        val state = base.copy(
            phase = DowPhase.GAME_OVER.name,
            victoryType = DowVictoryType.MAIN_OBJECTIVE.name,
            winnerIds = listOf(winner.id),
            victoryTitleEn = "The Colony Endures",
            victorySummaryEn = "The colony survived.",
            victoryTitleFa = "کلنی دوام می‌آورد",
            victorySummaryFa = "کلنی زنده ماند.",
        )
        var exited = false
        setState(
            vm,
            DowUiState(
                localPlayerId = winner.id,
                localDisplayName = winner.name,
                gameState = state,
                viewingPlayerId = winner.id,
            ),
        )
        render(vm) { exited = true }
        composeRule.onNodeWithText("The Colony Endures").assertIsDisplayed()
        composeRule.onNodeWithText("Return to Hall").performClick()
        assertTrue(exited)
    }

    @Test
    fun boardZoomControlsAndHudRender() {
        val vm = DowSessionViewModel(application)
        val state = humanState(8)
        val active = state.activePlayer()!!
        setState(
            vm,
            DowUiState(
                localPlayerId = active.id,
                localDisplayName = "Reza",
                gameState = state,
                viewingPlayerId = active.id,
            ),
        )
        render(vm)
        composeRule.onNodeWithTag("dead_of_winter_board").assertIsDisplayed()
        composeRule.onAllNodesWithText("THE COLONY")[0].assertIsDisplayed()
        composeRule.onNodeWithText("+").performClick()
        composeRule.onNodeWithText("−").performClick()
        composeRule.onNodeWithText("FIT").performClick()
    }
}
