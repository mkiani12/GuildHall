package com.example.games.shelem.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.multiplayer.nearby.NearbyConnectionUiState
import com.example.core.multiplayer.nearby.NearbyRole
import com.example.core.ui.GameImmersiveFullscreenEffect
import com.example.games.shelem.engine.ShelemAction
import com.example.games.shelem.engine.ShelemEngine
import com.example.games.shelem.model.ShelemBiddingRules
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemLogEntry
import com.example.games.shelem.model.ShelemLogKind
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPenaltyGuide
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRoundSummary
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSideRole
import com.example.games.shelem.model.ShelemSideStanding
import com.example.games.shelem.model.ShelemSuit
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.components.ShelemCardBack
import com.example.games.shelem.ui.components.ShelemCardFace
import com.example.games.shelem.ui.components.ShelemCarpetBackdrop
import com.example.games.shelem.ui.components.ShelemCinemaArmedRule
import com.example.games.shelem.ui.components.ShelemCinemaBidStepper
import com.example.games.shelem.ui.components.ShelemCinemaBilingual
import com.example.games.shelem.ui.components.ShelemCinemaConfirmBidButton
import com.example.games.shelem.ui.components.ShelemCinemaDiamond
import com.example.games.shelem.ui.components.ShelemCinemaFlightStack
import com.example.games.shelem.ui.components.ShelemCinemaGhostButton
import com.example.games.shelem.ui.components.ShelemCinemaHairline
import com.example.games.shelem.ui.components.ShelemCinemaLamp
import com.example.games.shelem.ui.components.ShelemCinemaManuscriptPanel
import com.example.games.shelem.ui.components.ShelemCinemaPenalty
import com.example.games.shelem.ui.components.ShelemCinemaPenaltyBand
import com.example.games.shelem.ui.components.ShelemCinemaScoreDuel
import com.example.games.shelem.ui.components.ShelemCinemaScoreSide
import com.example.games.shelem.ui.components.ShelemCinemaSeatFrame
import com.example.games.shelem.ui.components.ShelemCinemaSeatSlot
import com.example.games.shelem.ui.components.ShelemCinemaSeatStat
import com.example.games.shelem.ui.components.ShelemCinemaStanding
import com.example.games.shelem.ui.components.ShelemCinemaStandingsStrip
import com.example.games.shelem.ui.components.ShelemCinemaStockPile
import com.example.games.shelem.ui.components.ShelemDesignStudioDialog
import com.example.games.shelem.ui.components.ShelemErrorBanner
import com.example.games.shelem.ui.components.ShelemFeltTable
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemMajlisColor
import com.example.games.shelem.ui.theme.ShelemMajlisMotion
import com.example.games.shelem.ui.theme.ShelemMajlisShape
import com.example.games.shelem.ui.theme.ShelemMajlisType
import com.example.games.shelem.ui.theme.ShelemTableTheme
import com.example.games.shelem.viewmodel.ShelemUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Process-level exactly-once memory for the block deal. It stops a replay when
 * the match screen is left and re-entered during the opening auction, where the
 * persisted log and the `rememberSaveable` token would otherwise be fresh.
 * A process death clears it; a saved match resumed while still in the opening
 * auction can then run the state-derived fallback once (the documented
 * opening-auction resume limitation). Constructors that install a fresh hand
 * emit through `dealEvents`, and that path is deduped by the same tokens.
 */
private object ShelemDealMemory {
    private val tokens = LinkedHashSet<String>()

    fun has(token: String): Boolean = token in tokens

    fun mark(token: String) {
        if (token.isBlank()) return
        tokens += token
        while (tokens.size > 64) {
            val oldest = tokens.firstOrNull() ?: break
            tokens.remove(oldest)
        }
    }
}

// ---------------------------------------------------------------------------
// Runtime portrait lock
// ---------------------------------------------------------------------------

/**
 * SENSOR_PORTRAIT (not PORTRAIT) so the player can flip 180 degrees, and the
 * previous requested orientation is restored on every dispose path: Back,
 * Leave, match-over and an online room removal all leave the composition.
 */
@Composable
private fun ShelemPortraitOrientationEffect() {
    val context = LocalContext.current
    DisposableEffect(context) {
        val activity = context.shelemActivity()
        val previous = activity?.requestedOrientation ?: ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        onDispose {
            activity?.requestedOrientation = previous
        }
    }
}

private tailrec fun Context.shelemActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.shelemActivity()
    else -> null
}


/**
 * Portrait Shelem match.
 *
 * Layout grammar: a dark Cinema Majlis stage (ebony proscenium, teal carpet,
 * brass camera gate) carrying parchment Illuminated Court information leaves:
 * the two-sided score ribbon, arch seat plaques, the ruled phase console and
 * the hand identity strip. Played cards live in a slot in front of the player
 * who played them; there is no centre trick cluster and no vertical scroll.
 *
 * Animation is UI-owned and never gates dispatch:
 *  - one Animatable clock for the block deal (every seat's whole hand, CCW,
 *    then the widow);
 *  - one clock per played card flight and per bid token;
 *  - one clock for the trick gather;
 *  - the score ribbon counts and sweeps on its own shared clock.
 */
