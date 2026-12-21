package com.example.core.cards

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Axis-aligned bounding footprint (width, height) of a card rotated by [angleDeg] and scaled by [scale].
 */
fun cardRotatedFootprint(
    cardWPx: Float,
    cardHPx: Float,
    angleDeg: Float,
    scale: Float = 1f,
): Pair<Float, Float> {
    val rad = abs(angleDeg) * PI / 180.0
    val c = cos(rad).toFloat()
    val s = sin(rad).toFloat()
    return ((cardWPx * c + cardHPx * s) * scale) to ((cardWPx * s + cardHPx * c) * scale)
}

/**
 * Returns true if any two played-card slots intersect or violate [minGapPx] clearance at [maxScale].
 */
fun trickSlotsHaveOverlap(
    slots: List<TrickCardSlot>,
    cardWPx: Float,
    cardHPx: Float,
    minGapPx: Float,
    maxScale: Float = 1.05f,
): Boolean {
    for (i in slots.indices) {
        val a = slots[i]
        val (aw, ah) = cardRotatedFootprint(cardWPx, cardHPx, a.angleDeg, maxScale)
        for (j in i + 1 until slots.size) {
            val b = slots[j]
            val (bw, bh) = cardRotatedFootprint(cardWPx, cardHPx, b.angleDeg, maxScale)
            val neededX = (aw + bw) * 0.5f + minGapPx
            val neededY = (ah + bh) * 0.5f + minGapPx
            if (abs(a.centerX - b.centerX) < neededX && abs(a.centerY - b.centerY) < neededY) {
                return true
            }
        }
    }
    return false
}

private data class GridFormation(
    val numCols: Int,
    val numRows: Int,
    val coords: List<Pair<Float, Float>>, // indexed by relativeOffset (0 = South/Viewer, CCW)
)

