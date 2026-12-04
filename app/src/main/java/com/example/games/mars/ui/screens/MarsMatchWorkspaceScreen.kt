package com.example.games.mars.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPendingPrompt
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsCommandDeckPanel
import com.example.games.mars.ui.components.MarsCorpSelectionOverlay
import com.example.games.mars.ui.components.MarsEndgameCeremonyOverlay
import com.example.games.mars.ui.components.MarsHexInspectorCard
import com.example.games.mars.ui.components.MarsPaymentAllocatorDialog
import com.example.games.mars.ui.components.MarsPrivacyCurtainOverlay
import com.example.games.mars.ui.components.MarsResearchPhaseOverlay
import com.example.games.mars.ui.components.MarsResourceLegendDialog
import com.example.games.mars.ui.components.MarsSpaceTabletopBackdrop
import com.example.games.mars.ui.components.MarsTelemetryHud
import com.example.games.mars.ui.components.TharsisHexBoardCanvas
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState

/**
 * Primary Terraforming Mars Command Workspace.
 *
 * Adaptive layout:
 * - Phones: Dedicated Copper Martian Telemetry HUD + full-bleed photorealistic Tharsis Mars Board +
 *   smoothly expandable Player Mat & Command Console (automatically yields maximum board space on hex prompts).
 * - Tablets/Foldables (>= 760dp): Permanent Side-by-Side Tharsis Atlas + Player Mat & Command Console.
 */
