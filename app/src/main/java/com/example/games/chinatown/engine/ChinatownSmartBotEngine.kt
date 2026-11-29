package com.example.games.chinatown.engine

import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Deterministic, rule-compliant Smart Bot AI for Chinatown 1965.
 * Replaces departing players seamlessly and behaves as an active trader:
 * - Phase 1 (DEAL_LOTS): Selects plots maximizing adjacency and block clustering.
 * - Phase 2 (DRAW_SHOPS): Draws shop tiles automatically.
 * - Phase 3 (TRADE): Actively evaluates incoming offers (accepts fair deals,
 *   counters close ones with balanced cash adjustments, declines bad deals)
 *   and proactively proposes fair deals for adjacent lots or chain-completing tiles.
 * - Phase 4 (BUILD): Places shop tiles greedily to maximize marginal annual payout.
 * - Phase 5 (INCOME): Advances automatically if only bots remain.
 */
object ChinatownSmartBotEngine {

    private const val MAX_PROPOSALS_PER_YEAR = 2

    fun nextActionForBot(state: GameState, botId: String): PlayerAction? {
        val bot = state.playerById(botId) ?: return null
        if (!bot.isBot) return null

        return when (state.phaseEnum()) {
            GamePhase.DEAL_LOTS -> chooseKeepLotsAction(state, bot)
            GamePhase.DRAW_SHOPS -> chooseDrawShopsAction(bot)
            GamePhase.TRADE -> chooseActiveTradeAction(state, bot)
            GamePhase.BUILD -> chooseBuildAction(state, bot)
            GamePhase.INCOME -> {
                if (state.players.all { it.isBot }) {
                    PlayerAction(
                        actionId = "bot_adv_${UUID.randomUUID().toString().take(8)}",
                        senderId = bot.id,
                        actionType = ActionTypes.ADVANCE_INCOME,
                    )
                } else null
            }
            GamePhase.GAME_OVER -> null
        }
    }

    private fun chooseKeepLotsAction(state: GameState, bot: PlayerState): PlayerAction? {
        if (bot.lotSelectionDone || bot.dealtLotIds.isEmpty()) return null
        val quota = ChinatownEngine.quotaFor(state.players.size, state.year)
        val required = minOf(quota.keepLots, bot.dealtLotIds.size)

        val ownedIds = ChinatownEngine.ownedLotsForPlayer(state, bot.id).map { it.lotId }.toSet()
        val ownedBlocks = ownedIds.mapNotNull { ChinatownBoardLayout.lotById[it]?.blockId }.groupingBy { it }.eachCount()
        val dealtSet = bot.dealtLotIds.toSet()

        val scored = bot.dealtLotIds.map { lotId ->
            val neighbors = ChinatownBoardLayout.neighborsOf(lotId)
            val ownedNeighborScore = neighbors.count { it in ownedIds } * 42
            val dealtNeighborScore = neighbors.count { it in dealtSet } * 20
            val blockId = ChinatownBoardLayout.lotById[lotId]?.blockId
            val sameBlockScore = (ownedBlocks[blockId] ?: 0) * 14
            val connectivityScore = neighbors.size * 5
            lotId to (ownedNeighborScore + dealtNeighborScore + blockIdBonus(blockId) + sameBlockScore + connectivityScore)
        }.sortedByDescending { it.second }

        val chosen = scored.take(required).map { it.first }
        return PlayerAction(
            actionId = "bot_keep_${UUID.randomUUID().toString().take(8)}",
            senderId = bot.id,
            actionType = ActionTypes.KEEP_LOTS,
            keptLotIds = chosen,
        )
    }

    private fun blockIdBonus(blockId: Int?): Int = when (blockId) {
        2, 5 -> 6 // Central blocks with larger clusters
        else -> 2
    }

    private fun chooseDrawShopsAction(bot: PlayerState): PlayerAction? {
        if (bot.shopsDrawnThisYear) return null
        return PlayerAction(
            actionId = "bot_draw_${UUID.randomUUID().toString().take(8)}",
            senderId = bot.id,
            actionType = ActionTypes.DRAW_SHOPS,
        )
    }

