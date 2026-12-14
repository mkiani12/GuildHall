package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.JetBrainsMonoFontFamily
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.ui.DowStrings
import kotlin.random.Random

/**
 * The main colony board ("The Shelter") as an original vector board in the physical card's
 * composition: occupant rail on top, six numbered three-socket entrances around a blue floor
 * plan, a 0-10 morale rail on the east wall, and a dark instrument section below with the
 * waste heap, main objective, crisis shares and the crisis card slot, plus the round track.
 *
 * Engine truth beats the photo motifs: 8 occupant pegs (colony capacity 8, survivors and
 * people in care share it), 3 shared sockets per door, morale 0..10, round 1..maxRounds.
 * Interactive zones report bounds through [zoneBounds]; the board camera dispatches taps.
 */
@Composable
fun DowColonyBoardCard(
    state: DowGameState,
    strings: DowStrings,
    selectedSurvivorId: String?,
    modifier: Modifier = Modifier,
    zoneBounds: DowDossierZoneBounds? = null,
) {
    val p = DeadOfWinterPalette
    val colony = state.colony
    val mainEval = remember(state) { DowEngine.evaluateMainObjective(state) }
    val survivors = state.survivorsAt(DowBoard.COLONY_ID)
    val inCare = colony.helplessPeople.filter { it.status == "IN_CARE" }
    val crisis = state.currentCrisis()
    val requiredFood = (state.occupiedSurvivorSpaces(DowBoard.COLONY_ID) + 1) / 2

    Surface(
        modifier = modifier
            .aspectRatio(5f / 7f)
            .shadow(8.dp, RoundedCornerShape(12.dp))
            .testTag("dow_colony_board_card"),
        shape = RoundedCornerShape(12.dp),
        color = p.SnowdriftPaper,
        border = BorderStroke(1.4.dp, p.SnowdriftPaperEdge),
    ) {
        Column(modifier = Modifier.fillMaxSize().padding(9.dp)) {
            // --- Shelter nameplate ---------------------------------------------------------
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = strings.t("THE SHELTER", "پناهگاه"),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Black,
                    color = p.WeatheredInk,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = strings.t("COLONY BOARD", "تخته کلنی"),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.8.sp,
                    color = p.WeatheredInkMuted,
                )
            }
            Spacer(Modifier.height(5.dp))

            // --- Occupant rail: 16 slots in two rows of 8, plus the food stockpile ----------
            Row(
                modifier = Modifier.fillMaxWidth().height(124.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Surface(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    shape = RoundedCornerShape(7.dp),
                    color = p.SnowdriftPaperEdge.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, p.SnowdriftPaperEdge),
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Canvas(modifier = Modifier.size(11.dp)) {
                                with(com.example.games.deadofwinter.ui.components.DowBoardGlyphs) {
                                    bed(center, size.minDimension * 0.4f, p.WeatheredInkMuted)
                                }
                            }
                            Text(
                                text = strings.t("SHELTER OCCUPANTS", "ساکنان پناهگاه"),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.WeatheredInkMuted,
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = strings.ratio(survivors.size + inCare.size, 16),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = p.WeatheredInk,
                            )
                        }
                        // Two printed rows of eight bunks: survivors first, then people in care.
                        Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            for (row in 0 until 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    for (col in 0 until 8) {
                                        val peg = row * 8 + col
                                        val surv = survivors.getOrNull(peg)
                                        val care = if (surv == null) inCare.getOrNull(peg - survivors.size) else null
                                        Column(
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            when {
                                                surv != null -> {
                                                    val (owner, s) = surv
                                                    val sDef = state.survivorCard(s.cardId)
                                                    val sName = sDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: s.cardId
                                                    Box(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .onGloballyPositioned { zoneBounds?.report("occupant:${s.instanceId}", it) }
                                                            .testTag("dow_colony_board_peg_${s.instanceId}"),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        DowSurvivorPortraitDisc(
                                                            cardId = s.cardId,
                                                            displayName = sName,
                                                            playerColorIndex = owner.colorIndex,
                                                            size = 26.dp,
                                                            selected = s.instanceId == selectedSurvivorId,
                                                        )
                                                    }
                                                    Text(
                                                        text = sName.substringBefore(" "),
                                                        fontSize = 11.sp,
                                                        lineHeight = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = p.WeatheredInk,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                care != null -> {
                                                    val cName = if (strings.isPersian) care.nameFa else care.nameEn
                                                    Canvas(
                                                        modifier = Modifier
                                                            .size(28.dp)
                                                            .onGloballyPositioned { zoneBounds?.report("care:${care.instanceId}", it) }
                                                            .semantics { contentDescription = cName },
                                                    ) {
                                                        drawCareFigure(center, size.minDimension * 0.4f, p)
                                                    }
                                                    Text(
                                                        text = cName.substringBefore(" "),
                                                        fontSize = 11.sp,
                                                        lineHeight = 11.sp,
                                                        color = p.WeatheredInkMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                                else -> {
                                                    Canvas(modifier = Modifier.size(28.dp)) {
                                                        drawDashedSocket(center, size.minDimension * 0.38f, p.WeatheredInkMuted.copy(alpha = 0.45f))
                                                    }
                                                    Spacer(Modifier.height(12.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                // Food stockpile panel
                Surface(
                    modifier = Modifier
                        .width(64.dp)
                        .fillMaxHeight()
                        .onGloballyPositioned { zoneBounds?.report("pantry", it) }
                        .testTag("dow_colony_board_pantry"),
                    shape = RoundedCornerShape(7.dp),
                    color = p.SnowdriftPaperEdge.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, p.SnowdriftPaperEdge),
                ) {
                    Column(
                        modifier = Modifier.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Canvas(modifier = Modifier.size(24.dp)) { drawTinGlyph(center, size.minDimension * 0.4f, p.SymbolFood) }
                        Text(
                            text = strings.digit(colony.food),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = p.WeatheredInk,
                        )
                        Text(
                            text = "${strings.needs} ${strings.digit(requiredFood)}",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (colony.food < requiredFood) p.StarvationRust else p.MoraleSafeJade,
                        )
                        Text(
                            text = strings.food.uppercase(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.WeatheredInkMuted,
                        )
                    }
                }
            }
            Spacer(Modifier.height(5.dp))

            // --- Floor plan with six entrances + morale rail --------------------------------
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(7.dp))
                    .border(1.dp, p.WeatheredInkMuted, RoundedCornerShape(7.dp)),
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) { drawColonyFloorPlan() }
                // West doors 01 / 02, evenly split down the wall
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).fillMaxHeight().padding(start = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DowColonyDoorPlate(state, 0, strings, zoneBounds)
                    DowColonyDoorPlate(state, 1, strings, zoneBounds)
                }
                // East doors 06 / 05 (clear of the morale rail)
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(end = 48.dp, top = 10.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    DowColonyDoorPlate(state, 5, strings, zoneBounds)
                    DowColonyDoorPlate(state, 4, strings, zoneBounds)
                }
                // South doors 03 / 04
                Row(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    DowColonyDoorPlate(state, 2, strings, zoneBounds)
                    DowColonyDoorPlate(state, 3, strings, zoneBounds)
                }
                // Morale rail, east wall: 10 -> 0 brass holes, red peg
                Column(
                    modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp).fillMaxHeight().padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Canvas(modifier = Modifier.size(11.dp)) {
                            with(DowBoardGlyphs) { heart(center, size.minDimension * 0.4f, p.MoraleHeart) }
                        }
                        Text(
                            text = strings.morale,
                            fontSize = 9.sp,
                            lineHeight = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = p.SnowdriftPaper,
                        )
                    }
                    for (value in 10 downTo 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.digit(value),
                                fontSize = 9.sp,
                                lineHeight = 10.sp,
                                fontFamily = JetBrainsMonoFontFamily,
                                color = p.SnowdriftPaper.copy(alpha = 0.85f),
                            )
                            Canvas(modifier = Modifier.size(9.dp)) {
                                drawCircle(BurnishedGold.copy(alpha = 0.8f), radius = size.minDimension * 0.45f)
                                drawCircle(p.ColonyInkPanel, radius = size.minDimension * 0.28f)
                                if (value == colony.morale) {
                                    drawCircle(p.MoraleHeart, radius = size.minDimension * 0.42f)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(5.dp))

            // --- Dark instrument section ------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth().height(106.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Shelter night vignette + nameplate
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .border(2.dp, Color.White, RoundedCornerShape(7.dp)),
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) { drawShelterVignette() }
                    Surface(
                        modifier = Modifier.align(Alignment.BottomStart).padding(4.dp),
                        shape = RoundedCornerShape(4.dp),
                        color = p.SnowdriftPaper,
                    ) {
                        Text(
                            text = strings.t("SHELTER", "پناهگاه"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = p.WeatheredInk,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        // Waste heap
                        DowColonyInstrumentPanel(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            zoneKey = "waste",
                            testTag = "dow_colony_board_waste",
                            zoneBounds = zoneBounds,
                            glyph = { drawTrashGlyph(it, p.WasteMoss) },
                            title = strings.wasteHeap,
                            value = strings.digit(colony.waste.size),
                            tag = if (colony.waste.size >= 10) "−1 ${strings.morale}" else null,
                            tagColor = p.BiohazardCrimson,
                            strings = strings,
                        )
                        // Main objective
                        DowColonyInstrumentPanel(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            zoneKey = "objective",
                            testTag = "dow_colony_board_objective",
                            zoneBounds = zoneBounds,
                            glyph = { drawBullseyeGlyph(it, p.SnowdriftPaper) },
                            title = if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn,
                            value = strings.ratio(mainEval.progress, mainEval.target),
                            tag = if (mainEval.complete) strings.t("DONE", "انجام شد") else null,
                            tagColor = p.MoraleSafeJade,
                            strings = strings,
                        )
                    }
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        // Crisis shares (contributions)
                        DowColonyInstrumentPanel(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            zoneKey = "crisis",
                            testTag = "dow_colony_board_shares",
                            zoneBounds = zoneBounds,
                            glyph = { drawCardStackGlyph(it, p.SnowdriftPaperEdge) },
                            title = strings.t("CRISIS SHARES", "سهام بحران"),
                            value = strings.digit(state.crisisContributions.size),
                            tag = null,
                            tagColor = p.SnowdriftPaper,
                            strings = strings,
                        )
                        // Crisis card slot
                        DowColonyInstrumentPanel(
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            zoneKey = "crisis",
                            testTag = "dow_colony_board_crisis_slot",
                            zoneBounds = zoneBounds,
                            glyph = { drawHandprintGlyph(it, p.SnowdriftPaper.copy(alpha = 0.85f)) },
                            title = crisis?.let { if (strings.isPersian) it.titleFa else it.titleEn } ?: strings.crisis,
                            value = strings.digit(state.crisisContributions.size),
                            tag = strings.crisis,
                            tagColor = p.BiohazardCrimson,
                            strings = strings,
                        )
                    }
                }
            }
            Spacer(Modifier.height(5.dp))

            // --- Round track -------------------------------------------------------------------
            Row(
                modifier = Modifier.fillMaxWidth().height(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Canvas(modifier = Modifier.size(11.dp)) {
                    with(DowBoardGlyphs) { hourglass(center, size.minDimension * 0.4f, p.WeatheredInkMuted) }
                }
                Text(
                    text = strings.round,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = p.WeatheredInkMuted,
                )
                for (r in 1..state.maxRounds) {
                    Canvas(modifier = Modifier.weight(1f).height(12.dp)) {
                        val c = center
                        val rad = size.minDimension * 0.42f
                        drawCircle(
                            color = if (r == state.round) p.BiohazardCrimson else p.WeatheredInkMuted.copy(alpha = 0.4f),
                            radius = rad,
                            center = c,
                            style = if (r == state.round) androidx.compose.ui.graphics.drawscope.Fill else Stroke(width = 1.4f),
                        )
                    }
                }
                Text(
                    text = strings.ratio(state.round, state.maxRounds),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = p.WeatheredInk,
                )
            }
        }
    }
}

/** One numbered entrance plate: three shared sockets, inward arrow, threat stamp, next-arrival pin. */
@Composable
private fun DowColonyDoorPlate(
    state: DowGameState,
    entranceIndex: Int,
    strings: DowStrings,
    zoneBounds: DowDossierZoneBounds?,
) {
    val p = DeadOfWinterPalette
    val zombies = state.colony.entranceZombies.getOrElse(entranceIndex) { 0 }
    val barricades = state.colony.entranceBarricades.getOrElse(entranceIndex) { 0 }
    val full = zombies >= 3 && barricades == 0
    val stamp = when {
        full -> strings.full to p.BiohazardCrimson
        barricades > 0 -> strings.sealed to p.BarricadeTimber
        zombies > 0 -> strings.stirring to p.NoiseAmber
        else -> strings.quiet to p.MoraleSafeJade
    }
    Surface(
        modifier = Modifier
            .size(width = 84.dp, height = 66.dp)
            .onGloballyPositioned { zoneBounds?.report("door:$entranceIndex", it) }
            .testTag("dow_colony_board_door_$entranceIndex")
            .semantics { contentDescription = strings.doorLabel(entranceIndex) },
        shape = RoundedCornerShape(6.dp),
        color = p.SnowdriftPaper,
        border = BorderStroke(if (full) 2.dp else 1.2.dp, if (full) p.BiohazardCrimson else p.SnowdriftPaperEdge),
    ) {
        Column(modifier = Modifier.padding(5.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                for (slot in 0 until 3) {
                    Canvas(modifier = Modifier.size(20.dp)) {
                        val c = center
                        val r = size.minDimension * 0.42f
                        when {
                            slot < zombies -> {
                                drawCircle(p.BiohazardCrimson, radius = r, center = c)
                                drawBiohazardGlyph(c, r * 0.7f, p.SnowdriftPaper)
                            }
                            slot < zombies + barricades -> {
                                drawCircle(p.BarricadeTimberDark, radius = r, center = c)
                                drawRect(p.BarricadeTimber, topLeft = Offset(c.x - r * 0.8f, c.y - r * 0.25f), size = Size(r * 1.6f, r * 0.5f))
                            }
                            else -> {
                                drawDashedSocket(c, r, p.WeatheredInkMuted.copy(alpha = 0.6f))
                                drawBiohazardGlyph(c, r * 0.55f, p.WeatheredInkMuted.copy(alpha = 0.35f))
                            }
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (state.colonyZombieEntranceCursor == entranceIndex) {
                    Canvas(modifier = Modifier.size(8.dp)) { drawCircle(p.GlacierIce, radius = size.minDimension * 0.45f) }
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = strings.doorCode(entranceIndex),
                    fontSize = 12.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = JetBrainsMonoFontFamily,
                    color = p.WeatheredInk,
                )
                Canvas(modifier = Modifier.size(10.dp)) {
                    val c = center
                    val arrow = Path().apply {
                        moveTo(c.x - 3f, c.y - 3f)
                        lineTo(c.x + 3f, c.y)
                        lineTo(c.x - 3f, c.y + 3f)
                    }
                    drawPath(arrow, p.WeatheredInkMuted)
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = stamp.first,
                    fontSize = 10.sp,
                    lineHeight = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = stamp.second,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

/** Dark instrument panel: glyph, title, big value, optional stamp tag. */
@Composable
private fun DowColonyInstrumentPanel(
    modifier: Modifier,
    zoneKey: String,
    testTag: String,
    zoneBounds: DowDossierZoneBounds?,
    glyph: (DrawScope) -> Unit,
    title: String,
    value: String,
    tag: String?,
    tagColor: Color,
    strings: DowStrings,
) {
    val p = DeadOfWinterPalette
    Surface(
        modifier = modifier
            .onGloballyPositioned { zoneBounds?.report(zoneKey, it) }
            .testTag(testTag),
        shape = RoundedCornerShape(7.dp),
        color = p.ColonyInkPanel,
        border = BorderStroke(1.dp, p.SnowdriftPaper.copy(alpha = 0.35f)),
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            Canvas(modifier = Modifier.align(Alignment.TopEnd).size(15.dp)) { glyph(this) }
            Column(modifier = Modifier.fillMaxSize()) {
                Text(
                    text = title,
                    fontSize = 11.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.SnowdriftPaper,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = value,
                        fontSize = 14.sp,
                        lineHeight = 16.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = BurnishedGoldBright,
                    )
                    if (tag != null) {
                        Text(
                            text = tag,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = tagColor,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Colony board architecture and glyphs (original vector art).
// ---------------------------------------------------------------------------------------------

private fun DrawScope.drawColonyFloorPlan() {
    val p = DeadOfWinterPalette
    drawRect(
        brush = Brush.verticalGradient(listOf(p.ColonyFloorLight, p.ColonyFloor)),
        size = size,
    )
    val rng = Random(1954L)
    // Fold creases and paper wear showing through the printed plan
    drawLine(Color.White.copy(alpha = 0.07f), Offset(size.width * 0.5f, 0f), Offset(size.width * 0.5f, size.height), strokeWidth = 2f)
    drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, size.height * 0.5f), Offset(size.width, size.height * 0.5f), strokeWidth = 2f)
    repeat(24) {
        drawCircle(
            color = p.ColonyInkPanel.copy(alpha = 0.12f),
            radius = 0.8f + rng.nextFloat() * 2f,
            center = Offset(rng.nextFloat() * size.width, rng.nextFloat() * size.height),
        )
    }
    val wall = p.ColonyWall.copy(alpha = 0.85f)
    drawRect(wall, topLeft = Offset(6f, 6f), size = Size(size.width - 12f, size.height - 12f), style = Stroke(width = 3.5f))

    // Six furnished rooms around the hall — every room carries its furniture icon.
    fun room(left: Float, top: Float, right: Float, bottom: Float) {
        drawRoundRect(
            color = wall.copy(alpha = 0.55f),
            topLeft = Offset(size.width * left, size.height * top),
            size = Size(size.width * (right - left), size.height * (bottom - top)),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f, 4f),
            style = Stroke(width = 2.2f),
        )
    }
    with(DowBoardGlyphsForDraw) {
        // Bunks (north-west)
        room(0.15f, 0.06f, 0.40f, 0.24f)
        for (i in 0..2) {
            bed(
                Offset(size.width * (0.19f + i * 0.07f), size.height * 0.15f),
                size.minDimension * 0.028f,
                p.ColonyWall,
            )
        }
        // Workshop (north-east)
        room(0.60f, 0.06f, 0.85f, 0.24f)
        toolbox(Offset(size.width * 0.725f, size.height * 0.15f), size.minDimension * 0.035f, p.ColonyWall)
        // Kitchen (west)
        room(0.15f, 0.31f, 0.40f, 0.50f)
        flame(Offset(size.width * 0.20f, size.height * 0.405f), size.minDimension * 0.032f, p.SymbolFuel)
        tin(Offset(size.width * 0.30f, size.height * 0.405f), size.minDimension * 0.028f, p.SymbolFood)
        // Infirmary (east)
        room(0.60f, 0.31f, 0.85f, 0.50f)
        cross(Offset(size.width * 0.725f, size.height * 0.405f), size.minDimension * 0.032f, p.BiohazardCrimson.copy(alpha = 0.8f))
        // Store room (south-west)
        room(0.15f, 0.57f, 0.40f, 0.80f)
        tin(Offset(size.width * 0.21f, size.height * 0.68f), size.minDimension * 0.028f, p.SymbolFood)
        tin(Offset(size.width * 0.28f, size.height * 0.68f), size.minDimension * 0.028f, p.SymbolFood)
        // Radio room (south-east)
        room(0.60f, 0.57f, 0.85f, 0.80f)
        radio(Offset(size.width * 0.725f, size.height * 0.68f), size.minDimension * 0.035f, p.ColonyWall)
    }
    // Memorial wall: chalk ticks for the fallen (inner south-west corner)
    val memorialX = size.width * 0.17f
    val memorialY = size.height * 0.845f
    repeat(7) {
        drawLine(
            color = Color.White.copy(alpha = 0.6f),
            start = Offset(memorialX + it * 7f, memorialY),
            end = Offset(memorialX + 2.5f + it * 7f, memorialY + size.height * 0.028f),
            strokeWidth = 1.4f,
        )
    }
    // Long table and stools in the central hall
    val tableCx = size.width * 0.5f
    val tableCy = size.height * 0.47f
    drawRoundRect(
        color = p.BarricadeTimberDark.copy(alpha = 0.8f),
        topLeft = Offset(tableCx - size.width * 0.10f, tableCy - size.height * 0.03f),
        size = Size(size.width * 0.20f, size.height * 0.06f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
    )
    repeat(3) { i ->
        drawCircle(
            color = p.BarricadeTimber.copy(alpha = 0.75f),
            radius = 3.4f,
            center = Offset(tableCx - size.width * 0.07f + i * size.width * 0.07f, tableCy + size.height * 0.045f),
        )
    }
    // Stove + lamp: warm heart of the colony, contained glow
    val stove = Offset(size.width * 0.5f, size.height * 0.72f)
    drawCircle(p.StorefrontGlow.copy(alpha = 0.18f), radius = size.minDimension * 0.09f, center = stove)
    drawCircle(p.StorefrontGlow.copy(alpha = 0.09f), radius = size.minDimension * 0.16f, center = stove)
    drawRect(p.ColonyInkPanel, topLeft = Offset(stove.x - size.width * 0.022f, stove.y - size.height * 0.015f), size = Size(size.width * 0.044f, size.height * 0.032f))
    drawRect(p.ColonyInkPanel.copy(alpha = 0.8f), topLeft = Offset(stove.x - 2f, stove.y - size.height * 0.026f), size = Size(4f, size.height * 0.012f))
    drawCircle(p.StorefrontGlow, radius = 3.4f, center = Offset(stove.x, stove.y))
    // Snow drifts banked at the six door positions
    val drift = Color.White.copy(alpha = 0.5f)
    listOf(
        Offset(10f, size.height * 0.33f), Offset(10f, size.height * 0.66f),
        Offset(size.width * 0.38f, size.height - 10f), Offset(size.width * 0.62f, size.height - 10f),
        Offset(size.width - 10f, size.height * 0.33f), Offset(size.width - 10f, size.height * 0.66f),
    ).forEach { c -> drawOval(drift, topLeft = Offset(c.x - 14f, c.y - 6f), size = Size(28f, 12f)) }
}

/** Local accessor so the floor plan can call the shared glyphs without nested `with` noise. */
private val DowBoardGlyphsForDraw: DowBoardGlyphs get() = DowBoardGlyphs

private fun DrawScope.drawTinGlyph(center: Offset, r: Float, color: Color) {
    drawRect(color, topLeft = Offset(center.x - r * 0.7f, center.y - r * 0.95f), size = Size(r * 1.4f, r * 1.9f))
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(center.x - r * 0.7f, center.y - r * 1.15f),
        size = Size(r * 1.4f, r * 0.45f),
    )
    drawLine(Color.White.copy(alpha = 0.6f), Offset(center.x - r * 0.7f, center.y - r * 0.3f), Offset(center.x + r * 0.7f, center.y - r * 0.3f), strokeWidth = 1.6f)
}

private fun drawTrashGlyph(scope: DrawScope, color: Color) {
    val c = scope.center
    val r = scope.size.minDimension * 0.36f
    scope.drawRect(color, topLeft = Offset(c.x - r * 0.7f, c.y - r * 0.5f), size = Size(r * 1.4f, r * 1.4f))
    scope.drawRect(color, topLeft = Offset(c.x - r * 0.9f, c.y - r * 0.8f), size = Size(r * 1.8f, r * 0.3f))
    scope.drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x - r * 0.3f, c.y - r * 0.3f), Offset(c.x - r * 0.3f, c.y + r * 0.7f), strokeWidth = 1.4f)
    scope.drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x + r * 0.3f, c.y - r * 0.3f), Offset(c.x + r * 0.3f, c.y + r * 0.7f), strokeWidth = 1.4f)
}

private fun drawBullseyeGlyph(scope: DrawScope, color: Color) {
    val c = scope.center
    val r = scope.size.minDimension * 0.4f
    scope.drawCircle(color, radius = r, center = c, style = Stroke(width = r * 0.22f))
    scope.drawCircle(color, radius = r * 0.6f, center = c, style = Stroke(width = r * 0.22f))
    scope.drawCircle(color, radius = r * 0.2f, center = c)
}

private fun drawCardStackGlyph(scope: DrawScope, color: Color) {
    val c = scope.center
    val r = scope.size.minDimension * 0.34f
    for (i in 2 downTo 0) {
        val off = i * 2.4f
        scope.drawRoundRect(
            color = if (i == 0) color else color.copy(alpha = 0.6f),
            topLeft = Offset(c.x - r + off, c.y - r * 1.2f + off),
            size = Size(r * 1.7f, r * 2.2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(3f, 3f),
        )
    }
}

private fun drawHandprintGlyph(scope: DrawScope, color: Color) {
    val c = scope.center
    val r = scope.size.minDimension * 0.3f
    scope.drawOval(color, topLeft = Offset(c.x - r * 0.7f, c.y - r * 0.2f), size = Size(r * 1.4f, r * 1.3f))
    listOf(-0.6f, -0.3f, 0f, 0.3f, 0.6f).forEachIndexed { i, dx ->
        val len = if (i == 0 || i == 4) r * 0.7f else r * 1.0f
        scope.drawOval(
            color = color,
            topLeft = Offset(c.x + dx * r - r * 0.14f, c.y - r * 0.2f - len),
            size = Size(r * 0.28f, len),
        )
    }
}

private fun DrawScope.drawCareFigure(center: Offset, r: Float, p: DeadOfWinterPalette) {
    // Bowed figure under a blanket — the people in our care
    drawCircle(p.FrostbiteCyan.copy(alpha = 0.7f), radius = r * 0.35f, center = Offset(center.x, center.y - r * 0.45f))
    val blanket = Path().apply {
        moveTo(center.x - r * 0.8f, center.y + r * 0.8f)
        quadraticBezierTo(center.x, center.y - r * 0.5f, center.x + r * 0.8f, center.y + r * 0.8f)
        close()
    }
    drawPath(blanket, p.GlacierIceDeep)
    drawLine(Color.White.copy(alpha = 0.5f), Offset(center.x - r * 0.4f, center.y + r * 0.3f), Offset(center.x + r * 0.4f, center.y + r * 0.3f), strokeWidth = 1.4f)
}

private fun DrawScope.drawShelterVignette() {
    val p = DeadOfWinterPalette
    val w = size.width
    val h = size.height
    drawRect(brush = Brush.verticalGradient(listOf(p.FrostTableNight, p.GlacierIceDeep)), size = size)
    // Pines
    val rng = Random(7L)
    repeat(7) {
        val x = rng.nextFloat() * w
        val ph = h * (0.18f + rng.nextFloat() * 0.14f)
        val base = h * 0.82f
        val pine = Path().apply {
            moveTo(x, base - ph)
            lineTo(x - ph * 0.3f, base)
            lineTo(x + ph * 0.3f, base)
            close()
        }
        drawPath(pine, p.FrostTableNight.copy(alpha = 0.9f))
    }
    // Watchtower with a lit lamp
    val tx = w * 0.5f
    drawRect(p.WeatheredInk, topLeft = Offset(tx - w * 0.08f, h * 0.3f), size = Size(w * 0.16f, h * 0.52f))
    drawRect(p.WeatheredInk, topLeft = Offset(tx - w * 0.14f, h * 0.24f), size = Size(w * 0.28f, h * 0.1f))
    drawCircle(p.StorefrontGlow.copy(alpha = 0.3f), radius = w * 0.2f, center = Offset(tx, h * 0.29f))
    drawRect(p.StorefrontGlow, topLeft = Offset(tx - w * 0.05f, h * 0.26f), size = Size(w * 0.1f, h * 0.06f))
    // Snow ground + falling snow
    drawRect(p.StreetSnow, topLeft = Offset(0f, h * 0.82f), size = Size(w, h * 0.18f))
    repeat(26) {
        drawCircle(Color.White.copy(alpha = 0.4f + rng.nextFloat() * 0.5f), radius = 0.7f + rng.nextFloat() * 1.3f, center = Offset(rng.nextFloat() * w, rng.nextFloat() * h))
    }
}