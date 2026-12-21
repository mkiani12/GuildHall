package com.example.games.catan.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.CatanPalette
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.games.catan.model.CatanBoardPreset
import com.example.games.catan.model.CatanBotDifficulty
import com.example.games.catan.ui.CatanStrings
import com.example.games.catan.ui.components.CatanRulesDialog
import com.example.games.catan.viewmodel.CatanUiState

@Composable
fun CatanPassAndPlayLobbyScreen(
    uiState: CatanUiState,
    onBack: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSetBoardPreset: (CatanBoardPreset) -> Unit,
    onSetFriendlyRobber: (Boolean) -> Unit,
    onSetTargetVp: (Int) -> Unit,
    onSetBotDifficulty: (CatanBotDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onSetHarborMasterEnabled: (Boolean) -> Unit = {},
    onSetGoldHexesEnabled: (Boolean) -> Unit = {},
    onResumeSavedMatch: () -> Unit = {},
    onDiscardSavedMatch: () -> Unit = {},
) {
    val isPersian = LocalAppStrings.current.isPersian
    val haptics = rememberBoardHaptics()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    val summaryPills = buildList {
        if (uiState.playerCount >= 5) add(CatanStrings.extendedMapBadge(isPersian))
        add(CatanStrings.boardPresetLabel(uiState.rules.boardPreset, isPersian))
        add("${uiState.rules.targetVictoryPoints} ${CatanStrings.victoryPointsShort(isPersian)}")
        if (uiState.rules.friendlyRobber) add(CatanStrings.friendlyRobber(isPersian))
        if (uiState.rules.harborMasterEnabled) add(CatanStrings.harborMaster(isPersian))
        if (uiState.rules.goldHexesEnabled) add(CatanStrings.goldHexes(isPersian))
        add(CatanStrings.botDifficultyLabel(uiState.rules.botDifficulty, isPersian))
    }

    GuildLobbyScaffold(
        title = CatanStrings.title(isPersian),
        subtitle = if (isPersian) "نوبتی روی دستگاه · ۳ تا ۶ بازیکن" else "Pass & Play · 3–6 Settlers",
        leadingIcon = Icons.Default.Explore,
        backTestTag = "catan_pnp_back_btn",
        onBack = onBack,
        badgeText = "${uiState.playerCount}P",
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rootTestTag = "catan_pnp_lobby",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = "${uiState.playerCount} ${if (isPersian) "بازیکن" else "Settlers"}",
                rightSummary = "${uiState.rules.targetVictoryPoints} VP",
                ctaLabel = if (isPersian) "آغاز سفر به کاتان" else "Launch Catan Island",
                ctaIcon = Icons.Default.PlayArrow,
                ctaTestTag = "catan_start_pnp_btn",
                onCtaClick = {
                    haptics.milestoneConfirm()
                    onStartMatch()
                },
            )
        },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 0. Auto-Saved Local Match Resume Banner (matching Monopoly & other GuildHall lobbies)
            uiState.savedLocalMatch?.let { saved ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CatanPalette.PositiveEmerald.copy(alpha = 0.14f),
                    border = BorderStroke(1.3.dp, CatanPalette.PositiveEmerald.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catan_resume_saved_banner"),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        GildedCornerOrnamentCanvas(
                            color = CatanPalette.CompassGold.copy(alpha = 0.45f),
                            inset = 6.dp,
                            armLength = 10.dp,
                            modifier = Modifier.matchParentSize(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Default.Restore, contentDescription = null, tint = CatanPalette.PositiveEmerald)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "ادامه بازی ذخیره‌شده" else "Resume Saved Island",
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
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("catan_resume_saved_btn"),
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

            // 1. Canonical Compact Settings Summary Card
            GuildLobbySettingsSummaryCard(
                title = if (isPersian) "تنظیمات جزیره و قوانین" else "Island & Match Settings",
                summaryPills = summaryPills,
                customizeLabel = if (isPersian) "سفارشی‌سازی" else "Customize",
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "catan_pnp_settings_summary",
            )

            // 2. Player Count Selector (Classic 3-4P & Extended 30-Hex 5-6P)
            GuildMenuSectionHeader(
                title = if (isPersian) "تعداد مهاجران" else "Table Size",
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(3, 4, 5, 6).forEach { count ->
                    FilterChip(
                        selected = uiState.playerCount == count,
                        onClick = {
                            haptics.cardTap()
                            onSetPlayerCount(count)
                        },
                        label = {
                            Text(
                                text = if (isPersian) "$count نفر" else "${count}P",
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("catan_player_count_$count"),
                    )
                }
            }
            if (uiState.playerCount >= 5) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CatanPalette.CompassGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("catan_extended_map_badge"),
                ) {
                    Text(
                        text = CatanStrings.extendedMapBadge(isPersian),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = CatanPalette.CompassGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            // 3. Player Roster Seats
            GuildMenuSectionHeader(
                title = if (isPersian) "صندلی‌ها و رنگ مهره‌ها" else "Settlers & Piece Colors",
            )
            uiState.passAndPlaySeats.take(uiState.playerCount).forEachIndexed { idx, seat ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                    border = BorderStroke(1.2.dp, CatanPalette.playerPieceColor(idx).copy(alpha = 0.78f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = seat.avatarId,
                            ringColor = CatanPalette.playerPieceColor(idx),
                            size = 40.dp,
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
                        if (idx > 0) {
                            FilterChip(
                                selected = seat.isBot,
                                onClick = {
                                    haptics.cardTap()
                                    onToggleSeatBot(idx)
                                },
                                label = { Text(if (seat.isBot) (if (isPersian) "ربات" else "Bot") else (if (isPersian) "انسان" else "Human")) },
                                leadingIcon = if (seat.isBot) {
                                    { Icon(Icons.Default.SmartToy, contentDescription = null) }
                                } else null,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("catan_seat_bot_toggle_$idx"),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
    }

    if (showSettingsSheet) {
        CatanMatchSettingsSheet(
            uiState = uiState,
            isNearby = false,
            isPersian = isPersian,
            onSetBoardPreset = onSetBoardPreset,
            onSetFriendlyRobber = onSetFriendlyRobber,
            onSetHarborMasterEnabled = onSetHarborMasterEnabled,
            onSetGoldHexesEnabled = onSetGoldHexesEnabled,
            onSetTargetVp = onSetTargetVp,
            onSetBotDifficulty = onSetBotDifficulty,
            onSetVoiceEnabled = {},
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRules) {
        CatanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
fun CatanNearbyLobbyScreen(
    uiState: CatanUiState,
    nearbyState: NearbyConnectionUiState,
    onBack: () -> Unit,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (endpointId: String, name: String, hostId: String?) -> Unit,
    onStopNearby: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onSetBoardPreset: (CatanBoardPreset) -> Unit,
    onSetFriendlyRobber: (Boolean) -> Unit,
    onSetTargetVp: (Int) -> Unit,
    onSetBotDifficulty: (CatanBotDifficulty) -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onStartNearbyMatch: () -> Unit,
    onSetHarborMasterEnabled: (Boolean) -> Unit = {},
    onSetGoldHexesEnabled: (Boolean) -> Unit = {},
) {
    val isPersian = LocalAppStrings.current.isPersian
    val haptics = rememberBoardHaptics()
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }

    BackHandler {
        onStopNearby()
        onBack()
    }

    val summaryPills = buildList {
        if (uiState.playerCount >= 5) add(CatanStrings.extendedMapBadge(isPersian))
        add(CatanStrings.boardPresetLabel(uiState.rules.boardPreset, isPersian))
        add("${uiState.rules.targetVictoryPoints} ${CatanStrings.victoryPointsShort(isPersian)}")
        if (uiState.rules.friendlyRobber) add(CatanStrings.friendlyRobber(isPersian))
        if (uiState.rules.harborMasterEnabled) add(CatanStrings.harborMaster(isPersian))
        if (uiState.rules.goldHexesEnabled) add(CatanStrings.goldHexes(isPersian))
        add(if (uiState.nearbyVoiceChatEnabled) (if (isPersian) "بی‌سیم روشن" else "Voice ON") else (if (isPersian) "بی‌سیم خاموش" else "Voice OFF"))
    }

    GuildLobbyScaffold(
        title = CatanStrings.title(isPersian),
        subtitle = if (isPersian) "شبکه محلی Wi-Fi / بلوتوث" else "Nearby Local P2P Table",
        leadingIcon = Icons.Default.WifiTethering,
        backTestTag = "catan_nearby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        badgeText = "NEARBY",
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rootTestTag = "catan_nearby_lobby",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = "${uiState.nearbyRoster.size + 1}/${uiState.playerCount}",
                    rightSummary = "${uiState.rules.targetVictoryPoints} VP",
                    ctaLabel = if (isPersian) "شروع بازی محلی" else "Launch Nearby Island",
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "catan_start_nearby_btn",
                    onCtaClick = {
                        haptics.milestoneConfirm()
                        onStartNearbyMatch()
                    },
                )
            }
        },
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = isPersian,
                testTagPrefix = "catan_nearby_permission",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onHostTable() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("catan_nearby_host_btn"),
                ) {
                    Text(if (isPersian) "میزبان شوید" else "Host Table", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onScanTables() }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("catan_nearby_scan_btn"),
                ) {
                    Text(if (isPersian) "جستجوی میز" else "Scan Tables", fontWeight = FontWeight.Bold)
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

            if (nearbyState.role == NearbyRole.HOST) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(3, 4, 5, 6).forEach { count ->
                        FilterChip(
                            selected = uiState.playerCount == count,
                            onClick = {
                                haptics.cardTap()
                                onSetPlayerCount(count)
                            },
                            label = { Text(if (isPersian) "$count نفر" else "${count}P") },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        )
                    }
                }
            }

            GuildLobbySettingsSummaryCard(
                title = if (isPersian) "تنظیمات جزیره و قوانین" else "Island & Match Settings",
                summaryPills = summaryPills,
                customizeLabel = if (isPersian) "سفارشی‌سازی" else "Customize",
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "catan_nearby_settings_summary",
            )

            // Discovered tables (for Guest) or Connected roster (for Host)
            if (nearbyState.role == NearbyRole.GUEST) {
                if (nearbyState.discoveredTables.isNotEmpty()) {
                    GuildMenuSectionHeader(
                        title = if (isPersian) "میزهای یافت‌شده" else "Discovered Islands",
                    )
                }
                nearbyState.discoveredTables.forEach { table ->
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            nearbyPermissionGate.runWithPermissions {
                                onConnectTable(table.endpointId, table.tableName, table.hostPlayerId)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, CatanPalette.CompassGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(table.tableName, fontWeight = FontWeight.Bold)
                            Text(if (isPersian) "اتصال" else "Join", color = CatanPalette.CompassGold, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                GuildMenuSectionHeader(
                    title = if (isPersian) "بازیکنان متصل (${uiState.nearbyRoster.size + 1})" else "Connected Settlers (${uiState.nearbyRoster.size + 1})",
                )
                // Host seat card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, CatanPalette.CompassGold.copy(alpha = 0.72f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = uiState.passAndPlaySeats.firstOrNull()?.avatarId ?: 0,
                            ringColor = CatanPalette.playerPieceColor(0),
                            size = 32.dp,
                            isActive = true,
                        )
                        Text(
                            text = "${uiState.localDisplayName} (${if (isPersian) "میزبان" else "Host"})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                uiState.nearbyRoster.forEachIndexed { idx, seat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, CatanPalette.PositiveEmerald.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = CatanPalette.playerPieceColor((idx + 1).coerceAtMost(5)),
                                size = 30.dp,
                            )
                            Text(
                                text = seat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        CatanMatchSettingsSheet(
            uiState = uiState,
            isNearby = true,
            isPersian = isPersian,
            onSetBoardPreset = onSetBoardPreset,
            onSetFriendlyRobber = onSetFriendlyRobber,
            onSetHarborMasterEnabled = onSetHarborMasterEnabled,
            onSetGoldHexesEnabled = onSetGoldHexesEnabled,
            onSetTargetVp = onSetTargetVp,
            onSetBotDifficulty = onSetBotDifficulty,
            onSetVoiceEnabled = onSetVoiceEnabled,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRules) {
        CatanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
private fun CatanMatchSettingsSheet(
    uiState: CatanUiState,
    isNearby: Boolean,
    isPersian: Boolean,
    onSetBoardPreset: (CatanBoardPreset) -> Unit,
    onSetFriendlyRobber: (Boolean) -> Unit,
    onSetHarborMasterEnabled: (Boolean) -> Unit,
    onSetGoldHexesEnabled: (Boolean) -> Unit,
    onSetTargetVp: (Int) -> Unit,
    onSetBotDifficulty: (CatanBotDifficulty) -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildMatchSettingsSheet(
        title = if (isPersian) "تنظیمات مسابقه کاتان" else "Catan Match Settings",
        subtitle = if (uiState.playerCount >= 5) CatanStrings.extendedMapBadge(isPersian) else CatanStrings.subtitle(isPersian),
        onDismiss = onDismiss,
        sheetTestTag = "catan_match_settings_sheet",
    ) {
        // 1. Board Layout Preset (Random Balanced vs Balanced Beginner)
        Text(
            text = if (isPersian) "چیدمان جزیره ۱۹خانه‌ای" else "19-Hex Island Layout",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CatanBoardPreset.entries.forEach { preset ->
                FilterChip(
                    selected = uiState.rules.boardPreset == preset,
                    onClick = {
                        haptics.cardTap()
                        onSetBoardPreset(preset)
                    },
                    label = { Text(CatanStrings.boardPresetLabel(preset, isPersian)) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("catan_preset_${preset.name.lowercase()}"),
                )
            }
        }

        HorizontalDivider()

        // 2. Target Victory Points (8 to 14)
        Text(
            text = "${CatanStrings.targetVp(isPersian)}: ${uiState.rules.targetVictoryPoints} VP",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf(8, 10, 12, 14).forEach { vp ->
                FilterChip(
                    selected = uiState.rules.targetVictoryPoints == vp,
                    onClick = {
                        haptics.cardTap()
                        onSetTargetVp(vp)
                    },
                    label = { Text("$vp") },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("catan_target_vp_$vp"),
                )
            }
        }

        HorizontalDivider()

        // 3. Friendly Robber Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CatanStrings.friendlyRobber(isPersian),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isPersian) "راهزن به بازیکنان با کمتر از ۳ امتیاز حمله نمی‌کند."
                    else "Robber cannot target settlers with fewer than 3 visible VP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.rules.friendlyRobber,
                onCheckedChange = {
                    haptics.cardTap()
                    onSetFriendlyRobber(it)
                },
                modifier = Modifier.testTag("catan_friendly_robber_switch"),
            )
        }

        HorizontalDivider()

        // 3b. Harbor Master (+2 VP) Variant Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CatanStrings.harborMaster(isPersian),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isPersian) "با کسب ۳+ امتیاز بندر (آبادی=۱، شهر=۲) ۲ امتیاز پیروزی ویژه بگیرید."
                    else "First settler with 3+ harbor points (Settlement=1, City=2) claims +2 VP.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.rules.harborMasterEnabled,
                onCheckedChange = {
                    haptics.cardTap()
                    onSetHarborMasterEnabled(it)
                },
                modifier = Modifier.testTag("catan_harbor_master_switch"),
            )
        }

        HorizontalDivider()

        // 3c. Gold River Hexes Variant Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = CatanStrings.goldHexes(isPersian),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (isPersian) "شش‌ضلعی‌های رود طلا در زمان برداشت هر منبع دلخواه را می‌دهند."
                    else "Gold River hexes grant your choice of any resource whenever rolled.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.rules.goldHexesEnabled,
                onCheckedChange = {
                    haptics.cardTap()
                    onSetGoldHexesEnabled(it)
                },
                modifier = Modifier.testTag("catan_gold_hexes_switch"),
            )
        }

        HorizontalDivider()

        // 4. Bot Difficulty Selector
        Text(
            text = if (isPersian) "سطح هوش ربات‌ها" else "Smart Bot Difficulty",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CatanBotDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = uiState.rules.botDifficulty == diff,
                    onClick = {
                        haptics.cardTap()
                        onSetBotDifficulty(diff)
                    },
                    label = { Text(CatanStrings.botDifficultyLabel(diff, isPersian)) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("catan_bot_diff_${diff.name.lowercase()}"),
                )
            }
        }

        if (isNearby) {
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (isPersian) "بی‌سیم صوتی محلی" else "Nearby Walkie-Talkie Voice",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Switch(
                    checked = uiState.nearbyVoiceChatEnabled,
                    onCheckedChange = {
                        haptics.cardTap()
                        onSetVoiceEnabled(it)
                    },
                )
            }
        }
    }
}
