package com.example.games.chinatown.engine

import com.example.games.chinatown.model.BusinessChainSummary
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import com.example.games.chinatown.viewmodel.TradeDraft
import kotlin.math.abs

/**
 * Enriched business chain vision data rendered directly on the landscape Chinatown map:
 * - Orthogonal adjacent edges between tiles in the same chain (drawn as glowing chain connectors)
 * - Centroid anchor lot for positioning live income & progress badges ("3/3 · $50K")
 */
data class ChinatownChainVision(
    val summary: BusinessChainSummary,
    val businessType: BusinessType,
    val currentSize: Int,
    val maxSize: Int,
    val complete: Boolean,
    val payout: Int,
    val adjacentEdges: List<Pair<Int, Int>>,
    val anchorLotId: Int,
)

/**
 * Live projected outcome of placing the currently armed shop tile onto a specific vacant lot.
 */
data class BuildOpportunityVision(
    val lotId: Int,
    val businessType: BusinessType,
    val resultingSize: Int,
    val maxSize: Int,
    val completesChain: Boolean,
    val connectsExisting: Boolean,
    val incomeDelta: Int,
)

/**
 * Street-spanning visual arc connecting an offered plot to a requested plot during trade negotiation.
 */
data class TradeMapArc(
    val fromLotId: Int,
    val toLotId: Int,
    val isActiveDraft: Boolean,
)

/**
 * Per-block strategic telemetry for quick visual inspection.
 */
data class BlockControlVision(
    val blockId: Int,
    val dominantOwnerId: String?,
    val ownedLotsCount: Int,
    val totalLotsCount: Int,
    val completedChainsCount: Int,
    val totalBlockRevenue: Int,
)

/**
 * Complete pure-function snapshot of all live on-map game-state vision overlays for Chinatown 1965.
 */
data class ChinatownMapVisionState(
    val chains: List<ChinatownChainVision>,
    val completedLotIds: Set<Int>,
    val chainByLotId: Map<Int, ChinatownChainVision>,
    val buildOpportunities: Map<Int, BuildOpportunityVision>,
    val dealtSynergyLotIds: Set<Int>,
    val rivalSynergyLotIds: Set<Int>,
    val tradeGiveLotIds: Set<Int>,
    val tradeReceiveLotIds: Set<Int>,
    val pendingIncomingLotIds: Set<Int>,
    val pendingOutgoingLotIds: Set<Int>,
    val tradeArcs: List<TradeMapArc>,
    val blockControls: Map<Int, BlockControlVision>,
)

/**
 * Pure, deterministic evaluator computing live on-map intelligence for Chinatown's landscape board.
 * Keeps all strategic chain, build payout delta, adjacency synergy, and trade-arc math outside Canvas drawing.
 */
object ChinatownMapVision {