@Composable
fun MarsMatchWorkspaceScreen(
    uiState: MarsUiState,
    viewModel: MarsSessionViewModel,
    onExitToHub: () -> Unit,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { MarsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()
    val state = uiState.matchState

    var selectedHexInfo by remember { mutableStateOf<MarsHexSpace?>(null) }
    var showLeaveConfirm by remember { mutableStateOf(false) }
    var showResourceLegend by remember { mutableStateOf(false) }
    var isDeckExpanded by remember { mutableStateOf(false) }

    BackHandler { showLeaveConfirm = true }

    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MarsTokens.VoidBasalt),
            contentAlignment = Alignment.Center,
        ) {
            MarsSpaceTabletopBackdrop(scrimAlpha = 0.45f)
            Text(
                text = if (strings.isPersian) "در حال بارگذاری اطلس تارسیس..." else "Initializing Tharsis Telemetry...",
                color = MarsTokens.CopperBright,
                fontFamily = MarsTokens.TelemetryMono,
            )
        }
        return
    }

    val viewingPlayer = state.playerById(uiState.viewingPlayerId ?: "")
        ?: state.activePlayer
        ?: state.players.first()
    val isMyTurn = state.activePlayer?.id == viewingPlayer.id && !viewingPlayer.isBot
    val activePrompt = state.pendingPrompt?.takeIf { it.playerId == viewingPlayer.id }
    val validHighlightHexes = remember(activePrompt) {
        if (activePrompt != null && activePrompt.kind in setOf(
                MarsPromptKind.PLACE_TILE,
                MarsPromptKind.PLACE_OCEAN,
                MarsPromptKind.LAND_CLAIM,
            )
        ) {
            activePrompt.validHexIds.toSet()
        } else emptySet()
    }
    val hasHexPlacementPrompt = activePrompt != null && validHighlightHexes.isNotEmpty()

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
                .testTag("mars_match_workspace"),
        ) {
            MarsSpaceTabletopBackdrop(scrimAlpha = 0.32f)

            Column(modifier = Modifier.fillMaxSize()) {
                // 1. Dedicated Tactile Copper Martian Telemetry HUD (Global + Individual Progress)
                MarsTelemetryHud(
                    state = state,
                    viewingPlayer = viewingPlayer,
                    strings = strings,
                    onBack = { showLeaveConfirm = true },
                    onOpenOpponents = { viewModel.setOpponentsSheetVisible(true) },
                    onOpenLog = { viewModel.setLogSheetVisible(true) },
                    onOpenRules = { viewModel.setRulesSheetVisible(true) },
                )

                // 2. Contextual Action Guidance / Error / Hex Placement Strip
                uiState.bannerMessage?.let { msg ->
                    Surface(
                        color = MarsTokens.CardEventRed.copy(alpha = 0.94f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.clearBanner() },
                    ) {
                        Text(
                            text = msg,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        )
                    }
                } ?: if (hasHexPlacementPrompt && activePrompt != null) {
                    Surface(
                        color = MarsTokens.CopperPrimary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_hex_prompt_banner"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Default.Place, contentDescription = null, tint = Color(0xFF140B06), modifier = Modifier.size(16.dp))
                            Text(
                                text = if (strings.isPersian) activePrompt.titleFa else activePrompt.titleEn,
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF140B06),
                                modifier = Modifier.weight(1f),
                            )
                            if (activePrompt.remainingCount > 1) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF140B06).copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = "×${activePrompt.remainingCount}",
                                        fontFamily = MarsTokens.TelemetryMono,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color(0xFF140B06),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                } else {
                    MarsContextualTurnStrip(
                        state = state,
                        isMyTurn = isMyTurn,
                        isPersian = strings.isPersian,
                    )
                }

                // 3. Adaptive Workspace: Side-by-Side on Tablets (>=760dp), Dynamic Vertical Stack on Phones
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val isExpanded = maxWidth >= 760.dp
                    val workspaceHeight = maxHeight

                    if (isExpanded) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1.22f)
                                    .fillMaxHeight(),
                            ) {
                                TharsisHexBoardCanvas(
                                    hexes = state.hexes,
                                    players = state.players,
                                    validHighlightHexIds = validHighlightHexes,
                                    selectedHexId = selectedHexInfo?.id,
                                    isPersian = strings.isPersian,
                                    onHexTapped = { hex ->
                                        haptics.cardTap()
                                        if (hex.id in validHighlightHexes) {
                                            viewModel.selectHexForPrompt(viewingPlayer.id, hex.id)
                                            selectedHexInfo = null
                                        } else {
                                            selectedHexInfo = hex
                                        }
                                    },
                                )
                                selectedHexInfo?.let { hex ->
                                    MarsHexInspectorCard(
                                        hex = hex,
                                        players = state.players,
                                        isPersian = strings.isPersian,
                                        onDismiss = { selectedHexInfo = null },
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp),
                                    )
                                }
                            }
                            MarsCommandDeckPanel(
                                state = state,
                                uiState = uiState,
                                player = viewingPlayer,
                                isMyTurn = isMyTurn,
                                strings = strings,
                                viewModel = viewModel,
                                showExpandToggle = false,
                                isDeckExpanded = false,
                                onToggleDeckExpanded = {},
                                onOpenResourceLegend = { showResourceLegend = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                    } else {
                        val targetDeckHeight = when {
                            hasHexPlacementPrompt -> 124.dp
                            isDeckExpanded -> (workspaceHeight * 0.66f).coerceIn(390.dp, 540.dp)
                            else -> (workspaceHeight * 0.48f).coerceIn(326.dp, 372.dp)
                        }
                        val animatedDeckHeight by animateDpAsState(targetValue = targetDeckHeight, label = "deck_height")

                        Column(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                TharsisHexBoardCanvas(
                                    hexes = state.hexes,
                                    players = state.players,
                                    validHighlightHexIds = validHighlightHexes,
                                    selectedHexId = selectedHexInfo?.id,
                                    isPersian = strings.isPersian,
                                    onHexTapped = { hex ->
                                        haptics.cardTap()
                                        if (hex.id in validHighlightHexes) {
                                            viewModel.selectHexForPrompt(viewingPlayer.id, hex.id)
                                            selectedHexInfo = null
                                        } else {
                                            selectedHexInfo = hex
                                        }
                                    },
                                )
                                selectedHexInfo?.let { hex ->
                                    MarsHexInspectorCard(
                                        hex = hex,
                                        players = state.players,
                                        isPersian = strings.isPersian,
                                        onDismiss = { selectedHexInfo = null },
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(8.dp),
                                    )
                                }
                            }

                            MarsCommandDeckPanel(
                                state = state,
                                uiState = uiState,
                                player = viewingPlayer,
                                isMyTurn = isMyTurn,
                                strings = strings,
                                viewModel = viewModel,
                                showExpandToggle = !hasHexPlacementPrompt,
                                isDeckExpanded = isDeckExpanded,
                                onToggleDeckExpanded = { isDeckExpanded = !isDeckExpanded },
                                onOpenResourceLegend = { showResourceLegend = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(animatedDeckHeight),
                            )
                        }
                    }
                }
            }

            // 4. Fullscreen Phase Overlays
            if (state.phase == MarsPhase.MARS_CORP_SELECT && !viewingPlayer.setupConfirmed && !viewingPlayer.isBot) {
                MarsCorpSelectionOverlay(
                    player = viewingPlayer,
                    strings = strings,
                    onConfirm = { corpId, kept ->
                        haptics.cardTap()
                        viewModel.confirmCorpSelection(viewingPlayer.id, corpId, kept)
                    },
                )
            } else if (
                (state.phase == MarsPhase.MARS_RESEARCH_DRAFT && viewingPlayer.draftSubmittedPickId == null && viewingPlayer.draftPackIds.isNotEmpty() && !viewingPlayer.isBot) ||
                (state.phase == MarsPhase.MARS_RESEARCH_BUY && !viewingPlayer.researchConfirmed && !viewingPlayer.isBot)
            ) {
                MarsResearchPhaseOverlay(
                    state = state,
                    player = viewingPlayer,
                    strings = strings,
                    onPickDraft = { cid ->
                        haptics.cardTap()
                        viewModel.pickDraftCard(viewingPlayer.id, cid)
                    },
                    onConfirmBuy = { cids ->
                        haptics.cardTap()
                        viewModel.confirmResearchBuy(viewingPlayer.id, cids)
                    },
                )
            } else if (state.phase == MarsPhase.MARS_GAME_OVER) {
                MarsEndgameCeremonyOverlay(
                    state = state,
                    strings = strings,
                    onPlayAgain = { viewModel.startLocalMatch() },
                    onExitHub = {
                        viewModel.leaveMatch()
                        onExitToHub()
                    },
                )
            }

            // 5. Pass & Play Privacy Curtain
            uiState.privacyCurtainForPlayerId?.let { nextPid ->
                state.playerById(nextPid)?.let { nextPlayer ->
                    MarsPrivacyCurtainOverlay(
                        nextPlayer = nextPlayer,
                        strings = strings,
                        onReveal = { viewModel.dismissPrivacyCurtain() },
                    )
                }
            }
        }
    }

    // 6. Modal Dialogs
    uiState.paymentDialogCardId?.let { cid ->
        MarsCardCatalog.get(cid)?.let { cardSpec ->
            MarsPaymentAllocatorDialog(
                state = state,
                player = viewingPlayer,
                card = cardSpec,
                strings = strings,
                onConfirm = { payment ->
                    haptics.cardTap()
                    viewModel.playCard(viewingPlayer.id, cid, payment)
                },
                onDismiss = { viewModel.openPaymentDialog(null) },
            )
        }
    }

    if (activePrompt != null && validHighlightHexes.isEmpty()) {
        MarsNonHexPromptDialog(
            state = state,
            player = viewingPlayer,
            prompt = activePrompt,
            strings = strings,
            viewModel = viewModel,
        )
    }

    if (showResourceLegend) {
        MarsResourceLegendDialog(
            player = viewingPlayer,
            plantCost = MarsRulesEngine.plantCostForGreenery(viewingPlayer),
            steelValue = MarsRulesEngine.steelValue(viewingPlayer),
            titaniumValue = MarsRulesEngine.titaniumValue(viewingPlayer),
            isPersian = strings.isPersian,
            onDismiss = { showResourceLegend = false },
        )
    }

    if (uiState.showRulesSheet) {
        MarsRulesCodexDialog(
            strings = strings,
            onDismiss = { viewModel.setRulesSheetVisible(false) },
        )
    }

    if (uiState.showLogSheet) {
        MarsTelemetryLogDialog(
            logs = state.turnLog,
            strings = strings,
            onDismiss = { viewModel.setLogSheetVisible(false) },
        )
    }

    if (uiState.showOpponentsSheet) {
        MarsRivalsDialog(
            state = state,
            strings = strings,
            onDismiss = { viewModel.setOpponentsSheetVisible(false) },
        )
    }

    if (showLeaveConfirm) {
        MarsLeaveMissionDialog(
            strings = strings,
            onCancel = { showLeaveConfirm = false },
            onConfirmLeave = {
                showLeaveConfirm = false
                viewModel.leaveMatch()
                onExitToHub()
            },
        )
    }
}

