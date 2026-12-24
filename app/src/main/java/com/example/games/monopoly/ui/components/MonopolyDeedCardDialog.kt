package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Train
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.EspressoText
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.OnImperialJade
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPropertyState
import com.example.games.monopoly.model.MonopolySpaceSpec
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.ui.MonopolyStrings

private val DeedDialogScrim = MahoganyInk.copy(alpha = 0.76f)

/**
 * Heirloom Vintage Parchment Property Title Deed modal card for Monopoly Classic.
 * Adapts to 2-column ledger layout on wide landscape viewports and vertical scroll on compact width.
 * Includes active-tier rent schedule, color-set ownership strip, detailed building & sellback
 * breakdown, mortgage loan + 10% bank interest ledger, angled MORTGAGED rubber stamp, and live
 * property management controls.
 */
@Composable
fun MonopolyDeedInspectorDialog(
    state: MonopolyGameState,
    spaceIndex: Int,
    canManage: Boolean,
    activePlayerId: String?,
    isPersian: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val spec = MonopolyBoardData.space(spaceIndex)
    val prop = state.properties[spaceIndex]
    val owner = state.playerById(prop?.ownerId)
    val isOwnerActive = canManage && activePlayerId != null && owner?.id == activePlayerId
    val isMortgaged = prop?.mortgaged == true
    val groupMembers = MonopolyBoardData.spacesByGroup[spec.group].orEmpty()
    val ownsFullSet = owner != null && spec.group.isBuildableStreet() &&
        MonopolyEngine.ownsFullColorGroup(state, owner.id, spec.group)
    val ownedInGroupCount = if (owner != null) {
        groupMembers.count { state.properties[it.index]?.ownerId == owner.id }
    } else 0
    val ownedRailroads = if (owner != null && spec.type == MonopolySpaceType.RAILROAD) {
        MonopolyBoardData.railroadIndices.count { state.properties[it]?.ownerId == owner.id }
    } else 0
    val ownedUtilities = if (owner != null && spec.type == MonopolySpaceType.UTILITY) {
        MonopolyBoardData.utilityIndices.count { state.properties[it]?.ownerId == owner.id }
    } else 0

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = DeedDialogScrim,
    ) {
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            val useTwoColumn = spec.isBuyable && maxWidth >= 540.dp
            val cardMaxWidth = if (useTwoColumn) 650.dp else 390.dp

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = if (isMortgaged) MonopolyPalette.BoardTileMortgaged else MonopolyPalette.BoardTileParchment,
                border = BorderStroke(2.4.dp, MonopolyPalette.BrassMid),
                shadowElevation = 24.dp,
                modifier = Modifier
                    .widthIn(max = cardMaxWidth)
                    .fillMaxWidth()
                    .testTag("monopoly_deed_dialog"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Vintage aged parchment background + engraved double ink rule + subtle fibers
                    VintageParchmentBackdropCanvas(
                        isMortgaged = isMortgaged,
                        modifier = Modifier.matchParentSize(),
                    )
                    GildedCornerOrnamentCanvas(
                        color = MonopolyPalette.BrassDark.copy(alpha = 0.72f),
                        inset = 8.dp,
                        armLength = 13.dp,
                        modifier = Modifier.matchParentSize(),
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        // 1. Engraved Vintage Title Deed Header Crest + Close button
                        DeedVintageHeaderBanner(
                            spec = spec,
                            ownerColor = owner?.let { MonopolyPalette.seatColor(it.seatIndex) },
                            ownsFullSet = ownsFullSet,
                            groupMembers = groupMembers,
                            state = state,
                            isPersian = isPersian,
                            onClose = {
                                haptics.cardTap()
                                onDismiss()
                            },
                        )

                        if (spec.isBuyable) {
                            // 2. Owner, Purchase Price & Live Active Rent Ribbon
                            DeedOwnerStatusRibbon(
                                state = state,
                                spec = spec,
                                prop = prop,
                                isPersian = isPersian,
                            )

                            if (useTwoColumn) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    // Left Ledger: Rent Schedule + Color Set Ownership
                                    Column(
                                        modifier = Modifier.weight(1.04f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        DeedRentScheduleLedger(
                                            spec = spec,
                                            prop = prop,
                                            ownsFullSet = ownsFullSet,
                                            ownedRailroads = ownedRailroads,
                                            ownedUtilities = ownedUtilities,
                                            isPersian = isPersian,
                                        )
                                        if (spec.type == MonopolySpaceType.PROPERTY && groupMembers.isNotEmpty()) {
                                            DeedColorSetMiniStatus(
                                                ownedInGroup = ownedInGroupCount,
                                                totalInGroup = groupMembers.size,
                                                ownsFullSet = ownsFullSet,
                                                isPersian = isPersian,
                                            )
                                        }
                                    }
                                    // Right Ledger: Building Cost Breakdown + Mortgage Breakdown + Actions
                                    Column(
                                        modifier = Modifier.weight(0.96f),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        if (spec.type == MonopolySpaceType.PROPERTY) {
                                            DeedBuildingCostBreakdownCard(
                                                state = state,
                                                spec = spec,
                                                ownsFullSet = ownsFullSet,
                                                isPersian = isPersian,
                                            )
                                        }
                                        DeedMortgageBreakdownCard(
                                            spec = spec,
                                            isMortgaged = isMortgaged,
                                            isPersian = isPersian,
                                        )
                                        if (isOwnerActive) {
                                            DeedManagementActionsPanel(
                                                state = state,
                                                spec = spec,
                                                prop = prop,
                                                activePlayerId = activePlayerId,
                                                isPersian = isPersian,
                                                onBuildHouse = onBuildHouse,
                                                onSellHouse = onSellHouse,
                                                onMortgage = onMortgage,
                                                onUnmortgage = onUnmortgage,
                                            )
                                        }
                                    }
                                }
                            } else {
                                DeedRentScheduleLedger(
                                    spec = spec,
                                    prop = prop,
                                    ownsFullSet = ownsFullSet,
                                    ownedRailroads = ownedRailroads,
                                    ownedUtilities = ownedUtilities,
                                    isPersian = isPersian,
                                )
                                if (spec.type == MonopolySpaceType.PROPERTY) {
                                    DeedBuildingCostBreakdownCard(
                                        state = state,
                                        spec = spec,
                                        ownsFullSet = ownsFullSet,
                                        isPersian = isPersian,
                                    )
                                }
                                DeedMortgageBreakdownCard(
                                    spec = spec,
                                    isMortgaged = isMortgaged,
                                    isPersian = isPersian,
                                )
                                if (isOwnerActive) {
                                    DeedManagementActionsPanel(
                                        state = state,
                                        spec = spec,
                                        prop = prop,
                                        activePlayerId = activePlayerId,
                                        isPersian = isPersian,
                                        onBuildHouse = onBuildHouse,
                                        onSellHouse = onSellHouse,
                                        onMortgage = onMortgage,
                                        onUnmortgage = onUnmortgage,
                                    )
                                }
                            }
                        } else {
                            // Special Board Corner / Tax / Card Space Almanac Plaque
                            DeedSpecialSpaceAlmanac(
                                state = state,
                                spec = spec,
                                isPersian = isPersian,
                            )
                        }

                        BrassOrnamentDivider(color = MonopolyPalette.BrassDark.copy(alpha = 0.45f))

                        // Bottom Dismiss CTA
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.cardTap()
                                    onDismiss()
                                },
                                shimmer = false,
                                accentStart = MonopolyPalette.BannerLacquerStart,
                                accentEnd = MonopolyPalette.BannerLacquerEnd,
                                bevelBottomColor = MonopolyPalette.BoardWoodOuter,
                                cornerRadius = 10.dp,
                                modifier = Modifier
                                    .widthIn(min = 128.dp)
                                    .testTag("monopoly_deed_close_btn"),
                            ) {
                                Text(
                                    text = MonopolyStrings.close(isPersian),
                                    color = WarmIvoryText,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                            }
                        }
                    }

                    // Angled Vintage Red Ink "MORTGAGED" Stamp Overlay
                    if (isMortgaged) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MonopolyPalette.BoardTileParchment.copy(alpha = 0.72f),
                            border = BorderStroke(2.5.dp, MonopolyPalette.MortgagedStampRed.copy(alpha = 0.88f)),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 66.dp, end = 18.dp)
                                .rotate(-12f)
                                .testTag("monopoly_deed_mortgaged_stamp"),
                        ) {
                            Text(
                                text = MonopolyStrings.deedMortgagedStamp(isPersian),
                                color = MonopolyPalette.MortgagedStampRed,
                                fontFamily = FontFamily.Serif,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = if (isPersian) 0.sp else 1.6.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VintageParchmentBackdropCanvas(
    isMortgaged: Boolean,
    modifier: Modifier = Modifier,
) {
    val topColor = if (isMortgaged) MonopolyPalette.BoardTileMortgaged else MonopolyPalette.BoardTileParchmentLight
    val midColor = if (isMortgaged) MonopolyPalette.BoardTileMortgaged else MonopolyPalette.BoardTileParchment
    val edgeColor = if (isMortgaged) MonopolyPalette.BoardTileParchmentEdge else MonopolyPalette.BoardTileParchmentEdge

    Canvas(modifier = modifier) {
        // Multi-stop aged vellum parchment fill
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(topColor, midColor, edgeColor),
            ),
        )
        // Warm corner aging vignette
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, MonopolyPalette.BoardWoodMid.copy(alpha = 0.14f)),
                center = Offset(size.width * 0.5f, size.height * 0.45f),
                radius = maxOf(size.width, size.height) * 0.72f,
            ),
        )
        // Subtle horizontal paper grain fibers
        val grainColor = MonopolyPalette.BoardGridInk.copy(alpha = 0.035f)
        val stepY = 18.dp.toPx()
        var y = stepY
        var idx = 0
        while (y < size.height - stepY) {
            val insetStart = (if (idx % 2 == 0) 14f else 28f).dp.toPx()
            val insetEnd = (if (idx % 3 == 0) 22f else 12f).dp.toPx()
            drawLine(
                color = grainColor,
                start = Offset(insetStart, y),
                end = Offset(size.width - insetEnd, y),
                strokeWidth = 0.8.dp.toPx(),
            )
            y += stepY
            idx++
        }
        // Double antique ink + brass inner certificate border
        val outerInset = 6.dp.toPx()
        drawRoundRect(
            color = MonopolyPalette.BoardGridInk.copy(alpha = 0.42f),
            topLeft = Offset(outerInset, outerInset),
            size = Size(
                (size.width - outerInset * 2f).coerceAtLeast(1f),
                (size.height - outerInset * 2f).coerceAtLeast(1f),
            ),
            cornerRadius = CornerRadius(13.dp.toPx(), 13.dp.toPx()),
            style = Stroke(width = 1.1.dp.toPx()),
        )
        val innerInset = 10.dp.toPx()
        drawRoundRect(
            color = MonopolyPalette.BoardFiligreeGold.copy(alpha = 0.45f),
            topLeft = Offset(innerInset, innerInset),
            size = Size(
                (size.width - innerInset * 2f).coerceAtLeast(1f),
                (size.height - innerInset * 2f).coerceAtLeast(1f),
            ),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 0.9.dp.toPx()),
        )
    }
}

