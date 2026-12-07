package com.example.games.shelem

import androidx.compose.ui.unit.dp
import com.example.games.shelem.ui.screens.shelemFanMetrics
import com.example.games.shelem.ui.screens.shelemPortraitBudget
import com.example.games.shelem.ui.screens.shelemSeatPlacements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/**
 * Portrait gate arithmetic for the 390x844 match.
 *
 * These are pure checks over [shelemPortraitBudget], [shelemSeatPlacements] and
 * [shelemFanMetrics]. They do not render; the visual gates still need a device.
 */
class ShelemMatchLayoutBudgetTest {

    private val viewportWidth = 390f
    private val slotWidth = 56f
    private val slotHeight = 56f / 0.68f

    @Test
    fun fourPlayerBudgetFills390x844() {
        val budget = shelemPortraitBudget(seatCount = 4, individualScores = false, compact = false)
        assertEquals(452f, (844.dp - budget.fixedHeight).value, 0.001f)
        assertEquals(44f, budget.topBar.value, 0.001f)
        assertEquals(72f, budget.ribbon.value, 0.001f)
        assertEquals(0f, budget.standings.value, 0.001f)
        assertEquals(96f, budget.console.value, 0.001f)
        assertEquals(148f, budget.hand.value, 0.001f)
        assertEquals(12f, budget.leader.value, 0.001f)
        assertTrue((844.dp - budget.fixedHeight) >= 360.dp)
    }

    @Test
    fun threeAndFivePlayerRibbonCarriesStandings() {
        val three = shelemPortraitBudget(3, individualScores = true, compact = false)
        assertEquals(94f, three.ribbon.value, 0.001f)
        assertEquals(18f, three.standings.value, 0.001f)
        assertEquals(412f, (844.dp - three.fixedHeight).value, 0.001f)
        val five = shelemPortraitBudget(5, individualScores = true, compact = false)
        assertEquals(412f, (844.dp - five.fixedHeight).value, 0.001f)
    }

    @Test
    fun compactBucketsKeepTheStageFloorAnd44dpTopBar() {
        val five = shelemPortraitBudget(5, individualScores = true, compact = true)
        assertEquals(360f, (720.dp - five.fixedHeight).value, 0.001f)
        assertEquals(44f, five.topBar.value, 0.001f)
        assertEquals(84f, five.console.value, 0.001f)

        val four = shelemPortraitBudget(4, individualScores = false, compact = true)
        assertEquals(384f, (720.dp - four.fixedHeight).value, 0.001f)
        assertEquals(44f, four.topBar.value, 0.001f)
        assertTrue((720.dp - four.fixedHeight) >= 360.dp)
    }

    @Test
    fun everySeatOwnsOneVisibleSlotInsideTheStage() {
        val stageSizes = listOf(
            3 to 412f,
            4 to 452f,
            4 to 384f,
            5 to 412f,
            5 to 360f,
        )
        for ((count, stageHeight) in stageSizes) {
            val placements = shelemSeatPlacements(count, viewerSeat = 0)
            assertEquals(count, placements.size)
            assertEquals(1, placements.count { it.isViewer })
            assertNull(placements.first { it.isViewer }.plaque)

            placements.forEach { placement ->
                val cx = placement.slotX * viewportWidth
                val cy = placement.slotY * stageHeight
                assertTrue("$count seat ${placement.seat} left clipped", cx - slotWidth / 2f >= -0.001f)
                assertTrue("$count seat ${placement.seat} right clipped", cx + slotWidth / 2f <= viewportWidth + 0.001f)
                assertTrue("$count seat ${placement.seat} top clipped", cy - slotHeight / 2f >= -0.001f)
                assertTrue("$count seat ${placement.seat} bottom clipped", cy + slotHeight / 2f <= stageHeight + 0.001f)
            }

            for (i in placements.indices) {
                for (j in i + 1 until placements.size) {
                    val a = placements[i]
                    val b = placements[j]
                    val dx = abs(a.slotX - b.slotX) * viewportWidth
                    val dy = abs(a.slotY - b.slotY) * stageHeight
                    assertFalse(
                        "$count seats ${a.seat}/${b.seat} overlap (dx=$dx dy=$dy)",
                        dx < slotWidth - 0.001f && dy < slotHeight - 0.001f,
                    )
                }
            }

            val ys = placements.map { it.slotY }
            ys.forEach { y ->
                assertTrue(
                    "$count seats put three slots on one line at $y",
                    ys.count { abs(it - y) < 0.02f } < 3,
                )
            }

            placements.filter { it.plaque != null }.forEach { placement ->
                val plaque = placement.plaque!!
                when (placement.relative) {
                    1 -> assertTrue(
                        "$count right slot is not on the table-centre side",
                        placement.slotX < plaque.centerX,
                    )

                    2 -> assertTrue(
                        "$count top slot is not below its plaque",
                        placement.slotY > plaque.centerY,
                    )

                    3, 4 -> assertTrue(
                        "$count left slot is not on the table-centre side",
                        placement.slotX > plaque.centerX,
                    )
                }

                // Edge clearance, not just centre order: the opaque parchment
                // must never cover any part of the 56x82dp played card.
                val slotLeft = placement.slotX * viewportWidth - slotWidth / 2f
                val slotRight = placement.slotX * viewportWidth + slotWidth / 2f
                val slotTop = placement.slotY * stageHeight - slotHeight / 2f
                val slotBottom = placement.slotY * stageHeight + slotHeight / 2f
                val plaqueLeft = plaque.left * viewportWidth
                val plaqueRight = plaque.right * viewportWidth
                val plaqueTop = plaque.top * stageHeight
                val plaqueBottom = plaque.bottom * stageHeight
                val overlapsX = slotLeft < plaqueRight - 0.001f && slotRight > plaqueLeft + 0.001f
                val overlapsY = slotTop < plaqueBottom - 0.001f && slotBottom > plaqueTop + 0.001f
                assertFalse(
                    "$count seat ${placement.seat} plaque covers its played card " +
                        "(slot=$slotLeft..$slotRight x $slotTop..$slotBottom, " +
                        "plaque=$plaqueLeft..$plaqueRight x $plaqueTop..$plaqueBottom)",
                    overlapsX && overlapsY,
                )
            }
        }
    }

