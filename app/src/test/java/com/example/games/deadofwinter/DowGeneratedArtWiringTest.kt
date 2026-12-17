package com.example.games.deadofwinter

import com.example.R
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowSurvivors
import com.example.games.deadofwinter.ui.components.DowGeneratedArt
import com.example.games.deadofwinter.ui.components.dowLocationArtworkRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the wiring of the FLUX 3.1 generated art resources into the roster, map and dice UI. */
class DowGeneratedArtWiringTest {

    @Test
    fun everyRosterSurvivorHasADistinctGeneratedPortraitDrawable() {
        val ids = DowSurvivors.all.map { it.id }
        assertEquals(74, ids.size)
        val resources = ids.map { id ->
            val res = DowGeneratedArt.survivorRes(id)
            assertNotNull("Missing generated portrait mapping for $id", res)
            res!!
        }
        assertEquals("Every survivor needs a distinct drawable", ids.size, resources.toSet().size)
        // Unknown ids fall back to the procedural portrait renderer.
        assertEquals(null, DowGeneratedArt.survivorRes("custom_unknown_survivor"))
    }

    @Test
    fun everyLocationHasItsOwnArtworkResource() {
        val locationIds = listOf(DowBoard.COLONY_ID) + DowBoard.allLocations.map { it.id }
        val resources = locationIds.map { dowLocationArtworkRes(it) }
        assertEquals("Locations must not share duplicate artwork", locationIds.size, resources.toSet().size)
        // Specifically guard the previously duplicated expansion sites.
        assertTrue(dowLocationArtworkRes(DowBoard.RAXXON) != dowLocationArtworkRes(DowBoard.COLONY_ID))
        assertTrue(dowLocationArtworkRes(DowBoard.GRAVEYARD) != dowLocationArtworkRes(DowBoard.COLONY_ID))
        assertTrue(dowLocationArtworkRes(DowBoard.BANDIT_HIDEOUT) != dowLocationArtworkRes(DowBoard.COLONY_ID))
        assertTrue(dowLocationArtworkRes(DowBoard.LONE_WOLF_DEN) != dowLocationArtworkRes(DowBoard.COLONY_ID))
    }

    @Test
    fun generatedTokenAndDieFaceDrawablesAreReferenced() {
        val tokenResources = listOf(
            R.drawable.img_dow_token_zombie_frozen_stalker,
            R.drawable.img_dow_token_zombie_ravenous_biter,
            R.drawable.img_dow_token_zombie_hollow_runner,
            R.drawable.img_dow_token_barricade,
            R.drawable.img_dow_token_food,
            R.drawable.img_dow_token_fuel,
            R.drawable.img_dow_token_noise,
            R.drawable.img_dow_token_bleed,
            R.drawable.img_dow_token_frostbite,
            R.drawable.img_dow_token_despair,
            R.drawable.img_dow_die_face_bite,
            R.drawable.img_dow_die_face_frostbite,
            R.drawable.img_dow_die_face_wound,
            R.drawable.img_dow_die_face_blank,
        )
        assertTrue(tokenResources.all { it != 0 })
        assertEquals(tokenResources.size, tokenResources.toSet().size)
    }
}
