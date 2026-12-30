package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.ui.AsyncDrawableImage

/**
 * Tabletop punchboard artwork for Dead of Winter's on-map hazard tokens.
 *
 * Each token renders a pre-generated circular punchboard drawable via [AsyncDrawableImage],
 * keeping map-scale tokens (3.5dp–22dp) and 48dp–64dp review sheets consistent and off the UI thread.
 */
enum class DowZombieArtVariant { FROZEN_STALKER, RAVENOUS_BITER, HOLLOW_RUNNER }

/**
 * Deterministically picks a zombie artwork variant for a map slot.
 *
 * Stable for a given (sessionSeed, locationId, slotIndex). The slot index is added linearly so
 * consecutive zombie slots at a location always cycle through all three artworks, while the
 * seed + location hash shifts the starting variant per location and per session.
 */
fun zombieArtVariantFor(sessionSeed: Int, locationId: String, slotIndex: Int): DowZombieArtVariant {
    // FNV-1a over the seed and location id, then a cheap integer avalanche mix.
    var hash = 0x811C9DC5.toInt()
    val key = "$sessionSeed|$locationId"
    for (ch in key) {
        hash = (hash xor ch.code) * 16777619
    }
    hash = hash xor (hash ushr 16)
    hash *= 0x7FEB352D
    hash = hash xor (hash ushr 15)
    // Adding the slot index keeps slots at one location cycling through all artworks.
    val index = Math.floorMod(hash + slotIndex, DowZombieArtVariant.entries.size)
    return DowZombieArtVariant.entries[index]
}

@Composable
fun DowZombieTokenArt(
    variant: DowZombieArtVariant,
    modifier: Modifier = Modifier,
    size: Dp = 18.dp,
) {
    val description = when (variant) {
        DowZombieArtVariant.FROZEN_STALKER -> "Frozen Stalker zombie token"
        DowZombieArtVariant.RAVENOUS_BITER -> "Ravenous Biter zombie token"
        DowZombieArtVariant.HOLLOW_RUNNER -> "Hollow Runner zombie token"
    }
    val res = when (variant) {
        DowZombieArtVariant.FROZEN_STALKER -> R.drawable.img_dow_token_zombie_frozen_stalker
        DowZombieArtVariant.RAVENOUS_BITER -> R.drawable.img_dow_token_zombie_ravenous_biter
        DowZombieArtVariant.HOLLOW_RUNNER -> R.drawable.img_dow_token_zombie_hollow_runner
    }
    AsyncDrawableImage(
        resId = res,
        contentDescription = description,
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}

@Composable
fun DowBarricadeTokenArt(
    modifier: Modifier = Modifier,
    size: Dp = 16.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_barricade,
        contentDescription = "Barricade token",
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}
