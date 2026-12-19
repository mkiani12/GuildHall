package com.example.core.cards

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private data class FramedPerimeterLayout(
    val scale: Float,
    val cardW: Float,
    val cardH: Float,
    val topRowY: Float,
    val sideRows: List<Float>,
    val topXs: List<Float>,
    val leftColX: Float,
    val rightColX: Float,
    val centerColX: Float,
)

/**
 * 6–10 player "cards in front of every player" frame:
 * - top-arc seats form one evenly spaced row above their cards;
 * - remaining opponents sit evenly down the left/right gutters beside their cards;
 * - the viewer's card closes the bottom-center row;
 * - all card slots share an evenly-spaced grid with a scale search that guarantees
 *   clearance (including the 1.05x winner highlight footprint) and zero overlap.
 */
private fun solveFramedPerimeterLayout(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    edgeHandPeekPx: Float,
    clearancePx: Float,
    topCount: Int,
    sideCount: Int,
): FramedPerimeterLayout? {
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val topSeatCenterY = topEdgeOffset + topSeatHPx * 0.5f
    val topPlaqueBottom = topSeatCenterY + topSeatHPx * 0.5f
    val sideSeatCenterLeftX = (sideSeatWPx * 0.5f + sideEdgeOffset)
        .coerceAtLeast(sideSeatWPx * 0.5f + 2f)
        .coerceAtMost(stageW * 0.30f)
    val leftPlaqueRight = sideSeatCenterLeftX + sideSeatWPx * 0.5f
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)
    val centerColX = stageW * 0.5f
    val minTopSep = topSeatWPx + clearancePx
    val maxTopSep = centerColX - topSeatWPx * 0.5f - edgeMargin
    if (topCount >= 2 && maxTopSep < minTopSep) return null

    for (i in 0..62) {
        val scale = 1f - i * 0.01f
        if (scale < 0.38f) break
        val cardW = cardWPx * scale
        val cardH = cardHPx * scale
        val maxW = cardW * 1.05f
        val maxH = cardH * 1.05f

        val topRowY = topPlaqueBottom + clearancePx + maxH * 0.5f
        val bottomRowY = stageH - bottomGutter - maxOf(maxH * 0.5f, sideSeatHPx * 0.5f)
        val minFirstSideY = maxOf(
            topPlaqueBottom + clearancePx + sideSeatHPx * 0.5f,
            topRowY + maxH * 0.5f + clearancePx + sideSeatHPx * 0.5f,
            topRowY + maxH + clearancePx,
        )
        if (bottomRowY < minFirstSideY) continue
        val sideRows = if (sideCount <= 1) {
            listOf((minFirstSideY + bottomRowY) * 0.5f)
        } else {
            val step = (bottomRowY - minFirstSideY) / (sideCount - 1)
            val minStep = maxOf(maxH + clearancePx, sideSeatHPx + 2f)
            if (step < minStep) continue
            (0 until sideCount).map { minFirstSideY + it * step }
        }
        if (sideCount <= 1 && sideRows.isEmpty()) continue

        val leftColX = leftPlaqueRight + clearancePx + maxW * 0.5f
        val rightColX = stageW - leftColX
        val colStep = centerColX - leftColX
        if (colStep < maxW + clearancePx) continue
        if (rightColX - leftColX < maxW + clearancePx) continue
        if (leftColX - maxW * 0.5f < 0f || rightColX + maxW * 0.5f > stageW) continue

        val topSep = maxOf(colStep, minTopSep).coerceAtMost(maxTopSep)
        if (topCount >= 2 && topSep < minTopSep) continue
        if (topCount >= 3 && topSep < maxW + clearancePx) continue
        if (topCount == 2 && topSep * 2f < maxW + clearancePx) continue
        val topXs = when (topCount) {
            1 -> listOf(centerColX)
            2 -> listOf(centerColX - topSep, centerColX + topSep)
            else -> listOf(centerColX - topSep, centerColX, centerColX + topSep)
        }
        if (topXs.any { x ->
                x - maxW * 0.5f < 0f ||
                    x + maxW * 0.5f > stageW ||
                    x - topSeatWPx * 0.5f < 0f ||
                    x + topSeatWPx * 0.5f > stageW
            }
        ) continue

        return FramedPerimeterLayout(
            scale = scale,
            cardW = cardW,
            cardH = cardH,
            topRowY = topRowY,
            sideRows = sideRows,
            topXs = topXs,
            leftColX = leftColX,
            rightColX = rightColX,
            centerColX = centerColX,
        )
    }
    return null
}