    private fun chooseActiveTradeAction(state: GameState, bot: PlayerState): PlayerAction? {
        val pendingOffers = state.tradeOffers.filter { it.status == TradeStatus.PENDING.name }

        // 1. Respond to any incoming pending offer first
        val incoming = pendingOffers.firstOrNull { it.toPlayerId == bot.id }
        if (incoming != null) {
            return evaluateIncomingOffer(state, bot, incoming)
        }

        // 2. If bot already has an outgoing offer pending, wait if partner is human & still trading
        val outgoing = pendingOffers.firstOrNull { it.fromPlayerId == bot.id }
        if (outgoing != null) {
            val partner = state.playerById(outgoing.toPlayerId)
            if (partner != null && !partner.isBot && !partner.doneTrading) {
                return null
            }
            // Partner already finished trading — cancel stale offer so round can move on
            if (partner == null || partner.doneTrading) {
                return PlayerAction(
                    actionId = "bot_cancel_${UUID.randomUUID().toString().take(8)}",
                    senderId = bot.id,
                    actionType = ActionTypes.RESPOND_TRADE,
                    tradeOfferId = outgoing.offerId,
                    acceptTrade = false,
                )
            }
        }

        // 3. Actively propose smart deals if under yearly proposal budget and other players are still trading
        val proposalsThisYear = state.tradeOffers.count {
            it.createdYear == state.year && it.fromPlayerId == bot.id
        }
        val anyHumanStillTrading = state.players.any { !it.isBot && !it.doneTrading }
        val anyOtherBotStillTrading = state.players.any { it.id != bot.id && it.isBot && !it.doneTrading }
        if (!bot.doneTrading && proposalsThisYear < MAX_PROPOSALS_PER_YEAR && (anyHumanStillTrading || anyOtherBotStillTrading)) {
            val proposal = buildOpportunisticProposal(state, bot)
            if (proposal != null) {
                return PlayerAction(
                    actionId = "bot_prop_${UUID.randomUUID().toString().take(8)}",
                    senderId = bot.id,
                    actionType = ActionTypes.PROPOSE_TRADE,
                    tradeOffer = proposal,
                )
            }
        }

        // 4. Mark done trading so the table never stalls
        if (!bot.doneTrading) {
            return PlayerAction(
                actionId = "bot_done_trade_${UUID.randomUUID().toString().take(8)}",
                senderId = bot.id,
                actionType = ActionTypes.TOGGLE_DONE_TRADING,
                doneFlag = true,
            )
        }
        return null
    }

    private fun evaluateIncomingOffer(
        state: GameState,
        bot: PlayerState,
        offer: TradeOffer,
    ): PlayerAction {
        // From bot's perspective: bot RECEIVES offered* and GIVES requested*
        val valueReceived = offer.offeredCash +
            offer.offeredLots.sumOf { appraiseLotForPlayer(state, bot, it) } +
            offer.offeredShops.sumOf { appraiseShopForPlayer(state, bot, it) }

        val valueGiven = offer.requestedCash +
            offer.requestedLots.sumOf { appraiseLotForPlayer(state, bot, it) } +
            offer.requestedShops.sumOf { appraiseShopForPlayer(state, bot, it) }

        val netGain = valueReceived - valueGiven

        // Accept fair or favorable deals (small -$5k tolerance keeps trading lively)
        if (netGain >= -5_000) {
            return PlayerAction(
                actionId = "bot_acc_${UUID.randomUUID().toString().take(8)}",
                senderId = bot.id,
                actionType = ActionTypes.RESPOND_TRADE,
                tradeOfferId = offer.offerId,
                acceptTrade = true,
            )
        }

        // Counter close deals if we haven't already countered this partner this year
        val partner = state.playerById(offer.fromPlayerId)
        val alreadyProposedToPartner = state.tradeOffers.count {
            it.createdYear == state.year && it.fromPlayerId == bot.id && it.toPlayerId == offer.fromPlayerId
        }
        if (partner != null && netGain >= -35_000 && alreadyProposedToPartner < 1) {
            val shortfall = (-netGain).coerceAtLeast(10_000)
            val roundedExtra = ((shortfall + 5_000) / 10_000) * 10_000
            val counterRequestedCash = (offer.offeredCash + roundedExtra).coerceAtMost(partner.cash)
            if (counterRequestedCash > offer.offeredCash) {
                val counterOffer = TradeOffer(
                    offerId = "bot_ctr_${UUID.randomUUID().toString().take(8)}",
                    fromPlayerId = bot.id,
                    toPlayerId = partner.id,
                    offeredCash = offer.requestedCash.coerceAtMost(bot.cash),
                    offeredLots = offer.requestedLots,
                    offeredShops = offer.requestedShops,
                    requestedCash = counterRequestedCash,
                    requestedLots = offer.offeredLots,
                    requestedShops = offer.offeredShops,
                    status = TradeStatus.PENDING.name,
                    createdYear = state.year,
                )
                // Propose balanced counter-offer first; old offer will be declined on next tick if still pending
                val hasActiveCounter = state.tradeOffers.any {
                    it.status == TradeStatus.PENDING.name &&
                        it.fromPlayerId == bot.id &&
                        it.toPlayerId == partner.id
                }
                if (!hasActiveCounter) {
                    return PlayerAction(
                        actionId = "bot_counter_prop_${UUID.randomUUID().toString().take(8)}",
                        senderId = bot.id,
                        actionType = ActionTypes.PROPOSE_TRADE,
                        tradeOffer = counterOffer,
                    )
                }
            }
        }

        // Otherwise decline clearly unfavorable deal
        return PlayerAction(
            actionId = "bot_dec_${UUID.randomUUID().toString().take(8)}",
            senderId = bot.id,
            actionType = ActionTypes.RESPOND_TRADE,
            tradeOfferId = offer.offerId,
            acceptTrade = false,
        )
    }

