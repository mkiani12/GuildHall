package com.example.games.deadofwinter.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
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
import com.example.games.deadofwinter.model.DowObjectiveDef
import com.example.games.deadofwinter.model.DowSet
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowPaper
import com.example.games.deadofwinter.ui.components.DowSectionLabel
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
        title = strings.title,
        subtitle = strings.t("Pass & Play · one table, everyone in the room", "نوبتی · یک میز، همه در یک اتاق"),
        strings = strings,
        onBack = onBack,
        onOpenArchive = { showArchive = true },
    ) { modifier ->
        BoxWithConstraints(modifier) {
            val wide = maxWidth >= 760.dp
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(
                        modifier = Modifier.weight(1.15f).fillMaxHeight().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StorySection(uiState, strings, viewModel)
                        RulesSection(uiState, strings, viewModel)
                    }
                    Column(Modifier.weight(0.85f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SeatSection(uiState, strings, viewModel, onPickAvatar = { avatarPickerSeatId = it })
                            uiState.savedLocalMatch?.let { SavedMatchRow(uiState, strings) { showResumeDialog = true } }
                            GamePreparationToggleCard(
                                enabled = uiState.preparationStageEnabled,
                                canEdit = true,
                                isPersian = strings.isPersian,
                                onToggle = viewModel::setPreparationStageEnabled,
                            )
                        }
                        StartButton(strings, startOrResume)
                    }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Column(
                        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StorySection(uiState, strings, viewModel)
                        SeatSection(uiState, strings, viewModel, onPickAvatar = { avatarPickerSeatId = it })
                        RulesSection(uiState, strings, viewModel)
                        uiState.savedLocalMatch?.let { SavedMatchRow(uiState, strings) { showResumeDialog = true } }
                        GamePreparationToggleCard(
                            enabled = uiState.preparationStageEnabled,
                            canEdit = true,
                            isPersian = strings.isPersian,
                            onToggle = viewModel::setPreparationStageEnabled,
                        )
                    }
                    StartButton(strings, startOrResume)
                }
            }
        }
    }

    avatarPickerSeatId?.let { seatId ->
        uiState.passAndPlaySeats.firstOrNull { it.id == seatId }?.let { seat ->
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
        val missing = required.filter { ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED }
        if (missing.isEmpty()) action() else {
            pendingNearbyAction = action
            permissionsLauncher.launch(missing.toTypedArray())
        }
    }
    val isHost = nearbyState.role == NearbyRole.HOST
    val isGuest = nearbyState.role == NearbyRole.GUEST

    DowLobbyScaffold(
        title = strings.title,
        subtitle = strings.t("Nearby table · Wi-Fi & Bluetooth", "میز نزدیک · وای‌فای و بلوتوث"),
        strings = strings,
        onBack = { viewModel.stopNearbySession(); onBack() },
        onOpenArchive = { },
    ) { modifier ->
        BoxWithConstraints(modifier) {
            val wide = maxWidth >= 760.dp
            val left: @Composable (Modifier) -> Unit = { m ->
                Column(m.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        NearbyRosterCard(uiState, strings, isHost, viewModel::addNearbyBot, viewModel::removeNearbyBot)
                    }
                    if (!isHost) {
                        StorySection(uiState, strings, viewModel, readOnly = true)
                    }
                }
            }
            val right: @Composable (Modifier) -> Unit = { m ->
                Column(m, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (isHost) {
                        Column(
                            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            RulesSection(uiState, strings, viewModel)
                        }
                        StartButton(strings) {
                            viewModel.startNearbyMatchAsHost()
                            if (viewModel.uiState.value.gameState != null) onStartMatch()
                        }
                    } else {
                        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            StoryDetail(uiState, strings)
                            Button(
                                onClick = viewModel::reconnectToNearbyMatch,
                                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(strings.t("Reconnect to table", "اتصال دوباره به میز"), fontSize = 10.sp) }
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.weight(1.1f).fillMaxHeight()) { left(Modifier.fillMaxSize()) }
                    Box(Modifier.weight(0.9f).fillMaxHeight()) { right(Modifier.fillMaxSize()) }
                }
            } else {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) { left(Modifier.fillMaxSize()) }
                    if (isHost) {
                        StartButton(strings) {
                            viewModel.startNearbyMatchAsHost()
                            if (viewModel.uiState.value.gameState != null) onStartMatch()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DowLobbyScaffold(
    title: String,
    subtitle: String,
    strings: DowStrings,
    onBack: () -> Unit,
    onOpenArchive: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr) {
        Box(Modifier.fillMaxSize().background(DowTokens.Table)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(158.dp)) {
                    Image(
                        painter = painterResource(R.drawable.img_dead_of_winter_hero),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.18f), Color(0xFF120F0C).copy(alpha = 0.97f)),
                            ),
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 8.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowBack, null, tint = DowTokens.Bone)
                        }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = onOpenArchive) {
                            Icon(Icons.Outlined.MenuBook, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(16.dp))
                            Text(strings.storyArchive, color = DowTokens.ParchmentLight, fontSize = 9.sp)
                        }
                    }
                    Column(Modifier.align(Alignment.BottomStart).padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Text(
                            title.uppercase(),
                            color = DowTokens.Bone,
                            fontWeight = FontWeight.Black,
                            fontSize = if (strings.isPersian) 23.sp else 27.sp,
                            letterSpacing = if (strings.isPersian) 0.sp else 2.4.sp,
                        )
                        Text(subtitle, color = DowTokens.Parchment.copy(alpha = 0.72f), fontSize = 10.sp)
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth().navigationBarsPadding().padding(12.dp),
                ) {
                    content(Modifier.fillMaxSize())
                }
            }
        }
    }
}

