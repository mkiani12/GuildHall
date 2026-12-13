package com.example.games.mars.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import com.example.core.ui.GuildChangePopBox
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

/**
 * Physical Terraforming Mars generation turn phases mapped across the 4 board stages.
 */
enum class MarsTurnTrackerStage(val stepIndex: Int) {
    RESEARCH(0),
    ACTION(1),
    PRODUCTION(2),
    SOLAR(3);

    companion object {
        fun fromMatchPhase(phase: MarsPhase): MarsTurnTrackerStage = when (phase) {
            MarsPhase.MARS_CORP_SELECT,
            MarsPhase.MARS_PRELUDE,
            MarsPhase.MARS_RESEARCH_DRAFT,
            MarsPhase.MARS_RESEARCH_BUY -> RESEARCH
            MarsPhase.MARS_ACTION -> ACTION
            MarsPhase.MARS_PRODUCTION -> PRODUCTION
            MarsPhase.MARS_FINAL_GREENERY,
            MarsPhase.MARS_GAME_OVER -> SOLAR
        }
    }
}

/**
 * Computes the net resources a player will receive on the next Production Phase
 * (including unspent Energy -> Heat conversion and M€ income = TR + M€ Production).
 */
fun buildProductionYieldPreview(player: MarsPlayerState): MarsResourceBundle =
    MarsResourceBundle(
        mc = player.tr + player.production.mc,
        steel = player.production.steel,
        titanium = player.production.titanium,
        plants = player.production.plants,
        energy = player.production.energy,
        heat = player.resources.energy + player.production.heat,
    )

/**
 * Metallic copper-bezeled Generation & Turn Phase tracker modeled directly after
 * the physical Terraforming Mars board tracker (Generation cube + Research -> Action -> Production -> Solar).
 */
