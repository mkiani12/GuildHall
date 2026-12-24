package com.example.games.catan.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON serializer/deserializer for Catan Classic states & actions.
 * Used for Pass-and-Play auto-save, Nearby P2P JSON sync, and Firestore online rooms.
 */
object CatanStateCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateWireAdapter = moshi.adapter(CatanGameStateWire::class.java)
    private val actionWireAdapter = moshi.adapter(CatanActionWire::class.java)

    fun encodeState(state: CatanGameState): String {
        return stateWireAdapter.toJson(state.toWire())
    }

    fun decodeState(json: String): CatanGameState? {
        if (json.isBlank()) return null
        return runCatching { stateWireAdapter.fromJson(json)?.toDomain() }.getOrNull()
    }

    fun encodeRedactedState(state: CatanGameState, viewerPlayerId: String?): String {
        val isGameOver = state.phase == CatanPhase.GAME_OVER
        val unredacted = state.copy(publicBankRemaining = null)
        val publicBank = CatanResource.entries.associateWith { res ->
            com.example.games.catan.engine.CatanEngine.bankRemaining(unredacted, res)
        }
        val redacted = state.copy(
            devDeck = List(state.devDeck.size) { CatanDevCardType.KNIGHT },
            rngSeed = 0L,
            publicBankRemaining = publicBank,
            lastDevCardReveal = state.lastDevCardReveal?.takeIf { reveal ->
                isGameOver || !reveal.isPurchase || (viewerPlayerId != null && reveal.playerId == viewerPlayerId)
            },
            players = state.players.map { p ->
                val canSee = isGameOver || (viewerPlayerId != null && p.id == viewerPlayerId)
                if (canSee) {
                    p
                } else {
                    val hiddenTotal = p.totalResourceCount()
                    p.copy(
                        resources = CatanResource.entries.associateWith { res ->
                            if (res == CatanResource.LUMBER) hiddenTotal else 0
                        },
                        devCards = p.devCards.mapIndexed { idx, card ->
                            if (card.played) {
                                card
                            } else {
                                CatanDevCard(
                                    id = "HIDDEN_${p.id}_$idx",
                                    type = CatanDevCardType.KNIGHT,
                                    boughtOnTurn = card.boughtOnTurn,
                                    played = false,
                                )
                            }
                        },
                    )
                }
            },
        )
        return encodeState(redacted)
    }

    fun toFirestoreBoardState(state: CatanGameState): Map<String, Any> = buildMap {
        put("engine", "CATAN_V1")
        put("revision", state.revision)
        put("phase", state.phase.name)
        put("turnNumber", state.turnNumber)
        state.winnerId?.let { put("winnerId", it) }
        put("stateJson", encodeRedactedState(state, viewerPlayerId = null))
        put("publicRedacted", true)
    }

    fun encodePrivateSeatPayloads(
        state: CatanGameState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            val json = if (uid == hostUid) {
                encodeState(state)
            } else {
                encodeRedactedState(state, viewerPlayerId = uid)
            }
            buildMap {
                put("engine", "CATAN_V1")
                put("revision", state.revision)
                put("phase", state.phase.name)
                put("turnNumber", state.turnNumber)
                state.winnerId?.let { put("winnerId", it) }
                put("stateJson", json)
            }
        }

    fun fromFirestoreBoardState(rawBoardState: Map<String, Any?>?): CatanGameState? {
        val stateJson = rawBoardState?.get("stateJson") as? String ?: return null
        return decodeState(stateJson)
    }

    fun encodeAction(action: CatanAction): String {
        val wire = when (action) {
            is CatanAction.PlaceSetupSettlement -> CatanActionWire("PLACE_SETUP_SETTLEMENT", action.actorId, vertexId = action.vertexId)
            is CatanAction.PlaceSetupRoad -> CatanActionWire("PLACE_SETUP_ROAD", action.actorId, edgeId = action.edgeId)
            is CatanAction.UndoSetupSettlement -> CatanActionWire("UNDO_SETUP_SETTLEMENT", action.actorId)
            is CatanAction.RollDice -> CatanActionWire("ROLL_DICE", action.actorId, dieA = action.forcedDieA, dieB = action.forcedDieB)
            is CatanAction.ClaimGoldResources -> CatanActionWire("CLAIM_GOLD_RESOURCES", action.actorId, mapA = encodeResMap(action.chosen))
            is CatanAction.DiscardResources -> CatanActionWire("DISCARD_RESOURCES", action.actorId, mapA = encodeResMap(action.discarded))
            is CatanAction.MoveRobber -> CatanActionWire("MOVE_ROBBER", action.actorId, hexId = action.hexId)
            is CatanAction.StealFromPlayer -> CatanActionWire("STEAL_FROM_PLAYER", action.actorId, targetId = action.victimId)
            is CatanAction.BuildRoad -> CatanActionWire("BUILD_ROAD", action.actorId, edgeId = action.edgeId)
            is CatanAction.BuildSettlement -> CatanActionWire("BUILD_SETTLEMENT", action.actorId, vertexId = action.vertexId)
            is CatanAction.UpgradeCity -> CatanActionWire("UPGRADE_CITY", action.actorId, vertexId = action.vertexId)
            is CatanAction.BuyDevCard -> CatanActionWire("BUY_DEV_CARD", action.actorId)
            is CatanAction.PlayKnight -> CatanActionWire("PLAY_KNIGHT", action.actorId)
            is CatanAction.PlayRoadBuilding -> CatanActionWire("PLAY_ROAD_BUILDING", action.actorId)
            is CatanAction.PlayYearOfPlenty -> CatanActionWire("PLAY_YEAR_OF_PLENTY", action.actorId, resourceA = action.resourceA.name, resourceB = action.resourceB.name)
            is CatanAction.PlayMonopoly -> CatanActionWire("PLAY_MONOPOLY", action.actorId, resourceA = action.resource.name)
            is CatanAction.MaritimeTrade -> CatanActionWire("MARITIME_TRADE", action.actorId, resourceA = action.giveResource.name, resourceB = action.receiveResource.name)
            is CatanAction.ProposeTrade -> CatanActionWire("PROPOSE_TRADE", action.actorId, targetId = action.targetPlayerId, mapA = encodeResMap(action.offering), mapB = encodeResMap(action.requesting))
            is CatanAction.RespondTrade -> CatanActionWire("RESPOND_TRADE", action.actorId, tradeId = action.tradeId, flag = action.accept)
            is CatanAction.FinalizeTrade -> CatanActionWire("FINALIZE_TRADE", action.actorId, tradeId = action.tradeId, targetId = action.partnerId)
            is CatanAction.CounterTrade -> CatanActionWire("COUNTER_TRADE", action.actorId, tradeId = action.tradeId, mapA = encodeResMap(action.offering), mapB = encodeResMap(action.requesting))
            is CatanAction.CancelTrade -> CatanActionWire("CANCEL_TRADE", action.actorId)
            is CatanAction.EndTurn -> CatanActionWire("END_TURN", action.actorId)
        }
        return actionWireAdapter.toJson(wire)
    }

    fun sanitizeNetworkAction(action: CatanAction): CatanAction = when (action) {
        is CatanAction.RollDice -> action.copy(forcedDieA = null, forcedDieB = null)
        else -> action
    }

    fun decodeAction(json: String): CatanAction? {
        val w = runCatching { actionWireAdapter.fromJson(json) }.getOrNull() ?: return null
        return when (w.type) {
            "PLACE_SETUP_SETTLEMENT" -> CatanAction.PlaceSetupSettlement(w.actorId, w.vertexId ?: return null)
            "PLACE_SETUP_ROAD" -> CatanAction.PlaceSetupRoad(w.actorId, w.edgeId ?: return null)
            "UNDO_SETUP_SETTLEMENT" -> CatanAction.UndoSetupSettlement(w.actorId)
            "ROLL_DICE" -> CatanAction.RollDice(w.actorId, w.dieA, w.dieB)
            "CLAIM_GOLD_RESOURCES" -> CatanAction.ClaimGoldResources(w.actorId, decodeResMap(w.mapA))
            "DISCARD_RESOURCES" -> CatanAction.DiscardResources(w.actorId, decodeResMap(w.mapA))
            "MOVE_ROBBER" -> CatanAction.MoveRobber(w.actorId, w.hexId ?: return null)
            "STEAL_FROM_PLAYER" -> CatanAction.StealFromPlayer(w.actorId, w.targetId ?: return null)
            "BUILD_ROAD" -> CatanAction.BuildRoad(w.actorId, w.edgeId ?: return null)
            "BUILD_SETTLEMENT" -> CatanAction.BuildSettlement(w.actorId, w.vertexId ?: return null)
            "UPGRADE_CITY" -> CatanAction.UpgradeCity(w.actorId, w.vertexId ?: return null)
            "BUY_DEV_CARD" -> CatanAction.BuyDevCard(w.actorId)
            "PLAY_KNIGHT" -> CatanAction.PlayKnight(w.actorId)
            "PLAY_ROAD_BUILDING" -> CatanAction.PlayRoadBuilding(w.actorId)
            "PLAY_YEAR_OF_PLENTY" -> CatanAction.PlayYearOfPlenty(
                actorId = w.actorId,
                resourceA = runCatching { CatanResource.valueOf(w.resourceA ?: "") }.getOrNull() ?: return null,
                resourceB = runCatching { CatanResource.valueOf(w.resourceB ?: "") }.getOrNull() ?: return null,
            )
            "PLAY_MONOPOLY" -> CatanAction.PlayMonopoly(
                actorId = w.actorId,
                resource = runCatching { CatanResource.valueOf(w.resourceA ?: "") }.getOrNull() ?: return null,
            )
            "MARITIME_TRADE" -> CatanAction.MaritimeTrade(
                actorId = w.actorId,
                giveResource = runCatching { CatanResource.valueOf(w.resourceA ?: "") }.getOrNull() ?: return null,
                receiveResource = runCatching { CatanResource.valueOf(w.resourceB ?: "") }.getOrNull() ?: return null,
            )
            "PROPOSE_TRADE" -> CatanAction.ProposeTrade(
                actorId = w.actorId,
                targetPlayerId = w.targetId,
                offering = decodeResMap(w.mapA),
                requesting = decodeResMap(w.mapB),
            )
            "RESPOND_TRADE" -> CatanAction.RespondTrade(w.actorId, w.tradeId ?: return null, w.flag ?: false)
            "FINALIZE_TRADE" -> CatanAction.FinalizeTrade(w.actorId, w.tradeId ?: return null, w.targetId ?: return null)
            "COUNTER_TRADE" -> CatanAction.CounterTrade(
                actorId = w.actorId,
                tradeId = w.tradeId ?: return null,
                offering = decodeResMap(w.mapA),
                requesting = decodeResMap(w.mapB),
            )
            "CANCEL_TRADE" -> CatanAction.CancelTrade(w.actorId)
            "END_TURN" -> CatanAction.EndTurn(w.actorId)
            else -> null
        }
    }

    private fun encodeResMap(map: Map<CatanResource, Int>): Map<String, Int> =
        map.entries.associate { (k, v) -> k.name to v }

    private fun decodeResMap(map: Map<String, Int>?): Map<CatanResource, Int> =
        map.orEmpty().mapNotNull { (k, v) ->
            runCatching { CatanResource.valueOf(k) to v }.getOrNull()
        }.toMap()

    private fun CatanGameState.toWire(): CatanGameStateWire = CatanGameStateWire(
        matchId = matchId,
        rules = rules,
        players = players.map { p ->
            CatanPlayerWire(
                id = p.id,
                name = p.name,
                avatarId = p.avatarId,
                colorIndex = p.colorIndex,
                isBot = p.isBot,
                botTakeover = p.disconnectedBotTakeover,
                resources = encodeResMap(p.resources),
                devCards = p.devCards,
                knightsPlayed = p.knightsPlayed,
                settlementsRemaining = p.settlementsRemaining,
                citiesRemaining = p.citiesRemaining,
                roadsRemaining = p.roadsRemaining,
                tradesCompleted = p.tradesCompleted,
                totalCardsHarvested = p.totalCardsHarvested,
                harvestedByResource = encodeResMap(p.harvestedByResource),
            )
        },
        hexes = hexes,
        harbors = harbors,
        buildings = buildings.values.toList(),
        roads = roads.values.toList(),
        robberHexId = robberHexId,
        devDeck = devDeck.map { it.name },
        phase = phase.name,
        activePlayerIndex = activePlayerIndex,
        turnNumber = turnNumber,
        setupLastSettlementVertexId = lastSetupSettlementVertexId,
        lastDieA = lastDice?.first,
        lastDieB = lastDice?.second,
        pendingDiscardPlayerIds = pendingDiscardPlayerIds,
        pendingStealVictimIds = pendingStealVictimIds,
        returnToPreRollAfterRobber = returnToPreRollAfterRobber,
        devCardPlayedThisTurn = devCardPlayedThisTurn,
        freeRoadsRemaining = freeRoadsRemaining,
        longestRoadHolderId = longestRoadHolderId,
        longestRoadLength = longestRoadLength,
        largestArmyHolderId = largestArmyHolderId,
        largestArmyCount = largestArmyCount,
        harborMasterHolderId = harborMasterHolderId,
        harborMasterPoints = harborMasterPoints,
        diceRollHistory = diceRollHistory,
        pendingGoldPicks = pendingGoldPicks,
        lastSetupSnapshot = lastSetupSnapshot?.let { snap ->
            CatanSetupUndoWire(
                actorId = snap.actorId,
                vertexId = snap.vertexId,
                restorePhase = snap.restorePhase.name,
                gainedResources = encodeResMap(snap.gainedResources),
            )
        },
        activeTrade = activeTrade?.let { t ->
            CatanTradeWire(
                id = t.id,
                proposerId = t.proposerId,
                targetPlayerId = t.targetPlayerId,
                offering = encodeResMap(t.offering),
                requesting = encodeResMap(t.requesting),
                responses = t.responses.mapValues { it.value.name },
                isCounterOffer = t.isCounterOffer,
                counterToTradeId = t.counterToTradeId,
            )
        },
        lastHarvest = lastHarvest?.let { h ->
            CatanHarvestWire(
                seq = h.seq,
                diceTotal = h.diceTotal,
                producingHexIds = h.producingHexIds,
                gainsByPlayer = h.gainsByPlayer.mapValues { encodeResMap(it.value) },
            )
        },
        lastDevCardReveal = lastDevCardReveal,
        winnerId = winnerId,
        log = log,
        rngSeed = rngSeed,
        revision = revision,
        publicBankRemaining = publicBankRemaining?.let { encodeResMap(it) },
    )

    private fun CatanGameStateWire.toDomain(): CatanGameState = CatanGameState(
        matchId = matchId,
        rules = rules,
        players = players.map { p ->
            CatanPlayerState(
                id = p.id,
                name = p.name,
                avatarId = p.avatarId,
                colorIndex = p.colorIndex,
                isBot = p.isBot,
                disconnectedBotTakeover = p.botTakeover,
                resources = CatanResource.entries.associateWith { res -> p.resources[res.name] ?: 0 },
                devCards = p.devCards,
                knightsPlayed = p.knightsPlayed,
                settlementsRemaining = p.settlementsRemaining,
                citiesRemaining = p.citiesRemaining,
                roadsRemaining = p.roadsRemaining,
                tradesCompleted = p.tradesCompleted,
                totalCardsHarvested = p.totalCardsHarvested,
                harvestedByResource = CatanResource.entries.associateWith { res -> p.harvestedByResource[res.name] ?: 0 },
            )
        },
        hexes = hexes,
        harbors = harbors,
        buildings = buildings.associateBy { it.vertexId },
        roads = roads.associateBy { it.edgeId },
        robberHexId = robberHexId,
        devDeck = devDeck.mapNotNull { runCatching { CatanDevCardType.valueOf(it) }.getOrNull() },
        phase = runCatching { CatanPhase.valueOf(phase) }.getOrDefault(CatanPhase.MAIN_TURN),
        activePlayerIndex = activePlayerIndex,
        turnNumber = turnNumber,
        lastSetupSettlementVertexId = setupLastSettlementVertexId,
        lastDice = if (lastDieA != null && lastDieB != null) lastDieA to lastDieB else null,
        pendingDiscardPlayerIds = pendingDiscardPlayerIds,
        pendingStealVictimIds = pendingStealVictimIds,
        returnToPreRollAfterRobber = returnToPreRollAfterRobber,
        devCardPlayedThisTurn = devCardPlayedThisTurn,
        freeRoadsRemaining = freeRoadsRemaining,
        longestRoadHolderId = longestRoadHolderId,
        longestRoadLength = longestRoadLength,
        largestArmyHolderId = largestArmyHolderId,
        largestArmyCount = largestArmyCount,
        harborMasterHolderId = harborMasterHolderId,
        harborMasterPoints = harborMasterPoints,
        diceRollHistory = diceRollHistory,
        pendingGoldPicks = pendingGoldPicks,
        lastSetupSnapshot = lastSetupSnapshot?.let { snap ->
            CatanSetupUndoPoint(
                actorId = snap.actorId,
                vertexId = snap.vertexId,
                restorePhase = runCatching { CatanPhase.valueOf(snap.restorePhase) }.getOrDefault(CatanPhase.SETUP_SETTLEMENT_1),
                gainedResources = decodeResMap(snap.gainedResources),
            )
        },
        activeTrade = activeTrade?.let { t ->
            CatanTradeOffer(
                id = t.id,
                proposerId = t.proposerId,
                targetPlayerId = t.targetPlayerId,
                offering = decodeResMap(t.offering),
                requesting = decodeResMap(t.requesting),
                responses = t.responses.mapValues {
                    runCatching { CatanTradeResponseStatus.valueOf(it.value) }.getOrDefault(CatanTradeResponseStatus.PENDING)
                },
                isCounterOffer = t.isCounterOffer,
                counterToTradeId = t.counterToTradeId,
            )
        },
        lastHarvest = lastHarvest?.let { h ->
            CatanHarvestEvent(
                seq = h.seq,
                diceTotal = h.diceTotal,
                producingHexIds = h.producingHexIds,
                gainsByPlayer = h.gainsByPlayer.mapValues { decodeResMap(it.value) },
            )
        },
        lastDevCardReveal = lastDevCardReveal,
        winnerId = winnerId,
        log = log,
        rngSeed = rngSeed,
        revision = revision,
        publicBankRemaining = publicBankRemaining?.let { decodeResMap(it) },
    )
}

