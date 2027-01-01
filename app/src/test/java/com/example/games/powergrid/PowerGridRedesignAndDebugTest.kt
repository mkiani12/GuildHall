package com.example.games.powergrid

import android.app.Application
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.debug.PowerGridDebug
import com.example.games.powergrid.debug.PowerGridDebugScenarios
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.ui.screens.PowerGridMatchScreen
import com.example.games.powergrid.ui.screens.PowerGridSetupScreen
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class PowerGridRedesignAndDebugTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setUp() {
        PowerGridDebug.clear()
        PowerGridDebug.setEnabled(true)
    }

    @After
    fun tearDown() {
        PowerGridDebug.clear()
    }

    @Test
    fun usaBoardHas42ConnectedCitiesSixRegionsAndAbundantAmericanCoal() {
        val spec = PowerGridMapCatalog.specFor(PowerGridMap.USA)
        val graph = PowerGridMapGraph.forMap(PowerGridMap.USA)

        assertEquals(42, graph.cities.size)
        assertEquals(6, spec.regions.size)
        spec.regions.forEach { region ->
            val count = graph.cities.count { it.regionIndex == region.index }
            assertEquals("USA region ${region.nameEn} must have 7 cities", 7, count)
        }
        graph.cities.forEach { city ->
            val minDegree = if (city.id == "usa_miami") 1 else 2
            assertTrue("USA city ${city.id} degree >= $minDegree", graph.neighbors(city.id).size >= minDegree)
        }
        assertTrue("USA printed costs <= 28", graph.edges.all { it.baseCost in 1..28 })

        // Abundant American Coal: brackets 1..4 hold 4 coal each -> 28 starting coal total
        assertEquals(1, spec.rules.coalExtraLowSlotCapacity)
        assertEquals(2, spec.rules.coalEarlyReplenishBonus)
        val usaMatch = PowerGridDebugScenarios.freshDebugMatch(PowerGridMap.USA, seed = 2026L)
        val coalSlots = usaMatch.resourceSlots[PowerGridResource.COAL].orEmpty()
        for (price in 1..4) {
            assertEquals("USA bracket $price should start with 4 coal", 4, coalSlots[price])
        }
        assertEquals(28, coalSlots.values.sum())

        // Replenishment: USA gets +2 coal bonus in Steps 1–2, standard rate in Step 3
        val usaStep1Counts = PowerGridMarket.replenishCounts(PowerGridMap.USA, playerCount = 4, step = 1, fabledCard = null)
        val germanyStep1Counts = PowerGridMarket.replenishCounts(PowerGridMap.GERMANY, playerCount = 4, step = 1, fabledCard = null)
        assertEquals(
            "USA Step 1 coal refill should be +2 over Germany",
            germanyStep1Counts[PowerGridResource.COAL]!! + 2,
            usaStep1Counts[PowerGridResource.COAL]!!,
        )
        val usaStep2Counts = PowerGridMarket.replenishCounts(PowerGridMap.USA, playerCount = 4, step = 2, fabledCard = null)
        val germanyStep2Counts = PowerGridMarket.replenishCounts(PowerGridMap.GERMANY, playerCount = 4, step = 2, fabledCard = null)
        assertEquals(
            "USA Step 2 coal refill should be +2 over Germany",
            germanyStep2Counts[PowerGridResource.COAL]!! + 2,
            usaStep2Counts[PowerGridResource.COAL]!!,
        )
        val usaStep3Counts = PowerGridMarket.replenishCounts(PowerGridMap.USA, playerCount = 4, step = 3, fabledCard = null)
        val germanyStep3Counts = PowerGridMarket.replenishCounts(PowerGridMap.GERMANY, playerCount = 4, step = 3, fabledCard = null)
        assertEquals(
            "USA Step 3 coal refill matches standard Step 3 rate",
            germanyStep3Counts[PowerGridResource.COAL]!!,
            usaStep3Counts[PowerGridResource.COAL]!!,
        )
    }

    @Test
    fun germanyStep3NuclearPhaseOutStopsUraniumRefillWhilePreservingExistingStock() {
        val germanyRules = PowerGridMapCatalog.specFor(PowerGridMap.GERMANY).rules
        assertTrue("Germany must enable Step-3 nuclear phase-out", germanyRules.uraniumStep3PhaseOut)

        val partialUranium = PowerGridResource.entries.associateWith { res ->
            if (res == PowerGridResource.URANIUM) {
                mapOf(1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 6 to 0, 7 to 0, 8 to 0, 10 to 0, 12 to 1, 14 to 1, 16 to 1)
            } else {
                (1..8).associateWith { 0 }
            }
        }
        // Step 2 refills uranium normally
        val step2Counts = PowerGridMarket.replenishCounts(PowerGridMap.GERMANY, playerCount = 4, step = 2, fabledCard = null)
        assertTrue("Germany Step 2 uranium replenish > 0", (step2Counts[PowerGridResource.URANIUM] ?: 0) > 0)
        val step2Refill = PowerGridMarket.replenish(partialUranium, step2Counts, germanyRules)
        assertTrue(
            "Germany Step 2 must still refill uranium",
            step2Refill[PowerGridResource.URANIUM]!!.values.sum() > partialUranium[PowerGridResource.URANIUM]!!.values.sum(),
        )

        // Step 3 stops uranium refilling while keeping existing stock intact
        val step3Counts = PowerGridMarket.replenishCounts(PowerGridMap.GERMANY, playerCount = 4, step = 3, fabledCard = null)
        assertEquals("Germany Step 3 uranium replenish must be 0", 0, step3Counts[PowerGridResource.URANIUM])
        val step3Refill = PowerGridMarket.replenish(partialUranium, step3Counts, germanyRules)
        assertEquals(
            "Germany Step 3 must not refill uranium",
            partialUranium[PowerGridResource.URANIUM]!!.values.sum(),
            step3Refill[PowerGridResource.URANIUM]!!.values.sum(),
        )
        assertEquals(1, step3Refill[PowerGridResource.URANIUM]!![12])

        // USA does NOT phase out uranium in Step 3
        val usaRules = PowerGridMapCatalog.specFor(PowerGridMap.USA).rules
        assertFalse(usaRules.uraniumStep3PhaseOut)
        val usaStep3Counts = PowerGridMarket.replenishCounts(PowerGridMap.USA, playerCount = 4, step = 3, fabledCard = null)
        assertTrue("USA Step 3 continues uranium refilling", (usaStep3Counts[PowerGridResource.URANIUM] ?: 0) > 0)
        val usaStep3Refill = PowerGridMarket.replenish(partialUranium, usaStep3Counts, usaRules)
        assertTrue(
            "USA Step 3 increases uranium stock",
            usaStep3Refill[PowerGridResource.URANIUM]!!.values.sum() > partialUranium[PowerGridResource.URANIUM]!!.values.sum(),
        )
    }

    @Test
    fun fullPlaythroughGermanyFromStartToFinishWithDebugModeEnabled() {
        runFullDebugPlaythrough(PowerGridMap.GERMANY, seed = 41001L)
    }

    @Test
    fun fullPlaythroughUsaFromStartToFinishWithDebugModeEnabled() {
        runFullDebugPlaythrough(PowerGridMap.USA, seed = 52002L)
    }

    private fun runFullDebugPlaythrough(map: PowerGridMap, seed: Long) {
        PowerGridDebug.clear()
        PowerGridDebug.setEnabled(true)

        val seats = listOf(
            PowerGridSeatConfig("p0", "Engineer", 0, 0xFFE53935L, isBot = true, botLevel = 2),
            PowerGridSeatConfig("p1", "Turbine", 6, 0xFF1E88E5L, isBot = true, botLevel = 2),
            PowerGridSeatConfig("p2", "Volta", 12, 0xFF43A047L, isBot = true, botLevel = 2),
        )
        var state = PowerGridEngine.createMatch(
            matchId = "debug_e2e_${map.id}",
            seed = seed,
            map = map,
            modules = emptySet(),
            seats = seats,
        )
        PowerGridDebug.checkInvariants(state, "start_${map.id}")

        var actions = 0
        var sawAuction = false
        var sawBuy = false
        var sawBuild = false
        var sawBureaucracy = false
        var reachedStep2 = false

        while (state.phase != PowerGridPhase.GAME_OVER && actions < 1600) {
            when (state.phase) {
                PowerGridPhase.AUCTION -> sawAuction = true
                PowerGridPhase.BUY_RESOURCES -> sawBuy = true
                PowerGridPhase.BUILD_NETWORK -> sawBuild = true
                PowerGridPhase.BUREAUCRACY -> sawBureaucracy = true
                PowerGridPhase.GAME_OVER -> Unit
            }
            if (state.step >= 2) reachedStep2 = true

            val actorId = PowerGridBotAi.currentActorId(state)
                ?: error("No active actor on ${map.id} at R${state.round} ${state.phase}")
            val actor = state.playerById(actorId)!!
            var chosen = PowerGridSmartBotEngine.chooseAction(state)
            var result = chosen?.let { PowerGridEngine.applyAction(state, it) }
            if (result == null || !result.ok) {
                chosen = PowerGridSessionViewModel.computeSafeFallbackBotAction(state, actor)
                    ?: error("No legal fallback on ${map.id} at R${state.round} ${state.phase}")
                result = PowerGridEngine.applyAction(state, chosen)
            }
            PowerGridDebug.logAction(state, chosen!!, result, "test_e2e_${map.id}")
            assertTrue("Action must succeed on ${map.id}: ${result.error}", result.ok)
            state = result.state
            actions++
            if (actions % 25 == 0) {
                PowerGridDebug.checkInvariants(state, "tick_${map.id}_$actions")
            }
        }

        val finalIssues = PowerGridDebug.checkInvariants(state, "end_${map.id}")
        assertEquals("${map.id} match must reach GAME_OVER (actions=$actions)", PowerGridPhase.GAME_OVER, state.phase)
        assertEquals(3, state.finalScores.size)
        assertTrue("${map.id} should visit all 4 phases", sawAuction && sawBuy && sawBuild && sawBureaucracy)
        assertTrue("${map.id} should reach Step 2+", reachedStep2)
        assertTrue("${map.id} must finish with zero invariant issues: $finalIssues", finalIssues.isEmpty())
        assertTrue("${map.id} debug issue list must remain empty: ${PowerGridDebug.issues.value}", PowerGridDebug.issues.value.isEmpty())
        assertTrue("${map.id} debug log ring buffer should record gameplay", PowerGridDebug.snapshot().size >= 20)
    }

    @Test
    fun uiRendersUsaBoardOnBoardResourceTrackAndExpandedDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PowerGridSessionViewModel(app)
        vm.debugLoadState(PowerGridDebugScenarios.build(PowerGridDebugScenarios.USA_FUEL)!!)

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                PowerGridMatchScreen(
                    uiState = vm.uiState.value,
                    viewModel = vm,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("powergrid_germany_board").assertIsDisplayed()
        composeRule.onNodeWithTag("powergrid_onboard_resource_track").assertIsDisplayed()

        // Tap Expand on the on-board Resource Market track
        composeRule.onNodeWithTag("powergrid_resource_track_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("powergrid_expanded_resource_dialog").assertIsDisplayed()
    }

    @Test
    fun uiOpensDebugPanelAndStepsActionOnGermany() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PowerGridSessionViewModel(app)
        vm.debugLoadState(PowerGridDebugScenarios.freshDebugMatch(PowerGridMap.GERMANY, seed = 777L))
        val beforeActions = vm.uiState.value.matchState!!.actionCounter

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                PowerGridMatchScreen(
                    uiState = vm.uiState.value,
                    viewModel = vm,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("powergrid_debug_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("powergrid_debug_panel").assertIsDisplayed()

        composeRule.onNodeWithTag("powergrid_debug_tab_autoplay").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("powergrid_debug_step_action").performClick()
        composeRule.waitForIdle()

        val afterActions = vm.uiState.value.matchState!!.actionCounter
        assertTrue("Stepping 1 debug action should advance actionCounter ($beforeActions -> $afterActions)", afterActions > beforeActions)
    }

    @Test
    fun lobbyExposesBothGermanyAndUsaMapChoices() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = PowerGridSessionViewModel(app)

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                PowerGridSetupScreen(
                    uiState = vm.uiState.value,
                    onSelectMapPack = vm::selectMapPack,
                    onSelectMap = vm::selectMap,
                    onToggleModule = vm::toggleModule,
                    onSelectAllModules = vm::selectAllModules,
                    onClearModules = vm::clearModules,
                    onSetFabledCardId = vm::setFabledCardId,
                    onSetPlayerCount = vm::setPlayerCount,
                    onUpdateSeatName = vm::updateSeatName,
                    onToggleSeatBot = vm::toggleSeatBot,
                    onCycleSeatBotDifficulty = vm::cycleSeatBotDifficulty,
                    onSetSeatBotLevel = vm::setSeatBotLevel,
                    onStartMatch = {},
                    onOpenTutorial = {},
                    onBack = {},
                    onResumeSavedMatch = {},
                    onDiscardSavedMatch = {},
                )
            }
        }
        composeRule.waitForIdle()

        if (composeRule.onAllNodesWithTag("powergrid_map_usa").fetchSemanticsNodes().isEmpty()) {
            composeRule.onNodeWithTag("powergrid_lobby_settings_summary").performClick()
            composeRule.waitForIdle()
        }
        composeRule.onNodeWithTag("powergrid_map_germany").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("powergrid_map_usa").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertEquals(PowerGridMap.USA, vm.uiState.value.selectedMap)
    }
}
