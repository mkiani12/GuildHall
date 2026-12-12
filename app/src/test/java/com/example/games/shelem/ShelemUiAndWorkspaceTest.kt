package com.example.games.shelem

import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertRangeInfoEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.DpRect
import com.example.core.theme.GuildHallTheme
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemContractRiskRibbon
import com.example.games.shelem.engine.ShelemBotEngine
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.ui.screens.ShelemMatchWorkspaceScreen
import com.example.games.shelem.ui.screens.ShelemPassAndPlayLobbyScreen
import com.example.games.shelem.viewmodel.ShelemUiState
import com.example.core.multiplayer.model.RoomChatUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w412dp-h915dp-xhdpi")
class ShelemUiAndWorkspaceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun passAndPlayLobbyRendersUnifiedControlsAndSettingsSheet() {
        var selectedCount = ShelemPlayerCount.FOUR
        var started = false
        val uiState = ShelemUiState(
            localPlayerId = "p0",
            localDisplayName = "Kiana",
            selectedPlayerCount = ShelemPlayerCount.FOUR,
            passAndPlaySeats = listOf(
                ShelemSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
                ShelemSeatDraft(id = "b1", name = "Bot 1", avatarId = 1, isBot = true, difficulty = ShelemDifficulty.MEDIUM),
                ShelemSeatDraft(id = "b2", name = "Bot 2", avatarId = 2, isBot = true, difficulty = ShelemDifficulty.MEDIUM),
                ShelemSeatDraft(id = "b3", name = "Bot 3", avatarId = 3, isBot = true, difficulty = ShelemDifficulty.MEDIUM),
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectPlayerCount = { selectedCount = it },
                    onSelectDeckVariant = {},
                    onSelectTargetScore = {},
                    onSetDoubleNegative = {},
                    onSetFivePlayerPartner = {},
                    onSetStartingBid = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onSelectSeatDifficulty = { _, _ -> },
                    onStartMatch = { started = true },
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_player_count_5").assertIsDisplayed().performClick()
        assertEquals(ShelemPlayerCount.FIVE, selectedCount)

        composeTestRule.onNodeWithTag("shelem_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_freeze_rule_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_score_spread_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("guild_match_settings_close_btn").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("shelem_pass_start_btn").assertIsDisplayed().performClick()
        assertTrue(started)
    }

    @Test
    fun matchWorkspaceRendersRoundTableBiddingBadgesAndCanonicalMenu() {
        var match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(playerCount = ShelemPlayerCount.FOUR, deckVariant = ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
                    ShelemSeatDraft(id = "p1", name = "Sina", avatarId = 1, isBot = true),
                    ShelemSeatDraft(id = "p2", name = "Tara", avatarId = 2, isBot = true),
                    ShelemSeatDraft(id = "p3", name = "Omid", avatarId = 3, isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_ui_test",
            random = Random(77L),
        )
        // First bidder opens 100, second bidder overbids 110 -> both prior bid & bold leader must be visible!
        val opener = match.currentSeat ?: 0
        match = ShelemEngine.placeBid(match, opener, 100).state
        val leader = match.currentSeat ?: 1
        match = ShelemEngine.placeBid(match, leader, 110).state
        val activeSeat = match.currentSeat ?: 2
        val dispatched = mutableListOf<ShelemAction>()

        val uiState = ShelemUiState(
            localPlayerId = match.players[activeSeat].id,
            matchState = match.copy(
                players = match.players.mapIndexed { idx, p ->
                    if (idx == activeSeat) p.copy(isBot = false) else p
                },
            ),
            viewingSeat = activeSeat,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = uiState,
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = { dispatched += it },
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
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

        composeTestRule.onNodeWithTag("shelem_match_workspace").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_hud_back_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_round_table_stage").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_contract_risk_ribbon").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_floating_action_dock").assertIsDisplayed()

        // Both the bold highest bidder and the earlier bidder's previous bid are visible on the table
        composeTestRule.onNodeWithTag("shelem_bid_leader_badge_$leader").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_prior_bid_badge_$opener").assertIsDisplayed()

        // Dial +5 (from min next bid 115 -> 120) and submit bid through the floating dock
        composeTestRule.onNodeWithTag("shelem_bid_plus_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_bid_confirm_btn").assertIsDisplayed().performClick()
        assertTrue(dispatched.any { it is ShelemAction.Bid && it.amount == 120 })

        // Open Canonical Unified GuildHall In-Game Menu Sheet via guild_match_menu_btn
        composeTestRule.onNodeWithTag("guild_match_menu_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("guild_in_game_menu_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_menu_look_studio_btn").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun widowBurialKeepsAdjacentCardsSelectableInDeckOrder() {
        var match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(playerCount = ShelemPlayerCount.FOUR, deckVariant = ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
                    ShelemSeatDraft(id = "p1", name = "Sina", avatarId = 1, isBot = true),
                    ShelemSeatDraft(id = "p2", name = "Tara", avatarId = 2, isBot = true),
                    ShelemSeatDraft(id = "p3", name = "Omid", avatarId = 3, isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_bury_test",
            random = Random(91L),
        )
        val declarer = match.currentSeat ?: 0
        match = ShelemEngine.placeBid(match, declarer, 100).state
        var guard = 0
        while (match.phase == com.example.games.shelem.model.ShelemPhase.BIDDING && guard++ < 12) {
            val s = match.currentSeat ?: break
            if (s == declarer) break
            match = ShelemEngine.passBid(match, s).state
        }
        val sortedHand = match.playerAt(declarer)!!.sortedHand
        val dispatched = mutableListOf<ShelemAction>()

        val uiState = ShelemUiState(
            localPlayerId = match.players[declarer].id,
            matchState = match.copy(
                players = match.players.mapIndexed { idx, p ->
                    if (idx == declarer) p.copy(isBot = false) else p
                },
            ),
            viewingSeat = declarer,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = uiState,
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = { dispatched += it },
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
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

        // Select widowSize adjacent cards in sorted order without neighboring cards getting occluded
        val toBury = sortedHand.take(match.rules.widowSize)
        toBury.forEach { card ->
            composeTestRule.onNodeWithTag("shelem_hand_card_${card.id}")
                .assertIsDisplayed()
                .performClick()
        }
        composeTestRule.onNodeWithTag("shelem_bury_widow_btn").assertIsDisplayed().performClick()
        assertTrue(
            dispatched.any {
                it is ShelemAction.DiscardWidow && it.cardIds.toSet() == toBury.map { c -> c.id }.toSet()
            },
        )
    }

    @Test
    fun playingWorkspaceDisplaysLiveHandScoresAndDramaticPenaltyBanner() {
        var match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.FOUR,
                    deckVariant = com.example.games.shelem.model.ShelemDeckVariant.JOKERS,
                    doubleNegativeEnabled = true,
                ),
                seats = listOf(
                    ShelemSeatDraft(id = "p0", name = "Kiana", avatarId = 0, isBot = false),
                    ShelemSeatDraft(id = "p1", name = "Sina", avatarId = 1, isBot = true),
                    ShelemSeatDraft(id = "p2", name = "Tara", avatarId = 2, isBot = true),
                    ShelemSeatDraft(id = "p3", name = "Omid", avatarId = 3, isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_dramatic_ui",
            random = Random(123L),
        )
        val declarer = match.currentSeat ?: 0
        match = ShelemEngine.placeBid(match, declarer, 120).state
        var guard = 0
        while (match.phase == com.example.games.shelem.model.ShelemPhase.BIDDING && guard++ < 12) {
            val s = match.currentSeat ?: break
            if (s == declarer) break
            match = ShelemEngine.passBid(match, s).state
        }
        match = ShelemEngine.discardWidow(
            match,
            declarer,
            match.playerAt(declarer)!!.hand.take(match.rules.widowSize).map { it.id },
        ).state
        assertEquals(com.example.games.shelem.model.ShelemPhase.PLAYING, match.phase)
        assertTrue(match.firstLeadPending)
        assertTrue(match.trumpSuit == null)

        var cleared = false
        val uiState = ShelemUiState(
            localPlayerId = match.players[declarer].id,
            matchState = match.copy(
                players = match.players.mapIndexed { idx, p ->
                    if (idx == declarer) p.copy(isBot = false) else p
                },
            ),
            viewingSeat = declarer,
            dramaticCue = com.example.games.shelem.viewmodel.ShelemDramaticCue(
                id = "cue_double_1",
                kind = com.example.games.shelem.viewmodel.ShelemDramaticCueKind.DOUBLE_PENALTY,
                defendingPoints = 105,
                threshold = 105,
                bid = 120,
                totalPoints = 200,
                penaltyAmount = 240,
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = uiState,
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = { cleared = true },
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_live_hand_scores", useUnmergedTree = true).assertIsDisplayed()

        // Zero-centred tug-of-war: the declaring half already carries the public
        // 5-point widow trick, while the defending half starts empty.
        composeTestRule.onNodeWithTag("shelem_live_tug_bar", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_live_tug_zero_marker", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("shelem_live_tug_viewer_fill", useUnmergedTree = true)
            .assertRangeInfoEquals(ProgressBarRangeInfo(5f / 200f, 0f..1f))
        composeTestRule.onNodeWithTag("shelem_live_tug_opponent_fill", useUnmergedTree = true)
            .assertRangeInfoEquals(ProgressBarRangeInfo(0f, 0f..1f))
        composeTestRule.onNodeWithTag("shelem_threshold_bid", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("shelem_threshold_break", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("shelem_threshold_double", useUnmergedTree = true).assertExists()

        composeTestRule.onNodeWithTag("shelem_dramatic_cue_banner", useUnmergedTree = true).assertIsDisplayed().performClick()
        assertTrue(cleared)
    }

    @Test
    fun fivePlayerCloseBreakAndDoubleThresholdsGetSeparateLabelLanes() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = (0 until 5).map { index ->
                    ShelemSeatDraft(
                        id = "lane$index",
                        name = "Lane $index",
                        isBot = true,
                        difficulty = ShelemDifficulty.MEDIUM,
                    )
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_threshold_lanes",
            random = Random(44L),
        )
        // 5P total is 215: a 105 bid breaks at 115, and double penalty arms at
        // 110. Five table points apart is only a few pixels, so the two labels
        // must not be printed on the same baseline.
        val state = match.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            seatScores = List(5) { 0 },
            bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = 105,
                highestBidderSeat = 0,
            ),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemContractRiskRibbon(
                    state = state,
                    strings = ShelemStringBundle(false),
                    onOpenScoreboard = {},
                )
            }
        }

        val breakBounds = composeTestRule
            .onNodeWithTag("shelem_threshold_break", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        val doubleBounds = composeTestRule
            .onNodeWithTag("shelem_threshold_double", useUnmergedTree = true)
            .getUnclippedBoundsInRoot()
        assertTrue(
            "break=${breakBounds.top} and double=${doubleBounds.top} must use separate label lanes",
            breakBounds.top != doubleBounds.top,
        )
    }

    private fun widowScoreState(): com.example.games.shelem.model.ShelemMatchState {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = (0 until 5).map { index ->
                    ShelemSeatDraft(
                        id = "widow$index",
                        name = "Widow $index",
                        isBot = true,
                        difficulty = ShelemDifficulty.MEDIUM,
                    )
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_widow_public_five",
            random = Random(45L),
        )
        return match.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 1,
            solo = false,
            players = match.players.map { player ->
                player.copy(
                    teamId = if (player.seat <= 1) 0 else 1,
                    hand = emptyList(),
                )
            },
            // A 10 in the widow: 5 phantom trick + 10 buried card points.
            discard = listOf(ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.TEN)),
            bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = 105,
                highestBidderSeat = 0,
            ),
        )
    }

    @Test
    fun declaringSideStartsWithTheWidowTrickAndRevealsItsCardsAtScoring() {
        val state = widowScoreState()
        val phase = androidx.compose.runtime.mutableStateOf(ShelemPhase.PLAYING)
        composeTestRule.setContent {
            GuildHallTheme {
                ShelemContractRiskRibbon(
                    state = state.copy(phase = phase.value),
                    strings = ShelemStringBundle(false),
                    onOpenScoreboard = {},
                    viewerSeat = 0,
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_live_viewer_points", useUnmergedTree = true)
            .assertTextEquals("Your side 5")
        phase.value = ShelemPhase.HAND_SCORING
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shelem_live_viewer_points", useUnmergedTree = true)
            .assertTextEquals("Your side 15")
    }

    @Test
    fun defenderSeesTheWidowTrickButNotTheBuriedCardsUntilScoring() {
        val state = widowScoreState()
        val phase = androidx.compose.runtime.mutableStateOf(ShelemPhase.PLAYING)
        composeTestRule.setContent {
            GuildHallTheme {
                ShelemContractRiskRibbon(
                    state = state.copy(phase = phase.value),
                    strings = ShelemStringBundle(false),
                    onOpenScoreboard = {},
                    viewerSeat = 2,
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_live_opponent_points", useUnmergedTree = true)
            .assertTextEquals("Opponents 5")
        phase.value = ShelemPhase.HAND_SCORING
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shelem_live_opponent_points", useUnmergedTree = true)
            .assertTextEquals("Opponents 15")
    }

    @Test
    fun handSplitsIntoTwoRowsAboveNineCardsAndCollapsesToSingleRowAtNineOrFewer() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_two_row_test",
            random = Random(12L),
        )
        val twelveCards = match.players.first().hand
        val eightCards = twelveCards.take(8)
        val handState = androidx.compose.runtime.mutableStateOf(twelveCards)

        composeTestRule.setContent {
            GuildHallTheme {
                com.example.games.shelem.ui.components.ShelemFannedHand(
                    cards = handState.value,
                    legalCardIds = handState.value.take(3).map { it.id }.toSet(),
                    selectedBuryIds = emptySet(),
                    raisedCardId = null,
                    trumpSuit = com.example.games.shelem.model.ShelemSuit.HEARTS,
                    deckSkin = com.example.games.shelem.ui.theme.ShelemDeckSkin.GILDED_PARLOR,
                    isPersian = false,
                    isBuryMode = false,
                    canInteract = true,
                    onRaiseCard = {},
                    onPlayCard = {},
                    onToggleBuryCard = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_hand_two_rows").assertIsDisplayed()
        composeTestRule.runOnUiThread { handState.value = eightCards }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shelem_hand_single_row").assertIsDisplayed()
    }

    @Test
    fun widowPickedCardsShowGoldWidowBadgeInHand() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_widow_badge",
            random = Random(93L),
        )
        val cards = match.players.first().hand.take(6)
        val widowPicked = setOf(cards.first().id)

        composeTestRule.setContent {
            GuildHallTheme {
                com.example.games.shelem.ui.components.ShelemFannedHand(
                    cards = cards,
                    legalCardIds = emptySet(),
                    selectedBuryIds = emptySet(),
                    raisedCardId = null,
                    trumpSuit = null,
                    deckSkin = com.example.games.shelem.ui.theme.ShelemDeckSkin.GILDED_PARLOR,
                    isPersian = false,
                    isBuryMode = false,
                    canInteract = false,
                    onRaiseCard = {},
                    onPlayCard = {},
                    onToggleBuryCard = {},
                    widowPickedIds = widowPicked,
                )
            }
        }

        composeTestRule
            .onNodeWithTag("shelem_widow_badge_${cards.first().id}", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    private fun tugStateWithWidow(): com.example.games.shelem.model.ShelemMatchState {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_tug_widow",
            random = Random(311L),
        )
        // 35 trick points + 20 buried card points + 5 phantom trick = 60 = bid.
        val buried = listOf(
            ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TEN),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TEN),
        )
        val trick = com.example.games.shelem.model.ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = emptyList(),
            winnerSeat = 0,
            points = 35,
        )
        return match.copy(
            phase = com.example.games.shelem.model.ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 2,
            bidding = match.bidding?.copy(highestBid = 60, highestBidderSeat = 0),
            trumpSuit = ShelemSuit.HEARTS,
            discard = buried,
            completedTricks = listOf(trick),
        )
    }

    @Test
    fun tugBarCountsTheBuriedWidowSoAFulfilledContractReachesTheBidLine() {
        val state = tugStateWithWidow()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.shelem.ui.components.ShelemContractRiskRibbon(
                    state = state,
                    strings = com.example.games.shelem.ui.ShelemStringBundle(false),
                    onOpenScoreboard = {},
                    viewerSeat = 0,
                )
            }
        }
        // Solid fill is the 35 points won at the table plus the public 5-point
        // widow trick...
        composeTestRule.onNodeWithTag("shelem_live_tug_viewer_fill", useUnmergedTree = true)
            .assertRangeInfoEquals(androidx.compose.ui.semantics.ProgressBarRangeInfo(40f / 165f, 0f..1f))
        // ...and the buried widow's 20 card points are the banked ghost segment,
        // which together reaches the 60 bid tick.
        composeTestRule.onNodeWithTag("shelem_live_tug_viewer_ghost", useUnmergedTree = true)
            .assertRangeInfoEquals(androidx.compose.ui.semantics.ProgressBarRangeInfo(20f / 165f, 0f..1f))
        composeTestRule.onNodeWithTag("shelem_tug_contract_state", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithText("Contract secured", substring = true).assertExists()
    }

    @Test
    fun tugBarKeepsHiddenWidowPointsFromTheDefendingViewer() {
        val state = tugStateWithWidow()
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.shelem.ui.components.ShelemContractRiskRibbon(
                    state = state,
                    strings = com.example.games.shelem.ui.ShelemStringBundle(false),
                    onOpenScoreboard = {},
                    viewerSeat = 1,
                )
            }
        }
        // Defender sees the 35 trick points plus the public 5-point widow trick,
        // never the buried 20 card points.
        composeTestRule.onNodeWithTag("shelem_live_tug_opponent_fill", useUnmergedTree = true)
            .assertRangeInfoEquals(androidx.compose.ui.semantics.ProgressBarRangeInfo(40f / 165f, 0f..1f))
        composeTestRule.onNodeWithTag("shelem_tug_contract_state", useUnmergedTree = true)
            .assertDoesNotExist()
    }

    @Test
    fun lastTrickTabExplainsWhenNoTrickHasFinished() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_last_trick_empty",
            random = Random(207L),
        )
        val fresh = match.copy(phase = ShelemPhase.PLAYING, lastTrick = null)

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.shelem.ui.components.ShelemScoreboardDialog(
                    state = fresh,
                    strings = com.example.games.shelem.ui.ShelemStringBundle(false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_scoreboard_tab_last").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_last_trick_empty", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("No trick played yet", substring = true).assertExists()
    }

    @Test
    fun fivePlayerLobbyRemovesTheDeckVariantChoice() {
        val uiState = ShelemUiState(
            localPlayerId = "p0",
            localDisplayName = "Kiana",
            selectedPlayerCount = ShelemPlayerCount.FIVE,
            selectedDeckVariant = ShelemDeckVariant.JOKERS,
            rules = ShelemRules(ShelemPlayerCount.FIVE),
            passAndPlaySeats = List(5) { index ->
                ShelemSeatDraft(id = "p$index", name = "P$index", isBot = index != 0)
            },
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemPassAndPlayLobbyScreen(
                    uiState = uiState,
                    onSelectPlayerCount = {},
                    onSelectDeckVariant = {},
                    onSelectTargetScore = {},
                    onSetDoubleNegative = {},
                    onSetFivePlayerPartner = {},
                    onSetStartingBid = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onUpdateSeatName = { _, _ -> },
                    onToggleSeatBot = {},
                    onSelectSeatDifficulty = { _, _ -> },
                    onStartMatch = {},
                    onBack = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_lobby_settings_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_match_settings_sheet").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_deck_locked_5p").assertExists()
        // No variant chips at all for five players.
        composeTestRule.onNodeWithTag("shelem_deck_variant_CLASSIC").assertDoesNotExist()
        composeTestRule.onNodeWithTag("shelem_deck_variant_JOKERS").assertDoesNotExist()
    }

    @Test
    fun partnerPickerShowsEachCandidatesFinalBid() {
        var state = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = List(5) { index ->
                    ShelemSeatDraft("p$index", "P$index", isBot = index != 0)
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_partner_bids",
            random = Random(61L),
        )
        // Seat A opens 100, seat B raises 105 and wins; everyone else passes.
        val opener = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, opener, 100).state
        val declarer = state.bidding!!.currentSeat
        state = ShelemEngine.placeBid(state, declarer, 105).state
        var guard = 0
        while (state.phase == ShelemPhase.BIDDING && guard++ < 20) {
            val current = state.bidding!!.currentSeat
            if (current == declarer) break
            state = ShelemEngine.passBid(state, current).state
        }
        // Widow first, then the partner call.
        state = ShelemEngine.discardWidow(
            state,
            declarer,
            ShelemBotEngine.chooseDiscard(state, declarer),
        ).state
        assertEquals(ShelemPhase.PARTNER_SELECTION, state.phase)

        composeTestRule.setContent {
            GuildHallTheme {
                com.example.games.shelem.ui.components.ShelemFloatingActionDock(
                    state = state,
                    viewerSeat = declarer,
                    canAct = true,
                    bidDraft = ShelemBiddingRules.open(state.rules, state.bidding?.highestBid ?: 0),
                    onBidDraftChange = {},
                    onSubmitBid = {},
                    onPassBid = {},
                    onProposePartner = {},
                    onGoSolo = {},
                    onRespondPartner = {},
                    selectedBuryIds = emptySet(),
                    onConfirmBury = {},
                    onDeclareSoloTrump = {},
                    raisedCard = null,
                    onPlayRaisedCard = {},
                    strings = com.example.games.shelem.ui.ShelemStringBundle(false),
                )
            }
        }

        // Opener's final bid is visible on their candidate card...
        composeTestRule.onNodeWithTag("shelem_partner_bid_$opener", useUnmergedTree = true)
            .assertTextContains("Bid 100")
        // ...and a seat that only passed is labelled as such.
        val passer = (0 until 5).first { it != declarer && it != opener }
        composeTestRule.onNodeWithTag("shelem_partner_bid_$passer", useUnmergedTree = true)
            .assertTextContains("Passed")
    }

    @Test
    fun scoreboardOffersTheLastCompletedTrickWithItsCards() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_last_trick_tab",
            random = Random(128L),
        )
        val playedTrick = com.example.games.shelem.model.ShelemTrick(
            index = 0,
            leaderSeat = 0,
            participantSeats = listOf(0, 1, 2, 3),
            plays = listOf(
                com.example.games.shelem.model.ShelemPlay(0, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)),
                com.example.games.shelem.model.ShelemPlay(1, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)),
                com.example.games.shelem.model.ShelemPlay(2, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FOUR)),
                com.example.games.shelem.model.ShelemPlay(3, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.ACE)),
            ),
            leadSuit = ShelemSuit.CLUBS,
            winnerSeat = 3,
            points = 15,
        )
        val state = match.copy(
            phase = ShelemPhase.PLAYING,
            trumpSuit = ShelemSuit.DIAMONDS,
            lastTrick = playedTrick,
        )

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                com.example.games.shelem.ui.components.ShelemScoreboardDialog(
                    state = state,
                    strings = com.example.games.shelem.ui.ShelemStringBundle(false),
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_scoreboard_tab_last").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_last_trick_content", useUnmergedTree = true).assertExists()
        // The four cards of that trick, in play order.
        (0..3).forEach { index ->
            composeTestRule.onNodeWithTag("shelem_last_trick_card_$index", useUnmergedTree = true).assertExists()
        }
        composeTestRule.onNodeWithText("Trick 1", substring = true).assertExists()
        composeTestRule.onNodeWithText("won by West", substring = true).assertExists()

