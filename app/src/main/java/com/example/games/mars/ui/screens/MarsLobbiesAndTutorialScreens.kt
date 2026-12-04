package com.example.games.mars.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.WifiFind
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.CorpStartingBundleChips
import com.example.games.mars.ui.components.MarsSpaceTabletopBackdrop
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState

/**
 * Pass & Play and 14-Generation Solo Terraforming Setup Screen.
 */
@Composable
fun MarsPassAndPlaySetupScreen(
    uiState: MarsUiState,
    viewModel: MarsSessionViewModel,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    BackHandler { onBack() }

    Scaffold(
        containerColor = MarsTokens.VoidBasalt,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MarsTokens.VoidBasalt)
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("mars_pass_play_setup"),
            contentAlignment = Alignment.TopCenter,
        ) {
            MarsSpaceTabletopBackdrop(scrimAlpha = 0.56f)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MarsTokens.PlateSurface,
                        border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                        modifier = Modifier.size(42.dp),
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MarsTokens.CopperBright)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.title,
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.ParchmentIvory,
                        )
                        Text(
                            text = if (strings.isPersian) "اطلس ۶۱ خانه‌ای · ۱۲ شرکت · ۲۰۸ کارت" else "61-Hex Tharsis Atlas · 12 Corps · 208 Cards",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 11.sp,
                            color = MarsTokens.CopperBright,
                        )
                    }
                }

                // Mode Switcher: 14-Gen Solo vs 2-5 Players
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ModeSelectionCard(
                        icon = Icons.Default.Public,
                        title = strings.soloLabel,
                        subtitle = if (strings.isPersian) "شروع TR ۱۴ · ۱۴ نسل مهلت" else "TR 14 · 14-Gen Race",
                        selected = uiState.isSoloSelected,
                        accent = MarsTokens.OceanCerulean,
                        onClick = { viewModel.setSoloMode(true) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mars_mode_solo_btn"),
                    )
                    ModeSelectionCard(
                        icon = Icons.Default.Groups,
                        title = strings.multiplayerLabel,
                        subtitle = if (strings.isPersian) "انسان + ربات هوشمند" else "Humans + Smart AI",
                        selected = !uiState.isSoloSelected,
                        accent = MarsTokens.CopperPrimary,
                        onClick = { viewModel.setSoloMode(false) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mars_mode_multi_btn"),
                    )
                }

                // Ruleset & Draft Configuration Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MarsTokens.PlateSurface,
                    border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) "تنظیمات ماموریت" else "MISSION CONFIGURATION",
                            fontFamily = MarsTokens.TelemetryMono,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.CopperBright,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (uiState.corporateEraEnabled || uiState.isSoloSelected) strings.corporateEraLabel else strings.standardRulesLabel,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MarsTokens.ParchmentIvory,
                                )
                                Text(
                                    text = if (strings.isPersian) "تولید پایه ۰ و کل ۲۰۸ کارت رسمی" else "0 starting production & full 208-card deck",
                                    fontSize = 11.sp,
                                    color = MarsTokens.DustMuted,
                                )
                            }
                            Switch(
                                checked = uiState.corporateEraEnabled || uiState.isSoloSelected,
                                enabled = !uiState.isSoloSelected,
                                onCheckedChange = { viewModel.setCorporateEra(it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color(0xFF140B06),
                                    checkedTrackColor = MarsTokens.CopperPrimary,
                                ),
                            )
                        }

                        if (!uiState.isSoloSelected) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.draftToggleLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MarsTokens.ParchmentIvory)
                                    Text(
                                        text = if (strings.isPersian) "درفت نوبتی ۴ کارت از نسل دوم" else "Alternating 4-card draft from Generation 2",
                                        fontSize = 11.sp,
                                        color = MarsTokens.DustMuted,
                                    )
                                }
                                Switch(
                                    checked = uiState.draftEnabled,
                                    onCheckedChange = { viewModel.setDraftEnabled(it) },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color(0xFF140B06),
                                        checkedTrackColor = MarsTokens.CopperPrimary,
                                    ),
                                )
                            }
                        }
                    }
                }

                // Player Count & Roster (2-5 Players)
                if (!uiState.isSoloSelected) {
                    Text(
                        text = if (strings.isPersian) "تعداد شرکت‌ها و بازیکنان" else "MEGACORPORATION SEATS",
                        fontFamily = MarsTokens.TelemetryMono,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarsTokens.CopperBright,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        (2..5).forEach { count ->
                            val sel = uiState.passAndPlaySeats.size == count
                            Surface(
                                onClick = { viewModel.setPassAndPlayPlayerCount(count) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) MarsTokens.CopperPrimary else MarsTokens.PlateSurface,
                                border = BorderStroke(1.dp, if (sel) MarsTokens.CopperBright else MarsTokens.GlassBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "${count}P",
                                        fontFamily = MarsTokens.TelemetryMono,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (sel) Color(0xFF140B06) else MarsTokens.ParchmentIvory,
                                    )
                                }
                            }
                        }
                    }

                    uiState.passAndPlaySeats.forEachIndexed { idx, seat ->
                        val seatColor = Color(MarsSessionViewModel.SEAT_COLORS[idx % 5])
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MarsTokens.PlateSurface,
                            border = BorderStroke(1.dp, seatColor.copy(alpha = 0.55f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(14.dp)
                                        .clip(CircleShape)
                                        .background(seatColor),
                                )
                                OutlinedTextField(
                                    value = seat.name,
                                    onValueChange = { viewModel.updatePassAndPlaySeatName(idx, it) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = MarsTokens.ParchmentIvory,
                                        unfocusedTextColor = MarsTokens.ParchmentIvory,
                                        focusedBorderColor = MarsTokens.CopperBright,
                                        unfocusedBorderColor = MarsTokens.GlassBorder,
                                    ),
                                    modifier = Modifier.weight(1f),
                                )
                                if (idx > 0) {
                                    Surface(
                                        onClick = { viewModel.togglePassAndPlaySeatBot(idx) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (seat.isBot) MarsTokens.CardActiveBlue.copy(alpha = 0.25f) else MarsTokens.OxygenEmerald.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, if (seat.isBot) MarsTokens.CardActiveBlue else MarsTokens.OxygenEmerald),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(
                                                imageVector = if (seat.isBot) Icons.Default.SmartToy else Icons.Default.Person,
                                                contentDescription = null,
                                                tint = MarsTokens.ParchmentIvory,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = if (seat.isBot) "AI" else (if (strings.isPersian) "انسان" else "Human"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MarsTokens.ParchmentIvory,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = {
                        viewModel.startLocalMatch()
                        onStartMatch()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MarsTokens.CopperPrimary,
                        contentColor = Color(0xFF140B06),
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("mars_launch_mission_btn"),
                ) {
                    Icon(Icons.Default.RocketLaunch, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.launchMissionBtn,
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                    )
                }
            }
        }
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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else MarsTokens.PlateSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MarsTokens.GlassBorder),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = if (selected) 0.30f else 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MarsTokens.ParchmentIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontSize = 11.sp,
                    color = MarsTokens.DustMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Nearby Local P2P Lobby for Terraforming Mars (Bluetooth / Wi-Fi Direct + Local P2P Voice Priority).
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
    val requiredPerms = remember { NearbyRadioHelper.requiredPermissions() }

    val hostPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.all { it }) viewModel.hostNearbyTable()
    }
    val scanPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.all { it }) viewModel.scanNearbyTables()
    }

    BackHandler {
        viewModel.stopNearbySession()
        onBack()
    }

    Scaffold(
        containerColor = MarsTokens.VoidBasalt,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF1A2334), MarsTokens.VoidBasalt)))
                .statusBarsPadding()
                .navigationBarsPadding()
                .testTag("mars_nearby_lobby"),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 620.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MarsTokens.PlateSurface,
                        border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                        modifier = Modifier.size(42.dp),
                    ) {
                        IconButton(onClick = {
                            viewModel.stopNearbySession()
                            onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = MarsTokens.CopperBright)
                        }
                    }
                    Column {
                        Text(
                            text = "${strings.title} · Nearby P2P",
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MarsTokens.ParchmentIvory,
                        )
                        Text(nearbyState.statusMessage, fontSize = 11.sp, color = MarsTokens.DustMuted)
                    }
                }

                nearbyState.errorMessage?.let { err ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MarsTokens.CardEventRed.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, MarsTokens.CardEventRed),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(err, fontSize = 12.sp, color = MarsTokens.ParchmentIvory)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) { Text("Bluetooth", color = MarsTokens.CopperBright, fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    runCatching { context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
                                }) { Text("Wi-Fi", color = MarsTokens.CopperBright, fontSize = 11.sp) }
                                OutlinedButton(onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                }) { Text("App Settings", color = MarsTokens.CopperBright, fontSize = 11.sp) }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { hostPermLauncher.launch(requiredPerms) },
                        colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.CopperPrimary, contentColor = Color(0xFF140B06)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.BluetoothConnected, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Host Table", fontWeight = FontWeight.ExtraBold)
                    }
                    OutlinedButton(
                        onClick = { scanPermLauncher.launch(requiredPerms) },
                        border = BorderStroke(1.dp, MarsTokens.CopperBright),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp),
                    ) {
                        Icon(Icons.Default.WifiFind, contentDescription = null, tint = MarsTokens.CopperBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Scan Tables", color = MarsTokens.ParchmentIvory, fontWeight = FontWeight.Bold)
                    }
                }

                if (nearbyState.discoveredTables.isNotEmpty()) {
                    Text("DISCOVERED TABLES", fontFamily = MarsTokens.TelemetryMono, fontSize = 11.sp, color = MarsTokens.CopperBright)
                    nearbyState.discoveredTables.forEach { table ->
                        Surface(
                            onClick = { viewModel.joinNearbyTable(table.endpointId, table.tableName) },
                            shape = RoundedCornerShape(14.dp),
                            color = MarsTokens.PlateSurface,
                            border = BorderStroke(1.dp, MarsTokens.OxygenEmerald),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(table.tableName, fontWeight = FontWeight.Bold, color = MarsTokens.ParchmentIvory)
                                Text("JOIN", fontFamily = MarsTokens.TelemetryMono, color = MarsTokens.OxygenEmerald, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }

                if (uiState.nearbyRoster.isNotEmpty()) {
                    Text("SEATED MEGACORPORATIONS (${uiState.nearbyRoster.size}/5)", fontFamily = MarsTokens.TelemetryMono, fontSize = 11.sp, color = MarsTokens.CopperBright)
                    uiState.nearbyRoster.forEach { seat ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MarsTokens.PlateSurface,
                            border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${seat.name}${if (seat.host) " (Host)" else if (seat.isBot) " (AI)" else ""}",
                                    color = MarsTokens.ParchmentIvory,
                                    fontWeight = FontWeight.Bold,
                                )
                                if (nearbyState.role == NearbyRole.HOST && seat.isBot) {
                                    IconButton(onClick = { viewModel.removeNearbyBotSeat(seat.id) }, modifier = Modifier.size(30.dp)) {
                                        Icon(Icons.Default.Delete, contentDescription = "Remove AI", tint = MarsTokens.TempCoral)
                                    }
                                }
                            }
                        }
                    }

                    if (nearbyState.role == NearbyRole.HOST) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Mic, contentDescription = null, tint = MarsTokens.CopperBright)
                                Text("Local P2P Voice Chat", color = MarsTokens.ParchmentIvory, fontSize = 13.sp)
                            }
                            Switch(
                                checked = uiState.nearbyVoiceChatEnabled,
                                onCheckedChange = { viewModel.toggleNearbyVoiceChat(it) },
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { viewModel.addNearbyBotSeat() },
                                enabled = uiState.nearbyRoster.size < 5,
                                border = BorderStroke(1.dp, MarsTokens.CopperPrimary),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).height(48.dp),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = MarsTokens.CopperBright)
                                Spacer(Modifier.width(4.dp))
                                Text("Add AI Corp", color = MarsTokens.ParchmentIvory)
                            }
                            Button(
                                onClick = { viewModel.startNearbyMatch() },
                                enabled = uiState.nearbyRoster.size >= 2,
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.OxygenEmerald, contentColor = Color(0xFF0A1B11)),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1.2f).height(48.dp),
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Launch Match", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean 3-Tab Quick-Reference Terraforming Mars Rules Codex.
 */
