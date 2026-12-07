package com.example.games.risk.ui.components

import com.example.core.theme.RiskPalette
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FlightTakeoff
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.games.risk.engine.RiskEngine
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.ui.RiskStringBundle
import com.example.games.risk.ui.riskFactionColor
import kotlinx.coroutines.delay

/**
 * Sorts Shared Objectives deterministically by closeness to completion for [playerId]:
 * 1. Ready-to-claim (fulfilled) unclaimed objectives first
 * 2. Remaining unclaimed objectives ordered by highest progress ratio, then fewest remaining steps, then Major > Minor
 * 3. Already claimed objectives grouped at the bottom (most recently claimed first)
 */
fun sortObjectivesByCloseness(
    state: RiskGameState,
    playerId: String,
    objectives: List<RiskObjectiveCard>,
): List<RiskObjectiveCard> {
    data class RankedObjective(
        val index: Int,
        val card: RiskObjectiveCard,
        val isClaimed: Boolean,
        val isFulfilled: Boolean,
        val progressRatio: Float,
        val remainingSteps: Int,
        val isMajor: Boolean,
        val claimedTurn: Int,
    )

    val ranked = objectives.mapIndexed { idx, obj ->
        val isClaimed = obj.isClaimed
        val isFulfilled = !isClaimed && RiskEngine.isObjectiveFulfilled(state, playerId, obj)
        val (cur, target) = if (isClaimed) 0 to 1 else RiskEngine.objectiveProgress(state, playerId, obj)
        val safeTarget = target.coerceAtLeast(1)
        val ratio = (cur.toFloat() / safeTarget.toFloat()).coerceIn(0f, 1f)
        val remaining = (safeTarget - cur).coerceAtLeast(0)
        RankedObjective(
            index = idx,
            card = obj,
            isClaimed = isClaimed,
            isFulfilled = isFulfilled,
            progressRatio = ratio,
            remainingSteps = remaining,
            isMajor = obj.tierEnum() == RiskObjectiveTier.MAJOR,
            claimedTurn = obj.claimedTurn ?: 0,
        )
    }

    return ranked.sortedWith { a, b ->
        when {
            a.isClaimed != b.isClaimed -> if (a.isClaimed) 1 else -1
            a.isClaimed -> {
                val turnCmp = b.claimedTurn.compareTo(a.claimedTurn)
                if (turnCmp != 0) turnCmp else a.index.compareTo(b.index)
            }
            a.isFulfilled != b.isFulfilled -> if (a.isFulfilled) -1 else 1
            a.progressRatio != b.progressRatio -> b.progressRatio.compareTo(a.progressRatio)
            a.remainingSteps != b.remainingSteps -> a.remainingSteps.compareTo(b.remainingSteps)
            a.isMajor != b.isMajor -> if (a.isMajor) -1 else 1
            else -> a.index.compareTo(b.index)
        }
    }.map { it.card }
}

