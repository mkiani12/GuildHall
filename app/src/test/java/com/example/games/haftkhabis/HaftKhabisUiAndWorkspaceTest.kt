package com.example.games.haftkhabis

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
import com.example.games.haftkhabis.engine.HaftKhabisAction
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisLobbyConfig
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisRoundSummary
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.haftkhabis.model.HaftKhabisSuit
import com.example.games.haftkhabis.ui.screens.HaftKhabisMatchWorkspaceScreen
import com.example.games.haftkhabis.ui.screens.HaftKhabisPassAndPlayLobbyScreen
import com.example.games.haftkhabis.viewmodel.HaftKhabisUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
class HaftKhabisUiAndWorkspaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun sampleSeats(count: Int = 4): List<HaftKhabisSeatDraft> =
        (0 until count).map { idx ->
            HaftKhabisSeatDraft(
                seat = idx,
                playerId = "p$idx",
                name = listOf("Saba", "Kian", "Nima", "Dorsa", "Raha")[idx],
                avatarId = idx,
                isBot = idx > 0,
                difficulty = HaftKhabisDifficulty.MEDIUM,
            )
        }

    @Test
    fun passAndPlayLobbySupports2To5PlayersAndSettingsSheetMatchModes() {
        var selectedPlayers = 4
        var selectedMode = HaftKhabisMatchMode.SINGLE_ROUND
        var started = false

        val uiState = HaftKhabisUiState(
            localPlayerId = "p0",
            localDisplayName = "Saba",
            playerCount = selectedPlayers,
            matchMode = selectedMode,
            rules = HaftKhabisRules(playerCount = selectedPlayers, matchMode = selectedMode),
            passAndPlaySeats = sampleSeats(4),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                HaftKhabisPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectPlayerCount = { selectedPlayers = it },
                    onSelectMatchMode = { selectedMode = it },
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
        composeTestRule.onNodeWithTag("haft_khabis_pass_lobby_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("haft_khabis_player_count_5").performClick()
        assertEquals(5, selectedPlayers)

        composeTestRule.onNodeWithTag("haft_khabis_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("haft_khabis_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("haft_khabis_mode_points_100").performClick()
        assertEquals(HaftKhabisMatchMode.POINTS_100, selectedMode)

        composeTestRule.onNodeWithTag("haft_khabis_pass_start_btn").performClick()
        assertTrue(started)
    }

    @Test
    fun workspaceDisplaysEmeraldCarpetSuitPickerTargetPickerTakKartAndPastRoundsMenu() {
        var dispatched: HaftKhabisAction? = null

        val baseState = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = HaftKhabisRules(playerCount = 4, matchMode = HaftKhabisMatchMode.POINTS_100),
                seats = sampleSeats(4),
            ),
            seed = 88L,
            sessionId = "hk_ui_controls",
        ).copy(
            roundHistory = listOf(
                HaftKhabisRoundSummary(
                    roundNumber = 1,
                    winnerSeat = 0,
                    roundPenalties = listOf(0, 24, 35, 19),
                    totalsAfter = listOf(0, 24, 35, 19),
                    winningCardId = "HEARTS_J",
                    maxSevenStackReached = 4,
                ),
            ),
        )

        // Start in CHOOSE_SUIT after Jack play
        val suitState = baseState.copy(phase = HaftKhabisPhase.CHOOSE_SUIT, pendingActorSeat = 0)
        // Next state: CHOOSE_TARGET after 2 play
        val targetState = baseState.copy(phase = HaftKhabisPhase.CHOOSE_TARGET, pendingActorSeat = 0)
        // Next state: PLAYING with 2 cards in hand (Tak-Kart armed button visible) + opponent vulnerable for Catch!
        val takKartState = baseState.copy(
            phase = HaftKhabisPhase.PLAYING,
            currentSeat = 0,
            players = baseState.players.mapIndexed { idx, p ->
                when (idx) {
                    0 -> p.copy(hand = p.hand.take(2), takKartArmed = false, takKartDeclared = false)
                    1 -> p.copy(hand = p.hand.take(1), takKartVulnerable = true)
                    else -> p
                }
            },
        )

        var activeState by mutableStateOf(suitState)

        composeTestRule.setContent {
            GuildHallTheme {
                HaftKhabisMatchWorkspaceScreen(
                    uiState = HaftKhabisUiState(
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
        // 1. Emerald-Teal carpet backdrop & 4-Suit Picker
        composeTestRule.onNodeWithTag("haft_khabis_royal_carpet_backdrop").assertIsDisplayed()
        composeTestRule.onNodeWithTag("haft_khabis_suit_picker_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("haft_khabis_pick_suit_hearts").performClick()
        assertEquals(HaftKhabisAction.ChooseSuit(seat = 0, suit = HaftKhabisSuit.HEARTS), dispatched)

        // 2. 2-Card Target Picker
        activeState = targetState
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("haft_khabis_target_picker_dock").assertIsDisplayed()
        composeTestRule.onNodeWithTag("haft_khabis_pick_target_2").performClick()
        assertEquals(HaftKhabisAction.ChooseTarget(seat = 0, targetSeat = 2), dispatched)

        // 3. Tak-Kart & Opponent Catch buttons
        activeState = takKartState
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("haft_khabis_tak_kart_btn").assertIsDisplayed().performClick()
        assertEquals(HaftKhabisAction.DeclareTakKart(seat = 0), dispatched)
        composeTestRule.onNodeWithTag("haft_khabis_catch_btn_1").assertIsDisplayed().performClick()
        assertEquals(HaftKhabisAction.CatchTakKart(catcherSeat = 0, targetSeat = 1), dispatched)

        // 4. Canonical GuildHall Match Menu -> Past Rounds Log shortcut
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("haft_khabis_menu_past_rounds_btn").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("haft_khabis_past_round_card_1").assertIsDisplayed()
    }

    @Test
    fun roundTableStageRemainsStaticAcrossPhasesAndGrowingHands() {
        val state4P = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = HaftKhabisRules(playerCount = 4),
                seats = sampleSeats(4),
            ),
            seed = 123L,
            sessionId = "hk_static_bounds",
        )
        val bigHand12 = state4P.copy(
            players = state4P.players.mapIndexed { idx, p ->
                if (idx == 0) {
                    p.copy(hand = HaftKhabisCard.fullDeck().take(12))
                } else p
            },
        )
        val suitPicker = bigHand12.copy(phase = HaftKhabisPhase.CHOOSE_SUIT, pendingActorSeat = 0)
        val sevenPenalty = state4P.copy(pendingDrawPenalty = 4, currentSeat = 0)
        val state5P = HaftKhabisEngine.createMatch(
            config = HaftKhabisLobbyConfig(
                mode = HaftKhabisPlayMode.PASS_AND_PLAY,
                rules = HaftKhabisRules(playerCount = 5),
                seats = sampleSeats(5),
            ),
            seed = 124L,
            sessionId = "hk_static_5p",
        )

        var activeState by mutableStateOf(state4P)

        composeTestRule.setContent {
            GuildHallTheme {
                HaftKhabisMatchWorkspaceScreen(
                    uiState = HaftKhabisUiState(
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
        val initial = composeTestRule.onNodeWithTag("haft_khabis_round_table_stage").getUnclippedBoundsInRoot()

        listOf(bigHand12, suitPicker, sevenPenalty, state5P).forEach { next ->
            activeState = next
            composeTestRule.waitForIdle()
            val b = composeTestRule.onNodeWithTag("haft_khabis_round_table_stage").getUnclippedBoundsInRoot()
            assertTrue("Top shifted on ${next.phase}/${next.seatCount}P", abs(b.top.value - initial.top.value) <= 1f)
            assertTrue("Bottom shifted on ${next.phase}/${next.seatCount}P", abs(b.bottom.value - initial.bottom.value) <= 1f)
            assertTrue("Left shifted on ${next.phase}/${next.seatCount}P", abs(b.left.value - initial.left.value) <= 1f)
            assertTrue("Right shifted on ${next.phase}/${next.seatCount}P", abs(b.right.value - initial.right.value) <= 1f)
        }
    }
}
