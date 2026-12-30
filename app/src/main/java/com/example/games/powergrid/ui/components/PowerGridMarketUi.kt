package com.example.games.powergrid.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridBotAi
import com.example.games.powergrid.engine.PowerGridEngine
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.ui.PowerGridStrings
import com.example.games.powergrid.ui.theme.PowerGridTokens
import kotlin.math.max

@Composable
fun PowerGridPlantMarketRow(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    selectedPlantId: String?,
    onPlantClick: ((String) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val rules = remember(state.map) { PowerGridMapCatalog.specFor(state.map).rules }
    val activePlayer = remember(state.turnOrder, state.phasePlayerIndex, state.phase, state.players) {
        state.currentPhasePlayerId()?.let { state.playerById(it) }
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        PowerGridSectionLabel(
            text = strings.currentMarketLabel,
            trailing = strings.t("Deck ${state.plantDeck.size} · Step ${state.step}", "دسته ${strings.digits(state.plantDeck.size)} · مرحله ${strings.digits(state.step)}"),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("powergrid_market_current"),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            state.marketCurrent.forEach { plantId ->
                val plant = PowerGridPlantCatalog.plantById(plantId) ?: return@forEach
                val minBid = PowerGridEngine.minBidFor(state, plant)
                val affordable = activePlayer?.money?.let { it >= minBid } ?: true
                PowerGridPlantCard(
                    plantId = plantId,
                    strings = strings,
                    minBid = minBid,
                    selected = selectedPlantId == plantId || state.auction?.plantId == plantId,
                    affordable = affordable,
                    onClick = onPlantClick?.let { click -> { click(plantId) } },
                    modifier = Modifier.width(96.dp),
                    testTag = "powergrid_market_plant_$plantId",
                )
            }
        }
        PowerGridSectionLabel(
            text = strings.futureMarketLabel,
            trailing = strings.t("${state.marketFuture.size} upcoming", "${strings.digits(state.marketFuture.size)} آتی"),
        )
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            state.marketFuture.forEachIndexed { index, plantId ->
                PowerGridPlantCard(
                    plantId = plantId,
                    strings = strings,
                    faceDown = false,
                    compact = true,
                    modifier = Modifier.width(76.dp),
                    testTag = "powergrid_future_plant_$index",
                )
            }
            if (state.marketFuture.isEmpty()) {
                Text(
                    text = strings.t("Step 3: all plants are in the current market.", "مرحله ۳: همه نیروگاه‌ها در بازار فعلی هستند."),
                    color = PowerGridTokens.uiTextMuted,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(vertical = 8.dp),
                )
            }
        }
    }
}