@Composable
private fun StorySection(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    readOnly: Boolean = false,
) {
    val scenarios = remember(uiState.settings) { DowContent.scenariosFor(uiState.settings) }
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DowSectionLabel(strings.scenario, color = if (readOnly) DowTokens.Steel else DowTokens.Oxblood)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            item {
                StoryPickCard(
                    title = strings.t("Random", "تصادفی"),
                    subtitle = strings.t("A new story each game", "هر بازی یک داستان تازه"),
                    selected = uiState.settings.scenarioId == null,
                    index = 0,
                    badge = strings.t("CASE 00", "پرونده ۰۰"),
                    onClick = if (readOnly) null else ({ viewModel.setScenario(null) }),
                )
            }
            itemsIndexed(scenarios, key = { _, scenario -> scenario.id }) { index, scenario ->
                StoryPickCard(
                    title = if (strings.isPersian) scenario.titleFa else scenario.titleEn,
                    subtitle = "${strings.digit(scenario.startingMorale)} ${strings.morale} · ${strings.digit(scenario.rounds)} ${strings.round}",
                    selected = uiState.settings.scenarioId == scenario.id,
                    index = index + 1,
                    badge = strings.t("STORY", "داستان") + " " + strings.digit((index + 1).toString().padStart(2, '0')),
                    onClick = if (readOnly) null else ({ viewModel.setScenario(scenario.id) }),
                )
            }
        }
        StoryDetail(uiState, strings)
    }
}

