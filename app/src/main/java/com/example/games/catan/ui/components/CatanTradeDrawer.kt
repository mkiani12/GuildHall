package com.example.games.catan.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Anchor
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.games.catan.engine.CatanEngine
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTradeOffer
import com.example.games.catan.model.CatanTradeResponseStatus
import com.example.games.catan.ui.CatanStrings
import com.example.games.catan.viewmodel.CatanTradeDraft
import com.example.games.catan.viewmodel.CatanTradeTab

/**
 * Slide-out gilded Trade & Maritime Bank drawer for landscape Catan Classic.
 * Tab 1: Player-to-Player trade builder (target selection + color-coded resource steppers).
 * Tab 2: Maritime & Harbor bank exchange (auto-applies 4:1, 3:1 generic, and 2:1 specialty ports).
 */
@Composable
fun CatanTradeDrawer(
    state: CatanGameState,
    actor: CatanPlayerState,
    draft: CatanTradeDraft,
    isPersian: Boolean,
    onClose: () -> Unit,
    onSelectTab: (CatanTradeTab) -> Unit,
    onSelectTarget: (String?) -> Unit,
    onAdjustOffering: (CatanResource, Int) -> Unit,
    onAdjustRequesting: (CatanResource, Int) -> Unit,
    onSubmitPlayerTrade: () -> Unit,
    onSelectMaritimeGive: (CatanResource) -> Unit,
    onSelectMaritimeReceive: (CatanResource) -> Unit,
    onExecuteMaritimeTrade: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = CatanPalette.RailCardSurface,
        labelColor = CatanPalette.WarmSubtext,
        selectedContainerColor = CatanPalette.CompassGold.copy(alpha = 0.22f),
        selectedLabelColor = CatanPalette.CompassGold,
    )

    Surface(
        color = CatanPalette.RailSurface.copy(alpha = 0.98f),
        border = BorderStroke(1.5.dp, CatanPalette.CompassGold.copy(alpha = 0.78f)),
        shadowElevation = 16.dp,
        modifier = modifier
            .fillMaxHeight()
            .width(348.dp)
            .navigationBarsPadding()
            .testTag("catan_trade_drawer"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            CatanPalette.RailSurfaceDeep,
                            CatanPalette.RailSurface,
                        ),
                    ),
                ),
        ) {
            GildedCornerOrnamentCanvas(
                color = CatanPalette.CompassGold.copy(alpha = 0.42f),
                inset = 8.dp,
                armLength = 12.dp,
                modifier = Modifier.fillMaxSize(),
            )

            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = CatanPalette.CompassGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.65f)),
                        ) {
                            Icon(
                                imageVector = Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = CatanPalette.CompassGold,
                                modifier = Modifier
                                    .padding(6.dp)
                                    .size(18.dp),
                            )
                        }
                        Text(
                            text = if (draft.isCounterMode) CatanStrings.counterOffer(isPersian) else CatanStrings.trade(isPersian),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.CompassGold,
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.cardTap()
                            onClose()
                        },
                        modifier = Modifier.testTag("catan_trade_drawer_close_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = if (isPersian) "بستن معامله" else "Close Trade",
                            tint = CatanPalette.WarmIvory,
                        )
                    }
                }

                // Counter-Offer context banner OR Tab Switcher
                if (draft.isCounterMode) {
                    val targetName = draft.targetPlayerId?.let { state.playerById(it)?.name } ?: ""
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CatanPalette.CompassGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_counter_offer_banner"),
                    ) {
                        Text(
                            text = if (isPersian) {
                                "پیشنهاد متقابل ${actor.name} به $targetName"
                            } else {
                                "Counter-Offer from ${actor.name} to $targetName"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CatanPalette.CompassGold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = draft.tab == CatanTradeTab.PLAYER_TRADE,
                            onClick = {
                                haptics.cardTap()
                                onSelectTab(CatanTradeTab.PLAYER_TRADE)
                            },
                            colors = chipColors,
                            label = { Text(CatanStrings.playerTradeTab(isPersian), fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("catan_trade_tab_players"),
                        )
                        FilterChip(
                            selected = draft.tab == CatanTradeTab.MARITIME_BANK,
                            onClick = {
                                haptics.cardTap()
                                onSelectTab(CatanTradeTab.MARITIME_BANK)
                            },
                            colors = chipColors,
                            label = { Text(CatanStrings.maritimeTab(isPersian), fontWeight = FontWeight.Bold) },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("catan_trade_tab_maritime"),
                        )
                    }
                }

                BrassOrnamentDivider(color = CatanPalette.CompassGold.copy(alpha = 0.42f))

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (draft.tab == CatanTradeTab.PLAYER_TRADE || draft.isCounterMode) {
                        // Target partner selector (hidden in counter-offer mode since target is locked)
                        if (!draft.isCounterMode) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                FilterChip(
                                    selected = draft.targetPlayerId == null,
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectTarget(null)
                                    },
                                    colors = chipColors,
                                    label = {
                                        Text(
                                            CatanStrings.allRivals(isPersian),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                                state.players.filter { it.id != actor.id }.forEach { rival ->
                                    FilterChip(
                                        selected = draft.targetPlayerId == rival.id,
                                        onClick = {
                                            haptics.cardTap()
                                            onSelectTarget(rival.id)
                                        },
                                        colors = chipColors,
                                        leadingIcon = {
                                            PixelAvatarMedallion(
                                                avatarId = rival.avatarId,
                                                ringColor = CatanPalette.playerPieceColor(rival.colorIndex),
                                                size = 22.dp,
                                                isBot = rival.effectiveBot(),
                                            )
                                        },
                                        label = {
                                            Text(
                                                rival.name.take(9),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    )
                                }
                            }
                        }

                        // Give Section
                        Text(
                            text = CatanStrings.youGive(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.CompassGold,
                        )
                        CatanResource.entries.forEach { res ->
                            val have = actor.resourceCount(res)
                            val qty = draft.offering[res] ?: 0
                            CatanResourceStepperRow(
                                resource = res,
                                count = qty,
                                maxLabel = "/$have",
                                canDecrement = qty > 0,
                                canIncrement = qty < have,
                                isPersian = isPersian,
                                onDecrement = {
                                    haptics.sliderTick()
                                    onAdjustOffering(res, -1)
                                },
                                onIncrement = {
                                    haptics.sliderTick()
                                    onAdjustOffering(res, +1)
                                },
                                tagPrefix = "catan_offer_${res.name.lowercase()}",
                            )
                        }

                        // Want Section
                        Text(
                            text = CatanStrings.youWant(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.PositiveEmerald,
                        )
                        CatanResource.entries.forEach { res ->
                            val qty = draft.requesting[res] ?: 0
                            CatanResourceStepperRow(
                                resource = res,
                                count = qty,
                                maxLabel = "",
                                canDecrement = qty > 0,
                                canIncrement = qty < 8,
                                isPersian = isPersian,
                                onDecrement = {
                                    haptics.sliderTick()
                                    onAdjustRequesting(res, -1)
                                },
                                onIncrement = {
                                    haptics.sliderTick()
                                    onAdjustRequesting(res, +1)
                                },
                                tagPrefix = "catan_want_${res.name.lowercase()}",
                            )
                        }
                    } else {
                        // Maritime & Harbor Exchange
                        val activeOffer = CatanEngine.bestMaritimeOffer(state, actor.id, draft.maritimeGive)
                        val giveRate = activeOffer.rate
                        val haveGive = actor.resourceCount(draft.maritimeGive)
                        val bankStock = CatanEngine.bankRemaining(state, draft.maritimeReceive)
                        val ownedHarbors = CatanEngine.unlockedHarborsForPlayer(state, actor.id)
                        val actorColor = CatanPalette.playerPieceColor(actor.colorIndex)

                        // Docked Trade Ships Fleet Summary Card
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CatanPalette.RailCardElevated,
                            border = BorderStroke(1.2.dp, CatanPalette.CompassGold.copy(alpha = 0.68f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catan_maritime_fleet_strip"),
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Anchor,
                                            contentDescription = null,
                                            tint = CatanPalette.CompassGold,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = CatanStrings.activePortsTitle(isPersian),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = CatanPalette.CompassGold,
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CatanPalette.RailSurfaceDeep,
                                        border = BorderStroke(0.8.dp, CatanPalette.CompassGold.copy(alpha = 0.45f)),
                                    ) {
                                        Text(
                                            text = "$giveRate:1",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Black,
                                            color = CatanPalette.HarborActiveAura,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }

                                if (ownedHarbors.isEmpty()) {
                                    Text(
                                        text = CatanStrings.noHarborsUnlockedHint(isPersian),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CatanPalette.WarmSubtext,
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        ownedHarbors.forEach { harbor ->
                                            val specialtyRes = harbor.type.resource()
                                            val isSelectedPort = specialtyRes != null && draft.maritimeGive == specialtyRes
                                            val portAccent = specialtyRes?.let { catanResourceColor(it) } ?: CatanPalette.CompassGold
                                            Surface(
                                                onClick = {
                                                    haptics.cardTap()
                                                    if (specialtyRes != null) {
                                                        onSelectMaritimeGive(specialtyRes)
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isSelectedPort) portAccent.copy(alpha = 0.34f) else CatanPalette.RailSurfaceDeep,
                                                border = BorderStroke(
                                                    if (isSelectedPort) 1.5.dp else 1.dp,
                                                    if (isSelectedPort) CatanPalette.HarborActiveAura else portAccent.copy(alpha = 0.72f),
                                                ),
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("catan_harbor_ship_chip_${harbor.harborId}"),
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                ) {
                                                    CatanMiniTradeShipIcon(
                                                        sailAccent = portAccent,
                                                        pennantColor = actorColor,
                                                        modifier = Modifier.size(22.dp),
                                                    )
                                                    Column {
                                                        Text(
                                                            text = CatanStrings.harborLabel(harbor.type, isPersian),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = CatanPalette.WarmIvory,
                                                        )
                                                        Text(
                                                            text = if (specialtyRes != null) {
                                                                "${actor.resourceCount(specialtyRes)}/2"
                                                            } else {
                                                                if (isPersian) "همه منابع" else "Any 3"
                                                            },
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 10.sp,
                                                            color = CatanPalette.CompassGold,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = CatanStrings.youGive(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.WarmIvory,
                        )
                        CatanResource.entries.forEach { res ->
                            val offer = CatanEngine.bestMaritimeOffer(state, actor.id, res)
                            val rate = offer.rate
                            val count = actor.resourceCount(res)
                            val selected = draft.maritimeGive == res
                            val portSourceLabel = when {
                                offer.isSpecialtyPort -> CatanStrings.specialtyPortBadge(isPersian)
                                offer.isGenericPort -> CatanStrings.genericPortBadge(isPersian)
                                else -> CatanStrings.inlandBankBadge(isPersian)
                            }
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    onSelectMaritimeGive(res)
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) catanResourceColor(res).copy(alpha = 0.78f) else CatanPalette.RailCardSurface,
                                border = BorderStroke(
                                    if (selected) 1.5.dp else 1.dp,
                                    when {
                                        selected -> CatanPalette.HarborActiveAura
                                        offer.canAfford && rate < 4 -> CatanPalette.CompassGold.copy(alpha = 0.75f)
                                        else -> CatanPalette.CompassGoldMuted.copy(alpha = 0.32f)
                                    },
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("catan_maritime_give_${res.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(text = catanResourceGlyph(res), fontSize = 15.sp)
                                        Column {
                                            Text(
                                                text = "${CatanStrings.resourceName(res, isPersian)} ($count)",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = CatanPalette.WarmIvory,
                                            )
                                            Text(
                                                text = portSourceLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontSize = 10.sp,
                                                color = if (rate < 4) CatanPalette.HarborActiveAura else CatanPalette.WarmSubtext,
                                            )
                                        }
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    ) {
                                        if (offer.canAfford) {
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = CatanPalette.PositiveEmerald.copy(alpha = 0.85f),
                                            ) {
                                                Text(
                                                    text = CatanStrings.portReadyLabel(isPersian),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = CatanPalette.WarmIvory,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = CatanPalette.RailSurfaceDeep.copy(alpha = 0.82f),
                                            border = if (rate < 4) {
                                                BorderStroke(0.8.dp, CatanPalette.CompassGold.copy(alpha = 0.65f))
                                            } else null,
                                        ) {
                                            Text(
                                                text = "$rate:1",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = if (offer.canAfford) CatanPalette.HarborActiveAura else CatanPalette.WarmSubtext.copy(alpha = 0.65f),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = CatanStrings.youWant(isPersian),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.WarmIvory,
                            )
                            Text(
                                text = CatanStrings.bankStockLabel(isPersian, bankStock),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (bankStock > 0) CatanPalette.CompassGold else CatanPalette.DangerCrimson,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            CatanResource.entries.forEach { res ->
                                val selected = draft.maritimeReceive == res
                                val enabled = res != draft.maritimeGive
                                Surface(
                                    onClick = {
                                        haptics.cardTap()
                                        onSelectMaritimeReceive(res)
                                    },
                                    enabled = enabled,
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) catanResourceColor(res) else CatanPalette.RailCardSurface,
                                    border = BorderStroke(
                                        if (selected) 1.5.dp else 1.dp,
                                        if (selected) CatanPalette.CompassGold else CatanPalette.CompassGoldMuted.copy(alpha = 0.30f),
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("catan_maritime_recv_${res.name.lowercase()}"),
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(4.dp),
                                    ) {
                                        Text(text = catanResourceGlyph(res), fontSize = 12.sp)
                                        Text(
                                            text = CatanStrings.resourceShort(res, isPersian),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (enabled) CatanPalette.WarmIvory else CatanPalette.WarmSubtext.copy(alpha = 0.35f),
                                        )
                                    }
                                }
                            }
                        }

                        val canTrade = haveGive >= giveRate && bankStock > 0
                        Spacer(modifier = Modifier.height(4.dp))
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.tradeAccepted()
                                onExecuteMaritimeTrade()
                            },
                            enabled = canTrade,
                            accentStart = CatanPalette.CompassGold,
                            accentEnd = CatanPalette.BrassFrameInner,
                            bevelBottomColor = CatanPalette.BrassFrameOuter,
                            cornerRadius = 12.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("catan_maritime_execute_btn"),
                        ) {
                            Text(
                                text = "${CatanStrings.tradeWithPort(isPersian)} ($giveRate:1)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.ParlorInk,
                            )
                        }
                    }
                }

                if (draft.tab == CatanTradeTab.PLAYER_TRADE || draft.isCounterMode) {
                    val canSubmit = draft.offering.values.sum() > 0 && draft.requesting.values.sum() > 0
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tradeProposed()
                            onSubmitPlayerTrade()
                        },
                        enabled = canSubmit,
                        accentStart = CatanPalette.CompassGold,
                        accentEnd = CatanPalette.BrassFrameInner,
                        bevelBottomColor = CatanPalette.BrassFrameOuter,
                        cornerRadius = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("catan_send_trade_offer_btn"),
                    ) {
                        Text(
                            text = if (draft.isCounterMode) {
                                CatanStrings.sendCounterOffer(isPersian)
                            } else {
                                CatanStrings.sendOffer(isPersian)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = CatanPalette.ParlorInk,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CatanResourceStepperRow(
    resource: CatanResource,
    count: Int,
    maxLabel: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    isPersian: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    tagPrefix: String,
) {
    val resColor = catanResourceColor(resource)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (count > 0) CatanPalette.RailCardElevated else CatanPalette.RailCardSurface,
        border = BorderStroke(
            if (count > 0) 1.3.dp else 1.dp,
            resColor.copy(alpha = if (count > 0) 0.85f else 0.48f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
                modifier = Modifier.weight(1f),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(26.dp)
                        .background(resColor.copy(alpha = 0.85f), CircleShape),
                ) {
                    Text(text = catanResourceGlyph(resource), fontSize = 12.sp)
                }
                Text(
                    text = "${CatanStrings.resourceName(resource, isPersian)} $maxLabel",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = CatanPalette.WarmIvory,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    enabled = canDecrement,
                    modifier = Modifier.testTag("${tagPrefix}_minus"),
                ) {
                    Icon(
                        Icons.Default.Remove,
                        contentDescription = if (isPersian) "کاهش" else "Decrease",
                        tint = if (canDecrement) CatanPalette.WarmIvory else CatanPalette.WarmSubtext.copy(alpha = 0.3f),
                    )
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (count > 0) CatanPalette.CompassGold else CatanPalette.WarmSubtext,
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                IconButton(
                    onClick = onIncrement,
                    enabled = canIncrement,
                    modifier = Modifier.testTag("${tagPrefix}_plus"),
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = if (isPersian) "افزایش" else "Increase",
                        tint = if (canIncrement) CatanPalette.WarmIvory else CatanPalette.WarmSubtext.copy(alpha = 0.3f),
                    )
                }
            }
        }
    }
}

/**
 * Floating live trade response bar rendered over the island when a player trade offer is active.
 */
@Composable
fun CatanActiveTradeBanner(
    state: CatanGameState,
    trade: CatanTradeOffer,
    viewingPlayerId: String,
    isPassAndPlay: Boolean,
    isPersian: Boolean,
    onRespond: (responderId: String, accept: Boolean) -> Unit,
    onFinalize: (partnerId: String) -> Unit,
    onCancel: () -> Unit,
    onCounterOffer: ((responderId: String, trade: CatanTradeOffer) -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val proposer = state.playerById(trade.proposerId) ?: return
    val isProposer = viewingPlayerId == trade.proposerId

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = CatanPalette.RailSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.5.dp, CatanPalette.CompassGold),
        shadowElevation = 12.dp,
        modifier = modifier
            .padding(10.dp)
            .testTag("catan_active_trade_banner"),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PixelAvatarMedallion(
                    avatarId = proposer.avatarId,
                    ringColor = CatanPalette.playerPieceColor(proposer.colorIndex),
                    size = 28.dp,
                    isBot = proposer.effectiveBot(),
                )
                Text(
                    text = when {
                        trade.isCounterOffer -> if (isPersian) "پیشنهاد متقابل از ${proposer.name}" else "Counter-Offer from ${proposer.name}"
                        proposer.effectiveBot() -> if (isPersian) "پیشنهاد معامله از ربات ${proposer.name}" else "${proposer.name} proposes a trade"
                        else -> if (isPersian) "پیشنهاد معامله از ${proposer.name}" else "Trade Offer from ${proposer.name}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatanPalette.CompassGold,
                )
            }

            // Color-coded offer breakdown
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                trade.offering.entries.forEach { (res, qty) ->
                    CatanTradeResourceChip(resource = res, qty = qty, isPersian = isPersian)
                }
                Text(
                    text = "⇄",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = CatanPalette.CompassGold,
                )
                trade.requesting.entries.forEach { (res, qty) ->
                    CatanTradeResourceChip(resource = res, qty = qty, isPersian = isPersian)
                }
            }

            val pendingHumans = trade.responses.entries.filter { (pid, st) ->
                st == CatanTradeResponseStatus.PENDING &&
                    (isPassAndPlay || pid == viewingPlayerId) &&
                    state.playerById(pid)?.effectiveBot() != true
            }
            val acceptedPartners = trade.responses.entries.filter { it.value == CatanTradeResponseStatus.ACCEPTED }

            if (acceptedPartners.isNotEmpty() && (isProposer || isPassAndPlay)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    acceptedPartners.forEach { (pid, _) ->
                        val pName = state.playerById(pid)?.name ?: pid
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.tradeAccepted()
                                onFinalize(pid)
                            },
                            shimmer = false,
                            accentStart = CatanPalette.PositiveEmerald,
                            accentEnd = CatanPalette.PositiveEmeraldDark,
                            bevelBottomColor = CatanPalette.ForestCanopy,
                            cornerRadius = 10.dp,
                        ) {
                            Text(
                                text = "${CatanStrings.finalizeDeal(isPersian)} ($pName)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = CatanPalette.WarmIvory,
                            )
                        }
                    }
                }
            }

            pendingHumans.forEach { (pid, _) ->
                val p = state.playerById(pid) ?: return@forEach
                val canAfford = p.hasResources(trade.requesting)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = p.name,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = CatanPalette.WarmIvory,
                    )
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.tradeAccepted()
                            onRespond(pid, true)
                        },
                        enabled = canAfford,
                        shimmer = false,
                        accentStart = CatanPalette.PositiveEmerald,
                        accentEnd = CatanPalette.PositiveEmeraldDark,
                        bevelBottomColor = CatanPalette.ForestCanopy,
                        cornerRadius = 10.dp,
                    ) {
                        Text(
                            text = CatanStrings.accept(isPersian),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = CatanPalette.WarmIvory,
                        )
                    }
                    if (onCounterOffer != null) {
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onCounterOffer(pid, trade)
                            },
                            border = BorderStroke(1.dp, CatanPalette.CompassGold.copy(alpha = 0.80f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("catan_trade_counter_btn"),
                        ) {
                            Text(
                                text = CatanStrings.counterOffer(isPersian),
                                color = CatanPalette.CompassGold,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.tradeRejected()
                            onRespond(pid, false)
                        },
                        border = BorderStroke(1.dp, CatanPalette.DangerCrimson.copy(alpha = 0.72f)),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(CatanStrings.decline(isPersian), color = CatanPalette.WarmIvory)
                    }
                }
            }

            if (isProposer || isPassAndPlay) {
                OutlinedButton(
                    onClick = {
                        haptics.cardTap()
                        onCancel()
                    },
                    border = BorderStroke(1.dp, CatanPalette.CompassGoldMuted.copy(alpha = 0.65f)),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text(CatanStrings.cancel(isPersian), color = CatanPalette.WarmSubtext)
                }
            }
        }
    }
}

@Composable
private fun CatanTradeResourceChip(
    resource: CatanResource,
    qty: Int,
    isPersian: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = catanResourceColor(resource).copy(alpha = 0.85f),
        border = BorderStroke(1.dp, CatanPalette.ParlorParchment.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(text = catanResourceGlyph(resource), fontSize = 11.sp)
            Text(
                text = "${qty}× ${CatanStrings.resourceShort(resource, isPersian)}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = CatanPalette.HarborSailIvory,
            )
        }
    }
}

/**
 * Miniature procedural caravel trade ship icon used inside the Maritime Harbor Fleet strip.
 */
@Composable
private fun CatanMiniTradeShipIcon(
    sailAccent: Color,
    pennantColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f

        // Hull
        val hullPath = Path().apply {
            moveTo(w * 0.10f, h * 0.66f)
            lineTo(w * 0.90f, h * 0.66f)
            lineTo(w * 0.74f, h * 0.88f)
            lineTo(w * 0.26f, h * 0.88f)
            close()
        }
        drawPath(hullPath, color = CatanPalette.HarborDockWood)
        drawLine(
            color = pennantColor,
            start = Offset(w * 0.22f, h * 0.76f),
            end = Offset(w * 0.78f, h * 0.76f),
            strokeWidth = h * 0.08f,
            cap = StrokeCap.Round,
        )

        // Mast
        drawLine(
            color = CatanPalette.WoodTrunk,
            start = Offset(cx, h * 0.68f),
            end = Offset(cx, h * 0.10f),
            strokeWidth = w * 0.08f,
            cap = StrokeCap.Round,
        )

        // Billowing sail
        val sailPath = Path().apply {
            moveTo(w * 0.24f, h * 0.26f)
            lineTo(w * 0.76f, h * 0.26f)
            quadraticTo(w * 0.86f, h * 0.44f, w * 0.74f, h * 0.61f)
            lineTo(w * 0.26f, h * 0.61f)
            quadraticTo(w * 0.34f, h * 0.44f, w * 0.24f, h * 0.26f)
            close()
        }
        drawPath(sailPath, color = CatanPalette.HarborSailIvory)
        drawPath(
            sailPath,
            color = sailAccent,
            style = Stroke(width = w * 0.07f, join = StrokeJoin.Round),
        )

        // Masthead pennant
        val pennant = Path().apply {
            moveTo(cx, h * 0.08f)
            lineTo(w * 0.80f, h * 0.15f)
            lineTo(cx, h * 0.22f)
            close()
        }
        drawPath(pennant, color = pennantColor)
    }
}
