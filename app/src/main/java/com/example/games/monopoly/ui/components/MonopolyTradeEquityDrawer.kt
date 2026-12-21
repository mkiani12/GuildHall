package com.example.games.monopoly.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.theme.BurnishedGold
import com.example.core.theme.BurnishedGoldBright
import com.example.core.theme.DarkLacquerSurface
import com.example.core.theme.DarkLacquerSurfaceVariant
import com.example.core.theme.ImperialJade
import com.example.core.theme.LacquerRed
import com.example.core.theme.MahoganyInk
import com.example.core.theme.MonopolyPalette
import com.example.core.theme.OnBurnishedGold
import com.example.core.theme.WarmIvoryText
import com.example.core.theme.WarmSepiaSubtext
import com.example.games.monopoly.engine.MonopolyTradeEquityReport
import com.example.games.monopoly.engine.TradeFairnessVerdict
import com.example.games.monopoly.engine.TradePackageValuation
import com.example.games.monopoly.ui.MonopolyStrings
import kotlin.math.abs

/**
 * Slide-out Vintage Parlor Trade Equity Calculator Helper Drawer.
 * Evaluates fair property, cash, mortgage, and monopoly-completion synergies live while
 * negotiating trades, and offers a one-tap Auto-Balance Cash button.
 */
