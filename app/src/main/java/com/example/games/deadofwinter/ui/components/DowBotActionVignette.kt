package com.example.games.deadofwinter.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Biotech
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hotel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.viewmodel.DowBotPacing
import kotlin.math.PI
import kotlin.math.sin

/**
 * Every accepted bot action is narrated by a short, action-specific scene. The scene lives inside
 * the notice card, so its lifetime is exactly the pacing beat that gates the next bot action.
 */
enum class DowBotActionMotion {
    SLIDE,
    STRIKE,
    SCAN,
    BUILD,
    SWEEP,
    POP,
    TRANSFER,
    PULSE,
    SPARKLE,
}

/** Pure mapping so every engine action type is covered by a deliberate motion. */
internal fun dowBotActionMotion(actionType: String): DowBotActionMotion = when (actionType) {
    DowActionTypes.MOVE, DowActionTypes.ATTRACT -> DowBotActionMotion.SLIDE
    DowActionTypes.ATTACK_ZOMBIE,
    DowActionTypes.ATTACK_SURVIVOR,
    DowActionTypes.ATTACK_BANDIT,
    DowActionTypes.CHOOSE_BITE_SPREAD,
    -> DowBotActionMotion.STRIKE
    DowActionTypes.SEARCH,
    DowActionTypes.RESOLVE_SEARCH,
    DowActionTypes.REPEAT_SEARCH,
    DowActionTypes.DRAW_SCAVENGER_GEAR,
    DowActionTypes.RESOLVE_SCAVENGER_GEAR,
    -> DowBotActionMotion.SCAN
    DowActionTypes.BARRICADE, DowActionTypes.BUILD_IMPROVEMENT -> DowBotActionMotion.BUILD
    DowActionTypes.CLEAN_WASTE -> DowBotActionMotion.SWEEP
    DowActionTypes.PLAY_ITEM,
    DowActionTypes.SPEND_FOOD,
    DowActionTypes.USE_ABILITY,
    DowActionTypes.TOGGLE_REST,
    -> DowBotActionMotion.POP
    DowActionTypes.HAND_OFF,
    DowActionTypes.REQUEST_CARD,
    DowActionTypes.RESPOND_CARD_REQUEST,
    DowActionTypes.VOTE_TO_EXILE,
    DowActionTypes.CAST_EXILE_VOTE,
    -> DowBotActionMotion.TRANSFER
    DowActionTypes.ADD_TO_CRISIS,
    DowActionTypes.RESOLVE_CROSSROADS,
    DowActionTypes.CONTAIN_RAXXON,
    DowActionTypes.RAID_RAXXON,
    DowActionTypes.END_TURN,
    DowActionTypes.RESOLVE_COLONY_PHASE,
    DowActionTypes.DRAW_PANIC_CARD,
    DowActionTypes.RESOLVE_PANIC,
    DowActionTypes.HEARTBEAT,
    DowActionTypes.DISCONNECT,
    DowActionTypes.RECLAIM_SEAT,
    -> DowBotActionMotion.PULSE
    else -> DowBotActionMotion.SPARKLE
}

private data class DowBotActionVisual(
    val icon: ImageVector,
    val accent: Color,
    val targetIcon: ImageVector? = null,
    val targetAccent: Color? = null,
)