@Composable
private fun MarsContextualTurnStrip(
    state: MarsMatchState,
    isMyTurn: Boolean,
    isPersian: Boolean,
) {
    val active = state.activePlayer
    val text = when {
        state.phase == MarsPhase.MARS_FINAL_GREENERY && isMyTurn ->
            if (isPersian) "مرحله فضای سبز پایانی: گیاهان باقی‌مانده را تبدیل کنید یا پایان بزنید"
            else "Final Greenery Phase: Convert remaining Plants or tap Done Greenery"
        isMyTurn && state.phase == MarsPhase.MARS_ACTION ->
            if (isPersian) "نوبت شماست — کارت بازی کنید، پروژه بسازید، گیاه/گرما تبدیل کنید یا عبور بزنید"
            else "Your Turn — Play a card, run a Project, convert Plants/Heat, or Pass Gen"
        active != null && active.isBot ->
            if (isPersian) "${active.name} در حال اجرای تصمیم‌های شرکتی..."
            else "${active.name} is planning corporate actions..."
        else ->
            if (isPersian) "در انتظار نوبت ${active?.name.orEmpty()}..."
            else "Waiting for ${active?.name.orEmpty()}..."
    }
    Surface(
        color = if (isMyTurn) MarsTokens.OxygenEmerald.copy(alpha = 0.14f) else MarsTokens.PlateSurface,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            fontFamily = MarsTokens.bodyFont(isPersian),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isMyTurn) MarsTokens.OxygenEmerald else MarsTokens.DustMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
        )
    }
}

