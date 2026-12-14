package com.example.games.deadofwinter

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import com.example.games.deadofwinter.ui.components.DowBoardCameraMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure viewport math for the tabletop board camera (no Android framework needed). */
class DowBoardCameraMathTest {

    @Test
    fun fitContentSizeRespectsAspectAndMarginInPortrait() {
        val fit = DowBoardCameraMath.fitContentSize(400f, 800f, 5f / 7f)
        assertEquals(376f, fit.width, 0.5f)
        assertEquals(526.4f, fit.height, 0.5f)
        assertTrue(fit.width <= 400f && fit.height <= 800f)
    }

    @Test
    fun fitContentSizeRespectsAspectAndMarginInLandscape() {
        val fit = DowBoardCameraMath.fitContentSize(800f, 400f, 5f / 7f)
        assertEquals(268.57f, fit.width, 0.5f)
        assertEquals(376f, fit.height, 0.5f)
    }

    @Test
    fun fitContentSizeIsSafeOnDegenerateViewport() {
        assertEquals(0f, DowBoardCameraMath.fitContentSize(0f, 800f, 1f).width, 0f)
        assertEquals(0f, DowBoardCameraMath.fitContentSize(400f, 0f, 1f).height, 0f)
    }

    @Test
    fun panIsLockedAtFitSoTheCardNeverDrifts() {
        val clamped = DowBoardCameraMath.clampPan(
            rawPan = Offset(300f, -300f),
            scale = 1f,
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(Offset.Zero, clamped)
    }

    @Test
    fun panClampsToRenderedOverflowPlusOverscroll() {
        val clamped = DowBoardCameraMath.clampPan(
            rawPan = Offset(500f, -500f),
            scale = 2f,
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        // rendered 600x840 -> maxPanX = (600-400)/2 + 32 = 132, maxPanY = (840-800)/2 + 32 = 52
        assertEquals(132f, clamped.x, 0.01f)
        assertEquals(-52f, clamped.y, 0.01f)
    }

    @Test
    fun pinchZoomIsCappedAtMaxScale() {
        val (scale, _) = DowBoardCameraMath.applyFocalZoomAndPan(
            currentScale = 2.8f,
            currentPan = Offset.Zero,
            zoomFactor = 4f,
            panDelta = Offset.Zero,
            centroid = Offset(200f, 400f),
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(DowBoardCameraMath.MAX_SCALE, scale, 0.001f)
    }

    @Test
    fun focalZoomKeepsTheContentPointUnderTheCentroid() {
        val viewportW = 400f
        val viewportH = 800f
        val contentW = 300f
        val contentH = 420f
        val centroid = Offset(250f, 450f)
        val (scale, pan) = DowBoardCameraMath.applyFocalZoomAndPan(
            currentScale = 1f,
            currentPan = Offset.Zero,
            zoomFactor = 2f,
            panDelta = Offset.Zero,
            centroid = centroid,
            contentWidth = contentW,
            contentHeight = contentH,
            viewportWidth = viewportW,
            viewportHeight = viewportH,
        )
        // Content point that was under the centroid at fit...
        val center = Offset(viewportW / 2f, viewportH / 2f)
        val contentCenter = Offset(contentW / 2f, contentH / 2f)
        val contentPt = Offset(
            (centroid.x - center.x) + contentCenter.x,
            (centroid.y - center.y) + contentCenter.y,
        )
        // ...must project back to the same screen point after the zoom.
        val projected = Offset(
            center.x + (contentPt.x - contentCenter.x) * scale + pan.x,
            center.y + (contentPt.y - contentCenter.y) * scale + pan.y,
        )
        assertEquals(centroid.x, projected.x, 0.01f)
        assertEquals(centroid.y, projected.y, 0.01f)
    }

    @Test
    fun oneFingerPanIsIgnoredAtFitButHonoredWhileZoomed() {
        val (fitScale, fitPan) = DowBoardCameraMath.applyFocalZoomAndPan(
            currentScale = 1f,
            currentPan = Offset.Zero,
            zoomFactor = 1f,
            panDelta = Offset(60f, 60f),
            centroid = Offset(200f, 400f),
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(1f, fitScale, 0.001f)
        assertEquals(Offset.Zero, fitPan)

        val (_, zoomedPan) = DowBoardCameraMath.applyFocalZoomAndPan(
            currentScale = 2f,
            currentPan = Offset.Zero,
            zoomFactor = 1f,
            panDelta = Offset(20f, 10f),
            centroid = Offset(200f, 400f),
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(20f, zoomedPan.x, 0.01f)
        assertEquals(10f, zoomedPan.y, 0.01f)
    }

    @Test
    fun focusOnRectFramesTheRectAndCentersIt() {
        val mapW = 3230f
        val mapH = 1432f
        val fitScale = 0.25f
        val vpW = 915f
        val vpH = 412f
        val rect = Rect(1500f, 600f, 1700f, 800f)
        val cam = DowBoardCameraMath.focusOnRect(
            rect = rect,
            mapWidth = mapW,
            mapHeight = mapH,
            fitScale = fitScale,
            viewportWidth = vpW,
            viewportHeight = vpH,
            fill = 0.8f,
            maxZoom = 2.6f,
        )
        assertTrue(cam.zoom in 1f..2.6f)
        val rectCenter = Offset(1600f, 700f)
        val mapCenter = Offset(mapW / 2f, mapH / 2f)
        val projectedX = vpW / 2f + (rectCenter.x - mapCenter.x) * fitScale * cam.zoom + cam.pan.x
        val projectedY = vpH / 2f + (rectCenter.y - mapCenter.y) * fitScale * cam.zoom + cam.pan.y
        assertEquals(vpW / 2f, projectedX, 1f)
        assertEquals(vpH / 2f, projectedY, 1f)
    }

    @Test
    fun focusOnRectCapsZoomAndHandlesDegenerateRects() {
        val tiny = DowBoardCameraMath.focusOnRect(
            rect = Rect(100f, 100f, 110f, 110f),
            mapWidth = 3230f,
            mapHeight = 1432f,
            fitScale = 0.25f,
            viewportWidth = 915f,
            viewportHeight = 412f,
            maxZoom = 2.6f,
        )
        assertEquals(2.6f, tiny.zoom, 0.001f)

        val empty = DowBoardCameraMath.focusOnRect(
            rect = Rect(100f, 100f, 100f, 100f),
            mapWidth = 3230f,
            mapHeight = 1432f,
            fitScale = 0.25f,
            viewportWidth = 915f,
            viewportHeight = 412f,
        )
        assertEquals(DowBoardCameraMath.MIN_SCALE, empty.zoom, 0.001f)
        assertEquals(Offset.Zero, empty.pan)
    }

    @Test
    fun deepZoomRangeSupportsEightTimesAndStaysClamped() {
        assertTrue(DowBoardCameraMath.MAX_SCALE >= 8f)
        val (scale, _) = DowBoardCameraMath.applyFocalZoomAndPan(
            currentScale = 5f,
            currentPan = Offset.Zero,
            zoomFactor = 3f,
            panDelta = Offset.Zero,
            centroid = Offset(200f, 200f),
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(DowBoardCameraMath.MAX_SCALE, scale, 0.001f)
    }

    @Test
    fun deepZoomOnASmallZoneUsesTheAdaptiveFocusCap() {
        // A pantry-sized rect (58x68) can be framed much deeper than a whole location cell.
        val cam = DowBoardCameraMath.focusOnRect(
            rect = Rect(100f, 100f, 158f, 168f),
            mapWidth = 3230f,
            mapHeight = 1432f,
            fitScale = 0.25f,
            viewportWidth = 915f,
            viewportHeight = 412f,
            fill = 0.82f,
            maxZoom = 7.5f,
        )
        assertTrue("expected deep zoom, got ${cam.zoom}", cam.zoom > 3.5f)
        assertTrue(cam.zoom <= 7.5f)
    }

    @Test
    fun panToAnchorRecentersAndClampsAtFit() {
        val pan = DowBoardCameraMath.panToAnchor(
            anchor = Offset(350f, 200f),
            currentScale = 2.2f,
            currentPan = Offset(40f, -30f),
            targetScale = 1f,
            contentWidth = 300f,
            contentHeight = 420f,
            viewportWidth = 400f,
            viewportHeight = 800f,
        )
        assertEquals(Offset.Zero, pan)
    }
}