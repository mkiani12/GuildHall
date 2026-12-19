package com.example.core.cards

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitVerticalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.ShelemPalette
import com.example.core.ui.guildNavBarSafePadding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lightweight mutable transition holder for a single card in [ShelemFannedHand].
 * Collapses X, Y, rotation, and scale interpolation into ONE `Animatable(0f..1f)` per card
 * (cutting simultaneous reflow coroutines by 75% and keeping all animation reads in `graphicsLayer`).
 */
private class HandSlotPoseInterpolator(
    initialX: Float,
    initialY: Float,
    initialRot: Float,
    initialScale: Float,
) {
    var fromX: Float = initialX
    var fromY: Float = initialY
    var fromRot: Float = initialRot
    var fromScale: Float = initialScale

    var toX: Float = initialX
    var toY: Float = initialY
    var toRot: Float = initialRot
    var toScale: Float = initialScale

    fun currentX(t: Float): Float = fromX + (toX - fromX) * t
    fun currentY(t: Float): Float = fromY + (toY - fromY) * t
    fun currentRot(t: Float): Float = fromRot + (toRot - fromRot) * t
    fun currentScale(t: Float): Float = fromScale + (toScale - fromScale) * t

    fun needsUpdate(nx: Float, ny: Float, nRot: Float, nScale: Float): Boolean =
        abs(toX - nx) > 0.5f ||
            abs(toY - ny) > 0.5f ||
            abs(toRot - nRot) > 0.08f ||
            abs(toScale - nScale) > 0.002f

    fun retarget(currentT: Float, nx: Float, ny: Float, nRot: Float, nScale: Float) {
        fromX = currentX(currentT)
        fromY = currentY(currentT)
        fromRot = currentRot(currentT)
        fromScale = currentScale(currentT)
        toX = nx
        toY = ny
        toRot = nRot
        toScale = nScale
    }
}

/**
 * Ergonomic adaptive hand tray shared across Shelem, Hokm, Hearts, and Haft Khabis with:
 * - **Automatic Two-Row Layout (`> 9` cards)**: Splits large hands (Widow Burial, 3P/4P/5P opening)
 *   into two balanced, unclipped rows so every card's rank, suit, and burial badge is visible at once.
 * - **Zero-Recomposition GPU Reflow**: Every card is keyed by `card.id` and interpolates X, Y,
 *   rotation, and scale via a single unified GPU-layer spring without relayout thrash.
 * - **120Hz Velocity-Aware Swipe & Instant Tap-to-Throw**: Direct `awaitEachGesture` + `VelocityTracker`
 *   with density-independent thresholds, natural wrist-follow drag, zero snap-back on commit, and
 *   seamless root-coordinate handoff to [CardThrowFlightCoordinator] across swipe, double-tap,
 *   and Play button paths.
 * - **Bold Playable Cards (Zero Transparency)**: All cards remain 100% opaque.
 * - Automatic [guildNavBarSafePadding] so 3-button Android navigation bars never cover cards.
 */
