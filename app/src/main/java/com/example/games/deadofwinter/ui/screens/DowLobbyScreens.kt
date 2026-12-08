package com.example.games.deadofwinter.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiFind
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.HubPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.SavedLocalMatchBannerCard
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState

/**
 * Shared GuildHall gilded curved header matching Chinatown, Risk, and Terraforming Mars lobbies.
 */
@Composable
internal fun DowGuildLobbyHeader(
    title: String,
    subtitle: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
    onOpenArchive: (() -> Unit)? = null,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, headerShape)
            .clip(headerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MahoganyInk,
                        HubPalette.Crimson_FF7A1715,
                        MahoganyInk,
                    ),
                ),
            )
            .border(
                width = 1.4.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        BurnishedGold.copy(alpha = 0.45f),
                        BurnishedGoldBright.copy(alpha = 0.85f),
                    ),
                ),
                shape = headerShape,
            ),
    ) {
        GildedCornerOrnamentCanvas(
            modifier = Modifier
                .matchParentSize()
                .statusBarsPadding(),
            color = BurnishedGoldBright.copy(alpha = 0.55f),
            inset = 10.dp,
            armLength = 12.dp,
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MahoganyInk.copy(alpha = 0.88f),
                border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.8f)),
                modifier = Modifier.size(48.dp),
            ) {
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        onBack()
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag(backTestTag),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = appStrings.backLabel,
                        tint = IvoryCardSurface,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = BurnishedGoldBright.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (onOpenArchive != null) {
                Surface(
                    shape = CircleShape,
                    color = MahoganyInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onOpenArchive()
                        },
                        modifier = Modifier.testTag("dow_lobby_archive_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.MenuBook,
                            contentDescription = "Archive",
                            tint = BurnishedGoldBright,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowPassAndPlayLobbyScreen(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val haptics = rememberBoardHaptics()
    var showArchive by remember { mutableStateOf(false) }
    var editingAvatarSeat by remember { mutableStateOf<LobbySeat?>(null) }
    val scenarios = remember(uiState.settings.includedSets, uiState.settings.modules) {
        DowContent.scenariosFor(uiState.settings)
    }

    TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize().testTag("dow_pnp_lobby")) {
        Column(modifier = Modifier.fillMaxSize()) {
            DowGuildLobbyHeader(
                title = "${strings.title} · ${strings.passAndPlay}",
                subtitle = strings.subtitle,
                leadingIcon = Icons.Default.AcUnit,
                backTestTag = "dow_pnp_back_btn",
                onBack = onBack,
                onOpenArchive = { showArchive = true },
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item { Spacer(Modifier.height(4.dp)) }

                uiState.savedLocalMatch?.let { saved ->
                    item {
                        SavedLocalMatchBannerCard(
                            summary = saved,
                            gameTitle = strings.title,
                            isPersian = strings.isPersian,
                            onResume = {
                                if (viewModel.resumeSavedLocalMatch()) onStartMatch()
                            },
                            onRestart = { viewModel.discardSavedLocalMatch() },
                        )
                    }
                }

                // Expansion Sets, Full Scenario Picker, Variants, Modules & Table Rules
                item {
                    PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Tune, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "${strings.scenario} (${strings.digit(scenarios.size)})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }

                            // Included Sets (Base, The Long Night, Warring Colonies, Promos)
                            Text(
                                text = strings.t("Included Editions", "نسخه‌های فعال"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DowSet.entries.forEach { set ->
                                    FilterChip(
                                        selected = uiState.settings.hasSet(set),
                                        onClick = { viewModel.toggleSet(set) },
                                        label = { Text(if (strings.isPersian) set.labelFa else set.labelEn) },
                                        modifier = Modifier.testTag("dow_set_${set.name}"),
                                    )
                                }
                            }

                            // All Available Scenarios for the Selected Sets
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = uiState.settings.scenarioId == null,
                                    onClick = { viewModel.setScenario(null) },
                                    label = { Text(strings.t("Random Story", "داستان تصادفی")) },
                                    modifier = Modifier.testTag("dow_scenario_random"),
                                )
                                scenarios.forEach { sc ->
                                    FilterChip(
                                        selected = uiState.settings.scenarioId == sc.id,
                                        onClick = { viewModel.setScenario(sc.id) },
                                        label = {
                                            Text(
                                                text = if (strings.isPersian) sc.titleFa else sc.titleEn,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.testTag("dow_scenario_${sc.id}"),
                                    )
                                }
                            }

                            // Selected Scenario Briefing Preview
                            val chosenScenario = scenarios.firstOrNull { it.id == uiState.settings.scenarioId }
                            if (chosenScenario != null) {
                                val goal = if (uiState.settings.isHardcore()) chosenScenario.hardcoreGoal else chosenScenario.goal
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = if (strings.isPersian) chosenScenario.titleFa else chosenScenario.titleEn,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = "${strings.morale} ${strings.digit(chosenScenario.startingMorale)} · ${strings.round} ${strings.digit(chosenScenario.rounds)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = BurnishedGold,
                                            )
                                        }
                                        Text(
                                            text = if (strings.isPersian) goal.descriptionFa else goal.descriptionEn,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }

                            // All Variants (Betrayal, Co-op, Prisoner's Dilemma, Elimination, Hardcore, Despair, Lone Wolf)
                            Text(
                                text = strings.variants,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DowVariant.entries
                                    .filter { it != DowVariant.FIRST_PLAYER_VOTE }
                                    .forEach { variant ->
                                        FilterChip(
                                            selected = uiState.settings.hasVariant(variant),
                                            onClick = { viewModel.toggleVariant(variant) },
                                            label = { Text(if (strings.isPersian) variant.labelFa else variant.labelEn) },
                                            modifier = Modifier.testTag("dow_variant_${variant.name}"),
                                        )
                                    }
                            }

                            // All Expansion Modules (Raxxon, Improvements, Bandits, Random Items)
                            Text(
                                text = strings.modules,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                DowModule.entries.forEach { mod ->
                                    FilterChip(
                                        selected = uiState.settings.hasModule(mod),
                                        onClick = { viewModel.toggleModule(mod) },
                                        label = { Text(if (strings.isPersian) mod.labelFa else mod.labelEn) },
                                        modifier = Modifier.testTag("dow_module_${mod.name}"),
                                    )
                                }
                            }

                            // Crossroads, Guaranteed Betrayer & Mature Content Switches
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.t("Crossroads Narrative Deck", "دسته کارت‌های چهارراه"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Switch(
                                    checked = uiState.settings.crossroadsEnabled,
                                    onCheckedChange = viewModel::setCrossroadsEnabled,
                                    modifier = Modifier.testTag("dow_crossroads_switch"),
                                )
                            }
                            if (uiState.settings.hasVariant(DowVariant.BETRAYAL)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.t("Guaranteed Betrayer", "خیانتکار قطعی"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Switch(
                                        checked = uiState.settings.betrayalGuaranteed,
                                        onCheckedChange = viewModel::setBetrayalGuaranteed,
                                        modifier = Modifier.testTag("dow_betrayal_guaranteed_switch"),
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.t("Mature Crossroads Stories", "کارت‌های چهارراه بزرگسال"),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Switch(
                                    checked = uiState.settings.matureContentEnabled,
                                    onCheckedChange = viewModel::setMatureContentEnabled,
                                    modifier = Modifier.testTag("dow_mature_content_switch"),
                                )
                            }
                        }
                    }
                }

                // Player Seats (2-5 survivors with PixelAvatarMedallion, Bot toggle & difficulty)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${strings.survivors} (${strings.ratio(uiState.passAndPlaySeats.size, 5)})",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (uiState.passAndPlaySeats.size < 5) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.addPassAndPlaySeat()
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_pnp_add_seat_btn"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.t("Add Player", "افزودن بازیکن"))
                            }
                        }
                    }
                }

                items(uiState.passAndPlaySeats, key = { it.id }) { seat ->
                    DowLobbySeatRow(
                        seat = seat,
                        canRemove = uiState.passAndPlaySeats.size > 2,
                        strings = strings,
                        onNameChange = { viewModel.updatePassAndPlaySeatName(seat.id, it) },
                        onPickAvatar = { editingAvatarSeat = seat },
                        onCycleColor = { viewModel.cyclePassAndPlaySeatColor(seat.id) },
                        onToggleBot = { viewModel.togglePassAndPlaySeatBot(seat.id) },
                        onCycleDifficulty = { viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id) },
                        onRemove = { viewModel.removePassAndPlaySeat(seat.id) },
                    )
                }

                item {
                    GamePreparationToggleCard(
                        enabled = uiState.preparationStageEnabled,
                        canEdit = true,
                        isPersian = strings.isPersian,
                        onToggle = viewModel::setPreparationStageEnabled,
                    )
                }

                item { Spacer(Modifier.height(12.dp)) }
            }

            // Bottom Start Match CTA bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
                shadowElevation = 8.dp,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.milestoneConfirm()
                            viewModel.startPassAndPlayMatch()
                            if (viewModel.uiState.value.gameState != null) onStartMatch()
                        },
                        enabled = uiState.passAndPlaySeats.size >= 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .heightIn(min = 52.dp)
                            .testTag("dow_pnp_start_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.start,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }

    editingAvatarSeat?.let { seat ->
        ProfileAvatarPickerDialog(
            currentName = seat.name,
            currentAvatarId = seat.avatarId,
            onSave = { newName, newAvatar ->
                viewModel.updatePassAndPlaySeatName(seat.id, newName)
                viewModel.updatePassAndPlaySeatAvatar(seat.id, newAvatar)
                editingAvatarSeat = null
            },
            onDismiss = { editingAvatarSeat = null },
        )
    }

    if (showArchive) {
        DowArchiveDialog(
            strings = strings,
            initialTab = DowArchiveTab.RULES,
            onDismiss = { showArchive = false },
        )
    }
}

