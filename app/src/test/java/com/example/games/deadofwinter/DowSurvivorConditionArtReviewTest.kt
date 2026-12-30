package com.example.games.deadofwinter

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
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
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.GuildHallTheme
import com.example.core.ui.AsyncDrawableBitmapCache
import com.example.games.deadofwinter.ui.components.DowBleedArt
import com.example.games.deadofwinter.ui.components.DowFrostbiteArt
import java.io.File
import java.io.FileOutputStream
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w900dp-h390dp-land-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DowSurvivorConditionArtReviewTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    private val sheetTag = "dow_condition_art_review_sheet"

    @Test
    fun contactSheetRendersConditionArtAtAllSizes() {
        AsyncDrawableBitmapCache.withSyncTestDecodeInRobolectric {
            composeTestRule.setContent {
                GuildHallTheme(darkTheme = true) {
                    ConditionArtReviewSheet(sheetTag)
                }
            }
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithTag(sheetTag).assertIsDisplayed()

            val cardTags = listOf(
                "bleed_16", "bleed_28", "bleed_48",
                "frostbite_16", "frostbite_28", "frostbite_48",
                "parchment_bleed_20", "parchment_bleed_32",
                "parchment_frostbite_20", "parchment_frostbite_32",
            )
            for (tag in cardTags) {
                composeTestRule.onAllNodesWithTag(tag).assertCountEquals(1)
                composeTestRule.onNodeWithTag(tag).assertIsDisplayed()
            }
            // 3 dark-card sizes + 2 parchment checks for each condition.
            composeTestRule.onAllNodesWithContentDescription("Bleeding wound token").assertCountEquals(5)
            composeTestRule.onAllNodesWithContentDescription("Frostbite token").assertCountEquals(5)

            composeTestRule.waitForIdle()
            val view = composeTestRule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            for (tag in listOf("bleed_48", "frostbite_48", "bleed_16", "frostbite_16")) {
                val rect = composeTestRule.onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
                val distinctColors = HashSet<Int>()
                val x0 = rect.left.toInt().coerceIn(0, bitmap.width - 1)
                val x1 = rect.right.toInt().coerceIn(x0 + 1, bitmap.width)
                val y0 = rect.top.toInt().coerceIn(0, bitmap.height - 1)
                val y1 = rect.bottom.toInt().coerceIn(y0 + 1, bitmap.height)
                val step = if (tag.endsWith("_16")) 1 else 2
                for (y in y0 until y1 step step) {
                    for (x in x0 until x1 step step) {
                        distinctColors.add(bitmap.getPixel(x, y))
                    }
                }
                val minColors = if (tag.endsWith("_16")) 6 else 10
                assertTrue(
                    "Expected rendered condition token bitmap art for $tag (>=$minColors distinct colors), got ${distinctColors.size}",
                    distinctColors.size >= minColors,
                )
            }
            val outDir = File(System.getProperty("user.dir"), "build/screenshots").apply { mkdirs() }
            val outFile = File(outDir, "dow_condition_art_review.png")
            FileOutputStream(outFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }
            assertTrue("Screenshot was not written: ${outFile.absolutePath}", outFile.exists() && outFile.length() > 0)
            println("DOW_CONDITION_ART_REVIEW screenshot=${outFile.absolutePath} size=${view.width}x${view.height}")
        }
    }
}

private val DarkCard = Color(0xFF232C37)
private val CardHeader = Color(0xFF2D3C4E)
private val CardInset = Color(0xFF1A2532)
private val CardInsetEdge = Color(0xFF3A4B5D)
private val SheetInk = Color(0xFFE8EFF6)
private val SheetMuted = Color(0xFF93A6B8)
private val SheetBrass = Color(0xFFE7B842)
private val BleedAccent = DeadOfWinterPalette.BiohazardCrimson
private val FrostAccent = DeadOfWinterPalette.FrostbiteCyan

