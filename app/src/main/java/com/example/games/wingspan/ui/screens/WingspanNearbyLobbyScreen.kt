package com.example.games.wingspan.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanRulesDialog
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanUiState

@Composable
fun WingspanNearbyLobbyScreen(
    uiState: WingspanUiState,
    nearbyState: NearbyConnectionUiState,
    onBack: () -> Unit,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (endpointId: String, tableName: String, hostId: String?) -> Unit,
    onStopNearby: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onToggleExpansion: (WingspanExpansion) -> Unit,
    onSelectAllExpansions: () -> Unit,
    onClearExpansions: () -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onStartNearbyMatch: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    val haptics = rememberBoardHaptics()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    val birdCount = remember(uiState.expansions) { WingspanCatalog.allBirdIdsFor(uiState.expansions).size }
    val guestSeats = remember(uiState.nearbyRoster) {
        uiState.nearbyRoster.filterNot { it.isBot || it.id == uiState.localPlayerId }
    }
    val summaryPills = remember(strings, uiState.expansions.size, birdCount, uiState.nearbyVoiceChatEnabled) {
        buildList {
            add(strings.expansionSummary(uiState.expansions.size))
            add(strings.birdsCountText(birdCount))
            add(
                if (uiState.nearbyVoiceChatEnabled) {
                    strings.t("Voice ON", "صدا روشن")
                } else {
                    strings.t("Voice OFF", "صدا خاموش")
                }
            )
        }
    }
    val accentGold = WingspanTokens.accentGold()

    BackHandler {
        onStopNearby()
        onBack()
    }

    GuildLobbyScaffold(
        title = strings.appTitle,
        subtitle = strings.nearbySubtitle,
        leadingIcon = Icons.Default.WifiTethering,
        backTestTag = "wingspan_nearby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        settingsTestTag = "wingspan_nearby_settings_btn",
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rulesTestTag = "wingspan_nearby_rules_btn",
        rootTestTag = "wingspan_nearby_lobby",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = "${guestSeats.size + 1}/${uiState.seats.size}",
                    rightSummary = strings.birdsCountText(birdCount),
                    ctaLabel = strings.startExpedition,
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "wingspan_start_nearby_btn",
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        haptics.cardTap()
                        onHostTable()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_host_btn"),
                ) {
                    Text(strings.hostTableLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onScanTables()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_scan_btn"),
                ) {
                    Text(strings.scanTablesLabel, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }

            val statusText = nearbyState.errorMessage?.takeIf { it.isNotBlank() } ?: nearbyState.statusMessage
            if (statusText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!nearbyState.errorMessage.isNullOrBlank()) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!nearbyState.errorMessage.isNullOrBlank()) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }

            if (nearbyState.role != NearbyRole.IDLE) {
                TextButton(
                    onClick = {
                        haptics.cardTap()
                        onStopNearby()
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_stop_btn"),
                ) {
                    Text(strings.stopNearbyLabel, fontWeight = FontWeight.Bold)
                }
            }

            GuildLobbySettingsSummaryCard(
                title = strings.expeditionSettingsTitle,
                subtitle = strings.expeditionSettingsSubtitle,
                summaryPills = summaryPills,
                customizeLabel = strings.customizeLabel,
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "wingspan_nearby_settings_summary",
            )

            if (nearbyState.role == NearbyRole.GUEST) {
                GuildMenuSectionHeader(title = strings.discoveredTablesLabel)
                if (nearbyState.discoveredTables.isEmpty()) {
                    Text(
                        text = strings.scanPromptLabel,
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                    )
                }
                nearbyState.discoveredTables.forEach { table ->
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onConnectTable(table.endpointId, table.tableName, table.hostPlayerId)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = WingspanTokens.uiSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.2.dp, accentGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("wingspan_nearby_table_${table.endpointId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = table.tableName,
                                fontWeight = FontWeight.Bold,
                                color = WingspanTokens.uiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = strings.joinLabel,
                                color = accentGold,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }
                }
            } else {
                GuildMenuSectionHeader(title = strings.connectedNaturalistsLabel)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WingspanTokens.uiSurface.copy(alpha = 0.9f),
                    border = BorderStroke(1.1.dp, WingspanTokens.uiBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = uiState.localAvatarId,
                            ringColor = Color(uiState.seats.firstOrNull()?.colorHex ?: WingspanUiState.SEAT_COLORS[0]),
                            size = 34.dp,
                            isActive = true,
                        )
                        Text(
                            text = "${uiState.localPlayerName} (${strings.hostLabel})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WingspanTokens.uiTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                guestSeats.forEachIndexed { idx, seat ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WingspanTokens.uiSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, WingspanTokens.uiBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = Color(WingspanUiState.SEAT_COLORS[(idx + 1) % WingspanUiState.SEAT_COLORS.size]),
                                size = 32.dp,
                            )
                            Text(
                                text = seat.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = WingspanTokens.uiTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                if (nearbyState.role == NearbyRole.HOST) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1, 2, 3, 4, 5).forEach { count ->
                            FilterChip(
                                selected = uiState.seats.size == count,
                                onClick = {
                                    haptics.cardTap()
                                    onSetPlayerCount(count)
                                },
                                label = {
                                    Text(
                                        text = strings.digits(count),
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("wingspan_nearby_table_size_$count"),
                            )
                        }
                    }
                    Text(
                        text = strings.nearbyBotsHintLabel,
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            Spacer(Modifier.size(6.dp))
        }
    }

    if (showSettingsSheet) {
        GuildMatchSettingsSheet(
            title = strings.expeditionSettingsTitle,
            subtitle = strings.expeditionSettingsSubtitle,
            onDismiss = { showSettingsSheet = false },
            sheetTestTag = "wingspan_nearby_settings_sheet",
        ) {
            GuildMenuSectionHeader(title = strings.expansionsTitle)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = uiState.expansions.isEmpty(),
                    onClick = {
                        haptics.cardTap()
                        onClearExpansions()
                    },
                    label = { Text(strings.baseOnly, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_expansion_base_only"),
                )
                FilterChip(
                    selected = uiState.expansions.size == WingspanExpansion.entries.size,
                    onClick = {
                        haptics.cardTap()
                        onSelectAllExpansions()
                    },
                    label = { Text(strings.allExpansions, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_expansion_all"),
                )
            }
            Text(
                text = strings.t(
                    "${strings.digits(uiState.expansions.size)} of ${strings.digits(WingspanExpansion.entries.size)} expansions selected",
                    "${strings.digits(uiState.expansions.size)} از ${strings.digits(WingspanExpansion.entries.size)} بسته الحاقی انتخاب شد"
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
            )
            val infos = remember { WingspanCatalog.expansionInfos() }
            infos.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    pair.forEach { info ->
                        WingspanExpansionCard(
                            info = info,
                            selected = info.expansion in uiState.expansions,
                            strings = strings,
                            onClick = {
                                haptics.cardTap()
                                onToggleExpansion(info.expansion)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("wingspan_nearby_expansion_${info.expansion.name.lowercase()}"),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
            GuildMenuSectionHeader(title = strings.nearbyVoiceChatLabel)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = uiState.nearbyVoiceChatEnabled,
                    onClick = {
                        haptics.cardTap()
                        onSetVoiceEnabled(true)
                    },
                    label = { Text(strings.t("Voice ON", "صدا روشن"), maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_voice_on"),
                )
                FilterChip(
                    selected = !uiState.nearbyVoiceChatEnabled,
                    onClick = {
                        haptics.cardTap()
                        onSetVoiceEnabled(false)
                    },
                    label = { Text(strings.t("Voice OFF", "صدا خاموش"), maxLines = 1) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("wingspan_nearby_voice_off"),
                )
            }
        }
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}
