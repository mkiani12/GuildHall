package com.example.games.monopoly.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.ui.BrassOrnamentDivider
import com.example.core.ui.GildedCornerOrnamentCanvas
import com.example.core.ui.LiveBeaconDot
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.model.MonopolyTransactionKind
import com.example.games.monopoly.model.MonopolyTransactionRecord
import com.example.games.monopoly.ui.MonopolyStrings

enum class MonopolyTickerFilter {
    ALL,
    TRADES,
    MORTGAGES,
    AUCTIONS,
}

/**
 * Vintage Atlantic City brass ticker tape + expandable live transaction history panel
 * tracking all past property trades, mortgage/unmortgage actions, and auction bids/wins.
 */
@Composable
fun MonopolyTransactionTicker(
    state: MonopolyGameState,
    expanded: Boolean,
    isPersian: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onInspectSpace: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var activeFilter by remember { mutableStateOf(MonopolyTickerFilter.ALL) }
    val allTransactions = state.transactions
    val latestTx = allTransactions.lastOrNull()

    val tradeCount = remember(allTransactions) {
        allTransactions.count { it.kindEnum() == MonopolyTransactionKind.TRADE }
    }
    val mortgageCount = remember(allTransactions) {
        allTransactions.count {
            it.kindEnum() == MonopolyTransactionKind.MORTGAGE ||
                it.kindEnum() == MonopolyTransactionKind.UNMORTGAGE
        }
    }
    val auctionCount = remember(allTransactions) {
        allTransactions.count {
            it.kindEnum() == MonopolyTransactionKind.AUCTION_BID ||
                it.kindEnum() == MonopolyTransactionKind.AUCTION_WIN
        }
    }

    val filteredReversed = remember(allTransactions, activeFilter) {
        allTransactions.asReversed().filter { tx ->
            when (activeFilter) {
                MonopolyTickerFilter.ALL -> true
                MonopolyTickerFilter.TRADES -> tx.kindEnum() == MonopolyTransactionKind.TRADE
                MonopolyTickerFilter.MORTGAGES -> tx.kindEnum() == MonopolyTransactionKind.MORTGAGE ||
                    tx.kindEnum() == MonopolyTransactionKind.UNMORTGAGE
                MonopolyTickerFilter.AUCTIONS -> tx.kindEnum() == MonopolyTransactionKind.AUCTION_BID ||
                    tx.kindEnum() == MonopolyTransactionKind.AUCTION_WIN
            }
        }
    }

    Column(
        modifier = modifier.widthIn(min = 216.dp, max = 352.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        // Expandable Gilded Ledger Panel (opens upward from the bottom-start ticker pill)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = DarkLacquerSurface.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.85f)),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("monopoly_tx_ticker_panel"),
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    GildedCornerOrnamentCanvas(
                        color = BurnishedGold.copy(alpha = 0.55f),
                        inset = 6.dp,
                        armLength = 10.dp,
                        modifier = Modifier.matchParentSize(),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        // Header bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                LiveBeaconDot(
                                    color = if (allTransactions.isNotEmpty()) ImperialJade else BurnishedGold,
                                    size = 8.dp,
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = BurnishedGoldBright,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = MonopolyStrings.txTickerTitle(isPersian),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = BurnishedGoldBright,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.cardTap()
                                    onExpandedChange(false)
                                },
                                modifier = Modifier.testTag("monopoly_tx_ticker_close_btn"),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = MonopolyStrings.close(isPersian),
                                    tint = WarmIvoryText,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        // Filter Chips Row (All / Trades / Mortgages / Auctions)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TickerFilterChip(
                                label = "${MonopolyStrings.txFilterAll(isPersian)} (${allTransactions.size})",
                                selected = activeFilter == MonopolyTickerFilter.ALL,
                                accentColor = BurnishedGoldBright,
                                testTag = "monopoly_tx_filter_all",
                                onClick = {
                                    haptics.cardTap()
                                    activeFilter = MonopolyTickerFilter.ALL
                                },
                            )
                            TickerFilterChip(
                                label = "${MonopolyStrings.txFilterTrades(isPersian)} ($tradeCount)",
                                selected = activeFilter == MonopolyTickerFilter.TRADES,
                                accentColor = MonopolyPalette.BoardTradeSelectBlue,
                                testTag = "monopoly_tx_filter_trade",
                                onClick = {
                                    haptics.cardTap()
                                    activeFilter = MonopolyTickerFilter.TRADES
                                },
                            )
                            TickerFilterChip(
                                label = "${MonopolyStrings.txFilterMortgages(isPersian)} ($mortgageCount)",
                                selected = activeFilter == MonopolyTickerFilter.MORTGAGES,
                                accentColor = MonopolyPalette.FreeParkingGold,
                                testTag = "monopoly_tx_filter_mortgage",
                                onClick = {
                                    haptics.cardTap()
                                    activeFilter = MonopolyTickerFilter.MORTGAGES
                                },
                            )
                            TickerFilterChip(
                                label = "${MonopolyStrings.txFilterAuctions(isPersian)} ($auctionCount)",
                                selected = activeFilter == MonopolyTickerFilter.AUCTIONS,
                                accentColor = MonopolyPalette.ChanceAmber,
                                testTag = "monopoly_tx_filter_auction",
                                onClick = {
                                    haptics.cardTap()
                                    activeFilter = MonopolyTickerFilter.AUCTIONS
                                },
                            )
                        }

                        BrassOrnamentDivider(color = BurnishedGold.copy(alpha = 0.4f))

                        // Scrollable Transaction Tape
                        if (filteredReversed.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (allTransactions.isEmpty()) {
                                        MonopolyStrings.txEmptyTape(isPersian)
                                    } else {
                                        MonopolyStrings.txEmptyFiltered(isPersian)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmSepiaSubtext,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 196.dp)
                                    .testTag("monopoly_tx_ticker_list"),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 2.dp),
                            ) {
                                items(filteredReversed, key = { it.seq }) { tx ->
                                    TransactionLedgerRow(
                                        state = state,
                                        record = tx,
                                        isPersian = isPersian,
                                        onInspectSpace = { spaceIdx ->
                                            haptics.cardTap()
                                            onInspectSpace(spaceIdx)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Live Brass Ticker Bar (always visible toggle handle)
        Surface(
            onClick = {
                haptics.cardTap()
                onExpandedChange(!expanded)
            },
            shape = RoundedCornerShape(14.dp),
            color = DarkLacquerSurface.copy(alpha = 0.94f),
            border = BorderStroke(
                width = 1.3.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        BurnishedGold.copy(alpha = 0.85f),
                        MonopolyPalette.BrassHighlight.copy(alpha = 0.9f),
                        BurnishedGold.copy(alpha = 0.7f),
                    ),
                ),
            ),
            shadowElevation = 10.dp,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("monopoly_tx_ticker_bar"),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LiveBeaconDot(
                    color = if (latestTx != null) ImperialJade else BurnishedGold,
                    size = 7.dp,
                )

                if (latestTx != null) {
                    val badgeStyle = txVisualStyle(latestTx.kindEnum(), isPersian)
                    AnimatedContent(
                        targetState = latestTx,
                        transitionSpec = {
                            (slideInVertically { it / 2 } + fadeIn()) togetherWith
                                (slideOutVertically { -it / 2 } + fadeOut())
                        },
                        label = "monopoly_tx_ticker_marquee",
                        modifier = Modifier.weight(1f, fill = false),
                    ) { tx ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = badgeStyle.accent.copy(alpha = 0.22f),
                                border = BorderStroke(0.8.dp, badgeStyle.accent.copy(alpha = 0.75f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Icon(
                                        imageVector = badgeStyle.icon,
                                        contentDescription = null,
                                        tint = badgeStyle.accent,
                                        modifier = Modifier.size(11.dp),
                                    )
                                    Text(
                                        text = badgeStyle.badge,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = badgeStyle.accent,
                                        maxLines = 1,
                                    )
                                }
                            }
                            Text(
                                text = tx.summary(isPersian),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = WarmIvoryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                } else {
                    Text(
                        text = MonopolyStrings.txEmptyTape(isPersian),
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmSepiaSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }

                // Live event count badge
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = BurnishedGold.copy(alpha = 0.20f),
                    border = BorderStroke(0.8.dp, BurnishedGold.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = "${allTransactions.size}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BurnishedGoldBright,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                    )
                }

                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                    contentDescription = MonopolyStrings.txTickerTitle(isPersian),
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TickerFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = if (selected) accentColor.copy(alpha = 0.24f) else DarkLacquerSurfaceVariant,
            border = BorderStroke(
                width = if (selected) 1.2.dp else 0.8.dp,
                color = if (selected) accentColor else BurnishedGold.copy(alpha = 0.28f),
            ),
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium,
                color = if (selected) WarmIvoryText else WarmSepiaSubtext,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun TransactionLedgerRow(
    state: MonopolyGameState,
    record: MonopolyTransactionRecord,
    isPersian: Boolean,
    onInspectSpace: (Int) -> Unit,
) {
    val kind = record.kindEnum()
    val style = txVisualStyle(kind, isPersian)
    val actor = state.playerById(record.actorId)
    val actorSeatColor = actor?.let { MonopolyPalette.seatColor(it.seatIndex) } ?: BurnishedGold
    val primarySpaceIdx = record.spaceIndices.firstOrNull()
    val stripeColor = primarySpaceIdx?.let { spaceAccentColor(it) } ?: style.accent

    val amountLabel = when (kind) {
        MonopolyTransactionKind.MORTGAGE -> "+$${record.amount}"
        MonopolyTransactionKind.UNMORTGAGE -> "-$${record.amount}"
        MonopolyTransactionKind.AUCTION_BID -> "$${record.amount}"
        MonopolyTransactionKind.AUCTION_WIN -> "$${record.amount}"
        MonopolyTransactionKind.TRADE -> if (record.amount > 0) "$${record.amount}" else ""
        MonopolyTransactionKind.FEE_SETTLEMENT -> if (record.amount > 0) "$${record.amount}" else ""
    }
    val amountTint = when (kind) {
        MonopolyTransactionKind.MORTGAGE -> ImperialJade
        MonopolyTransactionKind.UNMORTGAGE -> LacquerRed
        MonopolyTransactionKind.AUCTION_WIN -> BurnishedGoldBright
        MonopolyTransactionKind.AUCTION_BID -> MonopolyPalette.ChanceAmber
        MonopolyTransactionKind.TRADE -> MonopolyPalette.BoardTradeSelectBlue
        MonopolyTransactionKind.FEE_SETTLEMENT -> MonopolyPalette.FreeParkingGold
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DarkLacquerSurfaceVariant.copy(alpha = 0.92f),
        border = BorderStroke(0.9.dp, style.accent.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .let { mod ->
                if (primarySpaceIdx != null) {
                    mod.clickable { onInspectSpace(primarySpaceIdx) }
                } else {
                    mod
                }
            }
            .testTag("monopoly_tx_item_${record.seq}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Left color stripe matching property group or transaction category
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(stripeColor),
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(actorSeatColor),
                    )
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = style.accent.copy(alpha = 0.22f),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = style.icon,
                                contentDescription = null,
                                tint = style.accent,
                                modifier = Modifier.size(10.dp),
                            )
                            Text(
                                text = style.badge,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = style.accent,
                            )
                        }
                    }
                    Text(
                        text = MonopolyStrings.roundLabel(isPersian, record.round),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = WarmSepiaSubtext,
                    )
                }

                Text(
                    text = record.summary(isPersian),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = WarmIvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                val detailText = record.detail(isPersian)
                if (detailText.isNotBlank()) {
                    Text(
                        text = detailText,
                        fontSize = 10.sp,
                        color = WarmSepiaSubtext,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (amountLabel.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MahoganyInk.copy(alpha = 0.85f),
                    border = BorderStroke(0.8.dp, amountTint.copy(alpha = 0.65f)),
                ) {
                    Text(
                        text = amountLabel,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = amountTint,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private data class TxVisualStyle(
    val badge: String,
    val icon: ImageVector,
    val accent: Color,
)

private fun txVisualStyle(kind: MonopolyTransactionKind, isPersian: Boolean): TxVisualStyle = when (kind) {
    MonopolyTransactionKind.TRADE -> TxVisualStyle(
        badge = MonopolyStrings.txBadgeTrade(isPersian),
        icon = Icons.Default.SwapHoriz,
        accent = MonopolyPalette.BoardTradeSelectBlue,
    )
    MonopolyTransactionKind.MORTGAGE -> TxVisualStyle(
        badge = MonopolyStrings.txBadgeMortgage(isPersian),
        icon = Icons.Default.AccountBalance,
        accent = MonopolyPalette.FreeParkingGold,
    )
    MonopolyTransactionKind.UNMORTGAGE -> TxVisualStyle(
        badge = MonopolyStrings.txBadgeUnmortgage(isPersian),
        icon = Icons.Default.AccountBalance,
        accent = ImperialJade,
    )
    MonopolyTransactionKind.AUCTION_BID -> TxVisualStyle(
        badge = MonopolyStrings.txBadgeBid(isPersian),
        icon = Icons.Default.Gavel,
        accent = MonopolyPalette.ChanceAmber,
    )
    MonopolyTransactionKind.AUCTION_WIN -> TxVisualStyle(
        badge = MonopolyStrings.txBadgeAuctionWin(isPersian),
        icon = Icons.Default.EmojiEvents,
        accent = BurnishedGoldBright,
    )
    MonopolyTransactionKind.FEE_SETTLEMENT -> TxVisualStyle(
        badge = if (isPersian) "تسویه" else "FEE",
        icon = Icons.Default.AccountBalance,
        accent = MonopolyPalette.FreeParkingGold,
    )
}

private fun spaceAccentColor(spaceIndex: Int): Color {
    val spec = MonopolyBoardData.space(spaceIndex)
    return when (spec.type) {
        MonopolySpaceType.RAILROAD -> MonopolyPalette.RailroadSlate
        MonopolySpaceType.UTILITY -> MonopolyPalette.UtilityBrass
        else -> when (spec.group) {
            MonopolyColorGroup.BROWN -> MonopolyPalette.GroupBrown
            MonopolyColorGroup.LIGHT_BLUE -> MonopolyPalette.GroupLightBlue
            MonopolyColorGroup.PINK -> MonopolyPalette.GroupPink
            MonopolyColorGroup.ORANGE -> MonopolyPalette.GroupOrange
            MonopolyColorGroup.RED -> MonopolyPalette.GroupRed
            MonopolyColorGroup.YELLOW -> MonopolyPalette.GroupYellow
            MonopolyColorGroup.GREEN -> MonopolyPalette.GroupGreen
            MonopolyColorGroup.DARK_BLUE -> MonopolyPalette.GroupDarkBlue
            else -> BurnishedGold
        }
    }
}
