package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardRequirement
import com.example.games.mars.data.MarsCorpSpec
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Official Tag Badge powered by authentic physical board-game Tag Medallion vector art.
 */
@Composable
fun MarsTagBadge(
    tag: MarsTag,
    showLabel: Boolean = false,
    isPersian: Boolean = false,
    strings: MarsStringBundle? = null,
    modifier: Modifier = Modifier,
) {
    if (!showLabel) {
        MarsOfficialTagMedallion(tag = tag, size = 23.dp, modifier = modifier)
    } else {
        val bg = MarsTokens.tagColor(tag)
        val contentTint = if (tag == MarsTag.SCIENCE) MarsPalette.Navy_FF101824 else Color.White
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = bg.copy(alpha = if (tag == MarsTag.SCIENCE) 0.92f else 0.85f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            modifier = modifier,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                MarsOfficialTagMedallion(tag = tag, size = 16.dp)
                Text(
                    text = strings?.tagLabel(tag) ?: tag.name.lowercase().replaceFirstChar { it.uppercase() },
                    fontFamily = MarsTokens.bodyFont(isPersian),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = contentTint,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Formats a card's requirement gate into clear human-readable text (e.g., "Temp ≥ -18°C", "O₂ ≤ 4%", "3+ Oceans").
 */
fun formatRequirementLabel(req: MarsCardRequirement, isPersian: Boolean): String {
    val parts = buildList {
        req.minTemp?.let { add(if (isPersian) "دما ≥ ${it}°C" else "Temp ≥ ${it}°C") }
        req.maxTemp?.let { add(if (isPersian) "دما ≤ ${it}°C" else "Temp ≤ ${it}°C") }
        req.minOxygen?.let { add(if (isPersian) "O₂ ≥ ${it}%" else "O₂ ≥ ${it}%") }
        req.maxOxygen?.let { add(if (isPersian) "O₂ ≤ ${it}%" else "O₂ ≤ ${it}%") }
        req.minOceans?.let { add(if (isPersian) "اقیانوس ≥ $it" else "Oceans ≥ $it") }
        req.maxOceans?.let { add(if (isPersian) "اقیانوس ≤ $it" else "Oceans ≤ $it") }
        req.requiredTags.forEach { (tag, count) ->
            val tagName = com.example.games.mars.ui.MarsStringBundle(isPersian).tagLabel(tag)
            add("$count× $tagName")
        }
        req.minProduction.forEach { (res, count) ->
            add(if (isPersian) "تولید ${MarsTokens.resourceShortLabel(res, true)} ≥ $count" else "${MarsTokens.resourceShortLabel(res, false)} Prod ≥ $count")
        }
        if (req.requiresGreeneryOwned) add(if (isPersian) "نیاز به فضای سبز" else "Own Greenery")
        if (req.requiresAnyCityOnMars) add(if (isPersian) "شهر روی مریخ" else "City on Mars")
        if (req.requiresTwoAdjacentCitiesSlot) add(if (isPersian) "بین ۲ شهر" else "Between 2 Cities")
    }
    return parts.joinToString(" · ")
}

/**
 * Compact visual requirement pill displayed on Project Cards and Detail Sheets.
 */
@Composable
fun MarsRequirementChip(
    requirement: MarsCardRequirement,
    isMet: Boolean,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val label = formatRequirementLabel(requirement, isPersian)
    if (label.isEmpty()) return
    val accent = if (isMet) MarsTokens.OxygenEmerald else MarsTokens.CopperBright
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = if (isMet) Icons.Default.Check else Icons.Default.Lock,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(10.dp),
            )
            Text(
                text = label,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Authentic Terraforming Mars Physical Player Board Six-Resource Strip.
 * Displays the official square resource cubes (M€, Steel, Titanium, Plants, Energy, Heat)
 * paired with stockpile counts above classic brown-bordered Production Boxes, plus glowing
 * quick-convert callouts when Plants (≥8) or Heat (≥8) can terraform Mars!
 */
@Composable
fun MarsResourceStrip(
    player: MarsPlayerState,
    plantCostForGreenery: Int,
    canConvertPlants: Boolean,
    canConvertHeat: Boolean,
    isPersian: Boolean,
    onConvertPlants: () -> Unit,
    onConvertHeat: () -> Unit,
    onShowLegend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val pulseTransition = rememberInfiniteTransition(label = "convert_pulse")
    val convertPulse by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
        label = "convert_alpha",
    )

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val entries = listOf(
            Triple(MarsResourceType.MC, player.resources.mc, player.production.mc),
            Triple(MarsResourceType.STEEL, player.resources.steel, player.production.steel),
            Triple(MarsResourceType.TITANIUM, player.resources.titanium, player.production.titanium),
            Triple(MarsResourceType.PLANTS, player.resources.plants, player.production.plants),
            Triple(MarsResourceType.ENERGY, player.resources.energy, player.production.energy),
            Triple(MarsResourceType.HEAT, player.resources.heat, player.production.heat),
        )
        entries.forEach { (type, stock, prod) ->
            val accent = MarsTokens.resourceColor(type)
            val isActionable = (type == MarsResourceType.PLANTS && canConvertPlants) ||
                (type == MarsResourceType.HEAT && canConvertHeat)
            val clickHandler: () -> Unit = when {
                type == MarsResourceType.PLANTS && canConvertPlants -> onConvertPlants
                type == MarsResourceType.HEAT && canConvertHeat -> onConvertHeat
                else -> onShowLegend
            }
            val subHint = when {
                type == MarsResourceType.PLANTS && canConvertPlants -> if (isPersian) "سبز!" else "→🌿"
                type == MarsResourceType.HEAT && canConvertHeat -> if (isPersian) "دما!" else "→+2°"
                else -> null
            }

            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (isActionable) accent.copy(alpha = 0.24f * convertPulse) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(
                    width = if (isActionable) 1.6.dp else 1.dp,
                    color = if (isActionable) accent else BurnishedGold.copy(alpha = 0.55f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 58.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .clickable {
                        haptics.cardTap()
                        clickHandler()
                    }
                    .testTag("mars_res_${type.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 4.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    // Official Board Game Resource Cube + Stockpile Count
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        MarsOfficialResourceCube(type = type, size = 16.dp)
                        Text(
                            text = "$stock",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                    }
                    if (subHint != null) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accent,
                        ) {
                            Text(
                                text = subHint,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsPalette.Amber_FF0E0905,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                maxLines = 1,
                            )
                        }
                    } else {
                        // Official Board Game Brown Production Box
                        MarsBoardProductionBox {
                            val sign = if (prod >= 0) "+" else ""
                            Text(
                                text = "$sign$prod",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsPalette.Gold_FFFFE6A8,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Starting resources & production visual chips for Corporation cards using authentic
 * square resource cubes, brown Production Boxes, and circular Tag Medallions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorpStartingBundleChips(
    corp: MarsCorpSpec,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        ResourceChipPill(MarsResourceType.MC, "${corp.startingMc}", isProd = false)
        val res = corp.startingResources
        if (res.steel > 0) ResourceChipPill(MarsResourceType.STEEL, "${res.steel}", isProd = false)
        if (res.titanium > 0) ResourceChipPill(MarsResourceType.TITANIUM, "${res.titanium}", isProd = false)
        if (res.plants > 0) ResourceChipPill(MarsResourceType.PLANTS, "${res.plants}", isProd = false)
        if (res.energy > 0) ResourceChipPill(MarsResourceType.ENERGY, "${res.energy}", isProd = false)
        if (res.heat > 0) ResourceChipPill(MarsResourceType.HEAT, "${res.heat}", isProd = false)

        val prod = corp.startingProduction
        if (prod.mc != 0) ResourceChipPill(MarsResourceType.MC, "+${prod.mc}", isProd = true)
        if (prod.steel > 0) ResourceChipPill(MarsResourceType.STEEL, "+${prod.steel}", isProd = true)
        if (prod.titanium > 0) ResourceChipPill(MarsResourceType.TITANIUM, "+${prod.titanium}", isProd = true)
        if (prod.plants > 0) ResourceChipPill(MarsResourceType.PLANTS, "+${prod.plants}", isProd = true)
        if (prod.energy > 0) ResourceChipPill(MarsResourceType.ENERGY, "+${prod.energy}", isProd = true)
        if (prod.heat > 0) ResourceChipPill(MarsResourceType.HEAT, "+${prod.heat}", isProd = true)

        corp.tags.forEach { tag ->
            MarsOfficialTagMedallion(tag = tag, size = 22.dp)
        }
    }
}

@Composable
private fun ResourceChipPill(
    type: MarsResourceType,
    text: String,
    isProd: Boolean,
) {
    if (isProd) {
        MarsBoardProductionBox {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = text,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsPalette.Gold_FFFFE6A8,
                )
                MarsOfficialResourceCube(type = type, size = 15.dp)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                MarsOfficialResourceCube(type = type, size = 16.dp)
                Text(
                    text = text,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

/**
 * Tap-to-view Quick Resource & Production Legend Dialog using official board-game icons
 * and unified GuildHall dialog styling.
 */
@Composable
fun MarsResourceLegendDialog(
    player: MarsPlayerState,
    plantCost: Int,
    steelValue: Int,
    titaniumValue: Int,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Info, contentDescription = null, tint = MarsTokens.uiAccentGold, modifier = Modifier.size(20.dp))
                    Text(
                        text = if (isPersian) "راهنمای صفحه بازیکن" else "Player Board Reference",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = if (isPersian) {
                        "عدد بالا ذخیره مکعب‌های فعلی و جعبه قهوه‌ای پایین (+تولید) درآمد هر نسل است. درآمد کل M€ در هر نسل برابر TR + تولید M€ است."
                    } else {
                        "Top number = current stockpile cubes. Brown box below = Production gained every Generation. Total M€ income = TR (${player.tr}) + M€ Prod (${player.production.mc})."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 17.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                val items = listOf(
                    Triple(
                        MarsResourceType.MC,
                        if (isPersian) "مگاکردیت (M€)" else "MegaCredits (M€)",
                        if (isPersian) "ارز اصلی برای خرید و اجرای پروژه‌ها و افتخارات." else "Main currency for playing cards, Standard Projects, Milestones & Awards.",
                    ),
                    Triple(
                        MarsResourceType.STEEL,
                        if (isPersian) "فولاد ($steelValue M€)" else "Steel ($steelValue M€ each)",
                        if (isPersian) "برای پرداخت کارت‌های دارای نشان ساختمان (Building)." else "Spend on Building-tagged cards ($steelValue M€ per Steel).",
                    ),
                    Triple(
                        MarsResourceType.TITANIUM,
                        if (isPersian) "تیتانیوم ($titaniumValue M€)" else "Titanium ($titaniumValue M€ each)",
                        if (isPersian) "برای پرداخت کارت‌های دارای نشان فضا (Space)." else "Spend on Space-tagged cards ($titaniumValue M€ per Titanium).",
                    ),
                    Triple(
                        MarsResourceType.PLANTS,
                        if (isPersian) "گیاه ($plantCost ← فضای سبز)" else "Plants ($plantCost → Greenery)",
                        if (isPersian) "با رسیدن به $plantCost گیاه روی آن بزنید تا فضای سبز بسازید (+۱٪ O₂ و +۱ TR)." else "Tap when you have $plantCost+ Plants to place a Greenery (+1% O₂, +1 TR).",
                    ),
                    Triple(
                        MarsResourceType.ENERGY,
                        if (isPersian) "انرژی (تبدیل به گرما)" else "Energy (Converts to Heat)",
                        if (isPersian) "برای کارت‌های برقی؛ انرژی مصرف‌نشده در پایان نسل به گرما تبدیل می‌شود." else "Powers active cards; leftover Energy automatically converts into Heat each Generation.",
                    ),
                    Triple(
                        MarsResourceType.HEAT,
                        if (isPersian) "گرما (۸ ← ۲°C+ دما)" else "Heat (8 → +2°C Temp)",
                        if (isPersian) "با رسیدن به ۸ گرما روی آن بزنید تا دما را ۲ درجه بالا ببرید (+۱ TR)." else "Tap when you have 8+ Heat to raise Mars Temperature by +2°C (+1 TR).",
                    ),
                )

                items.forEach { (type, title, desc) ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            MarsOfficialResourceCube(type = type, size = 24.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                                Text(desc, fontSize = 11.sp, lineHeight = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                val legendHaptics = rememberBoardHaptics()
                BeveledLacquerCtaButton(
                    onClick = {
                        legendHaptics.cardTap()
                        onDismiss()
                    },
                    shimmer = false,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (isPersian) "متوجه شدم" else "Got It",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}