private fun tryComputeFramedPerimeterGeometry(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    edgeHandPeekPx: Float,
    clearancePx: Float,
): CompactEdgeTableGeometry? {
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val anglesRad = (0 until seatCount).map {
        standardSeatAngleDegrees(it, seatCount) * PI / 180.0
    }
    val sinVals = anglesRad.map { sin(it).toFloat() }
    val cosVals = anglesRad.map { cos(it).toFloat() }
    val topOffsets = (1 until seatCount)
        .filter { sinVals[it] < -0.68f }
        .sortedBy { cosVals[it] }
    val rightOffsets = (1 until seatCount)
        .filter { sinVals[it] >= -0.68f && cosVals[it] > 0f }
        .sortedBy { sinVals[it] }
    val leftOffsets = (1 until seatCount)
        .filter { sinVals[it] >= -0.68f && cosVals[it] < 0f }
        .sortedBy { sinVals[it] }
    val topCount = topOffsets.size
    val sideCount = rightOffsets.size
    if (topCount < 1 || sideCount < 1) return null
    if (leftOffsets.size != sideCount) return null
    if (topCount + rightOffsets.size + leftOffsets.size != seatCount - 1) return null

    val layout = solveFramedPerimeterLayout(
        stageW = stageW,
        stageH = stageH,
        seatCount = seatCount,
        topSeatWPx = topSeatWPx,
        topSeatHPx = topSeatHPx,
        sideSeatWPx = sideSeatWPx,
        sideSeatHPx = sideSeatHPx,
        cardWPx = cardWPx,
        cardHPx = cardHPx,
        southPadPx = southPadPx,
        edgeHandPeekPx = edgeHandPeekPx,
        clearancePx = clearancePx,
        topCount = topCount,
        sideCount = sideCount,
    ) ?: return null

    val topSeatCenterY = topEdgeOffset + topSeatHPx * 0.5f
    val sideSeatCenterLeftX = (sideSeatWPx * 0.5f + sideEdgeOffset)
        .coerceAtLeast(sideSeatWPx * 0.5f + 2f)
        .coerceAtMost(stageW * 0.30f)
    val sideSeatCenterRightX = stageW - sideSeatCenterLeftX
    val topRowY = layout.topRowY
    val bottomRowY = layout.sideRows.last()
    val maxW = layout.cardW * 1.05f
    val maxH = layout.cardH * 1.05f

    fun seatPoint(
        offset: Int,
        centerX: Float,
        centerY: Float,
        cardX: Float,
        cardY: Float,
        isSide: Boolean,
        plaqueW: Float,
        plaqueH: Float,
        handX: Float,
        handY: Float,
    ): CompactEdgeSeatPoint {
        val rad = anglesRad[offset]
        return CompactEdgeSeatPoint(
            seatCenterX = centerX,
            seatCenterY = centerY,
            handAnchorX = handX,
            handAnchorY = handY,
            cardLandingX = cardX,
            cardLandingY = cardY,
            cardAngleDeg = 0f,
            angleRad = rad,
            isSideSeat = isSide,
            edgeSide = edgeSideForSeat(rad, isSide),
            plaqueWidthPx = plaqueW,
            plaqueHeightPx = plaqueH,
        )
    }

    val seatPoints = arrayOfNulls<CompactEdgeSeatPoint>(seatCount)
    seatPoints[0] = seatPoint(
        offset = 0,
        centerX = layout.centerColX,
        centerY = stageH - 6f,
        cardX = layout.centerColX,
        cardY = bottomRowY,
        isSide = false,
        plaqueW = topSeatWPx,
        plaqueH = topSeatHPx,
        handX = layout.centerColX,
        handY = stageH - 4f,
    )
    topOffsets.forEachIndexed { idx, offset ->
        val x = layout.topXs[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = x,
            centerY = topSeatCenterY,
            cardX = x,
            cardY = topRowY,
            isSide = false,
            plaqueW = topSeatWPx,
            plaqueH = topSeatHPx,
            handX = x,
            handY = edgeHandPeekPx * 0.55f,
        )
    }
    rightOffsets.forEachIndexed { idx, offset ->
        val y = layout.sideRows[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = sideSeatCenterRightX,
            centerY = y,
            cardX = layout.rightColX,
            cardY = y,
            isSide = true,
            plaqueW = sideSeatWPx,
            plaqueH = sideSeatHPx,
            handX = stageW - edgeHandPeekPx * 0.55f,
            handY = y,
        )
    }
    leftOffsets.forEachIndexed { idx, offset ->
        val y = layout.sideRows[idx]
        seatPoints[offset] = seatPoint(
            offset = offset,
            centerX = sideSeatCenterLeftX,
            centerY = y,
            cardX = layout.leftColX,
            cardY = y,
            isSide = true,
            plaqueW = sideSeatWPx,
            plaqueH = sideSeatHPx,
            handX = edgeHandPeekPx * 0.55f,
            handY = y,
        )
    }
    val seats = seatPoints.map { it ?: return null }
    val minCardLeft = seats.minOf { it.cardLandingX } - maxW * 0.5f
    val maxCardRight = seats.maxOf { it.cardLandingX } + maxW * 0.5f
    val minCardTop = seats.minOf { it.cardLandingY } - maxH * 0.5f
    val maxCardBottom = seats.maxOf { it.cardLandingY } + maxH * 0.5f
    return CompactEdgeTableGeometry(
        cx = layout.centerColX,
        cy = (topRowY + bottomRowY) * 0.5f,
        ringRx = (maxCardRight - minCardLeft) * 0.5f,
        ringRy = (maxCardBottom - minCardTop) * 0.5f,
        seats = seats,
        fittedCardWPx = layout.cardW,
        fittedCardHPx = layout.cardH,
        arenaLeft = minCardLeft,
        arenaTop = minCardTop,
        arenaRight = maxCardRight,
        arenaBottom = maxCardBottom,
        usesGridFormation = false,
    )
}

