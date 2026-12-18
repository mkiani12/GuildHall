package com.example.games.monopoly.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.LocalAppStrings
import com.example.core.registry.GuildPlayMode
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerBg
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.OnLacquerRed
import com.example.core.theme.WarmIvoryText
import com.example.core.ui.GuildInGameMenuSheet
import com.example.core.ui.GuildMenuActionItem
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.MonopolyStrings
import com.example.games.monopoly.ui.components.MonopolyAuctionOverlay
import com.example.games.monopoly.ui.components.MonopolyBoardCanvas
import com.example.games.monopoly.ui.components.MonopolyCommandDock
import com.example.games.monopoly.ui.components.MonopolyDeedInspectorDialog
import com.example.games.monopoly.ui.components.MonopolyDrawnCardBanner
import com.example.games.monopoly.ui.components.MonopolyIncomingTradeCard
import com.example.games.monopoly.ui.components.MonopolyLandscapeTopHud
import com.example.games.monopoly.ui.components.MonopolyLogsDialog
import com.example.games.monopoly.ui.components.MonopolyPassDeviceCurtain
import com.example.games.monopoly.ui.components.MonopolyRulesDialog
import com.example.games.monopoly.ui.components.MonopolyTradeDrawer
import com.example.games.monopoly.ui.components.MonopolyVictoryOverlay
import com.example.games.monopoly.viewmodel.MonopolyUiState

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Full-screen Landscape Match Workspace for Monopoly Classic.
 * Locks orientation to `SCREEN_ORIENTATION_SENSOR_LANDSCAPE` while active and restores on exit.
 */
