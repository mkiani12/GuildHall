package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.math.abs

/**
 * Pure telemetry snapshot computed from live [DowGameState] for the Top HUD Colony Morale Meter.
 * Tracks current Morale (0–10), survivor health/frostbite risk, and projected active Crisis delta.
 */
data class DowMoraleMeterSnapshot(
    val currentMorale: Int,
    val maxMorale: Int = 10,
    val totalLivingSurvivors: Int,
    val woundedSurvivors: Int,
    val frostbittenSurvivors: Int,
    val totalWounds: Int,
    val totalFrostbite: Int,
    val criticalSurvivors: Int,
    val hasActiveCrisis: Boolean,
    val crisisScore: Int,
    val crisisNeeded: Int,
    val projectedCrisisDelta: Int,
    val projectedEffectiveMorale: Int,
    val crisisHidden: Boolean = false,
    val crisisCardCount: Int = 0,
) {
    val isCriticalMorale: Boolean get() = currentMorale <= 3
    val isWarningMorale: Boolean get() = currentMorale in 4..6
    val allHealthy: Boolean get() = totalWounds == 0 && totalFrostbite == 0
    val healthRiskMoraleLoss: Int get() = criticalSurvivors
}

/**
 * Computes a deterministic [DowMoraleMeterSnapshot] reflecting both survivor health status
 * (wounds, frostbite, and critical 2-wound survivors one hit away from a -1 Morale death)
 * and the active Crisis card's projected Morale resolution delta (-failure, 0 held, +bonus).
 */
fun evaluateColonyMoraleMeter(state: DowGameState): DowMoraleMeterSnapshot {
    val currentMorale = state.colony.morale.coerceIn(0, 10)
    val living = state.allSurvivors().map { it.second }.filter { !it.isDead }

    val woundedSurvivors = living.count { it.wounds > 0 }
    val frostbittenSurvivors = living.count { it.frostbite > 0 }
    val totalWounds = living.sumOf { it.wounds }
    val totalFrostbite = living.sumOf { it.frostbite }
    val criticalSurvivors = living.count { it.totalWounds() >= 2 }

    val crisis = state.currentCrisis()
    val hasHiddenCrisis = DowEngine.hasHiddenCrisisContributions(state)
    val crisisCardCount = state.crisisContributions.sumOf { it.itemIds.size }
    val score = DowEngine.crisisScore(state)
    val needed = DowEngine.crisisNeeded(state)
    val crisisDelta = when {
        crisis == null || hasHiddenCrisis -> 0
        score >= needed + 2 -> crisis.bonusMorale
        score >= needed -> 0
        else -> -crisis.failureMorale
    }
    val projected = (currentMorale + crisisDelta).coerceIn(0, 10)

    return DowMoraleMeterSnapshot(
        currentMorale = currentMorale,
        maxMorale = 10,
        totalLivingSurvivors = living.size,
        woundedSurvivors = woundedSurvivors,
        frostbittenSurvivors = frostbittenSurvivors,
        totalWounds = totalWounds,
        totalFrostbite = totalFrostbite,
        criticalSurvivors = criticalSurvivors,
        hasActiveCrisis = crisis != null,
        crisisScore = score,
        crisisNeeded = needed,
        projectedCrisisDelta = crisisDelta,
        projectedEffectiveMorale = projected,
        crisisHidden = hasHiddenCrisis,
        crisisCardCount = crisisCardCount,
    )
}

/**
 * Visual Colony Morale Meter mounted in [DowTopTelemetryHud].
 * Features:
 * - Smooth spring bar slide + ghost crisis projection overlay
 * - Transient pulse glow aura (jade on morale gain, crimson on morale loss)
 * - Floating animated delta badge (`+1` / `−2`) when morale changes
 * - Reactive pulse highlights when survivor health status or active crisis projection shifts
 * - Tappable meter body to open the chronological [DowCrisisResolutionLogSheet]
 */
