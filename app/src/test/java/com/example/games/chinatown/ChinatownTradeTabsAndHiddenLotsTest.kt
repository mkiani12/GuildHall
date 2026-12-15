package com.example.games.chinatown

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownSmartBotEngine
import com.example.games.chinatown.engine.ChinatownStateCodec
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.ui.components.TradeDeskPanel
import com.example.games.chinatown.viewmodel.TradeDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ChinatownTradeTabsAndHiddenLotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun threeSeats() = listOf(
        LobbySeat("p1", "Alice", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("p2", "Bot Bob", 1, ready = true, host = false, avatarId = 1, isBot = true),
        LobbySeat("p3", "Cara", 2, ready = true, host = false, avatarId = 2, isBot = false),
    )

    @Test
    fun `lot selections by bots and early players stay hidden until all players confirm`() {
        var state = ChinatownEngine.createNewGame(
            sessionId = "hidden_lots_test",
            mode = GameMode.PASS_AND_PLAY,
            seats = threeSeats(),
            seed = 77L,
        )
        assertEquals(GamePhase.DEAL_LOTS, state.phaseEnum())

        // Bot Bob confirms first
        val botAction = ChinatownSmartBotEngine.nextActionForBot(state, "p2")!!
        val botChosenLots = botAction.keptLotIds.sorted()
        assertEquals(5, botChosenLots.size)
        state = ChinatownEngine.applyAction(state, botAction).getOrThrow()

        // Alice confirms second (Cara still has not finalized)
        val aliceKeep = state.playerById("p1")!!.dealtLotIds.take(5).sorted()
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("k_p1", "p1", ActionTypes.KEEP_LOTS, keptLotIds = aliceKeep),
        ).getOrThrow()

        // Still in DEAL_LOTS; boardLots has ZERO claimed plots and ownedLotsForPlayer is empty
        assertEquals(GamePhase.DEAL_LOTS, state.phaseEnum())
        assertTrue(state.boardLots.values.none { it.ownerId != null })
        assertTrue(ChinatownEngine.ownedLotsForPlayer(state, "p1").isEmpty())
        assertTrue(ChinatownEngine.ownedLotsForPlayer(state, "p2").isEmpty())
        assertTrue(ChinatownEngine.ownedLotsForPlayer(state, "p3").isEmpty())

        // Hidden selections stored in pendingKeptLotIds and survive codec round-trip
        assertEquals(aliceKeep, state.playerById("p1")!!.pendingKeptLotIds)
        assertEquals(botChosenLots, state.playerById("p2")!!.pendingKeptLotIds)
        assertTrue(state.playerById("p3")!!.pendingKeptLotIds.isEmpty())
        val roundTripped = ChinatownStateCodec.decodeState(ChinatownStateCodec.encodeState(state))!!
        assertEquals(botChosenLots, roundTripped.playerById("p2")!!.pendingKeptLotIds)

        // Ledger must not leak bot or early player lot numbers before final reveal
        val preRevealLedger = state.ledger.joinToString("\n") { it.summary }
        assertFalse(preRevealLedger.contains("claimed plots"))
        botChosenLots.forEach { id -> assertFalse(preRevealLedger.contains("#$id")) }

        // Cara confirms last -> all 15 lots revealed simultaneously, shops auto-collected in Pass-and-Play, and phase moves directly to TRADE
        val caraKeep = state.playerById("p3")!!.dealtLotIds.take(5).sorted()
        state = ChinatownEngine.applyAction(
            state,
            PlayerAction("k_p3", "p3", ActionTypes.KEEP_LOTS, keptLotIds = caraKeep),
        ).getOrThrow()

        assertEquals(GamePhase.TRADE, state.phaseEnum())
        assertTrue(state.players.all { it.shopsDrawnThisYear && it.shopHand.size == 5 })
        assertEquals(aliceKeep, ChinatownEngine.ownedLotsForPlayer(state, "p1").map { it.lotId }.sorted())
        assertEquals(botChosenLots, ChinatownEngine.ownedLotsForPlayer(state, "p2").map { it.lotId }.sorted())
        assertEquals(caraKeep, ChinatownEngine.ownedLotsForPlayer(state, "p3").map { it.lotId }.sorted())
        assertTrue(state.players.all { it.pendingKeptLotIds.isEmpty() })

        val postRevealLedger = state.ledger.joinToString("\n") { it.summary }
        assertTrue(postRevealLedger.contains("Alice claimed plots"))
        assertTrue(postRevealLedger.contains("Bot Bob claimed plots"))
        assertTrue(postRevealLedger.contains("Cara claimed plots"))
    }

    @Test
    fun `trade desk renders separate give and receive tabs with live selection counts`() {
        var base = ChinatownEngine.createNewGame(
            sessionId = "trade_tabs_ui_test",
            mode = GameMode.PASS_AND_PLAY,
            seats = threeSeats(),
            seed = 123L,
        )
        val lots = base.boardLots.toMutableMap()
        lots["1"] = LotState(1, ownerId = "p1")
        lots["2"] = LotState(2, ownerId = "p2")
        val p1Shop = BusinessType.TEA_HOUSE.name
        val p2Shop = BusinessType.FLORIST.name
        val readyPlayers = base.players.map { p ->
            when (p.id) {
                "p1" -> p.copy(lotSelectionDone = true, shopsDrawnThisYear = true, shopHand = listOf(p1Shop))
                "p2" -> p.copy(lotSelectionDone = true, shopsDrawnThisYear = true, shopHand = listOf(p2Shop))
                else -> p.copy(lotSelectionDone = true, shopsDrawnThisYear = true)
            }
        }
        base = base.copy(phase = GamePhase.TRADE.name, boardLots = lots, players = readyPlayers)

        var draft by mutableStateOf(TradeDraft(partnerId = "p2"))

        composeRule.setContent {
            GuildHallTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    TradeDeskPanel(
                        gameState = base,
                        viewingPlayer = base.playerById("p1")!!,
                        tradeDraft = draft,
                        onUpdateDraft = { reducer -> draft = reducer(draft) },
                        onSendOffer = {},
                        onRespondOffer = { _, _ -> },
                        onCounterOffer = {},
                        onToggleDoneTrading = {},
                        onOpenTradeDeskModal = {},
                        isFullScreen = true,
                    )
                }
            }
        }

        // Both Give & Receive tabs start with count 0; only Give tab content is mounted
        composeRule.onNodeWithTag("trade_side_tab_give").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("trade_side_tab_receive").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("trade_side_tab_give_count", useUnmergedTree = true).assertTextEquals("0")
        composeRule.onNodeWithTag("trade_side_tab_receive_count", useUnmergedTree = true).assertTextEquals("0")
        composeRule.onNodeWithTag("trade_give_deed_1").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("trade_receive_deed_2").assertDoesNotExist()

        // Select Give plot #1 and Give shop -> Give count becomes 2
        composeRule.onNodeWithTag("trade_give_deed_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("trade_give_shop_$p1Shop").performScrollTo().performClick()
        composeRule.onNodeWithTag("trade_side_tab_give_count", useUnmergedTree = true).assertTextEquals("2")
        composeRule.onNodeWithTag("trade_side_tab_receive_count", useUnmergedTree = true).assertTextEquals("0")

        // Switch to Receive tab -> Give controls unmount, Receive controls mount, select plot #2 + shop -> count 2
        composeRule.onNodeWithTag("trade_side_tab_receive").performScrollTo().performClick()
        composeRule.onNodeWithTag("trade_give_deed_1").assertDoesNotExist()
        composeRule.onNodeWithTag("trade_receive_deed_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("trade_receive_shop_$p2Shop").performScrollTo().performClick()
        composeRule.onNodeWithTag("trade_side_tab_give_count", useUnmergedTree = true).assertTextEquals("2")
        composeRule.onNodeWithTag("trade_side_tab_receive_count", useUnmergedTree = true).assertTextEquals("2")
        composeRule.onNodeWithTag("trade_counts_summary_strip").performScrollTo().assertIsDisplayed()
    }
}
