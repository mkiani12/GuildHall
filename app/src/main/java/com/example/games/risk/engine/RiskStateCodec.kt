package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskAirfieldToken
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskBattleRoundRoll
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskBotMindState
import com.example.games.risk.model.RiskBotStrategicPlan
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskMatchOptions
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskPendingOccupy
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskReinforcementPlacement
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskTurnAggression
import com.example.games.risk.model.RiskVictoryMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Dual codec for Risk: Global Conquest:
 * 1) Native Firestore Map/List encoder/decoder for `onlineRooms/{code}.boardState` & `actions`
 * 2) Moshi JSON adapter for Nearby Connections LAN/Bluetooth P2P packets
 */
object RiskStateCodec {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val stateAdapter = moshi.adapter(RiskGameState::class.java)
    private val actionAdapter = moshi.adapter(RiskAction::class.java)
    private val optionsAdapter = moshi.adapter(RiskMatchOptions::class.java)

    fun stateToJson(state: RiskGameState): String = stateAdapter.toJson(state)
    fun stateToRedactedJson(state: RiskGameState, viewerPlayerId: String?): String {
        val isGameOver = state.phase == RiskPhase.GAME_OVER.name
        val redactedPlayers = state.players.map { p ->
            val canSeePrivate = isGameOver || (viewerPlayerId != null && p.id == viewerPlayerId)
            if (canSeePrivate) {
                p
            } else {
                p.copy(
                    cards = p.cards.mapIndexed { idx, _ ->
                        RiskCard(
                            id = "HIDDEN_${p.id}_$idx",
                            territoryId = null,
                            type = "INFANTRY",
                            stars = 0,
                        )
                    },
                    secretMissionId = null,
                )
            }
        }
        val redactedObjectives = state.objectives.map { obj ->
            if (isGameOver || obj.claimedByPlayerId != null) {
                obj
            } else {
                obj.copy(rewardType = "HIDDEN")
            }
        }
        return stateToJson(
            state.copy(
                players = redactedPlayers,
                objectives = redactedObjectives,
                cardDeck = emptyList(),
                botMinds = emptyMap(),
            )
        )
    }
    fun stateFromJson(json: String): RiskGameState? = runCatching { stateAdapter.fromJson(json) }.getOrNull()

    fun actionToJson(action: RiskAction): String = actionAdapter.toJson(action)
    fun actionFromJson(json: String): RiskAction? = runCatching { actionAdapter.fromJson(json) }.getOrNull()

    fun optionsToJson(options: RiskMatchOptions): String = optionsAdapter.toJson(options.normalized())
    fun optionsFromJson(json: String): RiskMatchOptions? = runCatching {
        optionsAdapter.fromJson(json)?.normalized()
    }.getOrNull()

    fun encodeActionPayload(action: RiskAction): Map<String, Any> {
        val map = mutableMapOf<String, Any?>(
            "territoryId" to action.territoryId,
            "fromId" to action.fromId,
            "toId" to action.toId,
            "count" to action.count,
            "attackDice" to action.attackDice,
            "stopAtArmies" to action.stopAtArmies,
            "maxRounds" to action.maxRounds,
            "cardIds" to action.cardIds,
            "objectiveId" to action.objectiveId,
            "manualAttackerDice" to action.manualAttackerDice.takeIf { it.isNotEmpty() },
            "manualDefenderDice" to action.manualDefenderDice.takeIf { it.isNotEmpty() },
            "autoFinalize" to action.autoFinalize,
        )
        return map.filterValues { it != null }.mapValues { it.value!! }
    }

