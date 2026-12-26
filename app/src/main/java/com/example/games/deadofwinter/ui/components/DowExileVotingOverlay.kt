package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.ui.GuildEdgeToEdgeDialog
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowExileSuspectSummary
import com.example.games.deadofwinter.engine.DowMoraleTargetAlert
import com.example.games.deadofwinter.engine.DowPacingDirector
import com.example.games.deadofwinter.model.DowExileVerdict
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPendingExile
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Weathered-Parchment & Crimson Colony Council Exile Voting Overlay:
 * - Triggers automatically when Colony Morale is targeted/dropped in Betrayal matches,
 *   when a Crossroads exile tribunal fires, or manually from the Colony Hub / Table tab.
 * - Mode 1 (Accusation): Displays the Morale-Targeted alert, ranks suspected colony members,
 *   and lets the group nominate a suspected betrayer to banish.
 * - Mode 2 (Active Ballot): Shows the accused player, accuser, live per-player ballot ledger,
 *   majority & First Player tie-breaker status, 2-Innocent-Exile Morale=0 warning, and
 *   Vote Exile / Vote Stay controls.
 * - Mode 3 (Council Verdict): Displays the tallied outcome immediately after resolution.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowExileVotingOverlay(
    state: DowGameState,
    viewer: DowPlayerState?,
    pendingExile: DowPendingExile?,
    moraleAlert: DowMoraleTargetAlert?,
    verdict: DowExileVerdict?,
    strings: DowStrings,
    onCallExileVote: (targetPlayerId: String, reason: String) -> Unit,
    onCastVote: (voteYes: Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val suspects = remember(state, viewer?.id) { DowColonyFlowEngine.rankExileSuspects(state, viewer?.id) }
    var selectedSuspectId by remember(state.revision, moraleAlert?.suspectedPlayerId, suspects) {
        mutableStateOf(
            moraleAlert?.suspectedPlayerId?.takeIf { id -> suspects.any { it.player.id == id } }
                ?: suspects.firstOrNull()?.player?.id,
        )
    }

    val isMandatoryBallot = pendingExile != null && viewer != null && viewer.id in pendingExile.waitingFor
    val exiledInnocents = state.players.count { it.isExiled && !it.isBetrayer }

    GuildEdgeToEdgeDialog(
        onDismissRequest = { if (!isMandatoryBallot) onDismiss() },
        dismissOnBackPress = !isMandatoryBallot,
        dismissOnClickOutside = !isMandatoryBallot,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 690.dp)
                .testTag("dow_exile_voting_overlay"),
            shape = RoundedCornerShape(22.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(2.2.dp, DeadOfWinterPalette.BiohazardCrimson),
            shadowElevation = 24.dp,
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                ExileParchmentBackdrop(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    // 1. CRIMSON WAX-SEALED COUNCIL TRIBUNAL HEADER
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        DeadOfWinterPalette.BiohazardDark,
                                        DeadOfWinterPalette.ExilePurple,
                                        DeadOfWinterPalette.BiohazardDark,
                                    ),
                                ),
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        GildedCornerOrnamentCanvas(
                            modifier = Modifier.matchParentSize(),
                            color = BurnishedGoldBright.copy(alpha = 0.45f),
                            inset = 4.dp,
                            armLength = 10.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.6f))
                                    .border(1.6.dp, BurnishedGoldBright, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Gavel,
                                    contentDescription = strings.voteToExile,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        verdict != null -> strings.t("COLONY COUNCIL · FINAL VERDICT", "شورای کلنی · حکم نهایی")
                                        pendingExile != null -> strings.t("COLONY COUNCIL · EXILE BALLOT", "شورای کلنی · رأی‌گیری تبعید")
                                        moraleAlert != null -> strings.t("MORALE TARGETED · EMERGENCY COUNCIL", "هدف قرار گرفتن روحیه · شورای اضطراری")
                                        else -> strings.t("COLONY COUNCIL · SUSPECT TRIBUNAL", "شورای کلنی · دادگاه مظنونین")
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                    ),
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = when {
                                        verdict != null -> if (verdict.exiled) {
                                            strings.t("${verdict.targetPlayerName} Banished", "${verdict.targetPlayerName} تبعید شد")
                                        } else {
                                            strings.t("${verdict.targetPlayerName} Acquitted", "${verdict.targetPlayerName} تبرئه شد")
                                        }
                                        pendingExile != null -> strings.t(
                                            "Banish ${state.playerById(pendingExile.targetPlayerId)?.name ?: "Suspect"}?",
                                            "تبعید ${state.playerById(pendingExile.targetPlayerId)?.name ?: "مظنون"}؟",
                                        )
                                        else -> strings.t("Vote to Banish a Suspected Betrayer", "رأی‌گیری برای تبعید خیانتکار احتمالی")
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            if (!isMandatoryBallot) {
                                IconButton(
                                    onClick = onDismiss,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("dow_exile_overlay_close"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = strings.close,
                                        tint = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }
                    }

                    // 2. SCROLLABLE TRIBUNAL BODY
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(15.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when {
                            verdict != null -> {
                                ExileVerdictBody(
                                    verdict = verdict,
                                    state = state,
                                    strings = strings,
                                    onContinue = onDismiss,
                                )
                            }

                            pendingExile != null -> {
                                ActiveExileBallotBody(
                                    state = state,
                                    viewer = viewer,
                                    pendingExile = pendingExile,
                                    exiledInnocents = exiledInnocents,
                                    strings = strings,
                                    onCastVote = { yes ->
                                        haptics.milestoneConfirm()
                                        onCastVote(yes)
                                    },
                                )
                            }

                            else -> {
                                MoraleTargetedAccusationBody(
                                    moraleAlert = moraleAlert,
                                    suspects = suspects,
                                    selectedSuspectId = selectedSuspectId,
                                    exiledInnocents = exiledInnocents,
                                    strings = strings,
                                    onSelectSuspect = { id ->
                                        haptics.cardTap()
                                        selectedSuspectId = id
                                    },
                                    onCallVote = { targetId ->
                                        haptics.milestoneConfirm()
                                        val reason = if (moraleAlert != null) "MORALE_TARGETED" else "SUSPICION"
                                        onCallExileVote(targetId, reason)
                                    },
                                    onStandDown = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ActiveExileBallotBody(
    state: DowGameState,
    viewer: DowPlayerState?,
    pendingExile: DowPendingExile,
    exiledInnocents: Int,
    strings: DowStrings,
    onCastVote: (Boolean) -> Unit,
) {
    val target = state.playerById(pendingExile.targetPlayerId)
    val initiator = state.playerById(pendingExile.initiatorId)
    val firstPlayer = state.firstPlayer()
    val yesCount = pendingExile.votes.values.count { it }
    val noCount = pendingExile.votes.values.count { !it }
    val totalEligible = (pendingExile.votes.size + pendingExile.waitingFor.size).coerceAtLeast(1)
    val yesRatio = (yesCount.toFloat() / totalEligible.toFloat()).coerceIn(0f, 1f)
    val canViewerVote = viewer != null && viewer.id in pendingExile.waitingFor

    val reasonText = when (pendingExile.reason) {
        "MORALE_TARGETED" -> strings.t(
            "Emergency vote triggered after Colony Morale took a hit.",
            "رأی‌گیری اضطراری پس از آسیب دیدن روحیه کلنی آغاز شد.",
        )
        "CROSSROADS_EXILE" -> strings.t(
            "A Crossroads event forced the Colony to hold an immediate Exile ballot.",
            "رویداد چهارراه کلنی را مجبور به رأی‌گیری فوری تبعید کرد.",
        )
        else -> strings.t(
            "${initiator?.name ?: "A survivor"} suspects ${target?.name ?: "this player"} of sabotaging the Colony.",
            "${initiator?.name ?: "یک بازمانده"} به ${target?.name ?: "این بازیکن"} مشکوک شده است.",
        )
    }

    // Accused Suspect Card
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_exile_accused_card"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.85f),
        border = BorderStroke(1.5.dp, DeadOfWinterPalette.BiohazardCrimson),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (target != null) {
                PixelAvatarMedallion(
                    avatarId = target.avatarId,
                    ringColor = DeadOfWinterPalette.standeeColor(target.colorIndex),
                    size = 48.dp,
                    isActive = true,
                    isBot = target.isBot,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = strings.t("ON TRIAL: ${target?.name ?: "Unknown"}", "در دادگاه: ${target?.name ?: "نامشخص"}"),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = DeadOfWinterPalette.BiohazardCrimson,
                )
                Text(
                    text = reasonText,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = DeadOfWinterPalette.WeatheredInk,
                )
                if (target != null) {
                    Text(
                        text = "${strings.survivors}: ${strings.digit(target.livingSurvivors().size)} · ${strings.hand}: ${strings.digit(target.hand.size)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }

    // Live Ballot Tally & Majority Progress Bar
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_exile_tally_bar"),
        shape = RoundedCornerShape(12.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.t(
                        "EXILE: ${strings.digit(yesCount)}  ·  STAY: ${strings.digit(noCount)}",
                        "تبعید: ${strings.digit(yesCount)}  ·  ماندن: ${strings.digit(noCount)}",
                    ),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                    color = DeadOfWinterPalette.WeatheredInk,
                )
                Text(
                    text = strings.t(
                        "${strings.digit(pendingExile.waitingFor.size)} pending",
                        "${strings.digit(pendingExile.waitingFor.size)} در انتظار",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.ExilePurple,
                )
            }
            LinearProgressIndicator(
                progress = { yesRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
                color = DeadOfWinterPalette.BiohazardCrimson,
                trackColor = ImperialJade.copy(alpha = 0.35f),
            )
            if (firstPlayer != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = BurnishedGold,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = strings.t(
                            "Tie-breaker: First Player (${firstPlayer.name}) decides tied ballots.",
                            "تساوی‌شکن: رأی بازیکن اول (${firstPlayer.name}) تعیین‌کننده است.",
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                    )
                }
            }
        }
    }

    val waitingOnHuman = DowPacingDirector.isWaitingOnHumanExileVote(state)
    if (waitingOnHuman) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dow_exile_paused_notice"),
            shape = RoundedCornerShape(10.dp),
            color = DeadOfWinterPalette.ExilePurple.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, DeadOfWinterPalette.ExilePurple.copy(alpha = 0.65f)),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = DeadOfWinterPalette.ExilePurple,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = strings.t(
                        "Game paused — bot votes stay sealed until you cast your ballot.",
                        "بازی متوقف است — رأی ربات‌ها تا زمان ثبت رأی شما محفوظ می‌ماند.",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.WeatheredInk,
                )
            }
        }
    }

    // Per-Player Ballot Ledger
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_exile_ballot_ledger"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val eligibleVoters = state.players.filter { !it.isEliminated && !it.isExiled }
        eligibleVoters.forEach { voter ->
            val vote = pendingExile.votes[voter.id]
            val isSealedBot = vote == null && voter.isBot && waitingOnHuman
            val badgeColor = when {
                vote == true -> DeadOfWinterPalette.BiohazardCrimson
                vote == false -> ImperialJade
                isSealedBot -> DeadOfWinterPalette.ExilePurple
                else -> DeadOfWinterPalette.NoiseAmber
            }
            val icon = when {
                vote == true -> Icons.Default.Cancel
                vote == false -> Icons.Default.CheckCircle
                isSealedBot -> Icons.Default.Lock
                else -> Icons.Default.HourglassEmpty
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = badgeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, badgeColor.copy(alpha = 0.7f)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(icon, contentDescription = null, tint = badgeColor, modifier = Modifier.size(13.dp))
                    Text(
                        text = "${voter.name}: " + when {
                            vote == true -> strings.t("Exile", "تبعید")
                            vote == false -> strings.t("Stay", "ماندن")
                            isSealedBot -> strings.t("Sealed", "محفوظ")
                            else -> strings.t("Voting", "در حال رأی")
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                }
            }
        }
    }

    ExileConsequencesWarningCard(exiledInnocents = exiledInnocents, strings = strings)

    // Cast Ballot Buttons
    if (canViewerVote) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onCastVote(false) },
                border = BorderStroke(1.5.dp, ImperialJade),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dow_exile_vote_no"),
            ) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = ImperialJade, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = strings.t("Vote Stay", "رأی به ماندن"),
                    color = DeadOfWinterPalette.WeatheredInk,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Button(
                onClick = { onCastVote(true) },
                colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("dow_exile_vote_yes"),
            ) {
                Icon(Icons.Default.Gavel, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = strings.t("Vote Exile", "رأی به تبعید"),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    fontWeight = FontWeight.Black,
                )
            }
        }
    } else {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = DeadOfWinterPalette.SnowdriftPaperEdge,
            border = BorderStroke(1.dp, BurnishedGold),
        ) {
            Text(
                text = strings.t(
                    "Your ballot is recorded. Waiting for remaining council members to vote…",
                    "رأی شما ثبت شد. در انتظار رأی سایر اعضای شورا…",
                ),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = DeadOfWinterPalette.WeatheredInk,
                modifier = Modifier.padding(10.dp),
            )
        }
    }
}

