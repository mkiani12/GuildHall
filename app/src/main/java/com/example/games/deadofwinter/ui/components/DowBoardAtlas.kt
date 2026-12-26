package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSymbol
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Ground-up Standalone Dead of Winter Tabletop Board Mode.
 *
 * Designed as a complete, footer-free tabletop version of Dead of Winter:
 * - Full-bleed frosted winter atmosphere with subtle drifting snowfall and contour trails
 * - Compact floating Survivor Orbit & Tabletop Utility Strip at top (Survivors, Hand Fan, Table/Objectives, Betrayer)
 * - Central Fortified Colony Board (animated 10->0 Morale track, Food, Waste, Care, Panic, Crisis Wax Seal,
 *   Expansion Workshop/Raxxon, 6 interactive entrances 01..06, and animated survivor standees)
 * - Adaptive 2-column / 3-column Outer Location tabletop grid with live animated gates, noise radar,
 *   deck rustle, scarcity order, travel cues, and animated standees
 * - Featherweight Floating Action Dock (tumbling Action Dice cup, contextual survivor actions, and End Turn seal)
 *   replacing the heavy swipe-up Command Deck footer.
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
    highlightedLocationIds: Set<String> = emptySet(),
    modifier: Modifier = Modifier,
    viewer: DowPlayerState? = state.activePlayer() ?: state.players.firstOrNull(),
    isMyTurn: Boolean = false,
    selectedDieIndex: Int = -1,
    selectedCardIds: List<String> = emptyList(),
    canHostKick: Boolean = false,
    canAccessBetrayer: Boolean = false,
    animationsEnabled: Boolean = true,
    botActionLocationId: String? = null,
    botActionLabel: String? = null,
    onSelectDie: (Int) -> Unit = {},
    onToggleCard: (String) -> Unit = {},
    onMoveSelected: (String, String?) -> Unit = { _, _ -> },
    onAttackZombie: () -> Unit = {},
    onAttackBandit: () -> Unit = {},
    onSearch: (Int) -> Unit = {},
    onBarricade: (Int) -> Unit = {},
    onCleanWaste: () -> Unit = {},
    onSpendFood: (Int, Int) -> Unit = { _, _ -> },
    onUseAbility: (String) -> Unit = {},
    onToggleRest: (String) -> Unit = {},
    onDrawScavengerGear: (String) -> Unit = {},
    onBuildImprovement: () -> Unit = {},
    onContainRaxxon: () -> Unit = {},
    onPlayItem: (String, String?) -> Unit = { _, _ -> },
    onAddCardsToCrisis: (List<String>) -> Unit = {},
    onAddSelectedToCrisis: () -> Unit = {},
    onOpenPanic: () -> Unit = {},
    onOpenStoryObjective: () -> Unit = {},
    onOpenExileCouncil: () -> Unit = {},
    onOpenBetrayerPanel: () -> Unit = {},
    onKickPlayer: (String) -> Unit = {},
    onEndTurn: () -> Unit = {},
    onResolveColonyPhase: () -> Unit = {},
) {
    val activeOuterLocations = remember(state.settings) {
        DowBoard.locationsFor(state.settings)
    }
    val selectedSurvivor = remember(viewer, selectedSurvivorId) {
        viewer?.survivorById(selectedSurvivorId)?.takeIf { !it.isDead }
            ?: viewer?.livingSurvivors()?.firstOrNull()
    }
    val selectedDieValue = viewer?.unusedDice?.getOrNull(selectedDieIndex)
    val fuelCardId = remember(viewer?.hand) {
        viewer?.hand.orEmpty().firstOrNull { id ->
            DowContent.itemById(id)?.playEffect == DowPlayEffect.FUEL_MOVE
        }
    }

    var detailSurvivorId by remember { mutableStateOf<String?>(null) }
    var showHandDrawer by remember { mutableStateOf(false) }
    var showTableSheet by remember { mutableStateOf(false) }

    // Tapping one of your own living standees selects them directly on the board;
    // tapping a rival standee (or tapping your already-selected standee) opens the dossier sheet.
    val onTapBoardStandee: (String) -> Unit = { survivorId ->
        val isMine = viewer?.survivorById(survivorId)?.isAlive() == true
        if (isMine && survivorId != selectedSurvivor?.instanceId) {
            onSelectSurvivor(survivorId)
        } else {
            if (isMine) onSelectSurvivor(survivorId)
            detailSurvivorId = survivorId
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
    ) {
        // 1. Full-bleed frosted winter atmosphere & drifting snow
        DowWinterAtmosphereCanvas(
            animationsEnabled = animationsEnabled,
            morale = state.colony.morale,
            modifier = Modifier.matchParentSize(),
        )

        // 2. Main Tabletop Surface: Orbit Strip + Scrollable Colony & Outer Locations Atlas
        Column(modifier = Modifier.fillMaxSize()) {
            DowBoardSurvivorOrbitStrip(
                state = state,
                viewer = viewer,
                selectedSurvivor = selectedSurvivor,
                canAccessBetrayer = canAccessBetrayer,
                strings = strings,
                onSelectSurvivor = onSelectSurvivor,
                onInspectSurvivor = { detailSurvivorId = it },
                onOpenHand = { showHandDrawer = true },
                onOpenObjectivesAndTable = { showTableSheet = true },
                onOpenBetrayer = onOpenBetrayerPanel,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                val columns = if (maxWidth >= 680.dp) 3 else 2
                val rows = remember(activeOuterLocations, columns) {
                    activeOuterLocations.chunked(columns)
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp)
                        .testTag("dow_tabletop_board"),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    // Clear the floating tabletop dice & action capsule cleanly
                    contentPadding = PaddingValues(top = 2.dp, bottom = 148.dp),
                ) {
                    // Central Fortified Colony Board
                    item(key = "colony_board") {
                        DowStandaloneColonyBoard(
                            state = state,
                            viewer = viewer,
                            selectedSurvivor = selectedSurvivor,
                            isMyTurn = isMyTurn,
                            selectedDieIndex = selectedDieIndex,
                            selectedDieValue = selectedDieValue,
                            isFocused = selectedLocationId == DowBoard.COLONY_ID || DowBoard.COLONY_ID in highlightedLocationIds,
                            botActionLabel = if (botActionLocationId == DowBoard.COLONY_ID) botActionLabel else null,
                            animationsEnabled = animationsEnabled,
                            strings = strings,
                            onTapColony = { onSelectLocation(DowBoard.COLONY_ID) },
                            onSelectSurvivor = onTapBoardStandee,
                            onOpenCrisis = onOpenCrisis,
                            onOpenPanic = onOpenPanic,
                            onOpenStoryObjective = onOpenStoryObjective,
                            onSpendFood = onSpendFood,
                            onCleanWaste = onCleanWaste,
                            onBarricadeDoor = onBarricade,
                            onBuildImprovement = onBuildImprovement,
                            onContainRaxxon = onContainRaxxon,
                            onMoveToColony = { fuelId -> onMoveSelected(DowBoard.COLONY_ID, fuelId) },
                            fuelCardId = fuelCardId,
                        )
                    }

                    // Section header for Outer Locations
                    item(key = "outer_locations_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.t(
                                    "OUTER LOCATIONS — TAP TO INSPECT OR TRAVEL",
                                    "مکان‌های بیرونی — برای بررسی یا سفر لمس کنید",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                    fontSize = 10.sp,
                                ),
                                color = DeadOfWinterPalette.GlacierIce,
                            )
                            Text(
                                text = strings.digit(activeOuterLocations.size),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                color = BurnishedGoldBright,
                            )
                        }
                    }

                    // Responsive 2-column (phone) / 3-column (tablet) Outer Location grid
                    items(rows.size, key = { idx -> "loc_row_$idx" }) { rowIndex ->
                        val rowItems = rows[rowIndex]
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(9.dp),
                        ) {
                            rowItems.forEach { locDef ->
                                val locState = state.locations[locDef.id]
                                DowBoardLocationTile(
                                    def = locDef,
                                    locState = locState,
                                    state = state,
                                    viewer = viewer,
                                    selectedSurvivor = selectedSurvivor,
                                    isMyTurn = isMyTurn,
                                    isFocused = selectedLocationId == locDef.id || locDef.id in highlightedLocationIds,
                                    botActionLabel = if (botActionLocationId == locDef.id) botActionLabel else null,
                                    hasFuelCard = fuelCardId != null,
                                    animationsEnabled = animationsEnabled,
                                    strings = strings,
                                    onTapLocation = { onSelectLocation(locDef.id) },
                                    onSelectSurvivor = onTapBoardStandee,
                                    onQuickMoveHere = { onMoveSelected(locDef.id, null) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 3. Featherweight Floating Tabletop Action Dice & Contextual Action Capsule (replaces footer)
        DowBoardFloatingActionDock(
            state = state,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
            selectedDieIndex = selectedDieIndex,
            animationsEnabled = animationsEnabled,
            strings = strings,
            onSelectDie = onSelectDie,
            onAttackZombie = onAttackZombie,
            onAttackBandit = onAttackBandit,
            onSearch = onSearch,
            onBarricade = { onBarricade(-1) },
            onCleanWaste = onCleanWaste,
            onSpendFood = onSpendFood,
            onUseAbility = onUseAbility,
            onToggleRest = onToggleRest,
            onDrawScavengerGear = onDrawScavengerGear,
            onInspectCurrentLocation = onSelectLocation,
            onEndTurn = onEndTurn,
            onResolveColonyPhase = onResolveColonyPhase,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // 4. Standalone Board Modals: Hand Fan Drawer, Table/Objectives Sheet, Survivor Detail Sheet
    if (showHandDrawer) {
        DowBoardHandDrawer(
            state = state,
            viewer = viewer,
            selectedSurvivor = selectedSurvivor,
            isMyTurn = isMyTurn,
            selectedCardIds = selectedCardIds,
            strings = strings,
            onToggleCard = onToggleCard,
            onPlayItem = onPlayItem,
            onMoveWithFuel = { itemId, destId -> onMoveSelected(destId, itemId) },
            onAddCardsToCrisis = onAddCardsToCrisis,
            onAddSelectedToCrisis = onAddSelectedToCrisis,
            onOpenCrisisOverlay = onOpenCrisis,
            onDismiss = { showHandDrawer = false },
        )
    }

    if (showTableSheet) {
        DowBoardObjectivesAndTableSheet(
            state = state,
            viewer = viewer,
            isMyTurn = isMyTurn,
            canHostKick = canHostKick,
            strings = strings,
            onOpenCrisisOverlay = onOpenCrisis,
            onOpenExileCouncil = onOpenExileCouncil,
            onKickPlayer = onKickPlayer,
            onDismiss = { showTableSheet = false },
        )
    }

    DowSurvivorDetailSheet(
        state = state,
        survivorId = detailSurvivorId,
        strings = strings,
        onDismiss = { detailSurvivorId = null },
    )
}

/**
 * The real search-deck composition of a location, in scarcity order.
 *
 * Dead of Winter decks are not "scarcity 1..6": each site is rich in some item types and
 * poor in others (the Police Station is full of weapons and bullets, the Gas Station of
 * fuel, the Hospital of medicine). This strip shows the fixed printed icon order taken from
 * [DowItems.scarcityOrder].
 */
@Composable
fun DowScarcityBadge(
    locationId: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
    diameter: Dp = 18.dp,
    maxEntries: Int = Int.MAX_VALUE,
) {
    val order = remember(locationId) { DowItems.scarcityOrder(locationId) }
    if (order.isEmpty()) return
    val shown = order.take(maxEntries)
    val labels = shown.joinToString(if (strings.isPersian) "، " else ", ") {
        dowSymbolLabel(it, strings)
    }
    Row(
        modifier = modifier.semantics(mergeDescendants = true) {
            this[SemanticsProperties.TestTag] = "dow_scarcity_badge_$locationId"
            contentDescription = strings.t("Scarcity: $labels", "فراوانی: $labels")
        },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        shown.forEach { symbol ->
            Icon(
                imageVector = dowSymbolIcon(symbol),
                contentDescription = null,
                tint = dowSymbolColor(symbol),
                modifier = Modifier
                    .size(diameter * 0.58f)
                    .testTag("dow_scarcity_icon_${locationId}_${symbol.name}"),
            )
        }
    }
}

/**
 * Scarcity strip with a tap explanation listing the fixed printed order.
 */
@Composable
fun DowScarcityHintBadge(
    locationId: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    val order = remember(locationId) { DowItems.scarcityOrder(locationId) }
    if (order.isEmpty()) return
    val orderEn = order.joinToString(" · ") { dowSymbolLabel(it, strings) }
    val orderFa = order.joinToString(" · ") { symbol ->
        when (symbol) {
            DowSymbol.FOOD -> "غذا"
            DowSymbol.FUEL -> "سوخت"
            DowSymbol.MEDICINE -> "دارو"
            DowSymbol.TOOL -> "ابزار"
            DowSymbol.WEAPON -> "سلاح"
            DowSymbol.SURVIVOR -> "بازمانده"
            DowSymbol.BULLET -> "گلوله"
            DowSymbol.JUNK -> "آهن‌پاره"
        }
    }
    DowStatusHint(
        titleEn = "Search deck scarcity order",
        titleFa = "ترتیب فراوانی دسته جست‌وجو",
        bodyEn = "This site's deck, most to least common: $orderEn. The icons always show this printed order; searching never changes it.",
        bodyFa = "دسته این مکان از فراوان به کم‌یاب: $orderFa. آیکون‌ها همیشه همین ترتیب چاپ‌شده را نشان می‌دهند و جست‌وجو آن را تغییر نمی‌دهد.",
        strings = strings,
        testTag = "dow_status_hint_scarcity_$locationId",
        modifier = modifier,
        popoverTestTag = "dow_status_hint_popover_scarcity_$locationId",
    ) {
        DowScarcityBadge(
            locationId = locationId,
            strings = strings,
            diameter = 20.dp,
        )
    }
}
