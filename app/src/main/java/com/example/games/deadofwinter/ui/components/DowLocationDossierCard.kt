package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.JetBrainsMonoFontFamily
import com.example.core.ui.AsyncDrawableImage
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * The full "field dossier" location card for the tabletop board mode: paper stock, numbered
 * nameplate with printed item pips, a 3:2 photo window (original vector art for the Grocery
 * Store, local photo for the other sites), four dashed standee sockets, a hazard band with
 * three shared zombie/barricade sockets, and a dark search well with the deck stack and three
 * noise ears (engine cap 3).
 *
 * Socket counts follow engine truth, not the physical card motifs: survivor capacity 4
 * (`DowBoard`), zombie capacity 3, noise cap 3 (`DowEngine.MAX_LOCATION_NOISE`).
 * Interactive zones report their bounds through [zoneBounds]; the board camera owns all
 * gestures (pinch, double-tap zoom, delayed zone taps) so zooming never fights the zones.
 */
@Composable
fun DowLocationDossierCard(
    def: DowLocationDef,
    locState: DowLocationState,
    state: DowGameState,
    locationNumber: Int,
    selectedSurvivorId: String?,
    isFocused: Boolean,
    strings: DowStrings,
    animationsEnabled: Boolean,
    modifier: Modifier = Modifier,
    zoneBounds: DowDossierZoneBounds? = null,
) {
    val p = DeadOfWinterPalette
    val occupants = state.survivorsAt(def.id)
    val name = if (strings.isPersian) def.nameFa else def.nameEn
    val scarcity = DowItems.scarcityOrder(def.id)
    val dangerFull = def.zombieCapacity > 0 && locState.zombies >= def.zombieCapacity
    val numberText = locationNumber.toString().padStart(2, '0')

    Surface(
        modifier = modifier
            .shadow(if (isFocused) 10.dp else 5.dp, RoundedCornerShape(12.dp))
            .testTag("dow_dossier_card_${def.id}"),
        shape = RoundedCornerShape(12.dp),
        color = p.SnowdriftPaper,
        border = BorderStroke(
            width = if (isFocused) 2.4.dp else 1.2.dp,
            color = when {
                isFocused -> BurnishedGoldBright
                dangerFull -> p.BiohazardCrimson
                else -> p.SnowdriftPaperEdge
            },
        ),
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            // --- Nameplate: number box, name, printed item pips -------------------------
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = p.WeatheredInk,
                    modifier = Modifier.size(32.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = strings.digit(numberText),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = p.SnowdriftPaper,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = p.WeatheredInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (strings.isPersian) def.subtitleFa else def.subtitleEn,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        color = p.WeatheredInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    scarcity.take(4).forEach { symbol ->
                        Box(
                            modifier = Modifier
                                .size(17.dp)
                                .clip(CircleShape)
                                .background(dowSymbolColor(symbol).copy(alpha = 0.18f))
                                .border(1.dp, dowSymbolColor(symbol).copy(alpha = 0.6f), CircleShape)
                                .semantics { contentDescription = dowSymbolLabel(symbol, strings) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Canvas(modifier = Modifier.size(11.dp)) {
                                drawDossierSymbolGlyph(symbol, dowSymbolColor(symbol))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // --- Photo window with standee sockets --------------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.5f)
                    .clip(RoundedCornerShape(6.dp))
                    .border(3.dp, Color.White, RoundedCornerShape(6.dp))
                    .border(1.dp, p.WeatheredInk.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                    .onGloballyPositioned { zoneBounds?.report("photo:${def.id}", it) }
                    .testTag("dow_dossier_photo_${def.id}"),
            ) {
                if (def.id == DowBoard.GROCERY) {
                    DowGroceryStorefrontWindow(
                        persian = strings.isPersian,
                        animationsEnabled = animationsEnabled,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    AsyncDrawableImage(
                        resId = dowLocationArtworkRes(def.id),
                        contentDescription = name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.55f to Color.Transparent,
                                1f to p.FrostTableNight.copy(alpha = 0.72f),
                            ),
                        ),
                )
                if (locState.bandits > 0 || locState.specialZombies > 0) {
                    Row(
                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (locState.bandits > 0) {
                            DossierThreatChip("${strings.bandit} ${strings.digit(locState.bandits)}", p.NoiseAmber, p.WeatheredInk)
                        }
                        if (locState.specialZombies > 0) {
                            DossierThreatChip("${strings.special} ${strings.digit(locState.specialZombies)}", p.DespairViolet, p.SnowdriftPaper)
                        }
                    }
                }
                // Four dashed standee sockets along the bottom edge (engine capacity 4).
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 6.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (slot in 0 until def.survivorCapacity.coerceAtMost(4)) {
                        val occupant = occupants.getOrNull(slot)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.width(52.dp),
                        ) {
                            if (occupant != null) {
                                val (owner, surv) = occupant
                                val sDef = state.survivorCard(surv.cardId)
                                val sName = sDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .onGloballyPositioned { zoneBounds?.report("standee:${surv.instanceId}", it) }
                                        .testTag("dow_dossier_standee_${surv.instanceId}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DowSurvivorPortraitDisc(
                                        cardId = surv.cardId,
                                        displayName = sName,
                                        playerColorIndex = owner.colorIndex,
                                        size = 40.dp,
                                        selected = surv.instanceId == selectedSurvivorId,
                                    )
                                }
                                Text(
                                    text = sName.substringBefore(" "),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Canvas(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .onGloballyPositioned { zoneBounds?.report("socket:${def.id}:$slot", it) }
                                        .testTag("dow_dossier_socket_${def.id}_$slot")
                                        .semantics { contentDescription = strings.entrance },
                                ) {
                                    drawDashedSocket(
                                        center = center,
                                        radius = size.minDimension * 0.38f,
                                        color = p.SnowdriftPaper.copy(alpha = 0.75f),
                                    )
                                }
                                Spacer(Modifier.height(13.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // --- Hazard band: three shared sockets + threat stamp ------------------------
            val stamp = when {
                dangerFull -> strings.full to p.BiohazardCrimson
                locState.barricades > 0 -> strings.sealed to p.BarricadeTimber
                locState.zombies > 0 -> strings.stirring to p.NoiseAmber
                else -> strings.quiet to p.MoraleSafeJade
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .onGloballyPositioned { zoneBounds?.report("hazard:${def.id}", it) }
                    .testTag("dow_dossier_hazard_${def.id}"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(p.WeatheredInk)
                    val stripe = Path()
                    var x = -size.height
                    while (x < size.width + size.height) {
                        stripe.moveTo(x, size.height)
                        stripe.lineTo(x + size.height, 0f)
                        stripe.lineTo(x + size.height + 12f, 0f)
                        stripe.lineTo(x + 12f, size.height)
                        stripe.close()
                        x += 34f
                    }
                    drawPath(stripe, p.CautionTape.copy(alpha = 0.28f))
                }
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (slot in 0 until def.zombieCapacity.coerceAtLeast(1)) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            val c = center
                            val r = size.minDimension * 0.42f
                            when {
                                slot < locState.zombies -> {
                                    drawCircle(p.BiohazardCrimson, radius = r, center = c)
                                    drawBiohazardGlyph(c, r * 0.72f, p.SnowdriftPaper)
                                }
                                slot < locState.zombies + locState.barricades -> {
                                    drawCircle(p.BarricadeTimberDark, radius = r, center = c)
                                    rotate(-18f, pivot = c) {
                                        drawRect(p.BarricadeTimber, topLeft = Offset(c.x - r * 0.85f, c.y - r * 0.3f), size = Size(r * 1.7f, r * 0.6f))
                                    }
                                }
                                else -> {
                                    drawDashedSocket(c, r, p.SnowdriftPaper.copy(alpha = 0.55f))
                                    drawBiohazardGlyph(c, r * 0.6f, p.SnowdriftPaper.copy(alpha = 0.3f))
                                }
                            }
                        }
                    }
                    if (locState.specialZombies > 0) {
                        Canvas(modifier = Modifier.size(26.dp)) {
                            drawSpecialZombieHex(center, size.minDimension * 0.42f, p.DespairViolet)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = stamp.first.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                        color = stamp.second,
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // --- Search well: deck stack, magnifier, three noise ears ---------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(p.WeatheredCardDark)
                    .border(1.dp, p.FrostTableBorder, RoundedCornerShape(8.dp))
                    .onGloballyPositioned { zoneBounds?.report("search:${def.id}", it) }
                    .testTag("dow_dossier_search_${def.id}"),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawMagnifierGlyph(
                        center = Offset(size.width * 0.24f, size.height * 0.5f),
                        radius = size.height * 0.3f,
                        color = p.SnowdriftPaper.copy(alpha = 0.1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Canvas(modifier = Modifier.size(width = 34.dp, height = 44.dp)) {
                        val cardW = size.width * 0.72f
                        val cardH = size.height * 0.8f
                        for (i in 2 downTo 0) {
                            val off = i * 3.5f
                            drawRoundRect(
                                color = if (i == 0) p.SnowdriftPaper else p.SnowdriftPaperEdge,
                                topLeft = Offset(off, off),
                                size = Size(cardW, cardH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                            )
                            drawRoundRect(
                                color = p.WeatheredInkMuted,
                                topLeft = Offset(off, off),
                                size = Size(cardW, cardH),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
                                style = Stroke(width = 1f),
                            )
                        }
                    }
                    Column {
                        Text(
                            text = strings.search,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.SnowdriftPaper,
                        )
                        Text(
                            text = "${strings.deck} ${strings.digit(locState.itemDeck.size)}",
                            fontSize = 11.sp,
                            color = p.GlacierIce,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (ear in 0 until 3) {
                                Canvas(modifier = Modifier.size(24.dp)) {
                                    val filled = ear < locState.noise
                                    drawEarGlyph(
                                        center = center,
                                        radius = size.minDimension * 0.4f,
                                        color = if (filled) p.NoiseAmber else p.SnowdriftPaper.copy(alpha = 0.4f),
                                        filled = filled,
                                    )
                                }
                            }
                        }
                        Text(
                            text = "${strings.noise} ${strings.digit(locState.noise)} · MAX ${strings.digit(3)}",
                            fontSize = 11.sp,
                            color = if (locState.noise > 0) p.NoiseAmber else p.SnowdriftPaper.copy(alpha = 0.6f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // --- Footer: location code, capacity, handling mark ---------------------------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "L-$numberText",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 8.sp,
                    color = p.WeatheredInkMuted,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = strings.ratio(occupants.size, def.survivorCapacity),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.GlacierIceDeep,
                )
                Spacer(Modifier.width(8.dp))
                Canvas(modifier = Modifier.size(16.dp)) {
                    // Seeded coffee-ring handling mark
                    drawCircle(
                        color = p.StarvationRust.copy(alpha = 0.3f),
                        radius = size.minDimension * 0.4f,
                        style = Stroke(width = 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun DossierThreatChip(text: String, background: Color, foreground: Color) {
    Surface(shape = RoundedCornerShape(5.dp), color = background) {
        Text(
            text = text,
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = foreground,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Procedural dossier glyphs — biohazard trefoil, noise ear, magnifier, dashed socket, hex.
// ---------------------------------------------------------------------------------------------

fun DrawScope.drawDashedSocket(center: Offset, radius: Float, color: Color) {
    drawCircle(
        color = color,
        radius = radius,
        center = center,
        style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 6f), 0f)),
    )
}

fun DrawScope.drawBiohazardGlyph(center: Offset, radius: Float, color: Color) {
    val ringR = radius * 0.52f
    val dist = radius * 0.55f
    listOf(-90f, 30f, 150f).forEach { angle ->
        val rad = Math.toRadians(angle.toDouble())
        val c = Offset(center.x + (dist * Math.cos(rad)).toFloat(), center.y + (dist * Math.sin(rad)).toFloat())
        drawCircle(color, radius = ringR, center = c, style = Stroke(width = radius * 0.26f))
    }
    drawCircle(color, radius = radius * 0.24f, center = center)
}

fun DrawScope.drawEarGlyph(center: Offset, radius: Float, color: Color, filled: Boolean) {
    if (filled) {
        drawCircle(color.copy(alpha = 0.22f), radius = radius * 1.05f, center = center)
    }
    // Ear curl
    drawArc(
        color = color,
        startAngle = 100f,
        sweepAngle = 300f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.75f, center.y - radius * 0.8f),
        size = Size(radius * 1.2f, radius * 1.5f),
        style = Stroke(width = radius * 0.24f),
    )
    // Sound waves
    drawArc(
        color = color,
        startAngle = -55f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - radius * 0.1f, center.y - radius * 0.7f),
        size = Size(radius * 1.1f, radius * 1.4f),
        style = Stroke(width = radius * 0.18f),
    )
}

fun DrawScope.drawMagnifierGlyph(center: Offset, radius: Float, color: Color) {
    drawCircle(color, radius = radius, center = center, style = Stroke(width = radius * 0.28f))
    val handleStart = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f)
    drawLine(
        color = color,
        start = handleStart,
        end = Offset(handleStart.x + radius * 0.9f, handleStart.y + radius * 0.9f),
        strokeWidth = radius * 0.34f,
        cap = androidx.compose.ui.graphics.StrokeCap.Round,
    )
}

fun DrawScope.drawSpecialZombieHex(center: Offset, radius: Float, color: Color) {
    val hex = Path()
    for (i in 0 until 6) {
        val rad = Math.toRadians((60.0 * i - 30.0))
        val pt = Offset(center.x + (radius * Math.cos(rad)).toFloat(), center.y + (radius * Math.sin(rad)).toFloat())
        if (i == 0) hex.moveTo(pt.x, pt.y) else hex.lineTo(pt.x, pt.y)
    }
    hex.close()
    drawPath(hex, color)
    drawBiohazardGlyph(center, radius * 0.55f, Color.White.copy(alpha = 0.85f))
}

/** Tiny item-symbol marks for the nameplate pips (shape-coded, never color alone). */
fun DrawScope.drawDossierSymbolGlyph(symbol: com.example.games.deadofwinter.model.DowSymbol, color: Color) {
    val c = center
    val r = size.minDimension * 0.36f
    when (symbol) {
        com.example.games.deadofwinter.model.DowSymbol.FOOD -> {
            drawRect(color, topLeft = Offset(c.x - r * 0.7f, c.y - r), size = Size(r * 1.4f, r * 2f))
            drawLine(Color.White.copy(alpha = 0.7f), Offset(c.x - r * 0.7f, c.y - r * 0.4f), Offset(c.x + r * 0.7f, c.y - r * 0.4f), strokeWidth = 1.4f)
        }
        com.example.games.deadofwinter.model.DowSymbol.FUEL -> {
            drawRect(color, topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.7f), size = Size(r * 1.6f, r * 1.6f))
            drawRect(color, topLeft = Offset(c.x - r * 0.3f, c.y - r * 1.1f), size = Size(r * 0.6f, r * 0.4f))
        }
        com.example.games.deadofwinter.model.DowSymbol.MEDICINE -> {
            drawRect(color, topLeft = Offset(c.x - r * 0.25f, c.y - r), size = Size(r * 0.5f, r * 2f))
            drawRect(color, topLeft = Offset(c.x - r, c.y - r * 0.25f), size = Size(r * 2f, r * 0.5f))
        }
        com.example.games.deadofwinter.model.DowSymbol.TOOL -> {
            drawCircle(color, radius = r * 0.55f, center = Offset(c.x - r * 0.3f, c.y - r * 0.3f), style = Stroke(width = r * 0.35f))
            drawLine(color, Offset(c.x, c.y), Offset(c.x + r * 0.9f, c.y + r * 0.9f), strokeWidth = r * 0.4f)
        }
        com.example.games.deadofwinter.model.DowSymbol.WEAPON -> {
            drawLine(color, Offset(c.x - r, c.y + r * 0.5f), Offset(c.x + r, c.y - r * 0.6f), strokeWidth = r * 0.4f)
            drawRect(color, topLeft = Offset(c.x - r * 1.1f, c.y + r * 0.2f), size = Size(r * 0.6f, r * 0.7f))
        }
        com.example.games.deadofwinter.model.DowSymbol.SURVIVOR -> {
            drawCircle(color, radius = r * 0.45f, center = Offset(c.x, c.y - r * 0.4f))
            drawArc(color, 180f, 180f, true, topLeft = Offset(c.x - r * 0.8f, c.y), size = Size(r * 1.6f, r * 1.4f))
        }
        com.example.games.deadofwinter.model.DowSymbol.BULLET -> {
            drawRoundRect(color, topLeft = Offset(c.x - r * 0.35f, c.y - r), size = Size(r * 0.7f, r * 2f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.35f, r * 0.35f))
        }
        com.example.games.deadofwinter.model.DowSymbol.JUNK -> {
            val bundle = Path().apply {
                moveTo(c.x - r, c.y + r * 0.6f)
                lineTo(c.x - r * 0.4f, c.y - r * 0.7f)
                lineTo(c.x + r * 0.5f, c.y - r * 0.4f)
                lineTo(c.x + r, c.y + r * 0.6f)
                close()
            }
            drawPath(bundle, color)
        }
    }
}