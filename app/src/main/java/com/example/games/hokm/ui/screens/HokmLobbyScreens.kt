package com.example.games.hokm.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Style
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
import com.example.core.theme.HokmPalette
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
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmRules
import com.example.games.hokm.model.HokmSeatDraft
import com.example.games.hokm.ui.HokmStringBundle
import com.example.games.hokm.ui.components.HokmRulesCodexDialog
import com.example.games.hokm.viewmodel.HokmUiState
import com.example.core.cards.GuildCardKind as ShelemCardKind
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.GuildRank as ShelemRank
import com.example.core.cards.GuildSuit as ShelemSuit

/**
 * Unified GuildHall Pass-and-Play Lobby for four-player Persian Hokm.
 */
@Composable
fun HokmPassAndPlayLobbyScreen(
    uiState: HokmUiState,
    onSelectTargetScore: (Int) -> Unit,
    onSetAllowNoTrumpModes: (Boolean) -> Unit,
    onSetAllowBaamPush: (Boolean) -> Unit,
    onSelectBotDifficulty: (HokmDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSelectSeatDifficulty: (Int, HokmDifficulty) -> Unit,
    onResumeSavedMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HokmStringBundle(appStrings.isPersian) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHokmSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی نوبتی و هوش مصنوعی" else "Pass & Play · Smart Bots",
        leadingIcon = Icons.Default.Style,
        backTestTag = "hokm_pass_lobby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "۴ نفره" else "4P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "hokm_lobby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "hokm_lobby_rules_btn",
        rootTestTag = "hokm_pass_lobby_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = if (strings.isPersian) "۴ نفره · ۲ در برابر ۲" else "4 Players · 2v2 Partnerships",
                rightSummary = if (strings.isPersian) "هدف ${strings.digits(uiState.rules.targetScore)} امتیاز" else "Goal ${uiState.rules.targetScore} pts",
                ctaLabel = if (strings.isPersian) "شروع بازی حُکم" else "Start Hokm Match",
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size == 4,
                ctaTestTag = "hokm_pass_start_btn",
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
                        .testTag("hokm_resume_saved_banner"),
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
                                text = if (strings.isPersian) "ادامه بازی ذخیره‌شده" else "Resume Saved Hokm Match",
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
                            modifier = Modifier.testTag("hokm_resume_saved_btn"),
                        ) {
                            Text(if (strings.isPersian) "ادامه" else "Resume", fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = onDiscardSavedMatch,
                            modifier = Modifier.testTag("hokm_discard_saved_btn"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = if (strings.isPersian) "حذف" else "Discard")
                        }
                    }
                }
            }

            val hokmPreviewCards = remember {
                listOf(
                    ShelemCard("hokm_prev_as", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.ACE),
                    ShelemCard("hokm_prev_kh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.KING),
                    ShelemCard("hokm_prev_qd", ShelemCardKind.STANDARD, ShelemSuit.DIAMONDS, ShelemRank.QUEEN),
                    ShelemCard("hokm_prev_jc", ShelemCardKind.STANDARD, ShelemSuit.CLUBS, ShelemRank.JACK),
                )
            }
            PlayingCardLobbyDeckShowcase(
                cards = hokmPreviewCards,
                deckSkin = uiState.deckSkin,
                title = if (strings.isPersian) uiState.deckSkin.nameFa else uiState.deckSkin.nameEn,
                subtitle = if (strings.isPersian) "دست ۵۲ کارتی حُکم · شراکت ۲ در برابر ۲" else "52-Card Royal Hokm Deck · 2v2 Partnerships",
                isPersian = strings.isPersian,
                animationKey = Pair(uiState.deckSkin.storageKey, uiState.rules.targetScore),
                testTag = "hokm_lobby_card_showcase",
            )

            GuildLobbySettingsSummaryCard(
                title = if (strings.isPersian) "تنظیمات و قواعد میز حُکم" else "Hokm Match Settings",
                subtitle = if (strings.isPersian) {
                    "کُت (+۲) · حاکم کُتی (+۳) · بام ۱۳–۰"
                } else {
                    "Kot (+2) · Hakem Koti (+3) · 13–0 Baam"
                },
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "hokm_lobby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            GuildMenuSectionHeader(
                title = if (strings.isPersian) "سطح هوش مصنوعی ربات‌ها" else "BOT DIFFICULTY",
                icon = Icons.Default.SmartToy,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HokmDifficulty.entries.forEach { diff ->
                    FilterChip(
                        selected = uiState.botDifficulty == diff,
                        onClick = { onSelectBotDifficulty(diff) },
                        label = {
                            Text(
                                text = if (strings.isPersian) diff.labelFa else diff.labelEn,
                                fontWeight = FontWeight.Bold,
                            )
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hokm_lobby_bot_diff_${diff.name.lowercase()}"),
                    )
                }
            }

            GuildMenuSectionHeader(
                title = if (strings.isPersian) "صندلی‌های ثابت ۲ در برابر ۲" else "FIXED 2V2 PARTNERSHIP SEATS",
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
                    HokmSeatDraftRow(
                        seatIndex = index,
                        seat = seat,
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
        HokmMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = false,
            onSelectTargetScore = onSelectTargetScore,
            onSetAllowNoTrumpModes = onSetAllowNoTrumpModes,
            onSetAllowBaamPush = onSetAllowBaamPush,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = {},
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HokmRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun HokmSeatDraftRow(
    seatIndex: Int,
    seat: HokmSeatDraft,
    strings: HokmStringBundle,
    onUpdateName: (String) -> Unit,
    onToggleBot: () -> Unit,
    onSelectDifficulty: (HokmDifficulty) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val teamLabel = if (seatIndex % 2 == 0) strings.teamAShort else strings.teamBShort
    val seatRole = when (seatIndex) {
        0 -> if (strings.isPersian) "جنوب (شما)" else "South (You)"
        1 -> if (strings.isPersian) "شرق (حریف)" else "East (Opponent)"
        2 -> if (strings.isPersian) "شمال (یار شما)" else "North (Your Partner)"
        else -> if (strings.isPersian) "غرب (حریف)" else "West (Opponent)"
    }
    val ringColor = if (seatIndex % 2 == 0) HokmPalette.TeamAGold else HokmPalette.TeamBAzure

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, ringColor.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hokm_seat_draft_$seatIndex"),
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
                    ringColor = ringColor,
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
                            text = "$seatRole · $teamLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = ringColor,
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = seat.name,
                        onValueChange = { onUpdateName(it.take(24)) },
                        singleLine = true,
                        label = { Text("$seatRole · $teamLabel") },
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
                            Text(if (seat.isBot) strings.bot else if (strings.isPersian) "انسان" else "Human")
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                        },
                        modifier = Modifier.testTag("hokm_seat_bot_toggle_$seatIndex"),
                    )
                }
            }

            if (seat.isBot) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HokmDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = seat.difficulty == diff,
                            onClick = {
                                haptics.cardTap()
                                onSelectDifficulty(diff)
                            },
                            label = { Text(if (strings.isPersian) diff.labelFa else diff.labelEn) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unified GuildHall Nearby Wi-Fi / Bluetooth Lobby for four-player Persian Hokm.
 */
@Composable
fun HokmNearbyLobbyScreen(
    uiState: HokmUiState,
    nearbyState: NearbyConnectionUiState,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectToTable: (endpointId: String, tableName: String, hostPlayerId: String?) -> Unit,
    onStopNearby: () -> Unit,
    onSelectTargetScore: (Int) -> Unit,
    onSetAllowNoTrumpModes: (Boolean) -> Unit,
    onSetAllowBaamPush: (Boolean) -> Unit,
    onSelectBotDifficulty: (HokmDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HokmStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHokmSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی نزدیک (وای‌فای / بلوتوث)" else "Nearby Wireless Table",
        leadingIcon = Icons.Default.BluetoothConnected,
        backTestTag = "hokm_nearby_lobby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        badgeText = when (nearbyState.role) {
            NearbyRole.HOST -> if (strings.isPersian) "میزبان" else "Host"
            NearbyRole.GUEST -> if (strings.isPersian) "مهمان" else "Guest"
            else -> null
        },
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "hokm_nearby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "hokm_nearby_rules_btn",
        rootTestTag = "hokm_nearby_lobby_screen",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = if (strings.isPersian) {
                        "${strings.digits(maxOf(1, uiState.nearbyRoster.size))}/۴ بازیکن (تکمیل خودکار با ربات)"
                    } else {
                        "${maxOf(1, uiState.nearbyRoster.size)}/4 seated (auto-pads bots to 4)"
                    },
                    rightSummary = if (strings.isPersian) "هدف ${strings.digits(uiState.rules.targetScore)}" else "Goal ${uiState.rules.targetScore}",
                    ctaLabel = if (strings.isPersian) "شروع میز حُکم" else "Start Hokm Match",
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "hokm_nearby_start_btn",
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
                title = if (strings.isPersian) "تنظیمات میز نزدیک حُکم" else "Nearby Hokm Settings",
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "تنظیمات" else "Settings",
                summaryTestTag = "hokm_nearby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = strings.isPersian,
                testTagPrefix = "hokm_nearby_permission",
            )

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
                        .testTag("hokm_nearby_host_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "میزبانی میز" else "Host Table",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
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
                        .testTag("hokm_nearby_scan_btn"),
                ) {
                    Text(
                        text = if (strings.isPersian) "جستجوی میزها" else "Scan Tables",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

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

            if (nearbyState.role == NearbyRole.HOST && uiState.nearbyRoster.isNotEmpty()) {
                GuildMenuSectionHeader(
                    title = if (strings.isPersian) "بازیکنان متصل" else "SEATED PLAYERS",
                )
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
                                ringColor = if (idx % 2 == 0) HokmPalette.TeamAGold else HokmPalette.TeamBAzure,
                                size = 34.dp,
                            )
                            Text(
                                text = seat.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = if (idx % 2 == 0) strings.teamAShort else strings.teamBShort,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (idx % 2 == 0) HokmPalette.TeamAGold else HokmPalette.TeamBAzure,
                            )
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
                                    text = if (table.inMatch) {
                                        if (strings.isPersian) "در حال بازی · بازگشت" else "In Progress · Rejoin"
                                    } else {
                                        if (strings.isPersian) "آماده پیوستن" else "Open Lobby"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ImperialJade,
                                )
                            }
                            Text(
                                text = if (strings.isPersian) "پیوستن" else "Join",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                color = BurnishedGold,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        HokmMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = true,
            onSelectTargetScore = onSelectTargetScore,
            onSetAllowNoTrumpModes = onSetAllowNoTrumpModes,
            onSetAllowBaamPush = onSetAllowBaamPush,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = onToggleNearbyVoice,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HokmRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

private fun buildHokmSummaryPills(
    rules: HokmRules,
    deckSkin: ShelemDeckSkin,
    strings: HokmStringBundle,
): List<String> = buildList {
    add(if (strings.isPersian) "۴ نفره (۲×۲)" else "4P (2v2)")
    add(if (strings.isPersian) "هدف ${strings.digits(rules.targetScore)}" else "Goal ${rules.targetScore}")
    add(if (strings.isPersian) "کُت +۲ / حاکم کُتی +۳" else "Kot +2 / Hakem Koti +3")
    if (rules.allowBaamPush) {
        add(if (strings.isPersian) "بام ۱۳–۰ فعال" else "13–0 Baam On")
    }
    if (rules.allowNoTrumpModes) {
        add(if (strings.isPersian) "سرس و نرس" else "Saras & Naras")
    }
    add(if (strings.isPersian) rules.botDifficulty.labelFa else rules.botDifficulty.labelEn)
    add(deckSkin.title(strings.isPersian))
}

@Composable
private fun HokmMatchSettingsModal(
    uiState: HokmUiState,
    strings: HokmStringBundle,
    showNearbyVoiceToggle: Boolean,
    onSelectTargetScore: (Int) -> Unit,
    onSetAllowNoTrumpModes: (Boolean) -> Unit,
    onSetAllowBaamPush: (Boolean) -> Unit,
    onSelectBotDifficulty: (HokmDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    GuildMatchSettingsSheet(
        title = if (strings.isPersian) "تنظیمات مسابقه حُکم" else "Hokm Match Settings",
        subtitle = if (strings.isPersian) "۴ بازیکن ثابت · ۲ در برابر ۲" else "Fixed 4-Player 2v2 Table",
        sheetTestTag = "hokm_match_settings_sheet",
        onDismiss = onDismiss,
    ) {
        GuildMenuSectionHeader(title = if (strings.isPersian) "امتیاز هدف مسابقه" else "MATCH TARGET SCORE")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HokmRules.TARGET_SCORE_CHOICES.forEach { score ->
                FilterChip(
                    selected = uiState.targetScore == score,
                    onClick = { onSelectTargetScore(score) },
                    label = {
                        Text(
                            text = if (strings.isPersian) "${strings.digits(score)} امتیاز" else "$score pts",
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hokm_target_score_$score"),
                )
            }
        }

        GuildMenuSectionHeader(title = if (strings.isPersian) "قواعد حکم و بام" else "HOKM & BAAM RULES")

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "ادامه برای بام ۱۳–۰ (در ۷–۰)" else "7–0 Baam Push Option (13–0 Sweep)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "در امتیاز ۷–۰ انتخاب کنید: کُت (+۲/+۳) را بگیرید یا برای بام ۱۳–۰ و برد کل بازی ادامه دهید"
                    } else {
                        "At 7–0, choose to claim Kot (+2/+3) immediately or push for a 13–0 Baam instant match win"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.allowBaamPush,
                onCheckedChange = onSetAllowBaamPush,
                modifier = Modifier.testTag("hokm_baam_push_switch"),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (strings.isPersian) "سرس و نرس (بدون خال حکم)" else "Saras & Naras (No-Trump Modes)",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = if (strings.isPersian) {
                        "اجازه اعلام سرس (تک بزرگ) یا نرس (۲ بزرگ) علاوه بر چهار خال کلاسیک"
                    } else {
                        "Allow Hakem to declare Saras (No-Trump, Ace high) or Naras (No-Trump, 2 high)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(
                checked = uiState.allowNoTrumpModes,
                onCheckedChange = onSetAllowNoTrumpModes,
                modifier = Modifier.testTag("hokm_notrump_switch"),
            )
        }

        GuildMenuSectionHeader(title = if (strings.isPersian) "سطح هوش مصنوعی ربات‌ها" else "SMART BOT DIFFICULTY")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HokmDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = uiState.botDifficulty == diff,
                    onClick = { onSelectBotDifficulty(diff) },
                    label = { Text(if (strings.isPersian) diff.labelFa else diff.labelEn) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("hokm_bot_diff_${diff.name}"),
                )
            }
        }

        GuildMenuSectionHeader(title = if (strings.isPersian) "طرح دسته کارت" else "CARD DECK FINISH")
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

/**
 * Interactive Bilingual Tutorial Screen for Persian Hokm.
 */
@Composable
fun HokmTutorialScreen(
    onStartPractice: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HokmStringBundle(appStrings.isPersian) }
    var stepIndex by remember { mutableIntStateOf(0) }

    val steps = remember(appStrings.isPersian) {
        if (appStrings.isPersian) {
            listOf(
                "۱. تیم‌های ۲ در برابر ۲ و انتخاب حاکم" to "چهار بازیکن در دو تیم روبه‌رو بازی می‌کنند (شما و یار مقابل هم در تیم ۱؛ دو حریف در تیم ۲). در شروع مسابقه کارت‌ها رو می‌شوند و هرکس اولین تک (آس) را بگیرد، حاکم نخستین دست می‌شود.",
                "۲. پخش ۵ کارت و اعلام حُکم" to "ابتدا ۵ کارت به هر بازیکن داده می‌شود. حاکم با دیدن ۵ کارت خود خال حکم (پیک، دل، خشت یا گشنیز — و در صورت فعال بودن سرس یا نرس) را اعلام می‌کند، سپس ۸ کارت باقی‌مانده پخش می‌شود.",
                "۳. رعایت خال و بُرش زدن" to "در هر دست باید هم‌خالِ کارت اول را بازی کنید. اگر آن خال را ندارید، می‌توانید با خال حکم دست را ببُرید یا کارت کم‌ارزش رد کنید. کارت‌های مجاز با حاشیه طلایی پررنگ مشخص می‌شوند.",
                "۴. امتیاز عادی، کُت و حاکم کُتی" to "اولین تیمی که ۷ دست بگیرد برنده دور است (+۱ امتیاز). پیروزی ۷–۰ توسط تیم حاکم «کُت» (+۲ امتیاز) و پیروزی ۷–۰ تیم غیرحاکم علیه حاکم «حاکم کُتی» (+۳ امتیاز) محسوب می‌شود!",
                "۵. انتخاب ریسکی در ۷–۰: بام و پَربام" to "وقتی ۷–۰ پیش می‌افتید، بازی از شما می‌پرسد: کُت را الان ثبت کنید یا برای «بام» (هر ۱۳ دست) ادامه دهید؟ برد ۱۳–۰ کل مسابقه را فوراً تمام می‌کند، ولی اگر حریف یک دست بگیرد امتیاز کُت می‌سوزد و فقط +۱ می‌گیرید.",
            )
        } else {
            listOf(
                "1. Fixed 2v2 Partnerships & Ace Draw" to "Four players sit in opposite partnerships (South & North are Team A; East & West are Team B). Cards are dealt face-up until the first Ace crowns the initial Hakem.",
                "2. Five-Card Deal & Declaring Hokm" to "Everyone receives 5 cards first. Hakem inspects those 5 cards and declares the trump suit (Spades, Hearts, Clubs, Diamonds — or optional Saras / Naras). Then the final 8 cards are dealt for a 13-card hand.",
                "3. Follow Suit & Trump Cutting" to "You must follow the lead suit when you hold it. If void, you may cut with a trump card or discard. Legal cards stand out with a bold gold rim while all cards stay crisp and opaque.",
                "4. Normal Win, Kot & Hakem Koti" to "First team to 7 tricks wins the hand (+1 point). Winning 7–0 as Hakem's team scores a Kot (+2 points). Shutting out Hakem's team 7–0 as Defenders scores a Hakem Koti (+3 points)!",
                "5. The 7–0 Choice: Claim Kot or Push for Baam" to "At 7–0, you decide: lock in your Kot bonus immediately, or push for a 13–0 Baam sweep! Taking all 13 tricks wins the entire match on the spot — but if opponents steal even 1 trick, you drop back to +1 normal point.",
            )
        }
    }

    val (stepTitle, stepBody) = steps[stepIndex.coerceIn(steps.indices)]

    GuildLobbyScaffold(
        title = if (strings.isPersian) "آموزش حُکم" else "Hokm Tutorial",
        subtitle = if (strings.isPersian) "گام ${strings.digits(stepIndex + 1)} از ${strings.digits(steps.size)}" else "Step ${stepIndex + 1} of ${steps.size}",
        leadingIcon = Icons.Default.School,
        backTestTag = "hokm_tutorial_back_btn",
        onBack = onBack,
        rootTestTag = "hokm_tutorial_screen",
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { if (stepIndex > 0) stepIndex-- },
                    enabled = stepIndex > 0,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("hokm_tutorial_prev_btn"),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text(if (strings.isPersian) "قبلی" else "Previous")
                }
                if (stepIndex < steps.lastIndex) {
                    Button(
                        onClick = { stepIndex++ },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemPalette.BrassGlow,
                            contentColor = ShelemPalette.BidLeaderText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hokm_tutorial_next_btn"),
                    ) {
                        Text(if (strings.isPersian) "بعدی" else "Next", fontWeight = FontWeight.Black)
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                } else {
                    Button(
                        onClick = onStartPractice,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemPalette.BrassGlow,
                            contentColor = ShelemPalette.BidLeaderText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("hokm_tutorial_start_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(4.dp))
                        Text(if (strings.isPersian) "شروع تمرین" else "Start Playing", fontWeight = FontWeight.Black)
                    }
                }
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
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = stepTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                        color = BurnishedGold,
                    )
                    Text(
                        text = stepBody,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}
