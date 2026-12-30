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
 * Illustrated round punchboard condition tokens for Dead of Winter survivors.
 *
 * Renders pre-generated round punchboard drawables via [AsyncDrawableImage] with circular masking.
 */
@Composable
fun DowBleedArt(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_bleed,
        contentDescription = "Bleeding wound token",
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
fun DowFrostbiteArt(
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    AsyncDrawableImage(
        resId = R.drawable.img_dow_token_frostbite,
        contentDescription = "Frostbite token",
        contentScale = ContentScale.Crop,
        placeholderColor = Color.Transparent,
        targetWidthDp = size,
        targetHeightDp = size,
        modifier = modifier
            .size(size)
            .clip(CircleShape),
    )
}
