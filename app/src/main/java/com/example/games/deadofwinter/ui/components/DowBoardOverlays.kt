package com.example.games.deadofwinter.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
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
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.guildNavBarSafePadding
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.engine.DowEngine
import com.example.games.deadofwinter.model.DowGameState
import com.example.games.deadofwinter.model.DowItemDef
import com.example.games.deadofwinter.model.DowPlayerState
import com.example.games.deadofwinter.model.DowSurvivorState
import com.example.games.deadofwinter.ui.DowStrings

/**
 * Floating physical Item Hand Fan drawer launched directly from the tabletop board.
 * Displays every card in the viewer's hand as a full painted [DowPhysicalItemCard], supports
 * tapping any card to open [DowItemActionSheet] (Play, Fuel Move, Equip, Crisis), and exposes
 * multi-card Crisis contribution right from the tabletop.
 */
@Composable
fun DowBoardHandDrawer(
    state: DowGameState,
    viewer: DowPlayerState?,
    selectedSurvivor: DowSurvivorState?,
    isMyTurn: Boolean,
    selectedCardIds: List<String>,
    strings: DowStrings,
    onToggleCard: (String) -> Unit,
    onPlayItem: (String, String?) -> Unit,
    onMoveWithFuel: (String, String) -> Unit,
    onAddCardsToCrisis: (List<String>) -> Unit,
    onAddSelectedToCrisis: () -> Unit,
    onOpenCrisisOverlay: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val handIds = viewer?.hand.orEmpty()
    val crisis = state.currentCrisis()
    var inspectedItem by remember { mutableStateOf<DowItemDef?>(null) }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.62f))
                .clickable {
                    haptics.cardTap()
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .testTag("dow_board_hand_drawer"),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = DeadOfWinterPalette.FrostTableSlate,
                border = BorderStroke(1.8.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .guildNavBarSafePadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Style,
                            contentDescription = strings.hand,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.hand} (${strings.digit(handIds.size)})",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                            Text(
                                text = strings.t(
                                    "Tap any card to play, fuel-travel, equip, or contribute to Crisis",
                                    "هر کارت را برای بازی، حرکت با سوخت، تجهیز یا کمک به بحران لمس کنید",
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = DeadOfWinterPalette.GlacierIce,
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
                                .testTag("dow_board_hand_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                            )
                        }
                    }

                    // Horizontal tactile physical card fan
                    if (handIds.isEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.68f),
                            border = BorderStroke(1.dp, DeadOfWinterPalette.FrostTableBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.t(
                                    "Your hand is empty. Search Outer Locations to gather supplies.",
                                    "دست شما خالی است. برای جمع‌آوری تدارکات مکان‌های بیرونی را جست‌وجو کنید.",
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = DeadOfWinterPalette.GlacierIce,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    } else {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            itemsIndexed(handIds, key = { idx, id -> "${idx}_$id" }) { _, itemId ->
                                val item = DowContent.itemById(itemId) ?: return@itemsIndexed
                                val matchesCrisis = crisis != null && item.symbols.any { it in crisis.preventSymbols }
                                DowPhysicalItemCard(
                                    item = item,
                                    selected = itemId in selectedCardIds,
                                    matchesCrisis = matchesCrisis,
                                    strings = strings,
                                    onClick = {
                                        haptics.cardTap()
                                        inspectedItem = item
                                    },
                                )
                            }
                        }
                    }

                    // Bottom Crisis Contribution Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (selectedCardIds.isNotEmpty() && isMyTurn && crisis != null && viewer?.isExiled != true) {
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onAddSelectedToCrisis()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("dow_board_hand_contribute_selected_btn"),
                            ) {
                                Text(
                                    text = "${strings.addToCrisis} (${strings.digit(selectedCardIds.size)})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Black),
                                    color = IvoryCardSurface,
                                )
                            }
                        } else if (crisis != null) {
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDismiss()
                                    onOpenCrisisOverlay()
                                },
                                border = BorderStroke(1.2.dp, BurnishedGold),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 48.dp)
                                    .testTag("dow_board_hand_open_crisis_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = strings.t("Open Crisis Board", "باز کردن تابلو بحران"),
                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val activeItem = inspectedItem
    if (activeItem != null && viewer != null) {
        DowItemActionSheet(
            item = activeItem,
            state = state,
            viewer = viewer,
            actingSurvivor = selectedSurvivor,
            crisis = crisis,
            isMyTurn = isMyTurn,
            selectedForCrisis = activeItem.id in selectedCardIds,
            strings = strings,
            onDismiss = { inspectedItem = null },
            onPlay = { targetId ->
                onPlayItem(activeItem.id, targetId)
                inspectedItem = null
            },
            onMoveWithFuel = { itemId, destId ->
                onMoveWithFuel(itemId, destId)
                inspectedItem = null
                onDismiss()
            },
            onEquip = { targetId ->
                onPlayItem(activeItem.id, targetId)
                inspectedItem = null
            },
            onContributeToCrisis = {
                onAddCardsToCrisis(listOf(activeItem.id))
                inspectedItem = null
            },
            onToggleSelection = {
                onToggleCard(activeItem.id)
                inspectedItem = null
            },
        )
    }
}

