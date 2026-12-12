package com.example.games.mars.ui.components

import com.example.core.theme.MarsPalette
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.theme.MarsTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Maps any Terraforming Mars project card to its authentic thematic sci-fi card illustration artwork.
 */
@DrawableRes
fun cardArtworkRes(card: MarsCardSpec): Int = when {
    MarsTag.PLANT in card.tags ||
        MarsTag.ANIMAL in card.tags ||
        MarsTag.MICROBE in card.tags ||
        card.oceanCount > 0 ||
        card.placeTile == MarsTileType.GREENERY ||
        card.placeTile == MarsTileType.NATURAL_PRESERVE ||
        card.placeTile == MarsTileType.ECOLOGICAL_ZONE -> R.drawable.img_mars_card_bio
    MarsTag.SPACE in card.tags ||
        MarsTag.JOVIAN in card.tags ||
        MarsTag.EVENT in card.tags ||
        MarsTag.SCIENCE in card.tags ||
        MarsTag.EARTH in card.tags -> R.drawable.img_mars_card_space
    else -> R.drawable.img_mars_card_industry
}

private val OctagonCoinShape = GenericShape { size, _ ->
    val w = size.width
    val h = size.height
    val c = minOf(w, h) * 0.24f
    moveTo(c, 0f)
    lineTo(w - c, 0f)
    lineTo(w, c)
    lineTo(w, h - c)
    lineTo(w - c, h)
    lineTo(c, h)
    lineTo(0f, h - c)
    lineTo(0f, c)
    close()
}

/**
 * Official Terraforming Mars Top-Left Octagonal Metallic Gold M€ Cost Coin Plate.
 * Mirrors the beveled octagonal yellow cost coin on physical Terraforming Mars project cards.
 */
