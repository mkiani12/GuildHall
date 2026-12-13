package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowActionTypes
import com.example.games.deadofwinter.model.DowBotActionNotice
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun SlideScene(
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
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 12.dp).size(24.dp),
            )
        }
        LocationCaption(notice, strings, visual.accent)
    }
}

@Composable
internal fun StrikeScene(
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
                val tip = Offset(start.x + (end.x - start.x) * impact, start.y + (end.y - start.y) * impact)
                val alpha = 1f - impact * 0.5f
                drawLine(visual.accent.copy(alpha = alpha), tip - Offset(7.dp.toPx(), 7.dp.toPx()), tip + Offset(7.dp.toPx(), 7.dp.toPx()), 3.dp.toPx())
                drawLine(visual.accent.copy(alpha = alpha), tip + Offset(-7.dp.toPx(), 7.dp.toPx()), tip + Offset(7.dp.toPx(), -7.dp.toPx()), 3.dp.toPx())
                drawCircle(
                    color = visual.accent.copy(alpha = (1f - impact) * 0.7f),
                    radius = 5.dp.toPx() + 15.dp.toPx() * impact,
                    center = end,
                    style = Stroke(2.dp.toPx()),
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
internal fun ScanScene(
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
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 12.dp).width(cardWidth).height(34.dp),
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
internal fun BuildScene(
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
internal fun SweepScene(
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
                        center.x + (distance * cos(angle)).toFloat(),
                        center.y + (distance * sin(angle)).toFloat(),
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
internal fun PopScene(
    @Suppress("UNUSED_PARAMETER") notice: DowBotActionNotice,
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
                style = Stroke(2.dp.toPx()),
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
internal fun TransferScene(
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
