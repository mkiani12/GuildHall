package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.GuildHallTheme
import com.example.core.ui.AsyncDrawableBitmapCache
import com.example.games.deadofwinter.ui.components.DowBarricadeTokenArt
import com.example.games.deadofwinter.ui.components.DowZombieArtVariant
import com.example.games.deadofwinter.ui.components.DowZombieTokenArt
import com.example.games.deadofwinter.ui.components.zombieArtVariantFor
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h520dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DowMapTokenArtReviewTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val sheetTag = "dow_token_art_review_sheet"

    @Test
    fun variantAssignmentIsDeterministicAndDistributed() {
        val locations = listOf(
            "colony", "grocery", "school", "library", "hospital", "police",
            "gas_station", "raxxon", "bandit_hideout", "ranger_station",
            "shelter", "diner",
        )
        // Stable for repeated calls with identical inputs.
        for (seed in listOf(42, -7, 1234567)) {
            for (loc in locations) {
                for (slot in 0..3) {
                    val first = zombieArtVariantFor(seed, loc, slot)
                    val second = zombieArtVariantFor(seed, loc, slot)
                    assertEquals("Variant must be stable", first, second)
                }
            }
        }
        // Every location cycles through all three artworks across consecutive slots.
        for (loc in locations) {
            val slotVariants = (0..2).map { zombieArtVariantFor(42, loc, it) }.toSet()
            assertEquals(
                "Slots at $loc should cover all three variants",
                DowZombieArtVariant.entries.toSet(),
                slotVariants,
            )
        }
        // Across locations/slots all variants appear, and locations vary their starting variant.
        val allVariants = locations.flatMap { loc -> (0..2).map { zombieArtVariantFor(42, loc, it) } }.toSet()
        assertEquals(DowZombieArtVariant.entries.toSet(), allVariants)
        val starts = locations.map { zombieArtVariantFor(42, it, 0) }.toSet()
        assertTrue("Different locations should start on varied artworks", starts.size >= 2)
        // Different session seeds shift the assignment somewhere.
        val seedA = locations.map { zombieArtVariantFor(42, it, 0) }
        val seedB = locations.map { zombieArtVariantFor(99, it, 0) }
        assertNotEquals(seedA, seedB)
    }

    @Test
    fun contactSheetRendersAllTokenArt() {
        AsyncDrawableBitmapCache.withSyncTestDecodeInRobolectric {
            composeTestRule.setContent {
                GuildHallTheme(darkTheme = true) {
                    TokenReviewSheet(sheetTag)
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag(sheetTag).assertIsDisplayed()
            val tags = buildList {
                DowZombieArtVariant.entries.forEach { variant ->
                    add("large_${variant.name}")
                    add("small18_${variant.name}")
                    add("tiny13_${variant.name}")
                    add("med22_${variant.name}")
                }
                add("large_BARRICADE")
                add("small18_BARRICADE")
                add("tiny10_BARRICADE")
                add("large22_BARRICADE")
            }
            for (tag in tags) {
                composeTestRule.onAllNodesWithTag(tag).assertCountEquals(1)
                composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            }
            composeTestRule.onAllNodesWithContentDescription("Frozen Stalker zombie token")
                .assertCountEquals(4)
            composeTestRule.onAllNodesWithContentDescription("Ravenous Biter zombie token")
                .assertCountEquals(4)
            composeTestRule.onAllNodesWithContentDescription("Hollow Runner zombie token")
                .assertCountEquals(4)
            composeTestRule.onAllNodesWithContentDescription("Barricade token")
                .assertCountEquals(4)

            composeTestRule.waitForIdle()
            val view = composeTestRule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            val largeTokenTags = DowZombieArtVariant.entries.map { "large_${it.name}" } + "large_BARRICADE"
            val tinyTokenTags = DowZombieArtVariant.entries.map { "tiny13_${it.name}" } + "tiny10_BARRICADE"
            for (tag in largeTokenTags + tinyTokenTags) {
                val rect = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
                val distinctColors = HashSet<Int>()
                val x0 = rect.left.toInt().coerceIn(0, bitmap.width - 1)
                val x1 = rect.right.toInt().coerceIn(x0 + 1, bitmap.width)
                val y0 = rect.top.toInt().coerceIn(0, bitmap.height - 1)
                val y1 = rect.bottom.toInt().coerceIn(y0 + 1, bitmap.height)
                val step = if (tag.startsWith("tiny")) 1 else 2
                for (y in y0 until y1 step step) {
                    for (x in x0 until x1 step step) {
                        distinctColors.add(bitmap.getPixel(x, y))
                    }
                }
                val minColors = if (tag.startsWith("tiny")) 6 else 10
                assertTrue(
                    "Expected rendered token bitmap art for $tag (>=$minColors distinct colors), got ${distinctColors.size}",
                    distinctColors.size >= minColors,
                )
            }
            val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
            val outFile = File(outDir, "dow_token_art_review.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            assertTrue("Screenshot was not written: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 0)
            println("DOW_TOKEN_ART_REVIEW screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
        }
    }
}

@Composable
private fun TokenReviewSheet(sheetTag: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF101720))
            .testTag(sheetTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "DEAD OF WINTER  ·  PUNCHBOARD TOKEN ART",
                    color = Color(0xFFE4EBF2),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                )
                Text(
                    text = "painted punchboard discs · 64dp presentation + map-scale readability",
                    color = Color(0xFF8FA1B3),
                    fontSize = 12.sp,
                )
            }

            // Large presentations.
            Row(
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DowZombieArtVariant.entries.forEach { variant ->
                    TokenShowcase(
                        label = variant.name.replace('_', ' '),
                        caption = "64dp",
                        chipColor = Color(0xFF1A2734),
                    ) {
                        DowZombieTokenArt(
                            variant = variant,
                            modifier = Modifier.testTag("large_${variant.name}"),
                            size = 64.dp,
                        )
                    }
                }
                TokenShowcase(
                    label = "BARRICADE",
                    caption = "64dp",
                    chipColor = Color(0xFF1A2734),
                ) {
                    DowBarricadeTokenArt(
                        modifier = Modifier.testTag("large_BARRICADE"),
                        size = 64.dp,
                    )
                }
            }

            // Standard map size (18dp) on dark tile chips.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                SectionLabel("MAP SCALE · 18dp")
                DowZombieArtVariant.entries.forEach { variant ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1C2A38)),
                            contentAlignment = Alignment.Center,
                        ) {
                            DowZombieTokenArt(
                                variant = variant,
                                modifier = Modifier.testTag("small18_${variant.name}"),
                                size = 18.dp,
                            )
                        }
                        Text(
                            text = variant.name.replace('_', ' '),
                            color = Color(0xFFC4D0DC),
                            fontSize = 11.sp,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C2A38)),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowBarricadeTokenArt(
                            modifier = Modifier.testTag("small18_BARRICADE"),
                            size = 18.dp,
                        )
                    }
                    Text("Barricade", color = Color(0xFFC4D0DC), fontSize = 11.sp)
                }
            }

            // Extremes: tiny map markers and slightly bigger tokens, on light and dark chips.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                SectionLabel("10dp / 13dp")
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C2A38)),
                    contentAlignment = Alignment.Center,
                ) {
                    DowBarricadeTokenArt(modifier = Modifier.testTag("tiny10_BARRICADE"), size = 10.dp)
                }
                DowZombieArtVariant.entries.forEach { variant ->
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C2A38)),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowZombieTokenArt(
                            variant = variant,
                            modifier = Modifier.testTag("tiny13_${variant.name}"),
                            size = 13.dp,
                        )
                    }
                }
                SectionLabel("22dp")
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1C2A38)),
                    contentAlignment = Alignment.Center,
                ) {
                    DowBarricadeTokenArt(modifier = Modifier.testTag("large22_BARRICADE"), size = 22.dp)
                }
                DowZombieArtVariant.entries.forEach { variant ->
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1C2A38)),
                        contentAlignment = Alignment.Center,
                    ) {
                        DowZombieTokenArt(
                            variant = variant,
                            modifier = Modifier.testTag("med22_${variant.name}"),
                            size = 22.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFF8FA1B3),
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
    )
}

@Composable
private fun TokenShowcase(
    label: String,
    caption: String,
    chipColor: Color,
    content: @Composable () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(78.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(chipColor),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
        Text(
            text = label,
            color = Color(0xFFE4EBF2),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Text(text = caption, color = Color(0xFF8FA1B3), fontSize = 9.sp)
    }
}
