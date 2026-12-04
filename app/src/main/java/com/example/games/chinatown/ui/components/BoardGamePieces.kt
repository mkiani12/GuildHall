package com.example.games.chinatown.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.ParchmentSurface
import com.example.games.chinatown.engine.ChinatownBoardLayout
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType

/**
 * Gilded lacquer pill allowing instant 1-tap toggle between English (LTR) and Persian (RTL).
 */
@Composable
fun LanguageTogglePill(
    currentLanguage: AppLanguage,
    isCurrentlyPersian: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = {
            val next = if (isCurrentlyPersian) AppLanguage.ENGLISH else AppLanguage.PERSIAN
            onSelectLanguage(next)
        },
        shape = RoundedCornerShape(20.dp),
        color = MahoganyInk.copy(alpha = 0.92f),
        border = BorderStroke(1.2.dp, BurnishedGold),
        modifier = modifier.testTag("language_toggle_pill"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Translate,
                contentDescription = "Switch language",
                tint = BurnishedGoldBright,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = if (isCurrentlyPersian) "EN" else "فارسی",
                style = MaterialTheme.typography.labelMedium,
                color = IvoryCardSurface,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

/**
 * Tactile die-cut cardboard Shop Tile Token matching the physical Chinatown game tiles.
 */
@Composable
fun ShopTileToken(
    businessType: BusinessType,
    count: Int = 1,
    selected: Boolean = false,
    badgeLabel: String? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val baseColor = Color(businessType.colorHex)
    val maxPayout = ChinatownEngine.payoutFor(businessType, businessType.maxSize)
    val tileSurface = when {
        selected && isDark -> Color(0xFF3E291D)
        selected -> BurnishedGoldContainer
        isDark -> Color(0xFF2B1E1A)
        else -> IvoryCardSurface
    }

    val cardModifier = modifier
        .width(104.dp)
        .shadow(if (selected) 6.dp else 2.dp, RoundedCornerShape(12.dp))
        .clip(RoundedCornerShape(12.dp))
        .background(tileSurface)
        .border(
            width = if (selected) 2.2.dp else 1.2.dp,
            color = if (selected) LacquerRed else baseColor.copy(alpha = if (isDark) 0.82f else 0.7f),
            shape = RoundedCornerShape(12.dp),
        )
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)

    Column(
        modifier = cardModifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Colored Awning Header Strip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(baseColor)
                .padding(horizontal = 6.dp, vertical = 4.dp),
        ) {
            Text(
                text = strings.businessName(businessType),
                style = MaterialTheme.typography.labelSmall,
                color = IvoryCardSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterStart),
            )
            val badge = badgeLabel ?: if (count > 1) "×${strings.digits(count)}" else null
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MahoganyInk.copy(alpha = 0.85f),
                    modifier = Modifier.align(Alignment.CenterEnd),
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
            }
        }

        // Emblem Medallion
        Box(
            modifier = Modifier
                .padding(top = 6.dp, bottom = 4.dp)
                .size(34.dp)
                .clip(CircleShape)
                .background(baseColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            BusinessEmblemIcon(
                businessType = businessType,
                tint = baseColor,
                size = 24.dp,
            )
        }

        // Size Pips (3 to 6 dots)
        Row(
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            repeat(businessType.maxSize) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(baseColor)
                )
            }
        }

        Spacer(Modifier.height(3.dp))
        Text(
            text = strings.formatShortUsd(maxPayout),
            style = MaterialTheme.typography.labelSmall,
            color = if (isDark) BurnishedGoldBright else BurnishedGold,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 5.dp),
        )
    }
}

/**
 * Vintage Property Deed Card for Phase 1 (Deal Lots).
 * Tapping selects the lot and zooms the city map to that plot's block.
 */
