package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowModules
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowHelplessPool
import com.example.games.deadofwinter.model.DowItemKind
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowMotion
import com.example.games.deadofwinter.ui.DowPaperStock
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.DowTokens
import com.example.games.deadofwinter.ui.DowType
import com.example.games.deadofwinter.ui.dowLift
import com.example.games.deadofwinter.ui.dowPress
import com.example.games.deadofwinter.ui.dowReveal
import com.example.games.deadofwinter.ui.dowStagger
import com.example.games.deadofwinter.ui.rememberDowMotion
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

// ===========================================================================
// The board stage: three anatomies, one physical town
// ===========================================================================

private const val BoardLogicalWidth = 1600f
private const val BoardLogicalHeight = 1000f
private const val BoardMaxZoom = 2.4f

private enum class BoardAnatomy { RING, RAILS, PORTRAIT }

private enum class BoardLandmark {
    AWNING,
    BELL,
    CANOPY,
    LAMP,
    CROSS,
    COLUMNS,
    LAB,
    FENCE,
    GRAVES,
    SHED,
}

private data class BoardDistrict(
    val id: String,
    val cx: Float,
    val cy: Float,
    val w: Float,
    val h: Float,
    val landmark: BoardLandmark,
) {
    val left: Float get() = cx - w / 2f
    val top: Float get() = cy - h / 2f
    val right: Float get() = cx + w / 2f
    val bottom: Float get() = cy + h / 2f

    fun contains(x: Float, y: Float): Boolean =
        x >= left && x <= right && y >= top && y <= bottom
}

/**
 * Canonical town geometry from the redesign bible §2.2. The map is never mirrored: districts keep
 * their physical position in both layouts; only chrome and card interiors mirror in RTL.
 */
private object BoardPlaces {
    val primaryIds: List<String> = listOf(
        DowBoard.GROCERY,
        DowBoard.SCHOOL,
        DowBoard.GAS,
        DowBoard.POLICE,
        DowBoard.HOSPITAL,
        DowBoard.LIBRARY,
    )

    val outpostIds: List<String> = listOf(
        DowBoard.RAXXON,
        DowBoard.BANDIT_HIDEOUT,
        DowBoard.GRAVEYARD,
        DowBoard.LONE_WOLF_DEN,
    )

    val districts: List<BoardDistrict> = listOf(
        BoardDistrict(DowBoard.GROCERY, 250f, 170f, 270f, 164f, BoardLandmark.AWNING),
        BoardDistrict(DowBoard.SCHOOL, 800f, 152f, 296f, 164f, BoardLandmark.BELL),
        BoardDistrict(DowBoard.GAS, 1350f, 170f, 258f, 164f, BoardLandmark.CANOPY),
        BoardDistrict(DowBoard.POLICE, 236f, 862f, 262f, 156f, BoardLandmark.LAMP),
        BoardDistrict(DowBoard.HOSPITAL, 800f, 878f, 300f, 150f, BoardLandmark.CROSS),
        BoardDistrict(DowBoard.LIBRARY, 1364f, 858f, 252f, 160f, BoardLandmark.COLUMNS),
        BoardDistrict(DowBoard.RAXXON, 164f, 522f, 196f, 140f, BoardLandmark.LAB),
        BoardDistrict(DowBoard.BANDIT_HIDEOUT, 1436f, 522f, 196f, 140f, BoardLandmark.FENCE),
        BoardDistrict(DowBoard.GRAVEYARD, 272f, 716f, 216f, 128f, BoardLandmark.GRAVES),
        BoardDistrict(DowBoard.LONE_WOLF_DEN, 1352f, 716f, 208f, 128f, BoardLandmark.SHED),
    )

    val byId: Map<String, BoardDistrict> = districts.associateBy { it.id }

    fun district(id: String?): BoardDistrict? = id?.let { byId[it] }

    fun marker(id: String): String = when (id) {
        DowBoard.GROCERY -> "01"
        DowBoard.SCHOOL -> "02"
        DowBoard.GAS -> "03"
        DowBoard.POLICE -> "04"
        DowBoard.HOSPITAL -> "05"
        DowBoard.LIBRARY -> "06"
        DowBoard.RAXXON -> "RX"
        DowBoard.BANDIT_HIDEOUT -> "BH"
        DowBoard.GRAVEYARD -> "GY"
        DowBoard.LONE_WOLF_DEN -> "LW"
        else -> "—"
    }

    fun isOutpost(id: String): Boolean = id in outpostIds
}

private fun anatomyFor(width: Dp, height: Dp): BoardAnatomy = when {
    width >= 1000.dp && height >= 620.dp -> BoardAnatomy.RING
    height > width && width < 760.dp -> BoardAnatomy.PORTRAIT
    else -> BoardAnatomy.RAILS
}

// ===========================================================================
// Camera
// ===========================================================================

/**
 * `BoardCamera(fitScale, zoom, pan)` from the bible. Only the map layer is transformed; cards,
 * the colony plan and all text live in screen space.
 *
 * Zoom is expressed as a multiplier over the computed fit scale, in `1f..2.4f`. At fit the pan is
 * always zero, which is also what makes one-finger pan a no-op until the player zooms.
 */
private class BoardCameraState {
    var fit by mutableFloatStateOf(1f)
        private set
    var zoom by mutableFloatStateOf(1f)
        private set
    var pan by mutableStateOf(Offset.Zero)
        private set
    var viewport: Size by mutableStateOf(Size.Zero)
        private set
    var density: Float by mutableFloatStateOf(1f)
        private set

    fun updateFit(nextFit: Float) {
        val safe = nextFit.coerceAtLeast(0.01f)
        if (abs(fit - safe) > 0.0005f) {
            fit = safe
            if (zoom <= 1.001f) pan = Offset.Zero
        }
    }

    fun updateViewport(size: Size, screenDensity: Float) {
        if (viewport != size) viewport = size
        if (abs(density - screenDensity) > 0.0005f) density = screenDensity
    }

    fun clampPan(candidate: Offset, atZoom: Float = zoom): Offset {
        val vp = viewport
        if (vp.width <= 0f || vp.height <= 0f) return Offset.Zero
        // requiredSize(1600.dp) becomes 1600 × density px before the camera scale is applied.
        val renderedW = BoardLogicalWidth * density * fit * atZoom
        val renderedH = BoardLogicalHeight * density * fit * atZoom
        val maxX = ((renderedW - vp.width) * 0.5f).coerceAtLeast(0f)
        val maxY = ((renderedH - vp.height) * 0.5f).coerceAtLeast(0f)
        return Offset(candidate.x.coerceIn(-maxX, maxX), candidate.y.coerceIn(-maxY, maxY))
    }

    fun transform(centroid: Offset, panChange: Offset, zoomChange: Float) {
        val vp = viewport
        if (vp.width <= 0f || vp.height <= 0f) return
        val old = zoom
        val next = (old * zoomChange).coerceIn(1f, BoardMaxZoom)
        val center = Offset(vp.width / 2f, vp.height / 2f)
        val around = (pan - (centroid - center)) * (next / old) + (centroid - center) + panChange
        zoom = next
        pan = clampPan(around, next)
    }

    fun zoomBy(factor: Float): Pair<Float, Offset> {
        val next = (zoom * factor).coerceIn(1f, BoardMaxZoom)
        val candidate = pan * (next / zoom)
        return next to clampPan(candidate, next)
    }

    fun project(x: Float, y: Float, density: Float): Offset {
        val vp = viewport
        val scale = fit * zoom * density
        return Offset(
            vp.width / 2f + pan.x + (x - BoardLogicalWidth / 2f) * scale,
            vp.height / 2f + pan.y + (y - BoardLogicalHeight / 2f) * scale,
        )
    }

    fun hitTest(tap: Offset, density: Float): String? {
        val vp = viewport
        if (vp.width <= 0f) return null
        val scale = fit * zoom * density
        if (scale <= 0.00001f) return null
        val logicalX = BoardLogicalWidth / 2f + (tap.x - vp.width / 2f - pan.x) / scale
        val logicalY = BoardLogicalHeight / 2f + (tap.y - vp.height / 2f - pan.y) / scale
        return BoardPlaces.districts.firstOrNull { it.contains(logicalX, logicalY) }?.id
    }

    suspend fun animateTo(targetZoom: Float, targetPan: Offset, durationMs: Int) {
        val startZoom = zoom
        val startPan = pan
        val safeZoom = targetZoom.coerceIn(1f, BoardMaxZoom)
        if (durationMs <= 0) {
            zoom = safeZoom
            pan = targetPan
            return
        }
        animate(0f, 1f, animationSpec = tween(durationMs, easing = DowMotion.Emphasized)) { t, _ ->
            zoom = startZoom + (safeZoom - startZoom) * t
            pan = startPan + (targetPan - startPan) * t
        }
        zoom = safeZoom
        pan = targetPan
    }

    suspend fun reset(reduced: Boolean) {
        animateTo(1f, Offset.Zero, if (reduced) DowMotion.ReducedCrossfade else DowMotion.Fit)
    }

    suspend fun zoomStep(factor: Float, reduced: Boolean) {
        val (next, nextPan) = zoomBy(factor)
        animateTo(next, nextPan, if (reduced) DowMotion.ReducedCrossfade else DowMotion.Camera)
    }

    /**
     * Frame a district. If the district cannot be framed below 2.4× the camera pans to the nearest
     * safe frame and leaves the scale at fit; it never pretends to center something unreachable.
     */
    suspend fun focusDistrict(
        district: BoardDistrict,
        density: Float,
        reduced: Boolean,
        paddingFraction: Float = 1.35f,
    ) {
        val vp = viewport
        if (vp.width <= 0f || vp.height <= 0f) return
        val vwDp = vp.width / density
        val vhDp = vp.height / density
        val desired = min(
            vwDp / (district.w * paddingFraction),
            vhDp / (district.h * paddingFraction),
        )
        val targetZoom = (desired / fit.coerceAtLeast(0.01f)).coerceIn(1f, BoardMaxZoom)
        val scale = fit * targetZoom * density
        val rawPan = Offset(
            -(district.cx - BoardLogicalWidth / 2f) * scale,
            -(district.cy - BoardLogicalHeight / 2f) * scale,
        )
        animateTo(
            targetZoom = targetZoom,
            targetPan = clampPan(rawPan, targetZoom),
            durationMs = if (reduced) DowMotion.ReducedCrossfade else DowMotion.Camera,
        )
    }

    suspend fun doubleTap(tap: Offset, density: Float, reduced: Boolean) {
        val vp = viewport
        if (vp.width <= 0f) return
        if (zoom > 1.01f) {
            reset(reduced)
            return
        }
        val targetZoom = 2f
        val center = Offset(vp.width / 2f, vp.height / 2f)
        val candidate = (tap - center) * (1f - targetZoom)
        animateTo(
            targetZoom = targetZoom,
            targetPan = clampPan(candidate, targetZoom),
            durationMs = if (reduced) DowMotion.ReducedCrossfade else DowMotion.Camera,
        )
    }
}

// ===========================================================================
// Board entry point
// ===========================================================================

private data class BoardHandlers(
    val openLocation: (String) -> Unit,
    val openColony: () -> Unit,
    val openColonyDoor: (Int) -> Unit,
    val openOutposts: () -> Unit,
    val openMap: () -> Unit,
    val focus: (String) -> Unit,
    val onSurvivorTap: (String) -> Unit,
    val onTravel: ((String) -> Unit)?,
    val onSearch: ((Int) -> Unit)?,
    val onAttack: (() -> Unit)?,
    val onBarricade: (() -> Unit)?,
    val onAbility: ((String) -> Unit)?,
    val onOpenCrisis: (() -> Unit)?,
)

/**
 * Screen-space board stage. The public parameter list is the published contract; the action
 * callbacks are additive with defaults so existing call sites keep compiling.
 */
@Composable
fun DowBoardCanvas(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    onLocationTap: (String) -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier = Modifier,
    isMyTurn: Boolean = false,
    onTravel: ((String) -> Unit)? = null,
    onSearch: ((Int) -> Unit)? = null,
    onAttack: (() -> Unit)? = null,
    onBarricade: (() -> Unit)? = null,
    onAbility: ((String) -> Unit)? = null,
    onOpenCrisis: (() -> Unit)? = null,
) {
    val scope = rememberCoroutineScope()
    val motion = rememberDowMotion()
    val density = LocalDensity.current.density
    val camera = remember { BoardCameraState() }

    var sheetLocationId by remember { mutableStateOf<String?>(null) }
    var sheetColony by remember { mutableStateOf(false) }
    var sheetColonyDoor by remember { mutableStateOf<Int?>(null) }
    var sheetOutposts by remember { mutableStateOf(false) }
    var sheetMap by remember { mutableStateOf(false) }
    var focusHighlight by remember { mutableStateOf<String?>(selectedLocationId) }

    LaunchedEffect(selectedLocationId) {
        focusHighlight = selectedLocationId
    }

    fun focusPlace(id: String) {
        val district = BoardPlaces.district(id) ?: return
        focusHighlight = id
        scope.launch { camera.focusDistrict(district, density, motion.reduced) }
    }

    val handlers = BoardHandlers(
        openLocation = { id ->
            onLocationTap(id)
            sheetLocationId = id
            focusHighlight = id
        },
        openColony = {
            onLocationTap(DowBoard.COLONY_ID)
            sheetColonyDoor = null
            sheetColony = true
            focusHighlight = DowBoard.COLONY_ID
        },
        openColonyDoor = { door ->
            onLocationTap(DowBoard.COLONY_ID)
            sheetColonyDoor = door
            sheetColony = true
            focusHighlight = DowBoard.COLONY_ID
        },
        openOutposts = { sheetOutposts = true },
        openMap = { sheetMap = true },
        focus = ::focusPlace,
        onSurvivorTap = onSurvivorTap,
        onTravel = onTravel,
        onSearch = onSearch,
        onAttack = onAttack,
        onBarricade = onBarricade,
        onAbility = onAbility,
        onOpenCrisis = onOpenCrisis,
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides if (strings.isPersian) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        BoxWithConstraints(
            modifier = modifier
                .fillMaxSize()
                .clipToBounds()
                .testTag("dead_of_winter_board"),
        ) {
            val anatomy = anatomyFor(maxWidth, maxHeight)
            when (anatomy) {
                BoardAnatomy.RING -> RingLayout(
                    state = state,
                    strings = strings,
                    selectedSurvivorId = selectedSurvivorId,
                    selectedLocationId = selectedLocationId,
                    camera = camera,
                    handlers = handlers,
                    focusHighlight = focusHighlight,
                )

                BoardAnatomy.RAILS -> RailsLayout(
                    state = state,
                    strings = strings,
                    selectedSurvivorId = selectedSurvivorId,
                    selectedLocationId = selectedLocationId,
                    camera = camera,
                    handlers = handlers,
                    focusHighlight = focusHighlight,
                )

                BoardAnatomy.PORTRAIT -> PortraitLayout(
                    state = state,
                    strings = strings,
                    selectedSurvivorId = selectedSurvivorId,
                    selectedLocationId = selectedLocationId,
                    handlers = handlers,
                )
            }

            val sheetLocation = sheetLocationId?.let { DowContent.locationById(it) }
            if (sheetLocation != null) {
                LocationSheet(
                    state = state,
                    location = sheetLocation,
                    strings = strings,
                    selectedSurvivorId = selectedSurvivorId,
                    isMyTurn = isMyTurn,
                    handlers = handlers,
                    onDismiss = { sheetLocationId = null },
                )
            }

            if (sheetColony) {
                ColonySheet(
                    state = state,
                    strings = strings,
                    selectedSurvivorId = selectedSurvivorId,
                    initialDoor = sheetColonyDoor,
                    isMyTurn = isMyTurn,
                    handlers = handlers,
                    onDismiss = { sheetColony = false },
                )
            }

            if (sheetOutposts) {
                OutskirtsSheet(
                    state = state,
                    strings = strings,
                    handlers = handlers,
                    onDismiss = { sheetOutposts = false },
                )
            }

            if (sheetMap) {
                MapSheet(
                    state = state,
                    strings = strings,
                    selectedLocationId = selectedLocationId,
                    focusHighlight = focusHighlight,
                    onDismiss = { sheetMap = false },
                    onPick = { id ->
                        sheetMap = false
                        handlers.openLocation(id)
                    },
                )
            }
        }
    }
}

// ===========================================================================
// Ring (tablet) and rails (phone landscape)
// ===========================================================================

@Composable
private fun RingLayout(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    camera: BoardCameraState,
    handlers: BoardHandlers,
    focusHighlight: String?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val railWidth = 176.dp
        val gutter = 64.dp
        val margin = 24.dp
        val gap = 8.dp
        val cardHeight = ((maxHeight - 20.dp) / 3).coerceIn(160.dp, 216.dp)
        val centerStart = margin + railWidth + 16.dp
        val centerEnd = margin + railWidth + gutter + 16.dp
        val colonyWidth = (maxWidth - centerStart - centerEnd - 24.dp).coerceIn(280.dp, 560.dp)
        val colonyHeight = minOf(maxHeight - 112.dp, colonyWidth * 0.786f).coerceAtLeast(220.dp)

        MapViewport(
            camera = camera,
            strings = strings,
            selectedLocationId = selectedLocationId,
            focusHighlight = focusHighlight,
            interactive = true,
            onDistrictTap = { id -> if (id in state.locations) handlers.openLocation(id) },
            modifier = Modifier.fillMaxSize(),
        )

        LeaderLines(
            camera = camera,
            strings = strings,
            cardHeight = cardHeight,
            gap = gap,
            railWidth = railWidth,
            margin = margin,
            selectedLocationId = selectedLocationId,
            modifier = Modifier.fillMaxSize(),
            verticalPadding = 4.dp,
            endInset = margin + gutter + 16.dp,
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = centerStart, end = centerEnd, bottom = 104.dp),
            contentAlignment = Alignment.Center,
        ) {
            ColonyStage(
                state = state,
                strings = strings,
                selectedSurvivorId = selectedSurvivorId,
                selectedLocationId = selectedLocationId,
                compact = false,
                interactive = true,
                onOpen = handlers.openColony,
                onSurvivorTap = handlers.onSurvivorTap,
                onDoorTap = handlers.openColonyDoor,
                onCrisisTap = handlers.onOpenCrisis,
                modifier = Modifier.size(colonyWidth, colonyHeight),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = margin, top = 4.dp, bottom = 4.dp)
                .width(railWidth),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            BoardPlaces.primaryIds.take(3).forEachIndexed { index, id ->
                val location = DowContent.locationById(id) ?: return@forEachIndexed
                FullLocationCard(
                    state = state,
                    location = location,
                    strings = strings,
                    selected = selectedLocationId == id,
                    selectedSurvivorId = selectedSurvivorId,
                    onClick = { handlers.openLocation(id) },
                    onSurvivorTap = handlers.onSurvivorTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .dowStagger(index, stepMs = 24),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = margin + gutter + 16.dp, top = 4.dp, bottom = 4.dp)
                .width(railWidth),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            BoardPlaces.primaryIds.drop(3).forEachIndexed { index, id ->
                val location = DowContent.locationById(id) ?: return@forEachIndexed
                FullLocationCard(
                    state = state,
                    location = location,
                    strings = strings,
                    selected = selectedLocationId == id,
                    selectedSurvivorId = selectedSurvivorId,
                    onClick = { handlers.openLocation(id) },
                    onSurvivorTap = handlers.onSurvivorTap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .dowStagger(index + 3, stepMs = 24),
                )
            }
        }

        OutpostsStrip(
            state = state,
            strings = strings,
            handlers = handlers,
            selectedLocationId = selectedLocationId,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        )

        ZoomGutter(
            camera = camera,
            strings = strings,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = margin),
        )
    }
}

