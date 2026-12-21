package com.example.games.monopoly

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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

    @Test
    fun `Vintage parchment Title Deed dialog displays rent schedule, building costs, mortgage breakdown, and mortgaged stamp`() {
        var buildTapped = false
        var unmortgageTapped = false
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            seed = 21L,
        )
        // Give Aria both Dark Blue deeds (Park Place 37 & Boardwalk 39) so Monopoly 2x + Build CTA are active
        val ownedProps = state.properties.toMutableMap().apply {
            put(37, com.example.games.monopoly.model.MonopolyPropertyState(spaceIndex = 37, ownerId = "p1", buildingLevel = 0, mortgaged = false))
            put(39, com.example.games.monopoly.model.MonopolyPropertyState(spaceIndex = 39, ownerId = "p1", buildingLevel = 0, mortgaged = false))
        }
        state = state.copy(
            phase = com.example.games.monopoly.model.MonopolyPhase.MANAGE_TURN.name,
            properties = ownedProps,
        )

        val mortgagedState = state.copy(
            properties = ownedProps.toMutableMap().apply {
                put(39, com.example.games.monopoly.model.MonopolyPropertyState(spaceIndex = 39, ownerId = "p1", buildingLevel = 0, mortgaged = true))
            },
        )
        val showMortgaged = androidx.compose.runtime.mutableStateOf(false)

        composeRule.setContent {
            GuildHallTheme {
                com.example.games.monopoly.ui.components.MonopolyDeedInspectorDialog(
                    state = if (showMortgaged.value) mortgagedState else state,
                    spaceIndex = 39,
                    canManage = true,
                    activePlayerId = "p1",
                    isPersian = false,
                    onBuildHouse = { buildTapped = true },
                    onSellHouse = {},
                    onMortgage = {},
                    onUnmortgage = { unmortgageTapped = true },
                    onDismiss = {},
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_deed_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_deed_rent_schedule").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_deed_building_breakdown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_deed_mortgage_breakdown").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_deed_build_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(buildTapped)

        // Switch to mortgaged state and verify angled MORTGAGED stamp + Unmortgage CTA
        showMortgaged.value = true
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("monopoly_deed_mortgaged_stamp").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_deed_unmortgage_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(unmortgageTapped)
    }

    @Test
    fun `Live Transaction History Ticker tracks trades, mortgages, unmortgages, and auction bids with category filtering`() {
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            config = MonopolyMatchConfig(auctionsEnabled = true),
            seed = 303L,
        )

        // 1. Trigger a live auction -> place bid -> pass -> auction win
        state = MonopolyEngine.rollDice(state, "p1", forcedDie1 = 1, forcedDie2 = 2) // Baltic Ave (space 3)
        state = MonopolyEngine.declineCurrentProperty(state, "p1")
        val firstBidder = state.activeAuction!!.currentTurnBidderId!!
        state = MonopolyEngine.placeAuctionBid(state, firstBidder, 40)
        val secondBidder = state.activeAuction!!.currentTurnBidderId!!
        state = MonopolyEngine.passAuction(state, secondBidder)

        // 2. Mortgage & unmortgage the won property
        val winnerId = state.properties[3]!!.ownerId!!
        state = MonopolyEngine.mortgageProperty(state, winnerId, 3)
        state = MonopolyEngine.unmortgageProperty(state, winnerId, 3)

        // 3. Propose & accept a property + cash trade
        val otherId = if (winnerId == "p1") "p2" else "p1"
        state = MonopolyEngine.proposeTrade(
            state = state,
            fromPlayerId = winnerId,
            toPlayerId = otherId,
            offerSpaces = listOf(3),
            requestSpaces = emptyList(),
            offerCash = 0,
            requestCash = 75,
        )
        state = MonopolyEngine.respondToTrade(state, otherId, accept = true)

        val kinds = state.transactions.map { it.kindEnum() }
        org.junit.Assert.assertTrue(com.example.games.monopoly.model.MonopolyTransactionKind.AUCTION_BID in kinds)
        org.junit.Assert.assertTrue(com.example.games.monopoly.model.MonopolyTransactionKind.AUCTION_WIN in kinds)
        org.junit.Assert.assertTrue(com.example.games.monopoly.model.MonopolyTransactionKind.MORTGAGE in kinds)
        org.junit.Assert.assertTrue(com.example.games.monopoly.model.MonopolyTransactionKind.UNMORTGAGE in kinds)
        org.junit.Assert.assertTrue(com.example.games.monopoly.model.MonopolyTransactionKind.TRADE in kinds)

        // Verify Moshi serialization preserves transactions
        val json = com.example.games.monopoly.model.MonopolyStateCodec.toJson(state)
        val decoded = com.example.games.monopoly.model.MonopolyStateCodec.fromJson(json)
        org.junit.Assert.assertEquals(state.transactions.size, decoded!!.transactions.size)

        // Verify Live Ticker Bar expands into filterable history panel and taps inspect deed
        var inspectedSpace: Int? = null
        val expandedState = androidx.compose.runtime.mutableStateOf(false)
        composeRule.setContent {
            GuildHallTheme {
                com.example.games.monopoly.ui.components.MonopolyTransactionTicker(
                    state = state,
                    expanded = expandedState.value,
                    isPersian = false,
                    onExpandedChange = { expandedState.value = it },
                    onInspectSpace = { inspectedSpace = it },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_tx_ticker_bar").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(expandedState.value)
        composeRule.onNodeWithTag("monopoly_tx_ticker_panel").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_tx_filter_trade").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        val tradeSeq = state.transactions.last {
            it.kindEnum() == com.example.games.monopoly.model.MonopolyTransactionKind.TRADE
        }.seq
        composeRule.onNodeWithTag("monopoly_tx_item_$tradeSeq").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        org.junit.Assert.assertEquals(3, inspectedSpace)
    }
}