@Composable
private fun StoryPickCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    index: Int,
    badge: String,
    onClick: (() -> Unit)?,
) {
    val accent = when (index % 4) {
        0 -> DowTokens.Hazard
        1 -> DowTokens.Crimson
        2 -> DowTokens.Frost
        else -> DowTokens.Moss
    }
    val crop = when (index % 4) {
        0 -> Alignment.Center
        1 -> Alignment.TopStart
        2 -> Alignment.BottomEnd
        else -> Alignment.TopEnd
    }
    DowPaper(
        modifier = Modifier.width(158.dp).height(190.dp),
        selected = selected,
        elevation = if (selected) 10.dp else 5.dp,
        onClick = onClick,
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxWidth().height(112.dp).background(DowTokens.Navy)) {
                Image(
                    painter = painterResource(R.drawable.img_dead_of_winter_hero),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.82f)),
                        ),
                    ),
                )
                Box(Modifier.fillMaxSize().background(accent.copy(alpha = 0.10f)))
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp)
                        .background(DowTokens.Ink.copy(alpha = 0.74f), RoundedCornerShape(2.dp))
                        .border(1.dp, accent.copy(alpha = 0.65f), RoundedCornerShape(2.dp))
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                ) {
                    Text(
                        badge,
                        color = accent,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 0.9.sp,
                    )
                }
                Text(
                    "★",
                    color = DowTokens.Hazard.copy(alpha = 0.6f),
                    fontSize = 22.sp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(5.dp),
                )
                Text(
                    title.take(1).uppercase(),
                    color = DowTokens.Bone.copy(alpha = 0.12f),
                    fontSize = 54.sp,
                    fontWeight = FontWeight.Black,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 7.dp, bottom = 0.dp),
                )
            }
            Box(Modifier.fillMaxWidth().height(2.dp).background(accent.copy(alpha = 0.8f)))
            Column(Modifier.padding(horizontal = 7.dp, vertical = 5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(subtitle, color = DowTokens.Ink.copy(alpha = 0.58f), fontSize = 7.5.sp, maxLines = 2)
            }
        }
    }
}


@Composable
private fun StoryDetail(uiState: DowUiState, strings: DowStrings) {
    val scenario = uiState.settings.scenarioId?.let { DowContent.mainObjectiveById(it) }
        ?: DowContent.scenariosFor(uiState.settings).firstOrNull()
        ?: return
    DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                if (strings.isPersian) scenario.titleFa else scenario.titleEn,
                color = DowTokens.Oxblood,
                fontWeight = FontWeight.Black,
                fontSize = 20.sp,
            )
            Text(
                if (strings.isPersian) scenario.narrativeFa else scenario.narrativeEn,
                color = DowTokens.Ink.copy(alpha = 0.78f),
                fontSize = 9.5.sp,
                lineHeight = 15.sp,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StoryStamp("${strings.digit(scenario.startingMorale)}", strings.morale, DowTokens.Moss)
                StoryStamp("${strings.digit(scenario.rounds)}", strings.round, DowTokens.Hazard)
                StoryStamp("${strings.digit(scenario.startZombiesColony)}+${strings.digit(scenario.startZombiesLocations)}", strings.zombies, DowTokens.Oxblood)
            }
            Text(
                "${strings.goal}: " + if (strings.isPersian) scenario.goal.descriptionFa else scenario.goal.descriptionEn,
                color = DowTokens.Ink,
                fontWeight = FontWeight.Bold,
                fontSize = 9.5.sp,
            )
            if (scenario.hardcoreGoal != scenario.goal) {
                Text(
                    "${strings.challenge}: " + if (strings.isPersian) scenario.hardcoreGoal.descriptionFa else scenario.hardcoreGoal.descriptionEn,
                    color = DowTokens.Crimson,
                    fontSize = 8.5.sp,
                )
            }
            if (scenario.setupEn.isNotBlank()) {
                Text(
                    "${strings.setup}: " + if (strings.isPersian) scenario.setupFa else scenario.setupEn,
                    color = DowTokens.Ink.copy(alpha = 0.62f),
                    fontSize = 8.sp,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}

@Composable
private fun StoryStamp(value: String, label: String, color: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(3.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.36f), RoundedCornerShape(3.dp))
            .padding(horizontal = 6.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(value, color = color, fontWeight = FontWeight.Black, fontSize = 11.sp)
        Text(label, color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 7.sp)
    }
}