    fun decodeAction(actionId: String, senderUid: String, actionType: String, payload: Map<String, Any?>): RiskAction {
        return RiskAction(
            actionId = actionId,
            senderId = senderUid,
            actionType = actionType,
            territoryId = payload["territoryId"] as? String,
            fromId = payload["fromId"] as? String,
            toId = payload["toId"] as? String,
            count = (payload["count"] as? Number)?.toInt() ?: 1,
            attackDice = (payload["attackDice"] as? Number)?.toInt() ?: 3,
            stopAtArmies = (payload["stopAtArmies"] as? Number)?.toInt() ?: 1,
            maxRounds = (payload["maxRounds"] as? Number)?.toInt(),
            cardIds = (payload["cardIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
            objectiveId = payload["objectiveId"] as? String,
            manualAttackerDice = (payload["manualAttackerDice"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
            manualDefenderDice = (payload["manualDefenderDice"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList(),
            autoFinalize = payload["autoFinalize"] as? Boolean ?: true,
        )
    }

    fun sanitizeNetworkAction(
        action: RiskAction,
        boundSenderId: String = action.senderId,
    ): RiskAction = action.copy(
        senderId = boundSenderId,
        manualAttackerDice = emptyList(),
        manualDefenderDice = emptyList(),
    )

    fun encodeStateToFirestoreMap(
        state: RiskGameState,
        viewerPlayerId: String? = null,
        redactSecrets: Boolean = true,
    ): Map<String, Any> {
        val isGameOver = state.phase == RiskPhase.GAME_OVER.name
        val playersList = state.players.map { p ->
            val canSeePrivate = !redactSecrets || isGameOver || (viewerPlayerId != null && p.id == viewerPlayerId)
            val encodedCards = if (canSeePrivate) {
                p.cards.map { encodeCard(it) }
            } else {
                p.cards.mapIndexed { idx, _ ->
                    encodeCard(
                        RiskCard(
                            id = "HIDDEN_${p.id}_$idx",
                            territoryId = null,
                            type = "INFANTRY",
                            stars = 0,
                        )
                    )
                }
            }
            mutableMapOf<String, Any?>(
                "id" to p.id,
                "name" to p.name,
                "colorIndex" to p.colorIndex,
                "avatarId" to p.avatarId,
                "isBot" to p.isBot,
                "botDifficulty" to p.botDifficulty,
                "originalHumanSeat" to p.originalHumanSeat,
                "disconnectedAtEpochMs" to p.disconnectedAtEpochMs,
                "replacedByBotReason" to p.replacedByBotReason,
                "isEliminated" to p.isEliminated,
                "reinforcementsRemaining" to p.reinforcementsRemaining,
                "cards" to encodedCards,
                "secretMissionId" to if (canSeePrivate) p.secretMissionId else null,
                "eliminatedByPlayerId" to p.eliminatedByPlayerId,
                "territoriesConquered" to p.territoriesConquered,
                "battlesWon" to p.battlesWon,
                "continentsHeldPeak" to p.continentsHeldPeak,
                "cardSetsTraded" to p.cardSetsTraded,
                "claimedObjectiveIds" to p.claimedObjectiveIds,
                "activeRewards" to p.activeRewards,
                "fortifiesRemainingThisTurn" to p.fortifiesRemainingThisTurn,
                "citiesConqueredThisTurn" to p.citiesConqueredThisTurn,
                "territoriesConqueredThisTurn" to p.territoriesConqueredThisTurn,
                "startingZeroContinents" to p.startingZeroContinents,
                "hasClaimedObjectiveThisTurn" to p.hasClaimedObjectiveThisTurn,
            ).filterValues { it != null }.mapValues { it.value!! }
        }

        val territoriesMap = state.territories.entries.associate { (k, v) ->
            k to mutableMapOf<String, Any?>(
                "ownerId" to v.ownerId,
                "armies" to v.armies,
            ).filterValues { it != null }.mapValues { it.value!! }
        }

        val raw = mutableMapOf<String, Any?>(
            "mode" to state.mode,
            "victoryMode" to state.victoryMode,
            "setupStyle" to state.setupStyle,
            "activePlayerIndex" to state.activePlayerIndex,
            "players" to playersList,
            "territories" to territoriesMap,
            "cardDeck" to if (redactSecrets) emptyList<Map<String, Any>>() else state.cardDeck.map { encodeCard(it) },
            "discardPile" to state.discardPile.map { encodeCard(it) },
            "setsTradedCount" to state.setsTradedCount,
            "conqueredTerritoryThisTurn" to state.conqueredTerritoryThisTurn,
            "fortifiedThisTurn" to state.fortifiedThisTurn,
            "pendingOccupy" to state.pendingOccupy?.let {
                mapOf(
                    "fromTerritoryId" to it.fromTerritoryId,
                    "toTerritoryId" to it.toTerritoryId,
                    "minArmies" to it.minArmies,
                    "maxArmies" to it.maxArmies,
                )
            },
            "lastBattleReport" to state.lastBattleReport?.let {
                mutableMapOf<String, Any?>(
                    "attackerId" to it.attackerId,
                    "defenderId" to it.defenderId,
                    "fromTerritoryId" to it.fromTerritoryId,
                    "toTerritoryId" to it.toTerritoryId,
                    "attackerDice" to it.attackerDice,
                    "defenderDice" to it.defenderDice,
                    "attackerLosses" to it.attackerLosses,
                    "defenderLosses" to it.defenderLosses,
                    "conquered" to it.conquered,
                    "wasBlitz" to it.wasBlitz,
                    "roundsFought" to it.roundsFought,
                    "attackerModifiers" to it.attackerModifiers,
                    "defenderModifiers" to it.defenderModifiers,
                    "requestedMaxRounds" to it.requestedMaxRounds,
                    "attackerRolledDice" to it.attackerRolledDice,
                    "defenderRolledDice" to it.defenderRolledDice,
                    "attackerKeptCount" to it.attackerKeptCount,
                    "defenderKeptCount" to it.defenderKeptCount,
                    "attackerBonusApplied" to it.attackerBonusApplied,
                    "defenderBonusApplied" to it.defenderBonusApplied,
                    "roundRolls" to it.roundRolls.takeLast(40).map { r ->
                        mapOf(
                            "round" to r.round,
                            "attackerDice" to r.attackerDice,
                            "defenderDice" to r.defenderDice,
                            "attackerLosses" to r.attackerLosses,
                            "defenderLosses" to r.defenderLosses,
                            "attackerArmiesAfter" to r.attackerArmiesAfter,
                            "defenderArmiesAfter" to r.defenderArmiesAfter,
                            "attackerRolledDice" to r.attackerRolledDice,
                            "defenderRolledDice" to r.defenderRolledDice,
                            "attackerKeptCount" to r.attackerKeptCount,
                            "defenderKeptCount" to r.defenderKeptCount,
                            "attackerBonusApplied" to r.attackerBonusApplied,
                            "defenderBonusApplied" to r.defenderBonusApplied,
                        )
                    },
                ).filterValues { v -> v != null }.mapValues { entry -> entry.value!! }
            },
            "winnerId" to state.winnerId,
            "winReasonEn" to state.winReasonEn,
            "winReasonFa" to state.winReasonFa,
            "battleLog" to state.battleLog.takeLast(60).map {
                mapOf("id" to it.id, "turn" to it.turn, "summary" to it.summary, "category" to it.category)
            },
            "turnReinforcements" to state.turnReinforcements.map {
                mapOf("territoryId" to it.territoryId, "count" to it.count)
            },
            "defaultBotDifficulty" to state.defaultBotDifficulty,
            "cityTerritoryIds" to state.cityTerritoryIds,
            "capitals" to state.capitals,
            "airfields" to state.airfields.map {
                mapOf(
                    "territoryId" to it.territoryId,
                    "ownerId" to it.ownerId,
                    "isMajorCommandAirfield" to it.isMajorCommandAirfield,
                )
            },
            "objectives" to state.objectives.map { obj ->
                val hideReward = redactSecrets && !isGameOver && obj.claimedByPlayerId == null
                mutableMapOf<String, Any?>(
                    "id" to obj.id,
                    "tier" to obj.tier,
                    "type" to obj.type,
                    "rewardType" to if (hideReward) "HIDDEN" else obj.rewardType,
                    "claimedByPlayerId" to obj.claimedByPlayerId,
                    "claimedTurn" to obj.claimedTurn,
                ).filterValues { it != null }.mapValues { it.value!! }
            },
            "pendingAirfieldIsMajor" to state.pendingAirfieldIsMajor,
            "phaseBeforeAirfield" to state.phaseBeforeAirfield,
            "revisedStaticSetup" to state.revisedStaticSetup,
            "troopLimitPerPlayer" to state.troopLimitPerPlayer,
            "activeAttackOriginId" to state.activeAttackOriginId,
            "activeAttackTargetId" to state.activeAttackTargetId,
            "botMinds" to if (redactSecrets) emptyMap<String, Any>() else state.botMinds.mapValues { (_, mind) ->
                mutableMapOf<String, Any?>(
                    "botId" to mind.botId,
                    "strategicPlan" to mind.strategicPlan,
                    "focusEnemyId" to mind.focusEnemyId,
                    "tacitAllyIds" to mind.tacitAllyIds,
                    "alignmentFormedTurn" to mind.alignmentFormedTurn,
                    "lastEvaluatedTurn" to mind.lastEvaluatedTurn,
                    "trustByPlayer" to mind.trustByPlayer,
                    "betrayalTargetId" to mind.betrayalTargetId,
                    "lastPivotReason" to mind.lastPivotReason,
                    "grudgeUntilTurn" to mind.grudgeUntilTurn,
                ).filterValues { it != null }.mapValues { it.value!! }
            },
            "recentAggression" to state.recentAggression.takeLast(40).map { agg ->
                mapOf(
                    "attackerId" to agg.attackerId,
                    "defenderId" to agg.defenderId,
                    "turn" to agg.turn,
                    "attacksCount" to agg.attacksCount,
                    "defenderArmiesLost" to agg.defenderArmiesLost,
                    "territoriesTaken" to agg.territoriesTaken,
                    "brokeContinent" to agg.brokeContinent,
                    "hitCapitalOrCity" to agg.hitCapitalOrCity,
                )
            },
            "publicRedacted" to if (redactSecrets && viewerPlayerId == null) true else null,
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
    }

    fun encodePrivateSeatPayloads(
        state: RiskGameState,
        memberUids: List<String>,
        hostUid: String,
    ): Map<String, Map<String, Any>> = memberUids
        .filter { it.isNotBlank() && !it.startsWith("bot_") }
        .distinct()
        .associateWith { uid ->
            if (uid == hostUid) {
                encodeStateToFirestoreMap(state, viewerPlayerId = null, redactSecrets = false)
            } else {
                encodeStateToFirestoreMap(state, viewerPlayerId = uid, redactSecrets = true)
            }
        }

    @Suppress("UNCHECKED_CAST")
    fun decodeStateFromFirestoreMap(
        sessionId: String,
        turnNumber: Int,
        phase: String,
        revision: Int,
        map: Map<String, Any?>,
    ): RiskGameState? {
        if (map.isEmpty() || map["territories"] == null) return null
        val players = (map["players"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            RiskPlayerState(
                id = id,
                name = m["name"] as? String ?: "Commander",
                colorIndex = (m["colorIndex"] as? Number)?.toInt() ?: 0,
                avatarId = (m["avatarId"] as? Number)?.toInt() ?: 0,
                isBot = m["isBot"] as? Boolean ?: false,
                botDifficulty = m["botDifficulty"] as? String ?: RiskBotDifficulty.MEDIUM.name,
                originalHumanSeat = m["originalHumanSeat"] as? Boolean ?: false,
                disconnectedAtEpochMs = (m["disconnectedAtEpochMs"] as? Number)?.toLong(),
                replacedByBotReason = m["replacedByBotReason"] as? String,
                isEliminated = m["isEliminated"] as? Boolean ?: false,
                reinforcementsRemaining = (m["reinforcementsRemaining"] as? Number)?.toInt() ?: 0,
                cards = (m["cards"] as? List<*>)?.mapNotNull { decodeCard(it as? Map<String, Any?>) } ?: emptyList(),
                secretMissionId = m["secretMissionId"] as? String,
                eliminatedByPlayerId = m["eliminatedByPlayerId"] as? String,
                territoriesConquered = (m["territoriesConquered"] as? Number)?.toInt() ?: 0,
                battlesWon = (m["battlesWon"] as? Number)?.toInt() ?: 0,
                continentsHeldPeak = (m["continentsHeldPeak"] as? Number)?.toInt() ?: 0,
                cardSetsTraded = (m["cardSetsTraded"] as? Number)?.toInt() ?: 0,
                claimedObjectiveIds = (m["claimedObjectiveIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                activeRewards = (m["activeRewards"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                fortifiesRemainingThisTurn = (m["fortifiesRemainingThisTurn"] as? Number)?.toInt() ?: 1,
                citiesConqueredThisTurn = (m["citiesConqueredThisTurn"] as? Number)?.toInt() ?: 0,
                territoriesConqueredThisTurn = (m["territoriesConqueredThisTurn"] as? Number)?.toInt() ?: 0,
                startingZeroContinents = (m["startingZeroContinents"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                hasClaimedObjectiveThisTurn = m["hasClaimedObjectiveThisTurn"] as? Boolean ?: false,
            )
        } ?: emptyList()

        val rawTerritories = map["territories"] as? Map<String, Any?> ?: emptyMap()
        val territories = RiskWorldAtlas.territories.associate { def ->
            val tm = rawTerritories[def.id] as? Map<String, Any?>
            def.id to RiskTerritoryState(
                territoryId = def.id,
                ownerId = tm?.get("ownerId") as? String,
                armies = (tm?.get("armies") as? Number)?.toInt() ?: 0,
            )
        }

        val pendingMap = map["pendingOccupy"] as? Map<String, Any?>
        val pendingOccupy = pendingMap?.let {
            RiskPendingOccupy(
                fromTerritoryId = it["fromTerritoryId"] as? String ?: return@let null,
                toTerritoryId = it["toTerritoryId"] as? String ?: return@let null,
                minArmies = (it["minArmies"] as? Number)?.toInt() ?: 1,
                maxArmies = (it["maxArmies"] as? Number)?.toInt() ?: 1,
            )
        }

        val battleMap = map["lastBattleReport"] as? Map<String, Any?>
        val battleReport = battleMap?.let {
            RiskBattleReport(
                attackerId = it["attackerId"] as? String ?: return@let null,
                defenderId = it["defenderId"] as? String ?: return@let null,
                fromTerritoryId = it["fromTerritoryId"] as? String ?: return@let null,
                toTerritoryId = it["toTerritoryId"] as? String ?: return@let null,
                attackerDice = (it["attackerDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                defenderDice = (it["defenderDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                attackerLosses = (it["attackerLosses"] as? Number)?.toInt() ?: 0,
                defenderLosses = (it["defenderLosses"] as? Number)?.toInt() ?: 0,
                conquered = it["conquered"] as? Boolean ?: false,
                wasBlitz = it["wasBlitz"] as? Boolean ?: false,
                roundsFought = (it["roundsFought"] as? Number)?.toInt() ?: 1,
                attackerModifiers = (it["attackerModifiers"] as? List<*>)?.mapNotNull { s -> s as? String } ?: emptyList(),
                defenderModifiers = (it["defenderModifiers"] as? List<*>)?.mapNotNull { s -> s as? String } ?: emptyList(),
                requestedMaxRounds = (it["requestedMaxRounds"] as? Number)?.toInt(),
                attackerRolledDice = (it["attackerRolledDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                defenderRolledDice = (it["defenderRolledDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                attackerKeptCount = (it["attackerKeptCount"] as? Number)?.toInt() ?: 0,
                defenderKeptCount = (it["defenderKeptCount"] as? Number)?.toInt() ?: 0,
                attackerBonusApplied = (it["attackerBonusApplied"] as? Number)?.toInt() ?: 0,
                defenderBonusApplied = (it["defenderBonusApplied"] as? Number)?.toInt() ?: 0,
                roundRolls = (it["roundRolls"] as? List<*>)?.mapNotNull { entry ->
                    val rm = entry as? Map<String, Any?> ?: return@mapNotNull null
                    RiskBattleRoundRoll(
                        round = (rm["round"] as? Number)?.toInt() ?: 1,
                        attackerDice = (rm["attackerDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                        defenderDice = (rm["defenderDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                        attackerLosses = (rm["attackerLosses"] as? Number)?.toInt() ?: 0,
                        defenderLosses = (rm["defenderLosses"] as? Number)?.toInt() ?: 0,
                        attackerArmiesAfter = (rm["attackerArmiesAfter"] as? Number)?.toInt() ?: 0,
                        defenderArmiesAfter = (rm["defenderArmiesAfter"] as? Number)?.toInt() ?: 0,
                        attackerRolledDice = (rm["attackerRolledDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                        defenderRolledDice = (rm["defenderRolledDice"] as? List<*>)?.mapNotNull { d -> (d as? Number)?.toInt() } ?: emptyList(),
                        attackerKeptCount = (rm["attackerKeptCount"] as? Number)?.toInt() ?: 0,
                        defenderKeptCount = (rm["defenderKeptCount"] as? Number)?.toInt() ?: 0,
                        attackerBonusApplied = (rm["attackerBonusApplied"] as? Number)?.toInt() ?: 0,
                        defenderBonusApplied = (rm["defenderBonusApplied"] as? Number)?.toInt() ?: 0,
                    )
                } ?: emptyList(),
            )
        }

        val log = (map["battleLog"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            RiskLogEntry(
                id = m["id"] as? String ?: "",
                turn = (m["turn"] as? Number)?.toInt() ?: turnNumber,
                summary = m["summary"] as? String ?: "",
                category = m["category"] as? String ?: "INFO",
            )
        } ?: emptyList()

        val turnReinforcements = (map["turnReinforcements"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val tid = m["territoryId"] as? String ?: return@mapNotNull null
            val cnt = (m["count"] as? Number)?.toInt() ?: return@mapNotNull null
            RiskReinforcementPlacement(territoryId = tid, count = cnt)
        } ?: emptyList()

        val cityTerritoryIds = (map["cityTerritoryIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val rawCapitals = map["capitals"] as? Map<String, Any?> ?: emptyMap()
        val capitals = rawCapitals.entries.mapNotNull { (k, v) ->
            val tid = v as? String ?: return@mapNotNull null
            k to tid
        }.toMap()

        val airfields = (map["airfields"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val tid = m["territoryId"] as? String ?: return@mapNotNull null
            val ownerId = m["ownerId"] as? String ?: return@mapNotNull null
            RiskAirfieldToken(
                territoryId = tid,
                ownerId = ownerId,
                isMajorCommandAirfield = m["isMajorCommandAirfield"] as? Boolean ?: false,
            )
        } ?: emptyList()

        val objectives = (map["objectives"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val tier = m["tier"] as? String ?: "MINOR"
            val type = m["type"] as? String ?: return@mapNotNull null
            val rewardType = m["rewardType"] as? String ?: return@mapNotNull null
            RiskObjectiveCard(
                id = id,
                tier = tier,
                type = type,
                rewardType = rewardType,
                claimedByPlayerId = m["claimedByPlayerId"] as? String,
                claimedTurn = (m["claimedTurn"] as? Number)?.toInt(),
            )
        } ?: emptyList()

        val botMinds = (map["botMinds"] as? Map<String, Any?>)?.entries?.mapNotNull { (key, value) ->
            val m = value as? Map<String, Any?> ?: return@mapNotNull null
            val botId = m["botId"] as? String ?: key
            val trustMap = (m["trustByPlayer"] as? Map<String, Any?>)?.entries?.mapNotNull { (pk, pv) ->
                val v = (pv as? Number)?.toInt() ?: return@mapNotNull null
                pk to v
            }?.toMap() ?: emptyMap()
            val grudgeMap = (m["grudgeUntilTurn"] as? Map<String, Any?>)?.entries?.mapNotNull { (pk, pv) ->
                val v = (pv as? Number)?.toInt() ?: return@mapNotNull null
                pk to v
            }?.toMap() ?: emptyMap()
            key to RiskBotMindState(
                botId = botId,
                strategicPlan = m["strategicPlan"] as? String ?: RiskBotStrategicPlan.BALANCED_EXPANSION,
                focusEnemyId = m["focusEnemyId"] as? String,
                tacitAllyIds = (m["tacitAllyIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                alignmentFormedTurn = (m["alignmentFormedTurn"] as? Number)?.toInt() ?: 0,
                lastEvaluatedTurn = (m["lastEvaluatedTurn"] as? Number)?.toInt() ?: 0,
                trustByPlayer = trustMap,
                betrayalTargetId = m["betrayalTargetId"] as? String,
                lastPivotReason = m["lastPivotReason"] as? String ?: "",
                grudgeUntilTurn = grudgeMap,
            )
        }?.toMap() ?: emptyMap()

        val recentAggression = (map["recentAggression"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val attackerId = m["attackerId"] as? String ?: return@mapNotNull null
            val defenderId = m["defenderId"] as? String ?: return@mapNotNull null
            RiskTurnAggression(
                attackerId = attackerId,
                defenderId = defenderId,
                turn = (m["turn"] as? Number)?.toInt() ?: turnNumber,
                attacksCount = (m["attacksCount"] as? Number)?.toInt() ?: 1,
                defenderArmiesLost = (m["defenderArmiesLost"] as? Number)?.toInt() ?: 0,
                territoriesTaken = (m["territoriesTaken"] as? Number)?.toInt() ?: 0,
                brokeContinent = m["brokeContinent"] as? Boolean ?: false,
                hitCapitalOrCity = m["hitCapitalOrCity"] as? Boolean ?: false,
            )
        } ?: emptyList()

        return RiskGameState(
            sessionId = sessionId,
            mode = map["mode"] as? String ?: "ONLINE",
            victoryMode = map["victoryMode"] as? String ?: RiskVictoryMode.WORLD_DOMINATION.name,
            setupStyle = map["setupStyle"] as? String ?: RiskSetupStyle.AUTO_DEAL.name,
            turnNumber = turnNumber,
            activePlayerIndex = (map["activePlayerIndex"] as? Number)?.toInt() ?: 0,
            phase = phase.ifBlank { RiskPhase.REINFORCE.name },
            revision = revision,
            players = players,
            territories = territories,
            cardDeck = (map["cardDeck"] as? List<*>)?.mapNotNull { decodeCard(it as? Map<String, Any?>) } ?: emptyList(),
            discardPile = (map["discardPile"] as? List<*>)?.mapNotNull { decodeCard(it as? Map<String, Any?>) } ?: emptyList(),
            setsTradedCount = (map["setsTradedCount"] as? Number)?.toInt() ?: 0,
            conqueredTerritoryThisTurn = map["conqueredTerritoryThisTurn"] as? Boolean ?: false,
            fortifiedThisTurn = map["fortifiedThisTurn"] as? Boolean ?: false,
            pendingOccupy = pendingOccupy,
            lastBattleReport = battleReport,
            winnerId = map["winnerId"] as? String,
            winReasonEn = map["winReasonEn"] as? String,
            winReasonFa = map["winReasonFa"] as? String,
            battleLog = log,
            turnReinforcements = turnReinforcements,
            defaultBotDifficulty = map["defaultBotDifficulty"] as? String ?: RiskBotDifficulty.MEDIUM.name,
            cityTerritoryIds = cityTerritoryIds,
            capitals = capitals,
            airfields = airfields,
            objectives = objectives,
            pendingAirfieldIsMajor = map["pendingAirfieldIsMajor"] as? Boolean,
            phaseBeforeAirfield = map["phaseBeforeAirfield"] as? String,
            revisedStaticSetup = map["revisedStaticSetup"] as? Boolean ?: false,
            troopLimitPerPlayer = (map["troopLimitPerPlayer"] as? Number)?.toInt() ?: 0,
            activeAttackOriginId = map["activeAttackOriginId"] as? String,
            activeAttackTargetId = map["activeAttackTargetId"] as? String,
            botMinds = botMinds,
            recentAggression = recentAggression,
        )
    }

    private fun encodeCard(card: RiskCard): Map<String, Any> = mutableMapOf<String, Any?>(
        "id" to card.id,
        "territoryId" to card.territoryId,
        "type" to card.type,
        "stars" to card.stars,
    ).filterValues { it != null }.mapValues { it.value!! }

    private fun decodeCard(m: Map<String, Any?>?): RiskCard? {
        if (m == null) return null
        val id = m["id"] as? String ?: return null
        val type = m["type"] as? String ?: "INFANTRY"
        val stars = (m["stars"] as? Number)?.toInt() ?: 1
        return RiskCard(id = id, territoryId = m["territoryId"] as? String, type = type, stars = stars)
    }
}
