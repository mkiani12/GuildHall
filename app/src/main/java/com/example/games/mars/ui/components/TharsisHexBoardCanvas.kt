package com.example.games.mars.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.theme.MarsTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Authentic Tabletop Terraforming Mars 61-Hex Tharsis Planetary Atlas + Orbital Colony Docks.
 *
 * Overlays the 61 translucent official Tharsis hexes directly onto the photorealistic satellite
 * Mars Tharsis globe (`R.drawable.img_mars_tharsis_planet`) over the deep-space cosmos tabletop
 * (`R.drawable.img_mars_space_backdrop`), moving in lockstep on pinch/pan/zoom.
 * Displays authentic square placement-bonus cubes, physical tile artwork, and acrylic player cubes.
 */
@Composable
fun TharsisHexBoardCanvas(
    hexes: List<MarsHexSpace>,
    players: List<MarsPlayerState>,
    validHighlightHexIds: Set<String>,
    selectedHexId: String?,
    isPersian: Boolean = false,
    onHexTapped: (MarsHexSpace) -> Unit,
    modifier: Modifier = Modifier,
) {
    var zoom by remember { mutableFloatStateOf(1.04f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showLegend by remember { mutableStateOf(false) }

    val marsGlobeBitmap = ImageBitmap.imageResource(id = R.drawable.img_mars_tharsis_planet)

    val pulseTransition = rememberInfiniteTransition(label = "hex_beacon")
    val beaconPulse by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(780), RepeatMode.Reverse),
        label = "beacon_alpha",
    )

    val playerColorById = remember(players) {
        players.associate { it.id to Color(it.colorHex) } + ("neutral" to Color(0xFFB5BDC9))
    }
    val onMarsHexes = remember(hexes) { hexes.filterNot { it.isOffBoard } }
    val phobosHex = remember(hexes) { hexes.firstOrNull { it.id == TharsisAtlas.PHOBOS_HEX_ID } }
    val ganymedeHex = remember(hexes) { hexes.firstOrNull { it.id == TharsisAtlas.GANYMEDE_HEX_ID } }

    val sqrt3 = sqrt(3.0f)

    fun computeHexCenter(hex: MarsHexSpace, baseRadius: Float, origin: Offset): Offset {
        val dq = hex.q.toFloat()
        val dr = (hex.r - 4).toFloat()
        val x = baseRadius * sqrt3 * (dq + dr * 0.5f)
        val y = baseRadius * 1.5f * dr
        return Offset(origin.x + x, origin.y + y)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .testTag("mars_tharsis_board"),
    ) {
        // 1. Authentic Deep-Space Cosmos Starfield Backdrop
        MarsSpaceTabletopBackdrop(scrimAlpha = 0.20f)

        // 2. Photorealistic Mars Tharsis Globe + 61 Translucent Hex Grid Moving in Lockstep
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTransformGestures { _, panChange, zoomChange, _ ->
                        val nextZoom = (zoom * zoomChange).coerceIn(0.85f, 2.75f)
                        zoom = nextZoom
                        val maxPanX = size.width * 0.58f * nextZoom
                        val maxPanY = size.height * 0.58f * nextZoom
                        pan = Offset(
                            x = (pan.x + panChange.x).coerceIn(-maxPanX, maxPanX),
                            y = (pan.y + panChange.y).coerceIn(-maxPanY, maxPanY),
                        )
                    }
                }
                .pointerInput(onMarsHexes, zoom, pan, canvasSize) {
                    detectTapGestures { tapOffset ->
                        if (canvasSize.width == 0 || canvasSize.height == 0) return@detectTapGestures
                        val minDim = minOf(canvasSize.width, canvasSize.height).toFloat()
                        val baseRadius = (minDim / 16.8f) * zoom
                        val origin = Offset(
                            canvasSize.width * 0.5f + pan.x,
                            canvasSize.height * 0.5f + pan.y,
                        )
                        val hit = onMarsHexes.minByOrNull { h ->
                            val c = computeHexCenter(h, baseRadius, origin)
                            hypot(tapOffset.x - c.x, tapOffset.y - c.y)
                        }
                        if (hit != null) {
                            val c = computeHexCenter(hit, baseRadius, origin)
                            if (hypot(tapOffset.x - c.x, tapOffset.y - c.y) <= baseRadius * 1.06f) {
                                onHexTapped(hit)
                            }
                        }
                    }
                },
        ) {
            val minDim = minOf(size.width, size.height)
            val baseRadius = (minDim / 16.8f) * zoom
            val origin = Offset(size.width * 0.5f + pan.x, size.height * 0.5f + pan.y)
            val planetRadius = baseRadius * 8.85f

            // Atmospheric Copper Rim Glow behind Mars
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE06D38).copy(alpha = 0.55f),
                        Color(0xFF943318).copy(alpha = 0.28f),
                        Color(0xFF28588A).copy(alpha = 0.14f),
                        Color.Transparent,
                    ),
                    center = origin,
                    radius = planetRadius * 1.24f,
                ),
                radius = planetRadius * 1.24f,
                center = origin,
            )

            // Circular-Clipped Photorealistic Tharsis Mars Planet Photo
            val planetClip = Path().apply {
                addOval(
                    Rect(
                        left = origin.x - planetRadius,
                        top = origin.y - planetRadius,
                        right = origin.x + planetRadius,
                        bottom = origin.y + planetRadius,
                    ),
                )
            }
            clipPath(planetClip) {
                val imgScale = planetRadius * 1.14f
                val dstLeft = (origin.x - imgScale).roundToInt()
                val dstTop = (origin.y - imgScale).roundToInt()
                val dstDim = (imgScale * 2f).roundToInt().coerceAtLeast(1)
                drawImage(
                    image = marsGlobeBitmap,
                    dstOffset = IntOffset(dstLeft, dstTop),
                    dstSize = IntSize(dstDim, dstDim),
                )
                // Gentle radial limb shading so hex grid reads crisply everywhere on Mars
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFF1A0804).copy(alpha = 0.22f),
                            Color(0xFF0E0503).copy(alpha = 0.55f),
                        ),
                        center = Offset(origin.x - planetRadius * 0.14f, origin.y - planetRadius * 0.14f),
                        radius = planetRadius * 1.05f,
                    ),
                    radius = planetRadius,
                    center = origin,
                )
            }

            // Brushed Copper Planetary Orbital Rim Rings
            drawCircle(
                color = MarsTokens.CopperPrimary.copy(alpha = 0.55f),
                radius = planetRadius * 1.008f,
                center = origin,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = MarsTokens.CopperBright.copy(alpha = 0.22f),
                radius = planetRadius * 1.06f,
                center = origin,
                style = Stroke(
                    width = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f),
                ),
            )

            // Render all 61 Official Tharsis Axial Hexes directly atop Mars
            for (hex in onMarsHexes) {
                val center = computeHexCenter(hex, baseRadius, origin)
                val isHighlighted = hex.id in validHighlightHexIds
                val isSelected = hex.id == selectedHexId
                val ownerColor = hex.ownerId?.let { playerColorById[it] }
                drawTharsisHex(
                    hex = hex,
                    center = center,
                    radius = baseRadius * 0.96f,
                    ownerColor = ownerColor,
                    isHighlighted = isHighlighted,
                    isSelected = isSelected,
                    beaconPulse = beaconPulse,
                )
            }
        }

        // 3. Orbital Colony Docks (Phobos Space Haven & Ganymede Colony) — Top-Left
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            phobosHex?.let { phobos ->
                OrbitalCityChip(
                    label = if (isPersian) "فوبوس" else "Phobos",
                    ownerColor = phobos.ownerId?.let { playerColorById[it] },
                    highlighted = phobos.id in validHighlightHexIds,
                    onClick = { onHexTapped(phobos) },
                )
            }
            ganymedeHex?.let { gany ->
                OrbitalCityChip(
                    label = if (isPersian) "گانیمد" else "Ganymede",
                    ownerColor = gany.ownerId?.let { playerColorById[it] },
                    highlighted = gany.id in validHighlightHexIds,
                    onClick = { onHexTapped(gany) },
                )
            }
        }

        // 4. Map Key Toggle Button — Top-Right
        Surface(
            onClick = { showLegend = !showLegend },
            shape = RoundedCornerShape(999.dp),
            color = if (showLegend) MarsTokens.CopperPrimary else Color(0xFF171317).copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, if (showLegend) MarsTokens.CopperBright else MarsTokens.CopperPrimary.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .testTag("mars_map_legend_btn"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = if (showLegend) Icons.Default.Close else Icons.Default.HelpOutline,
                    contentDescription = "Map Key",
                    tint = if (showLegend) Color(0xFF140B06) else MarsTokens.CopperBright,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = if (isPersian) "راهنما" else "Key",
                    fontFamily = MarsTokens.TelemetryMono,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (showLegend) Color(0xFF140B06) else MarsTokens.ParchmentIvory,
                )
            }
        }

        // Toggleable Board Game Map Key Overlay (with Official Board Game Icons!)
        AnimatedVisibility(
            visible = showLegend,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 42.dp, end = 8.dp),
        ) {
            MapKeyOverlayCard(isPersian = isPersian)
        }

        // 5. Compact Map Zoom & Recenter Controls — Bottom-Right
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            MapToolCircleButton(
                icon = Icons.Default.ZoomIn,
                contentDesc = "Zoom in",
                onClick = { zoom = (zoom * 1.25f).coerceAtMost(2.75f) },
            )
            MapToolCircleButton(
                icon = Icons.Default.ZoomOut,
                contentDesc = "Zoom out",
                onClick = { zoom = (zoom / 1.25f).coerceAtLeast(0.85f) },
            )
            MapToolCircleButton(
                icon = Icons.Default.CenterFocusStrong,
                contentDesc = "Recenter",
                onClick = {
                    zoom = 1.04f
                    pan = Offset.Zero
                },
            )
        }
    }
}

