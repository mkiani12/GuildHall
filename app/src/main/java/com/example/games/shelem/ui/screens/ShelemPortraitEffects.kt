package com.example.games.shelem.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemLogEntry
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.model.ShelemTrick
import com.example.games.shelem.ui.components.ShelemCardFace
import com.example.games.shelem.ui.components.ShelemCinemaDealOverlay
import com.example.games.shelem.ui.components.ShelemCinemaFlight
import com.example.games.shelem.ui.components.ShelemCinemaFlightMath
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemMajlisColor
import com.example.games.shelem.ui.theme.ShelemMajlisMotion
import com.example.games.shelem.ui.theme.ShelemMajlisType

/*
 * Portrait stage plumbing for the Shelem match.
 *
 * This file holds the UI-owned pieces the match screen composes:
 *  - the runtime portrait lock and its restore path;
 *  - the 390x844 geometry table (pure fractions, no Compose layout math);
 *  - the block-deal plan (one flight per seat, counter-clockwise, then widow);
 *  - log cues (play/gather/bid) derived from real state entries;
 *  - measured root anchors and the flight overlay.
 *
 * Motion vocabulary (shared with ShelemCinemaComponents.kt): Flight, Stamp,
 * Gather, Count, Sweep, Pulse, Unfurl. One animation clock per gesture: the
 * deal is one Animatable 0..1, the gather one 0..1, and every face flight and
 * bid token one 0..1.
 */

// ---------------------------------------------------------------------------
// Portrait geometry
// ---------------------------------------------------------------------------

/** A seat plaque or slot rectangle expressed as fractions of the stage. */
@Immutable
internal data class ShelemFractionBox(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
    val centerX: Float get() = (left + right) / 2f
    val centerY: Float get() = (top + bottom) / 2f
}

/**
 * One viewer-relative seat. [relative] 0 is the viewer (no plaque, identity
 * lives in the hand shelf), 1 is the next counter-clockwise seat on the right.
 */
@Immutable
internal data class ShelemSeatPlacement(
    val seat: Int,
    val relative: Int,
    val plaque: ShelemFractionBox?,
    val slotX: Float,
    val slotY: Float,
    val compact: Boolean,
    val isViewer: Boolean,
)

/**
 * Seat rings for 3/4/5 players, in the viewer's counter-clockwise order.
 *
 * The vertical extents deliberately differ from the design note where a
 * literal reading would collide with the slot in front of the plaque: the
 * four-player north plaque stops at 0.205 and the north slot sits at 0.32, so
 * the card never covers the register. The four-player side plaques stop at
 * 0.423 and the five-player mid plaques at 0.50, which keeps the full 82dp
 * card (and its 6dp winner crown overhang) below the opaque parchment. The
 * slot centres stay at 0.55 / 0.62, clear of the 0.32 top slots and the
 * viewer slot at 0.86 on both the 452dp and 384dp/360dp stages.
 */
internal fun shelemSeatPlacements(
    seatCount: Int,
    viewerSeat: Int,
): List<ShelemSeatPlacement> {
    val safeCount = seatCount.coerceAtLeast(1)
    val viewer = ((viewerSeat % safeCount) + safeCount) % safeCount
    return (0 until safeCount).map { seat ->
        val relative = (seat - viewer + safeCount) % safeCount
        when (safeCount) {
            3 -> when (relative) {
                1 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.605f, 0.015f, 0.985f, 0.225f),
                    slotX = 0.68f,
                    slotY = 0.42f,
                    compact = true,
                    isViewer = false,
                )
                2 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.015f, 0.015f, 0.395f, 0.225f),
                    slotX = 0.32f,
                    slotY = 0.42f,
                    compact = true,
                    isViewer = false,
                )
                else -> viewerPlacement(seat, relative)
            }

            5 -> when (relative) {
                1 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.710f, 0.240f, 0.990f, 0.50f),
                    slotX = 0.62f,
                    slotY = 0.62f,
                    compact = true,
                    isViewer = false,
                )
                2 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.665f, 0.010f, 0.990f, 0.225f),
                    slotX = 0.62f,
                    slotY = 0.35f,
                    compact = true,
                    isViewer = false,
                )
                3 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.010f, 0.010f, 0.335f, 0.225f),
                    slotX = 0.38f,
                    slotY = 0.35f,
                    compact = true,
                    isViewer = false,
                )
                4 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.010f, 0.240f, 0.290f, 0.50f),
                    slotX = 0.38f,
                    slotY = 0.62f,
                    compact = true,
                    isViewer = false,
                )
                else -> viewerPlacement(seat, relative)
            }

            else -> when (relative) {
                1 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.705f, 0.215f, 0.990f, 0.438f),
                    slotX = 0.62f,
                    slotY = 0.55f,
                    compact = true,
                    isViewer = false,
                )
                2 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.285f, 0.015f, 0.715f, 0.205f),
                    slotX = 0.50f,
                    slotY = 0.32f,
                    compact = true,
                    isViewer = false,
                )
                3 -> ShelemSeatPlacement(
                    seat = seat,
                    relative = relative,
                    plaque = ShelemFractionBox(0.010f, 0.215f, 0.295f, 0.438f),
                    slotX = 0.38f,
                    slotY = 0.55f,
                    compact = true,
                    isViewer = false,
                )
                else -> viewerPlacement(seat, relative)
            }
        }
    }.sortedBy { it.seat }
}

