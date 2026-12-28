package com.example.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.cards.GuildDeckSkin as ShelemDeckSkin
import com.example.core.cards.GuildPlayingCard as ShelemCard
import com.example.core.cards.ShelemPlayingCard
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Subtle spring-damped fanned playing-card showcase for pre-game lobbies
 * (Shelem, Hokm, Hearts, Haft Khabis). Smoothly fans cards open on entry and
 * whenever [animationKey] (deck skin, variant, or player count) changes.
 */
@Composable
fun PlayingCardLobbyDeckShowcase(
    cards: List<ShelemCard>,
    deckSkin: ShelemDeckSkin,
    title: String,
    subtitle: String,
    isPersian: Boolean,
    animationKey: Any,
    modifier: Modifier = Modifier,
    testTag: String = "lobby_card_deck_showcase",
    showPointValues: Boolean = true,
) {
    val fanProgress = remember { Animatable(0f) }
    LaunchedEffect(animationKey) {
        fanProgress.snapTo(0.18f)
        fanProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    val breatheTransition = rememberInfiniteTransition(label = "lobby_deck_breathe")
    val breathePhase by breatheTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "lobby_deck_breathe_y",
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
        border = BorderStroke(1.1.dp, BurnishedGold.copy(alpha = 0.52f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 148.dp, height = 84.dp),
                contentAlignment = Alignment.Center,
            ) {
                val p = fanProgress.value
                val count = cards.size.coerceAtLeast(1)
                cards.forEachIndexed { idx, card ->
                    val norm = if (count <= 1) 0f else (idx.toFloat() / (count - 1).toFloat()) * 2f - 1f
                    val spreadX = norm * 38f * p
                    val archY = (abs(norm) * 7f * p) + (breathePhase * 1.4f * (1f - abs(norm) * 0.4f))
                    val rot = norm * 14f * p
                    val scale = 0.90f + 0.10f * p

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(spreadX.roundToInt(), archY.roundToInt()) }
                            .zIndex(idx.toFloat())
                            .graphicsLayer {
                                rotationZ = rot
                                scaleX = scale
                                scaleY = scale
                                alpha = (0.55f + 0.45f * p).coerceIn(0f, 1f)
                            },
                    ) {
                        ShelemPlayingCard(
                            card = card,
                            deckSkin = deckSkin,
                            isPersian = isPersian,
                            compact = true,
                            width = 50.dp,
                            height = 72.dp,
                            showPointValues = showPointValues,
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 16.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Framed artwork card descriptor for [ArtworkDeckLobbyShowcase].
 */
data class LobbyArtCardPreview(
    @DrawableRes val artRes: Int,
    val label: String,
    val accentColor: Color,
)

/**
 * Subtle spring-damped fanned tabletop card preview for story/board games (Dead of Winter),
 * displaying framed oil-painted category artwork cards in the pre-game lobby.
 */
@Composable
fun ArtworkDeckLobbyShowcase(
    cards: List<LobbyArtCardPreview>,
    title: String,
    subtitle: String,
    animationKey: Any,
    modifier: Modifier = Modifier,
    testTag: String = "dow_lobby_card_deck_showcase",
) {
    val fanProgress = remember { Animatable(0f) }
    LaunchedEffect(animationKey) {
        fanProgress.snapTo(0.20f)
        fanProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessLow,
            ),
        )
    }

    val breatheTransition = rememberInfiniteTransition(label = "art_deck_breathe")
    val breathePhase by breatheTransition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "art_deck_breathe_y",
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.56f),
        border = BorderStroke(1.1.dp, BurnishedGold.copy(alpha = 0.55f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp),
                contentAlignment = Alignment.Center,
            ) {
                val p = fanProgress.value
                val count = cards.size.coerceAtLeast(1)
                cards.forEachIndexed { idx, item ->
                    val norm = if (count <= 1) 0f else (idx.toFloat() / (count - 1).toFloat()) * 2f - 1f
                    val spreadX = norm * 92f * p
                    val archY = (abs(norm) * 7f * p) + (breathePhase * 1.3f * (1f - abs(norm) * 0.35f))
                    val rot = norm * 9.5f * p
                    val scale = 0.90f + 0.10f * p
                    val shape = RoundedCornerShape(10.dp)

                    Box(
                        modifier = Modifier
                            .offset { IntOffset(spreadX.roundToInt(), archY.roundToInt()) }
                            .zIndex(idx.toFloat())
                            .graphicsLayer {
                                rotationZ = rot
                                scaleX = scale
                                scaleY = scale
                                alpha = (0.55f + 0.45f * p).coerceIn(0f, 1f)
                            }
                            .size(width = 76.dp, height = 78.dp)
                            .shadow(5.dp, shape)
                            .clip(shape)
                            .border(1.2.dp, BurnishedGoldBright.copy(alpha = 0.85f), shape),
                    ) {
                        AsyncDrawableImage(
                            resId = item.artRes,
                            contentDescription = item.label,
                            contentScale = ContentScale.Crop,
                            targetWidthDp = 76.dp,
                            targetHeightDp = 78.dp,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Transparent,
                                        0.52f to Color.Transparent,
                                        1.0f to DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f),
                                    ),
                                ),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(4.dp)
                                .size(7.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(item.accentColor),
                        )
                        Text(
                            text = item.label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                            ),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
