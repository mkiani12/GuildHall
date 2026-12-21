package com.example.games.chinatown.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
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
import com.example.core.theme.ChinatownPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownBotDiplomacy
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.engine.ChinatownMapVisionState
import com.example.games.chinatown.model.BuildingPlacementState
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft

enum class ChinatownDockTab { PLAY, TRADE, CLANS }

/**
 * Slim gilded pull-tab flush on the right edge of the map when the command dock is collapsed.
 * Displays the active clan color dot, expand chevron, and live urgent action/offer badge.
 */
@Composable
fun ChinatownCollapsedDockPullTab(
    activeClanColor: Color,
    badgeCount: Int,
    hasUrgentOffer: Boolean,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onExpand,
        modifier = modifier
            .displayCutoutPadding()
            .navigationBarsPadding()
            .testTag("chinatown_dock_expand_btn"),
        shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
        color = MahoganyInk.copy(alpha = 0.95f),
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.88f)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 86.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(activeClanColor),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = if (strings.isPersian) "باز کردن پنل فرمان" else "Expand command dock",
                tint = BurnishedGoldBright,
                modifier = Modifier.size(20.dp),
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (hasUrgentOffer) LacquerRed else ChinatownPalette.Mahogany_FF34221B,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.78f)),
                modifier = Modifier
                    .height(22.dp)
                    .defaultMinSize(minWidth = 22.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = when {
                            badgeCount > 9 -> "${strings.digits(9)}+"
                            badgeCount > 0 -> strings.digits(badgeCount)
                            else -> "★"
                        },
                        style = TextStyle(
                            fontSize = 10.sp,
                            lineHeight = 11.sp,
                            fontWeight = FontWeight.Black,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = if (hasUrgentOffer) IvoryCardSurface else BurnishedGoldBright,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Slim edge-mounted collapse handle attached to the outer left seam of the expanded command dock,
 * taking zero interior space inside the dock itself.
 */
@Composable
fun ChinatownExpandedDockEdgeHandle(
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onCollapse,
        modifier = modifier.testTag("chinatown_dock_collapse_btn"),
        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        color = MahoganyInk.copy(alpha = 0.95f),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.88f)),
        shadowElevation = 8.dp,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 24.dp, minHeight = 56.dp)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (strings.isPersian) "بستن پنل فرمان" else "Collapse command dock",
                tint = BurnishedGoldBright,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Unified single-scroll Landscape Right Command Dock for Chinatown 1965:
 * - Single LazyColumn with scrollable clan/portfolio header + sticky 4-tab bar (Play | Trade | Clans | Log)
 *   so 412dp-tall phones get maximum vertical scroll height (>70% of dock).
 * - Built-in Slide-Over Trade Panel with live tap-on-map Give/Receive lot selection.
 * - Slim 38dp pinned phase CTA bar at bottom.
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ChinatownLandscapeCommandDock(
    gameState: GameState,
    viewingPlayer: PlayerState,
    uiState: SessionUiState,
    vision: ChinatownMapVisionState,
    selectedTab: ChinatownDockTab,
    playBadgeCount: Int,
    incomingOfferCount: Int,
    canReplaceWithBot: Boolean,
    friendUids: Set<String>,
    pendingFriendUids: Set<String>,
    blockedUids: Set<String>,
    onSelectTab: (ChinatownDockTab) -> Unit,
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onFocusLotOnMap: (Int) -> Unit,
    onUpdateTradeDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendTradeOffer: () -> Unit,
    onRespondTradeOffer: (String, Boolean) -> Unit,
    onCounterTradeOffer: (TradeOffer) -> Unit,
    onOpenTradeDeskModal: () -> Unit,
    onToggleDoneTrading: (Boolean) -> Unit,
    onToggleDoneBuilding: (Boolean) -> Unit,
    onUndoLastBuild: () -> Unit,
    onUndoAllBuilds: () -> Unit,
    onAdvanceIncome: () -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onReplacePlayerWithBot: (String) -> Unit,
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit,
    onViewPlayerProfile: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val listState = rememberLazyListState()

    val ownedLots = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id)
    }
    val vacantCount = remember(ownedLots) { ownedLots.count { it.businessType == null } }
    val projectedIncome = remember(gameState.boardLots, viewingPlayer.id) {
        ChinatownEngine.projectedIncomeForPlayer(gameState, viewingPlayer.id)
    }

    // Active trade side tab (0 = Give, 1 = Receive) kept in dock state so it survives scrolling
    var activeTradeSideTab by rememberSaveable(uiState.tradeDraft.partnerId) { mutableIntStateOf(0) }

    // Scroll back near top when user switches tabs so new section is immediately visible
    LaunchedEffect(selectedTab) {
        if (listState.firstVisibleItemIndex > 1) {
            listState.scrollToItem(0)
        }
    }

    Surface(
        color = ChinatownPalette.Mahogany_FF1C1311,
        modifier = modifier
            .fillMaxHeight()
            .testTag("chinatown_landscape_command_dock"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            ChinatownPalette.Mahogany_FF231815,
                            ChinatownPalette.Mahogany_FF1A110E,
                        ),
                    ),
                ),
        ) {
            // Left gilded hairline seam border
            Box(
                modifier = Modifier
                    .width(1.2.dp)
                    .fillMaxHeight()
                    .background(BurnishedGold.copy(alpha = 0.6f)),
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .displayCutoutPadding()
                    .navigationBarsPadding(),
            ) {
                // Single unified scrollable body (header + sticky tabs + active tab content)
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("chinatown_dock_scroll_list"),
                    contentPadding = PaddingValues(bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 1. Scrollable compact clan portfolio & pass-and-play switcher header
                    item(key = "dock_header") {
                        DockPortfolioHeader(
                            gameState = gameState,
                            viewingPlayer = viewingPlayer,
                            ownedLotsCount = ownedLots.size,
                            vacantLotsCount = vacantCount,
                            projectedIncome = projectedIncome,
                            onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                        )
                    }

                    // 2. Sticky 3-tab bar (Play | Trade | Clans)
                    stickyHeader(key = "dock_tabs") {
                        DockStickyTabBar(
                            selectedTab = selectedTab,
                            playBadgeCount = playBadgeCount,
                            tradeBadgeCount = incomingOfferCount,
                            onSelectTab = { tab ->
                                haptics.cardTap()
                                onSelectTab(tab)
                            },
                        )
                    }

                    // 3. Active tab items
                    when (selectedTab) {
                        ChinatownDockTab.PLAY -> {
                            chinatownDockPlayItems(
                                gameState = gameState,
                                viewingPlayer = viewingPlayer,
                                uiState = uiState,
                                vision = vision,
                                ownedLots = ownedLots,
                                strings = strings,
                                onToggleKeepLot = onToggleKeepLot,
                                onSelectShopToBuild = onSelectShopToBuild,
                                onFocusLotOnMap = onFocusLotOnMap,
                                onUndoLastBuild = onUndoLastBuild,
                                onUndoAllBuilds = onUndoAllBuilds,
                                onOpenTradeTab = { onSelectTab(ChinatownDockTab.TRADE) },
                                onOpenTradeDeskModal = onOpenTradeDeskModal,
                            )
                        }
                        ChinatownDockTab.TRADE -> {
                            chinatownDockTradeItems(
                                gameState = gameState,
                                viewingPlayer = viewingPlayer,
                                tradeDraft = uiState.tradeDraft,
                                vision = vision,
                                activeSideTab = activeTradeSideTab,
                                strings = strings,
                                onSelectSideTab = { activeTradeSideTab = it },
                                onUpdateDraft = onUpdateTradeDraft,
                                onSendOffer = onSendTradeOffer,
                                onRespondOffer = onRespondTradeOffer,
                                onCounterOffer = onCounterTradeOffer,
                                onOpenTradeDeskModal = onOpenTradeDeskModal,
                            )
                        }
                        ChinatownDockTab.CLANS -> {
                            chinatownDockClansItems(
                                gameState = gameState,
                                viewingPlayer = viewingPlayer,
                                vision = vision,
                                canReplaceWithBot = canReplaceWithBot,
                                friendUids = friendUids,
                                pendingFriendUids = pendingFriendUids,
                                blockedUids = blockedUids,
                                strings = strings,
                                onSwitchPassAndPlayPlayer = onSwitchPassAndPlayPlayer,
                                onReplacePlayerWithBot = onReplacePlayerWithBot,
                                onSendFriendRequest = onSendFriendRequest,
                                onViewPlayerProfile = onViewPlayerProfile,
                            )
                        }
                    }
                }

                // 4. Pinned slim bottom phase CTA bar
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f), thickness = 1.dp)
                DockPinnedPhaseCta(
                    gameState = gameState,
                    viewingPlayer = viewingPlayer,
                    selectedKeepLots = uiState.selectedKeepLots,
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
                    onAdvanceIncome = {
                        haptics.milestoneConfirm()
                        onAdvanceIncome()
                    },
                )
            }
        }
    }
}

