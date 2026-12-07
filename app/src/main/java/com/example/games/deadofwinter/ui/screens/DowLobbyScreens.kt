package com.example.games.deadofwinter.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.multiplayer.nearby.NearbyRadioHelper
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.preparation.GamePreparationOverlay
import com.example.core.preparation.GamePreparationToggleCard
import com.example.core.profile.PixelAvatarImage
import com.example.core.profile.SeatAvatarPickerDialog
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowBotDifficulty
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState

@Composable
fun DowPassAndPlayLobbyScreen(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
    onOpenArchive: () -> Unit,
) {
    var avatarPickerSeatId by remember { mutableStateOf<String?>(null) }
    var showResumeDialog by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }

    val startOrResume: () -> Unit = {
        if (uiState.savedLocalMatch != null) {
            showResumeDialog = true
        } else {
            viewModel.startPassAndPlayMatch()
            if (viewModel.uiState.value.gameState != null) onStartMatch()
        }
    }

    DowLobbyScaffold(
        banner = R.drawable.img_dead_of_winter_hero,
        title = strings.title,
        subtitle = strings.t("Pass & Play · 2–5 survivors", "نوبتی یک دستگاه · ۲ تا ۵ بازمانده"),
        strings = strings,
        onBack = onBack,
        trailing = {
            TextButton(onClick = { showArchive = true }) {
                Icon(Icons.Outlined.MenuBook, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(16.dp))
                Text(strings.storyArchive, color = DowTokens.ParchmentLight, fontSize = 9.sp)
            }
        },
    ) { contentModifier ->
        BoxWithConstraints(modifier = contentModifier) {
            val compact = maxWidth < 700.dp
            if (compact) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SeatEditorCard(
                            uiState = uiState,
                            strings = strings,
                            viewModel = viewModel,
                            onPickAvatar = { avatarPickerSeatId = it },
                        )
                        DowSetupPanel(
                            uiState = uiState,
                            strings = strings,
                            viewModel = viewModel,
                            isHost = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (uiState.savedLocalMatch != null) {
                            SavedMatchCard(uiState, strings) { showResumeDialog = true }
                        }
                        GamePreparationToggleCard(
                            enabled = uiState.preparationStageEnabled,
                            canEdit = true,
                            isPersian = strings.isPersian,
                            onToggle = viewModel::setPreparationStageEnabled,
                        )
                    }
                    Button(
                        onClick = startOrResume,
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null, tint = DowTokens.ParchmentLight)
                        Spacer(Modifier.width(7.dp))
                        Text(strings.start, fontWeight = FontWeight.Black, fontSize = 12.sp)
                    }
                }
            } else {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1.15f).fillMaxHeight()) {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                            DowSetupPanel(
                                uiState = uiState,
                                strings = strings,
                                viewModel = viewModel,
                                isHost = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxHeight().padding(start = 10.dp)) {
                        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Column(
                                modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SeatEditorCard(
                                    uiState = uiState,
                                    strings = strings,
                                    viewModel = viewModel,
                                    onPickAvatar = { avatarPickerSeatId = it },
                                )
                                if (uiState.savedLocalMatch != null) {
                                    SavedMatchCard(uiState, strings) { showResumeDialog = true }
                                }
                                GamePreparationToggleCard(
                                    enabled = uiState.preparationStageEnabled,
                                    canEdit = true,
                                    isPersian = strings.isPersian,
                                    onToggle = viewModel::setPreparationStageEnabled,
                                )
                            }
                            Button(
                                onClick = startOrResume,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                                shape = RoundedCornerShape(10.dp),
                            ) {
                                Icon(Icons.Outlined.PlayArrow, null, tint = DowTokens.ParchmentLight)
                                Spacer(Modifier.width(7.dp))
                                Text(strings.start, fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    avatarPickerSeatId?.let { seatId ->
        val seat = uiState.passAndPlaySeats.firstOrNull { it.id == seatId }
        if (seat != null) {
            SeatAvatarPickerDialog(
                seatName = seat.name,
                currentAvatarId = seat.avatarId,
                onSelect = {
                    viewModel.updatePassAndPlaySeatAvatar(seatId, it)
                    avatarPickerSeatId = null
                },
                onDismiss = { avatarPickerSeatId = null },
            )
        }
    }

    if (showArchive) {
        DowArchiveDialog(strings = strings, initialTab = DowArchiveTab.STORIES, onDismiss = { showArchive = false })
    }

    if (showResumeDialog && uiState.savedLocalMatch != null) {
        ResumeOrRestartDialog(
            strings = strings,
            summaryText = if (strings.isPersian) uiState.savedLocalMatch.progressFa else uiState.savedLocalMatch.progressEn,
            onResume = {
                showResumeDialog = false
                if (viewModel.resumeSavedLocalMatch()) onStartMatch()
            },
            onRestart = {
                showResumeDialog = false
                viewModel.restartLocalMatch()
                if (viewModel.uiState.value.gameState != null) onStartMatch()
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
            onLaunchMatch = {
                viewModel.launchPreparedMatch()
                if (viewModel.uiState.value.gameState != null) onStartMatch()
            },
            onCancel = viewModel::cancelPreparation,
        )
    }
}

@Composable
fun DowNearbyLobbyScreen(
    uiState: DowUiState,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onBack: () -> Unit,
    onStartMatch: () -> Unit,
) {
    val context = LocalContext.current
    var pendingNearbyAction by remember { mutableStateOf<(() -> Unit)?>(null) }
    val permissionsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.all { it }) pendingNearbyAction?.invoke()
        pendingNearbyAction = null
    }
    val requestPermissions: (() -> Unit) -> Unit = { action ->
        val required = NearbyRadioHelper.requiredPermissionsForSdk(Build.VERSION.SDK_INT)
        val missing = required.filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            action()
        } else {
            pendingNearbyAction = action
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }
    val isHost = nearbyState.role == NearbyRole.HOST
    val isGuest = nearbyState.role == NearbyRole.GUEST
    DowLobbyScaffold(
        banner = R.drawable.img_dead_of_winter_hero,
        title = strings.title,
        subtitle = strings.t("Local Wi-Fi & Bluetooth · Nearby table", "وای‌فای و بلوتوث محلی · میز نزدیک"),
        strings = strings,
        onBack = { viewModel.stopNearbySession(); onBack() },
    ) { contentModifier ->
        Row(modifier = contentModifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NearbyConnectionCard(
                    uiState = uiState,
                    nearbyState = nearbyState,
                    strings = strings,
                    onHost = { requestPermissions { viewModel.startNearbyHost() } },
                    onScan = { requestPermissions { viewModel.startNearbyScan() } },
                    onConnect = { endpoint, name -> viewModel.connectToNearbyTable(endpoint, name) },
                    onStop = viewModel::stopNearbySession,
                )
                if (isHost || isGuest) {
                    RosterCard(
                        uiState = uiState,
                        strings = strings,
                        isHost = isHost,
                        onAddBot = viewModel::addNearbyBot,
                        onRemoveBot = viewModel::removeNearbyBot,
                    )
                }
            }
            Box(Modifier.weight(1f).fillMaxHeight().padding(start = 10.dp)) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (isHost) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                                DowSetupPanel(
                                    uiState = uiState,
                                    strings = strings,
                                    viewModel = viewModel,
                                    isHost = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        } else {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                StoryPreviewCard(uiState, strings)
                                Text(
                                    strings.t("The host chooses the story and modules. Join a table to begin.", "میزبان داستان و ماژول‌ها را انتخاب می‌کند. برای شروع به یک میز بپیوندید."),
                                    color = DowTokens.Parchment.copy(alpha = 0.65f),
                                    fontSize = 9.sp,
                                )
                                Button(
                                    onClick = viewModel::reconnectToNearbyMatch,
                                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                                    modifier = Modifier.fillMaxWidth(),
                                ) { Text(strings.t("Reconnect to table", "اتصال دوباره به میز"), fontSize = 10.sp) }
                            }
                        }
                    }
                    if (isHost) {
                        Button(
                            onClick = {
                                viewModel.startNearbyMatchAsHost()
                                if (viewModel.uiState.value.gameState != null) onStartMatch()
                            },
                            enabled = uiState.nearbyRoster.size >= 2,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
                        ) {
                            Icon(Icons.Outlined.PlayArrow, null, tint = DowTokens.ParchmentLight)
                            Spacer(Modifier.width(6.dp))
                            Text(strings.start, fontWeight = FontWeight.Black, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DowLobbyScaffold(
    banner: Int,
    title: String,
    subtitle: String,
    strings: DowStrings,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable (Modifier) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0E1215), Color(0xFF1B1A17), Color(0xFF25211B)))),
        ) {
            Column(Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp),
                ) {
                    Image(
                        painter = painterResource(banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier.fillMaxSize().background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF0E1215).copy(alpha = 0.95f))),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.Outlined.ArrowBack, null, tint = DowTokens.ParchmentLight)
                        }
                        Spacer(Modifier.weight(1f))
                        trailing?.invoke()
                    }
                    Column(
                        modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(title.uppercase(), color = DowTokens.ParchmentLight, fontWeight = FontWeight.Black, fontSize = 24.sp, letterSpacing = 2.sp)
                        Text(subtitle, color = DowTokens.Parchment.copy(alpha = 0.72f), fontSize = 10.sp)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(12.dp)) {
                    content(Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun DowSetupPanel(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    isHost: Boolean,
    modifier: Modifier = Modifier,
) {
    val scenarios = remember(uiState.settings) { DowContent.scenariosFor(uiState.settings) }
    val selected = scenarios.firstOrNull { it.id == uiState.settings.scenarioId } ?: scenarios.firstOrNull()
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DowTokens.Ink.copy(alpha = 0.78f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Text(strings.scenario.uppercase(), color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.2.sp)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            ScenarioChip(strings.t("Random", "تصادفی"), uiState.settings.scenarioId == null, strings) {
                viewModel.setScenario(null)
            }
            scenarios.forEach { scenario ->
                ScenarioChip(
                    if (strings.isPersian) scenario.titleFa else scenario.titleEn,
                    scenario.id == uiState.settings.scenarioId,
                    strings,
                ) { viewModel.setScenario(scenario.id) }
            }
        }
        if (selected != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.94f))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    if (strings.isPersian) selected.titleFa else selected.titleEn,
                    color = DowTokens.Oxblood,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                )
                Text(
                    if (strings.isPersian) selected.narrativeFa else selected.narrativeEn,
                    color = DowTokens.Ink.copy(alpha = 0.78f),
                    fontSize = 9.sp,
                    lineHeight = 14.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${strings.digit(selected.startingMorale)} ${strings.morale}", color = DowTokens.Moss, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    Text("${strings.digit(selected.rounds)} ${strings.round}", color = DowTokens.Hazard, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                    Text("${strings.digit(selected.startZombiesColony)}+${strings.digit(selected.startZombiesLocations)} ${strings.zombies}", color = DowTokens.Oxblood, fontSize = 8.5.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "${strings.goal}: " + if (strings.isPersian) selected.goal.descriptionFa else selected.goal.descriptionEn,
                    color = DowTokens.Ink.copy(alpha = 0.85f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (selected.hardcoreGoal != selected.goal) {
                    Text(
                        text = "${strings.challenge}: " + if (strings.isPersian) selected.hardcoreGoal.descriptionFa else selected.hardcoreGoal.descriptionEn,
                        color = DowTokens.Crimson,
                        fontSize = 8.5.sp,
                    )
                }
            }
        }
        Text(strings.t("Expansions", "الحاقی‌ها"), color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 9.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DowSet.entries.forEach { set ->
                ToggleChip(
                    label = if (strings.isPersian) set.labelFa else set.labelEn,
                    selected = uiState.settings.hasSet(set),
                    enabled = isHost,
                    accent = DowTokens.Moss,
                ) { viewModel.toggleSet(set) }
            }
        }
        Text(strings.modules, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 9.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DowModule.entries.forEach { module ->
                ToggleChip(
                    label = if (strings.isPersian) module.labelFa else module.labelEn,
                    selected = uiState.settings.hasModule(module),
                    enabled = isHost,
                    accent = DowTokens.Hazard,
                ) { viewModel.toggleModule(module) }
            }
        }
        Text(strings.variants, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 9.sp)
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            DowVariant.entries.forEach { variant ->
                ToggleChip(
                    label = if (strings.isPersian) variant.labelFa else variant.labelEn,
                    selected = uiState.settings.hasVariant(variant),
                    enabled = isHost,
                    accent = DowTokens.Crimson,
                ) { viewModel.toggleVariant(variant) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(strings.difficulty, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 9.sp)
            DowBotDifficulty.entries.forEach { difficulty ->
                ToggleChip(
                    label = if (strings.isPersian) difficulty.labelFa else difficulty.labelEn,
                    selected = uiState.selectedBotDifficulty == difficulty,
                    enabled = isHost,
                    accent = DowTokens.Frost,
                ) { viewModel.setBotDifficulty(difficulty) }
            }
        }
        SwitchRow(
            label = strings.t("Crossroads stories", "داستان‌های چهارراه"),
            checked = uiState.settings.crossroadsEnabled,
            enabled = isHost,
        ) { viewModel.setCrossroadsEnabled(it) }
        SwitchRow(
            label = strings.t("Mature crossroads", "چهارراه‌های بزرگسال"),
            checked = uiState.settings.matureContentEnabled,
            enabled = isHost && uiState.settings.crossroadsEnabled,
        ) { viewModel.setMatureContentEnabled(it) }
        SwitchRow(
            label = strings.t("Guaranteed betrayer", "خیانتکار تضمین‌شده"),
            checked = uiState.settings.betrayalGuaranteed,
            enabled = isHost && !uiState.settings.isCoop(),
        ) { viewModel.setBetrayalGuaranteed(it) }
        Text(
            text = strings.t(
                "The Long Night adds despair, Raxxon, improvements and bandits. Warring Colonies adds its survivors, crises, crossroads and Lone Wolf content.",
                "شب طولانی ناامیدی، راکسون، بهسازی و راهزنان را اضافه می‌کند. مستعمره‌های متخاصم بازماندگان، بحران‌ها، چهارراه‌ها و محتوای گرگ تنها را می‌آورد.",
            ),
            color = DowTokens.Parchment.copy(alpha = 0.5f),
            fontSize = 7.5.sp,
            lineHeight = 11.sp,
        )
    }
}

