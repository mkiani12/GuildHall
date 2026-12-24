package com.example.games.catan.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.catan.model.CatanAction
import com.example.games.catan.model.CatanBuildingKind
import com.example.games.catan.model.CatanCosts
import com.example.games.catan.model.CatanDevCard
import com.example.games.catan.model.CatanDevCardReveal
import com.example.games.catan.model.CatanDevCardType
import com.example.games.catan.model.CatanEdgeRoad
import com.example.games.catan.model.CatanGameState
import com.example.games.catan.model.CatanHarbor
import com.example.games.catan.model.CatanHarborType
import com.example.games.catan.model.CatanHarvestEvent
import com.example.games.catan.model.CatanLogEntry
import com.example.games.catan.model.CatanPhase
import com.example.games.catan.model.CatanPlayerState
import com.example.games.catan.model.CatanResource
import com.example.games.catan.model.CatanRulesConfig
import com.example.games.catan.model.CatanSetupUndoPoint
import com.example.games.catan.model.CatanTerrain
import com.example.games.catan.model.CatanTradeOffer
import com.example.games.catan.model.CatanTradeResponseStatus
import com.example.games.catan.model.CatanVertexBuilding
import kotlin.random.Random

data class CatanSeatSpec(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorIndex: Int = 0,
    val isBot: Boolean = false,
)

data class CatanMaritimeOfferInfo(
    val resource: CatanResource,
    val rate: Int,
    val sourceHarbor: CatanHarbor?,
    val canAfford: Boolean,
) {
    val isSpecialtyPort: Boolean get() = rate == 2 && sourceHarbor?.type?.resource() == resource
    val isGenericPort: Boolean get() = rate == 3 && sourceHarbor?.type == CatanHarborType.GENERIC_3_1
    val isInlandBank: Boolean get() = rate >= 4 || sourceHarbor == null
}

data class CatanVertexPipInfo(
    val vertexId: Int,
    val totalPips: Int,
    val distinctResourceCount: Int,
    val hasGoldRiver: Boolean,
    val harborType: CatanHarborType?,
)

data class CatanRollYieldEntry(
    val rollNumber: Int,
    val pips: Int,
    val resources: Map<CatanResource, Int>,
    val goldPicks: Int,
    val blockedByRobber: Boolean,
)

data class CatanProductionForecast(
    val playerId: String,
    val byRoll: List<CatanRollYieldEntry>,
    val expectedPerRoll: Map<CatanResource, Float>,
    val expectedGoldPerRoll: Float,
    val totalPips: Int,
)

/**
 * Pure deterministic Catan Classic rules engine (3–4P classic 19-hex & 5–6P extended 30-hex island).
 */
object CatanEngine {

    const val BANK_MAX_PER_RESOURCE = 19
    const val EXTENDED_BANK_MAX_PER_RESOURCE = 24
    private const val MAX_LOG_ENTRIES = 60

    fun createMatch(
        seats: List<CatanSeatSpec>,
        rules: CatanRulesConfig = CatanRulesConfig(),
        matchId: String = "catan_${System.currentTimeMillis()}",
        seed: Long = System.currentTimeMillis(),
    ): CatanGameState {
        require(seats.size in 3..6) { "Catan Classic requires 3 to 6 players." }
        val extended5To6 = seats.size >= 5
        val normalizedRules = rules.copy(
            targetVictoryPoints = rules.targetVictoryPoints.coerceIn(8, 14),
        )
        val dedupedSeats = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Settler",
            updater = { seat, newName -> seat.copy(name = newName) },
        )

        val rng = Random(seed)
        val (hexes, harbors) = CatanBoardTopology.generateBoard(
            preset = normalizedRules.boardPreset,
            random = rng,
            extended5To6 = extended5To6,
            goldHexesEnabled = normalizedRules.goldHexesEnabled,
        )
        val desertHexId = hexes.firstOrNull { it.terrain == CatanTerrain.DESERT }?.hexId ?: (hexes.size / 2)
        val devDeck = buildDevDeck(rng, extended5To6)

        val players = dedupedSeats.mapIndexed { idx, seat ->
            CatanPlayerState(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId.coerceIn(0, 29),
                colorIndex = seat.colorIndex.coerceIn(0, 5).let {
                    if (seats.map { s -> s.colorIndex }.distinct().size == seats.size) it else idx
                },
                isBot = seat.isBot,
            )
        }

        val firstName = players.first().name
        val islandLabelEn = if (extended5To6) "Extended 30-hex island charted!" else "Island charted!"
        val islandLabelFa = if (extended5To6) "جزیره بزرگ ۳۰خانه‌ای نقشه‌برداری شد!" else "جزیره نقشه‌برداری شد!"
        val initLog = listOf(
            CatanLogEntry(
                seq = 1,
                turn = 1,
                messageEn = "$islandLabelEn $firstName places the first settlement.",
                messageFa = "$islandLabelFa $firstName اولین آبادی را بنا می‌کند.",
            ),
        )

