package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.EspressoText
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.OnImperialJade
import com.example.core.theme.OnLacquerRed
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyAuctionState
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyDrawnCard
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.ui.MonopolyStrings

/**
 * Live Property Auction Modal with active bidder turn, quick bid increments (+$10 / +$50 / +$100),
 * Fold/Pass action, and live bid ticker.
 */
@Composable
fun MonopolyAuctionOverlay(
    state: MonopolyGameState,
    auction: MonopolyAuctionState,
    canLocalBid: Boolean,
    isPersian: Boolean,
    onPlaceBid: (Int) -> Unit,
    onPass: () -> Unit,
) {
    val spec = MonopolyBoardData.space(auction.spaceIndex)
    val highestBidder = state.playerById(auction.highestBidderId)
    val currentBidder = state.playerById(auction.currentTurnBidderId)
    val minBid = if (auction.highestBid == 0) 10 else auction.highestBid + 10
    val bidderCash = currentBidder?.cash ?: 0

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.dp, BurnishedGoldBright),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .testTag("monopoly_auction_overlay"),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Gilded Deed Header
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = monopolyGroupColor(spec.group),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Icon(Icons.Default.Gavel, contentDescription = null, tint = WarmIvoryText, modifier = Modifier.size(18.dp))
                            Column {
                                Text(
                                    text = MonopolyStrings.liveAuctionTitle(isPersian),
                                    color = WarmIvoryText.copy(alpha = 0.85f),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = spec.name(isPersian),
                                    color = WarmIvoryText,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                )
                            }
                        }
                        Text(
                            text = "${MonopolyStrings.listPrice(isPersian)}: $${spec.price}",
                            color = WarmIvoryText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                // Highest Bid Status
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.55f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(MonopolyStrings.highestBidLabel(isPersian), color = WarmSepiaSubtext, fontSize = 11.sp)
                            Text(
                                text = if (auction.highestBid > 0) "$${auction.highestBid} · ${highestBidder?.name ?: ""}"
                                else MonopolyStrings.noBidsYet(isPersian),
                                color = BurnishedGoldBright,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        if (currentBidder != null) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = MonopolyStrings.bidderTurn(isPersian, currentBidder.name),
                                    color = WarmIvoryText,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = "${MonopolyStrings.cashLabel(isPersian)}: $${currentBidder.cash}",
                                    color = WarmSepiaSubtext,
                                    fontSize = 10.5.sp,
                                )
                            }
                        }
                    }
                }

                // Recent bid log
                if (auction.bidHistory.isNotEmpty()) {
                    Text(
                        text = auction.bidHistory.takeLast(4).joinToString("  •  "),
                        color = WarmSepiaSubtext,
                        fontSize = 10.5.sp,
                        maxLines = 2,
                    )
                }

                // Quick Bid Controls
                if (canLocalBid && currentBidder != null) {
                    val bid1 = minBid
                    val bid2 = if (auction.highestBid == 0) 50 else auction.highestBid + 50
                    val bid3 = if (auction.highestBid == 0) 100 else auction.highestBid + 100
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onPlaceBid(bid1) },
                            enabled = bidderCash >= bid1,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = OnBurnishedGold),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_auction_bid_min_btn"),
                        ) {
                            Text("$$bid1", fontWeight = FontWeight.Black)
                        }
                        Button(
                            onClick = { onPlaceBid(bid2) },
                            enabled = bidderCash >= bid2,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_auction_bid_50_btn"),
                        ) {
                            Text("$$bid2", fontWeight = FontWeight.Black)
                        }
                        Button(
                            onClick = { onPlaceBid(bid3) },
                            enabled = bidderCash >= bid3,
                            colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_auction_bid_100_btn"),
                        ) {
                            Text("$$bid3", fontWeight = FontWeight.Black)
                        }
                    }
                    OutlinedButton(
                        onClick = onPass,
                        border = BorderStroke(1.2.dp, LacquerRed),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("monopoly_auction_pass_btn"),
                    ) {
                        Text(MonopolyStrings.passAuction(isPersian), color = WarmIvoryText, fontWeight = FontWeight.Bold)
                    }
                } else {
                    Text(
                        text = MonopolyStrings.botThinking(isPersian),
                        color = BurnishedGoldBright,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/**
 * Vintage Atlantic City Title Deed Inspector Dialog when tapping any board space.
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
    val spec = MonopolyBoardData.space(spaceIndex)
    val prop = state.properties[spaceIndex]
    val owner = state.playerById(prop?.ownerId)
    val isOwnerActive = canManage && activePlayerId != null && owner?.id == activePlayerId

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = IvoryCardSurface,
            border = BorderStroke(2.dp, BurnishedGold),
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .testTag("monopoly_deed_dialog"),
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = monopolyGroupColor(spec.group),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp, horizontal = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = MonopolyStrings.titleDeed(isPersian).uppercase(),
                            color = WarmIvoryText.copy(alpha = 0.85f),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = spec.name(isPersian),
                            color = WarmIvoryText,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                if (spec.isBuyable) {
                    DeedRow(MonopolyStrings.listPrice(isPersian), "$${spec.price}")
                    DeedRow(
                        label = if (isPersian) "مالک" else "Owner",
                        value = owner?.name ?: MonopolyStrings.ownerBank(isPersian),
                    )
                    HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))

                    when (spec.type) {
                        MonopolySpaceType.PROPERTY -> {
                            DeedRow(MonopolyStrings.baseRent(isPersian), "$${spec.rents.getOrElse(0) { 0 }}")
                            DeedRow(MonopolyStrings.monopolyRent(isPersian), "$${spec.rents.getOrElse(0) { 0 } * 2}")
                            for (h in 1..4) {
                                DeedRow(MonopolyStrings.housesRent(isPersian, h), "$${spec.rents.getOrElse(h) { 0 }}")
                            }
                            DeedRow(MonopolyStrings.hotelRent(isPersian), "$${spec.rents.getOrElse(5) { 0 }}")
                            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.3f))
                            DeedRow(MonopolyStrings.houseCost(isPersian), "$${spec.houseCost}")
                        }
                        MonopolySpaceType.RAILROAD -> {
                            DeedRow("1 Railroad", "$25")
                            DeedRow("2 Railroads", "$50")
                            DeedRow("3 Railroads", "$100")
                            DeedRow("4 Railroads", "$200")
                        }
                        MonopolySpaceType.UTILITY -> {
                            DeedRow("1 Utility", "4× Dice")
                            DeedRow("2 Utilities", "10× Dice")
                        }
                        else -> Unit
                    }

                    DeedRow(MonopolyStrings.mortgageVal(isPersian), "$${spec.mortgageValue}")
                    DeedRow(MonopolyStrings.unmortgageVal(isPersian), "$${spec.unmortgageCost}")

                    if (isOwnerActive && activePlayerId != null) {
                        val canBuild = MonopolyEngine.canBuildHouse(state, activePlayerId, spaceIndex)
                        val canSell = MonopolyEngine.canSellHouse(state, activePlayerId, spaceIndex)
                        val canMort = MonopolyEngine.canMortgage(state, activePlayerId, spaceIndex)
                        val canUnmort = MonopolyEngine.canUnmortgage(state, activePlayerId, spaceIndex)

                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                            if (canBuild) {
                                Button(
                                    onClick = { onBuildHouse(spaceIndex) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(MonopolyStrings.buildHouse(isPersian, prop?.buildingLevel == 4), fontSize = 11.sp)
                                }
                            }
                            if (canSell) {
                                OutlinedButton(
                                    onClick = { onSellHouse(spaceIndex) },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(MonopolyStrings.sellHouse(isPersian, prop?.buildingLevel == 5), color = EspressoText, fontSize = 11.sp)
                                }
                            }
                            if (canMort) {
                                OutlinedButton(
                                    onClick = { onMortgage(spaceIndex) },
                                    border = BorderStroke(1.dp, LacquerRed),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(MonopolyStrings.mortgage(isPersian), color = LacquerRed, fontSize = 11.sp)
                                }
                            }
                            if (canUnmort) {
                                Button(
                                    onClick = { onUnmortgage(spaceIndex) },
                                    colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                ) {
                                    Text(MonopolyStrings.unmortgage(isPersian), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                } else {
                    Text(
                        text = when (spec.type) {
                            MonopolySpaceType.GO -> if (isPersian) "با عبور از این خانه ۲۰۰ دلار دریافت می‌کنید." else "Collect $200 salary every time you pass GO."
                            MonopolySpaceType.FREE_PARKING -> if (state.config.freeParkingJackpotEnabled) {
                                MonopolyStrings.freeParkingPot(isPersian, state.freeParkingPot)
                            } else {
                                if (isPersian) "توقفگاه آزاد بدون جریمه." else "A restful parlor corner — no fees."
                            }
                            MonopolySpaceType.INCOME_TAX, MonopolySpaceType.LUXURY_TAX ->
                                if (isPersian) "مالیات $${spec.taxAmount} به خزانه پرداخت می‌شود." else "Pay $${spec.taxAmount} tax to the Treasury."
                            else -> spec.name(isPersian)
                        },
                        color = EspressoText,
                        fontSize = 12.5.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End).heightIn(min = 48.dp),
                ) {
                    Text(MonopolyStrings.close(isPersian), color = LacquerRed, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DeedRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(text = label, color = EspressoText.copy(alpha = 0.78f), fontSize = 11.5.sp)
        Text(text = value, color = EspressoText, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
    }
}

/**
 * Compact Chance / Community Chest drawn-card banner displayed non-blockingly over the board corner.
 */
@Composable
fun MonopolyDrawnCardBanner(
    card: MonopolyDrawnCard,
    isPersian: Boolean,
    modifier: Modifier = Modifier,
) {
    val isChance = card.deckEnum() == MonopolyCardDeck.CHANCE
    val accent = if (isChance) MonopolyPalette.ChanceAmber else MonopolyPalette.CommunityChestTeal
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DarkLacquerSurface,
        border = BorderStroke(1.6.dp, accent),
        shadowElevation = 8.dp,
        modifier = modifier.testTag("monopoly_drawn_card_banner"),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = if (isChance) {
                    if (isPersian) "? شانس · ${card.title(true)}" else "? CHANCE · ${card.title(false)}"
                } else {
                    if (isPersian) "✦ صندوق همگانی · ${card.title(true)}" else "✦ COMMUNITY CHEST · ${card.title(false)}"
                },
                color = BurnishedGoldBright,
                fontWeight = FontWeight.Black,
                fontSize = 11.5.sp,
            )
            Text(
                text = card.body(isPersian),
                color = WarmIvoryText,
                fontSize = 11.sp,
            )
        }
    }
}

