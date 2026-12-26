package com.example.core.missions

import com.example.core.theme.HubPalette
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.BoardSfx
import com.example.core.audio.LocalSoundManager
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.registry.GameCatalog
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Stages for the Daily Mission celebration choreography:
 * - [MISSION_COMPLETED]: Shown immediately when a mission hits 100% during play, offering 1-tap collection.
 * - [REWARD_COLLECTING]: Plays the full Bezier coin flight from the reward crest into the player's Profile Purse.
 */
enum class MissionCelebrationStage {
    MISSION_COMPLETED,
    REWARD_COLLECTING,
}

data class MissionCelebrationEvent(
    val id: String = UUID.randomUUID().toString(),
    val stage: MissionCelebrationStage,
    val templateId: String,
    val gameId: String = DailyMissionCatalog.ANY_GAME_ID,
    val titleEn: String,
    val titleFa: String,
    val rewardCoins: Int,
    val previousCoins: Int,
    val newCoins: Int,
    val isDailyChest: Boolean = false,
    val streakDays: Int = 0,
) {
    fun title(isPersian: Boolean): String = if (isPersian) titleFa else titleEn
}

private data class ConfettiSpark(
    val angleRad: Float,
    val speedFactor: Float,
    val sizeDp: Float,
    val spinDeg: Float,
    val color: Color,
    val isDiamond: Boolean,
    val gravityFactor: Float,
)

private data class FlyingCoinSpec(
    val startFraction: Float,
    val durationFraction: Float,
    val arcSpreadX: Float,
    val arcLiftY: Float,
    val spinTurns: Float,
    val radiusDp: Float,
)

/**
 * Engaging Compose Canvas + Spring celebration overlay for Daily Mission completion & reward claiming.
 * Shows rotating brass sunburst rays, fireworks confetti sparks, animated checkmark/chest crest,
 * 12 sculpted metallic Guild Coins flying along curved Bezier paths straight into the player's
 * live Profile Purse card, golden impact shockwaves, and a rolling coin balance counter.
 */
