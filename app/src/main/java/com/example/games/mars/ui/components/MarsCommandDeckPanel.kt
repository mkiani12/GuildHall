package com.example.games.mars.ui.components

import com.example.core.ui.mirrorForRtl

import com.example.core.theme.MarsPalette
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CloseFullscreen
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.ImperialJadeLight
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.OnImperialJade
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsPlayedCardHistoryItem
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.MarsTableauIntelHelper
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens
import com.example.games.mars.viewmodel.MarsDeckTab
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsUiState

/**
 * Three ergonomic drawer detents matching Chinatown's tabletop console ergonomics:
 * - [PEEK]: Compact draggable header + 4-tab bar (~112dp) so the Tharsis Mars board fills ~80% of workspace.
 * - [SPLIT]: Balanced tabletop split (~56% tools & cards, ~44% interactive Tharsis hex board).
 * - [EXPANDED]: Full-workspace workshop with 2-column project card grid for effortless browsing.
 */
enum class MarsConsoleDetent {
    PEEK,
    SPLIT,
    EXPANDED;

    fun nextOnDragUp(): MarsConsoleDetent = when (this) {
        PEEK -> SPLIT
        SPLIT -> EXPANDED
        EXPANDED -> EXPANDED
    }

    fun nextOnDragDown(): MarsConsoleDetent = when (this) {
        EXPANDED -> SPLIT
        SPLIT -> PEEK
        PEEK -> PEEK
    }

    fun nextOnHandleTap(): MarsConsoleDetent = when (this) {
        PEEK -> SPLIT
        SPLIT -> EXPANDED
        EXPANDED -> SPLIT
    }

    fun nextOnPeekToggle(): MarsConsoleDetent = when (this) {
        PEEK -> SPLIT
        SPLIT -> PEEK
        EXPANDED -> SPLIT
    }

    fun nextOnFullscreenToggle(): MarsConsoleDetent = when (this) {
        EXPANDED -> SPLIT
        PEEK, SPLIT -> EXPANDED
    }
}

/**
 * Authentic Terraforming Mars Player Mat & Command Console Panel.
 * Supports 3 Chinatown-style detents ([MarsConsoleDetent.PEEK], [MarsConsoleDetent.SPLIT], [MarsConsoleDetent.EXPANDED]),
 * vertical swipe gestures, compact Peek/Full-Screen toggles, 6-Resource Player Board Strip, and Action Footer.
 */
