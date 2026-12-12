package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBotActionBeat
import com.example.games.deadofwinter.engine.DowBotActionKind
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.math.PI
import kotlin.math.sin

/**
 * Live floating Bot Action Stage banner shown during Dead of Winter bot turns.
 * - Renders bespoke animated micro-visualizations for survivor movement, zombie combat,
 *   scavenging searches, barricades, waste cleanup, crisis contributions, and zombie arrivals.
 * - Includes a 1-tap Skip Beat button and quick opt-out Fast Mode toggle so players always
 *   remain in full control of pacing.
 */
@Composable
fun DowBotActionStageBanner(
    beat: DowBotActionBeat?,
    isBotThinking: Boolean,
    activeBot: DowPlayerState?,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onSkipBeat: () -> Unit,
    onToggleAnimations: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (beat == null && !(isBotThinking && activeBot?.isBot == true)) return

    if (beat != null) {
        val accent = beatAccentColor(beat.kind)
        val progress = remember(beat.id) { Animatable(0f) }
        LaunchedEffect(beat.id) {
            progress.snapTo(0f)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = beat.durationMs.toInt().coerceAtLeast(350),
                    easing = LinearEasing,
                ),
            )
        }

        AnimatedContent(
            targetState = beat,
            transitionSpec = {
                (fadeIn(tween(180)) + slideInVertically { -it / 4 }) togetherWith
                    (fadeOut(tween(140)) + slideOutVertically { it / 4 })
            },
            label = "dow_bot_action_stage",
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 3.dp)
                .testTag("dow_bot_action_stage_banner"),
        ) { current ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DeadOfWinterPalette.FrostTableSlate,
                border = BorderStroke(1.5.dp, accent.copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 10.dp, end = 4.dp, top = 7.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = current.actorAvatarId,
                            ringColor = DeadOfWinterPalette.standeeColor(current.actorColorIndex),
                            size = 34.dp,
                            isActive = true,
                            isBot = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = beatIcon(current.kind),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = if (strings.isPersian) current.headlineFa else current.headlineEn,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            val detail = if (strings.isPersian) current.detailFa else current.detailEn
                            if (detail.isNotBlank()) {
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeadOfWinterPalette.GlacierIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Exposure die outcome pill when relevant
                        current.exposureFace?.let { face ->
                            ExposureOutcomeMiniChip(face = face, strings = strings)
                        }

                        // Skip current beat button (min 48dp touch target)
                        IconButton(
                            onClick = onSkipBeat,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("dow_bot_stage_skip_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = strings.t("Skip animation", "رد کردن انیمیشن"),
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Bespoke micro-scene strip (Move glide track, Attack slash, Search glint, Zombie pulse)
                    when (current.kind) {
                        DowBotActionKind.MOVE -> {
                            BotMoveGlideStrip(
                                originId = current.originLocationId,
                                destinationId = current.destinationLocationId,
                                colorIndex = current.actorColorIndex,
                                progress = progress.value,
                                strings = strings,
                            )
                        }
                        DowBotActionKind.ATTACK_ZOMBIE, DowBotActionKind.ATTACK_BANDIT -> {
                            BotCombatPulseStrip(
                                locationId = current.destinationLocationId,
                                zombieDelta = current.zombieDelta,
                                progress = progress.value,
                                strings = strings,
                            )
                        }
                        DowBotActionKind.ZOMBIE_SPAWN -> {
                            BotZombieArrivalStrip(
                                locationId = current.destinationLocationId,
                                zombieDelta = current.zombieDelta.coerceAtLeast(1),
                                progress = progress.value,
                                strings = strings,
                            )
                        }
                        else -> Unit
                    }

                    LinearProgressIndicator(
                        progress = { progress.value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp),
                        color = accent,
                        trackColor = DeadOfWinterPalette.FrostTableNight,
                    )
                }
            }
        }
    } else if (activeBot != null) {
        // Calm bot-thinking strip with a quick Fast Mode toggle pill
        val pulse = rememberInfiniteTransition(label = "dow_bot_think_pulse")
        val dotAlpha by pulse.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "dow_bot_think_alpha",
        )
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 2.dp)
                .testTag("dow_bot_thinking_strip"),
            shape = RoundedCornerShape(10.dp),
            color = DeadOfWinterPalette.FrostTableSlate,
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = BurnishedGoldBright.copy(alpha = dotAlpha),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (animationsEnabled) {
                        strings.t("${activeBot.name} is planning a move…", "${activeBot.name} در حال تصمیم‌گیری است…")
                    } else {
                        strings.t("${activeBot.name} acting (Fast Mode)…", "${activeBot.name} در حال بازی (حالت سریع)…")
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = { onToggleAnimations(!animationsEnabled) },
                    shape = RoundedCornerShape(8.dp),
                    color = if (animationsEnabled) {
                        DeadOfWinterPalette.FrostTableNight
                    } else {
                        BurnishedGold.copy(alpha = 0.25f)
                    },
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("dow_quick_anim_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = if (animationsEnabled) {
                                strings.t("Fast Mode", "حالت سریع")
                            } else {
                                strings.t("Fast ON", "سریع فعال")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = BurnishedGoldBright,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BotMoveGlideStrip(
    originId: String?,
    destinationId: String?,
    colorIndex: Int,
    progress: Float,
    strings: DowStrings,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(colorIndex)
    val eased = FastOutSlowInEasing.transform((progress * 1.18f).coerceIn(0f, 1f))
    val originLabel = locationLabel(originId, strings)
    val destLabel = locationLabel(destinationId, strings)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = originLabel, highlighted = eased < 0.35f)
        Box(
            modifier = Modifier
                .weight(1f)
                .height(22.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(modifier = Modifier.fillMaxWidth().height(22.dp)) {
                val y = size.height / 2f
                val pad = 10.dp.toPx()
                val startX = pad
                val endX = (size.width - pad).coerceAtLeast(startX + 1f)
                val curX = startX + (endX - startX) * eased
                // Frosted trail background
                drawLine(
                    color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.28f),
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )
                // Active traveled frosted cyan ribbon
                drawLine(
                    color = DeadOfWinterPalette.GlacierIce,
                    start = Offset(startX, y),
                    end = Offset(curX, y),
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                // Gliding survivor standee medallion with soft vertical hop
                val hopY = y - sin(eased * PI.toFloat()) * 4.dp.toPx()
                drawCircle(
                    color = BurnishedGoldBright.copy(alpha = 0.45f),
                    radius = 9.dp.toPx(),
                    center = Offset(curX, hopY),
                )
                drawCircle(
                    color = standeeColor,
                    radius = 6.5.dp.toPx(),
                    center = Offset(curX, hopY),
                )
                drawCircle(
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    radius = 2.4.dp.toPx(),
                    center = Offset(curX, hopY),
                )
            }
        }
        LocationMiniTag(label = destLabel, highlighted = eased >= 0.72f)
    }
}

@Composable
private fun BotCombatPulseStrip(
    locationId: String?,
    zombieDelta: Int,
    progress: Float,
    strings: DowStrings,
) {
    val strikeFlash = sin((progress * 1.4f).coerceIn(0f, 1f) * PI.toFloat())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = locationLabel(locationId, strings), highlighted = true)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.22f + 0.28f * strikeFlash),
            border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson),
            modifier = Modifier.graphicsLayer {
                val s = 1f + 0.08f * strikeFlash
                scaleX = s
                scaleY = s
            },
        ) {
            Text(
                text = strings.t(
                    "${strings.digit(zombieDelta.coerceAtMost(-1))} Zombie Eliminated",
                    "${strings.digit(zombieDelta.coerceAtMost(-1))} زامبی نابود شد",
                ),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                color = DeadOfWinterPalette.SnowdriftPaper,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun BotZombieArrivalStrip(
    locationId: String?,
    zombieDelta: Int,
    progress: Float,
    strings: DowStrings,
) {
    val pulse = sin((progress * 2f).coerceIn(0f, 1f) * PI.toFloat())
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = locationLabel(locationId, strings), highlighted = true)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.28f + 0.26f * pulse),
            border = BorderStroke(1.dp, DeadOfWinterPalette.BiohazardCrimson),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = strings.t(
                        "+${strings.digit(zombieDelta)} Zombie Arrived",
                        "+${strings.digit(zombieDelta)} زامبی اضافه شد",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                )
            }
        }
    }
}

