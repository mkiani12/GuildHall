package com.example.games.risk.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.preparation.GamePreparationState
import com.example.core.preparation.PreparationPhase
import com.example.core.preparation.PreparationSeatState
import com.example.core.profile.PlayerNameUtils
import com.example.games.risk.model.RiskAction
import com.example.games.risk.model.RiskActionOutcome
import com.example.games.risk.model.RiskActionTypes
import com.example.games.risk.model.RiskAirfieldToken
import com.example.games.risk.model.RiskBattleReport
import com.example.games.risk.model.RiskBattleRoundRoll
import com.example.games.risk.model.RiskBotDifficulty
import com.example.games.risk.model.RiskBotMindState
import com.example.games.risk.model.RiskCard
import com.example.games.risk.model.RiskCardType
import com.example.games.risk.model.RiskContinent
import com.example.games.risk.model.RiskGameState
import com.example.games.risk.model.RiskLogEntry
import com.example.games.risk.model.RiskMissionKind
import com.example.games.risk.model.RiskObjectiveCard
import com.example.games.risk.model.RiskObjectiveTier
import com.example.games.risk.model.RiskObjectiveType
import com.example.games.risk.model.RiskPendingOccupy
import com.example.games.risk.model.RiskPhase
import com.example.games.risk.model.RiskPlayerState
import com.example.games.risk.model.RiskReinforcementPlacement
import com.example.games.risk.model.RiskRewardType
import com.example.games.risk.model.RiskSetupStyle
import com.example.games.risk.model.RiskTerritoryState
import com.example.games.risk.model.RiskTurnAggression
import com.example.games.risk.model.RiskVictoryMode
import java.util.UUID
import kotlin.random.Random

/**
 * Pure, deterministic Risk: Global Conquest rules engine.
 * Covers Classic World Domination, Secret Missions, and the official 2008 Risk: Revised Edition
 * (Command Room: Star-only cards, Cities & Capitals, 8 Shared Objectives, 8 Hidden Rewards, Airfields).
 */
object RiskEngine {

    const val MAX_HAND_BEFORE_FORCED_TRADE = 5
    const val MATCHING_CARD_TERRITORY_BONUS = 2
    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS // 1 minute 30 seconds
    const val BOT_REASON_DISCONNECT_TIMEOUT = "DISCONNECT_TIMEOUT"
    const val BOT_REASON_HOST_KICKED = "HOST_KICKED"
    const val REVISED_OBJECTIVES_TO_WIN = 3
    const val REVISED_MIN_TRADE_STARS = 2
    const val REVISED_MAX_TRADE_STARS = 10

    /** Official 2008 Risk Revised Edition Star-to-Troop payout ladder (2★ to 10★). */
    val REVISED_STAR_PAYOUT: Map<Int, Int> = mapOf(
        2 to 2,
        3 to 4,
        4 to 7,
        5 to 10,
        6 to 13,
        7 to 17,
        8 to 21,
        9 to 25,
        10 to 30,
    )

    fun revisedStarTradeBonus(stars: Int): Int = REVISED_STAR_PAYOUT[stars] ?: 0

    fun mustForceCardTrade(state: RiskGameState, player: RiskPlayerState): Boolean =
        !state.isRevisedMode() &&
            player.cards.size >= MAX_HAND_BEFORE_FORCED_TRADE &&
            state.remainingTroopSupplyForDraft(player.id) > 0

    private fun capByTroopSupply(state: RiskGameState, playerId: String, requested: Int): Int {
        if (requested <= 0) return 0
        val supplyLeft = state.remainingTroopSupplyForDraft(playerId)
        return requested.coerceAtMost(supplyLeft).coerceAtLeast(0)
    }

    fun startingArmiesPerPlayer(playerCount: Int): Int = when (playerCount.coerceIn(2, 6)) {
        2 -> 40
        3 -> 35
        4 -> 30
        5 -> 25
        else -> 20
    }

    /**
     * Classic escalating Risk set bonus ladder:
     * Set #1 -> 4, #2 -> 6, #3 -> 8, #4 -> 10, #5 -> 12, #6 -> 15, #7 -> 20, #8 -> 25, ... (+5 each)
     */
    fun nextCardSetBonus(setsAlreadyTraded: Int): Int {
        val nextIndex = setsAlreadyTraded + 1
        return when (nextIndex) {
            1 -> 4
            2 -> 6
            3 -> 8
            4 -> 10
            5 -> 12
            else -> 15 + (nextIndex - 6) * 5
        }
    }

    /**
     * Computes the live Risk map colors while preparation is in progress.
     *
     * A commander who has already picked a color is strictly locked to that exact choice.
     * Commanders who have not picked yet use their prep state's current color, which is updated
     * immediately on a color swap, so the live board always has unique team colors that match
     * what the draft UI and turn-order footer show.
     */
    @Suppress("UNUSED_PARAMETER")
    fun resolvePreparationBoardColors(
        prep: GamePreparationState,
        currentPlayers: List<RiskPlayerState>,
    ): Map<String, Int> {
        val resolved = LinkedHashMap<String, Int>(prep.seats.size)
        for (seat in prep.seats) {
            // The draft state is authoritative: chosen colors are locked, while waiting seats
            // carry their current color (including any immediate swap when another color was
            // picked). The map therefore always shows six distinct, stable team colors.
            val colorIndex = seat.chosenColorIndex?.coerceIn(0, 5)
                ?: seat.initialColorIndex.coerceIn(0, 5)
            resolved[seat.seatId] = colorIndex
        }
        return resolved
    }

    /**
     * Recolors the live board while the preparation stage is still running.
     * Territory ownership is untouched, so the map visibly follows each drafted color.
     * Returns the same instance when nothing changed to avoid needless syncs/recompositions.
     */
    fun applyPreparationColors(
        state: RiskGameState,
        colorsBySeatId: Map<String, Int>,
    ): RiskGameState {
        if (colorsBySeatId.isEmpty()) return state
        var changed = false
        val recolored = state.players.map { player ->
            val requested = colorsBySeatId[player.id] ?: return@map player
            val normalized = requested.coerceIn(0, 5)
            if (normalized == player.colorIndex) {
                player
            } else {
                changed = true
                player.copy(colorIndex = normalized)
            }
        }
        if (!changed) return state
        return state.copy(
            players = recolored,
            revision = state.revision + 1,
        )
    }

    private data class StaticRevisedBoard(
        val territories: Map<String, RiskTerritoryState>,
        val capitals: Map<String, String>,
    )

    private fun buildStaticRevisedBoard(
        chart: RiskRevisedStaticSetups.StaticSetupChart,
        slotAssignment: Map<RiskRevisedStaticSetups.RevisedChartColor, RiskPlayerState>,
    ): StaticRevisedBoard {
        val territories = LinkedHashMap<String, RiskTerritoryState>(RiskWorldAtlas.territories.size)
        for (slot in chart.turnOrder) {
            val owner = slotAssignment[slot] ?: continue
            chart.deployments[slot].orEmpty().forEach { (territoryId, armyCount) ->
                territories[territoryId] = RiskTerritoryState(
                    territoryId = territoryId,
                    ownerId = owner.id,
                    armies = armyCount,
                )
            }
        }
        val capitals = chart.turnOrder.mapNotNull { slot ->
            val owner = slotAssignment[slot] ?: return@mapNotNull null
            val capitalId = chart.capitals[slot] ?: return@mapNotNull null
            owner.id to capitalId
        }.toMap()
        return StaticRevisedBoard(territories, capitals)
    }

    private fun redealStaticStartingCards(
        chart: RiskRevisedStaticSetups.StaticSetupChart,
        slotAssignment: Map<RiskRevisedStaticSetups.RevisedChartColor, RiskPlayerState>,
        currentPlayers: List<RiskPlayerState>,
        cardDeck: List<RiskCard>,
    ): Pair<Map<String, List<RiskCard>>, List<RiskCard>> {
        // Static setup hologram cards belong to the printed chart slot, not to the seat that
        // happened to hold that slot before the color draft. Re-deal the opening hand pool so the
        // commander who drafted the slot receives its printed opening card count.
        val pool = currentPlayers.flatMap { it.cards }.toMutableList()
        val handsByOwner = HashMap<String, List<RiskCard>>(currentPlayers.size)
        for (slot in chart.turnOrder) {
            val owner = slotAssignment[slot] ?: continue
            val wanted = (chart.startingCards[slot] ?: 0).coerceAtLeast(0).coerceAtMost(pool.size)
            handsByOwner[owner.id] = if (wanted > 0) {
                val hand = pool.subList(0, wanted).toList()
                pool.subList(0, wanted).clear()
                hand
            } else {
                emptyList()
            }
        }
        currentPlayers.forEach { player ->
            if (player.id !in handsByOwner) handsByOwner[player.id] = player.cards
        }
        val updatedDeck = if (pool.isEmpty()) cardDeck else pool + cardDeck
        return handsByOwner to updatedDeck
    }

    /**
     * Projects printed static-setup chart slots during a color draft.
     *
     * Drafted colors claim their matching printed slot first so the commander who actually chose
     * a color always sees the matching chart position, even while a still-unpicked commander
     * temporarily shares that lobby color. Waiting commanders then keep a matching lobby-color
     * slot when it is still open, and the remainder fill in projected turn order (identical to
     * the final launch assignment once every color is locked in).
     */
    private fun assignPreparationChartSlots(
        players: List<RiskPlayerState>,
        slotOrder: List<RiskRevisedStaticSetups.RevisedChartColor>,
        chosenSeatIds: Set<String>,
        colorIndexOf: (RiskPlayerState) -> Int,
    ): Map<RiskRevisedStaticSetups.RevisedChartColor, RiskPlayerState> {
        val assigned = LinkedHashMap<RiskRevisedStaticSetups.RevisedChartColor, RiskPlayerState>()
        val usedIds = HashSet<String>()

        for (slot in slotOrder) {
            val match = players.firstOrNull { player ->
                player.id in chosenSeatIds && player.id !in usedIds &&
                    colorIndexOf(player) == slot.guildHallColorIndex
            }
            if (match != null) {
                assigned[slot] = match
                usedIds += match.id
            }
        }
        for (slot in slotOrder) {
            if (slot in assigned) continue
            val match = players.firstOrNull { player ->
                player.id !in chosenSeatIds && player.id !in usedIds &&
                    colorIndexOf(player) == slot.guildHallColorIndex
            }
            if (match != null) {
                assigned[slot] = match
                usedIds += match.id
            }
        }
        val remainingPlayers = players.filter { it.id !in usedIds }.iterator()
        for (slot in slotOrder) {
            if (slot !in assigned && remainingPlayers.hasNext()) {
                val next = remainingPlayers.next()
                assigned[slot] = next
                usedIds += next.id
            }
        }
        return assigned
    }

    private fun projectedTurnOrderPlayers(
        prep: GamePreparationState,
        playersById: Map<String, RiskPlayerState>,
    ): List<RiskPlayerState>? {
        if (prep.phaseEnum() == PreparationPhase.DICE_ROLL_OFF) return null
        val total = prep.seats.size
        if (prep.seats.any { it.finalTurnOrder == null && it.resolvedPickRank == null }) return null
        val orderedSeats = prep.seats.sortedWith(
            compareBy<PreparationSeatState> { seat ->
                seat.finalTurnOrder ?: (total - (seat.resolvedPickRank ?: total) + 1)
            }.thenBy { it.resolvedPickRank ?: Int.MAX_VALUE },
        )
        val ordered = orderedSeats.mapNotNull { playersById[it.seatId] }
        return if (ordered.size == playersById.size) ordered else null
    }

    /**
     * Reassigns territory ownership so each color team keeps the exact territory distribution it
     * was dealt at match creation even when drafting swaps colors between commanders.
     *
     * Before the draft each seat owns one color and its territory set. When a picker takes a
     * waiting commander's color, the two colors swap; the territory sets follow the colors, not
     * the seats. That way picking blue gives the picker the blue team's territories and leaves
     * every team's colored map area unchanged.
     */
    private fun remapTerritoriesByColor(
        state: RiskGameState,
        resolvedColors: Map<String, Int>,
    ): Map<String, RiskTerritoryState> {
        if (state.territories.isEmpty()) return state.territories
        val oldPlayers = state.players
        val newHolderByColor = resolvedColors.entries.groupBy({ it.value }, { it.key })
        if (newHolderByColor.values.any { it.size != 1 }) return state.territories
        val newOwnerByOldOwner = HashMap<String, String>(oldPlayers.size)
        for (player in oldPlayers) {
            val newOwner = newHolderByColor[player.colorIndex]?.singleOrNull() ?: continue
            if (newOwner != player.id) newOwnerByOldOwner[player.id] = newOwner
        }
        if (newOwnerByOldOwner.isEmpty()) return state.territories
        var changed = false
        val remapped = state.territories.mapValues { (_, territory) ->
            val mapped = territory.ownerId?.let { newOwnerByOldOwner[it] }
            if (mapped != null && mapped != territory.ownerId) {
                changed = true
                territory.copy(ownerId = mapped)
            } else {
                territory
            }
        }
        return if (changed) remapped else state.territories
    }

