package com.example.games.chinatown.ui.screens

import com.example.core.theme.ChinatownPalette
import androidx.compose.foundation.layout.defaultMinSize
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BluetoothConnected
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.voice.NearbyHostVoicePolicyCard
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.profile.SeatAvatarPickerDialog
import com.example.core.registry.GameCatalog
import com.example.core.storage.SavedLocalMatchSummary
import com.example.core.theme.BurnishedGold
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.RicePaperBackground
import com.example.core.theme.clanColor
import com.example.core.ui.ResumeOrRestartMatchDialog
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.ui.components.ChinatownBotDifficultySelectorCard

// ==================== 1. PASS-AND-PLAY LOBBY ====================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PassAndPlayLobbyScreen(
    seats: List<LobbySeat>,
    onUpdateSeatName: (Int, String) -> Unit,
    onCycleSeatColor: (Int) -> Unit,
    onUpdateSeatAvatar: (Int, Int) -> Unit,
    onToggleSeatBot: (Int) -> Unit,
    onAddSeat: () -> Unit,
    onRemoveSeat: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
    savedLocalMatch: SavedLocalMatchSummary? = null,
    onResumeSavedMatch: () -> Unit = {},
    preparationStageEnabled: Boolean = false,
    activePreparation: GamePreparationState? = null,
    onTogglePreparationStage: (Boolean) -> Unit = {},
    onRollPrepDie: (String) -> Unit = {},
    onRollAllPrepDice: () -> Unit = {},
    onPickPrepColor: (String, Int) -> Unit = { _, _ -> },
    onLaunchPreparedMatch: () -> Unit = {},
    onCancelPreparation: () -> Unit = {},
    botDifficulty: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
    onSelectBotDifficulty: (ChinatownBotDifficulty) -> Unit = {},
    onCycleSeatBotDifficulty: (Int) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    var avatarPickerSeatIdx by remember { mutableStateOf<Int?>(null) }
    var showResumeDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.modePassTitle) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pass_lobby_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.passLobbyHint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                seats.forEachIndexed { idx, seat ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                val avatarDesc = strings.tapAvatarToCustomize
                                val clanSealDesc = "${strings.clanName(seat.colorIndex)} ${strings.clanSuffix}"
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = avatarDesc }
                                        .clickable {
                                            haptics.cardTap()
                                            avatarPickerSeatIdx = idx
                                        }
                                        .testTag("seat_avatar_btn_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = seat.avatarId,
                                        ringColor = clanColor(seat.colorIndex),
                                        size = 48.dp,
                                        isBot = seat.isBot,
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = clanSealDesc }
                                        .clickable {
                                            haptics.cardTap()
                                            onCycleSeatColor(idx)
                                        }
                                        .testTag("seat_color_btn_$idx"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(clanColor(seat.colorIndex)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = strings.digits(idx + 1),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = seat.name,
                                    onValueChange = { onUpdateSeatName(idx, it) },
                                    label = { Text("${strings.familyPrefix} ${strings.digits(idx + 1)} (${strings.clanName(seat.colorIndex)})") },
                                    singleLine = true,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("seat_name_input_$idx"),
                                )

                                if (seats.size > 3) {
                                    IconButton(
                                        onClick = { onRemoveSeat(idx) },
                                        modifier = Modifier.testTag("remove_seat_btn_$idx"),
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = strings.removePlayerContentDesc, tint = LacquerRed)
                                    }
                                }
                            }

                            if (idx > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (seat.isBot) {
                                        val seatDiff = ChinatownBotDifficulty.fromNameSafe(seat.botDifficulty)
                                        val diffAccent = when (seatDiff) {
                                            ChinatownBotDifficulty.EASY -> ImperialJade
                                            ChinatownBotDifficulty.MEDIUM -> BurnishedGold
                                            ChinatownBotDifficulty.HARD -> LacquerRed
                                        }
                                        Surface(
                                            onClick = {
                                                haptics.cardTap()
                                                onCycleSeatBotDifficulty(idx)
                                            },
                                            shape = RoundedCornerShape(999.dp),
                                            color = diffAccent.copy(alpha = 0.16f),
                                            border = BorderStroke(1.dp, diffAccent),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("seat_bot_diff_$idx"),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                Text(
                                                    text = seatDiff.title(strings.isPersian),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = diffAccent,
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        onClick = {
                                            haptics.cardTap()
                                            onToggleSeatBot(idx)
                                        },
                                        shape = RoundedCornerShape(999.dp),
                                        color = if (seat.isBot) ChinatownPalette.Navy_FF1F3B4D else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(
                                            1.dp,
                                            if (seat.isBot) BurnishedGold else MaterialTheme.colorScheme.outline,
                                        ),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 48.dp)
                                            .testTag("seat_bot_toggle_$idx"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                                contentDescription = null,
                                                tint = if (seat.isBot) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Text(
                                                text = if (seat.isBot) strings.botSeatLabel else strings.humanSeatLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (seat.isBot) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (seats.size < 5) {
                    OutlinedButton(
                        onClick = onAddSeat,
                        border = BorderStroke(1.dp, BurnishedGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_player_button"),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text("${strings.addPlayerLabel} (${strings.digits(seats.size)}/5)", color = MaterialTheme.colorScheme.primary)
                    }
                }

                if (seats.any { it.isBot }) {
                    ChinatownBotDifficultySelectorCard(
                        selectedDifficulty = botDifficulty,
                        onSelectDifficulty = onSelectBotDifficulty,
                        isPersian = strings.isPersian,
                    )
                }

                GamePreparationToggleCard(
                    enabled = preparationStageEnabled,
                    canEdit = true,
                    isPersian = strings.isPersian,
                    onToggle = onTogglePreparationStage,
                    switchTestTag = "chinatown_prep_toggle_switch",
                )

                Spacer(Modifier.height(8.dp))

                Button(
                    onClick = {
                        if (savedLocalMatch != null) {
                            showResumeDialog = true
                        } else {
                            onStartMatch()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("start_pass_and_play_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.dealYear1Label} (${strings.digits(seats.size)} ${strings.playersUnit})",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
        }
    }

    val editingSeatIdx = avatarPickerSeatIdx
    if (editingSeatIdx != null && editingSeatIdx in seats.indices) {
        val seat = seats[editingSeatIdx]
        SeatAvatarPickerDialog(
            seatName = seat.name.ifBlank { "${strings.familyPrefix} ${editingSeatIdx + 1}" },
            currentAvatarId = seat.avatarId,
            onSelect = { avatarId ->
                onUpdateSeatAvatar(editingSeatIdx, avatarId)
                avatarPickerSeatIdx = null
            },
            onDismiss = { avatarPickerSeatIdx = null },
        )
    }

    if (showResumeDialog && savedLocalMatch != null) {
        val chinatownTitle = remember(strings.isPersian) {
            GameCatalog.gameById(GameCatalog.CHINATOWN_ID)?.title(strings.isPersian) ?: "Chinatown 1965"
        }
        ResumeOrRestartMatchDialog(
            gameTitle = chinatownTitle,
            summary = savedLocalMatch,
            isPersian = strings.isPersian,
            onResume = {
                showResumeDialog = false
                onResumeSavedMatch()
            },
            onRestart = {
                showResumeDialog = false
                onStartMatch()
            },
            onDismiss = { showResumeDialog = false },
        )
    }

    if (activePreparation != null) {
        GamePreparationOverlay(
            state = activePreparation,
            localSeatId = null,
            isPassAndPlay = true,
            isHostOrLocal = true,
            isPersian = strings.isPersian,
            onRollDie = onRollPrepDie,
            onRollAllRemaining = onRollAllPrepDice,
            onPickColor = onPickPrepColor,
            onLaunchMatch = onLaunchPreparedMatch,
            onCancel = onCancelPreparation,
        )
    }
}

// ==================== 2. NEARBY LOCAL (WI-FI / BLUETOOTH) LOBBY ====================

private fun requiredNearbyPermissions(): Array<String> =
    NearbyRadioHelper.requiredPermissionsForSdk(Build.VERSION.SDK_INT).toTypedArray()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyLocalLobbyScreen(
    displayName: String,
    nearbyState: NearbyConnectionUiState,
    roster: List<LobbySeat>,
    voiceChatEnabled: Boolean = true,
    onToggleVoiceChat: (Boolean) -> Unit = {},
    onStartHosting: () -> Unit,
    onStartScanning: () -> Unit,
    onConnectToTable: (String, String) -> Unit,
    onStartMatchAsHost: () -> Unit,
    onStopAndBack: () -> Unit,
    localPlayerId: String = "",
    preparationStageEnabled: Boolean = false,
    activePreparation: GamePreparationState? = null,
    onTogglePreparationStage: (Boolean) -> Unit = {},
    onRollPrepDie: (String) -> Unit = {},
    onPickPrepColor: (String, Int) -> Unit = { _, _ -> },
    onLaunchPreparedMatch: () -> Unit = {},
    onCancelPreparation: () -> Unit = {},
    botDifficulty: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
    onSelectBotDifficulty: (ChinatownBotDifficulty) -> Unit = {},
    onCycleSeatBotDifficulty: (Int) -> Unit = {},
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val context = LocalContext.current
    var pendingAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        if (NearbyRadioHelper.hasAllRequiredPermissions(context)) {
            permissionDeniedNote = false
            pendingAction?.invoke()
        } else {
            permissionDeniedNote = true
        }
        pendingAction = null
    }

    fun runWithNearbyPerms(action: () -> Unit) {
        if (NearbyRadioHelper.hasAllRequiredPermissions(context)) {
            permissionDeniedNote = false
            action()
        } else {
            pendingAction = action
            permLauncher.launch(requiredNearbyPermissions())
        }
    }

    BackHandler(onBack = onStopAndBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = { Text(strings.modeNearbyTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onStopAndBack()
                        },
                        modifier = Modifier.testTag("nearby_back_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.backLabel)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                ),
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
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BurnishedGold),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.BluetoothConnected, contentDescription = null, tint = ImperialJade)
                            Text(strings.nearbyZeroInternetTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = strings.nearbyZeroInternetBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = nearbyState.statusMessage,
                            style = MaterialTheme.typography.labelLarge,
                            color = ImperialJade,
                        )
                        if (nearbyState.errorMessage != null) {
                            Text(
                                text = nearbyState.errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nearby_open_bluetooth_settings_btn"),
                                ) {
                                    Text(strings.bluetoothSettingsLabel)
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS))
                                        }
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("nearby_open_wifi_settings_btn"),
                                ) {
                                    Text(strings.wifiSettingsLabel)
                                }
                            }
                        }
                        if (permissionDeniedNote) {
                            Text(
                                text = strings.nearbyPermsDenied,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                data = Uri.fromParts("package", context.packageName, null)
                                            }
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("nearby_open_app_settings_btn"),
                            ) {
                                Text(strings.openAppPermissionsLabel)
                            }
                        }
                    }
                }

                // Role Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            haptics.cardTap()
                            runWithNearbyPerms(onStartHosting)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (nearbyState.role == NearbyRole.HOST) ImperialJade else LacquerRed
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("nearby_host_button"),
                    ) {
                        Icon(Icons.Default.WifiTethering, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.hostTableButton)
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            runWithNearbyPerms(onStartScanning)
                        },
                        border = BorderStroke(1.2.dp, ImperialJade),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("nearby_scan_button"),
                    ) {
                        Icon(Icons.Default.Radar, contentDescription = null, tint = ImperialJade, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.scanTablesButton, color = ImperialJade)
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

                if (nearbyState.role == NearbyRole.HOST || nearbyState.role == NearbyRole.GUEST) {
                    GamePreparationToggleCard(
                        enabled = preparationStageEnabled,
                        canEdit = nearbyState.role == NearbyRole.HOST,
                        isPersian = strings.isPersian,
                        onToggle = onTogglePreparationStage,
                        switchTestTag = "chinatown_nearby_prep_toggle_switch",
                    )
                }

                // Discovered tables list (for Guests)
                if (nearbyState.role == NearbyRole.GUEST && nearbyState.hostEndpointId == null) {
                    Text(strings.nearbyTablesFound, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    if (nearbyState.discoveredTables.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.listeningNearbyHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    } else {
                        nearbyState.discoveredTables.forEach { table ->
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.2.dp, if (table.inMatch) BurnishedGold else ImperialJade),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("chinatown_nearby_table_${table.endpointId}")
                                    .clickable {
                                        haptics.cardTap()
                                        onConnectToTable(table.endpointId, table.tableName)
                                    },
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(table.tableName, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = if (table.inMatch) {
                                                strings.nearbyMatchInProgressReconnect
                                            } else {
                                                strings.tapToTakeSeat
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (table.inMatch) BurnishedGold else ImperialJade,
                                        )
                                    }
                                    Text(
                                        text = if (table.inMatch) {
                                            strings.nearbyReconnectCapsLabel
                                        } else {
                                            strings.joinCaps
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (table.inMatch) BurnishedGold else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }

                // Connected Roster
                if (roster.isNotEmpty()) {
                    Text(
                        text = "${strings.seatedFamilies} (${strings.digits(roster.size)}/5)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    roster.forEach { seat ->
                        SeatRowCard(seat = seat)
                    }
                }

                if (nearbyState.role == NearbyRole.HOST) {
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onStartMatchAsHost()
                        },
                        enabled = roster.size >= 3,
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_nearby_match_button"),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (roster.size >= 3) {
                                "${strings.dealYear1Label} (${strings.digits(roster.size)} ${strings.devicesUnit})"
                            } else {
                                "${strings.waitingMorePlayers} (${strings.digits(roster.size)}/3)"
                            }
                        )
                    }
                }
            }
        }
    }

    if (activePreparation != null) {
        GamePreparationOverlay(
            state = activePreparation,
            localSeatId = localPlayerId,
            isPassAndPlay = false,
            isHostOrLocal = nearbyState.role == NearbyRole.HOST,
            isPersian = strings.isPersian,
            onRollDie = onRollPrepDie,
            onRollAllRemaining = null,
            onPickColor = onPickPrepColor,
            onLaunchMatch = onLaunchPreparedMatch,
            onCancel = onCancelPreparation,
        )
    }
}

@Composable
fun SeatRowCard(seat: LobbySeat) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = seat.avatarId,
                ringColor = clanColor(seat.colorIndex),
                size = 38.dp,
                isBot = seat.isBot,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = seat.name + if (seat.host) " · ${strings.hostBadge}" else "",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (seat.isBot) BotChipTag()
                }
                Text(
                    text = "${strings.clanName(seat.colorIndex)} ${strings.clanSuffix}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = strings.readyCaps,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 11.sp),
                color = ImperialJade,
            )
        }
    }
}
