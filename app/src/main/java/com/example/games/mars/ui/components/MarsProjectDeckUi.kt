package com.example.games.mars.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class MarsDeckPileSource {
    DRAW_DECK,
    DISCARD_PILE,
    PLAYER_CARDS,
}

enum class MarsDeckCategoryFilter {
    ALL,
    ACTIVE_BLUE,
    AUTOMATED_GREEN,
    EVENT_RED,
    PRELUDE_PINK,
}

/**
 * Pure deterministic card resolver for the interactive Project Card Deck browser.
 * Preserves hidden draw order by sorting Draw Deck cards by catalog card number (#),
 * while showing Discard Pile newest-first and Player Cards (hand + played + events).
 */
object MarsProjectDeckHelper {

    fun resolveCards(
        state: MarsMatchState,
        viewingPlayer: MarsPlayerState,
        source: MarsDeckPileSource,
        categoryFilter: MarsDeckCategoryFilter,
    ): List<MarsCardSpec> {
        val raw = when (source) {
            MarsDeckPileSource.DRAW_DECK -> {
                if (state.deckIds.isNotEmpty()) {
                    state.deckIds.mapNotNull { MarsCardCatalog.get(it) }.sortedBy { it.number }
                } else {
                    MarsCardCatalog.deckForRuleset(
                        state.corporateEra,
                        state.preludeEnabled,
                        state.bonusExpansionsEnabled,
                    ).sortedBy { it.number }
                }
            }
            MarsDeckPileSource.DISCARD_PILE -> {
                state.discardIds.asReversed().mapNotNull { MarsCardCatalog.get(it) }
            }
            MarsDeckPileSource.PLAYER_CARDS -> {
                (viewingPlayer.handCardIds + viewingPlayer.playedCardIds + viewingPlayer.playedEventIds)
                    .distinct()
                    .mapNotNull { MarsCardCatalog.get(it) }
            }
        }
        return when (categoryFilter) {
            MarsDeckCategoryFilter.ALL -> raw
            MarsDeckCategoryFilter.ACTIVE_BLUE -> raw.filter { it.category == MarsCardCategory.ACTIVE_BLUE }
            MarsDeckCategoryFilter.AUTOMATED_GREEN -> raw.filter { it.category == MarsCardCategory.AUTOMATED_GREEN }
            MarsDeckCategoryFilter.EVENT_RED -> raw.filter { it.category == MarsCardCategory.EVENT_RED }
            MarsDeckCategoryFilter.PRELUDE_PINK -> raw.filter { it.category == MarsCardCategory.PRELUDE_PINK }
        }
    }
}

private enum class FlipAnimMode {
    IDLE,
    INTRO,
    NEXT_PEEL,
    PREV_RETURN,
    INSPECT_TOGGLE,
}

/**
 * Full-featured Project Card Deck Browser modal allowing players to click, swipe, or tap buttons
 * to flip through Terraforming Mars cards with a 3D parchment card-peel animation.
 */
