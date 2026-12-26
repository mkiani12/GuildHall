package com.example.games.powergrid.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens

/** Hand-drawn fuel glyphs: coal lumps, oil drop, waste/recycle, uranium atom, hybrid split. */
@Composable
fun PowerGridResourceGlyph(
    resource: PowerGridResource,
    modifier: Modifier = Modifier,
    tint: Color = PowerGridTokens.WarmIvory,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.1f, cap = StrokeCap.Round)
        when (resource) {
            PowerGridResource.COAL -> {
                drawCircle(tint, radius = w * 0.2f, center = Offset(w * 0.34f, h * 0.58f))
                drawCircle(tint.copy(alpha = 0.86f), radius = w * 0.18f, center = Offset(w * 0.64f, h * 0.56f))
                drawCircle(tint.copy(alpha = 0.78f), radius = w * 0.15f, center = Offset(w * 0.5f, h * 0.34f))
                drawCircle(tint.copy(alpha = 0.35f), radius = w * 0.06f, center = Offset(w * 0.28f, h * 0.48f))
            }
            PowerGridResource.OIL -> {
                val drop = Path().apply {
                    moveTo(w * 0.5f, h * 0.12f)
                    cubicTo(w * 0.78f, h * 0.44f, w * 0.82f, h * 0.6f, w * 0.72f, h * 0.78f)
                    cubicTo(w * 0.62f, h * 0.92f, w * 0.38f, h * 0.92f, w * 0.28f, h * 0.78f)
                    cubicTo(w * 0.18f, h * 0.6f, w * 0.22f, h * 0.44f, w * 0.5f, h * 0.12f)
                    close()
                }
                drawPath(drop, tint)
                drawCircle(PowerGridTokens.WarmIvory.copy(alpha = 0.45f), radius = w * 0.07f, center = Offset(w * 0.4f, h * 0.62f))
            }
            PowerGridResource.GARBAGE -> {
                val bin = Path().apply {
                    moveTo(w * 0.24f, h * 0.32f)
                    lineTo(w * 0.76f, h * 0.32f)
                    lineTo(w * 0.68f, h * 0.86f)
                    lineTo(w * 0.32f, h * 0.86f)
                    close()
                }
                drawPath(bin, tint.copy(alpha = 0.82f))
                drawLine(tint, Offset(w * 0.2f, h * 0.28f), Offset(w * 0.8f, h * 0.28f), strokeWidth = w * 0.1f, cap = StrokeCap.Round)
                drawLine(tint, Offset(w * 0.4f, h * 0.2f), Offset(w * 0.6f, h * 0.2f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
                drawLine(PowerGridTokens.Obsidian, Offset(w * 0.42f, h * 0.46f), Offset(w * 0.44f, h * 0.72f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
                drawLine(PowerGridTokens.Obsidian, Offset(w * 0.58f, h * 0.46f), Offset(w * 0.56f, h * 0.72f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
            }
            PowerGridResource.URANIUM -> {
                drawCircle(tint, radius = w * 0.12f, center = Offset(w * 0.5f, h * 0.5f))
                for (angle in listOf(0f, 60f, 120f)) {
                    val rad = Math.toRadians(angle.toDouble())
                    val dx = (w * 0.34f * kotlin.math.cos(rad)).toFloat()
                    val dy = (h * 0.34f * kotlin.math.sin(rad)).toFloat()
                    drawLine(tint.copy(alpha = 0.85f), Offset(w * 0.5f - dx, h * 0.5f - dy), Offset(w * 0.5f + dx, h * 0.5f + dy), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
                }
                drawCircle(PowerGridTokens.Obsidian, radius = w * 0.05f, center = Offset(w * 0.5f, h * 0.5f))
            }
        }
    }
}

@Composable
fun PowerGridResourceToken(
    resource: PowerGridResource,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    count: Int? = null,
    selected: Boolean = false,
    dimmed: Boolean = false,
    testTag: String? = null,
) {
    val base = PowerGridTokens.resourceColor(resource)
    val light = PowerGridTokens.resourceLight(resource)
    val selectedRing = PowerGridTokens.accentGold
    Box(
        modifier = modifier
            .size(size)
            .let { if (testTag != null) it.testTag(testTag) else it },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(size * 0.02f)) {
            val radius = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(light, base, base.copy(alpha = 0.92f)),
                    center = Offset(center.x - radius * 0.3f, center.y - radius * 0.32f),
                    radius = radius * 1.5f,
                ),
                radius = radius,
                center = center,
                alpha = if (dimmed) 0.45f else 1f,
            )
            drawCircle(
                color = if (selected) selectedRing else PowerGridTokens.WarmIvory.copy(alpha = 0.65f),
                radius = radius,
                center = center,
                style = Stroke(width = if (selected) radius * 0.16f else radius * 0.08f),
            )
        }
        PowerGridResourceGlyph(
            resource = resource,
            modifier = Modifier.fillMaxSize(0.56f),
            tint = PowerGridTokens.WarmIvory.copy(alpha = if (dimmed) 0.55f else 1f),
        )
        if (count != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.54f)
                    .clip(CircleShape)
                    .background(PowerGridTokens.Obsidian)
                    .border(1.dp, PowerGridTokens.BrassPale, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = count.toString(),
                    color = PowerGridTokens.BrassPale,
                    fontSize = (size.value * 0.24f).coerceIn(7f, 13f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    lineHeight = (size.value * 0.28f).sp,
                )
            }
        }
    }
}

@Composable
fun PowerGridPill(
    text: String,
    modifier: Modifier = Modifier,
    accent: Color = PowerGridTokens.accentGold,
    filled: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = if (filled) accent else accent.copy(alpha = 0.14f),
        border = androidx.compose.foundation.BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
    ) {
        Text(
            text = text,
            color = if (filled) PowerGridTokens.Obsidian else accent,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

/**
 * Power plant card used in the market, owned-plant rack and auction dialog.
 * Face-down cards render the blueprint lightning back.
 */
@Composable
fun PowerGridPlantCard(
    plantId: String,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
    minBid: Int? = null,
    faceDown: Boolean = false,
    selected: Boolean = false,
    affordable: Boolean = true,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
    testTag: String? = null,
) {
    val plant = PowerGridPlantCatalog.plantById(plantId)
    val accent = plant?.let { PowerGridTokens.plantTypeInk(it.type) } ?: PowerGridTokens.boardCopperDeep
    val shape = RoundedCornerShape(if (compact) 12.dp else 16.dp)
    val borderColor = when {
        selected -> PowerGridTokens.accentGold
        faceDown -> PowerGridTokens.uiBorder
        else -> accent.copy(alpha = 0.8f)
    }
    val baseModifier = modifier
        .clip(shape)
        .background(
            Brush.verticalGradient(
                listOf(
                    if (faceDown) PowerGridTokens.BlueprintTeal else PowerGridTokens.boardPaper,
                    if (faceDown) PowerGridTokens.BlueprintNavy else PowerGridTokens.boardPaperShade,
                ),
            ),
        )
        .border(if (selected) 2.dp else 1.2.dp, borderColor, shape)
        .let { if (onClick != null) it.clickable(enabled = affordable, onClick = onClick) else it }
        .let { if (testTag != null) it.testTag(testTag) else it }
        .heightIn(min = if (compact) 72.dp else 116.dp)
        .padding(if (compact) 8.dp else 10.dp)

    if (faceDown || plant == null) {
        Column(
            modifier = baseModifier,
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = PowerGridTokens.BrassBright.copy(alpha = 0.8f),
                modifier = Modifier.size(if (compact) 22.dp else 30.dp),
            )
            Text(
                text = strings.t("FUTURE", "آینده"),
                color = PowerGridTokens.BrassBright.copy(alpha = 0.85f),
                fontSize = if (compact) 7.5.sp else 9.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = if (strings.isPersian) 0.sp else 1.2.sp,
            )
            if (!compact) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = PowerGridTokens.WarmIvoryMuted.copy(alpha = 0.45f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        return
    }

    Column(
        modifier = baseModifier,
        verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = plant.number.toString().padStart(2, '0'),
                color = if (affordable) accent else PowerGridTokens.boardRed,
                fontFamily = PowerGridTokens.monoFont(),
                fontWeight = FontWeight.Black,
                fontSize = if (compact) 16.sp else 22.sp,
                lineHeight = if (compact) 18.sp else 24.sp,
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.16f),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, accent.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = strings.plantType(plant.type),
                    color = accent,
                    fontSize = if (compact) 7.5.sp else 8.5.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = PowerGridTokens.boardAmberInk,
                modifier = Modifier.size(if (compact) 13.dp else 16.dp),
            )
            Text(
                text = strings.t("${plant.production} cities", "${strings.digits(plant.production)} شهر"),
                color = PowerGridTokens.boardInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = if (compact) 10.sp else 11.5.sp,
                maxLines = 1,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (plant.type.isRenewable) {
                PowerGridPill(
                    text = strings.t("FREE", "رایگان"),
                    accent = accent,
                )
            } else {
                val fuelResource = when (plant.type) {
                    com.example.games.powergrid.model.PowerGridPlantType.COAL -> PowerGridResource.COAL
                    com.example.games.powergrid.model.PowerGridPlantType.OIL -> PowerGridResource.OIL
                    com.example.games.powergrid.model.PowerGridPlantType.GARBAGE -> PowerGridResource.GARBAGE
                    com.example.games.powergrid.model.PowerGridPlantType.URANIUM -> PowerGridResource.URANIUM
                    else -> PowerGridResource.OIL
                }
                if (plant.type == com.example.games.powergrid.model.PowerGridPlantType.HYBRID) {
                    PowerGridResourceToken(resource = PowerGridResource.COAL, size = if (compact) 16.dp else 19.dp)
                    PowerGridResourceToken(resource = PowerGridResource.OIL, size = if (compact) 16.dp else 19.dp)
                    Text(
                        text = "×${plant.resourceCost}",
                        color = PowerGridTokens.boardInk,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 9.sp else 10.5.sp,
                    )
                } else {
                    PowerGridResourceToken(resource = fuelResource, size = if (compact) 17.dp else 20.dp)
                    Text(
                        text = "×${plant.resourceCost}",
                        color = PowerGridTokens.boardInk,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 9.sp else 10.5.sp,
                    )
                }
            }
        }
        if (!compact) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.t("MIN BID", "حداقل"),
                    color = PowerGridTokens.boardInkMuted,
                    fontSize = 7.5.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                )
                Text(
                    text = strings.money(minBid ?: plant.number),
                    color = if (affordable) PowerGridTokens.boardCopperDeep else PowerGridTokens.boardRed,
                    fontFamily = PowerGridTokens.monoFont(),
                    fontWeight = FontWeight.Black,
                    fontSize = 10.5.sp,
                )
            }
        }
    }
}

