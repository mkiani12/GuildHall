package com.example.games.hokm

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.hokm.engine.HokmAction
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmLobbyConfig
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.model.HokmTrumpMode
import com.example.games.hokm.ui.screens.HokmMatchWorkspaceScreen
import com.example.games.hokm.ui.screens.HokmPassAndPlayLobbyScreen
import com.example.games.hokm.viewmodel.HokmUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HokmUiAndWorkspaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSeats(): List<HokmSeatDraft> = listOf(
        HokmSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
        HokmSeatDraft(id = "b1", name = "Arash", avatarId = 1, isBot = true, difficulty = HokmDifficulty.MEDIUM),
        HokmSeatDraft(id = "b2", name = "Neda", avatarId = 2, isBot = true, difficulty = HokmDifficulty.MEDIUM),
        HokmSeatDraft(id = "b3", name = "Sina", avatarId = 3, isBot = true, difficulty = HokmDifficulty.MEDIUM),
    )

    @Test
    fun passAndPlayLobbyOpensUnifiedSettingsAndTogglesBaamAndNoTrump() {
        var goal = 7
        var noTrump = false
        var baamPush = true
        var started = false

        val uiState = HokmUiState(
            localPlayerId = "p0",
            localDisplayName = "Kiana",
            targetScore = goal,
            allowNoTrumpModes = noTrump,
            allowBaamPush = baamPush,
            passAndPlaySeats = sampleSeats(),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                HokmPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectTargetScore = { goal = it },
                    onSetAllowNoTrumpModes = { noTrump = it },
                    onSetAllowBaamPush = { baamPush = it },
                    onSelectBotDifficulty = {},
                    onSelectDeckSkin = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onSelectSeatDifficulty = { _, _ -> },
                    onResumeSavedMatch = {},
                    onDiscardSavedMatch = {},
                    onStartMatch = { started = true },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("hokm_pass_lobby_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hokm_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_target_score_5").performClick()
        composeTestRule.onNodeWithTag("hokm_notrump_switch").performClick()
        composeTestRule.onNodeWithTag("hokm_baam_push_switch").performClick()
        assertEquals(5, goal)
        assertTrue(noTrump)
        assertTrue(!baamPush)

        composeTestRule.onNodeWithTag("hokm_pass_start_btn").performClick()
        assertTrue(started)
    }

    @Test
    fun workspaceSupportsSarasNarasDeclarationBaamChoiceAndPastRoundsMenuShortcut() {
        var dispatched: HokmAction? = null
        val base = HokmEngine.createMatch(
            config = HokmLobbyConfig(
                rules = HokmRules(targetScore = 7, allowNoTrumpModes = true, allowBaamPush = true),
                seats = sampleSeats(),
            ),
            sessionId = "hokm_ui_1",
            random = Random(7),
        )
        val afterDraw = HokmEngine.reduce(base, HokmAction.ConfirmHakemDraw, Random(7)).state
        // Force Hakem to seat 0 (viewer) so Trump Declaration buttons appear
        val trumpState = afterDraw.copy(
            hakemSeat = 0,
            currentSeat = 0,
            roundHistory = listOf(
                HokmRoundSummary(
                    roundNumber = 1,
                    hakemSeat = 0,
                    trumpMode = HokmTrumpMode.SPADES,
                    winningTeam = 0,
                    teamATricks = 7,
                    teamBTricks = 0,
                    outcome = HokmHandOutcome.KOT,
                    pointsAwarded = 2,
                    teamAScoreAfter = 2,
                    teamBScoreAfter = 0,
                    nextHakemSeat = 0,
                ),
            ),
        )

        var activeState by mutableStateOf(trumpState)

        composeTestRule.setContent {
            GuildHallTheme {
                HokmMatchWorkspaceScreen(
                    uiState = HokmUiState(
                        localPlayerId = "p0",
                        localDisplayName = "Kiana",
                        matchState = activeState,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "p0",
                    onToggleSound = {},
                    onDispatchAction = { dispatched = it },
                    onDismissPrivacyCurtain = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        // Royal Sapphire carpet & static open stage visible
        composeTestRule.onNodeWithTag("hokm_royal_carpet_backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_open_carpet_arena").assertIsDisplayed()

        // Classic suit + Saras / Naras buttons visible and dispatch correctly
        composeTestRule.onNodeWithTag("hokm_declare_trump_S").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_declare_trump_SARAS").assertIsDisplayed().performClick()
        assertEquals(HokmAction.DeclareTrump(0, HokmTrumpMode.SARAS), dispatched)

        // Transition to 7-0 BAAM_DECISION phase -> verify Take Kot & Push Baam buttons
        activeState = activeState.copy(
            phase = HokmPhase.BAAM_DECISION,
            trumpMode = HokmTrumpMode.SPADES,
            teamTricks = listOf(7, 0),
            baamDecisionSeat = 0,
            currentSeat = 0,
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hokm_take_kot_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hokm_push_baam_btn").assertIsDisplayed().performClick()
        assertEquals(HokmAction.DecideBaam(0, true), dispatched)

        // Open Unified Match Menu -> tap Past Rounds shortcut -> verify Past Rounds card
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hokm_menu_past_rounds_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("hokm_past_round_card_1").assertIsDisplayed()
    }

    @Test
    fun roundTableStageRemainsStaticAcrossPhasesAndCardCounts() {
        val base = HokmEngine.createMatch(
            config = HokmLobbyConfig(rules = HokmRules.DEFAULT, seats = sampleSeats()),
            sessionId = "hokm_static_1",
            random = Random(15),
        )
        val trumpState = HokmEngine.reduce(base, HokmAction.ConfirmHakemDraw, Random(15)).state.copy(
            hakemSeat = 0,
            currentSeat = 0,
        )
        val full13State = HokmEngine.reduce(
            trumpState,
            HokmAction.DeclareTrump(0, HokmTrumpMode.HEARTS),
            Random(15),
        ).state
        val low7State = full13State.copy(
            players = full13State.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hand = p.hand.take(7)) else p
            },
        )
        val emptyHandState = full13State.copy(
            players = full13State.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hand = emptyList()) else p
            },
        )

        var activeState by mutableStateOf(base)

        composeTestRule.setContent {
            GuildHallTheme {
                HokmMatchWorkspaceScreen(
                    uiState = HokmUiState(
                        localPlayerId = "p0",
                        localDisplayName = "Kiana",
                        matchState = activeState,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "p0",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        val drawBounds = composeTestRule.onNodeWithTag("hokm_round_table_stage").getUnclippedBoundsInRoot()

        val states = listOf(trumpState, full13State, low7State, emptyHandState)
        states.forEach { next ->
            activeState = next
            composeTestRule.waitForIdle()
            val b = composeTestRule.onNodeWithTag("hokm_round_table_stage").getUnclippedBoundsInRoot()
            assertTrue("Top shifted on phase ${next.phase}", abs(b.top.value - drawBounds.top.value) <= 1f)
            assertTrue("Bottom shifted on phase ${next.phase}", abs(b.bottom.value - drawBounds.bottom.value) <= 1f)
            assertTrue("Left shifted on phase ${next.phase}", abs(b.left.value - drawBounds.left.value) <= 1f)
            assertTrue("Right shifted on phase ${next.phase}", abs(b.right.value - drawBounds.right.value) <= 1f)
        }
    }
}
