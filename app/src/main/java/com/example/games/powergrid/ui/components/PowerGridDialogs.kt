package com.example.games.powergrid.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens

@Composable
fun PowerGridRulesDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
    mapTitle: String? = null,
    mapRule: String? = null,
) {
    val strings = remember(isPersian) { PowerGridStrings(isPersian) }
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(14.dp)
                .testTag("powergrid_rules_dialog"),
            shape = RoundedCornerShape(24.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.4.dp, PowerGridTokens.Brass.copy(alpha = 0.65f)),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(PowerGridTokens.Copper.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = PowerGridTokens.accentGold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.rulesTitle,
                            color = PowerGridTokens.uiTextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                        )
                        if (!mapTitle.isNullOrBlank()) {
                            Text(
                                text = mapTitle,
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 10.5.sp,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp).testTag("powergrid_rules_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.closeLabel, tint = PowerGridTokens.uiTextMuted)
                    }
                }
                if (!mapRule.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PowerGridTokens.Brass.copy(alpha = 0.12f),
                        border = BorderStroke(0.9.dp, PowerGridTokens.Brass.copy(alpha = 0.5f)),
                    ) {
                        Text(
                            text = "${strings.mapRuleLabel}: $mapRule",
                            color = PowerGridTokens.accentGold,
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
                PowerGridRulesSection(strings.rulesQuickStartTitle, strings.rulesQuickStartBody)
                PowerGridRulesSection(strings.tutorialStep1Title, strings.tutorialStep1Body)
                PowerGridRulesSection(strings.tutorialStep2Title, strings.tutorialStep2Body)
                PowerGridRulesSection(strings.tutorialStep3Title, strings.tutorialStep3Body)
                PowerGridRulesSection(strings.tutorialStep4Title, strings.tutorialStep4Body)
                PowerGridRulesSection(strings.rulesScoringTitle, strings.rulesScoringBody)
                PowerGridRulesSection(strings.rulesExpansionTitle, strings.rulesExpansionBody)
                PowerGridRulesSection(strings.rulesBotTitle, strings.rulesBotBody)
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        onDismiss()
                    },
                    cornerRadius = 14.dp,
                    contentPaddingVertical = 10.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_rules_done_btn"),
                ) {
                    Text(strings.closeLabel, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun PowerGridRulesSection(title: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            color = PowerGridTokens.accentGold,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
        )
        Text(
            text = body,
            color = PowerGridTokens.uiTextMuted,
            fontSize = 10.5.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
fun PowerGridLogDialog(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .padding(14.dp)
                .testTag("powergrid_log_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.3.dp, PowerGridTokens.Brass.copy(alpha = 0.6f)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.logTitle,
                        color = PowerGridTokens.uiTextPrimary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                    )
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier.size(48.dp).testTag("powergrid_log_close_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = strings.closeLabel, tint = PowerGridTokens.uiTextMuted)
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    state.log.reversed().forEach { entry ->
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                            Text(
                                text = "${strings.roundStep(entry.round, entry.step)} · ${entry.tone.name}",
                                color = PowerGridTokens.accentGold,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = if (strings.isPersian) entry.messageFa.ifBlank { entry.messageEn } else entry.messageEn,
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGridEndGameDialog(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    onPlayAgain: () -> Unit,
    onReturnToHub: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }
    val scores = if (state.finalScores.isNotEmpty()) state.finalScores else emptyList()
    val champions = scores.filter { it.rank == 1 }.ifEmpty { listOfNotNull(scores.firstOrNull()) }
    val winner = champions.firstOrNull()
    val championNames = champions.joinToString(" & ") { it.playerName }
    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .padding(14.dp)
                .testTag("powergrid_end_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.8.dp, PowerGridTokens.accentGold.copy(alpha = 0.75f)),
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(44.dp))
                Text(
                    text = strings.finalStandingsTitle,
                    color = PowerGridTokens.uiTextPrimary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
                if (winner != null) {
                    Text(
                        text = "${strings.winnerLabel}: $championNames",
                        color = PowerGridTokens.accentGold,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = "${strings.powerableCitiesLabel}: ${winner.powerableCities} · ${strings.money(winner.money)} · ${strings.cityCount(winner.cityCount)}",
                        color = PowerGridTokens.uiTextMuted,
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center,
                    )
                }
                Spacer(Modifier.size(2.dp))
                scores.forEachIndexed { index, score ->
                    val alpha by animateFloatAsState(
                        targetValue = if (revealed) 1f else 0f,
                        animationSpec = tween(durationMillis = 420, delayMillis = index * 110),
                        label = "end_row_alpha_$index",
                    )
                    val offset by animateFloatAsState(
                        targetValue = if (revealed) 0f else 24f,
                        animationSpec = tween(durationMillis = 420, delayMillis = index * 110),
                        label = "end_row_offset_$index",
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer { this.alpha = alpha; translationY = offset }
                            .testTag("powergrid_end_row_$index"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (index == 0) PowerGridTokens.Brass.copy(alpha = 0.18f) else PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.78f),
                        border = BorderStroke(
                            1.dp,
                            if (index == 0) PowerGridTokens.accentGold else PowerGridTokens.uiBorder,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(if (index == 0) PowerGridTokens.BrassBright else PowerGridTokens.uiSurface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.digits(score.rank),
                                    color = if (index == 0) PowerGridTokens.Obsidian else PowerGridTokens.uiTextPrimary,
                                    fontFamily = PowerGridTokens.monoFont(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = score.playerName,
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                )
                                Text(
                                    text = "${strings.powerableCitiesLabel}: ${score.powerableCities} · ${strings.cityCount(score.cityCount)}",
                                    color = PowerGridTokens.uiTextMuted,
                                    fontSize = 9.sp,
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.money(score.money),
                                    color = PowerGridTokens.accentGold,
                                    fontFamily = PowerGridTokens.monoFont(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 11.sp,
                                )
                                if (score.shares > 0) {
                                    Text(
                                        text = "${strings.shareLabel}: ${score.shares}",
                                        color = PowerGridTokens.uiTextFaint,
                                        fontSize = 8.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        onPlayAgain()
                    },
                    cornerRadius = 14.dp,
                    contentPaddingVertical = 10.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_play_again_btn"),
                ) {
                    Text(strings.playAgainLabel, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onReturnToHub()
                    },
                    border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_return_hub_btn"),
                ) {
                    Text(strings.returnToHubLabel, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PowerGridHandoffOverlay(
    playerName: String,
    strings: PowerGridStrings,
    onContinue: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PowerGridTokens.uiScrim)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        awaitPointerEvent().changes.forEach { it.consume() }
                    }
                }
            }
            .testTag("powergrid_handoff_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .padding(20.dp),
            shape = RoundedCornerShape(24.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.5.dp, PowerGridTokens.accentGold.copy(alpha = 0.7f)),
            tonalElevation = 12.dp,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Bolt, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(38.dp))
                Text(
                    text = strings.passDeviceTitle,
                    color = PowerGridTokens.uiTextPrimary,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = "$playerName — ${strings.passDeviceBody}",
                    color = PowerGridTokens.uiTextMuted,
                    fontSize = 11.5.sp,
                    textAlign = TextAlign.Center,
                )
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.cardTap()
                        onContinue()
                    },
                    cornerRadius = 14.dp,
                    contentPaddingVertical = 10.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_handoff_continue_btn"),
                ) {
                    Text(strings.tapToContinue, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}
