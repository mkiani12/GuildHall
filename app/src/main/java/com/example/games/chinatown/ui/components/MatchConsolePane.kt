package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownBotDiplomacy
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BuildingPlacementState
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft

/**
 * Spacious, ergonomic Chinatown Tabletop Tools & Inventory Console:
 * - Supports 3 portrait detents ([ConsoleDetent.PEEK], [ConsoleDetent.SPLIT], [ConsoleDetent.EXPANDED])
 *   plus responsive tablet side-by-side mode.
 * - Eliminates duplicate CTAs and crowded stacks so players can effortlessly browse and act on
 *   deeds, shop tiles, owned plots, trade offers, ledger entries, and clan standings.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchConsolePane(
    gameState: GameState,
    viewingPlayer: PlayerState,
    uiState: SessionUiState,
    selectedTab: Int,
    consoleDetent: ConsoleDetent,
    isWide: Boolean = false,
    handBadgeCount: Int,
    incomingOfferCount: Int,
    totalPendingOfferCount: Int,
    unreadLedgerCount: Int,
    onChangeDetent: (ConsoleDetent) -> Unit,
    onSelectTab: (Int) -> Unit,
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onFocusLotBlock: (Int) -> Unit = {},
    onUpdateTradeDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendTradeOffer: () -> Unit,
    onRespondTradeOffer: (String, Boolean) -> Unit,
    onCounterTradeOffer: (TradeOffer) -> Unit,
    onOpenTradeDeskModal: () -> Unit,
    onToggleDoneTrading: (Boolean) -> Unit,
    onToggleDoneBuilding: (Boolean) -> Unit,
    onUndoLastBuild: () -> Unit = {},
    onUndoAllBuilds: () -> Unit = {},
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val phase = gameState.phaseEnum()
    val isFullScreen = consoleDetent == ConsoleDetent.EXPANDED
    val isPeek = consoleDetent == ConsoleDetent.PEEK && !isWide

    val consoleSurfaceColor = if (isDark) ChinatownPalette.Mahogany_FF1F1613 else IvoryCardSurface
    val consoleBorderColor by animateColorAsState(
        targetValue = if (isFullScreen) BurnishedGold else if (isDark) BurnishedGold.copy(alpha = 0.42f) else HairlineSepia,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "consoleBorderColor",
    )
    val consoleElevation by animateDpAsState(
        targetValue = if (isFullScreen) 8.dp else 3.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "consoleElevation",
    )
    val consoleCornerRadius by animateDpAsState(
        targetValue = if (isFullScreen) 14.dp else 18.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "consoleCornerRadius",
    )

    Surface(
        shape = RoundedCornerShape(consoleCornerRadius),
        color = consoleSurfaceColor,
        border = BorderStroke(1.2.dp, consoleBorderColor),
        shadowElevation = consoleElevation,
        modifier = modifier.testTag("match_console_pane"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Streamlined PhaseActionBar (3dp progress track + drag handle + action row + 4 tabs)
            PhaseActionBar(
                gameState = gameState,
                viewingPlayer = viewingPlayer,
                selectedKeepLots = uiState.selectedKeepLots,
                selectedShopToBuild = uiState.selectedShopToBuild,
                selectedTab = selectedTab,
                handBadgeCount = handBadgeCount,
                incomingOfferCount = incomingOfferCount,
                totalPendingOfferCount = totalPendingOfferCount,
                unreadLedgerCount = unreadLedgerCount,
                consoleDetent = consoleDetent,
                isWide = isWide,
                onSelectTab = onSelectTab,
                onChangeDetent = onChangeDetent,
                onConfirmKeepLots = {
                    haptics.milestoneConfirm()
                    onConfirmKeepLots()
                },
                onDrawShops = {
                    haptics.drawTiles()
                    onDrawShops()
                },
                onToggleDoneTrading = {
                    haptics.milestoneConfirm()
                    onToggleDoneTrading(!viewingPlayer.doneTrading)
                },
                onToggleDoneBuilding = {
                    haptics.milestoneConfirm()
                    onToggleDoneBuilding(!viewingPlayer.doneBuilding)
                },
            )

            // When collapsed to Peek (Map Focus), hide body completely so the board dominates!
            if (!isPeek) {
                // 2. Pass-and-Play human seat switcher during Trade phase
                if (gameState.modeEnum() == GameMode.PASS_AND_PLAY &&
                    phase == GamePhase.TRADE &&
                    gameState.players.count { !it.isBot } > 1
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isDark) ChinatownPalette.Mahogany_FF2A1D19 else ParchmentSurface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.actingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        gameState.players.filter { !it.isBot }.forEach { p ->
                            val active = p.id == viewingPlayer.id
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (!active) {
                                        haptics.cardTap()
                                        onSwitchPassAndPlayPlayer(p.id)
                                    }
                                },
                                leadingIcon = {
                                    PixelAvatarMedallion(
                                        avatarId = p.avatarId,
                                        ringColor = clanColor(p.colorIndex),
                                        size = 20.dp,
                                        isActive = active,
                                    )
                                },
                                label = { Text(p.name.take(10), style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.height(32.dp),
                            )
                        }
                    }
                }

                HorizontalDivider(
                    color = if (isDark) BurnishedGold.copy(alpha = 0.22f) else HairlineSepia,
                )

                // 3. Generous, Uncluttered Scrollable Tab Workspace
                AnimatedContent(
                    targetState = isFullScreen to selectedTab,
                    transitionSpec = {
                        val (prevFull, prevTab) = initialState
                        val (nextFull, nextTab) = targetState
                        when {
                            prevFull != nextFull && nextFull -> {
                                (slideInVertically(
                                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                                    initialOffsetY = { (it / 12).coerceAtMost(72) },
                                ) + fadeIn(tween(200))) togetherWith (slideOutVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    targetOffsetY = { -(it / 16).coerceAtMost(40) },
                                ) + fadeOut(tween(140)))
                            }
                            prevFull != nextFull && !nextFull -> {
                                (slideInVertically(
                                    animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                                    initialOffsetY = { -(it / 12).coerceAtMost(60) },
                                ) + fadeIn(tween(190))) togetherWith (slideOutVertically(
                                    animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                    targetOffsetY = { (it / 16).coerceAtMost(48) },
                                ) + fadeOut(tween(140)))
                            }
                            else -> {
                                val dir = if (nextTab >= prevTab) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = tween(durationMillis = 190, easing = FastOutSlowInEasing),
                                    initialOffsetX = { dir * (it / 14).coerceAtMost(40) },
                                ) + fadeIn(tween(180))) togetherWith (slideOutHorizontally(
                                    animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                                    targetOffsetX = { -dir * (it / 18).coerceAtMost(28) },
                                ) + fadeOut(tween(130)))
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    label = "consoleModeAndTabContent",
                ) { (fullScreenMode, activeTab) ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        when (activeTab) {
                            0 -> PhaseAndHandPanel(
                                gameState = gameState,
                                viewingPlayer = viewingPlayer,
                                selectedKeepLots = uiState.selectedKeepLots,
                                selectedShopToBuild = uiState.selectedShopToBuild,
                                isExpandedLayout = fullScreenMode || isWide,
                                onToggleKeepLot = onToggleKeepLot,
                                onConfirmKeepLots = onConfirmKeepLots,
                                onDrawShops = onDrawShops,
                                onSelectShopToBuild = { shopType ->
                                    onSelectShopToBuild(shopType)
                                    // If player picked a shop to place while in full-screen, smoothly return to Split so the map is visible!
                                    if (shopType != null && fullScreenMode && !isWide && phase == GamePhase.BUILD) {
                                        onChangeDetent(ConsoleDetent.SPLIT)
                                    }
                                },
                                onFocusLotBlock = { lotId ->
                                    onFocusLotBlock(lotId)
                                    if (fullScreenMode && !isWide) {
                                        onChangeDetent(ConsoleDetent.SPLIT)
                                    }
                                },
                                onUndoLastBuild = onUndoLastBuild,
                                onUndoAllBuilds = onUndoAllBuilds,
                            )
                            1 -> TradeDeskPanel(
                                gameState = gameState,
                                viewingPlayer = viewingPlayer,
                                tradeDraft = uiState.tradeDraft,
                                onUpdateDraft = onUpdateTradeDraft,
                                onSendOffer = onSendTradeOffer,
                                onRespondOffer = onRespondTradeOffer,
                                onCounterOffer = onCounterTradeOffer,
                                onToggleDoneTrading = onToggleDoneTrading,
                                onOpenTradeDeskModal = onOpenTradeDeskModal,
                                isFullScreen = fullScreenMode,
                                showDoneTradingHeader = false,
                            )
                            2 -> LedgerFeedPanel(gameState = gameState)
                            3 -> ClansStandingsPanel(
                                gameState = gameState,
                                viewingPlayerId = viewingPlayer.id,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhaseAndHandPanel(
    gameState: GameState,
    viewingPlayer: PlayerState,
    selectedKeepLots: Set<Int>,
    selectedShopToBuild: String?,
    isExpandedLayout: Boolean,
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onFocusLotBlock: (Int) -> Unit,
    onUndoLastBuild: () -> Unit,
    onUndoAllBuilds: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)

    val ownedLots = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id)
    }
    val vacantCount = remember(ownedLots) { ownedLots.count { it.businessType == null } }
    val projectedIncome = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.projectedIncomeForPlayer(gameState, viewingPlayer.id)
    }

    // 1. Sleek 1-Line Player Portfolio Ribbon (instant inventory metrics without clutter)
    PortfolioSummaryRibbon(
        cash = viewingPlayer.cash,
        ownedLotsCount = ownedLots.size,
        vacantLotsCount = vacantCount,
        shopHandCount = viewingPlayer.shopHand.size,
        projectedIncome = projectedIncome,
    )

    // 2. Context-Sensitive Phase Tool Card (Zero duplicate full-width CTA walls!)
    when (phase) {
        GamePhase.DEAL_LOTS -> {
            if (viewingPlayer.lotSelectionDone) {
                ConsoleStatusCard(
                    title = strings.plotsClaimedTitle,
                    body = strings.plotsClaimedWaiting,
                )
            } else {
                val needed = minOf(quota.keepLots, viewingPlayer.dealtLotIds.size)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.tapGlowingLotsHint,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onConfirmKeepLots()
                        },
                        enabled = selectedKeepLots.size == needed,
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(38.dp)
                            .testTag("confirm_keep_lots_button"),
                    ) {
                        Text(
                            text = "${strings.digits(selectedKeepLots.size)}/${strings.digits(needed)}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                        )
                    }
                }
                if (isExpandedLayout) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        viewingPlayer.dealtLotIds.forEach { lotId ->
                            BuildingDeedCard(
                                lotId = lotId,
                                selected = lotId in selectedKeepLots,
                                onClick = {
                                    haptics.cardTap()
                                    onToggleKeepLot(lotId)
                                },
                            )
                        }
                    }
                } else {
                    // Horizontal tactile deed strip in Split View keeps vertical scrolling effortless
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        viewingPlayer.dealtLotIds.forEach { lotId ->
                            BuildingDeedCard(
                                lotId = lotId,
                                selected = lotId in selectedKeepLots,
                                onClick = {
                                    haptics.cardTap()
                                    onToggleKeepLot(lotId)
                                },
                            )
                        }
                    }
                }
            }
        }

        GamePhase.DRAW_SHOPS -> {
            if (viewingPlayer.shopsDrawnThisYear) {
                ConsoleStatusCard(
                    title = strings.shopsDrawnTitle,
                    body = strings.shopsDrawnWaiting,
                )
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isDark) ChinatownPalette.Sepia_FF31221B else BurnishedGoldContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = String.format(strings.yearShopDrawTitle, strings.digits(gameState.year)),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) BurnishedGoldBright else MahoganyInk,
                            )
                            Text(
                                text = String.format(
                                    strings.drawShopsHint,
                                    strings.digits(quota.drawShops),
                                    strings.digits(gameState.shopBag.size),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                haptics.drawTiles()
                                onDrawShops()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(42.dp)
                                .testTag("draw_shops_button"),
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = String.format(strings.drawShopsButton, strings.digits(quota.drawShops)),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }

        GamePhase.BUILD -> {
            val placementState = gameState.buildingPlacementStateFor(viewingPlayer.id)
            val selectedBiz = selectedShopToBuild?.let { BusinessType.fromNameSafe(it) }
            if (selectedBiz != null && !viewingPlayer.doneBuilding) {
                // Active Placement Guidance Pill (compact 1-row banner with quick cancel)
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = ImperialJade.copy(alpha = if (isDark) 0.24f else 0.14f),
                    border = BorderStroke(1.2.dp, ImperialJade),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BusinessEmblemIcon(
                            businessType = selectedBiz,
                            tint = Color(selectedBiz.colorHex),
                            size = 18.dp,
                        )
                        Text(
                            text = String.format(strings.tapGreenVacantHint, strings.businessName(selectedBiz)),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDark) IvoryCardSurface else MahoganyInk,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onSelectShopToBuild(null)
                            },
                            shape = CircleShape,
                            color = ImperialJade.copy(alpha = 0.2f),
                            modifier = Modifier.size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = strings.cancelLabel,
                                    tint = if (isDark) IvoryCardSurface else MahoganyInk,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Compact Staged Build Undo/Reset Row (only shown when player has unfinalized builds)
            if (!viewingPlayer.doneBuilding && placementState.canUndo) {
                val maxHistory = BuildingPlacementState.MAX_UNDO_HISTORY
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = if (isDark) ChinatownPalette.Sepia_FF30231B else BurnishedGoldContainer.copy(alpha = 0.42f),
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chinatown_staged_builds_card"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onUndoLastBuild()
                            },
                            border = BorderStroke(1.1.dp, BurnishedGold),
                            shape = RoundedCornerShape(9.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .testTag("chinatown_undo_build_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = null,
                                tint = if (isDark) BurnishedGoldBright else MahoganyInk,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = String.format(
                                    strings.undoCountFormat,
                                    strings.digits(placementState.undoCount),
                                    strings.digits(maxHistory),
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isDark) IvoryCardSurface else MahoganyInk,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (placementState.undoCount > 1) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onUndoAllBuilds()
                                },
                                border = BorderStroke(1.1.dp, LacquerRed.copy(alpha = 0.75f)),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .testTag("chinatown_reset_builds_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.RestartAlt,
                                    contentDescription = null,
                                    tint = LacquerRed,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.resetAllLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = LacquerRed,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        else -> Unit
    }

    // 3. Spacious Shop Tile Inventory Section
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "${strings.yourShopTilesHeader} (${strings.digits(viewingPlayer.shopHand.size)})",
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (phase == GamePhase.BUILD && viewingPlayer.shopHand.isNotEmpty() && !viewingPlayer.doneBuilding) {
            Text(
                text = strings.tapTileToBuildHint,
                style = MaterialTheme.typography.labelSmall,
                color = ImperialJade,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }

    if (viewingPlayer.shopHand.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = if (isDark) ChinatownPalette.Mahogany_FF281D19 else ParchmentSurface,
            border = BorderStroke(0.8.dp, if (isDark) BurnishedGold.copy(alpha = 0.25f) else HairlineSepia),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = strings.noUnplacedShops,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            )
        }
    } else {
        val groupedEntries = remember(viewingPlayer.shopHand) {
            viewingPlayer.shopHand.groupingBy { it }.eachCount().entries.toList()
        }
        if (isExpandedLayout) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                groupedEntries.forEach { (typeName, count) ->
                    val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
                    val isSelected = selectedShopToBuild == typeName && phase == GamePhase.BUILD
                    ShopTileToken(
                        businessType = biz,
                        count = count,
                        selected = isSelected,
                        onClick = {
                            if (phase == GamePhase.BUILD) {
                                haptics.cardTap()
                                onSelectShopToBuild(if (isSelected) null else typeName)
                            }
                        },
                        modifier = Modifier.testTag("hand_shop_$typeName"),
                    )
                }
            }
        } else {
            // Spacious 2-Column Compact Inventory Grid in Split View:
            // Fits 4–6 business types effortlessly with 60dp+ touch targets!
            val rows = remember(groupedEntries) { groupedEntries.chunked(2) }
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rows.forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowEntries.forEach { (typeName, count) ->
                            val biz = BusinessType.fromNameSafe(typeName)
                            if (biz != null) {
                                val isSelected = selectedShopToBuild == typeName && phase == GamePhase.BUILD
                                CompactShopInventoryCard(
                                    businessType = biz,
                                    count = count,
                                    selected = isSelected,
                                    canSelectToBuild = phase == GamePhase.BUILD && !viewingPlayer.doneBuilding,
                                    onClick = {
                                        if (phase == GamePhase.BUILD && !viewingPlayer.doneBuilding) {
                                            haptics.cardTap()
                                            onSelectShopToBuild(if (isSelected) null else typeName)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("hand_shop_$typeName"),
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        if (rowEntries.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }

    // 4. Owned Plots Quick Explorer Strip (tap any plot to focus its block on the board!)
    if (ownedLots.isNotEmpty()) {
        HorizontalDivider(color = if (isDark) BurnishedGold.copy(alpha = 0.2f) else HairlineSepia)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${strings.yourPlotsLabel} (${strings.digits(ownedLots.size)})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.tapToLocateOnMapHint,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            ownedLots.sortedBy { it.lotId }.forEach { lot ->
                val spec = ChinatownBoardLayout.lotById[lot.lotId]
                val blockLetter = spec?.let { strings.blockLetter(it.blockId) } ?: ""
                val biz = BusinessType.fromNameSafe(lot.businessType)
                val accent = biz?.let { Color(it.colorHex) } ?: ImperialJade
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onFocusLotBlock(lot.lotId)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = if (isDark) 0.20f else 0.12f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.72f)),
                    modifier = Modifier.testTag("inventory_plot_chip_${lot.lotId}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (biz != null) {
                            BusinessEmblemIcon(businessType = biz, tint = accent, size = 15.dp)
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(ImperialJade)
                            )
                        }
                        Text(
                            text = if (biz != null) {
                                "#${strings.digits(lot.lotId)} $blockLetter · ${strings.businessShort(biz)}"
                            } else {
                                "#${strings.digits(lot.lotId)} $blockLetter"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) IvoryCardSurface else MahoganyInk,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PortfolioSummaryRibbon(
    cash: Int,
    ownedLotsCount: Int,
    vacantLotsCount: Int,
    shopHandCount: Int,
    projectedIncome: Int,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (isDark) ChinatownPalette.Mahogany_FF2B1E1A else ParchmentSurface,
        border = BorderStroke(0.9.dp, if (isDark) BurnishedGold.copy(alpha = 0.35f) else HairlineSepia),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("inventory_portfolio_ribbon"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PortfolioStatChip(
                icon = Icons.Default.AccountBalanceWallet,
                text = strings.formatShortUsd(cash),
                tint = if (isDark) BurnishedGoldBright else BurnishedGold,
            )
            PortfolioStatChip(
                icon = Icons.Default.GridView,
                text = if (vacantLotsCount > 0) {
                    "${strings.digits(ownedLotsCount)} (${strings.digits(vacantLotsCount)})"
                } else {
                    strings.digits(ownedLotsCount)
                },
                tint = ImperialJade,
            )
            PortfolioStatChip(
                icon = Icons.Default.Storefront,
                text = strings.digits(shopHandCount),
                tint = LacquerRed,
            )
            if (projectedIncome > 0) {
                PortfolioStatChip(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    text = "+${strings.formatShortUsd(projectedIncome)}",
                    tint = if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade,
                )
            }
        }
    }
}

@Composable
private fun PortfolioStatChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
) {
    val isDark = LocalIsDarkTheme.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum",
            ),
            color = if (isDark) IvoryCardSurface else MahoganyInk,
            maxLines = 1,
        )
    }
}

@Composable
private fun CompactShopInventoryCard(
    businessType: BusinessType,
    count: Int,
    selected: Boolean,
    canSelectToBuild: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val baseColor = Color(businessType.colorHex)
    val maxPayout = ChinatownEngine.payoutFor(businessType, businessType.maxSize)

    val containerColor = when {
        selected && isDark -> ChinatownPalette.Amber_FF3E291D
        selected -> BurnishedGoldContainer
        isDark -> ChinatownPalette.Mahogany_FF291D19
        else -> IvoryCardSurface
    }
    val borderColor = when {
        selected -> LacquerRed
        isDark -> baseColor.copy(alpha = 0.65f)
        else -> baseColor.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.1.dp, borderColor),
        shadowElevation = if (selected) 4.dp else 1.dp,
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(12.dp))
            .then(if (canSelectToBuild) Modifier.clickable(onClick = onClick) else Modifier),
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Left Business Color Awning Bar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(baseColor)
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(baseColor.copy(alpha = if (isDark) 0.24f else 0.14f))
                        .border(1.dp, baseColor.copy(alpha = 0.5f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    BusinessEmblemIcon(
                        businessType = businessType,
                        tint = baseColor,
                        size = 20.dp,
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = strings.businessName(businessType),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                        ),
                        color = if (isDark) IvoryCardSurface else MahoganyInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(businessType.maxSize) {
                                Box(
                                    modifier = Modifier
                                        .size(4.5.dp)
                                        .clip(CircleShape)
                                        .background(baseColor)
                                )
                            }
                        }
                        Text(
                            text = strings.formatShortUsd(maxPayout),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = if (isDark) BurnishedGoldBright else BurnishedGold,
                            maxLines = 1,
                        )
                    }
                }

                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(LacquerRed),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = IvoryCardSurface,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                } else if (count > 1) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (isDark) ChinatownPalette.Mahogany_FF19110E else MahoganyInk.copy(alpha = 0.9f),
                    ) {
                        Text(
                            text = "×${strings.digits(count)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                            ),
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClansStandingsPanel(
    gameState: GameState,
    viewingPlayerId: String,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val rankedPlayers = remember(gameState.players, gameState.boardLots) {
        gameState.players.sortedByDescending { p ->
            p.cash + ChinatownEngine.projectedIncomeForPlayer(gameState, p.id)
        }
    }

    Text(
        text = strings.familiesOnMottHeader,
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurface,
    )
    rankedPlayers.forEachIndexed { idx, p ->
        val lotCount = ChinatownEngine.ownedLotsForPlayer(gameState, p.id).size
        val inc = ChinatownEngine.projectedIncomeForPlayer(gameState, p.id)
        val isMe = p.id == viewingPlayerId
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = when {
                isMe && isDark -> ChinatownPalette.Mahogany_FF34221B
                isMe -> BurnishedGoldContainer.copy(alpha = 0.45f)
                isDark -> ChinatownPalette.Mahogany_FF281D19
                else -> ParchmentSurface
            },
            border = BorderStroke(
                width = if (isMe) 1.3.dp else 0.9.dp,
                color = if (isMe) BurnishedGold else if (isDark) BurnishedGold.copy(alpha = 0.22f) else HairlineSepia,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = "#${strings.digits(idx + 1)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (idx == 0) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    PixelAvatarMedallion(
                        avatarId = p.avatarId,
                        ringColor = clanColor(p.colorIndex),
                        size = 32.dp,
                        isBot = p.isBot,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = p.name,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (p.isBot) BotChipTag()
                        }
                        Text(
                            text = "${strings.digits(lotCount)} ${strings.plotsUnit} · ${strings.digits(p.shopHand.size)} ${strings.shopTilesUnit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                        if (p.isBot) {
                            ChinatownBotMetaRow(
                                bot = p,
                                stance = ChinatownBotDiplomacy.resolveStance(gameState, p, viewingPlayerId),
                                isPersian = strings.isPersian,
                            )
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.formatUsd(p.cash),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isDark) BurnishedGoldBright else BurnishedGold,
                    )
                    if (inc > 0) {
                        Text(
                            text = "+${strings.formatShortUsd(inc)}${strings.perYearSuffix}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerFeedPanel(gameState: GameState) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    if (gameState.ledger.isEmpty()) {
        Text(
            text = strings.noLedgerEntries,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        return
    }
    gameState.ledger.asReversed().forEach { entry ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (isDark) ChinatownPalette.Mahogany_FF281D19 else ParchmentSurface,
            border = BorderStroke(0.8.dp, if (isDark) BurnishedGold.copy(alpha = 0.22f) else HairlineSepia),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = if (strings.isPersian) "س${strings.digits(entry.year)}" else "Y${entry.year}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isDark) BurnishedGoldBright else LacquerRed,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = formatLedgerSummary(entry.summary, strings),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}

private fun formatLedgerSummary(rawSummary: String, strings: AppStrings): String {
    if (!strings.isPersian) return rawSummary
    var translated = rawSummary
    val yearBeginMatch = Regex("^Year (\\d+) begins on Mott Street\\. Each family starts with \\$50,000\\.$").matchEntire(translated)
    if (yearBeginMatch != null) {
        return "سال ${strings.digits(yearBeginMatch.groupValues[1])} در خیابان مات آغاز شد. هر خاندان با ۵۰٬۰۰۰ دلار شروع می‌کند."
    }
    val claimedMatch = Regex("^(.+?) claimed plots (.+)\\.$").matchEntire(translated)
    if (claimedMatch != null) {
        val plots = claimedMatch.groupValues[2].replace("#", "زمین ")
        return "${claimedMatch.groupValues[1]} قطعات $plots را تصاحب کرد."
    }
    val drewMatch = Regex("^(.+?) drew (\\d+) shop tiles from the bag\\.$").matchEntire(translated)
    if (drewMatch != null) {
        return "${drewMatch.groupValues[1]} تعداد ${strings.digits(drewMatch.groupValues[2])} کاشی مغازه از کیسه کشید."
    }
    val proposeMatch = Regex("^(.+?) proposed a deal to (.+)\\.$").matchEntire(translated)
    if (proposeMatch != null) {
        return "${proposeMatch.groupValues[1]} پیشنهاد معامله به ${proposeMatch.groupValues[2]} داد."
    }
    val counterMatch = Regex("^(.+?) countered (.+?)'s offer\\.$").matchEntire(translated)
    if (counterMatch != null) {
        return "${counterMatch.groupValues[1]} به پیشنهاد ${counterMatch.groupValues[2]} پیشنهاد متقابل داد."
    }
    val declineMatch = Regex("^(.+?) declined (.+?)'s offer\\.$").matchEntire(translated)
    if (declineMatch != null) {
        return "${declineMatch.groupValues[1]} پیشنهاد ${declineMatch.groupValues[2]} را رد کرد."
    }
    val reconnectResumeMatch = Regex("^(.+?) reconnected and resumed control from Smart Bot\\.$").matchEntire(translated)
    if (reconnectResumeMatch != null) {
        return "${reconnectResumeMatch.groupValues[1]} دوباره متصل شد و کنترل را از ربات هوشمند پس گرفت."
    }
    val reconnectMatch = Regex("^(.+?) reconnected to Mott Street\\.$").matchEntire(translated)
    if (reconnectMatch != null) {
        return "${reconnectMatch.groupValues[1]} دوباره به خیابان مات متصل شد."
    }
    val disconnectMatch = Regex("^(.+?) disconnected \\(1:30 grace countdown started\\)\\.$").matchEntire(translated)
    if (disconnectMatch != null) {
        return "${disconnectMatch.groupValues[1]} قطع ارتباط کرد (مهلت بازگشت ۱:۳۰ آغاز شد)."
    }
    val timeoutBotMatch = Regex("^(.+?) timed out \\(1:30\\) — Smart Bot took over their empire\\.$").matchEntire(translated)
    if (timeoutBotMatch != null) {
        return "مهلت ${timeoutBotMatch.groupValues[1]} (۱:۳۰) تمام شد — ربات هوشمند اداره امپراتوری را بر عهده گرفت."
    }
    val winMatch = Regex("^Year 6 concluded! (.+?) wins with \\$([\\d,]+)!$").matchEntire(translated)
    if (winMatch != null) {
        return "سال ۶ به پایان رسید! ${winMatch.groupValues[1]} با ${strings.digits(winMatch.groupValues[2])} دلار پیروز شد!"
    }
    translated = translated
        .replace("Deal closed:", "معامله بسته شد:")
        .replace(" payouts:", " درآمد:")
        .replace(" Payouts:", " درآمد:")
        .replace("Year ", "سال ")
        .replace(" opened ", " افتتاح کرد: ")
        .replace(" on #", " در زمین ")
    BusinessType.entries.forEach { biz ->
        translated = translated.replace(biz.displayName, strings.businessName(biz))
    }
    return strings.digits(translated)
}

@Composable
private fun ConsoleStatusCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ImperialJade.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, ImperialJade),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ImperialJade, fontWeight = FontWeight.Bold)
            Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
