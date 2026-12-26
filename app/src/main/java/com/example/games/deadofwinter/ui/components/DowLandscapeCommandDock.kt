package com.example.games.deadofwinter.ui.components

import com.example.core.ui.mirrorForRtl

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.isAbilitySpent
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.DowAbilityKind
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

enum class DowLandscapeDockTab { SURVIVORS, ACTIONS, HAND }

/**
 * Slim gilded edge pull-tab shown on the right edge of the map when the tactical dock is collapsed.
 * Mirrors Risk's collapsed command rail handle and shows live unspent dice count at a glance.
 */
@Composable
fun DowCollapsedDockPullTab(
    activePlayerColor: Color,
    unusedDiceCount: Int,
    isColonyPhase: Boolean,
    strings: DowStrings,
    onExpand: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        onClick = onExpand,
        modifier = modifier
            .displayCutoutPadding()
            .navigationBarsPadding()
            .testTag("dow_dock_expand_btn"),
        shape = RoundedCornerShape(topStart = 14.dp, bottomStart = 14.dp),
        color = p.FrostTableNight.copy(alpha = 0.94f),
        border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.85f)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .defaultMinSize(minWidth = 44.dp, minHeight = 88.dp)
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(activePlayerColor),
            )
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = strings.t("Expand tactical dock", "باز کردن پنل تاکتیکی"),
                tint = BurnishedGoldBright,
                modifier = Modifier.size(20.dp),
            )
            Surface(
                shape = CircleShape,
                color = if (isColonyPhase) BurnishedGold else p.FrostTableSlate,
                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(24.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isColonyPhase) "!" else strings.digit(unusedDiceCount),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        color = if (isColonyPhase) p.WeatheredInk else p.SnowdriftPaper,
                    )
                }
            }
        }
    }
}

/**
 * Slim edge-mounted collapse handle attached to the outer left seam of the expanded command dock,
 * taking zero interior space inside the dock itself.
 */
