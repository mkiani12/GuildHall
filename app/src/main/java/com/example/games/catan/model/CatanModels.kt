package com.example.games.catan.model

enum class CatanResource {
    LUMBER,
    BRICK,
    WOOL,
    GRAIN,
    ORE,
}

enum class CatanTerrain {
    FOREST,
    HILLS,
    PASTURE,
    FIELDS,
    MOUNTAINS,
    DESERT,
    GOLD_RIVER;

    fun produces(): CatanResource? = when (this) {
        FOREST -> CatanResource.LUMBER
        HILLS -> CatanResource.BRICK
        PASTURE -> CatanResource.WOOL
        FIELDS -> CatanResource.GRAIN
        MOUNTAINS -> CatanResource.ORE
        DESERT -> null
        GOLD_RIVER -> null // Produces player's choice of resource on roll
    }
}

enum class CatanHarborType {
    GENERIC_3_1,
    LUMBER_2_1,
    BRICK_2_1,
    WOOL_2_1,
    GRAIN_2_1,
    ORE_2_1;

    fun resource(): CatanResource? = when (this) {
        GENERIC_3_1 -> null
        LUMBER_2_1 -> CatanResource.LUMBER
        BRICK_2_1 -> CatanResource.BRICK
        WOOL_2_1 -> CatanResource.WOOL
        GRAIN_2_1 -> CatanResource.GRAIN
        ORE_2_1 -> CatanResource.ORE
    }

    fun ratio(): Int = if (this == GENERIC_3_1) 3 else 2
}

enum class CatanDevCardType {
    KNIGHT,
    VICTORY_POINT,
    ROAD_BUILDING,
    YEAR_OF_PLENTY,
    MONOPOLY,
}

data class CatanDevCard(
    val id: String,
    val type: CatanDevCardType,
    val boughtOnTurn: Int,
    val played: Boolean = false,
)

enum class CatanBuildingKind {
    SETTLEMENT,
    CITY,
}

data class CatanVertexBuilding(
    val vertexId: Int,
    val ownerId: String,
    val kind: CatanBuildingKind,
)

data class CatanEdgeRoad(
    val edgeId: Int,
    val ownerId: String,
)

data class CatanHexTile(
    val hexId: Int,
    val q: Int,
    val r: Int,
    val terrain: CatanTerrain,
    val numberToken: Int? = null,
)

data class CatanHarbor(
    val harborId: Int,
    val type: CatanHarborType,
    val vertexA: Int,
    val vertexB: Int,
    val anchorX: Float,
    val anchorY: Float,
)

enum class CatanBoardPreset {
    RANDOM_BALANCED,
    BEGINNER_FIXED,
}

enum class CatanBotDifficulty {
    CASUAL,
    BALANCED,
    RUTHLESS,
}

data class CatanRulesConfig(
    val boardPreset: CatanBoardPreset = CatanBoardPreset.RANDOM_BALANCED,
    val friendlyRobber: Boolean = false,
    val targetVictoryPoints: Int = 10,
    val botDifficulty: CatanBotDifficulty = CatanBotDifficulty.BALANCED,
    val harborMasterEnabled: Boolean = false,
    val goldHexesEnabled: Boolean = false,
)

enum class CatanPhase {
    SETUP_SETTLEMENT_1,
    SETUP_ROAD_1,
    SETUP_SETTLEMENT_2,
    SETUP_ROAD_2,
    PRE_ROLL,
    GOLD_HARVEST_CHOICE,
    DISCARD_SEVEN,
    MOVE_ROBBER,
    STEAL_CARD,
    MAIN_TURN,
    ROAD_BUILDING_FREE,
    GAME_OVER,
}

enum class CatanTradeResponseStatus {
    PENDING,
    ACCEPTED,
    DECLINED,
}

data class CatanTradeOffer(
    val id: String,
    val proposerId: String,
    val targetPlayerId: String? = null, // null = open to all opponents
    val offering: Map<CatanResource, Int> = emptyMap(),
    val requesting: Map<CatanResource, Int> = emptyMap(),
    val responses: Map<String, CatanTradeResponseStatus> = emptyMap(),
    val isCounterOffer: Boolean = false,
    val counterToTradeId: String? = null,
)

