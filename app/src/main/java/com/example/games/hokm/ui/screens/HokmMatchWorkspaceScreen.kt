package com.example.games.hokm.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Scoreboard
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.HokmPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ShelemPalette
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.core.ui.GuildTopHudDivider
import com.example.core.ui.GuildTopHudIconButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.HostLeaveOrTerminateDialog
import com.example.core.ui.LeaveTableConfirmDialog
import com.example.games.hokm.engine.HokmAction
import com.example.games.hokm.engine.HokmEngine
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlayMode
import com.example.games.hokm.ui.HokmStringBundle
import com.example.games.hokm.ui.components.HokmDeckStudioDialog
import com.example.games.hokm.ui.components.HokmFloatingActionDock
import com.example.games.hokm.ui.components.HokmHandSummaryDialog
import com.example.games.hokm.ui.components.HokmLastTrickDialog
import com.example.games.hokm.ui.components.HokmMatchOverDialog
import com.example.games.hokm.ui.components.HokmPrivacyHandoverOverlay
import com.example.games.hokm.ui.components.HokmRoundTableStage
import com.example.games.hokm.ui.components.HokmRulesCodexDialog
import com.example.games.hokm.ui.components.HokmSapphireCarpetBackdrop
import com.example.games.hokm.ui.components.HokmScoreRibbon
import com.example.games.hokm.ui.components.HokmScoreboardDialog
import com.example.games.hokm.ui.components.HokmScoreboardTab
import com.example.games.hokm.ui.components.toRenderCard
import com.example.games.hokm.ui.components.toShelemSuit
import com.example.games.hokm.viewmodel.HokmDramaticCueKind
import com.example.games.hokm.viewmodel.HokmUiState
import com.example.games.shelem.ui.components.CardSwipePhysics
import com.example.games.shelem.ui.components.CardThrowFlightOverlay
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.ShelemFannedHand
import com.example.games.shelem.ui.components.rememberCardThrowFlightCoordinator
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

/**
 * Primary Royal Sapphire & Gold Persian Carpet tabletop workspace for 4-player Hokm.
 *
 * Ergonomic & Static Layout Guarantees:
 * - Full-screen uninterrupted Royal Sapphire Persian carpet backdrop (zero center circle).
 * - Fixed, state-invariant [HokmRoundTableStage] bounds derived purely from viewport height
 *   so Ace-draw, 5-card Hokm declaration, 13-card 2-row hand, 9-card 1-row hand, 7-0 Baam
 *   choice, and 0 cards left NEVER stretch or shift the table.
 * - Opaque royal court playing cards with bold gold legal highlight (zero alpha dimming).
 * - Smooth spring-animated auto-sort & adaptive two-row hand (> 9 cards).
 */