    /**
     * Projects one authoritative preparation update onto the live provisional match while the
     * draft is still running so the board players study behind the preparation panel is the exact
     * board they start with.
     *
     * - Drafted/remaining colors always feed the live players.
     * - Territory ownership follows the color teams: taking another commander's color claims that
     *   color's existing territory distribution, while the displaced commander takes the picker's
     *   previous color and territories. The map's colored territory regions never reshuffle.
     * - Static Revised setups also project their printed chart slots (territories, capitals and
     *   chart stats) from the draft's final pick order + resolved colors instead of reshuffling
     *   owners at launch.
     * - At ORDER_REVEAL the player list is already in final turn order and the opening
     *   reinforcement pool belongs to the commander who will actually open the war.
     */
    fun applyPreparationUpdate(
        state: RiskGameState,
        prep: GamePreparationState,
    ): RiskGameState {
        val resolvedColors = resolvePreparationBoardColors(prep, state.players)
        val recoloredPlayers = state.players.map { player ->
            val requested = resolvedColors[player.id]?.coerceIn(0, 5)
            if (requested == null || requested == player.colorIndex) player
            else player.copy(colorIndex = requested)
        }
        val playersById = recoloredPlayers.associateBy { it.id }
        val projectedOrder = projectedTurnOrderPlayers(prep, playersById)
        val isReveal = prep.phaseEnum() == PreparationPhase.ORDER_REVEAL
        // Keep the roster, map legend and turn order aligned with the drafted final order from
        // the very first color pick, not only once ORDER_REVEAL begins.
        val orderedPlayers = projectedOrder ?: recoloredPlayers

        val isStaticRevised = state.isRevisedMode() &&
            state.revisedStaticSetup &&
            RiskRevisedStaticSetups.supportsPlayerCount(state.players.size)

        if (!isStaticRevised) {
            val remappedTerritories = remapTerritoriesByColor(state, resolvedColors)
            val boardForProjection = if (remappedTerritories === state.territories) {
                state
            } else {
                state.copy(territories = remappedTerritories)
            }
            val updatedPlayers = if (isReveal) {
                projectRevealEntry(boardForProjection, orderedPlayers)
            } else {
                orderedPlayers
            }
            if (updatedPlayers == state.players && remappedTerritories === state.territories) {
                return state
            }
            return state.copy(
                players = updatedPlayers,
                territories = remappedTerritories,
                revision = state.revision + 1,
            )
        }

        val chart = RiskRevisedStaticSetups.chartForPlayerCount(state.players.size)!!
        val assignmentOrder = projectedOrder ?: recoloredPlayers
        val chosenSeatIds = prep.seats
            .filter { it.chosenColorIndex != null }
            .map { it.seatId }
            .toSet()
        val slotAssignment = assignPreparationChartSlots(
            players = assignmentOrder,
            slotOrder = chart.turnOrder,
            chosenSeatIds = chosenSeatIds,
            colorIndexOf = { it.colorIndex },
        )
        val staticBoard = buildStaticRevisedBoard(chart, slotAssignment)
        val firstPlayerId = assignmentOrder.firstOrNull()?.id
        val basePlayers = orderedPlayers.map { player ->
            player.copy(
                continentsHeldPeak = controlledContinentsFor(staticBoard.territories, player.id).size,
                startingZeroContinents = zeroContinentsFor(staticBoard.territories, player.id),
                fortifiesRemainingThisTurn = 1,
                citiesConqueredThisTurn = 0,
                territoriesConqueredThisTurn = 0,
                hasClaimedObjectiveThisTurn = false,
            )
        }
        val transitionState = state.copy(
            players = basePlayers,
            territories = staticBoard.territories,
            capitals = staticBoard.capitals,
        )
        val updatedPlayers = basePlayers.map { player ->
            val reinforcements = if (player.id == firstPlayerId) {
                val rawBonus = calculateTurnReinforcements(transitionState, player.id).total
                capByTroopSupply(transitionState, player.id, rawBonus)
            } else {
                0
            }
            if (player.reinforcementsRemaining == reinforcements) player
            else player.copy(reinforcementsRemaining = reinforcements)
        }
        if (updatedPlayers == state.players &&
            staticBoard.territories == state.territories &&
            staticBoard.capitals == state.capitals
        ) {
            return state
        }
        return state.copy(
            players = updatedPlayers,
            territories = staticBoard.territories,
            capitals = staticBoard.capitals,
            revision = state.revision + 1,
        )
    }

    private fun projectRevealEntry(
        state: RiskGameState,
        orderedPlayers: List<RiskPlayerState>,
    ): List<RiskPlayerState> {
        if (orderedPlayers.isEmpty()) return orderedPlayers
        val isRevised = state.isRevisedMode()
        val isManualDraft = !isRevised && state.setupStyleEnum() == RiskSetupStyle.MANUAL_DRAFT
        val startingArmies = startingArmiesPerPlayer(orderedPlayers.size)
        return when {
            isManualDraft -> orderedPlayers.map { player ->
                if (player.reinforcementsRemaining == startingArmies) player
                else player.copy(reinforcementsRemaining = startingArmies)
            }
            isRevised -> orderedPlayers.map { player ->
                if (player.reinforcementsRemaining == 0) player
                else player.copy(reinforcementsRemaining = 0)
            }
            else -> {
                val firstPlayer = orderedPlayers.first()
                val transitionState = state.copy(players = orderedPlayers)
                val rawFirstBonus = calculateTurnReinforcements(
                    territories = state.territories,
                    playerId = firstPlayer.id,
                ).total
                val firstTurnBonus = capByTroopSupply(transitionState, firstPlayer.id, rawFirstBonus)
                orderedPlayers.map { player ->
                    val reinforcements = if (player.id == firstPlayer.id) firstTurnBonus else 0
                    if (player.reinforcementsRemaining == reinforcements) player
                    else player.copy(reinforcementsRemaining = reinforcements)
                }
            }
        }
    }

    /**
     * Applies the finished preparation draft (final turn order + colors) to the live match that was
     * already created and shown behind the draft panel. Ownership stays on the same map — only the
     * player order, colors, phase entry state, and first-turn reinforcements are finalized.
     */
    fun applyPreparedTurnOrder(
        state: RiskGameState,
        orderedSeats: List<LobbySeat>,
    ): RiskGameState {
        require(orderedSeats.size == state.players.size) {
            "Preparation completed with ${orderedSeats.size} seats but the match has ${state.players.size} players."
        }
        val seatById = orderedSeats.associateBy { it.id }
        require(seatById.size == orderedSeats.size) { "Duplicate seat ids in prepared turn order." }
        val orderedPlayers = orderedSeats.map { seat ->
            state.players.firstOrNull { it.id == seat.id }
                ?: error("Prepared seat ${seat.id} is not part of the live match.")
        }
        val recoloredPlayers = orderedPlayers.map { player ->
            val seat = seatById.getValue(player.id)
            val seatColor = seat.colorIndex.coerceIn(0, 5)
            val safeName = seat.name.ifBlank { player.name }
            if (seatColor == player.colorIndex &&
                safeName == player.name &&
                seat.avatarId == player.avatarId
            ) {
                player
            } else {
                player.copy(
                    colorIndex = seatColor,
                    name = safeName,
                    avatarId = seat.avatarId,
                )
            }
        }
        val firstPlayer = recoloredPlayers.first()
        val isRevised = state.isRevisedMode()
        val isStaticRevised = isRevised &&
            state.revisedStaticSetup &&
            RiskRevisedStaticSetups.supportsPlayerCount(recoloredPlayers.size)
        val isManualDraft = !isRevised && state.setupStyleEnum() == RiskSetupStyle.MANUAL_DRAFT
        val startingArmies = startingArmiesPerPlayer(recoloredPlayers.size)

        var finalizedTerritories = state.territories
        var finalizedCapitals = state.capitals
        var finalizedCardDeck = state.cardDeck
        val nextPhase: RiskPhase
        val finalizedPlayers: List<RiskPlayerState>
        when {
            isManualDraft -> {
                nextPhase = RiskPhase.SETUP_CLAIM
                finalizedPlayers = recoloredPlayers.map { player ->
                    player.copy(reinforcementsRemaining = startingArmies)
                }
            }
            isStaticRevised -> {
                val chart = RiskRevisedStaticSetups.chartForPlayerCount(recoloredPlayers.size)!!
                val slotAssignment = RiskRevisedStaticSetups.assignPlayersToChartSlots(
                    players = recoloredPlayers,
                    slotOrder = chart.turnOrder,
                    colorIndexOf = { it.colorIndex },
                )
                val staticBoard = buildStaticRevisedBoard(chart, slotAssignment)
                finalizedTerritories = staticBoard.territories
                finalizedCapitals = staticBoard.capitals
                val (cardsByOwner, redealtDeck) = redealStaticStartingCards(
                    chart = chart,
                    slotAssignment = slotAssignment,
                    currentPlayers = state.players,
                    cardDeck = state.cardDeck,
                )
                finalizedCardDeck = redealtDeck
                nextPhase = RiskPhase.REINFORCE
                val baseStaticPlayers = recoloredPlayers.map { player ->
                    player.copy(
                        reinforcementsRemaining = 0,
                        cards = cardsByOwner[player.id] ?: player.cards,
                        continentsHeldPeak = controlledContinentsFor(finalizedTerritories, player.id).size,
                        startingZeroContinents = zeroContinentsFor(finalizedTerritories, player.id),
                        fortifiesRemainingThisTurn = 1,
                        citiesConqueredThisTurn = 0,
                        territoriesConqueredThisTurn = 0,
                        hasClaimedObjectiveThisTurn = false,
                    )
                }
                val transitionState = state.copy(
                    players = baseStaticPlayers,
                    territories = finalizedTerritories,
                    capitals = finalizedCapitals,
                )
                val firstRawBonus = calculateTurnReinforcements(transitionState, firstPlayer.id).total
                val firstCappedBonus = capByTroopSupply(transitionState, firstPlayer.id, firstRawBonus)
                finalizedPlayers = baseStaticPlayers.mapIndexed { index, player ->
                    if (index == 0) player.copy(reinforcementsRemaining = firstCappedBonus) else player
                }
            }
            isRevised -> {
                nextPhase = RiskPhase.SETUP_CAPITALS
                finalizedPlayers = recoloredPlayers.map { player ->
                    player.copy(reinforcementsRemaining = 0)
                }
            }
            else -> {
                nextPhase = RiskPhase.REINFORCE
                val transitionState = state.copy(players = recoloredPlayers)
                val rawFirstBonus = calculateTurnReinforcements(
                    territories = state.territories,
                    playerId = firstPlayer.id,
                ).total
                val firstTurnBonus = capByTroopSupply(transitionState, firstPlayer.id, rawFirstBonus)
                finalizedPlayers = recoloredPlayers.mapIndexed { index, player ->
                    player.copy(reinforcementsRemaining = if (index == 0) firstTurnBonus else 0)
                }
            }
        }

        val readyLog = RiskLogEntry(
            id = "log_prep_${state.revision + 1}",
            turn = 1,
            summary = "Preparation complete — ${firstPlayer.name} wins the draft and opens the war.",
            category = "INFO",
        )

        return withRefreshedActiveBotMind(
            state.copy(
                phase = nextPhase.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                revision = state.revision + 1,
                players = finalizedPlayers,
                territories = finalizedTerritories,
                capitals = finalizedCapitals,
                cardDeck = finalizedCardDeck,
                conqueredTerritoryThisTurn = false,
                fortifiedThisTurn = false,
                pendingOccupy = null,
                lastBattleReport = null,
                winnerId = null,
                winReasonEn = null,
                winReasonFa = null,
                activeAttackOriginId = null,
                activeAttackTargetId = null,
                turnReinforcements = emptyList(),
                battleLog = state.battleLog + readyLog,
            ),
        )
    }