@Composable
fun MissionRewardCelebrationOverlay(
    event: MissionCelebrationEvent,
    playerName: String,
    playerAvatarId: Int,
    onClaimNow: (templateId: String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val soundManager = LocalSoundManager.current

    BackHandler { onDismiss() }

    val isCollecting = event.stage == MissionCelebrationStage.REWARD_COLLECTING

    // Choreographed Animatables
    val cardScale = remember(event.id) { Animatable(0.76f) }
    val cardAlpha = remember(event.id) { Animatable(0f) }
    val emblemPop = remember(event.id) { Animatable(0.25f) }
    val checkDrawProgress = remember(event.id) { Animatable(0f) }
    val confettiProgress = remember(event.id) { Animatable(0f) }
    val coinFlightProgress = remember(event.id, event.stage) { Animatable(0f) }
    val profilePulse = remember(event.id, event.stage) { Animatable(1f) }
    val addedBadgeRise = remember(event.id, event.stage) { Animatable(0f) }

    // Continuous subtle rotation for golden sunburst rays & crest halo
    val infiniteTransition = rememberInfiniteTransition(label = "celebration_ambient")
    val sunburstRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "sunburst_rotation",
    )
    val haloBreath by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "halo_breath",
    )

    // Pre-computed deterministic confetti sparks & 12 Bezier coin paths
    val confettiParticles = remember(event.id) {
        val rng = Random(event.id.hashCode())
        val palette = listOf(
            BurnishedGoldBright,
            BurnishedGold,
            ImperialJade,
            HubPalette.Teal_FF4CD6A8,
            LacquerRed,
            IvoryCardSurface,
        )
        List(44) { idx ->
            val angle = (idx / 44f) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.28f
            ConfettiSpark(
                angleRad = angle,
                speedFactor = 0.48f + rng.nextFloat() * 0.72f,
                sizeDp = 5f + rng.nextFloat() * 6f,
                spinDeg = (if (rng.nextBoolean()) 1f else -1f) * (180f + rng.nextFloat() * 340f),
                color = palette[idx % palette.size],
                isDiamond = idx % 3 != 0,
                gravityFactor = 0.45f + rng.nextFloat() * 0.55f,
            )
        }
    }

    val flyingCoins = remember(event.id) {
        val rng = Random(event.id.hashCode() xor 0x5F3759DF)
        val count = if (event.isDailyChest) 14 else 12
        List(count) { i ->
            val side = if (i % 2 == 0) 1f else -1f
            FlyingCoinSpec(
                startFraction = i * (0.44f / count.toFloat()),
                durationFraction = 0.44f,
                arcSpreadX = side * (0.45f + rng.nextFloat() * 0.85f),
                arcLiftY = -0.35f - rng.nextFloat() * 0.55f,
                spinTurns = 2.0f + rng.nextFloat() * 2.5f,
                radiusDp = 10.5f + rng.nextFloat() * 3.5f,
            )
        }
    }

    // Dynamic root-relative coordinates for Bezier launch (emblem) -> landing (profile purse)
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var emblemCenterInRoot by remember { mutableStateOf<Offset?>(null) }
    var purseCenterInRoot by remember { mutableStateOf<Offset?>(null) }

    // Stage 1: Entrance burst (plays whenever a new celebration opens)
    LaunchedEffect(event.id) {
        haptics.milestoneConfirm()
        launch {
            cardAlpha.animateTo(1f, animationSpec = tween(220))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            emblemPop.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.48f,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        launch {
            delay(140L)
            checkDrawProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
            )
        }
        launch {
            confettiProgress.snapTo(0f)
            confettiProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 1_650, easing = FastOutSlowInEasing),
            )
        }
    }

    // Stage 2 & 3: Coin flight to Profile Purse + rolling balance + impact pulses
    LaunchedEffect(event.id, event.stage) {
        if (event.stage == MissionCelebrationStage.REWARD_COLLECTING) {
            // Re-pop confetti & emblem slightly when transitioning from Completed -> Collecting
            launch {
                confettiProgress.snapTo(0f)
                confettiProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_650, easing = FastOutSlowInEasing),
                )
            }
            launch {
                delay(160L)
                coinFlightProgress.snapTo(0f)
                coinFlightProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1_220, easing = LinearEasing),
                )
            }
            // Staggered haptic + profile bounce right as coin waves land on the profile purse
            launch {
                delay(620L)
                repeat(4) { wave ->
                    haptics.cardTap()
                    if (wave == 3) {
                        soundManager?.play(BoardSfx.MILESTONE_FANFARE)
                    }
                    profilePulse.animateTo(
                        targetValue = 1.07f,
                        animationSpec = tween(durationMillis = 75),
                    )
                    profilePulse.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                    )
                    delay(95L)
                }
            }
            launch {
                delay(640L)
                addedBadgeRise.snapTo(0f)
                addedBadgeRise.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    // Compute live rolling coin balance synced directly to coin arrival fraction (0.36..0.94)
    val rollFraction = if (isCollecting) {
        ((coinFlightProgress.value - 0.34f) / 0.58f).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedCoins = if (isCollecting) {
        (event.previousCoins + ((event.newCoins - event.previousCoins) * rollFraction).roundToInt())
            .coerceIn(minOf(event.previousCoins, event.newCoins), maxOf(event.previousCoins, event.newCoins))
    } else {
        event.previousCoins
    }
    val transferComplete = isCollecting && coinFlightProgress.value >= 0.92f

    val gameLabel = remember(event.gameId, strings.isPersian) {
        if (event.gameId == DailyMissionCatalog.ANY_GAME_ID) {
            strings.allGuildHallGamesLabel
        } else {
            GameCatalog.gameById(event.gameId)?.title(strings.isPersian)
                ?: strings.allGuildHallGamesLabel
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                rootOrigin = coords.positionInRoot()
            }
            .background(HubPalette.AlphaD9Mahogany_D9120A09.copy(alpha = 0.86f * cardAlpha.value))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {
                    if (!isCollecting || transferComplete) {
                        onDismiss()
                    }
                },
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("mission_reward_celebration_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        // LAYER 1: Rotating Golden Sunburst Halo + Fireworks Confetti Fountain
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .alpha(cardAlpha.value),
        ) {
            val burstCenter = emblemCenterInRoot?.minus(rootOrigin)
                ?: Offset(size.width * 0.5f, size.height * 0.36f)

            // Rotating gilded sunbeams
            val beamCount = 14
            val maxRayRadius = size.minDimension * 0.62f * haloBreath
            rotate(degrees = sunburstRotation, pivot = burstCenter) {
                for (i in 0 until beamCount) {
                    val startAngle = (i * (360f / beamCount)) * (PI.toFloat() / 180f)
                    val spread = (11f) * (PI.toFloat() / 180f)
                    val path = Path().apply {
                        moveTo(burstCenter.x, burstCenter.y)
                        lineTo(
                            burstCenter.x + cos(startAngle - spread) * maxRayRadius,
                            burstCenter.y + sin(startAngle - spread) * maxRayRadius,
                        )
                        lineTo(
                            burstCenter.x + cos(startAngle + spread) * maxRayRadius,
                            burstCenter.y + sin(startAngle + spread) * maxRayRadius,
                        )
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                BurnishedGoldBright.copy(alpha = 0.24f),
                                BurnishedGold.copy(alpha = 0.06f),
                                Color.Transparent,
                            ),
                            center = burstCenter,
                            radius = maxRayRadius,
                        ),
                    )
                }
            }

            // Warm pulsing radial aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        BurnishedGoldBright.copy(alpha = 0.32f),
                        LacquerRed.copy(alpha = 0.12f),
                        Color.Transparent,
                    ),
                    center = burstCenter,
                    radius = size.minDimension * 0.42f * haloBreath,
                ),
                radius = size.minDimension * 0.42f * haloBreath,
                center = burstCenter,
            )

            // Confetti & golden spark fountain
            val p = confettiProgress.value
            if (p > 0f && p < 1f) {
                val maxDist = size.minDimension * 0.52f
                val alphaFade = (1f - ((p - 0.62f) / 0.38f).coerceIn(0f, 1f))
                confettiParticles.forEach { spark ->
                    val travel = maxDist * spark.speedFactor * (1f - (1f - p) * (1f - p))
                    val gravityY = size.height * 0.14f * spark.gravityFactor * p * p
                    val cx = burstCenter.x + cos(spark.angleRad) * travel
                    val cy = burstCenter.y + sin(spark.angleRad) * travel + gravityY
                    val sz = spark.sizeDp.dp.toPx() * (1f - p * 0.25f)
                    val drawColor = spark.color.copy(alpha = alphaFade)

                    rotate(degrees = spark.spinDeg * p, pivot = Offset(cx, cy)) {
                        if (spark.isDiamond) {
                            val diamond = Path().apply {
                                moveTo(cx, cy - sz)
                                lineTo(cx + sz * 0.65f, cy)
                                lineTo(cx, cy + sz)
                                lineTo(cx - sz * 0.65f, cy)
                                close()
                            }
                            drawPath(path = diamond, color = drawColor)
                        } else {
                            drawRoundRect(
                                color = drawColor,
                                topLeft = Offset(cx - sz * 0.85f, cy - sz * 0.35f),
                                size = Size(sz * 1.7f, sz * 0.7f),
                            )
                        }
                    }
                }
            }
        }

        // LAYER 2: Gilded Celebration Card + Live Player Profile Target
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(2.dp, BurnishedGoldBright),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp),
            modifier = Modifier
                .padding(horizontal = 22.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .scale(cardScale.value)
                .alpha(cardAlpha.value)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}, // absorb taps inside card
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            )
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Top Ceremonial Ribbon
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (event.isDailyChest) LacquerRed else ImperialJade,
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (event.isDailyChest) strings.dailyChestUnlockedRibbon else strings.missionCompletedRibbon,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.1.sp,
                            ),
                            color = IvoryCardSurface,
                        )
                    }
                }

                // Hero Reward Emblem (Coin Launch Origin)
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(emblemPop.value)
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInRoot()
                            emblemCenterInRoot = Offset(
                                x = pos.x + coords.size.width / 2f,
                                y = pos.y + coords.size.height / 2f,
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    // Rotating Outer Filigree Ring
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val ringRadius = size.minDimension / 2f - 4.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    BurnishedGoldBright.copy(alpha = 0.35f),
                                    Color.Transparent,
                                )
                            ),
                            radius = size.minDimension / 2f,
                        )
                        rotate(degrees = -sunburstRotation * 1.4f) {
                            drawCircle(
                                color = BurnishedGoldBright,
                                radius = ringRadius,
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                            for (dot in 0 until 8) {
                                val a = dot * (PI.toFloat() / 4f)
                                drawCircle(
                                    color = IvoryCardSurface,
                                    radius = 2.6.dp.toPx(),
                                    center = Offset(
                                        x = center.x + cos(a) * ringRadius,
                                        y = center.y + sin(a) * ringRadius,
                                    ),
                                )
                            }
                        }
                    }

                    // Inner Lacquer/Jade Medallion with Animated Checkmark or Gift Chest
                    Surface(
                        shape = CircleShape,
                        color = if (event.isDailyChest) LacquerRed else ImperialJade,
                        border = BorderStroke(2.5.dp, BurnishedGoldBright),
                        modifier = Modifier.size(72.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (event.isDailyChest) {
                                Icon(
                                    imageVector = Icons.Default.CardGiftcard,
                                    contentDescription = strings.dailyChestTitle,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(36.dp),
                                )
                            } else {
                                // Smoothly drawn animated checkmark stroke
                                Canvas(modifier = Modifier.size(36.dp)) {
                                    val t = checkDrawProgress.value
                                    val p1 = Offset(size.width * 0.18f, size.height * 0.52f)
                                    val p2 = Offset(size.width * 0.42f, size.height * 0.76f)
                                    val p3 = Offset(size.width * 0.84f, size.height * 0.26f)
                                    val path = Path().apply {
                                        moveTo(p1.x, p1.y)
                                        if (t <= 0.4f) {
                                            val seg = (t / 0.4f).coerceIn(0f, 1f)
                                            lineTo(
                                                p1.x + (p2.x - p1.x) * seg,
                                                p1.y + (p2.y - p1.y) * seg,
                                            )
                                        } else {
                                            lineTo(p2.x, p2.y)
                                            val seg = ((t - 0.4f) / 0.6f).coerceIn(0f, 1f)
                                            lineTo(
                                                p2.x + (p3.x - p2.x) * seg,
                                                p2.y + (p3.y - p2.y) * seg,
                                            )
                                        }
                                    }
                                    drawPath(
                                        path = path,
                                        color = BurnishedGoldBright,
                                        style = Stroke(
                                            width = 5.dp.toPx(),
                                            cap = StrokeCap.Round,
                                            join = StrokeJoin.Round,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Mission Title & Reward Pill
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = event.title(strings.isPersian),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = gameLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                // Highlighted Reward Pill (+XX Guild Coins) + Active Daily Streak Chip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.5.dp, BurnishedGold),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                        ) {
                            GuildCoinGlyph(size = 22.dp)
                            Text(
                                text = "+${strings.digits(event.rewardCoins)} ${strings.coinsUnit}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }

                    if (event.streakDays > 0) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = LacquerRed,
                            border = BorderStroke(1.5.dp, BurnishedGoldBright),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocalFireDepartment,
                                    contentDescription = strings.dailyStreakTitle,
                                    tint = HubPalette.Amber_FFFFB830,
                                    modifier = Modifier.size(19.dp),
                                )
                                Text(
                                    text = String.format(strings.dailyStreakFormat, strings.digits(event.streakDays)),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                )
                            }
                        }
                    }
                }

                // LIVE PLAYER PROFILE DESTINATION CARD (Coins fly straight into this purse!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(profilePulse.value),
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.Transparent,
                        border = BorderStroke(
                            width = if (transferComplete) 2.dp else 1.4.dp,
                            color = if (transferComplete) HubPalette.Teal_FF4CD6A8 else BurnishedGoldBright.copy(alpha = 0.8f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("celebration_profile_card"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            HubPalette.Mahogany_FF281916,
                                            HubPalette.Mahogany_FF3A1D18,
                                            HubPalette.Mahogany_FF251714,
                                        )
                                    )
                                )
                                .padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp),
                        ) {
                            PixelAvatarMedallion(
                                avatarId = playerAvatarId,
                                ringColor = if (transferComplete) HubPalette.Teal_FF4CD6A8 else BurnishedGoldBright,
                                size = 48.dp,
                                isActive = true,
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.profilePurseLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                                    ),
                                    color = BurnishedGoldBright.copy(alpha = 0.86f),
                                )
                                Text(
                                    text = playerName.ifBlank { strings.guildPlayerFallback },
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                AnimatedVisibility(
                                    visible = transferComplete,
                                    enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                    exit = fadeOut(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = HubPalette.Emerald_FF6EF0C0,
                                            modifier = Modifier.size(13.dp),
                                        )
                                        Text(
                                            text = strings.rewardAddedToProfileLabel,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            ),
                                            color = HubPalette.Emerald_FF9DF8D6,
                                        )
                                    }
                                }
                            }

                            // Coin Landing Target: Live Rolling Profile Purse Pill
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = HubPalette.Mahogany_FF1A110F,
                                border = BorderStroke(
                                    width = 1.3.dp,
                                    color = if (transferComplete) HubPalette.Emerald_FF6EF0C0 else BurnishedGoldBright,
                                ),
                                modifier = Modifier
                                    .onGloballyPositioned { coords ->
                                        val pos = coords.positionInRoot()
                                        purseCenterInRoot = Offset(
                                            x = pos.x + coords.size.width / 2f,
                                            y = pos.y + coords.size.height / 2f,
                                        )
                                    }
                                    .testTag("celebration_profile_coin_counter"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    GuildCoinGlyph(size = 20.dp)
                                    Text(
                                        text = strings.digits(displayedCoins),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                                        ),
                                        color = BurnishedGoldBright,
                                    )
                                }
                            }
                        }
                    }

                    // Floating "+XX" Pop-Up Tag rising above the Purse during coin arrival
                    if (isCollecting && addedBadgeRise.value > 0.02f) {
                        val riseT = addedBadgeRise.value
                        val badgeAlpha = if (riseT < 0.75f) 1f else ((1f - riseT) / 0.25f).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = ImperialJade,
                            border = BorderStroke(1.dp, BurnishedGoldBright),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 14.dp)
                                .offset { IntOffset(x = 0, y = (-12.dp.toPx() - riseT * 26.dp.toPx()).roundToInt()) }
                                .alpha(badgeAlpha),
                        ) {
                            Text(
                                text = "+${strings.digits(event.rewardCoins)}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Action Buttons (min 48.dp touch target)
                AnimatedContent(
                    targetState = event.stage,
                    label = "celebration_actions",
                ) { stage ->
                    if (stage == MissionCelebrationStage.MISSION_COMPLETED) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("celebration_later_btn"),
                            ) {
                                Text(
                                    text = strings.claimLaterButton,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Button(
                                onClick = {
                                    haptics.tradeAccepted()
                                    onClaimNow(event.templateId)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("celebration_collect_now_btn"),
                            ) {
                                GuildCoinGlyph(size = 18.dp)
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = String.format(
                                        strings.collectToProfileButtonFormat,
                                        strings.digits(event.rewardCoins),
                                    ),
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = IvoryCardSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (transferComplete) ImperialJade else LacquerRed,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("celebration_continue_btn"),
                        ) {
                            if (transferComplete) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = IvoryCardSurface,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = strings.celebrationAwesomeButton,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                            )
                        }
                    }
                }
            }
        }

        // LAYER 3: Foreground Sculpted Flying Coins + Comet Stardust + Purse Impact Shockwaves
        if (isCollecting) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val startPt = emblemCenterInRoot?.minus(rootOrigin)
                    ?: Offset(size.width * 0.5f, size.height * 0.36f)
                val endPt = purseCenterInRoot?.minus(rootOrigin)
                    ?: Offset(size.width * 0.68f, size.height * 0.61f)

                val globalT = coinFlightProgress.value
                val spreadPx = size.width * 0.34f
                val liftPx = size.height * 0.16f

                flyingCoins.forEach { coin ->
                    val localT = ((globalT - coin.startFraction) / coin.durationFraction)
                    if (localT in 0f..1f) {
                        val eased = FastOutSlowInEasing.transform(localT)
                        val ctrl = Offset(
                            x = (startPt.x + endPt.x) * 0.5f + coin.arcSpreadX * spreadPx,
                            y = minOf(startPt.y, endPt.y) + coin.arcLiftY * liftPx,
                        )
                        val pos = quadraticBezier(startPt, ctrl, endPt, eased)

                        // Golden comet stardust trail behind each flying coin
                        for (trailIdx in 1..4) {
                            val trailT = (eased - trailIdx * 0.045f).coerceAtLeast(0f)
                            val trailPos = quadraticBezier(startPt, ctrl, endPt, trailT)
                            val trailAlpha = (1f - trailIdx / 5f) * 0.55f * (1f - localT * 0.5f)
                            drawCircle(
                                color = BurnishedGoldBright.copy(alpha = trailAlpha),
                                radius = (coin.radiusDp * (0.45f - trailIdx * 0.07f)).dp.toPx(),
                                center = trailPos,
                            )
                        }

                        // Sculpted spinning 3D-foreshortened metallic Guild Coin
                        val coinScale = when {
                            localT < 0.15f -> 0.5f + (localT / 0.15f) * 0.65f
                            localT > 0.85f -> 1.15f - ((localT - 0.85f) / 0.15f) * 0.45f
                            else -> 1.15f
                        }
                        val spinCos = cos(localT * coin.spinTurns * 2f * PI.toFloat())
                        val scaleX = (abs(spinCos) * 0.72f + 0.28f) * coinScale
                        drawSculptedGuildCoin(
                            center = pos,
                            radius = coin.radiusDp.dp.toPx(),
                            scaleX = scaleX,
                            scaleY = coinScale,
                        )
                    } else if (localT > 1f && localT < 1.32f) {
                        // Expanding golden impact shockwave at the player's Profile Purse!
                        val ringT = ((localT - 1f) / 0.32f).coerceIn(0f, 1f)
                        val ringRadius = (16f + ringT * 38f).dp.toPx()
                        val ringAlpha = (1f - ringT) * 0.72f
                        drawCircle(
                            color = BurnishedGoldBright.copy(alpha = ringAlpha),
                            radius = ringRadius,
                            center = endPt,
                            style = Stroke(width = (3f * (1f - ringT) + 0.8f).dp.toPx()),
                        )
                    }
                }
            }
        }
    }
}