@Composable
fun PowerGridSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
) {
    val isPersianText = LocalLayoutDirection.current == LayoutDirection.Rtl ||
        text.any { it in '\u0600'..'\u06FF' }
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (isPersianText) text else text.uppercase(),
            color = PowerGridTokens.accentGold,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (isPersianText) 0.sp else 1.4.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                color = PowerGridTokens.uiTextMuted,
                fontFamily = PowerGridTokens.monoFont(),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun PowerGridPanelSurface(
    modifier: Modifier = Modifier,
    accent: Color = PowerGridTokens.accentGold,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = PowerGridTokens.uiSurface,
        border = androidx.compose.foundation.BorderStroke(1.1.dp, accent.copy(alpha = 0.45f)),
        tonalElevation = 2.dp,
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            content()
        }
    }
}

@Composable
fun PowerGridEnergyBar(
    label: String,
    value: String,
    progress: Float,
    modifier: Modifier = Modifier,
    accent: Color = PowerGridTokens.accentGold,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, color = PowerGridTokens.uiTextMuted, fontSize = 9.5.sp, fontWeight = FontWeight.Bold)
            Text(value, color = accent, fontFamily = PowerGridTokens.monoFont(), fontSize = 10.sp, fontWeight = FontWeight.Black)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 6.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(PowerGridTokens.uiHairline),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0f, 1f))
                    .heightIn(min = 6.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(accent),
            )
        }
    }
}

@Composable
fun PowerGridEmptyState(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        color = PowerGridTokens.uiTextMuted,
        style = MaterialTheme.typography.bodySmall,
        textAlign = TextAlign.Center,
        modifier = modifier.fillMaxWidth().padding(14.dp),
    )
}