@Composable
fun DowExpandedDockEdgeHandle(
    strings: DowStrings,
    onCollapse: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        onClick = onCollapse,
        modifier = modifier.testTag("dow_dock_collapse_btn"),
        shape = RoundedCornerShape(topStart = 12.dp, bottomStart = 12.dp),
        color = p.FrostTableNight.copy(alpha = 0.94f),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.85f)),
        shadowElevation = 8.dp,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 24.dp, minHeight = 56.dp)
                .padding(horizontal = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = strings.t("Collapse dock", "بستن پنل"),
                tint = BurnishedGoldBright,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

/**
 * Collapsible right-hand tactical command dock modeled on Risk's benchmark Side Command Dock.
 * Layout:
 * 1. Unified single LazyColumn spanning almost the full dock height:
 *    - Scrollable compact Survivor Context + Action-Dice Strip (+1 Food boost)
 *    - Sticky 3-Tab Switcher: Squad | Actions | Hand
 *    - Full-height scrollable tab items with zero nested scroll containers
 * 2. Pinned Slim Bottom CTA (End Turn / Resolve Colony Phase)
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun DowLandscapeCommandDock(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    selectedSurvivor: DowSurvivorState?,
    selectedDieIndex: Int,
    selectedCardIds: List<String>,
    focusedGateIndex: Int?,
    strings: DowStrings,
    onSelectDie: (Int) -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onInspectSurvivor: (String) -> Unit = {},
    onFocusLocation: (String) -> Unit,
    onToggleCard: (String) -> Unit,
    onMoveSelected: (String, String?) -> Unit,
    onAttackZombie: () -> Unit,
    onAttackBandit: () -> Unit,
    onAttackSurvivor: (String, String) -> Unit,
    onSearch: (Int) -> Unit,
    onRepeatSearch: () -> Unit,
    onDrawScavengerGear: () -> Unit,
    onBarricade: (Int) -> Unit,
    onCleanWaste: () -> Unit,
    onAttract: (String) -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onUseAbility: (String) -> Unit,
    onToggleRest: (String) -> Unit,
    onPlayItem: (String, String?) -> Unit,
    onMoveWithFuel: (String, String) -> Unit,
    onAddCardsToCrisis: (List<String>) -> Unit,
    onAddSelectedToCrisis: () -> Unit,
    onHandOff: (String, String, String) -> Unit,
    onRequestCard: (String) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onOpenExileCouncil: () -> Unit,
    onEndTurn: () -> Unit,
    onResolveColonyPhase: () -> Unit,
    dockWidth: Dp = 296.dp,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    val haptics = rememberBoardHaptics()
    val listState = rememberLazyListState()
    var activeTab by rememberSaveable { mutableStateOf(DowLandscapeDockTab.SURVIVORS) }
    var searchExtraNoise by rememberSaveable { mutableIntStateOf(0) }
    var selectedColonyGate by rememberSaveable(focusedGateIndex) { mutableIntStateOf(focusedGateIndex ?: 0) }
    var itemSheetCardId by remember { mutableStateOf<String?>(null) }
    var equippedInfoCardId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(activeTab) {
        if (listState.firstVisibleItemIndex > 1) {
            listState.scrollToItem(1)
        }
    }

    val selectedDieVal = viewer?.unusedDice?.getOrNull(selectedDieIndex)
    val selectedDef = selectedSurvivor?.let { state.survivorCard(it.cardId) }
    val selectedName = selectedDef?.let { if (strings.isPersian) it.nameFa else it.name }
        ?: strings.t("Select Survivor", "انتخاب بازمانده")
    val selectedLocName = selectedSurvivor?.let { DowBoard.nameFor(it.locationId, strings.isPersian) }.orEmpty()

    val sameLocationAllies = remember(state, viewer?.id, selectedSurvivor?.locationId) {
        val loc = selectedSurvivor?.locationId ?: return@remember emptyList()
        state.survivorsAt(loc)
            .filter { (owner, surv) -> owner.id != viewer?.id && !surv.isDead }
            .distinctBy { it.first.id }
    }

    Surface(
        modifier = modifier
            .width(dockWidth)
            .fillMaxHeight()
            .testTag("dow_landscape_command_dock"),
        color = p.FrostTableNight.copy(alpha = 0.96f),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.55f)),
        shadowElevation = 10.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .displayCutoutPadding()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 1. Unified Scrollable Dock Body: Scrollable Survivor Title + Dice Tray, Sticky Tabs, Full Tab Items
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .testTag("dow_dock_scroll_list"),
                verticalArrangement = Arrangement.spacedBy(5.dp),
                contentPadding = PaddingValues(top = 2.dp, bottom = 4.dp),
            ) {
                item(key = "dock_context_and_dice") {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        // Compact 1-line Selected Survivor Context
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = selectedName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Black,
                                color = p.SnowdriftPaper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            val statsLine = if (selectedDef != null) {
                                "$selectedLocName · ${strings.attackLine(selectedDef.attack)} · ${strings.searchLine(selectedDef.search)}"
                            } else {
                                selectedLocName
                            }
                            if (statsLine.isNotBlank()) {
                                Text(
                                    text = statsLine,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = p.GlacierIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }

                        // Compact Action-Dice Strip + Food +1 Boost
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = p.FrostTableSlate.copy(alpha = 0.9f),
                            border = BorderStroke(1.dp, p.FrostTableBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_dock_dice_tray"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 5.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                val unusedDice = viewer?.unusedDice.orEmpty()
                                val usedDice = viewer?.usedDice.orEmpty()
                                if (unusedDice.isEmpty() && usedDice.isEmpty()) {
                                    Row(
                                        modifier = Modifier.weight(1f).height(34.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(Icons.Default.Casino, contentDescription = null, tint = p.GlacierIce, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = strings.t("No action dice", "تاس اقدامی نیست"),
                                            fontSize = 9.5.sp,
                                            color = p.GlacierIce,
                                        )
                                    }
                                } else {
                                    LazyRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        itemsIndexed(unusedDice) { idx, dieVal ->
                                            DowPhysicalActionDie(
                                                value = dieVal,
                                                selected = idx == selectedDieIndex,
                                                spent = false,
                                                enabled = isMyTurn,
                                                dieSize = 34.dp,
                                                testTagName = "dow_dock_die_$idx",
                                                onClick = {
                                                    haptics.cardTap()
                                                    onSelectDie(if (idx == selectedDieIndex) -1 else idx)
                                                },
                                            )
                                        }
                                        itemsIndexed(usedDice) { idx, dieVal ->
                                            DowPhysicalActionDie(
                                                value = dieVal,
                                                selected = false,
                                                spent = true,
                                                enabled = false,
                                                dieSize = 30.dp,
                                                testTagName = "dow_dock_spent_die_$idx",
                                            )
                                        }
                                    }
                                }

                                // Quick +1 Food Boost when a die (< 6) is armed and colony has food
                                val canBoostDie = isMyTurn && selectedDieVal != null && selectedDieVal < 6 && state.colony.food > 0
                                Surface(
                                    onClick = { if (canBoostDie) onSpendFood(1, selectedDieIndex) },
                                    enabled = canBoostDie,
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (canBoostDie) p.SymbolFood.copy(alpha = 0.25f) else p.FrostTableNight.copy(alpha = 0.6f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (canBoostDie) p.SymbolFood else p.FrostTableBorder.copy(alpha = 0.5f),
                                    ),
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 36.dp, minHeight = 34.dp)
                                        .testTag("dow_dock_food_boost_btn"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restaurant,
                                            contentDescription = strings.spendFood,
                                            tint = if (canBoostDie) p.SymbolFood else p.GlacierIce.copy(alpha = 0.35f),
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = "+1",
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (canBoostDie) p.SnowdriftPaper else p.GlacierIce.copy(alpha = 0.4f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Sticky Three Focused Dock Tabs: Squad | Actions | Hand
                stickyHeader(key = "dock_tab_bar") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(p.FrostTableNight)
                            .padding(top = 1.dp, bottom = 3.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val handCount = viewer?.hand?.size ?: 0
                            val survivorCount = viewer?.livingSurvivors()?.size ?: 0
                            DowDockTabButton(
                                selected = activeTab == DowLandscapeDockTab.SURVIVORS,
                                label = "${strings.survivors} (${strings.digit(survivorCount)})",
                                icon = Icons.Default.Groups,
                                onClick = { activeTab = DowLandscapeDockTab.SURVIVORS },
                                testTag = "dow_dock_tab_survivors",
                                modifier = Modifier.weight(1.18f),
                            )
                            DowDockTabButton(
                                selected = activeTab == DowLandscapeDockTab.ACTIONS,
                                label = strings.t("Actions", "اقدامات"),
                                icon = Icons.Default.Gavel,
                                onClick = { activeTab = DowLandscapeDockTab.ACTIONS },
                                testTag = "dow_dock_tab_actions",
                                modifier = Modifier.weight(0.91f),
                            )
                            DowDockTabButton(
                                selected = activeTab == DowLandscapeDockTab.HAND,
                                label = "${strings.hand} (${strings.digit(handCount)})",
                                icon = Icons.Default.Style,
                                onClick = { activeTab = DowLandscapeDockTab.HAND },
                                testTag = "dow_dock_tab_hand",
                                modifier = Modifier.weight(0.91f),
                            )
                        }
                        HorizontalDivider(color = BurnishedGold.copy(alpha = 0.22f))
                    }
                }

                when (activeTab) {
                    DowLandscapeDockTab.SURVIVORS -> dowDockSquadItems(
                        state = state,
                        viewer = viewer,
                        selectedSurvivorId = selectedSurvivor?.instanceId,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onSelectSurvivor = { survId ->
                            onSelectSurvivor(survId)
                            viewer?.survivorById(survId)?.locationId?.let(onFocusLocation)
                        },
                        onInspectSurvivor = onInspectSurvivor,
                        onToggleRest = onToggleRest,
                        onUseAbility = onUseAbility,
                        onInspectEquipped = { equippedInfoCardId = it },
                    )

                    DowLandscapeDockTab.ACTIONS -> dowDockActionItems(
                        state = state,
                        viewer = viewer,
                        selectedSurvivor = selectedSurvivor,
                        selectedDieValue = selectedDieVal,
                        isMyTurn = isMyTurn,
                        searchExtraNoise = searchExtraNoise,
                        onSearchNoiseChanged = { searchExtraNoise = it },
                        selectedColonyGate = selectedColonyGate,
                        onSelectColonyGate = { selectedColonyGate = it },
                        strings = strings,
                        onMoveSelected = onMoveSelected,
                        onAttackZombie = onAttackZombie,
                        onAttackBandit = onAttackBandit,
                        onAttackSurvivor = onAttackSurvivor,
                        onSearch = { onSearch(0) },
                        onRepeatSearch = onRepeatSearch,
                        onDrawScavengerGear = onDrawScavengerGear,
                        onBarricade = onBarricade,
                        onCleanWaste = onCleanWaste,
                        onAttract = onAttract,
                        onBuildImprovement = onBuildImprovement,
                        onContainRaxxon = onContainRaxxon,
                        onOpenExileCouncil = onOpenExileCouncil,
                    )

                    DowLandscapeDockTab.HAND -> dowDockHandItems(
                        state = state,
                        viewer = viewer,
                        sameLocationAllies = sameLocationAllies,
                        selectedCardIds = selectedCardIds,
                        isMyTurn = isMyTurn,
                        strings = strings,
                        onOpenCardSheet = { itemSheetCardId = it },
                        onToggleCard = onToggleCard,
                        onAddSelectedToCrisis = onAddSelectedToCrisis,
                        onHandOff = onHandOff,
                        onRequestCard = onRequestCard,
                    )
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.28f))

            // 2. Slim Pinned Bottom Primary CTA: Resolve Colony Phase OR End Turn
            if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.milestoneConfirm()
                        onResolveColonyPhase()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dow_resolve_colony_phase_btn"),
                ) {
                    Text(
                        text = strings.resolveColonyPhase,
                        color = IvoryCardSurface,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            } else {
                val allSpent = isMyTurn && (viewer?.unusedDice?.isEmpty() == true)
                Button(
                    onClick = {
                        haptics.milestoneConfirm()
                        onEndTurn()
                    },
                    enabled = isMyTurn,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (allSpent) ImperialJade else BurnishedGold,
                        contentColor = if (allSpent) IvoryCardSurface else p.WeatheredInk,
                        disabledContainerColor = p.FrostTableSlate,
                        disabledContentColor = p.GlacierIce.copy(alpha = 0.4f),
                    ),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("dow_end_turn_btn"),
                ) {
                    Icon(Icons.Default.SkipNext, contentDescription = null, modifier = Modifier.size(15.dp).mirrorForRtl())
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = if (isMyTurn) strings.endTurn else strings.t("Waiting…", "در انتظار…"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
            }
        }
    }

    // Per-card action sheet when tapping any card in Hand tab
    val sheetItemDef = itemSheetCardId?.let { DowContent.itemById(it) }
    if (sheetItemDef != null && viewer != null) {
        DowItemActionSheet(
            item = sheetItemDef,
            state = state,
            viewer = viewer,
            actingSurvivor = selectedSurvivor,
            crisis = state.currentCrisis(),
            isMyTurn = isMyTurn,
            selectedForCrisis = sheetItemDef.id in selectedCardIds,
            strings = strings,
            onDismiss = { itemSheetCardId = null },
            onPlay = { targetSurvId ->
                itemSheetCardId = null
                onPlayItem(sheetItemDef.id, targetSurvId)
            },
            onMoveWithFuel = { fuelId, destId ->
                itemSheetCardId = null
                onMoveWithFuel(fuelId, destId)
            },
            onEquip = { targetSurvId ->
                itemSheetCardId = null
                onPlayItem(sheetItemDef.id, targetSurvId)
            },
            onContributeToCrisis = {
                itemSheetCardId = null
                onAddCardsToCrisis(listOf(sheetItemDef.id))
            },
            onToggleSelection = {
                onToggleCard(sheetItemDef.id)
            },
        )
    }

    val infoItemDef = equippedInfoCardId?.let { DowContent.itemById(it) }
    if (infoItemDef != null) {
        DowItemInfoDialog(
            item = infoItemDef,
            strings = strings,
            onDismiss = { equippedInfoCardId = null },
        )
    }
}

@Composable
private fun DowDockConditionSeal(
    countText: String,
    active: Boolean,
    accent: Color,
    testTag: String,
    art: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = if (active) accent.copy(alpha = 0.16f) else DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f),
        border = BorderStroke(
            width = if (active) 1.dp else 0.7.dp,
            color = if (active) accent.copy(alpha = 0.82f) else DeadOfWinterPalette.FrostTableBorder,
        ),
        modifier = Modifier.testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(start = 3.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            androidx.compose.foundation.layout.Box(
                modifier = Modifier.size(16.dp),
                contentAlignment = Alignment.Center,
            ) {
                art()
            }
            Text(
                text = countText,
                fontSize = 9.sp,
                fontWeight = FontWeight.Black,
                color = if (active) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.GlacierIce.copy(alpha = 0.6f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun DowDockTabButton(
    selected: Boolean,
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) BurnishedGold.copy(alpha = 0.24f) else p.FrostTableSlate.copy(alpha = 0.72f),
        border = BorderStroke(
            width = if (selected) 1.2.dp else 0.8.dp,
            color = if (selected) BurnishedGoldBright else p.FrostTableBorder,
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 32.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 2.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) BurnishedGoldBright else p.GlacierIce,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = label,
                fontSize = 8.5.sp,
                fontWeight = if (selected) FontWeight.Black else FontWeight.SemiBold,
                color = if (selected) p.SnowdriftPaper else p.GlacierIce,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.dowDockSquadItems(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivorId: String?,
    isMyTurn: Boolean,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    onInspectSurvivor: (String) -> Unit,
    onToggleRest: (String) -> Unit,
    onUseAbility: (String) -> Unit,
    onInspectEquipped: (String) -> Unit,
) {
    val p = DeadOfWinterPalette
    val living = viewer?.livingSurvivors().orEmpty()
    if (living.isEmpty()) {
        item(key = "squad_empty") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.rivalsRosterEmpty,
                    fontSize = 11.sp,
                    color = p.GlacierIce,
                )
            }
        }
        return
    }

    items(living, key = { "squad_${it.instanceId}" }) { surv ->
            val def = state.survivorCard(surv.cardId)
            val name = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
            val locName = DowBoard.nameFor(surv.locationId, strings.isPersian)
            val isSelected = surv.instanceId == selectedSurvivorId
            val hasActiveAbility = def != null && def.isManualAbility && !def.isAbilitySpent(surv)
            val restVariantEnabled = state.settings.hasVariant(DowVariant.REST)
            val canRest = restVariantEnabled && isMyTurn && surv.locationId == DowBoard.COLONY_ID && !surv.restedThisTurn

            Surface(
                onClick = { onSelectSurvivor(surv.instanceId) },
                shape = RoundedCornerShape(12.dp),
                color = if (isSelected) BurnishedGold.copy(alpha = 0.16f) else p.FrostTableSlate.copy(alpha = 0.85f),
                border = BorderStroke(
                    width = if (isSelected) 1.6.dp else 0.9.dp,
                    color = if (isSelected) BurnishedGoldBright else p.FrostTableBorder,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dow_dock_survivor_${surv.instanceId}"),
            ) {
                Column(
                    modifier = Modifier.padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DowSurvivorPortraitDisc(
                            cardId = surv.cardId,
                            displayName = name,
                            playerColorIndex = viewer?.colorIndex ?: 0,
                            size = 34.dp,
                            selected = isSelected,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = name,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = p.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (surv.isLeader) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(12.dp))
                                }
                            }
                            Text(
                                text = "$locName · ${strings.attackLine(def?.attack ?: 3)} · ${strings.searchLine(def?.search ?: 3)}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = p.GlacierIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        // Wound / Frostbite / Despair counter pill
                        val dmg = surv.totalWounds()
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = when {
                                surv.isAtDeathThreshold() -> p.BiohazardCrimson
                                dmg > 0 -> p.NoiseAmber.copy(alpha = 0.28f)
                                else -> p.MoraleSafeJade.copy(alpha = 0.22f)
                            },
                        ) {
                            Text(
                                text = "${strings.digit(dmg)}/${strings.digit(surv.woundLimit)}",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = p.SnowdriftPaper,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }

                    // Frostbite & Bleed illustrated status seals — always shown on every survivor
                    // card in the Survivor tab, lit when active and muted at zero.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DowDockConditionSeal(
                            countText = strings.digit(surv.wounds),
                            active = surv.wounds > 0,
                            accent = DeadOfWinterPalette.BiohazardCrimson,
                            testTag = "dow_dock_bleed_${surv.instanceId}",
                            art = { DowBleedArt(size = 16.dp) },
                        )
                        DowDockConditionSeal(
                            countText = strings.digit(surv.frostbite),
                            active = surv.frostbite > 0,
                            accent = DeadOfWinterPalette.FrostbiteCyan,
                            testTag = "dow_dock_frost_${surv.instanceId}",
                            art = { DowFrostbiteArt(size = 16.dp) },
                        )
                        if (surv.despair > 0) {
                            DowDockConditionSeal(
                                countText = strings.digit(surv.despair),
                                active = true,
                                accent = DeadOfWinterPalette.DespairViolet,
                                testTag = "dow_dock_despair_${surv.instanceId}",
                                art = {
                                    Icon(
                                        imageVector = Icons.Default.Warning,
                                        contentDescription = strings.despair,
                                        tint = DeadOfWinterPalette.DespairViolet,
                                        modifier = Modifier.size(14.dp),
                                    )
                                },
                            )
                        }
                    }

                    // Equipped gear badges (clickable for full card info)
                    if (surv.equippedItemIds.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            surv.equippedItemIds.forEach { eqId ->
                                val eqDef = DowContent.itemById(eqId)
                                val eqName = eqDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: eqId
                                Surface(
                                    onClick = { onInspectEquipped(eqId) },
                                    shape = RoundedCornerShape(6.dp),
                                    color = p.FrostTableNight,
                                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.6f)),
                                ) {
                                    Text(
                                        text = eqName,
                                        fontSize = 8.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Ability & Rest row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (def != null &&
                            (def.abilityText.isNotBlank() || def.abilityTextFa.isNotBlank())
                        ) {
                            OutlinedButton(
                                onClick = { onInspectSurvivor(surv.instanceId) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_dock_view_ability_${surv.instanceId}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(12.dp),
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = strings.t("Info", "اطلاعات"),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (def != null && def.abilityKind != DowAbilityKind.NONE) {
                            OutlinedButton(
                                onClick = { onUseAbility(surv.instanceId) },
                                enabled = isMyTurn && hasActiveAbility,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isMyTurn && hasActiveAbility) BurnishedGold else p.FrostTableBorder,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_dock_ability_${surv.instanceId}"),
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (def != null && def.isAbilitySpent(surv)) strings.t("Used", "استفاده‌شده") else strings.useAbility,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.SnowdriftPaper,
                                    maxLines = 1,
                                )
                            }
                        }
                        if (surv.locationId == DowBoard.COLONY_ID && (restVariantEnabled || surv.isResting)) {
                            OutlinedButton(
                                onClick = { onToggleRest(surv.instanceId) },
                                enabled = canRest,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (surv.isResting) p.GlacierIce else p.FrostTableBorder,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_dock_rest_${surv.instanceId}"),
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null, tint = p.GlacierIce, modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (surv.isResting) strings.t("Resting", "در استراحت") else strings.t("Rest", "استراحت"),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = p.SnowdriftPaper,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }
}

@OptIn(ExperimentalLayoutApi::class)
private fun LazyListScope.dowDockActionItems(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    selectedDieValue: Int?,
    isMyTurn: Boolean,
    searchExtraNoise: Int,
    onSearchNoiseChanged: (Int) -> Unit,
    selectedColonyGate: Int,
    onSelectColonyGate: (Int) -> Unit,
    strings: DowStrings,
    onMoveSelected: (String, String?) -> Unit,
    onAttackZombie: () -> Unit,
    onAttackBandit: () -> Unit,
    onAttackSurvivor: (String, String) -> Unit,
    onSearch: () -> Unit,
    onRepeatSearch: () -> Unit,
    onDrawScavengerGear: () -> Unit,
    onBarricade: (Int) -> Unit,
    onCleanWaste: () -> Unit,
    onAttract: (String) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onOpenExileCouncil: () -> Unit,
) {
    val p = DeadOfWinterPalette
    val surv = selectedSurvivor
    val survDef = surv?.let { state.survivorCard(it.cardId) }
    val locId = surv?.locationId ?: DowBoard.COLONY_ID
    val isAtColony = locId == DowBoard.COLONY_ID
    val locState = state.locations[locId]
    val locDef = DowBoard.locationById(locId)
    val zombiesHere = if (isAtColony) state.colony.entranceZombies.sum() else (locState?.zombies ?: 0)
    val banditsHere = locState?.bandits ?: 0
    val deckCount = locState?.itemDeck?.size ?: 0
    val canMove = isMyTurn && surv != null && !surv.isDead && (!surv.movedThisTurn || (viewer?.freeMoves ?: 0) > 0)

    val canAttack = isMyTurn && survDef != null && selectedDieValue != null &&
        selectedDieValue >= survDef.attack && (zombiesHere > 0 || (locState?.specialZombies ?: 0) > 0)
    val canSearch = isMyTurn && !isAtColony && locDef?.searchable == true && deckCount > 0 &&
        survDef != null && selectedDieValue != null && selectedDieValue >= survDef.search
    val canBarricade = isMyTurn && selectedDieValue != null &&
        (isAtColony || (zombiesHere + (locState?.barricades ?: 0) < (locDef?.zombieCapacity ?: 3)))
    val canCleanWaste = isMyTurn && isAtColony && selectedDieValue != null && state.colony.waste.isNotEmpty()
    val canAttract = isMyTurn && selectedDieValue != null && !isAtColony && state.colony.entranceZombies.sum() > 0
    val canBuildImprovement = isMyTurn && isAtColony && state.settings.hasModule(DowModule.IMPROVEMENTS) &&
        selectedDieValue != null
    val canContainRaxxon = isMyTurn && locId == DowBoard.RAXXON && state.settings.hasModule(DowModule.RAXXON) &&
        selectedDieValue != null && state.raxxon?.currentExperimentId != null
    val canScavenge = isMyTurn && !isAtColony && state.scavengerDeck.isNotEmpty() && selectedDieValue != null

    val rivalSurvivorsHere = if (viewer != null && surv != null) {
        state.survivorsAt(locId).filter { (owner, target) ->
            owner.id != viewer.id && !target.isDead
        }
    } else {
        emptyList()
    }

    // Combat & Fortification Grid
    item(key = "actions_combat_grid") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                DowDockActionTile(
                    icon = Icons.Default.Gavel,
                    title = strings.attack,
                    subtitle = if (survDef != null) "${strings.digit(survDef.attack)}+ · ${strings.digit(zombiesHere)}Z" else "—",
                    accent = p.BiohazardCrimson,
                    enabled = canAttack,
                    onClick = onAttackZombie,
                    testTag = "dow_dock_action_attack",
                    modifier = Modifier.weight(1f),
                )
                DowDockActionTile(
                    icon = Icons.Default.Security,
                    title = strings.barricade,
                    subtitle = if (isAtColony) strings.doorLabel(selectedColonyGate) else strings.t("Any die", "هر تاس"),
                    accent = p.BarricadeTimber,
                    enabled = canBarricade,
                    onClick = { onBarricade(if (isAtColony) selectedColonyGate else -1) },
                    testTag = "dow_dock_action_barricade",
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Colony Gate Selector (when standing at Colony)
        if (isAtColony) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.FrostTableSlate.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, p.FrostTableBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = strings.t("Target Colony Gate", "در هدف کلنی"),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.GlacierIce,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            for (gate in 0..5) {
                                val z = state.colony.entranceZombies.getOrElse(gate) { 0 }
                                val isChosen = gate == selectedColonyGate
                                Surface(
                                    onClick = { onSelectColonyGate(gate) },
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (isChosen) BurnishedGold.copy(alpha = 0.28f) else p.FrostTableNight,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isChosen -> BurnishedGoldBright
                                            z >= 3 -> p.BiohazardCrimson
                                            else -> p.FrostTableBorder
                                        },
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("dow_dock_gate_$gate"),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${strings.doorCode(gate)}\n${strings.digit(z)}Z",
                                            fontSize = 8.sp,
                                            lineHeight = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = p.SnowdriftPaper,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Search & Noise Card (when at a searchable outer location)
        if (!isAtColony && locDef?.searchable == true) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.FrostTableSlate.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${strings.search} (${strings.digit(survDef?.search ?: 3)}+ · ${strings.digit(deckCount)} ${strings.deck})",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                color = BurnishedGoldBright,
                            )
                            Text(
                                text = "${strings.noise} ${strings.digit(locState?.noise ?: 0)}/3",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.NoiseAmber,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.t(
                                    "Reveal 1 card, then choose whether to make noise for more.",
                                    "۱ کارت رو شود، سپس انتخاب کنید برای کارت بیشتر سر و صدا ایجاد کنید.",
                                ),
                                fontSize = 8.5.sp,
                                color = p.GlacierIce,
                                modifier = Modifier.weight(1f),
                            )
                            Button(
                                onClick = onSearch,
                                enabled = canSearch,
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BurnishedGold,
                                    contentColor = p.WeatheredInk,
                                ),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("dow_dock_action_search"),
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(strings.search, fontSize = 10.5.sp, fontWeight = FontWeight.Black)
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            OutlinedButton(
                                onClick = onRepeatSearch,
                                enabled = isMyTurn && deckCount > 0 && survDef != null,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dow_dock_action_repeat_search"),
                            ) {
                                Text(strings.t("Repeat +1 Noise", "جست‌وجوی مجدد"), fontSize = 9.sp, color = p.SnowdriftPaper, maxLines = 1)
                            }
                            if (state.scavengerDeck.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = onDrawScavengerGear,
                                    enabled = canScavenge,
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("dow_dock_action_scavenge"),
                                ) {
                                    Text(strings.t("Scavenge Gear", "تجهیزات غنیمتی"), fontSize = 9.sp, color = BurnishedGoldBright, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Utility Actions: Clean Waste, Attract, Improvement, Raxxon, Bandit, Exile
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                if (isAtColony) {
                    DowDockActionTile(
                        icon = Icons.Default.CleaningServices,
                        title = strings.cleanWaste,
                        subtitle = "${strings.digit(state.colony.waste.size)}/10",
                        accent = p.WasteMoss,
                        enabled = canCleanWaste,
                        onClick = onCleanWaste,
                        testTag = "dow_dock_action_clean_waste",
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    DowDockActionTile(
                        icon = Icons.Default.Campaign,
                        title = strings.attract,
                        subtitle = strings.t("Lure from Colony", "جذب از کلنی"),
                        accent = p.NoiseAmber,
                        enabled = canAttract,
                        onClick = { onAttract(DowBoard.COLONY_ID) },
                        testTag = "dow_dock_action_attract",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (canBuildImprovement || (isAtColony && state.settings.hasModule(DowModule.IMPROVEMENTS))) {
                    DowDockActionTile(
                        icon = Icons.Default.Build,
                        title = strings.buildImprovement,
                        subtitle = strings.t("Colony Upgrade", "ارتقای کلنی"),
                        accent = BurnishedGold,
                        enabled = canBuildImprovement,
                        onClick = onBuildImprovement,
                        testTag = "dow_dock_action_improvement",
                        modifier = Modifier.weight(1f),
                    )
                } else if (locId == DowBoard.RAXXON && state.settings.hasModule(DowModule.RAXXON)) {
                    DowDockActionTile(
                        icon = Icons.Default.Science,
                        title = strings.containRaxxon,
                        subtitle = strings.t("Lab Code", "کد آزمایشگاه"),
                        accent = p.ExilePurple,
                        enabled = canContainRaxxon,
                        onClick = onContainRaxxon,
                        testTag = "dow_dock_action_raxxon",
                        modifier = Modifier.weight(1f),
                    )
                } else if (state.isBetrayalEnabled()) {
                    DowDockActionTile(
                        icon = Icons.Default.Warning,
                        title = strings.voteToExile,
                        subtitle = strings.t("Exile Council", "شورای تبعید"),
                        accent = p.ExilePurple,
                        enabled = isMyTurn && viewer?.votedThisTurn == false,
                        onClick = onOpenExileCouncil,
                        testTag = "dow_dock_action_exile",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Bandit & Rival Survivor Combat (shown only when enemies are present at location)
        if (banditsHere > 0 || rivalSurvivorsHere.isNotEmpty()) {
            item {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    if (banditsHere > 0) {
                        Button(
                            onClick = onAttackBandit,
                            enabled = isMyTurn && survDef != null && selectedDieValue != null && selectedDieValue >= survDef.attack,
                            colors = ButtonDefaults.buttonColors(containerColor = p.StarvationRust),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp).testTag("dow_dock_action_attack_bandit"),
                        ) {
                            Text("${strings.attackBandit} (${strings.digit(banditsHere)})", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    rivalSurvivorsHere.forEach { (owner, target) ->
                        val tDef = state.survivorCard(target.cardId)
                        val tName = tDef?.let { if (strings.isPersian) it.nameFa else it.name } ?: target.cardId
                        OutlinedButton(
                            onClick = { onAttackSurvivor(owner.id, target.instanceId) },
                            enabled = isMyTurn && survDef != null && selectedDieValue != null && selectedDieValue >= survDef.attack,
                            border = BorderStroke(1.dp, p.BetrayerCrimson),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text("${strings.attack} $tName", fontSize = 9.5.sp, color = p.SnowdriftPaper)
                        }
                    }
                }
            }
        }

        // Quick Travel Destinations list (also supports tapping glowing nodes right on the map!)
        if (canMove) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = p.FrostTableSlate.copy(alpha = 0.82f),
                    border = BorderStroke(0.9.dp, p.GlacierIce.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.AutoMirrored.Filled.DirectionsWalk, contentDescription = null, tint = p.GlacierIce, modifier = Modifier.size(13.dp))
                            Text(
                                text = strings.t("Quick Move (or tap any lit map site)", "حرکت سریع (یا لمس مکان روی نقشه)"),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = p.GlacierIce,
                            )
                        }
                        val destinations = buildList {
                            if (locId != DowBoard.COLONY_ID) add(DowBoard.COLONY_ID)
                            state.locations.keys.forEach { id ->
                                if (id != locId && (id != DowBoard.LONE_WOLF_DEN || viewer?.isLoneWolf == true) && !DowEngine.destinationIsFull(state, id)) {
                                    add(id)
                                }
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            destinations.forEach { destId ->
                                Surface(
                                    onClick = { onMoveSelected(destId, null) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = p.GlacierIceDeep.copy(alpha = 0.5f),
                                    border = BorderStroke(0.9.dp, p.GlacierIce.copy(alpha = 0.75f)),
                                    modifier = Modifier.testTag("dow_dock_move_$destId"),
                                ) {
                                    Text(
                                        text = DowBoard.nameFor(destId, strings.isPersian),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = p.SnowdriftPaper,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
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
private fun DowDockActionTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val p = DeadOfWinterPalette
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = if (enabled) accent.copy(alpha = 0.22f) else p.FrostTableSlate.copy(alpha = 0.45f),
        border = BorderStroke(
            width = if (enabled) 1.2.dp else 0.8.dp,
            color = if (enabled) accent else p.FrostTableBorder.copy(alpha = 0.45f),
        ),
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) accent else p.GlacierIce.copy(alpha = 0.35f),
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = title,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = if (enabled) p.SnowdriftPaper else p.GlacierIce.copy(alpha = 0.45f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = subtitle,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) p.GlacierIce else p.GlacierIce.copy(alpha = 0.35f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private fun LazyListScope.dowDockHandItems(
    state: DowGameState,
    viewer: DowPlayerState?,
    sameLocationAllies: List<Pair<DowPlayerState, DowSurvivorState>>,
    selectedCardIds: List<String>,
    isMyTurn: Boolean,
    strings: DowStrings,
    onOpenCardSheet: (String) -> Unit,
    onToggleCard: (String) -> Unit,
    onAddSelectedToCrisis: () -> Unit,
    onHandOff: (String, String, String) -> Unit,
    onRequestCard: (String) -> Unit,
) {
    val p = DeadOfWinterPalette
    val hand = viewer?.hand.orEmpty()
    val crisis = state.currentCrisis()

    if (selectedCardIds.isNotEmpty() && isMyTurn) {
        item(key = "hand_contribute_selected") {
            Button(
                onClick = onAddSelectedToCrisis,
                colors = ButtonDefaults.buttonColors(containerColor = p.CrisisHeaderCrimson),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("dow_dock_contribute_selected_btn"),
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${strings.addToCrisis} (${strings.digit(selectedCardIds.size)})",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Black,
                    color = IvoryCardSurface,
                )
            }
        }
    }

    if (sameLocationAllies.isNotEmpty() && isMyTurn && viewer?.requestedThisTurn == false) {
        item(key = "hand_request_allies") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                sameLocationAllies.take(2).forEach { (ally, _) ->
                    OutlinedButton(
                        onClick = { onRequestCard(ally.id) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        border = BorderStroke(1.dp, p.GlacierIce.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("dow_dock_request_${ally.id}"),
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = p.GlacierIce, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${strings.t("Ask", "درخواست")} ${ally.name}",
                            fontSize = 9.sp,
                            color = p.SnowdriftPaper,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }

    if (hand.isEmpty()) {
        item(key = "hand_empty") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.t("Hand is empty — search outer locations.", "دست خالی است — مکان‌های بیرونی را جست‌وجو کنید."),
                    fontSize = 10.5.sp,
                    color = p.GlacierIce,
                )
            }
        }
    } else {
        items(hand, key = { "hand_$it" }) { itemId ->
            val def = DowContent.itemById(itemId)
            val itemName = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: itemId
            val primarySym = def?.symbols?.firstOrNull()
            val symColor = primarySym?.let(::dowSymbolColor) ?: p.SymbolJunk
            val matchesCrisis = crisis != null && def?.symbols?.any { it in crisis.preventSymbols } == true
            val isSelectedForCrisis = itemId in selectedCardIds

            Surface(
                onClick = { onOpenCardSheet(itemId) },
                shape = RoundedCornerShape(10.dp),
                color = if (isSelectedForCrisis) p.CrisisHeaderCrimson.copy(alpha = 0.28f) else p.FrostTableSlate.copy(alpha = 0.88f),
                border = BorderStroke(
                    width = if (isSelectedForCrisis || matchesCrisis) 1.3.dp else 0.9.dp,
                    color = when {
                        isSelectedForCrisis -> BurnishedGoldBright
                        matchesCrisis -> p.MoraleSafeJade
                        else -> symColor.copy(alpha = 0.65f)
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dow_dock_hand_card_$itemId"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = symColor.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, symColor),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = primarySym?.let(::dowSymbolIcon) ?: Icons.Default.Style,
                                contentDescription = null,
                                tint = symColor,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = itemName,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = p.SnowdriftPaper,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (matchesCrisis) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = p.MoraleSafeJade.copy(alpha = 0.25f),
                                    border = BorderStroke(0.7.dp, p.MoraleSafeJade),
                                ) {
                                    Text(
                                        text = strings.crisis,
                                        fontSize = 7.5.sp,
                                        fontWeight = FontWeight.Black,
                                        color = p.MoraleSafeJade,
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = def?.let { if (strings.isPersian) it.textFa else it.text }.orEmpty(),
                            fontSize = 8.5.sp,
                            color = p.GlacierIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (isMyTurn && crisis != null) {
                        IconButton(
                            onClick = { onToggleCard(itemId) },
                            modifier = Modifier.testTag("dow_dock_select_crisis_$itemId"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = strings.addToCrisis,
                                tint = if (isSelectedForCrisis) BurnishedGoldBright else p.FrostTableBorder,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
