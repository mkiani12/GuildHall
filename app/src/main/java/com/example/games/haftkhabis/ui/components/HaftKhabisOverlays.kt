package com.example.games.haftkhabis.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HaftKhabisPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.ShelemPalette
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPlayer
import com.example.games.haftkhabis.model.HaftKhabisRoundSummary
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin

enum class HaftKhabisScoreboardTab {
    STANDINGS,
    PAST_ROUNDS,
}

@Composable
fun HaftKhabisScoreboardDialog(
    state: HaftKhabisMatchState,
    strings: HaftKhabisStringBundle,
    initialTab: HaftKhabisScoreboardTab = HaftKhabisScoreboardTab.STANDINGS,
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
                .testTag("haft_khabis_scoreboard_dialog"),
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
                                text = "${strings.matchModeLabel(state.rules.matchMode)} · ${strings.digits(state.seatCount)}P",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("haft_khabis_scoreboard_close_btn")) {
                        Icon(Icons.Default.Close, contentDescription = strings.close)
                    }
                }

                TabRow(selectedTabIndex = activeTab.ordinal) {
                    Tab(
                        selected = activeTab == HaftKhabisScoreboardTab.STANDINGS,
                        onClick = { activeTab = HaftKhabisScoreboardTab.STANDINGS },
                        modifier = Modifier.testTag("haft_khabis_tab_standings"),
                        text = { Text(strings.standings, fontWeight = FontWeight.Bold) },
                    )
                    Tab(
                        selected = activeTab == HaftKhabisScoreboardTab.PAST_ROUNDS,
                        onClick = { activeTab = HaftKhabisScoreboardTab.PAST_ROUNDS },
                        modifier = Modifier.testTag("haft_khabis_tab_past_rounds"),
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
                    if (activeTab == HaftKhabisScoreboardTab.STANDINGS) {
                        standings.forEachIndexed { idx, player ->
                            HaftKhabisStandingRow(
                                rank = idx + 1,
                                player = player,
                                targetPoints = state.rules.targetPoints,
                                isPointsMode = state.rules.isPointsMode,
                                strings = strings,
                            )
                        }
                    } else {
                        if (state.roundHistory.isEmpty()) {
                            Text(
                                text = if (strings.isPersian) {
                                    "هنوز دوری به پایان نرسیده است."
                                } else {
                                    "No completed rounds yet. Finish Round 1 to populate the Past Rounds ledger."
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
                                HaftKhabisPastRoundCard(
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
private fun HaftKhabisStandingRow(
    rank: Int,
    player: HaftKhabisPlayer,
    targetPoints: Int,
    isPointsMode: Boolean,
    strings: HaftKhabisStringBundle,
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
                        color = if (rank == 1) HaftKhabisPalette.EmeraldCarpetBase else MaterialTheme.colorScheme.onSurface,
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
                Text(
                    text = if (strings.isPersian) {
                        "${strings.digits(player.hand.size)} کارت · ${strings.digits(player.roundsWon)} برد"
                    } else {
                        "${player.hand.size} cards · ${player.roundsWon} win(s)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isPointsMode) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.digits(player.totalPoints),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = if (targetPoints > 0 && player.totalPoints >= targetPoints) HaftKhabisPalette.SevenPenaltyAccent else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "/ ${strings.digits(targetPoints)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun HaftKhabisPastRoundCard(
    summary: HaftKhabisRoundSummary,
    players: List<HaftKhabisPlayer>,
    strings: HaftKhabisStringBundle,
) {
    val winner = players.getOrNull(summary.winnerSeat)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("haft_khabis_past_round_card_${summary.roundNumber}"),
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
                        "دور ${strings.digits(summary.roundNumber)} · برنده: ${winner?.name ?: ""}"
                    } else {
                        "Round ${summary.roundNumber} · Won by ${winner?.name ?: ""}"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
                if (summary.maxSevenStackReached >= 4) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HaftKhabisPalette.SevenPenaltyBg,
                        border = BorderStroke(1.dp, HaftKhabisPalette.SevenPenaltyAccent),
                    ) {
                        Text(
                            text = "7× +${strings.digits(summary.maxSevenStackReached)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = HaftKhabisPalette.SevenPenaltyAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f))
            players.forEach { p ->
                val penalty = summary.roundPenalties.getOrNull(p.seat) ?: 0
                val total = summary.totalsAfter.getOrNull(p.seat) ?: p.totalPoints
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "+${strings.digits(penalty)}  →  ${strings.digits(total)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (penalty == 0) HaftKhabisPalette.EightBonusAccent else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun HaftKhabisRoundSummaryDialog(
    state: HaftKhabisMatchState,
    summary: HaftKhabisRoundSummary,
    canAdvance: Boolean,
    strings: HaftKhabisStringBundle,
    onNextRound: () -> Unit,
) {
    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.6.dp, BurnishedGold),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("haft_khabis_round_summary_dialog"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (strings.isPersian) "پایان دور ${strings.digits(summary.roundNumber)}" else "Round ${summary.roundNumber} Complete",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                )
                HaftKhabisPastRoundCard(summary = summary, players = state.players, strings = strings)
                if (canAdvance) {
                    Button(
                        onClick = onNextRound,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("haft_khabis_next_round_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(strings.nextRound, fontWeight = FontWeight.Black)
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
fun HaftKhabisMatchOverDialog(
    state: HaftKhabisMatchState,
    strings: HaftKhabisStringBundle,
    onPlayAgain: (() -> Unit)?,
    onReturnToHall: () -> Unit,
) {
    val standings = remember(state.players) { state.standingsOrder() }
    val champion = state.playerAt(state.winnerSeat) ?: standings.firstOrNull()

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            tonalElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("haft_khabis_match_over_dialog"),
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
                    text = if (strings.isPersian) "قهرمان هفت خبیث!" else "Haft Khabis Champion!",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                )
                if (champion != null) {
                    Text(
                        text = if (state.rules.isPointsMode) {
                            if (strings.isPersian) {
                                "${champion.name} با کمترین امتیاز جریمه (${strings.digits(champion.totalPoints)}) پیروز شد"
                            } else {
                                "${champion.name} wins with the lowest score (${champion.totalPoints} pts)"
                            }
                        } else {
                            if (strings.isPersian) {
                                "${champion.name} تمام کارت‌های دستش را خالی کرد و برنده شد!"
                            } else {
                                "${champion.name} emptied their hand first to claim victory!"
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    standings.forEachIndexed { idx, player ->
                        HaftKhabisStandingRow(
                            rank = idx + 1,
                            player = player,
                            targetPoints = state.rules.targetPoints,
                            isPointsMode = state.rules.isPointsMode,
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
                                .testTag("haft_khabis_play_again_btn"),
                        ) {
                            Text(if (strings.isPersian) "بازی مجدد" else "Play Again", fontWeight = FontWeight.Black)
                        }
                    }
                    OutlinedButton(
                        onClick = onReturnToHall,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("haft_khabis_return_hall_btn"),
                    ) {
                        Text(if (strings.isPersian) "بازگشت به تالار" else "Return to Hall", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun HaftKhabisDeckStudioDialog(
    selectedDeck: ShelemDeckSkin,
    strings: HaftKhabisStringBundle,
    onSelectDeck: (ShelemDeckSkin) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.4.dp, BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 520.dp)
                .testTag("haft_khabis_deck_studio_dialog"),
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
fun HaftKhabisRulesCodexDialog(
    strings: HaftKhabisStringBundle,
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
                .testTag("haft_khabis_rules_codex_dialog"),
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
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("haft_khabis_rules_close_btn")) {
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
                    HaftKhabisRuleSection(
                        title = if (strings.isPersian) "۱. هدف بازی (۲ تا ۵ نفر)" else "1. Objective & Turn Play (2–5 Players)",
                        body = if (strings.isPersian) {
                            "هر بازیکن با ۷ کارت شروع می‌کند و اولین کارت روی میز یک کارت عادی است. در نوبت خود کارتی هم‌خال یا هم‌عدد با کارت بالای میز (یا سرباز حکم) بازی کنید؛ اگر ندارید یک کارت از دسته بکشید (اگر همان کارت قابل بازی بود می‌توانید فوراً بازی کنید). اولین نفری که دستش خالی شود برنده دور است!"
                        } else {
                            "Each player starts with 7 cards and a non-special starter card on the discard pile. Play a card matching the active suit or rank (or any wild Jack), or draw 1 card from the Stock (if playable, you may play it immediately or pass). First player to empty their hand wins the round!"
                        },
                    )
                    HaftKhabisRuleSection(
                        title = if (strings.isPersian) "۲. شش کارت قدرتمند هفت خبیث (قانون کلاسیک ایران)" else "2. Classic Iran 6 Special Cards",
                        body = if (strings.isPersian) {
                            "• ۷ (هفت خبیث): جریمه انباشتی +۲ (+۲ ← +۴ ← +۶ ← +۸)! نفر بعد باید ۷ بیندازد یا کل جریمه را بکشد.\n• ۲ (هدیه حریف): یکی از حریفان را انتخاب کنید تا ۱ کارت بکشد (در ۲ نفره خودکار روی رقیب).\n• ۸ (جایزه): یک حرکت جایزه هم‌خال یا ۸/سرباز (یا دکمه پایان جایزه).\n• ۱۰ (برعکس): جهت گردش میز را برعکس می‌کند (در ۲ نفره مثل پرش عمل می‌کند).\n• آس (A): نوبت نفر بعدی را می‌پراند.\n• سرباز (J): روی هر نوبت عادی حکم است و خال فعال را تغییر می‌دهد (روی جریمه ۷ قابل بازی نیست)."
                        } else {
                            "• 7 (Evil Seven): Stackable +2 draw penalty (+2 → +4 → +6 → +8)! Next player must counter with a 7 or draw the entire stack.\n• 2 (Target Gift): Pick any opponent to draw 1 card (auto-targets rival in 2P).\n• 8 (Bonus Play): Play an immediate follow-up of the same suit (or 8/J), or tap End Bonus.\n• 10 (Reverse): Flips turn direction (acts as Skip in 2P).\n• Ace (Skip): Skips the next player's turn.\n• Jack (Wild Suit): Playable on any non-penalty turn to pick the new active suit (♠ ♥ ♣ ♦)."
                        },
                    )
                    HaftKhabisRuleSection(
                        title = if (strings.isPersian) "۳. تک‌کارت! و مچ‌گیری (+۲)" else "3. Tak-Kart (Last Card!) & Catch (+2)",
                        body = if (strings.isPersian) {
                            "پیش از رسیدن به یک کارت (هنگام داشتن ۲ کارت) یا بلافاصله با ۱ کارت، دکمه «تک‌کارت!» را بزنید. اگر فراموش کنید، هر حریفی می‌تواند دکمه «مچ‌گیری!» را بزند و ۲ کارت جریمه به شما بدهد!"
                        } else {
                            "Tap 'Last Card!' (Tak-Kart!) when holding 2 cards before dropping to 1 (or while holding 1 card before rivals notice). If you forget, any opponent can tap 'Catch! (+2)' to force you to draw 2 penalty cards!"
                        },
                    )
                    HaftKhabisRuleSection(
                        title = if (strings.isPersian) "۴. حالت تک‌دور و حالت امتیازی (۱۰۰ / ۲۰۰)" else "4. Single Round & Points Modes (100 / 200)",
                        body = if (strings.isPersian) {
                            "در تنظیمات بین مسابقه سریع تک‌دور یا مسابقه چنددوری امتیازی (تا ۱۰۰ یا ۲۰۰ امتیاز) انتخاب کنید. در حالت امتیازی کارت‌های باقیمانده جریمه دارند: سرباز ۲۰، هفت ۱۵، آس/شاه/بی‌بی/۱۰/۸/۲ ده امتیاز و بقیه به اندازه عددشان. کمترین امتیاز کل برنده است!"
                        } else {
                            "Choose between Single-Round Quick Match or Multi-Round Points Mode (100 or 200 pt limit). In Points Mode, leftover cards score penalty points (Jack = 20, 7 = 15, A/K/Q/10/8/2 = 10, others = face value) and the lowest total score wins!"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun HaftKhabisRuleSection(title: String, body: String) {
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
fun HaftKhabisPrivacyHandoverOverlay(
    player: HaftKhabisPlayer,
    strings: HaftKhabisStringBundle,
    onRevealHand: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(HaftKhabisPalette.HandoverScrim)
            .clickable(onClick = onRevealHand)
            .testTag("haft_khabis_privacy_curtain"),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = HaftKhabisPalette.DockGlassBg,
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
                        contentColor = HaftKhabisPalette.EmeraldCarpetBase,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 50.dp)
                        .testTag("haft_khabis_reveal_hand_btn"),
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