private fun computeArcEvenAngles(seatCount: Int, rx: Float, ry: Float): List<Double> {
    if (rx <= 0f || ry <= 0f) {
        return List(seatCount) { offset -> (90.0 - 360.0 * offset / seatCount) * PI / 180.0 }
    }
    val steps = 2048
    val thetas = DoubleArray(steps + 1) { idx ->
        (90.0 - 360.0 * idx / steps) * PI / 180.0
    }
    val cumulative = DoubleArray(steps + 1)
    var prevX = rx.toDouble() * cos(thetas[0])
    var prevY = ry.toDouble() * sin(thetas[0])
    for (i in 1..steps) {
        val x = rx.toDouble() * cos(thetas[i])
        val y = ry.toDouble() * sin(thetas[i])
        cumulative[i] = cumulative[i - 1] + hypot(x - prevX, y - prevY)
        prevX = x
        prevY = y
    }
    val total = cumulative[steps]
    if (total <= 0.0) {
        return List(seatCount) { offset -> (90.0 - 360.0 * offset / seatCount) * PI / 180.0 }
    }
    return (0 until seatCount).map { k ->
        val target = total * k / seatCount
        var lo = 0
        var hi = steps
        while (lo + 1 < hi) {
            val mid = (lo + hi) / 2
            if (cumulative[mid] <= target) lo = mid else hi = mid
        }
        val segment = cumulative[hi] - cumulative[lo]
        val alpha = if (segment > 0.0) (target - cumulative[lo]) / segment else 0.0
        thetas[lo] + (thetas[hi] - thetas[lo]) * alpha
    }
}