@Composable
fun HokmMatchWorkspaceScreen(
    uiState: HokmUiState,
    soundEnabled: Boolean,
    isCurrentUserHost: Boolean,
    roomChatState: RoomChatUiState,
    currentUid: String,
    onToggleSound: () -> Unit,
    onDispatchAction: (HokmAction) -> Unit,
    onDismissPrivacyCurtain: () -> Unit,
    onSelectDeckSkin: (ShelemDeckSkin) -> Unit,
    onClearError: () -> Unit,
    onClearBanner: () -> Unit,
    onClearDramaticCue: () -> Unit = {},
    onSendRoomChat: (String) -> Unit,
    onClearRoomChatError: () -> Unit,
    onMarkRoomChatRead: () -> Unit,
    onRestartLocalMatch: () -> Unit,
    onLeaveTable: () -> Unit,
    onTerminateHostMatch: () -> Unit,
    onLeaveKeepOpen: (() -> Unit)? = null,
) {
    GameImmersiveFullscreenEffect()
    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { HokmStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()

    val state = uiState.matchState
    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HokmPalette.SapphireCarpetBase),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ShelemPalette.FiligreeGold)
        }
        return
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showScoreboardDialog by remember { mutableStateOf(false) }
    var scoreboardInitialTab by remember { mutableStateOf(HokmScoreboardTab.STANDINGS) }
    var showLastTrickDialog by remember { mutableStateOf(false) }
    var showDeckStudioDialog by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val viewerSeat = uiState.viewingSeat ?: 0
    val viewerPlayer = state.playerAt(viewerSeat)
    val isAuthoritative = when (state.mode) {
        HokmPlayMode.PASS_AND_PLAY -> true
        HokmPlayMode.NEARBY, HokmPlayMode.ONLINE -> isCurrentUserHost
    }

    val canAct = remember(state, viewerSeat, uiState.privacyCurtainSeat, uiState.heldCompletedTrick) {
        if (uiState.privacyCurtainSeat != null || uiState.heldCompletedTrick != null) {
            false
        } else if (viewerPlayer == null || viewerPlayer.effectiveIsBot) {
            false
        } else {
            when (state.phase) {
                HokmPhase.TRUMP_SELECTION -> state.hakemSeat == viewerSeat
                HokmPhase.PLAYING -> state.currentSeat == viewerSeat
                HokmPhase.BAAM_DECISION -> {
                    val decisionSeat = state.baamDecisionSeat ?: state.currentSeat
                    viewerSeat == decisionSeat || (state.mode != HokmPlayMode.PASS_AND_PLAY && viewerSeat % 2 == decisionSeat % 2)
                }
                else -> false
            }
        }
    }

    var raisedCardId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.roundNumber, state.phase, viewerSeat, state.currentTrick?.plays?.size) {
        raisedCardId = null
    }

    LaunchedEffect(uiState.lastErrorEn, uiState.lastErrorFa) {
        if (uiState.lastErrorEn != null || uiState.lastErrorFa != null) {
            delay(3600L)
            onClearError()
        }
    }
    LaunchedEffect(uiState.bannerEn, uiState.bannerFa) {
        if (uiState.bannerEn != null || uiState.bannerFa != null) {
            delay(3000L)
            onClearBanner()
        }
    }
    LaunchedEffect(uiState.dramaticCue?.id) {
        val cue = uiState.dramaticCue ?: return@LaunchedEffect
        if (cue.kind == HokmDramaticCueKind.HAKEM_KOTI || cue.kind == HokmDramaticCueKind.FAILED_BAAM) {
            haptics.tradeRejected()
        } else {
            haptics.cardTap()
        }
        delay(2900L)
        onClearDramaticCue()
    }

    BackHandler {
        when {
            showMenuSheet -> showMenuSheet = false
            showRulesDialog -> showRulesDialog = false
            showScoreboardDialog -> showScoreboardDialog = false
            showLastTrickDialog -> showLastTrickDialog = false
            showDeckStudioDialog -> showDeckStudioDialog = false
            showRoomChat -> showRoomChat = false
            else -> showLeaveConfirm = true
        }
    }

    val legalCardIds = remember(state, viewerSeat, canAct) {
        if (state.phase == HokmPhase.PLAYING && canAct) {
            HokmEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
        }
    }

    val viewerHand = remember(viewerPlayer?.hand, state.trumpMode) {
        viewerPlayer?.sortedHand(state.trumpMode).orEmpty()
    }
    val renderHand = remember(viewerHand) {
        viewerHand.map { it.toRenderCard() }
    }
    val raisedCard = remember(viewerHand, raisedCardId) {
        raisedCardId?.let { id -> viewerHand.firstOrNull { it.id == id } }
    }
    val canInteractWithHand = state.phase == HokmPhase.PLAYING && canAct

    val modeBadgeLabel = when (state.mode) {
        HokmPlayMode.PASS_AND_PLAY -> if (strings.isPersian) "نوبتی" else "Pass & Play"
        HokmPlayMode.NEARBY -> if (strings.isPersian) "نزدیک" else "Nearby"
        HokmPlayMode.ONLINE -> if (strings.isPersian) "آنلاین" else "Online"
    }
    val showOnlineChat = state.mode == HokmPlayMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank()

    HokmSapphireCarpetBackdrop(
        modifier = Modifier.testTag("hokm_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Unified Chinatown-Style GuildHall Top HUD Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MahoganyInk,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    ChinatownPalette.Mahogany_FF261A17,
                                    MahoganyInk,
                                ),
                            ),
                        )
                        .statusBarsPadding(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                            .padding(horizontal = 6.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        GuildTopHudIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = if (strings.isPersian) "خروج از میز" else "Leave Table",
                            onClick = { showLeaveConfirm = true },
                            testTag = "hokm_hud_back_btn",
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = strings.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (uiState.botThinking) {
                                    Icon(
                                        imageVector = Icons.Default.SmartToy,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                            Text(
                                text = if (strings.isPersian) {
                                    "دست ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase)}"
                                } else {
                                    "Hand ${state.roundNumber} · ${strings.phaseLabel(state.phase)}"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        GuildTopHudDivider()

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (state.lastTrick != null) {
                                GuildTopHudIconButton(
                                    icon = Icons.Default.History,
                                    contentDescription = if (strings.isPersian) "دست قبل" else "Last Trick",
                                    onClick = { showLastTrickDialog = true },
                                    testTag = "hokm_hud_last_trick_btn",
                                )
                            }
                            if (showOnlineChat) {
                                GuildTopHudIconButton(
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = if (strings.isPersian) "چت اتاق" else "Room Chat",
                                    onClick = {
                                        onMarkRoomChatRead()
                                        showRoomChat = true
                                    },
                                    badgeText = if (roomChatState.unreadCount > 0) strings.digits(roomChatState.unreadCount.coerceAtMost(99)) else null,
                                    testTag = "hokm_hud_chat_btn",
                                )
                            }
                            GuildTopHudIconButton(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = if (strings.isPersian) "قوانین بازی" else "Rules",
                                onClick = { showRulesDialog = true },
                                testTag = "hokm_hud_rules_btn",
                            )
                            GuildTopHudIconButton(
                                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (strings.isPersian) "صدا" else "Sound",
                                iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                onClick = onToggleSound,
                                testTag = "hokm_hud_sound_btn",
                            )
                            GuildTopHudMenuButton(
                                onClick = { showMenuSheet = true },
                                size = 34.dp,
                                badgeCount = if (showOnlineChat) roomChatState.unreadCount else 0,
                                tint = BurnishedGoldBright,
                                containerColor = ChinatownPalette.Mahogany_FF2A1D19,
                                testTag = "guild_match_menu_btn",
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.2.dp)
                            .background(BurnishedGold.copy(alpha = 0.62f)),
                    )
                }
            }

            // 2. Full-Carpet Playfield: Static Non-Stretching Table Stage + Layered Top & Bottom HUD
            val flightCoordinator = rememberCardThrowFlightCoordinator()
            val playfieldDensity = LocalDensity.current.density
            CompositionLocalProvider(LocalCardThrowCoordinator provides flightCoordinator) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                val compactHeight = maxHeight < 620.dp
                val staticTopInset = if (compactHeight) 74.dp else 88.dp
                val staticBottomInset = (maxHeight * 0.35f).coerceIn(192.dp, 274.dp)

                // Static Open-Carpet Table Stage (NEVER resizes across phases or card counts)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = staticTopInset, bottom = staticBottomInset),
                    contentAlignment = Alignment.Center,
                ) {
                    HokmRoundTableStage(
                        state = state,
                        viewerSeat = viewerSeat,
                        deckSkin = uiState.deckSkin,
                        strings = strings,
                        heldCompletedTrick = uiState.heldCompletedTrick,
                        trickSweepActive = uiState.trickSweepActive,
                        dramaticCue = uiState.dramaticCue,
                        onDismissDramaticCue = onClearDramaticCue,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Pinned Score, Declared Hokm & Live Trick Tally Ribbon
                HokmScoreRibbon(
                    state = state,
                    strings = strings,
                    onOpenScoreboard = {
                        scoreboardInitialTab = HokmScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(30f),
                )

                // Floating Error / Banner Toast
                val errorText = if (strings.isPersian) uiState.lastErrorFa else uiState.lastErrorEn
                val bannerText = if (strings.isPersian) uiState.bannerFa else uiState.bannerEn
                val toastText = errorText ?: bannerText
                val isError = errorText != null

                androidx.compose.animation.AnimatedVisibility(
                    visible = !toastText.isNullOrBlank(),
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = staticTopInset + 4.dp)
                        .zIndex(35f),
                ) {
                    Surface(
                        onClick = { if (isError) onClearError() else onClearBanner() },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isError) ShelemPalette.DoubleNegDanger else HokmPalette.HudPillDark,
                        border = BorderStroke(
                            1.dp,
                            if (isError) IvoryCardSurface.copy(alpha = 0.6f) else ShelemPalette.FiligreeGoldBright,
                        ),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .testTag("hokm_status_toast"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = toastText.orEmpty(),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = IvoryCardSurface.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                }

                // Bottom Player Console (Floating Action Dock + Identity Strip + Fanned Two-Row/One-Row Hand)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .zIndex(32f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HokmFloatingActionDock(
                        state = state,
                        viewerSeat = viewerSeat,
                        canAct = canAct,
                        isAuthoritative = isAuthoritative,
                        raisedCard = raisedCard,
                        onConfirmHakemDraw = { onDispatchAction(HokmAction.ConfirmHakemDraw) },
                        onDeclareTrump = { mode ->
                            onDispatchAction(HokmAction.DeclareTrump(seat = viewerSeat, mode = mode))
                        },
                        onDecideBaam = { pushForBaam ->
                            onDispatchAction(HokmAction.DecideBaam(seat = viewerSeat, pushForBaam = pushForBaam))
                        },
                        onPlayRaisedCard = { cardId ->
                            flightCoordinator.launchCardFromHand(
                                cardId = cardId,
                                velocityYPxPerSec = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * playfieldDensity,
                            )
                            onDispatchAction(HokmAction.PlayCard(seat = viewerSeat, cardId = cardId))
                            raisedCardId = null
                        },
                        strings = strings,
                    )

                    if (viewerPlayer != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = viewerPlayer.name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (canAct) ShelemPalette.LegalGlowGold else IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.hakemSeat == viewerSeat) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = HokmPalette.HakemCrownGold.copy(alpha = 0.20f),
                                        border = BorderStroke(1.dp, HokmPalette.HakemCrownGold),
                                    ) {
                                        Text(
                                            text = "★ ${strings.hakem}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = HokmPalette.HakemCrownGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }

                            val turnHint = when {
                                state.phase == HokmPhase.TRUMP_SELECTION && canAct ->
                                    if (strings.isPersian) "خال حکم را از روی ۵ کارت انتخاب کنید" else "Choose Hokm from your 5 cards"
                                state.phase == HokmPhase.BAAM_DECISION && canAct ->
                                    if (strings.isPersian) "کُت را بگیرید یا برای بام ادامه دهید" else "Take Kot or push for Baam"
                                state.phase == HokmPhase.PLAYING && canAct ->
                                    if (strings.isPersian) "لمس دوباره یا کشیدن به بالا" else "Tap twice or swipe up"
                                else ->
                                    if (strings.isPersian) "${strings.digits(viewerHand.size)} کارت" else "${viewerHand.size} cards"
                            }
                            Text(
                                text = turnHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.88f),
                            )
                        }

                        ShelemFannedHand(
                            cards = renderHand,
                            legalCardIds = legalCardIds,
                            selectedBuryIds = emptySet(),
                            raisedCardId = raisedCardId,
                            trumpSuit = state.trumpMode?.suit?.toShelemSuit(),
                            deckSkin = uiState.deckSkin,
                            isPersian = strings.isPersian,
                            isBuryMode = false,
                            canInteract = canInteractWithHand,
                            onRaiseCard = { raisedCardId = it },
                            onPlayCard = { cardId ->
                                onDispatchAction(HokmAction.PlayCard(seat = viewerSeat, cardId = cardId))
                                raisedCardId = null
                            },
                            onToggleBuryCard = {},
                        )
                    }
                }

                // Non-clipping top-Z GPU card flight overlay bridging hand/dock to felt
                CardThrowFlightOverlay(
                    coordinator = flightCoordinator,
                    deckSkin = uiState.deckSkin,
                    isPersian = strings.isPersian,
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(38f),
                )
            }
            }
        }
    }

    // ─── Unified In-Game Menu Sheet ──────────────────────────────────────────
    if (showMenuSheet) {
        val gameTools = buildList {
            add(
                GuildMenuActionItem(
                    id = "hokm_scoreboard",
                    title = strings.scoreboard,
                    subtitle = if (strings.isPersian) "امتیاز تیم‌ها و قوانین کُت و بام" else "Team standings & Kot / Baam scoring",
                    icon = Icons.Default.Scoreboard,
                    accent = BurnishedGold,
                    testTag = "hokm_menu_scoreboard_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HokmScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "hokm_past_rounds",
                    title = if (strings.isPersian) "تاریخچه دورهای گذشته" else "Past Rounds Log",
                    subtitle = if (strings.isPersian) {
                        "${strings.digits(state.roundHistory.size)} دور ثبت‌شده · حاکم، حکم و نتیجه کُت/بام"
                    } else {
                        "${state.roundHistory.size} completed round(s) · Hakem, Hokm & Kot/Baam log"
                    },
                    icon = Icons.Default.History,
                    accent = BurnishedGoldBright,
                    testTag = "hokm_menu_past_rounds_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HokmScoreboardTab.PAST_ROUNDS
                        showScoreboardDialog = true
                    },
                ),
            )
            if (state.lastTrick != null) {
                add(
                    GuildMenuActionItem(
                        id = "hokm_last_trick",
                        title = if (strings.isPersian) "مشاهده دست قبلی" else "Inspect Last Trick",
                        subtitle = if (strings.isPersian) "کارت‌های بازی‌شده در دور پیشین" else "Review cards played in the previous trick",
                        icon = Icons.Default.History,
                        accent = ImperialJade,
                        testTag = "hokm_menu_last_trick_btn",
                        onClick = {
                            showMenuSheet = false
                            showLastTrickDialog = true
                        },
                    ),
                )
            }
            add(
                GuildMenuActionItem(
                    id = "hokm_deck_studio",
                    title = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
                    subtitle = uiState.deckSkin.title(strings.isPersian),
                    icon = Icons.Default.Palette,
                    accent = BurnishedGoldBright,
                    testTag = "hokm_menu_deck_studio_btn",
                    onClick = {
                        showMenuSheet = false
                        showDeckStudioDialog = true
                    },
                ),
            )
            if (isAuthoritative && state.phase == HokmPhase.HAND_SUMMARY) {
                add(
                    GuildMenuActionItem(
                        id = "hokm_next_hand",
                        title = if (strings.isPersian) "پخش دست بعدی" else "Deal Next Hand",
                        subtitle = if (strings.isPersian) "شروع دست جدید با امتیاز فعلی" else "Advance to the next hand",
                        icon = Icons.Default.PlayArrow,
                        accent = ImperialJade,
                        testTag = "hokm_menu_next_hand_btn",
                        onClick = {
                            showMenuSheet = false
                            onDispatchAction(HokmAction.NextHand)
                        },
                    ),
                )
            }
        }

        GuildInGameMenuSheet(
            gameTitle = strings.title,
            statusLabel = if (strings.isPersian) {
                "دست ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase)}"
            } else {
                "Hand ${state.roundNumber} · ${strings.phaseLabel(state.phase)}"
            },
            modeLabel = modeBadgeLabel,
            soundEnabled = soundEnabled,
            onToggleSound = onToggleSound,
            onOpenRules = { showRulesDialog = true },
            onLeaveTable = { showLeaveConfirm = true },
            onDismiss = { showMenuSheet = false },
            showRoomChat = showOnlineChat,
            unreadChatCount = roomChatState.unreadCount,
            onOpenRoomChat = {
                onMarkRoomChatRead()
                showRoomChat = true
            },
            gameActions = gameTools,
        )
    }

    // ─── Modals & Phase Overlays ─────────────────────────────────────────────
    if (showScoreboardDialog) {
        HokmScoreboardDialog(
            state = state,
            strings = strings,
            initialTab = scoreboardInitialTab,
            onDismiss = { showScoreboardDialog = false },
            viewerSeat = viewerSeat,
            deckSkin = uiState.deckSkin,
        )
    }

    val lastTrick = state.lastTrick
    if (showLastTrickDialog && lastTrick != null) {
        HokmLastTrickDialog(
            state = state,
            lastTrick = lastTrick,
            deckSkin = uiState.deckSkin,
            strings = strings,
            onDismiss = { showLastTrickDialog = false },
            viewerSeat = viewerSeat,
        )
    }

    if (showDeckStudioDialog) {
        HokmDeckStudioDialog(
            selectedDeck = uiState.deckSkin,
            strings = strings,
            onSelectDeck = onSelectDeckSkin,
            onDismiss = { showDeckStudioDialog = false },
        )
    }

    if (showRulesDialog) {
        HokmRulesCodexDialog(
            strings = strings,
            onDismiss = { showRulesDialog = false },
        )
    }

    if (showRoomChat && !uiState.activeOnlineRoomCode.isNullOrBlank()) {
        RoomChatModalSheet(
            roomCode = uiState.activeOnlineRoomCode,
            currentUid = currentUid,
            chatState = roomChatState,
            onSendMessage = onSendRoomChat,
            onClearError = onClearRoomChatError,
            onDismiss = { showRoomChat = false },
        )
    }

    val curtainSeat = uiState.privacyCurtainSeat
    if (curtainSeat != null) {
        state.playerAt(curtainSeat)?.let { handoverPlayer ->
            HokmPrivacyHandoverOverlay(
                player = handoverPlayer,
                strings = strings,
                onRevealHand = onDismissPrivacyCurtain,
            )
        }
    }

    if (state.phase == HokmPhase.HAND_SUMMARY &&
        state.lastRoundSummary != null &&
        curtainSeat == null &&
        uiState.heldCompletedTrick == null
    ) {
        HokmHandSummaryDialog(
            state = state,
            summary = state.lastRoundSummary,
            canAdvance = isAuthoritative,
            strings = strings,
            onDealNextHand = { onDispatchAction(HokmAction.NextHand) },
        )
    }

    if (state.phase == HokmPhase.MATCH_OVER && uiState.heldCompletedTrick == null) {
        HokmMatchOverDialog(
            state = state,
            strings = strings,
            onPlayAgain = if (state.mode == HokmPlayMode.PASS_AND_PLAY) onRestartLocalMatch else null,
            onReturnToHall = onLeaveTable,
        )
    }

    if (showLeaveConfirm) {
        if ((state.mode == HokmPlayMode.ONLINE || state.mode == HokmPlayMode.NEARBY) && isCurrentUserHost) {
            HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = state.mode == HokmPlayMode.ONLINE,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch()
                },
                onLeaveKeepOpen = if (state.mode == HokmPlayMode.ONLINE && onLeaveKeepOpen != null) {
                    {
                        showLeaveConfirm = false
                        onLeaveKeepOpen()
                    }
                } else {
                    null
                },
                onStay = { showLeaveConfirm = false },
            )
        } else {
            LeaveTableConfirmDialog(
                title = if (strings.isPersian) "خروج از میز حُکم؟" else "Leave Hokm Table?",
                body = if (state.mode == HokmPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "وضعیت دست فعلی برای ادامه بعدی ذخیره می‌شود." else "Your current hand progress is saved so you can resume anytime."
                } else {
                    if (strings.isPersian) "با خروج از میز، صندلی شما پس از مهلت بازگشت به ربات هوشمند سپرده می‌شود." else "Leaving will hand your seat to a Smart Bot after the reconnect grace window."
                },
                leaveLabel = if (strings.isPersian) "خروج از میز" else "Leave Table",
                stayLabel = if (strings.isPersian) "ادامه بازی" else "Keep Playing",
                onLeave = {
                    showLeaveConfirm = false
                    onLeaveTable()
                },
                onStay = { showLeaveConfirm = false },
                restartLabel = if (state.mode == HokmPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "شروع مجدد" else "Restart Match"
                } else {
                    null
                },
                onRestart = if (state.mode == HokmPlayMode.PASS_AND_PLAY) {
                    {
                        showLeaveConfirm = false
                        onRestartLocalMatch()
                    }
                } else {
                    null
                },
            )
        }
    }
}
