package com.example

import com.example.games.shelem.ui.components.computeOvalTableGeometry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShelemOvalGeometryGuardTest {
    @Test
    fun compactPortraitStageGeometryStaysWithinStageWithoutCrashing() {
        // Matches the dow480 AVD (480x800 @ 240dpi): 300x80dp compact stage in pixels.
        val stageW = 450f
        val stageH = 120f
        val geometry = computeOvalTableGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = 4,
            topSeatWPx = 135f,
            topSeatHPx = 75f,
            sideSeatWPx = 135f,
            sideSeatHPx = 99f,
            cardWPx = 78f,
            cardHPx = 111f,
            southPadPx = 45f,
            clearancePx = 12f,
        )

        assertEquals(4, geometry.seats.size)
        geometry.seats.forEach { seat ->
            assertTrue(seat.seatCenterX.isFinite() && seat.seatCenterY.isFinite())
            assertTrue("seatX=${seat.seatCenterX}", seat.seatCenterX in 0f..stageW)
            assertTrue("seatY=${seat.seatCenterY}", seat.seatCenterY in 0f..stageH)
            assertTrue("cardX=${seat.cardLandingX}", seat.cardLandingX in 0f..stageW)
            assertTrue("cardY=${seat.cardLandingY}", seat.cardLandingY in 0f..stageH)
        }
    }

    @Test
    fun regularPortraitStageKeepsAllSeatsAndLandingsWithinStage() {
        // 360x800dp phone at 2.5x density: ~281dp-tall stage.
        val stageW = 860f
        val stageH = 702f
        val geometry = computeOvalTableGeometry(
            stageW = stageW,
            stageH = stageH,
            seatCount = 4,
            topSeatWPx = 260f,
            topSeatHPx = 130f,
            sideSeatWPx = 180f,
            sideSeatHPx = 185f,
            cardWPx = 155f,
            cardHPx = 195f,
            southPadPx = 90f,
            clearancePx = 20f,
        )

        assertEquals(4, geometry.seats.size)
        geometry.seats.forEach { seat ->
            assertTrue(seat.seatCenterX in 0f..stageW)
            assertTrue(seat.seatCenterY in 0f..stageH)
            assertTrue(seat.cardLandingX in 0f..stageW)
            assertTrue(seat.cardLandingY in 0f..stageH)
        }
    }
}
