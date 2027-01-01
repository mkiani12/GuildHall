package com.example.games.powergrid.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.WifiTethering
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.ui.GuildLobbyBottomBar
import com.example.core.ui.GuildLobbyScaffold
import com.example.core.ui.GuildLobbySettingsSummaryCard
import com.example.core.ui.GuildMatchSettingsSheet
import com.example.core.ui.GuildMenuSectionHeader
import com.example.core.ui.NearbyPermissionStatusBanner
import com.example.core.ui.rememberNearbyPermissionGate
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMapPack
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.components.PowerGridRulesDialog
import com.example.games.powergrid.ui.theme.PowerGridTokens
import com.example.games.powergrid.viewmodel.PowerGridSeatDraft
import com.example.games.powergrid.viewmodel.PowerGridUiState

@Composable
fun PowerGridChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val haptics = rememberBoardHaptics()
    val shape = RoundedCornerShape(12.dp)
    Surface(
        onClick = {
            haptics.cardTap()
            onClick()
        },
        shape = shape,
        color = if (selected) PowerGridTokens.Copper else PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.75f),
        border = BorderStroke(
            width = if (selected) 1.6.dp else 1.dp,
            color = if (selected) PowerGridTokens.accentGold else PowerGridTokens.uiBorder,
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = PowerGridTokens.Obsidian, modifier = Modifier.size(14.dp))
            }
            Text(
                text = label,
                color = if (selected) PowerGridTokens.Obsidian else PowerGridTokens.uiTextPrimary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PowerGridSettingsSheetContent(
    uiState: PowerGridUiState,
    strings: PowerGridStrings,
    isNearby: Boolean,
    onSelectMapPack: (PowerGridMapPack) -> Unit,
    onSelectMap: (PowerGridMap) -> Unit,
    onToggleModule: (PowerGridModule) -> Unit,
    onSelectAllModules: () -> Unit,
    onClearModules: () -> Unit,
    onSetFabledCardId: (String?) -> Unit,
    onSetSeatBotLevel: (Int, Int) -> Unit,
    onSetVoiceEnabled: ((Boolean) -> Unit)? = null,
) {
    GuildMenuSectionHeader(title = strings.mapPackLabel)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PowerGridChoiceChip(
            label = strings.mapPack(PowerGridMapPack.BASE),
            selected = true,
            onClick = { onSelectMapPack(PowerGridMapPack.BASE) },
            testTag = "powergrid_mappack_${PowerGridMapPack.BASE.id}",
        )
    }
    GuildMenuSectionHeader(title = strings.mapLabel)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PowerGridChoiceChip(
            label = strings.map(PowerGridMap.GERMANY),
            selected = uiState.selectedMap == PowerGridMap.GERMANY,
            onClick = { onSelectMap(PowerGridMap.GERMANY) },
            testTag = "powergrid_map_${PowerGridMap.GERMANY.id}",
        )
        PowerGridChoiceChip(
            label = strings.map(PowerGridMap.USA),
            selected = uiState.selectedMap == PowerGridMap.USA,
            onClick = { onSelectMap(PowerGridMap.USA) },
            testTag = "powergrid_map_${PowerGridMap.USA.id}",
        )
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = PowerGridTokens.Brass.copy(alpha = 0.12f),
        border = BorderStroke(0.9.dp, PowerGridTokens.Brass.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = strings.germanyFocusNote,
            color = PowerGridTokens.accentGold,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
        )
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, PowerGridTokens.Brass.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "${strings.mapRuleLabel} · ${strings.map(uiState.selectedMap)}",
                color = PowerGridTokens.accentGold,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Black,
            )
            Text(
                text = strings.mapSubtitle(uiState.selectedMap),
                color = PowerGridTokens.uiTextMuted,
                fontSize = 10.sp,
                lineHeight = 14.sp,
            )
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        GuildMenuSectionHeader(title = strings.modulesLabel, modifier = Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(
                onClick = onSelectAllModules,
                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_modules_all"),
            ) {
                Text(strings.selectAll, color = PowerGridTokens.uiTextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = onClearModules,
                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_modules_clear"),
            ) {
                Text(strings.clearAll, color = PowerGridTokens.uiTextMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        PowerGridModule.entries.forEach { module ->
            val selected = module in uiState.modules
            Surface(
                onClick = { onToggleModule(module) },
                shape = RoundedCornerShape(14.dp),
                color = if (selected) PowerGridTokens.Copper.copy(alpha = 0.16f) else PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, if (selected) PowerGridTokens.accentGold else PowerGridTokens.uiBorder),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_module_${module.id}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (selected) PowerGridTokens.Copper else PowerGridTokens.uiSurface),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = PowerGridTokens.Obsidian, modifier = Modifier.size(14.dp))
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.module(module),
                            color = PowerGridTokens.uiTextPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = strings.moduleDescription(module),
                            color = PowerGridTokens.uiTextMuted,
                            fontSize = 9.5.sp,
                            lineHeight = 13.sp,
                        )
                    }
                }
            }
        }
    }
    if (PowerGridModule.FABLED in uiState.modules) {
        GuildMenuSectionHeader(title = strings.fabledChapterLabel)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            PowerGridChoiceChip(
                label = strings.randomChapter,
                selected = uiState.selectedFabledCardId == null,
                onClick = { onSetFabledCardId(null) },
                testTag = "powergrid_fabled_random",
            )
            PowerGridPlantCatalog.fabledCards.forEach { card ->
                PowerGridChoiceChip(
                    label = strings.fabledCard(card),
                    selected = uiState.selectedFabledCardId == card.id,
                    onClick = { onSetFabledCardId(card.id) },
                    testTag = "powergrid_fabled_${card.id}",
                )
            }
        }
        val selectedCard = PowerGridPlantCatalog.fabledCardById(uiState.selectedFabledCardId)
        Text(
            text = selectedCard?.let { strings.fabledCardDescription(it) }
                ?: strings.t("A deterministic Fabled chapter is drawn from the match seed.", "یک فصل افسانه‌ای قطعی از بذر مسابقه انتخاب می‌شود."),
            color = PowerGridTokens.uiTextMuted,
            fontSize = 9.5.sp,
            lineHeight = 13.sp,
        )
    }
    if (uiState.seats.any { it.isBot }) {
        GuildMenuSectionHeader(title = strings.botsTitle)
        uiState.seats.forEachIndexed { index, seat ->
            if (index == 0 || !seat.isBot) return@forEachIndexed
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = seat.name,
                    color = PowerGridTokens.uiTextPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(78.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                listOf(1, 2, 3).forEach { level ->
                    val label = when (level) {
                        1 -> strings.botLevelOne
                        2 -> strings.botLevelTwo
                        else -> strings.botLevelThree
                    }
                    PowerGridChoiceChip(
                        label = label,
                        selected = seat.botLevel == level,
                        onClick = { onSetSeatBotLevel(index, level) },
                        modifier = Modifier.weight(1f),
                        testTag = "powergrid_seat_bot_level_${index}_$level",
                    )
                }
            }
        }
    }
    if (isNearby && onSetVoiceEnabled != null) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.65f),
            border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.nearbyVoiceChatLabel,
                    color = PowerGridTokens.uiTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                Switch(
                    checked = uiState.nearbyVoiceChatEnabled,
                    onCheckedChange = onSetVoiceEnabled,
                    modifier = Modifier.testTag("powergrid_nearby_voice_switch"),
                )
            }
        }
    }
}

