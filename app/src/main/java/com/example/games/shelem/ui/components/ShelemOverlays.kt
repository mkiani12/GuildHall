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

            // Revealed buried widow cards
            if (state.discard.isNotEmpty()) {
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

/**
 * Scoreboard + Live Double-Negative Penalty Guide dialog.
 */
@Composable
fun ShelemScoreboardDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
) {
    val guide = ShelemPenaltyGuide.derive(state)
    ShelemModalDialogFrame(
        title = strings.scoreboard,
        subtitle = if (strings.isPersian) state.rules.tableSummaryFa() else state.rules.tableSummaryEn(),
        icon = Icons.Default.Scoreboard,
        testTag = "shelem_scoreboard_dialog",
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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
                                    "آستانه منفی دوبرابر: ${strings.digits(limit)} امتیاز کارت"
                                } else {
                                    "Double-Negative trigger threshold: $limit card points"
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
) {
    val haptics = rememberBoardHaptics()
    ShelemModalDialogFrame(
        title = if (strings.isPersian) "ظاهر میز و کارت‌ها" else "Table & Deck Studio",
        subtitle = if (strings.isPersian) "بافت ماهوت و سبک کارت‌ها را فوراً تغییر دهید." else "Customize velvet felt and parlor card stock live.",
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

            Text(
                text = if (strings.isPersian) "ماهوت میز" else "Table Velvet",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = BurnishedGold,
            )
            ShelemTableTheme.entries.forEach { theme ->
                val chosen = theme == selectedTheme
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onSelectTheme(theme)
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
                        "• ۵ نفره (شریک انتخابی یا تنها): همیشه شامل بارکد (۲۵ امتیاز). ۱۰ کارت + ۳ زمین (۱۸۰) یا ۵ زمین با جوکر (۲۱۵). حاکم می‌تواند شریک دعوت کند یا تنها (معاف از منفی دوبرابر) بازی کند."
                } else {
                    "• 3-Player (Rotating 1-vs-2): Jokers deal 16 each + 6 widow = 215 pts (buried widow has no phantom trick). Classic deals 15 + 7 = 175 pts.\n" +
                        "• 4-Player (Fixed Cross-Table Teams): 12 each + 4 Classic widow (165 pts) or 6 Joker widow (200 pts). Buried widow counts as 1 trick.\n" +
                        "• 5-Player (Partner Call or Solo): Always includes the 25-pt Barcode. 10 each + 3 Classic widow (180 pts) or 5 Joker widow (215 pts). Declarer may invite a partner or go Solo (exempt from double-negative)."
                },
            )
            ShelemRuleSection(
                title = if (strings.isPersian) "۳. حراج، شلم و منفی دوبرابر" else "3. Bidding, Slam & Double-Negative",
                body = if (strings.isPersian) {
                    "• حراج از ۱۰۰ با گام ۵ آغاز می‌شود و تا تمام امتیاز میز (شلم) بالا می‌رود.\n" +
                        "• موفقیت در قرارداد شلم امتیاز دوبرابر می‌دهد.\n" +
                        "• اگر حاکم تعهد را نگیرد، مبلغ تعهد منفی می‌شود؛ و اگر مدافعان از آستانه کارت عبور کنند (یا در ۴/۵ نفره حاکم زیر آستانه بماند)، جریمه منفی دوبرابر اعمال می‌شود."
                } else {
                    "• Auction opens at 100 in steps of 5 up to all table points (Shelem Slam).\n" +
                        "• Making a Shelem Slam contract awards double points.\n" +
                        "• Failing a contract deducts the bid; crossing the card-point threshold triggers Double-Negative (2× loss, except 5-player Solo)."
                },
            )
            ShelemRuleSection(
                title = if (strings.isPersian) "۴. قانون فریز / یخ (اختیاری)" else "4. Freezing Rule (Optional)",
                body = if (strings.isPersian) {
                    "• در صورت فعال بودن در تنظیمات مسابقه، هر بازیکن یا تیمی که به امتیاز «سقف مسابقه − ۲۰۰» برسد یخ می‌زند.\n" +
                        "• در حالت فریز، امتیازهایی که به عنوان مدافع جمع می‌کنید محاسبه نمی‌شود (۰ امتیاز)؛ برای کسب امتیاز باید برنده حراج (یا شریک حاکم در ۵ نفره) شوید.\n" +
                        "• شکست در تعهد همچنان جریمه عادی یا منفی دوبرابر را اعمال می‌کند."
                } else {
                    "• When enabled in Match Settings, any player or team reaching Goal − 200 becomes Frozen.\n" +
                        "• While Frozen, points earned while defending are not added (0 pts); you must be on the declaring side (including chosen 5-player partner) to score.\n" +
                        "• Failed contracts still apply normal or Double-Negative penalties."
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
