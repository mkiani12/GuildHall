package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.theme.MarsTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Official Terraforming Mars circular Tag Medallion rendered with authentic tabletop vector artwork:
 * Building (brown factory), Space (black gold-star), Science (white atom), Power (purple bolt),
 * Earth (blue-green globe), Jovian (banded Jupiter), Plant (green leaf), Microbe (lime cells),
 * Animal (green paw), City (gray dome skyline), Event (orange down-arrow).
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
        drawCircle(color = Color(0xFF14161A), radius = r, center = c)

        val innerR = r * 0.88f
        when (tag) {
            MarsTag.BUILDING -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFAF6B3A), Color(0xFF703E1B)), center = Offset(c.x - innerR * 0.25f, c.y - innerR * 0.25f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Dark industrial building silhouette
                val b = Path().apply {
                    moveTo(c.x - innerR * 0.52f, c.y + innerR * 0.45f)
                    lineTo(c.x - innerR * 0.52f, c.y - innerR * 0.12f)
                    lineTo(c.x - innerR * 0.16f, c.y - innerR * 0.12f)
                    lineTo(c.x - innerR * 0.16f, c.y - innerR * 0.48f)
                    lineTo(c.x + innerR * 0.26f, c.y - innerR * 0.48f)
                    lineTo(c.x + innerR * 0.26f, c.y - innerR * 0.04f)
                    lineTo(c.x + innerR * 0.52f, c.y - innerR * 0.04f)
                    lineTo(c.x + innerR * 0.52f, c.y + innerR * 0.45f)
                    close()
                }
                drawPath(b, color = Color(0xFF281609))
            }

            MarsTag.SPACE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF232732), Color(0xFF0A0C10)), center = c, radius = innerR),
                    radius = innerR,
                    center = c,
                )
                drawStarPath(center = c, outerR = innerR * 0.72f, innerR = innerR * 0.28f, points = 8, color = Color(0xFFFAD048))
            }

            MarsTag.SCIENCE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFDCE3EC)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                val orbitStroke = Stroke(width = (innerR * 0.12f).coerceAtLeast(1f))
                listOf(0f, 60f, 120f).forEach { angle ->
                    rotate(degrees = angle, pivot = c) {
                        drawOval(
                            color = Color(0xFF161A20),
                            topLeft = Offset(c.x - innerR * 0.66f, c.y - innerR * 0.25f),
                            size = Size(innerR * 1.32f, innerR * 0.50f),
                            style = orbitStroke,
                        )
                    }
                }
                drawCircle(color = Color(0xFF161A20), radius = innerR * 0.16f, center = c)
            }

            MarsTag.POWER -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFA24DE0), Color(0xFF67239C)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawLightningPath(c, innerR * 0.70f, Color.White)
            }

            MarsTag.EARTH -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF3E9BF0), Color(0xFF125296)), center = Offset(c.x - innerR * 0.25f, c.y - innerR * 0.25f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Stylized continents
                drawCircle(color = Color(0xFF42B560), radius = innerR * 0.32f, center = Offset(c.x - innerR * 0.26f, c.y - innerR * 0.18f))
                drawCircle(color = Color(0xFF3DA657), radius = innerR * 0.28f, center = Offset(c.x + innerR * 0.28f, c.y + innerR * 0.12f))
                drawCircle(color = Color(0xFF4CC46A), radius = innerR * 0.18f, center = Offset(c.x - innerR * 0.12f, c.y + innerR * 0.34f))
            }

            MarsTag.JOVIAN -> {
                drawCircle(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFD69A52), Color(0xFFF3D4A0), Color(0xFFC46D35), Color(0xFFEAC082), Color(0xFF9C5428)),
                        startY = c.y - innerR,
                        endY = c.y + innerR,
                    ),
                    radius = innerR,
                    center = c,
                )
                // Jupiter Great Red Spot
                drawOval(
                    color = Color(0xFFB54124),
                    topLeft = Offset(c.x + innerR * 0.05f, c.y + innerR * 0.08f),
                    size = Size(innerR * 0.44f, innerR * 0.26f),
                )
            }

            MarsTag.PLANT -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF53C968), Color(0xFF257A36)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                drawLeafPath(c, innerR * 0.65f, Color(0xFF0E3D19))
            }

            MarsTag.MICROBE -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFB5E34F), Color(0xFF6B9E24)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                val ring = Stroke(width = (innerR * 0.11f).coerceAtLeast(1f))
                drawCircle(color = Color(0xFF233B0B), radius = innerR * 0.34f, center = Offset(c.x - innerR * 0.18f, c.y - innerR * 0.12f), style = ring)
                drawCircle(color = Color(0xFF233B0B), radius = innerR * 0.24f, center = Offset(c.x + innerR * 0.26f, c.y + innerR * 0.20f), style = ring)
                drawCircle(color = Color(0xFF233B0B), radius = innerR * 0.12f, center = Offset(c.x + innerR * 0.22f, c.y - innerR * 0.32f))
            }

            MarsTag.ANIMAL -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF33A363), Color(0xFF145932)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Classic dark paw print
                val paw = Color(0xFF0A2B18)
                drawOval(color = paw, topLeft = Offset(c.x - innerR * 0.34f, c.y - innerR * 0.02f), size = Size(innerR * 0.68f, innerR * 0.48f))
                drawCircle(color = paw, radius = innerR * 0.15f, center = Offset(c.x - innerR * 0.34f, c.y - innerR * 0.22f))
                drawCircle(color = paw, radius = innerR * 0.16f, center = Offset(c.x, c.y - innerR * 0.36f))
                drawCircle(color = paw, radius = innerR * 0.15f, center = Offset(c.x + innerR * 0.34f, c.y - innerR * 0.22f))
            }

            MarsTag.CITY -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFB5C0CC), Color(0xFF606C7A)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Domed city skyline
                drawArc(
                    color = Color(0xFF232B33),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(c.x - innerR * 0.56f, c.y - innerR * 0.42f),
                    size = Size(innerR * 1.12f, innerR * 0.88f),
                )
                drawRect(
                    color = Color(0xFFE6EEF7),
                    topLeft = Offset(c.x - innerR * 0.22f, c.y - innerR * 0.22f),
                    size = Size(innerR * 0.18f, innerR * 0.44f),
                )
                drawRect(
                    color = Color(0xFFE6EEF7),
                    topLeft = Offset(c.x + innerR * 0.04f, c.y - innerR * 0.32f),
                    size = Size(innerR * 0.20f, innerR * 0.54f),
                )
            }

            MarsTag.EVENT -> {
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFF27E42), Color(0xFFC4491D)), center = Offset(c.x - innerR * 0.2f, c.y - innerR * 0.2f), radius = innerR * 1.3f),
                    radius = innerR,
                    center = c,
                )
                // Bold downward arrow
                val arrow = Path().apply {
                    moveTo(c.x - innerR * 0.20f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.20f, c.y - innerR * 0.50f)
                    lineTo(c.x + innerR * 0.20f, c.y + innerR * 0.04f)
                    lineTo(c.x + innerR * 0.48f, c.y + innerR * 0.04f)
                    lineTo(c.x, c.y + innerR * 0.55f)
                    lineTo(c.x - innerR * 0.48f, c.y + innerR * 0.04f)
                    lineTo(c.x - innerR * 0.20f, c.y + innerR * 0.04f)
                    close()
                }
                drawPath(arrow, color = Color(0xFF281207))
            }
        }

        // Crisp white inner gloss ring
        drawCircle(
            color = Color.White.copy(alpha = 0.35f),
            radius = innerR * 0.96f,
            center = c,
            style = Stroke(width = (r * 0.08f).coerceAtLeast(0.8f)),
        )
    }
}