private fun viewerPlacement(seat: Int, relative: Int) = ShelemSeatPlacement(
    seat = seat,
    relative = relative,
    plaque = null,
    slotX = 0.50f,
    slotY = 0.86f,
    compact = false,
    isViewer = true,
)

/** Trump rosette ring: top-right in 4p, top-centre in 3p/5p. */
internal fun shelemTrumpBox(seatCount: Int): ShelemFractionBox =
    if (seatCount == 4) {
        ShelemFractionBox(0.83f, 0.015f, 0.97f, 0.155f)
    } else {
        ShelemFractionBox(0.43f, 0.015f, 0.57f, 0.155f)
    }

/** Widow rail at the table's outer corner, only while the widow is on the table. */
internal val ShelemWidowBox = ShelemFractionBox(0.02f, 0.845f, 0.145f, 0.965f)

/**
 * The trick the seat slots should show between plays.
 *
 * The engine resolves a trick by clearing `currentTrick` and leaving the
 * completed plays in `lastTrick` (ShelemEngine.kt:788-803). The stage keeps
 * that settled trick on the seats while the table waits for the next lead, so
 * the fourth card (and the winning crown) is visible for reduced-motion users
 * who skip the gather cue, and remains visible after the 660ms gather. The
 * live current trick, or an active gather, always owns the slots first.
 */
internal fun shelemSettledTrick(
    state: ShelemMatchState,
    gatherActive: Boolean,
): ShelemTrick? {
    if (state.phase != ShelemPhase.PLAYING) return null
    if (state.currentTrick != null) return null
    if (gatherActive) return null
    return state.lastTrick
}

// ---------------------------------------------------------------------------
// Vertical budget
// ---------------------------------------------------------------------------

/**
 * Fixed vertical bands for the portrait match. [compact] is true below 760dp.
 * The top bar stays 44dp even when compact because every icon is a 44dp target.
 *
 * 390x844 4p: 44 + 72 + 96 + 148 + 12 + 20 gaps = 392, stage 452.
 * 390x844 3p/5p: 44 + 94 + 18 + 96 + 148 + 12 + 20 = 432, stage 412.
 * 390x720 5p: 44 + 84 + 18 + 84 + 120 + 0 + 10 = 360, stage 360.
 */
@Immutable
internal data class ShelemPortraitBudget(
    val topBar: Dp,
    val ribbon: Dp,
    val standings: Dp,
    val console: Dp,
    val hand: Dp,
    val leader: Dp,
    val gap: Dp,
) {
    val fixedHeight: Dp
        get() = topBar + ribbon + standings + console + hand + leader + gap * 5
}

internal fun shelemPortraitBudget(
    seatCount: Int,
    individualScores: Boolean,
    compact: Boolean,
): ShelemPortraitBudget {
    val fourPlayer = seatCount == 4
    val tight = compact && !fourPlayer
    return ShelemPortraitBudget(
        topBar = 44.dp,
        ribbon = when {
            fourPlayer && compact -> 64.dp
            fourPlayer -> 72.dp
            compact -> 84.dp
            else -> 94.dp
        },
        standings = if (individualScores) 18.dp else 0.dp,
        console = if (compact) 84.dp else 96.dp,
        hand = when {
            !compact -> 148.dp
            fourPlayer -> 124.dp
            else -> 120.dp
        },
        leader = when {
            tight -> 0.dp
            compact -> 10.dp
            else -> 12.dp
        },
        gap = if (compact) 2.dp else 4.dp,
    )
}

