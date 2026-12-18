package com.example.games.haftkhabis.ui.screens

import androidx.activity.compose.BackHandler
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
import com.example.core.theme.HaftKhabisPalette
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
import com.example.games.haftkhabis.engine.HaftKhabisAction
import com.example.games.haftkhabis.engine.HaftKhabisEngine
import com.example.games.haftkhabis.model.HaftKhabisEventKind
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayMode
import com.example.games.haftkhabis.ui.HaftKhabisStringBundle
import com.example.games.haftkhabis.ui.components.HaftKhabisDeckStudioDialog
import com.example.games.haftkhabis.ui.components.HaftKhabisEmeraldCarpetBackdrop
import com.example.games.haftkhabis.ui.components.HaftKhabisFloatingActionDock
import com.example.games.haftkhabis.ui.components.HaftKhabisMatchOverDialog
import com.example.games.haftkhabis.ui.components.HaftKhabisPrivacyHandoverOverlay
import com.example.games.haftkhabis.ui.components.HaftKhabisRoundSummaryDialog
import com.example.games.haftkhabis.ui.components.HaftKhabisRoundTableStage
import com.example.games.haftkhabis.ui.components.HaftKhabisRulesCodexDialog
import com.example.games.haftkhabis.ui.components.HaftKhabisScoreboardDialog
import com.example.games.haftkhabis.ui.components.HaftKhabisScoreboardTab
import com.example.games.haftkhabis.ui.components.HaftKhabisStatusRibbon
import com.example.games.haftkhabis.ui.components.toRenderCard
import com.example.games.haftkhabis.viewmodel.HaftKhabisUiState
import com.example.games.shelem.ui.components.CardSwipePhysics
import com.example.games.shelem.ui.components.CardThrowFlightOverlay
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.ShelemFannedHand
import com.example.games.shelem.ui.components.rememberCardThrowFlightCoordinator
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

/**
 * Primary Imperial Emerald-Teal & Antique Gold Persian Silk Carpet tabletop workspace
 * for 2–5 player Haft Khabis Royal (هفت خبیث سلطنتی).
 *
 * Ergonomic & Static Layout Guarantees:
 * - Full-screen uninterrupted Imperial Emerald-Teal silk carpet backdrop (zero center circle).
 * - Fixed, viewport-derived [HaftKhabisRoundTableStage] bounds so 2–5 seats, Suit/Target pickers,
 *   Tak-Kart buttons, and growing/shrinking hands NEVER stretch or shift the table.
 * - Opaque gilded cards with bold gold legal highlight & automatic 2-row fan when hand > 9 cards.
 */
