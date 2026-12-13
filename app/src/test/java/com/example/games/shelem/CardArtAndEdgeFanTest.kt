package com.example.games.shelem

import com.example.R
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.components.OpponentEdgeSide
import com.example.games.shelem.ui.components.computeEdgeFanDimensions
import com.example.games.shelem.ui.components.shelemCardArtworkRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CardArtAndEdgeFanTest {

    @Test
    fun specialAndCourtCardsResolvePaintedDrawables() {
        assertEquals(
            R.drawable.img_shelem_barcode,
            shelemCardArtworkRes(ShelemCard("bc", ShelemCardKind.BARCODE)),
        )
        assertEquals(
            R.drawable.img_shelem_joker_red,
            shelemCardArtworkRes(ShelemCard("jr", ShelemCardKind.JOKER_RED)),
        )
        assertEquals(
            R.drawable.img_shelem_joker_black,
            shelemCardArtworkRes(ShelemCard("jb", ShelemCardKind.JOKER_BLACK)),
        )
        assertEquals(
            R.drawable.img_shelem_court_king,
            shelemCardArtworkRes(ShelemCard("kh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING)),
        )
        assertEquals(
            R.drawable.img_shelem_court_queen,
            shelemCardArtworkRes(ShelemCard("qs", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.QUEEN)),
        )
        assertEquals(
            R.drawable.img_shelem_court_jack,
            shelemCardArtworkRes(ShelemCard("jd", ShelemCardKind.STANDARD, ShelemSuit.DIAMONDS, ShelemRank.JACK)),
        )
        assertNull(
            shelemCardArtworkRes(ShelemCard("as", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.ACE)),
        )
    }

    @Test
    fun edgeFanDimensionsStayTightAndPositiveAcrossAllSides() {
        OpponentEdgeSide.entries.forEach { side ->
            val compact = computeEdgeFanDimensions(side, compact = true)
            val regular = computeEdgeFanDimensions(side, compact = false)
            assertTrue("Compact span should be tighter than regular for $side", compact.maxSpanDp < regular.maxSpanDp)
            assertTrue("Compact card width should be positive for $side", compact.cardW.value > 0f)
            assertTrue("Edge tuck should tuck behind plaque for $side", compact.edgeTuckDp.value >= 6f)
            assertTrue("Span should remain compact (<= 100dp) for $side", regular.maxSpanDp.value <= 100f)
        }
    }
}