/**
 * Official Terraforming Mars Square Resource Cube Icon:
 * - M€: Yellow coin square with bold value or "M€"
 * - Steel: Warm brown square with hammer/anvil silhouette
 * - Titanium: Pitch-black square with bright gold 8-point star
 * - Plants: Lush green square with dark-green leaf
 * - Energy: Deep purple square with white lightning bolt
 * - Heat: Red-orange square with 3 wavy rising thermal lines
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
                    Brush.linearGradient(listOf(Color(0xFFFFDE59), Color(0xFFE3A820))),
                )
                .border(1.2.dp, Color(0xFF261808), RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = mcNumberOverride?.toString() ?: "M€",
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = if (size >= 24.dp) 10.sp else 8.sp,
                fontWeight = FontWeight.Black,
                color = Color(0xFF1A1105),
                maxLines = 1,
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
            MarsResourceType.STEEL -> Brush.linearGradient(listOf(Color(0xFFAD6C3E), Color(0xFF6B3C1B)))
            MarsResourceType.TITANIUM -> Brush.linearGradient(listOf(Color(0xFF282E3A), Color(0xFF0E1015)))
            MarsResourceType.PLANTS -> Brush.linearGradient(listOf(Color(0xFF4EC964), Color(0xFF227532)))
            MarsResourceType.ENERGY -> Brush.linearGradient(listOf(Color(0xFF9F4CE0), Color(0xFF5D2094)))
            MarsResourceType.HEAT -> Brush.linearGradient(listOf(Color(0xFFFF6B35), Color(0xFFB82914)))
            MarsResourceType.MC -> Brush.linearGradient(listOf(Color(0xFFFFDE59), Color(0xFFE3A820)))
        }
        drawRoundRect(brush = bgBrush, cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()))
        drawRoundRect(
            color = Color(0xFF1A120A),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.3.dp.toPx()),
        )

        when (type) {
            MarsResourceType.STEEL -> {
                // Classic board game hammer silhouette
                drawRect(
                    color = Color(0xFF291408),
                    topLeft = Offset(c.x - r * 0.48f, c.y - r * 0.44f),
                    size = Size(r * 0.96f, r * 0.34f),
                )
                drawRect(
                    color = Color(0xFF291408),
                    topLeft = Offset(c.x - r * 0.14f, c.y - r * 0.12f),
                    size = Size(r * 0.28f, r * 0.62f),
                )
            }
            MarsResourceType.TITANIUM -> {
                drawStarPath(c, outerR = r * 0.68f, innerR = r * 0.26f, points = 8, color = Color(0xFFFAD048))
            }
            MarsResourceType.PLANTS -> {
                drawLeafPath(c, r * 0.62f, Color(0xFF0D3816))
            }
            MarsResourceType.ENERGY -> {
                drawLightningPath(c, r * 0.66f, Color.White)
            }
            MarsResourceType.HEAT -> {
                // Three classic rising thermal waves
                val sw = (r * 0.15f).coerceAtLeast(1.4f)
                listOf(-0.36f, 0f, 0.36f).forEach { xOff ->
                    val x = c.x + r * xOff
                    val p = Path().apply {
                        moveTo(x, c.y + r * 0.48f)
                        quadraticBezierTo(x - r * 0.16f, c.y + r * 0.12f, x, c.y)
                        quadraticBezierTo(x + r * 0.16f, c.y - r * 0.22f, x, c.y - r * 0.48f)
                    }
                    drawPath(p, color = Color(0xFFFFE066), style = Stroke(width = sw, cap = StrokeCap.Round))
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
        color = Color(0xFF7B4B27),
        border = BorderStroke(1.3.dp, Color(0xFF3E220D)),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(1.5.dp)
                .border(0.8.dp, Color(0xFFC48A56).copy(alpha = 0.7f), RoundedCornerShape(4.5.dp))
                .padding(horizontal = 5.dp, vertical = 3.dp),
        ) {
            content()
        }
    }
}

/**
 * Official Terraforming Mars Mini Parameter / Tile Badges (Ocean hex, Temp thermometer, O2 circle, TR globe, City/Greenery hex).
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
            MarsTileType.OCEAN -> Color(0xFF289DE0)
            MarsTileType.GREENERY -> Color(0xFF32A852)
            MarsTileType.CITY, MarsTileType.CAPITAL -> Color(0xFF96A4B3)
            else -> Color(0xFFC87A3B)
        }
        drawPath(hex, color = fill)
        drawPath(hex, color = Color(0xFF1A1614), style = Stroke(width = 1.2.dp.toPx()))
        when (tileType) {
            MarsTileType.OCEAN -> {
                drawLine(Color.White.copy(alpha = 0.8f), Offset(c.x - r * 0.42f, c.y - r * 0.1f), Offset(c.x + r * 0.42f, c.y - r * 0.1f), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.6f), Offset(c.x - r * 0.30f, c.y + r * 0.22f), Offset(c.x + r * 0.30f, c.y + r * 0.22f), strokeWidth = 1.2.dp.toPx(), cap = StrokeCap.Round)
            }
            MarsTileType.GREENERY -> {
                drawLeafPath(c, r * 0.56f, Color(0xFF0E3D19))
            }
            MarsTileType.CITY, MarsTileType.CAPITAL -> {
                drawCircle(color = Color(0xFF222933), radius = r * 0.40f, center = c)
                drawCircle(color = Color.White, radius = r * 0.22f, center = c)
            }
            else -> {
                drawCircle(color = Color(0xFFFFD873), radius = r * 0.32f, center = c)
            }
        }
    }
}

@Composable
fun MarsThermometerIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val cx = this.size.width / 2f
        val h = this.size.height
        val stemW = this.size.width * 0.28f
        drawRoundRect(
            color = Color(0xFF231814),
            topLeft = Offset(cx - stemW / 2f - 1f, h * 0.06f),
            size = Size(stemW + 2f, h * 0.64f),
            cornerRadius = CornerRadius(stemW, stemW),
        )
        drawCircle(color = Color(0xFF231814), radius = this.size.width * 0.28f, center = Offset(cx, h * 0.76f))
        drawRoundRect(
            color = Color(0xFFEBF1F7),
            topLeft = Offset(cx - stemW / 2f, h * 0.10f),
            size = Size(stemW, h * 0.56f),
            cornerRadius = CornerRadius(stemW, stemW),
        )
        drawRect(
            color = Color(0xFFE84225),
            topLeft = Offset(cx - stemW * 0.34f, h * 0.34f),
            size = Size(stemW * 0.68f, h * 0.36f),
        )
        drawCircle(color = Color(0xFFE84225), radius = this.size.width * 0.21f, center = Offset(cx, h * 0.76f))
    }
}

@Composable
fun MarsOxygenBadgeIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFFFEB59))
            .border(1.5.dp, Color(0xFFD93B26), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "O₂",
            fontFamily = MarsTokens.TelemetryMono,
            fontSize = if (size >= 20.dp) 8.sp else 7.sp,
            fontWeight = FontWeight.Black,
            color = Color(0xFF1A120A),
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
                Brush.radialGradient(listOf(Color(0xFFEB6B38), Color(0xFFA83318))),
            )
            .border(1.5.dp, MarsTokens.TrAmber, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "TR",
            fontFamily = MarsTokens.TelemetryMono,
            fontSize = if (size >= 22.dp) 8.sp else 7.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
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

private fun DrawScope.drawLeafPath(c: Offset, r: Float, color: Color) {
    val leaf = Path().apply {
        moveTo(c.x, c.y - r * 0.85f)
        quadraticBezierTo(c.x + r * 0.82f, c.y - r * 0.18f, c.x, c.y + r * 0.65f)
        quadraticBezierTo(c.x - r * 0.82f, c.y - r * 0.18f, c.x, c.y - r * 0.85f)
        close()
    }
    drawPath(leaf, color = color)
    drawLine(
        color = color,
        start = Offset(c.x, c.y + r * 0.48f),
        end = Offset(c.x, c.y + r * 0.88f),
        strokeWidth = (r * 0.22f).coerceAtLeast(1.2f),
        cap = StrokeCap.Round,
    )
}
