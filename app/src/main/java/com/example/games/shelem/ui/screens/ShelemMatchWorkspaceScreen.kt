package com.example.games.shelem.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemBotHeuristics
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemLogEntry
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemRoundSummary
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.ShelemCardFace
import com.example.games.shelem.ui.components.ShelemCarpetBackdrop
import com.example.games.shelem.ui.components.ShelemDesignStudioDialog
import com.example.games.shelem.ui.components.ShelemErrorBanner
import com.example.games.shelem.ui.components.ShelemFeltTable
import com.example.games.shelem.ui.components.ShelemHandRow
import com.example.games.shelem.ui.components.ShelemMiniScoreRow
import com.example.games.shelem.ui.components.ShelemOpponentSeat
import com.example.games.shelem.ui.components.ShelemTableHeaderChip
import com.example.games.shelem.ui.components.ShelemTrickCard
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.viewmodel.ShelemUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ShelemMatchWorkspaceScreen(
    uiState: ShelemUiState,
    onDispatch: (ShelemAction) -> Unit,
    onDismissPrivacyCurtain: () -> Unit,
    onExit: () -> Unit,
    onNewMatch: () -> Unit,
    onDeckSkinChange: (com.example.games.shelem.ui.theme.ShelemDeckSkin) -> Unit,
    onTableThemeChange: (com.example.games.shelem.ui.theme.ShelemTableTheme) -> Unit,
    onClearError: () -> Unit = {},
    nearbyState: NearbyConnectionUiState? = null,
    onReconnectNearby: () -> Unit = {},
    isAuthoritativeHost: Boolean = true,
) {
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val state = uiState.matchState
    if (state == null) {
        ShelemMatchClosedScreen(
            strings = strings,
            deckSkin = uiState.deckSkin,
            tableTheme = uiState.tableTheme,
            onExit = onExit,
        )
        return
    }
    val haptics = rememberBoardHaptics()
    val deckSkin = uiState.deckSkin
    val tableTheme = uiState.tableTheme
    val palette = ShelemCosmetics.tablePalette(tableTheme)

    var showRules by rememberSaveable { mutableStateOf(false) }
    var showLog by rememberSaveable { mutableStateOf(false) }
    var showScores by rememberSaveable { mutableStateOf(false) }
    var showDesign by rememberSaveable { mutableStateOf(false) }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var selectedDiscard by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler {
        showExit = true
    }

    LaunchedEffect(state.revision, state.phase) {
        if (state.phase != ShelemPhase.WIDOW_DISCARD) {
            selectedDiscard = emptySet()
        } else if (selectedDiscard.size > state.rules.widowSize) {
            selectedDiscard = selectedDiscard.take(state.rules.widowSize).toSet()
        }
    }

    val viewer = state.playerAt(uiState.viewingSeat)
        ?: if (state.mode == com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY) {
            state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
        } else {
            null
        }
    val viewerSeat = viewer?.seat
    val legalCards = remember(state.revision, viewerSeat, state.phase, state.currentSeat) {
        if (viewerSeat != null && state.phase == ShelemPhase.PLAYING && state.currentSeat == viewerSeat) {
            ShelemEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
        }
    }
    val canAct = canViewerAct(uiState, state)
    val currentPlayer = state.playerAt(state.currentSeat)
    val viewerHand = viewer?.sortedHand.orEmpty()

    GameImmersiveFullscreenEffect()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.backgroundBottom),
    ) {
        ShelemCarpetBackdrop(theme = tableTheme, modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize()) {
                val individualScores = state.usesIndividualScores()
                val scoreHeadline = if (individualScores) {
                    val mine = state.seatScore(viewerSeat ?: 0)
                    val best = state.players
                        .filter { it.seat != viewerSeat }
                        .maxOfOrNull { state.seatScore(it.seat) } ?: 0
                    "${strings.digits(mine)}–${strings.digits(best)}"
                } else {
                    "${strings.digits(state.teamScores.getOrElse(0) { 0 })}–${strings.digits(state.teamScores.getOrElse(1) { 0 })}"
                }
                ShelemMatchTopBar(
                    state = state,
                    strings = strings,
                    scoreLabel = if (individualScores) strings.you else strings.team,
                    scoreValue = scoreHeadline,
                    onBack = { showExit = true },
                    onRules = { showRules = true },
                    onLog = { showLog = true },
                    onScores = { showScores = true },
                    onDesign = { showDesign = true },
                )

                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) {
                    val compact = maxWidth < 430.dp
                    val seatWidth = if (compact) 138.dp else 158.dp
                    val sidePadding = if (compact) 4.dp else 12.dp

                    ShelemFeltTable(
                        theme = tableTheme,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .fillMaxWidth(if (compact) 0.86f else 0.66f)
                            .fillMaxHeight(if (compact) 0.58f else 0.62f),
                    ) {
                        ShelemTrickStage(
                            state = state,
                            strings = strings,
                            compact = compact,
                            deckSkin = deckSkin,
                        )
                    }

                    // Opponent seats around the felt.
                    val opponents = state.players.filter { it.seat != viewerSeat }
                    opponents.forEach { player ->
                        val relative = relativeSeat(player.seat, viewerSeat ?: 0, state.seatCount)
                        val alignment = seatAlignment(relative, state.seatCount)
                        val modifier = Modifier
                            .align(alignment)
                            .padding(
                                start = if (alignment == Alignment.CenterStart || alignment == Alignment.TopStart) sidePadding else 0.dp,
                                end = if (alignment == Alignment.CenterEnd || alignment == Alignment.TopEnd) sidePadding else 0.dp,
                                top = if (alignment == Alignment.TopCenter || alignment == Alignment.TopStart || alignment == Alignment.TopEnd) 10.dp else 0.dp,
                                bottom = if (alignment == Alignment.BottomStart || alignment == Alignment.BottomEnd) 10.dp else 0.dp,
                            )
                            .width(seatWidth)
                        ShelemOpponentSeat(
                            player = player,
                            strings = strings,
                            skin = deckSkin,
                            isCurrent = state.currentSeat == player.seat,
                            isPartnerOfViewer = state.partnerSeat == player.seat,
                            isDeclarer = state.declarerSeat == player.seat,
                            isPartner = state.partnerSeat == player.seat,
                            bid = player.bid,
                            hasPassed = player.hasPassed,
                            tricks = state.totalTricksCaptured(player.teamId),
                            capturedPoints = state.capturedCardPointsVisibleTo(player.seat, viewerSeat),
                            modifier = modifier,
                            compact = compact,
                        )
                    }

                    // Last trick / forced reveal ribbon.
                    if (state.forcedPlays.isNotEmpty() && state.phase == ShelemPhase.PLAYING && state.completedTricks.isEmpty()) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(y = (-62).dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xE611080B))
                                .border(0.8.dp, Color(0xFFE4BD72).copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.singletonReveal,
                                color = Color(0xFFE4BD72),
                                fontSize = 9.sp,
                                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            )
                            Spacer(Modifier.width(6.dp))
                            state.forcedPlays.forEach { forced ->
                                ShelemCardFace(
                                    card = forced.card,
                                    skin = deckSkin,
                                    isPersian = strings.isPersian,
                                    modifier = Modifier.width(22.dp),
                                    showPointBadge = false,
                                )
                                Spacer(Modifier.width(3.dp))
                            }
                        }
                    }
                }
                }

                ShelemActionDeck(
                    uiState = uiState,
                    state = state,
                    strings = strings,
                    viewer = viewer,
                    canAct = canAct,
                    currentPlayer = currentPlayer,
                    selectedDiscard = selectedDiscard,
                    onToggleDiscard = { card ->
                        if (selectedDiscard.contains(card.id)) {
                            selectedDiscard = selectedDiscard - card.id
                        } else if (selectedDiscard.size < state.rules.widowSize) {
                            selectedDiscard = selectedDiscard + card.id
                        }
                        haptics.cardTap()
                    },
                    onConfirmDiscard = {
                        if (selectedDiscard.size == state.rules.widowSize) {
                            onDispatch(ShelemAction.DiscardWidow(viewerSeat ?: 0, selectedDiscard.toList()))
                            selectedDiscard = emptySet()
                        }
                    },
                    onDispatch = onDispatch,
                )

                if (viewer != null && uiState.privacyCurtainSeat == null) {
                    ShelemHandShelf(
                        state = state,
                        strings = strings,
                        viewer = viewer,
                        viewerHand = viewerHand,
                        legalCards = legalCards,
                        selectedDiscard = selectedDiscard,
                        canAct = canAct,
                        deckSkin = deckSkin,
                        onCardClick = { card ->
                            if (state.phase == ShelemPhase.WIDOW_DISCARD) {
                                // handled by the action panel selection handler
                            } else if (state.phase == ShelemPhase.PLAYING && canAct) {
                                onDispatch(ShelemAction.PlayCard(viewer.seat, card.id))
                                haptics.cardTap()
                            }
                        },
                        onDiscardToggle = { card ->
                            if (state.phase == ShelemPhase.WIDOW_DISCARD) {
                                if (selectedDiscard.contains(card.id)) {
                                    selectedDiscard = selectedDiscard - card.id
                                } else if (selectedDiscard.size < state.rules.widowSize) {
                                    selectedDiscard = selectedDiscard + card.id
                                }
                                haptics.cardTap()
                            }
                        },
                    )
                }
            }
        }

        val nearbyDisconnected = nearbyState?.role == NearbyRole.GUEST &&
            (nearbyState.reconnecting ||
                nearbyState.hostEndpointId == null ||
                nearbyState.connectedEndpoints.isEmpty())
        if (nearbyDisconnected) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 12.dp, end = 12.dp, top = 62.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xF25A1018))
                    .border(1.dp, Color(0xFFFF9C9C).copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (nearbyState.reconnecting) strings.reconnecting else strings.connectionLost,
                    color = Color(0xFFFFE9E4),
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f),
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Text(
                    text = strings.reconnect,
                    color = Color(0xFFFFD37A),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onReconnectNearby)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }

        val errorText = if (strings.isPersian) uiState.lastErrorFa else uiState.lastErrorEn
        if (!errorText.isNullOrBlank()) {
            ShelemErrorBanner(
                message = errorText,
                onDismiss = onClearError,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(start = 12.dp, end = 12.dp, top = if (nearbyDisconnected) 104.dp else 62.dp),
            )
        }

        if (uiState.privacyCurtainSeat != null && state.mode == com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY) {
            ShelemPrivacyCurtain(
                player = state.playerAt(uiState.privacyCurtainSeat),
                strings = strings,
                onReady = onDismissPrivacyCurtain,
            )
        }

        when {
            state.phase == ShelemPhase.HAND_SCORING && state.lastRoundSummary != null -> {
                ShelemHandScoringOverlay(
                    summary = state.lastRoundSummary!!,
                    state = state,
                    strings = strings,
                    isPersian = strings.isPersian,
                    isHost = isAuthoritativeHost,
                    onNextHand = {
                        haptics.milestoneConfirm()
                        onDispatch(ShelemAction.NextHand)
                    },
                )
            }
            state.phase == ShelemPhase.MATCH_OVER -> {
                ShelemMatchOverOverlay(
                    state = state,
                    strings = strings,
                    onNewMatch = onNewMatch,
                    onExit = onExit,
                )
            }
        }
    }

    if (showRules) {
        ShelemRulesDialog(strings = strings, rules = state.rules, onDismiss = { showRules = false })
    }
    if (showLog) {
        ShelemLogDialog(state = state, strings = strings, onDismiss = { showLog = false })
    }
    if (showScores) {
        ShelemScoresDialog(
            state = state,
            strings = strings,
            viewerSeat = viewerSeat,
            onDismiss = { showScores = false },
        )
    }
    if (showDesign) {
        ShelemDesignStudioDialog(
            strings = strings,
            initialDeck = deckSkin,
            initialTable = tableTheme,
            onDismiss = { showDesign = false },
            onApply = { skin, theme ->
                onDeckSkinChange(skin)
                onTableThemeChange(theme)
                showDesign = false
            },
        )
    }
    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            title = { Text(strings.leaveTable) },
            text = { Text(strings.leaveTableBody) },
            confirmButton = {
                TextButton(onClick = {
                    showExit = false
                    onExit()
                }) { Text(strings.leaveTable) }
            },
            dismissButton = {
                TextButton(onClick = { showExit = false }) { Text(strings.cancel) }
            },
        )
    }
}

