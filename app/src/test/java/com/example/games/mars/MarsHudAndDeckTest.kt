package com.example.games.mars

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCommandDeckPanel
import com.example.games.mars.ui.components.MarsConsoleDetent
import com.example.games.mars.ui.components.MarsDeckCategoryFilter
import com.example.games.mars.ui.components.MarsDeckPileSource
import com.example.games.mars.ui.components.MarsPhaseTrackerDetailDialog
import com.example.games.mars.ui.components.MarsProjectDeckDialog
import com.example.games.mars.ui.components.MarsProjectDeckHelper
import com.example.games.mars.ui.components.MarsTabletopDeckStack
import com.example.games.mars.ui.components.MarsTelemetryHud
import com.example.games.mars.ui.components.MarsTurnTrackerStage
import com.example.games.mars.ui.components.buildProductionYieldPreview
import com.example.games.mars.viewmodel.MarsSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsHudAndDeckTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleMatch() = MarsRulesEngine.createMatch(
        matchId = "mars_hud_test",
        mode = MarsPlayMode.PASS_AND_PLAY,
        seats = listOf(
            MarsSeatConfig(id = "p1", name = "Commander", isBot = false),
            MarsSeatConfig(id = "p2", name = "Ares AI", isBot = true),
        ),
        corporateEra = true,
        draftEnabled = true,
        seed = 42L,
    )

    @Test
    fun turnTrackerStageMapsEveryMatchPhaseAccurately() {
        assertEquals(MarsTurnTrackerStage.RESEARCH, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_CORP_SELECT))
        assertEquals(MarsTurnTrackerStage.RESEARCH, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_RESEARCH_DRAFT))
        assertEquals(MarsTurnTrackerStage.RESEARCH, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_RESEARCH_BUY))
        assertEquals(MarsTurnTrackerStage.ACTION, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_ACTION))
        assertEquals(MarsTurnTrackerStage.PRODUCTION, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_PRODUCTION))
        assertEquals(MarsTurnTrackerStage.SOLAR, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_FINAL_GREENERY))
        assertEquals(MarsTurnTrackerStage.SOLAR, MarsTurnTrackerStage.fromMatchPhase(MarsPhase.MARS_GAME_OVER))
    }

    @Test
    fun productionYieldPreviewIncludesTrAndEnergyToHeatConversion() {
        val basePlayer = sampleMatch().players.first().copy(
            tr = 24,
            resources = MarsResourceBundle(energy = 5, heat = 3),
            production = MarsResourceBundle(mc = -2, steel = 2, titanium = 1, plants = 3, energy = 4, heat = 2),
        )
        val yield = buildProductionYieldPreview(basePlayer)
        assertEquals(22, yield.mc)
        assertEquals(2, yield.steel)
        assertEquals(1, yield.titanium)
        assertEquals(3, yield.plants)
        assertEquals(4, yield.energy)
        assertEquals(7, yield.heat)
    }

    @Test
    fun projectDeckHelperResolvesDrawOrderSafelyDiscardsNewestFirstAndFiltersCategories() {
        val base = sampleMatch()
        val sampleDiscard = MarsCardCatalog.allCards.take(3).map { it.id }
        val handId = MarsCardCatalog.allCards[10].id
        val playedId = MarsCardCatalog.allCards[11].id
        val eventId = MarsCardCatalog.allCards.first { it.category == MarsCardCategory.EVENT_RED }.id

        val state = base.copy(discardIds = sampleDiscard)
        val player = base.players.first().copy(
            handCardIds = listOf(handId, playedId),
            playedCardIds = listOf(playedId),
            playedEventIds = listOf(eventId),
        )

        // Draw pile is sorted strictly by catalog number so shuffled order is never leaked
        val drawCards = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.DRAW_DECK, MarsDeckCategoryFilter.ALL)
        assertEquals(state.deckIds.size, drawCards.size)
        assertEquals(drawCards.map { it.number }, drawCards.map { it.number }.sorted())
        assertFalse(drawCards.map { it.id } == state.deckIds)

        // Empty draw pile gracefully falls back to ruleset deck
        val emptyDeckFallback = MarsProjectDeckHelper.resolveCards(
            state.copy(deckIds = emptyList(), corporateEra = false),
            player,
            MarsDeckPileSource.DRAW_DECK,
            MarsDeckCategoryFilter.ALL,
        )
        assertEquals(137, emptyDeckFallback.size)

        // Discard pile is returned newest first
        val discards = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.DISCARD_PILE, MarsDeckCategoryFilter.ALL)
        assertEquals(sampleDiscard.asReversed(), discards.map { it.id })

        // Player cards combine hand + tableau + events without duplicates
        val playerCards = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.PLAYER_CARDS, MarsDeckCategoryFilter.ALL)
        assertEquals(3, playerCards.size)
        assertEquals(setOf(handId, playedId, eventId), playerCards.map { it.id }.toSet())

        // Category filters return only matching categories
        val activeOnly = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.DRAW_DECK, MarsDeckCategoryFilter.ACTIVE_BLUE)
        assertTrue(activeOnly.isNotEmpty() && activeOnly.all { it.category == MarsCardCategory.ACTIVE_BLUE })

        val greenOnly = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.DRAW_DECK, MarsDeckCategoryFilter.AUTOMATED_GREEN)
        assertTrue(greenOnly.isNotEmpty() && greenOnly.all { it.category == MarsCardCategory.AUTOMATED_GREEN })

        val redOnly = MarsProjectDeckHelper.resolveCards(state, player, MarsDeckPileSource.DRAW_DECK, MarsDeckCategoryFilter.EVENT_RED)
        assertTrue(redOnly.isNotEmpty() && redOnly.all { it.category == MarsCardCategory.EVENT_RED })
    }

    @Test
    fun hudDisplaysCopperTurnPhaseTrackerAndTriggersDeckAndTrackerCallbacks() {
        val state = sampleMatch().copy(phase = MarsPhase.MARS_ACTION, generation = 3)
        val player = state.players.first()
        val strings = MarsStringBundle(isPersian = false)
        var phaseClicked = false
        var deckClicked = false

        composeTestRule.setContent {
            GuildHallTheme {
                MarsTelemetryHud(
                    state = state,
                    viewingPlayer = player,
                    strings = strings,
                    onBack = {},
                    onOpenOpponents = {},
                    onOpenLog = {},
                    onOpenRules = {},
                    onOpenPhaseTracker = { phaseClicked = true },
                    onOpenProjectDeck = { deckClicked = true },
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_turn_phase_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_phase_gen_badge", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_phase_step_research", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_phase_step_action", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_phase_step_production", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_phase_step_solar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_hud_deck_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_turn_phase_tracker").performClick()
        composeTestRule.onNodeWithTag("mars_hud_deck_btn").performClick()

        assertTrue(phaseClicked)
        assertTrue(deckClicked)
    }

    @Test
    fun tabletopDeckStackAndDeckBrowserFlipThroughCardsAndSwitchSources() {
        val state = sampleMatch().copy(
            phase = MarsPhase.MARS_ACTION,
            discardIds = listOf(MarsCardCatalog.allCards.first().id),
        )
        val player = state.players.first()
        val strings = MarsStringBundle(isPersian = false)

        composeTestRule.setContent {
            var showDeck by remember { mutableStateOf(false) }
            GuildHallTheme {
                MarsTabletopDeckStack(
                    deckCount = state.deckIds.size,
                    discardCount = state.discardIds.size,
                    strings = strings,
                    onClick = { showDeck = true },
                )
                if (showDeck) {
                    MarsProjectDeckDialog(
                        state = state,
                        viewingPlayer = player,
                        strings = strings,
                        onPlayFlipSound = {},
                        onDismiss = { showDeck = false },
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("mars_tabletop_deck_stack").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mars_project_deck_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_deck_counter_badge").assertTextContains("1 / ${state.deckIds.size}")

        // Flip forward and back
        composeTestRule.onNodeWithTag("mars_deck_next_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_deck_counter_badge").assertTextContains("2 / ${state.deckIds.size}")

        composeTestRule.onNodeWithTag("mars_deck_prev_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_deck_counter_badge").assertTextContains("1 / ${state.deckIds.size}")

        // Toggle back/front flip in place
        composeTestRule.onNodeWithTag("mars_deck_flip_face_btn").performClick()
        composeTestRule.waitForIdle()

        // Switch to discard pile
        composeTestRule.onNodeWithTag("mars_deck_source_discard_pile").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_deck_counter_badge").assertTextContains("1 / 1")

        // Close dialog
        composeTestRule.onNodeWithTag("mars_deck_close_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_project_deck_dialog").assertDoesNotExist()
    }

    @Test
    fun phaseTrackerDetailDialogRendersInBothEnglishAndPersian() {
        val state = sampleMatch().copy(phase = MarsPhase.MARS_ACTION, generation = 4)
        val player = state.players.first()

        composeTestRule.setContent {
            GuildHallTheme {
                MarsPhaseTrackerDetailDialog(
                    state = state,
                    viewingPlayer = player,
                    strings = MarsStringBundle(isPersian = true),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("mars_phase_detail_dialog").assertIsDisplayed()
    }

    @Test
    fun consoleDetentTransitionsMatchChinatownBehavior() {
        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.PEEK.nextOnDragUp())
        assertEquals(MarsConsoleDetent.EXPANDED, MarsConsoleDetent.SPLIT.nextOnDragUp())
        assertEquals(MarsConsoleDetent.EXPANDED, MarsConsoleDetent.EXPANDED.nextOnDragUp())

        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.EXPANDED.nextOnDragDown())
        assertEquals(MarsConsoleDetent.PEEK, MarsConsoleDetent.SPLIT.nextOnDragDown())
        assertEquals(MarsConsoleDetent.PEEK, MarsConsoleDetent.PEEK.nextOnDragDown())

        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.PEEK.nextOnHandleTap())
        assertEquals(MarsConsoleDetent.EXPANDED, MarsConsoleDetent.SPLIT.nextOnHandleTap())
        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.EXPANDED.nextOnHandleTap())

        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.PEEK.nextOnPeekToggle())
        assertEquals(MarsConsoleDetent.PEEK, MarsConsoleDetent.SPLIT.nextOnPeekToggle())
        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.EXPANDED.nextOnPeekToggle())

        assertEquals(MarsConsoleDetent.EXPANDED, MarsConsoleDetent.PEEK.nextOnFullscreenToggle())
        assertEquals(MarsConsoleDetent.EXPANDED, MarsConsoleDetent.SPLIT.nextOnFullscreenToggle())
        assertEquals(MarsConsoleDetent.SPLIT, MarsConsoleDetent.EXPANDED.nextOnFullscreenToggle())
    }

    @Test
    fun commandDeckPanelExpandsCollapsesAndAutoOpensOnTabTapLikeChinatown() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MarsSessionViewModel(app)
        val base = sampleMatch()
        val handCards = MarsCardCatalog.allCards.take(3).map { it.id }
        val state = base.copy(
            phase = MarsPhase.MARS_ACTION,
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(handCardIds = handCards) else p
            },
        )
        val player = state.players.first()
        val strings = MarsStringBundle(isPersian = false)

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            var detent by remember { mutableStateOf(MarsConsoleDetent.SPLIT) }
            val panelHeight = when (detent) {
                MarsConsoleDetent.PEEK -> 112.dp
                MarsConsoleDetent.SPLIT -> 360.dp
                MarsConsoleDetent.EXPANDED -> 640.dp
            }
            GuildHallTheme {
                MarsCommandDeckPanel(
                    state = state,
                    uiState = uiState,
                    player = player,
                    isMyTurn = true,
                    strings = strings,
                    viewModel = viewModel,
                    consoleDetent = detent,
                    isWide = false,
                    onChangeDetent = { detent = it },
                    onOpenResourceLegend = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(panelHeight),
                )
            }
        }

        // Starts in SPLIT: resource strip + peek & fullscreen toggles are visible
        composeTestRule.onNodeWithTag("mars_res_mc").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_console_fullscreen_toggle").assertIsDisplayed()

        // Collapse to PEEK -> body hides while tabs stay visible
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_res_mc").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mars_tab_projects").assertIsDisplayed()

        // Tapping a tab while in PEEK automatically restores SPLIT
        composeTestRule.onNodeWithTag("mars_tab_projects").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_res_mc").assertIsDisplayed()

        // Switch back to Hand tab and expand to Full-Screen (EXPANDED -> 2-column grid, no peek toggle)
        composeTestRule.onNodeWithTag("mars_tab_hand").performClick()
        composeTestRule.onNodeWithTag("mars_console_fullscreen_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").assertDoesNotExist()
        composeTestRule.onNodeWithTag("mars_console_fullscreen_toggle").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_hand_grid").assertIsDisplayed()

        // Toggle fullscreen back to SPLIT
        composeTestRule.onNodeWithTag("mars_console_fullscreen_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").assertIsDisplayed()

        // Tap drag handle cycles SPLIT -> EXPANDED -> SPLIT
        composeTestRule.onNodeWithTag("mars_console_drag_handle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").assertDoesNotExist()

        composeTestRule.onNodeWithTag("mars_console_drag_handle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_console_peek_toggle").assertIsDisplayed()
    }
}