data class CatanSetupUndoPoint(
    val actorId: String,
    val vertexId: Int,
    val restorePhase: CatanPhase,
    val gainedResources: Map<CatanResource, Int> = emptyMap(),
)

data class CatanHarvestEvent(
    val seq: Int = 0,
    val diceTotal: Int = 0,
    val producingHexIds: List<Int> = emptyList(),
    val gainsByPlayer: Map<String, Map<CatanResource, Int>> = emptyMap(),
)

data class CatanDevCardReveal(
    val seq: Int = 0,
    val playerId: String,
    val cardType: CatanDevCardType,
    val isPurchase: Boolean,
    val subtitleEn: String = "",
    val subtitleFa: String = "",
)

data class CatanLogEntry(
    val seq: Int,
    val turn: Int,
    val messageEn: String,
    val messageFa: String,
)

data class CatanPlayerState(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val colorIndex: Int = 0,
    val isBot: Boolean = false,
    val disconnectedBotTakeover: Boolean = false,
    val resources: Map<CatanResource, Int> = CatanResource.entries.associateWith { 0 },
    val devCards: List<CatanDevCard> = emptyList(),
    val knightsPlayed: Int = 0,
    val roadsRemaining: Int = 15,
    val settlementsRemaining: Int = 5,
    val citiesRemaining: Int = 4,
    val tradesCompleted: Int = 0,
    val totalCardsHarvested: Int = 0,
    val harvestedByResource: Map<CatanResource, Int> = CatanResource.entries.associateWith { 0 },
) {
    fun resourceCount(resource: CatanResource): Int = resources[resource] ?: 0

    fun harvestedCount(resource: CatanResource): Int = harvestedByResource[resource] ?: 0

    fun totalResourceCount(): Int = resources.values.sum()

    fun hiddenVpCardCount(): Int = devCards.count { it.type == CatanDevCardType.VICTORY_POINT }

    fun unplayedActionDevCards(): List<CatanDevCard> =
        devCards.filter { !it.played && it.type != CatanDevCardType.VICTORY_POINT }

    fun hasResources(cost: Map<CatanResource, Int>): Boolean =
        cost.all { (res, amt) -> resourceCount(res) >= amt }

    fun effectiveBot(): Boolean = isBot || disconnectedBotTakeover
}

data class CatanGameState(
    val matchId: String,
    val rules: CatanRulesConfig = CatanRulesConfig(),
    val players: List<CatanPlayerState>,
    val hexes: List<CatanHexTile>,
    val harbors: List<CatanHarbor>,
    val buildings: Map<Int, CatanVertexBuilding> = emptyMap(),
    val roads: Map<Int, CatanEdgeRoad> = emptyMap(),
    val robberHexId: Int = 0,
    val devDeck: List<CatanDevCardType> = emptyList(),
    val phase: CatanPhase = CatanPhase.SETUP_SETTLEMENT_1,
    val activePlayerIndex: Int = 0,
    val turnNumber: Int = 1,
    val revision: Int = 0,
    val lastDice: Pair<Int, Int>? = null,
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
    val harborMasterHolderId: String? = null,
    val harborMasterPoints: Int = 0,
    val diceRollHistory: List<Int> = emptyList(),
    val pendingGoldPicks: Map<String, Int> = emptyMap(),
    val lastSetupSnapshot: CatanSetupUndoPoint? = null,
    val activeTrade: CatanTradeOffer? = null,
    val lastHarvest: CatanHarvestEvent? = null,
    val lastDevCardReveal: CatanDevCardReveal? = null,
    val winnerId: String? = null,
    val log: List<CatanLogEntry> = emptyList(),
    val rngSeed: Long = 1L,
    val publicBankRemaining: Map<CatanResource, Int>? = null,
) {
    val activePlayer: CatanPlayerState
        get() = players[activePlayerIndex.coerceIn(0, players.lastIndex)]

    fun playerById(id: String): CatanPlayerState? = players.firstOrNull { it.id == id }

    fun visibleVictoryPoints(playerId: String): Int {
        var vp = 0
        buildings.values.forEach { b ->
            if (b.ownerId == playerId) {
                vp += if (b.kind == CatanBuildingKind.CITY) 2 else 1
            }
        }
        if (longestRoadHolderId == playerId) vp += 2
        if (largestArmyHolderId == playerId) vp += 2
        if (rules.harborMasterEnabled && harborMasterHolderId == playerId) vp += 2
        return vp
    }

    fun totalVictoryPoints(playerId: String): Int {
        val hidden = playerById(playerId)?.hiddenVpCardCount() ?: 0
        return visibleVictoryPoints(playerId) + hidden
    }
}

