package com.example.games.deadofwinter.ui.screens

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.components.DowActionDock
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowAttackPickerDialog
import com.example.games.deadofwinter.ui.components.DowBoardCanvas
import com.example.games.deadofwinter.ui.components.DowColonyReportDialog
import com.example.games.deadofwinter.ui.components.DowCrisisDialog
import com.example.games.deadofwinter.ui.components.DowCrossroadsDialog
import com.example.games.deadofwinter.ui.components.DowExileVoteDialog
import com.example.games.deadofwinter.ui.components.DowExitConfirmDialog
import com.example.games.deadofwinter.ui.components.DowHandDialog
import com.example.games.deadofwinter.ui.components.DowLocationPickerDialog
import com.example.games.deadofwinter.ui.components.DowLogDialog
import com.example.games.deadofwinter.ui.components.DowPlayerRail
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtain
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowSpendFoodDialog
import com.example.games.deadofwinter.ui.components.DowStatsDialog
import com.example.games.deadofwinter.ui.components.DowTopHud
import com.example.games.deadofwinter.ui.components.DowVictoryOverlay
import com.example.games.deadofwinter.ui.components.DowVoteTargetPickerDialog
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

@Composable
fun DowMatchWorkspaceScreen(
    uiState: DowUiState,
    nearbyState: NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onExitToHub: () -> Unit,
    onReconnectNearby: () -> Unit = {},
) {
    val context = LocalContext.current
    val activity = context as? Activity
    GameOrientationEffect(activity)
    GameImmersiveFullscreenEffect()

    var showHand by remember { mutableStateOf(false) }
    var showCrisis by remember { mutableStateOf(false) }
    var showStats by remember { mutableStateOf(false) }
    var showLog by remember { mutableStateOf(false) }
    var showArchive by remember { mutableStateOf(false) }
    var archiveTab by remember { mutableStateOf(DowArchiveTab.RULES) }
    var showMove by remember { mutableStateOf(false) }
    var showAttack by remember { mutableStateOf(false) }
    var showAttract by remember { mutableStateOf(false) }
    var showVote by remember { mutableStateOf(false) }
    var showSpendFood by remember { mutableStateOf(false) }
    var showExit by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSearchNoise by remember { mutableStateOf(false) }

    val state = uiState.gameState
    if (state == null) {
        DowRecoveryOverlay(
            uiState = uiState,
            strings = strings,
            onResume = { if (viewModel.resumeSavedLocalMatch()) Unit },
            onRestart = { viewModel.restartLocalMatch() },
            onExit = onExitToHub,
        )
        return
    }

    val active = state.activePlayer()
    val onlineUid = runCatching { Firebase.auth.currentUser?.uid }.getOrNull()
    val isMyTurn = when (state.modeEnum()) {
        com.example.games.chinatown.model.GameMode.PASS_AND_PLAY -> active != null && uiState.viewingPlayerId == active.id && !active.isBot && uiState.privacyCurtainForPlayerId == null
        com.example.games.chinatown.model.GameMode.NEARBY_LOCAL -> active != null && uiState.localPlayerId == active.id && !active.isBot
        com.example.games.chinatown.model.GameMode.ONLINE -> active != null && onlineUid != null && active.id == onlineUid
    }
    val activeSurvivorForDock = active?.survivorById(uiState.selectedSurvivorId) ?: active?.livingSurvivors()?.firstOrNull()
    val canBuildImprovement = activeSurvivorForDock?.locationId == com.example.games.deadofwinter.data.DowBoard.COLONY_ID &&
        state.settings.hasModule(com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS) &&
        state.colony.improvements.any { !it.completed } &&
        active?.unusedDice?.any { it >= 3 } == true
    val canContainRaxxon = activeSurvivorForDock?.locationId == com.example.games.deadofwinter.data.DowBoard.RAXXON &&
        state.raxxon != null &&
        state.raxxon!!.placedDice.size < 2 &&
        active?.unusedDice?.any { it in state.raxxon!!.containmentCode } == true
    val canResolveColony = when (state.modeEnum()) {
        com.example.games.chinatown.model.GameMode.PASS_AND_PLAY -> true
        com.example.games.chinatown.model.GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
        com.example.games.chinatown.model.GameMode.ONLINE -> onlineUid != null && uiState.activeOnlineHostUid == onlineUid
    }
    val canKickPlayers = canResolveColony
    val pendingSearch = state.pendingSearch
    val pendingExile = state.pendingExile
    val activeCrossroads = state.activeCrossroads?.let { com.example.games.deadofwinter.data.DowContent.crossroadsById(it.cardId) }

    BackHandler(enabled = !state.isOver()) { showExit = true }
    BackHandler(enabled = state.isOver()) { onExitToHub() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DowTokens.Ink),
    ) {
        DowBoardCanvas(
            state = state,
            strings = strings,
            selectedSurvivorId = uiState.selectedSurvivorId,
            selectedLocationId = uiState.selectedLocationId,
            onLocationTap = { locationId ->
                viewModel.selectLocation(locationId)
                val first = state.survivorsAt(locationId).firstOrNull { it.first.id == uiState.viewingPlayerId }
                    ?: state.survivorsAt(locationId).firstOrNull()
                if (first != null) viewModel.selectSurvivor(first.second.instanceId)
            },
            onSurvivorTap = { survivorId ->
                viewModel.selectSurvivor(survivorId)
                val location = state.allSurvivors().firstOrNull { it.second.instanceId == survivorId }?.second?.locationId
                viewModel.selectLocation(location)
            },
            modifier = Modifier.fillMaxSize().padding(top = 48.dp, bottom = 78.dp),
        )

        DowTopHud(
            uiState = uiState,
            strings = strings,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenStats = { showStats = true },
            onOpenLog = { showLog = true },
            onOpenRules = {
                archiveTab = DowArchiveTab.RULES
                showArchive = true
            },
            onOpenArchive = {
                archiveTab = DowArchiveTab.STORIES
                showArchive = true
            },
            onOpenSettings = { showSettings = true },
            onExit = { showExit = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        DowPlayerRail(
            uiState = uiState,
            strings = strings,
            canKickPlayers = canKickPlayers,
            onViewPlayerProfile = { },
            onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp),
        )

        DowActionDock(
            state = state,
            strings = strings,
            selectedSurvivorId = uiState.selectedSurvivorId,
            selectedDieIndex = uiState.selectedDieIndex,
            isMyTurn = isMyTurn,
            canResolveColony = canResolveColony,
            onSelectDie = viewModel::selectDie,
            onOpenMove = { showMove = true },
            onSearch = { showSearchNoise = true },
            onOpenAttack = { showAttack = true },
            onBarricade = viewModel::barricade,
            onCleanWaste = viewModel::cleanWaste,
            canBuildImprovement = canBuildImprovement,
            onBuildImprovement = viewModel::buildImprovement,
            canContainRaxxon = canContainRaxxon,
            onContainRaxxon = viewModel::containRaxxon,
            onOpenAttract = { showAttract = true },
            onUseAbility = viewModel::useAbility,
            onOpenHand = { showHand = true },
            onOpenCrisis = { showCrisis = true },
            onOpenVote = { showVote = true },
            onEndTurn = viewModel::endTurn,
            onResolveColony = viewModel::resolveColonyPhase,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (!isMyTurn && state.phaseEnum() == DowPhase.PLAYER_TURNS && active != null && !active.isBot) {
            Text(
                text = strings.t("Waiting for ${active.name}…", "در انتظار ${active.name}…"),
                color = DowTokens.ParchmentLight,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 12.dp, bottom = 84.dp)
                    .background(DowTokens.Ink.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }
        if (uiState.isBotThinking || active?.isBot == true) {
            Text(
                text = strings.t("The winter bot is thinking…", "ربات زمستان در حال فکر کردن است…"),
                color = DowTokens.Hazard,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 84.dp)
                    .background(DowTokens.Ink.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            )
        }

        uiState.privacyCurtainForPlayerId?.let { playerId ->
            val player = state.playerById(playerId)
            DowPrivacyCurtain(
                playerName = player?.name ?: strings.t("Next survivor", "بازمانده بعدی"),
                strings = strings,
                onReveal = viewModel::revealPrivacyCurtain,
            )
        }

        if (pendingSearch != null && pendingSearch.playerId == uiState.viewingPlayerId) {
            DowSearchDialog(uiState = uiState, strings = strings) { index ->
                viewModel.resolveSearch(index)
                viewModel.dismissSearchReveal()
            }
        }

        if (pendingExile != null && pendingExile.waitingFor.contains(uiState.viewingPlayerId)) {
            DowExileVoteDialog(uiState = uiState, strings = strings, onVote = viewModel::castExileVote)
        }

        if (activeCrossroads != null && state.activeCrossroads?.playerId == uiState.viewingPlayerId && active?.isBot != true) {
            DowCrossroadsDialog(
                card = activeCrossroads,
                state = state,
                strings = strings,
                playerId = uiState.viewingPlayerId,
                onChoose = viewModel::resolveCrossroads,
            )
        }

        uiState.colonyReport?.let { report ->
            DowColonyReportDialog(report = report, strings = strings, onDismiss = viewModel::dismissColonyReport)
        }

        if (showHand) {
            DowHandDialog(
                uiState = uiState,
                strings = strings,
                onDismiss = { showHand = false },
                onPlayItem = { itemId, targetSurvivorId, locationId ->
                    viewModel.playItem(itemId, targetSurvivorId, locationId)
                },
                onToggleCardSelection = viewModel::toggleCardSelection,
                onClearSelection = viewModel::clearCardSelection,
                onAddToCrisis = {
                    viewModel.addSelectedCardsToCrisis()
                    viewModel.clearCardSelection()
                    showHand = false
                },
                onHandOff = viewModel::handOff,
            )
        }
        if (showCrisis) {
            DowCrisisDialog(
                uiState = uiState,
                strings = strings,
                onDismiss = { showCrisis = false },
                onAddCards = { cards ->
                    cards.forEach(viewModel::toggleCardSelection)
                    viewModel.addSelectedCardsToCrisis()
                    viewModel.clearCardSelection()
                    showCrisis = false
                },
            )
        }
        if (showSearchNoise) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showSearchNoise = false },
                containerColor = DowTokens.Parchment,
                title = { Text(strings.search, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            strings.t("Draw the top card, or make noise to draw more and keep the best one. Noise becomes zombies in the colony phase.", "کارت رویی را بکشید، یا با ایجاد سر و صدا کارت بیشتری بکشید و بهترین را نگه دارید. سر و صدا در مرحله کلنی زامبی می‌شود."),
                            color = DowTokens.Ink.copy(alpha = 0.75f),
                            fontSize = 9.sp,
                        )
                        listOf(0 to strings.t("Quiet search · 1 card", "جست‌وجوی آرام · ۱ کارت"), 1 to strings.t("Make noise · 2 cards, +1 noise", "سر و صدا · ۲ کارت، +۱ سر و صدا"), 2 to strings.t("Loud search · 3 cards, +2 noise", "جست‌وجوی بلند · ۳ کارت، +۲ سر و صدا")).forEach { (noise, label) ->
                            Button(
                                onClick = {
                                    showSearchNoise = false
                                    viewModel.search(noise)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (noise == 0) DowTokens.Moss else DowTokens.Charcoal),
                                modifier = Modifier.fillMaxWidth(),
                            ) { Text(label, fontSize = 9.sp) }
                        }
                    }
                },
                confirmButton = { TextButton(onClick = { showSearchNoise = false }) { Text(strings.cancel, color = DowTokens.Ink) } },
            )
        }
        if (showMove) {
            DowLocationPickerDialog(
                state = state,
                strings = strings,
                title = strings.move,
                onDismiss = { showMove = false },
                onPick = {
                    showMove = false
                    viewModel.moveSelected(it)
                },
            )
        }
        if (showAttract) {
            DowLocationPickerDialog(
                state = state.copy(locations = state.locations.filterValues { it.zombies > 0 }),
                strings = strings,
                title = strings.attract,
                includeColony = false,
                onDismiss = { showAttract = false },
                onPick = {
                    showAttract = false
                    viewModel.attract(it)
                },
            )
        }
        if (showAttack) {
            DowAttackPickerDialog(
                state = state,
                strings = strings,
                selectedSurvivorId = uiState.selectedSurvivorId,
                onDismiss = { showAttack = false },
                onAttackZombie = {
                    showAttack = false
                    viewModel.attackZombie()
                },
                onAttackBandit = {
                    showAttack = false
                    viewModel.attackBandit()
                },
                onAttackSurvivor = { playerId, survivorId ->
                    showAttack = false
                    viewModel.attackSurvivor(playerId, survivorId)
                },
            )
        }
        if (showVote) {
            DowVoteTargetPickerDialog(
                state = state,
                strings = strings,
                localPlayerId = uiState.viewingPlayerId,
                onDismiss = { showVote = false },
                onPick = {
                    showVote = false
                    viewModel.voteToExile(it)
                },
            )
        }
        if (showSpendFood) {
            DowSpendFoodDialog(
                state = state,
                strings = strings,
                onDismiss = { showSpendFood = false },
                onSpend = { amount, dieIndex ->
                    showSpendFood = false
                    viewModel.spendFood(amount, dieIndex)
                },
            )
        }
        if (showStats) {
            DowStatsDialog(uiState = uiState, strings = strings, onDismiss = { showStats = false })
        }
        if (showLog) {
            DowLogDialog(state = state, strings = strings, viewingPlayerId = uiState.viewingPlayerId, onDismiss = { showLog = false })
        }
        if (showArchive) {
            DowArchiveDialog(strings = strings, initialTab = archiveTab, onDismiss = { showArchive = false })
        }
        if (showSettings) {
            DowInMatchSettingsDialog(
                strings = strings,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                onRules = {
                    showSettings = false
                    archiveTab = DowArchiveTab.RULES
                    showArchive = true
                },
                onStories = {
                    showSettings = false
                    archiveTab = DowArchiveTab.STORIES
                    showArchive = true
                },
                onSpendFood = {
                    showSettings = false
                    showSpendFood = true
                },
                onDismiss = { showSettings = false },
            )
        }
        if (showExit) {
            DowExitConfirmDialog(
                strings = strings,
                isPassAndPlay = state.modeEnum() == com.example.games.chinatown.model.GameMode.PASS_AND_PLAY,
                onDismiss = { showExit = false },
                onExit = {
                    showExit = false
                    onExitToHub()
                },
                onRestart = {
                    showExit = false
                    viewModel.restartLocalMatch()
                },
            )
        }

        if (state.isOver()) {
            DowVictoryOverlay(
                state = state,
                strings = strings,
                onRematch = {
                    if (state.modeEnum() == com.example.games.chinatown.model.GameMode.PASS_AND_PLAY) {
                        viewModel.restartLocalMatch()
                    } else {
                        onExitToHub()
                    }
                },
                onExit = onExitToHub,
            )
        }

        if (state.modeEnum() == com.example.games.chinatown.model.GameMode.NEARBY_LOCAL &&
            nearbyState.role == NearbyRole.GUEST &&
            nearbyState.connectedEndpoints.isEmpty()
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 86.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(DowTokens.Oxblood.copy(alpha = 0.9f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Wifi, null, tint = DowTokens.ParchmentLight, modifier = Modifier.size(14.dp))
                Text(strings.t("Connection lost", "اتصال قطع شد"), color = DowTokens.ParchmentLight, fontSize = 9.sp)
                TextButton(onClick = onReconnectNearby) {
                    Text(strings.t("Reconnect", "اتصال دوباره"), color = DowTokens.Gold, fontSize = 9.sp)
                }
            }
        }
    }
}