private fun visualFor(notice: DowBotActionNotice): DowBotActionVisual = when (notice.actionType) {
    DowActionTypes.MOVE -> DowBotActionVisual(Icons.Default.DirectionsWalk, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.ATTRACT -> DowBotActionVisual(Icons.Default.Campaign, DeadOfWinterPalette.BarricadeTimber, Icons.Default.Groups, ImperialJade)
    DowActionTypes.ATTACK_ZOMBIE -> DowBotActionVisual(
        Icons.Default.GpsFixed,
        DeadOfWinterPalette.BiohazardCrimson,
        Icons.Default.Biotech,
        DeadOfWinterPalette.WasteMoss,
    )
    DowActionTypes.ATTACK_SURVIVOR -> DowBotActionVisual(
        Icons.Default.GpsFixed,
        DeadOfWinterPalette.BiohazardCrimson,
        Icons.Default.Person,
        DeadOfWinterPalette.MoraleHeart,
    )
    DowActionTypes.ATTACK_BANDIT -> DowBotActionVisual(
        Icons.Default.GpsFixed,
        DeadOfWinterPalette.BiohazardCrimson,
        Icons.Default.Dangerous,
        DeadOfWinterPalette.BarricadeTimber,
    )
    DowActionTypes.CHOOSE_BITE_SPREAD -> DowBotActionVisual(
        Icons.Default.Pets,
        DeadOfWinterPalette.BiohazardCrimson,
        Icons.Default.Person,
        DeadOfWinterPalette.MoraleHeart,
    )
    DowActionTypes.SEARCH,
    DowActionTypes.RESOLVE_SEARCH,
    DowActionTypes.REPEAT_SEARCH,
    -> DowBotActionVisual(Icons.Default.Search, DeadOfWinterPalette.FrostbiteCyan, Icons.Default.Inventory2, ImperialJade)
    DowActionTypes.DRAW_SCAVENGER_GEAR,
    DowActionTypes.RESOLVE_SCAVENGER_GEAR,
    -> DowBotActionVisual(Icons.Default.Backpack, DeadOfWinterPalette.SymbolTool, Icons.Default.Inventory2, ImperialJade)
    DowActionTypes.BARRICADE -> DowBotActionVisual(Icons.Default.Shield, DeadOfWinterPalette.BarricadeTimber)
    DowActionTypes.BUILD_IMPROVEMENT -> DowBotActionVisual(Icons.Default.Build, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.CLEAN_WASTE -> DowBotActionVisual(Icons.Default.CleaningServices, DeadOfWinterPalette.WasteMoss)
    DowActionTypes.PLAY_ITEM -> DowBotActionVisual(Icons.Default.Style, DeadOfWinterPalette.SymbolTool)
    DowActionTypes.SPEND_FOOD -> DowBotActionVisual(Icons.Default.Restaurant, DeadOfWinterPalette.SymbolFood)
    DowActionTypes.USE_ABILITY -> DowBotActionVisual(Icons.Default.AutoAwesome, DeadOfWinterPalette.FrostbiteCyan)
    DowActionTypes.TOGGLE_REST -> DowBotActionVisual(Icons.Default.Hotel, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.HAND_OFF,
    DowActionTypes.REQUEST_CARD,
    DowActionTypes.RESPOND_CARD_REQUEST,
    -> DowBotActionVisual(Icons.Default.Style, DeadOfWinterPalette.SymbolTool, Icons.Default.Person, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.VOTE_TO_EXILE,
    DowActionTypes.CAST_EXILE_VOTE,
    -> DowBotActionVisual(Icons.Default.Gavel, DeadOfWinterPalette.BarricadeTimber, Icons.Default.Person, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.ADD_TO_CRISIS -> DowBotActionVisual(Icons.Default.Campaign, DeadOfWinterPalette.CrossroadsHeaderAmber)
    DowActionTypes.RESOLVE_CROSSROADS -> DowBotActionVisual(Icons.Default.Explore, DeadOfWinterPalette.CrossroadsHeaderAmber)
    DowActionTypes.CONTAIN_RAXXON,
    DowActionTypes.RAID_RAXXON,
    -> DowBotActionVisual(Icons.Default.Biotech, DeadOfWinterPalette.BiohazardCrimson)
    DowActionTypes.DRAW_PANIC_CARD,
    DowActionTypes.RESOLVE_PANIC,
    -> DowBotActionVisual(Icons.Default.NotificationsActive, DeadOfWinterPalette.BiohazardCrimson)
    DowActionTypes.END_TURN -> DowBotActionVisual(Icons.Default.SkipNext, DeadOfWinterPalette.WeatheredInkMuted)
    DowActionTypes.RESOLVE_COLONY_PHASE -> DowBotActionVisual(Icons.Default.Groups, ImperialJade)
    DowActionTypes.HEARTBEAT,
    DowActionTypes.DISCONNECT,
    DowActionTypes.RECLAIM_SEAT,
    -> DowBotActionVisual(Icons.Default.Refresh, DeadOfWinterPalette.WeatheredInkMuted)
    else -> DowBotActionVisual(Icons.Default.Star, DeadOfWinterPalette.CrossroadsHeaderAmber)
}

/** Small action-specific scene, attached to the notice whose lifetime gates the next action. */
@Composable
fun DowBotActionVignette(notice: DowBotActionNotice, strings: DowStrings) {
    val progress = remember(notice.id) { Animatable(0f) }
    val motionEnabled = remember {
        Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ValueAnimator.areAnimatorsEnabled()
    }
    LaunchedEffect(notice.id) {
        if (motionEnabled) {
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(DowBotPacing.ACTION_ANIMATION_MS.toInt(), easing = FastOutSlowInEasing),
            )
        } else {
            progress.snapTo(1f)
        }
    }
    val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp).testTag("dow_bot_action_scene"),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp),
    ) {
        ActionStage(notice, strings, progress.value, direction)
        DeltaChips(notice, strings)
    }
}

@Composable
private fun ActionStage(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    direction: Float,
) {
    val motion = dowBotActionMotion(notice.actionType)
    val visual = visualFor(notice)
    BoxWithConstraints(
        Modifier
            .fillMaxWidth()
            .height(58.dp)
            .testTag("dow_bot_action_motion_${motion.name.lowercase()}"),
    ) {
        when (motion) {
            DowBotActionMotion.SLIDE -> SlideScene(notice, strings, progress, direction, visual, maxWidth)
            DowBotActionMotion.STRIKE -> StrikeScene(notice, strings, progress, direction, visual, maxWidth)
            DowBotActionMotion.SCAN -> ScanScene(notice, strings, progress, visual, maxWidth)
            DowBotActionMotion.BUILD -> BuildScene(notice, strings, progress, visual)
            DowBotActionMotion.SWEEP -> SweepScene(notice, strings, progress, visual)
            DowBotActionMotion.POP -> PopScene(notice, strings, progress, visual)
            DowBotActionMotion.TRANSFER -> TransferScene(notice, strings, progress, direction, visual, maxWidth)
            DowBotActionMotion.PULSE -> PulseScene(notice, strings, progress, visual)
            DowBotActionMotion.SPARKLE -> SparkleScene(notice, strings, progress, visual)
        }
    }
}

@Composable
private fun SlideScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    direction: Float,
    visual: DowBotActionVisual,
    maxWidth: Dp,
) {
    val travel = with(LocalDensity.current) { (maxWidth - 46.dp).toPx().coerceAtLeast(1f) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * 0.40f
            drawLine(
                color = visual.accent.copy(alpha = 0.28f),
                start = Offset(18.dp.toPx(), y),
                end = Offset(size.width - 18.dp.toPx(), y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)),
            )
            val arrowX = if (direction > 0) size.width - 18.dp.toPx() else 18.dp.toPx()
            drawLine(visual.accent.copy(alpha = 0.5f), Offset(arrowX - 5.dp.toPx(), y - 4.dp.toPx()), Offset(arrowX, y), 2.dp.toPx())
            drawLine(visual.accent.copy(alpha = 0.5f), Offset(arrowX - 5.dp.toPx(), y + 4.dp.toPx()), Offset(arrowX, y), 2.dp.toPx())
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .graphicsLayer { translationX = travel * progress * direction },
        ) {
            ActorBadge(notice)
        }
        if (visual.targetIcon != null) {
            Icon(
                imageVector = visual.targetIcon,
                contentDescription = strings.t("Destination", "مقصد"),
                tint = visual.targetAccent ?: visual.accent,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp)
                    .size(24.dp),
            )
        }
        LocationCaption(notice, strings, visual.accent)
    }
}

