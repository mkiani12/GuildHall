package com.example.games.deadofwinter.ui.components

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.SentimentDissatisfied
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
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
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowColonyFlowEngine
import com.example.games.deadofwinter.engine.DowTurnSlot
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowPhase
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Compact launcher for the read-only Rivals dossier.
 *
 * The DoW top HUD itself is a locked composable ([DowTopTelemetryHud]); this button is mounted by
 * the workspace screen on the first toolbar rail directly under the HUD menu button, so it reads as
 * one small icon in the same trailing cluster instead of adding another 48dp control to the HUD row.
 */
@Composable
fun DowRivalsLauncherButton(
    strings: DowStrings,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
        modifier = modifier.size(40.dp),
    ) {
        IconButton(
            onClick = {
                haptics.cardTap()
                onClick()
            },
            modifier = Modifier
                .fillMaxSize()
                .testTag("dow_rivals_btn"),
        ) {
            Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = strings.rivalsOpen,
                tint = BurnishedGoldBright,
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * Read-only "Rivals" dossier modelled on Terraforming Mars' rivals intel dialog.
 *
 * It answers one question — "what can this table prove about every other seat right now?" — and
 * nothing else. Nothing here mutates state: no expandable card inspectors, no kick buttons, no
 * private hand browsing.
 *
 * Privacy contract:
 * - hands are rendered as a COUNT only; card identities never leave the viewer's own hand UI;
 * - [DowPlayerState.secretObjectiveId] and [DowPlayerState.exileObjectiveId] are never resolved;
 * - [DowPlayerState.isBetrayer] is read only for an already-exiled seat, because exile publicly
 *   reveals the verdict ("Betrayer" / "Not the Betrayer"); before exile it is never read;
 * - only the four public ledger counters asked for (survivors lost, zombies killed, items found,
 *   crisis cards contributed) are surfaced — no betrayal/sabotage telemetry.
 */
@Composable
fun DowRivalsSheet(
    state: DowGameState,
    viewingPlayerId: String?,
    strings: DowStrings,
    onDismiss: () -> Unit,
) {
    var revealed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { revealed = true }

    // Exact turn queue: the engine's own slot builder tags first/active/completed seats, so the
    // acted marks cannot drift from the table. It derives acted seats as `orderIndex <
    // turnsCompletedThisRound` over living players ordered from `firstPlayerIndex`.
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

    // Viewer first, then every other seat in turn order; eliminated seats (absent from the turn
    // queue) are appended so the dossier still covers the whole table.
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
        // Scrim is drawn by the dialog itself: a fillMaxSize Box inside the content would widen
        // the outside-tap guard to the whole screen and swallow its own dismiss taps.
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
                    .heightIn(max = 700.dp)
                    .testTag("dow_rivals_sheet"),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                            .weight(1f, fill = false)
                            .testTag("dow_rivals_list"),
                        contentPadding = PaddingValues(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(orderedPlayers, key = { it.id }) { player ->
                            DowRivalCard(
                                player = player,
                                slot = turnSlots.firstOrNull { it.player.id == player.id },
                                isViewer = player.id == viewingPlayerId,
                                strings = strings,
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

@Composable
private fun DowRivalCard(
    player: DowPlayerState,
    slot: DowTurnSlot?,
    isViewer: Boolean,
    strings: DowStrings,
) {
    val accent = DeadOfWinterPalette.standeeColor(player.colorIndex)
    val living = player.livingSurvivors().size
    val roster = player.survivors.size
    val borderColor = when {
        slot?.isActive == true -> BurnishedGoldBright
        isViewer -> BurnishedGold
        else -> accent.copy(alpha = 0.55f)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DeadOfWinterPalette.SnowdriftPaper,
        border = BorderStroke(if (slot?.isActive == true || isViewer) 1.6.dp else 1.1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dow_rival_card_${player.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = accent,
                    size = 42.dp,
                    isActive = slot?.isActive == true,
                    isBot = player.isBot,
                    isPhaseDone = slot?.hasActedThisRound == true,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Black),
                            color = DeadOfWinterPalette.WeatheredInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isViewer) {
                            DowRivalsTagPill(text = strings.rivalsYou, accent = BurnishedGold)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        when {
                            player.isEliminated -> DowRivalsTagPill(
                                text = strings.rivalsEliminated,
                                accent = DeadOfWinterPalette.BiohazardCrimson,
                            )
                            slot?.hasActedThisRound == true -> DowRivalsTagPill(
                                text = strings.rivalsActed,
                                accent = DeadOfWinterPalette.MoraleSafeJade,
                            )
                            slot?.isActive == true -> DowRivalsTagPill(
                                text = strings.rivalsActingNow,
                                accent = BurnishedGold,
                            )
                            slot?.isNextUp == true -> DowRivalsTagPill(
                                text = strings.rivalsUpNext,
                                accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            )
                        }
                        if (player.isExiled) {
                            Box(modifier = Modifier.testTag("dow_rival_exile_badge_${player.id}")) {
                                DowRivalsTagPill(
                                    text = strings.rivalsExiled,
                                    accent = DeadOfWinterPalette.ExilePurple,
                                )
                            }
                            // Exile is public: the table learns the verdict, not the objective text.
                            Box(modifier = Modifier.testTag("dow_rival_traitor_badge_${player.id}")) {
                                DowRivalsTagPill(
                                    text = if (player.isBetrayer) {
                                        strings.rivalsBetrayer
                                    } else {
                                        strings.rivalsNotBetrayer
                                    },
                                    accent = if (player.isBetrayer) {
                                        DeadOfWinterPalette.BiohazardCrimson
                                    } else {
                                        DeadOfWinterPalette.MoraleSafeJade
                                    },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            text = strings.rivalsHandCount(player.hand.size),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Public ledger counters: only counts that every player can observe across the table.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowRivalStatCell(
                    icon = Icons.Default.Groups,
                    label = strings.survivors,
                    value = strings.ratio(living, roster),
                    accent = accent,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Casino,
                    label = strings.rivalsActionDice,
                    value = strings.digit(player.unusedDice.size),
                    accent = BurnishedGold,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.LocalHospital,
                    label = strings.rivalsSurvivorsLost,
                    value = strings.digit(player.stats.survivorsLost),
                    accent = DeadOfWinterPalette.BiohazardCrimson,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Warning,
                    label = strings.rivalsZombiesKilled,
                    value = strings.digit(player.stats.zombiesKilled),
                    accent = DeadOfWinterPalette.StarvationRust,
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DowRivalStatCell(
                    icon = Icons.Default.Backpack,
                    label = strings.rivalsItemsFound,
                    value = strings.digit(player.stats.itemsFound),
                    accent = DeadOfWinterPalette.CrossroadsHeaderAmber,
                    modifier = Modifier.weight(1f),
                )
                DowRivalStatCell(
                    icon = Icons.Default.Shield,
                    label = strings.rivalsCrisisCards,
                    value = strings.digit(player.stats.crisisCardsAdded),
                    accent = DeadOfWinterPalette.GlacierIceDeep,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.weight(1f))
                Spacer(modifier = Modifier.weight(1f))
            }

            Text(
                text = strings.rivalsRoster(living, roster),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
            )

            if (player.survivors.isEmpty()) {
                Text(
                    text = strings.rivalsRosterEmpty,
                    style = MaterialTheme.typography.bodySmall,
                    color = DeadOfWinterPalette.WeatheredInkMuted,
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    player.survivors.forEach { survivor ->
                        DowRivalSurvivorRow(survivor = survivor, strings = strings)
                    }
                }
            }
        }
    }
}

@Composable
private fun DowRivalsTagPill(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.6f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black, fontSize = 9.sp),
            color = accent,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
        )
    }
}

@Composable
private fun DowRivalStatCell(
    icon: ImageVector,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(0.8.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black, fontSize = 12.sp),
                color = DeadOfWinterPalette.WeatheredInk,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp),
                color = DeadOfWinterPalette.WeatheredInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DowRivalSurvivorRow(
    survivor: DowSurvivorState,
    strings: DowStrings,
) {
    val def = DowContent.survivorById(survivor.cardId)
    val survivorName = when {
        def == null -> survivor.cardId
        strings.isPersian && def.nameFa.isNotBlank() -> def.nameFa
        else -> def.name
    }
    val role = when {
        def == null -> ""
        strings.isPersian && def.roleFa.isNotBlank() -> def.roleFa
        else -> def.role
    }
    val locationName = DowBoard.nameFor(survivor.locationId, strings.isPersian)
    val equippedNames = survivor.equippedItemIds.mapNotNull { itemId ->
        DowContent.itemById(itemId)?.let { item ->
            if (strings.isPersian && item.nameFa.isNotBlank()) item.nameFa else item.name
        }
    }
    val woundLimit = survivor.woundLimit.coerceAtLeast(1)
    val isDead = survivor.isDead
    val accent = if (isDead) DeadOfWinterPalette.WeatheredInkMuted else DeadOfWinterPalette.WeatheredInk

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DeadOfWinterPalette.WeatheredInk.copy(alpha = if (isDead) 0.02f else 0.04f),
        border = BorderStroke(0.7.dp, DeadOfWinterPalette.SnowdriftPaperEdge),
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDead) 0.62f else 1f)
            .testTag("dow_rival_survivor_${survivor.instanceId}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = survivorName,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (isDead) TextDecoration.LineThrough else null,
                    )
                    if (role.isNotBlank()) {
                        Text(
                            text = "· $role",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = DeadOfWinterPalette.WeatheredInkMuted,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = locationName,
                        style = MaterialTheme.typography.labelSmall,
                        color = DeadOfWinterPalette.WeatheredInkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (equippedNames.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Backpack,
                            contentDescription = strings.equipped,
                            tint = DeadOfWinterPalette.CrossroadsHeaderAmber,
                            modifier = Modifier.size(11.dp),
                        )
                        Text(
                            text = "${strings.equipped}: ${equippedNames.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DeadOfWinterPalette.WeatheredInkMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isDead) {
                    Text(
                        text = strings.death,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Black),
                        color = DeadOfWinterPalette.BiohazardCrimson,
                        maxLines = 1,
                    )
                } else {
                    Text(
                        text = "${strings.wounds} ${strings.ratio(survivor.wounds, woundLimit)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (survivor.totalWounds() >= woundLimit - 1) {
                            DeadOfWinterPalette.BiohazardCrimson
                        } else {
                            DeadOfWinterPalette.WeatheredInk
                        },
                        maxLines = 1,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AcUnit,
                            contentDescription = strings.frostbite,
                            tint = DeadOfWinterPalette.FrostbiteCyan,
                            modifier = Modifier.size(10.dp),
                        )
                        Text(
                            text = strings.digit(survivor.frostbite),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.FrostbiteDeep,
                            maxLines = 1,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.SentimentDissatisfied,
                            contentDescription = strings.despair,
                            tint = DeadOfWinterPalette.DespairViolet,
                            modifier = Modifier.size(10.dp),
                        )
                        Text(
                            text = strings.digit(survivor.despair),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = DeadOfWinterPalette.DespairViolet,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
