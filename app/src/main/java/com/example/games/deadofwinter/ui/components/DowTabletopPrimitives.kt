package com.example.games.deadofwinter.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.model.DowExposureFace
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.ui.DowStrings

@DrawableRes
fun dowLocationArtworkRes(locationId: String): Int = when (locationId) {
    DowBoard.COLONY_ID -> R.drawable.img_dow_colony_board
    DowBoard.POLICE -> R.drawable.img_dow_loc_police
    DowBoard.GROCERY -> R.drawable.img_dow_loc_grocery
    DowBoard.HOSPITAL -> R.drawable.img_dow_loc_hospital
    DowBoard.SCHOOL -> R.drawable.img_dow_loc_school
    DowBoard.LIBRARY -> R.drawable.img_dow_loc_library
    DowBoard.GAS -> R.drawable.img_dow_loc_gas
    DowBoard.RAXXON -> R.drawable.img_dow_loc_raxxon
    DowBoard.BANDIT_HIDEOUT -> R.drawable.img_dow_loc_bandits
    DowBoard.GRAVEYARD -> R.drawable.img_dow_loc_graveyard
    DowBoard.LONE_WOLF_DEN -> R.drawable.img_dow_loc_lone_wolf_den
    else -> R.drawable.img_dow_colony_board
}

fun dowSymbolColor(symbol: DowSymbol): Color = when (symbol) {
    DowSymbol.FOOD -> DeadOfWinterPalette.SymbolFood
    DowSymbol.FUEL -> DeadOfWinterPalette.SymbolFuel
    DowSymbol.MEDICINE -> DeadOfWinterPalette.SymbolMedicine
    DowSymbol.TOOL -> DeadOfWinterPalette.SymbolTool
    DowSymbol.WEAPON -> DeadOfWinterPalette.SymbolWeapon
    DowSymbol.SURVIVOR -> DeadOfWinterPalette.SymbolSurvivor
    DowSymbol.BULLET -> DeadOfWinterPalette.SymbolBullet
    DowSymbol.JUNK -> DeadOfWinterPalette.SymbolJunk
}

fun dowSymbolIcon(symbol: DowSymbol): ImageVector = when (symbol) {
    DowSymbol.FOOD -> Icons.Default.Restaurant
    DowSymbol.FUEL -> Icons.Default.LocalGasStation
    DowSymbol.MEDICINE -> Icons.Default.LocalHospital
    DowSymbol.TOOL -> Icons.Default.Build
    DowSymbol.WEAPON -> Icons.Default.Gavel
    DowSymbol.SURVIVOR -> Icons.Default.Person
    DowSymbol.BULLET -> Icons.Default.Security
    DowSymbol.JUNK -> Icons.Default.DeleteOutline
}

fun dowSymbolLabel(symbol: DowSymbol, strings: DowStrings): String = when (symbol) {
    DowSymbol.FOOD -> strings.t("Food", "غذا")
    DowSymbol.FUEL -> strings.t("Fuel", "سوخت")
    DowSymbol.MEDICINE -> strings.t("Medicine", "دارو")
    DowSymbol.TOOL -> strings.t("Tool", "ابزار")
    DowSymbol.WEAPON -> strings.t("Weapon", "سلاح")
    DowSymbol.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowSymbol.BULLET -> strings.t("Ammo", "مهمات")
    DowSymbol.JUNK -> strings.t("Junk", "خرت‌وپرت")
}

fun dowExposureColor(face: DowExposureFace): Color = when (face) {
    DowExposureFace.BLANK -> DeadOfWinterPalette.MoraleSafeJade
    DowExposureFace.WOUND -> DeadOfWinterPalette.BiohazardCrimson
    DowExposureFace.FROSTBITE -> DeadOfWinterPalette.FrostbiteCyan
    DowExposureFace.BITTEN -> DeadOfWinterPalette.BetrayerCrimson
}

fun dowExposureLabel(face: DowExposureFace, strings: DowStrings): String = when (face) {
    DowExposureFace.BLANK -> strings.t("Clear — Safe", "سالم — بی‌خطر")
    DowExposureFace.WOUND -> strings.t("Wound (+1)", "زخم (+۱)")
    DowExposureFace.FROSTBITE -> strings.t("Frostbite (+1)", "سرمازدگی (+۱)")
    DowExposureFace.BITTEN -> strings.t("BITTEN! Instant Death", "گازگرفتگی! مرگ فوری")
}

/**
 * Authentic physical six-sided Action Die tile with carved wooden pip dots.
 * Enforces a minimum 48dp touch target and highlights in Burnished Gold when selected.
 */
