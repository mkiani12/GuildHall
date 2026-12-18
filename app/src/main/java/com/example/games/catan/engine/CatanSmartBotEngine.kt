package com.example.games.catan.engine

import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanBotDifficulty
import com.example.games.catan.model.CatanCosts
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanTradeResponseStatus
import kotlin.random.Random

/**
 * Deterministic tactical Catan Smart Bot supporting CASUAL, BALANCED, and RUTHLESS difficulties.
 * Evaluates vertex pip yields + resource diversity, harbor synergy, robber targeting of leaders,
 * maritime conversions, live trade evaluation, development card tactics, and road expansion.
 */
object CatanSmartBotEngine {

    fun nextAction(state: CatanGameState): CatanAction? {
        if (state.phase == CatanPhase.GAME_OVER) return null

        // 1. Check if any bot needs to discard on a rolled 7
        if (state.phase == CatanPhase.DISCARD_SEVEN) {
            val botId = state.pendingDiscardPlayerIds.firstOrNull { id ->
                state.playerById(id)?.effectiveBot() == true
            } ?: return null
            val bot = state.playerById(botId) ?: return null
            return CatanAction.DiscardResources(botId, chooseDiscardMap(bot))
        }

        // 2. Check if any bot has a pending response to an active player trade
        val trade = state.activeTrade
        if (trade != null) {
            val pendingBotId = trade.responses.entries.firstOrNull { (pid, status) ->
                status == CatanTradeResponseStatus.PENDING && state.playerById(pid)?.effectiveBot() == true
            }?.key
            if (pendingBotId != null) {
                val bot = state.playerById(pendingBotId) ?: return null
                val accept = evaluateIncomingTrade(state, bot, trade.offering, trade.requesting)
                return CatanAction.RespondTrade(
                    actorId = pendingBotId,
                    tradeId = trade.id,
                    accept = accept,
                )
            }
            // If proposer is a bot and someone accepted, finalize!
            if (state.playerById(trade.proposerId)?.effectiveBot() == true) {
                val acceptedPartner = trade.responses.entries.firstOrNull { it.value == CatanTradeResponseStatus.ACCEPTED }?.key
                return if (acceptedPartner != null) {
                    CatanAction.FinalizeTrade(trade.proposerId, trade.id, acceptedPartner)
                } else if (trade.responses.values.none { it == CatanTradeResponseStatus.PENDING }) {
                    CatanAction.CancelTrade(trade.proposerId)
                } else {
                    null
                }
            }
        }

        // 3. Active player's turn
        val active = state.activePlayer
        if (!active.effectiveBot()) return null
        val diff = state.rules.botDifficulty
        val rng = Random(state.rngSeed xor (state.revision.toLong() * 31L + 7L))

        return when (state.phase) {
            CatanPhase.SETUP_SETTLEMENT_1, CatanPhase.SETUP_SETTLEMENT_2 -> {
                val legal = CatanEngine.legalSetupSettlementVertices(state)
                if (legal.isEmpty()) return null
                val chosen = chooseBestSettlementVertex(state, active, legal, isSetup = true, diff = diff, rng = rng)
                CatanAction.PlaceSetupSettlement(active.id, chosen)
            }
            CatanPhase.SETUP_ROAD_1, CatanPhase.SETUP_ROAD_2 -> {
                val legal = CatanEngine.legalSetupRoadEdges(state)
                if (legal.isEmpty()) return null
                val chosen = chooseBestRoadEdge(state, active, legal)
                CatanAction.PlaceSetupRoad(active.id, chosen)
            }
            CatanPhase.PRE_ROLL -> {
                // Play Knight before rolling if Robber is blocking one of our hexes (on BALANCED/RUTHLESS)
                val robberBlocksMe = CatanBoardTopology.hexSpecs[state.robberHexId].vertexIds.any {
                    state.buildings[it]?.ownerId == active.id
                }
                if (diff != CatanBotDifficulty.CASUAL &&
                    robberBlocksMe &&
                    CatanEngine.canPlayDevCardType(state, active.id, CatanDevCardType.KNIGHT)
                ) {
                    CatanAction.PlayKnight(active.id)
                } else {
                    CatanAction.RollDice(active.id)
                }
            }
            CatanPhase.MOVE_ROBBER -> {
                val legal = CatanEngine.legalRobberHexIds(state, active.id)
                if (legal.isEmpty()) return null
                CatanAction.MoveRobber(active.id, chooseBestRobberHex(state, active, legal, diff))
            }
            CatanPhase.STEAL_CARD -> {
                val bestVictim = state.pendingStealVictimIds
                    .maxByOrNull { vid ->
                        state.visibleVictoryPoints(vid) * 10 + (state.playerById(vid)?.totalResourceCount() ?: 0)
                    } ?: return null
                CatanAction.StealFromPlayer(active.id, bestVictim)
            }
            CatanPhase.ROAD_BUILDING_FREE -> {
                val legal = CatanEngine.legalRoadEdges(state, active.id)
                if (legal.isEmpty()) return CatanAction.EndTurn(active.id)
                CatanAction.BuildRoad(active.id, chooseBestRoadEdge(state, active, legal))
            }
            CatanPhase.MAIN_TURN -> chooseMainTurnAction(state, active, diff, rng)
            else -> null
        }
    }