@Composable
private fun RailsLayout(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    camera: BoardCameraState,
    handlers: BoardHandlers,
    focusHighlight: String?,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val railWidth = when {
            maxWidth < 600.dp -> 136.dp
            maxWidth < 900.dp -> 176.dp
            else -> 176.dp
        }
        val margin = 8.dp
        val gap = 4.dp
        val cardHeight = ((maxHeight - 10.dp) / 3).coerceIn(48.dp, 80.dp)
        val centerWidth = maxWidth - railWidth * 2 - margin * 2 - 16.dp
        val colonyWidth = when {
            maxWidth < 600.dp -> 190.dp
            maxWidth < 900.dp -> 240.dp
            else -> 300.dp
        }.coerceAtMost(centerWidth.coerceAtLeast(150.dp))
        val colonyHeight = minOf(maxHeight - 16.dp, colonyWidth * 0.9f).coerceAtLeast(96.dp)

        MapViewport(
            camera = camera,
            strings = strings,
            selectedLocationId = selectedLocationId,
            focusHighlight = focusHighlight,
            interactive = true,
            onDistrictTap = { id -> if (id in state.locations) handlers.openLocation(id) },
            modifier = Modifier.fillMaxSize(),
        )

        LeaderLines(
            camera = camera,
            strings = strings,
            cardHeight = cardHeight,
            gap = gap,
            railWidth = railWidth,
            margin = margin,
            selectedLocationId = selectedLocationId,
            modifier = Modifier.fillMaxSize(),
            verticalPadding = 1.dp,
        )

        ColonyStage(
            state = state,
            strings = strings,
            selectedSurvivorId = selectedSurvivorId,
            selectedLocationId = selectedLocationId,
            compact = true,
            interactive = true,
            onOpen = handlers.openColony,
            onSurvivorTap = handlers.onSurvivorTap,
            onDoorTap = handlers.openColonyDoor,
            onCrisisTap = handlers.onOpenCrisis,
            modifier = Modifier
                .align(Alignment.Center)
                .size(colonyWidth, colonyHeight),
        )

        // Reserved zoom tray: only when the centre band has a free margin wide enough that the
        // tray cannot touch the colony or a rail. Narrow phones keep zoom inside the map sheet.
        val freeMargin = centerWidth - colonyWidth
        if (freeMargin >= 100.dp && maxHeight >= 200.dp) {
            ZoomGutter(
                camera = camera,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = margin + railWidth + 8.dp),
            )
        }

        // Two paper tabs pinned to the roof corners: the map sheet and the outskirts tray.
        val outpostCount = BoardPlaces.outpostIds.count { it in state.locations }
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .width(colonyWidth)
                .height(colonyHeight)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            BoardTinyTab(
                label = strings.map,
                description = strings.map,
                glyph = null,
                strings = strings,
                onClick = handlers.openMap,
            )
            if (outpostCount > 0) {
                BoardTinyTab(
                    label = strings.outskirts,
                    description = "${strings.outskirts} ${strings.digit(outpostCount)}",
                    glyph = DowGlyph.CROSSROADS,
                    strings = strings,
                    count = outpostCount,
                    wide = true,
                    onClick = handlers.openOutposts,
                )
            } else {
                Spacer(Modifier.size(48.dp))
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = margin, top = 1.dp, bottom = 1.dp)
                .width(railWidth)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            BoardPlaces.primaryIds.take(3).forEachIndexed { index, id ->
                val location = DowContent.locationById(id) ?: return@forEachIndexed
                RailLocationTab(
                    state = state,
                    location = location,
                    strings = strings,
                    selected = selectedLocationId == id,
                    onClick = { handlers.openLocation(id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .dowStagger(index, stepMs = 18),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = margin, top = 1.dp, bottom = 1.dp)
                .width(railWidth)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(gap, Alignment.CenterVertically),
        ) {
            BoardPlaces.primaryIds.drop(3).forEachIndexed { index, id ->
                val location = DowContent.locationById(id) ?: return@forEachIndexed
                RailLocationTab(
                    state = state,
                    location = location,
                    strings = strings,
                    selected = selectedLocationId == id,
                    onClick = { handlers.openLocation(id) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(cardHeight)
                        .dowStagger(index + 3, stepMs = 18),
                )
            }
        }
    }
}

// ===========================================================================
// Portrait journal
// ===========================================================================

@Composable
private fun PortraitLayout(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    handlers: BoardHandlers,
) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tileHeight = if (maxWidth < 340.dp) 96.dp else 112.dp
        val colonyHeight = if (maxWidth < 340.dp) 176.dp else 200.dp
        val bannerHeight = if (maxWidth < 380.dp) 56.dp else 88.dp
        val outposts = BoardPlaces.outpostIds.filter { it in state.locations }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ColonyStage(
                state = state,
                strings = strings,
                selectedSurvivorId = selectedSurvivorId,
                selectedLocationId = selectedLocationId,
                compact = true,
                interactive = true,
                onOpen = handlers.openColony,
                onSurvivorTap = handlers.onSurvivorTap,
                onDoorTap = handlers.openColonyDoor,
                onCrisisTap = handlers.onOpenCrisis,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(colonyHeight),
            )

            MapBanner(
                strings = strings,
                height = bannerHeight,
                showZoom = bannerHeight >= 88.dp,
                onOpenMap = handlers.openMap,
            )

            BoardPlaces.primaryIds.chunked(2).forEachIndexed { rowIndex, row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEachIndexed { columnIndex, id ->
                        val location = DowContent.locationById(id) ?: return@forEachIndexed
                        LocationGridTile(
                            state = state,
                            location = location,
                            strings = strings,
                            selected = selectedLocationId == id,
                            onClick = { handlers.openLocation(id) },
                            modifier = Modifier
                                .weight(1f)
                                .height(tileHeight)
                                .dowStagger(rowIndex * 2 + columnIndex, stepMs = 18),
                        )
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }

            if (outposts.isNotEmpty()) {
                OutskirtsRow(
                    state = state,
                    strings = strings,
                    outpostIds = outposts,
                    onPick = { handlers.openOutposts() },
                    modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Spacer(Modifier.height(4.dp))
            }
        }

    }
}

// ===========================================================================
// Map camera layer
// ===========================================================================

@Composable
private fun MapViewport(
    camera: BoardCameraState,
    strings: DowStrings,
    selectedLocationId: String?,
    focusHighlight: String?,
    interactive: Boolean,
    onDistrictTap: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
    showControls: Boolean = false,
) {
    val scope = rememberCoroutineScope()
    val motion = rememberDowMotion()
    val density = LocalDensity.current.density
    BoxWithConstraints(modifier.clipToBounds().background(DowTokens.Table)) {
        val viewport = Size(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat())
        val fit = min(
            maxWidth.value / BoardLogicalWidth,
            maxHeight.value / BoardLogicalHeight,
        ) * 0.96f
        SideEffect {
            camera.updateViewport(viewport, density)
            camera.updateFit(fit)
        }
        val gestureModifier = if (interactive) {
            Modifier
                .pointerInput(Unit) {
                    detectTransformGestures { centroid, panChange, zoomChange, _ ->
                        camera.transform(centroid, panChange, zoomChange)
                    }
                }
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = { tap ->
                            scope.launch { camera.doubleTap(tap, density, motion.reduced) }
                        },
                        onTap = { tap ->
                            val id = camera.hitTest(tap, density)
                            if (id != null) onDistrictTap?.invoke(id)
                        },
                    )
                }
        } else {
            Modifier
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(gestureModifier),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(BoardLogicalWidth.dp, BoardLogicalHeight.dp)
                    .graphicsLayer {
                        val scale = camera.fit * camera.zoom
                        scaleX = scale
                        scaleY = scale
                        translationX = camera.pan.x
                        translationY = camera.pan.y
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
            ) {
                TownMapCanvas(Modifier.fillMaxSize())
            }
            MapFocusOverlay(
                camera = camera,
                highlightId = focusHighlight,
                selectedId = selectedLocationId,
                modifier = Modifier.fillMaxSize(),
            )
        }

        if (showControls) {
            MapZoomTray(
                camera = camera,
                strings = strings,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp),
            )
        }
    }
}

/**
 * Screen-space leader lines from each rail card's inner edge to its district. Selected is 2dp
 * hazard; others are a quiet 1dp ink line. The map itself is never mirrored, so anchors are
 * computed physically from the layout direction.
 */
@Composable
private fun LeaderLines(
    camera: BoardCameraState,
    strings: DowStrings,
    cardHeight: Dp,
    gap: Dp,
    railWidth: Dp,
    margin: Dp,
    selectedLocationId: String?,
    modifier: Modifier = Modifier,
    verticalPadding: Dp = 8.dp,
    endInset: Dp = margin,
) {
    val density = LocalDensity.current.density
    val isRtl = strings.isPersian
    Canvas(modifier) {
        val h = size.height
        val w = size.width
        val cardPx = cardHeight.toPx()
        val gapPx = gap.toPx()
        val railPx = railWidth.toPx()
        val marginPx = margin.toPx()
        val endInsetPx = endInset.toPx()
        val verticalPad = verticalPadding.toPx()
        val total = cardPx * 3 + gapPx * 2
        val top = verticalPad + ((h - verticalPad * 2) - total) / 2f
        val startAnchorX = if (isRtl) w - marginPx - railPx else marginPx + railPx
        val endAnchorX = if (isRtl) endInsetPx + railPx else w - endInsetPx - railPx

        fun drawLeader(id: String, index: Int, anchorX: Float) {
            val district = BoardPlaces.district(id) ?: return
            val anchorY = top + index * (cardPx + gapPx) + cardPx / 2f
            val target = camera.project(district.cx, district.cy, density)
            val selected = id == selectedLocationId
            val color = if (selected) DowTokens.Hazard else DowTokens.Ink
            val alpha = if (selected) 0.9f else 0.6f
            drawLine(
                color = color.copy(alpha = alpha),
                start = Offset(anchorX, anchorY),
                end = target,
                strokeWidth = if (selected) 2.dp.toPx() else 1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(
                color = color.copy(alpha = if (selected) 0.9f else 0.6f),
                radius = if (selected) 4.dp.toPx() else 2.5.dp.toPx(),
                center = target,
            )
            if (selected) {
                drawCircle(
                    color = color.copy(alpha = 0.55f),
                    radius = 10.dp.toPx(),
                    center = target,
                    style = Stroke(1.5.dp.toPx()),
                )
            }
        }

        BoardPlaces.primaryIds.take(3).forEachIndexed { index, id -> drawLeader(id, index, startAnchorX) }
        BoardPlaces.primaryIds.drop(3).forEachIndexed { index, id -> drawLeader(id, index, endAnchorX) }
    }
}

@Composable
private fun MapFocusOverlay(
    camera: BoardCameraState,
    highlightId: String?,
    selectedId: String?,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current.density
    val alpha by animateFloatAsState(
        targetValue = if (highlightId != null) 1f else 0f,
        animationSpec = tween(180, easing = DowMotion.FastOut),
        label = "mapFocusRing",
    )
    Canvas(modifier) {
        val district = BoardPlaces.district(highlightId) ?: return@Canvas
        val topLeft = camera.project(district.left, district.top, density)
        val bottomRight = camera.project(district.right, district.bottom, density)
        val ring = androidx.compose.ui.geometry.Rect(topLeft, bottomRight)
        val accent = if (highlightId == selectedId) DowTokens.Hazard else DowTokens.Frost
        drawRoundRect(
            color = accent.copy(alpha = 0.85f * alpha),
            topLeft = ring.topLeft,
            size = ring.size,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
            style = Stroke(2.dp.toPx()),
        )
        val bracket = 10.dp.toPx()
        val corner = DowTokens.Hazard.copy(alpha = alpha)
        // Four printed pocket brackets at the district corners.
        drawLine(corner, ring.topLeft, ring.topLeft + Offset(bracket, 0f), 2.5.dp.toPx())
        drawLine(corner, ring.topLeft, ring.topLeft + Offset(0f, bracket), 2.5.dp.toPx())
        drawLine(corner, Offset(ring.right, ring.top), Offset(ring.right - bracket, ring.top), 2.5.dp.toPx())
        drawLine(corner, Offset(ring.right, ring.top), Offset(ring.right, ring.top + bracket), 2.5.dp.toPx())
        drawLine(corner, Offset(ring.left, ring.bottom), Offset(ring.left + bracket, ring.bottom), 2.5.dp.toPx())
        drawLine(corner, Offset(ring.left, ring.bottom), Offset(ring.left, ring.bottom - bracket), 2.5.dp.toPx())
        drawLine(corner, ring.bottomRight, ring.bottomRight - Offset(bracket, 0f), 2.5.dp.toPx())
        drawLine(corner, ring.bottomRight, ring.bottomRight - Offset(0f, bracket), 2.5.dp.toPx())
    }
}

@Composable
private fun MapZoomTray(
    camera: BoardCameraState,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val motion = rememberDowMotion()
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoardZoomButton("−") { scope.launch { camera.zoomStep(0.8f, motion.reduced) } }
        BoardZoomButton("+") { scope.launch { camera.zoomStep(1.25f, motion.reduced) } }
        BoardZoomButton(strings.t("FIT", "کامل")) { scope.launch { camera.reset(motion.reduced) } }
        ScaleReadout(camera.zoom, strings, modifier = Modifier.padding(start = 2.dp))
    }
}

@Composable
private fun ZoomGutter(
    camera: BoardCameraState,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    val motion = rememberDowMotion()
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        BoardZoomButton("+") { scope.launch { camera.zoomStep(1.25f, motion.reduced) } }
        ScaleReadout(camera.zoom, strings)
        BoardZoomButton("−") { scope.launch { camera.zoomStep(0.8f, motion.reduced) } }
        BoardZoomButton(strings.t("FIT", "کامل")) { scope.launch { camera.reset(motion.reduced) } }
    }
}

@Composable
private fun ScaleReadout(zoom: Float, strings: DowStrings, modifier: Modifier = Modifier) {
    val text = remember(zoom, strings.isPersian) {
        val raw = String.format(Locale.US, "%.1f", zoom)
        strings.digit(raw) + "×"
    }
    Text(
        text = text,
        color = DowTokens.Parchment,
        style = DowType.instrument(strings.isPersian),
        modifier = modifier
            .background(DowTokens.Table.copy(alpha = 0.72f), RoundedCornerShape(3.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
    )
}

@Composable
private fun BoardZoomButton(label: String, onClick: () -> Unit) {
    DowPaper(
        modifier = Modifier
            .size(48.dp)
            .dowPress(),
        stock = DowPaperStock.MANILA,
        elevation = 4.dp,
        onClick = onClick,
    ) {
        Text(
            text = label,
            color = DowTokens.Ink,
            fontSize = if (label.length <= 1) 18.sp else 11.sp,
            fontWeight = FontWeight.Black,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.align(Alignment.Center),
        )
    }
}

// ===========================================================================
// Map banner (portrait)
// ===========================================================================

@Composable
private fun MapBanner(
    strings: DowStrings,
    height: Dp,
    showZoom: Boolean,
    onOpenMap: () -> Unit,
) {
    var thumbnailZoom by remember { mutableFloatStateOf(1f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(5.dp))
            .background(DowTokens.PaperIndex)
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.55f), RoundedCornerShape(5.dp)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clipToBounds()
                .clickable(onClick = onOpenMap),
        ) {
            val fit = min(
                maxWidth.value / BoardLogicalWidth,
                maxHeight.value / BoardLogicalHeight,
            ) * 1.02f
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .requiredSize(BoardLogicalWidth.dp, BoardLogicalHeight.dp)
                    .graphicsLayer {
                        val scale = fit * thumbnailZoom
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0.5f, 0.5f)
                    },
            ) {
                TownMapCanvas(Modifier.fillMaxSize())
            }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.45f)),
                        ),
                    ),
            )
            Text(
                strings.map,
                color = DowTokens.Bone,
                style = DowType.label(strings.isPersian),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .background(DowTokens.Ink.copy(alpha = 0.72f), RoundedCornerShape(2.dp))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            )
        }
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (showZoom) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    BoardZoomButton("+") { thumbnailZoom = (thumbnailZoom * 1.25f).coerceAtMost(BoardMaxZoom) }
                    BoardZoomButton("−") { thumbnailZoom = (thumbnailZoom * 0.8f).coerceAtLeast(1f) }
                    BoardZoomButton(strings.t("FIT", "کامل")) { thumbnailZoom = 1f }
                }
            }
            Text(
                strings.t("OPEN MAP", "باز کردن نقشه"),
                color = DowTokens.Oxblood,
                style = DowType.label(strings.isPersian),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onOpenMap)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

// ===========================================================================
// Small board controls and tabs
// ===========================================================================

