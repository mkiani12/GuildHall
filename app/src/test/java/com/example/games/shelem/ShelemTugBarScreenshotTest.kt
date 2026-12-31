package com.example.games.shelem

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import com.example.core.theme.GuildHallTheme
import com.example.core.theme.ShelemPalette
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemLobbyConfig
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemContractRiskRibbon
import java.io.File
import java.io.FileOutputStream
import kotlin.random.Random
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShelemTugBarScreenshotTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun captureMidHandDeclarer() {
        capture(
            name = "mid_hand_declarer",
            state = liveState(
                bid = 120,
                declaringTrickPoints = 60,
                defendingTrickPoints = 55,
            ),
            viewerSeat = 0,
        )
    }

    @Test
    fun captureMidHandDefender() {
        capture(
            name = "mid_hand_defender",
            state = liveState(
                bid = 120,
                declaringTrickPoints = 60,
                defendingTrickPoints = 55,
            ),
            viewerSeat = 1,
        )
    }

    @Test
    fun captureContractSecured() {
        capture(
            name = "contract_secured",
            state = liveState(
                bid = 120,
                declaringTrickPoints = 130,
                defendingTrickPoints = 35,
            ),
            viewerSeat = 0,
        )
    }

    @Test
    fun captureContractBrokenDouble() {
        capture(
            name = "contract_broken_double",
            state = liveState(
                bid = 120,
                declaringTrickPoints = 30,
                defendingTrickPoints = 110,
            ),
            viewerSeat = 0,
        )
    }

    private fun capture(
        name: String,
        state: ShelemMatchState,
        viewerSeat: Int,
    ) {
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ShelemPalette.RoyalCarpetBase)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                ) {
                    ShelemContractRiskRibbon(
                        state = state,
                        strings = ShelemStringBundle(false),
                        onOpenScoreboard = {},
                        viewerSeat = viewerSeat,
                    )
                }
            }
        }
        composeTestRule.waitForIdle()
        val view = composeTestRule.activity.window.decorView
        val fullBitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(fullBitmap))

        val bounds = composeTestRule
            .onNodeWithTag("shelem_contract_risk_ribbon")
            .getUnclippedBoundsInRoot()
        val density = view.resources.displayMetrics.density
        val margin = 10f
        val left = ((bounds.left.value - margin) * density).toInt().coerceAtLeast(0)
        val top = ((bounds.top.value - margin) * density).toInt().coerceAtLeast(0)
        val right = ((bounds.right.value + margin) * density).toInt().coerceAtMost(fullBitmap.width)
        val bottom = ((bounds.bottom.value + margin) * density).toInt().coerceAtMost(fullBitmap.height)
        val bitmap = Bitmap.createBitmap(
            fullBitmap,
            left,
            top,
            (right - left).coerceAtLeast(1),
            (bottom - top).coerceAtLeast(1),
        )
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "shelem_tug_bar_$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("SCREENSHOT_SAVED ${outFile.absolutePath}")
    }

    private fun liveState(
        bid: Int,
        declaringTrickPoints: Int,
        defendingTrickPoints: Int,
        doubleNegativeEnabled: Boolean = true,
    ): ShelemMatchState {
        val match = ShelemEngine.createMatch(
            config = ShelemLobbyConfig(
                rules = ShelemRules(
                    playerCount = ShelemPlayerCount.FOUR,
                    deckVariant = ShelemDeckVariant.JOKERS,
                    doubleNegativeEnabled = doubleNegativeEnabled,
                ),
                seats = listOf(
                    ShelemSeatDraft("p0", "Kiana", isBot = false),
                    ShelemSeatDraft("p1", "Sina", isBot = true),
                    ShelemSeatDraft("p2", "Tara", isBot = true),
                    ShelemSeatDraft("p3", "Omid", isBot = true),
                ),
                mode = ShelemPlayMode.PASS_AND_PLAY,
            ),
            sessionId = "shelem_tug_screenshot_$bid",
            random = Random(311L),
        )
        val discard = listOf(
            ShelemCard.standard(ShelemSuit.DIAMONDS, ShelemRank.TEN),
            ShelemCard.standard(ShelemSuit.SPADES, ShelemRank.TEN),
            ShelemCard.standard(ShelemSuit.CLUBS, ShelemRank.FIVE),
        )
        val tricks = buildList {
            var index = 0
            var declaringRemaining = declaringTrickPoints
            while (declaringRemaining > 0) {
                val chunk = minOf(declaringRemaining, 35)
                add(
                    ShelemTrick(
                        index = index++,
                        leaderSeat = 0,
                        participantSeats = listOf(0, 1, 2, 3),
                        winnerSeat = 0,
                        points = chunk,
                    ),
                )
                declaringRemaining -= chunk
            }
            var defendingRemaining = defendingTrickPoints
            while (defendingRemaining > 0) {
                val chunk = minOf(defendingRemaining, 35)
                add(
                    ShelemTrick(
                        index = index++,
                        leaderSeat = 1,
                        participantSeats = listOf(1, 2, 3, 0),
                        winnerSeat = 1,
                        points = chunk,
                    ),
                )
                defendingRemaining -= chunk
            }
        }
        return match.copy(
            phase = ShelemPhase.PLAYING,
            declarerSeat = 0,
            partnerSeat = 2,
            bidding = match.bidding?.copy(highestBid = bid, highestBidderSeat = 0),
            trumpSuit = ShelemSuit.HEARTS,
            discard = discard,
            completedTricks = tricks,
            teamScores = listOf(30, 25),
        )
    }
}