@Composable
private fun RulesSection(uiState: DowUiState, strings: DowStrings, viewModel: DowSessionViewModel) {
    var expansionsOpen by remember { mutableStateOf(false) }
    var modulesOpen by remember { mutableStateOf(false) }
    var variantsOpen by remember { mutableStateOf(false) }
    var contentOpen by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DowSectionLabel(strings.t("Colony rules", "قوانین کلنی"))
        CollapsibleRuleRow(
            title = strings.t("World & expansions", "جهان و الحاقی‌ها"),
            summary = uiState.settings.includedSets.joinToString(" · ") { set ->
                DowSet.entries.firstOrNull { it.name == set }?.let { if (strings.isPersian) it.labelFa else it.labelEn } ?: set
            },
            open = expansionsOpen,
            onToggle = { expansionsOpen = !expansionsOpen },
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DowSet.entries.forEach { set ->
                    ToggleChip(
                        label = if (strings.isPersian) set.labelFa else set.labelEn,
                        selected = uiState.settings.hasSet(set),
                        accent = DowTokens.Moss,
                    ) { viewModel.toggleSet(set) }
                }
            }
        }
        CollapsibleRuleRow(
            title = strings.modules,
            summary = if (uiState.settings.modules.isEmpty()) strings.t("Core only", "فقط پایه") else uiState.settings.modules.joinToString(" · ") { module ->
                DowModule.entries.firstOrNull { it.name == module }?.let { if (strings.isPersian) it.labelFa else it.labelEn } ?: module
            },
            open = modulesOpen,
            onToggle = { modulesOpen = !modulesOpen },
        ) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                DowModule.entries.forEach { module ->
                    ToggleChip(
                        label = if (strings.isPersian) module.labelFa else module.labelEn,
                        selected = uiState.settings.hasModule(module),
                        accent = DowTokens.Hazard,
                    ) { viewModel.toggleModule(module) }
                }
            }
        }
        CollapsibleRuleRow(
            title = strings.variants,
            summary = uiState.settings.variants.joinToString(" · ") { variant ->
                DowVariant.entries.firstOrNull { it.name == variant }?.let { if (strings.isPersian) it.labelFa else it.labelEn } ?: variant
            },
            open = variantsOpen,
            onToggle = { variantsOpen = !variantsOpen },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    DowVariant.entries.filter { it != DowVariant.FIRST_PLAYER_VOTE }.forEach { variant ->
                        ToggleChip(
                            label = if (strings.isPersian) variant.labelFa else variant.labelEn,
                            selected = uiState.settings.hasVariant(variant),
                            accent = DowTokens.Crimson,
                        ) { viewModel.toggleVariant(variant) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.difficulty, color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 8.sp, fontWeight = FontWeight.Bold)
                    DowBotDifficulty.entries.forEach { difficulty ->
                        ToggleChip(
                            label = if (strings.isPersian) difficulty.labelFa else difficulty.labelEn,
                            selected = uiState.selectedBotDifficulty == difficulty,
                            accent = DowTokens.Frost,
                        ) { viewModel.setBotDifficulty(difficulty) }
                    }
                }
            }
        }
        CollapsibleRuleRow(
            title = strings.t("Content & tone", "محتوا و فضای بازی"),
            summary = strings.t("Crossroads, maturity, betrayer", "چهارراه‌ها، بزرگسال، خیانتکار"),
            open = contentOpen,
            onToggle = { contentOpen = !contentOpen },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SwitchLine(strings.t("Crossroads stories", "داستان‌های چهارراه"), uiState.settings.crossroadsEnabled) {
                    viewModel.setCrossroadsEnabled(it)
                }
                SwitchLine(strings.t("Mature crossroads", "چهارراه‌های بزرگسال"), uiState.settings.matureContentEnabled, uiState.settings.crossroadsEnabled) {
                    viewModel.setMatureContentEnabled(it)
                }
                SwitchLine(strings.t("Guaranteed betrayer", "خیانتکار تضمین‌شده"), uiState.settings.betrayalGuaranteed, !uiState.settings.isCoop()) {
                    viewModel.setBetrayalGuaranteed(it)
                }
            }
        }
    }
}