@Composable
private fun StrikeScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    direction: Float,
    visual: DowBotActionVisual,
    maxWidth: Dp,
) {
    val lungePx = with(LocalDensity.current) { (maxWidth * 0.34f).toPx() }
    val engage = (progress / 0.45f).coerceIn(0f, 1f)
    val settle = ((progress - 0.62f) / 0.38f).coerceIn(0f, 1f)
    val impact = ((progress - 0.38f) / 0.30f).coerceIn(0f, 1f)
    val shakePx = with(LocalDensity.current) { 6.dp.toPx() }
    val shake = if (impact > 0f) sin(impact * 8f * PI.toFloat()) * (1f - impact) * shakePx else 0f
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val start = Offset(size.width * 0.26f, size.height * 0.55f)
            val end = Offset(size.width * 0.76f, size.height * 0.44f)
            drawLine(
                color = visual.accent.copy(alpha = 0.18f),
                start = start,
                end = end,
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            )
            if (impact > 0f && impact < 1f) {
                val tip = Offset(
                    start.x + (end.x - start.x) * impact,
                    start.y + (end.y - start.y) * impact,
                )
                drawLine(
                    color = visual.accent.copy(alpha = 1f - impact * 0.5f),
                    start = tip - Offset(7.dp.toPx(), 7.dp.toPx()),
                    end = tip + Offset(7.dp.toPx(), 7.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                )
                drawLine(
                    color = visual.accent.copy(alpha = 1f - impact * 0.5f),
                    start = tip + Offset(-7.dp.toPx(), 7.dp.toPx()),
                    end = tip + Offset(7.dp.toPx(), -7.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                )
                drawCircle(
                    color = visual.accent.copy(alpha = (1f - impact) * 0.7f),
                    radius = 5.dp.toPx() + 15.dp.toPx() * impact,
                    center = end,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .graphicsLayer {
                    translationX = lungePx * (engage - settle) * direction
                    rotationZ = -10f * (engage - settle) * direction
                    scaleX = 1f + 0.1f * engage
                    scaleY = 1f + 0.1f * engage
                },
        ) {
            ActorBadge(notice)
        }
        Icon(
            imageVector = visual.targetIcon ?: Icons.Default.Dangerous,
            contentDescription = strings.t("Attack target", "هدف حمله"),
            tint = visual.targetAccent ?: visual.accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(30.dp)
                .graphicsLayer { translationX = shake },
        )
        Text(
            text = strings.t("Hit", "ضربه"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = visual.accent,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun ScanScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
    maxWidth: Dp,
) {
    val cardWidth = (maxWidth * 0.62f).coerceAtMost(170.dp)
    val scanPx = with(LocalDensity.current) { (cardWidth - 24.dp).toPx().coerceAtLeast(1f) }
    val reveal = ((progress - 0.62f) / 0.38f).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize()) {
        Surface(
            shape = RoundedCornerShape(7.dp),
            color = DeadOfWinterPalette.WeatheredCardDark,
            border = BorderStroke(1.dp, visual.accent.copy(alpha = 0.5f)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .width(cardWidth)
                .height(34.dp),
        ) {
            Box {
                Text(
                    text = notice.toLocationId
                        ?.takeIf { it != DowBoard.COLONY_ID }
                        ?.let { DowBoard.nameFor(it, strings.isPersian) }
                        ?: strings.t("Search deck", "دسته جست‌وجو"),
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterStart).padding(horizontal = 8.dp),
                )
                Canvas(Modifier.fillMaxSize()) {
                    val bandX = size.width * progress
                    drawRect(
                        color = visual.accent.copy(alpha = 0.22f),
                        topLeft = Offset(bandX - 10.dp.toPx(), 0f),
                        size = Size(20.dp.toPx(), size.height),
                    )
                }
            }
        }
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = strings.t("Searching", "در حال جست‌وجو"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp)
                .size(22.dp)
                .graphicsLayer { translationX = scanPx * progress },
        )
        Icon(
            imageVector = visual.targetIcon ?: Icons.Default.Inventory2,
            contentDescription = strings.t("Found item", "کالای یافت‌شده"),
            tint = visual.targetAccent ?: ImperialJade,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 14.dp)
                .size(26.dp)
                .graphicsLayer {
                    alpha = reveal
                    scaleX = 0.5f + 0.5f * reveal
                    scaleY = 0.5f + 0.5f * reveal
                    rotationZ = -20f * (1f - reveal)
                },
        )
    }
}

@Composable
private fun BuildScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val plankWidth = size.width * 0.44f
            val plankHeight = 6.dp.toPx()
            val left = (size.width - plankWidth) / 2f
            val baseY = size.height * 0.82f
            repeat(3) { index ->
                val step = ((progress - index * 0.16f) / 0.52f).coerceIn(0f, 1f)
                val y = baseY - plankHeight * (index * 1.6f) + (1f - step) * 14.dp.toPx()
                drawRoundRect(
                    color = DeadOfWinterPalette.BarricadeTimber,
                    topLeft = Offset(left + index * 4.dp.toPx(), y),
                    size = Size(plankWidth - index * 8.dp.toPx(), plankHeight),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
        }
        Icon(
            imageVector = visual.icon,
            contentDescription = strings.t("Building", "در حال ساخت"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(26.dp)
                .graphicsLayer {
                    rotationZ = sin(progress * 6f * PI.toFloat()) * 12f
                    translationY = -6.dp.toPx() * (1f - progress)
                },
        )
        Text(
            text = notice.barricadesDelta.takeIf { it != 0 }
                ?.let { strings.t("Barricades", "سنگرها") + " " + strings.signed(it) }
                ?: strings.t("Built", "ساخته شد"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = visual.accent,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SweepScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(6) { index ->
                val angle = index * (PI / 3.0)
                val p = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
                val distance = 10.dp.toPx() + p * 24.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = ImperialJade.copy(alpha = (1f - p) * 0.7f),
                    radius = 2.dp.toPx(),
                    center = Offset(
                        center.x + (distance * kotlin.math.cos(angle)).toFloat(),
                        center.y + (distance * kotlin.math.sin(angle)).toFloat(),
                    ),
                )
            }
        }
        Icon(
            imageVector = visual.icon,
            contentDescription = strings.t("Cleaning waste", "پاک‌سازی زباله"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.Center)
                .size(28.dp)
                .graphicsLayer {
                    rotationZ = sin(progress * 8f * PI.toFloat()) * 9f * (1f - progress)
                    scaleX = 1f - 0.35f * progress
                    scaleY = 1f - 0.35f * progress
                },
        )
        Text(
            text = notice.wasteDelta.takeIf { it != 0 }
                ?.let { strings.t("Waste", "زباله") + " " + strings.signed(it) }
                ?: strings.t("Clean", "پاک"),
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = ImperialJade,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PopScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    val pop = when {
        progress < 0.5f -> 0.45f + (1.15f - 0.45f) * (progress / 0.5f)
        else -> 1.15f - 0.15f * ((progress - 0.5f) / 0.5f)
    }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = visual.accent.copy(alpha = (1f - progress) * 0.35f),
                radius = 12.dp.toPx() + 22.dp.toPx() * progress,
                center = Offset(size.width / 2f, size.height / 2f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
            )
        }
        Icon(
            imageVector = visual.icon,
            contentDescription = strings.t("Action", "اقدام"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.Center)
                .size(28.dp)
                .graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                    translationY = -5.dp.toPx() * progress
                },
        )
        if (visual.targetIcon != null) {
            Icon(
                imageVector = visual.targetIcon,
                contentDescription = null,
                tint = visual.targetAccent ?: visual.accent,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(22.dp)
                    .graphicsLayer { alpha = progress },
            )
        }
    }
}

@Composable
private fun TransferScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    direction: Float,
    visual: DowBotActionVisual,
    maxWidth: Dp,
) {
    val travel = with(LocalDensity.current) { (maxWidth - 72.dp).toPx().coerceAtLeast(1f) }
    val arrival = ((progress - 0.65f) / 0.35f).coerceIn(0f, 1f)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val y = size.height * 0.45f
            drawLine(
                color = visual.accent.copy(alpha = 0.22f),
                start = Offset(size.width * 0.22f, y),
                end = Offset(size.width * 0.78f, y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f)),
            )
        }
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .padding(start = 10.dp)
                .graphicsLayer { translationY = -arrival * 2.dp.toPx() },
        ) {
            ActorBadge(notice)
        }
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            border = BorderStroke(1.dp, visual.accent),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 34.dp)
                .size(width = 18.dp, height = 24.dp)
                .graphicsLayer {
                    translationX = travel * progress * direction
                    rotationZ = sin(progress * PI.toFloat()) * 12f * direction
                    alpha = if (progress > 0.92f) (1f - progress) / 0.08f else 1f
                },
        ) {
            Icon(
                imageVector = visual.icon,
                contentDescription = strings.t("Card", "کارت"),
                tint = visual.accent,
                modifier = Modifier.padding(3.dp),
            )
        }
        Icon(
            imageVector = visual.targetIcon ?: Icons.Default.Person,
            contentDescription = strings.t("Receiver", "گیرنده"),
            tint = visual.targetAccent ?: visual.accent,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp)
                .size(28.dp)
                .graphicsLayer {
                    scaleX = 1f + 0.25f * arrival
                    scaleY = 1f + 0.25f * arrival
                },
        )
        Text(
            text = if (notice.actionType == DowActionTypes.VOTE_TO_EXILE || notice.actionType == DowActionTypes.CAST_EXILE_VOTE) {
                strings.t("Vote cast", "رأی ثبت شد")
            } else {
                strings.t("Card passed", "کارت منتقل شد")
            },
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = visual.accent,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun PulseScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(2) { index ->
                val shifted = (progress + index * 0.35f).coerceAtMost(1f)
                drawCircle(
                    color = visual.accent.copy(alpha = (1f - shifted) * 0.28f),
                    radius = 10.dp.toPx() + shifted * 26.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx()),
                )
            }
        }
        Icon(
            imageVector = visual.icon,
            contentDescription = strings.t("Action", "اقدام"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.Center)
                .size(28.dp)
                .graphicsLayer {
                    val pulse = 1f + 0.08f * sin(progress * 3f * PI.toFloat())
                    scaleX = pulse
                    scaleY = pulse
                    rotationZ = if (notice.actionType == DowActionTypes.RESOLVE_CROSSROADS ||
                        notice.actionType == DowActionTypes.HEARTBEAT
                    ) 18f * progress else 0f
                },
        )
    }
}

