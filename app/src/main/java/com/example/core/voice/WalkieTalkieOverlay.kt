package com.example.core.voice

import com.example.core.theme.HubPalette
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HeadsetOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.rememberMicrophonePermissionGate
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.hypot
import kotlin.math.roundToInt

private const val HOLD_ACTIVATION_DELAY_MS = 105L
private const val DOUBLE_TAP_WINDOW_MS = 300L

/**
 * Floating, draggable, edge-snapping Push-to-Talk Walkie-Talkie overlay available across
 * all Local Network (Nearby) lobbies and matches in GuildHall.
 *
 * Gestures on the radio medallion:
 * - **Press & Hold**: Push-to-Talk transmit (to ALL channel or active 1-to-1 partner)
 * - **Double-Tap**: Open Walkie-Talkie Command Sheet (1-to-1 call picker, per-player mute, deafen)
 * - **Drag**: Move freely anywhere on screen; magnetically snaps to left or right edge on release
 *
 * Incoming 1-to-1 calls visibly ring the floating medallion with pulsing radar waves, wobble,
 * chime + haptics, and an inward-facing Answer / Decline pill.
 */
@Composable
fun WalkieTalkieFloatingOverlay(
    uiState: WalkieUiState,
    isPersian: Boolean,
    onStartTransmit: () -> Unit,
    onStopTransmit: () -> Unit,
    onSetMenuOpen: (Boolean) -> Unit,
    onCallPeer: (String) -> Unit,
    onCancelOutgoingCall: () -> Unit,
    onAnswerIncomingCall: () -> Unit,
    onDeclineIncomingCall: () -> Unit,
    onHangUpPrivateCall: () -> Unit,
    onToggleMutePeer: (String) -> Unit,
    onToggleDeafen: () -> Unit,
    onToggleRadioSfx: () -> Unit,
    onChangeVoiceVolume: (Float) -> Unit = {},
    onChangeMicBoost: (Float) -> Unit = {},
    onToggleNoiseCancel: (Boolean) -> Unit = {},
    onToggleHandsFreeMic: () -> Unit = {},
    onSetHandsFreeMic: (Boolean) -> Unit = {},
    onOpenCallPrivacy: (() -> Unit)? = null,
) {
    if (!uiState.isSessionActive) return

    val strings = remember(isPersian) { WalkieStrings(isPersian) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = rememberBoardHaptics()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val viewConfig = LocalViewConfiguration.current

    val micGate = rememberMicrophonePermissionGate()
    val hasMicPermission = micGate.hasPermission
    var autoStartedDirectCallId by remember { mutableStateOf<String?>(null) }
    var didAutoPromptSessionMic by remember { mutableStateOf(false) }

    val latestOnSetHandsFreeMic by rememberUpdatedState(onSetHandsFreeMic)

    LaunchedEffect(uiState.isSessionActive, uiState.transportMode, uiState.isDirectFriendCall) {
        if (!uiState.isSessionActive) {
            didAutoPromptSessionMic = false
        } else if (!uiState.isDirectFriendCall && !didAutoPromptSessionMic) {
            didAutoPromptSessionMic = true
            if (!micGate.hasPermission) {
                micGate.requestAutoIfNeeded()
            }
        }
    }

    LaunchedEffect(uiState.isDirectFriendCall, uiState.directCallId) {
        val callId = uiState.directCallId
        if (!uiState.isDirectFriendCall || callId.isNullOrBlank()) {
            autoStartedDirectCallId = null
        } else if (autoStartedDirectCallId != callId) {
            autoStartedDirectCallId = callId
            if (micGate.hasPermission) {
                latestOnSetHandsFreeMic(true)
            } else {
                micGate.requestAutoIfNeeded {
                    latestOnSetHandsFreeMic(true)
                }
            }
        }
    }

    val latestMicGate by rememberUpdatedState(micGate)
    val latestChannelMode by rememberUpdatedState(uiState.channelMode)
    val latestOnStartTransmit by rememberUpdatedState(onStartTransmit)
    val latestOnStopTransmit by rememberUpdatedState(onStopTransmit)
    val latestOnSetMenuOpen by rememberUpdatedState(onSetMenuOpen)

    // Periodic gentle haptic pulse while an incoming 1-to-1 call is ringing
    LaunchedEffect(uiState.channelMode) {
        if (uiState.channelMode is WalkieChannelMode.IncomingRing) {
            while (true) {
                haptics.walkiePulse()
                delay(1_150L)
            }
        }
    }

    val safePadding = WindowInsets.safeDrawing.asPaddingValues()

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(safePadding),
    ) {
        val buttonSizeDp = 62.dp
        val edgeMarginDp = 8.dp
        val buttonSizePx = with(density) { buttonSizeDp.toPx() }
        val edgeMarginPx = with(density) { edgeMarginDp.toPx() }
        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }

        val minX = edgeMarginPx
        val maxX = (maxWidthPx - buttonSizePx - edgeMarginPx).coerceAtLeast(minX)
        val minY = edgeMarginPx + with(density) { 44.dp.toPx() }
        val maxY = (maxHeightPx - buttonSizePx - with(density) { 18.dp.toPx() }).coerceAtLeast(minY)

        // Default position: bottom-right corner; survives rotation & lobby->match transition
        var snappedToRight by remember { mutableStateOf(true) }
        var verticalFraction by remember { mutableFloatStateOf(1.0f) }
        var isDragging by remember { mutableStateOf(false) }

        val offsetX = remember { Animatable(maxX) }
        val offsetY = remember { Animatable(minY + (maxY - minY) * verticalFraction) }
        var lastQuickTapAtMs by remember { mutableLongStateOf(0L) }

        // Keep button snapped cleanly to edge when viewport dimensions change (rotation or fullscreen toggle)
        LaunchedEffect(minX, maxX, minY, maxY) {
            if (!isDragging) {
                offsetX.snapTo(if (snappedToRight) maxX else minX)
                offsetY.snapTo((minY + (maxY - minY) * verticalFraction).coerceIn(minY, maxY))
            }
        }

        val infinite = rememberInfiniteTransition(label = "walkie_fx")
        val isRingingIn = uiState.channelMode is WalkieChannelMode.IncomingRing
        val isRingingOut = uiState.channelMode is WalkieChannelMode.OutgoingRing
        val isPrivate = uiState.channelMode is WalkieChannelMode.PrivateCall

        val ringPulse by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "ring_pulse",
        )
        val ringWobble by infinite.animateFloat(
            initialValue = -8f,
            targetValue = 8f,
            animationSpec = infiniteRepeatable(
                animation = tween(170, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "ring_wobble",
        )
        val eqWave by infinite.animateFloat(
            initialValue = 0.25f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(360, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "eq_wave",
        )
        val pttScale by animateFloatAsState(
            targetValue = when {
                uiState.isTransmitting -> 1.13f
                isDragging -> 1.06f
                else -> 1f
            },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
            label = "ptt_scale",
        )

        val buttonCenterX = offsetX.value + buttonSizePx / 2f
        val buttonCenterY = offsetY.value + buttonSizePx / 2f
        val showAttachmentOnLeft = snappedToRight

        // ===== INWARD-FACING CALL / SPEAKER / STATUS PILLS =====
        // Anchored next to the medallion toward the interior of the screen and aligned upward
        // when docked in the bottom half so signal pills and incoming call cards never clip off-edge!
        val attachmentWidthPx = with(density) { 216.dp.toPx() }
        val gapPx = with(density) { 10.dp.toPx() }
        var attachmentHeightPx by remember { mutableFloatStateOf(0f) }
        val attachmentX = if (showAttachmentOnLeft) {
            (offsetX.value - attachmentWidthPx - gapPx).coerceAtLeast(edgeMarginPx)
        } else {
            (offsetX.value + buttonSizePx + gapPx).coerceAtMost((maxWidthPx - attachmentWidthPx - edgeMarginPx).coerceAtLeast(edgeMarginPx))
        }
        val maxAttachmentY = (maxHeightPx - attachmentHeightPx - edgeMarginPx).coerceAtLeast(minY)
        val isInLowerHalf = buttonCenterY > (minY + maxY) / 2f
        val desiredAttachmentY = if (isInLowerHalf && attachmentHeightPx > 0f) {
            offsetY.value + buttonSizePx - attachmentHeightPx
        } else {
            buttonCenterY - with(density) { 36.dp.toPx() }
        }
        val attachmentY = desiredAttachmentY.coerceIn(minY, maxAttachmentY)

        Column(
            modifier = Modifier
                .offset { IntOffset(attachmentX.roundToInt(), attachmentY.roundToInt()) }
                .width(216.dp)
                .onSizeChanged { attachmentHeightPx = it.height.toFloat() },
            horizontalAlignment = if (showAttachmentOnLeft) Alignment.End else Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 0. Compact Visual Signal Strength & Latency Indicator Pill next to Floating Voice Button
            val health = uiState.connectionHealth
            val sigAccent = signalQualityColor(health.quality)
            val latencyText = strings.formatLatency(health.latencyMs)
            val signalDesc = "${strings.signalContentDesc}: ${health.quality.label(isPersian)} $latencyText"
            Surface(
                onClick = {
                    haptics.cardTap()
                    onSetMenuOpen(true)
                },
                shape = RoundedCornerShape(999.dp),
                color = MahoganyInk.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, sigAccent.copy(alpha = 0.78f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .semantics { contentDescription = signalDesc }
                    .testTag("walkie_signal_strength_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    WalkieSignalBars(
                        quality = health.quality,
                        pulseAlpha = eqWave,
                        modifier = Modifier.size(width = 16.dp, height = 11.dp),
                    )
                    Text(
                        text = latencyText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        color = if (health.isStale || health.quality == WalkieSignalQuality.POOR) {
                            HubPalette.Crimson_FFFFB4AB
                        } else {
                            IvoryCardSurface
                        },
                        maxLines = 1,
                    )
                }
            }

            // 1. Incoming 1-to-1 Ringing Card with Answer & Decline
            val incoming = uiState.channelMode as? WalkieChannelMode.IncomingRing
            AnimatedVisibility(
                visible = incoming != null,
                enter = fadeIn() + scaleIn(initialScale = 0.88f),
                exit = fadeOut() + scaleOut(targetScale = 0.88f),
            ) {
                incoming?.let { ring ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MahoganyInk.copy(alpha = 0.96f),
                        border = BorderStroke(1.8.dp, ImperialJade),
                        shadowElevation = 10.dp,
                        modifier = Modifier.testTag("walkie_incoming_ring_card"),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = ring.callerAvatarId,
                                    ringColor = ImperialJade,
                                    size = 34.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ring.callerName,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = strings.incomingCallTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onAnswerIncomingCall()
                                        if (!micGate.hasPermission) {
                                            micGate.requestPermission()
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = ImperialJade,
                                    modifier = Modifier
                                        .weight(1f)
                                        .size(width = 88.dp, height = 48.dp)
                                        .testTag("walkie_answer_call_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Call,
                                            contentDescription = strings.answerLabel,
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = " ${strings.answerLabel}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = IvoryCardSurface,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onDeclineIncomingCall()
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = LacquerRed,
                                    modifier = Modifier
                                        .weight(1f)
                                        .size(width = 88.dp, height = 48.dp)
                                        .testTag("walkie_decline_call_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CallEnd,
                                            contentDescription = strings.declineLabel,
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = " ${strings.declineLabel}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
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

            // 2. Outgoing Ringing Pill (with instant Cancel)
            val outgoing = uiState.channelMode as? WalkieChannelMode.OutgoingRing
            AnimatedVisibility(visible = outgoing != null) {
                outgoing?.let { ring ->
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MahoganyInk.copy(alpha = 0.94f),
                        border = BorderStroke(1.4.dp, BurnishedGoldBright),
                        shadowElevation = 6.dp,
                        modifier = Modifier.testTag("walkie_outgoing_ring_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${strings.callingLabel} ${ring.targetName}...",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = BurnishedGoldBright,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 140.dp),
                            )
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .semantics { contentDescription = strings.cancelLabel }
                                    .clickable {
                                        haptics.cardTap()
                                        onCancelOutgoingCall()
                                    }
                                    .testTag("walkie_cancel_ring_pill_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = LacquerRed,
                                    modifier = Modifier.size(34.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = strings.cancelLabel,
                                            tint = IvoryCardSurface,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Active 1-to-1 Private Channel Pill (Partner Name + Live Timer + Instant Hang Up)
            val privateCall = uiState.channelMode as? WalkieChannelMode.PrivateCall
            AnimatedVisibility(visible = privateCall != null) {
                privateCall?.let { call ->
                    val partnerTalking = uiState.activeSpeakers.any { it.playerId == call.partnerPeerId }
                    var elapsedSec by remember(uiState.directCallId, uiState.directCallStartedAtMs) {
                        mutableLongStateOf(0L)
                    }
                    LaunchedEffect(uiState.isDirectFriendCall, uiState.directCallStartedAtMs) {
                        val startedAt = uiState.directCallStartedAtMs
                        if (uiState.isDirectFriendCall && startedAt != null) {
                            while (true) {
                                elapsedSec = ((System.currentTimeMillis() - startedAt) / 1000L).coerceAtLeast(0L)
                                delay(1000L)
                            }
                        }
                    }
                    val timerText = if (uiState.isDirectFriendCall) {
                        val m = elapsedSec / 60L
                        val s = elapsedSec % 60L
                        " · %02d:%02d".format(m, s)
                    } else ""

                    Column(
                        horizontalAlignment = if (showAttachmentOnLeft) Alignment.End else Alignment.Start,
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MahoganyInk.copy(alpha = 0.94f),
                            border = BorderStroke(1.5.dp, if (partnerTalking) BurnishedGoldBright else ImperialJade),
                            shadowElevation = 6.dp,
                            modifier = Modifier.testTag("walkie_private_active_pill"),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (partnerTalking) {
                                    MiniEqualizerBars(wave = eqWave, color = BurnishedGoldBright)
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(ImperialJade, CircleShape),
                                    )
                                }
                                Text(
                                    text = "${if (uiState.isDirectFriendCall) "" else "1:1 "}${call.partnerName}$timerText",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.widthIn(max = 136.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .semantics { contentDescription = strings.hangUpShort }
                                        .clickable {
                                            haptics.cardTap()
                                            onHangUpPrivateCall()
                                        }
                                        .testTag("walkie_quick_hangup_button"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = LacquerRed,
                                        modifier = Modifier.size(34.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CallEnd,
                                                contentDescription = strings.hangUpShort,
                                                tint = IvoryCardSurface,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Hands-Free Live Mic Toggle Pill for Direct Friend Calls (alongside PTT hold)
                        if (uiState.isDirectFriendCall) {
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    if (!micGate.hasPermission && !uiState.isHandsFreeMicOn) {
                                        micGate.requestPermission {
                                            latestOnSetHandsFreeMic(true)
                                        }
                                    } else {
                                        onToggleHandsFreeMic()
                                    }
                                },
                                shape = RoundedCornerShape(999.dp),
                                color = if (uiState.isHandsFreeMicOn) ImperialJade else MahoganyInk.copy(alpha = 0.92f),
                                border = BorderStroke(
                                    1.3.dp,
                                    if (uiState.isHandsFreeMicOn) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.72f),
                                ),
                                shadowElevation = 5.dp,
                                modifier = Modifier.testTag("walkie_hands_free_toggle_pill"),
                            ) {
                                val pillLabel = when {
                                    !hasMicPermission && !uiState.isHandsFreeMicOn -> strings.enableMicButton
                                    uiState.isHandsFreeMicOn -> strings.handsFreeOnLabel
                                    else -> strings.handsFreeOffLabel
                                }
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isHandsFreeMicOn) Icons.Default.Mic else Icons.Default.MicOff,
                                        contentDescription = pillLabel,
                                        tint = if (uiState.isHandsFreeMicOn) IvoryCardSurface else BurnishedGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = pillLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Live Multi-Speaker Badge Pill in ALL Mode
            val allSpeakers = if (!isPrivate && !isRingingIn) uiState.activeSpeakers else emptyList()
            AnimatedVisibility(visible = allSpeakers.isNotEmpty()) {
                val first = allSpeakers.firstOrNull()
                if (first != null) {
                    val label = if (allSpeakers.size == 1) {
                        first.displayName
                    } else {
                        "${first.displayName} +${allSpeakers.size - 1}"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MahoganyInk.copy(alpha = 0.92f),
                        border = BorderStroke(1.2.dp, BurnishedGoldBright),
                        shadowElevation = 5.dp,
                        modifier = Modifier.testTag("walkie_active_speaker_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            MiniEqualizerBars(wave = eqWave, color = BurnishedGoldBright)
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 5. Transient Status Toast Notice (e.g. Call declined / Partner left / Back to All)
            val notice = uiState.statusNotice(isPersian)
            AnimatedVisibility(visible = notice != null && incoming == null) {
                notice?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MahoganyInk.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryCardSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        )
                    }
                }
            }
        }

        // ===== FLOATING DRAGGABLE EDGE-SNAPPING WALKIE-TALKIE MEDALLION =====
        val bezelColor = when {
            uiState.isTransmitting -> LacquerRed
            isRingingIn -> ImperialJade
            isRingingOut -> BurnishedGoldBright
            isPrivate -> ImperialJade
            uiState.isDeafened -> HubPalette.Cobalt_FF7B8591
            uiState.activeSpeakers.isNotEmpty() -> BurnishedGoldBright
            else -> BurnishedGold
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .offset { IntOffset(offsetX.value.roundToInt(), offsetY.value.roundToInt()) }
                .size(buttonSizeDp)
                .graphicsLayer {
                    scaleX = pttScale
                    scaleY = pttScale
                    rotationZ = if (isRingingIn) ringWobble else 0f
                }
                .semantics { contentDescription = strings.pttContentDesc }
                .testTag("walkie_floating_ptt_button")
                .pointerInput(minX, maxX, minY, maxY) {
                    val slop = viewConfig.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downPos = down.position
                        var movedPastSlop = false
                        var holdStarted = false

                        val holdJob = scope.launch {
                            delay(HOLD_ACTIVATION_DELAY_MS)
                            if (!movedPastSlop) {
                                holdStarted = true
                                if (latestChannelMode is WalkieChannelMode.IncomingRing) {
                                    return@launch
                                }
                                if (!latestMicGate.hasPermission) {
                                    if (latestMicGate.isPermanentlyDenied) {
                                        latestOnSetMenuOpen(true)
                                    } else {
                                        latestMicGate.requestPermission()
                                    }
                                } else {
                                    haptics.walkiePulse()
                                    latestOnStartTransmit()
                                }
                            }
                        }

                        var totalDx = 0f
                        var totalDy = 0f

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                val delta = change.position - change.previousPosition
                                totalDx += delta.x
                                totalDy += delta.y

                                if (!holdStarted && !movedPastSlop) {
                                    val dist = hypot(
                                        (change.position.x - downPos.x).toDouble(),
                                        (change.position.y - downPos.y).toDouble(),
                                    ).toFloat()
                                    if (dist > slop) {
                                        movedPastSlop = true
                                        isDragging = true
                                        holdJob.cancel()
                                    }
                                }

                                if (movedPastSlop) {
                                    change.consume()
                                    val nextX = (offsetX.value + delta.x).coerceIn(minX, maxX)
                                    val nextY = (offsetY.value + delta.y).coerceIn(minY, maxY)
                                    scope.launch {
                                        offsetX.snapTo(nextX)
                                        offsetY.snapTo(nextY)
                                    }
                                } else if (holdStarted) {
                                    change.consume()
                                }
                            }
                        } finally {
                            holdJob.cancel()
                            if (holdStarted) {
                                latestOnStopTransmit()
                            } else if (movedPastSlop) {
                                isDragging = false
                                val midX = (minX + maxX) / 2f
                                val snapRight = offsetX.value >= midX
                                snappedToRight = snapRight
                                val targetX = if (snapRight) maxX else minX
                                val clampedY = offsetY.value.coerceIn(minY, maxY)
                                verticalFraction = if (maxY > minY) {
                                    ((clampedY - minY) / (maxY - minY)).coerceIn(0f, 1f)
                                } else 1.0f
                                scope.launch {
                                    offsetX.animateTo(
                                        targetValue = targetX,
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                }
                            } else {
                                // Quick tap -> check for Double-Tap to open Voice Command Sheet
                                val now = System.currentTimeMillis()
                                if (now - lastQuickTapAtMs <= DOUBLE_TAP_WINDOW_MS) {
                                    lastQuickTapAtMs = 0L
                                    haptics.cardTap()
                                    latestOnSetMenuOpen(true)
                                } else {
                                    lastQuickTapAtMs = now
                                    if (!latestMicGate.hasPermission) {
                                        haptics.cardTap()
                                        if (latestMicGate.isPermanentlyDenied) {
                                            latestOnSetMenuOpen(true)
                                        } else {
                                            latestMicGate.requestPermission()
                                        }
                                    }
                                }
                            }
                        }
                    }
                },
        ) {
            // Animated Radar / Amplitude Halo Rings drawn behind the brass medallion
            Canvas(modifier = Modifier.size(buttonSizeDp)) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                if (isRingingIn || isRingingOut) {
                    val ringColor = if (isRingingIn) ImperialJade else BurnishedGoldBright
                    val r1 = radius * (1.0f + ringPulse * 0.46f)
                    val a1 = (1f - ringPulse).coerceIn(0f, 1f) * 0.75f
                    drawCircle(
                        color = ringColor.copy(alpha = a1),
                        radius = r1,
                        center = center,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                    val p2 = (ringPulse + 0.5f) % 1f
                    val r2 = radius * (1.0f + p2 * 0.46f)
                    val a2 = (1f - p2).coerceIn(0f, 1f) * 0.55f
                    drawCircle(
                        color = BurnishedGoldBright.copy(alpha = a2),
                        radius = r2,
                        center = center,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }

                if (uiState.isTransmitting) {
                    val boost = 1.06f + uiState.micLevel * 0.34f
                    drawCircle(
                        color = LacquerRed.copy(alpha = 0.34f),
                        radius = radius * boost,
                        center = center,
                    )
                    drawCircle(
                        color = BurnishedGoldBright.copy(alpha = 0.72f),
                        radius = radius * (1.03f + uiState.micLevel * 0.22f),
                        center = center,
                        style = Stroke(width = 2.5.dp.toPx()),
                    )
                }
            }

            // Machined Brass & Mahogany Radio Medallion Core
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(56.dp)
                    .shadow(elevation = 10.dp, shape = CircleShape)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                if (uiState.isTransmitting) HubPalette.Mahogany_FF5D1914 else HubPalette.Amber_FF3E261B,
                                MahoganyInk,
                            ),
                        ),
                        shape = CircleShape,
                    ),
            ) {
                // Vintage Radio Speaker Grille Micro-Dots & Bezel Ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val r = size.minDimension / 2f
                    // Subtle speaker grille dots
                    val dotColor = IvoryCardSurface.copy(alpha = 0.11f)
                    val step = 6.dp.toPx()
                    var y = -r * 0.55f
                    while (y <= r * 0.55f) {
                        var x = -r * 0.55f
                        while (x <= r * 0.55f) {
                            if (x * x + y * y <= (r * 0.62f) * (r * 0.62f)) {
                                drawCircle(color = dotColor, radius = 1.1.dp.toPx(), center = center + Offset(x, y))
                            }
                            x += step
                        }
                        y += step
                    }
                    // Outer metallic bezel
                    drawCircle(
                        color = bezelColor,
                        radius = r - 1.5.dp.toPx(),
                        center = center,
                        style = Stroke(width = 2.8.dp.toPx()),
                    )
                }

                Icon(
                    imageVector = when {
                        isRingingIn -> Icons.Default.RingVolume
                        uiState.isDeafened -> Icons.Default.HeadsetOff
                        else -> Icons.Default.Mic
                    },
                    contentDescription = null,
                    tint = when {
                        uiState.isTransmitting -> IvoryCardSurface
                        isRingingIn -> BurnishedGoldBright
                        isPrivate -> HubPalette.Emerald_FFA7F3D0
                        uiState.isDeafened -> HubPalette.Stone_FFB0BEC5
                        else -> BurnishedGoldBright
                    },
                    modifier = Modifier
                        .size(25.dp)
                        .offset(y = (-3).dp),
                )

                // Micro Mode Tag along bottom rim (ALL / 1:1 / LIVE)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = when {
                        uiState.isTransmitting -> LacquerRed
                        isPrivate || isRingingIn -> ImperialJade
                        else -> BurnishedGold
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 2.dp),
                ) {
                    Text(
                        text = when {
                            uiState.isTransmitting -> strings.onAirTag
                            isPrivate || isRingingIn || isRingingOut -> strings.privateMicroTag
                            else -> strings.allMicroTag
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                        ),
                        color = if (uiState.isTransmitting || isPrivate || isRingingIn) IvoryCardSurface else MahoganyInk,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }
            }
        }
    }

    // ===== DOUBLE-TAP TACTICAL VOICE COMMAND SHEET =====
    if (uiState.isMenuOpen) {
        WalkieTalkieCommandSheet(
            uiState = uiState,
            hasMicPermission = hasMicPermission,
            strings = strings,
            onDismiss = { onSetMenuOpen(false) },
            onRequestMicPermission = {
                micGate.requestPermission {
                    if (uiState.isDirectFriendCall) {
                        latestOnSetHandsFreeMic(true)
                    }
                }
            },
            onCallPeer = { peerId ->
                onCallPeer(peerId)
                if (!micGate.hasPermission) {
                    micGate.requestPermission()
                }
            },
            onCancelOutgoingCall = onCancelOutgoingCall,
            onHangUpPrivateCall = onHangUpPrivateCall,
            onToggleMutePeer = onToggleMutePeer,
            onToggleDeafen = onToggleDeafen,
            onToggleRadioSfx = onToggleRadioSfx,
            onChangeVoiceVolume = onChangeVoiceVolume,
            onChangeMicBoost = onChangeMicBoost,
            onToggleNoiseCancel = onToggleNoiseCancel,
            onToggleHandsFreeMic = {
                if (!micGate.hasPermission && !uiState.isHandsFreeMicOn) {
                    micGate.requestPermission {
                        latestOnSetHandsFreeMic(true)
                    }
                } else {
                    onToggleHandsFreeMic()
                }
            },
            onOpenCallPrivacy = onOpenCallPrivacy?.let { opener ->
                {
                    onSetMenuOpen(false)
                    opener()
                }
            },
            isMicPermanentlyDenied = micGate.isPermanentlyDenied,
            isMicDeniedBefore = micGate.deniedNotice,
            onOpenAppSettings = { micGate.openSettings() },
        )
    }
}

@Composable
private fun MiniEqualizerBars(wave: Float, color: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.size(width = 12.dp, height = 12.dp),
    ) {
        val h1 = (4f + wave * 7f).dp
        val h2 = (11f - wave * 5f).dp
        val h3 = (5f + wave * 6f).dp
        Box(
            modifier = Modifier
                .size(width = 2.5.dp, height = h1)
                .background(color, RoundedCornerShape(1.dp)),
        )
        Box(
            modifier = Modifier
                .size(width = 2.5.dp, height = h2)
                .background(color, RoundedCornerShape(1.dp)),
        )
        Box(
            modifier = Modifier
                .size(width = 2.5.dp, height = h3)
                .background(color, RoundedCornerShape(1.dp)),
        )
    }
}
