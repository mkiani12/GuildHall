package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Compact 3D stacked physical Terraforming Mars project deck resting on the Tharsis tabletop.
 * Shows stepped parchment edge thickness proportional to remaining cards, an embossed mini
 * project card back with orbital Mars sphere, a page-curl corner fold, and live card counter.
 */
@Composable
fun MarsTabletopDeckStack(
    deckCount: Int,
    discardCount: Int,
    strings: MarsStringBundle,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val stackLayers = when {
        deckCount > 120 -> 4
        deckCount > 45 -> 3
        deckCount > 0 -> 2
        else -> 1
    }
    val stackScale = if (compact) 0.80f else 1f

    Box(
        modifier = modifier
            .size(width = 70.dp * stackScale, height = 96.dp * stackScale)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("mars_tabletop_deck_stack"),
        contentAlignment = Alignment.TopStart,
    ) {
        Box(
            modifier = Modifier
                .requiredSize(width = 70.dp, height = 96.dp)
                .graphicsLayer(
                    scaleX = stackScale,
                    scaleY = stackScale,
                    transformOrigin = TransformOrigin(0f, 0f),
                ),
            contentAlignment = Alignment.Center,
        ) {
            // Stepped parchment card-stock stack edges underneath top card
            for (layer in stackLayers downTo 1) {
                val offsetPx = (layer * 2).dp
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .offset(x = offsetPx, y = offsetPx)
                        .size(width = 58.dp, height = 82.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (layer % 2 == 0) MarsTokens.ParchmentEdgeShadow else MarsTokens.ParchmentFaceBottom,
                        )
                        .border(0.7.dp, MarsTokens.TrackCopperDark.copy(alpha = 0.7f), RoundedCornerShape(8.dp)),
                )
            }

            // Top embossed mini Project Card Back
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MarsTokens.CardBackDeepSpace,
                border = BorderStroke(1.3.dp, MarsTokens.TrackCopperLight),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(width = 58.dp, height = 82.dp),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Space-to-regolith backdrop + miniature orbital Mars medallion + parchment corner curl
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                listOf(MarsTokens.CardBackDeepSpace, MarsTokens.CardBackRegolith, MarsTokens.CardBackDeepSpace),
                            ),
                        )
                        // Inner copper rule
                        val inset = 3.dp.toPx()
                        drawRoundRect(
                            color = MarsTokens.CardBackEmblemGold.copy(alpha = 0.65f),
                            topLeft = Offset(inset, inset),
                            size = Size(size.width - inset * 2f, size.height - inset * 2f),
                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                            style = Stroke(width = 0.9.dp.toPx()),
                        )
                        // Subtle stars
                        listOf(
                            Offset(size.width * 0.22f, size.height * 0.24f),
                            Offset(size.width * 0.76f, size.height * 0.28f),
                            Offset(size.width * 0.25f, size.height * 0.72f),
                            Offset(size.width * 0.74f, size.height * 0.68f),
                        ).forEach { star ->
                            drawCircle(color = MarsTokens.ParchmentEdgeHighlight.copy(alpha = 0.7f), radius = 0.9.dp.toPx(), center = star)
                        }

                        // Orbital rings & Mars globe
                        val c = Offset(size.width * 0.5f, size.height * 0.45f)
                        val globeR = size.minDimension * 0.23f
                        rotate(-24f, pivot = c) {
                            drawOval(
                                color = MarsTokens.TrackCopperSheen.copy(alpha = 0.72f),
                                topLeft = Offset(c.x - globeR * 1.55f, c.y - globeR * 0.46f),
                                size = Size(globeR * 3.1f, globeR * 0.92f),
                                style = Stroke(width = 1.dp.toPx()),
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(MarsTokens.TrackCopperLight, MarsTokens.RegolithLight, MarsTokens.RegolithDark),
                                center = Offset(c.x - globeR * 0.25f, c.y - globeR * 0.25f),
                                radius = globeR * 1.35f,
                            ),
                            radius = globeR,
                            center = c,
                        )

                        // Top-right parchment page-curl fold corner
                        val curl = 11.dp.toPx()
                        val curlPath = Path().apply {
                            moveTo(size.width - curl, 0f)
                            lineTo(size.width, 0f)
                            lineTo(size.width, curl)
                            close()
                        }
                        drawPath(curlPath, color = MarsTokens.ParchmentFaceMid)
                        val foldShadow = Path().apply {
                            moveTo(size.width - curl, 0f)
                            lineTo(size.width - curl, curl)
                            lineTo(size.width, curl)
                            close()
                        }
                        drawPath(foldShadow, color = MarsTokens.ParchmentEdgeShadow.copy(alpha = 0.8f))
                    }

                    // Deck Count Copper Pill
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = MarsTokens.TrackCopperDark.copy(alpha = 0.94f),
                        border = BorderStroke(0.9.dp, MarsTokens.TrackCopperSheen),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp),
                    ) {
                        Text(
                            text = "$deckCount ${strings.deckStackLabel}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 7.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                        )
                    }
                }
            }

            // Small Discard Pile Counter Tag when discards exist
            if (discardCount > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MarsTokens.CardOuterBezel,
                    border = BorderStroke(1.dp, MarsTokens.TrackCopperMid),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 1.dp, bottom = 1.dp),
                ) {
                    Text(
                        text = "↺$discardCount",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.TrackCopperSheen,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

/**
 * Physical layered parchment card-stock stack base rendered underneath the active flipping card.
 */
@Composable
fun MarsParchmentStackBase(
    remainingCount: Int,
    modifier: Modifier = Modifier,
) {
    val layers = when {
        remainingCount > 24 -> 4
        remainingCount > 8 -> 3
        remainingCount > 1 -> 2
        else -> 1
    }
    Box(modifier = modifier) {
        for (idx in layers downTo 1) {
            val shift = (idx * 3).dp
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (idx % 2 == 0) MarsTokens.ParchmentEdgeShadow else MarsTokens.ParchmentFaceBottom,
                border = BorderStroke(1.dp, MarsTokens.TrackCopperDark.copy(alpha = 0.55f)),
                shadowElevation = (idx * 2).dp,
                modifier = Modifier
                    .fillMaxSize()
                    .offset(x = shift, y = shift),
            ) {}
        }
    }
}

/**
 * Authentic physical Terraforming Mars Project Card Back.
 * Features deep-space obsidian and Martian regolith tones, beveled copper corner filigree,
 * starfield, glowing Mars planet with triple orbital arcs, and authentic bilingual title plates.
 */
@Composable
fun MarsProjectCardBackFace(
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MarsTokens.CardOuterBezel,
        border = BorderStroke(2.dp, MarsTokens.TrackCopperLight),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(max = 286.dp)
            .aspectRatio(0.71f),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            MarsTokens.CardBackDeepSpace,
                            MarsTokens.CardBackRegolith,
                            MarsTokens.CardBackDeepSpace,
                        ),
                    ),
                ),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val inset = 8.dp.toPx()
                val innerInset = 13.dp.toPx()
                // Double metallic copper border
                drawRoundRect(
                    color = MarsTokens.TrackCopperMid,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx()),
                )
                drawRoundRect(
                    color = MarsTokens.TrackCopperSheen.copy(alpha = 0.5f),
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(size.width - innerInset * 2f, size.height - innerInset * 2f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 0.9.dp.toPx()),
                )

                // Starfield accents
                val starOffsets = listOf(
                    0.18f to 0.22f, 0.80f to 0.20f, 0.16f to 0.42f, 0.84f to 0.45f,
                    0.22f to 0.72f, 0.78f to 0.76f, 0.35f to 0.16f, 0.65f to 0.82f,
                )
                starOffsets.forEachIndexed { idx, (fx, fy) ->
                    drawCircle(
                        color = MarsTokens.ParchmentEdgeHighlight.copy(alpha = if (idx % 2 == 0) 0.75f else 0.45f),
                        radius = if (idx % 3 == 0) 1.6.dp.toPx() else 1.1.dp.toPx(),
                        center = Offset(size.width * fx, size.height * fy),
                    )
                }

                // Glowing Mars Sphere & Triple Copper Orbital Ellipses
                val center = Offset(size.width * 0.5f, size.height * 0.48f)
                val planetR = size.minDimension * 0.23f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MarsTokens.TrackCopperLight.copy(alpha = 0.45f),
                            MarsTokens.RegolithLight.copy(alpha = 0.15f),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = planetR * 1.9f,
                    ),
                    radius = planetR * 1.9f,
                    center = center,
                )

                listOf(-26f to 1.65f, 18f to 1.45f, -64f to 1.28f).forEach { (deg, rxMult) ->
                    rotate(deg, pivot = center) {
                        drawOval(
                            color = MarsTokens.CardBackEmblemGold.copy(alpha = 0.65f),
                            topLeft = Offset(center.x - planetR * rxMult, center.y - planetR * 0.44f),
                            size = Size(planetR * rxMult * 2f, planetR * 0.88f),
                            style = Stroke(width = 1.2.dp.toPx()),
                        )
                    }
                }

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MarsTokens.TrackCopperSheen,
                            MarsTokens.RegolithLight,
                            MarsTokens.RegolithDark,
                        ),
                        center = Offset(center.x - planetR * 0.28f, center.y - planetR * 0.28f),
                        radius = planetR * 1.4f,
                    ),
                    radius = planetR,
                    center = center,
                )
                drawCircle(
                    color = MarsTokens.TrackCopperSheen.copy(alpha = 0.7f),
                    radius = planetR,
                    center = center,
                    style = Stroke(width = 1.4.dp.toPx()),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = MarsTokens.TrackCopperDark.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MarsTokens.TrackCopperSheen),
                ) {
                    Text(
                        text = if (isPersian) "کارت پروژه" else "PROJECT CARD",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.2.sp,
                        color = MarsTokens.ParchmentEdgeHighlight,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = if (isPersian) "زمینی‌سازی مریخ" else "TERRAFORMING",
                        fontFamily = MarsTokens.displayFont(isPersian),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.TrackCopperSheen,
                        textAlign = TextAlign.Center,
                    )
                    if (!isPersian) {
                        Text(
                            text = "MARS",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 3.sp,
                            color = MarsTokens.ParchmentEdgeHighlight,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Authentic parchment-stock Terraforming Mars Project Card Front rendered inside the Deck Browser.
 * Procedurally renders warm aged parchment paper grain, sepia speckles, and copper inner rules
 * behind the official category bar, cost badge, tags, card art, iconography, rules text, and VP globe.
 */
@Composable
fun MarsParchmentDeckCardFace(
    card: MarsCardSpec,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val catColor = MarsTokens.categoryColor(card.category)
    val grainSeeds = remember(card.number) {
        (0..22).map { i ->
            val h1 = ((card.number * 73 + i * 37) % 97) / 97f
            val h2 = ((card.number * 41 + i * 83) % 89) / 89f
            val len = 0.05f + ((card.number + i * 19) % 10) * 0.014f
            Triple(h1, h2, len)
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MarsTokens.CardOuterBezel,
        border = BorderStroke(2.dp, MarsTokens.TrackCopperLight),
        shadowElevation = 8.dp,
        modifier = modifier
            .widthIn(max = 286.dp)
            .aspectRatio(0.71f)
            .testTag("mars_deck_card_${card.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            // Procedural Aged Parchment Stock & Subtle Paper Fiber Texture
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            MarsTokens.ParchmentFaceTop,
                            MarsTokens.ParchmentFaceMid,
                            MarsTokens.ParchmentFaceBottom,
                        ),
                    ),
                )
                // Edge aged vignette
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.Transparent, MarsTokens.ParchmentEdgeShadow.copy(alpha = 0.28f)),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.maxDimension * 0.72f,
                    ),
                )
                // Subtle parchment fibers & sepia speckles
                grainSeeds.forEachIndexed { idx, (fx, fy, len) ->
                    val start = Offset(size.width * fx, size.height * fy)
                    if (idx % 3 == 0) {
                        drawCircle(
                            color = MarsTokens.ParchmentFiberInk.copy(alpha = 0.14f),
                            radius = 1.2.dp.toPx(),
                            center = start,
                        )
                    } else {
                        drawLine(
                            color = MarsTokens.ParchmentFiberInk.copy(alpha = 0.10f),
                            start = start,
                            end = Offset((start.x + size.width * len).coerceAtMost(size.width), start.y + (if (idx % 2 == 0) 2f else -2f)),
                            strokeWidth = 0.8.dp.toPx(),
                        )
                    }
                }
                // Inner copper archival frame rule
                val ruleInset = 4.dp.toPx()
                drawRoundRect(
                    color = MarsTokens.TrackCopperDark.copy(alpha = 0.30f),
                    topLeft = Offset(ruleInset, ruleInset),
                    size = Size(size.width - ruleInset * 2f, size.height - ruleInset * 2f),
                    cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Official Colored Category Header Bar + Cost Coin + Tag Medallions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.86f))))
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MarsOfficialCostBadge(cost = card.cost, size = 30.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "#${card.number.toString().padStart(3, '0')}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                        )
                        Text(
                            text = MarsTokens.categoryLabel(card.category, isPersian),
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.ParchmentEdgeHighlight.copy(alpha = 0.88f),
                            maxLines = 1,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        card.tags.take(3).forEach { tag ->
                            MarsOfficialTagMedallion(tag = tag, size = 22.dp)
                        }
                    }
                }

                // 2. Title + Framed Illustration + Requirement Banner
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = card.name(isPersian).uppercase(),
                        fontFamily = MarsTokens.displayFont(isPersian),
                        fontSize = 13.5.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.CardInkDark,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(82.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .border(1.2.dp, MarsTokens.TrackCopperDark.copy(alpha = 0.75f), RoundedCornerShape(7.dp)),
                    ) {
                        Image(
                            painter = painterResource(id = cardArtworkRes(card)),
                            contentDescription = card.name(isPersian),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        val reqText = formatRequirementLabel(card.requirement, isPersian)
                        if (reqText.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MarsTokens.RequirementMetGold,
                                border = BorderStroke(1.dp, MarsTokens.TrackCopperDark),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(5.dp),
                            ) {
                                Text(
                                    text = reqText,
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.CardInkDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }

                // 3. Official Board-Game Effect Icons (Brown Production Box & Resource Cubes)
                CardIconographyStrip(
                    card = card,
                    compact = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                )

                // 4. Rules Effect Text + Italicized Story Quote
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = card.summary(isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MarsTokens.CardInkDark,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Text(
                        text = cardStoryQuote(card.id, card.tags, isPersian),
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 9.sp,
                        lineHeight = 11.5.sp,
                        fontStyle = FontStyle.Italic,
                        color = MarsTokens.CardInkSepiaMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // 5. Parchment Footer Bar + Official Mars-Globe VP Medallion
                HorizontalDivider(color = MarsTokens.ParchmentEdgeShadow, thickness = 1.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MarsTokens.ParchmentFaceBottom.copy(alpha = 0.85f))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (card.corporateEra) {
                            if (isPersian) "عصر شرکت‌ها" else "CORPORATE ERA"
                        } else {
                            if (isPersian) "مجموعه پایه" else "BASE GAME"
                        },
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarsTokens.CardInkSepiaMuted,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    MarsOfficialVpMedallion(
                        vpText = formatVpBadge(card.vpFormula),
                        compact = false,
                    )
                }
            }
        }
    }
}