/**
 * Shared Command Room Objectives Board for Risk: Revised Edition (2008).
 * Displays rivals' claimed objective counts at the top, active unclaimed objectives sorted
 * closest-to-completion first for the viewing commander, face-down Hidden Rewards until claimed,
 * active unlocked Rewards, and one-tap Claim CTAs.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RiskObjectivesBoardSheet(
    state: RiskGameState,
    viewingPlayer: RiskPlayerState,
    canLocalAct: Boolean,
    strings: RiskStringBundle,
    onClaimObjective: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val phase = state.phaseEnum()
    val active = state.activePlayer()
    val canClaimInCurrentPhase = canLocalAct &&
        active?.id == viewingPlayer.id &&
        !viewingPlayer.hasClaimedObjectiveThisTurn &&
        phase in setOf(
            RiskPhase.REINFORCE,
            RiskPhase.STARTING_MANEUVER,
            RiskPhase.ATTACK,
            RiskPhase.FORTIFY,
        )

    val controlsHomeCap = RiskEngine.controlsHomeCapital(state, viewingPlayer.id)
    val claimedCount = viewingPlayer.claimedObjectiveIds.size
    val otherPlayers = remember(state.players, viewingPlayer.id) {
        state.players
            .filter { it.id != viewingPlayer.id }
            .sortedWith(
                compareByDescending<RiskPlayerState> { it.claimedObjectiveIds.size }
                    .thenByDescending { !it.isEliminated }
            )
    }
    val sortedObjectives = remember(
        state.objectives,
        state.territories,
        state.capitals,
        state.cityTerritoryIds,
        viewingPlayer,
    ) {
        sortObjectivesByCloseness(state, viewingPlayer.id, state.objectives)
    }
    val activeObjectives = remember(sortedObjectives) { sortedObjectives.filter { !it.isClaimed } }
    val claimedObjectives = remember(sortedObjectives) { sortedObjectives.filter { it.isClaimed } }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("risk_objectives_board_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header: Command Room Objectives + 3-Objective Progress + Home Capital Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.objectivesBoardTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = strings.objectiveLimitPerTurnNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (claimedCount >= 3) ImperialJade else MahoganyInk,
                    border = BorderStroke(1.5.dp, BurnishedGoldBright),
                ) {
                    Text(
                        text = "${strings.digits(claimedCount)} / ${strings.digits(3)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            // Rivals' Objectives Summary Strip at the Top
            if (otherPlayers.isNotEmpty()) {
                RivalsObjectivesSummaryCard(
                    state = state,
                    otherPlayers = otherPlayers,
                    strings = strings,
                )
            }

            // Home Capital Status Strip (Required alongside 3 Objectives to win!)
            if (state.capitals.containsKey(viewingPlayer.id)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (controlsHomeCap) ImperialJade.copy(alpha = 0.14f) else LacquerRed.copy(alpha = 0.15f),
                    border = BorderStroke(1.dp, if (controlsHomeCap) ImperialJade else LacquerRed),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = if (controlsHomeCap) Icons.Default.Shield else Icons.Default.Warning,
                            contentDescription = null,
                            tint = if (controlsHomeCap) ImperialJade else LacquerRed,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = if (controlsHomeCap) strings.homeCapitalHeldTag else strings.homeCapitalLostTag,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (controlsHomeCap) ImperialJade else LacquerRed,
                        )
                    }
                }
            }

            // Active Unlocked Rewards Strip for viewing commander
            val unlockedRewards = viewingPlayer.rewardEnums()
            if (unlockedRewards.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.activeRewardsLabel,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        unlockedRewards.forEach { reward ->
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MahoganyInk,
                                border = BorderStroke(1.dp, BurnishedGoldBright),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        imageVector = rewardIcon(reward),
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = reward.shortBadge(strings.isPersian),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = IvoryCardSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f))

            // Active Objectives (Sorted Closest to Completion First)
            Text(
                text = strings.activeObjectivesClosestFirstHeader(activeObjectives.size),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                ),
                color = MaterialTheme.colorScheme.secondary,
            )
            activeObjectives.forEachIndexed { idx, obj ->
                val isFulfilled = RiskEngine.isObjectiveFulfilled(state, viewingPlayer.id, obj)
                val (curProg, _) = RiskEngine.objectiveProgress(state, viewingPlayer.id, obj)
                ObjectiveRowCard(
                    state = state,
                    objective = obj,
                    viewingPlayer = viewingPlayer,
                    canClaimNow = canClaimInCurrentPhase && isFulfilled,
                    isClosestLead = idx == 0 && !isFulfilled && curProg > 0,
                    strings = strings,
                    onClaim = {
                        haptics.cardTap()
                        onClaimObjective(obj.id)
                    },
                )
            }

            if (claimedObjectives.isNotEmpty()) {
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f))

                Text(
                    text = strings.claimedObjectivesHeader(claimedObjectives.size),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.6.sp,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                claimedObjectives.forEach { obj ->
                    ObjectiveRowCard(
                        state = state,
                        objective = obj,
                        viewingPlayer = viewingPlayer,
                        canClaimNow = false,
                        isClosestLead = false,
                        strings = strings,
                        onClaim = {},
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RivalsObjectivesSummaryCard(
    state: RiskGameState,
    otherPlayers: List<RiskPlayerState>,
    strings: RiskStringBundle,
) {
    val totalClaimedOnBoard = state.objectives.count { it.isClaimed }
    val totalObjectives = state.objectives.size
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_objectives_players_summary"),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = strings.rivalsObjectivesSummaryTitle,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MahoganyInk,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = strings.objectivesClaimedTotalBadge(totalClaimedOnBoard, totalObjectives),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                otherPlayers.forEach { rival ->
                    val factionColor = riskFactionColor(rival.colorIndex)
                    val rivalClaimed = rival.claimedObjectiveIds.size
                    val isThreat = rivalClaimed >= 2 && !rival.isEliminated && RiskEngine.controlsHomeCapital(state, rival.id)
                    val badgeBg = when {
                        rival.isEliminated -> MaterialTheme.colorScheme.surfaceVariant
                        rivalClaimed >= 3 -> ImperialJade
                        isThreat -> LacquerRed
                        else -> MahoganyInk
                    }
                    val badgeTextColor = when {
                        rival.isEliminated -> MaterialTheme.colorScheme.onSurfaceVariant
                        rivalClaimed >= 3 || isThreat -> IvoryCardSurface
                        else -> BurnishedGoldBright
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (rival.isEliminated) 0.5f else 0.9f),
                        border = BorderStroke(
                            width = if (isThreat) 1.4.dp else 1.dp,
                            color = if (isThreat) LacquerRed else factionColor.copy(alpha = 0.72f),
                        ),
                        modifier = Modifier
                            .semantics(mergeDescendants = true) {}
                            .testTag("risk_objectives_summary_player_${rival.id}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(factionColor),
                            )
                            Text(
                                text = rival.name,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (rival.isEliminated) 0.55f else 1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(3) { pipIdx ->
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (pipIdx < rivalClaimed) BurnishedGoldBright
                                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                            ),
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeBg,
                                border = BorderStroke(
                                    width = 0.8.dp,
                                    color = if (isThreat || rivalClaimed >= 3) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.55f),
                                ),
                            ) {
                                Text(
                                    text = "${strings.digits(rivalClaimed)}/${strings.digits(3)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                    color = badgeTextColor,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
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
private fun ObjectiveRowCard(
    state: RiskGameState,
    objective: RiskObjectiveCard,
    viewingPlayer: RiskPlayerState,
    canClaimNow: Boolean,
    isClosestLead: Boolean,
    strings: RiskStringBundle,
    onClaim: () -> Unit,
) {
    val objType = objective.typeEnum()
    val reward = objective.rewardEnum()
    val claimer = objective.claimedByPlayerId?.let { state.playerById(it) }
    val isMajor = objective.tierEnum() == RiskObjectiveTier.MAJOR
    val tierAccent = if (isMajor) LacquerRed else ImperialJade
    val (currentProg, targetProg) = RiskEngine.objectiveProgress(state, viewingPlayer.id, objective)
    val isFulfilled = claimer == null && RiskEngine.isObjectiveFulfilled(state, viewingPlayer.id, objective)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = when {
                canClaimNow -> ImperialJade.copy(alpha = 0.14f)
                claimer != null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.82f)
            },
        ),
        border = BorderStroke(
            width = if (canClaimNow) 2.dp else 1.dp,
            color = when {
                canClaimNow -> BurnishedGoldBright
                claimer != null -> riskFactionColor(claimer.colorIndex).copy(alpha = 0.75f)
                else -> tierAccent.copy(alpha = 0.55f)
            },
        ),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("risk_objective_card_${objective.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = tierAccent,
                ) {
                    Text(
                        text = if (isMajor) {
                            if (strings.isPersian) "اصلی" else "MAJOR"
                        } else {
                            if (strings.isPersian) "فرعی" else "MINOR"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                        color = IvoryCardSurface,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
                if (isFulfilled) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = ImperialJade,
                        border = BorderStroke(0.8.dp, BurnishedGoldBright),
                    ) {
                        Text(
                            text = strings.readyToClaimTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = IvoryCardSurface,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                } else if (isClosestLead) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = BurnishedGold,
                    ) {
                        Text(
                            text = strings.closestObjectiveTag,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.5.sp),
                            color = MahoganyInk,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    text = objType.title(strings.isPersian),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (claimer != null) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = riskFactionColor(claimer.colorIndex),
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "${strings.digits(currentProg)}/${strings.digits(targetProg)}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (isFulfilled) ImperialJade else MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Text(
                text = objType.description(strings.isPersian),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Live Progress Bar while unclaimed
            if (claimer == null && targetProg > 0) {
                LinearProgressIndicator(
                    progress = { (currentProg.toFloat() / targetProg.toFloat()).coerceIn(0f, 1f) },
                    color = if (isFulfilled) ImperialJade else BurnishedGold,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(999.dp)),
                )
            }

            // Reward Area: Face-Down Lock until Claimed, Revealed Reward Plaque once Claimed
            if (claimer == null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = strings.hiddenRewardLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = BurnishedGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                if (canClaimNow) {
                    Button(
                        onClick = onClaim,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialJade,
                            contentColor = IvoryCardSurface,
                        ),
                        border = BorderStroke(1.5.dp, BurnishedGoldBright),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("risk_claim_objective_${objective.id}"),
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.claimObjectiveBtn,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                // Revealed Reward Plaque + Claimed Commander Badge
                val claimerColor = riskFactionColor(claimer.colorIndex)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk,
                    border = BorderStroke(1.2.dp, BurnishedGoldBright),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(claimerColor),
                            )
                            Text(
                                text = "${strings.claimedByLabel}: ${claimer.name}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface.copy(alpha = 0.85f),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Icon(
                                imageVector = rewardIcon(reward),
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = reward.title(strings.isPersian),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = BurnishedGoldBright,
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = reward.description(strings.isPersian),
                            style = MaterialTheme.typography.labelSmall,
                            color = IvoryCardSurface.copy(alpha = 0.80f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dramatic 3D card-flip overlay celebrating a newly claimed Objective & revealing its Hidden Reward.
 */
