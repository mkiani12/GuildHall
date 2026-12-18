package com.example.games.catan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Route
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.CatanPalette
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GlowingBrassProgressBar
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildChangePopBox
import com.example.core.ui.LiveBeaconDot
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanCosts
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.ui.CatanStrings
import com.example.games.catan.viewmodel.CatanBuildTool

/**
 * Right-hand Command Rail for landscape Catan Classic:
 * - Gilded turn guidance banner with live beacon
 * - Player scoreboard cards with VP progress meters, animated counters, and special crests
 * - Direct Tap-on-Board Build tools with resource cost pips
 * - 2.5D beveled lacquer Roll Dice / End Turn CTAs
 */
@Composable
fun CatanRightCommandRail(
    state: CatanGameState,
    viewingPlayer: CatanPlayerState,
    isMyTurn: Boolean,
    selectedBuildTool: CatanBuildTool,
    isPersian: Boolean,
    onRollDice: () -> Unit,
    onEndTurn: () -> Unit,
    onSelectBuildTool: (CatanBuildTool) -> Unit,
    onBuyDevCard: () -> Unit,
    onOpenTradeDrawer: () -> Unit,
    onOpenDevCards: () -> Unit,
    onUndoSetup: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val active = state.activePlayer
    val canBuildNow = isMyTurn && state.phase == CatanPhase.MAIN_TURN
    val canPlayKnightPreRoll = isMyTurn && state.phase == CatanPhase.PRE_ROLL &&
        CatanEngine.canPlayDevCardType(state, viewingPlayer.id, CatanDevCardType.KNIGHT)

    val canAffordRoad = canBuildNow && viewingPlayer.hasResources(CatanCosts.ROAD) &&
        CatanEngine.legalRoadEdges(state, viewingPlayer.id).isNotEmpty()
    val canAffordSettle = canBuildNow && viewingPlayer.hasResources(CatanCosts.SETTLEMENT) &&
        CatanEngine.legalSettlementVertices(state, viewingPlayer.id).isNotEmpty()
    val canAffordCity = canBuildNow && viewingPlayer.hasResources(CatanCosts.CITY) &&
        CatanEngine.legalCityVertices(state, viewingPlayer.id).isNotEmpty()
    val canBuyDev = canBuildNow && viewingPlayer.hasResources(CatanCosts.DEV_CARD) && state.devDeck.isNotEmpty()

    Surface(
        color = CatanPalette.RailSurface.copy(alpha = 0.97f),
        border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxHeight()
            .navigationBarsPadding()
            .testTag("catan_right_command_rail"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CatanPalette.RailSurfaceDeep,
                            CatanPalette.RailSurface,
                        ),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            // 1. Turn Guidance Banner
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CatanPalette.RailCardElevated,
                border = BorderStroke(
                    1.2.dp,
                    if (isMyTurn) CatanPalette.CompassGold.copy(alpha = 0.80f)
                    else CatanPalette.CompassGoldMuted.copy(alpha = 0.35f),
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("catan_phase_prompt_banner"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    if (isMyTurn) {
                        LiveBeaconDot(
                            color = CatanPalette.CompassGold,
                            size = 6.dp,
                        )
                    }
                    Text(
                        text = CatanStrings.phasePrompt(
                            phase = state.phase,
                            activeName = active.name,
                            isMyTurn = isMyTurn,
                            freeRoads = state.freeRoadsRemaining,
                            fa = isPersian,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isMyTurn) CatanPalette.CompassGold else CatanPalette.WarmSubtext,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 2. Compact Scoreboard Cards
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                state.players.forEach { player ->
                    val isActiveSeat = player.id == active.id
                    val isViewer = player.id == viewingPlayer.id
                    val vp = if (isViewer) state.totalVictoryPoints(player.id) else state.visibleVictoryPoints(player.id)
                    val roadLen = CatanEngine.longestRoadLengthForPlayer(state, player.id)
                    CatanPlayerScoreRow(
                        player = player,
                        vp = vp,
                        targetVp = state.rules.targetVictoryPoints,
                        roadLen = roadLen,
                        hasLongestRoad = state.longestRoadHolderId == player.id,
                        hasLargestArmy = state.largestArmyHolderId == player.id,
                        hasHarborMaster = state.rules.harborMasterEnabled && state.harborMasterHolderId == player.id,
                        isActive = isActiveSeat,
                        isViewer = isViewer,
                        isPersian = isPersian,
                    )
                }
            }

            BrassOrnamentDivider(color = CatanPalette.CompassGold.copy(alpha = 0.45f))

            // 3. Direct Tap-on-Board Build & Action Grid (2x3)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CatanBuildToolPill(
                        label = CatanStrings.road(isPersian),
                        costGlyphs = "🌲🧱",
                        icon = Icons.Default.Route,
                        selected = selectedBuildTool == CatanBuildTool.ROAD || state.phase == CatanPhase.ROAD_BUILDING_FREE,
                        enabled = canAffordRoad || (isMyTurn && state.phase == CatanPhase.ROAD_BUILDING_FREE),
                        onClick = {
                            haptics.cardTap()
                            onSelectBuildTool(CatanBuildTool.ROAD)
                        },
                        testTag = "catan_build_road_btn",
                        modifier = Modifier.weight(1f),
                    )
                    CatanBuildToolPill(
                        label = CatanStrings.settlement(isPersian),
                        costGlyphs = "🌲🧱🐑🌾",
                        icon = Icons.Default.Home,
                        selected = selectedBuildTool == CatanBuildTool.SETTLEMENT,
                        enabled = canAffordSettle,
                        onClick = {
                            haptics.cardTap()
                            onSelectBuildTool(CatanBuildTool.SETTLEMENT)
                        },
                        testTag = "catan_build_settlement_btn",
                        modifier = Modifier.weight(1f),
                    )
                    CatanBuildToolPill(
                        label = CatanStrings.city(isPersian),
                        costGlyphs = "🌾🌾⛰⛰⛰",
                        icon = Icons.Default.LocationCity,
                        selected = selectedBuildTool == CatanBuildTool.CITY,
                        enabled = canAffordCity,
                        onClick = {
                            haptics.cardTap()
                            onSelectBuildTool(CatanBuildTool.CITY)
                        },
                        testTag = "catan_build_city_btn",
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CatanBuildToolPill(
                        label = "${CatanStrings.buyDev(isPersian)} (${state.devDeck.size})",
                        costGlyphs = "🐑🌾⛰",
                        icon = Icons.Default.AutoAwesome,
                        selected = false,
                        enabled = canBuyDev,
                        onClick = {
                            haptics.drawTiles()
                            onBuyDevCard()
                        },
                        testTag = "catan_buy_dev_btn",
                        modifier = Modifier.weight(1f),
                    )
                    CatanBuildToolPill(
                        label = CatanStrings.trade(isPersian),
                        costGlyphs = "⚓ ⇄",
                        icon = Icons.Default.SwapHoriz,
                        selected = false,
                        enabled = canBuildNow,
                        onClick = {
                            haptics.cardTap()
                            onOpenTradeDrawer()
                        },
                        testTag = "catan_open_trade_btn",
                        modifier = Modifier.weight(1f),
                    )
                    val devCount = viewingPlayer.devCards.count { !it.played }
                    CatanBuildToolPill(
                        label = "${CatanStrings.devCards(isPersian)} ($devCount)",
                        costGlyphs = if (devCount > 0) "★ ×$devCount" else "",
                        icon = Icons.Default.Style,
                        selected = false,
                        enabled = devCount > 0 && (canBuildNow || canPlayKnightPreRoll),
                        onClick = {
                            haptics.cardTap()
                            onOpenDevCards()
                        },
                        testTag = "catan_open_dev_cards_btn",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // 4. Primary Turn Action CTA (2.5D Beveled Roll Dice or End Turn)
            when {
                isMyTurn && state.phase == CatanPhase.PRE_ROLL -> {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.diceRoll()
                            onRollDice()
                        },
                        accentStart = CatanPalette.CompassGold,
                        accentEnd = CatanPalette.BrassFrameInner,
                        bevelBottomColor = CatanPalette.BrassFrameOuter,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_roll_dice_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Casino,
                            contentDescription = null,
                            tint = CatanPalette.ParlorInk,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = CatanStrings.rollDice(isPersian),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.ParlorInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                isMyTurn && state.phase == CatanPhase.MAIN_TURN -> {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onEndTurn()
                        },
                        shimmer = false,
                        accentStart = CatanPalette.PositiveEmerald,
                        accentEnd = CatanPalette.PositiveEmeraldDark,
                        bevelBottomColor = CatanPalette.ForestCanopy,
                        cornerRadius = 14.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_end_turn_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = CatanPalette.WarmIvory,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = CatanStrings.endTurn(isPersian),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                isMyTurn && (state.phase == CatanPhase.SETUP_ROAD_1 || state.phase == CatanPhase.SETUP_ROAD_2) &&
                    state.lastSetupSnapshot != null && onUndoSetup != null -> {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onUndoSetup()
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.3.dp, CatanPalette.CompassGold.copy(alpha = 0.82f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("catan_undo_setup_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Undo,
                            contentDescription = CatanStrings.undoSettlement(isPersian),
                            tint = CatanPalette.CompassGold,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = CatanStrings.undoSettlement(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.CompassGold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                else -> {
                    OutlinedButton(
                        onClick = {},
                        enabled = false,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text(
                            text = CatanStrings.phasePrompt(
                                phase = state.phase,
                                activeName = active.name,
                                isMyTurn = isMyTurn,
                                freeRoads = state.freeRoadsRemaining,
                                fa = isPersian,
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = CatanPalette.WarmSubtext,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatanPlayerScoreRow(
    player: CatanPlayerState,
    vp: Int,
    targetVp: Int,
    roadLen: Int,
    hasLongestRoad: Boolean,
    hasLargestArmy: Boolean,
    hasHarborMaster: Boolean = false,
    isActive: Boolean,
    isViewer: Boolean,
    isPersian: Boolean,
) {
    val pieceColor = CatanPalette.playerPieceColor(player.colorIndex)
    val vpProgress = (vp.toFloat() / targetVp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isActive) CatanPalette.RailCardElevated else CatanPalette.RailCardSurface,
        border = BorderStroke(
            width = if (isActive) 1.5.dp else 1.dp,
            color = if (isActive) pieceColor else CatanPalette.CompassGoldMuted.copy(alpha = 0.25f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = player.avatarId,
                    ringColor = pieceColor,
                    size = 34.dp,
                    isActive = isActive,
                    isBot = player.effectiveBot(),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = player.name,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isActive || isViewer) FontWeight.Bold else FontWeight.Medium,
                            color = CatanPalette.WarmIvory,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (hasLongestRoad) {
                            Icon(
                                imageVector = Icons.Default.Route,
                                contentDescription = CatanStrings.longestRoad(isPersian),
                                tint = CatanPalette.CompassGold,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (hasLargestArmy) {
                            Icon(
                                imageVector = Icons.Default.MilitaryTech,
                                contentDescription = CatanStrings.largestArmy(isPersian),
                                tint = CatanPalette.CompassGold,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        if (hasHarborMaster) {
                            Icon(
                                imageVector = Icons.Default.Anchor,
                                contentDescription = CatanStrings.harborMasterShort(isPersian),
                                tint = CatanPalette.HarborMasterTeal,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Text(
                            text = if (isPersian) "کارت ${player.totalResourceCount()}" else "${player.totalResourceCount()} res",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatanPalette.WarmSubtext,
                        )
                        Text(
                            text = if (isPersian) "جاده $roadLen" else "Rd $roadLen",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatanPalette.WarmSubtext,
                        )
                        Text(
                            text = if (isPersian) "شوالیه ${player.knightsPlayed}" else "Kn ${player.knightsPlayed}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CatanPalette.WarmSubtext,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pieceColor.copy(alpha = 0.24f),
                    border = BorderStroke(1.dp, pieceColor.copy(alpha = 0.85f)),
                ) {
                    GuildAnimatedCounterText(
                        numericValue = vp,
                        formattedText = "$vp/$targetVp",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = CatanPalette.WarmIvory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }

            // Subtle gilded VP progression track
            GlowingBrassProgressBar(
                progress = vpProgress,
                height = 4.dp,
                trackColor = CatanPalette.RailSurfaceDeep,
                fillStart = pieceColor.copy(alpha = 0.85f),
                fillEnd = CatanPalette.CompassGold,
            )
        }
    }
}

@Composable
private fun CatanBuildToolPill(
    label: String,
    costGlyphs: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val bg = when {
        selected -> CatanPalette.CompassGold
        enabled -> CatanPalette.RailCardElevated
        else -> CatanPalette.RailCardSurface.copy(alpha = 0.55f)
    }
    val fg = when {
        selected -> CatanPalette.ParlorInk
        enabled -> CatanPalette.WarmIvory
        else -> CatanPalette.WarmSubtext.copy(alpha = 0.42f)
    }
    val border = when {
        selected -> CatanPalette.CompassGold
        enabled -> CatanPalette.CompassGoldMuted.copy(alpha = 0.72f)
        else -> CatanPalette.CompassGoldMuted.copy(alpha = 0.18f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = bg,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, border),
        modifier = modifier
            .heightIn(min = 50.dp)
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (costGlyphs.isNotEmpty()) {
                Text(
                    text = costGlyphs,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = if (selected) CatanPalette.ParlorInk.copy(alpha = 0.85f) else CatanPalette.CompassGold.copy(alpha = if (enabled) 0.92f else 0.35f),
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}

/**
 * Tactile bottom Resource Hand Strip anchored over the island map within navigationBarsPadding().
 * Features resource glyphs, animated count pop feedback, and harbor rate highlights.
 */
@Composable
fun CatanResourceHandStrip(
    state: CatanGameState,
    player: CatanPlayerState,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
    onOpenTrade: (() -> Unit)? = null,
) {
    val haptics = rememberBoardHaptics()
    val stripShape = RoundedCornerShape(16.dp)
    val stripContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CatanResource.entries.forEach { res ->
                val count = player.resourceCount(res)
                val rate = CatanEngine.bestMaritimeRate(state, player.id, res)
                val color = catanResourceColor(res)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = if (count > 0) 0.90f else 0.32f),
                    border = BorderStroke(
                        if (rate < 4) 1.3.dp else 1.dp,
                        if (rate < 4) CatanPalette.CompassGold else CatanPalette.ParlorParchment.copy(alpha = 0.42f),
                    ),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = catanResourceGlyph(res),
                            fontSize = 11.sp,
                        )
                        Text(
                            text = CatanStrings.resourceShort(res, isPersian),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CatanPalette.HarborSailIvory,
                        )
                        GuildChangePopBox(triggerKey = count, peakScale = 1.24f) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .background(CatanPalette.RailSurfaceDeep.copy(alpha = 0.72f), CircleShape)
                                    .padding(horizontal = 6.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = count.toString(),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (count > 0) CatanPalette.ParlorParchment else CatanPalette.WarmSubtext.copy(alpha = 0.65f),
                                )
                            }
                        }
                        if (rate < 4) {
                            val shipGlyph = if (rate == 2) "⛵" else "⚓"
                            val canUsePortNow = count >= rate
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (canUsePortNow) CatanPalette.CompassGold.copy(alpha = 0.26f) else CatanPalette.RailSurfaceDeep.copy(alpha = 0.78f),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (canUsePortNow) CatanPalette.HarborActiveAura else CatanPalette.CompassGold.copy(alpha = 0.55f),
                                ),
                            ) {
                                Text(
                                    text = "$shipGlyph$rate:1",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (canUsePortNow) CatanPalette.HarborActiveAura else CatanPalette.CompassGold,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (onOpenTrade != null) {
        Surface(
            onClick = {
                haptics.cardTap()
                onOpenTrade()
            },
            shape = stripShape,
            color = CatanPalette.RailSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
            modifier = modifier
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .heightIn(min = 48.dp)
                .testTag("catan_resource_hand_strip"),
            content = stripContent,
        )
    } else {
        Surface(
            shape = stripShape,
            color = CatanPalette.RailSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.2.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.65f)),
            shadowElevation = 8.dp,
            modifier = modifier
                .navigationBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .testTag("catan_resource_hand_strip"),
            content = stripContent,
        )
    }
}

fun catanResourceColor(res: CatanResource): Color = when (res) {
    CatanResource.LUMBER -> CatanPalette.ResLumber
    CatanResource.BRICK -> CatanPalette.ResBrick
    CatanResource.WOOL -> CatanPalette.ResWool
    CatanResource.GRAIN -> CatanPalette.ResGrain
    CatanResource.ORE -> CatanPalette.ResOre
}