@Composable
fun MarsProjectDeckDialog(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onPlayFlipSound: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val scope = rememberCoroutineScope()

    var source by remember { mutableStateOf(MarsDeckPileSource.DRAW_DECK) }
    var categoryFilter by remember { mutableStateOf(MarsDeckCategoryFilter.ALL) }
    var currentIndex by remember { mutableIntStateOf(0) }

    val cards = remember(
        state.deckIds,
        state.discardIds,
        viewingPlayer.handCardIds,
        viewingPlayer.playedCardIds,
        viewingPlayer.playedEventIds,
        state.corporateEra,
        state.preludeEnabled,
        state.bonusExpansionsEnabled,
        source,
        categoryFilter,
    ) {
        MarsProjectDeckHelper.resolveCards(state, viewingPlayer, source, categoryFilter)
    }

    val drawCount = remember(state.deckIds, state.corporateEra, state.preludeEnabled, state.bonusExpansionsEnabled) {
        if (state.deckIds.isNotEmpty()) state.deckIds.size
        else MarsCardCatalog.deckForRuleset(state.corporateEra, state.preludeEnabled, state.bonusExpansionsEnabled).size
    }
    val discardCount = state.discardIds.size
    val myCardsCount = remember(viewingPlayer.handCardIds, viewingPlayer.playedCardIds, viewingPlayer.playedEventIds) {
        (viewingPlayer.handCardIds + viewingPlayer.playedCardIds + viewingPlayer.playedEventIds).distinct().size
    }

    val safeIndex = currentIndex.coerceIn(0, (cards.size - 1).coerceAtLeast(0))

    // Animation controller state inside dialog
    val animAngle = remember { Animatable(180f) }
    var animMode by remember { mutableStateOf(FlipAnimMode.INTRO) }
    var peelingCard by remember { mutableStateOf<MarsCardSpec?>(null) }
    var underneathCard by remember { mutableStateOf<MarsCardSpec?>(null) }
    var isInspectingBack by remember { mutableStateOf(false) }
    var activeJob by remember { mutableStateOf<Job?>(null) }

    // Trigger intro flip when dialog opens or pile/filter changes
    LaunchedEffect(source, categoryFilter, cards.isNotEmpty()) {
        activeJob?.cancel()
        peelingCard = null
        underneathCard = null
        isInspectingBack = false
        currentIndex = 0
        if (cards.isNotEmpty()) {
            animMode = FlipAnimMode.INTRO
            animAngle.snapTo(180f)
            animAngle.animateTo(
                targetValue = 0f,
                animationSpec = tween(500, easing = CubicBezierEasing(0.22f, 0f, 0.18f, 1f)),
            )
            animMode = FlipAnimMode.IDLE
        } else {
            animMode = FlipAnimMode.IDLE
            animAngle.snapTo(0f)
        }
    }

    fun cancelActiveFlip() {
        activeJob?.cancel()
        activeJob = null
        peelingCard = null
        underneathCard = null
    }

    fun flipToNext() {
        if (cards.isEmpty()) return
        if (cards.size == 1) {
            cancelActiveFlip()
            val targetInspect = !isInspectingBack
            isInspectingBack = targetInspect
            animMode = FlipAnimMode.INSPECT_TOGGLE
            haptics.cardTap()
            onPlayFlipSound()
            activeJob = scope.launch {
                animAngle.animateTo(
                    targetValue = if (targetInspect) 180f else 0f,
                    animationSpec = tween(440, easing = CubicBezierEasing(0.28f, 0f, 0.22f, 1f)),
                )
                animMode = FlipAnimMode.IDLE
            }
            return
        }
        cancelActiveFlip()
        isInspectingBack = false
        val idx = currentIndex.coerceIn(0, cards.lastIndex)
        val leaving = cards[idx]
        currentIndex = (idx + 1) % cards.size
        peelingCard = leaving
        underneathCard = null
        animMode = FlipAnimMode.NEXT_PEEL
        haptics.cardTap()
        onPlayFlipSound()
        activeJob = scope.launch {
            animAngle.snapTo(0f)
            animAngle.animateTo(
                targetValue = if (strings.isPersian) 180f else -180f,
                animationSpec = tween(520, easing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)),
            )
            peelingCard = null
            animMode = FlipAnimMode.IDLE
            animAngle.snapTo(0f)
        }
    }

    fun flipToPrev() {
        if (cards.size <= 1) return
        cancelActiveFlip()
        isInspectingBack = false
        val idx = currentIndex.coerceIn(0, cards.lastIndex)
        val prevIdx = (idx - 1 + cards.size) % cards.size
        val base = cards[idx]
        val arriving = cards[prevIdx]
        currentIndex = prevIdx
        peelingCard = arriving
        underneathCard = base
        animMode = FlipAnimMode.PREV_RETURN
        haptics.cardTap()
        onPlayFlipSound()
        activeJob = scope.launch {
            animAngle.snapTo(if (strings.isPersian) 180f else -180f)
            animAngle.animateTo(
                targetValue = 0f,
                animationSpec = tween(520, easing = CubicBezierEasing(0.32f, 0f, 0.18f, 1f)),
            )
            peelingCard = null
            underneathCard = null
            animMode = FlipAnimMode.IDLE
        }
    }

    fun toggleInspectBack() {
        if (cards.isEmpty()) return
        cancelActiveFlip()
        val nextInspect = !isInspectingBack
        isInspectingBack = nextInspect
        animMode = FlipAnimMode.INSPECT_TOGGLE
        haptics.cardTap()
        onPlayFlipSound()
        activeJob = scope.launch {
            animAngle.animateTo(
                targetValue = if (nextInspect) 180f else 0f,
                animationSpec = tween(440, easing = CubicBezierEasing(0.28f, 0f, 0.22f, 1f)),
            )
            animMode = FlipAnimMode.IDLE
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, MarsTokens.TrackCopperLight),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 20.dp)
                .testTag("mars_project_deck_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Copper-Bezeled Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(MarsTokens.TrackCopperDark, MarsTokens.TrackCopperMid, MarsTokens.TrackCopperDark),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Style,
                        contentDescription = null,
                        tint = MarsTokens.TrackCopperSheen,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.deckTitle,
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (source == MarsDeckPileSource.DRAW_DECK) {
                            Text(
                                text = strings.deckOrderNote,
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 8.5.sp,
                                color = MarsTokens.TrackCopperSheen,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MarsTokens.CardOuterBezel.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MarsTokens.TrackCopperSheen),
                    ) {
                        val counterText = if (cards.isEmpty()) "0 / 0" else "${safeIndex + 1} / ${cards.size}"
                        Text(
                            text = counterText,
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                .testTag("mars_deck_counter_badge"),
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("mars_deck_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.cancelBtn,
                            tint = MarsTokens.ParchmentEdgeHighlight,
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // 2. Source Selector Chips (Deck / Discard / My Cards)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val sources = listOf(
                            MarsDeckPileSource.DRAW_DECK to "${strings.deckDrawPileTab} ($drawCount)",
                            MarsDeckPileSource.DISCARD_PILE to "${strings.deckDiscardPileTab} ($discardCount)",
                            MarsDeckPileSource.PLAYER_CARDS to "${strings.deckMyCardsTab} ($myCardsCount)",
                        )
                        sources.forEach { (pile, label) ->
                            val selected = source == pile
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    source = pile
                                    currentIndex = 0
                                },
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) MarsTokens.TrackCopperMid else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(
                                    1.1.dp,
                                    if (selected) MarsTokens.TrackCopperSheen else MaterialTheme.colorScheme.outlineVariant,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("mars_deck_source_${pile.name.lowercase()}"),
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) MarsTokens.ParchmentEdgeHighlight else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }

                    // 3. Category Filter Strip (All / Active / Engine / Event)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val filters = listOf(
                            MarsDeckCategoryFilter.ALL to strings.deckFilterAll,
                            MarsDeckCategoryFilter.ACTIVE_BLUE to MarsTokens.categoryLabel(MarsCardCategory.ACTIVE_BLUE, strings.isPersian),
                            MarsDeckCategoryFilter.AUTOMATED_GREEN to MarsTokens.categoryLabel(MarsCardCategory.AUTOMATED_GREEN, strings.isPersian),
                            MarsDeckCategoryFilter.EVENT_RED to MarsTokens.categoryLabel(MarsCardCategory.EVENT_RED, strings.isPersian),
                            MarsDeckCategoryFilter.PRELUDE_PINK to MarsTokens.categoryLabel(MarsCardCategory.PRELUDE_PINK, strings.isPersian),
                        )
                        filters.forEach { (filter, label) ->
                            val selected = categoryFilter == filter
                            val dotColor = when (filter) {
                                MarsDeckCategoryFilter.ALL -> MarsTokens.TrackCopperLight
                                MarsDeckCategoryFilter.ACTIVE_BLUE -> MarsTokens.CardActiveBlue
                                MarsDeckCategoryFilter.AUTOMATED_GREEN -> MarsTokens.CardAutomatedGreen
                                MarsDeckCategoryFilter.EVENT_RED -> MarsTokens.CardEventRed
                                MarsDeckCategoryFilter.PRELUDE_PINK -> MarsTokens.CardPreludePink
                            }
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    categoryFilter = filter
                                    currentIndex = 0
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) dotColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, if (selected) dotColor else MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(dotColor),
                                    )
                                    Text(
                                        text = label,
                                        fontFamily = MarsTokens.telemetryMonoFont(),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    // 4. Interactive Parchment Deck Stage (Click / Swipe / 3D Curl Flip)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(348.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (cards.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MarsTokens.uiGoldBorder),
                                modifier = Modifier.padding(20.dp),
                            ) {
                                Text(
                                    text = when (source) {
                                        MarsDeckPileSource.DISCARD_PILE -> strings.deckEmptyDiscard
                                        else -> strings.deckEmptyMyCards
                                    },
                                    fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(20.dp),
                                )
                            }
                        } else {
                            MarsParchmentFlipCardStage(
                                currentCard = cards[safeIndex],
                                remainingCount = cards.size - safeIndex,
                                animMode = animMode,
                                animAngle = animAngle.value,
                                peelingCard = peelingCard,
                                underneathCard = underneathCard,
                                isPersian = strings.isPersian,
                                onTapCard = { flipToNext() },
                                onSwipeNext = { flipToNext() },
                                onSwipePrev = { flipToPrev() },
                            )
                        }
                    }
                }

                // Sticky Bottom Navigation Bar (Gesture Hint + Prev / Flip / Next)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                        .padding(top = 2.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // 5. Gesture Hint
                    Text(
                        text = strings.deckTapToFlipHint,
                        fontFamily = MarsTokens.bodyFont(strings.isPersian),
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    // 6. Navigation Footer (Prev / Flip Front-Back / Next)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedButton(
                            onClick = { flipToPrev() },
                            enabled = cards.size > 1,
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("mars_deck_prev_btn"),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = strings.deckPrevBtn,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        OutlinedButton(
                            onClick = { toggleInspectBack() },
                            enabled = cards.isNotEmpty(),
                            border = BorderStroke(1.2.dp, MarsTokens.TrackCopperLight),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarsTokens.uiCopperAccentText),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(0.95f)
                                .heightIn(min = 48.dp)
                                .testTag("mars_deck_flip_face_btn"),
                        ) {
                            Icon(Icons.Default.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = strings.deckFlipCardBtn,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }

                        BeveledLacquerCtaButton(
                            onClick = { flipToNext() },
                            enabled = cards.isNotEmpty(),
                            shimmer = cards.size > 1,
                            cornerRadius = 12.dp,
                            contentPaddingHorizontal = 10.dp,
                            modifier = Modifier
                                .weight(1.1f)
                                .heightIn(min = 48.dp)
                                .testTag("mars_deck_next_btn"),
                        ) {
                            Text(
                                text = strings.deckNextBtn,
                                color = OnLacquerRed,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                            Spacer(Modifier.size(4.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = OnLacquerRed, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * 3D Parchment Deck Stage rendering the stacked parchment card edges underneath,
 * an interactive clickable/swipeable card, and the authentic parchment curl flip physics.
 */
@Composable
private fun MarsParchmentFlipCardStage(
    currentCard: MarsCardSpec,
    remainingCount: Int,
    animMode: FlipAnimMode,
    animAngle: Float,
    peelingCard: MarsCardSpec?,
    underneathCard: MarsCardSpec?,
    isPersian: Boolean,
    onTapCard: () -> Unit,
    onSwipeNext: () -> Unit,
    onSwipePrev: () -> Unit,
) {
    val density = LocalDensity.current.density
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    val stageModifier = Modifier
        .fillMaxHeight()
        .widthIn(max = 276.dp)
        .aspectRatio(0.71f, matchHeightConstraintsFirst = true)
        .pointerInput(isPersian, onSwipeNext, onSwipePrev) {
            detectHorizontalDragGestures(
                onDragStart = { dragAccumulated = 0f },
                onHorizontalDrag = { _, dragAmount -> dragAccumulated += dragAmount },
                onDragEnd = {
                    if (dragAccumulated < -45f) {
                        if (isPersian) onSwipePrev() else onSwipeNext()
                    } else if (dragAccumulated > 45f) {
                        if (isPersian) onSwipeNext() else onSwipePrev()
                    }
                    dragAccumulated = 0f
                },
            )
        }
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onTapCard,
        )
        .testTag("mars_deck_flip_stage")

    Box(modifier = stageModifier, contentAlignment = Alignment.Center) {
        // 1. Layered Parchment Stack Thickness Base
        MarsParchmentStackBase(
            remainingCount = remainingCount,
            modifier = Modifier.fillMaxSize(),
        )

        if (animMode == FlipAnimMode.NEXT_PEEL && peelingCard != null) {
            val progress = (abs(animAngle) / 180f).coerceIn(0f, 1f)
            val lift = sin(progress * PI).toFloat()

            // New card resting on the deck underneath, emerging from shadow
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 0.965f + 0.035f * progress
                        scaleX = s
                        scaleY = s
                    },
            ) {
                MarsParchmentDeckCardFace(card = currentCard, isPersian = isPersian, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MarsTokens.CardInkDark.copy(alpha = (1f - progress) * 0.28f)),
                )
            }

            // Outgoing parchment card peeling off the top of the deck
            FlippingParchmentCardLayer(
                card = peelingCard,
                angle = animAngle,
                progress = progress,
                lift = lift,
                spineOrigin = TransformOrigin(if (isPersian) 0.82f else 0.18f, 0.5f),
                density = density,
                isPersian = isPersian,
                sweepDirection = if (isPersian) 1f else -1f,
                fadeAtEnd = true,
            )
        } else if (animMode == FlipAnimMode.PREV_RETURN && peelingCard != null) {
            val progress = (abs(animAngle) / 180f).coerceIn(0f, 1f)
            val lift = sin(progress * PI).toFloat()

            // Card being covered underneath as previous card flips back onto the deck
            val baseCard = underneathCard ?: currentCard
            Box(modifier = Modifier.fillMaxSize()) {
                MarsParchmentDeckCardFace(card = baseCard, isPersian = isPersian, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MarsTokens.CardInkDark.copy(alpha = (1f - progress) * 0.28f)),
                )
            }

            // Returning card flipping back from Card Back to Parchment Front
            FlippingParchmentCardLayer(
                card = peelingCard,
                angle = animAngle,
                progress = progress,
                lift = lift,
                spineOrigin = TransformOrigin(if (isPersian) 0.82f else 0.18f, 0.5f),
                density = density,
                isPersian = isPersian,
                sweepDirection = if (isPersian) 1f else -1f,
                fadeAtEnd = true,
            )
        } else {
            // Steady Front, Intro Flip (180 -> 0), or In-Place Front/Back Inspect Toggle (0 <-> 180)
            val progress = (abs(animAngle) / 180f).coerceIn(0f, 1f)
            val lift = sin(progress * PI).toFloat()
            FlippingParchmentCardLayer(
                card = currentCard,
                angle = animAngle,
                progress = progress,
                lift = lift,
                spineOrigin = TransformOrigin.Center,
                density = density,
                isPersian = isPersian,
                sweepDirection = 0f,
                fadeAtEnd = false,
            )
        }
    }
}

