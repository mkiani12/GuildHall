package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.profile.PixelAvatarCatalog
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette

/**
 * Deterministic, locally generated survivor portraits for Dead of Winter.
 *
 * The roster ships as printable card definitions, not as portrait art. To keep every survivor
 * unmistakable on the table without importing copyrighted faces, each survivor card id maps to a
 * stable entry in the existing 32x32 [PixelAvatarCatalog]. The existing initials convention is
 * kept as a small heraldic badge so names always remain legible at a glance.
 */
object DowSurvivorPortrait {
    val palette: List<Int> = PixelAvatarCatalog.all.indices.toList()

    fun avatarIdFor(cardId: String): Int {
        if (cardId.isBlank()) return 0
        var hash = 0
        cardId.forEach { ch -> hash = hash * 31 + ch.code }
        return Math.floorMod(hash, palette.size)
    }

    fun initialsFor(name: String): String =
        name.split(" ")
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .take(2)
            .joinToString("")
            .ifBlank { "S" }
}

/**
 * Original illustrated survivor portrait used when no real photo is supplied.
 *
 * Deterministic per card id: skin, hair, headwear, coat and scarf are drawn as simple
 * painterly shapes inside a winter vignette, so the roster reads as people at a glance
 * rather than pixel sprites.
 */
