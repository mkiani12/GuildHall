package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.model.DowDiceRoll
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowExposureRollEvent
import com.example.games.deadofwinter.ui.components.DowExposureRollOverlay
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h412dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DowExposureRollAnimationTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private fun exposureEvent(id: Long, face: String) = DowExposureRollEvent(
        id = id,
        roll = DowDiceRoll(
            label = "Exposure d12",
            values = listOf(1),
            face = face,
            dieKind = "EXPOSURE_STANDARD",
            sides = 12,
        ),
        contextEn = "Move · Alexis · Grocery Store",
        contextFa = "حرکت · الکسیس · فروشگاه",
    )

    private fun capture(name: String) {
        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "$name.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_EXPOSURE[$name] screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
    }

    @Test
    fun frostbiteRollPlaysTwoSecondCinematicAndFiresOnce() {
        var finished = 0
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowExposureRollOverlay(
                    event = exposureEvent(41L, "frostbite"),
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = true,
                    onFinished = { finished++ },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        // Mid-tumble (~400 ms): full-screen scrim and 3D die are visible.
        composeTestRule.mainClock.advanceTimeBy(400L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_context", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Move · Alexis · Grocery Store", substring = true).assertExists()
        assertEquals(0, finished)
        capture("dow_exposure_roll_mid")

        // Landing impact (~1300 ms): brass impact rings, flash, shake, and squash without plaque.
        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertIsDisplayed()
        assertEquals(0, finished)
        capture("dow_exposure_roll_impact")

        // Outcome hold (~1650 ms): die face and bilingual outcome plaque are revealed.
        composeTestRule.mainClock.advanceTimeBy(350L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Frostbite (+1)", substring = true).assertExists()
        assertEquals(0, finished)
        capture("dow_exposure_roll_outcome")

        // Still inside the 2000 ms cinematic at ~1900 ms.
        composeTestRule.mainClock.advanceTimeBy(250L)
        assertEquals(0, finished)

        // Past 2000 ms: callback fires exactly once.
        composeTestRule.mainClock.advanceTimeBy(150L)
        assertEquals(1, finished)
        composeTestRule.mainClock.advanceTimeBy(400L)
        assertEquals(1, finished)
    }

    @Test
    fun capturesTumbleKeyframesForVisualReview() {
        composeTestRule.mainClock.autoAdvance = false
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowExposureRollOverlay(
                    event = exposureEvent(77L, "frostbite"),
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = true,
                    onFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        var elapsed = 0L
        listOf(180L, 620L, 1020L, 1240L, 1310L, 1540L, 1760L).forEachIndexed { index, step ->
            composeTestRule.mainClock.advanceTimeBy(step - elapsed)
            elapsed = step
            composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertExists()
            capture("dow_exposure_roll_tumble_${index + 1}")
        }
    }

    @Test
    fun animationsDisabledShowsStaticLandedOutcomeAndFinishesAfterReducedHold() {
        var finished = 0
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = false) {
                DowExposureRollOverlay(
                    event = exposureEvent(7L, "BITTEN"),
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = false,
                    onFinished = { finished++ },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(300L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("BITTEN! Instant Death", substring = true).assertExists()
        assertEquals(0, finished)

        // Static hold is 900 ms; no tumble/impact/reveal choreography runs.
        composeTestRule.mainClock.advanceTimeBy(700L)
        assertEquals(1, finished)
        composeTestRule.mainClock.advanceTimeBy(600L)
        assertEquals(1, finished)
    }

    @Test
    fun allOutcomeGlyphsRenderOnLandedDie() {
        var current by mutableStateOf(exposureEvent(1L, "BITTEN"))
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowExposureRollOverlay(
                    event = current,
                    strings = DowStrings(isPersian = false),
                    animationsEnabled = false,
                    onFinished = {},
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        fun show(id: Long, face: String, expectedText: String, shot: String) {
            current = exposureEvent(id, face)
            androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
            composeTestRule.mainClock.advanceTimeBy(50L)
            composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
            composeTestRule.onNodeWithText(expectedText, substring = true).assertExists()
            capture(shot)
        }

        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
        capture("dow_exposure_roll_bitten")
        show(2L, "WOUND", "Wound (+1)", "dow_exposure_roll_wound")
        show(3L, "BLANK", "Clear — Safe", "dow_exposure_roll_blank")
    }

    @Test
    fun persianLabelAndNewEventIdReplayOncePerId() {
        val finishedIds = mutableListOf<Long>()
        var current by mutableStateOf(exposureEvent(1L, "WOUND"))
        composeTestRule.mainClock.autoAdvance = false

        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                DowExposureRollOverlay(
                    event = current,
                    strings = DowStrings(isPersian = true),
                    animationsEnabled = true,
                    onFinished = { finishedIds += current.id },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertIsDisplayed()

        composeTestRule.mainClock.advanceTimeBy(2300L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("زخم (+۱)", substring = true).assertExists()
        assertEquals(listOf(1L), finishedIds)

        // A new event id replays the cinematic and fires once for the new id.
        current = exposureEvent(2L, "BLANK")
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        // Advance one frame so the new event's LaunchedEffect starts on the test clock.
        composeTestRule.mainClock.advanceTimeBy(50L)
        composeTestRule.mainClock.advanceTimeBy(900L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_die", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.mainClock.advanceTimeBy(2300L)
        composeTestRule.onNodeWithTag("dow_exposure_roll_outcome", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("سالم — بی‌خطر", substring = true).assertExists()
        assertEquals(listOf(1L, 2L), finishedIds)

        composeTestRule.mainClock.advanceTimeBy(1000L)
        assertEquals(listOf(1L, 2L), finishedIds)
    }
}
