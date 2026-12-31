package com.example.core.missions

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HubPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.LiveBeaconDot
import com.example.core.ui.PressableTabletopCard

/**
 * Custom-drawn forged-brass Guild Coin emblem matching the GuildHall vintage aesthetic.
 */
@Composable
fun GuildCoinGlyph(
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // Outer coin body with warm metallic gradient
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BurnishedGoldBright, BurnishedGold, HubPalette.Amber_FF8C620E),
                center = Offset(center.x - radius * 0.25f, center.y - radius * 0.25f),
                radius = radius * 1.3f,
            ),
            radius = radius,
            center = center,
        )
        // Engraved inner rim
        drawCircle(
            color = MahoganyInk.copy(alpha = 0.45f),
            radius = radius * 0.74f,
            center = center,
            style = Stroke(width = radius * 0.12f),
        )
        // Traditional square guild mint punch in the center
        val squareHalf = radius * 0.28f
        drawRect(
            color = MahoganyInk.copy(alpha = 0.78f),
            topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
            size = androidx.compose.ui.geometry.Size(squareHalf * 2f, squareHalf * 2f),
        )
        drawRect(
            color = BurnishedGoldBright.copy(alpha = 0.7f),
            topLeft = Offset(center.x - squareHalf, center.y - squareHalf),
            size = androidx.compose.ui.geometry.Size(squareHalf * 2f, squareHalf * 2f),
            style = Stroke(width = radius * 0.08f),
        )
    }
}

/**
 * Compact gilded Guild Coins wallet pill shown in the GuildHall Hero header,
 * aligned to the same 44.dp height & squircle silhouette as the top utility buttons.
 */
@Composable
fun GuildCoinWalletPill(
    coins: Int,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val animatedCoins by animateIntAsState(
        targetValue = coins,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "guild_coins_counter",
    )
    var lastSeenCoins by remember { mutableStateOf(coins) }
    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(coins) {
        if (coins > lastSeenCoins) {
            pulseScale.animateTo(1.13f, animationSpec = tween(110))
            pulseScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
        lastSeenCoins = coins
    }

    val containerShape = RoundedCornerShape(14.dp)
    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        colors = listOf(HubPalette.Mahogany_FF2D1E1B, HubPalette.Mahogany_FF1A110F)
                    )
                )
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                GuildCoinGlyph(size = 20.dp)
                Text(
                    text = strings.digits(animatedCoins),
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.4.sp,
                    ),
                    color = BurnishedGoldBright,
                )
            }
        }
    }

    val pillModifier = modifier
        .height(48.dp)
        .scale(pulseScale.value)
        .testTag("guild_coin_wallet_pill")

    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = containerShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
            modifier = pillModifier,
            content = content,
        )
    } else {
        Surface(
            shape = containerShape,
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, BurnishedGoldBright.copy(alpha = 0.78f)),
            modifier = pillModifier,
            content = content,
        )
    }
}