@Composable
private fun ShelemMatchClosedScreen(
    strings: ShelemStringBundle,
    deckSkin: com.example.games.shelem.ui.theme.ShelemDeckSkin,
    tableTheme: com.example.games.shelem.ui.theme.ShelemTableTheme,
    onExit: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ShelemCarpetBackdrop(theme = tableTheme, modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                ShelemCardBack(skin = deckSkin, modifier = Modifier.width(82.dp))
                Spacer(Modifier.height(18.dp))
                Text(
                    text = strings.matchClosed,
                    color = Color(0xFFFFF3D8),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.matchClosedBody,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = onExit,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC99A44),
                        contentColor = Color(0xFF211307),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(strings.backToLobby, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun ShelemMatchTopBar(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    scoreLabel: String,
    scoreValue: String,
    onBack: () -> Unit,
    onRules: () -> Unit,
    onLog: () -> Unit,
    onScores: () -> Unit,
    onDesign: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xE6110609), Color(0x99110609)),
                ),
            )
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Filled.ArrowBack,
                contentDescription = strings.back,
                tint = Color(0xFFFFF1D4),
            )
        }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings.title,
                    color = Color(0xFFFFF3D8),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = strings.contractLine(
                        state.bidding?.highestBid ?: 0,
                        state.rules,
                    ).takeIf { (state.bidding?.highestBid ?: 0) > 0 } ?: strings.noBid,
                    color = Color(0xFFE4BD72).copy(alpha = 0.9f),
                    fontSize = 9.sp,
                    maxLines = 1,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
            Text(
                text = "${strings.round} ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase)} · ${strings.mazo}",
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 9.sp,
                maxLines = 1,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ShelemTableHeaderChip(
                label = scoreLabel,
                value = scoreValue,
                onClick = onScores,
            )
        }
        IconButton(onClick = onRules) {
            Icon(Icons.Filled.MenuBook, contentDescription = strings.rules, tint = Color(0xFFFFF1D4))
        }
        IconButton(onClick = onLog) {
            Icon(Icons.Filled.List, contentDescription = strings.history, tint = Color(0xFFFFF1D4))
        }
        IconButton(onClick = onDesign) {
            Icon(Icons.Filled.Style, contentDescription = strings.designStudio, tint = Color(0xFFE4BD72))
        }
    }
}