@Composable
private fun DowSurvivorIllustratedPortrait(
    cardId: String,
    displayName: String,
    standeeColor: Color,
    size: Dp,
    selected: Boolean,
    modifier: Modifier = Modifier,
) {
    val traits = remember(cardId) {
        val rng = kotlin.random.Random(cardId.hashCode())
        DowPortraitTraits(
            skin = SKIN_TONES[rng.nextInt(SKIN_TONES.size)],
            hair = HAIR_COLORS[rng.nextInt(HAIR_COLORS.size)],
            coat = COAT_COLORS[rng.nextInt(COAT_COLORS.size)],
            scarf = SCARF_COLORS[rng.nextInt(SCARF_COLORS.size)],
            hairStyle = rng.nextInt(4),
            headwear = rng.nextInt(3),
            beard = rng.nextFloat() < 0.35f,
        )
    }
    val flecks = remember(cardId) {
        val rng = kotlin.random.Random(cardId.hashCode() * 31)
        List(12) { rng.nextFloat() to rng.nextFloat() }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(if (selected) 2.4.dp else 1.6.dp, standeeColor, CircleShape),
    ) {
        val w = this.size.width
        val h = this.size.height

        // Winter backdrop with a low sun.
        drawRect(brush = Brush.verticalGradient(listOf(Color(0xFF3A4A57), Color(0xFF8FA6B2))))
        drawCircle(
            color = Color(0xFFF3E3C3).copy(alpha = 0.42f),
            radius = w * 0.34f,
            center = Offset(w * 0.76f, h * 0.20f),
        )
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, Color(0xFFE7EEF3).copy(alpha = 0.9f)),
                startY = h * 0.58f,
                endY = h,
            ),
        )

        // Coat and shoulders.
        drawRoundRect(
            color = traits.coat,
            topLeft = Offset(w * 0.06f, h * 0.66f),
            size = Size(w * 0.88f, h * 0.5f),
            cornerRadius = CornerRadius(w * 0.30f, h * 0.16f),
        )
        drawRoundRect(
            color = traits.coat.copy(alpha = 0.5f),
            topLeft = Offset(w * 0.06f, h * 0.66f),
            size = Size(w * 0.88f, h * 0.10f),
            cornerRadius = CornerRadius(w * 0.16f, h * 0.08f),
        )

        // Neck and scarf.
        drawRect(
            color = traits.skin.copy(alpha = 0.92f),
            topLeft = Offset(w * 0.42f, h * 0.56f),
            size = Size(w * 0.16f, h * 0.14f),
        )
        drawRoundRect(
            color = traits.scarf,
            topLeft = Offset(w * 0.26f, h * 0.60f),
            size = Size(w * 0.48f, h * 0.09f),
            cornerRadius = CornerRadius(w * 0.05f, h * 0.05f),
        )
        drawRoundRect(
            color = traits.scarf.copy(alpha = 0.6f),
            topLeft = Offset(w * 0.26f, h * 0.635f),
            size = Size(w * 0.48f, h * 0.02f),
            cornerRadius = CornerRadius(w * 0.01f, h * 0.01f),
        )

        // Head, ears.
        val headCenter = Offset(w * 0.5f, h * 0.40f)
        val headRx = w * 0.19f
        val headRy = h * 0.22f
        drawOval(
            color = traits.skin,
            topLeft = Offset(headCenter.x - headRx, headCenter.y - headRy),
            size = Size(headRx * 2f, headRy * 2f),
        )
        drawCircle(
            color = traits.skin.copy(alpha = 0.78f),
            radius = w * 0.045f,
            center = Offset(headCenter.x - headRx, headCenter.y + h * 0.01f),
        )
        drawCircle(
            color = traits.skin.copy(alpha = 0.78f),
            radius = w * 0.045f,
            center = Offset(headCenter.x + headRx, headCenter.y + h * 0.01f),
        )

        // Hair styles.
        when (traits.hairStyle) {
            0 -> drawArc(
                color = traits.hair,
                startAngle = 190f,
                sweepAngle = 160f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headRx * 1.02f, headCenter.y - headRy * 1.06f),
                size = Size(headRx * 2.04f, headRy * 1.7f),
            )
            1 -> {
                drawArc(
                    color = traits.hair,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(headCenter.x - headRx * 1.02f, headCenter.y - headRy * 1.02f),
                    size = Size(headRx * 2.04f, headRy * 1.6f),
                )
                drawRoundRect(
                    color = traits.hair,
                    topLeft = Offset(headCenter.x - headRx * 1.05f, headCenter.y - headRy * 0.2f),
                    size = Size(headRx * 0.42f, headRy * 1.5f),
                    cornerRadius = CornerRadius(headRx * 0.2f, headRx * 0.2f),
                )
                drawRoundRect(
                    color = traits.hair,
                    topLeft = Offset(headCenter.x + headRx * 0.63f, headCenter.y - headRy * 0.2f),
                    size = Size(headRx * 0.42f, headRy * 1.5f),
                    cornerRadius = CornerRadius(headRx * 0.2f, headRx * 0.2f),
                )
            }
            2 -> {
                drawArc(
                    color = traits.hair,
                    startAngle = 190f,
                    sweepAngle = 160f,
                    useCenter = true,
                    topLeft = Offset(headCenter.x - headRx * 1.02f, headCenter.y - headRy * 1.04f),
                    size = Size(headRx * 2.04f, headRy * 1.6f),
                )
                drawCircle(
                    color = traits.hair,
                    radius = headRx * 0.38f,
                    center = Offset(headCenter.x, headCenter.y - headRy * 0.86f),
                )
            }
            else -> drawArc(
                color = traits.hair.copy(alpha = 0.65f),
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headRx * 0.98f, headCenter.y - headRy * 0.98f),
                size = Size(headRx * 1.96f, headRy * 1.2f),
            )
        }

        // Headwear: beanie, hood, or bare.
        when (traits.headwear) {
            0 -> {
                drawArc(
                    color = traits.scarf,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(headCenter.x - headRx * 1.06f, headCenter.y - headRy * 1.12f),
                    size = Size(headRx * 2.12f, headRy * 1.05f),
                )
                drawRoundRect(
                    color = traits.scarf.copy(alpha = 0.75f),
                    topLeft = Offset(headCenter.x - headRx * 1.06f, headCenter.y - headRy * 0.55f),
                    size = Size(headRx * 2.12f, headRy * 0.22f),
                    cornerRadius = CornerRadius(headRx * 0.1f, headRx * 0.1f),
                )
                drawCircle(
                    color = traits.scarf.copy(alpha = 0.9f),
                    radius = headRx * 0.16f,
                    center = Offset(headCenter.x, headCenter.y - headRy * 1.28f),
                )
            }
            1 -> drawArc(
                color = traits.coat.copy(alpha = 0.9f),
                startAngle = 175f,
                sweepAngle = 190f,
                useCenter = true,
                topLeft = Offset(headCenter.x - headRx * 1.22f, headCenter.y - headRy * 1.22f),
                size = Size(headRx * 2.44f, headRy * 1.9f),
            )
            else -> Unit
        }

        // Face: eyes, brows, nose, mouth or beard.
        val eyeY = headCenter.y + headRy * 0.02f
        drawOval(
            color = Color(0xFF2A211C),
            topLeft = Offset(headCenter.x - headRx * 0.52f, eyeY - headRy * 0.06f),
            size = Size(headRx * 0.22f, headRy * 0.12f),
        )
        drawOval(
            color = Color(0xFF2A211C),
            topLeft = Offset(headCenter.x + headRx * 0.30f, eyeY - headRy * 0.06f),
            size = Size(headRx * 0.22f, headRy * 0.12f),
        )
        drawLine(
            color = traits.hair.copy(alpha = 0.8f),
            start = Offset(headCenter.x - headRx * 0.56f, eyeY - headRy * 0.18f),
            end = Offset(headCenter.x - headRx * 0.24f, eyeY - headRy * 0.22f),
            strokeWidth = headRy * 0.05f,
        )
        drawLine(
            color = traits.hair.copy(alpha = 0.8f),
            start = Offset(headCenter.x + headRx * 0.26f, eyeY - headRy * 0.22f),
            end = Offset(headCenter.x + headRx * 0.56f, eyeY - headRy * 0.18f),
            strokeWidth = headRy * 0.05f,
        )
        if (traits.beard) {
            drawArc(
                color = traits.hair.copy(alpha = 0.9f),
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(headCenter.x - headRx * 0.82f, headCenter.y - headRy * 0.10f),
                size = Size(headRx * 1.64f, headRy * 1.45f),
                style = Stroke(width = headRy * 0.16f),
            )
        } else {
            drawLine(
                color = Color(0xFF5A3A32).copy(alpha = 0.75f),
                start = Offset(headCenter.x - headRx * 0.16f, headCenter.y + headRy * 0.46f),
                end = Offset(headCenter.x + headRx * 0.16f, headCenter.y + headRy * 0.46f),
                strokeWidth = headRy * 0.07f,
            )
        }
        drawLine(
            color = traits.skin.copy(alpha = 0.55f),
            start = Offset(headCenter.x, headCenter.y + headRy * 0.06f),
            end = Offset(headCenter.x - headRx * 0.06f, headCenter.y + headRy * 0.30f),
            strokeWidth = headRy * 0.05f,
        )

        // Falling snow over the portrait.
        flecks.forEach { (fx, fy) ->
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = 1f + (fx + fy) * 1.6f,
                center = Offset(fx * w, fy * h),
            )
        }
    }
}