@Composable
private fun ConditionArtReviewSheet(sheetTag: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeadOfWinterPalette.FrostTableNight)
            .testTag(sheetTag),
    ) {
        ProvideTextStyle(MaterialTheme.typography.bodySmall.copy(lineHeight = 12.sp)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "DEAD OF WINTER  ·  SURVIVOR CONDITION ART REVIEW",
                            color = SheetInk,
                            fontSize = 16.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp,
                        )
                        Text(
                            text = "Generated round punchboard status tokens · ivory disc, beveled rim, gloss & shadow · circular masked",
                            color = SheetMuted,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(CardInset)
                            .border(1.dp, SheetBrass.copy(alpha = 0.5f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "16dp  ·  28dp  ·  48dp",
                            color = SheetBrass,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    DarkSurvivorCardReviewPanel(
                        modifier = Modifier
                            .weight(1.6f)
                            .fillMaxWidth(),
                    )
                    ParchmentContrastPanel(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
private fun DarkSurvivorCardReviewPanel(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DarkCard)
            .border(
                BorderStroke(1.5.dp, SheetBrass.copy(alpha = 0.52f)),
                RoundedCornerShape(16.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardHeader)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(SheetBrass),
                )
                Text(
                    text = "SURVIVOR CARD  ·  PUNCHBOARD CONDITION TOKENS",
                    color = SheetBrass,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
            }
            Text(
                text = "DARK CARD STOCK",
                color = Color(0xFF9FB2C4),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "CONDITION",
                    color = SheetMuted,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.width(152.dp),
                )
                listOf("16dp", "28dp", "48dp").forEach { label ->
                    Text(
                        text = label,
                        color = SheetMuted,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }

            ConditionSpecimenRow(
                name = "BLEED",
                subtitle = "WOUND  ·  CRIMSON DROP",
                note = "Skull cutout & splatter",
                accent = BleedAccent,
                tagPrefix = "bleed",
            ) { tag, sizeDp ->
                DowBleedArt(
                    modifier = Modifier.testTag(tag),
                    size = sizeDp,
                )
            }

            ConditionSpecimenRow(
                name = "FROSTBITE",
                subtitle = "FREEZING  ·  NAVY CRYSTAL",
                note = "Ice veins & jewel core",
                accent = FrostAccent,
                tagPrefix = "frostbite",
            ) { tag, sizeDp ->
                DowFrostbiteArt(
                    modifier = Modifier.testTag(tag),
                    size = sizeDp,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "AGE 2+  ·  30 MIN  ·  2–5 PLAYERS",
                    color = Color(0xFF6F8498),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "Round token stays readable 14dp → 48dp · transparent outside the disc",
                    color = Color(0xFF6F8498),
                    fontSize = 8.sp,
                )
            }
        }
    }
}

@Composable
private fun ConditionSpecimenRow(
    name: String,
    subtitle: String,
    note: String,
    accent: Color,
    tagPrefix: String,
    art: @Composable (tag: String, sizeDp: androidx.compose.ui.unit.Dp) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier = Modifier.width(152.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(accent),
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = name,
                    color = SheetInk,
                    fontSize = 13.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = subtitle,
                    color = accent,
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
                Text(
                    text = note,
                    color = Color(0xFF8296A9),
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                )
            }
        }
        SpecimenCell(tag = "${tagPrefix}_16", sizeDp = 16.dp, art = art)
        SpecimenCell(tag = "${tagPrefix}_28", sizeDp = 28.dp, art = art)
        SpecimenCell(tag = "${tagPrefix}_48", sizeDp = 48.dp, art = art)
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.SpecimenCell(
    tag: String,
    sizeDp: androidx.compose.ui.unit.Dp,
    art: @Composable (tag: String, sizeDp: androidx.compose.ui.unit.Dp) -> Unit,
) {
    Box(
        modifier = Modifier
            .weight(1f)
            .padding(horizontal = 4.dp)
            .height(84.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(CardInset)
            .border(1.dp, CardInsetEdge, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        art(tag, sizeDp)
    }
}

@Composable
private fun ParchmentContrastPanel(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DeadOfWinterPalette.SnowdriftPaper)
            .border(
                BorderStroke(1.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
                RoundedCornerShape(16.dp),
            ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(CardHeader)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(BleedAccent),
                )
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(FrostAccent),
                )
                Text(
                    text = "PARCHMENT CHECK",
                    color = SheetBrass,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp,
                )
            }
            Text(
                text = "LIGHT CARD STOCK",
                color = Color(0xFF9FB2C4),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ParchmentConditionRow(
                label = "Bleeding wound",
                caption = "ivory field + crimson print hold on warm paper",
                accent = Color(0xFF7D1919),
                size20Tag = "parchment_bleed_20",
                size32Tag = "parchment_bleed_32",
            ) { tag, sizeDp ->
                DowBleedArt(modifier = Modifier.testTag(tag), size = sizeDp)
            }
            ParchmentConditionRow(
                label = "Frostbite",
                caption = "navy crystal print reads clearly on parchment",
                accent = DeadOfWinterPalette.FrostbiteDeep,
                size20Tag = "parchment_frostbite_20",
                size32Tag = "parchment_frostbite_32",
            ) { tag, sizeDp ->
                DowFrostbiteArt(modifier = Modifier.testTag(tag), size = sizeDp)
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.45f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = "TOKEN PRINT CHECK",
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                )
                Text(
                    text = "Round punchboard tokens replace generic heart / snowflake Material glyphs in survivor wound sockets and card summaries.",
                    color = DeadOfWinterPalette.WeatheredInk,
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                )
            }
        }
    }
}

@Composable
private fun ParchmentConditionRow(
    label: String,
    caption: String,
    accent: Color,
    size20Tag: String,
    size32Tag: String,
    art: @Composable (tag: String, sizeDp: androidx.compose.ui.unit.Dp) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE4DED0)),
            contentAlignment = Alignment.Center,
        ) {
            art(size20Tag, 20.dp)
        }
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE4DED0)),
            contentAlignment = Alignment.Center,
        ) {
            art(size32Tag, 32.dp)
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = label,
                color = accent,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 0.4.sp,
            )
            Text(
                text = caption,
                color = DeadOfWinterPalette.WeatheredInkMuted,
                fontSize = 9.sp,
                lineHeight = 12.sp,
            )
        }
    }
}
