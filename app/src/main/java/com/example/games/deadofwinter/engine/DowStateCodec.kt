package com.example.games.deadofwinter.engine

import com.example.games.deadofwinter.model.DowAction
import com.example.games.deadofwinter.model.DowGameState
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Three transports, one canonical JSON representation:
 *  - local saved match: [stateToJson] / [stateFromJson]
 *  - Nearby Connections: the same JSON, gzip-compressed by the shared transport
 *  - Firestore: a single JSON string inside the room's boardState map (well below 1 MiB)
 */
object DowStateCodec {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(DowGameState::class.java)
    private val actionAdapter = moshi.adapter(DowAction::class.java)

    fun stateToJson(state: DowGameState): String = stateAdapter.toJson(state)
    fun stateFromJson(json: String): DowGameState? =
        runCatching { stateAdapter.fromJson(json) }.getOrNull()?.let { parsed ->
            val migrated = DowEngine.migrateState(parsed)
            if (migrated.players.any { p -> p.survivors.any { it.isDead && it.equippedItemIds.isNotEmpty() } }) {
                migrated.copy(
                    players = migrated.players.map { p ->
                        p.copy(
                            survivors = p.survivors.map { sv ->
                                if (sv.isDead && sv.equippedItemIds.isNotEmpty()) sv.copy(equippedItemIds = emptyList()) else sv
                            },
                        )
                    },
                )
            } else {
                migrated
            }
        }
    fun actionToJson(action: DowAction): String = actionAdapter.toJson(action)
    fun actionFromJson(json: String): DowAction? = runCatching { actionAdapter.fromJson(json) }.getOrNull()

    fun stateToRedactedJson(state: DowGameState, viewerPlayerId: String?): String {
        val isGameOver = state.isOver()
        val redactedPlayers = state.players.map { p ->
            val sanitizedSurvivors = p.survivors.map { sv ->
                if (sv.isDead && sv.equippedItemIds.isNotEmpty()) sv.copy(equippedItemIds = emptyList()) else sv
            }
            val cleanedPlayer = if (sanitizedSurvivors != p.survivors) p.copy(survivors = sanitizedSurvivors) else p
            val canSeePrivate = isGameOver || (viewerPlayerId != null && p.id == viewerPlayerId)
            if (canSeePrivate) {
                cleanedPlayer
            } else {
                cleanedPlayer.copy(
                    hand = List(p.hand.size) { idx -> "HIDDEN_${p.id}_$idx" },
                    secretObjectiveId = null,
                    exileObjectiveId = null,
                    isBetrayer = false,
                    privateIntel = emptyList(),
                )
            }
        }
        val redactedLocations = state.locations.mapValues { (locId, loc) ->
            loc.copy(itemDeck = List(loc.itemDeck.size) { idx -> "HIDDEN_${locId}_$idx" })
        }
        val redactedCrisis = if (isGameOver) {
            state.crisisContributions
        } else {
            state.crisisContributions.mapIndexed { idx, contrib ->
                if (viewerPlayerId != null && contrib.playerId == viewerPlayerId) {
                    contrib
                } else {
                    contrib.copy(
                        playerId = "HIDDEN_$idx",
                        itemIds = List(contrib.itemIds.size) { i -> "HIDDEN_CRISIS_${idx}_$i" },
                    )
                }
            }
        }
        val redactedLog = state.log.filter { entry ->
            isGameOver || entry.privateToPlayerId == null ||
                (viewerPlayerId != null && entry.privateToPlayerId == viewerPlayerId)
        }
        val redactedNoiseRoll = state.lastNoiseDieRoll?.let { roll ->
            val isOwner = when {
                viewerPlayerId == null -> false
                roll.actorPlayerId.isNotBlank() -> roll.actorPlayerId == viewerPlayerId
                else -> state.playerById(viewerPlayerId)?.name == roll.playerName
            }
            if (isGameOver || isOwner) {
                roll
            } else {
                roll.copy(keptItemId = "HIDDEN")
            }
        }
        val redacted = state.copy(
            players = redactedPlayers,
            locations = redactedLocations,
            survivorDeck = emptyList(),
            crisisDeck = emptyList(),
            crossroadsDeck = emptyList(),
            exiledObjectiveDeck = emptyList(),
            panicDeck = emptyList(),
            scavengerDeck = emptyList(),
            drawnCrossroadsId = null,
            activeCrossroads = state.activeCrossroads?.takeIf { xr ->
                val isVotingCard = xr.waitingFor.isNotEmpty() || xr.votes.isNotEmpty() ||
                    com.example.games.deadofwinter.data.DowContent.crossroadsById(xr.cardId)?.vote == true
                isGameOver || isVotingCard || (viewerPlayerId != null && xr.playerId == viewerPlayerId)
            },
            crisisContributions = redactedCrisis,
            log = redactedLog,
            pendingSearch = state.pendingSearch?.takeIf { isGameOver || (viewerPlayerId != null && it.playerId == viewerPlayerId) },
            pendingScavenge = state.pendingScavenge?.takeIf { isGameOver || (viewerPlayerId != null && it.playerId == viewerPlayerId) },
            lastNoiseDieRoll = redactedNoiseRoll,
            botMinds = emptyMap(),
            rng = com.example.games.deadofwinter.model.DowRngState(),
            raxxon = state.raxxon?.copy(experimentDeck = emptyList()),
        )
        return stateToJson(redacted)
    }