private data class DowPortraitTraits(
    val skin: Color,
    val hair: Color,
    val coat: Color,
    val scarf: Color,
    val hairStyle: Int,
    val headwear: Int,
    val beard: Boolean,
)

private val SKIN_TONES = listOf(
    Color(0xFFF1C9A5),
    Color(0xFFE0AE83),
    Color(0xFFC68B63),
    Color(0xFF9A6A4A),
    Color(0xFF6F4A33),
)
private val HAIR_COLORS = listOf(
    Color(0xFF2B211C),
    Color(0xFF4A342A),
    Color(0xFF6E4A2E),
    Color(0xFF8C8C8C),
    Color(0xFFB9935A),
)
private val COAT_COLORS = listOf(
    Color(0xFF3E4A3A),
    Color(0xFF2F3D4A),
    Color(0xFF5A3E32),
    Color(0xFF3A3A3E),
    Color(0xFF6B5B45),
)
private val SCARF_COLORS = listOf(
    Color(0xFF8E3B3B),
    Color(0xFF3C5C6B),
    Color(0xFF7A6A3A),
    Color(0xFF4A3C5A),
)

/**
 * Larger portrait medallion used on the board, the Colony roster and the footer Survivors tab.
 * Wraps [PixelAvatarMedallion] and adds the existing initials heraldry plus an optional influence
 * badge, all in [DeadOfWinterPalette] pigments.
 */
