package com.example.games.risk.engine

import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskAirfieldToken
import com.example.games.risk.model.RiskAlliancePact
import com.example.games.risk.model.RiskAllianceProposal
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskBattleRoundRoll
import com.example.games.risk.model.RiskBetrayalRecord
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskDiplomacyReason
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskPendingOccupy
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskReinforcementPlacement
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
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

    fun stateToJson(state: RiskGameState): String = stateAdapter.toJson(state)
    fun stateFromJson(json: String): RiskGameState? = runCatching { stateAdapter.fromJson(json) }.getOrNull()

    fun actionToJson(action: RiskAction): String = actionAdapter.toJson(action)
    fun actionFromJson(json: String): RiskAction? = runCatching { actionAdapter.fromJson(json) }.getOrNull()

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
            "targetPlayerId" to action.targetPlayerId,
            "proposalId" to action.proposalId,
            "accept" to action.accept,
            "reasonCode" to action.reasonCode,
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
            targetPlayerId = payload["targetPlayerId"] as? String,
            proposalId = payload["proposalId"] as? String,
            accept = payload["accept"] as? Boolean ?: true,
            reasonCode = payload["reasonCode"] as? String,
        )
    }

    fun encodeStateToFirestoreMap(state: RiskGameState): Map<String, Any> {
        val playersList = state.players.map { p ->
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
                "cards" to p.cards.map { encodeCard(it) },
                "secretMissionId" to p.secretMissionId,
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
            "cardDeck" to state.cardDeck.map { encodeCard(it) },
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
                    "roundRolls" to it.roundRolls.takeLast(40).map { r ->
                        mapOf(
                            "round" to r.round,
                            "attackerDice" to r.attackerDice,
                            "defenderDice" to r.defenderDice,
                            "attackerLosses" to r.attackerLosses,
                            "defenderLosses" to r.defenderLosses,
                            "attackerArmiesAfter" to r.attackerArmiesAfter,
                            "defenderArmiesAfter" to r.defenderArmiesAfter,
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
                mutableMapOf<String, Any?>(
                    "id" to obj.id,
                    "tier" to obj.tier,
                    "type" to obj.type,
                    "rewardType" to obj.rewardType,
                    "claimedByPlayerId" to obj.claimedByPlayerId,
                    "claimedTurn" to obj.claimedTurn,
                ).filterValues { it != null }.mapValues { it.value!! }
            },
            "pendingAirfieldIsMajor" to state.pendingAirfieldIsMajor,
            "phaseBeforeAirfield" to state.phaseBeforeAirfield,
            "activeAttackOriginId" to state.activeAttackOriginId,
            "activeAttackTargetId" to state.activeAttackTargetId,
            "alliances" to state.alliances.map { pact ->
                mutableMapOf<String, Any?>(
                    "playerAId" to pact.playerAId,
                    "playerBId" to pact.playerBId,
                    "targetPlayerId" to pact.targetPlayerId,
                    "formedTurn" to pact.formedTurn,
                    "reasonCode" to pact.reasonCode,
                ).filterValues { it != null }.mapValues { it.value!! }
            },
            "allianceProposals" to state.allianceProposals.map { prop ->
                mutableMapOf<String, Any?>(
                    "id" to prop.id,
                    "fromPlayerId" to prop.fromPlayerId,
                    "toPlayerId" to prop.toPlayerId,
                    "targetPlayerId" to prop.targetPlayerId,
                    "proposedTurn" to prop.proposedTurn,
                    "reasonCode" to prop.reasonCode,
                ).filterValues { it != null }.mapValues { it.value!! }
            },
            "betrayals" to state.betrayals.takeLast(30).map { rec ->
                mapOf(
                    "betrayerId" to rec.betrayerId,
                    "victimId" to rec.victimId,
                    "turn" to rec.turn,
                    "reasonCode" to rec.reasonCode,
                )
            },
            "diplomacyCooldowns" to state.diplomacyCooldowns,
            "lastProposalTurnByPlayer" to state.lastProposalTurnByPlayer,
        )
        return raw.filterValues { it != null }.mapValues { it.value!! }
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

        val alliances = (map["alliances"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val playerAId = m["playerAId"] as? String ?: return@mapNotNull null
            val playerBId = m["playerBId"] as? String ?: return@mapNotNull null
            RiskAlliancePact(
                playerAId = playerAId,
                playerBId = playerBId,
                targetPlayerId = m["targetPlayerId"] as? String,
                formedTurn = (m["formedTurn"] as? Number)?.toInt() ?: 1,
                reasonCode = m["reasonCode"] as? String ?: RiskDiplomacyReason.STOP_LEADER,
            )
        } ?: emptyList()

        val allianceProposals = (map["allianceProposals"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val id = m["id"] as? String ?: return@mapNotNull null
            val fromId = m["fromPlayerId"] as? String ?: return@mapNotNull null
            val toId = m["toPlayerId"] as? String ?: return@mapNotNull null
            RiskAllianceProposal(
                id = id,
                fromPlayerId = fromId,
                toPlayerId = toId,
                targetPlayerId = m["targetPlayerId"] as? String,
                proposedTurn = (m["proposedTurn"] as? Number)?.toInt() ?: 1,
                reasonCode = m["reasonCode"] as? String ?: RiskDiplomacyReason.STOP_LEADER,
            )
        } ?: emptyList()

        val betrayals = (map["betrayals"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<String, Any?> ?: return@mapNotNull null
            val betrayerId = m["betrayerId"] as? String ?: return@mapNotNull null
            val victimId = m["victimId"] as? String ?: return@mapNotNull null
            RiskBetrayalRecord(
                betrayerId = betrayerId,
                victimId = victimId,
                turn = (m["turn"] as? Number)?.toInt() ?: turnNumber,
                reasonCode = m["reasonCode"] as? String ?: RiskDiplomacyReason.OPPORTUNISTIC_BETRAYAL,
            )
        } ?: emptyList()

        val diplomacyCooldowns = (map["diplomacyCooldowns"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val turnVal = (v as? Number)?.toInt() ?: return@mapNotNull null
            k to turnVal
        }?.toMap() ?: emptyMap()

        val lastProposalTurnByPlayer = (map["lastProposalTurnByPlayer"] as? Map<String, Any?>)?.entries?.mapNotNull { (k, v) ->
            val turnVal = (v as? Number)?.toInt() ?: return@mapNotNull null
            k to turnVal
        }?.toMap() ?: emptyMap()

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
            activeAttackOriginId = map["activeAttackOriginId"] as? String,
            activeAttackTargetId = map["activeAttackTargetId"] as? String,
            alliances = alliances,
            allianceProposals = allianceProposals,
            betrayals = betrayals,
            diplomacyCooldowns = diplomacyCooldowns,
            lastProposalTurnByPlayer = lastProposalTurnByPlayer,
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
