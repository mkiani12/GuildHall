package com.example.games.deadofwinter.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowDiceSystem
import com.example.games.deadofwinter.model.DowVariant
import com.example.games.deadofwinter.model.isAbilitySpent
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Compact translucent top-of-board survivor orbit & tabletop utility rail.
 * Replaces the bulky bottom SURVIVORS / HAND / OBJECTIVES / TABLE drawer tabs:
 * - Left: 1-tap portrait medallions for all of the viewer's living survivors (with location tag
 *   and quick info button to inspect full stats, ability, and equipped gear).
 * - Right: tactile brass tabletop buttons for Hand fan (with live card count), Objectives/Table,
 *   and Betrayer secret panel (when eligible).
 */
@Composable
fun DowBoardSurvivorOrbitStrip(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    canAccessBetrayer: Boolean,
    strings: DowStrings,
    onSelectSurvivor: (String) -> Unit,
    onInspectSurvivor: (String) -> Unit,
    onOpenHand: () -> Unit,
    onOpenObjectivesAndTable: () -> Unit,
    onOpenBetrayer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val living = viewer?.livingSurvivors().orEmpty()
    val handCount = viewer?.hand?.size ?: 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(16.dp))
            .testTag("dow_board_survivor_orbit"),
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.90f),
        border = BorderStroke(1.1.dp, BurnishedGold.copy(alpha = 0.52f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Left: scrollable living survivor portraits
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                living.forEach { surv ->
                    val def = state.survivorCard(surv.cardId)
                    val sName = def?.let { if (strings.isPersian) it.nameFa else it.name } ?: surv.cardId
                    val locShort = DowBoard.nameFor(surv.locationId, strings.isPersian).take(7)
                    val isSelected = surv.instanceId == selectedSurvivor?.instanceId

                    Surface(
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.cardTap()
                                if (isSelected) {
                                    onInspectSurvivor(surv.instanceId)
                                } else {
                                    onSelectSurvivor(surv.instanceId)
                                }
                            }
                            .testTag("dow_board_orbit_survivor_${surv.instanceId}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            BurnishedGoldBright.copy(alpha = 0.22f)
                        } else {
                            DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.72f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.7.dp else 1.dp,
                            color = when {
                                isSelected -> BurnishedGoldBright
                                surv.isAtDeathThreshold() -> DeadOfWinterPalette.BiohazardCrimson
                                else -> DeadOfWinterPalette.FrostTableBorder
                            },
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            DowSurvivorPortraitDisc(
                                cardId = surv.cardId,
                                displayName = sName,
                                playerColorIndex = viewer?.colorIndex ?: 0,
                                size = 32.dp,
                                selected = isSelected,
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = if (surv.isLeader) "★ ${sName.substringBefore(" ")}" else sName.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 10.sp,
                                    ),
                                    color = if (isSelected) BurnishedGoldBright else DeadOfWinterPalette.SnowdriftPaper,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = locShort,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                    color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.85f),
                                    maxLines = 1,
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = strings.inspectSurvivors,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Right: compact tabletop utility triggers (Hand Fan, Objectives/Table, Betrayer)
            DowBoardOrbitPillButton(
                icon = Icons.Default.Style,
                label = strings.hand,
                badgeText = strings.digit(handCount),
                accent = BurnishedGoldBright,
                testTag = "dow_board_open_hand_btn",
                onClick = {
                    haptics.cardTap()
                    onOpenHand()
                },
            )
            DowBoardOrbitPillButton(
                icon = Icons.Default.Flag,
                label = strings.t("Table", "میز"),
                badgeText = null,
                accent = DeadOfWinterPalette.GlacierIce,
                testTag = "dow_board_open_table_btn",
                onClick = {
                    haptics.cardTap()
                    onOpenObjectivesAndTable()
                },
            )
            if (canAccessBetrayer) {
                DowBoardOrbitPillButton(
                    icon = Icons.Default.VisibilityOff,
                    label = strings.betrayer,
                    badgeText = null,
                    accent = DeadOfWinterPalette.BetrayerCrimson,
                    testTag = "dow_board_open_betrayer_btn",
                    onClick = {
                        haptics.cardTap()
                        onOpenBetrayer()
                    },
                )
            }
        }
    }
}

@Composable
private fun DowBoardOrbitPillButton(
    icon: ImageVector,
    label: String,
    badgeText: String?,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.1.dp, accent.copy(alpha = 0.75f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(16.dp),
                )
                if (badgeText != null) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                        ),
                        color = DeadOfWinterPalette.SnowdriftPaper,
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = DeadOfWinterPalette.SnowdriftPaper,
                maxLines = 1,
            )
        }
    }
}

/**
 * Featherweight floating tabletop Action Dice & Contextual Action Capsule.
 * Replaces the heavy swipe-up Command Deck footer in Board Mode so 80%+ of the
 * board stays permanently unobstructed while every turn action remains 1 tap away.
 */
