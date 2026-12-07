package com.example.games.deadofwinter.engine

import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.LobbySeat
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowCrises
import com.example.games.deadofwinter.data.DowCrossroads
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.data.DowModules
import com.example.games.deadofwinter.data.DowObjectives
import com.example.games.deadofwinter.model.*
import java.util.UUID
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Deterministic Dead of Winter rules engine.
 *
 * The engine is platform-free and testable with a seeded [Random]. Every action is validated and
 * returned as a [DowActionOutcome]; invalid actions never mutate the authoritative state.
 */
object DowEngine {

    const val RECONNECT_GRACE_MS = 90_000L
    private const val MAX_LOG = 180
    private const val COLONY_SURVIVOR_CAPACITY = 8

    // -----------------------------------------------------------------------
    // Setup
    // -----------------------------------------------------------------------

    fun createNewMatch(
        seats: List<LobbySeat>,
        mode: GameMode,
        settings: DowGameSettings = DowGameSettings(),
        defaultBotDifficulty: DowBotDifficulty = DowBotDifficulty.MEDIUM,
        sessionId: String = "dow_${UUID.randomUUID().toString().take(8)}",
        random: Random = Random.Default,
    ): DowGameState {
        require(seats.size in 2..5) { "Dead of Winter supports 2 to 5 players." }

        val scenarios = DowObjectives.scenariosFor(settings)
        val scenario = settings.scenarioId?.let { id -> scenarios.firstOrNull { it.id == id } }
            ?: scenarios.randomOrNull(random)
            ?: DowObjectives.mainObjectives.first()
        val hardcore = settings.isHardcore() || settings.isCoop()
        val goal = if (hardcore) scenario.hardcoreGoal else scenario.goal
        val startingMorale = if (hardcore) scenario.hardcoreMorale else scenario.startingMorale

        val survivorPool = DowContent.survivorsFor(settings).map { it.id }.toMutableList()
        survivorPool.shuffle(random)
        val starterDeck = DowItems.starterDeck(settings, random)

        var seq = 0
        val players = seats.mapIndexed { index, seat ->
            val isLoneWolf = settings.isLoneWolf() && index == seats.lastIndex && seats.size >= 3
            val survivorCount = when {
                isLoneWolf -> 3
                seats.size == 2 && (settings.isCoop() || settings.isPrisonersDilemma() || settings.hasVariant(DowVariant.BETRAYAL)) -> 3
                else -> 2
            }
            val dealt = (0 until survivorCount)
                .mapNotNull { survivorPool.removeFirstOrNull() }
                .sortedByDescending { DowContent.survivorById(it)?.influence ?: 0 }
            val startLocation = if (isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID
            val survivors = dealt.mapIndexed { sIndex, cardId ->
                DowSurvivorState(
                    instanceId = "sv_${seq++}",
                    cardId = cardId,
                    locationId = startLocation,
                    isLeader = sIndex == 0,
                )
            }
            val hand = (0 until if (seats.size == 2) 7 else 5).mapNotNull { starterDeck.removeFirstOrNull() }
            DowPlayerState(
                id = seat.id,
                name = seat.name,
                colorIndex = seat.colorIndex,
                avatarId = seat.avatarId,
                isBot = seat.isBot,
                botDifficulty = seat.botDifficulty ?: defaultBotDifficulty.name,
                originalHumanSeat = !seat.isBot,
                isLoneWolf = isLoneWolf,
                survivors = survivors,
                hand = hand,
            )
        }

        val withSecrets = assignSecretObjectives(players, settings, random)
        val crisisDeck = DowCrises.poolFor(settings).map { it.id }.shuffled(random).toMutableList()
        val crossroadsDeck = if (settings.crossroadsEnabled) {
            DowCrossroads.poolFor(settings).map { it.id }.shuffled(random).toMutableList()
        } else {
            mutableListOf()
        }
        val blocked = mutableSetOf<DowModule>()
        val locations = DowBoard.locationsFor(settings)
            .filter { it.id != DowBoard.COLONY_ID }
            .associate { location ->
                location.id to DowLocationState(
                    id = location.id,
                    itemDeck = DowItems.buildDeck(location.deck, settings, random),
                )
            }

        val firstIndex = withSecrets.indices.maxByOrNull { index ->
            (withSecrets[index].leader()?.cardId?.let { DowContent.survivorById(it)?.influence } ?: 0) +
                random.nextInt(0, 2)
        } ?: 0

        var state = DowGameState(
            sessionId = sessionId,
            mode = mode.name,
            settings = settings.copy(defaultBotDifficulty = defaultBotDifficulty.name),
            round = 1,
            maxRounds = scenario.rounds,
            phase = DowPhase.PLAYER_TURNS.name,
            activePlayerIndex = firstIndex,
            firstPlayerIndex = firstIndex,
            players = withSecrets,
            colony = DowColonyState(
                morale = startingMorale,
                improvements = if (settings.hasModule(DowModule.IMPROVEMENTS)) {
                    DowModules.improvements.shuffled(random).take(4).map { DowImprovementState(it.id) }
                } else emptyList(),
            ),
            locations = locations,
            survivorDeck = survivorPool,
            crisisDeck = crisisDeck,
            crossroadsDeck = crossroadsDeck,
            mainObjectiveId = scenario.id,
            exiledObjectiveDeck = DowObjectives.exiledObjectives.shuffled(random).map { it.id }.toMutableList(),
            raxxon = if (settings.hasModule(DowModule.RAXXON)) {
                val experiments = DowModules.experiments.shuffled(random).map { it.id }
                DowRaxxonState(
                    experimentDeck = experiments.drop(1),
                    currentExperimentId = experiments.firstOrNull(),
                    containmentCode = List(2) { random.nextInt(1, 7) },
                )
            } else null,
            loneWolf = if (settings.isLoneWolf()) DowLoneWolfState() else null,
            botMinds = withSecrets.filter { it.isBot }.associate { it.id to DowBotMindState() },
        )

        // Scenario setup: zombies, helpless survivors, module pressure.
        repeat(scenario.startZombiesColony) { state = addZombieToColony(state) }
        val external = state.locations.keys.toList()
        repeat(scenario.startZombiesLocations) {
            if (external.isNotEmpty()) state = addZombieToLocation(state, external.random(random))
        }
        if (scenario.id == "too_many_mouths" || scenario.id == "a_new_beginning") {
            state = state.copy(colony = state.colony.copy(helpless = 1))
        }
        if (settings.hasModule(DowModule.BANDITS)) {
            repeat(2) {
                if (external.isNotEmpty()) {
                    val loc = external.random(random)
                    state = state.copy(
                        locations = state.locations + (loc to state.locations.getValue(loc).copy(bandits = state.locations.getValue(loc).bandits + 1))
                    )
                }
            }
        }
        if (settings.hasVariant(DowVariant.DESPAIR)) {
            state = addDespairToRandomSurvivor(state, random)
        }

        state = log(state, "The colony gathers. Story: ${scenario.titleEn}.", "SETUP")
        state = log(
            state,
            "Morale $startingMorale, ${scenario.rounds} rounds, ${state.players.size} players. The first player is ${state.players[firstIndex].name}.",
            "SETUP",
        )
        state = rollActionDice(state, random)
        state = revealCrisis(state, random)
        state = beginPlayerTurn(state, random)
        return state
    }

    private fun assignSecretObjectives(
        players: List<DowPlayerState>,
        settings: DowGameSettings,
        random: Random,
    ): List<DowPlayerState> {
        if (settings.isCoop()) return players.map { it.copy(secretObjectiveId = null, isBetrayer = false) }

        val nonBetrayal = DowObjectives.secretPoolFor(settings, betrayal = false).shuffled(random)
        val betrayal = DowObjectives.secretPoolFor(settings, betrayal = true).shuffled(random)
        if (betrayal.isEmpty()) return players.map { it.copy(secretObjectiveId = nonBetrayal.firstOrNull()?.id) }

        val guaranteesBetrayer = settings.betrayalGuaranteed || settings.isPrisonersDilemma() || settings.hasVariant(DowVariant.BETRAYAL)
        if (guaranteesBetrayer) {
            val betrayerIndex = random.nextInt(players.size)
            var nonIndex = 0
            return players.mapIndexed { index, player ->
                if (index == betrayerIndex) {
                    val objective = betrayal.randomOrNull(random)
                    player.copy(secretObjectiveId = objective?.id, isBetrayer = objective != null)
                } else {
                    val objective = nonBetrayal.getOrNull(nonIndex % nonBetrayal.size)
                    nonIndex++
                    player.copy(secretObjectiveId = objective?.id, isBetrayer = false)
                }
            }
        }

        // Official-style hidden pool: two non-betrayal objectives per player plus one betrayal card.
        val pool = (nonBetrayal.take(players.size * 2) + betrayal.take(1)).shuffled(random)
        return players.mapIndexed { index, player ->
            val objective = pool.getOrNull(index)
            player.copy(secretObjectiveId = objective?.id, isBetrayer = objective?.isBetrayal == true)
        }
    }

    // -----------------------------------------------------------------------
    // Action dispatch
    // -----------------------------------------------------------------------

    fun applyAction(
        state: DowGameState,
        action: DowAction,
        random: Random = Random.Default,
    ): DowActionOutcome {
        if (state.isOver()) return reject(state, "This story has already ended.")
        if (state.players.isNotEmpty() && state.players.all { it.isEliminated }) {
            return DowActionOutcome(finishGame(state, DowVictoryType.COLONY_COLLAPSED), gameEnded = true)
        }
        when (action.actionType) {
            DowActionTypes.HEARTBEAT -> return DowActionOutcome(state)
            DowActionTypes.DISCONNECT -> return DowActionOutcome(markPlayerDisconnected(state, action.senderId, System.currentTimeMillis()))
            DowActionTypes.RECLAIM_SEAT -> return DowActionOutcome(reclaimSeatFromBot(state, action.senderId))
        }

        state.pendingSearch?.let { pending ->
            if (action.actionType != DowActionTypes.RESOLVE_SEARCH || action.senderId != pending.playerId) {
                return reject(state, "Resolve the search before doing anything else.")
            }
            return handleResolveSearch(state, pending, action.keepIndex, random)
        }
        state.pendingExile?.let { pending ->
            if (action.actionType != DowActionTypes.CAST_EXILE_VOTE) {
                return reject(state, "A vote to exile is in progress.")
            }
            if (action.senderId !in pending.waitingFor) {
                return reject(state, "You have already voted in this exile.")
            }
            return handleCastExileVote(state, action.senderId, action.voteYes, random)
        }
        state.activeCrossroads?.let { active ->
            if (action.actionType != DowActionTypes.RESOLVE_CROSSROADS) {
                return reject(state, "A crossroads card is waiting for your choice.")
            }
            if (action.senderId != active.playerId) {
                return reject(state, "Only the active player can resolve this crossroads.")
            }
            return handleResolveCrossroads(state, action.optionIndex, action.survivorId, random)
        }

        if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
            return if (action.actionType == DowActionTypes.RESOLVE_COLONY_PHASE) {
                resolveColonyPhase(state, random)
            } else {
                reject(state, "The colony phase must be resolved first.")
            }
        }
        if (state.phaseEnum() != DowPhase.PLAYER_TURNS) return reject(state, "No player actions are allowed now.")

        val active = state.activePlayer() ?: return reject(state, "No active player.")
        if (action.senderId.isNotBlank() && action.senderId != active.id) {
            return reject(state, "It is ${active.name}'s turn.")
        }

        return when (action.actionType) {
            DowActionTypes.MOVE -> handleMove(state, active, action, random)
            DowActionTypes.ATTACK_ZOMBIE -> handleAttackZombie(state, active, action, random)
            DowActionTypes.ATTACK_SURVIVOR -> handleAttackSurvivor(state, active, action, random)
            DowActionTypes.SEARCH -> handleSearch(state, active, action)
            DowActionTypes.BARRICADE -> handleBarricade(state, active, action)
            DowActionTypes.CLEAN_WASTE -> handleCleanWaste(state, active, action)
            DowActionTypes.ATTRACT -> handleAttract(state, active, action)
            DowActionTypes.PLAY_ITEM -> handlePlayItem(state, active, action, random)
            DowActionTypes.ADD_TO_CRISIS -> handleAddToCrisis(state, active, action)
            DowActionTypes.SPEND_FOOD -> handleSpendFood(state, active, action)
            DowActionTypes.USE_ABILITY -> handleUseAbility(state, active, action, random)
            DowActionTypes.HAND_OFF -> handleHandOff(state, active, action)
            DowActionTypes.VOTE_TO_EXILE -> handleVoteToExile(state, active, action, random)
            DowActionTypes.BUILD_IMPROVEMENT -> handleBuildImprovement(state, active, action, random)
            DowActionTypes.CONTAIN_RAXXON -> handleContainRaxxon(state, active, action)
            DowActionTypes.ATTACK_BANDIT -> handleAttackBandit(state, active, action, random)
            DowActionTypes.END_TURN -> handleEndTurn(state, active, random)
            else -> reject(state, "Unknown Dead of Winter action: ${action.actionType}")
        }
    }

