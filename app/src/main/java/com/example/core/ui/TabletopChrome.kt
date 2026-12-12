package com.example.core.ui

import com.example.core.theme.HubPalette
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerBg
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LacquerRedDark
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.RicePaperBackground

/**
 * Shared GuildHall AAA Tabletop Design Kit:
 * Provides candlelit/parchment atmospheric canvas surfaces, gilded brass corner ornaments,
 * spring-press physical board tiles, and 2.5D beveled lacquer CTAs with metallic sheen.
 */

@Composable
fun TabletopAtmosphereBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val isDark = LocalIsDarkTheme.current
    val baseColor = if (isDark) DarkLacquerBg else RicePaperBackground
    val warmGlow = if (isDark) HubPalette.Mahogany_FF4A1B15 else HubPalette.Sepia_FFE7D3AF
    val brassGlow = if (isDark) BurnishedGold.copy(alpha = 0.14f) else BurnishedGold.copy(alpha = 0.13f)
    val vignetteEdge = if (isDark) HubPalette.Mahogany_FF0A0605.copy(alpha = 0.72f) else HubPalette.Sepia_FFCBB692.copy(alpha = 0.28f)
    val gridTint = if (isDark) BurnishedGoldBright.copy(alpha = 0.045f) else BurnishedGold.copy(alpha = 0.075f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseColor)
            .drawBehind {
                // Upper lantern radial wash
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            warmGlow.copy(alpha = if (isDark) 0.55f else 0.42f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.08f),
                        radius = size.width * 0.95f,
                    )
                )
                // Subtle golden compass aura near lower right
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(brassGlow, Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.74f),
                        radius = size.width * 0.75f,
                    )
                )
                // Soft edge vignette for physical tabletop depth
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.Transparent,
                            vignetteEdge,
                        )
                    )
                )
                // Engraved cartographic compass rings watermark
                val compassCenter = Offset(size.width * 0.88f, size.height * 0.52f)
                val ringRadius = size.width * 0.42f
                drawCircle(
                    color = gridTint,
                    radius = ringRadius,
                    center = compassCenter,
                    style = Stroke(width = 1.dp.toPx()),
                )
                drawCircle(
                    color = gridTint,
                    radius = ringRadius * 0.68f,
                    center = compassCenter,
                    style = Stroke(width = 0.8.dp.toPx()),
                )
                // Subtle diagonal latitude / tabletop rule lines
                drawLine(
                    color = gridTint,
                    start = Offset(0f, size.height * 0.36f),
                    end = Offset(size.width, size.height * 0.36f),
                    strokeWidth = 0.7.dp.toPx(),
                )
                drawLine(
                    color = gridTint,
                    start = Offset(0f, size.height * 0.68f),
                    end = Offset(size.width, size.height * 0.68f),
                    strokeWidth = 0.7.dp.toPx(),
                )
            },
        content = content,
    )
}

/**
 * Engraved antique brass L-bracket corner flourishes with micro diamond rivets.
 * Draws directly over any hero poster, collector's box card, or podium frame.
 */
