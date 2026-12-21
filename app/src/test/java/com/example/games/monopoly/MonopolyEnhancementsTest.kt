package com.example.games.monopoly

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.audio.BoardSfx
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.GuildHallTheme
import com.example.games.monopoly.engine.MonopolyAudioCueDetector
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.engine.MonopolySeatSpec
import com.example.games.monopoly.engine.MonopolyTradeEquityCalculator
import com.example.games.monopoly.engine.TradeFairnessVerdict
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyDrawnCard
import com.example.games.monopoly.model.MonopolyPropertyState
import com.example.games.monopoly.ui.screens.MonopolyMatchWorkspaceScreen
import com.example.games.monopoly.viewmodel.MonopolyTradeDraft
import com.example.games.monopoly.viewmodel.MonopolyUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Unit & Robolectric UI tests covering:
 * 1. Vintage Monopoly audio cue detection (dice roll, buy property, pay rent, pass GO, card draw)
 * 2. Strategic Trade Equity Calculator & Auto-Balance Cash helper drawer
 * 3. Vintage Parlor Chance / Community Chest Card Reveal Dialog & recall chip UX
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonopolyEnhancementsTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `MonopolyAudioCueDetector triggers dice roll, buy property, pay rent, pass GO, and card draw`() {
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            seed = 1935L,
        )

        // 1. Dice roll -> MONOPOLY_DICE_ROLL
        val afterRoll = MonopolyEngine.rollDice(base, "p1", forcedDie1 = 1, forcedDie2 = 2) // lands on Baltic (3)
        val rollCues = MonopolyAudioCueDetector.detectCues(base, afterRoll).map { it.sfx }
        assertTrue(BoardSfx.MONOPOLY_DICE_ROLL in rollCues)

        // 2. Buy property -> MONOPOLY_BUY_PROPERTY
        val afterBuy = MonopolyEngine.buyCurrentProperty(afterRoll, "p1")
        val buyCues = MonopolyAudioCueDetector.detectCues(afterRoll, afterBuy).map { it.sfx }
        assertTrue(BoardSfx.MONOPOLY_BUY_PROPERTY in buyCues)

        // 3. Pay rent when opponent lands on owned space -> MONOPOLY_PAY_RENT + MONOPOLY_DICE_ROLL
        val p2Turn = MonopolyEngine.endTurn(afterBuy, "p1")
        val p2PaidRent = MonopolyEngine.rollDice(p2Turn, "p2", forcedDie1 = 1, forcedDie2 = 2)
        val rentCues = MonopolyAudioCueDetector.detectCues(p2Turn, p2PaidRent).map { it.sfx }
        assertTrue(BoardSfx.MONOPOLY_DICE_ROLL in rentCues)
        assertTrue(BoardSfx.MONOPOLY_PAY_RENT in rentCues)

        // 4. Pass GO -> MONOPOLY_PASS_GO
        val nearGo = base.copy(
            players = base.players.map { if (it.id == "p1") it.copy(position = 38) else it },
        )
        val passedGo = MonopolyEngine.rollDice(nearGo, "p1", forcedDie1 = 2, forcedDie2 = 3) // wraps to 3
        val goCues = MonopolyAudioCueDetector.detectCues(nearGo, passedGo).map { it.sfx }
        assertTrue(BoardSfx.MONOPOLY_PASS_GO in goCues)

        // 5. Draw Chance card -> MONOPOLY_CARD_DRAW
        val landedChance = MonopolyEngine.rollDice(base, "p1", forcedDie1 = 3, forcedDie2 = 4) // space 7 = Chance
        val cardCues = MonopolyAudioCueDetector.detectCues(base, landedChance).map { it.sfx }
        assertTrue(BoardSfx.MONOPOLY_CARD_DRAW in cardCues)
    }

    @Test
    fun `MonopolyTradeEquityCalculator rewards monopoly completion and computes fair cash balance`() {
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            seed = 77L,
        )
        // Give p1 Boardwalk (39) and St. James (16); give p2 Park Place (37) and Tennessee (18) + New York (19)
        val props = state.properties.toMutableMap()
        props[39] = MonopolyPropertyState(spaceIndex = 39, ownerId = "p1")
        props[16] = MonopolyPropertyState(spaceIndex = 16, ownerId = "p1")
        props[37] = MonopolyPropertyState(spaceIndex = 37, ownerId = "p2")
        props[18] = MonopolyPropertyState(spaceIndex = 18, ownerId = "p2")
        props[19] = MonopolyPropertyState(spaceIndex = 19, ownerId = "p2")
        state = state.copy(properties = props)

        // p1 asks for Park Place (37, $350, completes Dark Blue monopoly for p1!) while offering only $100 cash
        val lopsided = MonopolyTradeEquityCalculator.evaluate(
            state = state,
            proposerId = "p1",
            partnerId = "p2",
            offerSpaces = emptySet(),
            requestSpaces = setOf(37),
            offerCash = 100,
            requestCash = 0,
            offerJailCards = 0,
            requestJailCards = 0,
        )
        assertEquals(TradeFairnessVerdict.STRONGLY_FAVORS_PROPOSER, lopsided.verdict)
        assertTrue(MonopolyColorGroup.DARK_BLUE in lopsided.partnerGivesValuation.completedMonopolies)
        assertTrue(lopsided.partnerGivesValuation.synergyBonus > 0)
        assertTrue(lopsided.balancedOfferCash > 350)

        // Applying the recommended balancedOfferCash yields an EVEN_DEAL
        val balanced = MonopolyTradeEquityCalculator.evaluate(
            state = state,
            proposerId = "p1",
            partnerId = "p2",
            offerSpaces = emptySet(),
            requestSpaces = setOf(37),
            offerCash = lopsided.balancedOfferCash,
            requestCash = lopsided.balancedRequestCash,
            offerJailCards = 0,
            requestJailCards = 0,
        )
        assertEquals(TradeFairnessVerdict.EVEN_DEAL, balanced.verdict)
    }

    @Test
    fun `Card Reveal Dialog displays drawn Chance card and dismisses cleanly on Continue`() {
        var dismissed = false
        val base = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram", isBot = true),
            ),
            seed = 99L,
        )
        val withCard = base.copy(
            lastDrawnCard = MonopolyDrawnCard(
                deck = MonopolyCardDeck.CHANCE.name,
                cardId = "ch_dividend",
                titleEn = "Bank Dividend",
                titleFa = "سود سهام بانک",
                bodyEn = "Bank pays you dividend of $50.",
                bodyFa = "بانک ۵۰ دلار سود سهام به شما پرداخت می‌کند.",
                drawnByPlayerId = "p1",
                seq = 1,
            ),
        )
        val uiState = MonopolyUiState(
            localPlayerId = "p1",
            playMode = GuildPlayMode.PASS_AND_PLAY,
            matchState = withCard,
            viewingPlayerId = "p1",
            dismissedCardSeq = 0,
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
                    onRollDice = {},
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
                    onDismissDrawnCard = { dismissed = true },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_card_reveal_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_card_dialog_continue_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertTrue(dismissed)
    }

    @Test
    fun `Trade Equity Calculator Helper Drawer opens during live trade and triggers Auto-Balance Cash`() {
        var appliedOfferCash = -1
        var state = MonopolyEngine.createMatch(
            seats = listOf(
                MonopolySeatSpec("p1", "Aria"),
                MonopolySeatSpec("p2", "Bram"),
            ),
            seed = 101L,
        )
        val props = state.properties.toMutableMap()
        props[39] = MonopolyPropertyState(spaceIndex = 39, ownerId = "p2")
        state = state.copy(properties = props)

        val uiState = MonopolyUiState(
            localPlayerId = "p1",
            playMode = GuildPlayMode.PASS_AND_PLAY,
            matchState = state,
            viewingPlayerId = "p1",
            tradeDraft = MonopolyTradeDraft(
                open = true,
                partnerPlayerId = "p2",
                requestSpaces = setOf(39),
                offerCash = 50,
                showEquityCalculator = true,
            ),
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
                    onRollDice = {},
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
                    onApplyTradeCashBalance = { offer, _ -> appliedOfferCash = offer },
                )
            }
        }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("monopoly_trade_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_equity_calculator_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("monopoly_equity_autobalance_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(400, appliedOfferCash)
    }
}