private fun tryComputeCircularPerimeterGeometry(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    edgeHandPeekPx: Float,
    clearancePx: Float,
): CompactEdgeTableGeometry? {
    if (seatCount !in 6..8) return null

    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)

    val cx = stageW * 0.5f
    val maxSeatHalfW = maxOf(topSeatWPx, sideSeatWPx) * 0.5f
    val maxSeatHalfH = maxOf(topSeatHPx, sideSeatHPx) * 0.5f
    var seatRx = (stageW * 0.5f - maxSeatHalfW - edgeMargin).coerceAtLeast(1f)
    var seatRy = ((stageH - bottomGutter - topEdgeOffset) * 0.5f - maxSeatHalfH)
        .coerceAtLeast(1f)

    fun classify(angles: List<Double>): Pair<List<Float>, List<Boolean>> {
        val sinVals = angles.map { sin(it).toFloat() }
        val topFlags = (0 until seatCount).map { it != 0 && sinVals[it] < -0.55f }
        return sinVals to topFlags
    }

    for (pass in 0 until 10) {
        val angles = computeArcEvenAngles(seatCount, seatRx, seatRy)
        val (sinVals, topFlags) = classify(angles)
        val sideFlags = (0 until seatCount).map { it != 0 && !topFlags[it] }
        val cosVals = angles.map { cos(it).toFloat() }

        var rxLimit = Float.MAX_VALUE
        for (offset in 1 until seatCount) {
            val side = sideFlags[offset]
            val halfW = (if (side) sideSeatWPx else topSeatWPx) * 0.5f
            val xMargin = if (side) sideEdgeOffset else edgeMargin
            val cosA = cosVals[offset]
            if (cosA > 0.001f) {
                rxLimit = minOf(rxLimit, (stageW - halfW - xMargin - cx) / cosA)
            } else if (cosA < -0.001f) {
                rxLimit = minOf(rxLimit, (cx - halfW - xMargin) / -cosA)
            }
        }
        if (rxLimit <= 1f || rxLimit == Float.MAX_VALUE) return null

        fun verticalInterval(ry: Float): Pair<Float, Float>? {
            var maxLower = Float.NEGATIVE_INFINITY
            var minUpper = Float.POSITIVE_INFINITY
            for (offset in 1 until seatCount) {
                val side = sideFlags[offset]
                val halfH = (if (side) sideSeatHPx else topSeatHPx) * 0.5f
                val minY = (if (topFlags[offset]) topEdgeOffset else edgeMargin) + halfH
                val maxY = if (side) stageH - bottomGutter - halfH else stageH - edgeMargin - halfH
                val sinA = sinVals[offset]
                val lower = minY - ry * sinA
                val upper = maxY - ry * sinA
                if (lower > maxLower) maxLower = lower
                if (upper < minUpper) minUpper = upper
            }
            return if (maxLower <= minUpper) maxLower to minUpper else null
        }

        var lo = 1f
        var hi = maxOf(stageH * 0.5f, 1f)
        if (verticalInterval(lo) == null) return null
        var newRy = lo
        if (verticalInterval(hi) != null) {
            newRy = hi
        } else {
            repeat(24) {
                val mid = (lo + hi) * 0.5f
                if (verticalInterval(mid) != null) {
                    newRy = mid
                    lo = mid
                } else {
                    hi = mid
                }
            }
        }
        val oldRx = seatRx
        val oldRy = seatRy
        seatRx = rxLimit
        seatRy = newRy
        if (pass >= 2 && abs(seatRx - oldRx) <= 0.05f && abs(seatRy - oldRy) <= 0.05f) {
            break
        }
    }

    val anglesRad = computeArcEvenAngles(seatCount, seatRx, seatRy)
    val (sinVals, isTopSeat) = classify(anglesRad)
    val cosVals = anglesRad.map { cos(it).toFloat() }
    val isSideSeat = (0 until seatCount).map { it != 0 && !isTopSeat[it] }

    fun verticalIntervalFinal(ry: Float): Pair<Float, Float>? {
        var maxLower = Float.NEGATIVE_INFINITY
        var minUpper = Float.POSITIVE_INFINITY
        for (offset in 1 until seatCount) {
            val side = isSideSeat[offset]
            val halfH = (if (side) sideSeatHPx else topSeatHPx) * 0.5f
            val minY = (if (isTopSeat[offset]) topEdgeOffset else edgeMargin) + halfH
            val maxY = if (side) stageH - bottomGutter - halfH else stageH - edgeMargin - halfH
            val sinA = sinVals[offset]
            val lower = minY - ry * sinA
            val upper = maxY - ry * sinA
            if (lower > maxLower) maxLower = lower
            if (upper < minUpper) minUpper = upper
        }
        return if (maxLower <= minUpper) maxLower to minUpper else null
    }
    val cyInterval = verticalIntervalFinal(seatRy) ?: return null
    val cy = (cyInterval.first + cyInterval.second) * 0.5f

    val seatX = FloatArray(seatCount)
    val seatY = FloatArray(seatCount)
    for (offset in 0 until seatCount) {
        if (offset == 0) {
            seatX[0] = cx
            seatY[0] = stageH - 6f
        } else {
            seatX[offset] = cx + seatRx * cosVals[offset]
            seatY[offset] = cy + seatRy * sinVals[offset]
        }
    }

    fun plaqueHalfWidth(offset: Int): Float =
        (if (isSideSeat[offset]) sideSeatWPx else topSeatWPx) * 0.5f

    fun plaqueHalfHeight(offset: Int): Float =
        (if (isSideSeat[offset]) sideSeatHPx else topSeatHPx) * 0.5f

    val plaquesFit = (1 until seatCount).all { offset ->
        val hw = plaqueHalfWidth(offset)
        val hh = plaqueHalfHeight(offset)
        val left = seatX[offset] - hw
        val right = seatX[offset] + hw
        val top = seatY[offset] - hh
        val bottom = seatY[offset] + hh
        left >= edgeMargin - 0.5f &&
            right <= stageW - edgeMargin + 0.5f &&
            top >= edgeMargin - 0.5f &&
            bottom <= (if (isSideSeat[offset]) stageH - bottomGutter else stageH - edgeMargin) + 0.5f
    }
    if (!plaquesFit) return null

    val plaquesSeparate = (1 until seatCount).all { i ->
        val leftI = seatX[i] - plaqueHalfWidth(i)
        val rightI = seatX[i] + plaqueHalfWidth(i)
        val topI = seatY[i] - plaqueHalfHeight(i)
        val bottomI = seatY[i] + plaqueHalfHeight(i)
        (i + 1 until seatCount).all { j ->
            val leftJ = seatX[j] - plaqueHalfWidth(j)
            val rightJ = seatX[j] + plaqueHalfWidth(j)
            val topJ = seatY[j] - plaqueHalfHeight(j)
            val bottomJ = seatY[j] + plaqueHalfHeight(j)
            !(leftI < rightJ - 0.5f && rightI > leftJ + 0.5f &&
                topI < bottomJ - 0.5f && bottomI > topJ + 0.5f)
        }
    }
    if (!plaquesSeparate) return null

    for (scaleIndex in 0..30) {
        val scale = 1f - scaleIndex * 0.02f
        if (scale < 0.42f) break
        val cardW = cardWPx * scale
        val cardH = cardHPx * scale
        val maxW = cardW * 1.05f
        val maxH = cardH * 1.05f

        val cardX = FloatArray(seatCount)
        val cardY = FloatArray(seatCount)
        val cardFactors = FloatArray(seatCount)
        var valid = true
        for (offset in 0 until seatCount) {
            val rayX = seatRx * cosVals[offset]
            val rayY = seatRy * sinVals[offset]
            var chosenFactor = -1f
            var factorIndex = 0
            while (factorIndex <= 170) {
                val factor = 0.95f - factorIndex * 0.005f
                if (factor < 0.08f) break
                val x = cx + rayX * factor
                val y = cy + rayY * factor
                val left = x - maxW * 0.5f
                val right = x + maxW * 0.5f
                val top = y - maxH * 0.5f
                val bottom = y + maxH * 0.5f
                var fits = left >= 0f && right <= stageW &&
                    top >= 0f && bottom <= stageH - bottomGutter + 0.5f
                if (fits) {
                    for (plaqueOffset in 1 until seatCount) {
                        val hw = plaqueHalfWidth(plaqueOffset)
                        val hh = plaqueHalfHeight(plaqueOffset)
                        val pLeft = seatX[plaqueOffset] - hw
                        val pRight = seatX[plaqueOffset] + hw
                        val pTop = seatY[plaqueOffset] - hh
                        val pBottom = seatY[plaqueOffset] + hh
                        if (left < pRight + clearancePx &&
                            right > pLeft - clearancePx &&
                            top < pBottom + clearancePx &&
                            bottom > pTop - clearancePx
                        ) {
                            fits = false
                            break
                        }
                    }
                }
                if (fits) {
                    chosenFactor = factor
                    cardX[offset] = x
                    cardY[offset] = y
                    break
                }
                factorIndex++
            }
            if (chosenFactor < 0f) {
                valid = false
                break
            }
            cardFactors[offset] = chosenFactor
        }
        if (!valid) continue

        val slots = (0 until seatCount).map { offset ->
            TrickCardSlot(
                centerX = cardX[offset],
                centerY = cardY[offset],
                angleDeg = 0f,
            )
        }
        if (trickSlotsHaveOverlap(
                slots = slots,
                cardWPx = cardW,
                cardHPx = cardH,
                minGapPx = minOf(clearancePx, 2f),
                maxScale = 1.05f,
            )
        ) continue

        val avgFactor = cardFactors.sum() / seatCount
        val seats = (0 until seatCount).map { offset ->
            if (offset == 0) {
                CompactEdgeSeatPoint(
                    seatCenterX = cx,
                    seatCenterY = stageH - 6f,
                    handAnchorX = cx,
                    handAnchorY = stageH - 4f,
                    cardLandingX = cardX[0],
                    cardLandingY = cardY[0],
                    cardAngleDeg = 0f,
                    angleRad = anglesRad[0],
                    isSideSeat = false,
                    edgeSide = edgeSideForSeat(anglesRad[0], false),
                    plaqueWidthPx = topSeatWPx,
                    plaqueHeightPx = topSeatHPx,
                )
            } else {
                val side = isSideSeat[offset]
                val handX = when {
                    side && cosVals[offset] > 0f -> stageW - edgeHandPeekPx * 0.55f
                    side -> edgeHandPeekPx * 0.55f
                    else -> seatX[offset]
                }
                val handY = if (side) seatY[offset] else edgeHandPeekPx * 0.55f
                CompactEdgeSeatPoint(
                    seatCenterX = seatX[offset],
                    seatCenterY = seatY[offset],
                    handAnchorX = handX,
                    handAnchorY = handY,
                    cardLandingX = cardX[offset],
                    cardLandingY = cardY[offset],
                    cardAngleDeg = 0f,
                    angleRad = anglesRad[offset],
                    isSideSeat = side,
                    edgeSide = edgeSideForSeat(anglesRad[offset], side),
                    plaqueWidthPx = if (side) sideSeatWPx else topSeatWPx,
                    plaqueHeightPx = if (side) sideSeatHPx else topSeatHPx,
                )
            }
        }
        val minCardLeft = cardX.minOf { it } - maxW * 0.5f
        val maxCardRight = cardX.maxOf { it } + maxW * 0.5f
        val minCardTop = cardY.minOf { it } - maxH * 0.5f
        val maxCardBottom = cardY.maxOf { it } + maxH * 0.5f
        return CompactEdgeTableGeometry(
            cx = cx,
            cy = cy,
            ringRx = seatRx * avgFactor,
            ringRy = seatRy * avgFactor,
            seats = seats,
            fittedCardWPx = cardW,
            fittedCardHPx = cardH,
            arenaLeft = minCardLeft,
            arenaTop = minCardTop,
            arenaRight = maxCardRight,
            arenaBottom = maxCardBottom,
            usesGridFormation = false,
        )
    }
    return null
}

