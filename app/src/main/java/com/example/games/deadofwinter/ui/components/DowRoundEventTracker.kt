package com.example.games.deadofwinter.ui.components

import com.example.core.ui.mirrorForRtl

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowMoraleRiskProjection
import com.example.games.deadofwinter.engine.DowTurnSlot
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Colony Hub Round-Based Event & Turn-Flow Tracker:
 * - Visual current round number medallion, remaining rounds countdown, and 3-stage phase flow rail.
 * - Live turn-flow queue starting from First Player showing Active, Done, Next Up, and Exiled badges.
 * - Direct Turn Management controls (End Turn -> Next Player, Resolve Colony Phase, Call Exile Council).
 * - Impending End-of-Game Morale = 0 Collapse Trigger gauge projecting Colony Phase morale risks.
 * - Current-round chronological event chronicle filtered for viewer secrecy.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowColonyRoundEventTracker(
    state: DowGameState,
    viewerId: String?,
    isMyTurn: Boolean,
    strings: DowStrings,
    onEndTurn: () -> Unit,
    onResolveColonyPhase: () -> Unit,
    onOpenExileCouncil: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val turnOrder = remember(state) { DowColonyFlowEngine.buildTurnOrder(state) }
    val nextPlayer = remember(state) { DowColonyFlowEngine.nextTurnPlayer(state) }
    val moraleRisk = remember(state) { DowColonyFlowEngine.projectMoraleRisk(state) }
    val roundEvents = remember(state, viewerId) { DowColonyFlowEngine.roundEvents(state, viewerId) }
    val canCallExile = remember(state, viewerId) { DowColonyFlowEngine.canCallExileCouncil(state, viewerId) }
    val roundsRemaining = (state.maxRounds - state.round).coerceAtLeast(0)
    val phase = state.phaseEnum()
    var showAllEvents by remember(state.round) { mutableStateOf(false) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_colony_round_event_tracker"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (moraleRisk.isCollapseImminent) 1.8.dp else 1.3.dp,
            color = if (moraleRisk.isCollapseImminent) {
                DeadOfWinterPalette.BiohazardCrimson
            } else {
                BurnishedGold.copy(alpha = 0.7f)
            },
        ),
        shadowElevation = 5.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // 1. ROUND NUMBER MEDALLION + PHASE STEPPER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Brass-Framed Current Round Indicator
                Surface(
                    modifier = Modifier.testTag("dow_round_number_indicator"),
                    shape = RoundedCornerShape(12.dp),
                    color = DeadOfWinterPalette.FrostTableSlate,
                    border = BorderStroke(1.5.dp, BurnishedGoldBright),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = strings.round.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                            ),
                            color = BurnishedGoldBright,
                        )
                        Text(
                            text = "${strings.digit(state.round)}/${strings.digit(state.maxRounds)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = strings.t("ROUND FLOW & EVENT TRACKER", "ردیاب جریان دور و رویدادها"),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                        ),
                        color = BurnishedGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            state.pendingExile != null -> strings.t(
                                "Colony Council Exile Vote in session",
                                "رأی‌گیری شورای تبعید کلنی در جریان است",
                            )
                            phase == DowPhase.COLONY_PHASE -> strings.t(
                                "Colony Phase — Pay food, resolve crisis & horde",
                                "فاز کلنی — پرداخت غذا، حل بحران و زامبی‌ها",
                            )
                            phase == DowPhase.GAME_OVER -> strings.gameOver
                            else -> strings.t(
                                "${state.activePlayer()?.name ?: strings.turn}'s turn · ${strings.digit(roundsRemaining)} round(s) left",
                                "نوبت ${state.activePlayer()?.name ?: strings.turn} · ${strings.digit(roundsRemaining)} دور باقی",
                            )
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Live Phase Badge
                val phaseBadgeColor = when {
                    state.pendingExile != null -> DeadOfWinterPalette.BiohazardCrimson
                    phase == DowPhase.COLONY_PHASE -> DeadOfWinterPalette.CrisisHeaderCrimson
                    phase == DowPhase.GAME_OVER -> DeadOfWinterPalette.SecretHeaderObsidian
                    else -> ImperialJade
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = phaseBadgeColor,
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                ) {
                    Text(
                        text = when {
                            state.pendingExile != null -> strings.t("EXILE", "تبعید")
                            phase == DowPhase.COLONY_PHASE -> strings.t("COLONY", "کلنی")
                            phase == DowPhase.GAME_OVER -> strings.t("ENDED", "پایان")
                            else -> "${strings.digit(state.turnsCompletedThisRound.coerceAtMost(turnOrder.size))}/${strings.digit(turnOrder.size)}"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // 3-Stage Round Loop Stepper
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dow_round_phase_stepper"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RoundPhasePill(
                    stepNum = strings.digit(1),
                    label = strings.t("Crisis", "بحران"),
                    active = state.currentCrisisId != null && state.turnsCompletedThisRound == 0 && phase == DowPhase.PLAYER_TURNS,
                    completed = state.currentCrisisId != null && (state.turnsCompletedThisRound > 0 || phase != DowPhase.PLAYER_TURNS),
                    modifier = Modifier.weight(1f),
                )
                RoundPhasePill(
                    stepNum = strings.digit(2),
                    label = strings.t("Turns", "نوبت‌ها"),
                    active = phase == DowPhase.PLAYER_TURNS,
                    completed = phase != DowPhase.PLAYER_TURNS,
                    modifier = Modifier.weight(1f),
                )
                RoundPhasePill(
                    stepNum = strings.digit(3),
                    label = strings.t("Colony", "فاز کلنی"),
                    active = phase == DowPhase.COLONY_PHASE,
                    completed = phase == DowPhase.GAME_OVER,
                    modifier = Modifier.weight(1f),
                )
            }

            // 2. IMPENDING END-OF-GAME MORALE = 0 COLLAPSE TRIGGER INDICATOR
            MoraleCollapseTriggerCard(
                risk = moraleRisk,
                isGameOver = state.isOver(),
                strings = strings,
            )

            // 3. ORDERED TURN-FLOW QUEUE + DIRECT TURN CONTROLS
            if (turnOrder.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.t("TURN FLOW ORDER", "ترتیب جریان نوبت‌ها"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = strings.t("★ = First Player", "★ = بازیکن اول"),
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                        )
                    }

                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_turn_flow_queue"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(turnOrder, key = { it.player.id }) { slot ->
                            TurnFlowPlayerChip(slot = slot, strings = strings)
                        }
                    }

                    // Active Exile Council Banner
                    if (state.pendingExile != null) {
                        val accusedName = state.playerById(state.pendingExile.targetPlayerId)?.name ?: strings.exile
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_hub_exile_active_banner"),
                            shape = RoundedCornerShape(10.dp),
                            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.16f),
                            border = BorderStroke(1.3.dp, DeadOfWinterPalette.BiohazardCrimson),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = strings.voteToExile,
                                    tint = DeadOfWinterPalette.BiohazardCrimson,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = strings.t(
                                        "Exile Vote active on $accusedName (${strings.digit(state.pendingExile.waitingFor.size)} ballot(s) remaining).",
                                        "رأی‌گیری تبعید برای $accusedName فعال است (${strings.digit(state.pendingExile.waitingFor.size)} رأی باقی).",
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    // Direct Turn Flow Action Controls
                    if (!state.isOver() && state.pendingExile == null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            when {
                                phase == DowPhase.COLONY_PHASE -> {
                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onResolveColonyPhase()
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_hub_resolve_colony_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = strings.t(
                                                "Resolve Colony Phase → Round ${strings.digit((state.round + 1).coerceAtMost(state.maxRounds))}",
                                                "اجرای فاز کلنی ← دور ${strings.digit((state.round + 1).coerceAtMost(state.maxRounds))}",
                                            ),
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                isMyTurn && phase == DowPhase.PLAYER_TURNS -> {
                                    BeveledLacquerCtaButton(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onEndTurn()
                                        },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("dow_hub_end_turn_btn"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(18.dp).mirrorForRtl(),
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (nextPlayer != null) {
                                                strings.t("End Turn → ${nextPlayer.name}", "پایان نوبت ← ${nextPlayer.name}")
                                            } else {
                                                strings.t("End Turn → Colony Phase", "پایان نوبت ← فاز کلنی")
                                            },
                                            color = IvoryCardSurface,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            if (canCallExile) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onOpenExileCouncil()
                                    },
                                    border = BorderStroke(1.3.dp, DeadOfWinterPalette.BiohazardCrimson),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_hub_call_exile_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Gavel,
                                        contentDescription = strings.voteToExile,
                                        tint = DeadOfWinterPalette.BiohazardCrimson,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = strings.t("Exile Vote", "رأی تبعید"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = DeadOfWinterPalette.BiohazardCrimson,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. ROUND EVENT CHRONICLE
            if (roundEvents.isNotEmpty()) {
                BrassOrnamentDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dow_round_event_feed"),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = BurnishedGold,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = strings.t(
                                    "ROUND ${strings.digit(state.round)} EVENTS (${strings.digit(roundEvents.size)})",
                                    "رویدادهای دور ${strings.digit(state.round)} (${strings.digit(roundEvents.size)})",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (roundEvents.size > 3) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAllEvents = !showAllEvents }
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = if (showAllEvents) strings.t("Less", "کمتر") else strings.t("All", "همه"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = BurnishedGold,
                                )
                                Icon(
                                    imageVector = if (showAllEvents) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                    contentDescription = null,
                                    tint = BurnishedGold,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }

                    val visibleEvents = if (showAllEvents) roundEvents.take(10) else roundEvents.take(3)
                    visibleEvents.forEach { entry ->
                        RoundEventRow(entry = entry)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoraleCollapseTriggerCard(
    risk: DowMoraleRiskProjection,
    isGameOver: Boolean,
    strings: DowStrings,
) {
    val pulse = rememberInfiniteTransition(label = "morale_collapse_pulse")
    val pulseAlpha by pulse.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "morale_collapse_alpha",
    )

    val accent = when {
        isGameOver && risk.currentMorale <= 0 -> DeadOfWinterPalette.BiohazardCrimson
        risk.isCollapseImminent -> DeadOfWinterPalette.BiohazardCrimson
        risk.isWatchLevel -> DeadOfWinterPalette.NoiseAmber
        else -> ImperialJade
    }
    val borderColor = if (risk.isCollapseImminent) accent.copy(alpha = pulseAlpha) else accent.copy(alpha = 0.65f)
    val bgColor = accent.copy(alpha = if (risk.isCollapseImminent) 0.16f else 0.10f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_morale_collapse_trigger"),
        shape = RoundedCornerShape(13.dp),
        color = bgColor,
        border = BorderStroke(if (risk.isCollapseImminent) 1.8.dp else 1.2.dp, borderColor),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.22f))
                        .border(1.2.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (risk.isCollapseImminent) Icons.Default.Dangerous else Icons.Default.Favorite,
                        contentDescription = strings.morale,
                        tint = accent,
                        modifier = Modifier.size(17.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            risk.currentMorale <= 0 -> strings.t(
                                "MORALE HIT ZERO — COLONY COLLAPSED!",
                                "روحیه به صفر رسید — کلنی سقوط کرد!",
                            )
                            risk.isCollapseImminent -> strings.t(
                                "END-OF-GAME TRIGGER IMMINENT (MORALE → 0)",
                                "هشدار پایان بازی — سقوط روحیه به ۰ نزدیک است!",
                            )
                            risk.isWatchLevel -> strings.t(
                                "MORALE UNDER PRESSURE · 0 = GAME OVER",
                                "فشار بر روحیه · ۰ = پایان بازی",
                            )
                            else -> strings.t(
                                "COLONY MORALE STEADY · 0 = END-OF-GAME TRIGGER",
                                "روحیه کلنی پایدار · ۰ = شرط پایان بازی",
                            )
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                    )
                    Text(
                        text = if (risk.totalProjectedDrop > 0) {
                            strings.t(
                                "Current ${strings.digit(risk.currentMorale)} → Projected ${strings.digit(risk.projectedMorale)} after Colony Phase (-${strings.digit(risk.totalProjectedDrop)} at risk).",
                                "فعلی ${strings.digit(risk.currentMorale)} ← پیش‌بینی ${strings.digit(risk.projectedMorale)} پس از فاز کلنی (-${strings.digit(risk.totalProjectedDrop)} در خطر).",
                            )
                        } else {
                            strings.t(
                                "Current Morale ${strings.digit(risk.currentMorale)}/10 · If Morale reaches 0, the Colony falls immediately.",
                                "روحیه فعلی ${strings.digit(risk.currentMorale)}/۱۰ · رسیدن روحیه به ۰ باعث پایان فوری بازی می‌شود.",
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Visual Morale-to-Zero Progress Bar
            LinearProgressIndicator(
                progress = { (risk.currentMorale.toFloat() / 10f).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = accent,
                trackColor = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.25f),
            )

            // Active Morale Threat Pills
            val hasThreats = risk.starvationRisk > 0 || risk.wasteRisk > 0 || risk.crisisRisk > 0 || risk.exiledInnocentsCount > 0
            AnimatedVisibility(visible = hasThreats) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (risk.starvationRisk > 0) {
                        MoraleThreatBadge(
                            text = strings.t(
                                "Food Short: -${strings.digit(risk.starvationRisk)}",
                                "کمبود غذا: -${strings.digit(risk.starvationRisk)}",
                            ),
                            color = DeadOfWinterPalette.StarvationRust,
                        )
                    }
                    if (risk.wasteRisk > 0) {
                        MoraleThreatBadge(
                            text = strings.t(
                                "Waste Overflow: -${strings.digit(risk.wasteRisk)}",
                                "سرریز زباله: -${strings.digit(risk.wasteRisk)}",
                            ),
                            color = DeadOfWinterPalette.WasteMoss,
                        )
                    }
                    if (risk.crisisRisk > 0) {
                        MoraleThreatBadge(
                            text = strings.t(
                                "Unmet Crisis: -${strings.digit(risk.crisisRisk)}",
                                "بحران حل‌نشده: -${strings.digit(risk.crisisRisk)}",
                            ),
                            color = DeadOfWinterPalette.CrisisHeaderCrimson,
                        )
                    }
                    if (risk.exiledInnocentsCount > 0) {
                        MoraleThreatBadge(
                            text = strings.t(
                                "Exiled Innocents: ${strings.digit(risk.exiledInnocentsCount)}/2 (2 = 0 Morale)",
                                "بی‌گناهان تبعیدی: ${strings.digit(risk.exiledInnocentsCount)}/۲ (۲ = روحیه ۰)",
                            ),
                            color = DeadOfWinterPalette.ExilePurple,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MoraleThreatBadge(
    text: String,
    color: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun RoundPhasePill(
    stepNum: String,
    label: String,
    active: Boolean,
    completed: Boolean,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        active -> Brush.horizontalGradient(
            listOf(DeadOfWinterPalette.FrostTableSlate, DeadOfWinterPalette.SurvivorHeaderSlate),
        )
        completed -> Brush.horizontalGradient(
            listOf(ImperialJade.copy(alpha = 0.22f), ImperialJade.copy(alpha = 0.12f)),
        )
        else -> Brush.horizontalGradient(
            listOf(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            ),
        )
    }
    val border = when {
        active -> BurnishedGoldBright
        completed -> ImperialJade
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(if (active) 1.4.dp else 1.dp, border, RoundedCornerShape(9.dp))
            .padding(horizontal = 7.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (completed) {
            Icon(
                imageVector = Icons.Default.CheckCircle,
                contentDescription = null,
                tint = ImperialJade,
                modifier = Modifier.size(13.dp),
            )
        } else {
            Text(
                text = "$stepNum.",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                color = if (active) BurnishedGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (active) FontWeight.ExtraBold else FontWeight.SemiBold,
                fontSize = 10.sp,
            ),
            color = if (active) DeadOfWinterPalette.SnowdriftPaper else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun TurnFlowPlayerChip(
    slot: DowTurnSlot,
    strings: DowStrings,
) {
    val player = slot.player
    val standeeColor = DeadOfWinterPalette.standeeColor(player.colorIndex)
    val borderColor = when {
        slot.isActive -> BurnishedGoldBright
        player.isExiled -> DeadOfWinterPalette.ExilePurple
        slot.hasActedThisRound -> ImperialJade.copy(alpha = 0.7f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val bgColor = when {
        slot.isActive -> BurnishedGold.copy(alpha = 0.16f)
        player.isExiled -> DeadOfWinterPalette.ExilePurple.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }

    Surface(
        modifier = Modifier.testTag("dow_turn_slot_${player.id}"),
        shape = RoundedCornerShape(12.dp),
        color = bgColor,
        border = BorderStroke(if (slot.isActive) 1.6.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = player.avatarId,
                ringColor = standeeColor,
                size = 28.dp,
                isActive = slot.isActive,
                isBot = player.isBot,
            )
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    if (slot.isFirstPlayer) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = strings.t("First Player", "بازیکن اول"),
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(12.dp),
                        )
                    }
                    Text(
                        text = player.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = when {
                        slot.isActive -> strings.t("ACTIVE TURN", "نوبت فعال")
                        player.isExiled -> strings.t("EXILED", "تبعیدی")
                        slot.hasActedThisRound -> strings.t("ACTED", "انجام شد")
                        slot.isNextUp -> strings.t("UP NEXT", "نوبت بعدی")
                        else -> strings.t("WAITING", "در انتظار")
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                    ),
                    color = when {
                        slot.isActive -> BurnishedGold
                        player.isExiled -> DeadOfWinterPalette.ExilePurple
                        slot.hasActedThisRound -> ImperialJade
                        slot.isNextUp -> DeadOfWinterPalette.GlacierIceDeep
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun RoundEventRow(entry: DowLogEntry) {
    val dotColor = when (entry.category) {
        "MORALE" -> DeadOfWinterPalette.BiohazardCrimson
        "VOTE", "EXILE" -> DeadOfWinterPalette.ExilePurple
        "CRISIS" -> DeadOfWinterPalette.CrisisHeaderCrimson
        "CROSSROADS" -> DeadOfWinterPalette.CrossroadsHeaderAmber
        "COLONY" -> BurnishedGold
        "SABOTAGE" -> DeadOfWinterPalette.BetrayerCrimson
        else -> DeadOfWinterPalette.GlacierIceDeep
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 1.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = entry.summary,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}
