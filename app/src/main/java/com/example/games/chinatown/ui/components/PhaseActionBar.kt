package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import com.example.core.ui.GuildChangePopBox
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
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
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState

/**
 * Three ergonomic tabletop drawer heights for the Chinatown tools & inventory console:
 * - [PEEK]: Compact action + tab bar only (~110dp) so the Chinatown board fills ~82% of the workspace.
 * - [SPLIT]: Balanced tabletop split (~56% tools & inventory, ~44% interactive map).
 * - [EXPANDED]: Full-workspace workshop for spacious inventory, trade, and ledger browsing.
 */
enum class ConsoleDetent {
    PEEK,
    SPLIT,
    EXPANDED,
}

/**
 * Streamlined, low-chrome PhaseActionBar engineered to maximize scrollable inventory space:
 * 1. Flush 3dp gilded 5-step annual phase progress bar.
 * 2. Tactile drag handle (swipe up/down or tap to cycle Peek / Split / Expanded).
 * 3. Single compact Action Strip (Phase icon + concise cue + direct CTA + Peek / Full controls).
 * 4. Clean 4-tab Segmented Rail (Hand, Trade, Log, Clans) with live animated counter badges.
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
    consoleDetent: ConsoleDetent,
    isWide: Boolean = false,
    onSelectTab: (Int) -> Unit,
    onChangeDetent: (ConsoleDetent) -> Unit,
    onConfirmKeepLots: () -> Unit,
    onDrawShops: () -> Unit,
    onToggleDoneTrading: () -> Unit,
    onToggleDoneBuilding: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val phase = gameState.phaseEnum()
    val quota = ChinatownEngine.quotaFor(gameState.players.size, gameState.year)
    val isFullScreen = consoleDetent == ConsoleDetent.EXPANDED
    val isPeek = consoleDetent == ConsoleDetent.PEEK && !isWide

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
        targetValue = when {
            isFullScreen -> ChinatownPalette.Mahogany_FF2B1C17
            isDark -> ChinatownPalette.Mahogany_FF231815
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "phaseActionBarBg",
    )
    val tabTrackBg by animateColorAsState(
        targetValue = when {
            isFullScreen -> ChinatownPalette.Mahogany_FF1C120F
            isDark -> ChinatownPalette.Mahogany_FF1A110E
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "phaseTabTrackBg",
    )
    val titleColor by animateColorAsState(
        targetValue = if (isFullScreen || isDark) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "phaseTitleColor",
    )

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

    // Accumulated drag distance for smooth detent snapping on the header grabber
    var dragAccumulatedPx by remember { mutableFloatStateOf(0f) }

    val dragModifier = if (!isWide) {
        Modifier.pointerInput(consoleDetent) {
            detectVerticalDragGestures(
                onDragStart = { dragAccumulatedPx = 0f },
                onVerticalDrag = { _, dragAmount ->
                    dragAccumulatedPx += dragAmount
                },
                onDragEnd = {
                    val threshold = 48f
                    if (dragAccumulatedPx < -threshold) {
                        // Swiped up -> expand one detent
                        val next = when (consoleDetent) {
                            ConsoleDetent.PEEK -> ConsoleDetent.SPLIT
                            ConsoleDetent.SPLIT -> ConsoleDetent.EXPANDED
                            ConsoleDetent.EXPANDED -> ConsoleDetent.EXPANDED
                        }
                        if (next != consoleDetent) {
                            haptics.cardTap()
                            onChangeDetent(next)
                        }
                    } else if (dragAccumulatedPx > threshold) {
                        // Swiped down -> collapse one detent
                        val next = when (consoleDetent) {
                            ConsoleDetent.EXPANDED -> ConsoleDetent.SPLIT
                            ConsoleDetent.SPLIT -> ConsoleDetent.PEEK
                            ConsoleDetent.PEEK -> ConsoleDetent.PEEK
                        }
                        if (next != consoleDetent) {
                            haptics.cardTap()
                            onChangeDetent(next)
                        }
                    }
                    dragAccumulatedPx = 0f
                },
            )
        }
    } else {
        Modifier
    }

    Surface(
        color = barBg,
        modifier = modifier
            .fillMaxWidth()
            .then(dragModifier)
            .testTag("phase_action_bar"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Flush 3dp gilded 5-segment Annual Phase Micro-Progress Bar (replaces tall stepper!)
            if (phase != GamePhase.GAME_OVER) {
                ChinatownMicroPhaseTrack(currentPhase = phase)
            }

            // 2. Tactile Drag Grabber Strip in Portrait (tap cycles Split <-> Expanded, or Peek -> Split)
            if (!isWide) {
                val grabberDesc = when (consoleDetent) {
                    ConsoleDetent.PEEK -> strings.expandToolsDrawerLabel
                    ConsoleDetent.SPLIT -> strings.fullScreenConsoleLabel
                    ConsoleDetent.EXPANDED -> strings.defaultSplitConsoleLabel
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics.cardTap()
                            val next = when (consoleDetent) {
                                ConsoleDetent.PEEK -> ConsoleDetent.SPLIT
                                ConsoleDetent.SPLIT -> ConsoleDetent.EXPANDED
                                ConsoleDetent.EXPANDED -> ConsoleDetent.SPLIT
                            }
                            onChangeDetent(next)
                        }
                        .padding(top = 6.dp, bottom = 2.dp)
                        .semantics { contentDescription = grabberDesc }
                        .testTag("console_drag_handle"),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(40.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (isFullScreen || isDark) BurnishedGoldBright.copy(alpha = 0.72f)
                                else BurnishedGold.copy(alpha = 0.65f)
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // 3. Compact Action Strip: Phase Icon + Concise Cue + Direct CTA + Detent Controls
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pinned_phase_action_bar"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    GuildChangePopBox(triggerKey = phase, peakScale = 1.16f) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .graphicsLayer {
                                    if (actionRequired) {
                                        scaleX = attentionPulse
                                        scaleY = attentionPulse
                                    }
                                }
                                .clip(CircleShape)
                                .background(cueAccent.copy(alpha = if (isFullScreen || isDark) 0.28f else 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = phaseIcon,
                                contentDescription = null,
                                tint = if (isFullScreen || isDark) BurnishedGoldBright else cueAccent,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = cueTitle,
                        transitionSpec = {
                            (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(180)) togetherWith
                                slideOutVertically(tween(140)) { -it / 3 } + fadeOut(tween(120)))
                                .using(SizeTransform(clip = false))
                        },
                        modifier = Modifier.weight(1f),
                        label = "chinatown_phase_cue_text",
                    ) { titleText ->
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            ),
                            color = titleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    if (ctaLabel != null && onCtaClick != null) {
                        Button(
                            onClick = onCtaClick,
                            enabled = ctaEnabled,
                            colors = ButtonDefaults.buttonColors(containerColor = ctaColor),
                            contentPadding = PaddingValues(horizontal = 11.dp, vertical = 2.dp),
                            shape = RoundedCornerShape(9.dp),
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

                    // Portrait Map-Focus (Peek) / Restore Split button
                    if (!isWide && consoleDetent != ConsoleDetent.EXPANDED) {
                        val peekDesc = if (isPeek) strings.showToolsLabel else strings.focusMapLabel
                        Surface(
                            onClick = {
                                haptics.cardTap()
                                onChangeDetent(if (isPeek) ConsoleDetent.SPLIT else ConsoleDetent.PEEK)
                            },
                            shape = RoundedCornerShape(9.dp),
                            color = if (isPeek) BurnishedGoldBright else MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(36.dp)
                                .semantics { contentDescription = peekDesc }
                                .testTag("console_peek_toggle"),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPeek) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = peekDesc,
                                    tint = if (isPeek) MahoganyInk else if (isDark) IvoryCardSurface else MahoganyInk,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    // Expand Full-Screen / Return to Split button
                    val toggleDesc = if (isFullScreen) strings.defaultSplitConsoleLabel else strings.fullScreenConsoleLabel
                    val toggleBg by animateColorAsState(
                        targetValue = if (isFullScreen) BurnishedGoldBright else MahoganyInk,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "toggleBg",
                    )
                    val toggleIconTint by animateColorAsState(
                        targetValue = if (isFullScreen) MahoganyInk else BurnishedGoldBright,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                        label = "toggleIconTint",
                    )
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onChangeDetent(if (isFullScreen) ConsoleDetent.SPLIT else ConsoleDetent.EXPANDED)
                        },
                        shape = RoundedCornerShape(9.dp),
                        color = toggleBg,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier
                            .height(36.dp)
                            .widthIn(min = 36.dp)
                            .semantics { contentDescription = toggleDesc }
                            .testTag("console_fullscreen_toggle"),
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isFullScreen) Icons.Default.CloseFullscreen else Icons.Default.OpenInFull,
                                contentDescription = toggleDesc,
                                tint = toggleIconTint,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                // 4. Clean 4-Tab Segmented Rail (Hand, Trade, Log, Clans)
                val clansLabel = strings.clansSummaryLabel
                Surface(
                    shape = RoundedCornerShape(11.dp),
                    color = tabTrackBg,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isFullScreen || isDark) BurnishedGold.copy(alpha = 0.32f) else HairlineSepia,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("phase_action_bar_tabs"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        PhaseActionTabPill(
                            selected = selectedTab == 0,
                            isDarkBar = isFullScreen || isDark,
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
                                if (isPeek) onChangeDetent(ConsoleDetent.SPLIT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PhaseActionTabPill(
                            selected = selectedTab == 1,
                            isDarkBar = isFullScreen || isDark,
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
                                if (isPeek) onChangeDetent(ConsoleDetent.SPLIT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PhaseActionTabPill(
                            selected = selectedTab == 2,
                            isDarkBar = isFullScreen || isDark,
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            label = strings.tabLedger,
                            counter = unreadLedgerCount,
                            counterColor = MahoganyInk,
                            pulseCounter = false,
                            pulseScale = 1f,
                            testTag = "console_tab_ledger",
                            onClick = {
                                haptics.cardTap()
                                onSelectTab(2)
                                if (isPeek) onChangeDetent(ConsoleDetent.SPLIT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        PhaseActionTabPill(
                            selected = selectedTab == 3,
                            isDarkBar = isFullScreen || isDark,
                            icon = Icons.Default.Groups,
                            label = clansLabel,
                            counter = 0,
                            counterColor = BurnishedGold,
                            pulseCounter = false,
                            pulseScale = 1f,
                            testTag = "console_tab_clans",
                            onClick = {
                                haptics.cardTap()
                                onSelectTab(3)
                                if (isPeek) onChangeDetent(ConsoleDetent.SPLIT)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChinatownMicroPhaseTrack(currentPhase: GamePhase) {
    val steps = listOf(
        GamePhase.DEAL_LOTS,
        GamePhase.DRAW_SHOPS,
        GamePhase.TRADE,
        GamePhase.BUILD,
        GamePhase.INCOME,
    )
    val activeIdx = steps.indexOf(currentPhase).coerceAtLeast(0)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(3.dp)
            .testTag("chinatown_phase_stepper"),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        steps.forEachIndexed { idx, _ ->
            val segColor = when {
                idx < activeIdx -> ImperialJade
                idx == activeIdx -> BurnishedGoldBright
                else -> BurnishedGold.copy(alpha = 0.22f)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .background(segColor)
            )
        }
    }
}

@Composable
private fun PhaseActionTabPill(
    selected: Boolean,
    isDarkBar: Boolean,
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
    val pillBg by animateColorAsState(
        targetValue = when {
            selected && isDarkBar -> IvoryCardSurface
            selected -> MaterialTheme.colorScheme.surface
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "tabPillBg",
    )
    val contentTint by animateColorAsState(
        targetValue = when {
            selected && isDarkBar -> LacquerRed
            selected -> MaterialTheme.colorScheme.primary
            isDarkBar -> IvoryCardSurface.copy(alpha = 0.76f)
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "tabPillTint",
    )
    val pillBorder by animateColorAsState(
        targetValue = if (selected) BurnishedGold else Color.Transparent,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "tabPillBorder",
    )

    val accessibilityText = if (counter > 0) "$label ($counter)" else label

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = pillBg,
        border = BorderStroke(if (selected) 1.1.dp else 0.dp, pillBorder),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .height(38.dp)
            .semantics { contentDescription = accessibilityText }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentTint,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 10.5.sp,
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
            border = BorderStroke(0.8.dp, IvoryCardSurface.copy(alpha = 0.85f)),
            modifier = Modifier
                .widthIn(min = 17.dp)
                .height(17.dp)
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
                modifier = Modifier.padding(horizontal = 4.dp),
            ) {
                AnimatedContent(
                    targetState = count,
                    transitionSpec = {
                        (slideInVertically(tween(150)) { if (targetState > initialState) -it else it } +
                            fadeIn(tween(130))) togetherWith
                            (slideOutVertically(tween(130)) { if (targetState > initialState) it else -it } +
                                fadeOut(tween(110)))
                    },
                    label = "counterRoll",
                ) { displayCount ->
                    Text(
                        text = if (displayCount > 99) "99+" else strings.digits(displayCount),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            lineHeight = 11.sp,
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