        // The recap keeps the live table's geography: viewer south, East to the right,
        // North across the top and West to the left.
        fun cardBounds(index: Int): DpRect =
            composeTestRule.onNodeWithTag("shelem_last_trick_card_$index", useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

        val viewerCard = cardBounds(0)
        val eastCard = cardBounds(1)
        val northCard = cardBounds(2)
        val westCard = cardBounds(3)
        assertTrue("East must sit to the viewer's right", eastCard.left > viewerCard.left)
        assertTrue("West must sit to the viewer's left", westCard.right < viewerCard.right)
        assertTrue("North must sit above the viewer", northCard.top < viewerCard.top)
        (0..3).forEach { index ->
            composeTestRule.onNodeWithTag("shelem_last_trick_order_$index", useUnmergedTree = true).assertExists()
            // The play-order number sits in the name row, never over the card's corner rank.
            val badge = composeTestRule.onNodeWithTag(
                "shelem_last_trick_order_$index",
                useUnmergedTree = true,
            ).getUnclippedBoundsInRoot()
            val card = cardBounds(index)
            if (index == 0) {
                // Viewer's label is below its south card.
                assertTrue("order badge must clear the card face", badge.top >= card.bottom)
            } else {
                assertTrue("order badge must clear the card face", badge.bottom <= card.top)
            }
        }
    }