@Composable
fun PowerGridSetupScreen(
    uiState: PowerGridUiState,
    onSelectMapPack: (PowerGridMapPack) -> Unit,
    onSelectMap: (PowerGridMap) -> Unit,
    onToggleModule: (PowerGridModule) -> Unit,
    onSelectAllModules: () -> Unit,
    onClearModules: () -> Unit,
    onSetFabledCardId: (String?) -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onCycleSeatBotDifficulty: (Int) -> Unit,
    onSetSeatBotLevel: (Int, Int) -> Unit,
    onStartMatch: () -> Unit,
    onOpenTutorial: () -> Unit,
    onBack: () -> Unit,
    onResumeSavedMatch: (() -> Unit)? = null,
    onDiscardSavedMatch: (() -> Unit)? = null,
) {
    val appIsPersian = com.example.core.i18n.LocalAppStrings.current.isPersian
    val localized = remember(appIsPersian) { PowerGridStrings(appIsPersian) }
    val haptics = rememberBoardHaptics()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    val botLevels = remember(uiState.seats) {
        uiState.seats.mapIndexedNotNull { idx, seat -> if (idx > 0 && seat.isBot) seat.botLevel else null }.toSet()
    }
    val summaryPills = remember(localized, uiState.selectedMap, uiState.modules, uiState.selectedFabledCardId, uiState.seats.size, botLevels) {
        buildList {
            add(localized.map(uiState.selectedMap))
            add(if (uiState.modules.isEmpty()) localized.noModulesEnabled else localized.modulesSummary(uiState.modules.size))
            add(localized.seatsSummary(uiState.seats.size))
            val botText = localized.botSummary(botLevels)
            if (botText.isNotBlank()) add(botText)
            if (PowerGridModule.FABLED in uiState.modules) {
                PowerGridPlantCatalog.fabledCardById(uiState.selectedFabledCardId)?.let { add(localized.fabledCard(it)) }
            }
        }
    }

    BackHandler(onBack = onBack)

    GuildLobbyScaffold(
        title = localized.appTitle,
        subtitle = localized.passAndPlaySubtitle,
        leadingIcon = Icons.Default.Bolt,
        backTestTag = "powergrid_setup_back_btn",
        onBack = onBack,
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        settingsTestTag = "powergrid_lobby_settings_btn",
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rulesTestTag = "powergrid_lobby_rules_btn",
        rootTestTag = "powergrid_setup_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = localized.seatsSummary(uiState.seats.size),
                rightSummary = localized.map(uiState.selectedMap),
                ctaLabel = localized.startGrid,
                ctaIcon = Icons.Default.PlayArrow,
                ctaTestTag = "powergrid_start_btn",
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
                    color = PowerGridTokens.positiveText.copy(alpha = 0.12f),
                    border = BorderStroke(1.2.dp, PowerGridTokens.positiveText.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth().testTag("powergrid_resume_saved_banner"),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localized.resumeSavedGrid,
                                color = PowerGridTokens.uiTextPrimary,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = if (appIsPersian) saved.progressFa else saved.progressEn,
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 10.sp,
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
                            modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_resume_saved_btn"),
                        ) {
                            Text(localized.resume, fontWeight = FontWeight.Bold)
                        }
                        if (onDiscardSavedMatch != null) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDiscardSavedMatch()
                                },
                                modifier = Modifier.size(48.dp).testTag("powergrid_discard_saved_btn"),
                            ) {
                                Icon(Icons.Default.Close, contentDescription = localized.discardSavedMatch, tint = PowerGridTokens.uiTextPrimary)
                            }
                        }
                    }
                }
            }

            GuildLobbySettingsSummaryCard(
                title = localized.gridSettingsTitle,
                subtitle = localized.gridSettingsSubtitle,
                summaryPills = summaryPills,
                customizeLabel = localized.customizeLabel,
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "powergrid_lobby_settings_summary",
            )

            OutlinedButton(
                onClick = {
                    haptics.cardTap()
                    onOpenTutorial()
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.1.dp, PowerGridTokens.Brass.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_lobby_how_to_play_btn"),
            ) {
                Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(8.dp))
                Text(localized.howToPlay, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp)
            }

            GuildMenuSectionHeader(title = localized.tableSeatsTitle)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PowerGridTokens.uiSurface.copy(alpha = 0.9f),
                border = BorderStroke(1.1.dp, PowerGridTokens.uiBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localized.playersLabel,
                                color = PowerGridTokens.uiTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp,
                            )
                            Text(
                                text = localized.t("2–6 engineers · Germany map", "۲ تا ۶ مهندس · نقشه آلمان"),
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 10.5.sp,
                            )
                        }
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onSetPlayerCount(uiState.seats.size - 1)
                            },
                            enabled = uiState.seats.size > 2,
                            modifier = Modifier.size(48.dp).testTag("powergrid_player_count_dec"),
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = localized.decreasePlayers, tint = PowerGridTokens.uiTextPrimary)
                        }
                        Text(
                            text = localized.digits(uiState.seats.size),
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontWeight = FontWeight.Black,
                            fontSize = 17.sp,
                            modifier = Modifier.width(24.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onSetPlayerCount(uiState.seats.size + 1)
                            },
                            enabled = uiState.seats.size < 6,
                            modifier = Modifier.size(48.dp).testTag("powergrid_player_count_inc"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = localized.increasePlayers, tint = PowerGridTokens.uiTextPrimary)
                        }
                    }
                    uiState.seats.forEachIndexed { index, seat ->
                        PowerGridSeatRow(
                            index = index,
                            seat = seat,
                            strings = localized,
                            canEdit = true,
                            onUpdateSeatName = onUpdateSeatName,
                            onToggleSeatBot = onToggleSeatBot,
                            onCycleBotDifficulty = onCycleSeatBotDifficulty,
                        )
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        GuildMatchSettingsSheet(
            title = localized.gridSettingsTitle,
            subtitle = localized.gridSettingsSubtitle,
            onDismiss = { showSettingsSheet = false },
            sheetTestTag = "powergrid_match_settings_sheet",
        ) {
            PowerGridSettingsSheetContent(
                uiState = uiState,
                strings = localized,
                isNearby = false,
                onSelectMapPack = onSelectMapPack,
                onSelectMap = onSelectMap,
                onToggleModule = onToggleModule,
                onSelectAllModules = onSelectAllModules,
                onClearModules = onClearModules,
                onSetFabledCardId = onSetFabledCardId,
                onSetSeatBotLevel = onSetSeatBotLevel,
            )
        }
    }

    if (showRules) {
        PowerGridRulesDialog(
            isPersian = appIsPersian,
            onDismiss = { showRules = false },
            mapTitle = localized.map(uiState.selectedMap),
            mapRule = localized.mapSubtitle(uiState.selectedMap),
        )
    }
}