    // -----------------------------------------------------------------------
    // Player turn handlers
    // -----------------------------------------------------------------------

    private fun handleMove(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        if (survivor.movedThisTurn) return reject(state, "This survivor has already moved this turn.")
        val destination = action.destinationId ?: return reject(state, "Choose a destination.")
        if (destination == DowBoard.LONE_WOLF_DEN && !active.isLoneWolf) return reject(state, "Only the Lone Wolf may enter the den.")
        if (survivor.locationId == DowBoard.LONE_WOLF_DEN && !active.isLoneWolf) return reject(state, "That survivor is not yours to move.")
        if (destination != DowBoard.COLONY_ID && state.locations[destination] == null) return reject(state, "Unknown destination.")
        val capacity = if (destination == DowBoard.COLONY_ID) COLONY_SURVIVOR_CAPACITY else
            DowBoard.locationById(destination)?.survivorCapacity ?: 4
        if (state.occupiedSurvivorSpaces(destination) >= capacity) return reject(state, "There is no room at that location.")

        var s = state
        var player = active
        var noExposure = false
        val fuelId = action.itemId
        if (fuelId != null && fuelId in player.hand && DowContent.itemById(fuelId)?.playEffect == DowPlayEffect.FUEL_MOVE) {
            player = player.copy(hand = player.hand - fuelId)
            s = replacePlayer(s, player)
            s = addToWaste(s, fuelId, player.isExiled)
            noExposure = true
            s = log(s, "${active.name} burns a fuel card to move quietly.", "MOVE")
        } else if (player.freeMoves > 0) {
            player = player.copy(freeMoves = player.freeMoves - 1)
            s = replacePlayer(s, player)
            noExposure = true
        } else if (hasPassiveAbility(s, player, DowAbilityKind.MOVE_NO_EXPOSURE, survivor)) {
            noExposure = true
        }

        s = updateSurvivor(s, player.id, survivor.instanceId) { it.copy(locationId = destination, movedThisTurn = true) }
        player = s.playerById(player.id)!!
        player = player.copy(stats = player.stats.copy(moves = player.stats.moves + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} moves a survivor to ${DowBoard.nameFor(destination, false)}.", "MOVE")

        val rolls = mutableListOf<DowDiceRoll>()
        if (!noExposure) {
            s = resolveExposure(s, player.id, survivor.instanceId, random, rolls)
        }
        s = triggerCrossroads(s, DowTriggerType.MOVE, "MOVE")
        val ended = s.isOver()
        return DowActionOutcome(
            state = s,
            rolls = rolls,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = ended,
            newLogEntries = s.log.takeLast(4),
        )
    }

    private fun handleAttackZombie(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val locationId = survivor.locationId
        val location = state.locations[locationId]
        val zombiesHere = if (locationId == DowBoard.COLONY_ID) state.colony.entranceZombies.sum() else
            (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
        if (zombiesHere <= 0) return reject(state, "There is no zombie at that location.")
        val required = effectiveAttack(state, active, survivor)
        val spent = takeDie(state, active.id, action.dieIndex, required)
            ?: return reject(state, "You need an action die of $required or higher.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val dieValue = spent.second

        val special = (location?.specialZombies ?: 0) > 0
        s = if (special) {
            s.copy(locations = s.locations + (locationId to location!!.copy(specialZombies = location.specialZombies - 1)))
        } else if (locationId == DowBoard.COLONY_ID) {
            killColonyZombie(s)
        } else {
            s.copy(locations = s.locations + (locationId to location!!.copy(zombies = location.zombies - 1)))
        }
        player = player.copy(stats = player.stats.copy(zombiesKilled = player.stats.zombiesKilled + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} attacks a ${if (special) "Raxxon subject" else "zombie"} with a $dieValue.", "ATTACK")

        val rolls = mutableListOf<DowDiceRoll>()
        if (!hasPassiveAbility(s, player, DowAbilityKind.ATTACK_NO_EXPOSURE, survivor)) {
            s = resolveExposure(s, player.id, survivor.instanceId, random, rolls)
        }
        if (special && !s.isOver()) {
            s = addWoundToSurvivor(s, player.id, survivor.instanceId, 1, random)
            s = log(s, "The experiment's encounter card leaves a mark.", "ATTACK")
        }
        s = triggerCrossroads(s, DowTriggerType.ATTACK, "ATTACK")
        return DowActionOutcome(
            state = s,
            rolls = rolls,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(4),
        )
    }

    private fun handleAttackSurvivor(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (state.isCoop()) return reject(state, "Survivors cannot attack each other in co-op.")
        if (state.isBetrayalEnabled() && state.settings.isPrisonersDilemma()) {
            return reject(state, "Prisoner's Dilemma does not allow attacking survivors.")
        }
        val attacker = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val targetPlayer = state.playerById(action.targetPlayerId) ?: return reject(state, "Choose a target player.")
        if (targetPlayer.id == active.id) return reject(state, "You cannot attack your own survivors.")
        val target = targetPlayer.survivorById(action.targetSurvivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose a target survivor.")
        if (target.locationId != attacker.locationId) return reject(state, "The target must share a location.")
        val required = effectiveAttack(state, active, attacker)
        val spent = takeDie(state, active.id, action.dieIndex, required)
            ?: return reject(state, "You need an action die of $required or higher.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val dieValue = spent.second
        player = player.copy(stats = player.stats.copy(betrayalActions = player.stats.betrayalActions + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} attacks ${targetPlayer.name}'s survivor. A quiet, ugly act.", "BETRAYAL")

        if (dieValue <= effectiveAttack(s, targetPlayer, target)) {
            s = addWoundToSurvivor(s, targetPlayer.id, target.instanceId, 1, random, attackerId = active.id)
            val victim = s.playerById(targetPlayer.id)!!
            if (victim.hand.isNotEmpty()) {
                val stolen = victim.hand.random(random)
                s = replacePlayer(s, victim.copy(hand = victim.hand - stolen))
                val attackerNow = s.playerById(active.id)!!
                s = replacePlayer(s, attackerNow.copy(hand = attackerNow.hand + stolen))
                s = log(s, "${player.name} takes a card from ${targetPlayer.name}.", "BETRAYAL")
            }
        } else {
            s = log(s, "The attack misses.", "BETRAYAL")
        }
        s = adjustSuspicion(s, active.id, 3)
        s = triggerCrossroads(s, DowTriggerType.ATTACK, "ATTACK")
        return DowActionOutcome(
            state = s,
            gameEnded = s.isOver(),
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            newLogEntries = s.log.takeLast(4),
        )
    }

    private fun handleSearch(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val locationId = survivor.locationId
        if (locationId == DowBoard.COLONY_ID) return reject(state, "The colony has no search deck.")
        val location = state.locations[locationId] ?: return reject(state, "This location cannot be searched.")
        if (!(DowBoard.locationById(locationId)?.searchable ?: true)) return reject(state, "This location cannot be searched.")
        if (location.itemDeck.isEmpty()) return reject(state, "The search deck at this location is empty.")
        if (hasPassiveAbility(state, active, DowAbilityKind.SEARCH_EXTRA, survivor, requireLocation = true) &&
            DowContent.survivorById(survivor.cardId)?.tags?.isNotEmpty() == true
        ) {
            // location-specific search specialists still need the right location; validated below
        }
        if (DowContent.survivorById(survivor.cardId)?.id == "danica_walker" && location.zombies > 0) {
            return reject(state, "Danica cannot search while she shares a location with zombies.")
        }
        val required = effectiveSearch(state, active, survivor)
        val spent = takeDie(state, active.id, action.dieIndex, required)
            ?: return reject(state, "You need an action die of $required or higher.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val noiseCapacity = (3 - location.noise).coerceAtLeast(0)
        val extra = action.noise.coerceIn(0, noiseCapacity)
        val drawCount = (1 + extra).coerceAtMost(location.itemDeck.size)
        val drawn = location.itemDeck.take(drawCount)
        val remaining = location.itemDeck.drop(drawCount)
        s = s.copy(
            locations = s.locations + (locationId to location.copy(itemDeck = remaining)),
            pendingSearch = DowPendingSearch(
                playerId = player.id,
                survivorId = survivor.instanceId,
                locationId = locationId,
                drawnItemIds = drawn,
                noiseAdded = extra,
            ),
        )
        s = log(s, "${player.name} searches ${DowBoard.nameFor(locationId, false)} and draws $drawCount card(s).", "SEARCH")
        return DowActionOutcome(
            state = s,
            searchCards = drawn,
            newLogEntries = s.log.takeLast(2),
        )
    }

    private fun handleResolveSearch(state: DowGameState, pending: DowPendingSearch, keepIndex: Int, random: Random): DowActionOutcome {
        if (pending.drawnItemIds.isEmpty()) {
            return DowActionOutcome(state.copy(pendingSearch = null), accepted = false, errorMessage = "The search revealed nothing.")
        }
        val index = keepIndex.coerceIn(0, pending.drawnItemIds.lastIndex)
        val kept = pending.drawnItemIds[index]
        val others = pending.drawnItemIds.filterIndexed { i, _ -> i != index }
        var s = state
        var player = s.playerById(pending.playerId) ?: return reject(state, "The searching player is gone.")
        player = player.copy(
            hand = player.hand + kept,
            stats = player.stats.copy(searches = player.stats.searches + 1, itemsFound = player.stats.itemsFound + 1),
        )
        s = replacePlayer(s, player)
        val location = s.locations[pending.locationId]
        if (location != null) {
            s = s.copy(
                locations = s.locations + (pending.locationId to location.copy(
                    itemDeck = location.itemDeck + others,
                    noise = (location.noise + pending.noiseAdded).coerceAtMost(3),
                )),
            )
        }
        s = s.copy(pendingSearch = null)
        s = log(s, "${player.name} keeps ${DowContent.itemById(kept)?.name ?: "an item"} and returns the rest.", "SEARCH")

        if (pending.locationId == DowBoard.RAXXON) {
            val survivor = player.survivorById(pending.survivorId)
            if (survivor != null) {
                val rolls = mutableListOf<DowDiceRoll>()
                s = resolveExposure(s, player.id, survivor.instanceId, random, rolls)
                return DowActionOutcome(
                    state = s,
                    searchCards = listOf(kept),
                    rolls = rolls,
                    gameEnded = s.isOver(),
                    newLogEntries = s.log.takeLast(3),
                )
            }
        }
        s = triggerCrossroads(s, DowTriggerType.SEARCH, "SEARCH")
        return DowActionOutcome(
            state = s,
            searchCards = listOf(kept),
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun handleBarricade(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val spent = takeDie(state, active.id, action.dieIndex, 1)
            ?: return reject(state, "You need an action die.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        s = if (survivor.locationId == DowBoard.COLONY_ID) {
            placeColonyBarricade(s, action.entranceIndex)
        } else {
            val location = s.locations[survivor.locationId] ?: return reject(state, "Unknown location.")
            if (location.zombies + location.specialZombies + location.barricades >= 3) return reject(state, "This entrance is full.")
            s.copy(locations = s.locations + (location.id to location.copy(barricades = location.barricades + 1)))
        }
        player = s.playerById(player.id)!!
        player = player.copy(stats = player.stats.copy(barricadesBuilt = player.stats.barricadesBuilt + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} builds a barricade at ${DowBoard.nameFor(survivor.locationId, false)}.", "BARRICADE")
        s = triggerCrossroads(s, DowTriggerType.BARRICADE, "BARRICADE")
        return DowActionOutcome(
            state = s,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun handleCleanWaste(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        if (survivor.locationId != DowBoard.COLONY_ID) return reject(state, "The survivor must be at the colony.")
        val spent = takeDie(state, active.id, action.dieIndex, 1)
            ?: return reject(state, "You need an action die.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val count = if (player.survivors.any {
                !it.isDead && it.cardId == "brandon_kane"
            }) 5 else 3
        val removed = s.colony.waste.take(count)
        s = s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(removed.size)))
        player = player.copy(stats = player.stats.copy(wasteCleaned = player.stats.wasteCleaned + removed.size))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} hauls ${removed.size} card(s) out of the waste pile.", "WASTE")
        s = triggerCrossroads(s, DowTriggerType.CLEAN_WASTE, "CLEAN_WASTE")
        return DowActionOutcome(
            state = s,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun handleAttract(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val sourceId = action.locationId ?: return reject(state, "Choose a source location.")
        if (sourceId == survivor.locationId) return reject(state, "Choose a different source location.")
        val source = state.locations[sourceId] ?: return reject(state, "Unknown source location.")
        if (source.zombies <= 0) return reject(state, "There is no zombie to attract there.")
        val spent = takeDie(state, active.id, action.dieIndex, 1)
            ?: return reject(state, "You need an action die.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val moved = min(2, source.zombies)
        val sourceNow = s.locations.getValue(sourceId)
        s = s.copy(locations = s.locations + (sourceId to sourceNow.copy(zombies = sourceNow.zombies - moved)))
        repeat(moved) { s = addZombieToLocation(s, survivor.locationId) }
        player = player.copy(stats = player.stats.copy(abilitiesUsed = player.stats.abilitiesUsed + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} draws $moved zombie(s) toward ${DowBoard.nameFor(survivor.locationId, false)}.", "MOVE")
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3))
    }

    private fun handlePlayItem(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val itemId = action.itemId ?: return reject(state, "Choose an item.")
        if (itemId !in active.hand) return reject(state, "That card is not in your hand.")
        val item = DowContent.itemById(itemId) ?: return reject(state, "Unknown item.")
        var s = state
        var player = s.playerById(active.id)!!

        if (item.equippable && action.targetSurvivorId != null) {
            val target = player.survivorById(action.targetSurvivorId)?.takeIf { !it.isDead }
                ?: return reject(state, "Choose one of your survivors to equip.")
            player = player.copy(
                hand = player.hand - itemId,
                survivors = player.survivors.map {
                    if (it.instanceId == target.instanceId) it.copy(equippedItemIds = it.equippedItemIds + itemId) else it
                },
                stats = player.stats.copy(itemsPlayed = player.stats.itemsPlayed + 1),
            )
            s = replacePlayer(s, player)
            s = s.copy(itemsPlayedTotal = s.itemsPlayedTotal + 1)
            s = log(s, "${player.name} equips ${item.name} to ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "CARD")
            return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
        }

        player = player.copy(
            hand = player.hand - itemId,
            stats = player.stats.copy(itemsPlayed = player.stats.itemsPlayed + 1),
        )
        s = replacePlayer(s, player)
        s = s.copy(itemsPlayedTotal = s.itemsPlayedTotal + 1)
        s = applyItemEffect(s, player, item, action, random)
        s = addToWaste(s, itemId, player.isExiled)
        s = log(s, "${player.name} plays ${item.name}.", "CARD")
        s = triggerCrossroads(s, DowTriggerType.PLAY_ITEM, "PLAY_ITEM")
        return DowActionOutcome(
            state = s,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun applyItemEffect(
        state: DowGameState,
        player: DowPlayerState,
        item: DowItemDef,
        action: DowAction,
        random: Random,
    ): DowGameState {
        var s = state
        val locationId = player.survivors.firstOrNull { !it.isDead }?.locationId ?: DowBoard.COLONY_ID
        when (item.playEffect) {
            DowPlayEffect.ADD_FOOD -> s = s.copy(colony = s.colony.copy(food = s.colony.food + item.effectValue))
            DowPlayEffect.HEAL_WOUND -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?: player.survivors.firstOrNull { !it.isDead && (it.wounds > 0 || it.frostbite > 0) }
                if (target != null) {
                    s = updateSurvivor(s, player.id, target.instanceId) {
                        if (it.frostbite > 0) it.copy(frostbite = it.frostbite - 1) else it.copy(wounds = (it.wounds - 1).coerceAtLeast(0))
                    }
                    s = replacePlayer(
                        s,
                        s.playerById(player.id)!!.let { p -> p.copy(stats = p.stats.copy(woundsHealed = p.stats.woundsHealed + 1)) },
                    )
                }
            }
            DowPlayEffect.REMOVE_DESPAIR -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?: player.survivors.firstOrNull { !it.isDead && it.despair > 0 }
                if (target != null) {
                    s = updateSurvivor(s, player.id, target.instanceId) { it.copy(despair = (it.despair - 1).coerceAtLeast(0)) }
                }
            }
            DowPlayEffect.REMOVE_WASTE -> s = s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(item.effectValue)))
            DowPlayEffect.GAIN_MORALE -> s = changeMorale(s, item.effectValue, "A rare piece of good news")
            DowPlayEffect.ADD_BARRICADE -> {
                if (locationId == DowBoard.COLONY_ID) s = placeColonyBarricade(s, action.entranceIndex)
                else s.locations[locationId]?.let { l ->
                    if (l.zombies + l.specialZombies + l.barricades < 3) {
                        s = s.copy(locations = s.locations + (locationId to l.copy(barricades = l.barricades + 1)))
                    }
                }
            }
            DowPlayEffect.KILL_ZOMBIE -> s = killZombiesAt(s, locationId, item.effectValue)
            DowPlayEffect.ADD_SURVIVOR -> s = addSurvivorToPlayer(s, player.id, if (player.isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID, random)
            DowPlayEffect.ADD_HELPLESS -> s = s.copy(colony = s.colony.copy(helpless = s.colony.helpless + item.effectValue))
            DowPlayEffect.DRAW_ITEM -> {
                val drawLocation = action.locationId ?: locationId.takeIf { it != DowBoard.COLONY_ID }
                if (drawLocation != null) s = drawItemIntoHand(s, player.id, drawLocation)
            }
            DowPlayEffect.GAIN_ACTION_DIE -> s = addActionDie(s, player.id, random)
            DowPlayEffect.FUEL_MOVE -> s = replacePlayer(
                s,
                s.playerById(player.id)!!.let { p -> p.copy(freeMoves = p.freeMoves + 1) },
            )
            DowPlayEffect.ATTACK_BONUS, DowPlayEffect.NONE -> Unit
        }
        return s
    }

    private fun handleAddToCrisis(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        if (active.isExiled) return reject(state, "Exiled players cannot contribute to the crisis.")
        if (state.currentCrisisId == null) return reject(state, "No crisis is active.")
        val cards = action.cardIds.distinct()
        if (cards.isEmpty()) return reject(state, "Choose at least one card.")
        if (cards.any { it !in active.hand }) return reject(state, "You can only contribute cards from your hand.")
        var player = active.copy(hand = active.hand - cards.toSet())
        val crisis = state.currentCrisis()
        val symbols = crisis?.preventSymbols.orEmpty()
        var good = 0
        var bad = 0
        cards.forEach { id ->
            val item = DowContent.itemById(id)
            if (item != null && item.symbols.any { it in symbols }) good++ else bad++
        }
        player = player.copy(
            stats = player.stats.copy(
                crisisCardsAdded = player.stats.crisisCardsAdded + cards.size,
                crisisGoodCards = player.stats.crisisGoodCards + good,
                crisisBadCards = player.stats.crisisBadCards + bad,
            )
        )
        var s = replacePlayer(state, player)
        val existing = s.crisisContributions.firstOrNull { it.playerId == player.id }
        val contributions = if (existing == null) {
            s.crisisContributions + DowCrisisContribution(player.id, cards)
        } else {
            s.crisisContributions.map {
                if (it.playerId == player.id) it.copy(itemIds = it.itemIds + cards) else it
            }
        }
        s = s.copy(crisisContributions = contributions)
        s = log(s, "${player.name} adds ${cards.size} card(s) to the crisis.", "CRISIS")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleSpendFood(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val amount = action.amount.coerceAtLeast(1)
        if (state.colony.food < amount) return reject(state, "The colony does not have that much food.")
        val dieIndex = action.dieIndex
        if (dieIndex !in active.unusedDice.indices) return reject(state, "Choose an unused action die.")
        val newValue = (active.unusedDice[dieIndex] + amount).coerceAtMost(6)
        var player = active.copy(
            unusedDice = active.unusedDice.toMutableList().also { it[dieIndex] = newValue },
        )
        var s = state.copy(colony = state.colony.copy(food = state.colony.food - amount))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} spends $amount food to raise a die to $newValue.", "FOOD")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleUseAbility(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val definition = DowContent.survivorById(survivor.cardId) ?: return reject(state, "Unknown survivor.")
        if (definition.passive) return reject(state, "That ability is passive.")
        if (definition.abilityKind == DowAbilityKind.NONE || definition.abilityKind == DowAbilityKind.FLAVOR) {
            return reject(state, "This survivor's story ability has no active effect in this edition.")
        }
        if (definition.abilityOncePerRound && survivor.abilityUsedThisRound) {
            return reject(state, "That ability has already been used this round.")
        }
        var s = state
        if (definition.abilityCost > 0) {
            val spent = takeDie(s, active.id, action.dieIndex, definition.abilityCost)
                ?: return reject(state, "You need an action die of ${definition.abilityCost} or higher.")
            s = spent.first
        }
        val player = s.playerById(active.id)!!
        val locationId = survivor.locationId
        s = when (definition.abilityKind) {
            DowAbilityKind.FREE_BARRICADE -> if (locationId == DowBoard.COLONY_ID) placeColonyBarricade(s, action.entranceIndex)
                else s.locations[locationId]?.let { l ->
                    if (l.zombies + l.specialZombies + l.barricades < 3) {
                        s.copy(locations = s.locations + (locationId to l.copy(barricades = l.barricades + 1)))
                    } else s
                } ?: s
            DowAbilityKind.KILL_ZOMBIES -> killZombiesAt(s, locationId, definition.abilityValue)
            DowAbilityKind.HEAL_WOUND -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?: player.survivors.firstOrNull { !it.isDead && it.locationId == locationId && (it.wounds > 0 || it.frostbite > 0) }
                if (target != null) updateSurvivor(s, player.id, target.instanceId) {
                    if (it.frostbite > 0) it.copy(frostbite = it.frostbite - 1) else it.copy(wounds = (it.wounds - 1).coerceAtLeast(0))
                } else s
            }
            DowAbilityKind.REMOVE_DESPAIR -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?: player.survivors.firstOrNull { !it.isDead && it.despair > 0 }
                if (target != null) updateSurvivor(s, player.id, target.instanceId) { it.copy(despair = (it.despair - 1).coerceAtLeast(0)) } else s
            }
            DowAbilityKind.GAIN_FOOD -> s.copy(colony = s.colony.copy(food = s.colony.food + definition.abilityValue))
            DowAbilityKind.GAIN_MORALE -> changeMorale(s, 1, "${definition.name}'s hope")
            DowAbilityKind.SACRIFICE_MORALE -> {
                val removed = s.playerById(player.id)!!.copy(survivors = s.playerById(player.id)!!.survivors.map {
                    if (it.instanceId == survivor.instanceId) it.copy(isDead = true) else it
                })
                replacePlayer(s, removed).let { changeMorale(it, 1, "A sacrifice") }
            }
            DowAbilityKind.EXTRA_MOVE -> updateSurvivor(s, player.id, survivor.instanceId) { it.copy(movedThisTurn = false) }
            DowAbilityKind.REROLL_DIE -> {
                val idx = action.dieIndex.takeIf { it in player.unusedDice.indices } ?: player.unusedDice.indices.firstOrNull()
                if (idx == null) s else replacePlayer(
                    s,
                    player.copy(unusedDice = player.unusedDice.toMutableList().also { it[idx] = random.nextInt(1, 7) }),
                )
            }
            DowAbilityKind.DRAW_ITEM -> if (locationId != DowBoard.COLONY_ID) drawItemIntoHand(s, player.id, locationId) else s
            DowAbilityKind.CRISIS_STUDY -> {
                val intel = s.crisisDeck.take(definition.abilityValue).mapNotNull { DowContent.crisisById(it)?.titleEn }
                if (intel.isEmpty()) s else replacePlayer(
                    s,
                    s.playerById(player.id)!!.copy(privateIntel = s.playerById(player.id)!!.privateIntel + intel),
                )
            }
            DowAbilityKind.REMOVE_NOISE -> if (locationId != DowBoard.COLONY_ID) {
                s.locations[locationId]?.let { l ->
                    s.copy(locations = s.locations + (locationId to l.copy(noise = (l.noise - definition.abilityValue).coerceAtLeast(0))))
                } ?: s
            } else s
            DowAbilityKind.CLEAN_WASTE_BONUS -> {
                val count = if (definition.abilityValue > 1) definition.abilityValue else 5
                s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(count)))
            }
            DowAbilityKind.IMPROVEMENT -> advanceFirstImprovement(s)
            DowAbilityKind.FLAVOR, DowAbilityKind.ATTACK_NO_EXPOSURE, DowAbilityKind.MOVE_NO_EXPOSURE,
            DowAbilityKind.BITE_TO_WOUND, DowAbilityKind.BITE_SPREAD_IMMUNE, DowAbilityKind.SEARCH_EXTRA,
            DowAbilityKind.INFLUENCE_BONUS, DowAbilityKind.FOOD_UPKEEP, DowAbilityKind.PROTECT_AT_LOCATION,
            DowAbilityKind.BANDIT_HUNTER, DowAbilityKind.RAXXON_SPECIALIST, DowAbilityKind.FROSTBITE_TO_WOUND,
            DowAbilityKind.NONE -> s
        }
        s = updateSurvivor(s, player.id, survivor.instanceId) { it.copy(abilityUsedThisRound = true) }
        s = replacePlayer(s, s.playerById(player.id)!!.let { it.copy(stats = it.stats.copy(abilitiesUsed = it.stats.abilitiesUsed + 1)) })
        s = log(s, "${player.name} uses ${definition.name}'s ability.", "ABILITY")
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3))
    }

    private fun handleHandOff(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val from = active.survivorById(action.survivorId) ?: return reject(state, "Choose the survivor handing off the item.")
        val to = active.survivorById(action.targetSurvivorId) ?: return reject(state, "Choose the survivor receiving the item.")
        val itemId = action.itemId ?: return reject(state, "Choose an equipped item.")
        if (from.locationId != to.locationId) return reject(state, "Both survivors must share a location.")
        if (itemId !in from.equippedItemIds) return reject(state, "That item is not equipped on the first survivor.")
        var player = active.copy(
            survivors = active.survivors.map {
                when (it.instanceId) {
                    from.instanceId -> it.copy(equippedItemIds = it.equippedItemIds - itemId)
                    to.instanceId -> it.copy(equippedItemIds = it.equippedItemIds + itemId)
                    else -> it
                }
            },
        )
        var s = replacePlayer(state, player)
        s = log(s, "${player.name} hands off ${DowContent.itemById(itemId)?.name ?: "an item"}.", "CARD")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleVoteToExile(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (state.isCoop()) return reject(state, "Co-op games do not use exile votes.")
        if (state.settings.isPrisonersDilemma()) return reject(state, "Prisoner's Dilemma does not allow exile votes.")
        if (active.votedThisTurn) return reject(state, "You have already called a vote this turn.")
        val target = state.playerById(action.targetPlayerId) ?: return reject(state, "Choose a player.")
        if (target.id == active.id) return reject(state, "You cannot exile yourself.")
        if (target.isExiled || target.isEliminated) return reject(state, "That player is already out of the colony.")
        var s = replacePlayer(state, active.copy(votedThisTurn = true))
        val waiting = s.players
            .filter { !it.isEliminated && !it.isExiled && it.id != active.id }
            .map { it.id }
        val votes = mutableMapOf(active.id to true)
        val stillWaiting = mutableListOf<String>()
        waiting.forEach { id ->
            val voter = s.playerById(id)!!
            if (voter.isBot) {
                votes[id] = botExileVote(s, voter, target)
            } else {
                stillWaiting += id
            }
        }
        s = s.copy(pendingExile = DowPendingExile(target.id, active.id, votes, stillWaiting))
        s = log(s, "${active.name} calls a vote to exile ${target.name}.", "VOTE")
        if (stillWaiting.isEmpty()) s = resolveExileVote(s, random)
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3))
    }

    private fun handleCastExileVote(state: DowGameState, voterId: String, voteYes: Boolean, random: Random): DowActionOutcome {
        val pending = state.pendingExile ?: return reject(state, "No exile vote is active.")
        val votes = pending.votes + (voterId to voteYes)
        val waiting = pending.waitingFor - voterId
        var s = state.copy(pendingExile = pending.copy(votes = votes, waitingFor = waiting))
        s = replacePlayer(s, s.playerById(voterId)!!.let { it.copy(stats = it.stats.copy(exileVotesCast = it.stats.exileVotesCast + 1)) })
        s = log(s, "${s.playerById(voterId)?.name ?: "A player"} votes ${if (voteYes) "yes" else "no"}.", "VOTE")
        if (waiting.isEmpty()) s = resolveExileVote(s, random)
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3))
    }

    private fun resolveExileVote(state: DowGameState, random: Random): DowGameState {
        val pending = state.pendingExile ?: return state
        val target = state.playerById(pending.targetPlayerId) ?: return state.copy(pendingExile = null)
        val yes = pending.votes.filterValues { it }.size
        var no = pending.votes.filterValues { !it }.size
        val tieBreaker = state.firstPlayer()?.let { pending.votes[it.id] } ?: false
        val passed = if (yes == no) tieBreaker else yes > no
        var s = state.copy(pendingExile = null)
        if (!passed) {
            s = log(s, "The vote fails. ${target.name} remains in the colony.", "VOTE")
            return s
        }
        val objective = s.exiledObjectiveDeck.firstOrNull()
        val remainingExiles = s.exiledObjectiveDeck.drop(1)
        s = replacePlayer(
            s,
            target.copy(
                isExiled = true,
                exileObjectiveId = objective,
                survivors = target.survivors.map {
                    if (!it.isDead && it.locationId == DowBoard.COLONY_ID) it.copy(locationId = firstNonColonyWithSpace(s, it.instanceId)) else it
                },
            ),
        )
        s = s.copy(exiledObjectiveDeck = remainingExiles.toMutableList())
        s = log(s, "${target.name} is exiled into the snow. The colony has lost a pair of hands and gained a suspect.", "VOTE")
        val exiledNonBetrayers = s.players.count { it.isExiled && !it.isBetrayer }
        if (exiledNonBetrayers >= 2) {
            s = changeMorale(s, -s.colony.morale, "Two innocent players exiled")
        }
        return s
    }

    private fun handleBuildImprovement(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (!state.settings.hasModule(DowModule.IMPROVEMENTS)) return reject(state, "The Improvements module is disabled.")
        if (state.colony.improvements.none { !it.completed }) return reject(state, "There is no improvement left to build.")
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        if (survivor.locationId != DowBoard.COLONY_ID) return reject(state, "Improvements are built at the colony.")
        val spent = takeDie(state, active.id, action.dieIndex, 3)
            ?: return reject(state, "You need an action die of 3 or higher.")
        var s = spent.first
        s = advanceFirstImprovement(s)
        s = log(s, "${active.name} advances the colony's improvements.", "IMPROVEMENT")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleContainRaxxon(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val raxxon = state.raxxon ?: return reject(state, "The Raxxon module is disabled.")
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        if (survivor.locationId != DowBoard.RAXXON) return reject(state, "The survivor must be at Raxxon.")
        val spent = takeDie(state, active.id, action.dieIndex, 1)
            ?: return reject(state, "You need an action die.")
        val value = spent.second
        if (value !in raxxon.containmentCode) {
            return reject(state, "Die $value does not match the containment code.")
        }
        var s = spent.first
        s = s.copy(raxxon = raxxon.copy(placedDice = raxxon.placedDice + value))
        s = log(s, "${active.name} places a $value on the Raxxon containment lock.", "RAXXON")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleAttackBandit(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val location = state.locations[survivor.locationId] ?: return reject(state, "There is no bandit here.")
        if (location.bandits <= 0) return reject(state, "There is no bandit here.")
        val spent = takeDie(state, active.id, action.dieIndex, 4)
            ?: return reject(state, "Bandits require an action die of 4 or higher.")
        var s = spent.first
        val roll = random.nextInt(1, 7)
        if (roll <= 4) {
            s = s.copy(locations = s.locations + (location.id to location.copy(bandits = location.bandits - 1)))
            s = log(s, "${active.name} kills a bandit at ${DowBoard.nameFor(location.id, false)}.", "ATTACK")
        } else {
            s = addWoundToSurvivor(s, active.id, survivor.instanceId, 1, random)
            s = log(s, "The bandit gets the better of ${active.name}.", "ATTACK")
        }
        return DowActionOutcome(state = s, rolls = listOf(DowDiceRoll("Bandit", listOf(roll))), gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3))
    }

    private fun handleEndTurn(state: DowGameState, active: DowPlayerState, random: Random): DowActionOutcome {
        if (state.pendingSearch != null) return reject(state, "Resolve the search first.")
        if (state.pendingExile != null) return reject(state, "Resolve the exile vote first.")
        if (state.activeCrossroads != null) return reject(state, "Resolve the crossroads first.")
        var s = replacePlayer(state, active.copy(unusedDice = emptyList(), usedDice = active.usedDice + active.unusedDice))
        s = s.copy(drawnCrossroadsId = null)
        val turnsCompleted = s.turnsCompletedThisRound + 1
        s = s.copy(turnsCompletedThisRound = turnsCompleted)
        val livingCount = s.players.count { !it.isEliminated }
        return if (turnsCompleted >= livingCount) {
            s = s.copy(phase = DowPhase.COLONY_PHASE.name)
            s = log(s, "All survivors have acted. The colony phase begins.", "COLONY")
            DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
        } else {
            val next = nextLivingPlayerIndex(s, s.activePlayerIndex)
            if (next == null) {
                s = s.copy(phase = DowPhase.COLONY_PHASE.name)
                DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
            } else {
                s = s.copy(activePlayerIndex = next)
                s = beginPlayerTurn(s, random)
                DowActionOutcome(state = s, newLogEntries = s.log.takeLast(3))
            }
        }
    }

    // -----------------------------------------------------------------------
    // Round / colony phase
    // -----------------------------------------------------------------------

    private fun beginPlayerTurn(state: DowGameState, random: Random): DowGameState {
        var s = state
        val active = s.activePlayer() ?: return s
        if (active.isEliminated) {
            val next = nextLivingPlayerIndex(s, s.activePlayerIndex) ?: return s.copy(phase = DowPhase.COLONY_PHASE.name)
            return beginPlayerTurn(s.copy(activePlayerIndex = next), random)
        }
        // Frostbite damage at the beginning of the player's turn.
        active.livingSurvivors().filter { it.frostbite > 0 }.forEach { survivor ->
            repeat(survivor.frostbite) {
                s = addWoundToSurvivor(s, active.id, survivor.instanceId, 1, random, skipKill = true)
                s = s.playerById(active.id)?.survivorById(survivor.instanceId)?.takeIf { it.totalWounds() >= 3 }?.let {
                    killSurvivor(s, active.id, it.instanceId, random)
                } ?: s
            }
        }
        if (s.isOver()) return s
        if (s.settings.crossroadsEnabled && s.drawnCrossroadsId == null) {
            if (s.crossroadsDeck.isEmpty() && s.crossroadsDiscard.isNotEmpty()) {
                s = s.copy(crossroadsDeck = s.crossroadsDiscard.shuffled(random).toMutableList(), crossroadsDiscard = emptyList())
            }
            val drawn = s.crossroadsDeck.firstOrNull()
            if (drawn != null) {
                s = s.copy(crossroadsDeck = s.crossroadsDeck.drop(1), drawnCrossroadsId = drawn)
                val card = DowContent.crossroadsById(drawn)
                if (card != null && card.triggerType == DowTriggerType.START_TURN) {
                    s = s.copy(activeCrossroads = DowActiveCrossroads(card.id, active.id, "START_TURN"))
                    s = log(s, "Crossroads: ${card.titleEn}.", "CROSSROADS")
                }
            }
        }
        s = log(s, "${s.playerById(active.id)?.name ?: active.name}'s turn.", "TURN")
        return s
    }

    private fun revealCrisis(state: DowGameState, random: Random): DowGameState {
        if (state.currentCrisisId != null) return state
        var s = if (state.crisisDeck.isEmpty() && state.crisisDiscard.isNotEmpty()) {
            state.copy(crisisDeck = state.crisisDiscard.shuffled(random).toMutableList(), crisisDiscard = emptyList())
        } else state
        val next = s.crisisDeck.firstOrNull() ?: return s
        s = s.copy(crisisDeck = s.crisisDeck.drop(1), currentCrisisId = next, crisisContributions = emptyList())
        val crisis = DowContent.crisisById(next)
        if (crisis != null) {
            s = log(s, "Crisis: ${crisis.titleEn} — prevent ${crisis.preventSymbols.joinToString("/") { it.name }}.", "CRISIS")
            if (crisis.failureBandits > 0) {
                repeat(crisis.failureBandits) {
                    val loc = s.locations.keys.randomOrNull(random)
                    if (loc != null) {
                        s = s.copy(locations = s.locations + (loc to s.locations.getValue(loc).copy(bandits = s.locations.getValue(loc).bandits + 1)))
                    }
                }
            }
        }
        return s
    }

    private fun rollActionDice(state: DowGameState, random: Random): DowGameState {
        return state.copy(players = state.players.map { player ->
            if (player.isEliminated) player else {
                val count = 1 + player.livingSurvivors().size
                player.copy(
                    unusedDice = List(count) { random.nextInt(1, 7) },
                    usedDice = emptyList(),
                    survivors = player.survivors.map { it.copy(movedThisTurn = false, abilityUsedThisRound = false) },
                )
            }
        })
    }

    private fun resolveColonyPhase(state: DowGameState, random: Random): DowActionOutcome {
        var s = state
        val report = mutableListOf<String>()
        var foodPaid = 0
        var starved = false
        var wasteLoss = 0
        var crisisPoints = 0
        var crisisPrevented = false
        var crisisMoraleDelta = 0
        var zombiesAdded = 0
        var survivorsLostBefore = s.totalSurvivorsLost

        s = log(s, "Colony phase — round ${s.round}.", "COLONY")

        // Improvement start-of-phase effects.
        s.colony.improvements.filter { it.completed }.forEach { improvement ->
            val def = DowModules.improvementById(improvement.improvementId) ?: return@forEach
            when (def.effect) {
                "FOOD_INCOME" -> s = s.copy(colony = s.colony.copy(food = s.colony.food + def.value))
                "FOOD_ROUND" -> s = s.copy(colony = s.colony.copy(food = s.colony.food + def.value))
                "WASTE_REDUCTION" -> s = s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(def.value)))
                "HEAL" -> {
                    val target = s.survivorsAt(DowBoard.COLONY_ID).firstOrNull { it.second.wounds > 0 || it.second.frostbite > 0 }
                    if (target != null) s = updateSurvivor(s, target.first.id, target.second.instanceId) {
                        if (it.frostbite > 0) it.copy(frostbite = it.frostbite - 1) else it.copy(wounds = (it.wounds - 1).coerceAtLeast(0))
                    }
                }
                "MORALE" -> if (s.colony.morale < 4) s = changeMorale(s, def.value, "The radio tower finds a voice")
            }
        }
        if (s.isOver()) return DowActionOutcome(state = s, gameEnded = true)

        // 1. Pay food.
        val colonySurvivors = s.survivorsAt(DowBoard.COLONY_ID).size + s.colony.helpless
        var requiredFood = ceil(colonySurvivors / 2.0).toInt()
        s.colony.improvements.filter { it.completed }.forEach { improvement ->
            val def = DowModules.improvementById(improvement.improvementId)
            if (def?.effect == "FOOD_DISCOUNT") requiredFood = max(1, requiredFood - def.value)
        }
        if (s.colony.food >= requiredFood) {
            s = s.copy(colony = s.colony.copy(food = s.colony.food - requiredFood))
            foodPaid = requiredFood
            report += "Paid $requiredFood food."
        } else {
            starved = true
            s = s.copy(colony = s.colony.copy(starvation = s.colony.starvation + 1))
            val loss = s.colony.starvation
            s = changeMorale(s, -loss, "Starvation")
            report += "Not enough food — starvation ($loss morale)."
            if (s.isOver()) return DowActionOutcome(state = s, gameEnded = true, colonyReport = buildReport(report, foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s))
        }
        // Lone wolf food.
        if (s.loneWolf != null) {
            val loneWolf = s.players.firstOrNull { it.isLoneWolf && !it.isEliminated }
            if (loneWolf != null) {
                val need = ceil(loneWolf.livingSurvivors().size / 2.0).toInt()
                s = if (s.loneWolf!!.food >= need) {
                    s.copy(loneWolf = s.loneWolf!!.copy(food = s.loneWolf!!.food - need))
                } else {
                    val lost = s.loneWolf!!.morale - 1
                    val copy = s.copy(loneWolf = s.loneWolf!!.copy(morale = (lost).coerceAtLeast(0)))
                    if (lost <= 0) eliminateLoneWolf(copy, loneWolf.id) else copy
                }
            }
        }

        // 2. Check waste.
        wasteLoss = s.colony.waste.size / 10
        if (wasteLoss > 0) {
            s = changeMorale(s, -wasteLoss, "Waste pile")
            report += "Waste: -$wasteLoss morale."
            if (s.isOver()) return DowActionOutcome(state = s, gameEnded = true, colonyReport = buildReport(report, foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s))
        }

        // 3. Resolve crisis.
        val crisis = s.currentCrisis()
        if (crisis != null) {
            val eligible = s.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1)
            var score = 0
            s.crisisContributions.forEach { contribution ->
                var good = 0
                var bad = 0
                contribution.itemIds.forEach { id ->
                    val item = DowContent.itemById(id)
                    if (item != null && item.symbols.any { it in crisis.preventSymbols }) {
                        score++; good++
                    } else {
                        score--; bad++
                    }
                }
                s = adjustCrisisSuspicion(s, contribution.playerId, good, bad)
            }
            crisisPoints = score
            crisisPrevented = score >= eligible
            if (!crisisPrevented) {
                s = s.copy(crisisFailures = s.crisisFailures + 1)
                s = changeMorale(s, -crisis.failureMorale, "Crisis: ${crisis.titleEn}")
                crisisMoraleDelta = -crisis.failureMorale
                repeat(crisis.failureZombiesColony) { s = addZombieToColony(s) }
                repeat(crisis.failureZombiesLocations) {
                    val loc = s.locations.keys.randomOrNull(random)
                    if (loc != null) s = addZombieToLocation(s, loc)
                }
                repeat(crisis.failureDespair) { s = addDespairToRandomSurvivor(s, random) }
                repeat(crisis.failureBandits) {
                    val loc = s.locations.keys.randomOrNull(random)
                    if (loc != null) s = s.copy(locations = s.locations + (loc to s.locations.getValue(loc).copy(bandits = s.locations.getValue(loc).bandits + 1)))
                }
                repeat(crisis.failureWaste) {
                    val junk = DowContent.items.firstOrNull { it.kind == DowItemKind.JUNK }?.id
                    if (junk != null) s = s.copy(colony = s.colony.copy(waste = s.colony.waste + junk))
                }
                report += "Crisis failed ($score/$eligible)."
            } else if (score >= eligible + 2) {
                s = changeMorale(s, crisis.bonusMorale, "Crisis prevented with resolve")
                crisisMoraleDelta = crisis.bonusMorale
                report += "Crisis prevented with room to spare (+${crisis.bonusMorale} morale)."
            } else {
                report += "Crisis prevented ($score/$eligible)."
            }
            s = s.copy(crisisContributions = emptyList(), currentCrisisId = null, crisisDiscard = (s.crisisDiscard + crisis.id).takeLast(30))
            if (s.isOver()) return DowActionOutcome(state = s, gameEnded = true, colonyReport = buildReport(report, foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s))
        }

        // 4. Add zombies.
        var colonyZombies = ceil(colonySurvivors / 2.0).toInt()
        s.colony.improvements.filter { it.completed }.forEach { improvement ->
            val def = DowModules.improvementById(improvement.improvementId)
            if (def?.effect == "ZOMBIE_REDUCTION") colonyZombies = max(0, colonyZombies - def.value)
        }
        val beforeZombies = s.colony.entranceZombies.sum() + s.locations.values.sumOf { it.zombies + it.specialZombies }
        repeat(colonyZombies) { s = addZombieToColony(s) }
        s.locations.keys.toList().forEach { locId ->
            val location = s.locations.getValue(locId)
            val living = s.survivorsAt(locId).size + location.bandits
            repeat(living) { s = addZombieToLocation(s, locId) }
            repeat(location.noise) {
                val roll = random.nextInt(1, 7)
                if (roll <= 3) s = addZombieToLocation(s, locId)
            }
            if (location.noise > 0) s = s.copy(locations = s.locations + (locId to s.locations.getValue(locId).copy(noise = 0)))
        }
        // Raxxon containment.
        if (s.raxxon != null) {
            val raxxon = s.raxxon!!
            if (raxxon.placedDice.size >= 2) {
                s = log(s, "Raxxon containment holds. The experiment is discarded.", "RAXXON")
            } else {
                val experiment = DowModules.experimentById(raxxon.currentExperimentId)
                if (experiment != null) {
                    val target = DowBoard.RAXXON
                    repeat(experiment.zombies) {
                        s = s.copy(locations = s.locations + (target to s.locations.getValue(target).copy(specialZombies = s.locations.getValue(target).specialZombies + 1)))
                    }
                    s = log(s, "Raxxon containment fails: ${experiment.nameEn}.", "RAXXON")
                }
            }
            val next = s.raxxon!!.experimentDeck.firstOrNull()
            s = s.copy(
                raxxon = s.raxxon!!.copy(
                    currentExperimentId = next ?: s.raxxon!!.currentExperimentId,
                    experimentDeck = s.raxxon!!.experimentDeck.drop(if (next != null) 1 else 0),
                    placedDice = emptyList(),
                    containmentCode = List(2) { random.nextInt(1, 7) },
                ),
            )
        }
        // Bandits scavenge.
        if (s.settings.hasModule(DowModule.BANDITS)) {
            s.locations.keys.toList().forEach { locId ->
                val bandits = s.locations.getValue(locId).bandits
                if (bandits > 0) {
                    val top = s.locations.getValue(locId).itemDeck.firstOrNull()
                    if (top != null) {
                        s = s.copy(
                            locations = s.locations +
                                (locId to s.locations.getValue(locId).copy(itemDeck = s.locations.getValue(locId).itemDeck.drop(1))) +
                                (DowBoard.BANDIT_HIDEOUT to s.locations.getValue(DowBoard.BANDIT_HIDEOUT).copy(
                                    itemDeck = s.locations.getValue(DowBoard.BANDIT_HIDEOUT).itemDeck + top,
                                )),
                        )
                    }
                }
            }
            s = log(s, "The bandits pick through the town's supplies.", "BANDIT")
        }
        zombiesAdded = (s.colony.entranceZombies.sum() + s.locations.values.sumOf { it.zombies + it.specialZombies }) - beforeZombies
        report += "Added $zombiesAdded zombies."
        if (s.isOver()) return DowActionOutcome(state = s, gameEnded = true, colonyReport = buildReport(report, foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s))

        // 5. Check main objective.
        val main = evaluateMainObjective(s)
        if (main.complete) {
            s = finishGame(s, DowVictoryType.MAIN_OBJECTIVE)
            return DowActionOutcome(
                state = s,
                gameEnded = true,
                colonyReport = buildReport(report + "Main objective complete.", foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s, main.complete),
            )
        }

        // 6. Move the round tracker.
        val nextRound = s.round + 1
        if (nextRound > s.maxRounds) {
            s = finishGame(s, DowVictoryType.ROUNDS_EXHAUSTED)
            return DowActionOutcome(
                state = s,
                gameEnded = true,
                colonyReport = buildReport(report + "The round tracker reaches zero.", foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s, main.complete),
            )
        }
        val firstPlayerVoteKeepsToken = s.settings.hasVariant(DowVariant.FIRST_PLAYER_VOTE) && s.colony.morale <= 3
        val nextFirst = if (firstPlayerVoteKeepsToken) {
            s.firstPlayerIndex
        } else {
            nextLivingPlayerIndex(s, s.firstPlayerIndex) ?: s.firstPlayerIndex
        }
        if (firstPlayerVoteKeepsToken) {
            s = log(s, "The colony votes to keep the first-player token for one more round.", "VOTE")
        }
        s = s.copy(
            round = nextRound,
            phase = DowPhase.PLAYER_TURNS.name,
            turnsCompletedThisRound = 0,
            currentCrisisId = null,
            crisisContributions = emptyList(),
            firstPlayerIndex = nextFirst,
            activePlayerIndex = nextFirst,
        )
        s = rollActionDice(s, random)
        s = revealCrisis(s, random)
        s = log(s, "Round $nextRound begins.", "ROUND")
        s = beginPlayerTurn(s, random)
        return DowActionOutcome(
            state = s,
            newLogEntries = s.log.takeLast(4),
            colonyReport = buildReport(report, foodPaid, starved, wasteLoss, crisisPoints, crisisPrevented, crisisMoraleDelta, zombiesAdded, s.totalSurvivorsLost - survivorsLostBefore, s, false),
        )
    }