/**
 * Optional real portrait for a survivor.
 *
 * If a drawable named `img_dow_survivor_<cardId>` is present (for example a scan of your own
 * physical card), it is used verbatim; otherwise the generated heraldic medallion is shown.
 * Nothing is bundled by default, so the app never ships third-party artwork.
 */
@Composable
private fun survivorPortraitPainter(cardId: String): Painter? {
    val context = LocalContext.current
    val resId = androidx.compose.runtime.remember(cardId) {
        context.resources.getIdentifier("img_dow_survivor_$cardId", "drawable", context.packageName)
    }
    return if (resId != 0) painterResource(resId) else null
}

@Composable
fun DowSurvivorPortraitMedallion(
    cardId: String,
    displayName: String,
    playerColorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    selected: Boolean = false,
    influence: Int? = null,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    val initials = DowSurvivorPortrait.initialsFor(displayName)
    val avatarId = DowSurvivorPortrait.avatarIdFor(cardId)

    Box(
        modifier = modifier
            .size(size)
            .testTag("dow_survivor_portrait_$cardId"),
        contentAlignment = Alignment.Center,
    ) {
        val portrait = survivorPortraitPainter(cardId)
        if (portrait != null) {
            Image(
                painter = portrait,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(2.dp, standeeColor, CircleShape)
                    .testTag("dow_survivor_photo_$cardId"),
            )
        } else {
            DowSurvivorIllustratedPortrait(
                cardId = cardId,
                displayName = displayName,
                standeeColor = standeeColor,
                size = size,
                selected = selected,
            )
        }

        // Heraldic initials plate keeps the existing name-initials system readable at any size.
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .offset(x = (-3).dp, y = 1.dp)
                .size((size * 0.40f).coerceAtLeast(15.dp)),
            shape = CircleShape,
            color = standeeColor,
            border = BorderStroke(1.dp, BurnishedGoldBright),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.22f).coerceIn(7f, 12f).sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                )
            }
        }

        if (influence != null) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp)
                    .size((size * 0.38f).coerceAtLeast(15.dp)),
                shape = CircleShape,
                color = DeadOfWinterPalette.SurvivorHeaderSlate,
                border = BorderStroke(1.dp, BurnishedGoldBright),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = influence.toString(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = (size.value * 0.21f).coerceIn(7f, 11f).sp,
                            fontWeight = FontWeight.Black,
                        ),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * Circular portrait used by compact standee chips where a Dp-sized avatar is needed at runtime.
 */
@Composable
fun DowSurvivorPortraitDisc(
    cardId: String,
    displayName: String,
    playerColorIndex: Int,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    selected: Boolean = false,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    val initials = DowSurvivorPortrait.initialsFor(displayName)
    Box(
        modifier = modifier
            .size(size)
            .testTag("dow_survivor_portrait_disc_$cardId"),
        contentAlignment = Alignment.BottomCenter,
    ) {
        val portrait = survivorPortraitPainter(cardId)
        if (portrait != null) {
            Image(
                painter = portrait,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(CircleShape)
                    .border(1.4.dp, standeeColor, CircleShape)
                    .testTag("dow_survivor_photo_disc_$cardId"),
            )
        } else {
            DowSurvivorIllustratedPortrait(
                cardId = cardId,
                displayName = displayName,
                standeeColor = standeeColor,
                size = size,
                selected = selected,
            )
        }
        Surface(
            shape = CircleShape,
            color = standeeColor,
            border = BorderStroke(0.8.dp, BurnishedGoldBright),
            modifier = Modifier
                .offset(y = 1.dp)
                .size((size * 0.42f).coerceAtLeast(13.dp)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = initials,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = (size.value * 0.20f).coerceIn(6f, 10f).sp,
                        fontWeight = FontWeight.Black,
                    ),
                    color = DeadOfWinterPalette.SnowdriftPaper,
                    maxLines = 1,
                )
            }
        }
    }
}
