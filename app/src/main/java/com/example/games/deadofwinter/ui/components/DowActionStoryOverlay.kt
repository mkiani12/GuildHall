package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.ui.AsyncDrawableImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.debug.DowDebugCategory
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.model.DowActionStory
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowStoryPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.ui.DowStrings
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** Every direct-result action story card stays up for this long. */
const val DOW_ACTION_STORY_DURATION_MS = 7_000L

/** Actions that roll exposure: 4 s spoiler-free pre-roll card, then d12, then 4 s result card. */
const val DOW_ACTION_STORY_ROLL_DURATION_MS = 4_000L

private const val STORY_ENTER_MS = 280f
private const val STORY_EXIT_MS = 260f

private fun storyEaseOutCubic(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    val inv = 1f - x
    return 1f - inv * inv * inv
}

private fun storyEaseOutBack(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val p = x - 1f
    return 1f + c3 * p * p * p + c1 * p * p
}

private fun storySmooth(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * (3f - 2f * x)
}

private enum class StoryTargetVisual {
    NONE,
    SURVIVOR,
    ZOMBIES,
    BARRICADE,
    BANDIT,
    ITEM_CARD,
    FOOD,
    FUEL,
    CARDS,
    WASTE,
    LOCATION,
    ABILITY,
    VOTE,
    PANIC,
    CROSSROADS,
    REST,
}

private fun storyVisual(story: DowActionStory): Pair<ImageVector, Color> = when (story.actionType) {
    DowActionTypes.MOVE, DowActionTypes.ATTRACT -> Icons.AutoMirrored.Filled.DirectionsWalk to DeadOfWinterPalette.GlacierIce
    DowActionTypes.ATTACK_ZOMBIE -> Icons.Default.Gavel to DeadOfWinterPalette.BiohazardCrimson
    DowActionTypes.ATTACK_SURVIVOR -> Icons.Default.Person to DeadOfWinterPalette.BiohazardCrimson
    DowActionTypes.ATTACK_BANDIT -> Icons.Default.Dangerous to DeadOfWinterPalette.BiohazardCrimson
    DowActionTypes.CHOOSE_BITE_SPREAD -> Icons.Default.Dangerous to DeadOfWinterPalette.BiohazardCrimson
    DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH, DowActionTypes.REPEAT_SEARCH -> Icons.Default.Search to DeadOfWinterPalette.FrostbiteCyan
    DowActionTypes.DRAW_SCAVENGER_GEAR, DowActionTypes.RESOLVE_SCAVENGER_GEAR -> Icons.Default.Backpack to DeadOfWinterPalette.SymbolTool
    DowActionTypes.BARRICADE -> Icons.Default.Shield to DeadOfWinterPalette.BarricadeTimber
    DowActionTypes.BUILD_IMPROVEMENT -> Icons.Default.Build to DeadOfWinterPalette.GlacierIce
    DowActionTypes.CLEAN_WASTE -> Icons.Default.CleaningServices to DeadOfWinterPalette.WasteMoss
    DowActionTypes.PLAY_ITEM -> Icons.Default.Style to DeadOfWinterPalette.SymbolTool
    DowActionTypes.SPEND_FOOD -> Icons.Default.Restaurant to DeadOfWinterPalette.SymbolFood
    DowActionTypes.USE_ABILITY, DowActionTypes.CONTAIN_RAXXON, DowActionTypes.RAID_RAXXON ->
        Icons.Default.AutoAwesome to DeadOfWinterPalette.FrostbiteCyan
    DowActionTypes.TOGGLE_REST -> Icons.Default.Star to DeadOfWinterPalette.GlacierIce
    DowActionTypes.HAND_OFF, DowActionTypes.REQUEST_CARD, DowActionTypes.RESPOND_CARD_REQUEST ->
        Icons.Default.Style to DeadOfWinterPalette.SymbolTool
    DowActionTypes.VOTE_TO_EXILE, DowActionTypes.CAST_EXILE_VOTE -> Icons.Default.Gavel to DeadOfWinterPalette.BarricadeTimber
    DowActionTypes.ADD_TO_CRISIS -> Icons.Default.Campaign to DeadOfWinterPalette.CrossroadsHeaderAmber
    DowActionTypes.RESOLVE_CROSSROADS -> Icons.Default.Explore to DeadOfWinterPalette.CrossroadsHeaderAmber
    DowActionTypes.DRAW_PANIC_CARD, DowActionTypes.RESOLVE_PANIC -> Icons.Default.NotificationsActive to DeadOfWinterPalette.BiohazardCrimson
    DowActionTypes.END_TURN -> Icons.Default.Person to DeadOfWinterPalette.GlacierIce
    else -> Icons.Default.Star to DeadOfWinterPalette.CrossroadsHeaderAmber
}

