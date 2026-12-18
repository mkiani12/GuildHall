package com.example.games.hearts.ui.screens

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
import com.example.core.theme.HeartsPalette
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
import com.example.games.hearts.engine.HeartsAction
import com.example.games.hearts.engine.HeartsEngine
import com.example.games.hearts.model.HeartsPhase
import com.example.games.hearts.model.HeartsPlayMode
import com.example.games.hearts.ui.HeartsStringBundle
import com.example.games.hearts.ui.components.HeartsBrokenShatterOverlay
import com.example.games.hearts.ui.components.HeartsDeckStudioDialog
import com.example.games.hearts.ui.components.HeartsFloatingActionDock
import com.example.games.hearts.ui.components.HeartsHandSummaryDialog
import com.example.games.hearts.ui.components.HeartsLastTrickDialog
import com.example.games.hearts.ui.components.HeartsMatchOverDialog
import com.example.games.hearts.ui.components.HeartsMoonDecisionDialog
import com.example.games.hearts.ui.components.HeartsPrivacyHandoverOverlay
import com.example.games.hearts.ui.components.HeartsRoundTableStage
import com.example.games.hearts.ui.components.HeartsRubyCarpetBackdrop
import com.example.games.hearts.ui.components.HeartsRulesCodexDialog
import com.example.games.hearts.ui.components.HeartsScoreRibbon
import com.example.games.hearts.ui.components.HeartsScoreboardDialog
import com.example.games.hearts.ui.components.HeartsScoreboardTab
import com.example.games.hearts.ui.components.toRenderCard
import com.example.games.hearts.viewmodel.HeartsDramaticCueKind
import com.example.games.hearts.viewmodel.HeartsUiState
import com.example.games.shelem.ui.components.CardSwipePhysics
import com.example.games.shelem.ui.components.CardThrowFlightOverlay
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.ShelemFannedHand
import com.example.games.shelem.ui.components.rememberCardThrowFlightCoordinator
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

/**
 * Primary Imperial Ruby Crimson & Antique Gold Persian Silk Carpet tabletop workspace for 4-player Hearts.
 *
 * Ergonomic & Static Layout Guarantees:
 * - Full-screen uninterrupted Imperial Ruby Crimson silk carpet backdrop (zero center circle).
 * - Fixed, state-invariant [HeartsRoundTableStage] bounds derived purely from viewport height
 *   so 3-card Passing, Trick Play, 13-card 2-row hand, 9-card 1-row hand, Shoot the Moon dock,
 *   and 0 cards left NEVER stretch or shift the table.
 * - Opaque royal court playing cards with bold gold legal highlight (zero alpha dimming).
 * - Smooth spring-animated auto-sort & adaptive two-row hand (> 9 cards).
 */
