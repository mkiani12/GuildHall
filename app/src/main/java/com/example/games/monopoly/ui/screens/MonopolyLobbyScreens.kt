package com.example.games.monopoly.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Button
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.theme.MonopolyPalette
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.games.monopoly.model.MonopolyBotDifficulty
import com.example.games.monopoly.model.MonopolyMatchConfig
import com.example.games.monopoly.ui.MonopolyStrings
import com.example.games.monopoly.ui.components.MonopolyRulesDialog
import com.example.games.monopoly.viewmodel.MonopolyUiState

/**
 * Unified GuildHall Pass-and-Play Lobby for 2–6 player Monopoly Classic.
 */
@Composable
fun MonopolyPassAndPlayLobbyScreen(
    uiState: MonopolyUiState,
    onSelectPlayerCount: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onCycleSeatToken: (Int) -> Unit,
    onSetAuctionsEnabled: (Boolean) -> Unit,
    onSetFreeParkingJackpotEnabled: (Boolean) -> Unit,
    onSetDoubleGoBonusEnabled: (Boolean) -> Unit,
    onSetBotDifficulty: (MonopolyBotDifficulty) -> Unit,
    onResumeSavedMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val haptics = rememberBoardHaptics()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val seatCount = uiState.playerCount.coerceIn(2, 6)
    val summaryPills = remember(uiState.config, isPersian) {
        buildMonopolySummaryPills(uiState.config, isPersian)
    }

    GuildLobbyScaffold(
        title = MonopolyStrings.gameTitle(isPersian),
        subtitle = if (isPersian) "آتلانتیک سیتی · بازی نوبتی و ربات (۲ تا ۶ نفر)" else "Atlantic City · Pass & Play (2–6P)",
        leadingIcon = Icons.Default.AccountBalance,
        backTestTag = "monopoly_pass_lobby_back_btn",
        onBack = onBack,
        badgeText = if (isPersian) "$seatCount نفره" else "${seatCount}P",
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        settingsTestTag = "monopoly_lobby_settings_btn",
        onOpenRules = {
            haptics.cardTap()
            showRulesDialog = true
        },
        rulesTestTag = "monopoly_lobby_rules_btn",
        rootTestTag = "monopoly_pass_lobby_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = if (isPersian) "$seatCount بازیکن · ۱۵۰۰ دلار شروع" else "${seatCount}P · $1,500 Starting Cash",
                rightSummary = if (uiState.config.auctionsEnabled) {
                    if (isPersian) "مزایده فعال" else "Auctions ON"
                } else {
                    if (isPersian) "مزایده خاموش" else "Auctions OFF"
                },
                ctaLabel = if (isPersian) "شروع مونوپولی کلاسیک" else "Start Monopoly Classic",
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size in 2..6,
                ctaTestTag = "monopoly_pass_start_btn",
                onCtaClick = {
                    haptics.milestoneConfirm()
                    onStartMatch()
                },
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
                    border = BorderStroke(1.3.dp, ImperialJade.copy(alpha = 0.78f)),
                    modifier = Modifier.fillMaxWidth().testTag("monopoly_resume_saved_banner"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        GildedCornerOrnamentCanvas(
                            color = BurnishedGold.copy(alpha = 0.45f),
                            inset = 6.dp,
                            armLength = 10.dp,
                            modifier = Modifier.matchParentSize(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = ImperialJade)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "ادامه بازی ذخیره‌شده" else "Resume Saved Match",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                                )
                                Text(
                                    text = if (isPersian) saved.progressFa else saved.progressEn,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onResumeSavedMatch()
                                },
                                modifier = Modifier.heightIn(min = 48.dp).testTag("monopoly_resume_saved_btn"),
                            ) {
                                Text(if (isPersian) "ادامه" else "Resume", fontWeight = FontWeight.Bold)
                            }
                            IconButton(
                                onClick = {
                                    haptics.tradeRejected()
                                    onDiscardSavedMatch()
                                },
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = if (isPersian) "حذف بازی ذخیره‌شده" else "Discard saved match",
                                )
                            }
                        }
                    }
                }
            }

            GuildLobbySettingsSummaryCard(
                title = if (isPersian) "تنظیمات و قوانین آتلانتیک سیتی" else "Atlantic City Match Settings",
                summaryPills = summaryPills,
                customizeLabel = if (isPersian) "ویرایش" else "Customize",
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "monopoly_lobby_settings_summary",
            )

            // Player count chips (2..6)
            GuildMenuSectionHeader(
                title = if (isPersian) "تعداد بازیکنان" else "Table Size",
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                for (count in 2..6) {
                    FilterChip(
                        selected = seatCount == count,
                        onClick = {
                            haptics.cardTap()
                            onSelectPlayerCount(count)
                        },
                        label = { Text(if (isPersian) "$count نفر" else "${count}P", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_seat_count_$count"),
                    )
                }
            }

            // Player seats
            GuildMenuSectionHeader(
                title = if (isPersian) "صندلی‌ها و مهره‌های طلایی" else "Players & Gilded Tokens",
            )
            uiState.passAndPlaySeats.take(seatCount).forEachIndexed { idx, seat ->
                val seatColor = MonopolyPalette.seatColor(idx)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, seatColor.copy(alpha = 0.72f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = seat.avatarId,
                            ringColor = seatColor,
                            size = 38.dp,
                            isBot = seat.isBot,
                        )
                        OutlinedTextField(
                            value = seat.name,
                            onValueChange = { onUpdateSeatName(idx, it) },
                            singleLine = true,
                            label = {
                                Text(
                                    if (idx == 0) (if (isPersian) "شما" else "You")
                                    else (if (isPersian) "صندلی ${idx + 1}" else "Seat ${idx + 1}"),
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onCycleSeatToken(idx)
                            },
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(seat.token.symbol, fontSize = 18.sp)
                        }
                        if (idx > 0) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onToggleSeatBot(idx)
                                },
                            ) {
                                Icon(
                                    imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                    contentDescription = if (seat.isBot) "Bot" else "Human",
                                    tint = if (seat.isBot) BurnishedGold else ImperialJade,
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (showSettingsSheet) {
        MonopolyMatchSettingsModal(
            config = uiState.config,
            isPersian = isPersian,
            onSetAuctionsEnabled = onSetAuctionsEnabled,
            onSetFreeParkingJackpotEnabled = onSetFreeParkingJackpotEnabled,
            onSetDoubleGoBonusEnabled = onSetDoubleGoBonusEnabled,
            onSetBotDifficulty = onSetBotDifficulty,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        MonopolyRulesDialog(isPersian = isPersian, onDismiss = { showRulesDialog = false })
    }
}

/**
 * Unified GuildHall Nearby Local P2P Lobby for Monopoly Classic.
 */
@Composable
fun MonopolyNearbyLobbyScreen(
    uiState: MonopolyUiState,
    nearbyState: NearbyConnectionUiState,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (String, String, String?) -> Unit,
    onStopNearby: () -> Unit,
    onStartNearbyMatch: () -> Unit,
    onSetAuctionsEnabled: (Boolean) -> Unit,
    onSetFreeParkingJackpotEnabled: (Boolean) -> Unit,
    onSetDoubleGoBonusEnabled: (Boolean) -> Unit,
    onSetBotDifficulty: (MonopolyBotDifficulty) -> Unit,
    onBack: () -> Unit,
) {
    val isPersian = LocalAppStrings.current.isPersian
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    val summaryPills = remember(uiState.config, isPersian) {
        buildMonopolySummaryPills(uiState.config, isPersian)
    }

    GuildLobbyScaffold(
        title = MonopolyStrings.gameTitle(isPersian),
        subtitle = if (isPersian) "بازی نزدیک بدون اینترنت (بلوتوث / وای‌فای)" else "Nearby Local Table (Offline P2P)",
        leadingIcon = Icons.Default.BluetoothConnected,
        backTestTag = "monopoly_nearby_lobby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "monopoly_nearby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rootTestTag = "monopoly_nearby_lobby_screen",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = if (isPersian) "${uiState.nearbyRoster.size + 1} متصل (بقیه ربات)" else "${uiState.nearbyRoster.size + 1} Connected (Bots fill empty)",
                    rightSummary = if (isPersian) "میزبان" else "Host",
                    ctaLabel = if (isPersian) "شروع میز نزدیک" else "Launch Nearby Match",
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "monopoly_nearby_start_btn",
                    onCtaClick = onStartNearbyMatch,
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            GuildLobbySettingsSummaryCard(
                title = if (isPersian) "تنظیمات مسابقه" else "Match Settings",
                summaryPills = summaryPills,
                customizeLabel = if (isPersian) "تنظیم" else "Edit",
                onClick = { showSettingsSheet = true },
            )

            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = isPersian,
                testTagPrefix = "monopoly_nearby_permission",
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { nearbyPermissionGate.runWithPermissions { onHostTable() } },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_nearby_host_btn"),
                ) {
                    Text(if (isPersian) "ساخت میز" else "Host Table", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { nearbyPermissionGate.runWithPermissions { onScanTables() } },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_nearby_scan_btn"),
                ) {
                    Text(if (isPersian) "جستجوی میز" else "Join Table", fontWeight = FontWeight.Bold)
                }
            }

            if (nearbyState.statusMessage.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = nearbyState.statusMessage,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (nearbyState.discoveredTables.isNotEmpty()) {
                GuildMenuSectionHeader(title = if (isPersian) "میزهای یافت‌شده" else "Discovered Tables")
                nearbyState.discoveredTables.forEach { table ->
                    Surface(
                        onClick = {
                            nearbyPermissionGate.runWithPermissions {
                                onConnectTable(table.endpointId, table.tableName, table.hostPlayerId)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(table.tableName, fontWeight = FontWeight.Bold)
                            Text(if (isPersian) "اتصال" else "Connect", color = ImperialJade, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }

            if (uiState.nearbyRoster.isNotEmpty()) {
                GuildMenuSectionHeader(title = if (isPersian) "بازیکنان متصل" else "Seated Players")
                uiState.nearbyRoster.forEach { seat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, ImperialJade.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = MonopolyPalette.seatColor(seat.colorIndex),
                                size = 28.dp,
                            )
                            Text(seat.name, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        MonopolyMatchSettingsModal(
            config = uiState.config,
            isPersian = isPersian,
            onSetAuctionsEnabled = onSetAuctionsEnabled,
            onSetFreeParkingJackpotEnabled = onSetFreeParkingJackpotEnabled,
            onSetDoubleGoBonusEnabled = onSetDoubleGoBonusEnabled,
            onSetBotDifficulty = onSetBotDifficulty,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        MonopolyRulesDialog(isPersian = isPersian, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun MonopolyMatchSettingsModal(
    config: MonopolyMatchConfig,
    isPersian: Boolean,
    onSetAuctionsEnabled: (Boolean) -> Unit,
    onSetFreeParkingJackpotEnabled: (Boolean) -> Unit,
    onSetDoubleGoBonusEnabled: (Boolean) -> Unit,
    onSetBotDifficulty: (MonopolyBotDifficulty) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildMatchSettingsSheet(
        title = if (isPersian) "تنظیمات مونوپولی کلاسیک" else "Monopoly Classic Settings",
        subtitle = if (isPersian) "قوانین رسمی و اختیاری تخته آتلانتیک سیتی" else "Official & house rules for Atlantic City",
        onDismiss = onDismiss,
        sheetTestTag = "monopoly_match_settings_sheet",
    ) {
        SettingsToggleRow(
            title = MonopolyStrings.settingAuctionsTitle(isPersian),
            subtitle = MonopolyStrings.settingAuctionsDesc(isPersian),
            checked = config.auctionsEnabled,
            onCheckedChange = {
                haptics.cardTap()
                onSetAuctionsEnabled(it)
            },
            testTag = "monopoly_toggle_auctions",
        )
        SettingsToggleRow(
            title = MonopolyStrings.settingFreeParkingTitle(isPersian),
            subtitle = MonopolyStrings.settingFreeParkingDesc(isPersian),
            checked = config.freeParkingJackpotEnabled,
            onCheckedChange = {
                haptics.cardTap()
                onSetFreeParkingJackpotEnabled(it)
            },
            testTag = "monopoly_toggle_free_parking",
        )
        SettingsToggleRow(
            title = MonopolyStrings.settingDoubleGoTitle(isPersian),
            subtitle = MonopolyStrings.settingDoubleGoDesc(isPersian),
            checked = config.doubleGoBonusEnabled,
            onCheckedChange = {
                haptics.cardTap()
                onSetDoubleGoBonusEnabled(it)
            },
            testTag = "monopoly_toggle_double_go",
        )

        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isPersian) "سطح هوش مصنوعی ربات" else "Smart Bot Difficulty",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val activeDiff = config.botDifficultyEnum()
            for (diff in MonopolyBotDifficulty.entries) {
                val label = when (diff) {
                    MonopolyBotDifficulty.CASUAL -> if (isPersian) "آسان" else "Casual"
                    MonopolyBotDifficulty.STRATEGIC -> if (isPersian) "راهبردی" else "Strategic"
                    MonopolyBotDifficulty.TYCOON -> if (isPersian) "سرمایه‌دار" else "Tycoon"
                }
                FilterChip(
                    selected = activeDiff == diff,
                    onClick = {
                        haptics.cardTap()
                        onSetBotDifficulty(diff)
                    },
                    label = { Text(label, fontWeight = FontWeight.Bold) },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

fun buildMonopolySummaryPills(config: MonopolyMatchConfig, isPersian: Boolean): List<String> = buildList {
    add(if (isPersian) "آتلانتیک سیتی" else "Atlantic City")
    add(
        if (config.auctionsEnabled) (if (isPersian) "مزایده: فعال" else "Auctions: ON")
        else (if (isPersian) "مزایده: خاموش" else "Auctions: OFF"),
    )
    add(
        if (config.freeParkingJackpotEnabled) (if (isPersian) "صندوق پارکینگ: فعال" else "Free Parking Pot: ON")
        else (if (isPersian) "صندوق پارکینگ: خاموش" else "Free Parking Pot: OFF"),
    )
    if (config.doubleGoBonusEnabled) {
        add(if (isPersian) "شروع دوبرابر ($400)" else "Double GO ($400)")
    }
    add(
        when (config.botDifficultyEnum()) {
            MonopolyBotDifficulty.CASUAL -> if (isPersian) "ربات: آسان" else "Bot: Casual"
            MonopolyBotDifficulty.STRATEGIC -> if (isPersian) "ربات: راهبردی" else "Bot: Strategic"
            MonopolyBotDifficulty.TYCOON -> if (isPersian) "ربات: سرمایه‌دار" else "Bot: Tycoon"
        },
    )
}