@Composable
private fun MoraleTargetedAccusationBody(
    moraleAlert: DowMoraleTargetAlert?,
    suspects: List<DowExileSuspectSummary>,
    selectedSuspectId: String?,
    exiledInnocents: Int,
    strings: DowStrings,
    onSelectSuspect: (String) -> Unit,
    onCallVote: (String) -> Unit,
    onStandDown: () -> Unit,
) {
    // Morale-Targeted Trigger Dispatch
    if (moraleAlert != null) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("dow_exile_morale_trigger_banner"),
            shape = RoundedCornerShape(13.dp),
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.14f),
            border = BorderStroke(1.5.dp, DeadOfWinterPalette.BiohazardCrimson),
        ) {
            Row(
                modifier = Modifier.padding(11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Dangerous,
                    contentDescription = strings.morale,
                    tint = DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.size(24.dp),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.t(
                            "COLONY MORALE DROPPED: ${strings.digit(moraleAlert.previousMorale)} → ${strings.digit(moraleAlert.newMorale)}",
                            "افت روحیه کلنی: ${strings.digit(moraleAlert.previousMorale)} ← ${strings.digit(moraleAlert.newMorale)}",
                        ),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.BiohazardCrimson,
                    )
                    Text(
                        text = moraleAlert.reason,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = DeadOfWinterPalette.WeatheredInk,
                    )
                }
            }
        }
    }

    Text(
        text = strings.t(
            "SELECT A SUSPECTED BETRAYER TO PUT ON TRIAL",
            "بازیکن مظنون به خیانت را برای رأی‌گیری انتخاب کنید",
        ),
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
        ),
        color = DeadOfWinterPalette.WeatheredInkMuted,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_exile_suspect_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        suspects.forEach { suspect ->
            val selected = suspect.player.id == selectedSuspectId
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelectSuspect(suspect.player.id) }
                    .testTag("dow_exile_suspect_${suspect.player.id}"),
                shape = RoundedCornerShape(12.dp),
                color = if (selected) {
                    DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.14f)
                } else {
                    DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.72f)
                },
                border = BorderStroke(
                    width = if (selected) 1.8.dp else 1.dp,
                    color = if (selected) DeadOfWinterPalette.BiohazardCrimson else BurnishedGold.copy(alpha = 0.55f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Default.RadioButtonChecked else Icons.Default.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(20.dp),
                    )
                    PixelAvatarMedallion(
                        avatarId = suspect.player.avatarId,
                        ringColor = DeadOfWinterPalette.standeeColor(suspect.player.colorIndex),
                        size = 38.dp,
                        isActive = selected,
                        isBot = suspect.player.isBot,
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = suspect.player.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.WeatheredInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (suspect.isTopSuspect) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DeadOfWinterPalette.BiohazardCrimson,
                                ) {
                                    Text(
                                        text = strings.t("PRIME SUSPECT", "مظنون اصلی"),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = BurnishedGoldBright,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${strings.survivors}: ${strings.digit(suspect.player.livingSurvivors().size)} · " +
                                "${strings.hand}: ${strings.digit(suspect.player.hand.size)} · " +
                                if (suspect.hasContributedToCrisis) {
                                    strings.t("Aided Crisis", "کمک به بحران")
                                } else {
                                    strings.t("No Crisis Aid", "بدون کمک بحران")
                                },
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                        )
                    }
                }
            }
        }
    }

    ExileConsequencesWarningCard(exiledInnocents = exiledInnocents, strings = strings)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedButton(
            onClick = onStandDown,
            border = BorderStroke(1.3.dp, DeadOfWinterPalette.WeatheredInkMuted),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("dow_exile_stand_down_btn"),
        ) {
            Text(
                text = strings.t("Stand Down", "انصراف"),
                color = DeadOfWinterPalette.WeatheredInk,
                fontWeight = FontWeight.Bold,
            )
        }
        val targetId = selectedSuspectId
        Button(
            onClick = { if (targetId != null) onCallVote(targetId) },
            enabled = targetId != null,
            colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
            modifier = Modifier
                .weight(1.35f)
                .heightIn(min = 48.dp)
                .testTag("dow_exile_call_vote_confirm_btn"),
        ) {
            Icon(Icons.Default.Gavel, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = strings.t("Call Exile Vote", "آغاز رأی‌گیری تبعید"),
                color = DeadOfWinterPalette.SnowdriftPaper,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExileVerdictBody(
    verdict: DowExileVerdict,
    state: DowGameState,
    strings: DowStrings,
    onContinue: () -> Unit,
) {
    val accent = if (verdict.exiled) DeadOfWinterPalette.BiohazardCrimson else ImperialJade
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_exile_verdict_card"),
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.8.dp, accent),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = if (verdict.exiled) {
                    strings.t(
                        "${verdict.targetPlayerName} HAS BEEN EXILED INTO THE SNOW",
                        "${verdict.targetPlayerName} به برف و بوران تبعید شد",
                    )
                } else {
                    strings.t(
                        "VOTE FAILED — ${verdict.targetPlayerName} REMAINS IN THE COLONY",
                        "رأی‌گیری رد شد — ${verdict.targetPlayerName} در کلنی می‌ماند",
                    )
                },
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = accent,
            )
            Text(
                text = strings.t(
                    "Final Tally: ${strings.digit(verdict.yesVotes)} Exile · ${strings.digit(verdict.noVotes)} Stay",
                    "نتیجه نهایی: ${strings.digit(verdict.yesVotes)} تبعید · ${strings.digit(verdict.noVotes)} ماندن",
                ),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = DeadOfWinterPalette.WeatheredInk,
            )
            Text(
                text = if (verdict.exiled) {
                    strings.t(
                        "Their survivors were forced out of the Colony to an outer location and dealt a secret Exiled Objective card.",
                        "بازماندگان او از کلنی به مکان‌های بیرونی رانده شدند و یک کارت هدف محرمانه تبعیدی دریافت کرد.",
                    )
                } else {
                    strings.t(
                        "The Council could not reach a majority. Tension remains high inside the walls.",
                        "شورا به اکثریت نرسید. تنش همچنان در کلنی بالاست.",
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = DeadOfWinterPalette.WeatheredInk,
            )
            if (verdict.exiled) {
                val wasBetrayer = state.playerById(verdict.targetPlayerId)?.isBetrayer == true
                Text(
                    text = if (wasBetrayer) {
                        strings.t(
                            "The exile reveals their secret objective: ${verdict.targetPlayerName} was the Betrayer.",
                            "تبعید هدف پنهان را برملا کرد: ${verdict.targetPlayerName} خیانتکار بود.",
                        )
                    } else {
                        strings.t(
                            "The exile reveals their secret objective: ${verdict.targetPlayerName} was not the Betrayer.",
                            "تبعید هدف پنهان را برملا کرد: ${verdict.targetPlayerName} خیانتکار نبود.",
                        )
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = if (wasBetrayer) DeadOfWinterPalette.BiohazardCrimson else ImperialJade,
                    modifier = Modifier.testTag("dow_exile_verdict_betrayer"),
                )
            }
            if (verdict.moraleCollapsedFromInnocents) {
                Text(
                    text = strings.t(
                        "TRAGEDY: Two innocent survivors have been exiled — Colony Morale dropped to 0!",
                        "فاجعه: دو بی‌گناه تبعید شدند — روحیه کلنی به ۰ سقوط کرد!",
                    ),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                    color = DeadOfWinterPalette.BiohazardCrimson,
                )
            }
        }
    }

    if (verdict.votes.isNotEmpty()) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            verdict.votes.forEach { (voterId, votedYes) ->
                val voterName = state.playerById(voterId)?.name ?: voterId
                val color = if (votedYes) DeadOfWinterPalette.BiohazardCrimson else ImperialJade
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = color.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, color.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = "$voterName: ${if (votedYes) strings.t("Exile", "تبعید") else strings.t("Stay", "ماندن")}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.WeatheredInk,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }

    BrassOrnamentDivider()

    BeveledLacquerCtaButton(
        onClick = onContinue,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("dow_exile_verdict_continue_btn"),
    ) {
        Text(
            text = strings.t("Return to Colony Table", "بازگشت به میز کلنی"),
            color = IvoryCardSurface,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun ExileConsequencesWarningCard(
    exiledInnocents: Int,
    strings: DowStrings,
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = DeadOfWinterPalette.ExilePurple.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, DeadOfWinterPalette.ExilePurple.copy(alpha = 0.75f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = DeadOfWinterPalette.ExilePurple,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = strings.t(
                    "Exiled players are banished to the outskirts with a new Exiled Objective. Warning: Exiling 2 innocent non-betrayers immediately drops Morale to 0! (Innocents exiled: ${strings.digit(exiledInnocents)}/2)",
                    "بازیکن تبعیدی با هدف تبعیدی جدید به حاشیه رانده می‌شود. هشدار: تبعید ۲ بی‌گناه فوراً روحیه را به ۰ می‌رساند! (بی‌گناهان تبعیدی: ${strings.digit(exiledInnocents)}/۲)",
                ),
                style = MaterialTheme.typography.labelSmall,
                color = DeadOfWinterPalette.WeatheredInk,
            )
        }
    }
}

@Composable
private fun ExileParchmentBackdrop(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val lineColor = DeadOfWinterPalette.SnowdriftPaperEdge.copy(alpha = 0.65f)
        val step = 16.dp.toPx()
        var y = step
        while (y < h) {
            drawLine(
                color = lineColor,
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 0.8f,
            )
            y += step
        }
        drawRect(
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.25f),
            topLeft = Offset(7.dp.toPx(), 7.dp.toPx()),
            size = androidx.compose.ui.geometry.Size(
                (w - 14.dp.toPx()).coerceAtLeast(0f),
                (h - 14.dp.toPx()).coerceAtLeast(0f),
            ),
            style = Stroke(width = 1.1.dp.toPx()),
        )
    }
}