    fun createNewMatch(
        seats: List<LobbySeat>,
        mode: GameMode,
        victoryMode: RiskVictoryMode = RiskVictoryMode.WORLD_DOMINATION,
        setupStyle: RiskSetupStyle = RiskSetupStyle.AUTO_DEAL,
        defaultBotDifficulty: RiskBotDifficulty = RiskBotDifficulty.MEDIUM,
        sessionId: String = "risk_${UUID.randomUUID().toString().take(8)}",
        random: Random = Random.Default,
        revisedStaticSetup: Boolean = false,
        troopLimitPerPlayer: Int = 0,
    ): RiskGameState {
        require(seats.size in 2..6) { "Risk supports 2 to 6 players." }
        val isRevised = victoryMode == RiskVictoryMode.REVISED_COMMAND_ROOM
        val safeTroopLimit = troopLimitPerPlayer.coerceAtLeast(0)
        val useStaticRevisedSetup = isRevised &&
            revisedStaticSetup &&
            RiskRevisedStaticSetups.supportsPlayerCount(seats.size)
        val startArmies = startingArmiesPerPlayer(seats.size)
        val shuffledMissions = RiskWorldAtlas.secretMissions.shuffled(random)
        val cardDeck = if (isRevised) {
            RiskWorldAtlas.buildRevisedStarCardDeck().shuffled(random)
        } else {
            RiskWorldAtlas.buildStandardCardDeck().shuffled(random)
        }

        val rawPlayers = seats.mapIndexed { idx, seat ->
            val resolvedDifficulty = seat.botDifficulty?.let { RiskBotDifficulty.fromNameSafe(it).name }
                ?: defaultBotDifficulty.name
            RiskPlayerState(
                id = seat.id,
                name = seat.name.ifBlank { "Commander ${idx + 1}" },
                colorIndex = seat.colorIndex.coerceIn(0, 5),
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                botDifficulty = resolvedDifficulty,
                originalHumanSeat = !seat.isBot,
                reinforcementsRemaining = startArmies,
                secretMissionId = if (victoryMode == RiskVictoryMode.SECRET_MISSIONS) {
                    shuffledMissions[idx % shuffledMissions.size].id
                } else null,
            )
        }
        val basePlayers = PlayerNameUtils.deduplicateNames(
            items = rawPlayers,
            nameSelector = { it.name },
            fallbackPrefix = "Commander",
            updater = { player, finalName -> player.copy(name = finalName) },
        )

        if (useStaticRevisedSetup) {
            val chart = RiskRevisedStaticSetups.chartForPlayerCount(seats.size)!!
            val slotAssignment = RiskRevisedStaticSetups.assignPlayersToChartSlots(
                players = basePlayers,
                slotOrder = chart.turnOrder,
                colorIndexOf = { it.colorIndex },
            )
            val territoriesMap = mutableMapOf<String, RiskTerritoryState>()
            for (slot in chart.turnOrder) {
                val owner = slotAssignment[slot] ?: continue
                chart.deployments[slot].orEmpty().forEach { (territoryId, armyCount) ->
                    territoriesMap[territoryId] = RiskTerritoryState(
                        territoryId = territoryId,
                        ownerId = owner.id,
                        armies = armyCount,
                    )
                }
            }
            val prePlacedCapitals = chart.turnOrder.mapNotNull { slot ->
                val owner = slotAssignment[slot] ?: return@mapNotNull null
                val capitalId = chart.capitals[slot] ?: return@mapNotNull null
                owner.id to capitalId
            }.toMap()

            val cities = RiskRevisedStaticSetups.OFFICIAL_CITIES
            val minorRewards = RiskRewardType.minorRewards.shuffled(random)
            val majorRewards = RiskRewardType.majorRewards.shuffled(random)
            val dealtObjectives = RiskRevisedStaticSetups.OFFICIAL_MINOR_OBJECTIVES.mapIndexed { idx, objType ->
                RiskObjectiveCard(
                    id = "obj_minor_${idx + 1}",
                    tier = RiskObjectiveTier.MINOR.name,
                    type = objType.name,
                    rewardType = minorRewards[idx % minorRewards.size].name,
                )
            } + RiskRevisedStaticSetups.OFFICIAL_MAJOR_OBJECTIVES.mapIndexed { idx, objType ->
                RiskObjectiveCard(
                    id = "obj_major_${idx + 1}",
                    tier = RiskObjectiveTier.MAJOR.name,
                    type = objType.name,
                    rewardType = majorRewards[idx % majorRewards.size].name,
                )
            }

            val remainingDeck = cardDeck.toMutableList()
            val dealtPlayers = chart.turnOrder.mapNotNull { slot ->
                val basePlayer = slotAssignment[slot] ?: return@mapNotNull null
                val startCardCount = (chart.startingCards[slot] ?: 0).coerceAtMost(remainingDeck.size)
                val drawnCards = List(startCardCount) { remainingDeck.removeAt(0) }
                basePlayer.copy(
                    reinforcementsRemaining = 0,
                    cards = drawnCards,
                    continentsHeldPeak = controlledContinentsFor(territoriesMap, basePlayer.id).size,
                    startingZeroContinents = zeroContinentsFor(territoriesMap, basePlayer.id),
                    fortifiesRemainingThisTurn = 1,
                    citiesConqueredThisTurn = 0,
                    territoriesConqueredThisTurn = 0,
                    hasClaimedObjectiveThisTurn = false,
                )
            }

            val firstPlayer = dealtPlayers.first()
            val baseTempState = RiskGameState(
                sessionId = sessionId,
                mode = mode.name,
                victoryMode = victoryMode.name,
                setupStyle = RiskSetupStyle.AUTO_DEAL.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                phase = RiskPhase.REINFORCE.name,
                revision = 1,
                players = dealtPlayers,
                territories = territoriesMap,
                cardDeck = remainingDeck,
                defaultBotDifficulty = defaultBotDifficulty.name,
                cityTerritoryIds = cities,
                capitals = prePlacedCapitals,
                airfields = emptyList(),
                objectives = dealtObjectives,
                revisedStaticSetup = true,
                troopLimitPerPlayer = safeTroopLimit,
            )
            val firstBreakdown = calculateTurnReinforcements(baseTempState, firstPlayer.id)
            val cappedFirstReinforcements = capByTroopSupply(baseTempState, firstPlayer.id, firstBreakdown.total)
            val readyPlayers = dealtPlayers.mapIndexed { idx, p ->
                if (idx == 0) p.copy(reinforcementsRemaining = cappedFirstReinforcements) else p
            }

            return withRefreshedActiveBotMind(
                baseTempState.copy(
                    players = readyPlayers,
                    battleLog = listOf(
                        RiskLogEntry(
                            id = "log_start",
                            turn = 1,
                            summary = "Revised Edition (2008) Static Setup — 15 Cities, 8 Objectives & official Capitals placed. ${readyPlayers.first().name} takes Turn 1 (+$cappedFirstReinforcements reinforcements).",
                            category = "INFO",
                        )
                    ),
                )
            )
        }

        if (!isRevised && setupStyle == RiskSetupStyle.MANUAL_DRAFT) {
            val emptyTerritories = RiskWorldAtlas.territories.associate { t ->
                t.id to RiskTerritoryState(territoryId = t.id, ownerId = null, armies = 0)
            }
            return RiskGameState(
                sessionId = sessionId,
                mode = mode.name,
                victoryMode = victoryMode.name,
                setupStyle = setupStyle.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                phase = RiskPhase.SETUP_CLAIM.name,
                revision = 1,
                players = basePlayers,
                territories = emptyTerritories,
                cardDeck = cardDeck,
                defaultBotDifficulty = defaultBotDifficulty.name,
                revisedStaticSetup = false,
                troopLimitPerPlayer = safeTroopLimit,
                battleLog = listOf(
                    RiskLogEntry(
                        id = "log_start",
                        turn = 1,
                        summary = "Classic Draft started — claim unclaimed territories around the globe.",
                        category = "INFO",
                    )
                ),
            )
        }

        // AUTO_DEAL (also used as base deal for Revised Edition before SETUP_CAPITALS):
        val shuffledTerritoryIds = RiskWorldAtlas.territories.map { it.id }.shuffled(random)
        val territoriesMap = mutableMapOf<String, RiskTerritoryState>()
        val remainingPool = basePlayers.associate { it.id to startArmies }.toMutableMap()

        shuffledTerritoryIds.forEachIndexed { idx, tid ->
            val owner = basePlayers[idx % basePlayers.size]
            territoriesMap[tid] = RiskTerritoryState(territoryId = tid, ownerId = owner.id, armies = 1)
            remainingPool[owner.id] = ((remainingPool[owner.id] ?: 0) - 1).coerceAtLeast(0)
        }

        for (p in basePlayers) {
            val ownedIds = territoriesMap.values.filter { it.ownerId == p.id }.map { it.territoryId }
            var left = remainingPool[p.id] ?: 0
            while (left > 0 && ownedIds.isNotEmpty()) {
                val pickId = ownedIds[random.nextInt(ownedIds.size)]
                val cur = territoriesMap[pickId]!!
                territoriesMap[pickId] = cur.copy(armies = cur.armies + 1)
                left--
            }
        }

        if (isRevised) {
            val cities = RiskWorldAtlas.pickBalancedRevisedCities(random)
            val minorObjectives = RiskObjectiveType.minorPool.shuffled(random).take(4)
            val minorRewards = RiskRewardType.minorRewards.shuffled(random)
            val majorPool = if (seats.size == 2) {
                RiskObjectiveType.majorPoolTwoPlayer
            } else {
                RiskObjectiveType.majorPoolMulti
            }
            val majorObjectives = majorPool.shuffled(random).take(4)
            val majorRewards = RiskRewardType.majorRewards.shuffled(random)

            val dealtObjectives = minorObjectives.mapIndexed { idx, objType ->
                RiskObjectiveCard(
                    id = "obj_minor_${idx + 1}",
                    tier = RiskObjectiveTier.MINOR.name,
                    type = objType.name,
                    rewardType = minorRewards[idx % minorRewards.size].name,
                )
            } + majorObjectives.mapIndexed { idx, objType ->
                RiskObjectiveCard(
                    id = "obj_major_${idx + 1}",
                    tier = RiskObjectiveTier.MAJOR.name,
                    type = objType.name,
                    rewardType = majorRewards[idx % majorRewards.size].name,
                )
            }

            val setupPlayers = basePlayers.map { p ->
                p.copy(
                    reinforcementsRemaining = 0,
                    continentsHeldPeak = controlledContinentsFor(territoriesMap, p.id).size,
                )
            }

            return RiskGameState(
                sessionId = sessionId,
                mode = mode.name,
                victoryMode = victoryMode.name,
                setupStyle = RiskSetupStyle.AUTO_DEAL.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                phase = RiskPhase.SETUP_CAPITALS.name,
                revision = 1,
                players = setupPlayers,
                territories = territoriesMap,
                cardDeck = cardDeck,
                defaultBotDifficulty = defaultBotDifficulty.name,
                cityTerritoryIds = cities,
                capitals = emptyMap(),
                airfields = emptyList(),
                objectives = dealtObjectives,
                revisedStaticSetup = false,
                troopLimitPerPlayer = safeTroopLimit,
                battleLog = listOf(
                    RiskLogEntry(
                        id = "log_start",
                        turn = 1,
                        summary = "Revised Edition (2008) — 12 Cities & 8 Objectives dealt. ${setupPlayers.first().name}, choose your Home Capital!",
                        category = "INFO",
                    )
                ),
            )
        }

        val initialPlayers = basePlayers.mapIndexed { idx, p ->
            val controlledContinents = controlledContinentsFor(territoriesMap, p.id).size
            val turnReinforcements = if (idx == 0) {
                val rawBonus = calculateTurnReinforcements(territoriesMap, p.id).total
                if (safeTroopLimit > 0) {
                    val deployed = territoriesMap.values.filter { it.ownerId == p.id }.sumOf { it.armies }
                    rawBonus.coerceAtMost((safeTroopLimit - deployed).coerceAtLeast(0))
                } else {
                    rawBonus
                }
            } else 0
            p.copy(
                reinforcementsRemaining = turnReinforcements,
                continentsHeldPeak = controlledContinents,
            )
        }

        return withRefreshedActiveBotMind(
            RiskGameState(
                sessionId = sessionId,
                mode = mode.name,
                victoryMode = victoryMode.name,
                setupStyle = setupStyle.name,
                turnNumber = 1,
                activePlayerIndex = 0,
                phase = RiskPhase.REINFORCE.name,
                revision = 1,
                players = initialPlayers,
                territories = territoriesMap,
                cardDeck = cardDeck,
                defaultBotDifficulty = defaultBotDifficulty.name,
                revisedStaticSetup = false,
                troopLimitPerPlayer = safeTroopLimit,
                battleLog = listOf(
                    RiskLogEntry(
                        id = "log_start",
                        turn = 1,
                        summary = "${initialPlayers.first().name} takes command for Turn 1.",
                        category = "INFO",
                    )
                ),
            )
        )
    }

    data class ReinforcementBreakdown(
        val baseFromTerritories: Int,
        val continentBonuses: Map<RiskContinent, Int>,
        val territoryCount: Int = 0,
        val cityAndCapitalCount: Int = 0,
        val rewardBonus: Int = 0,
    ) {
        val continentTotal: Int get() = continentBonuses.values.sum()
        val total: Int get() = baseFromTerritories + continentTotal + rewardBonus
    }

    fun calculateTurnReinforcements(
        territories: Map<String, RiskTerritoryState>,
        playerId: String,
    ): ReinforcementBreakdown {
        val ownedCount = territories.values.count { it.ownerId == playerId }
        val base = (ownedCount / 3).coerceAtLeast(3)
        val continents = controlledContinentsFor(territories, playerId)
            .associateWith { it.bonusArmies }
        return ReinforcementBreakdown(
            baseFromTerritories = base,
            continentBonuses = continents,
            territoryCount = ownedCount,
        )
    }

    /**
     * Full state-aware reinforcement calculation.
     * In Revised Edition (2008), Cities & Capitals weigh equally with Territories:
     * `max(3, (Territories + Cities + Capitals) / 3) + Continent Bonuses + (+2 if EXTRA_TWO_TROOPS)`.
     */
    fun calculateTurnReinforcements(
        state: RiskGameState,
        playerId: String,
    ): ReinforcementBreakdown {
        val ownedCount = state.territories.values.count { it.ownerId == playerId }
        val continents = controlledContinentsFor(state.territories, playerId)
            .associateWith { it.bonusArmies }
        if (!state.isRevisedMode()) {
            return ReinforcementBreakdown(
                baseFromTerritories = (ownedCount / 3).coerceAtLeast(3),
                continentBonuses = continents,
                territoryCount = ownedCount,
            )
        }
        val citiesAndCapitals = countCitiesAndCapitalsFor(state, playerId)
        val base = ((ownedCount + citiesAndCapitals) / 3).coerceAtLeast(3)
        val rewardBonus = if (state.playerById(playerId)?.hasReward(RiskRewardType.EXTRA_TWO_TROOPS) == true) 2 else 0
        return ReinforcementBreakdown(
            baseFromTerritories = base,
            continentBonuses = continents,
            territoryCount = ownedCount,
            cityAndCapitalCount = citiesAndCapitals,
            rewardBonus = rewardBonus,
        )
    }

    fun countCitiesAndCapitalsFor(state: RiskGameState, playerId: String): Int {
        val cityCount = state.cityTerritoryIds.count { tid -> state.territories[tid]?.ownerId == playerId }
        val capitalCount = state.capitals.values.count { tid -> state.territories[tid]?.ownerId == playerId }
        return cityCount + capitalCount
    }

    fun countEnemyCapitalsControlled(state: RiskGameState, playerId: String): Int =
        state.capitals.entries.count { (originalOwnerId, tid) ->
            originalOwnerId != playerId && state.territories[tid]?.ownerId == playerId
        }

    fun controlsHomeCapital(state: RiskGameState, playerId: String): Boolean {
        val homeTid = state.capitals[playerId] ?: return true
        return state.territories[homeTid]?.ownerId == playerId
    }

    fun zeroContinentsFor(
        territories: Map<String, RiskTerritoryState>,
        playerId: String,
    ): List<String> = RiskContinent.entries.filter { continent ->
        val defs = RiskWorldAtlas.territoriesByContinent[continent].orEmpty()
        defs.isNotEmpty() && defs.none { def -> territories[def.id]?.ownerId == playerId }
    }.map { it.name }

    fun hasAttackAirfieldSupport(state: RiskGameState, playerId: String, targetTerritoryId: String): Boolean {
        if (!state.isRevisedMode()) return false
        return state.airfields.any { token ->
            token.ownerId == playerId &&
                token.isMajorCommandAirfield &&
                (token.territoryId == targetTerritoryId || RiskWorldAtlas.areNeighbors(token.territoryId, targetTerritoryId))
        }
    }

    fun hasDefenseAirfieldSupport(state: RiskGameState, playerId: String, targetTerritoryId: String): Boolean {
        if (!state.isRevisedMode()) return false
        return state.airfields.any { token ->
            token.ownerId == playerId &&
                (token.territoryId == targetTerritoryId || RiskWorldAtlas.areNeighbors(token.territoryId, targetTerritoryId))
        }
    }

    fun controlledContinentsFor(
        territories: Map<String, RiskTerritoryState>,
        playerId: String,
    ): List<RiskContinent> {
        return RiskContinent.entries.filter { continent ->
            val defs = RiskWorldAtlas.territoriesByContinent[continent].orEmpty()
            defs.isNotEmpty() && defs.all { def -> territories[def.id]?.ownerId == playerId }
        }
    }

    fun territoryCountFor(state: RiskGameState, playerId: String): Int =
        state.territories.values.count { it.ownerId == playerId }

    fun totalArmiesFor(state: RiskGameState, playerId: String): Int =
        state.territories.values.filter { it.ownerId == playerId }.sumOf { it.armies }

    fun isValidCardSet(cards: List<RiskCard>): Boolean {
        if (cards.size != 3) return false
        val types = cards.map { it.typeEnum() }
        val wildCount = types.count { it == RiskCardType.WILD }
        if (wildCount >= 1) return true
        val nonWild = types.filter { it != RiskCardType.WILD }
        val distinct = nonWild.toSet()
        return distinct.size == 1 || distinct.size == 3
    }

    fun findBestTradeableSet(cards: List<RiskCard>, ownedTerritoryIds: Set<String>): List<RiskCard>? {
        if (cards.size < 3) return null
        var bestSet: List<RiskCard>? = null
        var bestScore = -1
        for (i in 0 until cards.size - 2) {
            for (j in i + 1 until cards.size - 1) {
                for (k in j + 1 until cards.size) {
                    val candidate = listOf(cards[i], cards[j], cards[k])
                    if (isValidCardSet(candidate)) {
                        val hasOwnedMatch = candidate.any { it.territoryId != null && it.territoryId in ownedTerritoryIds }
                        val wildPenalty = candidate.count { it.typeEnum() == RiskCardType.WILD }
                        val score = (if (hasOwnedMatch) 10 else 0) - wildPenalty
                        if (score > bestScore) {
                            bestScore = score
                            bestSet = candidate
                        }
                    }
                }
            }
        }
        return bestSet
    }