    private fun buildReport(
        report: List<String>,
        foodPaid: Int,
        starved: Boolean,
        wasteLoss: Int,
        crisisPoints: Int,
        crisisPrevented: Boolean,
        crisisMoraleDelta: Int,
        zombiesAdded: Int,
        survivorsLost: Int,
        state: DowGameState,
        objectiveCompleted: Boolean = false,
    ) = DowColonyReport(
        foodPaid = foodPaid,
        starved = starved,
        wasteMoraleLost = wasteLoss,
        crisisPoints = crisisPoints,
        crisisPrevented = crisisPrevented,
        crisisMoraleDelta = crisisMoraleDelta,
        zombiesAdded = zombiesAdded,
        survivorsLost = survivorsLost,
        objectiveCompleted = objectiveCompleted,
        roundAdvanced = state.phaseEnum() == DowPhase.PLAYER_TURNS,
        summary = report.joinToString(" "),
    )

    // -----------------------------------------------------------------------
    // Exposure, wounds, zombies, deaths
    // -----------------------------------------------------------------------

    private fun resolveExposure(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        random: Random,
        rolls: MutableList<DowDiceRoll>,
    ): DowGameState {
        var s = state
        val player = s.playerById(playerId) ?: return s
        val survivor = player.survivorById(survivorId) ?: return s
        if (survivor.isDead) return s
        repeat(1) {
            val roll = random.nextInt(1, 13)
            val face = when {
                roll <= 6 -> DowExposureFace.BLANK
                roll <= 9 -> DowExposureFace.WOUND
                roll <= 11 -> DowExposureFace.FROSTBITE
                else -> DowExposureFace.BITTEN
            }
            rolls += DowDiceRoll("Exposure", listOf(roll), face.name, survivorId, playerId)
            s = when (face) {
                DowExposureFace.BLANK -> s
                DowExposureFace.WOUND -> addWoundToSurvivor(s, playerId, survivorId, 1, random)
                DowExposureFace.FROSTBITE -> {
                    val def = DowContent.survivorById(s.playerById(playerId)?.survivorById(survivorId)?.cardId)
                    if (def?.abilityKind == DowAbilityKind.FROSTBITE_TO_WOUND) {
                        addWoundToSurvivor(s, playerId, survivorId, 1, random)
                    } else {
                        updateSurvivor(s, playerId, survivorId) { it.copy(frostbite = it.frostbite + 1) }
                            .let { st -> st.playerById(playerId)?.survivorById(survivorId)?.let { sv ->
                                if (sv.totalWounds() >= 3) killSurvivor(st, playerId, survivorId, random) else st
                            } ?: st }
                    }
                }
                DowExposureFace.BITTEN -> {
                    val def = DowContent.survivorById(s.playerById(playerId)?.survivorById(survivorId)?.cardId)
                    if (def?.abilityKind == DowAbilityKind.BITE_TO_WOUND) {
                        addWoundToSurvivor(s, playerId, survivorId, 1, random)
                    } else {
                        s = killSurvivor(s, playerId, survivorId, random)
                        s = spreadBite(s, survivor.locationId, random, rolls)
                        s
                    }
                }
            }
        }
        return s
    }