@Composable
private fun BoardTinyTab(
    label: String,
    description: String,
    glyph: DowGlyph?,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    count: Int = 0,
    wide: Boolean = false,
    onClick: () -> Unit,
) {
    DowPaper(
        modifier = modifier
            .size(if (wide) 84.dp else 48.dp, 48.dp)
            .dowPress(),
        stock = DowPaperStock.MANILA,
        elevation = 5.dp,
        handlingSeed = description.hashCode(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (glyph != null) {
                DowGlyphIcon(glyph, Modifier.size(14.dp), color = DowTokens.Ink)
                if (wide) {
                    Column {
                        Text(
                            label,
                            color = DowTokens.Ink,
                            style = DowType.label(strings.isPersian),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (count > 0) {
                            Text(
                                strings.digit(count),
                                color = DowTokens.Ink,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                            )
                        }
                    }
                } else if (count > 0) {
                    Text(
                        strings.digit(count),
                        color = DowTokens.Ink,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            } else {
                Text(
                    label,
                    color = DowTokens.Ink,
                    style = DowType.label(strings.isPersian),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun BoardActionButton(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    accent: Color = DowTokens.Ink,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (enabled) DowTokens.Bone else DowTokens.ParchmentWarm.copy(alpha = 0.55f))
            .border(
                width = if (enabled) 1.5.dp else 1.dp,
                color = if (enabled) accent.copy(alpha = 0.8f) else DowTokens.Ink.copy(alpha = 0.25f),
                shape = RoundedCornerShape(3.dp),
            )
            .minimumInteractiveComponentSize()
            .clickable(enabled = enabled, onClick = onClick)
            .dowPress(enabled = enabled)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            color = if (enabled) DowTokens.Ink else DowTokens.InkMuted.copy(alpha = 0.7f),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            textAlign = TextAlign.Center,
        )
    }
}

// ===========================================================================
// Placeholder marker for the next section
// ===========================================================================

// ===========================================================================
// The frozen town sheet
// ===========================================================================

private data class TownRooftop(
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val tone: Int,
    val snow: Boolean,
)

private data class TownDrift(val x: Float, val y: Float, val w: Float, val h: Float)

private class TownArt(
    val sheet: Path,
    val mainStreet: Path,
    val sideStreets: List<Path>,
    val railway: Path,
    val pond: Path,
    val pondIce: Path,
    val rooftops: List<TownRooftop>,
    val pines: List<Offset>,
    val smallPines: List<Offset>,
    val drifts: List<TownDrift>,
    val snow: List<Offset>,
    val scratches: List<Pair<Offset, Offset>>,
)

private fun buildTownArt(): TownArt {
    val rnd = Random(1954)
    val sheet = paperEdgePath(1552f, 952f).apply { translate(Offset(24f, 20f)) }

    val mainStreet = Path().apply {
        moveTo(20f, 548f)
        cubicTo(340f, 486f, 560f, 590f, 820f, 536f)
        cubicTo(1080f, 482f, 1260f, 566f, 1580f, 512f)
    }

    val sideStreets = buildList {
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            add(Path().apply { moveTo(x1, y1); lineTo(x2, y2) })
        }
        line(250f, 214f, 250f, 470f)
        line(250f, 610f, 250f, 806f)
        line(800f, 214f, 800f, 470f)
        line(800f, 604f, 800f, 814f)
        line(1350f, 214f, 1350f, 470f)
        line(1350f, 604f, 1350f, 796f)
        line(96f, 170f, 1504f, 170f)
        line(96f, 858f, 1504f, 858f)
        line(160f, 552f, 330f, 500f)
        line(1270f, 528f, 1440f, 556f)
        line(300f, 620f, 340f, 640f)
        line(1260f, 640f, 1300f, 620f)
    }

    val railway = Path().apply {
        moveTo(0f, 78f)
        lineTo(1600f, 78f)
        moveTo(470f, 78f)
        lineTo(430f, 132f)
        lineTo(610f, 132f)
        lineTo(590f, 78f)
    }

    val pond = Path().apply {
        moveTo(30f, 640f)
        cubicTo(40f, 570f, 120f, 548f, 174f, 590f)
        cubicTo(218f, 624f, 196f, 700f, 154f, 744f)
        cubicTo(116f, 784f, 42f, 764f, 28f, 708f)
        close()
    }
    val pondIce = Path().apply {
        moveTo(58f, 650f)
        cubicTo(74f, 600f, 130f, 590f, 164f, 620f)
        cubicTo(190f, 650f, 168f, 700f, 134f, 724f)
        cubicTo(96f, 750f, 48f, 722f, 52f, 684f)
        close()
    }

    val rooftops = buildList {
        val tones = listOf(0xFF54605B, 0xFF635E52, 0xFF4A5552, 0xFF6E6758, 0xFF5C6460)
        for (gx in 0 until 17) {
            for (gy in 0 until 10) {
                val cx = 40f + gx * 94f + rnd.nextFloat() * 34f
                val cy = 40f + gy * 94f + rnd.nextFloat() * 30f
                if (cx > 480f && cx < 1120f && cy > 268f && cy < 724f) continue
                if (cx < 330f && cy > 90f && cy < 740f) continue
                if (cy < 140f) continue
                if (BoardPlaces.districts.any {
                        cx > it.left - 34f && cx < it.right + 34f &&
                            cy > it.top - 34f && cy < it.bottom + 34f
                    }
                ) {
                    continue
                }
                if (rnd.nextFloat() < 0.36f) continue
                val bw = 22f + rnd.nextFloat() * 30f
                val bh = 15f + rnd.nextFloat() * 20f
                add(
                    TownRooftop(
                        x = cx,
                        y = cy,
                        w = bw,
                        h = bh,
                        tone = rnd.nextInt(tones.size),
                        snow = rnd.nextFloat() > 0.22f,
                    ),
                )
            }
        }
    }

    val pines = buildList {
        listOf(
            46f to 206f, 84f to 232f, 140f to 186f, 208f to 206f,
            44f to 420f, 70f to 452f, 38f to 840f, 110f to 906f,
            520f to 906f, 574f to 930f, 700f to 932f, 930f to 926f,
            1140f to 930f, 1490f to 906f, 1526f to 844f, 1514f to 706f,
            1560f to 592f, 1506f to 300f, 1544f to 250f, 1020f to 210f,
            1080f to 196f, 620f to 260f, 1180f to 280f, 460f to 900f,
        ).forEach { (x, y) -> add(Offset(x, y)) }
    }
    val smallPines = buildList {
        listOf(
            100f to 700f, 120f to 776f, 188f to 748f, 96f to 308f,
            168f to 292f, 240f to 300f, 566f to 232f, 640f to 946f,
            900f to 206f, 1460f to 210f, 1488f to 780f, 1180f to 748f,
        ).forEach { (x, y) -> add(Offset(x, y)) }
    }

    val drifts = buildList {
        repeat(12) { index ->
            val x = 40f + rnd.nextFloat() * 1500f
            val y = if (index % 2 == 0) 30f + rnd.nextFloat() * 22f else 930f + rnd.nextFloat() * 26f
            add(TownDrift(x, y, 70f + rnd.nextFloat() * 160f, 9f + rnd.nextFloat() * 9f))
        }
        listOf(
            TownDrift(470f, 690f, 92f, 16f),
            TownDrift(1010f, 690f, 92f, 16f),
            TownDrift(1044f, 350f, 66f, 12f),
            TownDrift(530f, 350f, 66f, 12f),
        ).forEach { add(it) }
    }

    val snow = buildList {
        repeat(300) { add(Offset(rnd.nextFloat() * 1600f, rnd.nextFloat() * 1000f)) }
    }
    val scratches = buildList {
        repeat(90) {
            val x = rnd.nextFloat() * 1600f
            val y = rnd.nextFloat() * 1000f
            add(Offset(x, y) to Offset(x + 10f + rnd.nextFloat() * 50f, y + (rnd.nextFloat() - 0.5f) * 3f))
        }
    }

    return TownArt(
        sheet = sheet,
        mainStreet = mainStreet,
        sideStreets = sideStreets,
        railway = railway,
        pond = pond,
        pondIce = pondIce,
        rooftops = rooftops,
        pines = pines,
        smallPines = smallPines,
        drifts = drifts,
        snow = snow,
        scratches = scratches,
    )
}

@Composable
private fun TownMapCanvas(modifier: Modifier = Modifier) {
    val art = remember { buildTownArt() }
    Canvas(modifier) {
        val unit = size.width / BoardLogicalWidth
        withTransform({ scale(unit, unit, pivot = Offset.Zero) }) {
            drawTown(art)
        }
    }
}

private fun DrawScope.drawTown(art: TownArt) {
    val ink = DowTokens.Ink
    val steel = DowTokens.Steel
    val frost = DowTokens.Frost
    val snow = DowTokens.Snow

    drawRect(
        color = DowTokens.Table,
        topLeft = Offset.Zero,
        size = Size(BoardLogicalWidth, BoardLogicalHeight),
    )
    for (index in 0..11) {
        val y = 1000f * index / 11f
        drawLine(DowTokens.TableWood, Offset(0f, y), Offset(1600f, y), 10f)
        drawLine(DowTokens.TableEdge.copy(alpha = 0.55f), Offset(0f, y + 4f), Offset(1600f, y + 4f), 2f)
    }
    art.scratches.forEach { (a, b) ->
        drawLine(DowTokens.TableWood.copy(alpha = 0.7f), a, b, 1.2f)
    }

    withTransform({ translate(5f, 7f) }) {
        drawPath(art.sheet, ink.copy(alpha = 0.4f))
    }
    drawPath(
        art.sheet,
        Brush.linearGradient(
            listOf(
                DowTokens.PaperForm,
                DowTokens.Parchment.copy(alpha = 0.92f),
                DowTokens.ParchmentWarm,
            ),
            start = Offset(24f, 20f),
            end = Offset(1576f, 976f),
        ),
    )
    drawPath(art.sheet, frost.copy(alpha = 0.16f))

    // Fold seams.
    drawLine(steel.copy(alpha = 0.10f), Offset(800f, 24f), Offset(800f, 972f), 2.4f)
    drawLine(steel.copy(alpha = 0.08f), Offset(26f, 500f), Offset(1574f, 500f), 2.2f)
    drawLine(ink.copy(alpha = 0.16f), Offset(800f, 24f), Offset(800f, 972f), 0.8f)

    // Snowfields and lots.
    drawRect(steel.copy(alpha = 0.06f), Offset(70f, 250f), Size(1460f, 620f))
    val fieldTones = listOf(
        DowTokens.MossInk.copy(alpha = 0.12f),
        steel.copy(alpha = 0.10f),
        DowTokens.Rust.copy(alpha = 0.08f),
    )
    var fieldIndex = 0
    for (gx in 0 until 8) {
        for (gy in 0 until 5) {
            val x = 90f + gx * 182f
            val y = 288f + gy * 132f
            if (x < 500f && y < 340f) continue
            if (x > 1080f && y > 620f) continue
            drawRect(
                fieldTones[fieldIndex % fieldTones.size],
                Offset(x, y),
                Size(150f, 100f),
            )
            fieldIndex++
        }
    }

    // Streets.
    drawPath(art.mainStreet, ink.copy(alpha = 0.20f), style = Stroke(26f))
    drawPath(art.mainStreet, snow.copy(alpha = 0.55f), style = Stroke(19f))
    drawPath(art.mainStreet, ink.copy(alpha = 0.22f), style = Stroke(1.2f))
    art.sideStreets.forEach { street ->
        drawPath(street, ink.copy(alpha = 0.15f), style = Stroke(15f))
        drawPath(street, snow.copy(alpha = 0.42f), style = Stroke(10f))
    }

    // Railway and sleepers.
    drawPath(art.railway, steel.copy(alpha = 0.65f), style = Stroke(4f))
    var sleeperX = 20f
    while (sleeperX < 1580f) {
        drawLine(ink.copy(alpha = 0.32f), Offset(sleeperX, 68f), Offset(sleeperX + 12f, 88f), 2f)
        sleeperX += 24f
    }
    drawRect(ink.copy(alpha = 0.20f), Offset(430f, 120f), Size(180f, 22f))
    drawRect(DowTokens.PaperIndex, Offset(440f, 114f), Size(160f, 18f))

    // Frozen pond.
    drawPath(art.pond, frost.copy(alpha = 0.55f))
    drawPath(art.pondIce, DowTokens.Ice.copy(alpha = 0.55f))
    drawPath(art.pond, steel.copy(alpha = 0.45f), style = Stroke(2f))
    drawLine(snow.copy(alpha = 0.5f), Offset(64f, 690f), Offset(120f, 720f), 2f)
    drawLine(snow.copy(alpha = 0.4f), Offset(120f, 720f), Offset(158f, 700f), 1.6f)

    // Sparse rooftops.
    art.rooftops.forEach { roof ->
        val tones = listOf(
            Color(0xFF54605B),
            Color(0xFF635E52),
            Color(0xFF4A5552),
            Color(0xFF6E6758),
            Color(0xFF5C6460),
        )
        drawRect(ink.copy(alpha = 0.12f), Offset(roof.x + 3f, roof.y + 4f), Size(roof.w, roof.h))
        drawRect(tones[roof.tone].copy(alpha = 0.55f), Offset(roof.x, roof.y), Size(roof.w, roof.h))
        if (roof.snow) {
            drawRect(snow.copy(alpha = 0.42f), Offset(roof.x, roof.y), Size(roof.w, 3.5f))
        }
        drawRect(ink.copy(alpha = 0.30f), Offset(roof.x + roof.w * 0.42f, roof.y + roof.h * 0.38f), Size(roof.w * 0.16f, roof.h * 0.5f))
    }

    // Colony compound footprint under the screen-space plan.
    withTransform({ translate(0f, 0f) }) {
        drawRoundRect(
            DowTokens.ColonyPlate.copy(alpha = 0.18f),
            topLeft = Offset(512f, 294f),
            size = Size(576f, 412f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f),
        )
        drawRoundRect(
            ink.copy(alpha = 0.45f),
            topLeft = Offset(512f, 294f),
            size = Size(576f, 412f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f),
            style = Stroke(3f),
        )
        val gable = Path().apply {
            moveTo(512f, 320f)
            lineTo(800f, 246f)
            lineTo(1088f, 320f)
        }
        drawPath(gable, ink.copy(alpha = 0.32f), style = Stroke(2.4f))
        drawLine(ink.copy(alpha = 0.25f), Offset(540f, 700f), Offset(540f, 620f), 2f)
        drawLine(ink.copy(alpha = 0.25f), Offset(1060f, 700f), Offset(1060f, 620f), 2f)
        // Six door ticks on the physical walls.
        val doorTicks = listOf(
            0 to Offset(512f, 420f), 1 to Offset(512f, 566f),
            2 to Offset(692f, 706f), 3 to Offset(908f, 706f),
            4 to Offset(1088f, 566f), 5 to Offset(1088f, 420f),
        )
        doorTicks.forEach { (_, p) ->
            drawCircle(snow.copy(alpha = 0.7f), 7f, p)
            drawCircle(ink.copy(alpha = 0.35f), 7f, p, style = Stroke(1.4f))
        }
        // Snow load on the roof.
        drawLine(snow.copy(alpha = 0.8f), Offset(540f, 308f), Offset(800f, 252f), 5f)
        drawLine(snow.copy(alpha = 0.7f), Offset(800f, 252f), Offset(1062f, 308f), 5f)
        drawRect(ink.copy(alpha = 0.4f), Offset(836f, 262f), Size(20f, 44f))
    }

    // Landmark plates.
    BoardPlaces.districts.forEach { district ->
        drawDistrictPlate(district)
    }

    // Vignettes in the visible margins.
    drawChurch(1052f, 52f)
    drawDepot(456f, 52f)
    drawWaterTower(636f, 108f)
    drawRowHouses(982f, 704f)

    art.pines.forEach { drawPine(it.x, it.y, 0.9f) }
    art.smallPines.forEach { drawPine(it.x, it.y, 0.55f) }

    art.drifts.forEach { drift ->
        drawOval(snow.copy(alpha = 0.55f), Offset(drift.x, drift.y), Size(drift.w, drift.h))
        drawOval(snow.copy(alpha = 0.35f), Offset(drift.x + drift.w * 0.12f, drift.y + 3f), Size(drift.w * 0.7f, drift.h * 0.5f))
    }
    art.snow.forEachIndexed { index, point ->
        drawCircle(
            Color.White.copy(alpha = 0.05f + (index % 5) * 0.016f),
            0.6f + (index % 3) * 0.65f,
            point,
        )
    }

    // Printed border and cold vignette.
    drawPath(art.sheet, ink.copy(alpha = 0.5f), style = Stroke(2.2f))
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, DowTokens.TableEdge.copy(alpha = 0.38f)),
            center = Offset(800f, 500f),
            radius = 980f,
        ),
        topLeft = Offset.Zero,
        size = Size(BoardLogicalWidth, BoardLogicalHeight),
    )
}

private fun DrawScope.drawDistrictPlate(district: BoardDistrict) {
    val ink = DowTokens.Ink
    val steel = DowTokens.Steel
    val bone = DowTokens.Bone
    val x = district.left
    val y = district.top
    val w = district.w
    val h = district.h

    drawRoundRect(
        ink.copy(alpha = 0.16f),
        topLeft = Offset(x + 4f, y + 5f),
        size = Size(w, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f),
    )
    drawRoundRect(
        bone.copy(alpha = 0.34f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f),
    )
    drawRoundRect(
        steel.copy(alpha = 0.62f),
        topLeft = Offset(x, y),
        size = Size(w, h),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f),
        style = Stroke(1.6f),
    )
    // The readable district number lives on the screen-space card; no blank plate here.
    drawLandmark(district.landmark, district.cx, district.cy + h * 0.06f, min(w, h) * 0.42f)

    // Pocket brackets for a physical card.
    val bracket = 13f
    val pocket = ink.copy(alpha = 0.55f)
    drawLine(pocket, Offset(x + 3f, y + h - 3f), Offset(x + 3f + bracket, y + h - 3f), 2f)
    drawLine(pocket, Offset(x + 3f, y + h - 3f), Offset(x + 3f, y + h - 3f - bracket), 2f)
    drawLine(pocket, Offset(x + w - 3f, y + h - 3f), Offset(x + w - 3f - bracket, y + h - 3f), 2f)
    drawLine(pocket, Offset(x + w - 3f, y + h - 3f), Offset(x + w - 3f, y + h - 3f - bracket), 2f)
}