@Composable
fun GildedCornerOrnamentCanvas(
    modifier: Modifier = Modifier,
    color: Color = BurnishedGoldBright.copy(alpha = 0.78f),
    inset: Dp = 10.dp,
    armLength: Dp = 14.dp,
    strokeWidth: Dp = 1.5.dp,
) {
    Canvas(modifier = modifier) {
        val pad = inset.toPx()
        val arm = armLength.toPx()
        val sw = strokeWidth.toPx()
        val rivet = 2.2.dp.toPx()

        if (size.width < pad * 2 + arm * 2 || size.height < pad * 2 + arm * 2) return@Canvas

        fun drawCorner(cx: Float, cy: Float, dx: Float, dy: Float) {
            drawLine(
                color = color,
                start = Offset(cx, cy),
                end = Offset(cx + dx * arm, cy),
                strokeWidth = sw,
                cap = StrokeCap.Square,
            )
            drawLine(
                color = color,
                start = Offset(cx, cy),
                end = Offset(cx, cy + dy * arm),
                strokeWidth = sw,
                cap = StrokeCap.Square,
            )
            // Tiny diamond rivet nested inside the corner
            val rx = cx + dx * 4.5.dp.toPx()
            val ry = cy + dy * 4.5.dp.toPx()
            val diamond = Path().apply {
                moveTo(rx, ry - rivet)
                lineTo(rx + rivet, ry)
                lineTo(rx, ry + rivet)
                lineTo(rx - rivet, ry)
                close()
            }
            drawPath(path = diamond, color = color.copy(alpha = (color.alpha * 0.9f).coerceAtMost(1f)))
        }

        drawCorner(pad, pad, 1f, 1f)
        drawCorner(size.width - pad, pad, -1f, 1f)
        drawCorner(pad, size.height - pad, 1f, -1f)
        drawCorner(size.width - pad, size.height - pad, -1f, -1f)
    }
}

/**
 * Tactile 2.5D tabletop card with spring press-down inertia (`0.968f`) and gilded rim styling.
 */
@Composable
fun PressableTabletopCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderBrush: Brush = Brush.linearGradient(
        colors = listOf(
            BurnishedGoldBright.copy(alpha = 0.92f),
            BurnishedGold.copy(alpha = 0.55f),
            BurnishedGoldBright.copy(alpha = 0.85f),
        )
    ),
    borderWidth: Dp = 1.4.dp,
    elevation: Dp = 8.dp,
    pressedScale: Float = 0.968f,
    content: @Composable BoxScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow,
        ),
        label = "tabletopCardPressScale",
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isPressed) (elevation / 2) else elevation,
                shape = shape,
                ambientColor = MahoganyInk.copy(alpha = 0.45f),
                spotColor = MahoganyInk.copy(alpha = 0.55f),
            )
            .clip(shape)
            .background(containerColor)
            .border(width = borderWidth, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = BurnishedGoldBright.copy(alpha = 0.28f)),
                onClick = onClick,
            ),
        content = content,
    )
}

/**
 * 2.5D Lacquer-and-Gold beveled primary CTA button with top specular brass rim,
 * physical depth drop-edge, spring press inertia, and subtle animated metallic sheen.
 */
@Composable
fun BeveledLacquerCtaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shimmer: Boolean = true,
    accentStart: Color = HubPalette.Crimson_FFC22723,
    accentEnd: Color = LacquerRedDark,
    bevelBottomColor: Color = HubPalette.Mahogany_FF4E0A0A,
    cornerRadius: Dp = 14.dp,
    contentPaddingHorizontal: Dp = 16.dp,
    contentPaddingVertical: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "beveledCtaScale",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "ctaMetallicSheen")
    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.55f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "ctaSheenX",
    )
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .heightIn(min = 48.dp)
            .shadow(
                elevation = if (isPressed) 2.dp else 7.dp,
                shape = shape,
                ambientColor = LacquerRed.copy(alpha = 0.5f),
                spotColor = MahoganyInk.copy(alpha = 0.65f),
            )
            .clip(shape)
            .background(bevelBottomColor)
            .padding(bottom = if (isPressed) 1.dp else 3.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(accentStart, accentEnd)
                )
            )
            .border(
                width = 1.2.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        BurnishedGoldBright,
                        BurnishedGold.copy(alpha = 0.72f),
                    )
                ),
                shape = shape,
            )
            .drawWithContent {
                drawContent()
                // Top specular glass highlight line
                drawLine(
                    color = IvoryCardSurface.copy(alpha = 0.36f),
                    start = Offset(10.dp.toPx(), 1.5.dp.toPx()),
                    end = Offset(size.width - 10.dp.toPx(), 1.5.dp.toPx()),
                    strokeWidth = 1.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Diagonal metallic sheen sweep
                if (shimmer && enabled) {
                    val x = size.width * sheenProgress
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                BurnishedGoldBright.copy(alpha = 0.22f),
                                IvoryCardSurface.copy(alpha = 0.28f),
                                Color.Transparent,
                            ),
                            start = Offset(x - size.width * 0.24f, 0f),
                            end = Offset(x + size.width * 0.12f, size.height),
                        )
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = IvoryCardSurface.copy(alpha = 0.3f)),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = contentPaddingHorizontal,
                vertical = contentPaddingVertical,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            content = content,
        )
    }
}

