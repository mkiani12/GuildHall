package com.example.games.deadofwinter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.BoardHaptics
import com.example.core.audio.rememberBoardHaptics
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.profile.PixelAvatarImage
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowModules
import com.example.games.deadofwinter.engine.DowBiteChoice
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLogEntry
import com.example.games.deadofwinter.model.DowPendingBite
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowMotionProvider
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowAttackPickerDialog
import com.example.games.deadofwinter.ui.components.DowBoardCanvas
import com.example.games.deadofwinter.ui.components.DowColonyReportDialog
import com.example.games.deadofwinter.ui.components.DowCommandDeck
import com.example.games.deadofwinter.ui.components.DowCrisisDialog
import com.example.games.deadofwinter.ui.components.DowCrossroadsDialog
import com.example.games.deadofwinter.ui.components.DowDie
import com.example.games.deadofwinter.ui.components.DowDieFaceGlyph
import com.example.games.deadofwinter.ui.components.DowExileVoteDialog
import com.example.games.deadofwinter.ui.components.DowExitConfirmDialog
import com.example.games.deadofwinter.ui.components.DowGameHud
import com.example.games.deadofwinter.ui.components.DowGlyph
import com.example.games.deadofwinter.ui.components.DowGlyphIcon
import com.example.games.deadofwinter.ui.components.DowHandDialog
import com.example.games.deadofwinter.ui.components.dowCarePeople
import com.example.games.deadofwinter.ui.components.DowLocationPickerDialog
import com.example.games.deadofwinter.ui.components.DowLogDialog
import com.example.games.deadofwinter.ui.components.DowPaper
import com.example.games.deadofwinter.ui.components.DowPolyhedralDie
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtain
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowSpendFoodDialog
import com.example.games.deadofwinter.ui.components.DowStatsDialog
import com.example.games.deadofwinter.ui.components.DowSurvivorMini
import com.example.games.deadofwinter.ui.components.DowVictoryOverlay
import com.example.games.deadofwinter.ui.components.DowVoteTargetPickerDialog
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.dowStagger
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlin.math.ceil

