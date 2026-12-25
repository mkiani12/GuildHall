package com.example.games.powergrid.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON codec for Power Grid match state and actions, used by local auto-save,
 * Nearby P2P state/action sync, and Cloud Firestore online rooms.
 */
object PowerGridStateCodec {
    private const val ENGINE_TAG = "POWERGRID_V1"
    private const val HIDDEN_PREFIX = "hidden_"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val stateAdapter = moshi.adapter(PowerGridStateWire::class.java)
    private val actionAdapter = moshi.adapter(PowerGridActionWire::class.java)

    data class DecodedState(
        val state: PowerGridMatchState,
        val revision: Int = 0,
    )

    fun encodeState(state: PowerGridMatchState, revision: Int = 0): String =
        stateAdapter.toJson(state.toWire(revision))

    fun decodeEnvelope(json: String): DecodedState? {
        if (json.isBlank()) return null
        return runCatching {
            val wire = stateAdapter.fromJson(json) ?: return null
            DecodedState(state = wire.toDomain(), revision = wire.revision)
        }.getOrNull()
    }

    fun decodeState(json: String): PowerGridMatchState? = decodeEnvelope(json)?.state

    fun redactState(state: PowerGridMatchState, viewerPlayerId: String?): PowerGridMatchState {
        if (state.phase == PowerGridPhase.GAME_OVER) return state.copy(seed = 0L, isRedacted = false)
        return state.copy(
            seed = 0L,
            pendingStep3 = false,
            plantDeck = List(state.plantDeck.size) { HIDDEN_PREFIX + it },
            isRedacted = true,
        )
    }

    fun isRedactedState(state: PowerGridMatchState): Boolean =
        state.isRedacted || state.plantDeck.any { it.startsWith(HIDDEN_PREFIX) }

    fun encodeRedactedState(
        state: PowerGridMatchState,
        viewerPlayerId: String?,
        revision: Int = 0,
    ): String = encodeState(redactState(state, viewerPlayerId), revision)

    fun toFirestoreBoardState(state: PowerGridMatchState, revision: Int): Map<String, Any> = buildMap {
        put("engine", ENGINE_TAG)
        put("revision", revision.coerceAtLeast(0))
        put("phase", state.phase.name)
        put("turnNumber", state.round.coerceIn(1, 500))
        put("round", state.round.coerceIn(1, 500))
        put("publicRedacted", true)
        put("stateJson", encodeRedactedState(state, viewerPlayerId = null, revision = revision))
    }

    fun encodePrivateSeatPayloads(
        state: PowerGridMatchState,
        revision: Int,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            val json = if (uid == hostUid) {
                encodeState(state, revision)
            } else {
                encodeRedactedState(state, viewerPlayerId = uid, revision = revision)
            }
            buildMap {
                put("engine", ENGINE_TAG)
                put("revision", revision.coerceAtLeast(0))
                put("phase", state.phase.name)
                put("turnNumber", state.round.coerceIn(1, 500))
                put("stateJson", json)
            }
        }

    fun fromFirestoreBoardState(rawBoardState: Map<String, Any?>?): DecodedState? {
        val stateJson = rawBoardState?.get("stateJson") as? String ?: return null
        val decoded = decodeEnvelope(stateJson) ?: return null
        val mapRevision = (rawBoardState["revision"] as? Number)?.toInt() ?: 0
        return if (mapRevision > decoded.revision) decoded.copy(revision = mapRevision) else decoded
    }

