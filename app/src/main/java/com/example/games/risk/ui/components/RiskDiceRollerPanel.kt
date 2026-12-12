package com.example.games.risk.ui.components

import com.example.core.theme.RiskPalette
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.ui.RiskStringBundle

private val DefenderCobalt = RiskPalette.Cobalt_FF1D4E89
private val DefenderCobaltDeep = RiskPalette.Navy_FF11325C
private val AttackerCrimsonDeep = RiskPalette.Crimson_FF7B1111
private val RevisedQuickRollPresets = listOf(1, 3, 5, 10)
private const val REVISED_MAX_CUSTOM_ROLLS = 99

/**
 * Attack-first Tactical Dice Roller for Risk: Global Conquest.
 * Places the primary Attack (`Roll Volley`) and `Quick-Blitz` CTA buttons at the very top
 * (defaulting to maximum legal forces) directly above the Attack Dice and Blitz Keep option selectors.
 * In Revised Edition (2008), expands Quick-Roll with configurable simulation counts (1–99 rolls
 * or "Until Dominate / Out" until territory conquest or no attacking troops remain).
 */
@Composable
fun RiskDiceRollerPanel(
    originArmies: Int,
    targetArmies: Int,
    selectedAttackDice: Int,
    lastBattleReport: RiskBattleReport?,
    strings: RiskStringBundle,
    onSelectAttackDice: (Int) -> Unit,
    onRollDigital: () -> Unit,
    onQuickBlitz: (stopAtArmies: Int) -> Unit,
    modifier: Modifier = Modifier,
    isRevisedMode: Boolean = false,
    onQuickBlitzWithRounds: ((stopAtArmies: Int, maxRounds: Int?) -> Unit)? = null,
    attackerBonusDie: Boolean = false,
    attackerAirfieldPlusOne: Boolean = false,
    defenderCapitalExtraDie: Boolean = false,
    defenderBonusDie: Boolean = false,
    defenderAirfieldPlusOne: Boolean = false,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()

    val maxAtkDice = (originArmies - 1).coerceIn(1, 3)
    val activeAtkCount = selectedAttackDice.coerceIn(1, maxAtkDice)
    val maxKeepFloor = (originArmies - 1).coerceIn(1, 3)

    var blitzKeepArmies by remember(originArmies) { mutableIntStateOf(1.coerceAtMost(maxKeepFloor)) }
    var blitzUntilEnd by remember { mutableStateOf(true) }
    var blitzCustomRolls by remember { mutableIntStateOf(3) }
    val activeBlitzMaxRounds: Int? = if (!isRevisedMode || blitzUntilEnd) null else blitzCustomRolls

    val rollShake = remember { Animatable(0f) }
    LaunchedEffect(lastBattleReport) {
        if (lastBattleReport != null) {
            rollShake.snapTo(-14f)
            rollShake.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val trayBg = if (isDark) RiskPalette.Mahogany_FF221916 else RiskPalette.Ivory_FFF6EFE2

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = trayBg,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("risk_dice_roller_panel"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Primary Attack Action Buttons AT THE TOP (most commanders roll with max forces immediately!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        onRollDigital()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1.12f)
                        .height(50.dp)
                        .testTag("risk_roll_volley_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    val volleyCountLabel = if (attackerBonusDie) {
                        "${strings.digits(activeAtkCount)}+${strings.digits(1)}"
                    } else {
                        strings.digits(activeAtkCount)
                    }
                    Text(
                        text = "${strings.rollVolleyBtn} ($volleyCountLabel)",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        haptics.cardTap()
                        if (onQuickBlitzWithRounds != null) {
                            onQuickBlitzWithRounds(blitzKeepArmies, activeBlitzMaxRounds)
                        } else {
                            onQuickBlitz(blitzKeepArmies)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = MahoganyInk,
                    ),
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.98f)
                        .height(50.dp)
                        .testTag("risk_auto_blitz_btn"),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = if (isRevisedMode) strings.quickRollCtaLabel(activeBlitzMaxRounds) else strings.quickBlitzBtn,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2. Last Battle Dice Preview Strip
            AnimatedVisibility(visible = lastBattleReport != null) {
                lastBattleReport?.let { report ->
                    BattleComparisonBanner(
                        report = report,
                        rollRotation = rollShake.value,
                        strings = strings,
                    )
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.30f))

            // 3. Attack Options & Settings BELOW the primary attack buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.attackDiceLabel,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..maxAtkDice).forEach { count ->
                        val isChosen = activeAtkCount == count
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onSelectAttackDice(count)
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isChosen) LacquerRed else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isChosen) 2.dp else 1.dp,
                                color = if (isChosen) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                            ),
                            shadowElevation = if (isChosen) 4.dp else 0.dp,
                            modifier = Modifier
                                .size(width = 38.dp, height = 36.dp)
                                .testTag("risk_dice_chip_$count"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.digits(count),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (isChosen) FontWeight.Black else FontWeight.SemiBold,
                                    ),
                                    color = if (isChosen) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // 3B. Live Pre-Roll Combat Matchup Preview (Attacker Dice + Bonus + Airfield ⚔ Defender Dice + Capital + Bonus + Airfield)
            CombatDicePreviewStrip(
                baseAtkDice = activeAtkCount,
                baseDefDice = targetArmies.coerceIn(1, 2),
                attackerBonusDie = attackerBonusDie,
                attackerAirfieldPlusOne = attackerAirfieldPlusOne,
                defenderCapitalExtraDie = defenderCapitalExtraDie,
                defenderBonusDie = defenderBonusDie,
                defenderAirfieldPlusOne = defenderAirfieldPlusOne,
                strings = strings,
            )

            // 4. Revised Edition Quick-Roll Simulation Controls (Exact Roll Count or Until Dominate / No Troops Left)
            if (isRevisedMode) {
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.72f else 0.88f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.50f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_revised_quick_roll_panel"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bolt,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = strings.quickRollSimTitle,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (blitzUntilEnd) ImperialJade.copy(alpha = 0.22f) else BurnishedGold.copy(alpha = 0.24f),
                                border = BorderStroke(
                                    width = 0.8.dp,
                                    color = if (blitzUntilEnd) ImperialJade else BurnishedGold,
                                ),
                            ) {
                                Text(
                                    text = if (blitzUntilEnd) {
                                        strings.quickRollUnlimitedShort
                                    } else {
                                        "${strings.digits(blitzCustomRolls)}×"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.Black,
                                        fontSize = 10.sp,
                                    ),
                                    color = if (blitzUntilEnd) ImperialJade else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                )
                            }
                        }

                        // Mode A: Roll continuously until Dominate (Conquer) or No Attacking Troops Left
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                blitzUntilEnd = true
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (blitzUntilEnd) ImperialJade else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                width = if (blitzUntilEnd) 1.6.dp else 1.dp,
                                color = if (blitzUntilEnd) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            ),
                            shadowElevation = if (blitzUntilEnd) 3.dp else 0.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .semantics { selected = blitzUntilEnd }
                                .testTag("risk_blitz_mode_until_end"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AllInclusive,
                                    contentDescription = null,
                                    tint = if (blitzUntilEnd) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.quickRollUntilEndLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (blitzUntilEnd) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    ),
                                    color = if (blitzUntilEnd) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Mode B: Quick-select presets (1×, 3×, 5×, 10×)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            RevisedQuickRollPresets.forEach { preset ->
                                val isChosen = !blitzUntilEnd && blitzCustomRolls == preset
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        blitzUntilEnd = false
                                        blitzCustomRolls = preset
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isChosen) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        width = if (isChosen) 1.6.dp else 1.dp,
                                        color = if (isChosen) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.65f),
                                    ),
                                    shadowElevation = if (isChosen) 3.dp else 0.dp,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .semantics { selected = isChosen }
                                        .testTag("risk_blitz_rounds_$preset"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${strings.digits(preset)}×",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isChosen) FontWeight.Black else FontWeight.SemiBold,
                                            ),
                                            color = if (isChosen) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }

                        // Custom exact roll stepper (1..99 rolls)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.quickRollCustomLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        blitzUntilEnd = false
                                        blitzCustomRolls = (blitzCustomRolls - 1).coerceAtLeast(1)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("risk_blitz_rounds_dec"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = if (strings.isPersian) "کاهش تعداد پرتاب" else "Decrease rolls",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        blitzUntilEnd = false
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (!blitzUntilEnd) {
                                        BurnishedGold.copy(alpha = 0.28f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                    },
                                    border = BorderStroke(
                                        width = if (!blitzUntilEnd) 1.4.dp else 1.dp,
                                        color = if (!blitzUntilEnd) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                    ),
                                    modifier = Modifier
                                        .height(38.dp)
                                        .testTag("risk_blitz_rounds_value"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                    ) {
                                        Text(
                                            text = "${strings.digits(blitzCustomRolls)}×",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = if (!blitzUntilEnd) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                        )
                                    }
                                }

                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        blitzUntilEnd = false
                                        blitzCustomRolls = (blitzCustomRolls + 1).coerceAtMost(REVISED_MAX_CUSTOM_ROLLS)
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .size(38.dp)
                                        .testTag("risk_blitz_rounds_inc"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = if (strings.isPersian) "افزایش تعداد پرتاب" else "Increase rolls",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Blitz Garrison Keep Floor (1 / 2 / 3)
            if (maxKeepFloor > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${strings.quickBlitzBtn} · ${strings.keepArmiesLabel}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..maxKeepFloor).forEach { keep ->
                            val isChosen = blitzKeepArmies == keep
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    blitzKeepArmies = keep
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (isChosen) BurnishedGold else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    width = if (isChosen) 2.dp else 1.dp,
                                    color = if (isChosen) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                                ),
                                shadowElevation = if (isChosen) 4.dp else 0.dp,
                                modifier = Modifier
                                    .size(width = 36.dp, height = 34.dp)
                                    .testTag("risk_blitz_keep_$keep"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.digits(keep),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isChosen) FontWeight.Black else FontWeight.SemiBold,
                                        ),
                                        color = if (isChosen) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CombatDicePreviewStrip(
    baseAtkDice: Int,
    baseDefDice: Int,
    attackerBonusDie: Boolean,
    attackerAirfieldPlusOne: Boolean,
    defenderCapitalExtraDie: Boolean,
    defenderBonusDie: Boolean,
    defenderAirfieldPlusOne: Boolean,
    strings: RiskStringBundle,
) {
    val atkTotal = baseAtkDice + (if (attackerBonusDie) 1 else 0)
    val defTotal = baseDefDice + (if (defenderCapitalExtraDie) 1 else 0) + (if (defenderBonusDie) 1 else 0)
    val totalPreview = atkTotal + defTotal
    val previewDieSize = when {
        totalPreview >= 7 -> 17.dp
        totalPreview == 6 -> 18.dp
        else -> 20.dp
    }
    val itemSpacing = if (totalPreview >= 6) 2.dp else 3.dp

    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_combat_dice_preview"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacing),
                modifier = Modifier.weight(1f),
            ) {
                repeat(baseAtkDice) { i ->
                    RiskTactileDie(
                        value = (6 - i).coerceIn(1, 6),
                        isAttacker = true,
                        selected = false,
                        size = previewDieSize,
                        contentDesc = "Preview attacker die ${i + 1}",
                        modifier = Modifier.testTag("risk_preview_atk_die_$i"),
                    )
                }
                if (attackerBonusDie) {
                    RiskTactileDie(
                        value = 6,
                        isAttacker = true,
                        selected = true,
                        size = previewDieSize,
                        contentDesc = "Preview bonus attack die",
                        isBonusAccent = true,
                        customGlyph = "+",
                        modifier = Modifier.testTag("risk_preview_atk_bonus_die"),
                    )
                }
                if (attackerAirfieldPlusOne) {
                    ModifierPlusOneChip(
                        label = "+${strings.digits(1)}",
                        isAttacker = true,
                        modifier = Modifier.testTag("risk_preview_atk_plus_one"),
                    )
                }
            }

            Text(
                text = "⚔",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = BurnishedGold,
                modifier = Modifier.padding(horizontal = 4.dp),
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(itemSpacing, Alignment.End),
                modifier = Modifier.weight(1f),
            ) {
                if (defenderAirfieldPlusOne) {
                    ModifierPlusOneChip(
                        label = "+${strings.digits(1)}",
                        isAttacker = false,
                        modifier = Modifier.testTag("risk_preview_def_plus_one"),
                    )
                }
                repeat(baseDefDice) { i ->
                    RiskTactileDie(
                        value = (6 - i).coerceIn(1, 6),
                        isAttacker = false,
                        selected = false,
                        size = previewDieSize,
                        contentDesc = "Preview defender die ${i + 1}",
                        modifier = Modifier.testTag("risk_preview_def_die_$i"),
                    )
                }
                if (defenderCapitalExtraDie) {
                    RiskTactileDie(
                        value = 6,
                        isAttacker = false,
                        selected = true,
                        size = previewDieSize,
                        contentDesc = "Preview capital extra defense die",
                        isBonusAccent = true,
                        customGlyph = "★",
                        modifier = Modifier.testTag("risk_preview_def_capital_die"),
                    )
                }
                if (defenderBonusDie) {
                    RiskTactileDie(
                        value = 6,
                        isAttacker = false,
                        selected = true,
                        size = previewDieSize,
                        contentDesc = "Preview bonus defense die",
                        isBonusAccent = true,
                        customGlyph = "+",
                        modifier = Modifier.testTag("risk_preview_def_bonus_die"),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModifierPlusOneChip(
    label: String,
    isAttacker: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(5.dp),
        color = if (isAttacker) BurnishedGoldBright else RiskPalette.Cobalt_FF90CAF9,
        border = BorderStroke(0.8.dp, MahoganyInk),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Black,
                fontSize = 9.sp,
                lineHeight = 10.sp,
            ),
            color = MahoganyInk,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun BattleComparisonBanner(
    report: RiskBattleReport,
    rollRotation: Float,
    strings: RiskStringBundle,
) {
    val targetName = RiskWorldAtlas.byId[report.toTerritoryId]?.name(strings.isPersian) ?: report.toTerritoryId
    val atkRolled = report.allAttackerRolledDice()
    val defRolled = report.allDefenderRolledDice()
    val atkKept = report.effectiveAttackerKeptCount().coerceAtMost(atkRolled.size)
    val defKept = report.effectiveDefenderKeptCount().coerceAtMost(defRolled.size)
    val atkHasExplicit = report.attackerRolledDice.isNotEmpty()
    val defHasExplicit = report.defenderRolledDice.isNotEmpty()
    val atkBonus = report.attackerBonusApplied > 0 || (report.attackerDice.firstOrNull() ?: 0) > (atkRolled.firstOrNull()?.coerceAtMost(6) ?: 6)
    val defBonus = report.defenderBonusApplied > 0 || (report.defenderDice.firstOrNull() ?: 0) > (defRolled.firstOrNull()?.coerceAtMost(6) ?: 6)
    val totalDice = atkRolled.size + defRolled.size
    val dieSize = when {
        totalDice >= 7 -> 18.dp
        totalDice == 6 -> 20.dp
        else -> 24.dp
    }
    val dieSpacing = if (totalDice >= 7) 2.dp else 3.dp

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (report.conquered) ImperialJade.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, if (report.conquered) ImperialJade else BurnishedGold.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_last_battle_banner"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(dieSpacing),
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer { rotationZ = rollRotation },
                ) {
                    atkRolled.forEachIndexed { idx, raw ->
                        val isDropped = idx >= atkKept
                        val faceVal = if (idx == 0 && !atkHasExplicit && raw > 6) (raw - 1).coerceIn(1, 6) else raw.coerceIn(1, 6)
                        val effectiveVal = if (!isDropped) (report.attackerDice.getOrNull(idx) ?: faceVal) else faceVal
                        val showPlusOne = idx == 0 && !isDropped && (atkBonus || effectiveVal > faceVal)
                        RiskTactileDie(
                            value = faceVal,
                            isAttacker = true,
                            selected = false,
                            size = dieSize,
                            contentDesc = "Attacker rolled $effectiveVal",
                            isDropped = isDropped,
                            plusOneBadge = showPlusOne,
                        )
                    }
                    Text(
                        text = "⚔",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BurnishedGold,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    defRolled.forEachIndexed { idx, raw ->
                        val isDropped = idx >= defKept
                        val faceVal = if (idx == 0 && !defHasExplicit && raw > 6) (raw - 1).coerceIn(1, 6) else raw.coerceIn(1, 6)
                        val effectiveVal = if (!isDropped) (report.defenderDice.getOrNull(idx) ?: faceVal) else faceVal
                        val showPlusOne = idx == 0 && !isDropped && (defBonus || effectiveVal > faceVal)
                        RiskTactileDie(
                            value = faceVal,
                            isAttacker = false,
                            selected = false,
                            size = dieSize,
                            contentDesc = "Defender rolled $effectiveVal",
                            isDropped = isDropped,
                            plusOneBadge = showPlusOne,
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "-${strings.digits(report.attackerLosses)} / -${strings.digits(report.defenderLosses)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    if (report.wasBlitz && report.roundsFought > 1) {
                        val roundNote = if (report.requestedMaxRounds != null) {
                            "⚡ ${strings.digits(report.roundsFought)}/${strings.digits(report.requestedMaxRounds)}"
                        } else {
                            "⚡ ${strings.digits(report.roundsFought)} ${strings.roundsLabel}"
                        }
                        Text(
                            text = roundNote,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                            color = BurnishedGold,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (report.conquered) {
                Text(
                    text = "${strings.conqueredBanner} $targetName",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = ImperialJade,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Custom Canvas-drawn 3D-beveled tabletop pip die (Crimson Lacquer for Attacker, Admiral Cobalt for Defender).
 */
@Composable
fun RiskTactileDie(
    value: Int,
    isAttacker: Boolean,
    selected: Boolean,
    size: Dp,
    contentDesc: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    isDropped: Boolean = false,
    isBonusAccent: Boolean = false,
    plusOneBadge: Boolean = false,
    customGlyph: String? = null,
) {
    val safeVal = value.coerceIn(1, 6)
    val baseModifier = modifier
        .size(size)
        .clip(RoundedCornerShape(if (size <= 20.dp) 5.dp else 8.dp))
        .graphicsLayer { alpha = if (isDropped) 0.45f else 1f }
        .semantics { contentDescription = contentDesc }
        .let { m ->
            if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m
        }

    Box(modifier = baseModifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val corner = CornerRadius(w * 0.22f, h * 0.22f)

            val topColor = if (isAttacker) LacquerRed else DefenderCobalt
            val bottomColor = if (isAttacker) AttackerCrimsonDeep else DefenderCobaltDeep

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                cornerRadius = corner,
            )

            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.1f, h * 0.08f),
                size = Size(w * 0.8f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.16f, h * 0.16f),
            )

            drawRoundRect(
                color = when {
                    isDropped -> IvoryCardSurface.copy(alpha = 0.26f)
                    selected || isBonusAccent -> BurnishedGoldBright
                    else -> BurnishedGold.copy(alpha = 0.72f)
                },
                cornerRadius = corner,
                style = Stroke(width = if (selected || isBonusAccent) 2.6f else 1.5f),
            )

            if (customGlyph == null) {
                val pips = when (safeVal) {
                    1 -> listOf(0.5f to 0.5f)
                    2 -> listOf(0.28f to 0.28f, 0.72f to 0.72f)
                    3 -> listOf(0.28f to 0.28f, 0.5f to 0.5f, 0.72f to 0.72f)
                    4 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.28f to 0.72f, 0.72f to 0.72f)
                    5 -> listOf(0.28f to 0.28f, 0.72f to 0.28f, 0.5f to 0.5f, 0.28f to 0.72f, 0.72f to 0.72f)
                    else -> listOf(
                        0.28f to 0.24f, 0.72f to 0.24f,
                        0.28f to 0.50f, 0.72f to 0.50f,
                        0.28f to 0.76f, 0.72f to 0.76f,
                    )
                }
                val pipRadius = w * 0.092f
                pips.forEach { (nx, ny) ->
                    val center = Offset(w * nx, h * ny)
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.3f),
                        radius = pipRadius,
                        center = center + Offset(0f, 1.2f),
                    )
                    drawCircle(
                        color = IvoryCardSurface,
                        radius = pipRadius,
                        center = center,
                    )
                }
            }
        }
        if (customGlyph != null) {
            Text(
                text = customGlyph,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Black,
                    fontSize = (size.value * 0.58f).coerceIn(8f, 15f).sp,
                    lineHeight = (size.value * 0.62f).coerceIn(9f, 16f).sp,
                ),
                color = BurnishedGoldBright,
                maxLines = 1,
            )
        }
        if (plusOneBadge && !isDropped) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = BurnishedGoldBright,
                border = BorderStroke(0.5.dp, MahoganyInk),
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Text(
                    text = "+1",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = 6.5.sp,
                        lineHeight = 7.sp,
                    ),
                    color = MahoganyInk,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}
