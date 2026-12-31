package com.example.games.hearts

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
import com.example.games.hearts.engine.HeartsAction
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPassDirection
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsRoundSummary
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsVariant
import com.example.games.hearts.ui.screens.HeartsMatchWorkspaceScreen
import com.example.games.hearts.ui.screens.HeartsPassAndPlayLobbyScreen
import com.example.games.hearts.viewmodel.HeartsUiState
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
class HeartsUiAndWorkspaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSeats(): List<HeartsSeatDraft> = listOf(
        HeartsSeatDraft("p0", "Saba", avatarId = 0, isBot = false),
        HeartsSeatDraft("b1", "Kian", avatarId = 1, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        HeartsSeatDraft("b2", "Nima", avatarId = 2, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        HeartsSeatDraft("b3", "Dorsa", avatarId = 3, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
    )

    @Test
    fun passAndPlayLobbyOpensSettingsUpdatesTargetAndJackOfDiamondsToggle() {
        var target = 100
        var jackBonus = false
        var started = false

        val uiState = HeartsUiState(
            localPlayerId = "p0",
            localDisplayName = "Saba",
            targetScore = target,
            jackOfDiamondsBonus = jackBonus,
            passAndPlaySeats = sampleSeats(),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                HeartsPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectTargetScore = { target = it },
                    onSetJackOfDiamondsBonus = { jackBonus = it },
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

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_pass_lobby_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_target_75").performClick()
        composeTestRule.onNodeWithTag("hearts_jack_diamonds_switch").performClick()
        assertEquals(75, target)
        assertTrue(jackBonus)

        composeTestRule.onNodeWithTag("hearts_pass_start_btn").performClick()
        assertTrue(started)
    }

    @Test
    fun cancellingModeOffersFiftyPointTargetInSettings() {
        assertEquals(
            listOf(50, 75, 100),
            HeartsRules.targetScoreChoicesFor(HeartsVariant.CLASSIC),
        )
        assertEquals(
            listOf(50, 100, 150, 200),
            HeartsRules.targetScoreChoicesFor(HeartsVariant.CANCELLING),
        )
        var target = 50
        val rules = HeartsRules(variant = HeartsVariant.CANCELLING, playerCount = 4, targetScore = target)
        val uiState = HeartsUiState(
            localPlayerId = "p0",
            localDisplayName = "Saba",
            variant = HeartsVariant.CANCELLING,
            playerCount = 4,
            targetScore = target,
            rules = rules,
            passAndPlaySeats = sampleSeats(),
        )
        composeTestRule.setContent {
            GuildHallTheme {
                HeartsPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectTargetScore = { target = it },
                    onSetJackOfDiamondsBonus = {},
                    onSelectBotDifficulty = {},
                    onSelectDeckSkin = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onSelectSeatDifficulty = { _, _ -> },
                    onResumeSavedMatch = {},
                    onDiscardSavedMatch = {},
                    onStartMatch = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_target_50").assertIsDisplayed().performClick()
        assertEquals(50, target)
    }

    @Test
    fun workspaceShowsRubyCarpetPassDockMoonDecisionAndPastRoundsShortcut() {
        var dispatched: HeartsAction? = null
        var passConfirmed = false

        val passState = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(targetScore = 100, jackOfDiamondsBonus = true),
                seats = sampleSeats(),
            ),
            sessionId = "hearts_ui_1",
            random = Random(31L),
        ).copy(
            roundHistory = listOf(
                HeartsRoundSummary(
                    roundNumber = 1,
                    passDirection = HeartsPassDirection.LEFT,
                    roundDeltas = listOf(0, 14, 12, 0),
                    totalsAfter = listOf(0, 14, 12, 0),
                    queenOfSpadesSeat = 1,
                    jackOfDiamondsSeat = 0,
                    moonShooterSeat = null,
                    moonResolution = HeartsMoonResolution.NONE,
                ),
            ),
        )

        var activeState by mutableStateOf(passState)
        var selectedIds by mutableStateOf(passState.playerAt(0)!!.hand.take(3).map { it.id }.toSet())

        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "Saba",
                        matchState = activeState,
                        viewingSeat = 0,
                        selectedPassCardIds = selectedIds,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "p0",
                    onToggleSound = {},
                    onTogglePassCard = {},
                    onClearPassSelection = { selectedIds = emptySet() },
                    onConfirmPass = { passConfirmed = true },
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

        composeTestRule.waitForIdle()
        // Imperial Ruby Crimson carpet backdrop & Pass 3 Cards dock visible
        composeTestRule.onNodeWithTag("hearts_royal_carpet_backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_pass_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_pass_confirm_btn").assertIsDisplayed().performClick()
        assertTrue(passConfirmed)

        // Transition to MOON_DECISION -> verify both Shoot the Moon choices
        activeState = activeState.copy(
            phase = HeartsPhase.MOON_DECISION,
            moonShooterSeat = 0,
            currentSeat = 0,
        )
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_moon_decision_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_moon_add_rivals_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_moon_sub_self_btn").assertIsDisplayed().performClick()
        assertEquals(HeartsAction.ResolveMoon(seat = 0, subtractFromSelf = true), dispatched)

        // Open canonical GuildHall Match Menu -> tap Past Rounds Log shortcut -> verify Hand 1 ledger card
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_menu_past_rounds_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_past_round_card_1").assertIsDisplayed()
    }

    @Test
    fun roundTableStageRemainsStaticAcrossPassingPlayingMoonAndCardCounts() {
        val pass13State = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(rules = HeartsRules.DEFAULT, seats = sampleSeats()),
            sessionId = "hearts_static_bounds",
            random = Random(44L),
        )
        val play13State = pass13State.copy(phase = HeartsPhase.PLAYING, currentSeat = 0)
        val play9State = play13State.copy(
            players = play13State.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hand = p.hand.take(9)) else p
            },
        )
        val moonState = play9State.copy(
            phase = HeartsPhase.MOON_DECISION,
            moonShooterSeat = 0,
            currentSeat = 0,
        )
        val emptyHandState = play13State.copy(
            players = play13State.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(hand = emptyList()) else p
            },
        )

        var activeState by mutableStateOf(pass13State)

        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "Saba",
                        matchState = activeState,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "p0",
                    onToggleSound = {},
                    onTogglePassCard = {},
                    onClearPassSelection = {},
                    onConfirmPass = {},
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

        composeTestRule.waitForIdle()
        val initialBounds = composeTestRule.onNodeWithTag("hearts_round_table_stage").getUnclippedBoundsInRoot()

        listOf(play13State, play9State, moonState, emptyHandState).forEach { next ->
            activeState = next
            composeTestRule.waitForIdle()
            val b = composeTestRule.onNodeWithTag("hearts_round_table_stage").getUnclippedBoundsInRoot()
            assertTrue("Top shifted on ${next.phase}", abs(b.top.value - initialBounds.top.value) <= 1f)
            assertTrue("Bottom shifted on ${next.phase}", abs(b.bottom.value - initialBounds.bottom.value) <= 1f)
            assertTrue("Left shifted on ${next.phase}", abs(b.left.value - initialBounds.left.value) <= 1f)
            assertTrue("Right shifted on ${next.phase}", abs(b.right.value - initialBounds.right.value) <= 1f)
        }
    }

    @Test
    fun twoPlayerWorkspaceShowsDrawStockBadgeAndHeartsBrokenShatterOverlayWithoutShiftingTable() {
        val seats2 = listOf(
            HeartsSeatDraft("p0", "Saba", avatarId = 0, isBot = false),
            HeartsSeatDraft("b1", "Kian", avatarId = 1, isBot = true, difficulty = HeartsDifficulty.MEDIUM),
        )
        val twoPlayerState = HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(targetScore = 100, playerCount = 2),
                seats = seats2,
            ),
            sessionId = "hearts_2p_ui",
            random = Random(91L),
        ).copy(phase = HeartsPhase.PLAYING, currentSeat = 0)

        var activeState by mutableStateOf(twoPlayerState)
        var brokenToken by mutableStateOf(0L)

        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "Saba",
                        playerCount = 2,
                        matchState = activeState,
                        viewingSeat = 0,
                        heartsBrokenEffectToken = brokenToken,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "p0",
                    onToggleSound = {},
                    onTogglePassCard = {},
                    onClearPassSelection = {},
                    onConfirmPass = {},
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

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("hearts_draw_stock_badge").assertIsDisplayed()
        val boundsBefore = composeTestRule.onNodeWithTag("hearts_round_table_stage").getUnclippedBoundsInRoot()

        // Trigger Hearts Broken shatter effect -> overlay appears and table stage stays completely static
        composeTestRule.mainClock.autoAdvance = false
        activeState = activeState.copy(heartsBroken = true)
        brokenToken = 1L
        composeTestRule.waitForIdle()
        composeTestRule.mainClock.advanceTimeBy(450L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hearts_broken_shatter_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_broken_shatter_canvas").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_broken_shatter_label").assertIsDisplayed()

        val boundsDuring = composeTestRule.onNodeWithTag("hearts_round_table_stage").getUnclippedBoundsInRoot()
        assertTrue("Table shifted vertically during Hearts Broken shatter", abs(boundsDuring.top.value - boundsBefore.top.value) <= 1f)
        assertTrue("Table shifted horizontally during Hearts Broken shatter", abs(boundsDuring.left.value - boundsBefore.left.value) <= 1f)
        composeTestRule.mainClock.autoAdvance = true
    }
}