@Composable
private fun MapKeyOverlayCard(isPersian: Boolean) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF151218).copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, MarsTokens.CopperPrimary),
        shadowElevation = 6.dp,
        modifier = Modifier.widthIn(max = 228.dp),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = if (isPersian) "راهنمای نقشه تارسیس" else "THARSIS BOARD KEY",
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Black,
                color = MarsTokens.CopperBright,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsMiniHexTileIcon(tileType = MarsTileType.OCEAN, size = 16.dp)
                Text(if (isPersian) "اقیانوس (+۲ M€ به همسایه)" else "Ocean (+2 M€ adjacent)", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.PLANTS, size = 15.dp)
                Text(if (isPersian) "پاداش گیاه" else "Plant placement bonus", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.STEEL, size = 15.dp)
                Text(if (isPersian) "پاداش فولاد" else "Steel placement bonus", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsOfficialResourceCube(type = MarsResourceType.TITANIUM, size = 15.dp)
                Text(if (isPersian) "پاداش تیتانیوم" else "Titanium placement bonus", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color(0xFFF0ECE3))
                        .border(1.dp, MarsTokens.CopperPrimary, RoundedCornerShape(3.dp)),
                )
                Text(if (isPersian) "پاداش کشیدن کارت" else "Draw Card bonus", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                MarsMiniHexTileIcon(tileType = MarsTileType.CITY, size = 16.dp)
                Text(if (isPersian) "رزرو شهر نوکتیس" else "Noctis City reserved", fontSize = 11.sp, color = MarsTokens.ParchmentIvory)
            }
        }
    }
}