@Composable
private fun SparkleScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    Box(Modifier.fillMaxSize()) {
        Icon(
            imageVector = visual.icon,
            contentDescription = strings.t("Action", "اقدام"),
            tint = visual.accent,
            modifier = Modifier
                .align(Alignment.Center)
                .size(26.dp)
                .graphicsLayer {
                    scaleX = 0.4f + 0.6f * progress
                    scaleY = scaleX
                    alpha = progress
                },
        )
        Canvas(Modifier.fillMaxSize()) {
            repeat(4) { index ->
                val angle = index * (PI / 2.0) + progress * 2.0
                val distance = 18.dp.toPx() + progress * 15.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = visual.accent.copy(alpha = (1f - progress) * 0.8f),
                    radius = 2.dp.toPx(),
                    center = Offset(
                        center.x + (distance * kotlin.math.cos(angle)).toFloat(),
                        center.y + (distance * kotlin.math.sin(angle)).toFloat(),
                    ),
                )
            }
        }
    }
}

@Composable
private fun ActorBadge(notice: DowBotActionNotice, size: Dp = 28.dp) {
    if (notice.survivorCardId != null) {
        DowSurvivorPortraitMedallion(
            cardId = notice.survivorCardId,
            displayName = notice.playerName,
            playerColorIndex = notice.playerColorIndex,
            size = size,
            selected = true,
        )
    } else {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
            modifier = Modifier.size(size),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.62f),
                )
            }
        }
    }
}