@Composable
private fun DockPortfolioHeader(
    gameState: GameState,
    viewingPlayer: PlayerState,
    ownedLotsCount: Int,
    vacantLotsCount: Int,
    projectedIncome: Int,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val clanTint = clanColor(viewingPlayer.colorIndex)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        ChinatownPalette.Mahogany_FF2A1D19,
                        MahoganyInk,
                    ),
                ),
            )
            .padding(horizontal = 9.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Clan identity + projected income
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = viewingPlayer.avatarId,
                ringColor = clanTint,
                size = 24.dp,
                isActive = true,
                isBot = viewingPlayer.isBot,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    text = viewingPlayer.name,
                    style = TextStyle(
                        fontSize = 11.5.sp,
                        lineHeight = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = strings.phaseTitle(phase),
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = BurnishedGoldBright.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            // Portfolio micro-chips in sleek recessed lacquer pills
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.testTag("inventory_portfolio_ribbon"),
            ) {
                DockMiniStat(
                    icon = Icons.Default.GridView,
                    text = if (vacantLotsCount > 0) "${strings.digits(ownedLotsCount)}(${strings.digits(vacantLotsCount)})" else strings.digits(ownedLotsCount),
                    tint = ChinatownPalette.Emerald_FF7BE0B8,
                )
                DockMiniStat(
                    icon = Icons.Default.Storefront,
                    text = strings.digits(viewingPlayer.shopHand.size),
                    tint = BurnishedGoldBright,
                )
                if (projectedIncome > 0) {
                    DockMiniStat(
                        icon = Icons.AutoMirrored.Filled.TrendingUp,
                        text = "+${strings.formatShortUsd(projectedIncome)}",
                        tint = ChinatownPalette.Emerald_FF7BE0B8,
                    )
                }
            }
        }

        // Pass-and-Play instant human seat switcher during Trade phase
        if (gameState.modeEnum() == GameMode.PASS_AND_PLAY &&
            phase == GamePhase.TRADE &&
            gameState.players.count { !it.isBot } > 1
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.actingLabel,
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = BurnishedGoldBright.copy(alpha = 0.8f),
                )
                gameState.players.filter { !it.isBot }.forEach { seat ->
                    val active = seat.id == viewingPlayer.id
                    Surface(
                        onClick = {
                            if (!active) {
                                haptics.cardTap()
                                onSwitchPassAndPlayPlayer(seat.id)
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (active) clanColor(seat.colorIndex).copy(alpha = 0.3f) else ChinatownPalette.Mahogany_FF261A17,
                        border = BorderStroke(
                            width = if (active) 1.1.dp else 0.7.dp,
                            color = if (active) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(clanColor(seat.colorIndex)),
                            )
                            Text(
                                text = seat.name.take(9),
                                style = TextStyle(
                                    fontSize = 9.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = IvoryCardSurface,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockMiniStat(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = ChinatownPalette.Mahogany_FF19110E,
        border = BorderStroke(0.7.dp, tint.copy(alpha = 0.32f)),
        modifier = Modifier.height(20.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = text,
                style = TextStyle(
                    fontSize = 9.5.sp,
                    lineHeight = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = IvoryCardSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DockStickyTabBar(
    selectedTab: ChinatownDockTab,
    playBadgeCount: Int,
    tradeBadgeCount: Int,
    onSelectTab: (ChinatownDockTab) -> Unit,
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MahoganyInk),
    ) {
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = ChinatownPalette.Mahogany_FF19110E,
            border = BorderStroke(0.9.dp, BurnishedGold.copy(alpha = 0.34f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 4.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 3.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockTabChip(
                    icon = Icons.Default.Storefront,
                    label = if (strings.isPersian) "بازی" else "Play",
                    badgeCount = playBadgeCount,
                    selected = selectedTab == ChinatownDockTab.PLAY,
                    accentColor = BurnishedGold,
                    tabTestTag = "chinatown_dock_tab_play",
                    badgeTestTag = "chinatown_dock_tab_badge_play",
                    onClick = { onSelectTab(ChinatownDockTab.PLAY) },
                    modifier = Modifier.weight(1f),
                )
                DockTabChip(
                    icon = Icons.Default.Handshake,
                    label = if (strings.isPersian) "معامله" else "Trade",
                    badgeCount = tradeBadgeCount,
                    selected = selectedTab == ChinatownDockTab.TRADE,
                    accentColor = LacquerRed,
                    tabTestTag = "chinatown_dock_tab_trade",
                    badgeTestTag = "chinatown_dock_tab_badge_trade",
                    onClick = { onSelectTab(ChinatownDockTab.TRADE) },
                    modifier = Modifier.weight(1f),
                )
                DockTabChip(
                    icon = Icons.Default.Groups,
                    label = if (strings.isPersian) "خاندان" else "Clans",
                    badgeCount = 0,
                    selected = selectedTab == ChinatownDockTab.CLANS,
                    accentColor = ImperialJade,
                    tabTestTag = "chinatown_dock_tab_clans",
                    badgeTestTag = "chinatown_dock_tab_badge_clans",
                    onClick = { onSelectTab(ChinatownDockTab.CLANS) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f), thickness = 0.9.dp)
    }
}

@Composable
private fun DockTabChip(
    icon: ImageVector,
    label: String,
    badgeCount: Int,
    selected: Boolean,
    accentColor: Color,
    tabTestTag: String,
    badgeTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.28f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.85f)) else null,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp)
            .testTag(tabTestTag),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 3.dp, vertical = 3.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                // Tier 1: Crisp icon + inline non-overlapping pill badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.height(16.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.68f),
                        modifier = Modifier.size(13.dp),
                    )
                    if (badgeCount > 0) {
                        val badgeLabel = if (badgeCount > 9) "${strings.digits(9)}+" else strings.digits(badgeCount)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (selected) BurnishedGoldBright else LacquerRed,
                            border = BorderStroke(0.8.dp, MahoganyInk.copy(alpha = 0.85f)),
                            modifier = Modifier
                                .height(15.dp)
                                .defaultMinSize(minWidth = 16.dp)
                                .testTag(badgeTestTag),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Text(
                                    text = badgeLabel,
                                    style = TextStyle(
                                        fontSize = 8.5.sp,
                                        lineHeight = 9.5.sp,
                                        fontWeight = FontWeight.Black,
                                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                                    ),
                                    color = if (selected) MahoganyInk else IvoryCardSurface,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
                // Tier 2: Clean centered single-line tab label
                Text(
                    text = label,
                    style = TextStyle(
                        fontSize = 9.5.sp,
                        lineHeight = 11.sp,
                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = if (selected) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.78f),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 8.dp)
                        .fillMaxWidth()
                        .height(2.dp)
                        .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                        .background(BurnishedGoldBright),
                )
            }
        }
    }
}

// =========================================================================
// TAB 1: PLAY (Phase Actions, Deeds, Shop Inventory, Staged Undo, Owned Plots)
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.chinatownDockPlayItems(
    gameState: GameState,
    viewingPlayer: PlayerState,
    uiState: SessionUiState,
    vision: ChinatownMapVisionState,
    ownedLots: List<com.example.games.chinatown.model.LotState>,
    strings: AppStrings,
    onToggleKeepLot: (Int) -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onFocusLotOnMap: (Int) -> Unit,
    onUndoLastBuild: () -> Unit,
    onUndoAllBuilds: () -> Unit,
    onOpenTradeTab: () -> Unit,
    onOpenTradeDeskModal: () -> Unit,
) {
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)

    // Phase-specific primary workspace card
    item(key = "play_phase_tool") {
        val haptics = rememberBoardHaptics()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (phase) {
                GamePhase.DEAL_LOTS -> {
                    if (viewingPlayer.lotSelectionDone) {
                        DockStatusBanner(
                            title = strings.plotsClaimedTitle,
                            body = strings.plotsClaimedWaiting,
                            accent = ImperialJade,
                        )
                    } else {
                        val needed = minOf(quota.keepLots, viewingPlayer.dealtLotIds.size)
                        Text(
                            text = if (strings.isPersian) {
                                "از میان زمین‌های پیشنهادی ${strings.digits(needed)} قطعه را روی نقشه یا زیر انتخاب کنید:"
                            } else {
                                "Pick ${strings.digits(needed)} deeds on the map or below (★ = adjacent to your plots):"
                            },
                            fontSize = 11.sp,
                            color = IvoryCardSurface.copy(alpha = 0.85f),
                            lineHeight = 14.sp,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            viewingPlayer.dealtLotIds.forEach { lotId ->
                                val selected = lotId in uiState.selectedKeepLots
                                val isSynergy = lotId in vision.dealtSynergyLotIds
                                val spec = ChinatownBoardLayout.lotById[lotId]
                                val blockLetter = spec?.let { strings.blockLetter(it.blockId) } ?: ""
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onToggleKeepLot(lotId)
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        selected -> ImperialJade.copy(alpha = 0.34f)
                                        isSynergy -> ImperialJade.copy(alpha = 0.22f)
                                        else -> ChinatownPalette.Mahogany_FF2A1D19
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = when {
                                            selected -> ChinatownPalette.Emerald_FF7BE0B8
                                            isSynergy -> BurnishedGoldBright
                                            else -> BurnishedGold.copy(alpha = 0.38f)
                                        },
                                    ),
                                    modifier = Modifier.testTag("keep_lot_chip_$lotId"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = ChinatownPalette.Emerald_FF7BE0B8,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                        Text(
                                            text = "#${strings.digits(lotId)} $blockLetter",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IvoryCardSurface,
                                        )
                                        if (isSynergy) {
                                            Text(
                                                text = if (strings.isPersian) "★ همجوار" else "★ Adj",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Black,
                                                color = BurnishedGoldBright,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                GamePhase.DRAW_SHOPS -> {
                    if (viewingPlayer.shopsDrawnThisYear) {
                        DockStatusBanner(
                            title = strings.shopsDrawnTitle,
                            body = strings.shopsDrawnWaiting,
                            accent = ImperialJade,
                        )
                    } else {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ChinatownPalette.Sepia_FF31221B,
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Storefront,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = String.format(strings.yearShopDrawTitle, strings.digits(gameState.year)),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BurnishedGoldBright,
                                    )
                                }
                                Text(
                                    text = String.format(
                                        strings.drawShopsHint,
                                        strings.digits(quota.drawShops),
                                        strings.digits(gameState.shopBag.size),
                                    ),
                                    fontSize = 11.sp,
                                    color = IvoryCardSurface.copy(alpha = 0.85f),
                                )
                            }
                        }
                    }
                }

                GamePhase.TRADE -> {
                    val doneCount = gameState.players.count { it.doneTrading }
                    val pendingIncoming = gameState.tradeOffers.count {
                        it.status == TradeStatus.PENDING.name && it.toPlayerId == viewingPlayer.id
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ChinatownPalette.Mahogany_FF2A1D19,
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${strings.tradingRoundHeader} · ${strings.digits(doneCount)}/${strings.digits(gameState.players.size)}",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BurnishedGoldBright,
                                )
                                if (pendingIncoming > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = LacquerRed,
                                    ) {
                                        Text(
                                            text = if (strings.isPersian) "${strings.digits(pendingIncoming)} پیشنهاد" else "$pendingIncoming incoming",
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = IvoryCardSurface,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onOpenTradeTab()
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .heightIn(min = 48.dp),
                                ) {
                                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (strings.isPersian) "پنل معامله" else "Trade Panel",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onOpenTradeDeskModal()
                                    },
                                    border = BorderStroke(1.dp, BurnishedGold),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    shape = RoundedCornerShape(9.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp),
                                ) {
                                    Icon(
                                        Icons.Default.SwapHoriz,
                                        contentDescription = strings.openTradeDeskModal,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                GamePhase.BUILD -> {
                    val placementState = gameState.buildingPlacementStateFor(viewingPlayer.id)
                    val selectedBiz = uiState.selectedShopToBuild?.let { BusinessType.fromNameSafe(it) }
                    if (selectedBiz != null && !viewingPlayer.doneBuilding) {
                        val bestOpp = vision.buildOpportunities.values.maxByOrNull { it.incomeDelta }
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = ImperialJade.copy(alpha = 0.24f),
                            border = BorderStroke(1.2.dp, ChinatownPalette.Emerald_FF7BE0B8),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 9.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                BusinessEmblemIcon(
                                    businessType = selectedBiz,
                                    tint = Color(selectedBiz.colorHex),
                                    size = 18.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = String.format(strings.tapGreenVacantHint, strings.businessName(selectedBiz)),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IvoryCardSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (bestOpp != null) {
                                        Text(
                                            text = if (strings.isPersian) {
                                                "بهترین زمین: #${strings.digits(bestOpp.lotId)} (+${strings.formatShortUsd(bestOpp.incomeDelta)})"
                                            } else {
                                                "Best plot: #${bestOpp.lotId} (+${strings.formatShortUsd(bestOpp.incomeDelta)}/yr)"
                                            },
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BurnishedGoldBright,
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectShopToBuild(null)
                                    },
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MahoganyInk.copy(alpha = 0.65f),
                                        modifier = Modifier.size(26.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = strings.cancelLabel,
                                                tint = IvoryCardSurface,
                                                modifier = Modifier.size(14.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Staged build undo / reset row
                    if (!viewingPlayer.doneBuilding && placementState.canUndo) {
                        val maxHistory = BuildingPlacementState.MAX_UNDO_HISTORY
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("chinatown_staged_builds_card"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onUndoLastBuild()
                                },
                                border = BorderStroke(1.dp, BurnishedGold),
                                shape = RoundedCornerShape(9.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .heightIn(min = 48.dp)
                                    .testTag("chinatown_undo_build_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = String.format(
                                        strings.undoCountFormat,
                                        strings.digits(placementState.undoCount),
                                        strings.digits(maxHistory),
                                    ),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IvoryCardSurface,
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
                                    border = BorderStroke(1.dp, LacquerRed.copy(alpha = 0.85f)),
                                    shape = RoundedCornerShape(9.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                        .testTag("chinatown_reset_builds_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = strings.resetAllLabel,
                                        tint = ChinatownPalette.Crimson_FFFF8A80,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                GamePhase.INCOME -> {
                    val myChains = vision.chains.filter { it.summary.ownerId == viewingPlayer.id }
                    DockStatusBanner(
                        title = String.format(strings.yearIncomeLedgerTitle, strings.digits(gameState.year)),
                        body = if (myChains.isEmpty()) {
                            strings.noOperatingBusinesses
                        } else {
                            "${strings.digits(myChains.size)} ${if (strings.isPersian) "زنجیره فعال" else "active chains"} · +${strings.formatUsd(viewingPlayer.lastRoundIncome)}"
                        },
                        accent = BurnishedGold,
                    )
                }

                else -> Unit
            }
        }
    }

    // Shop Tile Hand section
    item(key = "play_shop_hand_header") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "${strings.yourShopTilesHeader} (${strings.digits(viewingPlayer.shopHand.size)})",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BurnishedGoldBright,
            )
            if (phase == GamePhase.BUILD && viewingPlayer.shopHand.isNotEmpty() && !viewingPlayer.doneBuilding) {
                Text(
                    text = strings.tapTileToBuildHint,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = ChinatownPalette.Emerald_FF7BE0B8,
                )
            }
        }
    }

    item(key = "play_shop_hand_grid") {
        val haptics = rememberBoardHaptics()
        if (viewingPlayer.shopHand.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ChinatownPalette.Mahogany_FF261A17,
                border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.22f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
            ) {
                Text(
                    text = strings.noUnplacedShops,
                    fontSize = 11.sp,
                    color = IvoryCardSurface.copy(alpha = 0.72f),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                )
            }
        } else {
            val grouped = remember(viewingPlayer.shopHand) {
                viewingPlayer.shopHand.groupingBy { it }.eachCount().entries.toList()
            }
            val rows = remember(grouped) { grouped.chunked(2) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rows.forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowEntries.forEach { (typeName, count) ->
                            val biz = BusinessType.fromNameSafe(typeName)
                            if (biz != null) {
                                val isSelected = uiState.selectedShopToBuild == typeName && phase == GamePhase.BUILD
                                val canArm = phase == GamePhase.BUILD && !viewingPlayer.doneBuilding
                                DockShopTileCard(
                                    businessType = biz,
                                    count = count,
                                    selected = isSelected,
                                    canSelectToBuild = canArm,
                                    onClick = {
                                        if (canArm) {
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

    // Owned Plots Quick Explorer strip
    if (ownedLots.isNotEmpty()) {
        item(key = "play_owned_plots") {
            val haptics = rememberBoardHaptics()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "${strings.yourPlotsLabel} (${strings.digits(ownedLots.size)})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BurnishedGoldBright,
                    )
                    Text(
                        text = strings.tapToLocateOnMapHint,
                        fontSize = 9.5.sp,
                        color = IvoryCardSurface.copy(alpha = 0.65f),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    ownedLots.sortedBy { it.lotId }.forEach { lot ->
                        val spec = ChinatownBoardLayout.lotById[lot.lotId]
                        val blockLetter = spec?.let { strings.blockLetter(it.blockId) } ?: ""
                        val biz = BusinessType.fromNameSafe(lot.businessType)
                        val accent = biz?.let { Color(it.colorHex) } ?: ChinatownPalette.Emerald_FF7BE0B8
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onFocusLotOnMap(lot.lotId)
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = accent.copy(alpha = 0.18f),
                            border = BorderStroke(0.9.dp, accent.copy(alpha = 0.7f)),
                            modifier = Modifier.testTag("inventory_plot_chip_${lot.lotId}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                if (biz != null) {
                                    BusinessEmblemIcon(biz, accent, size = 12.dp)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(ChinatownPalette.Emerald_FF7BE0B8),
                                    )
                                }
                                Text(
                                    text = if (biz != null) "#${strings.digits(lot.lotId)} $blockLetter·${strings.businessShort(biz)}"
                                    else "#${strings.digits(lot.lotId)} $blockLetter",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockShopTileCard(
    businessType: BusinessType,
    count: Int,
    selected: Boolean,
    canSelectToBuild: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val baseColor = Color(businessType.colorHex)
    val maxPayout = ChinatownEngine.payoutFor(businessType, businessType.maxSize)

    Surface(
        onClick = onClick,
        enabled = canSelectToBuild,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) ChinatownPalette.Amber_FF3E291D else ChinatownPalette.Mahogany_FF2A1D19,
        border = BorderStroke(
            width = if (selected) 1.6.dp else 0.9.dp,
            color = if (selected) BurnishedGoldBright else baseColor.copy(alpha = 0.65f),
        ),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 7.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(baseColor.copy(alpha = 0.24f)),
                contentAlignment = Alignment.Center,
            ) {
                BusinessEmblemIcon(businessType = businessType, tint = baseColor, size = 16.dp)
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = strings.businessShort(businessType),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = IvoryCardSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "${strings.digits(businessType.maxSize)}×",
                        fontSize = 9.sp,
                        color = IvoryCardSurface.copy(alpha = 0.7f),
                    )
                    Text(
                        text = strings.formatShortUsd(maxPayout),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = BurnishedGoldBright,
                    )
                }
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(LacquerRed),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(11.dp))
                }
            } else if (count > 1) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MahoganyInk,
                ) {
                    Text(
                        text = "×${strings.digits(count)}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }
}

// =========================================================================
// TAB 2: SLIDE-OVER TRADE PANEL WITH DIRECT TAP-ON-MAP LOT SELECTION
// =========================================================================

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.chinatownDockTradeItems(
    gameState: GameState,
    viewingPlayer: PlayerState,
    tradeDraft: TradeDraft,
    vision: ChinatownMapVisionState,
    activeSideTab: Int,
    strings: AppStrings,
    onSelectSideTab: (Int) -> Unit,
    onUpdateDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendOffer: () -> Unit,
    onRespondOffer: (String, Boolean) -> Unit,
    onCounterOffer: (TradeOffer) -> Unit,
    onOpenTradeDeskModal: () -> Unit,
) {
    val isTradePhase = gameState.phaseEnum() == GamePhase.TRADE
    val pendingOffers = gameState.tradeOffers.filter { it.status == TradeStatus.PENDING.name }
    val incomingOffers = pendingOffers.filter { it.toPlayerId == viewingPlayer.id }
    val outgoingOffers = pendingOffers.filter { it.fromPlayerId == viewingPlayer.id }
    val otherPlayers = gameState.players.filter { it.id != viewingPlayer.id }
    val selectedPartner = otherPlayers.firstOrNull { it.id == tradeDraft.partnerId } ?: otherPlayers.firstOrNull()

    if (!isTradePhase) {
        item(key = "trade_closed_notice") {
            Box(modifier = Modifier.padding(horizontal = 10.dp)) {
                DockStatusBanner(
                    title = if (strings.isPersian) "فاز مذاکره بسته است" else "Negotiation Closed",
                    body = strings.tradeClosedNotice,
                    accent = BurnishedGold,
                )
            }
        }
        return
    }

    // 1. Live Tap-on-Map Picking Tip + Full Parchment Trade Desk Launcher
    item(key = "trade_map_pick_banner") {
        val haptics = rememberBoardHaptics()
        Surface(
            shape = RoundedCornerShape(11.dp),
            color = ChinatownPalette.Amber_FF372419,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.TouchApp,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (strings.isPersian) {
                        "برای انتخاب زمین‌ها مستقیماً روی نقشه ضربه بزنید"
                    } else {
                        "Tap your plots on map to Give · Partner's plots to Receive"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IvoryCardSurface,
                    lineHeight = 13.sp,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onOpenTradeDeskModal()
                    },
                    shape = RoundedCornerShape(8.dp),
                    color = LacquerRed,
                    border = BorderStroke(1.dp, BurnishedGoldBright),
                    modifier = Modifier.testTag("open_parchment_trade_desk_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = strings.openTradeDeskModal,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (strings.isPersian) "میز کامل" else "Full Desk",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = IvoryCardSurface,
                        )
                    }
                }
            }
        }
    }

    // 2. Incoming Pending Offers
    if (incomingOffers.isNotEmpty()) {
        item(key = "trade_incoming_header") {
            Text(
                text = "${strings.incomingOffersHeader} (${strings.digits(incomingOffers.size)})",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BurnishedGoldBright,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
        items(incomingOffers, key = { "incoming_${it.offerId}" }) { offer ->
            DockTradeOfferCard(
                gameState = gameState,
                offer = offer,
                isIncoming = true,
                onAccept = { onRespondOffer(offer.offerId, true) },
                onDecline = { onRespondOffer(offer.offerId, false) },
                onCounter = { onCounterOffer(offer) },
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }

    // 3. Outgoing Pending Offers
    if (outgoingOffers.isNotEmpty()) {
        item(key = "trade_outgoing_header") {
            Text(
                text = "${strings.outgoingOffersHeader} (${strings.digits(outgoingOffers.size)})",
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                color = IvoryCardSurface.copy(alpha = 0.72f),
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
        items(outgoingOffers, key = { "outgoing_${it.offerId}" }) { offer ->
            DockTradeOfferCard(
                gameState = gameState,
                offer = offer,
                isIncoming = false,
                onAccept = {},
                onDecline = { onRespondOffer(offer.offerId, false) },
                onCounter = {},
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        }
    }

    // 4. Compact Slide-Over Deal Composer
    item(key = "trade_composer") {
        val haptics = rememberBoardHaptics()
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ChinatownPalette.Mahogany_FF261A17,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = if (tradeDraft.counteringOfferId != null) strings.draftCounterOffer else strings.proposeNewDeal,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BurnishedGoldBright,
                    )
                    val hasAnyItems = tradeDraft.offeredCash > 0 || tradeDraft.requestedCash > 0 ||
                        tradeDraft.offeredLots.isNotEmpty() || tradeDraft.requestedLots.isNotEmpty() ||
                        tradeDraft.offeredShops.isNotEmpty() || tradeDraft.requestedShops.isNotEmpty()
                    if (hasAnyItems) {
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onUpdateDraft { TradeDraft(partnerId = selectedPartner?.id ?: "") }
                            },
                            shape = RoundedCornerShape(7.dp),
                            color = MahoganyInk,
                            border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = if (strings.isPersian) "پاک کردن" else "Clear",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryCardSurface.copy(alpha = 0.85f),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Partner Selector Chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    otherPlayers.forEach { partner ->
                        val selected = selectedPartner?.id == partner.id
                        val stance = if (partner.isBot) {
                            ChinatownBotDiplomacy.resolveStance(gameState, partner, viewingPlayer.id)
                        } else null
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onUpdateDraft { TradeDraft(partnerId = partner.id) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) clanColor(partner.colorIndex).copy(alpha = 0.28f) else MahoganyInk,
                            border = BorderStroke(
                                width = if (selected) 1.3.dp else 0.8.dp,
                                color = if (selected) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.25f),
                            ),
                            modifier = Modifier.testTag("trade_partner_${partner.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = partner.avatarId,
                                    ringColor = clanColor(partner.colorIndex),
                                    size = 20.dp,
                                    isActive = selected,
                                    isBot = partner.isBot,
                                )
                                Column {
                                    Text(
                                        text = partner.name.take(10),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = buildString {
                                            append(strings.formatShortUsd(partner.cash))
                                            if (stance != null) {
                                                append(" · ")
                                                append(stance.label(strings.isPersian))
                                            }
                                        },
                                        fontSize = 8.5.sp,
                                        color = BurnishedGoldBright.copy(alpha = 0.8f),
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                if (selectedPartner != null) {
                    LaunchedEffect(selectedPartner.id, tradeDraft.partnerId) {
                        if (tradeDraft.partnerId != selectedPartner.id) {
                            onUpdateDraft { it.copy(partnerId = selectedPartner.id) }
                        }
                    }

                    val myLots = remember(gameState.boardLots, viewingPlayer.id) {
                        ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id)
                    }
                    val partnerLots = remember(gameState.boardLots, selectedPartner.id) {
                        ChinatownEngine.ownedLotsForPlayer(gameState, selectedPartner.id)
                    }
                    val giveCount = (if (tradeDraft.offeredCash > 0) 1 else 0) +
                        tradeDraft.offeredLots.size +
                        tradeDraft.offeredShops.size
                    val receiveCount = (if (tradeDraft.requestedCash > 0) 1 else 0) +
                        tradeDraft.requestedLots.size +
                        tradeDraft.requestedShops.size

                    // Give / Receive Segmented Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        DockTradeSideButton(
                            label = strings.youGiveHeader,
                            countText = strings.digits(giveCount),
                            selected = activeSideTab == 0,
                            accent = LacquerRed,
                            countTestTag = "trade_side_tab_give_count",
                            onClick = {
                                haptics.cardTap()
                                onSelectSideTab(0)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trade_side_tab_give"),
                        )
                        DockTradeSideButton(
                            label = strings.youReceiveHeader,
                            countText = strings.digits(receiveCount),
                            selected = activeSideTab == 1,
                            accent = ImperialJade,
                            countTestTag = "trade_side_tab_receive_count",
                            onClick = {
                                haptics.cardTap()
                                onSelectSideTab(1)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("trade_side_tab_receive"),
                        )
                    }

                    // Compact Live Deal Summary Strip
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MahoganyInk.copy(alpha = 0.85f),
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.3f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("trade_counts_summary_strip"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.youGiveHeader}: ${formatDraftSideSummary(tradeDraft.offeredCash, tradeDraft.offeredLots, tradeDraft.offeredShops, strings)}",
                                fontSize = 9.5.sp,
                                color = ChinatownPalette.Crimson_FFFF8A80,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = " ⇄ ",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = BurnishedGoldBright,
                            )
                            Text(
                                text = "${strings.youReceiveHeader}: ${formatDraftSideSummary(tradeDraft.requestedCash, tradeDraft.requestedLots, tradeDraft.requestedShops, strings)}",
                                fontSize = 9.5.sp,
                                color = ChinatownPalette.Emerald_FF7BE0B8,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Active Side Controls (Cash banknotes + Plots + Shop Tiles)
                    if (activeSideTab == 0) {
                        DockTradeSideEditor(
                            isGive = true,
                            ownerCash = viewingPlayer.cash,
                            currentCash = tradeDraft.offeredCash,
                            ownerLots = myLots,
                            selectedLots = tradeDraft.offeredLots,
                            ownerShopHand = viewingPlayer.shopHand,
                            selectedShops = tradeDraft.offeredShops,
                            synergyLotIds = emptySet(),
                            onUpdateCash = { nextCash ->
                                onUpdateDraft { it.copy(offeredCash = nextCash.coerceIn(0, viewingPlayer.cash)) }
                            },
                            onToggleLot = { lotId ->
                                onUpdateDraft { d ->
                                    val next = d.offeredLots.toMutableSet()
                                    if (!next.add(lotId)) next.remove(lotId)
                                    d.copy(offeredLots = next)
                                }
                            },
                            onAdjustShop = { typeName, delta ->
                                onUpdateDraft { d ->
                                    val next = d.offeredShops.toMutableList()
                                    if (delta > 0) {
                                        val available = viewingPlayer.shopHand.count { it == typeName }
                                        val already = next.count { it == typeName }
                                        if (already < available) next.add(typeName)
                                    } else {
                                        next.remove(typeName)
                                    }
                                    d.copy(offeredShops = next)
                                }
                            },
                        )
                    } else {
                        DockTradeSideEditor(
                            isGive = false,
                            ownerCash = selectedPartner.cash,
                            currentCash = tradeDraft.requestedCash,
                            ownerLots = partnerLots,
                            selectedLots = tradeDraft.requestedLots,
                            ownerShopHand = selectedPartner.shopHand,
                            selectedShops = tradeDraft.requestedShops,
                            synergyLotIds = vision.rivalSynergyLotIds,
                            onUpdateCash = { nextCash ->
                                onUpdateDraft { it.copy(requestedCash = nextCash.coerceIn(0, selectedPartner.cash)) }
                            },
                            onToggleLot = { lotId ->
                                onUpdateDraft { d ->
                                    val next = d.requestedLots.toMutableSet()
                                    if (!next.add(lotId)) next.remove(lotId)
                                    d.copy(requestedLots = next)
                                }
                            },
                            onAdjustShop = { typeName, delta ->
                                onUpdateDraft { d ->
                                    val next = d.requestedShops.toMutableList()
                                    if (delta > 0) {
                                        val available = selectedPartner.shopHand.count { it == typeName }
                                        val already = next.count { it == typeName }
                                        if (already < available) next.add(typeName)
                                    } else {
                                        next.remove(typeName)
                                    }
                                    d.copy(requestedShops = next)
                                }
                            },
                        )
                    }

                    // Send Offer CTA
                    val canSend = !viewingPlayer.doneTrading && (giveCount > 0 || receiveCount > 0)
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onSendOffer()
                        },
                        enabled = canSend,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = LacquerRed,
                            contentColor = IvoryCardSurface,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 38.dp)
                            .testTag("chinatown_send_trade_offer_btn"),
                    ) {
                        Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (tradeDraft.counteringOfferId != null) {
                                "${strings.sendCounterTo} ${selectedPartner.name}"
                            } else {
                                "${strings.sendOfferTo} ${selectedPartner.name}"
                            },
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTradeSideButton(
    label: String,
    countText: String,
    selected: Boolean,
    accent: Color,
    countTestTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) accent else MahoganyInk,
        border = BorderStroke(1.dp, if (selected) BurnishedGoldBright else accent.copy(alpha = 0.55f)),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = TextStyle(
                    fontSize = 10.sp,
                    lineHeight = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = IvoryCardSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = 0.88f),
                border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.62f)),
                modifier = Modifier
                    .height(18.dp)
                    .defaultMinSize(minWidth = 18.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 4.dp),
                ) {
                    Text(
                        text = countText,
                        style = TextStyle(
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Black,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        color = BurnishedGoldBright,
                        maxLines = 1,
                        modifier = Modifier.testTag(countTestTag),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DockTradeSideEditor(
    isGive: Boolean,
    ownerCash: Int,
    currentCash: Int,
    ownerLots: List<com.example.games.chinatown.model.LotState>,
    selectedLots: Set<Int>,
    ownerShopHand: List<String>,
    selectedShops: List<String>,
    synergyLotIds: Set<Int>,
    onUpdateCash: (Int) -> Unit,
    onToggleLot: (Int) -> Unit,
    onAdjustShop: (String, Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val accent = if (isGive) ChinatownPalette.Crimson_FFFF8A80 else ChinatownPalette.Emerald_FF7BE0B8
    val deedPrefix = if (isGive) "trade_give_deed_" else "trade_receive_deed_"
    val shopPrefix = if (isGive) "trade_give_shop_" else "trade_receive_shop_"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        // 1. Cash Banknote Quick Selector ($10K steps)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Default.AccountBalanceWallet, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(13.dp))
                Text(
                    text = strings.formatUsd(currentCash),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = BurnishedGoldBright,
                )
            }
            Text(
                text = "/ ${strings.formatShortUsd(ownerCash)}",
                fontSize = 9.5.sp,
                color = IvoryCardSurface.copy(alpha = 0.65f),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(10_000, 20_000, 50_000, 100_000).forEach { bill ->
                val enabled = currentCash + bill <= ownerCash
                Surface(
                    onClick = {
                        if (enabled) {
                            haptics.cardTap()
                            onUpdateCash(currentCash + bill)
                        }
                    },
                    enabled = enabled,
                    shape = RoundedCornerShape(7.dp),
                    color = if (enabled) ChinatownPalette.Amber_FF39281A else MahoganyInk.copy(alpha = 0.5f),
                    border = BorderStroke(0.8.dp, if (enabled) BurnishedGold else BurnishedGold.copy(alpha = 0.2f)),
                ) {
                    Text(
                        text = "+${strings.formatShortUsd(bill)}",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (enabled) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                    )
                }
            }
            if (currentCash > 0) {
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onUpdateCash(0)
                    },
                    shape = RoundedCornerShape(7.dp),
                    color = LacquerRed.copy(alpha = 0.32f),
                    border = BorderStroke(0.8.dp, LacquerRed),
                ) {
                    Text(
                        text = "0",
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
        }

        // 2. Plots (Synced live with Tap-on-Map lot picking!)
        if (ownerLots.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                ownerLots.sortedBy { it.lotId }.forEach { lot ->
                    val selected = lot.lotId in selectedLots
                    val isSynergy = lot.lotId in synergyLotIds
                    val spec = ChinatownBoardLayout.lotById[lot.lotId]
                    val blockLetter = spec?.let { strings.blockLetter(it.blockId) } ?: ""
                    val biz = BusinessType.fromNameSafe(lot.businessType)
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onToggleLot(lot.lotId)
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            selected -> accent.copy(alpha = 0.28f)
                            isSynergy -> ImperialJade.copy(alpha = 0.22f)
                            else -> MahoganyInk
                        },
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 0.8.dp,
                            color = when {
                                selected -> accent
                                isSynergy -> BurnishedGoldBright
                                else -> BurnishedGold.copy(alpha = 0.3f)
                            },
                        ),
                        modifier = Modifier.testTag("$deedPrefix${lot.lotId}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            if (selected) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = accent, modifier = Modifier.size(11.dp))
                            }
                            if (biz != null) {
                                BusinessEmblemIcon(biz, Color(biz.colorHex), size = 11.dp)
                            }
                            Text(
                                text = "#${strings.digits(lot.lotId)}$blockLetter",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryCardSurface,
                            )
                            if (isSynergy && !selected) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(10.dp))
                            }
                        }
                    }
                }
            }
        }

        // 3. Shop Tiles
        val groupedShops = remember(ownerShopHand) {
            ownerShopHand.groupingBy { it }.eachCount().entries.toList()
        }
        if (groupedShops.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                groupedShops.forEach { (typeName, ownedCount) ->
                    val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
                    val pickedCount = selectedShops.count { it == typeName }
                    val selected = pickedCount > 0
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            if (pickedCount < ownedCount) {
                                onAdjustShop(typeName, +1)
                            } else {
                                repeat(pickedCount) { onAdjustShop(typeName, -1) }
                            }
                        },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected) Color(biz.colorHex).copy(alpha = 0.28f) else MahoganyInk,
                        border = BorderStroke(
                            width = if (selected) 1.3.dp else 0.8.dp,
                            color = if (selected) accent else Color(biz.colorHex).copy(alpha = 0.55f),
                        ),
                        modifier = Modifier.testTag("$shopPrefix$typeName"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            BusinessEmblemIcon(biz, Color(biz.colorHex), size = 12.dp)
                            Text(
                                text = "${strings.businessShort(biz)} ${strings.digits(pickedCount)}/${strings.digits(ownedCount)}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DockTradeOfferCard(
    gameState: GameState,
    offer: TradeOffer,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCounter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val fromPlayer = gameState.playerById(offer.fromPlayerId)
    val toPlayer = gameState.playerById(offer.toPlayerId)
    val otherName = if (isIncoming) (fromPlayer?.name ?: offer.fromPlayerId) else (toPlayer?.name ?: offer.toPlayerId)

    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (isIncoming) ChinatownPalette.Amber_FF39281A else ChinatownPalette.Mahogany_FF261A17,
        border = BorderStroke(1.2.dp, if (isIncoming) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.3f)),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(9.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = if (isIncoming) {
                    if (strings.isPersian) "پیشنهاد از $otherName" else "Offer from $otherName"
                } else {
                    if (strings.isPersian) "ارسال شده به $otherName" else "Sent to $otherName"
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BurnishedGoldBright,
            )
            Text(
                text = "${if (isIncoming) strings.youReceiveHeader else strings.youGiveHeader}: ${
                    formatDraftSideSummary(offer.offeredCash, offer.offeredLots.toSet(), offer.offeredShops, strings)
                }",
                fontSize = 10.sp,
                color = ChinatownPalette.Emerald_FF7BE0B8,
            )
            Text(
                text = "${if (isIncoming) strings.youGiveHeader else strings.youReceiveHeader}: ${
                    formatDraftSideSummary(offer.requestedCash, offer.requestedLots.toSet(), offer.requestedShops, strings)
                }",
                fontSize = 10.sp,
                color = ChinatownPalette.Crimson_FFFF8A80,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isIncoming) {
                    Button(
                        onClick = {
                            haptics.tradeAccepted()
                            onAccept()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(strings.acceptButton, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onCounter()
                        },
                        border = BorderStroke(1.dp, BurnishedGold),
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(strings.counterButton, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = BurnishedGoldBright)
                    }
                }
                OutlinedButton(
                    onClick = {
                        haptics.tradeRejected()
                        onDecline()
                    },
                    border = BorderStroke(1.dp, LacquerRed),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (isIncoming) strings.declineButton else strings.cancelLabel,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = ChinatownPalette.Crimson_FFFF8A80,
                    )
                }
            }
        }
    }
}

private fun formatDraftSideSummary(
    cash: Int,
    lots: Set<Int>,
    shops: List<String>,
    strings: AppStrings,
): String {
    val parts = mutableListOf<String>()
    if (cash > 0) parts += strings.formatShortUsd(cash)
    if (lots.isNotEmpty()) parts += lots.sorted().joinToString(",") { "#${strings.digits(it)}" }
    if (shops.isNotEmpty()) {
        val grouped = shops.groupingBy { it }.eachCount()
        parts += grouped.entries.joinToString(",") { (type, count) ->
            val short = BusinessType.fromNameSafe(type)?.let { strings.businessShort(it) } ?: type
            if (count > 1) "${strings.digits(count)}×$short" else short
        }
    }
    return if (parts.isEmpty()) "—" else parts.joinToString(" · ")
}

// =========================================================================
// TAB 3: CLANS STANDINGS, BOT STANCE & ONLINE SOCIAL ACTIONS
// =========================================================================

private fun LazyListScope.chinatownDockClansItems(
    gameState: GameState,
    viewingPlayer: PlayerState,
    vision: ChinatownMapVisionState,
    canReplaceWithBot: Boolean,
    friendUids: Set<String>,
    pendingFriendUids: Set<String>,
    blockedUids: Set<String>,
    strings: AppStrings,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onReplacePlayerWithBot: (String) -> Unit,
    onSendFriendRequest: (uid: String, name: String, avatarId: Int) -> Unit,
    onViewPlayerProfile: (String) -> Unit,
) {
    val rankedPlayers = gameState.players.sortedByDescending { p ->
        p.cash + ChinatownEngine.projectedIncomeForPlayer(gameState, p.id)
    }
    val phase = gameState.phaseEnum()
    val canSwitchSeat = gameState.modeEnum() == GameMode.PASS_AND_PLAY && phase == GamePhase.TRADE

    items(rankedPlayers, key = { "clan_${it.id}" }) { p ->
        val haptics = rememberBoardHaptics()
        val idx = rankedPlayers.indexOf(p)
        val lotCount = ChinatownEngine.ownedLotsForPlayer(gameState, p.id).size
        val inc = ChinatownEngine.projectedIncomeForPlayer(gameState, p.id)
        val completeChains = vision.chains.count { it.summary.ownerId == p.id && it.complete }
        val isMe = p.id == viewingPlayer.id
        val isOnline = gameState.modeEnum() == GameMode.ONLINE

        Surface(
            onClick = {
                if (canSwitchSeat && !p.isBot && !isMe) {
                    haptics.cardTap()
                    onSwitchPassAndPlayPlayer(p.id)
                } else if (isOnline && !p.isBot && !isMe) {
                    haptics.cardTap()
                    onViewPlayerProfile(p.id)
                }
            },
            shape = RoundedCornerShape(11.dp),
            color = if (isMe) ChinatownPalette.Mahogany_FF34221B else ChinatownPalette.Mahogany_FF261A17,
            border = BorderStroke(
                width = if (isMe) 1.3.dp else 0.8.dp,
                color = if (isMe) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.25f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "#${strings.digits(idx + 1)}",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = if (idx == 0) BurnishedGoldBright else IvoryCardSurface.copy(alpha = 0.65f),
                        )
                        PixelAvatarMedallion(
                            avatarId = p.avatarId,
                            ringColor = clanColor(p.colorIndex),
                            size = 26.dp,
                            isActive = isMe,
                            isBot = p.isBot,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = p.name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (p.isBot) BotChipTag()
                            }
                            Text(
                                text = buildString {
                                    append("${strings.digits(lotCount)} ${strings.plotsUnit}")
                                    append(" · ${strings.digits(p.shopHand.size)} ${strings.shopTilesUnit}")
                                    if (completeChains > 0) append(" · ★${strings.digits(completeChains)}")
                                },
                                fontSize = 9.5.sp,
                                color = IvoryCardSurface.copy(alpha = 0.72f),
                                maxLines = 1,
                            )
                        }
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.formatShortUsd(p.cash),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = BurnishedGoldBright,
                        )
                        if (inc > 0) {
                            Text(
                                text = "+${strings.formatShortUsd(inc)}${strings.perYearSuffix}",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = ChinatownPalette.Emerald_FF7BE0B8,
                            )
                        }
                    }
                }

                if (p.isBot) {
                    ChinatownBotMetaRow(
                        bot = p,
                        stance = ChinatownBotDiplomacy.resolveStance(gameState, p, viewingPlayer.id),
                        isPersian = strings.isPersian,
                    )
                }

                // Online friend request / host bot replacement controls
                val showFriendBtn = isOnline && !p.isBot && !isMe &&
                    p.id !in friendUids && p.id !in pendingFriendUids && p.id !in blockedUids
                val showBotReplace = canReplaceWithBot && !p.isBot && !isMe
                if (showFriendBtn || showBotReplace) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        if (showFriendBtn) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onSendFriendRequest(p.id, p.name, p.avatarId)
                                },
                                border = BorderStroke(0.9.dp, ImperialJade),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Default.PersonAdd, contentDescription = null, tint = ChinatownPalette.Emerald_FF7BE0B8, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (strings.isPersian) "افزودن دوست" else "Add Friend",
                                    fontSize = 9.5.sp,
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                        if (showBotReplace) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onReplacePlayerWithBot(p.id)
                                },
                                border = BorderStroke(0.9.dp, BurnishedGold),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Default.SmartToy, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(13.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (strings.isPersian) "جایگزینی با ربات" else "Assign Bot",
                                    fontSize = 9.5.sp,
                                    color = BurnishedGoldBright,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// PINNED SLIM BOTTOM PHASE CTA BAR
// =========================================================================

@Composable
private fun DockPinnedPhaseCta(
    gameState: GameState,
    viewingPlayer: PlayerState,
    selectedKeepLots: Set<Int>,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onToggleDoneTrading: () -> Unit,
    onToggleDoneBuilding: () -> Unit,
    onAdvanceIncome: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)

    Box(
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
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        when (phase) {
            GamePhase.DEAL_LOTS -> {
                val needed = minOf(quota.keepLots, viewingPlayer.dealtLotIds.size)
                val ready = !viewingPlayer.lotSelectionDone && selectedKeepLots.size == needed
                Button(
                    onClick = onConfirmKeepLots,
                    enabled = ready,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ImperialJade,
                        contentColor = IvoryCardSurface,
                    ),
                    border = if (ready) BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.65f)) else null,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("confirm_keep_lots_button"),
                ) {
                    Text(
                        text = if (viewingPlayer.lotSelectionDone) {
                            strings.plotsClaimedTitle
                        } else {
                            "${if (strings.isPersian) "تایید زمین‌ها" else "Confirm Deeds"} (${strings.digits(selectedKeepLots.size)}/${strings.digits(needed)})"
                        },
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            GamePhase.DRAW_SHOPS -> {
                val enabled = !viewingPlayer.shopsDrawnThisYear
                Button(
                    onClick = onDrawShops,
                    enabled = enabled,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    border = if (enabled) BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.7f)) else null,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("draw_shops_button"),
                ) {
                    Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (viewingPlayer.shopsDrawnThisYear) {
                            strings.shopsDrawnTitle
                        } else {
                            String.format(strings.drawShopsButton, strings.digits(quota.drawShops))
                        },
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            GamePhase.TRADE -> {
                val doneCount = gameState.players.count { it.doneTrading }
                Button(
                    onClick = onToggleDoneTrading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (viewingPlayer.doneTrading) ChinatownPalette.Mahogany_FF3E2C25 else ImperialJade,
                        contentColor = IvoryCardSurface,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (viewingPlayer.doneTrading) BurnishedGold else BurnishedGoldBright.copy(alpha = 0.65f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("done_trading_button"),
                ) {
                    Text(
                        text = "${if (viewingPlayer.doneTrading) strings.reopenTradeButton else strings.doneTradingButton} · ${strings.digits(doneCount)}/${strings.digits(gameState.players.size)}",
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            GamePhase.BUILD -> {
                val doneCount = gameState.players.count { it.doneBuilding }
                Button(
                    onClick = onToggleDoneBuilding,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (viewingPlayer.doneBuilding) ChinatownPalette.Mahogany_FF3E2C25 else ImperialJade,
                        contentColor = IvoryCardSurface,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (viewingPlayer.doneBuilding) BurnishedGold else BurnishedGoldBright.copy(alpha = 0.65f),
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("done_building_button"),
                ) {
                    Text(
                        text = if (viewingPlayer.doneBuilding) {
                            String.format(
                                strings.waitingBuildResume,
                                strings.digits(doneCount),
                                strings.digits(gameState.players.size),
                            )
                        } else {
                            String.format(strings.finishBuildingCollect, strings.digits(gameState.year))
                        },
                        style = TextStyle(
                            fontSize = 11.sp,
                            lineHeight = 12.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            GamePhase.INCOME -> {
                Button(
                    onClick = onAdvanceIncome,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = LacquerRed,
                        contentColor = IvoryCardSurface,
                    ),
                    border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.75f)),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .testTag("dock_advance_after_income_button"),
                ) {
                    Text(
                        text = if (gameState.year >= ChinatownEngine.TOTAL_YEARS) strings.viewFinalStandings
                        else String.format(strings.advanceToYear, strings.digits(gameState.year + 1)),
                        style = TextStyle(
                            fontSize = 11.5.sp,
                            lineHeight = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            platformStyle = PlatformTextStyle(includeFontPadding = false),
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            else -> Unit
        }
    }
}

@Composable
private fun DockStatusBanner(
    title: String,
    body: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = BurnishedGoldBright,
            )
            Text(
                text = body,
                fontSize = 10.5.sp,
                color = IvoryCardSurface.copy(alpha = 0.88f),
                lineHeight = 14.sp,
            )
        }
    }
}