@Composable
fun MarsOfficialCostBadge(
    cost: Int,
    isDiscounted: Boolean = false,
    size: Dp = 29.dp,
    modifier: Modifier = Modifier,
) {
    val bgBrush = if (isDiscounted) {
        Brush.linearGradient(listOf(MarsPalette.Emerald_FF74F0A0, MarsPalette.Emerald_FF28A857, MarsPalette.Emerald_FF1A7A3D))
    } else {
        Brush.linearGradient(listOf(MarsPalette.Gold_FFFFEA70, MarsPalette.Gold_FFF3B729, MarsPalette.Amber_FFC98610))
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(OctagonCoinShape)
            .background(MarsPalette.Amber_FF1A1005)
            .padding(1.5.dp)
            .clip(OctagonCoinShape)
            .background(bgBrush)
            .border(0.9.dp, Color.White.copy(alpha = 0.55f), OctagonCoinShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "$cost",
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = if (size >= 30.dp) 13.sp else 11.5.sp,
            fontWeight = FontWeight.Black,
            color = MarsPalette.Amber_FF140A02,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Official Terraforming Mars Bottom-Right Round Mars-Globe Victory Point Medallion.
 * Mirrors the iconic orange-red Mars sphere framed by a golden-bronze ring with bold VP text.
 */
@Composable
fun MarsOfficialVpMedallion(
    vpText: String,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    if (vpText.isEmpty()) return
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(MarsPalette.Amber_FFEB7B36, MarsPalette.Crimson_FFB54118, MarsPalette.Mahogany_FF6B2109),
                ),
            )
            .border(
                width = if (compact) 1.5.dp else 1.8.dp,
                brush = Brush.linearGradient(listOf(MarsPalette.Gold_FFFFE07D, MarsPalette.Amber_FFC98324, MarsPalette.Amber_FF703B0E)),
                shape = RoundedCornerShape(999.dp),
            )
            .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 2.dp else 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = vpText,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = if (compact) 9.sp else 10.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Official Terraforming Mars circular Tag Medallion rendered with authentic tabletop vector artwork:
 * Building (brown factory with windows), Space (black 8-pt gold starburst), Science (white 3-orbit atom),
 * Power (purple white bolt), Earth (blue-green globe), Jovian (banded Jupiter + Great Red Spot),
 * Plant (emerald leaf w/ vein), Microbe (lime cells), Animal (forest green 4-toe pawprint),
 * City (steel-gray domed skyline), Event (vivid orange downward arrow).
 */
@Composable
fun MarsOfficialTagMedallion(
    tag: MarsTag,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer metallic dark bezel
        drawCircle(color = MarsPalette.Navy_FF14161A, radius = r, center = c)

        val innerR = r * 0.88f
        when (tag) {
            MarsTag.BUILDING -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Amber_FFB87440, MarsPalette.Amber_FF6E3B18), center = Offset(c.x - innerR * 0.25f, c.y - innerR * 0.25f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Classic dark stepped industrial factory/tower silhouette
                val b = Path().apply {
                    moveTo(c.x - innerR * 0.56f, c.y + innerR * 0.48f)
                    lineTo(c.x - innerR * 0.56f, c.y - innerR * 0.08f)
                    lineTo(c.x - innerR * 0.20f, c.y - innerR * 0.08f)
                    lineTo(c.x - innerR * 0.20f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.24f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.24f, c.y - innerR * 0.16f)
                    lineTo(c.x + innerR * 0.54f, c.y - innerR * 0.16f)
                    lineTo(c.x + innerR * 0.54f, c.y + innerR * 0.48f)
                    close()
                }
                drawPath(b, color = MarsPalette.Amber_FF281508)
                // Subtle lit building windows
                val winColor = MarsPalette.Amber_FFD99A64
                drawRect(winColor, Offset(c.x - innerR * 0.08f, c.y - innerR * 0.34f), Size(innerR * 0.20f, innerR * 0.13f))
                drawRect(winColor, Offset(c.x - innerR * 0.08f, c.y - innerR * 0.10f), Size(innerR * 0.20f, innerR * 0.13f))
                drawRect(winColor, Offset(c.x - innerR * 0.44f, c.y + innerR * 0.08f), Size(innerR * 0.16f, innerR * 0.14f))
                drawRect(winColor, Offset(c.x + innerR * 0.30f, c.y + innerR * 0.04f), Size(innerR * 0.15f, innerR * 0.14f))
            }

            MarsTag.SPACE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Navy_FF232732, MarsPalette.Navy_FF090B0E), center = c, radius = innerR),
                    radius = innerR,
                    center = c,
                )
                drawStarPath(center = c, outerR = innerR * 0.76f, innerR = innerR * 0.28f, points = 8, color = MarsPalette.Gold_FFFFD447)
            }

            MarsTag.SCIENCE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Ivory_FFFFFFFF, MarsPalette.Ivory_FFDCE3EC), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                val orbitStroke = Stroke(width = (innerR * 0.12f).coerceAtLeast(1f))
                listOf(0f, 60f, 120f).forEach { angle ->
                    rotate(degrees = angle, pivot = c) {
                        drawOval(
                            color = MarsPalette.Navy_FF14181F,
                            topLeft = Offset(c.x - innerR * 0.68f, c.y - innerR * 0.25f),
                            size = Size(innerR * 1.36f, innerR * 0.50f),
                            style = orbitStroke,
                        )
                    }
                }
                drawCircle(color = MarsPalette.Navy_FF14181F, radius = innerR * 0.16f, center = c)
            }

            MarsTag.POWER -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Plum_FFA64EE6, MarsPalette.Plum_FF631E99), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawLightningPath(c, innerR * 0.72f, Color.White)
            }

            MarsTag.EARTH -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Cobalt_FF3E9BF0, MarsPalette.Cobalt_FF125296), center = Offset(c.x - innerR * 0.25f, c.y - innerR * 0.25f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawCircle(color = MarsPalette.Emerald_FF42B560, radius = innerR * 0.34f, center = Offset(c.x - innerR * 0.26f, c.y - innerR * 0.18f))
                drawCircle(color = MarsPalette.Emerald_FF3DA657, radius = innerR * 0.28f, center = Offset(c.x + innerR * 0.28f, c.y + innerR * 0.12f))
                drawCircle(color = MarsPalette.Emerald_FF4CC46A, radius = innerR * 0.18f, center = Offset(c.x - innerR * 0.12f, c.y + innerR * 0.34f))
            }

            MarsTag.JOVIAN -> {
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(MarsPalette.Amber_FFD69A52, MarsPalette.Sepia_FFF3D4A0, MarsPalette.Amber_FFC46D35, MarsPalette.Sepia_FFEAC082, MarsPalette.Amber_FF9C5428),
                        startY = c.y - innerR,
                        endY = c.y + innerR,
                    ),
                    radius = innerR,
                    center = c,
                )
                drawOval(
                    color = MarsPalette.Crimson_FFB54124,
                    topLeft = Offset(c.x + innerR * 0.05f, c.y + innerR * 0.08f),
                    size = Size(innerR * 0.44f, innerR * 0.26f),
                )
            }

            MarsTag.PLANT -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Emerald_FF53C968, MarsPalette.Emerald_FF257A36), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawLeafPath(c, innerR * 0.66f, MarsPalette.Jade_FF0C3B16, MarsPalette.Emerald_FF6FE684)
            }

            MarsTag.MICROBE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Emerald_FFB5E34F, MarsPalette.Emerald_FF6B9E24), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                val ring = Stroke(width = (innerR * 0.11f).coerceAtLeast(1f))
                drawCircle(color = MarsPalette.Jade_FF233B0B, radius = innerR * 0.34f, center = Offset(c.x - innerR * 0.18f, c.y - innerR * 0.12f), style = ring)
                drawCircle(color = MarsPalette.Jade_FF233B0B, radius = innerR * 0.12f, center = Offset(c.x - innerR * 0.18f, c.y - innerR * 0.12f))
                drawCircle(color = MarsPalette.Jade_FF233B0B, radius = innerR * 0.24f, center = Offset(c.x + innerR * 0.26f, c.y + innerR * 0.20f), style = ring)
                drawCircle(color = MarsPalette.Jade_FF233B0B, radius = innerR * 0.12f, center = Offset(c.x + innerR * 0.22f, c.y - innerR * 0.32f))
            }

            MarsTag.ANIMAL -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Emerald_FF33A363, MarsPalette.Jade_FF145932), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Authentic 4-toe + pad paw print
                val paw = MarsPalette.Jade_FF0A2B18
                drawOval(color = paw, topLeft = Offset(c.x - innerR * 0.34f, c.y + innerR * 0.02f), size = Size(innerR * 0.68f, innerR * 0.46f))
                drawCircle(color = paw, radius = innerR * 0.13f, center = Offset(c.x - innerR * 0.42f, c.y - innerR * 0.12f))
                drawCircle(color = paw, radius = innerR * 0.14f, center = Offset(c.x - innerR * 0.16f, c.y - innerR * 0.34f))
                drawCircle(color = paw, radius = innerR * 0.14f, center = Offset(c.x + innerR * 0.16f, c.y - innerR * 0.34f))
                drawCircle(color = paw, radius = innerR * 0.13f, center = Offset(c.x + innerR * 0.42f, c.y - innerR * 0.12f))
            }

            MarsTag.CITY -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Stone_FFB8C4D1, MarsPalette.Cobalt_FF5D6978), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawArc(
                    color = MarsPalette.Navy_FF202830,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(c.x - innerR * 0.58f, c.y - innerR * 0.40f),
                    size = Size(innerR * 1.16f, innerR * 0.88f),
                )
                drawRect(
                    color = MarsPalette.Ivory_FFE6EEF7,
                    topLeft = Offset(c.x - innerR * 0.24f, c.y - innerR * 0.20f),
                    size = Size(innerR * 0.18f, innerR * 0.44f),
                )
                drawRect(
                    color = MarsPalette.Ivory_FFE6EEF7,
                    topLeft = Offset(c.x + innerR * 0.04f, c.y - innerR * 0.32f),
                    size = Size(innerR * 0.20f, innerR * 0.56f),
                )
            }

            MarsTag.EVENT -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Amber_FFF58242, MarsPalette.Crimson_FFC2461A), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                val arrow = Path().apply {
                    moveTo(c.x - innerR * 0.20f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.20f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.20f, c.y + innerR * 0.04f)
                    lineTo(c.x + innerR * 0.48f, c.y + innerR * 0.04f)
                    lineTo(c.x, c.y + innerR * 0.56f)
                    lineTo(c.x - innerR * 0.48f, c.y + innerR * 0.04f)
                    lineTo(c.x - innerR * 0.20f, c.y + innerR * 0.04f)
                    close()
                }
                drawPath(arrow, color = MarsPalette.Amber_FF281207)
            }

            MarsTag.WILD -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(MarsPalette.Teal_FF4CCBB8, MarsPalette.Teal_FF1E7B73), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawStarPath(center = c, outerR = innerR * 0.68f, innerR = innerR * 0.34f, points = 4, color = MarsPalette.Ivory_FFF6EFE0)
            }
        }

        // Crisp white inner gloss ring
        drawCircle(
            color = Color.White.copy(alpha = 0.38f),
            radius = innerR * 0.96f,
            center = c,
            style = Stroke(width = (r * 0.08f).coerceAtLeast(0.8f)),
        )
    }
}