private fun storyTargetVisual(story: DowActionStory): StoryTargetVisual = when (story.actionType) {
    DowActionTypes.ATTACK_SURVIVOR -> if (story.targetSurvivorCardId != null) StoryTargetVisual.SURVIVOR else StoryTargetVisual.NONE
    DowActionTypes.CHOOSE_BITE_SPREAD -> if (story.targetSurvivorCardId != null) StoryTargetVisual.SURVIVOR else StoryTargetVisual.ZOMBIES
    DowActionTypes.ATTACK_ZOMBIE -> StoryTargetVisual.ZOMBIES
    DowActionTypes.ATTACK_BANDIT -> StoryTargetVisual.BANDIT
    DowActionTypes.BARRICADE, DowActionTypes.BUILD_IMPROVEMENT -> StoryTargetVisual.BARRICADE
    DowActionTypes.MOVE, DowActionTypes.ATTRACT -> StoryTargetVisual.LOCATION
    DowActionTypes.SEARCH, DowActionTypes.RESOLVE_SEARCH, DowActionTypes.REPEAT_SEARCH,
    DowActionTypes.DRAW_SCAVENGER_GEAR, DowActionTypes.RESOLVE_SCAVENGER_GEAR ->
        if (story.foundItemId != null) StoryTargetVisual.ITEM_CARD else StoryTargetVisual.LOCATION
    DowActionTypes.CLEAN_WASTE -> StoryTargetVisual.WASTE
    DowActionTypes.SPEND_FOOD -> StoryTargetVisual.FOOD
    DowActionTypes.PLAY_ITEM -> {
        val item = story.itemId?.let { DowContent.itemById(it) }
        if (item?.playEffect == DowPlayEffect.FUEL_MOVE) StoryTargetVisual.FUEL else StoryTargetVisual.ITEM_CARD
    }
    DowActionTypes.HAND_OFF, DowActionTypes.REQUEST_CARD, DowActionTypes.RESPOND_CARD_REQUEST -> {
        val item = story.itemId?.let { DowContent.itemById(it) }
        if (item?.playEffect == DowPlayEffect.FUEL_MOVE) StoryTargetVisual.FUEL else StoryTargetVisual.ITEM_CARD
    }
    DowActionTypes.ADD_TO_CRISIS -> StoryTargetVisual.CARDS
    DowActionTypes.USE_ABILITY, DowActionTypes.CONTAIN_RAXXON, DowActionTypes.RAID_RAXXON -> StoryTargetVisual.ABILITY
    DowActionTypes.VOTE_TO_EXILE, DowActionTypes.CAST_EXILE_VOTE -> StoryTargetVisual.VOTE
    DowActionTypes.DRAW_PANIC_CARD, DowActionTypes.RESOLVE_PANIC -> StoryTargetVisual.PANIC
    DowActionTypes.RESOLVE_CROSSROADS -> StoryTargetVisual.CROSSROADS
    DowActionTypes.TOGGLE_REST -> StoryTargetVisual.REST
    DowActionTypes.END_TURN -> StoryTargetVisual.NONE
    else -> when {
        story.targetSurvivorCardId != null -> StoryTargetVisual.SURVIVOR
        story.zombiesDelta != 0 -> StoryTargetVisual.ZOMBIES
        else -> StoryTargetVisual.LOCATION
    }
}

/**
 * Full-story 7-second action popup for EVERY accepted action (local human, bots, remote players).
 *
 * Non-blocking: the card sits at the top-center of the tabletop, auto-dismisses after exactly
 * 7 seconds, and can be tapped to skip early. Each action type gets its own animated stage with
 * the actor's survivor character token, action-appropriate target tokens (zombies, victim,
 * barricade, item, card stack, location, etc.), outcome text, dice/exposure result and deltas.
 */