@Composable
fun ShelemMatchWorkspaceScreen(
    uiState: ShelemUiState,
    onDispatch: (ShelemAction) -> Unit,
    onDismissPrivacyCurtain: () -> Unit,
    onExit: () -> Unit,
    onNewMatch: () -> Unit,
    onDeckSkinChange: (ShelemDeckSkin) -> Unit,
    onTableThemeChange: (ShelemTableTheme) -> Unit,
    onClearError: () -> Unit = {},
    nearbyState: NearbyConnectionUiState? = null,
    onReconnectNearby: () -> Unit = {},
    isAuthoritativeHost: Boolean = true,
    dealEvents: Flow<ShelemDealEvent> = emptyFlow(),
) {
    ShelemPortraitOrientationEffect()
    GameImmersiveFullscreenEffect()

    val appStrings = LocalAppStrings.current
    val strings = remember(appStrings.isPersian) { ShelemStringBundle(appStrings.isPersian) }
    val state = uiState.matchState
    if (state == null) {
        ShelemMatchClosedScreen(
            strings = strings,
            deckSkin = uiState.deckSkin,
            tableTheme = uiState.tableTheme,
            onExit = onExit,
        )
        return
    }

    val haptics = rememberBoardHaptics()
    val scope = rememberCoroutineScope()
    val deckSkin = uiState.deckSkin
    val tableTheme = uiState.tableTheme
    val isPersian = strings.isPersian
    val context = LocalContext.current
    val settingsDurationScale = remember(context) {
        android.provider.Settings.Global.getFloat(
            context.contentResolver,
            android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,
            1f,
        )
    }
    val reduceMotion = settingsDurationScale == 0f ||
        scope.coroutineContext[MotionDurationScale]?.scaleFactor == 0f

    var showRules by rememberSaveable { mutableStateOf(false) }
    var showLog by rememberSaveable { mutableStateOf(false) }
    var showScores by rememberSaveable { mutableStateOf(false) }
    var showDesign by rememberSaveable { mutableStateOf(false) }
    var showExit by rememberSaveable { mutableStateOf(false) }
    var selectedDiscard by remember { mutableStateOf<Set<String>>(emptySet()) }

    BackHandler { showExit = true }

    // A privacy curtain must not be undermined by a dialog window left open
    // from the previous player's turn.
    LaunchedEffect(uiState.privacyCurtainSeat) {
        if (uiState.privacyCurtainSeat != null) {
            showRules = false
            showLog = false
            showScores = false
            showDesign = false
            showExit = false
        }
    }

    val viewer = state.playerAt(uiState.viewingSeat)
        ?: if (state.mode == com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY) {
            state.players.firstOrNull { !it.isBot } ?: state.players.firstOrNull()
        } else {
            null
        }
    val viewerSeat = viewer?.seat
    val individualScores = state.usesIndividualScores()
    val canAct = canViewerAct(uiState, state)
    val currentPlayer = state.currentSeat?.let { state.playerAt(it) }
    val viewerHand = viewer?.sortedHand.orEmpty()
    val legalCards = remember(state.revision, viewerSeat, state.phase, state.currentSeat) {
        if (viewerSeat != null && state.phase == ShelemPhase.PLAYING && state.currentSeat == viewerSeat) {
            ShelemEngine.legalCards(state, viewerSeat).map { it.id }.toSet()
        } else {
            emptySet()
        }
    }
    val placements = remember(state.seatCount, viewerSeat) {
        shelemSeatPlacements(state.seatCount, viewerSeat ?: 0)
    }

    // Bidding draft: one cursor over rules.validBidAmounts. It is keyed to the
    // turn, never persisted, and edits only the local index; the single Bid
    // dispatch happens on confirm.
    val bidding = state.bidding
    var bidDraft by remember(
        bidding?.bids?.size,
        bidding?.currentSeat,
        bidding?.highestBid,
    ) {
        mutableStateOf(ShelemBiddingRules.open(state.rules, bidding?.highestBid ?: 0))
    }

    LaunchedEffect(state.revision, state.phase, viewerSeat) {
        if (state.phase != ShelemPhase.WIDOW_DISCARD) {
            selectedDiscard = emptySet()
        } else {
            val ids = viewerHand.map { it.id }.toSet()
            val pruned = selectedDiscard.intersect(ids)
            val limited = if (pruned.size > state.rules.widowSize) {
                pruned.take(state.rules.widowSize).toSet()
            } else {
                pruned
            }
            if (limited != selectedDiscard) selectedDiscard = limited
        }
    }

    val anchors = rememberShelemAnchors()
    val motion = rememberShelemMatchMotion()
    val dealProgress = remember { Animatable(1f) }
    val gatherProgress = remember { Animatable(1f) }
    var lastAnimatedDeal by rememberSaveable { mutableStateOf("") }
    var pendingDealEvent by remember { mutableStateOf<ShelemDealEvent?>(null) }
    var dealStarting by remember { mutableStateOf(false) }

    // A fresh hand only: BIDDING, no completed trick, cards in hands. A local
    // pass-and-play table only deals while the auction is still unopened, so a
    // resumed mid-auction screen never replays. Online/nearby guests may join
    // during BIDDING (the documented snapshot exception) and get one block deal
    // for the cards they just received; the token prevents a second one.
    val dealEntryCount = state.log.count {
        it.kind == ShelemLogKind.DEAL || it.kind == ShelemLogKind.REDEAL
    }
    val biddingWithoutTricks = state.phase == ShelemPhase.BIDDING &&
        state.completedTricks.isEmpty() &&
        state.currentTrick == null &&
        state.players.any { it.hand.isNotEmpty() }
    val unopenedLocalAuction = state.bidding?.bids?.isEmpty() == true
    val snapshotDealAllowed = state.mode != com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY
    val dealKey = if (biddingWithoutTricks && (unopenedLocalAuction || snapshotDealAllowed)) {
        "${state.sessionId}:${state.roundNumber}:${state.dealerSeat}:$dealEntryCount"
    } else {
        null
    }

    fun beginDeal(plan: ShelemDealPlan) {
        val canonical = dealKey
        if (plan.token == lastAnimatedDeal) return
        if (ShelemDealMemory.has(plan.token)) return
        if (canonical != null && ShelemDealMemory.has(canonical)) return
        lastAnimatedDeal = plan.token
        ShelemDealMemory.mark(plan.token)
        if (canonical != null) ShelemDealMemory.mark(canonical)
        if (!reduceMotion) dealStarting = true
        scope.launchDeal(plan, motion, dealProgress, reduceMotion, haptics)
    }

    LaunchedEffect(motion.dealPlan?.token, dealStarting) {
        if (motion.dealPlan != null && dealStarting) dealStarting = false
    }

    // The first composition can run one frame before the deal effect starts.
    // Masking here keeps the full hand and every card count hidden until the
    // block clock exists, so there is no face-up flash on entry.
    val initialDealPending = dealKey != null &&
        !ShelemDealMemory.has(dealKey) &&
        uiState.privacyCurtainSeat == null
    val dealPending = dealStarting || initialDealPending

    LaunchedEffect(dealEvents) {
        dealEvents.collect { event ->
            pendingDealEvent = event
        }
    }

    LaunchedEffect(pendingDealEvent?.token, uiState.privacyCurtainSeat) {
        val event = pendingDealEvent ?: return@LaunchedEffect
        if (uiState.privacyCurtainSeat != null) return@LaunchedEffect
        // A queued event is only valid for a fresh BIDDING hand; if the match
        // advanced while the screen was not composed, drop it rather than
        // fly a deal over a mid-hand table.
        if (!biddingWithoutTricks) {
            pendingDealEvent = null
            return@LaunchedEffect
        }
        // A queued event from an earlier hand must not fly over this one.
        if ((event.seatCount > 0 && event.seatCount != state.seatCount) ||
            event.dealerSeat != state.dealerSeat
        ) {
            pendingDealEvent = null
            return@LaunchedEffect
        }
        if (event.token == lastAnimatedDeal) return@LaunchedEffect
        if (ShelemDealMemory.has(event.token)) return@LaunchedEffect
        if (dealKey != null && (dealKey == lastAnimatedDeal || ShelemDealMemory.has(dealKey))) {
            return@LaunchedEffect
        }
        val plan = shelemDealPlan(
            token = event.token.ifBlank {
                "${state.sessionId}:${state.roundNumber}:${event.dealerSeat}:$dealEntryCount"
            },
            dealerSeat = event.dealerSeat,
            seatCount = state.seatCount,
            viewerSeat = viewerSeat,
            rules = state.rules,
            startSeatOverride = event.startSeat.takeIf { it in 0 until state.seatCount },
        )
        beginDeal(plan)
    }

    // State-derived fallback for a hand whose event was not delivered (for
    // example a resumed opening auction). Both triggers mark the same
    // canonical hand token, so whichever wins the race the other one is a
    // no-op; no permanent flag can suppress a later hand.
    LaunchedEffect(dealKey, uiState.privacyCurtainSeat) {
        val token = dealKey ?: return@LaunchedEffect
        if (uiState.privacyCurtainSeat != null) return@LaunchedEffect
        if (token == lastAnimatedDeal || ShelemDealMemory.has(token)) return@LaunchedEffect
        beginDeal(
            shelemDealPlan(
                token = token,
                dealerSeat = state.dealerSeat,
                seatCount = state.seatCount,
                viewerSeat = viewerSeat,
                rules = state.rules,
                startSeatOverride = state.bidding?.startingSeat,
            ),
        )
    }

    // Log cues are seeded with every existing entry on first composition, so a
    // resume or an online snapshot never replays a flight or a gather.
    val seenLogIds = remember(state.sessionId) { state.log.map { it.id }.toMutableSet() }
    LaunchedEffect(state.log) {
        val newEntries = state.log.filter { it.id !in seenLogIds }
        if (newEntries.isEmpty()) return@LaunchedEffect
        newEntries.forEach { seenLogIds += it.id }
        if (reduceMotion) return@LaunchedEffect
        shelemLogCues(newEntries).forEach { cue ->
            when (cue) {
                is ShelemLogCue.CardPlayed -> {
                    motion.gather = null
                    val fromRect = if (cue.seat == viewerSeat) {
                        anchors.handRect(cue.card.id) ?: anchors.staticRect("handShelf")
                    } else {
                        anchors.staticRect("seat:${cue.seat}")
                    }
                    val duration = if (cue.seat == viewerSeat) {
                        ShelemMajlisMotion.FlightLocalMs
                    } else {
                        ShelemMajlisMotion.FlightRemoteMs
                    }
                    val flight = ShelemFaceFlight(
                        id = cue.id,
                        card = cue.card,
                        seat = cue.seat,
                        from = fromRect,
                        fromSeat = cue.seat,
                        durationMs = duration,
                    )
                    motion.faceFlights = motion.faceFlights + flight
                    motion.flyingCardIds = motion.flyingCardIds + cue.card.id
                    scope.launch {
                        delay(duration.toLong())
                        motion.faceFlights = motion.faceFlights.filterNot { it.id == flight.id }
                        motion.flyingCardIds = motion.flyingCardIds - cue.card.id
                    }
                }

                is ShelemLogCue.TrickWon -> {
                    val trick = state.lastTrick
                    if (trick != null) {
                        val gather = ShelemTrickGather(
                            id = cue.id,
                            trick = trick,
                            winnerSeat = cue.seat,
                        )
                        motion.gather = gather
                        scope.launch {
                            // Cards converge in GatherMs; the +points seal stays
                            // a little longer so the table reads the score.
                            delay(660L)
                            if (motion.gather?.id == gather.id) motion.gather = null
                        }
                    }
                }

                is ShelemLogCue.BidPlaced -> {
                    val token = ShelemBidCue(cue.id, cue.seat, cue.amount, isPass = false)
                    motion.bidCue = token
                    scope.launch {
                        delay(620)
                        if (motion.bidCue?.id == token.id) motion.bidCue = null
                    }
                }

                is ShelemLogCue.Passed -> {
                    val token = ShelemBidCue(cue.id, cue.seat, amount = 0, isPass = true)
                    motion.bidCue = token
                    scope.launch {
                        delay(620)
                        if (motion.bidCue?.id == token.id) motion.bidCue = null
                    }
                }
            }
        }
    }

    LaunchedEffect(motion.gather?.id) {
        val gather = motion.gather
        if (gather == null || reduceMotion) {
            gatherProgress.snapTo(1f)
        } else {
            gatherProgress.snapTo(0f)
            // One gather clock: cards converge in the first 360ms, the
            // parchment seal holds and fades for the remaining 280ms.
            gatherProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 640,
                    easing = ShelemMajlisMotion.FlightEasing,
                ),
            )
        }
    }

    val nearbyDisconnected = nearbyState?.role == NearbyRole.GUEST &&
        (nearbyState.reconnecting ||
            nearbyState.hostEndpointId == null ||
            nearbyState.connectedEndpoints.isEmpty())
    val errorText = if (isPersian) uiState.lastErrorFa else uiState.lastErrorEn

    // The table geometry is absolute and LTR in every locale: rel1 is always
    // the right-hand seat, the hand fan keeps its physical order, and the score
    // halves never swap. Persian text still renders RTL inside each Text.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    Box(Modifier.fillMaxSize().background(ShelemMajlisColor.Ebony)) {
        ShelemCarpetBackdrop(theme = tableTheme, modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.displayCutout),
            ) {
                val compact = maxHeight < 760.dp
                val budget = shelemPortraitBudget(state.seatCount, individualScores, compact)
                val leaderVisible = budget.leader > 0.dp

                Column(Modifier.fillMaxSize()) {
                    ShelemMatchTopBar(
                        state = state,
                        strings = strings,
                        onBack = { showExit = true },
                        onRules = { showRules = true },
                        onLog = { showLog = true },
                        onDesign = { showDesign = true },
                    )
                    Spacer(Modifier.height(budget.gap))
                    ShelemPortraitScoreSection(
                        state = state,
                        strings = strings,
                        viewerSeat = viewerSeat,
                        anchors = anchors,
                        budget = budget,
                        onScores = { showScores = true },
                    )
                    Spacer(Modifier.height(budget.gap))
                    ShelemPortraitStage(
                        state = state,
                        strings = strings,
                        viewerSeat = viewerSeat,
                        placements = placements,
                        skin = deckSkin,
                        tableTheme = tableTheme,
                        anchors = anchors,
                        motion = motion,
                        dealPlan = motion.dealPlan,
                        dealProgress = dealProgress,
                        dealPending = dealPending,
                        gatherProgress = gatherProgress,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    )
                    Spacer(Modifier.height(budget.gap))
                    ShelemPhaseConsole(
                        state = state,
                        strings = strings,
                        viewer = viewer,
                        canAct = canAct,
                        currentPlayer = currentPlayer,
                        draft = bidDraft,
                        onDraftChange = { bidDraft = it },
                        selectedDiscard = selectedDiscard,
                        onDispatch = onDispatch,
                        onConfirmDiscard = {
                            if (viewer != null && selectedDiscard.size == state.rules.widowSize) {
                                onDispatch(
                                    ShelemAction.DiscardWidow(
                                        viewer.seat,
                                        selectedDiscard.toList(),
                                    ),
                                )
                                selectedDiscard = emptySet()
                            }
                        },
                        compact = compact,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(budget.console),
                    )
                    Spacer(Modifier.height(budget.gap))
                    ShelemPortraitHandShelf(
                        state = state,
                        strings = strings,
                        viewer = viewer,
                        viewerHand = viewerHand,
                        legalCards = legalCards,
                        selectedDiscard = selectedDiscard,
                        canAct = canAct,
                        skin = deckSkin,
                        anchors = anchors,
                        dealPlan = motion.dealPlan,
                        dealProgress = dealProgress,
                        reduceMotion = reduceMotion,
                        dealPending = dealPending,
                        compact = compact,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(budget.hand),
                        onCardClick = { card ->
                            if (state.phase == ShelemPhase.PLAYING && canAct) {
                                haptics.cardTap()
                                onDispatch(ShelemAction.PlayCard(viewer?.seat ?: 0, card.id))
                            }
                        },
                        onDiscardToggle = { card ->
                            if (state.phase == ShelemPhase.WIDOW_DISCARD && canAct) {
                                selectedDiscard = if (selectedDiscard.contains(card.id)) {
                                    selectedDiscard - card.id
                                } else if (selectedDiscard.size < state.rules.widowSize) {
                                    selectedDiscard + card.id
                                } else {
                                    selectedDiscard
                                }
                                haptics.cardTap()
                            }
                        },
                    )
                    if (leaderVisible) {
                        Spacer(Modifier.height(budget.gap))
                        ShelemBottomLeader(
                            state = state,
                            strings = strings,
                            dealing = motion.dealPlan != null || dealPending,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(budget.leader),
                        )
                    }
                }
            }
        }

        ShelemMatchMotionOverlay(
            motion = motion,
            dealPlan = motion.dealPlan,
            dealProgress = dealProgress,
            anchors = anchors,
            placements = placements,
            skin = deckSkin,
            isPersian = isPersian,
            passLabel = strings.pass,
            formatAmount = { strings.digits(it) },
            modifier = Modifier.fillMaxSize(),
        )

        if (nearbyDisconnected) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(start = 12.dp, end = 12.dp, top = 52.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ShelemMajlisColor.Crimson.copy(alpha = 0.96f))
                    .border(0.8.dp, ShelemMajlisColor.BrassHi.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (nearbyState.reconnecting) strings.reconnecting else strings.connectionLost,
                    color = ShelemMajlisColor.ParchmentHi,
                    fontSize = 10.sp,
                    modifier = Modifier.weight(1f),
                    fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    maxLines = 1,
                )
                Text(
                    text = strings.reconnect,
                    color = ShelemMajlisColor.ParchmentHi,
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.ParchmentHi,
                        8.sp,
                        0.12.em,
                        FontWeight.Bold,
                    ),
                    modifier = Modifier
                        .clip(RoundedCornerShape(2.dp))
                        .clickable(onClick = onReconnectNearby)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    maxLines = 1,
                )
            }
        }

        if (!errorText.isNullOrBlank()) {
            ShelemErrorBanner(
                message = errorText,
                onDismiss = onClearError,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.displayCutout)
                    .padding(
                        start = 12.dp,
                        end = 12.dp,
                        top = if (nearbyDisconnected) 100.dp else 56.dp,
                    ),
            )
        }

        if (uiState.privacyCurtainSeat != null && state.mode == com.example.games.shelem.model.ShelemPlayMode.PASS_AND_PLAY) {
            ShelemPrivacyCurtain(
                player = state.playerAt(uiState.privacyCurtainSeat),
                strings = strings,
                onReady = onDismissPrivacyCurtain,
            )
        }

        when {
            state.phase == ShelemPhase.HAND_SCORING && state.lastRoundSummary != null -> {
                ShelemHandScoringOverlay(
                    summary = state.lastRoundSummary!!,
                    state = state,
                    strings = strings,
                    isPersian = isPersian,
                    isHost = isAuthoritativeHost,
                    onNextHand = {
                        haptics.milestoneConfirm()
                        onDispatch(ShelemAction.NextHand)
                    },
                    theme = tableTheme,
                )
            }

            state.phase == ShelemPhase.MATCH_OVER -> {
                ShelemMatchOverOverlay(
                    state = state,
                    strings = strings,
                    onNewMatch = onNewMatch,
                    onExit = onExit,
                )
            }
        }
    }
    }

    if (showRules) {
        ShelemRulesDialog(strings = strings, rules = state.rules, onDismiss = { showRules = false })
    }
    if (showLog) {
        ShelemLogDialog(state = state, strings = strings, onDismiss = { showLog = false })
    }
    if (showScores) {
        ShelemScoresDialog(
            state = state,
            strings = strings,
            viewerSeat = viewerSeat,
            onDismiss = { showScores = false },
        )
    }
    if (showDesign) {
        ShelemDesignStudioDialog(
            strings = strings,
            initialDeck = deckSkin,
            initialTable = tableTheme,
            onDismiss = { showDesign = false },
            onApply = { skin, theme ->
                onDeckSkinChange(skin)
                onTableThemeChange(theme)
                showDesign = false
            },
        )
    }
    if (showExit) {
        AlertDialog(
            onDismissRequest = { showExit = false },
            containerColor = ShelemMajlisColor.Parchment,
            titleContentColor = ShelemMajlisColor.Ink,
            textContentColor = ShelemMajlisColor.InkSoft,
            title = {
                Text(
                    text = strings.leaveTable,
                    fontFamily = ShelemCosmetics.displayFont(isPersian),
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Text(
                    text = strings.leaveTableBody,
                    fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showExit = false
                        onExit()
                    },
                    modifier = Modifier.height(44.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ShelemMajlisColor.Brass,
                        contentColor = ShelemMajlisColor.Ink,
                    ),
                    shape = RoundedCornerShape(3.dp),
                ) {
                    Text(
                        text = strings.leaveTable,
                        fontWeight = FontWeight.Bold,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showExit = false },
                    modifier = Modifier.height(44.dp),
                ) {
                    Text(
                        text = strings.cancel,
                        color = ShelemMajlisColor.InkSoft,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                    )
                }
            },
        )
    }
}

