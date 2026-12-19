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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.example.core.theme.LocalIsDarkTheme
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowBotActionBeat
import com.example.games.deadofwinter.engine.DowBotActionKind
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.math.PI
import kotlin.math.sin

/**
 * Compact Frosted Stage Banner shown during Dead of Winter opponent turns (bots and remote players).
 * - Renders bespoke animated micro-visualizations for survivor movement, zombie combat,
 *   scavenging searches, barricades, waste cleanup, crisis contributions, items, and zombie arrivals.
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

    val isDark = LocalIsDarkTheme.current
    val frostedSurface = if (isDark) {
        DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.96f)
    } else {
        DeadOfWinterPalette.FrostedStageSurfaceLight
    }
    val frostedInset = if (isDark) {
        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f)
    } else {
        DeadOfWinterPalette.FrostedStageInsetLight
    }
    val headlineColor = if (isDark) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.FrostedHeadlineInkLight
    val detailColor = if (isDark) DeadOfWinterPalette.GlacierIce else DeadOfWinterPalette.FrostedDetailInkLight
    val goldAccent = if (isDark) BurnishedGoldBright else BurnishedGold

    if (beat != null) {
        val accent = beatAccentColor(beat.kind, isDark)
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
                color = frostedSurface,
                border = BorderStroke(
                    width = 1.4.dp,
                    brush = Brush.horizontalGradient(
                        listOf(
                            accent.copy(alpha = 0.90f),
                            goldAccent.copy(alpha = 0.65f),
                            accent.copy(alpha = 0.78f),
                        ),
                    ),
                ),
                shadowElevation = if (isDark) 7.dp else 4.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawBehind {
                            // Subtle top frosted glass sheen
                            drawLine(
                                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.75f),
                                start = Offset(12.dp.toPx(), 1.dp.toPx()),
                                end = Offset(size.width - 12.dp.toPx(), 1.dp.toPx()),
                                strokeWidth = 1.dp.toPx(),
                            )
                        },
                ) {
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
                            isBot = current.actorIsBot,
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
                                    color = headlineColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = accent.copy(alpha = if (isDark) 0.20f else 0.14f),
                                    border = BorderStroke(0.75.dp, accent.copy(alpha = 0.50f)),
                                ) {
                                    Text(
                                        text = if (current.actorIsBot) {
                                            strings.t("BOT", "بات")
                                        } else {
                                            strings.t("ALLY", "هم‌تیمی")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            letterSpacing = 0.4.sp,
                                        ),
                                        color = accent,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            val detail = if (strings.isPersian) current.detailFa else current.detailEn
                            if (detail.isNotBlank()) {
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = detailColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        // Exposure die outcome pill when relevant
                        current.exposureFace?.let { face ->
                            ExposureOutcomeMiniChip(face = face, strings = strings, isDark = isDark)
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
                                tint = goldAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    // Bespoke micro-scene strip for every major opponent action
                    when (current.kind) {
                        DowBotActionKind.MOVE -> {
                            BotMoveGlideStrip(
                                originId = current.originLocationId,
                                destinationId = current.destinationLocationId,
                                colorIndex = current.actorColorIndex,
                                progress = progress.value,
                                strings = strings,
                                isDark = isDark,
                            )
                        }
                        DowBotActionKind.ATTACK_ZOMBIE, DowBotActionKind.ATTACK_BANDIT -> {
                            BotCombatPulseStrip(
                                locationId = current.destinationLocationId,
                                zombieDelta = current.zombieDelta,
                                progress = progress.value,
                                strings = strings,
                                isDark = isDark,
                            )
                        }
                        DowBotActionKind.ZOMBIE_SPAWN -> {
                            BotZombieArrivalStrip(
                                locationId = current.destinationLocationId,
                                zombieDelta = current.zombieDelta.coerceAtLeast(1),
                                progress = progress.value,
                                strings = strings,
                                isDark = isDark,
                            )
                        }
                        DowBotActionKind.SEARCH,
                        DowBotActionKind.BARRICADE,
                        DowBotActionKind.CLEAN_WASTE,
                        DowBotActionKind.ADD_TO_CRISIS,
                        DowBotActionKind.PLAY_ITEM,
                        DowBotActionKind.USE_ABILITY -> {
                            BotActionBadgeStrip(
                                kind = current.kind,
                                locationId = current.destinationLocationId,
                                cardsDelta = current.cardsDelta,
                                barricadeDelta = current.barricadeDelta,
                                accent = accent,
                                progress = progress.value,
                                strings = strings,
                                isDark = isDark,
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
                        trackColor = frostedInset,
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
            shape = RoundedCornerShape(11.dp),
            color = frostedSurface,
            border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.55f)),
            shadowElevation = if (isDark) 4.dp else 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.SmartToy,
                    contentDescription = null,
                    tint = goldAccent.copy(alpha = dotAlpha),
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (animationsEnabled) {
                        strings.t("${activeBot.name} is planning a move…", "${activeBot.name} در حال تصمیم‌گیری است…")
                    } else {
                        strings.t("${activeBot.name} acting (Fast Mode)…", "${activeBot.name} در حال بازی (حالت سریع)…")
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = headlineColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    onClick = { onToggleAnimations(!animationsEnabled) },
                    shape = RoundedCornerShape(9.dp),
                    color = if (animationsEnabled) {
                        frostedInset
                    } else {
                        BurnishedGold.copy(alpha = if (isDark) 0.25f else 0.18f)
                    },
                    border = BorderStroke(1.dp, goldAccent.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("dow_quick_anim_toggle"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.FastForward,
                            contentDescription = null,
                            tint = goldAccent,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = if (animationsEnabled) {
                                strings.t("Fast Mode", "حالت سریع")
                            } else {
                                strings.t("Fast ON", "سریع فعال")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.5.sp),
                            color = goldAccent,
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
    isDark: Boolean,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(colorIndex)
    val eased = FastOutSlowInEasing.transform((progress * 1.18f).coerceIn(0f, 1f))
    val originLabel = locationLabel(originId, strings)
    val destLabel = locationLabel(destinationId, strings)
    val trackColor = if (isDark) DeadOfWinterPalette.GlacierIce else DeadOfWinterPalette.FrostedTrackBlueLight

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = originLabel, highlighted = eased < 0.35f, isDark = isDark)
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
                    color = trackColor.copy(alpha = 0.28f),
                    start = Offset(startX, y),
                    end = Offset(endX, y),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                )
                // Active traveled frosted cyan ribbon
                drawLine(
                    color = trackColor,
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
        LocationMiniTag(label = destLabel, highlighted = eased >= 0.72f, isDark = isDark)
    }
}

@Composable
private fun BotCombatPulseStrip(
    locationId: String?,
    zombieDelta: Int,
    progress: Float,
    strings: DowStrings,
    isDark: Boolean,
) {
    val strikeFlash = sin((progress * 1.4f).coerceIn(0f, 1f) * PI.toFloat())
    val badgeInk = if (isDark) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.FrostedCrimsonInkLight
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = locationLabel(locationId, strings), highlighted = true, isDark = isDark)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = (if (isDark) 0.22f else 0.14f) + 0.24f * strikeFlash),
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
                color = badgeInk,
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
    isDark: Boolean,
) {
    val pulse = sin((progress * 2f).coerceIn(0f, 1f) * PI.toFloat())
    val badgeInk = if (isDark) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.FrostedCrimsonInkLight
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = locationLabel(locationId, strings), highlighted = true, isDark = isDark)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = DeadOfWinterPalette.BiohazardCrimson.copy(alpha = (if (isDark) 0.28f else 0.14f) + 0.22f * pulse),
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
                    tint = if (isDark) BurnishedGoldBright else DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = strings.t(
                        "+${strings.digit(zombieDelta)} Zombie Arrived",
                        "+${strings.digit(zombieDelta)} زامبی اضافه شد",
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                    color = badgeInk,
                )
            }
        }
    }
}

@Composable
private fun BotActionBadgeStrip(
    kind: DowBotActionKind,
    locationId: String?,
    cardsDelta: Int,
    barricadeDelta: Int,
    accent: Color,
    progress: Float,
    strings: DowStrings,
    isDark: Boolean,
) {
    val shimmer = sin((progress * 1.5f).coerceIn(0f, 1f) * PI.toFloat())
    val badgeText = when (kind) {
        DowBotActionKind.SEARCH -> strings.t("Scavenged Supplies", "تدارکات یافت شد")
        DowBotActionKind.BARRICADE -> strings.t(
            "+${strings.digit(barricadeDelta.coerceAtLeast(1))} Barricade",
            "+${strings.digit(barricadeDelta.coerceAtLeast(1))} سنگر",
        )
        DowBotActionKind.CLEAN_WASTE -> strings.t("Waste Cleared", "زباله پاکسازی شد")
        DowBotActionKind.ADD_TO_CRISIS -> strings.t(
            "+${strings.digit(cardsDelta.coerceAtLeast(1))} Sealed Crisis",
            "+${strings.digit(cardsDelta.coerceAtLeast(1))} کارت بحران",
        )
        DowBotActionKind.PLAY_ITEM -> strings.t("Item Played", "کالا استفاده شد")
        DowBotActionKind.USE_ABILITY -> strings.t("Ability Activated", "مهارت فعال شد")
        else -> return
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LocationMiniTag(label = locationLabel(locationId, strings), highlighted = true, isDark = isDark)
        Spacer(Modifier.weight(1f))
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = (if (isDark) 0.18f else 0.12f) + 0.16f * shimmer),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.85f)),
            modifier = Modifier.graphicsLayer {
                val s = 1f + 0.04f * shimmer
                scaleX = s
                scaleY = s
            },
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = beatIcon(kind),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isDark) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.FrostedHeadlineInkLight,
                )
            }
        }
    }
}

@Composable
private fun LocationMiniTag(label: String, highlighted: Boolean, isDark: Boolean) {
    val goldAccent = if (isDark) BurnishedGoldBright else BurnishedGold
    Surface(
        shape = RoundedCornerShape(7.dp),
        color = if (highlighted) {
            BurnishedGold.copy(alpha = if (isDark) 0.22f else 0.16f)
        } else if (isDark) {
            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f)
        } else {
            DeadOfWinterPalette.FrostedStageInsetLight
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                goldAccent
            } else if (isDark) {
                DeadOfWinterPalette.FrostTableBorder
            } else {
                DeadOfWinterPalette.FrostedStageBorderLight
            },
        ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
            color = if (highlighted) {
                if (isDark) BurnishedGoldBright else DeadOfWinterPalette.FrostedGoldInkLight
            } else if (isDark) {
                DeadOfWinterPalette.SnowdriftPaper
            } else {
                DeadOfWinterPalette.FrostedLocationInkLight
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun ExposureOutcomeMiniChip(face: String, strings: DowStrings, isDark: Boolean) {
    val (label, bg, border) = when (face) {
        DowExposureFace.BLANK.name -> Triple(
            strings.t("Safe", "امن"),
            ImperialJade.copy(alpha = if (isDark) 0.22f else 0.15f),
            ImperialJade,
        )
        DowExposureFace.WOUND.name -> Triple(
            strings.t("Wound", "زخم"),
            DeadOfWinterPalette.NoiseAmber.copy(alpha = if (isDark) 0.25f else 0.16f),
            DeadOfWinterPalette.NoiseAmber,
        )
        DowExposureFace.FROSTBITE.name -> Triple(
            strings.t("Frost", "سرما"),
            DeadOfWinterPalette.GlacierIce.copy(alpha = if (isDark) 0.25f else 0.20f),
            if (isDark) DeadOfWinterPalette.GlacierIce else DeadOfWinterPalette.FrostedTrackBlueLight,
        )
        DowExposureFace.BITTEN.name -> Triple(
            strings.t("BITTEN", "گاز!"),
            DeadOfWinterPalette.BiohazardCrimson.copy(alpha = if (isDark) 0.45f else 0.22f),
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
            color = if (isDark) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.FrostedHeadlineInkLight,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

private fun locationLabel(id: String?, strings: DowStrings): String = when {
    id == null || id == DowBoard.COLONY_ID -> strings.colony
    else -> DowBoard.locationById(id)?.let { if (strings.isPersian) it.nameFa else it.nameEn } ?: id
}

private fun beatAccentColor(kind: DowBotActionKind, isDark: Boolean): Color = when (kind) {
    DowBotActionKind.MOVE -> if (isDark) DeadOfWinterPalette.GlacierIce else DeadOfWinterPalette.FrostedMoveAccentLight
    DowBotActionKind.ATTACK_ZOMBIE, DowBotActionKind.ATTACK_BANDIT, DowBotActionKind.ZOMBIE_SPAWN -> DeadOfWinterPalette.BiohazardCrimson
    DowBotActionKind.SEARCH, DowBotActionKind.PLAY_ITEM, DowBotActionKind.USE_ABILITY -> if (isDark) BurnishedGoldBright else BurnishedGold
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
