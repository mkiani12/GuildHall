package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.example.core.theme.BalooBhaijaan2FontFamily
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.PlayfairDisplayFontFamily
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original vector illustration of the Grocery Store outskirts site — a snowbound two-story
 * brick grocery with a signed tower, striped awning, boarded display windows and sagging
 * caution tape. Composition follows the physical card photograph; every shape is original
 * procedural art (no scanned assets), drawn in a fixed 600x400 logical space so it stays
 * crisp at any board-camera zoom.
 *
 * The static scene and the falling snow are separate Canvas layers: the brick facade is only
 * repainted on resize, while the cheap snow layer animates.
 */

/** One falling snowflake in the 600x400 logical scene space. */
data class GrocerySnowflake(
    val x: Float,
    val y: Float,
    val r: Float,
    val speed: Float,
    val alpha: Float,
)

fun grocerySnowflakes(seed: Long = 1954L, count: Int = 84): List<GrocerySnowflake> {
    val rng = Random(seed)
    return List(count) {
        GrocerySnowflake(
            x = rng.nextFloat() * 600f,
            y = rng.nextFloat() * 400f,
            r = 0.8f + rng.nextFloat() * 2.1f,
            speed = 0.35f + rng.nextFloat() * 0.9f,
            alpha = 0.35f + rng.nextFloat() * 0.55f,
        )
    }
}

@Composable
fun DowGroceryStorefrontWindow(
    persian: Boolean,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
) {
    val measurer = rememberTextMeasurer()
    val titleLayout = remember(persian) {
        measurer.measure(
            AnnotatedString(if (persian) "فروشگاه" else "GROCERY"),
            style = TextStyle(
                fontFamily = if (persian) BalooBhaijaan2FontFamily else PlayfairDisplayFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = if (persian) 21.sp else 22.sp,
                color = DeadOfWinterPalette.SnowdriftPaper,
            ),
        )
    }
    val subtitleLayout = remember(persian) {
        measurer.measure(
            AnnotatedString(if (persian) "مواد غذایی" else "FINE FOODS"),
            style = TextStyle(
                fontFamily = if (persian) BalooBhaijaan2FontFamily else PlayfairDisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                color = DeadOfWinterPalette.WeatheredInk,
            ),
        )
    }
    val flakes = remember { grocerySnowflakes() }
    val transition = rememberInfiniteTransition(label = "dow_grocery_snow")
    val animatedPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(11000, easing = LinearEasing)),
        label = "dow_grocery_snow_phase",
    )
    val phase = if (animationsEnabled) animatedPhase else 0.18f

    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawGroceryStorefrontScene(titleLayout, subtitleLayout)
        }
        Canvas(modifier = Modifier.fillMaxSize()) {
            val sx = size.width / 600f
            val sy = size.height / 400f
            scale(sx, sy, pivot = Offset.Zero) {
                flakes.forEach { f ->
                    val y = (f.y + phase * f.speed * 400f) % 400f
                    val x = (f.x + sin((phase * 6.283f) + f.y * 0.05f) * 6f + 600f) % 600f
                    drawCircle(Color.White.copy(alpha = f.alpha), radius = f.r, center = Offset(x, y))
                }
            }
        }
    }
}

