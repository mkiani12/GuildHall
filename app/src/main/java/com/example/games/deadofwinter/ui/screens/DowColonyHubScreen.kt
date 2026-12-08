package com.example.games.deadofwinter.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowPanicDeck
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowLocationState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayEffect
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings
import com.example.games.deadofwinter.ui.components.DowAnimatedNoiseBadge
import com.example.games.deadofwinter.ui.components.DowClinkingTokenTray
import com.example.games.deadofwinter.ui.components.DowColonyActivityLogCard
import com.example.games.deadofwinter.ui.components.DowColonyLocationSearchCard
import com.example.games.deadofwinter.ui.components.DowColonyRoundEventTracker
import com.example.games.deadofwinter.ui.components.DowColonySurvivorInjuryCard
import com.example.games.deadofwinter.ui.components.DowCrossroadsDeckDockButton
import com.example.games.deadofwinter.ui.components.DowEntranceSocketRow
import com.example.games.deadofwinter.ui.components.DowFoodPhaseHubCard
import com.example.games.deadofwinter.ui.components.DowHoverableSurvivorChip
import com.example.games.deadofwinter.ui.components.DowImprovementsWorkshopCard
import com.example.games.deadofwinter.ui.components.DowLoneWolfDenCard
import com.example.games.deadofwinter.ui.components.DowPhysicalTokenKind
import com.example.games.deadofwinter.ui.components.DowRaxxonContainmentCard
import com.example.games.deadofwinter.ui.components.DowSurvivorAbilityTooltipCard
import com.example.games.deadofwinter.ui.components.dowLocationArtworkRes
import com.example.games.deadofwinter.ui.components.dowSymbolColor
import com.example.games.deadofwinter.ui.components.dowSymbolIcon
import com.example.games.deadofwinter.ui.components.dowSymbolLabel
import kotlin.math.ceil

