package com.example.games.deadofwinter.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.theme.BurnishedGold
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.core.ui.TabletopAtmosphereBackground
import com.example.games.chinatown.model.GameMode
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBetrayalEngine
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowArchiveDialog
import com.example.games.deadofwinter.ui.components.DowArchiveTab
import com.example.games.deadofwinter.ui.components.DowBetrayerDockChip
import com.example.games.deadofwinter.ui.components.DowBetrayerSecretPanel
import com.example.games.deadofwinter.ui.components.DowBiteSpreadDialog
import com.example.games.deadofwinter.ui.components.DowColonyPhaseReportDialog
import com.example.games.deadofwinter.ui.components.DowCommandDeckPanel
import com.example.games.deadofwinter.ui.components.DowCrisisBoardOverlay
import com.example.games.deadofwinter.ui.components.DowCrossroadsDeckDrawer
import com.example.games.deadofwinter.ui.components.DowCrossroadsEventModal
import com.example.games.deadofwinter.ui.components.DowDeckTab
import com.example.games.deadofwinter.ui.components.DowExileVotingOverlay
import com.example.games.deadofwinter.ui.components.DowExposureRollStrip
import com.example.games.deadofwinter.ui.components.DowLocationInspectorDialog
import com.example.games.deadofwinter.ui.components.DowPanicOverlay
import com.example.games.deadofwinter.ui.components.DowPrivacyCurtainDialog
import com.example.games.deadofwinter.ui.components.DowSearchDialog
import com.example.games.deadofwinter.ui.components.DowStarvationPenaltyOverlay
import com.example.games.deadofwinter.ui.components.DowTabletopBoardAtlas
import com.example.games.deadofwinter.ui.components.DowTopTelemetryHud
import com.example.games.deadofwinter.ui.components.DowVictoryOverlay
import com.example.games.deadofwinter.viewmodel.DowSessionViewModel
import com.example.games.deadofwinter.viewmodel.DowUiState
import com.example.hub.RoomChatModalSheet

private enum class DowBoardViewMode { COLONY_HUB, OUTER_LOCATIONS }

/**
 * Redesigned Dead of Winter Match Workspace Screen:
 * - Adaptive layout (stacked on phones, side-by-side Board Atlas + Command Deck on tablets/foldables)
 * - Unified GuildHall Light/Dark chrome, top telemetry HUD, Online Room Chat, Rules Codex,
 *   and canonical [HostLeaveOrTerminateDialog] / [LeaveTableConfirmDialog].
 * - Physical Dead of Winter Colony Board, 6 Illustrated Outer Locations, Action Dice Tray,
 *   Survivor/Item/Crisis/Crossroads physical cards, and Pass-and-Play privacy handover.
 */