/**
 * Runs the one block-deal clock. Each seat receives its whole hand in one
 * flight and the widow is the final block. The plan is cleared in `finally`,
 * so a rotation, backgrounding or a cancelled gesture returns to the final
 * state instead of leaving masks behind.
 */
private fun kotlinx.coroutines.CoroutineScope.launchDeal(
    plan: ShelemDealPlan,
    motion: ShelemMatchMotion,
    progress: ShelemFloatAnimation,
    reduceMotion: Boolean,
    haptics: com.example.core.audio.BoardHaptics,
) {
    launch {
        if (reduceMotion) {
            motion.dealPlan = null
            progress.snapTo(1f)
            return@launch
        }
        plan.steps.forEach { step ->
            launch {
                delay((step.startMs + step.blockMs).toLong())
                haptics.cardTap()
            }
        }
        motion.dealPlan = plan
        try {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = plan.totalMs,
                    easing = LinearEasing,
                ),
            )
        } finally {
            motion.dealPlan = null
        }
    }
}

// ---------------------------------------------------------------------------
// Top bar
// ---------------------------------------------------------------------------

@Composable
private fun ShelemMatchTopBar(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onBack: () -> Unit,
    onRules: () -> Unit,
    onLog: () -> Unit,
    onDesign: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(
                Brush.verticalGradient(
                    listOf(ShelemMajlisColor.Lacquer, ShelemMajlisColor.Tobacco),
                ),
            )
            .drawBehind {
                drawLine(
                    color = ShelemMajlisColor.Brass.copy(alpha = 0.4f),
                    start = androidx.compose.ui.geometry.Offset(0f, size.height),
                    end = androidx.compose.ui.geometry.Offset(size.width, size.height),
                    strokeWidth = 0.8.dp.toPx(),
                )
            }
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShelemTopBarAction(
            icon = Icons.Filled.ArrowBack,
            description = strings.back,
            onClick = onBack,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 4.dp),
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "SHELEM",
                    color = ShelemMajlisColor.Bone,
                    fontFamily = ShelemCosmetics.displayFont(false),
                    fontSize = 13.sp,
                    lineHeight = 14.sp,
                    letterSpacing = 0.18.em,
                    maxLines = 1,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "شلم",
                    color = ShelemMajlisColor.BrassHi,
                    fontFamily = ShelemCosmetics.displayFont(true),
                    fontSize = 15.sp,
                    lineHeight = 16.sp,
                    maxLines = 1,
                )
            }
            val phaseText = strings.phaseLabel(state.phase)
            Text(
                text = "${strings.scene} ${strings.digits(state.roundNumber)} · " +
                    if (strings.isPersian) phaseText else phaseText.uppercase(),
                color = ShelemMajlisColor.Bone.copy(alpha = 0.62f),
                style = ShelemMajlisType.leader(
                    ShelemMajlisColor.Bone.copy(alpha = 0.62f),
                    6.5.sp,
                    0.16.em,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        ShelemTopBarAction(Icons.Filled.MenuBook, strings.rules, onRules)
        ShelemTopBarAction(Icons.Filled.List, strings.history, onLog)
        ShelemTopBarAction(Icons.Filled.Style, strings.designStudio, onDesign)
    }
}