    /**
     * Finds the highest-payout subset of Star Risk Cards summing to at most [maxStars] (default 10★).
     * Returns null if total available stars are below [REVISED_MIN_TRADE_STARS] (2★).
     */
    fun findBestRevisedStarCards(
        cards: List<RiskCard>,
        maxStars: Int = REVISED_MAX_TRADE_STARS,
    ): List<RiskCard>? {
        val cap = maxStars.coerceIn(REVISED_MIN_TRADE_STARS, REVISED_MAX_TRADE_STARS)
        val totalAvailable = cards.sumOf { it.stars.coerceIn(1, 2) }
        if (totalAvailable < REVISED_MIN_TRADE_STARS) return null

        // DP over star sums 0..cap keeping the shortest card subset achieving each sum
        val dp = arrayOfNulls<List<RiskCard>>(cap + 1)
        dp[0] = emptyList()
        // Sort 2-star cards first so fewer cards are consumed when hitting a target sum
        val sorted = cards.sortedByDescending { it.stars }
        for (card in sorted) {
            val w = card.stars.coerceIn(1, 2)
            for (s in cap downTo w) {
                val prev = dp[s - w] ?: continue
                val candidate = prev + card
                val cur = dp[s]
                if (cur == null || candidate.size < cur.size) {
                    dp[s] = candidate
                }
            }
        }
        for (s in cap downTo REVISED_MIN_TRADE_STARS) {
            val hit = dp[s]
            if (hit != null && hit.isNotEmpty()) return hit
        }
        return null
    }

    fun isObjectiveFulfilled(
        state: RiskGameState,
        playerId: String,
        objective: RiskObjectiveCard,
    ): Boolean {
        if (objective.isClaimed) return false
        val player = state.playerById(playerId) ?: return false
        if (player.isEliminated) return false
        val controlledContinents = controlledContinentsFor(state.territories, playerId)

        return when (objective.typeEnum()) {
            RiskObjectiveType.CONTROL_NORTH_AMERICA -> RiskContinent.NORTH_AMERICA in controlledContinents
            RiskObjectiveType.CONTROL_EUROPE -> RiskContinent.EUROPE in controlledContinents
            RiskObjectiveType.CONTROL_ASIA -> RiskContinent.ASIA in controlledContinents
            RiskObjectiveType.CONTROL_8_CITIES -> countCitiesAndCapitalsFor(state, playerId) >= 8
            RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL -> countEnemyCapitalsControlled(state, playerId) >= 1
            RiskObjectiveType.CONQUER_4_CITIES_IN_TURN -> player.citiesConqueredThisTurn >= 4
            RiskObjectiveType.CONTROL_18_TERRITORIES -> territoryCountFor(state, playerId) >= 18
            RiskObjectiveType.CONTROL_2_CONTINENTS -> controlledContinents.size >= 2
            RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS -> countEnemyCapitalsControlled(state, playerId) >= 2
            RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES ->
                countEnemyCapitalsControlled(state, playerId) >= 1 && territoryCountFor(state, playerId) >= 14
            RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN -> player.territoriesConqueredThisTurn >= 10
            RiskObjectiveType.CONQUER_CONTINENT_IN_TURN ->
                controlledContinents.any { it.name in player.startingZeroContinents }
            RiskObjectiveType.CONTROL_11_CITIES -> countCitiesAndCapitalsFor(state, playerId) >= 11
        }
    }

    /** Returns `(current, target)` progress integers for UI progress bars & counters. */
    fun objectiveProgress(
        state: RiskGameState,
        playerId: String,
        objective: RiskObjectiveCard,
    ): Pair<Int, Int> {
        val player = state.playerById(playerId) ?: return 0 to 1
        val controlledContinents = controlledContinentsFor(state.territories, playerId)
        return when (objective.typeEnum()) {
            RiskObjectiveType.CONTROL_NORTH_AMERICA -> {
                val defs = RiskWorldAtlas.territoriesByContinent[RiskContinent.NORTH_AMERICA].orEmpty()
                defs.count { state.territories[it.id]?.ownerId == playerId } to defs.size
            }
            RiskObjectiveType.CONTROL_EUROPE -> {
                val defs = RiskWorldAtlas.territoriesByContinent[RiskContinent.EUROPE].orEmpty()
                defs.count { state.territories[it.id]?.ownerId == playerId } to defs.size
            }
            RiskObjectiveType.CONTROL_ASIA -> {
                val defs = RiskWorldAtlas.territoriesByContinent[RiskContinent.ASIA].orEmpty()
                defs.count { state.territories[it.id]?.ownerId == playerId } to defs.size
            }
            RiskObjectiveType.CONTROL_8_CITIES -> countCitiesAndCapitalsFor(state, playerId).coerceAtMost(8) to 8
            RiskObjectiveType.CONTROL_1_ENEMY_CAPITAL -> countEnemyCapitalsControlled(state, playerId).coerceAtMost(1) to 1
            RiskObjectiveType.CONQUER_4_CITIES_IN_TURN -> player.citiesConqueredThisTurn.coerceAtMost(4) to 4
            RiskObjectiveType.CONTROL_18_TERRITORIES -> territoryCountFor(state, playerId).coerceAtMost(18) to 18
            RiskObjectiveType.CONTROL_2_CONTINENTS -> controlledContinents.size.coerceAtMost(2) to 2
            RiskObjectiveType.CONTROL_2_ENEMY_CAPITALS -> countEnemyCapitalsControlled(state, playerId).coerceAtMost(2) to 2
            RiskObjectiveType.CONTROL_ENEMY_CAPITAL_AND_14_TERRITORIES -> {
                val cap = countEnemyCapitalsControlled(state, playerId).coerceAtMost(1)
                val terr = territoryCountFor(state, playerId).coerceAtMost(14)
                (cap + terr) to 15
            }
            RiskObjectiveType.CONQUER_10_TERRITORIES_IN_TURN -> player.territoriesConqueredThisTurn.coerceAtMost(10) to 10
            RiskObjectiveType.CONQUER_CONTINENT_IN_TURN -> {
                val hit = controlledContinents.any { it.name in player.startingZeroContinents }
                (if (hit) 1 else 0) to 1
            }
            RiskObjectiveType.CONTROL_11_CITIES -> countCitiesAndCapitalsFor(state, playerId).coerceAtMost(11) to 11
        }
    }

    fun claimableObjectivesFor(state: RiskGameState, playerId: String): List<RiskObjectiveCard> {
        if (!state.isRevisedMode()) return emptyList()
        val player = state.playerById(playerId) ?: return emptyList()
        if (player.hasClaimedObjectiveThisTurn || player.isEliminated) return emptyList()
        return state.objectives.filter { !it.isClaimed && isObjectiveFulfilled(state, playerId, it) }
    }