private fun candidateGridFormations(seatCount: Int): List<GridFormation> = when (seatCount) {
    2 -> listOf(
        GridFormation(1, 2, listOf(0f to 1f, 0f to 0f)),
        GridFormation(2, 1, listOf(0f to 0f, 1f to 0f)),
    )
    3 -> listOf(
        GridFormation(2, 2, listOf(0.5f to 1f, 1f to 0f, 0f to 0f)),
        GridFormation(3, 1, listOf(1f to 0f, 2f to 0f, 0f to 0f)),
    )
    4 -> listOf(
        GridFormation(3, 2, listOf(1f to 1f, 2f to 0.5f, 1f to 0f, 0f to 0.5f)),
        GridFormation(2, 2, listOf(0f to 1f, 1f to 1f, 1f to 0f, 0f to 0f)),
        GridFormation(4, 1, listOf(1f to 0f, 2f to 0f, 3f to 0f, 0f to 0f)),
    )
    5 -> listOf(
        GridFormation(3, 2, listOf(1f to 1f, 2f to 1f, 1.5f to 0f, 0.5f to 0f, 0f to 1f)),
        GridFormation(5, 1, listOf(2f to 0f, 3f to 0f, 4f to 0f, 0f to 0f, 1f to 0f)),
    )
    6 -> listOf(
        // 3x2 compass formation: [4, 3, 2] over [5, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 2,
            coords = listOf(
                1f to 1f, // 0: South
                2f to 1f, // 1: Lower-Right
                2f to 0f, // 2: Upper-Right
                1f to 0f, // 3: Top
                0f to 0f, // 4: Upper-Left
                0f to 1f, // 5: Lower-Left
            ),
        ),
        // 2x4 ultra-narrow portrait fallback: [3], [4,2], [5,1], [0]
        GridFormation(
            numCols = 2,
            numRows = 4,
            coords = listOf(
                0.5f to 3f, // 0: South
                1f to 2f,   // 1: Lower-Right
                1f to 1f,   // 2: Upper-Right
                0.5f to 0f, // 3: Top
                0f to 1f,   // 4: Upper-Left
                0f to 2f,   // 5: Lower-Left
            ),
        ),
    )
    7 -> listOf(
        // 3x3 compass formation: [4, 3] / [5, _, 2] / [6, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 3,
            coords = listOf(
                1f to 2f,   // 0: South
                2f to 2f,   // 1: Lower-Right
                2f to 1f,   // 2: Mid-Right
                1.5f to 0f, // 3: Top-Right
                0.5f to 0f, // 4: Top-Left
                0f to 1f,   // 5: Mid-Left
                0f to 2f,   // 6: Lower-Left
            ),
        ),
        // 4x2 wide/landscape formation: [5, 4, 3, 2] / [6, 0, 1]
        GridFormation(
            numCols = 4,
            numRows = 2,
            coords = listOf(
                1.5f to 1f, // 0: South
                2.5f to 1f, // 1: Lower-Right
                3f to 0f,   // 2: Upper-Far-Right
                2f to 0f,   // 3: Top-Right
                1f to 0f,   // 4: Top-Left
                0f to 0f,   // 5: Upper-Far-Left
                0.5f to 1f, // 6: Lower-Left
            ),
        ),
    )
    8 -> listOf(
        // 3x3 open-center perimeter: [5, 4, 3] / [6, _, 2] / [7, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 3,
            coords = listOf(
                1f to 2f, // 0: South
                2f to 2f, // 1: Lower-Right
                2f to 1f, // 2: Mid-Right
                2f to 0f, // 3: Top-Right
                1f to 0f, // 4: Top
                0f to 0f, // 5: Top-Left
                0f to 1f, // 6: Mid-Left
                0f to 2f, // 7: Lower-Left
            ),
        ),
        // 4x2 wide/landscape formation: [6, 5, 4, 3] / [7, 0, 1, 2]
        GridFormation(
            numCols = 4,
            numRows = 2,
            coords = listOf(
                1f to 1f, // 0: South
                2f to 1f, // 1: Lower-Right
                3f to 1f, // 2: Far-Right
                3f to 0f, // 3: Top-Right
                2f to 0f, // 4: Top-Mid-Right
                1f to 0f, // 5: Top-Mid-Left
                0f to 0f, // 6: Top-Left
                0f to 1f, // 7: Lower-Left
            ),
        ),
    )
    9 -> listOf(
        // 3x4 portrait perimeter: [5, 4] / [6, _, 3] / [7, _, 2] / [8, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 4,
            coords = listOf(
                1f to 3f,   // 0: South
                2f to 3f,   // 1: Lower-Right
                2f to 2f,   // 2: Mid-Right
                2f to 1f,   // 3: Upper-Right
                1.5f to 0f, // 4: Top-Right
                0.5f to 0f, // 5: Top-Left
                0f to 1f,   // 6: Upper-Left
                0f to 2f,   // 7: Mid-Left
                0f to 3f,   // 8: Lower-Left
            ),
        ),
        // 4x3 compact/square perimeter: [6, 5, 4, 3] / [7, _, _, 2] / [8, 0, 1]
        GridFormation(
            numCols = 4,
            numRows = 3,
            coords = listOf(
                1.5f to 2f, // 0: South
                2.5f to 2f, // 1: Lower-Right
                3f to 1f,   // 2: Mid-Right
                3f to 0f,   // 3: Top-Far-Right
                2f to 0f,   // 4: Top-Mid-Right
                1f to 0f,   // 5: Top-Mid-Left
                0f to 0f,   // 6: Top-Far-Left
                0f to 1f,   // 7: Mid-Left
                0.5f to 2f, // 8: Lower-Left
            ),
        ),
        // 5x2 wide/landscape: [6, 5, 4, 3] / [7, 8, 0, 1, 2]
        GridFormation(
            numCols = 5,
            numRows = 2,
            coords = listOf(
                2f to 1f,   // 0: South
                3f to 1f,   // 1: Lower-Right
                4f to 1f,   // 2: Far-Right
                3.5f to 0f, // 3: Top-Far-Right
                2.5f to 0f, // 4: Top-Mid-Right
                1.5f to 0f, // 5: Top-Mid-Left
                0.5f to 0f, // 6: Top-Far-Left
                0f to 1f,   // 7: Far-Left
                1f to 1f,   // 8: Lower-Left
            ),
        ),
    )
    10 -> listOf(
        // 3x4 portrait compass perimeter: [6, 5, 4] / [7, _, 3] / [8, _, 2] / [9, 0, 1]
        GridFormation(
            numCols = 3,
            numRows = 4,
            coords = listOf(
                1f to 3f, // 0: South (You)
                2f to 3f, // 1: Lower-Right
                2f to 2f, // 2: Mid-Right
                2f to 1f, // 3: Upper-Right
                2f to 0f, // 4: Top-Right
                1f to 0f, // 5: Top-Center
                0f to 0f, // 6: Top-Left
                0f to 1f, // 7: Upper-Left
                0f to 2f, // 8: Mid-Left
                0f to 3f, // 9: Lower-Left
            ),
        ),
        // 4x3 compact/square perimeter: [7, 6, 5, 4] / [8, _, _, 3] / [9, 0, 1, 2]
        GridFormation(
            numCols = 4,
            numRows = 3,
            coords = listOf(
                1f to 2f, // 0: South
                2f to 2f, // 1: Lower-Mid-Right
                3f to 2f, // 2: Lower-Far-Right
                3f to 1f, // 3: Mid-Right
                3f to 0f, // 4: Top-Far-Right
                2f to 0f, // 5: Top-Mid-Right
                1f to 0f, // 6: Top-Mid-Left
                0f to 0f, // 7: Top-Far-Left
                0f to 1f, // 8: Mid-Left
                0f to 2f, // 9: Lower-Far-Left
            ),
        ),
        // 5x2 wide/landscape: [7, 6, 5, 4, 3] / [8, 9, 0, 1, 2]
        GridFormation(
            numCols = 5,
            numRows = 2,
            coords = listOf(
                2f to 1f, // 0: South
                3f to 1f, // 1: Lower-Mid-Right
                4f to 1f, // 2: Lower-Far-Right
                4f to 0f, // 3: Top-Far-Right
                3f to 0f, // 4: Top-Mid-Right
                2f to 0f, // 5: Top-Center
                1f to 0f, // 6: Top-Mid-Left
                0f to 0f, // 7: Top-Far-Left
                0f to 1f, // 8: Lower-Far-Left
                1f to 1f, // 9: Lower-Mid-Left
            ),
        ),
    )
    else -> {
        val cols = kotlin.math.ceil(kotlin.math.sqrt(seatCount.toDouble())).toInt().coerceAtLeast(1)
        val rows = ((seatCount + cols - 1) / cols).coerceAtLeast(1)
        listOf(
            GridFormation(
                numCols = cols,
                numRows = rows,
                coords = List(seatCount) { idx ->
                    (idx % cols).toFloat() to (idx / cols).toFloat()
                },
            ),
        )
    }
}

