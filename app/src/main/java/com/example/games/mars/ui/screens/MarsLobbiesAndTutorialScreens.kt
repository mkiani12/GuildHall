package com.example.games.mars.ui.screens

import com.example.core.theme.MarsPalette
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.PressableTabletopCard
import com.example.core.ui.ResumeOrRestartMatchDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.core.ui.TranslucentObsidianChip
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.CorpStartingBundleChips
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState

/**
 * Shared GuildHall gilded curved header matching Risk and Chinatown lobbies.
 */
@Composable
private fun MarsGuildLobbyHeader(
    title: String,
    subtitle: String,
    badgeText: String,
    leadingIcon: ImageVector,
    backTestTag: String,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val headerShape = RoundedCornerShape(bottomStart = 26.dp, bottomEnd = 26.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, headerShape)
            .clip(headerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MarsPalette.Mahogany_FF1F110E,
                        MarsPalette.Mahogany_FF391412,
                        MarsPalette.Mahogany_FF1A0E0C,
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

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (appStrings.isPersian) 0.sp else 1.1.sp,
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            TranslucentObsidianChip(
                borderColor = BurnishedGoldBright.copy(alpha = 0.72f),
                backgroundColor = MarsPalette.AlphaCCMahogany_CC120908,
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@Composable
private fun MarsGuildSectionHeading(
    title: String,
    icon: ImageVector,
    isPersian: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = LacquerRed.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (isPersian) 0.sp else 0.9.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Pass & Play and 14-Generation Solo Terraforming Setup Screen.
 * Follows the unified GuildHall tabletop design system (Light & Dark adaptive).
 */
@Composable
fun MarsPassAndPlaySetupScreen(
    uiState: MarsUiState,
    viewModel: MarsSessionViewModel,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
    savedLocalMatch: SavedLocalMatchSummary? = uiState.savedLocalMatch,
    onResumeSavedMatch: () -> Unit = {
        if (viewModel.resumeSavedLocalMatch()) {
            onStartMatch()
        }
    },
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    var showResumeDialog by remember { mutableStateOf(false) }
    BackHandler { onBack() }

    val seatCountLabel = if (uiState.isSoloSelected) {
        if (strings.isPersian) "تک‌نفره" else "1P Solo"
    } else {
        "${uiState.passAndPlaySeats.size}P"
    }
    val botCount = if (uiState.isSoloSelected) 0 else uiState.passAndPlaySeats.count { it.isBot }
    val humanCount = if (uiState.isSoloSelected) 1 else uiState.passAndPlaySeats.size - botCount

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            Surface(
                color = if (isDark) MarsPalette.AlphaF5Mahogany_F5180E0C else MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                shadowElevation = 14.dp,
                border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.55f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (uiState.isSoloSelected) strings.soloLabel else strings.multiplayerLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = if (strings.isPersian) {
                                "$humanCount انسان · $botCount ربات"
                            } else {
                                "$humanCount Human · $botCount AI"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            if (savedLocalMatch != null) {
                                showResumeDialog = true
                            } else {
                                viewModel.startLocalMatch()
                                if (viewModel.uiState.value.matchState != null) {
                                    onStartMatch()
                                }
                            }
                        },
                        cornerRadius = 16.dp,
                        contentPaddingVertical = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 580.dp)
                            .heightIn(min = 54.dp)
                            .testTag("mars_launch_mission_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.RocketLaunch,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = strings.launchMissionBtn,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mars_pass_play_setup"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = innerPadding.calculateBottomPadding()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                    val soloGenCount = if (uiState.preludeEnabled) 12 else 14
                    val totalCorpsDisplay = 12 + (if (uiState.preludeEnabled) 5 else 0) + (if (uiState.bonusExpansionsEnabled) 7 else 0)
                    val baseCards = if (uiState.corporateEraEnabled || uiState.isSoloSelected) 208 else 137
                    val totalCardsDisplay = baseCards + (if (uiState.preludeEnabled) 42 else 0) + (if (uiState.bonusExpansionsEnabled) 55 else 0)
                    MarsGuildLobbyHeader(
                        title = strings.title,
                        subtitle = if (strings.isPersian) {
                            "اطلس ۶۱ خانه‌ای · $totalCorpsDisplay شرکت · $totalCardsDisplay کارت"
                        } else {
                            "61-HEX THARSIS ATLAS · $totalCorpsDisplay CORPS · $totalCardsDisplay CARDS"
                        },
                        badgeText = seatCountLabel,
                        leadingIcon = Icons.Default.Public,
                        backTestTag = "mars_setup_back_btn",
                        onBack = onBack,
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .widthIn(max = 620.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        // Mode Switcher: 14-Gen / 12-Gen Solo vs 2-5 Players
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            ModeSelectionCard(
                                icon = Icons.Default.Public,
                                title = strings.soloModeTitle(uiState.preludeEnabled),
                                subtitle = if (strings.isPersian) "شروع TR ۱۴ · $soloGenCount نسل مهلت" else "TR 14 · ${soloGenCount}-Gen Race",
                                selected = uiState.isSoloSelected,
                                accent = ImperialJade,
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.setSoloMode(true)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mars_mode_solo_btn"),
                            )
                        ModeSelectionCard(
                            icon = Icons.Default.Groups,
                            title = strings.multiplayerLabel,
                            subtitle = if (strings.isPersian) "انسان + ربات هوشمند" else "Humans + Smart AI",
                            selected = !uiState.isSoloSelected,
                            accent = LacquerRed,
                            onClick = {
                                haptics.cardTap()
                                viewModel.setSoloMode(false)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mars_mode_multi_btn"),
                        )
                    }

                    // Ruleset & Draft Configuration Card
                    MarsGuildSectionHeading(
                        title = if (strings.isPersian) "تنظیمات ماموریت" else "MISSION CONFIGURATION",
                        icon = Icons.Default.Tune,
                        isPersian = strings.isPersian,
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.55f)),
                        shadowElevation = 3.dp,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (uiState.corporateEraEnabled || uiState.isSoloSelected) strings.corporateEraLabel else strings.standardRulesLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (strings.isPersian) "تولید پایه ۰ و کل ۲۰۸ کارت رسمی" else "0 starting production & full 208-card deck",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.corporateEraEnabled || uiState.isSoloSelected,
                                    enabled = !uiState.isSoloSelected,
                                    onCheckedChange = { viewModel.setCorporateEra(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = IvoryCardSurface,
                                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                                    ),
                                )
                            }

                            if (!uiState.isSoloSelected) {
                                BrassOrnamentDivider()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = strings.draftToggleLabel,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (strings.isPersian) "درفت نوبتی ۴ کارت از نسل دوم" else "Alternating 4-card draft from Generation 2",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Switch(
                                        checked = uiState.draftEnabled,
                                        onCheckedChange = { viewModel.setDraftEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = IvoryCardSurface,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                                        ),
                                    )
                                }
                            }

                            BrassOrnamentDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.preludeToggleLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = strings.preludeToggleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.preludeEnabled,
                                    onCheckedChange = { viewModel.setPreludeEnabled(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = IvoryCardSurface,
                                        checkedTrackColor = MarsTokens.CardPreludePink,
                                    ),
                                    modifier = Modifier.testTag("mars_prelude_toggle_switch"),
                                )
                            }

                            BrassOrnamentDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.expansionsToggleLabel,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = strings.expansionsToggleSubtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = uiState.bonusExpansionsEnabled,
                                    onCheckedChange = { viewModel.setBonusExpansionsEnabled(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = IvoryCardSurface,
                                        checkedTrackColor = MarsTokens.OceanCerulean,
                                    ),
                                    modifier = Modifier.testTag("mars_expansions_toggle_switch"),
                                )
                            }
                        }
                    }

                    if (!uiState.isSoloSelected) {
                        GamePreparationToggleCard(
                            enabled = uiState.preparationStageEnabled,
                            canEdit = true,
                            isPersian = strings.isPersian,
                            onToggle = viewModel::setPreparationStageEnabled,
                            switchTestTag = "mars_prep_toggle_switch",
                        )
                    }

                    // Player Count & Roster (2-5 Players)
                    if (!uiState.isSoloSelected) {
                        MarsGuildSectionHeading(
                            title = if (strings.isPersian) "تعداد شرکت‌ها و بازیکنان" else "MEGACORPORATION SEATS",
                            icon = Icons.Default.Groups,
                            isPersian = strings.isPersian,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            (2..5).forEach { count ->
                                val sel = uiState.passAndPlaySeats.size == count
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        viewModel.setPassAndPlayPlayerCount(count)
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (sel) 1.5.dp else 1.dp,
                                        color = if (sel) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${count}P",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (sel) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }

                        var editingAvatarSeatIndex by remember { mutableStateOf<Int?>(null) }

                        uiState.passAndPlaySeats.forEachIndexed { idx, seat ->
                            val seatColor = Color(MarsSessionViewModel.SEAT_COLORS[seat.colorIndex.coerceIn(0, 4)])
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.3.dp, seatColor.copy(alpha = 0.65f)),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.cardTap()
                                                editingAvatarSeatIndex = idx
                                            }
                                            .testTag("mars_pnp_seat_avatar_$idx"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        PixelAvatarMedallion(
                                            avatarId = seat.avatarId,
                                            ringColor = seatColor,
                                            size = 38.dp,
                                            isBot = seat.isBot,
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                haptics.cardTap()
                                                viewModel.cyclePassAndPlaySeatColor(idx)
                                            }
                                            .testTag("mars_pnp_seat_color_$idx"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(CircleShape)
                                                .background(seatColor)
                                                .border(1.5.dp, BurnishedGoldBright, CircleShape),
                                        )
                                    }
                                    OutlinedTextField(
                                        value = seat.name,
                                        onValueChange = { viewModel.updatePassAndPlaySeatName(idx, it) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (idx > 0) {
                                        Surface(
                                            onClick = {
                                                haptics.cardTap()
                                                viewModel.togglePassAndPlaySeatBot(idx)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (seat.isBot) {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.tertiaryContainer
                                            },
                                            border = BorderStroke(
                                                1.dp,
                                                if (seat.isBot) ImperialJade else BurnishedGold,
                                            ),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            ) {
                                                Icon(
                                                    imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                                    contentDescription = null,
                                                    tint = if (seat.isBot) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = if (seat.isBot) "AI" else (if (strings.isPersian) "انسان" else "Human"),
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                    color = if (seat.isBot) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        editingAvatarSeatIndex?.let { editIdx ->
                            val targetSeat = uiState.passAndPlaySeats.getOrNull(editIdx)
                            if (targetSeat != null) {
                                ProfileAvatarPickerDialog(
                                    currentName = targetSeat.name,
                                    currentAvatarId = targetSeat.avatarId,
                                    onSave = { newName, newAvatar ->
                                        viewModel.updatePassAndPlaySeatName(editIdx, newName)
                                        viewModel.updatePassAndPlaySeatAvatar(editIdx, newAvatar)
                                        editingAvatarSeatIndex = null
                                    },
                                    onDismiss = { editingAvatarSeatIndex = null },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    if (showResumeDialog && savedLocalMatch != null) {
        val marsTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.MARS_ID)?.title(strings.isPersian) ?: "Terraforming Mars"
        }
        ResumeOrRestartMatchDialog(
            gameTitle = marsTitle,
            summary = savedLocalMatch,
            isPersian = strings.isPersian,
            onResume = {
                showResumeDialog = false
                onResumeSavedMatch()
            },
            onRestart = {
                showResumeDialog = false
                viewModel.restartLocalMatch()
                if (viewModel.uiState.value.matchState != null) {
                    onStartMatch()
                }
            },
            onDismiss = { showResumeDialog = false },
        )
    }

    uiState.activePreparation?.let { prep ->
        GamePreparationOverlay(
            state = prep,
            localSeatId = null,
            isPassAndPlay = true,
            isHostOrLocal = true,
            isPersian = strings.isPersian,
            onRollDie = viewModel::rollPreparationDie,
            onRollAllRemaining = viewModel::rollAllPendingPreparationDice,
            onPickColor = viewModel::pickPreparationColor,
            onLaunchMatch = viewModel::launchPreparedMatch,
            onCancel = viewModel::cancelPreparation,
        )
    }
}

@Composable
private fun ModeSelectionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val containerColor = when {
        selected && isDark -> accent.copy(alpha = 0.22f)
        selected -> accent.copy(alpha = 0.12f)
        else -> MaterialTheme.colorScheme.surface
    }
    val borderBrush = if (selected) {
        Brush.linearGradient(listOf(accent, BurnishedGoldBright, accent))
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outline.copy(alpha = 0.55f),
                MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
            ),
        )
    }

    PressableTabletopCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        containerColor = containerColor,
        borderBrush = borderBrush,
        borderWidth = if (selected) 2.dp else 1.dp,
        elevation = if (selected) 7.dp else 3.dp,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.24f else 0.14f))
                    .border(1.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Nearby Local P2P Lobby for Terraforming Mars (Bluetooth / Wi-Fi Direct + Local P2P Voice Priority).
 * Unified with GuildHall tabletop styling, shared NearbyHostVoicePolicyCard, and HostLeaveOrTerminateDialog.
 */
@Composable
fun MarsNearbyLobbyScreen(
    uiState: MarsUiState,
    nearbyState: NearbyConnectionUiState,
    viewModel: MarsSessionViewModel,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val requiredPerms = remember { NearbyRadioHelper.requiredPermissions() }
    var showHostLeaveConfirm by remember { mutableStateOf(false) }

    val handleBackRequest: () -> Unit = {
        if (nearbyState.role == NearbyRole.HOST) {
            showHostLeaveConfirm = true
        } else {
            viewModel.stopNearbySession()
            onBack()
        }
    }

    val hostPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.all { it }) viewModel.hostNearbyTable()
    }
    val scanPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.all { it }) viewModel.scanNearbyTables()
    }

    BackHandler { handleBackRequest() }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        TabletopAtmosphereBackground(
            modifier = Modifier
                .fillMaxSize()
                .testTag("mars_nearby_lobby"),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                MarsGuildLobbyHeader(
                    title = "${strings.title} · ${if (strings.isPersian) "شبکه محلی" else "Nearby P2P"}",
                    subtitle = nearbyState.statusMessage.ifBlank {
                        if (strings.isPersian) "بلوتوث و وای‌فای مستقیم بدون اینترنت" else "BLUETOOTH & WI-FI DIRECT TABLE"
                    },
                    badgeText = "${uiState.nearbyRoster.size}/5",
                    leadingIcon = Icons.Default.BluetoothConnected,
                    backTestTag = "mars_nearby_back_btn",
                    onBack = handleBackRequest,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .widthIn(max = 620.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    nearbyState.errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.2.dp, LacquerRed),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = err,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                        },
                                        border = BorderStroke(1.dp, BurnishedGold),
                                    ) { Text("Bluetooth", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                        },
                                        border = BorderStroke(1.dp, BurnishedGold),
                                    ) { Text("Wi-Fi", fontSize = 11.sp) }
                                    OutlinedButton(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                                )
                                            }
                                        },
                                        border = BorderStroke(1.dp, BurnishedGold),
                                    ) { Text("App Settings", fontSize = 11.sp) }
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.cardTap()
                                hostPermLauncher.launch(requiredPerms)
                            },
                            shimmer = false,
                            cornerRadius = 14.dp,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (strings.isPersian) "میزبانی میز" else "Host Table",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                scanPermLauncher.launch(requiredPerms)
                            },
                            border = BorderStroke(1.3.dp, BurnishedGold),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Default.WifiFind, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (strings.isPersian) "جستجوی میز" else "Scan Tables",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }

                    if (nearbyState.discoveredTables.isNotEmpty()) {
                        MarsGuildSectionHeading(
                            title = if (strings.isPersian) "میزهای یافت‌شده" else "DISCOVERED TABLES",
                            icon = Icons.Default.WifiFind,
                            isPersian = strings.isPersian,
                        )
                        nearbyState.discoveredTables.forEach { table ->
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    viewModel.joinNearbyTable(table.endpointId, table.tableName)
                                },
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.3.dp, ImperialJade),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = table.tableName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = if (strings.isPersian) "ورود" else "JOIN",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = ImperialJade,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.nearbyRoster.isNotEmpty()) {
                        MarsGuildSectionHeading(
                            title = if (strings.isPersian) {
                                "شرکت‌های نشسته (${uiState.nearbyRoster.size}/۵)"
                            } else {
                                "SEATED MEGACORPORATIONS (${uiState.nearbyRoster.size}/5)"
                            },
                            icon = Icons.Default.Groups,
                            isPersian = strings.isPersian,
                        )
                        uiState.nearbyRoster.forEach { seat ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val seatColor = Color(MarsSessionViewModel.SEAT_COLORS[seat.colorIndex.coerceIn(0, 4)])
                                    PixelAvatarMedallion(
                                        avatarId = seat.avatarId,
                                        ringColor = seatColor,
                                        size = 34.dp,
                                        isActive = seat.host,
                                        isBot = seat.isBot,
                                    )
                                    val roleSuffix = when {
                                        seat.host -> if (strings.isPersian) " (میزبان)" else " (Host)"
                                        seat.isBot -> if (strings.isPersian) " (ربات)" else " (AI)"
                                        else -> ""
                                    }
                                    Text(
                                        text = "${seat.name}$roleSuffix",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (nearbyState.role == NearbyRole.HOST && seat.isBot) {
                                        IconButton(
                                            onClick = { viewModel.removeNearbyBotSeat(seat.id) },
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("mars_nearby_remove_bot_${seat.id}"),
                                        ) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = if (strings.isPersian) "حذف ربات" else "Remove AI",
                                                tint = MaterialTheme.colorScheme.error,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        NearbyHostVoicePolicyCard(
                            isHost = nearbyState.role == NearbyRole.HOST,
                            isConnectedToHost = nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId != null,
                            voiceChatEnabled = uiState.nearbyVoiceChatEnabled,
                            isPersian = strings.isPersian,
                            onToggleVoiceChat = { viewModel.toggleNearbyVoiceChat(it) },
                        )

                        if (nearbyState.role == NearbyRole.HOST || nearbyState.role == NearbyRole.GUEST) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.2.dp, MarsTokens.CardPreludePink.copy(alpha = 0.65f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (uiState.corporateEraEnabled) strings.corporateEraLabel else strings.standardRulesLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = if (strings.isPersian) "تولید پایه ۰ و کل ۲۰۸ کارت رسمی" else "0 starting production & full 208-card deck",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = uiState.corporateEraEnabled,
                                            enabled = nearbyState.role == NearbyRole.HOST,
                                            onCheckedChange = { viewModel.setCorporateEra(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = IvoryCardSurface,
                                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            modifier = Modifier.testTag("mars_nearby_corp_era_switch"),
                                        )
                                    }
                                    BrassOrnamentDivider()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.draftToggleLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = if (strings.isPersian) "درفت نوبتی ۴ کارت از نسل دوم" else "Alternating 4-card draft from Generation 2",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = uiState.draftEnabled,
                                            enabled = nearbyState.role == NearbyRole.HOST,
                                            onCheckedChange = { viewModel.setDraftEnabled(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = IvoryCardSurface,
                                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                            ),
                                            modifier = Modifier.testTag("mars_nearby_draft_switch"),
                                        )
                                    }
                                    BrassOrnamentDivider()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.preludeToggleLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = strings.preludeToggleSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = uiState.preludeEnabled,
                                            enabled = nearbyState.role == NearbyRole.HOST,
                                            onCheckedChange = { viewModel.setPreludeEnabled(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = IvoryCardSurface,
                                                checkedTrackColor = MarsTokens.CardPreludePink,
                                            ),
                                            modifier = Modifier.testTag("mars_nearby_prelude_toggle_switch"),
                                        )
                                    }
                                    BrassOrnamentDivider()
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = strings.expansionsToggleLabel,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            Text(
                                                text = strings.expansionsToggleSubtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Switch(
                                            checked = uiState.bonusExpansionsEnabled,
                                            enabled = nearbyState.role == NearbyRole.HOST,
                                            onCheckedChange = { viewModel.setBonusExpansionsEnabled(it) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = IvoryCardSurface,
                                                checkedTrackColor = MarsTokens.OceanCerulean,
                                            ),
                                            modifier = Modifier.testTag("mars_nearby_expansions_toggle_switch"),
                                        )
                                    }
                                }
                            }
                            GamePreparationToggleCard(
                                enabled = uiState.preparationStageEnabled,
                                canEdit = nearbyState.role == NearbyRole.HOST,
                                isPersian = strings.isPersian,
                                onToggle = viewModel::setPreparationStageEnabled,
                                switchTestTag = "mars_nearby_prep_toggle_switch",
                            )
                        }

                        if (nearbyState.role == NearbyRole.HOST) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        viewModel.addNearbyBotSeat()
                                    },
                                    enabled = uiState.nearbyRoster.size < 5,
                                    border = BorderStroke(1.3.dp, BurnishedGold),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (strings.isPersian) "افزودن ربات" else "Add AI Corp",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                BeveledLacquerCtaButton(
                                    onClick = {
                                        haptics.cardTap()
                                        viewModel.startNearbyMatch()
                                    },
                                    enabled = uiState.nearbyRoster.size >= 2,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.weight(1.2f),
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = IvoryCardSurface)
                                    Text(
                                        text = if (strings.isPersian) "شروع بازی" else "Launch Match",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showHostLeaveConfirm) {
        HostLeaveOrTerminateDialog(
            isPersian = strings.isPersian,
            isOnline = false,
            isLobby = true,
            onTerminateGame = {
                showHostLeaveConfirm = false
                viewModel.stopNearbySession()
                onBack()
            },
            onLeaveKeepOpen = null,
            onStay = { showHostLeaveConfirm = false },
        )
    }

    uiState.activePreparation?.let { prep ->
        GamePreparationOverlay(
            state = prep,
            localSeatId = uiState.localPlayerId,
            isPassAndPlay = false,
            isHostOrLocal = nearbyState.role == NearbyRole.HOST,
            isPersian = strings.isPersian,
            onRollDie = viewModel::rollPreparationDie,
            onRollAllRemaining = null,
            onPickColor = viewModel::pickPreparationColor,
            onLaunchMatch = viewModel::launchPreparedMatch,
            onCancel = viewModel::cancelPreparation,
        )
    }
}