@Composable
fun MarsCopperTurnPhaseTracker(
    state: MarsMatchState,
    strings: MarsStringBundle,
    overrideStage: MarsTurnTrackerStage? = null,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val activeStage = overrideStage ?: MarsTurnTrackerStage.fromMatchPhase(state.phase)
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val copperBezelBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                MarsTokens.TrackCopperDark,
                MarsTokens.TrackCopperMid,
                MarsTokens.TrackCopperSheen,
                MarsTokens.TrackCopperMid,
                MarsTokens.TrackCopperDark,
            ),
        )
    }

    val pulseTransition = rememberInfiniteTransition(label = "phase_tracker_pulse")
    val activeGlowAlpha by pulseTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "phase_glow",
    )

    val stageItems = remember(strings.isPersian) {
        listOf(
            Triple(MarsTurnTrackerStage.RESEARCH, strings.phaseTrackResearchShort, Icons.Default.Science),
            Triple(MarsTurnTrackerStage.ACTION, strings.phaseTrackActionShort, Icons.Default.Bolt),
            Triple(MarsTurnTrackerStage.PRODUCTION, strings.phaseTrackProductionShort, Icons.Default.Settings),
            Triple(MarsTurnTrackerStage.SOLAR, strings.phaseTrackSolarShort, Icons.Default.WbSunny),
        )
    }

    val baseShape = RoundedCornerShape(10.dp)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable {
            haptics.cardTap()
            onClick()
        }
    } else {
        Modifier
    }

    Surface(
        shape = baseShape,
        color = MarsTokens.uiCopperTrackBg,
        border = BorderStroke(1.6.dp, copperBezelBrush),
        shadowElevation = if (compact) 1.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = if (onClick != null) 48.dp else 42.dp)
            .clip(baseShape)
            .then(clickableModifier)
            .testTag("mars_turn_phase_tracker"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val rivetInset = 4.5.dp.toPx()
                    val rivetR = 1.6.dp.toPx()
                    val rivetPositions = listOf(
                        Offset(rivetInset, rivetInset),
                        Offset(size.width - rivetInset, rivetInset),
                        Offset(rivetInset, size.height - rivetInset),
                        Offset(size.width - rivetInset, size.height - rivetInset),
                    )
                    rivetPositions.forEach { pt ->
                        drawCircle(color = MarsTokens.TrackCopperDark, radius = rivetR + 0.6f, center = pt)
                        drawCircle(color = MarsTokens.TrackCopperSheen.copy(alpha = 0.8f), radius = rivetR * 0.75f, center = pt)
                    }
                }
                .padding(horizontal = 7.dp, vertical = if (compact) 4.dp else 5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Left Embossed Generation Medallion with Physical Generation Cube
                GenerationMedallionBadge(
                    generation = state.generation,
                    isSolo = state.isSolo,
                    maxSoloGenerations = state.maxSoloGenerations,
                    strings = strings,
                    compact = compact,
                )

                // Brushed Copper Vertical Divider
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(if (compact) 28.dp else 34.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    MarsTokens.TrackCopperDark,
                                    MarsTokens.TrackCopperSheen,
                                    MarsTokens.TrackCopperDark,
                                ),
                            ),
                        ),
                )

                // 4-Stage Copper Phase Stepper (Research ▸ Action ▸ Prod ▸ Solar)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    stageItems.forEachIndexed { idx, (stage, label, icon) ->
                        val isActive = stage == activeStage
                        val isCompleted = stage.stepIndex < activeStage.stepIndex
                        PhaseStepPill(
                            stage = stage,
                            label = label,
                            icon = icon,
                            isActive = isActive,
                            isCompleted = isCompleted,
                            isDark = isDark,
                            glowAlpha = activeGlowAlpha,
                            compact = compact,
                            modifier = Modifier.weight(1f),
                        )
                        if (idx < stageItems.lastIndex) {
                            CopperPhaseChevron(
                                highlighted = isCompleted || isActive,
                                isSolarTarget = stageItems[idx + 1].first == MarsTurnTrackerStage.SOLAR && activeStage == MarsTurnTrackerStage.SOLAR,
                            )
                        }
                    }
                }
            }

            // Animated Rollover Sub-Strip for Production / Solar Generation Transition
            val rolloverText = when (overrideStage) {
                MarsTurnTrackerStage.PRODUCTION -> strings.productionRolloverBanner
                MarsTurnTrackerStage.SOLAR -> strings.solarRolloverBanner
                else -> null
            }
            AnimatedVisibility(
                visible = rolloverText != null,
                enter = fadeIn(tween(220)) + expandVertically(),
                exit = fadeOut(tween(220)) + shrinkVertically(),
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MarsTokens.TrackCopperDark.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (overrideStage == MarsTurnTrackerStage.SOLAR) MarsTokens.SolarCoronaAmber else MarsTokens.TrackCopperSheen,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = rolloverText.orEmpty(),
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarsTokens.ParchmentEdgeHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GenerationMedallionBadge(
    generation: Int,
    isSolo: Boolean,
    maxSoloGenerations: Int,
    strings: MarsStringBundle,
    compact: Boolean,
) {
    val totalNotches = if (isSolo) maxSoloGenerations else 10
    val filledNotches = generation.coerceIn(1, totalNotches)
    val genText = if (isSolo) {
        "${strings.genShort} $generation/$maxSoloGenerations"
    } else {
        "${strings.genShort} $generation"
    }

    GuildChangePopBox(triggerKey = generation, peakScale = 1.16f) {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = MarsTokens.uiCopperCompletedBg,
            border = BorderStroke(1.2.dp, MarsTokens.TrackCopperLight),
            modifier = Modifier.testTag("mars_phase_gen_badge"),
        ) {
        Column(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = if (compact) 3.dp else 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                GenerationMarkerCube(size = if (compact) 11.dp else 13.dp)
                Text(
                    text = genText,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = if (compact) 9.5.sp else 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsTokens.uiCopperAccentText,
                    maxLines = 1,
                    softWrap = false,
                )
            }
            // Physical Generation Scale Micro-Notches
            Row(
                horizontalArrangement = Arrangement.spacedBy(1.5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (step in 1..totalNotches) {
                    val lit = step <= filledNotches
                    Box(
                        modifier = Modifier
                            .width(if (isSolo) 3.dp else 4.dp)
                            .height(2.5.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(
                                when {
                                    step == filledNotches -> MarsTokens.TrackCopperSheen
                                    lit -> MarsTokens.TrackCopperMid
                                    else -> MarsTokens.TrackCopperDark.copy(alpha = 0.45f)
                                },
                            ),
                    )
                }
            }
        }
    }
    }
}

@Composable
private fun PhaseStepPill(
    stage: MarsTurnTrackerStage,
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    isCompleted: Boolean,
    isDark: Boolean,
    glowAlpha: Float,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val isSolarActive = isActive && stage == MarsTurnTrackerStage.SOLAR
    val shape = RoundedCornerShape(7.dp)
    val activeBrush = Brush.verticalGradient(
        colors = listOf(
            MarsTokens.TrackCopperLight,
            MarsTokens.TrackCopperMid,
            MarsTokens.TrackCopperDark,
        ),
    )
    val bgBrush = when {
        isActive -> activeBrush
        isCompleted -> Brush.verticalGradient(listOf(MarsTokens.uiCopperCompletedBg, MarsTokens.uiCopperCompletedBg))
        else -> Brush.verticalGradient(listOf(MarsTokens.uiCopperTrackBg, MarsTokens.uiCopperTrackBg))
    }
    val borderColor = when {
        isSolarActive -> MarsTokens.SolarCoronaAmber.copy(alpha = glowAlpha)
        isActive -> MarsTokens.TrackCopperSheen.copy(alpha = glowAlpha)
        isCompleted -> MarsTokens.TrackCopperMid.copy(alpha = 0.72f)
        else -> MarsTokens.TrackCopperDark.copy(alpha = if (isDark) 0.6f else 0.38f)
    }
    val contentColor = when {
        isActive -> MarsTokens.ParchmentEdgeHighlight
        isCompleted -> MarsTokens.uiCopperAccentText
        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
    }

    val pillScale by animateFloatAsState(
        targetValue = if (isActive) 1.04f else 0.98f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "mars_phase_pill_scale_${stage.name}",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pillScale
                scaleY = pillScale
            }
            .clip(shape)
            .background(bgBrush)
            .border(if (isActive) 1.3.dp else 0.9.dp, borderColor, shape)
            .padding(horizontal = 2.dp, vertical = if (compact) 4.dp else 5.dp)
            .testTag("mars_phase_step_${stage.name.lowercase()}"),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.5.dp),
        ) {
            // Physical acrylic marker pip atop the active phase slot
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(2.5.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isSolarActive -> MarsTokens.SolarCoronaAmber
                            isActive -> MarsTokens.ParchmentEdgeHighlight
                            isCompleted -> MarsTokens.TrackCopperMid.copy(alpha = 0.65f)
                            else -> Color.Transparent
                        },
                    ),
            )
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSolarActive) MarsTokens.SolarCoronaAmber else contentColor,
                modifier = Modifier.size(if (compact) 10.dp else 12.dp),
            )
            Text(
                text = label,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = if (compact) 7.sp else 7.5.sp,
                fontWeight = if (isActive) FontWeight.Black else FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
            )
        }
    }
}

