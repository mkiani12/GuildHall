package com.example.games.wingspan.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.WingspanArtPalette
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.ui.AsyncDrawableImage
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.data.WingspanExpansionInfo
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.ui.WingspanStrings
import com.example.games.wingspan.ui.components.WingspanHabitatBadge
import com.example.games.wingspan.ui.components.WingspanPillChip
import com.example.games.wingspan.ui.components.WingspanPrimaryButton
import com.example.games.wingspan.ui.components.WingspanRulesDialog
import com.example.games.wingspan.ui.theme.WingspanTokens
import com.example.games.wingspan.viewmodel.WingspanSeatDraft
import com.example.games.wingspan.viewmodel.WingspanUiState

@Composable
fun WingspanSetupScreen(
    uiState: WingspanUiState,
    onToggleExpansion: (WingspanExpansion) -> Unit,
    onSelectAllExpansions: () -> Unit,
    onClearExpansions: () -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onCycleBotDifficulty: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onOpenTutorial: () -> Unit,
    onBack: () -> Unit,
    onSetSeatBotLevel: ((Int, Int) -> Unit)? = null,
    onResumeSavedMatch: (() -> Unit)? = null,
    onDiscardSavedMatch: (() -> Unit)? = null,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    val haptics = rememberBoardHaptics()
    var showRules by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val birdCount = remember(uiState.expansions) { WingspanCatalog.allBirdIdsFor(uiState.expansions).size }
    val botLevels = remember(uiState.seats) {
        uiState.seats.mapIndexedNotNull { idx, seat -> if (idx > 0 && seat.isBot) seat.botLevel else null }.toSet()
    }
    val summaryPills = remember(strings, uiState.expansions.size, botLevels, birdCount) {
        buildList {
            add(strings.expansionSummary(uiState.expansions.size))
            add(strings.birdsCountText(birdCount))
            val botText = strings.botSummary(botLevels)
            if (botText.isNotBlank()) add(botText)
        }
    }
    val accentGold = WingspanTokens.accentGold()

    BackHandler(onBack = onBack)

    GuildLobbyScaffold(
        title = strings.appTitle,
        subtitle = strings.passAndPlaySubtitle,
        leadingIcon = Icons.Default.Explore,
        backTestTag = "wingspan_setup_back_btn",
        onBack = onBack,
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        settingsTestTag = "wingspan_lobby_settings_btn",
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rulesTestTag = "wingspan_lobby_rules_btn",
        rootTestTag = "wingspan_setup_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = strings.seatsSummary(uiState.seats.size),
                rightSummary = strings.birdsCountText(birdCount),
                ctaLabel = strings.startExpedition,
                ctaIcon = Icons.Default.PlayArrow,
                ctaTestTag = "wingspan_start_btn",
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
            val saved = uiState.savedLocalMatch
            if (saved != null && onResumeSavedMatch != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WingspanTokens.positiveText().copy(alpha = 0.12f),
                    border = BorderStroke(1.3.dp, WingspanTokens.positiveText().copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wingspan_resume_saved_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("Resume Saved Expedition", "ادامه سفر ذخیره‌شده"),
                                color = WingspanTokens.uiTextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (isPersian) saved.progressFa else saved.progressEn,
                                color = WingspanTokens.uiTextMuted,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onResumeSavedMatch()
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("wingspan_resume_saved_btn"),
                        ) {
                            Text(
                                text = strings.t("Resume", "ادامه"),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (onDiscardSavedMatch != null) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDiscardSavedMatch()
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("wingspan_discard_saved_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.t("Discard saved match", "حذف بازی ذخیره‌شده"),
                                    tint = WingspanTokens.uiTextPrimary,
                                )
                            }
                        }
                    }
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
                summaryTestTag = "wingspan_lobby_settings_summary",
            )

            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onOpenTutorial()
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.1.dp, accentGold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("wingspan_lobby_how_to_play_btn"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    tint = accentGold,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.size(8.dp))
                Text(
                    text = strings.howToPlay,
                    color = WingspanTokens.uiTextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                )
            }

            GuildMenuSectionHeader(title = strings.tableSeatsTitle)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WingspanTokens.uiSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.1.dp, WingspanTokens.uiBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.playersLabel,
                                color = WingspanTokens.uiTextPrimary,
                                fontFamily = WingspanTokens.displayFont(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                            )
                            Text(
                                text = strings.turnsPerRound,
                                color = WingspanTokens.uiTextMuted,
                                fontSize = 10.5.sp,
                                lineHeight = 14.sp,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onSetPlayerCount(uiState.seats.size - 1)
                            },
                            enabled = uiState.seats.size > 1,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wingspan_player_count_dec"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Remove,
                                contentDescription = strings.decreasePlayers,
                                tint = if (uiState.seats.size > 1) WingspanTokens.uiTextPrimary else WingspanTokens.uiTextMuted.copy(alpha = 0.4f),
                            )
                        }
                        Text(
                            text = strings.digits(uiState.seats.size),
                            color = WingspanTokens.uiTextPrimary,
                            fontFamily = WingspanTokens.displayFont(),
                            fontWeight = FontWeight.Black,
                            fontSize = 21.sp,
                            modifier = Modifier.widthIn(min = 24.dp),
                        )
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onSetPlayerCount(uiState.seats.size + 1)
                            },
                            enabled = uiState.seats.size < 5,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("wingspan_player_count_inc"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = strings.increasePlayers,
                                tint = if (uiState.seats.size < 5) WingspanTokens.uiTextPrimary else WingspanTokens.uiTextMuted.copy(alpha = 0.4f),
                            )
                        }
                    }

                    uiState.seats.forEachIndexed { index, seat ->
                        SeatRow(
                            index = index,
                            seat = seat,
                            strings = strings,
                            onNameChange = { onUpdateSeatName(index, it) },
                            onToggleBot = { onToggleSeatBot(index) },
                        )
                    }

                    Text(
                        text = strings.t(
                            "Pass-and-play: hand the device around the table. Every other seat can be a smart bot or a human friend.",
                            "نوبتی: دستگاه را دور میز بچرخانید. هر صندلی دیگر می‌تواند ربات هوشمند یا دوست شما باشد."
                        ),
                        color = WingspanTokens.uiTextMuted,
                        fontSize = 10.5.sp,
                        lineHeight = 14.sp,
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (showSettingsSheet) {
        WingspanMatchSettingsSheet(
            uiState = uiState,
            strings = strings,
            onToggleExpansion = onToggleExpansion,
            onSelectAllExpansions = onSelectAllExpansions,
            onClearExpansions = onClearExpansions,
            onCycleBotDifficulty = onCycleBotDifficulty,
            onSetSeatBotLevel = onSetSeatBotLevel,
            onDismiss = { showSettingsSheet = false },
        )
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
private fun WingspanMatchSettingsSheet(
    uiState: WingspanUiState,
    strings: WingspanStrings,
    onToggleExpansion: (WingspanExpansion) -> Unit,
    onSelectAllExpansions: () -> Unit,
    onClearExpansions: () -> Unit,
    onCycleBotDifficulty: (Int) -> Unit,
    onSetSeatBotLevel: ((Int, Int) -> Unit)?,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildMatchSettingsSheet(
        title = strings.expeditionSettingsTitle,
        subtitle = strings.expeditionSettingsSubtitle,
        onDismiss = onDismiss,
        sheetTestTag = "wingspan_match_settings_sheet",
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
                label = {
                    Text(strings.baseOnly, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("wingspan_expansion_base_only"),
            )
            FilterChip(
                selected = uiState.expansions.size == WingspanExpansion.entries.size,
                onClick = {
                    haptics.cardTap()
                    onSelectAllExpansions()
                },
                label = {
                    Text(strings.allExpansions, maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("wingspan_expansion_all"),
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
                            .testTag("wingspan_expansion_${info.expansion.name.lowercase()}"),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }

        GuildMenuSectionHeader(title = strings.botsTitle)
        val botSeatIndices = uiState.seats.indices.filter { it > 0 && uiState.seats[it].isBot }
        if (botSeatIndices.isEmpty()) {
            Text(
                text = strings.noBotSeats,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
            )
        } else {
            botSeatIndices.forEach { idx ->
                val seat = uiState.seats[idx]
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = strings.seatBotRowTitle(idx, seat.name),
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = seat.botLevel == 1,
                            onClick = {
                                haptics.cardTap()
                                if (onSetSeatBotLevel != null) {
                                    onSetSeatBotLevel(idx, 1)
                                } else if (seat.botLevel != 1) {
                                    onCycleBotDifficulty(idx)
                                }
                            },
                            label = { Text(strings.botLevelOne, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wingspan_bot_level_${idx}_1"),
                        )
                        FilterChip(
                            selected = seat.botLevel >= 2,
                            onClick = {
                                haptics.cardTap()
                                if (onSetSeatBotLevel != null) {
                                    onSetSeatBotLevel(idx, 2)
                                } else if (seat.botLevel != 2) {
                                    onCycleBotDifficulty(idx)
                                }
                            },
                            label = { Text(strings.botLevelTwo, maxLines = 1) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("wingspan_bot_level_${idx}_2"),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SeatRow(
    index: Int,
    seat: WingspanSeatDraft,
    strings: WingspanStrings,
    onNameChange: (String) -> Unit,
    onToggleBot: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val positive = WingspanTokens.positiveText()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PixelAvatarMedallion(
            avatarId = seat.avatarId,
            ringColor = Color(seat.colorHex),
            size = 38.dp,
            isBot = index > 0 && seat.isBot,
            modifier = Modifier.testTag("wingspan_seat_avatar_$index"),
        )
        OutlinedTextField(
            value = seat.name,
            onValueChange = onNameChange,
            singleLine = true,
            label = {
                Text(
                    text = strings.seatNameLabel(index),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            modifier = Modifier
                .weight(1f)
                .testTag("wingspan_seat_name_$index"),
        )
        if (index == 0) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = positive.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, positive.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = strings.youLabel,
                    color = positive,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                )
            }
        } else {
            FilterChip(
                selected = seat.isBot,
                onClick = {
                    haptics.cardTap()
                    onToggleBot()
                },
                label = {
                    Text(
                        text = if (seat.isBot) strings.t("Bot", "ربات") else strings.t("Human", "انسان"),
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("wingspan_seat_bot_$index"),
            )
        }
    }
}

@Composable
internal fun WingspanExpansionCard(
    info: WingspanExpansionInfo,
    selected: Boolean,
    strings: WingspanStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Box(
        modifier = modifier
            .height(150.dp)
            .shadow(if (selected) 9.dp else 3.dp, shape)
            .clip(shape)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) WingspanTokens.GoldBright else WingspanTokens.Gold.copy(alpha = 0.4f),
                shape = shape,
            )
            .selectable(
                selected = selected,
                role = Role.Checkbox,
                onClick = onClick,
            ),
    ) {
        AsyncDrawableImage(
            resId = info.artRes,
            contentDescription = strings.expansion(info.expansion),
            contentScale = ContentScale.Crop,
            placeholderColor = WingspanTokens.ForestDeep,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to WingspanArtPalette.C_44101B17,
                        1.0f to WingspanArtPalette.C_F2101B17,
                    )
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(7.dp)
                .size(25.dp)
                .clip(CircleShape)
                .background(if (selected) WingspanTokens.GoldBright else WingspanArtPalette.C_77101B17)
                .border(1.dp, WingspanTokens.GoldPale.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = WingspanArtPalette.C_FF33240A,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(
                text = strings.expansion(info.expansion),
                color = WingspanArtPalette.C_FFFFF8E8,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (strings.isPersian) info.taglineFa else info.taglineEn,
                color = WingspanTokens.GoldBright,
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = (if (strings.isPersian) info.featuresFa else info.featuresEn).take(2).joinToString(" · "),
                color = WingspanArtPalette.C_FFD9CEBB,
                fontSize = 8.sp,
                lineHeight = 10.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Standalone field-guide / tutorial screen. */
@Composable
fun WingspanTutorialScreen(
    onBack: () -> Unit,
    onStartSetup: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val strings = remember(isPersian) { WingspanStrings(isPersian) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    var showRules by remember { mutableStateOf(false) }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(WingspanTokens.uiBackground)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_wingspan_hero,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholderColor = WingspanTokens.ForestDeep,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to WingspanArtPalette.C_66000000,
                                0.5f to WingspanArtPalette.C_33101B17,
                                0.82f to WingspanArtPalette.C_B3101B17,
                                1.0f to WingspanArtPalette.C_EE101B17,
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CircleIconButton(
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        onClick = onBack,
                        testTag = "wingspan_tutorial_back_btn",
                    )
                    Spacer(Modifier.weight(1f))
                    WingspanPillChip(
                        text = strings.fieldGuideTitle,
                        selected = true,
                        onClick = { showRules = true },
                        accent = WingspanTokens.GoldBright,
                        modifier = Modifier
                            .background(WingspanArtPalette.C_99101B17, RoundedCornerShape(999.dp))
                            .testTag("wingspan_tutorial_field_guide_btn"),
                    )
                }
                Text(
                    text = strings.tutorialTitle,
                    color = WingspanArtPalette.C_FFFFF8E8,
                    fontFamily = WingspanTokens.displayFont(),
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Three habitats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HabitatGuideCard(
                        Habitat.FOREST,
                        R.drawable.img_wingspan_habitat_forest,
                        strings.habitatAction(Habitat.FOREST),
                        strings.habitatGuideBody(Habitat.FOREST),
                        strings,
                        Modifier.weight(1f),
                    )
                    HabitatGuideCard(
                        Habitat.GRASSLAND,
                        R.drawable.img_wingspan_habitat_grassland,
                        strings.habitatAction(Habitat.GRASSLAND),
                        strings.habitatGuideBody(Habitat.GRASSLAND),
                        strings,
                        Modifier.weight(1f),
                    )
                    HabitatGuideCard(
                        Habitat.WETLAND,
                        R.drawable.img_wingspan_habitat_wetland,
                        strings.habitatAction(Habitat.WETLAND),
                        strings.habitatGuideBody(Habitat.WETLAND),
                        strings,
                        Modifier.weight(1f),
                    )
                }

                GuideStep(
                    number = strings.digits(1),
                    title = strings.t("Build your engine", "موتور خود را بسازید"),
                    body = strings.t(
                        "Play birds into their matching habitat rows in order. A row of 1, 3 or 5 birds raises that habitat's action payout to 2, 3 or 4. Two or four birds unlock an optional +1 bonus.",
                        "پرندگان را به‌ترتیب در ردیف زیستگاه هماهنگشان بگذارید. داشتن ۱، ۳ یا ۵ پرنده در یک ردیف، کنش آن زیستگاه را به ۲، ۳ یا ۴ افزایش می‌دهد. ۲ یا ۴ پرنده پاداش اختیاری +۱ را باز می‌کند."
                    ),
                )
                GuideStep(
                    number = strings.digits(2),
                    title = strings.t("Pay the column's eggs", "تخم‌های ستون را بپردازید"),
                    body = strings.t(
                        "Playing a bird into the 1st slot is free; slots 2–5 cost 1–4 eggs from any of your birds. Brown powers on birds in a row activate automatically whenever you take that habitat's action.",
                        "بازی پرنده در جایگاه اول رایگان است؛ جایگاه‌های ۲ تا ۵ هزینه ۱ تا ۴ تخم از پرندگان شما دارند. قدرت‌های قهوه‌ای پرندگان یک ردیف هنگام انجام کنش آن زیستگاه خودکار فعال می‌شوند."
                    ),
                )
                GuideStep(
                    number = strings.digits(3),
                    title = strings.t("Watch the round goal", "هدف دور را زیر نظر داشته باشید"),
                    body = strings.t(
                        "Each round has a unique goal. Green tiles score 5 / 2 / 1 for the majority (ties split); blue tiles give 1 VP per item up to 5. Rounds last 8, 7, 6 and 5 turns per player.",
                        "هر دور هدفی یکتا دارد. کاشی‌های سبز برای اکثریت ۵ / ۲ / ۱ امتیاز می‌دهند (تساوی تقسیم می‌شود) و کاشی‌های آبی برای هر مورد تا ۵ امتیاز می‌دهند. دورها به‌ترتیب ۸، ۷، ۶ و ۵ نوبت برای هر بازیکن هستند."
                    ),
                )
                GuideStep(
                    number = strings.digits(4),
                    title = strings.t("Count the dawn flock", "شمارش گله سپیده‌دم"),
                    body = strings.t(
                        "At game end score birds, eggs, cached food, tucked cards, your bonus card, round goals, yellow game-end bird powers, and expansion bonuses (nectar majorities, Duet charter). Most unused food breaks ties.",
                        "در پایان بازی پرندگان، تخم‌ها، غذای ذخیره‌شده، کارت‌های جاسازی‌شده، کارت امتیاز، اهداف دور، قدرت‌های پایان‌بازی زرد و پاداش‌های بسته‌ها (اکثریت شهد، پیمان دوئت) را بشمارید. غذای استفاده‌نشده بیشتر، تساوی را می‌شکند."
                    ),
                )

                // Expansion gallery
                SectionHeader(
                    title = strings.expansionsTitle,
                    subtitle = strings.t("Expand the flock any way you like.", "گله را به هر شکلی که می‌خواهید گسترش دهید."),
                )
                WingspanCatalog.expansionInfos().forEach { info ->
                    val shape = RoundedCornerShape(18.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(112.dp)
                            .clip(shape)
                            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.5f), shape),
                    ) {
                        AsyncDrawableImage(
                            resId = info.artRes,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            placeholderColor = WingspanTokens.ForestDeep,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.horizontalGradient(
                                        if (isRtl) {
                                            listOf(
                                                WingspanArtPalette.C_55101B17,
                                                WingspanArtPalette.C_B3101B17,
                                                WingspanArtPalette.C_F2101B17,
                                            )
                                        } else {
                                            listOf(
                                                WingspanArtPalette.C_F2101B17,
                                                WingspanArtPalette.C_B3101B17,
                                                WingspanArtPalette.C_55101B17,
                                            )
                                        }
                                    )
                                )
                        )
                        Column(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .fillMaxWidth(0.78f)
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.expansion(info.expansion),
                                color = WingspanArtPalette.C_FFFFF8E8,
                                fontFamily = WingspanTokens.displayFont(),
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                            )
                            Text(
                                text = (if (isPersian) info.featuresFa else info.featuresEn).joinToString(" · "),
                                color = WingspanArtPalette.C_FFE4D8C2,
                                fontSize = 9.5.sp,
                                lineHeight = 13.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                WingspanPrimaryButton(
                    text = strings.tutorialStart,
                    onClick = onStartSetup,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("wingspan_tutorial_start_btn"),
                )
            }
        }
    }

    if (showRules) {
        WingspanRulesDialog(isPersian = isPersian, onDismiss = { showRules = false })
    }
}

@Composable
private fun HabitatGuideCard(
    habitat: Habitat,
    artRes: Int,
    actionTitle: String,
    actionBody: String,
    strings: WingspanStrings,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(WingspanTokens.uiSurface)
            .border(1.dp, WingspanTokens.Gold.copy(alpha = 0.45f), shape),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(108.dp),
        ) {
            AsyncDrawableImage(
                resId = artRes,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholderColor = WingspanTokens.ForestDeep,
                modifier = Modifier.fillMaxSize(),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color.Transparent, WingspanArtPalette.C_B3101B17)))
            )
            WingspanHabitatBadge(
                habitat = habitat,
                size = 26.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp),
            )
            Text(
                text = strings.habitat(habitat),
                color = WingspanArtPalette.C_FFFFF8E8,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 7.dp, vertical = 5.dp),
            )
        }
        Column(
            modifier = Modifier.padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = actionTitle,
                color = WingspanTokens.habitatTextColor(habitat),
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = actionBody,
                color = WingspanTokens.uiTextMuted,
                fontSize = 8.5.sp,
                lineHeight = 11.sp,
                maxLines = 3,
            )
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String = "",
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(WingspanArtPalette.C_CC12201B)
                .border(1.1.dp, WingspanTokens.GoldBright.copy(alpha = 0.85f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = WingspanTokens.GoldPale,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            color = WingspanTokens.uiTextPrimary,
            fontFamily = WingspanTokens.displayFont(),
            fontWeight = FontWeight.Bold,
            fontSize = 21.sp,
        )
        Text(
            text = subtitle,
            color = WingspanTokens.uiTextMuted,
            fontSize = 11.5.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun GuideStep(
    number: String,
    title: String,
    body: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(WingspanTokens.uiSurface.copy(alpha = 0.86f))
            .border(1.dp, WingspanTokens.uiBorder, RoundedCornerShape(16.dp))
            .padding(11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(WingspanTokens.Forest),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = number,
                color = WingspanTokens.GoldPale,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Black,
                fontSize = 15.sp,
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                color = WingspanTokens.uiTextPrimary,
                fontFamily = WingspanTokens.displayFont(),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
            )
            Text(
                text = body,
                color = WingspanTokens.uiTextMuted,
                fontSize = 11.sp,
                lineHeight = 15.sp,
            )
        }
    }
}