@Composable
fun RiskRewardRevealOverlay(
    state: RiskGameState,
    objective: RiskObjectiveCard,
    strings: RiskStringBundle,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val density = LocalDensity.current.density
    val flipAnim = remember(objective.id) { Animatable(0f) }

    LaunchedEffect(objective.id) {
        haptics.tilePlace()
        delay(240L)
        flipAnim.animateTo(
            targetValue = 180f,
            animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        )
        haptics.cardTap()
    }

    val reward = objective.rewardEnum()
    val objType = objective.typeEnum()
    val claimer = objective.claimedByPlayerId?.let { state.playerById(it) }
    val claimerColor = claimer?.let { riskFactionColor(it.colorIndex) } ?: BurnishedGold
    val isFaceUp = flipAnim.value >= 90f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(RiskPalette.AlphaC8Amber_C8120B08)
            .padding(16.dp)
            .testTag("risk_reward_reveal_overlay"),
        contentAlignment = Alignment.Center,
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MahoganyInk),
            border = BorderStroke(
                width = 2.2.dp,
                brush = Brush.horizontalGradient(listOf(BurnishedGold, BurnishedGoldBright, ImperialJade)),
            ),
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    cameraDistance = 14f * density
                    rotationY = if (isFaceUp) flipAnim.value - 180f else flipAnim.value
                },
        ) {
            if (!isFaceUp) {
                // Sealed Hidden Reward Back Face (shown briefly before 3D flip!)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(44.dp),
                    )
                    Text(
                        text = strings.hiddenRewardLabel,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = BurnishedGoldBright,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                // Revealed Reward Front Face
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ImperialJade,
                        border = BorderStroke(1.dp, BurnishedGoldBright),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(15.dp))
                            Text(
                                text = strings.rewardRevealedTitle,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = IvoryCardSurface,
                            )
                        }
                    }

                    if (claimer != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(claimerColor),
                            )
                            Text(
                                text = "${claimer.name} · ${objType.title(strings.isPersian)}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = IvoryCardSurface.copy(alpha = 0.88f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RiskPalette.Sepia_FF281C16,
                        border = BorderStroke(1.5.dp, BurnishedGoldBright),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = rewardIcon(reward),
                                contentDescription = null,
                                tint = BurnishedGoldBright,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = reward.title(strings.isPersian),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                                color = BurnishedGoldBright,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = reward.description(strings.isPersian),
                                style = MaterialTheme.typography.bodySmall,
                                color = IvoryCardSurface.copy(alpha = 0.90f),
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    Button(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = MahoganyInk,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("risk_dismiss_reward_reveal_btn"),
                    ) {
                        Text(
                            text = strings.rewardContinueBtn,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        )
                    }
                }
            }
        }
    }
}

private fun rewardIcon(reward: RiskRewardType): ImageVector = when (reward) {
    RiskRewardType.MINOR_AIRFIELD, RiskRewardType.MAJOR_COMMAND_AIRFIELD -> Icons.Default.FlightTakeoff
    RiskRewardType.BONUS_ATTACK_DIE, RiskRewardType.BONUS_DEFENSE_DIE -> Icons.Default.MilitaryTech
    RiskRewardType.GUARANTEED_CARD, RiskRewardType.EXTRA_TWO_TROOPS -> Icons.Default.Star
    RiskRewardType.STARTING_MANEUVER, RiskRewardType.ADDITIONAL_MANEUVER -> Icons.Default.Shield
}