@Composable
private fun CopperPhaseChevron(
    highlighted: Boolean,
    isSolarTarget: Boolean,
) {
    Canvas(modifier = Modifier.size(width = 6.dp, height = 10.dp)) {
        val path = Path().apply {
            moveTo(size.width * 0.2f, size.height * 0.15f)
            lineTo(size.width * 0.85f, size.height * 0.5f)
            lineTo(size.width * 0.2f, size.height * 0.85f)
        }
        val strokeColor = when {
            isSolarTarget -> MarsTokens.SolarCoronaAmber
            highlighted -> MarsTokens.TrackCopperSheen
            else -> MarsTokens.TrackCopperDark.copy(alpha = 0.7f)
        }
        drawPath(
            path = path,
            color = strokeColor,
            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

/**
 * Miniature 3D beveled translucent-white & copper Generation Marker Cube matching the physical tabletop token.
 */
@Composable
fun GenerationMarkerCube(
    size: Dp = 14.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cr = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx())
        drawRoundRect(
            color = MarsTokens.TrackCopperDark,
            topLeft = Offset(0f, 0f),
            size = Size(w, h),
            cornerRadius = cr,
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(MarsTokens.ParchmentEdgeHighlight, MarsTokens.ParchmentFaceBottom),
            ),
            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
            size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
            cornerRadius = CornerRadius(1.8.dp.toPx(), 1.8.dp.toPx()),
        )
        drawRoundRect(
            color = MarsTokens.TrackCopperSheen.copy(alpha = 0.8f),
            topLeft = Offset(1.4.dp.toPx(), 1.2.dp.toPx()),
            size = Size(w - 2.8.dp.toPx(), h * 0.28f),
            cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
        )
    }
}