@Composable
fun PowerGridSeatRow(
    index: Int,
    seat: PowerGridSeatDraft,
    strings: PowerGridStrings,
    canEdit: Boolean,
    onUpdateSeatName: (Int, String) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onCycleBotDifficulty: (Int) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val color = PowerGridTokens.playerColor(seat.colorHex)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth().testTag("powergrid_seat_$index"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = seat.avatarId,
                ringColor = color,
                size = 40.dp,
                isActive = index == 0,
                isBot = seat.isBot,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                if (index == 0 || canEdit) {
                    OutlinedTextField(
                        value = seat.name,
                        onValueChange = { onUpdateSeatName(index, it) },
                        singleLine = true,
                        label = { Text(strings.editNameHint, fontSize = 9.sp) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("powergrid_seat_name_$index"),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        text = if (seat.isBot) strings.botSeat else strings.humanSeat,
                        color = if (seat.isBot) PowerGridTokens.accentGold else PowerGridTokens.positiveText,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                    if (index > 0 && seat.isBot) {
                        Text(
                            text = when (seat.botLevel) {
                                1 -> strings.botLevelOne
                                2 -> strings.botLevelTwo
                                else -> strings.botLevelThree
                            },
                            color = PowerGridTokens.uiTextMuted,
                            fontSize = 8.5.sp,
                        )
                    }
                }
            }
            if (index > 0) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onToggleSeatBot(index)
                        },
                        border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_seat_bot_$index"),
                    ) {
                        Text(
                            text = if (seat.isBot) strings.humanSeat else strings.botSeat,
                            color = PowerGridTokens.uiTextPrimary,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (seat.isBot) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onCycleBotDifficulty(index)
                            },
                            border = BorderStroke(1.dp, PowerGridTokens.Brass.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_seat_level_$index"),
                        ) {
                            Text(
                                text = strings.digits(seat.botLevel),
                                color = PowerGridTokens.accentGold,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                            )
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(PowerGridTokens.positiveText.copy(alpha = 0.15f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Text(strings.hostLabel, color = PowerGridTokens.positiveText, fontSize = 8.sp, fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun PowerGridNearbyLobbyScreen(
    uiState: PowerGridUiState,
    nearbyState: NearbyConnectionUiState,
    onBack: () -> Unit,
    onHostTable: () -> Unit,
    onScanTables: () -> Unit,
    onConnectTable: (endpointId: String, tableName: String, hostId: String?) -> Unit,
    onStopNearby: () -> Unit,
    onSelectMapPack: (PowerGridMapPack) -> Unit,
    onSelectMap: (PowerGridMap) -> Unit,
    onToggleModule: (PowerGridModule) -> Unit,
    onSelectAllModules: () -> Unit,
    onClearModules: () -> Unit,
    onSetFabledCardId: (String?) -> Unit,
    onSetPlayerCount: (Int) -> Unit,
    onSetSeatBotLevel: (Int, Int) -> Unit,
    onSetVoiceEnabled: (Boolean) -> Unit,
    onStartNearbyMatch: () -> Unit,
) {
    val appStrings = com.example.core.i18n.LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { PowerGridStrings(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val nearbyPermissionGate = rememberNearbyPermissionGate()
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    val guestSeats = remember(uiState.nearbyRoster) {
        uiState.nearbyRoster.filterNot { it.isBot || it.id == uiState.localPlayerId }
    }
    val summaryPills = remember(strings, uiState.selectedMap, uiState.modules.size, uiState.nearbyVoiceChatEnabled) {
        buildList {
            add(strings.map(uiState.selectedMap))
            add(if (uiState.modules.isEmpty()) strings.noModulesEnabled else strings.modulesSummary(uiState.modules.size))
            add(if (uiState.nearbyVoiceChatEnabled) strings.t("Voice ON", "صدا روشن") else strings.t("Voice OFF", "صدا خاموش"))
        }
    }

    BackHandler {
        onStopNearby()
        onBack()
    }

    GuildLobbyScaffold(
        title = strings.appTitle,
        subtitle = strings.nearbySubtitle,
        leadingIcon = Icons.Default.WifiTethering,
        backTestTag = "powergrid_nearby_back_btn",
        onBack = {
            onStopNearby()
            onBack()
        },
        onOpenSettings = {
            haptics.cardTap()
            showSettingsSheet = true
        },
        settingsTestTag = "powergrid_nearby_settings_btn",
        onOpenRules = {
            haptics.cardTap()
            showRules = true
        },
        rulesTestTag = "powergrid_nearby_rules_btn",
        rootTestTag = "powergrid_nearby_lobby",
        bottomBar = {
            if (nearbyState.role == NearbyRole.HOST) {
                val tableSize = maxOf(guestSeats.size + 1, uiState.seats.size).coerceIn(2, 6)
                GuildLobbyBottomBar(
                    leftSummary = "${guestSeats.size + 1}/$tableSize",
                    rightSummary = strings.map(uiState.selectedMap),
                    ctaLabel = strings.startGrid,
                    ctaIcon = Icons.Default.PlayArrow,
                    ctaTestTag = "powergrid_start_nearby_btn",
                    onCtaClick = {
                        haptics.milestoneConfirm()
                        onStartNearbyMatch()
                    },
                )
            }
        },
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            NearbyPermissionStatusBanner(
                gate = nearbyPermissionGate,
                isPersian = appStrings.isPersian,
                testTagPrefix = "powergrid_nearby_permission",
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onHostTable() }
                    },
                    border = BorderStroke(1.1.dp, PowerGridTokens.Brass.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_nearby_host_btn"),
                ) {
                    Text(strings.hostTableLabel, fontWeight = FontWeight.Bold, color = PowerGridTokens.uiTextPrimary, maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        nearbyPermissionGate.runWithPermissions { onScanTables() }
                    },
                    border = BorderStroke(1.1.dp, PowerGridTokens.uiBorder),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_nearby_scan_btn"),
                ) {
                    Text(strings.scanTablesLabel, fontWeight = FontWeight.Bold, color = PowerGridTokens.uiTextPrimary, maxLines = 1)
                }
            }
            val statusText = nearbyState.errorMessage?.takeIf { it.isNotBlank() } ?: nearbyState.statusMessage
            if (statusText.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (!nearbyState.errorMessage.isNullOrBlank()) MaterialTheme.colorScheme.errorContainer else PowerGridTokens.uiSurfaceAlt,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (!nearbyState.errorMessage.isNullOrBlank()) MaterialTheme.colorScheme.onErrorContainer else PowerGridTokens.uiTextMuted,
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
            if (nearbyState.role != NearbyRole.IDLE) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onStopNearby()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.heightIn(min = 48.dp).testTag("powergrid_nearby_stop_btn"),
                ) {
                    Text(strings.stopNearbyLabel, fontWeight = FontWeight.Bold)
                }
            }
            GuildLobbySettingsSummaryCard(
                title = strings.gridSettingsTitle,
                subtitle = strings.gridSettingsSubtitle,
                summaryPills = summaryPills,
                customizeLabel = strings.customizeLabel,
                onClick = {
                    haptics.cardTap()
                    showSettingsSheet = true
                },
                summaryTestTag = "powergrid_nearby_settings_summary",
            )
            if (nearbyState.role == NearbyRole.GUEST) {
                GuildMenuSectionHeader(title = strings.discoveredTablesLabel)
                if (nearbyState.discoveredTables.isEmpty()) {
                    Text(strings.scanPromptLabel, color = PowerGridTokens.uiTextMuted, fontSize = 10.5.sp)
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
                        color = PowerGridTokens.uiSurface.copy(alpha = 0.9f),
                        border = BorderStroke(1.1.dp, PowerGridTokens.Brass.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("powergrid_nearby_table_${table.endpointId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(table.tableName, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(strings.joinLabel, color = PowerGridTokens.accentGold, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }
            if (nearbyState.role == NearbyRole.HOST) {
                GuildMenuSectionHeader(title = strings.connectedEngineersLabel)
                if (guestSeats.isEmpty()) {
                    Text(strings.nearbyBotsHintLabel, color = PowerGridTokens.uiTextMuted, fontSize = 10.5.sp)
                }
                guestSeats.forEach { seat ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PixelAvatarMedallion(avatarId = seat.avatarId, ringColor = PowerGridTokens.Brass, size = 34.dp)
                            Text(seat.name, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text(strings.t("Guest", "مهمان"), color = PowerGridTokens.positiveText, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }
                }
            }
        }
    }

    if (showSettingsSheet) {
        GuildMatchSettingsSheet(
            title = strings.gridSettingsTitle,
            subtitle = strings.gridSettingsSubtitle,
            onDismiss = { showSettingsSheet = false },
            sheetTestTag = "powergrid_match_settings_sheet",
        ) {
            PowerGridSettingsSheetContent(
                uiState = uiState,
                strings = strings,
                isNearby = true,
                onSelectMapPack = onSelectMapPack,
                onSelectMap = onSelectMap,
                onToggleModule = onToggleModule,
                onSelectAllModules = onSelectAllModules,
                onClearModules = onClearModules,
                onSetFabledCardId = onSetFabledCardId,
                onSetSeatBotLevel = onSetSeatBotLevel,
                onSetVoiceEnabled = onSetVoiceEnabled,
            )
        }
    }
    if (showRules) {
        PowerGridRulesDialog(
            isPersian = appStrings.isPersian,
            onDismiss = { showRules = false },
            mapTitle = strings.map(uiState.selectedMap),
            mapRule = strings.mapSubtitle(uiState.selectedMap),
        )
    }
}

@Composable
fun PowerGridTutorialScreen(
    onBack: () -> Unit,
    onStartSetup: () -> Unit,
) {
    val appStrings = com.example.core.i18n.LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { PowerGridStrings(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    BackHandler(onBack = onBack)
    GuildLobbyScaffold(
        title = strings.tutorialTitle,
        subtitle = strings.tutorialSubtitle,
        leadingIcon = Icons.AutoMirrored.Filled.MenuBook,
        backTestTag = "powergrid_tutorial_back_btn",
        onBack = onBack,
        rootTestTag = "powergrid_tutorial_screen",
        bottomBar = {
            GuildLobbyBottomBar(
                leftSummary = strings.t("5 steps", "۵ گام"),
                rightSummary = strings.t("Germany · 10 modules", "آلمان · ۱۰ ماژول"),
                ctaLabel = strings.tutorialStartSetup,
                ctaIcon = Icons.Default.PlayArrow,
                ctaTestTag = "powergrid_tutorial_start_btn",
                onCtaClick = {
                    haptics.milestoneConfirm()
                    onStartSetup()
                },
            )
        },
    ) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val steps = listOf(
                Triple("01", strings.tutorialStep1Title, strings.tutorialStep1Body),
                Triple("02", strings.tutorialStep2Title, strings.tutorialStep2Body),
                Triple("03", strings.tutorialStep3Title, strings.tutorialStep3Body),
                Triple("04", strings.tutorialStep4Title, strings.tutorialStep4Body),
                Triple("05", strings.tutorialStep5Title, strings.tutorialStep5Body),
            )
            steps.forEach { (number, title, body) ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = PowerGridTokens.uiSurface.copy(alpha = 0.92f),
                    border = BorderStroke(1.1.dp, PowerGridTokens.Brass.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(PowerGridTokens.Copper.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = strings.digits(number),
                                color = PowerGridTokens.accentGold,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, color = PowerGridTokens.accentGold, fontWeight = FontWeight.Black, fontSize = 13.sp)
                            Text(body, color = PowerGridTokens.uiTextMuted, fontSize = 10.5.sp, lineHeight = 15.sp)
                        }
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Bolt, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(24.dp))
                    Text(
                        text = strings.tagline,
                        color = PowerGridTokens.uiTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}