@Composable
private fun DowLobbySeatRow(
    seat: LobbySeat,
    canRemove: Boolean,
    strings: DowStrings,
    onNameChange: (String) -> Unit,
    onPickAvatar: () -> Unit,
    onCycleColor: () -> Unit,
    onToggleBot: () -> Unit,
    onCycleDifficulty: () -> Unit,
    onRemove: () -> Unit,
) {
    val seatColor = DeadOfWinterPalette.standeeColor(seat.colorIndex)
    val diff = DowBotDifficulty.fromNameSafe(seat.botDifficulty)
    PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onPickAvatar),
                    contentAlignment = Alignment.Center,
                ) {
                    PixelAvatarMedallion(
                        avatarId = seat.avatarId,
                        ringColor = seatColor,
                        size = 44.dp,
                        isBot = seat.isBot,
                    )
                }
                OutlinedTextField(
                    value = seat.name,
                    onValueChange = onNameChange,
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dow_seat_name_${seat.id}"),
                    label = { Text(if (seat.isBot) strings.t("AI Survivor", "بازمانده هوشمند") else strings.t("Player Name", "نام بازیکن")) },
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(seatColor)
                        .border(2.dp, BurnishedGoldBright, CircleShape)
                        .clickable(onClick = onCycleColor)
                        .testTag("dow_seat_color_${seat.id}"),
                )
                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.testTag("dow_seat_remove_${seat.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = strings.cancel,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = seat.isBot,
                    onClick = onToggleBot,
                    leadingIcon = {
                        Icon(
                            imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    },
                    label = { Text(if (seat.isBot) strings.t("Bot", "ربات") else strings.t("Human", "انسان")) },
                    modifier = Modifier.testTag("dow_seat_bot_${seat.id}"),
                )
                if (seat.isBot) {
                    FilterChip(
                        selected = true,
                        onClick = onCycleDifficulty,
                        label = { Text(if (strings.isPersian) diff.labelFa else diff.labelEn) },
                        modifier = Modifier.testTag("dow_seat_diff_${seat.id}"),
                    )
                }
            }
        }
    }
}

