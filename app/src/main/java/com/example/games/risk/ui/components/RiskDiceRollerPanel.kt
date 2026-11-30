package com.example.games.risk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.saveable.rememberSaveable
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

private val DefenderCobalt = Color(0xFF1D4E89)
private val DefenderCobaltDeep = Color(0xFF11325C)
private val AttackerCrimsonDeep = Color(0xFF7B1111)

enum class RiskDiceInputMode {
    DIGITAL,
    MANUAL,
}

/**
 * Custom Tactical Dice Roller component for Risk: Global Conquest.
 * Engineered with clean multi-row responsive stacking so zero labels or pills overlap
 * inside either the collapsible landscape command dock or compact widths in English & Persian.
 */
@Composable
fun RiskDiceRollerPanel(
    originArmies: Int,
    targetArmies: Int,
    selectedAttackDice: Int,
    lastBattleReport: RiskBattleReport?,
    allowManualDiceInput: Boolean,
    strings: RiskStringBundle,
    onSelectAttackDice: (Int) -> Unit,
    onRollDigital: () -> Unit,
    onRollManualDice: (attackerDice: List<Int>, defenderDice: List<Int>) -> Unit,
    onQuickBlitz: (stopAtArmies: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()

    val maxAtkDice = (originArmies - 1).coerceIn(1, 3)
    val activeAtkCount = selectedAttackDice.coerceIn(1, maxAtkDice)
    val defDiceCount = targetArmies.coerceIn(1, 2)
    val maxKeepFloor = (originArmies - 1).coerceIn(1, 3)

    var inputMode by rememberSaveable { mutableStateOf(RiskDiceInputMode.DIGITAL) }
    val effectiveMode = if (allowManualDiceInput) inputMode else RiskDiceInputMode.DIGITAL

    var manualAtkValues by remember { mutableStateOf(listOf(6, 5, 4)) }
    var manualDefValues by remember { mutableStateOf(listOf(5, 3)) }
    var focusedDieSlot by remember { mutableStateOf("ATK_0") }

    var blitzKeepArmies by remember(originArmies) { mutableIntStateOf(1.coerceAtMost(maxKeepFloor)) }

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

    val trayBg = if (isDark) Color(0xFF221916) else Color(0xFFF6EFE2)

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
            // Header row: Dice Tray Title
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Casino,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = strings.diceRollerTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            // Dedicated Full-Width Mode Switch Row (Zero title overlap!)
            if (allowManualDiceInput) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ModeTogglePill(
                        label = strings.digitalRollMode,
                        icon = Icons.Default.Casino,
                        selected = effectiveMode == RiskDiceInputMode.DIGITAL,
                        testTag = "risk_dice_mode_digital",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.cardTap()
                            inputMode = RiskDiceInputMode.DIGITAL
                        },
                    )
                    ModeTogglePill(
                        label = strings.manualInputMode,
                        icon = Icons.Default.Edit,
                        selected = effectiveMode == RiskDiceInputMode.MANUAL,
                        testTag = "risk_dice_mode_manual",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            haptics.cardTap()
                            inputMode = RiskDiceInputMode.MANUAL
                        },
                    )
                }
            } else {
                Text(
                    text = strings.onlineFairRngNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Dedicated Row 1: Attacker Dice Count Selector (1 / 2 / 3)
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
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (1..maxAtkDice).forEach { count ->
                        val isChosen = activeAtkCount == count
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onSelectAttackDice(count)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) LacquerRed else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                            ),
                            modifier = Modifier
                                .size(width = 36.dp, height = 34.dp)
                                .testTag("risk_dice_chip_$count"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.digits(count),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isChosen) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Dedicated Row 2: Blitz Garrison Keep Floor (1 / 2 / 3)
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
                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        (1..maxKeepFloor).forEach { keep ->
                            val isChosen = blitzKeepArmies == keep
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    blitzKeepArmies = keep
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (isChosen) BurnishedGold else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isChosen) BurnishedGoldBright else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .size(width = 34.dp, height = 30.dp)
                                    .testTag("risk_blitz_keep_$keep"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = strings.digits(keep),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (isChosen) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Center Tactile Dice Tray (Digital result preview OR Manual Input picker)
            if (effectiveMode == RiskDiceInputMode.MANUAL) {
                val atkSlice = manualAtkValues.take(activeAtkCount)
                val defSlice = manualDefValues.take(defDiceCount)

                Text(
                    text = strings.tapDieToCycleHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGold,
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Attacker Manual Dice Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.attackerLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LacquerRed,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            atkSlice.forEachIndexed { idx, value ->
                                val slot = "ATK_$idx"
                                RiskTactileDie(
                                    value = value,
                                    isAttacker = true,
                                    selected = focusedDieSlot == slot,
                                    size = 38.dp,
                                    contentDesc = "Attacker die ${idx + 1}: $value",
                                    modifier = Modifier.testTag("risk_manual_atk_die_$idx"),
                                    onClick = {
                                        haptics.cardTap()
                                        focusedDieSlot = slot
                                        val nextVal = if (value >= 6) 1 else value + 1
                                        manualAtkValues = manualAtkValues.toMutableList().apply { set(idx, nextVal) }
                                    },
                                )
                            }
                        }
                    }

                    // Defender Manual Dice Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.defenderLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DefenderCobalt,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            defSlice.forEachIndexed { idx, value ->
                                val slot = "DEF_$idx"
                                RiskTactileDie(
                                    value = value,
                                    isAttacker = false,
                                    selected = focusedDieSlot == slot,
                                    size = 38.dp,
                                    contentDesc = "Defender die ${idx + 1}: $value",
                                    modifier = Modifier.testTag("risk_manual_def_die_$idx"),
                                    onClick = {
                                        haptics.cardTap()
                                        focusedDieSlot = slot
                                        val nextVal = if (value >= 6) 1 else value + 1
                                        manualDefValues = manualDefValues.toMutableList().apply { set(idx, nextVal) }
                                    },
                                )
                            }
                        }
                    }
                }

                // Quick 1..6 Pip Face Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val isAtkFocus = focusedDieSlot.startsWith("ATK_")
                    val idx = focusedDieSlot.substringAfter("_").toIntOrNull() ?: 0
                    val currentVal = if (isAtkFocus) {
                        manualAtkValues.getOrElse(idx) { 6 }
                    } else {
                        manualDefValues.getOrElse(idx) { 5 }
                    }

                    (1..6).forEach { pip ->
                        val isChosen = currentVal == pip
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                if (isAtkFocus && idx in manualAtkValues.indices) {
                                    manualAtkValues = manualAtkValues.toMutableList().apply { set(idx, pip) }
                                } else if (!isAtkFocus && idx in manualDefValues.indices) {
                                    manualDefValues = manualDefValues.toMutableList().apply { set(idx, pip) }
                                }
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isChosen) {
                                if (isAtkFocus) LacquerRed else DefenderCobalt
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isChosen) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .testTag("risk_manual_pip_$pip"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = strings.digits(pip),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isChosen) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            } else {
                AnimatedVisibility(visible = lastBattleReport != null) {
                    lastBattleReport?.let { report ->
                        BattleComparisonBanner(
                            report = report,
                            rollRotation = rollShake.value,
                            strings = strings,
                        )
                    }
                }
            }

            // Primary Combat Action Buttons (compact horizontal padding so English & Persian never clip!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        if (effectiveMode == RiskDiceInputMode.MANUAL) {
                            onRollManualDice(
                                manualAtkValues.take(activeAtkCount),
                                manualDefValues.take(defDiceCount),
                            )
                        } else {
                            onRollDigital()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("risk_roll_volley_btn"),
                ) {
                    Icon(
                        imageVector = if (effectiveMode == RiskDiceInputMode.MANUAL) Icons.Default.Edit else Icons.Default.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (effectiveMode == RiskDiceInputMode.MANUAL) strings.resolveManualRollBtn else strings.rollVolleyBtn,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Button(
                    onClick = {
                        haptics.cardTap()
                        onQuickBlitz(blitzKeepArmies)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = MahoganyInk,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("risk_auto_blitz_btn"),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = strings.quickBlitzBtn,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.4f)),
        modifier = modifier
            .height(34.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MahoganyInk else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (selected) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun BattleComparisonBanner(
    report: RiskBattleReport,
    rollRotation: Float,
    strings: RiskStringBundle,
) {
    val targetName = RiskWorldAtlas.byId[report.toTerritoryId]?.name(strings.isPersian) ?: report.toTerritoryId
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
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.graphicsLayer { rotationZ = rollRotation },
                ) {
                    report.attackerDice.forEach { dieVal ->
                        RiskTactileDie(
                            value = dieVal,
                            isAttacker = true,
                            selected = false,
                            size = 24.dp,
                            contentDesc = "Attacker rolled $dieVal",
                        )
                    }
                    Text(
                        text = "⚔",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BurnishedGold,
                        modifier = Modifier.padding(horizontal = 2.dp),
                    )
                    report.defenderDice.forEach { dieVal ->
                        RiskTactileDie(
                            value = dieVal,
                            isAttacker = false,
                            selected = false,
                            size = 24.dp,
                            contentDesc = "Defender rolled $dieVal",
                        )
                    }
                }
                Text(
                    text = "-${strings.digits(report.attackerLosses)} / -${strings.digits(report.defenderLosses)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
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
) {
    val safeVal = value.coerceIn(1, 6)
    val baseModifier = modifier
        .size(size)
        .clip(RoundedCornerShape(8.dp))
        .semantics { contentDescription = contentDesc }
        .let { m ->
            if (onClick != null) m.clickable(role = Role.Button, onClick = onClick) else m
        }

    Box(modifier = baseModifier) {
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
                color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.72f),
                cornerRadius = corner,
                style = Stroke(width = if (selected) 3.2f else 1.6f),
            )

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
}