        return CatanGameState(
            matchId = matchId,
            rules = normalizedRules,
            players = players,
            hexes = hexes,
            harbors = harbors,
            robberHexId = desertHexId,
            devDeck = devDeck,
            phase = CatanPhase.SETUP_SETTLEMENT_1,
            activePlayerIndex = 0,
            turnNumber = 1,
            revision = 0,
            log = initLog,
            rngSeed = rng.nextLong(),
        )
    }

    private fun buildDevDeck(random: Random, extended5To6: Boolean): List<CatanDevCardType> {
        val deck = mutableListOf<CatanDevCardType>()
        if (extended5To6) {
            repeat(20) { deck.add(CatanDevCardType.KNIGHT) }
            repeat(5) { deck.add(CatanDevCardType.VICTORY_POINT) }
            repeat(3) { deck.add(CatanDevCardType.ROAD_BUILDING) }
            repeat(3) { deck.add(CatanDevCardType.YEAR_OF_PLENTY) }
            repeat(3) { deck.add(CatanDevCardType.MONOPOLY) }
        } else {
            repeat(14) { deck.add(CatanDevCardType.KNIGHT) }
            repeat(5) { deck.add(CatanDevCardType.VICTORY_POINT) }
            repeat(2) { deck.add(CatanDevCardType.ROAD_BUILDING) }
            repeat(2) { deck.add(CatanDevCardType.YEAR_OF_PLENTY) }
            repeat(2) { deck.add(CatanDevCardType.MONOPOLY) }
        }
        return deck.shuffled(random)
    }

    // -------------------------------------------------------------------------
    // Legal Moves & Queries
    // -------------------------------------------------------------------------

    fun legalSetupSettlementVertices(state: CatanGameState): Set<Int> {
        val graph = CatanBoardTopology.forState(state)
        return graph.vertexSpecs
            .asSequence()
            .filter { v ->
                v.vertexId !in state.buildings &&
                    v.adjacentVertexIds.none { it in state.buildings }
            }
            .map { it.vertexId }
            .toSet()
    }

    fun legalSetupRoadEdges(state: CatanGameState): Set<Int> {
        val anchor = state.lastSetupSettlementVertexId ?: return emptySet()
        val graph = CatanBoardTopology.forState(state)
        return graph.vertexSpecs[anchor].incidentEdgeIds
            .filter { it !in state.roads }
            .toSet()
    }

    fun legalRoadEdges(state: CatanGameState, playerId: String): Set<Int> {
        val player = state.playerById(playerId) ?: return emptySet()
        if (player.roadsRemaining <= 0) return emptySet()
        val graph = CatanBoardTopology.forState(state)
        return graph.edgeSpecs
            .asSequence()
            .filter { edge ->
                edge.edgeId !in state.roads && isEdgeConnectedToNetwork(state, playerId, edge.edgeId, graph)
            }
            .map { it.edgeId }
            .toSet()
    }

    private fun isEdgeConnectedToNetwork(
        state: CatanGameState,
        playerId: String,
        edgeId: Int,
        graph: CatanTopologyGraph = CatanBoardTopology.forState(state),
    ): Boolean {
        val edge = graph.edgeSpecs[edgeId]
        return listOf(edge.vertexA, edge.vertexB).any { vid ->
            val building = state.buildings[vid]
            if (building != null) {
                building.ownerId == playerId
            } else {
                graph.vertexSpecs[vid].incidentEdgeIds.any { incEdge ->
                    incEdge != edgeId && state.roads[incEdge]?.ownerId == playerId
                }
            }
        }
    }

    fun legalSettlementVertices(state: CatanGameState, playerId: String): Set<Int> {
        val player = state.playerById(playerId) ?: return emptySet()
        if (player.settlementsRemaining <= 0) return emptySet()
        val graph = CatanBoardTopology.forState(state)
        return graph.vertexSpecs
            .asSequence()
            .filter { v ->
                v.vertexId !in state.buildings &&
                    v.adjacentVertexIds.none { it in state.buildings } &&
                    v.incidentEdgeIds.any { state.roads[it]?.ownerId == playerId }
            }
            .map { it.vertexId }
            .toSet()
    }

    fun legalCityVertices(state: CatanGameState, playerId: String): Set<Int> {
        val player = state.playerById(playerId) ?: return emptySet()
        if (player.citiesRemaining <= 0) return emptySet()
        return state.buildings.values
            .filter { it.ownerId == playerId && it.kind == CatanBuildingKind.SETTLEMENT }
            .map { it.vertexId }
            .toSet()
    }

    fun legalRobberHexIds(state: CatanGameState, moverId: String): Set<Int> {
        val candidates = state.hexes.map { it.hexId }.filter { it != state.robberHexId }
        if (!state.rules.friendlyRobber) return candidates.toSet()
        val friendlyCandidates = candidates.filter { hexId ->
            val adjacentOpponents = adjacentOpponentIds(state, hexId, moverId)
            adjacentOpponents.none { oppId -> state.visibleVictoryPoints(oppId) < 3 }
        }
        return if (friendlyCandidates.isNotEmpty()) friendlyCandidates.toSet() else candidates.toSet()
    }

    fun stealableVictimIds(state: CatanGameState, hexId: Int, thiefId: String): List<String> {
        return adjacentOpponentIds(state, hexId, thiefId).filter { oppId ->
            val opp = state.playerById(oppId) ?: return@filter false
            val hasCards = opp.totalResourceCount() > 0
            val friendlyOk = !state.rules.friendlyRobber || state.visibleVictoryPoints(oppId) >= 3
            hasCards && friendlyOk
        }
    }

    private fun adjacentOpponentIds(state: CatanGameState, hexId: Int, actorId: String): List<String> {
        val graph = CatanBoardTopology.forState(state)
        val vIds = graph.hexSpecs[hexId].vertexIds
        return vIds.mapNotNull { state.buildings[it]?.ownerId }
            .filter { it != actorId }
            .distinct()
    }

    fun unlockedHarborsForPlayer(state: CatanGameState, playerId: String): List<CatanHarbor> {
        val playerVertices = state.buildings.values
            .asSequence()
            .filter { it.ownerId == playerId }
            .map { it.vertexId }
            .toSet()
        return state.harbors.filter { it.vertexA in playerVertices || it.vertexB in playerVertices }
    }

    fun harborOwners(state: CatanGameState, harbor: CatanHarbor): List<CatanPlayerState> {
        val ownerIds = listOfNotNull(
            state.buildings[harbor.vertexA]?.ownerId,
            state.buildings[harbor.vertexB]?.ownerId,
        ).distinct()
        return ownerIds.mapNotNull { state.playerById(it) }
    }

    fun bestMaritimeOffer(
        state: CatanGameState,
        playerId: String,
        giveResource: CatanResource,
    ): CatanMaritimeOfferInfo {
        val ownedHarbors = unlockedHarborsForPlayer(state, playerId)
        val specialtyHarbor = ownedHarbors.firstOrNull { it.type.resource() == giveResource }
        val genericHarbor = ownedHarbors.firstOrNull { it.type == CatanHarborType.GENERIC_3_1 }
        val (rate, source) = when {
            specialtyHarbor != null -> 2 to specialtyHarbor
            genericHarbor != null -> 3 to genericHarbor
            else -> 4 to null
        }
        val have = state.playerById(playerId)?.resourceCount(giveResource) ?: 0
        return CatanMaritimeOfferInfo(
            resource = giveResource,
            rate = rate,
            sourceHarbor = source,
            canAfford = have >= rate,
        )
    }

    fun bestMaritimeRate(state: CatanGameState, playerId: String, giveResource: CatanResource): Int =
        bestMaritimeOffer(state, playerId, giveResource).rate

    fun canTradeAtHarbor(state: CatanGameState, playerId: String, harbor: CatanHarbor): Boolean {
        if (state.phase != CatanPhase.MAIN_TURN || state.activePlayer.id != playerId) return false
        val player = state.playerById(playerId) ?: return false
        val controlsHarbor = state.buildings[harbor.vertexA]?.ownerId == playerId ||
            state.buildings[harbor.vertexB]?.ownerId == playerId
        if (!controlsHarbor) return false
        val hasReceiveStock = CatanResource.entries.any { bankRemaining(state, it) > 0 }
        if (!hasReceiveStock) return false
        val specialty = harbor.type.resource()
        return if (specialty != null) {
            player.resourceCount(specialty) >= 2 &&
                CatanResource.entries.any { it != specialty && bankRemaining(state, it) > 0 }
        } else {
            CatanResource.entries.any { give ->
                player.resourceCount(give) >= 3 &&
                    CatanResource.entries.any { recv -> recv != give && bankRemaining(state, recv) > 0 }
            }
        }
    }

    fun bankMaxPerResource(state: CatanGameState): Int =
        if (state.players.size >= 5) EXTENDED_BANK_MAX_PER_RESOURCE else BANK_MAX_PER_RESOURCE

    fun bankRemaining(state: CatanGameState, resource: CatanResource): Int {
        state.publicBankRemaining?.get(resource)?.let { return it.coerceAtLeast(0) }
        val held = state.players.sumOf { it.resourceCount(resource) }
        return (bankMaxPerResource(state) - held).coerceAtLeast(0)
    }

    /** Harbor Master points: settlement on any harbor vertex = 1 pt, city = 2 pts. */
    fun harborMasterPointsForPlayer(state: CatanGameState, playerId: String): Int {
        val harborVertices = state.harbors.flatMap { listOf(it.vertexA, it.vertexB) }.toSet()
        return state.buildings.values
            .filter { it.ownerId == playerId && it.vertexId in harborVertices }
            .sumOf { if (it.kind == CatanBuildingKind.CITY) 2 else 1 }
    }

    /** Computes setup pip score, resource diversity, Gold River adjacency, and harbor badge for a vertex. */
    fun computeVertexPipInfo(state: CatanGameState, vertexId: Int): CatanVertexPipInfo {
        val graph = CatanBoardTopology.forState(state)
        val spec = graph.vertexSpecs.getOrNull(vertexId)
            ?: return CatanVertexPipInfo(vertexId, 0, 0, false, null)
        var pips = 0
        var hasGold = false
        val resources = mutableSetOf<CatanResource>()
        for (hid in spec.adjacentHexIds) {
            val hex = state.hexes.getOrNull(hid) ?: continue
            pips += CatanBoardTopology.pipWeight(hex.numberToken)
            if (hex.terrain == CatanTerrain.GOLD_RIVER) {
                hasGold = true
            } else {
                hex.terrain.produces()?.let { resources.add(it) }
            }
        }
        val harbor = state.harbors.firstOrNull { it.vertexA == vertexId || it.vertexB == vertexId }?.type
        return CatanVertexPipInfo(
            vertexId = vertexId,
            totalPips = pips,
            distinctResourceCount = resources.size + if (hasGold) 1 else 0,
            hasGoldRiver = hasGold,
            harborType = harbor,
        )
    }

    /** Computes per-roll (2..12) expected resource yields and total pip odds for a player's empire. */
    fun computeProductionForecast(state: CatanGameState, playerId: String): CatanProductionForecast {
        val graph = CatanBoardTopology.forState(state)
        val entries = mutableListOf<CatanRollYieldEntry>()
        val expectedMap = CatanResource.entries.associateWith { 0f }.toMutableMap()
        var expectedGold = 0f
        var totalPips = 0

        for (roll in 2..12) {
            if (roll == 7) continue
            val pips = CatanBoardTopology.pipWeight(roll)
            val prob = pips / 36f
            val resGains = mutableMapOf<CatanResource, Int>()
            var goldPicks = 0
            var blocked = false

            for (hex in state.hexes) {
                if (hex.numberToken != roll) continue
                val spec = graph.hexSpecs.getOrNull(hex.hexId) ?: continue
                var myYieldOnHex = 0
                for (vid in spec.vertexIds) {
                    val b = state.buildings[vid] ?: continue
                    if (b.ownerId == playerId) {
                        myYieldOnHex += if (b.kind == CatanBuildingKind.CITY) 2 else 1
                    }
                }
                if (myYieldOnHex <= 0) continue
                if (hex.hexId == state.robberHexId) {
                    blocked = true
                    continue
                }
                if (hex.terrain == CatanTerrain.GOLD_RIVER) {
                    goldPicks += myYieldOnHex
                    expectedGold += myYieldOnHex * prob
                    totalPips += pips * myYieldOnHex
                } else {
                    val res = hex.terrain.produces() ?: continue
                    resGains[res] = (resGains[res] ?: 0) + myYieldOnHex
                    expectedMap[res] = (expectedMap[res] ?: 0f) + myYieldOnHex * prob
                    totalPips += pips * myYieldOnHex
                }
            }

            entries.add(
                CatanRollYieldEntry(
                    rollNumber = roll,
                    pips = pips,
                    resources = resGains,
                    goldPicks = goldPicks,
                    blockedByRobber = blocked,
                ),
            )
        }
        return CatanProductionForecast(
            playerId = playerId,
            byRoll = entries,
            expectedPerRoll = expectedMap,
            expectedGoldPerRoll = expectedGold,
            totalPips = totalPips,
        )
    }

    fun canPlayDevCardType(state: CatanGameState, playerId: String, type: CatanDevCardType): Boolean {
        if (type == CatanDevCardType.VICTORY_POINT) return false
        if (state.activePlayer.id != playerId) return false
        if (state.devCardPlayedThisTurn) return false
        val phaseAllowed = when (type) {
            CatanDevCardType.KNIGHT -> state.phase == CatanPhase.PRE_ROLL || state.phase == CatanPhase.MAIN_TURN
            else -> state.phase == CatanPhase.MAIN_TURN
        }
        if (!phaseAllowed) return false
        val player = state.playerById(playerId) ?: return false
        return player.devCards.any { !it.played && it.type == type && it.boughtOnTurn < state.turnNumber }
    }

    fun requiredDiscardCount(player: CatanPlayerState): Int =
        if (player.totalResourceCount() > 7) player.totalResourceCount() / 2 else 0

    // -------------------------------------------------------------------------
    // Main State Reducer
    // -------------------------------------------------------------------------

    fun applyAction(state: CatanGameState, action: CatanAction): Result<CatanGameState> {
        if (state.phase == CatanPhase.GAME_OVER) {
            return Result.failure(IllegalStateException("Match is already finished."))
        }
        val liveState = if (state.publicBankRemaining != null) state.copy(publicBankRemaining = null) else state
        return when (action) {
            is CatanAction.PlaceSetupSettlement -> handleSetupSettlement(liveState, action)
            is CatanAction.PlaceSetupRoad -> handleSetupRoad(liveState, action)
            is CatanAction.UndoSetupSettlement -> handleUndoSetupSettlement(liveState, action)
            is CatanAction.RollDice -> handleRollDice(liveState, action)
            is CatanAction.ClaimGoldResources -> handleClaimGoldResources(liveState, action)
            is CatanAction.DiscardResources -> handleDiscardResources(liveState, action)
            is CatanAction.MoveRobber -> handleMoveRobber(liveState, action)
            is CatanAction.StealFromPlayer -> handleStealFromPlayer(liveState, action)
            is CatanAction.BuildRoad -> handleBuildRoad(liveState, action)
            is CatanAction.BuildSettlement -> handleBuildSettlement(liveState, action)
            is CatanAction.UpgradeCity -> handleUpgradeCity(liveState, action)
            is CatanAction.BuyDevCard -> handleBuyDevCard(liveState, action)
            is CatanAction.PlayKnight -> handlePlayKnight(liveState, action)
            is CatanAction.PlayRoadBuilding -> handlePlayRoadBuilding(liveState, action)
            is CatanAction.PlayYearOfPlenty -> handlePlayYearOfPlenty(liveState, action)
            is CatanAction.PlayMonopoly -> handlePlayMonopoly(liveState, action)
            is CatanAction.MaritimeTrade -> handleMaritimeTrade(liveState, action)
            is CatanAction.ProposeTrade -> handleProposeTrade(liveState, action)
            is CatanAction.RespondTrade -> handleRespondTrade(liveState, action)
            is CatanAction.FinalizeTrade -> handleFinalizeTrade(liveState, action)
            is CatanAction.CounterTrade -> handleCounterTrade(liveState, action)
            is CatanAction.CancelTrade -> handleCancelTrade(liveState, action)
            is CatanAction.EndTurn -> handleEndTurn(liveState, action)
        }
    }

    private fun handleSetupSettlement(
        state: CatanGameState,
        action: CatanAction.PlaceSetupSettlement,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.SETUP_SETTLEMENT_1 && state.phase != CatanPhase.SETUP_SETTLEMENT_2) {
            return Result.failure(IllegalStateException("Not in setup settlement phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (action.vertexId !in legalSetupSettlementVertices(state)) {
            return Result.failure(IllegalArgumentException("Invalid or too-close settlement vertex."))
        }

        val graph = CatanBoardTopology.forState(state)
        val player = state.activePlayer
        val nextBuildings = state.buildings + (
            action.vertexId to CatanVertexBuilding(action.vertexId, player.id, CatanBuildingKind.SETTLEMENT)
        )

        var updatedPlayer = player.copy(settlementsRemaining = (player.settlementsRemaining - 1).coerceAtLeast(0))
        val gained = mutableMapOf<CatanResource, Int>()
        if (state.phase == CatanPhase.SETUP_SETTLEMENT_2) {
            val adjHexIds = graph.vertexSpecs[action.vertexId].adjacentHexIds
            var goldBonus = 0
            for (hid in adjHexIds) {
                val hex = state.hexes[hid]
                if (hex.terrain == CatanTerrain.GOLD_RIVER) {
                    goldBonus++
                } else {
                    val res = hex.terrain.produces()
                    if (res != null) {
                        gained[res] = (gained[res] ?: 0) + 1
                    }
                }
            }
            // Gold River adjacent on 2nd setup settlement grants 1 bonus of the scarcest missing resource
            repeat(goldBonus) {
                val bestGoldRes = CatanResource.entries.minByOrNull { (gained[it] ?: 0) + updatedPlayer.resourceCount(it) }
                    ?: CatanResource.LUMBER
                gained[bestGoldRes] = (gained[bestGoldRes] ?: 0) + 1
            }
            if (gained.isNotEmpty()) {
                updatedPlayer = addResources(updatedPlayer, gained)
            }
        }

        val nextPhase = if (state.phase == CatanPhase.SETUP_SETTLEMENT_1) {
            CatanPhase.SETUP_ROAD_1
        } else {
            CatanPhase.SETUP_ROAD_2
        }

        val undoSnapshot = CatanSetupUndoPoint(
            actorId = player.id,
            vertexId = action.vertexId,
            restorePhase = state.phase,
            gainedResources = gained.toMap(),
        )

        val nextState = recomputeHarborMaster(
            state.copy(
                players = replacePlayer(state.players, updatedPlayer),
                buildings = nextBuildings,
                phase = nextPhase,
                lastSetupSettlementVertexId = action.vertexId,
                lastSetupSnapshot = undoSnapshot,
                revision = state.revision + 1,
            ),
        ).appendLog(
            en = if (gained.isEmpty()) "${player.name} founded a settlement."
            else "${player.name} founded a second settlement (+${gained.values.sum()} starting resources).",
            fa = if (gained.isEmpty()) "${player.name} یک آبادی بنا کرد."
            else "${player.name} دومین آبادی را بنا کرد (+${gained.values.sum()} منبع آغازین).",
        )
        return Result.success(nextState)
    }

    private fun handleUndoSetupSettlement(
        state: CatanGameState,
        action: CatanAction.UndoSetupSettlement,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.SETUP_ROAD_1 && state.phase != CatanPhase.SETUP_ROAD_2) {
            return Result.failure(IllegalStateException("Undo is only available right after placing a setup settlement."))
        }
        val snap = state.lastSetupSnapshot
            ?: return Result.failure(IllegalStateException("No setup placement available to undo."))
        if (state.activePlayer.id != action.actorId || snap.actorId != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's setup placement."))
        }
        val player = state.activePlayer
        val refundedResources = if (snap.gainedResources.isNotEmpty()) {
            spendResources(player, snap.gainedResources)
        } else {
            player
        }
        val restoredPlayer = refundedResources.copy(
            settlementsRemaining = (refundedResources.settlementsRemaining + 1).coerceAtMost(5),
        )
        val restoredState = recomputeHarborMaster(
            state.copy(
                players = replacePlayer(state.players, restoredPlayer),
                buildings = state.buildings - snap.vertexId,
                phase = snap.restorePhase,
                lastSetupSettlementVertexId = null,
                lastSetupSnapshot = null,
                revision = state.revision + 1,
            ),
        ).appendLog(
            en = "${player.name} undid their settlement placement.",
            fa = "${player.name} جایگذاری آبادی را بازگرداند.",
        )
        return Result.success(restoredState)
    }

    private fun handleSetupRoad(
        state: CatanGameState,
        action: CatanAction.PlaceSetupRoad,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.SETUP_ROAD_1 && state.phase != CatanPhase.SETUP_ROAD_2) {
            return Result.failure(IllegalStateException("Not in setup road phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (action.edgeId !in legalSetupRoadEdges(state)) {
            return Result.failure(IllegalArgumentException("Setup road must connect to your new settlement."))
        }

        val player = state.activePlayer
        val updatedPlayer = player.copy(roadsRemaining = (player.roadsRemaining - 1).coerceAtLeast(0))
        val nextRoads = state.roads + (action.edgeId to CatanEdgeRoad(action.edgeId, player.id))

        val (nextPhase, nextPlayerIdx) = when (state.phase) {
            CatanPhase.SETUP_ROAD_1 -> {
                if (state.activePlayerIndex < state.players.lastIndex) {
                    CatanPhase.SETUP_SETTLEMENT_1 to (state.activePlayerIndex + 1)
                } else {
                    CatanPhase.SETUP_SETTLEMENT_2 to state.activePlayerIndex
                }
            }
            CatanPhase.SETUP_ROAD_2 -> {
                if (state.activePlayerIndex > 0) {
                    CatanPhase.SETUP_SETTLEMENT_2 to (state.activePlayerIndex - 1)
                } else {
                    CatanPhase.PRE_ROLL to 0
                }
            }
            else -> state.phase to state.activePlayerIndex
        }

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            roads = nextRoads,
            phase = nextPhase,
            activePlayerIndex = nextPlayerIdx,
            lastSetupSettlementVertexId = null,
            lastSetupSnapshot = null,
            revision = state.revision + 1,
        ).appendLog(
            en = if (nextPhase == CatanPhase.PRE_ROLL) {
                "${player.name} completed setup. ${state.players[0].name} rolls first!"
            } else {
                "${player.name} laid a starting road."
            },
            fa = if (nextPhase == CatanPhase.PRE_ROLL) {
                "${player.name} چیدمان آغازین را کامل کرد. نوبت تاس ${state.players[0].name} است!"
            } else {
                "${player.name} یک جاده آغازین ساخت."
            },
        )
        return Result.success(nextState)
    }

    private fun handleRollDice(
        state: CatanGameState,
        action: CatanAction.RollDice,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.PRE_ROLL) {
            return Result.failure(IllegalStateException("Dice can only be rolled in PRE_ROLL phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }

        val rng = Random(state.rngSeed)
        val dieA = action.forcedDieA?.coerceIn(1, 6) ?: rng.nextInt(1, 7)
        val dieB = action.forcedDieB?.coerceIn(1, 6) ?: rng.nextInt(1, 7)
        val total = dieA + dieB
        val nextSeed = rng.nextLong()
        val roller = state.activePlayer

        val nextHistory = (state.diceRollHistory + total).takeLast(120)
        val graph = CatanBoardTopology.forState(state)

        if (total == 7) {
            val discarders = state.players
                .filter { it.totalResourceCount() > 7 }
                .map { it.id }
            val nextPhase = if (discarders.isNotEmpty()) CatanPhase.DISCARD_SEVEN else CatanPhase.MOVE_ROBBER
            val nextState = state.copy(
                phase = nextPhase,
                lastDice = dieA to dieB,
                diceRollHistory = nextHistory,
                pendingDiscardPlayerIds = discarders,
                pendingGoldPicks = emptyMap(),
                returnToPreRollAfterRobber = false,
                lastHarvest = CatanHarvestEvent(
                    seq = (state.lastHarvest?.seq ?: 0) + 1,
                    diceTotal = 7,
                    producingHexIds = emptyList(),
                    gainsByPlayer = emptyMap(),
                ),
                rngSeed = nextSeed,
                revision = state.revision + 1,
            ).appendLog(
                en = "${roller.name} rolled 7! The Robber stirs.",
                fa = "${roller.name} عدد ۷ آورد! راهزن به حرکت درمی‌آید.",
            )
            return Result.success(nextState)
        }

        // Harvest resources from all non-robber hexes matching total (including Gold River hexes!)
        val producingHexes = state.hexes.filter { it.numberToken == total && it.hexId != state.robberHexId }
        val owedByResource = mutableMapOf<CatanResource, MutableMap<String, Int>>()
        val goldOwedByPlayer = mutableMapOf<String, Int>()

        for (hex in producingHexes) {
            val vIds = graph.hexSpecs[hex.hexId].vertexIds
            if (hex.terrain == CatanTerrain.GOLD_RIVER) {
                for (vid in vIds) {
                    val building = state.buildings[vid] ?: continue
                    val yieldAmount = if (building.kind == CatanBuildingKind.CITY) 2 else 1
                    goldOwedByPlayer[building.ownerId] = (goldOwedByPlayer[building.ownerId] ?: 0) + yieldAmount
                }
                continue
            }
            val res = hex.terrain.produces() ?: continue
            for (vid in vIds) {
                val building = state.buildings[vid] ?: continue
                val yieldAmount = if (building.kind == CatanBuildingKind.CITY) 2 else 1
                val perPlayer = owedByResource.getOrPut(res) { mutableMapOf() }
                perPlayer[building.ownerId] = (perPlayer[building.ownerId] ?: 0) + yieldAmount
            }
        }

        val gainsByPlayer = mutableMapOf<String, MutableMap<CatanResource, Int>>()
        for ((res, playerMap) in owedByResource) {
            val available = bankRemaining(state, res)
            val totalDemand = playerMap.values.sum()
            if (totalDemand <= available) {
                for ((pid, amt) in playerMap) {
                    val pMap = gainsByPlayer.getOrPut(pid) { mutableMapOf() }
                    pMap[res] = (pMap[res] ?: 0) + amt
                }
            } else if (playerMap.size == 1 && available > 0) {
                val (pid, _) = playerMap.entries.first()
                val pMap = gainsByPlayer.getOrPut(pid) { mutableMapOf() }
                pMap[res] = (pMap[res] ?: 0) + available
            }
        }

        // Bots claim their Gold River picks immediately; human players get the interactive Gold Harvest picker!
        val pendingHumanGoldPicks = mutableMapOf<String, Int>()
        for ((pid, goldCount) in goldOwedByPlayer) {
            val p = state.playerById(pid) ?: continue
            if (p.effectiveBot()) {
                val pMap = gainsByPlayer.getOrPut(pid) { mutableMapOf() }
                repeat(goldCount) {
                    val bestRes = CatanResource.entries
                        .filter { bankRemaining(state, it) > (gainsByPlayer.values.sumOf { m -> m[it] ?: 0 }) }
                        .minByOrNull { p.resourceCount(it) + (pMap[it] ?: 0) }
                    if (bestRes != null) {
                        pMap[bestRes] = (pMap[bestRes] ?: 0) + 1
                    }
                }
            } else {
                pendingHumanGoldPicks[pid] = goldCount
            }
        }

        val updatedPlayers = state.players.map { p ->
            val gained = gainsByPlayer[p.id]
            if (gained != null && gained.isNotEmpty()) {
                addResources(p, gained, countHarvest = true)
            } else {
                p
            }
        }

        val totalCardsGiven = gainsByPlayer.values.sumOf { it.values.sum() }
        val nextPhase = if (pendingHumanGoldPicks.isNotEmpty()) CatanPhase.GOLD_HARVEST_CHOICE else CatanPhase.MAIN_TURN
        val nextState = state.copy(
            players = updatedPlayers,
            phase = nextPhase,
            lastDice = dieA to dieB,
            diceRollHistory = nextHistory,
            pendingGoldPicks = pendingHumanGoldPicks,
            lastHarvest = CatanHarvestEvent(
                seq = (state.lastHarvest?.seq ?: 0) + 1,
                diceTotal = total,
                producingHexIds = producingHexes.map { it.hexId },
                gainsByPlayer = gainsByPlayer.mapValues { it.value.toMap() },
            ),
            rngSeed = nextSeed,
            revision = state.revision + 1,
        ).appendLog(
            en = when {
                pendingHumanGoldPicks.isNotEmpty() -> "${roller.name} rolled $total ($dieA+$dieB) · Gold River glistens! Choose bonus resources."
                totalCardsGiven > 0 -> "${roller.name} rolled $total ($dieA+$dieB) · $totalCardsGiven resources harvested."
                else -> "${roller.name} rolled $total ($dieA+$dieB) · No harvest."
            },
            fa = when {
                pendingHumanGoldPicks.isNotEmpty() -> "${roller.name} عدد $total آورد ($dieA+$dieB) · رود طلا درخشید! منابع دلخواه را برگزینید."
                totalCardsGiven > 0 -> "${roller.name} عدد $total آورد ($dieA+$dieB) · $totalCardsGiven منبع برداشت شد."
                else -> "${roller.name} عدد $total آورد ($dieA+$dieB) · برداشتی نبود."
            },
        )
        return Result.success(nextState)
    }

    private fun handleClaimGoldResources(
        state: CatanGameState,
        action: CatanAction.ClaimGoldResources,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.GOLD_HARVEST_CHOICE) {
            return Result.failure(IllegalStateException("Not in Gold River harvest phase."))
        }
        val owed = state.pendingGoldPicks[action.actorId]
            ?: return Result.failure(IllegalStateException("Player has no pending Gold River picks."))
        val player = state.playerById(action.actorId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        val chosen = action.chosen.filterValues { it > 0 }
        val totalBankAvailable = CatanResource.entries.sumOf { bankRemaining(state, it) }
        val effectiveOwed = owed.coerceAtMost(totalBankAvailable)
        if (chosen.values.sum() != effectiveOwed) {
            return Result.failure(IllegalArgumentException("Must choose exactly $effectiveOwed resource(s)."))
        }
        for ((res, amt) in chosen) {
            val available = bankRemaining(state, res)
            if (amt > available) {
                return Result.failure(
                    IllegalArgumentException("Bank only has $available ${res.name} remaining."),
                )
            }
        }
        val granted = chosen
        val updatedPlayer = addResources(player, granted, countHarvest = true)
        val remaining = state.pendingGoldPicks - action.actorId
        val nextPhase = if (remaining.isEmpty()) CatanPhase.MAIN_TURN else CatanPhase.GOLD_HARVEST_CHOICE
        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            pendingGoldPicks = remaining,
            phase = nextPhase,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} panned ${granted.values.sum()} resource(s) from the Gold River!",
            fa = "${player.name} تعداد ${granted.values.sum()} منبع از رود طلا برداشت کرد!",
        )
        return Result.success(nextState)
    }

    private fun handleDiscardResources(
        state: CatanGameState,
        action: CatanAction.DiscardResources,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.DISCARD_SEVEN) {
            return Result.failure(IllegalStateException("Not in discard phase."))
        }
        if (action.actorId !in state.pendingDiscardPlayerIds) {
            return Result.failure(IllegalStateException("Player is not pending discard."))
        }
        val player = state.playerById(action.actorId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        val required = requiredDiscardCount(player)
        val totalDiscarded = action.discarded.values.sum()
        if (totalDiscarded != required) {
            return Result.failure(IllegalArgumentException("Must discard exactly $required cards."))
        }
        if (action.discarded.any { (res, amt) -> amt < 0 || player.resourceCount(res) < amt }) {
            return Result.failure(IllegalArgumentException("Insufficient resources to discard."))
        }

        val updatedPlayer = spendResources(player, action.discarded)
        val remaining = state.pendingDiscardPlayerIds.filterNot { it == action.actorId }
        val nextPhase = if (remaining.isEmpty()) CatanPhase.MOVE_ROBBER else CatanPhase.DISCARD_SEVEN

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            pendingDiscardPlayerIds = remaining,
            phase = nextPhase,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} discarded $required resources to the Robber.",
            fa = "${player.name} تعداد $required منبع به راهزن واگذار کرد.",
        )
        return Result.success(nextState)
    }

    private fun handleMoveRobber(
        state: CatanGameState,
        action: CatanAction.MoveRobber,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MOVE_ROBBER) {
            return Result.failure(IllegalStateException("Not in MOVE_ROBBER phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (action.hexId !in legalRobberHexIds(state, action.actorId)) {
            return Result.failure(IllegalArgumentException("Illegal robber destination hex."))
        }

        val victims = stealableVictimIds(state, action.hexId, action.actorId)
        val returnPhase = if (state.returnToPreRollAfterRobber) CatanPhase.PRE_ROLL else CatanPhase.MAIN_TURN

        // Auto-steal if exactly 1 victim? Keep explicit STEAL_CARD if >1, or auto-steal cleanly if 1?
        // Allowing explicit STEAL_CARD when >=1 lets UI show who gets robbed clearly, or if 0 proceed immediately!
        val nextState = if (victims.isEmpty()) {
            state.copy(
                robberHexId = action.hexId,
                phase = returnPhase,
                pendingStealVictimIds = emptyList(),
                returnToPreRollAfterRobber = false,
                revision = state.revision + 1,
            ).appendLog(
                en = "${state.activePlayer.name} moved the Robber.",
                fa = "${state.activePlayer.name} راهزن را جابه‌جا کرد.",
            )
        } else if (victims.size == 1) {
            val moved = state.copy(
                robberHexId = action.hexId,
                phase = CatanPhase.STEAL_CARD,
                pendingStealVictimIds = victims,
            )
            executeSteal(moved, action.actorId, victims.first())
        } else {
            state.copy(
                robberHexId = action.hexId,
                phase = CatanPhase.STEAL_CARD,
                pendingStealVictimIds = victims,
                revision = state.revision + 1,
            ).appendLog(
                en = "${state.activePlayer.name} moved the Robber — choose a rival to raid.",
                fa = "${state.activePlayer.name} راهزن را جابه‌جا کرد — رقیبی برای غارت انتخاب کنید.",
            )
        }
        return Result.success(nextState)
    }

    private fun handleStealFromPlayer(
        state: CatanGameState,
        action: CatanAction.StealFromPlayer,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.STEAL_CARD) {
            return Result.failure(IllegalStateException("Not in STEAL_CARD phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (action.victimId !in state.pendingStealVictimIds) {
            return Result.failure(IllegalArgumentException("Invalid steal target."))
        }
        return Result.success(executeSteal(state, action.actorId, action.victimId))
    }

    private fun executeSteal(state: CatanGameState, thiefId: String, victimId: String): CatanGameState {
        val thief = state.playerById(thiefId) ?: return state
        val victim = state.playerById(victimId) ?: return state
        val returnPhase = if (state.returnToPreRollAfterRobber) CatanPhase.PRE_ROLL else CatanPhase.MAIN_TURN

        val pool = mutableListOf<CatanResource>()
        for (res in CatanResource.entries) {
            repeat(victim.resourceCount(res)) { pool.add(res) }
        }
        if (pool.isEmpty()) {
            return state.copy(
                phase = returnPhase,
                pendingStealVictimIds = emptyList(),
                returnToPreRollAfterRobber = false,
                revision = state.revision + 1,
            )
        }
        val rng = Random(state.rngSeed)
        val stolen = pool[rng.nextInt(pool.size)]
        val updatedVictim = spendResources(victim, mapOf(stolen to 1))
        val updatedThief = addResources(thief, mapOf(stolen to 1))

        val nextPlayers = state.players.map {
            when (it.id) {
                thiefId -> updatedThief
                victimId -> updatedVictim
                else -> it
            }
        }
        return state.copy(
            players = nextPlayers,
            phase = returnPhase,
            pendingStealVictimIds = emptyList(),
            returnToPreRollAfterRobber = false,
            rngSeed = rng.nextLong(),
            revision = state.revision + 1,
        ).appendLog(
            en = "${thief.name} raided 1 resource from ${victim.name}.",
            fa = "${thief.name} یک منبع از ${victim.name} به غنیمت گرفت.",
        )
    }

    private fun handleBuildRoad(
        state: CatanGameState,
        action: CatanAction.BuildRoad,
    ): Result<CatanGameState> {
        val isFreeRoad = state.phase == CatanPhase.ROAD_BUILDING_FREE
        if (state.phase != CatanPhase.MAIN_TURN && !isFreeRoad) {
            return Result.failure(IllegalStateException("Cannot build roads in this phase."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        val player = state.activePlayer
        if (!isFreeRoad && !player.hasResources(CatanCosts.ROAD)) {
            return Result.failure(IllegalStateException("Insufficient resources for road."))
        }
        if (action.edgeId !in legalRoadEdges(state, player.id)) {
            return Result.failure(IllegalArgumentException("Illegal road placement."))
        }

        val updatedPlayer = (if (isFreeRoad) player else spendResources(player, CatanCosts.ROAD))
            .copy(roadsRemaining = (player.roadsRemaining - 1).coerceAtLeast(0))
        val nextRoads = state.roads + (action.edgeId to CatanEdgeRoad(action.edgeId, player.id))
        val nextFree = if (isFreeRoad) (state.freeRoadsRemaining - 1).coerceAtLeast(0) else 0

        val baseState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            roads = nextRoads,
            freeRoadsRemaining = nextFree,
            activeTrade = null,
            revision = state.revision + 1,
        )
        val hasMoreFreeMoves = isFreeRoad && nextFree > 0 && legalRoadEdges(baseState, player.id).isNotEmpty()
        val withPhase = baseState.copy(
            phase = if (hasMoreFreeMoves) CatanPhase.ROAD_BUILDING_FREE else CatanPhase.MAIN_TURN,
            freeRoadsRemaining = if (hasMoreFreeMoves) nextFree else 0,
        )
        val withAward = recomputeLongestRoad(withPhase).appendLog(
            en = "${player.name} built a road.",
            fa = "${player.name} یک جاده ساخت.",
        )
        return Result.success(checkVictory(withAward))
    }

    private fun handleBuildSettlement(
        state: CatanGameState,
        action: CatanAction.BuildSettlement,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Settlements can only be built in MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        val player = state.activePlayer
        if (!player.hasResources(CatanCosts.SETTLEMENT)) {
            return Result.failure(IllegalStateException("Insufficient resources for settlement."))
        }
        if (action.vertexId !in legalSettlementVertices(state, player.id)) {
            return Result.failure(IllegalArgumentException("Illegal settlement location."))
        }

        val updatedPlayer = spendResources(player, CatanCosts.SETTLEMENT)
            .copy(settlementsRemaining = (player.settlementsRemaining - 1).coerceAtLeast(0))
        val nextBuildings = state.buildings + (
            action.vertexId to CatanVertexBuilding(action.vertexId, player.id, CatanBuildingKind.SETTLEMENT)
        )

        // Placing a settlement can break an opponent's Longest Road & award Harbor Master!
        val withAward = recomputeHarborMaster(
            recomputeLongestRoad(
                state.copy(
                    players = replacePlayer(state.players, updatedPlayer),
                    buildings = nextBuildings,
                    activeTrade = null,
                    revision = state.revision + 1,
                ),
            ),
        ).appendLog(
            en = "${player.name} founded a new settlement (+1 VP).",
            fa = "${player.name} یک آبادی جدید بنا کرد (+۱ امتیاز).",
        )
        return Result.success(checkVictory(withAward))
    }

    private fun handleUpgradeCity(
        state: CatanGameState,
        action: CatanAction.UpgradeCity,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Cities can only be upgraded in MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        val player = state.activePlayer
        if (!player.hasResources(CatanCosts.CITY)) {
            return Result.failure(IllegalStateException("Insufficient resources for city."))
        }
        if (action.vertexId !in legalCityVertices(state, player.id)) {
            return Result.failure(IllegalArgumentException("Selected vertex is not your settlement."))
        }

        val updatedPlayer = spendResources(player, CatanCosts.CITY).copy(
            citiesRemaining = (player.citiesRemaining - 1).coerceAtLeast(0),
            settlementsRemaining = (player.settlementsRemaining + 1).coerceAtMost(5),
        )
        val nextBuildings = state.buildings + (
            action.vertexId to CatanVertexBuilding(action.vertexId, player.id, CatanBuildingKind.CITY)
        )

        val nextState = recomputeHarborMaster(
            state.copy(
                players = replacePlayer(state.players, updatedPlayer),
                buildings = nextBuildings,
                activeTrade = null,
                revision = state.revision + 1,
            ),
        ).appendLog(
            en = "${player.name} upgraded a settlement into a grand City (+2 VP total).",
            fa = "${player.name} آبادی خود را به شهر ارتقا داد (+۲ امتیاز).",
        )
        return Result.success(checkVictory(nextState))
    }

    private fun handleBuyDevCard(
        state: CatanGameState,
        action: CatanAction.BuyDevCard,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Development cards can only be bought in MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (state.devDeck.isEmpty()) {
            return Result.failure(IllegalStateException("Development deck is empty."))
        }
        val player = state.activePlayer
        if (!player.hasResources(CatanCosts.DEV_CARD)) {
            return Result.failure(IllegalStateException("Insufficient resources for Development Card."))
        }

        val drawnType = state.devDeck.first()
        val remainingDeck = state.devDeck.drop(1)
        val card = CatanDevCard(
            id = "dev_${state.turnNumber}_${state.revision}_${drawnType.name}",
            type = drawnType,
            boughtOnTurn = state.turnNumber,
            played = false,
        )
        val updatedPlayer = spendResources(player, CatanCosts.DEV_CARD).copy(
            devCards = player.devCards + card,
        )

        val reveal = CatanDevCardReveal(
            seq = (state.lastDevCardReveal?.seq ?: 0) + 1,
            playerId = player.id,
            cardType = drawnType,
            isPurchase = true,
            subtitleEn = if (drawnType == CatanDevCardType.VICTORY_POINT) {
                "Hidden +1 Victory Point added to your secret charter."
            } else {
                "May be played starting on your next turn."
            },
            subtitleFa = if (drawnType == CatanDevCardType.VICTORY_POINT) {
                "۱ امتیاز پیروزی مخفی به سند شما افزوده شد."
            } else {
                "از نوبت بعدی قابل بازی کردن است."
            },
        )

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            devDeck = remainingDeck,
            lastDevCardReveal = reveal,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} drew a Development Card.",
            fa = "${player.name} یک کارت پیشرفت خرید.",
        )
        return Result.success(checkVictory(nextState))
    }

    private fun handlePlayKnight(
        state: CatanGameState,
        action: CatanAction.PlayKnight,
    ): Result<CatanGameState> {
        if (!canPlayDevCardType(state, action.actorId, CatanDevCardType.KNIGHT)) {
            return Result.failure(IllegalStateException("Cannot play a Knight card right now."))
        }
        val player = state.activePlayer
        val cardIndex = player.devCards.indexOfFirst {
            !it.played && it.type == CatanDevCardType.KNIGHT && it.boughtOnTurn < state.turnNumber
        }
        val updatedCards = player.devCards.mapIndexed { idx, c -> if (idx == cardIndex) c.copy(played = true) else c }
        val newKnights = player.knightsPlayed + 1
        val updatedPlayer = player.copy(devCards = updatedCards, knightsPlayed = newKnights)

        val returnPreRoll = state.phase == CatanPhase.PRE_ROLL
        val (armyHolder, armyCount) = if (newKnights >= 3 && newKnights > state.largestArmyCount) {
            player.id to newKnights
        } else {
            state.largestArmyHolderId to state.largestArmyCount
        }

        val reveal = CatanDevCardReveal(
            seq = (state.lastDevCardReveal?.seq ?: 0) + 1,
            playerId = player.id,
            cardType = CatanDevCardType.KNIGHT,
            isPurchase = false,
            subtitleEn = "${player.name} mobilizes a Knight ($newKnights played) — move the Robber!",
            subtitleFa = "${player.name} یک شوالیه فرستاد ($newKnights بازی‌شده) — راهزن را جابه‌جا کنید!",
        )

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            phase = CatanPhase.MOVE_ROBBER,
            devCardPlayedThisTurn = true,
            returnToPreRollAfterRobber = returnPreRoll,
            largestArmyHolderId = armyHolder,
            largestArmyCount = armyCount,
            lastDevCardReveal = reveal,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = if (armyHolder == player.id && state.largestArmyHolderId != player.id) {
                "${player.name} played Knight #$newKnights and claimed Largest Army (+2 VP)!"
            } else {
                "${player.name} played a Knight ($newKnights total)."
            },
            fa = if (armyHolder == player.id && state.largestArmyHolderId != player.id) {
                "${player.name} شوالیه #$newKnights را بازی کرد و بزرگ‌ترین ارتش (+۲ امتیاز) را تصاحب کرد!"
            } else {
                "${player.name} یک شوالیه بازی کرد (مجموع $newKnights)."
            },
        )
        return Result.success(checkVictory(nextState))
    }

    private fun handlePlayRoadBuilding(
        state: CatanGameState,
        action: CatanAction.PlayRoadBuilding,
    ): Result<CatanGameState> {
        if (!canPlayDevCardType(state, action.actorId, CatanDevCardType.ROAD_BUILDING)) {
            return Result.failure(IllegalStateException("Cannot play Road Building right now."))
        }
        val player = state.activePlayer
        val cardIndex = player.devCards.indexOfFirst {
            !it.played && it.type == CatanDevCardType.ROAD_BUILDING && it.boughtOnTurn < state.turnNumber
        }
        val updatedCards = player.devCards.mapIndexed { idx, c -> if (idx == cardIndex) c.copy(played = true) else c }
        val updatedPlayer = player.copy(devCards = updatedCards)
        val freeCount = minOf(2, updatedPlayer.roadsRemaining)
        val legalEdges = legalRoadEdges(state, player.id)
        val actualPhase = if (freeCount > 0 && legalEdges.isNotEmpty()) CatanPhase.ROAD_BUILDING_FREE else CatanPhase.MAIN_TURN

        val reveal = CatanDevCardReveal(
            seq = (state.lastDevCardReveal?.seq ?: 0) + 1,
            playerId = player.id,
            cardType = CatanDevCardType.ROAD_BUILDING,
            isPurchase = false,
            subtitleEn = "Place up to $freeCount free roads directly on the island.",
            subtitleFa = "تا $freeCount جاده رایگان روی نقشه جزیره بسازید.",
        )

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            phase = actualPhase,
            freeRoadsRemaining = if (actualPhase == CatanPhase.ROAD_BUILDING_FREE) freeCount else 0,
            devCardPlayedThisTurn = true,
            lastDevCardReveal = reveal,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} played Road Building (2 free roads).",
            fa = "${player.name} کارت راه‌سازی بازی کرد (۲ جاده رایگان).",
        )
        return Result.success(nextState)
    }

    private fun handlePlayYearOfPlenty(
        state: CatanGameState,
        action: CatanAction.PlayYearOfPlenty,
    ): Result<CatanGameState> {
        if (!canPlayDevCardType(state, action.actorId, CatanDevCardType.YEAR_OF_PLENTY)) {
            return Result.failure(IllegalStateException("Cannot play Year of Plenty right now."))
        }
        val player = state.activePlayer
        val cardIndex = player.devCards.indexOfFirst {
            !it.played && it.type == CatanDevCardType.YEAR_OF_PLENTY && it.boughtOnTurn < state.turnNumber
        }
        val updatedCards = player.devCards.mapIndexed { idx, c -> if (idx == cardIndex) c.copy(played = true) else c }
        val requested = mutableMapOf<CatanResource, Int>()
        requested[action.resourceA] = (requested[action.resourceA] ?: 0) + 1
        requested[action.resourceB] = (requested[action.resourceB] ?: 0) + 1
        val granted = requested.mapValues { (res, amt) -> amt.coerceAtMost(bankRemaining(state, res)) }
        val updatedPlayer = addResources(player.copy(devCards = updatedCards), granted)

        val reveal = CatanDevCardReveal(
            seq = (state.lastDevCardReveal?.seq ?: 0) + 1,
            playerId = player.id,
            cardType = CatanDevCardType.YEAR_OF_PLENTY,
            isPurchase = false,
            subtitleEn = "${player.name} harvested 2 chosen resources from the bank.",
            subtitleFa = "${player.name} دو منبع دلخواه از بانک دریافت کرد.",
        )

        val nextState = state.copy(
            players = replacePlayer(state.players, updatedPlayer),
            devCardPlayedThisTurn = true,
            lastDevCardReveal = reveal,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} played Year of Plenty.",
            fa = "${player.name} کارت سال فراوانی بازی کرد.",
        )
        return Result.success(nextState)
    }

    private fun handlePlayMonopoly(
        state: CatanGameState,
        action: CatanAction.PlayMonopoly,
    ): Result<CatanGameState> {
        if (!canPlayDevCardType(state, action.actorId, CatanDevCardType.MONOPOLY)) {
            return Result.failure(IllegalStateException("Cannot play Monopoly right now."))
        }
        val player = state.activePlayer
        val cardIndex = player.devCards.indexOfFirst {
            !it.played && it.type == CatanDevCardType.MONOPOLY && it.boughtOnTurn < state.turnNumber
        }
        val updatedCards = player.devCards.mapIndexed { idx, c -> if (idx == cardIndex) c.copy(played = true) else c }

        var totalClaimed = 0
        val drainedPlayers = state.players.map { p ->
            if (p.id == player.id) {
                p.copy(devCards = updatedCards)
            } else {
                val count = p.resourceCount(action.resource)
                totalClaimed += count
                if (count > 0) spendResources(p, mapOf(action.resource to count)) else p
            }
        }
        val finalPlayers = drainedPlayers.map { p ->
            if (p.id == player.id && totalClaimed > 0) addResources(p, mapOf(action.resource to totalClaimed)) else p
        }

        val reveal = CatanDevCardReveal(
            seq = (state.lastDevCardReveal?.seq ?: 0) + 1,
            playerId = player.id,
            cardType = CatanDevCardType.MONOPOLY,
            isPurchase = false,
            subtitleEn = "${player.name} claimed $totalClaimed ${action.resource.name.lowercase()} from rivals!",
            subtitleFa = "${player.name} تعداد $totalClaimed منبع از رقبا مصادره کرد!",
        )

        val nextState = state.copy(
            players = finalPlayers,
            devCardPlayedThisTurn = true,
            lastDevCardReveal = reveal,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} played Monopoly and claimed $totalClaimed ${action.resource.name.lowercase()}.",
            fa = "${player.name} کارت انحصار بازی کرد و $totalClaimed منبع گرفت.",
        )
        return Result.success(nextState)
    }

    private fun handleMaritimeTrade(
        state: CatanGameState,
        action: CatanAction.MaritimeTrade,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Maritime trade only allowed in MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }
        if (action.giveResource == action.receiveResource) {
            return Result.failure(IllegalArgumentException("Must trade for a different resource."))
        }
        val player = state.activePlayer
        val offer = bestMaritimeOffer(state, player.id, action.giveResource)
        val rate = offer.rate
        if (player.resourceCount(action.giveResource) < rate) {
            return Result.failure(IllegalStateException("Need $rate ${action.giveResource.name} for this port rate."))
        }
        if (bankRemaining(state, action.receiveResource) <= 0) {
            return Result.failure(IllegalStateException("Bank is out of ${action.receiveResource.name}."))
        }

        val updated = addResources(
            spendResources(player, mapOf(action.giveResource to rate)),
            mapOf(action.receiveResource to 1),
        ).copy(tradesCompleted = player.tradesCompleted + 1)

        val portLabelEn = when {
            offer.isSpecialtyPort -> "${action.giveResource.name.lowercase()} 2:1 harbor"
            offer.isGenericPort -> "3:1 general harbor"
            else -> "4:1 maritime bank"
        }
        val portLabelFa = when {
            offer.isSpecialtyPort -> "بندر اختصاصی ۲:۱"
            offer.isGenericPort -> "بندر عمومی ۳:۱"
            else -> "بانک دریایی ۴:۱"
        }

        val nextState = state.copy(
            players = replacePlayer(state.players, updated),
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "${player.name} traded $rate ${action.giveResource.name.lowercase()} via $portLabelEn for ${action.receiveResource.name.lowercase()}.",
            fa = "${player.name} از طریق $portLabelFa با نرخ $rate:۱ مبادله کرد.",
        )
        return Result.success(nextState)
    }

    private fun handleProposeTrade(
        state: CatanGameState,
        action: CatanAction.ProposeTrade,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Trades can only be proposed during MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Only the active player may propose a trade."))
        }
        val offering = action.offering.filterValues { it > 0 }
        val requesting = action.requesting.filterValues { it > 0 }
        if (offering.isEmpty() || requesting.isEmpty()) {
            return Result.failure(IllegalArgumentException("Both sides of a trade must include at least 1 resource."))
        }
        val proposer = state.activePlayer
        if (!proposer.hasResources(offering)) {
            return Result.failure(IllegalStateException("Proposer lacks offered resources."))
        }

        val recipients = if (action.targetPlayerId != null) {
            listOf(action.targetPlayerId).filter { it != proposer.id && state.playerById(it) != null }
        } else {
            state.players.filter { it.id != proposer.id }.map { it.id }
        }
        if (recipients.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid trade partner."))
        }

        val offer = CatanTradeOffer(
            id = "trade_${state.turnNumber}_${state.revision}",
            proposerId = proposer.id,
            targetPlayerId = action.targetPlayerId,
            offering = offering,
            requesting = requesting,
            responses = recipients.associateWith { CatanTradeResponseStatus.PENDING },
        )

        return Result.success(
            state.copy(
                activeTrade = offer,
                revision = state.revision + 1,
            ).appendLog(
                en = "${proposer.name} proposed a harbor trade.",
                fa = "${proposer.name} پیشنهاد معامله داد.",
            ),
        )
    }

    private fun handleRespondTrade(
        state: CatanGameState,
        action: CatanAction.RespondTrade,
    ): Result<CatanGameState> {
        val trade = state.activeTrade ?: return Result.failure(IllegalStateException("No active trade."))
        if (trade.id != action.tradeId) return Result.failure(IllegalArgumentException("Trade ID mismatch."))
        if (action.actorId !in trade.responses) return Result.failure(IllegalArgumentException("Not a recipient."))

        val responder = state.playerById(action.actorId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        val accept = action.accept && responder.hasResources(trade.requesting)
        val nextResponses = trade.responses + (
            action.actorId to if (accept) CatanTradeResponseStatus.ACCEPTED else CatanTradeResponseStatus.DECLINED
        )

        // If this was a targeted 1-on-1 trade and accepted, finalize immediately!
        if (accept && trade.targetPlayerId == action.actorId) {
            return executeTradeSwap(state, trade, action.actorId)
        }

        // If everyone declined, clear the trade automatically
        val allDeclined = nextResponses.values.all { it == CatanTradeResponseStatus.DECLINED }
        return Result.success(
            state.copy(
                activeTrade = if (allDeclined) null else trade.copy(responses = nextResponses),
                revision = state.revision + 1,
            ),
        )
    }

    private fun handleFinalizeTrade(
        state: CatanGameState,
        action: CatanAction.FinalizeTrade,
    ): Result<CatanGameState> {
        val trade = state.activeTrade ?: return Result.failure(IllegalStateException("No active trade."))
        if (trade.id != action.tradeId || trade.proposerId != action.actorId) {
            return Result.failure(IllegalStateException("Only proposer can finalize this trade."))
        }
        if (trade.responses[action.partnerId] != CatanTradeResponseStatus.ACCEPTED) {
            return Result.failure(IllegalStateException("Partner has not accepted."))
        }
        return executeTradeSwap(state, trade, action.partnerId)
    }

    private fun executeTradeSwap(
        state: CatanGameState,
        trade: CatanTradeOffer,
        partnerId: String,
    ): Result<CatanGameState> {
        val proposer = state.playerById(trade.proposerId)
            ?: return Result.failure(IllegalStateException("Proposer missing."))
        val partner = state.playerById(partnerId)
            ?: return Result.failure(IllegalStateException("Partner missing."))
        if (!proposer.hasResources(trade.offering) || !partner.hasResources(trade.requesting)) {
            return Result.failure(IllegalStateException("Insufficient resources to complete trade."))
        }

        val updatedProposer = addResources(spendResources(proposer, trade.offering), trade.requesting)
            .copy(tradesCompleted = proposer.tradesCompleted + 1)
        val updatedPartner = addResources(spendResources(partner, trade.requesting), trade.offering)
            .copy(tradesCompleted = partner.tradesCompleted + 1)

        val nextPlayers = state.players.map {
            when (it.id) {
                proposer.id -> updatedProposer
                partner.id -> updatedPartner
                else -> it
            }
        }
        return Result.success(
            state.copy(
                players = nextPlayers,
                activeTrade = null,
                revision = state.revision + 1,
            ).appendLog(
                en = "${proposer.name} & ${partner.name} completed a trade.",
                fa = "${proposer.name} و ${partner.name} معامله را نهایی کردند.",
            ),
        )
    }

    private fun handleCounterTrade(
        state: CatanGameState,
        action: CatanAction.CounterTrade,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Counter-offers are only valid during MAIN_TURN."))
        }
        val orig = state.activeTrade ?: return Result.failure(IllegalStateException("No active trade to counter."))
        if (orig.id != action.tradeId) return Result.failure(IllegalArgumentException("Trade ID mismatch."))
        if (action.actorId !in orig.responses) {
            return Result.failure(IllegalStateException("Only a trade recipient may submit a counter-offer."))
        }
        val counterProposer = state.playerById(action.actorId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        val offering = action.offering.filterValues { it > 0 }
        val requesting = action.requesting.filterValues { it > 0 }
        if (offering.isEmpty() || requesting.isEmpty()) {
            return Result.failure(IllegalArgumentException("Both sides of a counter-offer must include at least 1 resource."))
        }
        if (!counterProposer.hasResources(offering)) {
            return Result.failure(IllegalStateException("Counter-proposer lacks offered resources."))
        }
        val targetId = orig.proposerId
        val targetName = state.playerById(targetId)?.name ?: targetId
        val counterOffer = CatanTradeOffer(
            id = "counter_${state.turnNumber}_${state.revision}",
            proposerId = counterProposer.id,
            targetPlayerId = targetId,
            offering = offering,
            requesting = requesting,
            responses = mapOf(targetId to CatanTradeResponseStatus.PENDING),
            isCounterOffer = true,
            counterToTradeId = orig.id,
        )
        return Result.success(
            state.copy(
                activeTrade = counterOffer,
                revision = state.revision + 1,
            ).appendLog(
                en = "${counterProposer.name} sent a counter-offer to $targetName.",
                fa = "${counterProposer.name} پیشنهاد متقابل به $targetName فرستاد.",
            ),
        )
    }

    private fun handleCancelTrade(
        state: CatanGameState,
        action: CatanAction.CancelTrade,
    ): Result<CatanGameState> {
        val trade = state.activeTrade ?: return Result.success(state)
        if (trade.proposerId != action.actorId && state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Only proposer or active player can cancel trade."))
        }
        return Result.success(state.copy(activeTrade = null, revision = state.revision + 1))
    }

    private fun handleEndTurn(
        state: CatanGameState,
        action: CatanAction.EndTurn,
    ): Result<CatanGameState> {
        if (state.phase != CatanPhase.MAIN_TURN) {
            return Result.failure(IllegalStateException("Can only end turn in MAIN_TURN."))
        }
        if (state.activePlayer.id != action.actorId) {
            return Result.failure(IllegalStateException("Not active player's turn."))
        }

        val nextIdx = (state.activePlayerIndex + 1) % state.players.size
        val nextTurn = state.turnNumber + 1
        val nextPlayer = state.players[nextIdx]

        val nextTurnState = state.copy(
            phase = CatanPhase.PRE_ROLL,
            activePlayerIndex = nextIdx,
            turnNumber = nextTurn,
            devCardPlayedThisTurn = false,
            returnToPreRollAfterRobber = false,
            freeRoadsRemaining = 0,
            activeTrade = null,
            revision = state.revision + 1,
        ).appendLog(
            en = "Turn $nextTurn · ${nextPlayer.name}'s turn to roll.",
            fa = "نوبت $nextTurn · نوبت تاس انداختن ${nextPlayer.name} است.",
        )
        return Result.success(checkVictory(nextTurnState))
    }

    // -------------------------------------------------------------------------
    // Longest Road DFS & Victory Computation
    // -------------------------------------------------------------------------

    fun longestRoadEdgeChainForPlayer(state: CatanGameState, playerId: String): List<Int> {
        val ownedEdges = state.roads.values.filter { it.ownerId == playerId }.map { it.edgeId }.toSet()
        if (ownedEdges.isEmpty()) return emptyList()
        val graph = CatanBoardTopology.forState(state)

        val incidentByVertex = mutableMapOf<Int, MutableList<Int>>()
        for (eid in ownedEdges) {
            val spec = graph.edgeSpecs[eid]
            incidentByVertex.getOrPut(spec.vertexA) { mutableListOf() }.add(eid)
            incidentByVertex.getOrPut(spec.vertexB) { mutableListOf() }.add(eid)
        }

        var bestPath = emptyList<Int>()
        val currentPath = mutableListOf<Int>()
        val visited = BooleanArray(graph.edgeSpecs.size)

        fun dfs(currentVertex: Int, depth: Int) {
            if (depth > bestPath.size) {
                bestPath = currentPath.toList()
            }
            if (depth > 0) {
                val building = state.buildings[currentVertex]
                if (building != null && building.ownerId != playerId) return
            }
            val nextEdges = incidentByVertex[currentVertex] ?: return
            for (eid in nextEdges) {
                if (!visited[eid]) {
                    visited[eid] = true
                    currentPath.add(eid)
                    val nextV = graph.otherVertex(eid, currentVertex)
                    dfs(nextV, depth + 1)
                    currentPath.removeAt(currentPath.lastIndex)
                    visited[eid] = false
                }
            }
        }

        for (startVertex in incidentByVertex.keys) {
            dfs(startVertex, 0)
        }
        return bestPath
    }

    fun longestRoadLengthForPlayer(state: CatanGameState, playerId: String): Int =
        longestRoadEdgeChainForPlayer(state, playerId).size

    private fun recomputeLongestRoad(state: CatanGameState): CatanGameState {
        val lengths = state.players.associate { it.id to longestRoadLengthForPlayer(state, it.id) }
        val maxLen = lengths.values.maxOrNull() ?: 0
        if (maxLen < 5) {
            return state.copy(longestRoadHolderId = null, longestRoadLength = 0)
        }

        val currentHolder = state.longestRoadHolderId
        val currentHolderLen = if (currentHolder != null) (lengths[currentHolder] ?: 0) else 0
        val leaders = lengths.filterValues { it == maxLen }.keys

        val newHolder: String? = when {
            currentHolder != null && currentHolderLen >= 5 && currentHolderLen == maxLen -> currentHolder
            leaders.size == 1 -> leaders.first()
            currentHolder != null && currentHolder in leaders -> currentHolder
            else -> null
        }

        val withUpdated = state.copy(
            longestRoadHolderId = newHolder,
            longestRoadLength = if (newHolder != null) maxLen else 0,
        )
        return if (newHolder != null && newHolder != currentHolder) {
            val holderName = state.playerById(newHolder)?.name ?: newHolder
            withUpdated.appendLog(
                en = "$holderName claimed Longest Road ($maxLen segments, +2 VP)!",
                fa = "$holderName طولانی‌ترین جاده ($maxLen قطعه، +۲ امتیاز) را تصاحب کرد!",
            )
        } else {
            withUpdated
        }
    }

    private fun recomputeHarborMaster(state: CatanGameState): CatanGameState {
        if (!state.rules.harborMasterEnabled) return state
        val points = state.players.associate { it.id to harborMasterPointsForPlayer(state, it.id) }
        val maxPts = points.values.maxOrNull() ?: 0
        if (maxPts < 3) {
            return state.copy(harborMasterHolderId = null, harborMasterPoints = 0)
        }
        val currentHolder = state.harborMasterHolderId
        val currentPts = if (currentHolder != null) (points[currentHolder] ?: 0) else 0
        val leaders = points.filterValues { it == maxPts }.keys

        val newHolder: String? = when {
            currentHolder != null && currentPts >= 3 && currentPts == maxPts -> currentHolder
            leaders.size == 1 -> leaders.first()
            currentHolder != null && currentHolder in leaders -> currentHolder
            else -> currentHolder?.takeIf { currentPts >= 3 }
        }
        val updated = state.copy(
            harborMasterHolderId = newHolder,
            harborMasterPoints = if (newHolder != null) (points[newHolder] ?: maxPts) else 0,
        )
        return if (newHolder != null && newHolder != currentHolder) {
            val holderName = state.playerById(newHolder)?.name ?: newHolder
            updated.appendLog(
                en = "$holderName claimed Harbor Master ($maxPts harbor pts, +2 VP)!",
                fa = "$holderName نشان استاد بنادر ($maxPts امتیاز بندر، +۲ امتیاز) را تصاحب کرد!",
            )
        } else {
            updated
        }
    }

    private fun checkVictory(state: CatanGameState): CatanGameState {
        val active = state.activePlayer
        val totalVp = state.totalVictoryPoints(active.id)
        if (totalVp >= state.rules.targetVictoryPoints) {
            return state.copy(
                phase = CatanPhase.GAME_OVER,
                winnerId = active.id,
                activeTrade = null,
            ).appendLog(
                en = "${active.name} reached $totalVp Victory Points and conquered Catan!",
                fa = "${active.name} به $totalVp امتیاز پیروزی رسید و فاتح کاتان شد!",
            )
        }
        return state
    }

    fun rankPlayers(state: CatanGameState): List<CatanPlayerState> =
        state.players.sortedWith(
            compareByDescending<CatanPlayerState> { it.id == state.winnerId }
                .thenByDescending { state.totalVictoryPoints(it.id) }
                .thenByDescending { state.buildings.values.count { b -> b.ownerId == it.id && b.kind == CatanBuildingKind.CITY } }
                .thenByDescending { longestRoadLengthForPlayer(state, it.id) }
                .thenByDescending { it.knightsPlayed }
                .thenByDescending { it.totalResourceCount() },
        )

    private fun addResources(
        player: CatanPlayerState,
        delta: Map<CatanResource, Int>,
        countHarvest: Boolean = false,
    ): CatanPlayerState {
        val next = player.resources.toMutableMap()
        val nextHarvested = player.harvestedByResource.toMutableMap()
        var addedTotal = 0
        for ((res, amt) in delta) {
            if (amt > 0) {
                next[res] = (next[res] ?: 0) + amt
                if (countHarvest) {
                    nextHarvested[res] = (nextHarvested[res] ?: 0) + amt
                }
                addedTotal += amt
            }
        }
        return player.copy(
            resources = next,
            totalCardsHarvested = if (countHarvest) player.totalCardsHarvested + addedTotal else player.totalCardsHarvested,
            harvestedByResource = if (countHarvest) nextHarvested else player.harvestedByResource,
        )
    }

    private fun spendResources(player: CatanPlayerState, cost: Map<CatanResource, Int>): CatanPlayerState {
        val next = player.resources.toMutableMap()
        for ((res, amt) in cost) {
            next[res] = ((next[res] ?: 0) - amt).coerceAtLeast(0)
        }
        return player.copy(resources = next)
    }

    private fun replacePlayer(players: List<CatanPlayerState>, updated: CatanPlayerState): List<CatanPlayerState> =
        players.map { if (it.id == updated.id) updated else it }

    private fun CatanGameState.appendLog(en: String, fa: String): CatanGameState {
        val nextSeq = (log.lastOrNull()?.seq ?: 0) + 1
        val entry = CatanLogEntry(seq = nextSeq, turn = turnNumber, messageEn = en, messageFa = fa)
        val trimmed = (log + entry).takeLast(MAX_LOG_ENTRIES)
        return copy(log = trimmed)
    }
}