@Composable
private fun DowRecoveryOverlay(
    uiState: DowUiState,
    strings: DowStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DowTokens.Ink, Color.Black))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(DowTokens.Parchment)
                .border(2.dp, DowTokens.Ink, RoundedCornerShape(14.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(strings.title, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 20.sp)
            Text(
                strings.t("The table is recovering. Resume your saved story or begin again.", "میز در حال بازیابی است. داستان ذخیره‌شده را ادامه دهید یا از نو شروع کنید."),
                color = DowTokens.Ink.copy(alpha = 0.72f),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
            )
            uiState.savedLocalMatch?.let { summary ->
                Text(
                    if (strings.isPersian) summary.progressFa else summary.progressEn,
                    color = DowTokens.Ink,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                )
            }
            Button(
                onClick = onResume,
                enabled = uiState.savedLocalMatch != null,
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(strings.resume, fontSize = 10.sp) }
            Button(
                onClick = onRestart,
                colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                modifier = Modifier.fillMaxWidth(),
            ) { Text(strings.t("New story", "داستان جدید"), fontSize = 10.sp) }
            TextButton(onClick = onExit) { Text(strings.exit, color = DowTokens.Ink.copy(alpha = 0.6f), fontSize = 9.sp) }
        }
    }
}

@Composable
private fun DowInMatchSettingsDialog(
    strings: DowStrings,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    onRules: () -> Unit,
    onStories: () -> Unit,
    onSpendFood: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.settings, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onToggleSound).padding(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(strings.t("Sound & haptics", "صدا و لرزش"), color = DowTokens.Ink, fontSize = 10.sp, modifier = Modifier.weight(1f))
                    Text(if (soundEnabled) strings.t("On", "روشن") else strings.t("Off", "خاموش"), color = DowTokens.Moss, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onRules, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.rules, color = DowTokens.Ink, fontSize = 10.sp)
                }
                TextButton(onClick = onStories, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.storyArchive, color = DowTokens.Ink, fontSize = 10.sp)
                }
                TextButton(onClick = onSpendFood, modifier = Modifier.fillMaxWidth()) {
                    Text(strings.spendFood, color = DowTokens.Ink, fontSize = 10.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close, color = DowTokens.Ink) } },
    )
}

@Composable
private fun GameOrientationEffect(activity: Activity?) {
    DisposableEffect(activity) {
        val previous = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            if (previous != null && previous != ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED) {
                activity.requestedOrientation = previous
            } else {
                activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            }
        }
    }
}
