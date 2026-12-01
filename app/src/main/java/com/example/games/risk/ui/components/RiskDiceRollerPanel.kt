package com.example.games.risk.ui.components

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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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

/**
 * Attack-first Tactical Dice Roller for Risk: Global Conquest.
 * Places the primary Attack (`Roll Volley`) and `Quick-Blitz` CTA buttons at the very top
 * (defaulting to maximum legal forces) directly above the Attack Dice and Blitz Keep option selectors.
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
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = rememberBoardHaptics()

    val maxAtkDice = (originArmies - 1).coerceIn(1, 3)
    val activeAtkCount = selectedAttackDice.coerceIn(1, maxAtkDice)
    val maxKeepFloor = (originArmies - 1).coerceIn(1, 3)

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
                        .weight(1.15f)
                        .height(50.dp)
                        .testTag("risk_roll_volley_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Casino,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = "${strings.rollVolleyBtn} (${strings.digits(activeAtkCount)})",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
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
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .height(50.dp)
                        .testTag("risk_auto_blitz_btn"),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = strings.quickBlitzBtn,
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