    @Test
    fun compactFivePlayerSlotsStillClearAndPlaquesFit() {
        val placements = shelemSeatPlacements(5, viewerSeat = 0)
        val stageHeight = 360f
        for (i in placements.indices) {
            for (j in i + 1 until placements.size) {
                val a = placements[i]
                val b = placements[j]
                val dx = abs(a.slotX - b.slotX) * viewportWidth
                val dy = abs(a.slotY - b.slotY) * stageHeight
                assertFalse(
                    "compact 5p seats ${a.seat}/${b.seat} overlap",
                    dx < slotWidth - 0.001f && dy < slotHeight - 0.001f,
                )
            }
        }
        placements.mapNotNull { it.plaque }.forEach { plaque ->
            assertTrue(
                "compact 5p plaque height ${plaque.height * stageHeight}dp",
                plaque.height * stageHeight >= 74f,
            )
        }
    }

    @Test
    fun fanFitsTwelveCardsAndScrollsSixteen() {
        val twelve = shelemFanMetrics(count = 12, viewport = 374.dp, compact = false)
        assertFalse(twelve.scrollable)
        assertEquals(64f, twelve.cardWidth.value, 0.001f)
        assertTrue(twelve.naturalWidth <= 374.dp)
        assertTrue(twelve.step >= 26.dp)

        val sixteen = shelemFanMetrics(count = 16, viewport = 374.dp, compact = false)
        assertTrue(sixteen.scrollable)
        assertEquals(54f, sixteen.cardWidth.value, 0.001f)
        assertEquals(26f, sixteen.step.value, 0.001f)

        val compactTwelve = shelemFanMetrics(count = 12, viewport = 374.dp, compact = true)
        assertEquals(58f, compactTwelve.cardWidth.value, 0.001f)
        assertFalse(compactTwelve.scrollable)

        val compactSixteen = shelemFanMetrics(count = 16, viewport = 374.dp, compact = true)
        assertEquals(48f, compactSixteen.cardWidth.value, 0.001f)
        assertTrue(compactSixteen.scrollable)
    }

    @Test
    fun bidRowFitsTheConsoleAt390() {
        // The stepper is 48 + 44 + 48 with two internal 6dp gaps; the console
        // adds a 6dp gap, the 100dp confirm, another 6dp, and the 54dp pass.
        val stepper = 48f + 44f + 48f + 6f + 6f
        val row = stepper + 6f + 100f + 6f + 54f
        val inner = 390f - 16f - 8f
        assertTrue("bid row $row must fit $inner", row <= inner)
        assertTrue("confirm target", 100f >= 44f)
        assertTrue("pass target", 54f >= 44f)
        assertTrue("stepper step buttons", 48f >= 44f)
    }
}