@Composable
private fun DeedVintageHeaderBanner(
    spec: MonopolySpaceSpec,
    ownerColor: Color?,
    ownsFullSet: Boolean,
    groupMembers: List<MonopolySpaceSpec>,
    state: MonopolyGameState,
    isPersian: Boolean,
    onClose: () -> Unit,
) {
    val bannerBg = when (spec.type) {
        MonopolySpaceType.PROPERTY -> monopolyGroupColor(spec.group)
        MonopolySpaceType.RAILROAD -> MonopolyPalette.RailroadSlate
        MonopolySpaceType.UTILITY -> MonopolyPalette.UtilityBrass
        MonopolySpaceType.GO -> MonopolyPalette.GoEmerald
        MonopolySpaceType.FREE_PARKING -> MonopolyPalette.FreeParkingGold
        MonopolySpaceType.INCOME_TAX, MonopolySpaceType.LUXURY_TAX -> MonopolyPalette.TaxCrimson
        MonopolySpaceType.CHANCE -> MonopolyPalette.ChanceAmber
        MonopolySpaceType.COMMUNITY_CHEST -> MonopolyPalette.CommunityChestTeal
        MonopolySpaceType.JAIL, MonopolySpaceType.GO_TO_JAIL -> MonopolyPalette.JailIron
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bannerBg,
        border = BorderStroke(1.6.dp, BurnishedGoldBright.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 44.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    when (spec.type) {
                        MonopolySpaceType.RAILROAD -> Icon(
                            imageVector = Icons.Default.Train,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        MonopolySpaceType.UTILITY -> Icon(
                            imageVector = if (spec.index == 12) Icons.Default.Bolt else Icons.Default.WaterDrop,
                            contentDescription = null,
                            tint = BurnishedGoldBright,
                            modifier = Modifier.size(14.dp),
                        )
                        else -> Unit
                    }
                    Text(
                        text = MonopolyStrings.deedSubtitleAtlanticCity(isPersian),
                        color = WarmIvoryText.copy(alpha = 0.88f),
                        fontFamily = FontFamily.Serif,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = if (isPersian) 0.sp else 1.4.sp,
                    )
                }

                Text(
                    text = spec.name(isPersian).uppercase(),
                    color = WarmIvoryText,
                    fontFamily = FontFamily.Serif,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                    letterSpacing = if (isPersian) 0.sp else 0.6.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                // Color-set street pips showing group composition & ownership dots
                if (spec.type == MonopolySpaceType.PROPERTY && groupMembers.isNotEmpty()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp),
                    ) {
                        groupMembers.forEach { member ->
                            val mOwner = state.playerById(state.properties[member.index]?.ownerId)
                            val dotColor = mOwner?.let { MonopolyPalette.seatColor(it.seatIndex) }
                            val isThisSpace = member.index == spec.index
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isThisSpace) WarmIvoryText.copy(alpha = 0.25f) else MahoganyInk.copy(alpha = 0.26f),
                                border = BorderStroke(
                                    if (isThisSpace) 1.2.dp else 0.8.dp,
                                    if (isThisSpace) BurnishedGoldBright else WarmIvoryText.copy(alpha = 0.4f),
                                ),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .background(
                                                color = dotColor ?: WarmIvoryText.copy(alpha = 0.25f),
                                                shape = CircleShape,
                                            ),
                                    )
                                    Text(
                                        text = member.shortName(isPersian),
                                        color = WarmIvoryText,
                                        fontSize = 8.5.sp,
                                        fontWeight = if (isThisSpace) FontWeight.ExtraBold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                        if (ownsFullSet && ownerColor != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = BurnishedGoldBright,
                            ) {
                                Text(
                                    text = "2×",
                                    color = MahoganyInk,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopEnd),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = MonopolyStrings.close(isPersian),
                    tint = WarmIvoryText,
                    modifier = Modifier.size(19.dp),
                )
            }
        }
    }
}

