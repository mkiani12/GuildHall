package com.example.games.chinatown.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

/**
 * Unified PhaseActionBar combining:
 * 1. Pinned Phase Step Cue + Direct Primary CTA + Animated Full-Screen/Split toggle.
 * 2. Integrated Segmented Icon Tab Selector with animated dynamic counters showing
 *    required phase actions, pending trade offers, and unread ledger entries at a glance.
 */
@Composable
fun PhaseActionBar(
    gameState: GameState,
    viewingPlayer: PlayerState,
    selectedKeepLots: Set<Int>,
    selectedShopToBuild: String?,
    selectedTab: Int,
    handBadgeCount: Int,
    incomingOfferCount: Int,
    totalPendingOfferCount: Int,
    unreadLedgerCount: Int,
    isFullScreen: Boolean,
    onSelectTab: (Int) -> Unit,
    onToggleFullScreen: () -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onToggleDoneTrading: () -> Unit,
    onToggleDoneBuilding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)

    val phaseIcon: ImageVector
    val cueTitle: String
    val cueAccent: Color
    val actionRequired: Boolean
    var ctaLabel: String? = null
    var ctaEnabled = true
    var ctaColor = LacquerRed
    var ctaTag = "pinned_phase_cta"
    var onCtaClick: (() -> Unit)? = null

    when (phase) {
        GamePhase.DEAL_LOTS -> {
            phaseIcon = Icons.Default.Map
            val needed = minOf(quota.keepLots, viewingPlayer.dealtLotIds.size)
            actionRequired = !viewingPlayer.lotSelectionDone
            if (viewingPlayer.lotSelectionDone) {
                cueTitle = strings.stepCueWaitOthers
                cueAccent = ImperialJade
            } else {
                cueTitle = String.format(
                    strings.selectDealtCardsPrompt,
                    strings.digits(needed),
                    strings.digits(viewingPlayer.dealtLotIds.size),
                )
                cueAccent = LacquerRed
                ctaLabel = "${strings.digits(selectedKeepLots.size)}/${strings.digits(needed)}"
                ctaEnabled = selectedKeepLots.size == needed
                ctaColor = ImperialJade
                ctaTag = "pinned_confirm_keep_lots_button"
                onCtaClick = onConfirmKeepLots
            }
        }
        GamePhase.DRAW_SHOPS -> {
            phaseIcon = Icons.Default.Storefront
            actionRequired = !viewingPlayer.shopsDrawnThisYear
            if (viewingPlayer.shopsDrawnThisYear) {
                cueTitle = strings.stepCueWaitOthers
                cueAccent = ImperialJade
            } else {
                cueTitle = String.format(strings.yearShopDrawTitle, strings.digits(gameState.year))
                cueAccent = BurnishedGold
                ctaLabel = String.format(strings.drawShopsButton, strings.digits(quota.drawShops))
                ctaEnabled = true
                ctaColor = LacquerRed
                ctaTag = "pinned_draw_shops_button"
                onCtaClick = onDrawShops
            }
        }
        GamePhase.TRADE -> {
            phaseIcon = Icons.Default.Handshake
            val doneCount = gameState.players.count { it.doneTrading }
            actionRequired = !viewingPlayer.doneTrading && incomingOfferCount > 0
            cueTitle = if (viewingPlayer.doneTrading) {
                "${strings.stepCueWaitOthers} (${strings.digits(doneCount)}/${strings.digits(gameState.players.size)})"
            } else if (incomingOfferCount > 0) {
                "${strings.digits(incomingOfferCount)} ${strings.incomingOffersHeader.lowercase()}"
            } else {
                strings.negotiateOrReady
            }
            cueAccent = if (incomingOfferCount > 0) LacquerRed else ImperialJade
            ctaLabel = if (viewingPlayer.doneTrading) strings.reopenTradeButton else strings.doneTradingButton
            ctaEnabled = true
            ctaColor = if (viewingPlayer.doneTrading) MaterialTheme.colorScheme.outline else ImperialJade
            ctaTag = "pinned_done_trading_button"
            onCtaClick = onToggleDoneTrading
        }
        GamePhase.BUILD -> {
            phaseIcon = Icons.Default.Construction
            val vacantCount = ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id)
                .count { it.businessType == null }
            actionRequired = !viewingPlayer.doneBuilding && vacantCount > 0 && viewingPlayer.shopHand.isNotEmpty()
            cueTitle = if (viewingPlayer.doneBuilding) {
                strings.stepCueWaitOthers
            } else if (selectedShopToBuild != null) {
                val biz = BusinessType.fromNameSafe(selectedShopToBuild)
                val bizLabel = biz?.let { strings.businessName(it) } ?: selectedShopToBuild
                String.format(strings.tapGreenVacantHint, bizLabel)
            } else {
                String.format(strings.buildOnVacantTitle, strings.digits(vacantCount))
            }
            cueAccent = ImperialJade
            ctaLabel = if (viewingPlayer.doneBuilding) strings.reopenTradeButton else strings.readyCaps
            ctaEnabled = true
            ctaColor = if (viewingPlayer.doneBuilding) MaterialTheme.colorScheme.outline else LacquerRed
            ctaTag = "pinned_done_building_button"
            onCtaClick = onToggleDoneBuilding
        }
        else -> {
            phaseIcon = Icons.Default.CheckCircle
            actionRequired = false
            cueTitle = strings.phaseTitle(phase)
            cueAccent = BurnishedGold
        }
    }

    val barBg by animateColorAsState(
        targetValue = if (isFullScreen) Color(0xFF2B1C17) else Color(0xFFF6ECDA),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "phaseActionBarBg",
    )
    val tabTrackBg by animateColorAsState(
        targetValue = if (isFullScreen) Color(0xFF1F1410) else Color(0xFFEBDCC4),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "phaseTabTrackBg",
    )
    val titleColor by animateColorAsState(
        targetValue = if (isFullScreen) IvoryCardSurface else MahoganyInk,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "phaseTitleColor",
    )

    // Subtle attention pulse for active incoming offers or urgent phase actions
    val pulseTransition = rememberInfiniteTransition(label = "phaseActionPulse")
    val attentionPulse by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "attentionScale",
    )

    Surface(
        color = barBg,
        modifier = modifier
            .fillMaxWidth()
            .testTag("phase_action_bar"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Tier 1: Phase Step Cue + Direct CTA + Full-Screen/Split Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pinned_phase_action_bar"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .graphicsLayer {
                            if (actionRequired) {
                                scaleX = attentionPulse
                                scaleY = attentionPulse
                            }
                        }
                        .clip(CircleShape)
                        .background(cueAccent.copy(alpha = if (isFullScreen) 0.30f else 0.17f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = phaseIcon,
                        contentDescription = null,
                        tint = if (isFullScreen) BurnishedGoldBright else cueAccent,
                        modifier = Modifier.size(16.dp),
                    )
                }

                Text(
                    text = cueTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                if (ctaLabel != null && onCtaClick != null) {
                    Button(
                        onClick = onCtaClick,
                        enabled = ctaEnabled,
                        colors = ButtonDefaults.buttonColors(containerColor = ctaColor),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag(ctaTag),
                    ) {
                        Text(
                            text = ctaLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = IvoryCardSurface,
                            maxLines = 1,
                        )
                    }
                }

                // Animated Expand / Collapse Full-Screen Toggle Pill
                val toggleDesc = if (isFullScreen) strings.defaultSplitConsoleLabel else strings.fullScreenConsoleLabel
                val toggleBg by animateColorAsState(
                    targetValue = if (isFullScreen) BurnishedGoldBright else MahoganyInk,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "toggleBg",
                )
                val toggleIconTint by animateColorAsState(
                    targetValue = if (isFullScreen) MahoganyInk else BurnishedGoldBright,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "toggleIconTint",
                )
                val toggleTextTint by animateColorAsState(
                    targetValue = if (isFullScreen) MahoganyInk else IvoryCardSurface,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
                    label = "toggleTextTint",
                )
                Surface(
                    onClick = onToggleFullScreen,
                    shape = RoundedCornerShape(10.dp),
                    color = toggleBg,
                    border = BorderStroke(1.dp, BurnishedGold),
                    modifier = Modifier
                        .height(36.dp)
                        .semantics { contentDescription = toggleDesc }
                        .testTag("console_fullscreen_toggle"),
                ) {
                    AnimatedContent(
                        targetState = isFullScreen,
                        transitionSpec = {
                            (slideInVertically(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                initialOffsetY = { if (targetState) it / 2 else -it / 2 },
                            ) + fadeIn(tween(180))) togetherWith (slideOutVertically(
                                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                                targetOffsetY = { if (targetState) -it / 2 else it / 2 },
                            ) + fadeOut(tween(140)))
                        },
                        label = "togglePillContent",
                    ) { expanded ->
                        val labelText = if (expanded) strings.defaultSplitConsoleLabel else strings.fullScreenConsoleLabel
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (expanded) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                                contentDescription = labelText,
                                tint = toggleIconTint,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = toggleTextTint,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Tier 2: Integrated Segmented Icon Tabs with Dynamic Animated Counters
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tabTrackBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isFullScreen) BurnishedGold.copy(alpha = 0.35f) else HairlineSepia,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("phase_action_bar_tabs"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PhaseActionTabPill(
                        selected = selectedTab == 0,
                        isFullScreen = isFullScreen,
                        icon = Icons.Default.Style,
                        label = strings.tabHand,
                        counter = handBadgeCount,
                        counterColor = ImperialJade,
                        pulseCounter = handBadgeCount > 0 && selectedTab != 0,
                        pulseScale = attentionPulse,
                        testTag = "console_tab_hand",
                        onClick = {
                            haptics.cardTap()
                            onSelectTab(0)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PhaseActionTabPill(
                        selected = selectedTab == 1,
                        isFullScreen = isFullScreen,
                        icon = Icons.Default.Handshake,
                        label = strings.tabTradeDesk,
                        counter = totalPendingOfferCount,
                        counterColor = if (incomingOfferCount > 0) LacquerRed else BurnishedGold,
                        pulseCounter = incomingOfferCount > 0,
                        pulseScale = attentionPulse,
                        testTag = "console_tab_trade",
                        onClick = {
                            haptics.cardTap()
                            onSelectTab(1)
                        },
                        modifier = Modifier.weight(1f),
                    )
                    PhaseActionTabPill(
                        selected = selectedTab == 2,
                        isFullScreen = isFullScreen,
                        icon = Icons.Default.ReceiptLong,
                        label = strings.tabLedger,
                        counter = unreadLedgerCount,
                        counterColor = MahoganyInk,
                        pulseCounter = false,
                        pulseScale = 1f,
                        testTag = "console_tab_ledger",
                        onClick = {
                            haptics.cardTap()
                            onSelectTab(2)
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun PhaseActionTabPill(
    selected: Boolean,
    isFullScreen: Boolean,
    icon: ImageVector,
    label: String,
    counter: Int,
    counterColor: Color,
    pulseCounter: Boolean,
    pulseScale: Float,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val pillBg by animateColorAsState(
        targetValue = when {
            selected -> IvoryCardSurface
            isFullScreen -> Color.Transparent
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tabPillBg",
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            selected -> LacquerRed
            isFullScreen -> IvoryCardSurface.copy(alpha = 0.78f)
            else -> MahoganyInk.copy(alpha = 0.72f)
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tabPillTint",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) BurnishedGold else Color.Transparent,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "tabPillBorder",
    )

    val accessibilityText = if (counter > 0) "$label ($counter)" else label

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = pillBg,
        border = BorderStroke(if (selected) 1.2.dp else 0.dp, pillBorder),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(48.dp)
            .semantics { contentDescription = accessibilityText }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(17.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 11.sp,
                ),
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            DynamicCounterBadge(
                count = counter,
                containerColor = counterColor,
                pulse = pulseCounter,
                pulseScale = pulseScale,
                testTag = "${testTag}_badge",
            )
        }
    }
}

@Composable
private fun DynamicCounterBadge(
    count: Int,
    containerColor: Color,
    pulse: Boolean,
    pulseScale: Float,
    testTag: String,
) {
    val strings = LocalAppStrings.current
    AnimatedVisibility(
        visible = count > 0,
        enter = scaleIn(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            )
        ) + fadeIn(tween(150)),
        exit = scaleOut(tween(150)) + fadeOut(tween(130)),
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = containerColor,
            border = BorderStroke(1.dp, IvoryCardSurface.copy(alpha = 0.85f)),
            modifier = Modifier
                .widthIn(min = 20.dp)
                .height(20.dp)
                .graphicsLayer {
                    if (pulse) {
                        scaleX = pulseScale
                        scaleY = pulseScale
                    }
                }
                .testTag(testTag),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 5.dp),
            ) {
                AnimatedContent(
                    targetState = count,
                    transitionSpec = {
                        (slideInVertically(tween(160)) { if (targetState > initialState) -it else it } +
                            fadeIn(tween(140))) togetherWith
                            (slideOutVertically(tween(140)) { if (targetState > initialState) it else -it } +
                                fadeOut(tween(120)))
                    },
                    label = "counterRoll",
                ) { displayCount ->
                    Text(
                        text = if (displayCount > 99) "99+" else strings.digits(displayCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = IvoryCardSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
