package com.example.games.deadofwinter.ui.components

import android.animation.ValueAnimator
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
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

internal data class DowBotActionVisual(
    val icon: ImageVector,
    val accent: Color,
    val targetIcon: ImageVector? = null,
    val targetAccent: Color? = null,
)

internal fun visualFor(notice: DowBotActionNotice): DowBotActionVisual = when (notice.actionType) {
    DowActionTypes.MOVE -> DowBotActionVisual(Icons.AutoMirrored.Filled.DirectionsWalk, DeadOfWinterPalette.GlacierIce)
    DowActionTypes.ATTRACT -> DowBotActionVisual(Icons.Default.Campaign, DeadOfWinterPalette.BarricadeTimber, Icons.Default.Groups, ImperialJade)
    DowActionTypes.ATTACK_ZOMBIE -> DowBotActionVisual(Icons.Default.GpsFixed, DeadOfWinterPalette.BiohazardCrimson, Icons.Default.Biotech, DeadOfWinterPalette.WasteMoss)
    DowActionTypes.ATTACK_SURVIVOR -> DowBotActionVisual(Icons.Default.GpsFixed, DeadOfWinterPalette.BiohazardCrimson, Icons.Default.Person, DeadOfWinterPalette.MoraleHeart)
    DowActionTypes.ATTACK_BANDIT -> DowBotActionVisual(Icons.Default.GpsFixed, DeadOfWinterPalette.BiohazardCrimson, Icons.Default.Dangerous, DeadOfWinterPalette.BarricadeTimber)
    DowActionTypes.CHOOSE_BITE_SPREAD -> DowBotActionVisual(Icons.Default.Pets, DeadOfWinterPalette.BiohazardCrimson, Icons.Default.Person, DeadOfWinterPalette.MoraleHeart)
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
        verticalArrangement = Arrangement.spacedBy(4.dp),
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
internal fun ActorBadge(notice: DowBotActionNotice, size: Dp = 28.dp) {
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
internal fun BoxScope.LocationCaption(notice: DowBotActionNotice, strings: DowStrings, accent: Color) {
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
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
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

@Composable
internal fun PulseScene(
    notice: DowBotActionNotice,
    strings: DowStrings,
    progress: Float,
    visual: DowBotActionVisual,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(2) { index ->
                val shifted = (progress + index * 0.35f).coerceAtMost(1f)
                drawCircle(
                    color = visual.accent.copy(alpha = (1f - shifted) * 0.28f),
                    radius = 10.dp.toPx() + shifted * 26.dp.toPx(),
                    center = Offset(size.width / 2f, size.height / 2f),
                    style = Stroke(2.dp.toPx()),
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
                    scaleX = if (isRtl && visual.icon == Icons.Default.SkipNext) -pulse else pulse
                    scaleY = pulse
                    rotationZ = if (notice.actionType == DowActionTypes.RESOLVE_CROSSROADS ||
                        notice.actionType == DowActionTypes.HEARTBEAT
                    ) 18f * progress else 0f
                },
        )
    }
}

@Composable
internal fun SparkleScene(
    @Suppress("UNUSED_PARAMETER") notice: DowBotActionNotice,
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
                        center.x + (distance * cos(angle)).toFloat(),
                        center.y + (distance * sin(angle)).toFloat(),
                    ),
                )
            }
        }
    }
}