/**
 * Tinted dark obsidian translucent pill for legibility directly over rich poster art.
 */
@Composable
fun TranslucentObsidianChip(
    modifier: Modifier = Modifier,
    borderColor: Color = BurnishedGoldBright.copy(alpha = 0.65f),
    backgroundColor: Color = MahoganyInk.copy(alpha = 0.78f),
    cornerRadius: Dp = 999.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable RowScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val contentRow: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            content = content,
        )
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier,
        ) {
            contentRow()
        }
    } else {
        Surface(
            shape = shape,
            color = backgroundColor,
            border = BorderStroke(1.dp, borderColor),
            modifier = modifier,
        ) {
            contentRow()
        }
    }
}

/**
 * Animated breathing golden beacon dot used on active turns, live quests, and online rooms.
 */
@Composable
fun LiveBeaconDot(
    color: Color = BurnishedGoldBright,
    size: Dp = 8.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "liveBeaconDot")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "beaconPulse",
    )
    Canvas(modifier = modifier.size(size * 1.8f)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawCircle(
            color = color.copy(alpha = 0.32f * pulse),
            radius = (this.size.minDimension / 2f) * (0.72f + 0.28f * pulse),
            center = center,
        )
        drawCircle(
            color = color,
            radius = (size.toPx() / 2f),
            center = center,
        )
    }
}

/**
 * Horizontal ornamental brass rule with central diamond crest separating major tabletop sections.
 */
@Composable
fun BrassOrnamentDivider(
    modifier: Modifier = Modifier,
    color: Color = BurnishedGold.copy(alpha = 0.65f),
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .size(height = 10.dp, width = 120.dp),
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val gap = 10.dp.toPx()
        val diamondR = 3.5.dp.toPx()

        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, color),
                startX = 0f,
                endX = (midX - gap).coerceAtLeast(1f),
            ),
            start = Offset(0f, midY),
            end = Offset((midX - gap).coerceAtLeast(0f), midY),
            strokeWidth = 1.1.dp.toPx(),
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(color, Color.Transparent),
                startX = (midX + gap).coerceAtMost(size.width),
                endX = size.width,
            ),
            start = Offset((midX + gap).coerceAtMost(size.width), midY),
            end = Offset(size.width, midY),
            strokeWidth = 1.1.dp.toPx(),
        )
        val path = Path().apply {
            moveTo(midX, midY - diamondR)
            lineTo(midX + diamondR, midY)
            lineTo(midX, midY + diamondR)
            lineTo(midX - diamondR, midY)
            close()
        }
        drawPath(path = path, color = color)
    }
}

/**
 * Subtle progress glow fill track used in Quest Ticker & Leaderboard stat meters.
 */
@Composable
fun GlowingBrassProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 7.dp,
    trackColor: Color = MahoganyInk.copy(alpha = 0.45f),
    fillStart: Color = BurnishedGold,
    fillEnd: Color = BurnishedGoldBright,
) {
    val clamped = progress.coerceIn(0f, 1f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .size(height = height, width = 100.dp),
    ) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(
            color = trackColor,
            size = size,
            cornerRadius = radius,
        )
        if (clamped > 0f) {
            val fillWidth = (size.width * clamped).coerceAtLeast(size.height)
            drawRoundRect(
                brush = Brush.horizontalGradient(listOf(fillStart, fillEnd)),
                size = Size(fillWidth, size.height),
                cornerRadius = radius,
            )
            // Specular highlight strip on top half of fill
            drawRoundRect(
                color = IvoryCardSurface.copy(alpha = 0.34f),
                topLeft = Offset(2.dp.toPx(), 1.dp.toPx()),
                size = Size((fillWidth - 4.dp.toPx()).coerceAtLeast(0f), size.height * 0.35f),
                cornerRadius = radius,
            )
        }
    }
}