@Composable
fun DowMatchWorkspaceScreen(
    uiState: DowUiState,
    nearbyState: NearbyConnectionUiState,
    strings: DowStrings,
    viewModel: DowSessionViewModel,
    activeOnlineHostUid: String?,
    currentOnlineUid: String?,
    soundEnabled: Boolean,
    onToggleSound: () -> Unit,
    roomChatState: RoomChatUiState,
    onSendRoomChat: (String) -> Unit,
    onSetRoomChatOpen: (Boolean) -> Unit,
    onClearRoomChatError: () -> Unit,
    onExitToHub: () -> Unit,
    onTerminateMatchAsHost: () -> Unit,
) {
    GameImmersiveFullscreenEffect()
    val appStrings = LocalAppStrings.current
    val state = uiState.gameState

    var showLeaveConfirm by rememberSaveable { mutableStateOf(false) }
    var showArchive by rememberSaveable { mutableStateOf(false) }
    var showCrossroadsDrawer by rememberSaveable { mutableStateOf(false) }
    var showBetrayerPanel by rememberSaveable { mutableStateOf(false) }
    var manualCrisisOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualExileOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var manualPanicOverlayOpen by rememberSaveable { mutableStateOf(false) }
    var boardViewMode by rememberSaveable { mutableStateOf(DowBoardViewMode.COLONY_HUB) }
    var commandDeckTab by rememberSaveable { mutableStateOf(DowDeckTab.SURVIVORS) }
    var inspectedLocationId by rememberSaveable { mutableStateOf<String?>(null) }

    BackHandler(enabled = !showLeaveConfirm) {
        when {
            showBetrayerPanel -> showBetrayerPanel = false
            manualPanicOverlayOpen -> manualPanicOverlayOpen = false
            manualExileOverlayOpen -> manualExileOverlayOpen = false
            uiState.lastExileVerdict != null -> viewModel.dismissExileVerdict()
            uiState.moraleTargetedExilePrompt != null -> viewModel.dismissMoraleExilePrompt()
            manualCrisisOverlayOpen -> manualCrisisOverlayOpen = false
            uiState.crisisBoardOverlayRound != null -> viewModel.dismissCrisisBoardOverlay()
            inspectedLocationId != null -> inspectedLocationId = null
            showCrossroadsDrawer -> showCrossroadsDrawer = false
            showArchive -> showArchive = false
            boardViewMode == DowBoardViewMode.OUTER_LOCATIONS -> boardViewMode = DowBoardViewMode.COLONY_HUB
            else -> showLeaveConfirm = true
        }
    }

    if (state == null) {
        TabletopAtmosphereBackground(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(color = BurnishedGold)
                    Text(
                        text = strings.t("Preparing the Colony table…", "در حال آماده‌سازی میز کلنی…"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
        return
    }

    val viewer = state.playerById(uiState.viewingPlayerId)
        ?: state.activePlayer()
        ?: state.players.firstOrNull()
    val activePlayer = state.activePlayer()
    val isMyTurn = state.phaseEnum() == DowPhase.PLAYER_TURNS &&
        activePlayer != null &&
        !activePlayer.isBot &&
        activePlayer.id == viewer?.id

    val selectedSurvivor = viewer?.survivorById(uiState.selectedSurvivorId)
        ?: viewer?.livingSurvivors()?.firstOrNull()
    val canAccessBetrayer = remember(state, viewer?.id) {
        DowBetrayalEngine.canAccessBetrayerPanel(state, viewer?.id)
    }

    // Automatically conceal the Betrayer Secret Panel whenever the active Pass-and-Play viewer changes.
    LaunchedEffect(viewer?.id, canAccessBetrayer) {
        if (!canAccessBetrayer) showBetrayerPanel = false
    }

    // Ensure a living survivor is auto-selected so Move/Search/Attack work on the very first tap.
    LaunchedEffect(viewer?.id, state.revision, uiState.selectedSurvivorId) {
        val currentValid = viewer?.survivorById(uiState.selectedSurvivorId)?.isAlive() == true
        if (!currentValid) {
            viewer?.livingSurvivors()?.firstOrNull()?.let { firstAlive ->
                viewModel.selectSurvivor(firstAlive.instanceId)
            }
        }
    }

    val isOnlineMode = state.modeEnum() == GameMode.ONLINE
    val isOnlineHost = isOnlineMode &&
        !activeOnlineHostUid.isNullOrBlank() &&
        activeOnlineHostUid == currentOnlineUid &&
        !state.isOver()
    val isNearbyHost = state.modeEnum() == GameMode.NEARBY_LOCAL &&
        nearbyState.role == NearbyRole.HOST &&
        !state.isOver()
    val canHostKick = isOnlineHost || isNearbyHost

    TabletopAtmosphereBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dow_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Unified GuildHall Top Telemetry HUD
            DowTopTelemetryHud(
                state = state,
                strings = strings,
                soundEnabled = soundEnabled,
                showChatButton = isOnlineMode && uiState.activeOnlineRoomCode != null,
                unreadChatCount = roomChatState.unreadCount,
                onBackPressed = { showLeaveConfirm = true },
                onToggleSound = onToggleSound,
                onOpenChat = { onSetRoomChatOpen(true) },
                onOpenArchive = { showArchive = true },
            )

            // 2. Inline Banner / Bot Thinking / Exposure Roll Feedback
            if (uiState.bannerMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                        .testTag("dow_banner_bar"),
                    shape = RoundedCornerShape(10.dp),
                    color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = uiState.bannerMessage,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = viewModel::dismissBanner,
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Default.Close, contentDescription = strings.close, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            if (uiState.isBotThinking && activePlayer?.isBot == true) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Default.SmartToy, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = strings.t("${activePlayer.name} is taking a turn…", "${activePlayer.name} در حال انجام نوبت است…"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            DowExposureRollStrip(rolls = uiState.lastRolls, strings = strings)

            // 2b. GuildHall Tabletop Mode Switcher (Colony Hub | 6 Outer Locations | Crossroads Deck Drawer)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = boardViewMode == DowBoardViewMode.COLONY_HUB,
                    onClick = { boardViewMode = DowBoardViewMode.COLONY_HUB },
                    leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.colony, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dow_mode_colony_hub_tab"),
                )
                FilterChip(
                    selected = boardViewMode == DowBoardViewMode.OUTER_LOCATIONS,
                    onClick = { boardViewMode = DowBoardViewMode.OUTER_LOCATIONS },
                    leadingIcon = { Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(strings.outskirts, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("dow_mode_outer_map_tab"),
                )
                FilterChip(
                    selected = showCrossroadsDrawer || state.activeCrossroads != null,
                    onClick = { showCrossroadsDrawer = true },
                    leadingIcon = { Icon(Icons.Default.Explore, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = {
                        Text(
                            text = "${strings.crossroads} (${strings.digit(state.crossroadsDeck.size)})",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    modifier = Modifier.testTag("dow_mode_crossroads_tab"),
                )
                if (canAccessBetrayer) {
                    DowBetrayerDockChip(
                        state = state,
                        viewerId = viewer?.id,
                        strings = strings,
                        onClick = { showBetrayerPanel = true },
                    )
                }
            }

            // 3. Adaptive Main Colony Hub / Outer Locations Atlas + Command Deck
            val selectedDieVal = viewer?.unusedDice?.getOrNull(uiState.selectedDieIndex)
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val isWide = maxWidth >= 720.dp
                val primaryBoardContent: @Composable (Modifier) -> Unit = { boardMod ->
                    if (boardViewMode == DowBoardViewMode.COLONY_HUB) {
                        DowColonyHubScreen(
                            state = state,
                            viewer = viewer,
                            selectedSurvivor = selectedSurvivor,
                            isMyTurn = isMyTurn,
                            selectedDieIndex = uiState.selectedDieIndex,
                            selectedDieValue = selectedDieVal,
                            strings = strings,
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onInspectLocation = { locId ->
                                viewModel.selectLocation(locId)
                                inspectedLocationId = locId
                            },
                            onOpenOuterLocations = { boardViewMode = DowBoardViewMode.OUTER_LOCATIONS },
                            onOpenCrossroadsDrawer = { showCrossroadsDrawer = true },
                            onOpenCrisisTab = { manualCrisisOverlayOpen = true },
                            onCleanWaste = viewModel::cleanWaste,
                            onBarricadeColony = { doorIdx -> viewModel.barricade(doorIdx) },
                            onAttackColonyZombie = viewModel::attackZombie,
                            onSpendFood = viewModel::spendFood,
                            onUseAbility = viewModel::useAbility,
                            onBuildImprovement = viewModel::buildImprovement,
                            onContainRaxxon = viewModel::containRaxxon,
                            onEndTurn = viewModel::endTurn,
                            onResolveColonyPhase = viewModel::resolveColonyPhase,
                            onOpenExileCouncil = { manualExileOverlayOpen = true },
                            onToggleRest = viewModel::toggleSurvivorRest,
                            onOpenPanicDeck = { manualPanicOverlayOpen = true },
                            onPlayFoodCard = { itemId -> viewModel.playItem(itemId) },
                            onSearchAtLocation = { survId, noise -> viewModel.searchWithSurvivor(survId, noise) },
                            modifier = boardMod,
                        )
                    } else {
                        DowTabletopBoardAtlas(
                            state = state,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            selectedLocationId = inspectedLocationId ?: uiState.selectedLocationId,
                            strings = strings,
                            onSelectLocation = { locId ->
                                viewModel.selectLocation(locId)
                                inspectedLocationId = locId
                            },
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onOpenCrisis = { manualCrisisOverlayOpen = true },
                            modifier = boardMod,
                        )
                    }
                }

                if (isWide) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        primaryBoardContent(
                            Modifier
                                .weight(1.22f)
                                .fillMaxHeight(),
                        )
                        DowCommandDeckPanel(
                            state = state,
                            viewer = viewer,
                            isMyTurn = isMyTurn,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            selectedDieIndex = uiState.selectedDieIndex,
                            selectedCardIds = uiState.selectedCardIds,
                            canHostKick = canHostKick,
                            strings = strings,
                            onSelectDie = viewModel::selectDie,
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onToggleCard = viewModel::toggleCardSelection,
                            onAttackZombie = viewModel::attackZombie,
                            onSearch = { noise -> viewModel.search(noise) },
                            onBarricade = { viewModel.barricade() },
                            onCleanWaste = viewModel::cleanWaste,
                            onUseAbility = viewModel::useAbility,
                            onPlayItem = { itemId ->
                                viewModel.playItem(
                                    itemId = itemId,
                                    targetSurvivorId = selectedSurvivor?.instanceId,
                                    locationId = selectedSurvivor?.locationId,
                                )
                            },
                            onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                            onSpendFood = viewModel::spendFood,
                            onBuildImprovement = viewModel::buildImprovement,
                            onContainRaxxon = viewModel::containRaxxon,
                            onVoteToExile = { viewModel.voteToExile(it) },
                            onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                            onEndTurn = viewModel::endTurn,
                            onResolveColonyPhase = viewModel::resolveColonyPhase,
                            externalTab = commandDeckTab,
                            onTabSelected = { commandDeckTab = it },
                            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
                            onOpenBetrayerPanel = { if (canAccessBetrayer) showBetrayerPanel = true },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        primaryBoardContent(
                            Modifier
                                .weight(1.12f)
                                .fillMaxWidth(),
                        )
                        DowCommandDeckPanel(
                            state = state,
                            viewer = viewer,
                            isMyTurn = isMyTurn,
                            selectedSurvivorId = selectedSurvivor?.instanceId,
                            selectedDieIndex = uiState.selectedDieIndex,
                            selectedCardIds = uiState.selectedCardIds,
                            canHostKick = canHostKick,
                            strings = strings,
                            onSelectDie = viewModel::selectDie,
                            onSelectSurvivor = viewModel::selectSurvivor,
                            onToggleCard = viewModel::toggleCardSelection,
                            onAttackZombie = viewModel::attackZombie,
                            onSearch = { noise -> viewModel.search(noise) },
                            onBarricade = { viewModel.barricade() },
                            onCleanWaste = viewModel::cleanWaste,
                            onUseAbility = viewModel::useAbility,
                            onPlayItem = { itemId ->
                                viewModel.playItem(
                                    itemId = itemId,
                                    targetSurvivorId = selectedSurvivor?.instanceId,
                                    locationId = selectedSurvivor?.locationId,
                                )
                            },
                            onAddSelectedToCrisis = viewModel::addSelectedCardsToCrisis,
                            onSpendFood = viewModel::spendFood,
                            onBuildImprovement = viewModel::buildImprovement,
                            onContainRaxxon = viewModel::containRaxxon,
                            onVoteToExile = { viewModel.voteToExile(it) },
                            onKickPlayer = viewModel::kickPlayerAndReplaceWithBot,
                            onEndTurn = viewModel::endTurn,
                            onResolveColonyPhase = viewModel::resolveColonyPhase,
                            externalTab = commandDeckTab,
                            onTabSelected = { commandDeckTab = it },
                            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
                            onOpenBetrayerPanel = { if (canAccessBetrayer) showBetrayerPanel = true },
                            modifier = Modifier
                                .weight(0.96f)
                                .fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    // -------------------------------------------------------------------------
    // Interactive Tabletop Dialogs & Shared GuildHall Overlays
    // -------------------------------------------------------------------------

    val activeLocId = inspectedLocationId
    if (activeLocId != null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowLocationInspectorDialog(
            state = state,
            locationId = activeLocId,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
            selectedDieValue = viewer?.unusedDice?.getOrNull(uiState.selectedDieIndex),
            strings = strings,
            onSelectSurvivor = viewModel::selectSurvivor,
            onMoveHere = { destId, fuelId -> viewModel.moveSelected(destId, fuelId) },
            onSearchHere = { noise -> viewModel.search(noise) },
            onAttackZombie = viewModel::attackZombie,
            onAttackBandit = viewModel::attackBandit,
            onAttackSurvivor = viewModel::attackSurvivor,
            onBarricadeHere = { doorIdx -> viewModel.barricade(doorIdx) },
            onCleanWaste = viewModel::cleanWaste,
            onAttractFromColony = { viewModel.attract(DowBoard.COLONY_ID) },
            onBuildImprovement = viewModel::buildImprovement,
            onContainRaxxon = viewModel::containRaxxon,
            onHandOff = viewModel::handOff,
            onDismiss = { inspectedLocationId = null },
        )
    }

    val curtainPlayer = uiState.privacyCurtainForPlayerId?.let { state.playerById(it) }
    if (curtainPlayer != null && !state.isOver()) {
        DowPrivacyCurtainDialog(
            player = curtainPlayer,
            strings = strings,
            onReveal = viewModel::revealPrivacyCurtain,
        )
    }

    val pendingBite = state.pendingBite
    val biteActorId = pendingBite?.let { it.waitingForPlayerId ?: it.targetPlayerId }
    if (pendingBite != null && uiState.privacyCurtainForPlayerId == null && biteActorId == viewer?.id) {
        DowBiteSpreadDialog(
            pendingBite = pendingBite,
            state = state,
            strings = strings,
            onChoose = viewModel::chooseBiteSpread,
        )
    }

    if (showCrossroadsDrawer && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        val canDrawWatchCard = state.modeEnum() == GameMode.PASS_AND_PLAY || isOnlineHost || isNearbyHost
        DowCrossroadsDeckDrawer(
            state = state,
            selectedSurvivorId = selectedSurvivor?.instanceId,
            canDrawWatchCard = canDrawWatchCard,
            strings = strings,
            onDrawOrCheckWatch = viewModel::drawOrEvaluateCrossroadsWatch,
            onOpenTriggeredModal = { showCrossroadsDrawer = false },
            onDismiss = { showCrossroadsDrawer = false },
        )
    }

    val activeCrossroads = state.activeCrossroads
    val crossroadsCard = state.activeCrossroadsCard()
    if (activeCrossroads != null && crossroadsCard != null && uiState.privacyCurtainForPlayerId == null &&
        !showCrossroadsDrawer &&
        (activeCrossroads.playerId == viewer?.id || state.modeEnum() == GameMode.PASS_AND_PLAY)
    ) {
        DowCrossroadsEventModal(
            card = crossroadsCard,
            triggeredByAction = activeCrossroads.triggeredByAction,
            strings = strings,
            onChooseOption = viewModel::resolveCrossroads,
        )
    }

    val pendingSearch = state.pendingSearch
    if (pendingSearch != null && uiState.privacyCurtainForPlayerId == null && pendingSearch.playerId == viewer?.id) {
        DowSearchDialog(
            pendingSearch = pendingSearch,
            state = state,
            strings = strings,
            onKeepCard = viewModel::resolveSearch,
        )
    }

    val pendingExile = state.pendingExile
    val showExileOverlay = !state.isOver() && uiState.privacyCurtainForPlayerId == null && (
        pendingExile != null ||
            uiState.moraleTargetedExilePrompt != null ||
            uiState.lastExileVerdict != null ||
            manualExileOverlayOpen
        )
    if (showExileOverlay) {
        DowExileVotingOverlay(
            state = state,
            viewer = viewer,
            pendingExile = pendingExile,
            moraleAlert = uiState.moraleTargetedExilePrompt,
            verdict = uiState.lastExileVerdict,
            strings = strings,
            onCallExileVote = { targetId, reason ->
                manualExileOverlayOpen = false
                viewModel.voteToExile(targetId, reason)
            },
            onCastVote = viewModel::castExileVote,
            onDismiss = {
                manualExileOverlayOpen = false
                if (uiState.moraleTargetedExilePrompt != null) viewModel.dismissMoraleExilePrompt()
                if (uiState.lastExileVerdict != null) viewModel.dismissExileVerdict()
            },
        )
    }

    // End-of-Round Starvation Penalty Overlay (triggers whenever Food Phase fails due to insufficient food)
    val starvationReport = uiState.starvationPenaltyReport
    if (starvationReport != null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowStarvationPenaltyOverlay(
            state = state,
            report = starvationReport,
            strings = strings,
            onAcknowledge = viewModel::dismissStarvationPenalty,
        )
    }

    val colonyReport = uiState.colonyReport
    if (colonyReport != null && starvationReport == null && uiState.privacyCurtainForPlayerId == null && !state.isOver()) {
        DowColonyPhaseReportDialog(
            report = colonyReport,
            strings = strings,
            onDismiss = viewModel::dismissColonyReport,
        )
    }

    // Parchment Panic Deck Overlay — auto-opens when Colony noise exceeds threshold
    if ((state.activePanic != null || manualPanicOverlayOpen) &&
        starvationReport == null &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()
    ) {
        DowPanicOverlay(
            state = state,
            strings = strings,
            onDrawPanic = viewModel::drawPanicCard,
            onResolvePanic = { optionIdx ->
                viewModel.resolvePanic(optionIdx)
                manualPanicOverlayOpen = false
            },
            onDismiss = { manualPanicOverlayOpen = false },
        )
    }

    // Start-of-Round Parchment Crisis Board Overlay (auto-opens at round start or on-demand)
    val autoCrisisDue = uiState.crisisBoardOverlayRound != null &&
        uiState.starvationPenaltyReport == null &&
        uiState.colonyReport == null &&
        state.activeCrossroads == null &&
        state.activePanic == null &&
        !showExileOverlay
    if ((autoCrisisDue || manualCrisisOverlayOpen) &&
        state.currentCrisis() != null &&
        uiState.privacyCurtainForPlayerId == null &&
        !showBetrayerPanel &&
        !state.isOver()
    ) {
        DowCrisisBoardOverlay(
            state = state,
            viewer = viewer,
            isMyTurn = isMyTurn,
            isStartOfRoundBanner = uiState.crisisBoardOverlayRound != null,
            strings = strings,
            onContributeCards = { cardIds -> viewModel.addCardsToCrisis(cardIds) },
            onDismiss = {
                manualCrisisOverlayOpen = false
                if (uiState.crisisBoardOverlayRound != null) {
                    viewModel.dismissCrisisBoardOverlay()
                }
            },
        )
    }

    // Classified Secret Sabotage Panel — strictly gated to the active Betrayer only
    if (showBetrayerPanel &&
        canAccessBetrayer &&
        uiState.privacyCurtainForPlayerId == null &&
        !state.isOver()
    ) {
        DowBetrayerSecretPanel(
            state = state,
            viewerId = viewer?.id,
            isMyTurn = isMyTurn,
            strings = strings,
            onSabotageCrisis = { cardIds -> viewModel.addCardsToCrisis(cardIds) },
            onOpenCrisisOverlay = { manualCrisisOverlayOpen = true },
            onOpenExileTab = { commandDeckTab = DowDeckTab.TABLE },
            onDismiss = { showBetrayerPanel = false },
        )
    }

    if (showArchive) {
        DowArchiveDialog(
            strings = strings,
            initialTab = DowArchiveTab.RULES,
            onDismiss = { showArchive = false },
        )
    }

    if (isOnlineMode && roomChatState.isChatOpen && uiState.activeOnlineRoomCode != null) {
        RoomChatModalSheet(
            roomCode = uiState.activeOnlineRoomCode,
            currentUid = currentOnlineUid ?: viewer?.id.orEmpty(),
            chatState = roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { onSetRoomChatOpen(false) },
        )
    }

    if (state.isOver()) {
        DowVictoryOverlay(
            state = state,
            strings = strings,
            canRematch = state.modeEnum() == GameMode.PASS_AND_PLAY,
            onRematch = viewModel::restartLocalMatch,
            onExitToHub = onExitToHub,
        )
    }

    // Shared GuildHall Leave / Host Terminate Dialogs (CONTRIBUTING.md compliant)
    if (showLeaveConfirm) {
        when {
            isOnlineHost -> HostLeaveOrTerminateDialog(
                isPersian = appStrings.isPersian,
                isOnline = true,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateMatchAsHost()
                },
                onLeaveKeepOpen = {
                    showLeaveConfirm = false
                    onExitToHub()
                },
                onStay = { showLeaveConfirm = false },
            )
            isNearbyHost -> HostLeaveOrTerminateDialog(
                isPersian = appStrings.isPersian,
                isOnline = false,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onExitToHub()
                },
                onLeaveKeepOpen = null,
                onStay = { showLeaveConfirm = false },
            )
            else -> {
                val isLocalResumable = state.modeEnum() == GameMode.PASS_AND_PLAY
                LeaveTableConfirmDialog(
                    title = appStrings.leaveTableTitle,
                    body = if (isLocalResumable) {
                        if (appStrings.isPersian) {
                            "پیشرفت فعلی شما به‌صورت خودکار ذخیره می‌شود تا بعداً بتوانید بازی را ادامه دهید."
                        } else {
                            "Your current local match progress is saved automatically so you can resume anytime."
                        }
                    } else {
                        appStrings.leaveTableBody
                    },
                    leaveLabel = appStrings.leaveButton,
                    stayLabel = appStrings.stayButton,
                    onLeave = {
                        showLeaveConfirm = false
                        onExitToHub()
                    },
                    onStay = { showLeaveConfirm = false },
                )
            }
        }
    }
}