private fun DrawScope.drawLandmark(kind: BoardLandmark, cx: Float, cy: Float, scale: Float) {
    val ink = DowTokens.InkSoft
    val rust = DowTokens.Rust
    val snow = DowTokens.Snow
    val brass = DowTokens.Brass
    when (kind) {
        BoardLandmark.AWNING -> {
            drawRect(ink.copy(alpha = 0.72f), Offset(cx - scale * 0.9f, cy - scale * 0.2f), Size(scale * 1.8f, scale * 0.9f))
            val awning = Path().apply {
                moveTo(cx - scale * 1.0f, cy - scale * 0.2f)
                lineTo(cx - scale * 0.8f, cy - scale * 0.55f)
                lineTo(cx + scale * 0.8f, cy - scale * 0.55f)
                lineTo(cx + scale * 1.0f, cy - scale * 0.2f)
                close()
            }
            drawPath(awning, DowTokens.Oxblood.copy(alpha = 0.82f))
            repeat(4) { index ->
                drawLine(DowTokens.Bone.copy(alpha = 0.55f), Offset(cx - scale * 0.85f + index * scale * 0.45f, cy - scale * 0.5f), Offset(cx - scale * 0.7f + index * scale * 0.45f, cy - scale * 0.24f), 1.4f)
            }
            drawRect(DowTokens.Ink.copy(alpha = 0.55f), Offset(cx - scale * 0.1f, cy + scale * 0.16f), Size(scale * 0.24f, scale * 0.55f))
            drawRect(snow.copy(alpha = 0.55f), Offset(cx - scale * 0.8f, cy - scale * 0.57f), Size(scale * 1.6f, 2.4f))
        }

        BoardLandmark.BELL -> {
            drawRect(ink.copy(alpha = 0.72f), Offset(cx - scale * 1.0f, cy - scale * 0.1f), Size(scale * 2f, scale * 0.85f))
            drawRect(ink.copy(alpha = 0.8f), Offset(cx - scale * 0.25f, cy - scale * 0.95f), Size(scale * 0.5f, scale * 0.9f))
            val roof = Path().apply {
                moveTo(cx - scale * 0.42f, cy - scale * 0.92f)
                lineTo(cx, cy - scale * 1.18f)
                lineTo(cx + scale * 0.42f, cy - scale * 0.92f)
                close()
            }
            drawPath(roof, ink)
            drawRect(DowTokens.Hazard.copy(alpha = 0.75f), Offset(cx - scale * 0.14f, cy - scale * 0.74f), Size(scale * 0.28f, scale * 0.26f))
            drawLine(ink.copy(alpha = 0.5f), Offset(cx, cy - scale * 0.74f), Offset(cx, cy - scale * 0.5f), 1.4f)
            drawRect(snow.copy(alpha = 0.6f), Offset(cx - scale * 0.9f, cy - scale * 0.12f), Size(scale * 1.8f, 2.4f))
        }

        BoardLandmark.CANOPY -> {
            drawRect(ink.copy(alpha = 0.24f), Offset(cx - scale * 1.0f, cy - scale * 0.45f), Size(scale * 2f, scale * 0.28f))
            drawLine(ink.copy(alpha = 0.6f), Offset(cx - scale * 0.82f, cy - scale * 0.2f), Offset(cx - scale * 0.82f, cy + scale * 0.55f), 3f)
            drawLine(ink.copy(alpha = 0.6f), Offset(cx + scale * 0.82f, cy - scale * 0.2f), Offset(cx + scale * 0.82f, cy + scale * 0.55f), 3f)
            drawRect(DowTokens.PaperIndex, Offset(cx - scale * 0.2f, cy - scale * 0.05f), Size(scale * 0.4f, scale * 0.5f))
            drawRect(ink.copy(alpha = 0.65f), Offset(cx - scale * 0.55f, cy + scale * 0.05f), Size(scale * 0.2f, scale * 0.4f))
            drawRect(ink.copy(alpha = 0.65f), Offset(cx + scale * 0.35f, cy + scale * 0.05f), Size(scale * 0.2f, scale * 0.4f))
            drawRect(DowTokens.Oxblood.copy(alpha = 0.7f), Offset(cx - scale * 0.12f, cy - scale * 0.34f), Size(scale * 0.24f, scale * 0.12f))
        }

        BoardLandmark.LAMP -> {
            drawRect(ink.copy(alpha = 0.74f), Offset(cx - scale * 0.85f, cy - scale * 0.1f), Size(scale * 1.7f, scale * 0.8f))
            drawLine(ink.copy(alpha = 0.65f), Offset(cx + scale * 0.85f, cy + scale * 0.5f), Offset(cx + scale * 0.85f, cy - scale * 0.6f), 2.6f)
            drawCircle(DowTokens.Lamp.copy(alpha = 0.55f), scale * 0.12f, Offset(cx + scale * 0.85f, cy - scale * 0.66f))
            drawCircle(DowTokens.Lamp.copy(alpha = 0.18f), scale * 0.3f, Offset(cx + scale * 0.85f, cy - scale * 0.66f))
            drawRect(DowTokens.Ink.copy(alpha = 0.4f), Offset(cx - scale * 0.3f, cy + scale * 0.22f), Size(scale * 0.5f, scale * 0.48f))
        }

        BoardLandmark.CROSS -> {
            drawRect(ink.copy(alpha = 0.7f), Offset(cx - scale * 0.9f, cy - scale * 0.15f), Size(scale * 1.8f, scale * 0.85f))
            drawRect(DowTokens.Crimson.copy(alpha = 0.8f), Offset(cx - scale * 0.08f, cy - scale * 0.42f), Size(scale * 0.16f, scale * 0.42f))
            drawRect(DowTokens.Crimson.copy(alpha = 0.8f), Offset(cx - scale * 0.24f, cy - scale * 0.28f), Size(scale * 0.48f, scale * 0.15f))
            drawRect(snow.copy(alpha = 0.55f), Offset(cx - scale * 0.82f, cy - scale * 0.17f), Size(scale * 1.64f, 2.2f))
        }

        BoardLandmark.COLUMNS -> {
            drawRect(ink.copy(alpha = 0.24f), Offset(cx - scale * 0.95f, cy - scale * 0.35f), Size(scale * 1.9f, scale * 0.25f))
            repeat(4) { index ->
                val px = cx - scale * 0.65f + index * scale * 0.44f
                drawRect(ink.copy(alpha = 0.55f), Offset(px, cy - scale * 0.12f), Size(scale * 0.18f, scale * 0.72f))
            }
            drawRect(ink.copy(alpha = 0.55f), Offset(cx - scale * 0.9f, cy + scale * 0.56f), Size(scale * 1.8f, scale * 0.12f))
            drawRect(snow.copy(alpha = 0.5f), Offset(cx - scale * 0.86f, cy - scale * 0.36f), Size(scale * 1.72f, 2.4f))
        }

        BoardLandmark.LAB -> {
            drawRect(ink.copy(alpha = 0.7f), Offset(cx - scale * 0.95f, cy - scale * 0.1f), Size(scale * 1.9f, scale * 0.75f))
            repeat(3) { index ->
                drawRect(DowTokens.Hazard.copy(alpha = 0.6f), Offset(cx - scale * 0.8f + index * scale * 0.52f, cy - scale * 0.05f), Size(scale * 0.3f, scale * 0.18f))
            }
            drawLine(ink.copy(alpha = 0.55f), Offset(cx - scale * 0.5f, cy - scale * 0.1f), Offset(cx - scale * 0.5f, cy - scale * 0.65f), 3f)
            drawCircle(DowTokens.Purple.copy(alpha = 0.65f), scale * 0.16f, Offset(cx + scale * 0.5f, cy - scale * 0.35f))
        }

        BoardLandmark.FENCE -> {
            drawRect(ink.copy(alpha = 0.66f), Offset(cx - scale * 0.5f, cy - scale * 0.05f), Size(scale, scale * 0.6f))
            val roof = Path().apply {
                moveTo(cx - scale * 0.7f, cy - scale * 0.05f)
                lineTo(cx, cy - scale * 0.38f)
                lineTo(cx + scale * 0.7f, cy - scale * 0.05f)
                close()
            }
            drawPath(roof, ink)
            var f = -1.0f
            while (f <= 1.0f) {
                drawLine(rust.copy(alpha = 0.7f), Offset(cx + f * scale, cy + scale * 0.1f), Offset(cx + f * scale + scale * 0.06f, cy + scale * 0.6f), 1.7f)
                f += 0.25f
            }
            drawLine(ink.copy(alpha = 0.4f), Offset(cx - scale, cy + scale * 0.3f), Offset(cx + scale, cy + scale * 0.34f), 1.2f)
        }

        BoardLandmark.GRAVES -> {
            repeat(5) { index ->
                val gx = cx - scale * 0.75f + (index % 3) * scale * 0.58f
                val gy = cy - scale * 0.05f + (index / 3) * scale * 0.4f
                drawRoundRect(
                    ink.copy(alpha = 0.55f),
                    topLeft = Offset(gx, gy),
                    size = Size(scale * 0.2f, scale * 0.34f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(scale * 0.09f),
                )
                drawLine(ink.copy(alpha = 0.4f), Offset(gx + scale * 0.1f, gy + scale * 0.06f), Offset(gx + scale * 0.1f, gy + scale * 0.2f), 1.1f)
            }
            drawLine(ink.copy(alpha = 0.32f), Offset(cx - scale, cy + scale * 0.52f), Offset(cx + scale, cy + scale * 0.55f), 1.6f)
        }

        BoardLandmark.SHED -> {
            drawRect(ink.copy(alpha = 0.66f), Offset(cx - scale * 0.45f, cy - scale * 0.02f), Size(scale * 0.9f, scale * 0.62f))
            val roof = Path().apply {
                moveTo(cx - scale * 0.62f, cy - scale * 0.02f)
                lineTo(cx - scale * 0.15f, cy - scale * 0.34f)
                lineTo(cx + scale * 0.55f, cy - scale * 0.02f)
                close()
            }
            drawPath(roof, ink.copy(alpha = 0.8f))
            drawLine(ink.copy(alpha = 0.4f), Offset(cx + scale * 0.45f, cy + scale * 0.1f), Offset(cx + scale * 0.9f, cy + scale * 0.56f), 1.6f)
            drawCircle(DowTokens.Ink.copy(alpha = 0.5f), scale * 0.055f, Offset(cx - scale * 0.62f, cy + scale * 0.36f))
            drawRect(snow.copy(alpha = 0.5f), Offset(cx - scale * 0.5f, cy - scale * 0.06f), Size(scale * 0.8f, 2.2f))
        }
    }
    // A quiet reminder that the map is printed: the landmark always casts down-right.
    drawLine(brass.copy(alpha = 0.001f), Offset(0f, 0f), Offset(0f, 0f), 0.1f)
}

private fun DrawScope.drawChurch(x: Float, y: Float) {
    val body = Color(0xFF5C5A52)
    val roof = Color(0xFF46504C)
    drawRect(DowTokens.Ink.copy(alpha = 0.18f), Offset(x + 4f, y + 5f), Size(120f, 86f))
    drawRect(body, Offset(x, y), Size(120f, 86f))
    drawPath(Path().apply { moveTo(x - 8f, y); lineTo(x + 60f, y - 46f); lineTo(x + 128f, y); close() }, roof)
    drawRect(body, Offset(x + 46f, y - 54f), Size(28f, 54f))
    drawPath(Path().apply { moveTo(x + 40f, y - 54f); lineTo(x + 60f, y - 82f); lineTo(x + 80f, y - 54f); close() }, roof)
    drawRect(DowTokens.Bone.copy(alpha = 0.7f), Offset(x + 58f, y - 74f), Size(4f, 26f))
    drawRect(DowTokens.Bone.copy(alpha = 0.7f), Offset(x + 50f, y - 66f), Size(20f, 4f))
    drawRect(DowTokens.Lamp.copy(alpha = 0.55f), Offset(x + 18f, y + 30f), Size(11f, 18f))
    drawRect(DowTokens.Lamp.copy(alpha = 0.45f), Offset(x + 90f, y + 30f), Size(11f, 18f))
    drawRect(DowTokens.Snow.copy(alpha = 0.55f), Offset(x - 2f, y - 2f), Size(124f, 4f))
}

private fun DrawScope.drawDepot(x: Float, y: Float) {
    drawRect(Color(0xFF5A5548), Offset(x, y + 18f), Size(126f, 58f))
    drawPath(Path().apply { moveTo(x - 8f, y + 20f); lineTo(x + 63f, y - 12f); lineTo(x + 134f, y + 20f); close() }, Color(0xFF414B47))
    drawLine(DowTokens.Snow.copy(alpha = 0.6f), Offset(x - 6f, y + 20f), Offset(x + 63f, y - 10f), 3f)
    drawRect(DowTokens.Lamp.copy(alpha = 0.6f), Offset(x + 18f, y + 36f), Size(14f, 18f))
    drawRect(DowTokens.Lamp.copy(alpha = 0.5f), Offset(x + 94f, y + 36f), Size(14f, 18f))
    drawLine(DowTokens.Ink.copy(alpha = 0.45f), Offset(x - 12f, y + 88f), Offset(x + 142f, y + 76f), 3f)
}

private fun DrawScope.drawWaterTower(x: Float, y: Float) {
    drawLine(DowTokens.InkSoft.copy(alpha = 0.7f), Offset(x - 12f, y + 74f), Offset(x - 4f, y + 20f), 3f)
    drawLine(DowTokens.InkSoft.copy(alpha = 0.7f), Offset(x + 14f, y + 74f), Offset(x + 22f, y + 20f), 3f)
    drawCircle(Color(0xFF66746C), 24f, Offset(x + 10f, y + 4f))
    drawCircle(DowTokens.Snow.copy(alpha = 0.3f), 24f, Offset(x + 10f, y + 4f), style = Stroke(2f))
    drawPath(Path().apply { moveTo(x - 16f, y - 2f); lineTo(x + 10f, y - 24f); lineTo(x + 36f, y - 2f); close() }, Color(0xFF3C4844))
    drawRect(DowTokens.Snow.copy(alpha = 0.5f), Offset(x - 16f, y - 3f), Size(52f, 3f))
}

private fun DrawScope.drawRowHouses(x: Float, y: Float) {
    val tones = listOf(Color(0xFF6F6654), Color(0xFF625B4C), Color(0xFF746B58))
    repeat(3) { index ->
        val hx = x + index * 48f
        drawRect(DowTokens.Ink.copy(alpha = 0.14f), Offset(hx + 3f, y + 4f), Size(42f, 36f))
        drawRect(tones[index], Offset(hx, y), Size(42f, 36f))
        drawPath(Path().apply { moveTo(hx - 5f, y); lineTo(hx + 21f, y - 24f); lineTo(hx + 47f, y); close() }, Color(0xFF495550))
        drawLine(DowTokens.Snow.copy(alpha = 0.55f), Offset(hx - 4f, y - 1f), Offset(hx + 21f, y - 23f), 2.4f)
        drawRect(DowTokens.Lamp.copy(alpha = 0.55f), Offset(hx + 8f, y + 14f), Size(8f, 10f))
        drawRect(DowTokens.Ink.copy(alpha = 0.6f), Offset(hx + 24f, y + 16f), Size(8f, 20f))
    }
    drawLine(DowTokens.InkSoft.copy(alpha = 0.4f), Offset(x - 8f, y + 48f), Offset(x + 152f, y + 44f), 1.6f)
}

private fun DrawScope.drawPine(x: Float, y: Float, scale: Float) {
    val green = Color(0xFF46564E).copy(alpha = 0.7f)
    repeat(3) { layer ->
        val ly = y - layer * 7f * scale
        val half = (10f - layer * 2.4f) * scale
        drawPath(
            Path().apply {
                moveTo(x, ly - 15f * scale)
                lineTo(x - half, ly)
                lineTo(x + half, ly)
                close()
            },
            green,
        )
    }
    drawRect(Color(0xFF3A423C).copy(alpha = 0.85f), Offset(x - 1.4f * scale, y - 1f), Size(2.8f * scale, 6f * scale))
    drawLine(DowTokens.Snow.copy(alpha = 0.35f), Offset(x - 6f * scale, y - 8f * scale), Offset(x, y - 20f * scale), 1.2f)
}

// ===========================================================================
// Location objects: dossier cards, rail tabs and grid tiles
// ===========================================================================

private fun localizedLocationName(location: DowLocationDef, strings: DowStrings): String =
    if (strings.isPersian) location.nameFa else location.nameEn

private fun localizedLocationSubtitle(location: DowLocationDef, strings: DowStrings): String =
    if (strings.isPersian) location.subtitleFa else location.subtitleEn

private fun survivorDisplayName(survivor: DowSurvivorState, strings: DowStrings): String {
    val def = DowContent.survivorById(survivor.cardId)
    return when {
        def == null -> survivor.cardId
        strings.isPersian -> def.nameFa.ifBlank { def.name }
        else -> def.name
    }
}

private fun survivorRole(survivor: DowSurvivorState, strings: DowStrings): String {
    val def = DowContent.survivorById(survivor.cardId)
    return when {
        def == null -> ""
        strings.isPersian -> def.roleFa.ifBlank { def.role }
        else -> def.role
    }
}

private fun survivorPortraitSeed(survivor: DowSurvivorState): Int =
    DowContent.survivorById(survivor.cardId)?.portraitSeed ?: survivor.cardId.hashCode()

/** One named person in the care corner, from state or the legacy count fallback. */
data class DowCarePerson(
    val instanceId: String,
    val name: String,
    val portraitSeed: Int,
    val arrivedRound: Int,
    val takenInByPlayerId: String? = null,
)

/**
 * Named care-corner people. New states carry `DowColonyState.helplessPeople`; legacy saves only
 * have the `helpless` mirror, so the static pool supplies stable names until migration.
 */
fun dowCarePeople(state: DowGameState, strings: DowStrings): List<DowCarePerson> {
    val named = state.colony.helplessPeople.filter { it.status == "IN_CARE" }
    if (named.isNotEmpty()) {
        return named.map { person ->
            DowCarePerson(
                instanceId = person.instanceId,
                name = if (strings.isPersian) person.nameFa else person.nameEn,
                portraitSeed = person.portraitSeed,
                arrivedRound = person.arrivedRound,
                takenInByPlayerId = person.takenInByPlayerId,
            )
        }
    }
    return (0 until state.colony.inCareCount()).map { index ->
        val pair = DowHelplessPool.forIndex(index)
        DowCarePerson(
            instanceId = DowHelplessPool.instanceIdFor(index),
            name = if (strings.isPersian) pair.second else pair.first,
            portraitSeed = DowHelplessPool.portraitSeedFor(index),
            arrivedRound = 1,
        )
    }
}

private fun itemKindLabel(kind: DowItemKind, strings: DowStrings): String = when (kind) {
    DowItemKind.FOOD -> strings.food
    DowItemKind.FUEL -> strings.t("Fuel", "سوخت")
    DowItemKind.MEDICINE -> strings.t("Medicine", "دارو")
    DowItemKind.WEAPON -> strings.t("Weapon", "سلاح")
    DowItemKind.TOOL -> strings.t("Tool", "ابزار")
    DowItemKind.SURVIVOR -> strings.t("Survivor", "بازمانده")
    DowItemKind.BULLET -> strings.t("Bullet", "گلوله")
    DowItemKind.EXPERIMENT -> strings.experiment
    DowItemKind.JUNK -> strings.t("Junk", "قراضه")
}

private data class DeckKindCount(val kind: DowItemKind, val count: Int)

private fun deckComposition(location: DowLocationState?): List<DeckKindCount> {
    val counts = location?.itemDeck.orEmpty()
        .mapNotNull { DowContent.itemById(it)?.kind }
        .groupingBy { it }
        .eachCount()
        .entries
        .sortedByDescending { it.value }
        .take(6)
    return counts.map { DeckKindCount(it.key, it.value) }
}

private fun seededRotation(id: String): Float {
    val raw = ((id.hashCode() ushr 8) and 0xFF) / 255f
    return (raw - 0.5f) * 1.2f
}

private fun seededJitterX(id: String): Dp =
    ((((id.hashCode() ushr 4) and 0x7) - 3).coerceIn(-2, 2)).dp

private fun seededJitterY(id: String): Dp =
    ((((id.hashCode() ushr 11) and 0x7) - 3).coerceIn(-2, 2)).dp

private fun markerText(id: String, strings: DowStrings): String =
    strings.digit(BoardPlaces.marker(id))

private fun stampText(raw: String, strings: DowStrings): String =
    if (strings.isPersian) raw else raw.uppercase(Locale.US)

private data class ThreatReadout(
    val label: String,
    val color: Color,
    val full: Boolean,
)

private fun threatReadout(
    zombies: Int,
    barricades: Int,
    specialZombies: Int,
    strings: DowStrings,
): ThreatReadout {
    val occupied = zombies + barricades + specialZombies
    return when {
        zombies + specialZombies >= 3 && barricades == 0 ->
            ThreatReadout(stampText(strings.full, strings), DowTokens.Oxblood, true)
        barricades > 0 -> ThreatReadout(stampText(strings.sealed, strings), DowTokens.MossInk, false)
        occupied > 0 -> ThreatReadout(stampText(strings.stirring, strings), DowTokens.Rust, false)
        else -> ThreatReadout(stampText(strings.quiet, strings), DowTokens.InkMuted, false)
    }
}

/**
 * Three shared sockets at an arbitrary visual size. The shared [DowThreatSockets] primitive is
 * 16dp per socket; rail tabs and door plates need the same vocabulary at 8–12dp.
 */
@Composable
private fun TinyThreats(
    zombies: Int,
    barricades: Int,
    specialZombies: Int,
    modifier: Modifier = Modifier,
    capacity: Int = 3,
    dot: Dp = 10.dp,
    light: Boolean = false,
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(capacity) { index ->
            Canvas(Modifier.size(dot)) {
                val w = size.width
                val h = size.height
                val empty = if (light) DowTokens.Bone.copy(alpha = 0.5f) else DowTokens.Ink.copy(alpha = 0.45f)
                val body = if (light) DowTokens.Bone else DowTokens.Ink
                when {
                    index < barricades -> {
                        drawRect(DowTokens.Rust, Offset(w * 0.18f, h * 0.24f), Size(w * 0.64f, h * 0.54f))
                        drawLine(DowTokens.Hazard, Offset(w * 0.18f, h * 0.42f), Offset(w * 0.82f, h * 0.28f), w * 0.16f)
                    }
                    index < barricades + zombies -> {
                        drawCircle(body, w * 0.28f, Offset(w * 0.5f, h * 0.36f))
                        drawOval(body, Offset(w * 0.18f, h * 0.54f), Size(w * 0.64f, h * 0.36f))
                    }
                    index < barricades + zombies + specialZombies -> {
                        val hex = Path().apply {
                            for (i in 0 until 6) {
                                val angle = (-90f + 60f * i) * kotlin.math.PI.toFloat() / 180f
                                val x = w * 0.5f + cos(angle) * w * 0.4f
                                val y = h * 0.5f + sin(angle) * h * 0.4f
                                if (i == 0) moveTo(x, y) else lineTo(x, y)
                            }
                            close()
                        }
                        drawPath(hex, DowTokens.Purple)
                    }
                    else -> {
                        drawCircle(empty, w * 0.32f, Offset(w * 0.5f, h * 0.5f), style = Stroke(w * 0.10f))
                    }
                }
            }
        }
    }
}

private fun locationPhotoRes(locationId: String): Int = when (locationId) {
    DowBoard.GROCERY -> R.drawable.img_dow_loc_grocery
    DowBoard.SCHOOL -> R.drawable.img_dow_loc_school
    DowBoard.GAS -> R.drawable.img_dow_loc_gas
    DowBoard.POLICE -> R.drawable.img_dow_loc_police
    DowBoard.HOSPITAL -> R.drawable.img_dow_loc_hospital
    DowBoard.LIBRARY -> R.drawable.img_dow_loc_library
    else -> 0
}

@Composable
private fun LocationPhotoPanel(
    location: DowLocationDef,
    modifier: Modifier = Modifier,
) {
    val photo = locationPhotoRes(location.id)
    val accent = Color(location.accent)
    Box(
        modifier = modifier
            .background(DowTokens.Bone)
            .border(1.dp, DowTokens.Ink.copy(alpha = 0.8f)),
    ) {
        if (photo != 0) {
            Image(
                painter = painterResource(photo),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.85f), DowTokens.Ink),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height),
                    ),
                )
                val district = BoardPlaces.district(location.id)
                drawLandmark(
                    district?.landmark ?: BoardLandmark.SHED,
                    size.width * 0.5f,
                    size.height * 0.58f,
                    size.minDimension * 0.42f,
                )
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            drawRect(accent.copy(alpha = 0.16f))
            drawRect(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Transparent, DowTokens.Ink.copy(alpha = 0.45f)),
                ),
            )
            // Snow gathered in the photo's lower corner.
            drawOval(
                DowTokens.Snow.copy(alpha = 0.30f),
                Offset(size.width * 0.62f, size.height * 0.88f),
                Size(size.width * 0.42f, size.height * 0.16f),
            )
        }
        Box(Modifier.fillMaxSize().border(2.dp, DowTokens.Bone.copy(alpha = 0.4f)))
    }
}

@Composable
private fun RailLocationTab(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val accent = Color(location.accent)
    val zombies = locationState?.zombies ?: 0
    val barricades = locationState?.barricades ?: 0
    val special = locationState?.specialZombies ?: 0
    val readout = threatReadout(zombies, barricades, special, strings)
    val deckCount = locationState?.itemDeck?.size ?: 0
    val name = localizedLocationName(location, strings)
    val rotation = if (selected) 0f else seededRotation(location.id)
    val jitterX = if (selected) 0.dp else seededJitterX(location.id)
    val jitterY = if (selected) 0.dp else seededJitterY(location.id)
    val description = buildString {
        append(name)
        append(", ")
        append(strings.ratio(survivors.size, location.survivorCapacity))
        append(", ")
        append(strings.zombies)
        append(" ")
        append(strings.digit(zombies + special))
        append(", ")
        append(strings.barricade)
        append(" ")
        append(strings.digit(barricades))
        append(", ")
        append(strings.deck)
        append(" ")
        append(strings.digit(deckCount))
        if (selected) append(", ${strings.selected}")
    }
    Box(
        modifier = modifier
            .graphicsLayer {
                rotationZ = rotation
                translationX = jitterX.toPx()
                translationY = jitterY.toPx()
            }
            .dowLift(selected, lift = 4.dp)
            .dowPress(),
    ) {
        DowPaper(
            modifier = Modifier
                .fillMaxSize()
                .semantics(mergeDescendants = true) { contentDescription = description },
            stock = DowPaperStock.INDEX,
            selected = selected,
            elevation = if (selected) 9.dp else 4.dp,
            handlingSeed = location.id.hashCode(),
            borderColor = DowTokens.Ink.copy(alpha = 0.65f),
            onClick = onClick,
        ) {
            Column(Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 27.dp, height = 21.dp)
                            .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                            .border(1.dp, accent.copy(alpha = 0.85f), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            markerText(location.id, strings),
                            color = DowTokens.Bone,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = 12.sp,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        name,
                        color = DowTokens.Ink,
                        style = DowType.objectName(strings.isPersian),
                        fontSize = if (strings.isPersian) 12.sp else 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            strings.ratio(survivors.size, location.survivorCapacity),
                            color = DowTokens.Ink,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                        Spacer(Modifier.width(3.dp))
                        DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(9.dp), color = DowTokens.InkMuted)
                        Text(
                            strings.digit(deckCount),
                            color = DowTokens.InkMuted,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 5.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TinyThreats(zombies, barricades, special, dot = 8.dp)
                    Spacer(Modifier.weight(1f))
                    if (readout.full) {
                        Text(
                            readout.label,
                            color = readout.color,
                            style = DowType.label(strings.isPersian),
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    } else if (readout.label != stampText(strings.quiet, strings)) {
                        Text(
                            readout.label,
                            color = readout.color.copy(alpha = 0.9f),
                            style = DowType.label(strings.isPersian),
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                    }
                }
                Box(Modifier.fillMaxWidth().height(2.dp).background(accent))
            }
            if (selected) {
                DowWaxSeal(
                    markerText(location.id, strings),
                    Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp),
                    color = DowTokens.Oxblood,
                    seed = location.id.hashCode(),
                )
            }
        }
    }
}