@Composable
fun MonopolyPassDeviceCurtain(
    nextPlayerName: String,
    isPersian: Boolean,
    onReveal: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MahoganyInk.copy(alpha = 0.94f)),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.dp, BurnishedGold),
            modifier = Modifier.widthIn(max = 380.dp).padding(20.dp),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = MonopolyStrings.passDeviceTitle(isPersian, nextPlayerName),
                    color = BurnishedGoldBright,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center,
                )
                Button(
                    onClick = onReveal,
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = OnBurnishedGold),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("monopoly_handoff_reveal_btn"),
                ) {
                    Text(MonopolyStrings.passDeviceButton(isPersian), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
fun MonopolyLogsDialog(
    state: MonopolyGameState,
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkLacquerSurface,
        title = { Text(MonopolyStrings.logsTitle(isPersian), color = BurnishedGoldBright, fontWeight = FontWeight.Black) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(state.logs.reversed(), key = { it.seq }) { entry ->
                    Text(
                        text = "[R${entry.round}] ${entry.text(isPersian)}",
                        color = WarmIvoryText,
                        fontSize = 11.5.sp,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(MonopolyStrings.close(isPersian), color = BurnishedGoldBright)
            }
        },
    )
}

@Composable
fun MonopolyRulesDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DarkLacquerSurface,
        title = { Text(MonopolyStrings.rulesTitle(isPersian), color = BurnishedGoldBright, fontWeight = FontWeight.Black) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for ((heading, body) in MonopolyStrings.rulesSections(isPersian)) {
                    Text(text = heading, color = BurnishedGoldBright, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Text(text = body, color = WarmIvoryText, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(MonopolyStrings.close(isPersian), color = BurnishedGoldBright)
            }
        },
    )
}

@Composable
fun MonopolyVictoryOverlay(
    state: MonopolyGameState,
    isPersian: Boolean,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val ranked = MonopolyEngine.rankPlayers(state)
    val winner = ranked.firstOrNull()

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.dp, BurnishedGoldBright),
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth().testTag("monopoly_victory_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(36.dp))
                Text(
                    text = MonopolyStrings.victoryTitle(isPersian),
                    color = BurnishedGoldBright,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                )
                if (winner != null) {
                    Text(
                        text = "${winner.tokenEnum().symbol} ${winner.name} — $${MonopolyEngine.calculateNetWorth(state, winner.id)}",
                        color = WarmIvoryText,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
                HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp), modifier = Modifier.fillMaxWidth()) {
                    ranked.forEachIndexed { idx, p ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("#${idx + 1}", color = BurnishedGoldBright, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                PixelAvatarMedallion(
                                    avatarId = p.avatarId,
                                    ringColor = MonopolyPalette.seatColor(p.seatIndex),
                                    size = 24.dp,
                                )
                                Text(p.name, color = WarmIvoryText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                            Text(
                                text = if (p.bankrupt) MonopolyStrings.bankruptBadge(isPersian)
                                else "$${MonopolyEngine.calculateNetWorth(state, p.id)}",
                                color = if (p.bankrupt) LacquerRed else BurnishedGoldBright,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = onPlayAgain,
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = OnBurnishedGold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_victory_rematch_btn"),
                    ) {
                        Text(MonopolyStrings.newMatch(isPersian), fontWeight = FontWeight.Black)
                    }
                    OutlinedButton(
                        onClick = onExit,
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_victory_exit_btn"),
                    ) {
                        Text(MonopolyStrings.backToHall(isPersian), color = WarmIvoryText, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