@Composable
private fun CollapsibleRuleRow(
    title: String,
    summary: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .clip(RoundedCornerShape(6.dp))
            .background(DowTokens.Parchment.copy(alpha = 0.94f))
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.35f), RoundedCornerShape(6.dp)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 10.sp)
                if (!open) {
                    Text(summary, color = DowTokens.Ink.copy(alpha = 0.5f), fontSize = 7.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            Icon(if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore, null, tint = DowTokens.Ink.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        }
        AnimatedVisibility(visible = open) {
            Box(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, bottom = 9.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun SwitchLine(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = DowTokens.Ink.copy(alpha = if (enabled) 0.72f else 0.3f), fontSize = 9.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = DowTokens.ParchmentLight,
                checkedTrackColor = DowTokens.Moss,
                uncheckedThumbColor = DowTokens.ParchmentLight,
                uncheckedTrackColor = DowTokens.Ink.copy(alpha = 0.3f),
            ),
        )
    }
}

@Composable
private fun ToggleChip(label: String, selected: Boolean, accent: Color, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (selected) accent.copy(alpha = 0.88f) else DowTokens.ParchmentDark.copy(alpha = 0.35f))
            .border(1.dp, if (selected) accent else DowTokens.Ink.copy(alpha = 0.2f), RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (selected) DowTokens.Bone else DowTokens.Ink.copy(alpha = 0.7f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
private fun SeatSection(
    uiState: DowUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    onPickAvatar: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DowSectionLabel(strings.survivors)
            Spacer(Modifier.weight(1f))
            Text("${strings.digit(uiState.passAndPlaySeats.size)}/5", color = DowTokens.Parchment.copy(alpha = 0.5f), fontSize = 8.sp)
        }
        uiState.passAndPlaySeats.forEach { seat ->
            DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
                Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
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
                                unfocusedBorderColor = DowTokens.Ink.copy(alpha = 0.22f),
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                            ),
                            modifier = Modifier.weight(1f).heightIn(min = 42.dp),
                        )
                        Switch(
                            checked = seat.isBot,
                            onCheckedChange = { viewModel.togglePassAndPlaySeatBot(seat.id) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = DowTokens.ParchmentLight,
                                checkedTrackColor = DowTokens.Frost,
                                uncheckedThumbColor = DowTokens.ParchmentLight,
                                uncheckedTrackColor = DowTokens.Ink.copy(alpha = 0.25f),
                            ),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            if (seat.isBot) strings.t("SMART BOT", "ربات هوشمند") else strings.t("HUMAN", "انسانی"),
                            color = if (seat.isBot) DowTokens.Frost else DowTokens.Moss,
                            fontSize = 7.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                        )
                        if (seat.isBot) {
                            TextButton(
                                onClick = { viewModel.cyclePassAndPlaySeatBotDifficulty(seat.id) },
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            ) {
                                Text(
                                    DowBotDifficulty.fromNameSafe(seat.botDifficulty).let { if (strings.isPersian) it.labelFa else it.labelEn },
                                    color = DowTokens.Ink.copy(alpha = 0.6f),
                                    fontSize = 8.sp,
                                )
                            }
                        }
                        Spacer(Modifier.weight(1f))
                        Box(
                            Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(DowTokens.playerColor(seat.colorIndex))
                                .border(1.dp, DowTokens.Ink.copy(alpha = 0.4f), CircleShape)
                                .clickable { viewModel.cyclePassAndPlaySeatColor(seat.id) },
                        )
                        IconButton(
                            onClick = { viewModel.removePassAndPlaySeat(seat.id) },
                            enabled = uiState.passAndPlaySeats.size > 2,
                            modifier = Modifier.size(24.dp),
                        ) {
                            Icon(Icons.Outlined.Delete, null, tint = DowTokens.Oxblood.copy(alpha = 0.8f), modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }
        TextButton(onClick = viewModel::addPassAndPlaySeat, enabled = uiState.passAndPlaySeats.size < 5) {
            Icon(Icons.Outlined.Add, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(15.dp))
            Text(strings.t("Add survivor", "افزودن بازمانده"), color = DowTokens.ParchmentLight, fontSize = 9.sp)
        }
    }
}

@Composable
private fun StartButton(strings: DowStrings, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(56.dp),
        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Oxblood),
        shape = RoundedCornerShape(5.dp),
    ) {
        Icon(Icons.Outlined.PlayArrow, null, tint = DowTokens.Bone)
        Spacer(Modifier.width(8.dp))
        Text(strings.start, fontWeight = FontWeight.Black, fontSize = 13.sp, letterSpacing = 1.sp)
    }
}

