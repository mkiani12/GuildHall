package com.example.games.wingspan.model

import com.example.core.theme.WingspanArtPalette
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Moshi JSON codec for Wingspan match states and player actions.
 * Used for local Pass-and-Play auto-save, Nearby P2P JSON sync, and Cloud Firestore rooms.
 */
object WingspanStateCodec {
    private const val ENGINE_TAG = "WINGSPAN_V1"
    private const val HIDDEN_CARD_PREFIX = "hidden_"

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val stateAdapter = moshi.adapter(WingspanStateWire::class.java)
    private val actionAdapter = moshi.adapter(WingspanActionWire::class.java)

    data class DecodedState(
        val state: WingspanMatchState,
        val revision: Int = 0,
    )

    fun encodeState(state: WingspanMatchState, revision: Int = 0): String {
        return stateAdapter.toJson(state.toWire(revision))
    }

    fun decodeEnvelope(json: String): DecodedState? {
        if (json.isBlank()) return null
        return runCatching {
            val wire = stateAdapter.fromJson(json) ?: return null
            DecodedState(state = wire.toDomain(), revision = wire.revision)
        }.getOrNull()
    }

    fun decodeState(json: String): WingspanMatchState? = decodeEnvelope(json)?.state

    fun redactState(state: WingspanMatchState, viewerPlayerId: String?): WingspanMatchState {
        if (state.phase == GamePhase.GAME_OVER) return state
        return state.copy(
            seed = 0L,
            deck = List(state.deck.size) { HIDDEN_CARD_PREFIX + it },
            players = state.players.map { p ->
                if (viewerPlayerId != null && p.id == viewerPlayerId) {
                    p
                } else {
                    p.copy(
                        hand = List(p.hand.size) { HIDDEN_CARD_PREFIX + it },
                        bonusCard = null,
                    )
                }
            },
        )
    }

    fun encodeRedactedState(
        state: WingspanMatchState,
        viewerPlayerId: String?,
        revision: Int = 0,
    ): String = encodeState(redactState(state, viewerPlayerId), revision)

    fun toFirestoreBoardState(state: WingspanMatchState, revision: Int): Map<String, Any> = buildMap {
        put("engine", ENGINE_TAG)
        put("revision", revision.coerceAtLeast(0))
        put("phase", state.phase.name)
        put("turnNumber", (state.actionCounter + 1).coerceIn(1, 500))
        put("round", state.round.coerceIn(1, WingspanRules.ROUNDS))
        put("publicRedacted", true)
        put("stateJson", encodeRedactedState(state, viewerPlayerId = null, revision = revision))
    }