    fun encodeAction(action: PowerGridAction): String {
        val wire = when (action) {
            is PowerGridAction.StartAuction -> PowerGridActionWire("START_AUCTION", action.playerId, plantId = action.plantId)
            is PowerGridAction.RaiseBid -> PowerGridActionWire("RAISE_BID", action.playerId, amount = action.amount)
            is PowerGridAction.PassBid -> PowerGridActionWire("PASS_BID", action.playerId)
            is PowerGridAction.PassAuction -> PowerGridActionWire("PASS_AUCTION", action.playerId)
            is PowerGridAction.BuyResources -> PowerGridActionWire(
                type = "BUY_RESOURCES",
                playerId = action.playerId,
                purchases = action.purchases.mapKeys { it.key.name },
                marketChoice = action.marketChoice,
            )
            is PowerGridAction.SkipBuy -> PowerGridActionWire("SKIP_BUY", action.playerId)
            is PowerGridAction.BuildCity -> PowerGridActionWire(
                type = "BUILD_CITY",
                playerId = action.playerId,
                cityId = action.cityId,
                startNewNetwork = action.startNewNetwork,
            )
            is PowerGridAction.EndBuildTurn -> PowerGridActionWire("END_BUILD_TURN", action.playerId)
            is PowerGridAction.ResolveBureaucracy -> PowerGridActionWire("RESOLVE_BUREAUCRACY", action.playerId)
            is PowerGridAction.ProduceElectricity -> PowerGridActionWire(
                type = "PRODUCE_ELECTRICITY",
                playerId = action.playerId,
                activatedPlantIds = action.activatedPlantIds,
                fuelBurnByPlant = action.fuelBurnByPlant.mapValues { (_, mix) ->
                    mix.mapKeys { it.key.name }
                },
                amount = action.poweredCitiesOverride,
            )
            is PowerGridAction.DiscardPlant -> PowerGridActionWire("DISCARD_PLANT", action.playerId, plantId = action.plantId)
            is PowerGridAction.UseEspionage -> PowerGridActionWire("USE_ESPIONAGE", action.playerId)
            is PowerGridAction.BuySubstation -> PowerGridActionWire("BUY_SUBSTATION", action.playerId, plantId = action.plantId)
            is PowerGridAction.BuyStorageToken -> PowerGridActionWire("BUY_STORAGE_TOKEN", action.playerId, plantId = action.plantId)
            is PowerGridAction.BuyShare -> PowerGridActionWire("BUY_SHARE", action.playerId)
        }
        return actionAdapter.toJson(wire)
    }

    fun decodeAction(json: String): PowerGridAction? {
        val wire = runCatching { actionAdapter.fromJson(json) }.getOrNull() ?: return null
        val playerId = wire.playerId?.takeIf { it.isNotBlank() } ?: return null
        return when (wire.type) {
            "START_AUCTION" -> wire.plantId?.takeIf { it.isNotBlank() }?.let { PowerGridAction.StartAuction(playerId, it) }
            "RAISE_BID" -> wire.amount?.takeIf { it > 0 }?.let { PowerGridAction.RaiseBid(playerId, it) }
            "PASS_BID" -> PowerGridAction.PassBid(playerId)
            "PASS_AUCTION" -> PowerGridAction.PassAuction(playerId)
            "BUY_RESOURCES" -> PowerGridAction.BuyResources(
                playerId = playerId,
                purchases = wire.purchases.orEmpty().mapNotNull { (key, qty) ->
                    runCatching { PowerGridResource.valueOf(key) }.getOrNull()?.let { it to qty.coerceAtLeast(0) }
                }.filter { it.second > 0 }.toMap(),
                marketChoice = (wire.marketChoice ?: 0).coerceIn(0, 1),
            )
            "SKIP_BUY" -> PowerGridAction.SkipBuy(playerId)
            "BUILD_CITY" -> wire.cityId?.takeIf { it.isNotBlank() }?.let {
                PowerGridAction.BuildCity(playerId, it, wire.startNewNetwork ?: false)
            }
            "END_BUILD_TURN" -> PowerGridAction.EndBuildTurn(playerId)
            "RESOLVE_BUREAUCRACY" -> PowerGridAction.ResolveBureaucracy(playerId)
            "PRODUCE_ELECTRICITY" -> PowerGridAction.ProduceElectricity(
                playerId = playerId,
                activatedPlantIds = wire.activatedPlantIds.orEmpty().filter { it.isNotBlank() },
                fuelBurnByPlant = wire.fuelBurnByPlant.orEmpty().mapValues { (_, mix) ->
                    mix.mapNotNull { (key, qty) ->
                        runCatching { PowerGridResource.valueOf(key) }.getOrNull()?.let { it to qty.coerceAtLeast(0) }
                    }.toMap()
                },
                poweredCitiesOverride = wire.amount,
            )
            "DISCARD_PLANT" -> wire.plantId?.takeIf { it.isNotBlank() }?.let { PowerGridAction.DiscardPlant(playerId, it) }
            "USE_ESPIONAGE" -> PowerGridAction.UseEspionage(playerId)
            "BUY_SUBSTATION" -> wire.plantId?.takeIf { it.isNotBlank() }?.let { PowerGridAction.BuySubstation(playerId, it) }
            "BUY_STORAGE_TOKEN" -> wire.plantId?.takeIf { it.isNotBlank() }?.let { PowerGridAction.BuyStorageToken(playerId, it) }
            "BUY_SHARE" -> PowerGridAction.BuyShare(playerId)
            else -> null
        }
    }