    private fun buildOpportunisticProposal(state: GameState, bot: PlayerState): TradeOffer? {
        val myLots = ChinatownEngine.ownedLotsForPlayer(state, bot.id)
        val myLotIds = myLots.map { it.lotId }.toSet()
        val adjacentTargetIds = myLotIds.flatMap { ChinatownBoardLayout.neighborsOf(it) }.toSet() - myLotIds

        val alreadyContacted = state.tradeOffers
            .filter { it.createdYear == state.year && it.fromPlayerId == bot.id }
            .map { it.toPlayerId }
            .toSet()

        val candidates = state.players.filter { it.id != bot.id && it.id !in alreadyContacted && !it.doneTrading }
        if (candidates.isEmpty()) return null

        // Priority 1: Buy an opponent's vacant lot adjacent to one of our plots
        for (partner in candidates) {
            val desiredLot = ChinatownEngine.ownedLotsForPlayer(state, partner.id)
                .firstOrNull { it.businessType == null && it.lotId in adjacentTargetIds }
            if (desiredLot != null) {
                val fairCash = (((appraiseLotForPlayer(state, bot, desiredLot.lotId) * 0.85).roundToInt() / 10_000) * 10_000)
                    .coerceIn(10_000, 50_000)
                if (bot.cash >= fairCash) {
                    return TradeOffer(
                        offerId = "bot_offer_${UUID.randomUUID().toString().take(8)}",
                        fromPlayerId = bot.id,
                        toPlayerId = partner.id,
                        offeredCash = fairCash,
                        requestedLots = listOf(desiredLot.lotId),
                        createdYear = state.year,
                    )
                }
                // Or offer a 1-for-1 swap with a non-adjacent vacant lot of ours
                val spareLot = myLots.firstOrNull { lot ->
                    lot.businessType == null &&
                        ChinatownBoardLayout.neighborsOf(lot.lotId).none { it in myLotIds }
                }
                if (spareLot != null) {
                    return TradeOffer(
                        offerId = "bot_swap_${UUID.randomUUID().toString().take(8)}",
                        fromPlayerId = bot.id,
                        toPlayerId = partner.id,
                        offeredCash = 10_000.coerceAtMost(bot.cash),
                        offeredLots = listOf(spareLot.lotId),
                        requestedLots = listOf(desiredLot.lotId),
                        createdYear = state.year,
                    )
                }
            }
        }

        // Priority 2: Buy a shop tile that matches a business we already own on board or in hand
        val myDesiredShopTypes = (
            myLots.mapNotNull { it.businessType } + bot.shopHand
            ).toSet()
        for (partner in candidates) {
            val wantedShop = partner.shopHand.firstOrNull { it in myDesiredShopTypes }
            if (wantedShop != null && bot.cash >= 20_000) {
                return TradeOffer(
                    offerId = "bot_shop_${UUID.randomUUID().toString().take(8)}",
                    fromPlayerId = bot.id,
                    toPlayerId = partner.id,
                    offeredCash = 20_000,
                    requestedShops = listOf(wantedShop),
                    createdYear = state.year,
                )
            }
        }

        return null
    }

