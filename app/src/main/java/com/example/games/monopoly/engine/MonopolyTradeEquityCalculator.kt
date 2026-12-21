package com.example.games.monopoly.engine

import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolySpaceType
import kotlin.math.abs
import kotlin.math.roundToInt

enum class TradeFairnessVerdict {
    EMPTY,
    EVEN_DEAL,
    SLIGHTLY_FAVORS_PROPOSER,
    STRONGLY_FAVORS_PROPOSER,
    SLIGHTLY_FAVORS_PARTNER,
    STRONGLY_FAVORS_PARTNER,
}

data class TradePackageValuation(
    val cash: Int,
    val deedBaseValue: Int,
    val jailCardValue: Int,
    val mortgageTransferBurden: Int,
    val synergyBonus: Int,
    val totalEquity: Int,
    val completedMonopolies: List<MonopolyColorGroup>,
    val nearCompleteGroups: List<MonopolyColorGroup>,
)

/**
 * Complete strategic equity breakdown for a live Monopoly trade between [proposerId] and [partnerId].
 *
 * - [proposerGivesValuation] represents the true value received by [partnerId] from [proposerId]'s package.
 * - [partnerGivesValuation] represents the true value received by [proposerId] from [partnerId]'s package.
 * - [netAdvantageForProposer] = partnerGivesValuation.totalEquity - proposerGivesValuation.totalEquity
 *   (positive = proposer gets the better deal; negative = partner gets the better deal).
 */
data class MonopolyTradeEquityReport(
    val proposerGivesValuation: TradePackageValuation,
    val partnerGivesValuation: TradePackageValuation,
    val netAdvantageForProposer: Int,
    /** Normalized 0f..1f balance bar fraction: 0.5f = perfectly even, >0.5f favors proposer, <0.5f favors partner */
    val proposerShareFraction: Float,
    val verdict: TradeFairnessVerdict,
    /** Recommended cash for proposer to offer (rounded to $10, clamped to proposer's cash) to balance the deal */
    val balancedOfferCash: Int,
    /** Recommended cash for proposer to request (rounded to $10, clamped to partner's cash) to balance the deal */
    val balancedRequestCash: Int,
    /** Net cash delta needed to equalize: >0 means proposer should add cash; <0 means proposer should request more cash */
    val rawCashAdjustmentForProposer: Int,
)

/**
 * Pure deterministic strategic Monopoly Trade Equity Calculator.
 * Accounts for list prices, mortgaged deed transfer burdens, Get Out of Jail Free cards,
 * high-traffic color-group synergy, completed monopolies, and railroad/utility scaling.
 */
object MonopolyTradeEquityCalculator {

    const val JAIL_CARD_VALUE = 50