/**
 * Clean, human-readable Hex Inspector Card displayed when tapping any hex on Mars.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MarsHexInspectorCard(
    hex: MarsHexSpace,
    players: List<MarsPlayerState>,
    isPersian: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val owner = hex.ownerId?.let { id -> players.firstOrNull { it.id == id } }
    val tileTitle = when (hex.tileType) {
        MarsTileType.OCEAN -> if (isPersian) "اقیانوس (+۲ M€ به همسایه‌ها)" else "Ocean (+2 M€ adjacent rebate)"
        MarsTileType.GREENERY -> if (isPersian) "فضای سبز (+۱ امتیاز به شهر همسایه)" else "Greenery (+1 VP to adjacent cities)"
        MarsTileType.CITY -> if (isPersian) "شهر (+۱ امتیاز به ازای هر فضای سبز همسایه)" else "City (+1 VP per adjacent Greenery)"
        MarsTileType.CAPITAL -> if (isPersian) "پایتخت (شهر + امتیاز اقیانوس)" else "Capital City (+1 VP per adjacent Ocean)"
        MarsTileType.NUCLEAR_ZONE -> if (isPersian) "منطقه هسته‌ای" else "Nuclear Zone"
        MarsTileType.LAVA_FLOWS -> if (isPersian) "جریان گدازه" else "Lava Flows"
        MarsTileType.MINING_AREA, MarsTileType.MINING_RIGHTS -> if (isPersian) "معدن ویژه" else "Mining Site"
        MarsTileType.NATURAL_PRESERVE -> if (isPersian) "ذخیره‌گاه طبیعی" else "Natural Preserve"
        MarsTileType.COMMERCIAL_DISTRICT -> if (isPersian) "منطقه تجاری" else "Commercial District"
        MarsTileType.INDUSTRIAL_CENTER -> if (isPersian) "مرکز صنعتی" else "Industrial Center"
        MarsTileType.ECOLOGICAL_ZONE -> if (isPersian) "منطقه اکولوژیک" else "Ecological Zone"
        MarsTileType.MOHOLE_AREA -> if (isPersian) "حفره زمین‌گرمایی" else "Mohole Area"
        MarsTileType.RESTRICTED_AREA -> if (isPersian) "منطقه پژوهشی" else "Restricted Area"
        null -> when {
            hex.isOceanReserved -> if (isPersian) "فضای رزرو اقیانوس" else "Ocean Reserved Space"
            hex.isNoctisReserved -> if (isPersian) "رزرو انحصاری شهر نوکتیس" else "Reserved for Noctis City"
            hex.isVolcanic -> if (isPersian) "منطقه آتشفشانی (مناسب گدازه)" else "Volcanic Landmark"
            else -> if (isPersian) "زمین خالی مریخ" else "Open Martian Regolith"
        }
    }

    Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(14.dp),
        color = androidx.compose.material3.MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.3.dp, com.example.core.theme.BurnishedGold),
        shadowElevation = 6.dp,
        modifier = modifier.widthIn(max = 264.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (owner != null) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color(owner.colorHex))
                            .border(0.8.dp, Color.White.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                    )
                }
                Text(
                    text = hex.name.ifBlank { if (isPersian) "بخش تارسیس" else "Tharsis Sector" },
                    fontFamily = MarsTokens.displayFont(isPersian),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MarsTokens.uiAccentGold,
                )
            }
            Text(
                text = if (owner != null) "$tileTitle · ${owner.name}" else tileTitle,
                fontFamily = MarsTokens.bodyFont(isPersian),
                fontSize = 11.sp,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurface,
            )
            if (hex.bonuses.isNotEmpty() && hex.tileType == null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    hex.bonuses.groupingBy { it }.eachCount().forEach { (bonus, count) ->
                        val (resType, label, col) = when (bonus) {
                            HexBonus.STEEL -> Triple(MarsResourceType.STEEL, if (isPersian) "+$count فولاد" else "+$count Steel", MarsTokens.ResSteel)
                            HexBonus.TITANIUM -> Triple(MarsResourceType.TITANIUM, if (isPersian) "+$count تیتانیوم" else "+$count Titanium", MarsTokens.ResTitanium)
                            HexBonus.PLANT -> Triple(MarsResourceType.PLANTS, if (isPersian) "+$count گیاه" else "+$count Plant", MarsTokens.ResPlants)
                            HexBonus.CARD -> Triple(null, if (isPersian) "+$count کارت" else "+$count Card", androidx.compose.material3.MaterialTheme.colorScheme.onSurface)
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = col.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, col.copy(alpha = 0.7f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                if (resType != null) {
                                    MarsOfficialResourceCube(type = resType, size = 13.dp)
                                }
                                Text(
                                    text = label,
                                    fontFamily = MarsTokens.TelemetryMono,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = col,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrbitalCityChip(
    label: String,
    ownerColor: Color?,
    highlighted: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (ownerColor != null) ownerColor.copy(alpha = 0.28f) else Color(0xFF171317).copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.1.dp,
            color = when {
                highlighted -> MarsTokens.CopperBright
                ownerColor != null -> ownerColor
                else -> MarsTokens.CopperPrimary.copy(alpha = 0.7f)
            },
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ownerColor ?: MarsTokens.DustMuted.copy(alpha = 0.45f))
                    .border(0.7.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
            )
            Text(
                text = label,
                fontFamily = MarsTokens.TelemetryMono,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = MarsTokens.ParchmentIvory,
            )
        }
    }
}

@Composable
private fun MapToolCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDesc: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = CircleShape,
        color = Color(0xFF171317).copy(alpha = 0.90f),
        border = BorderStroke(1.dp, MarsTokens.CopperPrimary.copy(alpha = 0.7f)),
        shadowElevation = 3.dp,
        modifier = Modifier.size(38.dp),
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = MarsTokens.CopperBright,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private fun DrawScope.drawTharsisHex(
    hex: MarsHexSpace,
    center: Offset,
    radius: Float,
    ownerColor: Color?,
    isHighlighted: Boolean,
    isSelected: Boolean,
    beaconPulse: Float,
) {
    val hexPath = buildPointyHexPath(center, radius)

    // 1. Authentic Board Game Hex Fill:
    //    - Placed Tiles: Rich tactile cardboard tile artwork
    //    - Unoccupied Land: Translucent so the real Mars satellite terrain shows right through!
    //    - Ocean Reserved: Translucent cerulean water hex overlay
    val baseFill = when {
        hex.isOceanTile -> Brush.radialGradient(
            colors = listOf(Color(0xFF56C9FF), MarsTokens.OceanCerulean, Color(0xFF0E4473)),
            center = Offset(center.x - radius * 0.15f, center.y - radius * 0.15f),
            radius = radius * 1.2f,
        )
        hex.isGreeneryTile -> Brush.radialGradient(
            colors = listOf(Color(0xFF6AE896), Color(0xFF289652), Color(0xFF14522D)),
            center = Offset(center.x - radius * 0.12f, center.y - radius * 0.12f),
            radius = radius * 1.2f,
        )
        hex.isCityTile -> Brush.radialGradient(
            colors = listOf(Color(0xFFE3EAF4), Color(0xFF7B8B9E), Color(0xFF2E3A48)),
            center = center,
            radius = radius * 1.2f,
        )
        hex.tileType != null -> Brush.radialGradient(
            colors = listOf(Color(0xFFE8A954), Color(0xFF9C5427), Color(0xFF42200E)),
            center = center,
            radius = radius * 1.2f,
        )
        hex.isOceanReserved -> Brush.radialGradient(
            colors = listOf(Color(0xFF2494E0).copy(alpha = 0.56f), Color(0xFF0E4A7A).copy(alpha = 0.62f)),
            center = center,
            radius = radius * 1.15f,
        )
        hex.isNoctisReserved -> Brush.radialGradient(
            colors = listOf(Color(0xFF8C3D64).copy(alpha = 0.54f), Color(0xFF3E182B).copy(alpha = 0.58f)),
            center = center,
            radius = radius * 1.15f,
        )
        hex.isVolcanic -> Brush.radialGradient(
            colors = listOf(Color(0xFFD94B24).copy(alpha = 0.28f), Color(0xFF5C180B).copy(alpha = 0.30f)),
            center = center,
            radius = radius * 1.15f,
        )
        else -> Brush.radialGradient(
            colors = listOf(Color(0xFF4F1D0E).copy(alpha = 0.12f), Color(0xFF2A0D06).copy(alpha = 0.20f)),
            center = center,
            radius = radius * 1.15f,
        )
    }

    drawPath(path = hexPath, brush = baseFill)

    // 2. Tile-Specific Board Game Artwork
    when (hex.tileType) {
        MarsTileType.OCEAN -> {
            val w = radius * 0.46f
            val strokeW = (radius * 0.10f).coerceAtLeast(1.5f)
            drawLine(
                color = Color.White.copy(alpha = 0.78f),
                start = Offset(center.x - w, center.y - radius * 0.22f),
                end = Offset(center.x + w, center.y - radius * 0.22f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.60f),
                start = Offset(center.x - w * 0.78f, center.y + radius * 0.04f),
                end = Offset(center.x + w * 0.78f, center.y + radius * 0.04f),
                strokeWidth = strokeW,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color.White.copy(alpha = 0.44f),
                start = Offset(center.x - w * 0.48f, center.y + radius * 0.28f),
                end = Offset(center.x + w * 0.48f, center.y + radius * 0.28f),
                strokeWidth = strokeW * 0.85f,
                cap = StrokeCap.Round,
            )
        }
        MarsTileType.GREENERY -> {
            drawCircle(
                color = Color(0xFFC8FFDC).copy(alpha = 0.30f),
                radius = radius * 0.54f,
                center = center,
            )
            drawCircle(
                color = Color(0xFF155C30),
                radius = radius * 0.25f,
                center = Offset(center.x - radius * 0.20f, center.y + radius * 0.10f),
            )
            drawCircle(
                color = Color(0xFF217A42),
                radius = radius * 0.26f,
                center = Offset(center.x + radius * 0.18f, center.y + radius * 0.08f),
            )
            drawCircle(
                color = Color(0xFF4AD97C),
                radius = radius * 0.25f,
                center = Offset(center.x, center.y - radius * 0.16f),
            )
        }
        MarsTileType.CITY, MarsTileType.CAPITAL -> {
            val isCap = hex.tileType == MarsTileType.CAPITAL
            val domeColor = if (isCap) MarsTokens.CopperBright else Color(0xFFF0F5FB)
            drawCircle(color = Color(0xFF1E2733), radius = radius * 0.48f, center = center)
            drawCircle(color = domeColor, radius = radius * 0.37f, center = center)
            drawCircle(
                color = Color(0xFF243140),
                radius = radius * 0.20f,
                center = center,
                style = Stroke(width = (radius * 0.08f).coerceAtLeast(1.2f)),
            )
            if (isCap) {
                drawCircle(color = MarsTokens.TrAmber, radius = radius * 0.14f, center = center)
            }
        }
        MarsTileType.NUCLEAR_ZONE -> {
            drawCircle(color = Color(0xFFFFD54F), radius = radius * 0.40f, center = center)
            drawCircle(color = Color(0xFF1A120E), radius = radius * 0.17f, center = center)
        }
        MarsTileType.LAVA_FLOWS -> {
            drawCircle(color = Color(0xFFFF5722), radius = radius * 0.44f, center = center)
            drawCircle(color = Color(0xFFFFCA28), radius = radius * 0.22f, center = center)
        }
        null -> {
            if (hex.isOceanReserved) {
                val w = radius * 0.36f
                drawLine(
                    color = Color(0xFFA2E2FF).copy(alpha = 0.85f),
                    start = Offset(center.x - w, center.y + radius * 0.35f),
                    end = Offset(center.x + w, center.y + radius * 0.35f),
                    strokeWidth = (radius * 0.08f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                )
            }
            if (hex.isVolcanic) {
                drawCircle(
                    color = MarsTokens.TempCoral.copy(alpha = 0.72f),
                    radius = radius * 0.48f,
                    center = center,
                    style = Stroke(
                        width = (radius * 0.08f).coerceAtLeast(1.2f),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f), 0f),
                    ),
                )
            }
            if (hex.isNoctisReserved) {
                drawCircle(
                    color = MarsTokens.CopperBright.copy(alpha = 0.88f),
                    radius = radius * 0.44f,
                    center = center,
                    style = Stroke(width = (radius * 0.10f).coerceAtLeast(1.4f)),
                )
            }
            drawOfficialHexBonusCubes(hex.bonuses, center, radius)
        }
        else -> {
            val d = radius * 0.36f
            val diamond = Path().apply {
                moveTo(center.x, center.y - d)
                lineTo(center.x + d, center.y)
                lineTo(center.x, center.y + d)
                lineTo(center.x - d, center.y)
                close()
            }
            drawPath(diamond, color = MarsTokens.CopperBright.copy(alpha = 0.94f))
        }
    }

    // 3. Physical Board-Game Acrylic Player-Color Ownership Cube + Inner Ring
    if (ownerColor != null) {
        val innerHex = buildPointyHexPath(center, radius * 0.82f)
        drawPath(
            path = innerHex,
            color = ownerColor,
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(2.0f)),
        )
        // Acrylic square marker cube (bottom-right of tile just like physical player cubes)
        val cubeSize = (radius * 0.42f).coerceAtLeast(5.5f)
        val cubeTopLeft = Offset(center.x + radius * 0.16f, center.y + radius * 0.16f)
        drawRoundRect(
            color = Color(0xFF0E0A08),
            topLeft = Offset(cubeTopLeft.x - 1.2f, cubeTopLeft.y - 1.2f),
            size = Size(cubeSize + 2.4f, cubeSize + 2.4f),
            cornerRadius = CornerRadius(2.5f, 2.5f),
        )
        drawRoundRect(
            color = ownerColor,
            topLeft = cubeTopLeft,
            size = Size(cubeSize, cubeSize),
            cornerRadius = CornerRadius(2f, 2f),
        )
        // Gloss highlight on top edge of acrylic cube
        drawRect(
            color = Color.White.copy(alpha = 0.45f),
            topLeft = Offset(cubeTopLeft.x + 1.2f, cubeTopLeft.y + 1.2f),
            size = Size(cubeSize - 2.4f, cubeSize * 0.26f),
        )
    }

    // 4. Crisp Board-Game Hex Outline & Pulsing Valid Target Beacon
    val strokeColor = when {
        isSelected -> Color.White
        isHighlighted -> MarsTokens.CopperBright.copy(alpha = beaconPulse)
        hex.isOceanReserved && hex.isEmpty -> Color(0xFF7FD3FF).copy(alpha = 0.92f)
        hex.isNoctisReserved && hex.isEmpty -> MarsTokens.CopperBright.copy(alpha = 0.92f)
        hex.tileType != null -> Color(0xFF1A100B).copy(alpha = 0.95f)
        else -> Color(0xFFF7E4CE).copy(alpha = 0.48f)
    }
    val strokeWidth = when {
        isSelected -> 2.8.dp.toPx()
        isHighlighted -> 2.6.dp.toPx()
        hex.isOceanReserved && hex.isEmpty -> 1.5.dp.toPx()
        hex.tileType != null -> 1.4.dp.toPx()
        else -> 0.95.dp.toPx()
    }
    drawPath(path = hexPath, color = strokeColor, style = Stroke(width = strokeWidth))

    if (isHighlighted) {
        drawPath(
            path = hexPath,
            color = MarsTokens.CopperBright.copy(alpha = 0.30f * beaconPulse),
        )
    }
}

/**
 * Authentic physical Terraforming Mars placement bonus icons directly on empty board hexes:
 * - STEEL: Brown beveled square with dark hammer
 * - TITANIUM: Pitch-black beveled square with gold 8-point star
 * - PLANT: Lush green beveled square with dark leaf
 * - CARD: Crisp ivory project card with copper header bar
 */
