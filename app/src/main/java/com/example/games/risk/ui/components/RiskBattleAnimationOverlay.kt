package com.example.games.risk.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Immutable
data class RiskBattleAnimationEvent(
    val eventId: String,
    val report: RiskBattleReport,
    val attackerName: String,
    val attackerColorIndex: Int,
    val defenderName: String,
    val defenderColorIndex: Int,
    val isManualDice: Boolean = false,
)

/**
 * Animated tabletop battle dice overlay rendered directly on top of the Risk world map
 * whenever an attack resolves (Digital Volley, Manual Dice Input, or Quick-Blitz auto-roll).
 */
@Composable
fun RiskBattleAnimationOverlay(
    event: RiskBattleAnimationEvent?,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    autoDismissEnabled: Boolean = true,
) {
    AnimatedVisibility(
        visible = event != null,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.88f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        ),
        exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.94f),
        modifier = modifier.fillMaxSize(),
    ) {
        if (event != null) {
            BattleAnimationCardStage(
                event = event,
                strings = strings,
                onDismiss = onDismiss,
                autoDismissEnabled = autoDismissEnabled,
            )
        }
    }
}

@Composable
private fun BattleAnimationCardStage(
    event: RiskBattleAnimationEvent,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
    autoDismissEnabled: Boolean = true,
) {
    val report = event.report
    val fromName = RiskWorldAtlas.byId[report.fromTerritoryId]?.name(strings.isPersian) ?: report.fromTerritoryId
    val toName = RiskWorldAtlas.byId[report.toTerritoryId]?.name(strings.isPersian) ?: report.toTerritoryId
    val atkFactionColor = riskFactionColor(event.attackerColorIndex)
    val defFactionColor = riskFactionColor(event.defenderColorIndex)

    val atkSlide = remember(event.eventId) { Animatable(-46f) }
    val defSlide = remember(event.eventId) { Animatable(46f) }
    val dieSpin = remember(event.eventId) { Animatable(-24f) }
    val resultReveal = remember(event.eventId) { Animatable(0f) }

    LaunchedEffect(event.eventId) {
        launch {
            atkSlide.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
        launch {
            defSlide.animateTo(
                0f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
        launch {
            dieSpin.animateTo(
                0f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        delay(220L)
        resultReveal.animateTo(1f, tween(240))
        if (autoDismissEnabled) {
            val holdMs = if (report.conquered || report.wasBlitz) 3200L else 2300L
            delay(holdMs)
            onDismiss()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("risk_battle_animation_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // Dimmed backdrop scrim (tap outside card to dismiss immediately)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x5A120B08))
                .clickable(onClick = onDismiss),
        )

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MahoganyInk.copy(alpha = 0.95f),
            border = BorderStroke(
                width = 2.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        if (report.conquered) ImperialJade else LacquerRed,
                        BurnishedGoldBright,
                        if (report.conquered) ImperialJade else Color(0xFF1D4E89),
                    )
                ),
            ),
            shadowElevation = 14.dp,
            modifier = Modifier
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .widthIn(max = 350.dp)
                .fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Mode Badge (Quick-Blitz / Manual Dice / Volley Clash)
                val (badgeIcon, badgeLabel, badgeBg, badgeFg) = when {
                    report.wasBlitz -> Quadruple(
                        Icons.Default.Bolt,
                        "${strings.battleBlitzBadge} · ${strings.digits(report.roundsFought)} ${strings.roundsLabel}",
                        BurnishedGold,
                        MahoganyInk,
                    )
                    event.isManualDice -> Quadruple(
                        Icons.Default.Edit,
                        strings.battleManualBadge,
                        Color(0xFF3A2A22),
                        BurnishedGoldBright,
                    )
                    else -> Quadruple(
                        Icons.Default.Casino,
                        strings.battleVolleyBadge,
                        LacquerRed,
                        IvoryCardSurface,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = badgeBg,
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .semantics(mergeDescendants = true) {}
                        .testTag("risk_battle_overlay_mode_badge"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(13.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                            ),
                            color = badgeFg,
                        )
                    }
                }

                // Territory Matchup Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(atkFactionColor),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = fromName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "  ⚔  ",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                    )
                    Text(
                        text = toName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.width(5.dp))
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(defFactionColor),
                    )
                }

                // Pairwise Dice Duel Visualization
                val maxRows = maxOf(report.attackerDice.size, report.defenderDice.size)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF140D0B))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (idx in 0 until maxRows) {
                        val atkDie = report.attackerDice.getOrNull(idx)
                        val defDie = report.defenderDice.getOrNull(idx)
                        val isPair = atkDie != null && defDie != null
                        val atkWonPair = atkDie != null && defDie != null && atkDie > defDie

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            // Attacker Die Slot
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        translationX = atkSlide.value
                                        rotationZ = dieSpin.value
                                    },
                            ) {
                                if (atkDie != null) {
                                    RiskTactileDie(
                                        value = atkDie,
                                        isAttacker = true,
                                        selected = isPair && atkWonPair,
                                        size = 32.dp,
                                        contentDesc = "Attacker die $atkDie",
                                    )
                                    if (isPair && !atkWonPair) {
                                        Text(
                                            text = "-1",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFF6B6B),
                                            modifier = Modifier.graphicsLayer { alpha = resultReveal.value },
                                        )
                                    }
                                }
                            }

                            // Center Duel Comparator
                            Box(
                                modifier = Modifier
                                    .width(50.dp)
                                    .graphicsLayer { alpha = resultReveal.value },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (isPair) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (atkWonPair) ImperialJade.copy(alpha = 0.25f) else Color(0xFF1D4E89).copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, if (atkWonPair) ImperialJade else Color(0xFF5CA0EE)),
                                    ) {
                                        Text(
                                            text = if (atkWonPair) ">" else "≤",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (atkWonPair) BurnishedGoldBright else IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 1.dp),
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "·",
                                        color = BurnishedGold.copy(alpha = 0.4f),
                                    )
                                }
                            }

                            // Defender Die Slot
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        translationX = defSlide.value
                                        rotationZ = -dieSpin.value
                                    },
                            ) {
                                if (defDie != null) {
                                    if (isPair && atkWonPair) {
                                        Text(
                                            text = "-1",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = Color(0xFFFF6B6B),
                                            modifier = Modifier.graphicsLayer { alpha = resultReveal.value },
                                        )
                                    }
                                    RiskTactileDie(
                                        value = defDie,
                                        isAttacker = false,
                                        selected = isPair && !atkWonPair,
                                        size = 32.dp,
                                        contentDesc = "Defender die $defDie",
                                    )
                                }
                            }
                        }
                    }
                }

                // Casualty & Conquest Outcome Strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_battle_overlay_outcome"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${event.attackerName}: -${strings.digits(report.attackerLosses)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (report.attackerLosses > 0) Color(0xFFFF8A80) else IvoryCardSurface.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${event.defenderName}: -${strings.digits(report.defenderLosses)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (report.defenderLosses > 0) Color(0xFF7BE8B7) else IvoryCardSurface.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                if (report.conquered) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(Icons.Default.Flag, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "${strings.conqueredBanner} $toName",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }

                Text(
                    text = strings.tapToDismissLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = BurnishedGold.copy(alpha = 0.85f),
                    modifier = Modifier
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 10.dp, vertical = 2.dp)
                        .testTag("risk_battle_overlay_dismiss"),
                )
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
