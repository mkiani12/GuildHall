package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowCrisisDef
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowSecretObjectiveDef
import com.example.games.deadofwinter.model.DowSurvivorDef
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Authentic physical Dead of Winter Survivor Card:
 * distressed snowdrift parchment stock, Influence shield, Attack/Search die thresholds,
 * wound/frostbite slots, current location stamp, equipped gear, and printed ability box.
 */
@Composable
fun DowPhysicalSurvivorCard(
    survivor: DowSurvivorState,
    def: DowSurvivorDef,
    playerColorIndex: Int,
    selected: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    val canAttackWithDie = selectedDieValue != null && selectedDieValue >= def.attack
    val canSearchWithDie = selectedDieValue != null && selectedDieValue >= def.search
    val name = if (strings.isPersian) def.nameFa else def.name
    val role = if (strings.isPersian) def.roleFa else def.role
    val abilityText = if (strings.isPersian) def.abilityTextFa else def.abilityText
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)

    Surface(
        modifier = modifier
            .width(214.dp)
            .shadow(if (selected) 8.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag("dow_survivor_card_${survivor.instanceId}"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected) 2.6.dp else 1.5.dp,
            color = if (selected) BurnishedGold else DeadOfWinterPalette.SnowdriftPaperEdge,
        ),
    ) {
        Column {
            // Top dark slate header bar with Influence shield
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeadOfWinterPalette.SurvivorHeaderSlate)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(standeeColor)
                        .border(1.5.dp, BurnishedGoldBright, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = strings.digit(survivor.influence),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (survivor.isLeader) "★ $name" else name,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = role,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.GlacierIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Attack & Search Threshold Badges (matching real card circles)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StatThresholdBadge(
                        icon = Icons.Default.Gavel,
                        label = strings.attackStat,
                        value = "${strings.digit(def.attack)}+",
                        highlighted = canAttackWithDie,
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                        modifier = Modifier.weight(1f),
                    )
                    StatThresholdBadge(
                        icon = Icons.Default.Search,
                        label = strings.searchStat,
                        value = "${strings.digit(def.search)}+",
                        highlighted = canSearchWithDie,
                        tint = DeadOfWinterPalette.GlacierIceDeep,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Location stamp & Wound slots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = DeadOfWinterPalette.WeatheredInkMuted,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = locationName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        val limit = survivor.woundLimit.coerceAtLeast(3)
                        for (i in 0 until limit) {
                            val isWound = i < survivor.wounds
                            val isFrost = !isWound && i < survivor.wounds + survivor.frostbite
                            val isDespair = !isWound && !isFrost && i < survivor.totalWounds()
                            Box(
                                modifier = Modifier
                                    .size(15.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            isWound -> DeadOfWinterPalette.BiohazardCrimson
                                            isFrost -> DeadOfWinterPalette.FrostbiteCyan
                                            isDespair -> DeadOfWinterPalette.DespairViolet
                                            else -> DeadOfWinterPalette.SnowdriftPaperEdge
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isWound) {
                                    Icon(Icons.Default.Favorite, null, tint = DeadOfWinterPalette.SnowdriftPaper, modifier = Modifier.size(9.dp))
                                } else if (isFrost) {
                                    Icon(Icons.Default.AcUnit, null, tint = DeadOfWinterPalette.SnowdriftPaper, modifier = Modifier.size(9.dp))
                                }
                            }
                        }
                    }
                }

                // Printed Special Ability Box
                if (abilityText.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.55f),
                        border = BorderStroke(0.8.dp, DeadOfWinterPalette.WeatheredInkMuted.copy(alpha = 0.3f)),
                    ) {
                        Text(
                            text = abilityText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        )
                    }
                }

                if (survivor.equippedItemIds.isNotEmpty()) {
                    val gearNames = survivor.equippedItemIds.mapNotNull { id ->
                        DowContent.itemById(id)?.let { if (strings.isPersian) it.nameFa else it.name }
                    }.joinToString(" · ")
                    Text(
                        text = "${strings.equipped}: $gearNames",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.GlacierIceDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun StatThresholdBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    highlighted: Boolean,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = if (highlighted) BurnishedGoldBright.copy(alpha = 0.35f) else tint.copy(alpha = 0.12f),
        border = BorderStroke(if (highlighted) 1.5.dp else 1.dp, if (highlighted) BurnishedGold else tint.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
            )
        }
    }
}

/**
 * Authentic physical Dead of Winter Item Card.
 */
