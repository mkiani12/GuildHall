package com.example.games.chinatown.engine

import com.example.games.chinatown.model.BusinessChainSummary
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerState
import kotlin.math.roundToInt

/**
 * Snapshot of a player's current spatial footprint, target businesses, and expendable assets.
 */
data class PlayerStrategyPlan(
    val playerId: String,
    val ownedLotIds: Set<Int>,
    val vacantLotIds: Set<Int>,
    val clusters: List<Set<Int>>,
    val focusBlocks: Set<Int>,
    val focusBusinesses: List<BusinessType>,
    val incompleteChains: List<BusinessChainSummary>,
    val expendableLotIds: Set<Int>,
    val expendableShops: List<String>,
    val projectedAnnualIncome: Int,
    val projectedFinalWealth: Int,
)

/**
 * Computes exact remaining-game portfolio NPV, spatial cluster structure, and asymmetric
 * item values using strictly public board/hand information.
 */
object ChinatownBotValuation {

    /**
     * Publicly unseen tile counts remaining outside board and players' hands.
     */
    fun remainingUnseenTiles(state: GameState): Map<BusinessType, Int> {
        val onBoardCounts = state.boardLots.values
            .mapNotNull { BusinessType.fromNameSafe(it.businessType) }
            .groupingBy { it }
            .eachCount()
        val inHandsCounts = state.players
            .flatMap { it.shopHand }
            .mapNotNull { BusinessType.fromNameSafe(it) }
            .groupingBy { it }
            .eachCount()
        return BusinessType.entries.associateWith { type ->
            val used = (onBoardCounts[type] ?: 0) + (inHandsCounts[type] ?: 0)
            (type.tileCount - used).coerceAtLeast(0)
        }
    }

    /**
     * Builds a complete strategic portfolio analysis for [player].
     */
    fun analyzePlayerStrategy(state: GameState, player: PlayerState): PlayerStrategyPlan {
        val ownedLots = ChinatownEngine.ownedLotsForPlayer(state, player.id)
        val ownedLotIds = ownedLots.map { it.lotId }.toSet()
        val vacantLotIds = ownedLots.filter { it.businessType == null }.map { it.lotId }.toSet()
        val clusters = connectedOwnedClusters(ownedLotIds)
        val incompleteChains = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .filter { it.ownerId == player.id && !it.complete }

        val maxClusterSize = clusters.maxOfOrNull { it.size } ?: 0
        val unseen = remainingUnseenTiles(state)
        val handCounts = player.shopHand.mapNotNull { BusinessType.fromNameSafe(it) }.groupingBy { it }.eachCount()

        val scoredBiz = BusinessType.entries.map { biz ->
            val boardChains = incompleteChains.filter { it.businessType == biz.name }
            val bestChainSize = boardChains.maxOfOrNull { it.lotIds.size } ?: 0
            val inHand = handCounts[biz] ?: 0
            val growableSlots = boardChains.sumOf { chain ->
                adjacentOwnedVacantCount(state.boardLots, player.id, chain.lotIds.toSet())
            }
            val feasible = bestChainSize + inHand + (unseen[biz] ?: 0)
            val completionJump = if (bestChainSize > 0) {
                ChinatownEngine.payoutFor(biz, biz.maxSize) - ChinatownEngine.payoutFor(biz, bestChainSize)
            } else {
                0
            }
            val fitClusterScore = if (maxClusterSize >= biz.maxSize) 18 else maxClusterSize * 4
            val score = (bestChainSize * 45) +
                (growableSlots * 28) +
                (inHand * 22) +
                (if (inHand >= 2) 16 else 0) +
                (completionJump / 4_000) +
                fitClusterScore +
                (if (feasible < biz.maxSize && bestChainSize == 0) -30 else (unseen[biz] ?: 0) * 2)
            biz to score
        }.sortedByDescending { it.second }

        val focusBusinesses = scoredBiz.filter { it.second > 0 }.take(3).map { it.first }
        val focusSet = focusBusinesses.map { it.name }.toSet()
        val incompleteLotNeighbors = incompleteChains.flatMap { chain ->
            chain.lotIds.flatMap { ChinatownBoardLayout.neighborsOf(it) }
        }.toSet()

        val clusterBlocks = clusters.filter { it.size >= 2 }
            .mapNotNull { c -> ChinatownBoardLayout.lotById[c.first()]?.blockId }
            .toSet()
        val focusBlocks = (
            incompleteChains.map { it.blockId } + clusterBlocks
            ).toSet()

        val expendableLotIds = vacantLotIds.filter { lotId ->
            val clusterSize = clusters.firstOrNull { lotId in it }?.size ?: 1
            val blockId = ChinatownBoardLayout.lotById[lotId]?.blockId
            clusterSize == 1 && lotId !in incompleteLotNeighbors && (focusBlocks.isEmpty() || blockId !in focusBlocks)
        }.toSet()

        val expendableShops = player.shopHand.filter { typeName ->
            val biz = BusinessType.fromNameSafe(typeName) ?: return@filter false
            val onBoardSame = incompleteChains.any { it.businessType == typeName }
            !onBoardSame && typeName !in focusSet && maxClusterSize < biz.maxSize - 1
        }

        val currentIncome = ChinatownEngine.projectedIncomeForPlayer(state, player.id)
        val yearsRemaining = (ChinatownEngine.TOTAL_YEARS - state.year + 1).coerceIn(1, 6)
        return PlayerStrategyPlan(
            playerId = player.id,
            ownedLotIds = ownedLotIds,
            vacantLotIds = vacantLotIds,
            clusters = clusters,
            focusBlocks = focusBlocks,
            focusBusinesses = focusBusinesses,
            incompleteChains = incompleteChains,
            expendableLotIds = expendableLotIds,
            expendableShops = expendableShops,
            projectedAnnualIncome = currentIncome,
            projectedFinalWealth = player.cash + currentIncome * yearsRemaining,
        )
    }