@Composable
private fun ShelemTopBarAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(RoundedCornerShape(3.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = ShelemMajlisColor.Bone,
            modifier = Modifier.size(20.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Score ribbon and standings
// ---------------------------------------------------------------------------

@Composable
private fun ShelemPortraitScoreSection(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewerSeat: Int?,
    anchors: ShelemAnchors,
    budget: ShelemPortraitBudget,
    onScores: () -> Unit,
) {
    val individualScores = state.usesIndividualScores()
    val guide = ShelemPenaltyGuide.derive(state)
    val ledger = ShelemPenaltyGuide.sides(state)
    val left = ledger.left
    val right = ledger.right

    fun labelsFor(side: ShelemSideStanding, isLeft: Boolean): Pair<String, String> {
        if (!individualScores) {
            return if (isLeft) {
                "TEAM 1" to "تیم یک"
            } else {
                "TEAM 2" to "تیم دو"
            }
        }
        return when (side.role) {
            ShelemSideRole.DECLARING -> "DECLARING SIDE" to "طرف حاکم"

            ShelemSideRole.DEFENDING -> "DEFENDING SIDE" to "طرف مدافع"
            ShelemSideRole.LEADING_BID -> "LEADING BID" to "تعهد پیشرو"
            ShelemSideRole.FIELD -> "FIELD" to "میدان"
            null -> "SIDE" to "طرف"
        }
    }

    fun namesFor(side: ShelemSideStanding): String =
        side.seats.mapNotNull { state.playerAt(it)?.name }.joinToString(", ")

    fun memberScoresFor(side: ShelemSideStanding): List<String> {
        if (!individualScores) return emptyList()
        return side.seats.mapIndexed { index, seat ->
            val name = state.playerAt(seat)?.name.orEmpty()
            val score = side.memberScores.getOrElse(index) { 0 }
            "$name ${strings.digits(score)}"
        }
    }

    fun badgeFor(side: ShelemSideStanding): Pair<String, String>? = when (side.role) {
        ShelemSideRole.DECLARING -> when {
            // Four-player is a fixed 2v2 team game: partnerSeat is always set
            // by the engine, but no side is 3v2 there.
            !individualScores -> "DECLARING" to "حاکم"
            state.solo && state.rules.playerCount == ShelemPlayerCount.FIVE ->
                "SOLO 1V4" to "تنها ۱ به ۴"
            side.seats.size >= 2 -> "PARTNER 2V3" to "شریک ۲ به ۳"
            else -> "DECLARING" to "حاکم"
        }

        ShelemSideRole.DEFENDING -> "DEFENDING" to "مدافع"
        else -> null
    }

    val leftLabels = labelsFor(left, isLeft = true)
    val rightLabels = labelsFor(right, isLeft = false)
    val leftBadge = badgeFor(left)
    val rightBadge = badgeFor(right)
    val viewerSide = when {
        viewerSeat == null -> null
        viewerSeat in left.seats -> 0
        viewerSeat in right.seats -> 1
        else -> null
    }
    val highestBidder = state.bidding?.highestBidderSeat
    val declaringSide = when {
        left.isDeclaring -> 0
        right.isDeclaring -> 1
        highestBidder != null -> if (highestBidder in left.seats) 0 else 1
        else -> null
    }

    val scored = state.phase == ShelemPhase.HAND_SCORING || state.phase == ShelemPhase.MATCH_OVER
    val doubleNegativeApplied = scored && state.lastRoundSummary?.doubleNegative == true
    val band = if (guide.hasPenalty) {
        ShelemCinemaPenaltyBand(
            simple = guide.simplePenalty,
            double = guide.doublePenalty,
            applied = if (doubleNegativeApplied) {
                ShelemCinemaPenalty.DOUBLE
            } else {
                ShelemCinemaPenalty.SIMPLE
            },
            doubleEnabled = guide.doubleEnabled,
            armedRule = when (guide.armedRule) {
                com.example.games.shelem.model.ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE ->
                    ShelemCinemaArmedRule.DEFENDERS_AT_OR_ABOVE
                com.example.games.shelem.model.ShelemPenaltyArmedRule.DECLARER_BELOW ->
                    ShelemCinemaArmedRule.DECLARER_BELOW
                com.example.games.shelem.model.ShelemPenaltyArmedRule.NONE ->
                    ShelemCinemaArmedRule.NONE
            },
            thresholdLabel = if (!guide.doubleEnabled) {
                ""
            } else {
                val threshold = guide.threshold ?: 0
                when (guide.armedRule) {
                    com.example.games.shelem.model.ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE ->
                        strings.defendersAtOrAbove(threshold)
                    com.example.games.shelem.model.ShelemPenaltyArmedRule.DECLARER_BELOW ->
                        strings.declarerBelow(threshold)
                    com.example.games.shelem.model.ShelemPenaltyArmedRule.NONE -> ""
                }
            },
        )
    } else {
        null
    }

    val bid = state.bidding?.highestBid ?: 0
    val factsRaw = when {
        bid <= 0 -> "${strings.highBid} · ${strings.noBid}"
        state.declarerSeat == null -> buildString {
            append(strings.highBid)
            append(' ')
            append(strings.digits(bid))
            state.playerAt(highestBidder)?.name?.let {
                append(" · ")
                append(it)
            }
        }

        else -> buildString {
            append(strings.roundShort)
            append(' ')
            append(strings.digits(state.roundNumber))
            append(" · ")
            append(if (bid == state.rules.slamBid) strings.shelemShortcut else strings.contractShort)
            append(' ')
            append(strings.digits(bid))
            append(" · ")
            append(strings.trump)
            val trump = state.trumpSuit
            if (trump != null) {
                append(' ')
                append(trump.symbol)
                append(' ')
                append(strings.suitName(trump))
            }
        }
    }
    val facts = if (strings.isPersian) factsRaw else factsRaw.uppercase()

    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(budget.ribbon)
                .shelemAnchor("score", anchors)
                .clickable(
                    role = Role.Button,
                    onClickLabel = strings.scoreboard,
                    onClick = onScores,
                ),
        ) {
            ShelemCinemaScoreDuel(
                left = ShelemCinemaScoreSide(
                    labelEn = leftLabels.first,
                    labelFa = leftLabels.second,
                    names = namesFor(left),
                    score = left.headline,
                    memberScores = memberScoresFor(left),
                    badgeEn = leftBadge?.first,
                    badgeFa = leftBadge?.second,
                ),
                right = ShelemCinemaScoreSide(
                    labelEn = rightLabels.first,
                    labelFa = rightLabels.second,
                    names = namesFor(right),
                    score = right.headline,
                    memberScores = memberScoresFor(right),
                    badgeEn = rightBadge?.first,
                    badgeFa = rightBadge?.second,
                ),
                facts = facts,
                target = state.rules.targetScore,
                viewerSide = viewerSide,
                declaringSide = declaringSide,
                penalty = band,
                height = budget.ribbon,
                isPersian = strings.isPersian,
                formatScore = { strings.digits(it) },
                penaltyFormatAmount = { strings.digits(it) },
                penaltyNoDoubleLabel = strings.noDouble,
                penaltyDescription = band?.let { current ->
                    buildString {
                        append(strings.simplePenaltyAnnouncement(current.simple))
                        if (current.doubleEnabled) {
                            append(", ")
                            append(strings.doublePenaltyAnnouncement(current.double))
                        }
                        if (current.thresholdLabel.isNotEmpty()) {
                            append(", ")
                            append(current.thresholdLabel)
                        }
                    }
                },
                accessibilityDescription = strings.scoreBarDescription(
                    leftName = namesFor(left).ifBlank { leftLabels.first },
                    leftScore = left.headline,
                    rightName = namesFor(right).ifBlank { rightLabels.first },
                    rightScore = right.headline,
                    target = state.rules.targetScore,
                ),
            )
        }
        if (individualScores) {
            ShelemCinemaStandingsStrip(
                standings = state.players.map { player ->
                    ShelemCinemaStanding(
                        name = player.name,
                        score = state.seatScore(player.seat),
                        isDeclarer = player.seat == state.declarerSeat,
                        isViewer = player.seat == viewerSeat,
                    )
                },
                isPersian = strings.isPersian,
                formatScore = { strings.digits(it) },
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Stage
// ---------------------------------------------------------------------------

@Composable
private fun ShelemPortraitStage(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewerSeat: Int?,
    placements: List<ShelemSeatPlacement>,
    skin: ShelemDeckSkin,
    tableTheme: ShelemTableTheme,
    anchors: ShelemAnchors,
    motion: ShelemMatchMotion,
    dealPlan: ShelemDealPlan?,
    dealProgress: ShelemFloatAnimation,
    dealPending: Boolean,
    gatherProgress: ShelemFloatAnimation,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.shelemAnchor("stage", anchors)) {
        val stageW = maxWidth
        val stageH = maxHeight
        val dealElapsed = if (dealPlan != null) {
            dealProgress.value * dealPlan.totalMs
        } else {
            Float.MAX_VALUE
        }
        val currentTrick = state.currentTrick
        val gather = motion.gather
        // The engine resolves a trick by clearing currentTrick and leaving the
        // completed plays in lastTrick. Keep that settled trick on the seats so
        // the fourth card is always visible, including when reduced motion
        // skips the gather cue entirely. While the gather is running it owns
        // the slots; when the next trick starts, currentTrick takes over.
        val settledTrick = shelemSettledTrick(state, gatherActive = gather != null)
        val gatherValue = gatherProgress.value
        val cardGather = (gatherValue * (640f / ShelemMajlisMotion.GatherMs.toFloat()))
            .coerceIn(0f, 1f)

        ShelemFeltTable(
            theme = tableTheme,
            modifier = Modifier.fillMaxSize(),
        ) { }

        // Stock / deal source: always the stage centre, faded once play starts.
        Box(
            modifier = Modifier
                .offset(x = stageW * 0.5f - 15.dp, y = stageH * 0.5f - 22.dp)
                .width(30.dp)
                .shelemAnchor("stock", anchors),
        ) {
            ShelemCinemaStockPile(
                skin = skin,
                count = state.widow.size,
                alpha = if (state.phase == ShelemPhase.BIDDING) 1f else 0.35f,
            )
        }

        // Widow rail: only while the widow is still on the table.
        if (state.widow.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .offset(
                        x = stageW * ShelemWidowBox.left,
                        y = stageH * ShelemWidowBox.top,
                    )
                    .shelemAnchor("widow", anchors),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ShelemCinemaFlightStack(
                    skin = skin,
                    count = state.widow.size,
                    cardWidth = 20.dp,
                )
                Text(
                    text = if (strings.isPersian) strings.widow else strings.widow.uppercase(),
                    color = ShelemMajlisColor.Bone.copy(alpha = 0.82f),
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.Bone.copy(alpha = 0.82f),
                        6.sp,
                        0.12.em,
                    ),
                    maxLines = 1,
                )
            }
        }

        // Trump rosette.
        val trumpBox = shelemTrumpBox(state.seatCount)
        Box(
            modifier = Modifier
                .offset(x = stageW * trumpBox.left, y = stageH * trumpBox.top)
                .size(stageW * trumpBox.width, stageH * trumpBox.height),
            contentAlignment = Alignment.Center,
        ) {
            ShelemTrumpRosette(
                suit = state.trumpSuit,
                strings = strings,
                modifier = Modifier.size(56.dp),
            )
        }

        // One slot per seat, in front of that seat toward the table centre.
        placements.forEach { placement ->
            val played = currentTrick?.plays?.firstOrNull { it.seat == placement.seat }
            val gatherPlay = gather?.trick?.plays?.firstOrNull { it.seat == placement.seat }
            val settledPlay = settledTrick?.plays?.firstOrNull { it.seat == placement.seat }
            // forcedPlays is never cleared during the hand, while the revealed
            // card leaves the defender's hand at trump declaration and is
            // captured by the declarer. Show the reveal only for the opening
            // trick (before the first completed trick), never between later
            // tricks where it would look like a freshly played card.
            val forced = if (
                state.phase == ShelemPhase.PLAYING &&
                state.completedTricks.isEmpty() &&
                currentTrick == null &&
                gather == null
            ) {
                state.forcedPlays.firstOrNull { it.seat == placement.seat }
            } else {
                null
            }
            val displayed = gatherPlay?.card
                ?: played?.card
                ?: settledPlay?.card
                ?: forced?.card
            val hiddenByFlight = displayed != null && motion.flyingCardIds.contains(displayed.id)
            val card = if (hiddenByFlight) null else displayed
            val isGathering = gatherPlay != null
            val isGatherWinner = gather != null &&
                placement.seat == gather.winnerSeat &&
                cardGather < 0.995f
            // A completed trick keeps its winner ring/crown while it settles
            // between tricks, so reduce-motion and post-gather users can read
            // the winning card without relying on the transient gather.
            val isSettledWinner = settledTrick?.winnerSeat == placement.seat
            val isWinner = isGatherWinner || isSettledWinner
            val isActive = card == null &&
                !isGathering &&
                state.phase == ShelemPhase.PLAYING &&
                state.currentSeat == placement.seat &&
                currentTrick?.isComplete != true

            val winnerPlacement = placements.firstOrNull { it.seat == gather?.winnerSeat }
            val targetX = winnerPlacement?.plaque?.centerX
                ?: winnerPlacement?.slotX
                ?: placement.slotX
            val targetY = winnerPlacement?.plaque?.centerY
                ?: winnerPlacement?.slotY
                ?: placement.slotY
            val pull = if (isGathering) cardGather * 0.55f else 0f
            val dx = (stageW * (targetX - placement.slotX)) * pull
            val dy = (stageH * (targetY - placement.slotY)) * pull

            val playerName = state.playerAt(placement.seat)?.name.orEmpty()
            val cardLabel = card?.let {
                if (strings.isPersian) it.accessibilityLabelFa else it.accessibilityLabelEn
            }
            val slotDescription = when {
                cardLabel == null -> null
                isWinner -> "$playerName · $cardLabel, winning the trick"
                else -> "$playerName · $cardLabel"
            }

            val isBestInProgress = played != null &&
                currentTrick != null &&
                !currentTrick.isComplete &&
                ShelemRulesText.trickWinner(
                    plays = currentTrick.plays,
                    leadSuit = currentTrick.leadSuit,
                    specialLead = currentTrick.specialLead,
                    trumpSuit = state.trumpSuit,
                )?.seat == placement.seat

            Box(
                modifier = Modifier
                    .offset(
                        x = stageW * placement.slotX - 28.dp + dx,
                        y = stageH * placement.slotY - 41.dp + dy,
                    )
                    .size(56.dp, 82.dp)
                    .shelemAnchor("slot:${placement.seat}", anchors),
                contentAlignment = Alignment.Center,
            ) {
                ShelemCinemaSeatSlot(
                    card = card,
                    skin = skin,
                    isPersian = strings.isPersian,
                    isWinning = isWinner,
                    isActive = isActive,
                    gatherProgress = if (isGathering) cardGather else 0f,
                    tiltDegrees = if (isGathering) 0f else if (placement.seat % 2 == 0) -1.2f else 1.2f,
                    contentDescription = slotDescription,
                )
                if (isBestInProgress && card != null) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .border(
                                width = 1.dp,
                                color = ShelemMajlisColor.BrassHi.copy(alpha = 0.55f),
                                shape = RoundedCornerShape(4.dp),
                            ),
                    )
                }
                if (forced != null && card != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = 2.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(ShelemMajlisColor.ParchmentHi)
                            .border(
                                0.6.dp,
                                ShelemMajlisColor.BrassRule,
                                RoundedCornerShape(2.dp),
                            )
                            .padding(horizontal = 3.dp, vertical = 0.5.dp),
                    ) {
                        Text(
                            text = strings.revealed.uppercase(),
                            color = ShelemMajlisColor.InkSoft,
                            style = ShelemMajlisType.leader(
                                ShelemMajlisColor.InkSoft,
                                5.sp,
                                0.1.em,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // Arch seat plaques, above slot cards.
        placements.forEach { placement ->
            val box = placement.plaque ?: return@forEach
            val player = state.playerAt(placement.seat) ?: return@forEach
            val landed = if (dealPlan != null) {
                dealPlan.seatLanded(placement.seat, dealElapsed)
            } else {
                !dealPending
            }
            val landingWindow = dealPlan?.landingWindow(placement.seat, dealElapsed)
            val cardsValue = if (landed) player.handSize else 0
            val tricks = if (state.usesIndividualScores()) {
                state.completedTricks.count { it.winnerSeat == placement.seat }
            } else {
                state.totalTricksCaptured(player.teamId)
            }
            val points = state.capturedCardPointsVisibleTo(placement.seat, viewerSeat)
            // 3p/5p keep every seat on teamId 0 until the partner response, so
            // the declaring side must be read from the declarer/partner seats,
            // never from teamId, or all five seats read as DECLARING.
            val declarerSeat = state.declarerSeat
            val partnerSeat = state.partnerSeat
            val declaringSeats = when {
                declarerSeat == null -> emptySet()
                state.usesIndividualScores() -> buildSet {
                    add(declarerSeat)
                    if (!state.solo && partnerSeat != null) add(partnerSeat)
                }
                else -> state.players
                    .filter { it.teamId == state.declaringTeam }
                    .map { it.seat }
                    .toSet()
            }
            val roleEn = when {
                declarerSeat == placement.seat -> "DECLARER"
                partnerSeat == placement.seat -> "PARTNER"
                declarerSeat != null && placement.seat !in declaringSeats -> "DEFENDING"
                declarerSeat != null -> "DECLARING"
                player.isBot -> "BOT"
                else -> "HUMAN"
            }
            val roleFa = when (roleEn) {
                "DECLARER" -> "حاکم"
                "PARTNER" -> "شریک"
                "DECLARING" -> "حاکم"
                "DEFENDING" -> "مدافع"
                "BOT" -> "ربات"
                else -> "انسان"
            }
            // Compact plaques reserve the role tag row across the full plaque
            // width; the name column then no longer needs the bilingual role
            // line that used to ellipsize "DECLARING"/"DEFENDING".
            // Only the narrow side/mid plaques need the tag row: the wider
            // top plaques can keep the inline bilingual role line, and their
            // shorter arches have no room for an extra row.
            val showRoleTag = placement.compact && box.width <= 0.31f && (
                roleEn == "DECLARER" ||
                    roleEn == "PARTNER" ||
                    roleEn == "DECLARING" ||
                    roleEn == "DEFENDING"
                )

            Box(
                modifier = Modifier
                    .offset(x = stageW * box.left, y = stageH * box.top)
                    .size(stageW * box.width, stageH * box.height)
                    .shelemAnchor("seat:${placement.seat}", anchors),
            ) {
                ShelemCinemaSeatFrame(
                    name = player.name,
                    roleEn = roleEn,
                    roleFa = roleFa,
                    avatarId = player.avatarId,
                    stats = listOf(
                        ShelemCinemaSeatStat(
                            value = strings.digits(cardsValue),
                            labelEn = strings.cardsShort,
                            labelFa = strings.cardsShort,
                        ),
                        ShelemCinemaSeatStat(
                            value = strings.digits(points),
                            labelEn = strings.pointsShort,
                            labelFa = strings.pointsShort,
                        ),
                        ShelemCinemaSeatStat(
                            value = strings.digits(tricks),
                            labelEn = strings.tricksShort,
                            labelFa = strings.tricksShort,
                        ),
                    ),
                    modifier = Modifier.fillMaxSize(),
                    isActive = state.currentSeat == placement.seat &&
                        state.phase != ShelemPhase.HAND_SCORING &&
                        state.phase != ShelemPhase.MATCH_OVER,
                    isBot = player.isBot,
                    compact = placement.compact,
                    isDeclarer = state.declarerSeat == placement.seat,
                    isPartner = state.partnerSeat == placement.seat,
                    isPassed = player.hasPassed,
                    bid = player.bid,
                    bidText = if (player.bid > 0) strings.digits(player.bid) else null,
                    tagEn = if (showRoleTag) roleEn else null,
                    tagFa = if (showRoleTag) roleFa else null,
                    isPersian = strings.isPersian,
                )
                val gatherWinner = motion.gather?.winnerSeat == placement.seat
                if (gatherWinner) {
                    Box(
                        Modifier
                            .matchParentSize()
                            .border(
                                width = 1.4.dp,
                                color = ShelemMajlisColor.BrassHi.copy(
                                    alpha = (0.9f * (1f - gatherValue)).coerceIn(0f, 0.9f),
                                ),
                                shape = ShelemMajlisShape.arch(),
                            ),
                    )
                }
                if (landingWindow != null) {
                    val flash = 1f - landingWindow
                    Box(
                        Modifier
                            .matchParentSize()
                            .border(
                                width = 1.4.dp,
                                color = ShelemMajlisColor.BrassHi.copy(alpha = 0.8f * flash),
                                shape = ShelemMajlisShape.arch(),
                            ),
                    )
                }
            }
        }

        // Deal landing seals are drawn after the plaques so the arch corner
        // never clips them and the +N token is never hidden under a plaque.
        placements.forEach { placement ->
            val landingWindow = dealPlan?.landingWindow(placement.seat, dealElapsed)
                ?: return@forEach
            val step = dealPlan?.stepForSeat(placement.seat) ?: return@forEach
            Box(
                modifier = Modifier
                    .offset(
                        x = stageW * placement.slotX - 24.dp,
                        y = stageH * placement.slotY - 58.dp,
                    )
                    .width(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .alpha((1f - landingWindow).coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(ShelemMajlisColor.ParchmentHi)
                        .border(
                            0.6.dp,
                            ShelemMajlisColor.BrassRule,
                            RoundedCornerShape(2.dp),
                        )
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                ) {
                    Text(
                        text = "+${strings.digits(step.count)}",
                        color = ShelemMajlisColor.Ink,
                        style = ShelemMajlisType.leader(
                            ShelemMajlisColor.Ink,
                            6.5.sp,
                            0.08.em,
                            FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }

        // Trick gather seal at the winner.
        val activeGather = motion.gather
        if (activeGather != null) {
            val winner = placements.firstOrNull { it.seat == activeGather.winnerSeat }
            val fx = winner?.plaque?.centerX ?: winner?.slotX ?: 0.5f
            val fy = winner?.plaque?.top ?: ((winner?.slotY ?: 0.8f) - 0.06f)
            val sealAlpha = when {
                gatherValue < 0.22f -> gatherValue / 0.22f
                gatherValue > 0.72f -> ((1f - gatherValue) / 0.28f).coerceIn(0f, 1f)
                else -> 1f
            }.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .offset(x = stageW * fx - 27.dp, y = stageH * fy - 13.dp)
                    .alpha(sealAlpha)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ShelemMajlisColor.ParchmentHi)
                    .border(
                        0.8.dp,
                        ShelemMajlisColor.BrassRule,
                        RoundedCornerShape(2.dp),
                    )
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "+${strings.digits(activeGather.trick.points)}",
                    color = ShelemMajlisColor.Ink,
                    style = ShelemMajlisType.scoreFigure(ShelemMajlisColor.Ink, 12.sp),
                    maxLines = 1,
                )
            }
        }

        // Film-leader stage mark.
        Text(
            text = "${strings.scene} ${strings.digits(state.roundNumber)} · " +
                "${strings.take} ${strings.digits(state.completedTricks.size + 1)}",
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 8.dp),
            color = ShelemMajlisColor.Bone.copy(alpha = 0.72f),
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.Bone.copy(alpha = 0.72f),
                6.sp,
                0.16.em,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ShelemTrumpRosette(
    suit: ShelemSuit?,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
) {
    val description = if (suit != null) {
        "${strings.trump}: ${strings.suitName(suit)}"
    } else {
        strings.noTrumpYet
    }
    Box(
        modifier = modifier
            .semantics { contentDescription = description }
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(
                        ShelemMajlisColor.ParchmentHi,
                        ShelemMajlisColor.Parchment,
                        ShelemMajlisColor.ParchmentLo,
                    ),
                ),
            )
            .border(1.dp, ShelemMajlisColor.BrassDeep.copy(alpha = 0.75f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.5f),
                radius = size.minDimension * 0.42f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(0.7.dp.toPx()),
            )
            drawCircle(
                color = ShelemMajlisColor.Ink.copy(alpha = 0.18f),
                radius = size.minDimension * 0.34f,
                style = androidx.compose.ui.graphics.drawscope.Stroke(0.6.dp.toPx()),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ShelemSuitSigil(
                suit = suit,
                modifier = Modifier.size(24.dp),
                color = if (suit == null) ShelemMajlisColor.InkSoft else null,
            )
            Text(
                text = if (strings.isPersian) strings.trump else strings.trump.uppercase(),
                color = ShelemMajlisColor.InkSoft,
                style = ShelemMajlisType.leader(
                    ShelemMajlisColor.InkSoft,
                    5.sp,
                    0.1.em,
                ),
                maxLines = 1,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Phase console
// ---------------------------------------------------------------------------

@Composable
private fun ShelemPhaseConsole(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewer: ShelemPlayer?,
    canAct: Boolean,
    currentPlayer: ShelemPlayer?,
    draft: com.example.games.shelem.model.ShelemBidDraft,
    onDraftChange: (com.example.games.shelem.model.ShelemBidDraft) -> Unit,
    selectedDiscard: Set<String>,
    onDispatch: (ShelemAction) -> Unit,
    onConfirmDiscard: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val leader = consoleLeader(state.phase)
    Box(modifier.padding(horizontal = 8.dp)) {
        ShelemCinemaManuscriptPanel(
            modifier = Modifier.fillMaxSize(),
            cornerRadius = 6.dp,
            contentPadding = if (compact) 2.dp else 4.dp,
            showCornerArabesques = !compact,
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShelemCinemaBilingual(
                        en = leader.first,
                        fa = leader.second,
                        modifier = Modifier.weight(1f),
                        enColor = ShelemMajlisColor.InkSoft,
                        faColor = ShelemMajlisColor.Ink,
                        enSize = 7.sp,
                        faSize = 8.5.sp,
                    )
                    Text(
                        text = consoleTag(state, strings),
                        color = ShelemMajlisColor.InkSoft,
                        style = ShelemMajlisType.leader(
                            ShelemMajlisColor.InkSoft,
                            6.5.sp,
                            0.12.em,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(if (compact) 0.dp else 4.dp))
                when (state.phase) {
                    ShelemPhase.BIDDING -> {
                        if (canAct && viewer != null && draft.isEmpty) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = strings.noLegalBid,
                                    color = ShelemMajlisColor.Crimson,
                                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                )
                            }
                        } else if (canAct && viewer != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShelemCinemaBidStepper(
                                    value = strings.digits(draft.value),
                                    onMinus = { onDraftChange(draft.decrease()) },
                                    onPlus = { onDraftChange(draft.increase()) },
                                    minusEnabled = draft.canDecrease,
                                    plusEnabled = draft.canIncrease,
                                    valueDescription = strings.bidValueAnnouncement(
                                        value = draft.value,
                                        minimum = draft.minimumAmount
                                            ?: state.rules.minimumBid,
                                        maximum = draft.maximumAmount
                                            ?: state.rules.maxBid,
                                    ),
                                    minusDescription = strings.decreaseBidBy(state.rules.bidStep),
                                    plusDescription = strings.increaseBidBy(state.rules.bidStep),
                                    valueSize = if (compact) 27.sp else 31.sp,
                                    isPersian = strings.isPersian,
                                )
                                Spacer(Modifier.width(6.dp))
                                ShelemCinemaConfirmBidButton(
                                    label = strings.confirmBid,
                                    enabled = ShelemBiddingRules.canSubmit(
                                        draft = draft,
                                        rules = state.rules,
                                        bidding = state.bidding,
                                        seat = viewer.seat,
                                        canAct = canAct,
                                    ),
                                    onClick = {
                                        onDispatch(ShelemAction.Bid(viewer.seat, draft.value))
                                    },
                                    width = 100.dp,
                                    description = strings.confirmBidValue(draft.value),
                                    isPersian = strings.isPersian,
                                )
                                Spacer(Modifier.width(6.dp))
                                ShelemCinemaGhostButton(
                                    label = strings.pass,
                                    enabled = !draft.isEmpty && ShelemBiddingRules.passEnabled(
                                        bidding = state.bidding,
                                        seat = viewer.seat,
                                        canAct = canAct,
                                    ),
                                    onClick = {
                                        onDispatch(ShelemAction.Pass(viewer.seat))
                                    },
                                    width = 54.dp,
                                    description = strings.pass,
                                    isPersian = strings.isPersian,
                                )
                            }
                            Spacer(Modifier.height(if (compact) 0.dp else 1.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (draft.isEmpty) {
                                        strings.noLegalBid
                                    } else {
                                        strings.minMaxLine(
                                            minimum = draft.minimumAmount
                                                ?: state.rules.minimumBid,
                                            maximum = draft.maximumAmount
                                                ?: state.rules.maxBid,
                                        )
                                    },
                                    color = ShelemMajlisColor.InkSoft,
                                    style = ShelemMajlisType.leader(
                                        ShelemMajlisColor.InkSoft,
                                        6.5.sp,
                                        0.1.em,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                ShelemShelemShortcut(
                                    label = strings.shelemShortcut,
                                    enabled = draft.isWithinBounds && !draft.isAtMaximum,
                                    onClick = { onDraftChange(draft.setToSlam()) },
                                )
                            }
                        } else {
                            ShelemConsoleWaiting(
                                strings = strings,
                                currentPlayer = currentPlayer,
                                text = currentPlayer?.let { strings.toBid(it.name) }
                                    ?: strings.waitingForBid,
                                highestBid = state.bidding?.highestBid ?: 0,
                            )
                        }
                    }

                    ShelemPhase.PARTNER_SELECTION -> {
                        if (canAct && viewer != null && state.declarerSeat == viewer.seat) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                state.partnerState?.let { partner ->
                                    state.players
                                        .filter {
                                            it.seat != viewer.seat &&
                                                partner.isEligible(it.seat)
                                        }
                                        .forEach { candidate ->
                                            ShelemCinemaGhostButton(
                                                label = candidate.name,
                                                enabled = true,
                                                onClick = {
                                                    onDispatch(
                                                        ShelemAction.ProposePartner(
                                                            viewer.seat,
                                                            candidate.seat,
                                                        ),
                                                    )
                                                },
                                                width = 92.dp,
                                                description = candidate.name,
                                                isPersian = strings.isPersian,
                                            )
                                        }
                                }
                                ShelemCinemaGhostButton(
                                    label = strings.goSolo,
                                    enabled = true,
                                    onClick = { onDispatch(ShelemAction.GoSolo(viewer.seat)) },
                                    width = 92.dp,
                                    description = strings.goSolo,
                                    isPersian = strings.isPersian,
                                )
                            }
                        } else {
                            ShelemConsoleWaiting(
                                strings = strings,
                                currentPlayer = currentPlayer,
                                text = null,
                                highestBid = 0,
                            )
                        }
                    }

                    ShelemPhase.PARTNER_RESPONSE -> {
                        val pending = state.partnerState?.pendingCandidateSeat
                        if (canAct && viewer != null && pending == viewer.seat) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShelemCinemaConfirmBidButton(
                                    label = strings.accept,
                                    enabled = true,
                                    onClick = {
                                        onDispatch(
                                            ShelemAction.RespondPartner(viewer.seat, true),
                                        )
                                    },
                                    width = 96.dp,
                                    description = strings.accept,
                                    isPersian = strings.isPersian,
                                )
                                ShelemCinemaGhostButton(
                                    label = strings.decline,
                                    enabled = true,
                                    onClick = {
                                        onDispatch(
                                            ShelemAction.RespondPartner(viewer.seat, false),
                                        )
                                    },
                                    width = 96.dp,
                                    description = strings.decline,
                                    isPersian = strings.isPersian,
                                )
                            }
                        } else {
                            ShelemConsoleWaiting(
                                strings = strings,
                                currentPlayer = currentPlayer,
                                text = null,
                                highestBid = 0,
                            )
                        }
                    }

                    ShelemPhase.WIDOW_DISCARD -> {
                        if (canAct && viewer != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = strings.buryCount(state.rules.widowSize),
                                        color = ShelemMajlisColor.Ink,
                                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                                        fontSize = if (compact) 16.sp else 18.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = "${strings.selectedCount} " +
                                            "${strings.digits(selectedDiscard.size)} / " +
                                            strings.digits(state.rules.widowSize),
                                        color = ShelemMajlisColor.InkSoft,
                                        style = ShelemMajlisType.leader(
                                            ShelemMajlisColor.InkSoft,
                                            6.5.sp,
                                            0.1.em,
                                        ),
                                        maxLines = 1,
                                    )
                                }
                                ShelemCinemaConfirmBidButton(
                                    label = strings.burySelectedShort,
                                    enabled = selectedDiscard.size == state.rules.widowSize,
                                    onClick = onConfirmDiscard,
                                    width = 150.dp,
                                    description = strings.burySelected,
                                    isPersian = strings.isPersian,
                                )
                            }
                        } else {
                            ShelemConsoleWaiting(
                                strings = strings,
                                currentPlayer = currentPlayer,
                                text = null,
                                highestBid = 0,
                            )
                        }
                    }

                    ShelemPhase.SOLO_TRUMP -> {
                        if (canAct && viewer != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ShelemSuit.entries.forEach { suit ->
                                    ShelemSuitChoice(
                                        suit = suit,
                                        strings = strings,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp),
                                        onClick = {
                                            onDispatch(
                                                ShelemAction.DeclareTrump(viewer.seat, suit),
                                            )
                                        },
                                    )
                                }
                            }
                        } else {
                            ShelemConsoleWaiting(
                                strings = strings,
                                currentPlayer = currentPlayer,
                                text = null,
                                highestBid = 0,
                            )
                        }
                    }

                    ShelemPhase.PLAYING -> {
                        ShelemPlayCue(
                            state = state,
                            strings = strings,
                            canAct = canAct,
                            currentPlayer = currentPlayer,
                        )
                    }

                    ShelemPhase.HAND_SCORING,
                    ShelemPhase.MATCH_OVER,
                    -> {
                        Text(
                            text = strings.phaseLabel(state.phase),
                            color = ShelemMajlisColor.Ink,
                            fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShelemShelemShortcut(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(70.dp)
            .height(22.dp)
            .alpha(if (enabled) 1f else 0.4f)
            .clip(RoundedCornerShape(2.dp))
            .border(
                width = 0.8.dp,
                color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.65f),
                shape = RoundedCornerShape(2.dp),
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = ShelemMajlisColor.InkSoft,
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.InkSoft,
                6.5.sp,
                0.12.em,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ShelemConsoleWaiting(
    strings: ShelemStringBundle,
    currentPlayer: ShelemPlayer?,
    text: String?,
    highestBid: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShelemCinemaLamp(
            active = currentPlayer != null,
            size = if (currentPlayer?.isBot == true) 6.dp else 7.dp,
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = text ?: currentPlayer?.let { strings.waitingForPlayer(it.name) }
                    ?: strings.waitingForOthers,
                color = ShelemMajlisColor.Ink,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (highestBid > 0) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(ShelemMajlisColor.Lacquer)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text(
                    text = "${strings.highBid} ${strings.digits(highestBid)}",
                    color = ShelemMajlisColor.BrassHi,
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.BrassHi,
                        6.5.sp,
                        0.1.em,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ShelemSuitChoice(
    suit: ShelemSuit,
    strings: ShelemStringBundle,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .background(ShelemMajlisColor.ParchmentHi.copy(alpha = 0.6f))
            .border(
                width = 1.dp,
                color = ShelemMajlisColor.BrassDeep.copy(alpha = 0.6f),
                shape = RoundedCornerShape(3.dp),
            )
            .clickable(role = Role.Button) {
                haptics.cardTap()
                onClick()
            }
            .semantics {
                contentDescription = "${strings.trump}: ${strings.suitName(suit)}"
            }
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        ShelemSuitSigil(suit = suit, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(3.dp))
        Text(
            text = strings.suitName(suit),
            color = ShelemMajlisColor.Ink,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            fontSize = 8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ShelemPlayCue(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    canAct: Boolean,
    currentPlayer: ShelemPlayer?,
) {
    val trick = state.currentTrick
    val cue = when {
        canAct && state.firstLeadPending -> "${strings.yourCue} · ${strings.openingLead}"
        canAct && trick?.plays?.isNotEmpty() == true -> trick.leadSuit?.let {
            strings.yourCueFollow(strings.suitName(it))
        } ?: strings.freePlay

        canAct -> strings.yourCue
        currentPlayer?.isBot == true -> strings.botThinking
        currentPlayer != null -> strings.waitingForPlayer(currentPlayer.name)
        else -> strings.waitingForOthers
    }
    val trickPoints = trick?.plays
        ?.takeIf { it.isNotEmpty() }
        ?.sumOf { it.card.points }
        ?.plus(5)
        ?: 0
    val trump = state.trumpSuit

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ShelemCinemaLamp(active = canAct, size = 7.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = cue,
                color = if (canAct) ShelemMajlisColor.Ink else ShelemMajlisColor.InkSoft,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                fontSize = 12.sp,
                fontWeight = if (canAct) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${strings.trickPoints} ${strings.digits(trickPoints)}",
                color = ShelemMajlisColor.InkSoft,
                style = ShelemMajlisType.leader(
                    ShelemMajlisColor.InkSoft,
                    6.sp,
                    0.1.em,
                ),
                maxLines = 1,
            )
        }
        if (trump != null) {
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ShelemSuitSigil(suit = trump, modifier = Modifier.size(18.dp))
                Text(
                    text = strings.suitName(trump),
                    color = ShelemMajlisColor.InkSoft,
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.InkSoft,
                        5.5.sp,
                        0.08.em,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

private fun consoleLeader(phase: ShelemPhase): Pair<String, String> = when (phase) {
    ShelemPhase.BIDDING -> "THE AUCTION" to "حراج"
    ShelemPhase.PARTNER_SELECTION,
    ShelemPhase.PARTNER_RESPONSE,
    -> "THE PARTNER" to "شریک"
    ShelemPhase.WIDOW_DISCARD -> "THE BURY" to "دفن"
    ShelemPhase.SOLO_TRUMP -> "THE TRUMP" to "حکم"
    ShelemPhase.PLAYING -> "THE PLAY" to "بازی"
    ShelemPhase.HAND_SCORING -> "THE SCORE" to "امتیاز"
    ShelemPhase.MATCH_OVER -> "THE MATCH" to "مسابقه"
}

private fun consoleTag(state: ShelemMatchState, strings: ShelemStringBundle): String =
    when (state.phase) {
        ShelemPhase.BIDDING -> {
            val highest = state.bidding?.highestBid ?: 0
            if (highest > 0) {
                "HIGH ${strings.digits(highest)}"
            } else {
                "OPEN ${strings.digits(state.rules.minimumBid)}"
            }
        }

        ShelemPhase.PARTNER_SELECTION,
        ShelemPhase.PARTNER_RESPONSE,
        -> "3 V 2"

        ShelemPhase.WIDOW_DISCARD -> "BURY ${strings.digits(state.rules.widowSize)}"
        ShelemPhase.SOLO_TRUMP -> "TRUMP"
        ShelemPhase.PLAYING -> "TRICK ${strings.digits(state.completedTricks.size + 1)}"
        ShelemPhase.HAND_SCORING -> "SCORED"
        ShelemPhase.MATCH_OVER -> "FINAL"
    }

// ---------------------------------------------------------------------------
// Hand shelf
// ---------------------------------------------------------------------------

@Composable
private fun ShelemPortraitHandShelf(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewer: ShelemPlayer?,
    viewerHand: List<ShelemCard>,
    legalCards: Set<String>,
    selectedDiscard: Set<String>,
    canAct: Boolean,
    skin: ShelemDeckSkin,
    anchors: ShelemAnchors,
    dealPlan: ShelemDealPlan?,
    dealProgress: ShelemFloatAnimation,
    reduceMotion: Boolean,
    dealPending: Boolean,
    compact: Boolean,
    modifier: Modifier = Modifier,
    onCardClick: (ShelemCard) -> Unit,
    onDiscardToggle: (ShelemCard) -> Unit,
) {
    Column(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    listOf(
                        ShelemMajlisColor.Lacquer,
                        ShelemMajlisColor.Ebony,
                    ),
                ),
            )
            .drawBehind {
                drawLine(
                    color = ShelemMajlisColor.Brass.copy(alpha = 0.28f),
                    start = androidx.compose.ui.geometry.Offset(0f, 0f),
                    end = androidx.compose.ui.geometry.Offset(size.width, 0f),
                    strokeWidth = 0.8.dp.toPx(),
                )
            },
    ) {
        ShelemHandIdentityStrip(
            state = state,
            strings = strings,
            viewer = viewer,
            viewerHand = viewerHand,
            compact = compact,
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) 22.dp else 24.dp),
        )
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {
            if (viewer == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = strings.waitingForOthers,
                        color = ShelemMajlisColor.Bone.copy(alpha = 0.55f),
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
            } else {
                ShelemFanRow(
                    viewport = maxWidth,
                    cards = viewerHand,
                    strings = strings,
                    skin = skin,
                    selectedDiscard = selectedDiscard,
                    legalCards = legalCards,
                    canAct = canAct,
                    phase = state.phase,
                    anchors = anchors,
                    dealPlan = dealPlan,
                    dealProgress = dealProgress,
                    reduceMotion = reduceMotion,
                    dealPending = dealPending,
                    compact = compact,
                    onCardClick = onCardClick,
                    onDiscardToggle = onDiscardToggle,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (compact) (if (state.usesIndividualScores()) 8.dp else 10.dp) else 12.dp)
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${strings.hand} · ${strings.cards(viewerHand.size)}",
                color = ShelemMajlisColor.Bone.copy(alpha = 0.5f),
                style = ShelemMajlisType.leader(
                    ShelemMajlisColor.Bone.copy(alpha = 0.5f),
                    6.sp,
                    0.14.em,
                ),
                maxLines = 1,
            )
            ShelemCinemaDiamond(size = 2.dp)
            Text(
                text = "${strings.pointsShort} ${strings.digits(viewer?.capturedCardPoints ?: 0)}",
                color = ShelemMajlisColor.Bone.copy(alpha = 0.5f),
                style = ShelemMajlisType.leader(
                    ShelemMajlisColor.Bone.copy(alpha = 0.5f),
                    6.sp,
                    0.14.em,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ShelemHandIdentityStrip(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewer: ShelemPlayer?,
    viewerHand: List<ShelemCard>,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val role = when {
        viewer == null -> null
        state.declarerSeat == viewer.seat -> ShelemSideRole.DECLARING
        state.partnerSeat == viewer.seat -> ShelemSideRole.DECLARING
        state.declaringTeam != null -> ShelemSideRole.DEFENDING
        state.bidding?.highestBidderSeat == viewer.seat -> ShelemSideRole.LEADING_BID
        else -> ShelemSideRole.FIELD
    }
    val viewerIsPartner = viewer != null && state.partnerSeat == viewer.seat
    val roleColor = when {
        viewerIsPartner -> ShelemMajlisColor.Lapis
        role == ShelemSideRole.DECLARING -> ShelemMajlisColor.Crimson
        role == ShelemSideRole.DEFENDING -> ShelemMajlisColor.Lapis
        role == ShelemSideRole.LEADING_BID -> ShelemMajlisColor.Lacquer
        role == ShelemSideRole.FIELD -> ShelemMajlisColor.InkSoft
        else -> ShelemMajlisColor.InkSoft
    }
    val roleLabel = when (role) {
        ShelemSideRole.DECLARING -> if (state.partnerSeat == viewer?.seat) strings.partner else strings.declaringShort
        ShelemSideRole.DEFENDING -> strings.defendingShort
        ShelemSideRole.LEADING_BID -> strings.leadingBid
        ShelemSideRole.FIELD -> strings.fieldLabel
        null -> strings.waiting
    }
    val tricks = if (viewer == null) 0 else if (state.usesIndividualScores()) {
        state.completedTricks.count { it.winnerSeat == viewer.seat }
    } else {
        state.totalTricksCaptured(viewer.teamId)
    }

    ShelemCinemaManuscriptPanel(
        modifier = modifier,
        cornerRadius = 4.dp,
        contentPadding = 0.dp,
        showCornerArabesques = false,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(2.dp))
                    .background(roleColor)
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            ) {
                Text(
                    text = if (strings.isPersian) roleLabel else roleLabel.uppercase(),
                    color = ShelemMajlisColor.ParchmentHi,
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.ParchmentHi,
                        5.5.sp,
                        0.1.em,
                        FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                text = "${strings.you} · ${viewer?.name ?: strings.waiting}",
                color = ShelemMajlisColor.Ink,
                fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                fontSize = if (compact) 10.sp else 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            ShelemIdentityStat(strings.digits(viewerHand.size), strings.cardsShort, strings, compact)
            Spacer(Modifier.width(6.dp))
            ShelemIdentityStat(
                strings.digits(viewer?.capturedCardPoints ?: 0),
                strings.pointsShort,
                strings,
                compact,
            )
            Spacer(Modifier.width(6.dp))
            ShelemIdentityStat(strings.digits(tricks), strings.tricksShort, strings, compact)
        }
    }
}

@Composable
private fun ShelemIdentityStat(
    value: String,
    label: String,
    strings: ShelemStringBundle,
    compact: Boolean,
) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = value,
            color = ShelemMajlisColor.Ink,
            style = if (strings.isPersian) {
                ShelemMajlisType.faFigure(ShelemMajlisColor.Ink, if (compact) 8.sp else 9.sp)
            } else {
                ShelemMajlisType.scoreFigure(ShelemMajlisColor.Ink, if (compact) 8.sp else 9.sp)
            },
            maxLines = 1,
        )
        Text(
            text = if (strings.isPersian) label else label.uppercase(),
            color = ShelemMajlisColor.InkSoft,
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.InkSoft,
                4.5.sp,
                0.08.em,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ShelemFanRow(
    viewport: Dp,
    cards: List<ShelemCard>,
    strings: ShelemStringBundle,
    skin: ShelemDeckSkin,
    selectedDiscard: Set<String>,
    legalCards: Set<String>,
    canAct: Boolean,
    phase: ShelemPhase,
    anchors: ShelemAnchors,
    dealPlan: ShelemDealPlan?,
    dealProgress: ShelemFloatAnimation,
    reduceMotion: Boolean,
    dealPending: Boolean,
    compact: Boolean,
    onCardClick: (ShelemCard) -> Unit,
    onDiscardToggle: (ShelemCard) -> Unit,
) {
    val count = cards.size
    val metrics = shelemFanMetrics(count = count, viewport = viewport, compact = compact)
    val cardWidth = metrics.cardWidth
    val step = metrics.step
    val natural = metrics.naturalWidth
    val scrollable = metrics.scrollable
    val scrollState = rememberScrollState()
    val center = (count - 1) / 2f
    val revealed = if (dealPlan != null) {
        dealProgress.value * dealPlan.totalMs >= dealPlan.localRevealAtMs
    } else {
        !dealPending
    }
    val unfurl = remember { Animatable(1f) }
    LaunchedEffect(dealPlan?.token) {
        if (dealPlan != null && !reduceMotion) unfurl.snapTo(0f)
    }
    LaunchedEffect(revealed, dealPlan?.token) {
        if (revealed && unfurl.value < 1f) {
            if (reduceMotion) {
                unfurl.snapTo(1f)
            } else {
                unfurl.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = ShelemMajlisMotion.UnfurlMs,
                        easing = ShelemMajlisMotion.FlightEasing,
                    ),
                )
            }
        }
    }
    val unfurlValue = if (revealed) unfurl.value else 0f
    val arcMax = if (compact) 6f else 12f

    Box(Modifier.fillMaxSize().shelemAnchor("handShelf", anchors)) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (scrollable) Modifier.horizontalScroll(scrollState) else Modifier)
                .then(
                    if (scrollable) {
                        Modifier.width(natural + 36.dp)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                ),
        ) {
            val startX = if (scrollable) 18.dp else (viewport - natural) / 2f
            cards.forEachIndexed { index, card ->
                val progress = ((unfurlValue * (count + 6f) - index) / 1f)
                    .coerceIn(0f, 1f)
                val rotation = ((index - center) * 1.6f).coerceIn(-12f, 12f) * progress
                val normalized = if (center <= 0f) 0f else abs(index - center) / center
                val arc = (normalized * normalized * arcMax).dp
                val selected = selectedDiscard.contains(card.id)
                val lift = if (selected) (-7).dp else 0.dp
                val y = 1.dp + arc + lift + 26.dp * (1f - progress)
                val playingCue = canAct && phase == ShelemPhase.PLAYING
                val enabled = when {
                    phase == ShelemPhase.WIDOW_DISCARD -> canAct
                    phase == ShelemPhase.PLAYING -> !playingCue || card.id in legalCards
                    else -> true
                }
                val clickable = when {
                    phase == ShelemPhase.WIDOW_DISCARD -> canAct
                    phase == ShelemPhase.PLAYING -> playingCue && card.id in legalCards
                    else -> false
                }
                Box(
                    modifier = Modifier
                        .offset(x = startX + step * index, y = y)
                        .width(cardWidth)
                        .zIndex(if (selected) 100f else index.toFloat())
                        .graphicsLayer {
                            alpha = progress
                            rotationZ = rotation
                        }
                        .shelemHandAnchor(card.id, anchors),
                ) {
                    ShelemCardFace(
                        card = card,
                        skin = skin,
                        isPersian = strings.isPersian,
                        selected = selected,
                        enabled = enabled,
                        onClick = if (clickable) {
                            {
                                if (phase == ShelemPhase.WIDOW_DISCARD) {
                                    onDiscardToggle(card)
                                } else {
                                    onCardClick(card)
                                }
                            }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        showPointBadge = false,
                    )
                }
            }
        }
        if (scrollable) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(ShelemMajlisColor.Lacquer, Color.Transparent),
                        ),
                    ),
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .width(16.dp)
                    .fillMaxHeight()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Transparent, ShelemMajlisColor.Lacquer),
                        ),
                    ),
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Bottom leader
// ---------------------------------------------------------------------------

@Composable
private fun ShelemBottomLeader(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    dealing: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.padding(horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${strings.scene} ${strings.digits(state.roundNumber)} · " +
                "${strings.take} ${strings.digits(state.completedTricks.size + 1)}",
            color = ShelemMajlisColor.Bone.copy(alpha = 0.72f),
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.Bone.copy(alpha = 0.72f),
                6.sp,
                0.16.em,
            ),
            maxLines = 1,
        )
        ShelemCinemaDiamond(size = 2.dp)
        Text(
            text = if (dealing) {
                strings.dealing
            } else {
                "${strings.targetLabel} ${strings.digits(state.rules.targetScore)}"
            },
            color = ShelemMajlisColor.Bone.copy(alpha = 0.72f),
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.Bone.copy(alpha = 0.72f),
                6.sp,
                0.16.em,
            ),
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Closed screen
// ---------------------------------------------------------------------------

@Composable
private fun ShelemMatchClosedScreen(
    strings: ShelemStringBundle,
    deckSkin: ShelemDeckSkin,
    tableTheme: ShelemTableTheme,
    onExit: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        ShelemCarpetBackdrop(theme = tableTheme, modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth(0.86f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                ShelemMajlisColor.ParchmentHi,
                                ShelemMajlisColor.Parchment,
                                ShelemMajlisColor.ParchmentLo,
                            ),
                        ),
                    )
                    .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp))
                    .padding(22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ShelemCardBack(skin = deckSkin, modifier = Modifier.width(82.dp))
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = strings.matchClosed,
                        color = ShelemMajlisColor.Ink,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = strings.matchClosedBody,
                        color = ShelemMajlisColor.InkSoft,
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        textAlign = TextAlign.Center,
                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = onExit,
                        modifier = Modifier.height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemMajlisColor.Brass,
                            contentColor = ShelemMajlisColor.Ink,
                        ),
                        shape = RoundedCornerShape(3.dp),
                    ) {
                        Text(
                            text = strings.backToLobby,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Privacy curtain
// ---------------------------------------------------------------------------

@Composable
fun ShelemPrivacyCurtain(
    player: ShelemPlayer?,
    strings: ShelemStringBundle,
    onReady: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2080605)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ShelemMajlisColor.ParchmentHi,
                            ShelemMajlisColor.Parchment,
                            ShelemMajlisColor.ParchmentLo,
                        ),
                    ),
                )
                .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp))
                .padding(22.dp),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = ShelemMajlisColor.Ink.copy(alpha = 0.18f),
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - inset * 2f,
                        size.height - inset * 2f,
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(0.8.dp.toPx()),
                )
            }
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShelemCinemaLamp(active = true, size = 6.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "THE CURTAIN",
                        color = ShelemMajlisColor.InkSoft,
                        style = ShelemMajlisType.leader(
                            ShelemMajlisColor.InkSoft,
                            7.sp,
                            0.18.em,
                            FontWeight.Bold,
                        ),
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = strings.privacyCurtainTitle,
                    color = ShelemMajlisColor.Ink,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = player?.name ?: strings.privacyCurtainNext,
                    color = ShelemMajlisColor.Crimson,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.privacyCurtainBody,
                    color = ShelemMajlisColor.InkSoft,
                    fontSize = 11.sp,
                    lineHeight = 16.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(16.dp))
                ShelemCinemaConfirmBidButton(
                    label = strings.privacyCurtainReady,
                    enabled = true,
                    onClick = onReady,
                    width = 176.dp,
                    description = strings.privacyCurtainReady,
                    isPersian = strings.isPersian,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Hand scoring overlay
// ---------------------------------------------------------------------------

@Composable
fun ShelemHandScoringOverlay(
    summary: ShelemRoundSummary,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    isPersian: Boolean,
    isHost: Boolean,
    onNextHand: () -> Unit,
    theme: ShelemTableTheme = ShelemCosmetics.defaultTableTheme,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    val parchment = palette.parchment
    val ink = palette.parchmentInk
    val inkSoft = palette.parchmentInkSoft
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB3080605)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .heightIn(max = 660.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(parchment, palette.parchment, palette.parchmentInkSoft.copy(alpha = 0.0f)),
                    ),
                )
                .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp))
                .padding(16.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "THE SCORE",
                    color = inkSoft,
                    style = ShelemMajlisType.leader(inkSoft, 7.sp, 0.18.em, FontWeight.Bold),
                    maxLines = 1,
                )
                Text(
                    text = strings.handScoring,
                    color = ink,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = ShelemCosmetics.displayFont(isPersian),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${strings.round} ${strings.digits(summary.roundNumber)} · " +
                        strings.contractLine(summary.bid, state.rules),
                    color = inkSoft,
                    style = ShelemMajlisType.leader(inkSoft, 7.sp, 0.1.em),
                    maxLines = 1,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = when {
                        summary.slam && summary.contractMade -> strings.slam
                        summary.doubleNegative -> strings.doubleNegative
                        summary.contractMade -> strings.contractMade
                        else -> strings.contractFailed
                    },
                    color = if (summary.contractMade) {
                        ShelemMajlisColor.Jade
                    } else {
                        ShelemMajlisColor.Crimson
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(isPersian),
                )
                Spacer(Modifier.height(10.dp))
                if (state.usesIndividualScores()) {
                    state.players.forEach { player ->
                        val delta = summary.seatScoreDeltas.getOrElse(player.seat) { 0 }
                        val total = summary.cumulativeSeatScores.getOrElse(player.seat) { 0 }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = player.name,
                                color = if (player.seat == summary.declarerSeat) {
                                    ShelemMajlisColor.Crimson
                                } else {
                                    inkSoft
                                },
                                fontFamily = ShelemCosmetics.bodyFont(isPersian),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${if (delta >= 0) "+" else ""}${strings.digits(delta)}  ·  " +
                                    strings.digits(total),
                                color = if (delta >= 0) {
                                    ShelemMajlisColor.Jade
                                } else {
                                    ShelemMajlisColor.Crimson
                                },
                                fontFamily = ShelemCosmetics.bodyFont(false),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                            )
                        }
                    }
                } else {
                    SheetScoreRow(strings, summary, 0, state, ink, inkSoft)
                    Spacer(Modifier.height(4.dp))
                    SheetScoreRow(strings, summary, 1, state, ink, inkSoft)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.cumulative,
                            color = inkSoft,
                            fontFamily = ShelemCosmetics.bodyFont(isPersian),
                            fontSize = 9.sp,
                        )
                        Text(
                            text = "${strings.digits(summary.cumulativeScores.getOrElse(0) { 0 })} – " +
                                strings.digits(summary.cumulativeScores.getOrElse(1) { 0 }),
                            color = ink,
                            fontFamily = ShelemCosmetics.bodyFont(false),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                if (isHost) {
                    Button(
                        onClick = onNextHand,
                        modifier = Modifier.height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemMajlisColor.Brass,
                            contentColor = ShelemMajlisColor.Ink,
                        ),
                        shape = RoundedCornerShape(3.dp),
                    ) {
                        Text(
                            text = strings.nextHand,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(isPersian),
                        )
                    }
                } else {
                    Text(
                        text = strings.onlineWaiting,
                        color = inkSoft,
                        fontFamily = ShelemCosmetics.bodyFont(isPersian),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetScoreRow(
    strings: ShelemStringBundle,
    summary: ShelemRoundSummary,
    team: Int,
    state: ShelemMatchState,
    ink: Color,
    inkSoft: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(4.dp))
            .background(
                if (team == summary.declaringTeam) {
                    ShelemMajlisColor.Crimson.copy(alpha = 0.08f)
                } else {
                    ShelemMajlisColor.Ink.copy(alpha = 0.04f)
                },
            )
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = if (team == summary.declaringTeam) {
                    strings.declaringTeam
                } else {
                    strings.defendingTeam
                },
                color = if (team == summary.declaringTeam) {
                    ShelemMajlisColor.Crimson
                } else {
                    ink
                },
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                maxLines = 1,
            )
            Text(
                text = "${strings.cardPoints}: " +
                    strings.digits(summary.teamCardPoints.getOrElse(team) { 0 }) +
                    " · " +
                    strings.tricks(summary.teamTrickCounts.getOrElse(team) { 0 }),
                color = inkSoft,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                fontSize = 8.sp,
                maxLines = 1,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = "${if (summary.teamScoreDelta.getOrElse(team) { 0 } >= 0) "+" else ""}" +
                    strings.digits(summary.teamScoreDelta.getOrElse(team) { 0 }),
                color = if (summary.teamScoreDelta.getOrElse(team) { 0 } >= 0) {
                    ShelemMajlisColor.Jade
                } else {
                    ShelemMajlisColor.Crimson
                },
                fontFamily = ShelemCosmetics.bodyFont(false),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "${strings.total}: " +
                    strings.digits(summary.cumulativeScores.getOrElse(team) { 0 }),
                color = inkSoft,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                fontSize = 8.sp,
            )
        }
    }
}