@Composable
private fun LocationMiniTag(label: String, highlighted: Boolean) {
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (highlighted) {
            BurnishedGold.copy(alpha = 0.22f)
        } else {
            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f)
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) BurnishedGoldBright else DeadOfWinterPalette.FrostTableBorder,
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = if (highlighted) BurnishedGoldBright else DeadOfWinterPalette.SnowdriftPaper,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun ExposureOutcomeMiniChip(face: String, strings: DowStrings) {
    val (label, bg, border) = when (face) {
        DowExposureFace.BLANK.name -> Triple(
            strings.t("Safe", "امن"),
            ImperialJade.copy(alpha = 0.22f),
            ImperialJade,
        )
        DowExposureFace.WOUND.name -> Triple(
            strings.t("Wound", "زخم"),
            DeadOfWinterPalette.NoiseAmber.copy(alpha = 0.25f),
            DeadOfWinterPalette.NoiseAmber,
        )
        DowExposureFace.FROSTBITE.name -> Triple(
            strings.t("Frost", "سرما"),
            DeadOfWinterPalette.GlacierIce.copy(alpha = 0.25f),
            DeadOfWinterPalette.GlacierIce,
        )
        DowExposureFace.BITTEN.name -> Triple(
            strings.t("BITTEN", "گاز!"),
            DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.45f),
            DeadOfWinterPalette.BiohazardCrimson,
        )
        else -> return
    }
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
            color = DeadOfWinterPalette.SnowdriftPaper,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

