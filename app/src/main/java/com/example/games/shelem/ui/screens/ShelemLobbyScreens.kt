package com.example.games.shelem.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.ImperialJade
import com.example.core.theme.ShelemPalette
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.PlayingCardLobbyDeckShowcase
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemCardKind
import com.example.games.shelem.model.ShelemDeckVariant
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRank
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSeatDraft
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemRulesCodexDialog
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.example.games.shelem.viewmodel.ShelemUiState

/**
 * Unified GuildHall Pass-and-Play Lobby for Shelem (3–5 players).
 * Strictly follows CONTRIBUTING.md's Unified Menu & HUD UI/UX Standard:
 * - [GuildLobbyScaffold] + [GuildLobbySettingsSummaryCard] + [GuildMatchSettingsSheet] (Zero Option Removal)
 * - [GuildLobbyBottomBar] sticky launch CTA
 * - [PixelAvatarMedallion] seat roster with per-seat Human/Bot & difficulty customization
 */
@Composable
fun ShelemPassAndPlayLobbyScreen(
    uiState: ShelemUiState,
    onSelectPlayerCount: (ShelemPlayerCount) -> Unit,
    onSelectDeckVariant: (ShelemDeckVariant) -> Unit,
    onSelectTargetScore: (Int) -> Unit,
    onSetDoubleNegative: (Boolean) -> Unit,
    onSetFivePlayerPartner: (Boolean) -> Unit,
    onSetFreezeRule: (Boolean) -> Unit = {},
    onSetScoreSpreadWin: (Boolean) -> Unit = {},
    onSetContractOnlyScoring: (Boolean) -> Unit = {},
    onSetStartingBid: (Int) -> Unit,
    onSelectTableTheme: (ShelemTableTheme) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSelectSeatDifficulty: (Int, ShelemDifficulty) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val summaryPills = remember(uiState.rules, uiState.tableTheme, uiState.deckSkin, appStrings.isPersian) {
        buildShelemSummaryPills(
            rules = uiState.rules,
            tableTheme = uiState.tableTheme,
            deckSkin = uiState.deckSkin,
            strings = strings,
        )
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = strings.passAndPlay,
        leadingIcon = Icons.Default.Style,
        backTestTag = "shelem_pass_lobby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "${strings.digits(uiState.rules.seats)} نفره" else "${uiState.rules.seats}P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "shelem_lobby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "shelem_lobby_rules_btn",
        rootTestTag = "shelem_pass_lobby_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = if (strings.isPersian) uiState.rules.tableSummaryFa() else uiState.rules.tableSummaryEn(),
                rightSummary = if (strings.isPersian) {
                    "هدف ${strings.digits(uiState.rules.targetScore)}"
                } else {
                    "Target ${uiState.rules.targetScore}"
                },
                ctaLabel = strings.startMatch,
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size in 3..5,
                ctaTestTag = "shelem_pass_start_btn",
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
            val previewCards = remember(uiState.selectedDeckVariant, uiState.selectedPlayerCount) {
                val hasJokers = uiState.selectedDeckVariant == ShelemDeckVariant.JOKERS
                val hasBarcode = hasJokers && uiState.selectedPlayerCount == ShelemPlayerCount.FIVE
                buildList {
                    add(ShelemCard("prev_as", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.ACE))
                    add(ShelemCard("prev_kh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING))
                    if (hasJokers) {
                        add(ShelemCard("prev_jr", ShelemCardKind.JOKER_RED))
                    } else {
                        add(ShelemCard("prev_qd", ShelemCardKind.STANDARD, ShelemSuit.DIAMONDS, ShelemRank.QUEEN))
                    }
                    if (hasBarcode) {
                        add(ShelemCard("prev_bc", ShelemCardKind.BARCODE))
                    } else {
                        add(ShelemCard("prev_jc", ShelemCardKind.STANDARD, ShelemSuit.CLUBS, ShelemRank.JACK))
                    }
                }
            }
            val variantTitle = if (strings.isPersian) uiState.selectedDeckVariant.labelFa else uiState.selectedDeckVariant.labelEn
            PlayingCardLobbyDeckShowcase(
                cards = previewCards,
                deckSkin = uiState.deckSkin,
                title = if (strings.isPersian) uiState.deckSkin.nameFa else uiState.deckSkin.nameEn,
                subtitle = "$variantTitle · ${strings.playerCountLabel(uiState.selectedPlayerCount)}",
                isPersian = strings.isPersian,
                animationKey = Triple(uiState.deckSkin.storageKey, uiState.selectedDeckVariant, uiState.selectedPlayerCount),
                testTag = "shelem_lobby_card_showcase",
            )

            GuildLobbySettingsSummaryCard(
                title = if (strings.isPersian) "تنظیمات و قواعد میز شلم" else "Shelem Match Settings",
                subtitle = if (strings.isPersian) {
                    "${strings.digits(uiState.rules.cardsPerPlayer)} کارت دست + ${strings.digits(uiState.rules.widowSize)} کارت زمین"
                } else {
                    "${uiState.rules.cardsPerPlayer} cards/hand + ${uiState.rules.widowSize}-card widow · ${uiState.rules.totalPoints} pts"
                },
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "shelem_lobby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            // Quick 3P / 4P / 5P seat switcher right above the roster for 1-tap ergonomic setup
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShelemPlayerCount.entries.forEach { count ->
                    val selected = uiState.selectedPlayerCount == count
                    Surface(
                        onClick = { onSelectPlayerCount(count) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) BurnishedGold.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) BurnishedGold else MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("shelem_player_count_${count.seats}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                            Text(
                                text = strings.playerCountLabel(count),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (selected) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            GuildMenuSectionHeader(
                title = if (strings.isPersian) "صندلی‌های میز" else "TABLE SEATS",
                icon = Icons.Default.Person,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                uiState.passAndPlaySeats.forEachIndexed { index, seat ->
                    ShelemSeatDraftRow(
                        seatIndex = index,
                        seat = seat,
                        isFourPlayer = uiState.selectedPlayerCount == ShelemPlayerCount.FOUR,
                        strings = strings,
                        onUpdateName = { onUpdateSeatName(index, it) },
                        onToggleBot = { onToggleSeatBot(index) },
                        onSelectDifficulty = { onSelectSeatDifficulty(index, it) },
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    if (showSettingsSheet) {
        ShelemMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = false,
            onSelectPlayerCount = onSelectPlayerCount,
            onSelectDeckVariant = onSelectDeckVariant,
            onSelectTargetScore = onSelectTargetScore,
            onSetDoubleNegative = onSetDoubleNegative,
            onSetFivePlayerPartner = onSetFivePlayerPartner,
            onSetFreezeRule = onSetFreezeRule,
            onSetScoreSpreadWin = onSetScoreSpreadWin,
            onSetContractOnlyScoring = onSetContractOnlyScoring,
            onSetStartingBid = onSetStartingBid,
            onSelectTableTheme = onSelectTableTheme,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = {},
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        ShelemRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun ShelemSeatDraftRow(
    seatIndex: Int,
    seat: ShelemSeatDraft,
    isFourPlayer: Boolean,
    strings: ShelemStringBundle,
    onUpdateName: (String) -> Unit,
    onToggleBot: () -> Unit,
    onSelectDifficulty: (ShelemDifficulty) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val teamTag = if (isFourPlayer) {
        if (seatIndex % 2 == 0) (if (strings.isPersian) "تیم ۱" else "Team A")
        else (if (strings.isPersian) "تیم ۲" else "Team B")
    } else null

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("shelem_seat_draft_$seatIndex"),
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
                    ringColor = ShelemPalette.seatAccent(seatIndex),
                    size = 40.dp,
                    isActive = seatIndex == 0,
                )

                if (seatIndex == 0) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = seat.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(if (strings.isPersian) "صندلی شما" else "Your Seat")
                                if (teamTag != null) append(" · $teamTag")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = BurnishedGold,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = seat.name,
                        onValueChange = { onUpdateName(it.take(24)) },
                        singleLine = true,
                        label = {
                            Text(
                                text = buildString {
                                    append(if (strings.isPersian) "صندلی ${strings.digits(seatIndex + 1)}" else "Seat ${seatIndex + 1}")
                                    if (teamTag != null) append(" · $teamTag")
                                },
                            )
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (seatIndex > 0) {
                    FilterChip(
                        selected = seat.isBot,
                        onClick = {
                            haptics.cardTap()
                            onToggleBot()
                        },
                        label = {
                            Text(if (seat.isBot) strings.bot else strings.human)
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("shelem_seat_bot_toggle_$seatIndex"),
                    )
                }
            }

            if (seat.isBot) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ShelemDifficulty.entries.forEach { diff ->
                        val selected = seat.difficulty == diff
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.cardTap()
                                onSelectDifficulty(diff)
                            },
                            label = { Text(strings.difficultyLabel(diff)) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified GuildHall Nearby Wi-Fi / Bluetooth Lobby for Shelem (3–5 players).
 */
@Composable
fun ShelemNearbyLobbyScreen(
    uiState: ShelemUiState,
    nearbyState: NearbyConnectionUiState,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectToTable: (endpointId: String, tableName: String, hostPlayerId: String?) -> Unit,
    onStopNearby: () -> Unit,
    onAddBot: () -> Unit,
    onRemoveBot: () -> Unit,
    onSelectDeckVariant: (ShelemDeckVariant) -> Unit,
    onSelectTargetScore: (Int) -> Unit,
    onSetDoubleNegative: (Boolean) -> Unit,
    onSetFivePlayerPartner: (Boolean) -> Unit,
    onSetFreezeRule: (Boolean) -> Unit = {},
    onSetScoreSpreadWin: (Boolean) -> Unit = {},
    onSetContractOnlyScoring: (Boolean) -> Unit = {},
    onSetStartingBid: (Int) -> Unit,
    onSelectTableTheme: (ShelemTableTheme) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val summaryPills = remember(uiState.rules, uiState.tableTheme, uiState.deckSkin, appStrings.isPersian) {
        buildShelemSummaryPills(
            rules = uiState.rules,
            tableTheme = uiState.tableTheme,
            deckSkin = uiState.deckSkin,
            strings = strings,
        )
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = strings.nearby,
        leadingIcon = Icons.Default.BluetoothConnected,
        backTestTag = "shelem_nearby_lobby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        badgeText = if (nearbyState.role == NearbyRole.HOST) strings.host else if (nearbyState.role == NearbyRole.GUEST) strings.guest else null,
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "shelem_nearby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "shelem_nearby_rules_btn",
        rootTestTag = "shelem_nearby_lobby_screen",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = if (strings.isPersian) {
                        "${strings.digits(maxOf(1, uiState.nearbyRoster.size))} بازیکن روی میز"
                    } else {
                        "${maxOf(1, uiState.nearbyRoster.size)} seated (auto-pads to 3–5P)"
                    },
                    rightSummary = if (strings.isPersian) uiState.rules.tableSummaryFa() else uiState.rules.tableSummaryEn(),
                    ctaLabel = strings.startMatch,
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "shelem_nearby_start_btn",
                    onCtaClick = onStartMatchAsHost,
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
                title = if (strings.isPersian) "قواعد و ظاهر میز نزدیک" else "Nearby Table Settings",
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "تنظیمات" else "Settings",
                summaryTestTag = "shelem_nearby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = strings.isPersian,
                testTagPrefix = "shelem_nearby_permission",
            )

            // Host / Scan radio controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onHostTable() }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.3.dp, BurnishedGold),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("shelem_nearby_host_btn"),
                ) {
                    Text(strings.hostNearby, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onScanTables() }
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.3.dp, ImperialJade),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("shelem_nearby_scan_btn"),
                ) {
                    Text(strings.scan, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Status bar
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = nearbyState.errorMessage ?: nearbyState.statusMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(12.dp),
                )
            }

            if (nearbyState.role == NearbyRole.HOST) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    GuildMenuSectionHeader(
                        title = if (strings.isPersian) "بازیکنان متصل" else "SEATED PLAYERS",
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = onAddBot, enabled = uiState.nearbyRoster.size < 5) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.bot)
                        }
                        OutlinedButton(onClick = onRemoveBot, enabled = uiState.nearbyRoster.any { it.isBot }) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                uiState.nearbyRoster.forEachIndexed { idx, seat ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = ShelemPalette.seatAccent(idx),
                                size = 34.dp,
                            )
                            Text(
                                text = strings.seatName(seat.name),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                            )
                            if (seat.isBot) {
                                Text(strings.bot, style = MaterialTheme.typography.labelSmall, color = BurnishedGold)
                            }
                        }
                    }
                }
            }

            if (nearbyState.discoveredTables.isNotEmpty()) {
                GuildMenuSectionHeader(
                    title = if (strings.isPersian) "میزهای یافت‌شده" else "DISCOVERED TABLES",
                )
                nearbyState.discoveredTables.forEach { table ->
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            nearbyPermissionGate.runWithPermissions {
                                onConnectToTable(table.endpointId, table.tableName, table.hostPlayerId)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, ImperialJade),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(table.tableName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(
                                    text = if (table.inMatch) (if (strings.isPersian) "در حال بازی · بازگشت به صندلی" else "In Progress · Rejoin")
                                    else (if (strings.isPersian) "آماده پیوستن" else "Open Lobby"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ImperialJade,
                                )
                            }
                            Text(strings.join, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black), color = BurnishedGold)
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        ShelemMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = true,
            onSelectPlayerCount = {},
            onSelectDeckVariant = onSelectDeckVariant,
            onSelectTargetScore = onSelectTargetScore,
            onSetDoubleNegative = onSetDoubleNegative,
            onSetFivePlayerPartner = onSetFivePlayerPartner,
            onSetFreezeRule = onSetFreezeRule,
            onSetScoreSpreadWin = onSetScoreSpreadWin,
            onSetContractOnlyScoring = onSetContractOnlyScoring,
            onSetStartingBid = onSetStartingBid,
            onSelectTableTheme = onSelectTableTheme,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = onToggleNearbyVoice,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        ShelemRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

private fun buildShelemSummaryPills(
    rules: ShelemRules,
    tableTheme: ShelemTableTheme,
    deckSkin: ShelemDeckSkin,
    strings: ShelemStringBundle,
): List<String> = buildList {
    add(strings.playerCountLabel(rules.playerCount))
    add(if (rules.usesJokers) strings.jokerDeck else strings.classicDeck)
    if (rules.usesBarcode) add(if (strings.isPersian) "بارکد ۲۵" else "Barcode 25")
    add(if (strings.isPersian) "هدف ${strings.digits(rules.targetScore)}" else "Goal ${rules.targetScore}")
    if (rules.doubleNegativeEnabled) add(if (strings.isPersian) "منفی ۲×" else "2× Negative")
    if (rules.freezeRuleEnabled) {
        add(if (strings.isPersian) "❄ فریز (${strings.digits(rules.freezeThreshold)})" else "❄ Freeze (${rules.freezeThreshold})")
    }
    if (rules.scoreSpreadWinEnabled) {
        add(if (strings.isPersian) "اختلاف > هدف" else "Spread > Goal")
    }
    if (rules.contractOnlyScoringEnabled) {
        add(if (strings.isPersian) "امتیاز فقط به اندازه تعهد" else "Contract-Only")
    }
    add(tableTheme.title(strings.isPersian))
    add(deckSkin.title(strings.isPersian))
}

/**
 * Shared GuildMatchSettingsSheet for Shelem housing ALL rules & cosmetics with zero option removal.
 */
@Composable
private fun ShelemMatchSettingsModal(
    uiState: ShelemUiState,
    strings: ShelemStringBundle,
    showNearbyVoiceToggle: Boolean,
    onSelectPlayerCount: (ShelemPlayerCount) -> Unit,
    onSelectDeckVariant: (ShelemDeckVariant) -> Unit,
    onSelectTargetScore: (Int) -> Unit,
    onSetDoubleNegative: (Boolean) -> Unit,
    onSetFivePlayerPartner: (Boolean) -> Unit,
    onSetFreezeRule: (Boolean) -> Unit,
    onSetScoreSpreadWin: (Boolean) -> Unit,
    onSetContractOnlyScoring: (Boolean) -> Unit,
    onSetStartingBid: (Int) -> Unit,
    onSelectTableTheme: (ShelemTableTheme) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val rules = uiState.rules
    GuildMatchSettingsSheet(
        title = if (strings.isPersian) "تنظیمات مسابقه شلم" else "Shelem Match Settings",
        subtitle = if (strings.isPersian) rules.tableSummaryFa() else rules.tableSummaryEn(),
        sheetTestTag = "shelem_match_settings_sheet",
        onDismiss = onDismiss,
    ) {
        // 1. Player Count (when configuring Pass-and-Play)
        if (!showNearbyVoiceToggle) {
            GuildMenuSectionHeader(title = if (strings.isPersian) "تعداد بازیکنان" else "TABLE SIZE")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelemPlayerCount.entries.forEach { count ->
                    FilterChip(
                        selected = uiState.selectedPlayerCount == count,
                        onClick = { onSelectPlayerCount(count) },
                        label = { Text(strings.playerCountLabel(count)) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 2. Deck Variant — five-player tables have no variant: the 55-card
        // joker + Barcode deck is mandatory there, so the choice is removed entirely.
        if (uiState.selectedPlayerCount == ShelemPlayerCount.FIVE) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("shelem_deck_locked_5p"),
            ) {
                Text(
                    text = if (strings.isPersian) {
                        "میز پنج‌نفره همیشه با دسته کامل ۵۵ کارتی بازی می‌شود: هر دو جوکر و بارکد. گزینه دسته در این حالت وجود ندارد."
                    } else {
                        "Five-player tables always use the full 55-card deck — both jokers and the Barcode. There is no deck variant here."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        } else {
            GuildMenuSectionHeader(title = if (strings.isPersian) "نوع دسته کارت" else "DECK VARIANT")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ShelemDeckVariant.entries.forEach { variant ->
                    FilterChip(
                        selected = uiState.selectedDeckVariant == variant,
                        onClick = { onSelectDeckVariant(variant) },
                        label = { Text(if (strings.isPersian) variant.labelFa else variant.labelEn) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shelem_deck_variant_${variant.name}"),
                    )
                }
            }
        }
        Text(
            text = if (strings.isPersian) {
                "توزیع فعلی: ${strings.digits(rules.cardsPerPlayer)} کارت برای هر نفر + ${strings.digits(rules.widowSize)} کارت زمین (${strings.digits(rules.totalPoints)} امتیاز کل)"
            } else {
                "Active deal: ${rules.cardsPerPlayer} cards/seat + ${rules.widowSize}-card widow (${rules.totalPoints} total points)"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 3. Target Score
        GuildMenuSectionHeader(title = if (strings.isPersian) "امتیاز هدف مسابقه" else "TARGET SCORE")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            uiState.rules.recommendedTargetScores.forEach { score ->
                FilterChip(
                    selected = uiState.selectedTargetScore == score,
                    onClick = { onSelectTargetScore(score) },
                    label = { Text(strings.digits(score)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("shelem_target_score_$score"),
                )
            }
        }

        // 4. Advanced House Rules (Double Negative, 5P Partner Call, Starting Bid)
        GuildMenuSectionHeader(title = if (strings.isPersian) "قواعد پیشرفته" else "HOUSE RULES")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "جریمه منفی دوبرابر" else "Double-Negative Penalty",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "اگر مدافعان بیش از نصف کل امتیاز (${strings.digits(rules.doubleNegativeDefendingThreshold)}+) را بگیرند جریمه ۲ برابر است (در تعهد عادی: سه‌نفره از تعهد ۱۱۰ به بالا، تک‌نفره ۵نفره معاف؛ سوپر شلم در همه میزها دوبرابر دارد)"
                    } else {
                        "2× deduction if defenders win > half of total points (${rules.doubleNegativeDefendingThreshold}+; normal contracts: 3P needs bid 110+, 5P Solo exempt; Super Shelem always doubles)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.doubleNegativeEnabled,
                onCheckedChange = onSetDoubleNegative,
                modifier = Modifier.testTag("shelem_double_neg_switch"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "قانون فریز (یخ‌زدگی امتیاز)" else "Freezing Rule (Goal − 200)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "در امتیاز ${strings.digits(rules.freezeThreshold)} به بالا امتیاز دفاعی محاسبه نمی‌شود؛ باید حاکم (یا شریک) شوید"
                    } else {
                        "At ${rules.freezeThreshold}+ pts, defending scores 0; you must win the bid (or partner) to gain points"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.freezeRuleEnabled,
                onCheckedChange = onSetFreezeRule,
                modifier = Modifier.testTag("shelem_freeze_rule_switch"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "پایان زودهنگام با اختلاف امتیاز" else "Score-Spread Early Win",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "اگر اختلاف نفر/تیم اول با آخر از هدف (${strings.digits(rules.targetScore)}) بیشتر شود، صدرنشین فوراً برنده می‌شود"
                    } else {
                        "If top minus bottom score exceeds the Goal (${rules.targetScore}), the leader wins immediately"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.scoreSpreadWinEnabled,
                onCheckedChange = onSetScoreSpreadWin,
                modifier = Modifier.testTag("shelem_score_spread_switch"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "امتیاز فقط به اندازه تعهد" else "Contract-Only Scoring",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "تیم حاکم فقط به اندازه تعهد امتیاز می‌گیرد؛ شلم با تعهد عادی ۲× تعهد و سوپر شلم اعلام‌شده ۳× کل امتیاز دارد"
                    } else {
                        "Declaring side earns only their bid on wins; a Shelem sweep always pays 2× bid and Super Shelem pays 3× total points"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.contractOnlyScoringEnabled,
                onCheckedChange = onSetContractOnlyScoring,
                modifier = Modifier.testTag("shelem_contract_only_switch"),
            )
        }

        if (uiState.selectedPlayerCount == ShelemPlayerCount.FIVE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (strings.isPersian) "انتخاب شریک در ۵ نفره" else "5-Player Partner Selection",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = if (strings.isPersian) "اجازه دعوت شریک ۲ در برابر ۳ یا بازی تنها" else "Allow declarer to invite a partner (2v3) or go Solo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.fivePlayerPartnerEnabled,
                    onCheckedChange = onSetFivePlayerPartner,
                    modifier = Modifier.testTag("shelem_5p_partner_switch"),
                )
            }
        }

        val syncedFourPlayerBid = uiState.selectedPlayerCount == ShelemPlayerCount.FOUR
        val displayedOpeningBid = if (syncedFourPlayerBid) {
            if (uiState.selectedDeckVariant == ShelemDeckVariant.JOKERS) {
                ShelemRules.FOUR_PLAYER_JOKER_MINIMUM_BID
            } else {
                ShelemRules.MINIMUM_BID
            }
        } else {
            uiState.startingBid
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "کف پیشنهاد حراج" else "Opening Minimum Bid",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (syncedFourPlayerBid) {
                        if (strings.isPersian) {
                            "۴ نفره: همگام با دسته — با جوکر ۱۲۰ و بدون جوکر ۱۰۰"
                        } else {
                            "4 players: synced to the deck — 120 with jokers, 100 without"
                        }
                    } else {
                        if (strings.isPersian) "برای ۳ و ۵ نفره قابل تنظیم است" else "Configurable for 3 and 5 players"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                IconButton(
                    onClick = { onSetStartingBid(uiState.startingBid - 5) },
                    enabled = !syncedFourPlayerBid && uiState.startingBid > 80,
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "-")
                }
                Text(
                    text = strings.digits(displayedOpeningBid),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = if (syncedFourPlayerBid) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        BurnishedGold
                    },
                    modifier = Modifier.testTag("shelem_opening_bid_value"),
                )
                IconButton(
                    onClick = { onSetStartingBid(uiState.startingBid + 5) },
                    enabled = !syncedFourPlayerBid && uiState.startingBid < 140,
                ) {
                    Icon(Icons.Default.Add, contentDescription = "+")
                }
            }
        }

        // 5. Host-Synced Table Felt & Card Stock Finish
        GuildMenuSectionHeader(title = if (strings.isPersian) "رنگ ماهوت میز (هماهنگ برای همه) و کارت" else "TABLE FELT COLOR (HOST-SYNCED) & DECK")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShelemTableTheme.entries.forEach { theme ->
                val chosen = theme == uiState.tableTheme
                Surface(
                    onClick = { onSelectTableTheme(theme) },
                    shape = RoundedCornerShape(12.dp),
                    color = theme.feltMid,
                    border = BorderStroke(
                        width = if (chosen) 2.2.dp else 1.dp,
                        color = if (chosen) BurnishedGold else ShelemPalette.HudPillBorder,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                        .testTag("shelem_felt_${theme.storageKey}"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(theme.feltLight)
                                .border(1.dp, if (chosen) BurnishedGold else ShelemPalette.FiligreeGold.copy(alpha = 0.7f), CircleShape),
                        )
                        Text(
                            text = theme.title(strings.isPersian),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (chosen) FontWeight.Black else FontWeight.Bold,
                                fontSize = 10.sp,
                            ),
                            color = ShelemPalette.CardIvoryTop,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            ShelemDeckSkin.entries.forEach { skin ->
                FilterChip(
                    selected = skin == uiState.deckSkin,
                    onClick = { onSelectDeckSkin(skin) },
                    label = { Text(skin.title(strings.isPersian), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (showNearbyVoiceToggle) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (strings.isPersian) "بی‌سیم صوتی نزدیک" else "Nearby Voice Walkie-Talkie",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Switch(
                    checked = uiState.nearbyVoiceChatEnabled,
                    onCheckedChange = onToggleNearbyVoice,
                )
            }
        }
    }
}