    private fun spreadBite(
        state: DowGameState,
        locationId: String,
        random: Random,
        rolls: MutableList<DowDiceRoll>,
    ): DowGameState {
        var s = state
        var guard = 0
        while (!s.isOver() && guard++ < 12) {
            val candidates = s.survivorsAt(locationId)
                .filter { (_, survivor) -> DowContent.survivorById(survivor.cardId)?.abilityKind != DowAbilityKind.BITE_SPREAD_IMMUNE }
                .map { it.first to it.second }
                .sortedBy { (p, sv) -> survivorInfluence(s, p, sv) }
            val next = candidates.firstOrNull() ?: return s
            val roll = random.nextInt(1, 13)
            val face = when {
                roll <= 6 -> DowExposureFace.BLANK
                roll <= 9 -> DowExposureFace.WOUND
                roll <= 11 -> DowExposureFace.FROSTBITE
                else -> DowExposureFace.BITTEN
            }
            rolls += DowDiceRoll("Bite spread", listOf(roll), face.name, next.second.instanceId, next.first.id)
            if (face == DowExposureFace.BLANK) {
                s = log(s, "The bite does not spread.", "EXPOSURE")
                return s
            }
            s = killSurvivor(s, next.first.id, next.second.instanceId, random)
            s = log(s, "The bite spreads to another survivor.", "EXPOSURE")
        }
        return s
    }

