package com.example.games.shelem.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.ShelemPalette
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPenaltyGuide
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRoundSummary
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme

/**
 * Shared edge-to-edge gilded modal card container used across all Shelem overlays.
 * Wrapped in [GuildEdgeToEdgeDialog] so Android 3-button nav bars never clip bottom buttons.
 */
@Composable
private fun ShelemModalDialogFrame(
    title: String,
    subtitle: String? = null,
    icon: ImageVector,
    testTag: String,
    dismissOnBackPress: Boolean = true,
    dismissOnClickOutside: Boolean = true,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = dismissOnBackPress,
        dismissOnClickOutside = dismissOnClickOutside,
        scrimColor = ShelemPalette.OverlayScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.75f)),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp)
                .testTag(testTag),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(BurnishedGold.copy(alpha = 0.16f))
                            .border(1.2.dp, BurnishedGold, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = BurnishedGold,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    if (dismissOnClickOutside) {
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("${testTag}_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                BrassOrnamentDivider()
                content()
            }
        }
    }
}

/**
 * Hand Scoring Breakdown dialog shown at [ShelemPhase.HAND_SCORING].
 */
@Composable
fun ShelemHandSummaryDialog(
    state: ShelemMatchState,
    summary: ShelemRoundSummary,
    deckSkin: ShelemDeckSkin,
    canAdvance: Boolean,
    strings: ShelemStringBundle,
    onDealNextHand: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val declarerName = state.playerAt(summary.declarerSeat)?.name.orEmpty()
    val partnerName = summary.partnerSeat?.let { state.playerAt(it)?.name }
    val outcomeBadge = when {
        summary.slam && summary.contractMade -> if (strings.isPersian) "شلم کبیر موفق!" else "GRAND SHELEM MADE!"
        summary.contractMade -> if (strings.isPersian) "تعهد با موفقیت تکمیل شد" else "Contract Fulfilled"
        summary.doubleNegative -> if (strings.isPersian) "منفی دوبرابر!" else "DOUBLE NEGATIVE!"
        else -> if (strings.isPersian) "تعهد شکست خورد" else "Contract Set"
    }
    val outcomeColor = if (summary.contractMade) ImperialJade else LacquerRed

    ShelemModalDialogFrame(
        title = if (strings.isPersian) "امتیاز دست ${strings.digits(summary.roundNumber)}" else "Hand ${summary.roundNumber} Summary",
        subtitle = if (partnerName != null && !summary.solo) {
            if (strings.isPersian) "حاکم: $declarerName و $partnerName · تعهد ${strings.digits(summary.bid)}"
            else "Declarer: $declarerName & $partnerName · Bid ${summary.bid}"
        } else {
            if (strings.isPersian) "حاکم: $declarerName · تعهد ${strings.digits(summary.bid)}"
            else "Declarer: $declarerName · Bid ${summary.bid}"
        },
        icon = Icons.Default.Scoreboard,
        testTag = "shelem_hand_summary_dialog",
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        onDismiss = {},
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = outcomeColor.copy(alpha = 0.14f),
                border = BorderStroke(1.2.dp, outcomeColor),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = outcomeBadge,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = outcomeColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 12.dp),
                )
            }

            // Optional Freezing Rule notice when defending points were zeroed
            if (summary.frozenBlockedTeam != null || summary.frozenBlockedSeats.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ShelemPalette.FrozenIceBg,
                    border = BorderStroke(1.1.dp, ShelemPalette.FrozenIceBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shelem_summary_freeze_banner"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = null,
                            tint = ShelemPalette.FrozenIceAccent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "قانون فریز فعال شد: امتیاز دفاعی بازیکنان یخ‌زده (سقف − ۲۰۰) محاسبه نشد — برای امتیازگیری باید حاکم یا شریک حاکم شوید."
                            } else {
                                "Freezing Rule applied: defending points for frozen players (Goal − 200) did not count — only the declaring side scores."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FrozenIceAccent,
                        )
                    }
                }
            }

            // Declaring vs Defending side breakdown
            val decTeam = summary.declaringTeam.coerceIn(0, 1)
            val defTeam = 1 - decTeam
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShelemSideBreakdownCard(
                    title = if (strings.isPersian) "تیم حاکم" else "Declaring",
                    earned = summary.teamEarnedPoints.getOrElse(decTeam) { 0 },
                    cardPts = summary.teamCardPoints.getOrElse(decTeam) { 0 },
                    tricks = summary.teamTrickCounts.getOrElse(decTeam) { 0 },
                    delta = summary.teamScoreDelta.getOrElse(decTeam) { 0 },
                    strings = strings,
                    modifier = Modifier.weight(1f),
                )
                ShelemSideBreakdownCard(
                    title = if (strings.isPersian) "مدافعان" else "Defenders",
                    earned = summary.teamEarnedPoints.getOrElse(defTeam) { 0 },
                    cardPts = summary.teamCardPoints.getOrElse(defTeam) { 0 },
                    tricks = summary.teamTrickCounts.getOrElse(defTeam) { 0 },
                    delta = summary.teamScoreDelta.getOrElse(defTeam) { 0 },
                    strings = strings,
                    modifier = Modifier.weight(1f),
                )
            }

            // Original dealt widow — hidden during bidding/play, revealed only here.
            if (state.dealtWidow.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shelem_summary_dealt_widow"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (strings.isPersian) {
                            "زمین اصلی پخش‌شده (+${strings.digits(state.dealtWidow.sumOf { it.points })} امتیاز کارت)"
                        } else {
                            "Original Dealt Widow (+${state.dealtWidow.sumOf { it.points }} card pts)"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = ShelemPalette.FiligreeGoldBright,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.dealtWidow.forEach { card ->
                            ShelemPlayingCard(
                                card = card,
                                deckSkin = deckSkin,
                                isPersian = strings.isPersian,
                                width = 48.dp,
                                height = 70.dp,
                                compact = true,
                            )
                        }
                    }
                }
            }

            // Revealed buried widow cards
            if (state.discard.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shelem_summary_buried_widow"),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (strings.isPersian) {
                            "کارت‌های دفن‌شده زمین (+${strings.digits(state.discard.sumOf { it.points })} امتیاز کارت)"
                        } else {
                            "Revealed Buried Widow (+${state.discard.sumOf { it.points }} card pts)"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.discard.forEach { card ->
                            ShelemPlayingCard(
                                card = card,
                                deckSkin = deckSkin,
                                isPersian = strings.isPersian,
                                width = 48.dp,
                                height = 70.dp,
                                compact = true,
                            )
                        }
                    }
                }
            }

            // Individual standings for 3P / 5P or team totals for 4P
            if (state.usesIndividualScores()) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    state.players.sortedByDescending { state.seatScore(it.seat) }.forEach { player ->
                        val delta = summary.seatScoreDeltas.getOrElse(player.seat) { 0 }
                        val total = summary.cumulativeSeatScores.getOrElse(player.seat) { state.seatScore(player.seat) }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = player.avatarId,
                                ringColor = ShelemPalette.seatAccent(player.seat),
                                size = 28.dp,
                            )
                            Text(
                                text = player.name,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (player.seat in summary.frozenBlockedSeats || state.isSeatFrozen(player.seat)) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ShelemPalette.FrozenIceBg,
                                    border = BorderStroke(1.dp, ShelemPalette.FrozenIceBorder),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AcUnit,
                                            contentDescription = null,
                                            tint = ShelemPalette.FrozenIceAccent,
                                            modifier = Modifier.size(11.dp),
                                        )
                                        Text(
                                            text = if (strings.isPersian) "فریز" else "Frozen",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                            color = ShelemPalette.FrozenIceAccent,
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${if (delta >= 0) "+" else ""}${strings.digits(delta)}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (delta >= 0) ImperialJade else LacquerRed,
                            )
                            Text(
                                text = strings.digits(total),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }

        if (canAdvance) {
            BeveledLacquerCtaButton(
                onClick = {
                    haptics.milestoneConfirm()
                    onDealNextHand()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("shelem_next_hand_btn"),
            ) {
                Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                Text(
                    text = if (strings.isPersian) "پخش دست بعدی" else "Deal Next Hand",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                )
            }
        } else {
            Text(
                text = if (strings.isPersian) "در انتظار میزبان برای پخش دست بعدی…" else "Waiting for host to deal next hand…",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ShelemSideBreakdownCard(
    title: String,
    earned: Int,
    cardPts: Int,
    tricks: Int,
    delta: Int,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
            )
            Text(
                text = if (strings.isPersian) "${strings.digits(earned)} امتیاز" else "$earned pts",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
            )
            Text(
                text = if (strings.isPersian) {
                    "کارت ${strings.digits(cardPts)} · ${strings.digits(tricks)} دست"
                } else {
                    "Cards $cardPts · $tricks tricks"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${if (delta >= 0) "+" else ""}${strings.digits(delta)}",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                color = if (delta >= 0) ImperialJade else LacquerRed,
            )
        }
    }
}

/**
 * Match Victory Summary dialog at [ShelemPhase.MATCH_OVER].
 */
@Composable
fun ShelemMatchOverDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onPlayAgain: (() -> Unit)?,
    onReturnToHall: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val winnerTitle = if (state.usesIndividualScores()) {
        val winner = state.winnerSeat?.let { state.playerAt(it) }
        if (strings.isPersian) "قهرمان میز: ${winner?.name.orEmpty()}" else "Champion: ${winner?.name.orEmpty()}"
    } else {
        val team = state.winnerTeam ?: 0
        val names = state.players.filter { it.teamId == team }.joinToString(" & ") { it.name }
        if (strings.isPersian) "تیم برنده: $names" else "Winning Team: $names"
    }

    ShelemModalDialogFrame(
        title = if (strings.isPersian) "پایان مسابقه شلم" else "Shelem Match Complete",
        subtitle = winnerTitle,
        icon = Icons.Default.EmojiEvents,
        testTag = "shelem_match_over_dialog",
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        onDismiss = {},
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.lastRoundSummary?.endedByScoreSpread == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BurnishedGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shelem_score_spread_victory_badge"),
                ) {
                    Text(
                        text = if (strings.isPersian) {
                            "پیروزی زودهنگام با اختلاف امتیاز: فاصله نفر/تیم اول تا آخر از هدف (${strings.digits(state.rules.targetScore)}) عبور کرد!"
                        } else {
                            "Score-Spread Early Victory: Top minus bottom score passed the Goal (${state.rules.targetScore})!"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = BurnishedGold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }
            if (state.usesIndividualScores()) {
                state.players.sortedByDescending { state.seatScore(it.seat) }.forEachIndexed { idx, player ->
                    val score = state.seatScore(player.seat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (idx == 0) BurnishedGold.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "#${strings.digits(idx + 1)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = if (idx == 0) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        PixelAvatarMedallion(
                            avatarId = player.avatarId,
                            ringColor = if (idx == 0) BurnishedGold else ShelemPalette.seatAccent(player.seat),
                            size = 34.dp,
                            isActive = idx == 0,
                        )
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = strings.digits(score),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = if (idx == 0) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            } else {
                listOf(0, 1).forEach { teamId ->
                    val members = state.players.filter { it.teamId == teamId }
                    val score = state.teamScore(teamId)
                    val isWinner = state.winnerTeam == teamId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isWinner) BurnishedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(if (isWinner) 1.5.dp else 1.dp, if (isWinner) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = members.joinToString(" & ") { it.name },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                )
                                Text(
                                    text = if (isWinner) (if (strings.isPersian) "قهرمان میز" else "Champions")
                                    else (if (strings.isPersian) "نایب‌قهرمان" else "Runners-up"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isWinner) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = strings.digits(score),
                                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                                color = if (isWinner) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(4.dp))

            if (onPlayAgain != null) {
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        onPlayAgain()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("shelem_play_again_btn"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, tint = IvoryCardSurface)
                    Text(
                        text = if (strings.isPersian) "شروع مسابقه جدید" else "Play Again",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }

            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onReturnToHall()
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, BurnishedGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("shelem_return_hall_btn"),
            ) {
                Text(
                    text = if (strings.isPersian) "بازگشت به تالار" else "Return to GuildHall",
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

enum class ShelemScoreboardTab {
    STANDINGS,
    LAST_HAND,
    PAST_ROUNDS,
}

/**
 * Scoreboard, Live Double-Negative Penalty Guide & Complete Past Rounds History dialog.
 */
@Composable
fun ShelemScoreboardDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
    initialTab: ShelemScoreboardTab = ShelemScoreboardTab.STANDINGS,
    deckSkin: ShelemDeckSkin = ShelemCosmetics.defaultDeckSkin,
) {
    val guide = ShelemPenaltyGuide.derive(state)
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val rounds = state.roundHistory

    ShelemModalDialogFrame(
        title = when (activeTab) {
            ShelemScoreboardTab.PAST_ROUNDS ->
                if (strings.isPersian) "تاریخچه دورهای گذشته" else "Past Rounds Log"
            ShelemScoreboardTab.LAST_HAND ->
                if (strings.isPersian) "دست آخر" else "Last Hand"
            ShelemScoreboardTab.STANDINGS -> strings.scoreboard
        },
        subtitle = if (strings.isPersian) state.rules.tableSummaryFa() else state.rules.tableSummaryEn(),
        icon = if (activeTab == ShelemScoreboardTab.PAST_ROUNDS) Icons.Default.History else Icons.Default.Scoreboard,
        testTag = "shelem_scoreboard_dialog",
        onDismiss = onDismiss,
    ) {
        // Segmented Switch: Standings | Past Rounds (N)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val standingsSelected = activeTab == ShelemScoreboardTab.STANDINGS
            Surface(
                onClick = { activeTab = ShelemScoreboardTab.STANDINGS },
                shape = RoundedCornerShape(10.dp),
                color = if (standingsSelected) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = if (standingsSelected) 1.4.dp else 1.dp,
                    color = if (standingsSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("shelem_scoreboard_tab_standings"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Text(
                        text = if (strings.isPersian) "جدول امتیاز" else "Standings",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = if (standingsSelected) ShelemPalette.EmeraldFeltShadow else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }

            val lastSelected = activeTab == ShelemScoreboardTab.LAST_HAND
            Surface(
                onClick = { activeTab = ShelemScoreboardTab.LAST_HAND },
                shape = RoundedCornerShape(10.dp),
                color = if (lastSelected) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = if (lastSelected) 1.4.dp else 1.dp,
                    color = if (lastSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("shelem_scoreboard_tab_last"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
                    Text(
                        text = if (strings.isPersian) "دست آخر" else "Last hand",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = if (lastSelected) ShelemPalette.EmeraldFeltShadow else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }

            val roundsSelected = activeTab == ShelemScoreboardTab.PAST_ROUNDS
            Surface(
                onClick = { activeTab = ShelemScoreboardTab.PAST_ROUNDS },
                shape = RoundedCornerShape(10.dp),
                color = if (roundsSelected) BurnishedGold else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(
                    width = if (roundsSelected) 1.4.dp else 1.dp,
                    color = if (roundsSelected) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                ),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 42.dp)
                    .testTag("shelem_scoreboard_tab_rounds"),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                    Text(
                        text = if (strings.isPersian) {
                            "دورهای گذشته (${strings.digits(rounds.size)})"
                        } else {
                            "Past Rounds (${rounds.size})"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                        color = if (roundsSelected) ShelemPalette.EmeraldFeltShadow else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 400.dp)
                // A fresh scroll position per tab: switching from a scrolled Standings list
                // must never leave the Last-hand recap scrolled out of view.
                .verticalScroll(remember(activeTab) { androidx.compose.foundation.ScrollState(0) }),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (activeTab == ShelemScoreboardTab.PAST_ROUNDS) {
                ShelemPastRoundsLedgerContent(
                    state = state,
                    rounds = rounds,
                    strings = strings,
                )
            } else if (activeTab == ShelemScoreboardTab.LAST_HAND) {
                ShelemLastHandContent(
                    state = state,
                    summary = state.lastRoundSummary ?: rounds.lastOrNull(),
                    strings = strings,
                    deckSkin = deckSkin,
                )
            } else {
            if (state.usesIndividualScores()) {
                state.players.sortedByDescending { state.seatScore(it.seat) }.forEach { player ->
                    val seatFrozen = state.isSeatFrozen(player.seat)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (seatFrozen) ShelemPalette.FrozenIceBg.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = player.avatarId,
                            ringColor = if (seatFrozen) ShelemPalette.FrozenIceAccent else ShelemPalette.seatAccent(player.seat),
                            size = 32.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(player.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                                if (seatFrozen) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ShelemPalette.FrozenIceBg,
                                        border = BorderStroke(1.dp, ShelemPalette.FrozenIceBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AcUnit,
                                                contentDescription = null,
                                                tint = ShelemPalette.FrozenIceAccent,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = if (strings.isPersian) "فریز" else "Frozen",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                color = ShelemPalette.FrozenIceAccent,
                                            )
                                        }
                                    }
                                }
                            }
                            if (state.declarerSeat == player.seat) {
                                Text(
                                    text = if (strings.isPersian) "حاکم دست فعلی" else "Current Declarer",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGold,
                                )
                            }
                        }
                        Text(
                            text = "${strings.digits(state.seatScore(player.seat))} / ${strings.digits(state.rules.targetScore)}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                        )
                    }
                }
            } else {
                listOf(0, 1).forEach { teamId ->
                    val members = state.players.filter { it.teamId == teamId }.joinToString(" & ") { it.name }
                    val teamFrozen = state.isTeamFrozen(teamId)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (teamFrozen) ShelemPalette.FrozenIceBg.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = if (teamFrozen) BorderStroke(1.dp, ShelemPalette.FrozenIceBorder) else null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = if (strings.isPersian) "تیم ${strings.digits(teamId + 1)}" else "Team ${teamId + 1}",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = BurnishedGold,
                                    )
                                    if (teamFrozen) {
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = ShelemPalette.FrozenIceBg,
                                            border = BorderStroke(1.dp, ShelemPalette.FrozenIceBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.AcUnit,
                                                    contentDescription = null,
                                                    tint = ShelemPalette.FrozenIceAccent,
                                                    modifier = Modifier.size(11.dp),
                                                )
                                                Text(
                                                    text = if (strings.isPersian) "فریز" else "Frozen",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                                    color = ShelemPalette.FrozenIceAccent,
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(members, style = MaterialTheme.typography.bodySmall)
                            }
                            Text(
                                text = "${strings.digits(state.teamScore(teamId))} / ${strings.digits(state.rules.targetScore)}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            )
                        }
                    }
                }
            }

            // Penalty ladder summary
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = if (strings.isPersian) "راهنمای جریمه دست فعلی" else "Current Hand Penalty Guide",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGold,
                    )
                    if (!guide.hasPenalty) {
                        Text(
                            text = if (strings.isPersian) "پس از ثبت اولین پیشنهاد، سقف جریمه نمایش داده می‌شود." else "Penalty zones activate once the opening bid is placed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = if (strings.isPersian) {
                                "شکست ساده: -${strings.digits(guide.simplePenalty)} · منفی دوبرابر: ${if (guide.doubleEnabled) "-${strings.digits(guide.doublePenalty)}" else "غیرفعال"}"
                            } else {
                                "Simple set: -${guide.simplePenalty} · Double-Negative: ${if (guide.doubleEnabled) "-${guide.doublePenalty}" else "Exempt"}"
                            },
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        )
                        guide.threshold?.let { limit ->
                            Text(
                                text = if (strings.isPersian) {
                                    "آستانه منفی دوبرابر: کسب ${strings.digits(limit)}+ امتیاز (بیش از نصف کل ${strings.digits(state.rules.totalPoints)}) توسط مدافعان"
                                } else {
                                    "Double-Penalty trigger: defenders earn $limit+ pts (> half of ${state.rules.totalPoints} total)"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (state.rules.freezeRuleEnabled) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.AcUnit,
                                contentDescription = null,
                                tint = ShelemPalette.FrozenIceAccent,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = if (strings.isPersian) {
                                    "قانون فریز فعال: از ${strings.digits(state.rules.freezeThreshold)} امتیاز به بالا (سقف − ۲۰۰) امتیاز دفاعی محاسبه نمی‌شود."
                                } else {
                                    "Freezing Rule ON: at ${state.rules.freezeThreshold}+ pts (Goal − 200), defending points do not count."
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ShelemPalette.FrozenIceAccent,
                            )
                        }
                    }
                    if (state.rules.scoreSpreadWinEnabled) {
                        Text(
                            text = if (strings.isPersian) {
                                "پایان زودهنگام با اختلاف امتیاز فعال: اگر اختلاف نفر/تیم اول با آخر از ${strings.digits(state.rules.targetScore)} بگذرد، صدرنشین فوراً برنده است."
                            } else {
                                "Score-Spread Early Win ON: if top minus bottom exceeds ${state.rules.targetScore}, the leader wins immediately."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BurnishedGold,
                        )
                    }
                }
            }
            }
        }
    }
}

/**
 * Complete round-by-round history ledger showing each finished round's full state:
 * declarer, partner/solo, Hokm suit, bid, points & tricks collected, contract/penalty/freeze flags,
 * round score deltas, and cumulative standings after that round (strictly round-level, not turns).
 */
@Composable
private fun ShelemPastRoundsLedgerContent(
    state: ShelemMatchState,
    rounds: List<ShelemRoundSummary>,
    strings: ShelemStringBundle,
) {
    if (rounds.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("shelem_past_rounds_empty"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    text = if (strings.isPersian) "هنوز دوری به پایان نرسیده است" else "No completed rounds yet",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) {
                        "پس از پایان هر دست، وضعیت کامل آن دور (حاکم، حکم، تعهد، امتیازات و جمع کل) اینجا ثبت می‌شود."
                    } else {
                        "After each hand finishes, its complete round summary (declarer, Hokm, bid, points, penalties, and running scores) is recorded here."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
        return
    }

    val individual = state.usesIndividualScores()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shelem_past_rounds_list"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        rounds.asReversed().forEach { summary ->
            val declarerName = state.playerAt(summary.declarerSeat)?.name
                ?: if (strings.isPersian) "صندلی ${strings.digits(summary.declarerSeat + 1)}" else "Seat ${summary.declarerSeat + 1}"
            val partnerName = summary.partnerSeat?.let { state.playerAt(it)?.name }
            val declaringTeam = summary.declaringTeam
            val defendingTeam = 1 - declaringTeam
            val declEarned = summary.teamEarnedPoints.getOrElse(declaringTeam) { 0 }
            val defEarned = summary.teamEarnedPoints.getOrElse(defendingTeam) { 0 }
            val declTricks = summary.teamTrickCounts.getOrElse(declaringTeam) { 0 }
            val defTricks = summary.teamTrickCounts.getOrElse(defendingTeam) { 0 }

            val outcomeAccent = when {
                summary.doubleNegative -> LacquerRed
                !summary.contractMade -> ShelemPalette.DoubleNegWarn
                summary.slam -> BurnishedGoldBright
                else -> ImperialJade
            }
            val outcomeLabel = when {
                summary.doubleNegative -> if (strings.isPersian) "منفی دوبرابر ×۲" else "Double Penalty ×2"
                !summary.contractMade -> if (strings.isPersian) "تعهد شکست" else "Contract Broken"
                summary.slam -> if (strings.isPersian) "شلم موفق ★" else "Shelem Slam ★"
                else -> if (strings.isPersian) "تعهد برآورده شد" else "Contract Made"
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
                border = BorderStroke(1.2.dp, outcomeAccent.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shelem_past_round_card_${summary.roundNumber}"),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Row 1: Round # + Hokm + Bid + Outcome Pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = if (strings.isPersian) {
                                    "دور ${strings.digits(summary.roundNumber)}"
                                } else {
                                    "Round ${summary.roundNumber}"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                color = BurnishedGold,
                            )
                            summary.trumpSuit?.let { trump ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.5f)),
                                ) {
                                    Text(
                                        text = "${trump.symbol} ${if (strings.isPersian) trump.nameFa else trump.nameEn}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = if (trump.isRed) ShelemPalette.SuitCrimsonBright else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (strings.isPersian) {
                                    "تعهد ${strings.digits(summary.bid)}"
                                } else {
                                    "Bid ${summary.bid}"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = outcomeAccent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, outcomeAccent),
                        ) {
                            Text(
                                text = outcomeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 10.sp),
                                color = outcomeAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Row 2: Declarer + Partner/Solo + Special rule tags
                    val roleLine = buildString {
                        append(if (strings.isPersian) "حاکم: $declarerName" else "Declarer: $declarerName")
                        when {
                            summary.solo -> append(if (strings.isPersian) " · تک‌نفره" else " · Solo")
                            partnerName != null -> append(if (strings.isPersian) " · شریک: $partnerName" else " · Partner: $partnerName")
                        }
                        if (summary.frozenBlockedSeats.isNotEmpty() || summary.frozenBlockedTeam != null) {
                            append(if (strings.isPersian) " · ❄ فریز" else " · ❄ Frozen Blocked")
                        }
                        if (summary.endedByScoreSpread) {
                            append(if (strings.isPersian) " · اختلاف > هدف" else " · Spread Victory")
                        }
                    }
                    Text(
                        text = roleLine,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    // Row 3: Table Points & Tricks Collected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.6f))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = if (strings.isPersian) {
                                "حاکم: ${strings.digits(declEarned)} (${strings.digits(declTricks)} دست)"
                            } else {
                                "Declaring: $declEarned pts ($declTricks tricks)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = BurnishedGold,
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "مدافع: ${strings.digits(defEarned)} (${strings.digits(defTricks)} دست)"
                            } else {
                                "Defending: $defEarned pts ($defTricks tricks)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ImperialJade,
                        )
                    }

                    // Row 4: Complete Round Score Deltas & Cumulative Standings After Round
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (individual && summary.cumulativeSeatScores.isNotEmpty()) {
                            state.players.forEach { player ->
                                val delta = summary.seatScoreDeltas.getOrElse(player.seat) { 0 }
                                val total = summary.cumulativeSeatScores.getOrElse(player.seat) { 0 }
                                val sign = if (delta > 0) "+" else ""
                                val wasFrozen = player.seat in summary.frozenBlockedSeats
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = player.name + if (wasFrozen) (if (strings.isPersian) " ❄" else " (Frozen)") else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = if (strings.isPersian) {
                                            "$sign${strings.digits(delta)}  →  ${strings.digits(total)}"
                                        } else {
                                            "$sign$delta  →  $total"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = when {
                                            delta < 0 -> LacquerRed
                                            delta > 0 -> ImperialJade
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        } else {
                            listOf(0, 1).forEach { teamId ->
                                val members = state.players.filter { it.teamId == teamId }.joinToString(" & ") { it.name }
                                val delta = summary.teamScoreDelta.getOrElse(teamId) { 0 }
                                val total = summary.cumulativeScores.getOrElse(teamId) { 0 }
                                val sign = if (delta > 0) "+" else ""
                                val wasFrozen = summary.frozenBlockedTeam == teamId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = (if (strings.isPersian) "تیم ${strings.digits(teamId + 1)}" else "Team ${teamId + 1}") +
                                            " ($members)" +
                                            if (wasFrozen) " ❄" else "",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = if (strings.isPersian) {
                                            "$sign${strings.digits(delta)}  →  ${strings.digits(total)}"
                                        } else {
                                            "$sign$delta  →  $total"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                        color = when {
                                            delta < 0 -> LacquerRed
                                            delta > 0 -> ImperialJade
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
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
}

/**
 * Last Trick Peek dialog.
 */
@Composable
fun ShelemLastTrickDialog(
    state: ShelemMatchState,
    lastTrick: ShelemTrick,
    deckSkin: ShelemDeckSkin,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
) {
    val winnerName = state.playerAt(lastTrick.winnerSeat)?.name.orEmpty()
    ShelemModalDialogFrame(
        title = if (strings.isPersian) "دست قبلی (#${strings.digits(lastTrick.index + 1)})" else "Last Trick (#${lastTrick.index + 1})",
        subtitle = if (strings.isPersian) "برنده: $winnerName · +${strings.digits(lastTrick.points)} امتیاز" else "Won by $winnerName · +${lastTrick.points} pts",
        icon = Icons.Default.History,
        testTag = "shelem_last_trick_dialog",
        onDismiss = onDismiss,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            lastTrick.plays.forEach { play ->
                val isWinner = play.seat == lastTrick.winnerSeat
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ShelemPlayingCard(
                        card = play.card,
                        deckSkin = deckSkin,
                        isPersian = strings.isPersian,
                        width = 62.dp,
                        height = 90.dp,
                        isHighlighted = isWinner,
                    )
                    Text(
                        text = state.playerAt(play.seat)?.name.orEmpty().take(12),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (isWinner) FontWeight.Black else FontWeight.Medium,
                        ),
                        color = if (isWinner) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/**
 * In-match Table Felt & Card Finish Studio dialog.
 */
@Composable
fun ShelemLookStudioDialog(
    selectedTheme: ShelemTableTheme,
    selectedDeck: ShelemDeckSkin,
    strings: ShelemStringBundle,
    onSelectTheme: (ShelemTableTheme) -> Unit,
    onSelectDeck: (ShelemDeckSkin) -> Unit,
    onDismiss: () -> Unit,
    canEditTableFelt: Boolean = true,
) {
    val haptics = rememberBoardHaptics()
    ShelemModalDialogFrame(
        title = if (strings.isPersian) "ظاهر میز و کارت‌ها" else "Table & Deck Studio",
        subtitle = if (strings.isPersian) "رنگ ماهوت میز (میزبان) و سبک کارت‌های خود را تنظیم کنید." else "Customize host-synced table felt and personal card stock.",
        icon = Icons.Default.Palette,
        testTag = "shelem_look_studio_dialog",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live miniature preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(selectedTheme.feltMid)
                    .border(1.5.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShelemCardBack(deckSkin = selectedDeck, width = 52.dp, height = 74.dp)
                    ShelemPlayingCard(
                        card = ShelemCard.standard(ShelemSuit.HEARTS, ShelemRank.ACE),
                        deckSkin = selectedDeck,
                        isPersian = strings.isPersian,
                        width = 56.dp,
                        height = 80.dp,
                        compact = true,
                    )
                    ShelemPlayingCard(
                        card = ShelemCard.JOKER_RED,
                        deckSkin = selectedDeck,
                        isPersian = strings.isPersian,
                        width = 56.dp,
                        height = 80.dp,
                        compact = true,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (strings.isPersian) "رنگ ماهوت میز (هماهنگ برای همه)" else "Table Felt Color (Host-Synced)",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = BurnishedGold,
                )
                if (!canEditTableFelt) {
                    Text(
                        text = if (strings.isPersian) "توسط میزبان انتخاب شده است." else "Controlled by the match host for all seats.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            ShelemTableTheme.entries.forEach { theme ->
                val chosen = theme == selectedTheme
                Surface(
                    onClick = {
                        if (canEditTableFelt) {
                            haptics.cardTap()
                            onSelectTheme(theme)
                        }
                    },
                    enabled = canEditTableFelt,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (chosen) 0.85f else 0.45f),
                    border = BorderStroke(if (chosen) 1.6.dp else 1.dp, if (chosen) BurnishedGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("shelem_studio_felt_${theme.storageKey}"),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(theme.feltLight)
                                .border(1.2.dp, ShelemPalette.FiligreeGold, CircleShape),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(theme.title(strings.isPersian), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text(theme.blurb(strings.isPersian), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = BurnishedGold)
                    }
                }
            }

            Text(
                text = if (strings.isPersian) "سبک کارت‌ها" else "Card Stock",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
            )
            ShelemDeckSkin.entries.forEach { skin ->
                val chosen = skin == selectedDeck
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onSelectDeck(skin)
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (chosen) 0.85f else 0.45f),
                    border = BorderStroke(if (chosen) 1.6.dp else 1.dp, if (chosen) BurnishedGold else MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(skin.faceTop)
                                .border(1.2.dp, skin.faceBorder, RoundedCornerShape(6.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(skin.title(strings.isPersian), style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                            Text(skin.blurb(strings.isPersian), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (chosen) Icon(Icons.Default.Check, contentDescription = null, tint = BurnishedGold)
                    }
                }
            }
        }
    }
}

/**
 * Bilingual Shelem Rules Codex Dialog (accessible from Launcher, Lobbies, and In-Game Menu).
 */
@Composable
fun ShelemRulesCodexDialog(
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
) {
    ShelemModalDialogFrame(
        title = if (strings.isPersian) "قوانین رسمی شلم (۳ تا ۵ نفر)" else "Shelem Rules Codex (3–5P)",
        subtitle = strings.subtitle,
        icon = Icons.AutoMirrored.Filled.MenuBook,
        testTag = "shelem_rules_codex_dialog",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 440.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ShelemRuleSection(
                title = if (strings.isPersian) "۱. ارزش کارت‌ها و دست‌ها" else "1. Card & Trick Points",
                body = if (strings.isPersian) {
                    "• تک (A) = ۱۰ امتیاز، ده (10) = ۱۰ امتیاز، پنج (5) = ۵ امتیاز.\n" +
                        "• هر دست برنده = ۵ امتیاز.\n" +
                        "• جوکر سیاه = ۱۵ امتیاز، جوکر قرمز = ۲۰ امتیاز، بارکد ۵نفره = ۲۵ امتیاز.\n" +
                        "• ترتیب قدرت ویژه: بارکد > جوکر قرمز > جوکر سیاه > حکم معمولی."
                } else {
                    "• Ace = 10 pts, Ten = 10 pts, Five = 5 pts.\n" +
                        "• Every trick won = 5 pts.\n" +
                        "• Black Joker = 15 pts, Red Joker = 20 pts, 5P Barcode = 25 pts.\n" +
                        "• Special Trump Hierarchy: Barcode > Red Joker > Black Joker > Normal Trumps."
                },
            )
            ShelemRuleSection(
                title = if (strings.isPersian) "۲. قواعد ۳، ۴ و ۵ نفره" else "2. 3-, 4- & 5-Player Tables",
                body = if (strings.isPersian) {
                    "• ۳ نفره (حاکم چرخشی ۱ در برابر ۲): با جوکر ۱۶ کارت + ۶ زمین = ۲۱۵ امتیاز (زمین دست اضافه حساب نمی‌شود). کلاسیک ۱۵ + ۷ = ۱۷۵ امتیاز.\n" +
                        "• ۴ نفره (تیم‌های روبه‌رو): ۱۲ کارت + ۴ زمین کلاسیک (۱۶۵ امتیاز) یا ۶ زمین با جوکر (۲۰۰ امتیاز).\n" +
                        "• ۵ نفره (شریک انتخابی یا تنها): همیشه با دسته کامل ۵۵ کارتی — هر دو جوکر و بارکد ۲۵ امتیازی — ۱۰ کارت برای هر نفر + ۵ کارت زمین (۲۱۵ امتیاز). حاکم می‌تواند شریک دعوت کند یا تنها (معاف از منفی دوبرابر) بازی کند."
                } else {
                    "• 3-Player (Rotating 1-vs-2): Jokers deal 16 each + 6 widow = 215 pts (buried widow has no phantom trick). Classic deals 15 + 7 = 175 pts.\n" +
                        "• 4-Player (Fixed Cross-Table Teams): 12 each + 4 Classic widow (165 pts) or 6 Joker widow (200 pts). Buried widow counts as 1 trick.\n" +
                        "• 5-Player (Partner Call or Solo): Always uses the full 55-card deck — both jokers and the 25-pt Barcode — so 10 each + a 5-card widow (215 pts). Declarer may invite a partner or go Solo (exempt from double-negative)."
                },
            )
            ShelemRuleSection(
                title = if (strings.isPersian) "۳. حکم، شلم و منفی دوبرابر" else "3. Hokm, Slam & Double Penalty",
                body = if (strings.isPersian) {
                    "• پس از دفن زمین، حاکم اول بازی می‌کند و اولین کارت خال، حکم را مشخص می‌کند. جوکر و بارکد نمی‌توانند شروع کنند.\n" +
                        "• فقط در تک‌نفره ۵نفره حکم پیش از دست اول اعلام می‌شود و کارت اول باید از همان خال باشد.\n" +
                        "• موفقیت در قرارداد شلم امتیاز دوبرابر می‌دهد.\n" +
                        "• اگر حاکم تعهد را نگیرد، مبلغ تعهد منفی می‌شود؛ و در صورت فعال بودن منفی دوبرابر، اگر مدافعان بیش از نصف کل امتیاز میز را بگیرند (مثلاً ۱۰۵ از ۲۰۰ در ۴نفره جوکر)، جریمه حاکم ۲ برابر می‌شود (به‌جز تک‌نفره ۵ نفره)."
                } else {
                    "• After burying the widow, the declarer leads first and that first suit card names Hokm. Jokers and Barcode cannot open this lead.\n" +
                        "• Only the five-player solo table declares Hokm up front; its opening lead must be that suit.\n" +
                        "• Making a Shelem Slam contract awards double points.\n" +
                        "• Failing a contract deducts the bid; when Double Penalty is enabled and defenders earn strictly more than half of all table points (e.g., 105+ out of 200 in 4P Jokers), the declarer's penalty doubles (exempt in 5P Solo)."
                },
            )
            ShelemRuleSection(
                title = if (strings.isPersian) "۴. قانون فریز و پایان زودهنگام (اختیاری)" else "4. Freezing & Score-Spread Rules (Optional)",
                body = if (strings.isPersian) {
                    "• قانون فریز (هدف − ۲۰۰): هر بازیکن یا تیمی که به امتیاز سقف − ۲۰۰ برسد، امتیاز دفاعی او محاسبه نمی‌شود (۰ امتیاز) و برای امتیازگیری باید حاکم (یا شریک در ۵نفره) باشد.\n" +
                        "• پایان زودهنگام با اختلاف امتیاز: اگر اختلاف امتیاز نفر/تیم اول با نفر/تیم آخر از امتیاز هدف بیشتر شود (مثلاً هدف ۶۰۰، اول ۵۵۰ و آخر ۱۰۰-)، بازی فوراً پایان یافته و صدرنشین برنده می‌شود."
                } else {
                    "• Freezing Rule (Goal − 200): any player or team at Goal − 200+ scores 0 when defending; they must be on the declaring side (including chosen 5P partner) to gain points.\n" +
                        "• Score-Spread Early Win: when enabled, if top minus bottom score exceeds the Goal (e.g., Goal 600, top 550, bottom −100), the match ends immediately and the leader wins."
                },
            )
        }
    }
}

@Composable
private fun ShelemRuleSection(
    title: String,
    body: String,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 19.sp,
            )
        }
    }
}

/**
 * Pass-and-Play privacy handover curtain protecting the next human player's hand.
 */
@Composable
fun ShelemPrivacyHandoverOverlay(
    player: ShelemPlayer,
    strings: ShelemStringBundle,
    onRevealHand: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = ShelemPalette.HandoverScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = ShelemPalette.EmeraldFeltDeep,
            border = BorderStroke(1.6.dp, ShelemPalette.FiligreeGoldBright),
            shadowElevation = 16.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 22.dp)
                .testTag("shelem_privacy_handover_overlay"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = ShelemPalette.FiligreeGoldBright,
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
                    text = if (strings.isPersian) {
                        "برای حفظ محرمانگی کارت‌ها، تنها زمانی که آماده هستید روی دکمه زیر بزنید."
                    } else {
                        "Hands are hidden between turns. Tap below when ready to view your cards."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryCardSurface.copy(alpha = 0.78f),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = {
                        haptics.cardTap()
                        onRevealHand()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShelemPalette.FiligreeGold,
                        contentColor = ShelemPalette.EmeraldFeltShadow,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("shelem_reveal_hand_btn"),
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (strings.isPersian) "نمایش کارت‌های ${player.name}" else "Reveal ${player.name}'s Hand",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    )
                }
            }
        }
    }
}

/**
 * Compact recap of the most recently finished hand, shown inside the scoreboard dialog
 * next to Standings and the full Past Rounds ledger.
 */
@Composable
private fun ShelemLastHandContent(
    state: ShelemMatchState,
    summary: ShelemRoundSummary?,
    strings: ShelemStringBundle,
    deckSkin: ShelemDeckSkin,
    modifier: Modifier = Modifier,
) {
    if (summary == null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
            modifier = modifier
                .fillMaxWidth()
                .testTag("shelem_last_hand_empty"),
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
                        text = if (strings.isPersian) "هنوز دستی تمام نشده" else "No completed hand yet",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "پس از پایان اولین دست، خلاصه کامل آن اینجا نمایش داده می‌شود."
                        } else {
                            "The first finished hand is recapped here: outcome, bid, points and widows."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    val declarerName = state.playerAt(summary.declarerSeat)?.name.orEmpty()
    val partnerName = summary.partnerSeat?.let { state.playerAt(it)?.name }
    val outcomeBadge = when {
        summary.slam && summary.contractMade ->
            if (strings.isPersian) "شلم کبیر موفق!" else "GRAND SHELEM MADE!"
        summary.contractMade -> if (strings.isPersian) "تعهد تکمیل شد" else "Contract Fulfilled"
        summary.doubleNegative -> if (strings.isPersian) "منفی دوبرابر!" else "DOUBLE NEGATIVE!"
        else -> if (strings.isPersian) "تعهد شکست خورد" else "Contract Set"
    }
    val outcomeColor = if (summary.contractMade) ImperialJade else LacquerRed
    val decTeam = summary.declaringTeam.coerceIn(0, 1)
    val defTeam = 1 - decTeam

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("shelem_last_hand_content"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = outcomeColor.copy(alpha = 0.14f),
            border = BorderStroke(1.2.dp, outcomeColor),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "دست ${strings.digits(summary.roundNumber)} · $outcomeBadge"
                    } else {
                        "Hand ${summary.roundNumber} · $outcomeBadge"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = outcomeColor,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (partnerName != null && !summary.solo) {
                        if (strings.isPersian) {
                            "حاکم $declarerName و $partnerName · تعهد ${strings.digits(summary.bid)}"
                        } else {
                            "Declarer $declarerName & $partnerName · Bid ${summary.bid}"
                        }
                    } else {
                        if (strings.isPersian) {
                            "حاکم $declarerName · تعهد ${strings.digits(summary.bid)}"
                        } else {
                            "Declarer $declarerName · Bid ${summary.bid}"
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShelemSideBreakdownCard(
                title = if (strings.isPersian) "تیم حاکم" else "Declaring",
                earned = summary.teamEarnedPoints.getOrElse(decTeam) { 0 },
                cardPts = summary.teamCardPoints.getOrElse(decTeam) { 0 },
                tricks = summary.teamTrickCounts.getOrElse(decTeam) { 0 },
                delta = summary.teamScoreDelta.getOrElse(decTeam) { 0 },
                strings = strings,
                modifier = Modifier.weight(1f),
            )
            ShelemSideBreakdownCard(
                title = if (strings.isPersian) "مدافعان" else "Defenders",
                earned = summary.teamEarnedPoints.getOrElse(defTeam) { 0 },
                cardPts = summary.teamCardPoints.getOrElse(defTeam) { 0 },
                tricks = summary.teamTrickCounts.getOrElse(defTeam) { 0 },
                delta = summary.teamScoreDelta.getOrElse(defTeam) { 0 },
                strings = strings,
                modifier = Modifier.weight(1f),
            )
        }

        // Every card played in that hand, trick by trick — the recap the table asked for.
        val playedTricks = state.lastHandTricks
        if (playedTricks.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shelem_last_hand_tricks"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (strings.isPersian) "کارت‌های بازی‌شده" else "Cards played",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = BurnishedGold,
                )
                playedTricks.sortedBy { it.index }.forEach { trick ->
                    val winnerName = trick.winnerSeat?.let { state.playerAt(it)?.name }.orEmpty()
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("shelem_last_hand_trick_${trick.index}"),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = buildString {
                                append(if (strings.isPersian) "دست ${strings.digits(trick.index + 1)}" else "Trick ${trick.index + 1}")
                                if (winnerName.isNotBlank()) {
                                    append(" · ")
                                    append(if (strings.isPersian) "برنده $winnerName" else "won by $winnerName")
                                }
                                append(" · ")
                                append(strings.digits(trick.points))
                                append(if (strings.isPersian) " امتیاز" else " pts")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ShelemPalette.FiligreeGoldBright,
                        )
                        // The cards themselves, laid down in play order — not a text log.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            trick.plays.forEachIndexed { playIndex, play ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = state.playerAt(play.seat)?.name.orEmpty()
                                            .substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.sp,
                                            fontWeight = if (play.seat == trick.winnerSeat) {
                                                FontWeight.Black
                                            } else {
                                                FontWeight.Medium
                                            },
                                        ),
                                        color = if (play.seat == trick.winnerSeat) {
                                            ShelemPalette.FiligreeGoldBright
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                    )
                                    ShelemPlayingCard(
                                        card = play.card,
                                        deckSkin = deckSkin,
                                        isPersian = strings.isPersian,
                                        width = 40.dp,
                                        height = 58.dp,
                                        isTrump = play.card.suit != null &&
                                            play.card.suit == state.trumpSuit,
                                        isHighlighted = play.seat == trick.winnerSeat,
                                        compact = true,
                                        modifier = Modifier.testTag(
                                            "shelem_last_hand_card_${trick.index}_$playIndex",
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.dealtWidow.isNotEmpty() || state.discard.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.dealtWidow.takeIf { it.isNotEmpty() }?.let { widow ->
                    Text(
                        text = (if (strings.isPersian) "زمین اصلی: " else "Original widow: ") +
                            widow.joinToString(" ") { card ->
                                "${card.displayRankFa}${card.suit?.symbol.orEmpty()}"
                            },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                state.discard.takeIf { it.isNotEmpty() }?.let { buried ->
                    Text(
                        text = (if (strings.isPersian) "زمین دفن‌شده: " else "Buried widow: ") +
                            buried.joinToString(" ") { card ->
                                "${card.displayRankFa}${card.suit?.symbol.orEmpty()}"
                            },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.usesIndividualScores() && summary.seatScoreDeltas.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.players.forEach { player ->
                    val delta = summary.seatScoreDeltas.getOrElse(player.seat) { 0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${if (delta >= 0) "+" else ""}${strings.digits(delta)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (delta >= 0) ImperialJade else LacquerRed,
                        )
                    }
                }
            }
        }
    }
}