@Composable
fun HeartsMatchWorkspaceScreen(
    uiState: HeartsUiState,
    soundEnabled: Boolean,
    isCurrentUserHost: Boolean,
    roomChatState: RoomChatUiState,
    currentUid: String,
    onToggleSound: () -> Unit,
    onTogglePassCard: (String) -> Unit,
    onClearPassSelection: () -> Unit,
    onConfirmPass: () -> Unit,
    onDispatchAction: (HeartsAction) -> Unit,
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
    val strings = remember(appStrings.isPersian) { HeartsStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()

    val state = uiState.matchState
    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(HeartsPalette.RubyCarpetBase),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ShelemPalette.FiligreeGold)
        }
        return
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showScoreboardDialog by remember { mutableStateOf(false) }
    var scoreboardInitialTab by remember { mutableStateOf(HeartsScoreboardTab.STANDINGS) }
    var showLastTrickDialog by remember { mutableStateOf(false) }
    var showDeckStudioDialog by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val viewerSeat = uiState.viewingSeat ?: 0
    val viewerPlayer = state.playerAt(viewerSeat)
    val isAuthoritative = when (state.mode) {
        HeartsPlayMode.PASS_AND_PLAY -> true
        HeartsPlayMode.NEARBY, HeartsPlayMode.ONLINE -> isCurrentUserHost
    }

    val canAct = remember(
        state,
        viewerSeat,
        uiState.privacyCurtainSeat,
        uiState.heldCompletedTrick,
        uiState.passSwapAnimation,
    ) {
        if (uiState.privacyCurtainSeat != null ||
            uiState.heldCompletedTrick != null ||
            uiState.passSwapAnimation != null
        ) {
            false
        } else if (viewerPlayer == null || viewerPlayer.effectiveIsBot) {
            false
        } else {
            when (state.phase) {
                HeartsPhase.PASSING -> !viewerPlayer.hasSubmittedPassFor(state.passCardCount)
                HeartsPhase.PLAYING -> state.currentSeat == viewerSeat
                HeartsPhase.MOON_DECISION -> state.moonShooterSeat == viewerSeat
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
        if (cue.kind == HeartsDramaticCueKind.QUEEN_OF_SPADES ||
            cue.kind == HeartsDramaticCueKind.HEARTS_BROKEN ||
            cue.kind == HeartsDramaticCueKind.TRICK_CANCELLED
        ) {
            haptics.tradeRejected()
        } else {
            haptics.cardTap()
        }
        delay(2900L)
        onClearDramaticCue()
    }
    LaunchedEffect(uiState.heartsBrokenEffectToken) {
        if (uiState.heartsBrokenEffectToken > 0L) {
            haptics.tradeRejected()
        }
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

    val isPassingMode = state.phase == HeartsPhase.PASSING && canAct
    val legalCardIds = remember(state, viewerSeat, canAct) {
        if (state.phase == HeartsPhase.PLAYING && canAct) {
            HeartsEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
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
    val canInteractWithHand = (state.phase == HeartsPhase.PLAYING || state.phase == HeartsPhase.PASSING) && canAct

    val modeBadgeLabel = when (state.mode) {
        HeartsPlayMode.PASS_AND_PLAY -> if (strings.isPersian) "نوبتی" else "Pass & Play"
        HeartsPlayMode.NEARBY -> if (strings.isPersian) "نزدیک" else "Nearby"
        HeartsPlayMode.ONLINE -> if (strings.isPersian) "آنلاین" else "Online"
    }
    val showOnlineChat = state.mode == HeartsPlayMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank()

    HeartsRubyCarpetBackdrop(
        modifier = Modifier.testTag("hearts_match_workspace"),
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
                            testTag = "hearts_hud_back_btn",
                        )

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = if (state.isCancelling) strings.variantLabel(state.rules.variant) else strings.title,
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
                                    "دست ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase, state.passCardCount)}"
                                } else {
                                    "Hand ${state.roundNumber} · ${strings.phaseLabel(state.phase, state.passCardCount)}"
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
                                    contentDescription = strings.lastTrickButtonLabel,
                                    onClick = { showLastTrickDialog = true },
                                    testTag = "hearts_hud_last_trick_btn",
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
                                    testTag = "hearts_hud_chat_btn",
                                )
                            }
                            GuildTopHudIconButton(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = if (strings.isPersian) "قوانین بازی" else "Rules",
                                onClick = { showRulesDialog = true },
                                testTag = "hearts_hud_rules_btn",
                            )
                            GuildTopHudIconButton(
                                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (strings.isPersian) "صدا" else "Sound",
                                iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                onClick = onToggleSound,
                                testTag = "hearts_hud_sound_btn",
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
                val staticTopInset = if (compactHeight) 66.dp else 76.dp
                val staticBottomInset = (maxHeight * 0.35f).coerceIn(192.dp, 274.dp)

                // Static Open-Carpet Table Stage (NEVER resizes across phases or card counts)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = staticTopInset, bottom = staticBottomInset),
                    contentAlignment = Alignment.Center,
                ) {
                    HeartsRoundTableStage(
                        state = state,
                        viewerSeat = viewerSeat,
                        deckSkin = uiState.deckSkin,
                        strings = strings,
                        heldCompletedTrick = uiState.heldCompletedTrick,
                        trickSweepActive = uiState.trickSweepActive,
                        passSwapAnimation = uiState.passSwapAnimation,
                        dramaticCue = uiState.dramaticCue,
                        onDismissDramaticCue = onClearDramaticCue,
                        modifier = Modifier.fillMaxSize(),
                    )
                    HeartsBrokenShatterOverlay(
                        effectToken = uiState.heartsBrokenEffectToken,
                        strings = strings,
                        modifier = Modifier
                            .fillMaxSize()
                            .zIndex(42f),
                    )
                }

                // Pinned Hearts Status, Broken Indicator & Pass Direction Ribbon
                HeartsScoreRibbon(
                    state = state,
                    strings = strings,
                    onOpenScoreboard = {
                        scoreboardInitialTab = HeartsScoreboardTab.STANDINGS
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
                        color = if (isError) ShelemPalette.DoubleNegDanger else HeartsPalette.HudPillDark,
                        border = BorderStroke(
                            1.dp,
                            if (isError) IvoryCardSurface.copy(alpha = 0.6f) else ShelemPalette.FiligreeGoldBright,
                        ),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .testTag("hearts_status_toast"),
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

                // Bottom Player Console (Floating Action Dock + Local Score/Penalty Strip + Fanned Hand)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .zIndex(32f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    HeartsFloatingActionDock(
                        state = state,
                        viewerSeat = viewerSeat,
                        canAct = canAct,
                        selectedPassCount = uiState.selectedPassCardIds.size,
                        raisedCard = raisedCard,
                        onClearPassSelection = onClearPassSelection,
                        onConfirmPass = onConfirmPass,
                        onResolveMoon = { subtractFromSelf ->
                            onDispatchAction(HeartsAction.ResolveMoon(seat = viewerSeat, subtractFromSelf = subtractFromSelf))
                        },
                        onPlayRaisedCard = { cardId ->
                            flightCoordinator.launchCardFromHand(
                                cardId = cardId,
                                velocityYPxPerSec = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * playfieldDensity,
                            )
                            onDispatchAction(HeartsAction.PlayCard(seat = viewerSeat, cardId = cardId))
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
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = HeartsPalette.HudPillChip,
                                    border = BorderStroke(1.dp, ShelemPalette.FiligreeGold.copy(alpha = 0.65f)),
                                ) {
                                    val qCount = viewerPlayer.effectiveQueenCount
                                    val jCount = viewerPlayer.effectiveJackCount
                                    val statsLabel = buildString {
                                        append(if (strings.isPersian) "کل " else "Total ")
                                        append(strings.digits(viewerPlayer.totalScore))
                                        append(" · ")
                                        append(strings.signedPoints(viewerPlayer.roundPenaltyPoints))
                                        if (qCount > 0) append(if (qCount > 1) " ${strings.digits(qCount)}×Q♠" else " Q♠")
                                        if (state.rules.jackOfDiamondsBonus && jCount > 0) append(if (jCount > 1) " ${strings.digits(jCount)}×J♦" else " J♦")
                                    }
                                    Text(
                                        text = statsLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = ShelemPalette.FiligreeGoldBright,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                            }

                            val isLeadingUnbroken = state.phase == HeartsPhase.PLAYING &&
                                canAct &&
                                (state.currentTrick?.plays?.isEmpty() != false) &&
                                !state.heartsBroken &&
                                viewerHand.any { !it.isHeart }
                            val turnHint = when {
                                isPassingMode ->
                                    if (strings.isPersian) {
                                        "${strings.digits(state.passCardCount)} کارت برای پاس انتخاب کنید"
                                    } else {
                                        "Tap ${state.passCardCount} cards to pass"
                                    }
                                state.phase == HeartsPhase.MOON_DECISION && canAct ->
                                    if (strings.isPersian) "پاداش تسخیر ماه را انتخاب کنید" else "Choose Moon reward"
                                isLeadingUnbroken ->
                                    if (strings.isPersian) "دل نشکسته · خال غیر دل بازی کنید" else "Hearts locked · lead non-Heart"
                                state.phase == HeartsPhase.PLAYING && canAct ->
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

                        val passedHighlightIds = remember(viewerPlayer.receivedPassCardIds, state.phase) {
                            if (state.phase == HeartsPhase.PLAYING) {
                                viewerPlayer.receivedPassCardIds.toSet()
                            } else {
                                emptySet()
                            }
                        }

                        ShelemFannedHand(
                            cards = renderHand,
                            legalCardIds = legalCardIds,
                            selectedBuryIds = uiState.selectedPassCardIds,
                            raisedCardId = raisedCardId,
                            trumpSuit = null,
                            deckSkin = uiState.deckSkin,
                            isPersian = strings.isPersian,
                            isBuryMode = isPassingMode,
                            canInteract = canInteractWithHand,
                            onRaiseCard = { raisedCardId = it },
                            onPlayCard = { cardId ->
                                onDispatchAction(HeartsAction.PlayCard(seat = viewerSeat, cardId = cardId))
                                raisedCardId = null
                            },
                            onToggleBuryCard = onTogglePassCard,
                            originHighlightedIds = passedHighlightIds,
                            originBadgeLabel = strings.passedCardBadge,
                            originAccentColor = HeartsPalette.JackDiamondsAccent,
                            showPointValues = false,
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
                    id = "hearts_scoreboard",
                    title = strings.scoreboard,
                    subtitle = if (strings.isPersian) {
                        "رده‌بندی ${strings.digits(state.seatCount)} نفره و قوانین جریمه"
                    } else {
                        "${state.seatCount}-player standings & penalty summary"
                    },
                    icon = Icons.Default.Scoreboard,
                    accent = BurnishedGold,
                    testTag = "hearts_menu_scoreboard_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HeartsScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "hearts_past_rounds",
                    title = if (strings.isPersian) "تاریخچه دورهای گذشته" else "Past Rounds Log",
                    subtitle = if (strings.isPersian) {
                        "${strings.digits(state.roundHistory.size)} دور ثبت‌شده · پاس، Q♠ و تسخیر ماه"
                    } else {
                        "${state.roundHistory.size} completed hand(s) · Pass, Q♠ & Moon log"
                    },
                    icon = Icons.Default.History,
                    accent = BurnishedGoldBright,
                    testTag = "hearts_menu_past_rounds_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = HeartsScoreboardTab.PAST_ROUNDS
                        showScoreboardDialog = true
                    },
                ),
            )
            if (state.lastTrick != null) {
                add(
                    GuildMenuActionItem(
                        id = "hearts_last_trick",
                        title = if (strings.isPersian) "مشاهده دست قبلی" else "Inspect Last Trick",
                        subtitle = if (strings.isPersian) "کارت‌های بازی‌شده در دور پیشین" else "Review cards played in the previous trick",
                        icon = Icons.Default.History,
                        accent = ImperialJade,
                        testTag = "hearts_menu_last_trick_btn",
                        onClick = {
                            showMenuSheet = false
                            showLastTrickDialog = true
                        },
                    ),
                )
            }
            add(
                GuildMenuActionItem(
                    id = "hearts_deck_studio",
                    title = if (strings.isPersian) "طرح دسته کارت" else "Card Deck Finish",
                    subtitle = uiState.deckSkin.title(strings.isPersian),
                    icon = Icons.Default.Palette,
                    accent = BurnishedGoldBright,
                    testTag = "hearts_menu_deck_studio_btn",
                    onClick = {
                        showMenuSheet = false
                        showDeckStudioDialog = true
                    },
                ),
            )
            if (isAuthoritative && state.phase == HeartsPhase.HAND_SUMMARY) {
                add(
                    GuildMenuActionItem(
                        id = "hearts_next_hand",
                        title = strings.dealNextHand,
                        subtitle = if (strings.isPersian) "شروع دست جدید با امتیاز فعلی" else "Advance to the next hand",
                        icon = Icons.Default.PlayArrow,
                        accent = ImperialJade,
                        testTag = "hearts_menu_next_hand_btn",
                        onClick = {
                            showMenuSheet = false
                            onDispatchAction(HeartsAction.NextHand)
                        },
                    ),
                )
            }
        }

        GuildInGameMenuSheet(
            gameTitle = strings.title,
            statusLabel = if (strings.isPersian) {
                "دست ${strings.digits(state.roundNumber)} · ${strings.phaseLabel(state.phase, state.passCardCount)}"
            } else {
                "Hand ${state.roundNumber} · ${strings.phaseLabel(state.phase, state.passCardCount)}"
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
        HeartsScoreboardDialog(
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
        HeartsLastTrickDialog(
            state = state,
            lastTrick = lastTrick,
            viewerSeat = viewerSeat,
            deckSkin = uiState.deckSkin,
            strings = strings,
            onDismiss = { showLastTrickDialog = false },
        )
    }

    if (showDeckStudioDialog) {
        HeartsDeckStudioDialog(
            selectedDeck = uiState.deckSkin,
            strings = strings,
            onSelectDeck = onSelectDeckSkin,
            onDismiss = { showDeckStudioDialog = false },
        )
    }

    if (showRulesDialog) {
        HeartsRulesCodexDialog(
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
            HeartsPrivacyHandoverOverlay(
                player = handoverPlayer,
                strings = strings,
                onRevealHand = onDismissPrivacyCurtain,
            )
        }
    }

    if (state.phase == HeartsPhase.MOON_DECISION &&
        canAct &&
        curtainSeat == null &&
        uiState.heldCompletedTrick == null &&
        uiState.passSwapAnimation == null
    ) {
        HeartsMoonDecisionDialog(
            state = state,
            shooterSeat = viewerSeat,
            strings = strings,
            onResolveMoon = { subtractFromSelf ->
                onDispatchAction(HeartsAction.ResolveMoon(seat = viewerSeat, subtractFromSelf = subtractFromSelf))
            },
        )
    }

    if (state.phase == HeartsPhase.HAND_SUMMARY &&
        state.lastRoundSummary != null &&
        curtainSeat == null &&
        uiState.heldCompletedTrick == null
    ) {
        HeartsHandSummaryDialog(
            state = state,
            summary = state.lastRoundSummary,
            canAdvance = isAuthoritative,
            strings = strings,
            onDealNextHand = { onDispatchAction(HeartsAction.NextHand) },
        )
    }

    if (state.phase == HeartsPhase.MATCH_OVER && uiState.heldCompletedTrick == null) {
        HeartsMatchOverDialog(
            state = state,
            strings = strings,
            onPlayAgain = if (state.mode == HeartsPlayMode.PASS_AND_PLAY) onRestartLocalMatch else null,
            onReturnToHall = onLeaveTable,
        )
    }

    if (showLeaveConfirm) {
        if ((state.mode == HeartsPlayMode.ONLINE || state.mode == HeartsPlayMode.NEARBY) && isCurrentUserHost) {
            HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = state.mode == HeartsPlayMode.ONLINE,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch()
                },
                onLeaveKeepOpen = if (state.mode == HeartsPlayMode.ONLINE && onLeaveKeepOpen != null) {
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
                title = if (strings.isPersian) "خروج از میز هارتس؟" else "Leave Hearts Table?",
                body = if (state.mode == HeartsPlayMode.PASS_AND_PLAY) {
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
                restartLabel = if (state.mode == HeartsPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "شروع مجدد" else "Restart Match"
                } else {
                    null
                },
                onRestart = if (state.mode == HeartsPlayMode.PASS_AND_PLAY) {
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
