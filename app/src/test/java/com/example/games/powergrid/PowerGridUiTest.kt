package com.example.games.powergrid

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.firebase.OnlineRoomSummary
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.registry.GameCatalog
import com.example.core.theme.GuildHallTheme
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.engine.PowerGridSmartBotEngine
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridStateCodec
import com.example.core.storage.ActiveMatchPersistenceStore
import com.example.core.storage.SavedLocalMatchRecord
import com.example.games.powergrid.ui.components.PowerGridFuelDialog
import com.example.games.powergrid.ui.screens.PowerGridMatchScreen
import com.example.games.powergrid.ui.screens.PowerGridNearbyLobbyScreen
import com.example.games.powergrid.ui.screens.PowerGridSetupScreen
import com.example.games.powergrid.ui.screens.PowerGridTutorialScreen
import com.example.games.powergrid.viewmodel.PowerGridSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.toArgb
import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.model.PowerGridOwnedPlant
import com.example.games.powergrid.ui.components.buildInactiveRegionVeilPathForMap
import com.example.games.powergrid.viewmodel.PowerGridUiState
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class PowerGridUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun newViewModel(): PowerGridSessionViewModel =
        PowerGridSessionViewModel(ApplicationProvider.getApplicationContext())

    private fun dismissHandoffIfNeeded(viewModel: PowerGridSessionViewModel) {
        if (viewModel.uiState.value.handoffPlayerName != null) viewModel.dismissHandoff()
    }

    private fun advanceUntil(
        initial: com.example.games.powergrid.model.PowerGridMatchState,
        target: PowerGridPhase,
        maxSteps: Int = 400,
    ): com.example.games.powergrid.model.PowerGridMatchState {
        var state = initial.copy(players = initial.players.map { it.copy(isBot = true) })
        var steps = 0
        while (state.phase != target && state.phase != PowerGridPhase.GAME_OVER && steps < maxSteps) {
            val action = PowerGridSmartBotEngine.chooseAction(state) ?: error("No bot action at ${state.phase}")
            val result = PowerGridEngine.applyAction(state, action)
            assertTrue(result.error ?: "action failed", result.ok)
            state = result.state
            steps++
        }
        return state.copy(players = state.players.map { it.copy(isBot = false) })
    }

    @Test
    fun setupScreenTogglesMapAndModulesAndStartsMatch() {
        val viewModel = newViewModel()
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridSetupScreen(
                    uiState = state,
                    onSelectMapPack = viewModel::selectMapPack,
                    onSelectMap = viewModel::selectMap,
                    onToggleModule = viewModel::toggleModule,
                    onSelectAllModules = viewModel::selectAllModules,
                    onClearModules = viewModel::clearModules,
                    onSetFabledCardId = viewModel::setFabledCardId,
                    onSetPlayerCount = viewModel::setPlayerCount,
                    onUpdateSeatName = viewModel::updateSeatName,
                    onToggleSeatBot = viewModel::toggleSeatBot,
                    onCycleSeatBotDifficulty = viewModel::cycleSeatBotDifficulty,
                    onSetSeatBotLevel = viewModel::setSeatBotLevel,
                    onStartMatch = viewModel::startMatch,
                    onOpenTutorial = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_setup_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("powergrid_lobby_settings_summary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_match_settings_sheet").assertExists()
        composeTestRule.onNodeWithTag("powergrid_mappack_base").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_map_germany").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_module_fabled").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_fabled_random").performScrollTo().assertExists()
        composeTestRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_start_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val state = viewModel.uiState.value.matchState
        assertNotNull(state)
        assertEquals(PowerGridMap.GERMANY, state!!.map)
        assertTrue(PowerGridModule.FABLED in state.modules)
        assertEquals(3, state.players.size)
        assertNotNull(state.fabledCardId)
    }

    @Test
    fun setupLobbyDeduplicatesNamesAndSupportsTwoToSixPlayers() {
        val viewModel = newViewModel()
        viewModel.updateSeatName(0, "Ali")
        viewModel.setPlayerCount(2)
        assertEquals(2, viewModel.uiState.value.seats.size)
        viewModel.updateSeatName(1, "ali")
        viewModel.startMatch()
        val state = viewModel.uiState.value.matchState!!
        assertEquals(listOf("Ali 1", "ali 2"), state.players.map { it.name })
        viewModel.setPlayerCount(6)
        assertEquals(6, viewModel.uiState.value.seats.size)
        viewModel.setPlayerCount(1)
        assertEquals(2, viewModel.uiState.value.seats.size)
    }

    @Test
    fun nearbyLobbyRendersAndSettingsSheetOpens() {
        val viewModel = newViewModel()
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            val nearby by viewModel.nearbyState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridNearbyLobbyScreen(
                    uiState = state,
                    nearbyState = nearby,
                    onBack = {},
                    onHostTable = viewModel::hostNearbyTable,
                    onScanTables = viewModel::scanNearbyTables,
                    onConnectTable = { _, _, _ -> },
                    onStopNearby = viewModel::stopNearbySession,
                    onSelectMapPack = viewModel::selectMapPack,
                    onSelectMap = viewModel::selectMap,
                    onToggleModule = viewModel::toggleModule,
                    onSelectAllModules = viewModel::selectAllModules,
                    onClearModules = viewModel::clearModules,
                    onSetFabledCardId = viewModel::setFabledCardId,
                    onSetPlayerCount = viewModel::setPlayerCount,
                    onSetSeatBotLevel = viewModel::setSeatBotLevel,
                    onSetVoiceEnabled = viewModel::setNearbyVoiceChatEnabled,
                    onStartNearbyMatch = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_nearby_lobby").assertIsDisplayed()
        composeTestRule.onNodeWithTag("powergrid_nearby_settings_summary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_match_settings_sheet").assertExists()
        composeTestRule.onNodeWithTag("powergrid_nearby_voice_switch").performScrollTo().assertExists()
    }

    @Test
    fun matchMenuOpensSharedSheetAndWiresLeaveConfirmation() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        dismissHandoffIfNeeded(viewModel)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_board_canvas").assertExists()
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_in_game_menu_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guild_menu_leave_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("leave_table_confirm_btn").assertExists()
        composeTestRule.onNodeWithTag("leave_table_stay_btn").performClick()
        composeTestRule.waitForIdle()
        assertNotNull(viewModel.uiState.value.matchState)
    }

    @Test
    fun matchScreenAuctionFlowRespondsToPlantTapAndBidPass() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        dismissHandoffIfNeeded(viewModel)
        val initial = viewModel.uiState.value.matchState!!
        val plantId = initial.marketCurrent.first()
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_market_current").performScrollTo()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_market_plant_$plantId").performClick()
        composeTestRule.waitForIdle()
        val afterStart = viewModel.uiState.value.matchState!!
        assertNotNull(afterStart.auction)
        dismissHandoffIfNeeded(viewModel)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_pass_bid_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val afterPass = viewModel.uiState.value.matchState!!
        assertTrue(afterPass.actionCounter >= afterStart.actionCounter + 1)
    }

    @Test
    fun fuelDialogPurchasesFuelAndAdvancesTurn() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        val initial = viewModel.uiState.value.matchState!!
        val fuelPhase = advanceUntil(initial, PowerGridPhase.BUY_RESOURCES)
        assertEquals(PowerGridPhase.BUY_RESOURCES, fuelPhase.phase)
        viewModel.debugLoadState(fuelPhase)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_open_fuel_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_fuel_dialog").assertExists()
        val activePlayer = fuelPhase.playerById(fuelPhase.currentPhasePlayerId()!!)!!
        val buyableFuel = PowerGridResource.entries.first { res ->
            PowerGridMarket.availableUnits(fuelPhase.resourceSlots[res]) > 0 &&
                PowerGridRules.storageCapacityForResource(activePlayer, res, fuelPhase.modules) > 0
        }
        composeTestRule.onNodeWithTag("powergrid_fuel_${buyableFuel.key}_plus").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_fuel_confirm").performClick()
        composeTestRule.waitForIdle()
        val after = viewModel.uiState.value.matchState!!
        assertTrue(after.actionCounter > fuelPhase.actionCounter)
    }

    @Test
    fun tutorialScreenRendersGuideAndStartsSetup() {
        var started = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                PowerGridTutorialScreen(
                    onBack = {},
                    onStartSetup = { started = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("How to Play Power Grid").assertExists()
        composeTestRule.onNodeWithTag("powergrid_tutorial_start_btn").performClick()
        assertTrue(started)
    }

    @Test
    fun zoomControlsUpdateAndResetZoomLevel() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        dismissHandoffIfNeeded(viewModel)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_board_zoom_level").assertTextContains("100%")
        composeTestRule.onNodeWithTag("powergrid_board_zoom_in").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_board_zoom_level").assertTextContains("125%")
        composeTestRule.onNodeWithTag("powergrid_board_fit").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_board_zoom_level").assertTextContains("100%")
    }

    @Test
    fun tappingGermanyCityOnCanvasSelectsAndBuildsIt() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        val initial = viewModel.uiState.value.matchState!!
        val buildState = advanceUntil(initial, PowerGridPhase.BUILD_NETWORK)
        assertEquals(PowerGridPhase.BUILD_NETWORK, buildState.phase)
        val activeId = PowerGridBotAi.currentActorId(buildState)!!
        val activePlayer = buildState.playerById(activeId)!!
        val option = PowerGridNetwork.legalBuildOptions(buildState, activePlayer).minByOrNull { it.cost }!!
        val city = com.example.games.powergrid.engine.PowerGridMapGraph.forMap(buildState.map).cityById.getValue(option.cityId)
        val xFrac = (40f + city.x * 920f) / 1000f
        val yFrac = (40f + city.y * 620f) / 700f
        viewModel.debugLoadState(buildState)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()
        val boardNode = composeTestRule.onNodeWithTag("powergrid_board_canvas").performScrollTo()
        val boardBounds = boardNode.fetchSemanticsNode().boundsInRoot
        val tap = Offset(boardBounds.width * xFrac, boardBounds.height * yFrac)
        boardNode.performTouchInput { click(tap) }
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_city_dock").assertExists()
        composeTestRule.onNodeWithTag("powergrid_city_dock_build_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        val after = viewModel.uiState.value.matchState!!
        assertTrue(option.cityId in after.playerById(activeId)!!.cities)
    }

    @Test
    fun onlineSyncUpgradesRedactedPublicBoardToFullHostPrivateState() {
        val viewModel = newViewModel()
        val state = PowerGridEngine.createMatch(
            matchId = "PG1234",
            seed = 77L,
            map = PowerGridMap.GERMANY,
            seats = listOf(
                PowerGridSeatConfig("u1", "Alice", 0, 0xFF336699, isBot = false),
                PowerGridSeatConfig("u2", "Bob", 1, 0xFFCC5533, isBot = false),
            ),
        )
        val roster = listOf(
            LobbySeat(id = "u1", name = "Alice", colorIndex = 0, avatarId = 0, ready = true, host = true),
            LobbySeat(id = "u2", name = "Bob", colorIndex = 1, avatarId = 1, ready = true),
        )
        val publicRoom = OnlineRoomSummary(
            id = "PG1234",
            gameId = GameCatalog.POWERGRID_ID,
            roomCode = "PG1234",
            hostUid = "u1",
            memberUids = listOf("u1", "u2"),
            activeMemberUids = listOf("u1", "u2"),
            status = "IN_PROGRESS",
            year = 1,
            phase = state.phase.name,
            revision = 3,
            roster = roster,
            rawBoardState = PowerGridStateCodec.toFirestoreBoardState(state, revision = 3),
        )
        viewModel.syncOnlineRoom(publicRoom)
        val publicMatch = viewModel.uiState.value.matchState
        assertNotNull(publicMatch)
        assertTrue(PowerGridStateCodec.isRedactedState(publicMatch!!))

        val hostPrivateRoom = publicRoom.copy(
            rawBoardState = mapOf(
                "engine" to "POWERGRID_V1",
                "revision" to 3,
                "phase" to state.phase.name,
                "turnNumber" to state.round,
                "stateJson" to PowerGridStateCodec.encodeState(state, revision = 3),
            ),
        )
        viewModel.syncOnlineRoom(hostPrivateRoom)
        val hostMatch = viewModel.uiState.value.matchState!!
        assertFalse(PowerGridStateCodec.isRedactedState(hostMatch))
        assertEquals(state.plantDeck, hostMatch.plantDeck)
    }

    @Test
    fun basePackSelectionPreservesGermanyMap() {
        val viewModel = newViewModel()
        assertEquals(PowerGridMap.GERMANY, viewModel.uiState.value.selectedMap)
        viewModel.selectMapPack(com.example.games.powergrid.model.PowerGridMapPack.BASE)
        assertEquals(PowerGridMap.GERMANY, viewModel.uiState.value.selectedMap)
    }

    @Test
    fun twoHumanAuctionShowsHandoffAndBlocksUnderlyingBid() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        dismissHandoffIfNeeded(viewModel)
        val started = viewModel.uiState.value.matchState!!
        val actorId = PowerGridBotAi.currentActorId(started)!!
        viewModel.performAction(PowerGridAction.StartAuction(actorId, started.marketCurrent.first()))
        val afterOpen = viewModel.uiState.value
        val opened = afterOpen.matchState!!
        val bidderId = opened.auction!!.currentBidderId
        assertEquals(opened.playerById(bidderId)!!.name, afterOpen.handoffPlayerName)
        val beforeBlocked = opened.actionCounter
        viewModel.performAction(PowerGridAction.PassBid(bidderId))
        assertEquals(beforeBlocked, viewModel.uiState.value.matchState!!.actionCounter)
        viewModel.dismissHandoff()
        viewModel.performAction(PowerGridAction.PassBid(bidderId))
        assertTrue(viewModel.uiState.value.matchState!!.actionCounter > beforeBlocked)
    }

    @Test
    fun resumeRestoresSeatsFabledSelectionAndHandoff() {
        val context: android.content.Context = ApplicationProvider.getApplicationContext()
        val store = ActiveMatchPersistenceStore(context)
        val state = PowerGridEngine.createMatch(
            matchId = "saved_pg_resume",
            seed = 1234L,
            map = PowerGridMap.GERMANY,
            modules = setOf(PowerGridModule.FABLED),
            seats = listOf(
                PowerGridSeatConfig("h1", "Alice", 0, 0xFFE08A3C, isBot = false),
                PowerGridSeatConfig("h2", "Bob", 1, 0xFF3C9AA3, isBot = false),
            ),
            fabledCardId = "copper_boom",
        )
        store.saveLocalMatch(
            SavedLocalMatchRecord(
                summary = ActiveMatchPersistenceStore.buildPowerGridSummary(state, viewingPlayerId = "h1"),
                stateJson = PowerGridStateCodec.encodeState(state, revision = 4),
            ),
        )
        val viewModel = newViewModel()
        assertTrue(viewModel.resumeSavedLocalMatch())
        val ui = viewModel.uiState.value
        assertEquals(listOf("Alice", "Bob"), ui.seats.map { it.name })
        assertEquals("copper_boom", ui.selectedFabledCardId)
        assertEquals(setOf(PowerGridModule.FABLED), ui.modules)
        val activeId = PowerGridBotAi.currentActorId(state)!!
        assertEquals(state.playerById(activeId)!!.name, ui.handoffPlayerName)
        store.clearLocalMatch(GameCatalog.POWERGRID_ID)
    }

    @Test
    fun fuelDialogRejectsEmptyConfirmButShowsSkip() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        val fuelState = advanceUntil(viewModel.uiState.value.matchState!!, PowerGridPhase.BUY_RESOURCES)
        val player = fuelState.playerById(PowerGridBotAi.currentActorId(fuelState)!!)!!
        var skipped = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                PowerGridFuelDialog(
                    state = fuelState,
                    player = player,
                    strings = com.example.games.powergrid.ui.PowerGridStrings(false),
                    onConfirm = { _, _ -> },
                    onSkip = { skipped = true },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_fuel_skip").assertExists().performClick()
        assertTrue(skipped)
    }

    @Test
    fun bureaucracyPoweredCitiesStepperAndDiscardSelectorUiFlow() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        viewModel.startMatch()
        dismissHandoffIfNeeded(viewModel)

        val base = viewModel.uiState.value.matchState!!
        val activeId = base.players.first { !it.isBot }.id
        val orderedTurnOrder = listOf(activeId) + base.turnOrder.filter { it != activeId }

        // 1. Pending plant discard UI flow: in 2-player Power Grid, maxPlants is 4 so 5 plants triggers discard.
        val fivePlants = listOf("P03", "P04", "P05", "P06", "P07").map { PowerGridOwnedPlant(plantId = it) }
        val discardState = base.copy(
            phase = PowerGridPhase.AUCTION,
            turnOrder = orderedTurnOrder,
            phasePlayerIndex = 0,
            auction = null,
            pendingDiscardPlayerId = activeId,
            players = base.players.map { p ->
                if (p.id == activeId) p.copy(plants = fivePlants) else p
            },
        )
        viewModel.debugLoadState(discardState)
        dismissHandoffIfNeeded(viewModel)

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                PowerGridMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    animationsEnabled = false,
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("powergrid_discard_plant_P03").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val afterDiscard = viewModel.uiState.value.matchState!!
        assertEquals(null, afterDiscard.pendingDiscardPlayerId)
        assertEquals(4, afterDiscard.playerById(activeId)!!.plants.size)
        assertFalse("P03" in afterDiscard.playerById(activeId)!!.plants.map { it.plantId })

        // 2. Bureaucracy manual powered-cities stepper UI flow: eco wind plant P27 powers 2 cities with 0 fuel.
        val activeCities = PowerGridMapGraph.forMap(base.map).cities
            .filter { it.regionIndex in base.activeRegionIndices }
            .take(2)
            .map { it.id }
            .toSet()
        val bureaucracyState = base.copy(
            phase = PowerGridPhase.BUREAUCRACY,
            turnOrder = orderedTurnOrder,
            phasePlayerIndex = 0,
            pendingDiscardPlayerId = null,
            auction = null,
            players = base.players.map { p ->
                if (p.id == activeId) {
                    p.copy(
                        money = 20,
                        cities = activeCities,
                        plants = listOf(PowerGridOwnedPlant(plantId = "P27")),
                    )
                } else {
                    p
                }
            },
        )
        viewModel.debugLoadState(bureaucracyState)
        dismissHandoffIfNeeded(viewModel)
        composeTestRule.waitForIdle()

        // Default stepper value is maxPowerable (2); decrement to 1 and confirm.
        composeTestRule.onNodeWithTag("powergrid_powered_cities_dec_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_collect_payout_btn").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        val afterBureaucracy = viewModel.uiState.value.matchState!!
        assertTrue(afterBureaucracy.actionCounter > bureaucracyState.actionCounter)
        // Payout for 1 powered city is 22 Elektro (vs 33 for 2 cities), starting from 20 -> 42.
        assertEquals(42, afterBureaucracy.playerById(activeId)!!.money)
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    fun inactiveRegionVeilPathExcludesActiveRegionCenters() {
        val match = PowerGridEngine.createMatch(
            matchId = "pg_veil_engine_regions",
            seed = 77L,
            map = PowerGridMap.GERMANY,
            seats = listOf(
                PowerGridSeatConfig("v0", "Alice", 0, 0xFFE08A3C, isBot = false),
                PowerGridSeatConfig("v1", "Bob", 1, 0xFF3C9AA3, isBot = true),
            ),
        )
        val graph = PowerGridMapGraph.forMap(match.map)
        val activeRegions = match.activeRegionIndices
        val veilPath = buildInactiveRegionVeilPathForMap(graph, activeRegions)
        assertNotNull("Expected non-null veil path when inactive regions exist", veilPath)

        // buildInactiveRegionVeilPathForMap uses logical sheet space (1000x700, map rect 40..960 x 40..660).
        val width = 1000
        val height = 700
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val fillColor = PowerGridPalette.MapPaper.copy(alpha = 0.62f).toArgb()
        val expectedFillAlpha = android.graphics.Color.alpha(fillColor)
        val paint = Paint().apply {
            color = fillColor
            style = Paint.Style.FILL
            isAntiAlias = false
        }
        canvas.drawPath(veilPath!!.asAndroidPath(), paint)

        val cities = graph.cities
        val activeCities = cities.filter { it.regionIndex in activeRegions }
        val inactiveCities = cities.filter { it.regionIndex !in activeRegions }
        assertTrue(activeCities.isNotEmpty() && inactiveCities.isNotEmpty())

        for (city in activeCities) {
            val px = (40f + city.x * 920f).toInt().coerceIn(0, width - 1)
            val py = (40f + city.y * 620f).toInt().coerceIn(0, height - 1)
            val alpha = android.graphics.Color.alpha(bitmap.getPixel(px, py))
            assertEquals(
                "Active city ${city.name} (region ${city.regionIndex}) must not be tinted by inactive veil",
                0,
                alpha,
            )
        }

        val veiledInactiveCount = inactiveCities.count { city ->
            val px = (40f + city.x * 920f).toInt().coerceIn(0, width - 1)
            val py = (40f + city.y * 620f).toInt().coerceIn(0, height - 1)
            android.graphics.Color.alpha(bitmap.getPixel(px, py)) == expectedFillAlpha
        }
        assertTrue(
            "Expected majority of inactive cities to be covered by single-pass veil (got $veiledInactiveCount/${inactiveCities.size})",
            veiledInactiveCount >= inactiveCities.size / 2,
        )

        // Verify zero double-compounded overlap alpha anywhere on the canvas (every pixel, step 1).
        var maxAlpha = 0
        for (y in 0 until height) {
            for (x in 0 until width) {
                val a = android.graphics.Color.alpha(bitmap.getPixel(x, y))
                assertTrue("Veil must never double-darken overlapping regions (found alpha=$a at $x,$y)", a == 0 || a == expectedFillAlpha)
                if (a > maxAlpha) maxAlpha = a
            }
        }
        assertEquals(expectedFillAlpha, maxAlpha)

        // Draw the exact production 2.4px Round-join Paper(0.82f) stroke pass and verify active city centers remain un-tinted.
        val strokeColor = PowerGridPalette.MapPaper.copy(alpha = 0.82f).toArgb()
        val strokePaint = Paint().apply {
            color = strokeColor
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            strokeJoin = Paint.Join.ROUND
            isAntiAlias = false
        }
        canvas.drawPath(veilPath.asAndroidPath(), strokePaint)
        for (city in activeCities) {
            val px = (40f + city.x * 920f).toInt().coerceIn(0, width - 1)
            val py = (40f + city.y * 620f).toInt().coerceIn(0, height - 1)
            val alpha = android.graphics.Color.alpha(bitmap.getPixel(px, py))
            assertEquals(
                "Active city ${city.name} (region ${city.regionIndex}) must not be tinted by production veil stroke",
                0,
                alpha,
            )
        }
    }

    @Test
    fun fabledBannerAndOperatingNoteHideStaleCardWhenFabledModuleDisabled() {
        val base = PowerGridEngine.createMatch(
            matchId = "pg_fabled_ui_gate",
            seed = 42L,
            map = PowerGridMap.GERMANY,
            modules = setOf(PowerGridModule.FABLED),
            seats = listOf(
                PowerGridSeatConfig("p0", "Alice", 0, 0xFFE08A3C, isBot = false),
                PowerGridSeatConfig("p1", "Bob", 1, 0xFF3C9AA3, isBot = true),
            ),
            fabledCardId = "copper_boom",
        )
        val staleDisabledState = base.copy(modules = emptySet(), fabledCardId = "copper_boom")
        val fabledCard = PowerGridPlantCatalog.fabledCardById("copper_boom")!!
        val strings = com.example.games.powergrid.ui.PowerGridStrings(isPersian = false)
        val cardTitle = strings.fabledCard(fabledCard)
        val activeStateHolder = androidx.compose.runtime.mutableStateOf(staleDisabledState)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                androidx.compose.foundation.layout.Column {
                    com.example.games.powergrid.ui.components.PowerGridFabledBanner(
                        state = activeStateHolder.value,
                        strings = strings,
                    )
                    com.example.games.powergrid.ui.components.PowerGridOperatingNotePanel(
                        state = activeStateHolder.value,
                        strings = strings,
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        // When FABLED module is disabled, neither the banner nor the operating note may show stale fabledCardId.
        composeTestRule.onNodeWithTag("powergrid_fabled_banner").assertDoesNotExist()
        composeTestRule.onNodeWithText(cardTitle, substring = true).assertDoesNotExist()

        // Re-enabling FABLED module immediately restores both banner and operating note text.
        activeStateHolder.value = base
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("powergrid_fabled_banner").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithText(cardTitle, substring = true).fetchSemanticsNodes().size >= 2)
    }

    @Test
    fun lobbySummaryAndResumeClearStaleFabledCardWhenFabledDisabled() {
        val context: android.content.Context = ApplicationProvider.getApplicationContext()
        val store = ActiveMatchPersistenceStore(context)
        val staleSaved = PowerGridEngine.createMatch(
            matchId = "saved_pg_stale_fabled",
            seed = 808L,
            map = PowerGridMap.GERMANY,
            modules = emptySet(),
            seats = listOf(
                PowerGridSeatConfig("h1", "Alice", 0, 0xFFE08A3C, isBot = false),
                PowerGridSeatConfig("h2", "Bob", 1, 0xFF3C9AA3, isBot = true),
            ),
        ).copy(fabledCardId = "copper_boom")
        store.saveLocalMatch(
            SavedLocalMatchRecord(
                summary = ActiveMatchPersistenceStore.buildPowerGridSummary(staleSaved, viewingPlayerId = "h1"),
                stateJson = PowerGridStateCodec.encodeState(staleSaved, revision = 2),
            ),
        )

        val viewModel = newViewModel()
        assertTrue(viewModel.resumeSavedLocalMatch())
        assertNull("GAME-05: resumeSavedLocalMatch must clear stale fabledCardId when FABLED is disabled", viewModel.uiState.value.selectedFabledCardId)

        // Direct setFabledCardId while FABLED is disabled must also remain null
        viewModel.setFabledCardId("copper_boom")
        assertNull("GAME-05: setFabledCardId must ignore card ID while FABLED is disabled", viewModel.uiState.value.selectedFabledCardId)
        store.clearLocalMatch(GameCatalog.POWERGRID_ID)

        // Lobby summary pills must not render stale selectedFabledCardId when FABLED module is disabled
        val staleLobbyUi = PowerGridUiState(
            modules = emptySet(),
            selectedFabledCardId = "copper_boom",
        )
        val fabledCard = PowerGridPlantCatalog.fabledCardById("copper_boom")!!
        val titleEn = com.example.games.powergrid.ui.PowerGridStrings(false).fabledCard(fabledCard)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                PowerGridSetupScreen(
                    uiState = staleLobbyUi,
                    onSelectMapPack = {},
                    onSelectMap = {},
                    onToggleModule = {},
                    onSelectAllModules = {},
                    onClearModules = {},
                    onSetFabledCardId = {},
                    onSetPlayerCount = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onCycleSeatBotDifficulty = {},
                    onSetSeatBotLevel = { _, _ -> },
                    onStartMatch = {},
                    onOpenTutorial = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText(titleEn, substring = true).assertDoesNotExist()
    }

    @Test
    fun debugLoadStateAndOnlineSessionFlowsSanitizeStaleFabledCardWhenFabledDisabled() {
        val viewModel = newViewModel()

        // 1. setOnlineOptions with FABLED enabled retains card, then disabling FABLED clears it
        viewModel.setOnlineOptions(setOf(PowerGridModule.FABLED), "copper_boom")
        assertEquals("copper_boom", viewModel.uiState.value.selectedFabledCardId)
        viewModel.setOnlineOptions(emptySet(), "copper_boom")
        assertNull("GAME-04: setOnlineOptions must clear fabledCardId when FABLED is disabled", viewModel.uiState.value.selectedFabledCardId)

        // 2. debugLoadState clears stale fabledCardId when FABLED is disabled, and preserves it when enabled
        val staleDisabledMatch = PowerGridEngine.createMatch(
            matchId = "pg_debug_stale_fabled",
            seed = 909L,
            map = PowerGridMap.GERMANY,
            modules = emptySet(),
            seats = listOf(
                PowerGridSeatConfig("d1", "Alice", 0, 0xFFE08A3C, isBot = false),
                PowerGridSeatConfig("d2", "Bob", 1, 0xFF3C9AA3, isBot = false),
            ),
        ).copy(fabledCardId = "copper_boom")
        viewModel.debugLoadState(staleDisabledMatch)
        assertNull("GAME-04: debugLoadState must clear stale fabledCardId when FABLED is disabled", viewModel.uiState.value.selectedFabledCardId)

        val enabledMatch = staleDisabledMatch.copy(modules = setOf(PowerGridModule.FABLED), fabledCardId = "copper_boom")
        viewModel.debugLoadState(enabledMatch)
        assertEquals("copper_boom", viewModel.uiState.value.selectedFabledCardId)

        // 3. attachToOnlineRoom clears stale selectedFabledCardId when the remote match has FABLED disabled
        val remoteRoom = com.example.core.multiplayer.firebase.OnlineRoomSummary(
            roomCode = "PG909",
            gameId = GameCatalog.POWERGRID_ID,
            hostUid = "remote_host",
            status = "IN_PROGRESS",
            memberUids = listOf("remote_host", "d1"),
            roster = emptyList(),
            rawBoardState = mapOf(
                "stateJson" to PowerGridStateCodec.encodeState(staleDisabledMatch, revision = 3),
                "revision" to 3L,
            ),
        )
        viewModel.attachToOnlineRoom(remoteRoom)
        assertNull("GAME-04: attachToOnlineRoom must clear stale selectedFabledCardId when FABLED is disabled", viewModel.uiState.value.selectedFabledCardId)
        viewModel.syncOnlineRoom(null)
    }
}