    fun evaluate(
        gameState: GameState,
        viewingPlayerId: String?,
        selectedShopToBuild: String?,
        tradeDraft: TradeDraft,
        isTradePanelActive: Boolean,
    ): ChinatownMapVisionState {
        val phase = gameState.phaseEnum()
        val viewer = viewingPlayerId?.let { gameState.playerById(it) }
        val rawChains = ChinatownEngine.computeAllBusinessChains(gameState.boardLots)

        val chainVisions = rawChains.mapNotNull { summary ->
            val biz = BusinessType.fromNameSafe(summary.businessType) ?: return@mapNotNull null
            val lotSet = summary.lotIds.toSet()
            val edges = mutableListOf<Pair<Int, Int>>()
            for (lotId in summary.lotIds) {
                for (neighborId in ChinatownBoardLayout.neighborsOf(lotId)) {
                    if (neighborId > lotId && neighborId in lotSet) {
                        edges.add(lotId to neighborId)
                    }
                }
            }
            val anchor = computeCentroidLotId(summary.lotIds)
            ChinatownChainVision(
                summary = summary,
                businessType = biz,
                currentSize = summary.lotIds.size,
                maxSize = biz.maxSize,
                complete = summary.complete,
                payout = summary.payout,
                adjacentEdges = edges,
                anchorLotId = anchor,
            )
        }

        val completedLotIds = chainVisions
            .filter { it.complete }
            .flatMap { it.summary.lotIds }
            .toSet()

        val chainByLotId = buildMap<Int, ChinatownChainVision> {
            chainVisions.forEach { cv ->
                cv.summary.lotIds.forEach { lotId -> put(lotId, cv) }
            }
        }

        // Phase 4 (BUILD): Calculate exact projected payout delta and chain completion for each legal vacant lot
        val buildOpportunities = if (
            phase == GamePhase.BUILD &&
            viewer != null &&
            !viewer.doneBuilding &&
            selectedShopToBuild != null
        ) {
            val biz = BusinessType.fromNameSafe(selectedShopToBuild)
            if (biz != null) {
                computeBuildOpportunities(gameState, viewer.id, biz, rawChains)
            } else {
                emptyMap()
            }
        } else {
            emptyMap()
        }

        // Phase 1 (DEAL_LOTS): Flag dealt candidate lots adjacent to player's owned lots or another dealt lot
        val dealtSynergyLotIds = if (
            phase == GamePhase.DEAL_LOTS &&
            viewer != null &&
            !viewer.lotSelectionDone
        ) {
            val ownedIds = ChinatownEngine.ownedLotsForPlayer(gameState, viewer.id).map { it.lotId }.toSet()
            val dealtSet = viewer.dealtLotIds.toSet()
            dealtSet.filter { lotId ->
                val neighbors = ChinatownBoardLayout.neighborsOf(lotId)
                neighbors.any { it in ownedIds || it in dealtSet }
            }.toSet()
        } else {
            emptySet()
        }

        // Rival Synergy: Rival-owned plots orthogonally adjacent to viewing player's owned plots or incomplete chains
        val rivalSynergyLotIds = if (viewer != null && (phase == GamePhase.TRADE || phase == GamePhase.BUILD)) {
            val myLotIds = ChinatownEngine.ownedLotsForPlayer(gameState, viewer.id).map { it.lotId }.toSet()
            buildSet {
                for (myLot in myLotIds) {
                    for (neighborId in ChinatownBoardLayout.neighborsOf(myLot)) {
                        val nLot = gameState.lot(neighborId)
                        if (nLot.ownerId != null && nLot.ownerId != viewer.id) {
                            add(neighborId)
                        }
                    }
                }
            }
        } else {
            emptySet()
        }

        // Active Trade Draft & Pending Trade Offer highlights + arcs
        val pendingOffers = if (phase == GamePhase.TRADE) {
            gameState.tradeOffers.filter { it.status == TradeStatus.PENDING.name }
        } else {
            emptyList()
        }
        val incomingOffers = if (viewer != null) pendingOffers.filter { it.toPlayerId == viewer.id } else emptyList()
        val outgoingOffers = if (viewer != null) pendingOffers.filter { it.fromPlayerId == viewer.id } else emptyList()

        val tradeGiveLots = if (phase == GamePhase.TRADE && isTradePanelActive) tradeDraft.offeredLots else emptySet()
        val tradeReceiveLots = if (phase == GamePhase.TRADE && isTradePanelActive) tradeDraft.requestedLots else emptySet()

        val pendingIncomingLots = incomingOffers.flatMap { it.offeredLots + it.requestedLots }.toSet()
        val pendingOutgoingLots = outgoingOffers.flatMap { it.offeredLots + it.requestedLots }.toSet()

        val tradeArcs = buildTradeArcs(
            tradeGiveLots = tradeGiveLots,
            tradeReceiveLots = tradeReceiveLots,
            incomingOffers = incomingOffers,
            outgoingOffers = outgoingOffers,
            isTradePanelActive = phase == GamePhase.TRADE && isTradePanelActive,
        )

        // Per-block control telemetry
        val blockControls = ChinatownBoardLayout.blocks.associate { block ->
            val blockLots = block.lotIds.map { gameState.lot(it) }
            val ownedLots = blockLots.filter { it.ownerId != null }
            val ownerCounts = ownedLots.groupingBy { it.ownerId!! }.eachCount()
            val topEntry = ownerCounts.maxByOrNull { it.value }
            val tied = topEntry != null && ownerCounts.values.count { it == topEntry.value } > 1
            val blockChains = chainVisions.filter { it.summary.blockId == block.blockId }
            block.blockId to BlockControlVision(
                blockId = block.blockId,
                dominantOwnerId = if (tied) null else topEntry?.key,
                ownedLotsCount = ownedLots.size,
                totalLotsCount = block.lotIds.size,
                completedChainsCount = blockChains.count { it.complete },
                totalBlockRevenue = blockChains.sumOf { it.payout },
            )
        }

        return ChinatownMapVisionState(
            chains = chainVisions,
            completedLotIds = completedLotIds,
            chainByLotId = chainByLotId,
            buildOpportunities = buildOpportunities,
            dealtSynergyLotIds = dealtSynergyLotIds,
            rivalSynergyLotIds = rivalSynergyLotIds,
            tradeGiveLotIds = tradeGiveLots,
            tradeReceiveLotIds = tradeReceiveLots,
            pendingIncomingLotIds = pendingIncomingLots,
            pendingOutgoingLotIds = pendingOutgoingLots,
            tradeArcs = tradeArcs,
            blockControls = blockControls,
        )
    }

