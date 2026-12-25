package com.example.games.monopoly.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.audio.rememberBoardHaptics
import com.example.core.profile.PixelAvatarMedallion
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
import com.example.core.theme.OnLacquerRed
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.core.ui.BeveledLacquerCtaButton
import com.example.core.ui.GlowingBrassProgressBar
import com.example.core.ui.GuildAnimatedCounterText
import com.example.core.ui.GuildChangePopBox
import com.example.core.ui.LiveBeaconDot
import com.example.games.monopoly.engine.MonopolyEngine
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.ui.MonopolyStrings

/**
 * Right-hand landscape Command Dock for Monopoly Classic with 3 focused tabs:
 * 0: Turn & Action Controls (2.5D beveled dice/buy/end-turn CTAs, last roll dice card, jail, debt, trade)
 * 1: Deeds & Building Portfolio (color-group set progress, build/sell house, mortgage/unmortgage)
 * 2: Standings & Net Worth Leaderboard with glowing relative net-worth meters
 */
@Composable
fun MonopolyCommandDock(
    state: MonopolyGameState,
    viewingPlayerId: String?,
    canControlActiveTurn: Boolean,
    botThinking: Boolean,
    isPersian: Boolean,
    onRollDice: () -> Unit,
    onPayJailBail: () -> Unit,
    onUseJailCard: () -> Unit,
    onBuyProperty: () -> Unit,
    onDeclineProperty: () -> Unit,
    onSettleDebt: () -> Unit,
    onDeclareBankruptcy: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenTradeDrawer: () -> Unit,
    onInspectSpace: (Int) -> Unit,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = rememberBoardHaptics()
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val activePlayer = state.activePlayer
    val focusPlayer = state.playerById(viewingPlayerId) ?: activePlayer ?: state.players.firstOrNull()

    Surface(
        color = DarkLacquerSurface,
        border = BorderStroke(1.2.dp, BurnishedGold.copy(alpha = 0.50f)),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
            .fillMaxHeight()
            .testTag("monopoly_command_dock"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 3-tab selector bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MahoganyInk)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                DockTabChip(
                    label = MonopolyStrings.tabAction(isPersian),
                    icon = Icons.Default.Casino,
                    selected = selectedTab == 0,
                    onClick = {
                        haptics.cardTap()
                        selectedTab = 0
                    },
                    testTag = "monopoly_tab_turn",
                    modifier = Modifier.weight(1f),
                )
                DockTabChip(
                    label = MonopolyStrings.tabPortfolio(isPersian),
                    icon = Icons.Default.Home,
                    selected = selectedTab == 1,
                    onClick = {
                        haptics.cardTap()
                        selectedTab = 1
                    },
                    testTag = "monopoly_tab_deeds",
                    modifier = Modifier.weight(1f),
                )
                DockTabChip(
                    label = MonopolyStrings.tabStandings(isPersian),
                    icon = Icons.Default.Groups,
                    selected = selectedTab == 2,
                    onClick = {
                        haptics.cardTap()
                        selectedTab = 2
                    },
                    testTag = "monopoly_tab_players",
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.35f))

            Box(modifier = Modifier.weight(1f).fillMaxWidth().padding(10.dp)) {
                when (selectedTab) {
                    0 -> TurnControlTab(
                        state = state,
                        canControlActiveTurn = canControlActiveTurn,
                        botThinking = botThinking,
                        isPersian = isPersian,
                        onRollDice = {
                            haptics.diceRoll()
                            onRollDice()
                        },
                        onPayJailBail = {
                            haptics.cardTap()
                            onPayJailBail()
                        },
                        onUseJailCard = {
                            haptics.milestoneConfirm()
                            onUseJailCard()
                        },
                        onBuyProperty = {
                            haptics.tradeAccepted()
                            onBuyProperty()
                        },
                        onDeclineProperty = {
                            haptics.cardTap()
                            onDeclineProperty()
                        },
                        onSettleDebt = {
                            haptics.tradeAccepted()
                            onSettleDebt()
                        },
                        onDeclareBankruptcy = {
                            haptics.tradeRejected()
                            onDeclareBankruptcy()
                        },
                        onEndTurn = {
                            haptics.cardTap()
                            onEndTurn()
                        },
                        onOpenTradeDrawer = {
                            haptics.cardTap()
                            onOpenTradeDrawer()
                        },
                        onInspectSpace = { idx ->
                            haptics.cardTap()
                            onInspectSpace(idx)
                        },
                    )
                    1 -> {
                        val isDebtRecovery = state.phaseEnum() == MonopolyPhase.DEBT_RECOVERY
                        val debtActorId = state.pendingDebt?.debtorId
                        val portfolioPlayerId = if (isDebtRecovery && debtActorId != null) debtActorId else focusPlayer?.id
                        val canManagePortfolio = canControlActiveTurn &&
                            if (isDebtRecovery && debtActorId != null) {
                                portfolioPlayerId == debtActorId
                            } else {
                                focusPlayer?.id == activePlayer?.id
                            }
                        PortfolioTab(
                            state = state,
                            playerId = portfolioPlayerId,
                            canManage = canManagePortfolio,
                            isPersian = isPersian,
                        onInspectSpace = { idx ->
                            haptics.cardTap()
                            onInspectSpace(idx)
                        },
                        onBuildHouse = { idx ->
                            haptics.tilePlace()
                            onBuildHouse(idx)
                        },
                        onSellHouse = { idx ->
                            haptics.cardTap()
                            onSellHouse(idx)
                        },
                        onMortgage = { idx ->
                            haptics.tradeRejected()
                            onMortgage(idx)
                        },
                            onUnmortgage = { idx ->
                                haptics.tradeAccepted()
                                onUnmortgage(idx)
                            },
                        )
                    }
                    else -> StandingsTab(
                        state = state,
                        isPersian = isPersian,
                    )
                }
            }
        }
    }
}

