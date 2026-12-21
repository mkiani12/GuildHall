package com.example.games.haftkhabis.ui.screens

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
import com.example.core.theme.HaftKhabisPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.PlayingCardLobbyDeckShowcase
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisMatchMode
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisRules
import com.example.games.haftkhabis.model.HaftKhabisSeatDraft
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.games.haftkhabis.ui.components.HaftKhabisRulesCodexDialog
import com.example.games.haftkhabis.viewmodel.HaftKhabisUiState
import com.example.core.cards.GuildCardKind as ShelemCardKind
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.GuildRank as ShelemRank
import com.example.core.cards.GuildSuit as ShelemSuit

/**
 * Unified GuildHall Pass-and-Play Lobby for 2–5 player Haft Khabis Royal (هفت خبیث سلطنتی).
 */
@Composable
fun HaftKhabisPassAndPlayLobbyScreen(
    uiState: HaftKhabisUiState,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectMatchMode: (HaftKhabisMatchMode) -> Unit,
    onSelectBotDifficulty: (HaftKhabisDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onSelectSeatDifficulty: (Int, HaftKhabisDifficulty) -> Unit,
    onResumeSavedMatch: () -> Unit,
    onDiscardSavedMatch: () -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HaftKhabisStringBundle(appStrings.isPersian) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }

    val seatCount = uiState.playerCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHaftKhabisSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی نوبتی و هوش مصنوعی (۲ تا ۵ نفر)" else "Pass & Play · Smart Bots (2–5P)",
        leadingIcon = Icons.Default.Style,
        backTestTag = "haft_khabis_pass_lobby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "${strings.digits(seatCount)} نفره" else "${seatCount}P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "haft_khabis_lobby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "haft_khabis_lobby_rules_btn",
        rootTestTag = "haft_khabis_pass_lobby_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = if (strings.isPersian) {
                    "${strings.digits(seatCount)} نفره · ۷، ۲، ۸، ۱۰، آس، سرباز"
                } else {
                    "${seatCount}P · Classic 7/2/8/10/A/J"
                },
                rightSummary = strings.matchModeLabel(uiState.rules.matchMode),
                ctaLabel = if (strings.isPersian) "شروع هفت خبیث" else "Start Haft Khabis",
                ctaIcon = Icons.Default.PlayArrow,
                ctaEnabled = uiState.passAndPlaySeats.size in HaftKhabisMatchState.MIN_PLAYERS..HaftKhabisMatchState.MAX_PLAYERS,
                ctaTestTag = "haft_khabis_pass_start_btn",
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
                        .testTag("haft_khabis_resume_saved_banner"),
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
                                text = if (strings.isPersian) "ادامه بازی ذخیره‌شده" else "Resume Saved Match",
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
                            modifier = Modifier.testTag("haft_khabis_resume_saved_btn"),
                        ) {
                            Text(if (strings.isPersian) "ادامه" else "Resume", fontWeight = FontWeight.Bold)
                        }
                        IconButton(
                            onClick = onDiscardSavedMatch,
                            modifier = Modifier.testTag("haft_khabis_discard_saved_btn"),
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = if (strings.isPersian) "حذف" else "Discard")
                        }
                    }
                }
            }

            val hkPreviewCards = remember {
                listOf(
                    ShelemCard("hk_prev_7s", ShelemCardKind.STANDARD, ShelemSuit.SPADES, ShelemRank.SEVEN),
                    ShelemCard("hk_prev_jh", ShelemCardKind.STANDARD, ShelemSuit.HEARTS, ShelemRank.JACK),
                    ShelemCard("hk_prev_ad", ShelemCardKind.STANDARD, ShelemSuit.DIAMONDS, ShelemRank.ACE),
                    ShelemCard("hk_prev_2c", ShelemCardKind.STANDARD, ShelemSuit.CLUBS, ShelemRank.TWO),
                )
            }
            PlayingCardLobbyDeckShowcase(
                cards = hkPreviewCards,
                deckSkin = uiState.deckSkin,
                title = if (strings.isPersian) uiState.deckSkin.nameFa else uiState.deckSkin.nameEn,
                subtitle = if (strings.isPersian) {
                    "${strings.digits(seatCount)} نفره · ${strings.matchModeLabel(uiState.rules.matchMode)}"
                } else {
                    "${seatCount}P Table · ${strings.matchModeLabel(uiState.rules.matchMode)}"
                },
                isPersian = strings.isPersian,
                animationKey = Pair(uiState.deckSkin.storageKey, seatCount),
                testTag = "haft_khabis_lobby_card_showcase",
            )

            GuildLobbySettingsSummaryCard(
                title = if (strings.isPersian) "تنظیمات و قواعد هفت خبیث" else "Haft Khabis Match Settings",
                subtitle = if (strings.isPersian) {
                    "۷ انباشتی (+۲)، ۲ هدف‌دار، تک‌کارت و مچ‌گیری"
                } else {
                    "Stackable 7 (+2), targeted 2, Tak-Kart & Catch"
                },
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "haft_khabis_lobby_settings_summary",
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
                HaftKhabisRules.PLAYER_COUNT_CHOICES.forEach { count ->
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
                            .testTag("haft_khabis_player_count_$count"),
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
                HaftKhabisDifficulty.entries.forEach { diff ->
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
                            .testTag("haft_khabis_lobby_bot_diff_${diff.name.lowercase()}"),
                    )
                }
            }

            GuildMenuSectionHeader(
                title = if (strings.isPersian) {
                    "${strings.digits(seatCount)} صندلی میز هفت خبیث"
                } else {
                    "$seatCount HAFT KHABIS SEATS"
                },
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
                    HaftKhabisSeatDraftRow(
                        seatIndex = index,
                        seatCount = seatCount,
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
        HaftKhabisMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = false,
            onSelectPlayerCount = onSelectPlayerCount,
            onSelectMatchMode = onSelectMatchMode,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = {},
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HaftKhabisRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

@Composable
private fun HaftKhabisSeatDraftRow(
    seatIndex: Int,
    seatCount: Int,
    seat: HaftKhabisSeatDraft,
    strings: HaftKhabisStringBundle,
    onUpdateName: (String) -> Unit,
    onToggleBot: () -> Unit,
    onSelectDifficulty: (HaftKhabisDifficulty) -> Unit,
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
            .testTag("haft_khabis_seat_row_$seatIndex"),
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
                        modifier = Modifier.testTag("haft_khabis_seat_bot_toggle_$seatIndex"),
                    )
                }
            }

            if (seatIndex > 0 && seat.isBot) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    HaftKhabisDifficulty.entries.forEach { diff ->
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
 * Nearby Local P2P Lobby for 2–5 player Haft Khabis Royal.
 */
@Composable
fun HaftKhabisNearbyLobbyScreen(
    uiState: HaftKhabisUiState,
    nearbyState: NearbyConnectionUiState,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (String, String, String?) -> Unit,
    onStopNearby: () -> Unit,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectMatchMode: (HaftKhabisMatchMode) -> Unit,
    onSelectBotDifficulty: (HaftKhabisDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleVoiceChat: (Boolean) -> Unit,
    onStartNearbyMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HaftKhabisStringBundle(appStrings.isPersian) }
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    val seatCount = uiState.playerCount.coerceIn(HaftKhabisMatchState.MIN_PLAYERS, HaftKhabisMatchState.MAX_PLAYERS)
    val summaryPills = remember(uiState.rules, uiState.deckSkin, appStrings.isPersian) {
        buildHaftKhabisSummaryPills(uiState.rules, uiState.deckSkin, strings)
    }

    GuildLobbyScaffold(
        title = strings.title,
        subtitle = if (strings.isPersian) "بازی محلی نزدیک (۲ تا ۵ نفر)" else "Nearby Local P2P Table (2–5P)",
        leadingIcon = Icons.Default.BluetoothConnected,
        backTestTag = "haft_khabis_nearby_back_btn",
        onBack = onBack,
        badgeText = if (strings.isPersian) "${strings.digits(seatCount)} نفره" else "${seatCount}P",
        onOpenSettings = { showSettingsSheet = true },
        settingsTestTag = "haft_khabis_nearby_settings_btn",
        onOpenRules = { showRulesDialog = true },
        rulesTestTag = "haft_khabis_nearby_rules_btn",
        rootTestTag = "haft_khabis_nearby_lobby_screen",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                GuildLobbyBottomBar(
                    leftSummary = if (strings.isPersian) {
                        "${strings.digits(uiState.nearbyRoster.size + 1)} بازیکن متصل (تکمیل تا ${strings.digits(seatCount)} نفر با ربات)"
                    } else {
                        "${uiState.nearbyRoster.size + 1} human(s) · bots fill to $seatCount"
                    },
                    rightSummary = strings.matchModeLabel(uiState.rules.matchMode),
                    ctaLabel = if (strings.isPersian) "شروع میز هفت خبیث" else "Start Haft Khabis",
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaEnabled = true,
                    ctaTestTag = "haft_khabis_nearby_start_btn",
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
                title = if (strings.isPersian) "تنظیمات میز هفت خبیث" else "Haft Khabis Table Rules",
                subtitle = if (strings.isPersian) "میزبان قوانین میز را تعیین می‌کند" else "Host rules sync automatically to all seated players",
                summaryPills = summaryPills,
                customizeLabel = if (strings.isPersian) "ویرایش" else "Customize",
                summaryTestTag = "haft_khabis_nearby_settings_summary",
                onClick = { showSettingsSheet = true },
            )

            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = strings.isPersian,
                testTagPrefix = "haft_khabis_nearby_permission",
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = { nearbyPermissionGate.runWithPermissions { onHostTable() } },
                    enabled = nearbyState.role != NearbyRole.HOST,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("haft_khabis_nearby_host_btn"),
                ) {
                    Text(if (strings.isPersian) "ایجاد میز" else "Host Table", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { nearbyPermissionGate.runWithPermissions { onScanTables() } },
                    enabled = nearbyState.role != NearbyRole.GUEST,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("haft_khabis_nearby_scan_btn"),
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
                                    if (strings.isPersian) "میز هفت خبیث آماده پیوستن است..." else "Advertising Haft Khabis table nearby..."
                                } else {
                                    if (strings.isPersian) "در حال جستجوی میزهای هفت خبیث..." else "Scanning for nearby Haft Khabis tables..."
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
                            Button(
                                onClick = {
                                    nearbyPermissionGate.runWithPermissions {
                                        onConnectTable(table.endpointId, table.tableName, table.hostPlayerId)
                                    }
                                },
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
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
        HaftKhabisMatchSettingsModal(
            uiState = uiState,
            strings = strings,
            showNearbyVoiceToggle = true,
            onSelectPlayerCount = onSelectPlayerCount,
            onSelectMatchMode = onSelectMatchMode,
            onSelectBotDifficulty = onSelectBotDifficulty,
            onSelectDeckSkin = onSelectDeckSkin,
            onToggleNearbyVoice = onToggleVoiceChat,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRulesDialog) {
        HaftKhabisRulesCodexDialog(strings = strings, onDismiss = { showRulesDialog = false })
    }
}

/**
 * Interactive 5-step Haft Khabis Royal Tutorial.
 */
@Composable
fun HaftKhabisTutorialScreen(
    onPlayNow: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HaftKhabisStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var step by remember { mutableIntStateOf(0) }

    val lessons = remember(strings.isPersian) {
        if (strings.isPersian) {
            listOf(
                Triple("۱. اولین نفری که دستش خالی شود برنده است!", "۲ تا ۵ نفر · ۷ کارت شروع", "در هر نوبت کارتی هم‌خال یا هم‌عدد با کارت بالای میز بیندازید. اگر کارت مناسب ندارید، روی دسته کارت بزنید تا یک کارت بکشید — اگر قابل بازی بود می‌توانید فوراً بازی کنید!"),
                Triple("۲. کارت ۷ (هفت خبیث) و جریمه انباشتی +۲", "+۲ ← +۴ ← +۶ ← +۸!", "بازی کردن کارت ۷ باعث می‌شود نفر بعدی ۲ کارت جریمه بکشد — مگر اینکه خودش هم ۷ بیندازد تا جریمه به +۴، +۶ یا +۸ افزایش یابد! سرباز نمی‌تواند جلوی ۷ را بگیرد."),
                Triple("۳. کارت ۲ (هدف‌گیری حریف) و ۸ (جایزه)", "انتخاب حریف و حرکت اضافه", "با انداختن کارت ۲ می‌توانید هر حریفی را انتخاب کنید تا ۱ کارت بکشد! و با انداختن کارت ۸ بلافاصله یک حرکت جایزه هم‌خال دارید (یا دکمه پایان جایزه را بزنید)."),
                Triple("۴. کارت ۱۰ (برعکس)، آس (پرش) و سرباز (حکم)", "کنترل کامل جریان میز", "۱۰ جهت بازی را برعکس می‌کند (در ۲ نفره مثل پرش است)، آس نوبت نفر بعد را می‌پراند، و سرباز روی هر نوبت عادی بازی می‌شود تا خال فعال (♠ ♥ ♣ ♦) را عوض کنید!"),
                Triple("۵. تک‌کارت! و مچ‌گیری (+۲)", "حواستان به آخرین کارت باشد!", "وقتی به ۲ کارت رسیدید دکمه «تک‌کارت!» را بزنید. اگر با ۱ کارت فراموش کنید، حریفان می‌توانند با دکمه «مچ‌گیری!» ۲ کارت جریمه به شما بدهند!"),
            )
        } else {
            listOf(
                Triple("1. Empty Your Hand First!", "2–5 Players · 7 Starting Cards", "Match the active suit or rank on the Discard Pile, or tap the Draw Stock to draw 1 card (if the drawn card is playable, you can play it immediately or pass). First empty hand wins!"),
                Triple("2. Evil Seven (7) Stackable +2", "+2 → +4 → +6 → +8 Chain!", "Playing a 7 stacks a +2 draw penalty onto the next player. They must counter with another 7 to keep the chain rolling — or draw the full stack! Wild Jacks cannot block a 7."),
                Triple("3. Card 2 (Pick Rival) & 8 (Bonus Play)", "Targeted pressure & extra turns", "Playing a 2 lets you choose ANY opponent to draw 1 card (auto-targets rival in 2P). Playing an 8 awards an immediate bonus play of the same suit (or tap End Bonus anytime)."),
                Triple("4. 10 (Reverse), Ace (Skip) & Jack (Wild)", "Master table tempo", "10 reverses turn order (acts as Skip in 2P), Ace skips the next player, and Jack is wild on any non-penalty turn — opening the 4-Suit Picker (♠ ♥ ♣ ♦)!"),
                Triple("5. Tak-Kart (Last Card!) & Catch (+2)", "Don't forget to announce!", "Tap 'Last Card!' when holding 2 cards before playing down to 1 (or right at 1 card). Forget, and any rival can tap 'Catch! (+2)' to hit you with 2 penalty cards!"),
            )
        }
    }

    val (lessonTitle, lessonHighlight, lessonBody) = lessons[step.coerceIn(0, lessons.lastIndex)]

    GuildLobbyScaffold(
        title = if (strings.isPersian) "آموزش هفت خبیث" else "Haft Khabis Tutorial",
        subtitle = "${strings.digits(step + 1)} / ${strings.digits(lessons.size)}",
        leadingIcon = Icons.Default.School,
        backTestTag = "haft_khabis_tutorial_back_btn",
        onBack = onBack,
        rootTestTag = "haft_khabis_tutorial_screen",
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
                            .testTag("haft_khabis_tutorial_prev_btn"),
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
                            .testTag("haft_khabis_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (step < lessons.lastIndex) {
                                if (strings.isPersian) "مرحله بعد" else "Next"
                            } else {
                                if (strings.isPersian) "ورود به میز هفت خبیث" else "Play Haft Khabis Now"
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
                        color = HaftKhabisPalette.EightBonusBg,
                        border = BorderStroke(1.dp, HaftKhabisPalette.EightBonusAccent),
                    ) {
                        Text(
                            text = lessonHighlight,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = HaftKhabisPalette.EightBonusAccent,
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
fun HaftKhabisMatchSettingsModal(
    uiState: HaftKhabisUiState,
    strings: HaftKhabisStringBundle,
    showNearbyVoiceToggle: Boolean,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectMatchMode: (HaftKhabisMatchMode) -> Unit,
    onSelectBotDifficulty: (HaftKhabisDifficulty) -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onToggleNearbyVoice: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    GuildMatchSettingsSheet(
        title = if (strings.isPersian) "تنظیمات مسابقه هفت خبیث" else "Haft Khabis Match Settings",
        subtitle = if (strings.isPersian) "تعداد بازیکن (۲–۵)، نوع مسابقه و سطح ربات‌ها" else "Players (2–5P), match format & bot difficulty",
        onDismiss = onDismiss,
        sheetTestTag = "haft_khabis_match_settings_sheet",
    ) {
        // 1. Player Count (2P..5P)
        Text(
            text = if (strings.isPersian) "تعداد بازیکنان میز" else "Number of Players",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HaftKhabisRules.PLAYER_COUNT_CHOICES.forEach { count ->
                FilterChip(
                    selected = uiState.playerCount == count,
                    onClick = { onSelectPlayerCount(count) },
                    label = { Text(if (strings.isPersian) "${strings.digits(count)} نفر" else "${count}P", fontWeight = FontWeight.Bold) },
                    modifier = Modifier.testTag("haft_khabis_settings_players_$count"),
                )
            }
        }

        // 2. Match Mode (Single Round / Points 100 / Points 200)
        Text(
            text = if (strings.isPersian) "فرمت مسابقه" else "Match Format",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HaftKhabisMatchMode.entries.forEach { mode ->
                FilterChip(
                    selected = uiState.matchMode == mode,
                    onClick = { onSelectMatchMode(mode) },
                    label = { Text(strings.matchModeLabel(mode), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("haft_khabis_mode_${mode.name.lowercase()}"),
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
            HaftKhabisDifficulty.entries.forEach { diff ->
                FilterChip(
                    selected = uiState.botDifficulty == diff,
                    onClick = { onSelectBotDifficulty(diff) },
                    label = { Text(strings.difficultyLabel(diff)) },
                    modifier = Modifier.testTag("haft_khabis_bot_diff_${diff.name.lowercase()}"),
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

private fun buildHaftKhabisSummaryPills(
    rules: HaftKhabisRules,
    deckSkin: ShelemDeckSkin,
    strings: HaftKhabisStringBundle,
): List<String> = buildList {
    add(if (strings.isPersian) "${strings.digits(rules.playerCount)} نفره" else "${rules.playerCount}P")
    add(strings.matchModeLabel(rules.matchMode))
    add(strings.difficultyLabel(rules.botDifficulty))
    add(deckSkin.title(strings.isPersian))
}
