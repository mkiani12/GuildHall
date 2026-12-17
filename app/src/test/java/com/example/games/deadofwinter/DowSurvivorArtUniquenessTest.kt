package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.GuildHallTheme
import com.example.games.deadofwinter.data.DowSurvivors
import com.example.games.deadofwinter.ui.components.DowSurvivorArtCatalog
import com.example.games.deadofwinter.ui.components.DowSurvivorPortrait
import com.example.games.deadofwinter.ui.components.DowSurvivorPortraitArt
import com.example.games.deadofwinter.ui.components.DowSurvivorPortraitMedallion
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h1280dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DowSurvivorArtUniquenessTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun everySurvivorHasUniqueRichArtSignature() {
        val roster = DowSurvivors.all
        assertEquals(74, roster.size)

        val traits = roster.map { DowSurvivorArtCatalog.traitsFor(it.id) }
        val keys = traits.map { it.artKey }
        assertEquals("Every survivor must have a distinct art signature", traits.size, keys.toSet().size)
        assertEquals(roster.size, roster.map { it.id }.toSet().size)

        // Public signature helper stays in lockstep with the catalog.
        roster.forEachIndexed { index, def ->
            assertEquals(traits[index].artKey, DowSurvivorPortrait.artKeyFor(def.id))
            assertEquals(def.id, traits[index].cardId)
            assertTrue(traits[index].snowflakes.isNotEmpty())
        }

        // Deterministic across repeated lookups.
        assertEquals(keys, roster.map { DowSurvivorArtCatalog.artKeyFor(it.id) })
        assertEquals(
            DowSurvivorArtCatalog.artKeyFor("custom_unknown_survivor"),
            DowSurvivorArtCatalog.artKeyFor("custom_unknown_survivor"),
        )

        // Guard the richness of the generated roster rather than a sea of identical templates.
        assertTrue("hair style diversity", traits.map { it.hairStyle }.toSet().size >= 12)
        assertTrue("headwear diversity", traits.map { it.headwear }.toSet().size >= 12)
        assertTrue("facial hair diversity", traits.map { it.facialHair }.toSet().size >= 6)
        assertTrue("eyewear diversity", traits.map { it.eyewear }.toSet().size >= 5)
        assertTrue("expression diversity", traits.map { it.expression }.toSet().size >= 6)
        assertTrue("coat color diversity", traits.map { it.coat }.toSet().size >= 14)
        assertTrue("coat style diversity", traits.map { it.coatStyle }.toSet().size >= 6)
        assertTrue("scarf color diversity", traits.map { it.scarf }.toSet().size >= 12)
        assertTrue("backdrop diversity", traits.map { it.backdrop }.toSet().size >= 9)
        assertTrue("role prop diversity", traits.map { it.prop }.toSet().size >= 35)
        assertTrue("skin tone diversity", traits.map { it.skin }.toSet().size >= 7)
        assertTrue("face shape diversity", traits.map { it.faceShape }.toSet().size >= 4)

        // Existing public API guarantees.
        val avatarId = DowSurvivorPortrait.avatarIdFor("alexis_grey")
        assertTrue(avatarId in DowSurvivorPortrait.palette)
        assertEquals(avatarId, DowSurvivorPortrait.avatarIdFor("alexis_grey"))
        assertEquals("AG", DowSurvivorPortrait.initialsFor("Alexis Grey"))
    }

    @Test
    fun rendersRosterContactSheet() {
        val roster = DowSurvivors.all
        composeTestRule.setContent {
            GuildHallTheme(darkTheme = true) {
                SurvivorPortraitContactSheet()
            }
        }
        composeTestRule.waitForIdle()
        Thread.sleep(400)
        composeTestRule.waitForIdle()

        // Verify the tagged medallions and compact art are all present without crashing.
        roster.forEach { def ->
            composeTestRule.onNodeWithTag("dow_survivor_portrait_${def.id}", useUnmergedTree = true)
                .assertExists()
        }

        val view = composeTestRule.activity.window.decorView
        val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(bitmap))
        val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
        val outFile = File(outDir, "dow_survivor_art_review.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        println("DOW_SURVIVOR_ART_REVIEW screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
        assertTrue(outFile.exists() && outFile.length() > 0L)
    }

    @Composable
    private fun SurvivorPortraitContactSheet() {
        val roster = DowSurvivors.all
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Dead of Winter — ${roster.size} Survivor Portraits",
                color = DeadOfWinterPalette.SnowdriftPaper,
                fontSize = 17.sp,
                fontWeight = FontWeight.Black,
            )
            roster.chunked(8).forEachIndexed { rowIndex, rowDefs ->
                Row(
                    modifier = Modifier.width(848.dp),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    rowDefs.forEachIndexed { colIndex, def ->
                        val globalIndex = rowIndex * 8 + colIndex
                        Column(
                            modifier = Modifier
                                .width(106.dp)
                                .height(82.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            DowSurvivorPortraitMedallion(
                                cardId = def.id,
                                displayName = def.name,
                                playerColorIndex = globalIndex % 5,
                                size = 44.dp,
                                influence = def.influence,
                            )
                            Text(
                                text = def.name,
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                fontSize = 8.sp,
                                lineHeight = 9.5.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "Compact 18dp illustrated discs (no initials plate) — identity check at map size",
                color = DeadOfWinterPalette.GlacierIce,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            roster.chunked(13).forEach { rowDefs ->
                Row(
                    modifier = Modifier.width(780.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    rowDefs.forEach { def ->
                        Box(modifier = Modifier.size(20.dp)) {
                            DowSurvivorPortraitArt(
                                cardId = def.id,
                                displayName = def.name,
                                size = 18.dp,
                            )
                        }
                    }
                }
            }
        }
    }
}