    private fun chooseMainTurnAction(
        state: CatanGameState,
        bot: CatanPlayerState,
        diff: CatanBotDifficulty,
        rng: Random,
    ): CatanAction {
        // 1. Upgrade to City (+1 VP & double harvest)
        if (bot.hasResources(CatanCosts.CITY)) {
            val citySpots = CatanEngine.legalCityVertices(state, bot.id)
            if (citySpots.isNotEmpty()) {
                val best = citySpots.maxByOrNull { vertexPipScore(state, it) } ?: citySpots.first()
                return CatanAction.UpgradeCity(bot.id, best)
            }
        }

        // 2. Build Settlement (+1 VP)
        if (bot.hasResources(CatanCosts.SETTLEMENT)) {
            val settleSpots = CatanEngine.legalSettlementVertices(state, bot.id)
            if (settleSpots.isNotEmpty()) {
                val best = chooseBestSettlementVertex(state, bot, settleSpots, isSetup = false, diff = diff, rng = rng)
                return CatanAction.BuildSettlement(bot.id, best)
            }
        }

        // 3. Play helpful Development Card (Knight, Road Building, Year of Plenty, Monopoly)
        if (!state.devCardPlayedThisTurn) {
            if (CatanEngine.canPlayDevCardType(state, bot.id, CatanDevCardType.ROAD_BUILDING) &&
                CatanEngine.legalRoadEdges(state, bot.id).isNotEmpty()
            ) {
                return CatanAction.PlayRoadBuilding(bot.id)
            }
            if (CatanEngine.canPlayDevCardType(state, bot.id, CatanDevCardType.YEAR_OF_PLENTY)) {
                val needed = mostNeededResources(state, bot)
                return CatanAction.PlayYearOfPlenty(bot.id, needed.first, needed.second)
            }
            if (CatanEngine.canPlayDevCardType(state, bot.id, CatanDevCardType.MONOPOLY)) {
                val bestRes = CatanResource.entries.maxByOrNull { res ->
                    state.players.filter { it.id != bot.id }.sumOf { it.resourceCount(res) }
                } ?: CatanResource.ORE
                val totalAvailable = state.players.filter { it.id != bot.id }.sumOf { it.resourceCount(bestRes) }
                if (totalAvailable >= 2) {
                    return CatanAction.PlayMonopoly(bot.id, bestRes)
                }
            }
            if (CatanEngine.canPlayDevCardType(state, bot.id, CatanDevCardType.KNIGHT)) {
                val worthPlaying = bot.knightsPlayed >= 2 || diff == CatanBotDifficulty.RUTHLESS ||
                    CatanBoardTopology.hexSpecs[state.robberHexId].vertexIds.any { state.buildings[it]?.ownerId == bot.id }
                if (worthPlaying) {
                    return CatanAction.PlayKnight(bot.id)
                }
            }
        }

        // 4. Build Road if we need expansion for settlements or Longest Road
        if (bot.hasResources(CatanCosts.ROAD)) {
            val legalRoads = CatanEngine.legalRoadEdges(state, bot.id)
            val currentSettleSpots = CatanEngine.legalSettlementVertices(state, bot.id)
            val currentRoadLen = CatanEngine.longestRoadLengthForPlayer(state, bot.id)
            val chasingLongest = currentRoadLen >= 3 && state.longestRoadHolderId != bot.id
            val needSpace = currentSettleSpots.isEmpty() && bot.settlementsRemaining > 0
            if (legalRoads.isNotEmpty() && (needSpace || chasingLongest || bot.totalResourceCount() >= 6)) {
                return CatanAction.BuildRoad(bot.id, chooseBestRoadEdge(state, bot, legalRoads))
            }
        }

        // 5. Buy Development Card when affordable
        if (bot.hasResources(CatanCosts.DEV_CARD) && state.devDeck.isNotEmpty()) {
            return CatanAction.BuyDevCard(bot.id)
        }

        // 6. Maritime/Harbor trade if we have excess of one resource and are 1 card shy of a build or >7 cards
        val maritime = chooseMaritimeTrade(state, bot)
        if (maritime != null) return maritime

        return CatanAction.EndTurn(bot.id)
    }

