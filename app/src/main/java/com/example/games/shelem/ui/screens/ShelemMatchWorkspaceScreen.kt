package com.example.games.shelem.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.ui.draw.clip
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
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ChinatownPalette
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
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayMode
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.CardSwipePhysics
import com.example.games.shelem.ui.components.CardThrowFlightOverlay
import com.example.games.shelem.ui.components.LocalCardThrowCoordinator
import com.example.games.shelem.ui.components.ShelemContractRiskRibbon
import com.example.games.shelem.ui.components.ShelemFannedHand
import com.example.games.shelem.ui.components.rememberCardThrowFlightCoordinator
import com.example.games.shelem.ui.components.ShelemFloatingActionDock
import com.example.games.shelem.ui.components.ShelemHandSummaryDialog
import com.example.games.shelem.ui.components.ShelemLastTrickDialog
import com.example.games.shelem.ui.components.ShelemLookStudioDialog
import com.example.games.shelem.ui.components.ShelemMatchOverDialog
import com.example.games.shelem.ui.components.ShelemPersianFeltBackdrop
import com.example.games.shelem.ui.components.ShelemPrivacyHandoverOverlay
import com.example.games.shelem.ui.components.ShelemRoundTableStage
import com.example.games.shelem.ui.components.ShelemRulesCodexDialog
import com.example.games.shelem.ui.components.ShelemScoreboardDialog
import com.example.games.shelem.ui.components.ShelemScoreboardTab
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.example.games.shelem.viewmodel.ShelemUiState
import com.example.core.multiplayer.model.RoomChatUiState
import com.example.hub.RoomChatModalSheet
import kotlinx.coroutines.delay

/**
 * Primary Persian Emerald tabletop workspace for 3-, 4-, and 5-player Shelem.
 *
 * Features:
 * - Lush Persian emerald felt backdrop with carved walnut rail & antique gold filigree.
 * - Unobstructed center trick arena & 3P/4P/5P opponent ring.
 * - Floating Action Dock above the fanned hand for Bidding, 5P Partner Call/Response,
 *   Widow Burial, Solo Trump, and Raised-Card confirmation.
 * - Tap-to-raise, tap-again or swipe-up to play card ergonomics.
 * - Unified [GuildTopHudMenuButton] + [GuildInGameMenuSheet] housing Audio, Rules Codex,
 *   Online Room Chat, Scoreboard, Last Trick, Table & Deck Studio, Redeal, and Leave Table.
 */
