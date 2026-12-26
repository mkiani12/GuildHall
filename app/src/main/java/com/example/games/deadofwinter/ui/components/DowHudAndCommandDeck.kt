package com.example.games.deadofwinter.ui.components

import com.example.core.ui.mirrorForRtl

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.graphicsLayer
import com.example.core.ui.GuildChangePopBox
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildTopHudMenuButton
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.isAbilitySpent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

enum class DowDeckTab { SURVIVORS, HAND, OBJECTIVES, TABLE }

/**
 * Unified GuildHall Light/Dark top HUD bar displaying Colony telemetry, live Colony Morale Meter
 * (with survivor health status and active crisis resolution delta), active turn badge,
 * optional Online Room Chat button, and standardized [GuildTopHudMenuButton].
 */
@Composable
fun DowTopTelemetryHud(
    state: DowGameState,
    strings: DowStrings,
    soundEnabled: Boolean,
    showChatButton: Boolean,
    unreadChatCount: Int,
    onBackPressed: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenArchive: () -> Unit,
    onOpenMatchMenu: () -> Unit = onOpenArchive,
    onTapCrisis: () -> Unit = {},
    onOpenCrisisLog: () -> Unit = {},
) {
    val ledgerCount = state.crisisHistory.size + state.moraleHistory.size
    val activePlayer = state.activePlayer()
    val foodNeeded = DowEngine.requiredFood(state)
    val phaseLabel = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> activePlayer?.name ?: strings.turn
        DowPhase.COLONY_PHASE -> strings.colonyPhase
        DowPhase.GAME_OVER -> strings.gameOver
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconButton(
                    onClick = onBackPressed,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("dow_hud_back_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.back,
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    AnimatedContent(
                        targetState = "${strings.roundsLeft(state.round, state.maxRounds)} · $phaseLabel",
                        transitionSpec = {
                            (slideInVertically(tween(180)) { it / 3 } + fadeIn(tween(160)) togetherWith
                                slideOutVertically(tween(130)) { -it / 3 } + fadeOut(tween(110)))
                                .using(SizeTransform(clip = false))
                        },
                        label = "dow_phase_subtitle",
                    ) { subtitle ->
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                // Compact Food & Waste Pills right on the header row for zero vertical bloat.
                // Both are tappable status chips with a parchment explanation popover.
                val wasteDanger = state.colony.waste.size >= 8
                val wastePulse = rememberInfiniteTransition(label = "dow_waste_danger_pulse")
                val wasteScale by wastePulse.animateFloat(
                    initialValue = 1f,
                    targetValue = if (wasteDanger) 1.07f else 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(560, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse,
                    ),
                    label = "dow_waste_scale",
                )
                DowTrayStatusHint(
                    titleEn = "Colony food",
                    titleFa = "غذای کلنی",
                    bodyEn = "During the colony phase the colony eats 1 food for every 2 survivors at the colony (rounded up). You have ${strings.digit(state.colony.food)} food and need ${strings.digit(foodNeeded)} this round. Shortfalls add a starvation token and cost morale.",
                    bodyFa = "در مرحله کلنی، کلنی برای هر ۲ بازمانده حاضر ۱ غذا می‌خورد (گرد شده به بالا). اکنون ${strings.digit(state.colony.food)} غذا دارید و این دور ${strings.digit(foodNeeded)} غذا لازم است. کمبود، نشانه گرسنگی می‌سازد و روحیه را پایین می‌آورد.",
                    strings = strings,
                    testTag = "dow_status_hint_food",
                ) {
                    GuildChangePopBox(triggerKey = state.colony.food, peakScale = 1.15f) {
                        DowTokenPill(
                            icon = Icons.Default.Restaurant,
                            labelText = strings.food,
                            valueText = strings.digit(state.colony.food),
                            tint = DeadOfWinterPalette.SymbolFood,
                            contentDescription = strings.food,
                        )
                    }
                }
                DowTrayStatusHint(
                    titleEn = "Waste pile",
                    titleFa = "توده زباله",
                    bodyEn = "Every full 10 waste cards cost 1 morale when the colony phase resolves. You have ${strings.digit(state.colony.waste.size)} of 10; 8 or more is the danger zone.",
                    bodyFa = "هر ۱۰ کارت زباله هنگام مرحله کلنی ۱ روحیه کم می‌کند. اکنون ${strings.digit(state.colony.waste.size)} از ۱۰ کارت دارید؛ ۸ کارت یا بیشتر منطقه خطر است.",
                    strings = strings,
                    testTag = "dow_status_hint_waste",
                ) {
                    GuildChangePopBox(
                        triggerKey = state.colony.waste.size,
                        peakScale = 1.15f,
                        modifier = Modifier.graphicsLayer {
                            scaleX = wasteScale
                            scaleY = wasteScale
                        },
                    ) {
                        DowTokenPill(
                            icon = Icons.Default.DeleteOutline,
                            labelText = strings.waste,
                            valueText = "${strings.digit(state.colony.waste.size)}/10",
                            tint = if (wasteDanger) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss,
                            contentDescription = strings.waste,
                        )
                    }
                }

                if (showChatButton) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("dow_hud_chat_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.ChatBubbleOutline,
                            contentDescription = if (com.example.core.i18n.LocalAppStrings.current.isPersian) "گفت‌وگو" else "Chat",
                            tint = if (unreadChatCount > 0) BurnishedGold else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                // Dedicated Crisis & Morale Resolution Log button
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    modifier = Modifier.size(48.dp),
                ) {
                    IconButton(
                        onClick = onOpenCrisisLog,
                        modifier = Modifier.testTag("dow_hud_crisis_log_btn"),
                    ) {
                        BadgedBox(
                            badge = {
                                if (ledgerCount > 0) {
                                    Badge(
                                        containerColor = DeadOfWinterPalette.CrisisHeaderCrimson,
                                        contentColor = IvoryCardSurface,
                                    ) {
                                        Text(strings.digit(ledgerCount.coerceAtMost(99)))
                                    }
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = strings.t("Crisis Resolution Log", "دفترچه بحران و روحیه"),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }
                }

                GuildTopHudMenuButton(
                    onClick = onOpenMatchMenu,
                    badgeCount = if (showChatButton) unreadChatCount else 0,
                    testTag = "guild_match_menu_btn",
                )
            }

            // Visual Live Colony Morale Meter (Animated Fill + Pulse Glow + Floating Delta + Log Tap)
            DowTopMoraleMeter(
                state = state,
                strings = strings,
                onTapCrisis = onTapCrisis,
                onTapMoraleLog = onOpenCrisisLog,
                modifier = Modifier.padding(horizontal = 2.dp),
            )
        }
    }
}

/**
 * Three resting heights for the compact command deck: a thin header bar, half page, full page.
 * A free drag moves the deck continuously between them; the chevron steps through the same rests.
 */
enum class DowTrayRest { COLLAPSED, HALF, FULL }

/**
 * 220ms strong ease-out settle for the deck. The deck is translated on the compositor, so this
 * only ever animates a transform: no layout pass per frame and no overshoot past the screen edge.
 */
private val DowDeckSettleSpec = tween<Float>(
    durationMillis = 220,
    easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f),
)

private fun deckRestFraction(rest: DowTrayRest, collapsedFraction: Float): Float = when (rest) {
    DowTrayRest.COLLAPSED -> collapsedFraction
    // Keep half visually separate even when the header bar is unusually tall.
    DowTrayRest.HALF -> 0.5f.coerceAtLeast(collapsedFraction + 0.08f)
    DowTrayRest.FULL -> 1f
}

private fun nearestDeckRest(fraction: Float, collapsedFraction: Float): DowTrayRest {
    val rests = listOf(
        DowTrayRest.COLLAPSED to collapsedFraction,
        DowTrayRest.HALF to deckRestFraction(DowTrayRest.HALF, collapsedFraction),
        DowTrayRest.FULL to 1f,
    )
    return rests.minByOrNull { (_, value) -> abs(value - fraction) }?.first ?: DowTrayRest.HALF
}

/**
 * Tactile Survivor, Action Dice, Hand & Objectives Command Deck.
 * Renders cleanly at the bottom on Compact phones or as a side panel on Medium/Expanded tablets.
 *
 * On compact phones [swipeResizable] turns the panel into a free-resize bottom sheet. The whole
 * sheet is laid out at full height and translated down, so the height fraction can follow the
 * finger without measuring the board or the deck every frame. The host places the board behind it
 * in the same Box: the board never reflows, and the deck simply covers it as it rises.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowCommandDeckPanel(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    selectedSurvivorId: String?,
    selectedDieIndex: Int,
    selectedCardIds: List<String>,
    canHostKick: Boolean,
    strings: DowStrings,
    onSelectDie: (Int) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onToggleCard: (String) -> Unit,
    onAttackZombie: () -> Unit,
    onSearch: (Int) -> Unit,
    onBarricade: () -> Unit,
    onCleanWaste: () -> Unit,
    onUseAbility: (String) -> Unit,
    onPlayItem: (String, String?) -> Unit,
    /**
     * Optional direct fuel wiring: (fuelItemId, destinationId). When absent, the deck routes the
     * destination through [onPlayItem]'s second slot, which the view model translates into a MOVE.
     */
    onMoveWithFuel: ((String, String) -> Unit)? = null,
    onAddSelectedToCrisis: () -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onVoteToExile: (String) -> Unit,
    onKickPlayer: (String) -> Unit,
    onEndTurn: () -> Unit,
    onResolveColonyPhase: () -> Unit,
    modifier: Modifier = Modifier,
    /** Compact phone: the header drags the deck freely and the chevron cycles its three rests. */
    swipeResizable: Boolean = false,
    /** First resting height; the board passes COLLAPSED so the table stays visible on entry. */
    initialRest: DowTrayRest = DowTrayRest.HALF,
    externalTab: DowDeckTab? = null,
    onTabSelected: ((DowDeckTab) -> Unit)? = null,
    onOpenCrisisOverlay: () -> Unit = {},
    onOpenBetrayerPanel: () -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    var internalTab by remember { mutableStateOf(DowDeckTab.SURVIVORS) }
    var itemActionSheetId by remember { mutableStateOf<String?>(null) }
    // Read-only dossier for equipped gear: the card is no longer in hand, so this is how a
    // survivor's attached card stays inspectable after equipping.
    var equippedInfoItemId by remember { mutableStateOf<String?>(null) }

    // Visible-height fraction of the sheet's own (always full) height. 0 would be fully hidden,
    // so the collapsed rest is clamped to the measured thin-bar height; 0.5 is half, 1 is full.
    // This is the raw drag fraction: one finger pixel moves exactly one sheet pixel.
    val revealFraction = remember {
        Animatable(
            when (initialRest) {
                DowTrayRest.COLLAPSED -> 0.08f
                DowTrayRest.FULL -> 1f
                DowTrayRest.HALF -> 0.5f
            },
        )
    }
    var deckRest by remember { mutableStateOf(initialRest) }
    // Settled fraction feeds the list's bottom padding only at rest, never per drag frame.
    var settledFraction by remember { mutableStateOf(revealFraction.value) }
    var deckHeightPx by remember { mutableStateOf(0f) }
    var collapsedHeightPx by remember { mutableStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val deckTopPadding = if (swipeResizable) 5.dp else 7.dp

    // The collapsed rest is the top padding + grab-handle + header height, measured from the
    // sheet's top edge, so the thin bar shows the whole header and never clips its bottom row.
    val collapsedFraction = if (swipeResizable && deckHeightPx > 0f && collapsedHeightPx > 0f) {
        val topPaddingPx = with(density) { deckTopPadding.toPx() }
        ((collapsedHeightPx + topPaddingPx) / deckHeightPx).coerceIn(0.08f, 0.45f)
    } else {
        0f
    }

    fun settleTo(rest: DowTrayRest) {
        deckRest = rest
        settleJob?.cancel()
        settleJob = scope.launch {
            revealFraction.animateTo(
                targetValue = deckRestFraction(rest, collapsedFraction),
                animationSpec = DowDeckSettleSpec,
            )
            settledFraction = revealFraction.value
        }
    }

    // Re-clamp the rest if the available height changes (rotation, window resize, header growth).
    LaunchedEffect(swipeResizable, collapsedFraction) {
        if (!swipeResizable || isDragging) return@LaunchedEffect
        val target = deckRestFraction(deckRest, collapsedFraction)
        if (abs(revealFraction.value - target) > 0.001f) {
            revealFraction.animateTo(target, DowDeckSettleSpec)
        }
        settledFraction = revealFraction.value
    }

    val deckDragModifier = if (swipeResizable) {
        Modifier.pointerInput(deckHeightPx, collapsedFraction) {
            if (deckHeightPx <= 0f) return@pointerInput
            detectVerticalDragGestures(
                onDragStart = {
                    isDragging = true
                    settleJob?.cancel()
                },
                onDragEnd = {
                    isDragging = false
                    settleTo(nearestDeckRest(revealFraction.value, collapsedFraction))
                },
                onDragCancel = {
                    isDragging = false
                    settleTo(nearestDeckRest(revealFraction.value, collapsedFraction))
                },
            ) { change, dragAmount ->
                change.consume()
                // Finger-follow: one pixel of drag moves the sheet one pixel. Never snap mid-drag.
                val next = (revealFraction.value - dragAmount / deckHeightPx)
                    .coerceIn(if (collapsedFraction > 0f) collapsedFraction else 0.05f, 1f)
                scope.launch { revealFraction.snapTo(next) }
            }
        }
    } else {
        Modifier
    }

    val activeTab = externalTab ?: internalTab
    val setActiveTab: (DowDeckTab) -> Unit = { next ->
        internalTab = next
        if (swipeResizable && deckRest == DowTrayRest.COLLAPSED) settleTo(DowTrayRest.HALF)
        onTabSelected?.invoke(next)
    }
    val selectedDieVal = viewer?.unusedDice?.getOrNull(selectedDieIndex)
    val selectedSurvivor = viewer?.survivorById(selectedSurvivorId) ?: viewer?.livingSurvivors()?.firstOrNull()
    val selectedDef = selectedSurvivor?.let { state.survivorCard(it.cardId) }
    // The scroll viewport is full height even when only half is on screen. Reserve the hidden
    // portion at the end of the list so the last card can still reach the visible bottom edge.
    val hiddenBottom = with(density) {
        (if (swipeResizable) ((1f - settledFraction) * deckHeightPx).coerceAtLeast(0f) else 0f).toDp()
    }

    Box(
        modifier = modifier
            .onSizeChanged { deckHeightPx = it.height.toFloat() }
            .testTag("dow_command_deck")
            .then(if (swipeResizable) Modifier.semantics { stateDescription = deckRest.name } else Modifier),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                // Transform-only height animation: the whole sheet is laid out once, then slid.
                .graphicsLayer {
                    translationY = if (swipeResizable) size.height * (1f - revealFraction.value) else 0f
                },
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.5f)),
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
                    .guildNavBarSafePadding()
                    .padding(horizontal = 10.dp, vertical = deckTopPadding),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // 1. DRAG HANDLE + ACTION DICE TRAY + END TURN / COLONY PHASE CTA
                // The header is the grab surface: vertical drags grow/shrink the sheet, taps on
                // the dice and buttons still register normally.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(deckDragModifier)
                        .onSizeChanged { collapsedHeightPx = it.height.toFloat() },
                ) {
                    if (swipeResizable) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 1.dp, bottom = 3.dp)
                                .testTag("dow_tray_drag_handle"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(42.dp)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(BurnishedGold.copy(alpha = 0.55f)),
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onResolveColonyPhase()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_resolve_colony_phase_btn"),
                            ) {
                                Text(
                                    text = strings.resolveColonyPhase,
                                    color = IvoryCardSurface,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        } else {
                            LazyRow(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                // Full action-die set, unspent first: the selectable indices stay aligned
                                // with viewer.unusedDice, while spent dice trail the row dimmed so a
                                // consumed die never simply vanishes from the tray.
                                val allDice = viewer?.let { DowDiceSystem.legacyDice(it) }.orEmpty()
                                val unspentDice = allDice.filter { !it.spent }
                                val spentDice = allDice.filter { it.spent }
                                if (unspentDice.isEmpty()) {
                                    item(key = "dow_dice_status") {
                                        Text(
                                            text = if (isMyTurn) strings.t("All Action Dice spent", "همه تاس‌های اقدام مصرف شدند")
                                            else strings.t("Waiting for ${state.activePlayer()?.name ?: "turn"}...", "منتظر نوبت ${state.activePlayer()?.name ?: ""}..."),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 12.dp),
                                        )
                                    }
                                }
                                itemsIndexed(unspentDice, key = { _, die -> die.id }) { idx, die ->
                                    DowPhysicalActionDie(
                                        value = die.rank,
                                        selected = idx == selectedDieIndex,
                                        enabled = isMyTurn,
                                        testTagName = "dow_action_die_$idx",
                                        onClick = {
                                            haptics.diceRoll()
                                            onSelectDie(if (selectedDieIndex == idx) -1 else idx)
                                        },
                                    )
                                }
                                itemsIndexed(spentDice, key = { _, die -> "spent_${die.id}" }) { idx, die ->
                                    DowSpentActionDie(
                                        rank = die.rank,
                                        strings = strings,
                                        modifier = Modifier.testTag("dow_action_die_spent_$idx"),
                                    )
                                }
                            }

                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.cardTap()
                                    onEndTurn()
                                },
                                enabled = isMyTurn,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_end_turn_btn"),
                                contentPaddingHorizontal = 12.dp,
                            ) {
                                Icon(Icons.Default.SkipNext, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(18.dp).mirrorForRtl())
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = strings.endTurn,
                                    color = IvoryCardSurface,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                )
                            }
                        }

                        // The chevron is present at every height: it steps full -> half -> collapsed
                        // and collapsed -> half, so the deck is always recoverable without a drag.
                        if (swipeResizable) {
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    val current = nearestDeckRest(revealFraction.value, collapsedFraction)
                                    settleTo(
                                        when (current) {
                                            DowTrayRest.FULL -> DowTrayRest.HALF
                                            DowTrayRest.HALF -> DowTrayRest.COLLAPSED
                                            DowTrayRest.COLLAPSED -> DowTrayRest.HALF
                                        },
                                    )
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("dow_command_deck_toggle_btn"),
                            ) {
                                val expanded = deckRest != DowTrayRest.COLLAPSED
                                Icon(
                                    imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                    contentDescription = when (deckRest) {
                                        DowTrayRest.FULL -> strings.t(
                                            "Half-height command tray",
                                            "پنل دستور نیمه‌ارتفاع",
                                        )
                                        DowTrayRest.HALF -> strings.t(
                                            "Collapse command tray",
                                            "بستن پنل دستور",
                                        )
                                        DowTrayRest.COLLAPSED -> strings.t(
                                            "Expand command tray",
                                            "باز کردن پنل دستور",
                                        )
                                    },
                                    tint = BurnishedGold,
                                )
                            }
                        }

                        // The manual tip lives in the header row, not the chip row, so the four tab
                        // labels get the full width they need to render without truncation.
                        DowHelpTip(
                            textEn = "Survivors shows your living roster and die actions; Hand holds item cards; Crisis opens the current crisis; Log is the shared table chronicle.",
                            textFa = "بازمانده‌ها فهرست زنده و اقدام‌های تاس را نشان می‌دهد؛ دست کارت‌های کالا را دارد؛ بحران بحران فعلی را باز می‌کند؛ گزارش تاریخچه مشترک میز است.",
                            strings = strings,
                            compact = true,
                            testTag = "dow_footer_help_tip",
                        )
                    }
                }

            // Legacy banked free moves (old saves) stay visible so the resource is not hidden.
            // New fuel plays spend the card inside a MOVE instead of banking here.
            if ((viewer?.freeMoves ?: 0) > 0) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = DeadOfWinterPalette.FrostTableSlate,
                    border = BorderStroke(1.dp, DeadOfWinterPalette.SymbolFuel),
                    modifier = Modifier.testTag("dow_free_move_chip"),
                ) {
                    Text(
                        text = strings.t(
                            "Free quiet move ready — pick a location",
                            "یک حرکت بی‌صدای آماده دارید — یک مکان انتخاب کنید",
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.SymbolFuel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            // 2. TAB SWITCHER — four equal chips with no help tip sharing the row, so each chip
            // gets ~93dp on a 412dp screen (~77dp after the chip's 8dp side padding).
            val deckChipLabelStyle = MaterialTheme.typography.labelSmall.copy(
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                FilterChip(
                    selected = activeTab == DowDeckTab.SURVIVORS,
                    onClick = { setActiveTab(DowDeckTab.SURVIVORS) },
                    label = { Text(strings.survivors, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_survivors"),
                )
                FilterChip(
                    selected = activeTab == DowDeckTab.HAND,
                    onClick = { setActiveTab(DowDeckTab.HAND) },
                    label = {
                        Text(
                            "${strings.hand} (${strings.digit(viewer?.hand?.size ?: 0)})",
                            style = deckChipLabelStyle,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier.weight(1f).testTag("dow_tab_hand"),
                )
                FilterChip(
                    selected = activeTab == DowDeckTab.OBJECTIVES,
                    onClick = { setActiveTab(DowDeckTab.OBJECTIVES) },
                    label = { Text(strings.crisis, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_objectives"),
                )
                FilterChip(
                    selected = activeTab == DowDeckTab.TABLE,
                    onClick = { setActiveTab(DowDeckTab.TABLE) },
                    label = { Text(strings.log, style = deckChipLabelStyle, maxLines = 1) },
                    modifier = Modifier.weight(1f).testTag("dow_tab_table"),
                )
            }

            // 3. TAB CONTENT — always composed and weight-filled, so it scrolls inside the
            // sheet at every height and never reflows when the deck settles on a new rest.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
            when (activeTab) {
                DowDeckTab.SURVIVORS -> {
                    val living = viewer?.livingSurvivors().orEmpty()
                    // Vertical roster: full-width physical cards stacked in the scrolling tray,
                    // so name, role, ability text and stat badges never need a horizontal swipe.
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_survivor_roster_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        // The hidden half of the full-height viewport is padded out only at rest,
                        // so the final card can still be scrolled to the visible bottom edge.
                        contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp + hiddenBottom),
                    ) {
                        if (living.isEmpty()) {
                            item(key = "dow_survivor_roster_empty") {
                                Text(
                                    text = strings.t(
                                        "No living survivors — all of your standees are gone.",
                                        "بازمانده زنده‌ای ندارید — همه مهره‌های شما از دست رفته‌اند.",
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                        items(living, key = { it.instanceId }) { surv ->
                            val def = state.survivorCard(surv.cardId) ?: return@items
                            DowPhysicalSurvivorCard(
                                survivor = surv,
                                def = def,
                                playerColorIndex = viewer?.colorIndex ?: 0,
                                selected = surv.instanceId == selectedSurvivor?.instanceId,
                                selectedDieValue = selectedDieVal,
                                strings = strings,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectSurvivor(surv.instanceId)
                                },
                                fullWidth = true,
                            )
                        }

                        // Direct Die-Driven Action Bar for the Selected Survivor, as the last
                        // roster row so it scrolls with the cards instead of being clipped.
                        if (selectedSurvivor != null && selectedDef != null &&
                            (isMyTurn || selectedSurvivor.equippedItemIds.isNotEmpty())
                        ) {
                            item(key = "dow_survivor_action_bar") {
                            val hasDie = selectedDieVal != null
                            val canAttack = hasDie && selectedDieVal >= selectedDef.attack
                            val canSearch = hasDie && selectedDieVal >= selectedDef.search && selectedSurvivor.locationId != DowBoard.COLONY_ID
                            val atColony = selectedSurvivor.locationId == DowBoard.COLONY_ID
                            if (isMyTurn) {
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Button(
                                    onClick = onAttackZombie,
                                    enabled = canAttack,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_attack_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Gavel, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${strings.attack} (${strings.digit(selectedDef.attack)}+)", maxLines = 1)
                                }
                                Button(
                                    onClick = { onSearch(0) },
                                    enabled = canSearch,
                                    colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.GlacierIceDeep),
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_search_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Search, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("${strings.search} (${strings.digit(selectedDef.search)}+)", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = onBarricade,
                                    enabled = hasDie,
                                    modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_barricade_btn"),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Default.Build, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.barricade, maxLines = 1)
                                }
                                if (atColony && state.colony.waste.isNotEmpty()) {
                                    OutlinedButton(
                                        onClick = onCleanWaste,
                                        enabled = hasDie,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_clean_waste_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.CleaningServices, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.cleanWaste, maxLines = 1)
                                    }
                                }
                                if (selectedDef.isManualAbility && !selectedDef.isAbilitySpent(selectedSurvivor) && selectedDef.abilityText.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = { onUseAbility(selectedSurvivor.instanceId) },
                                        enabled = selectedDef.abilityCost == 0 || selectedDef.id == "fernanda_suarez" || hasDie,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_ability_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Star, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.ability, maxLines = 1)
                                    }
                                }
                                if (state.colony.food > 0 && selectedDieVal != null && selectedDieVal < 6) {
                                    OutlinedButton(
                                        onClick = { onSpendFood(1, selectedDieIndex) },
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_spend_food_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Restaurant, null, tint = DeadOfWinterPalette.SymbolFood, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${strings.spendFood} (+1)", maxLines = 1)
                                    }
                                }
                                if (atColony && state.settings.hasModule(DowModule.IMPROVEMENTS) && state.colony.improvements.any { !it.completed }) {
                                    OutlinedButton(
                                        onClick = onBuildImprovement,
                                        enabled = selectedDieVal != null && selectedDieVal >= 3,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_build_imp_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Build, null, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.buildImprovement, maxLines = 1)
                                    }
                                }
                                val raxxon = state.raxxon
                                if (raxxon != null && selectedSurvivor.locationId == DowBoard.RAXXON && raxxon.placedDice.size < 2) {
                                    OutlinedButton(
                                        onClick = onContainRaxxon,
                                        enabled = selectedDieVal != null && selectedDieVal in raxxon.containmentCode,
                                        modifier = Modifier.heightIn(min = 48.dp).testTag("dow_action_contain_raxxon_btn"),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Default.Lock, null, tint = DeadOfWinterPalette.DespairViolet, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.containRaxxon, maxLines = 1)
                                    }
                                }
                            }
                            }
                            // Equipped gear is no longer in the hand. These chips keep each
                            // attached card one tap away so its function stays readable.
                            if (selectedSurvivor.equippedItemIds.isNotEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 8.dp)
                                        .testTag("dow_selected_equipped_gear"),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = strings.t(
                                            "Equipped gear — tap for its effect",
                                            "تجهیزات همراه — برای دیدن اثر لمس کنید",
                                        ),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        selectedSurvivor.equippedItemIds.forEach { itemId ->
                                            val item = DowContent.itemById(itemId) ?: return@forEach
                                            val itemName = if (strings.isPersian) item.nameFa else item.name
                                            OutlinedButton(
                                                onClick = {
                                                    haptics.cardTap()
                                                    equippedInfoItemId = itemId
                                                },
                                                modifier = Modifier
                                                    .heightIn(min = 38.dp)
                                                    .testTag("dow_selected_gear_$itemId"),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Icon(Icons.Default.Build, null, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(itemName, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }
                    }
                }

                DowDeckTab.HAND -> {
                    val hand = viewer?.hand.orEmpty()
                    val crisisSymbols = state.currentCrisis()?.preventSymbols.orEmpty()
                    // Vertical hand: each full-width card prints its whole effect, so no card
                    // text is hidden behind a horizontal scroll.
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dow_hand_card_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(top = 2.dp, bottom = 2.dp + hiddenBottom),
                    ) {
                        if (hand.isEmpty()) {
                            item(key = "dow_hand_empty") {
                                Text(
                                    text = strings.t("Your hand is empty — search outer locations to find supplies.", "دست شما خالی است — مکان‌های بیرونی را جست‌وجو کنید."),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        } else {
                            itemsIndexed(hand) { _, itemId ->
                                val item = DowContent.itemById(itemId) ?: return@itemsIndexed
                                val matches = item.symbols.any { it in crisisSymbols }
                                DowPhysicalItemCard(
                                    item = item,
                                    selected = itemId in selectedCardIds,
                                    matchesCrisis = matches,
                                    strings = strings,
                                    onClick = {
                                        haptics.cardTap()
                                        // Tap opens the per-card action sheet; multi-select stays
                                        // reachable through the sheet's own selection row.
                                        itemActionSheetId = itemId
                                    },
                                    fullWidth = true,
                                )
                            }
                            if (isMyTurn && selectedCardIds.isNotEmpty()) {
                                item(key = "dow_hand_action_bar") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                Button(
                                    onClick = {
                                        val selectedCardId = selectedCardIds.first()
                                        // Fuel only pays for a concrete move: route it through the
                                        // card sheet's destination picker, never a bare playItem.
                                        if (DowContent.itemById(selectedCardId)?.playEffect == DowPlayEffect.FUEL_MOVE) {
                                            itemActionSheetId = selectedCardId
                                        } else {
                                            onPlayItem(selectedCardId, selectedSurvivor?.instanceId)
                                        }
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("dow_play_item_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                ) {
                                    Text(strings.playItem, maxLines = 1)
                                }
                                        Button(
                                            onClick = onAddSelectedToCrisis,
                                            modifier = Modifier.weight(1f).heightIn(min = 44.dp).testTag("dow_add_crisis_btn"),
                                            colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.CrisisHeaderCrimson),
                                        ) {
                                            Text("${strings.addToCrisis} (${strings.digit(selectedCardIds.size)})", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DowDeckTab.OBJECTIVES -> {
                    Column(
                        // Fill the tab viewport and scroll inside it: a fixed 220dp cap
                        // cut the crisis board mid-card whenever the deck was taller.
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val mainEval = DowEngine.evaluateMainObjective(state)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.6f)),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.objective}: ${if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn} (${strings.ratio(mainEval.progress, mainEval.target)})",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (strings.isPersian) mainEval.objective.goal.descriptionFa else mainEval.objective.goal.descriptionEn,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        state.currentCrisis()?.let { crisis ->
                            DowPhysicalCrisisCard(
                                crisis = crisis,
                                contributedCount = state.crisisContributions.sumOf { it.itemIds.size },
                                requiredCount = DowEngine.crisisNeeded(state),
                                strings = strings,
                            )
                            OutlinedButton(
                                onClick = onOpenCrisisOverlay,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("dow_open_crisis_board_btn"),
                                border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrisisHeaderCrimson),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = DeadOfWinterPalette.CrisisHeaderCrimson,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.t("Open Parchment Crisis Board", "گشودن تابلو بحران"),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        viewer?.let { p ->
                            DowHiddenObjectiveFlipCard(
                                state = state,
                                viewer = p,
                                strings = strings,
                                onOpenBetrayerPanel = onOpenBetrayerPanel,
                            )
                        }
                    }
                }

                DowDeckTab.TABLE -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        state.players.forEach { player ->
                            val isActive = state.activePlayer()?.id == player.id
                            val canExile = isMyTurn && state.phaseEnum() == DowPhase.PLAYER_TURNS &&
                                viewer != null && player.id != viewer.id &&
                                !player.isExiled && !player.isEliminated && !viewer.votedThisTurn && state.isBetrayalEnabled()
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    width = if (isActive) 1.5.dp else 1.dp,
                                    color = if (isActive) BurnishedGold else MaterialTheme.colorScheme.outlineVariant,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = player.avatarId,
                                        ringColor = DeadOfWinterPalette.standeeColor(player.colorIndex),
                                        size = 34.dp,
                                        isActive = isActive,
                                        isBot = player.isBot,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = player.name + if (player.isExiled) " (${strings.exile})" else "",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${strings.survivors}: ${strings.digit(player.livingSurvivors().size)} · ${strings.hand}: ${strings.digit(player.hand.size)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (canExile) {
                                        OutlinedButton(
                                            onClick = { onVoteToExile(player.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                            modifier = Modifier.testTag("dow_exile_btn_${player.id}"),
                                        ) {
                                            Text(strings.exile, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    if (canHostKick && !player.isBot && player.disconnectedAtEpochMs != null) {
                                        OutlinedButton(
                                            onClick = { onKickPlayer(player.id) },
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        ) {
                                            Text(strings.t("Bot", "ربات"), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }

                        // Recent Field Log Entries
                        state.log.takeLast(5).reversed().forEach { entry ->
                            if (entry.privateToPlayerId == null || entry.privateToPlayerId == viewer?.id) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Default.Warning, null, tint = BurnishedGold, modifier = Modifier.size(13.dp))
                                    Text(
                                        text = "R${strings.digit(entry.round)} · ${entry.summary}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
                }
            }
        }
    }

    // Per-card Hand action sheet: every supported action with a plain-language explanation.
    val sheetItem = itemActionSheetId?.let { DowContent.itemById(it) }
    if (sheetItem != null && viewer != null) {
        DowItemActionSheet(
            item = sheetItem,
            state = state,
            viewer = viewer,
            actingSurvivor = selectedSurvivor,
            crisis = state.currentCrisis(),
            isMyTurn = isMyTurn,
            selectedForCrisis = sheetItem.id in selectedCardIds,
            strings = strings,
            onDismiss = { itemActionSheetId = null },
            onPlay = { targetSurvivorId ->
                itemActionSheetId = null
                onPlayItem(sheetItem.id, targetSurvivorId)
            },
            onMoveWithFuel = { itemId, destinationId ->
                itemActionSheetId = null
                if (onMoveWithFuel != null) {
                    onMoveWithFuel(itemId, destinationId)
                } else {
                    // DowMatchWorkspaceScreen owns the only action dispatcher and cannot be
                    // edited here, so reuse the existing onPlayItem slot: the view model sees a
                    // fuel card plus a destination id and dispatches a MOVE with that fuel.
                    onPlayItem(itemId, destinationId)
                }
            },
            onEquip = { targetSurvivorId ->
                itemActionSheetId = null
                onPlayItem(sheetItem.id, targetSurvivorId)
            },
            onContributeToCrisis = {
                itemActionSheetId = null
                // Include this card in the selection, then reuse the existing multi-contribute
                // action so the old addCardsToCrisis path stays the single source of truth.
                if (sheetItem.id !in selectedCardIds) onToggleCard(sheetItem.id)
                onAddSelectedToCrisis()
            },
            onToggleSelection = {
                itemActionSheetId = null
                onToggleCard(sheetItem.id)
            },
        )
    }

    // Read-only equipped-gear dossier, reachable from the selected survivor's gear chips.
    val infoItem = equippedInfoItemId?.let { DowContent.itemById(it) }
    if (infoItem != null) {
        val holder = selectedSurvivor?.let { survivor ->
            state.survivorCard(survivor.cardId)?.let { if (strings.isPersian) it.nameFa else it.name }
        }
        DowItemInfoDialog(
            item = infoItem,
            strings = strings,
            holderName = holder,
            onDismiss = { equippedInfoItemId = null },
        )
    }
}

/**
 * Spent action die: the same physical face, dimmed to ~35% with a crimson X badge, so the tray
 * keeps the whole roll visible instead of dropping consumed dice. It is never clickable; the
 * selectable indices only ever address the unspent prefix of [DowDiceSystem.legacyDice].
 */
@Composable
private fun DowSpentActionDie(
    rank: Int,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(modifier = Modifier.alpha(0.35f)) {
            DowPhysicalActionDie(
                value = rank,
                selected = false,
                spent = true,
                enabled = false,
            )
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(16.dp),
            shape = CircleShape,
            color = DeadOfWinterPalette.BiohazardCrimson,
            border = BorderStroke(1.dp, DeadOfWinterPalette.SnowdriftPaper),
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = strings.t("Spent die", "تاس مصرف‌شده"),
                    tint = DeadOfWinterPalette.SnowdriftPaper,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}
