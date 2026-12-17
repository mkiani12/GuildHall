package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Live screen-space bounds of the interactive dossier zones (photo, hazard band, search well,
 * standee sockets). Zones report their [LayoutCoordinates] once per layout; [zoneAt] resolves
 * `boundsInRoot()` at tap time so the hit-test stays correct while the camera layer is scaled
 * or panned by `graphicsLayer`.
 */
class DowDossierZoneBounds {
    val coordinates = mutableMapOf<String, LayoutCoordinates>()

    fun report(key: String, coords: LayoutCoordinates) {
        coordinates[key] = coords
    }

    /** Small targets (standees, empty sockets) win over the large photo band behind them. */
    fun zoneAt(rootPoint: Offset): String? {
        val ordered = coordinates.entries.sortedBy { (key, _) ->
            if (key.startsWith("standee:") || key.startsWith("socket:")) 0 else 1
        }
        for ((key, coords) in ordered) {
            if (coords.isAttached && coords.boundsInRoot().contains(rootPoint)) return key
        }
        return null
    }
}

/**
 * Camera gestures for the tabletop board, observed in the [PointerEventPass.Initial] pass so
 * pinch/pan/double-tap work even when they start on top of the card's interactive zones
 * (child clickables consume the down event in the Main pass, which would starve a standard
 * `detectTransformGestures`). Nothing is consumed here, so zone taps still resolve normally.
 *
 * Single taps are dispatched after the double-tap timeout so a double-tap zoom never fires a
 * zone action first; [onDoubleTap] fires immediately on the second tap.
 */
suspend fun PointerInputScope.detectBoardCameraGestures(
    onTransform: (centroid: Offset, panDelta: Offset, zoomFactor: Float) -> Unit,
    onTap: (Offset) -> Unit,
    onDoubleTap: (Offset) -> Unit,
) {
    val doubleTapTimeout = viewConfiguration.doubleTapTimeoutMillis
    val longPressTimeout = viewConfiguration.longPressTimeoutMillis
    val touchSlop = viewConfiguration.touchSlop
    val doubleTapSlop = touchSlop * 2f
    var lastTapUptime = 0L
    var lastTapPosition = Offset.Zero
    var pendingTap: Job? = null

    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            val primaryId = down.id
            val downUptime = down.uptimeMillis
            var lastCentroid = down.position
            var lastSpan = 0f
            var lastCount = 1
            var totalMovement = 0f
            var gestureMoved = false
            var multiTouch = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val pressed = event.changes.filter { it.pressed }
                if (pressed.isEmpty()) {
                    val up = event.changes.firstOrNull { it.id == primaryId } ?: event.changes.first()
                    // Let child clickables (location medallions, survivor standees, gates) handle
                    // the up event in the Main pass first. If a child consumed the tap, it was a
                    // real control press, not an empty-snow tap on the map background.
                    val mainPassUp = awaitPointerEvent(PointerEventPass.Main)
                    val childConsumedTap = mainPassUp.changes.any { it.isConsumed }
                    val duration = up.uptimeMillis - downUptime
                    if (!childConsumedTap && !gestureMoved && !multiTouch && duration < longPressTimeout) {
                        val pos = up.position
                        val now = up.uptimeMillis
                        val isDouble = now - lastTapUptime <= doubleTapTimeout &&
                            (pos - lastTapPosition).getDistance() <= doubleTapSlop * 2f
                        if (isDouble) {
                            pendingTap?.cancel()
                            pendingTap = null
                            lastTapUptime = 0L
                            onDoubleTap(pos)
                        } else {
                            lastTapUptime = now
                            lastTapPosition = pos
                            pendingTap?.cancel()
                            pendingTap = launch {
                                delay(doubleTapTimeout)
                                onTap(pos)
                            }
                        }
                    }
                    break
                }
                if (pressed.size >= 2) multiTouch = true
                val centroid = pressed.map { it.position }.reduce { a, b -> a + b } / pressed.size.toFloat()
                val span = if (pressed.size >= 2) {
                    (pressed[0].position - pressed[1].position).getDistance()
                } else {
                    0f
                }
                if (pressed.size != lastCount) {
                    // A finger joined or left: re-anchor without applying a phantom pan/zoom jump.
                    lastCentroid = centroid
                    lastSpan = span
                    lastCount = pressed.size
                    continue
                }
                val panDelta = centroid - lastCentroid
                val zoomFactor = if (lastSpan > 1f && span > 1f) span / lastSpan else 1f
                totalMovement += panDelta.getDistance()
                if (totalMovement > touchSlop || abs(zoomFactor - 1f) > 0.002f) gestureMoved = true
                if (gestureMoved) {
                    pendingTap?.cancel()
                    pendingTap = null
                    onTransform(centroid, panDelta, zoomFactor)
                }
                lastCentroid = centroid
                lastSpan = span
            }
        }
    }
}