    private fun addWoundToSurvivor(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        amount: Int,
        random: Random,
        skipKill: Boolean = false,
        attackerId: String? = null,
    ): DowGameState {
        var s = state
        val player = s.playerById(playerId) ?: return s
        val survivor = player.survivorById(survivorId) ?: return s
        if (survivor.isDead) return s
        s = updateSurvivor(s, playerId, survivorId) { it.copy(wounds = it.wounds + amount) }
        s = replacePlayer(s, s.playerById(playerId)!!.let { it.copy(stats = it.stats.copy(woundsTaken = it.stats.woundsTaken + amount)) })
        val updated = s.playerById(playerId)?.survivorById(survivorId)
        if (!skipKill && updated != null && updated.totalWounds() >= 3) {
            s = killSurvivor(s, playerId, survivorId, random)
            if (attackerId != null) s = adjustSuspicion(s, attackerId, 2)
        }
        return s
    }

    private fun killSurvivor(state: DowGameState, playerId: String, survivorId: String, random: Random): DowGameState {
        var s = state
        val player = s.playerById(playerId) ?: return s
        val survivor = player.survivorById(survivorId) ?: return s
        if (survivor.isDead) return s
        val locationId = survivor.locationId
        val equipped = survivor.equippedItemIds
        val wasLeader = survivor.isLeader
        var updatedPlayer = player.copy(
            survivors = player.survivors.map { if (it.instanceId == survivorId) it.copy(isDead = true, isLeader = false) else it },
            stats = player.stats.copy(survivorsLost = player.stats.survivorsLost + 1),
        )
        s = s.copy(totalSurvivorsLost = s.totalSurvivorsLost + 1)
        // Equipped cards return to hand at the colony, otherwise into the location deck.
        if (equipped.isNotEmpty()) {
            if (locationId == DowBoard.COLONY_ID) {
                updatedPlayer = updatedPlayer.copy(hand = updatedPlayer.hand + equipped)
            } else {
                val loc = s.locations[locationId]
                if (loc != null) s = s.copy(locations = s.locations + (locationId to loc.copy(itemDeck = loc.itemDeck + equipped)))
            }
        }
        if (wasLeader) {
            val nextLeader = updatedPlayer.livingSurvivors().firstOrNull()
            if (nextLeader != null) {
                updatedPlayer = updatedPlayer.copy(survivors = updatedPlayer.survivors.map {
                    if (it.instanceId == nextLeader.instanceId) it.copy(isLeader = true) else it
                })
            }
        }
        s = replacePlayer(s, updatedPlayer)
        s = log(s, "${DowContent.survivorById(survivor.cardId)?.name ?: "A survivor"} is killed at ${DowBoard.nameFor(locationId, false)}.", "DEATH")

        if (!player.isExiled && !player.isLoneWolf) {
            s = changeMorale(s, -1, "A survivor died")
        }
        if (s.isOver()) return s

        // Last survivor replacement / elimination.
        val live = s.playerById(playerId)!!.livingSurvivors()
        if (live.isEmpty()) {
            if (s.settings.hasVariant(DowVariant.PLAYER_ELIMINATION)) {
                s = replacePlayer(s, s.playerById(playerId)!!.copy(isEliminated = true, hand = emptyList()))
                s = log(s, "${player.name} has no survivors left and is out of the game.", "ELIMINATION")
                if (s.players.all { it.isEliminated }) {
                    s = finishGame(s, DowVictoryType.COLONY_COLLAPSED)
                }
            } else {
                val replacement = drawSurvivor(s, random)
                if (replacement != null) {
                    s = replacePlayer(
                        s,
                        s.playerById(playerId)!!.copy(
                            hand = emptyList(),
                            survivors = s.playerById(playerId)!!.survivors + replacement.second.copy(
                                locationId = if (player.isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID,
                                isLeader = true,
                            ),
                        ),
                    )
                    s = log(s, "${player.name} finds a new survivor: ${DowContent.survivorById(replacement.second.cardId)?.name}.", "SURVIVOR")
                } else {
                    s = replacePlayer(s, s.playerById(playerId)!!.copy(isEliminated = true))
                }
            }
        }
        return s
    }

    private fun addZombieToColony(state: DowGameState): DowGameState {
        var s = state
        val entrances = s.colony.entranceZombies
        val barricades = s.colony.entranceBarricades
        val cursor = s.colonyZombieEntranceCursor
        for (offset in 0 until 6) {
            val entrance = (cursor + offset) % 6
            if (entrances[entrance] + barricades[entrance] < 3) {
                return if (barricades[entrance] > 0) {
                    s.copy(
                        colony = s.colony.copy(entranceBarricades = barricades.toMutableList().also { it[entrance] = it[entrance] - 1 }),
                        colonyZombieEntranceCursor = (entrance + 1) % 6,
                    ).let { log(it, "A barricade at colony entrance ${entrance + 1} is destroyed.", "ZOMBIE") }
                } else {
                    s.copy(
                        colony = s.colony.copy(entranceZombies = entrances.toMutableList().also { it[entrance] = it[entrance] + 1 }),
                        colonyZombieEntranceCursor = (entrance + 1) % 6,
                    ).let { log(it, "A zombie reaches colony entrance ${entrance + 1}.", "ZOMBIE") }
                }
            }
        }
        s = killLowestInfluenceAt(s, DowBoard.COLONY_ID, null, kotlin.random.Random.Default)
        return log(s, "The colony is overrun!", "ZOMBIE")
    }

    private fun addZombieToLocation(state: DowGameState, locationId: String, random: Random = Random.Default): DowGameState {
        if (locationId == DowBoard.COLONY_ID) return addZombieToColony(state)
        val location = state.locations[locationId] ?: return state
        if (location.zombies + location.specialZombies + location.barricades < 3) {
            return state.copy(
                locations = state.locations + (locationId to if (location.barricades > 0) {
                    location.copy(barricades = location.barricades - 1)
                } else {
                    location.copy(zombies = location.zombies + 1)
                }),
            )
        }
        var s = killLowestInfluenceAt(state, locationId, null, random)
        if (s.survivorsAt(locationId).isEmpty() && (s.locations[locationId]?.bandits ?: 0) > 0) {
            s = s.copy(locations = s.locations + (locationId to s.locations.getValue(locationId).copy(bandits = s.locations.getValue(locationId).bandits - 1)))
        }
        return log(s, "${DowBoard.nameFor(locationId, false)} is overrun!", "ZOMBIE")
    }

    private fun killLowestInfluenceAt(
        state: DowGameState,
        locationId: String,
        excluding: String?,
        random: Random,
    ): DowGameState {
        var s = state
        val candidates = s.survivorsAt(locationId)
            .filter { (_, sv) -> sv.instanceId != excluding }
            .sortedBy { (p, sv) -> survivorInfluence(s, p, sv) }
        val victim = candidates.firstOrNull()
        if (victim != null) {
            return killSurvivor(s, victim.first.id, victim.second.instanceId, random)
        }
        if (locationId == DowBoard.COLONY_ID && s.colony.helpless > 0) {
            s = s.copy(colony = s.colony.copy(helpless = s.colony.helpless - 1), totalHelplessLost = s.totalHelplessLost + 1)
            s = changeMorale(s, -1, "A helpless survivor is lost")
            return log(s, "A helpless survivor is killed at the colony.", "DEATH")
        }
        return s
    }

    private fun killColonyZombie(state: DowGameState): DowGameState {
        val entrances = state.colony.entranceZombies.toMutableList()
        val index = entrances.indices.maxByOrNull { entrances[it] } ?: 0
        if (entrances[index] > 0) entrances[index] = entrances[index] - 1
        return state.copy(colony = state.colony.copy(entranceZombies = entrances))
    }

    private fun killZombiesAt(state: DowGameState, locationId: String, count: Int): DowGameState {
        var s = state
        repeat(count) {
            if (locationId == DowBoard.COLONY_ID) {
                if (s.colony.entranceZombies.sum() > 0) s = killColonyZombie(s) else return s
            } else {
                val location = s.locations[locationId] ?: return s
                if (location.specialZombies > 0) {
                    s = s.copy(locations = s.locations + (locationId to location.copy(specialZombies = location.specialZombies - 1)))
                } else if (location.zombies > 0) {
                    s = s.copy(locations = s.locations + (locationId to location.copy(zombies = location.zombies - 1)))
                } else return s
            }
        }
        return s
    }

    // -----------------------------------------------------------------------
    // Crossroads, suspicion, helpers
    // -----------------------------------------------------------------------

    private fun changeMorale(state: DowGameState, delta: Int, reason: String): DowGameState {
        if (delta == 0 || state.isOver()) return state
        val next = (state.colony.morale + delta).coerceIn(0, 10)
        if (next == state.colony.morale) return state
        var s = log(
            state.copy(colony = state.colony.copy(morale = next)),
            "$reason (${if (delta > 0) "+" else ""}$delta morale)",
            "MORALE",
        )
        if (next <= 0) s = finishGame(s, DowVictoryType.COLONY_COLLAPSED)
        return s
    }

    private fun triggerCrossroads(state: DowGameState, trigger: DowTriggerType, actionType: String): DowGameState {
        if (!state.settings.crossroadsEnabled) return state
        if (state.activeCrossroads != null) return state
        val cardId = state.drawnCrossroadsId ?: return state
        val card = DowContent.crossroadsById(cardId) ?: return state
        if (card.triggerType != trigger && card.triggerType != DowTriggerType.ANY) return state
        var s = state.copy(activeCrossroads = DowActiveCrossroads(card.id, state.activePlayer()?.id ?: "", actionType))
        s = log(s, "Crossroads: ${card.titleEn}. Choose your path.", "CROSSROADS")
        return s
    }

    private fun handleResolveCrossroads(
        state: DowGameState,
        optionIndex: Int,
        survivorId: String?,
        random: Random,
    ): DowActionOutcome {
        val active = state.activeCrossroads ?: return reject(state, "No crossroads is active.")
        val card = DowContent.crossroadsById(active.cardId) ?: return reject(state, "The crossroads card is missing.")
        val option = card.options.getOrNull(optionIndex) ?: return reject(state, "Choose one of the story options.")
        var s = state.copy(activeCrossroads = null, drawnCrossroadsId = null, crossroadsDiscard = (state.crossroadsDiscard + card.id).takeLast(40))
        val player = s.playerById(active.playerId) ?: return reject(state, "The active player is gone.")
        val survivor = player.survivorById(survivorId) ?: player.livingSurvivors().firstOrNull()
        s = log(s, "Crossroads resolved: ${option.labelEn}. ${option.resultEn}", "CROSSROADS")
        option.effects.forEach { effect ->
            s = applyCrossroadsEffect(s, player, survivor, effect, random)
        }
        val rolls = s.eventFeed
        s = s.copy(eventFeed = emptyList())
        return DowActionOutcome(
            state = s,
            rolls = rolls,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(5),
        )
    }

    private fun applyCrossroadsEffect(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState?,
        effect: DowEffectDef,
        random: Random,
    ): DowGameState {
        var s = state
        val locationId = survivor?.locationId ?: DowBoard.COLONY_ID
        when (effect.type) {
            DowEffectType.MORALE -> s = changeMorale(s, effect.value, "Crossroads")
            DowEffectType.RAISE_MORALE -> s = changeMorale(s, effect.value, "Crossroads")
            DowEffectType.FOOD -> s = s.copy(colony = s.colony.copy(food = (s.colony.food + effect.value).coerceAtLeast(0)))
            DowEffectType.ZOMBIES_LOCATION -> repeat(effect.value) { s = addZombieToLocation(s, locationId, random) }
            DowEffectType.ZOMBIES_COLONY -> repeat(effect.value) { s = addZombieToColony(s) }
            DowEffectType.HELPLESS -> s = s.copy(colony = s.colony.copy(helpless = s.colony.helpless + effect.value))
            DowEffectType.WOUND_RANDOM -> {
                val target = player.livingSurvivors().filter { it.locationId == locationId }.randomOrNull(random)
                    ?: player.livingSurvivors().randomOrNull(random)
                if (target != null) s = addWoundToSurvivor(s, player.id, target.instanceId, effect.value, random)
            }
            DowEffectType.WOUND_ALL -> s.survivorsAt(locationId).forEach { (p, sv) ->
                s = addWoundToSurvivor(s, p.id, sv.instanceId, effect.value, random)
            }
            DowEffectType.EXPOSURE -> repeat(effect.value) {
                if (survivor != null) {
                    val rolls = mutableListOf<DowDiceRoll>()
                    s = resolveExposure(s, player.id, survivor.instanceId, random, rolls)
                    s = s.copy(eventFeed = s.eventFeed + rolls)
                }
            }
            DowEffectType.EXPOSURE_ALL -> s.survivorsAt(locationId).forEach { (p, sv) ->
                repeat(effect.value) {
                    val rolls = mutableListOf<DowDiceRoll>()
                    s = resolveExposure(s, p.id, sv.instanceId, random, rolls)
                    s = s.copy(eventFeed = s.eventFeed + rolls)
                }
            }
            DowEffectType.ADD_ITEM -> repeat(effect.value) { s = drawItemIntoHand(s, player.id, locationId) }
            DowEffectType.ADD_SURVIVOR -> s = addSurvivorToPlayer(s, player.id, if (player.isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID, random)
            DowEffectType.REMOVE_ZOMBIES -> s = killZombiesAt(s, locationId, effect.value)
            DowEffectType.WASTE -> {
                val junk = DowContent.items.firstOrNull { it.kind == DowItemKind.JUNK }?.id
                if (junk != null) s = s.copy(colony = s.colony.copy(waste = s.colony.waste + junk))
            }
            DowEffectType.DESPAIR -> {
                val target = player.livingSurvivors().filter { it.locationId == locationId }.randomOrNull(random)
                    ?: player.livingSurvivors().randomOrNull(random)
                if (target != null) s = updateSurvivor(s, player.id, target.instanceId) { it.copy(despair = it.despair + effect.value) }
            }
            DowEffectType.NOISE -> if (locationId != DowBoard.COLONY_ID) {
                s.locations[locationId]?.let { l ->
                    s = s.copy(locations = s.locations + (locationId to l.copy(noise = (l.noise + effect.value).coerceAtMost(3))))
                }
            }
            DowEffectType.BARRICADE -> {
                if (locationId == DowBoard.COLONY_ID) s = placeColonyBarricade(s, -1)
                else s.locations[locationId]?.let { l ->
                    if (l.zombies + l.specialZombies + l.barricades < 3) {
                        s = s.copy(locations = s.locations + (locationId to l.copy(barricades = l.barricades + 1)))
                    }
                }
            }
            DowEffectType.ACTION_DICE -> {
                val p = s.playerById(player.id) ?: return s
                s = if (effect.value > 0) addActionDie(s, p.id, random) else {
                    val dice = p.unusedDice
                    if (dice.isNotEmpty()) replacePlayer(s, p.copy(unusedDice = dice.drop(1), usedDice = p.usedDice + dice.take(1))) else s
                }
            }
            DowEffectType.KILL_SURVIVOR -> {
                val target = player.livingSurvivors().randomOrNull(random)
                if (target != null) s = killSurvivor(s, player.id, target.instanceId, random)
            }
            DowEffectType.REMOVE_WASTE -> s = s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(effect.value)))
            DowEffectType.REMOVE_DESPAIR -> {
                val target = player.livingSurvivors().firstOrNull { it.despair > 0 }
                if (target != null) s = updateSurvivor(s, player.id, target.instanceId) { it.copy(despair = (it.despair - effect.value).coerceAtLeast(0)) }
            }
            DowEffectType.EXILE_TARGET, DowEffectType.NOTHING -> Unit
        }
        return s
    }

