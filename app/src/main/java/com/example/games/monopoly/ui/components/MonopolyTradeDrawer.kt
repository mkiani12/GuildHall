package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.DarkOutlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.OnImperialJade
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyTradeOffer
import com.example.games.monopoly.ui.MonopolyStrings
import com.example.games.monopoly.viewmodel.MonopolyTradeDraft
import kotlin.math.roundToInt

/**
 * Slide-over Tap-on-Board Trade Drawer docked on the right side while keeping the 40-space
 * board uncovered so players can tap owned properties directly on the board to build deals.
 */
@Composable
fun MonopolyTradeDrawer(
    state: MonopolyGameState,
    actorId: String,
    draft: MonopolyTradeDraft,
    isPersian: Boolean,
    onSelectPartner: (String) -> Unit,
    onOfferCashChange: (Int) -> Unit,
    onRequestCashChange: (Int) -> Unit,
    onOfferJailChange: (Int) -> Unit,
    onRequestJailChange: (Int) -> Unit,
    onSubmitOffer: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val actor = state.playerById(actorId) ?: return
    val partners = state.activeNonBankruptPlayers.filter { it.id != actorId }
    val partner = state.playerById(draft.partnerPlayerId) ?: partners.firstOrNull() ?: return

    Surface(
        color = DarkLacquerSurface,
        border = BorderStroke(1.5.dp, BurnishedGold),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxHeight()
            .testTag("monopoly_trade_drawer"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MahoganyInk)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = MonopolyStrings.tradeDeskTitle(isPersian),
                    color = BurnishedGoldBright,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.5.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = onClose, modifier = Modifier.testTag("monopoly_trade_close_btn")) {
                    Icon(Icons.Default.Close, contentDescription = MonopolyStrings.close(isPersian), tint = WarmIvoryText)
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.4f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = MonopolyStrings.tradeHint(isPersian),
                    color = BurnishedGoldBright,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                )

                // Partner Selector Row
                Text(
                    text = MonopolyStrings.partnerLabel(isPersian),
                    color = WarmSepiaSubtext,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    for (candidate in partners) {
                        val selected = candidate.id == partner.id
                        val col = MonopolyPalette.seatColor(candidate.seatIndex)
                        Surface(
                            onClick = { onSelectPartner(candidate.id) },
                            shape = RoundedCornerShape(9.dp),
                            color = if (selected) col.copy(alpha = 0.38f) else DarkLacquerSurfaceVariant,
                            border = BorderStroke(1.2.dp, if (selected) BurnishedGoldBright else DarkOutlineSepia),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                                Text(
                                    text = candidate.name,
                                    color = WarmIvoryText,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                )
                            }
                        }
                    }
                }

                // YOU OFFER section
                TradeSideSection(
                    title = "${MonopolyStrings.youGive(isPersian)} (${actor.name})",
                    accentColor = BurnishedGoldBright,
                    selectedSpaces = draft.offerSpaces.toList(),
                    cash = draft.offerCash,
                    maxCash = actor.cash,
                    jailCards = draft.offerJailCards,
                    maxJailCards = actor.getOutOfJailCards,
                    isPersian = isPersian,
                    onCashChange = onOfferCashChange,
                    onJailChange = onOfferJailChange,
                )

                // YOU REQUEST section
                TradeSideSection(
                    title = "${MonopolyStrings.youReceive(isPersian)} (${partner.name})",
                    accentColor = MonopolyPalette.BoardTradeSelectBlue,
                    selectedSpaces = draft.requestSpaces.toList(),
                    cash = draft.requestCash,
                    maxCash = partner.cash,
                    jailCards = draft.requestJailCards,
                    maxJailCards = partner.getOutOfJailCards,
                    isPersian = isPersian,
                    onCashChange = onRequestCashChange,
                    onJailChange = onRequestJailChange,
                )
            }

            // Send Offer CTA
            val canSend = draft.offerSpaces.isNotEmpty() || draft.requestSpaces.isNotEmpty() ||
                draft.offerCash > 0 || draft.requestCash > 0 ||
                draft.offerJailCards > 0 || draft.requestJailCards > 0
            Surface(color = MahoganyInk, modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onSubmitOffer,
                    enabled = canSend,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BurnishedGold,
                        contentColor = OnBurnishedGold,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp)
                        .heightIn(min = 48.dp)
                        .testTag("monopoly_trade_send_btn"),
                ) {
                    Text(MonopolyStrings.sendOffer(isPersian), fontWeight = FontWeight.Black)
                }
            }
        }
    }
}