    private fun appraiseLotForPlayer(state: GameState, player: PlayerState, lotId: Int): Int {
        val lot = state.lot(lotId)
        val yearsRemaining = (ChinatownEngine.TOTAL_YEARS - state.year + 1).coerceIn(1, 6)
        val myLotIds = ChinatownEngine.ownedLotsForPlayer(state, player.id).map { it.lotId }.toSet()
        val adjacentMine = ChinatownBoardLayout.neighborsOf(lotId).count { it in myLotIds && it != lotId }
        val builtType = BusinessType.fromNameSafe(lot.businessType)
        return if (builtType != null) {
            // Built plot is worth projected payout over remaining years
            (25_000 + adjacentMine * 18_000) + (yearsRemaining * 10_000)
        } else {
            18_000 + adjacentMine * 16_000
        }
    }

    private fun appraiseShopForPlayer(state: GameState, player: PlayerState, shopTypeName: String): Int {
        val myBoardShops = ChinatownEngine.ownedLotsForPlayer(state, player.id)
            .mapNotNull { it.businessType }
        val matchingCount = myBoardShops.count { it == shopTypeName } + player.shopHand.count { it == shopTypeName }
        return 14_000 + matchingCount.coerceAtMost(3) * 10_000
    }

    private fun chooseBuildAction(state: GameState, bot: PlayerState): PlayerAction? {
        if (bot.doneBuilding) return null
        val vacantLots = ChinatownEngine.ownedLotsForPlayer(state, bot.id)
            .filter { it.businessType == null }
        val distinctShops = bot.shopHand.distinct()

        if (vacantLots.isEmpty() || distinctShops.isEmpty()) {
            return PlayerAction(
                actionId = "bot_done_build_${UUID.randomUUID().toString().take(8)}",
                senderId = bot.id,
                actionType = ActionTypes.TOGGLE_DONE_BUILDING,
                doneFlag = true,
            )
        }

        val baselineIncome = ChinatownEngine.projectedIncomeForPlayer(state, bot.id)
        var bestLotId = vacantLots.first().lotId
        var bestShop = distinctShops.first()
        var bestScore = Int.MIN_VALUE

        for (shopTypeName in distinctShops) {
            val biz = BusinessType.fromNameSafe(shopTypeName) ?: continue
            for (lot in vacantLots) {
                val simulatedLots = state.boardLots.toMutableMap().apply {
                    put(lot.lotId.toString(), lot.copy(businessType = shopTypeName))
                }
                val simState = state.copy(boardLots = simulatedLots)
                val newIncome = ChinatownEngine.projectedIncomeForPlayer(simState, bot.id)
                val incomeDelta = newIncome - baselineIncome

                // Tie-breaker: prefer placing adjacent to same shop type or another owned vacant plot
                val neighbors = ChinatownBoardLayout.neighborsOf(lot.lotId)
                val sameTypeNeighbors = neighbors.count { nId ->
                    val n = state.lot(nId)
                    n.ownerId == bot.id && n.businessType == shopTypeName
                }
                val vacantOwnedNeighbors = neighbors.count { nId ->
                    val n = state.lot(nId)
                    n.ownerId == bot.id && n.businessType == null
                }
                val completedBonus = ChinatownEngine.computeAllBusinessChains(simulatedLots)
                    .count { it.ownerId == bot.id && it.complete && lot.lotId in it.lotIds } * 25_000

                val score = incomeDelta + completedBonus + sameTypeNeighbors * 8_000 +
                    vacantOwnedNeighbors * 2_000 + (6 - biz.maxSize) * 400
                if (score > bestScore) {
                    bestScore = score
                    bestLotId = lot.lotId
                    bestShop = shopTypeName
                }
            }
        }

        return PlayerAction(
            actionId = "bot_build_${UUID.randomUUID().toString().take(8)}",
            senderId = bot.id,
            actionType = ActionTypes.PLACE_SHOP,
            targetLotId = bestLotId,
            shopType = bestShop,
        )
    }
}
