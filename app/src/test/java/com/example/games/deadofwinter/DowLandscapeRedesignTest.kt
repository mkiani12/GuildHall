package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowSnowboundMapAtlas
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h412dp-land")
class DowLandscapeRedesignTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun testSeats(): List<LobbySeat> = listOf(
        LobbySeat("p1", "Commander", 0, host = true),
        LobbySeat("b1", "Winter Bot", 1, isBot = true),
        LobbySeat("b2", "Quiet Bot", 2, isBot = true),
    )

    @Test
    fun atlasPlacementsHaveZeroOverlapAcrossBaseLongNightAndLoneWolf() {
        val configs = listOf(
            DowGameSettings(
                includedSets = listOf(DowSet.BASE.name),
                modules = emptyList(),
                variants = listOf(DowVariant.COOP.name),
                randomSeed = 11L,
            ),
            DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name),
                variants = listOf(DowVariant.BETRAYAL.name),
                randomSeed = 22L,
            ),
            DowGameSettings(
                includedSets = listOf(DowSet.BASE.name, DowSet.LONG_NIGHT.name, DowSet.WARRING_COLONIES.name),
                modules = listOf(DowModule.RAXXON.name, DowModule.BANDITS.name, DowModule.IMPROVEMENTS.name),
                variants = listOf(DowVariant.LONE_WOLF.name),
                randomSeed = 33L,
            ),
        )

        configs.forEach { settings ->
            val state = DowEngine.createNewMatch(
                seats = testSeats(),
                mode = GameMode.PASS_AND_PLAY,
                settings = settings,
                sessionId = "atlas_${settings.randomSeed}",
            )
            val placements = DowSnowboundMapAtlas.placementsFor(state)
            assertTrue("Colony must always be placed", placements.any { it.isColony })

            // Every node stays inside the 1600x900 logical map canvas
            placements.forEach { node ->
                assertTrue("${node.locationId} left out of bounds", node.left >= 0f)
                assertTrue("${node.locationId} top out of bounds", node.top >= 0f)
                assertTrue("${node.locationId} right out of bounds", node.right <= DowSnowboundMapAtlas.MAP_WIDTH)
                assertTrue("${node.locationId} bottom out of bounds", node.bottom <= DowSnowboundMapAtlas.MAP_HEIGHT)
            }

            // Pairwise zero-overlap check
            for (i in placements.indices) {
                for (j in i + 1 until placements.size) {
                    val a = placements[i].rect
                    val b = placements[j].rect
                    assertFalse(
                        "Nodes ${placements[i].locationId} and ${placements[j].locationId} overlap",
                        a.overlaps(b),
                    )
                }
            }

            val ids = placements.map { it.locationId }.toSet()
            val roads = DowSnowboundMapAtlas.roadsFor(ids)
            assertTrue("Active map must have connecting roads", roads.isNotEmpty())
            roads.forEach { link ->
                assertTrue(link.fromId in ids)
                assertTrue(link.toId in ids)
            }
        }
    }

    @Test
    fun visionModelFlagsOverrunRiskAndLegalMoveTargets() {
        val base = DowEngine.createNewMatch(
            seats = testSeats(),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                includedSets = listOf(DowSet.BASE.name),
                variants = listOf(DowVariant.COOP.name),
                randomSeed = 42L,
            ),
            sessionId = "vision_test",
        )
        val policeFull = base.locations[DowBoard.POLICE]!!.copy(zombies = 3)
        val mutatedColony = base.colony.copy(
            entranceZombies = listOf(3, 2, 0, 0, 0, 0),
            entranceBarricades = listOf(0, 0, 1, 0, 0, 0),
        )
        val state = base.copy(
            colony = mutatedColony,
            locations = base.locations + (DowBoard.POLICE to policeFull),
        )
        val viewer = state.players.first()
        val selected = viewer.livingSurvivors().first()

        val vision = DowSnowboundMapAtlas.evaluateVision(
            state = state,
            viewer = viewer,
            selectedSurvivor = selected,
            isMyTurn = true,
        )

        assertEquals(1, vision.colonyOverrunGateCount)
        assertEquals(DowSnowboundMapAtlas.ThreatSeverity.OVERRUN_RISK, vision.colonyGates[0].severity)
        assertEquals(DowSnowboundMapAtlas.ThreatSeverity.PRESSURED, vision.colonyGates[1].severity)
        assertEquals(
            DowSnowboundMapAtlas.ThreatSeverity.OVERRUN_RISK,
            vision.locationVisions[DowBoard.POLICE]?.severity,
        )
        assertTrue(vision.canSelectedSurvivorMove)
        assertTrue(DowBoard.POLICE in vision.legalMoveTargetIds)
    }

    @Test
    fun unifiedLandscapeWorkspaceRendersMapHudCollapsibleDockAndDirectMove() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        vm.setAnimationsEnabled(false)
        vm.startPassAndPlayMatch(testSeats())
        vm.dismissCrisisBoardOverlay()

        composeTestRule.setContent {
            val currentUiState by vm.uiState.collectAsState()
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

        // 1. Unified landscape components present immediately with zero old mode switcher tabs
        composeTestRule.onNodeWithTag("dow_match_workspace").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_landscape_top_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_morale_meter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_crisis_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_food_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_waste_chip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_snowbound_town_map").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.COLONY_ID}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_map_colony_gate_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_landscape_command_dock").assertIsDisplayed()
        assertTrue(composeTestRule.onAllNodesWithTag("dow_mode_colony_hub_tab").fetchSemanticsNodes().isEmpty())

        // 1b. Verify all Top HUD tool buttons are cleanly framed, unclipped inside the HUD, and non-overlapping
        val topHudBounds = composeTestRule.onNodeWithTag("dow_landscape_top_hud").fetchSemanticsNode().boundsInRoot
        val rightToolTags = listOf(
            "dow_hud_crossroads_btn",
            "dow_rivals_btn",
            "dow_hud_crisis_log_btn",
            "dow_hud_sound_btn",
            "guild_match_menu_btn",
        )
        val rightToolBounds = rightToolTags.map { tag ->
            tag to composeTestRule.onNodeWithTag(tag).assertIsDisplayed().fetchSemanticsNode().boundsInRoot
        }
        rightToolBounds.forEach { (tag, rect) ->
            assertTrue("$tag top (${rect.top}) must not clip above top HUD (${topHudBounds.top})", rect.top >= topHudBounds.top - 1f)
            assertTrue("$tag bottom (${rect.bottom}) must not clip below top HUD (${topHudBounds.bottom})", rect.bottom <= topHudBounds.bottom + 1f)
            assertTrue("$tag width (${rect.width}) and height (${rect.height}) must be crisp >= 32px", rect.width >= 32f && rect.height >= 32f)
        }
        rightToolBounds.zipWithNext().forEach { (a, b) ->
            assertTrue(
                "Adjacent top HUD tools ${a.first} and ${b.first} must not overlap (${a.second.right} vs ${b.second.left})",
                a.second.right <= b.second.left + 1f,
            )
        }

        // 2. Verify edge-mounted collapse handle sits on the outer left seam of the dock (zero interior space)
        //    and unified scroll area occupies > 70% of dock height
        val initialDockBounds = composeTestRule.onNodeWithTag("dow_landscape_command_dock").fetchSemanticsNode().boundsInRoot
        val collapseBounds = composeTestRule.onNodeWithTag("dow_dock_collapse_btn").fetchSemanticsNode().boundsInRoot
        val scrollListBounds = composeTestRule.onNodeWithTag("dow_dock_scroll_list").fetchSemanticsNode().boundsInRoot
        assertTrue(
            "Collapse handle must sit on the outer left edge of the dock instead of inside it",
            collapseBounds.right <= initialDockBounds.left + 2f,
        )
        assertTrue(
            "Unified dock scroll list must span > 70% of the dock height for spacious scrolling",
            scrollListBounds.height > initialDockBounds.height * 0.70f,
        )

        // Collapse and re-expand the right tactical command dock
        composeTestRule.onNodeWithTag("dow_dock_collapse_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_dock_expand_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_landscape_command_dock").assertIsDisplayed()

        // 3. Switch tabs in the right command dock & arm an action die
        composeTestRule.onNodeWithTag("dow_dock_tab_actions").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_dock_action_attack").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_dock_tab_hand").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("dow_dock_scroll_list").performScrollToIndex(0)
        composeTestRule.waitForIdle()
        // The starting player is randomized; wait until the human's turn so the die is enabled.
        composeTestRule.waitUntil(20_000) {
            val state = vm.uiState.value.gameState
            state != null &&
                state.phaseEnum() == DowPhase.PLAYER_TURNS &&
                state.activePlayer()?.id == "p1"
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_dock_die_0").performClick()
        composeTestRule.waitForIdle()
        assertEquals(0, vm.uiState.value.selectedDieIndex)

        // 4. Tap Police Station directly on the map -> contextual Quick Action Bar appears
        composeTestRule.onNodeWithTag("dow_map_node_${DowBoard.POLICE}").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_map_quick_action_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_map_quick_move_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_map_quick_inspect_btn").assertIsDisplayed()

        // 5. Verify floating toast renders compactly at top-left strictly over the map (never over HUD, dock, or menu)
        vm.showBanner("Colony alert test")
        composeTestRule.waitForIdle()
        val toastNode = composeTestRule.onNodeWithTag("dow_banner_bar")
            .assertIsDisplayed()
            .assertTextContains("Colony alert test")
            .fetchSemanticsNode()
        val mapBounds = composeTestRule.onNodeWithTag("dow_snowbound_town_map").fetchSemanticsNode().boundsInRoot
        val hudBounds = composeTestRule.onNodeWithTag("dow_landscape_top_hud").fetchSemanticsNode().boundsInRoot
        val dockBounds = composeTestRule.onNodeWithTag("dow_landscape_command_dock").fetchSemanticsNode().boundsInRoot
        val toastBounds = toastNode.boundsInRoot

        assertTrue("Toast must start near top-left of map", toastBounds.left >= mapBounds.left && toastBounds.left < mapBounds.left + mapBounds.width * 0.25f)
        assertTrue("Toast must sit below top HUD bar", toastBounds.top >= hudBounds.bottom - 1f)
        assertTrue("Toast must not overlap right tactical dock", toastBounds.right <= dockBounds.left + 1f)
        assertTrue("Toast must stay compact instead of covering full map width", toastBounds.width < mapBounds.width * 0.65f)

        // Opening the Match Menu hides the banner toast so it never appears over the menu
        composeTestRule.onNodeWithTag("guild_match_menu_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(composeTestRule.onAllNodesWithTag("dow_banner_bar").fetchSemanticsNodes().isEmpty())
    }
}