@Composable
private fun ShelemTrickStage(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    compact: Boolean,
    deckSkin: com.example.games.shelem.ui.theme.ShelemDeckSkin,
) {
    val trick = state.currentTrick ?: state.lastTrick
    val winningPlay = trick?.winnerSeat?.let { winner ->
        trick.plays.firstOrNull { it.seat == winner }
    } ?: trick?.let { ShelemBotHeuristics.winningPlayAmong(state, it.plays) }
    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (state.trumpSuit != null) {
                    "${strings.trump}: ${strings.suitName(state.trumpSuit)} ${state.trumpSuit.symbol}"
                } else {
                    strings.noTrumpYet
                },
                color = if (state.trumpSuit?.isRed == true) Color(0xFFFFB1AA) else Color(0xFFFFE6AA),
                fontSize = if (compact) 9.sp else 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            if (state.firstLeadPending) {
                Text(
                    text = strings.openingLead,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 8.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }

        if (trick == null || trick.plays.isEmpty()) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShelemCardBack(
                    skin = deckSkin,
                    modifier = Modifier.width(if (compact) 34.dp else 42.dp),
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (state.lastTrick != null) strings.lastTrick else strings.tableCenter,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        } else {
            val plays = trick.plays
            val count = plays.size
            val radiusX = if (compact) 74f else 116f
            val radiusY = if (compact) 40f else 62f
            plays.forEachIndexed { index, play ->
                val angle = -PI / 2 + (2 * PI * index / maxOf(count, 1)).toFloat()
                val x = cos(angle).toFloat() * radiusX
                val y = sin(angle).toFloat() * radiusY
                ShelemTrickCard(
                    card = play.card,
                    skin = deckSkin,
                    isPersian = strings.isPersian,
                    isWinning = winningPlay?.seat == play.seat && (state.currentTrick?.isComplete == true || state.lastTrick != null),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset(x = x.dp, y = y.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = strings.mazo,
                color = Color.White.copy(alpha = 0.38f),
                fontSize = 8.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            if (state.currentTrick != null) {
                Text(
                    text = strings.trickPoints + ": " + strings.digits(state.currentTrick.points.takeIf { it > 0 } ?: state.currentTrick.plays.sumOf { it.card.points } + 5),
                    color = Color(0xFFE4BD72).copy(alpha = 0.8f),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
    }
}

@Composable
private fun ShelemActionDeck(
    uiState: ShelemUiState,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewer: ShelemPlayer?,
    canAct: Boolean,
    currentPlayer: ShelemPlayer?,
    selectedDiscard: Set<String>,
    onToggleDiscard: (ShelemCard) -> Unit,
    onConfirmDiscard: () -> Unit,
    onDispatch: (ShelemAction) -> Unit,
) {
    val palette = ShelemCosmetics.tablePalette(uiState.tableTheme)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        color = Color(0xE612080B),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            when (state.phase) {
                ShelemPhase.BIDDING -> {
                    if (canAct && viewer != null && state.bidding?.currentSeat == viewer.seat) {
                        val bid = state.bidding
                        val step = state.rules.bidStep
                        val minBid = maxOf(
                            state.rules.minimumBid,
                            (bid?.highestBid ?: 0) + step,
                        )
                        val options = buildList {
                            add(minBid)
                            add(minBid + step * 2)
                            add(minBid + step * 4)
                            add(state.rules.maxBid)
                        }.distinct().filter { it <= state.rules.maxBid }
                        Text(
                            text = strings.bidHint,
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 8.sp,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            options.forEach { amount ->
                                ShelemGoldChip(
                                    label = strings.bidAction(amount),
                                    onClick = { onDispatch(ShelemAction.Bid(viewer.seat, amount)) },
                                )
                            }
                            ShelemGoldChip(
                                label = strings.pass,
                                muted = true,
                                onClick = { onDispatch(ShelemAction.Pass(viewer.seat)) },
                            )
                        }
                    } else {
                        ShelemWaitingLine(
                            strings = strings,
                            currentPlayer = currentPlayer,
                            text = if (state.bidding?.highestBid ?: 0 > 0) {
                                "${strings.highestBid}: ${strings.digits(state.bidding?.highestBid ?: 0)}"
                            } else {
                                strings.waitingForBid
                            },
                        )
                    }
                }

                ShelemPhase.PARTNER_SELECTION -> {
                    if (canAct && viewer != null && state.declarerSeat == viewer.seat) {
                        Text(
                            text = strings.partnerAskHint,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            state.partnerState?.let { partnerState ->
                                state.players
                                    .filter { it.seat != viewer.seat && partnerState.isEligible(it.seat) }
                                    .forEach { candidate ->
                                        val recommended = candidate.seat == state.bidding?.previousHighestBidderSeat ||
                                            candidate.seat == (viewer.seat + 1) % state.seatCount
                                        ShelemGoldChip(
                                            label = if (recommended) {
                                                "${candidate.name} · ${strings.recommended}"
                                            } else {
                                                candidate.name
                                            },
                                            muted = !recommended,
                                            onClick = {
                                                onDispatch(
                                                    ShelemAction.ProposePartner(viewer.seat, candidate.seat),
                                                )
                                            },
                                        )
                                    }
                            }
                            ShelemGoldChip(
                                label = strings.goSolo,
                                muted = true,
                                onClick = { onDispatch(ShelemAction.GoSolo(viewer.seat)) },
                            )
                        }
                    } else {
                        ShelemWaitingLine(strings = strings, currentPlayer = currentPlayer)
                    }
                }

                ShelemPhase.PARTNER_RESPONSE -> {
                    val pending = state.partnerState?.pendingCandidateSeat
                    if (canAct && viewer != null && pending == viewer.seat) {
                        Text(
                            text = strings.partnerAskHint,
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShelemGoldChip(
                                label = strings.accept,
                                onClick = { onDispatch(ShelemAction.RespondPartner(viewer.seat, true)) },
                            )
                            ShelemGoldChip(
                                label = strings.decline,
                                muted = true,
                                onClick = { onDispatch(ShelemAction.RespondPartner(viewer.seat, false)) },
                            )
                        }
                    } else {
                        ShelemWaitingLine(strings = strings, currentPlayer = currentPlayer)
                    }
                }

                ShelemPhase.WIDOW_DISCARD -> {
                    if (canAct && viewer != null) {
                        Text(
                            text = "${strings.chooseCardsToBury} · ${strings.selectedCount} ${strings.digits(selectedDiscard.size)}/${strings.digits(state.rules.widowSize)}",
                            color = Color(0xFFE4BD72),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ShelemGoldChip(
                                label = strings.burySelected,
                                enabled = selectedDiscard.size == state.rules.widowSize,
                                onClick = onConfirmDiscard,
                            )
                        }
                    } else {
                        ShelemWaitingLine(strings = strings, currentPlayer = currentPlayer)
                    }
                }

                ShelemPhase.SOLO_TRUMP -> {
                    if (canAct && viewer != null) {
                        Text(
                            text = strings.soloTrumpHint,
                            color = Color.White.copy(alpha = 0.58f),
                            fontSize = 8.sp,
                            lineHeight = 11.sp,
                            textAlign = TextAlign.Center,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ShelemSuit.entries.forEach { suit ->
                                ShelemGoldChip(
                                    label = "${suit.symbol} ${strings.suitName(suit)}",
                                    onClick = {
                                        onDispatch(ShelemAction.DeclareTrump(viewer.seat, suit))
                                    },
                                )
                            }
                        }
                    } else {
                        ShelemWaitingLine(strings = strings, currentPlayer = currentPlayer)
                    }
                }

                ShelemPhase.PLAYING -> {
                    val text = when {
                        canAct && state.firstLeadPending -> strings.openingLeadHint
                        canAct && state.currentTrick?.plays?.isNotEmpty() == true -> {
                            val lead = state.currentTrick?.leadSuit
                            if (lead != null) "${strings.followSuit}: ${strings.suitName(lead)} ${lead.symbol}"
                            else strings.freePlay
                        }
                        canAct -> strings.yourTurn
                        currentPlayer?.isBot == true -> strings.botThinking
                        else -> strings.waitingForOthers
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentPlayer?.isBot == true) {
                            ShelemThinkingDots()
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(
                            text = text,
                            color = if (canAct) Color(0xFFE4BD72) else Color.White.copy(alpha = 0.55f),
                            fontSize = 9.sp,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                ShelemPhase.HAND_SCORING,
                ShelemPhase.MATCH_OVER,
                -> {
                    Text(
                        text = strings.phaseLabel(state.phase),
                        color = Color(0xFFE4BD72),
                        fontSize = 10.sp,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
            }
        }
    }
}

@Composable
private fun ShelemHandShelf(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewer: ShelemPlayer,
    viewerHand: List<ShelemCard>,
    legalCards: Set<String>,
    selectedDiscard: Set<String>,
    canAct: Boolean,
    deckSkin: com.example.games.shelem.ui.theme.ShelemDeckSkin,
    onCardClick: (ShelemCard) -> Unit,
    onDiscardToggle: (ShelemCard) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xE611070A),
        tonalElevation = 0.dp,
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            Color(0xFFE4BD72).copy(alpha = 0.24f),
        ),
    ) {
        Column(Modifier.padding(top = 4.dp, bottom = 3.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "${viewer.name} · ${strings.hand}",
                        color = Color(0xFFFFF2D8),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Text(
                        text = "${strings.cards(viewerHand.size)} · ${strings.points(viewer.capturedCardPoints)}",
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 8.sp,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
                if (state.phase == ShelemPhase.WIDOW_DISCARD) {
                    Text(
                        text = "${strings.selectedCount}: ${strings.digits(selectedDiscard.size)}/${strings.digits(state.rules.widowSize)}",
                        color = Color(0xFFE4BD72),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                } else {
                    Text(
                        text = if (canAct) strings.yourTurn else strings.waiting,
                        color = if (canAct) Color(0xFF9FE0B4) else Color.White.copy(alpha = 0.4f),
                        fontSize = 9.sp,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
            }
            ShelemHandRow(
                cards = viewerHand,
                skin = deckSkin,
                isPersian = strings.isPersian,
                selectedIds = selectedDiscard,
                legalIds = if (state.phase == ShelemPhase.WIDOW_DISCARD) {
                    viewerHand.map { it.id }.toSet()
                } else {
                    legalCards
                },
                enabled = canAct,
                onCardClick = { card ->
                    if (state.phase == ShelemPhase.WIDOW_DISCARD) onDiscardToggle(card) else onCardClick(card)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                cardWidth = if (viewerHand.size > 14) 58.dp else if (viewerHand.size > 10) 64.dp else 68.dp,
                overlap = if (viewerHand.size > 14) 34.dp else 27.dp,
            )
        }
    }
}

@Composable
private fun ShelemWaitingLine(
    strings: ShelemStringBundle,
    currentPlayer: ShelemPlayer?,
    text: String? = null,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (currentPlayer?.isBot == true) {
            ShelemThinkingDots()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = text ?: if (currentPlayer != null) {
                "${strings.turnOf}: ${currentPlayer.name}"
            } else {
                strings.waitingForOthers
            },
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 9.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
    }
}

@Composable
private fun ShelemThinkingDots() {
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delayLocal(420)
            tick = (tick + 1) % 3
        }
    }
    Text(
        text = ".".repeat(tick + 1),
        color = Color(0xFFE4BD72),
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
    )
}

private suspend fun delayLocal(ms: Long) {
    kotlinx.coroutines.delay(ms)
}

@Composable
private fun ShelemGoldChip(
    label: String,
    onClick: () -> Unit,
    muted: Boolean = false,
    enabled: Boolean = true,
) {
    val isPersian = LocalAppStrings.current.isPersian
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (muted) Color.White.copy(alpha = 0.06f)
                else Color(0xFFC99A44).copy(alpha = if (enabled) 0.96f else 0.35f),
            )
            .border(
                0.8.dp,
                if (muted) Color.White.copy(alpha = 0.16f) else Color(0xFFFFE1A3).copy(alpha = 0.6f),
                RoundedCornerShape(10.dp),
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
    ) {
        Text(
            text = label,
            color = if (muted) Color(0xFFFFF1D4).copy(alpha = 0.82f) else Color(0xFF211307),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.bodyFont(isPersian),
        )
    }
}

@Composable
fun ShelemPrivacyCurtain(
    player: ShelemPlayer?,
    strings: ShelemStringBundle,
    onReady: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF20B0407)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF190B10))
                .border(1.2.dp, Color(0xFFE4BD72).copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "✦",
                color = Color(0xFFE4BD72),
                fontSize = 28.sp,
            )
            Text(
                text = strings.privacyCurtainTitle,
                color = Color(0xFFFFF3D8),
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = player?.name ?: strings.privacyCurtainNext,
                color = Color(0xFFE4BD72),
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = strings.privacyCurtainBody,
                color = Color.White.copy(alpha = 0.62f),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                textAlign = TextAlign.Center,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onReady,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFC99A44),
                    contentColor = Color(0xFF211307),
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = strings.privacyCurtainReady,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
    }
}

@Composable
fun ShelemHandScoringOverlay(
    summary: ShelemRoundSummary,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    isPersian: Boolean,
    isHost: Boolean,
    onNextHand: () -> Unit,
) {
    val palette = ShelemCosmetics.tablePalette(ShelemCosmetics.defaultTableTheme)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3080305)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1A0C11))
                .border(1.dp, Color(0xFFE4BD72).copy(alpha = 0.55f), RoundedCornerShape(24.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = strings.handScoring,
                color = Color(0xFFFFF3D8),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.displayFont(isPersian),
            )
            Text(
                text = "${strings.round} ${strings.digits(summary.roundNumber)} · ${strings.contractLine(summary.bid, state.rules)}",
                color = Color(0xFFE4BD72),
                fontSize = 10.sp,
                fontFamily = ShelemCosmetics.bodyFont(isPersian),
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    summary.slam && summary.contractMade -> strings.slam
                    summary.doubleNegative -> strings.doubleNegative
                    summary.contractMade -> strings.contractMade
                    else -> strings.contractFailed
                },
                color = when {
                    summary.contractMade -> Color(0xFF9FE0B4)
                    else -> Color(0xFFFF9C9C)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(isPersian),
            )
            Spacer(Modifier.height(10.dp))
            if (state.usesIndividualScores()) {
                state.players.forEach { player ->
                    val delta = summary.seatScoreDeltas.getOrElse(player.seat) { 0 }
                    val total = summary.cumulativeSeatScores.getOrElse(player.seat) { 0 }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = player.name,
                            color = if (player.seat == summary.declarerSeat) {
                                Color(0xFFE4BD72)
                            } else {
                                Color.White.copy(alpha = 0.65f)
                            },
                            fontSize = 10.sp,
                            fontFamily = ShelemCosmetics.bodyFont(isPersian),
                        )
                        Text(
                            text = "${if (delta >= 0) "+" else ""}${strings.digits(delta)}  ·  ${strings.digits(total)}",
                            color = if (delta >= 0) Color(0xFF9FE0B4) else Color(0xFFFF9C9C),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(false),
                        )
                    }
                }
            } else {
                SheetScoreRow(strings, summary, 0, state)
                Spacer(Modifier.height(4.dp))
                SheetScoreRow(strings, summary, 1, state)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.cumulative,
                        color = Color.White.copy(alpha = 0.5f),
                        fontSize = 9.sp,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    )
                    Text(
                        text = "${strings.digits(summary.cumulativeScores.getOrElse(0) { 0 })} – ${strings.digits(summary.cumulativeScores.getOrElse(1) { 0 })}",
                        color = Color(0xFFE4BD72),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            if (isHost) {
                Button(
                    onClick = onNextHand,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC99A44),
                        contentColor = Color(0xFF211307),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = strings.nextHand,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    )
                }
            } else {
                Text(
                    text = strings.onlineWaiting,
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp,
                    fontFamily = ShelemCosmetics.bodyFont(isPersian),
                )
            }
        }
    }
}