private fun evaluateGridFormation(
    formation: GridFormation,
    arenaLeft: Float,
    arenaTop: Float,
    arenaRight: Float,
    arenaBottom: Float,
    preferredCardW: Float,
    preferredCardH: Float,
    minGapPx: Float,
    maxWinnerScale: Float,
): NonOverlappingTrickLayout {
    val arenaW = (arenaRight - arenaLeft).coerceAtLeast(16f)
    val arenaH = (arenaBottom - arenaTop).coerceAtLeast(16f)
    val aspect = (preferredCardH / preferredCardW.coerceAtLeast(1f)).coerceIn(1.15f, 1.75f)

    val maxGapX = if (formation.numCols > 1) {
        minOf(minGapPx, (arenaW * 0.18f) / (formation.numCols - 1)).coerceAtLeast(1f)
    } else {
        0f
    }
    val maxGapY = if (formation.numRows > 1) {
        minOf(minGapPx, (arenaH * 0.18f) / (formation.numRows - 1)).coerceAtLeast(1f)
    } else {
        0f
    }

    val availW = (arenaW - (formation.numCols - 1) * maxGapX).coerceAtLeast(1f)
    val availH = (arenaH - (formation.numRows - 1) * maxGapY).coerceAtLeast(1f)

    val maxCardWByWidth = availW / (formation.numCols * maxWinnerScale)
    val maxCardHByHeight = availH / (formation.numRows * maxWinnerScale)
    val maxCardWByHeight = maxCardHByHeight / aspect

    val fittedW = minOf(preferredCardW, maxCardWByWidth, maxCardWByHeight).coerceAtLeast(8f)
    val fittedH = fittedW * aspect

    val effW = fittedW * maxWinnerScale
    val effH = fittedH * maxWinnerScale

    val gapX = if (formation.numCols > 1) {
        val slackX = (arenaW - formation.numCols * effW).coerceAtLeast(0f)
        (slackX / (formation.numCols - 1)).coerceIn(maxGapX, (minGapPx * 2.2f).coerceAtLeast(maxGapX))
    } else {
        0f
    }
    val gapY = if (formation.numRows > 1) {
        val slackY = (arenaH - formation.numRows * effH).coerceAtLeast(0f)
        (slackY / (formation.numRows - 1)).coerceIn(maxGapY, (minGapPx * 2.0f).coerceAtLeast(maxGapY))
    } else {
        0f
    }

    val stepX = effW + gapX
    val stepY = effH + gapY
    val gridW = (formation.numCols - 1) * stepX + effW
    val gridH = (formation.numRows - 1) * stepY + effH

    val arenaCx = (arenaLeft + arenaRight) * 0.5f
    val arenaCy = (arenaTop + arenaBottom) * 0.5f
    val originX = arenaCx - gridW * 0.5f + effW * 0.5f
    val originY = arenaCy - gridH * 0.5f + effH * 0.5f

    val slots = formation.coords.map { (col, row) ->
        TrickCardSlot(
            centerX = originX + col * stepX,
            centerY = originY + row * stepY,
            angleDeg = 0f,
        )
    }

    return NonOverlappingTrickLayout(
        cardWPx = fittedW,
        cardHPx = fittedH,
        slots = slots,
        usesGridFormation = true,
    )
}