    private fun chooseMaritimeTrade(state: CatanGameState, bot: CatanPlayerState): CatanAction.MaritimeTrade? {
        val targetNeed = nextTargetMissingResource(state, bot)
        val candidates = CatanResource.entries.filter { give ->
            val rate = CatanEngine.bestMaritimeRate(state, bot.id, give)
            bot.resourceCount(give) >= rate
        }
        if (candidates.isEmpty()) return null

        val give = candidates.maxByOrNull { bot.resourceCount(it) - CatanEngine.bestMaritimeRate(state, bot.id, it) }
            ?: return null
        val receive = targetNeed?.takeIf { it != give && CatanEngine.bankRemaining(state, it) > 0 }
            ?: CatanResource.entries
                .filter { it != give && CatanEngine.bankRemaining(state, it) > 0 }
                .minByOrNull { bot.resourceCount(it) }
            ?: return null

        // Trade if we either want a specific missing piece OR are over 7 cards (risking robber discard)
        if (targetNeed != null || bot.totalResourceCount() > 7) {
            return CatanAction.MaritimeTrade(bot.id, give, receive)
        }
        return null
    }

    private fun nextTargetMissingResource(state: CatanGameState, bot: CatanPlayerState): CatanResource? {
        val goals = buildList {
            if (CatanEngine.legalCityVertices(state, bot.id).isNotEmpty()) add(CatanCosts.CITY)
            if (CatanEngine.legalSettlementVertices(state, bot.id).isNotEmpty()) add(CatanCosts.SETTLEMENT)
            if (state.devDeck.isNotEmpty()) add(CatanCosts.DEV_CARD)
            if (CatanEngine.legalRoadEdges(state, bot.id).isNotEmpty()) add(CatanCosts.ROAD)
        }
        for (cost in goals) {
            val missing = cost.entries.filter { (res, req) -> bot.resourceCount(res) < req }
            if (missing.size == 1 && (missing.first().value - bot.resourceCount(missing.first().key)) == 1) {
                return missing.first().key
            }
        }
        return null
    }

    private fun mostNeededResources(state: CatanGameState, bot: CatanPlayerState): Pair<CatanResource, CatanResource> {
        val ranked = CatanResource.entries.sortedBy { bot.resourceCount(it) }
        val first = nextTargetMissingResource(state, bot) ?: ranked.first()
        val second = ranked.firstOrNull { it != first } ?: ranked.first()
        return first to second
    }

    private fun evaluateIncomingTrade(
        state: CatanGameState,
        bot: CatanPlayerState,
        proposerOffers: Map<CatanResource, Int>,
        proposerRequests: Map<CatanResource, Int>,
    ): Boolean {
        if (!bot.hasResources(proposerRequests)) return false
        val offerCount = proposerOffers.values.sum()
        val requestCount = proposerRequests.values.sum()
        if (offerCount <= 0 || requestCount <= 0) return false

        // Do not hand an obvious win to the leader on BALANCED/RUTHLESS
        val leaderVp = state.visibleVictoryPoints(state.activePlayer.id)
        if (state.rules.botDifficulty == CatanBotDifficulty.RUTHLESS && leaderVp >= state.rules.targetVictoryPoints - 1) {
            return offerCount >= requestCount + 2
        }

        val neededRes = nextTargetMissingResource(state, bot)
        val receivesNeeded = neededRes != null && (proposerOffers[neededRes] ?: 0) > 0
        val givesNeeded = neededRes != null && (proposerRequests[neededRes] ?: 0) > 0

        return when (state.rules.botDifficulty) {
            CatanBotDifficulty.CASUAL -> offerCount >= requestCount && !givesNeeded
            CatanBotDifficulty.BALANCED -> (offerCount > requestCount) || (offerCount == requestCount && receivesNeeded && !givesNeeded)
            CatanBotDifficulty.RUTHLESS -> (offerCount >= requestCount + 1 && !givesNeeded) || (offerCount == requestCount && receivesNeeded && !givesNeeded)
        }
    }

