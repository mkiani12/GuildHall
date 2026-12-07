package com.example.games.shelem.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.i18n.LocalAppStrings
import com.example.games.shelem.model.ShelemDeck
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.ui.ShelemStringBundle
import com.example.games.shelem.ui.theme.ShelemCosmetics
import com.example.games.shelem.ui.theme.ShelemDeckSkin
import com.example.games.shelem.ui.theme.ShelemMajlisColor
import com.example.games.shelem.ui.theme.ShelemMajlisType
import com.example.games.shelem.ui.theme.ShelemTablePalette
import com.example.games.shelem.ui.theme.ShelemTableTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

// ---------------------------------------------------------------------------
// Backdrop and stage
// ---------------------------------------------------------------------------

/** Full-screen carpet backdrop: gradient, faint lattice, medallion, vignette. */
@Composable
fun ShelemCarpetBackdrop(
    theme: ShelemTableTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit = {},
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Box(modifier.background(palette.backgroundTop)) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(palette.backgroundTop, palette.backgroundBottom),
                ),
            )
            drawCarpetLattice(palette)
            // Stage light from the top; the proscenium is always dark.
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.07f), Color.Transparent),
                    center = Offset(size.width * 0.5f, size.height * 0.06f),
                    radius = max(size.width, size.height) * 0.6f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.5f)),
                    center = Offset(size.width / 2f, size.height * 0.45f),
                    radius = max(size.width, size.height) * 0.68f,
                ),
            )
            // Brass hairline at the very edge of the screen.
            drawRect(
                color = palette.hairline,
                style = Stroke(0.8.dp.toPx()),
            )
        }
        content()
    }
}

private fun DrawScope.drawCarpetLattice(palette: ShelemTablePalette) {
    val cell = 54.dp.toPx()
    var row = 0
    var y = -cell
    while (y < size.height + cell) {
        var x = if (row % 2 == 0) -cell else -cell / 2f
        while (x < size.width + cell) {
            val path = Path().apply {
                moveTo(x + cell / 2f, y)
                lineTo(x + cell * 0.72f, y + cell * 0.5f)
                lineTo(x + cell / 2f, y + cell)
                lineTo(x + cell * 0.28f, y + cell * 0.5f)
                close()
            }
            drawPath(path, palette.pattern.copy(alpha = 0.05f))
            drawPath(path, palette.pattern.copy(alpha = 0.10f), style = Stroke(0.7.dp.toPx()))
            drawCircle(
                color = palette.pattern.copy(alpha = 0.13f),
                radius = cell * 0.06f,
                center = Offset(x + cell / 2f, y + cell / 2f),
            )
            x += cell
        }
        y += cell * 0.82f
        row++
    }
    drawCarpetMedallion(palette)
}

private fun DrawScope.drawCarpetMedallion(palette: ShelemTablePalette) {
    val center = Offset(size.width / 2f, size.height / 2f)
    val radius = min(size.width, size.height) * 0.24f
    repeat(3) { ring ->
        drawCircle(
            color = palette.pattern.copy(alpha = 0.10f - ring * 0.025f),
            radius = radius * (1f - ring * 0.26f),
            center = center,
            style = Stroke(0.8.dp.toPx()),
        )
    }
    val star = Path()
    repeat(16) { index ->
        val angle = -PI / 2 + index * PI / 8
        val r = if (index % 2 == 0) radius * 0.72f else radius * 0.26f
        val point = Offset(
            center.x + cos(angle).toFloat() * r,
            center.y + sin(angle).toFloat() * r,
        )
        if (index == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
    }
    star.close()
    drawPath(star, palette.pattern.copy(alpha = 0.04f))
    drawPath(star, palette.pattern.copy(alpha = 0.13f), style = Stroke(0.8.dp.toPx()))
}

/**
 * The table stage: teal felt inside the brass camera gate.
 *
 * Frame = 10dp outer brass rule at 55%, a 4dp inner rule at 25%, 28dp corner
 * gryphon curls, and a large faint 16-point star at 48% height behind the
 * stock. The star is the centrepiece, the frame is a camera gate.
 */
@Composable
fun ShelemFeltTable(
    theme: ShelemTableTheme,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.radialGradient(
                    listOf(palette.feltCenter, palette.feltEdge),
                ),
            )
            .border(1.dp, palette.pattern.copy(alpha = 0.35f), RoundedCornerShape(20.dp)),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawStageGate(palette)
            drawStageStar(palette)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.32f)),
                    center = Offset(size.width / 2f, size.height * 0.46f),
                    radius = max(size.width, size.height) * 0.7f,
                ),
            )
        }
        Box(Modifier.padding(18.dp)) {
            content()
        }
    }
}