@Composable
fun MarsRulesCodexDialog(
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = if (strings.isPersian) {
        listOf("اصول بازی", "پروژه و افتخار", "۱۲ شرکت")
    } else {
        listOf("Core Rules", "Projects & VP", "12 Corps")
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.5.dp, MarsTokens.CopperPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mars_rules_codex"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = strings.rulesTitle,
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.CopperBright,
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
                            color = if (active) MarsTokens.CopperPrimary else MarsTokens.PlateSurface,
                            border = BorderStroke(1.dp, if (active) MarsTokens.CopperBright else MarsTokens.GlassBorder),
                            modifier = Modifier.weight(1f).heightIn(min = 36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (active) Color(0xFF140B06) else MarsTokens.ParchmentIvory,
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
                        }

                        1 -> {
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "پروژه‌های استاندارد" else "Standard Projects",
                                    body = "Sell Patents (+1 M€/card) · Power Plant (11 M€) · Asteroid (14 M€) · Aquifer (18 M€) · Greenery (23 M€) · City (25 M€, +1 M€ prod)",
                                )
                            }
                            item {
                                CodexSection(
                                    title = if (strings.isPersian) "افتخارات و جوایز" else "Milestones (8 M€ · 5 VP) & Awards (8/14/20 M€)",
                                    body = "Milestones (max 3): Terraformer 35 TR, Mayor 3 Cities, Gardener 3 Greeneries, Builder 8 Building tags, Planner 16 cards.\nAwards (max 3): Landlord, Banker, Scientist, Thermalist, Miner (5 VP 1st; 2 VP 2nd in 3+p).",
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
                                    color = MarsTokens.PlateSurface,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        Text(
                                            text = corp.name(strings.isPersian),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MarsTokens.ParchmentIvory,
                                        )
                                        CorpStartingBundleChips(corp = corp, isPersian = strings.isPersian)
                                        Text(
                                            text = corp.ability(strings.isPersian),
                                            fontSize = 11.sp,
                                            lineHeight = 15.sp,
                                            color = MarsTokens.DustMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.CopperPrimary, contentColor = Color(0xFF140B06)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Text(if (strings.isPersian) "بستن" else "Close Codex", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun CodexSection(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MarsTokens.PlateSurface,
        border = BorderStroke(1.dp, MarsTokens.GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = MarsTokens.CopperBright)
            Text(body, fontSize = 12.sp, lineHeight = 18.sp, color = MarsTokens.ParchmentIvory)
        }
    }
}