    /**
     * Greedily simulates optimal placements from [shopHand] onto [playerId]'s vacant lots in [boardLots]
     * and returns total post-build chains.
     */
    fun simulateBestBuildChains(
        boardLots: Map<String, LotState>,
        playerId: String,
        shopHand: List<String>,
    ): Pair<Map<String, LotState>, List<BusinessChainSummary>> {
        val workingBoard = boardLots.toMutableMap()
        val remainingHand = shopHand.toMutableList()
        val vacant = workingBoard.values
            .filter { it.ownerId == playerId && it.businessType == null }
            .map { it.lotId }
            .toMutableSet()

        while (vacant.isNotEmpty() && remainingHand.isNotEmpty()) {
            val distinctShops = remainingHand.distinct()
            val baselineIncome = ChinatownEngine.computeAllBusinessChains(workingBoard)
                .filter { it.ownerId == playerId }
                .sumOf { it.payout }

            var bestLotId: Int? = null
            var bestShop: String? = null
            var bestScore = Int.MIN_VALUE

            for (shopName in distinctShops) {
                val biz = BusinessType.fromNameSafe(shopName) ?: continue
                for (lotId in vacant) {
                    val current = workingBoard[lotId.toString()] ?: continue
                    val candidate = current.copy(businessType = shopName)
                    workingBoard[lotId.toString()] = candidate
                    val cluster = ChinatownEngine.connectedClusterForLot(workingBoard, lotId)
                    if (cluster.size <= biz.maxSize) {
                        val chainsAfter = ChinatownEngine.computeAllBusinessChains(workingBoard)
                            .filter { it.ownerId == playerId }
                        val newIncome = chainsAfter.sumOf { it.payout }
                        val delta = newIncome - baselineIncome
                        val completed = chainsAfter.any { lotId in it.lotIds && it.complete }
                        val sameTypeAdj = ChinatownBoardLayout.neighborsOf(lotId).count { nId ->
                            val n = workingBoard[nId.toString()]
                            n?.ownerId == playerId && n.businessType == shopName
                        }
                        val score = delta * 10 +
                            (if (completed) 40_000 else 0) +
                            sameTypeAdj * 4_500 +
                            (6 - biz.maxSize) * 150
                        if (score > bestScore) {
                            bestScore = score
                            bestLotId = lotId
                            bestShop = shopName
                        }
                    }
                    workingBoard[lotId.toString()] = current
                }
            }

            if (bestLotId == null || bestShop == null) break
            val targetLot = workingBoard[bestLotId.toString()] ?: break
            workingBoard[bestLotId.toString()] = targetLot.copy(businessType = bestShop)
            vacant.remove(bestLotId)
            remainingHand.remove(bestShop)
        }

        val finalChains = ChinatownEngine.computeAllBusinessChains(workingBoard)
            .filter { it.ownerId == playerId }
        return workingBoard to finalChains
    }

