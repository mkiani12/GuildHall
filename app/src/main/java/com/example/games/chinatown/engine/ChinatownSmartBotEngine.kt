package com.example.games.chinatown.engine

import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeStatus
import java.util.UUID
import kotlin.math.roundToInt

/**
 * Strategic, difficulty-tiered, diplomatic Smart Bot AI for Chinatown 1965.
 * - DEAL_LOTS: Evaluates cluster growth, bridge lots, incomplete chain expansion, and Hard trade-bait.
 * - DRAW_SHOPS: Draws shop tiles cleanly.
 * - TRADE: Delegates to [ChinatownBotTradePlanner] for asymmetric win-win swaps, multi-asset
 *   bundles, strategic sales, leader-tax pricing, diplomacy stances, and rational counters.
 * - BUILD: Maximizes marginal NPV while preserving key cluster/chain lanes on Medium & Hard.
 * - INCOME: Auto-advances when only bots remain.
 */
object ChinatownSmartBotEngine {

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
                        actionId = "bot_adv_${shortUuid()}",
                        senderId = bot.id,
                        actionType = ActionTypes.ADVANCE_INCOME,
                    )
                } else {
                    null
                }
            }
            GamePhase.GAME_OVER -> null
        }
    }

    private fun chooseKeepLotsAction(state: GameState, bot: PlayerState): PlayerAction? {
        if (bot.lotSelectionDone || bot.dealtLotIds.isEmpty()) return null
        val difficulty = bot.botDifficultyEnum()
        val quota = ChinatownEngine.quotaFor(state.players.size, state.year)
        val required = minOf(quota.keepLots, bot.dealtLotIds.size)

        if (difficulty == ChinatownBotDifficulty.EASY) {
            return chooseEasyKeepLots(state, bot, required)
        }

        val ownedIds = ChinatownEngine.ownedLotsForPlayer(state, bot.id).map { it.lotId }.toMutableSet()
        val remainingCandidates = bot.dealtLotIds.toMutableList()
        val chosen = mutableListOf<Int>()

        val incompleteChains = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .filter { it.ownerId == bot.id && !it.complete }
        val opponentStrongChains = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .filter { it.ownerId != bot.id && !it.complete && it.lotIds.size >= 2 }
        val opponentBaitNeighbors = opponentStrongChains.flatMap { chain ->
            chain.lotIds.flatMap { ChinatownBoardLayout.neighborsOf(it) }
        }.toSet()

        val handCounts = bot.shopHand.groupingBy { it }.eachCount()

        repeat(required) {
            var bestLot = remainingCandidates.first()
            var bestScore = Int.MIN_VALUE
            val currentClusters = ChinatownBotValuation.connectedOwnedClusters(ownedIds)
            val workingBoard = state.boardLots.toMutableMap()

            for (candidateId in remainingCandidates) {
                val neighbors = ChinatownBoardLayout.neighborsOf(candidateId)
                val touchedClusterCount = currentClusters.count { cluster -> neighbors.any { it in cluster } }
                val ownNeighborCount = neighbors.count { it in ownedIds }
                val otherDealtNeighbors = neighbors.count { it in remainingCandidates && it != candidateId }

                // Bridge bonus when picking this lot links two separate clusters of ours into one bigger hub
                val bridgeBonus = if (touchedClusterCount >= 2) 48_000 else 0

                // Adjacent to bot's existing incomplete chain
                val chainGrowthBonus = incompleteChains.sumOf { chain ->
                    if (chain.lotIds.any { it in neighbors }) {
                        val biz = BusinessType.fromNameSafe(chain.businessType)
                        val jump = if (biz != null) {
                            ChinatownEngine.payoutFor(biz, (chain.lotIds.size + 1).coerceAtMost(biz.maxSize)) - chain.payout
                        } else {
                            15_000
                        }
                        jump
                    } else {
                        0
                    }
                }

                val handSynergy = if ((handCounts.values.maxOrNull() ?: 0) >= 2 && ownNeighborCount >= 1) 8_000 else 0
                val portfolioDelta = if (difficulty == ChinatownBotDifficulty.HARD) {
                    val beforeVal = ChinatownBotValuation.evaluatePortfolioValue(
                        state, bot.id, workingBoard, bot.shopHand, bot.cash, difficulty,
                    )
                    val cur = workingBoard[candidateId.toString()] ?: LotState(candidateId)
                    workingBoard[candidateId.toString()] = cur.copy(ownerId = bot.id)
                    val afterVal = ChinatownBotValuation.evaluatePortfolioValue(
                        state, bot.id, workingBoard, bot.shopHand, bot.cash, difficulty,
                    )
                    workingBoard[candidateId.toString()] = cur
                    afterVal - beforeVal
                } else {
                    ownNeighborCount * 18_000 + otherDealtNeighbors * 7_500
                }

                // Trade-bait bonus on HARD: plots choking an opponent's nearly-complete chain fetch high premiums
                val baitBonus = if (difficulty.enableTradeBaitLotSelection && candidateId in opponentBaitNeighbors) {
                    24_000
                } else {
                    0
                }

                val blockId = ChinatownBoardLayout.lotById[candidateId]?.blockId
                val centrality = blockIdBonus(blockId) * 600 + neighbors.size * 1_200
                val score = portfolioDelta + bridgeBonus + chainGrowthBonus + handSynergy + baitBonus + centrality
                if (score > bestScore) {
                    bestScore = score
                    bestLot = candidateId
                }
            }

            chosen += bestLot
            ownedIds += bestLot
            remainingCandidates -= bestLot
        }

        return PlayerAction(
            actionId = "bot_keep_${shortUuid()}",
            senderId = bot.id,
            actionType = ActionTypes.KEEP_LOTS,
            keptLotIds = chosen,
        )
    }

    private fun chooseEasyKeepLots(state: GameState, bot: PlayerState, required: Int): PlayerAction {
        val ownedIds = ChinatownEngine.ownedLotsForPlayer(state, bot.id).map { it.lotId }.toSet()
        val ownedBlocks = ownedIds.mapNotNull { ChinatownBoardLayout.lotById[it]?.blockId }.groupingBy { it }.eachCount()
        val dealtSet = bot.dealtLotIds.toSet()

        val chosen = bot.dealtLotIds.sortedByDescending { lotId ->
            val neighbors = ChinatownBoardLayout.neighborsOf(lotId)
            val ownedNeighborScore = neighbors.count { it in ownedIds } * 42
            val dealtNeighborScore = neighbors.count { it in dealtSet } * 20
            val blockId = ChinatownBoardLayout.lotById[lotId]?.blockId
            val sameBlockScore = (ownedBlocks[blockId] ?: 0) * 14
            val connectivityScore = neighbors.size * 5
            ownedNeighborScore + dealtNeighborScore + blockIdBonus(blockId) + sameBlockScore + connectivityScore
        }.take(required)

        return PlayerAction(
            actionId = "bot_keep_${shortUuid()}",
            senderId = bot.id,
            actionType = ActionTypes.KEEP_LOTS,
            keptLotIds = chosen,
        )
    }

    private fun blockIdBonus(blockId: Int?): Int = when (blockId) {
        2, 5 -> 6
        else -> 2
    }

    private fun chooseDrawShopsAction(bot: PlayerState): PlayerAction? {
        if (bot.shopsDrawnThisYear) return null
        return PlayerAction(
            actionId = "bot_draw_${shortUuid()}",
            senderId = bot.id,
            actionType = ActionTypes.DRAW_SHOPS,
        )
    }

    private fun chooseActiveTradeAction(state: GameState, bot: PlayerState): PlayerAction? {
        val pendingOffers = state.tradeOffers.filter { it.status == TradeStatus.PENDING.name }

        // 1. Evaluate incoming pending offers with asymmetric NPV + diplomacy
        val incoming = pendingOffers.firstOrNull { it.toPlayerId == bot.id }
        if (incoming != null) {
            return ChinatownBotTradePlanner.evaluateIncomingOffer(state, bot, incoming)
        }

        // 2. Manage outgoing pending offers safely so rounds never stall
        val outgoing = pendingOffers.firstOrNull { it.fromPlayerId == bot.id }
        if (outgoing != null) {
            val partner = state.playerById(outgoing.toPlayerId)
            if (partner != null && !partner.isBot && !partner.doneTrading) {
                return null
            }
            if (partner == null || partner.doneTrading) {
                return PlayerAction(
                    actionId = "bot_cancel_${shortUuid()}",
                    senderId = bot.id,
                    actionType = ActionTypes.RESPOND_TRADE,
                    tradeOfferId = outgoing.offerId,
                    acceptTrade = false,
                )
            }
        }

        // 3. Proactively propose win-win swaps, synergy bundles, strategic sales, or fair buyouts
        val anyHumanStillTrading = state.players.any { !it.isBot && !it.doneTrading }
        val anyOtherBotStillTrading = state.players.any { it.id != bot.id && it.isBot && !it.doneTrading }
        if (!bot.doneTrading && (anyHumanStillTrading || anyOtherBotStillTrading)) {
            val proposal = ChinatownBotTradePlanner.buildSmartProposal(state, bot)
            if (proposal != null) {
                return PlayerAction(
                    actionId = "bot_prop_${shortUuid()}",
                    senderId = bot.id,
                    actionType = ActionTypes.PROPOSE_TRADE,
                    tradeOffer = proposal,
                )
            }
        }

        // 4. Mark done trading once all valuable negotiations are exhausted
        if (!bot.doneTrading) {
            return PlayerAction(
                actionId = "bot_done_trade_${shortUuid()}",
                senderId = bot.id,
                actionType = ActionTypes.TOGGLE_DONE_TRADING,
                doneFlag = true,
            )
        }
        return null
    }

    private fun chooseBuildAction(state: GameState, bot: PlayerState): PlayerAction? {
        if (bot.doneBuilding) return null
        val difficulty = bot.botDifficultyEnum()
        val vacantLots = ChinatownEngine.ownedLotsForPlayer(state, bot.id)
            .filter { it.businessType == null }
        val distinctShops = bot.shopHand.distinct()

        if (vacantLots.isEmpty() || distinctShops.isEmpty()) {
            return doneBuildingAction(bot.id)
        }

        val baselineIncome = ChinatownEngine.projectedIncomeForPlayer(state, bot.id)
        val yearsRemaining = (ChinatownEngine.TOTAL_YEARS - state.year + 1).coerceIn(1, 6)
        val effectiveYears = 1.0 + (yearsRemaining - 1) * difficulty.futureYearDiscount
        val vacantIds = vacantLots.map { it.lotId }.toSet()
        val clusters = ChinatownBotValuation.connectedOwnedClusters(vacantIds)
        val handCounts = bot.shopHand.groupingBy { it }.eachCount()
        val incompleteChains = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .filter { it.ownerId == bot.id && !it.complete }

        var bestLotId = vacantLots.first().lotId
        var bestShop = distinctShops.first()
        var bestScore = Int.MIN_VALUE

        for (shopTypeName in distinctShops) {
            val biz = BusinessType.fromNameSafe(shopTypeName) ?: continue
            for (lot in vacantLots) {
                if (ChinatownEngine.canPlaceShop(state, bot.id, lot.lotId, biz).isFailure) continue

                val simulatedLots = state.boardLots.toMutableMap().apply {
                    put(lot.lotId.toString(), lot.copy(businessType = shopTypeName))
                }
                val simState = state.copy(boardLots = simulatedLots)
                val newIncome = ChinatownEngine.projectedIncomeForPlayer(simState, bot.id)
                val incomeDelta = newIncome - baselineIncome
                val neighbors = ChinatownBoardLayout.neighborsOf(lot.lotId)

                val sameTypeNeighbors = neighbors.count { nId ->
                    val n = state.lot(nId)
                    n.ownerId == bot.id && n.businessType == shopTypeName
                }
                val completedBonus = ChinatownEngine.computeAllBusinessChains(simulatedLots)
                    .count { it.ownerId == bot.id && it.complete && lot.lotId in it.lotIds } * 30_000

                val placementWeight = if (sameTypeNeighbors >= 1 || state.year >= 5) {
                    effectiveYears
                } else {
                    1.0 + (yearsRemaining - 1) * 0.18 * difficulty.futureYearDiscount
                }
                val immediateValue = (incomeDelta * placementWeight).roundToInt() +
                    completedBonus +
                    sameTypeNeighbors * 9_000

                val opportunityCost = if (!difficulty.enableBuildDiscipline || state.year >= 5) {
                    0
                } else {
                    val blocksOwnChain = incompleteChains.any { chain ->
                        chain.businessType != shopTypeName && chain.lotIds.any { it in neighbors }
                    }
                    val clusterSize = clusters.firstOrNull { lot.lotId in it }?.size ?: 1
                    val handCopies = handCounts[shopTypeName] ?: 1
                    val isOrphanBigBizInCluster = sameTypeNeighbors == 0 &&
                        handCopies == 1 &&
                        biz.maxSize >= 4 &&
                        clusterSize >= 3
                    var penalty = 0
                    if (blocksOwnChain) penalty += if (difficulty == ChinatownBotDifficulty.HARD) 42_000 else 28_000
                    if (isOrphanBigBizInCluster) penalty += if (difficulty == ChinatownBotDifficulty.HARD) 48_000 else 22_000
                    penalty
                }

                val vacantOwnedNeighbors = neighbors.count { nId ->
                    val n = state.lot(nId)
                    n.ownerId == bot.id && n.businessType == null
                }
                val score = immediateValue - opportunityCost +
                    vacantOwnedNeighbors * 1_500 +
                    (6 - biz.maxSize) * 400
                if (score > bestScore) {
                    bestScore = score
                    bestLotId = lot.lotId
                    bestShop = shopTypeName
                }
            }
        }

        // Preserve strategic cluster lanes when only destructive orphan placements remain in Years 1–4
        val holdThreshold = if (difficulty == ChinatownBotDifficulty.HARD && state.year <= 4) 0 else -15_000
        if (bestScore == Int.MIN_VALUE || (difficulty.enableBuildDiscipline && state.year <= 4 && bestScore < holdThreshold)) {
            return doneBuildingAction(bot.id)
        }

        return PlayerAction(
            actionId = "bot_build_${shortUuid()}",
            senderId = bot.id,
            actionType = ActionTypes.PLACE_SHOP,
            targetLotId = bestLotId,
            shopType = bestShop,
        )
    }

    private fun doneBuildingAction(botId: String): PlayerAction = PlayerAction(
        actionId = "bot_done_build_${shortUuid()}",
        senderId = botId,
        actionType = ActionTypes.TOGGLE_DONE_BUILDING,
        doneFlag = true,
    )

    private fun shortUuid(): String = UUID.randomUUID().toString().take(8)
}