/**
 * Bilingual tabletop confirmation dialog shown whenever a match or lobby HOST tries to leave.
 * Gives the host an explicit choice between terminating the room for all players, leaving while
 * keeping the online room open (for resuming or other players), or staying in the game.
 */
@Composable
fun HostLeaveOrTerminateDialog(
    isPersian: Boolean,
    isOnline: Boolean,
    isLobby: Boolean = false,
    onTerminateGame: () -> Unit,
    onLeaveKeepOpen: (() -> Unit)? = null,
    onStay: () -> Unit,
) {
    val title = when {
        isLobby && isPersian -> "خروج میزبان از لابی"
        isLobby -> "Host Leaving Lobby"
        isOnline && isPersian -> "خروج میزبان از بازی"
        isOnline -> "Host Leaving Match"
        isPersian -> "پایان دادن به میز محلی؟"
        else -> "End Local Hosted Game?"
    }
    val body = when {
        isLobby && isOnline && isPersian -> "شما میزبان این لابی هستید. آیا می‌خواهید لابی را برای همه بازیکنان ببندید و حذف کنید، یا فقط خارج شوید و لابی باز بماند؟"
        isLobby && isOnline -> "You are hosting this lobby. Would you like to terminate the lobby for everyone, or leave it open so players can stay or rejoin?"
        isOnline && isPersian -> "شما میزبان این بازی آنلاین هستید. آیا می‌خواهید بازی را برای همه بازیکنان پایان دهید (لغو بازی)، یا فقط خارج شوید تا بازی باز بماند و قابل ادامه باشد؟"
        isOnline -> "You are the host of this online match. Do you want to terminate the game for everyone, or leave and keep the match open so players can continue or resume later?"
        isPersian -> "شما میزبان این میز بلوتوث/وای‌فای هستید. با خروج شما، بازی برای تمام بازیکنان متصل پایان می‌یابد."
        else -> "You are hosting this local Nearby table. Leaving will terminate the match for all connected players."
    }
    val terminateLabel = when {
        isLobby && isPersian -> "بستن و حذف لابی برای همه"
        isLobby -> "Terminate Lobby for Everyone"
        isOnline && isPersian -> "پایان دادن به بازی برای همه"
        isOnline -> "Terminate Game for Everyone"
        isPersian -> "پایان دادن به بازی و خروج"
        else -> "Terminate Game & Leave"
    }
    val keepOpenLabel = when {
        isLobby && isPersian -> "خروج و باز ماندن لابی"
        isLobby -> "Leave & Keep Lobby Open"
        isPersian -> "خروج و باز ماندن بازی"
        else -> "Leave & Keep Game Open"
    }
    val stayLabel = if (isPersian) "ماندن در بازی" else "Stay in Game"

    AlertDialog(
        onDismissRequest = onStay,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                BeveledLacquerCtaButton(
                    onClick = onTerminateGame,
                    shimmer = false,
                    cornerRadius = 14.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("host_exit_terminate_btn"),
                ) {
                    Text(
                        text = terminateLabel,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = IvoryCardSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isOnline && onLeaveKeepOpen != null) {
                    OutlinedButton(
                        onClick = onLeaveKeepOpen,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, BurnishedGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("host_exit_leave_keep_open_btn"),
                    ) {
                        Text(
                            text = keepOpenLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(
                onClick = onStay,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("host_exit_stay_btn"),
            ) {
                Text(
                    text = stayLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
    )
}

/**
 * Clean bilingual Leave Match confirmation dialog for non-host or pass-and-play sessions.
 */
@Composable
fun LeaveTableConfirmDialog(
    title: String,
    body: String,
    leaveLabel: String,
    stayLabel: String,
    onLeave: () -> Unit,
    onStay: () -> Unit,
    restartLabel: String? = null,
    onRestart: (() -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onStay,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (onRestart != null && !restartLabel.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onRestart,
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("leave_table_restart_btn"),
                    ) {
                        Text(
                            text = restartLabel,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onLeave,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("leave_table_confirm_btn"),
            ) {
                Text(
                    text = leaveLabel,
                    color = LacquerRed,
                    fontWeight = FontWeight.Bold,
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onStay,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("leave_table_stay_btn"),
            ) {
                Text(
                    text = stayLabel,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        },
    )
}

/**
 * Smooth rolling odometer counter for scores, cash, morale, tricks, and telemetry readouts.
 * Slides digits upward when increasing and downward when decreasing without layout jitter.
 */
@Composable
fun GuildAnimatedCounterText(
    numericValue: Int,
    formattedText: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = 1,
) {
    AnimatedContent(
        targetState = numericValue to formattedText,
        transitionSpec = {
            val increasing = targetState.first >= initialState.first
            val enter = slideInVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            ) { height -> if (increasing) height / 2 else -height / 2 } + fadeIn(tween(150))
            val exit = slideOutVertically(
                animationSpec = tween(140, easing = FastOutSlowInEasing),
            ) { height -> if (increasing) -height / 2 else height / 2 } + fadeOut(tween(120))
            (enter togetherWith exit).using(SizeTransform(clip = false))
        },
        contentKey = { it.second },
        modifier = modifier,
        label = "guild_animated_counter",
    ) { (_, label) ->
        Text(
            text = label,
            style = style,
            color = color,
            textAlign = textAlign,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Crisp staggered entrance animation for Hub showcase cards, launcher tiles, and list items.
 * Runs purely on GPU graphicsLayer (alpha + translationY + subtle scale) on initial composition.
 */
@Composable
fun GuildStaggeredReveal(
    index: Int,
    modifier: Modifier = Modifier,
    stepDelayMs: Int = 38,
    maxDelayMs: Int = 220,
    slideDistancePx: Float = 20f,
    content: @Composable BoxScope.() -> Unit,
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        val delayMs = (index.coerceAtLeast(0) * stepDelayMs).coerceAtMost(maxDelayMs)
        if (delayMs > 0) delay(delayMs.toLong())
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val p = progress.value.coerceIn(0f, 1.05f)
            alpha = p.coerceIn(0f, 1f)
            translationY = (1f - p) * slideDistancePx
            val s = 0.975f + 0.025f * p
            scaleX = s
            scaleY = s
        },
        content = content,
    )
}

/**
 * Tactile spring pop-pulse wrapper that subtly bounces once whenever [triggerKey] changes
 * (e.g., when a trump suit locks in, Hearts breaks, a trick tally increments, or a combo updates).
 */
@Composable
fun GuildChangePopBox(
    triggerKey: Any?,
    modifier: Modifier = Modifier,
    peakScale: Float = 1.12f,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val scaleAnim = remember { Animatable(1f) }
    val initialized = remember { androidx.compose.runtime.mutableStateOf(false) }
    LaunchedEffect(triggerKey) {
        if (!initialized.value) {
            initialized.value = true
            return@LaunchedEffect
        }
        scaleAnim.snapTo(peakScale)
        scaleAnim.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium,
            ),
        )
    }
    Box(
        modifier = modifier.graphicsLayer {
            val s = scaleAnim.value
            scaleX = s
            scaleY = s
        },
        contentAlignment = contentAlignment,
        content = content,
    )
}



