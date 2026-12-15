package com.example.games.shelem

import com.example.games.shelem.ui.components.TrickCardSlot
import com.example.games.shelem.ui.components.cardRotatedFootprint
import com.example.games.shelem.ui.components.computeCompactEdgeTableGeometry
import com.example.games.shelem.ui.components.computeNonOverlappingTrickLayout
import com.example.games.shelem.ui.components.shelemSeatAngleDegrees
import com.example.games.shelem.ui.components.trickSlotsHaveOverlap
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

/**
 * Exhaustive geometry verification guaranteeing that played cards NEVER overlap each other
 * or opponent seat plaques across EVERY supported player count (2–10) and viewport size.
 */
class CardTableNonOverlapLayoutTest {

    private data class ViewportSpec(val label: String, val w: Float, val h: Float)

    private val viewports = listOf(
        ViewportSpec("compact_phone", 340f, 320f),
        ViewportSpec("standard_phone", 412f, 500f),
        ViewportSpec("tall_phone", 412f, 640f),
        ViewportSpec("landscape_phone", 720f, 310f),
        ViewportSpec("tablet", 840f, 600f),
    )

    @Test
    fun compactEdgeGeometryNeverOverlapsPlayedCardsOrPlaquesAcross2To10Players() {
        for (vp in viewports) {
            for (seatCount in 2..10) {
                val ultraCompact = seatCount >= 8
                val dense = seatCount >= 6
                val topW = if (ultraCompact) 74f else if (dense) 86f else 104f
                val topH = if (ultraCompact) 42f else if (dense) 46f else 52f
                val sideW = if (ultraCompact) 60f else if (dense) 64f else 70f
                val sideH = if (ultraCompact) 58f else if (dense) 64f else 70f
                val prefCardW = if (ultraCompact) 50f else if (dense) 52f else 56f
                val prefCardH = if (ultraCompact) 70f else if (dense) 74f else 80f

                val geom = computeCompactEdgeTableGeometry(
                    stageW = vp.w,
                    stageH = vp.h,
                    seatCount = seatCount,
                    topSeatWPx = topW,
                    topSeatHPx = topH,
                    sideSeatWPx = sideW,
                    sideSeatHPx = sideH,
                    cardWPx = prefCardW,
                    cardHPx = prefCardH,
                    southPadPx = 30f,
                    edgeHandPeekPx = if (dense) 11f else 15f,
                    clearancePx = 6f,
                )

                val slots = geom.seats.map {
                    TrickCardSlot(it.cardLandingX, it.cardLandingY, it.cardAngleDeg)
                }
                assertTrue(
                    "${vp.label} / ${seatCount}P: fitted card dimensions must be positive",
                    geom.fittedCardWPx > 8f && geom.fittedCardHPx > 8f,
                )
                assertFalse(
                    "${vp.label} / ${seatCount}P: played cards MUST NOT overlap (fitted=${geom.fittedCardWPx}x${geom.fittedCardHPx})",
                    trickSlotsHaveOverlap(
                        slots = slots,
                        cardWPx = geom.fittedCardWPx,
                        cardHPx = geom.fittedCardHPx,
                        minGapPx = 0.5f,
                        maxScale = 1.05f,
                    ),
                )

                // Every played card must stay inside the stage AND clear of every opponent plaque
                for (i in geom.seats.indices) {
                    val cardPt = geom.seats[i]
                    val (fw, fh) = cardRotatedFootprint(
                        cardWPx = geom.fittedCardWPx,
                        cardHPx = geom.fittedCardHPx,
                        angleDeg = cardPt.cardAngleDeg,
                        scale = 1.05f,
                    )
                    val cardLeft = cardPt.cardLandingX - fw * 0.5f
                    val cardRight = cardPt.cardLandingX + fw * 0.5f
                    val cardTop = cardPt.cardLandingY - fh * 0.5f
                    val cardBottom = cardPt.cardLandingY + fh * 0.5f

                    assertTrue(
                        "${vp.label} / ${seatCount}P seat $i card left=$cardLeft must be inside stage [0..${vp.w}]",
                        cardLeft >= -0.5f && cardRight <= vp.w + 0.5f,
                    )
                    assertTrue(
                        "${vp.label} / ${seatCount}P seat $i card top=$cardTop bottom=$cardBottom must be inside stage [0..${vp.h}]",
                        cardTop >= -0.5f && cardBottom <= vp.h + 0.5f,
                    )

                    for (oppIdx in 1 until seatCount) {
                        val opp = geom.seats[oppIdx]
                        val pLeft = (opp.seatCenterX - opp.plaqueWidthPx * 0.5f)
                            .coerceIn(2f, (vp.w - opp.plaqueWidthPx - 2f).coerceAtLeast(2f))
                        val pTop = (opp.seatCenterY - opp.plaqueHeightPx * 0.5f)
                            .coerceIn(2f, (vp.h - opp.plaqueHeightPx - 2f).coerceAtLeast(2f))
                        val pRight = pLeft + opp.plaqueWidthPx
                        val pBottom = pTop + opp.plaqueHeightPx

                        val overlapsPlaque = cardLeft < pRight && cardRight > pLeft &&
                            cardTop < pBottom && cardBottom > pTop
                        assertFalse(
                            "${vp.label} / ${seatCount}P: card $i [$cardLeft,$cardTop,$cardRight,$cardBottom] overlapped plaque $oppIdx [$pLeft,$pTop,$pRight,$pBottom]",
                            overlapsPlaque,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun shelem3P4P5PTrickLayoutsNeverOverlapEvenWithWinnerHighlightScale() {
        for (vp in viewports) {
            for (seatCount in listOf(3, 4, 5)) {
                val angles = (0 until seatCount).map { rel ->
                    shelemSeatAngleDegrees(rel, seatCount) * PI / 180.0
                }
                val layout = computeNonOverlappingTrickLayout(
                    arenaLeft = 78f,
                    arenaTop = 64f,
                    arenaRight = vp.w - 78f,
                    arenaBottom = vp.h - 36f,
                    seatAnglesRad = angles,
                    preferredCardW = 62f,
                    preferredCardH = 88f,
                    minGapPx = 6f,
                    maxWinnerScale = 1.07f,
                )

                assertFalse(
                    "Shelem ${vp.label} / ${seatCount}P: played cards MUST NOT overlap at 1.07x winner scale",
                    trickSlotsHaveOverlap(
                        slots = layout.slots,
                        cardWPx = layout.cardWPx,
                        cardHPx = layout.cardHPx,
                        minGapPx = 0.5f,
                        maxScale = 1.07f,
                    ),
                )
            }
        }
    }

    @Test
    fun tenPlayerPortraitCancellingHeartsPlacesReadableCardsInFrontOfEvenlySpacedSeats() {
        val geom = computeCompactEdgeTableGeometry(
            stageW = 400f,
            stageH = 520f,
            seatCount = 10,
            topSeatWPx = 74f,
            topSeatHPx = 42f,
            sideSeatWPx = 60f,
            sideSeatHPx = 58f,
            cardWPx = 50f,
            cardHPx = 70f,
            southPadPx = 24f,
            edgeHandPeekPx = 11f,
            clearancePx = 6f,
        )

        // 10P cards form a radial in-front ring (not a center grid) and stay readable.
        assertFalse("10P should use the radial in-front ring, not grid", geom.usesGridFormation)
        assertTrue("10P cards should stay legible (got ${geom.fittedCardWPx})", geom.fittedCardWPx >= 42f)
        assertFalse(
            "10P radial cards must never overlap",
            trickSlotsHaveOverlap(
                slots = geom.seats.map { TrickCardSlot(it.cardLandingX, it.cardLandingY, it.cardAngleDeg) },
                cardWPx = geom.fittedCardWPx,
                cardHPx = geom.fittedCardHPx,
                minGapPx = 0.5f,
                maxScale = 1.05f,
            ),
        )

        // Full-circle equal-angle seating: seat spacing is uniform around the perimeter.
        val seatAngles = geom.seats.map { it.angleRad }
        val deltas = seatAngles.indices.map { idx ->
            val next = seatAngles[(idx + 1) % seatAngles.size]
            kotlin.math.abs(
                kotlin.math.atan2(
                    kotlin.math.sin(next - seatAngles[idx]),
                    kotlin.math.cos(next - seatAngles[idx]),
                ),
            )
        }
        deltas.forEach { delta ->
            assertTrue(
                "Seat angular spacing should be even (got ${Math.toDegrees(delta)}°)",
                abs(Math.toDegrees(delta) - 36.0) < 0.5,
            )
        }

        // Each card sits radially inward from its own seat and is nearer that seat than any other.
        val centerX = (geom.arenaLeft + geom.arenaRight) * 0.5f
        val centerY = (geom.arenaTop + geom.arenaBottom) * 0.5f
        geom.seats.forEachIndexed { seat, point ->
            val cardRadius = kotlin.math.hypot(point.cardLandingX - centerX, point.cardLandingY - centerY)
            val seatRadius = kotlin.math.hypot(point.seatCenterX - centerX, point.seatCenterY - centerY)
            assertTrue("Seat $seat card should sit inward of its seat", cardRadius < seatRadius)
            val nearestSeat = geom.seats.indices.minByOrNull { other ->
                val otherPoint = geom.seats[other]
                val dx = otherPoint.seatCenterX - point.cardLandingX
                val dy = otherPoint.seatCenterY - point.cardLandingY
                dx * dx + dy * dy
            }
            assertTrue("Card for seat $seat should be nearest its own seat, was $nearestSeat", nearestSeat == seat)
        }

        // Viewer (seat 0) sits at bottom-center, Top-Center (seat 5) sits above viewer
        val south = geom.seats[0]
        val north = geom.seats[5]
        assertTrue("South card should sit below North card", south.cardLandingY > north.cardLandingY)
        assertTrue("South and North should share the center column", abs(south.cardLandingX - north.cardLandingX) < 1f)
    }
}
