package com.example.games.mars

import android.app.Application
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCommandDeckPanel
import com.example.games.mars.ui.components.MarsConsoleDetent
import com.example.games.mars.viewmodel.MarsDeckTab
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsStateCodec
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
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsAwardsUndoTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun twoHumanMatchInActionPhase(): com.example.games.mars.model.MarsMatchState {
        var state = MarsRulesEngine.createMatch(
            matchId = "mars_awards_undo_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "p1", name = "Alice", isBot = false),
                MarsSeatConfig(id = "p2", name = "Bob", isBot = false),
            ),
            corporateEra = true,
            draftEnabled = false,
            seed = 77L,
        )
        for (p in state.players) {
            state = MarsRulesEngine.applyAction(
                state,
                MarsPlayerAction(
                    kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                    playerId = p.id,
                    corporationId = MarsCorpCatalog.BEGINNER,
                    cardIds = emptyList(),
                ),
            ).getOrThrow()
        }
        return state
    }

    @Test
    fun undoingMilestoneAndAwardBeforeEndTurnRestoresExactResourcesActionsAndLogs() {
        val base = twoHumanMatchInActionPhase()
        // Switch p1 to Helion with 6 M€ and 10 Heat to exercise mixed M€ + Heat refund too
        val start = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(
                        corporationId = MarsCorpCatalog.HELION,
                        tr = 35,
                        resources = MarsResourceBundle(mc = 6, heat = 10),
                    )
                } else {
                    p
                }
            },
        )
        val initialStructSize = start.structuredLog.size
        val initialTurnLogSize = start.turnLog.size

        // Action 1: Claim TERRAFORMER (costs 8 M€ = 6 M€ + 2 Heat for Helion)
        val afterMilestone = MarsRulesEngine.applyAction(
            start,
            MarsPlayerAction(
                kind = MarsActionKind.CLAIM_MILESTONE,
                playerId = "p1",
                milestone = MarsMilestone.TERRAFORMER,
            ),
        ).getOrThrow()

        assertEquals("p1", afterMilestone.activePlayer?.id)
        assertEquals(1, afterMilestone.players[0].actionsTakenThisTurn)
        assertEquals(0, afterMilestone.players[0].resources.mc)
        assertEquals(8, afterMilestone.players[0].resources.heat)
        assertEquals("p1", afterMilestone.claimedMilestones[MarsMilestone.TERRAFORMER])
        assertEquals(1, afterMilestone.pendingTurnAwardUndos.size)

        // Action 2: Fund LANDLORD (costs remaining 8 Heat for Helion) -> must hold human turn for Undo or End Turn!
        val afterAward = MarsRulesEngine.applyAction(
            afterMilestone,
            MarsPlayerAction(
                kind = MarsActionKind.FUND_AWARD,
                playerId = "p1",
                award = MarsAward.LANDLORD,
            ),
        ).getOrThrow()

        assertEquals("Human turn must wait before auto-advancing after Award on Action 2", "p1", afterAward.activePlayer?.id)
        assertEquals(2, afterAward.players[0].actionsTakenThisTurn)
        assertFalse(MarsRulesEngine.hasActionsRemaining(afterAward, afterAward.players[0]))
        assertEquals(0, afterAward.players[0].resources.mc)
        assertEquals(0, afterAward.players[0].resources.heat)
        assertEquals(2, afterAward.pendingTurnAwardUndos.size)

        // Attempting a 3rd action before Undoing or Ending Turn must fail
        val thirdAttempt = MarsRulesEngine.applyAction(
            afterAward,
            MarsPlayerAction(
                kind = MarsActionKind.FUND_AWARD,
                playerId = "p1",
                award = MarsAward.BANKER,
            ),
        )
        assertTrue("3rd action before End Turn must be rejected", thirdAttempt.isFailure)

        // Undo LIFO (undoes LANDLORD first) -> restores 8 Heat and opens Action 2 again
        val afterUndoAward = MarsRulesEngine.applyAction(
            afterAward,
            MarsPlayerAction(
                kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD,
                playerId = "p1",
            ),
        ).getOrThrow()

        assertEquals("p1", afterUndoAward.activePlayer?.id)
        assertEquals(1, afterUndoAward.players[0].actionsTakenThisTurn)
        assertTrue(MarsRulesEngine.hasActionsRemaining(afterUndoAward, afterUndoAward.players[0]))
        assertFalse(MarsAward.LANDLORD in afterUndoAward.fundedAwards)
        assertEquals(0, afterUndoAward.players[0].resources.mc)
        assertEquals(8, afterUndoAward.players[0].resources.heat)
        assertEquals(1, afterUndoAward.pendingTurnAwardUndos.size)

        // Undo TERRAFORMER specifically -> restores 6 M€ + 2 Heat and clears logs back to start
        val afterUndoMilestone = MarsRulesEngine.applyAction(
            afterUndoAward,
            MarsPlayerAction(
                kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD,
                playerId = "p1",
                milestone = MarsMilestone.TERRAFORMER,
            ),
        ).getOrThrow()

        assertEquals("p1", afterUndoMilestone.activePlayer?.id)
        assertEquals(0, afterUndoMilestone.players[0].actionsTakenThisTurn)
        assertEquals(6, afterUndoMilestone.players[0].resources.mc)
        assertEquals(10, afterUndoMilestone.players[0].resources.heat)
        assertFalse(MarsMilestone.TERRAFORMER in afterUndoMilestone.claimedMilestones)
        assertTrue(afterUndoMilestone.pendingTurnAwardUndos.isEmpty())
        assertEquals(initialStructSize, afterUndoMilestone.structuredLog.size)
        assertEquals(initialTurnLogSize, afterUndoMilestone.turnLog.size)
        assertTrue(afterUndoMilestone.structuredLog.none { it.category == MarsLogCategory.MILESTONE_AWARD })
    }

    @Test
    fun undoingEarlierOfTwoSameTurnAwardsRefundsHigherTierAndKeepsRemainingAtLowerTier() {
        val base = twoHumanMatchInActionPhase()
        val start = base.copy(
            players = base.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(resources = MarsResourceBundle(mc = 30)) else p
            },
        )

        // Action 1: Fund LANDLORD (8 M€) -> 22 M€ left
        val afterFirst = MarsRulesEngine.applyAction(
            start,
            MarsPlayerAction(kind = MarsActionKind.FUND_AWARD, playerId = "p1", award = MarsAward.LANDLORD),
        ).getOrThrow()
        assertEquals(22, afterFirst.players[0].resources.mc)

        // Action 2: Fund BANKER (14 M€) -> 8 M€ left
        val afterSecond = MarsRulesEngine.applyAction(
            afterFirst,
            MarsPlayerAction(kind = MarsActionKind.FUND_AWARD, playerId = "p1", award = MarsAward.BANKER),
        ).getOrThrow()
        assertEquals(8, afterSecond.players[0].resources.mc)
        assertEquals(listOf(MarsAward.LANDLORD, MarsAward.BANKER), afterSecond.fundedAwards)

        // Undo the FIRST award (LANDLORD) while keeping BANKER -> must refund 14 M€ so BANKER effectively costs 8 M€!
        val afterUndoFirst = MarsRulesEngine.applyAction(
            afterSecond,
            MarsPlayerAction(kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD, playerId = "p1", award = MarsAward.LANDLORD),
        ).getOrThrow()

        assertEquals(listOf(MarsAward.BANKER), afterUndoFirst.fundedAwards)
        assertEquals(22, afterUndoFirst.players[0].resources.mc)
        assertEquals(1, afterUndoFirst.players[0].actionsTakenThisTurn)
        assertEquals(14, MarsRulesEngine.nextAwardCost(afterUndoFirst))

        // Now undo BANKER too -> refunds 8 M€ back to exact 30 M€
        val afterUndoAll = MarsRulesEngine.applyAction(
            afterUndoFirst,
            MarsPlayerAction(kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD, playerId = "p1", award = MarsAward.BANKER),
        ).getOrThrow()

        assertTrue(afterUndoAll.fundedAwards.isEmpty())
        assertEquals(30, afterUndoAll.players[0].resources.mc)
        assertEquals(0, afterUndoAll.players[0].actionsTakenThisTurn)
        assertTrue(afterUndoAll.pendingTurnAwardUndos.isEmpty())
    }

    @Test
    fun endingTurnFinalizesMilestonesAndAwardsAndClearsUndoAndCodecRoundTrips() {
        val base = twoHumanMatchInActionPhase().copy(
            players = twoHumanMatchInActionPhase().players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tr = 35, resources = MarsResourceBundle(mc = 25)) else p
            },
        )
        val claimed = MarsRulesEngine.applyAction(
            base,
            MarsPlayerAction(kind = MarsActionKind.CLAIM_MILESTONE, playerId = "p1", milestone = MarsMilestone.TERRAFORMER),
        ).getOrThrow()

        // Moshi round-trip preserves pendingTurnAwardUndos cleanly
        val decoded = MarsStateCodec.decodeState(MarsStateCodec.encodeState(claimed))
        assertNotNull(decoded)
        assertEquals(1, decoded!!.pendingTurnAwardUndos.size)
        assertEquals(MarsMilestone.TERRAFORMER, decoded.pendingTurnAwardUndos.first().milestone)

        // End Turn advances to Bob ("p2") and clears pendingTurnAwardUndos permanently
        val ended = MarsRulesEngine.applyAction(
            decoded,
            MarsPlayerAction(kind = MarsActionKind.END_TURN, playerId = "p1"),
        ).getOrThrow()

        assertEquals("p2", ended.activePlayer?.id)
        assertTrue(ended.pendingTurnAwardUndos.isEmpty())
        assertEquals("p1", ended.claimedMilestones[MarsMilestone.TERRAFORMER])

        // Cannot undo after turn ended
        val undoAfterEnd = MarsRulesEngine.applyAction(
            ended,
            MarsPlayerAction(kind = MarsActionKind.UNDO_MILESTONE_OR_AWARD, playerId = "p1"),
        )
        assertTrue(undoAfterEnd.isFailure)
    }

    @Test
    fun awardsTabDisplaysUndoBarAndRowUndoButtonsAndHidesThemAfterEndTurn() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MarsSessionViewModel(app)
        viewModel.setPassAndPlayPlayerCount(2)
        viewModel.togglePassAndPlaySeatBot(1) // Both players human so End Turn advances synchronously
        viewModel.startLocalMatch()

        val initial = viewModel.uiState.value.matchState!!
        for (p in initial.players) {
            viewModel.dispatchAction(
                MarsPlayerAction(
                    kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                    playerId = p.id,
                    corporationId = MarsCorpCatalog.BEGINNER,
                    cardIds = emptyList(),
                ),
            )
        }
        viewModel.selectTab(MarsDeckTab.MILESTONES)

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            val curState = uiState.matchState!!
            val player = curState.playerById(uiState.viewingPlayerId ?: curState.players.first().id)!!
            val isMyTurn = curState.activePlayer?.id == player.id
            GuildHallTheme(darkTheme = true) {
                MarsCommandDeckPanel(
                    state = curState,
                    uiState = uiState,
                    player = player,
                    isMyTurn = isMyTurn,
                    strings = MarsStringBundle(isPersian = false),
                    viewModel = viewModel,
                    consoleDetent = MarsConsoleDetent.SPLIT,
                    isWide = false,
                    onChangeDetent = {},
                    onOpenResourceLegend = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(480.dp),
                )
            }
        }
        composeTestRule.waitForIdle()

        // Fund LANDLORD (8 M€) -> Undo bar & inline row Undo button appear
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_award_landlord"))
        composeTestRule.onNodeWithTag("mars_award_landlord").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_awards_undo_bar"))
        composeTestRule.onNodeWithTag("mars_awards_undo_bar").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_awards_undo_last_btn").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_undo_award_landlord"))
        composeTestRule.onNodeWithTag("mars_undo_award_landlord").assertIsDisplayed()
        composeTestRule.onNodeWithText("FUNDED · You:", substring = true).assertIsDisplayed()

        // Fund BANKER (14 M€) as Action 2 -> Turn stays on player 0, 0 Left, End Turn enabled
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_award_banker"))
        composeTestRule.onNodeWithTag("mars_award_banker").performClick()
        composeTestRule.waitForIdle()

        val afterSecondUi = viewModel.uiState.value.matchState!!
        assertEquals(afterSecondUi.players[0].id, afterSecondUi.activePlayer?.id)
        assertEquals(2, afterSecondUi.players[0].actionsTakenThisTurn)
        composeTestRule.onNodeWithTag("mars_end_turn_btn").assertIsEnabled()
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_undo_award_landlord"))
        composeTestRule.onNodeWithTag("mars_undo_award_landlord").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_undo_award_banker"))
        composeTestRule.onNodeWithTag("mars_undo_award_banker").assertIsDisplayed()

        // Undo LANDLORD via inline row button
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_undo_award_landlord"))
        composeTestRule.onNodeWithTag("mars_undo_award_landlord").performClick()
        composeTestRule.waitForIdle()
        assertEquals(listOf(MarsAward.BANKER), viewModel.uiState.value.matchState!!.fundedAwards)
        assertEquals(1, viewModel.uiState.value.matchState!!.players[0].actionsTakenThisTurn)

        // Undo BANKER via top Undo bar -> Undo bar disappears cleanly
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_awards_undo_last_btn"))
        composeTestRule.onNodeWithTag("mars_awards_undo_last_btn").performClick()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.matchState!!.fundedAwards.isEmpty())
        assertEquals(0, viewModel.uiState.value.matchState!!.players[0].actionsTakenThisTurn)
        composeTestRule.onNodeWithTag("mars_awards_undo_bar").assertDoesNotExist()

        // Fund LANDLORD again and tap End Turn -> advances turn and clears undo permanently
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_award_landlord"))
        composeTestRule.onNodeWithTag("mars_award_landlord").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_awards_list")
            .performScrollToNode(hasTestTag("mars_awards_undo_bar"))
        composeTestRule.onNodeWithTag("mars_awards_undo_bar").assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_end_turn_btn").performClick()
        composeTestRule.waitForIdle()

        assertEquals(viewModel.uiState.value.matchState!!.players[1].id, viewModel.uiState.value.matchState!!.activePlayer?.id)
        assertTrue(viewModel.uiState.value.matchState!!.pendingTurnAwardUndos.isEmpty())
        composeTestRule.onNodeWithTag("mars_awards_undo_bar").assertDoesNotExist()
    }
}
