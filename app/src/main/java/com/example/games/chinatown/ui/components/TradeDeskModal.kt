package com.example.games.chinatown.ui.components

import com.example.core.theme.ChinatownPalette
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.RemoveCircleOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.ui.GuildEdgeToEdgeDialog
import com.example.core.ui.guildNavBarSafePadding
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.core.audio.rememberBoardHaptics
import com.example.core.i18n.AppStrings
import com.example.core.i18n.LocalAppStrings
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.HairlineSepia
import com.example.core.theme.ImperialJade
import com.example.core.theme.IvoryCardSurface
import com.example.core.theme.LacquerRed
import com.example.core.theme.LocalIsDarkTheme
import com.example.core.theme.MahoganyInk
import com.example.core.theme.clanColor
import com.example.games.chinatown.engine.ChinatownEngine
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.viewmodel.TradeDraft

private enum class TradeSide { GIVE, RECEIVE }

private sealed class DragTradePayload(val side: TradeSide) {
    data class CashBill(val amount: Int, val ownerSide: TradeSide) : DragTradePayload(ownerSide)
    data class ShopTile(val typeName: String, val ownerSide: TradeSide) : DragTradePayload(ownerSide)
    data class PlotDeed(val lotId: Int, val businessType: String?, val ownerSide: TradeSide) : DragTradePayload(ownerSide)
}

private val BANKNOTE_DENOMINATIONS = listOf(10_000, 20_000, 50_000, 100_000)