/**
 * Official Terraforming Mars Square Resource Cube Icon:
 * - M€: Beveled metallic golden-yellow coin square with bold value or "M€"
 * - Steel: Warm copper-brown square with authentic diagonal dark sledgehammer
 * - Titanium: Pitch-black square with bright gold 8-point starburst
 * - Plants: Lush green square with dark-green leaf & pale vein
 * - Energy: Deep royal-purple square with crisp white lightning bolt
 * - Heat: Vivid red-orange square with 3 wavy rising heat flame-arrows
 */
@Composable
fun MarsOfficialResourceCube(
    type: MarsResourceType,
    size: Dp = 22.dp,
    mcNumberOverride: Int? = null,
    modifier: Modifier = Modifier,
) {
    if (type == MarsResourceType.MC) {
        Box(
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(4.dp))
                .background(
                    Brush.linearGradient(listOf(MarsPalette.Gold_FFFFE666, MarsPalette.Amber_FFEBA91E, MarsPalette.Amber_FFC8830F)),
                )
                .border(1.3.dp, MarsPalette.Amber_FF241606, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = mcNumberOverride?.toString() ?: "M€",
                fontFamily = MarsTokens.telemetryMonoFont(),
                fontSize = if (size >= 24.dp) 10.sp else 8.sp,
                fontWeight = FontWeight.Black,
                color = MarsPalette.Amber_FF1A1004,
                maxLines = 1,
                softWrap = false,
            )
        }
        return
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(4.dp)),
    ) {
        val w = this.size.width
        val h = this.size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) / 2f

        val bgBrush = when (type) {
            MarsResourceType.STEEL -> Brush.linearGradient(listOf(MarsPalette.Amber_FFB57242, MarsPalette.Amber_FF6B3B1A))
            MarsResourceType.TITANIUM -> Brush.linearGradient(listOf(MarsPalette.Navy_FF262B36, MarsPalette.Navy_FF0A0C11))
            MarsResourceType.PLANTS -> Brush.linearGradient(listOf(MarsPalette.Emerald_FF4EC964, MarsPalette.Emerald_FF207330))
            MarsResourceType.ENERGY -> Brush.linearGradient(listOf(MarsPalette.Plum_FFA24DE6, MarsPalette.Plum_FF5A1D91))
            MarsResourceType.HEAT -> Brush.linearGradient(listOf(MarsPalette.Crimson_FFFF6B35, MarsPalette.Crimson_FFB52612))
            MarsResourceType.MC -> Brush.linearGradient(listOf(MarsPalette.Gold_FFFFDE59, MarsPalette.Amber_FFE3A820))
        }
        drawRoundRect(brush = bgBrush, cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(
            color = MarsPalette.Amber_FF1A120A,
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.3.dp.toPx()),
        )

        when (type) {
            MarsResourceType.STEEL -> {
                // Authentic board-game diagonal dark sledgehammer
                rotate(degrees = -35f, pivot = c) {
                    drawRoundRect(
                        color = MarsPalette.Amber_FF261206,
                        topLeft = Offset(c.x - r * 0.48f, c.y - r * 0.46f),
                        size = Size(r * 0.96f, r * 0.34f),
                        cornerRadius = CornerRadius(1.5f, 1.5f),
                    )
                    drawRoundRect(
                        color = MarsPalette.Amber_FF261206,
                        topLeft = Offset(c.x - r * 0.13f, c.y - r * 0.14f),
                        size = Size(r * 0.26f, r * 0.72f),
                        cornerRadius = CornerRadius(1.2f, 1.2f),
                    )
                }
            }
            MarsResourceType.TITANIUM -> {
                drawStarPath(c, outerR = r * 0.72f, innerR = r * 0.26f, points = 8, color = MarsPalette.Gold_FFFFD447)
            }
            MarsResourceType.PLANTS -> {
                drawLeafPath(c, r * 0.64f, MarsPalette.Jade_FF0C3815, MarsPalette.Emerald_FF6CE382)
            }
            MarsResourceType.ENERGY -> {
                drawLightningPath(c, r * 0.68f, Color.White)
            }
            MarsResourceType.HEAT -> {
                // Three classic rising thermal waves with arrowheads
                val sw = (r * 0.14f).coerceAtLeast(1.3f)
                listOf(-0.38f, 0f, 0.38f).forEach { xOff ->
                    val x = c.x + r * xOff
                    val p = Path().apply {
                        moveTo(x, c.y + r * 0.50f)
                        quadraticBezierTo(x - r * 0.16f, c.y + r * 0.14f, x, c.y - r * 0.02f)
                        quadraticBezierTo(x + r * 0.16f, c.y - r * 0.24f, x, c.y - r * 0.44f)
                    }
                    drawPath(p, color = MarsPalette.Gold_FFFFE46B, style = Stroke(width = sw, cap = StrokeCap.Round))
                    // Tiny upward arrowhead tip
                    val tip = Path().apply {
                        moveTo(x, c.y - r * 0.58f)
                        lineTo(x + r * 0.15f, c.y - r * 0.34f)
                        lineTo(x - r * 0.15f, c.y - r * 0.34f)
                        close()
                    }
                    drawPath(tip, color = MarsPalette.Gold_FFFFE46B)
                }
            }
            MarsResourceType.MC -> Unit
        }
    }
}

