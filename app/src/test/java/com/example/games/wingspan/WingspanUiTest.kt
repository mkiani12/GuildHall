package com.example.games.wingspan

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.registry.GuildPlayMode
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.GuildHallTheme
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.debug.WingspanDebugScenarios
import com.example.games.wingspan.engine.WingspanBotAi
import com.example.games.wingspan.engine.WingspanEngine
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanBirdDetailDialog
import com.example.games.wingspan.ui.components.WingspanDrawCardsDialog
import com.example.games.wingspan.ui.components.WingspanEndGameDialog
import com.example.games.wingspan.ui.components.WingspanGainFoodDialog
import com.example.games.wingspan.ui.components.WingspanLayEggsDialog
import com.example.games.wingspan.ui.screens.WingspanMatchScreen
import com.example.games.wingspan.ui.screens.WingspanNearbyLobbyScreen
import com.example.games.wingspan.ui.screens.WingspanSetupScreen
import com.example.games.wingspan.ui.screens.WingspanTutorialScreen
import com.example.games.wingspan.viewmodel.WingspanSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class WingspanUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun newViewModel(): WingspanSessionViewModel =
        WingspanSessionViewModel(ApplicationProvider.getApplicationContext())

    @Test
    fun setupScreenShowsAllExpansionsAlwaysEnabledAndStartsMatch() {
        val viewModel = newViewModel()
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanSetupScreen(
                    uiState = state,
                    onSetPlayerCount = viewModel::setPlayerCount,
                    onUpdateSeatName = viewModel::updateSeatName,
                    onToggleSeatBot = viewModel::toggleSeatBot,
                    onCycleBotDifficulty = viewModel::cycleSeatBotDifficulty,
                    onSetSeatBotLevel = viewModel::setSeatBotLevel,
                    onStartMatch = viewModel::startMatch,
                    onOpenTutorial = {},
                    onBack = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_setup_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_lobby_settings_summary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_match_settings_sheet").assertExists()
        // All four expansions (and their artwork cards) are always enabled; base-only is gone.
        assertEquals(WingspanExpansion.entries.toSet(), viewModel.uiState.value.expansions)
        composeTestRule.onNodeWithTag("wingspan_expansions_always_enabled").assertExists()
        composeTestRule.onNodeWithText("All 4 expansions enabled").assertExists()
        composeTestRule.onNodeWithTag("wingspan_expansion_base_only").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wingspan_expansion_all").assertDoesNotExist()
        WingspanExpansion.entries.forEach { expansion ->
            composeTestRule.onNodeWithTag("wingspan_expansion_${expansion.name.lowercase()}").assertExists()
        }
        composeTestRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("All 4 expansions").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_start_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        val state = viewModel.uiState.value.matchState
        assertNotNull(state)
        assertEquals(3, state!!.players.size)
        assertEquals(WingspanExpansion.entries.toSet(), state.expansions)
        assertEquals(5, state.tray.size)
        assertNotNull(state.players[0].bonusCard)
    }

    @Test
    fun freshSetupAlwaysUsesAllExpansionsAndAll72Birds() {
        val viewModel = newViewModel()
        assertEquals(WingspanExpansion.entries.toSet(), viewModel.uiState.value.expansions)
        assertEquals(72, WingspanCatalog.allBirdIdsFor(viewModel.uiState.value.expansions).size)
        viewModel.startMatch()
        val state = viewModel.uiState.value.matchState
        assertNotNull(state)
        assertEquals(WingspanExpansion.entries.toSet(), state!!.expansions)
        assertEquals(72, WingspanCatalog.allBirdIdsFor(state.expansions).size)
        viewModel.leaveMatch()
        assertEquals(WingspanExpansion.entries.toSet(), viewModel.uiState.value.expansions)
    }

    @Test
    fun setupLobbyPreservesSeatZeroNameAndDeduplicatesDuplicateNames() {
        val viewModel = newViewModel()
        viewModel.updateSeatName(0, "Ali")
        viewModel.setPlayerCount(2)
        assertEquals("Ali", viewModel.uiState.value.seats[0].name)
        viewModel.updateSeatName(1, "ali")
        viewModel.startMatch()
        val state = viewModel.uiState.value.matchState
        assertNotNull(state)
        assertEquals(listOf("Ali 1", "ali 2"), state!!.players.map { it.name })
    }

    @Test
    fun matchMenuOpensSharedSheetAndWiresLeaveConfirmation() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(1)
        viewModel.startMatch()
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_in_game_menu_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guild_menu_leave_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("leave_table_confirm_btn").assertExists()
        composeTestRule.onNodeWithTag("leave_table_stay_btn").performClick()
        composeTestRule.waitForIdle()
        assertEquals(1, viewModel.uiState.value.matchState?.players?.size)
    }

    @Test
    fun matchScreenGainFoodAndDrawCardsDriveTheEngine() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(1)
        viewModel.startMatch()
        val initial = viewModel.uiState.value.matchState!!
        val initialFood = initial.players[0].totalFood()
        val initialHand = initial.players[0].hand.size
        assertEquals(5, initialHand)
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_match_screen").assertIsDisplayed()

        // Gain Food -> confirm auto-pick
        composeTestRule.onNodeWithTag("wingspan_gain_food_action").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Auto-pick best").performClick()
        composeTestRule.waitForIdle()
        val afterFood = viewModel.uiState.value.matchState!!
        assertEquals(1, afterFood.actionCounter)
        assertEquals(initialFood + 1, afterFood.players[0].totalFood())
        assertEquals(1, afterFood.players[0].turnsTakenThisRound)

        // Draw Cards -> confirm from deck
        composeTestRule.onNodeWithTag("wingspan_draw_cards_action").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_draw_confirm").performClick()
        composeTestRule.waitForIdle()
        val afterDraw = viewModel.uiState.value.matchState!!
        assertEquals(2, afterDraw.actionCounter)
        assertEquals(initialHand + 1, afterDraw.players[0].hand.size)
        assertEquals(2, afterDraw.players[0].turnsTakenThisRound)
    }

    @Test
    fun tutorialScreenRendersGuideAndStartsSetup() {
        var started = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanTutorialScreen(
                    onBack = {},
                    onStartSetup = { started = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("How to Play Wingspan").assertExists()
        composeTestRule.onNodeWithText("Set Up an Expedition").performScrollTo().performClick()
        assertTrue(started)
    }

    @Test
    fun birdDetailDialogPlaysIntoEnabledHabitat() {
        val vm = newViewModel()
        vm.setPlayerCount(1)
        vm.startMatch()
        val base = vm.uiState.value.matchState!!
        val state = base.copy(
            players = base.players.map {
                it.copy(
                    hand = listOf("mallard"),
                    food = mapOf(FoodType.SEED to 1),
                    birds = Habitat.entries.associateWith { emptyList() },
                )
            },
        )
        val card = WingspanEngine.cardOf("mallard")!!
        var played: Habitat? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanBirdDetailDialog(
                    card = card,
                    state = state,
                    player = state.players[0],
                    strings = remember { WingspanStrings(false) },
                    onPlay = { played = it },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Mallard").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_play_wetland").performScrollTo().performClick()
        assertEquals(Habitat.WETLAND, played)
    }

    @Test
    fun gainFoodDialogOptionalDiscardAndConfirmWork() {
        WingspanDebugScenarios.resetCacheForTests()
        val state = WingspanDebugScenarios.build("food_eggs_optional_slots")!!.state
        val player = state.players[0]
        var captured: WingspanAction.GainFood? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanGainFoodDialog(
                    state = state,
                    player = player,
                    strings = remember { WingspanStrings(false) },
                    onConfirm = { captured = it },
                    onAuto = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        // 2 forest birds -> 2 dice, optional discard gives a 3rd die.
        composeTestRule.onNodeWithTag("wingspan_gain_discard_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_gain_confirm").performClick()
        composeTestRule.waitForIdle()
        val action = captured
        assertNotNull(action)
        assertEquals("ruby_throated_hummingbird", action!!.discardCardId)
        val res = WingspanEngine.applyAction(state, action)
        assertTrue(res.error, res.ok)
        assertEquals(player.food.values.sum() + 3, res.state.players[0].food.values.sum())
        // Discarded 1 card, then blue jay's activated power drew 1.
        assertEquals(player.hand.size, res.state.players[0].hand.size)
    }

    @Test
    fun layEggsDialogOptionalFoodAndAllocationsWork() {
        WingspanDebugScenarios.resetCacheForTests()
        val state = WingspanDebugScenarios.build("food_eggs_optional_slots")!!.state
        val player = state.players[0]
        var captured: WingspanAction.LayEggs? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanLayEggsDialog(
                    state = state,
                    player = player,
                    strings = remember { WingspanStrings(false) },
                    onConfirm = { captured = it },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_egg_pay_extra").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_egg_confirm").performClick()
        composeTestRule.waitForIdle()
        val action = captured
        assertNotNull(action)
        assertEquals(true, action!!.payFoodForExtra)
        assertEquals(3, action.allocations.values.sum())
        val res = WingspanEngine.applyAction(state, action)
        assertTrue(res.error, res.ok)
        assertEquals(player.totalEggs() + 3, res.state.players[0].totalEggs())
        assertEquals(player.totalFood() - 1, res.state.players[0].totalFood())
    }

    @Test
    fun drawCardsDialogTraySelectionAndEggDiscardWork() {
        WingspanDebugScenarios.resetCacheForTests()
        val state = WingspanDebugScenarios.build("food_eggs_optional_slots")!!.state
        val player = state.players[0]
        val trayCard = state.tray.first()
        var captured: WingspanAction.DrawCards? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanDrawCardsDialog(
                    state = state,
                    player = player,
                    strings = remember { WingspanStrings(false) },
                    onConfirm = { captured = it },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_draw_tray_$trayCard").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_draw_egg_toggle").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_draw_confirm").performClick()
        composeTestRule.waitForIdle()
        val action = captured
        assertNotNull(action)
        assertEquals(listOf(trayCard), action!!.trayCardIds)
        assertEquals(true, action.discardEggForExtra)
        val res = WingspanEngine.applyAction(state, action)
        assertTrue(res.error, res.ok)
        assertEquals(player.hand.size + 3, res.state.players[0].hand.size)
        assertEquals(player.totalEggs() - 1, res.state.players[0].totalEggs())
        assertTrue(trayCard in res.state.players[0].hand)
        assertTrue(trayCard !in res.state.tray)
    }

    @Test
    fun nearbyLobbyUsesSharedKitAndOpensSettingsSheet() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(*NearbyRadioHelper.requiredPermissions())
        val viewModel = newViewModel()
        var voiceEnabled = true
        var hosted = false
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanNearbyLobbyScreen(
                    uiState = state,
                    nearbyState = NearbyConnectionUiState(role = NearbyRole.HOST),
                    onBack = {},
                    onHostTable = { hosted = true },
                    onScanTables = {},
                    onConnectTable = { _, _, _ -> },
                    onStopNearby = {},
                    onSetPlayerCount = {},
                    onSetVoiceEnabled = { voiceEnabled = it },
                    onStartNearbyMatch = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_nearby_lobby").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_nearby_scan_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_nearby_host_btn").performClick()
        assertTrue(hosted)
        composeTestRule.onNodeWithTag("wingspan_nearby_settings_summary").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_nearby_settings_sheet").assertExists()
        composeTestRule.onNodeWithTag("wingspan_nearby_expansions_always_enabled").assertExists()
        composeTestRule.onNodeWithTag("wingspan_nearby_expansion_base_only").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wingspan_nearby_expansion_european").assertExists()
        composeTestRule.onNodeWithTag("wingspan_nearby_voice_off").performClick()
        assertTrue(!voiceEnabled)
        composeTestRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun setupResumeBannerInvokesResumeAndDiscardCallbacks() {
        val viewModel = newViewModel()
        var resumed = false
        var discarded = false
        val summary = SavedLocalMatchSummary(
            gameId = com.example.core.registry.GameCatalog.WINGSPAN_ID,
            sessionId = "saved_1",
            playMode = "PASS_AND_PLAY",
            playerNames = listOf("Alice", "Aria"),
            playerCount = 2,
            progressEn = "Round 2/4 · 3 birds",
            progressFa = "دور ۲ از ۴ · ۳ پرنده",
        )
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanSetupScreen(
                    uiState = state.copy(savedLocalMatch = summary),
                    onSetPlayerCount = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onCycleBotDifficulty = {},
                    onStartMatch = {},
                    onOpenTutorial = {},
                    onBack = {},
                    onResumeSavedMatch = { resumed = true },
                    onDiscardSavedMatch = { discarded = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_resume_saved_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wingspan_resume_saved_btn").performClick()
        assertTrue(resumed)
        composeTestRule.onNodeWithTag("wingspan_discard_saved_btn").performClick()
        assertTrue(discarded)
    }

    @Test
    fun onlineOpponentTurnHidesHandAndShowsWaitingBadge() {
        val viewModel = newViewModel()
        val base = WingspanEngine.createMatch(
            matchId = "online_wait",
            seed = 321L,
            expansions = emptySet(),
            seats = listOf(
                SeatConfig("alice", "Alice", 0, 0xFF2F7D5BL, isBot = false),
                SeatConfig("bob", "Bob", 1, 0xFFC17A3AL, isBot = false),
            ),
        )
        val bobTurn = base.copy(currentPlayerIndex = 1)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = com.example.games.wingspan.viewmodel.WingspanUiState(
                        playMode = GuildPlayMode.ONLINE,
                        localPlayerId = "alice",
                        matchState = bobTurn,
                    ),
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_hand_hidden").assertExists()
        composeTestRule.onNodeWithText("WAITING").assertExists()
        composeTestRule.onNodeWithText("YOUR TURN").assertDoesNotExist()
    }

    @Test
    fun onlineLocalTurnRevealsHandAndYourTurnBadge() {
        val viewModel = newViewModel()
        val base = WingspanEngine.createMatch(
            matchId = "online_turn",
            seed = 322L,
            expansions = emptySet(),
            seats = listOf(
                SeatConfig("alice", "Alice", 0, 0xFF2F7D5BL, isBot = false),
                SeatConfig("bob", "Bob", 1, 0xFFC17A3AL, isBot = false),
            ),
        )
        val bobTurn = base.copy(currentPlayerIndex = 1)
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = com.example.games.wingspan.viewmodel.WingspanUiState(
                        playMode = GuildPlayMode.ONLINE,
                        localPlayerId = "bob",
                        matchState = bobTurn,
                    ),
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("YOUR TURN").assertExists()
        composeTestRule.onNodeWithTag("wingspan_hand_hidden").assertDoesNotExist()
        composeTestRule.onNodeWithTag("wingspan_hand_card_0").performScrollTo().assertExists()
    }

    @Test
    fun passAndPlayWithTwoHumansShowsHandoffCurtainBetweenTurns() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(2)
        viewModel.toggleSeatBot(1)
        assertTrue(viewModel.uiState.value.seats.none { it.isBot })
        viewModel.startMatch()
        viewModel.performAction(WingspanAction.GainFood())
        val after = viewModel.uiState.value
        assertEquals(1, after.matchState!!.actionCounter)
        val nextPlayer = after.matchState!!.currentPlayer
        assertEquals(nextPlayer.name, after.handoffPlayerName)
        viewModel.dismissHandoff()
        assertNull(viewModel.uiState.value.handoffPlayerName)
    }

    @Test
    fun matchMenuCanExposeOnlineRoomChatAction() {
        val viewModel = newViewModel()
        viewModel.setPlayerCount(1)
        viewModel.startMatch()
        var chatOpened = false
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = false) {
                WingspanMatchScreen(
                    uiState = state,
                    viewModel = viewModel,
                    onBack = {},
                    onExitToHub = {},
                    showRoomChat = true,
                    unreadChatCount = 2,
                    onOpenOnlineChat = { chatOpened = true },
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_match_menu_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("guild_menu_chat_btn").assertExists().performClick()
        assertTrue(chatOpened)
    }

    @Test
    fun endGameDialogShowsStandingsAndInvokesCallbacks() {
        var state = WingspanEngine.createMatch(
            matchId = "ui_end",
            seed = 77L,
            expansions = setOf(WingspanExpansion.EUROPEAN),
            seats = listOf(
                SeatConfig("a", "Alice", 0, 0xFF2F7D5BL, isBot = false),
                SeatConfig("b", "Bob", 1, 0xFFC17A3A, isBot = false),
            ),
        )
        while (state.phase == GamePhase.PLAYING) {
            val action = WingspanBotAi.chooseAction(state)!!
            val res = WingspanEngine.applyAction(state, action)
            assertTrue(res.error, res.ok)
            state = res.state
        }
        val scores = WingspanEngine.scoreMatch(state)
        var playAgain = false
        var exit = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                WingspanEndGameDialog(
                    state = state,
                    scores = scores,
                    strings = remember { WingspanStrings(false) },
                    onPlayAgain = { playAgain = true },
                    onExitToHub = { exit = true },
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_end_dialog").assertExists()
        composeTestRule.onNodeWithText("EXPEDITION COMPLETE").assertExists()
        composeTestRule.onNodeWithTag("wingspan_end_play_again").performScrollTo().performClick()
        assertTrue(playAgain)
        assertTrue(!exit)
    }

    @Test
    fun gainFoodDiscardToggleOffPrunesStaleDiceSelection() {
        WingspanDebugScenarios.resetCacheForTests()
        val state = WingspanDebugScenarios.build("food_eggs_optional_slots")!!.state
        val player = state.players[0]
        var captured: WingspanAction.GainFood? = null
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                WingspanGainFoodDialog(
                    state = state,
                    player = player,
                    strings = remember { WingspanStrings(false) },
                    onConfirm = { captured = it },
                    onAuto = {},
                    onDismiss = {},
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_feeder_die_0").performClick()
        composeTestRule.onNodeWithTag("wingspan_feeder_die_1").performClick()
        composeTestRule.onNodeWithTag("wingspan_gain_discard_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_feeder_die_2").performClick()
        composeTestRule.onNodeWithTag("wingspan_gain_discard_toggle").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wingspan_gain_confirm").performClick()
        composeTestRule.waitForIdle()
        val action = captured
        assertNotNull(action)
        assertEquals(2, action!!.dieIndices.size)
        assertEquals(null, action.discardCardId)
        val res = WingspanEngine.applyAction(state, action)
        assertTrue(res.error, res.ok)
    }
}