// ---------------------------------------------------------------------------
// Match over overlay
// ---------------------------------------------------------------------------

@Composable
fun ShelemMatchOverOverlay(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onNewMatch: () -> Unit,
    onExit: () -> Unit,
) {
    val winner = state.winnerTeam
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE0080605)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .pointerInput(Unit) { detectTapGestures { } },
        )
        Box(
            modifier = Modifier
                .fillMaxWidth(0.9f)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ShelemMajlisColor.ParchmentHi,
                            ShelemMajlisColor.Parchment,
                            ShelemMajlisColor.ParchmentLo,
                        ),
                    ),
                )
                .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp))
                .padding(20.dp),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "THE MATCH",
                    color = ShelemMajlisColor.InkSoft,
                    style = ShelemMajlisType.leader(
                        ShelemMajlisColor.InkSoft,
                        7.sp,
                        0.18.em,
                        FontWeight.Bold,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = strings.matchOver,
                    color = ShelemMajlisColor.Ink,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(4.dp))
                val winnerName = state.winnerSeat?.let { state.playerAt(it)?.name }
                    ?: winner?.let { team ->
                        state.players.firstOrNull { it.teamId == team }?.name
                    }
                Text(
                    text = if (winnerName != null) {
                        "$winnerName ${strings.teamWins}"
                    } else {
                        strings.targetReached
                    },
                    color = ShelemMajlisColor.Crimson,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                Spacer(Modifier.height(10.dp))
                if (state.usesIndividualScores()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        state.players
                            .sortedByDescending { state.seatScore(it.seat) }
                            .forEach { player ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = player.name,
                                        color = ShelemMajlisColor.InkSoft,
                                        fontSize = 10.sp,
                                        fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = strings.digits(state.seatScore(player.seat)),
                                        color = ShelemMajlisColor.Ink,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = ShelemCosmetics.bodyFont(false),
                                    )
                                }
                            }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        TeamFinalScore(strings, state, 0)
                        TeamFinalScore(strings, state, 1)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onNewMatch,
                        modifier = Modifier.height(44.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShelemMajlisColor.Brass,
                            contentColor = ShelemMajlisColor.Ink,
                        ),
                        shape = RoundedCornerShape(3.dp),
                    ) {
                        Text(
                            text = strings.playAgain,
                            fontWeight = FontWeight.Bold,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                    TextButton(
                        onClick = onExit,
                        modifier = Modifier.height(44.dp),
                    ) {
                        Text(
                            text = strings.backToLobby,
                            color = ShelemMajlisColor.InkSoft,
                            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamFinalScore(
    strings: ShelemStringBundle,
    state: ShelemMatchState,
    team: Int,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = if (team == state.declaringTeam) {
                strings.declaringTeam
            } else {
                strings.defendingTeam
            },
            color = ShelemMajlisColor.InkSoft,
            fontSize = 8.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            maxLines = 1,
        )
        Text(
            text = strings.digits(state.teamScores.getOrElse(team) { 0 }),
            color = ShelemMajlisColor.Ink,
            fontSize = 24.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.displayFont(false),
        )
    }
}

// ---------------------------------------------------------------------------
// Dialogs
// ---------------------------------------------------------------------------

@Composable
private fun ShelemParchmentDialog(
    title: String,
    icon: ImageVector,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 660.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ShelemMajlisColor.ParchmentHi,
                            ShelemMajlisColor.Parchment,
                            ShelemMajlisColor.ParchmentLo,
                        ),
                    ),
                )
                .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp)),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = ShelemMajlisColor.Ink.copy(alpha = 0.18f),
                    topLeft = androidx.compose.ui.geometry.Offset(inset, inset),
                    size = androidx.compose.ui.geometry.Size(
                        size.width - inset * 2f,
                        size.height - inset * 2f,
                    ),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(0.8.dp.toPx()),
                )
            }
            Column(Modifier.fillMaxWidth().padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = ShelemMajlisColor.Ink,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title,
                        color = ShelemMajlisColor.Ink,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = ShelemCosmetics.displayFont(strings.isPersian),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .clickable(onClick = onDismiss)
                            .semantics { contentDescription = strings.close },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = null,
                            tint = ShelemMajlisColor.InkSoft,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                ShelemCinemaHairline(diamond = true)
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 540.dp)
                        .verticalScroll(rememberScrollState()),
                    content = content,
                )
            }
        }
    }
}

