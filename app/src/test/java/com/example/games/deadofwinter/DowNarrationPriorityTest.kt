package com.example.games.deadofwinter

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowActiveCrossroads
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.model.DowGameSettings
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.screens.DowMatchWorkspaceScreen
import com.example.games.deadofwinter.viewmodel.DowActionFocus
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Narration priority: the board must never show the bot ticker and the focus camera at the
 * same time, and neither may cover a modal that already owns the screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class DowNarrationPriorityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun match() = DowEngine.createNewMatch(
        seats = listOf(
            LobbySeat("p1", "Aria", 0, host = true),
            LobbySeat("p2", "Winter Bot", 1, isBot = true),
            LobbySeat("p3", "Quiet Bot", 2, isBot = true),
        ),
        mode = GameMode.PASS_AND_PLAY,
        settings = DowGameSettings(randomSeed = 71L, crossroadsEnabled = true),
        sessionId = "dow_narration_priority",
    )

    private fun focus() = DowActionFocus(
        sequence = 1L,
        actionType = "SEARCH",
        labelEn = "Search",
        labelFa = "جست‌وجو",
        locationId = null,
        survivorId = null,
    )

    private fun notice() = DowBotActionNotice(
        id = 1L,
        playerName = "Winter Bot",
        labelEn = "Search",
        labelFa = "جست‌وجو",
        detailEn = "Grocery Store",
        detailFa = "فروشگاه",
    )

    @Test
    fun tickerWinsOverTheFocusCameraWhenBothAreQueued() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val state = match()
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = state,
                        actionFocus = focus(),
                        botActionNotices = listOf(notice()),
                        botActionNoticeBeatsMs = listOf(1_500L),
                        selectedSurvivorId = state.players.first().survivors.firstOrNull()?.instanceId,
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

        // The ticker owns the slot: with a queued notice the focus camera must not render
        // even though an action focus is present. (Asserting the focus node is absent is the
        // stable signal here; the ticker itself animates in over a frame.)
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("dow_action_focus_pulse", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun anOpenCrossroadsModalSuppressesBothNarrationCards() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = DowSessionViewModel(app)
        val base = match()
        val card = DowContent.crossroads.first()
        val state = base.copy(
            activeCrossroads = DowActiveCrossroads(
                cardId = card.id,
                playerId = "p1",
                triggeredByAction = "ANY",
            ),
        )
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowMatchWorkspaceScreen(
                    uiState = DowUiState(
                        localPlayerId = "p1",
                        viewingPlayerId = "p1",
                        gameState = state,
                        actionFocus = focus(),
                        botActionNotices = listOf(notice()),
                        botActionNoticeBeatsMs = listOf(1_500L),
                        selectedSurvivorId = state.players.first().survivors.firstOrNull()?.instanceId,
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

        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.mainClock.advanceTimeByFrame()
        composeTestRule.onNodeWithTag("dow_bot_action_ticker", useUnmergedTree = true).assertDoesNotExist()
        composeTestRule.onNodeWithTag("dow_action_focus_pulse", useUnmergedTree = true).assertDoesNotExist()
    }
}