@Composable
private fun FullLocationCard(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selected: Boolean,
    selectedSurvivorId: String?,
    onClick: () -> Unit,
    onSurvivorTap: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val accent = Color(location.accent)
    val zombies = locationState?.zombies ?: 0
    val barricades = locationState?.barricades ?: 0
    val special = locationState?.specialZombies ?: 0
    val noise = locationState?.noise ?: 0
    val deckCount = locationState?.itemDeck?.size ?: 0
    val readout = threatReadout(zombies, barricades, special, strings)
    val name = localizedLocationName(location, strings)
    val loot = remember(locationState?.itemDeck) { deckComposition(locationState) }
    val rotation = if (selected) 0f else seededRotation(location.id)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = rotation }
            .dowLift(selected, lift = 6.dp)
            .dowPress(),
    ) {
        DowPaper(
            modifier = Modifier.fillMaxSize(),
            stock = DowPaperStock.INDEX,
            selected = selected,
            elevation = if (selected) 11.dp else 6.dp,
            handlingSeed = location.id.hashCode(),
            borderColor = DowTokens.Ink.copy(alpha = 0.72f),
            onClick = onClick,
        ) {
            Column(Modifier.fillMaxSize()) {
                // Nameplate.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 30.dp, height = 20.dp)
                            .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                            .border(1.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            markerText(location.id, strings),
                            color = DowTokens.Bone,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = 13.sp,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        name,
                        color = DowTokens.Ink,
                        style = DowType.objectName(strings.isPersian),
                        fontSize = if (strings.isPersian) 14.sp else 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        loot.take(6).forEach { entry ->
                            DowGlyphIcon(
                                dowItemKindGlyph(entry.kind),
                                Modifier.size(9.dp),
                                color = dowItemKindColor(entry.kind),
                            )
                        }
                    }
                }

                // Photo window: exactly 3:2 so the full location photograph survives.
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    val photoHeight = (maxHeight - 6.dp).coerceAtLeast(24.dp)
                    val photoWidth = minOf(maxWidth - 24.dp, photoHeight * 1.5f).coerceAtLeast(30.dp)
                    val finalHeight = (photoWidth / 1.5f).coerceAtMost(photoHeight)
                    Box {
                        LocationPhotoPanel(
                            location = location,
                            modifier = Modifier
                                .width(photoWidth)
                                .height(finalHeight),
                        )
                        // Four dashed standee sockets along the photo's bottom edge.
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val shown = survivors.take(4)
                            shown.forEach { (player, survivor) ->
                                Box(
                                    Modifier
                                        .size(18.dp)
                                        .clickable { onSurvivorTap(survivor.instanceId) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(Modifier.fillMaxSize()) {
                                        drawCircle(
                                            DowTokens.Bone.copy(alpha = 0.85f),
                                            size.minDimension * 0.36f,
                                            center,
                                            style = Stroke(1.2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3f, 2f))),
                                        )
                                        drawCircle(
                                            DowTokens.playerColor(player.colorIndex),
                                            size.minDimension * 0.22f,
                                            center,
                                        )
                                    }
                                }
                            }
                            repeat((4 - shown.size).coerceAtLeast(0)) {
                                Canvas(Modifier.size(18.dp)) {
                                    drawCircle(
                                        DowTokens.Bone.copy(alpha = 0.5f),
                                        size.minDimension * 0.36f,
                                        center,
                                        style = Stroke(1.2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3f, 2f))),
                                    )
                                }
                            }
                        }
                    }
                }

                // Hazard band: three shared sockets and the door stamp.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TinyThreats(zombies, barricades, special, dot = 13.dp)
                    Spacer(Modifier.width(5.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            readout.label,
                            color = readout.color,
                            style = DowType.label(strings.isPersian),
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                        if (readout.full) {
                            Text(
                                strings.nextKills,
                                color = DowTokens.Oxblood.copy(alpha = 0.85f),
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }

                // Search well: a dark recess with the deck stack and noise ears.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .background(DowTokens.Ink)
                        .padding(horizontal = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Canvas(Modifier.size(26.dp)) {
                        drawCircle(
                            DowTokens.Parchment.copy(alpha = 0.22f),
                            size.minDimension * 0.30f,
                            Offset(size.width * 0.44f, size.height * 0.40f),
                            style = Stroke(1.8f),
                        )
                        drawLine(
                            DowTokens.Parchment.copy(alpha = 0.22f),
                            Offset(size.width * 0.56f, size.height * 0.54f),
                            Offset(size.width * 0.78f, size.height * 0.78f),
                            2f,
                            cap = StrokeCap.Round,
                        )
                    }
                    Column {
                        Row(verticalAlignment = Alignment.Bottom) {
                            repeat(3) { index ->
                                Box(
                                    Modifier
                                        .padding(start = if (index == 0) 0.dp else 2.dp)
                                        .offset(y = if (index == 2) (-2).dp else 0.dp)
                                        .size(width = 13.dp, height = 18.dp)
                                        .background(DowTokens.Parchment.copy(alpha = 0.9f - index * 0.12f), RoundedCornerShape(1.dp))
                                        .border(1.dp, DowTokens.PaperShadow.copy(alpha = 0.6f), RoundedCornerShape(1.dp)),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        strings.digit(deckCount),
                        color = DowTokens.Hazard,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 14.sp,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            stampText(strings.noise, strings),
                            color = DowTokens.Parchment.copy(alpha = 0.55f),
                            style = DowType.label(strings.isPersian),
                            fontSize = 9.sp,
                            maxLines = 1,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(3) { index ->
                                DowGlyphIcon(
                                    DowGlyph.EAR,
                                    Modifier.size(10.dp),
                                    color = if (index < noise) DowTokens.Hazard else DowTokens.Parchment.copy(alpha = 0.25f),
                                )
                            }
                            Spacer(Modifier.width(3.dp))
                            Text(
                                strings.digit(noise),
                                color = DowTokens.Parchment,
                                style = DowType.instrument(strings.isPersian),
                                fontSize = 11.sp,
                            )
                        }
                    }
                }

                // Footer code.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(18.dp)
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "L-${markerText(location.id, strings)}",
                        color = DowTokens.InkMuted,
                        style = DowType.micro(strings.isPersian),
                        fontSize = 8.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        location.set.name.take(4),
                        color = DowTokens.InkMuted.copy(alpha = 0.8f),
                        style = DowType.micro(strings.isPersian),
                        fontSize = 8.sp,
                    )
                }
            }
        }
        if (selected) {
            DowWaxSeal(
                markerText(location.id, strings),
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(24.dp),
                color = DowTokens.Oxblood,
                seed = location.id.hashCode(),
            )
        }
    }
}

@Composable
private fun LocationGridTile(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val accent = Color(location.accent)
    val zombies = locationState?.zombies ?: 0
    val barricades = locationState?.barricades ?: 0
    val special = locationState?.specialZombies ?: 0
    val deckCount = locationState?.itemDeck?.size ?: 0
    val readout = threatReadout(zombies, barricades, special, strings)
    val name = localizedLocationName(location, strings)
    Box(
        modifier = modifier
            .graphicsLayer { rotationZ = if (selected) 0f else seededRotation(location.id) * 0.6f }
            .dowLift(selected, lift = 4.dp)
            .dowPress(),
    ) {
        DowPaper(
            modifier = Modifier.fillMaxSize(),
            stock = DowPaperStock.INDEX,
            selected = selected,
            elevation = if (selected) 8.dp else 4.dp,
            handlingSeed = location.id.hashCode(),
            onClick = onClick,
        ) {
            Column(Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 5.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(width = 26.dp, height = 20.dp)
                            .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                            .border(1.dp, accent.copy(alpha = 0.9f), RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            markerText(location.id, strings),
                            color = DowTokens.Bone,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = 11.sp,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(5.dp))
                    Text(
                        name,
                        color = DowTokens.Ink,
                        style = DowType.objectName(strings.isPersian),
                        fontSize = if (strings.isPersian) 13.sp else 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TinyThreats(zombies, barricades, special, dot = 9.dp)
                    Spacer(Modifier.weight(1f))
                    Text(
                        readout.label,
                        color = readout.color,
                        style = DowType.label(strings.isPersian),
                        fontSize = 9.sp,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    DowGlyphIcon(DowGlyph.BUST, Modifier.size(11.dp), color = DowTokens.InkMuted)
                    Text(
                        strings.ratio(survivors.size, location.survivorCapacity),
                        color = DowTokens.Ink,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.weight(1f))
                    DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(10.dp), color = DowTokens.InkMuted)
                    Text(
                        strings.digit(deckCount),
                        color = DowTokens.InkMuted,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
            }
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(accent),
            )
        }
    }
}

// ===========================================================================
// Module outposts
// ===========================================================================

@Composable
private fun ModuleThumb(location: DowLocationDef, modifier: Modifier = Modifier) {
    val accent = Color(location.accent)
    Canvas(
        modifier
            .background(DowTokens.Ink)
            .border(1.dp, DowTokens.Bone.copy(alpha = 0.35f)),
    ) {
        drawRect(
            Brush.linearGradient(
                listOf(accent.copy(alpha = 0.85f), DowTokens.Ink),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            ),
        )
        val district = BoardPlaces.district(location.id)
        drawLandmark(
            district?.landmark ?: BoardLandmark.SHED,
            size.width * 0.5f,
            size.height * 0.58f,
            size.minDimension * 0.46f,
        )
        drawRect(
            Brush.verticalGradient(listOf(Color.Transparent, DowTokens.Ink.copy(alpha = 0.45f))),
        )
    }
}

@Composable
private fun OutpostCard(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val name = localizedLocationName(location, strings)
    val zombies = locationState?.zombies ?: 0
    val barricades = locationState?.barricades ?: 0
    val special = locationState?.specialZombies ?: 0
    DowPaper(
        modifier = modifier.dowLift(selected, lift = 3.dp).dowPress(),
        stock = DowPaperStock.INDEX,
        selected = selected,
        elevation = if (selected) 8.dp else 4.dp,
        handlingSeed = location.id.hashCode(),
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ModuleThumb(
                location = location,
                modifier = Modifier
                    .size(width = 36.dp, height = 48.dp)
                    .clip(RoundedCornerShape(2.dp)),
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    name,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                TinyThreats(zombies, barricades, special, dot = 8.dp)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    DowGlyphIcon(DowGlyph.BUST, Modifier.size(9.dp), color = DowTokens.InkMuted)
                    Text(
                        strings.digit(survivors.size),
                        color = DowTokens.Ink,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                    DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(9.dp), color = DowTokens.InkMuted)
                    Text(
                        strings.digit(locationState?.itemDeck?.size ?: 0),
                        color = DowTokens.InkMuted,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun OutpostsStrip(
    state: DowGameState,
    strings: DowStrings,
    handlers: BoardHandlers,
    selectedLocationId: String?,
    modifier: Modifier = Modifier,
) {
    val outposts = BoardPlaces.outpostIds.filter { it in state.locations }
    if (outposts.isEmpty()) return
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        outposts.forEach { id ->
            val location = DowContent.locationById(id) ?: return@forEach
            OutpostCard(
                state = state,
                location = location,
                strings = strings,
                selected = selectedLocationId == id,
                onClick = {
                    handlers.focus(id)
                    handlers.openLocation(id)
                },
                modifier = Modifier.size(width = 128.dp, height = 76.dp),
            )
        }
    }
}

@Composable
private fun OutskirtChip(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val name = localizedLocationName(location, strings)
    DowPaper(
        modifier = modifier.dowLift(selected, lift = 3.dp).dowPress(),
        stock = DowPaperStock.INDEX,
        selected = selected,
        elevation = 4.dp,
        handlingSeed = location.id.hashCode(),
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    markerText(location.id, strings),
                    color = DowTokens.Oxblood,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = 9.sp,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    strings.digit(survivors.size),
                    color = DowTokens.InkMuted,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = 11.sp,
                )
            }
            Text(
                name,
                color = DowTokens.Ink,
                style = DowType.objectName(strings.isPersian),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.weight(1f))
            TinyThreats(
                locationState?.zombies ?: 0,
                locationState?.barricades ?: 0,
                locationState?.specialZombies ?: 0,
                dot = 7.dp,
            )
        }
    }
}

@Composable
private fun OutskirtsRow(
    state: DowGameState,
    strings: DowStrings,
    outpostIds: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        outpostIds.take(4).forEach { id ->
            val location = DowContent.locationById(id) ?: return@forEach
            OutskirtChip(
                state = state,
                location = location,
                strings = strings,
                selected = false,
                onClick = { onPick(id) },
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
            )
        }
    }
}

// ===========================================================================
// The colony: a walled floor plan, not a dashboard
// ===========================================================================

private fun nextColonyDoor(state: DowGameState): Int {
    val zombies = state.colony.entranceZombies
    val barricades = state.colony.entranceBarricades
    val cursor = state.colonyZombieEntranceCursor.coerceIn(0, 5)
    for (offset in 0 until 6) {
        val door = (cursor + offset) % 6
        if (zombies[door] + barricades[door] < 3) return door
    }
    return cursor
}


private fun attackDoor(state: DowGameState): Int? {
    val zombies = state.colony.entranceZombies
    if (zombies.sum() <= 0) return null
    return zombies.indices.maxByOrNull { zombies[it] }
}

private fun doorDescription(
    index: Int,
    zombies: Int,
    barricades: Int,
    special: Int,
    strings: DowStrings,
): String {
    val readout = threatReadout(zombies, barricades, special, strings)
    return buildString {
        append(strings.door)
        append(" ")
        append(strings.doorCode(index))
        append(", ")
        append(strings.zombies)
        append(" ")
        append(strings.digit(zombies + special))
        append(", ")
        append(strings.barricade)
        append(" ")
        append(strings.digit(barricades))
        append(", ")
        append(readout.label)
        if (readout.full) {
            append(", ")
            append(strings.nextKills)
        }
    }
}

