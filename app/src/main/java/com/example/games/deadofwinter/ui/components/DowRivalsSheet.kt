package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DeadOfWinterPalette
import com.example.core.theme.IvoryCardSurface
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowTurnSlot
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Compact launcher for the read-only Rivals dossier.
 *
 * Uses a 48dp accessible touch target around the 40dp circular badge so it stays visually crisp
 * on the HUD rail while meeting Material 3 touch-target accessibility requirements.
 */
@Composable
fun DowRivalsLauncherButton(
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    IconButton(
        onClick = {
            haptics.cardTap()
            onClick()
        },
        modifier = modifier
            .size(48.dp)
            .testTag("dow_rivals_btn"),
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
            modifier = Modifier.size(40.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = strings.rivalsOpen,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

/**
 * Read-only "Rivals" dossier modelled on Terraforming Mars' rivals intel dialog.
 *
 * Privacy contract:
 * - hands are rendered as a COUNT only; card identities never leave the viewer's own hand UI;
 * - [DowPlayerState.secretObjectiveId] and [DowPlayerState.exileObjectiveId] are never resolved;
 * - [DowPlayerState.isBetrayer] is read only for an already-exiled seat, because exile publicly
 *   reveals the verdict ("Betrayer" / "Not the Betrayer"); before exile it is never read;
 * - only public ledger counters (survivors lost, zombies killed, items found, crisis cards
 *   contributed) are surfaced — no betrayal/sabotage telemetry.
 */
@Composable
fun DowRivalsSheet(
    state: DowGameState,
    viewingPlayerId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
    onInspectSurvivor: (String) -> Unit = {},
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    val turnSlots = remember(state) { DowColonyFlowEngine.buildTurnOrder(state) }
    val livingPlayers = remember(state.players) { state.players.count { !it.isEliminated } }
    val inPlayerTurns = state.phaseEnum() == DowPhase.PLAYER_TURNS
    val totalTurns = livingPlayers
    val currentTurn = when {
        totalTurns <= 0 -> 0
        !inPlayerTurns -> totalTurns
        else -> (state.turnsCompletedThisRound + 1).coerceIn(1, totalTurns)
    }
    val phaseLabel = when (state.phaseEnum()) {
        DowPhase.PLAYER_TURNS -> strings.rivalsActingNow
        DowPhase.COLONY_PHASE -> strings.colonyPhase
        DowPhase.GAME_OVER -> strings.gameOver
    }

    val orderedPlayers = remember(state, viewingPlayerId) {
        val viewer = state.playerById(viewingPlayerId)
        val queue = turnSlots.map { it.player }
        val others = queue.filter { it.id != viewingPlayerId }
        val offQueue = state.players.filter { player ->
            player.id != viewingPlayerId && queue.none { it.id == player.id }
        }
        buildList {
            if (viewer != null) add(viewer)
            addAll(others)
            addAll(offQueue)
        }
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        dismissOnBackPress = true,
        dismissOnClickOutside = true,
        scrimColor = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.58f),
        applySafeDrawingPadding = false,
    ) {
        AnimatedVisibility(
            visible = revealed,
            enter = fadeIn(tween(durationMillis = 200)) +
                scaleIn(initialScale = 0.95f, animationSpec = tween(durationMillis = 200)),
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = DeadOfWinterPalette.SnowdriftPaper,
                border = BorderStroke(2.dp, BurnishedGold),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .widthIn(max = 620.dp)
                    .fillMaxHeight(0.92f)
                    .testTag("dow_rivals_sheet"),
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    DowRivalsHeader(strings = strings, onDismiss = onDismiss)

                    DowRivalsTurnStrip(
                        slots = turnSlots,
                        currentTurn = currentTurn,
                        totalTurns = totalTurns,
                        phaseLabel = phaseLabel,
                        strings = strings,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 10.dp),
                    )

                    DowRivalsPublicNotice(
                        strings = strings,
                        modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp),
                    )

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .testTag("dow_rivals_list"),
                        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(orderedPlayers, key = { it.id }) { player ->
                            DowRivalCard(
                                player = player,
                                slot = turnSlots.firstOrNull { it.player.id == player.id },
                                isViewer = player.id == viewingPlayerId,
                                strings = strings,
                                onInspectSurvivor = onInspectSurvivor,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DowRivalsHeader(
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(
                        DeadOfWinterPalette.SurvivorHeaderSlate,
                        DeadOfWinterPalette.FrostTableNight,
                    ),
                ),
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Groups,
            contentDescription = null,
            tint = BurnishedGoldBright,
            modifier = Modifier.size(22.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = strings.rivals,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = IvoryCardSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = strings.rivalsDossier,
                style = MaterialTheme.typography.labelSmall,
                color = BurnishedGoldBright,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            onClick = {
                haptics.cardTap()
                onDismiss()
            },
            modifier = Modifier
                .size(48.dp)
                .testTag("dow_rivals_close_btn"),
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = strings.close,
                tint = IvoryCardSurface,
            )
        }
    }
}

@Composable
private fun DowRivalsTurnStrip(
    slots: List<DowTurnSlot>,
    currentTurn: Int,
    totalTurns: Int,
    phaseLabel: String,
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(1.2.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_rivals_turn_strip"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Groups,
                    contentDescription = null,
                    tint = BurnishedGold,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = strings.rivalsTurn(currentTurn, totalTurns),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                    color = DeadOfWinterPalette.WeatheredInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = phaseLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                    maxLines = 1,
                )
            }
            if (slots.isEmpty()) {
                Text(
                    text = strings.rivalsRosterEmpty,
                    style = MaterialTheme.typography.labelSmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    slots.forEach { slot ->
                        DowRivalsTurnChip(slot = slot, strings = strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun DowRivalsTurnChip(
    slot: DowTurnSlot,
    strings: DowStrings,
) {
    val accent = DeadOfWinterPalette.standeeColor(slot.player.colorIndex)
    val statusLabel = when {
        slot.hasActedThisRound -> strings.rivalsActed
        slot.isActive -> strings.rivalsActingNow
        slot.isNextUp -> strings.rivalsUpNext
        else -> strings.rivalsWaiting
    }
    val chipColor = when {
        slot.hasActedThisRound -> DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.12f)
        slot.isActive -> BurnishedGold.copy(alpha = 0.18f)
        else -> DeadOfWinterPalette.SnowdriftPaper
    }
    val chipBorder = when {
        slot.isActive -> BurnishedGold
        slot.hasActedThisRound -> DeadOfWinterPalette.MoraleSafeJade.copy(alpha = 0.55f)
        else -> DeadOfWinterPalette.SnowdriftPaperEdge
    }

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = chipColor,
        border = BorderStroke(1.dp, chipBorder),
        modifier = Modifier.testTag("dow_rivals_turn_chip_${slot.player.id}"),
    ) {
        Row(
            modifier = Modifier.padding(start = 4.dp, end = 8.dp, top = 3.dp, bottom = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PixelAvatarMedallion(
                avatarId = slot.player.avatarId,
                ringColor = accent,
                size = 22.dp,
                isActive = slot.isActive,
                isBot = slot.player.isBot,
                isPhaseDone = slot.hasActedThisRound,
            )
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = slot.player.name,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                        color = DeadOfWinterPalette.WeatheredInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (slot.isFirstPlayer) {
                        Text(
                            text = strings.rivalsFirst,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 8.sp),
                            color = BurnishedGold,
                            maxLines = 1,
                        )
                    }
                }
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp, fontWeight = FontWeight.Bold),
                    color = when {
                        slot.isActive -> BurnishedGold
                        slot.hasActedThisRound -> DeadOfWinterPalette.MoraleSafeJade
                        else -> DeadOfWinterPalette.WeatheredInkMuted
                    },
                    maxLines = 1,
                )
            }
            if (slot.hasActedThisRound) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = strings.rivalsActed,
                    tint = DeadOfWinterPalette.MoraleSafeJade,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

@Composable
private fun DowRivalsPublicNotice(
    strings: DowStrings,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = DeadOfWinterPalette.WeatheredInk.copy(alpha = 0.05f),
        modifier = modifier
            .fillMaxWidth()
            .testTag("dow_rivals_public_notice"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.VisibilityOff,
                contentDescription = null,
                tint = DeadOfWinterPalette.WeatheredInkMuted,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = strings.rivalsPublicOnly,
                style = MaterialTheme.typography.labelSmall,
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