/**
 * Dedicated Vintage Parchment-Style Trade Desk Modal with live Drag-and-Drop
 * for Chinatown banknotes, illustrated shop tiles, and building deeds.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParchmentTradeDeskModal(
    gameState: GameState,
    viewingPlayer: PlayerState,
    tradeDraft: TradeDraft,
    onUpdateDraft: ((TradeDraft) -> TradeDraft) -> Unit,
    onSendOffer: () -> Unit,
    onRespondOffer: (offerId: String, accept: Boolean) -> Unit,
    onCounterOffer: (TradeOffer) -> Unit,
    onToggleDoneTrading: (Boolean) -> Unit,
    onSwitchPassAndPlayPlayer: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val haptics = rememberBoardHaptics()
    val isDark = LocalIsDarkTheme.current

    val pendingOffers = gameState.tradeOffers.filter { it.status == TradeStatus.PENDING.name }
    val incomingOffers = pendingOffers.filter { it.toPlayerId == viewingPlayer.id }
    val outgoingOffers = pendingOffers.filter { it.fromPlayerId == viewingPlayer.id }
    val otherPlayers = gameState.players.filter { it.id != viewingPlayer.id }
    val selectedPartner = otherPlayers.firstOrNull { it.id == tradeDraft.partnerId } ?: otherPlayers.firstOrNull()

    androidx.compose.runtime.LaunchedEffect(selectedPartner?.id, tradeDraft.partnerId) {
        if (selectedPartner != null && tradeDraft.partnerId != selectedPartner.id) {
            onUpdateDraft { it.copy(partnerId = selectedPartner.id) }
        }
    }

    var activeVaultTab by remember { mutableIntStateOf(0) } // 0 = Your Vault, 1 = Partner's Vault

    // Drag-and-Drop root geometry state
    var rootOriginInWindow by remember { mutableStateOf(Offset.Zero) }
    var giveZoneBounds by remember { mutableStateOf(Rect.Zero) }
    var receiveZoneBounds by remember { mutableStateOf(Rect.Zero) }

    var activeDragPayload by remember { mutableStateOf<DragTradePayload?>(null) }
    var dragFingerInRoot by remember { mutableStateOf(Offset.Zero) }
    var hoveringValidTarget by remember { mutableStateOf(false) }

    fun applyPayloadDrop(payload: DragTradePayload) {
        val partner = selectedPartner ?: return
        when (payload) {
            is DragTradePayload.CashBill -> {
                if (payload.side == TradeSide.GIVE) {
                    onUpdateDraft { d ->
                        val nextCash = (d.offeredCash + payload.amount).coerceAtMost(viewingPlayer.cash)
                        d.copy(offeredCash = nextCash)
                    }
                } else {
                    onUpdateDraft { d ->
                        val nextCash = (d.requestedCash + payload.amount).coerceAtMost(partner.cash)
                        d.copy(requestedCash = nextCash)
                    }
                }
            }
            is DragTradePayload.ShopTile -> {
                if (payload.side == TradeSide.GIVE) {
                    val owned = viewingPlayer.shopHand.count { it == payload.typeName }
                    val already = tradeDraft.offeredShops.count { it == payload.typeName }
                    if (already < owned) {
                        onUpdateDraft { d -> d.copy(offeredShops = d.offeredShops + payload.typeName) }
                    }
                } else {
                    val owned = partner.shopHand.count { it == payload.typeName }
                    val already = tradeDraft.requestedShops.count { it == payload.typeName }
                    if (already < owned) {
                        onUpdateDraft { d -> d.copy(requestedShops = d.requestedShops + payload.typeName) }
                    }
                }
            }
            is DragTradePayload.PlotDeed -> {
                if (payload.side == TradeSide.GIVE) {
                    onUpdateDraft { d -> d.copy(offeredLots = d.offeredLots + payload.lotId) }
                } else {
                    onUpdateDraft { d -> d.copy(requestedLots = d.requestedLots + payload.lotId) }
                }
            }
        }
    }

    fun updateDragHover(pointerRoot: Offset, payload: DragTradePayload) {
        val targetRect = if (payload.side == TradeSide.GIVE) giveZoneBounds else receiveZoneBounds
        val inflated = targetRect.inflate(24f)
        val inside = inflated.contains(pointerRoot)
        if (inside && !hoveringValidTarget) {
            haptics.cardTap()
        }
        hoveringValidTarget = inside
    }

    fun finishDrag() {
        val payload = activeDragPayload
        if (payload != null && hoveringValidTarget) {
            haptics.tilePlace()
            applyPayloadDrop(payload)
        }
        activeDragPayload = null
        hoveringValidTarget = false
    }

    val hasAnyAssetsInDraft = tradeDraft.offeredCash > 0 ||
        tradeDraft.offeredLots.isNotEmpty() ||
        tradeDraft.offeredShops.isNotEmpty() ||
        tradeDraft.requestedCash > 0 ||
        tradeDraft.requestedLots.isNotEmpty() ||
        tradeDraft.requestedShops.isNotEmpty()

    GuildEdgeToEdgeDialog(
        onDismissRequest = onDismiss,
        applySafeDrawingPadding = false,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MahoganyInk.copy(alpha = 0.72f))
                .statusBarsPadding()
                .guildNavBarSafePadding()
                .padding(horizontal = 10.dp, vertical = 12.dp)
                .onGloballyPositioned { coords ->
                    rootOriginInWindow = coords.positionInRoot()
                }
                .testTag("parchment_trade_desk_modal"),
            contentAlignment = Alignment.Center,
        ) {
            // Antique Parchment Folio Sheet (adapts cleanly to Dark / Light theme)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.onSurface,
                border = BorderStroke(2.5.dp, BurnishedGold),
                shadowElevation = 14.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .fillMaxHeight(0.95f),
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Procedural Antique Parchment Paper Grain + Vintage Ledger Ink Rules
                    ParchmentPaperBackdrop(isDark = isDark, modifier = Modifier.fillMaxSize())

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // 1. Vintage Wax-Seal Header Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                // Wax Seal Crest
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .shadow(3.dp, CircleShape)
                                        .clip(CircleShape)
                                        .background(LacquerRed)
                                        .border(1.5.dp, BurnishedGoldBright, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Handshake,
                                        contentDescription = null,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Column {
                                    Text(
                                        text = strings.tradeDeskModalTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (tradeDraft.counteringOfferId != null) strings.draftCounterOffer else strings.dragDropHint,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Surface(
                                    onClick = {
                                        haptics.milestoneConfirm()
                                        onToggleDoneTrading(!viewingPlayer.doneTrading)
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (viewingPlayer.doneTrading) MaterialTheme.colorScheme.onSurfaceVariant else ImperialJade,
                                    modifier = Modifier.testTag("modal_done_trading_button"),
                                ) {
                                    Text(
                                        text = if (viewingPlayer.doneTrading) strings.reopenTradeButton else strings.doneTradingButton,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IvoryCardSurface,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onDismiss()
                                    },
                                    modifier = Modifier.testTag("close_trade_desk_modal_button"),
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = strings.closeLabel, tint = MaterialTheme.colorScheme.onSurface)
                                }
                            }
                        }

                        // Pass-and-Play acting family switcher + Partner Selector Strip
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (gameState.modeEnum() == GameMode.PASS_AND_PLAY) {
                                Text(
                                    text = strings.actingLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                gameState.players.filter { !it.isBot }.forEach { p ->
                                    val isCurrent = p.id == viewingPlayer.id
                                    FilterChip(
                                        selected = isCurrent,
                                        onClick = {
                                            if (!isCurrent) {
                                                haptics.cardTap()
                                                onSwitchPassAndPlayPlayer(p.id)
                                            }
                                        },
                                        label = { Text(p.name.take(8), style = MaterialTheme.typography.labelSmall) },
                                        modifier = Modifier.height(30.dp),
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = "${strings.tradingPartnerLabel}:",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                            )
                            otherPlayers.forEach { partner ->
                                val isSelected = selectedPartner?.id == partner.id
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { TradeDraft(partnerId = partner.id) }
                                    },
                                    label = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(8.dp)
                                                    .clip(CircleShape)
                                                    .background(clanColor(partner.colorIndex))
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(partner.name, style = MaterialTheme.typography.labelSmall)
                                        }
                                    },
                                    modifier = Modifier
                                        .height(32.dp)
                                        .testTag("modal_partner_${partner.id}"),
                                )
                            }
                        }

                        // 2. Compact Incoming / Outgoing Envelopes Strip (if any active offers)
                        if (incomingOffers.isNotEmpty() || outgoingOffers.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                incomingOffers.forEach { offer ->
                                    CompactParchmentOfferChip(
                                        gameState = gameState,
                                        offer = offer,
                                        isIncoming = true,
                                        onAccept = {
                                            haptics.tradeAccepted()
                                            onRespondOffer(offer.offerId, true)
                                        },
                                        onCounter = {
                                            haptics.cardTap()
                                            onCounterOffer(offer)
                                        },
                                        onDecline = {
                                            haptics.tradeRejected()
                                            onRespondOffer(offer.offerId, false)
                                        },
                                    )
                                }
                                outgoingOffers.forEach { offer ->
                                    CompactParchmentOfferChip(
                                        gameState = gameState,
                                        offer = offer,
                                        isIncoming = false,
                                        onAccept = {},
                                        onCounter = {},
                                        onDecline = {
                                            haptics.tradeRejected()
                                            onRespondOffer(offer.offerId, false)
                                        },
                                    )
                                }
                            }
                        }

                        // 3. PINNED DRAG-AND-DROP DEAL TABLE (YOU GIVE | YOU RECEIVE)
                        if (selectedPartner != null) {
                            val giveCount = (if (tradeDraft.offeredCash > 0) 1 else 0) +
                                tradeDraft.offeredLots.size +
                                tradeDraft.offeredShops.size
                            val receiveCount = (if (tradeDraft.requestedCash > 0) 1 else 0) +
                                tradeDraft.requestedLots.size +
                                tradeDraft.requestedShops.size

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 136.dp, max = 186.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                DealDropTray(
                                    title = "${strings.youGiveHeader} (${viewingPlayer.name})",
                                    itemCount = giveCount,
                                    emptyHint = strings.dropHereToGive,
                                    accentColor = LacquerRed,
                                    isDragActiveForThisSide = activeDragPayload?.side == TradeSide.GIVE,
                                    isHovered = activeDragPayload?.side == TradeSide.GIVE && hoveringValidTarget,
                                    cashAmount = tradeDraft.offeredCash,
                                    lotIds = tradeDraft.offeredLots.sorted(),
                                    shopTypes = tradeDraft.offeredShops,
                                    gameState = gameState,
                                    onRemoveCashStep = {
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(offeredCash = (d.offeredCash - 10_000).coerceAtLeast(0)) }
                                    },
                                    onClearCash = {
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(offeredCash = 0) }
                                    },
                                    onRemoveLot = { lotId ->
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(offeredLots = d.offeredLots - lotId) }
                                    },
                                    onRemoveShop = { typeName ->
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val list = d.offeredShops.toMutableList()
                                            val idx = list.indexOf(typeName)
                                            if (idx >= 0) list.removeAt(idx)
                                            d.copy(offeredShops = list)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned { coords ->
                                            giveZoneBounds = coords.boundsInRoot()
                                        }
                                        .testTag("trade_drop_zone_give"),
                                )

                                DealDropTray(
                                    title = "${strings.youReceiveHeader} (${selectedPartner.name})",
                                    itemCount = receiveCount,
                                    emptyHint = strings.dropHereToReceive,
                                    accentColor = ImperialJade,
                                    isDragActiveForThisSide = activeDragPayload?.side == TradeSide.RECEIVE,
                                    isHovered = activeDragPayload?.side == TradeSide.RECEIVE && hoveringValidTarget,
                                    cashAmount = tradeDraft.requestedCash,
                                    lotIds = tradeDraft.requestedLots.sorted(),
                                    shopTypes = tradeDraft.requestedShops,
                                    gameState = gameState,
                                    onRemoveCashStep = {
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(requestedCash = (d.requestedCash - 10_000).coerceAtLeast(0)) }
                                    },
                                    onClearCash = {
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(requestedCash = 0) }
                                    },
                                    onRemoveLot = { lotId ->
                                        haptics.cardTap()
                                        onUpdateDraft { d -> d.copy(requestedLots = d.requestedLots - lotId) }
                                    },
                                    onRemoveShop = { typeName ->
                                        haptics.cardTap()
                                        onUpdateDraft { d ->
                                            val list = d.requestedShops.toMutableList()
                                            val idx = list.indexOf(typeName)
                                            if (idx >= 0) list.removeAt(idx)
                                            d.copy(requestedShops = list)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .onGloballyPositioned { coords ->
                                            receiveZoneBounds = coords.boundsInRoot()
                                        }
                                        .testTag("trade_drop_zone_receive"),
                                )
                            }

                            // 4. Vault Switcher (Your Vault vs Partner's Vault)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                VaultSwitchTab(
                                    label = "${strings.yourAssetsTab} · ${strings.formatShortUsd(viewingPlayer.cash - tradeDraft.offeredCash)}",
                                    countBadge = strings.digits(giveCount),
                                    countTestTag = "vault_tab_yours_count",
                                    selected = activeVaultTab == 0,
                                    accentColor = LacquerRed,
                                    onClick = {
                                        haptics.cardTap()
                                        activeVaultTab = 0
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_tab_yours"),
                                )
                                VaultSwitchTab(
                                    label = "${selectedPartner.name} · ${strings.formatShortUsd(selectedPartner.cash - tradeDraft.requestedCash)}",
                                    countBadge = strings.digits(receiveCount),
                                    countTestTag = "vault_tab_partner_count",
                                    selected = activeVaultTab == 1,
                                    accentColor = ImperialJade,
                                    onClick = {
                                        haptics.cardTap()
                                        activeVaultTab = 1
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("vault_tab_partner"),
                                )
                            }

                            // 5. Draggable Asset Vault Dock (Banknotes + Die-Cut Shop Tiles + Building Deeds)
                            val vaultSide = if (activeVaultTab == 0) TradeSide.GIVE else TradeSide.RECEIVE
                            val vaultOwner = if (vaultSide == TradeSide.GIVE) viewingPlayer else selectedPartner
                            val remainingCash = (vaultOwner.cash - if (vaultSide == TradeSide.GIVE) tradeDraft.offeredCash else tradeDraft.requestedCash)
                                .coerceAtLeast(0)
                            val usedShops = if (vaultSide == TradeSide.GIVE) tradeDraft.offeredShops else tradeDraft.requestedShops
                            val usedLots = if (vaultSide == TradeSide.GIVE) tradeDraft.offeredLots else tradeDraft.requestedLots
                            val ownerLots = ChinatownEngine.ownedLotsForPlayer(gameState, vaultOwner.id)

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    // Vintage 1965 Banknotes Row
                                    Text(
                                        text = "${strings.cashBillsLabel} (${strings.availableLabel}: ${strings.formatUsd(remainingCash)})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        BANKNOTE_DENOMINATIONS.forEach { bill ->
                                            val canAfford = remainingCash >= bill
                                            val payload = DragTradePayload.CashBill(bill, vaultSide)
                                            DraggableWrapper(
                                                enabled = canAfford,
                                                onTap = {
                                                    haptics.cardTap()
                                                    applyPayloadDrop(payload)
                                                },
                                                onDragStart = { startRoot ->
                                                    haptics.cardTap()
                                                    activeDragPayload = payload
                                                    dragFingerInRoot = startRoot
                                                    updateDragHover(startRoot, payload)
                                                },
                                                onDragMove = { currentRoot ->
                                                    dragFingerInRoot = currentRoot
                                                    updateDragHover(currentRoot, payload)
                                                },
                                                onDragEnd = { finishDrag() },
                                            ) {
                                                VintageBanknoteChip(
                                                    amount = bill,
                                                    enabled = canAfford,
                                                )
                                            }
                                        }
                                    }

                                    // Die-Cut Shop Tiles in Vault
                                    val handCounts = vaultOwner.shopHand.groupingBy { it }.eachCount()
                                    val usedCounts = usedShops.groupingBy { it }.eachCount()
                                    val availableEntries = handCounts.mapNotNull { (typeName, qty) ->
                                        val rem = qty - (usedCounts[typeName] ?: 0)
                                        if (rem > 0) typeName to rem else null
                                    }
                                    if (availableEntries.isNotEmpty()) {
                                        Text(
                                            text = if (vaultSide == TradeSide.GIVE) strings.yourShopTilesLabel
                                            else "${selectedPartner.name}${strings.partnerShopsSuffix}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            availableEntries.forEach { (typeName, remQty) ->
                                                val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
                                                val payload = DragTradePayload.ShopTile(typeName, vaultSide)
                                                DraggableWrapper(
                                                    enabled = true,
                                                    onTap = {
                                                        haptics.cardTap()
                                                        applyPayloadDrop(payload)
                                                    },
                                                    onDragStart = { startRoot ->
                                                        haptics.cardTap()
                                                        activeDragPayload = payload
                                                        dragFingerInRoot = startRoot
                                                        updateDragHover(startRoot, payload)
                                                    },
                                                    onDragMove = { currentRoot ->
                                                        dragFingerInRoot = currentRoot
                                                        updateDragHover(currentRoot, payload)
                                                    },
                                                    onDragEnd = { finishDrag() },
                                                ) {
                                                    MiniDraggableShopTile(
                                                        businessType = biz,
                                                        remainingCount = remQty,
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Property Deeds in Vault
                                    val availableLots = ownerLots.filter { it.lotId !in usedLots }
                                    if (availableLots.isNotEmpty()) {
                                        Text(
                                            text = if (vaultSide == TradeSide.GIVE) strings.yourPlotsLabel
                                            else "${selectedPartner.name}${strings.partnerPlotsSuffix}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            availableLots.forEach { lot ->
                                                val payload = DragTradePayload.PlotDeed(lot.lotId, lot.businessType, vaultSide)
                                                DraggableWrapper(
                                                    enabled = true,
                                                    onTap = {
                                                        haptics.cardTap()
                                                        applyPayloadDrop(payload)
                                                    },
                                                    onDragStart = { startRoot ->
                                                        haptics.cardTap()
                                                        activeDragPayload = payload
                                                        dragFingerInRoot = startRoot
                                                        updateDragHover(startRoot, payload)
                                                    },
                                                    onDragMove = { currentRoot ->
                                                        dragFingerInRoot = currentRoot
                                                        updateDragHover(currentRoot, payload)
                                                    },
                                                    onDragEnd = { finishDrag() },
                                                ) {
                                                    MiniDraggableDeedChip(
                                                        lotId = lot.lotId,
                                                        businessType = BusinessType.fromNameSafe(lot.businessType),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // 6. Footer Action Bar: Clear + Seal & Send Deal
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        haptics.cardTap()
                                        onUpdateDraft { TradeDraft(partnerId = selectedPartner.id) }
                                    },
                                    enabled = hasAnyAssetsInDraft,
                                    border = BorderStroke(1.dp, HairlineSepia),
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = strings.clearLabel, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.clearLabel)
                                }

                                Button(
                                    onClick = {
                                        haptics.tradeProposed()
                                        onSendOffer()
                                    },
                                    enabled = hasAnyAssetsInDraft,
                                    colors = ButtonDefaults.buttonColors(containerColor = LacquerRed),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("modal_seal_send_offer_button"),
                                ) {
                                    Icon(Icons.Default.Handshake, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (tradeDraft.counteringOfferId != null) strings.sealAndSendCounter
                                        else "${strings.sealAndSendOffer} → ${selectedPartner.name}",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating Ghost Token rendered right under the player's finger during drag!
            activeDragPayload?.let { payload ->
                val localOffset = dragFingerInRoot - rootOriginInWindow
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .graphicsLayer {
                            translationX = localOffset.x - 52.dp.toPx()
                            translationY = localOffset.y - 34.dp.toPx()
                            scaleX = if (hoveringValidTarget) 1.12f else 1.04f
                            scaleY = if (hoveringValidTarget) 1.12f else 1.04f
                            shadowElevation = 18.dp.toPx()
                        }
                ) {
                    when (payload) {
                        is DragTradePayload.CashBill -> VintageBanknoteChip(amount = payload.amount, enabled = true)
                        is DragTradePayload.ShopTile -> {
                            val biz = BusinessType.fromNameSafe(payload.typeName)
                            if (biz != null) MiniDraggableShopTile(businessType = biz, remainingCount = 1)
                        }
                        is DragTradePayload.PlotDeed -> MiniDraggableDeedChip(
                            lotId = payload.lotId,
                            businessType = BusinessType.fromNameSafe(payload.businessType),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ParchmentPaperBackdrop(
    isDark: Boolean = LocalIsDarkTheme.current,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        // Warm aged parchment base gradient (Light) or deep velvet mahogany ledger (Dark)
        drawRect(
            brush = Brush.verticalGradient(
                colors = if (isDark) {
                    listOf(
                        ChinatownPalette.Mahogany_FF281C18,
                        ChinatownPalette.Mahogany_FF221815,
                        ChinatownPalette.Mahogany_FF1C1311,
                    )
                } else {
                    listOf(
                        ChinatownPalette.Ivory_FFF9F1DC,
                        ChinatownPalette.Sepia_FFF2E4C4,
                        ChinatownPalette.Sepia_FFEAD7B0,
                    )
                }
            )
        )
        // Subtle antique vignette edges
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    if (isDark) ChinatownPalette.Alpha45Mahogany_450E0806 else ChinatownPalette.Alpha28Amber_286D4A26,
                ),
                center = Offset(size.width / 2f, size.height / 2f),
                radius = maxOf(size.width, size.height) * 0.72f,
            )
        )
        // Faint horizontal antique ledger lines
        val spacing = 26.dp.toPx()
        var y = spacing * 2.5f
        while (y < size.height - 20f) {
            drawLine(
                color = if (isDark) ChinatownPalette.Alpha18Gold_18E7B842 else ChinatownPalette.Alpha14Amber_147A5C3B,
                start = Offset(18.dp.toPx(), y),
                end = Offset(size.width - 18.dp.toPx(), y),
                strokeWidth = 1f,
            )
            y += spacing
        }
        // Double antique ink inner border frame
        val inset = 7.dp.toPx()
        drawRoundRect(
            color = BurnishedGold.copy(alpha = 0.55f),
            topLeft = Offset(inset, inset),
            size = androidx.compose.ui.geometry.Size(size.width - inset * 2f, size.height - inset * 2f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(16.dp.toPx(), 16.dp.toPx()),
            style = Stroke(width = 1.2.dp.toPx()),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DealDropTray(
    title: String,
    itemCount: Int,
    emptyHint: String,
    accentColor: Color,
    isDragActiveForThisSide: Boolean,
    isHovered: Boolean,
    cashAmount: Int,
    lotIds: List<Int>,
    shopTypes: List<String>,
    gameState: GameState,
    onRemoveCashStep: () -> Unit,
    onClearCash: () -> Unit,
    onRemoveLot: (Int) -> Unit,
    onRemoveShop: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val trayBg by animateColorAsState(
        targetValue = when {
            isHovered -> accentColor.copy(alpha = 0.22f)
            isDragActiveForThisSide -> accentColor.copy(alpha = 0.11f)
            else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        },
        label = "dropTrayBg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isHovered -> accentColor
            isDragActiveForThisSide -> BurnishedGold
            else -> accentColor.copy(alpha = 0.45f)
        },
        label = "dropTrayBorder",
    )
    val isEmpty = cashAmount <= 0 && lotIds.isEmpty() && shopTypes.isEmpty()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(trayBg)
    ) {
        // Dashed antique-ink drop zone outline
        Canvas(modifier = Modifier.matchParentSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
            drawRoundRect(
                color = borderColor,
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx(), 14.dp.toPx()),
                style = Stroke(
                    width = if (isHovered) 3.dp.toPx() else 1.6.dp.toPx(),
                    pathEffect = if (isHovered) null else dash,
                ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = strings.digits(itemCount),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    )
                }
            }

            if (isEmpty) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = emptyHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    // Cash stack pill (tap to subtract $10k, long/close icon to clear)
                    if (cashAmount > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ChinatownPalette.Jade_FF1F5D42,
                            border = BorderStroke(1.dp, BurnishedGoldBright),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .clickable { onRemoveCashStep() }
                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = strings.formatUsd(cashAmount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChinatownPalette.Gold_FFFFF6DF,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(
                                    onClick = onClearCash,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("trade_modal_clear_cash_btn"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.RemoveCircleOutline,
                                        contentDescription = strings.clearLabel,
                                        tint = BurnishedGoldBright,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }

                    // Dropped Shop Tiles & Building Deeds
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        shopTypes.groupingBy { it }.eachCount().forEach { (typeName, count) ->
                            val biz = BusinessType.fromNameSafe(typeName) ?: return@forEach
                            val bizColor = Color(biz.colorHex)
                            Surface(
                                onClick = { onRemoveShop(typeName) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, bizColor),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    BusinessEmblemIcon(biz, bizColor, size = 13.dp)
                                    Text(
                                        text = if (count > 1) "${strings.businessShort(biz)} ×${strings.digits(count)}"
                                        else strings.businessShort(biz),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        lotIds.forEach { lotId ->
                            val biz = BusinessType.fromNameSafe(gameState.lot(lotId).businessType)
                            Surface(
                                onClick = { onRemoveLot(lotId) },
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                border = BorderStroke(1.dp, BurnishedGold),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    if (biz != null) {
                                        BusinessEmblemIcon(biz, Color(biz.colorHex), size = 12.dp)
                                    }
                                    Text(
                                        text = strings.plotNumber(lotId),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(11.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
private fun DraggableWrapper(
    enabled: Boolean,
    onTap: () -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    content: @Composable () -> Unit,
) {
    var itemOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var dragAccumulated by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = Modifier
            .alpha(if (enabled) 1f else 0.42f)
            .onGloballyPositioned { coords ->
                itemOriginInRoot = coords.positionInRoot()
            }
            .then(
                if (enabled) {
                    Modifier
                        .pointerInput(onTap) {
                            detectTapGestures(onTap = { onTap() })
                        }
                        .pointerInput(onDragStart, onDragMove, onDragEnd) {
                            detectDragGestures(
                                onDragStart = { localDown ->
                                    dragAccumulated = itemOriginInRoot + localDown
                                    onDragStart(dragAccumulated)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragAccumulated += dragAmount
                                    onDragMove(dragAccumulated)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                            )
                        }
                } else {
                    Modifier
                }
            )
    ) {
        content()
    }
}

@Composable
private fun VintageBanknoteChip(
    amount: Int,
    enabled: Boolean,
) {
    val strings = LocalAppStrings.current
    val billColor = when (amount) {
        100_000 -> ChinatownPalette.Crimson_FF7B1C1C
        50_000 -> ChinatownPalette.Cobalt_FF1F4E6A
        20_000 -> ChinatownPalette.Jade_FF285E3B
        else -> ChinatownPalette.Jade_FF3E6342
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = billColor,
        border = BorderStroke(1.5.dp, BurnishedGoldBright),
        shadowElevation = if (enabled) 3.dp else 0.dp,
        modifier = Modifier.testTag("drag_bill_$amount"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Default.DragIndicator,
                contentDescription = null,
                tint = BurnishedGoldBright.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "+${strings.formatShortUsd(amount)}",
                style = MaterialTheme.typography.labelLarge,
                color = ChinatownPalette.Gold_FFFFF6DE,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun MiniDraggableShopTile(
    businessType: BusinessType,
    remainingCount: Int,
) {
    val strings = LocalAppStrings.current
    val bizColor = Color(businessType.colorHex)
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.4.dp, bizColor),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(bizColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                BusinessEmblemIcon(businessType = businessType, tint = bizColor, size = 16.dp)
            }
            Column {
                Text(
                    text = strings.businessName(businessType),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                )
                if (remainingCount > 1) {
                    Text(
                        text = "×${strings.digits(remainingCount)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = bizColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniDraggableDeedChip(
    lotId: Int,
    businessType: BusinessType?,
) {
    val strings = LocalAppStrings.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer,
        border = BorderStroke(1.2.dp, BurnishedGold),
        shadowElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (businessType != null) {
                BusinessEmblemIcon(businessType, Color(businessType.colorHex), size = 14.dp)
            }
            Text(
                text = if (businessType != null) "${strings.digits(lotId)} · ${strings.businessShort(businessType)}"
                else strings.plotNumber(lotId),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun VaultSwitchTab(
    label: String,
    countBadge: String,
    countTestTag: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.2.dp, if (selected) BurnishedGoldBright else MaterialTheme.colorScheme.outline),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (selected) IvoryCardSurface else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Surface(
                shape = CircleShape,
                color = if (selected) IvoryCardSurface.copy(alpha = 0.22f) else accentColor.copy(alpha = 0.16f),
            ) {
                Text(
                    text = countBadge,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (selected) IvoryCardSurface else accentColor,
                    modifier = Modifier
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                        .testTag(countTestTag),
                )
            }
        }
    }
}

@Composable
private fun CompactParchmentOfferChip(
    gameState: GameState,
    offer: TradeOffer,
    isIncoming: Boolean,
    onAccept: () -> Unit,
    onCounter: () -> Unit,
    onDecline: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val from = gameState.playerById(offer.fromPlayerId)
    val to = gameState.playerById(offer.toPlayerId)

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isIncoming) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.4.dp, if (isIncoming) BurnishedGold else MaterialTheme.colorScheme.outline),
        modifier = Modifier.widthIn(min = 210.dp, max = 280.dp),
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (isIncoming) "${from?.name ?: ""} ${strings.offersYouSuffix}"
                else "${strings.offerSentToPrefix} ${to?.name ?: ""}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            offer.offerIntentEnum()?.let { intent ->
                ChinatownOfferIntentBadge(
                    intent = intent,
                    isPersian = strings.isPersian,
                    compact = true,
                )
            }
            Text(
                text = "${strings.givesLabel}: ${compactAssetsLine(strings, offer.offeredCash, offer.offeredLots, offer.offeredShops)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${strings.requestsLabel}: ${compactAssetsLine(strings, offer.requestedCash, offer.requestedLots, offer.requestedShops)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isIncoming) {
                    Surface(
                        onClick = onAccept,
                        shape = RoundedCornerShape(8.dp),
                        color = ImperialJade,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = IvoryCardSurface, modifier = Modifier.size(13.dp))
                            Text(strings.acceptButton, style = MaterialTheme.typography.labelSmall, color = IvoryCardSurface)
                        }
                    }
                    Surface(
                        onClick = onCounter,
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, BurnishedGold),
                    ) {
                        Text(
                            text = strings.counterButton,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                    Surface(
                        onClick = onDecline,
                        shape = RoundedCornerShape(8.dp),
                        color = LacquerRed.copy(alpha = 0.14f),
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = strings.cancelLabel,
                            tint = LacquerRed,
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .size(14.dp),
                        )
                    }
                } else {
                    Surface(
                        onClick = onDecline,
                        shape = RoundedCornerShape(8.dp),
                        color = LacquerRed.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = strings.withdrawOfferButton,
                            style = MaterialTheme.typography.labelSmall,
                            color = LacquerRed,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

private fun compactAssetsLine(strings: AppStrings, cash: Int, lots: List<Int>, shops: List<String>): String {
    val parts = mutableListOf<String>()
    if (cash > 0) parts.add(strings.formatShortUsd(cash))
    if (lots.isNotEmpty()) parts.add(lots.sorted().joinToString("،") { strings.digits(it) })
    if (shops.isNotEmpty()) {
        val grouped = shops.groupingBy { it }.eachCount().entries.mapNotNull { (k, count) ->
            val biz = BusinessType.fromNameSafe(k) ?: return@mapNotNull null
            if (count > 1) "${strings.digits(count)}×${strings.businessShort(biz)}" else strings.businessShort(biz)
        }
        if (grouped.isNotEmpty()) parts.add(grouped.joinToString("، "))
    }
    return if (parts.isEmpty()) strings.nothingLabel else parts.joinToString(" + ")
}
