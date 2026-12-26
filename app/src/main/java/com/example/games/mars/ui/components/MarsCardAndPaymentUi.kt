package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.example.core.theme.BurnishedGold
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.BeveledLacquerCtaButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.audio.rememberBoardHaptics
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPayment
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

// Authentic physical Terraforming Mars card stock colors (light brushed parchment/platinum face)
private val CardFaceLightTop = MarsPalette.Ivory_FFF1EDE4
private val CardFaceLightBottom = MarsPalette.Ivory_FFDCD3C4
private val CardInkPrimary = MarsPalette.Navy_FF181A1E
private val CardInkMuted = MarsPalette.Navy_FF474B54
private val CardOuterFrame = MarsPalette.Navy_FF1D2028

/**
 * Authentic Tabletop Terraforming Mars Project Card.
 * Faithfully mirrors the physical board game card layout:
 * - Brushed off-white/platinum card face inside a dark beveled tabletop frame
 * - Official octagonal gold M€ price coin top-left + official circular Tag Medallions top-right
 * - Authentic Blue / Green / Red header bar + Global Requirement yellow/orange ribbon
 * - Framed thematic Martian card illustration artwork strip
 * - Official brown-bordered Production Box & square Resource / Parameter iconography
 * - Italicized Martian flavor/story quote + round Mars-globe VP medallion bottom-right
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsProjectCardTile(
    card: MarsCardSpec,
    effectiveCost: Int,
    canPlay: Boolean,
    reasonLabel: String,
    isSelected: Boolean,
    isPersian: Boolean,
    storedResourceCount: Int = 0,
    requirementMet: Boolean = true,
    fillWidth: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val catColor = MarsTokens.categoryColor(card.category)
    val frameColor = when {
        isSelected -> MarsTokens.CopperBright
        canPlay -> MarsTokens.CopperPrimary
        else -> CardOuterFrame
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = CardOuterFrame,
        border = BorderStroke(if (isSelected) 2.5.dp else 1.4.dp, frameColor),
        shadowElevation = if (isSelected) 10.dp else 4.dp,
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(180.dp))
            .height(234.dp)
            .testTag("mars_card_${card.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(CardFaceLightTop, CardFaceLightBottom))),
        ) {
            // 1. Official Colored Category Header Bar + Octagonal Gold M€ Cost Coin + Circular Tags
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.86f))),
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        MarsOfficialCostBadge(
                            cost = effectiveCost,
                            isDiscounted = effectiveCost < card.cost,
                            size = 26.dp,
                        )
                        Text(
                            text = MarsTokens.cardNumberTag(card),
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        card.tags.take(3).forEach { tag ->
                            MarsOfficialTagMedallion(tag = tag, size = 20.dp)
                        }
                    }
                }
            }

            // 2. Card Title + Requirement Ribbon + Framed Board-Game Artwork Window
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = card.name(isPersian).uppercase(),
                    fontFamily = MarsTokens.displayFont(isPersian),
                    fontSize = 10.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = CardInkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                // Framed Martian Illustration Window (with overlaid requirement ribbon if present)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .border(1.dp, MarsPalette.Sepia_FF423A30, RoundedCornerShape(5.dp)),
                ) {
                    AsyncDrawableImage(
                        resId = cardArtworkRes(card),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = MarsPalette.Sepia_FF423A30,
                        modifier = Modifier.fillMaxSize(),
                    )
                    val reqText = formatRequirementLabel(card.requirement, isPersian)
                    if (reqText.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(3.dp),
                            color = if (requirementMet) MarsPalette.Gold_FFF6C84C else MarsPalette.Amber_FFE57A35,
                            border = BorderStroke(0.9.dp, MarsPalette.Amber_FF2E1605),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(3.dp),
                        ) {
                            Text(
                                text = reqText,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 7.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsPalette.Amber_FF1A0E04,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
            }

            // 3. Official Board-Game Iconography Strip (Brown Production Box + Immediate Cubes/Parameters)
            CardIconographyStrip(
                card = card,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp),
            )

            // 4. Rules Effect Text + Italicized Story Quote
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card.summary(isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 9.sp,
                    lineHeight = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CardInkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = cardStoryQuote(card.id, card.tags, isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 7.5.sp,
                    lineHeight = 9.5.sp,
                    fontStyle = FontStyle.Italic,
                    color = CardInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 5. Card Footer Strip: Playable / Stored / Reason + Official Mars-Globe VP Medallion
            HorizontalDivider(color = MarsPalette.Sepia_FFABA191, thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MarsPalette.Sepia_FFD3C9B9)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (storedResourceCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = MarsPalette.Jade_FF1B5E32,
                        ) {
                            Text(
                                text = "● $storedResourceCount",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                            )
                        }
                    } else if (!canPlay && reasonLabel.isNotBlank()) {
                        Text(
                            text = reasonLabel,
                            fontFamily = MarsTokens.bodyFont(isPersian),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsPalette.Crimson_FFB3261E,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else if (canPlay) {
                        Text(
                            text = if (isPersian) "قابل اجرا" else "PLAYABLE",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsPalette.Jade_FF176B38,
                            maxLines = 1,
                            softWrap = false,
                        )
                    } else {
                        Text(
                            text = MarsTokens.categoryLabel(card.category, isPersian),
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = CardInkMuted,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }

                MarsOfficialVpMedallion(
                    vpText = formatVpBadge(card.vpFormula),
                    compact = true,
                )
            }
        }
    }
}

/**
 * Full-width authentic tabletop card row used in Corporation Setup & Research Drafting / Buying.
 * Displays the authentic physical card stock, octagonal gold M€ coin, circular Tag Medallions,
 * framed Martian illustration thumbnail, brown Production Box, immediate icons, story quote,
 * and Mars-globe VP medallion with collision-proof header spacing.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsWideSelectableCard(
    card: MarsCardSpec,
    effectiveCost: Int,
    isSelected: Boolean,
    isPersian: Boolean,
    strings: MarsStringBundle,
    badgeText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cardTestTag: String = "mars_card_${card.id}",
) {
    val catColor = MarsTokens.categoryColor(card.category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardOuterFrame,
        border = BorderStroke(
            width = if (isSelected) 2.4.dp else 1.2.dp,
            color = if (isSelected) MarsTokens.CopperBright else MarsPalette.Navy_FF3E4656,
        ),
        shadowElevation = if (isSelected) 8.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(cardTestTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.verticalGradient(listOf(CardFaceLightTop, CardFaceLightBottom))),
        ) {
            // Authentic Colored Top Header (Collision-proof weight + spacedBy)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.85f))))
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    MarsOfficialCostBadge(
                        cost = effectiveCost,
                        isDiscounted = effectiveCost < card.cost,
                        size = 29.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.name(isPersian).uppercase(),
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${MarsTokens.cardNumberTag(card)} · ${MarsTokens.categoryLabel(card.category, isPersian)}",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.5.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    card.tags.forEach { tag ->
                        MarsOfficialTagMedallion(tag = tag, size = 22.dp)
                    }
                }
            }

            // Card Body: Framed Martian Illustration Thumbnail + Requirement + Brown Prod Box + Rules + Story Quote
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    // Authentic Framed Card Artwork Window
                    AsyncDrawableImage(
                        resId = cardArtworkRes(card),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholderColor = MarsPalette.Sepia_FF423A30,
                        modifier = Modifier
                            .width(72.dp)
                            .height(54.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.1.dp, MarsPalette.Sepia_FF423A30, RoundedCornerShape(6.dp)),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val reqText = formatRequirementLabel(card.requirement, isPersian)
                        if (reqText.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = MarsPalette.Gold_FFF6C84C,
                                border = BorderStroke(1.dp, MarsPalette.Amber_FF3A1E08),
                            ) {
                                Text(
                                    text = reqText,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsPalette.Amber_FF1C1005,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                                )
                            }
                        }

                        CardIconographyStrip(card = card, compact = false)

                        Text(
                            text = card.summary(isPersian),
                            fontFamily = MarsTokens.bodyFont(isPersian),
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = CardInkPrimary,
                        )
                    }
                }

                Text(
                    text = cardStoryQuote(card.id, card.tags, isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 9.5.sp,
                    lineHeight = 12.5.sp,
                    fontStyle = FontStyle.Italic,
                    color = CardInkMuted,
                )

                // Footer Row: Select Status Pill + Official Mars-Globe VP Medallion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isSelected) MarsTokens.CopperPrimary else MarsPalette.Navy_FF282D38,
                            border = BorderStroke(1.dp, if (isSelected) MarsPalette.Amber_FF261406 else MarsPalette.Cobalt_FF4A5468),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                if (isSelected) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = MarsPalette.Amber_FF140B06, modifier = Modifier.size(13.dp))
                                }
                                Text(
                                    text = badgeText,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isSelected) MarsPalette.Amber_FF140B06 else Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    MarsOfficialVpMedallion(
                        vpText = formatVpBadge(card.vpFormula),
                        compact = false,
                    )
                }
            }
        }
    }
}

/**
 * Renders the authentic board game effect icons for a card:
 * - Brown Production Box containing resource cubes with +/- counts
 * - Immediate Resource Cubes, Thermometers, Oxygen Badges, Ocean/City/Greenery Hexes, TR Globes
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CardIconographyStrip(
    card: MarsCardSpec,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val prodDeltas = remember(card.id) {
        listOf(
            MarsResourceType.MC to card.productionDelta.mc,
            MarsResourceType.STEEL to card.productionDelta.steel,
            MarsResourceType.TITANIUM to card.productionDelta.titanium,
            MarsResourceType.PLANTS to card.productionDelta.plants,
            MarsResourceType.ENERGY to card.productionDelta.energy,
            MarsResourceType.HEAT to card.productionDelta.heat,
        ).filter { it.second != 0 }
    }
    val resDeltas = remember(card.id) {
        listOf(
            MarsResourceType.MC to card.resourceDelta.mc,
            MarsResourceType.STEEL to card.resourceDelta.steel,
            MarsResourceType.TITANIUM to card.resourceDelta.titanium,
            MarsResourceType.PLANTS to card.resourceDelta.plants,
            MarsResourceType.ENERGY to card.resourceDelta.energy,
            MarsResourceType.HEAT to card.resourceDelta.heat,
        ).filter { it.second != 0 }
    }
    val hasGlobal = card.tempSteps > 0 || card.oxygenSteps > 0 || card.oceanCount > 0 || card.trDelta > 0 || card.placeTile != null
    if (prodDeltas.isEmpty() && resDeltas.isEmpty() && !hasGlobal) return

    val iconSize = if (compact) 15.dp else 19.dp
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (prodDeltas.isNotEmpty()) {
            MarsBoardProductionBox {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    prodDeltas.take(if (compact) 3 else 6).forEach { (resType, delta) ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = if (delta > 0) "+$delta" else "$delta",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = if (compact) 8.5.sp else 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (delta > 0) MarsPalette.Gold_FFFFE59E else MarsPalette.Crimson_FFFF9C8A,
                                maxLines = 1,
                                softWrap = false,
                            )
                            MarsOfficialResourceCube(type = resType, size = iconSize)
                        }
                    }
                }
            }
        }

        resDeltas.take(if (compact) 2 else 5).forEach { (resType, delta) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(MarsPalette.Stone_FFCFC6B8)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (delta > 0) "+$delta" else "$delta",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = if (compact) 8.5.sp else 10.sp,
                    fontWeight = FontWeight.Black,
                    color = CardInkPrimary,
                    maxLines = 1,
                    softWrap = false,
                )
                MarsOfficialResourceCube(type = resType, size = iconSize)
            }
        }

        if (card.tempSteps > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.tempSteps}", fontFamily = MarsTokens.telemetryMonoFont(), fontSize = 9.sp, fontWeight = FontWeight.Black, color = MarsPalette.Crimson_FFC2321B, maxLines = 1, softWrap = false)
                MarsThermometerIcon(size = iconSize)
            }
        }
        if (card.oxygenSteps > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.oxygenSteps}", fontFamily = MarsTokens.telemetryMonoFont(), fontSize = 9.sp, fontWeight = FontWeight.Black, color = MarsPalette.Jade_FF156E39, maxLines = 1, softWrap = false)
                MarsOxygenBadgeIcon(size = iconSize)
            }
        }
        if (card.oceanCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.oceanCount}", fontFamily = MarsTokens.telemetryMonoFont(), fontSize = 9.sp, fontWeight = FontWeight.Black, color = MarsPalette.Cobalt_FF15629E, maxLines = 1, softWrap = false)
                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = iconSize)
            }
        }
        if (card.trDelta > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.trDelta}", fontFamily = MarsTokens.telemetryMonoFont(), fontSize = 9.sp, fontWeight = FontWeight.Black, color = MarsPalette.Amber_FF8C4914, maxLines = 1, softWrap = false)
                MarsTrGlobeIcon(size = iconSize)
            }
        }
        card.placeTile?.let { tile ->
            MarsMiniHexTileIcon(tileType = tile, size = iconSize)
        }
    }
}

fun formatVpBadge(formula: MarsVpFormula?): String = when (formula) {
    null -> ""
    is MarsVpFormula.Fixed -> "${formula.vp} VP"
    is MarsVpFormula.PerCardResource -> "${formula.vpEach}/${formula.perResources}●"
    is MarsVpFormula.PerTag -> "1/${formula.tag.name.take(3)}"
    is MarsVpFormula.PerCityOnMars -> "1/3 City"
    MarsVpFormula.CapitalOceans -> "1/Ocean"
    MarsVpFormula.CommercialDistrictCities -> "1/City"
    MarsVpFormula.SearchForLifeThreeVp -> "3 VP*"
}

/**
 * Authentic Card Inspector & Payment Allocator Dialog.
 * Displays the complete physical card face (including framed illustration art, official icons,
 * brown Production Box, and story quote) plus Steel / Titanium / Helion Heat / M€ payment controls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsPaymentAllocatorDialog(
    state: MarsMatchState,
    player: MarsPlayerState,
    card: MarsCardSpec,
    strings: MarsStringBundle,
    onConfirm: (MarsPayment) -> Unit,
    onDismiss: () -> Unit,
) {
    val playability = remember(state, player, card) {
        MarsRulesEngine.evaluateCardPlayability(state, player, card)
    }
    val haptics = rememberBoardHaptics()
    val allowSteel = MarsTag.BUILDING in card.tags
    val allowTitanium = MarsTag.SPACE in card.tags
    val allowHeat = player.corporationId == MarsCorpCatalog.HELION
    val allowPsychrophiles = MarsTag.PLANT in card.tags
    val availPsychrophiles = MarsRulesEngine.psychrophilesAvailable(player, allowPsychrophiles)
    val steelVal = MarsRulesEngine.steelValue(player)
    val tiVal = MarsRulesEngine.titaniumValue(player)
    val catColor = MarsTokens.categoryColor(card.category)

    var steelUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.steel) }
    var tiUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.titanium) }
    var heatUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.heat) }
    var microbesUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.psychrophilesMicrobes) }

    val nonMcCovered = steelUsed * steelVal + tiUsed * tiVal + heatUsed + microbesUsed * 2
    val mcNeeded = (playability.effectiveCost - nonMcCovered).coerceAtLeast(0)
    val canConfirm = playability.canPlay &&
        mcNeeded <= player.resources.mc &&
        MarsRulesEngine.paymentCoversCost(
            player,
            MarsPayment(
                mc = mcNeeded,
                steel = steelUsed,
                titanium = tiUsed,
                heat = heatUsed,
                psychrophilesMicrobes = microbesUsed,
            ),
            playability.effectiveCost,
            allowSteel,
            allowTitanium,
            allowPsychrophiles,
        )

    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp)
                .testTag("mars_payment_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Authentic Card Preview Header (Collision-proof spacing)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.80f))))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            MarsOfficialCostBadge(
                                cost = playability.effectiveCost,
                                isDiscounted = playability.effectiveCost < card.cost,
                                size = 33.dp,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.name(strings.isPersian).uppercase(),
                                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${MarsTokens.cardNumberTag(card)} · ${MarsTokens.categoryLabel(card.category, strings.isPersian)}",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.sp,
                                    color = Color.White.copy(alpha = 0.88f),
                                    maxLines = 1,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancelBtn, tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Authentic Card Face Box (Light Stock + Framed Art + Official Icons + Story Quote)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardFaceLightTop,
                        border = BorderStroke(1.2.dp, MarsTokens.CopperDeep),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(11.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Framed Card Illustration Artwork Banner
                            AsyncDrawableImage(
                                resId = cardArtworkRes(card),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                placeholderColor = MarsPalette.Sepia_FF423A30,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(84.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .border(1.2.dp, MarsPalette.Sepia_FF423A30, RoundedCornerShape(8.dp)),
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    card.tags.forEach { tag ->
                                        MarsOfficialTagMedallion(tag = tag, size = 24.dp)
                                    }
                                }
                                val reqText = formatRequirementLabel(card.requirement, strings.isPersian)
                                if (reqText.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (playability.canPlay) MarsPalette.Gold_FFF6C84C else MarsPalette.Amber_FFE57A35,
                                        border = BorderStroke(1.dp, MarsPalette.Amber_FF3A1E08),
                                    ) {
                                        Text(
                                            text = reqText,
                                            fontFamily = MarsTokens.telemetryMonoFont(),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MarsPalette.Amber_FF1C1005,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }

                            CardIconographyStrip(card = card, compact = false)

                            Text(
                                text = card.summary(strings.isPersian),
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CardInkPrimary,
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = cardStoryQuote(card.id, card.tags, strings.isPersian),
                                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                    fontSize = 10.5.sp,
                                    fontStyle = FontStyle.Italic,
                                    color = CardInkMuted,
                                    modifier = Modifier.weight(1f),
                                )
                                MarsOfficialVpMedallion(vpText = formatVpBadge(card.vpFormula))
                            }
                        }
                    }

                    // Cost Summary Bar (Collision-proof spacing + single-line price)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (strings.isPersian) "هزینه پروژه" else "Effective Project Cost",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (playability.effectiveCost < card.cost) {
                                    Text(
                                        text = "${card.cost} M€",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 12.sp,
                                        textDecoration = TextDecoration.LineThrough,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Text(
                                    text = "${playability.effectiveCost} M€",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }

                    if (player.corporationId == MarsCorpCatalog.CREDICOR && card.cost >= 20) {
                        Text(
                            text = if (strings.isPersian) "پاداش کردیکور: +۴ M€ بازگشت وجه پس از پرداخت" else "Credicor Rebate: +4 M€ refunded after payment",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.uiJadeAccent,
                        )
                    }

                    // Official Resource Cube Payment Steppers
                    if (allowSteel && player.resources.steel > 0) {
                        PaymentResourceStepper(
                            type = MarsResourceType.STEEL,
                            label = if (strings.isPersian) "فولاد ($steelVal M€)" else "Steel ($steelVal M€ ea)",
                            value = steelUsed,
                            maxValue = player.resources.steel,
                            onChange = { steelUsed = it },
                        )
                    }
                    if (allowTitanium && player.resources.titanium > 0) {
                        PaymentResourceStepper(
                            type = MarsResourceType.TITANIUM,
                            label = if (strings.isPersian) "تیتانیوم ($tiVal M€)" else "Titanium ($tiVal M€ ea)",
                            value = tiUsed,
                            maxValue = player.resources.titanium,
                            onChange = { tiUsed = it },
                        )
                    }
                    if (allowHeat && player.resources.heat > 0) {
                        PaymentResourceStepper(
                            type = MarsResourceType.HEAT,
                            label = if (strings.isPersian) "گرما (هلیون ۱ M€)" else "Heat (Helion 1 M€ ea)",
                            value = heatUsed,
                            maxValue = player.resources.heat,
                            onChange = { heatUsed = it },
                        )
                    }
                    if (availPsychrophiles > 0) {
                        PaymentResourceStepper(
                            type = MarsResourceType.PLANTS,
                            label = if (strings.isPersian) "سرمادوست‌ها (۲ M€)" else "Psychrophiles (2 M€ ea)",
                            value = microbesUsed,
                            maxValue = availPsychrophiles,
                            onChange = { microbesUsed = it },
                            customIcon = { MarsOfficialTagMedallion(tag = MarsTag.MICROBE, size = 20.dp) },
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            MarsOfficialResourceCube(type = MarsResourceType.MC, size = 20.dp)
                            Text(
                                text = if (strings.isPersian) "پرداخت نقدی M€" else "MegaCredits to Pay",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "$mcNeeded / ${player.resources.mc} M€",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (mcNeeded <= player.resources.mc) MarsTokens.uiAccentGold else MarsTokens.TempCoral,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    if (!playability.canPlay) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MarsTokens.TempCoral.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, MarsTokens.TempCoral),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (strings.isPersian) playability.reasonFa else playability.reasonEn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.TempCoral,
                                modifier = Modifier.padding(9.dp),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(strings.cancelBtn, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, softWrap = false)
                        }
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.milestoneConfirm()
                                onConfirm(
                                    MarsPayment(
                                        mc = mcNeeded,
                                        steel = steelUsed,
                                        titanium = tiUsed,
                                        heat = heatUsed,
                                        psychrophilesMicrobes = microbesUsed,
                                    ),
                                )
                            },
                            enabled = canConfirm,
                            shimmer = canConfirm,
                            cornerRadius = 12.dp,
                            contentPaddingHorizontal = 12.dp,
                            modifier = Modifier
                                .weight(1.45f)
                                .testTag("mars_confirm_play_card_btn"),
                        ) {
                            Text(
                                text = strings.confirmPaymentBtn,
                                color = OnLacquerRed,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentResourceStepper(
    type: MarsResourceType,
    label: String,
    value: Int,
    maxValue: Int,
    onChange: (Int) -> Unit,
    customIcon: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (customIcon != null) {
                customIcon()
            } else {
                MarsOfficialResourceCube(type = type, size = 20.dp)
            }
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        val rowHaptics = rememberBoardHaptics()
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            IconButton(
                onClick = {
                    if (value > 0) {
                        rowHaptics.sliderTick()
                        onChange(value - 1)
                    }
                },
                enabled = value > 0,
                modifier = Modifier.size(48.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Remove,
                            contentDescription = if (com.example.core.i18n.LocalAppStrings.current.isPersian) "کاهش" else "Decrease",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Text(
                text = "$value/$maxValue",
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
                maxLines = 1,
                softWrap = false,
            )
            IconButton(
                onClick = {
                    if (value < maxValue) {
                        rowHaptics.sliderTick()
                        onChange(value + 1)
                    }
                },
                enabled = value < maxValue,
                modifier = Modifier.size(48.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = if (com.example.core.i18n.LocalAppStrings.current.isPersian) "افزایش" else "Increase",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