@Composable
fun MonopolyMatchWorkspaceScreen(
    uiState: MonopolyUiState,
    canLocalControlTurn: Boolean,
    canLocalBidAuction: Boolean,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onToggleSound: () -> Unit,
    onOpenChat: () -> Unit,
    onBoardSpaceTapped: (Int) -> Unit,
    onDismissInspectedSpace: () -> Unit,
    onDismissHandoff: () -> Unit,
    onRollDice: () -> Unit,
    onPayJailBail: () -> Unit,
    onUseJailCard: () -> Unit,
    onBuyProperty: () -> Unit,
    onDeclineProperty: () -> Unit,
    onPlaceAuctionBid: (Int) -> Unit,
    onPassAuction: () -> Unit,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onOpenTradeDrawer: () -> Unit,
    onCloseTradeDrawer: () -> Unit,
    onSelectTradePartner: (String) -> Unit,
    onTradeOfferCashChange: (Int) -> Unit,
    onTradeRequestCashChange: (Int) -> Unit,
    onTradeOfferJailChange: (Int) -> Unit,
    onTradeRequestJailChange: (Int) -> Unit,
    onSubmitTradeOffer: () -> Unit,
    onRespondTrade: (Boolean) -> Unit,
    onSettleDebt: () -> Unit,
    onDeclareBankruptcy: () -> Unit,
    onEndTurn: () -> Unit,
    onToggleLogs: (Boolean) -> Unit,
    onToggleRules: (Boolean) -> Unit,
    onConcludeByNetWorth: () -> Unit,
    onPlayAgain: () -> Unit,
    onLeaveMatch: () -> Unit,
) {
    val context = LocalContext.current
    val appStrings = LocalAppStrings.current
    val isPersian = appStrings.isPersian
    val state = uiState.matchState ?: return

    var dockExpanded by rememberSaveable { mutableStateOf(true) }
    var showMatchMenu by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    // Landscape orientation lock (matching Chinatown, Risk & Dead of Winter)
    DisposableEffect(Unit) {
        val activity = context.findActivity()
        val previousOrientation = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            activity?.requestedOrientation = previousOrientation
        }
    }

    BackHandler {
        when {
            uiState.inspectedSpaceIndex != null -> onDismissInspectedSpace()
            uiState.tradeDraft.open -> onCloseTradeDrawer()
            uiState.showLogsDialog -> onToggleLogs(false)
            uiState.showRulesDialog -> onToggleRules(false)
            showMatchMenu -> showMatchMenu = false
            else -> showLeaveConfirm = true
        }
    }

    val phase = state.phaseEnum()
    val modeLabel = when (uiState.playMode) {
        GuildPlayMode.PASS_AND_PLAY -> if (isPersian) "بازی نوبتی" else "Pass & Play"
        GuildPlayMode.NEARBY_LOCAL -> if (isPersian) "شبکه نزدیک" else "Nearby Local"
        GuildPlayMode.ONLINE -> if (isPersian) "اتاق آنلاین" else "Online Room"
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(MahoganyInk, DarkLacquerBg)))
            .testTag("monopoly_match_workspace"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Slim Chinatown-style Landscape Top HUD
            MonopolyLandscapeTopHud(
                state = state,
                viewingPlayerId = uiState.viewingPlayerId,
                soundEnabled = soundEnabled,
                showChatButton = showChatButton,
                unreadChatCount = unreadChatCount,
                isPersian = isPersian,
                onBackPressed = { showLeaveConfirm = true },
                onOpenLogs = { onToggleLogs(true) },
                onShowRules = { onToggleRules(true) },
                onOpenChat = onOpenChat,
                onToggleSound = onToggleSound,
                onOpenMatchMenu = { showMatchMenu = true },
            )

            // 2. Main Landscape Tabletop Stage (Board Left/Center + Collapsible Dock/Trade Drawer Right)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Board Stage
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center,
                ) {
                    MonopolyBoardCanvas(
                        state = state,
                        tradeDraft = uiState.tradeDraft,
                        inspectedSpaceIndex = uiState.inspectedSpaceIndex,
                        isPersian = isPersian,
                        onSpaceTapped = onBoardSpaceTapped,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Drawn Chance / Community Chest card callout
                    val drawnCard = state.lastDrawnCard
                    if (drawnCard != null && phase != MonopolyPhase.AUCTION) {
                        MonopolyDrawnCardBanner(
                            card = drawnCard,
                            isPersian = isPersian,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp)
                                .widthIn(max = 260.dp),
                        )
                    }

                    // Incoming Trade Offer floating review card
                    val pendingTrade = state.pendingTrade
                    if (pendingTrade != null && pendingTrade.status == "PENDING") {
                        val isRecipient = uiState.playMode == GuildPlayMode.PASS_AND_PLAY ||
                            pendingTrade.toPlayerId == uiState.viewingPlayerId
                        val isSender = pendingTrade.fromPlayerId == uiState.viewingPlayerId
                        if (isRecipient || isSender) {
                            MonopolyIncomingTradeCard(
                                state = state,
                                trade = pendingTrade,
                                canAcceptOrDecline = isRecipient,
                                isSenderOnly = isSender && !isRecipient,
                                isPersian = isPersian,
                                onAccept = { onRespondTrade(true) },
                                onDecline = { onRespondTrade(false) },
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(10.dp)
                                    .widthIn(max = 360.dp),
                            )
                        }
                    }

                    // Slim expand/collapse dock pill handle
                    if (!uiState.tradeDraft.open) {
                        Surface(
                            shape = RoundedCornerShape(topStart = 10.dp, bottomStart = 10.dp),
                            color = DarkLacquerSurface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                            modifier = Modifier.align(Alignment.CenterEnd),
                        ) {
                            IconButton(
                                onClick = { dockExpanded = !dockExpanded },
                                modifier = Modifier.testTag("monopoly_dock_toggle_btn"),
                            ) {
                                Icon(
                                    imageVector = if (dockExpanded) Icons.Default.ChevronRight else Icons.Default.ChevronLeft,
                                    contentDescription = if (dockExpanded) "Collapse Dock" else "Expand Dock",
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }

                // Right Command Dock OR Slide-Over Tap-on-Board Trade Drawer
                val activeActorId = if (phase == MonopolyPhase.DEBT_RECOVERY) {
                    state.pendingDebt?.debtorId
                } else {
                    state.activePlayer?.id
                }
                AnimatedVisibility(visible = uiState.tradeDraft.open || dockExpanded) {
                    if (uiState.tradeDraft.open && activeActorId != null) {
                        MonopolyTradeDrawer(
                            state = state,
                            actorId = activeActorId,
                            draft = uiState.tradeDraft,
                            isPersian = isPersian,
                            onSelectPartner = onSelectTradePartner,
                            onOfferCashChange = onTradeOfferCashChange,
                            onRequestCashChange = onTradeRequestCashChange,
                            onOfferJailChange = onTradeOfferJailChange,
                            onRequestJailChange = onTradeRequestJailChange,
                            onSubmitOffer = onSubmitTradeOffer,
                            onClose = onCloseTradeDrawer,
                            modifier = Modifier.width(284.dp),
                        )
                    } else {
                        MonopolyCommandDock(
                            state = state,
                            viewingPlayerId = uiState.viewingPlayerId,
                            canControlActiveTurn = canLocalControlTurn,
                            botThinking = uiState.botThinking,
                            isPersian = isPersian,
                            onRollDice = onRollDice,
                            onPayJailBail = onPayJailBail,
                            onUseJailCard = onUseJailCard,
                            onBuyProperty = onBuyProperty,
                            onDeclineProperty = onDeclineProperty,
                            onSettleDebt = onSettleDebt,
                            onDeclareBankruptcy = onDeclareBankruptcy,
                            onEndTurn = onEndTurn,
                            onOpenTradeDrawer = onOpenTradeDrawer,
                            onInspectSpace = onBoardSpaceTapped,
                            onBuildHouse = onBuildHouse,
                            onSellHouse = onSellHouse,
                            onMortgage = onMortgage,
                            onUnmortgage = onUnmortgage,
                            modifier = Modifier.width(264.dp),
                        )
                    }
                }
            }
        }

        // 3. Modals & Overlays
        val auction = state.activeAuction
        if (phase == MonopolyPhase.AUCTION && auction != null) {
            MonopolyAuctionOverlay(
                state = state,
                auction = auction,
                canLocalBid = canLocalBidAuction,
                isPersian = isPersian,
                onPlaceBid = onPlaceAuctionBid,
                onPass = onPassAuction,
            )
        }

        val inspectedIdx = uiState.inspectedSpaceIndex
        if (inspectedIdx != null) {
            MonopolyDeedInspectorDialog(
                state = state,
                spaceIndex = inspectedIdx,
                canManage = canLocalControlTurn,
                activePlayerId = state.activePlayer?.id,
                isPersian = isPersian,
                onBuildHouse = onBuildHouse,
                onSellHouse = onSellHouse,
                onMortgage = onMortgage,
                onUnmortgage = onUnmortgage,
                onDismiss = onDismissInspectedSpace,
            )
        }

        val handoff = uiState.handoffPlayerName
        if (handoff != null) {
            MonopolyPassDeviceCurtain(
                nextPlayerName = handoff,
                isPersian = isPersian,
                onReveal = onDismissHandoff,
            )
        }

        if (uiState.showLogsDialog) {
            MonopolyLogsDialog(
                state = state,
                isPersian = isPersian,
                onDismiss = { onToggleLogs(false) },
            )
        }

        if (uiState.showRulesDialog) {
            MonopolyRulesDialog(
                isPersian = isPersian,
                onDismiss = { onToggleRules(false) },
            )
        }

        if (phase == MonopolyPhase.GAME_OVER) {
            MonopolyVictoryOverlay(
                state = state,
                isPersian = isPersian,
                onPlayAgain = onPlayAgain,
                onExit = onLeaveMatch,
            )
        }

        if (showMatchMenu) {
            GuildInGameMenuSheet(
                gameTitle = MonopolyStrings.gameTitle(isPersian),
                statusLabel = "${MonopolyStrings.roundLabel(isPersian, state.roundNumber)} · ${MonopolyStrings.phaseLabel(phase, isPersian)}",
                modeLabel = modeLabel,
                soundEnabled = soundEnabled,
                onToggleSound = onToggleSound,
                onOpenRules = {
                    showMatchMenu = false
                    onToggleRules(true)
                },
                onLeaveTable = {
                    showMatchMenu = false
                    showLeaveConfirm = true
                },
                onDismiss = { showMatchMenu = false },
                showRoomChat = showChatButton,
                unreadChatCount = unreadChatCount,
                onOpenRoomChat = {
                    showMatchMenu = false
                    onOpenChat()
                },
                gameActions = listOf(
                    GuildMenuActionItem(
                        id = "monopoly_logs",
                        title = MonopolyStrings.logsTitle(isPersian),
                        icon = Icons.Default.History,
                        onClick = {
                            showMatchMenu = false
                            onToggleLogs(true)
                        },
                    ),
                    GuildMenuActionItem(
                        id = "monopoly_end_net_worth",
                        title = MonopolyStrings.endMatchByNetWorth(isPersian),
                        icon = Icons.Default.EmojiEvents,
                        onClick = {
                            showMatchMenu = false
                            onConcludeByNetWorth()
                        },
                    ),
                ),
            )
        }

        if (showLeaveConfirm) {
            AlertDialog(
                onDismissRequest = { showLeaveConfirm = false },
                containerColor = DarkLacquerSurface,
                title = {
                    Text(
                        text = if (isPersian) "خروج از مسابقه؟" else "Leave Monopoly Table?",
                        color = BurnishedGoldBright,
                        fontWeight = FontWeight.Black,
                    )
                },
                text = {
                    Text(
                        text = if (isPersian) {
                            "پیشرفت بازی نوبتی شما به‌صورت خودکار ذخیره می‌شود و بعداً می‌توانید ادامه دهید."
                        } else {
                            "Local Pass-and-Play progress is auto-saved so you can resume later."
                        },
                        color = WarmIvoryText,
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showLeaveConfirm = false
                            onLeaveMatch()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed, contentColor = OnLacquerRed),
                        modifier = Modifier.testTag("monopoly_confirm_leave_btn"),
                    ) {
                        Text(appStrings.leaveButton, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showLeaveConfirm = false }) {
                        Text(appStrings.cancelLabel, color = BurnishedGoldBright)
                    }
                },
            )
        }
    }
}
