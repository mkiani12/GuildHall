package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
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
            PixelAvatarMedallion(
                avatarId = avatarId,
                ringColor = standeeColor,
                size = size,
                isActive = selected,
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
            PixelAvatarMedallion(
                avatarId = DowSurvivorPortrait.avatarIdFor(cardId),
                ringColor = standeeColor,
                size = size,
                isActive = selected,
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