    /**
     * Exact marginal remaining-game NPV delta of executing a proposed trade for [player].
     */
    fun evaluateBundleDeltaForPlayer(
        state: GameState,
        player: PlayerState,
        incomingCash: Int,
        incomingLots: List<Int>,
        incomingShops: List<String>,
        outgoingCash: Int,
        outgoingLots: List<Int>,
        outgoingShops: List<String>,
        difficulty: ChinatownBotDifficulty,
    ): Int {
        val beforeValue = evaluatePortfolioValue(
            state = state,
            playerId = player.id,
            boardLots = state.boardLots,
            shopHand = player.shopHand,
            cash = player.cash,
            difficulty = difficulty,
        )

        val postBoard = state.boardLots.toMutableMap()
        outgoingLots.forEach { lotId ->
            val current = postBoard[lotId.toString()] ?: LotState(lotId)
            if (current.ownerId == player.id) {
                postBoard[lotId.toString()] = current.copy(ownerId = "__OTHER__")
            }
        }
        incomingLots.forEach { lotId ->
            val current = postBoard[lotId.toString()] ?: LotState(lotId)
            postBoard[lotId.toString()] = current.copy(ownerId = player.id)
        }

        val postHand = player.shopHand.toMutableList()
        for (shop in outgoingShops) {
            postHand.remove(shop)
        }
        postHand.addAll(incomingShops)

        val postCash = player.cash + incomingCash - outgoingCash
        val afterValue = evaluatePortfolioValue(
            state = state,
            playerId = player.id,
            boardLots = postBoard,
            shopHand = postHand,
            cash = postCash,
            difficulty = difficulty,
        )
        return afterValue - beforeValue
    }