fun computeCompactEdgeTableGeometry(
    stageW: Float,
    stageH: Float,
    seatCount: Int,
    topSeatWPx: Float,
    topSeatHPx: Float,
    sideSeatWPx: Float,
    sideSeatHPx: Float,
    cardWPx: Float,
    cardHPx: Float,
    southPadPx: Float,
    edgeHandPeekPx: Float,
    clearancePx: Float,
): CompactEdgeTableGeometry {
    if (seatCount in 6..8) {
        tryComputeCircularPerimeterGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = seatCount,
            topSeatWPx = topSeatWPx,
            topSeatHPx = topSeatHPx,
            sideSeatWPx = sideSeatWPx,
            sideSeatHPx = sideSeatHPx,
            cardWPx = cardWPx,
            cardHPx = cardHPx,
            southPadPx = southPadPx,
            edgeHandPeekPx = edgeHandPeekPx,
            clearancePx = clearancePx,
        )?.let { return it }
    }
    if (seatCount in 9..10) {
        tryComputeFramedPerimeterGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = seatCount,
            topSeatWPx = topSeatWPx,
            topSeatHPx = topSeatHPx,
            sideSeatWPx = sideSeatWPx,
            sideSeatHPx = sideSeatHPx,
            cardWPx = cardWPx,
            cardHPx = cardHPx,
            southPadPx = southPadPx,
            edgeHandPeekPx = edgeHandPeekPx,
            clearancePx = clearancePx,
        )?.let { return it }
    }
    val edgeMargin = 4f
    val sideEdgeOffset = edgeHandPeekPx + edgeMargin
    val topEdgeOffset = edgeHandPeekPx + edgeMargin

    val sideGutter = (sideSeatWPx + sideEdgeOffset).coerceAtMost(stageW * 0.27f)
    val topGutter = (topSeatHPx + topEdgeOffset).coerceAtMost(stageH * 0.28f)
    val bottomGutter = southPadPx.coerceAtLeast(18f).coerceAtMost(stageH * 0.18f)

    val cx = stageW * 0.5f
    val clearInnerW = (stageW - sideGutter * 2f).coerceAtLeast(cardWPx * 1.6f)
    val clearInnerH = (stageH - topGutter - bottomGutter).coerceAtLeast(cardHPx * 1.4f)
    val cy = topGutter + clearInnerH * 0.50f

    val ringRx = (clearInnerW * 0.50f + sideSeatWPx * 0.08f).coerceAtMost(stageW * 0.44f)
    val ringRy = (clearInnerH * 0.48f)
        .coerceAtMost(ringRx * 1.12f)
        .coerceAtMost(stageH * 0.39f)
        .coerceAtLeast(cardHPx * 0.72f)

    val isOvalPerimeter = seatCount >= 6
    val ovalTopY = topEdgeOffset + topSeatHPx * 0.5f
    val ovalBottomY = (stageH - bottomGutter - sideSeatHPx * 0.5f)
        .coerceAtLeast(ovalTopY + cardHPx * 1.4f)
    val ovalCenterY = (ovalTopY + ovalBottomY) * 0.5f
    val ovalRy = ((ovalBottomY - ovalTopY) * 0.5f).coerceAtLeast(cardHPx * 0.80f)
    val ovalRx = (stageW * 0.5f - sideSeatWPx * 0.5f - sideEdgeOffset).coerceAtLeast(cardWPx * 1.05f)

    data class RawSeat(
        val seatCenterX: Float,
        val seatCenterY: Float,
        val handAnchorX: Float,
        val handAnchorY: Float,
        val angleRad: Double,
        val isSideSeat: Boolean,
        val edgeSide: OpponentEdgeSide,
        val plaqueWidthPx: Float,
        val plaqueHeightPx: Float,
    )

    val rawSeats = (0 until seatCount).map { offset ->
        val rad = standardSeatAngleDegrees(offset, seatCount) * PI / 180.0
        val cosA = cos(rad).toFloat()
        val sinA = sin(rad).toFloat()
        val isTopArcSeat = isOvalPerimeter && offset != 0 && sinA < -0.68f
        val isSide = offset != 0 && if (isOvalPerimeter) !isTopArcSeat else abs(cosA) > 0.58f
        val edgeSide = edgeSideForSeat(rad, isSide)
        val pW = if (isSide) sideSeatWPx else topSeatWPx
        val pH = if (isSide) sideSeatHPx else topSeatHPx

        val seatCenterX = when {
            offset == 0 -> cx
            isOvalPerimeter && isSide && cosA > 0f -> (cx + ovalRx * (0.91f + 0.09f * abs(cosA)))
                .coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isOvalPerimeter && isSide && cosA < 0f -> (cx - ovalRx * (0.91f + 0.09f * abs(cosA)))
                .coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isOvalPerimeter -> (cx + cosA * ovalRx).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
            isSide && cosA > 0f -> (stageW - pW * 0.5f - sideEdgeOffset).coerceAtLeast(cx + ringRx * 0.72f)
            isSide && cosA < 0f -> (pW * 0.5f + sideEdgeOffset).coerceAtMost(cx - ringRx * 0.72f)
            else -> (cx + cosA * (ringRx * 0.90f)).coerceIn(pW * 0.5f + edgeMargin, stageW - pW * 0.5f - edgeMargin)
        }
        val seatCenterY = when {
            offset == 0 -> (stageH - 6f).coerceIn(cy + ringRy * 0.74f, stageH)
            isOvalPerimeter -> {
                if (isTopArcSeat) {
                    topEdgeOffset + pH * 0.5f
                } else {
                    val minSeatY = topEdgeOffset + pH * 0.5f
                    val maxSeatY = (stageH - bottomGutter - pH * 0.5f).coerceAtLeast(minSeatY)
                    (ovalCenterY + sinA * ovalRy).coerceIn(minSeatY, maxSeatY)
                }
            }
            isSide -> (cy + sinA * (ringRy * 0.86f)).coerceIn(
                topEdgeOffset + pH * 0.5f,
                stageH - bottomGutter - pH * 0.45f,
            )
            else -> (pH * 0.5f + topEdgeOffset).coerceAtMost(cy - ringRy * 0.78f)
        }

        val handAnchorX = when {
            offset == 0 -> cx
            edgeSide == OpponentEdgeSide.RIGHT -> stageW - edgeHandPeekPx * 0.55f
            edgeSide == OpponentEdgeSide.LEFT -> edgeHandPeekPx * 0.55f
            else -> seatCenterX
        }
        val handAnchorY = when {
            offset == 0 -> stageH - 4f
            edgeSide == OpponentEdgeSide.RIGHT || edgeSide == OpponentEdgeSide.LEFT -> seatCenterY
            else -> edgeHandPeekPx * 0.55f
        }

        RawSeat(
            seatCenterX = seatCenterX,
            seatCenterY = seatCenterY,
            handAnchorX = handAnchorX,
            handAnchorY = handAnchorY,
            angleRad = rad,
            isSideSeat = isSide,
            edgeSide = edgeSide,
            plaqueWidthPx = pW,
            plaqueHeightPx = pH,
        )
    }

    var arenaLeft = edgeMargin + clearancePx
    var arenaRight = stageW - edgeMargin - clearancePx
    var arenaTop = edgeMargin + clearancePx
    val arenaBottom = (stageH - bottomGutter).coerceAtLeast(arenaTop + 24f)

    rawSeats.forEachIndexed { offset, seat ->
        if (offset == 0) return@forEachIndexed
        val plaqueLeft = (seat.seatCenterX - seat.plaqueWidthPx * 0.5f)
            .coerceIn(2f, (stageW - seat.plaqueWidthPx - 2f).coerceAtLeast(2f))
        val plaqueTop = (seat.seatCenterY - seat.plaqueHeightPx * 0.5f)
            .coerceIn(2f, (stageH - seat.plaqueHeightPx - 2f).coerceAtLeast(2f))
        val plaqueRight = plaqueLeft + seat.plaqueWidthPx
        val plaqueBottom = plaqueTop + seat.plaqueHeightPx

        if (seat.isSideSeat) {
            if (seat.seatCenterX < cx) {
                arenaLeft = maxOf(arenaLeft, plaqueRight + clearancePx)
            } else {
                arenaRight = minOf(arenaRight, plaqueLeft - clearancePx)
            }
        } else {
            arenaTop = maxOf(arenaTop, plaqueBottom + clearancePx)
        }
    }

    if (arenaRight - arenaLeft < 40f) {
        val fallbackPad = (stageW * 0.16f).coerceAtLeast(4f)
        arenaLeft = fallbackPad
        arenaRight = (stageW - fallbackPad).coerceAtLeast(arenaLeft + 24f)
    }
    if (arenaBottom - arenaTop < 40f) {
        val fallbackTop = (stageH * 0.18f).coerceAtLeast(4f)
        arenaTop = fallbackTop
    }

    val trickGapPx = clearancePx.coerceAtLeast(4f)
    val trickLayout = computeNonOverlappingTrickLayout(
        arenaLeft = arenaLeft,
        arenaTop = arenaTop,
        arenaRight = arenaRight,
        arenaBottom = arenaBottom,
        seatAnglesRad = rawSeats.map { it.angleRad },
        preferredCardW = cardWPx,
        preferredCardH = cardHPx,
        minGapPx = trickGapPx,
        maxWinnerScale = 1.05f,
    )

    val seats = rawSeats.mapIndexed { idx, raw ->
        val slot = trickLayout.slots[idx]
        CompactEdgeSeatPoint(
            seatCenterX = raw.seatCenterX,
            seatCenterY = raw.seatCenterY,
            handAnchorX = raw.handAnchorX,
            handAnchorY = raw.handAnchorY,
            cardLandingX = slot.centerX,
            cardLandingY = slot.centerY,
            cardAngleDeg = slot.angleDeg,
            angleRad = raw.angleRad,
            isSideSeat = raw.isSideSeat,
            edgeSide = raw.edgeSide,
            plaqueWidthPx = raw.plaqueWidthPx,
            plaqueHeightPx = raw.plaqueHeightPx,
        )
    }

    return CompactEdgeTableGeometry(
        cx = (arenaLeft + arenaRight) * 0.5f,
        cy = (arenaTop + arenaBottom) * 0.5f,
        ringRx = ringRx,
        ringRy = ringRy,
        seats = seats,
        fittedCardWPx = trickLayout.cardWPx,
        fittedCardHPx = trickLayout.cardHPx,
        arenaLeft = arenaLeft,
        arenaTop = arenaTop,
        arenaRight = arenaRight,
        arenaBottom = arenaBottom,
        usesGridFormation = trickLayout.usesGridFormation,
    )
}