    private fun adjustSuspicion(state: DowGameState, targetId: String, delta: Int): DowGameState {
        if (state.players.none { it.isBot }) return state
        val minds = state.botMinds.mapValues { (botId, mind) ->
            if (botId == targetId) mind else {
                val current = mind.suspicions[targetId] ?: 0
                mind.copy(suspicions = mind.suspicions + (targetId to (current + delta).coerceIn(-5, 20)))
            }
        }
        return state.copy(botMinds = minds)
    }

    private fun adjustCrisisSuspicion(state: DowGameState, contributorId: String, good: Int, bad: Int): DowGameState {
        if (state.players.none { it.isBot }) return state
        val delta = (bad * 2 - good).coerceIn(-2, 4)
        if (delta == 0) return state
        return adjustSuspicion(state, contributorId, delta)
    }

    private fun botExileVote(state: DowGameState, voter: DowPlayerState, target: DowPlayerState): Boolean {
        val suspicion = state.botMinds[voter.id]?.suspicions?.get(target.id) ?: 0
        val targetIsBetrayer = target.isBetrayer
        return if (voter.isBetrayer) {
            // A betrayer prefers to exile an innocent, particularly one who suspects them.
            !targetIsBetrayer && (suspicion >= 0 || state.players.indexOf(target) < state.players.size / 2)
        } else {
            suspicion >= 3 || (targetIsBetrayer && suspicion >= 1)
        }
    }