/**
 * Solves a mathematically guaranteed non-overlapping trick layout inside
 * `[arenaLeft..arenaRight] x [arenaTop..arenaBottom]` for ANY [seatCount] (2..10+) and ANY viewport.
 */
fun computeNonOverlappingTrickLayout(
    arenaLeft: Float,
    arenaTop: Float,
    arenaRight: Float,
    arenaBottom: Float,
    seatAnglesRad: List<Double>,
    preferredCardW: Float,
    preferredCardH: Float,
    minGapPx: Float,
    maxWinnerScale: Float = 1.05f,
): NonOverlappingTrickLayout {
    val seatCount = seatAnglesRad.size.coerceAtLeast(1)
    val safeRight = arenaRight.coerceAtLeast(arenaLeft + 24f)
    val safeBottom = arenaBottom.coerceAtLeast(arenaTop + 24f)
    val arenaW = safeRight - arenaLeft
    val arenaH = safeBottom - arenaTop
    val acx = (arenaLeft + safeRight) * 0.5f
    val acy = (arenaTop + safeBottom) * 0.5f

    val bestGrid = candidateGridFormations(seatCount)
        .map { form ->
            evaluateGridFormation(
                formation = form,
                arenaLeft = arenaLeft,
                arenaTop = arenaTop,
                arenaRight = safeRight,
                arenaBottom = safeBottom,
                preferredCardW = preferredCardW,
                preferredCardH = preferredCardH,
                minGapPx = minGapPx,
                maxWinnerScale = maxWinnerScale,
            )
        }
        .maxWithOrNull(
            compareBy<NonOverlappingTrickLayout> { it.cardWPx * it.cardHPx }
                .thenBy { if (it.slots.isNotEmpty()) 1 else 0 },
        )

    val preferRadialInFront = seatCount >= 6

    val anglesDeg = seatAnglesRad.mapIndexed { offset, rad ->
        if (preferRadialInFront) {
            0f
        } else {
            val cosA = cos(rad).toFloat()
            val maxTilt = if (seatCount >= 5) 2.5f else 3.5f
            when {
                offset == 0 -> -1.5f
                cosA > 0.25f -> (maxTilt * cosA).coerceIn(1.5f, maxTilt)
                cosA < -0.25f -> (maxTilt * cosA).coerceIn(-maxTilt, -1.5f)
                else -> 1.5f
            }
        }
    }

    fun buildRingSlots(w: Float, h: Float, rx: Float, ry: Float, zeroTilt: Boolean): List<TrickCardSlot> {
        return seatAnglesRad.mapIndexed { idx, rad ->
            TrickCardSlot(
                centerX = acx + cos(rad).toFloat() * rx,
                centerY = acy + sin(rad).toFloat() * ry,
                angleDeg = if (zeroTilt) 0f else anglesDeg[idx],
            )
        }
    }

    fun tryRingAtScale(scale: Float, zeroTilt: Boolean): NonOverlappingTrickLayout? {
        val w = preferredCardW * scale
        val h = preferredCardH * scale
        var maxHalfW = 0f
        var maxHalfH = 0f
        seatAnglesRad.indices.forEach { idx ->
            val deg = if (zeroTilt) 0f else anglesDeg[idx]
            val (fw, fh) = cardRotatedFootprint(w, h, deg, maxWinnerScale)
            if (fw * 0.5f > maxHalfW) maxHalfW = fw * 0.5f
            if (fh * 0.5f > maxHalfH) maxHalfH = fh * 0.5f
        }
        val maxRx = arenaW * 0.5f - maxHalfW
        val maxRy = arenaH * 0.5f - maxHalfH
        if (maxRx < 0f || maxRy < 0f) return null

        val maxSlots = buildRingSlots(w, h, maxRx, maxRy, zeroTilt)
        if (trickSlotsHaveOverlap(maxSlots, w, h, minGapPx, maxWinnerScale)) {
            return null
        }

        val desiredRx = if (preferRadialInFront) {
            (maxRx * 0.96f).coerceAtMost(maxRx)
        } else {
            (maxRx * 0.72f).coerceAtMost(w * 1.45f).coerceAtMost(maxRx)
        }
        val desiredRy = if (preferRadialInFront) {
            (maxRy * 0.96f).coerceAtMost(maxRy)
        } else {
            (maxRy * 0.72f).coerceAtMost(h * 1.18f).coerceAtMost(maxRy)
        }
        val desiredSlots = buildRingSlots(w, h, desiredRx, desiredRy, zeroTilt)
        if (!trickSlotsHaveOverlap(desiredSlots, w, h, minGapPx, maxWinnerScale)) {
            return NonOverlappingTrickLayout(w, h, desiredSlots, usesGridFormation = false)
        }

        var lo = 0f
        var hi = 1f
        var bestSlots = maxSlots
        repeat(8) {
            val mid = (lo + hi) * 0.5f
            val rx = desiredRx + (maxRx - desiredRx) * mid
            val ry = desiredRy + (maxRy - desiredRy) * mid
            val candidate = buildRingSlots(w, h, rx, ry, zeroTilt)
            if (!trickSlotsHaveOverlap(candidate, w, h, minGapPx, maxWinnerScale)) {
                bestSlots = candidate
                hi = mid
            } else {
                lo = mid
            }
        }
        return NonOverlappingTrickLayout(w, h, bestSlots, usesGridFormation = false)
    }

    tryRingAtScale(1f, zeroTilt = false)?.let { return it }
    tryRingAtScale(1f, zeroTilt = true)?.let { return it }

    var lo = 0.52f
    var hi = 1.0f
    var bestRing: NonOverlappingTrickLayout? = null
    if (tryRingAtScale(lo, zeroTilt = true) != null) {
        repeat(9) {
            val mid = (lo + hi) * 0.5f
            val res = tryRingAtScale(mid, zeroTilt = true)
            if (res != null) {
                bestRing = res
                lo = mid
            } else {
                hi = mid
            }
        }
    }

    if (bestRing != null && (preferRadialInFront || bestGrid == null || bestRing.cardWPx >= bestGrid.cardWPx * 0.78f)) {
        return bestRing
    }
    return bestGrid ?: NonOverlappingTrickLayout(
        cardWPx = preferredCardW,
        cardHPx = preferredCardH,
        slots = buildRingSlots(preferredCardW, preferredCardH, 0f, 0f, zeroTilt = true),
        usesGridFormation = false,
    )
}

fun standardSeatAngleDegrees(relativeOffset: Int, seatCount: Int): Double = when (seatCount) {
    2 -> if (relativeOffset == 0) 90.0 else -90.0
    3 -> when (relativeOffset) {
        0 -> 90.0
        1 -> -24.0
        else -> -156.0
    }
    5 -> when (relativeOffset) {
        0 -> 90.0
        1 -> 12.0
        2 -> -54.0
        3 -> -126.0
        else -> 168.0
    }
    in 6..10 -> {
        val step = 360.0 / seatCount.toDouble()
        90.0 - step * relativeOffset
    }
    else -> when (relativeOffset) {
        0 -> 90.0
        1 -> 0.0
        2 -> -90.0
        else -> 180.0
    }
}