@Composable
fun DowNearbyLobbyScreen(
    uiState: DowUiState,
    nearbyState: NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
) {
    val context = LocalContext.current
    val haptics = rememberBoardHaptics()
    var showHostLeaveDialog by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { }

    val handleBack = {
        if (nearbyState.role == NearbyRole.HOST && nearbyState.connectedEndpoints.isNotEmpty()) {
            showHostLeaveDialog = true
        } else {
            viewModel.stopNearbySession()
            onBack()
        }
    }
    BackHandler(onBack = handleBack)

    TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            DowGuildLobbyHeader(
                title = "${strings.title} · ${strings.nearby}",
                subtitle = strings.t("Local Wi-Fi & Bluetooth Table", "میز محلی وای‌فای و بلوتوث"),
                leadingIcon = Icons.Default.WifiFind,
                backTestTag = "dow_nearby_back_btn",
                onBack = handleBack,
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                if (!NearbyRadioHelper.hasAllRequiredPermissions(context)) {
                                    permissionLauncher.launch(NearbyRadioHelper.requiredPermissions())
                                } else {
                                    haptics.cardTap()
                                    viewModel.startNearbyHost()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("dow_nearby_host_btn"),
                        ) {
                            Icon(Icons.Default.Groups, contentDescription = null, tint = IvoryCardSurface)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.t("Host Table", "میزبانی میز"), color = IvoryCardSurface, fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                if (!NearbyRadioHelper.hasAllRequiredPermissions(context)) {
                                    permissionLauncher.launch(NearbyRadioHelper.requiredPermissions())
                                } else {
                                    haptics.cardTap()
                                    viewModel.startNearbyScan()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("dow_nearby_join_btn"),
                        ) {
                            Icon(Icons.Default.BluetoothConnected, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.t("Find Table", "جست‌وجوی میز"))
                        }
                    }
                }

                if (nearbyState.statusMessage.isNotBlank()) {
                    item {
                        PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = nearbyState.statusMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                    data = Uri.fromParts("package", context.packageName, null)
                                                },
                                            )
                                        }
                                    },
                                ) {
                                    Text(strings.t("Permissions", "مجوزها"))
                                }
                            }
                        }
                    }
                }

                // Shared GuildHall Nearby Host Voice Policy Card
                item {
                    NearbyHostVoicePolicyCard(
                        isHost = nearbyState.role == NearbyRole.HOST,
                        isConnectedToHost = nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId != null,
                        voiceChatEnabled = uiState.nearbyVoiceChatEnabled,
                        isPersian = strings.isPersian,
                        onToggleVoiceChat = viewModel::setNearbyVoiceChatEnabled,
                    )
                }

                // Discovered Tables (for guests)
                if (nearbyState.discoveredTables.isNotEmpty()) {
                    items(nearbyState.discoveredTables, key = { it.endpointId }) { table ->
                        PressableTabletopCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { viewModel.connectToNearbyTable(table.endpointId, table.tableName) },
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = table.tableName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = strings.t("Join", "پیوستن"),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ImperialJade,
                                )
                            }
                        }
                    }
                }

                // Connected Roster (with Host Add/Remove AI Bot controls)
                if (uiState.nearbyRoster.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.survivors} (${strings.ratio(uiState.nearbyRoster.size, 5)})",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            if (nearbyState.role == NearbyRole.HOST && uiState.nearbyRoster.size < 5) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        viewModel.addNearbyBot()
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 44.dp)
                                        .testTag("dow_nearby_add_bot_btn"),
                                ) {
                                    Icon(Icons.Default.SmartToy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.t("Add Bot", "افزودن ربات"))
                                }
                            }
                        }
                    }
                    items(uiState.nearbyRoster, key = { it.id }) { seat ->
                        PressableTabletopCard(onClick = {}, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = seat.avatarId,
                                    ringColor = DeadOfWinterPalette.standeeColor(seat.colorIndex),
                                    size = 40.dp,
                                    isBot = seat.isBot,
                                )
                                Text(
                                    text = seat.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                if (seat.host) {
                                    Text(
                                        text = strings.t("Host", "میزبان"),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = BurnishedGold,
                                    )
                                } else if (nearbyState.role == NearbyRole.HOST && seat.isBot) {
                                    IconButton(
                                        onClick = { viewModel.removeNearbyBot(seat.id) },
                                        modifier = Modifier.testTag("dow_nearby_remove_bot_${seat.id}"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = strings.cancel,
                                            tint = MaterialTheme.colorScheme.error,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (nearbyState.role == NearbyRole.HOST) {
                    item {
                        GamePreparationToggleCard(
                            enabled = uiState.preparationStageEnabled,
                            canEdit = true,
                            isPersian = strings.isPersian,
                            onToggle = viewModel::setPreparationStageEnabled,
                        )
                    }
                }
            }

            if (nearbyState.role == NearbyRole.HOST) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.4f)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.milestoneConfirm()
                                viewModel.startNearbyMatchAsHost()
                                if (viewModel.uiState.value.gameState != null) onStartMatch()
                            },
                            enabled = uiState.nearbyRoster.size >= 2,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 560.dp)
                                .heightIn(min = 52.dp)
                                .testTag("dow_nearby_start_btn"),
                        ) {
                            Text(
                                text = strings.start,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showHostLeaveDialog) {
        HostLeaveOrTerminateDialog(
            isPersian = strings.isPersian,
            isOnline = false,
            isLobby = true,
            onTerminateGame = {
                showHostLeaveDialog = false
                viewModel.stopNearbySession()
                onBack()
            },
            onStay = { showHostLeaveDialog = false },
        )
    }
}