@Composable
private fun FlippingParchmentCardLayer(
    card: MarsCardSpec,
    angle: Float,
    progress: Float,
    lift: Float,
    spineOrigin: TransformOrigin,
    density: Float,
    isPersian: Boolean,
    sweepDirection: Float,
    fadeAtEnd: Boolean,
) {
    val showBack = abs(angle) > 90f
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                rotationY = angle
                cameraDistance = 14f * density
                transformOrigin = spineOrigin
                translationY = -14.dp.toPx() * lift
                translationX = 18.dp.toPx() * sweepDirection * progress
                rotationZ = -4f * sweepDirection * lift
                val s = 1f + 0.035f * lift
                scaleX = s
                scaleY = s
                alpha = if (fadeAtEnd && progress > 0.82f) {
                    ((1f - progress) / 0.18f).coerceIn(0f, 1f)
                } else {
                    1f
                }
            },
    ) {
        if (showBack) {
            // Inner rotationY = 180f cancels horizontal mirroring on the back face
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationY = 180f },
            ) {
                MarsProjectCardBackFace(isPersian = isPersian, modifier = Modifier.fillMaxSize())
            }
        } else {
            MarsParchmentDeckCardFace(card = card, isPersian = isPersian, modifier = Modifier.fillMaxSize())
        }

        // Dynamic Parchment Curl Specular Sheen & Fold Crease Shadow Overlay
        if (lift > 0.01f) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(14.dp)),
            ) {
                val bandCenter = if (isPersian) 1f - progress else progress
                drawRect(
                    brush = Brush.horizontalGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            (bandCenter - 0.18f).coerceIn(0f, 1f) to MarsTokens.CardInkDark.copy(alpha = 0.20f * lift),
                            bandCenter.coerceIn(0f, 1f) to MarsTokens.ParchmentEdgeHighlight.copy(alpha = 0.34f * lift),
                            (bandCenter + 0.18f).coerceIn(0f, 1f) to MarsTokens.CardInkDark.copy(alpha = 0.16f * lift),
                            1f to Color.Transparent,
                        ),
                    ),
                )
            }
        }
    }
}