    @Test
    fun handSummaryShowsDealtAndBuriedWidowSections() {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_summary_widows",
            random = Random(94L),
        )
        val dealtWidow = match.widow
        val buried = match.players.first().hand.take(match.rules.widowSize)
        val summary = com.example.games.shelem.model.ShelemRoundSummary(
            roundNumber = 1,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            bid = 100,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            declaringTeam = 0,
            teamCardPoints = listOf(50, 50),
            teamTrickCounts = listOf(6, 7),
            teamEarnedPoints = listOf(80, 85),
            teamScoreDelta = listOf(80, 85),
            contractMade = false,
            slam = false,
            doubleNegative = false,
            cumulativeScores = listOf(80, 85),
        )
        val scoringState = match.copy(
            phase = com.example.games.shelem.model.ShelemPhase.HAND_SCORING,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            dealtWidow = dealtWidow,
            discard = buried,
            lastRoundSummary = summary,
            currentSeat = null,
            currentTrick = null,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = "p0",
                        matchState = scoringState,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        composeTestRule
            .onNodeWithTag("shelem_summary_dealt_widow", useUnmergedTree = true)
            .assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("shelem_summary_buried_widow", useUnmergedTree = true)
            .assertIsDisplayed()
    }

    @Test
    fun fivePlayerPartnerAndSoloRenderDistinctTeamBadges() {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = (0 until 5).map { index ->
                    ShelemSeatDraft("p$index", "P$index", isBot = index != 0)
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_team_badges",
            random = Random(95L),
        )
        val partnerState = base.copy(
            phase = com.example.games.shelem.model.ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 1,
            solo = false,
            currentSeat = 2,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            firstLeadPending = false,
            players = base.players.map { player ->
                if (player.seat == 0 || player.seat == 1) {
                    player.copy(
                        teamId = 0,
                        isDeclarer = player.seat == 0,
                        isPartner = player.seat == 1,
                    )
                } else {
                    player.copy(teamId = 1)
                }
            },
        )
        val soloState = partnerState.copy(
            partnerSeat = null,
            solo = true,
            players = partnerState.players.map { player ->
                player.copy(
                    teamId = if (player.seat == 0) 0 else 1,
                    isDeclarer = player.seat == 0,
                    isPartner = false,
                )
            },
        )
        val activeMatch = androidx.compose.runtime.mutableStateOf(partnerState)

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = "p0",
                        matchState = activeMatch.value,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_ribbon_team_mode", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_hud_team_mode").assertIsDisplayed()
        // The mode is table-wide information: it belongs to the top ribbon/HUD, not
        // repeated under every seat avatar.
        composeTestRule.onNodeWithTag("shelem_seat_mode_badge_1", useUnmergedTree = true).assertDoesNotExist()