/** Pure fan geometry: card width, step, natural width and scroll decision. */
@Immutable
internal data class ShelemFanMetrics(
    val cardWidth: Dp,
    val step: Dp,
    val naturalWidth: Dp,
    val scrollable: Boolean,
)

/**
 * Fan sizing for the 148dp/120dp hand shelf: 64dp cards up to 12, 58dp up to
 * 15, 54dp above; a 26dp minimum step. Twelve cards fit a 374dp viewport,
 * sixteen scroll with 18dp end padding.
 */
internal fun shelemFanMetrics(
    count: Int,
    viewport: Dp,
    compact: Boolean,
): ShelemFanMetrics {
    if (count <= 0) {
        return ShelemFanMetrics(0.dp, 0.dp, 0.dp, scrollable = false)
    }
    val cardWidth = if (compact) {
        when {
            count <= 12 -> 58.dp
            count <= 15 -> 52.dp
            else -> 48.dp
        }
    } else {
        when {
            count <= 12 -> 64.dp
            count <= 15 -> 58.dp
            else -> 54.dp
        }
    }
    val step = if (count <= 1) {
        0.dp
    } else {
        maxOf(
            26.dp,
            minOf(
                cardWidth * 0.62f,
                (viewport - cardWidth - 2.dp) / (count - 1).toFloat(),
            ),
        )
    }
    val natural = cardWidth + step * (count - 1)
    return ShelemFanMetrics(
        cardWidth = cardWidth,
        step = step,
        naturalWidth = natural,
        scrollable = natural > viewport,
    )
}

// ---------------------------------------------------------------------------
// Block deal
// ---------------------------------------------------------------------------

/**
 * Emitted by the host ViewModel when a fresh hand is installed. The match
 * screen also has a state-derived fallback, so the parameter is optional and
 * the screen still deals correctly when the flow is not wired.
 */
@Immutable
data class ShelemDealEvent(
    val token: String,
    val seatCount: Int,
    val dealerSeat: Int,
    val startSeat: Int = if (seatCount > 0) (dealerSeat + 1) % seatCount else 0,
    val cardsPerPlayer: Int = 0,
    val widowSize: Int = 0,
)

/** One block flight: a whole hand (or the widow) delivered in one gesture. */
@Immutable
internal data class ShelemDealStep(
    val index: Int,
    val seat: Int?,
    val count: Int,
    val startMs: Int,
    val blockMs: Int,
    val isWidow: Boolean,
)

@Immutable
internal data class ShelemDealPlan(
    val token: String,
    val seatCount: Int,
    val startSeat: Int,
    val viewerSeat: Int?,
    val steps: List<ShelemDealStep>,
    val staggerMs: Int,
    val blockMs: Int,
    val totalMs: Int,
    val localRevealAtMs: Int,
) {
    fun stepForSeat(seat: Int): ShelemDealStep? =
        steps.firstOrNull { !it.isWidow && it.seat == seat }

    fun seatLanded(seat: Int, elapsedMs: Float): Boolean {
        val step = stepForSeat(seat) ?: return true
        return elapsedMs >= (step.startMs + step.blockMs).toFloat()
    }

    /** 0 at the landing instant, 1 after the 300ms flash window, null outside it. */
    fun landingWindow(seat: Int, elapsedMs: Float): Float? {
        val step = stepForSeat(seat) ?: return null
        val landedAt = (step.startMs + step.blockMs).toFloat()
        if (elapsedMs < landedAt) return null
        val t = (elapsedMs - landedAt) / 300f
        return if (t <= 1f) t else null
    }

    val elapsedAtEnd: Float
        get() = totalMs.toFloat()
}

/**
 * The engine deals round-robin, but the stage delivers each player's whole
 * block: start left of the dealer, then counter-clockwise, then the widow.
 */