@Composable
fun DowBoardFloatingActionDock(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedDieIndex: Int,
    animationsEnabled: Boolean,
    strings: DowStrings,
    onSelectDie: (Int) -> Unit,
    onAttackZombie: () -> Unit,
    onAttackBandit: () -> Unit,
    onSearch: (Int) -> Unit,
    onBarricade: () -> Unit,
    onCleanWaste: () -> Unit,
    onSpendFood: (Int, Int) -> Unit,
    onUseAbility: (String) -> Unit,
    onToggleRest: (String) -> Unit,
    onDrawScavengerGear: (String) -> Unit,
    onInspectCurrentLocation: (String) -> Unit,
    onEndTurn: () -> Unit,
    onResolveColonyPhase: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val isColonyPhase = state.phaseEnum() == DowPhase.COLONY_PHASE
    val diceInstances = remember(viewer?.id, viewer?.unusedDice, viewer?.usedDice) {
        viewer?.let { DowDiceSystem.legacyDice(it) }.orEmpty()
    }
    val unusedDice = viewer?.unusedDice.orEmpty()
    val usedDice = viewer?.usedDice.orEmpty()
    val selectedDieVal = unusedDice.getOrNull(selectedDieIndex)

    val survDef = selectedSurvivor?.let { DowContent.survivorById(it.cardId) }
    val locId = selectedSurvivor?.locationId ?: DowBoard.COLONY_ID
    val atColony = locId == DowBoard.COLONY_ID
    val locState = state.locations[locId]
    val zombiesHere = if (atColony) state.colony.entranceZombies.sum() else (locState?.zombies ?: 0)
    val banditsHere = locState?.bandits ?: 0
    val deckCount = locState?.itemDeck?.size ?: 0
    val canBoostDie = isMyTurn && state.colony.food > 0 && selectedDieIndex >= 0 && selectedDieVal != null && selectedDieVal in 1..5
    var searchNoise by remember(locId, selectedSurvivor?.instanceId) { mutableIntStateOf(0) }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp)
            .guildNavBarSafePadding()
            .padding(bottom = 6.dp)
            .shadow(14.dp, RoundedCornerShape(22.dp))
            .testTag("dow_board_floating_dock"),
        shape = RoundedCornerShape(22.dp),
        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.93f),
        border = BorderStroke(
            width = 1.4.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    BurnishedGold.copy(alpha = 0.72f),
                    DeadOfWinterPalette.GlacierIce.copy(alpha = 0.65f),
                    BurnishedGoldBright.copy(alpha = 0.78f),
                ),
            ),
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // Row 1: Animated Tabletop Dice Cup + End Turn / Colony Phase Seal
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (unusedDice.isEmpty() && usedDice.isEmpty()) {
                        Text(
                            text = strings.t("No action dice", "تاس اقدامی ندارید"),
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.GlacierIce.copy(alpha = 0.72f),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    } else {
                        unusedDice.forEachIndexed { idx, face ->
                            val dieKey = "${state.round}_${viewer?.id}_u_${idx}_${diceInstances.getOrNull(idx)?.id ?: idx}"
                            DowAnimatedActionDie(
                                dieKey = dieKey,
                                value = face,
                                selected = idx == selectedDieIndex,
                                spent = false,
                                enabled = isMyTurn,
                                animationsEnabled = animationsEnabled,
                                testTagName = "dow_action_die_$idx",
                                dieSize = 40.dp,
                                onClick = {
                                    haptics.cardTap()
                                    onSelectDie(if (idx == selectedDieIndex) -1 else idx)
                                },
                            )
                        }
                        usedDice.forEachIndexed { idx, face ->
                            DowAnimatedActionDie(
                                dieKey = "${state.round}_${viewer?.id}_s_$idx",
                                value = face,
                                selected = false,
                                spent = true,
                                enabled = false,
                                animationsEnabled = animationsEnabled,
                                testTagName = "dow_action_die_spent_$idx",
                                dieSize = 36.dp,
                            )
                        }
                    }

                    if (canBoostDie) {
                        Surface(
                            modifier = Modifier
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.milestoneConfirm()
                                    onSpendFood(1, selectedDieIndex)
                                }
                                .testTag("dow_board_dock_spend_food_btn"),
                            shape = RoundedCornerShape(10.dp),
                            color = DeadOfWinterPalette.SymbolFood.copy(alpha = 0.24f),
                            border = BorderStroke(1.dp, DeadOfWinterPalette.SymbolFood),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Restaurant,
                                    contentDescription = strings.spendFood,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(13.dp),
                                )
                                Text(
                                    text = "+1",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                        }
                    }
                }

                // Primary Turn Finish / Colony Phase Resolve Seal
                val primaryEnabled = isColonyPhase || isMyTurn
                val primaryBg = when {
                    isColonyPhase -> BurnishedGold
                    isMyTurn && unusedDice.isEmpty() -> ImperialJade
                    isMyTurn -> DeadOfWinterPalette.SurvivorHeaderSlate
                    else -> DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.6f)
                }
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = primaryEnabled) {
                            haptics.milestoneConfirm()
                            if (isColonyPhase) onResolveColonyPhase() else onEndTurn()
                        }
                        .testTag(if (isColonyPhase) "dow_board_resolve_colony_btn" else "dow_board_end_turn_btn"),
                    shape = RoundedCornerShape(14.dp),
                    color = primaryBg,
                    border = BorderStroke(
                        width = 1.2.dp,
                        color = if (primaryEnabled) BurnishedGoldBright else DeadOfWinterPalette.FrostTableBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isColonyPhase) Icons.Default.HourglassTop else Icons.Default.CheckCircle,
                            contentDescription = if (isColonyPhase) strings.resolveColonyPhase else strings.endTurn,
                            tint = if (isColonyPhase) DeadOfWinterPalette.WeatheredInk else IvoryCardSurface,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isColonyPhase) strings.colonyPhase else strings.endTurn,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Black),
                            color = if (isColonyPhase) DeadOfWinterPalette.WeatheredInk else IvoryCardSurface,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Row 2: Contextual Survivor Action Ribbon (morphs smoothly per location & armed die)
            AnimatedContent(
                targetState = Triple(selectedSurvivor?.instanceId, locId, selectedDieVal),
                transitionSpec = {
                    (fadeIn(tween(170)) togetherWith fadeOut(tween(130))).using(SizeTransform(clip = false))
                },
                label = "dow_board_contextual_actions",
            ) { (_, currentLocId, armedDie) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Attack Zombie
                    val atkThreshold = survDef?.attack ?: 4
                    val canAttack = isMyTurn && selectedSurvivor != null && zombiesHere > 0 &&
                        armedDie != null && armedDie >= atkThreshold
                    DowBoardContextActionChip(
                        icon = Icons.Default.Gavel,
                        label = "${strings.attack} ${strings.digit(atkThreshold)}+",
                        accent = DeadOfWinterPalette.BiohazardCrimson,
                        enabled = canAttack,
                        highlighted = canAttack,
                        testTag = "dow_board_act_attack",
                        onClick = {
                            haptics.milestoneConfirm()
                            onAttackZombie()
                        },
                    )

                    // Attack Bandit (if present at outer location)
                    if (!atColony && banditsHere > 0) {
                        val canAttackBandit = isMyTurn && selectedSurvivor != null &&
                            armedDie != null && armedDie >= atkThreshold
                        DowBoardContextActionChip(
                            icon = Icons.Default.Gavel,
                            label = strings.attackBandit,
                            accent = DeadOfWinterPalette.BetrayerCrimson,
                            enabled = canAttackBandit,
                            highlighted = canAttackBandit,
                            testTag = "dow_board_act_attack_bandit",
                            onClick = {
                                haptics.milestoneConfirm()
                                onAttackBandit()
                            },
                        )
                    }

                    // Search (at Outer Locations) + compact Noise toggle
                    if (!atColony && deckCount > 0) {
                        val srchThreshold = survDef?.search ?: 4
                        val canSearch = isMyTurn && selectedSurvivor != null &&
                            armedDie != null && armedDie >= srchThreshold
                        DowBoardContextActionChip(
                            icon = Icons.Default.Search,
                            label = if (searchNoise > 0) {
                                "${strings.search} +${strings.digit(searchNoise)}"
                            } else {
                                "${strings.search} ${strings.digit(srchThreshold)}+"
                            },
                            accent = DeadOfWinterPalette.GlacierIce,
                            enabled = canSearch,
                            highlighted = canSearch,
                            testTag = "dow_board_act_search",
                            onClick = {
                                haptics.milestoneConfirm()
                                onSearch(searchNoise)
                                searchNoise = 0
                            },
                        )
                        DowBoardContextActionChip(
                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                            label = "${strings.noise} +${strings.digit(searchNoise)}",
                            accent = DeadOfWinterPalette.NoiseAmber,
                            enabled = isMyTurn,
                            highlighted = searchNoise > 0,
                            testTag = "dow_board_act_noise_cycle",
                            onClick = {
                                haptics.cardTap()
                                searchNoise = (searchNoise + 1) % 4
                            },
                        )
                    }

                    // Barricade
                    val canBarricade = isMyTurn && selectedSurvivor != null && armedDie != null
                    DowBoardContextActionChip(
                        icon = Icons.Default.Shield,
                        label = strings.barricade,
                        accent = DeadOfWinterPalette.BarricadeTimber,
                        enabled = canBarricade,
                        highlighted = canBarricade,
                        testTag = "dow_board_act_barricade",
                        onClick = {
                            haptics.milestoneConfirm()
                            onBarricade()
                        },
                    )

                    // Clean Waste (at Colony)
                    if (atColony && state.colony.waste.isNotEmpty()) {
                        val canClean = isMyTurn && selectedSurvivor != null && armedDie != null
                        DowBoardContextActionChip(
                            icon = Icons.Default.CleaningServices,
                            label = strings.cleanWaste,
                            accent = ImperialJade,
                            enabled = canClean,
                            highlighted = canClean && state.colony.waste.size >= 5,
                            testTag = "dow_board_act_clean_waste",
                            onClick = {
                                haptics.milestoneConfirm()
                                onCleanWaste()
                            },
                        )
                    }

                    // Rest (at Colony when the optional Rest variant is enabled)
                    if (state.settings.hasVariant(DowVariant.REST) && atColony && selectedSurvivor != null &&
                        (selectedSurvivor.wounds > 0 || selectedSurvivor.isResting)
                    ) {
                        DowBoardContextActionChip(
                            icon = Icons.Default.Bedtime,
                            label = if (selectedSurvivor.isResting) strings.t("Wake", "بیدار شدن") else strings.t("Rest", "استراحت"),
                            accent = DeadOfWinterPalette.FrostbiteCyan,
                            enabled = isMyTurn,
                            highlighted = selectedSurvivor.isResting,
                            testTag = "dow_board_act_rest",
                            onClick = {
                                haptics.cardTap()
                                onToggleRest(selectedSurvivor.instanceId)
                            },
                        )
                    }

                    // Scavenge Gear (when at Outer Location with scavenger deck cards)
                    if (!atColony && selectedSurvivor != null && state.scavengerDeck.isNotEmpty()) {
                        DowBoardContextActionChip(
                            icon = Icons.Default.Backpack,
                            label = strings.t("Scavenge", "غارت تجهیزات"),
                            accent = BurnishedGold,
                            enabled = isMyTurn && armedDie != null,
                            highlighted = false,
                            testTag = "dow_board_act_scavenge",
                            onClick = {
                                haptics.milestoneConfirm()
                                onDrawScavengerGear(selectedSurvivor.instanceId)
                            },
                        )
                    }

                    // Survivor Active Ability
                    if (selectedSurvivor != null && survDef != null && survDef.isManualAbility && !survDef.isAbilitySpent(selectedSurvivor)) {
                        val abilityNeedsDie = survDef.abilityCost > 0 && survDef.id != "fernanda_suarez"
                        val canUseAbility = isMyTurn && (!abilityNeedsDie || (armedDie != null && armedDie >= survDef.abilityCost))
                        DowBoardContextActionChip(
                            icon = Icons.Default.AutoAwesome,
                            label = if (abilityNeedsDie) {
                                "${strings.ability} ${strings.digit(survDef.abilityCost)}+"
                            } else {
                                strings.ability
                            },
                            accent = BurnishedGoldBright,
                            enabled = canUseAbility,
                            highlighted = canUseAbility,
                            testTag = "dow_board_act_ability",
                            onClick = {
                                haptics.milestoneConfirm()
                                onUseAbility(selectedSurvivor.instanceId)
                            },
                        )
                    }

                    // Site Inspector shortcut (Hand-off, Request Card, Attract, Rivals)
                    DowBoardContextActionChip(
                        icon = Icons.Default.LocationOn,
                        label = DowBoard.nameFor(currentLocId, strings.isPersian),
                        accent = DeadOfWinterPalette.GlacierIce,
                        enabled = true,
                        highlighted = false,
                        testTag = "dow_board_act_inspect_site",
                        onClick = {
                            haptics.cardTap()
                            onInspectCurrentLocation(currentLocId)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun DowBoardContextActionChip(
    icon: ImageVector,
    label: String,
    accent: Color,
    enabled: Boolean,
    highlighted: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .defaultMinSize(minHeight = 40.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(11.dp),
        color = when {
            highlighted && enabled -> accent.copy(alpha = 0.28f)
            enabled -> DeadOfWinterPalette.FrostTableSlate.copy(alpha = 0.88f)
            else -> DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.55f)
        },
        border = BorderStroke(
            width = if (highlighted && enabled) 1.4.dp else 1.dp,
            color = if (enabled) accent.copy(alpha = if (highlighted) 0.95f else 0.65f) else DeadOfWinterPalette.FrostTableBorder.copy(alpha = 0.45f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else DeadOfWinterPalette.GlacierIce.copy(alpha = 0.38f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                ),
                color = if (enabled) DeadOfWinterPalette.SnowdriftPaper else DeadOfWinterPalette.SnowdriftPaper.copy(alpha = 0.42f),
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}