@Composable
private fun SheetScoreRow(
    strings: ShelemStringBundle,
    summary: ShelemRoundSummary,
    team: Int,
    state: ShelemMatchState,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (team == summary.declaringTeam) Color(0xFFE4BD72).copy(alpha = 0.10f)
                else Color.White.copy(alpha = 0.04f),
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column {
            Text(
                text = if (team == summary.declaringTeam) strings.declaringTeam else strings.defendingTeam,
                color = if (team == summary.declaringTeam) Color(0xFFE4BD72) else Color.White.copy(alpha = 0.7f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Text(
                text = "${strings.cardPoints}: ${strings.digits(summary.teamCardPoints.getOrElse(team) { 0 })} · ${strings.tricks(summary.teamTrickCounts.getOrElse(team) { 0 })}",
                color = Color.White.copy(alpha = 0.45f),
                fontSize = 8.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (summary.teamScoreDelta.getOrElse(team) { 0 } >= 0) "+" else ""}${strings.digits(summary.teamScoreDelta.getOrElse(team) { 0 })}",
                color = if (summary.teamScoreDelta.getOrElse(team) { 0 } >= 0) Color(0xFF9FE0B4) else Color(0xFFFF9C9C),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(false),
            )
            Text(
                text = "${strings.total}: ${strings.digits(summary.cumulativeScores.getOrElse(team) { 0 })}",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 8.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
    }
}

@Composable
private fun ShelemMatchOverOverlay(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onNewMatch: () -> Unit,
    onExit: () -> Unit,
) {
    val winner = state.winnerTeam
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE6080305)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Column(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xFF1A0C11))
                .border(1.2.dp, Color(0xFFE4BD72).copy(alpha = 0.7f), RoundedCornerShape(26.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "✦",
                color = Color(0xFFE4BD72),
                fontSize = 30.sp,
            )
            Text(
                text = strings.matchOver,
                color = Color(0xFFFFF3D8),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
            )
            Spacer(Modifier.height(6.dp))
            val winnerName = state.winnerSeat?.let { state.playerAt(it)?.name }
                ?: winner?.let { team -> state.players.firstOrNull { it.teamId == team }?.name }
            Text(
                text = if (winnerName != null) {
                    "$winnerName ${strings.teamWins}"
                } else {
                    strings.targetReached
                },
                color = Color(0xFFE4BD72),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Spacer(Modifier.height(10.dp))
            if (state.usesIndividualScores()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    state.players.sortedByDescending { state.seatScore(it.seat) }.forEach { player ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = player.name,
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 10.sp,
                                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                            )
                            Text(
                                text = strings.digits(state.seatScore(player.seat)),
                                color = Color(0xFFE4BD72),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = ShelemCosmetics.bodyFont(false),
                            )
                        }
                    }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    TeamFinalScore(strings, state, 0)
                    TeamFinalScore(strings, state, 1)
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onNewMatch,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFC99A44),
                        contentColor = Color(0xFF211307),
                    ),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(strings.playAgain, fontWeight = FontWeight.Bold)
                }
                TextButton(onClick = onExit) {
                    Text(strings.backToLobby, color = Color.White.copy(alpha = 0.75f))
                }
            }
        }
    }
}