    private fun firstNonColonyWithSpace(state: DowGameState, excludingSurvivorId: String?): String {
        val candidates = state.locations.keys.filter { it != DowBoard.LONE_WOLF_DEN }
        return candidates.firstOrNull { loc ->
            val cap = DowBoard.locationById(loc)?.survivorCapacity ?: 4
            state.survivorsAt(loc).count { it.second.instanceId != excludingSurvivorId } < cap
        } ?: DowBoard.GROCERY
    }

    // -----------------------------------------------------------------------
    // Public evaluation and helpers
    // -----------------------------------------------------------------------

    fun evaluateMainObjective(state: DowGameState): DowMainObjectiveEvaluation {
        val objective = state.mainObjective()
        val goal = if (state.settings.isHardcore() || state.settings.isCoop()) objective.hardcoreGoal else objective.goal
        val progress = goalProgress(state, null, goal, isMain = true)
        val complete = when {
            goal.type == DowGoalType.MORALE_AT_LEAST ->
                progress >= goal.target && state.round >= objective.rounds
            goal.atMost -> progress <= goal.target
            else -> progress >= goal.target
        }
        return DowMainObjectiveEvaluation(objective, progress, goal.target, complete)
    }

    fun evaluateSecretObjective(state: DowGameState, playerId: String): DowSecretObjectiveEvaluation? {
        val player = state.playerById(playerId) ?: return null
        val objectiveId = if (player.isExiled) player.exileObjectiveId else player.secretObjectiveId
        val objective = DowObjectives.secretObjectiveById(objectiveId) ?: return null
        val progress = goalProgress(state, player, objective.goal, isMain = false)
        val goalMet = if (objective.goal.atMost) progress <= objective.goal.target else progress >= objective.goal.target
        val mainComplete = evaluateMainObjective(state).complete
        val colonyFailed = state.colony.morale <= 0
        val complete = when {
            objective.isBetrayal -> colonyFailed && goalMet
            objective.goal.type == DowGoalType.COLONY_FAILED ||
                objective.goal.type == DowGoalType.ZOMBIES_LOCATION ||
                objective.goal.type == DowGoalType.WASTE_CARDS ||
                objective.goal.type == DowGoalType.SURVIVOR_DEATHS ||
                objective.goal.type == DowGoalType.CRISIS_FAILURES ||
                objective.goal.type == DowGoalType.FOOD_HELD -> goalMet
            objective.requiresMainObjective -> goalMet && mainComplete
            else -> goalMet
        }
        return DowSecretObjectiveEvaluation(objective, progress, objective.goal.target, mainComplete, complete)
    }

    fun goalProgress(
        state: DowGameState,
        player: DowPlayerState?,
        goal: DowGoalDef,
        isMain: Boolean,
    ): Int = when (goal.type) {
        DowGoalType.KILL_ZOMBIES -> if (isMain) state.players.sumOf { it.stats.zombiesKilled } else player?.stats?.zombiesKilled ?: 0
        DowGoalType.BUILD_BARRICADES -> if (isMain) state.players.sumOf { it.stats.barricadesBuilt } else player?.stats?.barricadesBuilt ?: 0
        DowGoalType.BANK_FOOD -> state.colony.food
        DowGoalType.COLLECT_SYMBOLS -> {
            val owners = if (isMain) state.players else listOfNotNull(player)
            owners.sumOf { p ->
                val ids = p.hand + p.survivors.flatMap { it.equippedItemIds }
                ids.sumOf { id ->
                    val item = DowContent.itemById(id) ?: return@sumOf 0
                    item.symbols.count { it in goal.symbols }
                }
            }
        }
        DowGoalType.SURVIVE_ROUNDS -> state.round
        DowGoalType.POPULATION -> if (isMain) {
            state.survivorsAt(DowBoard.COLONY_ID).size + state.colony.helpless
        } else {
            player?.livingSurvivors()?.size ?: 0
        }
        DowGoalType.SEARCHES -> if (isMain) state.players.sumOf { it.stats.searches } else player?.stats?.searches ?: 0
        DowGoalType.CLEAN_WASTE -> if (isMain) state.players.sumOf { it.stats.wasteCleaned } else player?.stats?.wasteCleaned ?: 0
        DowGoalType.MORALE_AT_LEAST -> state.colony.morale
        DowGoalType.EXILE_BETRAYER -> state.players.count { it.isExiled }
        DowGoalType.COLONY_FAILED -> if (state.colony.morale <= 0) 1 else 0
        DowGoalType.SURVIVOR_DEATHS -> state.totalSurvivorsLost + state.totalHelplessLost
        DowGoalType.CRISIS_FAILURES -> state.crisisFailures
        DowGoalType.WASTE_CARDS -> state.colony.waste.size
        DowGoalType.BETRAYAL_AND_SURVIVE -> if (state.colony.morale <= 0) player?.livingSurvivors()?.size ?: 0 else 0
        DowGoalType.RIVAL_MORALE -> 0
        DowGoalType.MAIN_OBJECTIVE -> if (evaluateMainObjective(state).complete) 1 else 0
        DowGoalType.FOOD_HELD -> state.colony.food
        DowGoalType.ZOMBIES_LOCATION -> state.colony.entranceZombies.sum()
    }

    fun effectiveAttack(state: DowGameState, player: DowPlayerState, survivor: DowSurvivorState): Int {
        val base = DowContent.survivorById(survivor.cardId)?.attack ?: 6
        val bonus = survivor.equippedItemIds.sumOf { DowContent.itemById(it)?.attackBonus ?: 0 }
        return (base - bonus).coerceIn(1, 6)
    }

    fun effectiveSearch(state: DowGameState, player: DowPlayerState, survivor: DowSurvivorState): Int {
        val base = DowContent.survivorById(survivor.cardId)?.search ?: 6
        val bonus = survivor.equippedItemIds.sumOf { DowContent.itemById(it)?.searchBonus ?: 0 }
        return (base - bonus).coerceIn(1, 6)
    }

    fun survivorInfluence(state: DowGameState, player: DowPlayerState, survivor: DowSurvivorState): Int {
        val base = DowContent.survivorById(survivor.cardId)?.influence ?: 0
        val equipped = survivor.equippedItemIds.sumOf { DowContent.itemById(it)?.influenceBonus ?: 0 }
        return base + equipped
    }

    private fun hasPassiveAbility(
        state: DowGameState,
        player: DowPlayerState,
        kind: DowAbilityKind,
        survivor: DowSurvivorState,
        requireLocation: Boolean = false,
    ): Boolean {
        val def = DowContent.survivorById(survivor.cardId) ?: return false
        if (def.abilityKind != kind) return false
        if (requireLocation && def.tags.isNotEmpty()) {
            val tag = def.tags.first()
            val expected = when (tag) {
                "LIBRARY" -> DowBoard.LIBRARY
                "SCHOOL" -> DowBoard.SCHOOL
                "GROCERY" -> DowBoard.GROCERY
                "GAS" -> DowBoard.GAS
                "POLICE" -> DowBoard.POLICE
                "HOSPITAL" -> DowBoard.HOSPITAL
                "RAXXON" -> DowBoard.RAXXON
                else -> survivor.locationId
            }
            return survivor.locationId == expected
        }
        return true
    }

