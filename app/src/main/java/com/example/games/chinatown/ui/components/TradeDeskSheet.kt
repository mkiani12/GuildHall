package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.profile.BotChipTag
import com.example.core.profile.PixelAvatarMedallion
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.BurnishedGoldContainer
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.ParchmentSurface
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.viewmodel.TradeDraft
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TradeDeskPanel(
    gameState: GameState,
    viewingPlayer: PlayerState,
    tradeDraft: TradeDraft,
    onUpdateDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendOffer: () -> Unit,
    onRespondOffer: (offerId: String, accept: Boolean) -> Unit,
    onCounterOffer: (TradeOffer) -> Unit,
    onToggleDoneTrading: (Boolean) -> Unit,
    onOpenTradeDeskModal: () -> Unit,
    isFullScreen: Boolean = false,
    showDoneTradingHeader: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val cardSurface = if (isDark) ChinatownPalette.Mahogany_FF291D19 else IvoryCardSurface
    val subtleSurface = if (isDark) ChinatownPalette.Mahogany_FF261A17 else ParchmentSurface
    val subtleBorder = if (isDark) BurnishedGold.copy(alpha = 0.28f) else HairlineSepia
    val isTradePhase = gameState.phaseEnum() == GamePhase.TRADE
    val pendingOffers = gameState.tradeOffers.filter { it.status == TradeStatus.PENDING.name }
    val incomingOffers = pendingOffers.filter { it.toPlayerId == viewingPlayer.id }
    val outgoingOffers = pendingOffers.filter { it.fromPlayerId == viewingPlayer.id }
    val otherPlayers = gameState.players.filter { it.id != viewingPlayer.id }
    val selectedPartner = otherPlayers.firstOrNull { it.id == tradeDraft.partnerId } ?: otherPlayers.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (!isTradePhase) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = subtleSurface,
                border = BorderStroke(1.dp, subtleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Default.Handshake, contentDescription = null, tint = LacquerRed)
                    Text(
                        text = strings.tradeClosedNotice,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            return
        }

        // Done Trading status strip (only shown in Full-Screen since PhaseActionBar already pins Done Trading in Split View)
        if (showDoneTradingHeader) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (viewingPlayer.doneTrading) ImperialJade.copy(alpha = 0.14f) else subtleSurface,
                border = BorderStroke(1.dp, if (viewingPlayer.doneTrading) ImperialJade else subtleBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val doneCount = gameState.players.count { it.doneTrading }
                        Text(
                            text = "${strings.tradingRoundHeader} · ${strings.digits(doneCount)}/${strings.digits(gameState.players.size)} ${strings.readyCountSuffix}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (viewingPlayer.doneTrading) strings.waitingOthersTrade else strings.negotiateOrReady,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            haptics.milestoneConfirm()
                            onToggleDoneTrading(!viewingPlayer.doneTrading)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (viewingPlayer.doneTrading) MaterialTheme.colorScheme.outline else ImperialJade
                        ),
                        modifier = Modifier.testTag("done_trading_button"),
                    ) {
                        Text(if (viewingPlayer.doneTrading) strings.reopenTradeButton else strings.doneTradingButton)
                    }
                }
            }
        }

        // Dedicated Parchment Drag-and-Drop Trade Desk Modal Launch Banner
        Surface(
            onClick = {
                haptics.cardTap()
                onOpenTradeDeskModal()
            },
            shape = RoundedCornerShape(14.dp),
            color = if (isDark) ChinatownPalette.Amber_FF372419 else ChinatownPalette.Sepia_FFF4E6C6,
            border = BorderStroke(1.8.dp, BurnishedGold),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("open_parchment_trade_desk_button"),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(LacquerRed),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Default.Handshake,
                            contentDescription = null,
                            tint = ChinatownPalette.Gold_FFFFD87A,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = strings.openTradeDeskModal,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isDark) BurnishedGoldBright else LacquerRed,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.dragDropHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isDark) ChinatownPalette.Sepia_FFE5D4BE else ChinatownPalette.Sepia_FF5D4837,
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = strings.openTradeDeskModal,
                    tint = if (isDark) BurnishedGoldBright else LacquerRed,
                )
            }
        }

        // Incoming offers
        if (incomingOffers.isNotEmpty()) {
            Text(
                text = "${strings.incomingOffersHeader} (${strings.digits(incomingOffers.size)})",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (isDark) BurnishedGoldBright else LacquerRed,
            )
            incomingOffers.forEach { offer ->
                TradeOfferCard(
                    gameState = gameState,
                    offer = offer,
                    isIncoming = true,
                    onAccept = {
                        haptics.tradeAccepted()
                        onRespondOffer(offer.offerId, true)
                    },
                    onDecline = {
                        haptics.tradeRejected()
                        onRespondOffer(offer.offerId, false)
                    },
                    onCounter = {
                        haptics.cardTap()
                        onCounterOffer(offer)
                    },
                )
            }
        }

        // Outgoing offers
        if (outgoingOffers.isNotEmpty()) {
            Text(
                text = "${strings.outgoingOffersHeader} (${strings.digits(outgoingOffers.size)})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            outgoingOffers.forEach { offer ->
                TradeOfferCard(
                    gameState = gameState,
                    offer = offer,
                    isIncoming = false,
                    onAccept = {},
                    onDecline = {
                        haptics.tradeRejected()
                        onRespondOffer(offer.offerId, false)
                    },
                    onCounter = {},
                )
            }
        }

        // Propose / Counter Trade Composer
        Card(
            colors = CardDefaults.cardColors(containerColor = cardSurface),
            border = BorderStroke(1.dp, subtleBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = LacquerRed)
                    Text(
                        text = if (tradeDraft.counteringOfferId != null) strings.draftCounterOffer else strings.proposeNewDeal,
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                // Full-screen card deck indicator banner
                if (isFullScreen) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) ChinatownPalette.Amber_FF39281A else BurnishedGoldContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, BurnishedGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fullscreen_trade_cards_banner"),
                    ) {
                        Text(
                            text = strings.fullScreenTradeBanner,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDark) BurnishedGoldBright else LacquerRed,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }

                // Partner Selector with Pixel Avatars
                Text(strings.tradingPartnerLabel, style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    otherPlayers.forEach { partner ->
                        val selected = selectedPartner?.id == partner.id
                        FilterChip(
                            selected = selected,
                            onClick = {
                                haptics.cardTap()
                                onUpdateDraft {
                                    TradeDraft(partnerId = partner.id)
                                }
                            },
                            leadingIcon = {
                                PixelAvatarMedallion(
                                    avatarId = partner.avatarId,
                                    ringColor = clanColor(partner.colorIndex),
                                    size = 24.dp,
                                    isBot = partner.isBot,
                                )
                            },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(partner.name)
                                    if (partner.isBot) BotChipTag()
                                }
                            },
                            modifier = Modifier.testTag("trade_partner_${partner.id}"),
                        )
                    }
                }

                if (selectedPartner != null) {
                    if (tradeDraft.partnerId != selectedPartner.id) {
                        onUpdateDraft { it.copy(partnerId = selectedPartner.id) }
                    }
                    val myLots = ChinatownEngine.ownedLotsForPlayer(gameState, viewingPlayer.id)
                    val partnerLots = ChinatownEngine.ownedLotsForPlayer(gameState, selectedPartner.id)

                    HorizontalDivider(color = HairlineSepia)

                    // YOU GIVE SECTION
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = viewingPlayer.avatarId,
                            ringColor = clanColor(viewingPlayer.colorIndex),
                            size = 24.dp,
                            isBot = viewingPlayer.isBot,
                        )
                        Text(
                            text = "${strings.youGiveHeader} (${viewingPlayer.name})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) ChinatownPalette.Crimson_FFFF8A80 else LacquerRed,
                        )
                    }
                    CashSliderRow(
                        label = strings.cashLabel,
                        amount = tradeDraft.offeredCash,
                        maxAmount = viewingPlayer.cash,
                        onChange = { amt -> onUpdateDraft { it.copy(offeredCash = amt) } },
                    )

                    Text(strings.yourPlotsLabel, style = MaterialTheme.typography.labelSmall)
                    if (myLots.isEmpty()) {
                        Text(
                            text = strings.noPlotsOwnedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (isFullScreen) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("fullscreen_give_plot_cards"),
                        ) {
                            myLots.forEach { lot ->
                                val biz = BusinessType.fromNameSafe(lot.businessType)
                                val checked = lot.lotId in tradeDraft.offeredLots
                                BuildingDeedCard(
                                    lotId = lot.lotId,
                                    selected = checked,
                                    builtBusiness = biz,
                                    selectedColor = LacquerRed,
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val next = if (checked) d.offeredLots - lot.lotId else d.offeredLots + lot.lotId
                                            d.copy(offeredLots = next)
                                        }
                                    },
                                    modifier = Modifier.testTag("trade_give_deed_${lot.lotId}"),
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            myLots.forEach { lot ->
                                val biz = BusinessType.fromNameSafe(lot.businessType)
                                val checked = lot.lotId in tradeDraft.offeredLots
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val next = if (checked) d.offeredLots - lot.lotId else d.offeredLots + lot.lotId
                                            d.copy(offeredLots = next)
                                        }
                                    },
                                    label = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (biz != null) {
                                                BusinessEmblemIcon(biz, Color(biz.colorHex), size = 14.dp)
                                            }
                                            Text(
                                                text = if (biz != null) "${strings.digits(lot.lotId)} · ${strings.businessShort(biz)}"
                                                else strings.plotNumber(lot.lotId),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Text(strings.yourShopTilesLabel, style = MaterialTheme.typography.labelSmall)
                    if (viewingPlayer.shopHand.isEmpty()) {
                        Text(
                            text = strings.noShopsInHandLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (isFullScreen) {
                        FullShopCardSelector(
                            availableHand = viewingPlayer.shopHand,
                            selectedShops = tradeDraft.offeredShops,
                            testTagPrefix = "trade_give_shop",
                            onToggle = { updatedList -> onUpdateDraft { it.copy(offeredShops = updatedList) } },
                        )
                    } else {
                        ShopSelectionChips(
                            availableHand = viewingPlayer.shopHand,
                            selectedShops = tradeDraft.offeredShops,
                            onToggle = { updatedList -> onUpdateDraft { it.copy(offeredShops = updatedList) } },
                        )
                    }

                    HorizontalDivider(color = HairlineSepia)

                    // YOU RECEIVE SECTION
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = selectedPartner.avatarId,
                            ringColor = clanColor(selectedPartner.colorIndex),
                            size = 24.dp,
                            isBot = selectedPartner.isBot,
                        )
                        Text(
                            text = "${strings.youReceiveHeader} (${selectedPartner.name})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade,
                        )
                    }
                    CashSliderRow(
                        label = strings.cashLabel,
                        amount = tradeDraft.requestedCash,
                        maxAmount = selectedPartner.cash,
                        onChange = { amt -> onUpdateDraft { it.copy(requestedCash = amt) } },
                    )

                    Text("${selectedPartner.name}${strings.partnerPlotsSuffix}", style = MaterialTheme.typography.labelSmall)
                    if (partnerLots.isEmpty()) {
                        Text(
                            text = strings.noPlotsOwnedLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (isFullScreen) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.testTag("fullscreen_receive_plot_cards"),
                        ) {
                            partnerLots.forEach { lot ->
                                val biz = BusinessType.fromNameSafe(lot.businessType)
                                val checked = lot.lotId in tradeDraft.requestedLots
                                BuildingDeedCard(
                                    lotId = lot.lotId,
                                    selected = checked,
                                    builtBusiness = biz,
                                    selectedColor = ImperialJade,
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val next = if (checked) d.requestedLots - lot.lotId else d.requestedLots + lot.lotId
                                            d.copy(requestedLots = next)
                                        }
                                    },
                                    modifier = Modifier.testTag("trade_receive_deed_${lot.lotId}"),
                                )
                            }
                        }
                    } else {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            partnerLots.forEach { lot ->
                                val biz = BusinessType.fromNameSafe(lot.businessType)
                                val checked = lot.lotId in tradeDraft.requestedLots
                                FilterChip(
                                    selected = checked,
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val next = if (checked) d.requestedLots - lot.lotId else d.requestedLots + lot.lotId
                                            d.copy(requestedLots = next)
                                        }
                                    },
                                    label = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            if (biz != null) {
                                                BusinessEmblemIcon(biz, Color(biz.colorHex), size = 14.dp)
                                            }
                                            Text(
                                                text = if (biz != null) "${strings.digits(lot.lotId)} · ${strings.businessShort(biz)}"
                                                else strings.plotNumber(lot.lotId),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                    }

                    Text("${selectedPartner.name}${strings.partnerShopsSuffix}", style = MaterialTheme.typography.labelSmall)
                    if (selectedPartner.shopHand.isEmpty()) {
                        Text(
                            text = strings.noShopsInHandLabel,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (isFullScreen) {
                        FullShopCardSelector(
                            availableHand = selectedPartner.shopHand,
                            selectedShops = tradeDraft.requestedShops,
                            testTagPrefix = "trade_receive_shop",
                            onToggle = { updatedList -> onUpdateDraft { it.copy(requestedShops = updatedList) } },
                        )
                    } else {
                        ShopSelectionChips(
                            availableHand = selectedPartner.shopHand,
                            selectedShops = tradeDraft.requestedShops,
                            onToggle = { updatedList -> onUpdateDraft { it.copy(requestedShops = updatedList) } },
                        )
                    }

                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            haptics.tradeProposed()
                            onSendOffer()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_trade_offer_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                    ) {
                        Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (tradeDraft.counteringOfferId != null) "${strings.sendCounterTo} ${selectedPartner.name}"
                            else "${strings.sendOfferTo} ${selectedPartner.name}"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CashSliderRow(
    label: String,
    amount: Int,
    maxAmount: Int,
    onChange: (Int) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current
    val safeMax = maxAmount.coerceAtLeast(0)
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
            Text(
                text = strings.formatUsd(amount),
                style = MaterialTheme.typography.labelMedium,
                color = if (isDark) BurnishedGoldBright else BurnishedGold,
                fontWeight = FontWeight.Bold,
            )
        }
        if (safeMax >= 10_000) {
            val step = 10_000
            val stepsCount = ((safeMax / step) - 1).coerceAtLeast(0)
            Slider(
                value = amount.coerceIn(0, safeMax).toFloat(),
                onValueChange = { raw ->
                    val snapped = ((raw / step).roundToInt() * step).coerceIn(0, safeMax)
                    if (snapped != amount) {
                        haptics.sliderTick()
                    }
                    onChange(snapped)
                },
                valueRange = 0f..safeMax.toFloat(),
                steps = stepsCount,
                colors = SliderDefaults.colors(
                    thumbColor = BurnishedGold,
                    activeTrackColor = BurnishedGold,
                ),
            )
        } else {
            Text(
                text = "${strings.availableLabel}: ${strings.formatUsd(safeMax)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopSelectionChips(
    availableHand: List<String>,
    selectedShops: List<String>,
    onToggle: (List<String>) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val counts = availableHand.groupingBy { it }.eachCount()
    val selectedCounts = selectedShops.groupingBy { it }.eachCount()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        counts.forEach { (typeName, ownedQty) ->
            val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
            val chosenQty = selectedCounts[typeName] ?: 0
            val bizColor = Color(biz.colorHex)
            FilterChip(
                selected = chosenQty > 0,
                onClick = {
                    haptics.cardTap()
                    val nextList = selectedShops.toMutableList()
                    if (chosenQty < ownedQty) {
                        nextList.add(typeName)
                    } else {
                        nextList.removeAll { it == typeName }
                    }
                    onToggle(nextList)
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = bizColor.copy(alpha = 0.2f),
                ),
                leadingIcon = {
                    BusinessEmblemIcon(businessType = biz, tint = bizColor, size = 15.dp)
                },
                label = {
                    Text(
                        text = "${strings.businessName(biz)} (${strings.digits(chosenQty)}/${strings.digits(ownedQty)})",
                        style = MaterialTheme.typography.labelSmall,
                    )
                },
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FullShopCardSelector(
    availableHand: List<String>,
    selectedShops: List<String>,
    testTagPrefix: String,
    onToggle: (List<String>) -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val counts = availableHand.groupingBy { it }.eachCount()
    val selectedCounts = selectedShops.groupingBy { it }.eachCount()
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        counts.forEach { (typeName, ownedQty) ->
            val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
            val chosenQty = selectedCounts[typeName] ?: 0
            val badgeText = if (chosenQty > 0) {
                "${strings.digits(chosenQty)}/${strings.digits(ownedQty)}"
            } else if (ownedQty > 1) {
                "×${strings.digits(ownedQty)}"
            } else {
                null
            }
            ShopTileToken(
                businessType = biz,
                count = ownedQty,
                selected = chosenQty > 0,
                badgeLabel = badgeText,
                onClick = {
                    haptics.cardTap()
                    val nextList = selectedShops.toMutableList()
                    if (chosenQty < ownedQty) {
                        nextList.add(typeName)
                    } else {
                        nextList.removeAll { it == typeName }
                    }
                    onToggle(nextList)
                },
                modifier = Modifier.testTag("${testTagPrefix}_$typeName"),
            )
        }
    }
}

@Composable
private fun TradeOfferCard(
    gameState: GameState,
    offer: TradeOffer,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onCounter: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val from = gameState.playerById(offer.fromPlayerId)
    val to = gameState.playerById(offer.toPlayerId)
    val counterparty = if (isIncoming) from else to

    val cardBg = when {
        isIncoming && isDark -> ChinatownPalette.Sepia_FF30231B
        isIncoming -> BurnishedGoldContainer.copy(alpha = 0.55f)
        isDark -> ChinatownPalette.Mahogany_FF281C18
        else -> IvoryCardSurface
    }
    val innerBoxBg = if (isDark) ChinatownPalette.Mahogany_FF1F1613 else IvoryCardSurface
    val cardBorder = if (isIncoming) BurnishedGold else if (isDark) BurnishedGold.copy(alpha = 0.30f) else HairlineSepia
    val headerTint = if (isDark) BurnishedGoldBright else LacquerRed
    val givesTint = if (isDark) ChinatownPalette.Crimson_FFFF8A80 else LacquerRed
    val requestsTint = if (isDark) ChinatownPalette.Emerald_FF7BE0B8 else ImperialJade
    val bodyInk = MaterialTheme.colorScheme.onSurface
    val outlineButtonContent = if (isDark) IvoryCardSurface else LacquerRed
    val outlineButtonBorder = if (isDark) BurnishedGold.copy(alpha = 0.65f) else LacquerRed.copy(alpha = 0.55f)

    Card(
        colors = CardDefaults.cardColors(
            containerColor = cardBg,
            contentColor = bodyInk,
        ),
        border = BorderStroke(1.5.dp, cardBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (counterparty != null) {
                    PixelAvatarMedallion(
                        avatarId = counterparty.avatarId,
                        ringColor = clanColor(counterparty.colorIndex),
                        size = 28.dp,
                        isBot = counterparty.isBot,
                    )
                }
                Text(
                    text = if (isIncoming) "${from?.name ?: ""} ${strings.offersYouSuffix}"
                    else "${strings.offerSentToPrefix} ${to?.name ?: ""}:",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = headerTint,
                    modifier = Modifier.weight(1f),
                )
                if (counterparty?.isBot == true) {
                    BotChipTag()
                }
            }

            // Side-by-side balance sheet box with guaranteed high contrast in both Light & Dark themes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBoxBg,
                    contentColor = bodyInk,
                    border = BorderStroke(1.dp, givesTint.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.givesLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = givesTint,
                        )
                        Text(
                            text = formatAssets(strings, offer.offeredCash, offer.offeredLots, offer.offeredShops),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = bodyInk,
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = innerBoxBg,
                    contentColor = bodyInk,
                    border = BorderStroke(1.dp, requestsTint.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f),
                ) {
                    Column(modifier = Modifier.padding(9.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = strings.requestsLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = requestsTint,
                        )
                        Text(
                            text = formatAssets(strings, offer.requestedCash, offer.requestedLots, offer.requestedShops),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = bodyInk,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (isIncoming) {
                    Button(
                        onClick = onAccept,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ImperialJade,
                            contentColor = IvoryCardSurface,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("accept_trade_${offer.offerId}"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.acceptButton, color = IvoryCardSurface)
                    }
                    OutlinedButton(
                        onClick = onCounter,
                        border = BorderStroke(1.2.dp, outlineButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = outlineButtonContent),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("counter_trade_${offer.offerId}"),
                    ) {
                        Text(strings.counterButton, color = outlineButtonContent, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onDecline,
                        border = BorderStroke(1.2.dp, outlineButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = outlineButtonContent),
                        modifier = Modifier.testTag("decline_trade_${offer.offerId}"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.cancelLabel,
                            tint = outlineButtonContent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                } else {
                    OutlinedButton(
                        onClick = onDecline,
                        border = BorderStroke(1.2.dp, outlineButtonBorder),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = outlineButtonContent),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(strings.withdrawOfferButton, color = outlineButtonContent)
                    }
                }
            }
        }
    }
}

private fun formatAssets(strings: AppStrings, cash: Int, lots: List<Int>, shops: List<String>): String {
    val parts = mutableListOf<String>()
    if (cash > 0) parts.add(strings.formatUsd(cash))
    if (lots.isNotEmpty()) {
        val lotLabels = lots.sorted().joinToString("، ") { strings.plotNumber(it) }
        parts.add(lotLabels)
    }
    if (shops.isNotEmpty()) {
        val grouped = shops.groupingBy { it }.eachCount().entries.mapNotNull { (k, count) ->
            val biz = BusinessType.fromNameSafe(k) ?: return@mapNotNull null
            val name = strings.businessName(biz)
            if (count > 1) "${strings.digits(count)}× $name" else name
        }
        if (grouped.isNotEmpty()) parts.add(grouped.joinToString("، "))
    }
    return if (parts.isEmpty()) strings.nothingLabel else parts.joinToString(" + ")
}
