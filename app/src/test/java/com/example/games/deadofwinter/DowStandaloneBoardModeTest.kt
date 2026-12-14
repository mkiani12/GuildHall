package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBotActionBeat
import com.example.games.deadofwinter.engine.DowBotActionKind
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowTabletopBoardAtlas
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowStandaloneBoardModeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun switchingToBoardModeHidesCommandDeckFooterAndShowsFloatingStandaloneTabletop() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
                LobbySeat("p3", "Quiet Bot", 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 313L, crossroadsEnabled = false),
            sessionId = "dow_standalone_board_workspace",
        ).copy(activeCrossroads = null)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = match,
                        selectedSurvivorId = match.players.first().livingSurvivors().first().instanceId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }

        // Switch from Colony Hub to standalone Board Mode
        composeTestRule.onNodeWithTag("dow_mode_outer_map_tab").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()

        // Old heavy bottom footer & redundant guidance strip are removed in Board Mode
        composeTestRule.onNodeWithTag("dow_command_deck").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_turn_guidance_strip").assertDoesNotExist()

        // Standalone board surface, orbit strip, Colony board, and floating dice/action dock are live
        composeTestRule.onNodeWithTag("dow_tabletop_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_board_survivor_orbit").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_board_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_board_floating_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_action_die_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_board_end_turn_btn").assertIsDisplayed()
    }

    @Test
    fun standaloneBoardOpensHandFanTableSheetAndDispatchesDirectBoardActions() {
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 414L, crossroadsEnabled = false),
            sessionId = "dow_standalone_board_direct",
        ).copy(activeCrossroads = null)

        val viewer = match.players.first()
        val firstSurvivor = viewer.livingSurvivors().first()
        var selectedDie = -1
        var movedDest: String? = null
        var crisisOpened = 0
        var endTurnCount = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowTabletopBoardAtlas(
                    state = match,
                    selectedSurvivorId = firstSurvivor.instanceId,
                    selectedLocationId = null,
                    strings = DowStrings(isPersian = false),
                    onSelectLocation = {},
                    onSelectSurvivor = {},
                    onOpenCrisis = { crisisOpened++ },
                    viewer = viewer,
                    isMyTurn = true,
                    selectedDieIndex = 0,
                    onSelectDie = { selectedDie = it },
                    onMoveSelected = { dest, _ -> movedDest = dest },
                    onEndTurn = { endTurnCount++ },
                )
            }
        }

        // Open Hand Fan Drawer right from the tabletop orbit strip
        composeTestRule.onNodeWithTag("dow_board_open_hand_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_board_hand_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_board_hand_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Open Objectives / Players / Log Dossier right from the tabletop orbit strip
        composeTestRule.onNodeWithTag("dow_board_open_table_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_board_table_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_board_sheet_tab_players").performClick()
        composeTestRule.onNodeWithTag("dow_board_sheet_tab_log").performClick()
        composeTestRule.onNodeWithTag("dow_board_table_close_btn").performClick()
        composeTestRule.waitForIdle()

        // Tap Crisis slot on the Colony Board
        composeTestRule.onNodeWithTag("dow_board_crisis_slot").assertIsDisplayed().performClick()
        assertEquals(1, crisisOpened)

        // Tap die & End Turn directly from floating capsule
        composeTestRule.onNodeWithTag("dow_action_die_0").performClick()
        assertEquals(-1, selectedDie)
        composeTestRule.onNodeWithTag("dow_board_end_turn_btn").performClick()
        assertEquals(1, endTurnCount)

        // Scroll to outer location row and tap direct travel button
        composeTestRule.onNodeWithTag("dow_tabletop_board").performScrollToKey("loc_row_0")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_board_travel_${DowBoard.POLICE}").assertIsDisplayed().performClick()
        assertEquals(DowBoard.POLICE, movedDest)
    }

    @Test
    fun notificationsFloatOverWorkspaceWithoutCausingScreenJump() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 515L, crossroadsEnabled = false),
            sessionId = "dow_zero_jump_toasts",
        ).copy(activeCrossroads = null)

        var currentUiState by mutableStateOf(
            DowUiState(
                localPlayerId = "p1",
                viewingPlayerId = "p1",
                gameState = match,
                selectedSurvivorId = match.players.first().livingSurvivors().first().instanceId,
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = currentUiState,
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    activeOnlineHostUid = null,
                    currentOnlineUid = null,
                    soundEnabled = true,
                    onToggleSound = {},
                    roomChatState = RoomChatUiState(),
                    onSendRoomChat = {},
                    onSetRoomChatOpen = {},
                    onClearRoomChatError = {},
                    onExitToHub = {},
                    onTerminateMatchAsHost = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        val baselineGuidanceTop = composeTestRule
            .onNodeWithTag("dow_turn_guidance_strip")
            .getUnclippedBoundsInRoot().top.value
        val baselineTabsTop = composeTestRule
            .onNodeWithTag("dow_mode_colony_hub_tab")
            .getUnclippedBoundsInRoot().top.value

        // Show banner toast, bot stage banner, and exposure roll strip simultaneously
        currentUiState = currentUiState.copy(
            bannerMessage = "Search needs a die of 3+. The selected die is 1.",
            activeBotBeat = DowBotActionBeat(
                id = 77L,
                kind = DowBotActionKind.MOVE,
                actorId = "p2",
                actorName = "Winter Bot",
                actorAvatarId = 1,
                actorColorIndex = 1,
                actorIsBot = true,
                headlineEn = "Winter Bot moved to Police Station",
                headlineFa = "ربات به کلانتری رفت",
                detailEn = "Rolled exposure die",
                detailFa = "تاس درمعرض‌بودن انداخت",
                originLocationId = DowBoard.COLONY_ID,
                destinationLocationId = DowBoard.POLICE,
                exposureFace = DowExposureFace.BLANK.name,
                durationMs = 1_400L,
            ),
            lastRolls = listOf(
                DowDiceRoll(
                    label = "Exposure",
                    face = DowExposureFace.FROSTBITE.name,
                ),
            ),
        )
        composeTestRule.waitForIdle()

        // All three notifications render in the floating layer
        composeTestRule.onNodeWithTag("dow_banner_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_bot_action_stage_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_strip").assertIsDisplayed()

        // Underlying screen layout coordinates MUST remain completely unchanged (0dp jump)
        val afterGuidanceTop = composeTestRule
            .onNodeWithTag("dow_turn_guidance_strip")
            .getUnclippedBoundsInRoot().top.value
        val afterTabsTop = composeTestRule
            .onNodeWithTag("dow_mode_colony_hub_tab")
            .getUnclippedBoundsInRoot().top.value

        assertEquals(baselineGuidanceTop, afterGuidanceTop, 0.5f)
        assertEquals(baselineTabsTop, afterTabsTop, 0.5f)
    }
}
