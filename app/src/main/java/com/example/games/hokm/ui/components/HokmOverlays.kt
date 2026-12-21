package com.example.games.hokm.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HokmPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.hokm.model.HokmHandOutcome
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPlayer
import com.example.games.hokm.model.HokmRoundSummary
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.ui.HokmStringBundle
import com.example.core.cards.GuildCardCosmetics as ShelemCosmetics
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin
import com.example.core.cards.ShelemPlayingCard
import com.example.core.cards.computeNonOverlappingTrickLayout
import com.example.core.cards.standardSeatAngleDegrees as shelemSeatAngleDegrees
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class HokmScoreboardTab {
    STANDINGS,
    LAST_TRICK,
    PAST_ROUNDS,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HokmScoreboardDialog(
    state: HokmMatchState,
    strings: HokmStringBundle,
    initialTab: HokmScoreboardTab = HokmScoreboardTab.STANDINGS,
    onDismiss: () -> Unit,
    viewerSeat: Int = 0,
    deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.72f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 540.dp)
                .testTag("hokm_scoreboard_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (activeTab != HokmScoreboardTab.STANDINGS) Icons.Default.History else Icons.Default.Scoreboard,
                            contentDescription = null,
                            tint = BurnishedGold,
                        )
                        Text(
                            text = when (activeTab) {
                                HokmScoreboardTab.PAST_ROUNDS -> strings.pastRounds
                                HokmScoreboardTab.LAST_TRICK -> strings.lastTrick
                                HokmScoreboardTab.STANDINGS -> strings.scoreboard
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hokm_scoreboard_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (strings.isPersian) "بستن" else "Close",
                        )
                    }
                }

                // Segmented Tab Switcher (Standings vs Last Trick vs Past Rounds)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val standingsSelected = activeTab == HokmScoreboardTab.STANDINGS
                    Surface(
                        onClick = { activeTab = HokmScoreboardTab.STANDINGS },
                        shape = RoundedCornerShape(12.dp),
                        color = if (standingsSelected) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.2.dp, if (standingsSelected) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("hokm_scoreboard_tab_standings"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                            Text(
                                text = strings.scoreboard,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (standingsSelected) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    val lastTrickSelected = activeTab == HokmScoreboardTab.LAST_TRICK
                    Surface(
                        onClick = { activeTab = HokmScoreboardTab.LAST_TRICK },
                        shape = RoundedCornerShape(12.dp),
                        color = if (lastTrickSelected) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.2.dp, if (lastTrickSelected) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("hokm_scoreboard_tab_last"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp)) {
                            Text(
                                text = strings.lastTrick,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (lastTrickSelected) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }

                    val roundsSelected = activeTab == HokmScoreboardTab.PAST_ROUNDS
                    Surface(
                        onClick = { activeTab = HokmScoreboardTab.PAST_ROUNDS },
                        shape = RoundedCornerShape(12.dp),
                        color = if (roundsSelected) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.2.dp, if (roundsSelected) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 44.dp)
                            .testTag("hokm_scoreboard_tab_past_rounds"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                            Text(
                                text = if (strings.isPersian) {
                                    "${strings.pastRounds} (${strings.digits(state.roundHistory.size)})"
                                } else {
                                    "${strings.pastRounds} (${state.roundHistory.size})"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (roundsSelected) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (activeTab == HokmScoreboardTab.STANDINGS) {
                        HokmTeamStandingCard(
                            teamId = 0,
                            title = strings.teamA,
                            members = listOfNotNull(state.playerAt(0), state.playerAt(2)),
                            matchPoints = state.teamScore(0),
                            targetScore = state.rules.targetScore,
                            handTricks = state.teamTrickCount(0),
                            isHakemTeam = state.hakemTeam == 0,
                            accent = HokmPalette.TeamAGold,
                            strings = strings,
                        )
                        HokmTeamStandingCard(
                            teamId = 1,
                            title = strings.teamB,
                            members = listOfNotNull(state.playerAt(1), state.playerAt(3)),
                            matchPoints = state.teamScore(1),
                            targetScore = state.rules.targetScore,
                            handTricks = state.teamTrickCount(1),
                            isHakemTeam = state.hakemTeam == 1,
                            accent = HokmPalette.TeamBAzure,
                            strings = strings,
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Text(
                            text = if (strings.isPersian) "قواعد فعال و امتیازدهی" else "ACTIVE RULES & SCORING",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = BurnishedGold,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            HokmInfoPill(
                                text = if (strings.isPersian) "هدف: ${strings.digits(state.rules.targetScore)} امتیاز" else "Goal: ${state.rules.targetScore} pts",
                                accent = BurnishedGold,
                            )
                            HokmInfoPill(
                                text = if (strings.isPersian) "کُت ۷–۰ = +۲" else "Kot 7–0 = +2",
                                accent = HokmPalette.KotAmberAccent,
                            )
                            HokmInfoPill(
                                text = if (strings.isPersian) "حاکم کُتی = +۳" else "Hakem Koti = +3",
                                accent = HokmPalette.HakemKotiCrimsonAccent,
                            )
                            if (state.rules.allowBaamPush) {
                                HokmInfoPill(
                                    text = if (strings.isPersian) "بام ۱۳–۰ = برد فوری" else "Baam 13–0 = Instant Win",
                                    accent = HokmPalette.BaamRoyalAccent,
                                )
                            }
                            if (state.rules.allowNoTrumpModes) {
                                HokmInfoPill(
                                    text = if (strings.isPersian) "سرس و نرس فعال" else "Saras & Naras On",
                                    accent = HokmPalette.SarasCyan,
                                )
                            }
                        }
                    } else if (activeTab == HokmScoreboardTab.LAST_TRICK) {
                        HokmLastTrickContent(
                            state = state,
                            strings = strings,
                            deckSkin = deckSkin,
                            viewerSeat = viewerSeat,
                        )
                    } else {
                        if (state.roundHistory.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("hokm_past_rounds_empty"),
                            ) {
                                Text(
                                    text = if (strings.isPersian) {
                                        "هنوز هیچ دستی به پایان نرسیده است. پس از پایان هر دست، جزئیات کامل حاکم، خال حکم، نتیجه کُت/بام و امتیاز تیم‌ها اینجا ثبت می‌شود."
                                    } else {
                                        "No hands completed yet. Full round summaries — Hakem, declared Hokm/Saras/Naras, trick count, Kot/Baam outcome, and running scores — will appear here after each hand."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        } else {
                            state.roundHistory.asReversed().forEach { entry ->
                                HokmPastRoundLedgerCard(
                                    state = state,
                                    summary = entry,
                                    strings = strings,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HokmTeamStandingCard(
    teamId: Int,
    title: String,
    members: List<HokmPlayer>,
    matchPoints: Int,
    targetScore: Int,
    handTricks: Int,
    isHakemTeam: Boolean,
    accent: Color,
    strings: HokmStringBundle,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_standing_team_$teamId"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        color = accent,
                    )
                    if (isHakemTeam) {
                        HokmInfoPill(
                            text = "★ ${strings.hakem}",
                            accent = HokmPalette.HakemCrownGold,
                        )
                    }
                }
                Text(
                    text = members.joinToString(" & ") { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = if (strings.isPersian) {
                        "دست‌های این دور: ${strings.digits(handTricks)}"
                    } else {
                        "Current hand tricks: $handTricks"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${strings.digits(matchPoints)} / ${strings.digits(targetScore)}",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = accent,
                )
                Text(
                    text = if (strings.isPersian) "امتیاز بازی" else "Match Pts",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HokmPastRoundLedgerCard(
    state: HokmMatchState,
    summary: HokmRoundSummary,
    strings: HokmStringBundle,
) {
    val hakemName = state.playerAt(summary.hakemSeat)?.name ?: "Seat ${summary.hakemSeat + 1}"
    val outcomeAccent = when (summary.outcome) {
        HokmHandOutcome.BAAM, HokmHandOutcome.PAR_BAAM -> HokmPalette.BaamRoyalAccent
        HokmHandOutcome.HAKEM_KOTI -> HokmPalette.HakemKotiCrimsonAccent
        HokmHandOutcome.KOT -> HokmPalette.KotAmberAccent
        HokmHandOutcome.FAILED_BAAM -> BurnishedGold
        HokmHandOutcome.NORMAL -> ImperialJade
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
        border = BorderStroke(1.dp, outcomeAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_past_round_card_${summary.roundNumber}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "دور ${strings.digits(summary.roundNumber)} · ${strings.trumpLabel(summary.trumpMode)}"
                    } else {
                        "Round ${summary.roundNumber} · ${strings.trumpLabel(summary.trumpMode)}"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                )
                HokmInfoPill(
                    text = strings.outcomeTitle(summary.outcome),
                    accent = outcomeAccent,
                )
            }
            Text(
                text = if (strings.isPersian) {
                    "حاکم: $hakemName · برنده: ${strings.teamName(summary.winningTeam)} · دست‌ها: ${strings.digits(summary.teamATricks)}–${strings.digits(summary.teamBTricks)}"
                } else {
                    "Hakem: $hakemName · Winner: ${strings.teamName(summary.winningTeam)} · Tricks: ${summary.teamATricks}–${summary.teamBTricks}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "امتیاز کل: تیم ۱ (${strings.digits(summary.teamAScoreAfter)}) · تیم ۲ (${strings.digits(summary.teamBScoreAfter)})"
                    } else {
                        "Running Score: Team A ${summary.teamAScoreAfter} · Team B ${summary.teamBScoreAfter}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = if (summary.outcome == HokmHandOutcome.BAAM || summary.outcome == HokmHandOutcome.PAR_BAAM) {
                        if (strings.isPersian) "برد قطعی" else "WIN"
                    } else {
                        "+${strings.digits(summary.pointsAwarded)}"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = outcomeAccent,
                )
            }
        }
    }
}

@Composable
fun HokmHandSummaryDialog(
    state: HokmMatchState,
    summary: HokmRoundSummary,
    canAdvance: Boolean,
    strings: HokmStringBundle,
    onDealNextHand: () -> Unit,
) {
    val outcomeAccent = when (summary.outcome) {
        HokmHandOutcome.BAAM, HokmHandOutcome.PAR_BAAM -> HokmPalette.BaamRoyalAccent
        HokmHandOutcome.HAKEM_KOTI -> HokmPalette.HakemKotiCrimsonAccent
        HokmHandOutcome.KOT -> HokmPalette.KotAmberAccent
        else -> BurnishedGold
    }
    val nextHakemName = state.playerAt(summary.nextHakemSeat)?.name.orEmpty()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = HokmPalette.DockGlassBg,
            border = BorderStroke(1.8.dp, outcomeAccent),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("hokm_hand_summary_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = when (summary.outcome) {
                        HokmHandOutcome.HAKEM_KOTI -> Icons.Default.LocalFireDepartment
                        HokmHandOutcome.KOT -> Icons.Default.AutoAwesome
                        else -> Icons.Default.EmojiEvents
                    },
                    contentDescription = null,
                    tint = outcomeAccent,
                    modifier = Modifier.size(34.dp),
                )
                Text(
                    text = strings.outcomeTitle(summary.outcome),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = outcomeAccent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) {
                        "دور ${strings.digits(summary.roundNumber)} · ${strings.trumpLabel(summary.trumpMode)} · دست‌ها ${strings.digits(summary.teamATricks)}–${strings.digits(summary.teamBTricks)}"
                    } else {
                        "Hand ${summary.roundNumber} · ${strings.trumpLabel(summary.trumpMode)} · Tricks ${summary.teamATricks}–${summary.teamBTricks}"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = IvoryCardSurface.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HokmPalette.HudPillChip,
                        border = BorderStroke(1.dp, HokmPalette.TeamAGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(strings.teamAShort, style = MaterialTheme.typography.labelSmall, color = HokmPalette.TeamAGold)
                            Text(
                                text = "${strings.digits(summary.teamAScoreAfter)} / ${strings.digits(state.rules.targetScore)}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = HokmPalette.HudPillChip,
                        border = BorderStroke(1.dp, HokmPalette.TeamBAzure.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(strings.teamBShort, style = MaterialTheme.typography.labelSmall, color = HokmPalette.TeamBAzure)
                            Text(
                                text = "${strings.digits(summary.teamBScoreAfter)} / ${strings.digits(state.rules.targetScore)}",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }

                Text(
                    text = if (strings.isPersian) "حاکم دست بعدی: $nextHakemName" else "Next Hand's Hakem: $nextHakemName",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = HokmPalette.HakemCrownGold,
                )

                if (canAdvance) {
                    Button(
                        onClick = onDealNextHand,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemPalette.BrassGlow,
                            contentColor = ShelemPalette.BidLeaderText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hokm_deal_next_hand_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (strings.isPersian) "پخش دست بعدی" else "Deal Next Hand",
                            fontWeight = FontWeight.Black,
                        )
                    }
                } else {
                    Text(
                        text = if (strings.isPersian) "در انتظار میزبان برای پخش دست بعدی…" else "Waiting for host to deal next hand…",
                        style = MaterialTheme.typography.bodySmall,
                        color = IvoryCardSurface.copy(alpha = 0.75f),
                    )
                }
            }
        }
    }
}

@Composable
fun HokmMatchOverDialog(
    state: HokmMatchState,
    strings: HokmStringBundle,
    onPlayAgain: (() -> Unit)?,
    onReturnToHall: () -> Unit,
) {
    val winnerTeam = state.winnerTeam ?: if (state.teamScore(0) >= state.teamScore(1)) 0 else 1
    val winnerNames = state.players.filter { it.teamId == winnerTeam }.joinToString(" & ") { it.name }
    val wonByBaam = state.lastRoundSummary?.outcome == HokmHandOutcome.BAAM ||
        state.lastRoundSummary?.outcome == HokmHandOutcome.PAR_BAAM
    val accent = if (wonByBaam) HokmPalette.BaamRoyalAccent else HokmPalette.TeamAGold

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HokmPalette.DockGlassBg,
            border = BorderStroke(2.dp, accent),
            shadowElevation = 20.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .testTag("hokm_match_over_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = if (wonByBaam) {
                        if (strings.isPersian) "★ پیروزی با بام ۱۳–۰!" else "★ BAAM 13–0 VICTORY!"
                    } else {
                        if (strings.isPersian) "قهرمان میز حُکم" else "Hokm Table Champions"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    color = accent,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${strings.teamName(winnerTeam)} · $winnerNames",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) {
                        "امتیاز نهایی: تیم ۱ (${strings.digits(state.teamScore(0))}) — تیم ۲ (${strings.digits(state.teamScore(1))})"
                    } else {
                        "Final Score: Team A ${state.teamScore(0)} — Team B ${state.teamScore(1)}"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = IvoryCardSurface.copy(alpha = 0.88f),
                )

                Spacer(Modifier.height(4.dp))
                if (onPlayAgain != null) {
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemPalette.BrassGlow,
                            contentColor = ShelemPalette.BidLeaderText,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hokm_play_again_btn"),
                    ) {
                        Text(
                            text = if (strings.isPersian) "بازی جدید" else "Play Again",
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                OutlinedButton(
                    onClick = onReturnToHall,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, IvoryCardSurface.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("hokm_return_hall_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "بازگشت به تالار" else "Return to Hall",
                        color = IvoryCardSurface,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
fun HokmLastTrickDialog(
    state: HokmMatchState,
    lastTrick: HokmTrick,
    deckSkin: ShelemDeckSkin,
    strings: HokmStringBundle,
    onDismiss: () -> Unit,
    viewerSeat: Int = 0,
) {
    val winnerName = state.playerAt(lastTrick.winnerSeat)?.name.orEmpty()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HokmPalette.DockGlassBg,
            border = BorderStroke(1.4.dp, ShelemPalette.FiligreeGold),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("hokm_last_trick_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.History,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (strings.isPersian) {
                                "دست قبلی (#${strings.digits(lastTrick.index + 1)})"
                            } else {
                                "Last Trick (#${lastTrick.index + 1})"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                        Text(
                            text = when {
                                winnerName.isNotBlank() && strings.isPersian -> "برنده: $winnerName"
                                winnerName.isNotBlank() -> "Won by $winnerName"
                                strings.isPersian -> "بدون برنده"
                                else -> "No winner"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryCardSurface.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hokm_last_trick_close_btn"),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (strings.isPersian) "بستن" else "Close",
                            tint = IvoryCardSurface,
                        )
                    }
                }
                HokmLastTrickSpatialTable(
                    trick = lastTrick,
                    state = state,
                    viewerSeat = viewerSeat,
                    strings = strings,
                    deckSkin = deckSkin,
                    cardWidth = 54.dp,
                    cardHeight = 78.dp,
                    tagPrefix = "hokm_last_trick_dialog",
                    legacyCardTagPrefix = "hokm_last_trick_card",
                )
            }
        }
    }
}

/**
 * The last completed trick, shown as the cards that were actually laid down.
 *
 * In Hokm a trick is one lead plus one answer from every seat. This view keeps the most
 * recent completed trick until the next one finishes (the engine keeps
 * [HokmMatchState.lastTrick] for exactly that), so the table can always look back at what
 * was just played.
 */
@Composable
private fun HokmLastTrickContent(
    state: HokmMatchState,
    strings: HokmStringBundle,
    deckSkin: ShelemDeckSkin,
    viewerSeat: Int,
    modifier: Modifier = Modifier,
) {
    val trick = state.lastTrick
    if (trick == null || trick.plays.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("hokm_last_trick_empty"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(22.dp),
                )
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (strings.isPersian) "هنوز دستی بازی نشده" else "No trick played yet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "با کامل شدن اولین دست، کارت‌های همان دست اینجا نمایش داده می‌شود."
                        } else {
                            "The first completed trick appears here with every card that was played."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val winnerName = trick.winnerSeat?.let { state.playerAt(it)?.name }.orEmpty()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("hokm_last_trick_content"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = buildString {
                append(if (strings.isPersian) "دست ${strings.digits(trick.index + 1)}" else "Trick ${trick.index + 1}")
                if (winnerName.isNotBlank()) {
                    append(" · ")
                    append(if (strings.isPersian) "برنده $winnerName" else "won by $winnerName")
                }
            },
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = ShelemPalette.FiligreeGoldBright,
        )

        HokmLastTrickSpatialTable(
            trick = trick,
            state = state,
            viewerSeat = viewerSeat,
            strings = strings,
            deckSkin = deckSkin,
            cardWidth = 46.dp,
            cardHeight = 66.dp,
            tagPrefix = "hokm_last_trick",
        )
    }
}

/**
 * Miniature table for a completed Hokm trick.
 *
 * Each card is pinned to the same polar seat slot the live table uses for that player, so the
 * recap reads like the moment the trick landed: the viewer at the south edge, the seat to
 * their right on the east, their partner across the north, and their left on the west. The
 * numbered badge on each card records the actual play order.
 */
@Composable
private fun HokmLastTrickSpatialTable(
    trick: HokmTrick,
    state: HokmMatchState,
    viewerSeat: Int,
    strings: HokmStringBundle,
    deckSkin: ShelemDeckSkin,
    cardWidth: Dp,
    cardHeight: Dp,
    tagPrefix: String,
    legacyCardTagPrefix: String? = null,
    modifier: Modifier = Modifier,
) {
    val seatCount = state.seatCount.coerceAtLeast(1)
    val density = LocalDensity.current
    val cardWidthPx = with(density) { cardWidth.toPx() }
    val cardHeightPx = with(density) { cardHeight.toPx() }
    val labelExtraWPx = with(density) { 18.dp.toPx() }
    val nameHeightPx = with(density) { 16.sp.toPx() }
    val gapPx = with(density) { 2.dp.toPx() }
    val edgePx = with(density) { 4.dp.toPx() }
    val minSlotGapPx = with(density) { 5.dp.toPx() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(cardHeight * 3f + 40.dp)
            .testTag("${tagPrefix}_spatial_table"),
    ) {
        val stageW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val stageH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        val cx = stageW / 2f
        val cy = stageH / 2f

        val seatAngles = remember(seatCount) {
            (0 until seatCount).map { rel -> shelemSeatAngleDegrees(rel, seatCount) * PI / 180.0 }
        }
        val preferredSlotW = cardWidthPx + labelExtraWPx
        val preferredSlotH = cardHeightPx + nameHeightPx + gapPx
        val slotLayout = remember(stageW, stageH, seatCount, preferredSlotW, preferredSlotH) {
            computeNonOverlappingTrickLayout(
                arenaLeft = edgePx,
                arenaTop = edgePx,
                arenaRight = (stageW - edgePx).coerceAtLeast(edgePx + 24f),
                arenaBottom = (stageH - edgePx).coerceAtLeast(edgePx + 24f),
                seatAnglesRad = seatAngles,
                preferredCardW = preferredSlotW,
                preferredCardH = preferredSlotH,
                minGapPx = minSlotGapPx,
                maxWinnerScale = 1.0f,
            )
        }
        val slotScale = (slotLayout.cardWPx / preferredSlotW.coerceAtLeast(1f)).coerceIn(0.60f, 1.0f)
        val fittedCardW = with(density) { (cardWidthPx * slotScale).toDp() }
        val fittedCardH = with(density) { (cardHeightPx * slotScale).toDp() }
        val fittedSlotW = with(density) { slotLayout.cardWPx.toDp() }
        val fittedSlotWPx = slotLayout.cardWPx
        val fittedSlotHPx = slotLayout.cardHPx

        val feltRx = (stageW * 0.5f - edgePx).coerceAtLeast(24f)
        val feltRy = (stageH * 0.5f - edgePx).coerceAtLeast(24f)

        Canvas(modifier = Modifier.fillMaxSize()) {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(HokmPalette.SapphireCarpetGlow, HokmPalette.SapphireCarpetBase),
                    center = Offset(cx, cy),
                    radius = (feltRx + feltRy) * 0.5f,
                ),
                topLeft = Offset(cx - feltRx, cy - feltRy),
                size = Size(feltRx * 2f, feltRy * 2f),
            )
            drawOval(
                color = ShelemPalette.FiligreeGold.copy(alpha = 0.5f),
                topLeft = Offset(cx - feltRx, cy - feltRy),
                size = Size(feltRx * 2f, feltRy * 2f),
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }

        trick.plays.forEachIndexed { playIndex, play ->
            val player = state.playerAt(play.seat) ?: return@forEachIndexed
            val relative = ((play.seat - viewerSeat) % seatCount + seatCount) % seatCount
            val slot = slotLayout.slots.getOrElse(relative) { slotLayout.slots.first() }
            val rad = seatAngles[relative]
            val sinA = sin(rad).toFloat()
            // The viewer's south slot carries its label below the card so the felt centre stays
            // empty; every other slot carries it above, away from the middle of the table.
            val nameBelow = sinA > 0.55f
            val x = slot.centerX - fittedSlotWPx / 2f
            val y = slot.centerY - fittedSlotHPx / 2f
            val maxX = (stageW - fittedSlotWPx).coerceAtLeast(0f)
            val maxY = (stageH - fittedSlotHPx).coerceAtLeast(0f)
            val isWinner = play.seat == trick.winnerSeat

            Column(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x.roundToInt().coerceIn(0, maxX.roundToInt()),
                            y.roundToInt().coerceIn(0, maxY.roundToInt()),
                        )
                    }
                    .width(fittedSlotW)
                    .testTag("${tagPrefix}_seat_${play.seat}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (!nameBelow) {
                    HokmLastTrickName(
                        name = player.name,
                        order = playIndex + 1,
                        orderTag = "${tagPrefix}_order_$playIndex",
                        isWinner = isWinner,
                        strings = strings,
                        modifier = Modifier.testTag("${tagPrefix}_name_$playIndex"),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(width = fittedCardW, height = fittedCardH)
                        .testTag("${tagPrefix}_card_$playIndex"),
                ) {
                    ShelemPlayingCard(
                        card = play.card.toRenderCard(),
                        deckSkin = deckSkin,
                        isPersian = strings.isPersian,
                        width = fittedCardW,
                        height = fittedCardH,
                        isTrump = state.trumpMode?.suit != null && play.card.suit == state.trumpMode.suit,
                        isHighlighted = isWinner,
                        compact = true,
                        modifier = if (legacyCardTagPrefix != null) {
                            Modifier.testTag("${legacyCardTagPrefix}_${play.seat}")
                        } else {
                            Modifier
                        },
                    )
                }
                if (nameBelow) {
                    HokmLastTrickName(
                        name = player.name,
                        order = playIndex + 1,
                        orderTag = "${tagPrefix}_order_$playIndex",
                        isWinner = isWinner,
                        strings = strings,
                        modifier = Modifier.testTag("${tagPrefix}_name_$playIndex"),
                    )
                }
            }
        }
    }
}

@Composable
private fun HokmLastTrickName(
    name: String,
    order: Int,
    orderTag: String,
    isWinner: Boolean,
    strings: HokmStringBundle,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // The play-order number lives beside the name, never on the card face: the top-left
        // corner rank is the player's first read and must stay fully visible.
        Surface(
            shape = CircleShape,
            color = if (isWinner) ShelemPalette.FiligreeGoldBright else HokmPalette.HudPillDark,
            border = BorderStroke(0.8.dp, ShelemPalette.FiligreeGold),
            modifier = Modifier
                .size(12.dp)
                .testTag(orderTag),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = strings.digits(order),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 6.5.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = if (isWinner) HokmPalette.SapphireCarpetBase else ShelemPalette.FiligreeGoldBright,
                )
            }
        }
        Text(
            text = name.substringBefore(" "),
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.sp,
                fontWeight = if (isWinner) FontWeight.Black else FontWeight.Medium,
            ),
            color = if (isWinner) ShelemPalette.FiligreeGoldBright else IvoryCardSurface.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun HokmDeckStudioDialog(
    selectedDeck: ShelemDeckSkin,
    strings: HokmStringBundle,
    onSelectDeck: (ShelemDeckSkin) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.3.dp, BurnishedGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("hokm_deck_studio_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Palette, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (strings.isPersian) "بستن" else "Close",
                        )
                    }
                }
                ShelemDeckSkin.entries.forEach { skin ->
                    val chosen = skin == selectedDeck
                    Surface(
                        onClick = { onSelectDeck(skin) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) BurnishedGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(if (chosen) 1.6.dp else 1.dp, if (chosen) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("hokm_deck_skin_${skin.storageKey}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = skin.title(strings.isPersian),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            if (chosen) {
                                Text(
                                    text = if (strings.isPersian) "فعال" else "Active",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = BurnishedGold,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HokmRulesCodexDialog(
    strings: HokmStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BurnishedGold),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .testTag("hokm_rules_codex_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = if (strings.isPersian) "قوانین رسمی بازی حُکم" else "Official Persian Hokm Rules",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (strings.isPersian) "بستن" else "Close",
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 440.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HokmRuleSection(
                        title = if (strings.isPersian) "۱. انتخاب حاکم و پخش ۵ + ۸" else "1. Ace Draw & 5 + 8 Deal",
                        body = if (strings.isPersian) {
                            "چهار بازیکن در دو تیم ۲ نفره روبه‌روی هم می‌نشینند (تیم ۱: جنوب و شمال؛ تیم ۲: شرق و غرب). برای انتخاب اولین حاکم کارت‌ها یکی‌یکی رو می‌شود تا اولین تک (آس) بیاید. سپس به حاکم ۵ کارت داده می‌شود تا خال حکم را اعلام کند، و پس از اعلام حکم ۸ کارت باقی‌مانده پخش می‌شود (۱۳ کارت برای هر نفر)."
                        } else {
                            "Four players form two opposite partnerships (South & North vs East & West). Cards are dealt face-up until the first Ace crowns the initial Hakem. Everyone receives 5 cards first; Hakem declares the trump suit (Hokm), then the remaining 8 cards are dealt (13 cards each)."
                        },
                    )
                    HokmRuleSection(
                        title = if (strings.isPersian) "۲. جریان بازی و رعایت خال" else "2. Follow-Suit & Trick Play",
                        body = if (strings.isPersian) {
                            "حاکم اولین دست را شروع می‌کند. همه باید در صورت داشتن، همان خال زمینه را بازی کنند. اگر از خال زمینه نداشته باشید می‌توانید بُرش بزنید (خال حکم بازی کنید) یا کارت دیگری رد کنید. برنده هر دست شروع‌کننده دست بعدی است."
                        } else {
                            "Hakem leads trick 1. Players must follow the lead suit if able. If void, you may trump (cut with Hokm) or discard. Highest trump wins the trick, or highest card of the lead suit. The trick winner leads next."
                        },
                    )
                    HokmRuleSection(
                        title = if (strings.isPersian) "۳. کُت (۷–۰) و حاکم کُتی" else "3. Kot (7–0) & Hakem Koti",
                        body = if (strings.isPersian) {
                            "اولین تیمی که ۷ دست ببرد برنده دور است (+۱ امتیاز). اگر تیم حاکم ۷–۰ ببرد کُت کرده و +۲ امتیاز می‌گیرد. اگر تیم غیرحاکم تیم حاکم را ۷–۰ شکست دهد حاکم کُتی رخ داده و +۳ امتیاز می‌گیرد!"
                        } else {
                            "First team to 7 tricks wins the hand (+1 match point). Winning 7–0 as Hakem's team is a Kot (+2 points). Shutting out Hakem's team 7–0 as Defenders is a Hakem Koti (+3 points)!"
                        },
                    )
                    HokmRuleSection(
                        title = if (strings.isPersian) "۴. بام و پَربام (۱۳–۰)" else "4. Baam & Par-Baam (13–0 Sweep)",
                        body = if (strings.isPersian) {
                            "وقتی تیمی به امتیاز ۷–۰ می‌رسد، می‌تواند کُت را همان لحظه بگیرد یا ریسک کند و برای بام (۱۳ دست پیاپی) ادامه دهد! اگر هر ۱۳ دست را ببرد (بام / پَربام) فوراً برنده کل مسابقه می‌شود؛ اما اگر حریف حتی یک دست بگیرد، امتیاز کُت از دست می‌رود و فقط +۱ امتیاز عادی ثبت می‌شود."
                        } else {
                            "At 7–0, the leading team may claim their Kot (+2 / +3) immediately OR risk it to push for Baam (all 13 tricks). Sweeping 13–0 (Baam / Par-Baam) wins the entire match instantly! If opponents take even a single trick during a Baam push, the Kot bonus is forfeited and only +1 normal point is awarded."
                        },
                    )
                    HokmRuleSection(
                        title = if (strings.isPersian) "۵. سرس و نرس (اختیاری)" else "5. Saras & Naras (Optional)",
                        body = if (strings.isPersian) {
                            "با فعال کردن حالت بدون حکم در تنظیمات: در «سرس» هیچ خال حکمی وجود ندارد و تک بالاترین کارت است؛ در «نرس» نیز بدون حکم ولی ترتیب کارت‌ها برعکس است و ۲ قوی‌ترین کارت و تک ضعیف‌ترین کارت است."
                        } else {
                            "When enabled in Match Settings: Saras is No-Trump with Ace high; Naras is No-Trump with inverted ranks where 2 is the highest card and Ace is the lowest."
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HokmRuleSection(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun HokmPrivacyHandoverOverlay(
    player: HokmPlayer,
    strings: HokmStringBundle,
    onRevealHand: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HokmPalette.HandoverScrim)
            .testTag("hokm_privacy_handover_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HokmPalette.DockGlassBg,
            border = BorderStroke(1.6.dp, ShelemPalette.FiligreeGold),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = if (player.teamId == 0) HokmPalette.TeamAGold else HokmPalette.TeamBAzure,
                    size = 64.dp,
                    isActive = true,
                )
                Text(
                    text = if (strings.isPersian) "دستگاه را به ${player.name} بدهید" else "Pass Device to ${player.name}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = IvoryCardSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) "برای دیدن کارت‌های خصوصی خود دکمه زیر را لمس کنید." else "Tap below once others look away to reveal your private hand.",
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryCardSurface.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRevealHand,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShelemPalette.BrassGlow,
                        contentColor = ShelemPalette.BidLeaderText,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("hokm_reveal_hand_btn"),
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isPersian) "نمایش دست من" else "Reveal My Hand",
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }
}

@Composable
private fun HokmInfoPill(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}
