package com.example.games.chinatown

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.unit.dp
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.theme.GuildHallTheme
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownMapVision
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.ui.screens.MatchWorkspaceScreen
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h412dp-land")
class ChinatownLandscapeRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun threeSeats() = listOf(
        LobbySeat("p1", "Alice", 0, ready = true, host = true, avatarId = 0, isBot = false),
        LobbySeat("p2", "Bot Bob", 1, ready = true, host = false, avatarId = 1, isBot = true),
        LobbySeat("p3", "Cara", 2, ready = true, host = false, avatarId = 2, isBot = false),
    )

    private fun buildRichTradeState(): com.example.games.chinatown.model.GameState {
        val base = ChinatownEngine.createNewGame(
            sessionId = "landscape_vision_test",
            mode = GameMode.PASS_AND_PLAY,
            seats = threeSeats(),
            seed = 1965L,
        )
        // Find an orthogonal chain in Block 1 so chain/synergy tests are deterministic
        val block1Lots = ChinatownBoardLayout.lots.filter { it.blockId == 1 }
        val lotA = block1Lots.first()
        val lotB = block1Lots.first { it.lotId in ChinatownBoardLayout.neighborsOf(lotA.lotId) }
        val lotC = block1Lots.first {
            it.lotId != lotA.lotId && it.lotId != lotB.lotId && it.lotId in ChinatownBoardLayout.neighborsOf(lotB.lotId)
        }
        val lotRivalAdj = block1Lots.firstOrNull {
            it.lotId !in setOf(lotA.lotId, lotB.lotId, lotC.lotId) &&
                (it.lotId in ChinatownBoardLayout.neighborsOf(lotA.lotId) ||
                    it.lotId in ChinatownBoardLayout.neighborsOf(lotB.lotId) ||
                    it.lotId in ChinatownBoardLayout.neighborsOf(lotC.lotId))
        } ?: ChinatownBoardLayout.lots.first { it.blockId == 2 }

        val updatedLots = base.boardLots.toMutableMap()
        // Alice owns lotA (Tea House), lotB (Tea House), lotC (vacant adjacent)
        updatedLots[lotA.lotId.toString()] = LotState(lotA.lotId, "p1", BusinessType.TEA_HOUSE.name)
        updatedLots[lotB.lotId.toString()] = LotState(lotB.lotId, "p1", BusinessType.TEA_HOUSE.name)
        updatedLots[lotC.lotId.toString()] = LotState(lotC.lotId, "p1", null)
        // Bot Bob owns lotRivalAdj (adjacent to Alice's plots!)
        updatedLots[lotRivalAdj.lotId.toString()] = LotState(lotRivalAdj.lotId, "p2", null)

        val updatedPlayers = base.players.map { p ->
            when (p.id) {
                "p1" -> p.copy(
                    lotSelectionDone = true,
                    shopsDrawnThisYear = true,
                    shopHand = listOf(BusinessType.TEA_HOUSE.name, BusinessType.FACTORY.name),
                )
                "p2" -> p.copy(
                    lotSelectionDone = true,
                    shopsDrawnThisYear = true,
                    shopHand = listOf(BusinessType.LAUNDRY.name),
                )
                else -> p.copy(lotSelectionDone = true, shopsDrawnThisYear = true)
            }
        }
        return base.copy(
            phase = GamePhase.TRADE.name,
            boardLots = updatedLots,
            players = updatedPlayers,
            tradeOffers = listOf(
                TradeOffer(
                    offerId = "offer_badge_test",
                    fromPlayerId = "p2",
                    toPlayerId = "p1",
                    offeredCash = 20_000,
                    requestedLots = listOf(lotC.lotId),
                    status = TradeStatus.PENDING.name,
                    createdYear = 1,
                ),
            ),
        )
    }

    @Test
    fun `map vision computes chains build income deltas rival synergy and trade arcs`() {
        val tradeState = buildRichTradeState()
        val aliceLots = ChinatownEngine.ownedLotsForPlayer(tradeState, "p1")
        val bobLots = ChinatownEngine.ownedLotsForPlayer(tradeState, "p2")
        val aliceVacant = aliceLots.first { it.businessType == null }
        val aliceBuilt = aliceLots.first { it.businessType != null }
        val bobLot = bobLots.first()

        // 1. Trade phase vision: chains, rival synergy, active draft highlights & trade arcs
        val draft = TradeDraft(
            partnerId = "p2",
            offeredLots = setOf(aliceBuilt.lotId),
            requestedLots = setOf(bobLot.lotId),
        )
        val tradeVision = ChinatownMapVision.evaluate(
            gameState = tradeState,
            viewingPlayerId = "p1",
            selectedShopToBuild = null,
            tradeDraft = draft,
            isTradePanelActive = true,
        )

        assertEquals(1, tradeVision.chains.size)
        val teaChain = tradeVision.chains.first()
        assertEquals(2, teaChain.summary.lotIds.size)
        assertEquals(1, teaChain.adjacentEdges.size)
        assertFalse(teaChain.complete) // Tea House maxSize is 4
        assertTrue(bobLot.lotId in tradeVision.rivalSynergyLotIds)
        assertTrue(aliceBuilt.lotId in tradeVision.tradeGiveLotIds)
        assertTrue(bobLot.lotId in tradeVision.tradeReceiveLotIds)
        assertEquals(1, tradeVision.tradeArcs.size)

        // 2. Build phase vision: exact income delta on vacant lot adjacent to 2-tile Tea House
        val buildState = tradeState.copy(phase = GamePhase.BUILD.name)
        val buildVision = ChinatownMapVision.evaluate(
            gameState = buildState,
            viewingPlayerId = "p1",
            selectedShopToBuild = BusinessType.TEA_HOUSE.name,
            tradeDraft = TradeDraft(),
            isTradePanelActive = false,
        )
        val opp = buildVision.buildOpportunities[aliceVacant.lotId]
        assertNotNull("Vacant adjacent lot should be a legal build opportunity", opp)
        assertEquals(3, opp!!.resultingSize)
        assertTrue("Extending Tea House from 2 to 3 should connect existing chain", opp.connectsExisting)
        val expectedDelta = ChinatownEngine.payoutFor(BusinessType.TEA_HOUSE, 3) -
            ChinatownEngine.payoutFor(BusinessType.TEA_HOUSE, 2)
        assertEquals(expectedDelta, opp.incomeDelta)
    }

    @Test
    fun `landscape workspace positions edge handle on dock seam gives generous scroll height and scopes toast to map top left`() {
        val initialState = buildRichTradeState()
        var uiState by mutableStateOf(
            SessionUiState(
                gameState = initialState,
                viewingPlayerId = "p1",
                tradeDraft = TradeDraft(partnerId = "p2"),
                bannerMessage = "Bot Bob offered a Chinatown deal!",
            ),
        )

        composeRule.setContent {
            GuildHallTheme(darkTheme = true) {
                MatchWorkspaceScreen(
                    uiState = uiState,
                    soundEnabled = true,
                    canReplaceWithBot = false,
                    onToggleSound = {},
                    onFocusBlock = { block -> uiState = uiState.copy(focusedBlockId = block) },
                    onLotTapped = { lot -> uiState = uiState.copy(inspectedLotId = lot) },
                    onToggleKeepLot = {},
                    onConfirmKeepLots = {},
                    onDrawShops = {},
                    onSelectShopToBuild = { shop -> uiState = uiState.copy(selectedShopToBuild = shop) },
                    onUpdateTradeDraft = { updater -> uiState = uiState.copy(tradeDraft = updater(uiState.tradeDraft)) },
                    onSendTradeOffer = {},
                    onRespondTradeOffer = { _, _ -> },
                    onCounterTradeOffer = {},
                    onToggleDoneTrading = {},
                    onToggleDoneBuilding = {},
                    onAdvanceIncome = {},
                    onRevealPrivacyCurtain = {},
                    onSwitchPassAndPlayPlayer = {},
                    onReplacePlayerWithBot = {},
                    onDismissEndGameAwards = {},
                    onReplayEndGameAwards = {},
                    onClearBanner = { uiState = uiState.copy(bannerMessage = null) },
                    onRematchPassAndPlay = {},
                    onExitToHub = {},
                )
            }
        }

        composeRule.waitForIdle()

        // Core landscape regions present
        val hudBounds = composeRule.onNodeWithTag("chinatown_landscape_top_hud").assertIsDisplayed().getUnclippedBoundsInRoot()
        val mapBounds = composeRule.onNodeWithTag("chinatown_board_canvas").assertIsDisplayed().getUnclippedBoundsInRoot()
        val dockBounds = composeRule.onNodeWithTag("chinatown_landscape_command_dock").assertIsDisplayed().getUnclippedBoundsInRoot()
        val collapseBounds = composeRule.onNodeWithTag("chinatown_dock_collapse_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val scrollBounds = composeRule.onNodeWithTag("chinatown_dock_scroll_list").assertIsDisplayed().getUnclippedBoundsInRoot()
        val toastBounds = composeRule.onNodeWithTag("chinatown_banner_bar").assertIsDisplayed().getUnclippedBoundsInRoot()

        // 1. Edge-mounted collapse arrow sits flush on the outer left edge of the dock (0dp interior footprint)
        assertTrue(
            "Collapse handle (${collapseBounds.right}) should sit on outer left edge of dock (${dockBounds.left})",
            collapseBounds.right <= dockBounds.left + 2.dp,
        )

        // 2. Unified scroll region spans >70% of dock height even on 412dp landscape phones
        val dockHeight = (dockBounds.bottom - dockBounds.top).value
        val scrollHeight = (scrollBounds.bottom - scrollBounds.top).value
        assertTrue(
            "Scroll area ($scrollHeight dp) should span >70% of dock height ($dockHeight dp)",
            scrollHeight / dockHeight > 0.70f,
        )

        // 3. Top-left map-only toast stays below HUD, inside map, compact, and never overlaps dock
        assertTrue("Toast top should be below Top HUD", toastBounds.top >= hudBounds.bottom - 1.dp)
        assertTrue("Toast right should never overlap Command Dock", toastBounds.right <= dockBounds.left + 1.dp)
        val mapWidth = (mapBounds.right - mapBounds.left).value
        val toastWidth = (toastBounds.right - toastBounds.left).value
        assertTrue("Toast width ($toastWidth dp) should stay compact (<65% of map $mapWidth dp)", toastWidth < mapWidth * 0.65f)

        // 3b. All 3 sidebar tabs (Play, Trade, Clans — Logs moved to Top HUD) & inline pill badge render cleanly
        val playTabBounds = composeRule.onNodeWithTag("chinatown_dock_tab_play").assertIsDisplayed().getUnclippedBoundsInRoot()
        val tradeTabBounds = composeRule.onNodeWithTag("chinatown_dock_tab_trade").assertIsDisplayed().getUnclippedBoundsInRoot()
        val clansTabBounds = composeRule.onNodeWithTag("chinatown_dock_tab_clans").assertIsDisplayed().getUnclippedBoundsInRoot()
        assertEquals(0, composeRule.onAllNodesWithTag("chinatown_dock_tab_log").fetchSemanticsNodes().size)
        val tradeBadgeBounds = composeRule.onNodeWithTag("chinatown_dock_tab_badge_trade", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        val allTabs = listOf(playTabBounds, tradeTabBounds, clansTabBounds)
        allTabs.forEachIndexed { idx, bounds ->
            assertTrue("Tab #$idx must stay inside dock bounds", bounds.left >= dockBounds.left && bounds.right <= dockBounds.right + 1.dp)
            assertTrue("Tab #$idx width (${bounds.right - bounds.left}) must be >= 40.dp", (bounds.right - bounds.left) >= 40.dp)
            if (idx > 0) {
                assertTrue("Tab #$idx must not overlap previous tab", allTabs[idx - 1].right <= bounds.left + 1.dp)
            }
        }
        assertTrue(
            "Trade tab badge width (${tradeBadgeBounds.right - tradeBadgeBounds.left}) must stay >= 14.dp",
            (tradeBadgeBounds.right - tradeBadgeBounds.left) >= 14.dp,
        )
        assertTrue(
            "Trade tab badge height (${tradeBadgeBounds.bottom - tradeBadgeBounds.top}) must stay >= 14.dp",
            (tradeBadgeBounds.bottom - tradeBadgeBounds.top) >= 14.dp,
        )
        assertTrue(
            "Trade tab badge must stay strictly inside its own Trade tab bounds",
            tradeBadgeBounds.left >= tradeTabBounds.left &&
                tradeBadgeBounds.right <= tradeTabBounds.right + 1.dp &&
                tradeBadgeBounds.top >= tradeTabBounds.top &&
                tradeBadgeBounds.bottom <= tradeTabBounds.bottom + 1.dp,
        )

        // 3c. Top HUD back button and right-side utility tools (Logs, Rules, Sound, Menu) render framed, unclipped, and non-overlapping
        val backBtnBounds = composeRule.onNodeWithTag("chinatown_hud_back_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val logsBtnBounds = composeRule.onNodeWithTag("chinatown_hud_logs_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val rulesBtnBounds = composeRule.onNodeWithTag("chinatown_hud_rules_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val soundBtnBounds = composeRule.onNodeWithTag("chinatown_hud_sound_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        val menuBtnBounds = composeRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().getUnclippedBoundsInRoot()
        listOf(backBtnBounds, logsBtnBounds, rulesBtnBounds, soundBtnBounds, menuBtnBounds).forEach { btn ->
            assertTrue("Top HUD tool must stay inside Top HUD", btn.left >= hudBounds.left && btn.right <= hudBounds.right + 1.dp)
            assertTrue("Top HUD tool must keep >= 32.dp size", (btn.right - btn.left) >= 32.dp && (btn.bottom - btn.top) >= 32.dp)
        }
        assertTrue("Logs & Rules buttons must not overlap", logsBtnBounds.right <= rulesBtnBounds.left + 1.dp)
        assertTrue("Rules & Sound buttons must not overlap", rulesBtnBounds.right <= soundBtnBounds.left + 1.dp)
        assertTrue("Sound & Menu buttons must not overlap", soundBtnBounds.right <= menuBtnBounds.left + 1.dp)

        // 3d. Tapping Top HUD Logs button opens the Chinatown Ledger Modal and closes cleanly
        composeRule.onNodeWithTag("chinatown_hud_logs_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chinatown_ledger_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("chinatown_ledger_modal_close_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("chinatown_ledger_modal").fetchSemanticsNodes().size)

        // 4. Trade tab is auto-selected in TRADE phase; selecting a Give deed updates Give count badge
        val aliceLotId = ChinatownEngine.ownedLotsForPlayer(initialState, "p1").first().lotId
        composeRule.onNodeWithTag("chinatown_dock_scroll_list").performScrollToKey("trade_composer")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trade_give_deed_$aliceLotId").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("trade_side_tab_give_count", useUnmergedTree = true).assertTextEquals("1")

        // 5. Collapse -> Expand command dock toggle works smoothly
        composeRule.onNodeWithTag("chinatown_dock_collapse_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chinatown_dock_expand_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("chinatown_dock_expand_btn").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("chinatown_landscape_command_dock").assertIsDisplayed()

        // 6. Opening Guild Match Menu hides the map toast cleanly so toasts never cover menus
        composeRule.onNodeWithTag("guild_match_menu_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(0, composeRule.onAllNodesWithTag("chinatown_banner_bar").fetchSemanticsNodes().size)
    }
}
