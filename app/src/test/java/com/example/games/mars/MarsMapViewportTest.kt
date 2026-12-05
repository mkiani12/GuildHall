package com.example.games.mars

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.ui.components.TharsisMapViewportMath
import com.example.games.mars.ui.screens.MarsMatchWorkspaceScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsMapViewportTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun defaultZoomFitsFullGlobeAndAll61HexesInAllViewports() {
        val surfaceHexes = TharsisAtlas.createInitialHexes().filterNot { it.isOffBoard }
        assertEquals(61, surfaceHexes.size)

        val viewports = listOf(
            400f to 260f, // portrait SPLIT
            400f to 560f, // portrait PEEK
            600f to 480f, // tablet split
        )

        for ((w, h) in viewports) {
            val minDim = minOf(w, h)
            val baseRadius = TharsisMapViewportMath.baseHexRadius(w, h, TharsisMapViewportMath.DEFAULT_ZOOM)
            val planetRadius = TharsisMapViewportMath.planetRadius(w, h, TharsisMapViewportMath.DEFAULT_ZOOM)
            val origin = Offset(w * 0.5f, h * 0.5f)

            assertTrue(
                "Full Mars globe diameter (${planetRadius * 2f}) must fit within minDim ($minDim) for ${w}x$h",
                planetRadius * 2f <= minDim + 0.5f,
            )

            for (hex in surfaceHexes) {
                val center = TharsisMapViewportMath.hexCenter(hex, baseRadius, origin)
                assertTrue(
                    "Hex ${hex.id} left edge overflows ${w}x$h at $center",
                    center.x - baseRadius * 0.96f >= 0f,
                )
                assertTrue(
                    "Hex ${hex.id} right edge overflows ${w}x$h at $center",
                    center.x + baseRadius * 0.96f <= w,
                )
                assertTrue(
                    "Hex ${hex.id} top edge overflows ${w}x$h at $center",
                    center.y - baseRadius * 0.96f >= 0f,
                )
                assertTrue(
                    "Hex ${hex.id} bottom edge overflows ${w}x$h at $center",
                    center.y + baseRadius * 0.96f <= h,
                )
            }
        }
    }

    @Test
    fun focalZoomAndPanKeepsCentroidAnchoredAndClampsWithinBounds() {
        val w = 400f
        val h = 260f
        val centroid = Offset(240f, 150f)
        val startPan = Offset(8f, -6f)
        val startZoom = 1.35f

        val (zoomed, panned) = TharsisMapViewportMath.applyFocalZoomAndPan(
            currentZoom = startZoom,
            currentPan = startPan,
            zoomChange = 1.4f,
            panChange = Offset.Zero,
            centroid = centroid,
            viewportWidth = w,
            viewportHeight = h,
        )

        // Compare point under centroid in normalized (radius=1) coords before and after focal zoom
        val oldScale = startZoom / TharsisMapViewportMath.BASE_RADIUS_DIVISOR
        val newScale = zoomed / TharsisMapViewportMath.BASE_RADIUS_DIVISOR
        val cx = w * 0.5f
        val cy = h * 0.5f
        val oldBoardPt = Offset((centroid.x - cx - startPan.x) / oldScale, (centroid.y - cy - startPan.y) / oldScale)
        val newScreenAtOldPt = Offset(cx + panned.x + oldBoardPt.x * newScale, cy + panned.y + oldBoardPt.y * newScale)
        assertEquals(centroid.x, newScreenAtOldPt.x, 0.5f)
        assertEquals(centroid.y, newScreenAtOldPt.y, 0.5f)

        // Extreme zoom/pan must clamp strictly within MIN_ZOOM..MAX_ZOOM and clampPan bounds
        val (clampedMaxZoom, clampedMaxPan) = TharsisMapViewportMath.applyFocalZoomAndPan(
            currentZoom = zoomed,
            currentPan = panned,
            zoomChange = 10f,
            panChange = Offset(5000f, -5000f),
            centroid = Offset.Zero,
            viewportWidth = w,
            viewportHeight = h,
        )
        assertEquals(TharsisMapViewportMath.MAX_ZOOM, clampedMaxZoom, 0.001f)
        val expectedBounds = TharsisMapViewportMath.clampPan(Offset(5000f, -5000f), clampedMaxZoom, w, h)
        assertEquals(expectedBounds.x, clampedMaxPan.x, 0.01f)
        assertEquals(expectedBounds.y, clampedMaxPan.y, 0.01f)

        val (clampedMinZoom, _) = TharsisMapViewportMath.applyFocalZoomAndPan(
            currentZoom = TharsisMapViewportMath.DEFAULT_ZOOM,
            currentPan = Offset.Zero,
            zoomChange = 0.1f,
            panChange = Offset.Zero,
            centroid = Offset(cx, cy),
            viewportWidth = w,
            viewportHeight = h,
        )
        assertEquals(TharsisMapViewportMath.MIN_ZOOM, clampedMinZoom, 0.001f)
    }

    @Test
    fun shrinkingViewportHeightReclampsExtremePanOffsets() {
        val peekPanLimit = TharsisMapViewportMath.clampPan(
            pan = Offset(0f, 1000f),
            zoom = 1.6f,
            viewportWidth = 400f,
            viewportHeight = 560f,
        )
        val splitPanLimit = TharsisMapViewportMath.clampPan(
            pan = peekPanLimit,
            zoom = 1.6f,
            viewportWidth = 400f,
            viewportHeight = 260f,
        )
        assertTrue(
            "Shrinking from PEEK (560px) to SPLIT (260px) must re-clamp excessive vertical pan (${peekPanLimit.y} -> ${splitPanLimit.y})",
            splitPanLimit.y < peekPanLimit.y,
        )
    }

    @Test
    fun exploringMapInWorkspaceNeverOverlapsHudOrCommandDeck() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = MarsSessionViewModel(app)
        viewModel.setSoloMode(true)
        viewModel.startLocalMatch()

        val initialState = viewModel.uiState.value.matchState!!
        val player = initialState.players.first()
        viewModel.dispatchAction(
            MarsPlayerAction(
                kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                playerId = player.id,
                corporationId = MarsCorpCatalog.BEGINNER,
                cardIds = emptyList(),
            ),
        )
        assertEquals(MarsPhase.MARS_ACTION, viewModel.uiState.value.matchState?.phase)

        composeTestRule.setContent {
            val uiState by viewModel.uiState.collectAsState()
            GuildHallTheme(darkTheme = true) {
                MarsMatchWorkspaceScreen(
                    uiState = uiState,
                    viewModel = viewModel,
                    onExitToHub = {},
                )
            }
        }
        composeTestRule.waitForIdle()

        val hudBoundsBefore = composeTestRule.onNodeWithTag("mars_telemetry_hud").fetchSemanticsNode().boundsInRoot
        val boardBoundsBefore = composeTestRule.onNodeWithTag("mars_tharsis_board").fetchSemanticsNode().boundsInRoot
        val deckBoundsBefore = composeTestRule.onNodeWithTag("mars_command_deck_panel").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "Board top (${boardBoundsBefore.top}) must not overlap HUD bottom (${hudBoundsBefore.bottom})",
            boardBoundsBefore.top >= hudBoundsBefore.bottom - 1f,
        )
        assertTrue(
            "Board bottom (${boardBoundsBefore.bottom}) must not overlap Deck top (${deckBoundsBefore.top})",
            boardBoundsBefore.bottom <= deckBoundsBefore.top + 1f,
        )

        // Zoom in twice and aggressively explore in all four directions
        composeTestRule.onNodeWithTag("mars_map_zoom_in").performClick()
        composeTestRule.onNodeWithTag("mars_map_zoom_in").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("mars_tharsis_board").performTouchInput { swipeDown() }
        composeTestRule.onNodeWithTag("mars_tharsis_board").performTouchInput { swipeUp() }
        composeTestRule.onNodeWithTag("mars_tharsis_board").performTouchInput { swipeRight() }
        composeTestRule.onNodeWithTag("mars_tharsis_board").performTouchInput { swipeLeft() }
        composeTestRule.waitForIdle()

        val hudBoundsAfter = composeTestRule.onNodeWithTag("mars_telemetry_hud").fetchSemanticsNode().boundsInRoot
        val boardBoundsAfter = composeTestRule.onNodeWithTag("mars_tharsis_board").fetchSemanticsNode().boundsInRoot
        val deckBoundsAfter = composeTestRule.onNodeWithTag("mars_command_deck_panel").fetchSemanticsNode().boundsInRoot

        assertTrue(
            "After zooming & panning, board top (${boardBoundsAfter.top}) must remain below HUD bottom (${hudBoundsAfter.bottom})",
            boardBoundsAfter.top >= hudBoundsAfter.bottom - 1f,
        )
        assertTrue(
            "After zooming & panning, board bottom (${boardBoundsAfter.bottom}) must remain above Deck top (${deckBoundsAfter.top})",
            boardBoundsAfter.bottom <= deckBoundsAfter.top + 1f,
        )

        // HUD buttons & Map overlay controls remain unobstructed and functional
        composeTestRule.onNodeWithTag("mars_hud_deck_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_turn_phase_tracker").assertIsDisplayed()
        composeTestRule.onNodeWithTag("mars_map_legend_btn").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("THARSIS BOARD KEY", substring = true).assertIsDisplayed()

        composeTestRule.onNodeWithTag("mars_map_zoom_out").performClick()
        composeTestRule.onNodeWithTag("mars_map_recenter").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_map_recenter").assertIsDisplayed()
    }
}
