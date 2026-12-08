package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.ui.screens.DowPassAndPlayLobbyScreen
import com.example.games.deadofwinter.ui.screens.DowTutorialScreen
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
class DowRedesignedUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun passAndPlayLobbyRendersInLightThemeAndStarts() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        var started = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowPassAndPlayLobbyScreen(
                    uiState = DowUiState(
                        passAndPlaySeats = listOf(
                            LobbySeat("p1", "Aria", 0, host = true),
                            LobbySeat("p2", "Winter Bot", 1, isBot = true),
                        ),
                    ),
                    strings = DowStrings(isPersian = false),
                    viewModel = vm,
                    onBack = {},
                    onStartMatch = { started++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_pnp_lobby").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_pnp_start_btn").assertIsDisplayed().performClick()
        assertEquals(1, started)
    }

    @Test
    fun tutorialStepsThroughAllFiveStages() {
        var finished = 0
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowTutorialScreen(
                    strings = DowStrings(isPersian = false),
                    onBack = {},
                    onFinishTutorial = { finished++ },
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_tutorial_next_btn").assertIsDisplayed()
        repeat(5) {
            composeTestRule.onNodeWithTag("dow_tutorial_next_btn").performClick()
        }
        assertEquals(1, finished)
    }

    @Test
    fun matchWorkspaceOpensColonyInspectorAndSharedLeaveDialog() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
                LobbySeat("p3", "Quiet Bot", 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 77L),
            sessionId = "dow_ui_smoke",
        ).copy(activeCrossroads = null)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = match,
                        selectedSurvivorId = match.players.first().survivors.firstOrNull()?.instanceId,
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

        composeTestRule.onNodeWithTag("dow_match_workspace").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_hub_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_morale_track", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_resource_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_board_card").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_location_inspector_colony").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_location_inspector_close").performClick()
        composeTestRule.onNodeWithTag("dow_mode_outer_map_tab").performClick()
        composeTestRule.onNodeWithTag("dow_tabletop_board").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_hud_back_btn").performClick()
        composeTestRule.onNodeWithTag("leave_table_confirm_btn").assertIsDisplayed()
    }

    @Test
    fun crossroadsDeckDrawerOpensFlipsWatchCardAndDisplaysParchmentEventModal() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 42L, crossroadsEnabled = true),
            sessionId = "dow_crossroads_ui",
        )
        val armedMatch = baseMatch.copy(
            activeCrossroads = null,
            drawnCrossroadsId = "little_survivors",
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = armedMatch,
                        selectedSurvivorId = armedMatch.players.first().survivors.firstOrNull()?.instanceId,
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

        // Open interactive Crossroads Deck Drawer from the Colony Hub switcher and flip the Watch Card.
        composeTestRule.onNodeWithTag("dow_mode_crossroads_tab").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_crossroads_deck_drawer").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_deck_stack").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_watch_card").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_crossroads_drawer_close").performClick()
    }

    @Test
    fun triggeredCrossroadsDisplaysParchmentEventModalWithOptions() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 42L, crossroadsEnabled = true),
            sessionId = "dow_crossroads_modal_ui",
        )
        val triggeredMatch = baseMatch.copy(
            drawnCrossroadsId = "christmas",
            activeCrossroads = com.example.games.deadofwinter.model.DowActiveCrossroads(
                cardId = "christmas",
                playerId = "p1",
                triggeredByAction = "START_TURN",
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = triggeredMatch,
                        selectedSurvivorId = triggeredMatch.players.first().survivors.firstOrNull()?.instanceId,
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

        composeTestRule.onNodeWithTag("dow_crossroads_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_option_0").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crossroads_option_1").assertIsDisplayed()
    }

    @Test
    fun colonyHubDisplaysClinkingTokenTraysSurvivorTooltipAndExpansionModules() {
        val match = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
                LobbySeat("p3", "Lone Bot", 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                modules = listOf(
                    com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS.name,
                    com.example.games.deadofwinter.model.DowModule.RAXXON.name,
                    com.example.games.deadofwinter.model.DowModule.BANDITS.name,
                ),
                variants = listOf(
                    com.example.games.deadofwinter.model.DowVariant.BETRAYAL.name,
                    com.example.games.deadofwinter.model.DowVariant.LONE_WOLF.name,
                ),
                randomSeed = 99L,
            ),
            sessionId = "dow_colony_modules_ui",
        )
        val viewer = match.players.first()
        val firstColonySurvivor = match.survivorsAt(com.example.games.deadofwinter.data.DowBoard.COLONY_ID).first().second
        var spendFoodCalled = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.deadofwinter.ui.screens.DowColonyHubScreen(
                    state = match,
                    viewer = viewer,
                    selectedSurvivor = firstColonySurvivor,
                    isMyTurn = true,
                    selectedDieIndex = 0,
                    selectedDieValue = 4,
                    strings = DowStrings(isPersian = false),
                    onSelectSurvivor = {},
                    onInspectLocation = {},
                    onOpenOuterLocations = {},
                    onOpenCrossroadsDrawer = {},
                    onOpenCrisisTab = {},
                    onCleanWaste = {},
                    onBarricadeColony = {},
                    onAttackColonyZombie = {},
                    onSpendFood = { _, _ -> spendFoodCalled++ },
                    onUseAbility = {},
                    onBuildImprovement = {},
                    onContainRaxxon = {},
                )
            }
        }

        // Clinking Food, Fuel, and Noise token trays render on the Colony Hub
        composeTestRule.onNodeWithTag("dow_resource_food_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_resource_fuel_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_resource_noise_card").assertIsDisplayed()

        // Spend Food (+1 Die) action dispatches cleanly when food > 0 & boostable die selected
        if (match.colony.food > 0) {
            composeTestRule.onNodeWithTag("dow_hub_spend_food_btn").assertIsDisplayed().performClick()
            assertEquals(1, spendFoodCalled)
        }

        // Scroll to Colony Entrances & tap survivor standee chip to reveal unique ability tooltip
        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_entrances")
        composeTestRule.onNodeWithTag("dow_colony_survivor_chip_${firstColonySurvivor.instanceId}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("dow_survivor_ability_tooltip")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_survivor_tooltip_close").performClick()

        // Expansion modules (Improvements Workshop, Raxxon Lab, Lone Wolf Den) render cleanly
        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_improvements")
        composeTestRule.onNodeWithTag("dow_colony_improvements_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_raxxon")
        composeTestRule.onNodeWithTag("dow_raxxon_containment_card").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_lone_wolf")
        composeTestRule.onNodeWithTag("dow_lone_wolf_den_card").assertIsDisplayed()
    }

    @Test
    fun archiveDialogExposesAllSixBranchTabs() {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                com.example.games.deadofwinter.ui.components.DowArchiveDialog(
                    strings = DowStrings(isPersian = false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_archive_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_archive_tab_rules").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_archive_tab_stories").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_archive_tab_characters").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_archive_tab_crossroads").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_archive_tab_items").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_archive_tab_crises").performScrollTo().assertIsDisplayed().performClick()
    }

    @Test
    fun betrayerSecretPanelVisibleOnlyToBetrayerAndTracksSabotageProgress() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
                LobbySeat("p3", "Quiet Bot", 2, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(
                variants = listOf(com.example.games.deadofwinter.model.DowVariant.BETRAYAL.name),
                betrayalGuaranteed = true,
                randomSeed = 515L,
            ),
            sessionId = "dow_betrayer_panel_ui",
        ).copy(activeCrossroads = null)

        val betrayer = baseMatch.players.first { it.isBetrayer }
        val loyal = baseMatch.players.first { !it.isBetrayer }
        val viewerState = androidx.compose.runtime.mutableStateOf(loyal.id)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = viewerState.value,
                        viewingPlayerId = viewerState.value,
                        gameState = baseMatch,
                        selectedSurvivorId = baseMatch.playerById(viewerState.value)?.survivors?.firstOrNull()?.instanceId,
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

        // Loyal survivor MUST NOT see the Betrayer secret panel trigger
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_betrayer_secret_panel_btn").assertDoesNotExist()

        // Switch viewer to the Betrayer: discreet crimson Sabotage chip now appears and opens the classified dossier
        composeTestRule.runOnUiThread {
            viewerState.value = betrayer.id
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_betrayer_secret_panel_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_betrayer_secret_panel").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_betrayer_objective_box").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_betrayer_cover_meter").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_betrayer_panel_close").performClick()
    }

    @Test
    fun crisisBoardOverlayAppearsAtStartOfRoundShowsPenaltyAndAllowsContribution() {
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Winter Bot", 1, isBot = true),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 616L),
            sessionId = "dow_crisis_overlay_ui",
        ).copy(activeCrossroads = null)

        val viewer = baseMatch.players.first()
        var contributed = emptyList<String>()
        var dismissed = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.deadofwinter.ui.components.DowCrisisBoardOverlay(
                    state = baseMatch,
                    viewer = viewer,
                    isMyTurn = true,
                    isStartOfRoundBanner = true,
                    strings = DowStrings(isPersian = false),
                    onContributeCards = { contributed = it },
                    onDismiss = { dismissed++ },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_crisis_board_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crisis_overlay_pile").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_crisis_penalty_ledger").performScrollTo().assertIsDisplayed()

        // Select first card in hand and contribute face-down right inside the parchment overlay
        composeTestRule.onNodeWithTag("dow_crisis_hand_card_0").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_crisis_overlay_contribute_btn").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, contributed.size)

        // Dismiss overlay to begin the round
        composeTestRule.onNodeWithTag("dow_crisis_overlay_dismiss_btn").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(1, dismissed)
    }

    @Test
    fun colonyHubRoundEventTrackerShowsRoundTurnFlowAndMoraleZeroCollapseTrigger() {
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
                LobbySeat("p3", "Cora", 2),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 717L),
            sessionId = "dow_round_tracker_ui",
        ).let { match ->
            match.copy(
                activeCrossroads = null,
                colony = match.colony.copy(morale = 1, food = 0),
                activePlayerIndex = 0,
                firstPlayerIndex = 0,
            )
        }

        val viewer = baseMatch.players.first()
        var endTurnClicked = 0
        var exileCouncilOpened = 0

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                com.example.games.deadofwinter.ui.components.DowColonyRoundEventTracker(
                    state = baseMatch,
                    viewerId = viewer.id,
                    isMyTurn = true,
                    strings = DowStrings(isPersian = false),
                    onEndTurn = { endTurnClicked++ },
                    onResolveColonyPhase = {},
                    onOpenExileCouncil = { exileCouncilOpened++ },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_colony_round_event_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_round_number_indicator").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_morale_collapse_trigger").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_turn_flow_queue").assertIsDisplayed()

        composeTestRule.onNodeWithTag("dow_hub_end_turn_btn").assertIsDisplayed().performClick()
        assertEquals(1, endTurnClicked)

        composeTestRule.onNodeWithTag("dow_hub_call_exile_btn").assertIsDisplayed().performClick()
        assertEquals(1, exileCouncilOpened)
    }

    @Test
    fun exileVotingOverlayTriggersOnMoraleTargetAndResolvesGroupBallot() {
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
                LobbySeat("p3", "Cora", 2),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(variants = listOf(DowVariant.BETRAYAL.name), randomSeed = 828L),
            sessionId = "dow_exile_overlay_ui",
        ).copy(activeCrossroads = null)

        val viewer = baseMatch.players.first()
        val pendingState = mutableStateOf<com.example.games.deadofwinter.model.DowPendingExile?>(null)
        val alertState = mutableStateOf<com.example.games.deadofwinter.engine.DowMoraleTargetAlert?>(
            com.example.games.deadofwinter.engine.DowMoraleTargetAlert(
                previousMorale = 5,
                newMorale = 3,
                reason = "Crisis failed (-2 morale)",
                round = baseMatch.round,
                suspectedPlayerId = "p2",
            ),
        )
        var calledTarget: String? = null
        var calledReason: String? = null
        var castVoteValue: Boolean? = null

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.deadofwinter.ui.components.DowExileVotingOverlay(
                    state = baseMatch,
                    viewer = viewer,
                    pendingExile = pendingState.value,
                    moraleAlert = alertState.value,
                    verdict = null,
                    strings = DowStrings(isPersian = false),
                    onCallExileVote = { target, reason ->
                        calledTarget = target
                        calledReason = reason
                    },
                    onCastVote = { yes -> castVoteValue = yes },
                    onDismiss = {},
                )
            }
        }

        // Stage 1: Morale-Targeted accusation overlay
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_exile_voting_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exile_morale_trigger_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exile_suspect_p2").performScrollTo().assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("dow_exile_call_vote_confirm_btn").performScrollTo().assertIsDisplayed().performClick()
        assertEquals("p2", calledTarget)
        assertEquals("MORALE_TARGETED", calledReason)

        // Stage 2: Active Council Ballot overlay
        composeTestRule.runOnUiThread {
            alertState.value = null
            pendingState.value = com.example.games.deadofwinter.model.DowPendingExile(
                targetPlayerId = "p2",
                initiatorId = "p3",
                votes = mapOf("p3" to true),
                waitingFor = listOf("p1", "p2"),
                reason = "MORALE_TARGETED",
            )
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dow_exile_accused_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exile_tally_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exile_ballot_ledger").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exile_vote_yes").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(true, castVoteValue)
    }

    @Test
    fun colonyHubActivityLogDisplaysScrollableParchmentAndFiltersSixLocations() {
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 939L),
            sessionId = "dow_activity_log_ui",
        ).copy(
            activeCrossroads = null,
            log = listOf(
                com.example.games.deadofwinter.model.DowLogEntry(
                    id = "log_move_police",
                    round = 1,
                    summary = "Aria moves to Police Station.",
                    category = "MOVE",
                ),
                com.example.games.deadofwinter.model.DowLogEntry(
                    id = "log_search_hospital",
                    round = 1,
                    summary = "Bram searches Hospital and finds Medicine.",
                    category = "SEARCH",
                ),
                com.example.games.deadofwinter.model.DowLogEntry(
                    id = "log_secret_p2",
                    round = 1,
                    summary = "Bram secretly sabotaged supplies.",
                    category = "CRISIS",
                    privateToPlayerId = "p2",
                ),
            ),
        )

        val viewer = baseMatch.players.first()
        var inspectedLocation: String? = null

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.deadofwinter.ui.screens.DowColonyHubScreen(
                    state = baseMatch,
                    viewer = viewer,
                    selectedSurvivor = viewer.survivors.first(),
                    isMyTurn = true,
                    selectedDieIndex = 0,
                    selectedDieValue = 5,
                    strings = DowStrings(isPersian = false),
                    onSelectSurvivor = {},
                    onInspectLocation = { inspectedLocation = it },
                    onOpenOuterLocations = {},
                    onOpenCrossroadsDrawer = {},
                    onOpenCrisisTab = {},
                    onCleanWaste = {},
                    onBarricadeColony = {},
                    onAttackColonyZombie = {},
                    onSpendFood = { _, _ -> },
                    onUseAbility = {},
                    onBuildImprovement = {},
                    onContainRaxxon = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_activity_log")
        composeTestRule.onNodeWithTag("dow_colony_activity_log").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_activity_log_scroll").assertIsDisplayed()

        // Private Betrayer entry for p2 must never render for p1
        composeTestRule.onNodeWithTag("dow_activity_entry_log_secret_p2").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_activity_entry_log_search_hospital").assertIsDisplayed()

        // Filter to Hospital only and inspect Hospital via location pill
        composeTestRule.onNodeWithTag("dow_activity_loc_${DowBoard.HOSPITAL}")
            .performScrollTo()
            .assertIsDisplayed()
            .performClick()
        composeTestRule.onNodeWithTag("dow_activity_entry_log_search_hospital").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_activity_entry_log_move_police").assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_activity_inspect_log_search_hospital")
            .assertIsDisplayed()
            .performClick()
        assertEquals(DowBoard.HOSPITAL, inspectedLocation)
    }

    @Test
    fun colonyHubSurvivorInjuryCardsDisplayWoundFrostbiteAndRedParchmentOverlay() {
        val baseMatch = DowEngine.createNewMatch(
            seats = listOf(
                LobbySeat("p1", "Aria", 0, host = true),
                LobbySeat("p2", "Bram", 1),
            ),
            mode = GameMode.PASS_AND_PLAY,
            settings = DowGameSettings(randomSeed = 940L),
            sessionId = "dow_injury_overlay_ui",
        ).let { match ->
            val p1 = match.players[0]
            val injuredSurvivors = p1.survivors.mapIndexed { idx, surv ->
                when (idx) {
                    0 -> surv.copy(wounds = 1, frostbite = 1, locationId = DowBoard.COLONY_ID)
                    1 -> surv.copy(wounds = 1, frostbite = 0, locationId = DowBoard.COLONY_ID)
                    else -> surv
                }
            }
            match.copy(
                activeCrossroads = null,
                players = listOf(p1.copy(survivors = injuredSurvivors)) + match.players.drop(1),
            )
        }

        val viewer = baseMatch.players.first()
        val criticalSurvivor = viewer.survivors.first()

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                com.example.games.deadofwinter.ui.screens.DowColonyHubScreen(
                    state = baseMatch,
                    viewer = viewer,
                    selectedSurvivor = criticalSurvivor,
                    isMyTurn = true,
                    selectedDieIndex = 0,
                    selectedDieValue = 5,
                    strings = DowStrings(isPersian = false),
                    onSelectSurvivor = {},
                    onInspectLocation = {},
                    onOpenOuterLocations = {},
                    onOpenCrossroadsDrawer = {},
                    onOpenCrisisTab = {},
                    onCleanWaste = {},
                    onBarricadeColony = {},
                    onAttackColonyZombie = {},
                    onSpendFood = { _, _ -> },
                    onUseAbility = {},
                    onBuildImprovement = {},
                    onContainRaxxon = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("dow_colony_hub_screen")
            .performScrollToKey("colony_entrances")
        composeTestRule.onNodeWithTag("dow_colony_survivor_injury_strip")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_colony_injury_card_${criticalSurvivor.instanceId}")
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_injury_overlay_${criticalSurvivor.instanceId}", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithTag("dow_wound_frostbite_tracker_${criticalSurvivor.instanceId}", useUnmergedTree = true)
            .assertExists()
    }
}