    private fun computeBuildOpportunities(
        gameState: GameState,
        playerId: String,
        businessType: BusinessType,
        currentChains: List<BusinessChainSummary>,
    ): Map<Int, BuildOpportunityVision> {
        val baseIncome = currentChains
            .filter { it.ownerId == playerId }
            .sumOf { it.payout }

        val vacantOwnedLots = ChinatownEngine.ownedLotsForPlayer(gameState, playerId)
            .filter { it.businessType == null }

        return buildMap {
            for (lot in vacantOwnedLots) {
                val simulatedLots = gameState.boardLots.toMutableMap()
                simulatedLots[lot.lotId.toString()] = LotState(
                    lotId = lot.lotId,
                    ownerId = playerId,
                    businessType = businessType.name,
                )
                val cluster = ChinatownEngine.connectedClusterForLot(simulatedLots, lot.lotId)
                // Chinatown rule: cannot exceed businessType.maxSize
                if (cluster.size > businessType.maxSize) continue

                val newIncome = ChinatownEngine.computeAllBusinessChains(simulatedLots)
                    .filter { it.ownerId == playerId }
                    .sumOf { it.payout }
                val delta = (newIncome - baseIncome).coerceAtLeast(0)
                val connectsExisting = ChinatownBoardLayout.neighborsOf(lot.lotId).any { nId ->
                    val nLot = gameState.lot(nId)
                    nLot.ownerId == playerId && nLot.businessType == businessType.name
                }
                put(
                    lot.lotId,
                    BuildOpportunityVision(
                        lotId = lot.lotId,
                        businessType = businessType,
                        resultingSize = cluster.size,
                        maxSize = businessType.maxSize,
                        completesChain = cluster.size >= businessType.maxSize,
                        connectsExisting = connectsExisting,
                        incomeDelta = delta,
                    ),
                )
            }
        }
    }

    private fun buildTradeArcs(
        tradeGiveLots: Set<Int>,
        tradeReceiveLots: Set<Int>,
        incomingOffers: List<TradeOffer>,
        outgoingOffers: List<TradeOffer>,
        isTradePanelActive: Boolean,
    ): List<TradeMapArc> {
        val arcs = mutableListOf<TradeMapArc>()
        if (isTradePanelActive && tradeGiveLots.isNotEmpty() && tradeReceiveLots.isNotEmpty()) {
            val giveAnchor = computeCentroidLotId(tradeGiveLots.toList())
            val recvAnchor = computeCentroidLotId(tradeReceiveLots.toList())
            if (giveAnchor != recvAnchor) {
                arcs.add(TradeMapArc(giveAnchor, recvAnchor, isActiveDraft = true))
            }
        }
        // Subtle secondary arcs for pending offers involving lots on both sides
        (incomingOffers + outgoingOffers).take(3).forEach { offer ->
            if (offer.offeredLots.isNotEmpty() && offer.requestedLots.isNotEmpty()) {
                val fromAnchor = computeCentroidLotId(offer.offeredLots)
                val toAnchor = computeCentroidLotId(offer.requestedLots)
                if (fromAnchor != toAnchor && arcs.none { it.fromLotId == fromAnchor && it.toLotId == toAnchor }) {
                    arcs.add(TradeMapArc(fromAnchor, toAnchor, isActiveDraft = false))
                }
            }
        }
        return arcs
    }

    private fun computeCentroidLotId(lotIds: List<Int>): Int {
        if (lotIds.size <= 1) return lotIds.firstOrNull() ?: 1
        val specs = lotIds.mapNotNull { ChinatownBoardLayout.lotById[it] }
        if (specs.isEmpty()) return lotIds.first()
        val avgCol = specs.map { it.gridCol.toFloat() }.average().toFloat()
        val avgRow = specs.map { it.gridRow.toFloat() }.average().toFloat()
        return specs.minByOrNull { spec ->
            abs(spec.gridCol - avgCol) + abs(spec.gridRow - avgRow)
        }?.lotId ?: lotIds.first()
    }
}