    fun evaluate(
        state: MonopolyGameState,
        proposerId: String,
        partnerId: String,
        offerSpaces: Collection<Int>,
        requestSpaces: Collection<Int>,
        offerCash: Int,
        requestCash: Int,
        offerJailCards: Int,
        requestJailCards: Int,
    ): MonopolyTradeEquityReport {
        val offerSet = offerSpaces.toSet()
        val requestSet = requestSpaces.toSet()

        val hasAnyAssets = offerSet.isNotEmpty() || requestSet.isNotEmpty() ||
            offerCash > 0 || requestCash > 0 ||
            offerJailCards > 0 || requestJailCards > 0

        if (!hasAnyAssets) {
            val emptySide = TradePackageValuation(0, 0, 0, 0, 0, 0, emptyList(), emptyList())
            return MonopolyTradeEquityReport(
                proposerGivesValuation = emptySide,
                partnerGivesValuation = emptySide,
                netAdvantageForProposer = 0,
                proposerShareFraction = 0.5f,
                verdict = TradeFairnessVerdict.EMPTY,
                balancedOfferCash = 0,
                balancedRequestCash = 0,
                rawCashAdjustmentForProposer = 0,
            )
        }

        // Value of what Partner receives (Proposer's offer) evaluated in Partner's post-trade portfolio
        val proposerGives = evaluateReceivedPackage(
            state = state,
            recipientId = partnerId,
            incomingSpaces = offerSet,
            outgoingSpaces = requestSet,
            cash = offerCash.coerceAtLeast(0),
            jailCards = offerJailCards.coerceAtLeast(0),
        )

        // Value of what Proposer receives (Partner's request) evaluated in Proposer's post-trade portfolio
        val partnerGives = evaluateReceivedPackage(
            state = state,
            recipientId = proposerId,
            incomingSpaces = requestSet,
            outgoingSpaces = offerSet,
            cash = requestCash.coerceAtLeast(0),
            jailCards = requestJailCards.coerceAtLeast(0),
        )

        val netAdvantageForProposer = partnerGives.totalEquity - proposerGives.totalEquity
        val sumEquity = (proposerGives.totalEquity + partnerGives.totalEquity).coerceAtLeast(1)
        val proposerShare = (partnerGives.totalEquity.toFloat() / sumEquity.toFloat()).coerceIn(0.05f, 0.95f)
        val relDelta = abs(netAdvantageForProposer).toFloat() / (sumEquity / 2f).coerceAtLeast(100f)

        val verdict = when {
            abs(netAdvantageForProposer) <= 35 || relDelta <= 0.08f -> TradeFairnessVerdict.EVEN_DEAL
            netAdvantageForProposer > 0 && (netAdvantageForProposer >= 160 || relDelta >= 0.28f) ->
                TradeFairnessVerdict.STRONGLY_FAVORS_PROPOSER
            netAdvantageForProposer > 0 ->
                TradeFairnessVerdict.SLIGHTLY_FAVORS_PROPOSER
            netAdvantageForProposer <= -160 || relDelta >= 0.28f ->
                TradeFairnessVerdict.STRONGLY_FAVORS_PARTNER
            else ->
                TradeFairnessVerdict.SLIGHTLY_FAVORS_PARTNER
        }

        // Compute non-cash equity difference to derive clean one-tap balanced cash values
        val proposerNonCash = proposerGives.totalEquity - offerCash.coerceAtLeast(0)
        val partnerNonCash = partnerGives.totalEquity - requestCash.coerceAtLeast(0)
        // We want: proposerNonCash + balancedOfferCash == partnerNonCash + balancedRequestCash
        val nonCashGap = partnerNonCash - proposerNonCash
        val proposerMaxCash = state.playerById(proposerId)?.cash ?: 0
        val partnerMaxCash = state.playerById(partnerId)?.cash ?: 0

        val balancedOfferCash: Int
        val balancedRequestCash: Int
        if (nonCashGap >= 0) {
            balancedOfferCash = roundToNearestTen(nonCashGap).coerceIn(0, proposerMaxCash)
            balancedRequestCash = 0
        } else {
            balancedOfferCash = 0
            balancedRequestCash = roundToNearestTen(-nonCashGap).coerceIn(0, partnerMaxCash)
        }

        return MonopolyTradeEquityReport(
            proposerGivesValuation = proposerGives,
            partnerGivesValuation = partnerGives,
            netAdvantageForProposer = netAdvantageForProposer,
            proposerShareFraction = proposerShare,
            verdict = verdict,
            balancedOfferCash = balancedOfferCash,
            balancedRequestCash = balancedRequestCash,
            rawCashAdjustmentForProposer = roundToNearestTen(netAdvantageForProposer),
        )
    }