private fun DrawScope.drawOfficialHexBonusCubes(
    bonuses: List<HexBonus>,
    center: Offset,
    radius: Float,
) {
    if (bonuses.isEmpty()) return
    val cube = (radius * 0.42f).coerceAtLeast(5.4f)
    val spacing = cube * 1.14f
    val startX = center.x - ((bonuses.size - 1) * spacing) / 2f

    bonuses.forEachIndexed { idx, bonus ->
        val c = Offset(startX + idx * spacing, center.y)
        val half = cube / 2f
        when (bonus) {
            HexBonus.STEEL -> {
                drawRoundRect(
                    color = Color(0xFF1E1007),
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = Color(0xFF9E5D30),
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                // Mini hammer
                drawRect(
                    color = Color(0xFF281307),
                    topLeft = Offset(c.x - half * 0.56f, c.y - half * 0.50f),
                    size = Size(cube * 0.56f, cube * 0.22f),
                )
                drawRect(
                    color = Color(0xFF281307),
                    topLeft = Offset(c.x - half * 0.16f, c.y - half * 0.28f),
                    size = Size(cube * 0.16f, cube * 0.48f),
                )
            }
            HexBonus.TITANIUM -> {
                drawRoundRect(
                    color = Color(0xFF4A4E59),
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = Color(0xFF10131A),
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                // Bright gold 8-point star
                val star = Path()
                for (i in 0 until 16) {
                    val r = if (i % 2 == 0) half * 0.72f else half * 0.28f
                    val a = (PI / 8.0) * i - PI / 2.0
                    val px = c.x + r * cos(a).toFloat()
                    val py = c.y + r * sin(a).toFloat()
                    if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                }
                star.close()
                drawPath(star, color = Color(0xFFFAD048))
            }
            HexBonus.PLANT -> {
                drawRoundRect(
                    color = Color(0xFF0D2E15),
                    topLeft = Offset(c.x - half - 1f, c.y - half - 1f),
                    size = Size(cube + 2f, cube + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = Color(0xFF39B858),
                    topLeft = Offset(c.x - half, c.y - half),
                    size = Size(cube, cube),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                val leaf = Path().apply {
                    moveTo(c.x, c.y - half * 0.56f)
                    quadraticBezierTo(c.x + half * 0.54f, c.y - half * 0.08f, c.x, c.y + half * 0.50f)
                    quadraticBezierTo(c.x - half * 0.54f, c.y - half * 0.08f, c.x, c.y - half * 0.56f)
                    close()
                }
                drawPath(leaf, color = Color(0xFF0D3816))
            }
            HexBonus.CARD -> {
                val cw = cube * 0.86f
                val ch = cube * 1.10f
                drawRoundRect(
                    color = Color(0xFF141820),
                    topLeft = Offset(c.x - cw / 2f - 1f, c.y - ch / 2f - 1f),
                    size = Size(cw + 2f, ch + 2f),
                    cornerRadius = CornerRadius(2.5f, 2.5f),
                )
                drawRoundRect(
                    color = Color(0xFFF0ECE3),
                    topLeft = Offset(c.x - cw / 2f, c.y - ch / 2f),
                    size = Size(cw, ch),
                    cornerRadius = CornerRadius(2f, 2f),
                )
                drawRect(
                    color = MarsTokens.CopperPrimary,
                    topLeft = Offset(c.x - cw / 2f, c.y - ch / 2f),
                    size = Size(cw, ch * 0.28f),
                )
            }
        }
    }
}

private fun buildPointyHexPath(center: Offset, radius: Float): Path {
    val path = Path()
    for (i in 0..5) {
        val angleRad = PI / 180.0 * (60.0 * i - 30.0)
        val x = center.x + radius * cos(angleRad).toFloat()
        val y = center.y + radius * sin(angleRad).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}