@Composable
private fun BoxScope.LocationCaption(notice: DowBotActionNotice, strings: DowStrings, accent: Color) {
    val location = notice.toLocationId
        ?.takeIf { it != DowBoard.COLONY_ID }
        ?.let { DowBoard.nameFor(it, strings.isPersian) }
        ?: return
    Text(
        text = location,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.align(Alignment.BottomCenter),
    )
}

private data class DeltaChip(
    val labelEn: String,
    val labelFa: String,
    val delta: Int,
    val accent: Color,
    val tag: String? = null,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeltaChips(notice: DowBotActionNotice, strings: DowStrings) {
    val chips = buildList {
        if (notice.zombiesDelta != 0) add(
            DeltaChip("Zombies", "زامبی‌ها", notice.zombiesDelta, DeadOfWinterPalette.BiohazardCrimson, "dow_bot_zombie_delta"),
        )
        if (notice.woundsDelta != 0) add(
            DeltaChip("Wounds", "زخم‌ها", notice.woundsDelta, DeadOfWinterPalette.MoraleHeart),
        )
        if (notice.moraleDelta != 0) add(
            DeltaChip("Morale", "روحیه", notice.moraleDelta, DeadOfWinterPalette.CrossroadsHeaderAmber),
        )
        if (notice.barricadesDelta != 0) add(
            DeltaChip("Barricades", "سنگرها", notice.barricadesDelta, DeadOfWinterPalette.BarricadeTimber),
        )
        if (notice.wasteDelta != 0) add(
            DeltaChip("Waste", "زباله", notice.wasteDelta, DeadOfWinterPalette.WasteMoss),
        )
        if (notice.foodDelta != 0) add(
            DeltaChip("Food", "غذا", notice.foodDelta, DeadOfWinterPalette.SymbolFood),
        )
    }
    if (chips.isEmpty()) return
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(5.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(3.dp),
    ) {
        chips.forEach { chip ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = chip.accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, chip.accent.copy(alpha = 0.45f)),
                modifier = if (chip.tag != null) Modifier.testTag(chip.tag) else Modifier,
            ) {
                Text(
                    text = strings.t(chip.labelEn, chip.labelFa) + " " + strings.signed(chip.delta),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = chip.accent,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
            }
        }
    }
}