    private fun PowerGridMatchState.toWire(revision: Int): PowerGridStateWire = PowerGridStateWire(
        revision = revision,
        matchId = matchId,
        seed = seed,
        map = map.name,
        modules = modules.map { it.name },
        fabledCardId = fabledCardId,
        players = players.map { it.toWire() },
        turnOrder = turnOrder,
        round = round,
        step = step,
        phase = phase.name,
        phasePlayerIndex = phasePlayerIndex,
        plantDeck = plantDeck,
        marketCurrent = marketCurrent,
        marketFuture = marketFuture,
        resourceSlots = resourceSlots.mapKeys { it.key.name }.mapValues { (_, slots) ->
            slots.mapKeys { it.key.toString() }
        },
        auction = auction?.toWire(),
        auctionPassed = auctionPassed.toList(),
        auctionBought = auctionBought.toList(),
        endedBuildPlayers = endedBuildPlayers.toList(),
        pendingStep2 = pendingStep2,
        pendingStep3 = pendingStep3,
        endGameTriggered = endGameTriggered,
        finalScores = finalScores.map { it.toWire() },
        log = log.takeLast(20).map { it.toWire() },
        actionCounter = actionCounter,
        lastAuctionEvent = lastAuctionEvent?.let {
            PowerGridAuctionEventWire(it.plantId, it.winnerId, it.winningBid, it.discardedPlantId)
        },
        lastResourceEvent = lastResourceEvent?.let {
            PowerGridResourceEventWire(it.playerId, it.purchases.mapKeys { e -> e.key.name }, it.cost)
        },
        lastBuildEvent = lastBuildEvent?.let {
            PowerGridBuildEventWire(it.playerId, it.cityId, it.pathCityIds, it.cost, it.newNetwork)
        },
        lastBureaucracyEvent = lastBureaucracyEvent?.let {
            PowerGridBureaucracyEventWire(it.playerId, it.poweredCities, it.payout, it.burned.mapKeys { e -> e.key.name })
        },
        isRedacted = isRedacted,
        activeRegionIndices = activeRegionIndices.toList(),
        pendingDiscardPlayerId = pendingDiscardPlayerId,
    )

    private fun PowerGridStateWire.toDomain(): PowerGridMatchState {
        val normalizedMap = map.trim()
        val parsedMap = PowerGridMap.entries.firstOrNull {
            it.name.equals(normalizedMap, ignoreCase = true) ||
                it.id.equals(normalizedMap, ignoreCase = true)
        } ?: PowerGridMap.GERMANY
        val parsedPhase = runCatching { PowerGridPhase.valueOf(phase) }.getOrNull() ?: PowerGridPhase.AUCTION
        return PowerGridMatchState(
            matchId = matchId,
            seed = seed,
            map = parsedMap,
            modules = modules.mapNotNull { runCatching { PowerGridModule.valueOf(it) }.getOrNull() }.toSet(),
            fabledCardId = fabledCardId,
            players = players.map { it.toDomain() },
            turnOrder = turnOrder,
            round = round.coerceAtLeast(1),
            step = step.coerceIn(1, 3),
            phase = parsedPhase,
            phasePlayerIndex = phasePlayerIndex.coerceAtLeast(0),
            plantDeck = plantDeck,
            marketCurrent = marketCurrent,
            marketFuture = marketFuture,
            resourceSlots = resourceSlots.mapNotNull { (key, slots) ->
                val resource = runCatching { PowerGridResource.valueOf(key) }.getOrNull() ?: return@mapNotNull null
                resource to slots.mapNotNull { (price, count) ->
                    price.toIntOrNull()?.let { it to count }
                }.toMap()
            }.toMap(),
            auction = auction?.toDomain(),
            auctionPassed = auctionPassed.toSet(),
            auctionBought = auctionBought.toSet(),
            endedBuildPlayers = endedBuildPlayers.toSet(),
            pendingStep2 = pendingStep2,
            pendingStep3 = pendingStep3,
            endGameTriggered = endGameTriggered,
            finalScores = finalScores.map { it.toDomain() },
            log = log.map { it.toDomain() },
            actionCounter = actionCounter,
            lastAuctionEvent = lastAuctionEvent?.let {
                PowerGridAuctionEvent(it.plantId, it.winnerId, it.winningBid, it.discardedPlantId)
            },
            lastResourceEvent = lastResourceEvent?.let { event ->
                PowerGridResourceEvent(
                    playerId = event.playerId,
                    purchases = event.purchases.mapNotNull { (key, qty) ->
                        runCatching { PowerGridResource.valueOf(key) }.getOrNull()?.let { it to qty }
                    }.toMap(),
                    cost = event.cost,
                )
            },
            lastBuildEvent = lastBuildEvent?.let {
                PowerGridBuildEvent(it.playerId, it.cityId, it.pathCityIds, it.cost, it.newNetwork)
            },
            lastBureaucracyEvent = lastBureaucracyEvent?.let { event ->
                PowerGridBureaucracyEvent(
                    playerId = event.playerId,
                    poweredCities = event.poweredCities,
                    payout = event.payout,
                    burned = event.burned.mapNotNull { (key, qty) ->
                        runCatching { PowerGridResource.valueOf(key) }.getOrNull()?.let { it to qty }
                    }.toMap(),
                )
            },
            isRedacted = isRedacted,
            activeRegionIndices = activeRegionIndices.toSet(),
            pendingDiscardPlayerId = pendingDiscardPlayerId,
        )
    }