@Composable
fun MonopolyTradeEquityDrawer(
    report: MonopolyTradeEquityReport,
    proposerName: String,
    partnerName: String,
    currentOfferCash: Int,
    currentRequestCash: Int,
    isPersian: Boolean,
    onApplyBalancedCash: (offerCash: Int, requestCash: Int) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedShare by animateFloatAsState(
        targetValue = report.proposerShareFraction,
        animationSpec = tween(durationMillis = 280),
        label = "equity_share_bar",
    )

    val verdictColor = equityVerdictColor(report.verdict)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = DarkLacquerSurface,
        border = BorderStroke(1.6.dp, MonopolyPalette.BrassMid),
        shadowElevation = 12.dp,
        modifier = modifier
            .fillMaxHeight()
            .testTag("monopoly_equity_calculator_drawer"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(MonopolyPalette.BoardWoodOuter, MahoganyInk),
                        ),
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Balance,
                    contentDescription = null,
                    tint = BurnishedGoldBright,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = MonopolyStrings.equityCalcTitle(isPersian),
                    color = BurnishedGoldBright,
                    fontWeight = FontWeight.Black,
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.testTag("monopoly_equity_calc_close_btn"),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = MonopolyStrings.close(isPersian),
                        tint = WarmIvoryText,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }

            HorizontalDivider(color = BurnishedGold.copy(alpha = 0.45f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 1. Live Fairness Verdict Banner & Balance Gauge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MahoganyInk,
                    border = BorderStroke(1.dp, verdictColor.copy(alpha = 0.72f)),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = equityVerdictLabel(report.verdict, isPersian),
                                color = verdictColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 11.5.sp,
                                modifier = Modifier.testTag("monopoly_equity_verdict_text"),
                            )
                            if (report.verdict != TradeFairnessVerdict.EMPTY) {
                                val signedDelta = if (report.netAdvantageForProposer >= 0) {
                                    "+$${report.netAdvantageForProposer}"
                                } else {
                                    "-$${abs(report.netAdvantageForProposer)}"
                                }
                                Text(
                                    text = signedDelta,
                                    color = verdictColor,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.5.sp,
                                )
                            }
                        }

                        // Visual Equilibrium Bar (Partner Share vs Proposer Share)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(MonopolyPalette.BoardWoodOuter),
                        ) {
                            // Left fill = Proposer's Offer Value (Partner receives)
                            val offerFraction = (1f - animatedShare).coerceIn(0.05f, 0.95f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(offerFraction)
                                    .background(BurnishedGold),
                            )
                            // Right fill = Partner's Offer Value (Proposer receives)
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterEnd)
                                    .fillMaxHeight()
                                    .fillMaxWidth(animatedShare.coerceIn(0.05f, 0.95f))
                                    .background(MonopolyPalette.BoardTradeSelectBlue),
                            )
                            // Center equilibrium tick mark
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .width(2.dp)
                                    .fillMaxHeight()
                                    .background(WarmIvoryText),
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "${MonopolyStrings.youGive(isPersian)}: $${report.proposerGivesValuation.totalEquity}",
                                color = BurnishedGoldBright,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "${MonopolyStrings.youReceive(isPersian)}: $${report.partnerGivesValuation.totalEquity}",
                                color = MonopolyPalette.GroupLightBlue,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                // 2. Breakdown: What Partner Gets (Your Offer)
                EquityPackageLedgerCard(
                    heading = if (isPersian) "ارزش بسته $proposerName" else "$proposerName's Offer Value",
                    accentColor = BurnishedGoldBright,
                    valuation = report.proposerGivesValuation,
                    isPersian = isPersian,
                )

                // 3. Breakdown: What You Get (Partner's Offer)
                EquityPackageLedgerCard(
                    heading = if (isPersian) "ارزش بسته $partnerName" else "$partnerName's Package Value",
                    accentColor = MonopolyPalette.BoardTradeSelectBlue,
                    valuation = report.partnerGivesValuation,
                    isPersian = isPersian,
                )

                // 4. Strategic Tip Note
                Text(
                    text = MonopolyStrings.equityCalcMethodologyNote(isPersian),
                    color = WarmSepiaSubtext,
                    fontSize = 9.5.sp,
                    lineHeight = 12.5.sp,
                )
            }

            // 5. One-Tap Auto-Balance Cash CTA
            val canAutoBalance = report.verdict != TradeFairnessVerdict.EMPTY &&
                report.verdict != TradeFairnessVerdict.EVEN_DEAL &&
                (report.balancedOfferCash != currentOfferCash || report.balancedRequestCash != currentRequestCash)

            Surface(color = MahoganyInk, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(9.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val suggestionText = when {
                        report.verdict == TradeFairnessVerdict.EMPTY ->
                            MonopolyStrings.equityEmptyHint(isPersian)
                        report.verdict == TradeFairnessVerdict.EVEN_DEAL ->
                            MonopolyStrings.equityAlreadyFair(isPersian)
                        report.balancedOfferCash > 0 ->
                            MonopolyStrings.equitySuggestAddCash(isPersian, report.balancedOfferCash)
                        report.balancedRequestCash > 0 ->
                            MonopolyStrings.equitySuggestAskCash(isPersian, report.balancedRequestCash)
                        else -> MonopolyStrings.equityAlreadyFair(isPersian)
                    }
                    Text(
                        text = suggestionText,
                        color = if (canAutoBalance) BurnishedGoldBright else WarmSepiaSubtext,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Button(
                        onClick = { onApplyBalancedCash(report.balancedOfferCash, report.balancedRequestCash) },
                        enabled = canAutoBalance,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = BurnishedGold,
                            contentColor = OnBurnishedGold,
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("monopoly_equity_autobalance_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = MonopolyStrings.equityAutoBalanceBtn(isPersian),
                            fontWeight = FontWeight.Black,
                            fontSize = 11.5.sp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EquityPackageLedgerCard(
    heading: String,
    accentColor: Color,
    valuation: TradePackageValuation,
    isPersian: Boolean,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = DarkLacquerSurfaceVariant,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = heading,
                    color = accentColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "$${valuation.totalEquity}",
                    color = WarmIvoryText,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.5.sp,
                )
            }
            EquityLedgerRow(MonopolyStrings.equityDeedValue(isPersian), "$${valuation.deedBaseValue}")
            EquityLedgerRow(MonopolyStrings.cashLabel(isPersian), "$${valuation.cash}")
            if (valuation.jailCardValue > 0) {
                EquityLedgerRow(MonopolyStrings.jailCardShort(isPersian), "+$${valuation.jailCardValue}")
            }
            if (valuation.synergyBonus > 0) {
                EquityLedgerRow(
                    label = MonopolyStrings.equitySynergyBonus(isPersian),
                    value = "+$${valuation.synergyBonus}",
                    valueColor = ImperialJade,
                )
            }
            if (valuation.mortgageTransferBurden > 0) {
                EquityLedgerRow(
                    label = MonopolyStrings.equityMortgageDrag(isPersian),
                    value = "-$${valuation.mortgageTransferBurden}",
                    valueColor = LacquerRed,
                )
            }
            if (valuation.completedMonopolies.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(top = 2.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Stars,
                        contentDescription = null,
                        tint = BurnishedGoldBright,
                        modifier = Modifier.size(13.dp),
                    )
                    for (group in valuation.completedMonopolies) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(monopolyGroupColor(group)),
                        )
                    }
                    Text(
                        text = MonopolyStrings.equityCompletesMonopoly(isPersian),
                        color = BurnishedGoldBright,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun EquityLedgerRow(
    label: String,
    value: String,
    valueColor: Color = WarmIvoryText,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, color = WarmSepiaSubtext, fontSize = 10.sp)
        Text(text = value, color = valueColor, fontWeight = FontWeight.Bold, fontSize = 10.sp)
    }
}

fun equityVerdictColor(verdict: TradeFairnessVerdict): Color = when (verdict) {
    TradeFairnessVerdict.EMPTY -> WarmSepiaSubtext
    TradeFairnessVerdict.EVEN_DEAL -> ImperialJade
    TradeFairnessVerdict.SLIGHTLY_FAVORS_PROPOSER -> BurnishedGoldBright
    TradeFairnessVerdict.STRONGLY_FAVORS_PROPOSER -> MonopolyPalette.ChanceAmber
    TradeFairnessVerdict.SLIGHTLY_FAVORS_PARTNER -> MonopolyPalette.GroupLightBlue
    TradeFairnessVerdict.STRONGLY_FAVORS_PARTNER -> LacquerRed
}

fun equityVerdictLabel(verdict: TradeFairnessVerdict, isPersian: Boolean): String = when (verdict) {
    TradeFairnessVerdict.EMPTY -> if (isPersian) "دارایی انتخاب کنید" else "Select Assets"
    TradeFairnessVerdict.EVEN_DEAL -> if (isPersian) "معامله عادلانه" else "Fair & Balanced"
    TradeFairnessVerdict.SLIGHTLY_FAVORS_PROPOSER -> if (isPersian) "کمی به نفع شما" else "Slight Edge (You)"
    TradeFairnessVerdict.STRONGLY_FAVORS_PROPOSER -> if (isPersian) "بسیار به نفع شما" else "Big Edge (You)"
    TradeFairnessVerdict.SLIGHTLY_FAVORS_PARTNER -> if (isPersian) "کمی به نفع حریف" else "Slight Edge (Partner)"
    TradeFairnessVerdict.STRONGLY_FAVORS_PARTNER -> if (isPersian) "بسیار به نفع حریف" else "Heavy Edge (Partner)"
}