internal fun shelemDealPlan(
    token: String,
    dealerSeat: Int,
    seatCount: Int,
    viewerSeat: Int?,
    rules: ShelemRules,
    startSeatOverride: Int? = null,
): ShelemDealPlan {
    val safeCount = seatCount.coerceAtLeast(1)
    val startSeat = startSeatOverride ?: ((dealerSeat + 1) % safeCount)
    val stagger = ShelemMajlisMotion.dealStaggerMs(safeCount)
    val block = ShelemMajlisMotion.DealBlockMs
    val steps = buildList {
        repeat(safeCount) { index ->
            val seat = (startSeat + index) % safeCount
            add(
                ShelemDealStep(
                    index = index,
                    seat = seat,
                    count = rules.cardsPerPlayer,
                    startMs = index * stagger,
                    blockMs = block,
                    isWidow = false,
                ),
            )
        }
        if (rules.widowSize > 0) {
            add(
                ShelemDealStep(
                    index = safeCount,
                    seat = null,
                    count = rules.widowSize,
                    startMs = safeCount * stagger,
                    blockMs = block,
                    isWidow = true,
                ),
            )
        }
    }
    val total = safeCount * stagger + block + if (rules.widowSize > 0) stagger else 0
    val localIndex = if (viewerSeat != null) {
        steps.indexOfFirst { !it.isWidow && it.seat == viewerSeat }
    } else {
        -1
    }
    val localReveal = if (localIndex >= 0) {
        ShelemMajlisMotion.handRevealDelayMs(localIndex, safeCount)
    } else {
        Int.MAX_VALUE
    }
    return ShelemDealPlan(
        token = token,
        seatCount = safeCount,
        startSeat = startSeat,
        viewerSeat = viewerSeat,
        steps = steps,
        staggerMs = stagger,
        blockMs = block,
        totalMs = total,
        localRevealAtMs = localReveal,
    )
}

// ---------------------------------------------------------------------------
// Log cues
// ---------------------------------------------------------------------------

/** Presentational cues derived from new state.log entries only. */
internal sealed interface ShelemLogCue {
    val id: String

    data class CardPlayed(
        override val id: String,
        val seat: Int,
        val card: ShelemCard,
    ) : ShelemLogCue

    data class TrickWon(
        override val id: String,
        val seat: Int,
        val amount: Int,
    ) : ShelemLogCue

    data class BidPlaced(
        override val id: String,
        val seat: Int,
        val amount: Int,
    ) : ShelemLogCue

    data class Passed(
        override val id: String,
        val seat: Int,
    ) : ShelemLogCue
}

/** Turns the new tail of the log into motion cues; unknown kinds are ignored. */
internal fun shelemLogCues(entries: List<ShelemLogEntry>): List<ShelemLogCue> =
    entries.mapNotNull { entry ->
        when (entry.kind) {
            ShelemLogKind.CARD_PLAYED -> {
                val seat = entry.seat
                val card = ShelemCard.fromId(entry.cardId)
                if (seat != null && card != null) {
                    ShelemLogCue.CardPlayed(entry.id, seat, card)
                } else {
                    null
                }
            }
            ShelemLogKind.TRICK_WON -> {
                val seat = entry.seat
                if (seat != null) {
                    ShelemLogCue.TrickWon(entry.id, seat, entry.amount ?: 0)
                } else {
                    null
                }
            }
            ShelemLogKind.BID -> {
                val seat = entry.seat
                val amount = entry.amount
                if (seat != null && amount != null) {
                    ShelemLogCue.BidPlaced(entry.id, seat, amount)
                } else {
                    null
                }
            }
            ShelemLogKind.PASS -> {
                val seat = entry.seat
                if (seat != null) ShelemLogCue.Passed(entry.id, seat) else null
            }
            else -> null
        }
    }

// ---------------------------------------------------------------------------
// Measured anchors
// ---------------------------------------------------------------------------

/**
 * Root-coordinate anchors for flights. Static surfaces are snapshot state (so
 * a late layout pass redraws the overlay); hand cards use a plain map because
 * their rects are read once when a play starts and must not cause recomposition
 * loops while the fan unfurls.
 */
@Stable
internal class ShelemAnchors {
    val static = mutableStateMapOf<String, Rect>()
    private val handRects = HashMap<String, Rect>()

    fun putStatic(key: String, rect: Rect) {
        if (static[key] != rect) static[key] = rect
    }

