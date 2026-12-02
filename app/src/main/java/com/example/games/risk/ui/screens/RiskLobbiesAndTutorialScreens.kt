package com.example.games.risk.ui.screens

import android.Manifest
import android.os.Build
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import com.example.core.profile.ProfileAvatarPickerDialog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.voice.NearbyHostVoicePolicyCard
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.games.chinatown.model.LobbySeat
import com.example.games.risk.engine.RiskWorldAtlas
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskVictoryMode
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import com.example.games.risk.ui.riskFactionName

private fun riskRequiredNearbyPermissions(): Array<String> = buildList {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_SCAN)
        add(Manifest.permission.BLUETOOTH_ADVERTISE)
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.NEARBY_WIFI_DEVICES)
    }
    add(Manifest.permission.ACCESS_FINE_LOCATION)
}.toTypedArray()

/**
 * Pass-and-Play / Solo vs Tactical Bots War Room Lobby for Risk: Global Conquest.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskPassAndPlayLobbyScreen(
    seats: List<LobbySeat>,
    victoryMode: RiskVictoryMode,
    setupStyle: RiskSetupStyle,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    bannerMessage: String?,
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onUpdateSeatName: (String, String) -> Unit,
    onCycleSeatColor: (String) -> Unit,
    onUpdateSeatAvatar: (String, Int) -> Unit,
    onToggleSeatBot: (String) -> Unit,
    onCycleSeatBotDifficulty: (String) -> Unit = {},
    onAddSeat: () -> Unit,
    onRemoveSeat: (String) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var editingAvatarSeat by remember { mutableStateOf<LobbySeat?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.passAndPlayTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("risk_pnp_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onStartMatch()
                        },
                        enabled = seats.size in 2..6,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 560.dp)
                            .height(54.dp)
                            .testTag("risk_start_pnp_match_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.startConquest,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (bannerMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = bannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Victory Mode Selector (Classic, Secret Missions, & Revised Edition 2008)
                RiskModeOptionSection(
                    header = strings.victoryModeHeader,
                    options = listOf(
                        Triple(
                            RiskVictoryMode.WORLD_DOMINATION,
                            strings.victoryModeTitle(RiskVictoryMode.WORLD_DOMINATION),
                            strings.victoryModeDesc(RiskVictoryMode.WORLD_DOMINATION),
                        ),
                        Triple(
                            RiskVictoryMode.SECRET_MISSIONS,
                            strings.victoryModeTitle(RiskVictoryMode.SECRET_MISSIONS),
                            strings.victoryModeDesc(RiskVictoryMode.SECRET_MISSIONS),
                        ),
                        Triple(
                            RiskVictoryMode.REVISED_COMMAND_ROOM,
                            strings.victoryModeTitle(RiskVictoryMode.REVISED_COMMAND_ROOM),
                            strings.victoryModeDesc(RiskVictoryMode.REVISED_COMMAND_ROOM),
                        ),
                    ),
                    selected = victoryMode,
                    onSelect = {
                        haptics.cardTap()
                        onSelectVictoryMode(it)
                    },
                    tagPrefix = "risk_victory_mode",
                )

                // Setup Style Selector (Classic/Missions) OR Revised Edition Setup Briefing
                if (victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = BurnishedGold.copy(alpha = 0.14f),
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "👑 ${strings.revisedSetupNote}",
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                } else {
                    RiskModeOptionSection(
                        header = strings.setupStyleHeader,
                        options = listOf(
                            Triple(
                                RiskSetupStyle.AUTO_DEAL,
                                strings.setupStyleTitle(RiskSetupStyle.AUTO_DEAL),
                                strings.setupStyleDesc(RiskSetupStyle.AUTO_DEAL),
                            ),
                            Triple(
                                RiskSetupStyle.MANUAL_DRAFT,
                                strings.setupStyleTitle(RiskSetupStyle.MANUAL_DRAFT),
                                strings.setupStyleDesc(RiskSetupStyle.MANUAL_DRAFT),
                            ),
                        ),
                        selected = setupStyle,
                        onSelect = {
                            haptics.cardTap()
                            onSelectSetupStyle(it)
                        },
                        tagPrefix = "risk_setup_style",
                    )
                }

                // Global Bot Intelligence Selector (Easy / Medium / Hard)
                RiskBotDifficultySelectorSection(
                    header = strings.botDifficultyHeader,
                    selected = botDifficulty,
                    isPersian = strings.isPersian,
                    onSelect = {
                        haptics.cardTap()
                        onSelectBotDifficulty(it)
                    },
                    tagPrefix = "risk_bot_difficulty",
                )

                // Commanders Roster (2..6)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.commandersHeader,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (seats.size < 6) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onAddSeat()
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("risk_add_commander_btn"),
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = strings.addCommander,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Text(
                    text = strings.fillWithBotsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                seats.forEachIndexed { idx, seat ->
                    RiskCommanderSeatCard(
                        seat = seat,
                        index = idx,
                        defaultBotDifficulty = botDifficulty,
                        canRemove = seats.size > 2,
                        strings = strings,
                        onUpdateName = { onUpdateSeatName(seat.id, it) },
                        onCycleColor = {
                            haptics.cardTap()
                            onCycleSeatColor(seat.id)
                        },
                        onEditAvatar = { editingAvatarSeat = seat },
                        onToggleBot = {
                            haptics.cardTap()
                            onToggleSeatBot(seat.id)
                        },
                        onCycleBotDifficulty = {
                            haptics.cardTap()
                            onCycleSeatBotDifficulty(seat.id)
                        },
                        onRemove = {
                            haptics.cardTap()
                            onRemoveSeat(seat.id)
                        },
                    )
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    editingAvatarSeat?.let { seat ->
        ProfileAvatarPickerDialog(
            currentName = seat.name,
            currentAvatarId = seat.avatarId,
            onSave = { newName, newAvatar ->
                onUpdateSeatName(seat.id, newName)
                onUpdateSeatAvatar(seat.id, newAvatar)
                editingAvatarSeat = null
            },
            onDismiss = { editingAvatarSeat = null },
        )
    }
}

@Composable
private fun <T> RiskModeOptionSection(
    header: String,
    options: List<Triple<T, String, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    tagPrefix: String,
) {
    val isPersian = LocalAppStrings.current.isPersian
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (isPersian) 0.sp else 0.8.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
        if (options.size <= 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                options.forEachIndexed { idx, (value, title, desc) ->
                    val isSelected = value == selected
                    Card(
                        onClick = { onSelect(value) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) BurnishedGold else MaterialTheme.colorScheme.outline,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .testTag("${tagPrefix}_$idx"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 4,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEachIndexed { idx, (value, title, desc) ->
                    val isSelected = value == selected
                    Card(
                        onClick = { onSelect(value) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                        ),
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) BurnishedGold else MaterialTheme.colorScheme.outline,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${tagPrefix}_$idx"),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = desc,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RiskBotDifficultySelectorSection(
    header: String,
    selected: RiskBotDifficulty,
    isPersian: Boolean,
    onSelect: (RiskBotDifficulty) -> Unit,
    tagPrefix: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = header,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = if (isPersian) 0.sp else 0.8.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RiskBotDifficulty.entries.forEachIndexed { idx, diff ->
                val isSelected = diff == selected
                val accent = when (diff) {
                    RiskBotDifficulty.EASY -> ImperialJade
                    RiskBotDifficulty.MEDIUM -> BurnishedGold
                    RiskBotDifficulty.HARD -> LacquerRed
                }
                Card(
                    onClick = { onSelect(diff) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) accent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface,
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) accent else MaterialTheme.colorScheme.outline,
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("${tagPrefix}_$idx"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                            Text(
                                text = diff.title(isPersian),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = diff.description(isPersian),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RiskCommanderSeatCard(
    seat: LobbySeat,
    index: Int,
    defaultBotDifficulty: RiskBotDifficulty,
    canRemove: Boolean,
    strings: RiskStringBundle,
    onUpdateName: (String) -> Unit,
    onCycleColor: () -> Unit,
    onEditAvatar: () -> Unit,
    onToggleBot: () -> Unit,
    onCycleBotDifficulty: () -> Unit,
    onRemove: () -> Unit,
) {
    val factionColor = riskFactionColor(seat.colorIndex)
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.2.dp, factionColor.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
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
                        .clickable { onEditAvatar() },
                    contentAlignment = Alignment.Center,
                ) {
                    PixelAvatarMedallion(
                        avatarId = seat.avatarId,
                        ringColor = factionColor,
                        size = 44.dp,
                    )
                }

                OutlinedTextField(
                    value = seat.name,
                    onValueChange = onUpdateName,
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("risk_seat_name_$index"),
                )

                if (canRemove) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("risk_remove_seat_$index"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = if (strings.isPersian) "حذف" else "Remove",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = onCycleColor,
                    shape = RoundedCornerShape(999.dp),
                    color = factionColor,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("risk_seat_color_$index"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    ) {
                        Text(
                            text = riskFactionName(seat.colorIndex, strings.isPersian),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    onClick = onToggleBot,
                    shape = RoundedCornerShape(999.dp),
                    color = if (seat.isBot) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, if (seat.isBot) ImperialJade else MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .heightIn(min = 38.dp)
                        .testTag("risk_seat_bot_toggle_$index"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                            contentDescription = null,
                            tint = if (seat.isBot) ImperialJade else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (seat.isBot) strings.botLabel else strings.humanLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (seat.isBot) {
                    val overrideDiff = seat.botDifficulty?.let { RiskBotDifficulty.fromNameSafe(it) }
                    val effectiveDiff = overrideDiff ?: defaultBotDifficulty
                    val diffAccent = when (effectiveDiff) {
                        RiskBotDifficulty.EASY -> ImperialJade
                        RiskBotDifficulty.MEDIUM -> BurnishedGold
                        RiskBotDifficulty.HARD -> LacquerRed
                    }
                    val label = if (overrideDiff == null) {
                        "${strings.botDifficultyMatchDefault}: ${defaultBotDifficulty.title(strings.isPersian)}"
                    } else {
                        overrideDiff.title(strings.isPersian)
                    }
                    Surface(
                        onClick = onCycleBotDifficulty,
                        shape = RoundedCornerShape(999.dp),
                        color = if (overrideDiff != null) diffAccent.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (overrideDiff != null) 1.5.dp else 1.dp,
                            color = if (overrideDiff != null) diffAccent else MaterialTheme.colorScheme.outline,
                        ),
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .testTag("risk_seat_bot_diff_$index"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (overrideDiff != null) diffAccent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Nearby Local Bluetooth / Wi-Fi Direct War Table for Risk: Global Conquest.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RiskNearbyLobbyScreen(
    displayName: String,
    nearbyState: NearbyConnectionUiState,
    roster: List<LobbySeat>,
    victoryMode: RiskVictoryMode,
    setupStyle: RiskSetupStyle,
    botDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
    voiceChatEnabled: Boolean = true,
    onToggleVoiceChat: (Boolean) -> Unit = {},
    onSelectVictoryMode: (RiskVictoryMode) -> Unit,
    onSelectSetupStyle: (RiskSetupStyle) -> Unit,
    onSelectBotDifficulty: (RiskBotDifficulty) -> Unit = {},
    onStartHosting: () -> Unit,
    onStartScanning: () -> Unit,
    onConnectToTable: (String, String) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onStopAndBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            permissionDeniedNote = false
            pendingAction?.invoke()
        } else {
            permissionDeniedNote = true
        }
        pendingAction = null
    }

    fun runWithPerms(action: () -> Unit) {
        pendingAction = action
        permLauncher.launch(riskRequiredNearbyPermissions())
    }

    BackHandler(onBack = onStopAndBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.nearbyLobbyTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onStopAndBack, modifier = Modifier.testTag("risk_nearby_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                            Text(
                                text = nearbyState.statusMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        if (permissionDeniedNote) {
                            Text(
                                text = if (strings.isPersian) "دسترسی بلوتوث و مکان برای یافتن میزهای نزدیک لازم است." else "Bluetooth & Nearby Wi-Fi permissions are required to discover local tables.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        if (nearbyState.errorMessage != null) {
                            Text(
                                text = nearbyState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    runWithPerms(onStartHosting)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("risk_nearby_host_btn"),
                            ) {
                                Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (strings.isPersian) "میزبانی میز" else "Host Table",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Button(
                                onClick = {
                                    haptics.cardTap()
                                    runWithPerms(onStartScanning)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("risk_nearby_scan_btn"),
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (strings.isPersian) "جستجوی میز" else "Join Table",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                // Host-configurable Local Voice Chat policy (Nearby lobby only before match launch)
                NearbyHostVoicePolicyCard(
                    isHost = nearbyState.role == NearbyRole.HOST,
                    isConnectedToHost = nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId != null,
                    voiceChatEnabled = voiceChatEnabled,
                    isPersian = strings.isPersian,
                    onToggleVoiceChat = onToggleVoiceChat,
                )

                if (nearbyState.role == NearbyRole.HOST) {
                    RiskModeOptionSection(
                        header = strings.victoryModeHeader,
                        options = listOf(
                            Triple(RiskVictoryMode.WORLD_DOMINATION, strings.victoryModeTitle(RiskVictoryMode.WORLD_DOMINATION), strings.victoryModeDesc(RiskVictoryMode.WORLD_DOMINATION)),
                            Triple(RiskVictoryMode.SECRET_MISSIONS, strings.victoryModeTitle(RiskVictoryMode.SECRET_MISSIONS), strings.victoryModeDesc(RiskVictoryMode.SECRET_MISSIONS)),
                            Triple(RiskVictoryMode.REVISED_COMMAND_ROOM, strings.victoryModeTitle(RiskVictoryMode.REVISED_COMMAND_ROOM), strings.victoryModeDesc(RiskVictoryMode.REVISED_COMMAND_ROOM)),
                        ),
                        selected = victoryMode,
                        onSelect = onSelectVictoryMode,
                        tagPrefix = "risk_nearby_victory",
                    )
                    if (victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BurnishedGold.copy(alpha = 0.14f),
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "👑 ${strings.revisedSetupNote}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    } else {
                        RiskModeOptionSection(
                            header = strings.setupStyleHeader,
                            options = listOf(
                                Triple(RiskSetupStyle.AUTO_DEAL, strings.setupStyleTitle(RiskSetupStyle.AUTO_DEAL), strings.setupStyleDesc(RiskSetupStyle.AUTO_DEAL)),
                                Triple(RiskSetupStyle.MANUAL_DRAFT, strings.setupStyleTitle(RiskSetupStyle.MANUAL_DRAFT), strings.setupStyleDesc(RiskSetupStyle.MANUAL_DRAFT)),
                            ),
                            selected = setupStyle,
                            onSelect = onSelectSetupStyle,
                            tagPrefix = "risk_nearby_setup",
                        )
                    }
                    RiskBotDifficultySelectorSection(
                        header = strings.botDifficultyHeader,
                        selected = botDifficulty,
                        isPersian = strings.isPersian,
                        onSelect = {
                            haptics.cardTap()
                            onSelectBotDifficulty(it)
                        },
                        tagPrefix = "risk_nearby_bot_difficulty",
                    )
                }

                if (nearbyState.discoveredTables.isNotEmpty()) {
                    Text(
                        text = if (strings.isPersian) "میزهای نبرد یافت‌شده" else "Discovered War Tables",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    nearbyState.discoveredTables.forEach { table ->
                        Card(
                            onClick = { onConnectToTable(table.endpointId, table.tableName) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.2.dp, if (table.inMatch) BurnishedGold else ImperialJade),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("risk_nearby_table_${table.endpointId}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = table.tableName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (table.inMatch) {
                                            if (strings.isPersian) "نبرد در جریان · اتصال مجدد به صندلی شما" else "Match in progress · Reclaim your seat"
                                        } else {
                                            if (strings.isPersian) "لابی باز · آماده ورود" else "Open lobby · Tap to join"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (table.inMatch) BurnishedGold else ImperialJade,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Text(
                                    text = if (table.inMatch) {
                                        if (strings.isPersian) "اتصال مجدد" else "Reconnect"
                                    } else {
                                        if (strings.isPersian) "اتصال" else "Connect"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (table.inMatch) BurnishedGold else ImperialJade,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                if (roster.isNotEmpty()) {
                    Text(
                        text = "${strings.commandersHeader} (${strings.digits(roster.size)}/6)",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    )
                    roster.forEach { seat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.dp, riskFactionColor(seat.colorIndex).copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = seat.avatarId,
                                ringColor = riskFactionColor(seat.colorIndex),
                                size = 36.dp,
                            )
                            Text(seat.name, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                            Text(
                                text = riskFactionName(seat.colorIndex, strings.isPersian),
                                style = MaterialTheme.typography.labelSmall,
                                color = riskFactionColor(seat.colorIndex),
                            )
                        }
                    }
                }

                if (nearbyState.role == NearbyRole.HOST) {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            onStartMatchAsHost()
                        },
                        enabled = roster.size in 2..6,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("risk_nearby_start_match_btn"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.startConquest} (${strings.digits(roster.size)}/6)",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5-Step Interactive Risk Field Training Tutorial.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RiskInteractiveTutorialScreen(
    onFinishTutorial: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { RiskStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    var step by remember { mutableIntStateOf(0) }

    val steps = remember(strings.isPersian) {
        if (strings.isPersian) {
            listOf(
                Triple("۱. نقشه جهانی ۴۲ سرزمین", "جهان به ۶ قاره و ۴۲ سرزمین تقسیم شده است. کنترل کامل هر قاره در آغاز هر نوبت نیروهای پاداش می‌دهد. با دو انگشت نقشه را بزرگ‌نمایی و جابه‌جا کنید.", "🗺"),
                Triple("۲. تقویت و کارت‌های جنگی افزایشی", "در شروع هر نوبت حداقل ۳ نیرو (یا یک‌سوم سرزمین‌ها) به‌علاوه پاداش قاره‌ها می‌گیرید. با فتح حداقل ۱ سرزمین، کارت جنگی می‌گیرید و مبادله ست‌ها پاداش افزایشی ۴ ← ۶ ← ۸ ← ۱۰ ← ۱۲ ← ۱۵ (+۵) دارد.", "🃏"),
                Triple("۳. نبرد تاس دستی و حمله سریع (Blitz)", "از سرزمینی با حداقل ۲ نیرو به همسایه دشمن حمله کنید. می‌توانید هر نوبت ۱ تا ۳ تاس دستی بریزید یا با Auto-Blitz کل نبرد را خودکار حل کنید. در تساوی، مدافع برنده است.", "🎲"),
                Triple("۴. پیشروی و تجدید آرایش (Fortify)", "پس از فتح یک سرزمین، تعداد نیروهای پیشروی را با اسلایدر تعیین کنید. در پایان نوبت، می‌توانید از یک سرزمین به هر سرزمین متصل خودی نیرو منتقل کنید.", "🛡"),
                Triple("۵. سلطه جهانی یا مأموریت‌های مخفی", "پیش از شروع نبرد انتخاب کنید: فتح کل جهان (سلطه جهانی) یا اجرای پرونده محرمانه خود (مأموریت‌های مخفی) مانند تسخیر دو قاره یا ۲۴ سرزمین!", "🏆"),
            )
        } else {
            listOf(
                Triple("1. The Classic 42-Territory World Map", "The globe spans 6 continents and 42 interconnected territories (including the Alaska ↔ Kamchatka Pacific sea-lane). Pinch to zoom and drag to pan the tabletop map at any time.", "🗺"),
                Triple("2. Reinforcements & Escalating War Cards", "Each turn grants max(3, territories ÷ 3) plus full Continent bonuses. Conquer at least 1 territory to draw a War Card. Trading matching sets escalates: 4 → 6 → 8 → 10 → 12 → 15 → 20 (+5), plus +2 bonus armies on an owned card territory!", "🃏"),
                Triple("3. Manual Dice Volleys & Auto-Blitz", "Attack adjacent enemies from any territory holding 2+ armies. Roll 1–3 dice manually for full tactical control, or tap Auto-Blitz to resolve the clash automatically. Highest dice pair off — ties favor the Defender.", "🎲"),
                Triple("4. Occupy & Contiguous Fortify", "After conquering a territory, slide how many armies advance onto it. Once your attacks conclude, Fortify once by moving troops between any two territories linked through your contiguous empire.", "🛡"),
                Triple("5. World Domination or Secret Missions", "Choose your campaign mode in setup: conquer all 42 territories (World Domination), or race to complete your private Secret Mission dossier first!", "🏆"),
            )
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = strings.tutorialTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("risk_tutorial_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = appStrings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 580.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Step Progress Dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    steps.indices.forEach { idx ->
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .size(if (idx == step) 12.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (idx <= step) LacquerRed else MaterialTheme.colorScheme.outline)
                        )
                    }
                }

                val (title, body, emblem) = steps[step]
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.6.dp, BurnishedGold),
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Text(text = emblem, fontSize = 52.sp)
                        Text(
                            text = title,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )

                        if (step == 0) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    RiskContinent.entries.forEach { c ->
                                        val count = RiskWorldAtlas.territoriesByContinent[c]?.size ?: 0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = "${c.title(strings.isPersian)} (${strings.digits(count)})",
                                                style = MaterialTheme.typography.labelLarge,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Text(
                                                text = "+${strings.digits(c.bonusArmies)}",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        } else if (step == 1) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(4, 6, 8, 10, 12, 15, 20).forEach { bonus ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = LacquerRed,
                                        border = BorderStroke(1.dp, BurnishedGoldBright),
                                    ) {
                                        Text(
                                            text = "+${strings.digits(bonus)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (step > 0) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                step--
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("risk_tutorial_prev_btn"),
                        ) {
                            Text(
                                text = strings.tutorialPrev,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Button(
                        onClick = {
                            haptics.cardTap()
                            if (step < steps.lastIndex) step++ else onFinishTutorial()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (step == steps.lastIndex) ImperialJade else LacquerRed),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .heightIn(min = 50.dp)
                            .testTag("risk_tutorial_next_btn"),
                    ) {
                        Text(
                            text = if (step == steps.lastIndex) strings.tutorialFinish else strings.tutorialNext,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (step < steps.lastIndex) {
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}