@Composable
private fun TeamFinalScore(
    strings: ShelemStringBundle,
    state: ShelemMatchState,
    team: Int,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (team == state.declaringTeam) strings.declaringTeam else strings.defendingTeam,
            color = Color.White.copy(alpha = 0.5f),
            fontSize = 9.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
        Text(
            text = strings.digits(state.teamScores.getOrElse(team) { 0 }),
            color = Color(0xFFE4BD72),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = ShelemCosmetics.displayFont(false),
        )
    }
}

@Composable
fun ShelemRulesDialog(
    strings: ShelemStringBundle,
    rules: com.example.games.shelem.model.ShelemRules,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1A0C11),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MenuBook, contentDescription = null, tint = Color(0xFFE4BD72))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.rules,
                        color = Color(0xFFFFF3D8),
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White.copy(alpha = 0.7f))
                    }
                }
                Text(
                    text = strings.rulesIntro,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(12.dp))
                strings.rulesSections(rules).forEach { (title, body) ->
                    Text(
                        text = title,
                        color = Color(0xFFE4BD72),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.62f),
                        fontSize = 9.sp,
                        lineHeight = 14.sp,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.scoreSummaryLine(rules),
                    color = Color(0xFFE4BD72),
                    fontSize = 9.sp,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
        }
    }
}