    /**
     * Returns all friendly territory IDs reachable from [fromTerritoryId] through
     * contiguous territories owned by [playerId] (excluding [fromTerritoryId]).
     */
    fun reachableFortifyTargets(
        state: RiskGameState,
        playerId: String,
        fromTerritoryId: String,
    ): Set<String> {
        val origin = state.territories[fromTerritoryId] ?: return emptySet()
        if (origin.ownerId != playerId || origin.armies < 2) return emptySet()
        val visited = mutableSetOf(fromTerritoryId)
        val queue = ArrayDeque<String>()
        queue.add(fromTerritoryId)
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            val neighbors = RiskWorldAtlas.byId[cur]?.neighbors.orEmpty()
            for (n in neighbors) {
                if (n !in visited && state.territories[n]?.ownerId == playerId) {
                    visited.add(n)
                    queue.add(n)
                }
            }
        }
        visited.remove(fromTerritoryId)
        return visited
    }

    fun validAttackTargets(state: RiskGameState, playerId: String, fromTerritoryId: String): List<String> {
        val origin = state.territories[fromTerritoryId] ?: return emptyList()
        if (origin.ownerId != playerId || origin.armies < 2) return emptyList()
        return RiskWorldAtlas.byId[fromTerritoryId]?.neighbors.orEmpty().filter { nId ->
            val target = state.territories[nId]
            target != null && target.ownerId != null && target.ownerId != playerId
        }
    }

    fun applyAction(
        state: RiskGameState,
        action: RiskAction,
        random: Random = Random.Default,
    ): RiskActionOutcome {
        val currentPhase = state.phaseEnum()
        if (currentPhase == RiskPhase.GAME_OVER) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Match is already finished.")
        }
        val active = state.activePlayer()
            ?: return RiskActionOutcome(state, accepted = false, errorMessage = "No active player.")

        if (action.senderId.isNotBlank() && action.senderId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "It is ${active.name}'s turn.")
        }

        return when (action.actionType) {
            RiskActionTypes.CLAIM_TERRITORY -> handleClaimTerritory(state, active, action.territoryId)
            RiskActionTypes.PLACE_CAPITAL -> handlePlaceCapital(state, active, action.territoryId)
            RiskActionTypes.PLACE_TROOPS -> handlePlaceTroops(state, active, action.territoryId, action.count, action.autoFinalize)
            RiskActionTypes.UNDO_REINFORCE -> handleUndoReinforce(state, active, undoAll = action.count < 0)
            RiskActionTypes.CONFIRM_REINFORCE -> handleConfirmReinforce(state, active)
            RiskActionTypes.TRADE_CARDS -> handleTradeCards(state, active, action.cardIds)
            RiskActionTypes.SKIP_STARTING_MANEUVER -> handleSkipStartingManeuver(state, active)
            RiskActionTypes.SELECT_ATTACK_FOCUS -> handleSelectAttackFocus(state, active, action.fromId, action.toId)
            RiskActionTypes.ATTACK -> handleAttack(
                state = state,
                active = active,
                fromId = action.fromId,
                toId = action.toId,
                requestedDice = action.attackDice,
                blitz = false,
                stopAt = 1,
                random = random,
                manualAttackerDice = action.manualAttackerDice,
                manualDefenderDice = action.manualDefenderDice,
            )
            RiskActionTypes.BLITZ -> handleAttack(
                state = state,
                active = active,
                fromId = action.fromId,
                toId = action.toId,
                requestedDice = action.attackDice,
                blitz = true,
                stopAt = action.stopAtArmies,
                maxRounds = action.maxRounds,
                random = random,
            )
            RiskActionTypes.OCCUPY -> handleOccupy(state, active, action.count)
            RiskActionTypes.END_ATTACK -> handleEndAttack(state, active)
            RiskActionTypes.CLAIM_OBJECTIVE -> handleClaimObjective(state, active, action.objectiveId)
            RiskActionTypes.PLACE_AIRFIELD -> handlePlaceAirfield(state, active, action.territoryId)
            RiskActionTypes.FORTIFY -> handleFortify(state, active, action.fromId, action.toId, action.count, random)
            RiskActionTypes.SKIP_FORTIFY, RiskActionTypes.END_TURN -> handleEndTurn(state, active, random)
            else -> RiskActionOutcome(state, accepted = false, errorMessage = "Unknown Risk action: ${action.actionType}")
        }
    }

    private fun withRefreshedActiveBotMind(state: RiskGameState): RiskGameState {
        if (state.phaseEnum() != RiskPhase.REINFORCE) return state
        val active = state.activePlayer() ?: return state
        if (active.isEliminated || !active.isBot) return state
        val refreshed = RiskBotDiplomacy.refreshBotMind(state, active)
        return state.copy(botMinds = state.botMinds + (active.id to refreshed))
    }

    private fun recordTurnAggression(
        existing: List<RiskTurnAggression>,
        attackerId: String,
        defenderId: String,
        turn: Int,
        defenderLosses: Int,
        conquered: Boolean,
        brokeContinent: Boolean,
        hitCapitalOrCity: Boolean,
    ): List<RiskTurnAggression> {
        val recentCutoff = (turn - 5).coerceAtLeast(1)
        val filtered = existing.filter { it.turn >= recentCutoff }.toMutableList()
        val matchIdx = filtered.indexOfFirst {
            it.attackerId == attackerId && it.defenderId == defenderId && it.turn == turn
        }
        if (matchIdx >= 0) {
            val prev = filtered[matchIdx]
            filtered[matchIdx] = prev.copy(
                attacksCount = prev.attacksCount + 1,
                defenderArmiesLost = prev.defenderArmiesLost + defenderLosses,
                territoriesTaken = prev.territoriesTaken + (if (conquered) 1 else 0),
                brokeContinent = prev.brokeContinent || brokeContinent,
                hitCapitalOrCity = prev.hitCapitalOrCity || hitCapitalOrCity,
            )
        } else {
            filtered.add(
                RiskTurnAggression(
                    attackerId = attackerId,
                    defenderId = defenderId,
                    turn = turn,
                    attacksCount = 1,
                    defenderArmiesLost = defenderLosses,
                    territoriesTaken = if (conquered) 1 else 0,
                    brokeContinent = brokeContinent,
                    hitCapitalOrCity = hitCapitalOrCity,
                )
            )
        }
        return filtered.takeLast(40)
    }

    private fun pruneBotMindsForLiving(
        minds: Map<String, RiskBotMindState>,
        livingIds: Set<String>,
    ): Map<String, RiskBotMindState> =
        minds.filterKeys { it in livingIds }.mapValues { (_, mind) ->
            val cleanAllies = if (livingIds.size <= 2) emptyList() else mind.tacitAllyIds.filter { it in livingIds }
            mind.copy(
                tacitAllyIds = cleanAllies,
                focusEnemyId = mind.focusEnemyId?.takeIf { it in livingIds },
                betrayalTargetId = if (livingIds.size <= 2) null else mind.betrayalTargetId?.takeIf { it in livingIds },
                trustByPlayer = mind.trustByPlayer.filterKeys { it in livingIds },
                grudgeUntilTurn = mind.grudgeUntilTurn.filterKeys { it in livingIds },
            )
        }

    private fun handlePlaceCapital(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.SETUP_CAPITALS) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Capital placement phase.")
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select an owned territory for your Home Capital.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Your Home Capital must be placed on a territory you control.")
        }
        if (state.capitals.containsKey(active.id)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You have already placed your Home Capital.")
        }
        if (tId in state.capitals.values) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Another Capital already stands there.")
        }
        val ownsNonCity = state.territories.values.any { it.ownerId == active.id && !state.isCityTerritory(it.territoryId) }
        if (state.isCityTerritory(tId) && ownsNonCity) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Choose a territory without an existing City for your Capital.")
        }

        val updatedCapitals = state.capitals + (active.id to tId)
        val tName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId
        val placeLog = appendLog(
            state.battleLog,
            state.turnNumber,
            "${active.name} established their Home Capital in $tName.",
            "INFO",
        )

        // Check if all living players now have Capitals
        val nextWithoutCapitalIdx = run {
            var idx = (state.activePlayerIndex + 1) % state.players.size
            var found: Int? = null
            repeat(state.players.size) {
                val candidate = state.players[idx]
                if (!candidate.isEliminated && !updatedCapitals.containsKey(candidate.id)) {
                    if (found == null) found = idx
                }
                idx = (idx + 1) % state.players.size
            }
            found
        }

        if (nextWithoutCapitalIdx != null) {
            return RiskActionOutcome(
                state.copy(
                    capitals = updatedCapitals,
                    activePlayerIndex = nextWithoutCapitalIdx,
                    revision = state.revision + 1,
                    battleLog = placeLog,
                )
            )
        }

        // All Capitals placed -> start Turn 1 REINFORCE for Player 0!
        val baseWithCapitals = state.copy(capitals = updatedCapitals)
        val firstIdx = state.players.indexOfFirst { !it.isEliminated }.coerceAtLeast(0)
        val firstPlayer = state.players[firstIdx]
        val firstBreakdown = calculateTurnReinforcements(baseWithCapitals, firstPlayer.id)
        val cappedFirstReinforcements = capByTroopSupply(baseWithCapitals, firstPlayer.id, firstBreakdown.total)
        val firstZeroContinents = zeroContinentsFor(state.territories, firstPlayer.id)
        val readyPlayers = state.players.mapIndexed { idx, p ->
            if (idx == firstIdx) {
                p.copy(
                    reinforcementsRemaining = cappedFirstReinforcements,
                    startingZeroContinents = firstZeroContinents,
                    fortifiesRemainingThisTurn = 1,
                    citiesConqueredThisTurn = 0,
                    territoriesConqueredThisTurn = 0,
                    hasClaimedObjectiveThisTurn = false,
                )
            } else p
        }
        return RiskActionOutcome(
            withRefreshedActiveBotMind(
                baseWithCapitals.copy(
                    players = readyPlayers,
                    activePlayerIndex = firstIdx,
                    phase = RiskPhase.REINFORCE.name,
                    revision = state.revision + 1,
                    battleLog = appendLog(
                        placeLog,
                        state.turnNumber,
                        "All Capitals established! ${firstPlayer.name} opens Turn 1 with +$cappedFirstReinforcements troops (${firstBreakdown.territoryCount} territories + ${firstBreakdown.cityAndCapitalCount} cities/capitals).",
                        "INFO",
                    ),
                )
            )
        )
    }

    private fun handleClaimTerritory(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.SETUP_CLAIM) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in territory claim phase.")
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select a territory.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != null) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Territory is already claimed.")
        }
        if (active.reinforcementsRemaining <= 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No armies remaining to place.")
        }

        val updatedTerritories = state.territories + (tId to tState.copy(ownerId = active.id, armies = 1))
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = p.reinforcementsRemaining - 1) else p
        }
        val allClaimed = updatedTerritories.values.none { it.ownerId == null }
        val nextIndex = nextLivingPlayerIndex(updatedPlayers, state.activePlayerIndex)
        val nextPhase = when {
            !allClaimed -> RiskPhase.SETUP_CLAIM
            updatedPlayers.any { it.reinforcementsRemaining > 0 } -> RiskPhase.SETUP_REINFORCE
            else -> RiskPhase.REINFORCE
        }

        val finalPlayers = if (nextPhase == RiskPhase.REINFORCE) {
            val firstTurnIdx = 0
            val transitionState = state.copy(territories = updatedTerritories, players = updatedPlayers)
            val rawBonus = calculateTurnReinforcements(transitionState, updatedPlayers[firstTurnIdx].id).total
            val bonus = capByTroopSupply(transitionState, updatedPlayers[firstTurnIdx].id, rawBonus)
            updatedPlayers.mapIndexed { idx, p ->
                if (idx == firstTurnIdx) p.copy(reinforcementsRemaining = bonus) else p
            }
        } else updatedPlayers

        val nextState = withRefreshedActiveBotMind(
            state.copy(
                territories = updatedTerritories,
                players = finalPlayers,
                activePlayerIndex = if (nextPhase == RiskPhase.REINFORCE) 0 else nextIndex,
                phase = nextPhase.name,
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    state.turnNumber,
                    "${active.name} claimed ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (+1 army).",
                    "REINFORCE",
                ),
            )
        )
        return RiskActionOutcome(nextState)
    }

    private fun handlePlaceTroops(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
        requestedCount: Int,
        autoFinalize: Boolean = true,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        if (phase != RiskPhase.REINFORCE && phase != RiskPhase.SETUP_REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot deploy troops during $phase.")
        }
        if (phase == RiskPhase.REINFORCE && mustForceCardTrade(state, active)) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "You hold ${active.cards.size} War Cards — trade a set before deploying!",
            )
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Choose an owned territory.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You can only reinforce your own territories.")
        }
        if (active.reinforcementsRemaining <= 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No reinforcements remaining.")
        }

        val countToPlace = if (phase == RiskPhase.SETUP_REINFORCE) {
            1
        } else {
            requestedCount.coerceIn(1, active.reinforcementsRemaining)
        }

        val updatedTerritories = state.territories + (tId to tState.copy(armies = tState.armies + countToPlace))
        val remaining = active.reinforcementsRemaining - countToPlace
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = remaining) else p
        }

        if (phase == RiskPhase.SETUP_REINFORCE) {
            val setupLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} reinforced ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (+1 setup army).",
                "REINFORCE",
            )
            val anyLeft = updatedPlayers.any { it.reinforcementsRemaining > 0 }
            if (!anyLeft) {
                val transitionState = state.copy(territories = updatedTerritories, players = updatedPlayers)
                val rawFirstBonus = calculateTurnReinforcements(transitionState, updatedPlayers.first().id).total
                val firstBonus = capByTroopSupply(transitionState, updatedPlayers.first().id, rawFirstBonus)
                val readyPlayers = updatedPlayers.mapIndexed { idx, p ->
                    if (idx == 0) p.copy(reinforcementsRemaining = firstBonus) else p
                }
                return RiskActionOutcome(
                    withRefreshedActiveBotMind(
                        state.copy(
                            territories = updatedTerritories,
                            players = readyPlayers,
                            activePlayerIndex = 0,
                            phase = RiskPhase.REINFORCE.name,
                            revision = state.revision + 1,
                            turnReinforcements = emptyList(),
                            battleLog = appendLog(
                                setupLog,
                                state.turnNumber,
                                "Setup complete — ${readyPlayers.first().name} receives +$firstBonus Turn 1 reinforcements.",
                                "INFO",
                            ),
                        )
                    )
                )
            }
            // Advance to next player who still has setup armies left
            var idx = (state.activePlayerIndex + 1) % updatedPlayers.size
            repeat(updatedPlayers.size) {
                if (updatedPlayers[idx].reinforcementsRemaining > 0) return@repeat
                idx = (idx + 1) % updatedPlayers.size
            }
            return RiskActionOutcome(
                state.copy(
                    territories = updatedTerritories,
                    players = updatedPlayers,
                    activePlayerIndex = idx,
                    revision = state.revision + 1,
                    battleLog = setupLog,
                )
            )
        }

        // Standard REINFORCE phase
        val shouldAdvance = remaining == 0 && autoFinalize
        val nextPhase = when {
            !shouldAdvance -> RiskPhase.REINFORCE
            state.isRevisedMode() && active.hasReward(RiskRewardType.STARTING_MANEUVER) -> RiskPhase.STARTING_MANEUVER
            else -> RiskPhase.ATTACK
        }
        val updatedHistory = if (shouldAdvance) {
            emptyList()
        } else {
            state.turnReinforcements + RiskReinforcementPlacement(territoryId = tId, count = countToPlace)
        }
        val nextState = state.copy(
            territories = updatedTerritories,
            players = updatedPlayers,
            phase = nextPhase.name,
            revision = state.revision + 1,
            turnReinforcements = updatedHistory,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} deployed +$countToPlace to ${RiskWorldAtlas.byId[tId]?.nameEn ?: tId} (${tState.armies + countToPlace} total).",
                "REINFORCE",
            ),
        )
        return withVictoryCheck(nextState, active.id)
    }

    private fun handleUndoReinforce(
        state: RiskGameState,
        active: RiskPlayerState,
        undoAll: Boolean,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Undo is only available during Reinforce phase.")
        }
        if (state.turnReinforcements.isEmpty()) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No reinforcement placements to undo.")
        }

        val toRevert = if (undoAll) state.turnReinforcements else listOf(state.turnReinforcements.last())
        val remainingHistory = if (undoAll) emptyList() else state.turnReinforcements.dropLast(1)

        val mutableTerritories = state.territories.toMutableMap()
        var totalRestored = 0
        for (placement in toRevert.asReversed()) {
            val cur = mutableTerritories[placement.territoryId]
                ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot revert unknown territory.")
            if (cur.ownerId != active.id || cur.armies - placement.count < 1) {
                return RiskActionOutcome(state, accepted = false, errorMessage = "Cannot undo troop placement below 1 army.")
            }
            mutableTerritories[placement.territoryId] = cur.copy(armies = cur.armies - placement.count)
            totalRestored += placement.count
        }

        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(reinforcementsRemaining = p.reinforcementsRemaining + totalRestored) else p
        }
        val logText = if (undoAll) {
            "${active.name} reverted all $totalRestored reinforcement armies for this turn."
        } else {
            val last = toRevert.first()
            val tName = RiskWorldAtlas.byId[last.territoryId]?.nameEn ?: last.territoryId
            "${active.name} undid +${last.count} reinforcement on $tName."
        }
        return RiskActionOutcome(
            state.copy(
                territories = mutableTerritories,
                players = updatedPlayers,
                turnReinforcements = remainingHistory,
                revision = state.revision + 1,
                battleLog = appendLog(state.battleLog, state.turnNumber, logText, "REINFORCE"),
            )
        )
    }

    private fun handleConfirmReinforce(
        state: RiskGameState,
        active: RiskPlayerState,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.REINFORCE) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Reinforce phase.")
        }
        if (mustForceCardTrade(state, active)) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "You hold ${active.cards.size} War Cards — trade a set before attacking!",
            )
        }
        if (active.reinforcementsRemaining > 0) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "Deploy all ${active.reinforcementsRemaining} remaining armies before attacking.",
            )
        }
        val nextPhase = if (state.isRevisedMode() && active.hasReward(RiskRewardType.STARTING_MANEUVER)) {
            RiskPhase.STARTING_MANEUVER
        } else {
            RiskPhase.ATTACK
        }
        val logText = if (nextPhase == RiskPhase.STARTING_MANEUVER) {
            "${active.name} finalized reinforcements and unlocked Starting Maneuver."
        } else {
            "${active.name} finalized reinforcements and opened Attack phase."
        }
        return RiskActionOutcome(
            state.copy(
                phase = nextPhase.name,
                turnReinforcements = emptyList(),
                revision = state.revision + 1,
                battleLog = appendLog(state.battleLog, state.turnNumber, logText, "INFO"),
            )
        )
    }

    private fun handleSkipStartingManeuver(
        state: RiskGameState,
        active: RiskPlayerState,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.STARTING_MANEUVER) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Starting Maneuver phase.")
        }
        return RiskActionOutcome(
            state.copy(
                phase = RiskPhase.ATTACK.name,
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    state.turnNumber,
                    "${active.name} skipped Starting Maneuver and entered Attack phase.",
                    "INFO",
                ),
            )
        )
    }

    private fun handleTradeCards(
        state: RiskGameState,
        active: RiskPlayerState,
        cardIds: List<String>,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()

        // Official 2008 Risk Revised Edition: Star-count trade-in (2★..10★ -> 2..30 troops, no 3-card or 5-card limit!)
        if (state.isRevisedMode()) {
            if (phase != RiskPhase.REINFORCE) {
                return RiskActionOutcome(state, accepted = false, errorMessage = "Trade Star Cards during Reinforce phase.")
            }
            val supplyLeft = state.remainingTroopSupplyForDraft(active.id)
            if (state.hasTroopSupplyLimit() && supplyLeft <= 0) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Troop supply limit (${state.troopLimitPerPlayer}) reached — cannot deploy more troops until armies are lost.",
                )
            }
            val distinctIds = cardIds.distinct()
            if (distinctIds.isEmpty()) {
                return RiskActionOutcome(state, accepted = false, errorMessage = "Select Star Cards totaling 2★ to 10★.")
            }
            val chosen = distinctIds.mapNotNull { id -> active.cards.firstOrNull { it.id == id } }
            if (chosen.size != distinctIds.size) {
                return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid Star Card selection.")
            }
            val totalStars = chosen.sumOf { it.stars.coerceIn(1, 2) }
            if (totalStars !in REVISED_MIN_TRADE_STARS..REVISED_MAX_TRADE_STARS) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Selected cards total $totalStars★ — trade between 2★ and 10★.",
                )
            }
            val rawStarBonus = revisedStarTradeBonus(totalStars)
            val starBonus = capByTroopSupply(state, active.id, rawStarBonus)
            val remainingHand = active.cards.filterNot { it.id in distinctIds }
            val updatedPlayers = state.players.map { p ->
                if (p.id == active.id) {
                    p.copy(
                        cards = remainingHand,
                        reinforcementsRemaining = p.reinforcementsRemaining + starBonus,
                        cardSetsTraded = p.cardSetsTraded + 1,
                    )
                } else p
            }
            val capNote = if (starBonus < rawStarBonus) " (capped at ${state.troopLimitPerPlayer} supply)" else ""
            val nextState = state.copy(
                players = updatedPlayers,
                discardPile = state.discardPile + chosen,
                setsTradedCount = state.setsTradedCount + 1,
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    state.turnNumber,
                    "${active.name} traded $totalStars★ (${chosen.size} cards) for +$starBonus armies$capNote.",
                    "CARD",
                ),
            )
            return withVictoryCheck(nextState, active.id, cardSetTraded = true)
        }

        // Classic / Secret Missions trade-in
        val midTurnForcedTrade = phase == RiskPhase.ATTACK && active.cards.size >= 6
        if (phase != RiskPhase.REINFORCE && !midTurnForcedTrade) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Trade cards during Reinforce phase.")
        }
        val supplyLeft = state.remainingTroopSupplyForDraft(active.id)
        if (state.hasTroopSupplyLimit() && supplyLeft <= 0) {
            return RiskActionOutcome(
                state,
                accepted = false,
                errorMessage = "Troop supply limit (${state.troopLimitPerPlayer}) reached — cannot deploy more troops until armies are lost.",
            )
        }
        val distinctIds = cardIds.distinct()
        if (distinctIds.size != 3) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Select exactly 3 War Cards.")
        }
        val chosen = distinctIds.mapNotNull { id -> active.cards.firstOrNull { it.id == id } }
        if (chosen.size != 3 || !isValidCardSet(chosen)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Cards must be 3 of a kind or 1 of each type.")
        }

        val rawSetBonus = nextCardSetBonus(state.setsTradedCount)
        val setBonus = capByTroopSupply(state, active.id, rawSetBonus)
        val supplyAfterSet = if (state.hasTroopSupplyLimit()) (supplyLeft - setBonus).coerceAtLeast(0) else Int.MAX_VALUE
        val matchingTerritoryId = chosen.firstOrNull { c ->
            c.territoryId != null && state.territories[c.territoryId]?.ownerId == active.id
        }?.territoryId
        val matchBonus = if (matchingTerritoryId != null) {
            minOf(MATCHING_CARD_TERRITORY_BONUS, supplyAfterSet)
        } else 0

        val updatedTerritories = if (matchingTerritoryId != null && matchBonus > 0) {
            val cur = state.territories[matchingTerritoryId]!!
            state.territories + (matchingTerritoryId to cur.copy(armies = cur.armies + matchBonus))
        } else {
            state.territories
        }

        val remainingHand = active.cards.filterNot { it.id in distinctIds }
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) {
                p.copy(
                    cards = remainingHand,
                    reinforcementsRemaining = p.reinforcementsRemaining + setBonus,
                    cardSetsTraded = p.cardSetsTraded + 1,
                )
            } else p
        }

        val matchNote = if (matchingTerritoryId != null && matchBonus > 0) {
            " (+$matchBonus on ${RiskWorldAtlas.byId[matchingTerritoryId]?.nameEn})"
        } else ""
        val capNote = if (setBonus < rawSetBonus) " (supply cap ${state.troopLimitPerPlayer})" else ""

        val nextPhase = if (midTurnForcedTrade && remainingHand.size < MAX_HAND_BEFORE_FORCED_TRADE) {
            RiskPhase.REINFORCE
        } else phase

        val nextState = state.copy(
            territories = updatedTerritories,
            players = updatedPlayers,
            discardPile = state.discardPile + chosen,
            setsTradedCount = state.setsTradedCount + 1,
            phase = nextPhase.name,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} traded a War Card set for +$setBonus armies$matchNote$capNote.",
                "CARD",
            ),
        )
        return withVictoryCheck(nextState, active.id, cardSetTraded = true)
    }

    private fun handleAttack(
        state: RiskGameState,
        active: RiskPlayerState,
        fromId: String?,
        toId: String?,
        requestedDice: Int,
        blitz: Boolean,
        stopAt: Int,
        random: Random,
        maxRounds: Int? = null,
        manualAttackerDice: List<Int> = emptyList(),
        manualDefenderDice: List<Int> = emptyList(),
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Attacks are only allowed in Attack phase.")
        }
        if (!state.isRevisedMode() && active.cards.size >= 6 && state.remainingTroopSupplyForDraft(active.id) > 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You hold ${active.cards.size} War Cards — trade a set first!")
        }
        val fId = fromId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select attacking territory.")
        val tId = toId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select target enemy territory.")
        if (!RiskWorldAtlas.areNeighbors(fId, tId)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Territories are not adjacent.")
        }

        val fromState = state.territories[fId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid origin.")
        val toState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid target.")
        if (fromState.ownerId != active.id || fromState.armies < 2) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Need at least 2 armies to attack.")
        }
        val defenderId = toState.ownerId
        if (defenderId == null || defenderId == active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Target must be an enemy territory.")
        }

        val isRevised = state.isRevisedMode()
        val defenderState = state.playerById(defenderId)
        val workingLog = state.battleLog
        val isCapitalDefense = isRevised && state.isAnyCapital(tId)
        val atkHasBonusDie = isRevised && active.hasReward(RiskRewardType.BONUS_ATTACK_DIE)
        val defHasBonusDie = isRevised && defenderState?.hasReward(RiskRewardType.BONUS_DEFENSE_DIE) == true
        val atkAirfieldBonus = isRevised && hasAttackAirfieldSupport(state, active.id, tId)
        val defAirfieldBonus = isRevised && hasDefenseAirfieldSupport(state, defenderId, tId)

        val attackerModifiers = buildList {
            if (atkHasBonusDie) add("BONUS_ATK_DIE")
            if (atkAirfieldBonus) add("CMD_AIRFIELD_PLUS_1")
        }
        val defenderModifiers = buildList {
            if (isCapitalDefense && toState.armies >= 3) add("CAPITAL_3D")
            if (defHasBonusDie) add("BONUS_DEF_DIE")
            if (defAirfieldBonus) add("AIRFIELD_PLUS_1")
        }

        val usingManualDice = !blitz && (manualAttackerDice.isNotEmpty() || manualDefenderDice.isNotEmpty())
        if (usingManualDice) {
            val maxAtkDice = (fromState.armies - 1).coerceIn(1, 3)
            val expectedDefDice = toState.armies.coerceIn(1, 2)
            if (manualAttackerDice.size !in 1..maxAtkDice || manualAttackerDice.any { it !in 1..6 }) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Enter 1–$maxAtkDice attacker dice with values 1–6.",
                )
            }
            if (manualDefenderDice.size != expectedDefDice || manualDefenderDice.any { it !in 1..6 }) {
                return RiskActionOutcome(
                    state,
                    accepted = false,
                    errorMessage = "Enter $expectedDefDice defender dice with values 1–6.",
                )
            }
        }

        var atkArmies = fromState.armies
        var defArmies = toState.armies
        var totalAtkLosses = 0
        var totalDefLosses = 0
        var lastAtkDice = emptyList<Int>()
        var lastDefDice = emptyList<Int>()
        var lastAtkRolledDice = emptyList<Int>()
        var lastDefRolledDice = emptyList<Int>()
        var lastAtkKeptCount = 0
        var lastDefKeptCount = 0
        val atkBonusVal = if (atkAirfieldBonus) 1 else 0
        val defBonusVal = if (defAirfieldBonus) 1 else 0
        var rounds = 0
        val minKeep = stopAt.coerceIn(1, atkArmies - 1)
        val rollLimit = if (blitz) maxRounds?.takeIf { it > 0 } else null
        val allRounds = mutableListOf<RiskBattleRoundRoll>()

        do {
            val fullAtkSorted: List<Int>
            val fullDefSorted: List<Int>
            val atkCompareCount: Int
            val defCompareCount: Int
            val atkRoll: List<Int>
            val defRoll: List<Int>
            if (usingManualDice) {
                fullAtkSorted = manualAttackerDice.sortedDescending()
                fullDefSorted = manualDefenderDice.sortedDescending()
                atkCompareCount = fullAtkSorted.size
                defCompareCount = fullDefSorted.size
                atkRoll = if (atkAirfieldBonus && fullAtkSorted.isNotEmpty()) listOf(fullAtkSorted[0] + 1) + fullAtkSorted.drop(1) else fullAtkSorted
                defRoll = if (defAirfieldBonus && fullDefSorted.isNotEmpty()) listOf(fullDefSorted[0] + 1) + fullDefSorted.drop(1) else fullDefSorted
            } else {
                atkCompareCount = if (blitz) {
                    (atkArmies - minKeep).coerceIn(1, 3)
                } else {
                    requestedDice.coerceIn(1, (atkArmies - 1).coerceAtMost(3))
                }
                val atkRollCount = atkCompareCount + (if (atkHasBonusDie) 1 else 0)
                fullAtkSorted = List(atkRollCount) { random.nextInt(1, 7) }.sortedDescending()
                val rawAtk = fullAtkSorted.take(atkCompareCount)
                atkRoll = if (atkAirfieldBonus && rawAtk.isNotEmpty()) listOf(rawAtk[0] + 1) + rawAtk.drop(1) else rawAtk

                defCompareCount = defArmies.coerceIn(1, 2)
                val capitalExtra = if (isCapitalDefense && defArmies >= 3) 1 else 0
                val defRollCount = defCompareCount + capitalExtra + (if (defHasBonusDie) 1 else 0)
                fullDefSorted = List(defRollCount) { random.nextInt(1, 7) }.sortedDescending()
                val rawDef = fullDefSorted.take(defCompareCount)
                defRoll = if (defAirfieldBonus && rawDef.isNotEmpty()) listOf(rawDef[0] + 1) + rawDef.drop(1) else rawDef
            }
            lastAtkDice = atkRoll
            lastDefDice = defRoll
            lastAtkRolledDice = fullAtkSorted
            lastDefRolledDice = fullDefSorted
            lastAtkKeptCount = atkCompareCount
            lastDefKeptCount = defCompareCount
            rounds++

            var roundAtkLosses = 0
            var roundDefLosses = 0
            val pairs = minOf(atkRoll.size, defRoll.size)
            for (i in 0 until pairs) {
                if (atkRoll[i] > defRoll[i]) {
                    defArmies--
                    totalDefLosses++
                    roundDefLosses++
                } else {
                    atkArmies--
                    totalAtkLosses++
                    roundAtkLosses++
                }
            }
            allRounds.add(
                RiskBattleRoundRoll(
                    round = rounds,
                    attackerDice = atkRoll,
                    defenderDice = defRoll,
                    attackerLosses = roundAtkLosses,
                    defenderLosses = roundDefLosses,
                    attackerArmiesAfter = atkArmies,
                    defenderArmiesAfter = defArmies,
                    attackerRolledDice = fullAtkSorted,
                    defenderRolledDice = fullDefSorted,
                    attackerKeptCount = atkCompareCount,
                    defenderKeptCount = defCompareCount,
                    attackerBonusApplied = atkBonusVal,
                    defenderBonusApplied = defBonusVal,
                )
            )
        } while (blitz && defArmies > 0 && atkArmies > minKeep && (rollLimit == null || rounds < rollLimit))

        val compactRoundRolls = if (allRounds.size <= 40) {
            allRounds.toList()
        } else {
            // Preserve first round, evenly sampled intermediate volleys, and final decisive volley
            val sampled = mutableListOf<RiskBattleRoundRoll>()
            val lastIdx = allRounds.lastIndex
            for (slot in 0 until 40) {
                val idx = ((slot.toLong() * lastIdx) / 39L).toInt().coerceIn(0, lastIdx)
                val item = allRounds[idx]
                if (sampled.lastOrNull()?.round != item.round) {
                    sampled.add(item)
                }
            }
            sampled
        }

        val conquered = defArmies <= 0
        val battleReport = RiskBattleReport(
            attackerId = active.id,
            defenderId = defenderId,
            fromTerritoryId = fId,
            toTerritoryId = tId,
            attackerDice = lastAtkDice,
            defenderDice = lastDefDice,
            attackerLosses = totalAtkLosses,
            defenderLosses = totalDefLosses,
            conquered = conquered,
            wasBlitz = blitz,
            roundsFought = rounds,
            attackerModifiers = attackerModifiers,
            defenderModifiers = defenderModifiers,
            requestedMaxRounds = rollLimit,
            roundRolls = compactRoundRolls,
            attackerRolledDice = lastAtkRolledDice,
            defenderRolledDice = lastDefRolledDice,
            attackerKeptCount = lastAtkKeptCount,
            defenderKeptCount = lastDefKeptCount,
            attackerBonusApplied = atkBonusVal,
            defenderBonusApplied = defBonusVal,
        )

        val fromName = RiskWorldAtlas.byId[fId]?.nameEn ?: fId
        val toName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId
        fun formatRolledSide(kept: List<Int>, rolled: List<Int>): String =
            if (rolled.size > kept.size) {
                "[${kept.joinToString(",")} | drop ${rolled.drop(kept.size).joinToString(",")}]"
            } else {
                "[${kept.joinToString(",")}]"
            }
        val diceSummary = "${formatRolledSide(lastAtkDice, lastAtkRolledDice)} vs ${formatRolledSide(lastDefDice, lastDefRolledDice)}"

        val hitCapOrCityTarget = isRevised && state.isCityOrCapital(tId)
        if (!conquered) {
            val updatedTerritories = state.territories + mapOf(
                fId to fromState.copy(armies = atkArmies),
                tId to toState.copy(armies = defArmies),
            )
            val updatedAggression = recordTurnAggression(
                existing = state.recentAggression,
                attackerId = active.id,
                defenderId = defenderId,
                turn = state.turnNumber,
                defenderLosses = totalDefLosses,
                conquered = false,
                brokeContinent = false,
                hitCapitalOrCity = hitCapOrCityTarget && totalDefLosses > 0,
            )
            val reactedMinds = RiskBotDiplomacy.recordAttackReaction(
                state = state,
                attackerId = active.id,
                defenderId = defenderId,
                brokeContinent = false,
                hitCapitalOrCity = hitCapOrCityTarget && totalDefLosses > 0,
                territoriesTaken = 0,
            )
            val summary = when {
                blitz && rollLimit != null -> "${active.name} Quick-Rolled $toName from $fromName ($rounds/$rollLimit rolls, last $diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
                blitz -> "${active.name} Quick-Blitzed $toName from $fromName ($rounds rounds, last $diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
                usingManualDice -> "${active.name} attacked $toName from $fromName (Manual $diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
                else -> "${active.name} attacked $toName from $fromName ($diceSummary): -$totalAtkLosses atk, -$totalDefLosses def."
            }
            val nextState = state.copy(
                territories = updatedTerritories,
                lastBattleReport = battleReport,
                activeAttackOriginId = if (atkArmies >= 2) fId else null,
                activeAttackTargetId = if (atkArmies >= 2) tId else null,
                botMinds = reactedMinds,
                recentAggression = updatedAggression,
                revision = state.revision + 1,
                battleLog = appendLog(workingLog, state.turnNumber, summary, "BATTLE"),
            )
            return RiskActionOutcome(
                state = nextState,
                battleReport = battleReport,
            )
        }

        // Conquered!
        val minAdvance = lastAtkDice.size.coerceAtMost((atkArmies - 1).coerceAtLeast(1))
        val maxAdvance = (atkArmies - 1).coerceAtLeast(1)

        // Revised Edition always advances the minimum required troops automatically (no occupy choice);
        // Classic World Domination & Secret Missions retain the interactive OCCUPY slider when min < max.
        val autoMoveAll = minAdvance == maxAdvance
        val autoResolveOccupy = isRevised || autoMoveAll
        val movedNow = if (isRevised) minAdvance else if (autoMoveAll) maxAdvance else minAdvance
        val tempTerritories = state.territories + mapOf(
            fId to fromState.copy(armies = atkArmies - movedNow),
            tId to toState.copy(ownerId = active.id, armies = movedNow),
        )

        // Destroy defender's Airfield token on the conquered territory (official 2008 rule)
        val destroyedAirfield = state.airfields.any { it.territoryId == tId && it.ownerId == defenderId }
        val updatedAirfields = state.airfields.filterNot { it.territoryId == tId && it.ownerId == defenderId }
        val capturedCityOrCapital = isRevised && state.isCityOrCapital(tId)

        // Check if defender was eliminated!
        val defenderStillAlive = tempTerritories.values.any { it.ownerId == defenderId }
        val spoilsCards = if (!defenderStillAlive && defenderState != null) defenderState.cards else emptyList()

        val controlledNow = controlledContinentsFor(tempTerritories, active.id).size
        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                active.id -> p.copy(
                    cards = p.cards + spoilsCards,
                    territoriesConquered = p.territoriesConquered + 1,
                    territoriesConqueredThisTurn = p.territoriesConqueredThisTurn + 1,
                    citiesConqueredThisTurn = p.citiesConqueredThisTurn + (if (capturedCityOrCapital) 1 else 0),
                    battlesWon = p.battlesWon + 1,
                    continentsHeldPeak = maxOf(p.continentsHeldPeak, controlledNow),
                )
                defenderId -> if (!defenderStillAlive) {
                    p.copy(isEliminated = true, cards = emptyList(), eliminatedByPlayerId = active.id)
                } else p
                else -> p
            }
        }

        val logMsg = buildString {
            append("${active.name} conquered $toName from $fromName")
            if (blitz && rounds > 1) append(" in a $rounds-round Quick-Blitz")
            append(" ($diceSummary, -$totalAtkLosses atk, -$totalDefLosses def)!")
            if (destroyedAirfield) append(" Enemy Airfield destroyed!")
            if (!defenderStillAlive && defenderState != null) {
                append(" ${defenderState.name} eliminated")
                if (spoilsCards.isNotEmpty()) append(" (+${spoilsCards.size} War Cards)")
                append("!")
            }
        }

        val postConquestLog = appendLog(workingLog, state.turnNumber, logMsg, "CONQUEST")
        val targetContinent = RiskWorldAtlas.byId[tId]?.continent
        val brokeContinent = targetContinent != null &&
            controlledContinentsFor(state.territories, defenderId).contains(targetContinent)
        val updatedAggression = recordTurnAggression(
            existing = state.recentAggression,
            attackerId = active.id,
            defenderId = defenderId,
            turn = state.turnNumber,
            defenderLosses = totalDefLosses,
            conquered = true,
            brokeContinent = brokeContinent,
            hitCapitalOrCity = capturedCityOrCapital,
        )
        val livingIdsAfterConquest = updatedPlayers.filter { !it.isEliminated }.map { it.id }.toSet()
        val reactedMinds = RiskBotDiplomacy.recordAttackReaction(
            state = state,
            attackerId = active.id,
            defenderId = defenderId,
            brokeContinent = brokeContinent,
            hitCapitalOrCity = capturedCityOrCapital,
            territoriesTaken = 1,
        )
        val finalBotMinds = pruneBotMindsForLiving(reactedMinds, livingIdsAfterConquest)

        val baseConquestState = state.copy(
            territories = tempTerritories,
            players = updatedPlayers,
            airfields = updatedAirfields,
            botMinds = finalBotMinds,
            recentAggression = updatedAggression,
            conqueredTerritoryThisTurn = true,
            lastBattleReport = battleReport,
            revision = state.revision + 1,
            battleLog = postConquestLog,
        )

        // Check immediate Victory (including reclaiming own Home Capital when holding 3 Objectives!)
        val victory = checkVictory(baseConquestState, active.id)
        if (victory != null) {
            val wonState = baseConquestState.copy(
                phase = RiskPhase.GAME_OVER.name,
                pendingOccupy = null,
                activeAttackOriginId = null,
                activeAttackTargetId = null,
                winnerId = victory.winnerId,
                winReasonEn = victory.reasonEn,
                winReasonFa = victory.reasonFa,
                battleLog = appendLog(baseConquestState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
            )
            return RiskActionOutcome(
                state = wonState,
                battleReport = battleReport,
                territoryConqueredId = tId,
                newlyFinished = true,
            )
        }

        val finalState = if (autoResolveOccupy) {
            val nextFocusOrigin = when {
                movedNow >= 2 -> tId
                (atkArmies - movedNow) >= 2 -> fId
                else -> null
            }
            baseConquestState.copy(
                phase = RiskPhase.ATTACK.name,
                pendingOccupy = null,
                activeAttackOriginId = nextFocusOrigin,
                activeAttackTargetId = null,
            )
        } else {
            val preOccupyTerritories = state.territories + mapOf(
                fId to fromState.copy(armies = atkArmies),
                tId to toState.copy(ownerId = active.id, armies = 0),
            )
            baseConquestState.copy(
                territories = preOccupyTerritories,
                phase = RiskPhase.OCCUPY.name,
                activeAttackOriginId = fId,
                activeAttackTargetId = tId,
                pendingOccupy = RiskPendingOccupy(
                    fromTerritoryId = fId,
                    toTerritoryId = tId,
                    minArmies = minAdvance,
                    maxArmies = maxAdvance,
                ),
            )
        }

        return RiskActionOutcome(
            state = finalState,
            battleReport = battleReport,
            territoryConqueredId = tId,
        )
    }

    private fun handleOccupy(
        state: RiskGameState,
        active: RiskPlayerState,
        requestedCount: Int,
    ): RiskActionOutcome {
        val pending = state.pendingOccupy
        if (state.phaseEnum() != RiskPhase.OCCUPY || pending == null) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No pending conquest occupation.")
        }
        val moveCount = requestedCount.coerceIn(pending.minArmies, pending.maxArmies)
        val fromState = state.territories[pending.fromTerritoryId]!!
        val toState = state.territories[pending.toTerritoryId]!!
        val updatedTerritories = state.territories + mapOf(
            pending.fromTerritoryId to fromState.copy(armies = fromState.armies - moveCount),
            pending.toTerritoryId to toState.copy(ownerId = active.id, armies = moveCount),
        )
        val fromName = RiskWorldAtlas.byId[pending.fromTerritoryId]?.nameEn ?: pending.fromTerritoryId
        val toName = RiskWorldAtlas.byId[pending.toTerritoryId]?.nameEn ?: pending.toTerritoryId
        val nextState = state.copy(
            territories = updatedTerritories,
            pendingOccupy = null,
            phase = RiskPhase.ATTACK.name,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} advanced $moveCount armies from $fromName into $toName.",
                "MOVE",
            ),
        )
        val victory = checkVictory(nextState, active.id)
        if (victory != null) {
            return RiskActionOutcome(
                state = nextState.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(nextState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
            )
        }
        return RiskActionOutcome(nextState)
    }

    private fun handleClaimObjective(
        state: RiskGameState,
        active: RiskPlayerState,
        objectiveId: String?,
    ): RiskActionOutcome {
        if (!state.isRevisedMode()) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Objectives are only active in Revised Edition.")
        }
        val phase = state.phaseEnum()
        if (phase != RiskPhase.REINFORCE && phase != RiskPhase.STARTING_MANEUVER && phase != RiskPhase.ATTACK && phase != RiskPhase.FORTIFY) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Finish current step before claiming an Objective.")
        }
        if (active.hasClaimedObjectiveThisTurn) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "You may claim at most 1 Objective per turn.")
        }
        val targetId = objectiveId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Choose an Objective to claim.")
        val objective = state.objectives.firstOrNull { it.id == targetId }
            ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Objective not found.")
        if (objective.isClaimed) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "That Objective has already been claimed.")
        }
        if (!isObjectiveFulfilled(state, active.id, objective)) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Objective requirements are not yet fulfilled.")
        }

        val claimedObjective = objective.copy(
            claimedByPlayerId = active.id,
            claimedTurn = state.turnNumber,
        )
        val reward = claimedObjective.rewardEnum()
        val updatedObjectives = state.objectives.map { if (it.id == targetId) claimedObjective else it }
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) {
                val extraFortify = if (reward == RiskRewardType.ADDITIONAL_MANEUVER) 1 else 0
                p.copy(
                    claimedObjectiveIds = p.claimedObjectiveIds + targetId,
                    activeRewards = (p.activeRewards + reward.name).distinct(),
                    hasClaimedObjectiveThisTurn = true,
                    fortifiesRemainingThisTurn = (p.fortifiesRemainingThisTurn + extraFortify).coerceAtMost(2),
                )
            } else p
        }

        val claimLog = appendLog(
            state.battleLog,
            state.turnNumber,
            "${active.name} completed Objective \"${claimedObjective.typeEnum().titleEn}\" and revealed Hidden Reward: ${reward.titleEn}!",
            "OBJECTIVE",
        )

        val baseClaimedState = state.copy(
            players = updatedPlayers,
            objectives = updatedObjectives,
            revision = state.revision + 1,
            battleLog = claimLog,
        )

        // Check immediate Victory: 3 Objectives + holding own Home Capital!
        val victory = checkVictory(baseClaimedState, active.id)
        if (victory != null) {
            return RiskActionOutcome(
                state = baseClaimedState.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(claimLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                claimedObjective = claimedObjective,
                newlyFinished = true,
            )
        }

        // If Hidden Reward is an Airfield, transition cleanly to PLACE_AIRFIELD and remember return phase
        if (reward == RiskRewardType.MINOR_AIRFIELD || reward == RiskRewardType.MAJOR_COMMAND_AIRFIELD) {
            val isMajor = reward == RiskRewardType.MAJOR_COMMAND_AIRFIELD
            return RiskActionOutcome(
                state = baseClaimedState.copy(
                    phase = RiskPhase.PLACE_AIRFIELD.name,
                    pendingAirfieldIsMajor = isMajor,
                    phaseBeforeAirfield = state.phase,
                ),
                claimedObjective = claimedObjective,
            )
        }

        return RiskActionOutcome(
            state = baseClaimedState,
            claimedObjective = claimedObjective,
        )
    }

    private fun handlePlaceAirfield(
        state: RiskGameState,
        active: RiskPlayerState,
        territoryId: String?,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.PLACE_AIRFIELD) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No pending Airfield to place.")
        }
        val tId = territoryId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select an owned territory for your Airfield.")
        val tState = state.territories[tId] ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Unknown territory.")
        if (tState.ownerId != active.id) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Airfields must be built on a territory you control.")
        }
        val isMajor = state.pendingAirfieldIsMajor == true
        val token = RiskAirfieldToken(
            territoryId = tId,
            ownerId = active.id,
            isMajorCommandAirfield = isMajor,
        )
        val updatedAirfields = state.airfields.filterNot { it.territoryId == tId } + token
        val returnPhase = state.phaseBeforeAirfield ?: RiskPhase.ATTACK.name
        val label = if (isMajor) "Command Airfield (+1 Atk & Def)" else "Defense Airfield (+1 Def)"
        val tName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId

        return RiskActionOutcome(
            state.copy(
                airfields = updatedAirfields,
                phase = returnPhase,
                pendingAirfieldIsMajor = null,
                phaseBeforeAirfield = null,
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    state.turnNumber,
                    "${active.name} deployed a $label in $tName.",
                    "OBJECTIVE",
                ),
            )
        )
    }

    private fun handleSelectAttackFocus(
        state: RiskGameState,
        active: RiskPlayerState,
        fromId: String?,
        toId: String?,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Attack phase.")
        }
        if (fromId == null) {
            return RiskActionOutcome(
                state.copy(
                    activeAttackOriginId = null,
                    activeAttackTargetId = null,
                    revision = state.revision + 1,
                )
            )
        }
        val fromState = state.territories[fromId]
        if (fromState == null || fromState.ownerId != active.id || fromState.armies < 2) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Invalid attack origin.")
        }
        val sanitizedTarget = toId?.takeIf { it in validAttackTargets(state, active.id, fromId) }
        return RiskActionOutcome(
            state.copy(
                activeAttackOriginId = fromId,
                activeAttackTargetId = sanitizedTarget,
                revision = state.revision + 1,
            )
        )
    }

    private fun handleEndAttack(
        state: RiskGameState,
        active: RiskPlayerState,
    ): RiskActionOutcome {
        if (state.phaseEnum() != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Attack phase.")
        }
        if (!state.isRevisedMode() && active.cards.size >= 6 && state.remainingTroopSupplyForDraft(active.id) > 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Trade a War Card set before ending Attack.")
        }
        return RiskActionOutcome(
            state.copy(
                phase = RiskPhase.FORTIFY.name,
                activeAttackOriginId = null,
                activeAttackTargetId = null,
                revision = state.revision + 1,
            )
        )
    }

    private fun handleFortify(
        state: RiskGameState,
        active: RiskPlayerState,
        fromId: String?,
        toId: String?,
        requestedCount: Int,
        random: Random = Random.Default,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        if (phase != RiskPhase.FORTIFY && phase != RiskPhase.STARTING_MANEUVER) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Not in Fortify or Starting Maneuver phase.")
        }
        if (phase == RiskPhase.FORTIFY && active.fortifiesRemainingThisTurn <= 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "No fortify moves remaining this turn.")
        }
        val fId = fromId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select source territory.")
        val tId = toId ?: return RiskActionOutcome(state, accepted = false, errorMessage = "Select destination territory.")
        val reachable = reachableFortifyTargets(state, active.id, fId)
        if (tId !in reachable) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Destination must be connected through your territories.")
        }
        val fromState = state.territories[fId]!!
        val toState = state.territories[tId]!!
        val moveCount = requestedCount.coerceIn(1, (fromState.armies - 1).coerceAtLeast(1))
        val updatedTerritories = state.territories + mapOf(
            fId to fromState.copy(armies = fromState.armies - moveCount),
            tId to toState.copy(armies = toState.armies + moveCount),
        )
        val fromName = RiskWorldAtlas.byId[fId]?.nameEn ?: fId
        val toName = RiskWorldAtlas.byId[tId]?.nameEn ?: tId

        // Starting Maneuver (Revised Reward): move troops and enter ATTACK!
        if (phase == RiskPhase.STARTING_MANEUVER) {
            return RiskActionOutcome(
                state.copy(
                    territories = updatedTerritories,
                    phase = RiskPhase.ATTACK.name,
                    revision = state.revision + 1,
                    battleLog = appendLog(
                        state.battleLog,
                        state.turnNumber,
                        "${active.name} executed Starting Maneuver: $fromName → $toName (+$moveCount armies).",
                        "MOVE",
                    ),
                )
            )
        }

        val remainingFortifies = (active.fortifiesRemainingThisTurn - 1).coerceAtLeast(0)
        val updatedPlayers = state.players.map { p ->
            if (p.id == active.id) p.copy(fortifiesRemainingThisTurn = remainingFortifies) else p
        }
        val fortifiedState = state.copy(
            territories = updatedTerritories,
            players = updatedPlayers,
            fortifiedThisTurn = true,
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${active.name} fortified $toName from $fromName (+$moveCount armies).",
                "MOVE",
            ),
        )
        val victory = checkVictory(fortifiedState, active.id)
        if (victory != null) {
            return RiskActionOutcome(
                state = fortifiedState.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(fortifiedState.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
            )
        }
        // Additional Maneuver reward grants a 2nd Fortify move before ending turn!
        if (state.isRevisedMode() && remainingFortifies > 0) {
            return RiskActionOutcome(fortifiedState)
        }
        val refreshedActive = fortifiedState.playerById(active.id) ?: active
        return handleEndTurn(fortifiedState, refreshedActive, random)
    }

    private fun handleEndTurn(
        state: RiskGameState,
        active: RiskPlayerState,
        random: Random,
    ): RiskActionOutcome {
        val phase = state.phaseEnum()
        if (phase != RiskPhase.FORTIFY && phase != RiskPhase.ATTACK) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Finish reinforcing before ending turn.")
        }
        if (!state.isRevisedMode() && active.cards.size >= 6 && state.remainingTroopSupplyForDraft(active.id) > 0) {
            return RiskActionOutcome(state, accepted = false, errorMessage = "Trade a War Card set before ending turn.")
        }
        val preEndVictory = checkVictory(state, active.id)
        if (preEndVictory != null) {
            return RiskActionOutcome(
                state = state.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = preEndVictory.winnerId,
                    winReasonEn = preEndVictory.reasonEn,
                    winReasonFa = preEndVictory.reasonFa,
                    revision = state.revision + 1,
                    battleLog = appendLog(state.battleLog, state.turnNumber, preEndVictory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
            )
        }
        // Award 1 War Card if at least 1 territory was conquered this turn OR Guaranteed Card reward is active
        var deck = state.cardDeck
        var discard = state.discardPile
        var earnedCard: RiskCard? = null
        val guaranteedCard = state.isRevisedMode() && active.hasReward(RiskRewardType.GUARANTEED_CARD)
        if (state.conqueredTerritoryThisTurn || guaranteedCard) {
            if (deck.isEmpty() && discard.isNotEmpty()) {
                deck = discard.shuffled(random)
                discard = emptyList()
            }
            if (deck.isNotEmpty()) {
                earnedCard = deck.first()
                deck = deck.drop(1)
            }
        }

        val playersAfterCard = state.players.map { p ->
            if (p.id == active.id) {
                p.copy(
                    cards = if (earnedCard != null) p.cards + earnedCard else p.cards,
                    citiesConqueredThisTurn = 0,
                    territoriesConqueredThisTurn = 0,
                    hasClaimedObjectiveThisTurn = false,
                )
            } else p
        }

        val nextIdx = nextLivingPlayerIndex(playersAfterCard, state.activePlayerIndex)
        val wrapped = nextIdx <= state.activePlayerIndex
        val nextTurn = if (wrapped) state.turnNumber + 1 else state.turnNumber
        val nextPlayer = playersAfterCard[nextIdx]
        val stateForNextBreakdown = state.copy(players = playersAfterCard)
        val breakdown = calculateTurnReinforcements(stateForNextBreakdown, nextPlayer.id)
        val cappedTurnReinforcements = capByTroopSupply(stateForNextBreakdown, nextPlayer.id, breakdown.total)
        val controlledContinentsCount = breakdown.continentBonuses.size
        val nextZeroContinents = zeroContinentsFor(state.territories, nextPlayer.id)
        val nextFortifyAllowance = if (state.isRevisedMode() && nextPlayer.hasReward(RiskRewardType.ADDITIONAL_MANEUVER)) 2 else 1

        val playersForNextTurn = playersAfterCard.mapIndexed { idx, p ->
            if (idx == nextIdx) {
                p.copy(
                    reinforcementsRemaining = cappedTurnReinforcements,
                    continentsHeldPeak = maxOf(p.continentsHeldPeak, controlledContinentsCount),
                    fortifiesRemainingThisTurn = nextFortifyAllowance,
                    startingZeroContinents = nextZeroContinents,
                    citiesConqueredThisTurn = 0,
                    territoriesConqueredThisTurn = 0,
                    hasClaimedObjectiveThisTurn = false,
                )
            } else p
        }

        val livingIds = playersForNextTurn.filter { !it.isEliminated }.map { it.id }.toSet()
        val endTurnBotMinds = pruneBotMindsForLiving(state.botMinds, livingIds)
        val aggressionCutoff = (nextTurn - 5).coerceAtLeast(1)
        val endTurnAggression = state.recentAggression.filter {
            it.turn >= aggressionCutoff && it.attackerId in livingIds && it.defenderId in livingIds
        }

        val cardNote = when {
            earnedCard != null && state.isRevisedMode() -> " (${active.name} earned a ${earnedCard.stars}★ Card)"
            earnedCard != null -> " (${active.name} earned 1 War Card)"
            else -> ""
        }
        val capNote = if (cappedTurnReinforcements < breakdown.total) " (supply cap ${state.troopLimitPerPlayer})" else ""
        val nextState = withRefreshedActiveBotMind(
            state.copy(
                turnNumber = nextTurn,
                activePlayerIndex = nextIdx,
                phase = RiskPhase.REINFORCE.name,
                activeAttackOriginId = null,
                activeAttackTargetId = null,
                players = playersForNextTurn,
                cardDeck = deck,
                discardPile = discard,
                botMinds = endTurnBotMinds,
                recentAggression = endTurnAggression,
                conqueredTerritoryThisTurn = false,
                fortifiedThisTurn = false,
                pendingOccupy = null,
                turnReinforcements = emptyList(),
                revision = state.revision + 1,
                battleLog = appendLog(
                    state.battleLog,
                    nextTurn,
                    "${nextPlayer.name}'s turn (+$cappedTurnReinforcements reinforcements$capNote)$cardNote.",
                    "INFO",
                ),
            )
        )
        return RiskActionOutcome(
            state = nextState,
            continentsBonusEarnedCount = controlledContinentsCount,
        )
    }

    data class VictoryCheckResult(
        val winnerId: String,
        val reasonEn: String,
        val reasonFa: String,
    )

    fun checkVictory(state: RiskGameState, candidatePlayerId: String): VictoryCheckResult? {
        val living = state.players.filter { !it.isEliminated }
        if (living.size == 1) {
            val champ = living.first()
            return VictoryCheckResult(
                winnerId = champ.id,
                reasonEn = "${champ.name} achieved Total World Domination!",
                reasonFa = "${champ.name} به سلطه کامل جهانی دست یافت!",
            )
        }
        val candidate = state.playerById(candidatePlayerId) ?: return null
        if (candidate.isEliminated) return null

        val ownedCount = territoryCountFor(state, candidate.id)
        if (ownedCount >= RiskWorldAtlas.territories.size) {
            return VictoryCheckResult(
                winnerId = candidate.id,
                reasonEn = "${candidate.name} conquered all 42 territories!",
                reasonFa = "${candidate.name} هر ۴۲ سرزمین جهان را فتح کرد!",
            )
        }

        if (state.isRevisedMode()) {
            if (candidate.claimedObjectiveIds.size >= REVISED_OBJECTIVES_TO_WIN && controlsHomeCapital(state, candidate.id)) {
                return VictoryCheckResult(
                    winnerId = candidate.id,
                    reasonEn = "${candidate.name} completed 3 Objectives while holding their Home Capital!",
                    reasonFa = "${candidate.name} ۳ هدف را با حفظ پایتخت خود تکمیل کرد و پیروز شد!",
                )
            }
            return null
        }

        if (state.victoryModeEnum() == RiskVictoryMode.SECRET_MISSIONS) {
            val mission = candidate.secretMissionId?.let { RiskWorldAtlas.missionById[it] } ?: return null
            if (isSecretMissionFulfilled(state, candidate, mission)) {
                return VictoryCheckResult(
                    winnerId = candidate.id,
                    reasonEn = "${candidate.name} completed Secret Mission: ${mission.titleEn}!",
                    reasonFa = "${candidate.name} مأموریت مخفی «${mission.titleFa}» را کامل کرد!",
                )
            }
        }
        return null
    }

    fun isSecretMissionFulfilled(
        state: RiskGameState,
        player: RiskPlayerState,
        mission: com.example.games.risk.model.RiskSecretMissionDef,
    ): Boolean {
        val ownedTerritories = state.territories.values.filter { it.ownerId == player.id }
        val controlledContinents = controlledContinentsFor(state.territories, player.id).toSet()
        return when (mission.kind) {
            RiskMissionKind.CONQUER_TWO_CONTINENTS ->
                mission.requiredContinents.all { it in controlledContinents }

            RiskMissionKind.CONQUER_TWO_CONTINENTS_PLUS_THIRD ->
                mission.requiredContinents.all { it in controlledContinents } &&
                    controlledContinents.size >= mission.requiredContinents.size + 1

            RiskMissionKind.CONTROL_24_TERRITORIES ->
                ownedTerritories.size >= 24

            RiskMissionKind.CONTROL_18_WITH_TWO_ARMIES ->
                ownedTerritories.count { it.armies >= 2 } >= 18

            RiskMissionKind.ELIMINATE_TARGET_OR_24 -> {
                val targetColor = mission.targetColorIndex
                val targetPlayer = state.players.firstOrNull { it.colorIndex == targetColor && it.id != player.id }
                if (targetPlayer == null) {
                    ownedTerritories.size >= 24
                } else if (targetPlayer.isEliminated) {
                    if (targetPlayer.eliminatedByPlayerId == player.id) true else ownedTerritories.size >= 24
                } else {
                    false
                }
            }
        }
    }

    private fun nextLivingPlayerIndex(players: List<RiskPlayerState>, currentIndex: Int): Int {
        if (players.isEmpty()) return 0
        var idx = (currentIndex + 1) % players.size
        repeat(players.size) {
            if (!players[idx].isEliminated) return idx
            idx = (idx + 1) % players.size
        }
        return currentIndex
    }

    // ==================== DISCONNECT GRACE, KICK-TO-BOT & SEAT RECLAIM ====================

    /**
     * Marks a human commander as disconnected and starts the 1:30 (90s) reconnect grace window.
     * No-op if the player is already eliminated, already a bot, or already counting down.
     */
    fun markPlayerDisconnected(
        state: RiskGameState,
        playerId: String,
        nowEpochMs: Long,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated || target.isBot || target.disconnectedAtEpochMs != null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = nowEpochMs) else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} disconnected — 1:30 window to reconnect before Bot takeover.",
                "INFO",
            ),
        )
    }

    /**
     * Clears a player's reconnect countdown if they return within the 1:30 grace window.
     */
    fun markPlayerReconnected(
        state: RiskGameState,
        playerId: String,
    ): RiskGameState {
        val target = state.playerById(playerId) ?: return state
        if (target.disconnectedAtEpochMs == null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) p.copy(disconnectedAtEpochMs = null) else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} reconnected and resumed command.",
                "INFO",
            ),
        )
    }

    /**
     * Converts a human seat into an AI Bot (either after 1:30 disconnect expiry or explicit Host kick).
     * Inherits the match's [RiskGameState.defaultBotDifficulty] unless already configured.
     */
    fun replacePlayerWithBot(
        state: RiskGameState,
        playerId: String,
        reason: String = BOT_REASON_HOST_KICKED,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated || target.isBot) return state

        val diff = state.defaultBotDifficultyEnum()
        val reasonText = if (reason == BOT_REASON_DISCONNECT_TIMEOUT) {
            "${target.name}'s reconnect timer expired — ${diff.titleEn} Bot took command."
        } else {
            "Host replaced ${target.name} with a ${diff.titleEn} Bot."
        }

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    p.copy(
                        isBot = true,
                        botDifficulty = diff.name,
                        originalHumanSeat = true,
                        disconnectedAtEpochMs = null,
                        replacedByBotReason = reason,
                    )
                } else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(state.battleLog, state.turnNumber, reasonText, "INFO"),
        )
    }

    /**
     * Allows a returning human commander whose seat was converted to a Bot to reclaim control.
     */
    fun reclaimSeatFromBot(
        state: RiskGameState,
        playerId: String,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val target = state.playerById(playerId) ?: return state
        if (target.isEliminated) return state
        if (target.replacedByBotReason == BOT_REASON_HOST_KICKED) return state
        val needsReclaim = target.isBot && (target.originalHumanSeat || target.replacedByBotReason != null)
        if (!needsReclaim && target.disconnectedAtEpochMs == null) return state

        return state.copy(
            players = state.players.map { p ->
                if (p.id == playerId) {
                    p.copy(
                        isBot = false,
                        disconnectedAtEpochMs = null,
                        replacedByBotReason = null,
                    )
                } else p
            },
            revision = state.revision + 1,
            battleLog = appendLog(
                state.battleLog,
                state.turnNumber,
                "${target.name} reclaimed command from the Bot!",
                "INFO",
            ),
        )
    }

    /**
     * Evaluates all disconnected human seats against [RECONNECT_GRACE_MS] and automatically
     * converts any seat whose 1:30 grace period has elapsed into a Bot.
     */
    fun processExpiredDisconnects(
        state: RiskGameState,
        nowEpochMs: Long,
    ): RiskGameState {
        if (state.phaseEnum() == RiskPhase.GAME_OVER) return state
        val expiredIds = state.players
            .filter {
                !it.isEliminated && !it.isBot &&
                    DisconnectGraceCore.hasGraceExpired(it.disconnectedAtEpochMs, nowEpochMs, RECONNECT_GRACE_MS)
            }
            .map { it.id }
        if (expiredIds.isEmpty()) return state

        var updated = state
        for (pid in expiredIds) {
            updated = replacePlayerWithBot(updated, pid, BOT_REASON_DISCONNECT_TIMEOUT)
        }
        return updated
    }

    private fun withVictoryCheck(
        state: RiskGameState,
        candidatePlayerId: String,
        cardSetTraded: Boolean = false,
    ): RiskActionOutcome {
        val victory = checkVictory(state, candidatePlayerId)
        return if (victory != null) {
            RiskActionOutcome(
                state = state.copy(
                    phase = RiskPhase.GAME_OVER.name,
                    winnerId = victory.winnerId,
                    winReasonEn = victory.reasonEn,
                    winReasonFa = victory.reasonFa,
                    battleLog = appendLog(state.battleLog, state.turnNumber, victory.reasonEn, "VICTORY"),
                ),
                newlyFinished = true,
                cardSetTraded = cardSetTraded,
            )
        } else {
            RiskActionOutcome(state = state, cardSetTraded = cardSetTraded)
        }
    }

    private fun appendLog(
        log: List<RiskLogEntry>,
        turn: Int,
        summary: String,
        category: String,
    ): List<RiskLogEntry> {
        val nextSeq = (log.lastOrNull()?.id?.substringAfterLast('_')?.toIntOrNull() ?: log.size) + 1
        val hash = (summary.hashCode() * 31 + category.hashCode()).toUInt().toString(16)
        return (log + RiskLogEntry(
            id = "rlog_${turn}_${hash}_$nextSeq",
            turn = turn,
            summary = summary,
            category = category,
        )).takeLast(120)
    }
}
