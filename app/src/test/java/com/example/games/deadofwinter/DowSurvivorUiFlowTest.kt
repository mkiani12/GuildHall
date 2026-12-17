package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Regression coverage for the landscape Survivor tab, ability viewer, location-inspector
 * survivor details, and the map popup auto-dismiss fix.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h412dp-land-xhdpi")
class DowSurvivorUiFlowTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun matchState(): DowGameState {
        val base = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 4242L, crossroadsEnabled = false),
            sessionId = "dow_survivor_ui_flow",
        )
        val p1 = base.players[0]
        val p2 = base.players[1]
        val hero = p1.survivors.first().copy(
            locationId = DowBoard.COLONY_ID,
            wounds = 1,
            frostbite = 1,
            equippedItemIds = listOf("medkit"),
        )
        val rival = p2.survivors.first().copy(
            locationId = DowBoard.COLONY_ID,
            wounds = 1,
            equippedItemIds = listOf("knife"),
        )
        return base.copy(
            activePlayerIndex = 0,
            activeCrossroads = null,
            players = listOf(
                p1.copy(survivors = listOf(hero) + p1.survivors.drop(1)),
                p2.copy(survivors = listOf(rival) + p2.survivors.drop(1)),
            ),
        )
    }

    private fun mountWorkspace(state: DowGameState): Pair<DowSessionViewModel, String> {
        val viewer = state.players.first()
        val selectedId = viewer.survivors.first().instanceId
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = DowSessionViewModel(app)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = state,
                        selectedSurvivorId = selectedId,
                    ),
                    nearbyState = NearbyConnectionUiState(),
                    strings = DowStrings(isPersian = false),
                    viewModel = viewModel,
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
        return viewModel to selectedId
    }

    @Test
    fun survivorTabUsesFullNameAndViewAbilityOpensStatusAndEquipment() {
        val state = matchState()
        val (_, heroId) = mountWorkspace(state)

        // Tab is called Survivors (not Squad) and exists with the view-ability control.
        composeTestRule.onNodeWithTag("dow_dock_tab_survivors").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_dock_scroll_list")
            .performScrollToNode(hasTestTag("dow_dock_view_ability_$heroId"))
        composeTestRule.onNodeWithTag("dow_dock_view_ability_$heroId")
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_survivor_detail_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_survivor_detail_ability", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_survivor_detail_status", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_equipped_item_${heroId}_medkit", useUnmergedTree = true)
            .performScrollTo()
            .assertExists()
    }

    @Test
    fun tappingLocationOccupantOpensDetailForThatSurvivor() {
        val state = matchState()
        val rivalId = state.players[1].survivors.first().instanceId
        mountWorkspace(state)

        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.COLONY_ID}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_inspect_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_location_inspector_${DowBoard.COLONY_ID}").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_inspector_survivor_$rivalId", useUnmergedTree = true)
            .performScrollTo()
            .performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_survivor_detail_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_survivor_detail_status", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("dow_equipped_item_${rivalId}_knife", useUnmergedTree = true)
            .performScrollTo()
            .assertExists()
    }

    @Test
    fun tappingRivalSurvivorInPlayersSheetShowsAbilityDossier() {
        val state = matchState()
        val rivalId = state.players[1].survivors.first().instanceId
        mountWorkspace(state)

        composeTestRule.onNodeWithTag("dow_rivals_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rivals_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_rivals_list")
            .performScrollToNode(hasTestTag("dow_rival_card_p2"))
        composeTestRule.onNodeWithTag("dow_rivals_list").performTouchInput {
            swipeUp(startY = bottom * 0.72f, endY = top + 34f, durationMillis = 260)
        }
        composeTestRule.waitUntil(2500) {
            composeTestRule.onAllNodesWithTag("dow_rival_survivor_$rivalId")
                .fetchSemanticsNodes()
                .any { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f }
        }
        composeTestRule.onNodeWithTag("dow_rival_survivor_$rivalId").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_survivor_detail_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_survivor_detail_ability", useUnmergedTree = true).assertExists()
    }

    @Test
    fun locationPopupStaysOpenAfterNodeTapAndPlayerSheetClose() {
        val state = matchState()
        mountWorkspace(state)

        // Open and close the players sheet, then tap a location on the map.
        composeTestRule.onNodeWithTag("dow_rivals_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_rivals_close_btn").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_action_bar").assertIsDisplayed()

        // Wait past the map double-tap window: the child-consumed tap must not dismiss it.
        composeTestRule.mainClock.advanceTimeBy(650L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_action_bar").assertIsDisplayed()
    }

    @Test
    fun outerLocationTokensAreClickableForInspectorAndSurvivorDetailsAndNodeTapZooms() {
        val base = matchState()
        val police = base.locations[DowBoard.POLICE]?.copy(zombies = 2, barricades = 0)
        val p2 = base.players.first { it.id == "p2" }
        val rival = p2.survivors.first().copy(locationId = DowBoard.POLICE)
        val state = base.copy(
            locations = base.locations + (DowBoard.POLICE to police!!),
            players = base.players.map { player ->
                if (player.id == p2.id) player.copy(survivors = listOf(rival) + player.survivors.drop(1)) else player
            },
        )
        mountWorkspace(state)

        val nodeBefore = composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}")
            .fetchSemanticsNode().boundsInRoot

        // Tapping a zombie token opens the detailed Location Inspector.
        composeTestRule.onNodeWithTag("dow_map_zombie_${DowBoard.POLICE}_0", useUnmergedTree = true)
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_location_inspector_${DowBoard.POLICE}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_location_inspector_close").performClick()
        composeTestRule.waitForIdle()

        // Tapping a survivor token opens that survivor's status + equipment sheet.
        composeTestRule.onNodeWithTag("dow_map_survivor_${rival.instanceId}", useUnmergedTree = true)
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_survivor_detail_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_survivor_detail_status", useUnmergedTree = true).assertExists()
    }

    @Test
    fun tappingOuterLocationNodeZoomsMapForTokenVisibility() {
        val state = matchState()
        mountWorkspace(state)
        val nodeBefore = composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}")
            .fetchSemanticsNode().boundsInRoot
        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}").performClick()
        composeTestRule.waitForIdle()
        val nodeAfter = composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}")
            .fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(
            "Tapping a location should zoom in so tokens are larger (before=$nodeBefore after=$nodeAfter)",
            nodeAfter.width > nodeBefore.width * 1.35f,
        )
    }


    @Test
    fun locationCenterTapFocusesMedallionEvenWithNearbyZombieToken() {
        val base = matchState()
        val police = base.locations[DowBoard.POLICE]!!.copy(zombies = 1, barricades = 0)
        val state = base.copy(locations = base.locations + (DowBoard.POLICE to police))
        mountWorkspace(state)

        // The medallion center must focus the location even though a zombie token sits close by.
        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_action_bar").assertIsDisplayed()
        assertTrue(
            composeTestRule.onAllNodesWithTag("dow_location_inspector_${DowBoard.POLICE}")
                .fetchSemanticsNodes().isEmpty(),
        )

        // Tapping the token itself still opens the Location Inspector.
        composeTestRule.onNodeWithTag("dow_map_zombie_${DowBoard.POLICE}_0", useUnmergedTree = true)
            .performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_location_inspector_${DowBoard.POLICE}").assertIsDisplayed()
    }

    @Test
    fun storyAndSecretHudPopupsDoNotCollapseMap() {
        val state = matchState()
        mountWorkspace(state)
        composeTestRule.onNodeWithTag("dow_hud_story_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_story_objective_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_snowbound_town_map").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_story_objective_close").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_hud_secret_chip").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_secret_objective_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_snowbound_town_map").assertIsDisplayed()
    }
}