@Composable
private fun StoryPreviewCard(uiState: DowUiState, strings: DowStrings) {
    val scenario = uiState.settings.scenarioId?.let { DowContent.mainObjectiveById(it) }
        ?: DowContent.scenariosFor(uiState.settings).firstOrNull()
    if (scenario == null) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DowTokens.Parchment.copy(alpha = 0.94f))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(strings.scenario, color = DowTokens.Oxblood, fontSize = 8.sp, fontWeight = FontWeight.Black)
        Text(if (strings.isPersian) scenario.titleFa else scenario.titleEn, color = DowTokens.Ink, fontSize = 13.sp, fontWeight = FontWeight.Black)
        Text(if (strings.isPersian) scenario.narrativeFa else scenario.narrativeEn, color = DowTokens.Ink.copy(alpha = 0.72f), fontSize = 8.5.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun SeatEditorCard(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onPickAvatar: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(DowTokens.Ink.copy(alpha = 0.78f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Groups, null, tint = DowTokens.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.survivors, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 10.sp, letterSpacing = 1.sp)
            Spacer(Modifier.weight(1f))
            Text("${strings.digit(uiState.passAndPlaySeats.size)}/5", color = DowTokens.Parchment.copy(alpha = 0.55f), fontSize = 8.sp)
        }
        uiState.passAndPlaySeats.forEachIndexed { index, seat ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(9.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.94f))
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .border(2.dp, DowTokens.playerColor(seat.colorIndex), CircleShape)
                            .clickable { onPickAvatar(seat.id) },
                    ) {
                        PixelAvatarImage(seat.avatarId, Modifier.fillMaxSize().clip(CircleShape))
                    }
                    OutlinedTextField(
                        value = seat.name,
                        onValueChange = { viewModel.updatePassAndPlaySeatName(seat.id, it) },
                        singleLine = true,
                        enabled = !seat.isBot,
                        textStyle = androidx.compose.ui.text.TextStyle(fontSize = 11.sp, color = DowTokens.Ink),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = DowTokens.Rust,
                            unfocusedBorderColor = DowTokens.Ink.copy(alpha = 0.25f),
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                        ),
                        modifier = Modifier.weight(1f).heightIn(min = 44.dp),
                    )
                    if (seat.isBot) {
                        Switch(
                            checked = true,
                            onCheckedChange = { viewModel.togglePassAndPlaySeatBot(seat.id) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DowTokens.ParchmentLight,
                                checkedTrackColor = DowTokens.Frost,
                            ),
                        )
                    } else {
                        Switch(
                            checked = false,
                            onCheckedChange = { viewModel.togglePassAndPlaySeatBot(seat.id) },
                            colors = SwitchDefaults.colors(
                                uncheckedThumbColor = DowTokens.ParchmentLight,
                                uncheckedTrackColor = DowTokens.Ink.copy(alpha = 0.3f),
                            ),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        if (seat.isBot) strings.t("BOT", "ربات") else strings.t("HUMAN", "انسانی"),
                        color = if (seat.isBot) DowTokens.Frost else DowTokens.Moss,
                        fontSize = 7.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                    if (seat.isBot) {
                        TextButton(
                            onClick = { viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id) },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                        ) {
                            Text(
                                DowBotDifficulty.fromNameSafe(seat.botDifficulty).let { if (strings.isPersian) it.labelFa else it.labelEn },
                                color = DowTokens.Ink.copy(alpha = 0.65f),
                                fontSize = 8.sp,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(DowTokens.playerColor(seat.colorIndex))
                            .clickable { viewModel.cyclePassAndPlaySeatColor(seat.id) }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(strings.t("COLOR", "رنگ"), color = Color.White, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    }
                    IconButton(
                        onClick = { viewModel.removePassAndPlaySeat(seat.id) },
                        enabled = uiState.passAndPlaySeats.size > 2,
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(Icons.Outlined.Delete, null, tint = DowTokens.Oxblood, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        TextButton(
            onClick = viewModel::addPassAndPlaySeat,
            enabled = uiState.passAndPlaySeats.size < 5,
        ) {
            Icon(Icons.Outlined.Add, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(14.dp))
            Text(strings.t("Add survivor", "افزودن بازمانده"), color = DowTokens.ParchmentLight, fontSize = 9.sp)
        }
    }
}

@Composable
private fun SavedMatchCard(uiState: DowUiState, strings: DowStrings, onOpen: () -> Unit) {
    val summary = uiState.savedLocalMatch ?: return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(DowTokens.Parchment.copy(alpha = 0.94f))
            .border(1.dp, DowTokens.Rust.copy(alpha = 0.5f), RoundedCornerShape(10.dp))
            .clickable(onClick = onOpen)
            .padding(9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(strings.t("Saved story", "داستان ذخیره‌شده"), color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 9.sp)
            Text(if (strings.isPersian) summary.progressFa else summary.progressEn, color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 8.sp)
        }
        Text(strings.resume, color = DowTokens.Moss, fontWeight = FontWeight.Bold, fontSize = 9.sp)
    }
}

@Composable
private fun NearbyConnectionCard(
    uiState: DowUiState,
    nearbyState: com.example.core.multiplayer.nearby.NearbyConnectionUiState,
    strings: DowStrings,
    onHost: () -> Unit,
    onScan: () -> Unit,
    onConnect: (String, String) -> Unit,
    onStop: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DowTokens.Ink.copy(alpha = 0.8f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Wifi, null, tint = DowTokens.Gold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.nearby, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 11.sp)
            Spacer(Modifier.weight(1f))
            Text(nearbyState.role.name, color = DowTokens.Parchment.copy(alpha = 0.5f), fontSize = 7.sp)
        }
        Text(nearbyState.statusMessage, color = DowTokens.Parchment.copy(alpha = 0.65f), fontSize = 8.5.sp)
        nearbyState.errorMessage?.let { Text(it, color = DowTokens.Crimson, fontSize = 8.sp) }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Button(
                onClick = onHost,
                enabled = nearbyState.role == NearbyRole.IDLE,
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Groups, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(strings.t("Host", "میزبان"), fontSize = 9.sp)
            }
            Button(
                onClick = onScan,
                enabled = nearbyState.role == NearbyRole.IDLE,
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                modifier = Modifier.weight(1f),
            ) {
                Icon(Icons.Outlined.Search, null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(3.dp))
                Text(strings.t("Scan", "جست‌وجو"), fontSize = 9.sp)
            }
            if (nearbyState.role != NearbyRole.IDLE) {
                TextButton(onClick = onStop) { Text(strings.t("Stop", "توقف"), color = DowTokens.Oxblood, fontSize = 9.sp) }
            }
        }
        if (nearbyState.discoveredTables.isNotEmpty() && nearbyState.role == NearbyRole.IDLE) {
            Text(strings.t("Nearby tables", "میزهای نزدیک"), color = DowTokens.ParchmentLight, fontWeight = FontWeight.Bold, fontSize = 9.sp)
            nearbyState.discoveredTables.forEach { table ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(7.dp))
                        .background(DowTokens.Parchment.copy(alpha = 0.1f))
                        .clickable { onConnect(table.endpointId, table.tableName) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(table.tableName, color = DowTokens.ParchmentLight, fontSize = 9.sp, modifier = Modifier.weight(1f))
                    Text(strings.t("Join", "ورود"), color = DowTokens.Gold, fontSize = 8.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun RosterCard(
    uiState: DowUiState,
    strings: DowStrings,
    isHost: Boolean,
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(DowTokens.Ink.copy(alpha = 0.8f))
            .border(1.dp, DowTokens.Gold.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(11.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(strings.survivors, color = DowTokens.Gold, fontWeight = FontWeight.Black, fontSize = 10.sp)
            Spacer(Modifier.weight(1f))
            Text("${strings.digit(uiState.nearbyRoster.size)}/5", color = DowTokens.Parchment.copy(alpha = 0.5f), fontSize = 8.sp)
        }
        uiState.nearbyRoster.forEach { seat ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(7.dp))
                    .background(DowTokens.Parchment.copy(alpha = 0.93f))
                    .padding(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(Modifier.size(28.dp).clip(CircleShape)) {
                    PixelAvatarImage(seat.avatarId, Modifier.fillMaxSize().clip(CircleShape))
                }
                Text(seat.name, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 9.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (seat.isBot) Text("BOT", color = DowTokens.Frost, fontSize = 7.sp, fontWeight = FontWeight.Black)
                if (seat.host) Text(strings.t("HOST", "میزبان"), color = DowTokens.Oxblood, fontSize = 7.sp, fontWeight = FontWeight.Black)
                if (seat.isBot && isHost) {
                    IconButton(onClick = { onRemoveBot(seat.id) }, modifier = Modifier.size(18.dp)) {
                        Icon(Icons.Outlined.Delete, null, tint = DowTokens.Oxblood, modifier = Modifier.size(12.dp))
                    }
                }
            }
        }
        if (isHost && uiState.nearbyRoster.size < 5) {
            TextButton(onClick = onAddBot) {
                Icon(Icons.Outlined.Add, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(14.dp))
                Text(strings.t("Add a bot", "افزودن ربات"), color = DowTokens.ParchmentLight, fontSize = 9.sp)
            }
        }
    }
}

@Composable
private fun ScenarioChip(label: String, selected: Boolean, strings: DowStrings, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (selected) DowTokens.Crimson else DowTokens.Parchment.copy(alpha = 0.1f))
            .border(1.dp, if (selected) DowTokens.Crimson else DowTokens.Parchment.copy(alpha = 0.14f), RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
    ) {
        Text(
            label,
            color = if (selected) DowTokens.ParchmentLight else DowTokens.Parchment.copy(alpha = 0.7f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ToggleChip(label: String, selected: Boolean, enabled: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) accent.copy(alpha = 0.8f) else DowTokens.Parchment.copy(alpha = 0.08f))
            .border(1.dp, if (selected) accent else DowTokens.Parchment.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 7.dp, vertical = 4.dp),
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Ink else DowTokens.Parchment.copy(alpha = if (enabled) 0.65f else 0.3f),
            fontSize = 7.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, enabled: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(label, color = DowTokens.Parchment.copy(alpha = if (enabled) 0.7f else 0.3f), fontSize = 8.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DowTokens.ParchmentLight,
                checkedTrackColor = DowTokens.Moss,
                uncheckedThumbColor = DowTokens.ParchmentLight,
                uncheckedTrackColor = DowTokens.Ink.copy(alpha = 0.4f),
            ),
        )
    }
}

@Composable
private fun ResumeOrRestartDialog(
    strings: DowStrings,
    summaryText: String,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.t("Resume the story?", "داستان ادامه یابد؟"), color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = { Text(summaryText, color = DowTokens.Ink.copy(alpha = 0.75f), fontSize = 10.sp) },
        confirmButton = {
            Button(onClick = onResume, colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss)) {
                Text(strings.resume, fontSize = 10.sp)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRestart) { Text(strings.restart, color = DowTokens.Oxblood, fontSize = 9.sp) }
                TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink, fontSize = 9.sp) }
            }
        },
    )
}
