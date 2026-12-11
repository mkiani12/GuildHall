package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationDef
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.ui.DowStrings


/**
 * Interactive physical Dead of Winter tabletop surface:
 * 1) Central fortified **Colony Board** (Morale 10->0 track, Round track, Food/Starvation bowl,
 *    Waste heap, Care corner, Active Crisis slot, and all 6 numbered entrances 01..06).
 * 2) **6 Outer Location Cards** (Police Station, Grocery Store, Hospital, School, Library, Gas Station,
 *    plus active expansion sites) rendered with painterly board-game illustrations, survivor standees,
 *    zombie/barricade entrance sockets, noise badges, and remaining item deck counts.
 */
@Composable
fun DowTabletopBoardAtlas(
    state: DowGameState,
    selectedSurvivorId: String?,
    selectedLocationId: String?,
    strings: DowStrings,
    onSelectLocation: (String) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onOpenCrisis: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeOuterLocations = remember(state.settings) {
        DowBoard.locationsFor(state.settings)
    }
    // Tapping any standee opens the read-only rival dossier; the parent selection callback is
    // still invoked so the existing action-targeting behaviour is preserved.
    var detailSurvivorId by remember { mutableStateOf<String?>(null) }
    val onTapSurvivor: (String) -> Unit = { survivorId ->
        onSelectSurvivor(survivorId)
        detailSurvivorId = survivorId
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(DeadOfWinterPalette.FrostTableNight)
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("dow_tabletop_board"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        // Clear the floating command deck so the final location card is never covered.
        contentPadding = PaddingValues(bottom = 96.dp),
    ) {
        // 1. CENTRAL COLONY BOARD
        item(key = "colony_board") {
            DowColonyBoardPanel(
                state = state,
                selectedSurvivorId = selectedSurvivorId,
                isFocused = selectedLocationId == DowBoard.COLONY_ID,
                strings = strings,
                onTapColony = { onSelectLocation(DowBoard.COLONY_ID) },
                onSelectSurvivor = onTapSurvivor,
                onOpenCrisis = onOpenCrisis,
            )
        }

        // Section divider label for Outer Locations
        item(key = "outer_locations_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = strings.t("OUTER LOCATIONS — TAP ANY SITE TO INSPECT OR MOVE", "مکان‌های بیرونی — برای بررسی یا حرکت لمس کنید"),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.7.sp,
                    ),
                    color = DeadOfWinterPalette.GlacierIce,
                )
                Text(
                    text = strings.digit(activeOuterLocations.size),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = BurnishedGoldBright,
                )
            }
        }

        // 2. OUTER LOCATION CARDS IN CLEAN 2-COLUMN TABLETOP GRID
        val rows = activeOuterLocations.chunked(2)
        items(rows.size, key = { idx -> "loc_row_$idx" }) { rowIndex ->
            val pair = rows[rowIndex]
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                pair.forEach { locDef ->
                    val locState = state.locations[locDef.id] ?: DowLocationState(locDef.id)
                    DowOuterLocationCard(
                        def = locDef,
                        locState = locState,
                        state = state,
                        selectedSurvivorId = selectedSurvivorId,
                        isFocused = selectedLocationId == locDef.id,
                        strings = strings,
                        onTapLocation = { onSelectLocation(locDef.id) },
                        onSelectSurvivor = onTapSurvivor,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item { Spacer(Modifier.height(6.dp)) }
    }

    // Read-only rival dossier, hosted outside the board layout so opening it never moves a card.
    DowSurvivorDetailSheet(
        state = state,
        survivorId = detailSurvivorId,
        strings = strings,
        onDismiss = { detailSurvivorId = null },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DowColonyBoardPanel(
    state: DowGameState,
    selectedSurvivorId: String?,
    isFocused: Boolean,
    strings: DowStrings,
    onTapColony: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onOpenCrisis: () -> Unit,
) {
    val colony = state.colony
    val colonySurvivors = state.survivorsAt(DowBoard.COLONY_ID)
    val crisis = state.currentCrisis()
    val contributedCount = state.crisisContributions.sumOf { it.itemIds.size }
    val requiredCount = state.livingPlayers().count { !it.isExiled }.coerceAtLeast(1)
    val totalColonyZombies = colony.entranceZombies.sum()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onTapColony)
            .testTag("dow_colony_board_card"),
        shape = RoundedCornerShape(18.dp),
        color = DeadOfWinterPalette.FrostTableSlate,
        border = BorderStroke(
            width = if (isFocused) 2.4.dp else 1.5.dp,
            color = if (isFocused) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.6f),
        ),
    ) {
        Column {
            // Illustrated Colony Overhead Header with Physical Morale & Round Tracks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            ) {
                Image(
                    painter = painterResource(R.drawable.img_dow_colony_board),
                    contentDescription = strings.colony,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.80f),
                                    Color.Transparent,
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )

                // Top Morale Track (10 -> 0) & Round Counter
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.Shield, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                            Text(
                                text = strings.colony.uppercase(),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 16.sp,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                                maxLines = 2,
                                overflow = TextOverflow.Clip,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                        ) {
                            Text(
                                text = strings.roundsLeft(state.round, state.maxRounds),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BurnishedGoldBright,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // Physical Morale 0..10 Pip Track
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = strings.morale,
                            tint = if (colony.morale <= 2) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.MoraleHeart,
                            modifier = Modifier.size(14.dp),
                        )
                        for (pip in 10 downTo 0) {
                            val active = pip == colony.morale
                            val filled = pip <= colony.morale
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (active) 20.dp else 16.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(
                                        when {
                                            active -> BurnishedGoldBright
                                            pip == 0 -> DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.7f)
                                            filled -> DeadOfWinterPalette.MoraleHeart.copy(alpha = 0.55f)
                                            else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f)
                                        },
                                    )
                                    .border(
                                        width = if (active) 1.4.dp else 0.6.dp,
                                        color = if (active) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.FrostTableBorder,
                                        shape = RoundedCornerShape(4.dp),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.digit(pip),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = if (active) FontWeight.Black else FontWeight.SemiBold,
                                    ),
                                    color = if (active) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                        }
                    }
                }

                // Bottom Colony Supply Strips (Food, Starvation, Waste, Helpless, Active Crisis Slot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ColonyMiniCounter(
                        icon = Icons.Default.Restaurant,
                        text = "${strings.digit(colony.food)}${if (colony.starvation > 0) " (-${strings.digit(colony.starvation)})" else ""}",
                        tint = if (colony.starvation > 0) DeadOfWinterPalette.StarvationRust else DeadOfWinterPalette.SymbolFood,
                    )
                    ColonyMiniCounter(
                        icon = Icons.Default.DeleteOutline,
                        text = "${strings.digit(colony.waste.size)}/10",
                        tint = if (colony.waste.size >= 8) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss,
                    )
                    ColonyMiniCounter(
                        icon = Icons.Default.Groups,
                        text = strings.digit(colony.inCareCount()),
                        tint = DeadOfWinterPalette.GlacierIce,
                    )
                    Spacer(Modifier.weight(1f))
                    // Tappable Active Crisis Slot right on the Colony Board
                    if (crisis != null) {
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenCrisis)
                                .testTag("dow_colony_crisis_slot"),
                            shape = RoundedCornerShape(8.dp),
                            color = DeadOfWinterPalette.CrisisHeaderCrimson,
                            border = BorderStroke(1.dp, BurnishedGoldBright),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = strings.crisis, tint = BurnishedGoldBright, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${strings.crisis} ${strings.ratio(contributedCount, requiredCount)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // 6 NUMBERED COLONY ENTRANCES (01..06) WITH ZOMBIE & BARRICADE SOCKETS
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.t("6 COLONY ENTRANCES (OVERFLOW KILLS LOWEST INFLUENCE)", "۶ ورودی کلنی (سرریز کم‌نفوذترین را می‌کشد)"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                    Text(
                        text = "${strings.zombies}: ${strings.digit(totalColonyZombies)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (totalColonyZombies >= 10) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.SnowdriftPaper,
                    )
                }

                // 2 rows of 3 entrances (Doors 01-03 and Doors 04-06)
                for (rowIdx in 0..1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        for (colIdx in 0..2) {
                            val entranceIdx = rowIdx * 3 + colIdx
                            val z = colony.entranceZombies.getOrElse(entranceIdx) { 0 }
                            val b = colony.entranceBarricades.getOrElse(entranceIdx) { 0 }
                            val isFull = z + b >= 3
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp),
                                color = if (z >= 3) DeadOfWinterPalette.BiohazardDark.copy(alpha = 0.75f)
                                else DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.65f),
                                border = BorderStroke(
                                    1.dp,
                                    if (z >= 3) DeadOfWinterPalette.BiohazardCrimson
                                    else if (isFull) DeadOfWinterPalette.BarricadeTimber
                                    else DeadOfWinterPalette.FrostTableBorder,
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = strings.doorCode(entranceIdx),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = BurnishedGoldBright,
                                    )
                                    DowEntranceSocketRow(zombies = z, barricades = b, capacity = 3)
                                }
                            }
                        }
                    }
                }

                // Survivors currently sheltering inside the Colony
                if (colonySurvivors.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        colonySurvivors.forEach { (owner, surv) ->
                            val def = state.survivorCard(surv.cardId)
                            val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                            DowSurvivorStandeeChip(
                                name = name,
                                cardId = surv.cardId,
                                playerColorIndex = owner.colorIndex,
                                wounds = surv.wounds,
                                frostbite = surv.frostbite,
                                selected = surv.instanceId == selectedSurvivorId,
                                isLeader = surv.isLeader,
                                onClick = { onSelectSurvivor(surv.instanceId) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ColonyMiniCounter(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
    tint: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.SnowdriftPaper,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DowOuterLocationCard(
    def: DowLocationDef,
    locState: DowLocationState,
    state: DowGameState,
    selectedSurvivorId: String?,
    isFocused: Boolean,
    strings: DowStrings,
    onTapLocation: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val occupants = state.survivorsAt(def.id)
    val name = if (strings.isPersian) def.nameFa else def.nameEn
    val dangerFull = def.zombieCapacity > 0 && locState.zombies >= def.zombieCapacity

    Surface(
        modifier = modifier
            .shadow(if (isFocused) 7.dp else 3.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onTapLocation)
            .testTag("dow_location_card_${def.id}"),
        shape = RoundedCornerShape(14.dp),
        color = DeadOfWinterPalette.FrostTableSlate,
        border = BorderStroke(
            width = if (isFocused) 2.2.dp else 1.2.dp,
            color = when {
                isFocused -> BurnishedGoldBright
                dangerFull -> DeadOfWinterPalette.BiohazardCrimson
                else -> DeadOfWinterPalette.FrostTableBorder
            },
        ),
    ) {
        Column {
            // Illustrated Location Artwork Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
            ) {
                Image(
                    painter = painterResource(dowLocationArtworkRes(def.id)),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.25f),
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f),
                                ),
                            ),
                        ),
                )

                // Top-left Bandit / Special Zombie threat chips
                if (locState.bandits > 0 || locState.specialZombies > 0) {
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (locState.bandits > 0) {
                            DowStatusHint(
                                titleEn = "Bandits",
                                titleFa = "راهزنان",
                                bodyEn = "${locState.bandits} bandit(s) at this site. Bandits rob survivors who search or move through this location and are removed by attacks or specific cards.",
                                bodyFa = "${strings.digit(locState.bandits)} راهزن در این مکان است. راهزنان بازمانده‌هایی را که در این مکان جست‌وجو کنند یا از آن عبور کنند غارت می‌کنند و با حمله یا کارت‌های مشخص حذف می‌شوند.",
                                strings = strings,
                                testTag = "dow_status_hint_bandit_${def.id}",
                                popoverTestTag = "dow_status_hint_popover_bandit_${def.id}",
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DeadOfWinterPalette.NoiseAmber,
                                ) {
                                    Text(
                                        text = "${strings.bandit} ${strings.digit(locState.bandits)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                        color = DeadOfWinterPalette.WeatheredInk,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                        if (locState.specialZombies > 0) {
                            DowStatusHint(
                                titleEn = "Special zombies",
                                titleFa = "زامبی‌های ویژه",
                                bodyEn = "${locState.specialZombies} special zombie(s) here. Special zombies cannot be killed by a normal attack; they require a weapon, a bullet, or the printed ability that removes them.",
                                bodyFa = "${strings.digit(locState.specialZombies)} زامبی ویژه اینجاست. زامبی‌های ویژه با حمله معمولی کشته نمی‌شوند و به سلاح، مهمات یا توانایی چاپ‌شده‌ای که آن‌ها را حذف می‌کند نیاز دارند.",
                                strings = strings,
                                testTag = "dow_status_hint_special_${def.id}",
                                popoverTestTag = "dow_status_hint_popover_special_${def.id}",
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = DeadOfWinterPalette.DespairViolet,
                                ) {
                                    Text(
                                        text = "${strings.special} ${strings.digit(locState.specialZombies)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Black),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                // Top-right Item Deck Remaining Badge
                if (def.searchable) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp),
                        shape = RoundedCornerShape(6.dp),
                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.82f),
                        border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.7f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Default.Layers, contentDescription = strings.deck, tint = BurnishedGoldBright, modifier = Modifier.size(11.dp))
                            Text(
                                text = strings.digit(locState.itemDeck.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                        }
                    }
                }

                // Location Title, printed search scarcity & Survivor Capacity Stamp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomStart)
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    DowScarcityHintBadge(
                        locationId = def.id,
                        strings = strings,
                    )
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 15.sp,
                        ),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                        maxLines = 2,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = strings.ratio(occupants.size, def.survivorCapacity),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = DeadOfWinterPalette.GlacierIce,
                    )
                }
            }

            // Zombie/Barricade Entrance Sockets + Animated Noise + Occupant Standees
            Column(
                modifier = Modifier.padding(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (def.zombieCapacity > 0) {
                        DowStatusHint(
                            titleEn = "Zombies & barricades",
                            titleFa = "زامبی‌ها و سنگرها",
                            bodyEn = "This gate currently holds ${locState.zombies} zombie(s) and ${locState.barricades} barricade(s) of ${def.zombieCapacity} slots. Each barricade blocks one zombie at the gate; zombies beyond capacity overflow.",
                            bodyFa = "این درگاه اکنون ${strings.digit(locState.zombies)} زامبی و ${strings.digit(locState.barricades)} سنگر از ${strings.digit(def.zombieCapacity)} جایگاه دارد. هر سنگر یک زامبی را پشت درگاه نگه می‌دارد؛ زامبی‌های بیش از ظرفیت سرریز می‌کنند.",
                            strings = strings,
                            testTag = "dow_status_hint_entrance_${def.id}",
                            popoverTestTag = "dow_status_hint_popover_entrance_${def.id}",
                        ) {
                            DowEntranceSocketRow(
                                zombies = locState.zombies,
                                barricades = locState.barricades,
                                capacity = def.zombieCapacity,
                            )
                        }
                    } else {
                        Text(
                            text = strings.t("Safe Shelter", "پناهگاه امن"),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.MoraleSafeJade,
                        )
                    }
                    if (locState.noise > 0) {
                        DowStatusHint(
                            titleEn = "Noise",
                            titleFa = "سر و صدا",
                            bodyEn = "Noise attracts zombies during the Colony Phase. At 4 total noise across the outskirts the panic deck triggers. This site has ${locState.noise} noise.",
                            bodyFa = "سر و صدا در مرحله کلنی زامبی جذب می‌کند. با رسیدن مجموع سر و صدای حاشیه‌ها به ۴، دسته وحشت فعال می‌شود. این مکان ${strings.digit(locState.noise)} سر و صدا دارد.",
                            strings = strings,
                            testTag = "dow_status_hint_noise_${def.id}",
                            popoverTestTag = "dow_status_hint_popover_noise_${def.id}",
                        ) {
                            DowAnimatedNoiseBadge(noise = locState.noise, strings = strings)
                        }
                    }
                }

                if (occupants.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        occupants.forEach { (owner, surv) ->
                            val sDef = state.survivorCard(surv.cardId)
                            val sName = sDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                            DowSurvivorStandeeChip(
                                name = sName,
                                cardId = surv.cardId,
                                playerColorIndex = owner.colorIndex,
                                wounds = surv.wounds,
                                frostbite = surv.frostbite,
                                selected = surv.instanceId == selectedSurvivorId,
                                isLeader = surv.isLeader,
                                // The chip owns its own clickable; the parent location card never
                                // receives this gesture, so the inspector stays closed.
                                onClick = { onSelectSurvivor(surv.instanceId) },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.t("Empty — tap to travel", "خالی — لمس برای سفر"),
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.65f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * The real search-deck composition of a location, in scarcity order.
 *
 * Dead of Winter decks are not "scarcity 1..6": each site is rich in some item types and
 * poor in others (the Police Station is full of weapons and bullets, the Gas Station of
 * fuel, the Hospital of medicine). This strip shows the most common types with their card
 * counts, taken from [DowItems.deckDistribution] — the same templates that build the live
 * deck, so the display can never drift from the game. Tap for the full ordered list.
 */
@Composable
fun DowScarcityBadge(
    locationId: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    diameter: Dp = 18.dp,
    fontSize: TextUnit = 9.sp,
    maxEntries: Int = 3,
) {
    val distribution = remember(locationId) { DowItems.deckDistribution(locationId) }
    if (distribution.isEmpty()) return
    val shown = distribution.take(maxEntries)
    val hidden = distribution.size - shown.size
    Row(
        // mergeDescendants makes the strip its own semantics boundary, so the tag stays
        // findable inside the clickable location card.
        modifier = modifier.semantics(mergeDescendants = true) {
            this[SemanticsProperties.TestTag] = "dow_scarcity_badge_$locationId"
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        shown.forEach { (symbol, count) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp),
            ) {
                Icon(
                    imageVector = dowSymbolIcon(symbol),
                    contentDescription = dowSymbolLabel(symbol, strings),
                    tint = dowSymbolColor(symbol),
                    modifier = Modifier.size(diameter * 0.7f),
                )
                Text(
                    text = strings.digit(count),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = fontSize,
                        fontWeight = FontWeight.Black,
                    ),
                    color = BurnishedGoldBright,
                    maxLines = 1,
                )
            }
        }
        if (hidden > 0) {
            Text(
                text = "+${strings.digit(hidden)}",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = fontSize),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
            )
        }
    }
}

/**
 * Scarcity strip with a tap explanation listing the full deck composition in order.
 */
@Composable
fun DowScarcityHintBadge(
    locationId: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val distribution = remember(locationId) { DowItems.deckDistribution(locationId) }
    if (distribution.isEmpty()) return
    val orderEn = distribution.joinToString(" · ") { (symbol, count) ->
        "${dowSymbolLabel(symbol, strings)} $count"
    }
    // Labels are localized independently, so build the Persian line from Persian labels.
    val orderFa = distribution.joinToString(" · ") { (symbol, count) ->
        val fa = when (symbol) {
            DowSymbol.FOOD -> "غذا"
            DowSymbol.FUEL -> "سوخت"
            DowSymbol.MEDICINE -> "دارو"
            DowSymbol.TOOL -> "ابزار"
            DowSymbol.WEAPON -> "سلاح"
            DowSymbol.SURVIVOR -> "بازمانده"
            DowSymbol.BULLET -> "گلوله"
            DowSymbol.JUNK -> "آهن‌پاره"
        }
        "$fa ${strings.digit(count)}"
    }
    DowStatusHint(
        titleEn = "Search deck scarcity order",
        titleFa = "ترتیب فراوانی دسته جست‌وجو",
        bodyEn = "This site's deck, most to least common: $orderEn. Rarer types show up less often when searching here.",
        bodyFa = "دسته این مکان از فراوان به کم‌یاب: $orderFa. انواع کم‌یاب‌تر هنگام جست‌وجو کمتر پیدا می‌شوند.",
        strings = strings,
        testTag = "dow_status_hint_scarcity_$locationId",
        modifier = modifier,
        popoverTestTag = "dow_status_hint_popover_scarcity_$locationId",
    ) {
        DowScarcityBadge(
            locationId = locationId,
            strings = strings,
            diameter = 20.dp,
            fontSize = 10.sp,
            maxEntries = 3,
        )
    }
}