/**
 * Clean 3-Tab Quick-Reference Terraforming Mars Rules Codex styled in the GuildHall theme.
 */
@Composable
fun MarsRulesCodexDialog(
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val corpCount = MarsCorpCatalog.allCorporations.size
    val tabs = if (strings.isPersian) {
        listOf("اصول بازی", "پروژه و افتخار", "$corpCount شرکت")
    } else {
        listOf("Core Rules", "Projects & VP", "$corpCount Corps")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.5.dp, BurnishedGold),
            shadowElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mars_rules_codex"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.rulesTitle,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Segmented Codex Tabs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    tabs.forEachIndexed { idx, label ->
                        val active = idx == selectedTab
                        Surface(
                            onClick = { selectedTab = idx },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (active) BurnishedGoldBright else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.height(360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (selectedTab) {
                        0 -> {
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "هدف و پایان بازی" else "Objective & Game End",
                                    body = if (strings.isPersian) {
                                        "دما را به +۸°C، اکسیژن را به ۱۴٪ و ۹ اقیانوس را تکمیل کنید. هر گام افزایش +۱ TR می‌دهد که هم درآمد سالانه M€ و هم امتیاز پایان بازی است."
                                    } else {
                                        "Max Temperature (+8°C), Oxygen (14%), and Oceans (9). Every step grants +1 TR — increasing both your Generation M€ income and final Victory Points."
                                    },
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "پاداش‌های آستانه نقشه" else "Global Track Threshold Bonuses",
                                    body = if (strings.isPersian) {
                                        "• دما ۲۴- و ۲۰- درجه: +۱ تولید گرما\n• دما ۰ درجه: ساخت ۱ اقیانوس رایگان\n• اکسیژن ۸٪: +۱ گام دما\n• همسایگی هر اقیانوس: +۲ M€ پاداش فوری"
                                    } else {
                                        "• Temp -24°C & -20°C: +1 Heat production\n• Temp 0°C: Place 1 Free Ocean\n• Oxygen 8%: +1 Temperature step\n• Adjacent to any Ocean: +2 M€ rebate per ocean"
                                    },
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "چرخه هر نسل" else "Generation Flow",
                                    body = if (strings.isPersian) {
                                        "۱) پژوهش (خرید کارت ۳ M€)\n۲) اقدام‌ها (۱ تا ۲ اقدام در هر نوبت تا عبور همه)\n۳) تولید (درآمد M€ = TR + تولید M€؛ انرژی اضافه به گرما تبدیل می‌شود)"
                                    } else {
                                        "1) Research: Draft/buy projects for 3 M€ each.\n2) Actions: Take 1–2 actions per turn until everyone passes.\n3) Production: Gain resources equal to production (M€ = TR + Prod); unspent Energy becomes Heat."
                                    },
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "بسته پیش‌درآمد (Prelude)" else "Prelude Expansion Rules",
                                    body = if (strings.isPersian) {
                                        "۳۵ کارت پیش‌درآمد، ۵ شرکت جدید و ۷ کارت پروژه اضافه می‌شود. هر بازیکن ۴ پیش‌درآمد می‌گیرد و ۲ عدد را رایگان انتخاب و پیش از آغاز نسل اول بازی می‌کند. در حالت تک‌نفره مهلت بازی ۱۲ نسل است."
                                    } else {
                                        "Adds 35 Prelude cards, 5 Prelude corporations, and 7 project cards. During setup each player chooses 2 of 4 Preludes for free and plays them in turn order before Generation 1 actions. Solo limit is reduced to 12 Generations."
                                    },
                                )
                            }
                        }

                        1 -> {
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "پروژه‌های استاندارد" else "Standard Projects",
                                    body = if (strings.isPersian) {
                                        "فروش کارت (+۱ M€/کارت) · نیروگاه (۱۱ M€) · شهاب‌سنگ (۱۴ M€) · اقیانوس (۱۸ M€) · فضای سبز (۲۳ M€) · شهر (۲۵ M€، +۱ تولید M€)"
                                    } else {
                                        "Sell Patents (+1 M€/card) · Power Plant (11 M€) · Asteroid (14 M€) · Aquifer (18 M€) · Greenery (23 M€) · City (25 M€, +1 M€ prod)"
                                    },
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "افتخارات و جوایز" else "Milestones (8 M€ · 5 VP) & Awards (8/14/20 M€)",
                                    body = if (strings.isPersian) {
                                        "دستاوردها (حداکثر ۳ مورد، ۵ امتیاز): زمینی‌ساز (۳۵ TR)، شهردار (۳ شهر)، باغبان (۳ فضای سبز)، سازنده (۸ برچسب ساختمان)، برنامه‌ریز (۱۶ کارت).\nجوایز (حداکثر ۳ مورد، ۵/۲ امتیاز): زمین‌دار، بانکدار، دانشمند، حرارت‌ساز، معدنچی."
                                    } else {
                                        "Milestones (max 3): Terraformer 35 TR, Mayor 3 Cities, Gardener 3 Greeneries, Builder 8 Building tags, Planner 16 cards.\nAwards (max 3): Landlord, Banker, Scientist, Thermalist, Miner (5 VP 1st; 2 VP 2nd in 3+p)."
                                    },
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "امتیازدهی شهر و فضای سبز" else "Tile Scoring",
                                    body = if (strings.isPersian) {
                                        "هر فضای سبز خودی ۱ امتیاز دارد. هر شهر خودی به ازای هر فضای سبز همسایه (حتی متعلق به رقیب!) ۱ امتیاز می‌گیرد."
                                    } else {
                                        "Each of your Greeneries scores 1 VP. Each of your Cities scores 1 VP for every adjacent Greenery tile on Mars (even rivals' greeneries!)."
                                    },
                                )
                            }
                        }

                        else -> {
                            items(MarsCorpCatalog.allCorporations) { corp ->
                                val accent = Color(corp.accentHex)
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.65f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = corp.name(strings.isPersian),
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                            )
                                            val corpBadge = MarsTokens.corpExpansionBadge(corp, strings.isPersian)
                                            if (corpBadge != null) {
                                                val badgeCol = MarsTokens.corpExpansionColor(corp)
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = badgeCol.copy(alpha = 0.20f),
                                                    border = BorderStroke(0.8.dp, badgeCol),
                                                ) {
                                                    Text(
                                                        text = corpBadge,
                                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                                        fontSize = 8.5.sp,
                                                        fontWeight = FontWeight.Black,
                                                        color = badgeCol,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    )
                                                }
                                            }
                                        }
                                        CorpStartingBundleChips(corp = corp, isPersian = strings.isPersian)
                                        Text(
                                            text = corp.ability(strings.isPersian),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                BeveledLacquerCtaButton(
                    onClick = onDismiss,
                    shimmer = false,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (strings.isPersian) "بستن" else "Close Codex",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun CodexSection(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
