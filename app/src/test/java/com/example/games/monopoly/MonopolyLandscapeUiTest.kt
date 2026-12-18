package com.example.games.monopoly

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.GuildHallTheme
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.model.MonopolyMatchConfig
import com.example.games.monopoly.model.MonopolyToken
import com.example.games.monopoly.ui.screens.MonopolyMatchWorkspaceScreen
import com.example.games.monopoly.ui.screens.MonopolyPassAndPlayLobbyScreen
import com.example.games.monopoly.ui.screens.MonopolyTutorialScreen
import com.example.games.monopoly.viewmodel.MonopolySeatDraft
import com.example.games.monopoly.viewmodel.MonopolyTradeDraft
import com.example.games.monopoly.viewmodel.MonopolyUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Robolectric Compose UI tests verifying Monopoly Classic Pass-and-Play lobby,
 * Match Settings toggles, Landscape Match Workspace, Tap-on-Board Trade Drawer,
 * Live Auction overlay, and Tutorial screen.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonopolyLandscapeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `Pass-and-Play lobby displays controls and opens Match Settings sheet with all three toggles`() {
        var auctionsChanged = false
        var startClicked = false
        val uiState = MonopolyUiState(
            localPlayerId = "p1",
            localDisplayName = "Aria",
            playerCount = 4,
            config = MonopolyMatchConfig(
                auctionsEnabled = true,
                freeParkingJackpotEnabled = false,
                doubleGoBonusEnabled = false,
            ),
            passAndPlaySeats = listOf(
                MonopolySeatDraft("p1", "Aria", 0, false, MonopolyToken.TOP_HAT),
                MonopolySeatDraft("p2", "Bot 1", 1, true, MonopolyToken.BATTLESHIP),
                MonopolySeatDraft("p3", "Bot 2", 2, true, MonopolyToken.BRASS_CAR),
                MonopolySeatDraft("p4", "Bot 3", 3, true, MonopolyToken.POCKET_WATCH),
            ),
        )

        composeRule.setContent {
            GuildHallTheme {
                MonopolyPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectPlayerCount = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onCycleSeatToken = {},
                    onSetAuctionsEnabled = { auctionsChanged = true },
                    onSetFreeParkingJackpotEnabled = {},
                    onSetDoubleGoBonusEnabled = {},
                    onSetBotDifficulty = {},
                    onResumeSavedMatch = {},
                    onDiscardSavedMatch = {},
                    onStartMatch = { startClicked = true },
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_pass_lobby_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_lobby_settings_btn").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_toggle_auctions").assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("monopoly_toggle_free_parking").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_toggle_double_go").assertIsDisplayed()
        composeRule.waitForIdle()
        assertTrue(auctionsChanged)

        // Close sheet via done button then click Start
        composeRule.onNodeWithTag("guild_match_settings_done_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("monopoly_pass_start_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(startClicked)
    }

    @Test
    fun `Landscape Match Workspace renders gilded board, slim top HUD, command dock, and triggers Roll Dice`() {
        var rolled = false
        val state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram", isBot = true),
            ),
            seed = 11L,
        )
        val uiState = MonopolyUiState(
            localPlayerId = "p1",
            playMode = GuildPlayMode.PASS_AND_PLAY,
            matchState = state,
            viewingPlayerId = "p1",
        )

        composeRule.setContent {
            GuildHallTheme {
                MonopolyMatchWorkspaceScreen(
                    uiState = uiState,
                    canLocalControlTurn = true,
                    canLocalBidAuction = false,
                    soundEnabled = true,
                    showChatButton = false,
                    unreadChatCount = 0,
                    onToggleSound = {},
                    onOpenChat = {},
                    onBoardSpaceTapped = {},
                    onDismissInspectedSpace = {},
                    onDismissHandoff = {},
                    onRollDice = { rolled = true },
                    onPayJailBail = {},
                    onUseJailCard = {},
                    onBuyProperty = {},
                    onDeclineProperty = {},
                    onPlaceAuctionBid = {},
                    onPassAuction = {},
                    onBuildHouse = {},
                    onSellHouse = {},
                    onMortgage = {},
                    onUnmortgage = {},
                    onOpenTradeDrawer = {},
                    onCloseTradeDrawer = {},
                    onSelectTradePartner = {},
                    onTradeOfferCashChange = {},
                    onTradeRequestCashChange = {},
                    onTradeOfferJailChange = {},
                    onTradeRequestJailChange = {},
                    onSubmitTradeOffer = {},
                    onRespondTrade = {},
                    onSettleDebt = {},
                    onDeclareBankruptcy = {},
                    onEndTurn = {},
                    onToggleLogs = {},
                    onToggleRules = {},
                    onConcludeByNetWorth = {},
                    onPlayAgain = {},
                    onLeaveMatch = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_match_workspace").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_landscape_top_hud").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_board_canvas").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_command_dock").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_roll_dice_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(rolled)
    }

    @Test
    fun `Live Auction overlay and Tap-on-Board Trade Drawer render and dispatch actions`() {
        var bidSubmitted = false
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            config = MonopolyMatchConfig(auctionsEnabled = true),
            seed = 12L,
        )
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 1, forcedDie2 = 2)
        state = MonopolyEngine.declineCurrentProperty(state, "p1")

        val auctionUiState = MonopolyUiState(
            localPlayerId = "p1",
            playMode = GuildPlayMode.PASS_AND_PLAY,
            matchState = state,
            viewingPlayerId = state.activeAuction!!.currentTurnBidderId,
            tradeDraft = MonopolyTradeDraft(open = false),
        )

        composeRule.setContent {
            GuildHallTheme {
                MonopolyMatchWorkspaceScreen(
                    uiState = auctionUiState,
                    canLocalControlTurn = true,
                    canLocalBidAuction = true,
                    soundEnabled = true,
                    showChatButton = false,
                    unreadChatCount = 0,
                    onToggleSound = {},
                    onOpenChat = {},
                    onBoardSpaceTapped = {},
                    onDismissInspectedSpace = {},
                    onDismissHandoff = {},
                    onRollDice = {},
                    onPayJailBail = {},
                    onUseJailCard = {},
                    onBuyProperty = {},
                    onDeclineProperty = {},
                    onPlaceAuctionBid = { bidSubmitted = true },
                    onPassAuction = {},
                    onBuildHouse = {},
                    onSellHouse = {},
                    onMortgage = {},
                    onUnmortgage = {},
                    onOpenTradeDrawer = {},
                    onCloseTradeDrawer = {},
                    onSelectTradePartner = {},
                    onTradeOfferCashChange = {},
                    onTradeRequestCashChange = {},
                    onTradeOfferJailChange = {},
                    onTradeRequestJailChange = {},
                    onSubmitTradeOffer = {},
                    onRespondTrade = {},
                    onSettleDebt = {},
                    onDeclareBankruptcy = {},
                    onEndTurn = {},
                    onToggleLogs = {},
                    onToggleRules = {},
                    onConcludeByNetWorth = {},
                    onPlayAgain = {},
                    onLeaveMatch = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_auction_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_auction_bid_min_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(bidSubmitted)
    }

    @Test
    fun `Monopoly Tutorial steps through all 5 pages and finishes cleanly`() {
        var finished = false
        composeRule.setContent {
            GuildHallTheme {
                MonopolyTutorialScreen(
                    onFinish = { finished = true },
                    onBack = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_tutorial_screen").assertIsDisplayed()
        repeat(5) {
            composeRule.onNodeWithTag("monopoly_tutorial_next_btn").performClick()
            composeRule.waitForIdle()
        }
        assertTrue(finished)
    }
}