    fun putHand(cardId: String, rect: Rect) {
        handRects[cardId] = rect
    }

    fun staticRect(key: String): Rect? = static[key]

    fun handRect(cardId: String): Rect? = handRects[cardId]
}

@Composable
internal fun rememberShelemAnchors(): ShelemAnchors = remember { ShelemAnchors() }

internal fun Modifier.shelemAnchor(key: String, anchors: ShelemAnchors): Modifier =
    onGloballyPositioned { coordinates ->
        anchors.putStatic(key, coordinates.boundsInRoot())
    }

internal fun Modifier.shelemHandAnchor(cardId: String, anchors: ShelemAnchors): Modifier =
    onGloballyPositioned { coordinates ->
        anchors.putHand(cardId, coordinates.boundsInRoot())
    }

// ---------------------------------------------------------------------------
// Motion state and overlay
// ---------------------------------------------------------------------------

@Immutable
internal data class ShelemFaceFlight(
    val id: String,
    val card: ShelemCard,
    val seat: Int,
    val from: Rect?,
    val fromSeat: Int,
    val durationMs: Int,
)

@Immutable
internal data class ShelemTrickGather(
    val id: String,
    val trick: ShelemTrick,
    val winnerSeat: Int,
)

@Immutable
internal data class ShelemBidCue(
    val id: String,
    val seat: Int,
    val amount: Int,
    val isPass: Boolean,
)

internal typealias ShelemFloatAnimation = Animatable<Float, AnimationVector1D>

@Stable
internal class ShelemMatchMotion {
    var dealPlan by mutableStateOf<ShelemDealPlan?>(null)
    var faceFlights by mutableStateOf<List<ShelemFaceFlight>>(emptyList())
    var gather by mutableStateOf<ShelemTrickGather?>(null)
    var bidCue by mutableStateOf<ShelemBidCue?>(null)
    var flyingCardIds by mutableStateOf<Set<String>>(emptySet())
}

@Composable
internal fun rememberShelemMatchMotion(): ShelemMatchMotion = remember { ShelemMatchMotion() }

/**
 * Decorative flight layer. It is a root-size sibling above the stage, draws
 * every block/card/token in root coordinates and never takes pointer input.
 */