    fun encodePrivateSeatPayloads(
        state: WingspanMatchState,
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
                put("turnNumber", (state.actionCounter + 1).coerceIn(1, 500))
                put("round", state.round.coerceIn(1, WingspanRules.ROUNDS))
                put("stateJson", json)
            }
        }

    fun fromFirestoreBoardState(rawBoardState: Map<String, Any?>?): DecodedState? {
        val stateJson = rawBoardState?.get("stateJson") as? String ?: return null
        val decoded = decodeEnvelope(stateJson) ?: return null
        val mapRevision = (rawBoardState["revision"] as? Number)?.toInt() ?: 0
        return if (mapRevision > decoded.revision) decoded.copy(revision = mapRevision) else decoded
    }

    fun encodeAction(action: WingspanAction): String {
        val wire = when (action) {
            is WingspanAction.PlayBird -> WingspanActionWire(
                type = "PLAY_BIRD",
                cardId = action.cardId,
                habitat = action.habitat.name,
            )
            is WingspanAction.GainFood -> WingspanActionWire(
                type = "GAIN_FOOD",
                dieIndices = action.dieIndices,
                discardCardId = action.discardCardId,
            )
            is WingspanAction.LayEggs -> WingspanActionWire(
                type = "LAY_EGGS",
                allocations = action.allocations,
                payFoodForExtra = action.payFoodForExtra,
            )
            is WingspanAction.DrawCards -> WingspanActionWire(
                type = "DRAW_CARDS",
                trayCardIds = action.trayCardIds,
                discardEggForExtra = action.discardEggForExtra,
            )
        }
        return actionAdapter.toJson(wire)
    }

    fun decodeAction(json: String): WingspanAction? {
        val wire = runCatching { actionAdapter.fromJson(json) }.getOrNull() ?: return null
        return when (wire.type) {
            "PLAY_BIRD" -> {
                val cardId = wire.cardId?.takeIf { it.isNotBlank() } ?: return null
                val habitat = runCatching { Habitat.valueOf(wire.habitat ?: "") }.getOrNull() ?: return null
                WingspanAction.PlayBird(cardId, habitat)
            }
            "GAIN_FOOD" -> WingspanAction.GainFood(
                dieIndices = wire.dieIndices.orEmpty().filter { it in 0..4 }.distinct().take(4),
                discardCardId = wire.discardCardId?.takeIf { it.isNotBlank() },
            )
            "LAY_EGGS" -> WingspanAction.LayEggs(
                allocations = wire.allocations.orEmpty()
                    .filterKeys { it.isNotBlank() }
                    .mapValues { (_, value) -> value.coerceIn(0, 8) }
                    .filterValues { it > 0 },
                payFoodForExtra = wire.payFoodForExtra ?: false,
            )
            "DRAW_CARDS" -> WingspanAction.DrawCards(
                trayCardIds = wire.trayCardIds.orEmpty().filter { it.isNotBlank() }.distinct().take(4),
                discardEggForExtra = wire.discardEggForExtra ?: false,
            )
            else -> null
        }
    }

    private fun WingspanMatchState.toWire(revision: Int): WingspanStateWire = WingspanStateWire(
        matchId = matchId,
        seed = seed,
        expansions = expansions.map { it.name },
        players = players.map { it.toWire() },
        deck = deck,
        tray = tray,
        discard = discard,
        feeder = feeder.map { it.name },
        round = round,
        roundGoals = roundGoals.map { RoundGoalWire(it.type.name, it.mode.name) },
        roundGoalResults = roundGoalResults.map { r ->
            RoundGoalResultWire(
                round = r.round,
                goal = RoundGoalWire(r.goal.type.name, r.goal.mode.name),
                countsByPlayer = r.countsByPlayer,
                pointsByPlayer = r.pointsByPlayer,
            )
        },
        firstPlayerIndex = firstPlayerIndex,
        currentPlayerIndex = currentPlayerIndex,
        actionCounter = actionCounter,
        phase = phase.name,
        log = log.map { LogEntryWire(it.id, it.round, it.actorName, it.messageEn, it.messageFa, it.tone.name) },
        revision = revision,
    )

    private fun WingspanPlayer.toWire(): PlayerWire = PlayerWire(
        id = id,
        name = name,
        avatarId = avatarId,
        colorHex = colorHex,
        isBot = isBot,
        botLevel = botLevel,
        food = food.entries.associate { (k, v) -> k.name to v },
        hand = hand,
        bonusCard = bonusCard?.let { BonusCardWire(it.id, it.category.name, it.pointsPerMatch, it.expansion?.name) },
        birds = Habitat.entries.associate { habitat ->
            habitat.name to row(habitat).map { pb ->
                PlacedBirdWire(pb.id, pb.cardId, pb.eggs, pb.cachedFood, pb.tuckedCards)
            }
        },
        turnsTakenThisRound = turnsTakenThisRound,
        roundGoalPoints = roundGoalPoints,
        nectarSpent = Habitat.entries.associate { it.name to nectarFor(it) },
        tuckedExtraPoints = tuckedExtraPoints,
    )

    private fun WingspanStateWire.toDomain(): WingspanMatchState = WingspanMatchState(
        matchId = matchId.ifBlank { "wingspan_restored" },
        seed = seed,
        expansions = expansions.mapNotNull { runCatching { WingspanExpansion.valueOf(it) }.getOrNull() }.toSet(),
        players = players.map { it.toDomain() },
        deck = deck,
        tray = tray,
        discard = discard,
        feeder = feeder.mapNotNull { runCatching { FoodType.valueOf(it) }.getOrNull() },
        round = round.coerceIn(1, WingspanRules.ROUNDS),
        roundGoals = roundGoals.map { it.toDomain() },
        roundGoalResults = roundGoalResults.map { r ->
            RoundGoalResult(
                round = r.round,
                goal = r.goal.toDomain(),
                countsByPlayer = r.countsByPlayer,
                pointsByPlayer = r.pointsByPlayer,
            )
        },
        firstPlayerIndex = firstPlayerIndex,
        currentPlayerIndex = currentPlayerIndex,
        actionCounter = actionCounter,
        phase = runCatching { GamePhase.valueOf(phase) }.getOrDefault(GamePhase.PLAYING),
        log = log.map { e ->
            WingspanLogEntry(
                id = e.id,
                round = e.round,
                actorName = e.actorName,
                messageEn = e.messageEn,
                messageFa = e.messageFa,
                tone = runCatching { LogTone.valueOf(e.tone) }.getOrDefault(LogTone.INFO),
            )
        },
    )

    private fun PlayerWire.toDomain(): WingspanPlayer = WingspanPlayer(
        id = id,
        name = name,
        avatarId = avatarId,
        colorHex = colorHex,
        isBot = isBot,
        botLevel = botLevel,
        food = food.mapNotNull { (k, v) ->
            runCatching { FoodType.valueOf(k) to v }.getOrNull()
        }.toMap(),
        hand = hand,
        bonusCard = bonusCard?.let { b ->
            val category = runCatching { BonusCategory.valueOf(b.category) }.getOrNull()
            if (category == null) {
                null
            } else {
                BonusCard(
                    id = b.id,
                    category = category,
                    pointsPerMatch = b.pointsPerMatch,
                    expansion = b.expansion?.let { runCatching { WingspanExpansion.valueOf(it) }.getOrNull() },
                )
            }
        },
        birds = Habitat.entries.associateWith { habitat ->
            birds[habitat.name].orEmpty().map { pb ->
                PlacedBird(
                    id = pb.id,
                    cardId = pb.cardId,
                    eggs = pb.eggs,
                    cachedFood = pb.cachedFood,
                    tuckedCards = pb.tuckedCards,
                )
            }
        },
        turnsTakenThisRound = turnsTakenThisRound,
        roundGoalPoints = roundGoalPoints,
        nectarSpent = Habitat.entries.associateWith { habitat -> nectarSpent[habitat.name] ?: 0 },
        tuckedExtraPoints = tuckedExtraPoints,
    )

    private fun RoundGoalWire.toDomain(): RoundGoal = RoundGoal(
        type = runCatching { RoundGoalType.valueOf(type) }.getOrDefault(RoundGoalType.TOTAL_BIRDS),
        mode = runCatching { GoalScoringMode.valueOf(mode) }.getOrDefault(GoalScoringMode.BLUE_PER_TARGET),
    )

    private data class WingspanStateWire(
        val matchId: String,
        val seed: Long = 0L,
        val expansions: List<String> = emptyList(),
        val players: List<PlayerWire> = emptyList(),
        val deck: List<String> = emptyList(),
        val tray: List<String> = emptyList(),
        val discard: List<String> = emptyList(),
        val feeder: List<String> = emptyList(),
        val round: Int = 1,
        val roundGoals: List<RoundGoalWire> = emptyList(),
        val roundGoalResults: List<RoundGoalResultWire> = emptyList(),
        val firstPlayerIndex: Int = 0,
        val currentPlayerIndex: Int = 0,
        val actionCounter: Int = 0,
        val phase: String = GamePhase.PLAYING.name,
        val log: List<LogEntryWire> = emptyList(),
        val revision: Int = 0,
    )

    private data class PlayerWire(
        val id: String,
        val name: String,
        val avatarId: Int = 0,
        val colorHex: Long = WingspanArtPalette.SEAT_COLOR_HEX[0],
        val isBot: Boolean = false,
        val botLevel: Int = 2,
        val food: Map<String, Int> = emptyMap(),
        val hand: List<String> = emptyList(),
        val bonusCard: BonusCardWire? = null,
        val birds: Map<String, List<PlacedBirdWire>> = emptyMap(),
        val turnsTakenThisRound: Int = 0,
        val roundGoalPoints: Int = 0,
        val nectarSpent: Map<String, Int> = emptyMap(),
        val tuckedExtraPoints: Int = 0,
    )

    private data class BonusCardWire(
        val id: String,
        val category: String,
        val pointsPerMatch: Int = 1,
        val expansion: String? = null,
    )

    private data class PlacedBirdWire(
        val id: String,
        val cardId: String,
        val eggs: Int = 0,
        val cachedFood: Int = 0,
        val tuckedCards: Int = 0,
    )

    private data class RoundGoalWire(
        val type: String,
        val mode: String,
    )

    private data class RoundGoalResultWire(
        val round: Int,
        val goal: RoundGoalWire,
        val countsByPlayer: Map<String, Int> = emptyMap(),
        val pointsByPlayer: Map<String, Int> = emptyMap(),
    )

    private data class LogEntryWire(
        val id: Int,
        val round: Int,
        val actorName: String,
        val messageEn: String,
        val messageFa: String = "",
        val tone: String = LogTone.INFO.name,
    )

    private data class WingspanActionWire(
        val type: String,
        val cardId: String? = null,
        val habitat: String? = null,
        val dieIndices: List<Int>? = null,
        val discardCardId: String? = null,
        val allocations: Map<String, Int>? = null,
        val payFoodForExtra: Boolean? = null,
        val trayCardIds: List<String>? = null,
        val discardEggForExtra: Boolean? = null,
    )
}