    fun encodeStateToFirestoreMap(state: DowGameState): Map<String, Any> = mapOf(
        "dowStateJson" to stateToRedactedJson(state, viewerPlayerId = null),
        "sessionId" to state.sessionId,
        "round" to state.round,
        "phase" to state.phase,
        "revision" to state.revision,
        "publicRedacted" to true,
    )

    fun encodePrivateSeatPayloads(
        state: DowGameState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            val json = if (uid == hostUid) {
                stateToJson(state)
            } else {
                stateToRedactedJson(state, viewerPlayerId = uid)
            }
            mapOf(
                "dowStateJson" to json,
                "sessionId" to state.sessionId,
                "round" to state.round,
                "phase" to state.phase,
                "revision" to state.revision,
            )
        }

    fun decodeStateFromFirestoreMap(
        sessionId: String,
        turnNumber: Int,
        phase: String,
        revision: Int,
        map: Map<String, Any?>,
    ): DowGameState? {
        val json = map["dowStateJson"] as? String ?: return null
        return stateFromJson(json)?.let { decoded ->
            // Room metadata is authoritative for transport freshness.
            decoded.copy(
                sessionId = sessionId.ifBlank { decoded.sessionId },
                round = turnNumber.coerceAtLeast(1),
                phase = phase.ifBlank { decoded.phase },
                revision = revision,
            )
        }
    }

    fun encodeActionPayload(action: DowAction): Map<String, Any> = mapOf(
        "json" to actionToJson(action),
    )

    fun decodeAction(
        actionId: String,
        senderUid: String,
        actionType: String,
        payload: Map<String, Any?>,
    ): DowAction {
        val json = payload["json"] as? String
        if (json != null) {
            actionFromJson(json)?.let { return it.copy(actionId = actionId, senderId = senderUid) }
        }
        return DowAction(
            actionId = actionId,
            senderId = senderUid,
            actionType = actionType,
            survivorId = payload["survivorId"] as? String,
            targetPlayerId = payload["targetPlayerId"] as? String,
            targetSurvivorId = payload["targetSurvivorId"] as? String,
            locationId = payload["locationId"] as? String,
            destinationId = payload["destinationId"] as? String,
            dieIndex = (payload["dieIndex"] as? Number)?.toInt() ?: -1,
            secondDieIndex = (payload["secondDieIndex"] as? Number)?.toInt() ?: -1,
            dieIndices = (payload["dieIndices"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?: emptyList(),
            itemId = payload["itemId"] as? String,
            cardIds = (payload["cardIds"] as? List<*>)?.filterIsInstance<String>() ?: emptyList(),
            noise = (payload["noise"] as? Number)?.toInt() ?: 0,
            keepIndex = (payload["keepIndex"] as? Number)?.toInt() ?: 0,
            optionIndex = (payload["optionIndex"] as? Number)?.toInt() ?: -1,
            voteYes = payload["voteYes"] as? Boolean ?: false,
            entranceIndex = (payload["entranceIndex"] as? Number)?.toInt() ?: -1,
            amount = (payload["amount"] as? Number)?.toInt() ?: 0,
            dieId = payload["dieId"] as? String,
            biteChoice = payload["biteChoice"] as? String,
            autoPick = payload["autoPick"] as? Boolean ?: true,
        )
    }
}
