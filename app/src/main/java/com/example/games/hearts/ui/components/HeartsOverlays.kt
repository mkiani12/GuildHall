package com.example.games.hearts.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NightsStay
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
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HeartsPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsMoonResolution
import com.example.games.hearts.model.HeartsPlayer
import com.example.games.hearts.model.HeartsRoundSummary
import com.example.games.hearts.model.HeartsTrick
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.shelem.ui.components.ShelemPlayingCard
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin

enum class HeartsScoreboardTab {
    STANDINGS,
    PAST_ROUNDS,
}

@Composable
fun HeartsScoreboardDialog(
    state: HeartsMatchState,
    strings: HeartsStringBundle,
    initialTab: HeartsScoreboardTab = HeartsScoreboardTab.STANDINGS,
    onDismiss: () -> Unit,
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val standings = remember(state.players) { state.standingsOrder() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.65f)),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .testTag("hearts_scoreboard_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.Scoreboard, contentDescription = null, tint = BurnishedGold)
                        Column {
                            Text(
                                text = strings.scoreboard,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            )
                            Text(
                                text = if (strings.isPersian) {
                                    "هدف ${strings.digits(state.rules.targetScore)} · ${strings.lowestScoreWins}"
                                } else {
                                    "Target ${state.rules.targetScore} · ${strings.lowestScoreWins}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("hearts_scoreboard_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                TabRow(selectedTabIndex = activeTab.ordinal) {
                    Tab(
                        selected = activeTab == HeartsScoreboardTab.STANDINGS,
                        onClick = { activeTab = HeartsScoreboardTab.STANDINGS },
                        modifier = Modifier.testTag("hearts_tab_standings"),
                        text = { Text(strings.standings, fontWeight = FontWeight.Bold) },
                    )
                    Tab(
                        selected = activeTab == HeartsScoreboardTab.PAST_ROUNDS,
                        onClick = { activeTab = HeartsScoreboardTab.PAST_ROUNDS },
                        modifier = Modifier.testTag("hearts_tab_past_rounds"),
                        text = {
                            Text(
                                "${strings.pastRounds} (${strings.digits(state.roundHistory.size)})",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (activeTab == HeartsScoreboardTab.STANDINGS) {
                        standings.forEachIndexed { idx, player ->
                            HeartsStandingRow(
                                rank = idx + 1,
                                player = player,
                                targetScore = state.rules.targetScore,
                                jackBonusEnabled = state.rules.jackOfDiamondsBonus,
                                strings = strings,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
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
                                    text = if (strings.isPersian) "قوانین امتیازدهی فعال" else "Active Scoring Rules",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                )
                                val moonPts = state.rules.moonPoints
                                Text(
                                    text = if (strings.isPersian) {
                                        "${strings.variantLabel(state.rules.variant)} · هر دل (♥): ۱+ · بی‌بی پیک (Q♠): ۱۳+ · تسخیر ماه: ${strings.digits(moonPts)}+ رقبا یا ${strings.digits(moonPts)}− خودی" +
                                            (if (state.rules.jackOfDiamondsBonus) " · سرباز خشت (J♦): ۱۰−" else "") +
                                            (if (state.rules.queenBreaksHearts) " · Q♠ دل را می‌شکند" else "")
                                    } else {
                                        "${strings.variantLabel(state.rules.variant)} · Each Heart (♥): +1 · Queen of Spades (Q♠): +13 · Shoot the Moon: +$moonPts rivals or -$moonPts self" +
                                            (if (state.rules.jackOfDiamondsBonus) " · Jack of Diamonds (J♦): -10" else "") +
                                            (if (state.rules.queenBreaksHearts) " · Q♠ breaks Hearts" else "")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        if (state.roundHistory.isEmpty()) {
                            Text(
                                text = if (strings.isPersian) {
                                    "هنوز دستی به پایان نرسیده است."
                                } else {
                                    "No completed hands yet. Finish Hand 1 to populate the Past Rounds ledger."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                            )
                        } else {
                            state.roundHistory.asReversed().forEach { summary ->
                                HeartsPastRoundCard(
                                    summary = summary,
                                    players = state.players,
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
private fun HeartsStandingRow(
    rank: Int,
    player: HeartsPlayer,
    targetScore: Int,
    jackBonusEnabled: Boolean,
    strings: HeartsStringBundle,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (rank == 1) BurnishedGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (rank == 1) 1.4.dp else 1.dp,
            color = if (rank == 1) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = if (rank == 1) BurnishedGold else MaterialTheme.colorScheme.surface,
                modifier = Modifier.size(28.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.digits(rank),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                        color = if (rank == 1) HeartsPalette.RubyCarpetBase else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            PixelAvatarMedallion(
                avatarId = player.avatarId,
                ringColor = if (rank == 1) BurnishedGold else ShelemPalette.FiligreeGold,
                size = 34.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val qCount = player.effectiveQueenCount
                val jCount = player.effectiveJackCount
                val liveDesc = buildString {
                    append(if (strings.isPersian) "این دست: " else "Hand: ")
                    append(strings.signedPoints(player.roundPenaltyPoints))
                    if (qCount > 0) append(if (qCount > 1) " · ${strings.digits(qCount)}×Q♠" else " · Q♠")
                    if (jackBonusEnabled && jCount > 0) append(if (jCount > 1) " · ${strings.digits(jCount)}×J♦" else " · J♦")
                }
                Text(
                    text = liveDesc,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = strings.digits(player.totalScore),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = if (player.totalScore >= targetScore) HeartsPalette.HeartsBrokenAccent else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "/ ${strings.digits(targetScore)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HeartsPastRoundCard(
    summary: HeartsRoundSummary,
    players: List<HeartsPlayer>,
    strings: HeartsStringBundle,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hearts_past_round_card_${summary.roundNumber}"),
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
                        "دست ${strings.digits(summary.roundNumber)} · ${summary.passDirection.arrow} ${strings.passLabel(summary.passDirection)}"
                    } else {
                        "Hand ${summary.roundNumber} · ${summary.passDirection.arrow} ${strings.passLabel(summary.passDirection)}"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (summary.moonResolution != HeartsMoonResolution.NONE) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HeartsPalette.MoonShootBg,
                        border = BorderStroke(1.dp, HeartsPalette.MoonShootAccent),
                    ) {
                        Text(
                            text = "☾ ${strings.moonResolutionLabel(summary.moonResolution, summary.moonPoints)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = HeartsPalette.MoonShootAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            players.forEach { p ->
                val delta = summary.roundDeltas.getOrNull(p.seat) ?: 0
                val total = summary.totalsAfter.getOrNull(p.seat) ?: p.totalScore
                val qCount = if (summary.queenOfSpadesSeats.isNotEmpty()) {
                    summary.queenOfSpadesSeats.count { it == p.seat }
                } else if (summary.queenOfSpadesSeat == p.seat) {
                    1
                } else {
                    0
                }
                val jCount = if (summary.jackOfDiamondsSeats.isNotEmpty()) {
                    summary.jackOfDiamondsSeats.count { it == p.seat }
                } else if (summary.jackOfDiamondsSeat == p.seat) {
                    1
                } else {
                    0
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = p.name,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (qCount > 0) {
                            Text(
                                text = if (qCount > 1) "${strings.digits(qCount)}×Q♠" else "Q♠",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = HeartsPalette.QueenSpadesAccent,
                            )
                        }
                        if (jCount > 0) {
                            Text(
                                text = if (jCount > 1) "${strings.digits(jCount)}×J♦" else "J♦",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = HeartsPalette.JackDiamondsAccent,
                            )
                        }
                    }
                    Text(
                        text = "${strings.signedPoints(delta)}  →  ${strings.digits(total)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = when {
                            delta < 0 -> HeartsPalette.JackDiamondsAccent
                            delta == 0 -> HeartsPalette.CleanHandEmerald
                            else -> MaterialTheme.colorScheme.onSurface
                        },
                    )
                }
            }
        }
    }
}

@Composable
fun HeartsMoonDecisionDialog(
    state: HeartsMatchState,
    shooterSeat: Int,
    strings: HeartsStringBundle,
    onResolveMoon: (subtractFromSelf: Boolean) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val shooter = state.playerAt(shooterSeat) ?: return
    val moonPts = state.rules.moonPoints
    val targetScore = state.rules.targetScore
    val rivals = remember(state.players, shooterSeat) {
        state.players.filter { it.seat != shooterSeat }
    }
    val shooterJackOffset = if (state.rules.jackOfDiamondsBonus) {
        shooter.effectiveJackCount * HeartsMatchState.JACK_OF_DIAMONDS_BONUS
    } else {
        0
    }
    val selfScoreAfterSub = shooter.totalScore - moonPts + shooterJackOffset
    val selfScoreAfterAdd = shooter.totalScore + shooterJackOffset
    val rivalsCrossingTarget = remember(rivals, moonPts, targetScore, state.rules.jackOfDiamondsBonus) {
        rivals.count { rival ->
            val jOff = if (state.rules.jackOfDiamondsBonus) {
                rival.effectiveJackCount * HeartsMatchState.JACK_OF_DIAMONDS_BONUS
            } else {
                0
            }
            rival.totalScore + moonPts + jOff >= targetScore
        }
    }
    val topRival = remember(rivals) { rivals.maxByOrNull { it.totalScore } }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = HeartsPalette.MoonShootBg,
            border = BorderStroke(1.8.dp, HeartsPalette.MoonShootAccent),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 440.dp)
                .testTag("hearts_moon_decision_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header Emblem + Shooter Avatar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = HeartsPalette.HudPillDark,
                        border = BorderStroke(1.5.dp, HeartsPalette.MoonShootAccent),
                        modifier = Modifier.size(50.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.NightsStay,
                                contentDescription = null,
                                tint = HeartsPalette.MoonShootAccent,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                    PixelAvatarMedallion(
                        avatarId = shooter.avatarId,
                        ringColor = ShelemPalette.FiligreeGoldBright,
                        size = 50.dp,
                        isActive = true,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.shootTheMoon,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                        color = HeartsPalette.MoonShootAccent,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (state.isCancelling) {
                            if (strings.isPersian) {
                                "${shooter.name} تمام ${strings.digits(moonPts)} امتیاز جریمه (۲۶♥ + ۲×Q♠) را تسخیر کرد!"
                            } else {
                                "${shooter.name} swept all $moonPts penalty points (26♥ + 2×Q♠)!"
                            }
                        } else {
                            if (strings.isPersian) {
                                "${shooter.name} تمام ${strings.digits(moonPts)} امتیاز جریمه (۱۳♥ + Q♠) را تسخیر کرد!"
                            } else {
                                "${shooter.name} swept all $moonPts penalty points (13♥ + Q♠)!"
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "پاداش تسخیر ماه خود را انتخاب کنید:"
                        } else {
                            "Choose how to apply your Shoot the Moon reward:"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = IvoryCardSurface.copy(alpha = 0.80f),
                        textAlign = TextAlign.Center,
                    )
                }

                if (state.rules.jackOfDiamondsBonus) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = HeartsPalette.JackDiamondsBg.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, HeartsPalette.JackDiamondsAccent.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (strings.isPersian) {
                                "نکته: امتیاز سرباز خشت (J♦ = ۱۰−) مستقل برای هر بازیکنی که آن را گرفته باشد اعمال می‌شود."
                            } else {
                                "Note: Jack of Diamonds (J♦ = -10) bonuses still apply independently to whoever captured them."
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = HeartsPalette.JackDiamondsAccent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                }

                // Option 1: +52 (or +26) to All Rivals
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onResolveMoon(false)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = HeartsPalette.HeartsBrokenBg,
                    border = BorderStroke(1.5.dp, HeartsPalette.HeartsBrokenAccent),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .testTag("hearts_moon_dialog_add_rivals_btn"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.moonAddRivalsTitleFor(moonPts),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = IvoryCardSurface,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = HeartsPalette.HeartsBrokenAccent.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, HeartsPalette.HeartsBrokenAccent),
                            ) {
                                Text(
                                    text = "+${strings.digits(moonPts)}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = HeartsPalette.HeartsBrokenAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.moonAddRivalsSubFor(moonPts),
                            style = MaterialTheme.typography.bodySmall,
                            color = IvoryCardSurface.copy(alpha = 0.88f),
                        )
                        val rivalPreview = when {
                            rivalsCrossingTarget > 0 -> if (strings.isPersian) {
                                "${strings.digits(rivalsCrossingTarget)} رقیب به سقف ${strings.digits(targetScore)} می‌رسند · امتیاز شما: ${strings.digits(selfScoreAfterAdd)}"
                            } else {
                                "$rivalsCrossingTarget rival(s) hit target $targetScore · Your score: $selfScoreAfterAdd"
                            }
                            topRival != null -> if (strings.isPersian) {
                                "${topRival.name}: ${strings.digits(topRival.totalScore)} → ${strings.digits(topRival.totalScore + moonPts)} · شما: ${strings.digits(selfScoreAfterAdd)}"
                            } else {
                                "${topRival.name}: ${topRival.totalScore} → ${topRival.totalScore + moonPts} · You: $selfScoreAfterAdd"
                            }
                            else -> ""
                        }
                        if (rivalPreview.isNotEmpty()) {
                            Text(
                                text = rivalPreview,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ShelemPalette.FiligreeGoldBright,
                            )
                        }
                    }
                }

                // Option 2: -52 (or -26) to Self
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onResolveMoon(true)
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = ShelemPalette.FiligreeGold,
                    border = BorderStroke(1.5.dp, ShelemPalette.FiligreeGoldBright),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 72.dp)
                        .testTag("hearts_moon_dialog_sub_self_btn"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.moonSubSelfTitleFor(moonPts),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = HeartsPalette.RubyCarpetBase,
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = HeartsPalette.RubyCarpetBase.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, HeartsPalette.RubyCarpetBase.copy(alpha = 0.45f)),
                            ) {
                                Text(
                                    text = strings.digits(-moonPts),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                                    color = HeartsPalette.RubyCarpetBase,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                )
                            }
                        }
                        Text(
                            text = strings.moonSubSelfSubFor(moonPts),
                            style = MaterialTheme.typography.bodySmall,
                            color = HeartsPalette.RubyCarpetBase.copy(alpha = 0.88f),
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "امتیاز شما: ${strings.digits(shooter.totalScore)} → ${strings.digits(selfScoreAfterSub)} (رقبا بدون تغییر)"
                            } else {
                                "Your score: ${shooter.totalScore} → $selfScoreAfterSub (rivals unchanged)"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = HeartsPalette.RubyCarpetBase,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HeartsHandSummaryDialog(
    state: HeartsMatchState,
    summary: HeartsRoundSummary,
    canAdvance: Boolean,
    strings: HeartsStringBundle,
    onDealNextHand: () -> Unit,
) {
    val moonShooter = summary.moonShooterSeat?.let { state.playerAt(it) }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .testTag("hearts_hand_summary_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "پایان دست ${strings.digits(summary.roundNumber)}"
                    } else {
                        "Hand ${summary.roundNumber} Complete"
                    },
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (moonShooter != null && summary.moonResolution != HeartsMoonResolution.NONE) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = HeartsPalette.MoonShootBg,
                            border = BorderStroke(1.2.dp, HeartsPalette.MoonShootAccent),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null, tint = HeartsPalette.MoonShootAccent)
                                Column {
                                    Text(
                                        text = "${moonShooter.name} — ${strings.shootTheMoon}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                        color = HeartsPalette.MoonShootAccent,
                                    )
                                    Text(
                                        text = strings.moonResolutionLabel(summary.moonResolution, summary.moonPoints),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryCardSurface,
                                    )
                                }
                            }
                        }
                    }

                    if (summary.tieBreakerTriggered) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = BurnishedGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = if (strings.isPersian) {
                                    "امتیاز سقف رسید اما کمترین امتیاز مساوی است! یک دست سرنوشت‌ساز اضافه بازی می‌شود."
                                } else {
                                    "Target reached with a tie for lowest score! Play a tie-breaker hand to crown the winner."
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.padding(10.dp),
                            )
                        }
                    }

                    HeartsPastRoundCard(summary = summary, players = state.players, strings = strings)
                }

                if (canAdvance) {
                    Button(
                        onClick = onDealNextHand,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("hearts_next_hand_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.dealNextHand, fontWeight = FontWeight.Black)
                    }
                } else {
                    Text(
                        text = strings.waitingForHost,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@Composable
fun HeartsMatchOverDialog(
    state: HeartsMatchState,
    strings: HeartsStringBundle,
    onPlayAgain: (() -> Unit)?,
    onReturnToHall: () -> Unit,
) {
    val standings = remember(state.players) { state.standingsOrder() }
    val champion = state.playerAt(state.winnerSeat) ?: standings.firstOrNull()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            tonalElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 640.dp)
                .testTag("hearts_match_over_dialog"),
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
                    tint = BurnishedGold,
                    modifier = Modifier.size(44.dp),
                )
                Text(
                    text = if (strings.isPersian) "قهرمان میز هارتس!" else "Hearts Champion!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                )
                if (champion != null) {
                    Text(
                        text = if (strings.isPersian) {
                            "${champion.name} با کمترین امتیاز (${strings.digits(champion.totalScore)}) پیروز شد"
                        } else {
                            "${champion.name} wins with the lowest score (${champion.totalScore} pts)"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    standings.forEachIndexed { idx, player ->
                        HeartsStandingRow(
                            rank = idx + 1,
                            player = player,
                            targetScore = state.rules.targetScore,
                            jackBonusEnabled = state.rules.jackOfDiamondsBonus,
                            strings = strings,
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (onPlayAgain != null) {
                        Button(
                            onClick = onPlayAgain,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("hearts_play_again_btn"),
                        ) {
                            Text(if (strings.isPersian) "بازی مجدد" else "Play Again", fontWeight = FontWeight.Black)
                        }
                    }
                    OutlinedButton(
                        onClick = onReturnToHall,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hearts_return_hall_btn"),
                    ) {
                        Text(if (strings.isPersian) "بازگشت به تالار" else "Return to Hall", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HeartsLastTrickDialog(
    state: HeartsMatchState,
    lastTrick: HeartsTrick,
    deckSkin: ShelemDeckSkin,
    strings: HeartsStringBundle,
    onDismiss: () -> Unit,
) {
    val winnerName = state.playerAt(lastTrick.winnerSeat)?.name.orEmpty()
    val cancelledIndices = remember(lastTrick, state.isCancelling) {
        lastTrick.cancelledIndices(state.isCancelling)
    }
    val allCancelledHeld = lastTrick.wasAllCancelled && lastTrick.winnerSeat == null

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hearts_last_trick_dialog"),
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
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.History, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = if (strings.isPersian) "دست قبلی" else "Previous Trick",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                Text(
                    text = when {
                        allCancelledHeld -> strings.trickCancelled
                        lastTrick.sweptKittyCount > 0 -> if (strings.isPersian) {
                            "برنده دست: $winnerName (+${strings.digits(lastTrick.sweptKittyCount)} کارت بانک معوق)"
                        } else {
                            "Won by: $winnerName (+${lastTrick.sweptKittyCount} Kitty cards)"
                        }
                        else -> if (strings.isPersian) "برنده دست: $winnerName" else "Won by: $winnerName"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = if (allCancelledHeld) HeartsPalette.HeartsBrokenAccent else BurnishedGold,
                )

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val cardW = if (lastTrick.plays.size > 5) 48.dp else 56.dp
                    val cardH = if (lastTrick.plays.size > 5) 70.dp else 82.dp
                    lastTrick.plays.forEachIndexed { idx, play ->
                        val seatName = state.playerAt(play.seat)?.name.orEmpty()
                        val isCancelled = idx in cancelledIndices
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ShelemPlayingCard(
                                    card = play.card.toRenderCard(),
                                    deckSkin = deckSkin,
                                    isPersian = strings.isPersian,
                                    width = cardW,
                                    height = cardH,
                                    isHighlighted = !isCancelled && play.seat == lastTrick.winnerSeat,
                                    compact = true,
                                )
                                if (isCancelled) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = HeartsPalette.HeartsBrokenBg.copy(alpha = 0.94f),
                                        border = BorderStroke(0.9.dp, ShelemPalette.FiligreeGoldBright),
                                    ) {
                                        Text(
                                            text = strings.cancelledBadge,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Black),
                                            color = ShelemPalette.FiligreeGoldBright,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = seatName,
                                style = MaterialTheme.typography.labelSmall,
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

@Composable
fun HeartsDeckStudioDialog(
    selectedDeck: ShelemDeckSkin,
    strings: HeartsStringBundle,
    onSelectDeck: (ShelemDeckSkin) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("hearts_deck_studio_dialog"),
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
                        Icon(Icons.Default.Palette, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }
                ShelemDeckSkin.entries.forEach { skin ->
                    val chosen = skin.storageKey == selectedDeck.storageKey
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (chosen) BurnishedGold.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = if (chosen) 1.5.dp else 1.dp,
                            color = if (chosen) BurnishedGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDeck(skin) },
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = skin.title(strings.isPersian),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            if (chosen) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = BurnishedGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HeartsRulesCodexDialog(
    strings: HeartsStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 640.dp)
                .testTag("hearts_rules_codex_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = BurnishedGold)
                        Text(
                            text = strings.rulesTitle,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("hearts_rules_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }
                HorizontalDivider()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۱. هدف بازی (۲ تا ۵ نفر) و کارت‌های جریمه" else "1. Objective (2–5 Players) & Penalty Cards",
                        body = if (strings.isPersian) {
                            "هارتس یک بازی انفرادی ۲ تا ۵ نفره است که در آن کمترین امتیاز کل برنده می‌شود! هر کارت دل (♥) = ۱+ امتیاز و بی‌بی پیک (Q♠) = ۱۳+ امتیاز دارد. در حالت ۲ نفره هر بازیکن ۱۳ کارت می‌گیرد و ۲۶ کارت در دسته کشیدنی قرار می‌گیرد؛ در ۳ نفره ۲ خشت حذف می‌شود (۱۷ کارت)، در ۴ نفره دسته کامل ۵۲ کارتی (۱۳ کارت) و در ۵ نفره ۲ گشنیز و ۲ خشت حذف می‌شوند (۱۰ کارت). با فعال بودن قانون سرباز خشت (J♦)، بردن آن ۱۰− امتیاز پاداش دارد."
                        } else {
                            "Hearts is an individual 2–5 player trick-avoidance game where the LOWEST total score wins. Every Heart (♥) is +1 point and the Queen of Spades (Q♠) is +13 points. 2P deals 13 cards each plus a 26-card Draw Stock (winner draws first after each trick); 3P removes 2♦ (17 cards); 4P uses all 52 cards (13 each); 5P removes 2♣ & 2♦ (10 each, 3♣ leads). When Omnibus J♦ is enabled, capturing J♦ awards -10 points."
                        },
                    )
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۲. چرخه پاس دادن ۳ کارت" else "2. Simultaneous 3-Card Passing",
                        body = if (strings.isPersian) {
                            "پیش از شروع هر دست، بازیکنان هم‌زمان ۳ کارت پاس می‌دهند: در ۲ نفره پاس روبه‌رو (تبادل) و نگه‌داری یک‌درمیان؛ در ۳ نفره چپ ← راست → نگه‌داری؛ و در ۴ و ۵ نفره چرخه کامل چپ ← راست → روبه‌رو ↑ نگه‌داری."
                        } else {
                            "Before trick play, all players simultaneously pass 3 cards: 2P alternates Swap ↔ Hold; 3P rotates Left ← Right → Hold; 4P and 5P follow the classic Left ← Right → Across ↑ Hold cycle."
                        },
                    )
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۳. شروع دست اول و قانون شکستن دل" else "3. Opening Lead & Breaking Hearts",
                        body = if (strings.isPersian) {
                            "در ۳ و ۴ نفره دارنده ۲ گشنیز (2♣) و در ۵ نفره دارنده ۳ گشنیز (3♣) دست اول را شروع می‌کند. در دست اول نمی‌توان کارت جریمه انداخت. تا زمانی که «دل شکسته نشود» (نخستین کارت دل بازی نشود و افکت شکستن دل رخ ندهد)، هیچ بازیکنی نمی‌تواند یک دست جدید را با کارت دل شروع کند (مگر تمام دستش دل باشد)."
                        } else {
                            "2♣ opens Trick 1 in 3P–4P (3♣ in 5P; lowest non-Heart or 2♣ in 2P). Penalty cards cannot be played on Trick 1 unless your hand holds only penalties. Until Hearts are broken (triggering the shattering heart animation), players strictly CANNOT start any trick by leading a Heart unless they hold exclusively Hearts."
                        },
                    )
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۴. تسخیر ماه (Shoot the Moon)" else "4. Shooting the Moon",
                        body = if (strings.isPersian) {
                            "اگر بازیکنی بتواند تمام ۱۳ کارت دل و بی‌بی پیک (همه ۲۶ امتیاز) را در یک دست بگیرد، «ماه را تسخیر کرده» است! در این حالت می‌تواند انتخاب کند: ۲۶+ امتیاز به همه رقبا اضافه شود یا ۲۶− امتیاز از مجموع امتیاز خودش کم شود."
                        } else {
                            "If one player captures all 13 Hearts plus the Queen of Spades (all 26 penalty points) in a single hand, they Shoot the Moon! They immediately choose either +26 points to all rivals OR -26 points subtracted from their own score."
                        },
                    )
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۵. پایان مسابقه و دست تساوی" else "5. Match Target & Tie-Breaker",
                        body = if (strings.isPersian) {
                            "مسابقه تا سقف امتیاز انتخاب‌شده در تنظیمات (۵۰/۷۵/۱۰۰ در کلاسیک یا ۱۰۰/۱۵۰/۲۰۰ در حذفی) ادامه می‌یابد. به محض اینکه یک بازیکن به سقف برسد، بازیکن با کمترین امتیاز برنده است. در صورت تساوی در کمترین امتیاز، یک دست سرنوشت‌ساز اضافه برگزار می‌شود."
                        } else {
                            "The match ends once any player reaches the configured target score (50/75/100 in Classic, or 100/150/200 in Cancelling). The player with the lowest cumulative score wins. If tied for lowest score, an automatic tie-breaker hand is dealt."
                        },
                    )
                    HeartsRuleSection(
                        title = if (strings.isPersian) "۶. هارتس حذفی (۴ تا ۱۰ نفره · دو دست کارت)" else "6. Cancelling Hearts (4–10 Players · Double Deck)",
                        body = if (strings.isPersian) {
                            "• چینش دسته: ۴ نفر (۱۰۴ کارت، پاس ۶ کارت، شروع 2♣)، ۵ نفر (حذف هر دو 2♣ و 2♦، ۱۰۰ کارت، پاس ۵ کارت، شروع 3♣)، ۶ نفر (حذف یک 2♣ و یک 2♦، ۱۰۲ کارت، پاس ۴ کارت، شروع 2♣)، ۷ نفر (افزودن جوکر سیاه 0♣، ۱۰۵ کارت، پاس ۳ کارت، شروع 0♣)، ۸ نفر (۱۰۴ کارت، پاس ۳ کارت، شروع 2♣)، ۹ نفر (افزودن ۲ جوکر سیاه 0♣ و ۲ جوکر قرمز 0♦، ۱۰۸ کارت، پاس ۳ کارت، شروع 0♣)، ۱۰ نفر (حذف هر دو 2♣ و 2♦، ۱۰۰ کارت، پاس ۲ کارت، شروع 3♣).\n• پاس متعادل پیش از دست: تعداد کارت‌های پاس (۶ / ۵ / ۴ / ۳ / ۲) متناسب با اندازه دست تنظیم شده و در چرخه چپ ← راست → روبه‌رو ↑ نگه‌داری انجام می‌شود.\n• قانون حذف جفت: هر دو کارت هم‌خال و هم‌مقدار در یک دست یکدیگر را خنثی (VOID) می‌کنند و برنده از میان بالاترین کارت خال شروعِ حذف‌نشده تعیین می‌شود.\n• بانک معوق: اگر همه کارت‌های خال شروع حذف شوند، دست در بانک معوق نگه داشته می‌شود و همان شروع‌کننده دوباره (با رعایت قانون شکستن دل) بازی را آغاز می‌کند. برنده دست بعدی تمام کارت‌های بانک معوق را می‌برد! اگر دست پایانی هم حذف شود، بانک معوق به آخرین برنده پیشین می‌رسد.\n• امتیاز و تسخیر ماه: جمع جریمه‌ها ۵۲ امتیاز (۲۶ دل + ۲ بی‌بی پیک) است. تسخیر ماه نیازی به دو سرباز خشت (J♦) ندارد و پاداش ۵۲+ به رقبا یا ۵۲− از خودی است؛ در حالی که هر دو سرباز خشت (۱۰− امتیاز) مستقل به برندگان خود تعلق می‌گیرند. شکستن دل با Q♠ به صورت پیش‌فرض خاموش و قابل تنظیم است."
                        } else {
                            "• Deck Setup & Balanced Pass: 4P (104 cards, Pass 6, 2♣ leads), 5P (remove both 2♣ & 2♦, 100 cards, Pass 5, 3♣ leads), 6P (remove one 2♣ & one 2♦, 102 cards, Pass 4, single 2♣ leads), 7P (add Black Joker as 0♣, 105 cards, Pass 3, 0♣ leads), 8P (104 cards, Pass 3, 2♣ leads), 9P (add 2 Black Jokers as 0♣ & 2 Red Jokers as 0♦, 108 cards, Pass 3, 0♣ leads), 10P (remove both 2♣ & 2♦, 100 cards, Pass 2, 3♣ leads).\n• Balanced Passing Cycle: Pass counts scale proportionally (~23% of hand, matching classic 3/13) across the Left ← Right → Across ↑ Hold cycle.\n• Pair Cancellation: Identical rank+suit pairs played in the same trick cancel each other out (VOID). The highest surviving uncancelled card of the led suit wins.\n• Withheld Kitty: If all led-suit cards cancel out, the trick is held in the Withheld Kitty and the same leader leads again (still respecting Hearts Broken). The next trick winner sweeps both tricks! If the final trick of a hand all-cancels, those cards plus any kitty go to the last player who won a trick.\n• 52-Point Moon & Independent J♦: Each hand totals 52 penalty points (26♥ + 2×Q♠). Shooting the Moon requires all 52 penalty points (J♦ not required) and opens an interactive choice dialog (+52 to all rivals or -52 to self), while both Jack of Diamonds (-10 each) still score independently even on a Moon hand. Q♠ breaking Hearts is toggleable (OFF by default)."
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HeartsRuleSection(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                color = BurnishedGold,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun HeartsPrivacyHandoverOverlay(
    player: HeartsPlayer,
    strings: HeartsStringBundle,
    onRevealHand: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HeartsPalette.HandoverScrim)
            .clickable(onClick = onRevealHand)
            .testTag("hearts_privacy_curtain"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HeartsPalette.DockGlassBg,
            border = BorderStroke(1.5.dp, ShelemPalette.FiligreeGold),
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = ShelemPalette.FiligreeGold,
                    size = 60.dp,
                )
                Text(
                    text = if (strings.isPersian) "دستگاه را به ${player.name} بدهید" else "Pass Device to ${player.name}",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = IvoryCardSurface,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = if (strings.isPersian) {
                        "کارت‌های شما مخفی هستند. برای دیدن دست خود لمس کنید."
                    } else {
                        "Cards are shielded for Pass-and-Play privacy. Tap below when ready."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = IvoryCardSurface.copy(alpha = 0.82f),
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onRevealHand,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShelemPalette.FiligreeGold,
                        contentColor = HeartsPalette.RubyCarpetBase,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("hearts_reveal_hand_btn"),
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
