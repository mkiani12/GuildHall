package com.example.games.powergrid.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.PowerGridPalette
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.model.PowerGridMapRules
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens

/**
 * Physical tabletop Resource Market track embedded directly along the bottom frame of the Power Grid
 * game board. Displays price brackets 1..8 (Coal, Oil, Garbage, Uranium) plus Uranium's 10/12/14/16
 * surge brackets with miniature token pips, live country-rule indicators (Germany Step-3 Nuclear
 * Phase-Out / USA Abundant Coal), interactive tap-to-buy queuing during Buy Resources, and a 1-tap
 * Expand button opening a full-clarity market modal.
 */
@Composable
fun PowerGridOnBoardResourceTrack(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    activePlayer: PowerGridPlayer?,
    canControlFuelBuy: Boolean,
    onConfirmPurchase: (Map<PowerGridResource, Int>, Int) -> Unit,
    onSkipBuy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    val rules = remember(state.map) { PowerGridMapCatalog.specFor(state.map).rules }
    val cart = remember(state.matchId, state.round, state.phase, activePlayer?.id) {
        mutableStateMapOf<PowerGridResource, Int>()
    }
    var marketChoice by remember(state.matchId, state.round, state.phase) { mutableIntStateOf(0) }
    var showExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(state.actionCounter, state.phase, activePlayer?.id) {
        if (!canControlFuelBuy) {
            cart.clear()
        }
    }

    val queuedMap: Map<PowerGridResource, Int> = cart.filterValues { it > 0 }
    val cartCost: Int = remember(state.resourceSlots, queuedMap, rules.resourcePurchaseSurcharge) {
        computeFuelCartCost(state.resourceSlots, queuedMap, rules.resourcePurchaseSurcharge) ?: 0
    }
    val cartValid: Boolean = remember(activePlayer, queuedMap, cartCost, state.modules) {
        if (!canControlFuelBuy || activePlayer == null || queuedMap.isEmpty()) {
            false
        } else {
            cartCost <= activePlayer.money &&
                PowerGridNetwork.storeResources(activePlayer, queuedMap, state.modules) != null
        }
    }

    fun canAddOne(resource: PowerGridResource): Boolean {
        if (!canControlFuelBuy || activePlayer == null) return false
        val nextQty = (cart[resource] ?: 0) + 1
        val available = PowerGridMarket.availableUnits(state.resourceSlots[resource])
        if (nextQty > available) return false
        val candidate = queuedMap + (resource to nextQty)
        val cost = computeFuelCartCost(state.resourceSlots, candidate, rules.resourcePurchaseSurcharge) ?: return false
        if (cost > activePlayer.money) return false
        return PowerGridNetwork.storeResources(activePlayer, candidate, state.modules) != null
    }

    fun increment(resource: PowerGridResource) {
        if (!canAddOne(resource)) return
        haptics.cardTap()
        cart[resource] = (cart[resource] ?: 0) + 1
    }

    fun decrement(resource: PowerGridResource) {
        val current = cart[resource] ?: 0
        if (current <= 0) return
        haptics.cardTap()
        if (current == 1) cart.remove(resource) else cart[resource] = current - 1
    }

    val nuclearHalted = rules.uraniumStep3PhaseOut && state.step >= 3
    val usaCoalActive = rules.coalExtraLowSlotCapacity > 0 || rules.coalEarlyReplenishBonus > 0

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("powergrid_onboard_resource_track"),
        shape = RoundedCornerShape(14.dp),
        color = PowerGridPalette.MapPaper,
        border = BorderStroke(1.5.dp, PowerGridPalette.BezelBrass),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Track Header + Map Special Rule Badge + Expand Button (48dp touch target)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = strings.t("ON-BOARD RESOURCE MARKET", "بازار منابع روی تخته"),
                        color = PowerGridPalette.MapInk,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = if (strings.isPersian) 0.sp else 0.7.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = when {
                        nuclearHalted -> strings.t(
                            "Nuclear Phase-Out: Uranium refill halted (Step 3)",
                            "خروج هسته‌ای: شارژ اورانیوم متوقف شد (مرحله ۳)",
                        )
                        rules.uraniumStep3PhaseOut -> strings.t(
                            "Germany rule: Uranium halts refilling in Step 3",
                            "قانون آلمان: شارژ اورانیوم در مرحله ۳ متوقف می‌شود",
                        )
                        usaCoalActive -> strings.t(
                            "USA rule: 4-slot Coal (1–4 E) · +2 Coal refill in Steps 1–2",
                            "قانون آمریکا: ۴ جایگاه زغال (۱ تا ۴) · +۲ شارژ در مراحل ۱ و ۲",
                        )
                        else -> strings.t(
                            "Tap expand for full supply & refill schedule",
                            "برای نمای کامل و جدول شارژ، باز کردن را بزنید",
                        )
                    }
                    Text(
                        text = subtitle,
                        color = if (nuclearHalted) PowerGridPalette.SignalRedDeep else PowerGridPalette.MapInkMuted,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("powergrid_resource_rule_badge"),
                    )
                }
                IconButton(
                    onClick = {
                        haptics.cardTap()
                        showExpanded = true
                    },
                    modifier = Modifier.testTag("powergrid_resource_track_expand_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenInFull,
                        contentDescription = strings.t("Expand resource market", "بزرگ‌نمایی بازار منابع"),
                        tint = PowerGridPalette.BusbarCopperDeep,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            // Visual Price-Slot Strip (1..8 + Uranium 10/12/14/16) — mirrors physical Power Grid board
            ResourcePriceBoardCanvas(
                state = state,
                rules = rules,
                queued = queuedMap,
                compact = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable {
                        haptics.cardTap()
                        showExpanded = true
                    }
                    .testTag("powergrid_resource_board_strip")
                    .semantics {
                        contentDescription = strings.t(
                            "Resource market price track from 1 to 16 Elektro. Tap to expand.",
                            "مسیر قیمت بازار منابع از ۱ تا ۱۶ الکترو. برای بزرگ‌نمایی بزنید.",
                        )
                    },
            )

            // Quick Summary / Tap-to-Buy Fuel Row (always 48dp touch height)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                PowerGridResource.entries.forEach { resource ->
                    val available = PowerGridMarket.availableUnits(state.resourceSlots[resource])
                    val cheapest = PowerGridMarket.cheapestPrice(state.resourceSlots[resource])
                    val queuedQty = cart[resource] ?: 0
                    val addable = canAddOne(resource)
                    val halted = resource == PowerGridResource.URANIUM && nuclearHalted
                    val accent = PowerGridTokens.resourceAccent(resource)
                    val chipTag = "powergrid_board_fuel_add_${resource.key}"
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = when {
                            queuedQty > 0 -> accent.copy(alpha = 0.22f)
                            halted -> PowerGridPalette.SignalRed.copy(alpha = 0.12f)
                            else -> PowerGridPalette.Porcelain
                        },
                        border = BorderStroke(
                            width = if (queuedQty > 0 || addable) 1.3.dp else 0.9.dp,
                            color = when {
                                queuedQty > 0 -> accent
                                halted -> PowerGridPalette.SignalRedDeep.copy(alpha = 0.65f)
                                addable -> PowerGridPalette.BusbarCopper
                                else -> PowerGridPalette.MapPaperEdge
                            },
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                enabled = canControlFuelBuy || true,
                                onClick = {
                                    if (canControlFuelBuy) {
                                        if (addable) {
                                            increment(resource)
                                        } else if (queuedQty > 0) {
                                            decrement(resource)
                                        } else {
                                            showExpanded = true
                                        }
                                    } else {
                                        haptics.cardTap()
                                        showExpanded = true
                                    }
                                },
                            )
                            .testTag(chipTag),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                PowerGridResourceGlyph(
                                    resource = resource,
                                    tint = PowerGridTokens.resourceColor(resource),
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = strings.resourceShort(resource, rules.biogas),
                                    color = PowerGridPalette.MapInk,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = if (queuedQty > 0) {
                                    "+${strings.digits(queuedQty)} · ${cheapest?.let { strings.money(it) } ?: "—"}"
                                } else if (cheapest != null) {
                                    "${strings.money(cheapest)} (${strings.digits(available)})"
                                } else {
                                    strings.t("Empty", "خالی")
                                },
                                color = when {
                                    queuedQty > 0 -> PowerGridPalette.SignalJade
                                    halted -> PowerGridPalette.SignalRedDeep
                                    else -> PowerGridPalette.MapInkMuted
                                },
                                fontFamily = PowerGridTokens.monoFont(),
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // Inline Tap-to-Buy Cart Bar during BUY_RESOURCES
            if (canControlFuelBuy && activePlayer != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PowerGridPalette.PanelSteel,
                    border = BorderStroke(1.dp, PowerGridPalette.BezelBrass.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("powergrid_board_fuel_cart"),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        if (rules.twoResourceMarkets) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                listOf(0 to strings.marketOne, 1 to strings.marketTwo).forEach { (idx, label) ->
                                    OutlinedButton(
                                        onClick = { marketChoice = idx },
                                        border = BorderStroke(
                                            1.dp,
                                            if (marketChoice == idx) PowerGridTokens.accentGold else PowerGridTokens.uiBorder,
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    ) {
                                        Text(
                                            text = label,
                                            color = if (marketChoice == idx) PowerGridTokens.accentGold else PowerGridTokens.uiTextMuted,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (queuedMap.isEmpty()) {
                                        strings.t("Tap fuel above to queue", "برای خرید، سوخت بالا را بزنید")
                                    } else {
                                        queuedMap.entries.joinToString(" · ") { (res, qty) ->
                                            "${strings.resourceShort(res, rules.biogas)} ×${strings.digits(qty)}"
                                        }
                                    },
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${strings.totalCostLabel}: ${strings.money(cartCost)} · ${strings.cashLabel}: ${strings.money(activePlayer.money)}",
                                    color = PowerGridTokens.accentGold,
                                    fontFamily = PowerGridTokens.monoFont(),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                            if (queuedMap.isNotEmpty()) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        cart.clear()
                                    },
                                    border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("powergrid_board_fuel_clear"),
                                ) {
                                    Text(
                                        text = strings.clearAll,
                                        color = PowerGridTokens.uiTextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.cardTap()
                                    cart.clear()
                                    onSkipBuy()
                                },
                                border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("powergrid_board_fuel_skip"),
                            ) {
                                Text(
                                    text = strings.skipLabel,
                                    color = PowerGridTokens.uiTextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            BeveledLacquerCtaButton(
                                onClick = {
                                    if (cartValid) {
                                        haptics.tilePlace()
                                        val purchaseCopy = queuedMap.toMap()
                                        cart.clear()
                                        onConfirmPurchase(purchaseCopy, marketChoice)
                                    }
                                },
                                enabled = cartValid,
                                cornerRadius = 10.dp,
                                contentPaddingHorizontal = 10.dp,
                                contentPaddingVertical = 6.dp,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("powergrid_board_fuel_confirm"),
                            ) {
                                Text(
                                    text = strings.confirmLabel,
                                    color = PowerGridTokens.WarmIvory,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showExpanded) {
        PowerGridExpandedResourceDialog(
            state = state,
            strings = strings,
            rules = rules,
            activePlayer = activePlayer,
            canControlFuelBuy = canControlFuelBuy,
            initialCart = queuedMap,
            initialMarketChoice = marketChoice,
            onConfirmPurchase = { purchases, chosenMarket ->
                cart.clear()
                showExpanded = false
                onConfirmPurchase(purchases, chosenMarket)
            },
            onSkipBuy = {
                cart.clear()
                showExpanded = false
                onSkipBuy()
            },
            onDismiss = { showExpanded = false },
        )
    }
}

/**
 * Tactile tabletop Resource Market Canvas: renders price boxes 1..8 across all 4 fuels plus
 * Uranium's 10/12/14/16 surge strip with miniature wooden-cube/barrel/rod tokens and capacity slots.
 */
@Composable
private fun ResourcePriceBoardCanvas(
    state: PowerGridMatchState,
    rules: PowerGridMapRules,
    queued: Map<PowerGridResource, Int>,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val nuclearHalted = rules.uraniumStep3PhaseOut && state.step >= 3
    val coalColor = PowerGridPalette.FuelCoal
    val coalLight = PowerGridPalette.FuelCoalLight
    val oilColor = PowerGridPalette.FuelOil
    val oilLight = PowerGridPalette.FuelOilLight
    val garbageColor = PowerGridPalette.FuelGarbage
    val garbageLight = PowerGridPalette.FuelGarbageLight
    val uraniumColor = PowerGridPalette.FuelUranium
    val uraniumGlow = PowerGridPalette.FuelUraniumGlow
    val paperShade = PowerGridPalette.MapPaperShade
    val paperEdge = PowerGridPalette.MapPaperEdge
    val brass = PowerGridPalette.BezelBrass
    val ink = PowerGridPalette.MapInk
    val porcelain = PowerGridPalette.Porcelain
    val highlightGreen = PowerGridPalette.SignalJadeBright

    val simulatedRemaining = remember(state.resourceSlots, queued) {
        val result = state.resourceSlots.toMutableMap()
        queued.forEach { (res, qty) ->
            if (qty > 0) {
                PowerGridMarket.buy(result, res, qty)?.let { (after, _) ->
                    result[res] = after
                }
            }
        }
        result
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = paperShade,
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        )

        // 12 columns total: 8 standard price brackets (1..8) + 4 Uranium surge brackets (10, 12, 14, 16)
        val totalCols = 12
        val padX = 4.dp.toPx()
        val padY = 4.dp.toPx()
        val colGap = 2.dp.toPx()
        val colW = (w - padX * 2f - colGap * (totalCols - 1)) / totalCols
        val headerH = if (compact) 15.dp.toPx() else 20.dp.toPx()
        val bodyH = h - padY * 2f - headerH
        val prices = listOf(1, 2, 3, 4, 5, 6, 7, 8, 10, 12, 14, 16)

        val resources = listOf(
            PowerGridResource.COAL,
            PowerGridResource.OIL,
            PowerGridResource.GARBAGE,
            PowerGridResource.URANIUM,
        )

        prices.forEachIndexed { colIndex, price ->
            val x = padX + colIndex * (colW + colGap)
            val isSurge = price > 8
            val cellBg = if (isSurge) {
                if (nuclearHalted) PowerGridPalette.SignalRed.copy(alpha = 0.14f) else uraniumColor.copy(alpha = 0.12f)
            } else {
                porcelain.copy(alpha = 0.92f)
            }
            drawRoundRect(
                color = cellBg,
                topLeft = Offset(x, padY),
                size = Size(colW, h - padY * 2f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            )
            drawRoundRect(
                color = if (isSurge) uraniumColor.copy(alpha = 0.45f) else paperEdge,
                topLeft = Offset(x, padY),
                size = Size(colW, h - padY * 2f),
                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                style = Stroke(width = 0.8.dp.toPx()),
            )

            // Price pill header bar
            val pillH = headerH - 2.dp.toPx()
            drawRoundRect(
                color = if (isSurge) uraniumColor else brass.copy(alpha = 0.88f),
                topLeft = Offset(x + 1.dp.toPx(), padY + 1.dp.toPx()),
                size = Size(colW - 2.dp.toPx(), pillH),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
            )
            val pricePaint = android.graphics.Paint().apply {
                isAntiAlias = true
                color = if (isSurge) android.graphics.Color.WHITE else android.graphics.Color.rgb(23, 38, 45)
                textSize = if (compact) 8.5.sp.toPx() else 11.sp.toPx()
                isFakeBoldText = true
                textAlign = android.graphics.Paint.Align.CENTER
            }
            drawContext.canvas.nativeCanvas.drawText(
                price.toString(),
                x + colW / 2f,
                padY + pillH * 0.78f,
                pricePaint,
            )

            // Fuel token slots inside this price bracket
            if (isSurge) {
                val avail = state.resourceSlots[PowerGridResource.URANIUM]?.get(price) ?: 0
                val rem = simulatedRemaining[PowerGridResource.URANIUM]?.get(price) ?: 0
                val queuedHere = (avail - rem).coerceAtLeast(0)
                val centerX = x + colW / 2f
                val centerY = padY + headerH + bodyH / 2f
                val rodW = (colW * 0.46f).coerceAtMost(14.dp.toPx())
                val rodH = (bodyH * 0.44f).coerceAtMost(24.dp.toPx())
                val filled = avail > 0
                drawRoundRect(
                    color = when {
                        queuedHere > 0 -> highlightGreen
                        filled -> uraniumColor
                        else -> paperEdge.copy(alpha = 0.35f)
                    },
                    topLeft = Offset(centerX - rodW / 2f, centerY - rodH / 2f),
                    size = Size(rodW, rodH),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                )
                if (filled) {
                    drawRoundRect(
                        color = uraniumGlow.copy(alpha = 0.7f),
                        topLeft = Offset(centerX - rodW * 0.25f, centerY - rodH * 0.3f),
                        size = Size(rodW * 0.5f, rodH * 0.6f),
                        cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx()),
                    )
                }
            } else {
                val rowH = bodyH / 4f
                resources.forEachIndexed { rowIdx, res ->
                    val cap = PowerGridMarket.slotCapacity(res, price, rules)
                    val avail = state.resourceSlots[res]?.get(price) ?: 0
                    val rem = simulatedRemaining[res]?.get(price) ?: 0
                    val rowTop = padY + headerH + rowIdx * rowH
                    val pipGap = 1.4.dp.toPx()
                    val innerW = colW - 3.dp.toPx()
                    val pipW = ((innerW - pipGap * (cap - 1)) / cap).coerceAtLeast(2.dp.toPx())
                    val pipH = (rowH - 3.dp.toPx()).coerceIn(3.5.dp.toPx(), 11.dp.toPx())
                    val pipY = rowTop + (rowH - pipH) / 2f

                    val (fill, shine) = when (res) {
                        PowerGridResource.COAL -> coalColor to coalLight
                        PowerGridResource.OIL -> oilColor to oilLight
                        PowerGridResource.GARBAGE -> garbageColor to garbageLight
                        PowerGridResource.URANIUM -> uraniumColor to uraniumGlow
                    }
                    // Render empty sockets on the left, filled tokens on the right (cheapest consumed first)
                    for (slot in 0 until cap) {
                        val px = x + 1.5.dp.toPx() + slot * (pipW + pipGap)
                        val occupiedIndex = cap - 1 - slot
                        val isPresent = occupiedIndex < avail
                        val isQueuedToBuy = isPresent && occupiedIndex >= rem
                        val color = when {
                            isQueuedToBuy -> highlightGreen
                            isPresent -> fill
                            else -> paperEdge.copy(alpha = 0.34f)
                        }
                        drawRoundRect(
                            color = color,
                            topLeft = Offset(px, pipY),
                            size = Size(pipW, pipH),
                            cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx()),
                        )
                        if (isPresent && !isQueuedToBuy) {
                            drawRoundRect(
                                color = shine.copy(alpha = 0.55f),
                                topLeft = Offset(px + pipW * 0.18f, pipY + pipH * 0.14f),
                                size = Size(pipW * 0.64f, pipH * 0.30f),
                                cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-bleed expanded Resource Market modal allowing comfortable inspection of every price slot,
 * upcoming Bureaucracy refill counts (highlighting Germany's Step-3 Uranium halt and USA's +2 Coal
 * bonus), and full purchase controls during BUY_RESOURCES.
 */
@Composable
fun PowerGridExpandedResourceDialog(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    rules: PowerGridMapRules,
    activePlayer: PowerGridPlayer?,
    canControlFuelBuy: Boolean,
    initialCart: Map<PowerGridResource, Int>,
    initialMarketChoice: Int,
    onConfirmPurchase: (Map<PowerGridResource, Int>, Int) -> Unit,
    onSkipBuy: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val selections = remember(state.actionCounter) {
        mutableStateMapOf<PowerGridResource, Int>().apply {
            PowerGridResource.entries.forEach { put(it, initialCart[it] ?: 0) }
        }
    }
    var marketChoice by remember { mutableIntStateOf(initialMarketChoice) }
    val refillCounts = remember(state.map, state.players.size, state.step, state.fabledCardId) {
        val fabled = com.example.games.powergrid.engine.PowerGridEngine.activeFabledCard(state)
        PowerGridMarket.replenishCounts(state.map, state.players.size, state.step, fabled)
    }
    val chosenMap = selections.filterValues { it > 0 }
    val totalCost = remember(state.resourceSlots, chosenMap, rules.resourcePurchaseSurcharge) {
        computeFuelCartCost(state.resourceSlots, chosenMap, rules.resourcePurchaseSurcharge) ?: 0
    }
    val canConfirm = canControlFuelBuy && activePlayer != null && chosenMap.isNotEmpty() &&
        totalCost <= activePlayer.money &&
        PowerGridNetwork.storeResources(activePlayer, chosenMap, state.modules) != null

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(16.dp)
                .testTag("powergrid_expanded_resource_dialog"),
            shape = RoundedCornerShape(20.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.5.dp, PowerGridPalette.BezelBrass),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.t("Resource Market Board", "تخته بازار منابع"),
                            color = PowerGridTokens.uiTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "${strings.map(state.map)} · ${strings.roundStep(state.round, state.step)}",
                            color = PowerGridTokens.accentGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("powergrid_expanded_resource_close"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.closeLabel,
                            tint = PowerGridTokens.uiTextMuted,
                        )
                    }
                }

                // Enlarged, horizontally scrollable full tabletop track
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    ResourcePriceBoardCanvas(
                        state = state,
                        rules = rules,
                        queued = chosenMap,
                        compact = false,
                        modifier = Modifier
                            .width(540.dp)
                            .height(148.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                }

                // Country rule callout
                if (rules.uraniumStep3PhaseOut || rules.coalExtraLowSlotCapacity > 0 || rules.coalEarlyReplenishBonus > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PowerGridPalette.BezelBrass.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, PowerGridPalette.BezelBrass.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = if (rules.uraniumStep3PhaseOut) {
                                if (state.step >= 3) {
                                    strings.t(
                                        "Germany Nuclear Phase-Out ACTIVE: Uranium no longer refills at Bureaucracy.",
                                        "خروج از هسته‌ای آلمان فعال است: اورانیوم دیگر در بوروکراسی شارژ نمی‌شود.",
                                    )
                                } else {
                                    strings.t(
                                        "Germany Nuclear Phase-Out: Once Step 3 begins, Uranium stops refilling.",
                                        "خروج از هسته‌ای آلمان: با شروع مرحله ۳، شارژ اورانیوم متوقف می‌شود.",
                                    )
                                }
                            } else {
                                strings.t(
                                    "USA Abundant Coal: Price boxes 1–4 hold 4 Coal each (28 start) and refill +2 extra Coal in Steps 1–2.",
                                    "زغال‌سنگ فراوان آمریکا: جایگاه‌های ۱ تا ۴ هر کدام ۴ زغال دارند (۲۸ شروع) و در مراحل ۱ و ۲، +۲ زغال اضافه شارژ می‌شود.",
                                )
                            },
                            color = PowerGridTokens.accentGold,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                // Per-resource supply, refill rate, and interactive purchase steppers
                PowerGridResource.entries.forEach { resource ->
                    val available = PowerGridMarket.availableUnits(state.resourceSlots[resource])
                    val cheapest = PowerGridMarket.cheapestPrice(state.resourceSlots[resource])
                    val refill = refillCounts[resource] ?: 0
                    val qty = selections[resource] ?: 0
                    val isHaltedUranium = resource == PowerGridResource.URANIUM && rules.uraniumStep3PhaseOut && state.step >= 3
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PowerGridTokens.uiSurfaceAlt,
                        border = BorderStroke(1.dp, PowerGridTokens.resourceAccent(resource).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PowerGridResourceToken(resource = resource, size = 30.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.resource(resource, rules.biogas),
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Black,
                                )
                                Text(
                                    text = buildString {
                                        append("${strings.availableLabel}: ${strings.digits(available)}")
                                        if (cheapest != null) append(" · ${strings.t("From", "از")} ${strings.money(cheapest)}")
                                        append(" · ")
                                        if (isHaltedUranium) {
                                            append(strings.t("Refill: 0 (Phase-Out)", "شارژ: ۰ (توقف)"))
                                        } else {
                                            append(strings.t("Refill: +$refill/rd", "شارژ: +${strings.digits(refill)}/دور"))
                                        }
                                    },
                                    color = if (isHaltedUranium) PowerGridTokens.dangerText else PowerGridTokens.uiTextMuted,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                            if (canControlFuelBuy && activePlayer != null) {
                                IconButton(
                                    onClick = {
                                        if (qty > 0) {
                                            haptics.cardTap()
                                            selections[resource] = qty - 1
                                        }
                                    },
                                    enabled = qty > 0,
                                    modifier = Modifier.testTag("powergrid_expanded_fuel_minus_${resource.key}"),
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = strings.t("Decrease", "کاهش"), tint = PowerGridTokens.uiTextPrimary)
                                }
                                Text(
                                    text = strings.digits(qty),
                                    color = PowerGridTokens.accentGold,
                                    fontFamily = PowerGridTokens.monoFont(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Black,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.widthIn(min = 24.dp),
                                )
                                val canPlus = qty < available && run {
                                    val cand = chosenMap + (resource to (qty + 1))
                                    val cost = computeFuelCartCost(state.resourceSlots, cand, rules.resourcePurchaseSurcharge)
                                    cost != null && cost <= activePlayer.money &&
                                        PowerGridNetwork.storeResources(activePlayer, cand, state.modules) != null
                                }
                                IconButton(
                                    onClick = {
                                        if (canPlus) {
                                            haptics.cardTap()
                                            selections[resource] = qty + 1
                                        }
                                    },
                                    enabled = canPlus,
                                    modifier = Modifier.testTag("powergrid_expanded_fuel_plus_${resource.key}"),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = strings.t("Increase", "افزایش"), tint = PowerGridTokens.accentGold)
                                }
                            }
                        }
                    }
                }

                if (canControlFuelBuy && activePlayer != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${strings.totalCostLabel}: ${strings.money(totalCost)}",
                                color = PowerGridTokens.accentGold,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Black,
                            )
                            Text(
                                text = "${strings.cashLabel}: ${strings.money(activePlayer.money)}",
                                color = PowerGridTokens.uiTextMuted,
                                fontSize = 10.sp,
                            )
                        }
                        OutlinedButton(
                            onClick = onSkipBuy,
                            border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(strings.skipLabel, color = PowerGridTokens.uiTextMuted, fontWeight = FontWeight.Bold)
                        }
                        BeveledLacquerCtaButton(
                            onClick = { onConfirmPurchase(chosenMap, marketChoice) },
                            enabled = canConfirm,
                            cornerRadius = 10.dp,
                            contentPaddingHorizontal = 14.dp,
                            contentPaddingVertical = 8.dp,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("powergrid_expanded_fuel_confirm"),
                        ) {
                            Text(strings.confirmLabel, color = PowerGridTokens.WarmIvory, fontWeight = FontWeight.Black)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(strings.closeLabel, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun computeFuelCartCost(
    slots: Map<PowerGridResource, Map<Int, Int>>,
    purchases: Map<PowerGridResource, Int>,
    surchargePerUnit: Int,
): Int? {
    val working = slots.toMutableMap()
    var total = 0
    for ((resource, qty) in purchases) {
        if (qty <= 0) continue
        val result = PowerGridMarket.buy(working, resource, qty, surchargePerUnit) ?: return null
        working[resource] = result.first
        total += result.second
    }
    return total
}