@Composable
fun DowTopMoraleMeter(
    state: DowGameState,
    strings: DowStrings,
    onTapCrisis: () -> Unit = {},
    onTapMoraleLog: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val snapshot = remember(
        state.colony.morale,
        state.players,
        state.crisisContributions,
        state.currentCrisisId,
    ) {
        evaluateColonyMoraleMeter(state)
    }

    // Track live morale delta for pulse glow + floating delta badge
    var previousMorale by remember { mutableIntStateOf(snapshot.currentMorale) }
    var lastMoraleDelta by remember { mutableIntStateOf(0) }
    var showDeltaBadge by remember { mutableStateOf(false) }
    val moralePulse = remember { Animatable(0f) }

    LaunchedEffect(snapshot.currentMorale) {
        val diff = snapshot.currentMorale - previousMorale
        previousMorale = snapshot.currentMorale
        if (diff != 0) {
            lastMoraleDelta = diff
            showDeltaBadge = true
            moralePulse.snapTo(1f)
            moralePulse.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            )
            showDeltaBadge = false
        }
    }

    // Track survivor injury/frostbite shifts to pulse the Health Status Cue
    val healthSignature = snapshot.totalWounds + snapshot.totalFrostbite * 7 + snapshot.criticalSurvivors * 29
    var previousHealthSig by remember { mutableIntStateOf(healthSignature) }
    val healthPulse = remember { Animatable(0f) }
    LaunchedEffect(healthSignature) {
        if (healthSignature != previousHealthSig) {
            previousHealthSig = healthSignature
            healthPulse.snapTo(1f)
            healthPulse.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
        }
    }

    // Track crisis projection shifts to pulse the Crisis Delta Cue
    val crisisSignature = snapshot.projectedCrisisDelta * 100 + snapshot.crisisScore
    var previousCrisisSig by remember { mutableIntStateOf(crisisSignature) }
    val crisisPulse = remember { Animatable(0f) }
    LaunchedEffect(crisisSignature) {
        if (crisisSignature != previousCrisisSig) {
            previousCrisisSig = crisisSignature
            crisisPulse.snapTo(1f)
            crisisPulse.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            )
        }
    }

    val barColor by animateColorAsState(
        targetValue = when {
            snapshot.isCriticalMorale -> DeadOfWinterPalette.BiohazardCrimson
            snapshot.isWarningMorale -> DeadOfWinterPalette.NoiseAmber
            else -> DeadOfWinterPalette.MoraleSafeJade
        },
        animationSpec = tween(durationMillis = 420),
        label = "dow_morale_bar_color",
    )

    val animatedFill by animateFloatAsState(
        targetValue = (snapshot.currentMorale.toFloat() / snapshot.maxMorale.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(
            dampingRatio = 0.72f,
            stiffness = Spring.StiffnessLow,
        ),
        label = "dow_morale_fill",
    )

    val animatedProjected by animateFloatAsState(
        targetValue = (snapshot.projectedEffectiveMorale.toFloat() / snapshot.maxMorale.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "dow_morale_projected",
    )

    val pulseTransition = rememberInfiniteTransition(label = "dow_morale_critical_pulse")
    val criticalPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "dow_morale_pulse_alpha",
    )

    val pulseStrength = moralePulse.value
    val pulseAccent = if (lastMoraleDelta >= 0) {
        DeadOfWinterPalette.MoraleSafeJade
    } else {
        DeadOfWinterPalette.BiohazardCrimson
    }
    val baseBorder = if (snapshot.isCriticalMorale) {
        DeadOfWinterPalette.BiohazardCrimson.copy(alpha = criticalPulseAlpha)
    } else {
        BurnishedGold.copy(alpha = 0.55f)
    }
    val animatedBorderColor = lerp(baseBorder, pulseAccent, pulseStrength.coerceIn(0f, 1f))
    val ledgerEventCount = state.crisisHistory.size + state.moraleHistory.size

    val logActionLabel = strings.t("Open Crisis Resolution Log", "گشودن دفترچه بحران و روحیه")
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .semantics(mergeDescendants = false) {
                onClick(label = logActionLabel) {
                    onTapMoraleLog()
                    true
                }
            }
            .pointerInput(onTapMoraleLog) {
                detectTapGestures(onTap = { onTapMoraleLog() })
            }
            .testTag("dow_hud_morale_meter"),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
        border = BorderStroke((1.2f + 1.2f * pulseStrength).dp, animatedBorderColor),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Transient radial/horizontal pulse glow aura when morale shifts
            if (pulseStrength > 0.01f) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    pulseAccent.copy(alpha = 0.24f * pulseStrength),
                                    pulseAccent.copy(alpha = 0.08f * pulseStrength),
                                    pulseAccent.copy(alpha = 0.22f * pulseStrength),
                                ),
                            ),
                        ),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Row 1: Morale Label + Live Value + Floating Delta Badge + Projected Crisis / Log cue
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
                            imageVector = Icons.Default.Favorite,
                            contentDescription = strings.morale,
                            tint = barColor,
                            modifier = Modifier
                                .size(15.dp)
                                .scale(1f + 0.18f * pulseStrength)
                                .alpha(if (snapshot.isCriticalMorale) criticalPulseAlpha else 1f),
                        )
                        Text(
                            text = if (strings.isPersian) strings.morale else strings.morale.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${strings.digit(snapshot.currentMorale)}/${strings.digit(snapshot.maxMorale)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = barColor,
                            modifier = Modifier
                                .scale(1f + 0.12f * pulseStrength)
                                .testTag("dow_hud_morale_value"),
                        )

                        // Floating Animated Delta Badge (+1 / -2)
                        AnimatedVisibility(
                            visible = showDeltaBadge && lastMoraleDelta != 0,
                            enter = fadeIn(tween(140)) + scaleIn(initialScale = 0.72f),
                            exit = fadeOut(tween(260)) + scaleOut(targetScale = 0.84f),
                        ) {
                            val badgeSign = if (lastMoraleDelta > 0) "+" else "-"
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = pulseAccent,
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .offset(y = (-(1f - pulseStrength) * 5f).dp)
                                    .semantics(mergeDescendants = true) {}
                                    .testTag("dow_hud_morale_delta_badge"),
                            ) {
                                Text(
                                    text = "$badgeSign${strings.digit(abs(lastMoraleDelta))}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                    ),
                                    color = IvoryCardSurface,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (snapshot.projectedCrisisDelta != 0) {
                            val deltaColor = if (snapshot.projectedCrisisDelta > 0) {
                                DeadOfWinterPalette.MoraleSafeJade
                            } else {
                                DeadOfWinterPalette.BiohazardCrimson
                            }
                            val sign = if (snapshot.projectedCrisisDelta > 0) "+" else "−"
                            Text(
                                text = strings.t(
                                    "Projected: ${snapshot.projectedEffectiveMorale} ($sign${abs(snapshot.projectedCrisisDelta)})",
                                    "پیش‌بینی: ${strings.digit(snapshot.projectedEffectiveMorale)} ($sign${strings.digit(abs(snapshot.projectedCrisisDelta))})",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                                color = deltaColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            Text(
                                text = if (snapshot.isCriticalMorale) {
                                    strings.t("COLONY CRITICAL", "بحران روحیه کلنی")
                                } else {
                                    strings.t("MORALE STABLE", "روحیه پایدار")
                                },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = if (snapshot.isCriticalMorale) {
                                    DeadOfWinterPalette.BiohazardCrimson
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                            )
                        }

                        // Subtle ledger tap affordance
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = strings.t("Crisis Resolution Log", "دفترچه بحران"),
                            tint = if (ledgerEventCount > 0) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                // Row 2: Live Animated 10-Segment Bar with Ghost Crisis Projection
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(0.8.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(999.dp)),
                ) {
                    // Positive crisis projection ghost extension
                    if (snapshot.projectedCrisisDelta > 0 && animatedProjected > animatedFill) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedProjected)
                                .background(DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.34f)),
                        )
                    }

                    // Primary live morale fill
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedFill)
                            .background(
                                if (snapshot.isCriticalMorale) barColor.copy(alpha = criticalPulseAlpha) else barColor,
                            ),
                    )

                    // Negative crisis projection loss indicator (highlight segment at risk)
                    if (snapshot.projectedCrisisDelta < 0 && animatedProjected < animatedFill) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animatedFill)
                                .background(DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.32f)),
                        )
                        if (animatedProjected > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedProjected)
                                    .background(barColor),
                            )
                        }
                    }

                    // Crisp 10-pip dividers
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(),
                    ) {
                        repeat(10) { idx ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .border(
                                        width = if (idx > 0) 0.5.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.45f),
                                    ),
                            )
                        }
                    }
                }

                // Row 3: Dual Compact Reactive Cues (Survivor Health Status + Active Crisis Delta)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Health Status Cue (pulses smoothly when survivor wounds/frostbite change)
                    val healthTint by animateColorAsState(
                        targetValue = when {
                            snapshot.criticalSurvivors > 0 -> DeadOfWinterPalette.BiohazardCrimson
                            snapshot.totalFrostbite > 0 -> DeadOfWinterPalette.FrostbiteCyan
                            snapshot.totalWounds > 0 -> DeadOfWinterPalette.NoiseAmber
                            else -> DeadOfWinterPalette.MoraleSafeJade
                        },
                        animationSpec = tween(320),
                        label = "dow_health_cue_tint",
                    )
                    val healthIcon = when {
                        snapshot.allHealthy -> Icons.Default.CheckCircle
                        snapshot.totalFrostbite > 0 && snapshot.totalWounds == 0 -> Icons.Default.AcUnit
                        else -> Icons.Default.LocalHospital
                    }
                    val healthLabel = when {
                        snapshot.allHealthy -> strings.t("Survivors Healthy", "بازماندگان سالم")
                        snapshot.criticalSurvivors > 0 -> strings.t(
                            "${snapshot.totalWounds}W · ${snapshot.totalFrostbite}F (${snapshot.criticalSurvivors} Crit -1M)",
                            "${strings.digit(snapshot.totalWounds)} زخم · ${strings.digit(snapshot.totalFrostbite)} سرما (${strings.digit(snapshot.criticalSurvivors)} بحرانی)",
                        )
                        else -> strings.t(
                            "${snapshot.totalWounds} Wounded · ${snapshot.totalFrostbite} Frost",
                            "${strings.digit(snapshot.totalWounds)} زخم · ${strings.digit(snapshot.totalFrostbite)} سرما",
                        )
                    }
                    val hPulse = healthPulse.value

                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .scale(1f + 0.03f * hPulse)
                            .testTag("dow_hud_morale_health_cue"),
                        shape = RoundedCornerShape(8.dp),
                        color = healthTint.copy(alpha = 0.14f + 0.16f * hPulse),
                        border = BorderStroke((0.9f + 0.8f * hPulse).dp, healthTint.copy(alpha = 0.55f + 0.4f * hPulse)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = healthIcon,
                                contentDescription = healthLabel,
                                tint = healthTint,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = healthLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Active Crisis Delta Cue (tappable to open Crisis Board Overlay, pulses on contribution shifts)
                    if (snapshot.hasActiveCrisis) {
                        val crisisTint by animateColorAsState(
                            targetValue = when {
                                snapshot.projectedCrisisDelta < 0 -> DeadOfWinterPalette.BiohazardCrimson
                                snapshot.projectedCrisisDelta > 0 -> DeadOfWinterPalette.MoraleSafeJade
                                else -> BurnishedGold
                            },
                            animationSpec = tween(320),
                            label = "dow_crisis_cue_tint",
                        )
                        val crisisLabel = when {
                            snapshot.crisisHidden -> strings.t(
                                "Crisis: ${snapshot.crisisCardCount} sealed / ${snapshot.crisisNeeded}",
                                "بحران: ${strings.digit(snapshot.crisisCardCount)} محرمانه / ${strings.digit(snapshot.crisisNeeded)}",
                            )
                            snapshot.projectedCrisisDelta < 0 -> strings.t(
                                "Crisis -${abs(snapshot.projectedCrisisDelta)} Morale (${snapshot.crisisScore}/${snapshot.crisisNeeded})",
                                "بحران -${strings.digit(abs(snapshot.projectedCrisisDelta))} روحیه (${strings.ratio(snapshot.crisisScore, snapshot.crisisNeeded)})",
                            )
                            snapshot.projectedCrisisDelta > 0 -> strings.t(
                                "Crisis +${snapshot.projectedCrisisDelta} Bonus (${snapshot.crisisScore}/${snapshot.crisisNeeded})",
                                "بحران +${strings.digit(snapshot.projectedCrisisDelta)} پاداش (${strings.ratio(snapshot.crisisScore, snapshot.crisisNeeded)})",
                            )
                            else -> strings.t(
                                "Crisis Held (${snapshot.crisisScore}/${snapshot.crisisNeeded})",
                                "بحران مهار شد (${strings.ratio(snapshot.crisisScore, snapshot.crisisNeeded)})",
                            )
                        }
                        val cPulse = crisisPulse.value

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .scale(1f + 0.03f * cPulse)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onTapCrisis)
                                .testTag("dow_hud_morale_crisis_cue"),
                            shape = RoundedCornerShape(8.dp),
                            color = crisisTint.copy(alpha = 0.16f + 0.16f * cPulse),
                            border = BorderStroke((0.9f + 0.8f * cPulse).dp, crisisTint.copy(alpha = 0.65f + 0.35f * cPulse)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = if (snapshot.projectedCrisisDelta < 0) Icons.Default.Warning else Icons.Default.CheckCircle,
                                    contentDescription = crisisLabel,
                                    tint = crisisTint,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = crisisLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