@Composable
fun DowPhysicalItemCard(
    item: DowItemDef,
    selected: Boolean,
    matchesCrisis: Boolean,
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primarySymbol = item.symbols.firstOrNull()
    val accent = primarySymbol?.let(::dowSymbolColor) ?: DeadOfWinterPalette.SymbolJunk
    val title = if (strings.isPersian) item.nameFa else item.name
    val body = if (strings.isPersian) item.textFa.ifBlank { item.equipTextFa } else item.text.ifBlank { item.equipText }

    Surface(
        modifier = modifier
            .width(156.dp)
            .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("dow_item_card_${item.id}"),
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected) 2.4.dp else 1.2.dp,
            color = when {
                selected -> BurnishedGold
                matchesCrisis -> DeadOfWinterPalette.MoraleSafeJade
                else -> DeadOfWinterPalette.SnowdriftPaperEdge
            },
        ),
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(accent)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (primarySymbol != null) {
                    Icon(
                        imageVector = dowSymbolIcon(primarySymbol),
                        contentDescription = dowSymbolLabel(primarySymbol, strings),
                        tint = DeadOfWinterPalette.SnowdriftPaper,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = primarySymbol?.let { dowSymbolLabel(it, strings) } ?: strings.noSymbol,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (matchesCrisis) {
                    Surface(shape = CircleShape, color = BurnishedGoldBright) {
                        Text(
                            text = "+",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.WeatheredInk,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (body.isNotBlank()) {
                    Text(
                        text = body,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (item.equippable) strings.equippable else strings.discardToUse,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Physical Crisis Dossier Card showing required symbols, anonymous face-down contribution pile,
 * and fail/bonus outcomes.
 */
@Composable
fun DowPhysicalCrisisCard(
    crisis: DowCrisisDef,
    contributedCount: Int,
    requiredCount: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val title = if (strings.isPersian) crisis.titleFa else crisis.titleEn
    val narrative = if (strings.isPersian) crisis.narrativeFa else crisis.narrativeEn
    val symbolsText = crisis.preventSymbols.joinToString(" / ") { dowSymbolLabel(it, strings) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.8.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
        shadowElevation = 4.dp,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeadOfWinterPalette.CrisisHeaderCrimson)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Default.Warning, contentDescription = strings.crisis, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                Text(
                    text = "${strings.crisis.uppercase()} · $title",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(shape = RoundedCornerShape(8.dp), color = DeadOfWinterPalette.BiohazardDark) {
                    Text(
                        text = strings.ratio(contributedCount, requiredCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Physical anonymous face-down card pile using our painterly card back
                Box(
                    modifier = Modifier
                        .size(width = 58.dp, height = 82.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .border(1.5.dp, BurnishedGold, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_dow_cardback),
                        contentDescription = strings.crisis,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Surface(shape = CircleShape, color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f)) {
                        Text(
                            text = strings.number(contributedCount),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${strings.t("Prevent with", "پیشگیری با")}: $symbolsText",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.CrisisHeaderCrimson,
                    )
                    Text(
                        text = narrative,
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.t(
                            "Fail: -${crisis.failureMorale} Morale  ·  +2 Bonus: +${crisis.bonusMorale} Morale",
                            "شکست: -${strings.digit(crisis.failureMorale)} روحیه · برتری +۲: +${strings.digit(crisis.bonusMorale)} روحیه",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }
}

/**
 * Privacy-guarded Secret / Betrayer / Exiled Objective Card with tap-to-peek cover
 * displaying the authentic Dead of Winter waxed card back when concealed.
 */
@Composable
fun DowSecretObjectiveCard(
    objective: DowSecretObjectiveDef?,
    isBetrayer: Boolean,
    isExiled: Boolean,
    progressText: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    var revealed by remember(objective?.id) { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { revealed = !revealed }
            .testTag("dow_secret_objective_toggle"),
        shape = RoundedCornerShape(14.dp),
        color = if (revealed) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.SecretHeaderObsidian,
        border = BorderStroke(
            1.6.dp,
            when {
                revealed && isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
                revealed && isExiled -> DeadOfWinterPalette.ExilePurple
                else -> BurnishedGold
            },
        ),
        shadowElevation = 3.dp,
    ) {
        if (!revealed) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_dow_cardback),
                    contentDescription = strings.secretObjective,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 44.dp, height = 60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .border(1.dp, BurnishedGold, RoundedCornerShape(6.dp)),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                        Text(
                            text = strings.secretObjective,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                    Text(
                        text = strings.t("Tap to peek secretly (keep hidden from other players)", "برای مشاهده محرمانه لمس کنید (از دیگران پنهان نگه دارید)"),
                        style = MaterialTheme.typography.bodySmall,
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                }
                Icon(Icons.Default.Visibility, contentDescription = strings.reveal, tint = BurnishedGoldBright)
            }
        } else {
            val headerBg = when {
                isExiled -> DeadOfWinterPalette.ExilePurple
                isBetrayer -> DeadOfWinterPalette.BetrayerCrimson
                else -> DeadOfWinterPalette.SurvivorHeaderSlate
            }
            val roleBadge = when {
                isExiled -> strings.exile
                isBetrayer -> strings.betrayer
                else -> strings.t("Loyal Survivor", "بازمانده وفادار")
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerBg)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                    Text(
                        text = roleBadge.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                    )
                    Spacer(Modifier.weight(1f))
                    Icon(Icons.Default.VisibilityOff, contentDescription = strings.hidden, tint = DeadOfWinterPalette.SnowdriftPaper, modifier = Modifier.size(18.dp))
                }
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = objective?.let { if (strings.isPersian) it.titleFa else it.titleEn }
                            ?: strings.t("Co-op Mission — Complete the Main Objective", "مأموریت همکاری — تکمیل هدف اصلی"),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                    if (objective != null) {
                        Text(
                            text = if (strings.isPersian) objective.goal.descriptionFa.ifBlank { objective.narrativeFa }
                            else objective.goal.descriptionEn.ifBlank { objective.narrativeEn },
                            style = MaterialTheme.typography.bodySmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                    if (progressText.isNotBlank()) {
                        Text(
                            text = progressText,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = headerBg,
                        )
                    }
                }
            }
        }
    }
}