/**
 * Main Colony Hub Screen for Dead of Winter:
 * - Incorporates custom painterly Colony tabletop artwork (`img_dow_colony_board.jpg`) and
 *   illustrated Outer Location scout cards inside GuildHall's unified Light/Dark theme.
 * - Features physical clinking entrance/exit animations for Food, Fuel, and Noise tokens,
 *   hoverable & tap-to-reveal Survivor Ability Tooltips, targeted Colony Door (01–06) fortification,
 *   Colony Improvements Workshop, Raxxon Containment Lock, and Lone Wolf Den tracking.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowColonyHubScreen(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieIndex: Int,
    selectedDieValue: Int?,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    onInspectLocation: (String) -> Unit,
    onOpenOuterLocations: () -> Unit,
    onOpenCrossroadsDrawer: () -> Unit,
    onOpenCrisisTab: () -> Unit,
    onCleanWaste: () -> Unit,
    onBarricadeColony: (Int) -> Unit,
    onAttackColonyZombie: () -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onUseAbility: (String) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onEndTurn: () -> Unit = {},
    onResolveColonyPhase: () -> Unit = {},
    onOpenExileCouncil: () -> Unit = {},
    onToggleRest: (String) -> Unit = {},
    onOpenPanicDeck: () -> Unit = {},
    onPlayFoodCard: (String) -> Unit = {},
    onSearchAtLocation: (String, Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val colony = state.colony
    val colonySurvivors = state.survivorsAt(DowBoard.COLONY_ID)
    val mainEval = remember(state) { DowEngine.evaluateMainObjective(state) }
    val activeOuterLocations = remember(state.settings) { DowBoard.locationsFor(state.settings) }

    val mouthsAtColony = colonySurvivors.size + colony.inCareCount()
    val foodNeeded = ceil(mouthsAtColony / 2.0).toInt().coerceAtLeast(1)
    val totalColonyZombies = colony.entranceZombies.sum()
    val totalColonyBarricades = colony.entranceBarricades.sum()
    val selectedAtColony = selectedSurvivor != null && !selectedSurvivor.isDead && selectedSurvivor.locationId == DowBoard.COLONY_ID
    val hasSelectedDie = selectedDieValue != null

    // Track Fuel cards in hand & aggregate Colony + Outskirts Noise tokens for clinking token trays & Panic trigger
    val fuelReserves = remember(viewer?.hand) {
        viewer?.hand.orEmpty().count { id ->
            DowContent.itemById(id)?.playEffect == DowPlayEffect.FUEL_MOVE
        }
    }
    val totalOutskirtsNoise = remember(state.colony.noise, state.locations) {
        DowPanicDeck.totalNoise(state)
    }
    val panicTriggered = state.activePanic != null || totalOutskirtsNoise >= DowPanicDeck.NOISE_THRESHOLD
    val canBoostDieWithFood = isMyTurn &&
        colony.food > 0 &&
        selectedDieIndex >= 0 &&
        selectedDieValue != null &&
        selectedDieValue < 6

    // Hover + Tap state for Survivor Ability Tooltips
    var tappedTooltipSurvivorId by remember { mutableStateOf<String?>(null) }
    var hoveredTooltipSurvivorId by remember { mutableStateOf<String?>(null) }
    val activeTooltipSurvivorId = hoveredTooltipSurvivorId ?: tappedTooltipSurvivorId

    // Optional specific Colony Entrance Door target (-1 = auto, 0..5 = Door 01..06)
    var selectedDoorIndex by remember { mutableIntStateOf(-1) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 8.dp)
            .testTag("dow_colony_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // 1. CUSTOM TABLETOP COLONY ARTWORK HERO + SCENARIO + PHYSICAL MORALE & ROUND TRACKERS
        item(key = "colony_hero_board") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(20.dp))
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("dow_colony_hero_surface"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.6.dp, BurnishedGold.copy(alpha = 0.8f)),
            ) {
                Column {
                    // Painterly Overhead Colony Artwork Banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clickable {
                                haptics.cardTap()
                                onInspectLocation(DowBoard.COLONY_ID)
                            }
                            .testTag("dow_colony_board_card"),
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
                                            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.78f),
                                            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.18f),
                                            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.92f),
                                        ),
                                    ),
                                ),
                        )
                        GildedCornerOrnamentCanvas(
                            modifier = Modifier.matchParentSize(),
                            color = BurnishedGoldBright.copy(alpha = 0.5f),
                            inset = 10.dp,
                            armLength = 12.dp,
                        )

                        // Top Scenario Title + Round Countdown Pips
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopStart)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Shield,
                                        contentDescription = strings.colony,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "${strings.colony.uppercase()} · ${if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn}",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = IvoryCardSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
                                    border = BorderStroke(1.dp, BurnishedGoldBright),
                                ) {
                                    Text(
                                        text = "${strings.objective} ${strings.ratio(mainEval.progress, mainEval.target)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = BurnishedGoldBright,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }

                            // Physical Round Countdown Track
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dow_colony_round_track"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.HourglassTop,
                                    contentDescription = strings.round,
                                    tint = DeadOfWinterPalette.GlacierIce,
                                    modifier = Modifier.size(14.dp),
                                )
                                val roundsTotal = state.maxRounds.coerceAtLeast(1)
                                for (r in 1..roundsTotal) {
                                    val isCurrent = r == state.round
                                    val isPast = r < state.round
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(if (isCurrent) 20.dp else 16.dp)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                when {
                                                    isCurrent -> BurnishedGoldBright
                                                    isPast -> DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.72f)
                                                    else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.65f)
                                                },
                                            )
                                            .border(
                                                width = if (isCurrent) 1.4.dp else 0.7.dp,
                                                color = if (isCurrent) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.FrostTableBorder,
                                                shape = RoundedCornerShape(5.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = strings.digit(r),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.sp,
                                                fontWeight = if (isCurrent) FontWeight.Black else FontWeight.SemiBold,
                                            ),
                                            color = if (isCurrent) DeadOfWinterPalette.WeatheredInk else DeadOfWinterPalette.SnowdriftPaper,
                                        )
                                    }
                                }
                            }
                        }

                        // Bottom Physical Morale Track (10 -> 0)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomStart)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${strings.moraleRail.uppercase()} (${strings.digit(colony.morale)} / ${strings.digit(10)})",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.6.sp,
                                    ),
                                    color = if (colony.morale <= 2) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.SnowdriftPaper,
                                )
                                Text(
                                    text = when (state.phaseEnum()) {
                                        DowPhase.COLONY_PHASE -> strings.colonyPhase
                                        DowPhase.GAME_OVER -> strings.gameOver
                                        DowPhase.PLAYER_TURNS -> strings.sixDoorsOneStove
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = DeadOfWinterPalette.GlacierIce,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dow_colony_morale_track"),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = strings.morale,
                                    tint = if (colony.morale <= 2) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.MoraleHeart,
                                    modifier = Modifier.size(15.dp),
                                )
                                for (pip in 10 downTo 0) {
                                    val active = pip == colony.morale
                                    val filled = pip <= colony.morale
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(if (active) 24.dp else 18.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                when {
                                                    active -> BurnishedGoldBright
                                                    pip == 0 -> DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.85f)
                                                    filled -> DeadOfWinterPalette.MoraleHeart.copy(alpha = 0.60f)
                                                    else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.65f)
                                                },
                                            )
                                            .border(
                                                width = if (active) 1.6.dp else 0.7.dp,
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
                    }

                    // 2. PHYSICAL CLINKING COLONY RESOURCE TRACKER (FOOD, FUEL, NOISE, CARE CORNER, WASTE)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                            .testTag("dow_colony_resource_tracker"),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Clinking Food Supply Bowl & +1 Die Boost Action
                            DowClinkingTokenTray(
                                kind = DowPhysicalTokenKind.FOOD,
                                count = colony.food,
                                title = strings.pantry.uppercase(),
                                subtitle = if (colony.starvation > 0) {
                                    "${strings.needsFood(foodNeeded)} · ${strings.starvationCount(colony.starvation)}"
                                } else {
                                    strings.needsFood(foodNeeded)
                                },
                                strings = strings,
                                accentOverride = if (colony.food < foodNeeded || colony.starvation > 0) {
                                    DeadOfWinterPalette.StarvationRust
                                } else {
                                    DeadOfWinterPalette.SymbolFood
                                },
                                actionLabel = if (isMyTurn && colony.food > 0) {
                                    strings.t("Spend 1 (+1 Die)", "خرج ۱ (+۱ تاس)")
                                } else null,
                                actionEnabled = canBoostDieWithFood,
                                actionTestTag = "dow_hub_spend_food_btn",
                                onActionClick = { onSpendFood(1, selectedDieIndex) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dow_resource_food_card"),
                            )

                            // Clinking Fuel Reserves (Safe Move Fuel Cards in Hand)
                            DowClinkingTokenTray(
                                kind = DowPhysicalTokenKind.FUEL,
                                count = fuelReserves,
                                title = strings.t("FUEL SUPPLY", "ذخیره سوخت"),
                                subtitle = strings.t("Safe moves ready", "سفر بی‌خطر آماده"),
                                strings = strings,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dow_resource_fuel_card"),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            // Clinking Noise Tokens Tracker & Panic Deck Trigger (Threshold: 4)
                            DowClinkingTokenTray(
                                kind = DowPhysicalTokenKind.NOISE,
                                count = totalOutskirtsNoise,
                                title = strings.noise.uppercase(),
                                subtitle = if (panicTriggered) {
                                    strings.t(
                                        "PANIC TRIGGERED (${strings.ratio(totalOutskirtsNoise, DowPanicDeck.NOISE_THRESHOLD)})",
                                        "وحشت فعال شد (${strings.ratio(totalOutskirtsNoise, DowPanicDeck.NOISE_THRESHOLD)})",
                                    )
                                } else {
                                    strings.t(
                                        "Panic at ${strings.digit(DowPanicDeck.NOISE_THRESHOLD)} (${strings.ratio(totalOutskirtsNoise, DowPanicDeck.NOISE_THRESHOLD)})",
                                        "وحشت در ${strings.digit(DowPanicDeck.NOISE_THRESHOLD)} (${strings.ratio(totalOutskirtsNoise, DowPanicDeck.NOISE_THRESHOLD)})",
                                    )
                                },
                                strings = strings,
                                accentOverride = if (panicTriggered) DeadOfWinterPalette.BiohazardCrimson else null,
                                actionLabel = if (panicTriggered) {
                                    strings.t("Draw Panic!", "کارت وحشت!")
                                } else {
                                    strings.t("Panic Deck", "دسته وحشت")
                                },
                                actionEnabled = true,
                                actionTestTag = "dow_hub_open_panic_btn",
                                onActionClick = onOpenPanicDeck,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dow_resource_noise_card"),
                            )

                            // Care Corner (Named Helpless Survivors)
                            ColonyCareCard(
                                title = strings.careCorner.uppercase(),
                                value = strings.digit(colony.inCareCount()),
                                subtitle = "${strings.t("Mouths", "تعداد کل")}: ${strings.digit(mouthsAtColony)}",
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dow_resource_care_card"),
                            )
                        }

                        // Physical 10-Step Waste Pile Gauge
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dow_resource_waste_card"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(
                                width = 1.2.dp,
                                color = if (colony.waste.size >= 8) {
                                    DeadOfWinterPalette.BiohazardCrimson
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = strings.wasteHeap,
                                            tint = if (colony.waste.size >= 8) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.WasteMoss,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${strings.wasteHeap.uppercase()} · ${strings.ratio(colony.waste.size, 10)}",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                    if (isMyTurn && selectedAtColony && colony.waste.isNotEmpty()) {
                                        OutlinedButton(
                                            onClick = {
                                                haptics.milestoneConfirm()
                                                onCleanWaste()
                                            },
                                            enabled = hasSelectedDie,
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .defaultMinSize(minHeight = 36.dp)
                                                .testTag("dow_hub_clean_waste_btn"),
                                        ) {
                                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.cleanWaste, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }

                                // 10 segmented waste slots
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    for (slot in 1..10) {
                                        val filled = slot <= colony.waste.size
                                        val dangerZone = slot >= 8
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(
                                                    when {
                                                        filled && dangerZone -> DeadOfWinterPalette.BiohazardCrimson
                                                        filled -> DeadOfWinterPalette.WasteMoss
                                                        else -> MaterialTheme.colorScheme.surface
                                                    },
                                                )
                                                .border(
                                                    width = 0.7.dp,
                                                    color = if (dangerZone) {
                                                        DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.55f)
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant
                                                    },
                                                    shape = RoundedCornerShape(3.dp),
                                                ),
                                        )
                                    }
                                }
                            }
                        }

                        // Active Crisis Slot + Wax-Sealed Crossroads Deck Drawer Dock
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val crisis = state.currentCrisis()
                            val contributed = state.crisisContributions.sumOf { it.itemIds.size }
                            val required = state.livingPlayers().count { !it.isExiled }.coerceAtLeast(1)

                            if (crisis != null) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable {
                                            haptics.cardTap()
                                            onOpenCrisisTab()
                                        }
                                        .testTag("dow_colony_crisis_slot"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = DeadOfWinterPalette.CrisisHeaderCrimson,
                                    border = BorderStroke(1.4.dp, BurnishedGoldBright),
                                    shadowElevation = 4.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Warning,
                                            contentDescription = strings.crisis,
                                            tint = BurnishedGoldBright,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (strings.isPersian) crisis.titleFa else crisis.titleEn,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                                color = DeadOfWinterPalette.SnowdriftPaper,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    text = strings.ratio(contributed, required),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                    color = BurnishedGoldBright,
                                                )
                                                crisis.preventSymbols.take(2).forEach { sym ->
                                                    Icon(
                                                        imageVector = dowSymbolIcon(sym),
                                                        contentDescription = dowSymbolLabel(sym, strings),
                                                        tint = dowSymbolColor(sym),
                                                        modifier = Modifier.size(12.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            DowCrossroadsDeckDockButton(
                                state = state,
                                strings = strings,
                                onClick = onOpenCrossroadsDrawer,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }

        // 2. ROUND-BASED EVENT & TURN-FLOW TRACKER + IMPENDING MORALE = 0 END-OF-GAME TRIGGER
        item(key = "colony_round_event_tracker") {
            DowColonyRoundEventTracker(
                state = state,
                viewerId = viewer?.id,
                isMyTurn = isMyTurn,
                strings = strings,
                onEndTurn = onEndTurn,
                onResolveColonyPhase = onResolveColonyPhase,
                onOpenExileCouncil = onOpenExileCouncil,
            )
        }

        // 2b. END-OF-ROUND FOOD PHASE LEDGER (1 FOOD PER 2 SURVIVORS + STARVATION WARNING)
        item(key = "colony_food_phase") {
            DowFoodPhaseHubCard(
                state = state,
                viewer = viewer,
                isMyTurn = isMyTurn,
                strings = strings,
                onAddFoodFromHand = onPlayFoodCard,
                onResolveColonyPhase = onResolveColonyPhase,
            )
        }

        // 3. SIX FORTIFIED COLONY ENTRANCES (DOORS 01..06) + HOVERABLE SURVIVOR ABILITY TOOLTIPS
        item(key = "colony_entrances") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("dow_colony_entrances_card"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.3.dp, BurnishedGold.copy(alpha = 0.55f)),
                shadowElevation = 4.dp,
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("6 COLONY ENTRANCES (DOORS 01–06)", "۶ ورودی کلنی (درهای ۰۱ تا ۰۶)"),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (selectedDoorIndex in 0..5) {
                                    "${strings.doorLabel(selectedDoorIndex)} ${strings.t("targeted", "انتخاب شد")} · ${strings.zombies}: ${strings.digit(totalColonyZombies)}"
                                } else {
                                    "${strings.zombies}: ${strings.digit(totalColonyZombies)} · ${strings.barricade}: ${strings.digit(totalColonyBarricades)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selectedDoorIndex in 0..5) BurnishedGold else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isMyTurn && selectedAtColony) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (totalColonyZombies > 0) {
                                    Button(
                                        onClick = {
                                            haptics.milestoneConfirm()
                                            onAttackColonyZombie()
                                        },
                                        enabled = hasSelectedDie,
                                        colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.BiohazardCrimson),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier
                                            .defaultMinSize(minHeight = 40.dp)
                                            .testTag("dow_hub_attack_colony_btn"),
                                    ) {
                                        Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(strings.attack, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                                OutlinedButton(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onBarricadeColony(selectedDoorIndex)
                                    },
                                    enabled = hasSelectedDie,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier
                                        .defaultMinSize(minHeight = 40.dp)
                                        .testTag("dow_hub_barricade_colony_btn"),
                                ) {
                                    Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (selectedDoorIndex in 0..5) {
                                            strings.barricadeDoorLabel(selectedDoorIndex)
                                        } else {
                                            strings.barricade
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                }
                            }
                        }
                    }

                    // 2 rows x 3 numbered entrance plates (tap to target door for Barricade!)
                    for (rowIdx in 0..1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (colIdx in 0..2) {
                                val entranceIdx = rowIdx * 3 + colIdx
                                val z = colony.entranceZombies.getOrElse(entranceIdx) { 0 }
                                val b = colony.entranceBarricades.getOrElse(entranceIdx) { 0 }
                                val danger = z >= 3
                                val targeted = selectedDoorIndex == entranceIdx
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptics.cardTap()
                                            selectedDoorIndex = if (selectedDoorIndex == entranceIdx) -1 else entranceIdx
                                        }
                                        .testTag("dow_colony_door_$entranceIdx"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        targeted -> BurnishedGold.copy(alpha = 0.18f)
                                        danger -> DeadOfWinterPalette.BiohazardDark.copy(alpha = 0.20f)
                                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    },
                                    border = BorderStroke(
                                        width = if (targeted || danger) 1.6.dp else 1.dp,
                                        color = when {
                                            targeted -> BurnishedGoldBright
                                            danger -> DeadOfWinterPalette.BiohazardCrimson
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        },
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = strings.doorLabel(entranceIdx),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                            if (danger) {
                                                Text(
                                                    text = "!",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                                    color = DeadOfWinterPalette.BiohazardCrimson,
                                                )
                                            }
                                        }
                                        DowEntranceSocketRow(zombies = z, barricades = b, capacity = 3)
                                    }
                                }
                            }
                        }
                    }

                    // Stationed Colony Survivors with Hoverable & Tap-to-Reveal Ability Tooltips
                    if (colonySurvivors.isNotEmpty()) {
                        BrassOrnamentDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${strings.t("STATIONED INSIDE COLONY", "بازماندگان داخل کلنی")} (${strings.digit(colonySurvivors.size)})",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = strings.t("Hover or tap for ability", "برای توانایی اشاره یا لمس کنید"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                color = BurnishedGold,
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            colonySurvivors.forEach { (owner, surv) ->
                                val def = state.survivorCard(surv.cardId) ?: return@forEach
                                DowHoverableSurvivorChip(
                                    survivor = surv,
                                    def = def,
                                    playerColorIndex = owner.colorIndex,
                                    selected = surv.instanceId == selectedSurvivor?.instanceId,
                                    tooltipExpanded = activeTooltipSurvivorId == surv.instanceId,
                                    strings = strings,
                                    onSelect = {
                                        if (owner.id == viewer?.id) {
                                            onSelectSurvivor(surv.instanceId)
                                        }
                                    },
                                    onHoverChanged = { hovered ->
                                        hoveredTooltipSurvivorId = if (hovered) surv.instanceId else {
                                            if (hoveredTooltipSurvivorId == surv.instanceId) null else hoveredTooltipSurvivorId
                                        }
                                    },
                                    onToggleTooltip = {
                                        tappedTooltipSurvivorId = if (tappedTooltipSurvivorId == surv.instanceId) {
                                            null
                                        } else {
                                            surv.instanceId
                                        }
                                    },
                                )
                            }
                        }

                        // Expandable Hover/Tap Survivor Ability Tooltip Card
                        val tooltipEntry = colonySurvivors.firstOrNull { (_, s) -> s.instanceId == activeTooltipSurvivorId }
                            ?: state.allSurvivors().firstOrNull { (_, s) -> !s.isDead && s.instanceId == activeTooltipSurvivorId }
                        AnimatedVisibility(
                            visible = tooltipEntry != null,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically(),
                        ) {
                            tooltipEntry?.let { (owner, surv) ->
                                val def = state.survivorCard(surv.cardId)
                                if (def != null) {
                                    val canTriggerAbility = isMyTurn &&
                                        owner.id == viewer?.id &&
                                        !def.passive &&
                                        !surv.abilityUsedThisRound &&
                                        def.abilityText.isNotBlank() &&
                                        (def.abilityCost == 0 || (selectedDieValue != null && selectedDieValue >= def.abilityCost))
                                    DowSurvivorAbilityTooltipCard(
                                        survivor = surv,
                                        def = def,
                                        ownerName = owner.name,
                                        playerColorIndex = owner.colorIndex,
                                        canUseAbilityNow = canTriggerAbility,
                                        strings = strings,
                                        onUseAbility = { onUseAbility(surv.instanceId) },
                                        onDismiss = {
                                            tappedTooltipSurvivorId = null
                                            hoveredTooltipSurvivorId = null
                                        },
                                    )
                                }
                            }
                        }
                    }

                    // Colony Hub Survivor Cards with Wound & Frostbite Tracker + Red-Tinted Parchment Overlays
                    val rosterSurvivors = remember(state.players) {
                        state.allSurvivors()
                            .filter { (_, s) -> !s.isDead }
                            .sortedWith(
                                compareByDescending<Pair<DowPlayerState, DowSurvivorState>> { it.second.totalWounds() }
                                    .thenByDescending { it.second.locationId == DowBoard.COLONY_ID },
                            )
                    }
                    if (rosterSurvivors.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = strings.t(
                                    "SURVIVOR WOUND & FROSTBITE CARDS",
                                    "کارت‌های زخم و سرمازدگی بازماندگان",
                                ),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val injuredCount = rosterSurvivors.count { (_, s) -> s.totalWounds() > 0 }
                            if (injuredCount > 0) {
                                Text(
                                    text = strings.t(
                                        "$injuredCount injured",
                                        "${strings.digit(injuredCount)} زخمی",
                                    ),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = DeadOfWinterPalette.BiohazardCrimson,
                                )
                            }
                        }
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                            modifier = Modifier.testTag("dow_colony_survivor_injury_strip"),
                        ) {
                            items(rosterSurvivors, key = { (_, s) -> s.instanceId }) { (owner, surv) ->
                                val def = state.survivorCard(surv.cardId) ?: return@items
                                DowColonySurvivorInjuryCard(
                                    survivor = surv,
                                    def = def,
                                    ownerName = owner.name,
                                    playerColorIndex = owner.colorIndex,
                                    selected = surv.instanceId == selectedSurvivor?.instanceId,
                                    strings = strings,
                                    onSelect = {
                                        if (owner.id == viewer?.id) {
                                            onSelectSurvivor(surv.instanceId)
                                        }
                                    },
                                    onInspectAbility = {
                                        tappedTooltipSurvivorId = if (tappedTooltipSurvivorId == surv.instanceId) {
                                            null
                                        } else {
                                            surv.instanceId
                                        }
                                    },
                                    canToggleRest = isMyTurn && owner.id == viewer?.id && surv.locationId == DowBoard.COLONY_ID,
                                    onToggleRest = if (owner.id == viewer?.id && surv.locationId == DowBoard.COLONY_ID) {
                                        { onToggleRest(surv.instanceId) }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }

                    val activeHelpless = colony.helplessPeople.filter { it.status == "IN_CARE" }
                    if (activeHelpless.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            activeHelpless.forEach { person ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.45f)),
                                ) {
                                    Text(
                                        text = if (strings.isPersian) person.nameFa else person.nameEn,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. EXPANSION MODULES: COLONY IMPROVEMENTS WORKSHOP, RAXXON LAB, LONE WOLF DEN
        if (state.colony.improvements.isNotEmpty()) {
            item(key = "colony_improvements") {
                DowImprovementsWorkshopCard(
                    state = state,
                    selectedSurvivor = selectedSurvivor,
                    isMyTurn = isMyTurn,
                    selectedDieValue = selectedDieValue,
                    strings = strings,
                    onBuildImprovement = onBuildImprovement,
                )
            }
        }

        state.raxxon?.let { raxxonState ->
            item(key = "colony_raxxon") {
                DowRaxxonContainmentCard(
                    raxxon = raxxonState,
                    selectedSurvivor = selectedSurvivor,
                    isMyTurn = isMyTurn,
                    selectedDieValue = selectedDieValue,
                    strings = strings,
                    onContainRaxxon = onContainRaxxon,
                    onInspectRaxxon = { onInspectLocation(DowBoard.RAXXON) },
                )
            }
        }

        state.loneWolf?.let { lw ->
            item(key = "colony_lone_wolf") {
                DowLoneWolfDenCard(
                    loneWolf = lw,
                    strings = strings,
                    onInspectDen = { onInspectLocation(DowBoard.LONE_WOLF_DEN) },
                )
            }
        }

        // 4b. LOCATION SEARCH CONSOLE & 6-SIDED NOISE DIE ROLL OUTCOME
        item(key = "colony_location_search") {
            DowColonyLocationSearchCard(
                state = state,
                viewer = viewer,
                selectedSurvivor = selectedSurvivor,
                isMyTurn = isMyTurn,
                selectedDieValue = selectedDieValue,
                strings = strings,
                onSearchAtLocation = onSearchAtLocation,
                onInspectLocation = onInspectLocation,
            )
        }

        // 5. OUTER LOCATIONS SCOUT STRIP (QUICK TRAVEL TO ALL ILLUSTRATED SITES)
        item(key = "colony_outskirts_strip") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = strings.t(
                            "OUTSKIRTS — ${activeOuterLocations.size} OUTER LOCATIONS",
                            "حاشیه شهر — ${strings.digit(activeOuterLocations.size)} مکان بیرونی",
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onOpenOuterLocations()
                        },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 40.dp)
                            .testTag("dow_hub_open_map_btn"),
                    ) {
                        Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.t("Full Map", "نقشه کامل"), style = MaterialTheme.typography.labelSmall)
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(activeOuterLocations, key = { it.id }) { locDef ->
                        val locState = state.locations[locDef.id] ?: DowLocationState(locDef.id)
                        val occupants = state.survivorsAt(locDef.id)
                        val locName = if (strings.isPersian) locDef.nameFa else locDef.nameEn
                        val dangerFull = locDef.zombieCapacity > 0 && locState.zombies >= locDef.zombieCapacity

                        Surface(
                            modifier = Modifier
                                .width(154.dp)
                                .shadow(3.dp, RoundedCornerShape(14.dp))
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    haptics.cardTap()
                                    onInspectLocation(locDef.id)
                                }
                                .testTag("dow_hub_scout_${locDef.id}"),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (dangerFull) 1.6.dp else 1.dp,
                                color = if (dangerFull) DeadOfWinterPalette.BiohazardCrimson else BurnishedGold.copy(alpha = 0.5f),
                            ),
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(66.dp),
                                ) {
                                    Image(
                                        painter = painterResource(dowLocationArtworkRes(locDef.id)),
                                        contentDescription = locName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = listOf(
                                                        Color.Transparent,
                                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.88f),
                                                    ),
                                                ),
                                            ),
                                    )
                                    if (locState.bandits > 0) {
                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp),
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
                                    Text(
                                        text = locName,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                    )
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    DowEntranceSocketRow(
                                        zombies = locState.zombies,
                                        barricades = locState.barricades,
                                        capacity = locDef.zombieCapacity.coerceAtLeast(1),
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        DowAnimatedNoiseBadge(noise = locState.noise, strings = strings)
                                        Text(
                                            text = strings.ratio(occupants.size, locDef.survivorCapacity),
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. SCROLLABLE PARCHMENT COLONY ACTIVITY LOG (6 LOCATIONS & MOVEMENTS)
        item(key = "colony_activity_log") {
            DowColonyActivityLogCard(
                state = state,
                viewerId = viewer?.id,
                strings = strings,
                onInspectLocation = onInspectLocation,
            )
        }

        item { Spacer(Modifier.height(6.dp)) }
    }
}

@Composable
private fun ColonyCareCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val accent = DeadOfWinterPalette.GlacierIceDeep
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
                    .border(1.dp, accent.copy(alpha = 0.65f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.4.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
