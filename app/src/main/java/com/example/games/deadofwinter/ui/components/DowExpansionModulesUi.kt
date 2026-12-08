package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowModules
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLoneWolfState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowRaxxonState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * The Long Night — Colony Improvements Workshop Panel.
 * Displays all 4 active blueprint improvements, advancement pips, completed status,
 * and a 1-tap Build Improvement action (requires a survivor at the Colony + Action Die 3+).
 */
@Composable
fun DowImprovementsWorkshopCard(
    state: DowGameState,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onBuildImprovement: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.settings.hasModule(DowModule.IMPROVEMENTS) || state.colony.improvements.isEmpty()) return

    val haptics = rememberBoardHaptics()
    val hasIncomplete = state.colony.improvements.any { !it.completed }
    val atColony = selectedSurvivor != null && !selectedSurvivor.isDead && selectedSurvivor.locationId == DowBoard.COLONY_ID
    val canBuild = isMyTurn && atColony && hasIncomplete && (selectedDieValue != null && selectedDieValue >= 3)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_colony_improvements_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = strings.workshop,
                        tint = BurnishedGold,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = "${strings.workshop.uppercase()} · ${strings.t("COLONY IMPROVEMENTS", "بهسازی‌های کلنی")}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = strings.t("Spend Die 3+ at Colony to advance", "خرج تاس ۳+ در کلنی برای پیشرفت"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (isMyTurn && hasIncomplete) {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onBuildImprovement()
                        },
                        enabled = canBuild,
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("dow_hub_build_improvement_btn"),
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${strings.t("Build", "ساخت")} (${strings.digit(3)}+)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }

            state.colony.improvements.forEach { impState ->
                val def = DowModules.improvementById(impState.improvementId) ?: return@forEach
                val title = if (strings.isPersian) def.nameFa else def.nameEn
                val desc = if (strings.isPersian) def.textFa else def.textEn
                val required = def.requiredAdvancement.coerceAtLeast(1)

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (impState.completed) {
                        ImperialJade.copy(alpha = 0.14f)
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                    },
                    border = BorderStroke(
                        width = if (impState.completed) 1.3.dp else 1.dp,
                        color = if (impState.completed) ImperialJade else MaterialTheme.colorScheme.outlineVariant,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                if (impState.completed) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = strings.t("Completed", "تکمیل‌شده"),
                                        tint = ImperialJade,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (impState.completed) {
                                    strings.t("ACTIVE", "فعال")
                                } else {
                                    strings.ratio(impState.advancement, required)
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (impState.completed) ImperialJade else BurnishedGold,
                            )
                        }

                        // Advancement Pip Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            for (pip in 1..required) {
                                val filled = impState.completed || pip <= impState.advancement
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(
                                            when {
                                                impState.completed -> ImperialJade
                                                filled -> BurnishedGold
                                                else -> MaterialTheme.colorScheme.surface
                                            },
                                        )
                                        .border(
                                            width = 0.7.dp,
                                            color = MaterialTheme.colorScheme.outlineVariant,
                                            shape = RoundedCornerShape(3.dp),
                                        ),
                                )
                            }
                        }

                        Text(
                            text = desc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/**
 * The Long Night — Raxxon Pharmaceutical Lab Containment Panel.
 * Displays the active Experiment card, the 2-die containment code lock, placed dice,
 * special zombie count, and a 1-tap Contain Raxxon button (or quick jump to inspect Raxxon).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowRaxxonContainmentCard(
    raxxon: DowRaxxonState,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieValue: Int?,
    strings: DowStrings,
    onContainRaxxon: () -> Unit,
    onInspectRaxxon: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val expDef = DowModules.experimentById(raxxon.currentExperimentId)
    val atRaxxon = selectedSurvivor != null && !selectedSurvivor.isDead && selectedSurvivor.locationId == DowBoard.RAXXON
    val locked = raxxon.placedDice.size >= 2
    val matchesCode = selectedDieValue != null && selectedDieValue in raxxon.containmentCode
    val canContain = isMyTurn && atRaxxon && !locked && matchesCode

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_raxxon_containment_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.4.dp,
            color = if (locked) ImperialJade else DeadOfWinterPalette.DespairViolet,
        ),
        shadowElevation = 4.dp,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Default.Biotech,
                        contentDescription = strings.special,
                        tint = DeadOfWinterPalette.DespairViolet,
                        modifier = Modifier.size(18.dp),
                    )
                    Column {
                        Text(
                            text = strings.t("RAXXON CONTAINMENT LOCK", "قفل مهار آزمایشگاه راکسون"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = expDef?.let { if (strings.isPersian) it.nameFa else it.nameEn }
                                ?: strings.t("No active specimen", "آزمودنی فعالی وجود ندارد"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.DespairViolet,
                        )
                    }
                }
                if (raxxon.specialZombies > 0) {
                    DowTokenPill(
                        icon = Icons.Default.Warning,
                        labelText = strings.special,
                        valueText = strings.digit(raxxon.specialZombies),
                        tint = DeadOfWinterPalette.BiohazardCrimson,
                        contentDescription = strings.special,
                    )
                }
            }

            if (expDef != null) {
                Text(
                    text = if (strings.isPersian) expDef.textFa else expDef.textEn,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Containment Code Lock Row
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, DeadOfWinterPalette.DespairViolet.copy(alpha = 0.6f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (locked) ImperialJade else DeadOfWinterPalette.DespairViolet,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "${strings.t("Code", "رمز")}: ${raxxon.containmentCode.joinToString(" / ") { strings.digit(it) }}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (locked) ImperialJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (locked) ImperialJade else MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Text(
                        text = if (locked) {
                            strings.t("CONTAINED (2/2)", "مهار شد (۲/۲)")
                        } else {
                            "${strings.t("Placed", "تاس‌ها")}: ${strings.ratio(raxxon.placedDice.size, 2)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (locked) ImperialJade else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isMyTurn && atRaxxon && !locked) {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onContainRaxxon()
                        },
                        enabled = canContain,
                        colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.DespairViolet),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("dow_contain_raxxon_btn"),
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.containRaxxon,
                            color = IvoryCardSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (onInspectRaxxon != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onInspectRaxxon()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .testTag("dow_hub_inspect_raxxon_btn"),
                    ) {
                        Text(strings.t("Inspect Raxxon Lab", "بررسی آزمایشگاه راکسون"), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

/**
 * Warring Colonies — Lone Wolf Den Shelter Panel.
 * Tracks the Lone Wolf player's private Morale, Food, Waste, and Completed Missions.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowLoneWolfDenCard(
    loneWolf: DowLoneWolfState,
    strings: DowStrings,
    onInspectDen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_lone_wolf_den_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.3.dp, DeadOfWinterPalette.GlacierIceDeep),
        shadowElevation = 4.dp,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Pets,
                        contentDescription = strings.loneWolf,
                        tint = DeadOfWinterPalette.GlacierIceDeep,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = strings.t("LONE WOLF DEN", "پناهگاه گرگ تنها"),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onInspectDen()
                    },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 36.dp),
                ) {
                    Text(strings.t("Inspect Den", "بررسی پناهگاه"), style = MaterialTheme.typography.labelSmall)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowTokenPill(
                    icon = Icons.Default.Favorite,
                    labelText = strings.morale,
                    valueText = strings.digit(loneWolf.morale),
                    tint = DeadOfWinterPalette.MoraleHeart,
                    contentDescription = strings.morale,
                )
                DowTokenPill(
                    icon = Icons.Default.Restaurant,
                    labelText = strings.food,
                    valueText = strings.digit(loneWolf.food),
                    tint = DeadOfWinterPalette.SymbolFood,
                    contentDescription = strings.food,
                )
                DowTokenPill(
                    icon = Icons.Default.DeleteOutline,
                    labelText = strings.waste,
                    valueText = strings.digit(loneWolf.waste.size),
                    tint = DeadOfWinterPalette.WasteMoss,
                    contentDescription = strings.waste,
                )
                DowTokenPill(
                    icon = Icons.Default.Flag,
                    labelText = strings.t("Missions", "مأموریت‌ها"),
                    valueText = strings.ratio(loneWolf.completedMissions, loneWolf.missionIds.size.coerceAtLeast(1)),
                    tint = BurnishedGold,
                    contentDescription = strings.t("Missions", "مأموریت‌ها"),
                )
            }
        }
    }
}