/** Static scene: sky, skyline, brick facade, sign tower, awning, windows, tape, street. */
fun DrawScope.drawGroceryStorefrontScene(
    titleLayout: TextLayoutResult,
    subtitleLayout: TextLayoutResult,
) {
    val sx = size.width / 600f
    val sy = size.height / 400f
    scale(sx, sy, pivot = Offset.Zero) {
        val p = DeadOfWinterPalette
        val rng = Random(1954L)

        // --- Winter sky & distant skyline ---------------------------------------------
        drawRect(
            brush = Brush.verticalGradient(listOf(p.WinterSkyTop, p.WinterSkyBottom)),
            size = Size(600f, 336f),
        )
        val skyline = listOf(0f to 74f, 44f to 52f, 96f to 88f, 148f to 44f, 452f to 60f, 500f to 92f, 556f to 48f)
        skyline.forEach { (x, h) ->
            drawRect(p.WinterSkyline.copy(alpha = 0.5f), topLeft = Offset(x, 152f - h), size = Size(42f, h))
        }
        drawRect(Color.White.copy(alpha = 0.22f), topLeft = Offset(0f, 138f), size = Size(600f, 30f))

        // --- Brick facade (running bond, seeded tint) ----------------------------------
        drawRect(p.StorefrontMortar, topLeft = Offset(60f, 110f), size = Size(480f, 220f))
        drawRect(p.StorefrontMortar, topLeft = Offset(240f, 70f), size = Size(120f, 40f))
        val brickTints = listOf(p.StorefrontBrick, p.StorefrontBrick, p.StorefrontBrickDark, p.StorefrontBrickLight)
        fun brickField(left: Float, top: Float, right: Float, bottom: Float) {
            var row = 0
            var y = top
            while (y < bottom) {
                val offset = if (row % 2 == 0) 0f else 13f
                var x = left - offset
                while (x < right) {
                    val bx = x.coerceAtLeast(left)
                    val bw = (x + 25f).coerceAtMost(right) - bx
                    if (bw > 2f) {
                        drawRect(
                            color = brickTints[rng.nextInt(brickTints.size)],
                            topLeft = Offset(bx, y),
                            size = Size(bw, 9.6f.coerceAtMost(bottom - y)),
                        )
                    }
                    x += 26f
                }
                y += 11f
                row++
            }
        }
        brickField(60f, 110f, 540f, 330f)
        brickField(240f, 70f, 360f, 110f)

        // Cornices + snow load
        drawRect(p.StorefrontTrim, topLeft = Offset(56f, 104f), size = Size(488f, 9f))
        drawRect(p.StorefrontTrim, topLeft = Offset(236f, 64f), size = Size(128f, 9f))
        drawRect(Color.White, topLeft = Offset(56f, 99f), size = Size(488f, 5f))
        drawRect(Color.White, topLeft = Offset(236f, 59f), size = Size(128f, 5f))
        var driftX = 62f
        while (driftX < 540f) {
            drawCircle(Color.White, radius = 4.5f, center = Offset(driftX, 100f))
            driftX += 17f
        }

        // --- Sign tower -----------------------------------------------------------------
        drawRect(p.StorefrontSignRed, topLeft = Offset(250f, 82f), size = Size(100f, 42f))
        drawRect(
            color = p.StorefrontTrim,
            topLeft = Offset(250f, 82f),
            size = Size(100f, 42f),
            style = Stroke(width = 2.4f),
        )
        drawText(
            textLayoutResult = titleLayout,
            topLeft = Offset(300f - titleLayout.size.width / 2f, 103f - titleLayout.size.height / 2f),
        )
        drawRect(p.StorefrontTrim, topLeft = Offset(258f, 130f), size = Size(84f, 19f))
        drawText(
            textLayoutResult = subtitleLayout,
            topLeft = Offset(300f - subtitleLayout.size.width / 2f, 139.5f - subtitleLayout.size.height / 2f),
        )
        // Tower arched window
        drawGroceryWindow(272f, 166f, 56f, 52f, arched = true, boarded = false, rng = rng)

        // --- Upper-floor windows ----------------------------------------------------------
        drawGroceryWindow(92f, 142f, 56f, 54f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(172f, 142f, 56f, 54f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(372f, 142f, 56f, 54f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(452f, 142f, 56f, 54f, arched = false, boarded = true, rng = rng)

        // --- Striped awning with snow ------------------------------------------------------
        drawRect(p.StorefrontMortar, topLeft = Offset(68f, 222f), size = Size(464f, 6f))
        var stripeX = 70f
        var stripeIdx = 0
        while (stripeX < 530f) {
            val w = 20f.coerceAtMost(530f - stripeX)
            drawRect(
                color = if (stripeIdx % 2 == 0) p.StorefrontAwning else p.SnowdriftPaper,
                topLeft = Offset(stripeX, 228f),
                size = Size(w, 22f),
            )
            drawCircle(
                color = if (stripeIdx % 2 == 0) p.StorefrontAwning else p.SnowdriftPaper,
                radius = w / 2f,
                center = Offset(stripeX + w / 2f, 250f),
            )
            stripeX += 20f
            stripeIdx++
        }
        drawRect(Color.White, topLeft = Offset(68f, 218f), size = Size(464f, 5f))
        drawRect(Color.Black.copy(alpha = 0.2f), topLeft = Offset(70f, 256f), size = Size(460f, 6f))

        // --- Storefront glass, door, boards --------------------------------------------------
        drawGroceryWindow(84f, 262f, 116f, 58f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(208f, 262f, 48f, 58f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(344f, 262f, 48f, 58f, arched = false, boarded = false, rng = rng)
        drawGroceryWindow(400f, 262f, 116f, 58f, arched = false, boarded = true, rng = rng)
        // Recessed door
        drawRect(p.StorefrontTrim, topLeft = Offset(262f, 252f), size = Size(76f, 70f))
        drawRect(p.StorefrontGlass, topLeft = Offset(268f, 258f), size = Size(64f, 64f))
        drawRect(p.StorefrontGlow.copy(alpha = 0.16f), topLeft = Offset(268f, 296f), size = Size(64f, 26f))
        drawRect(p.StorefrontTrim.copy(alpha = 0.8f), topLeft = Offset(298f, 258f), size = Size(3f, 64f))
        drawCircle(p.StorefrontTrim, radius = 2.6f, center = Offset(322f, 292f))
        drawRect(p.StorefrontTrim, topLeft = Offset(256f, 322f), size = Size(88f, 6f))
        drawRect(Color.White, topLeft = Offset(256f, 319f), size = Size(88f, 3.4f))

        // --- Sagging caution tape --------------------------------------------------------------
        val tape1 = Path().apply {
            moveTo(64f, 260f)
            quadraticBezierTo(300f, 322f, 536f, 256f)
        }
        val tape2 = Path().apply {
            moveTo(64f, 284f)
            quadraticBezierTo(300f, 340f, 536f, 280f)
        }
        drawPath(tape1, p.CautionTape, style = Stroke(width = 5f, cap = StrokeCap.Round))
        drawPath(tape2, p.CautionTape.copy(alpha = 0.92f), style = Stroke(width = 4f, cap = StrokeCap.Round))
        val tapePrint = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
        drawPath(tape1, p.WeatheredInk.copy(alpha = 0.4f), style = Stroke(width = 5f, pathEffect = tapePrint))
        drawPath(tape2, p.WeatheredInk.copy(alpha = 0.35f), style = Stroke(width = 4f, pathEffect = tapePrint))

        // --- Snowy street ------------------------------------------------------------------------
        drawRect(
            brush = Brush.verticalGradient(listOf(p.StreetSnow, p.StreetSnowShadow)),
            topLeft = Offset(0f, 330f),
            size = Size(600f, 70f),
        )
        drawRect(p.StreetSnowShadow.copy(alpha = 0.7f), topLeft = Offset(0f, 330f), size = Size(600f, 2.4f))
        // Drifts banked against the facade
        listOf(80f to 26f, 150f to 34f, 236f to 22f, 320f to 30f, 410f to 26f, 490f to 36f).forEach { (cx, rx) ->
            drawOval(Color.White, topLeft = Offset(cx - rx, 322f), size = Size(rx * 2f, 16f))
        }
        // Faded tire tracks
        val track = Path().apply {
            moveTo(0f, 374f)
            quadraticBezierTo(300f, 356f, 600f, 366f)
        }
        drawPath(track, p.StreetSnowShadow.copy(alpha = 0.65f), style = Stroke(width = 3.4f))
        drawPath(track, p.StreetSnowShadow.copy(alpha = 0.45f), style = Stroke(width = 3.4f))
        // Half-buried crate
        drawRect(p.BarricadeTimberDark, topLeft = Offset(96f, 344f), size = Size(34f, 20f))
        drawRect(p.BarricadeTimber, topLeft = Offset(96f, 344f), size = Size(34f, 4f))
        drawRect(Color.White, topLeft = Offset(94f, 340f), size = Size(38f, 5f))
        // Street lamp with a warm cone
        drawRect(p.StorefrontMortar, topLeft = Offset(563f, 172f), size = Size(5f, 168f))
        drawCircle(p.StorefrontGlow.copy(alpha = 0.2f), radius = 34f, center = Offset(565.5f, 166f))
        drawCircle(p.StorefrontGlow, radius = 8f, center = Offset(565.5f, 166f))
        drawCircle(Color.White, radius = 4f, center = Offset(565.5f, 160f))
        val cone = Path().apply {
            moveTo(559f, 172f)
            lineTo(536f, 336f)
            lineTo(596f, 336f)
            lineTo(572f, 172f)
            close()
        }
        drawPath(cone, p.StorefrontGlow.copy(alpha = 0.09f))

        // Quiet horror: a few dried flecks near the steps, never gory
        repeat(9) {
            drawCircle(
                color = p.DriedBlood.copy(alpha = 0.55f),
                radius = 0.9f + rng.nextFloat() * 1.7f,
                center = Offset(292f + rng.nextFloat() * 60f, 324f + rng.nextFloat() * 12f),
            )
        }

        // Edge vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, p.FrostTableNight.copy(alpha = 0.3f)),
                center = Offset(300f, 200f),
                radius = 380f,
            ),
            size = Size(600f, 400f),
        )
    }
}

/** One display window: trim frame, cold glass, warm inner glow, mullions, frost, optional boards. */
private fun DrawScope.drawGroceryWindow(
    x: Float,
    y: Float,
    w: Float,
    h: Float,
    arched: Boolean,
    boarded: Boolean,
    rng: Random,
) {
    val p = DeadOfWinterPalette
    val glass = Path().apply {
        if (arched) {
            moveTo(x, y + h)
            lineTo(x, y + w / 2f)
            arcTo(
                rect = androidx.compose.ui.geometry.Rect(x, y, x + w, y + w),
                startAngleDegrees = 180f,
                sweepAngleDegrees = 180f,
                forceMoveTo = false,
            )
            lineTo(x + w, y + h)
            close()
        } else {
            addRect(androidx.compose.ui.geometry.Rect(x, y, x + w, y + h))
        }
    }
    drawPath(glass, p.StorefrontGlass)
    drawPath(
        path = glass,
        brush = Brush.verticalGradient(
            colors = listOf(Color.Transparent, p.StorefrontGlow.copy(alpha = 0.24f)),
            startY = y,
            endY = y + h,
        ),
    )
    // Frost crystals in the corners
    val frost = p.GlacierIce.copy(alpha = 0.5f)
    drawLine(frost, Offset(x + 2f, y + 2f), Offset(x + 10f, y + 8f), strokeWidth = 1.4f)
    drawLine(frost, Offset(x + 2f, y + 8f), Offset(x + 8f, y + 2f), strokeWidth = 1.4f)
    drawLine(frost, Offset(x + w - 2f, y + h - 2f), Offset(x + w - 10f, y + h - 8f), strokeWidth = 1.4f)
    // Mullions
    drawLine(p.StorefrontTrim.copy(alpha = 0.85f), Offset(x + w / 2f, y + 2f), Offset(x + w / 2f, y + h - 2f), strokeWidth = 2f)
    drawLine(p.StorefrontTrim.copy(alpha = 0.85f), Offset(x + 2f, y + h / 2f), Offset(x + w - 2f, y + h / 2f), strokeWidth = 2f)
    drawPath(glass, p.StorefrontTrim, style = Stroke(width = 3f))
    // Snow sill
    drawRect(Color.White, topLeft = Offset(x - 2f, y + h), size = Size(w + 4f, 4f))
    if (boarded) {
        val plank = p.BarricadeTimber
        val plankDark = p.BarricadeTimberDark
        drawRect(plank, topLeft = Offset(x - 3f, y + h * 0.22f), size = Size(w + 6f, 9f))
        drawRect(plankDark, topLeft = Offset(x - 3f, y + h * 0.22f + 7f), size = Size(w + 6f, 2f))
        drawRect(plank, topLeft = Offset(x - 3f, y + h * 0.62f), size = Size(w + 6f, 9f))
        drawRect(plankDark, topLeft = Offset(x - 3f, y + h * 0.62f + 7f), size = Size(w + 6f, 2f))
        repeat(4) {
            drawCircle(
                color = p.WeatheredInk,
                radius = 1.3f,
                center = Offset(x + 4f + rng.nextFloat() * (w - 8f), y + h * (if (it < 2) 0.26f else 0.66f)),
            )
        }
    }
}