@Composable
fun DowPhysicalActionDie(
    value: Int,
    selected: Boolean,
    spent: Boolean = false,
    enabled: Boolean = true,
    dieSize: Dp = 48.dp,
    testTagName: String? = null,
    onClick: (() -> Unit)? = null,
) {
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.09f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "dow_die_scale",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            spent -> DeadOfWinterPalette.ActionDieSpent.copy(alpha = 0.45f)
            selected -> BurnishedGoldBright
            else -> DeadOfWinterPalette.ActionDieIvory
        },
        label = "dow_die_bg",
    )
    val borderColor = when {
        selected -> BurnishedGold
        spent -> DeadOfWinterPalette.FrostTableBorder
        else -> DeadOfWinterPalette.ActionDieBorder
    }
    val pipColor = if (spent) DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.45f) else DeadOfWinterPalette.ActionDiePip

    val mod = Modifier
        .scale(scale)
        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
        .size(dieSize)
        .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(10.dp))
        .clip(RoundedCornerShape(10.dp))
        .background(bgColor)
        .border(if (selected) 2.2.dp else 1.2.dp, borderColor, RoundedCornerShape(10.dp))
        .let { m -> if (testTagName != null) m.testTag(testTagName) else m }
        .let { m -> if (onClick != null && enabled && !spent) m.clickable(onClick = onClick) else m }

    Box(modifier = mod, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(dieSize * 0.72f)) {
            val r = size.minDimension * 0.11f
            val l = size.width * 0.22f
            val c = size.width * 0.50f
            val ri = size.width * 0.78f
            val t = size.height * 0.22f
            val m = size.height * 0.50f
            val b = size.height * 0.78f
            val pips = when (value.coerceIn(1, 6)) {
                1 -> listOf(Offset(c, m))
                2 -> listOf(Offset(l, t), Offset(ri, b))
                3 -> listOf(Offset(l, t), Offset(c, m), Offset(ri, b))
                4 -> listOf(Offset(l, t), Offset(ri, t), Offset(l, b), Offset(ri, b))
                5 -> listOf(Offset(l, t), Offset(ri, t), Offset(c, m), Offset(l, b), Offset(ri, b))
                else -> listOf(Offset(l, t), Offset(ri, t), Offset(l, m), Offset(ri, m), Offset(l, b), Offset(ri, b))
            }
            pips.forEach { pos ->
                drawCircle(color = pipColor, radius = r, center = pos)
            }
        }
    }
}

/**
 * Compact board-game token badge used on the Colony Board, Location Cards, and HUD.
 */
@Composable
fun DowTokenPill(
    icon: ImageVector,
    valueText: String,
    tint: Color,
    contentDescription: String,
    modifier: Modifier = Modifier,
    containerColor: Color = tint.copy(alpha = 0.16f),
    labelText: String? = null,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = if (labelText != null) "$labelText $valueText" else valueText,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Miniature survivor standee token placed directly on the Colony or outer Location cards.
 */
@Composable
fun DowSurvivorStandeeChip(
    name: String,
    cardId: String,
    playerColorIndex: Int,
    wounds: Int,
    frostbite: Int,
    selected: Boolean,
    isLeader: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val standeeColor = DeadOfWinterPalette.standeeColor(playerColorIndex)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) BurnishedGoldBright else DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.4.dp,
            color = if (selected) BurnishedGold else standeeColor,
        ),
        shadowElevation = if (selected) 4.dp else 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            DowSurvivorPortraitDisc(
                cardId = cardId,
                displayName = name,
                playerColorIndex = playerColorIndex,
                size = 32.dp,
                selected = selected,
            )
            Text(
                text = if (isLeader) "★ ${name.substringBefore(" ")}" else name.substringBefore(" "),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val isPersian = LocalAppStrings.current.isPersian
            if (wounds > 0) {
                Icon(
                    imageVector = Icons.Default.Favorite,
                    contentDescription = if (isPersian) "زخم‌ها" else "Wounds",
                    tint = DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.size(11.dp),
                )
            }
            if (frostbite > 0) {
                Icon(
                    imageVector = Icons.Default.AcUnit,
                    contentDescription = if (isPersian) "سرمازدگی" else "Frostbite",
                    tint = DeadOfWinterPalette.FrostbiteCyan,
                    modifier = Modifier.size(11.dp),
                )
            }
        }
    }
}

/**
 * Physical socket strip visualizing Zombie slots and wooden Barricade planks at an entrance or location.
 */
@Composable
fun DowEntranceSocketRow(
    zombies: Int,
    barricades: Int,
    capacity: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val slots = capacity.coerceAtLeast(1)
        for (i in 0 until slots) {
            val isZombie = i < zombies
            val isBarricade = !isZombie && i < zombies + barricades
            val fill = when {
                isZombie -> DeadOfWinterPalette.BiohazardCrimson
                isBarricade -> DeadOfWinterPalette.BarricadeTimber
                else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f)
            }
            val border = when {
                isZombie -> DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.7f)
                isBarricade -> BurnishedGoldBright
                else -> DeadOfWinterPalette.FrostTableBorder
            }
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(fill)
                    .border(1.dp, border, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center,
            ) {
                if (isZombie) {
                    val isPersian = LocalAppStrings.current.isPersian
                    Icon(
                        imageVector = Icons.Default.Warning,
                        contentDescription = if (isPersian) "زامبی" else "Zombie",
                        tint = DeadOfWinterPalette.SnowdriftPaper,
                        modifier = Modifier.size(10.dp),
                    )
                } else if (isBarricade) {
                    Box(
                        modifier = Modifier
                            .size(width = 10.dp, height = 3.dp)
                            .background(DeadOfWinterPalette.SnowdriftPaper),
                    )
                }
            }
        }
        if (zombies > slots) {
            Spacer(Modifier.width(2.dp))
            Text(
                text = "+${zombies - slots}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.BiohazardCrimson,
            )
        }
    }
}

@Composable
fun DowNoiseBadge(noise: Int, strings: DowStrings) {
    if (noise <= 0) return
    DowTokenPill(
        icon = Icons.AutoMirrored.Filled.VolumeUp,
        valueText = strings.number(noise),
        tint = DeadOfWinterPalette.NoiseAmber,
        contentDescription = strings.noise,
    )
}
