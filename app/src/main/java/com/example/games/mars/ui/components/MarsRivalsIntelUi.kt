package com.example.games.mars.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.ImperialJade
import com.example.core.theme.OnLacquerRed
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsDetailedVpBreakdown
import com.example.games.mars.engine.MarsPlayedCardHistoryItem
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.MarsTableauIntelHelper
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsTag
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.theme.MarsTokens

private fun formatProductionDelta(prod: Int): String =
    if (prod >= 0) "(+$prod)" else "($prod)"

private val TOP_ROW_RESOURCES = listOf(
    MarsResourceType.MC,
    MarsResourceType.STEEL,
    MarsResourceType.TITANIUM,
)

private val BOTTOM_ROW_RESOURCES = listOf(
    MarsResourceType.PLANTS,
    MarsResourceType.ENERGY,
    MarsResourceType.HEAT,
)

/**
 * Compact horizontal rival state & resource strip rendered directly inside the Research Draft
 * (and optional Research Buy) overlay so players see who they pass to, every rival's resources,
 * and a quick tag / played-cards glance.
 */
@Composable
fun MarsDraftRivalsIntelStrip(
    state: MarsMatchState,
    viewingPlayer: MarsPlayerState,
    strings: MarsStringBundle,
    onOpenFullIntel: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenPlayerIntel: ((String?) -> Unit)? = null,
) {
    val rivals = remember(state.players, state.generation, viewingPlayer.id) {
        MarsRulesEngine.orderedRivalsForDraft(state, viewingPlayer.id)
    }
    if (rivals.isEmpty()) return

    val passTargetId = remember(state.players, state.generation, viewingPlayer.id) {
        MarsRulesEngine.draftPassTargetPlayer(state, viewingPlayer.id)?.id
    }
    val vpByPlayer = remember(state) {
        MarsRulesEngine.calculateDetailedVpStandings(state).associateBy { it.summary.playerId }
    }

    Surface(
        color = MarsTokens.uiCopperTrackBg,
        modifier = modifier.fillMaxWidth(),
    ) {
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("mars_draft_rivals_strip"),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(rivals, key = { it.id }) { rival ->
                val tileCount = remember(state.hexes, rival.id) {
                    state.hexes.count { !it.isOffBoard && it.tileType != null && it.ownerId == rival.id }
                }
                val snapshot = remember(
                    state.structuredLog.size,
                    rival.playedCardIds,
                    rival.playedEventIds,
                    rival.corporationId,
                ) {
                    MarsTableauIntelHelper.buildPlayerSnapshot(state, rival)
                }
                val isPassTarget = state.phase == MarsPhase.MARS_RESEARCH_DRAFT && rival.id == passTargetId
                val liveVp = vpByPlayer[rival.id]?.summary?.totalVp ?: rival.tr
                DraftRivalSummaryCard(
                    rival = rival,
                    tileCount = tileCount,
                    liveVp = liveVp,
                    playedCount = snapshot.totalPlayedCards,
                    topTags = snapshot.nonZeroTags().take(4),
                    isPassTarget = isPassTarget,
                    strings = strings,
                    onClick = {
                        if (onOpenPlayerIntel != null) {
                            onOpenPlayerIntel(rival.id)
                        } else {
                            onOpenFullIntel()
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DraftRivalSummaryCard(
    rival: MarsPlayerState,
    tileCount: Int,
    liveVp: Int,
    playedCount: Int,
    topTags: List<Pair<MarsTag, Int>>,
    isPassTarget: Boolean,
    strings: MarsStringBundle,
    onClick: () -> Unit,
) {
    val corp = remember(rival.corporationId) { MarsCorpCatalog.get(rival.corporationId) }
    val rivalColor = Color(rival.colorHex)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (isPassTarget) 1.5.dp else 1.dp,
            color = if (isPassTarget) BurnishedGold else rivalColor.copy(alpha = 0.72f),
        ),
        shadowElevation = if (isPassTarget) 4.dp else 1.dp,
        modifier = Modifier
            .width(248.dp)
            .testTag("mars_draft_rival_card_${rival.id}"),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Header: Faction dot + Name/Corp + Optional Pass-To chip + TR pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(rivalColor),
                )
                Text(
                    text = "${rival.name} · ${corp.name(strings.isPersian)}",
                    fontFamily = MarsTokens.displayFont(strings.isPersian),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (isPassTarget) {
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = BurnishedGold.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, BurnishedGold),
                    ) {
                        Text(
                            text = strings.draftPassToBadge,
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(0.8.dp, MarsTokens.uiGoldBorder),
                ) {
                    Text(
                        text = "TR ${rival.tr}",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.uiAccentGold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = BurnishedGold.copy(alpha = 0.22f),
                    border = BorderStroke(0.8.dp, BurnishedGold),
                    modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("mars_draft_rival_vp_${rival.id}"),
                ) {
                    Text(
                        text = "$liveVp VP",
                        fontFamily = MarsTokens.telemetryMonoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        color = MarsTokens.uiAccentGold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                    )
                }
            }

            // Row 2: M€, Steel, Titanium + Hand count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TOP_ROW_RESOURCES.forEach { resType ->
                    CompactResourceReadout(
                        type = resType,
                        amount = rival.resources[resType],
                        prod = rival.production[resType],
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "${strings.draftHandShort} ${rival.handCardIds.size}",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            // Row 3: Plants, Energy, Heat + Tiles count
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                BOTTOM_ROW_RESOURCES.forEach { resType ->
                    CompactResourceReadout(
                        type = resType,
                        amount = rival.resources[resType],
                        prod = rival.production[resType],
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = "${strings.draftTilesShort} $tileCount",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            // Row 4: Played Cards count & top active Tags quick preview
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = "${strings.draftPlayedShort} $playedCount",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MarsTokens.uiAccentGold,
                    maxLines = 1,
                    softWrap = false,
                )
                if (topTags.isEmpty()) {
                    Text(
                        text = "· ${strings.draftNoTagsYet}",
                        fontFamily = MarsTokens.bodyFont(strings.isPersian),
                        fontSize = 8.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        topTags.forEach { (tag, count) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                MarsOfficialTagMedallion(tag = tag, size = 12.dp)
                                Text(
                                    text = "×$count",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    softWrap = false,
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
private fun CompactResourceReadout(
    type: MarsResourceType,
    amount: Int,
    prod: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        MarsOfficialResourceCube(type = type, size = 13.dp)
        Text(
            text = "$amount${formatProductionDelta(prod)}",
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Full-detail Players, Played Cards, Tags Breakdown & Resources inspector dialog shared by
 * the Research Draft / Buy overlay and the main telemetry HUD Rivals / Strip controls.
 */
@Composable
fun MarsRivalsDetailDialog(
    state: MarsMatchState,
    viewingPlayerId: String,
    strings: MarsStringBundle,
    onDismiss: () -> Unit,
    initialFocusPlayerId: String? = null,
    initialSelectedTag: MarsTag? = null,
    canHostKick: Boolean = false,
    onKickPlayerToBot: (String) -> Unit = {},
) {
    val haptics = rememberBoardHaptics()
    val orderedPlayers = remember(state.players, state.generation, viewingPlayerId) {
        val rivals = MarsRulesEngine.orderedRivalsForDraft(state, viewingPlayerId)
        val self = state.playerById(viewingPlayerId)
        rivals + listOfNotNull(self)
    }
    val passTargetId = remember(state.players, state.generation, viewingPlayerId) {
        MarsRulesEngine.draftPassTargetPlayer(state, viewingPlayerId)?.id
    }
    val vpByPlayer = remember(state) {
        MarsRulesEngine.calculateDetailedVpStandings(state).associateBy { it.summary.playerId }
    }

    var focusedPlayerId by remember(initialFocusPlayerId, orderedPlayers) {
        mutableStateOf(initialFocusPlayerId?.takeIf { id -> orderedPlayers.any { it.id == id } })
    }
    var inspectingCardItem by remember { mutableStateOf<Pair<String, MarsPlayedCardHistoryItem>?>(null) }

    val visiblePlayers = remember(orderedPlayers, focusedPlayerId) {
        if (focusedPlayerId == null) orderedPlayers
        else orderedPlayers.filter { it.id == focusedPlayerId }
    }
    val tableTagTotals = remember(state.players) {
        MarsTableauIntelHelper.tableWideTagCounts(state)
            .entries
            .filter { it.value > 0 }
            .map { it.key to it.value }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.8.dp, MarsTokens.TrackCopperLight),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .heightIn(max = 680.dp)
                .widthIn(max = 580.dp)
                .testTag("mars_rivals_detail_dialog"),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Copper Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                listOf(MarsTokens.TrackCopperDark, MarsTokens.TrackCopperMid, MarsTokens.TrackCopperDark),
                            ),
                        )
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Groups,
                        contentDescription = null,
                        tint = MarsTokens.ParchmentEdgeHighlight,
                        modifier = Modifier.size(22.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.rivalsDialogTitle,
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.ParchmentEdgeHighlight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${strings.genShort} ${state.generation} · ${state.temperature}°C · ${state.oxygen}% O₂ · ${state.oceansPlaced}/9",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = MarsTokens.TrackCopperSheen,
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
                            .testTag("mars_rivals_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.logCloseLabel,
                            tint = MarsTokens.ParchmentEdgeHighlight,
                        )
                    }
                }

                // Player Filter Chip Strip (All | You | Each Rival)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlayerFocusChip(
                        label = "${strings.allPlayersFilter} (${orderedPlayers.size})",
                        selected = focusedPlayerId == null,
                        accentColor = BurnishedGoldBright,
                        tag = "mars_rivals_filter_all",
                        onClick = {
                            haptics.cardTap()
                            focusedPlayerId = null
                        },
                    )
                    orderedPlayers.forEach { p ->
                        val isSelf = p.id == viewingPlayerId
                        val label = if (isSelf) "${strings.logYouBadge} · ${p.name}" else p.name
                        PlayerFocusChip(
                            label = label,
                            selected = focusedPlayerId == p.id,
                            accentColor = Color(p.colorHex),
                            tag = "mars_rivals_filter_${p.id}",
                            onClick = {
                                haptics.cardTap()
                                focusedPlayerId = if (focusedPlayerId == p.id) null else p.id
                            },
                        )
                    }
                }

                // Table-Wide Active Tags Summary Bar (when viewing All players and any tags exist)
                if (focusedPlayerId == null && tableTagTotals.isNotEmpty() && orderedPlayers.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                            .testTag("mars_rivals_table_tags_summary"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${strings.tableTotalTagsLabel}:",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            softWrap = false,
                        )
                        tableTagTotals.forEach { (tag, count) ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                MarsOfficialTagMedallion(tag = tag, size = 13.dp)
                                Text(
                                    text = "${strings.tagLabel(tag)} ×$count",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MarsTokens.uiBorder.copy(alpha = 0.25f))
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .testTag("mars_rivals_detail_list"),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(visiblePlayers, key = { it.id }) { p ->
                        val cardInitialTag = if (initialFocusPlayerId == null || initialFocusPlayerId == p.id) {
                            initialSelectedTag
                        } else null
                        RivalDetailCard(
                            state = state,
                            player = p,
                            vpBreakdown = vpByPlayer[p.id],
                            isSelf = p.id == viewingPlayerId,
                            isPassTarget = state.phase == MarsPhase.MARS_RESEARCH_DRAFT && p.id == passTargetId,
                            isFocusedSinglePlayer = focusedPlayerId == p.id,
                            initialSelectedTag = cardInitialTag,
                            strings = strings,
                            canHostKick = canHostKick,
                            onKickPlayerToBot = onKickPlayerToBot,
                            onInspectCard = { item -> inspectingCardItem = p.name to item },
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    BeveledLacquerCtaButton(
                        onClick = onDismiss,
                        shimmer = false,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_rivals_footer_close_btn"),
                    ) {
                        Text(
                            text = strings.logCloseLabel,
                            fontFamily = MarsTokens.displayFont(strings.isPersian),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            color = OnLacquerRed,
                        )
                    }
                }
            }
        }
    }

    inspectingCardItem?.let { (ownerName, item) ->
        MarsProjectCardInspectDialog(
            card = item.spec,
            strings = strings,
            ownerName = ownerName,
            generationPlayed = item.generationPlayed,
            storedResources = item.storedResources,
            onDismiss = { inspectingCardItem = null },
        )
    }
}

@Composable
private fun PlayerFocusChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor.copy(alpha = 0.24f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 0.9.dp,
            color = if (selected) accentColor else MarsTokens.uiBorder.copy(alpha = 0.45f),
        ),
        modifier = Modifier.testTag(tag),
    ) {
        Text(
            text = label,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun RivalDetailCard(
    state: MarsMatchState,
    player: MarsPlayerState,
    vpBreakdown: MarsDetailedVpBreakdown?,
    isSelf: Boolean,
    isPassTarget: Boolean,
    isFocusedSinglePlayer: Boolean,
    initialSelectedTag: MarsTag?,
    strings: MarsStringBundle,
    canHostKick: Boolean = false,
    onKickPlayerToBot: (String) -> Unit = {},
    onInspectCard: (MarsPlayedCardHistoryItem) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val corp = remember(player.corporationId) { MarsCorpCatalog.get(player.corporationId) }
    val playerColor = Color(player.colorHex)
    val corpAccent = Color(corp.accentHex)
    val tileCount = remember(state.hexes, player.id) {
        state.hexes.count { !it.isOffBoard && it.tileType != null && it.ownerId == player.id }
    }
    val snapshot = remember(
        state.structuredLog.size,
        player.playedCardIds,
        player.playedEventIds,
        player.corporationId,
        player.cardResources,
    ) {
        MarsTableauIntelHelper.buildPlayerSnapshot(state, player)
    }

    var selectedTag by remember(player.id, initialSelectedTag) { mutableStateOf(initialSelectedTag) }
    var categoryFilter by remember(player.id) { mutableIntStateOf(0) } // 0=All, 1=Blue, 2=Green, 3=Events
    var isPlayedExpanded by remember(player.id, isFocusedSinglePlayer, initialSelectedTag, snapshot.totalPlayedCards) {
        mutableStateOf(
            isFocusedSinglePlayer || initialSelectedTag != null || snapshot.totalPlayedCards in 1..6,
        )
    }

    val filteredPlayedCards = remember(snapshot, selectedTag, categoryFilter) {
        val base = if (selectedTag != null) {
            snapshot.cardsContributingTag(selectedTag!!)
        } else {
            snapshot.playedCardsHistory
        }
        val catFiltered = when (categoryFilter) {
            1 -> base.filter { it.spec.category == MarsCardCategory.ACTIVE_BLUE }
            2 -> base.filter { it.spec.category == MarsCardCategory.AUTOMATED_GREEN }
            3 -> base.filter { it.isEvent }
            else -> base
        }
        catFiltered.reversed()
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            width = if (isPassTarget || isSelf) 1.4.dp else 1.1.dp,
            color = when {
                isPassTarget -> BurnishedGold
                isSelf -> ImperialJade
                else -> playerColor.copy(alpha = 0.78f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mars_rival_detail_card_${player.id}"),
    ) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .fillMaxHeight()
                    .background(playerColor),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 11.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                // Header: Avatar + Name + Role/Pass badge + Disconnect/Kick + TR
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = player.avatarId,
                        ringColor = playerColor,
                        size = 30.dp,
                        isActive = state.activePlayer?.id == player.id,
                        isBot = player.isBot,
                    )
                    Text(
                        text = player.name,
                        fontFamily = MarsTokens.displayFont(strings.isPersian),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (isPassTarget) {
                        RivalBadgePill(
                            text = strings.draftPassToBadge,
                            accent = BurnishedGold,
                        )
                    } else {
                        RivalBadgePill(
                            text = if (isSelf) strings.logYouBadge else strings.logRivalBadge,
                            accent = if (isSelf) ImperialJade else playerColor,
                        )
                    }
                    if (player.disconnectedAtEpochMs != null && !player.isBot) {
                        RivalBadgePill(
                            text = if (strings.isPersian) "قطع ارتباط" else "OFFLINE",
                            accent = MaterialTheme.colorScheme.error,
                        )
                    } else if (player.isBot && player.replacedByBotFromHuman) {
                        RivalBadgePill(
                            text = if (strings.isPersian) "ربات جایگزین" else "BOT TAKEOVER",
                            accent = BurnishedGold,
                        )
                    }
                    if (canHostKick && !isSelf && !player.isBot && state.phase != MarsPhase.MARS_GAME_OVER) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onKickPlayerToBot(player.id)
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .heightIn(min = 36.dp)
                                .testTag("mars_kick_player_${player.id}"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartToy,
                                contentDescription = if (strings.isPersian) "سپردن به ربات" else "Replace with Bot",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    if (state.phase == MarsPhase.MARS_RESEARCH_DRAFT) {
                        val locked = player.draftSubmittedPickId != null || player.draftPackIds.isEmpty()
                        RivalBadgePill(
                            text = if (locked) strings.draftReadyStatus else strings.draftPickingStatus,
                            accent = if (locked) ImperialJade else MarsTokens.TrackCopperLight,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, BurnishedGold),
                    ) {
                        Text(
                            text = "TR ${player.tr}",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    vpBreakdown?.let { vp ->
                        Surface(
                            shape = RoundedCornerShape(7.dp),
                            color = BurnishedGold.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BurnishedGoldBright),
                            modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("mars_player_vp_total_${player.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = MarsTokens.uiAccentGold,
                                    modifier = Modifier.size(11.dp),
                                )
                                Text(
                                    text = "#${vp.summary.rank} · ${vp.summary.totalVp} VP",
                                    fontFamily = MarsTokens.telemetryMonoFont(),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MarsTokens.uiAccentGold,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Corporation strip (with Corporation tags visible!)
                Surface(
                    shape = RoundedCornerShape(9.dp),
                    color = corpAccent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, corpAccent.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = corp.name(strings.isPersian),
                                fontFamily = MarsTokens.displayFont(strings.isPersian),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (corp.tags.isNotEmpty()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    corp.tags.forEach { tag ->
                                        MarsOfficialTagMedallion(tag = tag, size = 15.dp)
                                    }
                                }
                            }
                        }
                        Text(
                            text = corp.ability(strings.isPersian),
                            fontFamily = MarsTokens.bodyFont(strings.isPersian),
                            fontSize = 10.5.sp,
                            lineHeight = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // 3x2 Resource Stockpile + Production Grid
                listOf(TOP_ROW_RESOURCES, BOTTOM_ROW_RESOURCES).forEach { rowTypes ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rowTypes.forEach { resType ->
                            DetailResourceCell(
                                type = resType,
                                amount = player.resources[resType],
                                prod = player.production[resType],
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // State Summary Counters (Hand / Played / Tiles)
                Text(
                    text = "${strings.draftHandShort}: ${player.handCardIds.size} · ${strings.draftPlayedShort}: ${snapshot.totalPlayedCards} · ${strings.draftTilesShort}: $tileCount",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                // Interactive Named Tag Breakdown (Jovian, Earth, Building, Science, Event, + All 11 Toggle)
                MarsPlayerTagCounterSection(
                    snapshot = snapshot,
                    strings = strings,
                    selectedTag = selectedTag,
                    onSelectTag = { nextTag ->
                        selectedTag = nextTag
                        if (nextTag != null) {
                            isPlayedExpanded = true
                        }
                    },
                    tagPrefix = "mars_player_${player.id}",
                )

                // Expandable Played Cards & History Section
                Surface(
                    onClick = {
                        haptics.cardTap()
                        isPlayedExpanded = !isPlayedExpanded
                    },
                    shape = RoundedCornerShape(9.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                    border = BorderStroke(0.9.dp, MarsTokens.uiGoldBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("mars_player_played_toggle_${player.id}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${strings.playedCardsSectionTitle} (${filteredPlayedCards.size}/${snapshot.totalPlayedCards})",
                            fontFamily = MarsTokens.telemetryMonoFont(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            color = MarsTokens.uiAccentGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = if (isPlayedExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = MarsTokens.uiAccentGold,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                if (isPlayedExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mars_player_played_cards_${player.id}"),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (snapshot.totalPlayedCards > 0) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                val cats = listOf(
                                    0 to strings.filterAllCards,
                                    1 to strings.filterActiveBlue,
                                    2 to strings.filterAutomatedGreen,
                                    3 to strings.filterEventsRed,
                                )
                                cats.forEach { (idx, label) ->
                                    PlayerFocusChip(
                                        label = label,
                                        selected = categoryFilter == idx,
                                        accentColor = when (idx) {
                                            1 -> MarsTokens.CardActiveBlue
                                            2 -> MarsTokens.CardAutomatedGreen
                                            3 -> MarsTokens.CardEventRed
                                            else -> BurnishedGoldBright
                                        },
                                        tag = "mars_player_${player.id}_cat_$idx",
                                        onClick = {
                                            haptics.cardTap()
                                            categoryFilter = idx
                                        },
                                    )
                                }
                            }
                        }

                        if (selectedTag != null && snapshot.corporationProvidesTag(selectedTag!!)) {
                            Text(
                                text = "${strings.corpTagSourceNote}: ${corp.name(strings.isPersian)}",
                                fontFamily = MarsTokens.telemetryMonoFont(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = ImperialJade,
                            )
                        }

                        if (filteredPlayedCards.isEmpty()) {
                            Text(
                                text = strings.noPlayedCardsYet,
                                fontFamily = MarsTokens.bodyFont(strings.isPersian),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 3.dp),
                            )
                        } else {
                            filteredPlayedCards.forEach { item ->
                                MarsPlayedCardHistoryRow(
                                    item = item,
                                    ownerId = player.id,
                                    strings = strings,
                                    onInspect = onInspectCard,
                                )
                            }
                        }
                    }
                }

                // Live Current Victory Points Breakdown by Source (placed below Tags/Played Cards to keep intel above fold)
                vpBreakdown?.let { vp ->
                    HorizontalDivider(
                        color = MarsTokens.uiGoldBorder.copy(alpha = 0.45f),
                        thickness = 0.8.dp,
                    )
                    MarsVpBreakdownPanel(
                        detailed = vp,
                        strings = strings,
                        isLiveMidGame = state.phase != MarsPhase.MARS_GAME_OVER,
                        isSoloMode = state.isSolo,
                        defaultSourcesExpanded = isFocusedSinglePlayer,
                        modifier = Modifier.testTag("mars_player_vp_breakdown_${player.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun RivalBadgePill(
    text: String,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.2f),
        border = BorderStroke(0.8.dp, accent),
    ) {
        Text(
            text = text,
            fontFamily = MarsTokens.telemetryMonoFont(),
            fontSize = 8.5.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
        )
    }
}

@Composable
private fun DetailResourceCell(
    type: MarsResourceType,
    amount: Int,
    prod: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.8.dp, MarsTokens.uiBorder.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            MarsOfficialResourceCube(type = type, size = 16.dp)
            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Text(
                    text = "$amount",
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Black,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    softWrap = false,
                )
                Text(
                    text = formatProductionDelta(prod),
                    fontFamily = MarsTokens.telemetryMonoFont(),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = MarsTokens.uiAccentGold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}
