package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPayment
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

// Authentic physical Terraforming Mars card stock colors (light brushed parchment/platinum face)
private val CardFaceLightTop = Color(0xFFF0ECE3)
private val CardFaceLightBottom = Color(0xFFDCD4C6)
private val CardInkPrimary = Color(0xFF181A1E)
private val CardInkMuted = Color(0xFF474B54)
private val CardOuterFrame = Color(0xFF20232B)

/**
 * Authentic Tabletop Terraforming Mars Project Card.
 * Faithfully mirrors the physical board game card layout:
 * - Brushed off-white/platinum card face inside a dark beveled tabletop frame
 * - Official yellow hexagonal/coin M€ price badge top-left + official circular Tag Medallions top-right
 * - Authentic Blue / Green / Red header bar + Global Requirement yellow/orange trapezoid ribbon
 * - Official brown-bordered Production Box & square Resource / Parameter iconography
 * - Italicized Martian flavor/story quote + authentic golden-rimmed VP medallion bottom-right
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
            .width(178.dp)
            .height(228.dp)
            .testTag("mars_card_${card.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(3.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Brush.verticalGradient(listOf(CardFaceLightTop, CardFaceLightBottom))),
        ) {
            // 1. Official Colored Category Header Bar + Yellow M€ Cost Coin + Official Circular Tags
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.85f))),
                    )
                    .padding(horizontal = 6.dp, vertical = 5.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Official Board Game Yellow M€ Cost Badge
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (effectiveCost < card.cost) {
                                        Brush.linearGradient(listOf(Color(0xFF57E389), Color(0xFF23A151)))
                                    } else {
                                        Brush.linearGradient(listOf(Color(0xFFFFE05C), Color(0xFFE0A419)))
                                    },
                                )
                                .border(1.5.dp, Color(0xFF201406), RoundedCornerShape(7.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$effectiveCost",
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF140B04),
                            )
                        }
                        Text(
                            text = "#${card.number.toString().padStart(3, '0')}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }

                    // Official Board Game Tag Medallions
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        card.tags.take(3).forEach { tag ->
                            MarsOfficialTagMedallion(tag = tag, size = 21.dp)
                        }
                    }
                }
            }

            // 2. Title Bar + Requirement Ribbon
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = card.name(isPersian).uppercase(),
                    fontFamily = MarsTokens.displayFont(isPersian),
                    fontSize = 11.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Black,
                    color = CardInkPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val reqText = formatRequirementLabel(card.requirement, isPersian)
                if (reqText.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (requirementMet) Color(0xFFF6C84C) else Color(0xFFE57A35),
                        border = BorderStroke(1.dp, Color(0xFF3A1E08)),
                    ) {
                        Text(
                            text = reqText,
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1C1005),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }
                }
            }

            // 3. Official Board-Game Iconography Strip (Brown Production Box + Immediate Cubes/Parameters)
            CardIconographyStrip(
                card = card,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp),
            )

            // 4. Rules Effect Text + Italicized Story Quote
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = card.summary(isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 9.5.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CardInkPrimary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = cardStoryQuote(card.id, card.tags, isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    fontStyle = FontStyle.Italic,
                    color = CardInkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // 5. Card Footer Strip: Playable / Stored / Reason + Official Golden VP Medallion
            HorizontalDivider(color = Color(0xFFABA191), thickness = 0.8.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFD3C9B9))
                    .padding(horizontal = 7.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (storedResourceCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = Color(0xFF1B5E32),
                    ) {
                        Text(
                            text = "● $storedResourceCount",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp),
                        )
                    }
                } else if (!canPlay && reasonLabel.isNotBlank()) {
                    Text(
                        text = reasonLabel,
                        fontFamily = MarsTokens.bodyFont(isPersian),
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFB3261E),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                } else if (canPlay) {
                    Text(
                        text = if (isPersian) "قابل اجرا" else "PLAYABLE",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF176B38),
                    )
                } else {
                    Text(
                        text = MarsTokens.categoryLabel(card.category, isPersian),
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = CardInkMuted,
                    )
                }

                val vpText = formatVpBadge(card.vpFormula)
                if (vpText.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFFE3A64B), Color(0xFF9C5B1A))))
                            .border(1.2.dp, Color(0xFF281608), CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = vpText,
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-width authentic tabletop card row used in Corporation Setup & Research Drafting / Buying.
 * Displays the authentic physical card stock, official M€ coin, circular Tag Medallions,
 * brown Production Box, immediate resource/parameter icons, story quote, and selection pill.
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
) {
    val catColor = MarsTokens.categoryColor(card.category)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = CardOuterFrame,
        border = BorderStroke(
            width = if (isSelected) 2.4.dp else 1.2.dp,
            color = if (isSelected) MarsTokens.CopperBright else Color(0xFF3E4656),
        ),
        shadowElevation = if (isSelected) 8.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("mars_card_${card.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Brush.verticalGradient(listOf(CardFaceLightTop, CardFaceLightBottom))),
        ) {
            // Authentic Colored Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.85f))))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFFFFE05C), Color(0xFFE0A419))))
                            .border(1.5.dp, Color(0xFF201406), RoundedCornerShape(7.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "$effectiveCost",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF140B04),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = card.name(isPersian).uppercase(),
                            fontFamily = MarsTokens.displayFont(isPersian),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "#${card.number.toString().padStart(3, '0')} · ${MarsTokens.categoryLabel(card.category, isPersian)}",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 8.5.sp,
                            color = Color.White.copy(alpha = 0.85f),
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    card.tags.forEach { tag ->
                        MarsOfficialTagMedallion(tag = tag, size = 23.dp)
                    }
                }
            }

            // Card Body with Requirement Ribbon, Brown Production Box, Full Rules & Story Quote
            Column(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val reqText = formatRequirementLabel(card.requirement, isPersian)
                if (reqText.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFFF6C84C),
                        border = BorderStroke(1.dp, Color(0xFF3A1E08)),
                    ) {
                        Text(
                            text = reqText,
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF1C1005),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }

                CardIconographyStrip(card = card, compact = false)

                Text(
                    text = card.summary(isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CardInkPrimary,
                )

                Text(
                    text = cardStoryQuote(card.id, card.tags, isPersian),
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 10.sp,
                    lineHeight = 13.sp,
                    fontStyle = FontStyle.Italic,
                    color = CardInkMuted,
                )

                // Footer Row: Select Status Pill + Official Golden VP Medallion
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isSelected) MarsTokens.CopperPrimary else Color(0xFF282D38),
                        border = BorderStroke(1.dp, if (isSelected) Color(0xFF261406) else Color(0xFF4A5468)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF140B06), modifier = Modifier.size(13.dp))
                            }
                            Text(
                                text = badgeText,
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isSelected) Color(0xFF140B06) else Color.White,
                            )
                        }
                    }

                    val vpText = formatVpBadge(card.vpFormula)
                    if (vpText.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Brush.radialGradient(listOf(Color(0xFFE3A64B), Color(0xFF9C5B1A))))
                                .border(1.4.dp, Color(0xFF281608), CircleShape)
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                        ) {
                            Text(
                                text = vpText,
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                            )
                        }
                    }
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

    val iconSize = if (compact) 16.dp else 20.dp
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
                                fontFamily = MarsTokens.TelemetryMono,
                                fontSize = if (compact) 9.sp else 10.sp,
                                fontWeight = FontWeight.Black,
                                color = if (delta > 0) Color(0xFFFFE59E) else Color(0xFFFF9C8A),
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
                    .background(Color(0xFFCFC6B8))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            ) {
                Text(
                    text = if (delta > 0) "+$delta" else "$delta",
                    fontFamily = MarsTokens.TelemetryMono,
                    fontSize = if (compact) 9.sp else 10.sp,
                    fontWeight = FontWeight.Black,
                    color = CardInkPrimary,
                )
                MarsOfficialResourceCube(type = resType, size = iconSize)
            }
        }

        if (card.tempSteps > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.tempSteps}", fontFamily = MarsTokens.TelemetryMono, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFFC2321B))
                MarsThermometerIcon(size = iconSize)
            }
        }
        if (card.oxygenSteps > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.oxygenSteps}", fontFamily = MarsTokens.TelemetryMono, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFF156E39))
                MarsOxygenBadgeIcon(size = iconSize)
            }
        }
        if (card.oceanCount > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.oceanCount}", fontFamily = MarsTokens.TelemetryMono, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFF15629E))
                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = iconSize)
            }
        }
        if (card.trDelta > 0) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("+${card.trDelta}", fontFamily = MarsTokens.TelemetryMono, fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color(0xFF8C4914))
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
 * Displays the complete physical card face (including icons, brown Production Box, and story quote)
 * plus Steel / Titanium / Helion Heat / M€ payment controls.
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
    val allowSteel = MarsTag.BUILDING in card.tags
    val allowTitanium = MarsTag.SPACE in card.tags
    val allowHeat = player.corporationId == MarsCorpCatalog.HELION
    val steelVal = MarsRulesEngine.steelValue(player)
    val tiVal = MarsRulesEngine.titaniumValue(player)
    val catColor = MarsTokens.categoryColor(card.category)

    var steelUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.steel) }
    var tiUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.titanium) }
    var heatUsed by remember(card.id) { mutableIntStateOf(playability.suggestedPayment.heat) }

    val nonMcCovered = steelUsed * steelVal + tiUsed * tiVal + heatUsed
    val mcNeeded = (playability.effectiveCost - nonMcCovered).coerceAtLeast(0)
    val canConfirm = playability.canPlay &&
        mcNeeded <= player.resources.mc &&
        MarsRulesEngine.paymentCoversCost(
            player,
            MarsPayment(mc = mcNeeded, steel = steelUsed, titanium = tiUsed, heat = heatUsed),
            playability.effectiveCost,
            allowSteel,
            allowTitanium,
        )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.8.dp, MarsTokens.CopperPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mars_payment_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Authentic Card Preview Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(catColor, catColor.copy(alpha = 0.78f))))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFFFFE05C), Color(0xFFE0A419))))
                                    .border(1.5.dp, Color(0xFF201406), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${playability.effectiveCost}",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF140B04),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = card.name(strings.isPersian).uppercase(),
                                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                )
                                Text(
                                    text = "#${card.number.toString().padStart(3, '0')} · ${MarsTokens.categoryLabel(card.category, strings.isPersian)}",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 9.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                )
                            }
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = strings.cancelBtn, tint = Color.White)
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Authentic Card Face Box (Light Stock + Official Icons + Story Quote)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardFaceLightTop,
                        border = BorderStroke(1.2.dp, MarsTokens.CopperDeep),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    card.tags.forEach { tag ->
                                        MarsOfficialTagMedallion(tag = tag, size = 24.dp)
                                    }
                                }
                                val reqText = formatRequirementLabel(card.requirement, strings.isPersian)
                                if (reqText.isNotEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (playability.canPlay) Color(0xFFF6C84C) else Color(0xFFE57A35),
                                        border = BorderStroke(1.dp, Color(0xFF3A1E08)),
                                    ) {
                                        Text(
                                            text = reqText,
                                            fontFamily = MarsTokens.TelemetryMono,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color(0xFF1C1005),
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

                            Text(
                                text = cardStoryQuote(card.id, card.tags, strings.isPersian),
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = CardInkMuted,
                            )
                        }
                    }

                    // Cost Summary Bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MarsTokens.PlateSurface,
                        border = BorderStroke(1.dp, MarsTokens.CopperPrimary.copy(alpha = 0.65f)),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (strings.isPersian) "هزینه پروژه" else "Effective Project Cost",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.ParchmentIvory,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (playability.effectiveCost < card.cost) {
                                    Text(
                                        text = "${card.cost} M€",
                                        fontFamily = MarsTokens.TelemetryMono,
                                        fontSize = 12.sp,
                                        textDecoration = TextDecoration.LineThrough,
                                        color = MarsTokens.DustMuted,
                                    )
                                }
                                Text(
                                    text = "${playability.effectiveCost} M€",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MarsTokens.ResMc,
                                )
                            }
                        }
                    }

                    if (player.corporationId == MarsCorpCatalog.CREDICOR && card.cost >= 20) {
                        Text(
                            text = if (strings.isPersian) "پاداش کردیکور: +۴ M€ بازگشت وجه پس از پرداخت" else "Credicor Rebate: +4 M€ refunded after payment",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.OxygenEmerald,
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MarsOfficialResourceCube(type = MarsResourceType.MC, size = 20.dp)
                            Text(
                                text = if (strings.isPersian) "پرداخت نقدی M€" else "MegaCredits to Pay",
                                fontSize = 13.sp,
                                color = MarsTokens.ParchmentIvory,
                            )
                        }
                        Text(
                            text = "$mcNeeded / ${player.resources.mc} M€",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (mcNeeded <= player.resources.mc) MarsTokens.ResMc else MarsTokens.TempCoral,
                        )
                    }

                    if (!playability.canPlay) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MarsTokens.TempCoral.copy(alpha = 0.16f),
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
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            border = BorderStroke(1.dp, MarsTokens.CopperDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) {
                            Text(strings.cancelBtn, color = MarsTokens.ParchmentIvory)
                        }
                        Button(
                            onClick = {
                                onConfirm(
                                    MarsPayment(
                                        mc = mcNeeded,
                                        steel = steelUsed,
                                        titanium = tiUsed,
                                        heat = heatUsed,
                                    ),
                                )
                            },
                            enabled = canConfirm,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MarsTokens.CopperPrimary,
                                contentColor = Color(0xFF140B06),
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1.45f)
                                .heightIn(min = 48.dp)
                                .testTag("mars_confirm_play_card_btn"),
                        ) {
                            Text(strings.confirmPaymentBtn, fontWeight = FontWeight.ExtraBold)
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
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            MarsOfficialResourceCube(type = type, size = 20.dp)
            Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MarsTokens.ParchmentIvory)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                shape = CircleShape,
                color = MarsTokens.PlateElevated,
                border = BorderStroke(1.dp, MarsTokens.CopperDeep),
                modifier = Modifier.size(34.dp),
            ) {
                IconButton(onClick = { if (value > 0) onChange(value - 1) }) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = MarsTokens.ParchmentIvory, modifier = Modifier.size(16.dp))
                }
            }
            Text(
                text = "$value/$maxValue",
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.CopperBright,
            )
            Surface(
                shape = CircleShape,
                color = MarsTokens.PlateElevated,
                border = BorderStroke(1.dp, MarsTokens.CopperDeep),
                modifier = Modifier.size(34.dp),
            ) {
                IconButton(onClick = { if (value < maxValue) onChange(value + 1) }) {
                    Icon(Icons.Default.Add, contentDescription = "Increase", tint = MarsTokens.ParchmentIvory, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
