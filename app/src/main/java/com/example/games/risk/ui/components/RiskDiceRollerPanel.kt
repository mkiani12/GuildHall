package com.example.games.risk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
 * Supports:
 * - Digital Roll mode: choose 1–3 attacker dice, animated beveled Canvas pip dice, and live pairwise
 *   battle comparison readout.
 * - Manual Input mode: tap any attacker (1–3) or defender (1–2) die to cycle 1–6 or select exact
 *   values via the 1–6 pip bar, then resolve directly through the RiskEngine state machine.
 * - Quick-Blitz Auto-Roll button with optional garrison keep-floor (Keep 1 / 2 / 3) for rapid conquest.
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

    // Manual dice face state (up to 3 attacker dice and 2 defender dice, values 1..6)
    var manualAtkValues by remember { mutableStateOf(listOf(6, 5, 4)) }
    var manualDefValues by remember { mutableStateOf(listOf(5, 3)) }
    // Focused slot for quick 1–6 pip bar: "ATK_0", "ATK_1", "ATK_2", "DEF_0", "DEF_1"
    var focusedDieSlot by remember { mutableStateOf("ATK_0") }

    // Garrison keep floor for Quick-Blitz (1, 2, or 3)
    var blitzKeepArmies by remember(originArmies) { mutableIntStateOf(1.coerceAtMost(maxKeepFloor)) }

    // Tumble roll animation triggered whenever a new battle report arrives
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
            // Header row: Dice Tray title + Digital / Manual mode switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = strings.diceRollerTitle,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (allowManualDiceInput) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        ModeTogglePill(
                            label = strings.digitalRollMode,
                            icon = Icons.Default.Casino,
                            selected = effectiveMode == RiskDiceInputMode.DIGITAL,
                            testTag = "risk_dice_mode_digital",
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
                    )
                }
            }

            // Attacker Dice Count Selector (1 / 2 / 3) + Blitz Keep Floor Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = strings.attackDiceLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    (1..maxAtkDice).forEach { count ->
                        FilterChip(
                            selected = activeAtkCount == count,
                            onClick = {
                                haptics.cardTap()
                                onSelectAttackDice(count)
                            },
                            label = {
                                Text(
                                    text = strings.digits(count),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = LacquerRed,
                                selectedLabelColor = IvoryCardSurface,
                            ),
                            modifier = Modifier.testTag("risk_dice_chip_$count"),
                        )
                    }
                }

                if (maxKeepFloor > 1) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.keepArmiesLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        (1..maxKeepFloor).forEach { keep ->
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    blitzKeepArmies = keep
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (blitzKeepArmies == keep) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.testTag("risk_blitz_keep_$keep"),
                            ) {
                                Text(
                                    text = strings.digits(keep),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (blitzKeepArmies == keep) MahoganyInk else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Center Tactile Dice Tray (Digital preview/result OR interactive Manual Input)
            if (effectiveMode == RiskDiceInputMode.MANUAL) {
                val atkSlice = manualAtkValues.take(activeAtkCount)
                val defSlice = manualDefValues.take(defDiceCount)

                Text(
                    text = strings.tapDieToCycleHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = BurnishedGold,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.65f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    // Attacker Manual Dice
                    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    size = 44.dp,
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

                    Text(
                        text = "VS",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGold,
                    )

                    // Defender Manual Dice
                    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                                    size = 44.dp,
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

                // Quick 1..6 Pip Face Picker for the currently focused manual die
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                // Digital Mode: live beveled dice display (last battle report or ready tray)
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

            // Primary Combat Actions: Roll Volley / Resolve Manual Dice + Quick-Blitz Auto-Roll
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("risk_roll_volley_btn"),
                ) {
                    Icon(
                        imageVector = if (effectiveMode == RiskDiceInputMode.MANUAL) Icons.Default.Edit else Icons.Default.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (effectiveMode == RiskDiceInputMode.MANUAL) strings.resolveManualRollBtn else strings.rollVolleyBtn,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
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
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("risk_auto_blitz_btn"),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.quickBlitzBtn,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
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
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.4f)),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MahoganyInk else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = if (selected) MahoganyInk else MaterialTheme.colorScheme.onSurface,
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier.graphicsLayer { rotationZ = rollRotation },
            ) {
                report.attackerDice.forEach { dieVal ->
                    RiskTactileDie(
                        value = dieVal,
                        isAttacker = true,
                        selected = false,
                        size = 30.dp,
                        contentDesc = "Attacker rolled $dieVal",
                    )
                }
                Text(
                    text = "vs",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
                report.defenderDice.forEach { dieVal ->
                    RiskTactileDie(
                        value = dieVal,
                        isAttacker = false,
                        selected = false,
                        size = 30.dp,
                        contentDesc = "Defender rolled $dieVal",
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (report.conquered) {
                    Text(
                        text = "${strings.conqueredBanner} $targetName",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ImperialJade,
                    )
                }
                Text(
                    text = "${strings.lossesLabel}: -${strings.digits(report.attackerLosses)} / -${strings.digits(report.defenderLosses)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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

            // Beveled enamel body
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor)),
                cornerRadius = corner,
            )

            // Subtle upper specular highlight
            drawRoundRect(
                color = Color.White.copy(alpha = 0.14f),
                topLeft = Offset(w * 0.1f, h * 0.08f),
                size = Size(w * 0.8f, h * 0.28f),
                cornerRadius = CornerRadius(w * 0.16f, h * 0.16f),
            )

            // Gilded border (glowing bright gold when selected in manual input mode)
            drawRoundRect(
                color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.72f),
                cornerRadius = corner,
                style = Stroke(width = if (selected) 3.2f else 1.6f),
            )

            // Classic die pip coordinates (normalized 0..1)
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
