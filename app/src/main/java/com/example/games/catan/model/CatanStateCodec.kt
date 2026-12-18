package com.example.games.catan.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi codec for Catan Classic local auto-save, Nearby P2P sync, and Firestore transport.
 * Uses string-keyed wire DTOs so Moshi round-trips Int maps, sealed actions, and dice pairs deterministically.
 */
object CatanStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateWireAdapter = moshi.adapter(CatanGameStateWire::class.java)
    private val actionWireAdapter = moshi.adapter(CatanActionWire::class.java)

    private data class CatanGameStateWire(
        val matchId: String,
        val rules: CatanRulesConfig = CatanRulesConfig(),
        val players: List<CatanPlayerState>,
        val hexes: List<CatanHexTile>,
        val harbors: List<CatanHarbor>,
        val buildings: Map<String, CatanVertexBuilding> = emptyMap(),
        val roads: Map<String, CatanEdgeRoad> = emptyMap(),
        val robberHexId: Int = 0,
        val devDeck: List<CatanDevCardType> = emptyList(),
        val phase: CatanPhase = CatanPhase.SETUP_SETTLEMENT_1,
        val activePlayerIndex: Int = 0,
        val turnNumber: Int = 1,
        val revision: Int = 0,
        val lastDieA: Int? = null,
        val lastDieB: Int? = null,
        val lastSetupSettlementVertexId: Int? = null,
        val devCardPlayedThisTurn: Boolean = false,
        val returnToPreRollAfterRobber: Boolean = false,
        val freeRoadsRemaining: Int = 0,
        val pendingDiscardPlayerIds: List<String> = emptyList(),
        val pendingStealVictimIds: List<String> = emptyList(),
        val longestRoadHolderId: String? = null,
        val longestRoadLength: Int = 0,
        val largestArmyHolderId: String? = null,
        val largestArmyCount: Int = 0,
        val activeTrade: CatanTradeOffer? = null,
        val lastHarvest: CatanHarvestEvent? = null,
        val lastDevCardReveal: CatanDevCardReveal? = null,
        val winnerId: String? = null,
        val log: List<CatanLogEntry> = emptyList(),
        val rngSeed: Long = 1L,
    )

    private data class CatanActionWire(
        val kind: String,
        val actorId: String,
        val vertexId: Int? = null,
        val edgeId: Int? = null,
        val hexId: Int? = null,
        val forcedDieA: Int? = null,
        val forcedDieB: Int? = null,
        val victimId: String? = null,
        val targetPlayerId: String? = null,
        val tradeId: String? = null,
        val partnerId: String? = null,
        val accept: Boolean? = null,
        val resourceA: CatanResource? = null,
        val resourceB: CatanResource? = null,
        val offering: Map<CatanResource, Int>? = null,
        val requesting: Map<CatanResource, Int>? = null,
    )

    fun encodeState(state: CatanGameState): String {
        val wire = CatanGameStateWire(
            matchId = state.matchId,
            rules = state.rules,
            players = state.players,
            hexes = state.hexes,
            harbors = state.harbors,
            buildings = state.buildings.mapKeys { it.key.toString() },
            roads = state.roads.mapKeys { it.key.toString() },
            robberHexId = state.robberHexId,
            devDeck = state.devDeck,
            phase = state.phase,
            activePlayerIndex = state.activePlayerIndex,
            turnNumber = state.turnNumber,
            revision = state.revision,
            lastDieA = state.lastDice?.first,
            lastDieB = state.lastDice?.second,
            lastSetupSettlementVertexId = state.lastSetupSettlementVertexId,
            devCardPlayedThisTurn = state.devCardPlayedThisTurn,
            returnToPreRollAfterRobber = state.returnToPreRollAfterRobber,
            freeRoadsRemaining = state.freeRoadsRemaining,
            pendingDiscardPlayerIds = state.pendingDiscardPlayerIds,
            pendingStealVictimIds = state.pendingStealVictimIds,
            longestRoadHolderId = state.longestRoadHolderId,
            longestRoadLength = state.longestRoadLength,
            largestArmyHolderId = state.largestArmyHolderId,
            largestArmyCount = state.largestArmyCount,
            activeTrade = state.activeTrade,
            lastHarvest = state.lastHarvest,
            lastDevCardReveal = state.lastDevCardReveal,
            winnerId = state.winnerId,
            log = state.log,
            rngSeed = state.rngSeed,
        )
        return stateWireAdapter.toJson(wire)
    }

    fun decodeState(raw: String?): CatanGameState? {
        if (raw.isNullOrBlank()) return null
        val wire = runCatching { stateWireAdapter.fromJson(raw) }.getOrNull() ?: return null
        val dice = if (wire.lastDieA != null && wire.lastDieB != null) {
            wire.lastDieA to wire.lastDieB
        } else {
            null
        }
        return CatanGameState(
            matchId = wire.matchId,
            rules = wire.rules,
            players = wire.players,
            hexes = wire.hexes,
            harbors = wire.harbors,
            buildings = wire.buildings.mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }.toMap(),
            roads = wire.roads.mapNotNull { (k, v) -> k.toIntOrNull()?.let { it to v } }.toMap(),
            robberHexId = wire.robberHexId,
            devDeck = wire.devDeck,
            phase = wire.phase,
            activePlayerIndex = wire.activePlayerIndex,
            turnNumber = wire.turnNumber,
            revision = wire.revision,
            lastDice = dice,
            lastSetupSettlementVertexId = wire.lastSetupSettlementVertexId,
            devCardPlayedThisTurn = wire.devCardPlayedThisTurn,
            returnToPreRollAfterRobber = wire.returnToPreRollAfterRobber,
            freeRoadsRemaining = wire.freeRoadsRemaining,
            pendingDiscardPlayerIds = wire.pendingDiscardPlayerIds,
            pendingStealVictimIds = wire.pendingStealVictimIds,
            longestRoadHolderId = wire.longestRoadHolderId,
            longestRoadLength = wire.longestRoadLength,
            largestArmyHolderId = wire.largestArmyHolderId,
            largestArmyCount = wire.largestArmyCount,
            activeTrade = wire.activeTrade,
            lastHarvest = wire.lastHarvest,
            lastDevCardReveal = wire.lastDevCardReveal,
            winnerId = wire.winnerId,
            log = wire.log,
            rngSeed = wire.rngSeed,
        )
    }

    fun encodeAction(action: CatanAction): String {
        val wire = when (action) {
            is CatanAction.PlaceSetupSettlement -> CatanActionWire("PLACE_SETUP_SETTLEMENT", action.actorId, vertexId = action.vertexId)
            is CatanAction.PlaceSetupRoad -> CatanActionWire("PLACE_SETUP_ROAD", action.actorId, edgeId = action.edgeId)
            is CatanAction.RollDice -> CatanActionWire("ROLL_DICE", action.actorId, forcedDieA = action.forcedDieA, forcedDieB = action.forcedDieB)
            is CatanAction.DiscardResources -> CatanActionWire("DISCARD_RESOURCES", action.actorId, offering = action.discarded)
            is CatanAction.MoveRobber -> CatanActionWire("MOVE_ROBBER", action.actorId, hexId = action.hexId)
            is CatanAction.StealFromPlayer -> CatanActionWire("STEAL_FROM_PLAYER", action.actorId, victimId = action.victimId)
            is CatanAction.BuildRoad -> CatanActionWire("BUILD_ROAD", action.actorId, edgeId = action.edgeId)
            is CatanAction.BuildSettlement -> CatanActionWire("BUILD_SETTLEMENT", action.actorId, vertexId = action.vertexId)
            is CatanAction.UpgradeCity -> CatanActionWire("UPGRADE_CITY", action.actorId, vertexId = action.vertexId)
            is CatanAction.BuyDevCard -> CatanActionWire("BUY_DEV_CARD", action.actorId)
            is CatanAction.PlayKnight -> CatanActionWire("PLAY_KNIGHT", action.actorId)
            is CatanAction.PlayRoadBuilding -> CatanActionWire("PLAY_ROAD_BUILDING", action.actorId)
            is CatanAction.PlayYearOfPlenty -> CatanActionWire("PLAY_YEAR_OF_PLENTY", action.actorId, resourceA = action.resourceA, resourceB = action.resourceB)
            is CatanAction.PlayMonopoly -> CatanActionWire("PLAY_MONOPOLY", action.actorId, resourceA = action.resource)
            is CatanAction.MaritimeTrade -> CatanActionWire("MARITIME_TRADE", action.actorId, resourceA = action.giveResource, resourceB = action.receiveResource)
            is CatanAction.ProposeTrade -> CatanActionWire("PROPOSE_TRADE", action.actorId, targetPlayerId = action.targetPlayerId, offering = action.offering, requesting = action.requesting)
            is CatanAction.RespondTrade -> CatanActionWire("RESPOND_TRADE", action.actorId, tradeId = action.tradeId, accept = action.accept)
            is CatanAction.FinalizeTrade -> CatanActionWire("FINALIZE_TRADE", action.actorId, tradeId = action.tradeId, partnerId = action.partnerId)
            is CatanAction.CancelTrade -> CatanActionWire("CANCEL_TRADE", action.actorId)
            is CatanAction.EndTurn -> CatanActionWire("END_TURN", action.actorId)
        }
        return actionWireAdapter.toJson(wire)
    }

    fun decodeAction(raw: String?): CatanAction? {
        if (raw.isNullOrBlank()) return null
        val w = runCatching { actionWireAdapter.fromJson(raw) }.getOrNull() ?: return null
        return when (w.kind) {
            "PLACE_SETUP_SETTLEMENT" -> w.vertexId?.let { CatanAction.PlaceSetupSettlement(w.actorId, it) }
            "PLACE_SETUP_ROAD" -> w.edgeId?.let { CatanAction.PlaceSetupRoad(w.actorId, it) }
            "ROLL_DICE" -> CatanAction.RollDice(w.actorId, w.forcedDieA, w.forcedDieB)
            "DISCARD_RESOURCES" -> CatanAction.DiscardResources(w.actorId, w.offering.orEmpty())
            "MOVE_ROBBER" -> w.hexId?.let { CatanAction.MoveRobber(w.actorId, it) }
            "STEAL_FROM_PLAYER" -> w.victimId?.let { CatanAction.StealFromPlayer(w.actorId, it) }
            "BUILD_ROAD" -> w.edgeId?.let { CatanAction.BuildRoad(w.actorId, it) }
            "BUILD_SETTLEMENT" -> w.vertexId?.let { CatanAction.BuildSettlement(w.actorId, it) }
            "UPGRADE_CITY" -> w.vertexId?.let { CatanAction.UpgradeCity(w.actorId, it) }
            "BUY_DEV_CARD" -> CatanAction.BuyDevCard(w.actorId)
            "PLAY_KNIGHT" -> CatanAction.PlayKnight(w.actorId)
            "PLAY_ROAD_BUILDING" -> CatanAction.PlayRoadBuilding(w.actorId)
            "PLAY_YEAR_OF_PLENTY" -> if (w.resourceA != null && w.resourceB != null) {
                CatanAction.PlayYearOfPlenty(w.actorId, w.resourceA, w.resourceB)
            } else null
            "PLAY_MONOPOLY" -> w.resourceA?.let { CatanAction.PlayMonopoly(w.actorId, it) }
            "MARITIME_TRADE" -> if (w.resourceA != null && w.resourceB != null) {
                CatanAction.MaritimeTrade(w.actorId, w.resourceA, w.resourceB)
            } else null
            "PROPOSE_TRADE" -> CatanAction.ProposeTrade(
                actorId = w.actorId,
                targetPlayerId = w.targetPlayerId,
                offering = w.offering.orEmpty(),
                requesting = w.requesting.orEmpty(),
            )
            "RESPOND_TRADE" -> if (w.tradeId != null && w.accept != null) {
                CatanAction.RespondTrade(w.actorId, w.tradeId, w.accept)
            } else null
            "FINALIZE_TRADE" -> if (w.tradeId != null && w.partnerId != null) {
                CatanAction.FinalizeTrade(w.actorId, w.tradeId, w.partnerId)
            } else null
            "CANCEL_TRADE" -> CatanAction.CancelTrade(w.actorId)
            "END_TURN" -> CatanAction.EndTurn(w.actorId)
            else -> null
        }
    }

    fun toFirestoreBoardState(state: CatanGameState): Map<String, Any> = mapOf(
        "engine" to "catan_classic",
        "version" to 1,
        "stateJson" to encodeState(state),
    )

    fun fromFirestoreBoardState(boardState: Map<String, Any?>?): CatanGameState? {
        val raw = boardState?.get("stateJson") as? String ?: return null
        return decodeState(raw)
    }
}