@Composable
fun ShelemMatchWorkspaceScreen(
    uiState: ShelemUiState,
    soundEnabled: Boolean,
    isCurrentUserHost: Boolean,
    roomChatState: RoomChatUiState,
    currentUid: String,
    onToggleSound: () -> Unit,
    onDispatchAction: (ShelemAction) -> Unit,
    onDismissPrivacyCurtain: () -> Unit,
    onSelectTableTheme: (ShelemTableTheme) -> Unit,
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
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val haptics = rememberBoardHaptics()

    val state = uiState.matchState
    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ShelemPalette.EmeraldFeltDeep),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = ShelemPalette.FiligreeGold)
        }
        return
    }

    var showMenuSheet by remember { mutableStateOf(false) }
    var showRulesDialog by remember { mutableStateOf(false) }
    var showScoreboardDialog by remember { mutableStateOf(false) }
    var scoreboardInitialTab by remember { mutableStateOf(ShelemScoreboardTab.STANDINGS) }
    var showLastTrickDialog by remember { mutableStateOf(false) }
    var showLookStudioDialog by remember { mutableStateOf(false) }
    var showRoomChat by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val viewerSeat = uiState.viewingSeat ?: 0
    val viewerPlayer = state.playerAt(viewerSeat)
    val viewerPassedAuction = state.phase == ShelemPhase.BIDDING &&
        (state.bidding?.hasPassed(viewerSeat) == true || viewerPlayer?.hasPassed == true)
    val isViewerTurn = state.currentSeat == viewerSeat &&
        viewerPlayer != null &&
        !viewerPlayer.isBot &&
        !viewerPassedAuction &&
        uiState.privacyCurtainSeat == null &&
        uiState.heldCompletedTrick == null

    val isAuthoritative = when (state.mode) {
        ShelemPlayMode.PASS_AND_PLAY -> true
        ShelemPlayMode.NEARBY, ShelemPlayMode.ONLINE -> isCurrentUserHost
    }

    // Bid draft cursor synchronized strictly with engine rules & highest bid
    val highestBid = state.bidding?.highestBid ?: 0
    var bidDraft by remember(state.sessionId, state.roundNumber, state.rules) {
        mutableStateOf(ShelemBiddingRules.open(state.rules, highestBid))
    }
    LaunchedEffect(state.roundNumber, highestBid, state.bidding?.currentSeat, state.phase) {
        if (state.phase == ShelemPhase.BIDDING) {
            bidDraft = ShelemBiddingRules.open(state.rules, highestBid)
        }
    }

    // Local hand interaction state: raised card (tap-to-raise) & widow bury selection
    var raisedCardId by remember { mutableStateOf<String?>(null) }
    var selectedBuryIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(state.roundNumber, state.phase, viewerSeat, state.currentTrick?.plays?.size) {
        raisedCardId = null
        if (state.phase != ShelemPhase.WIDOW_DISCARD) {
            selectedBuryIds = emptySet()
        }
    }

    // Auto-clear transient error & banner toasts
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
        haptics.tradeRejected()
        if (cue.kind == com.example.games.shelem.viewmodel.ShelemDramaticCueKind.DOUBLE_PENALTY) {
            delay(220L)
            haptics.tradeRejected()
        }
        delay(2700L)
        onClearDramaticCue()
    }

    BackHandler {
        if (showMenuSheet) {
            showMenuSheet = false
        } else if (showRulesDialog) {
            showRulesDialog = false
        } else if (showScoreboardDialog) {
            showScoreboardDialog = false
        } else if (showLastTrickDialog) {
            showLastTrickDialog = false
        } else if (showLookStudioDialog) {
            showLookStudioDialog = false
        } else if (showRoomChat) {
            showRoomChat = false
        } else {
            showLeaveConfirm = true
        }
    }

    val legalCardIds = remember(state, viewerSeat, isViewerTurn) {
        if (state.phase == ShelemPhase.PLAYING && isViewerTurn) {
            ShelemEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
        }
    }

    val viewerHand = remember(viewerPlayer?.hand, state.trumpSuit) {
        viewerPlayer?.sortedHandForTrump(state.trumpSuit).orEmpty()
    }
    val raisedCard = remember(viewerHand, raisedCardId) {
        raisedCardId?.let { id -> viewerHand.firstOrNull { it.id == id } }
    }

    val isBuryMode = state.phase == ShelemPhase.WIDOW_DISCARD && isViewerTurn
    val canInteractWithHand = isBuryMode || (state.phase == ShelemPhase.PLAYING && isViewerTurn)

    // Dealt-widow cards the declarer picked up are glowed + badged in hand.
    val widowPickedIds = remember(
        state.roundNumber,
        state.revision,
        state.phase,
        state.declarerSeat,
        viewerSeat,
    ) {
        if (
            viewerSeat == state.declarerSeat &&
            (state.phase == ShelemPhase.WIDOW_DISCARD || state.phase == ShelemPhase.PLAYING)
        ) {
            state.widowPickedCardIds
        } else {
            emptySet()
        }
    }

    // Five-player partner (3 vs 2) versus solo (1 vs 4) must be unmistakable.
    val fivePlayerModeLabel = if (
        state.rules.playerCount == ShelemPlayerCount.FIVE &&
        state.declarerSeat != null &&
        (state.solo || state.partnerSeat != null)
    ) {
        if (state.solo) strings.soloTeam else strings.partnerTeam
    } else {
        null
    }
    val fivePlayerModeColor = if (state.solo) {
        ShelemPalette.DeclarerCrownGold
    } else {
        ShelemPalette.PartnerEmerald
    }

    val modeBadgeLabel = when (state.mode) {
        ShelemPlayMode.PASS_AND_PLAY -> if (strings.isPersian) "نوبتی" else "Pass & Play"
        ShelemPlayMode.NEARBY -> if (strings.isPersian) "نزدیک" else "Nearby"
        ShelemPlayMode.ONLINE -> if (strings.isPersian) "آنلاین" else "Online"
    }

    val showOnlineChat = state.mode == ShelemPlayMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank()
    val viewerIsFrozen = state.isSeatFrozen(viewerSeat)
    val activeTableTheme = remember(state.rules.tableFeltId) {
        ShelemCosmetics.tableTheme(state.rules.tableFeltId)
    }

    ShelemPersianFeltBackdrop(
        tableTheme = activeTableTheme,
        modifier = Modifier.testTag("shelem_match_workspace"),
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
                            testTag = "shelem_hud_back_btn",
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
                                if (viewerIsFrozen) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ShelemPalette.FrozenIceBg,
                                        border = BorderStroke(1.dp, ShelemPalette.FrozenIceBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.AcUnit,
                                                contentDescription = null,
                                                tint = ShelemPalette.FrozenIceAccent,
                                                modifier = Modifier.size(11.dp),
                                            )
                                            Text(
                                                text = if (strings.isPersian) "فریز" else "Frozen",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                ),
                                                color = ShelemPalette.FrozenIceAccent,
                                            )
                                        }
                                    }
                                }
                                if (fivePlayerModeLabel != null) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = fivePlayerModeColor.copy(alpha = 0.18f),
                                        border = BorderStroke(1.dp, fivePlayerModeColor),
                                        modifier = Modifier.testTag("shelem_hud_team_mode"),
                                    ) {
                                        Text(
                                            text = fivePlayerModeLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                            ),
                                            color = fivePlayerModeColor,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                        )
                                    }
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
                                    testTag = "shelem_hud_last_trick_btn",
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
                                    testTag = "shelem_hud_chat_btn",
                                )
                            }
                            GuildTopHudIconButton(
                                icon = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = if (strings.isPersian) "قوانین بازی" else "Rules",
                                onClick = { showRulesDialog = true },
                                testTag = "shelem_hud_rules_btn",
                            )
                            GuildTopHudIconButton(
                                icon = if (soundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = if (strings.isPersian) "صدا" else "Sound",
                                iconTint = if (soundEnabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.45f),
                                onClick = onToggleSound,
                                testTag = "shelem_hud_sound_btn",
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

            // Main Full-Carpet Playfield: Static Fixed-Geometry Table Stage + Layered Top/Bottom HUD
            val flightCoordinator = rememberCardThrowFlightCoordinator()
            val playfieldDensity = LocalDensity.current.density
            CompositionLocalProvider(LocalCardThrowCoordinator provides flightCoordinator) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                // Static, state-invariant insets derived ONLY from the viewport so the round table
                // stage never stretches, shrinks, or shifts across Bidding, Widow Bury, Solo Trump,
                // two-row/one-row hands, raised cards, or zero cards left.
                // The Playing ribbon (score row + live tug bar + verdict plaque) reaches ~177dp
                // on the narrowest phone, with five-player tables tallest because of the extra
                // team-mode line and four-player tables ~166dp. Three-player tables only get a
                // single threshold lane and no double penalty, so their tallest ribbon is ~149dp;
                // using the 4P/5P inset there leaves a visibly empty band above the table.
                // Reserve that height so the 4P North plaque and the 5P upper seats / thrown
                // cards never sit behind the ribbon. Landscape keeps the old compact inset
                // because vertical space is already tight there.
                val portraitTopInset = when (state.rules.playerCount) {
                    ShelemPlayerCount.THREE -> 160.dp
                    else -> 186.dp
                }
                val staticTopInset = if (maxWidth > maxHeight) 74.dp else portraitTopInset
                val staticBottomInset = (maxHeight * 0.35f).coerceIn(192.dp, 274.dp)

                // 1. Static Round Persian Carpet Table Stage (NEVER resizes on state or card-count changes)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = staticTopInset, bottom = staticBottomInset),
                    contentAlignment = Alignment.Center,
                ) {
                    ShelemRoundTableStage(
                        state = state,
                        viewerSeat = viewerSeat,
                        deckSkin = uiState.deckSkin,
                        tableTheme = activeTableTheme,
                        strings = strings,
                        heldCompletedTrick = uiState.heldCompletedTrick,
                        trickSweepActive = uiState.trickSweepActive,
                        dramaticCue = uiState.dramaticCue,
                        onDismissDramaticCue = onClearDramaticCue,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // 2. Contract, Trump, Live Hand Score & Double-Negative Risk Ribbon (pinned at top)
                ShelemContractRiskRibbon(
                    state = state,
                    strings = strings,
                    onOpenScoreboard = {
                        scoreboardInitialTab = ShelemScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                    viewerSeat = viewerSeat,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(30f),
                )

                // 3. Floating error / event toast pinned cleanly below the top ribbon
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
                        onClick = {
                            if (isError) onClearError() else onClearBanner()
                        },
                        shape = RoundedCornerShape(999.dp),
                        color = if (isError) ShelemPalette.DoubleNegDanger else ShelemPalette.HudPillDark,
                        border = BorderStroke(
                            1.dp,
                            if (isError) IvoryCardSurface.copy(alpha = 0.6f) else ShelemPalette.FiligreeGoldBright,
                        ),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(max = 360.dp)
                            .testTag("shelem_status_toast"),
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

                // 4. Bottom Player Console (Floating Action Dock + Local Identity Strip + Hand)
                // Anchored independently at BottomCenter so appearing/disappearing docks and
                // changing hand sizes NEVER push or stretch the round table above.
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .zIndex(32f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    ShelemFloatingActionDock(
                        state = state,
                        viewerSeat = viewerSeat,
                        canAct = isViewerTurn,
                        bidDraft = bidDraft,
                        onBidDraftChange = { bidDraft = it },
                        onSubmitBid = { amount ->
                            onDispatchAction(ShelemAction.Bid(seat = viewerSeat, amount = amount))
                        },
                        onPassBid = {
                            onDispatchAction(ShelemAction.Pass(seat = viewerSeat))
                        },
                        onProposePartner = { candidateSeat ->
                            onDispatchAction(ShelemAction.ProposePartner(seat = viewerSeat, candidateSeat = candidateSeat))
                        },
                        onGoSolo = {
                            onDispatchAction(ShelemAction.GoSolo(seat = viewerSeat))
                        },
                        onRespondPartner = { accept ->
                            onDispatchAction(ShelemAction.RespondPartner(seat = viewerSeat, accept = accept))
                        },
                        selectedBuryIds = selectedBuryIds,
                        onConfirmBury = {
                            if (selectedBuryIds.size == state.rules.widowSize) {
                                onDispatchAction(
                                    ShelemAction.DiscardWidow(
                                        seat = viewerSeat,
                                        cardIds = selectedBuryIds.toList(),
                                    ),
                                )
                                selectedBuryIds = emptySet()
                            }
                        },
                        onDeclareSoloTrump = { suit ->
                            onDispatchAction(ShelemAction.DeclareTrump(seat = viewerSeat, suit = suit))
                        },
                        raisedCard = raisedCard,
                        onPlayRaisedCard = { cardId ->
                            flightCoordinator.launchCardFromHand(
                                cardId = cardId,
                                velocityYPxPerSec = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * playfieldDensity,
                            )
                            onDispatchAction(ShelemAction.PlayCard(seat = viewerSeat, cardId = cardId))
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
                                    text = strings.seatName(viewerPlayer.name),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isViewerTurn) ShelemPalette.LegalGlowGold else IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (state.declarerSeat == viewerSeat) {
                                    val fiveModeShort = if (state.rules.playerCount == ShelemPlayerCount.FIVE) {
                                        if (state.solo) {
                                            if (strings.isPersian) " · تنها ۱ در ۴" else " · Solo 1v4"
                                        } else {
                                            if (strings.isPersian) " · ۳ در ۲" else " · 3v2"
                                        }
                                    } else {
                                        ""
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ShelemPalette.DeclarerCrownGold.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, ShelemPalette.DeclarerCrownGold),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "★ حاکم$fiveModeShort" else "★ Declarer$fiveModeShort",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = ShelemPalette.DeclarerCrownGold,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                } else if (!state.solo && state.partnerSeat == viewerSeat) {
                                    val partnerModeShort = if (state.rules.playerCount == ShelemPlayerCount.FIVE) {
                                        if (strings.isPersian) " · ۳ در ۲" else " · 3v2"
                                    } else {
                                        ""
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = ShelemPalette.PartnerEmerald.copy(alpha = 0.22f),
                                        border = BorderStroke(1.dp, ShelemPalette.PartnerEmerald),
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "شریک$partnerModeShort" else "Partner$partnerModeShort",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                            color = ShelemPalette.PartnerEmerald,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                        )
                                    }
                                }
                            }

                            val turnHint = when {
                                isBuryMode -> if (strings.isPersian) {
                                    "دفن ${strings.digits(selectedBuryIds.size)}/${strings.digits(state.rules.widowSize)}"
                                } else {
                                    "Bury ${selectedBuryIds.size}/${state.rules.widowSize}"
                                }
                                state.phase == ShelemPhase.PLAYING && isViewerTurn && state.firstLeadPending && state.trumpSuit != null -> {
                                    val t = state.trumpSuit
                                    if (strings.isPersian) {
                                        "کارت اول باید حکم (${t.symbol} ${t.nameFa}) باشد"
                                    } else {
                                        "Lead Hokm (${t.symbol} ${t.nameEn}) first"
                                    }
                                }
                                state.phase == ShelemPhase.PLAYING && state.firstLeadPending -> {
                                    strings.firstLeadDeclaresHokm
                                }
                                state.phase == ShelemPhase.PLAYING && isViewerTurn ->
                                    if (strings.isPersian) "لمس یا کشیدن به بالا" else "Tap twice or swipe up"
                                else -> if (strings.isPersian) "${strings.digits(viewerHand.size)} کارت" else "${viewerHand.size} cards"
                            }
                            Text(
                                text = turnHint,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = ShelemPalette.FiligreeGoldBright.copy(alpha = 0.85f),
                            )
                        }

                        val widowHighlightIds = remember(state.widowCardIds, state.declarerSeat, viewerSeat, state.phase) {
                            if (viewerSeat == state.declarerSeat &&
                                (state.phase == ShelemPhase.WIDOW_DISCARD ||
                                    state.phase == ShelemPhase.SOLO_TRUMP ||
                                    state.phase == ShelemPhase.PLAYING)
                            ) {
                                state.widowCardIds.toSet()
                            } else {
                                emptySet()
                            }
                        }

                        ShelemFannedHand(
                            cards = viewerHand,
                            legalCardIds = legalCardIds,
                            selectedBuryIds = selectedBuryIds,
                            raisedCardId = raisedCardId,
                            trumpSuit = state.trumpSuit,
                            deckSkin = uiState.deckSkin,
                            isPersian = strings.isPersian,
                            isBuryMode = isBuryMode,
                            canInteract = canInteractWithHand,
                            onRaiseCard = { raisedCardId = it },
                            onPlayCard = { cardId ->
                                onDispatchAction(ShelemAction.PlayCard(seat = viewerSeat, cardId = cardId))
                                raisedCardId = null
                            },
                            onToggleBuryCard = { cardId ->
                                val next = selectedBuryIds.toMutableSet()
                                if (cardId in next) {
                                    next.remove(cardId)
                                } else if (next.size < state.rules.widowSize) {
                                    next.add(cardId)
                                }
                                selectedBuryIds = next
                            },
                            widowPickedIds = widowPickedIds,
                            originHighlightedIds = widowHighlightIds,
                            originBadgeLabel = if (strings.isPersian) "زمین" else "WIDOW",
                            originAccentColor = ShelemPalette.FiligreeGoldBright,
                        )
                    }
                }

                // 5. Non-clipping top-Z GPU card flight overlay bridging hand/dock to felt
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
                    id = "shelem_scoreboard",
                    title = strings.scoreboard,
                    subtitle = if (strings.isPersian) "جدول امتیازات، تعهد و راهنمای منفی دوبرابر" else "Standings, contract & Double-Negative guide",
                    icon = Icons.Default.Scoreboard,
                    accent = BurnishedGold,
                    testTag = "shelem_menu_scoreboard_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = ShelemScoreboardTab.STANDINGS
                        showScoreboardDialog = true
                    },
                ),
            )
            add(
                GuildMenuActionItem(
                    id = "shelem_past_rounds",
                    title = if (strings.isPersian) "تاریخچه دورهای گذشته" else "Past Rounds Log",
                    subtitle = if (strings.isPersian) {
                        "${strings.digits(state.roundHistory.size)} دور ثبت‌شده · وضعیت کامل هر دور"
                    } else {
                        "${state.roundHistory.size} completed round(s) · Full round summaries"
                    },
                    icon = Icons.Default.History,
                    accent = BurnishedGoldBright,
                    testTag = "shelem_menu_past_rounds_btn",
                    onClick = {
                        showMenuSheet = false
                        scoreboardInitialTab = ShelemScoreboardTab.PAST_ROUNDS
                        showScoreboardDialog = true
                    },
                ),
            )
            if (state.lastTrick != null) {
                add(
                    GuildMenuActionItem(
                        id = "shelem_last_trick",
                        title = if (strings.isPersian) "مشاهده دست قبلی" else "Inspect Last Trick",
                        subtitle = if (strings.isPersian) "کارت‌های بازی‌شده در دور پیشین" else "Review cards played in the previous trick",
                        icon = Icons.Default.History,
                        accent = ImperialJade,
                        testTag = "shelem_menu_last_trick_btn",
                        onClick = {
                            showMenuSheet = false
                            showLastTrickDialog = true
                        },
                    ),
                )
            }
            add(
                GuildMenuActionItem(
                    id = "shelem_look_studio",
                    title = if (strings.isPersian) "ظاهر میز و کارت‌ها" else "Table & Deck Studio",
                    subtitle = "${activeTableTheme.title(strings.isPersian)} · ${uiState.deckSkin.title(strings.isPersian)}",
                    icon = Icons.Default.Palette,
                    accent = BurnishedGoldBright,
                    testTag = "shelem_menu_look_studio_btn",
                    onClick = {
                        showMenuSheet = false
                        showLookStudioDialog = true
                    },
                ),
            )
            if (isAuthoritative && state.phase == ShelemPhase.BIDDING) {
                add(
                    GuildMenuActionItem(
                        id = "shelem_redeal",
                        title = if (strings.isPersian) "پخش مجدد دست" else "Redeal Hand",
                        subtitle = if (strings.isPersian) "بُر زدن دوباره و شروع حراج تازه" else "Shuffle fresh cards and restart bidding",
                        icon = Icons.Default.Refresh,
                        accent = BurnishedGold,
                        testTag = "shelem_menu_redeal_btn",
                        onClick = {
                            showMenuSheet = false
                            onDispatchAction(ShelemAction.Redeal)
                        },
                    ),
                )
            }
            if (isAuthoritative && state.phase == ShelemPhase.HAND_SCORING) {
                add(
                    GuildMenuActionItem(
                        id = "shelem_next_hand",
                        title = if (strings.isPersian) "پخش دست بعدی" else "Deal Next Hand",
                        subtitle = if (strings.isPersian) "شروع دست جدید با امتیاز فعلی" else "Advance to the next hand",
                        icon = Icons.Default.PlayArrow,
                        accent = ImperialJade,
                        testTag = "shelem_menu_next_hand_btn",
                        onClick = {
                            showMenuSheet = false
                            onDispatchAction(ShelemAction.NextHand)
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
            showRoomChat = state.mode == ShelemPlayMode.ONLINE && !uiState.activeOnlineRoomCode.isNullOrBlank(),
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
        ShelemScoreboardDialog(
            state = state,
            strings = strings,
            initialTab = scoreboardInitialTab,
            onDismiss = { showScoreboardDialog = false },
            deckSkin = uiState.deckSkin,
            viewerSeat = viewerSeat,
        )
    }

    val lastTrick = state.lastTrick
    if (showLastTrickDialog && lastTrick != null) {
        ShelemLastTrickDialog(
            state = state,
            lastTrick = lastTrick,
            deckSkin = uiState.deckSkin,
            strings = strings,
            onDismiss = { showLastTrickDialog = false },
            viewerSeat = viewerSeat,
        )
    }

    if (showLookStudioDialog) {
        ShelemLookStudioDialog(
            selectedTheme = activeTableTheme,
            selectedDeck = uiState.deckSkin,
            strings = strings,
            onSelectTheme = onSelectTableTheme,
            onSelectDeck = onSelectDeckSkin,
            canEditTableFelt = isAuthoritative,
            onDismiss = { showLookStudioDialog = false },
        )
    }

    if (showRulesDialog) {
        ShelemRulesCodexDialog(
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

    // Pass-and-play privacy handover curtain
    val curtainSeat = uiState.privacyCurtainSeat
    if (curtainSeat != null) {
        state.playerAt(curtainSeat)?.let { handoverPlayer ->
            ShelemPrivacyHandoverOverlay(
                player = handoverPlayer,
                strings = strings,
                onRevealHand = onDismissPrivacyCurtain,
            )
        }
    }

    // Hand Scoring Breakdown (waits until final trick finishes its 1.2s hold + sweep)
    if (state.phase == ShelemPhase.HAND_SCORING &&
        state.lastRoundSummary != null &&
        curtainSeat == null &&
        uiState.heldCompletedTrick == null
    ) {
        ShelemHandSummaryDialog(
            state = state,
            summary = state.lastRoundSummary,
            deckSkin = uiState.deckSkin,
            canAdvance = isAuthoritative,
            strings = strings,
            onDealNextHand = { onDispatchAction(ShelemAction.NextHand) },
        )
    }

    // Match Victory / Final Standings (waits until final trick finishes its 1.2s hold + sweep)
    if (state.phase == ShelemPhase.MATCH_OVER && uiState.heldCompletedTrick == null) {
        ShelemMatchOverDialog(
            state = state,
            strings = strings,
            onPlayAgain = if (state.mode == ShelemPlayMode.PASS_AND_PLAY) onRestartLocalMatch else null,
            onReturnToHall = onLeaveTable,
        )
    }

    // Leave / Host Terminate Confirmation
    if (showLeaveConfirm) {
        if ((state.mode == ShelemPlayMode.ONLINE || state.mode == ShelemPlayMode.NEARBY) && isCurrentUserHost) {
            HostLeaveOrTerminateDialog(
                isPersian = strings.isPersian,
                isOnline = state.mode == ShelemPlayMode.ONLINE,
                isLobby = false,
                onTerminateGame = {
                    showLeaveConfirm = false
                    onTerminateHostMatch()
                },
                onLeaveKeepOpen = if (state.mode == ShelemPlayMode.ONLINE && onLeaveKeepOpen != null) {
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
                title = if (strings.isPersian) "خروج از میز شلم؟" else "Leave Shelem Table?",
                body = if (state.mode == ShelemPlayMode.PASS_AND_PLAY) {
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
                restartLabel = if (state.mode == ShelemPlayMode.PASS_AND_PLAY) {
                    if (strings.isPersian) "شروع مجدد" else "Restart Match"
                } else {
                    null
                },
                onRestart = if (state.mode == ShelemPlayMode.PASS_AND_PLAY) {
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