private fun quadraticBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val u = 1f - t
    val x = u * u * p0.x + 2f * u * t * p1.x + t * t * p2.x
    val y = u * u * p0.y + 2f * u * t * p1.y + t * t * p2.y
    return Offset(x, y)
}

private fun DrawScope.drawSculptedGuildCoin(
    center: Offset,
    radius: Float,
    scaleX: Float,
    scaleY: Float,
) {
    withTransform({
        translate(left = center.x, top = center.y)
        scale(scaleX = scaleX, scaleY = scaleY, pivot = Offset.Zero)
    }) {
        // Metallic beveled coin body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    HubPalette.Gold_FFFFF2B0,
                    BurnishedGoldBright,
                    BurnishedGold,
                    HubPalette.Amber_FF8C620E,
                ),
                center = Offset(-radius * 0.25f, -radius * 0.28f),
                radius = radius * 1.35f,
            ),
            radius = radius,
            center = Offset.Zero,
        )
        // Engraved rim
        drawCircle(
            color = MahoganyInk.copy(alpha = 0.45f),
            radius = radius * 0.74f,
            center = Offset.Zero,
            style = Stroke(width = radius * 0.13f),
        )
        // Traditional square guild mint center
        val sq = radius * 0.28f
        drawRect(
            color = MahoganyInk.copy(alpha = 0.80f),
            topLeft = Offset(-sq, -sq),
            size = Size(sq * 2f, sq * 2f),
        )
        drawRect(
            color = BurnishedGoldBright.copy(alpha = 0.82f),
            topLeft = Offset(-sq, -sq),
            size = Size(sq * 2f, sq * 2f),
            style = Stroke(width = radius * 0.08f),
        )
    }
}