@Composable
private fun ColonyStage(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    compact: Boolean,
    interactive: Boolean,
    onOpen: (() -> Unit)?,
    onSurvivorTap: (String) -> Unit,
    onDoorTap: ((Int) -> Unit)?,
    onCrisisTap: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val survivors = state.survivorsAt(DowBoard.COLONY_ID)
    val helpless = state.colony.inCareCount()
    val carePeople = remember(state.colony.helplessPeople, state.colony.helpless, strings.isPersian) {
        dowCarePeople(state, strings)
    }
    val objective = state.mainObjective()
    val goal = if (state.settings.isHardcore() || state.settings.isCoop()) objective.hardcoreGoal else objective.goal
    val evaluation = DowEngine.evaluateMainObjective(state)
    val crisis = state.currentCrisis()
    val crisisScore = DowEngine.crisisScore(state)
    val crisisNeeded = DowEngine.crisisNeeded(state)
    val morale = state.colony.morale
    val lampAlpha = if (morale <= 2) 0.55f else 0.85f
    val attack = attackDoor(state)
    val nextDoor = nextColonyDoor(state)
    val barricadeDoor = DowEngine.nextBarricadeDoor(state)
    val latestOverrun = state.log.lastOrNull { it.key == "OVERRUN" }
    var overrunVisible by remember { mutableStateOf(false) }
    LaunchedEffect(latestOverrun?.id) {
        if (latestOverrun != null) {
            overrunVisible = true
            kotlinx.coroutines.delay(1400)
            overrunVisible = false
        }
    }
    val clickModifier = if (onOpen != null) {
        Modifier.clickable(onClick = onOpen)
    } else {
        Modifier
    }
    val stageDescription = buildString {
        append(strings.colony)
        append(", ")
        append(strings.morale)
        append(" ")
        append(strings.digit(morale))
        append(", ")
        append(strings.food)
        append(" ")
        append(strings.digit(state.colony.food))
        append(", ")
        append(strings.waste)
        append(" ")
        append(strings.digit(state.colony.waste.size))
        append(", ")
        append(strings.inOurCare)
        append(" ")
        append(strings.digit(helpless))
    }
    BoxWithConstraints(
        modifier = modifier
            .shadow(if (selectedLocationId == DowBoard.COLONY_ID) 16.dp else 10.dp, RoundedCornerShape(5.dp))
            .clip(RoundedCornerShape(5.dp))
            .background(DowTokens.ColonyPlate)
            .then(clickModifier)
            .semantics { contentDescription = stageDescription },
    ) {
        val w = maxWidth
        val h = maxHeight
        val detailed = !compact && w >= 420.dp
        Canvas(Modifier.fillMaxSize()) {
            drawColonyArchitecture(
                morale = morale,
                lampAlpha = lampAlpha,
                hasCrisis = crisis != null,
                detailed = detailed,
            )
        }

        // Painted sign over the door.
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = h * 0.015f)
                .background(DowTokens.TableWood.copy(alpha = 0.92f), RoundedCornerShape(2.dp))
                .border(1.dp, DowTokens.Brass.copy(alpha = 0.7f), RoundedCornerShape(2.dp))
                .padding(horizontal = if (detailed) 10.dp else 5.dp, vertical = 1.dp),
        ) {
            Text(
                if (strings.isPersian) strings.colony else strings.colony.uppercase(Locale.US),
                color = DowTokens.Bone,
                style = DowType.objectName(strings.isPersian),
                fontSize = if (detailed) 19.sp else 13.sp,
                letterSpacing = if (strings.isPersian) 0.sp else if (detailed) 2.sp else 1.sp,
                maxLines = 1,
            )
        }

        // Bunks / occupant rail.
        if (detailed) {
            val visibleStandees = if (w >= 500.dp) 8 else 6
            Row(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.14f, y = h * 0.125f)
                    .width(w * 0.72f)
                    .height(h * 0.14f),
                horizontalArrangement = Arrangement.spacedBy(1.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                survivors.take(visibleStandees).forEachIndexed { index, pair ->
                    val (player, survivor) = pair
                    DowStandee(
                        portraitSeed = survivorPortraitSeed(survivor),
                        name = survivorDisplayName(survivor, strings),
                        playerColor = DowTokens.playerColor(player.colorIndex),
                        wounds = survivor.wounds,
                        frostbite = survivor.frostbite,
                        despair = survivor.despair,
                        selected = selectedSurvivorId == survivor.instanceId,
                        onClick = { onSurvivorTap(survivor.instanceId) },
                        modifier = Modifier
                            .size(34.dp)
                            .dowStagger(index, stepMs = 20, distance = 6.dp),
                    )
                }
                if (survivors.size > visibleStandees) {
                    Text(
                        "+${survivors.size - visibleStandees}",
                        color = DowTokens.Bone,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
                if (survivors.isEmpty() && helpless == 0) {
                    Text(
                        strings.t("The bunks are empty.", "تخت‌ها خالی‌اند."),
                        color = DowTokens.Parchment.copy(alpha = 0.5f),
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                        modifier = Modifier.align(Alignment.CenterVertically),
                    )
                }
            }
        } else {
            // Compact summary pegs: one dot per occupant, player colour, helpless in frost.
            Canvas(
                Modifier
                    .absoluteOffset(x = w * 0.16f, y = h * 0.15f)
                    .width(w * 0.68f)
                    .height(10.dp),
            ) {
                val total = (survivors.size + helpless).coerceAtMost(8)
                val gap = size.width / 9f
                var x = gap * 0.5f
                survivors.take(8).forEach { (player, _) ->
                    if (x <= size.width) {
                        drawCircle(DowTokens.playerColor(player.colorIndex), 3.2f, Offset(x, size.height / 2f))
                        drawCircle(
                            DowTokens.Bone.copy(alpha = 0.4f),
                            3.9f,
                            Offset(x, size.height / 2f),
                            style = Stroke(0.8f),
                        )
                        x += gap
                    }
                }
                repeat((total - survivors.size).coerceAtLeast(0)) {
                    if (x <= size.width) {
                        drawCircle(DowTokens.Frost, 3.2f, Offset(x, size.height / 2f))
                        drawCircle(
                            DowTokens.Bone.copy(alpha = 0.4f),
                            3.9f,
                            Offset(x, size.height / 2f),
                            style = Stroke(0.8f),
                        )
                        x += gap
                    }
                }
            }
        }

        // Care corner.
        if (detailed) {
            Column(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.13f, y = h * 0.25f)
                    .width(w * 0.24f)
                    .height(h * 0.30f),
            ) {
                Text(
                    strings.inOurCareCount(helpless),
                    color = DowTokens.Frost,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
                carePeople.take(4).chunked(2).forEach { rowPeople ->
                    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
                        rowPeople.forEachIndexed { index, person ->
                            DowHelplessToken(
                                name = person.name,
                                portraitSeed = person.portraitSeed,
                                onClick = onOpen,
                                modifier = Modifier
                                    .size(44.dp)
                                    .dowStagger(index, stepMs = 20),
                            )
                        }
                    }
                }
                if (carePeople.size > 4) {
                    Text(
                        "+${carePeople.size - 4}",
                        color = DowTokens.Bone,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
            }
        } else {
            val careDescription = carePeople.joinToString(", ") { it.name }
            Row(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.14f, y = h * 0.27f)
                    .width(w * 0.24f)
                    .semantics {
                        contentDescription = if (careDescription.isBlank()) {
                            strings.inOurCareCount(helpless)
                        } else {
                            "${strings.inOurCareCount(helpless)}: $careDescription"
                        }
                    }
                    .then(if (onOpen != null) Modifier.clickable(onClick = onOpen) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                repeat(minOf(carePeople.size, 3)) {
                    DowGlyphIcon(DowGlyph.BUST, Modifier.size(9.dp), color = DowTokens.Frost)
                }
                Spacer(Modifier.width(1.dp))
                Text(
                    strings.digit(helpless),
                    color = DowTokens.Snow,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = 11.sp,
                    maxLines = 1,
                )
            }
        }

        // Morale rail readout (the physical holes are in the architecture canvas).
        Column(
            modifier = Modifier
                .absoluteOffset(x = w * (if (detailed) 0.86f else 0.82f), y = h * (if (detailed) 0.17f else 0.16f))
                .width(w * 0.13f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                DowGlyphIcon(DowGlyph.BELL, Modifier.size(if (detailed) 13.dp else 10.dp), color = DowTokens.Brass)
                Text(
                    strings.digit(morale),
                    color = if (morale <= 2) DowTokens.Crimson else DowTokens.Hazard,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = if (detailed) 20.sp else 15.sp,
                    maxLines = 1,
                )
            }
            if (state.colony.starvation > 0) {
                Text(
                    strings.starvationCount(state.colony.starvation),
                    color = DowTokens.Crimson,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Objective pinned to the west wall.
        val objectiveBox = if (detailed) {
            Modifier
                .absoluteOffset(x = w * 0.025f, y = h * 0.150f)
                .size(w * 0.12f, h * 0.135f)
        } else {
            Modifier
                .absoluteOffset(x = w * 0.06f, y = h * 0.42f)
                .size(w * 0.16f, h * 0.12f)
        }
        DowPaper(
            modifier = objectiveBox,
            stock = DowPaperStock.MANILA,
            elevation = 3.dp,
            handlingSeed = objective.id.hashCode(),
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(DowTokens.Oxblood.copy(alpha = 0.8f), 2.2f, Offset(size.width / 2f, 3f))
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(3.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (detailed) {
                    Text(
                        if (strings.isPersian) objective.titleFa else objective.titleEn,
                        color = DowTokens.Ink,
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                }
                Text(
                    strings.ratio(evaluation.progress, goal.target),
                    color = if (evaluation.complete) DowTokens.MossInk else DowTokens.Oxblood,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = if (detailed) 14.sp else 11.sp,
                    maxLines = 1,
                )
            }
        }

        // Workshop / improvements.
        if (detailed) {
            Column(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.63f, y = h * 0.26f)
                    .width(w * 0.21f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    strings.workshop,
                    color = DowTokens.Parchment.copy(alpha = 0.65f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    repeat(3) { index ->
                        val improvement = state.colony.improvements.getOrNull(index)
                        Box(
                            Modifier
                                .size(22.dp)
                                .background(
                                    if (improvement?.completed == true) DowTokens.Moss.copy(alpha = 0.7f) else DowTokens.Table.copy(alpha = 0.25f),
                                    RoundedCornerShape(2.dp),
                                )
                                .border(1.dp, DowTokens.Brass.copy(alpha = 0.55f), RoundedCornerShape(2.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (improvement != null) {
                                DowGlyphIcon(DowGlyph.WRENCH, Modifier.size(12.dp), color = DowTokens.Bone)
                            }
                        }
                    }
                    Spacer(Modifier.width(3.dp))
                    DowGlyphIcon(DowGlyph.CARTRIDGE, Modifier.size(11.dp), color = DowTokens.Hazard)
                    Text(
                        strings.digit(state.colony.bullets),
                        color = DowTokens.Bone,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.58f, y = h * 0.28f)
                    .width(w * 0.16f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                repeat(3) { index ->
                    Box(
                        Modifier
                            .size(5.dp)
                            .background(
                                if (state.colony.improvements.getOrNull(index)?.completed == true) DowTokens.Moss else DowTokens.Table.copy(alpha = 0.4f),
                            ),
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    strings.digit(state.colony.bullets),
                    color = DowTokens.Hazard,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }

        // Pantry.
        val pantryModifier = if (detailed) {
            Modifier
                .absoluteOffset(x = w * 0.25f, y = h * 0.66f)
                .size(w * 0.16f, h * 0.16f)
        } else {
            Modifier
                .absoluteOffset(x = w * 0.24f, y = h * 0.60f)
                .size(w * 0.16f, h * 0.20f)
        }
        Column(
            modifier = pantryModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                DowGlyphIcon(DowGlyph.TIN, Modifier.size(if (detailed) 15.dp else 11.dp), color = DowTokens.Hazard)
                Text(
                    strings.digit(state.colony.food),
                    color = DowTokens.Bone,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = if (detailed) 20.sp else 14.sp,
                )
            }
            val need = DowEngine.requiredFood(state)
            Text(
                strings.needsFood(need),
                color = if (state.colony.food >= need) DowTokens.Moss else DowTokens.Crimson,
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
                maxLines = 1,
            )
            if (detailed) {
                Text(
                    strings.pantry,
                    color = DowTokens.Parchment.copy(alpha = 0.55f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }

        // Waste heap.
        val wasteCount = state.colony.waste.size
        val wasteModifier = if (detailed) {
            Modifier
                .absoluteOffset(x = w * 0.70f, y = h * 0.66f)
                .size(w * 0.17f, h * 0.16f)
        } else {
            Modifier
                .absoluteOffset(x = w * 0.62f, y = h * 0.60f)
                .size(w * 0.14f, h * 0.20f)
        }
        Column(
            modifier = wasteModifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                strings.digit(wasteCount),
                color = if (wasteCount >= 10) DowTokens.Crimson else DowTokens.Bone,
                style = DowType.instrument(strings.isPersian),
                fontSize = if (detailed) 18.sp else 13.sp,
            )
            Canvas(Modifier.width(if (detailed) 52.dp else 26.dp).height(6.dp)) {
                val slots = 10
                repeat(slots) { index ->
                    val x = size.width * (index + 0.5f) / slots
                    drawLine(
                        if (index < wasteCount.coerceAtMost(10)) DowTokens.Rust else DowTokens.Parchment.copy(alpha = 0.25f),
                        Offset(x, 0f),
                        Offset(x, size.height),
                        2f,
                    )
                }
            }
            if (wasteCount >= 10) {
                Text(
                    strings.t("−1 MORALE", "−۱ روحیه"),
                    color = DowTokens.Crimson,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            } else if (detailed) {
                Text(
                    strings.heap,
                    color = DowTokens.Parchment.copy(alpha = 0.55f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }

        // Radio / crisis pin.
        if (crisis != null) {
            val crisisModifier = if (detailed) {
                Modifier
                    .absoluteOffset(x = w * 0.43f, y = h * 0.80f)
                    .size(w * 0.16f, h * 0.16f)
            } else {
                Modifier
                    .absoluteOffset(x = w * 0.43f, y = h * 0.62f)
                    .size(w * 0.17f, h * 0.18f)
            }
            val crisisClick = if (onCrisisTap != null) {
                Modifier.minimumInteractiveComponentSize().clickable(onClick = onCrisisTap)
            } else {
                Modifier
            }
            Box(modifier = crisisModifier.then(crisisClick)) {
                DowPaper(
                    modifier = Modifier.fillMaxSize(),
                    stock = DowPaperStock.FORM,
                    elevation = 3.dp,
                    handlingSeed = crisis.id.hashCode(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(2.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        DowGlyphIcon(
                            DowGlyph.RADIO_TOWER,
                            Modifier.size(if (detailed) 13.dp else 10.dp),
                            color = DowTokens.Oxblood,
                        )
                        if (detailed) {
                            Text(
                                if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                color = DowTokens.Ink,
                                style = DowType.bodySmall(strings.isPersian),
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Text(
                            strings.ratio(crisisScore, crisisNeeded),
                            color = if (crisisScore >= crisisNeeded) DowTokens.MossInk else DowTokens.Oxblood,
                            style = DowType.instrument(strings.isPersian),
                            fontSize = if (detailed) 13.sp else 11.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        } else if (detailed) {
            Text(
                strings.t("No active crisis", "بحران فعالی نیست"),
                color = DowTokens.Parchment.copy(alpha = 0.45f),
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
                modifier = Modifier
                    .absoluteOffset(x = w * 0.43f, y = h * 0.86f)
                    .width(w * 0.18f),
                textAlign = TextAlign.Center,
            )
        }

        // Memorial wall: chalk ticks and names.
        if (detailed) {
            val fallen = state.allSurvivors().filter { it.second.isDead }.map { it.second }
            Column(
                modifier = Modifier
                    .absoluteOffset(x = w * 0.03f, y = h * 0.75f)
                    .width(w * 0.19f),
                verticalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Text(
                    strings.memorial,
                    color = DowTokens.Parchment.copy(alpha = 0.55f),
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
                fallen.take(3).forEach { survivor ->
                    Text(
                        survivorDisplayName(survivor, strings),
                        color = DowTokens.Snow.copy(alpha = 0.72f),
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (fallen.size > 3) {
                    Text(
                        "+${fallen.size - 3}",
                        color = DowTokens.Snow.copy(alpha = 0.6f),
                        style = DowType.instrument(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
                if (state.totalHelplessLost > 0) {
                    Text(
                        strings.t(
                            "${strings.digit(state.totalHelplessLost)} in our care",
                            "${strings.digit(state.totalHelplessLost)} زیر پرستار ما",
                        ),
                        color = DowTokens.Snow.copy(alpha = 0.6f),
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 9.sp,
                        maxLines = 1,
                    )
                }
            }
        } else {
            Text(
                strings.digit(state.totalSurvivorsLost + state.totalHelplessLost),
                color = DowTokens.Snow.copy(alpha = 0.55f),
                style = DowType.instrument(strings.isPersian),
                fontSize = 9.sp,
                modifier = Modifier
                    .absoluteOffset(x = w * 0.06f, y = h * 0.80f)
                    .width(w * 0.14f)
                    .semantics {
                        contentDescription = strings.memorial + " " +
                            strings.digit(state.totalSurvivorsLost + state.totalHelplessLost)
                    },
            )
        }

        // Lamp note when the colony is cold.
        if (morale <= 2) {
            Text(
                strings.lampIsLow,
                color = DowTokens.Crimson.copy(alpha = 0.9f),
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
                modifier = Modifier
                    .absoluteOffset(x = w * 0.40f, y = h * 0.50f)
                    .width(w * 0.22f),
                textAlign = TextAlign.Center,
            )
        }

        // Six numbered doors. Phone/portrait plates keep a 44x32 visual inside a 48dp hit box;
        // the tablet ring gets the full 78x54 dossier plate.
        val doorWidth = if (detailed) 78.dp else 44.dp
        val doorHeight = if (detailed) 54.dp else 32.dp
        val doorHitWidth = if (detailed) 78.dp else 48.dp
        val doorHitHeight = if (detailed) 54.dp else 48.dp
        for (index in 0 until 6) {
            val z = state.colony.entranceZombies.getOrElse(index) { 0 }
            val b = state.colony.entranceBarricades.getOrElse(index) { 0 }
            val special = 0
            val offset = when (index) {
                0 -> Offset(0f, h.value * 0.30f)
                1 -> Offset(0f, h.value * 0.56f)
                2 -> Offset(w.value * 0.24f, h.value - doorHitHeight.value)
                3 -> Offset(w.value * 0.62f, h.value - doorHitHeight.value)
                4 -> Offset(w.value - doorHitWidth.value, h.value * 0.56f)
                else -> Offset(w.value - doorHitWidth.value, h.value * 0.30f)
            }
            ColonyDoorPlate(
                index = index,
                zombies = z,
                barricades = b,
                special = special,
                nextArrival = index == nextDoor,
                attackTarget = attack == index,
                barricadeTarget = index == barricadeDoor,
                strings = strings,
                detailed = detailed,
                plateWidth = doorWidth,
                plateHeight = doorHeight,
                hitWidth = doorHitWidth,
                hitHeight = doorHitHeight,
                onClick = if (interactive && onDoorTap != null) {
                    { onDoorTap(index) }
                } else {
                    null
                },
                modifier = Modifier
                    .absoluteOffset(x = offset.x.dp, y = offset.y.dp),
            )
        }

        // One-beat OVERRUN stamp after a colony kill; the static door stamps remain.
        if (overrunVisible) {
            Text(
                strings.overrun,
                color = DowTokens.Crimson,
                style = DowType.stamp(strings.isPersian),
                fontSize = if (detailed) 18.sp else 11.sp,
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = -6f }
                    .background(DowTokens.Bone.copy(alpha = 0.88f), RoundedCornerShape(2.dp))
                    .border(1.dp, DowTokens.Crimson, RoundedCornerShape(2.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }

        // The lamp glow is drawn by the architecture; its alpha is tied to morale.
        if (lampAlpha < 0.6f) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(
                    DowTokens.TableEdge.copy(alpha = 0.22f),
                    size.minDimension * 0.18f,
                    Offset(size.width * 0.5f, size.height * 0.63f),
                )
            }
        }
    }
}

@Composable
private fun ColonyDoorPlate(
    index: Int,
    zombies: Int,
    barricades: Int,
    special: Int,
    nextArrival: Boolean,
    attackTarget: Boolean,
    barricadeTarget: Boolean,
    strings: DowStrings,
    detailed: Boolean,
    plateWidth: Dp,
    plateHeight: Dp,
    hitWidth: Dp,
    hitHeight: Dp,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val readout = threatReadout(zombies, barricades, special, strings)
    val description = doorDescription(index, zombies, barricades, special, strings)
    Box(
        modifier = modifier
            .size(hitWidth, hitHeight)
            .semantics { contentDescription = description }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        DowPaper(
            modifier = Modifier.size(plateWidth, plateHeight),
            stock = DowPaperStock.MANILA,
            elevation = if (nextArrival || attackTarget) 7.dp else 3.dp,
            handlingSeed = 41 + index * 17,
            borderColor = if (readout.full) DowTokens.Oxblood.copy(alpha = 0.85f) else DowTokens.Ink.copy(alpha = 0.55f),
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(if (detailed) 4.dp else 1.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        strings.doorCode(index),
                        color = DowTokens.Ink,
                        style = DowType.instrument(strings.isPersian),
                        fontSize = if (detailed) 16.sp else 9.sp,
                        maxLines = 1,
                    )
                    if (nextArrival) {
                        Spacer(Modifier.width(2.dp))
                        Box(
                            Modifier
                                .size(if (detailed) 6.dp else 4.dp)
                                .background(DowTokens.Ice, CircleShape)
                                .border(0.5.dp, DowTokens.Ink.copy(alpha = 0.5f), CircleShape),
                        )
                    }
                }
                TinyThreats(
                    zombies = zombies,
                    barricades = barricades,
                    specialZombies = special,
                    dot = if (detailed) 12.dp else 6.dp,
                    capacity = 3,
                )
                Text(
                    readout.label,
                    color = readout.color,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (barricadeTarget) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(2.dp, DowTokens.Brass.copy(alpha = 0.92f), RoundedCornerShape(4.dp)),
                )
            }
            if (attackTarget) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .border(2.dp, DowTokens.Hazard.copy(alpha = 0.85f), RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}

/**
 * The colony is drawn as a cutaway: roof, chimney, snow load, walled floor plan, six door gaps,
 * bunks, care mats, memorial chalk, morale rail holes, workshop bench, stove, pantry shelf,
 * waste heap, radio desk and pinned objective. No dashboard tiles, no navy block.
 */
private fun DrawScope.drawColonyArchitecture(
    morale: Int,
    lampAlpha: Float,
    hasCrisis: Boolean,
    detailed: Boolean,
) {
    val w = size.width
    val h = size.height
    val ink = DowTokens.Ink
    val plate = DowTokens.ColonyPlate

    drawRect(plate)
    drawRect(
        Brush.verticalGradient(
            listOf(DowTokens.ColonyPlateLight.copy(alpha = 0.75f), plate, DowTokens.TableEdge.copy(alpha = 0.35f)),
        ),
    )
    // Floor planks.
    var plankY = h * 0.15f
    val plankStep = if (detailed) h * 0.055f else h * 0.07f
    while (plankY < h) {
        drawLine(ink.copy(alpha = 0.10f), Offset(0f, plankY), Offset(w, plankY), 1f)
        plankY += plankStep
    }
    var plankX = w * 0.1f
    while (plankX < w) {
        drawLine(ink.copy(alpha = 0.06f), Offset(plankX, h * 0.14f), Offset(plankX, h), 1f)
        plankX += w * 0.12f
    }

    // Roof band, gable, chimney and snow load.
    val roofBottom = h * 0.13f
    drawRect(DowTokens.TableWood, topLeft = Offset.Zero, size = Size(w, roofBottom))
    val roof = Path().apply {
        moveTo(0f, roofBottom)
        lineTo(w * 0.5f, h * 0.015f)
        lineTo(w, roofBottom)
        close()
    }
    drawPath(roof, DowTokens.TableWood)
    drawPath(roof, DowTokens.Brass.copy(alpha = 0.18f))
    drawPath(roof, ink.copy(alpha = 0.55f), style = Stroke(if (detailed) 2.4f else 1.6f))
    for (index in 1..4) {
        val y = roofBottom * index / 5f
        drawLine(ink.copy(alpha = 0.14f), Offset(w * 0.04f, y), Offset(w * 0.96f, y), 1f)
    }
    drawRect(ink.copy(alpha = 0.55f), Offset(w * 0.68f, h * 0.015f), Size(w * 0.045f, h * 0.10f))
    drawLine(
        DowTokens.Snow.copy(alpha = 0.85f),
        Offset(w * 0.02f, roofBottom - 1f),
        Offset(w * 0.5f, h * 0.02f),
        if (detailed) 4.5f else 3f,
    )
    drawLine(
        DowTokens.Snow.copy(alpha = 0.75f),
        Offset(w * 0.5f, h * 0.02f),
        Offset(w * 0.98f, roofBottom - 1f),
        if (detailed) 4.5f else 3f,
    )
    repeat(if (detailed) 5 else 3) { index ->
        val x = w * (0.2f + index * 0.16f)
        drawLine(DowTokens.Ice.copy(alpha = 0.55f), Offset(x, roofBottom), Offset(x + 1.5f, roofBottom + h * 0.022f), 1.2f)
    }

    // Walls.
    val left = w * 0.025f
    val top = roofBottom
    val right = w * 0.975f
    val bottom = h * 0.985f
    drawRect(plate, Offset(left, top), Size(right - left, bottom - top))
    drawRect(
        ink.copy(alpha = 0.72f),
        Offset(left, top),
        Size(right - left, bottom - top),
        style = Stroke(if (detailed) 3f else 2.2f),
    )
    drawRect(DowTokens.Bone.copy(alpha = 0.10f), Offset(left, top), Size(right - left, 2f))
    drawRect(ink.copy(alpha = 0.20f), Offset(left, top), Size(if (detailed) 5f else 3f, bottom - top))
    drawRect(
        ink.copy(alpha = 0.20f),
        Offset(right - if (detailed) 5f else 3f, top),
        Size(if (detailed) 5f else 3f, bottom - top),
    )

    // Door gaps in the wall (the plates sit over them).
    val gapH = h * 0.12f
    val gapW = w * 0.10f
    listOf(top + h * 0.17f, top + h * 0.43f).forEach { y ->
        drawRect(plate, Offset(left - 1f, y), Size(5f, gapH))
        drawRect(ink.copy(alpha = 0.35f), Offset(left, y), Size(1.5f, gapH))
    }
    listOf(top + h * 0.43f, top + h * 0.17f).forEach { y ->
        drawRect(plate, Offset(right - 4f, y), Size(5f, gapH))
        drawRect(ink.copy(alpha = 0.35f), Offset(right - 1.5f, y), Size(1.5f, gapH))
    }
    listOf(w * 0.22f, w * 0.60f).forEach { x ->
        drawRect(plate, Offset(x, bottom - 1f), Size(gapW, 5f))
        drawRect(ink.copy(alpha = 0.3f), Offset(x, bottom - 1.5f), Size(gapW, 1.5f))
    }
    drawOval(DowTokens.Snow.copy(alpha = 0.32f), Offset(w * 0.22f, bottom - h * 0.045f), Size(gapW, h * 0.05f))
    drawOval(DowTokens.Snow.copy(alpha = 0.26f), Offset(w * 0.60f, bottom - h * 0.04f), Size(gapW, h * 0.045f))

    // Bunk shelves.
    drawRect(
        ink.copy(alpha = 0.18f),
        Offset(w * 0.14f, h * (if (detailed) 0.24f else 0.20f)),
        Size(w * 0.72f, if (detailed) 5f else 3f),
    )
    repeat(4) { index ->
        val bx = w * (0.17f + index * 0.18f)
        drawRect(ink.copy(alpha = 0.14f), Offset(bx, h * 0.155f), Size(w * 0.12f, h * 0.045f))
    }

    // Care corner mats.
    drawRect(DowTokens.Manila.copy(alpha = 0.22f), Offset(w * 0.14f, h * 0.29f), Size(w * 0.21f, h * 0.20f))
    drawRect(
        DowTokens.PaperShadow.copy(alpha = 0.30f),
        Offset(w * 0.14f, h * 0.29f),
        Size(w * 0.21f, if (detailed) 4f else 2f),
    )
    drawOval(DowTokens.Manila.copy(alpha = 0.22f), Offset(w * 0.16f, h * 0.33f), Size(w * 0.08f, h * 0.05f))
    drawOval(DowTokens.Manila.copy(alpha = 0.18f), Offset(w * 0.24f, h * 0.37f), Size(w * 0.07f, h * 0.045f))

    // Objective pin.
    drawCircle(
        DowTokens.Oxblood.copy(alpha = 0.9f),
        if (detailed) 3f else 2f,
        Offset(w * 0.11f, h * (if (detailed) 0.18f else 0.46f)),
    )

    // Memorial chalk wall.
    drawRect(DowTokens.Parchment.copy(alpha = 0.08f), Offset(w * 0.03f, h * 0.72f), Size(w * 0.19f, h * 0.20f))
    repeat(4) { index ->
        drawLine(
            DowTokens.Snow.copy(alpha = 0.30f),
            Offset(w * 0.05f, h * (0.76f + index * 0.035f)),
            Offset(w * (0.10f + index * 0.02f), h * (0.76f + index * 0.035f)),
            1f,
        )
    }

    // Morale rail: ten brass holes with a red peg.
    val railX = if (detailed) w * 0.945f else w * 0.91f
    val railTop = h * 0.30f
    val railBottom = h * 0.72f
    repeat(10) { index ->
        val y = railTop + (railBottom - railTop) * index / 9f
        drawCircle(
            DowTokens.Brass.copy(alpha = 0.55f),
            if (detailed) 4f else 2.6f,
            Offset(railX, y),
            style = Stroke(1.2f),
        )
        drawCircle(ink.copy(alpha = 0.3f), if (detailed) 2f else 1.3f, Offset(railX, y))
    }
    val pegIndex = morale.coerceIn(0, 10).let { if (it >= 10) 9 else it }
    val pegY = railTop + (railBottom - railTop) * pegIndex / 9f
    drawCircle(DowTokens.Blood.copy(alpha = 0.5f), if (detailed) 6f else 4f, Offset(railX + 1.5f, pegY + 2f))
    drawCircle(DowTokens.Crimson, if (detailed) 5f else 3.4f, Offset(railX, pegY))
    drawCircle(DowTokens.Bone.copy(alpha = 0.45f), if (detailed) 1.5f else 1f, Offset(railX - 1.5f, pegY - 1.5f))

    // Workshop bench.
    drawRect(ink.copy(alpha = 0.22f), Offset(w * 0.62f, h * 0.25f), Size(w * 0.29f, h * 0.13f))
    drawRect(DowTokens.Rust.copy(alpha = 0.35f), Offset(w * 0.63f, h * 0.27f), Size(w * 0.27f, h * 0.045f))
    repeat(3) { index ->
        drawRect(ink.copy(alpha = 0.25f), Offset(w * (0.66f + index * 0.07f), h * 0.35f), Size(w * 0.05f, h * 0.04f))
    }
    drawCircle(DowTokens.Ink.copy(alpha = 0.28f), w * 0.025f, Offset(w * 0.87f, h * 0.38f))

    // Pantry shelf.
    drawRect(ink.copy(alpha = 0.22f), Offset(w * 0.24f, h * 0.66f), Size(w * 0.18f, h * 0.16f))
    repeat(3) { index ->
        drawRect(DowTokens.Brass.copy(alpha = 0.45f), Offset(w * (0.25f + index * 0.05f), h * 0.70f), Size(w * 0.035f, h * 0.055f))
        drawCircle(
            DowTokens.Hazard.copy(alpha = 0.35f),
            w * 0.018f,
            Offset(w * (0.267f + index * 0.05f), h * 0.725f),
            style = Stroke(1f),
        )
    }

    // Waste heap.
    val heap = Path().apply {
        moveTo(w * 0.67f, h * 0.81f)
        lineTo(w * 0.71f, h * 0.73f)
        lineTo(w * 0.76f, h * 0.77f)
        lineTo(w * 0.80f, h * 0.71f)
        lineTo(w * 0.86f, h * 0.81f)
        close()
    }
    drawPath(heap, DowTokens.Rust.copy(alpha = 0.45f))
    drawPath(heap, ink.copy(alpha = 0.25f), style = Stroke(1f))
    repeat(3) { index ->
        drawLine(
            ink.copy(alpha = 0.20f),
            Offset(w * (0.70f + index * 0.04f), h * 0.79f),
            Offset(w * (0.73f + index * 0.04f), h * 0.75f),
            1f,
        )
    }

    // Stove and lamp. The warm pool is the only light source in the room.
    val stoveX = w * 0.47f
    val stoveY = h * 0.60f
    drawCircle(
        Brush.radialGradient(
            listOf(DowTokens.Lamp.copy(alpha = 0.42f * lampAlpha), Color.Transparent),
            center = Offset(stoveX, stoveY),
            radius = w * 0.22f,
        ),
        radius = w * 0.22f,
        center = Offset(stoveX, stoveY),
    )
    drawRoundRect(
        ink.copy(alpha = 0.55f),
        Offset(stoveX - w * 0.035f, stoveY - h * 0.02f),
        Size(w * 0.07f, h * 0.09f),
        androidx.compose.ui.geometry.CornerRadius(2f),
    )
    drawRect(
        DowTokens.Lamp.copy(alpha = 0.65f * lampAlpha),
        Offset(stoveX - w * 0.012f, stoveY + h * 0.005f),
        Size(w * 0.024f, h * 0.035f),
    )
    drawLine(ink.copy(alpha = 0.45f), Offset(stoveX, stoveY - h * 0.02f), Offset(stoveX, h * 0.22f), 1.2f)
    drawCircle(DowTokens.Lamp.copy(alpha = lampAlpha), w * 0.014f, Offset(stoveX, h * 0.20f))

    // Radio desk / crisis.
    drawRect(ink.copy(alpha = 0.24f), Offset(w * 0.44f, h * 0.80f), Size(w * 0.17f, h * 0.10f))
    drawLine(ink.copy(alpha = 0.45f), Offset(w * 0.46f, h * 0.80f), Offset(w * 0.44f, h * 0.75f), 1.4f)
    if (hasCrisis) {
        drawRect(DowTokens.Oxblood.copy(alpha = 0.35f), Offset(w * 0.46f, h * 0.815f), Size(w * 0.12f, h * 0.06f))
    }

    // Frost crystals at window corners.
    listOf(
        Offset(w * 0.06f, h * 0.16f),
        Offset(w * 0.94f, h * 0.16f),
        Offset(w * 0.06f, h * 0.94f),
        Offset(w * 0.94f, h * 0.94f),
    ).forEach { center ->
        repeat(3) { index ->
            val angle = (index * 60f) * kotlin.math.PI.toFloat() / 180f
            drawLine(
                DowTokens.Ice.copy(alpha = 0.30f),
                center,
                Offset(center.x + cos(angle) * w * 0.02f, center.y + sin(angle) * w * 0.02f),
                1f,
            )
        }
    }
    // A cold vignette keeps the warm stove readable.
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, DowTokens.TableEdge.copy(alpha = 0.30f)),
            center = Offset(w * 0.5f, h * 0.55f),
            radius = w * 0.75f,
        ),
    )
}

// ===========================================================================
// Board sheets
// ===========================================================================

private data class SheetAction(
    val label: String,
    val enabled: Boolean,
    val onClick: () -> Unit,
)

@Composable
private fun SheetActionGrid(
    actions: List<SheetAction>,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        actions.chunked(3).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                row.forEach { action ->
                    BoardActionButton(
                        label = action.label,
                        enabled = action.enabled,
                        accent = if (action.enabled) DowTokens.Oxblood else DowTokens.Ink,
                        onClick = action.onClick,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
        if (actions.none { it.enabled }) {
            Text(
                strings.t("No action is available right now.", "اکنون هیچ اقدامی در دسترس نیست."),
                color = DowTokens.Oxblood.copy(alpha = 0.8f),
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
private fun BoardSheet(
    title: String,
    subtitle: String?,
    strings: DowStrings,
    stock: DowPaperStock,
    handlingSeed: Int,
    onDismiss: () -> Unit,
    marker: String? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DowTokens.Table.copy(alpha = 0.78f))
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { onDismiss() })
                    },
            )
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val panelWidth = if (maxWidth > 700.dp) 560.dp else maxWidth
                DowPaper(
                    modifier = Modifier
                        .width(panelWidth)
                        .fillMaxHeight(0.94f)
                        .dowReveal(true)
                        .pointerInput(Unit) {
                            detectTapGestures(onTap = {})
                        },
                    stock = stock,
                    elevation = 14.dp,
                    handlingSeed = handlingSeed,
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (marker != null) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 34.dp, height = 24.dp)
                                        .background(DowTokens.Ink, RoundedCornerShape(2.dp))
                                        .border(1.dp, DowTokens.Hazard.copy(alpha = 0.7f), RoundedCornerShape(2.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        marker,
                                        color = DowTokens.Bone,
                                        style = DowType.instrument(strings.isPersian),
                                        fontSize = 14.sp,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                            }
                            Column(Modifier.weight(1f)) {
                                Text(
                                    title,
                                    color = DowTokens.Ink,
                                    style = DowType.objectName(strings.isPersian),
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Text(
                                        subtitle,
                                        color = DowTokens.InkMuted,
                                        style = DowType.bodySmall(strings.isPersian),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .minimumInteractiveComponentSize()
                                    .clickable(onClick = onDismiss),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "✕",
                                    color = DowTokens.Ink,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(DowTokens.Ink.copy(alpha = 0.18f)),
                        )
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            content = content,
                        )
                        if (footer != null) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .background(DowTokens.ParchmentWarm.copy(alpha = 0.35f))
                                    .padding(8.dp),
                            ) {
                                footer()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationSheet(
    state: DowGameState,
    location: DowLocationDef,
    strings: DowStrings,
    selectedSurvivorId: String?,
    isMyTurn: Boolean,
    handlers: BoardHandlers,
    onDismiss: () -> Unit,
) {
    val locationState = state.locations[location.id]
    val survivors = state.survivorsAt(location.id)
    val active = state.activePlayer()
    val selected = active?.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
        ?: active?.livingSurvivors()?.firstOrNull()
    val here = selected?.locationId == location.id
    val accent = Color(location.accent)
    val zombies = locationState?.zombies ?: 0
    val barricades = locationState?.barricades ?: 0
    val special = locationState?.specialZombies ?: 0
    val bandits = locationState?.bandits ?: 0
    val noise = locationState?.noise ?: 0
    val deckCount = locationState?.itemDeck?.size ?: 0
    val readout = threatReadout(zombies, barricades, special, strings)
    val name = localizedLocationName(location, strings)
    val description = if (strings.isPersian) location.descriptionFa else location.descriptionEn
    val loot = remember(locationState?.itemDeck) { deckComposition(locationState) }
    val enemiesHere = state.players.any { player ->
        player.id != active?.id && player.livingSurvivors().any { it.locationId == location.id }
    }
    val canSearch = location.id != DowBoard.COLONY_ID && location.searchable && deckCount > 0
    val hasDie = active?.unusedDice?.isNotEmpty() == true
    val survivorDef = selected?.let { DowContent.survivorById(it.cardId) }
    val canAbility = selected != null &&
        survivorDef != null &&
        !survivorDef.passive &&
        survivorDef.abilityKind != DowAbilityKind.NONE &&
        survivorDef.abilityKind != DowAbilityKind.FLAVOR &&
        (!survivorDef.abilityOncePerRound || !selected.abilityUsedThisRound) &&
        (survivorDef.abilityCost == 0 || active?.unusedDice?.any { it >= survivorDef.abilityCost } == true)
    var noiseChoice by remember { mutableIntStateOf(0) }
    val maxNoise = (3 - noise).coerceIn(0, 2)
    val actions = buildList {
        add(
            SheetAction(
                label = strings.travelHere,
                enabled = isMyTurn && !here && selected?.movedThisTurn != true && handlers.onTravel != null,
                onClick = {
                    handlers.onTravel?.invoke(location.id)
                    onDismiss()
                },
            ),
        )
        add(
            SheetAction(
                label = strings.searchHere,
                enabled = isMyTurn && here && canSearch && handlers.onSearch != null,
                onClick = {
                    handlers.onSearch?.invoke(noiseChoice.coerceAtMost(maxNoise))
                    onDismiss()
                },
            ),
        )
        add(
            SheetAction(
                label = strings.attackHere,
                enabled = isMyTurn && here && hasDie && handlers.onAttack != null &&
                    (zombies + special + bandits > 0 || enemiesHere),
                onClick = {
                    handlers.onAttack?.invoke()
                    onDismiss()
                },
            ),
        )
        add(
            SheetAction(
                label = strings.barricade,
                enabled = isMyTurn && here && hasDie && handlers.onBarricade != null,
                onClick = {
                    handlers.onBarricade?.invoke()
                    onDismiss()
                },
            ),
        )
        add(
            SheetAction(
                label = strings.useAbility,
                enabled = isMyTurn && here && handlers.onAbility != null && canAbility,
                onClick = {
                    selected?.let { handlers.onAbility?.invoke(it.instanceId) }
                    onDismiss()
                },
            ),
        )
        add(
            SheetAction(
                label = strings.inspectSurvivors,
                enabled = survivors.isNotEmpty(),
                onClick = {
                    survivors.firstOrNull()?.let { handlers.onSurvivorTap(it.second.instanceId) }
                    onDismiss()
                },
            ),
        )
    }

    BoardSheet(
        title = name,
        subtitle = localizedLocationSubtitle(location, strings),
        strings = strings,
        stock = DowPaperStock.INDEX,
        handlingSeed = location.id.hashCode(),
        marker = markerText(location.id, strings),
        onDismiss = onDismiss,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!isMyTurn) {
                    Text(
                        strings.t("Wait for your turn.", "منتظر نوبت خود بمانید."),
                        color = DowTokens.Oxblood.copy(alpha = 0.8f),
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
                SheetActionGrid(actions, strings)
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val photoWidth = minOf(maxWidth, 345.dp)
            val photoHeight = photoWidth / 1.5f
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                LocationPhotoPanel(
                    location = location,
                    modifier = Modifier
                        .width(photoWidth)
                        .height(photoHeight),
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            TinyThreats(zombies, barricades, special, dot = 18.dp)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    readout.label,
                    color = readout.color,
                    style = DowType.label(strings.isPersian),
                    fontSize = 11.sp,
                )
                if (readout.full) {
                    Text(
                        strings.nextKills,
                        color = DowTokens.Oxblood,
                        style = DowType.label(strings.isPersian),
                        fontSize = 9.sp,
                    )
                }
            }
            Text(
                strings.ratio(survivors.size, location.survivorCapacity),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian),
                fontSize = 14.sp,
            )
            Spacer(Modifier.width(8.dp))
            DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(12.dp), color = DowTokens.InkMuted)
            Text(
                strings.digit(deckCount),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian),
                fontSize = 14.sp,
            )
        }

        if (description.isNotBlank()) {
            Text(
                description,
                color = DowTokens.InkMuted,
                style = DowType.body(strings.isPersian),
                fontSize = 11.sp,
            )
        }

        if (canSearch) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    strings.noise,
                    color = DowTokens.Oxblood,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    (0..2).forEach { option ->
                        val cards = 1 + option
                        val enabled = option <= maxNoise
                        BoardActionButton(
                            label = if (strings.isPersian) {
                                "${strings.digit(cards)} کارت · " +
                                    if (option == 0) strings.quiet else "${strings.digit(option)} ${strings.noise}"
                            } else {
                                "$cards ${if (cards == 1) "card" else "cards"} · " +
                                    if (option == 0) "quiet" else "+$option noise"
                            },
                            enabled = enabled,
                            accent = if (noiseChoice == option) DowTokens.Oxblood else DowTokens.Ink,
                            onClick = { noiseChoice = option },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SectionHeading(strings.survivors, strings)
        if (survivors.isEmpty()) {
            Text(
                strings.t("No one is here.", "هیچ‌کس اینجا نیست."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        } else {
            survivors.forEach { (player, survivor) ->
                SurvivorStripRow(
                    survivor = survivor,
                    player = player,
                    strings = strings,
                    selected = selectedSurvivorId == survivor.instanceId,
                    onClick = { handlers.onSurvivorTap(survivor.instanceId) },
                )
            }
        }

        SectionHeading(strings.searchDeck, strings)
        if (loot.isEmpty()) {
            Text(
                strings.t("The deck is empty.", "دسته خالی است."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                loot.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { entry ->
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                DowGlyphIcon(
                                    dowItemKindGlyph(entry.kind),
                                    Modifier.size(13.dp),
                                    color = dowItemKindColor(entry.kind),
                                )
                                Text(
                                    itemKindLabel(entry.kind, strings),
                                    color = DowTokens.Ink,
                                    style = DowType.bodySmall(strings.isPersian),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    strings.digit(entry.count),
                                    color = DowTokens.Ink,
                                    style = DowType.instrument(strings.isPersian),
                                    fontSize = 11.sp,
                                )
                            }
                        }
                        repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        val moduleText = when (location.id) {
            DowBoard.RAXXON -> {
                val experiment = state.raxxon?.currentExperimentId?.let { DowModules.experimentById(it) }
                if (experiment != null) {
                    strings.t(
                        "Experiment: ${experiment.nameEn}",
                        "آزمایش: ${experiment.nameFa}",
                    )
                } else {
                    strings.t("The lab is sealed.", "آزمایشگاه مهروموم است.")
                }
            }
            DowBoard.BANDIT_HIDEOUT -> strings.t(
                "${bandits} bandits hold the hideout.",
                "${strings.digit(bandits)} راهزن مخفیگاه را در دست دارند.",
            )
            DowBoard.GRAVEYARD -> strings.t(
                "The fences are down. The graves are not quiet.",
                "حصارها فرو ریخته‌اند. قبرها ساکت نیستند.",
            )
            DowBoard.LONE_WOLF_DEN -> strings.t(
                "No zombies may be placed here.",
                "هیچ زامبی‌ای اینجا گذاشته نمی‌شود.",
            )
            else -> null
        }
        if (moduleText != null) {
            SectionHeading(strings.modules, strings)
            Text(
                moduleText,
                color = DowTokens.Ink,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(2.dp).background(accent))
            Spacer(Modifier.width(6.dp))
            Text(
                location.set.name,
                color = DowTokens.InkMuted,
                style = DowType.micro(strings.isPersian),
                fontSize = 8.sp,
            )
        }
    }
}

@Composable
private fun SectionHeading(text: String, strings: DowStrings) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(width = 3.dp, height = 12.dp).background(DowTokens.Oxblood))
        Spacer(Modifier.width(5.dp))
        Text(
            if (strings.isPersian) text else text.uppercase(Locale.US),
            color = DowTokens.Oxblood,
            style = DowType.label(strings.isPersian),
            fontSize = 9.sp,
            letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
        )
    }
}

@Composable
private fun SurvivorStripRow(
    survivor: DowSurvivorState,
    player: DowPlayerState,
    strings: DowStrings,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val name = survivorDisplayName(survivor, strings)
    val role = survivorRole(survivor, strings)
    val danger = !survivor.isDead && survivor.isAtDeathThreshold()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(if (selected) DowTokens.ParchmentWarm.copy(alpha = 0.45f) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        DowStandee(
            portraitSeed = survivorPortraitSeed(survivor),
            name = name,
            playerColor = DowTokens.playerColor(player.colorIndex),
            wounds = survivor.wounds,
            frostbite = survivor.frostbite,
            despair = survivor.despair,
            selected = selected,
            onClick = onClick,
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                color = DowTokens.Ink,
                style = DowType.objectName(strings.isPersian),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                role,
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (danger) {
                Text(
                    strings.t(
                        "One more wound kills. Limit ${strings.digit(survivor.woundLimit)}.",
                        "یک زخم دیگر می‌کشد. حد ${strings.digit(survivor.woundLimit)}.",
                    ),
                    color = DowTokens.Crimson,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                    maxLines = 1,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (survivor.wounds > 0) {
                DowConditionToken(DowConditionKind.BLEED, count = survivor.wounds, size = 20.dp)
            }
            if (survivor.frostbite > 0) {
                DowConditionToken(DowConditionKind.FROSTBITE, count = survivor.frostbite, size = 20.dp)
            }
            if (survivor.despair > 0) {
                DowConditionToken(DowConditionKind.DESPAIR, count = survivor.despair, size = 20.dp)
            }
        }
    }
}

@Composable
private fun ColonySheet(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    initialDoor: Int?,
    isMyTurn: Boolean,
    handlers: BoardHandlers,
    onDismiss: () -> Unit,
) {
    var selectedDoor by remember(initialDoor) { mutableStateOf(initialDoor) }
    var selectedHelpless by remember { mutableStateOf<Int?>(null) }
    val survivors = state.survivorsAt(DowBoard.COLONY_ID)
    val helpless = state.colony.inCareCount()
    val carePeople = remember(state.colony.helplessPeople, state.colony.helpless, strings.isPersian) {
        dowCarePeople(state, strings)
    }
    val occupants = survivors.size + helpless
    val crisis = state.currentCrisis()
    val objective = state.mainObjective()
    val goal = if (state.settings.isHardcore() || state.settings.isCoop()) objective.hardcoreGoal else objective.goal
    val evaluation = DowEngine.evaluateMainObjective(state)
    val fallen = state.allSurvivors().filter { it.second.isDead }.map { it.first to it.second }
    val active = state.activePlayer()
    val selected = active?.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
        ?: active?.livingSurvivors()?.firstOrNull()
    val atColony = selected?.locationId == DowBoard.COLONY_ID
    val barricadeDoor = DowEngine.nextBarricadeDoor(state)
    val actions = listOf(
        SheetAction(
            label = strings.barricadeDoorLabel(barricadeDoor),
            enabled = isMyTurn && atColony && active?.unusedDice?.isNotEmpty() == true && handlers.onBarricade != null,
            onClick = {
                handlers.onBarricade?.invoke()
                onDismiss()
            },
        ),
        SheetAction(
            label = strings.t("Move here", "سفر به اینجا"),
            enabled = isMyTurn && !atColony && selected?.movedThisTurn != true && handlers.onTravel != null,
            onClick = {
                handlers.onTravel?.invoke(DowBoard.COLONY_ID)
                onDismiss()
            },
        ),
        SheetAction(
            label = strings.crisis,
            enabled = crisis != null && handlers.onOpenCrisis != null,
            onClick = {
                handlers.onOpenCrisis?.invoke()
                onDismiss()
            },
        ),
    )

    BoardSheet(
        title = strings.colony,
        subtitle = strings.sixDoorsOneStove,
        strings = strings,
        stock = DowPaperStock.FORM,
        handlingSeed = 1954,
        onDismiss = onDismiss,
        footer = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    strings.t(
                        "Barricade targets door ${strings.doorCode(barricadeDoor)}.",
                        "سنگر روی در ${strings.doorCode(barricadeDoor)} ساخته می‌شود.",
                    ),
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                )
                SheetActionGrid(actions, strings)
            }
        },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            ColonyStage(
                state = state,
                strings = strings,
                selectedSurvivorId = selectedSurvivorId,
                selectedLocationId = DowBoard.COLONY_ID,
                compact = false,
                interactive = true,
                onOpen = null,
                onSurvivorTap = handlers.onSurvivorTap,
                onDoorTap = { selectedDoor = it },
                onCrisisTap = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(560f / 440f),
            )
        }

        selectedDoor?.let { door ->
            DoorInspector(
                index = door,
                state = state,
                strings = strings,
                onClose = { selectedDoor = null },
            )
        }

        SectionHeading(strings.doors, strings)
        for (index in 0 until 6) {
            val doorZombies = state.colony.entranceZombies.getOrElse(index) { 0 }
            val doorBarricades = state.colony.entranceBarricades.getOrElse(index) { 0 }
            val doorReadout = threatReadout(doorZombies, doorBarricades, 0, strings)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        if (selectedDoor == index) DowTokens.ParchmentWarm.copy(alpha = 0.45f) else Color.Transparent,
                    )
                    .clickable { selectedDoor = index }
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    strings.doorCode(index),
                    color = DowTokens.Ink,
                    style = DowType.instrument(strings.isPersian),
                    fontSize = 13.sp,
                )
                Spacer(Modifier.width(6.dp))
                TinyThreats(doorZombies, doorBarricades, 0, dot = 10.dp)
                Spacer(Modifier.weight(1f))
                Text(
                    doorReadout.label,
                    color = doorReadout.color,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                strings.occupants,
                color = DowTokens.Oxblood,
                style = DowType.label(strings.isPersian),
                fontSize = 9.sp,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                strings.ratio(occupants, 8),
                color = if (occupants > 8) DowTokens.Crimson else DowTokens.Ink,
                style = DowType.instrument(strings.isPersian),
                fontSize = 14.sp,
            )
            if (occupants > 8) {
                Spacer(Modifier.width(8.dp))
                Text(
                    strings.t("Over capacity", "بیش از ظرفیت"),
                    color = DowTokens.Crimson,
                    style = DowType.label(strings.isPersian),
                    fontSize = 9.sp,
                )
            }
        }

        SectionHeading(strings.inOurCare, strings)
        if (carePeople.isEmpty()) {
            Text(
                strings.t("No one is in our care.", "هیچ‌کس زیر پرستار ما نیست."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                carePeople.forEachIndexed { index, person ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(
                                if (selectedHelpless == index) DowTokens.ParchmentWarm.copy(alpha = 0.45f) else Color.Transparent,
                            )
                            .clickable { selectedHelpless = index }
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DowHelplessToken(
                            name = person.name,
                            portraitSeed = person.portraitSeed,
                            onClick = null,
                            modifier = Modifier.size(44.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                person.name,
                                color = DowTokens.Ink,
                                style = DowType.objectName(strings.isPersian),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                strings.t(
                                    "In our care · arrived round ${strings.number(person.arrivedRound)}",
                                    "زیر پرستار ما · رسیده در دور ${strings.number(person.arrivedRound)}",
                                ),
                                color = DowTokens.InkMuted,
                                style = DowType.bodySmall(strings.isPersian),
                                fontSize = 9.sp,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
            selectedHelpless?.let { index ->
                val person = carePeople.getOrNull(index)
                if (person != null) {
                    DowPaper(
                        modifier = Modifier.fillMaxWidth(),
                        stock = DowPaperStock.MANILA,
                        elevation = 3.dp,
                        handlingSeed = person.portraitSeed,
                    ) {
                        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                person.name,
                                color = DowTokens.Ink,
                                style = DowType.objectName(strings.isPersian),
                                fontSize = 14.sp,
                            )
                            val broughtBy = person.takenInByPlayerId?.let { id -> state.playerById(id)?.name }
                            if (broughtBy != null) {
                                Text(
                                    strings.t("Brought in by $broughtBy.", "$broughtBy آن‌ها را آورد."),
                                    color = DowTokens.Ink,
                                    style = DowType.bodySmall(strings.isPersian),
                                    fontSize = 11.sp,
                                )
                            }
                            Text(
                                strings.t(
                                    "One of the mouths we feed. They share the eight spaces in the colony.",
                                    "یکی از دهان‌هایی که غذا می‌دهیم. آن‌ها در هشت جای کلنی سهیم‌اند.",
                                ),
                                color = DowTokens.InkMuted,
                                style = DowType.bodySmall(strings.isPersian),
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }

        SectionHeading(strings.objective, strings)
        Row(verticalAlignment = Alignment.CenterVertically) {
            DowGlyphIcon(DowGlyph.PINNED_SHEET, Modifier.size(14.dp), color = DowTokens.Oxblood)
            Spacer(Modifier.width(5.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (strings.isPersian) objective.titleFa else objective.titleEn,
                    color = DowTokens.Ink,
                    style = DowType.objectName(strings.isPersian),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (strings.isPersian) goal.descriptionFa else goal.descriptionEn,
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                strings.ratio(evaluation.progress, goal.target),
                color = if (evaluation.complete) DowTokens.MossInk else DowTokens.Oxblood,
                style = DowType.instrument(strings.isPersian),
                fontSize = 14.sp,
            )
        }

        SectionHeading(strings.workshop, strings)
        if (state.colony.improvements.isEmpty()) {
            Text(
                strings.t("The workshop is a ghost bench.", "کارگاه، میزی خالی است."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                state.colony.improvements.forEach { improvement ->
                    val def = DowModules.improvementById(improvement.improvementId)
                    if (def != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            DowGlyphIcon(
                                if (improvement.completed) DowGlyph.WRENCH else DowGlyph.PLANKS,
                                Modifier.size(12.dp),
                                color = if (improvement.completed) DowTokens.MossInk else DowTokens.Rust,
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (strings.isPersian) def.nameFa else def.nameEn,
                                color = DowTokens.Ink,
                                style = DowType.bodySmall(strings.isPersian),
                                fontSize = 11.sp,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                if (improvement.completed) {
                                    strings.t("BUILT", "ساخته‌شده")
                                } else {
                                    strings.ratio(improvement.advancement, def.requiredAdvancement)
                                },
                                color = DowTokens.InkMuted,
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                            )
                        }
                    }
                }
            }
        }

        if (fallen.isNotEmpty() || state.totalHelplessLost > 0) {
            SectionHeading(strings.memorial, strings)
            fallen.take(8).forEach { (_, survivor) ->
                Text(
                    "${survivorDisplayName(survivor, strings)} · ${DowBoard.nameFor(survivor.locationId, strings.isPersian)}",
                    color = DowTokens.InkMuted,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.totalHelplessLost > 0) {
                Text(
                    strings.t(
                        "${strings.digit(state.totalHelplessLost)} in our care lost",
                        "${strings.digit(state.totalHelplessLost)} نفر زیر پرستار ما از دست رفت",
                    ),
                    color = DowTokens.Oxblood,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                )
            }
        }

        if (survivors.isNotEmpty()) {
            SectionHeading(strings.survivors, strings)
            survivors.forEach { (player, survivor) ->
                SurvivorStripRow(
                    survivor = survivor,
                    player = player,
                    strings = strings,
                    selected = selectedSurvivorId == survivor.instanceId,
                    onClick = { handlers.onSurvivorTap(survivor.instanceId) },
                )
            }
        }
    }
}

@Composable
private fun DoorInspector(
    index: Int,
    state: DowGameState,
    strings: DowStrings,
    onClose: () -> Unit,
) {
    val z = state.colony.entranceZombies.getOrElse(index) { 0 }
    val b = state.colony.entranceBarricades.getOrElse(index) { 0 }
    val readout = threatReadout(z, b, 0, strings)
    val next = nextColonyDoor(state)
    val attack = attackDoor(state)
    DowPaper(
        modifier = Modifier.fillMaxWidth(),
        stock = DowPaperStock.MANILA,
        elevation = 3.dp,
        handlingSeed = 41 + index * 17,
    ) {
        Row(
            modifier = Modifier.padding(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                strings.doorCode(index),
                color = DowTokens.Ink,
                style = DowType.instrument(strings.isPersian),
                fontSize = 20.sp,
            )
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TinyThreats(z, b, 0, dot = 14.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        readout.label,
                        color = readout.color,
                        style = DowType.label(strings.isPersian),
                        fontSize = 9.sp,
                    )
                }
                Text(
                    buildString {
                        append(strings.zombies)
                        append(" ")
                        append(strings.digit(z))
                        append(" · ")
                        append(strings.barricade)
                        append(" ")
                        append(strings.digit(b))
                    },
                    color = DowTokens.Ink,
                    style = DowType.bodySmall(strings.isPersian),
                    fontSize = 11.sp,
                )
                if (index == next) {
                    Text(
                        strings.t("The next arrival reaches this door.", "ورودی بعدی به این در می‌رسد."),
                        color = DowTokens.InkMuted,
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
                if (index == attack) {
                    Text(
                        strings.t("An attack here targets this door.", "حمله اینجا این در را هدف می‌گیرد."),
                        color = DowTokens.Oxblood,
                        style = DowType.bodySmall(strings.isPersian),
                        fontSize = 11.sp,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Text("✕", color = DowTokens.Ink, fontSize = 16.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun OutskirtsSheet(
    state: DowGameState,
    strings: DowStrings,
    handlers: BoardHandlers,
    onDismiss: () -> Unit,
) {
    val outposts = BoardPlaces.outpostIds.filter { it in state.locations }
    BoardSheet(
        title = strings.outskirts,
        subtitle = strings.t("The places beyond the six doors.", "جاهایی آن‌سوی شش در."),
        strings = strings,
        stock = DowPaperStock.INDEX,
        handlingSeed = 7,
        onDismiss = onDismiss,
    ) {
        if (outposts.isEmpty()) {
            Text(
                strings.t("No outposts are in play.", "هیچ حاشیه‌ای در بازی نیست."),
                color = DowTokens.InkMuted,
                style = DowType.bodySmall(strings.isPersian),
                fontSize = 11.sp,
            )
        }
        outposts.forEach { id ->
            val location = DowContent.locationById(id) ?: return@forEach
            val locationState = state.locations[id]
            val survivors = state.survivorsAt(id)
            val name = localizedLocationName(location, strings)
            val description = if (strings.isPersian) location.descriptionFa else location.descriptionEn
            val readout = threatReadout(
                locationState?.zombies ?: 0,
                locationState?.barricades ?: 0,
                locationState?.specialZombies ?: 0,
                strings,
            )
            DowPaper(
                modifier = Modifier.fillMaxWidth(),
                stock = DowPaperStock.INDEX,
                elevation = 3.dp,
                handlingSeed = id.hashCode(),
                onClick = {
                    onDismiss()
                    handlers.openLocation(id)
                },
            ) {
                Row(
                    modifier = Modifier.padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ModuleThumb(
                        location = location,
                        modifier = Modifier
                            .size(width = 54.dp, height = 68.dp)
                            .clip(RoundedCornerShape(2.dp)),
                    )
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            "$name · ${markerText(id, strings)}",
                            color = DowTokens.Ink,
                            style = DowType.objectName(strings.isPersian),
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            description,
                            color = DowTokens.InkMuted,
                            style = DowType.bodySmall(strings.isPersian),
                            fontSize = 11.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TinyThreats(
                                locationState?.zombies ?: 0,
                                locationState?.barricades ?: 0,
                                locationState?.specialZombies ?: 0,
                                dot = 10.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                readout.label,
                                color = readout.color,
                                style = DowType.label(strings.isPersian),
                                fontSize = 9.sp,
                            )
                            Spacer(Modifier.weight(1f))
                            DowGlyphIcon(DowGlyph.BUST, Modifier.size(10.dp), color = DowTokens.InkMuted)
                            Text(
                                strings.digit(survivors.size),
                                color = DowTokens.Ink,
                                style = DowType.instrument(strings.isPersian),
                                fontSize = 11.sp,
                            )
                            Spacer(Modifier.width(6.dp))
                            DowGlyphIcon(DowGlyph.BUNDLE, Modifier.size(10.dp), color = DowTokens.InkMuted)
                            Text(
                                strings.digit(locationState?.itemDeck?.size ?: 0),
                                color = DowTokens.InkMuted,
                                style = DowType.instrument(strings.isPersian),
                                fontSize = 11.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapSheet(
    state: DowGameState,
    strings: DowStrings,
    selectedLocationId: String?,
    focusHighlight: String?,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit,
) {
    val camera = remember { BoardCameraState() }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(DowTokens.Table.copy(alpha = 0.82f))
                    .pointerInput(Unit) { detectTapGestures(onTap = { onDismiss() }) },
            )
            BoxWithConstraints(
                Modifier.fillMaxSize().padding(10.dp),
                contentAlignment = Alignment.Center,
            ) {
                val panelWidth = if (maxWidth > 900.dp) 820.dp else maxWidth
                val legendHeight = if (maxHeight < 500.dp) 96.dp else 156.dp
                Column(
                    modifier = Modifier
                        .width(panelWidth)
                        .fillMaxHeight(0.94f)
                        .shadow(16.dp, RoundedCornerShape(5.dp))
                        .clip(RoundedCornerShape(5.dp))
                        .background(DowTokens.Table)
                        .border(1.dp, DowTokens.Brass.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                        .dowReveal(true)
                        .pointerInput(Unit) { detectTapGestures(onTap = {}) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .background(DowTokens.TableWood)
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            strings.map,
                            color = DowTokens.Bone,
                            style = DowType.objectName(strings.isPersian),
                            fontSize = 17.sp,
                            modifier = Modifier.weight(1f),
                        )
                        ScaleReadout(camera.zoom, strings)
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("✕", color = DowTokens.Bone, fontSize = 18.sp, fontWeight = FontWeight.Black)
                        }
                    }
                    MapViewport(
                        camera = camera,
                        strings = strings,
                        selectedLocationId = selectedLocationId,
                        focusHighlight = focusHighlight,
                        interactive = true,
                        onDistrictTap = { id -> if (id in state.locations) onPick(id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        showControls = true,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(legendHeight)
                            .background(DowTokens.TableWood)
                            .verticalScroll(rememberScrollState())
                            .padding(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val allIds = BoardPlaces.primaryIds + BoardPlaces.outpostIds.filter { it in state.locations }
                        allIds.chunked(2).forEach { row ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                row.forEach { id ->
                                    val location = DowContent.locationById(id) ?: return@forEach
                                    val locationState = state.locations[id]
                                    val name = localizedLocationName(location, strings)
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(2.dp))
                                            .clickable { onPick(id) }
                                            .padding(horizontal = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            markerText(id, strings),
                                            color = DowTokens.Hazard,
                                            style = DowType.instrument(strings.isPersian),
                                            fontSize = 11.sp,
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            name,
                                            color = DowTokens.Parchment,
                                            style = DowType.bodySmall(strings.isPersian),
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        TinyThreats(
                                            locationState?.zombies ?: 0,
                                            locationState?.barricades ?: 0,
                                            locationState?.specialZombies ?: 0,
                                            dot = 7.dp,
                                            light = true,
                                        )
                                    }
                                }
                                repeat(2 - row.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