@Composable
fun DowActionStoryOverlay(
    story: DowActionStory?,
    strings: DowStrings,
    animationsEnabled: Boolean,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current = story ?: return
    val storyId = current.id
    val storyPhase = current.phase
    val isPreRoll = storyPhase == DowStoryPhase.PRE_ROLL
    val storyDurationMs = if (current.exposureRolls.isNotEmpty()) {
        DOW_ACTION_STORY_ROLL_DURATION_MS
    } else {
        DOW_ACTION_STORY_DURATION_MS
    }
    val timeline = remember(storyId, storyPhase) { Animatable(0f) }
    val latestOnFinished by rememberUpdatedState(onFinished)
    val latestAnimationsEnabled by rememberUpdatedState(animationsEnabled)
    val accent = remember(current.actionType) { storyVisual(current).second }
    val layoutDirection = LocalLayoutDirection.current
    val cutoutStart = WindowInsets.displayCutout.asPaddingValues().calculateStartPadding(layoutDirection)
    // Keep the card clear of the landscape selfie-camera cutout on phones.
    val storyStartPadding = maxOf(8.dp, cutoutStart + 12.dp)
    val displayHeadline = if (isPreRoll) {
        storyLocalized(
            current.introHeadlineEn.ifBlank { current.headlineEn },
            current.introHeadlineFa.ifBlank { current.headlineFa },
            strings.isPersian,
        )
    } else {
        storyLocalized(current.headlineEn, current.headlineFa, strings.isPersian)
    }

    LaunchedEffect(storyId, storyPhase) {
        DowDebug.log(
            DowDebugCategory.STORY,
            "Story shown #$storyId ${current.actionType} phase=$storyPhase",
            "headline=${current.headlineEn} actor=${current.actorName} survivor=${current.survivorCardId} target=${current.targetSurvivorCardId} deltas=z${current.zombiesDelta} w${current.woundsDelta} m${current.moraleDelta} f${current.foodDelta}",
        )
        if (!latestAnimationsEnabled) {
            timeline.snapTo(1f)
            delay(storyDurationMs)
            latestOnFinished(storyId)
            return@LaunchedEffect
        }
        timeline.snapTo(0f)
        timeline.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = storyDurationMs.toInt(),
                easing = LinearEasing,
            ),
        )
        latestOnFinished(storyId)
    }

    val animated = animationsEnabled
    val rawTime = if (animated) timeline.value * storyDurationMs else storyDurationMs - 1f
    val enterT = if (animated) (rawTime / STORY_ENTER_MS).coerceIn(0f, 1f) else 1f
    val exitT = if (animated) {
        ((rawTime - (storyDurationMs - STORY_EXIT_MS)) / STORY_EXIT_MS).coerceIn(0f, 1f)
    } else {
        0f
    }
    val storyAlpha = storyEaseOutCubic(enterT) * (1f - storyEaseOutCubic(exitT))
    val remainingSec = if (animated) {
        ceil(((1f - timeline.value) * (storyDurationMs / 1000f))).toInt().coerceAtLeast(0)
    } else {
        (storyDurationMs / 1000L).toInt()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("dow_action_story_overlay"),
        contentAlignment = Alignment.TopStart,
    ) {
        Surface(
            onClick = { latestOnFinished(storyId) },
            modifier = Modifier
                .padding(top = 46.dp, start = storyStartPadding)
                .width(260.dp)
                .graphicsLayer {
                    this.alpha = storyAlpha
                    translationY = (1f - storyEaseOutCubic(enterT)) * -18f
                    scaleX = 0.94f + 0.06f * storyEaseOutBack(enterT)
                    scaleY = scaleX
                }
                .shadow(14.dp, RoundedCornerShape(18.dp))
                .testTag("dow_action_story_card"),
            shape = RoundedCornerShape(18.dp),
            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.975f),
            border = BorderStroke(
                width = 1.6.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = 0.92f),
                        BurnishedGoldBright.copy(alpha = 0.86f),
                        accent.copy(alpha = 0.78f),
                    ),
                ),
            ),
            shadowElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 11.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Header: actor character token + story label + countdown + skip.
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StoryActorToken(story = current, strings = strings, size = 42.dp, tag = "dow_action_story_header_token")
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = storyLocalized(
                                    story.survivorNameEn ?: story.actorName,
                                    story.survivorNameFa ?: story.actorName,
                                    strings.isPersian,
                                ),
                                fontSize = 14.sp,
                                lineHeight = 16.sp,
                                fontWeight = FontWeight.Black,
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = accent.copy(alpha = 0.20f),
                                border = BorderStroke(0.8.dp, accent.copy(alpha = 0.65f)),
                            ) {
                                Text(
                                    text = buildString {
                                        append(current.actorName)
                                        if (current.actorIsLocal) append(strings.t(" · YOU", " · شما"))
                                        else if (current.actorIsBot) append(strings.t(" · BOT", " · بات"))
                                    },
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Black,
                                    color = accent,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .testTag("dow_action_story_player")
                                        .padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val (icon, _) = storyVisual(current)
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = strings.t(current.labelEn, current.labelFa).uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.0.sp,
                                color = BurnishedGoldBright,
                                maxLines = 1,
                            )
                            val locationId = current.toLocationId
                            if (!locationId.isNullOrBlank() && current.actionType != DowActionTypes.END_TURN) {
                                Text(
                                    text = "· ${DowBoard.nameFor(locationId, strings.isPersian)}",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DeadOfWinterPalette.GlacierIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Text(
                        text = "${strings.digit(remainingSec)}s",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = BurnishedGoldBright,
                        modifier = Modifier.testTag("dow_action_story_countdown"),
                    )
                    IconButton(
                        onClick = { latestOnFinished(storyId) },
                        modifier = Modifier.testTag("dow_action_story_skip"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.t("Skip story", "رد کردن داستان"),
                            tint = DeadOfWinterPalette.GlacierIce,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                // Animated action stage with actor + target character tokens.
                ActionStoryStage(
                    story = current,
                    strings = strings,
                    rawTime = rawTime,
                    accent = accent,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(68.dp)
                        .testTag("dow_action_story_scene"),
                )

                // Outcome headline + detail (pre-roll phase shows only the in-progress action).
                val textReveal = storySmooth(((rawTime - 620f) / 420f).coerceIn(0f, 1f))
                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = textReveal
                        translationY = (1f - textReveal) * 6f
                    },
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    Text(
                        text = displayHeadline,
                        fontSize = 13.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("dow_action_story_headline"),
                    )
                    val rawDetail = if (isPreRoll) {
                        storyLocalized(current.introDetailEn, current.introDetailFa, strings.isPersian)
                    } else {
                        storyLocalized(current.detailEn, current.detailFa, strings.isPersian)
                    }
                    val rollSummary = storyLocalized(current.rollSummaryEn, current.rollSummaryFa, strings.isPersian)
                    val detail = if (!isPreRoll && rollSummary.isNotBlank()) {
                        rawDetail.replace(Regex("\\s*·\\s*(Exposure|تاس خطر):[^·]*"), "").trim()
                    } else {
                        rawDetail
                    }
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            fontSize = 10.sp,
                            lineHeight = 12.sp,
                            color = DeadOfWinterPalette.GlacierIce,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!isPreRoll) {
                        val biteAlert = storyLocalized(current.biteAlertEn, current.biteAlertFa, strings.isPersian)
                        if (biteAlert.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.20f),
                                border = BorderStroke(1.1.dp, DeadOfWinterPalette.BiohazardCrimson),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .testTag("dow_action_story_bite_alert"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Dangerous,
                                        contentDescription = null,
                                        tint = DeadOfWinterPalette.BiohazardCrimson,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = biteAlert,
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                // Result chips appear only in the post-roll result phase (never spoil the die).
                if (!isPreRoll) {
                    StoryResultChips(story = current, strings = strings, accent = accent, rawTime = rawTime)
                }

                // Story progress bar.
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(DeadOfWinterPalette.FrostTableSlate)
                        .testTag("dow_action_story_progress"),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(if (animated) (1f - timeline.value).coerceIn(0f, 1f) else 1f)
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(accent, BurnishedGoldBright),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

private fun storyLocalized(en: String, fa: String, persian: Boolean): String =
    if (persian) fa.ifBlank { en } else en.ifBlank { fa }

@Composable
private fun StoryActorToken(
    story: DowActionStory,
    strings: DowStrings,
    size: androidx.compose.ui.unit.Dp,
    tag: String = "dow_action_story_actor_token",
) {
    val cardId = story.survivorCardId
    if (cardId != null) {
        Box(
            modifier = Modifier
                .size(size)
                .testTag(tag),
        ) {
            DowSurvivorPortraitMedallion(
                cardId = cardId,
                displayName = storyLocalized(
                    story.survivorNameEn ?: story.actorName,
                    story.survivorNameFa ?: story.actorName,
                    strings.isPersian,
                ),
                playerColorIndex = story.actorColorIndex,
                size = size,
                selected = true,
            )
        }
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(DeadOfWinterPalette.standeeColor(story.actorColorIndex))
                .border(1.6.dp, BurnishedGoldBright, CircleShape)
                .testTag(tag),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Person,
                contentDescription = story.actorName,
                tint = DeadOfWinterPalette.SnowdriftPaper,
                modifier = Modifier.size(size * 0.55f),
            )
        }
    }
}

@Composable
private fun ActionStoryStage(
    story: DowActionStory,
    strings: DowStrings,
    rawTime: Float,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val actionPhase = ((rawTime - 380f) / 1_450f).coerceIn(0f, 1f)
    val actionEase = storyEaseOutCubic(actionPhase)
    val strike = sin(actionPhase * PI.toFloat()).coerceIn(0f, 1f)
    val ambient = sin(rawTime / 420f)
    val actorEnter = storyEaseOutCubic((rawTime / 360f).coerceIn(0f, 1f))
    val targetVisual = remember(story.actionType, story.targetSurvivorCardId, story.foundItemId, story.itemId) {
        storyTargetVisual(story)
    }
    val targetEnter = storyEaseOutCubic(((rawTime - 240f) / 420f).coerceIn(0f, 1f))
    val targetPop = 0.72f + 0.28f * storyEaseOutBack(((rawTime - 240f) / 360f).coerceIn(0f, 1f))
    val impact = sin(((rawTime - 900f) / 380f).coerceIn(0f, 1f) * PI.toFloat()).coerceIn(0f, 1f)
    val targetShakeX = when (targetVisual) {
        StoryTargetVisual.ZOMBIES, StoryTargetVisual.SURVIVOR, StoryTargetVisual.BANDIT, StoryTargetVisual.BARRICADE ->
            sin(rawTime / 26f) * impact * 4f
        else -> 0f
    }
    val isMove = story.actionType == DowActionTypes.MOVE || story.actionType == DowActionTypes.ATTRACT
    val isAttack = story.actionType == DowActionTypes.ATTACK_ZOMBIE ||
        story.actionType == DowActionTypes.ATTACK_SURVIVOR ||
        story.actionType == DowActionTypes.ATTACK_BANDIT ||
        story.actionType == DowActionTypes.CHOOSE_BITE_SPREAD
    val isSearch = story.actionType == DowActionTypes.SEARCH ||
        story.actionType == DowActionTypes.RESOLVE_SEARCH ||
        story.actionType == DowActionTypes.REPEAT_SEARCH
    val actorLunge = when {
        isAttack -> 20f * strike
        isMove -> 24f * actionEase
        isSearch -> 7f * sin(actionPhase * PI.toFloat() * 2f)
        else -> 12f * strike
    }
    val actorX = -46f * (1f - actorEnter) + actorLunge
    val actorBob = ambient * 1.8f
    val actorScale = 0.86f + 0.14f * storyEaseOutBack((rawTime / 360f).coerceIn(0f, 1f)) + 0.04f * strike
    val targetScale = if (isAttack) targetPop * (1f - 0.10f * impact) else targetPop

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = 0.26f),
                        DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.92f),
                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.96f),
                    ),
                ),
            )
            .border(1.dp, accent.copy(alpha = 0.36f), RoundedCornerShape(12.dp)),
    ) {
        // Animated backdrop rings, motion arc and scan sweep.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val ring = (rawTime % 1400f) / 1400f
            drawCircle(
                color = accent.copy(alpha = 0.16f * (1f - ring)),
                radius = size.height * (0.28f + 0.55f * ring),
                center = Offset(cx, cy),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.6.dp.toPx()),
            )
            // Connection line between actor and target.
            val actorCx = size.width * 0.23f + actorX.dp.toPx()
            val targetCx = size.width * 0.77f
            if (targetVisual != StoryTargetVisual.NONE) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(accent.copy(alpha = 0.1f), accent.copy(alpha = 0.7f), accent.copy(alpha = 0.1f)),
                        startX = actorCx,
                        endX = targetCx,
                    ),
                    start = Offset(actorCx, cy),
                    end = Offset(targetCx, cy),
                    strokeWidth = (2f + 2f * strike).dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = 0.65f),
                    radius = 2.4.dp.toPx(),
                    center = Offset(
                        actorCx + (targetCx - actorCx) * actionEase,
                        cy - sin(actionEase * PI.toFloat()) * 10.dp.toPx(),
                    ),
                )
            }
            if (isSearch) {
                val sweepX = size.width * (0.22f + 0.58f * ((rawTime % 1800f) / 1800f))
                drawLine(
                    color = accent.copy(alpha = 0.38f),
                    start = Offset(sweepX, size.height * 0.14f),
                    end = Offset(sweepX, size.height * 0.86f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }
        }

        // Actor survivor character token.
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (16f + actorX).dp, y = actorBob.dp)
                .graphicsLayer {
                    scaleX = actorScale
                    scaleY = actorScale
                    rotationZ = when {
                        isAttack -> -8f * strike
                        isMove -> 4f * sin(actionPhase * PI.toFloat() * 2f)
                        else -> ambient * 1.5f
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            StoryActorToken(story = story, strings = strings, size = 48.dp)
        }

        // Action-appropriate target tokens based on the action.
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = (-16f + targetShakeX).dp, y = (ambient * 1.4f).dp)
                .graphicsLayer {
                    alpha = targetEnter
                    scaleX = targetScale
                    scaleY = targetScale
                },
            contentAlignment = Alignment.Center,
        ) {
            StoryTargetToken(
                visual = targetVisual,
                story = story,
                strings = strings,
                impact = impact,
            )
        }

        // Small impact/burst sparkle on successful combat.
        if ((isAttack || story.actionType == DowActionTypes.BARRICADE) && impact > 0.05f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width * 0.76f
                val cy = size.height * 0.5f
                repeat(6) { i ->
                    val a = i * (PI / 3.0) + 0.4
                    val r0 = 18.dp.toPx() + 14.dp.toPx() * impact
                    val r1 = r0 + 9.dp.toPx() * impact
                    drawLine(
                        color = BurnishedGoldBright.copy(alpha = 0.75f * (1f - impact)),
                        start = Offset(cx + (cos(a) * r0).toFloat(), cy + (sin(a) * r0 * 0.7).toFloat()),
                        end = Offset(cx + (cos(a) * r1).toFloat(), cy + (sin(a) * r1 * 0.7).toFloat()),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
    }
}

@Composable
private fun StoryTargetToken(
    visual: StoryTargetVisual,
    story: DowActionStory,
    strings: DowStrings,
    impact: Float,
) {
    val tokenSize = 46.dp
    when (visual) {
        StoryTargetVisual.NONE -> {
            val (icon, accent) = storyVisual(story)
            StoryIconToken(icon = icon, tint = accent, label = strings.t(story.labelEn, story.labelFa), size = tokenSize)
        }
        StoryTargetVisual.SURVIVOR -> {
            val cardId = story.targetSurvivorCardId
            if (cardId != null) {
                Box(
                    modifier = Modifier
                        .size(tokenSize)
                        .testTag("dow_action_story_target_token"),
                ) {
                    DowSurvivorPortraitMedallion(
                        cardId = cardId,
                        displayName = cardId,
                        playerColorIndex = story.targetColorIndex,
                        size = tokenSize,
                        selected = true,
                    )
                }
            } else {
                StoryIconToken(Icons.Default.Person, DeadOfWinterPalette.BiohazardCrimson, strings.t("Survivor", "بازمانده"), tokenSize)
            }
        }
        StoryTargetVisual.ZOMBIES -> {
            val count = kotlin.math.max(1, kotlin.math.abs(story.zombiesDelta).coerceAtMost(2))
            Row(
                modifier = Modifier.testTag("dow_action_story_target_token"),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(count) { idx ->
                    DowZombieTokenArt(
                        variant = zombieArtVariantFor(
                            sessionSeed = story.id.toInt(),
                            locationId = story.toLocationId ?: "colony",
                            slotIndex = idx,
                        ),
                        size = if (count == 1) tokenSize else 38.dp,
                    )
                }
            }
        }
        StoryTargetVisual.BARRICADE -> {
            Box(modifier = Modifier.testTag("dow_action_story_target_token")) {
                DowBarricadeTokenArt(size = tokenSize)
            }
        }
        StoryTargetVisual.BANDIT -> StoryIconToken(
            Icons.Default.Dangerous,
            DeadOfWinterPalette.StarvationRust,
            strings.t("Bandits", "راهزنان"),
            tokenSize,
        )
        StoryTargetVisual.ITEM_CARD -> {
            val item = (story.foundItemId ?: story.itemId)?.let { DowContent.itemById(it) }
            Box(
                modifier = Modifier
                    .size(width = 36.dp, height = 50.dp)
                    .shadow(5.dp, RoundedCornerShape(5.dp))
                    .clip(RoundedCornerShape(5.dp))
                    .border(1.4.dp, BurnishedGoldBright, RoundedCornerShape(5.dp))
                    .testTag("dow_action_story_target_token"),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_dow_card_supplies,
                    contentDescription = item?.let { storyLocalized(it.name, it.nameFa, strings.isPersian) }
                        ?: strings.t("Supply card", "کارت تدارکات"),
                    contentScale = ContentScale.Crop,
                    targetWidthDp = 36.dp,
                    targetHeightDp = 50.dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        StoryTargetVisual.FOOD -> StoryDrawableToken(
            resId = R.drawable.img_dow_token_food,
            label = strings.t("Food", "غذا"),
            size = tokenSize,
        )
        StoryTargetVisual.FUEL -> StoryDrawableToken(
            resId = R.drawable.img_dow_token_fuel,
            label = strings.t("Fuel", "سوخت"),
            size = tokenSize,
        )
        StoryTargetVisual.CARDS -> {
            val count = story.cardsAdded.coerceAtLeast(1).coerceAtMost(3)
            Row(
                modifier = Modifier.testTag("dow_action_story_target_token"),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(count) { idx ->
                    Box(
                        modifier = Modifier
                            .offset(y = (if (idx % 2 == 0) (-3).dp else 3.dp))
                            .size(width = 34.dp, height = 46.dp)
                            .graphicsLayer { rotationZ = (idx - 1) * 7f }
                            .shadow(3.dp, RoundedCornerShape(5.dp))
                            .clip(RoundedCornerShape(5.dp))
                            .border(1.2.dp, BurnishedGold, RoundedCornerShape(5.dp)),
                    ) {
                        AsyncDrawableImage(
                            resId = R.drawable.img_dow_cardback,
                            contentDescription = strings.t("Crisis card", "کارت بحران"),
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 34.dp,
                            targetHeightDp = 46.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }
        StoryTargetVisual.WASTE -> StoryIconToken(
            Icons.Default.DeleteOutline,
            DeadOfWinterPalette.WasteMoss,
            strings.t("Waste", "زباله"),
            tokenSize,
        )
        StoryTargetVisual.LOCATION -> {
            val locId = story.toLocationId ?: DowBoard.COLONY_ID
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .shadow(5.dp, CircleShape)
                    .clip(CircleShape)
                    .border(2.dp, BurnishedGoldBright.copy(alpha = 0.85f), CircleShape)
                    .testTag("dow_action_story_target_token"),
            ) {
                AsyncDrawableImage(
                    resId = dowLocationArtworkRes(locId),
                    contentDescription = DowBoard.nameFor(locId, strings.isPersian),
                    contentScale = ContentScale.Crop,
                    targetWidthDp = 52.dp,
                    targetHeightDp = 52.dp,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        StoryTargetVisual.ABILITY -> StoryIconToken(
            Icons.Default.AutoAwesome,
            DeadOfWinterPalette.FrostbiteCyan,
            strings.t("Ability", "توانایی"),
            tokenSize,
        )
        StoryTargetVisual.VOTE -> StoryIconToken(
            Icons.Default.Gavel,
            DeadOfWinterPalette.BarricadeTimber,
            strings.t("Exile vote", "رأی تبعید"),
            tokenSize,
        )
        StoryTargetVisual.PANIC -> StoryIconToken(
            Icons.Default.NotificationsActive,
            DeadOfWinterPalette.BiohazardCrimson,
            strings.t("Panic", "وحشت"),
            tokenSize,
        )
        StoryTargetVisual.CROSSROADS -> StoryIconToken(
            Icons.Default.Explore,
            DeadOfWinterPalette.CrossroadsHeaderAmber,
            strings.t("Crossroads", "چهارراه"),
            tokenSize,
        )
        StoryTargetVisual.REST -> StoryIconToken(
            Icons.Default.Star,
            DeadOfWinterPalette.GlacierIce,
            strings.t("Rest", "استراحت"),
            tokenSize,
        )
    }
}

@Composable
private fun StoryIconToken(
    icon: ImageVector,
    tint: Color,
    label: String,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .background(DeadOfWinterPalette.FrostTableSlate)
            .border(2.dp, tint.copy(alpha = 0.9f), CircleShape)
            .testTag("dow_action_story_target_token"),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(size * 0.5f),
        )
    }
}

@Composable
private fun StoryDrawableToken(
    resId: Int,
    label: String,
    size: androidx.compose.ui.unit.Dp,
) {
    Box(
        modifier = Modifier
            .size(size)
            .shadow(5.dp, CircleShape)
            .clip(CircleShape)
            .border(2.dp, BurnishedGoldBright.copy(alpha = 0.85f), CircleShape)
            .testTag("dow_action_story_target_token"),
    ) {
        AsyncDrawableImage(
            resId = resId,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            targetWidthDp = size,
            targetHeightDp = size,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StoryResultChips(
    story: DowActionStory,
    strings: DowStrings,
    accent: Color,
    rawTime: Float,
    modifier: Modifier = Modifier,
) {
    val reveal = storySmooth(((rawTime - 820f) / 450f).coerceIn(0f, 1f))
    data class Chip(val text: String, val tint: Color, val tag: String)

    val exposureFaces = story.exposureRolls
        .filter { it.label == "Exposure" }
        .mapNotNull { it.face?.trim()?.uppercase() }
    val exposureWounds = exposureFaces.count { it == DowExposureFace.WOUND.name }
    val exposureFrostbite = exposureFaces.count { it == DowExposureFace.FROSTBITE.name }
    val woundsAlreadyShown = exposureWounds > 0 && story.woundsDelta == exposureWounds
    val frostbiteAlreadyShown = exposureFrostbite > 0 && story.frostbiteDelta == exposureFrostbite

    val chips = buildList {
        val roll = storyLocalized(story.rollSummaryEn, story.rollSummaryFa, strings.isPersian)
        if (roll.isNotBlank()) add(Chip(roll, DeadOfWinterPalette.FrostbiteCyan, "dow_action_story_roll"))
        if (story.zombiesDelta != 0) add(
            Chip(
                "${strings.t("Zombies", "زامبی‌ها")} ${strings.signed(story.zombiesDelta)}",
                DeadOfWinterPalette.BiohazardCrimson,
                "dow_action_story_delta_zombies",
            ),
        )
        if (story.woundsDelta != 0 && !woundsAlreadyShown) add(
            Chip(
                "${strings.t("Wounds", "زخم‌ها")} ${strings.signed(story.woundsDelta)}",
                DeadOfWinterPalette.MoraleHeart,
                "dow_action_story_delta_wounds",
            ),
        )
        if (story.frostbiteDelta != 0 && !frostbiteAlreadyShown) add(
            Chip(
                "${strings.t("Frostbite", "سرمازدگی")} ${strings.signed(story.frostbiteDelta)}",
                DeadOfWinterPalette.FrostbiteCyan,
                "dow_action_story_delta_frostbite",
            ),
        )
        if (story.moraleDelta != 0) add(
            Chip(
                "${strings.t("Morale", "روحیه")} ${strings.signed(story.moraleDelta)}",
                DeadOfWinterPalette.CrossroadsHeaderAmber,
                "dow_action_story_delta_morale",
            ),
        )
        if (story.barricadesDelta != 0) add(
            Chip(
                "${strings.t("Barricades", "سنگرها")} ${strings.signed(story.barricadesDelta)}",
                DeadOfWinterPalette.BarricadeTimber,
                "dow_action_story_delta_barricades",
            ),
        )
        if (story.wasteDelta != 0) add(
            Chip(
                "${strings.t("Waste", "زباله")} ${strings.signed(story.wasteDelta)}",
                DeadOfWinterPalette.WasteMoss,
                "dow_action_story_delta_waste",
            ),
        )
        if (story.foodDelta != 0) add(
            Chip(
                "${strings.t("Food", "غذا")} ${strings.signed(story.foodDelta)}",
                DeadOfWinterPalette.SymbolFood,
                "dow_action_story_delta_food",
            ),
        )
        if (story.cardsAdded > 0 && story.actionType == DowActionTypes.ADD_TO_CRISIS) add(
            Chip(
                "${strings.t("Crisis cards", "کارت‌های بحران")} +${strings.digit(story.cardsAdded)}",
                DeadOfWinterPalette.CrossroadsHeaderAmber,
                "dow_action_story_delta_cards",
            ),
        )
    }
    if (chips.isEmpty()) return
    FlowRow(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = reveal }
            .testTag("dow_action_story_result_chips"),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        chips.forEach { chip ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = chip.tint.copy(alpha = 0.16f),
                border = BorderStroke(0.9.dp, chip.tint.copy(alpha = 0.62f)),
                modifier = Modifier.testTag(chip.tag),
            ) {
                Text(
                    text = chip.text,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = chip.tint,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.5.dp),
                )
            }
        }
    }
}