/**
 * Match workspace. The host owns the chrome budget, the safe-inset stack and the transient
 * feedback layer; the board owns the stage, cards, colony and camera; the card dialogs are the
 * cards owner's surfaces.
 *
 * Layout law (bible §2.9): HUD at top, board in the middle, deck at the bottom, in a Column with
 * `safeDrawing`. No guessed padding, no landscape lock, no scaled root.
 */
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
    GameImmersiveFullscreenEffect()
    val haptics = rememberBoardHaptics()

    var reduceMotion by rememberSaveable { mutableStateOf(false) }
    var quickResolve by rememberSaveable { mutableStateOf(false) }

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
        GameMode.PASS_AND_PLAY -> active != null &&
            uiState.viewingPlayerId == active.id &&
            !active.isBot &&
            uiState.privacyCurtainForPlayerId == null

        GameMode.NEARBY_LOCAL -> active != null && uiState.localPlayerId == active.id && !active.isBot
        GameMode.ONLINE -> active != null && onlineUid != null && active.id == onlineUid
    }
    val canResolveColony = when (state.modeEnum()) {
        GameMode.PASS_AND_PLAY -> true
        GameMode.NEARBY_LOCAL -> nearbyState.role == NearbyRole.HOST
        GameMode.ONLINE -> onlineUid != null && uiState.activeOnlineHostUid == onlineUid
    }
    val canKickPlayers = canResolveColony
    val pendingSearch = state.pendingSearch
    val pendingExile = state.pendingExile
    val activeCrossroads = state.activeCrossroads?.let { DowContent.crossroadsById(it.cardId) }

    BackHandler(enabled = !state.isOver()) { showExit = true }
    BackHandler(enabled = state.isOver()) { onExitToHub() }

    // Keep the deck's selection on one of the active player's own survivors when the turn passes.
    LaunchedEffect(state.activePlayer()?.id, uiState.selectedSurvivorId, state.revision) {
        val turnPlayer = state.activePlayer() ?: return@LaunchedEffect
        val current = uiState.selectedSurvivorId
        val selected = current?.let { turnPlayer.survivorById(it) }
        if (current == null || selected == null || selected.isDead) {
            turnPlayer.livingSurvivors().firstOrNull()?.let { viewModel.selectSurvivor(it.instanceId) }
        }
    }

    var nightDoneKey by rememberSaveable { mutableStateOf("") }
    var nightVisible by remember { mutableStateOf(false) }
    val nightKey = "${state.sessionId}:${state.round}"
    LaunchedEffect(state.phaseEnum(), state.round, uiState.colonyReport) {
        if (uiState.colonyReport != null) {
            nightVisible = false
        } else if (state.phaseEnum() == DowPhase.COLONY_PHASE && nightDoneKey != nightKey) {
            nightVisible = true
        }
    }

    DowMotionProvider(reducedMotion = reduceMotion) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DowTokens.Table),
        ) {
            Column(Modifier.fillMaxSize()) {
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
                    modifier = Modifier.fillMaxWidth(),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                ) {
                    DowBoardCanvas(
                        state = state,
                        strings = strings,
                        selectedSurvivorId = uiState.selectedSurvivorId,
                        selectedLocationId = uiState.selectedLocationId,
                        onLocationTap = { locationId ->
                            // The sheet acts on the active player's selected survivor; selecting a
                            // survivor who is already at the tapped location would break travel.
                            viewModel.selectLocation(locationId)
                            val activeSurvivors = state.activePlayer()
                                ?.livingSurvivors()
                                ?.map { it.instanceId }
                                ?.toSet()
                                .orEmpty()
                            val current = uiState.selectedSurvivorId
                            if (current == null || current !in activeSurvivors) {
                                state.activePlayer()?.livingSurvivors()?.firstOrNull()?.let {
                                    viewModel.selectSurvivor(it.instanceId)
                                }
                            }
                        },
                        onSurvivorTap = { survivorId ->
                            viewModel.selectSurvivor(survivorId)
                            val location = state.allSurvivors()
                                .firstOrNull { it.second.instanceId == survivorId }
                                ?.second
                                ?.locationId
                            viewModel.selectLocation(location)
                        },
                        modifier = Modifier.fillMaxSize(),
                        isMyTurn = isMyTurn,
                        onTravel = viewModel::moveSelected,
                        onSearch = { noise -> viewModel.search(noise) },
                        onAttack = { showAttack = true },
                        onBarricade = viewModel::barricade,
                        onAbility = { survivorId -> viewModel.useAbility(survivorId) },
                        onOpenCrisis = { showCrisis = true },
                    )
            // Transient feedback layer, inside the safe area so nothing hides under a bar.
            Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                DowEventTicker(
                    entry = state.log.lastOrNull {
                        it.privateToPlayerId == null || it.privateToPlayerId == uiState.viewingPlayerId
                    },
                    strings = strings,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 6.dp, start = 8.dp, end = 8.dp),
                )

                if (uiState.bannerMessage != null) {
                    DowBannerToast(
                        message = uiState.bannerMessage,
                        strings = strings,
                        onDismiss = viewModel::dismissBanner,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp, start = 8.dp, end = 8.dp),
                    )
                }

                if (!isMyTurn && state.phaseEnum() == DowPhase.PLAYER_TURNS && active != null && !active.isBot) {
                    DowStatusChip(
                        text = strings.t("Waiting for ${active.name}…", "در انتظار ${active.name}…"),
                        strings = strings,
                        accent = DowTokens.Frost,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 8.dp),
                    )
                }
                if (uiState.isBotThinking || active?.isBot == true) {
                    DowStatusChip(
                        text = strings.t("The winter bot is thinking…", "ربات زمستان در حال فکر کردن است…"),
                        strings = strings,
                        accent = DowTokens.Hazard,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 8.dp, bottom = 52.dp),
                    )
                }

                DowExposureOverlay(
                    rolls = uiState.lastRolls,
                    revision = state.revision,
                    state = state,
                    strings = strings,
                    haptics = haptics,
                )

                if (state.modeEnum() == GameMode.NEARBY_LOCAL &&
                    nearbyState.role == NearbyRole.GUEST &&
                    nearbyState.connectedEndpoints.isEmpty()
                ) {
                    NearByLostStrip(
                        strings = strings,
                        onReconnect = onReconnectNearby,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 52.dp, start = 8.dp, end = 8.dp),
                    )
                }
            }

                }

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
                    onOpenRoster = { showRoster = true },
                    onEndTurn = viewModel::endTurn,
                    onResolveColony = viewModel::resolveColonyPhase,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (nightVisible && state.phaseEnum() == DowPhase.COLONY_PHASE) {
                DowNightSequence(
                    state = state,
                    strings = strings,
                    quickResolve = quickResolve,
                    onToggleQuickResolve = { quickResolve = !quickResolve },
                    onFinished = {
                        nightDoneKey = nightKey
                        nightVisible = false
                    },
                )
            }

            uiState.privacyCurtainForPlayerId?.let { playerId ->
                val player = state.playerById(playerId)
                DowPrivacyCurtain(
                    playerName = player?.name ?: strings.t("Next survivor", "بازمانده بعدی"),
                    strings = strings,
                    onReveal = viewModel::revealPrivacyCurtain,
                    playerIndex = state.players.indexOfFirst { it.id == playerId } + 1,
                    playerCount = state.players.size,
                    round = state.round,
                )
            }

            // A pending bite pauses the engine until the bitten player answers. Normal play
            // auto-resolves chains, but a decoded/future state must never soft-lock.
            val pendingBite = state.pendingBite
            if (pendingBite != null && uiState.privacyCurtainForPlayerId == null) {
                val waiting = pendingBite.waitingForPlayerId ?: pendingBite.targetPlayerId
                if (waiting == uiState.viewingPlayerId && state.playerById(waiting)?.isBot != true) {
                    DowBiteChoiceSheet(
                        state = state,
                        pending = pendingBite,
                        strings = strings,
                        onKill = { viewModel.chooseBiteSpread(DowBiteChoice.KILL) },
                        onRoll = { viewModel.chooseBiteSpread(DowBiteChoice.ROLL) },
                    )
                }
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

            if (activeCrossroads != null &&
                state.activeCrossroads?.playerId == uiState.viewingPlayerId &&
                active?.isBot != true
            ) {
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
                DowMoreActionsSheet(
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
                    onBarricade = {
                        showMore = false
                        viewModel.barricade()
                    },
                    onAbility = {
                        showMore = false
                        (uiState.selectedSurvivorId ?: state.activePlayer()?.livingSurvivors()?.firstOrNull()?.instanceId)
                            ?.let(viewModel::useAbility)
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
                DowRosterSheet(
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
                DowLogDialog(
                    state = state,
                    strings = strings,
                    viewingPlayerId = uiState.viewingPlayerId,
                    onDismiss = { showLog = false },
                )
            }
            if (showArchive) {
                DowArchiveDialog(strings = strings, initialTab = archiveTab, onDismiss = { showArchive = false })
            }
            if (showSettings) {
                DowInMatchSettingsSheet(
                    strings = strings,
                    soundEnabled = soundEnabled,
                    reduceMotion = reduceMotion,
                    onToggleSound = onToggleSound,
                    onToggleReduceMotion = { reduceMotion = !reduceMotion },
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
                    isPassAndPlay = state.modeEnum() == GameMode.PASS_AND_PLAY,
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

            if (showSearchNoise) {
                DowSearchNoiseSheet(
                    strings = strings,
                    onDismiss = { showSearchNoise = false },
                    onPick = { noise ->
                        showSearchNoise = false
                        viewModel.search(noise)
                    },
                )
            }

            if (state.isOver()) {
                DowVictoryOverlay(
                    state = state,
                    strings = strings,
                    onRematch = {
                        if (state.modeEnum() == GameMode.PASS_AND_PLAY) {
                            viewModel.restartLocalMatch()
                        } else {
                            onExitToHub()
                        }
                    },
                    onExit = onExitToHub,
                )
            }
        }
    }
}

// ===========================================================================
// Feedback layer
// ===========================================================================

@Composable
private fun DowBannerToast(
    message: String,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LaunchedEffect(message) {
        delay(DowMotion.ToastHold.toLong())
        onDismiss()
    }
    DowPaper(
        modifier = modifier
            .widthIn(max = 480.dp)
            .dowReveal(true)
            .clickable(onClick = onDismiss),
        stock = DowPaperStock.MANILA,
        elevation = 8.dp,
        handlingSeed = message.hashCode(),
        borderColor = DowTokens.Oxblood.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            DowGlyphIcon(DowGlyph.SEAL, Modifier.size(15.dp), color = DowTokens.Oxblood)
            Text(
                message,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DowEventTicker(
    entry: DowLogEntry?,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    var visibleId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(entry?.id) {
        val id = entry?.id ?: return@LaunchedEffect
        visibleId = id
        delay(4200)
        if (visibleId == id) visibleId = null
    }
    if (entry == null || visibleId != entry.id) return
    DowPaper(
        modifier = modifier
            .widthIn(max = 560.dp)
            .dowReveal(true),
        stock = DowPaperStock.MANILA,
        elevation = 5.dp,
        handlingSeed = entry.id.hashCode(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                strings.fieldRecord,
                color = DowTokens.Oxblood,
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
                maxLines = 1,
            )
            Text(
                entry.summary,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DowStatusChip(
    text: String,
    strings: DowStrings,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Table.copy(alpha = 0.88f))
            .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(Modifier.size(6.dp).background(accent, CircleShape))
        Text(
            text,
            color = DowTokens.Bone,
            style = DowType.bodySmall(strings.isPersian),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NearByLostStrip(
    strings: DowStrings,
    onReconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(DowTokens.Oxblood.copy(alpha = 0.94f))
            .padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(Icons.Outlined.Wifi, null, tint = DowTokens.Bone, modifier = Modifier.size(14.dp))
        Text(
            strings.t("Connection lost", "اتصال قطع شد"),
            color = DowTokens.Bone,
            style = DowType.bodySmall(strings.isPersian),
            fontSize = 11.sp,
        )
        Box(
            modifier = Modifier
                .height(48.dp)
                .clickable(onClick = onReconnect)
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                strings.t("Reconnect", "اتصال دوباره"),
                color = DowTokens.Hazard,
                style = DowType.label(strings.isPersian),
                fontSize = 11.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun DowExposureOverlay(
    rolls: List<com.example.games.deadofwinter.model.DowDiceRoll>,
    revision: Int,
    state: DowGameState,
    strings: DowStrings,
    haptics: BoardHaptics,
) {
    if (rolls.isEmpty()) return
    val signature = remember(rolls, revision) {
        val body = rolls.joinToString("|") { roll ->
            listOf(
                roll.label,
                roll.face.orEmpty(),
                roll.values.joinToString(","),
                roll.survivorId.orEmpty(),
            ).joinToString("#")
        }
        "$revision|$body"
    }
    var visible by remember(signature) { mutableStateOf(true) }
    LaunchedEffect(signature) {
        haptics.diceRoll()
        delay((DowMotion.DiceTumble + DowMotion.DiceHold + 1200).toLong())
        visible = false
    }
    if (!visible) return
    val survivor = rolls.firstOrNull { it.survivorId != null }?.survivorId?.let { id ->
        state.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
    }
    val survivorName = survivor?.let { sv ->
        val def = DowContent.survivorById(sv.cardId)
        when {
            def == null -> sv.cardId
            strings.isPersian -> def.nameFa.ifBlank { def.name }
            else -> def.name
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DowTokens.Table.copy(alpha = 0.55f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { visible = false })
            },
        contentAlignment = Alignment.Center,
    ) {
        DowPaper(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .padding(horizontal = 12.dp)
                .dowReveal(true),
            stock = DowPaperStock.INDEX,
            elevation = 12.dp,
            handlingSeed = signature.hashCode(),
            borderColor = DowTokens.Oxblood.copy(alpha = 0.5f),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.t("Exposure", "مواجهه"),
                        color = DowTokens.Oxblood,
                        style = DowType.objectName(strings.isPersian),
                        fontSize = 16.sp,
                        modifier = Modifier.weight(1f),
                    )
                    if (survivorName != null) {
                        Text(
                            survivorName,
                            color = DowTokens.Ink,
                            style = DowType.bodySmall(strings.isPersian),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    rolls.forEachIndexed { index, roll ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.dowStagger(index, stepMs = 40),
                        ) {
                            if (roll.face != null) {
                                DowPolyhedralDie(
                                    rank = roll.rank ?: 1,
                                    sides = if (roll.sides > 0) roll.sides else 12,
                                    glyph = exposureGlyph(roll.face),
                                    rimColor = DowTokens.ExposureRose,
                                )
                            } else {
                                DowDie(
                                    value = roll.values.firstOrNull() ?: 0,
                                    enabled = false,
                                )
                            }
                            Text(
                                exposureFaceLabel(roll.face, strings),
                                color = DowTokens.Ink,
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
                val bitten = rolls.any { it.face.equals("BITTEN", ignoreCase = true) }
                val wounds = rolls.count { it.face.equals("WOUND", ignoreCase = true) }
                val frost = rolls.count { it.face.equals("FROSTBITE", ignoreCase = true) }
                val blanks = rolls.count { it.face.equals("BLANK", ignoreCase = true) }
                val actionValues = rolls.filter { it.face == null }.flatMap { it.values }
                val consequence = when {
                    bitten -> strings.bittenTheyDontComeBack
                    wounds + frost > 0 -> buildString {
                        if (wounds > 0) {
                            append(strings.wounds)
                            append(" ")
                            append(strings.digit(wounds))
                        }
                        if (frost > 0) {
                            if (isNotEmpty()) append(" · ")
                            append(strings.frostbite)
                            append(" ")
                            append(strings.digit(frost))
                        }
                    }
                    actionValues.isNotEmpty() -> strings.t(
                        "Action die: ${actionValues.joinToString(", ") { strings.digit(it) }}",
                        "تاس اقدام: ${actionValues.joinToString("، ") { strings.digit(it) }}",
                    )
                    blanks > 0 -> strings.t("No effect.", "بدون اثر.")
                    else -> strings.fieldRecord
                }
                Text(
                    consequence,
                    color = if (bitten) DowTokens.Crimson else DowTokens.Ink,
                    style = DowType.body(strings.isPersian),
                    fontSize = 11.sp,
                )
                val chain = rolls.filter { it.spreadDepth > 0 }.sortedBy { it.spreadDepth }
                if (chain.isNotEmpty()) {
                    Text(
                        strings.t("The chain", "زنجیره"),
                        color = DowTokens.Oxblood,
                        style = DowType.label(strings.isPersian),
                        fontSize = 9.sp,
                    )
                    chain.forEach { link ->
                        val target = link.targetSurvivorId?.let { id ->
                            state.allSurvivors().firstOrNull { it.second.instanceId == id }?.second
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                strings.digit(link.spreadDepth),
                                color = DowTokens.Oxblood,
                                style = DowType.instrument(strings.isPersian),
                                fontSize = 11.sp,
                            )
                            Text(
                                target?.let { dowSurvivorName(it, strings) } ?: strings.t("Next survivor", "بازمانده بعدی"),
                                color = DowTokens.Ink,
                                style = DowType.bodySmall(strings.isPersian),
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                exposureFaceLabel(link.face, strings),
                                color = if (link.face.equals("BLANK", ignoreCase = true)) DowTokens.MossInk else DowTokens.Crimson,
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                            )
                        }
                    }
                    Text(
                        if (chain.lastOrNull()?.face.equals("BLANK", ignoreCase = true)) {
                            strings.chainStops
                        } else {
                            strings.t("The chain continues…", "زنجیره ادامه دارد…")
                        },
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
                Text(
                    strings.fieldRecord + " · " + rolls.first().label,
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    strings.t("Tap to continue", "برای ادامه ضربه بزنید"),
                    color = DowTokens.InkMuted.copy(alpha = 0.75f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }
    }
}

private fun dowSurvivorName(survivor: DowSurvivorState, strings: DowStrings): String {
    val def = DowContent.survivorById(survivor.cardId)
    return when {
        def == null -> survivor.cardId
        strings.isPersian -> def.nameFa.ifBlank { def.name }
        else -> def.name
    }
}

private fun exposureGlyph(face: String?): DowDieFaceGlyph = when (face?.uppercase()) {
    "WOUND" -> DowDieFaceGlyph.WOUND
    "FROSTBITE" -> DowDieFaceGlyph.FROSTBITE
    "BITTEN" -> DowDieFaceGlyph.BITTEN
    else -> DowDieFaceGlyph.BLANK
}

private fun exposureFaceLabel(face: String?, strings: DowStrings): String = when (face?.uppercase()) {
    "WOUND" -> strings.t("Bleeding", "خون‌ریزی")
    "FROSTBITE" -> strings.frostbite
    "BITTEN" -> strings.bitten
    "BLANK" -> strings.t("Blank", "خالی")
    null -> strings.t("Action", "اقدام")
    else -> face
}

// ===========================================================================
// Colony phase: the six-beat night
// ===========================================================================

private data class NightBeat(val label: String, val value: String, val danger: Boolean = false)

private fun nightRequiredFood(state: DowGameState): Int {
    val occupants = state.survivorsAt(DowBoard.COLONY_ID).size + state.colony.inCareCount()
    var required = ceil(occupants / 2.0).toInt()
    state.colony.improvements.filter { it.completed }.forEach { improvement ->
        val def = DowModules.improvementById(improvement.improvementId)
        if (def?.effect == "FOOD_DISCOUNT") required = (required - def.value).coerceAtLeast(1)
    }
    return required
}

private fun nightCrisisScore(state: DowGameState): Int {
    val crisis = state.currentCrisis() ?: return 0
    var score = 0
    state.crisisContributions.forEach { contribution ->
        contribution.itemIds.forEach { id ->
            val item = DowContent.itemById(id)
            if (item != null && item.symbols.any { it in crisis.preventSymbols }) {
                score++
            } else {
                score--
            }
        }
    }
    return score
}

private fun nightBeats(state: DowGameState, strings: DowStrings): List<NightBeat> {
    val required = nightRequiredFood(state)
    val pantry = if (state.colony.food >= required) {
        strings.tinsIntoPot(required, state.colony.food - required)
    } else {
        strings.potIsEmpty + " " + strings.starvationCount(state.colony.starvation + 1)
    }
    val waste = state.colony.waste.size
    val heap = "${strings.digit(waste)} / ${strings.digit(10)}" +
        if (waste >= 10) " · " + strings.t("−1 morale", "−۱ روحیه") else ""
    val crisis = state.currentCrisis()
    val crisisLine = if (crisis == null) {
        strings.t("No active crisis.", "بحران فعالی نیست.")
    } else {
        val title = if (strings.isPersian) crisis.titleFa else crisis.titleEn
        "$title · " + strings.ratio(
            nightCrisisScore(state),
            state.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1),
        )
    }
    val fullDoors = (0 until 6).filter {
        state.colony.entranceZombies.getOrElse(it) { 0 } + state.colony.entranceBarricades.getOrElse(it) { 0 } >= 3
    }
    val doorLine = if (fullDoors.isNotEmpty()) {
        strings.doorIsFull(fullDoors.first())
    } else {
        val cursor = state.colonyZombieEntranceCursor.coerceIn(0, 5)
        val next = (0 until 6)
            .map { (cursor + it) % 6 }
            .firstOrNull {
                state.colony.entranceZombies.getOrElse(it) { 0 } + state.colony.entranceBarricades.getOrElse(it) { 0 } < 3
            } ?: cursor
        strings.t(
            "The next arrival reaches door ${strings.doorCode(next)}.",
            "ورودی بعدی به در ${strings.doorCode(next)} می‌رسد.",
        )
    }
    val objective = state.mainObjective()
    val goal = if (state.settings.isHardcore() || state.settings.isCoop()) objective.hardcoreGoal else objective.goal
    val evaluation = DowEngine.evaluateMainObjective(state)
    return listOf(
        NightBeat(strings.pantry, pantry, danger = state.colony.food < required),
        NightBeat(strings.heap, heap, danger = waste >= 10),
        NightBeat(strings.crisis, crisisLine, danger = crisis != null && nightCrisisScore(state) < 1),
        NightBeat(strings.doors, doorLine, danger = fullDoors.isNotEmpty()),
        NightBeat(
            strings.objective,
            (if (strings.isPersian) objective.titleFa else objective.titleEn) + " · " +
                strings.ratio(evaluation.progress, goal.target),
        ),
        NightBeat(strings.round, strings.roundsLeft(state.round, state.maxRounds)),
    )
}

@Composable
private fun DowNightSequence(
    state: DowGameState,
    strings: DowStrings,
    quickResolve: Boolean,
    onToggleQuickResolve: () -> Unit,
    onFinished: () -> Unit,
) {
    val beats = remember(state.round, state.colony, state.crisisContributions, state.currentCrisisId, strings.isPersian) {
        nightBeats(state, strings)
    }
    var beat by remember(state.round) { mutableIntStateOf(0) }
    LaunchedEffect(state.round, quickResolve) {
        for (index in beats.indices) {
            beat = index
            delay(if (quickResolve) 240L else 900L)
        }
        onFinished()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DowTokens.Table.copy(alpha = 0.82f))
            .pointerInput(Unit) {
                detectTapGestures(onTap = { onFinished() })
            },
        contentAlignment = Alignment.Center,
    ) {
        DowPaper(
            modifier = Modifier
                .widthIn(max = 460.dp)
                .padding(horizontal = 14.dp)
                .dowReveal(true),
            stock = DowPaperStock.FORM,
            elevation = 16.dp,
            handlingSeed = state.round * 31 + 1954,
            borderColor = DowTokens.Oxblood.copy(alpha = 0.55f),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    strings.t("Night falls", "شب فرا می‌رسد"),
                    color = DowTokens.Oxblood,
                    style = DowType.objectName(strings.isPersian),
                    fontSize = 18.sp,
                )
                Text(
                    strings.roundsLeft(state.round, state.maxRounds),
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                )
                beats.forEachIndexed { index, item ->
                    val active = index == beat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (active) DowTokens.Hazard.copy(alpha = 0.16f) else Color.Transparent,
                            )
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(
                            Modifier
                                .width(3.dp)
                                .height(if (active) 30.dp else 18.dp)
                                .background(
                                    if (active) DowTokens.Hazard else DowTokens.Ink.copy(alpha = 0.20f),
                                ),
                        )
                        Column(Modifier.weight(1f)) {
                            Text(
                                item.label,
                                color = DowTokens.InkMuted,
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                            Text(
                                item.value,
                                color = if (item.danger) DowTokens.Crimson else DowTokens.Ink,
                                style = DowType.body(strings.isPersian),
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    DowNightToggle(
                        label = strings.quickResolve,
                        strings = strings,
                        checked = quickResolve,
                        onClick = onToggleQuickResolve,
                    )
                    Spacer(Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(DowTokens.Bone)
                            .border(1.dp, DowTokens.Ink.copy(alpha = 0.55f), RoundedCornerShape(3.dp))
                            .clickable(onClick = onFinished)
                            .padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            strings.t("Skip", "رد کردن"),
                            color = DowTokens.Ink,
                            style = DowType.label(strings.isPersian),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                        )
                    }
                }
                Text(
                    strings.t("Tap anywhere to skip.", "برای رد کردن هر جا ضربه بزنید."),
                    color = DowTokens.InkMuted.copy(alpha = 0.7f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }
    }
}

@Composable
private fun DowNightToggle(
    label: String,
    strings: DowStrings,
    checked: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .height(48.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 20.dp)
                .clip(CircleShape)
                .background(if (checked) DowTokens.Moss else DowTokens.ParchmentWarm)
                .border(1.dp, DowTokens.Ink.copy(alpha = 0.45f), CircleShape),
        ) {
            Box(
                Modifier
                    .padding(2.dp)
                    .size(16.dp)
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(DowTokens.Bone, CircleShape)
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.35f), CircleShape),
            )
        }
        Text(
            label,
            color = DowTokens.Ink,
            style = DowType.bodySmall(strings.isPersian),
            fontSize = 11.sp,
            maxLines = 1,
        )
    }
}


// ===========================================================================
// Sheets
// ===========================================================================

@Composable
private fun DowPaperSheet(
    title: String,
    strings: DowStrings,
    stock: DowPaperStock = DowPaperStock.FORM,
    onDismiss: () -> Unit,
    dismissible: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DowTokens.Table.copy(alpha = 0.8f))
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    },
            )
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val panelWidth = if (maxWidth > 700.dp) 560.dp else maxWidth
                DowPaper(
                    modifier = Modifier
                        .width(panelWidth)
                        .fillMaxHeight(0.92f)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {})
                        },
                    stock = stock,
                    elevation = 14.dp,
                    handlingSeed = title.hashCode(),
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                title,
                                color = DowTokens.Ink,
                                style = DowType.objectName(strings.isPersian),
                                fontSize = 17.sp,
                                modifier = Modifier.weight(1f),
                            )
                            if (dismissible) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clickable(onClick = onDismiss),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("✕", color = DowTokens.Ink, fontSize = 18.sp, fontWeight = FontWeight.Black)
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().height(1.dp).background(DowTokens.Ink.copy(alpha = 0.18f)))
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            content = content,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DowMoreActionsSheet(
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
    onBarricade: () -> Unit,
    onAbility: () -> Unit,
    onCrisis: () -> Unit,
    onStats: () -> Unit,
    onLog: () -> Unit,
    onRoster: () -> Unit,
) {
    val active = state.activePlayer()
    val survivor = active?.survivorById(activeSurvivorId) ?: active?.livingSurvivors()?.firstOrNull()
    val atColony = survivor?.locationId == DowBoard.COLONY_ID
    val atRaxxon = survivor?.locationId == DowBoard.RAXXON
    val canBuild = atColony &&
        state.settings.hasModule(com.example.games.deadofwinter.model.DowModule.IMPROVEMENTS) &&
        state.colony.improvements.any { !it.completed } &&
        active?.unusedDice?.any { it >= 3 } == true
    val canContain = atRaxxon &&
        state.raxxon != null &&
        state.raxxon!!.placedDice.size < 2 &&
        active?.unusedDice?.any { it in state.raxxon!!.containmentCode } == true
    val cleanCount = if (active?.survivors?.any { !it.isDead && it.cardId == "brandon_kane" } == true) 5 else 3
    val canClean = atColony && active?.unusedDice?.isNotEmpty() == true && state.colony.waste.isNotEmpty()
    val canVote = !state.isCoop() && !state.settings.isPrisonersDilemma() && active?.votedThisTurn == false
    val abilityDef = survivor?.let { DowContent.survivorById(it.cardId) }
    val canAbility = abilityDef != null &&
        !abilityDef.passive &&
        abilityDef.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.NONE &&
        abilityDef.abilityKind != com.example.games.deadofwinter.model.DowAbilityKind.FLAVOR
    val barricadeLabel = if (atColony) {
        strings.barricadeDoorLabel(DowEngine.nextBarricadeDoor(state))
    } else {
        strings.barricade
    }

    DowPaperSheet(
        title = strings.t("More actions", "اقدامات بیشتر"),
        strings = strings,
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
    ) {
        // At large text the deck shows Move/Search/Attack/More; Block, Ability and Item live
        // here as 48dp list rows so no primary action disappears behind a clipped button.
        DowSheetActionRow(
            strings = strings,
            label = barricadeLabel,
            enabled = active?.unusedDice?.isNotEmpty() == true,
            detail = strings.t("Needs an action die", "نیاز به یک تاس اقدام"),
            onClick = onBarricade,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.ability,
            enabled = canAbility,
            detail = if (canAbility) null else strings.t("No active ability", "توانایی فعالی ندارد"),
            onClick = onAbility,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.cleanWaste,
            enabled = canClean,
            detail = if (canClean) {
                strings.t("Remove up to $cleanCount cards", "حذف تا ${strings.digit(cleanCount)} کارت")
            } else {
                strings.t("At the colony, with a die", "در کلنی، با یک تاس")
            },
            onClick = onCleanWaste,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.attract,
            enabled = true,
            detail = strings.t("Pull a zombie to a location", "کشیدن یک زامبی به یک مکان"),
            onClick = onAttract,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.voteToExile,
            enabled = canVote,
            detail = if (canVote) null else strings.t("Once per turn, not in co-op", "یک بار در هر نوبت، نه در همکاری"),
            onClick = onVote,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.buildImprovement,
            enabled = canBuild,
            detail = strings.t("At the colony, needs a die 3+", "در کلنی، نیاز به تاس ۳+"),
            onClick = onBuild,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.containRaxxon,
            enabled = canContain,
            detail = strings.t("At Raxxon, with a matching die", "در راکسون، با تاس مطابق"),
            onClick = onContain,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.spendFood,
            enabled = state.colony.food > 0,
            detail = if (state.colony.food > 0) null else strings.t("The pantry is empty", "انبار خالی است"),
            onClick = onSpendFood,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.t("Item", "کالا"),
            enabled = active?.hand?.isNotEmpty() == true,
            detail = strings.playItem,
            onClick = onHand,
        )
        DowSheetActionRow(strings, strings.crisis, true, null, onCrisis)
        DowSheetActionRow(strings, strings.stats, true, null, onStats)
        DowSheetActionRow(strings, strings.log, true, null, onLog)
        DowSheetActionRow(strings, strings.survivors, true, null, onRoster)
    }
}

@Composable
private fun DowSheetActionRow(
    strings: DowStrings,
    label: String,
    enabled: Boolean,
    detail: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (enabled) DowTokens.ParchmentWarm.copy(alpha = 0.30f) else Color.Transparent,
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = if (enabled) DowTokens.Ink else DowTokens.InkMuted.copy(alpha = 0.6f),
                style = DowType.body(strings.isPersian),
                fontSize = 11.sp,
                fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (detail != null) {
                Text(
                    detail,
                    color = DowTokens.InkMuted.copy(alpha = if (enabled) 0.8f else 0.55f),
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (!enabled) {
            Text("—", color = DowTokens.InkMuted.copy(alpha = 0.5f), fontSize = 12.sp)
        }
    }
}

@Composable
private fun DowBiteChoiceSheet(
    state: DowGameState,
    pending: DowPendingBite,
    strings: DowStrings,
    onKill: () -> Unit,
    onRoll: () -> Unit,
) {
    val target = state.playerById(pending.targetPlayerId)?.survivorById(pending.targetSurvivorId)
    val targetName = target?.let { dowSurvivorName(it, strings) }
        ?: strings.t("The bitten survivor", "بازمانده گازگرفته")
    DowPaperSheet(
        title = strings.t("The bite spreads", "گاز گسترش می‌یابد"),
        strings = strings,
        stock = DowPaperStock.FORM,
        onDismiss = {},
        dismissible = false,
    ) {
        Text(
            strings.t(
                "$targetName is bitten. The chain can stop here, or the die decides.",
                "$targetName گاز گرفته شده است. زنجیره می‌تواند اینجا بایستد، یا تاس تصمیم بگیرد.",
            ),
            color = DowTokens.Ink,
            style = DowType.bodySmall(strings.isPersian),
            fontSize = 12.sp,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.t("Kill without rolling", "بدون تاس کشتن"),
            enabled = true,
            detail = strings.t("The chain stops. No die is rolled.", "زنجیره می‌ایستد. تاسی ریخته نمی‌شود."),
            onClick = onKill,
        )
        DowSheetActionRow(
            strings = strings,
            label = strings.t("Roll the exposure die", "تاس مواجهه بریز"),
            enabled = true,
            detail = strings.t(
                "A blank stops the chain; any other face kills and spreads.",
                "خالی زنجیره را متوقف می‌کند؛ هر چهره دیگر می‌کشد و گسترش می‌یابد.",
            ),
            onClick = onRoll,
        )
    }
}

@Composable
private fun DowRosterSheet(
    state: DowGameState,
    strings: DowStrings,
    viewingPlayerId: String,
    canKickPlayers: Boolean,
    onDismiss: () -> Unit,
    onKickPlayer: (String) -> Unit,
) {
    DowPaperSheet(
        title = strings.survivors,
        strings = strings,
        stock = DowPaperStock.INDEX,
        onDismiss = onDismiss,
    ) {
        state.players.forEach { player ->
            PlayerRosterBlock(
                player = player,
                isActive = state.activePlayer()?.id == player.id,
                isViewing = viewingPlayerId == player.id,
                strings = strings,
                canKick = canKickPlayers && !player.isBot && player.disconnectedAtEpochMs != null,
                onKick = { onKickPlayer(player.id) },
            )
        }
        val carePeople = remember(state.colony.helplessPeople, state.colony.helpless, strings.isPersian) {
            dowCarePeople(state, strings)
        }
        if (carePeople.isNotEmpty()) {
            DowSheetHeading(strings.inOurCare, strings)
            carePeople.forEach { person ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    DowGlyphIcon(DowGlyph.BUST, Modifier.size(14.dp), color = DowTokens.Frost)
                    Text(
                        person.name,
                        color = DowTokens.Ink,
                        style = DowType.body(strings.isPersian),
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        strings.t(
                            "In our care · round ${strings.number(person.arrivedRound)}",
                            "زیر پرستار ما · دور ${strings.number(person.arrivedRound)}",
                        ),
                        color = DowTokens.InkMuted,
                        style = DowType.label(strings.isPersian),
                        fontSize = 9.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerRosterBlock(
    player: DowPlayerState,
    isActive: Boolean,
    isViewing: Boolean,
    strings: DowStrings,
    canKick: Boolean,
    onKick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(3.dp))
            .background(
                if (isActive) DowTokens.Oxblood.copy(alpha = 0.08f)
                else if (isViewing) DowTokens.ParchmentWarm.copy(alpha = 0.24f)
                else Color.Transparent,
            )
            .padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (isActive) {
                Canvas(Modifier.size(width = 8.dp, height = 22.dp)) {
                    drawLine(
                        DowTokens.Ink.copy(alpha = 0.75f),
                        Offset(size.width * 0.3f, 0f),
                        Offset(size.width * 0.3f, size.height),
                        1.4f,
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        DowTokens.Ink.copy(alpha = 0.75f),
                        Offset(size.width * 0.3f, size.height),
                        Offset(size.width * 0.9f, size.height * 0.7f),
                        1.4f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(DowTokens.Brass, 2f, Offset(size.width * 0.3f, 1f))
                }
            }
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .border(2.dp, DowTokens.playerColor(player.colorIndex), CircleShape),
            ) {
                PixelAvatarImage(player.avatarId, Modifier.size(32.dp).clip(CircleShape))
            }
            Column(Modifier.weight(1f)) {
                Text(
                    player.name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    buildString {
                        append(strings.digit(player.livingSurvivors().size))
                        append(" ")
                        append(strings.survivors)
                        if (player.isBot) append(" · ").append(strings.t("BOT", "ربات"))
                        if (player.isExiled) append(" · ").append(strings.exile)
                        if (isActive) append(" · ").append(strings.t("TURN", "نوبت"))
                    },
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
            if (canKick) {
                Box(
                    modifier = Modifier
                        .height(48.dp)
                        .clickable(onClick = onKick)
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        strings.t("Bot", "ربات"),
                        color = DowTokens.Oxblood,
                        style = DowType.label(strings.isPersian),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        val living = player.livingSurvivors()
        living.chunked(4).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { survivor ->
                    val def = DowContent.survivorById(survivor.cardId)
                    if (def != null) {
                        DowSurvivorMini(
                            def = def,
                            state = survivor,
                            playerColor = DowTokens.playerColor(player.colorIndex),
                            strings = strings,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        )
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        if (living.isEmpty()) {
            Text(
                strings.t("No survivors remain.", "هیچ بازمانده‌ای نمانده."),
                color = DowTokens.Oxblood,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun DowInMatchSettingsSheet(
    strings: DowStrings,
    soundEnabled: Boolean,
    reduceMotion: Boolean,
    onToggleSound: () -> Unit,
    onToggleReduceMotion: () -> Unit,
    onRules: () -> Unit,
    onStories: () -> Unit,
    onSpendFood: () -> Unit,
    onDismiss: () -> Unit,
) {
    DowPaperSheet(
        title = strings.settings,
        strings = strings,
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
    ) {
        DowToggleRow(strings.soundAndHaptics, soundEnabled, strings, onToggleSound)
        Text(
            strings.t(
                "Haptics follow the app setting.",
                "لرزش از تنظیمات برنامه پیروی می‌کند.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.bodySmall(strings.isPersian),
            fontSize = 9.sp,
        )
        DowToggleRow(strings.reduceMotion, reduceMotion, strings, onToggleReduceMotion)
        DowSheetActionRow(strings, strings.rules, true, null, onRules)
        DowSheetActionRow(strings, strings.storyArchive, true, null, onStories)
        DowSheetActionRow(strings, strings.spendFood, true, null, onSpendFood)
    }
}

@Composable
private fun DowToggleRow(
    label: String,
    checked: Boolean,
    strings: DowStrings,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            label,
            color = DowTokens.Ink,
            style = DowType.body(strings.isPersian),
            fontSize = 11.sp,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (checked) strings.t("On", "روشن") else strings.t("Off", "خاموش"),
            color = if (checked) DowTokens.MossInk else DowTokens.InkMuted,
            style = DowType.label(strings.isPersian),
            fontSize = 9.sp,
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(width = 34.dp, height = 20.dp)
                .clip(CircleShape)
                .background(if (checked) DowTokens.Moss else DowTokens.ParchmentWarm)
                .border(1.dp, DowTokens.Ink.copy(alpha = 0.45f), CircleShape),
        ) {
            Box(
                Modifier
                    .padding(2.dp)
                    .size(16.dp)
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .background(DowTokens.Bone, CircleShape)
                    .border(1.dp, DowTokens.Ink.copy(alpha = 0.35f), CircleShape),
            )
        }
    }
}

@Composable
private fun DowSheetHeading(text: String, strings: DowStrings) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 3.dp, height = 12.dp).background(DowTokens.Oxblood))
        Spacer(Modifier.width(5.dp))
        Text(
            if (strings.isPersian) text else text.uppercase(),
            color = DowTokens.Oxblood,
            style = DowType.label(strings.isPersian),
            fontSize = 9.sp,
        )
    }
}

@Composable
private fun DowSearchNoiseSheet(
    strings: DowStrings,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit,
) {
    DowPaperSheet(
        title = strings.search,
        strings = strings,
        stock = DowPaperStock.FORM,
        onDismiss = onDismiss,
    ) {
        Text(
            strings.t(
                "Draw the top card, or make noise to draw more and keep the best one. Noise becomes zombies in the colony phase.",
                "کارت رویی را بکشید، یا با ایجاد سر و صدا کارت بیشتری بکشید و بهترین را نگه دارید. سر و صدا در مرحله کلنی زامبی می‌شود.",
            ),
            color = DowTokens.InkMuted,
            style = DowType.body(strings.isPersian),
            fontSize = 11.sp,
        )
        DowSearchChoice(
            strings = strings,
            label = strings.t("Quiet search · 1 card", "جست‌وجوی آرام · ۱ کارت"),
            detail = strings.t("No noise", "بدون سر و صدا"),
            accent = DowTokens.MossInk,
            onClick = { onPick(0) },
        )
        DowSearchChoice(
            strings = strings,
            label = strings.t("Make noise · 2 cards", "سر و صدا · ۲ کارت"),
            detail = strings.t("+1 noise", "+۱ سر و صدا"),
            accent = DowTokens.Hazard,
            onClick = { onPick(1) },
        )
        DowSearchChoice(
            strings = strings,
            label = strings.t("Loud search · 3 cards", "جست‌وجوی بلند · ۳ کارت"),
            detail = strings.t("+2 noise", "+۲ سر و صدا"),
            accent = DowTokens.Oxblood,
            onClick = { onPick(2) },
        )
    }
}

@Composable
private fun DowSearchChoice(
    strings: DowStrings,
    label: String,
    detail: String,
    accent: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(DowTokens.Bone)
            .border(1.5.dp, accent.copy(alpha = 0.6f), RoundedCornerShape(3.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                color = DowTokens.Ink,
                style = DowType.body(strings.isPersian),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                detail,
                color = DowTokens.InkMuted,
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
            )
        }
        DowGlyphIcon(DowGlyph.EAR, Modifier.size(16.dp), color = accent)
    }
}

// ===========================================================================
// Recovery
// ===========================================================================

@Composable
private fun DowRecoveryOverlay(
    uiState: DowUiState,
    strings: DowStrings,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(DowTokens.Table, Color.Black))),
        contentAlignment = Alignment.Center,
    ) {
        DowPaper(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .padding(16.dp),
            stock = DowPaperStock.INDEX,
            elevation = 14.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Text(
                    strings.title,
                    color = DowTokens.Oxblood,
                    style = DowType.objectName(strings.isPersian),
                    fontSize = 20.sp,
                )
                Text(
                    strings.t(
                        "The table is recovering. Resume your saved story or begin again.",
                        "میز در حال بازیابی است. داستان ذخیره‌شده را ادامه دهید یا از نو شروع کنید.",
                    ),
                    color = DowTokens.InkMuted,
                    style = DowType.body(strings.isPersian),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center,
                )
                uiState.savedLocalMatch?.let { summary ->
                    Text(
                        if (strings.isPersian) summary.progressFa else summary.progressEn,
                        color = DowTokens.Ink,
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Button(
                    onClick = onResume,
                    enabled = uiState.savedLocalMatch != null,
                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Moss),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.resume, fontSize = 11.sp)
                }
                Button(
                    onClick = onRestart,
                    colors = ButtonDefaults.buttonColors(containerColor = DowTokens.Charcoal),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text(strings.t("New story", "داستان جدید"), fontSize = 11.sp)
                }
                TextButton(onClick = onExit, modifier = Modifier.height(48.dp)) {
                    Text(strings.exit, color = DowTokens.Ink.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
        }
    }
}