private fun locationLabel(id: String?, strings: DowStrings): String = when {
    id == null || id == DowBoard.COLONY_ID -> strings.colony
    else -> DowBoard.locationById(id)?.let { if (strings.isPersian) it.nameFa else it.nameEn } ?: id
}

private fun beatAccentColor(kind: DowBotActionKind): Color = when (kind) {
    DowBotActionKind.MOVE -> DeadOfWinterPalette.GlacierIce
    DowBotActionKind.ATTACK_ZOMBIE, DowBotActionKind.ATTACK_BANDIT, DowBotActionKind.ZOMBIE_SPAWN -> DeadOfWinterPalette.BiohazardCrimson
    DowBotActionKind.SEARCH, DowBotActionKind.PLAY_ITEM, DowBotActionKind.USE_ABILITY -> BurnishedGoldBright
    DowBotActionKind.BARRICADE -> DeadOfWinterPalette.BarricadeTimber
    DowBotActionKind.CLEAN_WASTE -> ImperialJade
    DowBotActionKind.ADD_TO_CRISIS -> DeadOfWinterPalette.CrisisHeaderCrimson
    DowBotActionKind.EXILE_CALL -> DeadOfWinterPalette.ExilePurple
    DowBotActionKind.END_TURN -> BurnishedGold
}

private fun beatIcon(kind: DowBotActionKind): ImageVector = when (kind) {
    DowBotActionKind.MOVE -> Icons.AutoMirrored.Filled.DirectionsWalk
    DowBotActionKind.ATTACK_ZOMBIE, DowBotActionKind.ATTACK_BANDIT -> Icons.Default.Warning
    DowBotActionKind.SEARCH -> Icons.Default.Search
    DowBotActionKind.BARRICADE -> Icons.Default.Shield
    DowBotActionKind.CLEAN_WASTE -> Icons.Default.CleaningServices
    DowBotActionKind.ADD_TO_CRISIS -> Icons.Default.Inventory2
    DowBotActionKind.PLAY_ITEM -> Icons.Default.Build
    DowBotActionKind.USE_ABILITY -> Icons.Default.AutoAwesome
    DowBotActionKind.ZOMBIE_SPAWN -> Icons.Default.Warning
    DowBotActionKind.EXILE_CALL -> Icons.Default.Gavel
    DowBotActionKind.END_TURN -> Icons.Default.SmartToy
}