@Composable
private fun MarsNonHexPromptDialog(
    state: MarsMatchState,
    player: MarsPlayerState,
    prompt: MarsPendingPrompt,
    strings: MarsStringBundle,
    viewModel: MarsSessionViewModel,
) {
    var sellSelection by remember(prompt) { mutableStateOf(setOf<String>()) }

    Dialog(onDismissRequest = { if (prompt.optional) viewModel.skipOptionalPrompt(player.id) }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.5.dp, MarsTokens.CopperPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (strings.isPersian) prompt.titleFa else prompt.titleEn,
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.CopperBright,
                )

                when (prompt.kind) {
                    MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE,
                    MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION -> {
                        val rivals = state.players.filter { it.id != player.id }
                        rivals.forEach { rival ->
                            val resType = prompt.targetResourceType ?: MarsResourceType.PLANTS
                            val curVal = if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE) {
                                rival.resources[resType]
                            } else rival.production[resType]
                            Button(
                                onClick = { viewModel.selectTargetPlayerForPrompt(player.id, rival.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.PlateElevated),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("${rival.name} (${resType.name}: $curVal)", color = MarsTokens.ParchmentIvory, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    MarsPromptKind.COPY_BUILDING_PRODUCTION,
                    MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE,
                    MarsPromptKind.SELECT_CARD_TO_DISCARD_FOR_DRAW -> {
                        prompt.candidateCardIds.forEach { cid ->
                            val spec = MarsCardCatalog.get(cid)
                            Button(
                                onClick = { viewModel.selectCardForPrompt(player.id, cid) },
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.PlateElevated),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(spec?.name(strings.isPersian) ?: cid, color = MarsTokens.ParchmentIvory, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    MarsPromptKind.SELL_PATENTS -> {
                        LazyColumn(
                            modifier = Modifier.height(220.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            items(prompt.candidateCardIds) { cid ->
                                val spec = MarsCardCatalog.get(cid)
                                val checked = cid in sellSelection
                                Surface(
                                    onClick = {
                                        sellSelection = if (checked) sellSelection - cid else sellSelection + cid
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (checked) MarsTokens.CopperPrimary.copy(alpha = 0.24f) else MarsTokens.PlateSurface,
                                    border = BorderStroke(1.dp, if (checked) MarsTokens.CopperBright else MarsTokens.GlassBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = "${if (checked) "✓ " else ""}${spec?.name(strings.isPersian) ?: cid}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MarsTokens.ParchmentIvory,
                                        modifier = Modifier.padding(11.dp),
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = { viewModel.resolveSellPatents(player.id, sellSelection.toList()) },
                            enabled = sellSelection.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.CopperPrimary, contentColor = Color(0xFF140B06)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Text("Sell ${sellSelection.size} Card(s) for +${sellSelection.size} M€", fontWeight = FontWeight.ExtraBold)
                        }
                    }

                    MarsPromptKind.ELECTRO_CATAPULT_SELL -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = { viewModel.resolveElectroCatapult(player.id, MarsResourceType.PLANTS) },
                                enabled = player.resources.plants >= 1,
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.ResPlants, contentColor = Color(0xFF0A1B11)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Text("1 Plant → 7 M€", fontWeight = FontWeight.ExtraBold)
                            }
                            Button(
                                onClick = { viewModel.resolveElectroCatapult(player.id, MarsResourceType.STEEL) },
                                enabled = player.resources.steel >= 1,
                                colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.ResSteel, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(46.dp),
                            ) {
                                Text("1 Steel → 7 M€", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    else -> Unit
                }

                if (prompt.optional) {
                    OutlinedButton(
                        onClick = { viewModel.skipOptionalPrompt(player.id) },
                        border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.skipBtn, color = MarsTokens.DustMuted)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarsLeaveMissionDialog(
    strings: MarsStringBundle,
    onCancel: () -> Unit,
    onConfirmLeave: () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.4.dp, MarsTokens.CopperPrimary),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = if (strings.isPersian) "خروج از ماموریت مریخ؟" else "Leave Martian Mission?",
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.ParchmentIvory,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, MarsTokens.GlassBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text(strings.cancelBtn, color = MarsTokens.ParchmentIvory)
                    }
                    Button(
                        onClick = onConfirmLeave,
                        colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.CardEventRed),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Text(strings.exitHubBtn, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MarsTelemetryLogDialog(
    logs: List<String>,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.4.dp, MarsTokens.CopperPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.logTitle,
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.CopperBright,
                )
                LazyColumn(
                    modifier = Modifier.height(310.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    items(logs.reversed()) { entry ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MarsTokens.PlateSurface,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = entry,
                                fontSize = 12.sp,
                                color = MarsTokens.ParchmentIvory,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = MarsTokens.CopperPrimary, contentColor = Color(0xFF140B06)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                ) {
                    Text(if (strings.isPersian) "بستن" else "Close", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MarsRivalsDialog(
    state: MarsMatchState,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MarsTokens.DeepRegolith,
            border = BorderStroke(1.4.dp, MarsTokens.CopperPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.rivalsTitle,
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.CopperBright,
                )
                LazyColumn(
                    modifier = Modifier.height(330.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.players) { p ->
                        val corp = MarsCorpCatalog.get(p.corporationId)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MarsTokens.PlateSurface,
                            border = BorderStroke(1.2.dp, Color(p.colorHex).copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(p.colorHex)),
                                        )
                                        Text(
                                            text = "${p.name} · ${corp.name(strings.isPersian)}",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MarsTokens.ParchmentIvory,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = MarsTokens.TrAmber.copy(alpha = 0.18f),
                                    ) {
                                        Text(
                                            text = "TR ${p.tr}",
                                            fontFamily = MarsTokens.TelemetryMono,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MarsTokens.TrAmber,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "M€ ${p.resources.mc} (${p.production.mc}) · Steel ${p.resources.steel} (+${p.production.steel}) · Ti ${p.resources.titanium} (+${p.production.titanium})",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 10.sp,
                                    color = MarsTokens.DustMuted,
                                )
                                Text(
                                    text = "Plants ${p.resources.plants} (+${p.production.plants}) · Power ${p.resources.energy} (+${p.production.energy}) · Heat ${p.resources.heat} (+${p.production.heat}) · Hand ${p.handCardIds.size}",
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 10.sp,
                                    color = MarsTokens.DustMuted,
                                )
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
                    Text(if (strings.isPersian) "بستن" else "Close", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}
