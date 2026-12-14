package com.example.games.deadofwinter.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import kotlin.math.max
import kotlin.math.min

/**
 * Pure, testable pan/zoom math for the Dead of Winter tabletop board camera.
 *
 * Scale 1.0 means the dossier card is fitted to the viewport (its fit size is computed by
 * [fitContentSize]); zooming only ever magnifies, so card text can never shrink below its
 * fitted, readable size. Modeled on `RiskMapViewportMath`, but the content is a single
 * centered card instead of a world atlas.
 */
object DowBoardCameraMath {
    const val MIN_SCALE = 1f
    /**
     * Deep inspection range. The whole board is procedural vector art, so every scale step
     * re-renders paths and text at the new size — zooming never interpolates a bitmap.
     */
    const val MAX_SCALE = 8f

    /** Extra overscroll allowance (in viewport px) so a zoomed card can reach the edges. */
    private const val OVERSCROLL_PX = 32f

    /**
     * Largest content rect of aspect [contentAspect] (width / height) that fits inside the
     * viewport with a 6% table margin on every side.
     */
    fun fitContentSize(
        viewportWidth: Float,
        viewportHeight: Float,
        contentAspect: Float,
    ): Size {
        if (viewportWidth <= 0f || viewportHeight <= 0f || contentAspect <= 0f) return Size.Zero
        val usableW = viewportWidth * 0.94f
        val usableH = viewportHeight * 0.94f
        val w = min(usableW, usableH * contentAspect)
        return Size(width = w, height = w / contentAspect)
    }

    /**
     * Keeps the zoomed card from being dragged fully off the table. At fit (scale 1) the card
     * is locked to the center so it can never drift away from the player.
     */
    fun clampPan(
        rawPan: Offset,
        scale: Float,
        contentWidth: Float,
        contentHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        if (viewportWidth <= 0f || viewportHeight <= 0f) return Offset.Zero
        if (scale <= MIN_SCALE + 0.001f) return Offset.Zero
        val renderedW = contentWidth * scale
        val renderedH = contentHeight * scale
        val maxPanX = max(0f, (renderedW - viewportWidth) * 0.5f) + OVERSCROLL_PX
        val maxPanY = max(0f, (renderedH - viewportHeight) * 0.5f) + OVERSCROLL_PX
        return Offset(
            x = rawPan.x.coerceIn(-maxPanX, maxPanX),
            y = rawPan.y.coerceIn(-maxPanY, maxPanY),
        )
    }

    /**
     * Focal-point pinch zoom + drag pan: the content point under [centroid] stays anchored
     * beneath the fingers while zooming. One-finger pan is only honored while zoomed in.
     */
    fun applyFocalZoomAndPan(
        currentScale: Float,
        currentPan: Offset,
        zoomFactor: Float,
        panDelta: Offset,
        centroid: Offset,
        contentWidth: Float,
        contentHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Pair<Float, Offset> {
        val nextScale = (currentScale * zoomFactor).coerceIn(MIN_SCALE, MAX_SCALE)
        val effectiveZoom = if (currentScale > 0f) nextScale / currentScale else 1f
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val focusFromCenter = Offset(centroid.x - cx, centroid.y - cy)
        val scaledPan = (currentPan - focusFromCenter) * effectiveZoom + focusFromCenter
        val drag = if (nextScale > MIN_SCALE + 0.001f) panDelta else Offset.Zero
        val clamped = clampPan(
            rawPan = scaledPan + drag,
            scale = nextScale,
            contentWidth = contentWidth,
            contentHeight = contentHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
        )
        return nextScale to clamped
    }

    data class FocusCamera(val zoom: Float, val pan: Offset)

    /**
     * Camera that frames a logical map rect (in map units, not pixels) with a fill factor.
     * Used by the action-focus director: a location cell or a colony instrument zooms in just
     * enough to be read, never past [maxZoom], and the rect center lands on the viewport center.
     *
     * [fitScale] is the camera scale that fits the whole map; the math converts the rect to
     * post-fit pixels so it composes with [clampPan].
     */
    fun focusOnRect(
        rect: Rect,
        mapWidth: Float,
        mapHeight: Float,
        fitScale: Float,
        viewportWidth: Float,
        viewportHeight: Float,
        fill: Float = 0.86f,
        maxZoom: Float = 3.2f,
    ): FocusCamera {
        if (rect.width <= 0f || rect.height <= 0f || fitScale <= 0f) {
            return FocusCamera(MIN_SCALE, Offset.Zero)
        }
        val renderedW = rect.width * fitScale
        val renderedH = rect.height * fitScale
        val fitZoom = fill * min(viewportWidth / renderedW, viewportHeight / renderedH)
        val zoom = fitZoom.coerceIn(MIN_SCALE, min(maxZoom, MAX_SCALE))
        val contentCenter = Offset(mapWidth / 2f, mapHeight / 2f)
        val rectCenter = Offset(rect.left + rect.width / 2f, rect.top + rect.height / 2f)
        val pan = Offset(
            x = -(rectCenter.x - contentCenter.x) * fitScale * zoom,
            y = -(rectCenter.y - contentCenter.y) * fitScale * zoom,
        )
        return FocusCamera(
            zoom = zoom,
            pan = clampPan(
                rawPan = pan,
                scale = zoom,
                contentWidth = mapWidth * fitScale,
                contentHeight = mapHeight * fitScale,
                viewportWidth = viewportWidth,
                viewportHeight = viewportHeight,
            ),
        )
    }

    /**
     * Pan offset that brings the content point under [anchor] back to the viewport center at
     * [targetScale] — used by double-tap zoom so the tapped spot stays under the finger.
     */
    fun panToAnchor(
        anchor: Offset,
        currentScale: Float,
        currentPan: Offset,
        targetScale: Float,
        contentWidth: Float,
        contentHeight: Float,
        viewportWidth: Float,
        viewportHeight: Float,
    ): Offset {
        val cx = viewportWidth / 2f
        val cy = viewportHeight / 2f
        val focusFromCenter = Offset(anchor.x - cx, anchor.y - cy)
        val effectiveZoom = if (currentScale > 0f) targetScale / currentScale else 1f
        val desired = (currentPan - focusFromCenter) * effectiveZoom + focusFromCenter
        return clampPan(desired, targetScale, contentWidth, contentHeight, viewportWidth, viewportHeight)
    }
}