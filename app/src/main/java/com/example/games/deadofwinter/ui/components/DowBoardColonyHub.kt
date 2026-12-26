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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.audio.rememberBoardHaptics
import com.example.core.ui.AsyncDrawableImage
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowPanicDeck
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowModule
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Ground-up standalone Colony Fortification Hub placed at the center-top of the tabletop board.
 * Houses live animated tracks (Morale 10->0, Food, Waste, Helpless/Starvation, Noise/Panic),
 * Active Crisis wax-seal ledger, Expansion Workshop/Raxxon bar, all 6 interactive fortified
 * entrances (01..06), and animated survivor standees.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DowStandaloneColonyBoard(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieIndex: Int,
    selectedDieValue: Int?,
    isFocused: Boolean,
    botActionLabel: String?,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onTapColony: () -> Unit,
    onSelectSurvivor: (String) -> Unit,
    onOpenCrisis: () -> Unit,
    onOpenPanic: () -> Unit,
    onOpenStoryObjective: () -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onCleanWaste: () -> Unit,
    onBarricadeDoor: (Int) -> Unit,
    onBuildImprovement: () -> Unit,
    onContainRaxxon: () -> Unit,
    onMoveToColony: (String?) -> Unit,
    fuelCardId: String?,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val colonySurvivors = state.survivorsAt(DowBoard.COLONY_ID)
    val crisis = state.currentCrisis()
    val contributedCount = state.crisisContributions.sumOf { it.itemIds.size }
    val crisisNeeded = DowEngine.crisisNeeded(state)
    val totalNoise = DowPanicDeck.totalNoise(state)
    val spotlightAlpha = dowBoardSpotlightAlpha(isFocused, animationsEnabled)

    val selectedAtColony = selectedSurvivor != null && !selectedSurvivor.isDead &&
        selectedSurvivor.locationId == DowBoard.COLONY_ID
    val canBoostDieWithFood = isMyTurn && state.colony.food > 0 && selectedDieIndex >= 0 &&
        selectedDieValue != null && selectedDieValue in 1..5
    val canCleanWasteNow = isMyTurn && selectedAtColony && selectedDieValue != null &&
        state.colony.waste.isNotEmpty()
    val canBarricadeAtColony = isMyTurn && selectedAtColony && selectedDieValue != null
    val canTravelToColony = isMyTurn && selectedSurvivor != null && !selectedSurvivor.isDead &&
        selectedSurvivor.locationId != DowBoard.COLONY_ID && !selectedSurvivor.movedThisTurn

    val activePlayer = state.activePlayer()
    val turnLabel = when {
        state.phaseEnum() == DowPhase.COLONY_PHASE -> strings.colonyPhase
        activePlayer != null && activePlayer.id == viewer?.id -> strings.yourTurn
        activePlayer != null -> "${activePlayer.name} · ${strings.turn}"
        else -> strings.colony
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(if (isFocused) 12.dp else 7.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .clickable {
                haptics.cardTap()
                onTapColony()
            }
            .testTag("dow_colony_board_card"),
        shape = RoundedCornerShape(20.dp),
        color = DeadOfWinterPalette.FrostTableSlate,
        border = BorderStroke(
            width = if (isFocused) 2.6.dp else 1.6.dp,
            color = if (isFocused) {
                BurnishedGoldBright.copy(alpha = spotlightAlpha.coerceAtLeast(0.75f))
            } else {
                BurnishedGold.copy(alpha = 0.72f)
            },
        ),
    ) {
        Column {
            // 1. Illustrated Fortification Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
            ) {
                AsyncDrawableImage(
                    resId = R.drawable.img_dow_colony_board,
                    contentDescription = strings.colony,
                    contentScale = ContentScale.Crop,
                    placeholderColor = DeadOfWinterPalette.FrostTableNight,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.42f),
                                    DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.90f),
                                ),
                            ),
                        ),
                )

                // Top Row: Round Dial + Turn Pill + Main Objective button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter)
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
                    ) {
                        Text(
                            text = "${strings.round} ${strings.ratio(state.round, state.maxRounds)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                            ),
                            color = BurnishedGoldBright,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isMyTurn) ImperialJade.copy(alpha = 0.88f) else DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.82f),
                        border = BorderStroke(1.dp, IvoryCardSurface.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = turnLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                            ),
                            color = IvoryCardSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }

                    Spacer(Modifier.weight(1f))

                    // Tap to open Main Objective / Scenario Story
                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable {
                                haptics.cardTap()
                                onOpenStoryObjective()
                            }
                            .testTag("dow_board_story_btn"),
                        shape = RoundedCornerShape(999.dp),
                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.84f),
                        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.8f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = strings.objective,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = strings.objective,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                ),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                        }
                    }
                }

                // Bottom Overlay: Colony Title & Bot Action Callout
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = strings.colony.uppercase(),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                            ),
                            color = DeadOfWinterPalette.SnowdriftPaper,
                        )
                        Text(
                            text = strings.sixDoorsOneStove,
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.GlacierIce,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (!botActionLabel.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = BurnishedGoldBright,
                            border = BorderStroke(1.dp, DeadOfWinterPalette.FrostTableNight),
                        ) {
                            Text(
                                text = botActionLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Black,
                                    fontSize = 10.sp,
                                ),
                                color = DeadOfWinterPalette.WeatheredInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // 2. Colony Body: Morale Track + Interactive Instruments + Crisis + 6 Gates + Yard
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Animated 10->0 Morale Rail
                DowMoraleSlideTrack(
                    morale = state.colony.morale,
                    strings = strings,
                    animationsEnabled = animationsEnabled,
                )

                // Interactive Colony Instruments (2x2 clean grid)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    val foodRequired = kotlin.math.ceil((colonySurvivors.size + state.colony.helpless) / 2.0).toInt().coerceAtLeast(1)
                    DowBoardInstrumentChip(
                        icon = Icons.Default.Restaurant,
                        label = "${strings.food} (${strings.needs} ${strings.digit(foodRequired)})",
                        count = state.colony.food,
                        accent = DeadOfWinterPalette.SymbolFood,
                        danger = state.colony.food < foodRequired || state.colony.starvation > 0,
                        strings = strings,
                        animationsEnabled = animationsEnabled,
                        actionHint = if (canBoostDieWithFood) strings.t("Tap: +1 Die", "لمس: +۱ تاس") else null,
                        testTagName = "dow_board_food_chip",
                        onClick = {
                            if (canBoostDieWithFood) {
                                haptics.milestoneConfirm()
                                onSpendFood(1, selectedDieIndex)
                            } else {
                                haptics.cardTap()
                                onTapColony()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                    DowBoardInstrumentChip(
                        icon = if (canCleanWasteNow) Icons.Default.CleaningServices else Icons.Default.DeleteOutline,
                        label = strings.wasteHeap,
                        count = state.colony.waste.size,
                        accent = DeadOfWinterPalette.NoiseAmber,
                        danger = state.colony.waste.size >= 7,
                        strings = strings,
                        animationsEnabled = animationsEnabled,
                        actionHint = if (canCleanWasteNow) strings.t("Tap: Clean -3", "لمس: پاک‌سازی ۳-") else null,
                        testTagName = "dow_board_waste_chip",
                        onClick = {
                            if (canCleanWasteNow) {
                                haptics.milestoneConfirm()
                                onCleanWaste()
                            } else {
                                haptics.cardTap()
                                onTapColony()
                            }
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    DowBoardInstrumentChip(
                        icon = Icons.Default.Groups,
                        label = if (state.colony.starvation > 0) {
                            "${strings.inOurCare} · ${strings.starvation} ${strings.digit(state.colony.starvation)}"
                        } else {
                            strings.inOurCare
                        },
                        count = state.colony.helpless,
                        accent = DeadOfWinterPalette.GlacierIce,
                        danger = state.colony.starvation > 0,
                        strings = strings,
                        animationsEnabled = animationsEnabled,
                        testTagName = "dow_board_helpless_chip",
                        onClick = onTapColony,
                        modifier = Modifier.weight(1f),
                    )
                    DowBoardInstrumentChip(
                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                        label = strings.t("Noise / Panic", "سر و صدا / وحشت"),
                        count = totalNoise,
                        accent = DeadOfWinterPalette.NoiseAmber,
                        danger = state.activePanic != null || totalNoise >= 4,
                        strings = strings,
                        animationsEnabled = animationsEnabled,
                        actionHint = if (state.activePanic != null) strings.t("PANIC! Tap", "وحشت! لمس") else null,
                        testTagName = "dow_board_panic_chip",
                        onClick = {
                            haptics.cardTap()
                            onOpenPanic()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }

                // Active Crisis Parchment Ledger directly on the Colony Board
                if (crisis != null) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 52.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .clickable {
                                haptics.cardTap()
                                onOpenCrisis()
                            }
                            .testTag("dow_board_crisis_slot"),
                        shape = RoundedCornerShape(13.dp),
                        color = DeadOfWinterPalette.CrisisHeaderCrimson.copy(alpha = 0.24f),
                        border = BorderStroke(1.2.dp, DeadOfWinterPalette.CrisisHeaderCrimson.copy(alpha = 0.85f)),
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
                                modifier = Modifier.size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.crisis.uppercase()} · ${if (strings.isPersian) crisis.titleFa else crisis.titleEn}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = strings.t("Needs:", "نیاز:"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = DeadOfWinterPalette.GlacierIce,
                                    )
                                    crisis.preventSymbols.forEach { sym ->
                                        Icon(
                                            imageVector = dowSymbolIcon(sym),
                                            contentDescription = dowSymbolLabel(sym, strings),
                                            tint = dowSymbolColor(sym),
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                    Text(
                                        text = "· ${strings.t("Tap to contribute", "لمس برای کمک")}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = BurnishedGoldBright,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            DowAnimatedCrisisSeal(
                                contributedCount = contributedCount,
                                neededCount = crisisNeeded,
                                strings = strings,
                                animationsEnabled = animationsEnabled,
                            )
                        }
                    }
                }

                // Expansion Workshop & Raxxon Quick Bar (only when those modules are active)
                val showImprovements = state.settings.hasModule(DowModule.IMPROVEMENTS)
                val raxxonState = state.raxxon
                val showRaxxon = state.settings.hasModule(DowModule.RAXXON) && raxxonState != null
                if (showImprovements || showRaxxon) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        if (showImprovements) {
                            val builtCount = state.colony.improvements.size
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = isMyTurn && selectedAtColony && selectedDieValue != null) {
                                        haptics.milestoneConfirm()
                                        onBuildImprovement()
                                    }
                                    .testTag("dow_board_improvement_btn"),
                                shape = RoundedCornerShape(11.dp),
                                color = DeadOfWinterPalette.SymbolTool.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, DeadOfWinterPalette.SymbolTool.copy(alpha = 0.65f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Build,
                                        contentDescription = strings.workshop,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.workshop} (${strings.digit(builtCount)})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = strings.t("Build Improvement", "ساخت بهسازی"),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = DeadOfWinterPalette.GlacierIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                        if (showRaxxon) {
                            val specials = raxxonState!!.specialZombies
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(enabled = isMyTurn && selectedDieValue != null) {
                                        haptics.milestoneConfirm()
                                        onContainRaxxon()
                                    }
                                    .testTag("dow_board_raxxon_btn"),
                                shape = RoundedCornerShape(11.dp),
                                color = DeadOfWinterPalette.ExilePurple.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, DeadOfWinterPalette.ExilePurple.copy(alpha = 0.78f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Science,
                                        contentDescription = strings.containRaxxon,
                                        tint = DeadOfWinterPalette.FrostbiteCyan,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${strings.experiment} (${strings.digit(specials)})",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = DeadOfWinterPalette.SnowdriftPaper,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = strings.containRaxxon,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = DeadOfWinterPalette.GlacierIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 6 Fortified Colony Entrances (01..06) in 2x3 interactive perimeter grid
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = strings.t("FORTIFIED ENTRANCES (01–06)", "ورودی‌های مستحکم (۰۱ تا ۰۶)"),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                                fontSize = 10.sp,
                            ),
                            color = DeadOfWinterPalette.GlacierIce,
                        )
                        if (canBarricadeAtColony) {
                            Text(
                                text = strings.t("Tap shield to barricade", "سپر را برای سنگر لمس کنید"),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = BurnishedGoldBright,
                            )
                        }
                    }

                    for (row in 0 until 2) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            for (col in 0 until 3) {
                                val doorIdx = row * 3 + col
                                val zombies = state.colony.entranceZombies.getOrElse(doorIdx) { 0 }
                                val barricades = state.colony.entranceBarricades.getOrElse(doorIdx) { 0 }
                                val doorFull = zombies >= 3
                                val hasRoomForBarricade = (zombies + barricades) < 3
                                val doorCanBarricade = canBarricadeAtColony && hasRoomForBarricade

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 56.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            haptics.cardTap()
                                            onTapColony()
                                        }
                                        .testTag("dow_board_door_$doorIdx"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (doorFull) {
                                        DeadOfWinterPalette.BiohazardCrimson.copy(alpha = 0.24f)
                                    } else {
                                        DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.78f)
                                    },
                                    border = BorderStroke(
                                        width = if (doorFull) 1.5.dp else 1.dp,
                                        color = if (doorFull) {
                                            DeadOfWinterPalette.BiohazardCrimson
                                        } else {
                                            DeadOfWinterPalette.FrostTableBorder
                                        },
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = strings.doorCode(doorIdx),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Black,
                                                    fontSize = 10.sp,
                                                ),
                                                color = if (doorFull) DeadOfWinterPalette.BiohazardCrimson else BurnishedGoldBright,
                                            )
                                            if (doorCanBarricade) {
                                                Box(
                                                    modifier = Modifier
                                                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            haptics.milestoneConfirm()
                                                            onBarricadeDoor(doorIdx)
                                                        }
                                                        .testTag("dow_board_door_barricade_$doorIdx"),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(26.dp)
                                                            .clip(CircleShape)
                                                            .background(DeadOfWinterPalette.BarricadeTimber.copy(alpha = 0.9f))
                                                            .border(1.dp, BurnishedGoldBright, CircleShape),
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Shield,
                                                            contentDescription = strings.barricadeDoorLabel(doorIdx),
                                                            tint = IvoryCardSurface,
                                                            modifier = Modifier.size(13.dp),
                                                        )
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = when {
                                                        doorFull -> strings.full
                                                        barricades >= 3 -> strings.sealed
                                                        zombies > 0 -> strings.stirring
                                                        else -> strings.quiet
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                                                    color = if (doorFull) DeadOfWinterPalette.BiohazardCrimson else DeadOfWinterPalette.GlacierIce.copy(alpha = 0.72f),
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        DowAnimatedGateSockets(
                                            zombies = zombies,
                                            barricades = barricades,
                                            capacity = 3,
                                            animationsEnabled = animationsEnabled,
                                            slotSize = 16.dp,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Direct Travel-back-to-Colony ribbon when selected survivor is outside
                if (canTravelToColony) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.cardTap()
                                    onMoveToColony(null)
                                }
                                .testTag("dow_board_move_colony_btn"),
                            shape = RoundedCornerShape(10.dp),
                            color = DeadOfWinterPalette.GlacierIceDeep.copy(alpha = 0.34f),
                            border = BorderStroke(1.dp, DeadOfWinterPalette.GlacierIce.copy(alpha = 0.78f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.DirectionsWalk,
                                    contentDescription = strings.travelHere,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(15.dp),
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.t("Return to Colony (Exposure)", "بازگشت به کلنی (تاس خطر)"),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (fuelCardId != null) {
                            Surface(
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics.milestoneConfirm()
                                        onMoveToColony(fuelCardId)
                                    }
                                    .testTag("dow_board_move_colony_fuel_btn"),
                                shape = RoundedCornerShape(10.dp),
                                color = DeadOfWinterPalette.SymbolFuel.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, DeadOfWinterPalette.SymbolFuel),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalGasStation,
                                        contentDescription = strings.t("Quiet fuel move", "حرکت بی‌خطر با سوخت"),
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = strings.t("Fuel", "سوخت"),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = DeadOfWinterPalette.SnowdriftPaper,
                                    )
                                }
                            }
                        }
                    }
                }

                // Colony Yard Survivor Standees
                if (colonySurvivors.isNotEmpty()) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        colonySurvivors.forEach { (owner, surv) ->
                            val card = state.survivorCard(surv.cardId)
                            val sName = card?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                            DowAnimatedBoardStandee(
                                instanceId = surv.instanceId,
                                name = sName,
                                cardId = surv.cardId,
                                locationId = DowBoard.COLONY_ID,
                                playerColorIndex = owner.colorIndex,
                                wounds = surv.wounds,
                                frostbite = surv.frostbite,
                                isResting = surv.isResting,
                                selected = surv.instanceId == selectedSurvivor?.instanceId,
                                isLeader = surv.isLeader,
                                isMine = owner.id == viewer?.id,
                                animationsEnabled = animationsEnabled,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectSurvivor(surv.instanceId)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
