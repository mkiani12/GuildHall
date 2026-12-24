package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowTurnSlot
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

@Composable
internal fun DowRivalCard(
    player: DowPlayerState,
    slot: DowTurnSlot?,
    isViewer: Boolean,
    strings: DowStrings,
    onInspectSurvivor: (String) -> Unit = {},
) {
    val accent = DeadOfWinterPalette.standeeColor(player.colorIndex)
    val living = player.livingSurvivors().size
    val roster = player.survivors.size
    val borderColor = when {
        slot?.isActive == true -> BurnishedGoldBright
        isViewer -> BurnishedGold
        else -> accent.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(if (slot?.isActive == true || isViewer) 1.6.dp else 1.1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_rival_card_${player.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = accent,
                    size = 42.dp,
                    isActive = slot?.isActive == true,
                    isBot = player.isBot,
                    isPhaseDone = slot?.hasActedThisRound == true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isViewer) {
                            DowRivalsTagPill(text = strings.rivalsYou, accent = BurnishedGold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        when {
                            player.isEliminated -> DowRivalsTagPill(
                                text = strings.rivalsEliminated,
                                accent = DeadOfWinterPalette.BiohazardCrimson,
                            )
                            slot?.hasActedThisRound == true -> DowRivalsTagPill(
                                text = strings.rivalsActed,
                                accent = DeadOfWinterPalette.MoraleSafeJade,
                            )
                            slot?.isActive == true -> DowRivalsTagPill(
                                text = strings.rivalsActingNow,
                                accent = BurnishedGold,
                            )
                            slot?.isNextUp == true -> DowRivalsTagPill(
                                text = strings.rivalsUpNext,
                                accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )
                        }
                        if (player.isExiled) {
                            Box(modifier = Modifier.testTag("dow_rival_exile_badge_${player.id}")) {
                                DowRivalsTagPill(
                                    text = strings.rivalsExiled,
                                    accent = DeadOfWinterPalette.ExilePurple,
                                )
                            }
                            Box(modifier = Modifier.testTag("dow_rival_traitor_badge_${player.id}")) {
                                DowRivalsTagPill(
                                    text = if (player.isBetrayer) {
                                        strings.rivalsBetrayer
                                    } else {
                                        strings.rivalsNotBetrayer
                                    },
                                    accent = if (player.isBetrayer) {
                                        DeadOfWinterPalette.BiohazardCrimson
                                    } else {
                                        DeadOfWinterPalette.MoraleSafeJade
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = strings.rivalsHandCount(player.hand.size),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowRivalStatCell(
                    icon = Icons.Default.Groups,
                    label = strings.survivors,
                    value = strings.ratio(living, roster),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Casino,
                    label = strings.rivalsActionDice,
                    value = strings.digit(player.unusedDice.size),
                    accent = BurnishedGold,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.LocalHospital,
                    label = strings.rivalsSurvivorsLost,
                    value = strings.digit(player.stats.survivorsLost),
                    accent = DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Warning,
                    label = strings.rivalsZombiesKilled,
                    value = strings.digit(player.stats.zombiesKilled),
                    accent = DeadOfWinterPalette.StarvationRust,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowRivalStatCell(
                    icon = Icons.Default.Backpack,
                    label = strings.rivalsItemsFound,
                    value = strings.digit(player.stats.itemsFound),
                    accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Shield,
                    label = strings.rivalsCrisisCards,
                    value = strings.digit(player.stats.crisisCardsAdded),
                    accent = DeadOfWinterPalette.GlacierIceDeep,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }

            Text(
                text = strings.rivalsRoster(living, roster),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
            )

            if (player.survivors.isEmpty()) {
                Text(
                    text = strings.rivalsRosterEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.survivors.forEach { survivor ->
                        DowRivalSurvivorRow(
                            survivor = survivor,
                            strings = strings,
                            onClick = { onInspectSurvivor(survivor.instanceId) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun DowRivalsTagPill(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

@Composable
internal fun DowRivalStatCell(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 12.sp),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
internal fun DowRivalSurvivorRow(
    survivor: DowSurvivorState,
    strings: DowStrings,
    onClick: (() -> Unit)? = null,
) {
    val def = DowContent.survivorById(survivor.cardId)
    val survivorName = when {
        def == null -> survivor.cardId
        strings.isPersian && def.nameFa.isNotBlank() -> def.nameFa
        else -> def.name
    }
    val role = when {
        def == null -> ""
        strings.isPersian && def.roleFa.isNotBlank() -> def.roleFa
        else -> def.role
    }
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)
    val equippedNames = if (survivor.isDead) {
        emptyList()
    } else {
        survivor.equippedItemIds.mapNotNull { itemId ->
            DowContent.itemById(itemId)?.let { item ->
                if (strings.isPersian && item.nameFa.isNotBlank()) item.nameFa else item.name
            }
        }
    }
    val woundLimit = survivor.woundLimit.coerceAtLeast(1)
    val isDead = survivor.isDead
    val accent = if (isDead) DeadOfWinterPalette.WeatheredInkMuted else DeadOfWinterPalette.WeatheredInk

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DeadOfWinterPalette.WeatheredInk.copy(alpha = if (isDead) 0.02f else 0.04f),
        border = BorderStroke(0.7.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDead) 0.62f else 1f)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .testTag("dow_rival_survivor_${survivor.instanceId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = survivorName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isDead) TextDecoration.LineThrough else null,
                    )
                    if (role.isNotBlank()) {
                        Text(
                            text = "· $role",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (equippedNames.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backpack,
                            contentDescription = strings.equipped,
                            tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${strings.equipped}: ${equippedNames.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isDead) {
                    Text(
                        text = strings.death,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.BiohazardCrimson,
                        maxLines = 1,
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        DowBleedArt(size = 11.dp)
                        Text(
                            text = "${strings.wounds} ${strings.ratio(survivor.wounds, woundLimit)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (survivor.totalWounds() >= woundLimit - 1) {
                                DeadOfWinterPalette.BiohazardCrimson
                            } else {
                                DeadOfWinterPalette.WeatheredInk
                            },
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        DowFrostbiteArt(size = 11.dp)
                        Text(
                            text = strings.digit(survivor.frostbite),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.FrostbiteDeep,
                            maxLines = 1,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SentimentDissatisfied,
                            contentDescription = strings.despair,
                            tint = DeadOfWinterPalette.DespairViolet,
                            modifier = Modifier.size(10.dp),
                        )
                        Text(
                            text = strings.digit(survivor.despair),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.DespairViolet,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = strings.t("View ability", "مشاهده توانایی"),
                    tint = BurnishedGold,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}