@Composable
fun ShelemFannedHand(
    cards: List<GuildPlayingCard>,
    legalCardIds: Set<String>,
    selectedBuryIds: Set<String>,
    raisedCardId: String?,
    trumpSuit: GuildSuit?,
    deckSkin: GuildDeckSkin,
    isPersian: Boolean,
    isBuryMode: Boolean,
    canInteract: Boolean,
    onRaiseCard: (String?) -> Unit,
    onPlayCard: (String) -> Unit,
    onToggleBuryCard: (String) -> Unit,
    modifier: Modifier = Modifier,
    widowPickedIds: Set<String> = emptySet(),
    originHighlightedIds: Set<String> = emptySet(),
    originBadgeLabel: String? = null,
    originAccentColor: Color = ShelemPalette.FiligreeGoldBright,
    showPointValues: Boolean = true,
) {
    val haptics = rememberBoardHaptics()
    val flightCoordinator = LocalCardThrowCoordinator.current
    val handBoxOrigin = remember { MutableOffsetHolder() }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .guildNavBarSafePadding(extraBottom = 4.dp),
    ) {
        val count = cards.size
        if (count == 0) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .testTag("shelem_hand_empty"),
            )
            return@BoxWithConstraints
        }

        val isTwoRows = count > 9
        val topCount = if (isTwoRows) count / 2 else 0
        val bottomCount = if (isTwoRows) count - topCount else count

        val horizontalPad = 6.dp
        val availW = (maxWidth - horizontalPad * 2).coerceAtLeast(240.dp)

        val cardWidth = when {
            isTwoRows && (maxWidth < 360.dp || bottomCount >= 10) -> 62.dp
            isTwoRows -> 68.dp
            maxWidth < 360.dp -> 68.dp
            else -> 78.dp
        }
        val cardHeight = cardWidth * (if (isTwoRows) 1.38f else 1.44f)
        val rowVerticalOverlapOffset = cardHeight * 0.54f
        val containerHeight = if (isTwoRows) {
            cardHeight + rowVerticalOverlapOffset + 26.dp
        } else {
            cardHeight + 32.dp
        }

        val hasSubsetFilter = !isBuryMode && canInteract && legalCardIds.isNotEmpty() && legalCardIds.size < count

        val density = LocalDensity.current
        val densityFloat = density.density
        val cardWPx = with(density) { cardWidth.toPx() }
        val cardHPx = with(density) { cardHeight.toPx() }
        val containerHPx = with(density) { containerHeight.toPx() }
        val maxDragUpPx = CardSwipePhysics.MAX_DRAG_UP_DP * densityFloat
        val maxDragDownPx = CardSwipePhysics.MAX_DRAG_DOWN_DP * densityFloat
        val maxDragSidePx = CardSwipePhysics.MAX_DRAG_SIDE_DP * densityFloat
        val commitDistPx = CardSwipePhysics.COMMIT_DISTANCE_DP * densityFloat
        val syntheticTapVelocityY = CardSwipePhysics.SYNTHETIC_BUTTON_VELOCITY_DP_PER_SEC * densityFloat
        val coroutineScope = rememberCoroutineScope()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPad)
                .height(containerHeight)
                .testTag(if (isTwoRows) "shelem_hand_two_rows" else "shelem_hand_single_row"),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(availW)
                    .height(containerHeight)
                    .onGloballyPositioned { coords ->
                        val pos = coords.positionInRoot()
                        handBoxOrigin.x = pos.x
                        handBoxOrigin.y = pos.y
                    },
            ) {
                cards.forEachIndexed { index, card ->
                    key(card.id) {
                        val rowIndex = if (isTwoRows && index < topCount) 0 else 1
                        val rowCount = if (!isTwoRows) count else if (rowIndex == 0) topCount else bottomCount
                        val colIndex = if (!isTwoRows) index else if (rowIndex == 0) index else index - topCount

                        val rawRowStep = if (rowCount <= 1) {
                            cardWidth
                        } else {
                            (availW - cardWidth) / (rowCount - 1)
                        }
                        val minStep = if (isTwoRows) 26.dp else 34.dp
                        val rowStep = rawRowStep.coerceIn(minStep, cardWidth * 0.80f)
                        val rowTotalW = cardWidth + rowStep * (rowCount - 1).coerceAtLeast(0)
                        val rowStartX = ((availW - rowTotalW) / 2f).coerceAtLeast(0.dp)

                        val targetX = rowStartX + rowStep * colIndex
                        val rowBaseOffsetY = if (isTwoRows && rowIndex == 0) {
                            -rowVerticalOverlapOffset
                        } else {
                            0.dp
                        }

                        val isLegal = isBuryMode || (canInteract && card.id in legalCardIds)
                        val isPlayableReady = !isBuryMode && canInteract && isLegal
                        val isSelectedBury = isBuryMode && card.id in selectedBuryIds
                        val isRaised = !isBuryMode && raisedCardId == card.id && isLegal
                        val isWidowPicked = card.id in widowPickedIds
                        val isTrumpCard = card.suit != null && card.suit == trumpSuit

                        val centerFrac = if (rowCount <= 1) 0f else (colIndex.toFloat() / (rowCount - 1)) * 2f - 1f
                        val fanRotation = if (isTwoRows) {
                            (centerFrac * 3.0f).coerceIn(-4f, 4f)
                        } else {
                            (centerFrac * 6.5f).coerceIn(-8f, 8f)
                        }
                        val fanArchDp = if (isTwoRows) {
                            (centerFrac * centerFrac * 4.5f).dp
                        } else {
                            (centerFrac * centerFrac * 9.5f).dp
                        }

                        val targetLift = when {
                            isSelectedBury -> (-14).dp
                            isRaised -> (-24).dp
                            isPlayableReady && hasSubsetFilter -> (-6).dp
                            else -> 0.dp
                        }

                        val targetXPx = with(density) { targetX.toPx() }
                        val targetYPx = with(density) { (rowBaseOffsetY + targetLift + fanArchDp).toPx() }
                        val targetRot = if (isRaised) 0f else fanRotation
                        val targetScale = if (isRaised) 1.07f else 1f

                        // Single unified GPU-layer slot interpolator (1 coroutine max per moved card,
                        // 0 coroutines if slot didn't change, 0 recompositions/frame).
                        val slotPose = remember(card.id) {
                            HandSlotPoseInterpolator(targetXPx, targetYPx, targetRot, targetScale)
                        }
                        val slotProgress = remember(card.id) { Animatable(1f) }

                        LaunchedEffect(targetXPx, targetYPx, targetRot, targetScale) {
                            if (slotPose.needsUpdate(targetXPx, targetYPx, targetRot, targetScale)) {
                                slotPose.retarget(
                                    currentT = slotProgress.value,
                                    nx = targetXPx,
                                    ny = targetYPx,
                                    nRot = targetRot,
                                    nScale = targetScale,
                                )
                                slotProgress.snapTo(0f)
                                slotProgress.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMedium,
                                    ),
                                )
                            }
                        }

                        // Synchronous 120Hz finger drag state read ONLY inside graphicsLayer (zero
                        // recompositions and zero coroutine spawns per touch move event).
                        var liveDragXPx by remember(card.id) { mutableFloatStateOf(0f) }
                        var liveDragYPx by remember(card.id) { mutableFloatStateOf(0f) }
                        var isActivelyDragging by remember(card.id) { mutableStateOf(false) }
                        var isLaunchingOut by remember(card.id) { mutableStateOf(false) }
                        val snapBackAnim = remember(card.id) { Animatable(0f) }

                        // Safety auto-recovery if a move is rejected (e.g. online lag / validation error)
                        LaunchedEffect(isLaunchingOut) {
                            if (isLaunchingOut) {
                                delay(420L)
                                isLaunchingOut = false
                                liveDragXPx = 0f
                                liveDragYPx = 0f
                            }
                        }

                        // Keep the coordinator's non-snapshot hand anchor continuously synced to this
                        // card's exact visual center so Play button, Double-Tap, and Swipe all launch
                        // from the exact sub-pixel location of this card.
                        val syncAnchor = {
                            val t = slotProgress.value
                            val curX = slotPose.currentX(t)
                            val curY = slotPose.currentY(t)
                            val curRot = slotPose.currentRot(t)
                            val curScale = slotPose.currentScale(t)
                            flightCoordinator?.updateHandAnchor(
                                cardId = card.id,
                                card = card,
                                rootCenterX = handBoxOrigin.x + curX + cardWPx * 0.5f,
                                rootCenterY = handBoxOrigin.y + (containerHPx - cardHPx * 0.5f) + curY,
                                rotationDeg = curRot,
                                scale = curScale,
                                widthPx = cardWPx,
                                heightPx = cardHPx,
                                isTrump = isTrumpCard,
                                showPointValues = showPointValues,
                            )
                        }
                        DisposableEffect(card.id, flightCoordinator) {
                            onDispose {
                                flightCoordinator?.removeHandAnchor(card.id)
                            }
                        }

                        val latestOnPlayCard by rememberUpdatedState(onPlayCard)
                        val latestOnRaiseCard by rememberUpdatedState(onRaiseCard)
                        val latestOnToggleBury by rememberUpdatedState(onToggleBuryCard)
                        val latestIsRaised by rememberUpdatedState(isRaised)
                        val latestIsBuryMode by rememberUpdatedState(isBuryMode)

                        val commitCardLaunch: (Float, Float, Float, Float, Float, Float) -> Unit =
                            { dragX, dragY, velX, velY, visualRot, visualScale ->
                                syncAnchor()
                                flightCoordinator?.launchCardFromHand(
                                    cardId = card.id,
                                    fallbackCard = card,
                                    extraOffsetXPx = dragX,
                                    extraOffsetYPx = dragY,
                                    rotationOverrideDeg = visualRot,
                                    scaleOverride = visualScale,
                                    velocityXPxPerSec = velX,
                                    velocityYPxPerSec = velY,
                                )
                                if (flightCoordinator != null) {
                                    isLaunchingOut = true
                                }
                                latestOnPlayCard(card.id)
                                latestOnRaiseCard(null)
                            }

                        val swipeModifier = if (!isBuryMode && isLegal && canInteract) {
                            Modifier.pointerInput(card.id, isLegal, canInteract) {
                                val velocityTracker = VelocityTracker()
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    velocityTracker.resetTracking()
                                    velocityTracker.addPosition(down.uptimeMillis, down.position)
                                    var crossedCommitHaptic = false
                                    var activeDrag = false

                                    val slopChange = awaitVerticalTouchSlopOrCancellation(down.id) { change, over ->
                                        change.consume()
                                        activeDrag = true
                                        isActivelyDragging = true
                                        liveDragYPx = over.coerceIn(-maxDragUpPx, maxDragDownPx)
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    }
                                    if (slopChange != null) {
                                        val completed = drag(slopChange.id) { change ->
                                            val delta = change.positionChange()
                                            if (delta != Offset.Zero) {
                                                change.consume()
                                                liveDragYPx = (liveDragYPx + delta.y).coerceIn(-maxDragUpPx, maxDragDownPx)
                                                liveDragXPx = (liveDragXPx + delta.x * 0.48f).coerceIn(-maxDragSidePx, maxDragSidePx)
                                                velocityTracker.addPosition(change.uptimeMillis, change.position)
                                                if (!crossedCommitHaptic && liveDragYPx <= -commitDistPx) {
                                                    crossedCommitHaptic = true
                                                    haptics.cardTap()
                                                } else if (crossedCommitHaptic && liveDragYPx > -commitDistPx * 0.72f) {
                                                    crossedCommitHaptic = false
                                                }
                                            }
                                        }

                                        isActivelyDragging = false
                                        val finalDragX = liveDragXPx
                                        val finalDragY = liveDragYPx
                                        val velocity = velocityTracker.calculateVelocity()
                                        val action = if (completed) {
                                            evaluateCardSwipeRelease(
                                                dragYPx = finalDragY,
                                                velocityYPxPerSec = velocity.y,
                                                density = densityFloat,
                                            )
                                        } else {
                                            CardSwipeReleaseAction.NONE
                                        }

                                        when (action) {
                                            CardSwipeReleaseAction.THROW -> {
                                                if (!crossedCommitHaptic) {
                                                    haptics.cardTap()
                                                }
                                                val t = slotProgress.value
                                                val dragFrac = (finalDragY / -maxDragUpPx).coerceIn(0f, 1f)
                                                val sideRoll = (finalDragX / maxDragSidePx.coerceAtLeast(1f)) * 7.5f
                                                val releaseRot = slotPose.currentRot(t) * (1f - dragFrac * 0.75f) + sideRoll
                                                val releaseScale = slotPose.currentScale(t) * (1f + 0.055f * dragFrac)
                                                val launchVy = velocity.y.coerceAtMost(syntheticTapVelocityY * 0.65f)
                                                commitCardLaunch(
                                                    finalDragX,
                                                    finalDragY,
                                                    velocity.x * 0.45f,
                                                    launchVy,
                                                    releaseRot,
                                                    releaseScale,
                                                )
                                                if (flightCoordinator == null) {
                                                    liveDragXPx = 0f
                                                    liveDragYPx = 0f
                                                }
                                            }
                                            CardSwipeReleaseAction.RAISE -> {
                                                haptics.cardTap()
                                                latestOnRaiseCard(card.id)
                                                coroutineScope.launch {
                                                    snapBackAnim.snapTo(1f)
                                                    snapBackAnim.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                                            stiffness = Spring.StiffnessMediumLow,
                                                        ),
                                                    ) {
                                                        liveDragXPx = finalDragX * value
                                                        liveDragYPx = finalDragY * value
                                                    }
                                                }
                                            }
                                            CardSwipeReleaseAction.NONE -> {
                                                if (activeDrag && (abs(finalDragX) > 0.5f || abs(finalDragY) > 0.5f)) {
                                                    coroutineScope.launch {
                                                        snapBackAnim.snapTo(1f)
                                                        snapBackAnim.animateTo(
                                                            targetValue = 0f,
                                                            animationSpec = spring(
                                                                dampingRatio = Spring.DampingRatioLowBouncy,
                                                                stiffness = Spring.StiffnessMedium,
                                                            ),
                                                        ) {
                                                            liveDragXPx = finalDragX * value
                                                            liveDragYPx = finalDragY * value
                                                        }
                                                    }
                                                } else {
                                                    liveDragXPx = 0f
                                                    liveDragYPx = 0f
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }

                        val cardZOrder = when {
                            isActivelyDragging -> 120f + index
                            isRaised -> 90f + index
                            isTwoRows && rowIndex == 0 -> colIndex.toFloat()
                            isTwoRows -> 30f + colIndex.toFloat()
                            else -> index.toFloat()
                        }

                        val cardInteraction = remember(card.id) { MutableInteractionSource() }

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .zIndex(cardZOrder)
                                .graphicsLayer {
                                    val t = slotProgress.value
                                    val baseX = slotPose.currentX(t)
                                    val baseY = slotPose.currentY(t)
                                    val baseRot = slotPose.currentRot(t)
                                    val baseScale = slotPose.currentScale(t)

                                    // Keep hand anchor hot in root coordinates with zero recomposition
                                    flightCoordinator?.updateHandAnchor(
                                        cardId = card.id,
                                        card = card,
                                        rootCenterX = handBoxOrigin.x + baseX + cardWPx * 0.5f,
                                        rootCenterY = handBoxOrigin.y + (containerHPx - cardHPx * 0.5f) + baseY,
                                        rotationDeg = baseRot,
                                        scale = baseScale,
                                        widthPx = cardWPx,
                                        heightPx = cardHPx,
                                        isTrump = isTrumpCard,
                                        showPointValues = showPointValues,
                                    )

                                    if (isLaunchingOut) {
                                        alpha = 0f
                                        return@graphicsLayer
                                    }

                                    val dragX = liveDragXPx
                                    val dragY = liveDragYPx
                                    val dragFrac = (dragY / -maxDragUpPx).coerceIn(0f, 1f)
                                    val sideRoll = (dragX / maxDragSidePx.coerceAtLeast(1f)) * 7.5f
                                    val dragTiltX = dragFrac * -7.5f
                                    val s = baseScale * (1f + 0.055f * dragFrac)

                                    translationX = baseX + dragX
                                    translationY = baseY + dragY
                                    rotationZ = baseRot * (1f - dragFrac * 0.75f) + sideRoll
                                    rotationX = dragTiltX
                                    cameraDistance = 14f * this.density
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f
                                }
                                .then(swipeModifier)
                                .clickable(
                                    interactionSource = cardInteraction,
                                    indication = null,
                                    enabled = canInteract && isLegal && !isLaunchingOut,
                                    role = Role.Button,
                                ) {
                                    haptics.cardTap()
                                    if (latestIsBuryMode) {
                                        latestOnToggleBury(card.id)
                                    } else if (latestIsRaised) {
                                        val t = slotProgress.value
                                        commitCardLaunch(
                                            0f,
                                            0f,
                                            0f,
                                            syntheticTapVelocityY,
                                            slotPose.currentRot(t),
                                            slotPose.currentScale(t),
                                        )
                                    } else {
                                        latestOnRaiseCard(card.id)
                                    }
                                }
                                .testTag("shelem_hand_card_${card.id}"),
                        ) {
                            ShelemPlayingCard(
                                card = card,
                                deckSkin = deckSkin,
                                isPersian = isPersian,
                                width = cardWidth,
                                height = cardHeight,
                                isTrump = isTrumpCard,
                                isHighlighted = isRaised,
                                isPlayableReady = isPlayableReady && hasSubsetFilter,
                                isSelectedForBury = isSelectedBury,
                                isWidowPicked = isWidowPicked,
                                isDimmed = canInteract && !isLegal,
                                compact = isTwoRows && cardWidth < 64.dp,
                                showPointValues = showPointValues,
                                isOriginHighlighted = card.id in originHighlightedIds,
                                originBadgeLabel = originBadgeLabel,
                                originAccentColor = originAccentColor,
                                inFlight = isActivelyDragging,
                            )

                            if (isWidowPicked) {
                                // Small widow badge: these cards joined the hand from the dealt widow.
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = ShelemPalette.FiligreeGoldBright,
                                    border = BorderStroke(0.7.dp, ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.65f)),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .offset(x = 3.dp, y = (-5).dp)
                                        .testTag("shelem_widow_badge_${card.id}"),
                                ) {
                                    Text(
                                        text = if (isPersian) "ز" else "W",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = if (isTwoRows) 8.sp else 9.sp,
                                            fontWeight = FontWeight.Black,
                                        ),
                                        color = ShelemPalette.EmeraldFeltShadow,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 0.5.dp),
                                    )
                                }
                            }

                            if (isRaised && !isActivelyDragging && !isLaunchingOut) {
                                val bobTransition = rememberInfiniteTransition(label = "raised_chevron_bob_${card.id}")
                                val bobYState = bobTransition.animateFloat(
                                    initialValue = with(density) { (-10).dp.toPx() },
                                    targetValue = with(density) { (-14.5).dp.toPx() },
                                    animationSpec = infiniteRepeatable(
                                        animation = tween(560, easing = FastOutSlowInEasing),
                                        repeatMode = RepeatMode.Reverse,
                                    ),
                                    label = "raised_chevron_y_${card.id}",
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = ShelemPalette.LegalGlowGold,
                                    border = BorderStroke(1.dp, ShelemPalette.EmeraldFeltShadow.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .graphicsLayer { translationY = bobYState.value }
                                        .size(20.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowUp,
                                            contentDescription = null,
                                            tint = ShelemPalette.EmeraldFeltShadow,
                                            modifier = Modifier.size(16.dp),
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