@Composable
fun ShelemRulesDialog(
    strings: ShelemStringBundle,
    rules: com.example.games.shelem.model.ShelemRules,
    onDismiss: () -> Unit,
) {
    ShelemParchmentDialog(
        title = strings.rules,
        icon = Icons.Filled.MenuBook,
        strings = strings,
        onDismiss = onDismiss,
    ) {
        Text(
            text = strings.rulesIntro,
            color = ShelemMajlisColor.InkSoft,
            fontSize = 10.sp,
            lineHeight = 15.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
        )
        Spacer(Modifier.height(12.dp))
        strings.rulesSections(rules).forEach { (title, body) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .width(3.dp)
                        .height(12.dp)
                        .background(ShelemMajlisColor.Crimson),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = title,
                    color = ShelemMajlisColor.Ink,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
            }
            Text(
                text = body,
                color = ShelemMajlisColor.InkSoft,
                fontSize = 9.5.sp,
                lineHeight = 14.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = strings.scoreSummaryLine(rules),
            color = ShelemMajlisColor.InkSoft,
            style = ShelemMajlisType.leader(ShelemMajlisColor.InkSoft, 8.sp, 0.08.em),
        )
    }
}

@Composable
fun ShelemLogDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    onDismiss: () -> Unit,
) {
    ShelemParchmentDialog(
        title = strings.history,
        icon = Icons.Filled.List,
        strings = strings,
        onDismiss = onDismiss,
    ) {
        state.log.takeLast(60).reversed().forEach { entry ->
            Text(
                text = formatLogEntry(entry, state, strings),
                color = ShelemMajlisColor.InkSoft,
                fontSize = 9.sp,
                lineHeight = 14.sp,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
    }
}

@Composable
fun ShelemScoresDialog(
    state: ShelemMatchState,
    strings: ShelemStringBundle,
    viewerSeat: Int? = null,
    onDismiss: () -> Unit,
) {
    ShelemParchmentDialog(
        title = strings.scoreboard,
        icon = Icons.Filled.EmojiEvents,
        strings = strings,
        onDismiss = onDismiss,
    ) {
        ShelemParchmentScoreRow(
            label = strings.targetScore,
            value = strings.digits(state.rules.targetScore),
            strings = strings,
        )
        Spacer(Modifier.height(6.dp))
        if (state.usesIndividualScores()) {
            state.players
                .sortedByDescending { state.seatScore(it.seat) }
                .forEach { player ->
                    ShelemParchmentScoreRow(
                        label = player.name,
                        value = "${strings.digits(state.seatScore(player.seat))} · " +
                            strings.points(
                                state.capturedCardPointsVisibleTo(player.seat, viewerSeat),
                            ),
                        strings = strings,
                        accent = player.seat == state.declarerSeat,
                    )
                }
        } else {
            state.players.groupBy { it.teamId }.forEach { (team, players) ->
                Text(
                    text = if (team == state.declaringTeam) {
                        strings.declaringTeam
                    } else {
                        strings.defendingTeam
                    },
                    color = ShelemMajlisColor.Crimson,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
                )
                players.forEach { player ->
                    ShelemParchmentScoreRow(
                        label = player.name,
                        value = "${strings.points(state.capturedCardPointsVisibleTo(player.seat, viewerSeat))} · " +
                            strings.tricks(state.totalTricksCaptured(team)),
                        strings = strings,
                        accent = player.seat == state.declarerSeat,
                    )
                }
                Spacer(Modifier.height(6.dp))
            }
        }
        if (state.lastRoundSummary != null) {
            Text(
                text = if (state.usesIndividualScores()) {
                    "${strings.scoreboard}: " +
                        state.seatScores.joinToString(" · ") { strings.digits(it) }
                } else {
                    "${strings.total}: " +
                        "${strings.digits(state.teamScores.getOrElse(0) { 0 })} – " +
                        strings.digits(state.teamScores.getOrElse(1) { 0 })
                },
                color = ShelemMajlisColor.Ink,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            )
        }
    }
}

@Composable
private fun ShelemParchmentScoreRow(
    label: String,
    value: String,
    strings: ShelemStringBundle,
    accent: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = if (accent) ShelemMajlisColor.Crimson else ShelemMajlisColor.InkSoft,
            fontSize = 10.sp,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            color = ShelemMajlisColor.Ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = ShelemCosmetics.bodyFont(strings.isPersian),
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Helpers
// ---------------------------------------------------------------------------

private fun canViewerAct(uiState: ShelemUiState, state: ShelemMatchState): Boolean {
    if (uiState.privacyCurtainSeat != null) return false
    val viewerSeat = uiState.viewingSeat ?: return false
    val player = state.playerAt(viewerSeat) ?: return false
    return state.currentSeat == viewerSeat && !player.isBot
}

private fun formatLogEntry(
    entry: ShelemLogEntry,
    state: ShelemMatchState,
    strings: ShelemStringBundle,
): String {
    val who = entry.seat?.let { state.playerAt(it)?.name } ?: "—"
    val target = entry.targetSeat?.let { state.playerAt(it)?.name }
    val card = entry.cardId?.let {
        ShelemCard.fromId(it)?.let { c -> "${c.displayRankEn}${c.suit?.symbol.orEmpty()}" }
    }
    return when (entry.kind) {
        ShelemLogKind.BID -> "$who · ${strings.bidAction(entry.amount ?: 0)}"
        ShelemLogKind.PASS -> "$who · ${strings.pass}"
        ShelemLogKind.DECLARER -> "$who · ${strings.declarer} " +
            "(${strings.contractLine(entry.amount ?: 0, state.rules)})"

        ShelemLogKind.PARTNER_ASK -> "$who → $target · ${strings.partner}"
        ShelemLogKind.PARTNER_ACCEPT -> "$who · ${strings.partnerAccepted}"
        ShelemLogKind.PARTNER_DECLINE -> "$who · ${strings.partnerDeclined}"
        ShelemLogKind.SOLO -> "$who · ${strings.solo}"
        ShelemLogKind.DISCARD -> "$who · ${strings.buried} ${strings.digits(entry.amount ?: 0)}"
        ShelemLogKind.TRUMP_DECLARED -> "$who · ${strings.trump}: " +
            "${entry.suit?.let(strings::suitName).orEmpty()} ${entry.suit?.symbol.orEmpty()}"

        ShelemLogKind.FORCED_REVEAL -> "$who · ${strings.singletonReveal}: $card"
        ShelemLogKind.CARD_PLAYED -> "$who · $card"
        ShelemLogKind.TRICK_WON -> "$who · ${strings.wonBy} ${strings.points(entry.amount ?: 0)}"
        ShelemLogKind.HAND_SCORING -> "$who · ${strings.handScoring}"
        ShelemLogKind.MATCH_OVER -> {
            val winnerName = state.winnerSeat?.let { state.playerAt(it)?.name }
                ?: state.winnerTeam?.let { team ->
                    state.players.firstOrNull { it.teamId == team }?.name
                }
                ?: ""
            "${strings.matchOver} · $winnerName"
        }

        ShelemLogKind.DEAL -> "${strings.round} ${strings.digits(state.roundNumber)} · " +
            strings.cards(entry.amount ?: 0)

        ShelemLogKind.REDEAL -> strings.allPassRedeal
    }
}