/**
 * Official Brown-Bordered Terraforming Mars Production Box.
 * Wraps any production delta visually just like the real tabletop cards & player boards!
 */
@Composable
fun MarsBoardProductionBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MarsPalette.Amber_FF7B4B27,
        border = BorderStroke(1.3.dp, MarsPalette.Amber_FF3E220D),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(1.5.dp)
                .border(0.8.dp, MarsPalette.Amber_FFC48A56.copy(alpha = 0.75f), RoundedCornerShape(4.5.dp))
                .padding(horizontal = 5.dp, vertical = 3.dp),
        ) {
            content()
        }
    }
}

/**
 * Official Terraforming Mars Mini Parameter / Tile Badges (Ocean hex, Greenery hex, City hex, Special hex).
 */
@Composable
fun MarsMiniHexTileIcon(
    tileType: MarsTileType,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension * 0.47f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val hex = Path().apply {
            for (i in 0..5) {
                val a = PI / 180.0 * (60.0 * i - 30.0)
                val x = c.x + r * cos(a).toFloat()
                val y = c.y + r * sin(a).toFloat()
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        val fill = when (tileType) {
            MarsTileType.OCEAN -> MarsPalette.Cobalt_FF289DE0
            MarsTileType.GREENERY -> MarsPalette.Emerald_FF32A852
            MarsTileType.CITY, MarsTileType.CAPITAL -> MarsPalette.Cobalt_FF96A4B3
            else -> MarsPalette.Amber_FFC87A3B
        }
        drawPath(hex, color = fill)
        drawPath(hex, color = MarsPalette.Sepia_FF1A1614, style = Stroke(width = 1.2.dp.toPx()))
        when (tileType) {
            MarsTileType.OCEAN -> {
                drawLine(Color.White.copy(alpha = 0.85f), Offset(c.x - r * 0.42f, c.y - r * 0.1f), Offset(c.x + r * 0.42f, c.y - r * 0.1f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.65f), Offset(c.x - r * 0.30f, c.y + r * 0.22f), Offset(c.x + r * 0.30f, c.y + r * 0.22f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
            MarsTileType.GREENERY -> {
                drawLeafPath(c, r * 0.56f, MarsPalette.Jade_FF0E3D19, MarsPalette.Emerald_FF6CE382)
            }
            MarsTileType.CITY, MarsTileType.CAPITAL -> {
                drawCircle(color = MarsPalette.Navy_FF222933, radius = r * 0.40f, center = c)
                drawCircle(color = Color.White, radius = r * 0.22f, center = c)
            }
            else -> {
                drawCircle(color = MarsPalette.Gold_FFFFD873, radius = r * 0.32f, center = c)
            }
        }
    }
}

@Composable
fun MarsThermometerIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width * 0.45f
        val h = this.size.height
        val stemW = this.size.width * 0.28f
        drawRoundRect(
            color = MarsPalette.Mahogany_FF231814,
            topLeft = Offset(cx - stemW / 2f - 1f, h * 0.06f),
            size = Size(stemW + 2f, h * 0.64f),
            cornerRadius = CornerRadius(stemW, stemW),
        )
        drawCircle(color = MarsPalette.Mahogany_FF231814, radius = this.size.width * 0.27f, center = Offset(cx, h * 0.76f))
        drawRoundRect(
            color = MarsPalette.Ivory_FFEBF1F7,
            topLeft = Offset(cx - stemW / 2f, h * 0.10f),
            size = Size(stemW, h * 0.56f),
            cornerRadius = CornerRadius(stemW, stemW),
        )
        drawRect(
            color = MarsPalette.Crimson_FFE84225,
            topLeft = Offset(cx - stemW * 0.34f, h * 0.34f),
            size = Size(stemW * 0.68f, h * 0.36f),
        )
        drawCircle(color = MarsPalette.Crimson_FFE84225, radius = this.size.width * 0.20f, center = Offset(cx, h * 0.76f))
        // Authentic side degree scale tick marks
        val tickX1 = cx + stemW * 0.70f
        val tickX2 = cx + stemW * 1.25f
        listOf(0.18f, 0.34f, 0.50f).forEach { yFrac ->
            drawLine(
                color = MarsPalette.Sepia_FFFFD6A8,
                start = Offset(tickX1, h * yFrac),
                end = Offset(tickX2, h * yFrac),
                strokeWidth = 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MarsOxygenBadgeIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MarsPalette.Gold_FFFFEB59)
            .border(1.5.dp, MarsPalette.Crimson_FFD93B26, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "O₂",
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = if (size >= 20.dp) 8.sp else 7.sp,
            fontWeight = FontWeight.Black,
            color = MarsPalette.Amber_FF1A120A,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
fun MarsTrGlobeIcon(size: Dp = 20.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(listOf(MarsPalette.Amber_FFF0743A, MarsPalette.Crimson_FFB33818, MarsPalette.Mahogany_FF6B1E0B)),
            )
            .border(
                width = 1.6.dp,
                brush = Brush.sweepGradient(listOf(MarsTokens.TrAmber, MarsTokens.OxygenEmerald, MarsTokens.TrAmber)),
                shape = CircleShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "TR",
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = if (size >= 22.dp) 8.sp else 7.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Generates an authentic thematic Martian flavor/story quote for any project card
 * (just like the famous bottom-of-card italicized quotes on physical Terraforming Mars cards!).
 */
fun cardStoryQuote(cardId: String, tags: List<MarsTag>, isPersian: Boolean): String {
    val quotesEn = when {
        MarsTag.SPACE in tags -> listOf(
            "\"Gravity is merely a negotiation between thrust and ambition.\"",
            "\"From orbital tugs to red-dust horizons, the sky is our highway.\"",
            "\"Every trajectory brings Mars one kilometer closer to home.\"",
        )
        MarsTag.PLANT in tags || MarsTag.ANIMAL in tags -> listOf(
            "\"Where lichen takes root today, cedar forests will stand tomorrow.\"",
            "\"Life does not wait for perfection — it builds its own climate.\"",
            "\"First green shoots against iron regolith: Mars breathes.\"",
        )
        MarsTag.CITY in tags -> listOf(
            "\"Under pressurized glass domes, a new generation looks up at two moons.\"",
            "\"What began as a mining outpost now glows like a jewel at dusk.\"",
            "\"Streets paved over ancient lava tubes — humanity is here to stay.\"",
        )
        MarsTag.SCIENCE in tags -> listOf(
            "\"Peer-reviewed on Earth, field-tested across the Tharsis plateau.\"",
            "\"Data turns a hostile desert into a solvable engineering problem.\"",
            "\"Breakthroughs rarely happen inside comfort zones.\"",
        )
        MarsTag.POWER in tags -> listOf(
            "\"Megawatts hum beneath the frost; every dome stays warm tonight.\"",
            "\"Power is the heartbeat of every Martian colony.\"",
            "\"Capture the sun, tap the core, light the red frontier.\"",
        )
        MarsTag.MICROBE in tags -> listOf(
            "\"Billions of microscopic pioneers, working silently round the clock.\"",
            "\"Small enough to ride a dust storm, strong enough to rewrite an atmosphere.\"",
            "\"Engineered in orbit, unleashed upon the Martian soil.\"",
        )
        MarsTag.JOVIAN in tags -> listOf(
            "\"Out beyond the belt, Jupiter's moons fuel the inner-system boom.\"",
            "\"Deep-space logistics pay dividends across every generation.\"",
            "\"Ice from Europa, rare alloys from Ganymede — Mars awaits.\"",
        )
        else -> listOf(
            "\"Built to endure dust storms, radiation, and decades of expansion.\"",
            "\"The megacorporations signed the charter; the engineers built a world.\"",
            "\"One contract at a time, the Red Planet turns blue and green.\"",
        )
    }
    val quotesFa = when {
        MarsTag.SPACE in tags -> listOf(
            "«گرانش تنها یک معامله میان رانش و اراده است.»",
            "«از مدار تا افق سرخ، آسمان بزرگراه ماست.»",
        )
        MarsTag.PLANT in tags || MarsTag.ANIMAL in tags -> listOf(
            "«جایی که امروز گلسنگ می‌روید، فردا جنگل خواهد رویید.»",
            "«نخستین جوانه‌های سبز بر خاک آهنین؛ مریخ نفس می‌کشد.»",
        )
        MarsTag.CITY in tags -> listOf(
            "«زیر گنبدهای شیشه‌ای، نسلی نو به دو قمر آسمان می‌نگرد.»",
            "«آغازش یک پایگاه معدن بود و اکنون جواهر دشت تارسیس است.»",
        )
        MarsTag.SCIENCE in tags -> listOf(
            "«علم بیابانی خشن را به مسئله‌ای حل‌شدنی بدل می‌کند.»",
            "«کشف‌های بزرگ در تارسیس آزمایش می‌شوند.»",
        )
        else -> listOf(
            "«ساخته‌شده برای دوام در طوفان‌های گردوغبار و نسل‌های آینده.»",
            "«قرارداد به قرارداد، سیاره سرخ آبی و سبز می‌شود.»",
        )
    }
    val pool = if (isPersian) quotesFa else quotesEn
    val idx = (cardId.hashCode().let { if (it < 0) -it else it }) % pool.size
    return pool[idx]
}

// --- Shared Canvas Vector Helpers ---

private fun DrawScope.drawStarPath(center: Offset, outerR: Float, innerR: Float, points: Int, color: Color) {
    val path = Path()
    for (i in 0 until points * 2) {
        val radius = if (i % 2 == 0) outerR else innerR
        val angle = (PI / points) * i - PI / 2.0
        val x = center.x + radius * cos(angle).toFloat()
        val y = center.y + radius * sin(angle).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawLightningPath(c: Offset, r: Float, color: Color) {
    val bolt = Path().apply {
        moveTo(c.x + r * 0.14f, c.y - r * 0.92f)
        lineTo(c.x - r * 0.46f, c.y + r * 0.08f)
        lineTo(c.x - r * 0.02f, c.y + r * 0.08f)
        lineTo(c.x - r * 0.18f, c.y + r * 0.92f)
        lineTo(c.x + r * 0.48f, c.y - r * 0.12f)
        lineTo(c.x + r * 0.04f, c.y - r * 0.12f)
        close()
    }
    drawPath(bolt, color = color)
}

private fun DrawScope.drawLeafPath(c: Offset, r: Float, color: Color, veinColor: Color) {
    val leaf = Path().apply {
        moveTo(c.x, c.y - r * 0.85f)
        quadraticBezierTo(c.x + r * 0.82f, c.y - r * 0.18f, c.x, c.y + r * 0.65f)
        quadraticBezierTo(c.x - r * 0.82f, c.y - r * 0.18f, c.x, c.y - r * 0.85f)
        close()
    }
    drawPath(leaf, color = color)
    drawLine(
        color = veinColor.copy(alpha = 0.7f),
        start = Offset(c.x, c.y - r * 0.50f),
        end = Offset(c.x, c.y + r * 0.46f),
        strokeWidth = (r * 0.13f).coerceAtLeast(0.9f),
        cap = StrokeCap.Round,
    )
    drawLine(
        color = color,
        start = Offset(c.x, c.y + r * 0.48f),
        end = Offset(c.x, c.y + r * 0.88f),
        strokeWidth = (r * 0.22f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )
}