private enum class DowBoardTableSection { OBJECTIVES, PLAYERS, LOG }

/**
 * Standalone Board Dossier Modal surfacing Main & Secret Objectives, Turn Order / Exile Council /
 * Host Kick, and the public Activity Chronicle — everything formerly buried inside the Command Deck footer.
 */
@Composable
fun DowBoardObjectivesAndTableSheet(
    state: DowGameState,
    viewer: DowPlayerState?,
    isMyTurn: Boolean,
    canHostKick: Boolean,
    strings: DowStrings,
    onOpenCrisisOverlay: () -> Unit,
    onOpenExileCouncil: () -> Unit,
    onKickPlayer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    var section by remember { mutableStateOf(DowBoardTableSection.OBJECTIVES) }
    val mainEval = remember(state) { DowEngine.evaluateMainObjective(state) }
    val secretObj = viewer?.secretObjectiveId?.let { DowContent.secretObjectiveById(it) }
    val secretProgress = remember(state, viewer?.id) {
        if (viewer != null && secretObj != null) {
            val eval = DowEngine.evaluateSecretObjective(state, viewer.id)
            if (eval?.complete == true) strings.t("Completed", "تکمیل‌شده") else strings.t("In progress", "در حال انجام")
        } else {
            ""
        }
    }

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.64f))
                .clickable {
                    haptics.cardTap()
                    onDismiss()
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 620.dp)
                    .clickable(enabled = false) {}
                    .testTag("dow_board_table_sheet"),
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = DeadOfWinterPalette.FrostTableSlate,
                border = BorderStroke(1.8.dp, BurnishedGold),
                shadowElevation = 18.dp,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .guildNavBarSafePadding()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.t("Colony Dossier & Table", "پرونده کلنی و میز"),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                                color = DeadOfWinterPalette.SnowdriftPaper,
                            )
                            Text(
                                text = if (strings.isPersian) mainEval.objective.titleFa else mainEval.objective.titleEn,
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
                                .testTag("dow_board_table_close_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = strings.close,
                                tint = DeadOfWinterPalette.SnowdriftPaper,
                            )
                        }
                    }

                    // Section selector pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = section == DowBoardTableSection.OBJECTIVES,
                            onClick = { section = DowBoardTableSection.OBJECTIVES },
                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.objective, maxLines = 1) },
                            modifier = Modifier.testTag("dow_board_sheet_tab_objectives"),
                        )
                        FilterChip(
                            selected = section == DowBoardTableSection.PLAYERS,
                            onClick = { section = DowBoardTableSection.PLAYERS },
                            leadingIcon = { Icon(Icons.Default.Groups, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.rivals, maxLines = 1) },
                            modifier = Modifier.testTag("dow_board_sheet_tab_players"),
                        )
                        FilterChip(
                            selected = section == DowBoardTableSection.LOG,
                            onClick = { section = DowBoardTableSection.LOG },
                            leadingIcon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(15.dp)) },
                            label = { Text(strings.log, maxLines = 1) },
                            modifier = Modifier.testTag("dow_board_sheet_tab_log"),
                        )
                    }

                    when (section) {
                        DowBoardTableSection.OBJECTIVES -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                // Main Objective Card
                                item(key = "main_obj") {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.85f),
                                        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.72f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Text(
                                                text = "${strings.t("MAIN OBJECTIVE", "هدف اصلی").uppercase()} · ${strings.ratio(mainEval.progress, mainEval.target)}",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Black,
                                                    letterSpacing = 0.8.sp,
                                                ),
                                                color = BurnishedGoldBright,
                                            )
                                            Text(
                                                text = if (strings.isPersian) {
                                                    mainEval.objective.goal.descriptionFa.ifBlank { strings.colonyEndures }
                                                } else {
                                                    mainEval.objective.goal.descriptionEn.ifBlank { strings.colonyEndures }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = DeadOfWinterPalette.SnowdriftPaper,
                                            )
                                            Text(
                                                text = "${strings.round} ${strings.ratio(state.round, state.maxRounds)} · ${strings.morale} ${strings.ratio(state.colony.morale, 10)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = DeadOfWinterPalette.GlacierIce,
                                            )
                                        }
                                    }
                                }

                                // Secret Objective tap-to-peek card
                                item(key = "secret_obj") {
                                    DowSecretObjectiveCard(
                                        objective = secretObj,
                                        isBetrayer = viewer?.isBetrayer == true,
                                        isExiled = viewer?.isExiled == true,
                                        progressText = secretProgress,
                                        strings = strings,
                                    )
                                }

                                if (state.currentCrisis() != null) {
                                    item(key = "open_crisis") {
                                        Button(
                                            onClick = {
                                                haptics.cardTap()
                                                onDismiss()
                                                onOpenCrisisOverlay()
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.CrisisHeaderCrimson),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Text(
                                                text = strings.t("Inspect Active Crisis", "بررسی بحران فعال"),
                                                color = IvoryCardSurface,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DowBoardTableSection.PLAYERS -> {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                items(state.players, key = { it.id }) { player ->
                                    val isCurrent = state.activePlayer()?.id == player.id
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isCurrent) {
                                            BurnishedGold.copy(alpha = 0.16f)
                                        } else {
                                            DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.78f)
                                        },
                                        border = BorderStroke(
                                            1.dp,
                                            if (isCurrent) BurnishedGoldBright else DeadOfWinterPalette.FrostTableBorder,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(DeadOfWinterPalette.standeeColor(player.colorIndex)),
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = buildString {
                                                        append(player.name)
                                                        if (player.id == viewer?.id) append(" (${strings.rivalsYou})")
                                                        if (player.isExiled) append(" · ${strings.rivalsExiled}")
                                                    },
                                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                                )
                                                Text(
                                                    text = "${strings.rivalsRoster(player.livingSurvivors().size, player.survivors.size)} · ${strings.rivalsHandCount(player.hand.size)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = DeadOfWinterPalette.GlacierIce,
                                                )
                                            }
                                            if (canHostKick && player.id != viewer?.id && !player.isBot) {
                                                IconButton(
                                                    onClick = { onKickPlayer(player.id) },
                                                    modifier = Modifier.size(44.dp),
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PersonRemove,
                                                        contentDescription = strings.t("Replace with Bot", "جایگزینی با ربات"),
                                                        tint = DeadOfWinterPalette.BiohazardCrimson,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (state.isBetrayalEnabled()) {
                                    item(key = "exile_council") {
                                        Button(
                                            onClick = {
                                                haptics.milestoneConfirm()
                                                onDismiss()
                                                onOpenExileCouncil()
                                            },
                                            enabled = isMyTurn || state.pendingExile != null,
                                            colors = ButtonDefaults.buttonColors(containerColor = DeadOfWinterPalette.ExilePurple),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = 48.dp)
                                                .testTag("dow_board_exile_council_btn"),
                                        ) {
                                            Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(
                                                text = strings.t("Open Exile Council", "گشودن شورای تبعید"),
                                                color = IvoryCardSurface,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        DowBoardTableSection.LOG -> {
                            val visibleLog = remember(state.log, viewer?.id) {
                                state.log
                                    .filter { it.privateToPlayerId == null || it.privateToPlayerId == viewer?.id }
                                    .asReversed()
                                    .take(40)
                            }
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f, fill = false),
                            ) {
                                if (visibleLog.isEmpty()) {
                                    item(key = "log_empty") {
                                        Text(
                                            text = strings.t("No events logged yet.", "هنوز رویدادی ثبت نشده است."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = DeadOfWinterPalette.GlacierIce,
                                        )
                                    }
                                } else {
                                    items(visibleLog, key = { it.id }) { entry ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = DeadOfWinterPalette.FrostTableNight.copy(alpha = 0.72f),
                                            border = BorderStroke(0.8.dp, DeadOfWinterPalette.FrostTableBorder),
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                Text(
                                                    text = "R${strings.digit(entry.round)}",
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 10.sp,
                                                    ),
                                                    color = BurnishedGoldBright,
                                                )
                                                Text(
                                                    text = entry.summary,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = DeadOfWinterPalette.SnowdriftPaper,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