    private fun evaluateReceivedPackage(
        state: MonopolyGameState,
        recipientId: String,
        incomingSpaces: Set<Int>,
        outgoingSpaces: Set<Int>,
        cash: Int,
        jailCards: Int,
    ): TradePackageValuation {
        var deedBaseValue = 0
        var mortgageBurden = 0

        for (idx in incomingSpaces) {
            val spec = MonopolyBoardData.space(idx)
            val prop = state.properties[idx]
            if (prop?.mortgaged == true) {
                deedBaseValue += spec.mortgageValue
                // Receiving a mortgaged deed carries an immediate 10% transfer tax / unmortgage drag
                mortgageBurden += ((spec.mortgageValue * 0.10f).roundToInt()).coerceAtLeast(5)
            } else {
                deedBaseValue += spec.price
            }
        }

        // Compute post-trade ownership for recipient to measure monopoly & set synergy
        val currentOwned = state.properties.values
            .filter { it.ownerId == recipientId }
            .map { it.spaceIndex }
            .toSet()
        val postOwned = (currentOwned - outgoingSpaces) + incomingSpaces

        var synergyBonus = 0
        val completedMonopolies = mutableListOf<MonopolyColorGroup>()
        val nearCompleteGroups = mutableListOf<MonopolyColorGroup>()

        // 1. Buildable street group synergies
        val incomingGroups = incomingSpaces
            .map { MonopolyBoardData.space(it).group }
            .filter { it.isBuildableStreet() }
            .distinct()

        for (group in incomingGroups) {
            val members = MonopolyBoardData.spacesByGroup[group].orEmpty()
            if (members.isEmpty()) continue
            val beforeCount = members.count { it.index in currentOwned }
            val afterCount = members.count { it.index in postOwned }
            val incomingGroupPrice = members.filter { it.index in incomingSpaces }.sumOf { it.price }
            val trafficWeight = colorGroupTrafficMultiplier(group)

            if (afterCount == members.size && beforeCount < members.size) {
                // Completing a full monopoly is the single biggest strategic inflection in Monopoly!
                completedMonopolies.add(group)
                synergyBonus += (incomingGroupPrice * 0.45f * trafficWeight).roundToInt()
            } else if (afterCount >= 2 && afterCount == members.size - 1 && afterCount > beforeCount) {
                // Moving to 2-of-3 cards (1 card away from a 3-street monopoly)
                nearCompleteGroups.add(group)
                synergyBonus += (incomingGroupPrice * 0.16f * trafficWeight).roundToInt()
            }
        }

        // 2. Railroad & Utility scaling synergy
        val incomingRailroads = incomingSpaces.count { MonopolyBoardData.space(it).type == MonopolySpaceType.RAILROAD }
        if (incomingRailroads > 0) {
            val postRailroads = MonopolyBoardData.railroadIndices.count { it in postOwned }
            if (postRailroads >= 3) {
                synergyBonus += incomingRailroads * (if (postRailroads == 4) 75 else 40)
            }
        }
        val incomingUtilities = incomingSpaces.count { MonopolyBoardData.space(it).type == MonopolySpaceType.UTILITY }
        if (incomingUtilities > 0) {
            val postUtilities = MonopolyBoardData.utilityIndices.count { it in postOwned }
            if (postUtilities >= 2) {
                synergyBonus += 45
            }
        }

        val jailValue = jailCards * JAIL_CARD_VALUE
        val total = (cash + deedBaseValue + jailValue + synergyBonus - mortgageBurden).coerceAtLeast(0)

        return TradePackageValuation(
            cash = cash,
            deedBaseValue = deedBaseValue,
            jailCardValue = jailValue,
            mortgageTransferBurden = mortgageBurden,
            synergyBonus = synergyBonus,
            totalEquity = total,
            completedMonopolies = completedMonopolies,
            nearCompleteGroups = nearCompleteGroups,
        )
    }

    /**
     * Empirical Atlantic City traffic weights: Orange & Red (exiting Jail) yield highest ROI.
     */
    private fun colorGroupTrafficMultiplier(group: MonopolyColorGroup): Float = when (group) {
        MonopolyColorGroup.ORANGE -> 1.25f
        MonopolyColorGroup.RED -> 1.20f
        MonopolyColorGroup.LIGHT_BLUE -> 1.12f
        MonopolyColorGroup.PINK -> 1.10f
        MonopolyColorGroup.YELLOW -> 1.08f
        MonopolyColorGroup.GREEN -> 1.02f
        MonopolyColorGroup.DARK_BLUE -> 1.05f
        MonopolyColorGroup.BROWN -> 0.85f
        else -> 1.0f
    }

    private fun roundToNearestTen(amount: Int): Int =
        ((amount / 10.0).roundToInt()) * 10
}
