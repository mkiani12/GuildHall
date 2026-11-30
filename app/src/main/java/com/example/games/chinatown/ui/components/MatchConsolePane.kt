package com.example.games.chinatown.ui.components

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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Storefront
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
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
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.viewmodel.SessionUiState
import com.example.games.chinatown.viewmodel.TradeDraft

/**
 * Redesigned Bottom Match Console featuring:
 * 1. Pinned Phase Action Bar with clear 1-line step cue, direct CTA, and Full-Screen / Split toggle.
 * 2. Icon + Label Tab Selector with live numeric badge counters (Hand, Trade Desk, Ledger).
 * 3. Spacious scrollable Hand, Full-Screen-capable Trade Desk, and Ledger views.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MatchConsolePane(
    gameState: GameState,
    viewingPlayer: PlayerState,
    uiState: SessionUiState,
    selectedTab: Int,
    isFullScreen: Boolean,
    handBadgeCount: Int,
    incomingOfferCount: Int,
    totalPendingOfferCount: Int,
    unreadLedgerCount: Int,
    onToggleFullScreen: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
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
    val phase = gameState.phaseEnum()

    val consoleBorderColor by animateColorAsState(
        targetValue = if (isFullScreen) BurnishedGold else HairlineSepia,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "consoleBorderColor",
    )
    val consoleElevation by animateDpAsState(
        targetValue = if (isFullScreen) 8.dp else 2.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "consoleElevation",
    )
    val consoleCornerRadius by animateDpAsState(
        targetValue = if (isFullScreen) 14.dp else 16.dp,
        animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
        label = "consoleCornerRadius",
    )

    Surface(
        shape = RoundedCornerShape(consoleCornerRadius),
        color = IvoryCardSurface,
        border = BorderStroke(1.2.dp, consoleBorderColor),
        shadowElevation = consoleElevation,
        modifier = modifier.testTag("match_console_pane"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Unified PhaseActionBar (Phase Step Cue + Primary CTA + Full-Screen Toggle + Integrated Icon Tabs & Dynamic Counters)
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
                isFullScreen = isFullScreen,
                onSelectTab = onSelectTab,
                onToggleFullScreen = {
                    haptics.cardTap()
                    onToggleFullScreen()
                },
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

            // 2. Pass-and-Play human seat switcher during Trade phase
            if (gameState.modeEnum() == GameMode.PASS_AND_PLAY &&
                phase == GamePhase.TRADE &&
                gameState.players.count { !it.isBot } > 1
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ParchmentSurface)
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

            HorizontalDivider(color = HairlineSepia)

            // 4. Scrollable Active Tab Content with smooth slide-in & fade transitions
            AnimatedContent(
                targetState = isFullScreen to selectedTab,
                transitionSpec = {
                    val (prevFull, prevTab) = initialState
                    val (nextFull, nextTab) = targetState
                    when {
                        prevFull != nextFull && nextFull -> {
                            // Entering Full-Screen: slide up gently + fade in
                            (slideInVertically(
                                animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                                initialOffsetY = { (it / 10).coerceAtMost(88) },
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                            )) togetherWith (slideOutVertically(
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                targetOffsetY = { -(it / 16).coerceAtMost(48) },
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            ))
                        }
                        prevFull != nextFull && !nextFull -> {
                            // Returning to Default Split: slide down gently + fade in
                            (slideInVertically(
                                animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),
                                initialOffsetY = { -(it / 10).coerceAtMost(72) },
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                            )) togetherWith (slideOutVertically(
                                animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
                                targetOffsetY = { (it / 14).coerceAtMost(56) },
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            ))
                        }
                        else -> {
                            // Switching console tabs: subtle directional horizontal slide + fade
                            val dir = if (nextTab >= prevTab) 1 else -1
                            (slideInHorizontally(
                                animationSpec = tween(durationMillis = 210, easing = FastOutSlowInEasing),
                                initialOffsetX = { dir * (it / 14).coerceAtMost(44) },
                            ) + fadeIn(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                            )) togetherWith (slideOutHorizontally(
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                targetOffsetX = { -dir * (it / 18).coerceAtMost(32) },
                            ) + fadeOut(
                                animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),
                            ))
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
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    when (activeTab) {
                        0 -> PhaseAndHandPanel(
                            gameState = gameState,
                            viewingPlayer = viewingPlayer,
                            selectedKeepLots = uiState.selectedKeepLots,
                            selectedShopToBuild = uiState.selectedShopToBuild,
                            onToggleKeepLot = onToggleKeepLot,
                            onConfirmKeepLots = onConfirmKeepLots,
                            onDrawShops = onDrawShops,
                            onSelectShopToBuild = onSelectShopToBuild,
                            onToggleDoneBuilding = onToggleDoneBuilding,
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
                        )
                        2 -> LedgerFeedPanel(gameState = gameState)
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
    onToggleKeepLot: (Int) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onSelectShopToBuild: (String?) -> Unit,
    onToggleDoneBuilding: (Boolean) -> Unit,
    onUndoLastBuild: () -> Unit,
    onUndoAllBuilds: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)

    when (phase) {
        GamePhase.DEAL_LOTS -> {
            if (viewingPlayer.lotSelectionDone) {
                ConsoleStatusCard(
                    title = strings.plotsClaimedTitle,
                    body = strings.plotsClaimedWaiting,
                )
            } else {
                val needed = minOf(quota.keepLots, viewingPlayer.dealtLotIds.size)
                Text(
                    text = strings.tapGlowingLotsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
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
                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onConfirmKeepLots()
                    },
                    enabled = selectedKeepLots.size == needed,
                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("confirm_keep_lots_button"),
                ) {
                    Text(
                        String.format(
                            strings.claimPlotsButton,
                            strings.digits(selectedKeepLots.size),
                            strings.digits(needed),
                        )
                    )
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
                    color = BurnishedGoldContainer.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = String.format(
                                strings.drawShopsHint,
                                strings.digits(quota.drawShops),
                                strings.digits(gameState.shopBag.size),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Button(
                            onClick = {
                                haptics.drawTiles()
                                onDrawShops()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("draw_shops_button"),
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(String.format(strings.drawShopsButton, strings.digits(quota.drawShops)))
                        }
                    }
                }
            }
        }

        GamePhase.BUILD -> {
            val placementState = gameState.buildingPlacementStateFor(viewingPlayer.id)
            Text(
                text = if (selectedShopToBuild != null) {
                    val biz = BusinessType.fromNameSafe(selectedShopToBuild)
                    val bizLabel = biz?.let { strings.businessName(it) } ?: selectedShopToBuild
                    String.format(strings.tapGreenVacantHint, bizLabel)
                } else {
                    strings.tapShopThenPlotHint
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!viewingPlayer.doneBuilding && placementState.canUndo) {
                val lastBuild = placementState.latestAction!!
                val lastBiz = BusinessType.fromNameSafe(lastBuild.businessType)
                val lastBizLabel = lastBiz?.let { strings.businessName(it) } ?: lastBuild.businessType
                val maxHistory = com.example.games.chinatown.model.BuildingPlacementState.MAX_UNDO_HISTORY
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BurnishedGoldContainer.copy(alpha = 0.45f),
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("chinatown_staged_builds_card"),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = if (strings.isPersian) {
                                "چیدمان موقت (${strings.digits(placementState.undoCount)}/${strings.digits(maxHistory)}): آخرین $lastBizLabel در قطعه #${strings.digits(lastBuild.lotId)} — برای جابه‌جایی لمس کنید یا برگردانید."
                            } else {
                                "Unfinalized builds (${placementState.undoCount}/$maxHistory): last $lastBizLabel on #${lastBuild.lotId} — tap a newly built plot or Undo."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MahoganyInk,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onUndoLastBuild()
                                },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("chinatown_undo_build_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = null,
                                    tint = MahoganyInk,
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (strings.isPersian) {
                                        "برگشت (${strings.digits(placementState.undoCount)}/${strings.digits(maxHistory)})"
                                    } else {
                                        "Undo (${placementState.undoCount}/$maxHistory)"
                                    },
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MahoganyInk,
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
                                    border = BorderStroke(1.2.dp, LacquerRed.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("chinatown_reset_builds_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RestartAlt,
                                        contentDescription = null,
                                        tint = LacquerRed,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (strings.isPersian) "برگشت همه" else "Reset All",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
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

            Button(
                onClick = {
                    haptics.milestoneConfirm()
                    onToggleDoneBuilding(!viewingPlayer.doneBuilding)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (viewingPlayer.doneBuilding) MaterialTheme.colorScheme.outline else LacquerRed
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("done_building_button"),
            ) {
                val doneCount = gameState.players.count { it.doneBuilding }
                Text(
                    if (viewingPlayer.doneBuilding) {
                        String.format(
                            strings.waitingBuildResume,
                            strings.digits(doneCount),
                            strings.digits(gameState.players.size),
                        )
                    } else {
                        String.format(strings.finishBuildingCollect, strings.digits(gameState.year))
                    }
                )
            }
        }

        else -> Unit
    }

    // Player's Tactile Die-Cut Shop Tile Tray
    HorizontalDivider(color = HairlineSepia)
    Text(
        text = "${strings.yourShopTilesHeader} (${strings.digits(viewingPlayer.shopHand.size)})",
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (viewingPlayer.shopHand.isEmpty()) {
        Text(
            text = strings.noUnplacedShops,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    } else {
        val grouped = viewingPlayer.shopHand.groupingBy { it }.eachCount()
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            grouped.forEach { (typeName, count) ->
                val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
                val isSelected = selectedShopToBuild == typeName && phase == GamePhase.BUILD
                ShopTileToken(
                    businessType = biz,
                    count = count,
                    selected = isSelected,
                    onClick = {
                        if (phase == GamePhase.BUILD) {
                            haptics.cardTap()
                            onSelectShopToBuild(typeName)
                        }
                    },
                    modifier = Modifier.testTag("hand_shop_$typeName"),
                )
            }
        }
    }

    // Family Standings Snapshot with Pixel Avatars & Bot Chips
    HorizontalDivider(color = HairlineSepia)
    Text(
        text = strings.familiesOnMottHeader,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    gameState.players.forEach { p ->
        val lotCount = ChinatownEngine.ownedLotsForPlayer(gameState, p.id).size
        val inc = ChinatownEngine.projectedIncomeForPlayer(gameState, p.id)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                PixelAvatarMedallion(
                    avatarId = p.avatarId,
                    ringColor = clanColor(p.colorIndex),
                    size = 28.dp,
                    isBot = p.isBot,
                )
                Text(
                    text = p.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (p.isBot) BotChipTag()
                Text(
                    text = "(${strings.digits(lotCount)} ${strings.plotsUnit})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
            Text(
                text = "${strings.formatUsd(p.cash)} (+${strings.formatUsd(inc)})",
                style = MaterialTheme.typography.labelSmall,
                color = BurnishedGold,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun LedgerFeedPanel(gameState: GameState) {
    val strings = LocalAppStrings.current
    if (gameState.ledger.isEmpty()) {
        Text(strings.noLedgerEntries, style = MaterialTheme.typography.bodySmall)
        return
    }
    gameState.ledger.asReversed().forEach { entry ->
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = ParchmentSurface,
            border = BorderStroke(0.8.dp, HairlineSepia),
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
                    color = LacquerRed,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.digits(entry.summary),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun ConsoleStatusCard(title: String, body: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ImperialJade.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ImperialJade),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = ImperialJade)
            Text(body, style = MaterialTheme.typography.bodySmall)
        }
    }
}
