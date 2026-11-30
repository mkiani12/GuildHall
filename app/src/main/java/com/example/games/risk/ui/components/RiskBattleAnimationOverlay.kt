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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
 * Compact, non-blocking Tumbling Dice Duel Card anchored cleanly over the Risk map so players
 * watch the on-map cannonball salvo & defender shield flash while reading exact tumbling dice
 * comparisons and casualties.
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
        enter = fadeIn(tween(160)) + slideInVertically(initialOffsetY = { it / 3 }) + scaleIn(
            initialScale = 0.90f,
            animationSpec = spring(dampingRatio = 0.74f, stiffness = Spring.StiffnessMedium),
        ),
        exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { it / 3 }) + scaleOut(targetScale = 0.94f),
        modifier = modifier,
    ) {
        if (event != null) {
            TumblingDiceDuelCard(
                event = event,
                strings = strings,
                onDismiss = onDismiss,
                autoDismissEnabled = autoDismissEnabled,
            )
        }
    }
}

@Composable
private fun TumblingDiceDuelCard(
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

    val atkSlide = remember(event.eventId) { Animatable(-34f) }
    val defSlide = remember(event.eventId) { Animatable(34f) }
    val dieSpin = remember(event.eventId) { Animatable(-28f) }
    val resultReveal = remember(event.eventId) { Animatable(0f) }

    // Rapid tumbling pip-shuffle ticks before locking onto final dice faces
    var tumbleTick by remember(event.eventId) { mutableIntStateOf(if (event.isManualDice) 0 else 4) }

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
                spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessMediumLow),
            )
        }
        if (!event.isManualDice) {
            for (step in 4 downTo 1) {
                tumbleTick = step
                delay(65L)
            }
            tumbleTick = 0
        } else {
            delay(140L)
        }
        resultReveal.animateTo(1f, tween(220))
        if (autoDismissEnabled) {
            val holdMs = if (report.conquered || report.wasBlitz) 3000L else 2200L
            delay(holdMs)
            onDismiss()
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MahoganyInk.copy(alpha = 0.94f),
        border = BorderStroke(
            width = 1.8.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    if (report.conquered) ImperialJade else LacquerRed,
                    BurnishedGoldBright,
                    if (report.conquered) ImperialJade else Color(0xFF1D4E89),
                )
            ),
        ),
        shadowElevation = 12.dp,
        modifier = Modifier
            .padding(horizontal = 10.dp, vertical = 6.dp)
            .widthIn(min = 240.dp, max = 330.dp)
            .clickable(onClick = onDismiss)
            .testTag("risk_battle_animation_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Top Row: Mode Badge + Compact Dismiss Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                val (badgeIcon, badgeLabel, badgeBg, badgeFg) = when {
                    report.wasBlitz -> Quadruple(
                        Icons.Default.Bolt,
                        "${strings.battleBlitzBadge} · ${strings.digits(report.roundsFought)}",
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
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(badgeIcon, contentDescription = null, tint = badgeFg, modifier = Modifier.size(12.dp))
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                            ),
                            color = badgeFg,
                            maxLines = 1,
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("risk_battle_overlay_dismiss"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = strings.tapToDismissLabel,
                        tint = BurnishedGold.copy(alpha = 0.85f),
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            // Territory Matchup Header (weight(1f, fill = false) guarantees zero text overlap or clipping)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(atkFactionColor),
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = fromName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Text(
                    text = "  ⚔  ",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = BurnishedGoldBright,
                )
                Text(
                    text = toName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start,
                    modifier = Modifier.weight(1f, fill = false),
                )
                Spacer(Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(defFactionColor),
                )
            }

            // Pairwise Tumbling Dice Duel Strip
            val maxRows = maxOf(report.attackerDice.size, report.defenderDice.size)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF140D0B))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (idx in 0 until maxRows) {
                    val atkDie = report.attackerDice.getOrNull(idx)
                    val defDie = report.defenderDice.getOrNull(idx)
                    val isPair = atkDie != null && defDie != null
                    val atkWonPair = atkDie != null && defDie != null && atkDie > defDie

                    val shownAtk = atkDie?.let {
                        if (tumbleTick > 0) ((it + tumbleTick * 2 + idx) % 6) + 1 else it
                    }
                    val shownDef = defDie?.let {
                        if (tumbleTick > 0) ((it + tumbleTick * 3 + idx + 1) % 6) + 1 else it
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        // Attacker Die
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    translationX = atkSlide.value
                                    rotationZ = dieSpin.value + if (tumbleTick > 0) (tumbleTick * 11f) else 0f
                                },
                        ) {
                            if (shownAtk != null) {
                                RiskTactileDie(
                                    value = shownAtk,
                                    isAttacker = true,
                                    selected = tumbleTick == 0 && isPair && atkWonPair,
                                    size = 30.dp,
                                    contentDesc = "Attacker die $shownAtk",
                                )
                                if (isPair && !atkWonPair) {
                                    Text(
                                        text = "-${strings.digits(1)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFFFF6B6B),
                                        modifier = Modifier.graphicsLayer { alpha = resultReveal.value },
                                    )
                                }
                            }
                        }

                        // Center Duel Comparator (Sword vs Shield)
                        Box(
                            modifier = Modifier
                                .width(46.dp)
                                .graphicsLayer { alpha = resultReveal.value },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (isPair) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (atkWonPair) ImperialJade.copy(alpha = 0.25f) else Color(0xFF1D4E89).copy(alpha = 0.42f),
                                    border = BorderStroke(1.dp, if (atkWonPair) ImperialJade else Color(0xFF64B5F6)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        if (!atkWonPair) {
                                            Icon(
                                                imageVector = Icons.Default.Shield,
                                                contentDescription = null,
                                                tint = Color(0xFF90CAF9),
                                                modifier = Modifier.size(10.dp),
                                            )
                                        }
                                        Text(
                                            text = if (atkWonPair) ">" else "≤",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (atkWonPair) BurnishedGoldBright else IvoryCardSurface,
                                        )
                                    }
                                }
                            } else {
                                Text(text = "·", color = BurnishedGold.copy(alpha = 0.4f))
                            }
                        }

                        // Defender Die
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.End),
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    translationX = defSlide.value
                                    rotationZ = -dieSpin.value - if (tumbleTick > 0) (tumbleTick * 11f) else 0f
                                },
                        ) {
                            if (shownDef != null) {
                                if (isPair && atkWonPair) {
                                    Text(
                                        text = "-${strings.digits(1)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = Color(0xFFFF6B6B),
                                        modifier = Modifier.graphicsLayer { alpha = resultReveal.value },
                                    )
                                }
                                RiskTactileDie(
                                    value = shownDef,
                                    isAttacker = false,
                                    selected = tumbleTick == 0 && isPair && !atkWonPair,
                                    size = 30.dp,
                                    contentDesc = "Defender die $shownDef",
                                )
                            }
                        }
                    }
                }
            }

            // Casualty & Conquest Outcome Strip (safe weight split so names never collide)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("risk_battle_overlay_outcome"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${event.attackerName}: -${strings.digits(report.attackerLosses)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (report.attackerLosses > 0) Color(0xFFFF8A80) else IvoryCardSurface.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${event.defenderName}: -${strings.digits(report.defenderLosses)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (report.defenderLosses > 0) Color(0xFF7BE8B7) else IvoryCardSurface.copy(alpha = 0.78f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f),
                )
            }

            if (report.conquered) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ImperialJade,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${strings.conqueredBanner} $toName",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
