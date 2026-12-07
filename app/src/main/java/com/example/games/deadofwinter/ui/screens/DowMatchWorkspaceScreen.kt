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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarImage
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowAttackPickerDialog
import com.example.games.deadofwinter.ui.components.DowBoardCanvas
import com.example.games.deadofwinter.ui.components.DowColonyReportDialog
import com.example.games.deadofwinter.ui.components.DowCommandDeck
import com.example.games.deadofwinter.ui.components.DowCrisisDialog
import com.example.games.deadofwinter.ui.components.DowCrossroadsDialog
import com.example.games.deadofwinter.ui.components.DowExileVoteDialog
import com.example.games.deadofwinter.ui.components.DowExitConfirmDialog
import com.example.games.deadofwinter.ui.components.DowGameHud
import com.example.games.deadofwinter.ui.components.DowHandDialog
import com.example.games.deadofwinter.ui.components.DowLocationPickerDialog
import com.example.games.deadofwinter.ui.components.DowLogDialog
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtain
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowSpendFoodDialog
import com.example.games.deadofwinter.ui.components.DowStatsDialog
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
    var showMore by remember { mutableStateOf(false) }
    var showRoster by remember { mutableStateOf(false) }

    val compactLayout = LocalConfiguration.current.screenWidthDp < 480
    val state = uiState.gameState
    if (state == null) {
        DowRecoveryOverlay(
            uiState = uiState,
            strings = strings,
            onResume = { viewModel.resumeSavedLocalMatch() },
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
    val canResolveColony = when (state.modeEnum()) {
        com.example.games.chinatown.model.GameMode.PASS_AND_PLAY -> true
        com.example.games.chinatown.model.GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
        com.example.games.chinatown.model.GameMode.ONLINE -> onlineUid != null && uiState.activeOnlineHostUid == onlineUid
    }
    val canKickPlayers = canResolveColony
    val pendingSearch = state.pendingSearch
    val pendingExile = state.pendingExile
    val activeCrossroads = state.activeCrossroads?.let { DowContent.crossroadsById(it.cardId) }

    BackHandler(enabled = !state.isOver()) { showExit = true }
    BackHandler(enabled = state.isOver()) { onExitToHub() }

    Box(
        modifier = Modifier.fillMaxSize().background(DowTokens.Table),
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
            modifier = Modifier.fillMaxSize().padding(top = if (compactLayout) 84.dp else 50.dp, bottom = if (LocalConfiguration.current.screenWidthDp < 760) 118.dp else 64.dp),
        )

        DowGameHud(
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
            onOpenRoster = { showRoster = true },
            onOpenCrisis = { showCrisis = true },
            onExit = { showExit = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        DowCommandDeck(
            state = state,
            strings = strings,
            selectedSurvivorId = uiState.selectedSurvivorId,
            selectedDieIndex = uiState.selectedDieIndex,
            isMyTurn = isMyTurn,
            canResolveColony = canResolveColony,
            onSelectSurvivor = viewModel::selectSurvivor,
            onSelectDie = viewModel::selectDie,
            onMove = { showMove = true },
            onSearch = { showSearchNoise = true },
            onAttack = { showAttack = true },
            onBarricade = viewModel::barricade,
            onAbility = viewModel::useAbility,
            onOpenHand = { showHand = true },
            onMore = { showMore = true },
            onEndTurn = viewModel::endTurn,
            onResolveColony = viewModel::resolveColonyPhase,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        if (!isMyTurn && state.phaseEnum() == DowPhase.PLAYER_TURNS && active != null && !active.isBot) {
            Text(
                text = strings.t("Waiting for ${active.name}…", "در انتظار ${active.name}…"),
                color = DowTokens.Bone,
                fontSize = 9.sp,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 70.dp)
                    .background(DowTokens.Table.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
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
                    .padding(end = 10.dp, bottom = 92.dp)
                    .background(DowTokens.Table.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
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
                onPlayItem = { itemId, targetSurvivorId, locationId -> viewModel.playItem(itemId, targetSurvivorId, locationId) },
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
        if (showMore) {
            DowMoreActionsDialog(
                state = state,
                strings = strings,
                activeSurvivorId = uiState.selectedSurvivorId,
                onDismiss = { showMore = false },
                onCleanWaste = {
                    showMore = false
                    viewModel.cleanWaste()
                },
                onAttract = {
                    showMore = false
                    showAttract = true
                },
                onVote = {
                    showMore = false
                    showVote = true
                },
                onBuild = {
                    showMore = false
                    viewModel.buildImprovement()
                },
                onContain = {
                    showMore = false
                    viewModel.containRaxxon()
                },
                onSpendFood = {
                    showMore = false
                    showSpendFood = true
                },
                onHand = {
                    showMore = false
                    showHand = true
                },
                onCrisis = {
                    showMore = false
                    showCrisis = true
                },
                onStats = {
                    showMore = false
                    showStats = true
                },
                onLog = {
                    showMore = false
                    showLog = true
                },
                onRoster = {
                    showMore = false
                    showRoster = true
                },
            )
        }
        if (showRoster) {
            DowRosterDialog(
                state = state,
                strings = strings,
                viewingPlayerId = uiState.viewingPlayerId,
                canKickPlayers = canKickPlayers,
                onDismiss = { showRoster = false },
                onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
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
                    .padding(bottom = 70.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(DowTokens.Oxblood.copy(alpha = 0.92f))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Outlined.Wifi, null, tint = DowTokens.Bone, modifier = Modifier.size(14.dp))
                Text(strings.t("Connection lost", "اتصال قطع شد"), color = DowTokens.Bone, fontSize = 9.sp)
                TextButton(onClick = onReconnectNearby) {
                    Text(strings.t("Reconnect", "اتصال دوباره"), color = DowTokens.Hazard, fontSize = 9.sp)
                }
            }
        }

        if (showSearchNoise) {
            AlertDialog(
                onDismissRequest = { showSearchNoise = false },
                containerColor = DowTokens.Parchment,
                title = { Text(strings.search, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            strings.t(
                                "Draw the top card, or make noise to draw more and keep the best one. Noise becomes zombies in the colony phase.",
                                "کارت رویی را بکشید، یا با ایجاد سر و صدا کارت بیشتری بکشید و بهترین را نگه دارید. سر و صدا در مرحله کلنی زامبی می‌شود.",
                            ),
                            color = DowTokens.Ink.copy(alpha = 0.75f),
                            fontSize = 9.sp,
                        )
                        listOf(
                            0 to strings.t("Quiet search · 1 card", "جست‌وجوی آرام · ۱ کارت"),
                            1 to strings.t("Make noise · 2 cards, +1 noise", "سر و صدا · ۲ کارت، +۱ سر و صدا"),
                            2 to strings.t("Loud search · 3 cards, +2 noise", "جست‌وجوی بلند · ۳ کارت، +۲ سر و صدا"),
                        ).forEach { (noise, label) ->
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
    }
}

@Composable
private fun DowMoreActionsDialog(
    state: DowGameState,
    strings: DowStrings,
    activeSurvivorId: String?,
    onDismiss: () -> Unit,
    onCleanWaste: () -> Unit,
    onAttract: () -> Unit,
    onVote: () -> Unit,
    onBuild: () -> Unit,
    onContain: () -> Unit,
    onSpendFood: () -> Unit,
    onHand: () -> Unit,
    onCrisis: () -> Unit,
    onStats: () -> Unit,
    onLog: () -> Unit,
    onRoster: () -> Unit,
) {
    val active = state.activePlayer()
    val survivor = active?.survivorById(activeSurvivorId) ?: active?.livingSurvivors()?.firstOrNull()
    val atColony = survivor?.locationId == DowBoard.COLONY_ID
    val atRaxxon = survivor?.locationId == DowBoard.RAXXON
    val canBuild = atColony && state.settings.hasModule(com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS) &&
        state.colony.improvements.any { !it.completed } && active?.unusedDice?.any { it >= 3 } == true
    val canContain = atRaxxon && state.raxxon != null && state.raxxon!!.placedDice.size < 2 &&
        active?.unusedDice?.any { it in state.raxxon!!.containmentCode } == true
    val canClean = atColony && active?.unusedDice?.isNotEmpty() == true
    val canVote = !state.isCoop() && !state.settings.isPrisonersDilemma() && active?.votedThisTurn == false

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.t("More actions", "اقدامات بیشتر"), color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MoreRow(strings.cleanWaste, canClean, onCleanWaste)
                MoreRow(strings.attract, true, onAttract)
                MoreRow(strings.voteToExile, canVote, onVote)
                MoreRow(strings.buildImprovement, canBuild, onBuild)
                MoreRow(strings.containRaxxon, canContain, onContain)
                MoreRow(strings.spendFood, state.colony.food > 0, onSpendFood)
                MoreRow(strings.hand, true, onHand)
                MoreRow(strings.crisis, true, onCrisis)
                MoreRow(strings.stats, true, onStats)
                MoreRow(strings.log, true, onLog)
                MoreRow(strings.survivors, true, onRoster)
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close, color = DowTokens.Ink) } },
    )
}

@Composable
private fun MoreRow(label: String, enabled: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(5.dp))
            .background(if (enabled) DowTokens.ParchmentDark.copy(alpha = 0.35f) else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = if (enabled) DowTokens.Ink else DowTokens.Ink.copy(alpha = 0.3f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun DowRosterDialog(
    state: DowGameState,
    strings: DowStrings,
    viewingPlayerId: String,
    canKickPlayers: Boolean,
    onDismiss: () -> Unit,
    onKickPlayer: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DowTokens.Parchment,
        title = { Text(strings.survivors, color = DowTokens.Ink, fontWeight = FontWeight.Black) },
        text = {
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                state.players.forEach { player ->
                    val active = state.activePlayer()?.id == player.id
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (active) DowTokens.Oxblood.copy(alpha = 0.10f) else DowTokens.ParchmentDark.copy(alpha = 0.28f))
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape)) {
                            PixelAvatarImage(player.avatarId, Modifier.size(32.dp).clip(CircleShape))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(player.name, color = DowTokens.Ink, fontWeight = FontWeight.Black, fontSize = 10.sp)
                            Text(
                                buildString {
                                    append(strings.digit(player.livingSurvivors().size))
                                    append(" ")
                                    append(strings.survivors)
                                    if (player.isBot) append(" · " + strings.t("BOT", "ربات"))
                                    if (player.isExiled) append(" · " + strings.exile)
                                },
                                color = DowTokens.Ink.copy(alpha = 0.55f),
                                fontSize = 8.sp,
                            )
                        }
                        if (canKickPlayers && !player.isBot && player.disconnectedAtEpochMs != null) {
                            TextButton(onClick = { onKickPlayer(player.id) }) {
                                Text(strings.t("Bot", "ربات"), color = DowTokens.Oxblood, fontSize = 8.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(strings.close, color = DowTokens.Ink) } },
    )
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
        modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(DowTokens.Table, Color.Black))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .width(360.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(DowTokens.Parchment)
                .border(2.dp, DowTokens.Ink, RoundedCornerShape(8.dp))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Text(strings.title, color = DowTokens.Oxblood, fontWeight = FontWeight.Black, fontSize = 22.sp)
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
    AlertDialog(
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
                TextButton(onClick = onRules, modifier = Modifier.fillMaxWidth()) { Text(strings.rules, color = DowTokens.Ink, fontSize = 10.sp) }
                TextButton(onClick = onStories, modifier = Modifier.fillMaxWidth()) { Text(strings.storyArchive, color = DowTokens.Ink, fontSize = 10.sp) }
                TextButton(onClick = onSpendFood, modifier = Modifier.fillMaxWidth()) { Text(strings.spendFood, color = DowTokens.Ink, fontSize = 10.sp) }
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
