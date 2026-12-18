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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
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
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.LiveBeaconDot
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyAuctionState
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyDrawnCard
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.ui.MonopolyStrings

private val MonopolyDialogScrim = MahoganyInk.copy(alpha = 0.74f)

/**
 * Live Property Auction Modal with active bidder turn, quick bid increments (+$10 / +$50 / +$100),
 * Fold/Pass action, animated live bid ticker, and GuildEdgeToEdgeDialog landscape safety.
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
    val haptics = rememberBoardHaptics()
    val spec = MonopolyBoardData.space(auction.spaceIndex)
    val highestBidder = state.playerById(auction.highestBidderId)
    val currentBidder = state.playerById(auction.currentTurnBidderId)
    val minBid = if (auction.highestBid == 0) 10 else auction.highestBid + 10
    val bidderCash = currentBidder?.cash ?: 0

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = MonopolyDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.dp, BurnishedGoldBright),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 468.dp)
                .fillMaxWidth()
                .testTag("monopoly_auction_overlay"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = BurnishedGoldBright.copy(alpha = 0.55f),
                    inset = 8.dp,
                    armLength = 12.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Gilded Deed Header
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = monopolyGroupColor(spec.group),
                        border = BorderStroke(1.dp, BurnishedGoldBright.copy(alpha = 0.75f)),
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

                    // Highest Bid Status with animated counter & current bidder medallion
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
                                if (auction.highestBid > 0) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        GuildAnimatedCounterText(
                                            numericValue = auction.highestBid,
                                            formattedText = "$${auction.highestBid}",
                                            style = TextStyle(fontSize = 17.sp, fontWeight = FontWeight.Black),
                                            color = BurnishedGoldBright,
                                        )
                                        Text(
                                            text = "· ${highestBidder?.name ?: ""}",
                                            color = WarmIvoryText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = MonopolyStrings.noBidsYet(isPersian),
                                        color = BurnishedGoldBright,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                }
                            }
                            if (currentBidder != null) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Column(horizontalAlignment = Alignment.End) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            LiveBeaconDot(color = ImperialJade, size = 5.dp)
                                            Text(
                                                text = MonopolyStrings.bidderTurn(isPersian, currentBidder.name),
                                                color = WarmIvoryText,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                        Text(
                                            text = "${MonopolyStrings.cashLabel(isPersian)}: $${currentBidder.cash}",
                                            color = WarmSepiaSubtext,
                                            fontSize = 10.5.sp,
                                        )
                                    }
                                    PixelAvatarMedallion(
                                        avatarId = currentBidder.avatarId,
                                        ringColor = MonopolyPalette.seatColor(currentBidder.seatIndex),
                                        size = 30.dp,
                                        isActive = true,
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
                            BeveledLacquerCtaButton(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onPlaceBid(bid1)
                                },
                                enabled = bidderCash >= bid1,
                                accentStart = BurnishedGoldBright,
                                accentEnd = BurnishedGold,
                                bevelBottomColor = MonopolyPalette.BrassDark,
                                cornerRadius = 10.dp,
                                modifier = Modifier.weight(1f).testTag("monopoly_auction_bid_min_btn"),
                            ) {
                                Text("$$bid1", color = OnBurnishedGold, fontWeight = FontWeight.Black)
                            }
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onPlaceBid(bid2)
                                },
                                enabled = bidderCash >= bid2,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_auction_bid_50_btn"),
                            ) {
                                Text("$$bid2", fontWeight = FontWeight.Black)
                            }
                            Button(
                                onClick = {
                                    haptics.milestoneConfirm()
                                    onPlaceBid(bid3)
                                },
                                enabled = bidderCash >= bid3,
                                colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_auction_bid_100_btn"),
                            ) {
                                Text("$$bid3", fontWeight = FontWeight.Black)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.tradeRejected()
                                onPass()
                            },
                            border = BorderStroke(1.2.dp, LacquerRed),
                            shape = RoundedCornerShape(10.dp),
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
    nextPlayerAvatarId: Int = 0,
    nextPlayerSeatIndex: Int = 0,
) {
    val haptics = rememberBoardHaptics()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    listOf(
                        MonopolyPalette.BoardCenterFelt,
                        MahoganyInk,
                    ),
                ),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.dp, BurnishedGoldBright),
            shadowElevation = 20.dp,
            modifier = Modifier.widthIn(max = 390.dp).padding(20.dp),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = BurnishedGoldBright.copy(alpha = 0.7f),
                    inset = 9.dp,
                    armLength = 13.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = nextPlayerAvatarId,
                        ringColor = MonopolyPalette.seatColor(nextPlayerSeatIndex),
                        size = 54.dp,
                        isActive = true,
                    )
                    Text(
                        text = MonopolyStrings.passDeviceTitle(isPersian, nextPlayerName),
                        color = BurnishedGoldBright,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center,
                    )
                    BeveledLacquerCtaButton(
                        onClick = {
                            haptics.cardTap()
                            onReveal()
                        },
                        accentStart = BurnishedGoldBright,
                        accentEnd = BurnishedGold,
                        bevelBottomColor = MonopolyPalette.BrassDark,
                        cornerRadius = 12.dp,
                        modifier = Modifier.fillMaxWidth().testTag("monopoly_handoff_reveal_btn"),
                    ) {
                        Text(
                            text = MonopolyStrings.passDeviceButton(isPersian),
                            color = OnBurnishedGold,
                            fontWeight = FontWeight.Black,
                        )
                    }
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
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = MonopolyDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = BurnishedGold.copy(alpha = 0.45f),
                    inset = 8.dp,
                    armLength = 11.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = MonopolyStrings.logsTitle(isPersian),
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                        )
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                        ) {
                            Icon(Icons.Default.Close, contentDescription = MonopolyStrings.close(isPersian), tint = WarmIvoryText)
                        }
                    }
                    BrassOrnamentDivider(color = BurnishedGold.copy(alpha = 0.45f))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        items(state.logs.reversed(), key = { it.seq }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = DarkLacquerSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "[R${entry.round}] ${entry.text(isPersian)}",
                                    color = WarmIvoryText,
                                    fontSize = 11.5.sp,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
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
fun MonopolyRulesDialog(
    isPersian: Boolean,
    onDismiss: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        scrimColor = MonopolyDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(1.8.dp, BurnishedGold),
            shadowElevation = 18.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 480.dp)
                .fillMaxWidth(),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = BurnishedGold.copy(alpha = 0.45f),
                    inset = 8.dp,
                    armLength = 11.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = MonopolyStrings.rulesTitle(isPersian),
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Black,
                            fontSize = 16.sp,
                        )
                        IconButton(
                            onClick = {
                                haptics.cardTap()
                                onDismiss()
                            },
                        ) {
                            Icon(Icons.Default.Close, contentDescription = MonopolyStrings.close(isPersian), tint = WarmIvoryText)
                        }
                    }
                    BrassOrnamentDivider(color = BurnishedGold.copy(alpha = 0.45f))
                    Column(
                        modifier = Modifier.heightIn(max = 280.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for ((heading, body) in MonopolyStrings.rulesSections(isPersian)) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = DarkLacquerSurfaceVariant,
                                border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(text = heading, color = BurnishedGoldBright, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                    Text(text = body, color = WarmIvoryText, fontSize = 11.5.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonopolyVictoryOverlay(
    state: MonopolyGameState,
    isPersian: Boolean,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val haptics = rememberBoardHaptics()
    val ranked = MonopolyEngine.rankPlayers(state)
    val winner = ranked.firstOrNull()

    GuildEdgeToEdgeDialog(
        onDismissRequest = {},
        dismissOnBackPress = false,
        dismissOnClickOutside = false,
        scrimColor = MonopolyDialogScrim,
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = DarkLacquerSurface,
            border = BorderStroke(2.2.dp, BurnishedGoldBright),
            shadowElevation = 20.dp,
            modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 450.dp)
                .fillMaxWidth()
                .testTag("monopoly_victory_dialog"),
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                GildedCornerOrnamentCanvas(
                    color = BurnishedGoldBright.copy(alpha = 0.75f),
                    inset = 10.dp,
                    armLength = 14.dp,
                    modifier = Modifier.matchParentSize(),
                )
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.EmojiEvents, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(40.dp))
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
                    BrassOrnamentDivider(color = BurnishedGold.copy(alpha = 0.50f))
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        ranked.forEachIndexed { idx, p ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (idx == 0) DarkLacquerSurfaceVariant else MahoganyInk.copy(alpha = 0.7f),
                                border = BorderStroke(
                                    if (idx == 0) 1.3.dp else 0.8.dp,
                                    if (idx == 0) BurnishedGoldBright else BurnishedGold.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                        Text("#${idx + 1}", color = BurnishedGoldBright, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                        PixelAvatarMedallion(
                                            avatarId = p.avatarId,
                                            ringColor = MonopolyPalette.seatColor(p.seatIndex),
                                            size = 26.dp,
                                            isActive = idx == 0,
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
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        BeveledLacquerCtaButton(
                            onClick = {
                                haptics.milestoneConfirm()
                                onPlayAgain()
                            },
                            accentStart = BurnishedGoldBright,
                            accentEnd = BurnishedGold,
                            bevelBottomColor = MonopolyPalette.BrassDark,
                            cornerRadius = 11.dp,
                            modifier = Modifier.weight(1f).testTag("monopoly_victory_rematch_btn"),
                        ) {
                            Text(
                                text = MonopolyStrings.newMatch(isPersian),
                                color = OnBurnishedGold,
                                fontWeight = FontWeight.Black,
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                haptics.cardTap()
                                onExit()
                            },
                            border = BorderStroke(1.2.dp, BurnishedGold),
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_victory_exit_btn"),
                        ) {
                            Text(MonopolyStrings.backToHall(isPersian), color = WarmIvoryText, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