@Composable
private fun DeedOwnerStatusRibbon(
    state: MonopolyGameState,
    spec: MonopolySpaceSpec,
    prop: MonopolyPropertyState?,
    isPersian: Boolean,
) {
    val owner = state.playerById(prop?.ownerId)
    val isMortgaged = prop?.mortgaged == true
    val currentRentText = when {
        isMortgaged -> MonopolyStrings.deedMortgagedRentZero(isPersian)
        owner == null -> when (spec.type) {
            MonopolySpaceType.PROPERTY -> "$${spec.rents.firstOrNull() ?: 0}"
            MonopolySpaceType.RAILROAD -> "$25"
            MonopolySpaceType.UTILITY -> MonopolyStrings.deedUtilityMultiplier(isPersian, 4)
            else -> "$0"
        }
        spec.type == MonopolySpaceType.UTILITY -> {
            val utilCount = MonopolyBoardData.utilityIndices.count { state.properties[it]?.ownerId == owner.id }
            MonopolyStrings.deedUtilityMultiplier(isPersian, if (utilCount >= 2) 10 else 4)
        }
        else -> "$${MonopolyEngine.calculateRent(state, spec.index, diceTotal = 7)}"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MonopolyPalette.BoardTileCornerLight.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MonopolyPalette.BrassMid.copy(alpha = 0.72f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Owner Medallion or Bank Seal
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f),
            ) {
                if (owner != null) {
                    PixelAvatarMedallion(
                        avatarId = owner.avatarId,
                        ringColor = MonopolyPalette.seatColor(owner.seatIndex),
                        size = 30.dp,
                        isBot = owner.isBot || owner.disconnectedBotTakeover,
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = MonopolyPalette.BrassMid.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, MonopolyPalette.BrassDark),
                        modifier = Modifier.size(30.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AccountBalance,
                                contentDescription = null,
                                tint = MonopolyPalette.BoardGridInk,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Column {
                    Text(
                        text = owner?.name ?: MonopolyStrings.ownerBank(isPersian),
                        color = EspressoText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (spec.type == MonopolySpaceType.PROPERTY) {
                        val level = prop?.buildingLevel ?: 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            when {
                                level == 5 -> {
                                    Icon(
                                        imageVector = Icons.Default.Apartment,
                                        contentDescription = null,
                                        tint = MonopolyPalette.HotelCrimson,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = MonopolyStrings.deedBuildingStatusHotel(isPersian),
                                        color = MonopolyPalette.HotelCrimson,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                level in 1..4 -> {
                                    repeat(level) {
                                        Icon(
                                            imageVector = Icons.Default.Home,
                                            contentDescription = null,
                                            tint = MonopolyPalette.HouseEmerald,
                                            modifier = Modifier.size(11.dp),
                                        )
                                    }
                                    Text(
                                        text = MonopolyStrings.deedBuildingStatusHouses(isPersian, level),
                                        color = MonopolyPalette.HouseEmerald,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                else -> {
                                    Text(
                                        text = MonopolyStrings.deedBuildingStatusNone(isPersian),
                                        color = WarmSepiaSubtext,
                                        fontSize = 10.sp,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // List Price + Active Rent Badges
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DeedMetricPill(
                    label = MonopolyStrings.listPrice(isPersian),
                    value = "$${spec.price}",
                    valueColor = EspressoText,
                )
                DeedMetricPill(
                    label = MonopolyStrings.deedCurrentRent(isPersian),
                    value = currentRentText,
                    valueColor = if (isMortgaged) MonopolyPalette.MortgagedStampRed else MonopolyPalette.HouseEmerald,
                )
            }
        }
    }
}

@Composable
private fun DeedMetricPill(
    label: String,
    value: String,
    valueColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MonopolyPalette.BoardTileParchmentLight,
        border = BorderStroke(1.dp, MonopolyPalette.BrassMid.copy(alpha = 0.65f)),
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Text(
                text = label,
                color = WarmSepiaSubtext,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = value,
                color = valueColor,
                fontFamily = FontFamily.Serif,
                fontSize = 12.sp,
                fontWeight = FontWeight.Black,
            )
        }
    }
}

@Composable
private fun DeedRentScheduleLedger(
    spec: MonopolySpaceSpec,
    prop: MonopolyPropertyState?,
    ownsFullSet: Boolean,
    ownedRailroads: Int,
    ownedUtilities: Int,
    isPersian: Boolean,
) {
    val isMortgaged = prop?.mortgaged == true
    val buildingLevel = prop?.buildingLevel ?: 0
    val hasOwner = prop?.ownerId != null

    VintageLedgerSection(
        title = MonopolyStrings.deedRentScheduleTitle(isPersian),
        modifier = Modifier.testTag("monopoly_deed_rent_schedule"),
    ) {
        when (spec.type) {
            MonopolySpaceType.PROPERTY -> {
                val base = spec.rents.getOrElse(0) { 0 }
                DeedLedgerLine(
                    label = MonopolyStrings.baseRent(isPersian),
                    value = "$$base",
                    highlighted = hasOwner && !isMortgaged && !ownsFullSet && buildingLevel == 0,
                )
                DeedLedgerLine(
                    label = MonopolyStrings.monopolyRent(isPersian),
                    value = "$${base * 2}",
                    highlighted = hasOwner && !isMortgaged && ownsFullSet && buildingLevel == 0,
                )
                for (h in 1..4) {
                    DeedLedgerLine(
                        label = MonopolyStrings.housesRent(isPersian, h),
                        value = "$${spec.rents.getOrElse(h) { 0 }}",
                        highlighted = hasOwner && !isMortgaged && buildingLevel == h,
                    )
                }
                DeedLedgerLine(
                    label = MonopolyStrings.hotelRent(isPersian),
                    value = "$${spec.rents.getOrElse(5) { 0 }}",
                    highlighted = hasOwner && !isMortgaged && buildingLevel == 5,
                    accentValue = true,
                )
            }
            MonopolySpaceType.RAILROAD -> {
                val rrRents = listOf(25, 50, 100, 200)
                rrRents.forEachIndexed { idx, rent ->
                    val tier = idx + 1
                    DeedLedgerLine(
                        label = MonopolyStrings.deedRailroadTier(isPersian, tier),
                        value = "$$rent",
                        highlighted = hasOwner && !isMortgaged && ownedRailroads == tier,
                        accentValue = tier == 4,
                    )
                }
            }
            MonopolySpaceType.UTILITY -> {
                DeedLedgerLine(
                    label = MonopolyStrings.deedUtilityTier(isPersian, 1),
                    value = MonopolyStrings.deedUtilityMultiplier(isPersian, 4),
                    highlighted = hasOwner && !isMortgaged && ownedUtilities == 1,
                )
                DeedLedgerLine(
                    label = MonopolyStrings.deedUtilityTier(isPersian, 2),
                    value = MonopolyStrings.deedUtilityMultiplier(isPersian, 10),
                    highlighted = hasOwner && !isMortgaged && ownedUtilities >= 2,
                    accentValue = true,
                )
            }
            else -> Unit
        }
    }
}

@Composable
private fun DeedColorSetMiniStatus(
    ownedInGroup: Int,
    totalInGroup: Int,
    ownsFullSet: Boolean,
    isPersian: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = if (ownsFullSet) MonopolyPalette.HouseEmerald.copy(alpha = 0.14f) else MonopolyPalette.BoardTileCornerLight.copy(alpha = 0.7f),
        border = BorderStroke(
            1.dp,
            if (ownsFullSet) MonopolyPalette.HouseEmerald.copy(alpha = 0.72f) else MonopolyPalette.BrassDark.copy(alpha = 0.45f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (ownsFullSet) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = MonopolyPalette.HouseEmerald,
                    modifier = Modifier.size(15.dp),
                )
            }
            Text(
                text = if (ownsFullSet) {
                    "${MonopolyStrings.monopolyBadge(isPersian)} · ${MonopolyStrings.deedEvenBuildRuleHint(isPersian)}"
                } else {
                    "${MonopolyStrings.deedColorSetLabel(isPersian, ownedInGroup, totalInGroup)} · ${MonopolyStrings.deedNeedMonopolyHint(isPersian)}"
                },
                color = if (ownsFullSet) MonopolyPalette.HouseWallShadow else WarmSepiaSubtext,
                fontSize = 10.sp,
                fontWeight = if (ownsFullSet) FontWeight.Bold else FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun DeedBuildingCostBreakdownCard(
    state: MonopolyGameState,
    spec: MonopolySpaceSpec,
    ownsFullSet: Boolean,
    isPersian: Boolean,
) {
    val houseCost = spec.houseCost
    val sellRefund = houseCost / 2
    val fullHotelInvestment = houseCost * 5

    VintageLedgerSection(
        title = MonopolyStrings.deedBuildingCostsTitle(isPersian),
        modifier = Modifier.testTag("monopoly_deed_building_breakdown"),
    ) {
        DeedLedgerLine(
            label = MonopolyStrings.houseCost(isPersian),
            value = "$$houseCost",
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedHotelCostLabel(isPersian),
            value = "$$houseCost",
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedFullHotelTotal(isPersian),
            value = "$$fullHotelInvestment",
            accentValue = true,
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedSellRefundLabel(isPersian),
            value = "+$$sellRefund",
        )
        HorizontalDivider(
            color = MonopolyPalette.BrassDark.copy(alpha = 0.25f),
            modifier = Modifier.padding(vertical = 2.dp),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = MonopolyStrings.bankSupply(isPersian, state.bankHousesRemaining, state.bankHotelsRemaining),
                color = WarmSepiaSubtext,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = if (ownsFullSet) MonopolyStrings.monopolyBadge(isPersian) else MonopolyStrings.deedEvenBuildRuleHint(isPersian).take(22),
                color = if (ownsFullSet) MonopolyPalette.HouseEmerald else WarmSepiaSubtext,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun DeedMortgageBreakdownCard(
    spec: MonopolySpaceSpec,
    isMortgaged: Boolean,
    isPersian: Boolean,
) {
    val mortgageLoan = spec.mortgageValue
    val unmortgageTotal = spec.unmortgageCost
    val bankInterest = (unmortgageTotal - mortgageLoan).coerceAtLeast(0)

    VintageLedgerSection(
        title = MonopolyStrings.deedMortgageBreakdownTitle(isPersian),
        highlightedBorder = isMortgaged,
        modifier = Modifier.testTag("monopoly_deed_mortgage_breakdown"),
    ) {
        DeedLedgerLine(
            label = MonopolyStrings.deedMortgageProceeds(isPersian),
            value = "+$$mortgageLoan",
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedInterestFee(isPersian),
            value = "$$bankInterest",
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedTotalUnmortgage(isPersian),
            value = "$$unmortgageTotal",
            highlighted = isMortgaged,
            accentValue = isMortgaged,
        )
        DeedLedgerLine(
            label = MonopolyStrings.deedTransferFee(isPersian),
            value = "$$bankInterest",
        )
    }
}

@Composable
private fun DeedManagementActionsPanel(
    state: MonopolyGameState,
    spec: MonopolySpaceSpec,
    prop: MonopolyPropertyState?,
    activePlayerId: String,
    isPersian: Boolean,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val canBuild = MonopolyEngine.canBuildHouse(state, activePlayerId, spec.index)
    val canSell = MonopolyEngine.canSellHouse(state, activePlayerId, spec.index)
    val canMort = MonopolyEngine.canMortgage(state, activePlayerId, spec.index)
    val canUnmort = MonopolyEngine.canUnmortgage(state, activePlayerId, spec.index)

    if (!canBuild && !canSell && !canMort && !canUnmort) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        if (canBuild || canSell) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (canBuild) {
                    val isHotel = prop?.buildingLevel == 4
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tilePlace()
                            onBuildHouse(spec.index)
                        },
                        shimmer = false,
                        accentStart = if (isHotel) MonopolyPalette.HotelCrimson else MonopolyPalette.HouseEmerald,
                        accentEnd = if (isHotel) MonopolyPalette.HotelWallShadow else MonopolyPalette.HouseWallShadow,
                        bevelBottomColor = MonopolyPalette.BoardWoodOuter,
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("monopoly_deed_build_btn"),
                    ) {
                        Text(
                            text = "${MonopolyStrings.buildHouse(isPersian, isHotel)} (-$${spec.houseCost})",
                            color = WarmIvoryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (canSell) {
                    val isHotel = prop?.buildingLevel == 5
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onSellHouse(spec.index)
                        },
                        border = BorderStroke(1.2.dp, MonopolyPalette.BrassDark),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MonopolyPalette.BoardTileParchmentLight,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("monopoly_deed_sell_btn"),
                    ) {
                        Text(
                            text = "${MonopolyStrings.sellHouse(isPersian, isHotel)} (+$${spec.houseCost / 2})",
                            color = EspressoText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        if (canMort || canUnmort) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                if (canMort) {
                    OutlinedButton(
                        onClick = {
                            haptics.tradeRejected()
                            onMortgage(spec.index)
                        },
                        border = BorderStroke(1.3.dp, LacquerRed),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MonopolyPalette.BoardTileParchmentLight,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("monopoly_deed_mortgage_btn"),
                    ) {
                        Text(
                            text = "${MonopolyStrings.mortgage(isPersian)} (+$${spec.mortgageValue})",
                            color = LacquerRed,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (canUnmort) {
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tradeAccepted()
                            onUnmortgage(spec.index)
                        },
                        shimmer = false,
                        accentStart = ImperialJade,
                        accentEnd = MonopolyPalette.HouseWallShadow,
                        bevelBottomColor = MonopolyPalette.BoardWoodOuter,
                        cornerRadius = 10.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("monopoly_deed_unmortgage_btn"),
                    ) {
                        Text(
                            text = "${MonopolyStrings.unmortgage(isPersian)} (-$${spec.unmortgageCost})",
                            color = OnImperialJade,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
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
private fun DeedSpecialSpaceAlmanac(
    state: MonopolyGameState,
    spec: MonopolySpaceSpec,
    isPersian: Boolean,
) {
    val body = when (spec.type) {
        MonopolySpaceType.GO -> if (state.config.doubleGoBonusEnabled) {
            if (isPersian) "با عبور از این خانه ۲۰۰ دلار و با نشستن دقیق روی آن ۴۰۰ دلار دریافت می‌کنید."
            else "Collect $200 salary every time you pass GO, or $400 on exact landing (Double GO active)."
        } else {
            if (isPersian) "با عبور از این خانه ۲۰۰ دلار دریافت می‌کنید."
            else "Collect $200 salary every time you pass GO."
        }
        MonopolySpaceType.FREE_PARKING -> if (state.config.freeParkingJackpotEnabled) {
            MonopolyStrings.freeParkingPot(isPersian, state.freeParkingPot)
        } else {
            if (isPersian) "توقفگاه آزاد بدون جریمه در سالن آتلانتیک سیتی."
            else "A restful Atlantic City parlor corner — no fees collected."
        }
        MonopolySpaceType.INCOME_TAX, MonopolySpaceType.LUXURY_TAX ->
            if (isPersian) "مالیات $${spec.taxAmount} به خزانه (یا صندوق پارکینگ در صورت فعال بودن) پرداخت می‌شود."
            else "Pay $${spec.taxAmount} tax directly to the Atlantic City Treasury."
        MonopolySpaceType.JAIL ->
            if (isPersian) "بازدید رایگان است؛ برای آزادی از زندان ۵۰ دلار وثیقه بپردازید، کارت آزادی بزنید یا جفت بیاورید."
            else "Just Visiting is free. Inmates may pay $50 bail, play a Jail-Free card, or roll doubles."
        MonopolySpaceType.GO_TO_JAIL ->
            if (isPersian) "مستقیماً به زندان بروید و از خانه شروع عبور نکنید."
            else "Proceed directly to Jail. Do not pass GO and do not collect $200."
        MonopolySpaceType.CHANCE ->
            if (isPersian) "یک کارت از دسته شانس بردارید و دستور آن را اجرا کنید."
            else "Draw the top Atlantic City Chance card and resolve its decree."
        MonopolySpaceType.COMMUNITY_CHEST ->
            if (isPersian) "یک کارت از صندوق همگانی بردارید و دستور آن را اجرا کنید."
            else "Draw the top Community Chest card and resolve its civic notice."
        else -> spec.name(isPersian)
    }

    VintageLedgerSection(title = spec.name(isPersian)) {
        Text(
            text = body,
            color = EspressoText,
            fontFamily = FontFamily.Serif,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            lineHeight = 19.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
        )
    }
}

@Composable
private fun VintageLedgerSection(
    title: String,
    modifier: Modifier = Modifier,
    highlightedBorder: Boolean = false,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MonopolyPalette.BoardTileParchmentLight.copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (highlightedBorder) 1.4.dp else 1.dp,
            color = if (highlightedBorder) MonopolyPalette.MortgagedStampRed.copy(alpha = 0.78f)
            else MonopolyPalette.BrassDark.copy(alpha = 0.42f),
        ),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 11.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .background(
                            if (highlightedBorder) MonopolyPalette.MortgagedStampRed else BurnishedGold,
                            CircleShape,
                        ),
                )
                val isPersian = LocalAppStrings.current.isPersian
                Text(
                    text = if (isPersian) title else title.uppercase(),
                    color = if (highlightedBorder) MonopolyPalette.MortgagedStampRed else MonopolyPalette.BoardWoodMid,
                    fontFamily = FontFamily.Serif,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = if (isPersian) 0.sp else 0.8.sp,
                )
            }
            HorizontalDivider(color = MonopolyPalette.BrassDark.copy(alpha = 0.28f))
            content()
        }
    }
}

@Composable
private fun DeedLedgerLine(
    label: String,
    value: String,
    highlighted: Boolean = false,
    accentValue: Boolean = false,
) {
    val bgColor = if (highlighted) BurnishedGold.copy(alpha = 0.24f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(5.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.weight(1f),
        ) {
            if (highlighted) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .background(MonopolyPalette.HouseEmerald, CircleShape),
                )
            }
            Text(
                text = label,
                color = if (highlighted) EspressoText else WarmSepiaSubtext,
                fontSize = 11.sp,
                fontWeight = if (highlighted) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(6.dp))
        Text(
            text = value,
            color = when {
                highlighted -> MonopolyPalette.HouseWallShadow
                accentValue -> LacquerRed
                else -> EspressoText
            },
            fontFamily = FontFamily.Serif,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Black,
        )
    }
}