        composeTestRule.runOnUiThread { activeMatch.value = soloState }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("shelem_ribbon_team_mode", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_hud_team_mode").assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_seat_mode_badge_1", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun royalCarpetBackdropAndPastRoundsMenuOpenCompleteRoundLedger() {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.FOUR,
                    deckVariant = ShelemDeckVariant.CLASSIC,
                    tableFeltId = "ROYAL_CRIMSON",
                ),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_past_rounds_ui",
            random = Random(44L),
        )
        val round1Summary = com.example.games.shelem.model.ShelemRoundSummary(
            roundNumber = 1,
            declarerSeat = 0,
            partnerSeat = null,
            solo = false,
            bid = 120,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.SPADES,
            declaringTeam = 0,
            teamCardPoints = listOf(100, 0),
            teamTrickCounts = listOf(8, 4),
            teamEarnedPoints = listOf(140, 25),
            teamScoreDelta = listOf(140, 25),
            contractMade = true,
            slam = false,
            doubleNegative = false,
            cumulativeScores = listOf(140, 25),
        )
        val stateWithHistory = base.copy(
            roundNumber = 2,
            roundHistory = listOf(round1Summary),
            teamScores = listOf(140, 25),
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = "p0",
                        matchState = stateWithHistory,
                        viewingSeat = 0,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_royal_carpet_backdrop", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("shelem_open_carpet_arena", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("guild_match_menu_btn").performClick()
        composeTestRule.onNodeWithTag("shelem_menu_past_rounds_btn").assertIsDisplayed().performClick()
        composeTestRule.onNodeWithTag("shelem_past_round_card_1", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun roundTableStageRemainsStaticAcrossPhasesAndCardCounts() {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.CLASSIC),
                seats = listOf(
                    ShelemSeatDraft("p0", "Host", isBot = false),
                    ShelemSeatDraft("p1", "East", isBot = true),
                    ShelemSeatDraft("p2", "North", isBot = true),
                    ShelemSeatDraft("p3", "West", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_static_table_bounds",
            random = Random(77L),
        )
        val viewer = base.currentSeat ?: 0
        val biddingState = base.copy(
            players = base.players.mapIndexed { idx, p -> if (idx == viewer) p.copy(isBot = false) else p },
        )
        val playing12 = biddingState.copy(
            phase = com.example.games.shelem.model.ShelemPhase.PLAYING,
            declarerSeat = viewer,
            trumpSuit = com.example.games.shelem.model.ShelemSuit.HEARTS,
            firstLeadPending = false,
        )
        val playing5 = playing12.copy(
            players = playing12.players.mapIndexed { idx, p ->
                if (idx == viewer) p.copy(hand = p.hand.take(5)) else p
            },
        )
        val playing0 = playing12.copy(
            players = playing12.players.mapIndexed { idx, p ->
                if (idx == viewer) p.copy(hand = emptyList()) else p
            },
        )

        val activeMatch = androidx.compose.runtime.mutableStateOf(biddingState)
        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = biddingState.players[viewer].id,
                        matchState = activeMatch.value,
                        viewingSeat = viewer,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        val biddingBounds = composeTestRule.onNodeWithTag("shelem_round_table_stage", useUnmergedTree = true).getUnclippedBoundsInRoot()

        composeTestRule.runOnUiThread { activeMatch.value = playing12 }
        composeTestRule.waitForIdle()
        val playing12Bounds = composeTestRule.onNodeWithTag("shelem_round_table_stage", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(biddingBounds, playing12Bounds)

        composeTestRule.runOnUiThread { activeMatch.value = playing5 }
        composeTestRule.waitForIdle()
        val playing5Bounds = composeTestRule.onNodeWithTag("shelem_round_table_stage", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(biddingBounds, playing5Bounds)

        composeTestRule.runOnUiThread { activeMatch.value = playing0 }
        composeTestRule.waitForIdle()
        val playing0Bounds = composeTestRule.onNodeWithTag("shelem_round_table_stage", useUnmergedTree = true).getUnclippedBoundsInRoot()
        assertEquals(biddingBounds, playing0Bounds)
        composeTestRule.onNodeWithTag("shelem_hand_empty", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun fivePlayerOpeningPromptNeverCoversAnySeatPlaque() {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = (0 until 5).map { index ->
                    ShelemSeatDraft("p$index", "P$index", isBot = index != 0)
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_opening_prompt_5p",
            random = Random(96L),
        )
        val viewer = 0
        // A five-player partner table renders four opponent plaques around the
        // viewer. Hokm is still unset after the bury, so the "First card
        // declares Hokm" prompt is shown on the felt.
        val openingState = base.copy(
            phase = com.example.games.shelem.model.ShelemPhase.PLAYING,
            declarerSeat = viewer,
            partnerSeat = 1,
            solo = false,
            currentSeat = viewer,
            trumpSuit = null,
            firstLeadPending = true,
            currentTrick = null,
            lastTrick = null,
            players = base.players.map { player ->
                when (player.seat) {
                    viewer -> player.copy(teamId = 0, isDeclarer = true, isPartner = false)
                    1 -> player.copy(teamId = 0, isDeclarer = false, isPartner = true)
                    else -> player.copy(teamId = 1, isDeclarer = false, isPartner = false)
                }
            },
        )

        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = "p0",
                        matchState = openingState,
                        viewingSeat = viewer,
                    ),
                    soundEnabled = true,
                    isCurrentUserHost = true,
                    roomChatState = RoomChatUiState(),
                    currentUid = "",
                    onToggleSound = {},
                    onDispatchAction = {},
                    onDismissPrivacyCurtain = {},
                    onSelectTableTheme = {},
                    onSelectDeckSkin = {},
                    onClearError = {},
                    onClearBanner = {},
                    onClearDramaticCue = {},
                    onSendRoomChat = {},
                    onClearRoomChatError = {},
                    onMarkRoomChatRead = {},
                    onRestartLocalMatch = {},
                    onLeaveTable = {},
                    onTerminateHostMatch = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("shelem_round_table_stage", useUnmergedTree = true).assertIsDisplayed()
        val promptBounds = composeTestRule
            .onNodeWithTag("shelem_opening_prompt", useUnmergedTree = true)
            .assertIsDisplayed()
            .getUnclippedBoundsInRoot()

        for (offset in 1 until 5) {
            val seat = (viewer + offset) % 5
            val seatBounds = composeTestRule
                .onNodeWithTag("shelem_seat_card_$seat", useUnmergedTree = true)
                .assertIsDisplayed()
                .getUnclippedBoundsInRoot()
            assertFalse(
                "Opening prompt $promptBounds overlaps seat card $seat at $seatBounds",
                promptBounds.intersects(seatBounds),
            )
        }
    }
}

private fun DpRect.intersects(other: DpRect): Boolean =
    left < other.right && other.left < right && top < other.bottom && other.top < bottom