@Composable
private fun SavedMatchRow(uiState: DowUiState, strings: DowStrings, onOpen: () -> Unit) {
    val summary = uiState.savedLocalMatch ?: return
    DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 3.dp, onClick = onOpen) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(strings.t("Saved story", "داستان ذخیره‌شده"), color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 9.sp)
                Text(if (strings.isPersian) summary.progressFa else summary.progressEn, color = DowTokens.Ink.copy(alpha = 0.68f), fontSize = 8.sp)
            }
            Text(strings.resume, color = DowTokens.Moss, fontWeight = FontWeight.Bold, fontSize = 9.sp)
        }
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
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        DowSectionLabel(strings.nearby)
        DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 4.dp) {
            Column(Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text(nearbyState.statusMessage, color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 9.sp)
                nearbyState.errorMessage?.let { Text(it, color = DowTokens.Crimson, fontSize = 8.sp) }
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Button(
                        onClick = onHost,
                        enabled = nearbyState.role == NearbyRole.IDLE,
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Groups, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.t("Host", "میزبان"), fontSize = 9.sp)
                    }
                    Button(
                        onClick = onScan,
                        enabled = nearbyState.role == NearbyRole.IDLE,
                        colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Outlined.Search, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.t("Find table", "یافتن میز"), fontSize = 9.sp)
                    }
                }
                if (nearbyState.role != NearbyRole.IDLE) {
                    TextButton(onClick = onStop) { Text(strings.t("Stop", "توقف"), color = DowTokens.Oxblood, fontSize = 9.sp) }
                }
            }
        }
        if (nearbyState.discoveredTables.isNotEmpty() && nearbyState.role == NearbyRole.IDLE) {
            nearbyState.discoveredTables.forEach { table ->
                DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 2.dp, onClick = { onConnect(table.endpointId, table.tableName) }) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(table.tableName, color = DowTokens.Ink, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Text(strings.t("Join", "ورود"), color = DowTokens.Moss, fontSize = 9.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}

@Composable
private fun NearbyRosterCard(
    uiState: DowUiState,
    strings: DowStrings,
    isHost: Boolean,
    onAddBot: () -> Unit,
    onRemoveBot: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        DowSectionLabel(strings.survivors)
        uiState.nearbyRoster.forEach { seat ->
            DowPaper(modifier = Modifier.fillMaxWidth(), elevation = 3.dp) {
                Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.size(32.dp).clip(CircleShape)) {
                        PixelAvatarImage(seat.avatarId, Modifier.fillMaxSize().clip(CircleShape))
                    }
                    Text(seat.name, color = DowTokens.Ink, fontWeight = FontWeight.Bold, fontSize = 10.sp, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (seat.host) Text(strings.t("HOST", "میزبان"), color = DowTokens.Oxblood, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    if (seat.isBot) Text(strings.t("BOT", "ربات"), color = DowTokens.Frost, fontSize = 7.sp, fontWeight = FontWeight.Black)
                    if (seat.isBot && isHost) {
                        IconButton(onClick = { onRemoveBot(seat.id) }, modifier = Modifier.size(22.dp)) {
                            Icon(Icons.Outlined.Delete, null, tint = DowTokens.Oxblood, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
        if (isHost && uiState.nearbyRoster.size < 5) {
            TextButton(onClick = onAddBot) {
                Icon(Icons.Outlined.Add, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(15.dp))
                Text(strings.t("Add a bot", "افزودن ربات"), color = DowTokens.ParchmentLight, fontSize = 9.sp)
            }
        }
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
            Button(onClick = onResume, colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss)) { Text(strings.resume, fontSize = 10.sp) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onRestart) { Text(strings.restart, color = DowTokens.Oxblood, fontSize = 9.sp) }
                TextButton(onClick = onDismiss) { Text(strings.cancel, color = DowTokens.Ink, fontSize = 9.sp) }
            }
        },
    )
}