@Composable
fun HaftKhabisMatchWorkspaceScreen(
    uiState: HaftKhabisUiState,
    soundEnabled: Boolean,
    isCurrentUserHost: Boolean,
    roomChatState: RoomChatUiState,
    currentUid: String,
    onToggleSound: () -> Unit,
    onDispatchAction: (HaftKhabisAction) -> Unit,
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
    val strings = remember(appStrings.isPersian) { HaftKhabisStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()

    val state = uiState.matchState
    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HaftKhabisPalette.EmeraldCarpetBase),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ShelemPalette.FiligreeGold)
        }
        return
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showScoreboardDialog by remember { mutableStateOf(false) }
    var scoreboardInitialTab by remember { mutableStateOf(HaftKhabisScoreboardTab.STANDINGS) }
    var showDeckStudioDialog by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val viewerSeat = uiState.viewingSeat ?: 0
    val viewerPlayer = state.playerAt(viewerSeat)
    val isAuthoritative = when (state.mode) {
        HaftKhabisPlayMode.PASS_AND_PLAY -> true
        HaftKhabisPlayMode.NEARBY, HaftKhabisPlayMode.ONLINE -> isCurrentUserHost
    }

    val canAct = remember(state, viewerSeat, uiState.privacyCurtainSeat) {
        if (uiState.privacyCurtainSeat != null) {
            false
        } else if (viewerPlayer == null || viewerPlayer.effectiveIsBot) {
            false
        } else {
            when (state.phase) {
                HaftKhabisPhase.PLAYING -> state.currentSeat == viewerSeat
                HaftKhabisPhase.CHOOSE_SUIT, HaftKhabisPhase.CHOOSE_TARGET -> state.pendingActorSeat == viewerSeat
                else -> false
            }
        }
    }

    var raisedCardId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.stateVersion, viewerSeat) {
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
        if (cue.event.kind == HaftKhabisEventKind.SEVEN_STACKED || cue.event.kind == HaftKhabisEventKind.TAK_KART_CAUGHT) {
            haptics.tradeRejected()
        } else {
            haptics.cardTap()
        }
        delay(2700L)
        onClearDramaticCue()
    }

    BackHandler {
        when {
            showMenuSheet -> showMenuSheet = false
            showRulesDialog -> showRulesDialog = false
            showScoreboardDialog -> showScoreboardDialog = false
            showDeckStudioDialog -> showDeckStudioDialog = false
            showRoomChat -> showRoomChat = false
            else -> showLeaveConfirm = true
        }
    }

    val legalCardIds = remember(state, viewerSeat, canAct) {
        if (state.phase == HaftKhabisPhase.PLAYING && canAct) {
            HaftKhabisEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
        }
    }
    val canDrawFromStock = state.phase == HaftKhabisPhase.PLAYING &&
        canAct &&
        !state.bonusPlayActive &&
        state.drawnPlayableCardId == null
    val canDeclareTakKart = remember(state, viewerSeat, uiState.privacyCurtainSeat) {
        uiState.privacyCurtainSeat == null &&
            viewerPlayer?.effectiveIsBot == false &&
            HaftKhabisEngine.canDeclareTakKart(state, viewerSeat)
    }
    val catchableTargets = remember(state, viewerSeat, uiState.privacyCurtainSeat) {
        if (uiState.privacyCurtainSeat != null || viewerPlayer?.effectiveIsBot == true) {
            emptyList()
        } else {
            HaftKhabisEngine.catchableTargets(state, viewerSeat)
        }
    }

    val viewerHand = remember(viewerPlayer?.hand) {
        viewerPlayer?.sortedHand().orEmpty()
    }
    val renderHand = remember(viewerHand) {
        viewerHand.map { it.toRenderCard() }
    }
    val raisedCard = remember(viewerHand, raisedCardId) {
        raisedCardId?.let { id -> viewerHand.firstOrNull { it.id == id } }
    }

    val modeBadgeLabel = when (state.mode) {
        HaftKhabisPlayMode.PASS_AND_PLAY -> if (strings.isPersian) "نوبتی" else "Pass & Play"
        HaftKhabisPlayMode.NEARBY -> if (strings.isPersian) "نزدیک" else "Nearby"
        HaftKhabisPlayMode.ONLINE -> if (strings.isPersian) "آنلاین" else "Online"
    }
    val showOnlineChat = state.mode == HaftKhabisPlayMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank()

    HaftKhabisEmeraldCarpetBackdrop(
        modifier = Modifier.testTag("haft_khabis_match_workspace"),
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
                            testTag = "haft_khabis_hud_back_btn",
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
                                    "دور ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase)}"
                                } else {
                                    "Round ${state.roundNumber} · ${strings.phaseLabel(state.phase)}"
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
                            GuildTopHudIconButton(
                                icon = Icons.Default.History,
                                contentDescription = if (strings.isPersian) "تاریخچه و جدول امتیازات" else "Scoreboard & Log",
                                onClick = { showScoreboardDialog = true },
                                testTag = "haft_khabis_hud_log_btn",
                            )
                            if (showOnlineChat) {
                                GuildTopHudIconButton(
                                    icon = Icons.AutoMirrored.Filled.Chat,
                                    contentDescription = if (strings.isPersian) "چت اتاق" else "Room Chat",
                                    onClick = {
                                        onMarkRoomChatRead()
                                        showRoomChat = true
                                    },
                                    badgeText = if (roomChatState.unreadCount > 0) strings.digits(roomChatState.unreadCount.coerceAtMost(99)) else null,
                                    testTag = "haft_khabis_hud_chat_btn",
                                )
                            }
                            GuildTopHudIconButton(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = if (strings.isPersian) "قوانین بازی" else "Rules",
                                onClick = { showRulesDialog = true },
                                testTag = "haft_khabis_hud_rules_btn",
                            )
                            GuildTopHudIconButton(
                                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (strings.isPersian) "صدا" else "Sound",
                                iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                onClick = onToggleSound,
                                testTag = "haft_khabis_hud_sound_btn",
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

            // 2. Full-Carpet Playfield: Static Non-Stretching Stage + Pinned Top & Bottom Consoles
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
                val staticTopInset = if (compactHeight) 62.dp else 72.dp
                val staticBottomInset = (maxHeight * 0.35f).coerceIn(192.dp, 274.dp)

                // Static Open-Carpet Table Stage (viewport-derived insets; NEVER stretches!)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = staticTopInset, bottom = staticBottomInset),
                    contentAlignment = Alignment.Center,
                ) {
                    HaftKhabisRoundTableStage(
                        state = state,
                        viewerSeat = viewerSeat,
                        canDrawFromStock = canDrawFromStock,
                        deckSkin = uiState.deckSkin,
                        strings = strings,
                        dramaticCue = uiState.dramaticCue,
                        onTapDrawStock = { onDispatchAction(HaftKhabisAction.DrawFromStock(viewerSeat)) },
                        onDismissDramaticCue = onClearDramaticCue,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Pinned Status Ribbon (Active Suit, Direction, Evil-7 Penalty / Stock)
                HaftKhabisStatusRibbon(
                    state = state,
                    strings = strings,
                    onOpenScoreboard = {
                        scoreboardInitialTab = HaftKhabisScoreboardTab.STANDINGS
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
                        color = if (isError) ShelemPalette.DoubleNegDanger else HaftKhabisPalette.HudPillDark,
                        border = BorderStroke(
                            1.dp,
                            if (isError) IvoryCardSurface.copy(alpha = 0.6f) else ShelemPalette.FiligreeGoldBright,
                        ),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .testTag("haft_khabis_status_toast"),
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

                // Bottom Player Console (Context Floating Dock + Player Strip + Fanned Hand)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .zIndex(32f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HaftKhabisFloatingActionDock(
                        state = state,
                        viewerSeat = viewerSeat,
                        canAct = canAct,
                        canDeclareTakKart = canDeclareTakKart,
                        catchableTargets = catchableTargets,
                        raisedCard = raisedCard,
                        onChooseSuit = { suit ->
                            onDispatchAction(HaftKhabisAction.ChooseSuit(seat = viewerSeat, suit = suit))
                        },
                        onChooseTarget = { targetSeat ->
                            onDispatchAction(HaftKhabisAction.ChooseTarget(seat = viewerSeat, targetSeat = targetSeat))
                        },
                        onDrawFromStock = {
                            onDispatchAction(HaftKhabisAction.DrawFromStock(seat = viewerSeat))
                        },
                        onPassAfterDraw = {
                            onDispatchAction(HaftKhabisAction.PassAfterDraw(seat = viewerSeat))
                        },
                        onEndBonusPlay = {
                            onDispatchAction(HaftKhabisAction.EndBonusPlay(seat = viewerSeat))
                        },
                        onPlayCard = { cardId ->
                            flightCoordinator.launchCardFromHand(
                                cardId = cardId,
                                velocityYPxPerSec = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * playfieldDensity,
                            )
                            onDispatchAction(HaftKhabisAction.PlayCard(seat = viewerSeat, cardId = cardId))
                            raisedCardId = null
                        },
                        onDeclareTakKart = {
                            onDispatchAction(HaftKhabisAction.DeclareTakKart(seat = viewerSeat))
                        },
                        onCatchTakKart = { targetSeat ->
                            onDispatchAction(HaftKhabisAction.CatchTakKart(catcherSeat = viewerSeat, targetSeat = targetSeat))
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
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = HaftKhabisPalette.HudPillChip,
                                    border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                                ) {
                                    val statsLabel = if (state.rules.isPointsMode) {
                                        if (strings.isPersian) {
                                            "${strings.digits(viewerHand.size)} کارت · امتیاز ${strings.digits(viewerPlayer.totalPoints)}"
                                        } else {
                                            "${viewerHand.size} cards · ${viewerPlayer.totalPoints} pts"
                                        }
                                    } else {
                                        if (strings.isPersian) "${strings.digits(viewerHand.size)} کارت" else "${viewerHand.size} cards"
                                    }
                                    Text(
                                        text = statsLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = ShelemPalette.FiligreeGoldBright,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            val turnHint = when {
                                state.phase == HaftKhabisPhase.CHOOSE_SUIT && canAct ->
                                    if (strings.isPersian) "خال سرباز را انتخاب کنید" else "Pick Wild Jack suit"
                                state.phase == HaftKhabisPhase.CHOOSE_TARGET && canAct ->
                                    if (strings.isPersian) "هدف کارت ۲ را انتخاب کنید" else "Pick Card 2 target"
                                state.phase == HaftKhabisPhase.PLAYING && canAct && legalCardIds.isEmpty() && state.bonusPlayActive ->
                                    if (strings.isPersian) "پایان جایزه ۸ را بزنید" else "Tap End 8 Bonus"
                                state.phase == HaftKhabisPhase.PLAYING && canAct && legalCardIds.isEmpty() ->
                                    if (strings.isPersian) "از دسته کارت بکشید" else "Tap Stock to draw"
                                state.phase == HaftKhabisPhase.PLAYING && canAct ->
                                    if (strings.isPersian) "لمس دوباره یا کشیدن به بالا" else "Tap twice or swipe up"
                                else ->
                                    if (strings.isPersian) "در انتظار حریف..." else "Waiting for turn..."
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
                            trumpSuit = null,
                            deckSkin = uiState.deckSkin,
                            isPersian = strings.isPersian,
                            isBuryMode = false,
                            canInteract = state.phase == HaftKhabisPhase.PLAYING && canAct,
                            onRaiseCard = { raisedCardId = it },
                            onPlayCard = { cardId ->
                                onDispatchAction(HaftKhabisAction.PlayCard(seat = viewerSeat, cardId = cardId))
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
                    id = "haft_khabis_scoreboard",
                    title = strings.scoreboard,
                    subtitle = if (strings.isPersian) {
                        "رده‌بندی ${strings.digits(state.seatCount)} نفره و وضعیت کارت‌ها"
                    } else {
                        "${state.seatCount}-player standings & card counts"
                    },
                    icon = Icons.Default.Scoreboard,
                    accent = BurnishedGold,
                    testTag = "haft_khabis_menu_scoreboard_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HaftKhabisScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "haft_khabis_past_rounds",
                    title = if (strings.isPersian) "تاریخچه دورهای گذشته" else "Past Rounds Log",
                    subtitle = if (strings.isPersian) {
                        "${strings.digits(state.roundHistory.size)} دور ثبت‌شده"
                    } else {
                        "${state.roundHistory.size} completed round(s)"
                    },
                    icon = Icons.Default.History,
                    accent = BurnishedGoldBright,
                    testTag = "haft_khabis_menu_past_rounds_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HaftKhabisScoreboardTab.PAST_ROUNDS
                        showScoreboardDialog = true
                    },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "haft_khabis_deck_studio",
                    title = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
                    subtitle = uiState.deckSkin.title(strings.isPersian),
                    icon = Icons.Default.Palette,
                    accent = BurnishedGoldBright,
                    testTag = "haft_khabis_menu_deck_studio_btn",
                    onClick = {
                        showMenuSheet = false
                        showDeckStudioDialog = true
                    },
                ),
            )
            if (isAuthoritative && state.phase == HaftKhabisPhase.ROUND_SUMMARY) {
                add(
                    GuildMenuActionItem(
                        id = "haft_khabis_next_round",
                        title = strings.nextRound,
                        subtitle = if (strings.isPersian) "شروع دور جدید" else "Advance to the next round",
                        icon = Icons.Default.PlayArrow,
                        accent = ImperialJade,
                        testTag = "haft_khabis_menu_next_round_btn",
                        onClick = {
                            showMenuSheet = false
                            onDispatchAction(HaftKhabisAction.NextRound)
                        },
                    ),
                )
            }
        }

        GuildInGameMenuSheet(
            gameTitle = strings.title,
            statusLabel = if (strings.isPersian) {
                "دور ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase)}"
            } else {
                "Round ${state.roundNumber} · ${strings.phaseLabel(state.phase)}"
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
        HaftKhabisScoreboardDialog(
            state = state,
            strings = strings,
            initialTab = scoreboardInitialTab,
            onDismiss = { showScoreboardDialog = false },
        )
    }

    if (showDeckStudioDialog) {
        HaftKhabisDeckStudioDialog(
            selectedDeck = uiState.deckSkin,
            strings = strings,
            onSelectDeck = onSelectDeckSkin,
            onDismiss = { showDeckStudioDialog = false },
        )
    }

    if (showRulesDialog) {
        HaftKhabisRulesCodexDialog(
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
            HaftKhabisPrivacyHandoverOverlay(
                player = handoverPlayer,
                strings = strings,
                onRevealHand = onDismissPrivacyCurtain,
            )
        }
    }

    if (state.phase == HaftKhabisPhase.ROUND_SUMMARY && state.lastRoundSummary != null && curtainSeat == null) {
        HaftKhabisRoundSummaryDialog(
            state = state,
            summary = state.lastRoundSummary,
            canAdvance = isAuthoritative,
            strings = strings,
            onNextRound = { onDispatchAction(HaftKhabisAction.NextRound) },
        )
    }

    if (state.phase == HaftKhabisPhase.MATCH_OVER) {
        HaftKhabisMatchOverDialog(
            state = state,
            strings = strings,
            onPlayAgain = if (state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) onRestartLocalMatch else null,
            onReturnToHall = onLeaveTable,
        )
    }

    if (showLeaveConfirm) {
        if ((state.mode == HaftKhabisPlayMode.ONLINE || state.mode == HaftKhabisPlayMode.NEARBY) && isCurrentUserHost) {
            HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = state.mode == HaftKhabisPlayMode.ONLINE,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch()
                },
                onLeaveKeepOpen = if (state.mode == HaftKhabisPlayMode.ONLINE && onLeaveKeepOpen != null) {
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
                title = if (strings.isPersian) "خروج از میز هفت خبیث؟" else "Leave Haft Khabis Table?",
                body = if (state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "وضعیت دور فعلی برای ادامه بعدی ذخیره می‌شود." else "Your current round progress is saved so you can resume anytime."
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
                restartLabel = if (state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "شروع مجدد" else "Restart Match"
                } else {
                    null
                },
                onRestart = if (state.mode == HaftKhabisPlayMode.PASS_AND_PLAY) {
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