private data class CatanPlayerWire(
    val id: String,
    val name: String,
    val avatarId: Int,
    val colorIndex: Int,
    val isBot: Boolean,
    val botTakeover: Boolean,
    val resources: Map<String, Int>,
    val devCards: List<CatanDevCard>,
    val knightsPlayed: Int,
    val settlementsRemaining: Int,
    val citiesRemaining: Int,
    val roadsRemaining: Int,
    val tradesCompleted: Int,
    val totalCardsHarvested: Int,
    val harvestedByResource: Map<String, Int> = emptyMap(),
)

private data class CatanTradeWire(
    val id: String,
    val proposerId: String,
    val targetPlayerId: String? = null,
    val offering: Map<String, Int>,
    val requesting: Map<String, Int>,
    val responses: Map<String, String>,
    val isCounterOffer: Boolean = false,
    val counterToTradeId: String? = null,
)

private data class CatanSetupUndoWire(
    val actorId: String,
    val vertexId: Int,
    val restorePhase: String,
    val gainedResources: Map<String, Int> = emptyMap(),
)

private data class CatanHarvestWire(
    val seq: Int,
    val diceTotal: Int,
    val producingHexIds: List<Int>,
    val gainsByPlayer: Map<String, Map<String, Int>>,
)

private data class CatanGameStateWire(
    val matchId: String,
    val rules: CatanRulesConfig,
    val players: List<CatanPlayerWire>,
    val hexes: List<CatanHexTile>,
    val harbors: List<CatanHarbor>,
    val buildings: List<CatanVertexBuilding>,
    val roads: List<CatanEdgeRoad>,
    val robberHexId: Int,
    val devDeck: List<String>,
    val phase: String,
    val activePlayerIndex: Int,
    val turnNumber: Int,
    val setupLastSettlementVertexId: Int? = null,
    val lastDieA: Int? = null,
    val lastDieB: Int? = null,
    val pendingDiscardPlayerIds: List<String> = emptyList(),
    val pendingStealVictimIds: List<String> = emptyList(),
    val returnToPreRollAfterRobber: Boolean = false,
    val devCardPlayedThisTurn: Boolean = false,
    val freeRoadsRemaining: Int = 0,
    val longestRoadHolderId: String? = null,
    val longestRoadLength: Int = 0,
    val largestArmyHolderId: String? = null,
    val largestArmyCount: Int = 0,
    val harborMasterHolderId: String? = null,
    val harborMasterPoints: Int = 0,
    val diceRollHistory: List<Int> = emptyList(),
    val pendingGoldPicks: Map<String, Int> = emptyMap(),
    val lastSetupSnapshot: CatanSetupUndoWire? = null,
    val activeTrade: CatanTradeWire? = null,
    val lastHarvest: CatanHarvestWire? = null,
    val lastDevCardReveal: CatanDevCardReveal? = null,
    val winnerId: String? = null,
    val log: List<CatanLogEntry> = emptyList(),
    val rngSeed: Long = 1L,
    val revision: Int = 0,
    val publicBankRemaining: Map<String, Int>? = null,
)

private data class CatanActionWire(
    val type: String,
    val actorId: String,
    val vertexId: Int? = null,
    val edgeId: Int? = null,
    val hexId: Int? = null,
    val targetId: String? = null,
    val tradeId: String? = null,
    val resourceA: String? = null,
    val resourceB: String? = null,
    val dieA: Int? = null,
    val dieB: Int? = null,
    val flag: Boolean? = null,
    val mapA: Map<String, Int>? = null,
    val mapB: Map<String, Int>? = null,
)