@Composable
fun ShelemLogDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1A0C11),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.List, contentDescription = null, tint = Color(0xFFE4BD72))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.history,
                        color = Color(0xFFFFF3D8),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White.copy(alpha = 0.7f))
                    }
                }
                Column(
                    modifier = Modifier
                        .height(380.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    state.log.takeLast(60).reversed().forEach { entry ->
                        Text(
                            text = formatLogEntry(entry, state, strings),
                            color = Color.White.copy(alpha = 0.68f),
                            fontSize = 9.sp,
                            lineHeight = 14.sp,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ShelemScoresDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewerSeat: Int? = null,
    onDismiss: () -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF1A0C11),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = Color(0xFFE4BD72))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.scoreboard,
                        color = Color(0xFFFFF3D8),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                    )
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = strings.close, tint = Color.White.copy(alpha = 0.7f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                ShelemMiniScoreRow(
                    label = strings.targetScore,
                    value = strings.digits(state.rules.targetScore),
                )
                Spacer(Modifier.height(6.dp))
                if (state.usesIndividualScores()) {
                    state.players.sortedByDescending { state.seatScore(it.seat) }.forEach { player ->
                        ShelemMiniScoreRow(
                            label = player.name,
                            value = "${strings.digits(state.seatScore(player.seat))} · ${strings.points(state.capturedCardPointsVisibleTo(player.seat, viewerSeat))}",
                            accent = if (player.seat == state.declarerSeat) Color(0xFFFFE1A3) else Color.White.copy(alpha = 0.8f),
                        )
                    }
                } else {
                    state.players.groupBy { it.teamId }.forEach { (team, players) ->
                        Text(
                            text = if (team == state.declaringTeam) strings.declaringTeam else strings.defendingTeam,
                            color = Color(0xFFE4BD72),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                        players.forEach { player ->
                            ShelemMiniScoreRow(
                                label = player.name,
                                value = "${strings.points(state.capturedCardPointsVisibleTo(player.seat, viewerSeat))} · ${strings.tricks(state.totalTricksCaptured(team))}",
                                accent = if (player.seat == state.declarerSeat) Color(0xFFFFE1A3) else Color.White.copy(alpha = 0.8f),
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                    }
                }
                if (state.lastRoundSummary != null) {
                    Text(
                        text = if (state.usesIndividualScores()) {
                            "${strings.scoreboard}: ${state.seatScores.joinToString(" · ") { strings.digits(it) }}"
                        } else {
                            "${strings.total}: ${strings.digits(state.teamScores.getOrElse(0) { 0 })} – ${strings.digits(state.teamScores.getOrElse(1) { 0 })}"
                        },
                        color = Color(0xFFFFF3D8),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                }
            }
        }
    }
}

private fun canViewerAct(uiState: ShelemUiState, state: ShelemMatchState): Boolean {
    if (uiState.privacyCurtainSeat != null) return false
    val viewerSeat = uiState.viewingSeat ?: return false
    val player = state.playerAt(viewerSeat) ?: return false
    return state.currentSeat == viewerSeat && !player.isBot
}

private fun relativeSeat(seat: Int, viewerSeat: Int, seatCount: Int): Int =
    if (seatCount <= 0) 0 else (seat - viewerSeat + seatCount) % seatCount

private fun seatAlignment(relative: Int, seatCount: Int): Alignment = when (seatCount) {
    3 -> when (relative) {
        1 -> Alignment.TopEnd
        else -> Alignment.TopStart
    }
    4 -> when (relative) {
        1 -> Alignment.CenterEnd
        2 -> Alignment.TopCenter
        else -> Alignment.CenterStart
    }
    5 -> when (relative) {
        1 -> Alignment.CenterEnd
        2 -> Alignment.TopEnd
        3 -> Alignment.TopStart
        else -> Alignment.CenterStart
    }
    else -> Alignment.TopCenter
}

private fun formatLogEntry(
    entry: ShelemLogEntry,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
): String {
    val who = entry.seat?.let { state.playerAt(it)?.name } ?: "—"
    val target = entry.targetSeat?.let { state.playerAt(it)?.name }
    val card = entry.cardId?.let { ShelemCard.fromId(it)?.let { c -> "${c.displayRankEn}${c.suit?.symbol.orEmpty()}" } }
    return when (entry.kind) {
        ShelemLogKind.BID -> "$who · ${strings.bidAction(entry.amount ?: 0)}"
        ShelemLogKind.PASS -> "$who · ${strings.pass}"
        ShelemLogKind.DECLARER -> "$who · ${strings.declarer} (${strings.contractLine(entry.amount ?: 0, state.rules)})"
        ShelemLogKind.PARTNER_ASK -> "$who → $target · ${strings.partner}"
        ShelemLogKind.PARTNER_ACCEPT -> "$who · ${strings.partnerAccepted}"
        ShelemLogKind.PARTNER_DECLINE -> "$who · ${strings.partnerDeclined}"
        ShelemLogKind.SOLO -> "$who · ${strings.solo}"
        ShelemLogKind.DISCARD -> "$who · ${strings.buried} ${strings.digits(entry.amount ?: 0)}"
        ShelemLogKind.TRUMP_DECLARED -> "$who · ${strings.trump}: ${entry.suit?.let(strings::suitName).orEmpty()} ${entry.suit?.symbol.orEmpty()}"
        ShelemLogKind.FORCED_REVEAL -> "$who · ${strings.singletonReveal}: $card"
        ShelemLogKind.CARD_PLAYED -> "$who · $card"
        ShelemLogKind.TRICK_WON -> "$who · ${strings.wonBy} ${strings.points(entry.amount ?: 0)}"
        ShelemLogKind.HAND_SCORING -> "$who · ${strings.handScoring}"
        ShelemLogKind.MATCH_OVER -> {
            val winnerName = state.winnerSeat?.let { state.playerAt(it)?.name }
                ?: state.winnerTeam?.let { team -> state.players.firstOrNull { it.teamId == team }?.name }
                ?: ""
            "${strings.matchOver} · $winnerName"
        }
        ShelemLogKind.DEAL -> "${strings.round} ${strings.digits(state.roundNumber)} · ${strings.cards(entry.amount ?: 0)}"
        ShelemLogKind.REDEAL -> strings.allPassRedeal
    }
}