    private fun PowerGridPlayer.toWire() = PowerGridPlayerWire(
        id = id,
        name = name,
        avatarId = avatarId,
        colorHex = colorHex,
        isBot = isBot,
        botLevel = botLevel,
        money = money,
        plants = plants.map { PowerGridOwnedPlantWire(it.plantId, it.stored.mapKeys { e -> e.key.name }, it.umspannwerkBonus, it.storageTokens) },
        cities = cities.toList(),
        shares = shares,
        hasUsedEspionage = hasUsedEspionage,
        lastPoweredCities = lastPoweredCities,
        lastIncome = lastIncome,
        totalIncomeEarned = totalIncomeEarned,
    )

    private fun PowerGridPlayerWire.toDomain() = PowerGridPlayer(
        id = id,
        name = name,
        avatarId = avatarId,
        colorHex = colorHex,
        isBot = isBot,
        botLevel = botLevel,
        money = money,
        plants = plants.map { wire ->
            PowerGridOwnedPlant(
                plantId = wire.plantId,
                stored = wire.stored.mapNotNull { (key, qty) ->
                    runCatching { PowerGridResource.valueOf(key) }.getOrNull()?.let { it to qty }
                }.toMap(),
                umspannwerkBonus = wire.umspannwerkBonus,
                storageTokens = wire.storageTokens,
            )
        },
        cities = cities.toSet(),
        shares = shares,
        hasUsedEspionage = hasUsedEspionage,
        lastPoweredCities = lastPoweredCities,
        lastIncome = lastIncome,
        totalIncomeEarned = totalIncomeEarned,
    )

    private fun PowerGridAuction.toWire() = PowerGridAuctionWire(
        plantId, starterId, highBidderId, highBid, currentBidderId, passedPlayerIds.toList(),
    )

    private fun PowerGridAuctionWire.toDomain() = PowerGridAuction(
        plantId, starterId, highBidderId, highBid, currentBidderId, passedPlayerIds.toSet(),
    )

    private fun PowerGridScore.toWire() = PowerGridScoreWire(
        playerId, playerName, powerableCities, money, cityCount, shares, rank,
    )

    private fun PowerGridScoreWire.toDomain() = PowerGridScore(
        playerId, playerName, powerableCities, money, cityCount, shares, rank,
    )

    private fun PowerGridLogEntry.toWire() = PowerGridLogWire(id, round, step, messageEn, messageFa, tone.name)

    private fun PowerGridLogWire.toDomain() = PowerGridLogEntry(
        id, round, step, messageEn, messageFa,
        runCatching { PowerGridLogTone.valueOf(tone) }.getOrNull() ?: PowerGridLogTone.INFO,
    )
}