@Composable
fun MarsCommandDeckPanel(
    state: MarsMatchState,
    uiState: MarsUiState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    viewModel: MarsSessionViewModel,
    consoleDetent: MarsConsoleDetent,
    isWide: Boolean,
    onChangeDetent: (MarsConsoleDetent) -> Unit,
    onOpenResourceLegend: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val isFullScreen = consoleDetent == MarsConsoleDetent.EXPANDED
    val isPeek = consoleDetent == MarsConsoleDetent.PEEK && !isWide

    val hasActionsLeft = MarsRulesEngine.hasActionsRemaining(state, player)
    val canTakeActionNow = isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null && hasActionsLeft
    val plantNeed = MarsRulesEngine.plantCostForGreenery(player)
    val canConvertPlants = (state.phase == MarsPhase.MARS_FINAL_GREENERY && isMyTurn && state.pendingPrompt == null && player.resources.plants >= plantNeed) ||
        (canTakeActionNow && player.resources.plants >= plantNeed)
    val canConvertHeat = canTakeActionNow && player.resources.heat >= 8 && state.temperature < MarsRulesEngine.MAX_TEMP

    val consoleBorderColor by animateColorAsState(
        targetValue = if (isFullScreen) BurnishedGold else BurnishedGold.copy(alpha = 0.72f),
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "marsConsoleBorderColor",
    )
    val consoleElevation by animateDpAsState(
        targetValue = if (isFullScreen) 8.dp else 3.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "marsConsoleElevation",
    )
    val consoleCornerRadius by animateDpAsState(
        targetValue = if (isFullScreen) 14.dp else 18.dp,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "marsConsoleCornerRadius",
    )

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        shape = RoundedCornerShape(consoleCornerRadius),
        border = BorderStroke(1.3.dp, consoleBorderColor),
        shadowElevation = consoleElevation,
        modifier = modifier.testTag("mars_command_deck_panel"),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Draggable Chinatown-Style Header Bar (Grabber + Status/Detent Controls + 4 Tabs)
            MarsConsoleHeaderBar(
                state = state,
                player = player,
                isMyTurn = isMyTurn,
                selectedTab = uiState.selectedTab,
                consoleDetent = consoleDetent,
                isWide = isWide,
                isFullScreen = isFullScreen,
                isPeek = isPeek,
                isDark = isDark,
                strings = strings,
                onSelectTab = { tab ->
                    viewModel.selectTab(tab)
                    if (isPeek) onChangeDetent(MarsConsoleDetent.SPLIT)
                },
                onChangeDetent = onChangeDetent,
            )

            // When collapsed to Peek (Map Focus), hide body completely so the Tharsis board dominates!
            if (!isPeek) {
                HorizontalDivider(
                    color = if (isDark) BurnishedGold.copy(alpha = 0.22f) else HairlineSepia,
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 2. Iconized Six-Resource Stockpile & Production Strip
                    MarsResourceStrip(
                        player = player,
                        plantCostForGreenery = plantNeed,
                        canConvertPlants = canConvertPlants,
                        canConvertHeat = canConvertHeat,
                        isPersian = strings.isPersian,
                        onConvertPlants = {
                            haptics.cardTap()
                            viewModel.convertPlantsToGreenery(player.id)
                        },
                        onConvertHeat = {
                            haptics.cardTap()
                            viewModel.convertHeatToTemp(player.id)
                        },
                        onShowLegend = {
                            haptics.cardTap()
                            onOpenResourceLegend()
                        },
                    )

                    // 3. Animated Tab Content (Grid in Full-Screen, Horizontal Carousel in Split) or Prelude Launch Deck
                    if (state.phase == MarsPhase.MARS_PRELUDE) {
                        PreludePhaseLaunchDeck(
                            player = player,
                            isMyTurn = isMyTurn && state.pendingPrompt == null,
                            strings = strings,
                            onPlayPrelude = { cid ->
                                haptics.cardTap()
                                viewModel.playPreludeCard(player.id, cid)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    } else {
                        AnimatedContent(
                        targetState = isFullScreen to uiState.selectedTab,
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
                                    val dir = if (nextTab.ordinal >= prevTab.ordinal) 1 else -1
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
                        label = "marsConsoleModeAndTabContent",
                    ) { (fullScreenMode, activeTab) ->
                        when (activeTab) {
                            MarsDeckTab.HAND -> HandTabBody(
                                state = state,
                                uiState = uiState,
                                player = player,
                                isMyTurn = isMyTurn && hasActionsLeft,
                                isFullScreen = fullScreenMode,
                                strings = strings,
                                onTapCard = { cid ->
                                    haptics.cardTap()
                                    viewModel.openPaymentDialog(cid)
                                },
                            )

                            MarsDeckTab.TABLEAU -> TableauActionsTabBody(
                                state = state,
                                player = player,
                                isMyTurn = isMyTurn && hasActionsLeft,
                                strings = strings,
                                onActivate = { cid ->
                                    haptics.cardTap()
                                    viewModel.activateCardAction(player.id, cid)
                                },
                            )

                            MarsDeckTab.PROJECTS -> StandardProjectsTabBody(
                                state = state,
                                player = player,
                                isMyTurn = isMyTurn && hasActionsLeft,
                                strings = strings,
                                onUseProject = { proj ->
                                    haptics.cardTap()
                                    viewModel.useStandardProject(player.id, proj)
                                },
                            )

                            MarsDeckTab.MILESTONES -> MilestonesAwardsTabBody(
                                state = state,
                                player = player,
                                isMyTurn = isMyTurn,
                                hasActionsLeft = hasActionsLeft,
                                strings = strings,
                                onClaimMilestone = { ms ->
                                    haptics.milestoneConfirm()
                                    viewModel.claimMilestone(player.id, ms)
                                },
                                onFundAward = { aw ->
                                    haptics.milestoneConfirm()
                                    viewModel.fundAward(player.id, aw)
                                },
                                onUndoMilestoneOrAward = { ms, aw ->
                                    haptics.cardTap()
                                    viewModel.undoMilestoneOrAward(player.id, ms, aw)
                                },
                            )
                        }
                    }
                    }

                    // 4. Bottom Action Pips + Turn Control Footer (suppressed on own Prelude turn since cards fill the deck)
                    if (!(state.phase == MarsPhase.MARS_PRELUDE && isMyTurn)) {
                        MarsTurnControlFooter(
                            state = state,
                            player = player,
                            isMyTurn = isMyTurn,
                            strings = strings,
                            onEndTurn = {
                                haptics.cardTap()
                                viewModel.endTurn(player.id)
                            },
                            onPassGen = {
                                haptics.cardTap()
                                viewModel.passGeneration(player.id)
                            },
                            onFinishGreenery = {
                                haptics.cardTap()
                                viewModel.finishFinalGreenery(player.id)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarsConsoleHeaderBar(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    selectedTab: MarsDeckTab,
    consoleDetent: MarsConsoleDetent,
    isWide: Boolean,
    isFullScreen: Boolean,
    isPeek: Boolean,
    isDark: Boolean,
    strings: MarsStringBundle,
    onSelectTab: (MarsDeckTab) -> Unit,
    onChangeDetent: (MarsConsoleDetent) -> Unit,
) {
    val haptics = rememberBoardHaptics()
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
                        val next = consoleDetent.nextOnDragUp()
                        if (next != consoleDetent) {
                            haptics.cardTap()
                            onChangeDetent(next)
                        }
                    } else if (dragAccumulatedPx > threshold) {
                        val next = consoleDetent.nextOnDragDown()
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(dragModifier)
            .padding(horizontal = 10.dp)
            .padding(bottom = if (isPeek) 6.dp else 5.dp)
            .testTag("mars_deck_header_bar"),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        // Tactile Drag Grabber Strip in Portrait (tap cycles Peek -> Split -> Expanded -> Split)
        if (!isWide) {
            val grabberDesc = when (consoleDetent) {
                MarsConsoleDetent.PEEK -> strings.consoleExpandDrawerDesc
                MarsConsoleDetent.SPLIT -> strings.consoleFullScreenLabel
                MarsConsoleDetent.EXPANDED -> strings.consoleSplitViewLabel
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        haptics.cardTap()
                        onChangeDetent(consoleDetent.nextOnHandleTap())
                    }
                    .padding(top = 6.dp, bottom = 2.dp)
                    .semantics { contentDescription = grabberDesc }
                    .testTag("mars_console_drag_handle"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(
                            if (isFullScreen || isDark) BurnishedGoldBright.copy(alpha = 0.72f)
                            else BurnishedGold.copy(alpha = 0.65f),
                        ),
                )
            }
        } else {
            Spacer(Modifier.height(4.dp))
        }

        // Compact Status + Chinatown-Style Peek & Full-Screen Detent Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Compact Turn/Treasury Readout (keeps action & M€ context visible even in PEEK)
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (state.isSolo) {
                    Text(
                        text = if (strings.isPersian) "تک‌نفره" else "SOLO",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.uiAccentGold,
                        maxLines = 1,
                    )
                } else {
                    val remaining = (2 - player.actionsTakenThisTurn).coerceIn(0, 2)
                    repeat(2) { idx ->
                        val active = idx < remaining && isMyTurn
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (active) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                    Text(
                        text = if (strings.isPersian) "$remaining اقدام" else "$remaining Left",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (remaining > 0 && isMyTurn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant),
                )

                MarsOfficialResourceCube(type = MarsResourceType.MC, size = 15.dp)
                Text(
                    text = "${player.resources.mc} M€",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsTokens.uiAccentGold,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            // Portrait Map-Focus (Peek) / Restore Split button
            if (!isWide && consoleDetent != MarsConsoleDetent.EXPANDED) {
                val peekDesc = if (isPeek) strings.consoleShowToolsLabel else strings.consoleFocusMapLabel
                Surface(
                    onClick = {
                        haptics.cardTap()
                        onChangeDetent(consoleDetent.nextOnPeekToggle())
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = if (isPeek) BurnishedGoldBright else MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .size(48.dp)
                        .semantics { contentDescription = peekDesc }
                        .testTag("mars_console_peek_toggle"),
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
            val toggleDesc = if (isFullScreen) strings.consoleSplitViewLabel else strings.consoleFullScreenLabel
            val toggleBg by animateColorAsState(
                targetValue = if (isFullScreen) BurnishedGoldBright else MahoganyInk,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "marsToggleBg",
            )
            val toggleIconTint by animateColorAsState(
                targetValue = if (isFullScreen) MahoganyInk else BurnishedGoldBright,
                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                label = "marsToggleIconTint",
            )
            Surface(
                onClick = {
                    haptics.cardTap()
                    onChangeDetent(consoleDetent.nextOnFullscreenToggle())
                },
                shape = RoundedCornerShape(9.dp),
                color = toggleBg,
                border = BorderStroke(1.dp, BurnishedGold),
                modifier = Modifier
                    .height(48.dp)
                    .widthIn(min = 48.dp)
                    .semantics { contentDescription = toggleDesc }
                    .testTag("mars_console_fullscreen_toggle"),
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

        // Clean Segmented Console Tabs (hidden during Prelude play phase so launch deck gets full height)
        if (state.phase != MarsPhase.MARS_PRELUDE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val tabs = listOf(
                    MarsDeckTab.HAND to "${strings.tabHand} (${player.handCardIds.size})",
                    MarsDeckTab.TABLEAU to "${strings.tabTableau} (${player.playedCardIds.size + player.playedEventIds.size})",
                    MarsDeckTab.PROJECTS to strings.tabProjects,
                    MarsDeckTab.MILESTONES to strings.tabMilestones,
                )
                tabs.forEach { (tab, label) ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = {
                            haptics.cardTap()
                            onSelectTab(tab)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            width = if (selected) 1.4.dp else 1.dp,
                            color = if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("mars_tab_${tab.name.lowercase()}"),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 4.dp)) {
                            Text(
                                text = label,
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) OnLacquerRed else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HandTabBody(
    state: MarsMatchState,
    uiState: MarsUiState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    isFullScreen: Boolean,
    strings: MarsStringBundle,
    onTapCard: (String) -> Unit,
) {
    if (player.handCardIds.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (strings.isPersian) "کارتی در دست ندارید — از تب «پروژه‌ها» یا تبدیل گیاه/گرما استفاده کنید" else "No cards in hand — use Projects tab or convert Plants / Heat",
                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        return
    }

    if (isFullScreen) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 4.dp),
            modifier = Modifier
                .fillMaxSize()
                .testTag("mars_hand_grid"),
        ) {
            gridItems(player.handCardIds, key = { it }) { cid ->
                val spec = MarsCardCatalog.get(cid) ?: return@gridItems
                val playability = MarsRulesEngine.evaluateCardPlayability(state, player, spec)
                MarsProjectCardTile(
                    card = spec,
                    effectiveCost = playability.effectiveCost,
                    canPlay = isMyTurn && state.phase == MarsPhase.MARS_ACTION && playability.canPlay,
                    reasonLabel = if (strings.isPersian) playability.reasonFa else playability.reasonEn,
                    isSelected = uiState.paymentDialogCardId == cid,
                    isPersian = strings.isPersian,
                    requirementMet = playability.canPlay || playability.reasonEn.contains("M€", ignoreCase = true),
                    fillWidth = true,
                    onClick = { onTapCard(cid) },
                )
            }
        }
    } else {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxSize(),
        ) {
            items(player.handCardIds, key = { it }) { cid ->
                val spec = MarsCardCatalog.get(cid) ?: return@items
                val playability = MarsRulesEngine.evaluateCardPlayability(state, player, spec)
                MarsProjectCardTile(
                    card = spec,
                    effectiveCost = playability.effectiveCost,
                    canPlay = isMyTurn && state.phase == MarsPhase.MARS_ACTION && playability.canPlay,
                    reasonLabel = if (strings.isPersian) playability.reasonFa else playability.reasonEn,
                    isSelected = uiState.paymentDialogCardId == cid,
                    isPersian = strings.isPersian,
                    requirementMet = playability.canPlay || playability.reasonEn.contains("M€", ignoreCase = true),
                    fillWidth = false,
                    onClick = { onTapCard(cid) },
                )
            }
        }
    }
}

@Composable
private fun TableauActionsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onActivate: (String) -> Unit,
) {
    val actionCardIds = buildList {
        if (player.corporationId == MarsCorpCatalog.UNMI) add(MarsCorpCatalog.UNMI)
        if (player.corporationId == MarsCorpCatalog.ROBINSON_INDUSTRIES) add(MarsCorpCatalog.ROBINSON_INDUSTRIES)
        if (player.corporationId == MarsCorpCatalog.FACTORUM) add(MarsCorpCatalog.FACTORUM)
        if (player.corporationId == MarsCorpCatalog.VIRON) add(MarsCorpCatalog.VIRON)
        addAll(player.playedCardIds.filter { MarsCardCatalog.get(it)?.action != null })
    }
    val corp = MarsCorpCatalog.get(player.corporationId)
    val corpAccent = Color(corp.accentHex)
    val snapshot = remember(state, player) {
        MarsTableauIntelHelper.buildPlayerSnapshot(state, player)
    }
    var selectedTag by remember(player.id) { mutableStateOf<MarsTag?>(null) }
    var selectedCategoryFilter by remember(player.id) { mutableStateOf<MarsCardCategory?>(null) }
    var inspectingItem by remember { mutableStateOf<MarsPlayedCardHistoryItem?>(null) }

    val filteredPlayedCards = remember(snapshot, selectedTag, selectedCategoryFilter) {
        snapshot.playedCardsHistory.filter { item ->
            val tagOk = selectedTag == null || if (selectedTag == MarsTag.EVENT) {
                item.isEvent
            } else {
                !item.isEvent && selectedTag in item.spec.tags
            }
            val catOk = selectedCategoryFilter == null || item.spec.category == selectedCategoryFilter
            tagOk && catOk
        }
    }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_self_tableau_list"),
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = corpAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.2.dp, corpAccent.copy(alpha = 0.75f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_self_corp_card"),
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(corpAccent.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.Business, contentDescription = null, tint = corpAccent, modifier = Modifier.size(18.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val corpStored = player.cardResources[corp.id] ?: 0
                            Text(
                                text = if (corpStored > 0) "${corp.name(strings.isPersian)} (● $corpStored)" else corp.name(strings.isPersian),
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (corp.tags.isNotEmpty()) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    corp.tags.forEach { corpTag ->
                                        MarsOfficialTagMedallion(tag = corpTag, size = 16.dp)
                                    }
                                }
                            }
                        }
                        Text(
                            text = corp.ability(strings.isPersian),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            MarsPlayerTagCounterSection(
                snapshot = snapshot,
                strings = strings,
                selectedTag = selectedTag,
                onSelectTag = { selectedTag = it },
                tagPrefix = "mars_self_tableau",
            )
        }

        item {
            Text(
                text = strings.activeActionsSectionTitle,
                fontFamily = MarsTokens.displayFont(strings.isPersian),
                fontSize = 11.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(top = 2.dp, start = 2.dp, end = 2.dp),
            )
        }

        if (actionCardIds.isEmpty()) {
            item {
                Text(
                    text = if (strings.isPersian) "کارت آبی فعالی هنوز بازی نشده است." else "No blue active action cards played yet.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }

        items(items = actionCardIds, key = { "action_$it" }) { cid ->
            val ready = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                MarsRulesEngine.canActivateCardAction(state, player, cid)
            val used = cid in player.usedActionCardIds
            val title = when (cid) {
                MarsCorpCatalog.UNMI -> if (strings.isPersian) "ابتکار مریخ سازمان ملل (UNMI)" else "UN Mars Initiative"
                MarsCorpCatalog.ROBINSON_INDUSTRIES -> if (strings.isPersian) "صنایع رابینسون" else "Robinson Industries"
                MarsCorpCatalog.FACTORUM -> if (strings.isPersian) "فکتوروم" else "Factorum"
                MarsCorpCatalog.VIRON -> if (strings.isPersian) "ویرون" else "Viron"
                else -> MarsCardCatalog.get(cid)?.name(strings.isPersian) ?: cid
            }
            val desc = when (cid) {
                MarsCorpCatalog.UNMI -> if (strings.isPersian) "پرداخت ۳ M€ ← +۱ TR (اگر در این نسل TR بالا رفته)" else "Pay 3 M€ → +1 TR (if TR rose this gen)"
                MarsCorpCatalog.ROBINSON_INDUSTRIES -> if (strings.isPersian) "پرداخت ۴ M€ ← +۱ کمترین خط تولید" else "Pay 4 M€ → +1 lowest production track"
                MarsCorpCatalog.FACTORUM -> if (strings.isPersian) "اگر بدون انرژی: +۱ تولید انرژی · یا ۳ M€ ← کارت ساختمان" else "If 0 Energy: +1 Energy prod · OR pay 3 M€ → Building card"
                MarsCorpCatalog.VIRON -> if (strings.isPersian) "تکرار یک اقدام کارت آبی استفاده‌شده در این نسل" else "Repeat a used blue card action from this generation"
                else -> {
                    val sp = MarsCardCatalog.get(cid)
                    if (strings.isPersian) sp?.action?.labelFa.orEmpty() else sp?.action?.labelEn.orEmpty()
                }
            }
            val stored = player.cardResources[cid] ?: 0

            Surface(
                onClick = { if (ready) onActivate(cid) },
                shape = RoundedCornerShape(12.dp),
                color = if (ready) MarsTokens.CardActiveBlue.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.2.dp, if (ready) MarsTokens.CardActiveBlue else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = if (stored > 0) "$title (● $stored)" else title,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (used) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = desc,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            used -> MaterialTheme.colorScheme.surface
                            ready -> ImperialJade
                            else -> MaterialTheme.colorScheme.surface
                        },
                    ) {
                        Text(
                            text = when {
                                used -> if (strings.isPersian) "انجام شد" else "USED"
                                ready -> if (strings.isPersian) "اجرا" else "USE"
                                else -> if (strings.isPersian) "قفل" else "LOCKED"
                            },
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                used -> MaterialTheme.colorScheme.onSurfaceVariant
                                ready -> OnImperialJade
                                else -> MarsTokens.TempCoral
                            },
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        item {
            HorizontalDivider(color = MarsTokens.uiGoldBorder.copy(alpha = 0.45f), modifier = Modifier.padding(top = 4.dp))
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_self_played_cards_section"),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "${strings.playedCardsSectionTitle} (${filteredPlayedCards.size})",
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (selectedTag != null) {
                        Surface(
                            onClick = { selectedTag = null },
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                            modifier = Modifier.testTag("mars_self_clear_tag_filter"),
                        ) {
                            Text(
                                text = "${strings.tagLabel(selectedTag!!)} · ${strings.clearTagFilterLabel}",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarsTokens.uiAccentGold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                if (selectedTag != null && snapshot.corporationProvidesTag(selectedTag!!)) {
                    Text(
                        text = "${strings.corpTagSourceNote}: ${corp.name(strings.isPersian)}",
                        fontFamily = MarsTokens.bodyFont(strings.isPersian),
                        fontSize = 10.sp,
                        color = MarsTokens.uiAccentGold,
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SelfTableauFilterChip(
                        label = "${strings.filterAllCards} (${snapshot.totalPlayedCards})",
                        selected = selectedCategoryFilter == null,
                        accent = MarsTokens.uiAccentGold,
                        testTagName = "mars_self_filter_all",
                        onClick = { selectedCategoryFilter = null },
                    )
                    SelfTableauFilterChip(
                        label = strings.filterActiveBlue,
                        selected = selectedCategoryFilter == MarsCardCategory.ACTIVE_BLUE,
                        accent = MarsTokens.categoryColor(MarsCardCategory.ACTIVE_BLUE),
                        testTagName = "mars_self_filter_blue",
                        onClick = {
                            selectedCategoryFilter =
                                if (selectedCategoryFilter == MarsCardCategory.ACTIVE_BLUE) null else MarsCardCategory.ACTIVE_BLUE
                        },
                    )
                    SelfTableauFilterChip(
                        label = strings.filterAutomatedGreen,
                        selected = selectedCategoryFilter == MarsCardCategory.AUTOMATED_GREEN,
                        accent = MarsTokens.categoryColor(MarsCardCategory.AUTOMATED_GREEN),
                        testTagName = "mars_self_filter_green",
                        onClick = {
                            selectedCategoryFilter =
                                if (selectedCategoryFilter == MarsCardCategory.AUTOMATED_GREEN) null else MarsCardCategory.AUTOMATED_GREEN
                        },
                    )
                    SelfTableauFilterChip(
                        label = "${strings.filterEventsRed} (${snapshot.eventCount})",
                        selected = selectedCategoryFilter == MarsCardCategory.EVENT_RED,
                        accent = MarsTokens.categoryColor(MarsCardCategory.EVENT_RED),
                        testTagName = "mars_self_filter_events",
                        onClick = {
                            selectedCategoryFilter =
                                if (selectedCategoryFilter == MarsCardCategory.EVENT_RED) null else MarsCardCategory.EVENT_RED
                        },
                    )
                    val preludePlayedCount = snapshot.playedCardsHistory.count { it.spec.category == MarsCardCategory.PRELUDE_PINK }
                    if (preludePlayedCount > 0) {
                        SelfTableauFilterChip(
                            label = "${strings.filterPreludePink} ($preludePlayedCount)",
                            selected = selectedCategoryFilter == MarsCardCategory.PRELUDE_PINK,
                            accent = MarsTokens.CardPreludePink,
                            testTagName = "mars_self_filter_prelude",
                            onClick = {
                                selectedCategoryFilter =
                                    if (selectedCategoryFilter == MarsCardCategory.PRELUDE_PINK) null else MarsCardCategory.PRELUDE_PINK
                            },
                        )
                    }
                }
            }
        }

        if (filteredPlayedCards.isEmpty()) {
            item {
                Text(
                    text = strings.noPlayedCardsYet,
                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                )
            }
        } else {
            items(
                items = filteredPlayedCards.reversed(),
                key = { "played_${it.sequenceOrder}_${it.cardId}" },
            ) { item ->
                MarsPlayedCardHistoryRow(
                    item = item,
                    ownerId = player.id,
                    strings = strings,
                    onInspect = { inspectingItem = it },
                )
            }
        }
    }

    inspectingItem?.let { item ->
        MarsProjectCardInspectDialog(
            card = item.spec,
            strings = strings,
            onDismiss = { inspectingItem = null },
            generationPlayed = item.generationPlayed,
            ownerName = player.name,
            storedResources = item.storedResources,
        )
    }
}

@Composable
private fun SelfTableauFilterChip(
    label: String,
    selected: Boolean,
    accent: Color,
    testTagName: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accent.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 0.8.dp,
            color = if (selected) accent else MarsTokens.uiGoldBorder.copy(alpha = 0.6f),
        ),
        modifier = Modifier.testTag(testTagName),
    ) {
        Text(
            text = label,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun StandardProjectsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onUseProject: (MarsStandardProject) -> Unit,
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(MarsStandardProject.entries) { proj ->
            val cost = MarsRulesEngine.effectiveStandardProjectCost(player, proj)
            val affordable = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                state.pendingPrompt == null &&
                (if (proj == MarsStandardProject.SELL_PATENTS) player.handCardIds.isNotEmpty()
                else MarsRulesEngine.maxBuyingPower(player, false, false) >= cost)

            val (accent, effectDesc) = when (proj) {
                MarsStandardProject.SELL_PATENTS -> MarsTokens.ResMc to
                    (if (strings.isPersian) "کارت‌های اضافه را با +۱ M€ بفروشید" else "Discard cards from hand for +1 M€ each")
                MarsStandardProject.POWER_PLANT -> MarsTokens.ResEnergy to
                    (if (strings.isPersian) "+۱ تولید انرژی در هر نسل" else "+1 Energy production every Generation")
                MarsStandardProject.ASTEROID -> MarsTokens.TempCoral to
                    (if (strings.isPersian) "+۲°C دمای مریخ و +۱ TR" else "Raise Temperature +2°C and gain +1 TR")
                MarsStandardProject.AQUIFER -> MarsTokens.OceanCerulean to
                    (if (strings.isPersian) "ساخت ۱ اقیانوس و +۱ TR" else "Place 1 Ocean tile and gain +1 TR")
                MarsStandardProject.GREENERY -> MarsTokens.OxygenEmerald to
                    (if (strings.isPersian) "ساخت ۱ فضای سبز، +۱٪ اکسیژن و +۱ TR" else "Place Greenery, +1% O₂, and +1 TR")
                MarsStandardProject.CITY -> MarsTokens.ResTitanium to
                    (if (strings.isPersian) "ساخت ۱ شهر و +۱ تولید M€" else "Place 1 City tile and +1 M€ production")
            }

            Surface(
                onClick = { if (affordable) onUseProject(proj) },
                shape = RoundedCornerShape(12.dp),
                color = if (affordable) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.1.dp, if (affordable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_std_proj_${proj.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Authentic Board-Game Standard Project Iconography
                    Box(
                        modifier = Modifier.size(34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        when (proj) {
                            MarsStandardProject.SELL_PATENTS -> MarsOfficialResourceCube(type = MarsResourceType.MC, size = 26.dp)
                            MarsStandardProject.POWER_PLANT -> MarsBoardProductionBox {
                                MarsOfficialResourceCube(type = MarsResourceType.ENERGY, size = 18.dp)
                            }
                            MarsStandardProject.ASTEROID -> MarsThermometerIcon(size = 26.dp)
                            MarsStandardProject.AQUIFER -> MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 28.dp)
                            MarsStandardProject.GREENERY -> MarsMiniHexTileIcon(tileType = MarsTileType.GREENERY, size = 28.dp)
                            MarsStandardProject.CITY -> MarsMiniHexTileIcon(tileType = MarsTileType.CITY, size = 28.dp)
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.standardProjectTitle(proj),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (affordable) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = effectDesc,
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // Official Yellow M€ Cost Coin
                    if (proj == MarsStandardProject.SELL_PATENTS) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (affordable) BurnishedGold.copy(alpha = 0.20f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (affordable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Text(
                                text = "+1 M€",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = if (affordable) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    } else {
                        MarsOfficialResourceCube(
                            type = MarsResourceType.MC,
                            size = 28.dp,
                            mcNumberOverride = cost,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestonesAwardsTabBody(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    hasActionsLeft: Boolean,
    strings: MarsStringBundle,
    onClaimMilestone: (MarsMilestone) -> Unit,
    onFundAward: (MarsAward) -> Unit,
    onUndoMilestoneOrAward: (MarsMilestone?, MarsAward?) -> Unit,
) {
    if (state.isSolo) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = if (strings.isPersian) {
                    "در حالت تک‌نفره ${state.maxSoloGenerations} نسل، هدف شما تکمیل ۳ شاخص جهانی پیش از پایان نسل ${state.maxSoloGenerations} است."
                } else {
                    "Solo ${state.maxSoloGenerations}-Gen Mode focuses purely on maxing Temp, Oxygen, and Oceans before Gen ${state.maxSoloGenerations}."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
            )
        }
        return
    }

    val myPendingUndos = if (isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null) {
        state.pendingTurnAwardUndos.filter { it.playerId == player.id }
    } else {
        emptyList()
    }
    val undoableMilestones = myPendingUndos.mapNotNull { it.milestone }.toSet()
    val undoableAwards = myPendingUndos.mapNotNull { it.award }.toSet()

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(7.dp),
        modifier = Modifier
            .fillMaxSize()
            .testTag("mars_awards_list"),
    ) {
        if (myPendingUndos.isNotEmpty()) {
            item(key = "awards_undo_bar") {
                val latestPay = myPendingUndos.last().payment
                val latestRefundMc = latestPay.mc + latestPay.heat
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BurnishedGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.2.dp, BurnishedGold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mars_awards_undo_bar"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = strings.undoAwardBannerTitle(myPendingUndos.size),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            if (!hasActionsLeft) {
                                Text(
                                    text = strings.actionsExhaustedHint,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MarsTokens.uiAccentGold,
                                )
                            }
                        }
                        Surface(
                            onClick = { onUndoMilestoneOrAward(null, null) },
                            shape = RoundedCornerShape(9.dp),
                            color = MarsTokens.TrackCopperMid,
                            border = BorderStroke(1.dp, MarsTokens.TrackCopperSheen),
                            modifier = Modifier.testTag("mars_awards_undo_last_btn"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Undo,
                                    contentDescription = strings.undoAwardBtn,
                                    tint = MarsTokens.ParchmentEdgeHighlight,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${strings.undoAwardBtn} (+$latestRefundMc M€)",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.ParchmentEdgeHighlight,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (strings.isPersian) {
                    "دستاوردها · ${state.claimedMilestones.size}/۳ ثبت‌شده (۸ M€ ← ۵ VP)"
                } else {
                    "MILESTONES · ${state.claimedMilestones.size}/3 CLAIMED (8 M€ → 5 VP)"
                },
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
            )
        }
        items(MarsMilestone.entries) { ms ->
            val ownerId = state.claimedMilestones[ms]
            val ownerName = ownerId?.let { state.playerById(it)?.name }
            val (cur, req) = MarsRulesEngine.milestoneProgress(state, player, ms)
            val claimable = isMyTurn && hasActionsLeft && state.phase == MarsPhase.MARS_ACTION &&
                state.pendingPrompt == null &&
                MarsRulesEngine.canClaimMilestone(state, player, ms)
            val canUndoThis = ms in undoableMilestones

            Surface(
                onClick = { if (claimable) onClaimMilestone(ms) },
                shape = RoundedCornerShape(12.dp),
                color = when {
                    ownerName != null -> BurnishedGold.copy(alpha = 0.16f)
                    claimable -> ImperialJade.copy(alpha = 0.16f)
                    else -> MaterialTheme.colorScheme.surfaceVariant
                },
                border = BorderStroke(
                    1.dp,
                    when {
                        ownerName != null -> BurnishedGold
                        claimable -> MarsTokens.uiJadeAccent
                        else -> MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_milestone_${ms.name.lowercase()}"),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.milestoneTitle(ms),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = ownerName?.let { "★ $it" } ?: if (claimable) {
                                if (strings.isPersian) "ثبت ۸ M€" else "CLAIM 8 M€"
                            } else "$cur / $req",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = when {
                                ownerName != null -> MarsTokens.uiAccentGold
                                claimable -> MarsTokens.uiJadeAccent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (canUndoThis) {
                            AwardsInlineUndoChip(
                                label = strings.undoAwardBtn,
                                tag = "mars_undo_milestone_${ms.name.lowercase()}",
                                onClick = { onUndoMilestoneOrAward(ms, null) },
                            )
                        }
                    }
                    if (ownerName == null) {
                        LinearProgressIndicator(
                            progress = { (cur.toFloat() / req.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f) },
                            color = if (claimable) MarsTokens.uiJadeAccent else BurnishedGold,
                            trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp)),
                        )
                    }
                }
            }
        }

        item {
            val nextCost = MarsRulesEngine.nextAwardCost(state)
            Text(
                text = if (strings.isPersian) {
                    "جوایز · ${state.fundedAwards.size}/۳ تامین‌شده (بعدی: ${nextCost?.let { "$it M€" } ?: "تکمیل"})"
                } else {
                    "AWARDS · ${state.fundedAwards.size}/3 FUNDED (NEXT: ${nextCost?.let { "$it M€" } ?: "MAX"})"
                },
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MarsTokens.uiAccentGold,
                modifier = Modifier.padding(top = 6.dp),
            )
        }
        items(MarsAward.entries) { aw ->
            val funded = aw in state.fundedAwards
            val fundable = isMyTurn && hasActionsLeft && state.phase == MarsPhase.MARS_ACTION &&
                state.pendingPrompt == null &&
                MarsRulesEngine.canFundAward(state, player, aw)
            val canUndoThis = aw in undoableAwards
            val myVal = MarsRulesEngine.awardScoreForPlayer(state, player, aw)
            val nextCost = MarsRulesEngine.nextAwardCost(state)

            Surface(
                onClick = { if (fundable) onFundAward(aw) },
                shape = RoundedCornerShape(12.dp),
                color = if (funded) BurnishedGold.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, if (funded || fundable) BurnishedGold else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mars_award_${aw.name.lowercase()}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = if (funded) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = strings.awardTitle(aw),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        text = when {
                            funded -> if (strings.isPersian) "تامین‌شده ($myVal)" else "FUNDED · You: $myVal"
                            fundable && nextCost != null -> if (strings.isPersian) "تامین $nextCost M€ ($myVal)" else "FUND $nextCost M€ ($myVal)"
                            else -> if (strings.isPersian) "امتیاز شما: $myVal" else "You: $myVal"
                        },
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (funded || fundable) MarsTokens.uiAccentGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (canUndoThis) {
                        AwardsInlineUndoChip(
                            label = strings.undoAwardBtn,
                            tag = "mars_undo_award_${aw.name.lowercase()}",
                            onClick = { onUndoMilestoneOrAward(null, aw) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AwardsInlineUndoChip(
    label: String,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = MarsTokens.TrackCopperDark,
        border = BorderStroke(1.dp, MarsTokens.TrackCopperLight),
        modifier = Modifier.testTag(tag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = label,
                tint = MarsTokens.ParchmentEdgeHighlight,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = label,
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MarsTokens.ParchmentEdgeHighlight,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@Composable
private fun MarsTurnControlFooter(
    state: MarsMatchState,
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onEndTurn: () -> Unit,
    onPassGen: () -> Unit,
    onFinishGreenery: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (state.phase == MarsPhase.MARS_PRELUDE) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MarsTokens.CardPreludePink.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, MarsTokens.CardPreludePink.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = if (isMyTurn) {
                        if (strings.isPersian) {
                            "${strings.preludePhaseBanner} (${player.pendingPreludeIds.size})"
                        } else {
                            "${strings.preludePhaseBanner} (${player.pendingPreludeIds.size} left)"
                        }
                    } else {
                        if (strings.isPersian) {
                            "در انتظار اجرای پیش‌درآمدهای ${state.activePlayer?.name.orEmpty()}"
                        } else {
                            "Waiting for ${state.activePlayer?.name.orEmpty()} to play Preludes"
                        }
                    },
                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarsTokens.CardPreludePink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                )
            }
            return
        }

        if (state.phase == MarsPhase.MARS_FINAL_GREENERY && isMyTurn) {
            BeveledLacquerCtaButton(
                onClick = onFinishGreenery,
                accentStart = ImperialJadeLight,
                accentEnd = ImperialJade,
                bevelBottomColor = MarsPalette.Teal_FF0E3D2E,
                cornerRadius = 12.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(strings.finishGreeneryLabel, color = OnImperialJade, fontWeight = FontWeight.ExtraBold)
            }
            return
        }

        // Visual Action Pips (clear dots instead of cryptic "ACT 0/2")
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (state.isSolo) {
                    Text(
                        text = if (strings.isPersian) "تک‌نفره" else "SOLO",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarsTokens.uiAccentGold,
                    )
                } else {
                    val remaining = (2 - player.actionsTakenThisTurn).coerceIn(0, 2)
                    repeat(2) { idx ->
                        val active = idx < remaining && isMyTurn
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (active) MarsTokens.uiJadeAccent else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                    Text(
                        text = if (strings.isPersian) "${remaining} اقدام" else "${remaining} Left",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (remaining > 0 && isMyTurn) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (!state.isSolo) {
            val actionsExhausted = isMyTurn && state.phase == MarsPhase.MARS_ACTION &&
                state.pendingPrompt == null && player.actionsTakenThisTurn >= 2
            OutlinedButton(
                onClick = onEndTurn,
                enabled = isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null && player.actionsTakenThisTurn >= 1,
                border = BorderStroke(if (actionsExhausted) 1.6.dp else 1.2.dp, if (actionsExhausted) ImperialJade else BurnishedGold),
                colors = if (actionsExhausted) {
                    ButtonDefaults.outlinedButtonColors(
                        containerColor = ImperialJade.copy(alpha = 0.22f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                    )
                } else {
                    ButtonDefaults.outlinedButtonColors()
                },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .testTag("mars_end_turn_btn"),
            ) {
                Text(strings.endTurnLabel, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            }
        }

        val canPass = isMyTurn && state.phase == MarsPhase.MARS_ACTION && state.pendingPrompt == null
        BeveledLacquerCtaButton(
            onClick = onPassGen,
            enabled = canPass,
            shimmer = canPass,
            cornerRadius = 12.dp,
            contentPaddingHorizontal = 12.dp,
            contentPaddingVertical = 10.dp,
            modifier = Modifier
                .weight(1.05f)
                .testTag("mars_pass_gen_btn"),
        ) {
            Icon(Icons.Default.SkipNext, contentDescription = null, tint = OnLacquerRed, modifier = Modifier.size(16.dp).mirrorForRtl())
            Text(strings.passGenLabel, fontSize = 12.sp, color = OnLacquerRed, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun PreludePhaseLaunchDeck(
    player: MarsPlayerState,
    isMyTurn: Boolean,
    strings: MarsStringBundle,
    onPlayPrelude: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pending = player.pendingPreludeIds.mapNotNull { MarsCardCatalog.get(it) }
    Column(
        modifier = modifier.testTag("mars_prelude_play_panel"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = if (pending.isNotEmpty()) {
                if (strings.isPersian) "${strings.preludePhaseBanner} (${pending.size})"
                else "${strings.preludePhaseBanner} (${pending.size} left)"
            } else {
                strings.preludePhaseBanner
            },
            fontFamily = MarsTokens.displayFont(strings.isPersian),
            fontSize = 13.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MarsTokens.CardPreludePink,
        )
        if (pending.isEmpty()) {
            Text(
                text = if (strings.isPersian) "همه پیش‌درآمدهای شما بازی شدند." else "All your Prelude cards have been played.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("mars_prelude_play_list"),
            ) {
                items(pending, key = { it.id }) { card ->
                    val canAfford = card.cost == 0 || MarsRulesEngine.maxBuyingPower(player, false, false) >= card.cost
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.3.dp, MarsTokens.CardPreludePink),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MarsOfficialCostBadge(cost = card.cost, size = 26.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = card.name(strings.isPersian),
                                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${MarsTokens.cardNumberTag(card)} · ${MarsTokens.categoryLabel(card.category, strings.isPersian)}",
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MarsTokens.CardPreludePink,
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    card.tags.forEach { tag ->
                                        MarsOfficialTagMedallion(tag = tag, size = 20.dp)
                                    }
                                }
                            }
                            Text(
                                text = card.summary(strings.isPersian),
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            BeveledLacquerCtaButton(
                                onClick = { onPlayPrelude(card.id) },
                                enabled = isMyTurn,
                                shimmer = isMyTurn,
                                accentStart = if (canAfford) MarsTokens.CardPreludePink else BurnishedGold,
                                accentEnd = if (canAfford) MarsPalette.Rose_FF8C205E else MarsPalette.Amber_FF8F6214,
                                bevelBottomColor = MarsPalette.Rose_FF3E0E2A,
                                cornerRadius = 10.dp,
                                contentPaddingVertical = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("mars_play_prelude_${card.id}"),
                            ) {
                                Text(
                                    text = if (canAfford) {
                                        if (card.cost > 0) "${strings.playPreludeBtn} (${card.cost} M€)" else strings.playPreludeBtn
                                    } else {
                                        strings.discardPreludeFor15McBtn
                                    },
                                    color = IvoryCardSurface,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
