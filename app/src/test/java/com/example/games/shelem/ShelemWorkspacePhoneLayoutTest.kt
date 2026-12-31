package com.example.games.shelem

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.screens.ShelemMatchWorkspaceScreen
import com.example.games.shelem.viewmodel.ShelemUiState
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Phone-portrait regression coverage for the Shelem table stage versus the
 * height-changing top contract/score ribbon.
 *
 * The ribbon is an overlay above the stage; the stage uses a state-invariant
 * top inset, so that inset must clear the tallest Playing ribbon (five-player
 * tables with the verdict plaque) or the 4P North plaque and 5P upper seats and
 * thrown cards disappear under it.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShelemWorkspacePhoneLayoutTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun fourPlayerNorthSeatAndCardsClearTheRibbon() {
        val state = fourPlayerState(bid = 120)
        renderAndCapture(state, name = "4p_mid")
        assertTableClearsRibbon(
            state = state,
            name = "4P",
            opponentSeats = listOf(1, 2, 3),
            minSeatGapDp = 12f,
            minCardGapDp = 12f,
        )
    }

    @Test
    fun fourPlayerNorthSeatClearsTheTallerSecuredRibbon() {
        val state = withSecuredVerdict(fourPlayerState(bid = 120))
        renderAndCapture(state, name = "4p_secured")
        assertTableClearsRibbon(
            state = state,
            name = "4P secured",
            opponentSeats = listOf(1, 2, 3),
            minSeatGapDp = 12f,
            minCardGapDp = 12f,
        )
    }

    @Test
    fun fivePlayerUpperSeatsAndCardsSitComfortablyBelowTheRibbon() {
        val state = fivePlayerState()
        renderAndCapture(state, name = "5p_mid")
        assertTableClearsRibbon(
            state = state,
            name = "5P",
            opponentSeats = listOf(1, 2, 3, 4),
            minSeatGapDp = 48f,
            minCardGapDp = 36f,
        )
    }

    @Test
    fun fivePlayerUpperSeatsClearTheTallerSecuredRibbon() {
        val state = withSecuredVerdict(fivePlayerState())
        renderAndCapture(state, name = "5p_secured")
        assertTableClearsRibbon(
            state = state,
            name = "5P secured",
            opponentSeats = listOf(1, 2, 3, 4),
            minSeatGapDp = 48f,
            minCardGapDp = 36f,
        )
    }

    @Test
    fun threePlayerSeatsAndCardsClearTheRibbon() {
        val state = threePlayerState()
        renderAndCapture(state, name = "3p_mid")
        assertTableClearsRibbon(
            state = state,
            name = "3P",
            opponentSeats = listOf(1, 2),
            minSeatGapDp = 12f,
            minCardGapDp = 12f,
            maxCardGapDp = 130f,
        )
    }

    @Test
    fun threePlayerSeatsClearTheTallerSecuredRibbon() {
        val state = withSecuredVerdict(threePlayerState())
        renderAndCapture(state, name = "3p_secured")
        assertTableClearsRibbon(
            state = state,
            name = "3P secured",
            opponentSeats = listOf(1, 2),
            minSeatGapDp = 12f,
            minCardGapDp = 12f,
            maxCardGapDp = 130f,
        )
    }

    private fun assertTableClearsRibbon(
        state: ShelemMatchState,
        name: String,
        opponentSeats: List<Int>,
        minSeatGapDp: Float,
        minCardGapDp: Float,
        maxCardGapDp: Float? = null,
    ) {
        val ribbon = bounds("shelem_contract_risk_ribbon")
        val stage = bounds("shelem_round_table_stage")
        val seatRects = opponentSeats.associateWith { seat -> bounds("shelem_seat_card_$seat") }
        val cardRects = state.currentTrick?.plays.orEmpty().associate { play ->
            play.seat to bounds("shelem_trick_card_seat_${play.seat}")
        }

        seatRects.forEach { (seat, seatBounds) ->
            val gap = seatBounds.top.value - ribbon.bottom.value
            assertTrue(
                "$name: seat $seat top=${seatBounds.top} must clear ribbon bottom=${ribbon.bottom} by ≥${minSeatGapDp}dp (gap=${gap}dp)",
                gap >= minSeatGapDp,
            )
        }
        cardRects.forEach { (seat, cardBounds) ->
            val gap = cardBounds.top.value - ribbon.bottom.value
            assertTrue(
                "$name: trick card for seat $seat top=${cardBounds.top} must clear ribbon bottom=${ribbon.bottom} by ≥${minCardGapDp}dp (gap=${gap}dp)",
                gap >= minCardGapDp,
            )
            assertTrue(
                "$name: trick card for seat $seat [$cardBounds] must stay inside the stage [$stage]",
                cardBounds.left >= stage.left - Dp(0.5f) &&
                    cardBounds.right <= stage.right + Dp(0.5f) &&
                    cardBounds.top >= stage.top - Dp(0.5f) &&
                    cardBounds.bottom <= stage.bottom + Dp(0.5f),
            )
        }
        if (maxCardGapDp != null) {
            val highestCardTop = cardRects.values.minOfOrNull { it.top.value }
            if (highestCardTop != null) {
                val gap = highestCardTop - ribbon.bottom.value
                assertTrue(
                    "$name: played cards should sit within ${maxCardGapDp}dp of the ribbon (gap=${gap}dp)",
                    gap <= maxCardGapDp,
                )
            }
        }

        val seats = seatRects.values.toList()
        for (i in seats.indices) {
            for (j in i + 1 until seats.size) {
                assertFalse(
                    "$name: seat plaques ${seats[i]} and ${seats[j]} must not overlap",
                    seats[i].overlaps(seats[j]),
                )
            }
        }
        val cards = cardRects.values.toList()
        for (i in cards.indices) {
            for (j in i + 1 until cards.size) {
                assertFalse(
                    "$name: played cards ${cards[i]} and ${cards[j]} must not overlap",
                    cards[i].overlaps(cards[j]),
                )
            }
            seats.forEach { seatRect ->
                assertFalse(
                    "$name: played card ${cards[i]} must not overlap seat plaque $seatRect",
                    cards[i].overlaps(seatRect),
                )
            }
        }
    }

    private fun DpRect.overlaps(other: DpRect): Boolean =
        left.value < other.right.value - 0.5f &&
            right.value > other.left.value + 0.5f &&
            top.value < other.bottom.value - 0.5f &&
            bottom.value > other.top.value + 0.5f

    private fun renderAndCapture(state: ShelemMatchState, name: String) {
        composeTestRule.setContent {
            GuildHallTheme {
                ShelemMatchWorkspaceScreen(
                    uiState = ShelemUiState(
                        localPlayerId = state.players[0].id,
                        matchState = state,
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
        composeTestRule.waitForIdle()

        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "shelem_workspace_$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }

        println("LAYOUT[$name] ribbon=${bounds("shelem_contract_risk_ribbon")}")
        println("LAYOUT[$name] stage=${bounds("shelem_round_table_stage")}")
        (1 until state.seatCount).forEach { offset ->
            val seat = offset
            val seatBounds = runCatching { bounds("shelem_seat_card_$seat") }.getOrNull()
            println("LAYOUT[$name] seat$seat=$seatBounds")
        }
        state.currentTrick?.plays.orEmpty().forEach { play ->
            val cardBounds = runCatching { bounds("shelem_trick_card_seat_${play.seat}") }.getOrNull()
            println("LAYOUT[$name] trickSeat${play.seat}=$cardBounds")
        }
        println("LAYOUT[$name] screenshot=${outFile.absolutePath}")
    }

    private fun bounds(tag: String): DpRect =
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun withSecuredVerdict(state: ShelemMatchState): ShelemMatchState {
        val declarer = state.declarerSeat ?: 0
        val participants = (0 until state.seatCount).map { (declarer + it) % state.seatCount }
        val securedTrick = ShelemTrick(
            index = 99,
            leaderSeat = declarer,
            participantSeats = participants,
            winnerSeat = declarer,
            points = state.rules.totalPoints,
        )
        return state.copy(completedTricks = listOf(securedTrick))
    }

    private fun fourPlayerState(bid: Int): ShelemMatchState {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FOUR, ShelemDeckVariant.JOKERS),
                seats = listOf(
                    ShelemSeatDraft("p0", "Kiana", isBot = false),
                    ShelemSeatDraft("p1", "Sina", isBot = true),
                    ShelemSeatDraft("p2", "Tara", isBot = true),
                    ShelemSeatDraft("p3", "Omid", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_layout_4p",
            random = Random(211L),
        )
        val discard = match.players[0].hand.take(match.rules.widowSize)
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 3,
            participantSeats = listOf(3, 0, 1, 2),
            plays = listOf(
                ShelemPlay(3, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.NINE)),
                ShelemPlay(0, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)),
                ShelemPlay(1, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)),
                ShelemPlay(2, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FOUR)),
            ),
            leadSuit = ShelemSuit.CLUBS,
        )
        return match.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 2,
            bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = bid,
                highestBidderSeat = 0,
            ),
            trumpSuit = ShelemSuit.HEARTS,
            discard = discard,
            currentSeat = 0,
            currentTrick = trick,
            teamScores = listOf(30, 20),
        )
    }

    private fun threePlayerState(): ShelemMatchState {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.THREE, ShelemDeckVariant.JOKERS),
                seats = (0 until 3).map { index ->
                    ShelemSeatDraft("p$index", "P$index", isBot = index != 0)
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_layout_3p",
            random = Random(213L),
        )
        val discard = base.players[0].hand.take(base.rules.widowSize)
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 1,
            participantSeats = listOf(1, 2, 0),
            plays = listOf(
                ShelemPlay(1, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.NINE)),
                ShelemPlay(2, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)),
                ShelemPlay(0, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FIVE)),
            ),
            leadSuit = ShelemSuit.CLUBS,
        )
        return base.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = null,
            solo = true,
            currentSeat = 0,
            trumpSuit = ShelemSuit.HEARTS,
            bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = 110,
                highestBidderSeat = 0,
            ),
            discard = discard,
            currentTrick = trick,
            players = base.players.map { player ->
                if (player.seat == 0) {
                    player.copy(teamId = 0, isDeclarer = true, isPartner = false)
                } else {
                    player.copy(teamId = 1, isDeclarer = false, isPartner = false)
                }
            },
        )
    }

    private fun fivePlayerState(): ShelemMatchState {
        val base = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(ShelemPlayerCount.FIVE, ShelemDeckVariant.JOKERS),
                seats = (0 until 5).map { index ->
                    ShelemSeatDraft("p$index", "P$index", isBot = index != 0)
                },
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_layout_5p",
            random = Random(212L),
        )
        val discard = base.players[0].hand.take(base.rules.widowSize)
        val trick = ShelemTrick(
            index = 0,
            leaderSeat = 1,
            participantSeats = listOf(1, 2, 3, 4, 0),
            plays = listOf(
                ShelemPlay(1, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.NINE)),
                ShelemPlay(2, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.TWO)),
                ShelemPlay(3, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.THREE)),
                ShelemPlay(4, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FOUR)),
                ShelemPlay(0, ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FIVE)),
            ),
            leadSuit = ShelemSuit.CLUBS,
        )
        return base.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 1,
            solo = false,
            currentSeat = 0,
            trumpSuit = ShelemSuit.HEARTS,
            bidding = ShelemBiddingState(
                currentSeat = 0,
                highestBid = 100,
                highestBidderSeat = 0,
            ),
            discard = discard,
            currentTrick = trick,
            players = base.players.map { player ->
                when (player.seat) {
                    0 -> player.copy(teamId = 0, isDeclarer = true, isPartner = false)
                    1 -> player.copy(teamId = 0, isDeclarer = false, isPartner = true)
                    else -> player.copy(teamId = 1, isDeclarer = false, isPartner = false)
                }
            },
        )
    }
}
