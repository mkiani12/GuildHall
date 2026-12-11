package com.example.games.shelem

import com.example.games.shelem.ui.components.shelemSeatAngleDegrees
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The last-trick recap reuses the live table's polar seat slots. These tests pin the
 * direction of every relative seat so the recap cannot silently rotate: South is always
 * the viewer, East is their right and West is their left at every table size.
 */
class ShelemSeatLayoutTest {

    private fun point(relativeOffset: Int, seatCount: Int): Pair<Float, Float> {
        val radians = shelemSeatAngleDegrees(relativeOffset, seatCount) * PI / 180.0
        return cos(radians).toFloat() to sin(radians).toFloat()
    }

    @Test
    fun threePlayerSeatsPutViewerSouthWithOneSeatOnEachUpperFlank() {
        val (vx, vy) = point(0, 3)
        assertEquals(0f, vx, 0.001f)
        assertEquals(1f, vy, 0.001f)

        val (rightX, rightY) = point(1, 3)
        assertTrue("Seat after the viewer is on the right flank", rightX > 0.5f)
        assertTrue("Both opponent seats sit above the viewer", rightY < 0f)

        val (leftX, leftY) = point(2, 3)
        assertTrue("Third seat is on the left flank", leftX < -0.5f)
        assertTrue("Third seat also sits above the viewer", leftY < 0f)
    }

    @Test
    fun fourPlayerSeatsRunRightThenAcrossThenLeft() {
        val (rightX, rightY) = point(1, 4)
        assertTrue(rightX > 0.99f)
        assertEquals(0f, rightY, 0.001f)

        val (northX, northY) = point(2, 4)
        assertEquals(0f, northX, 0.001f)
        assertEquals(-1f, northY, 0.001f)

        val (leftX, leftY) = point(3, 4)
        assertTrue(leftX < -0.99f)
        assertEquals(0f, leftY, 0.001f)
    }

    @Test
    fun fivePlayerSeatsFanOutOnBothSidesWithNoCentreNorthSeat() {
        val (lowerRightX, lowerRightY) = point(1, 5)
        assertTrue(lowerRightX > 0.9f)
        assertTrue(lowerRightY > 0f)

        val (upperRightX, upperRightY) = point(2, 5)
        assertTrue(upperRightX > 0.5f)
        assertTrue(upperRightY < -0.5f)

        val (upperLeftX, upperLeftY) = point(3, 5)
        assertTrue(upperLeftX < -0.5f)
        assertTrue(upperLeftY < -0.5f)

        val (lowerLeftX, lowerLeftY) = point(4, 5)
        assertTrue(lowerLeftX < -0.9f)
        assertTrue(lowerLeftY > 0f)
    }
}
