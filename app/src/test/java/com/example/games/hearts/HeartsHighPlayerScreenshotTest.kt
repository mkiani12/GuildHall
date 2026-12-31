package com.example.games.hearts

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpRect
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.theme.GuildHallTheme
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsLobbyConfig
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.model.HeartsVariant
import com.example.games.hearts.ui.screens.HeartsMatchWorkspaceScreen
import com.example.games.hearts.viewmodel.HeartsUiState
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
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
 * Phone-portrait regression coverage for high-player-count Hearts tables:
 * - 6–10P played cards sit radially/row-aligned directly in front of each owner's seat with no
 *   name or avatar badges (cards never truncate names);
 * - every player plaque is evenly distributed around the table perimeter;
 * - a Withheld Kitty appearing/resolving never shifts seats or cards ("drift");
 * - Cancelling Hearts VOID cards keep the darkened scrim + crimson border, with the VOID plaque
 *   anchored to the bottom inside the card so rank/suit/skin stay readable;
 * - Shelem-only card point pills (+5/+10) never leak into any Hearts surface;
 * - the last-trick dialog mirrors in-front-of-owner placement and cancellation styling.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class HeartsHighPlayerScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val tenNames = listOf(
        "You", "Soraya", "Cyrus", "Leila", "Arman",
        "Tara", "Darius", "Nazanin", "Kaveh", "Shirin",
    )

    private fun createBase(
        names: List<String>,
        variant: HeartsVariant,
        sessionId: String,
    ): HeartsMatchState {
        val seats = names.mapIndexed { idx, name ->
            HeartsSeatDraft("p$idx", name, avatarId = idx, isBot = idx > 0, difficulty = HeartsDifficulty.MEDIUM)
        }
        return HeartsEngine.createMatch(
            config = HeartsLobbyConfig(
                rules = HeartsRules(
                    playerCount = names.size,
                    variant = variant,
                    jackOfDiamondsBonus = true,
                ),
                seats = seats,
            ),
            sessionId = sessionId,
            random = Random(42L),
        )
    }

    private fun tenPlayerState(
        withheld: Boolean = false,
        duplicatePair: Boolean = true,
    ): Pair<HeartsMatchState, HeartsTrick> {
        val base = createBase(tenNames, HeartsVariant.CANCELLING, "hearts_10p_shot")
        val trickPlays = listOf(
            HeartsPlay(0, HeartsCard("d1_a_d", HeartsSuit.DIAMONDS, HeartsRank.ACE)),
            HeartsPlay(1, HeartsCard("d1_k_d", HeartsSuit.DIAMONDS, HeartsRank.KING)),
            HeartsPlay(2, HeartsCard("d1_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
            HeartsPlay(
                3,
                if (duplicatePair) HeartsCard("d2_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)
                else HeartsCard("d1_9_d", HeartsSuit.DIAMONDS, HeartsRank.NINE),
            ),
            HeartsPlay(4, HeartsCard("d1_3_d", HeartsSuit.DIAMONDS, HeartsRank.THREE)),
            HeartsPlay(5, HeartsCard("d1_7_d", HeartsSuit.DIAMONDS, HeartsRank.SEVEN)),
            HeartsPlay(6, HeartsCard("d1_9_s", HeartsSuit.SPADES, HeartsRank.NINE)),
            HeartsPlay(7, HeartsCard("d1_4_d", HeartsSuit.DIAMONDS, HeartsRank.FOUR)),
            HeartsPlay(8, HeartsCard("d1_6_d", HeartsSuit.DIAMONDS, HeartsRank.SIX)),
            HeartsPlay(9, HeartsCard("d1_10_d", HeartsSuit.DIAMONDS, HeartsRank.TEN)),
        )
        val fullTrick = HeartsTrick(
            index = 1,
            leaderSeat = 2,
            plays = trickPlays,
            winnerSeat = 0,
        )
        val state = base.copy(
            phase = HeartsPhase.PLAYING,
            currentTrick = fullTrick,
            lastTrick = fullTrick,
            withheldCards = if (withheld) listOf(HeartsCard("h1", HeartsSuit.HEARTS, HeartsRank.FIVE)) else emptyList(),
            withheldTrickCount = if (withheld) 1 else 0,
        )
        return state to fullTrick
    }

    private fun circularPlayerState(playerCount: Int): Pair<HeartsMatchState, HeartsTrick> {
        val names = tenNames.take(playerCount)
        val base = createBase(names, HeartsVariant.CANCELLING, "hearts_${playerCount}p_circular")
        val plays = listOf(
            HeartsPlay(0, HeartsCard("c_a_d", HeartsSuit.DIAMONDS, HeartsRank.ACE)),
            HeartsPlay(1, HeartsCard("c_k_d", HeartsSuit.DIAMONDS, HeartsRank.KING)),
            HeartsPlay(2, HeartsCard("c_q_d", HeartsSuit.DIAMONDS, HeartsRank.QUEEN)),
            HeartsPlay(3, HeartsCard("c_j_d", HeartsSuit.DIAMONDS, HeartsRank.JACK)),
            HeartsPlay(4, HeartsCard("c_10_d", HeartsSuit.DIAMONDS, HeartsRank.TEN)),
            HeartsPlay(5, HeartsCard("c_9_d", HeartsSuit.DIAMONDS, HeartsRank.NINE)),
            HeartsPlay(6, HeartsCard("c_8_d", HeartsSuit.DIAMONDS, HeartsRank.EIGHT)),
            HeartsPlay(7, HeartsCard("c_7_d", HeartsSuit.DIAMONDS, HeartsRank.SEVEN)),
            HeartsPlay(8, HeartsCard("c_6_d", HeartsSuit.DIAMONDS, HeartsRank.SIX)),
            HeartsPlay(9, HeartsCard("c_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
        ).take(playerCount)
        val fullTrick = HeartsTrick(
            index = 1,
            leaderSeat = 2,
            plays = plays,
            winnerSeat = 0,
        )
        val state = base.copy(
            phase = HeartsPhase.PLAYING,
            currentTrick = fullTrick,
            lastTrick = fullTrick,
        )
        return state to fullTrick
    }

    @Test
    fun circularLayoutsForSixSevenAndEightPlayersEvenlySpaceSeatsAndCards() {
        val entries = (6..8).map { count -> count to circularPlayerState(count) }
        var activeState by mutableStateOf(entries.first().second.first)
        var activeTrick by mutableStateOf(entries.first().second.second)
        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "You",
                        matchState = activeState,
                        viewingSeat = 0,
                        heldCompletedTrick = activeTrick,
                        trickSweepActive = false,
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

        entries.forEach { (count, pair) ->
            activeState = pair.first
            activeTrick = pair.second
            composeTestRule.mainClock.advanceTimeBy(900L)
            composeTestRule.waitForIdle()
            captureBitmap("${count}p_circular")

            assertNoOwnerBadges()
            assertNoPointBadges()
            val cards = (0 until count).map { bounds("hearts_trick_card_$it") }
            val firstCard = cards.first()
            val cardWidth = firstCard.right.value - firstCard.left.value
            assertTrue(
                "${count}P circular cards should stay full-size, got ${cardWidth}dp",
                cardWidth >= (if (count >= 8) 49.5f else 51.5f),
            )
            assertNoPairwiseOverlap("${count}P circular played cards", cards)
            assertCardsSitInFrontOfOwners(
                arenaTag = "hearts_round_table_stage",
                cardTagPrefix = "hearts_trick_card",
                plaqueTagPrefix = "hearts_seat_plaque",
                seatRange = 1 until count,
                hasViewerPlaque = false,
            )
        }
    }

    @Test
    fun ninePlayerTableScreenshotShowsAllCardsWithOwners() {
        val (state, trick) = circularPlayerState(9)
        setWorkspace(state, trick, held = true)
        captureBitmap("9p_final")

        assertNoOwnerBadges()
        assertNoPointBadges()
        val cards = (0 until 9).map { bounds("hearts_trick_card_$it") }
        assertNoPairwiseOverlap("9P played cards", cards)
        assertCardsSitInFrontOfOwners(
            arenaTag = "hearts_round_table_stage",
            cardTagPrefix = "hearts_trick_card",
            plaqueTagPrefix = "hearts_seat_plaque",
            seatRange = 1..8,
            hasViewerPlaque = false,
        )
    }

    private fun fourPlayerState(): Pair<HeartsMatchState, HeartsTrick> {
        val names = listOf("You", "Kian", "Nima", "Dorsa")
        val base = createBase(names, HeartsVariant.CANCELLING, "hearts_4p_shot")
        val trickPlays = listOf(
            HeartsPlay(0, HeartsCard("d1_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
            HeartsPlay(1, HeartsCard("d2_5_d", HeartsSuit.DIAMONDS, HeartsRank.FIVE)),
            HeartsPlay(2, HeartsCard("d1_8_d", HeartsSuit.DIAMONDS, HeartsRank.EIGHT)),
            HeartsPlay(3, HeartsCard("c1_k_c", HeartsSuit.CLUBS, HeartsRank.KING)),
        )
        val fullTrick = HeartsTrick(
            index = 1,
            leaderSeat = 0,
            plays = trickPlays,
            winnerSeat = 2,
        )
        val hand = listOf(
            HeartsCard("h_10_c", HeartsSuit.CLUBS, HeartsRank.TEN),
            HeartsCard("h_5_h", HeartsSuit.HEARTS, HeartsRank.FIVE),
            HeartsCard("h_a_s", HeartsSuit.SPADES, HeartsRank.ACE),
            HeartsCard("h_k_s", HeartsSuit.SPADES, HeartsRank.KING),
            HeartsCard("h_q_s", HeartsSuit.SPADES, HeartsRank.QUEEN),
            HeartsCard("h_2_c", HeartsSuit.CLUBS, HeartsRank.TWO),
        )
        val state = base.copy(
            phase = HeartsPhase.PLAYING,
            currentTrick = fullTrick,
            lastTrick = fullTrick,
            players = base.players.mapIndexed { idx, p -> if (idx == 0) p.copy(hand = hand) else p },
        )
        return state to fullTrick
    }

    private fun setWorkspace(
        state: HeartsMatchState,
        fullTrick: HeartsTrick?,
        held: Boolean,
    ) {
        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "You",
                        matchState = state,
                        viewingSeat = 0,
                        heldCompletedTrick = if (held) fullTrick else null,
                        trickSweepActive = false,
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
        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.waitForIdle()
    }

    private fun captureBitmap(name: String): Bitmap {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "hearts_$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("HEARTS[$name] screenshot=${outFile.absolutePath}")
        return bitmap
    }

    private fun bounds(tag: String): DpRect =
        composeTestRule.onNodeWithTag(tag, useUnmergedTree = true).getUnclippedBoundsInRoot()

    private fun DpRect.overlaps(other: DpRect, toleranceDp: Float = 0.5f): Boolean =
        left.value < other.right.value - toleranceDp &&
            right.value > other.left.value + toleranceDp &&
            top.value < other.bottom.value - toleranceDp &&
            bottom.value > other.top.value + toleranceDp

    private fun assertNoPointBadges() {
        val count = composeTestRule
            .onAllNodesWithTag("shelem_point_badge", useUnmergedTree = true)
            .fetchSemanticsNodes().size
        assertTrue("Hearts must never render Shelem card point pills", count == 0)
    }

    private fun assertNoOwnerBadges() {
        listOf("hearts_trick_card_owner", "hearts_last_trick_card_owner").forEach { prefix ->
            (0 until 10).forEach { seat ->
                val count = composeTestRule
                    .onAllNodesWithTag("${prefix}_$seat", useUnmergedTree = true)
                    .fetchSemanticsNodes().size
                assertTrue(
                    "Played cards must not render owner name/avatar badge ${prefix}_$seat",
                    count == 0,
                )
            }
        }
    }

    private fun centerOf(rect: DpRect): Pair<Float, Float> =
        (rect.left.value + rect.right.value) * 0.5f to (rect.top.value + rect.bottom.value) * 0.5f

    private fun assertNoPairwiseOverlap(label: String, rects: List<DpRect>) {
        for (i in rects.indices) {
            for (j in i + 1 until rects.size) {
                assertFalse(
                    "$label: item $i (${rects[i]}) must not overlap item $j (${rects[j]})",
                    rects[i].overlaps(rects[j]),
                )
            }
        }
    }

    /**
     * Each opponent's played card must read as sitting directly in front of that player:
     * it is nearer the arena center than its plaque and its nearest plaque is its own owner's.
     */
    private fun assertCardsSitInFrontOfOwners(
        arenaTag: String,
        cardTagPrefix: String,
        plaqueTagPrefix: String,
        seatRange: IntRange,
        hasViewerPlaque: Boolean,
    ) {
        val arena = bounds(arenaTag)
        val (arenaCx, arenaCy) = centerOf(arena)
        val plaqueCenters = seatRange.associateWith { seat ->
            centerOf(bounds("${plaqueTagPrefix}_$seat"))
        }
        seatRange.forEach { seat ->
            val card = bounds("${cardTagPrefix}_$seat")
            val (cardCx, cardCy) = centerOf(card)
            val (plaqueCx, plaqueCy) = plaqueCenters.getValue(seat)

            val cardRadius = kotlin.math.hypot(cardCx - arenaCx, cardCy - arenaCy)
            val plaqueRadius = kotlin.math.hypot(plaqueCx - arenaCx, plaqueCy - arenaCy)
            assertTrue(
                "Seat $seat card center ($cardCx,$cardCy) should sit inward of its plaque " +
                    "($plaqueCx,$plaqueCy) relative to arena center ($arenaCx,$arenaCy)",
                cardRadius < plaqueRadius - 8f,
            )

            if (hasViewerPlaque) {
                if (seat == 0) {
                    // Viewer's card sits directly above/inside the bottom-center viewer plaque.
                    assertTrue(
                        "Viewer card should be horizontally centered over viewer plaque " +
                            "(card=$cardCx, plaque=$plaqueCx)",
                        kotlin.math.abs(cardCx - plaqueCx) <= 24f,
                    )
                    assertTrue(
                        "Viewer card should sit inward (above) the viewer plaque " +
                            "(card=$cardCy, plaque=$plaqueCy)",
                        cardCy < plaqueCy - 8f,
                    )
                } else {
                    val nearestOpponentSeat = plaqueCenters
                        .filterKeys { it != 0 }
                        .minByOrNull { (_, pair) ->
                            val dx = pair.first - cardCx
                            val dy = pair.second - cardCy
                            dx * dx + dy * dy
                        }?.key
                    assertTrue(
                        "Opponent card for seat $seat should be nearest to seat $seat plaque, not seat $nearestOpponentSeat",
                        nearestOpponentSeat == seat,
                    )
                }
            } else if (seat != 0) {
                val nearestOpponentSeat = plaqueCenters.minByOrNull { (_, pair) ->
                    val dx = pair.first - cardCx
                    val dy = pair.second - cardCy
                    dx * dx + dy * dy
                }?.key
                assertTrue(
                    "Opponent card for seat $seat should be nearest to seat $seat plaque, not seat $nearestOpponentSeat",
                    nearestOpponentSeat == seat,
                )
            }
        }
    }

    private fun assertVoidPlaqueBottomInsideCard(cardTag: String, plaqueTag: String) {
        val card = bounds(cardTag)
        val plaque = bounds(plaqueTag)
        assertTrue(
            "VOID plaque ($plaque) must stay inside card ($card)",
            plaque.left.value >= card.left.value - 1.5f &&
                plaque.right.value <= card.right.value + 1.5f &&
                plaque.top.value >= card.top.value - 1.5f &&
                plaque.bottom.value <= card.bottom.value + 1.5f,
        )
        val cardHeight = card.bottom.value - card.top.value
        assertTrue(
            "VOID plaque ($plaque) must sit in the lower part of the card ($card) so rank/skin stay visible",
            plaque.top.value >= card.top.value + cardHeight * 0.5f,
        )
    }

    @Test
    fun tenPlayerPlayedCardsSitInFrontOfOwnersWithoutNameBadges() {
        val (state, trick) = tenPlayerState(withheld = false)
        setWorkspace(state, trick, held = true)
        captureBitmap("10p_held")

        assertNoOwnerBadges()
        assertNoPointBadges()
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d1_5_d", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d2_5_d", useUnmergedTree = true).assertIsDisplayed()

        val cards = (0 until 10).map { bounds("hearts_trick_card_$it") }
        assertNoPairwiseOverlap("10P played cards", cards)
        assertCardsSitInFrontOfOwners(
            arenaTag = "hearts_round_table_stage",
            cardTagPrefix = "hearts_trick_card",
            plaqueTagPrefix = "hearts_seat_plaque",
            seatRange = 1..9,
            hasViewerPlaque = false,
        )
        assertVoidPlaqueBottomInsideCard("hearts_trick_card_2", "hearts_void_plaque_d1_5_d")
        assertVoidPlaqueBottomInsideCard("hearts_trick_card_3", "hearts_void_plaque_d2_5_d")
    }

    @Test
    fun tenPlayerWithheldKittyDoesNotDriftOrOverlapCards() {
        val (initial, trick) = tenPlayerState(withheld = false)
        val base = initial.copy(withheldCards = emptyList(), withheldTrickCount = 0)
        var activeState by mutableStateOf(base)

        composeTestRule.setContent {
            GuildHallTheme {
                HeartsMatchWorkspaceScreen(
                    uiState = HeartsUiState(
                        localPlayerId = "p0",
                        localDisplayName = "You",
                        matchState = activeState,
                        viewingSeat = 0,
                        heldCompletedTrick = trick,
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
        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.waitForIdle()

        val trackedTags = (1 until 10).map { "hearts_seat_plaque_$it" } +
            (0 until 10).map { "hearts_trick_card_$it" }
        val before = trackedTags.associateWith { bounds(it) }

        activeState = base.copy(
            withheldCards = listOf(HeartsCard("h1", HeartsSuit.HEARTS, HeartsRank.FIVE)),
            withheldTrickCount = 1,
        )
        composeTestRule.mainClock.advanceTimeBy(500L)
        composeTestRule.waitForIdle()
        val after = trackedTags.associateWith { bounds(it) }

        trackedTags.forEach { tag ->
            val a = before.getValue(tag)
            val b = after.getValue(tag)
            assertTrue(
                "$tag drifted when the Withheld Kitty appeared: $a -> $b",
                abs(a.left.value - b.left.value) <= 0.25f &&
                    abs(a.top.value - b.top.value) <= 0.25f &&
                    abs(a.right.value - b.right.value) <= 0.25f &&
                    abs(a.bottom.value - b.bottom.value) <= 0.25f,
            )
        }

        composeTestRule.onNodeWithTag("hearts_withheld_kitty_badge", useUnmergedTree = true).assertIsDisplayed()
        val kitty = bounds("hearts_withheld_kitty_badge")
        trackedTags.forEach { tag ->
            assertFalse(
                "Withheld Kitty badge ($kitty) must not overlap $tag (${after.getValue(tag)})",
                kitty.overlaps(after.getValue(tag)),
            )
        }
        captureBitmap("10p_kitty")
    }

    @Test
    fun fourPlayerCardsHideShelemPointPillsAndGreyVoidCards() {
        val (state, trick) = fourPlayerState()
        setWorkspace(state, trick, held = true)
        val bitmap = captureBitmap("4p_void")

        assertNoPointBadges()
        assertNoOwnerBadges()
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d1_5_d", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("hearts_cancelled_card_d2_5_d", useUnmergedTree = true).assertIsDisplayed()
        assertVoidPlaqueBottomInsideCard("hearts_trick_card_0", "hearts_void_plaque_d1_5_d")
        assertVoidPlaqueBottomInsideCard("hearts_trick_card_1", "hearts_void_plaque_d2_5_d")

        // The cancelled card face must be visibly darkened versus a normal card face.
        val cancelledBrightness = averageLuminance(bitmap, bounds("hearts_trick_card_0"))
        val normalBrightness = averageLuminance(bitmap, bounds("hearts_trick_card_3"))
        println("HEARTS[4p_void] brightness cancelled=$cancelledBrightness normal=$normalBrightness")
        assertTrue(
            "VOID card should be greyed out (cancelled=$cancelledBrightness, normal=$normalBrightness)",
            cancelledBrightness < normalBrightness - 0.12,
        )
    }

    private fun averageLuminance(bitmap: Bitmap, rect: DpRect): Double {
        val density = composeTestRule.activity.resources.displayMetrics.density
        val left = (rect.left.value * density).toInt()
        val top = (rect.top.value * density).toInt()
        val right = (rect.right.value * density).toInt()
        val bottom = (rect.bottom.value * density).toInt()
        val x0 = left + ((right - left) * 0.58f).toInt()
        val x1 = left + ((right - left) * 0.88f).toInt()
        val y0 = top + ((bottom - top) * 0.12f).toInt()
        val y1 = top + ((bottom - top) * 0.34f).toInt()
        var sum = 0.0
        var count = 0
        for (y in y0 until y1) {
            for (x in x0 until x1) {
                val c = bitmap.getPixel(x, y)
                sum += (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
                count++
            }
        }
        return if (count == 0) 0.0 else sum / count
    }

    @Test
    fun lastTrickDialogShowsCardsInFrontOfOwnersWithBottomVoidPlaques() {
        val (base, trick) = tenPlayerState(withheld = false)
        setWorkspace(base, trick, held = true)
        composeTestRule.onNodeWithTag("hearts_hud_last_trick_btn", useUnmergedTree = true)
            .assertIsDisplayed()
            .performClick()
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("hearts_last_trick_dialog", useUnmergedTree = true).assertIsDisplayed()
        assertNoOwnerBadges()
        val cards = (0 until 10).map { bounds("hearts_last_trick_card_$it") }
        assertNoPairwiseOverlap("Last Trick dialog cards", cards)
        assertCardsSitInFrontOfOwners(
            arenaTag = "hearts_last_trick_table_arena",
            cardTagPrefix = "hearts_last_trick_card",
            plaqueTagPrefix = "hearts_last_trick_seat",
            seatRange = 0..9,
            hasViewerPlaque = true,
        )
        assertNoPointBadges()
        composeTestRule
            .onNodeWithTag("hearts_last_trick_cancelled_card_d1_5_d", useUnmergedTree = true)
            .assertIsDisplayed()
        assertVoidPlaqueBottomInsideCard(
            "hearts_last_trick_card_2",
            "hearts_last_trick_void_plaque_d1_5_d",
        )
    }
}