/** 10dp brass gate, 4dp inner rule, corner ticks and gryphon curls. */
private fun DrawScope.drawStageGate(palette: ShelemTablePalette) {
    val outer = 10.dp.toPx()
    val inner = 14.dp.toPx()
    drawRoundRect(
        color = palette.pattern.copy(alpha = 0.55f),
        topLeft = Offset(outer, outer),
        size = Size(size.width - outer * 2f, size.height - outer * 2f),
        cornerRadius = CornerRadius(10.dp.toPx()),
        style = Stroke(1.dp.toPx()),
    )
    drawRoundRect(
        color = palette.pattern.copy(alpha = 0.25f),
        topLeft = Offset(inner, inner),
        size = Size(size.width - inner * 2f, size.height - inner * 2f),
        cornerRadius = CornerRadius(8.dp.toPx()),
        style = Stroke(0.8.dp.toPx()),
    )
    // Edge ticks at the middle of each side.
    val tick = 7.dp.toPx()
    val midX = size.width / 2f
    val midY = size.height / 2f
    listOf(
        Offset(midX, outer) to Offset(midX, outer + tick),
        Offset(midX, size.height - outer) to Offset(midX, size.height - outer - tick),
        Offset(outer, midY) to Offset(outer + tick, midY),
        Offset(size.width - outer, midY) to Offset(size.width - outer - tick, midY),
    ).forEach { (start, end) ->
        drawLine(
            color = palette.pattern.copy(alpha = 0.45f),
            start = start,
            end = end,
            strokeWidth = 1.dp.toPx(),
        )
    }
    drawCornerGryphons(palette)
}

private fun DrawScope.drawCornerGryphons(palette: ShelemTablePalette) {
    val arm = 28.dp.toPx()
    val inset = 10.dp.toPx()
    val color = palette.pattern.copy(alpha = 0.5f)
    val stroke = 1.dp.toPx()
    val w = size.width
    val h = size.height
    fun gryphon(cx: Float, cy: Float, dx: Float, dy: Float) {
        val path = Path().apply {
            moveTo(cx, cy + dy * arm)
            quadraticTo(cx, cy, cx + dx * arm, cy)
            moveTo(cx + dx * arm * 0.25f, cy)
            quadraticTo(
                cx + dx * arm * 0.62f,
                cy + dy * arm * 0.25f,
                cx,
                cy + dy * arm * 0.62f,
            )
            moveTo(cx + dx * arm * 0.52f, cy)
            quadraticTo(
                cx + dx * arm * 0.82f,
                cy + dy * arm * 0.44f,
                cx + dx * arm * 0.22f,
                cy + dy * arm * 0.72f,
            )
        }
        drawPath(path, color, style = Stroke(stroke, cap = StrokeCap.Round))
        val eye = 1.4.dp.toPx()
        drawCircle(
            color = color,
            radius = eye,
            center = Offset(cx + dx * arm * 0.22f, cy + dy * arm * 0.22f),
        )
    }
    gryphon(inset, inset, 1f, 1f)
    gryphon(w - inset, inset, -1f, 1f)
    gryphon(inset, h - inset, 1f, -1f)
    gryphon(w - inset, h - inset, -1f, -1f)
}