@Composable
fun PowerGridResourceStrip(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    val rules = remember(state.map) { PowerGridMapCatalog.specFor(state.map).rules }
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        PowerGridResource.entries.forEach { resource ->
            val slots = state.resourceSlots[resource]
            val cheapest = PowerGridMarket.cheapestPrice(slots)
            val available = PowerGridMarket.availableUnits(slots)
            val accent = PowerGridTokens.resourceAccent(resource)
            val maxPrice = PowerGridRules.maxFuelPriceSlots(resource)
            val maxPerSlot = PowerGridRules.maxFuelPerPriceSlot(resource)
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.82f),
                border = BorderStroke(0.9.dp, accent.copy(alpha = 0.48f)),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    PowerGridResourceToken(resource = resource, size = 23.dp)
                    Text(
                        text = strings.resourceShort(resource, rules.biogas),
                        color = PowerGridTokens.uiTextPrimary,
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = cheapest?.let { strings.money(it) } ?: "—",
                        color = accent,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Black,
                    )
                    val cheapestDotColor = PowerGridTokens.accentGold
                    Canvas(modifier = Modifier.fillMaxWidth().height(13.dp)) {
                        val gap = 1.dp.toPx()
                        val barWidth = ((size.width - gap * (maxPrice - 1)) / maxPrice).coerceAtLeast(1f)
                        for (price in 1..maxPrice) {
                            val count = slots?.get(price) ?: 0
                            val x = (price - 1) * (barWidth + gap)
                            if (count > 0) {
                                val ratio = (count.toFloat() / maxPerSlot).coerceIn(0.15f, 1f)
                                val barHeight = size.height * ratio
                                drawRoundRect(
                                    color = accent.copy(alpha = 0.38f + 0.55f * ratio),
                                    topLeft = Offset(x, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx()),
                                )
                            }
                        }
                        cheapest?.let { price ->
                            drawCircle(
                                color = cheapestDotColor,
                                radius = 2.2.dp.toPx(),
                                center = Offset((price - 0.5f) * (barWidth + gap), 2.2.dp.toPx()),
                            )
                        }
                    }
                    Text(
                        text = strings.t("$available left", "${strings.digits(available)} مانده"),
                        color = PowerGridTokens.uiTextFaint,
                        fontSize = 7.5.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun PowerGridAuctionPanel(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    canControlActivePlayer: Boolean,
    onAction: (PowerGridAction) -> Unit,
    modifier: Modifier = Modifier,
    animationsEnabled: Boolean = true,
) {
    val haptics = rememberBoardHaptics()
    val auction = state.auction
    val activeId = remember(state) { PowerGridBotAi.currentActorId(state) }
    val activePlayer = activeId?.let { state.playerById(it) }
    val isLocalTurn = canControlActivePlayer && activePlayer != null && !activePlayer.isBot
    val bidPulse = remember { Animatable(1f) }
    LaunchedEffect(auction?.highBid, auction?.highBidderId, animationsEnabled) {
        if (animationsEnabled && auction != null) {
            bidPulse.snapTo(1.18f)
            bidPulse.animateTo(1f, tween(durationMillis = 430))
        }
    }
    PowerGridPanelSurface(modifier = modifier, accent = PowerGridTokens.accentGold) {
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            PowerGridSectionLabel(
                text = strings.auctionTitle,
                trailing = strings.roundStep(state.round, state.step),
            )
            if (auction == null) {
                val starter = state.currentPhasePlayerId()
                val starterName = starter?.let { state.playerById(it)?.name }.orEmpty()
                val roundOneNoPlant = state.round == 1 && activePlayer?.plants?.isEmpty() == true
                Text(
                    text = if (isLocalTurn) strings.auctionHint else strings.t(
                        "Waiting for $starterName to open an auction or pass.",
                        "در انتظار $starterName برای آغاز مزایده یا انصراف.",
                    ),
                    color = PowerGridTokens.uiTextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (roundOneNoPlant) {
                    Text(
                        text = strings.roundOneMustBuy,
                        color = PowerGridTokens.warningText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                if (isLocalTurn && starter != null) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onAction(PowerGridAction.PassAuction(starter))
                        },
                        enabled = !roundOneNoPlant,
                        border = BorderStroke(1.1.dp, PowerGridTokens.uiBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("powergrid_pass_auction_btn"),
                    ) {
                        Text(strings.passAuctionLabel, fontWeight = FontWeight.Bold, color = PowerGridTokens.uiTextPrimary)
                    }
                }
            } else {
                val plant = PowerGridPlantCatalog.plantById(auction.plantId)
                val highBidder = state.playerById(auction.highBidderId)
                val currentBidder = state.playerById(auction.currentBidderId)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PowerGridPlantCard(
                        plantId = auction.plantId,
                        strings = strings,
                        minBid = plant?.let { PowerGridEngine.minBidFor(state, it) },
                        selected = true,
                        modifier = Modifier.width(100.dp),
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = strings.t("High bid", "بالاترین پیشنهاد"),
                            color = PowerGridTokens.uiTextFaint,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = if (strings.isPersian) 0.sp else 1.sp,
                        )
                        Text(
                            text = strings.money(auction.highBid),
                            color = PowerGridTokens.accentGold,
                            fontFamily = PowerGridTokens.monoFont(),
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            modifier = Modifier.graphicsLayer {
                                scaleX = bidPulse.value
                                scaleY = bidPulse.value
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            },
                        )
                        Text(
                            text = highBidder?.let { strings.t("by ${it.name}", "از ${it.name}") }.orEmpty(),
                            color = PowerGridTokens.uiTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = if (isLocalTurn) {
                                strings.t("Your turn to bid or pass", "نوبت شما برای پیشنهاد یا رد کردن")
                            } else {
                                strings.t("Waiting for ${currentBidder?.name}", "در انتظار ${currentBidder?.name}")
                            },
                            color = if (isLocalTurn) PowerGridTokens.positiveText else PowerGridTokens.uiTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                if (isLocalTurn && currentBidder != null) {
                    val maxBid = currentBidder.money
                    val nextBid = auction.highBid + 1
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(1, 5, 10).forEach { increment ->
                            val amount = auction.highBid + increment
                            OutlinedButton(
                                onClick = {
                                    haptics.sliderTick()
                                    onAction(PowerGridAction.RaiseBid(currentBidder.id, amount))
                                },
                                enabled = amount <= maxBid,
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                border = BorderStroke(1.dp, PowerGridTokens.accentGold.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(11.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_bid_plus_$increment"),
                            ) {
                                Text(
                                    text = "+$increment",
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onAction(PowerGridAction.PassBid(currentBidder.id))
                            },
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                            border = BorderStroke(1.dp, PowerGridTokens.dangerText.copy(alpha = 0.65f)),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_pass_bid_btn"),
                        ) {
                            Text(
                                text = strings.passLabel,
                                color = PowerGridTokens.dangerText,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    if (nextBid > maxBid) {
                        Text(
                            text = strings.t("Not enough cash to raise — pass.", "نقدینگی کافی برای افزایش نیست — رد کنید."),
                            color = PowerGridTokens.dangerText,
                            fontSize = 9.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGridFuelDialog(
    state: PowerGridMatchState,
    player: PowerGridPlayer,
    strings: PowerGridStrings,
    onConfirm: (Map<PowerGridResource, Int>, Int) -> Unit,
    onSkip: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val rules = remember(state.map) { PowerGridMapCatalog.specFor(state.map).rules }
    var purchases by remember(state.actionCounter, player.id) { mutableStateOf(emptyMap<PowerGridResource, Int>()) }
    var marketChoice by remember(state.actionCounter, player.id) { mutableStateOf(0) }
    val surcharge = rules.resourcePurchaseSurcharge
    val cost = remember(state.resourceSlots, purchases, surcharge) {
        var slots = state.resourceSlots
        var total = 0
        var ok = true
        purchases.forEach { (resource, qty) ->
            if (qty > 0) {
                val result = PowerGridMarket.buy(slots, resource, qty, surcharge)
                if (result == null) ok = false else {
                    slots = slots + (resource to result.first)
                    total += result.second
                }
            }
        }
        if (ok) total else Int.MAX_VALUE
    }
    val storageOk = remember(player, purchases, state.modules) {
        PowerGridNetwork.storeResources(player, purchases, state.modules) != null
    }
    val canConfirm = purchases.values.any { it > 0 } && storageOk && cost <= player.money

    GuildEdgeToEdgeDialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(14.dp)
                .testTag("powergrid_fuel_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = PowerGridTokens.uiSurface,
            border = BorderStroke(1.4.dp, PowerGridTokens.Brass.copy(alpha = 0.65f)),
            tonalElevation = 8.dp,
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
                            text = strings.fuelMarketTitle,
                            color = PowerGridTokens.uiTextPrimary,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                        )
                        Text(
                            text = "${player.name} · ${strings.money(player.money)}",
                            color = PowerGridTokens.uiTextMuted,
                            fontSize = 11.sp,
                        )
                    }
                    PowerGridResourceToken(resource = PowerGridResource.OIL, size = 28.dp)
                }
                Text(
                    text = strings.fuelMarketHint,
                    color = PowerGridTokens.uiTextMuted,
                    style = MaterialTheme.typography.bodySmall,
                )
                if (rules.twoResourceMarkets) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 1).forEach { choice ->
                            val selected = marketChoice == choice
                            Surface(
                                onClick = {
                                    haptics.cardTap()
                                    marketChoice = choice
                                },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) PowerGridTokens.Copper else PowerGridTokens.uiSurfaceAlt,
                                border = BorderStroke(1.dp, PowerGridTokens.accentGold.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_market_choice_$choice"),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = if (choice == 0) strings.marketOne else strings.marketTwo,
                                        color = if (selected) PowerGridTokens.Obsidian else PowerGridTokens.uiTextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 11.sp,
                                    )
                                }
                            }
                        }
                    }
                }
                PowerGridResource.entries.forEach { resource ->
                    val qty = purchases[resource] ?: 0
                    val slots = state.resourceSlots[resource]
                    val cheapest = PowerGridMarket.cheapestPrice(slots)
                    val available = PowerGridMarket.availableUnits(slots)
                    val stored = player.totalStored(resource)
                    val capacity = PowerGridRules.storageCapacityForResource(player, resource, state.modules)
                    val accent = PowerGridTokens.resourceAccent(resource)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PowerGridTokens.uiSurfaceAlt.copy(alpha = 0.75f),
                        border = BorderStroke(0.9.dp, accent.copy(alpha = 0.38f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            PowerGridResourceToken(resource = resource, size = 28.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.resource(resource, rules.biogas),
                                    color = PowerGridTokens.uiTextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                )
                                Text(
                                    text = strings.t(
                                        "${cheapest?.let { "$it E" } ?: "—"} · $available left · stored $stored/$capacity",
                                        "${cheapest?.let { "${strings.digits(it)} الکترو" } ?: "—"} · ${strings.digits(available)} مانده · انبار ${strings.digits(stored)}/${strings.digits(capacity)}",
                                    ),
                                    color = PowerGridTokens.uiTextMuted,
                                    fontSize = 9.5.sp,
                                    maxLines = 2,
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    if (qty > 0) {
                                        val next = purchases.toMutableMap()
                                        if (qty - 1 <= 0) next.remove(resource) else next[resource] = qty - 1
                                        purchases = next
                                    }
                                },
                                enabled = qty > 0,
                                modifier = Modifier.size(48.dp).testTag("powergrid_fuel_${resource.key}_minus"),
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = strings.t("Remove one", "کم کردن یکی"), tint = PowerGridTokens.uiTextPrimary)
                            }
                            Text(
                                text = strings.digits(qty),
                                color = accent,
                                fontFamily = PowerGridTokens.monoFont(),
                                fontWeight = FontWeight.Black,
                                fontSize = 15.sp,
                                modifier = Modifier.width(24.dp),
                            )
                            IconButton(
                                onClick = {
                                    haptics.sliderTick()
                                    val next = purchases.toMutableMap()
                                    next[resource] = qty + 1
                                    purchases = next
                                },
                                enabled = qty < available && qty < capacity,
                                modifier = Modifier.size(48.dp).testTag("powergrid_fuel_${resource.key}_plus"),
                            ) {
                                Icon(Icons.Default.Add, contentDescription = strings.t("Add one", "افزودن یکی"), tint = PowerGridTokens.uiTextPrimary)
                            }
                        }
                    }
                }
                if (!storageOk) {
                    Text(
                        text = strings.t("Not enough compatible plant storage for this fuel mix.", "انبار سازگار کافی برای این ترکیب سوخت وجود ندارد."),
                        color = PowerGridTokens.dangerText,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = strings.totalCostLabel,
                        color = PowerGridTokens.uiTextMuted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (cost == Int.MAX_VALUE) "—" else strings.money(cost),
                        color = if (cost <= player.money) PowerGridTokens.accentGold else PowerGridTokens.dangerText,
                        fontFamily = PowerGridTokens.monoFont(),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                    )
                }
                BeveledLacquerCtaButton(
                    onClick = {
                        haptics.tradeAccepted()
                        onConfirm(purchases.filterValues { it > 0 }, marketChoice)
                    },
                    enabled = canConfirm,
                    cornerRadius = 14.dp,
                    contentPaddingVertical = 10.dp,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("powergrid_fuel_confirm"),
                ) {
                    Text(
                        text = strings.buyFuelLabel,
                        color = PowerGridTokens.WarmIvory,
                        fontWeight = FontWeight.Black,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onSkip()
                        },
                        border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_fuel_skip"),
                    ) {
                        Text(strings.skipLabel, color = PowerGridTokens.uiTextPrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            haptics.cardTap()
                            onDismiss()
                        },
                        border = BorderStroke(1.dp, PowerGridTokens.uiBorder),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("powergrid_fuel_cancel"),
                    ) {
                        Text(strings.cancelLabel, color = PowerGridTokens.uiTextMuted, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun PowerGridMiniActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accent: androidx.compose.ui.graphics.Color = PowerGridTokens.accentGold,
    testTag: String? = null,
) {
    val haptics = rememberBoardHaptics()
    OutlinedButton(
        onClick = {
            haptics.cardTap()
            onClick()
        },
        enabled = enabled,
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.7f else 0.25f)),
        shape = RoundedCornerShape(11.dp),
        modifier = modifier
            .heightIn(min = 48.dp)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Text(
            text = text,
            color = if (enabled) PowerGridTokens.uiTextPrimary else PowerGridTokens.uiTextFaint,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun PowerGridFabledBanner(
    state: PowerGridMatchState,
    strings: PowerGridStrings,
    modifier: Modifier = Modifier,
) {
    if (com.example.games.powergrid.model.PowerGridModule.FABLED !in state.modules) return
    val card = remember(state.fabledCardId) { PowerGridPlantCatalog.fabledCardById(state.fabledCardId) } ?: return
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("powergrid_fabled_banner"),
        shape = RoundedCornerShape(12.dp),
        color = PowerGridTokens.Brass.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, PowerGridTokens.Brass.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            Icon(Icons.Default.Bolt, contentDescription = null, tint = PowerGridTokens.accentGold, modifier = Modifier.size(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.fabledChapterLabel}: ${strings.fabledCard(card)}",
                    color = PowerGridTokens.accentGold,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                )
                Text(
                    text = strings.fabledCardDescription(card),
                    color = PowerGridTokens.uiTextMuted,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                )
            }
        }
    }
}