/**
 * Tap-to-open Copper Generation & Phase Reference Dialog.
 * Displays the physical numbered Generation Track, active First Player token,
 * all 4 Generation Phases, live Production Yield Preview, and Solar completion status.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsPhaseTrackerDetailDialog(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    overrideStage: MarsTurnTrackerStage? = null,
    onDismiss: () -> Unit,
) {
    val activeStage = overrideStage ?: MarsTurnTrackerStage.fromMatchPhase(state.phase)
    val haptics = rememberBoardHaptics()
    val isSolo = state.isSolo
    val trackEnd = if (isSolo) state.maxSoloGenerations else maxOf(10, state.generation + 2)
    val firstPlayer = state.players.getOrNull(state.firstPlayerIndex)
    val passedCount = state.players.count { it.passedThisGeneration }
    val productionYield = remember(viewingPlayer) { buildProductionYieldPreview(viewingPlayer) }

    val copperHeaderBrush = remember {
        Brush.horizontalGradient(
            listOf(MarsTokens.TrackCopperDark, MarsTokens.TrackCopperMid, MarsTokens.TrackCopperDark),
        )
    }

    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, MarsTokens.TrackCopperLight),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
                .padding(horizontal = 16.dp)
                .testTag("mars_phase_detail_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
            ) {
                // Copper Metallic Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(copperHeaderBrush)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GenerationMarkerCube(size = 20.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.phaseTrackTitle,
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val firstText = firstPlayer?.let { "${strings.firstPlayerLabel}: ${it.name}" } ?: ""
                        Text(
                            text = "${strings.generationLabel} ${state.generation}${if (isSolo) "/${state.maxSoloGenerations}" else ""} · $firstText",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            color = MarsTokens.TrackCopperSheen,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.cancelBtn, tint = MarsTokens.ParchmentEdgeHighlight)
                    }
                }

                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Numbered Physical Generation Track
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MarsTokens.uiCopperTrackBg,
                        border = BorderStroke(1.2.dp, MarsTokens.TrackCopperMid),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = strings.generationLabel.uppercase(),
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                                color = MarsTokens.uiCopperAccentText,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                for (gen in 1..trackEnd) {
                                    val isCurrent = gen == state.generation
                                    val isPast = gen < state.generation
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = when {
                                            isCurrent -> MarsTokens.TrackCopperMid
                                            isPast -> MarsTokens.uiCopperCompletedBg
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        border = BorderStroke(
                                            width = if (isCurrent) 1.5.dp else 1.dp,
                                            color = if (isCurrent) MarsTokens.TrackCopperSheen else MarsTokens.TrackCopperDark.copy(alpha = 0.65f),
                                        ),
                                        modifier = Modifier.size(width = 32.dp, height = 34.dp),
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            if (isCurrent) {
                                                GenerationMarkerCube(size = 10.dp)
                                            }
                                            Text(
                                                text = "$gen",
                                                fontFamily = MarsTokens.telemetryMonoFont(),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Black,
                                                color = if (isCurrent) MarsTokens.ParchmentEdgeHighlight else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4-Phase Breakdown Cards
                    PhaseDetailCard(
                        title = "1. ${strings.phaseTrackResearchShort} — ${strings.phaseLabel(MarsPhase.MARS_RESEARCH_BUY)}",
                        summary = if (strings.isPersian) {
                            "درفت و خرید پروژه‌های جدید (۳ M€ به ازای هر کارت)."
                        } else {
                            "Draft 4 project cards and keep any for 3 M€ each."
                        },
                        icon = Icons.Default.Science,
                        isActive = activeStage == MarsTurnTrackerStage.RESEARCH,
                        isCompleted = activeStage.stepIndex > 0,
                    )

                    PhaseDetailCard(
                        title = "2. ${strings.phaseTrackActionShort} — ${state.activePlayer?.name ?: ""}",
                        summary = if (strings.isPersian) {
                            "انجام ۱ یا ۲ اقدام در هر نوبت ($passedCount/${state.players.size} عبور کرده‌اند)."
                        } else {
                            "Take 1–2 actions per turn until all pass ($passedCount/${state.players.size} passed)."
                        },
                        icon = Icons.Default.Bolt,
                        isActive = activeStage == MarsTurnTrackerStage.ACTION,
                        isCompleted = activeStage.stepIndex > 1,
                    )

                    // 3. Production Phase with Live Yield Preview
                    PhaseDetailCard(
                        title = "3. ${strings.phaseTrackProductionShort} — ${strings.productionPreviewTitle}",
                        summary = strings.productionPhaseSummary,
                        icon = Icons.Default.Settings,
                        isActive = activeStage == MarsTurnTrackerStage.PRODUCTION,
                        isCompleted = activeStage.stepIndex > 2,
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            val entries = listOf(
                                MarsResourceType.MC to productionYield.mc,
                                MarsResourceType.STEEL to productionYield.steel,
                                MarsResourceType.TITANIUM to productionYield.titanium,
                                MarsResourceType.PLANTS to productionYield.plants,
                                MarsResourceType.ENERGY to productionYield.energy,
                                MarsResourceType.HEAT to productionYield.heat,
                            )
                            entries.forEach { (type, amt) ->
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MarsTokens.TrackCopperMid.copy(alpha = 0.65f)),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        MarsOfficialResourceCube(type = type, size = 15.dp)
                                        Text(
                                            text = "${if (amt >= 0) "+" else ""}$amt",
                                            fontFamily = MarsTokens.telemetryMonoFont(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black,
                                            color = MarsTokens.uiAccentGold,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 4. Solar Phase with Global Terraforming Checklist
                    PhaseDetailCard(
                        title = "4. ${strings.phaseTrackSolarShort} — ${strings.solarCheckTitle}",
                        summary = strings.solarPhaseSummary,
                        icon = Icons.Default.WbSunny,
                        isActive = activeStage == MarsTurnTrackerStage.SOLAR,
                        isCompleted = false,
                        isSolar = true,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SolarCheckBadge(
                                icon = { MarsThermometerIcon(size = 13.dp) },
                                label = "${state.temperature}°C",
                                done = state.temperature >= MarsRulesEngine.MAX_TEMP,
                                modifier = Modifier.weight(1f),
                            )
                            SolarCheckBadge(
                                icon = { MarsOxygenBadgeIcon(size = 13.dp) },
                                label = "${state.oxygen}% O₂",
                                done = state.oxygen >= MarsRulesEngine.MAX_OXYGEN,
                                modifier = Modifier.weight(1f),
                            )
                            SolarCheckBadge(
                                icon = { MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 13.dp) },
                                label = "${state.oceansPlaced}/9",
                                done = state.oceansPlaced >= MarsRulesEngine.MAX_OCEANS,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        shimmer = false,
                        cornerRadius = 14.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (strings.isPersian) "بستن" else "Close",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = MarsTokens.ParchmentEdgeHighlight,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PhaseDetailCard(
    title: String,
    summary: String,
    icon: ImageVector,
    isActive: Boolean,
    isCompleted: Boolean,
    isSolar: Boolean = false,
    extraContent: (@Composable () -> Unit)? = null,
) {
    val borderColor = when {
        isSolar && isActive -> MarsTokens.SolarCoronaAmber
        isActive -> MarsTokens.TrackCopperSheen
        isCompleted -> MarsTokens.TrackCopperMid.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = when {
        isActive -> MarsTokens.TrackCopperMid.copy(alpha = 0.16f)
        isCompleted -> MarsTokens.uiCopperCompletedBg.copy(alpha = 0.55f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSolar) MarsTokens.SolarCoronaAmber else MarsTokens.uiCopperAccentText,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = title,
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = summary,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            extraContent?.invoke()
        }
    }
}

@Composable
private fun SolarCheckBadge(
    icon: @Composable () -> Unit,
    label: String,
    done: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (done) MarsTokens.OxygenEmerald.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (done) MarsTokens.OxygenEmerald else MarsTokens.TrackCopperMid.copy(alpha = 0.5f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            icon()
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
            if (done) {
                Spacer(Modifier.width(3.dp))
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MarsTokens.OxygenEmerald, modifier = Modifier.size(11.dp))
            }
        }
    }
}