/** Large faint 16-point star at 48% height; the table's centrepiece. */
private fun DrawScope.drawStageStar(palette: ShelemTablePalette) {
    val center = Offset(size.width * 0.5f, size.height * 0.48f)
    val outer = min(size.width, size.height) * 0.24f
    val star = Path()
    repeat(32) { index ->
        val angle = -PI / 2 + index * PI / 16
        val r = if (index % 2 == 0) outer else outer * 0.36f
        val point = Offset(
            center.x + cos(angle).toFloat() * r,
            center.y + sin(angle).toFloat() * r,
        )
        if (index == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
    }
    star.close()
    drawPath(star, palette.pattern.copy(alpha = 0.05f))
    drawPath(star, palette.pattern.copy(alpha = 0.20f), style = Stroke(0.9.dp.toPx()))
    drawCircle(
        color = palette.pattern.copy(alpha = 0.14f),
        radius = outer * 0.58f,
        center = center,
        style = Stroke(0.8.dp.toPx()),
    )
}

/**
 * Miniature camera gate for the 150x84 swatch: 1dp rule at 4%, 0.8dp inner
 * rule at 7%, four corner ticks. No 28dp gryphons at this scale.
 */
private fun DrawScope.drawSwatchFrame(palette: ShelemTablePalette) {
    val outer = size.minDimension * 0.045f
    val inner = size.minDimension * 0.075f
    drawRoundRect(
        color = palette.pattern.copy(alpha = 0.55f),
        topLeft = Offset(outer, outer),
        size = Size(size.width - outer * 2f, size.height - outer * 2f),
        cornerRadius = CornerRadius(3.dp.toPx()),
        style = Stroke(1.dp.toPx()),
    )
    drawRoundRect(
        color = palette.pattern.copy(alpha = 0.25f),
        topLeft = Offset(inner, inner),
        size = Size(size.width - inner * 2f, size.height - inner * 2f),
        cornerRadius = CornerRadius(2.dp.toPx()),
        style = Stroke(0.8.dp.toPx()),
    )
    val tick = 4.dp.toPx()
    val midX = size.width / 2f
    val midY = size.height / 2f
    listOf(
        Offset(midX, outer) to Offset(midX, outer + tick),
        Offset(midX, size.height - outer) to Offset(midX, size.height - outer - tick),
        Offset(outer, midY) to Offset(outer + tick, midY),
        Offset(size.width - outer, midY) to Offset(size.width - outer - tick, midY),
    ).forEach { (start, end) ->
        drawLine(
            color = palette.pattern.copy(alpha = 0.45f),
            start = start,
            end = end,
            strokeWidth = 0.8.dp.toPx(),
        )
    }
}

/** 150x84dp portrait stage miniature used by the theme swatch and studio. */
@Composable
fun ShelemPortraitStageSwatch(
    theme: ShelemTableTheme,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                Brush.verticalGradient(
                    listOf(palette.railStart, palette.railEnd),
                ),
            ),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val inset = size.width * 0.06f
            drawRoundRect(
                brush = Brush.radialGradient(
                    listOf(palette.feltCenter, palette.feltEdge),
                    center = Offset(size.width * 0.5f, size.height * 0.62f),
                    radius = max(size.width, size.height) * 0.7f,
                ),
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2f, size.height - inset * 2f),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
            drawSwatchFrame(palette)
            // Star medallion.
            val center = Offset(size.width * 0.5f, size.height * 0.48f)
            val outer = min(size.width, size.height) * 0.24f
            val star = Path()
            repeat(32) { index ->
                val angle = -PI / 2 + index * PI / 16
                val r = if (index % 2 == 0) outer else outer * 0.36f
                val point = Offset(
                    center.x + cos(angle).toFloat() * r,
                    center.y + sin(angle).toFloat() * r,
                )
                if (index == 0) star.moveTo(point.x, point.y) else star.lineTo(point.x, point.y)
            }
            star.close()
            drawPath(star, palette.pattern.copy(alpha = 0.16f), style = Stroke(0.7.dp.toPx()))
            // Stock block.
            val stockW = size.width * 0.075f
            val stockH = stockW / 0.68f
            drawRoundRect(
                brush = Brush.linearGradient(
                    listOf(palette.pattern.copy(alpha = 0.85f), palette.railStart),
                ),
                topLeft = Offset(center.x - stockW / 2f, center.y - stockH / 2f),
                size = Size(stockW, stockH),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
            )
            drawRoundRect(
                color = palette.accent.copy(alpha = 0.7f),
                topLeft = Offset(center.x - stockW / 2f, center.y - stockH / 2f),
                size = Size(stockW, stockH),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
                style = Stroke(0.6.dp.toPx()),
            )
            // Four seat dots (viewer, right, top, left).
            listOf(
                Offset(0.50f, 0.86f),
                Offset(0.80f, 0.50f),
                Offset(0.50f, 0.16f),
                Offset(0.20f, 0.50f),
            ).forEach { dot ->
                drawCircle(
                    color = palette.accent.copy(alpha = 0.9f),
                    radius = max(1.4.dp.toPx(), size.minDimension * 0.022f),
                    center = Offset(size.width * dot.x, size.height * dot.y),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Seats
// ---------------------------------------------------------------------------

/**
 * Opponent seat plaque. Delegates to the shared [ShelemCinemaSeatFrame] so the
 * lobby, the match and any future portrait layout draw the same arch plaque.
 */
@Composable
fun ShelemOpponentSeat(
    player: ShelemPlayer,
    strings: ShelemStringBundle,
    skin: ShelemDeckSkin,
    isCurrent: Boolean,
    isPartnerOfViewer: Boolean,
    isDeclarer: Boolean,
    isPartner: Boolean,
    bid: Int,
    hasPassed: Boolean,
    tricks: Int,
    capturedPoints: Int = player.capturedCardPoints,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val roleEn: String
    val roleFa: String
    when {
        isPartner -> {
            roleEn = "PARTNER"
            roleFa = "شریک"
        }
        isDeclarer -> {
            roleEn = "DECLARER"
            roleFa = "حاکم"
        }
        isPartnerOfViewer -> {
            roleEn = "PARTNER"
            roleFa = "شریک"
        }
        player.isBot -> {
            roleEn = "BOT"
            roleFa = "ربات"
        }
        else -> {
            roleEn = "HUMAN"
            roleFa = "انسان"
        }
    }
    val tagEn = when {
        isDeclarer -> "DECLARER"
        isPartner -> "PARTNER"
        else -> null
    }
    val tagFa = when {
        isDeclarer -> "حاکم"
        isPartner -> "شریک"
        else -> null
    }
    ShelemCinemaSeatFrame(
        name = player.name,
        roleEn = roleEn,
        roleFa = roleFa,
        avatarId = player.avatarId,
        stats = listOf(
            ShelemCinemaSeatStat(
                value = strings.digits(player.handSize),
                labelEn = "CARDS",
                labelFa = "کارت",
            ),
            ShelemCinemaSeatStat(
                value = strings.digits(capturedPoints),
                labelEn = "PTS",
                labelFa = "امتیاز",
            ),
            ShelemCinemaSeatStat(
                value = strings.digits(tricks),
                labelEn = "TRICKS",
                labelFa = "دست",
            ),
        ),
        modifier = modifier,
        isActive = isCurrent,
        isBot = player.isBot,
        compact = compact,
        isDeclarer = isDeclarer,
        isPartner = isPartner,
        isPassed = hasPassed,
        bid = bid,
        bidText = if (bid > 0) strings.digits(bid) else null,
        isPersian = strings.isPersian,
    )
}

// ---------------------------------------------------------------------------
// Studio: deck tile, table swatch, dialog
// ---------------------------------------------------------------------------

/**
 * Deck plate: always shows the front (A hearts), the back and the court (K
 * hearts) together so both sides are previewed before applying.
 */
@Composable
fun ShelemDeckSkinTile(
    skin: ShelemDeckSkin,
    strings: ShelemStringBundle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = ShelemCosmetics.cardStyle(skin)
    val ace = remember { ShelemDeck.standardCards.first { it.id == "HA" } }
    val king = remember { ShelemDeck.standardCards.first { it.id == "HK" } }
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = modifier
            .width(156.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(ShelemMajlisColor.Tobacco, ShelemMajlisColor.Lacquer),
                ),
            )
            .border(
                width = if (selected) 1.6.dp else 0.8.dp,
                color = if (selected) ShelemMajlisColor.Brass else Color.White.copy(alpha = 0.14f),
                shape = shape,
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "${strings.deckSkinName(skin)}, front and back"
                this.selected = selected
            }
            .padding(7.dp),
    ) {
        Box {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                ShelemCardFace(
                    card = ace,
                    skin = skin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(48.dp),
                    showPointBadge = false,
                )
                ShelemCardBack(skin = skin, modifier = Modifier.width(42.dp))
                ShelemCardFace(
                    card = king,
                    skin = skin,
                    isPersian = strings.isPersian,
                    modifier = Modifier.width(42.dp),
                    showPointBadge = false,
                )
            }
            if (selected) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(15.dp),
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        drawCircle(ShelemMajlisColor.Brass)
                        drawCircle(ShelemMajlisColor.Lacquer, radius = size.minDimension * 0.34f)
                        drawLine(
                            color = ShelemMajlisColor.BrassHi,
                            start = Offset(size.width * 0.3f, size.height * 0.52f),
                            end = Offset(size.width * 0.44f, size.height * 0.66f),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                        drawLine(
                            color = ShelemMajlisColor.BrassHi,
                            start = Offset(size.width * 0.44f, size.height * 0.66f),
                            end = Offset(size.width * 0.72f, size.height * 0.34f),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxWidth()) {
            listOf("FRONT" to 48, "BACK" to 42, "COURT" to 42).forEachIndexed { index, item ->
                Text(
                    text = item.first,
                    modifier = Modifier.width((item.second + if (index < 2) 4 else 0).dp),
                    color = style.back.accent.copy(alpha = 0.75f),
                    style = ShelemMajlisType.leader(
                        style.back.accent.copy(alpha = 0.75f),
                        5.5.sp,
                        0.12.em,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = strings.deckSkinName(skin),
            color = ShelemMajlisColor.Bone,
            fontFamily = ShelemMajlisType.display(strings.isPersian),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = strings.deckSkinBlurb(skin),
            color = ShelemMajlisColor.BoneDim,
            fontFamily = ShelemMajlisType.body(strings.isPersian),
            fontSize = 8.5.sp,
            lineHeight = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Table swatch: portrait stage miniature plus name and blurb. */
@Composable
fun ShelemTableThemeSwatch(
    theme: ShelemTableTheme,
    strings: ShelemStringBundle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = ShelemCosmetics.tablePalette(theme)
    val shape = RoundedCornerShape(6.dp)
    Column(
        modifier = modifier
            .width(150.dp)
            .clip(shape)
            .background(
                if (selected) {
                    palette.pattern.copy(alpha = 0.14f)
                } else {
                    Color.White.copy(alpha = 0.035f)
                },
            )
            .border(
                width = if (selected) 1.6.dp else 0.8.dp,
                color = if (selected) palette.accent else Color.White.copy(alpha = 0.14f),
                shape = shape,
            )
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics {
                contentDescription = "${strings.tableThemeName(theme)}, table theme"
                this.selected = selected
            }
            .padding(7.dp),
    ) {
        ShelemPortraitStageSwatch(
            theme = theme,
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp),
        )
        Spacer(Modifier.height(6.dp))
        // The swatch sits on the parchment studio leaf, not on the dark deck
        // tile: information text must use ink, never Bone/BoneDim (which
        // measure 1.01:1 and 2.17:1 against this parchment).
        Text(
            text = strings.tableThemeName(theme),
            color = ShelemMajlisColor.Ink,
            fontFamily = ShelemMajlisType.body(strings.isPersian),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = strings.tableThemeBlurb(theme),
            color = ShelemMajlisColor.InkSoft,
            fontFamily = ShelemMajlisType.body(strings.isPersian),
            fontSize = 8.5.sp,
            lineHeight = 11.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Theme studio as a parchment leaf: the projection booth preview, both sides
 * of every deck, then the table swatches. Cancel discards, Apply persists.
 * Same public signature as before so lobby and match callers keep compiling.
 */
@Composable
fun ShelemDesignStudioDialog(
    strings: ShelemStringBundle,
    initialDeck: ShelemDeckSkin,
    initialTable: ShelemTableTheme,
    onDismiss: () -> Unit,
    onApply: (ShelemDeckSkin, ShelemTableTheme) -> Unit,
) {
    var deck by remember { mutableStateOf(initialDeck) }
    var table by remember { mutableStateOf(initialTable) }
    val ace = remember { ShelemDeck.standardCards.first { it.id == "HA" } }
    val king = remember { ShelemDeck.standardCards.first { it.id == "HK" } }
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            ShelemMajlisColor.ParchmentHi,
                            ShelemMajlisColor.Parchment,
                            ShelemMajlisColor.ParchmentLo,
                        ),
                    ),
                )
                .border(1.dp, ShelemMajlisColor.BrassRule, RoundedCornerShape(18.dp)),
        ) {
            Canvas(Modifier.matchParentSize()) {
                val inset = 6.dp.toPx()
                drawRoundRect(
                    color = ShelemMajlisColor.Ink.copy(alpha = 0.18f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(14.dp.toPx()),
                    style = Stroke(0.8.dp.toPx()),
                )
            }
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp),
            ) {
                // Booth header: mono leader, bilingual title, close target.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShelemCinemaLamp(active = true, color = ShelemMajlisColor.CueOrange)
                    Spacer(Modifier.width(7.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "THE PROJECTION BOOTH",
                            color = ShelemMajlisColor.InkSoft,
                            style = ShelemMajlisType.leader(
                                ShelemMajlisColor.InkSoft,
                                7.sp,
                                0.18.em,
                                FontWeight.Bold,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = "اتاق نمایش",
                            color = ShelemMajlisColor.Ink,
                            fontFamily = ShelemMajlisType.display(true),
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .clickable(role = Role.Button, onClick = onDismiss)
                            .semantics {
                                contentDescription = strings.close
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.size(14.dp)) {
                            val stroke = 1.4.dp.toPx()
                            drawLine(
                                color = ShelemMajlisColor.InkSoft,
                                start = Offset(0f, 0f),
                                end = Offset(size.width, size.height),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                            drawLine(
                                color = ShelemMajlisColor.InkSoft,
                                start = Offset(size.width, 0f),
                                end = Offset(0f, size.height),
                                strokeWidth = stroke,
                                cap = StrokeCap.Round,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                ShelemCinemaHairline(color = ShelemMajlisColor.BrassRule)
                Spacer(Modifier.height(10.dp))
                // Live stage miniature with the draft table and deck.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ShelemPortraitStageSwatch(
                        theme = table,
                        modifier = Modifier
                            .weight(1f)
                            .height(96.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy((-16).dp)) {
                        ShelemCardFace(
                            card = ace,
                            skin = deck,
                            isPersian = strings.isPersian,
                            modifier = Modifier.width(48.dp),
                            showPointBadge = false,
                        )
                        ShelemCardBack(skin = deck, modifier = Modifier.width(48.dp))
                        ShelemCardFace(
                            card = king,
                            skin = deck,
                            isPersian = strings.isPersian,
                            modifier = Modifier.width(48.dp),
                            showPointBadge = false,
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                StudioSectionLabel(en = "THE DECK", fa = "دسته")
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShelemDeckSkin.entries.forEach { skin ->
                        ShelemDeckSkinTile(
                            skin = skin,
                            strings = strings,
                            selected = skin == deck,
                            onClick = { deck = skin },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                StudioSectionLabel(en = "THE STAGE", fa = "صحنه")
                Spacer(Modifier.height(7.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ShelemTableTheme.entries.forEach { theme ->
                        ShelemTableThemeSwatch(
                            theme = theme,
                            strings = strings,
                            selected = theme == table,
                            onClick = { table = theme },
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                ShelemCinemaHairline(color = ShelemMajlisColor.BrassRule)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ShelemCinemaGhostButton(
                        label = strings.cancel,
                        enabled = true,
                        onClick = onDismiss,
                        width = 88.dp,
                        isPersian = strings.isPersian,
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .width(112.dp)
                            .height(44.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(ShelemMajlisColor.BrassHi, ShelemMajlisColor.Brass),
                                ),
                            )
                            .border(1.dp, ShelemMajlisColor.BrassDeep, RoundedCornerShape(3.dp))
                            .clickable(role = Role.Button) { onApply(deck, table) }
                            .semantics { contentDescription = strings.apply },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = strings.apply,
                            color = ShelemMajlisColor.Ink,
                            fontFamily = ShelemMajlisType.body(strings.isPersian),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StudioSectionLabel(en: String, fa: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = en,
            color = ShelemMajlisColor.InkSoft,
            style = ShelemMajlisType.leader(
                ShelemMajlisColor.InkSoft,
                7.sp,
                0.18.em,
                FontWeight.Bold,
            ),
            maxLines = 1,
        )
        ShelemCinemaDiamond(
            color = ShelemMajlisColor.BrassDeep,
            modifier = Modifier.padding(horizontal = 5.dp),
        )
        Text(
            text = fa,
            color = ShelemMajlisColor.InkSoft,
            fontFamily = ShelemMajlisType.display(true),
            fontSize = 9.sp,
            lineHeight = 11.sp,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------------------
// Small chrome kept for the lobby and the existing match screen
// ---------------------------------------------------------------------------

@Composable
fun ShelemErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(4.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ShelemMajlisColor.Crimson.copy(alpha = 0.96f))
            .border(0.8.dp, ShelemMajlisColor.BrassHi.copy(alpha = 0.5f), shape)
            .padding(start = 12.dp, end = 2.dp, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            color = ShelemMajlisColor.ParchmentHi,
            fontSize = 10.sp,
            lineHeight = 14.sp,
            modifier = Modifier.weight(1f),
            fontFamily = ShelemCosmetics.bodyFont(LocalAppStrings.current.isPersian),
        )
        Box(
            modifier = Modifier
                .size(44.dp)
                .clickable(role = Role.Button, onClick = onDismiss)
                .semantics { contentDescription = "Dismiss" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(12.dp)) {
                val stroke = 1.2.dp.toPx()
                drawLine(
                    color = ShelemMajlisColor.ParchmentHi.copy(alpha = 0.8f),
                    start = Offset(0f, 0f),
                    end = Offset(size.width, size.height),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = ShelemMajlisColor.ParchmentHi.copy(alpha = 0.8f),
                    start = Offset(size.width, 0f),
                    end = Offset(0f, size.height),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}

@Composable
fun ShelemTableHeaderChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = ShelemMajlisColor.BrassHi,
    onClick: (() -> Unit)? = null,
) {
    val isPersian = LocalAppStrings.current.isPersian
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(3.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .background(ShelemMajlisColor.Lacquer.copy(alpha = 0.78f))
            .border(0.8.dp, ShelemMajlisColor.Hairline, RoundedCornerShape(3.dp))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            color = ShelemMajlisColor.BoneDim,
            style = ShelemMajlisType.leader(ShelemMajlisColor.BoneDim, 7.sp, 0.14.em),
            maxLines = 1,
        )
        Text(
            text = value,
            color = accent,
            fontFamily = ShelemMajlisType.body(isPersian),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
        )
    }
}

@Composable
fun ShelemMiniScoreRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = ShelemMajlisColor.BrassHi,
) {
    val isPersian = LocalAppStrings.current.isPersian
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            color = ShelemMajlisColor.BoneDim,
            fontFamily = ShelemMajlisType.body(isPersian),
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            color = accent,
            fontFamily = ShelemMajlisType.display(false),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}
