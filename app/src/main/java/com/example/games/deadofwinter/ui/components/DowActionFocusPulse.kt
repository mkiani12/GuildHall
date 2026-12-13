package com.example.games.deadofwinter.ui.components

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay

/** Strong ease-out shared by Dead of Winter's short UI transitions (160-220ms). */
val DowMotionEaseOut: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)

/**
 * Risk-like action focus camera for Dead of Winter.
 *
 * Whenever an opponent action resolves (bot or remote human), the ViewModel publishes a short-lived
 * focus target. This overlay enters with a 160ms fade + a 0.96 -> 1 scale, pulses a gold ring
 * around the affected survivor medallion, names the affected board location, and clears itself
 * after roughly 1.3 seconds without ever consuming touch events underneath.
 */
@Composable
fun DowActionFocusPulse(
    sequence: Long,
    actionType: String,
    labelEn: String,
    labelFa: String,
    locationId: String?,
    survivorId: String?,
    owner: DowPlayerState?,
    survivor: DowSurvivorState?,
    strings: DowStrings,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val pulseScale = remember { Animatable(0.96f) }
    val animationsEnabled = remember { ValueAnimator.areAnimatorsEnabled() }
    val ringPulse = if (animationsEnabled) {
        val ringTransition = rememberInfiniteTransition(label = "dow_action_focus_ring")
        ringTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_action_focus_ring_alpha",
        ).value
    } else {
        0.85f
    }

    LaunchedEffect(sequence) {
        if (animationsEnabled) {
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessMediumLow),
            )
            delay(1_150L)
        } else {
            pulseScale.snapTo(1f)
            delay(900L)
        }
        onDismiss()
    }

    val locationName = locationId?.let { DowBoard.nameFor(it, strings.isPersian) } ?: strings.colony
    val survivorCard = survivor?.let { DowContent.survivorById(it.cardId) }
    val survivorName = survivorCard?.let { if (strings.isPersian) it.nameFa else it.name }
    val surfaceBg = if (isDark) {
        DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.95f)
    } else {
        Color(0xF6F4F9FD)
    }
    val titleColor = if (isDark) DeadOfWinterPalette.SnowdriftPaper else Color(0xFF102231)
    val subtitleColor = if (isDark) DeadOfWinterPalette.GlacierIce else Color(0xFF2D5976)
    val labelAccent = if (isDark) BurnishedGoldBright else BurnishedGold

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                if (isDark) {
                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.16f)
                } else {
                    Color(0x140E2131)
                },
            )
            // Observe the first touch and dismiss, but never consume it: the next tap must
            // still reach the board underneath. Choreography never blocks interaction.
            .pointerInput(sequence) {
                awaitPointerEventScope {
                    awaitPointerEvent(PointerEventPass.Initial)
                    onDismiss()
                }
            }
            .testTag("dow_action_focus_pulse"),
        contentAlignment = Alignment.TopCenter,
    ) {
        Surface(
            modifier = Modifier
                .padding(top = 122.dp, start = 18.dp, end = 18.dp)
                .graphicsLayer {
                    scaleX = pulseScale.value
                    scaleY = pulseScale.value
                },
            shape = RoundedCornerShape(18.dp),
            color = surfaceBg,
            border = BorderStroke(
                width = 1.8.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        BurnishedGold.copy(alpha = 0.92f),
                        BurnishedGoldBright.copy(alpha = 0.95f),
                        DeadOfWinterPalette.GlacierIce.copy(alpha = 0.78f),
                    ),
                ),
            ),
            shadowElevation = if (isDark) 14.dp else 8.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .graphicsLayer { alpha = ringPulse }
                            .border(
                                width = 2.dp,
                                color = labelAccent,
                                shape = CircleShape,
                            )
                            .padding(3.dp),
                    )
                    if (survivor != null && owner != null && survivorCard != null) {
                        DowSurvivorPortraitMedallion(
                            cardId = survivor.cardId,
                            displayName = if (strings.isPersian) survivorCard.nameFa else survivorCard.name,
                            playerColorIndex = owner.colorIndex,
                            size = 46.dp,
                            selected = true,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) {
                                        DeadOfWinterPalette.CrossroadsHeaderAmber
                                    } else {
                                        BurnishedGold.copy(alpha = 0.16f)
                                    },
                                )
                                .border(1.5.dp, labelAccent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.CenterFocusStrong,
                                contentDescription = null,
                                tint = labelAccent,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = strings.t(labelEn, labelFa).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 0.7.sp,
                        ),
                        color = labelAccent,
                    )
                    Text(
                        text = survivorName ?: (owner?.name ?: strings.colony),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = titleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = subtitleColor,
                            modifier = Modifier.size(12.dp),
                        )
                        Text(
                            text = locationName,
                            style = MaterialTheme.typography.labelSmall,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))
            }
        }
    }
}
