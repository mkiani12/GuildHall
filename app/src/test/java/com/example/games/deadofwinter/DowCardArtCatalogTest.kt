package com.example.games.deadofwinter

import com.example.R
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.ui.components.DowCardArtCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DowCardArtCatalogTest {

    @Test
    fun allItemKindsMapToPaintedDrawables() {
        val allowed = setOf(
            R.drawable.img_dow_card_supplies,
            R.drawable.img_dow_card_medical_combat,
        )
        DowItemKind.entries.forEach { kind ->
            val res = DowCardArtCatalog.itemArtworkRes(kind)
            assertTrue("Expected painted item drawable for $kind", res in allowed)
        }
    }

    @Test
    fun allCatalogItemsResolveArtwork() {
        assertTrue(DowContent.items.isNotEmpty())
        DowContent.items.forEach { item ->
            val res = DowCardArtCatalog.itemArtworkRes(item)
            assertTrue("Expected non-zero drawable for item ${item.id}", res != 0)
        }
    }

    @Test
    fun crisisCrossroadsObjectivesAndPanicResolveDistinctCategoryArtwork() {
        assertEquals(R.drawable.img_dow_card_crisis, DowCardArtCatalog.crisisArtworkRes())
        assertEquals(R.drawable.img_dow_card_crossroads, DowCardArtCatalog.crossroadsArtworkRes())
        assertEquals(R.drawable.img_dow_card_objective, DowCardArtCatalog.objectiveArtworkRes())
        assertEquals(R.drawable.img_dow_card_objective, DowCardArtCatalog.objectiveArtworkRes(isBetrayer = true))
        assertEquals(R.drawable.img_dow_card_objective, DowCardArtCatalog.objectiveArtworkRes(isExiled = true))
        assertEquals(R.drawable.img_dow_card_crisis, DowCardArtCatalog.panicArtworkRes())
        assertEquals(R.drawable.img_dow_card_supplies, DowCardArtCatalog.scavengerArtworkRes())
    }
}