    private fun chooseDiscardMap(bot: CatanPlayerState): Map<CatanResource, Int> {
        var toDrop = CatanEngine.requiredDiscardCount(bot)
        val remaining = bot.resources.toMutableMap()
        val dropped = mutableMapOf<CatanResource, Int>()
        while (toDrop > 0) {
            // Drop from largest stack first to preserve diversity
            val res = CatanResource.entries.maxByOrNull { remaining[it] ?: 0 } ?: break
            val cur = remaining[res] ?: 0
            if (cur <= 0) break
            remaining[res] = cur - 1
            dropped[res] = (dropped[res] ?: 0) + 1
            toDrop--
        }
        return dropped
    }

    private fun chooseBestSettlementVertex(
        state: CatanGameState,
        bot: CatanPlayerState,
        candidates: Set<Int>,
        isSetup: Boolean,
        diff: CatanBotDifficulty,
        rng: Random,
    ): Int {
        val ownedResources = state.buildings.values
            .filter { it.ownerId == bot.id }
            .flatMap { CatanBoardTopology.vertexSpecs[it.vertexId].adjacentHexIds }
            .mapNotNull { state.hexes[it].terrain.produces() }
            .toSet()

        val scored = candidates.map { vid ->
            val spec = CatanBoardTopology.vertexSpecs[vid]
            var score = vertexPipScore(state, vid) * 10
            val types = spec.adjacentHexIds.mapNotNull { state.hexes[it].terrain.produces() }.toSet()
            score += types.size * 7
            val newTypes = types - ownedResources
            score += newTypes.size * (if (isSetup) 9 else 5)
            // Bonus for harbor access
            val hasHarbor = state.harbors.any { it.vertexA == vid || it.vertexB == vid }
            if (hasHarbor) score += 6
            vid to score
        }.sortedByDescending { it.second }

        return if (diff == CatanBotDifficulty.CASUAL && scored.size > 2) {
            scored[rng.nextInt(minOf(3, scored.size))].first
        } else {
            scored.first().first
        }
    }

    private fun chooseBestRoadEdge(
        state: CatanGameState,
        bot: CatanPlayerState,
        candidates: Set<Int>,
    ): Int {
        return candidates.maxByOrNull { eid ->
            val edge = CatanBoardTopology.edgeSpecs[eid]
            var score = 0
            for (vid in listOf(edge.vertexA, edge.vertexB)) {
                val vSpec = CatanBoardTopology.vertexSpecs[vid]
                val openForSettle = vid !in state.buildings && vSpec.adjacentVertexIds.none { it in state.buildings }
                if (openForSettle) {
                    score += vertexPipScore(state, vid) * 5 + 15
                }
                if (state.harbors.any { it.vertexA == vid || it.vertexB == vid } && vid !in state.buildings) {
                    score += 8
                }
            }
            score
        } ?: candidates.first()
    }

    private fun chooseBestRobberHex(
        state: CatanGameState,
        bot: CatanPlayerState,
        candidates: Set<Int>,
        diff: CatanBotDifficulty,
    ): Int {
        return candidates.maxByOrNull { hid ->
            val hex = state.hexes[hid]
            val pips = CatanBoardTopology.pipWeight(hex.numberToken)
            val vertices = CatanBoardTopology.hexSpecs[hid].vertexIds
            var myWeight = 0
            var rivalWeight = 0
            for (vid in vertices) {
                val b = state.buildings[vid] ?: continue
                val mult = if (b.kind.name == "CITY") 2 else 1
                if (b.ownerId == bot.id) {
                    myWeight += mult * 25
                } else {
                    val vp = state.visibleVictoryPoints(b.ownerId)
                    rivalWeight += mult * (if (diff == CatanBotDifficulty.CASUAL) 10 else (8 + vp * 3))
                }
            }
            rivalWeight * pips - myWeight * pips
        } ?: candidates.first()
    }

    private fun vertexPipScore(state: CatanGameState, vertexId: Int): Int {
        return CatanBoardTopology.vertexSpecs[vertexId].adjacentHexIds.sumOf { hid ->
            CatanBoardTopology.pipWeight(state.hexes[hid].numberToken)
        }
    }
}