@Composable
internal fun ShelemMatchMotionOverlay(
    motion: ShelemMatchMotion,
    dealPlan: ShelemDealPlan?,
    dealProgress: ShelemFloatAnimation,
    anchors: ShelemAnchors,
    placements: List<ShelemSeatPlacement>,
    skin: ShelemDeckSkin,
    isPersian: Boolean,
    passLabel: String,
    formatAmount: (Int) -> String,
    modifier: Modifier = Modifier,
) {
    val hasWork = dealPlan != null || motion.faceFlights.isNotEmpty() || motion.bidCue != null
    if (!hasWork) return
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .clearAndSetSemantics { },
    ) {
        val density = LocalDensity.current
        val rootW = constraints.maxWidth.toFloat()
        val rootH = constraints.maxHeight.toFloat()
        if (rootW <= 0f || rootH <= 0f) return@BoxWithConstraints

        fun toFraction(rect: Rect): Offset =
            Offset(rect.center.x / rootW, rect.center.y / rootH)

        val stageRect = anchors.staticRect("stage")

        fun stageFraction(fx: Float, fy: Float): Offset {
            val rect = stageRect ?: return Offset(fx, fy)
            return Offset(
                (rect.left + rect.width * fx) / rootW,
                (rect.top + rect.height * fy) / rootH,
            )
        }

        fun slotFraction(seat: Int): Offset {
            anchors.staticRect("slot:$seat")?.let { return toFraction(it) }
            val placement = placements.firstOrNull { it.seat == seat }
                ?: return Offset(0.5f, 0.5f)
            return stageFraction(placement.slotX, placement.slotY)
        }

        fun seatFraction(seat: Int): Offset {
            anchors.staticRect("seat:$seat")?.let { return toFraction(it) }
            val placement = placements.firstOrNull { it.seat == seat }
                ?: return Offset(0.5f, 0.5f)
            val box = placement.plaque
            return if (box != null) {
                stageFraction(box.centerX, box.centerY)
            } else {
                stageFraction(placement.slotX, placement.slotY)
            }
        }

        val stockFraction = anchors.staticRect("stock")?.let { toFraction(it) }
            ?: stageFraction(0.5f, 0.5f)
        val widowFraction = anchors.staticRect("widow")?.let { toFraction(it) }
            ?: stageFraction(ShelemWidowBox.centerX, ShelemWidowBox.centerY)
        val handFraction = anchors.staticRect("handShelf")?.let { toFraction(it) }
            ?: Offset(0.5f, 0.975f)
        val scoreFraction = anchors.staticRect("score")?.let { toFraction(it) }
            ?: Offset(0.5f, 0.10f)

        // Deal: every block starts on its own stagger slot; only the active
        // 230ms window draws a flight, so the table reads as one continuous deal.
        val plan = dealPlan
        if (plan != null) {
            val elapsed = dealProgress.value.coerceIn(0f, 1f) * plan.totalMs
            val flights = buildList {
                plan.steps.forEach { step ->
                    val progress = ShelemCinemaFlightMath.blockProgress(
                        elapsedMs = elapsed.toLong(),
                        index = step.index,
                        staggerMs = plan.staggerMs,
                        blockMs = step.blockMs,
                    )
                    if (progress > 0f && progress < 1f) {
                        val eased = ShelemMajlisMotion.FlightEasing.transform(progress)
                        val target = when {
                            step.isWidow -> widowFraction
                            step.seat == plan.viewerSeat -> handFraction
                            step.seat != null -> seatFraction(step.seat)
                            else -> Offset(0.5f, 0.5f)
                        }
                        add(
                            ShelemCinemaFlight(
                                id = "${plan.token}:${step.index}",
                                from = stockFraction,
                                to = target,
                                progress = eased,
                                count = step.count,
                                rotationDegrees = if (step.index % 2 == 0) -1.4f else 1.4f,
                            ),
                        )
                    }
                }
            }
            if (flights.isNotEmpty()) {
                ShelemCinemaDealOverlay(
                    flights = flights,
                    skin = skin,
                    cardWidth = 24.dp,
                    arcLift = 30.dp,
                )
            }
        }

        // Played card Flight from its source (hand shelf or seat plaque) to the
        // owner's slot. One clock per play.
        motion.faceFlights.forEach { flight ->
            key(flight.id) {
                val clock = remember(flight.id) { Animatable(0f) }
                LaunchedEffect(flight.id) {
                    clock.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = flight.durationMs,
                            easing = ShelemMajlisMotion.FlightEasing,
                        ),
                    )
                }
                val progress = clock.value
                if (progress > 0f && progress < 1f) {
                    val from = flight.from?.let { toFraction(it) }
                        ?: seatFraction(flight.fromSeat)
                    val to = slotFraction(flight.seat)
                    val position = ShelemCinemaFlightMath.position(
                        from = from,
                        to = to,
                        progress = progress,
                        arcLift = 0.05f,
                    )
                    val cardWidth = 56.dp
                    val x = with(density) { (position.x * rootW).toDp() } - cardWidth / 2
                    val y = with(density) { (position.y * rootH).toDp() } - 41.dp
                    Box(
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .width(cardWidth)
                            .rotate(-3f + 6f * progress)
                            .graphicsLayer {
                                val scale = 1f + 0.12f * (1f - progress)
                                scaleX = scale
                                scaleY = scale
                            },
                    ) {
                        ShelemCardFace(
                            card = flight.card,
                            skin = skin,
                            isPersian = isPersian,
                            modifier = Modifier.fillMaxWidth(),
                            showPointBadge = false,
                        )
                    }
                }
            }
        }

        // Bid token Flight from the bidder's plaque to the score ribbon.
        motion.bidCue?.let { cue ->
            key(cue.id) {
                val clock = remember(cue.id) { Animatable(0f) }
                LaunchedEffect(cue.id) {
                    clock.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(560, easing = ShelemMajlisMotion.FlightEasing),
                    )
                }
                val progress = clock.value
                if (progress > 0f && progress < 1f) {
                    val from = seatFraction(cue.seat)
                    val to = scoreFraction
                    val position = ShelemCinemaFlightMath.position(
                        from = from,
                        to = to,
                        progress = progress,
                        arcLift = 0.06f,
                    )
                    val chipWidth = 46.dp
                    val chipHeight = 20.dp
                    val x = with(density) { (position.x * rootW).toDp() } - chipWidth / 2
                    val y = with(density) { (position.y * rootH).toDp() } - chipHeight / 2
                    Box(
                        modifier = Modifier
                            .offset(x = x, y = y)
                            .size(chipWidth, chipHeight)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ShelemMajlisColor.ParchmentHi)
                            .border(0.8.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (cue.isPass) passLabel else formatAmount(cue.amount),
                            color = ShelemMajlisColor.Ink,
                            style = ShelemMajlisType.leader(
                                ShelemMajlisColor.Ink,
                                7.sp,
                                0.08.em,
                                FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Vector suit sigil
// ---------------------------------------------------------------------------

/** Hand-drawn suit mark; never a font dingbat or emoji. */
@Composable
internal fun ShelemSuitSigil(
    suit: ShelemSuit?,
    modifier: Modifier = Modifier,
    color: Color? = null,
) {
    val resolved = color ?: when (suit) {
        ShelemSuit.HEARTS, ShelemSuit.DIAMONDS -> ShelemMajlisColor.Crimson
        ShelemSuit.CLUBS, ShelemSuit.SPADES -> ShelemMajlisColor.Ink
        null -> ShelemMajlisColor.InkSoft
    }
    Canvas(modifier) {
        drawSuitGlyph(suit, resolved)
    }
}

private fun DrawScope.drawSuitGlyph(suit: ShelemSuit?, color: Color) {
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return
    when (suit) {
        ShelemSuit.HEARTS -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.93f)
                cubicTo(w * 0.08f, h * 0.58f, w * 0.04f, h * 0.18f, w * 0.30f, h * 0.14f)
                cubicTo(w * 0.43f, h * 0.11f, w * 0.50f, h * 0.25f, w * 0.50f, h * 0.34f)
                cubicTo(w * 0.50f, h * 0.25f, w * 0.57f, h * 0.11f, w * 0.70f, h * 0.14f)
                cubicTo(w * 0.96f, h * 0.18f, w * 0.92f, h * 0.58f, w * 0.50f, h * 0.93f)
                close()
            }
            drawPath(path, color)
        }

        ShelemSuit.DIAMONDS -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.04f)
                lineTo(w * 0.94f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.96f)
                lineTo(w * 0.06f, h * 0.5f)
                close()
            }
            drawPath(path, color)
        }

        ShelemSuit.CLUBS -> {
            drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.5f, h * 0.25f))
            drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.29f, h * 0.50f))
            drawCircle(color, radius = w * 0.17f, center = Offset(w * 0.71f, h * 0.50f))
            val stem = Path().apply {
                moveTo(w * 0.40f, h * 0.52f)
                lineTo(w * 0.60f, h * 0.52f)
                lineTo(w * 0.68f, h * 0.93f)
                lineTo(w * 0.32f, h * 0.93f)
                close()
            }
            drawPath(stem, color)
        }

        ShelemSuit.SPADES -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.06f)
                cubicTo(w * 0.92f, h * 0.42f, w * 0.96f, h * 0.82f, w * 0.70f, h * 0.86f)
                cubicTo(w * 0.57f, h * 0.89f, w * 0.50f, h * 0.75f, w * 0.50f, h * 0.66f)
                cubicTo(w * 0.50f, h * 0.75f, w * 0.43f, h * 0.89f, w * 0.30f, h * 0.86f)
                cubicTo(w * 0.04f, h * 0.82f, w * 0.08f, h * 0.42f, w * 0.5f, h * 0.06f)
                close()
            }
            drawPath(path, color)
            val stem = Path().apply {
                moveTo(w * 0.42f, h * 0.58f)
                lineTo(w * 0.58f, h * 0.58f)
                lineTo(w * 0.66f, h * 0.93f)
                lineTo(w * 0.34f, h * 0.93f)
                close()
            }
            drawPath(stem, color)
        }

        null -> {
            val path = Path().apply {
                moveTo(w * 0.5f, h * 0.08f)
                lineTo(w * 0.92f, h * 0.5f)
                lineTo(w * 0.5f, h * 0.92f)
                lineTo(w * 0.08f, h * 0.5f)
                close()
            }
            drawPath(path, color, style = Stroke(width = w * 0.07f))
        }
    }
}
