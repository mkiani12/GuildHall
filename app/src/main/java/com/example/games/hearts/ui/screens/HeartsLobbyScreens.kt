package com.example.games.hearts.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HeartsPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsRules
import com.example.games.hearts.model.HeartsSeatDraft
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.hearts.ui.components.HeartsRulesCodexDialog
import com.example.games.hearts.viewmodel.HeartsUiState
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin

/**
 * Unified GuildHall Pass-and-Play Lobby for 2–5 player Hearts Royal.
 */
@Composable
fun HeartsPassAndPlayLobbyScreen(
    uiState: HeartsUiState,
    onSelectPlayerCount: (Int) -> Unit = {},
    onSelectTargetScore: (Int) -> Unit,
    onSetJackOfDiamondsBonus: (Boolean) -> Unit,
    onSelectBotDifficulty: (HeartsDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSelectSeatDifficulty: (Int, HeartsDifficulty) -> Unit,
    onResumeSavedMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HeartsStringBundle(appStrings.isPersian) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val seatCount = uiState.playerCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHeartsSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی نوبتی و هوش مصنوعی (۲ تا ۵ نفر)" else "Pass & Play · Smart Bots (2–5P)",
        leadingIcon = Icons.Default.Favorite,
        backTestTag = "hearts_pass_lobby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "${strings.digits(seatCount)} نفره" else "${seatCount}P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "hearts_lobby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "hearts_lobby_rules_btn",
        rootTestTag = "hearts_pass_lobby_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = if (strings.isPersian) {
                    "${strings.digits(seatCount)} نفره انفرادی · کمترین امتیاز"
                } else {
                    "${seatCount}P Individual · Lowest Wins"
                },
                rightSummary = if (strings.isPersian) "هدف ${strings.digits(uiState.rules.targetScore)} امتیاز" else "Target ${uiState.rules.targetScore} pts",
                ctaLabel = if (strings.isPersian) "شروع بازی هارتس" else "Start Hearts Match",
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size in HeartsMatchState.MIN_PLAYERS..HeartsMatchState.MAX_PLAYERS,
                ctaTestTag = "hearts_pass_start_btn",
                onCtaClick = onStartMatch,
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            uiState.savedLocalMatch?.let { saved ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ImperialJade.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, ImperialJade.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hearts_resume_saved_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null, tint = ImperialJade)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (strings.isPersian) "ادامه بازی ذخیره‌شده" else "Resume Saved Hearts Match",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            )
                            Text(
                                text = if (strings.isPersian) saved.progressFa else saved.progressEn,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = onResumeSavedMatch,
                            modifier = Modifier.testTag("hearts_resume_saved_btn"),
                        ) {
                            Text(if (strings.isPersian) "ادامه" else "Resume", fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = onDiscardSavedMatch,
                            modifier = Modifier.testTag("hearts_discard_saved_btn"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = if (strings.isPersian) "حذف" else "Discard")
                        }
                    }
                }
            }

            GuildLobbySettingsSummaryCard(
                title = if (strings.isPersian) "تنظیمات و قواعد میز هارتس" else "Hearts Match Settings",
                subtitle = if (strings.isPersian) {
                    "پاس چپ/راست/روبه‌رو/نگه‌داری · تسخیر ماه انتخابی"
                } else {
                    "L–R–Across–Hold pass · Interactive Shoot the Moon"
                },
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "hearts_lobby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            GuildMenuSectionHeader(
                title = if (strings.isPersian) "تعداد بازیکنان میز (۲ تا ۵ نفر)" else "TABLE SIZE (2–5 PLAYERS)",
                icon = Icons.Default.Person,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeartsRules.PLAYER_COUNT_CHOICES.forEach { count ->
                    FilterChip(
                        selected = seatCount == count,
                        onClick = { onSelectPlayerCount(count) },
                        label = {
                            Text(
                                text = if (strings.isPersian) "${strings.digits(count)} نفر" else "${count}P",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hearts_player_count_$count"),
                    )
                }
            }

            GuildMenuSectionHeader(
                title = if (strings.isPersian) "سطح هوش مصنوعی ربات‌ها" else "BOT DIFFICULTY",
                icon = Icons.Default.SmartToy,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeartsDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = uiState.botDifficulty == diff,
                        onClick = { onSelectBotDifficulty(diff) },
                        label = {
                            Text(
                                text = strings.difficultyLabel(diff),
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hearts_lobby_bot_diff_${diff.name.lowercase()}"),
                    )
                }
            }

            GuildMenuSectionHeader(
                title = if (strings.isPersian) {
                    "${strings.digits(seatCount)} صندلی میز هارتس"
                } else {
                    "$seatCount INDIVIDUAL HEARTS SEATS"
                },
                icon = Icons.Default.Person,
            )

            uiState.passAndPlaySeats.forEachIndexed { index, seat ->
                HeartsSeatDraftRow(
                    seatIndex = index,
                    seatCount = seatCount,
                    seat = seat,
                    strings = strings,
                    onUpdateName = { onUpdateSeatName(index, it) },
                    onToggleBot = { onToggleSeatBot(index) },
                    onSelectDifficulty = { onSelectSeatDifficulty(index, it) },
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    if (showSettingsSheet) {
        HeartsMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = false,
            onSelectPlayerCount = onSelectPlayerCount,
            onSelectTargetScore = onSelectTargetScore,
            onSetJackOfDiamondsBonus = onSetJackOfDiamondsBonus,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = {},
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HeartsRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun HeartsSeatDraftRow(
    seatIndex: Int,
    seatCount: Int,
    seat: HeartsSeatDraft,
    strings: HeartsStringBundle,
    onUpdateName: (String) -> Unit,
    onToggleBot: () -> Unit,
    onSelectDifficulty: (HeartsDifficulty) -> Unit,
) {
    val seatLabels = when (seatCount) {
        2 -> if (strings.isPersian) listOf("جنوب (شما)", "شمال (حریف)") else listOf("South (You)", "North (Rival)")
        3 -> if (strings.isPersian) listOf("جنوب (شما)", "شمال شرقی", "شمال غربی") else listOf("South (You)", "North-East", "North-West")
        5 -> if (strings.isPersian) listOf("جنوب (شما)", "شرق", "شمال شرقی", "شمال غربی", "غرب") else listOf("South (You)", "East", "North-East", "North-West", "West")
        else -> if (strings.isPersian) listOf("جنوب (شما)", "شرق", "شمال", "غرب") else listOf("South (You)", "East", "North", "West")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hearts_seat_row_$seatIndex"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = seat.avatarId,
                    ringColor = if (seatIndex == 0) BurnishedGold else ImperialJade,
                    size = 38.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = seatLabels.getOrElse(seatIndex) { "Seat ${seatIndex + 1}" },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BurnishedGold,
                    )
                    if (seatIndex == 0) {
                        Text(
                            text = seat.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    } else {
                        OutlinedTextField(
                            value = seat.name,
                            onValueChange = onUpdateName,
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
                if (seatIndex > 0) {
                    FilterChip(
                        selected = seat.isBot,
                        onClick = onToggleBot,
                        label = { Text(if (seat.isBot) (if (strings.isPersian) "ربات" else "Bot") else (if (strings.isPersian) "انسان" else "Human")) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("hearts_seat_bot_toggle_$seatIndex"),
                    )
                }
            }

            if (seatIndex > 0 && seat.isBot) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    HeartsDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = seat.difficulty == diff,
                            onClick = { onSelectDifficulty(diff) },
                            label = { Text(strings.difficultyLabel(diff)) },
                        )
                    }
                }
            }
        }
    }
}

/**
 * Nearby Local P2P Lobby for 4-player Hearts Royal.
 */
@Composable
fun HeartsNearbyLobbyScreen(
    uiState: HeartsUiState,
    nearbyState: NearbyConnectionUiState,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (String, String, String?) -> Unit,
    onStopNearby: () -> Unit,
    onSelectPlayerCount: (Int) -> Unit = {},
    onSelectTargetScore: (Int) -> Unit,
    onSetJackOfDiamondsBonus: (Boolean) -> Unit,
    onSelectBotDifficulty: (HeartsDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleVoiceChat: (Boolean) -> Unit,
    onStartNearbyMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HeartsStringBundle(appStrings.isPersian) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    val seatCount = uiState.playerCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHeartsSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی محلی نزدیک (۲ تا ۵ نفر)" else "Nearby Local P2P Table (2–5P)",
        leadingIcon = Icons.Default.BluetoothConnected,
        backTestTag = "hearts_nearby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "${strings.digits(seatCount)} نفره" else "${seatCount}P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "hearts_nearby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "hearts_nearby_rules_btn",
        rootTestTag = "hearts_nearby_lobby_screen",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = if (strings.isPersian) {
                        "${strings.digits(uiState.nearbyRoster.size + 1)} بازیکن متصل (تکمیل تا ${strings.digits(seatCount)} نفر با ربات)"
                    } else {
                        "${uiState.nearbyRoster.size + 1} human(s) · bots fill to $seatCount"
                    },
                    rightSummary = if (strings.isPersian) "هدف ${strings.digits(uiState.rules.targetScore)}" else "Goal ${uiState.rules.targetScore}",
                    ctaLabel = if (strings.isPersian) "شروع میز هارتس" else "Start Hearts Table",
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaEnabled = true,
                    ctaTestTag = "hearts_nearby_start_btn",
                    onCtaClick = onStartNearbyMatch,
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GuildLobbySettingsSummaryCard(
                title = if (strings.isPersian) "تنظیمات میز هارتس" else "Hearts Table Rules",
                subtitle = if (strings.isPersian) "میزبان قوانین میز را تعیین می‌کند" else "Host rules sync automatically to all seated players",
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "hearts_nearby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onHostTable,
                    enabled = nearbyState.role != NearbyRole.HOST,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hearts_nearby_host_btn"),
                ) {
                    Text(if (strings.isPersian) "ایجاد میز" else "Host Table", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onScanTables,
                    enabled = nearbyState.role != NearbyRole.GUEST,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hearts_nearby_scan_btn"),
                ) {
                    Text(if (strings.isPersian) "جستجوی میز" else "Scan Tables", fontWeight = FontWeight.Bold)
                }
            }

            if (nearbyState.role != NearbyRole.IDLE) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = nearbyState.statusMessage.ifBlank {
                                if (nearbyState.role == NearbyRole.HOST) {
                                    if (strings.isPersian) "میز آماده پیوستن بازیکنان نزدیک..." else "Advertising Hearts table nearby..."
                                } else {
                                    if (strings.isPersian) "در حال جستجوی میزهای هارتس..." else "Scanning for nearby Hearts tables..."
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = onStopNearby) {
                            Text(if (strings.isPersian) "توقف" else "Stop")
                        }
                    }
                }
            }

            if (nearbyState.discoveredTables.isNotEmpty()) {
                GuildMenuSectionHeader(
                    title = if (strings.isPersian) "میزهای یافت‌شده" else "DISCOVERED TABLES",
                    icon = Icons.Default.BluetoothConnected,
                )
                nearbyState.discoveredTables.forEach { table ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(table.tableName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(table.endpointId, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = { onConnectTable(table.endpointId, table.tableName, table.hostPlayerId) }) {
                                Text(if (strings.isPersian) "اتصال" else "Join")
                            }
                        }
                    }
                }
            }

            if (uiState.nearbyRoster.isNotEmpty()) {
                GuildMenuSectionHeader(
                    title = if (strings.isPersian) "بازیکنان متصل" else "CONNECTED PLAYERS",
                    icon = Icons.Default.Person,
                )
                uiState.nearbyRoster.forEach { seat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = BurnishedGold,
                                size = 32.dp,
                            )
                            Text(seat.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        HeartsMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = true,
            onSelectPlayerCount = onSelectPlayerCount,
            onSelectTargetScore = onSelectTargetScore,
            onSetJackOfDiamondsBonus = onSetJackOfDiamondsBonus,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = onToggleVoiceChat,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HeartsRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

/**
 * Interactive 5-step Hearts Royal Tutorial.
 */
@Composable
fun HeartsTutorialScreen(
    onPlayNow: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HeartsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var step by remember { mutableIntStateOf(0) }

    val lessons = remember(strings.isPersian) {
        if (strings.isPersian) {
            listOf(
                Triple("۱. هارتس ۲ تا ۵ نفره · کمترین امتیاز برنده است", "از کارت‌های جریمه فرار کنید!", "هر کارت دل (♥) معادل ۱+ امتیاز و بی‌بی پیک (Q♠) معادل ۱۳+ امتیاز جریمه دارد. هارتس از ۲ نفره (با دسته ۲۶ کارتی کشیدنی) تا ۵ نفره قابل بازی است و کمترین امتیاز کل برنده می‌شود."),
                Triple("۲. چرخه پاس دادن ۳ کارت", "چپ ← راست → روبه‌رو ↑ نگه‌داری", "ابتدای هر دست ۳ کارت خطرناک را هم‌زمان پاس دهید. در ۲ نفره پاس روبه‌رو و نگه‌داری یک‌درمیان انجام می‌شود؛ در ۳ نفره چپ-راست-نگه‌داری و در ۴ و ۵ نفره چرخه کامل ۴ مرحله‌ای."),
                Triple("۳. قفل شروع دل و شکستن دل (♥)", "تا دل نشکند، شروع دست با دل ممنوع است!", "تا زمانی که نخستین کارت دل روی میز بازی نشود و افکت شکستن دل رخ ندهد، هیچ بازیکنی اجازه ندارد دست جدیدی را با کارت دل شروع کند (مگر تمام دستش دل باشد)."),
                Triple("۴. سرباز خشت (۱۰− اختیاری)", "پاداش ویژه در تنظیمات مسابقه", "با فعال کردن گزینه سرباز خشت در تنظیمات، هر بازیکنی که کارت سرباز خشت (J♦) را ببرد ۱۰ امتیاز از جریمه آن دست خود کم می‌کند!"),
                Triple("۵. تسخیر ماه (Shoot the Moon)", "همه ۲۶ امتیاز را بگیرید و ورق را برگردانید!", "اگر تمام ۱۳ کارت دل و بی‌بی پیک را یک‌جا بگیرید، ماه را تسخیر می‌کنید و می‌توانید بین ۲۶+ امتیاز برای همه رقبا یا ۲۶− امتیاز از خودتان انتخاب کنید."),
            )
        } else {
            listOf(
                Triple("1. 2–5 Player Hearts · Lowest Score Wins", "Dodge penalty cards!", "Every Heart (♥) costs +1 point and the Queen of Spades (Q♠) costs +13 points. Play 2-player (13 cards each + 26-card Draw Stock), 3P, 4P, or 5P — the lowest total score wins!"),
                Triple("2. Simultaneous 3-Card Passing", "Left ← Right → Across ↑ Hold", "Pass 3 dangerous cards before trick play. 2P alternates Swap/Hold, 3P rotates Left/Right/Hold, and 4P–5P follow the classic Left → Right → Across → Hold cycle."),
                Triple("3. Strict Unbroken-Heart Lock & Shatter", "Hearts cannot lead until broken!", "Until a Heart is discarded off-suit and triggers the Hearts Broken shatter animation, no player may start a trick by leading a Heart (unless their hand contains only Hearts)."),
                Triple("4. Optional Jack of Diamonds (-10)", "Omnibus Bonus Variant", "Toggle the Jack of Diamonds (-10) variant in Match Settings to add an exciting tug-of-war: whoever captures J♦ subtracts 10 points from their hand score!"),
                Triple("5. Shooting the Moon", "Sweep all 26 penalty points!", "Capture all 13 Hearts plus the Queen of Spades in one hand to Shoot the Moon! You immediately choose to inflict +26 points on all rivals OR subtract 26 points from your own score."),
            )
        }
    }

    val (lessonTitle, lessonHighlight, lessonBody) = lessons[step.coerceIn(0, lessons.lastIndex)]

    GuildLobbyScaffold(
        title = if (strings.isPersian) "آموزش هارتس" else "Hearts Tutorial",
        subtitle = "${strings.digits(step + 1)} / ${strings.digits(lessons.size)}",
        leadingIcon = Icons.Default.School,
        backTestTag = "hearts_tutorial_back_btn",
        onBack = onBack,
        rootTestTag = "hearts_tutorial_screen",
        bottomBar = {
            Surface(
                tonalElevation = 6.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            if (step > 0) step-- else onBack()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hearts_tutorial_prev_btn"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (step > 0) (if (strings.isPersian) "قبلی" else "Previous") else (if (strings.isPersian) "بازگشت" else "Back"))
                    }

                    Button(
                        onClick = {
                            haptics.cardTap()
                            if (step < lessons.lastIndex) step++ else onPlayNow()
                        },
                        modifier = Modifier
                            .weight(1.3f)
                            .heightIn(min = 48.dp)
                            .testTag("hearts_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (step < lessons.lastIndex) {
                                if (strings.isPersian) "مرحله بعد" else "Next"
                            } else {
                                if (strings.isPersian) "ورود به میز هارتس" else "Play Hearts Now"
                            },
                            fontWeight = FontWeight.Black,
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = if (step < lessons.lastIndex) Icons.AutoMirrored.Filled.ArrowForward else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = lessonTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = HeartsPalette.HeartsBrokenBg,
                        border = BorderStroke(1.dp, HeartsPalette.HeartsBrokenAccent),
                    ) {
                        Text(
                            text = lessonHighlight,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HeartsPalette.PassSelectGold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Text(
                        text = lessonBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun HeartsMatchSettingsModal(
    uiState: HeartsUiState,
    strings: HeartsStringBundle,
    showNearbyVoiceToggle: Boolean,
    onSelectPlayerCount: (Int) -> Unit = {},
    onSelectTargetScore: (Int) -> Unit,
    onSetJackOfDiamondsBonus: (Boolean) -> Unit,
    onSelectBotDifficulty: (HeartsDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    GuildMatchSettingsSheet(
        title = if (strings.isPersian) "تنظیمات مسابقه هارتس" else "Hearts Match Settings",
        subtitle = if (strings.isPersian) "تعداد بازیکن (۲–۵)، سقف امتیاز و سرباز خشت" else "Players (2–5P), target score, Omnibus J♦ & bots",
        onDismiss = onDismiss,
        sheetTestTag = "hearts_match_settings_sheet",
    ) {
        // 0. Player Count (2P / 3P / 4P / 5P)
        Text(
            text = if (strings.isPersian) "تعداد بازیکنان میز" else "Number of Players",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeartsRules.PLAYER_COUNT_CHOICES.forEach { count ->
                FilterChip(
                    selected = uiState.playerCount == count,
                    onClick = { onSelectPlayerCount(count) },
                    label = {
                        Text(
                            text = if (strings.isPersian) "${strings.digits(count)} نفر" else "${count}P",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    modifier = Modifier.testTag("hearts_settings_players_$count"),
                )
            }
        }

        // 1. Target Score (50 / 75 / 100)
        Text(
            text = if (strings.isPersian) "سقف امتیاز پایان بازی (کمترین امتیاز برنده است)" else "Match Target Score (Lowest Score Wins)",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeartsRules.TARGET_SCORE_CHOICES.forEach { score ->
                FilterChip(
                    selected = uiState.targetScore == score,
                    onClick = { onSelectTargetScore(score) },
                    label = { Text("${strings.digits(score)} ${if (strings.isPersian) "امتیاز" else "pts"}", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("hearts_target_$score"),
                )
            }
        }

        // 2. Optional Jack of Diamonds (-10) Omnibus Variant
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (strings.isPersian) "سرباز خشت (J♦ = ۱۰− امتیاز)" else "Jack of Diamonds Bonus (J♦ = -10 pts)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = if (strings.isPersian) {
                            "قانون محبوب اُمنیباس: گرفتن سرباز خشت ۱۰ امتیاز از جریمه کم می‌کند."
                        } else {
                            "Classic Omnibus variant: capturing the Jack of Diamonds subtracts 10 points."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.jackOfDiamondsBonus,
                    onCheckedChange = onSetJackOfDiamondsBonus,
                    modifier = Modifier.testTag("hearts_jack_diamonds_switch"),
                )
            }
        }

        // 3. Bot Difficulty
        Text(
            text = if (strings.isPersian) "سطح هوش مصنوعی ربات‌ها" else "Smart Bot Difficulty",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HeartsDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = uiState.botDifficulty == diff,
                    onClick = { onSelectBotDifficulty(diff) },
                    label = { Text(strings.difficultyLabel(diff)) },
                    modifier = Modifier.testTag("hearts_bot_diff_${diff.name.lowercase()}"),
                )
            }
        }

        // 4. Deck Finish
        Text(
            text = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShelemDeckSkin.entries.forEach { skin ->
                FilterChip(
                    selected = uiState.deckSkin.storageKey == skin.storageKey,
                    onClick = { onSelectDeckSkin(skin) },
                    label = { Text(skin.title(strings.isPersian), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }
        }

        if (showNearbyVoiceToggle) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (strings.isPersian) "گفتگوی صوتی محلی" else "Nearby Voice Chat",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    Switch(
                        checked = uiState.nearbyVoiceChatEnabled,
                        onCheckedChange = onToggleNearbyVoice,
                    )
                }
            }
        }
    }
}

private fun buildHeartsSummaryPills(
    rules: HeartsRules,
    deckSkin: ShelemDeckSkin,
    strings: HeartsStringBundle,
): List<String> = buildList {
    add(if (strings.isPersian) "${strings.digits(rules.playerCount)} نفره" else "${rules.playerCount}P")
    add(if (strings.isPersian) "سقف ${strings.digits(rules.targetScore)}" else "Goal ${rules.targetScore} pts")
    add(
        if (rules.jackOfDiamondsBonus) {
            if (strings.isPersian) "سرباز خشت ۱۰−" else "J♦ -10 ON"
        } else {
            if (strings.isPersian) "کلاسیک" else "Classic Scoring"
        },
    )
    add(strings.difficultyLabel(rules.botDifficulty))
    add(deckSkin.title(strings.isPersian))
}