data class PowerGridStateWire(
    val revision: Int = 0,
    val matchId: String = "",
    val seed: Long = 0,
    val map: String = "USA",
    val modules: List<String> = emptyList(),
    val fabledCardId: String? = null,
    val players: List<PowerGridPlayerWire> = emptyList(),
    val turnOrder: List<String> = emptyList(),
    val round: Int = 1,
    val step: Int = 1,
    val phase: String = "AUCTION",
    val phasePlayerIndex: Int = 0,
    val plantDeck: List<String> = emptyList(),
    val marketCurrent: List<String> = emptyList(),
    val marketFuture: List<String> = emptyList(),
    val resourceSlots: Map<String, Map<String, Int>> = emptyMap(),
    val auction: PowerGridAuctionWire? = null,
    val auctionPassed: List<String> = emptyList(),
    val auctionBought: List<String> = emptyList(),
    val endedBuildPlayers: List<String> = emptyList(),
    val pendingStep2: Boolean = false,
    val pendingStep3: Boolean = false,
    val endGameTriggered: Boolean = false,
    val finalScores: List<PowerGridScoreWire> = emptyList(),
    val log: List<PowerGridLogWire> = emptyList(),
    val actionCounter: Int = 0,
    val lastAuctionEvent: PowerGridAuctionEventWire? = null,
    val lastResourceEvent: PowerGridResourceEventWire? = null,
    val lastBuildEvent: PowerGridBuildEventWire? = null,
    val lastBureaucracyEvent: PowerGridBureaucracyEventWire? = null,
    val isRedacted: Boolean = false,
    val activeRegionIndices: List<Int> = emptyList(),
    val pendingDiscardPlayerId: String? = null,
)

data class PowerGridAuctionEventWire(
    val plantId: String = "",
    val winnerId: String = "",
    val winningBid: Int = 0,
    val discardedPlantId: String? = null,
)

data class PowerGridResourceEventWire(
    val playerId: String = "",
    val purchases: Map<String, Int> = emptyMap(),
    val cost: Int = 0,
)

data class PowerGridBuildEventWire(
    val playerId: String = "",
    val cityId: String = "",
    val pathCityIds: List<String> = emptyList(),
    val cost: Int = 0,
    val newNetwork: Boolean = false,
)

data class PowerGridBureaucracyEventWire(
    val playerId: String = "",
    val poweredCities: Int = 0,
    val payout: Int = 0,
    val burned: Map<String, Int> = emptyMap(),
)

data class PowerGridPlayerWire(
    val id: String = "",
    val name: String = "",
    val avatarId: Int = 0,
    val colorHex: Long = 0,
    val isBot: Boolean = false,
    val botLevel: Int = 2,
    val money: Int = 0,
    val plants: List<PowerGridOwnedPlantWire> = emptyList(),
    val cities: List<String> = emptyList(),
    val shares: Int = 0,
    val hasUsedEspionage: Boolean = false,
    val lastPoweredCities: Int = 0,
    val lastIncome: Int = 0,
    val totalIncomeEarned: Int = 0,
)

data class PowerGridOwnedPlantWire(
    val plantId: String = "",
    val stored: Map<String, Int> = emptyMap(),
    val umspannwerkBonus: Int = 0,
    val storageTokens: Int = 0,
)

data class PowerGridAuctionWire(
    val plantId: String = "",
    val starterId: String = "",
    val highBidderId: String = "",
    val highBid: Int = 0,
    val currentBidderId: String = "",
    val passedPlayerIds: List<String> = emptyList(),
)

data class PowerGridScoreWire(
    val playerId: String = "",
    val playerName: String = "",
    val powerableCities: Int = 0,
    val money: Int = 0,
    val cityCount: Int = 0,
    val shares: Int = 0,
    val rank: Int = 1,
)

data class PowerGridLogWire(
    val id: Int = 0,
    val round: Int = 1,
    val step: Int = 1,
    val messageEn: String = "",
    val messageFa: String = "",
    val tone: String = "INFO",
)

data class PowerGridActionWire(
    val type: String = "",
    val playerId: String? = null,
    val plantId: String? = null,
    val amount: Int? = null,
    val purchases: Map<String, Int>? = null,
    val marketChoice: Int? = null,
    val cityId: String? = null,
    val startNewNetwork: Boolean? = null,
    val activatedPlantIds: List<String>? = null,
    val fuelBurnByPlant: Map<String, Map<String, Int>>? = null,
)