@Composable
private fun DockTabChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (selected) BurnishedGold else DarkLacquerSurfaceVariant,
        border = BorderStroke(1.dp, if (selected) BurnishedGoldBright else DarkOutlineSepia),
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) OnBurnishedGold else WarmIvoryText,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                color = if (selected) OnBurnishedGold else WarmIvoryText,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TurnControlTab(
    state: MonopolyGameState,
    canControlActiveTurn: Boolean,
    botThinking: Boolean,
    isPersian: Boolean,
    onRollDice: () -> Unit,
    onPayJailBail: () -> Unit,
    onUseJailCard: () -> Unit,
    onBuyProperty: () -> Unit,
    onDeclineProperty: () -> Unit,
    onSettleDebt: () -> Unit,
    onDeclareBankruptcy: () -> Unit,
    onEndTurn: () -> Unit,
    onOpenTradeDrawer: () -> Unit,
    onInspectSpace: (Int) -> Unit,
) {
    val active = state.activePlayer ?: return
    val phase = state.phaseEnum()
    val currentSpace = MonopolyBoardData.space(active.position)
    val seatColor = MonopolyPalette.seatColor(active.seatIndex)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp),
    ) {
        // Active Turn Banner
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DarkLacquerSurfaceVariant,
                border = BorderStroke(1.3.dp, seatColor),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PixelAvatarMedallion(
                        avatarId = active.avatarId,
                        ringColor = seatColor,
                        size = 36.dp,
                        isActive = true,
                        isBot = active.isBot || active.disconnectedBotTakeover,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (canControlActiveTurn) {
                                LiveBeaconDot(color = BurnishedGoldBright, size = 5.dp)
                            }
                            Text(
                                text = "${active.tokenEnum().symbol} ${active.name}",
                                color = WarmIvoryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (active.inJail) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = LacquerRed,
                                ) {
                                    Text(
                                        text = MonopolyStrings.inJailBadge(isPersian),
                                        color = OnLacquerRed,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Black,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = currentSpace.name(isPersian),
                                color = WarmSepiaSubtext,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            GuildAnimatedCounterText(
                                numericValue = active.cash,
                                formattedText = "$${active.cash}",
                                style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Black),
                                color = BurnishedGoldBright,
                            )
                        }
                    }
                }
            }
        }

        // Bot thinking indicator
        if (botThinking && !canControlActiveTurn) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk,
                    border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LiveBeaconDot(color = BurnishedGoldBright, size = 6.dp)
                        Text(
                            text = MonopolyStrings.botThinking(isPersian),
                            color = BurnishedGoldBright,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // Phase-driven primary actions
        if (canControlActiveTurn) {
            when (phase) {
                MonopolyPhase.ROLL_DICE -> {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                            BeveledLacquerCtaButton(
                                onClick = onRollDice,
                                accentStart = BurnishedGoldBright,
                                accentEnd = BurnishedGold,
                                bevelBottomColor = MonopolyPalette.BrassDark,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("monopoly_roll_dice_btn"),
                            ) {
                                Icon(
                                    Icons.Default.Casino,
                                    contentDescription = null,
                                    tint = OnBurnishedGold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = when {
                                        active.inJail -> MonopolyStrings.rollForDoubles(isPersian)
                                        state.extraRollPending -> MonopolyStrings.rollDoubles(isPersian)
                                        else -> MonopolyStrings.rollDice(isPersian)
                                    },
                                    color = OnBurnishedGold,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 13.sp,
                                )
                            }
                            if (active.inJail) {
                                if (active.cash >= MonopolyBoardData.JAIL_BAIL) {
                                    OutlinedButton(
                                        onClick = onPayJailBail,
                                        border = BorderStroke(1.dp, BurnishedGold),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("monopoly_pay_bail_btn"),
                                    ) {
                                        Text(MonopolyStrings.payBail(isPersian), color = BurnishedGoldBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (active.getOutOfJailCards > 0) {
                                    OutlinedButton(
                                        onClick = onUseJailCard,
                                        border = BorderStroke(1.dp, ImperialJade),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("monopoly_use_jail_card_btn"),
                                    ) {
                                        Text(MonopolyStrings.useJailCard(isPersian), color = WarmIvoryText, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                MonopolyPhase.RESOLVE_SPACE -> {
                    item {
                        val groupRatio = colorGroupProgressText(state, active.id, currentSpace.group)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = DarkLacquerSurfaceVariant,
                            border = BorderStroke(1.4.dp, monopolyGroupColor(currentSpace.group)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(monopolyGroupColor(currentSpace.group)),
                                    )
                                    Text(
                                        text = currentSpace.name(isPersian),
                                        color = WarmIvoryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (groupRatio != null) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = monopolyGroupColor(currentSpace.group).copy(alpha = 0.25f),
                                            border = BorderStroke(0.8.dp, monopolyGroupColor(currentSpace.group)),
                                        ) {
                                            Text(
                                                text = groupRatio,
                                                color = WarmIvoryText,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(
                                        text = "$${currentSpace.price}",
                                        color = BurnishedGoldBright,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp,
                                    )
                                }
                                BeveledLacquerCtaButton(
                                    onClick = onBuyProperty,
                                    enabled = active.cash >= currentSpace.price,
                                    accentStart = ImperialJade,
                                    accentEnd = MonopolyPalette.GoEmerald,
                                    bevelBottomColor = MonopolyPalette.HouseWallShadow,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("monopoly_buy_property_btn"),
                                ) {
                                    Text(
                                        text = MonopolyStrings.buyProperty(isPersian, currentSpace.price),
                                        color = OnImperialJade,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 12.5.sp,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onDeclineProperty,
                                    border = BorderStroke(1.dp, LacquerRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("monopoly_decline_property_btn"),
                                ) {
                                    Icon(Icons.Default.Gavel, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = MonopolyStrings.declineToAuction(isPersian, state.config.auctionsEnabled),
                                        color = WarmIvoryText,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                MonopolyPhase.DEBT_RECOVERY -> {
                    val debt = state.pendingDebt
                    if (debt != null) {
                        val debtor = state.playerById(debt.debtorId) ?: active
                        val effectiveAmount = if (debt.payEachOtherAmount > 0) {
                            state.activeNonBankruptPlayers.count { it.id != debt.debtorId } * debt.payEachOtherAmount
                        } else {
                            debt.amount
                        }
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LacquerRed.copy(alpha = 0.24f),
                                border = BorderStroke(1.3.dp, LacquerRed),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(7.dp),
                                ) {
                                    Text(
                                        text = "${debtor.name} · ${MonopolyStrings.raiseFundsPrompt(isPersian, effectiveAmount)}",
                                        color = WarmIvoryText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                    )
                                    Text(
                                        text = debt.reason(isPersian),
                                        color = WarmSepiaSubtext,
                                        fontSize = 11.sp,
                                    )
                                    BeveledLacquerCtaButton(
                                        onClick = onSettleDebt,
                                        enabled = debtor.cash >= effectiveAmount,
                                        shimmer = false,
                                        accentStart = ImperialJade,
                                        accentEnd = MonopolyPalette.GoEmerald,
                                        bevelBottomColor = MonopolyPalette.HouseWallShadow,
                                        cornerRadius = 10.dp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("monopoly_settle_debt_btn"),
                                    ) {
                                        Text(
                                            text = MonopolyStrings.settleDebt(isPersian, effectiveAmount),
                                            color = OnImperialJade,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    val canDeclareBankruptcy = MonopolyEngine.calculateLiquidationValue(state, debtor.id) < effectiveAmount
                                    OutlinedButton(
                                        onClick = onDeclareBankruptcy,
                                        enabled = canDeclareBankruptcy,
                                        border = BorderStroke(
                                            1.dp,
                                            if (canDeclareBankruptcy) LacquerRed else LacquerRed.copy(alpha = 0.35f),
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("monopoly_bankruptcy_btn"),
                                    ) {
                                        Text(
                                            MonopolyStrings.declareBankruptcy(isPersian),
                                            color = if (canDeclareBankruptcy) WarmIvoryText else WarmIvoryText.copy(alpha = 0.45f),
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                MonopolyPhase.MANAGE_TURN -> {
                    item {
                        BeveledLacquerCtaButton(
                            onClick = onEndTurn,
                            shimmer = false,
                            accentStart = ImperialJade,
                            accentEnd = MonopolyPalette.GoEmerald,
                            bevelBottomColor = MonopolyPalette.HouseWallShadow,
                            cornerRadius = 11.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("monopoly_end_turn_btn"),
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = OnImperialJade,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = MonopolyStrings.endTurn(isPersian),
                                color = OnImperialJade,
                                fontWeight = FontWeight.Black,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }

                else -> Unit
            }

            // Tap-on-Board Trade Desk trigger
            if (phase == MonopolyPhase.ROLL_DICE || phase == MonopolyPhase.MANAGE_TURN || phase == MonopolyPhase.DEBT_RECOVERY) {
                item {
                    OutlinedButton(
                        onClick = onOpenTradeDrawer,
                        border = BorderStroke(1.2.dp, BurnishedGold),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("monopoly_open_trade_btn"),
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = BurnishedGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = MonopolyStrings.tradeDeskTitle(isPersian),
                            color = BurnishedGoldBright,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                        )
                    }
                }
            }
        }

        // Compact Last Roll & Latest Ledger Ticker Card
        if (state.lastRollSeq > 0 || state.logs.isNotEmpty()) {
            item {
                val latestLog = state.logs.lastOrNull()
                val isDoubles = state.lastRollSeq > 0 && state.lastDie1 == state.lastDie2
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, if (isDoubles) BurnishedGoldBright.copy(alpha = 0.72f) else DarkOutlineSepia),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (state.lastRollSeq > 0) {
                            GuildChangePopBox(triggerKey = state.lastRollSeq, peakScale = 1.15f) {
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    GildedDieFace(value = state.lastDie1, sizeDp = 24.dp)
                                    GildedDieFace(value = state.lastDie2, sizeDp = 24.dp)
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            if (state.lastRollSeq > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Text(
                                        text = if (isPersian) "تاس: ${state.lastDie1 + state.lastDie2}" else "Roll: ${state.lastDie1 + state.lastDie2}",
                                        color = BurnishedGoldBright,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Black,
                                    )
                                    if (isDoubles) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = BurnishedGold.copy(alpha = 0.25f),
                                        ) {
                                            Text(
                                                text = if (isPersian) "جفت!" else "DOUBLES!",
                                                color = BurnishedGoldBright,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Black,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            if (latestLog != null) {
                                Text(
                                    text = latestLog.text(isPersian),
                                    color = WarmSepiaSubtext,
                                    fontSize = 10.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bank Supply + Current Space quick inspect card
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MahoganyInk.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, DarkOutlineSepia),
                onClick = { onInspectSpace(currentSpace.index) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null, tint = BurnishedGold, modifier = Modifier.size(16.dp))
                        Text(
                            text = MonopolyStrings.bankSupply(isPersian, state.bankHousesRemaining, state.bankHotelsRemaining),
                            color = WarmSepiaSubtext,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Text(
                        text = MonopolyStrings.titleDeed(isPersian),
                        color = BurnishedGoldBright,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PortfolioTab(
    state: MonopolyGameState,
    playerId: String?,
    canManage: Boolean,
    isPersian: Boolean,
    onInspectSpace: (Int) -> Unit,
    onBuildHouse: (Int) -> Unit,
    onSellHouse: (Int) -> Unit,
    onMortgage: (Int) -> Unit,
    onUnmortgage: (Int) -> Unit,
) {
    val owned = if (playerId != null) MonopolyEngine.ownedSpaces(state, playerId) else emptyList()
    if (owned.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            Text(
                text = if (isPersian) "هنوز سندی خریداری نشده است." else "No Title Deeds owned yet.",
                color = WarmSepiaSubtext,
                fontSize = 12.sp,
            )
        }
        return
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(owned, key = { it.spaceIndex }) { prop ->
            val spec = MonopolyBoardData.space(prop.spaceIndex)
            val isMonopoly = playerId != null && MonopolyEngine.ownsFullColorGroup(state, playerId, spec.group)
            val groupRatio = if (playerId != null) colorGroupProgressText(state, playerId, spec.group) else null
            val canBuild = canManage && playerId != null && MonopolyEngine.canBuildHouse(state, playerId, prop.spaceIndex)
            val canSell = canManage && playerId != null && MonopolyEngine.canSellHouse(state, playerId, prop.spaceIndex)
            val canMort = canManage && playerId != null && MonopolyEngine.canMortgage(state, playerId, prop.spaceIndex)
            val canUnmort = canManage && playerId != null && MonopolyEngine.canUnmortgage(state, playerId, prop.spaceIndex)

            Surface(
                onClick = { onInspectSpace(prop.spaceIndex) },
                shape = RoundedCornerShape(10.dp),
                color = DarkLacquerSurfaceVariant,
                border = BorderStroke(
                    width = if (isMonopoly) 1.5.dp else 1.dp,
                    color = monopolyGroupColor(spec.group).copy(alpha = if (isMonopoly) 1f else 0.85f),
                ),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(monopolyGroupColor(spec.group)),
                        )
                        Text(
                            text = spec.name(isPersian),
                            color = WarmIvoryText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (groupRatio != null && !prop.mortgaged && prop.buildingLevel == 0) {
                            Text(
                                text = groupRatio,
                                color = if (isMonopoly) BurnishedGoldBright else WarmSepiaSubtext,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (prop.mortgaged) {
                            Text(
                                text = MonopolyStrings.mortgagedBadge(isPersian),
                                color = LacquerRed,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Black,
                            )
                        } else if (prop.buildingLevel > 0) {
                            Text(
                                text = if (prop.buildingLevel == 5) "🏨 HTL" else "🏠×${prop.buildingLevel}",
                                color = BurnishedGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        } else if (isMonopoly) {
                            Text(
                                text = "2×",
                                color = BurnishedGoldBright,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                            )
                        }
                    }

                    if (canBuild || canSell || canMort || canUnmort) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (canBuild) {
                                SmallDockActionPill(
                                    label = "+${if (prop.buildingLevel == 4) "HTL" else "H"} $${spec.houseCost}",
                                    accent = ImperialJade,
                                    onClick = { onBuildHouse(prop.spaceIndex) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (canSell) {
                                SmallDockActionPill(
                                    label = "-H +$${spec.houseCost / 2}",
                                    accent = BurnishedGold,
                                    onClick = { onSellHouse(prop.spaceIndex) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (canMort) {
                                SmallDockActionPill(
                                    label = "${MonopolyStrings.mortgage(isPersian)} +$${spec.mortgageValue}",
                                    accent = LacquerRed,
                                    onClick = { onMortgage(prop.spaceIndex) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            if (canUnmort) {
                                SmallDockActionPill(
                                    label = "${MonopolyStrings.unmortgage(isPersian)} -$${spec.unmortgageCost}",
                                    accent = ImperialJade,
                                    onClick = { onUnmortgage(prop.spaceIndex) },
                                    modifier = Modifier.weight(1f),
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
private fun SmallDockActionPill(
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.22f),
        border = BorderStroke(1.dp, accent),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
            Text(
                text = label,
                color = WarmIvoryText,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StandingsTab(
    state: MonopolyGameState,
    isPersian: Boolean,
) {
    val ranked = MonopolyEngine.rankPlayers(state)
    val maxNet = ranked.maxOfOrNull { MonopolyEngine.calculateNetWorth(state, it.id) }?.coerceAtLeast(1) ?: 1
    LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        items(ranked, key = { it.id }) { player ->
            val net = MonopolyEngine.calculateNetWorth(state, player.id)
            val deedCount = MonopolyEngine.ownedSpaces(state, player.id).size
            val seatColor = MonopolyPalette.seatColor(player.seatIndex)
            val isActive = state.activePlayer?.id == player.id
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = DarkLacquerSurfaceVariant,
                border = BorderStroke(
                    width = if (isActive) 1.5.dp else 1.dp,
                    color = if (isActive) BurnishedGoldBright else seatColor.copy(alpha = if (player.bankrupt) 0.35f else 0.85f),
                ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PixelAvatarMedallion(
                            avatarId = player.avatarId,
                            ringColor = seatColor,
                            size = 30.dp,
                            isActive = isActive,
                            isBot = player.isBot || player.disconnectedBotTakeover,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${player.tokenEnum().symbol} ${player.name}",
                                color = if (player.bankrupt) WarmSepiaSubtext else WarmIvoryText,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (player.bankrupt) {
                                    MonopolyStrings.bankruptBadge(isPersian)
                                } else {
                                    "$deedCount ${MonopolyStrings.tabPortfolio(isPersian)} · ${MonopolyStrings.cashLabel(isPersian)} $${player.cash}"
                                },
                                color = WarmSepiaSubtext,
                                fontSize = 10.5.sp,
                            )
                        }
                        GuildAnimatedCounterText(
                            numericValue = net,
                            formattedText = "$$net",
                            style = TextStyle(fontWeight = FontWeight.Black, fontSize = 13.sp),
                            color = if (player.bankrupt) LacquerRed else BurnishedGoldBright,
                        )
                    }
                    GlowingBrassProgressBar(
                        progress = if (player.bankrupt) 0f else (net.toFloat() / maxNet.toFloat()).coerceIn(0f, 1f),
                        height = 4.dp,
                        trackColor = MahoganyInk,
                        fillStart = seatColor,
                        fillEnd = BurnishedGoldBright,
                    )
                }
            }
        }
    }
}

private fun colorGroupProgressText(
    state: MonopolyGameState,
    playerId: String,
    group: MonopolyColorGroup,
): String? {
    if (group == MonopolyColorGroup.NONE) return null
    val groupSpaces = MonopolyBoardData.spaces.filter { it.group == group }
    if (groupSpaces.isEmpty()) return null
    val ownedCount = groupSpaces.count { state.properties[it.index]?.ownerId == playerId }
    return "$ownedCount/${groupSpaces.size}"
}