    /**
     * Computes remaining-game portfolio value combining projected chain annuities,
     * weighted singleton placements, remaining land option value, and hand tile option value.
     */
    fun evaluatePortfolioValue(
        state: GameState,
        playerId: String,
        boardLots: Map<String, LotState>,
        shopHand: List<String>,
        cash: Int,
        difficulty: ChinatownBotDifficulty,
    ): Int {
        val yearsRemaining = (ChinatownEngine.TOTAL_YEARS - state.year + 1).coerceIn(1, 6)
        val futureFactor = (yearsRemaining - 1).coerceAtLeast(0)
        val effectiveYears = if (yearsRemaining == 1) {
            1.0
        } else {
            1.0 + futureFactor * difficulty.futureYearDiscount
        }

        val realBoardChains = ChinatownEngine.computeAllBusinessChains(boardLots)
            .filter { it.ownerId == playerId }
        val realChainIdsByType = realBoardChains.groupBy { it.businessType }
        val (simBoard, simChains) = simulateBestBuildChains(boardLots, playerId, shopHand)

        // Already-committed board chains earn full remaining-year annuity;
        // hypothetical unbuilt hand clusters earn discounted multi-year weight (0.48) in early years;
        // singleton unclustered tiles earn 1 year + tiny future option (fresh lots arrive every year).
        val singletonYearWeight = 1.0 + futureFactor * 0.16 * difficulty.futureYearDiscount
        val hypotheticalClusterWeight = 1.0 + futureFactor * 0.48 * difficulty.futureYearDiscount
        val chainIncomeValue = simChains.sumOf { chain ->
            val hasBoardAnchor = realChainIdsByType[chain.businessType].orEmpty()
                .any { existing -> existing.lotIds.any { it in chain.lotIds } }
            val weight = when {
                hasBoardAnchor -> effectiveYears
                chain.lotIds.size >= 2 || chain.complete -> hypotheticalClusterWeight
                else -> singletonYearWeight
            }
            (chain.payout * weight).roundToInt()
        }

        val futureScale = futureFactor * difficulty.futureYearDiscount
        val incompleteSimChains = simChains.filter { !it.complete }

        // Smooth concave land option value for remaining vacant plots (zero cliff jumps between sizes)
        val remainingVacantIds = simBoard.values
            .filter { it.ownerId == playerId && it.businessType == null }
            .map { it.lotId }
            .toSet()
        val clusters = connectedOwnedClusters(remainingVacantIds)
        val clusterOptionValue = if (futureFactor == 0) {
            0
        } else {
            clusters.sumOf { cluster ->
                val rawMarginalSum = (1..cluster.size).sumOf { pos ->
                    when (pos) {
                        1 -> 1_600.0
                        2 -> 2_600.0
                        3 -> 3_200.0
                        4 -> 3_500.0
                        else -> 3_000.0
                    }
                }
                (rawMarginalSum * (futureScale / 4.0.coerceAtLeast(1.0)) * 2.2).roundToInt()
            }
        }

        // Option availability for remaining tile counts (strictly public board/hand deduction)
        val unseen = remainingUnseenTiles(state)

        // Extra strategic value when a player's lot touches an existing incomplete chain of theirs
        val allOwnedLots = boardLots.values.filter { it.ownerId == playerId }.map { it.lotId }.toSet()
        val realIncomplete = realBoardChains.filter { !it.complete }
        val chainExpansionOptionValue = if (futureFactor == 0) {
            0
        } else {
            val expansionYears = (futureFactor * difficulty.futureYearDiscount).coerceAtLeast(0.5)
            realIncomplete.sumOf { chain ->
                val biz = BusinessType.fromNameSafe(chain.businessType) ?: return@sumOf 0
                val remainingTilesOfType = (unseen[biz] ?: 0) +
                    state.players.sumOf { p -> p.shopHand.count { it == chain.businessType } }
                if (remainingTilesOfType <= 0) return@sumOf 0
                val jump = ChinatownEngine.payoutFor(biz, (chain.lotIds.size + 1).coerceAtMost(biz.maxSize)) -
                    chain.payout
                val adjVacant = chain.lotIds.flatMap { ChinatownBoardLayout.neighborsOf(it) }
                    .distinct()
                    .count { nId ->
                        val lot = boardLots[nId.toString()]
                        lot?.ownerId == playerId && lot.businessType == null
                    }
                val oneAwayMultiplier = if (biz.maxSize - chain.lotIds.size == 1) 0.55 else 0.32
                (adjVacant.coerceAtMost(biz.maxSize - chain.lotIds.size) * jump * oneAwayMultiplier * expansionYears)
                    .roundToInt()
            } + (allOwnedLots.count { lotId ->
                ChinatownBoardLayout.neighborsOf(lotId).count { it in allOwnedLots } >= 2
            } * 1_600 * futureFactor)
        }

        // Option value for leftover unplaced hand tiles (especially matching pairs or incomplete chain types)
        val builtAfterCounts = simChains.groupingBy { it.businessType }.eachCount()
        val handRemainder = shopHand.toMutableList()
        // Remove tiles used by simulated new placements
        boardLots.values.filter { it.ownerId == playerId && it.businessType == null }.forEach { orig ->
            val placed = simBoard[orig.lotId.toString()]?.businessType
            if (placed != null) handRemainder.remove(placed)
        }
        val remCounts = handRemainder.groupingBy { it }.eachCount()
        val handOptionValue = if (futureFactor == 0) {
            0
        } else {
            remCounts.entries.sumOf { (typeName, count) ->
                val biz = BusinessType.fromNameSafe(typeName) ?: return@sumOf 0
                val hasBoardAnchor = incompleteSimChains.any { it.businessType == typeName } ||
                    (builtAfterCounts[typeName] ?: 0) > 0
                val scarcity = ((unseen[biz] ?: 0).coerceAtMost(4)) * 350.0
                val baseTileVal = when {
                    hasBoardAnchor -> 4_200.0
                    count >= 2 -> 3_400.0
                    else -> 1_600.0
                }
                (count * (baseTileVal + scarcity) * (futureScale / 4.0.coerceAtLeast(1.0))).roundToInt()
            }
        }

        val lowCashPenalty = if (cash < 10_000 && yearsRemaining >= 3) -2_000 else 0
        return cash + chainIncomeValue + clusterOptionValue + chainExpansionOptionValue + handOptionValue + lowCashPenalty
    }

    /**
     * Groups [lotIds] into orthogonally connected components within their respective blocks.
     */
    fun connectedOwnedClusters(lotIds: Set<Int>): List<Set<Int>> {
        if (lotIds.isEmpty()) return emptyList()
        val visited = mutableSetOf<Int>()
        val result = mutableListOf<Set<Int>>()
        for (start in lotIds) {
            if (!visited.add(start)) continue
            val comp = mutableSetOf(start)
            val queue = ArrayDeque<Int>().apply { add(start) }
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                for (n in ChinatownBoardLayout.neighborsOf(curr)) {
                    if (n in lotIds && visited.add(n)) {
                        comp.add(n)
                        queue.add(n)
                    }
                }
            }
            result.add(comp)
        }
        return result
    }

    private fun adjacentOwnedVacantCount(
        boardLots: Map<String, LotState>,
        playerId: String,
        chainLots: Set<Int>,
    ): Int {
        return chainLots
            .flatMap { ChinatownBoardLayout.neighborsOf(it) }
            .distinct()
            .count { nId ->
                nId !in chainLots &&
                    boardLots[nId.toString()]?.let { it.ownerId == playerId && it.businessType == null } == true
            }
    }
}