@Composable
fun BuildingDeedCard(
    lotId: Int,
    selected: Boolean,
    onClick: () -> Unit,
    builtBusiness: BusinessType? = null,
    selectedColor: Color = LacquerRed,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val spec = ChinatownBoardLayout.lotById[lotId]
    val blockLetter = spec?.let { strings.blockLetter(it.blockId) } ?: ""
    val blockName = spec?.let { strings.blockName(it.blockId) } ?: ""
    val unselectedBg = if (isDark) Color(0xFF2B1E1A) else IvoryCardSurface
    val unselectedBorder = if (isDark) BurnishedGold.copy(alpha = 0.42f) else HairlineSepia
    val unselectedInk = if (isDark) IvoryCardSurface else MahoganyInk
    val unselectedSubInk = if (isDark) Color(0xFFD5C1AE) else Color(0xFF5D4837)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) selectedColor else unselectedBg,
        border = BorderStroke(
            width = if (selected) 2.2.dp else 1.2.dp,
            color = if (selected) BurnishedGoldBright else unselectedBorder,
        ),
        shadowElevation = if (selected) 5.dp else 1.5.dp,
        modifier = modifier
            .width(96.dp)
            .testTag("keep_lot_chip_$lotId"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (selected) BurnishedGoldBright else if (isDark) Color(0xFF3E2C25) else ParchmentSurface,
                ) {
                    Text(
                        text = blockLetter,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) MahoganyInk else if (isDark) BurnishedGoldBright else MahoganyInk,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                    )
                }
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(14.dp),
                    )
                } else if (builtBusiness != null) {
                    BusinessEmblemIcon(
                        businessType = builtBusiness,
                        tint = Color(builtBusiness.colorHex),
                        size = 14.dp,
                    )
                }
            }
            Text(
                text = strings.digits(lotId),
                style = MaterialTheme.typography.headlineMedium,
                color = if (selected) IvoryCardSurface else unselectedInk,
                fontWeight = FontWeight.Bold,
            )
            if (builtBusiness != null) {
                Surface(
                    shape = RoundedCornerShape(5.dp),
                    color = if (selected) MahoganyInk.copy(alpha = 0.72f) else Color(builtBusiness.colorHex).copy(alpha = if (isDark) 0.28f else 0.16f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        BusinessEmblemIcon(
                            businessType = builtBusiness,
                            tint = if (selected) BurnishedGoldBright else Color(builtBusiness.colorHex),
                            size = 10.dp,
                        )
                        Text(
                            text = strings.businessShort(builtBusiness),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) IvoryCardSurface else if (isDark) IvoryCardSurface else Color(builtBusiness.colorHex),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Text(
                    text = blockName,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) IvoryCardSurface.copy(alpha = 0.90f) else unselectedSubInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun BusinessEmblemIcon(
    businessType: BusinessType,
    tint: Color,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(size)) {
        drawBusinessEmblem(
            businessType = businessType,
            center = Offset(this.size.width / 2f, this.size.height / 2f),
            radius = this.size.minDimension * 0.44f,
            color = tint,
        )
    }
}

/**
 * Shared procedural vector emblems for all 12 Chinatown businesses.
 * Used crisply both on UI tile cards and at high magnification on the physical City Board Canvas.
 */
fun DrawScope.drawBusinessEmblem(
    businessType: BusinessType,
    center: Offset,
    radius: Float,
    color: Color,
) {
    val strokeW = (radius * 0.17f).coerceAtLeast(1.4f)
    when (businessType) {
        BusinessType.PHOTO_STUDIO -> {
            // Classic rangefinder camera body + lens
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - radius * 0.85f, center.y - radius * 0.50f),
                size = Size(radius * 1.7f, radius * 1.15f),
                cornerRadius = CornerRadius(radius * 0.2f, radius * 0.2f),
                style = Stroke(strokeW),
            )
            drawRect(
                color = color,
                topLeft = Offset(center.x - radius * 0.35f, center.y - radius * 0.78f),
                size = Size(radius * 0.7f, radius * 0.28f),
            )
            drawCircle(color = color, radius = radius * 0.32f, center = Offset(center.x, center.y + radius * 0.08f), style = Stroke(strokeW))
            drawCircle(color = color, radius = radius * 0.12f, center = Offset(center.x, center.y + radius * 0.08f))
        }
        BusinessType.TEA_HOUSE -> {
            // Teacup bowl + lid steam curves
            val cupPath = Path().apply {
                moveTo(center.x - radius * 0.72f, center.y - radius * 0.1f)
                lineTo(center.x + radius * 0.72f, center.y - radius * 0.1f)
                cubicTo(
                    center.x + radius * 0.65f, center.y + radius * 0.75f,
                    center.x - radius * 0.65f, center.y + radius * 0.75f,
                    center.x - radius * 0.72f, center.y - radius * 0.1f,
                )
                close()
            }
            drawPath(cupPath, color = color)
            // Saucer
            drawLine(
                color = color,
                start = Offset(center.x - radius * 0.8f, center.y + radius * 0.72f),
                end = Offset(center.x + radius * 0.8f, center.y + radius * 0.72f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            // Two steam wisps
            drawLine(
                color = color,
                start = Offset(center.x - radius * 0.24f, center.y - radius * 0.32f),
                end = Offset(center.x - radius * 0.18f, center.y - radius * 0.78f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = color,
                start = Offset(center.x + radius * 0.22f, center.y - radius * 0.32f),
                end = Offset(center.x + radius * 0.28f, center.y - radius * 0.78f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round,
            )
        }
        BusinessType.JEWELLERY -> {
            // Faceted gemstone diamond
            val gem = Path().apply {
                moveTo(center.x - radius * 0.55f, center.y - radius * 0.65f)
                lineTo(center.x + radius * 0.55f, center.y - radius * 0.65f)
                lineTo(center.x + radius * 0.90f, center.y - radius * 0.15f)
                lineTo(center.x, center.y + radius * 0.85f)
                lineTo(center.x - radius * 0.90f, center.y - radius * 0.15f)
                close()
            }
            drawPath(gem, color = color, style = Stroke(strokeW))
            drawLine(color, Offset(center.x - radius * 0.85f, center.y - radius * 0.15f), Offset(center.x + radius * 0.85f, center.y - radius * 0.15f), strokeW * 0.85f)
            drawLine(color, Offset(center.x, center.y + radius * 0.82f), Offset(center.x - radius * 0.32f, center.y - radius * 0.15f), strokeW * 0.75f)
            drawLine(color, Offset(center.x, center.y + radius * 0.82f), Offset(center.x + radius * 0.32f, center.y - radius * 0.15f), strokeW * 0.75f)
        }
        BusinessType.FLORIST -> {
            // 5-petal blossom + golden center
            val petalDist = radius * 0.42f
            val petalR = radius * 0.32f
            for (i in 0 until 5) {
                val angle = Math.toRadians((i * 72.0) - 90.0)
                val px = center.x + (kotlin.math.cos(angle) * petalDist).toFloat()
                val py = center.y + (kotlin.math.sin(angle) * petalDist).toFloat()
                drawCircle(color = color, radius = petalR, center = Offset(px, py))
            }
            drawCircle(color = IvoryCardSurface, radius = radius * 0.22f, center = center)
        }
        BusinessType.TAKE_OUT -> {
            // Classic Chinatown oyster-pail takeout box + chopsticks
            val box = Path().apply {
                moveTo(center.x - radius * 0.68f, center.y - radius * 0.25f)
                lineTo(center.x + radius * 0.68f, center.y - radius * 0.25f)
                lineTo(center.x + radius * 0.48f, center.y + radius * 0.75f)
                lineTo(center.x - radius * 0.48f, center.y + radius * 0.75f)
                close()
            }
            drawPath(box, color = color)
            // Chopsticks poking out
            drawLine(color, Offset(center.x - radius * 0.2f, center.y - radius * 0.25f), Offset(center.x - radius * 0.65f, center.y - radius * 0.85f), strokeW, StrokeCap.Round)
            drawLine(color, Offset(center.x + radius * 0.15f, center.y - radius * 0.25f), Offset(center.x + radius * 0.62f, center.y - radius * 0.85f), strokeW, StrokeCap.Round)
        }
        BusinessType.TROPICAL_FISH -> {
            // Graceful koi / angelfish silhouette
            val body = Path().apply {
                moveTo(center.x - radius * 0.3f, center.y)
                cubicTo(center.x - radius * 0.1f, center.y - radius * 0.72f, center.x + radius * 0.75f, center.y - radius * 0.55f, center.x + radius * 0.88f, center.y)
                cubicTo(center.x + radius * 0.75f, center.y + radius * 0.55f, center.x - radius * 0.1f, center.y + radius * 0.72f, center.x - radius * 0.3f, center.y)
                close()
            }
            val tail = Path().apply {
                moveTo(center.x - radius * 0.25f, center.y)
                lineTo(center.x - radius * 0.88f, center.y - radius * 0.52f)
                lineTo(center.x - radius * 0.70f, center.y)
                lineTo(center.x - radius * 0.88f, center.y + radius * 0.52f)
                close()
            }
            drawPath(body, color = color)
            drawPath(tail, color = color)
            drawCircle(color = IvoryCardSurface, radius = radius * 0.11f, center = Offset(center.x + radius * 0.48f, center.y - radius * 0.12f))
        }
        BusinessType.LAUNDRY -> {
            // Classic iron silhouette
            val iron = Path().apply {
                moveTo(center.x - radius * 0.82f, center.y + radius * 0.55f)
                lineTo(center.x + radius * 0.82f, center.y + radius * 0.55f)
                lineTo(center.x + radius * 0.68f, center.y - radius * 0.05f)
                cubicTo(center.x + radius * 0.1f, center.y - radius * 0.12f, center.x - radius * 0.55f, center.y + radius * 0.05f, center.x - radius * 0.82f, center.y + radius * 0.55f)
                close()
            }
            drawPath(iron, color = color)
            // Handle
            drawLine(color, Offset(center.x - radius * 0.25f, center.y - radius * 0.05f), Offset(center.x + radius * 0.55f, center.y - radius * 0.55f), strokeW, StrokeCap.Round)
            drawLine(color, Offset(center.x + radius * 0.55f, center.y - radius * 0.55f), Offset(center.x + radius * 0.68f, center.y - radius * 0.05f), strokeW, StrokeCap.Round)
        }
        BusinessType.SEAFOOD -> {
            // Double wave + fish hook / crest
            val fish = Path().apply {
                moveTo(center.x - radius * 0.78f, center.y - radius * 0.15f)
                cubicTo(center.x - radius * 0.2f, center.y - radius * 0.75f, center.x + radius * 0.55f, center.y - radius * 0.65f, center.x + radius * 0.82f, center.y - radius * 0.15f)
                cubicTo(center.x + radius * 0.45f, center.y + radius * 0.35f, center.x - radius * 0.2f, center.y + radius * 0.35f, center.x - radius * 0.78f, center.y - radius * 0.15f)
                close()
            }
            drawPath(fish, color = color)
            drawLine(color, Offset(center.x - radius * 0.75f, center.y + radius * 0.62f), Offset(center.x + radius * 0.75f, center.y + radius * 0.62f), strokeW, StrokeCap.Round)
            drawCircle(color = IvoryCardSurface, radius = radius * 0.1f, center = Offset(center.x + radius * 0.45f, center.y - radius * 0.22f))
        }
        BusinessType.DIM_SUM -> {
            // Steaming bamboo basket + dumplings
            drawRoundRect(
                color = color,
                topLeft = Offset(center.x - radius * 0.78f, center.y + radius * 0.05f),
                size = Size(radius * 1.56f, radius * 0.62f),
                cornerRadius = CornerRadius(radius * 0.18f, radius * 0.18f),
            )
            // Three steamed buns peeking out
            drawCircle(color = color, radius = radius * 0.26f, center = Offset(center.x - radius * 0.38f, center.y - radius * 0.08f))
            drawCircle(color = color, radius = radius * 0.28f, center = Offset(center.x, center.y - radius * 0.18f))
            drawCircle(color = color, radius = radius * 0.26f, center = Offset(center.x + radius * 0.38f, center.y - radius * 0.08f))
            drawLine(color, Offset(center.x, center.y - radius * 0.56f), Offset(center.x, center.y - radius * 0.85f), strokeW * 0.8f, StrokeCap.Round)
        }
        BusinessType.ANTIQUES -> {
            // Ming porcelain vase silhouette
            val vase = Path().apply {
                moveTo(center.x - radius * 0.32f, center.y - radius * 0.82f)
                lineTo(center.x + radius * 0.32f, center.y - radius * 0.82f)
                lineTo(center.x + radius * 0.22f, center.y - radius * 0.42f)
                cubicTo(center.x + radius * 0.75f, center.y - radius * 0.15f, center.x + radius * 0.72f, center.y + radius * 0.45f, center.x + radius * 0.38f, center.y + radius * 0.82f)
                lineTo(center.x - radius * 0.38f, center.y + radius * 0.82f)
                cubicTo(center.x - radius * 0.72f, center.y + radius * 0.45f, center.x - radius * 0.75f, center.y - radius * 0.15f, center.x - radius * 0.22f, center.y - radius * 0.42f)
                close()
            }
            drawPath(vase, color = color)
        }
        BusinessType.FACTORY -> {
            // Sawtooth industrial roof + smokestack
            val bldg = Path().apply {
                moveTo(center.x - radius * 0.82f, center.y + radius * 0.72f)
                lineTo(center.x - radius * 0.82f, center.y - radius * 0.12f)
                lineTo(center.x - radius * 0.22f, center.y + radius * 0.22f)
                lineTo(center.x - radius * 0.22f, center.y - radius * 0.12f)
                lineTo(center.x + radius * 0.38f, center.y + radius * 0.22f)
                lineTo(center.x + radius * 0.38f, center.y - radius * 0.72f)
                lineTo(center.x + radius * 0.78f, center.y - radius * 0.72f)
                lineTo(center.x + radius * 0.78f, center.y + radius * 0.72f)
                close()
            }
            drawPath(bldg, color = color)
        }
        BusinessType.RESTAURANT -> {
            // Ornate tiered Chinatown pagoda roof
            val roof1 = Path().apply {
                moveTo(center.x, center.y - radius * 0.85f)
                lineTo(center.x + radius * 0.68f, center.y - radius * 0.28f)
                lineTo(center.x - radius * 0.68f, center.y - radius * 0.28f)
                close()
            }
            val roof2 = Path().apply {
                moveTo(center.x - radius * 0.52f, center.y - radius * 0.22f)
                lineTo(center.x + radius * 0.52f, center.y - radius * 0.22f)
                lineTo(center.x + radius * 0.88f, center.y + radius * 0.22f)
                lineTo(center.x - radius * 0.88f, center.y + radius * 0.22f)
                close()
            }
            drawPath(roof1, color = color)
            drawPath(roof2, color = color)
            drawRect(
                color = color,
                topLeft = Offset(center.x - radius * 0.52f, center.y + radius * 0.26f),
                size = Size(radius * 1.04f, radius * 0.52f),
            )
        }
    }
}