@Composable
private fun TradeSideSection(
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    selectedSpaces: List<Int>,
    cash: Int,
    maxCash: Int,
    jailCards: Int,
    maxJailCards: Int,
    isPersian: Boolean,
    onCashChange: (Int) -> Unit,
    onJailChange: (Int) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DarkLacquerSurfaceVariant,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(9.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(text = title, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)

            if (selectedSpaces.isEmpty()) {
                Text(
                    text = if (isPersian) "ملکی انتخاب نشده (روی نقشه ضربه بزنید)" else "No deeds selected (tap board)",
                    color = WarmSepiaSubtext,
                    fontSize = 10.5.sp,
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    for (idx in selectedSpaces) {
                        val spec = MonopolyBoardData.space(idx)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = monopolyGroupColor(spec.group).copy(alpha = 0.35f),
                            border = BorderStroke(1.dp, monopolyGroupColor(spec.group)),
                        ) {
                            Text(
                                text = spec.shortName(isPersian),
                                color = WarmIvoryText,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            )
                        }
                    }
                }
            }

            // Cash slider (steps of $10)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(MonopolyStrings.cashLabel(isPersian), color = WarmSepiaSubtext, fontSize = 10.5.sp)
                Text("$$cash / $$maxCash", color = BurnishedGoldBright, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
            if (maxCash > 0) {
                Slider(
                    value = cash.coerceIn(0, maxCash).toFloat(),
                    onValueChange = { raw ->
                        val stepped = ((raw / 10f).roundToInt() * 10).coerceIn(0, maxCash)
                        onCashChange(stepped)
                    },
                    valueRange = 0f..maxCash.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = BurnishedGoldBright,
                        activeTrackColor = accentColor,
                    ),
                )
            }

            if (maxJailCards > 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "${MonopolyStrings.jailCardShort(isPersian)}: $jailCards / $maxJailCards",
                        color = WarmIvoryText,
                        fontSize = 11.sp,
                    )
                    OutlinedButton(
                        onClick = { onJailChange(if (jailCards < maxJailCards) jailCards + 1 else 0) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(if (jailCards > 0) "-1" else "+1", color = BurnishedGoldBright)
                    }
                }
            }
        }
    }
}

/**
 * Incoming Trade Offer review modal for human recipients (or sender withdrawal).
 */
@Composable
fun MonopolyIncomingTradeCard(
    state: MonopolyGameState,
    trade: MonopolyTradeOffer,
    canAcceptOrDecline: Boolean,
    isSenderOnly: Boolean,
    isPersian: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val from = state.playerById(trade.fromPlayerId)
    val to = state.playerById(trade.toPlayerId)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = DarkLacquerSurface,
        border = BorderStroke(1.8.dp, BurnishedGoldBright),
        shadowElevation = 12.dp,
        modifier = modifier.testTag("monopoly_incoming_trade_card"),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = MonopolyStrings.incomingTradeTitle(isPersian),
                color = BurnishedGoldBright,
                fontWeight = FontWeight.Black,
                fontSize = 14.sp,
            )
            Text(
                text = "${from?.name ?: "?"} → ${to?.name ?: "?"}",
                color = WarmIvoryText,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
            )
            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f))

            val offerSummary = buildAssetSummary(trade.offerSpaces, trade.offerCash, trade.offerJailCards, isPersian)
            val requestSummary = buildAssetSummary(trade.requestSpaces, trade.requestCash, trade.requestJailCards, isPersian)

            Text(
                text = "${from?.name}: $offerSummary",
                color = WarmIvoryText,
                fontSize = 11.5.sp,
            )
            Text(
                text = "${to?.name}: $requestSummary",
                color = WarmIvoryText,
                fontSize = 11.5.sp,
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (canAcceptOrDecline) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(containerColor = ImperialJade, contentColor = OnImperialJade),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_trade_accept_btn"),
                    ) {
                        Text(MonopolyStrings.acceptDeal(isPersian), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onDecline,
                        border = BorderStroke(1.dp, LacquerRed),
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("monopoly_trade_decline_btn"),
                    ) {
                        Text(MonopolyStrings.declineDeal(isPersian), color = WarmIvoryText, fontWeight = FontWeight.Bold)
                    }
                } else if (isSenderOnly) {
                    OutlinedButton(
                        onClick = onDecline,
                        border = BorderStroke(1.dp, LacquerRed),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(MonopolyStrings.cancelOffer(isPersian), color = WarmIvoryText)
                    }
                }
            }
        }
    }
}

private fun buildAssetSummary(spaces: List<Int>, cash: Int, jailCards: Int, isPersian: Boolean): String {
    val parts = mutableListOf<String>()
    if (cash > 0) parts.add("$$cash")
    for (idx in spaces) parts.add(MonopolyBoardData.space(idx).name(isPersian))
    if (jailCards > 0) parts.add("${jailCards}× ${MonopolyStrings.jailCardShort(isPersian)}")
    return if (parts.isEmpty()) "—" else parts.joinToString(", ")
}
