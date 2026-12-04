package com.example.core.voice

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RingVolume
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.BoardSfx
import com.example.core.audio.GuildSoundManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.chinatown.viewmodel.DirectCallUiSnapshot
import kotlinx.coroutines.delay

/**
 * Global top safe-area overlay for Direct Online Friend Voice Calls:
 * - Incoming Friend Call Banner (Answer / Decline + pulsing Jade halo + repeating chime/haptics)
 * - Outgoing Ringing Banner (Cancel button + pulsing Gold halo)
 * - Neutral Telegram-style status notice pill (e.g. "Calls unavailable — Alex isn't accepting calls right now.")
 */
@Composable
fun DirectFriendCallOverlay(
    directCallState: DirectCallUiSnapshot,
    soundManager: GuildSoundManager,
    isPersian: Boolean,
    onAnswerIncoming: () -> Unit,
    onDeclineIncoming: () -> Unit,
    onCancelOutgoing: () -> Unit,
    onDismissNotice: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val safePadding = WindowInsets.safeDrawing.asPaddingValues()

    // Repeating radio call chime + gentle haptic pulse while an incoming friend call rings
    LaunchedEffect(directCallState.incomingCall?.callId) {
        if (directCallState.incomingCall != null) {
            while (true) {
                soundManager.play(BoardSfx.WALKIE_CALL_RING, volumeScale = 0.85f)
                haptics.walkiePulse()
                delay(2_200L)
            }
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "direct_call_ring_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = safePadding.calculateTopPadding() + 8.dp, start = 14.dp, end = 14.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 1. Incoming Direct Friend Call Banner
            val incoming = directCallState.incomingCall
            AnimatedVisibility(
                visible = incoming != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            ) {
                incoming?.let { call ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MahoganyInk.copy(alpha = 0.97f),
                        border = BorderStroke(2.dp, ImperialJade),
                        shadowElevation = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_call_incoming_banner"),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier.graphicsLayer {
                                        scaleX = pulseScale
                                        scaleY = pulseScale
                                    },
                                ) {
                                    PixelAvatarMedallion(
                                        avatarId = call.callerAvatarId,
                                        ringColor = ImperialJade,
                                        size = 46.dp,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.RingVolume,
                                            contentDescription = null,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(15.dp),
                                        )
                                        Text(
                                            text = if (isPersian) "تماس صوتی ورودی از دوست" else "Incoming Friend Voice Call",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = if (isPersian) 0.sp else 0.4.sp,
                                            ),
                                            color = BurnishedGoldBright,
                                        )
                                    }
                                    Text(
                                        text = call.callerName,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onAnswerIncoming()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = ImperialJade,
                                        contentColor = IvoryCardSurface,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("direct_call_answer_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Call,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isPersian) "پاسخ" else "Answer",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                }
                                Button(
                                    onClick = {
                                        haptics.cardTap()
                                        onDeclineIncoming()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = LacquerRed,
                                        contentColor = IvoryCardSurface,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("direct_call_decline_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CallEnd,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isPersian) "رد تماس" else "Decline",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Outgoing Direct Friend Call Banner
            val outgoing = directCallState.outgoingCall
            AnimatedVisibility(
                visible = outgoing != null && incoming == null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            ) {
                outgoing?.let { call ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MahoganyInk.copy(alpha = 0.96f),
                        border = BorderStroke(1.8.dp, BurnishedGoldBright),
                        shadowElevation = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_call_outgoing_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier.graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                },
                            ) {
                                PixelAvatarMedallion(
                                    avatarId = call.calleeAvatarId,
                                    ringColor = BurnishedGoldBright,
                                    size = 42.dp,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isPersian) "در حال تماس با ${call.calleeName}..." else "Calling ${call.calleeName}...",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = if (isPersian) "در انتظار پاسخ..." else "Ringing online voice channel...",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BurnishedGoldBright,
                                )
                            }
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onCancelOutgoing()
                                },
                                shape = CircleShape,
                                color = LacquerRed,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("direct_call_cancel_outgoing_button"),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.CallEnd,
                                        contentDescription = if (isPersian) "لغو تماس" else "Cancel Call",
                                        tint = IvoryCardSurface,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Neutral Status Toast Pill (Telegram-style Unavailable / Missed / Ended Notice)
            val noticeText = directCallState.notice(isPersian)
            AnimatedVisibility(
                visible = noticeText != null && incoming == null && outgoing == null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
            ) {
                noticeText?.let { msg ->
                    Surface(
                        onClick = onDismissNotice,
                        shape = RoundedCornerShape(14.dp),
                        color = MahoganyInk.copy(alpha = 0.95f),
                        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.78f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("direct_call_notice_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = IvoryCardSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissNotice,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = if (isPersian) "بستن" else "Dismiss",
                                    tint = IvoryCardSurface.copy(alpha = 0.75f),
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