    private fun placeColonyBarricade(state: DowGameState, entranceIndex: Int): DowGameState {
        val zombies = state.colony.entranceZombies
        val barricades = state.colony.entranceBarricades
        val preferred = entranceIndex.takeIf { it in 0..5 }
            ?: barricades.indices.maxByOrNull { zombies[it] * 2 - barricades[it] } ?: 0
        if (zombies[preferred] + barricades[preferred] >= 3) {
            val fallback = (0 until 6).firstOrNull { zombies[it] + barricades[it] < 3 } ?: return state
            return state.copy(colony = state.colony.copy(entranceBarricades = barricades.toMutableList().also { it[fallback] = it[fallback] + 1 }))
        }
        return state.copy(colony = state.colony.copy(entranceBarricades = barricades.toMutableList().also { it[preferred] = it[preferred] + 1 }))
    }

    private fun addActionDie(state: DowGameState, playerId: String, random: Random): DowGameState {
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(state, player.copy(unusedDice = player.unusedDice + random.nextInt(1, 7)))
    }

    private fun drawItemIntoHand(state: DowGameState, playerId: String, locationId: String): DowGameState {
        val location = state.locations[locationId] ?: return state
        val itemId = location.itemDeck.firstOrNull() ?: return state
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(
            state.copy(locations = state.locations + (locationId to location.copy(itemDeck = location.itemDeck.drop(1)))),
            player.copy(hand = player.hand + itemId, stats = player.stats.copy(itemsFound = player.stats.itemsFound + 1)),
        )
    }

    private fun addToWaste(state: DowGameState, itemId: String, removeFromGame: Boolean): DowGameState {
        if (removeFromGame) return state
        return state.copy(colony = state.colony.copy(waste = (state.colony.waste + itemId).takeLast(80)))
    }

    private fun drawSurvivor(state: DowGameState, random: Random): Pair<DowGameState, DowSurvivorState>? {
        var s = state
        if (s.survivorDeck.isEmpty()) {
            if (s.survivorDiscard.isEmpty()) return null
            s = s.copy(survivorDeck = s.survivorDiscard.shuffled(random).toMutableList(), survivorDiscard = emptyList())
        }
        val cardId = s.survivorDeck.firstOrNull() ?: return null
        val survivor = DowSurvivorState(
            instanceId = "sv_${s.nextSurvivorSeq}",
            cardId = cardId,
            locationId = DowBoard.COLONY_ID,
        )
        s = s.copy(survivorDeck = s.survivorDeck.drop(1), nextSurvivorSeq = s.nextSurvivorSeq + 1)
        return s to survivor
    }

    private fun addSurvivorToPlayer(state: DowGameState, playerId: String, locationId: String, random: Random): DowGameState {
        val draw = drawSurvivor(state, random) ?: return state
        val player = draw.first.playerById(playerId) ?: return state
        val survivor = draw.second.copy(
            locationId = locationId,
            isLeader = player.livingSurvivors().isEmpty(),
        )
        return replacePlayer(
            draw.first,
            player.copy(
                survivors = player.survivors + survivor,
                stats = player.stats.copy(survivorsRecruited = player.stats.survivorsRecruited + 1),
            ),
        )
    }

    private fun addDespairToRandomSurvivor(state: DowGameState, random: Random): DowGameState {
        val entry = state.allSurvivors().filter { !it.second.isDead }.randomOrNull(random) ?: return state
        return updateSurvivor(state, entry.first.id, entry.second.instanceId) { it.copy(despair = it.despair + 1) }
    }

    private fun advanceFirstImprovement(state: DowGameState): DowGameState {
        val improvements = state.colony.improvements
        val index = improvements.indexOfFirst { !it.completed }
        if (index < 0) return state
        val current = improvements[index]
        val def = DowModules.improvementById(current.improvementId) ?: return state
        val advancement = current.advancement + 1
        val completed = advancement >= def.requiredAdvancement
        var s = state.copy(
            colony = state.colony.copy(improvements = improvements.toMutableList().also {
                it[index] = current.copy(advancement = advancement, completed = completed)
            }),
        )
        if (completed) {
            s = when (def.effect) {
                "BARRICADE" -> {
                    var next = s
                    repeat(def.value) { next = placeColonyBarricade(next, -1) }
                    next
                }
                "MORALE" -> changeMorale(s, def.value, "Improvement completed")
                else -> s
            }
            s = log(s, "Improvement completed: ${def.nameEn}.", "IMPROVEMENT")
        }
        return s
    }

    private fun eliminateLoneWolf(state: DowGameState, playerId: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        var s = replacePlayer(state, player.copy(isEliminated = true))
        s = log(s, "The Lone Wolf's morale breaks. They vanish into the snow.", "LONE_WOLF")
        return s
    }

    // -----------------------------------------------------------------------
    // Win/loss
    // -----------------------------------------------------------------------

    private fun finishGame(state: DowGameState, type: DowVictoryType): DowGameState {
        if (state.isOver()) return state
        val mainComplete = evaluateMainObjective(state).complete
        val winners = mutableListOf<String>()
        if (state.isCoop()) {
            if (type == DowVictoryType.MAIN_OBJECTIVE && mainComplete) {
                winners += state.players.filter { !it.isEliminated }.map { it.id }
            }
        } else {
            state.players.filter { !it.isEliminated }.forEach { player ->
                when {
                    player.isLoneWolf -> {
                        val eval = evaluateSecretObjective(state, player.id)
                        if (eval?.complete == true) winners += player.id
                    }
                    player.isBetrayer -> {
                        val eval = evaluateSecretObjective(state, player.id)
                        if (eval?.complete == true) winners += player.id
                    }
                    else -> {
                        val eval = evaluateSecretObjective(state, player.id)
                        if (eval?.complete == true) winners += player.id
                    }
                }
            }
        }
        val distinctWinners = winners.distinct()
        val winnerNames = distinctWinners.mapNotNull { state.playerById(it)?.name }
        val betrayerWon = distinctWinners.any { state.playerById(it)?.isBetrayer == true }
        val titleEn = when (type) {
            DowVictoryType.MAIN_OBJECTIVE -> "The Colony Endures"
            DowVictoryType.COLONY_COLLAPSED -> "The Colony Falls"
            DowVictoryType.ROUNDS_EXHAUSTED -> "The Long Night Ends"
            DowVictoryType.RIVAL_COLONY -> "The Rival Colony Falls"
            DowVictoryType.ABANDONED -> "The Story Is Abandoned"
        }
        val titleFa = when (type) {
            DowVictoryType.MAIN_OBJECTIVE -> "کلنی دوام می‌آورد"
            DowVictoryType.COLONY_COLLAPSED -> "کلنی فرو می‌پاشد"
            DowVictoryType.ROUNDS_EXHAUSTED -> "شب طولانی پایان می‌یابد"
            DowVictoryType.RIVAL_COLONY -> "کلنی رقیب سقوط می‌کند"
            DowVictoryType.ABANDONED -> "داستان رها می‌شود"
        }
        val summaryEn = when {
            distinctWinners.isEmpty() -> "The colony survived or fell, but no one completed their secret objective. Everyone loses."
            betrayerWon -> "${winnerNames.joinToString(", ")} completed a betrayal objective and walks away from the ruin."
            type == DowVictoryType.MAIN_OBJECTIVE -> "The main objective is complete. ${winnerNames.joinToString(", ")} also fulfilled their secret objectives and win."
            else -> "The game ends. ${winnerNames.joinToString(", ")} fulfilled their secret objectives and win."
        }
        val summaryFa = when {
            distinctWinners.isEmpty() -> "کلنی زنده ماند یا فروپاشید، اما هیچ‌کس هدف پنهانش را کامل نکرد. همه بازنده‌اند."
            betrayerWon -> "${winnerNames.joinToString("، ")} هدف خیانت را کامل کرد و از ویرانه‌ها دور می‌شود."
            type == DowVictoryType.MAIN_OBJECTIVE -> "هدف اصلی کامل شد. ${winnerNames.joinToString("، ")} نیز اهداف پنهان خود را کامل کردند و برنده‌اند."
            else -> "بازی تمام شد. ${winnerNames.joinToString("، ")} اهداف پنهان خود را کامل کردند و برنده‌اند."
        }
        return log(
            state.copy(
                phase = DowPhase.GAME_OVER.name,
                victoryType = type.name,
                winnerIds = distinctWinners,
                victoryTitleEn = titleEn,
                victoryTitleFa = titleFa,
                victorySummaryEn = summaryEn,
                victorySummaryFa = summaryFa,
                activeCrossroads = null,
                pendingSearch = null,
                pendingExile = null,
            ),
            "Game over: $titleEn. $summaryEn",
            "VICTORY",
        )
    }

    // -----------------------------------------------------------------------
    // Turn utilities, seat maintenance, misc
    // -----------------------------------------------------------------------

    private fun nextLivingPlayerIndex(state: DowGameState, fromIndex: Int): Int? {
        if (state.players.isEmpty()) return null
        for (offset in 1..state.players.size) {
            val index = (fromIndex + offset) % state.players.size
            if (!state.players[index].isEliminated) return index
        }
        return null
    }

    private fun takeDie(state: DowGameState, playerId: String, requestedIndex: Int, minValue: Int): Pair<DowGameState, Int>? {
        val player = state.playerById(playerId) ?: return null
        val index = if (requestedIndex in player.unusedDice.indices && player.unusedDice[requestedIndex] >= minValue) {
            requestedIndex
        } else {
            player.unusedDice.indices.filter { player.unusedDice[it] >= minValue }.minByOrNull { player.unusedDice[it] }
        } ?: return null
        val value = player.unusedDice[index]
        val updated = player.copy(
            unusedDice = player.unusedDice.filterIndexed { i, _ -> i != index },
            usedDice = player.usedDice + value,
        )
        return replacePlayer(state, updated) to value
    }

    private fun replacePlayer(state: DowGameState, player: DowPlayerState): DowGameState =
        state.copy(players = state.players.map { if (it.id == player.id) player else it })

    private fun updateSurvivor(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        transform: (DowSurvivorState) -> DowSurvivorState,
    ): DowGameState {
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(
            state,
            player.copy(survivors = player.survivors.map { if (it.instanceId == survivorId) transform(it) else it }),
        )
    }

    private fun log(state: DowGameState, summary: String, category: String = "INFO", privateToPlayerId: String? = null): DowGameState {
        val entry = DowLogEntry(
            id = "dlog_${UUID.randomUUID().toString().take(8)}",
            round = state.round,
            summary = summary,
            category = category,
            privateToPlayerId = privateToPlayerId,
        )
        return state.copy(log = (state.log + entry).takeLast(MAX_LOG))
    }

    private fun reject(state: DowGameState, message: String): DowActionOutcome =
        DowActionOutcome(state, accepted = false, errorMessage = message)

    // -----------------------------------------------------------------------
    // Disconnect / bot takeover helpers (host-authoritative)
    // -----------------------------------------------------------------------

    fun markPlayerDisconnected(state: DowGameState, playerId: String, nowEpochMs: Long): DowGameState {
        val player = state.playerById(playerId) ?: return state
        if (player.isBot) return state
        return replacePlayer(
            state.copy(revision = state.revision + 1),
            player.copy(disconnectedAtEpochMs = nowEpochMs),
        )
    }

    fun markPlayerReconnected(state: DowGameState, playerId: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(
            state.copy(revision = state.revision + 1),
            player.copy(disconnectedAtEpochMs = null),
        )
    }

    fun replacePlayerWithBot(state: DowGameState, playerId: String, reason: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(
            state.copy(revision = state.revision + 1),
            player.copy(
                isBot = true,
                botDifficulty = state.settings.defaultBotDifficulty,
                originalHumanSeat = true,
                replacedByBotReason = reason,
                disconnectedAtEpochMs = null,
            ),
        )
    }

    fun reclaimSeatFromBot(state: DowGameState, playerId: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        return replacePlayer(
            state.copy(revision = state.revision + 1),
            player.copy(
                isBot = false,
                originalHumanSeat = false,
                replacedByBotReason = null,
                disconnectedAtEpochMs = null,
            ),
        )
    }

    fun processExpiredDisconnects(state: DowGameState, nowEpochMs: Long): DowGameState {
        var s = state
        state.players.forEach { player ->
            val disconnectedAt = player.disconnectedAtEpochMs ?: return@forEach
            if (!player.isBot && nowEpochMs - disconnectedAt >= RECONNECT_GRACE_MS) {
                s = replacePlayerWithBot(s, player.id, "DISCONNECT_TIMEOUT")
            }
        }
        return s
    }
}