sealed interface CatanAction {
    val actorId: String

        data class PlaceSetupSettlement(
        override val actorId: String,
        val vertexId: Int,
    ) : CatanAction

        data class PlaceSetupRoad(
        override val actorId: String,
        val edgeId: Int,
    ) : CatanAction

        data class RollDice(
        override val actorId: String,
        val forcedDieA: Int? = null,
        val forcedDieB: Int? = null,
    ) : CatanAction

        data class DiscardResources(
        override val actorId: String,
        val discarded: Map<CatanResource, Int>,
    ) : CatanAction

        data class MoveRobber(
        override val actorId: String,
        val hexId: Int,
    ) : CatanAction

        data class StealFromPlayer(
        override val actorId: String,
        val victimId: String,
    ) : CatanAction

        data class BuildRoad(
        override val actorId: String,
        val edgeId: Int,
    ) : CatanAction

        data class BuildSettlement(
        override val actorId: String,
        val vertexId: Int,
    ) : CatanAction

        data class UpgradeCity(
        override val actorId: String,
        val vertexId: Int,
    ) : CatanAction

        data class BuyDevCard(
        override val actorId: String,
    ) : CatanAction

        data class PlayKnight(
        override val actorId: String,
    ) : CatanAction

        data class PlayRoadBuilding(
        override val actorId: String,
    ) : CatanAction

        data class PlayYearOfPlenty(
        override val actorId: String,
        val resourceA: CatanResource,
        val resourceB: CatanResource,
    ) : CatanAction

        data class PlayMonopoly(
        override val actorId: String,
        val resource: CatanResource,
    ) : CatanAction

        data class MaritimeTrade(
        override val actorId: String,
        val giveResource: CatanResource,
        val receiveResource: CatanResource,
    ) : CatanAction

        data class ProposeTrade(
        override val actorId: String,
        val targetPlayerId: String? = null,
        val offering: Map<CatanResource, Int>,
        val requesting: Map<CatanResource, Int>,
    ) : CatanAction

        data class RespondTrade(
        override val actorId: String,
        val tradeId: String,
        val accept: Boolean,
    ) : CatanAction

        data class FinalizeTrade(
        override val actorId: String,
        val tradeId: String,
        val partnerId: String,
    ) : CatanAction

        data class CounterTrade(
        override val actorId: String,
        val tradeId: String,
        val offering: Map<CatanResource, Int>,
        val requesting: Map<CatanResource, Int>,
    ) : CatanAction

        data class CancelTrade(
        override val actorId: String,
    ) : CatanAction

        data class UndoSetupSettlement(
        override val actorId: String,
    ) : CatanAction

        data class ClaimGoldResources(
        override val actorId: String,
        val chosen: Map<CatanResource, Int>,
    ) : CatanAction

        data class EndTurn(
        override val actorId: String,
    ) : CatanAction
}

object CatanCosts {
    val ROAD: Map<CatanResource, Int> = mapOf(
        CatanResource.LUMBER to 1,
        CatanResource.BRICK to 1,
    )
    val SETTLEMENT: Map<CatanResource, Int> = mapOf(
        CatanResource.LUMBER to 1,
        CatanResource.BRICK to 1,
        CatanResource.WOOL to 1,
        CatanResource.GRAIN to 1,
    )
    val CITY: Map<CatanResource, Int> = mapOf(
        CatanResource.GRAIN to 2,
        CatanResource.ORE to 3,
    )
    val DEV_CARD: Map<CatanResource, Int> = mapOf(
        CatanResource.WOOL to 1,
        CatanResource.GRAIN to 1,
        CatanResource.ORE to 1,
    )
}
