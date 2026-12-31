package com.example.games.deadofwinter.engine

import com.example.core.multiplayer.DisconnectGraceCore
import com.example.core.multiplayer.model.GameMode
import com.example.core.multiplayer.model.LobbySeat
import com.example.core.profile.PlayerNameUtils
import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.debug.DowDebug
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowCrises
import com.example.games.deadofwinter.data.DowCrossroads
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.data.DowModules
import com.example.games.deadofwinter.data.DowObjectives
import com.example.games.deadofwinter.data.DowPanicDeck
import com.example.games.deadofwinter.model.*
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Deterministic Dead of Winter rules engine.
 *
 * The engine is platform-free and testable with a seeded [Random]. Every action is validated and
 * returned as a [DowActionOutcome]; invalid actions never mutate the authoritative state.
 *
 * Dice are resolved from the single catalog in [DowDiceSystem]. Public entry points accept an
 * optional [Random]: when it is null the engine advances the saved [DowRngState] instead, so a
 * decoded match replays identically without an external seed.
 */
object DowEngine {

    const val RECONNECT_GRACE_MS: Long = DisconnectGraceCore.RECONNECT_GRACE_MS
    const val SCHEMA_VERSION = 2
    private const val MAX_LOG = 180
    private const val COLONY_SURVIVOR_CAPACITY = 8
    private const val COLONY_HELPLESS_CAPACITY = 8
    /** Location noise is capped at three tokens; each one lures a zombie during the colony phase. */
    private const val MAX_LOCATION_NOISE = 3
    /** Every draw after the first die-spending search adds one extra noise token. */
    private const val REPEAT_SEARCH_NOISE_TOKENS = 1

    // -----------------------------------------------------------------------
    // Setup
    // -----------------------------------------------------------------------

    fun createNewMatch(
        seats: List<LobbySeat>,
        mode: GameMode,
        settings: DowGameSettings = DowGameSettings(),
        defaultBotDifficulty: DowBotDifficulty = DowBotDifficulty.MEDIUM,
        sessionId: String = "",
        random: Random? = null,
    ): DowGameState {
        require(seats.size in 2..5) { "Dead of Winter supports 2 to 5 players." }

        val source = random ?: Random(
            if (settings.randomSeed != 0L) settings.randomSeed else sessionIdHash(settings, sessionId),
        )
        val sid = sessionId.ifBlank { "dow_" + java.lang.Long.toHexString(System.nanoTime()).takeLast(8) }

        val scenarios = DowObjectives.scenariosFor(settings)
        val scenario = settings.scenarioId?.let { id -> scenarios.firstOrNull { it.id == id } }
            ?: scenarios.randomOrNull(source)
            ?: DowObjectives.mainObjectives.first()
        val hardcore = settings.isHardcore() || settings.isCoop()
        val goal = if (hardcore) scenario.hardcoreGoal else scenario.goal
        val startingMorale = if (hardcore) scenario.hardcoreMorale else scenario.startingMorale

        val survivorPool = DowContent.survivorsFor(settings).map { it.id }.toMutableList()
        survivorPool.shuffle(source)
        val starterDeck = DowItems.starterDeck(settings, source)

        val dedupedSeats = PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Survivor",
        ) { seat, dedupedName ->
            seat.copy(name = dedupedName)
        }

        var seq = 0
        val players = dedupedSeats.mapIndexed { index, seat ->
            val isLoneWolf = settings.isLoneWolf() && index == dedupedSeats.lastIndex && dedupedSeats.size >= 3
            val survivorCount = when {
                isLoneWolf -> 3
                dedupedSeats.size == 2 && (settings.isCoop() || settings.isPrisonersDilemma() || settings.hasVariant(DowVariant.BETRAYAL)) -> 3
                else -> 2
            }
            val dealt = (0 until survivorCount)
                .mapNotNull { survivorPool.removeFirstOrNull() }
                .sortedByDescending { DowContent.survivorById(it)?.influence ?: 0 }
            val startLocation = if (isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID
            val survivors = dealt.mapIndexed { sIndex, cardId ->
                newSurvivorState(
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

        val withSecrets = assignSecretObjectives(players, settings, source)
        val crisisDeck = DowCrises.poolFor(settings).map { it.id }.shuffled(source).toMutableList()
        val crossroadsDeck = if (settings.crossroadsEnabled) {
            DowCrossroads.poolFor(settings).map { it.id }.shuffled(source).toMutableList()
        } else {
            mutableListOf()
        }
        val blocked = mutableSetOf<DowModule>()
        val locations = DowBoard.locationsFor(settings)
            .filter { it.id != DowBoard.COLONY_ID }
            .associate { location ->
                location.id to DowLocationState(
                    id = location.id,
                    itemDeck = DowItems.buildDeck(location.deck, settings, source),
                )
            }

        val firstIndex = withSecrets.indices.maxByOrNull { index ->
            (withSecrets[index].leader()?.cardId?.let { DowContent.survivorById(it)?.influence } ?: 0) +
                source.nextInt(0, 2)
        } ?: 0

        var state = DowGameState(
            sessionId = sid,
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
                    DowModules.improvements.shuffled(source).take(4).map { DowImprovementState(it.id) }
                } else emptyList(),
            ),
            locations = locations,
            survivorDeck = survivorPool,
            crisisDeck = crisisDeck,
            crossroadsDeck = crossroadsDeck,
            panicDeck = DowPanicDeck.allIds().shuffled(source),
            mainObjectiveId = scenario.id,
            exiledObjectiveDeck = DowObjectives.exiledObjectives.shuffled(source).map { it.id }.toMutableList(),
            raxxon = if (settings.hasModule(DowModule.RAXXON)) {
                val experiments = DowModules.experiments.shuffled(source).map { it.id }
                DowRaxxonState(
                    experimentDeck = experiments.drop(1),
                    currentExperimentId = experiments.firstOrNull(),
                    containmentCode = List(2) { source.nextInt(1, 7) },
                )
            } else null,
            loneWolf = if (settings.isLoneWolf()) DowLoneWolfState() else null,
            botMinds = withSecrets.filter { it.isBot }.associate { it.id to DowBotMindState() },
        )

        // Scenario setup: zombies, helpless survivors, module pressure.
        repeat(scenario.startZombiesColony) { state = addZombieToColony(state, source) }
        val external = state.locations.keys.toList()
        repeat(scenario.startZombiesLocations) {
            if (external.isNotEmpty()) state = addZombieToLocation(state, external.random(source), source)
        }
        if (scenario.id == "too_many_mouths" || scenario.id == "a_new_beginning") {
            state = addHelpless(state, 1, sourceCardId = null, random = source)
        }
        if (settings.hasModule(DowModule.BANDITS)) {
            repeat(2) {
                if (external.isNotEmpty()) {
                    val loc = external.random(source)
                    state = state.copy(
                        locations = state.locations + (loc to state.locations.getValue(loc).copy(bandits = state.locations.getValue(loc).bandits + 1))
                    )
                }
            }
        }
        if (settings.hasVariant(DowVariant.DESPAIR)) {
            state = addDespairToRandomSurvivor(state, source)
        }
        if (state.allSurvivors().any { it.second.cardId == "atticus_sanders" }) {
            state = state.copy(colony = state.colony.copy(bullets = state.colony.bullets + 3))
        }

        state = log(state, "The colony gathers. Story: ${scenario.titleEn}.", "SETUP")
        state = log(
            state,
            "Morale $startingMorale, ${scenario.rounds} rounds, ${state.players.size} players. The first player is ${state.players[firstIndex].name}.",
            "SETUP",
        )
        state = rollActionDiceInternal(state, source)
        state = revealCrisis(state, source)
        state = beginPlayerTurn(state, source)

        val rngSeed = if (settings.randomSeed != 0L) settings.randomSeed else source.nextLong()
        val created = state.copy(
            schemaVersion = SCHEMA_VERSION,
            rng = DowRngState(seed = rngSeed, draws = 0L),
            diceProfile = state.diceProfile.ifBlank { DowDiceSystem.PROFILE_STANDARD },
            scavengerDeck = DowItems.scavengerDeck(Random(rngSeed xor 0x5CA7E6E2L)),
        )
        DowDebug.log(
            com.example.games.deadofwinter.debug.DowDebugCategory.ENGINE,
            "Match created: ${created.sessionId}",
            "mode=${created.mode} scenario=${created.mainObjectiveId} players=${created.players.joinToString { "${it.name}${if (it.isBot) "(bot)" else ""}" }} " +
                "rounds=${created.maxRounds} morale=${created.colony.morale} locations=${created.locations.keys}",
        )
        return created
    }

    /** Deterministic setup seed when neither an RNG nor a setting seed was supplied. */
    private fun sessionIdHash(settings: DowGameSettings, sessionId: String): Long =
        (sessionId.hashCode().toLong() * 1_000_003L) + settings.includedSets.hashCode().toLong()
    private fun newSurvivorState(
        instanceId: String,
        cardId: String,
        locationId: String,
        isLeader: Boolean = false,
    ): DowSurvivorState {
        val def = DowContent.survivorById(cardId)
        return DowSurvivorState(
            instanceId = instanceId,
            cardId = cardId,
            locationId = locationId,
            isLeader = isLeader,
            influence = def?.influence ?: 0,
            woundLimit = def?.woundLimit ?: 3,
        )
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
        random: Random? = null,
    ): DowActionOutcome {
        val startedNs = System.nanoTime()
        val outcome = if (random != null) {
            applyActionInternal(state, action, random)
        } else {
            val rng = DowRng(state.rng.seed, state.rng.draws)
            val result = applyActionInternal(state, action, rng)
            if (result.accepted) result.copy(state = result.state.copy(rng = rng.snapshot())) else result
        }
        DowDebug.logAction(state, action, outcome, (System.nanoTime() - startedNs) / 1_000_000L)
        return outcome
    }

    private fun applyActionInternal(
        state: DowGameState,
        action: DowAction,
        random: Random,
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
            if (action.senderId != pending.playerId) {
                return reject(state, "The searching player must finish this search.")
            }
            return when (action.actionType) {
                DowActionTypes.RESOLVE_SEARCH -> handleResolveSearch(state, pending, action.keepIndex, random)
                DowActionTypes.REPEAT_SEARCH -> handleSearchMakeNoise(state, pending)
                else -> reject(state, "Resolve the search before doing anything else.")
            }
        }
        state.pendingScavenge?.let { pending ->
            if (action.actionType != DowActionTypes.RESOLVE_SCAVENGER_GEAR || action.senderId != pending.playerId) {
                return reject(state, "Choose a specialized gear card from the Scavenger Deck first.")
            }
            return handleResolveScavengerGear(state, pending, action.keepIndex, action.equipImmediately)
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
            val card = DowContent.crossroadsById(active.cardId)
                ?: return reject(state, "The crossroads card is missing.")
            if (card.vote) {
                return handleCastCrossroadsVote(state, active, card, action, random)
            }
            if (action.senderId != active.playerId) {
                return reject(state, "Only the active player can resolve this crossroads.")
            }
            return handleResolveCrossroads(state, action.optionIndex, action.survivorId, random)
        }
        state.pendingBite?.let { pending ->
            if (action.actionType != DowActionTypes.CHOOSE_BITE_SPREAD) {
                return reject(state, "A bite is spreading. Choose whether to roll.")
            }
            val waiting = pending.waitingForPlayerId
            if (waiting != null && action.senderId.isNotBlank() && action.senderId != waiting) {
                return reject(state, "The bitten player makes this choice.")
            }
            return handleChooseBiteSpread(state, action, random)
        }
        state.activePanic?.let { pendingPanic ->
            val actor = state.playerById(action.senderId)?.takeIf { !it.isEliminated }
                ?: state.activePlayer()
                ?: return reject(state, "No active survivor to resolve the Panic card.")
            return when (action.actionType) {
                DowActionTypes.DRAW_PANIC_CARD -> handleDrawPanicCard(state, actor, random)
                DowActionTypes.RESOLVE_PANIC -> handleResolvePanic(state, actor, action.optionIndex, random)
                else -> reject(
                    state,
                    if (pendingPanic.drawn) "Resolve the Panic card consequence first."
                    else "Colony noise triggered Panic! Draw a Panic card first.",
                )
            }
        }

        if (action.actionType == DowActionTypes.VOTE_TO_EXILE && action.exileReason == "MORALE_TARGETED") {
            // The emergency morale trial is an opt-in house rule; without it, exile calls follow
            // the normal turn-owner restriction below.
            if (!state.settings.hasVariant(DowVariant.MORALE_EXILE_TRIAL)) {
                return reject(state, "Morale trials are disabled at this table.")
            }
            val caller = state.playerById(action.senderId)?.takeIf { !it.isEliminated && !it.isExiled }
                ?: state.activePlayer()
                ?: return reject(state, "No eligible colony member to call the vote.")
            return handleVoteToExile(state, caller, action, random)
        }
        if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
            return if (action.actionType == DowActionTypes.RESOLVE_COLONY_PHASE) {
                resolveColonyPhase(state, random)
            } else {
                reject(state, "The colony phase must be resolved first.")
            }
        }
        if (state.phaseEnum() != DowPhase.PLAYER_TURNS) return reject(state, "No player actions are allowed now.")

        // The target of a card request answers it outside their own turn; every other action
        // still belongs to the active player.
        if (action.actionType == DowActionTypes.RESPOND_CARD_REQUEST) {
            return handleRespondCardRequest(state, action, random)
        }

        val active = state.activePlayer() ?: return reject(state, "No active player.")
        if (action.senderId.isNotBlank() && action.senderId != active.id) {
            return reject(state, "It is ${active.name}'s turn.")
        }

        return when (action.actionType) {
            DowActionTypes.MOVE -> handleMove(state, active, action, random)
            DowActionTypes.ATTACK_ZOMBIE -> handleAttackZombie(state, active, action, random)
            DowActionTypes.ATTACK_SURVIVOR -> handleAttackSurvivor(state, active, action, random)
            DowActionTypes.SEARCH -> handleSearch(state, active, action)
            DowActionTypes.REPEAT_SEARCH -> handleRepeatSearch(state, active, action)
            DowActionTypes.BARRICADE -> handleBarricade(state, active, action)
            DowActionTypes.CLEAN_WASTE -> handleCleanWaste(state, active, action)
            DowActionTypes.ATTRACT -> handleAttract(state, active, action, random)
            DowActionTypes.PLAY_ITEM -> handlePlayItem(state, active, action, random)
            DowActionTypes.ADD_TO_CRISIS -> handleAddToCrisis(state, active, action)
            DowActionTypes.SPEND_FOOD -> handleSpendFood(state, active, action)
            DowActionTypes.USE_ABILITY -> handleUseAbility(state, active, action, random)
            DowActionTypes.HAND_OFF -> handleHandOff(state, active, action)
            DowActionTypes.REQUEST_CARD -> handleRequestCard(state, active, action, random)
            DowActionTypes.RESPOND_CARD_REQUEST -> reject(state, "No card request is waiting.")
            DowActionTypes.VOTE_TO_EXILE -> handleVoteToExile(state, active, action, random)
            DowActionTypes.BUILD_IMPROVEMENT -> handleBuildImprovement(state, active, action, random)
            DowActionTypes.CONTAIN_RAXXON -> handleContainRaxxon(state, active, action)
            DowActionTypes.ATTACK_BANDIT -> handleAttackBandit(state, active, action, random)
            DowActionTypes.END_TURN -> handleEndTurn(state, active, random)
            DowActionTypes.DRAW_PANIC_CARD -> handleDrawPanicCard(state, active, random)
            DowActionTypes.RESOLVE_PANIC -> handleResolvePanic(state, active, action.optionIndex, random)
            DowActionTypes.TOGGLE_REST -> handleToggleRest(state, active, action)
            DowActionTypes.DRAW_SCAVENGER_GEAR -> handleDrawScavengerGear(state, active, action)
            DowActionTypes.CHOOSE_BITE_SPREAD -> reject(state, "No bite is spreading.")
            else -> reject(state, "Unknown Dead of Winter action: ${action.actionType}")
        }
    }

    /** Minimum action die face required to pull specialized gear from the Colony Scavenger Deck. */
    private const val SCAVENGER_MIN_DIE = 3

    private fun handleDrawScavengerGear(
        state: DowGameState,
        active: DowPlayerState,
        action: DowAction,
    ): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: active.livingSurvivors().firstOrNull()
            ?: return reject(state, "Choose one of your living survivors.")
        val currentDeck = state.scavengerDeck.ifEmpty {
            return reject(state, "The Colony Scavenger Deck is empty.")
        }
        val spent = takeDie(state, active.id, action.dieIndex, SCAVENGER_MIN_DIE, action.dieId, autoPick = false)
            ?: return reject(state, "You need an action die of $SCAVENGER_MIN_DIE or higher to draw Scavenger gear.")
        var s = spent.first
        val dieUsed = spent.second
        val drawCount = 2.coerceAtMost(currentDeck.size)
        val drawn = currentDeck.take(drawCount)
        val remaining = currentDeck.drop(drawCount)
        s = s.copy(
            scavengerDeck = remaining,
            pendingScavenge = DowPendingScavenge(
                playerId = active.id,
                survivorId = survivor.instanceId,
                drawnItemIds = drawn,
                dieValueSpent = dieUsed,
            ),
        )
        val survName = DowContent.survivorById(survivor.cardId)?.name ?: "A survivor"
        s = log(s, "${active.name} spends a $dieUsed die for $survName to draw $drawCount specialized gear card(s) from the Scavenger Deck.", "SCAVENGE")
        return DowActionOutcome(
            state = s,
            searchCards = drawn,
            newLogEntries = s.log.takeLast(2),
        )
    }

    private fun handleResolveScavengerGear(
        state: DowGameState,
        pending: DowPendingScavenge,
        keepIndex: Int,
        equipImmediately: Boolean,
    ): DowActionOutcome {
        if (pending.drawnItemIds.isEmpty()) {
            return DowActionOutcome(state.copy(pendingScavenge = null), accepted = false, errorMessage = "No scavenger gear cards were drawn.")
        }
        val index = keepIndex.coerceIn(0, pending.drawnItemIds.lastIndex)
        val keptId = pending.drawnItemIds[index]
        val returned = pending.drawnItemIds.filterIndexed { i, _ -> i != index }
        val itemDef = DowContent.itemById(keptId)
        var s = state
        var player = s.playerById(pending.playerId) ?: return reject(state, "Player not found.")
        val survivor = player.survivorById(pending.survivorId)?.takeIf { !it.isDead }

        val equippedNow = equipImmediately && itemDef?.equippable == true && survivor != null
        if (equippedNow) {
            player = player.copy(
                survivors = player.survivors.map { sv ->
                    if (sv.instanceId == survivor.instanceId) {
                        sv.copy(equippedItemIds = sv.equippedItemIds + keptId)
                    } else sv
                },
                stats = player.stats.copy(itemsFound = player.stats.itemsFound + 1),
            )
            s = replacePlayer(s, player)
            val survName = DowContent.survivorById(survivor.cardId)?.name ?: "survivor"
            s = log(s, "${player.name} equips ${itemDef.name} directly onto $survName from the Scavenger Deck.", "SCAVENGE")
        } else {
            player = player.copy(
                hand = player.hand + keptId,
                stats = player.stats.copy(itemsFound = player.stats.itemsFound + 1),
            )
            s = replacePlayer(s, player)
            s = log(s, "${player.name} claims ${itemDef?.name ?: keptId} from the Scavenger Deck.", "SCAVENGE")
        }

        s = s.copy(
            scavengerDeck = s.scavengerDeck + returned,
            pendingScavenge = null,
        )
        return DowActionOutcome(
            state = s,
            searchCards = listOf(keptId),
            newLogEntries = s.log.takeLast(2),
        )
    }

    // -----------------------------------------------------------------------
    // Travel helpers
    // -----------------------------------------------------------------------

    /** Survivor spaces available at [destinationId]; the Colony seats eight, outskirts four. */
    fun survivorCapacityAt(destinationId: String): Int =
        if (destinationId == DowBoard.COLONY_ID) COLONY_SURVIVOR_CAPACITY else
            DowBoard.locationById(destinationId)?.survivorCapacity ?: 4

    /** True when [destinationId] already holds its full survivor capacity. */
    fun destinationIsFull(state: DowGameState, destinationId: String): Boolean =
        state.occupiedSurvivorSpaces(destinationId) >= survivorCapacityAt(destinationId)

    /** Player-facing reason a destination is full, e.g. "That location is full (4/4 survivors)." */
    fun destinationFullMessage(state: DowGameState, destinationId: String): String {
        val occupied = state.occupiedSurvivorSpaces(destinationId)
        val capacity = survivorCapacityAt(destinationId)
        return "That location is full ($occupied/$capacity survivors)."
    }

    /**
     * Every destination [survivor] could legally travel to right now: it must not be their current
     * location, must exist on this board, must admit Lone Wolves only to the den, and must have a
     * free survivor space. Shared by the engine, the view model and the HUD destination pickers so
     * all three agree on what "legal travel" means.
     */
    fun legalMoveDestinations(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
    ): List<String> {
        if (survivor.isDead || survivor.movedThisTurn) return emptyList()
        val candidates = buildList {
            add(DowBoard.COLONY_ID)
            addAll(state.locations.keys)
        }.distinct()
        return candidates.filter { destination ->
            destination != survivor.locationId &&
                (destination != DowBoard.LONE_WOLF_DEN || player.isLoneWolf) &&
                (destination == DowBoard.COLONY_ID || state.locations[destination] != null) &&
                !destinationIsFull(state, destination)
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
        if (destination == survivor.locationId) return reject(state, "That survivor is already at that location.")
        if (destination == DowBoard.LONE_WOLF_DEN && !active.isLoneWolf) return reject(state, "Only the Lone Wolf may enter the den.")
        if (survivor.locationId == DowBoard.LONE_WOLF_DEN && !active.isLoneWolf) return reject(state, "That survivor is not yours to move.")
        if (destination != DowBoard.COLONY_ID && state.locations[destination] == null) return reject(state, "Unknown destination.")
        // Capacity is checked before fuel, dice or free moves are touched. A full destination must
        // never consume a card: the old "no room" rejection happened after the player had already
        // committed a fuel card in the hand-play path.
        if (destinationIsFull(state, destination)) return reject(state, destinationFullMessage(state, destination))

        var s = state
        var player = active
        var noExposure = false
        var usedFuel = false
        val fuelId = action.itemId
        if (fuelId != null) {
            val fuelCard = DowContent.itemById(fuelId)
            if (fuelId !in player.hand || fuelCard?.playEffect != DowPlayEffect.FUEL_MOVE) {
                return reject(state, "That fuel card is no longer in your hand.")
            }
        }
        if (survivor.cardId == "huang_fen" && fuelId == null) {
            return reject(state, "Huang Fen can only move when a Fuel card is played for that movement.")
        }
        if (fuelId != null) {
            player = player.copy(
                hand = player.hand - fuelId,
                stats = player.stats.copy(itemsPlayed = player.stats.itemsPlayed + 1),
            )
            s = replacePlayer(s, player)
            s = s.copy(itemsPlayedTotal = s.itemsPlayedTotal + 1)
            s = addToWaste(s, fuelId, player.isExiled)
            noExposure = true
            usedFuel = true
            s = log(s, "${active.name} burns a fuel card to move quietly.", "MOVE")
        } else if (player.freeMoves > 0) {
            player = player.copy(freeMoves = player.freeMoves - 1)
            s = replacePlayer(s, player)
            noExposure = true
        } else if (hasPassiveAbility(s, player, DowAbilityKind.MOVE_NO_EXPOSURE, survivor) || survivor.cardId == "rodney_smith") {
            noExposure = true
        } else if (survivor.cardId == "fatima_maktabi_rhodes" && action.cardIds.isNotEmpty()) {
            val banish = action.cardIds.first()
            if (banish !in player.hand) return reject(state, "That card is not in your hand to remove from the game.")
            player = player.copy(hand = player.hand - banish)
            s = replacePlayer(s, player)
            noExposure = true
            s = log(s, "${player.name} removes a card from the game so Fatima can slip away unseen.", "ABILITY", actorPlayerId = player.id)
        }

        s = updateSurvivor(s, player.id, survivor.instanceId) {
            it.copy(
                locationId = destination,
                movedThisTurn = true,
                isResting = if (destination == DowBoard.COLONY_ID) it.isResting else false,
            )
        }
        player = s.playerById(player.id)!!
        player = player.copy(stats = player.stats.copy(moves = player.stats.moves + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} moves a survivor to ${DowBoard.nameFor(destination, false)}.", "MOVE")

        val rolls = mutableListOf<DowDiceRoll>()
        val ericEscort = state.allSurvivors().any {
            it.second.cardId == "eric_parker" && !it.second.isDead && it.second.locationId == survivor.locationId
        }
        if (!noExposure && !ericEscort) {
            s = resolveExposureInto(s, player.id, survivor.instanceId, DowExposureCause.MOVE, random, null, rolls)
        }
        if (usedFuel && fuelId != null) {
            val fuelItem = DowContent.itemById(fuelId)
            if (fuelItem != null) {
                s = maybeReturnPlayedCard(s, player.id, fuelId, fuelItem, random)
            }
        }
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.MOVE,
                actionType = "MOVE",
                locationId = destination,
                survivorId = survivor.instanceId,
                usedFuel = usedFuel,
            ),
        )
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
        val rolls = mutableListOf<DowDiceRoll>()
        val fatherHere = state.allSurvivors().any {
            it.second.cardId == "father_fitzpatrick" && !it.second.isDead && it.second.locationId == locationId
        }
        if (fatherHere) {
            val prayer = random.nextInt(1, 7)
            rolls += DowDiceRoll(label = "Combat Prayer", values = listOf(prayer), dieKind = "d6", sides = 6, rank = prayer)
            if (prayer >= 4) {
                var skipped = log(
                    state,
                    "Father Fitzpatrick prays ($prayer): combat at ${DowBoard.nameFor(locationId, false)} is skipped.",
                    "ABILITY",
                    actorPlayerId = active.id,
                )
                skipNoiseForGiggles(skipped, survivor, locationId)?.let { skipped = it }
                return DowActionOutcome(
                    state = skipped,
                    rolls = rolls,
                    newLogEntries = skipped.log.takeLast(2),
                )
            }
        }
        val required = effectiveAttack(state, active, survivor)
        val spent = takeDie(state, active.id, action.dieIndex, required, action.dieId, autoPick = false)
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
        s = log(
            s,
            "${player.name} attacks a ${if (special) "Raxxon subject" else "zombie"} at ${DowBoard.nameFor(locationId, false)} with a $dieValue.",
            "ATTACK",
        )
        if (survivor.cardId == "marcus_johnson") {
            s = log(s, "Marcus Johnson adds +2 combat strength in combat (instead of +1).", "ABILITY", actorPlayerId = player.id)
        }

        if (survivor.cardId == "giggles") {
            s = addNoiseAtLocation(s, locationId, 1)
            s = log(s, "Giggles' attack draws attention (noise +1).", "ABILITY")
        }
        val gearPreventsExposure = survivor.equippedItemIds.any { id -> DowContent.itemById(id)?.attackNoExposure == true }
        if (!gearPreventsExposure && !hasPassiveAbility(s, player, DowAbilityKind.ATTACK_NO_EXPOSURE, survivor)) {
            s = resolveExposureInto(s, player.id, survivor.instanceId, DowExposureCause.ATTACK_ZOMBIE, random, null, rolls)
        }
        if (special && !s.isOver()) {
            s = addWoundToSurvivor(s, player.id, survivor.instanceId, 1, random)
            s = log(s, "The experiment's encounter card leaves a mark.", "ATTACK")
        }
        val hasWeapon = survivor.equippedItemIds.any { id ->
            val item = DowContent.itemById(id)
            item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
        }
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.ATTACK,
                actionType = "ATTACK",
                locationId = locationId,
                survivorId = survivor.instanceId,
                hasWeaponEquipped = hasWeapon,
            ),
        )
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
        val attackRolls = mutableListOf<DowDiceRoll>()
        val fatherHere = state.allSurvivors().any {
            it.second.cardId == "father_fitzpatrick" && !it.second.isDead && it.second.locationId == attacker.locationId
        }
        if (fatherHere) {
            val prayer = random.nextInt(1, 7)
            attackRolls += DowDiceRoll(label = "Combat Prayer", values = listOf(prayer), dieKind = "d6", sides = 6, rank = prayer)
            if (prayer >= 4) {
                val skipped = log(
                    state,
                    "Father Fitzpatrick prays ($prayer): combat at ${DowBoard.nameFor(attacker.locationId, false)} is skipped.",
                    "ABILITY",
                    actorPlayerId = active.id,
                )
                return DowActionOutcome(state = skipped, rolls = attackRolls, newLogEntries = skipped.log.takeLast(2))
            }
        }
        val required = effectiveAttack(state, active, attacker)
        val spent = takeDie(state, active.id, action.dieIndex, required, action.dieId, autoPick = false)
            ?: return reject(state, "You need an action die of $required or higher.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val dieValue = spent.second
        player = player.copy(stats = player.stats.copy(betrayalActions = player.stats.betrayalActions + 1))
        s = replacePlayer(s, player)
        s = log(s, "${player.name} attacks ${targetPlayer.name}'s survivor. A quiet, ugly act.", "BETRAYAL")
        if (attacker.cardId == "marcus_johnson") {
            s = log(s, "Marcus Johnson adds +2 combat strength in combat (instead of +1).", "ABILITY", actorPlayerId = player.id)
        }
        if (attacker.cardId == "giggles") {
            s = addNoiseAtLocation(s, attacker.locationId, 1)
            s = log(s, "Giggles' attack draws attention (noise +1).", "ABILITY")
        }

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
        val hasWeapon = attacker.equippedItemIds.any { id ->
            val item = DowContent.itemById(id)
            item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
        }
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.ATTACK,
                actionType = "ATTACK",
                locationId = attacker.locationId,
                survivorId = attacker.instanceId,
                hasWeaponEquipped = hasWeapon,
            ),
        )
        return DowActionOutcome(
            state = s,
            rolls = attackRolls,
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
        if (DowContent.survivorById(survivor.cardId)?.id == "danica_walker" && (location.zombies + location.specialZombies) > 0) {
            return reject(state, "Danica cannot search while she shares a location with zombies.")
        }
        val required = effectiveSearch(state, active, survivor)
        val spent = takeDie(state, active.id, action.dieIndex, required, action.dieId, autoPick = false)
            ?: return reject(state, "You need an action die of $required or higher.")
        var s = spent.first
        val playerBefore = s.playerById(active.id)!!
        val extraResult = applySearchSpecialistExtra(s, playerBefore, survivor, action.useAbilityBonus)
        val extraCards = extraResult.count
        s = extraResult.state
        val player = s.playerById(active.id)!!
        var searchLocation = s.locations[locationId] ?: location
        val maxPreNoise = if (survivor.cardId == "kodiak_colby") {
            0
        } else {
            (MAX_LOCATION_NOISE - searchLocation.noise).coerceAtLeast(0)
        }
        val baseDraw = (1 + extraCards).coerceAtMost(searchLocation.itemDeck.size)
        val remainingForNoise = (searchLocation.itemDeck.size - baseDraw).coerceAtLeast(0)
        val appliedNoise = action.noise.coerceAtLeast(0).coerceAtMost(maxPreNoise).coerceAtMost(remainingForNoise)
        val drawCount = (baseDraw + appliedNoise).coerceAtMost(searchLocation.itemDeck.size)
        if (appliedNoise > 0) {
            searchLocation = searchLocation.copy(noise = (searchLocation.noise + appliedNoise).coerceAtMost(MAX_LOCATION_NOISE))
            s = s.copy(locations = s.locations + (locationId to searchLocation))
        }
        if (survivor.cardId == "giggles" && searchLocation.noise < MAX_LOCATION_NOISE) {
            searchLocation = searchLocation.copy(noise = searchLocation.noise + 1)
            s = s.copy(locations = s.locations + (locationId to searchLocation))
            s = log(s, "Giggles' search makes noise at ${DowBoard.nameFor(locationId, false)}.", "ABILITY")
        }
        s = drawSearchCards(
            s, player, survivor, searchLocation, drawCount, appliedNoise,
            abilityExtraCount = if (extraCards > 0) extraCards else 0,
            abilitySurvivorId = if (extraCards > 0) survivor.instanceId else null,
        )
        s = log(
            s,
            if (extraCards > 0) {
                "${player.name} searches ${DowBoard.nameFor(locationId, false)} and reveals $drawCount card(s): " +
                    "1 base + $extraCards from ${extraResult.abilityName}'s ability."
            } else {
                "${player.name} searches ${DowBoard.nameFor(locationId, false)} and reveals 1 card. " +
                    "They may keep it or make noise to reveal another."
            },
            "SEARCH",
        )
        if (extraCards > 0) {
            s = log(
                s,
                "${player.name} triggers ${extraResult.abilityName}: looks at $extraCards extra card(s) " +
                    "at ${DowBoard.nameFor(locationId, false)} and may keep any one revealed card.",
                "ABILITY",
            )
        }
        return DowActionOutcome(
            state = s,
            searchCards = drawnSearchCards(s),
            newLogEntries = s.log.takeLast(2),
        )
    }

    private fun handleRepeatSearch(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        return reject(state, "Finish revealing cards during the active search; use Make Noise while the search is pending.")
    }

    /** Rulebook search step: after seeing revealed cards, add 1 noise token at the location to reveal another. */
    private fun handleSearchMakeNoise(state: DowGameState, pending: DowPendingSearch): DowActionOutcome {
        val locationId = pending.locationId
        val location = state.locations[locationId]
            ?: return reject(state, "This location cannot be searched.")
        if (location.noise >= MAX_LOCATION_NOISE) {
            return reject(
                state,
                "${DowBoard.nameFor(locationId, false)} has no empty noise spaces left (max 3).",
            )
        }
        if (location.itemDeck.isEmpty()) {
            return reject(state, "The search deck at ${DowBoard.nameFor(locationId, false)} is empty.")
        }
        val player = state.playerById(pending.playerId)
            ?: return reject(state, "The searching player is gone.")
        if (player.survivorById(pending.survivorId)?.cardId == "kodiak_colby") {
            return reject(state, "Kodiak Colby cannot use noise tokens while searching.")
        }
        val revealed = location.itemDeck.first()
        val updatedLocation = location.copy(
            itemDeck = location.itemDeck.drop(1),
            noise = (location.noise + 1).coerceAtMost(MAX_LOCATION_NOISE),
        )
        var s = state.copy(locations = state.locations + (locationId to updatedLocation))
        s = s.copy(
            pendingSearch = pending.copy(
                drawnItemIds = pending.drawnItemIds + revealed,
                noiseAdded = pending.noiseAdded + 1,
            ),
        )
        s = log(
            s,
            "${player.name} makes noise at ${DowBoard.nameFor(locationId, false)} " +
                "(${updatedLocation.noise}/$MAX_LOCATION_NOISE noise) and reveals another card.",
            "SEARCH",
        )
        return DowActionOutcome(
            state = s,
            searchCards = drawnSearchCards(s),
            newLogEntries = s.log.takeLast(2),
        )
    }

    private data class SearchExtraApplication(
        val count: Int,
        val state: DowGameState,
        val abilityName: String,
    )

    /**
     * Applies extra search reveals. Specialist bonuses are optional and are only consumed when
     * the searching player explicitly opts in ([requested] = true). Huang Fen's friendly aura is
     * automatic; John Price copies the best unused SEARCH_EXTRA ability of a neighbor.
     */
    private fun applySearchSpecialistExtra(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
        requested: Boolean,
    ): SearchExtraApplication = searchExtraSources(state, player, survivor, requested, consume = true)

    /** Public offer for the search confirmation UI: how many extra cards and whose ability. */
    fun searchExtraOffer(state: DowGameState, player: DowPlayerState, survivor: DowSurvivorState): Pair<Int, String>? {
        val result = searchExtraSources(state, player, survivor, requested = true, consume = false)
        return if (result.count > 0) result.count to result.abilityName else null
    }

    private fun searchExtraSources(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
        requested: Boolean,
        consume: Boolean,
    ): SearchExtraApplication {
        val def = DowContent.survivorById(survivor.cardId)
        var s = state
        var total = 0
        val names = mutableListOf<String>()
        if (requested && def != null && def.abilityKind == DowAbilityKind.SEARCH_EXTRA && def.abilityValue > 0) {
            val available = hasPassiveAbility(state, player, DowAbilityKind.SEARCH_EXTRA, survivor, requireLocation = true) &&
                !(def.abilityOncePerRound && survivor.abilityUsedThisRound)
            if (available) {
                total += def.abilityValue
                names += def.name
                if (consume && def.abilityOncePerRound) {
                    s = updateSurvivor(s, player.id, survivor.instanceId) { it.copy(abilityUsedThisRound = true) }
                    val updated = s.playerById(player.id)
                    if (updated != null) {
                        s = replacePlayer(s, updated.copy(stats = updated.stats.copy(abilitiesUsed = updated.stats.abilitiesUsed + 1)))
                    }
                }
            }
        }
        if (requested && survivor.cardId == "john_price" && survivor.locationId != DowBoard.COLONY_ID) {
            val neighbor = s.allSurvivors()
                .filter { (_, sv) ->
                    sv.instanceId != survivor.instanceId && !sv.isDead && sv.locationId == survivor.locationId
                }
                .mapNotNull { (owner, sv) ->
                    val copied = DowContent.survivorById(sv.cardId) ?: return@mapNotNull null
                    if (copied.abilityKind != DowAbilityKind.SEARCH_EXTRA || copied.abilityValue <= 0) return@mapNotNull null
                    if (copied.abilityOncePerRound && sv.abilityUsedThisRound) return@mapNotNull null
                    val locationTag = copied.tags.firstOrNull()?.let { tag ->
                        when (tag) {
                            "LIBRARY" -> DowBoard.LIBRARY
                            "SCHOOL" -> DowBoard.SCHOOL
                            "GROCERY" -> DowBoard.GROCERY
                            "GAS" -> DowBoard.GAS
                            "POLICE" -> DowBoard.POLICE
                            "HOSPITAL" -> DowBoard.HOSPITAL
                            "RAXXON" -> DowBoard.RAXXON
                            else -> null
                        }
                    }
                    if (locationTag != null && survivor.locationId != locationTag) return@mapNotNull null
                    Triple(owner, sv, copied)
                }
                .maxByOrNull { it.third.abilityValue }
            if (neighbor != null) {
                val (owner, sourceSv, copied) = neighbor
                total += copied.abilityValue
                names += "${copied.name} (copied by John Price)"
                if (consume && copied.abilityOncePerRound) {
                    s = updateSurvivor(s, owner.id, sourceSv.instanceId) { it.copy(abilityUsedThisRound = true) }
                }
            }
        }
        if (survivor.locationId != DowBoard.COLONY_ID) {
            val huang = player.livingSurvivors().firstOrNull {
                it.cardId == "huang_fen" && it.locationId == survivor.locationId && it.instanceId != survivor.instanceId
            }
            if (huang != null) {
                total += 1
                names += "Huang Fen's guidance"
            }
        }
        return SearchExtraApplication(total.coerceAtLeast(0), s, names.joinToString(" + "))
    }

    private fun drawSearchCards(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
        location: DowLocationState,
        drawCount: Int,
        noiseAdded: Int,
        abilityExtraCount: Int = 0,
        abilitySurvivorId: String? = null,
    ): DowGameState {
        val drawn = location.itemDeck.take(drawCount)
        val remaining = location.itemDeck.drop(drawCount)
        return state.copy(
            locations = state.locations + (location.id to location.copy(itemDeck = remaining)),
            pendingSearch = DowPendingSearch(
                playerId = player.id,
                survivorId = survivor.instanceId,
                locationId = location.id,
                drawnItemIds = drawn,
                noiseAdded = noiseAdded,
                abilityExtraCount = abilityExtraCount,
                abilitySurvivorId = abilitySurvivorId,
            ),
        )
    }

    private fun drawnSearchCards(state: DowGameState): List<String> =
        state.pendingSearch?.drawnItemIds.orEmpty()

    /** Map key for the per-turn repeat ledger: one allowance per player per location. */
    private fun searchDrawKey(playerId: String, locationId: String): String = "$playerId|$locationId"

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
                )),
            )
        }
        s = s.copy(pendingSearch = null)
        val keptName = DowContent.itemById(kept)?.name ?: "an item"
        s = log(
            s,
            "${player.name} finishes searching ${DowBoard.nameFor(pending.locationId, false)} and keeps an item.",
            "SEARCH",
            actorPlayerId = player.id,
        )
        s = log(
            s,
            "${player.name} keeps $keptName and returns the rest.",
            "SEARCH",
            privateToPlayerId = player.id,
            actorPlayerId = player.id,
        )
        if (pending.noiseAdded > 0) {
            s = checkAndArmPanic(s, player.id)
        }

        val rolls = mutableListOf<DowDiceRoll>()
        if (pending.locationId == DowBoard.RAXXON) {
            val survivor = player.survivorById(pending.survivorId)
            if (survivor != null) {
                s = resolveExposureInto(s, player.id, survivor.instanceId, DowExposureCause.SEARCH_RAXXON, random, null, rolls)
            }
        }

        // Physical 6-sided Search Noise Die roll (1..6).
        // Using extra Noise tokens lures a walker on 1..3; a quiet search only stirs a walker on 1.
        val noiseDieVal = random.nextInt(1, 7)
        val zombieLured = (pending.noiseAdded > 0 && noiseDieVal <= 3) || (pending.noiseAdded == 0 && noiseDieVal == 1)
        if (zombieLured && pending.locationId != DowBoard.RAXXON && !s.isOver()) {
            s = addZombieToLocation(s, pending.locationId, random)
        }
        val noiseOutcome = DowNoiseDieRoll(
            id = "noise_${s.nextLogSeq}",
            round = s.round,
            locationId = pending.locationId,
            playerName = player.name,
            actorPlayerId = player.id,
            keptItemId = kept,
            dieValue = noiseDieVal,
            noiseTokensUsed = pending.noiseAdded,
            zombieLured = zombieLured,
        )
        s = s.copy(lastNoiseDieRoll = noiseOutcome)
        rolls += DowDiceRoll(
            label = "Noise Die",
            values = listOf(noiseDieVal),
            face = if (zombieLured) "ZOMBIE_LURED" else "QUIET",
            survivorId = pending.survivorId,
            playerId = player.id,
            dieKind = "noise_d6",
            sides = 6,
            rank = noiseDieVal,
        )
        s = log(
            s,
            "Noise Die at ${DowBoard.nameFor(pending.locationId, false)}: rolled $noiseDieVal — " +
                if (zombieLured) "a zombie is lured to the entrance!" else "quiet rummage, no walker stirred.",
            "SEARCH",
        )

        if (pending.locationId == DowBoard.RAXXON) {
            return DowActionOutcome(
                state = s,
                searchCards = listOf(kept),
                rolls = rolls,
                gameEnded = s.isOver(),
                newLogEntries = s.log.takeLast(4),
            )
        }
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.SEARCH,
                actionType = "SEARCH",
                locationId = pending.locationId,
                survivorId = pending.survivorId,
                noiseAdded = pending.noiseAdded,
            ),
        )
        return DowActionOutcome(
            state = s,
            searchCards = listOf(kept),
            rolls = rolls,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(4),
        )
    }

    private fun handleBarricade(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val spent = takeDie(state, active.id, action.dieIndex, 1, action.dieId, autoPick = false)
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
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.BARRICADE,
                actionType = "BARRICADE",
                locationId = survivor.locationId,
                survivorId = survivor.instanceId,
            ),
        )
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
        val spent = takeDie(state, active.id, action.dieIndex, 1, action.dieId, autoPick = false)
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
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.CLEAN_WASTE,
                actionType = "CLEAN_WASTE",
                locationId = DowBoard.COLONY_ID,
                survivorId = survivor.instanceId,
            ),
        )
        return DowActionOutcome(
            state = s,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun handleAttract(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val sourceId = action.locationId ?: return reject(state, "Choose a source location.")
        if (sourceId == survivor.locationId) return reject(state, "Choose a different source location.")
        val source = state.locations[sourceId] ?: return reject(state, "Unknown source location.")
        if (source.zombies <= 0) return reject(state, "There is no zombie to attract there.")
        val spent = takeDie(state, active.id, action.dieIndex, 1, action.dieId, autoPick = false)
            ?: return reject(state, "You need an action die.")
        var s = spent.first
        var player = s.playerById(active.id)!!
        val moved = min(2, source.zombies)
        val sourceNow = s.locations.getValue(sourceId)
        s = s.copy(locations = s.locations + (sourceId to sourceNow.copy(zombies = sourceNow.zombies - moved)))
        repeat(moved) { s = addZombieToLocation(s, survivor.locationId, random) }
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

        // A fuel card is only ever spent by the move it pays for. With no destination it must not
        // bank a silent free move (the old bug: the card vanished and nothing else happened).
        if (item.playEffect == DowPlayEffect.FUEL_MOVE) {
            val destination = action.destinationId
            if (destination != null) {
                val mover = player.survivorById(action.survivorId)?.takeIf { !it.isDead }
                    ?: player.livingSurvivors().firstOrNull()
                    ?: return reject(state, "Choose one of your survivors.")
                return handleMove(
                    state,
                    active,
                    action.copy(actionType = DowActionTypes.MOVE, survivorId = mover.instanceId),
                    random,
                )
            }
            val acting = player.survivorById(action.survivorId)?.takeIf { !it.isDead }
                ?: player.livingSurvivors().firstOrNull()
            val hasLegalDestination = acting != null && legalMoveDestinations(state, player, acting).isNotEmpty()
            return reject(
                state,
                if (hasLegalDestination) {
                    "Fuel is spent by moving: choose a destination for the fuel move. The card was not used."
                } else {
                    "Nowhere to travel: every location is full or this survivor already moved, so the fuel card was not spent."
                },
            )
        }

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

        val livingLocations = player.livingSurvivors().map { it.locationId }.toSet()
        val requestedLocationId = action.locationId?.takeIf { it.isNotBlank() }
        val requiresLocalSurvivor = item.playEffect == DowPlayEffect.ADD_BARRICADE ||
            item.playEffect == DowPlayEffect.KILL_ZOMBIE ||
            item.playEffect == DowPlayEffect.DRAW_ITEM
        val isRaxxonDraw = isRaxxonDrawItem(state, item)
        if (requestedLocationId != null && requiresLocalSurvivor && !isRaxxonDraw) {
            if (requestedLocationId !in livingLocations) {
                return reject(state, "You must have a living survivor at that location.")
            }
        }
        val resolvedLocationId = if (isRaxxonDraw) {
            DowBoard.RAXXON
        } else {
            requestedLocationId?.takeIf { it in livingLocations }
                ?: player.survivorById(action.survivorId)?.takeIf { !it.isDead }?.locationId
                ?: player.survivorById(action.targetSurvivorId)?.takeIf { !it.isDead }?.locationId
                ?: player.livingSurvivors().firstOrNull()?.locationId
                ?: DowBoard.COLONY_ID
        }
        val sanitizedAction = if (requiresLocalSurvivor) action.copy(locationId = resolvedLocationId) else action

        if (item.playEffect == DowPlayEffect.HEAL_WOUND &&
            player.survivors.none { !it.isDead && (it.wounds > 0 || it.frostbite > 0) }
        ) {
            return reject(state, "None of your living survivors have wounds or frostbite.")
        }
        if (item.playEffect == DowPlayEffect.REMOVE_DESPAIR &&
            player.survivors.none { !it.isDead && it.despair > 0 }
        ) {
            return reject(state, "None of your living survivors have despair.")
        }

        player = player.copy(
            hand = player.hand - itemId,
            stats = player.stats.copy(itemsPlayed = player.stats.itemsPlayed + 1),
        )
        s = replacePlayer(s, player)
        s = s.copy(itemsPlayedTotal = s.itemsPlayedTotal + 1)
        s = applyItemEffect(s, player, item, sanitizedAction, random)
        s = addToWaste(s, itemId, player.isExiled)
        s = log(s, "${player.name} plays ${item.name}.", "CARD")
        s = maybeReturnPlayedCard(s, player.id, itemId, item, random)
        val playedSymbols = buildList {
            addAll(item.symbols)
            if (item.kind == DowItemKind.FOOD && DowSymbol.FOOD !in item.symbols) add(DowSymbol.FOOD)
        }
        val itemActorSurvivor = s.playerById(player.id)?.let { currentP ->
            currentP.survivorById(action.survivorId)?.takeIf { !it.isDead }
                ?: currentP.survivorById(action.targetSurvivorId)?.takeIf { !it.isDead }
                ?: requestedLocationId?.let { loc -> currentP.livingSurvivors().firstOrNull { it.locationId == loc } }
                ?: currentP.livingSurvivors().firstOrNull { it.locationId == resolvedLocationId }
                ?: currentP.livingSurvivors().firstOrNull()
        }
        val itemExposureRolls = mutableListOf<DowDiceRoll>()
        if (isRaxxonPillItem(item) && itemActorSurvivor != null) {
            s = resolveExposureInto(
                state = s,
                playerId = player.id,
                survivorId = itemActorSurvivor.instanceId,
                cause = DowExposureCause.SEARCH_RAXXON,
                random = random,
                kindOverride = null,
                rolls = itemExposureRolls,
            )
        }
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.PLAY_ITEM,
                actionType = "PLAY_ITEM",
                locationId = resolvedLocationId,
                survivorId = itemActorSurvivor?.instanceId,
                playedItemSymbols = playedSymbols,
            ),
        )
        return DowActionOutcome(
            state = s,
            rolls = itemExposureRolls,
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
        val locationId = action.locationId
            ?: player.survivorById(action.survivorId)?.takeIf { !it.isDead }?.locationId
            ?: player.livingSurvivors().firstOrNull()?.locationId
            ?: DowBoard.COLONY_ID
        when (item.playEffect) {
            DowPlayEffect.ADD_FOOD -> s = s.copy(colony = s.colony.copy(food = s.colony.food + item.effectValue))
            DowPlayEffect.HEAL_WOUND -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?.takeIf { !it.isDead && (it.wounds > 0 || it.frostbite > 0) }
                    ?: player.survivors.firstOrNull { !it.isDead && (it.wounds > 0 || it.frostbite > 0) }
                if (target != null) {
                    val healBudget = item.effectValue.coerceAtLeast(1)
                    var healedCount = 0
                    s = updateSurvivor(s, player.id, target.instanceId) { sv ->
                        val frostHealed = minOf(sv.frostbite, healBudget)
                        val remainingBudget = healBudget - frostHealed
                        val woundsHealedNow = minOf(sv.wounds, remainingBudget)
                        healedCount = frostHealed + woundsHealedNow
                        sv.copy(
                            frostbite = (sv.frostbite - frostHealed).coerceAtLeast(0),
                            wounds = (sv.wounds - woundsHealedNow).coerceAtLeast(0),
                        )
                    }
                    if (healedCount > 0) {
                        s = replacePlayer(
                            s,
                            s.playerById(player.id)!!.let { p ->
                                p.copy(stats = p.stats.copy(woundsHealed = p.stats.woundsHealed + healedCount))
                            },
                        )
                    }
                }
            }
            DowPlayEffect.REMOVE_DESPAIR -> {
                val target = player.survivorById(action.targetSurvivorId)
                    ?.takeIf { !it.isDead && it.despair > 0 }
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
            DowPlayEffect.KILL_ZOMBIE -> {
                s = killZombiesAt(s, locationId, item.effectValue)
                if (item.id == "molotov") {
                    s = addNoiseAtLocation(s, locationId, 1)
                }
            }
            DowPlayEffect.ADD_SURVIVOR -> s = addSurvivorToPlayer(s, player.id, if (player.isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID, random)
            DowPlayEffect.ADD_HELPLESS -> s = addHelpless(s, item.effectValue, sourceCardId = item.id, random = random)
            DowPlayEffect.DRAW_ITEM -> {
                val drawLocation = action.locationId ?: locationId.takeIf { it != DowBoard.COLONY_ID }
                if (drawLocation != null) s = drawItemIntoHand(s, player.id, drawLocation)
            }
            DowPlayEffect.GAIN_ACTION_DIE -> s = addActionDie(s, player.id, random)
            // Fuel never banks a free move: handlePlayItem routes it straight into a MOVE with the
            // chosen destination, and rejects the card when no legal destination exists.
            DowPlayEffect.FUEL_MOVE, DowPlayEffect.ATTACK_BONUS, DowPlayEffect.NONE -> Unit
        }
        return s
    }

    private fun handleAddToCrisis(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        if (active.isExiled) return reject(state, "Exiled players cannot contribute to the crisis.")
        if (state.currentCrisisId == null) return reject(state, "No crisis is active.")
        val cards = action.cardIds.distinct()
        if (cards.isEmpty()) return reject(state, "Choose at least one card.")
        val equippedPool = active.livingSurvivors().flatMap { sv -> sv.equippedItemIds.map { sv.instanceId to it } }
        val fromHand = cards.filter { it in active.hand }.toMutableList()
        val fromEquipped = mutableListOf<Pair<String, String>>()
        cards.forEach { id ->
            if (id !in fromHand) {
                val match = equippedPool.firstOrNull { it.second == id && it.second !in fromEquipped.map { e -> e.second } }
                    ?: return reject(state, "That card is not in your hand or equipped on one of your survivors.")
                fromEquipped += match
            }
        }
        var player = active.copy(
            hand = active.hand - fromHand.toSet(),
            survivors = active.survivors.map { sv ->
                val toRemove = fromEquipped.filter { it.first == sv.instanceId }.map { it.second }
                if (toRemove.isEmpty()) sv else sv.copy(equippedItemIds = sv.equippedItemIds - toRemove.toSet())
            },
        )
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
                betrayalActions = player.stats.betrayalActions + if (player.isBetrayer && bad > 0) bad else 0,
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
        if (player.isBetrayer && bad > 0) {
            s = log(
                state = s,
                summary = "Covert sabotage: slipped $bad non-matching card(s) into the ${crisis?.titleEn ?: "Crisis"} pile (-$bad score).",
                category = "SABOTAGE",
                privateToPlayerId = player.id,
            )
        }
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleSpendFood(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val amount = action.amount.coerceAtLeast(1)
        if (state.colony.food < amount) return reject(state, "The colony does not have that much food.")
        if (action.dieId == null && action.dieIndex < 0) {
            return reject(state, "Choose which unused action die to raise with food.")
        }
        val target = resolveUnspentDie(active, action.dieId, action.dieIndex, minimumRank = 1)
            ?: return reject(state, "Choose an unused action die.")
        val maxRank = DowDiceSystem.maxRank(target.kindId)
        if (target.rank >= maxRank) return reject(state, "That die is already at its maximum rank.")
        val next = spendFood(state, active.id, target.id, amount)
        if (next == state) return reject(state, "That die is already at its maximum rank.")
        val newRank = next.playerById(active.id)?.dice?.firstOrNull { it.id == target.id }?.rank
            ?: next.playerById(active.id)?.unusedDice?.getOrNull(0)
            ?: target.rank
        val logged = log(next, "${active.name} spends $amount food to raise a die to $newRank.", "FOOD")
        return DowActionOutcome(state = logged, newLogEntries = logged.log.takeLast(2))
    }

    private fun handleUseAbility(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        val definition = DowContent.survivorById(survivor.cardId) ?: return reject(state, "Unknown survivor.")
        if (!definition.isManualAbility) {
            return reject(
                state,
                if (definition.passive) "That ability is passive."
                else "This survivor's ability triggers automatically and is not manually activated.",
            )
        }
        if (definition.id == "fernanda_suarez") {
            if (survivor.abilityUsedThisGame) return reject(state, "Fernanda's once-per-game ability has already been used.")
        } else if (definition.abilityOncePerRound && survivor.abilityUsedThisRound) {
            return reject(state, "That ability has already been used this round.")
        }
        if (!abilityCanChange(state, active, survivor, definition)) {
            return reject(state, "That ability would have no effect right now.")
        }
        var fernandaIndices: List<Int> = emptyList()
        if (definition.id == "fernanda_suarez") {
            if (state.colony.morale >= 10) return reject(state, "Morale is already at maximum.")
            val unspent = diceFor(active).filter { !it.spent }
            fernandaIndices = when {
                action.dieIndices.isNotEmpty() -> action.dieIndices.distinct()
                action.dieIndex >= 0 && action.secondDieIndex >= 0 -> listOf(action.dieIndex, action.secondDieIndex)
                else -> emptyList()
            }
            if (fernandaIndices.size != 2 || fernandaIndices.any { it !in unspent.indices }) {
                return reject(state, "Fernanda must spend exactly 2 unused action dice.")
            }
        }
        var chosenAbilityCardId: String? = null
        if (definition.abilityNeedsCard) {
            val cardId = action.itemId
            val needed = when (definition.abilityCardKind) {
                DowItemKind.MEDICINE -> "Medicine"
                DowItemKind.JUNK -> "Junk"
                else -> "item"
            }
            if (cardId.isNullOrBlank()) {
                return reject(state, "Choose a $needed card from your hand to use ${definition.name}'s ability.")
            }
            val card = DowContent.itemById(cardId)
            if (cardId !in active.hand || card == null) {
                return reject(state, "That card is not in your hand.")
            }
            if (!abilityCardEligible(definition, card)) {
                return reject(state, "${definition.name}'s ability needs a $needed card.")
            }
            chosenAbilityCardId = cardId
        }
        if (definition.abilityKind == DowAbilityKind.REROLL_DIE) {
            val unspent = diceFor(active).filter { !it.spent }
            when (definition.id) {
                "bernadette_wilson" -> {
                    if (!survivor.isLeader) return reject(state, "Bernadette must be your group leader to use this ability.")
                    val indices = when {
                        action.dieIndices.isNotEmpty() -> action.dieIndices
                        action.dieId != null -> listOfNotNull(unspent.indexOfFirst { it.id == action.dieId }.takeIf { it >= 0 })
                        action.dieIndex >= 0 -> listOf(action.dieIndex)
                        else -> emptyList()
                    }.distinct()
                    if (indices.isEmpty() || indices.size > 2 || indices.any { it !in unspent.indices }) {
                        return reject(state, "Choose one or two unused action dice to increase by 1.")
                    }
                    if (indices.none { unspent[it].rank < DowDiceSystem.maxRank(unspent[it].kindId) }) {
                        return reject(state, "Those dice are already at their maximum result.")
                    }
                }
                "brian_lee" -> {
                    val target = when {
                        action.dieId != null -> unspent.firstOrNull { it.id == action.dieId }
                        action.dieIndex in unspent.indices -> unspent[action.dieIndex]
                        else -> null
                    } ?: return reject(state, "Choose which unused action die to increase by 1.")
                    if (target.rank >= DowDiceSystem.maxRank(target.kindId)) {
                        return reject(state, "That die is already at its maximum result.")
                    }
                }
                else -> {
                    val explicitTarget = when {
                        action.dieId != null -> unspent.any { it.id == action.dieId }
                        action.dieIndex >= 0 -> action.dieIndex in unspent.indices
                        else -> false
                    }
                    if (!explicitTarget) return reject(state, "Choose which unused action die to reroll.")
                }
            }
        }
        if (definition.abilityKind == DowAbilityKind.REROLL_DICE) {
            val unspent = diceFor(active).filter { !it.spent }
            if (requestedRerollIndices(action).any { it !in unspent.indices }) {
                return reject(state, "Those action dice are not all unused.")
            }
            if (rerollTargetDieIds(action, unspent).isEmpty()) {
                return reject(state, "Choose one or more unused action dice to reroll.")
            }
        }
        var s = state
        val abilityRolls = mutableListOf<DowDiceRoll>()
        if (definition.id == "fernanda_suarez") {
            val current = s.playerById(active.id)!!
            val dice = diceFor(current)
            val unspent = dice.filter { !it.spent }
            val ids = fernandaIndices.mapNotNull { unspent.getOrNull(it)?.id }.toSet()
            val updated = dice.map { if (it.id in ids && !it.spent) it.copy(spent = true) else it }
            s = replacePlayer(s, withDice(current, updated))
        } else if (definition.abilityCost > 0) {
            val spent = takeDie(s, active.id, action.dieIndex, definition.abilityCost, action.dieId, autoPick = false)
                ?: return reject(state, "You need an action die of ${definition.abilityCost} or higher.")
            s = spent.first
        }
        var player = s.playerById(active.id)!!
        if (chosenAbilityCardId != null) {
            player = player.copy(hand = player.hand - chosenAbilityCardId)
            s = replacePlayer(s, player)
            s = addToWaste(s, chosenAbilityCardId, player.isExiled)
        }
        val locationId = survivor.locationId
        s = when (definition.abilityKind) {
            DowAbilityKind.FREE_BARRICADE -> if (locationId == DowBoard.COLONY_ID) placeColonyBarricade(s, action.entranceIndex)
                else s.locations[locationId]?.let { l ->
                    if (l.zombies + l.specialZombies + l.barricades < 3) {
                        s.copy(locations = s.locations + (locationId to l.copy(barricades = l.barricades + 1)))
                    } else s
                } ?: s
            DowAbilityKind.KILL_ZOMBIES -> {
                fun zombiesAt(st: DowGameState, locId: String): Int =
                    if (locId == DowBoard.COLONY_ID) st.colony.entranceZombies.sum()
                    else st.locations[locId]?.let { it.zombies + it.specialZombies } ?: 0
                when (definition.id) {
                    "edward_white" -> s = killZombiesAt(s, locationId, 3)
                    "bev_russell" -> s = killZombiesAt(s, DowBoard.COLONY_ID, 2)
                    "thomas_heart" -> s = killZombiesAt(s, DowBoard.COLONY_ID, 2)
                    "maria_lopez" -> s = killZombiesAt(s, DowBoard.SCHOOL, 1)
                    "rosa_rodriguez" -> {
                        val loc = s.locations[locationId]
                        if (loc != null && (loc.zombies + loc.specialZombies) > 0) {
                            s = killZombiesAt(s, locationId, 1)
                        } else if (loc != null && loc.bandits > 0) {
                            s = s.copy(locations = s.locations + (locationId to loc.copy(bandits = loc.bandits - 1)))
                            s = log(s, "${player.name} kills a bandit at ${DowBoard.nameFor(locationId, false)} with Rosa Rodriguez's ability.", "ABILITY", actorPlayerId = player.id)
                        }
                    }
                    "enforcer_the" -> {
                        s = killZombiesAt(s, locationId, 3)
                        s.locations[locationId]?.let { l ->
                            s = s.copy(locations = s.locations + (locationId to l.copy(noise = (l.noise + 2).coerceAtMost(MAX_LOCATION_NOISE))))
                        }
                    }
                    "lily_mae" -> {
                        s.locations[locationId]?.let { l ->
                            if (l.traps < 3) s = s.copy(locations = s.locations + (locationId to l.copy(traps = l.traps + 1)))
                        }
                    }
                    "rich_sommer" -> {
                        val roll = random.nextInt(1, 7)
                        abilityRolls += DowDiceRoll(label = "Ability Die", values = listOf(roll), dieKind = "d6", sides = 6, rank = roll)
                        s = log(s, "Rich Sommer rolls $roll for his ability.", "ABILITY", actorPlayerId = player.id)
                        if (roll >= 4) {
                            s = killZombiesAt(s, locationId, 3)
                        } else {
                            s = addWoundToSurvivor(s, player.id, survivor.instanceId, 1, random)
                            s = log(s, "Rich Sommer rolled $roll (3 or less) and takes 1 wound.", "ABILITY", actorPlayerId = player.id)
                        }
                    }
                    "kevin_jackson" -> {
                        fun hasTargetAt(st: DowGameState, locId: String): Boolean =
                            if (locId == DowBoard.COLONY_ID) st.colony.entranceZombies.sum() > 0
                            else st.locations[locId]?.let { it.zombies + it.specialZombies + it.bandits > 0 } ?: false
                        val targetLoc = action.locationId
                            ?.takeIf { it == DowBoard.COLONY_ID || s.locations[it] != null }
                            ?.takeIf { hasTargetAt(s, it) }
                            ?: locationId.takeIf { hasTargetAt(s, it) }
                            ?: (listOf(DowBoard.COLONY_ID) + s.locations.keys).firstOrNull { hasTargetAt(s, it) }
                            ?: locationId
                        if (targetLoc == DowBoard.COLONY_ID) {
                            s = killZombiesAt(s, DowBoard.COLONY_ID, 1)
                        } else {
                            val loc = s.locations[targetLoc]
                            when {
                                loc != null && loc.specialZombies > 0 ->
                                    s = s.copy(locations = s.locations + (targetLoc to loc.copy(specialZombies = loc.specialZombies - 1)))
                                loc != null && loc.zombies > 0 ->
                                    s = s.copy(locations = s.locations + (targetLoc to loc.copy(zombies = loc.zombies - 1)))
                                loc != null && loc.bandits > 0 ->
                                    s = s.copy(locations = s.locations + (targetLoc to loc.copy(bandits = loc.bandits - 1)))
                            }
                        }
                        s = log(s, "${player.name} snipes a target at ${DowBoard.nameFor(targetLoc, false)} with Kevin Jackson's ability.", "ABILITY", actorPlayerId = player.id)
                    }
                    "anita_wallace" -> {
                        val livingHere = s.allSurvivors().filter { !it.second.isDead && it.second.locationId == locationId }
                        val woundTarget = action.targetSurvivorId?.let { id ->
                            livingHere.firstOrNull { it.second.instanceId == id }
                        } ?: if (zombiesAt(s, locationId) <= 0) {
                            livingHere.firstOrNull { it.second.instanceId != survivor.instanceId } ?: livingHere.firstOrNull()
                        } else null
                        if (woundTarget != null) {
                            val (owner, target) = woundTarget
                            s = addWoundToSurvivor(s, owner.id, target.instanceId, 1, random)
                            s = log(s, "${player.name} uses Anita Wallace's ability to place 1 wound on ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "ABILITY", actorPlayerId = player.id)
                        } else {
                            s = killZombiesAt(s, locationId, 1)
                        }
                    }
                    "daniel_smith" -> {
                        val before = zombiesAt(s, locationId)
                        s = killZombiesAt(s, locationId, 2)
                        if (before > zombiesAt(s, locationId)) {
                            s = resolveExposureInto(
                                s, player.id, survivor.instanceId,
                                DowExposureCause.ATTACK_ZOMBIE, random, null, abilityRolls,
                            )
                        }
                    }
                    else -> s = killZombiesAt(s, locationId, definition.abilityValue)
                }
                s
            }
            DowAbilityKind.HEAL_WOUND -> {
                if (definition.id == "derek_yoshida") {
                    if (s.colony.food < 1) return reject(state, "Derek's remedy needs 1 food.")
                    val owner = s.playerById(active.id)!!
                    val target = action.targetSurvivorId?.let { id ->
                        owner.survivorById(id)?.takeIf { !it.isDead && it.totalWounds() > 0 }
                    } ?: owner.livingSurvivors().firstOrNull { it.totalWounds() > 0 }
                    if (target != null) {
                        s = removeOneWoundToken(s, owner.id, target.instanceId, action.optionIndex)
                        s = s.copy(colony = s.colony.copy(food = (s.colony.food - 1).coerceAtLeast(0)))
                        s = log(s, "${owner.name} spends 1 food for Derek Yoshida's care to heal ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "ABILITY", actorPlayerId = owner.id)
                    }
                } else if (definition.id == "gia_najjar") {
                    val targetEntry = action.targetSurvivorId?.let { id ->
                        s.allSurvivors().firstOrNull {
                            it.second.instanceId == id && !it.second.isDead &&
                                it.second.locationId == DowBoard.COLONY_ID && it.second.totalWounds() > 0
                        }
                    } ?: s.allSurvivors().firstOrNull {
                        !it.second.isDead && it.second.locationId == DowBoard.COLONY_ID && it.second.totalWounds() > 0
                    }
                    if (targetEntry != null) {
                        val (owner, target) = targetEntry
                        s = removeOneWoundToken(s, owner.id, target.instanceId, action.optionIndex)
                        s = log(s, "${player.name} uses Gia Najjar's ability to treat ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"} at the colony.", "ABILITY", actorPlayerId = player.id)
                    }
                } else if (definition.id == "olivia_brown") {
                    val targetEntry = action.targetSurvivorId?.let { id ->
                        s.allSurvivors().firstOrNull {
                            it.second.instanceId == id && !it.second.isDead &&
                                it.second.locationId == locationId && it.second.totalWounds() > 0
                        }
                    } ?: s.allSurvivors().firstOrNull {
                        !it.second.isDead && it.second.locationId == locationId && it.second.totalWounds() > 0
                    }
                    if (targetEntry != null) {
                        val (owner, target) = targetEntry
                        s = removeOneWoundToken(s, owner.id, target.instanceId, action.optionIndex)
                        s = log(s, "${player.name} uses Olivia Brown's ability to treat ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "ABILITY", actorPlayerId = player.id)
                    }
                } else {
                    val targetEntry = action.targetSurvivorId?.let { id ->
                        s.allSurvivors().firstOrNull {
                            it.second.instanceId == id && !it.second.isDead &&
                                it.second.locationId == locationId && it.second.totalWounds() > 0
                        }
                    } ?: s.allSurvivors().firstOrNull {
                        !it.second.isDead && it.second.locationId == locationId && it.second.totalWounds() > 0
                    }
                    if (targetEntry != null) {
                        val (owner, target) = targetEntry
                        s = removeOneWoundToken(s, owner.id, target.instanceId, action.optionIndex)
                    }
                }
                s
            }
            DowAbilityKind.REMOVE_DESPAIR -> {
                var next = s
                if (definition.id == "cole_winters") {
                    val targetEntry = action.targetSurvivorId?.let { targetId ->
                        next.allSurvivors().firstOrNull { it.second.instanceId == targetId && !it.second.isDead && it.second.locationId == locationId && it.second.totalWounds() > 0 }
                    } ?: next.allSurvivors().firstOrNull { it.second.locationId == locationId && !it.second.isDead && it.second.totalWounds() > 0 }
                        ?: (next.playerById(player.id)!! to survivor)
                    val (owner, target) = targetEntry
                    next = next.copy(
                        players = next.players.map { p ->
                            if (p.id != owner.id) p else p.copy(
                                survivors = p.survivors.map { sv ->
                                    if (sv.instanceId == target.instanceId) sv.copy(wounds = 0, frostbite = 0, despair = 0) else sv
                                },
                            )
                        },
                    )
                    next = log(next, "${player.name} uses Cole Winters' ability to clear all wound and despair tokens from ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "ABILITY", actorPlayerId = player.id)
                } else if (definition.id == "father_fitzpatrick") {
                    val targetEntry = action.targetSurvivorId?.let { targetId ->
                        next.allSurvivors().firstOrNull { it.second.instanceId == targetId && !it.second.isDead && it.second.locationId == locationId && it.second.despair > 0 }
                    } ?: next.allSurvivors().firstOrNull { it.second.locationId == locationId && !it.second.isDead && it.second.despair > 0 }
                    if (targetEntry != null) {
                        val (owner, target) = targetEntry
                        next = updateSurvivor(next, owner.id, target.instanceId) { it.copy(despair = (it.despair - 1).coerceAtLeast(0)) }
                        next = log(next, "${player.name} uses Father Fitzpatrick's ability to remove 1 despair from ${DowContent.survivorById(target.cardId)?.name ?: "a survivor"}.", "ABILITY", actorPlayerId = player.id)
                    }
                } else {
                    val target = player.survivorById(action.targetSurvivorId)
                        ?: player.survivors.firstOrNull { !it.isDead && it.despair > 0 }
                    if (target != null) next = updateSurvivor(next, player.id, target.instanceId) { it.copy(despair = (it.despair - 1).coerceAtLeast(0)) }
                }
                next
            }
            DowAbilityKind.ATTACK_NO_EXPOSURE -> if (definition.id == "ruckus_burley") killZombiesAt(s, locationId, 1) else s
            DowAbilityKind.GAIN_FOOD -> if (definition.id == "scott_wheeler") {
                val col = s.colony
                val bulletToFood = when (action.optionIndex) {
                    0 -> true
                    1 -> false
                    else -> col.bullets > 0
                }
                if (bulletToFood) {
                    if (col.bullets <= 0) return reject(state, "Scott Wheeler needs a bullet to exchange for food.")
                    s.copy(colony = col.copy(bullets = col.bullets - 1, food = col.food + 1))
                } else {
                    if (col.food <= 0) return reject(state, "Scott Wheeler needs food to exchange for a bullet.")
                    s.copy(colony = col.copy(food = col.food - 1, bullets = col.bullets + 1))
                }
            } else {
                s.copy(colony = s.colony.copy(food = s.colony.food + definition.abilityValue.coerceAtLeast(1)))
            }
            DowAbilityKind.GAIN_MORALE -> changeMorale(s, definition.abilityValue.coerceAtLeast(1), "${definition.name}'s hope")
            DowAbilityKind.SACRIFICE_MORALE -> {
                var now = s.playerById(player.id)!!
                val currentSurv = now.survivorById(survivor.instanceId)
                val wasLeader = currentSurv?.isLeader == true
                val equipped = currentSurv?.equippedItemIds.orEmpty()
                val nextSurvivors = now.survivors.map { if (it.instanceId == survivor.instanceId) it.copy(isDead = true, isLeader = false, equippedItemIds = emptyList()) else it }
                val nextLeader = if (wasLeader) nextSurvivors.firstOrNull { !it.isDead }?.instanceId else null
                val updatedSurvivors = if (nextLeader != null) nextSurvivors.map { if (it.instanceId == nextLeader) it.copy(isLeader = true) else it } else nextSurvivors
                now = now.copy(survivors = updatedSurvivors)
                if (equipped.isNotEmpty()) {
                    if (locationId == DowBoard.COLONY_ID) {
                        now = now.copy(hand = now.hand + equipped)
                    } else {
                        val loc = s.locations[locationId]
                        if (loc != null) s = s.copy(locations = s.locations + (locationId to loc.copy(itemDeck = loc.itemDeck + equipped)))
                    }
                }
                s = replacePlayer(s, now)
                s = changeMorale(s, 1, "A sacrifice")
                s = log(s, "Forest Plum is removed from the game to raise the colony's spirits.", "ABILITY", actorPlayerId = player.id)
                if (!s.isOver() && s.playerById(player.id)?.livingSurvivors().isNullOrEmpty()) {
                    if (s.settings.hasVariant(DowVariant.PLAYER_ELIMINATION)) {
                        s = replacePlayer(s, s.playerById(player.id)!!.copy(isEliminated = true, hand = emptyList()))
                        s = log(s, "${player.name} has no survivors left and is out of the game.", "ELIMINATION")
                        if (s.players.all { it.isEliminated }) {
                            s = finishGame(s, DowVictoryType.COLONY_COLLAPSED)
                        }
                    } else {
                        val replacement = drawSurvivor(s, random)
                        if (replacement != null) {
                            s = replacement.first
                            s = replacePlayer(
                                s,
                                s.playerById(player.id)!!.copy(
                                    hand = emptyList(),
                                    survivors = s.playerById(player.id)!!.survivors + replacement.second.copy(
                                        locationId = if (player.isLoneWolf) DowBoard.LONE_WOLF_DEN else DowBoard.COLONY_ID,
                                        isLeader = true,
                                    ),
                                ),
                            )
                            s = applySurvivorEnteredPlayHook(s, replacement.second)
                            s = log(s, "${player.name} finds a new survivor: ${DowContent.survivorById(replacement.second.cardId)?.name}.", "SURVIVOR")
                        } else {
                            s = replacePlayer(s, s.playerById(player.id)!!.copy(isEliminated = true))
                        }
                    }
                }
                s
            }
            DowAbilityKind.EXTRA_MOVE -> {
                if (definition.id == "rodney_smith" &&
                    (action.optionIndex == 1 || (action.optionIndex < 0 && !survivor.movedThisTurn))
                ) {
                    val locId = locationId
                    val zombiesHere = if (locId == DowBoard.COLONY_ID) s.colony.entranceZombies.sum()
                        else (s.locations[locId]?.zombies ?: 0) + (s.locations[locId]?.specialZombies ?: 0)
                    if (zombiesHere <= 0) return reject(state, "Rodney has no zombie at his location to apprehend.")
                    val spent = takeDie(s, active.id, -1, 1, null, autoPick = true)
                        ?: return reject(state, "Apprehending requires an unused action die.")
                    s = spent.first
                    if (locId == DowBoard.COLONY_ID) {
                        s = killZombiesAt(s, DowBoard.COLONY_ID, 1)
                    } else {
                        val loc = s.locations.getValue(locId)
                        s = if (loc.specialZombies > 0) s.copy(locations = s.locations + (locId to loc.copy(specialZombies = loc.specialZombies - 1)))
                            else s.copy(locations = s.locations + (locId to loc.copy(zombies = (loc.zombies - 1).coerceAtLeast(0))))
                    }
                    s = log(s, "${player.name} apprehends a zombie at ${DowBoard.nameFor(locId, false)}, removing it from the game, and rolls exposure twice.", "ABILITY", actorPlayerId = player.id)
                    repeat(2) {
                        val current = s.playerById(player.id)?.survivorById(survivor.instanceId)
                        if (current != null && !current.isDead && s.pendingBite == null && !s.isOver()) {
                            s = resolveExposureInto(s, player.id, survivor.instanceId, DowExposureCause.ATTACK_ZOMBIE, random, null, abilityRolls)
                        }
                    }
                    s
                } else {
                    updateSurvivor(s, player.id, survivor.instanceId) { it.copy(movedThisTurn = false) }
                }
            }
            DowAbilityKind.REROLL_DIE -> {
                val dice = diceFor(player)
                val unspent = dice.filter { !it.spent }
                if (definition.id == "bernadette_wilson" || definition.id == "brian_lee") {
                    val chosenIndices: List<Int> = if (definition.id == "bernadette_wilson") {
                        when {
                            action.dieIndices.isNotEmpty() -> action.dieIndices
                            action.dieId != null -> listOf(unspent.indexOfFirst { it.id == action.dieId }).filter { it >= 0 }
                            action.dieIndex >= 0 -> listOf(action.dieIndex)
                            else -> emptyList()
                        }.distinct()
                    } else {
                        listOfNotNull(
                            if (action.dieId != null) unspent.indexOfFirst { it.id == action.dieId }.takeIf { it >= 0 }
                            else if (action.dieIndex >= 0) action.dieIndex
                            else null,
                        )
                    }
                    val increased = dice.map { old ->
                        val idx = unspent.indexOfFirst { it.id == old.id }
                        if (idx >= 0 && idx in chosenIndices) {
                            val kind = DowDiceSystem.kind(old.kindId)
                            val nextRank = (old.rank + 1).coerceAtMost(DowDiceSystem.maxRank(old.kindId))
                            val face = kind.faces.firstOrNull { it.rank == nextRank }
                            old.copy(rank = nextRank, faceId = face?.id ?: old.faceId)
                        } else old
                    }
                    s = log(s, "${player.name} increases ${chosenIndices.size} action die result(s) by 1.", "ABILITY")
                    replacePlayer(s, withDice(player, increased))
                } else {
                    val chosen = when {
                        action.dieId != null -> unspent.firstOrNull { it.id == action.dieId }
                        action.dieIndex in unspent.indices -> unspent[action.dieIndex]
                        else -> null
                    }
                    val idx = if (chosen == null) -1 else dice.indexOfFirst { it.id == chosen.id }
                    if (idx < 0) {
                        s
                    } else {
                        val old = dice[idx]
                        val kindId = old.kindId
                        val kind = DowDiceSystem.kind(kindId)
                        val face = kind.faces[random.nextInt(kind.faces.size)]
                        val rerolled = dice.toMutableList().also {
                            it[idx] = old.copy(faceId = face.id, rank = face.rank)
                        }
                        replacePlayer(s, withDice(player, rerolled))
                    }
                }
            }
            DowAbilityKind.REROLL_DICE -> {
                val dice = diceFor(player)
                val unspent = dice.filter { !it.spent }
                val targets = rerollTargetDieIds(action, unspent)
                if (targets.isEmpty()) {
                    s
                } else {
                    val rerolled = dice.map { old ->
                        if (old.id in targets) {
                            val kind = DowDiceSystem.kind(old.kindId)
                            val face = kind.faces[random.nextInt(kind.faces.size)]
                            old.copy(faceId = face.id, rank = face.rank)
                        } else {
                            old
                        }
                    }
                    s = log(s, "${player.name} rerolls ${targets.size} action dice.", "ABILITY")
                    replacePlayer(s, withDice(player, rerolled))
                }
            }
            DowAbilityKind.DRAW_ITEM -> when (definition.id) {
                "sophie_robinson" -> {
                    val candidate = action.locationId
                        ?.takeIf { it != DowBoard.COLONY_ID && s.locations[it]?.itemDeck?.isNotEmpty() == true }
                        ?: locationId.takeIf { it != DowBoard.COLONY_ID && s.locations[it]?.itemDeck?.isNotEmpty() == true }
                        ?: s.locations.entries.firstOrNull { it.value.itemDeck.isNotEmpty() }?.key
                    if (candidate == null) {
                        s
                    } else {
                        val topId = s.locations.getValue(candidate).itemDeck.first()
                        val topName = DowContent.itemById(topId)?.name ?: topId
                        var next = log(
                            s,
                            "${player.name} uses Sophie Robinson's ability to look at the top card of ${DowBoard.nameFor(candidate, false)}. It stays on top.",
                            "ABILITY",
                            actorPlayerId = player.id,
                        )
                        next = log(
                            next,
                            "Sophie Robinson saw $topName on top of ${DowBoard.nameFor(candidate, false)} (card left in place).",
                            "ABILITY",
                            privateToPlayerId = player.id,
                            actorPlayerId = player.id,
                        )
                        next
                    }
                }
                "emma_han" -> {
                    val loc = s.locations[locationId]
                    if (loc == null || locationId == DowBoard.COLONY_ID || loc.itemDeck.isEmpty()) {
                        s
                    } else {
                        val revealed = loc.itemDeck.take(4)
                        val rest = loc.itemDeck.drop(4)
                        val bookId = revealed.firstOrNull { isBookCard(DowContent.itemById(it)) }
                        val returned = if (bookId != null) revealed - bookId else revealed
                        val shuffled = (returned + rest).shuffled(random)
                        var next = s.copy(locations = s.locations + (locationId to loc.copy(itemDeck = shuffled)))
                        val names = revealed.joinToString(", ") { DowContent.itemById(it)?.name ?: it }
                        next = log(next, "${player.name} uses Emma Han's ability to reveal the top ${revealed.size} card(s) at ${DowBoard.nameFor(locationId, false)}: $names.", "ABILITY", actorPlayerId = player.id)
                        if (bookId != null) {
                            val now = next.playerById(player.id)!!
                            next = replacePlayer(next, now.copy(hand = now.hand + bookId, stats = now.stats.copy(itemsFound = now.stats.itemsFound + 1)))
                            next = log(next, "Emma Han keeps ${DowContent.itemById(bookId)?.name ?: bookId}; the other revealed cards are shuffled back.", "ABILITY", actorPlayerId = player.id)
                        } else {
                            next = log(next, "No book card was revealed; all cards are shuffled back into the deck.", "ABILITY", actorPlayerId = player.id)
                        }
                        next
                    }
                }
                "gabriel_diaz" -> {
                    val loc = s.locations[locationId]
                    if (loc == null || locationId == DowBoard.COLONY_ID || loc.itemDeck.isEmpty()) {
                        s
                    } else {
                        val revealed = loc.itemDeck.take(4)
                        val rest = loc.itemDeck.drop(4)
                        val outsiderId = revealed.firstOrNull { isOutsiderCard(DowContent.itemById(it)) }
                        val returned = if (outsiderId != null) revealed - outsiderId else revealed
                        val shuffled = (returned + rest).shuffled(random)
                        var next = s.copy(locations = s.locations + (locationId to loc.copy(itemDeck = shuffled)))
                        val names = revealed.joinToString(", ") { DowContent.itemById(it)?.name ?: it }
                        next = log(next, "${player.name} uses Gabriel Diaz's ability to reveal the top ${revealed.size} card(s) at ${DowBoard.nameFor(locationId, false)}: $names.", "ABILITY", actorPlayerId = player.id)
                        if (outsiderId != null) {
                            val now = next.playerById(player.id)!!
                            next = replacePlayer(next, now.copy(hand = now.hand + outsiderId, stats = now.stats.copy(itemsFound = now.stats.itemsFound + 1)))
                            next = log(next, "Gabriel Diaz takes ${DowContent.itemById(outsiderId)?.name ?: outsiderId}; the other cards are shuffled back.", "ABILITY", actorPlayerId = player.id)
                        } else {
                            next = log(next, "No outsider card was revealed; all cards are shuffled back into the deck.", "ABILITY", actorPlayerId = player.id)
                        }
                        next
                    }
                }
                "alfonso_ortega" -> {
                    val owner = s.playerById(player.id)!!
                    val targetSurv = action.targetSurvivorId?.let { id ->
                        owner.survivorById(id)?.takeIf { !it.isDead && it.locationId == DowBoard.COLONY_ID }
                    } ?: owner.livingSurvivors().firstOrNull { it.locationId == DowBoard.COLONY_ID }
                    val candidateLocations = s.locations.keys.filter { it != DowBoard.COLONY_ID && s.locations.getValue(it).itemDeck.isNotEmpty() }
                    val targetLoc = action.locationId?.takeIf { it in candidateLocations }
                        ?: candidateLocations.firstOrNull { loc ->
                            s.locations.getValue(loc).itemDeck.any { id ->
                                val item = DowContent.itemById(id)
                                item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
                            }
                        } ?: candidateLocations.firstOrNull()
                    if (targetSurv == null || targetLoc == null || s.colony.food < 2) {
                        s
                    } else {
                        var next = s.copy(colony = s.colony.copy(food = s.colony.food - 2))
                        val loc = next.locations.getValue(targetLoc)
                        val deck = loc.itemDeck.toMutableList()
                        val weaponIndex = deck.indexOfFirst { id ->
                            val item = DowContent.itemById(id)
                            item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
                        }
                        if (weaponIndex >= 0) {
                            val weaponId = deck.removeAt(weaponIndex)
                            next = next.copy(locations = next.locations + (targetLoc to loc.copy(itemDeck = deck)))
                            next = updateSurvivor(next, owner.id, targetSurv.instanceId) {
                                it.copy(equippedItemIds = it.equippedItemIds + weaponId)
                            }
                            next = log(next, "${owner.name} spends 2 food and Alfonso Ortega finds ${DowContent.itemById(weaponId)?.name ?: weaponId} in ${DowBoard.nameFor(targetLoc, false)}, equipping it to ${DowContent.survivorById(targetSurv.cardId)?.name ?: "a colony survivor"}.", "ABILITY", actorPlayerId = owner.id)
                        } else {
                            next = log(next, "${owner.name} spends 2 food; Alfonso Ortega searches ${DowBoard.nameFor(targetLoc, false)} but finds no weapon.", "ABILITY", actorPlayerId = owner.id)
                        }
                        next
                    }
                }
                else -> if (locationId != DowBoard.COLONY_ID) drawItemIntoHand(s, player.id, locationId) else s
            }
            DowAbilityKind.CRISIS_STUDY -> when (definition.id) {
                "meryl_wolfe" -> {
                    val flat = s.crisisContributions.flatMap { it.itemIds }
                    if (flat.isEmpty()) {
                        s
                    } else {
                        val shuffled = flat.shuffled(random)
                        val names = shuffled.joinToString(", ") { DowContent.itemById(it)?.name ?: it }
                        var next = log(s, "${player.name} uses Meryl Wolfe's ability to shuffle and inspect crisis contributions: $names.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                        val chosen = action.itemId?.takeIf { it in shuffled } ?: shuffled.first()
                        var removed = false
                        val updatedContribs = next.crisisContributions.mapNotNull { contribution ->
                            if (!removed && chosen in contribution.itemIds) {
                                removed = true
                                val left = contribution.itemIds.toMutableList().also { it.remove(chosen) }
                                if (left.isEmpty()) null else contribution.copy(itemIds = left)
                            } else contribution
                        }
                        next = next.copy(crisisContributions = updatedContribs)
                        val now = next.playerById(player.id)!!
                        next = replacePlayer(next, now.copy(hand = now.hand + chosen, stats = now.stats.copy(itemsFound = now.stats.itemsFound + 1)))
                        val chosenName = DowContent.itemById(chosen)?.name ?: chosen
                        next = log(next, "${player.name} takes a card from the crisis contributions into hand with Meryl Wolfe's ability.", "ABILITY", actorPlayerId = player.id)
                        next = log(next, "${player.name} takes $chosenName from the crisis contributions into hand.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                        next
                    }
                }
                "talia_jones" -> {
                    val top = s.crisisDeck.take(definition.abilityValue.coerceAtLeast(1))
                    if (top.isEmpty()) {
                        s
                    } else {
                        val reordered = if (action.optionIndex == 1 && top.size >= 2) top.reversed() else top
                        var next = if (reordered != top) s.copy(crisisDeck = reordered + s.crisisDeck.drop(top.size)) else s
                        val names = reordered.mapNotNull { DowContent.crisisById(it)?.titleEn ?: it }.joinToString(", ")
                        next = log(next, "${player.name} uses Talia Jones' ability to look at the top ${top.size} card(s) of the Crisis deck: $names.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                        if (reordered != top) {
                            next = log(next, "Talia Jones reorders the top Crisis cards.", "ABILITY", actorPlayerId = player.id)
                        }
                        val now = next.playerById(player.id)!!
                        next = replacePlayer(next, now.copy(privateIntel = now.privateIntel + reordered))
                        next
                    }
                }
                else -> {
                    val intel = s.crisisDeck.take(definition.abilityValue).filter { DowContent.crisisById(it) != null }
                    if (intel.isEmpty()) {
                        s
                    } else {
                        s = log(s, "${player.name} looks at the top ${intel.size} card(s) of the Crisis deck.", "ABILITY")
                        replacePlayer(
                            s,
                            s.playerById(player.id)!!.copy(privateIntel = s.playerById(player.id)!!.privateIntel + intel),
                        )
                    }
                }
            }
            DowAbilityKind.REMOVE_NOISE -> if (definition.id == "elijah_jordan") {
                val source = s.locations[locationId]
                if (source == null || source.noise <= 0 || locationId == DowBoard.COLONY_ID) {
                    s
                } else {
                    val noiseCount = source.noise
                    val targetLoc = action.locationId
                        ?.takeIf { it != locationId && it != DowBoard.COLONY_ID && s.locations[it]?.let { loc -> loc.noise + noiseCount <= MAX_LOCATION_NOISE } == true }
                        ?: s.locations.keys.firstOrNull { key ->
                            key != locationId && key != DowBoard.COLONY_ID &&
                                s.locations.getValue(key).noise + noiseCount <= MAX_LOCATION_NOISE
                        }
                    if (targetLoc == null) {
                        s
                    } else {
                        val dest = s.locations.getValue(targetLoc)
                        s = s.copy(
                            locations = s.locations + (locationId to source.copy(noise = 0)) +
                                (targetLoc to dest.copy(noise = dest.noise + noiseCount)),
                        )
                        log(s, "${player.name} uses Elijah Jordan's ability to move $noiseCount noise token(s) from ${DowBoard.nameFor(locationId, false)} to ${DowBoard.nameFor(targetLoc, false)}.", "ABILITY", actorPlayerId = player.id)
                    }
                }
            } else if (locationId != DowBoard.COLONY_ID) {
                s.locations[locationId]?.let { l ->
                    s.copy(locations = s.locations + (locationId to l.copy(noise = (l.noise - definition.abilityValue).coerceAtLeast(0))))
                } ?: s
            } else s
            DowAbilityKind.CLEAN_WASTE_BONUS -> {
                val count = if (definition.abilityValue > 1) definition.abilityValue else 5
                s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(count)))
            }
            DowAbilityKind.IMPROVEMENT -> advanceFirstImprovement(s)
            DowAbilityKind.INSPECT_HAND -> if (definition.id == "annaleigh_chan") {
                val others = s.players.filter { it.id != active.id && !it.isEliminated && it.hand.isNotEmpty() }
                if (others.isEmpty()) {
                    s
                } else {
                    var next = s
                    others.forEach { target ->
                        val cardId = target.hand.randomOrNull(random)
                        if (cardId != null) {
                            val name = DowContent.itemById(cardId)?.name ?: cardId
                            next = log(next, "Annaleigh Chan randomly checks ${target.name}'s hand and sees $name.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                        }
                    }
                    log(next, "${player.name} uses Annaleigh Chan's ability to check the other hands.", "ABILITY", actorPlayerId = player.id)
                }
            } else {
                val eligible = s.players.filter { target ->
                    target.id != active.id && !target.isEliminated && target.hand.isNotEmpty() &&
                        target.livingSurvivors().any { it.locationId == locationId }
                }
                val target = action.targetPlayerId?.let { id -> eligible.firstOrNull { it.id == id } } ?: eligible.firstOrNull()
                if (target == null) {
                    s
                } else {
                    val names = target.hand.joinToString(", ") { DowContent.itemById(it)?.name ?: it }
                    log(s, "Jamie Gilmour looks at ${target.name}'s hand: $names.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                }
            }
            DowAbilityKind.STEAL_CARD -> {
                val eligible = s.players.filter { it.id != active.id && !it.isEliminated && !it.isExiled && it.hand.isNotEmpty() }
                val target = action.targetPlayerId?.let { id -> eligible.firstOrNull { it.id == id } }
                    ?: if (definition.id == "gray_beard") eligible.randomOrNull(random) else eligible.firstOrNull()
                if (target == null) {
                    s
                } else {
                    val victim = s.playerById(target.id)!!
                    if (definition.id == "charlotte_ross") {
                        val handNames = victim.hand.joinToString(", ") { DowContent.itemById(it)?.name ?: it }
                        s = log(s, "Charlotte Ross looks at ${victim.name}'s hand: $handNames.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                    }
                    val chosenId = if (definition.id == "charlotte_ross") {
                        action.itemId?.takeIf { it in victim.hand } ?: victim.hand.firstOrNull()
                    } else {
                        victim.hand.randomOrNull(random)
                    }
                    if (chosenId == null) {
                        s
                    } else {
                        val victimAfter = victim.copy(hand = victim.hand - chosenId)
                        var next = replacePlayer(s, victimAfter)
                        val taker = next.playerById(player.id)!!
                        next = replacePlayer(next, taker.copy(hand = taker.hand + chosenId, stats = taker.stats.copy(itemsFound = taker.stats.itemsFound + 1)))
                        val stolenName = DowContent.itemById(chosenId)?.name ?: chosenId
                        next = log(next, "${player.name} takes a card from ${victim.name}'s hand with ${definition.name}'s ability.", "ABILITY", actorPlayerId = player.id)
                        next = log(next, "${player.name} takes $stolenName from ${victim.name}'s hand with ${definition.name}'s ability.", "ABILITY", privateToPlayerId = player.id, actorPlayerId = player.id)
                        if (victim.id != player.id) {
                            next = log(next, "${player.name} took $stolenName from your hand with ${definition.name}'s ability.", "ABILITY", privateToPlayerId = victim.id, actorPlayerId = player.id)
                        }
                        next
                    }
                }
            }
            DowAbilityKind.MOVE_ZOMBIES -> {
                val sourceId = action.locationId
                    ?.takeIf { it != DowBoard.COLONY_ID && (s.locations[it]?.zombies ?: 0) > 0 }
                    ?: s.locations.entries.firstOrNull { it.key != DowBoard.COLONY_ID && it.value.zombies > 0 }?.key
                if (sourceId == null) {
                    s
                } else {
                    fun destHasSpace(state: DowGameState, locId: String, moving: Int): Boolean {
                        if (locId == DowBoard.COLONY_ID || locId == sourceId) return false
                        val loc = state.locations[locId] ?: return false
                        if (destinationIsFull(state, locId)) return false
                        return loc.zombies + loc.specialZombies + loc.barricades + moving <= 3
                    }
                    val maxMove = action.amount.takeIf { it in 1..2 } ?: 2
                    val requestedDest = action.destinationId?.takeIf { it != DowBoard.COLONY_ID && it != sourceId && s.locations[it] != null }
                    val destId = requestedDest?.takeIf { destHasSpace(s, it, 1) }
                        ?: s.locations.keys.firstOrNull { destHasSpace(s, it, 1) }
                    if (destId == null) {
                        return reject(state, "Hawk Wheeler needs another non-colony location with entrance and survivor room.")
                    } else {
                        val source = s.locations.getValue(sourceId)
                        val dest = s.locations.getValue(destId)
                        val room = (3 - (dest.zombies + dest.specialZombies + dest.barricades)).coerceAtLeast(0)
                        val moved = min(maxMove, min(source.zombies, room))
                        if (moved <= 0) {
                            return reject(state, "Hawk Wheeler needs at least 1 zombie and 1 empty destination entrance space.")
                        } else {
                            var next = s.copy(
                                locations = s.locations +
                                    (sourceId to source.copy(zombies = source.zombies - moved)) +
                                    (destId to dest.copy(zombies = dest.zombies + moved)),
                            )
                            next = updateSurvivor(next, player.id, survivor.instanceId) {
                                it.copy(locationId = destId, movedThisTurn = true)
                            }
                            next = log(next, "${player.name} uses Hawk Wheeler's ability to move $moved zombie(s) from ${DowBoard.nameFor(sourceId, false)} to ${DowBoard.nameFor(destId, false)}, then Hawk rides there.", "ABILITY", actorPlayerId = player.id)
                            next = resolveExposureInto(next, player.id, survivor.instanceId, DowExposureCause.MOVE, random, null, abilityRolls)
                            next
                        }
                    }
                }
            }
            DowAbilityKind.GIFT_EXCHANGE -> {
                val owner = s.playerById(player.id)!!
                val junkId = action.itemId?.takeIf { it in owner.hand && DowContent.itemById(it)?.kind == DowItemKind.JUNK }
                    ?: owner.hand.firstOrNull { DowContent.itemById(it)?.kind == DowItemKind.JUNK }
                val eligible = s.players.filter { target ->
                    target.id != owner.id && !target.isEliminated && !target.isExiled &&
                        target.livingSurvivors().any { it.equippedItemIds.isNotEmpty() }
                }
                val target = action.targetPlayerId?.let { id -> eligible.firstOrNull { it.id == id } } ?: eligible.firstOrNull()
                if (junkId == null || target == null) {
                    s
                } else {
                    val holder = target.livingSurvivors().firstOrNull { it.equippedItemIds.isNotEmpty() }!!
                    val itemId = holder.equippedItemIds.first()
                    var next = replacePlayer(s, owner.copy(hand = owner.hand - junkId))
                    val targetNow = next.playerById(target.id)!!
                    next = replacePlayer(next, targetNow.copy(hand = targetNow.hand + junkId))
                    next = updateSurvivor(next, target.id, holder.instanceId) { it.copy(equippedItemIds = it.equippedItemIds - itemId) }
                    next = updateSurvivor(next, owner.id, survivor.instanceId) { it.copy(equippedItemIds = it.equippedItemIds + itemId) }
                    log(next, "${owner.name} gives Junk to ${target.name} and Roberta Plum takes ${DowContent.itemById(itemId)?.name ?: itemId} in the gift exchange.", "ABILITY", actorPlayerId = owner.id)
                }
            }
            DowAbilityKind.FLAVOR, DowAbilityKind.MOVE_NO_EXPOSURE,
            DowAbilityKind.BITE_TO_WOUND, DowAbilityKind.BITE_SPREAD_IMMUNE, DowAbilityKind.BITE_SPREAD_IGNORED,
            DowAbilityKind.EXPOSURE_FACE_OVERRIDE, DowAbilityKind.SEARCH_EXTRA,
            DowAbilityKind.INFLUENCE_BONUS, DowAbilityKind.FOOD_UPKEEP, DowAbilityKind.PROTECT_AT_LOCATION,
            DowAbilityKind.BANDIT_HUNTER, DowAbilityKind.RAXXON_SPECIALIST, DowAbilityKind.FROSTBITE_TO_WOUND,
            DowAbilityKind.NONE -> s
        }
        val actorAfter = s.playerById(player.id) ?: return reject(s, "The acting player is gone.")
        val marksRound = definition.abilityOncePerRound
        val marksGame = definition.id == "fernanda_suarez"
        s = updateSurvivor(s, actorAfter.id, survivor.instanceId) {
            it.copy(
                abilityUsedThisRound = it.abilityUsedThisRound || marksRound,
                abilityUsedThisGame = it.abilityUsedThisGame || marksGame,
            )
        }
        s = replacePlayer(s, s.playerById(actorAfter.id)!!.let { it.copy(stats = it.stats.copy(abilitiesUsed = it.stats.abilitiesUsed + 1)) })
        s = log(s, "${actorAfter.name} uses ${definition.name}'s ability.", "ABILITY", actorPlayerId = actorAfter.id)
        return DowActionOutcome(
            state = s,
            rolls = abilityRolls,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(4),
        )
    }

    private fun handleHandOff(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        val from = active.survivorById(action.survivorId) ?: return reject(state, "Choose the survivor handing off the item.")
        if (from.isDead) return reject(state, "A dead survivor cannot hand off gear.")
        // Hand-offs are not limited to one player's own standees: any survivor at the same
        // location may receive the card, including another player's survivor.
        val receiverOwner = state.players.firstOrNull { player ->
            player.survivors.any { it.instanceId == action.targetSurvivorId }
        } ?: return reject(state, "Choose a survivor receiving the item.")
        val to = receiverOwner.survivorById(action.targetSurvivorId)
            ?: return reject(state, "Choose a survivor receiving the item.")
        if (to.isDead) return reject(state, "A dead survivor cannot receive gear.")
        if (from.instanceId == to.instanceId) return reject(state, "Choose a different survivor.")
        if (from.locationId != to.locationId) return reject(state, "Both survivors must share a location.")
        val itemId = action.itemId ?: return reject(state, "Choose an equipped item.")
        if (itemId !in from.equippedItemIds) return reject(state, "That item is not equipped on the first survivor.")
        var s = replacePlayer(
            state,
            state.playerById(active.id)!!.copy(
                survivors = state.playerById(active.id)!!.survivors.map {
                    if (it.instanceId == from.instanceId) {
                        it.copy(equippedItemIds = it.equippedItemIds - itemId)
                    } else {
                        it
                    }
                },
            ),
        )
        val receiver = s.playerById(receiverOwner.id)!!
        s = replacePlayer(
            s,
            receiver.copy(
                survivors = receiver.survivors.map {
                    if (it.instanceId == to.instanceId) {
                        it.copy(equippedItemIds = it.equippedItemIds + itemId)
                    } else {
                        it
                    }
                },
            ),
        )
        val itemName = DowContent.itemById(itemId)?.name ?: "an item"
        val ownerSuffix = if (receiverOwner.id == active.id) "" else " (${receiverOwner.name})"
        s = log(
            s,
            "${active.name} hands off $itemName to ${state.survivorCard(to.cardId)?.name ?: "a survivor"}$ownerSuffix.",
            "CARD",
        )
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleRequestCard(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (active.requestedThisTurn) return reject(state, "You have already requested a card this turn.")
        if (state.pendingCardRequest != null) return reject(state, "Another card request is still waiting for an answer.")
        val target = state.playerById(action.targetPlayerId) ?: return reject(state, "Choose a player to ask.")
        if (target.id == active.id) return reject(state, "You cannot request a card from yourself.")
        if (target.isEliminated) return reject(state, "That player is out of the game.")
        val requesterSurvivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your living survivors.")
        val targetHasSurvivor = target.livingSurvivors().any { it.locationId == requesterSurvivor.locationId }
        if (!targetHasSurvivor) {
            return reject(state, "That player has no survivor at ${DowBoard.nameFor(requesterSurvivor.locationId, false)}.")
        }
        val targetHasCards = target.hand.isNotEmpty() ||
            target.livingSurvivors().any { it.equippedItemIds.isNotEmpty() }
        if (!targetHasCards) return reject(state, "${target.name} has no cards to give.")

        var s = replacePlayer(state, active.copy(requestedThisTurn = true))
        val request = DowPendingCardRequest(
            requesterId = active.id,
            requesterSurvivorId = requesterSurvivor.instanceId,
            targetPlayerId = target.id,
            locationId = requesterSurvivor.locationId,
        )
        s = log(s, "${active.name} asks ${target.name} for a card.", "CARD")
        // A bot answers immediately, so solo/pass-and-play never waits on a computer seat.
        if (target.isBot) {
            val gift = botCardGift(s, target)
            return if (gift == null) {
                s = log(s, "${target.name} declines.", "CARD")
                DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
            } else {
                val requestRolls = mutableListOf<DowDiceRoll>()
                val resolved = giveRequestedCard(s, request, gift, null, random, requestRolls)
                DowActionOutcome(
                    state = resolved,
                    rolls = requestRolls,
                    gameEnded = resolved.isOver(),
                    newLogEntries = resolved.log.takeLast(3),
                )
            }
        }
        s = s.copy(pendingCardRequest = request)
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleRespondCardRequest(state: DowGameState, action: DowAction, random: Random): DowActionOutcome {
        val request = state.pendingCardRequest ?: return reject(state, "No card request is waiting.")
        if (action.senderId != request.targetPlayerId) {
            return reject(state, "Only ${state.playerById(request.targetPlayerId)?.name ?: "the asked player"} can answer this request.")
        }
        val target = state.playerById(request.targetPlayerId)
            ?: return reject(state.copy(pendingCardRequest = null), "The asked player left the game.")
        val requester = state.playerById(request.requesterId)
            ?: return reject(state.copy(pendingCardRequest = null), "The requesting player left the game.")
        val stillTogether = target.livingSurvivors().any { it.locationId == request.locationId } &&
            requester.livingSurvivors().any { it.locationId == request.locationId }
        if (!stillTogether) {
            val cleared = state.copy(pendingCardRequest = null)
            return reject(cleared, "The survivors no longer share a location; the request is cancelled.")
        }
        val itemId = action.itemId
        if (itemId.isNullOrBlank()) {
            var s = state.copy(pendingCardRequest = null)
            s = log(s, "${target.name} declines ${requester.name}'s request.", "CARD")
            return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
        }
        val fromSurvivorId = action.survivorId?.takeIf { it.isNotBlank() }
        if (fromSurvivorId != null) {
            val chosenHolder = target.livingSurvivors().firstOrNull {
                it.instanceId == fromSurvivorId && itemId in it.equippedItemIds
            }
            if (chosenHolder == null) {
                return reject(state, "That equipped card is no longer on the selected survivor.")
            }
        } else {
            val inHand = itemId in target.hand
            val holder = target.livingSurvivors().firstOrNull { itemId in it.equippedItemIds }
            if (!inHand && holder == null) return reject(state, "That card is not in ${target.name}'s hand or gear.")
        }
        val requestRolls = mutableListOf<DowDiceRoll>()
        val resolved = giveRequestedCard(state, request, itemId, fromSurvivorId, random, requestRolls)
        return DowActionOutcome(
            state = resolved,
            rolls = requestRolls,
            gameEnded = resolved.isOver(),
            newLogEntries = resolved.log.takeLast(4),
        )
    }

    private fun isRaxxonDrawItem(state: DowGameState, item: DowItemDef): Boolean =
        item.playEffect == DowPlayEffect.DRAW_ITEM &&
            item.deck.equals(DowBoard.RAXXON, ignoreCase = true) &&
            DowBoard.RAXXON in state.locations

    private fun isRaxxonPillItem(item: DowItemDef): Boolean =
        item.id == "raxxon_pill" || item.id.startsWith("raxxon_pill_")

    /**
     * Rulebook Request: the given card is revealed and IMMEDIATELY played by the requester
     * (equip cards attach to a requester survivor; playable cards resolve their effect and go to
     * the waste pile). It never enters the requester's hand and cannot be added to the crisis.
     */
    private fun giveRequestedCard(
        state: DowGameState,
        request: DowPendingCardRequest,
        itemId: String,
        fromSurvivorId: String? = null,
        random: Random = Random(0),
        rolls: MutableList<DowDiceRoll> = mutableListOf(),
    ): DowGameState {
        val target = state.playerById(request.targetPlayerId) ?: return state.copy(pendingCardRequest = null)
        val requester = state.playerById(request.requesterId) ?: return state.copy(pendingCardRequest = null)
        val item = DowContent.itemById(itemId)
        val itemName = item?.name ?: itemId
        val updatedTarget = if (fromSurvivorId == null && itemId in target.hand) {
            target.copy(hand = target.hand - itemId)
        } else {
            val holderId = fromSurvivorId
                ?: target.livingSurvivors().firstOrNull { itemId in it.equippedItemIds }?.instanceId
            target.copy(
                survivors = target.survivors.map { survivor ->
                    if (survivor.instanceId == holderId && itemId in survivor.equippedItemIds) {
                        survivor.copy(equippedItemIds = survivor.equippedItemIds - itemId)
                    } else {
                        survivor
                    }
                },
            )
        }
        var s = replacePlayer(state, updatedTarget)
        var req = s.playerById(requester.id) ?: requester
        val actor = req.survivorById(request.requesterSurvivorId)?.takeIf { !it.isDead && it.locationId == request.locationId }
            ?: req.livingSurvivors().firstOrNull { it.locationId == request.locationId }
            ?: req.survivorById(request.requesterSurvivorId)?.takeIf { !it.isDead }
            ?: req.livingSurvivors().firstOrNull()
        val actorName = actor?.let { DowContent.survivorById(it.cardId)?.name } ?: "a survivor"
        s = s.copy(pendingCardRequest = null)
        if (item == null) {
            return log(s, "${target.name} gives $itemName to ${requester.name}; the card is revealed and discarded.", "CARD")
        }
        s = replacePlayer(s, req.copy(stats = req.stats.copy(itemsPlayed = req.stats.itemsPlayed + 1)))
        s = s.copy(itemsPlayedTotal = s.itemsPlayedTotal + 1)
        if (item.equippable && actor != null) {
            req = s.playerById(requester.id) ?: req
            s = replacePlayer(
                s,
                req.copy(
                    survivors = req.survivors.map { sv ->
                        if (sv.instanceId == actor.instanceId) sv.copy(equippedItemIds = sv.equippedItemIds + itemId) else sv
                    },
                ),
            )
            return log(s, "${target.name} gives $itemName to ${requester.name} — revealed and immediately equipped to $actorName.", "CARD")
        }
        // Non-equip cards resolve immediately as if played by the requester. Fuel cards cannot be
        // banked: they are played now (to waste) instead of entering the hand.
        req = s.playerById(requester.id) ?: req
        val effectiveLocationId = if (isRaxxonDrawItem(s, item)) DowBoard.RAXXON else request.locationId
        if (item.playEffect != DowPlayEffect.NONE && item.playEffect != DowPlayEffect.FUEL_MOVE && item.playEffect != DowPlayEffect.ATTACK_BONUS) {
            s = applyItemEffect(
                s,
                req,
                item,
                DowAction(
                    senderId = requester.id,
                    actionType = DowActionTypes.PLAY_ITEM,
                    itemId = itemId,
                    survivorId = actor?.instanceId ?: request.requesterSurvivorId,
                    targetSurvivorId = actor?.instanceId ?: request.requesterSurvivorId,
                    locationId = effectiveLocationId,
                    entranceIndex = -1,
                ),
                random,
            )
        }
        s = addToWaste(s, itemId, req.isExiled)
        if (isRaxxonPillItem(item) && actor != null) {
            s = resolveExposureInto(
                state = s,
                playerId = req.id,
                survivorId = actor.instanceId,
                cause = DowExposureCause.SEARCH_RAXXON,
                random = random,
                kindOverride = null,
                rolls = rolls,
            )
        }
        s = log(
            s,
            "${target.name} gives $itemName to ${requester.name} — revealed and played immediately: ${item.text.ifBlank { item.name }}",
            "CARD",
        )
        return s
    }

    /** Bots part with junk first, then duplicate cards; co-op bots share a non-weapon spare. */
    private fun botCardGift(state: DowGameState, target: DowPlayerState): String? {
        val junk = target.hand.firstOrNull { DowContent.itemById(it)?.kind == DowItemKind.JUNK }
        if (junk != null) return junk
        val duplicate = target.hand.groupBy { it }.entries.firstOrNull { it.value.size > 1 }?.key
        if (duplicate != null) return duplicate
        return if (state.isCoop()) {
            target.hand.firstOrNull { DowContent.itemById(it)?.kind != DowItemKind.WEAPON }
        } else {
            null
        }
    }

    private fun handleVoteToExile(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (state.isCoop()) return reject(state, "Co-op games do not use exile votes.")
        if (state.settings.isPrisonersDilemma()) return reject(state, "Prisoner's Dilemma does not allow exile votes.")
        val reason = action.exileReason?.takeIf { it.isNotBlank() } ?: "SUSPICION"
        val isEmergencyMoraleVote = reason == "MORALE_TARGETED"
        if (active.votedThisTurn && !isEmergencyMoraleVote) return reject(state, "You have already called a vote this turn.")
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
        s = s.copy(pendingExile = DowPendingExile(target.id, active.id, votes, stillWaiting, reason = reason))
        s = log(
            s,
            if (isEmergencyMoraleVote) {
                "${active.name} convenes an emergency Exile Council targeting ${target.name} after Morale fell."
            } else {
                "${active.name} calls a vote to exile ${target.name}."
            },
            "VOTE",
        )
        var verdict: DowExileVerdict? = null
        if (stillWaiting.isEmpty()) {
            val resolved = resolveExileVote(s, random)
            s = resolved.first
            verdict = resolved.second
        }
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3), exileVerdict = verdict)
    }

    private fun handleCastExileVote(state: DowGameState, voterId: String, voteYes: Boolean, random: Random): DowActionOutcome {
        val pending = state.pendingExile ?: return reject(state, "No exile vote is active.")
        val votes = pending.votes + (voterId to voteYes)
        val waiting = pending.waitingFor - voterId
        var s = state.copy(pendingExile = pending.copy(votes = votes, waitingFor = waiting))
        s = replacePlayer(s, s.playerById(voterId)!!.let { it.copy(stats = it.stats.copy(exileVotesCast = it.stats.exileVotesCast + 1)) })
        s = log(s, "${s.playerById(voterId)?.name ?: "A player"} votes ${if (voteYes) "yes" else "no"}.", "VOTE")
        var verdict: DowExileVerdict? = null
        if (waiting.isEmpty()) {
            val resolved = resolveExileVote(s, random)
            s = resolved.first
            verdict = resolved.second
        }
        return DowActionOutcome(state = s, gameEnded = s.isOver(), newLogEntries = s.log.takeLast(3), exileVerdict = verdict)
    }

    private fun resolveExileVote(state: DowGameState, random: Random): Pair<DowGameState, DowExileVerdict?> {
        val pending = state.pendingExile ?: return state to null
        val target = state.playerById(pending.targetPlayerId) ?: return state.copy(pendingExile = null) to null
        val yes = pending.votes.filterValues { it }.size
        val no = pending.votes.filterValues { !it }.size
        val tieBreaker = state.firstPlayer()?.let { pending.votes[it.id] } ?: false
        val passed = if (yes == no) tieBreaker else yes > no
        var s = state.copy(pendingExile = null)
        if (!passed) {
            s = log(s, "The vote fails. ${target.name} remains in the colony.", "VOTE")
            return s to DowExileVerdict(
                targetPlayerId = target.id,
                targetPlayerName = target.name,
                exiled = false,
                yesVotes = yes,
                noVotes = no,
                moraleCollapsedFromInnocents = false,
                votes = pending.votes,
            )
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
        // The exile verdict is public: once someone is out, the table learns whether they
        // were the Betrayer (the game's own word for the traitor role).
        s = log(
            s,
            if (target.isBetrayer) {
                "Exile verdict: ${target.name} was the Betrayer."
            } else {
                "Exile verdict: ${target.name} was not the Betrayer."
            },
            "VOTE",
        )
        val exiledNonBetrayers = s.players.count { it.isExiled && !it.isBetrayer }
        val collapsedFromInnocents = exiledNonBetrayers >= 2
        if (collapsedFromInnocents) {
            s = changeMorale(s, -s.colony.morale, "Two innocent players exiled")
        }
        return s to DowExileVerdict(
            targetPlayerId = target.id,
            targetPlayerName = target.name,
            exiled = true,
            yesVotes = yes,
            noVotes = no,
            moraleCollapsedFromInnocents = collapsedFromInnocents,
            votes = pending.votes,
        )
    }

    private fun handleBuildImprovement(state: DowGameState, active: DowPlayerState, action: DowAction, random: Random): DowActionOutcome {
        if (!state.settings.hasModule(DowModule.IMPROVEMENTS)) return reject(state, "The Improvements module is disabled.")
        if (state.colony.improvements.none { !it.completed }) return reject(state, "There is no improvement left to build.")
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your survivors.")
        if (survivor.locationId != DowBoard.COLONY_ID) return reject(state, "Improvements are built at the colony.")
        val spent = takeDie(state, active.id, action.dieIndex, 3, action.dieId, autoPick = false)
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
        val spent = takeDie(state, active.id, action.dieIndex, 1, action.dieId, autoPick = false)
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
        val spent = takeDie(state, active.id, action.dieIndex, 4, action.dieId, autoPick = false)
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
        var s = replacePlayer(
            state,
            active.copy(
                unusedDice = emptyList(),
                usedDice = active.usedDice + active.unusedDice,
                dice = active.dice.map { it.copy(spent = true) },
            ),
        )
        val untriggeredCrossroads = s.drawnCrossroadsId
        s = if (untriggeredCrossroads != null) {
            s.copy(
                drawnCrossroadsId = null,
                crossroadsDeck = s.crossroadsDeck + untriggeredCrossroads,
            )
        } else {
            s.copy(drawnCrossroadsId = null)
        }
        val turnsCompleted = s.turnsCompletedThisRound + 1
        s = s.copy(turnsCompletedThisRound = turnsCompleted)
        s = resetRepeatSearchDrawsFor(s, active.id)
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
        // A fresh turn resets the acting player's repeat-search allowance.
        s = resetRepeatSearchDrawsFor(s, active.id)
        // Reset per-turn rest heal flags and apply automatic 1-wound healing for resting Colony survivors.
        val resetSurvivors = active.survivors.map { it.copy(restedThisTurn = false) }
        s = replacePlayer(s, active.copy(survivors = resetSurvivors, requestedThisTurn = false))
        // A request whose requester has come around to another turn has expired.
        if (s.pendingCardRequest?.requesterId == active.id) {
            s = s.copy(pendingCardRequest = null)
        }
        s.playerById(active.id)?.livingSurvivors()
            ?.filter { it.isResting && it.locationId == DowBoard.COLONY_ID && it.totalWounds() > 0 }
            ?.forEach { restingSurv ->
                s = healOneWoundFromRest(s, active.id, restingSurv.instanceId)
            }
        val activeAfterRest = s.playerById(active.id) ?: return s
        // Frostbite upkeep: one wound if the survivor has any frostbite token, not one per token.
        activeAfterRest.livingSurvivors().filter { it.frostbite > 0 }.forEach { survivor ->
            val def = DowContent.survivorById(survivor.cardId)
            val frostbiteIsWound = def?.frostbitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
                def?.abilityKind == DowAbilityKind.FROSTBITE_TO_WOUND
            if (!frostbiteIsWound) {
                s = log(
                    s,
                    "Frostbite takes its due. ${DowContent.survivorById(survivor.cardId)?.name ?: "A survivor"} takes one wound.",
                    "EXPOSURE",
                    key = "FROSTBITE_UPKEEP",
                    args = listOf(survivor.instanceId),
                )
                s = addWoundToSurvivor(s, active.id, survivor.instanceId, 1, random)
                if (s.isOver()) return s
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
                val startSurvivor = activeAfterRest.livingSurvivors().firstOrNull()
                s = triggerCrossroads(
                    s,
                    DowCrossroadsTriggerContext(
                        triggerType = DowTriggerType.START_TURN,
                        actionType = "START_TURN",
                        locationId = startSurvivor?.locationId ?: DowBoard.COLONY_ID,
                        survivorId = startSurvivor?.instanceId,
                    ),
                )
            }
        }
        s = log(s, "${s.playerById(active.id)?.name ?: active.name}'s turn.", "TURN")
        return s
    }

    /** Drops every repeat-search entry owned by [playerId] so allowances cannot leak across turns. */
    private fun resetRepeatSearchDrawsFor(state: DowGameState, playerId: String): DowGameState {
        val prefix = "$playerId|"
        if (state.repeatSearchDraws.keys.none { it.startsWith(prefix) }) return state
        return state.copy(repeatSearchDraws = state.repeatSearchDraws.filterKeys { !it.startsWith(prefix) })
    }

    // -----------------------------------------------------------------------
    // Panic Card Deck (Noise Threshold) & Colony Survivor Rest Action
    // -----------------------------------------------------------------------

    private fun checkAndArmPanic(state: DowGameState, actorId: String): DowGameState {
        if (!state.settings.hasVariant(DowVariant.PANIC)) return state
        if (state.isOver() || state.activePanic != null) return state
        val noise = DowPanicDeck.totalNoise(state)
        if (noise < DowPanicDeck.NOISE_THRESHOLD) return state
        val armed = state.copy(
            activePanic = DowActivePanic(
                cardId = null,
                triggeredAtNoise = noise,
                triggeredByPlayerId = actorId,
                drawn = false,
            ),
        )
        return log(
            armed,
            "Colony noise surged to $noise/${DowPanicDeck.NOISE_THRESHOLD}! Panic grips the Colony — draw a Panic card.",
            "PANIC",
        )
    }

    private fun handleDrawPanicCard(state: DowGameState, actor: DowPlayerState, random: Random): DowActionOutcome {
        if (!state.settings.hasVariant(DowVariant.PANIC)) {
            return reject(state, "The Panic variant is not enabled for this table.")
        }
        val currentPanic = state.activePanic
        if (currentPanic == null && !DowPanicDeck.isThresholdExceeded(state)) {
            return reject(state, "Colony noise has not reached the Panic threshold (${DowPanicDeck.NOISE_THRESHOLD}).")
        }
        if (currentPanic?.drawn == true && currentPanic.cardId != null) {
            return DowActionOutcome(state = state)
        }
        var s = state
        if (s.panicDeck.isEmpty()) {
            val pool = s.panicDiscard.ifEmpty { DowPanicDeck.allIds() }.shuffled(random)
            s = s.copy(panicDeck = pool, panicDiscard = emptyList())
        }
        val drawnId = s.panicDeck.firstOrNull() ?: DowPanicDeck.allIds().first()
        val card = DowPanicDeck.cardById(drawnId)
        val noiseAtTrigger = currentPanic?.triggeredAtNoise ?: DowPanicDeck.totalNoise(s)
        s = s.copy(
            panicDeck = s.panicDeck.drop(1),
            activePanic = DowActivePanic(
                cardId = drawnId,
                triggeredAtNoise = noiseAtTrigger,
                triggeredByPlayerId = currentPanic?.triggeredByPlayerId?.ifBlank { actor.id } ?: actor.id,
                drawn = true,
            ),
        )
        s = log(s, "Panic card drawn: ${card?.titleEn ?: drawnId}!", "PANIC")
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun handleResolvePanic(
        state: DowGameState,
        actor: DowPlayerState,
        optionIndex: Int,
        random: Random,
    ): DowActionOutcome {
        val pending = state.activePanic ?: return reject(state, "There is no active Panic card to resolve.")
        val cardId = pending.cardId
        if (!pending.drawn || cardId == null) {
            return reject(state, "Draw the Panic card before resolving its consequence.")
        }
        val card = DowPanicDeck.cardById(cardId)
            ?: return DowActionOutcome(state = state.copy(activePanic = null))
        val option = card.options.getOrElse(optionIndex.coerceAtLeast(0)) { card.options.first() }
        var s = state
        val rolls = mutableListOf<DowDiceRoll>()
        val targetPlayer = s.playerById(pending.triggeredByPlayerId)?.takeIf { !it.isEliminated } ?: actor

        option.effects.forEach { effect ->
            if (s.isOver()) return@forEach
            when (effect.type) {
                DowEffectType.MORALE -> s = changeMorale(s, effect.value, "Panic: ${card.titleEn}")
                DowEffectType.FOOD -> {
                    val delta = effect.value
                    if (delta < 0 && s.colony.food < -delta) {
                        s = s.copy(colony = s.colony.copy(food = 0))
                        s = changeMorale(s, -1, "Panic: ${card.titleEn} (no food)")
                    } else {
                        s = s.copy(colony = s.colony.copy(food = (s.colony.food + delta).coerceAtLeast(0)))
                    }
                }
                DowEffectType.ZOMBIES_COLONY -> repeat(effect.value.coerceAtLeast(1)) {
                    s = addZombieToColony(s, random)
                }
                DowEffectType.WASTE -> {
                    val junk = DowContent.items.firstOrNull { it.kind == DowItemKind.JUNK }?.id ?: "junk_scrap"
                    repeat(effect.value.coerceAtLeast(1)) {
                        s = s.copy(colony = s.colony.copy(waste = s.colony.waste + junk))
                    }
                }
                DowEffectType.WOUND_RANDOM -> {
                    val victim = s.playerById(targetPlayer.id)?.livingSurvivors()?.randomOrNull(random)
                        ?: s.allSurvivors().filter { !it.second.isDead }.randomOrNull(random)?.second
                    val victimOwner = victim?.let { v -> s.players.firstOrNull { p -> p.survivors.any { it.instanceId == v.instanceId } } }
                    if (victim != null && victimOwner != null) {
                        s = addWoundToSurvivor(s, victimOwner.id, victim.instanceId, effect.value.coerceAtLeast(1), random)
                    }
                }
                DowEffectType.EXPOSURE -> {
                    val victim = s.playerById(targetPlayer.id)?.livingSurvivors()?.randomOrNull(random)
                        ?: s.allSurvivors().filter { !it.second.isDead }.randomOrNull(random)?.second
                    val victimOwner = victim?.let { v -> s.players.firstOrNull { p -> p.survivors.any { it.instanceId == v.instanceId } } }
                    if (victim != null && victimOwner != null) {
                        repeat(effect.value.coerceAtLeast(1)) {
                            s = resolveExposureInto(s, victimOwner.id, victim.instanceId, DowExposureCause.CROSSROADS, random, null, rolls)
                        }
                    }
                }
                else -> Unit
            }
        }

        // Calm noise tokens after Panic breaks so the same surge doesn't immediately re-trigger.
        var toCalm = DowPanicDeck.NOISE_CLEARED_ON_RESOLVE
        if (s.colony.noise > 0 && toCalm > 0) {
            val cleared = min(s.colony.noise, toCalm)
            s = s.copy(colony = s.colony.copy(noise = s.colony.noise - cleared))
            toCalm -= cleared
        }
        if (toCalm > 0) {
            val noisyLocations = s.locations.values
                .filter { it.noise > 0 }
                .sortedByDescending { it.noise }
            val updatedLocations = s.locations.toMutableMap()
            for (loc in noisyLocations) {
                if (toCalm <= 0) break
                val cleared = min(loc.noise, toCalm)
                updatedLocations[loc.id] = loc.copy(noise = loc.noise - cleared)
                toCalm -= cleared
            }
            s = s.copy(locations = updatedLocations)
        }

        s = s.copy(
            activePanic = null,
            panicDiscard = (s.panicDiscard + cardId).takeLast(24),
        )
        s = log(s, "Panic resolved (${card.titleEn}): ${option.consequenceEn}.", "PANIC")
        return DowActionOutcome(
            state = s,
            rolls = rolls,
            gameEnded = s.isOver(),
            newLogEntries = s.log.takeLast(3),
        )
    }

    private fun handleToggleRest(state: DowGameState, active: DowPlayerState, action: DowAction): DowActionOutcome {
        if (!state.settings.hasVariant(DowVariant.REST)) {
            return reject(state, "The Rest action variant is not enabled for this table.")
        }
        val survivor = active.survivorById(action.survivorId)?.takeIf { !it.isDead }
            ?: return reject(state, "Choose one of your living survivors.")
        if (survivor.locationId != DowBoard.COLONY_ID) {
            return reject(state, "Survivors can only rest inside The Colony.")
        }
        val defName = DowContent.survivorById(survivor.cardId)?.name ?: "Survivor"
        val enableRest = !survivor.isResting
        var s = state
        if (enableRest) {
            s = updateSurvivor(s, active.id, survivor.instanceId) { it.copy(isResting = true) }
            val fresh = s.playerById(active.id)?.survivorById(survivor.instanceId)
            if (fresh != null && !fresh.restedThisTurn && fresh.totalWounds() > 0) {
                s = healOneWoundFromRest(s, active.id, survivor.instanceId)
            } else {
                s = log(s, "${active.name}'s $defName begins resting at The Colony.", "REST")
            }
        } else {
            s = updateSurvivor(s, active.id, survivor.instanceId) { it.copy(isResting = false) }
            s = log(s, "${active.name}'s $defName stops resting at The Colony.", "REST")
        }
        return DowActionOutcome(state = s, newLogEntries = s.log.takeLast(2))
    }

    private fun healOneWoundFromRest(state: DowGameState, playerId: String, survivorId: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        val survivor = player.survivorById(survivorId) ?: return state
        if (survivor.isDead || survivor.totalWounds() <= 0) return state
        val defName = DowContent.survivorById(survivor.cardId)?.name ?: "Survivor"
        val healedLabel: String
        var s = updateSurvivor(state, playerId, survivorId) { sv ->
            when {
                sv.wounds > 0 -> {
                    sv.copy(wounds = sv.wounds - 1, restedThisTurn = true)
                }
                sv.frostbite > 0 -> {
                    sv.copy(frostbite = sv.frostbite - 1, restedThisTurn = true)
                }
                else -> {
                    sv.copy(despair = (sv.despair - 1).coerceAtLeast(0), restedThisTurn = true)
                }
            }
        }
        healedLabel = when {
            survivor.wounds > 0 -> "1 wound"
            survivor.frostbite > 0 -> "1 frostbite"
            else -> "1 despair"
        }
        val updatedPlayer = s.playerById(playerId)
        if (updatedPlayer != null) {
            s = replacePlayer(
                s,
                updatedPlayer.copy(stats = updatedPlayer.stats.copy(woundsHealed = updatedPlayer.stats.woundsHealed + 1)),
            )
        }
        return log(s, "${player.name}'s $defName rests at The Colony and heals $healedLabel.", "REST")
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
        s = triggerCrossroads(
            s,
            DowCrossroadsTriggerContext(
                triggerType = DowTriggerType.CRISIS,
                actionType = "CRISIS",
                locationId = DowBoard.COLONY_ID,
            ),
        )
        return s
    }

    fun rollActionDice(state: DowGameState, random: Random? = null): DowGameState {
        if (random != null) return rollActionDiceInternal(state, random)
        val rng = DowRng(state.rng.seed, state.rng.draws)
        return rollActionDiceInternal(state, rng).copy(rng = rng.snapshot())
    }

    private fun rollActionDiceInternal(state: DowGameState, random: Random): DowGameState {
        val profile = DowDiceSystem.profile(state.diceProfile)
        val kind = DowDiceSystem.kind(profile.actionKindId)
        var dieSeq = state.nextDieSeq
        val players = state.players.map { player ->
            if (player.isEliminated) player else {
                val living = player.livingSurvivors()
                val count = 1 + living.size
                val dice = (0 until count).map { index ->
                    val face = kind.faces[random.nextInt(kind.faces.size)]
                    val owner = living.getOrNull(index - 1)?.instanceId ?: living.firstOrNull()?.instanceId
                    DowDieInstance(
                        id = "die_${dieSeq++}",
                        kindId = kind.id,
                        faceId = face.id,
                        rank = face.rank,
                        spent = false,
                        origin = "TURN_ROLL",
                        ownerSurvivorId = owner,
                    )
                }
                player.copy(
                    dice = dice,
                    unusedDice = dice.map { it.rank },
                    usedDice = emptyList(),
                    survivors = player.survivors.map { it.copy(movedThisTurn = false, abilityUsedThisRound = false) },
                )
            }
        }
        var rolled = state.copy(players = players, nextDieSeq = dieSeq)
        val nadia = rolled.allSurvivors().firstOrNull { it.second.cardId == "nadia_rivers" && !it.second.isDead }
        if (nadia != null && !rolled.isOver()) {
            val nadiaRoll = random.nextInt(1, 7)
            val owner = nadia.first
            val eligible = if (owner.isExiled) setOf(owner.id) else rolledPlayersIds(rolled)
            var updatedPlayers = rolled.players
            eligible.forEach { pid ->
                val p = updatedPlayers.firstOrNull { it.id == pid } ?: return@forEach
                val dice = diceFor(p)
                val lowest = dice.withIndex().filter { !it.value.spent }.minByOrNull { it.value.rank } ?: return@forEach
                if (nadiaRoll > lowest.value.rank) {
                    val old = lowest.value
                    val face = DowDiceSystem.kind(old.kindId).faces.firstOrNull { it.rank == nadiaRoll } ?: return@forEach
                    val newDice = dice.toMutableList().also { it[lowest.index] = old.copy(faceId = face.id, rank = nadiaRoll) }
                    val newP = withDice(p, newDice)
                    updatedPlayers = updatedPlayers.map { if (it.id == pid) newP else it }
                }
            }
            rolled = rolled.copy(players = updatedPlayers)
            rolled = log(
                rolled,
                "Nadia Rivers' ability rolls $nadiaRoll: ${if (owner.isExiled) "${owner.name} (Nadia's controller)" else "all players"} may set one unused die to $nadiaRoll.",
                "ABILITY",
                actorPlayerId = owner.id,
            )
        }
        DowDebug.log(
            com.example.games.deadofwinter.debug.DowDebugCategory.DICE,
            "Action dice rolled for round ${state.round}",
            rolled.players.joinToString("; ") { p -> "${p.name}=${p.dice.joinToString(",") { it.rank.toString() }}" },
        )
        return rolled
    }

    private fun rolledPlayersIds(state: DowGameState): Set<String> =
        state.players.filter { !it.isEliminated }.map { it.id }.toSet()

    private fun resolveColonyPhase(state: DowGameState, random: Random): DowActionOutcome {
        var s = state
        val frames = mutableListOf<DowGameState>()
        var completedSteps = 1
        val completedRound = state.round
        val report = mutableListOf<String>()
        var foodPaid = 0
        var starved = false
        var wasteCount = 0
        var wasteLoss = 0
        var crisisTitleEn = ""
        var crisisTitleFa = ""
        var crisisPoints = 0
        var crisisNeededCount = 0
        var crisisPrevented = false
        var crisisBonus = false
        var crisisMoraleDelta = 0
        var zombiesAdded = 0
        var colonyZombiesAdded = 0
        val locationZombiesAdded = mutableMapOf<String, Int>()
        val survivorsLostBefore = s.totalSurvivorsLost

        fun makeReport(objectiveDone: Boolean = false, foodNeededVal: Int = foodPaid, foodBeforeVal: Int = foodPaid, mouthsVal: Int = 0, starvLossVal: Int = 0) =
            buildReport(
                report = report,
                foodPaid = foodPaid,
                starved = starved,
                wasteCount = wasteCount,
                wasteLoss = wasteLoss,
                crisisTitleEn = crisisTitleEn,
                crisisTitleFa = crisisTitleFa,
                crisisPoints = crisisPoints,
                crisisNeeded = crisisNeededCount,
                crisisPrevented = crisisPrevented,
                crisisBonus = crisisBonus,
                crisisMoraleDelta = crisisMoraleDelta,
                zombiesAdded = zombiesAdded,
                colonyZombiesAdded = colonyZombiesAdded,
                locationZombiesAdded = locationZombiesAdded.toMap(),
                survivorsLost = s.totalSurvivorsLost - survivorsLostBefore,
                state = s,
                completedRound = completedRound,
                objectiveCompleted = objectiveDone,
                foodRequired = foodNeededVal,
                foodAvailableBefore = foodBeforeVal,
                mouthsToFeed = mouthsVal,
                starvationMoraleLost = starvLossVal,
            )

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

        // 1. Pay food (1 food per 2 survivors in the Colony, rounded up, minus completed food-discount improvements).
        val mouthsToFeed = s.survivorsAt(DowBoard.COLONY_ID).count { it.second.cardId != "kodiak_colby" } +
            s.colony.inCareCount()
        val foodAvailableBefore = s.colony.food
        val foodNeeded = requiredFood(s)
        var starvationMoraleLost = 0
        if (s.colony.food >= foodNeeded) {
            s = s.copy(colony = s.colony.copy(food = s.colony.food - foodNeeded))
            foodPaid = foodNeeded
            s = log(s, "Food Phase: consumed $foodNeeded food for $mouthsToFeed survivors.", "FOOD")
            report += "Paid $foodNeeded food."
        } else {
            starved = true
            s = s.copy(colony = s.colony.copy(starvation = s.colony.starvation + 1))
            val loss = s.colony.starvation
            starvationMoraleLost = loss
            s = changeMorale(s, -loss, "Starvation")
            s = log(s, "Starvation! Needed $foodNeeded food (had $foodAvailableBefore) — starvation token #${s.colony.starvation} (-$loss morale).", "STARVATION")
            report += "Not enough food — starvation ($loss morale)."
            if (s.isOver()) {
                return DowActionOutcome(
                    state = s,
                    gameEnded = true,
                    colonyReport = makeReport(
                        false,
                        foodNeeded,
                        foodAvailableBefore,
                        mouthsToFeed,
                        starvationMoraleLost,
                    ).copy(completedSteps = completedSteps, frames = frames + s),
                )
            }
        }
        // Lone wolf food.
        val currentLoneWolf = s.loneWolf
        if (currentLoneWolf != null) {
            val loneWolf = s.players.firstOrNull { it.isLoneWolf && !it.isEliminated }
            if (loneWolf != null) {
                val need = ceil(loneWolf.livingSurvivors().size / 2.0).toInt()
                s = if (currentLoneWolf.food >= need) {
                    s.copy(loneWolf = currentLoneWolf.copy(food = currentLoneWolf.food - need))
                } else {
                    val lost = currentLoneWolf.morale - 1
                    val copy = s.copy(loneWolf = currentLoneWolf.copy(morale = lost.coerceAtLeast(0)))
                    if (lost <= 0) eliminateLoneWolf(copy, loneWolf.id) else copy
                }
            }
        }

        frames += s
        completedSteps = 2
        // 2. Check waste.
        wasteCount = s.colony.waste.size
        wasteLoss = wasteCount / 10
        if (wasteLoss > 0) {
            s = changeMorale(s, -wasteLoss, "Waste pile")
            report += "Waste: -$wasteLoss morale."
            if (s.isOver()) {
                return DowActionOutcome(
                    state = s,
                    gameEnded = true,
                    colonyReport = makeReport(false, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                        .copy(completedSteps = completedSteps, frames = frames + s),
                )
            }
        }

        frames += s
        completedSteps = 3
        // 3. Resolve crisis.
        val crisis = s.currentCrisis()
        if (crisis != null) {
            crisisTitleEn = crisis.titleEn
            crisisTitleFa = crisis.titleFa
            val eligible = crisisNeeded(s)
            crisisNeededCount = eligible
            s.crisisContributions.forEach { contribution ->
                var good = 0
                var bad = 0
                contribution.itemIds.forEach { id ->
                    val item = DowContent.itemById(id)
                    if (item != null && item.symbols.any { it in crisis.preventSymbols }) {
                        good++
                    } else {
                        bad++
                    }
                }
                s = adjustCrisisSuspicion(s, contribution.playerId, good, bad)
            }
            crisisPoints = crisisScore(s)
            crisisPrevented = crisisPoints >= eligible
            if (!crisisPrevented) {
                s = s.copy(crisisFailures = s.crisisFailures + 1)
                s = changeMorale(
                    state = s,
                    delta = -crisis.failureMorale,
                    reason = "Crisis: ${crisis.titleEn}",
                    source = DowMoraleSourceTypes.CRISIS,
                    reasonFa = "بحران: ${crisis.titleFa}",
                )
                crisisMoraleDelta = -crisis.failureMorale
                repeat(crisis.failureZombiesColony) { s = addZombieToColony(s, random) }
                repeat(crisis.failureZombiesLocations) {
                    val loc = s.locations.keys.randomOrNull(random)
                    if (loc != null) s = addZombieToLocation(s, loc, random)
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
                report += "Crisis failed ($crisisPoints/$eligible)."
            } else if (crisisPoints >= eligible + 2) {
                crisisBonus = true
                s = changeMorale(
                    state = s,
                    delta = crisis.bonusMorale,
                    reason = "Crisis bonus: ${crisis.titleEn}",
                    source = DowMoraleSourceTypes.CRISIS,
                    reasonFa = "پاداش بحران: ${crisis.titleFa}",
                )
                crisisMoraleDelta = crisis.bonusMorale
                report += "Crisis prevented with room to spare (+${crisis.bonusMorale} morale)."
            } else {
                report += "Crisis prevented ($crisisPoints/$eligible)."
            }
            val crisisRecord = DowCrisisResolutionRecord(
                id = "crisis_r${s.round}_${crisis.id}_${s.crisisHistory.size}",
                round = s.round,
                crisisId = crisis.id,
                titleEn = crisis.titleEn,
                titleFa = crisis.titleFa,
                score = crisisPoints,
                needed = eligible,
                outcome = when {
                    !crisisPrevented -> DowCrisisOutcomeTypes.FAILED
                    crisisPoints >= eligible + 2 -> DowCrisisOutcomeTypes.BONUS
                    else -> DowCrisisOutcomeTypes.PREVENTED
                },
                moraleDelta = crisisMoraleDelta,
                moraleAfter = s.colony.morale,
                zombiesAdded = if (!crisisPrevented) crisis.failureZombiesColony + crisis.failureZombiesLocations else 0,
                wasteAdded = if (!crisisPrevented) crisis.failureWaste else 0,
            )
            s = s.copy(
                crisisContributions = emptyList(),
                currentCrisisId = null,
                crisisDiscard = (s.crisisDiscard + crisis.id).takeLast(30),
                crisisHistory = (s.crisisHistory + crisisRecord).takeLast(30),
            )
            if (s.isOver()) {
                return DowActionOutcome(
                    state = s,
                    gameEnded = true,
                    colonyReport = makeReport(false, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                        .copy(completedSteps = completedSteps, frames = frames + s),
                )
            }
        }

        frames += s
        completedSteps = 4
        // 4. Add zombies.
        val colonyOccupants = s.survivorsAt(DowBoard.COLONY_ID).count { it.second.cardId != "kodiak_colby" } +
            s.colony.inCareCount()
        var colonyZombies = ceil(colonyOccupants / 2.0).toInt()
        s.colony.improvements.filter { it.completed }.forEach { improvement ->
            val def = DowModules.improvementById(improvement.improvementId)
            if (def?.effect == "ZOMBIE_REDUCTION") colonyZombies = max(0, colonyZombies - def.value)
        }
        if (s.allSurvivors().any { it.second.cardId == "rocco_bellini" && !it.second.isDead } &&
            s.colony.inCareCount() > 0
        ) {
            colonyZombies = max(0, colonyZombies - 2)
            s = log(s, "Rocco Bellini's presence shelters the helpless; 2 fewer zombies reach the colony.", "ABILITY")
        }
        val colonyZombiesBefore = s.colony.entranceZombies.sum()
        val locZombiesBefore = s.locations.mapValues { (_, loc) -> loc.zombies + loc.specialZombies }
        val beforeZombies = colonyZombiesBefore + locZombiesBefore.values.sum()
        repeat(colonyZombies) { s = addZombieToColony(s, random) }
        s.locations.keys.toList().forEach { locId ->
            val location = s.locations.getValue(locId)
            val living = s.survivorsAt(locId).count { it.second.cardId != "kodiak_colby" } + location.bandits
            repeat(living) { s = addZombieToLocation(s, locId, random) }
            repeat(location.noise) {
                val roll = random.nextInt(1, 7)
                if (roll <= 3) s = addZombieToLocation(s, locId, random)
            }
            if (location.noise > 0) s = s.copy(locations = s.locations + (locId to s.locations.getValue(locId).copy(noise = 0)))
        }
        if (s.colony.noise > 0) {
            s = s.copy(colony = s.colony.copy(noise = 0))
        }
        // Raxxon containment.
        val initialRaxxon = s.raxxon
        if (initialRaxxon != null) {
            if (initialRaxxon.placedDice.size >= 2) {
                s = log(s, "Raxxon containment holds. The experiment is discarded.", "RAXXON")
            } else {
                val experiment = DowModules.experimentById(initialRaxxon.currentExperimentId)
                if (experiment != null) {
                    val target = DowBoard.RAXXON
                    val targetLoc = s.locations[target]
                    if (targetLoc != null) {
                        repeat(experiment.zombies) {
                            val current = s.locations[target] ?: targetLoc
                            s = s.copy(locations = s.locations + (target to current.copy(specialZombies = current.specialZombies + 1)))
                        }
                    }
                    s = log(s, "Raxxon containment fails: ${experiment.nameEn}.", "RAXXON")
                }
            }
            val updatedRaxxon = s.raxxon ?: initialRaxxon
            val next = updatedRaxxon.experimentDeck.firstOrNull()
            s = s.copy(
                raxxon = updatedRaxxon.copy(
                    currentExperimentId = next ?: updatedRaxxon.currentExperimentId,
                    experimentDeck = updatedRaxxon.experimentDeck.drop(if (next != null) 1 else 0),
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
                        val hideout = s.locations[DowBoard.BANDIT_HIDEOUT]
                        val droppedHere = s.locations.getValue(locId).copy(
                            itemDeck = s.locations.getValue(locId).itemDeck.drop(1),
                        )
                        s = if (hideout != null) {
                            s.copy(
                                locations = s.locations +
                                    (locId to droppedHere) +
                                    (DowBoard.BANDIT_HIDEOUT to hideout.copy(itemDeck = hideout.itemDeck + top)),
                            )
                        } else {
                            // Bandits module configured without Long Night locations on the board.
                            s.copy(locations = s.locations + (locId to droppedHere))
                        }
                    }
                }
            }
            s = log(s, "The bandits pick through the town's supplies.", "BANDIT")
        }
        colonyZombiesAdded = (s.colony.entranceZombies.sum() - colonyZombiesBefore).coerceAtLeast(0)
        s.locations.forEach { (locId, loc) ->
            val delta = (loc.zombies + loc.specialZombies) - (locZombiesBefore[locId] ?: 0)
            if (delta > 0) locationZombiesAdded[locId] = delta
        }
        zombiesAdded = ((s.colony.entranceZombies.sum() + s.locations.values.sumOf { it.zombies + it.specialZombies }) - beforeZombies).coerceAtLeast(0)
        report += "Added $zombiesAdded zombies."
        if (s.isOver()) {
            return DowActionOutcome(
                state = s,
                gameEnded = true,
                colonyReport = makeReport(false, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                    .copy(completedSteps = completedSteps, frames = frames + s),
            )
        }

        frames += s
        completedSteps = 5
        // 5. Check main objective.
        val main = evaluateMainObjective(s)
        if (main.complete) {
            s = finishGame(s, DowVictoryType.MAIN_OBJECTIVE)
            report += "Main objective complete."
            return DowActionOutcome(
                state = s,
                gameEnded = true,
                colonyReport = makeReport(main.complete, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                    .copy(completedSteps = completedSteps, frames = frames + s),
            )
        }

        frames += s
        completedSteps = 6
        // 6. Move the round tracker.
        val nextRound = s.round + 1
        if (nextRound > s.maxRounds) {
            s = finishGame(s, DowVictoryType.ROUNDS_EXHAUSTED)
            report += "The round tracker reaches zero."
            return DowActionOutcome(
                state = s,
                gameEnded = true,
                colonyReport = makeReport(main.complete, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                    .copy(completedSteps = completedSteps, frames = frames + s),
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
            repeatSearchDraws = emptyMap(),
        )
        s = rollActionDice(s, random)
        s = revealCrisis(s, random)
        s = log(s, "Round $nextRound begins.", "ROUND")
        s = beginPlayerTurn(s, random)
        return DowActionOutcome(
            state = s,
            newLogEntries = s.log.takeLast(4),
            colonyReport = makeReport(false, foodNeeded, foodAvailableBefore, mouthsToFeed, starvationMoraleLost)
                .copy(completedSteps = completedSteps, frames = frames + s),
        )
    }

    private fun buildReport(
        report: List<String>,
        foodPaid: Int,
        starved: Boolean,
        wasteCount: Int,
        wasteLoss: Int,
        crisisTitleEn: String,
        crisisTitleFa: String,
        crisisPoints: Int,
        crisisNeeded: Int,
        crisisPrevented: Boolean,
        crisisBonus: Boolean,
        crisisMoraleDelta: Int,
        zombiesAdded: Int,
        colonyZombiesAdded: Int,
        locationZombiesAdded: Map<String, Int>,
        survivorsLost: Int,
        state: DowGameState,
        completedRound: Int,
        objectiveCompleted: Boolean = false,
        foodRequired: Int = foodPaid,
        foodAvailableBefore: Int = foodPaid,
        mouthsToFeed: Int = 0,
        starvationMoraleLost: Int = 0,
    ) = DowColonyReport(
        foodPaid = foodPaid,
        foodRequired = foodRequired,
        foodAvailableBefore = foodAvailableBefore,
        mouthsToFeed = mouthsToFeed,
        starved = starved,
        starvationTokensAfter = state.colony.starvation,
        starvationMoraleLost = starvationMoraleLost,
        wasteCount = wasteCount,
        wasteMoraleLost = wasteLoss,
        crisisTitleEn = crisisTitleEn,
        crisisTitleFa = crisisTitleFa,
        crisisPoints = crisisPoints,
        crisisNeeded = crisisNeeded,
        crisisPrevented = crisisPrevented,
        crisisBonus = crisisBonus,
        crisisMoraleDelta = crisisMoraleDelta,
        zombiesAdded = zombiesAdded,
        colonyZombiesAdded = colonyZombiesAdded,
        locationZombiesAdded = locationZombiesAdded,
        survivorsLost = survivorsLost,
        objectiveCompleted = objectiveCompleted,
        roundAdvanced = state.phaseEnum() == DowPhase.PLAYER_TURNS,
        completedRound = completedRound,
        nextRound = state.round,
        maxRounds = state.maxRounds,
        nextFirstPlayerName = state.firstPlayer()?.name.orEmpty(),
        moraleAfter = state.colony.morale,
        summary = report.joinToString(" "),
    )

    // -----------------------------------------------------------------------
    // Exposure, wounds, zombies, deaths
    // -----------------------------------------------------------------------

    /** Exposure kind precedence: survivor > location > colony > profile. */
    fun exposureKindFor(state: DowGameState, survivor: DowSurvivorState, cause: DowExposureCause): String {
        val def = DowContent.survivorById(survivor.cardId)
        def?.exposureDieKind?.takeIf { it.isNotBlank() }?.let { return it }
        state.locations[survivor.locationId]?.exposureDieKind?.takeIf { it.isNotBlank() }?.let { return it }
        if (survivor.locationId == DowBoard.COLONY_ID) {
            state.colony.exposureDieKind?.takeIf { it.isNotBlank() }?.let { return it }
        }
        return DowDiceSystem.exposureKindForProfile(state.diceProfile)
    }

    fun resolveExposure(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        cause: DowExposureCause,
        random: Random? = null,
        kindOverride: String? = null,
    ): DowExposureResult {
        val rolls = mutableListOf<DowDiceRoll>()
        if (random != null) {
            val next = resolveExposureInto(state, playerId, survivorId, cause, random, kindOverride, rolls)
            return DowExposureResult(next, rolls)
        }
        val rng = DowRng(state.rng.seed, state.rng.draws)
        val next = resolveExposureInto(state, playerId, survivorId, cause, rng, kindOverride, rolls)
        return DowExposureResult(next.copy(rng = rng.snapshot()), rolls)
    }

    private fun resolveExposureInto(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        cause: DowExposureCause,
        random: Random,
        kindOverride: String?,
        rolls: MutableList<DowDiceRoll>,
        kdRerollUsed: Boolean = false,
    ): DowGameState {
        var s = state
        val player = s.playerById(playerId) ?: return s
        val survivor = player.survivorById(survivorId) ?: return s
        if (survivor.isDead) return s
        val kindId = kindOverride ?: exposureKindFor(s, survivor, cause)
        val kind = DowDiceSystem.kind(kindId)
        val face = kind.faces[random.nextInt(kind.faces.size)]
        val recorded = recordDieRoll(s, kind, face, "Exposure", survivorId, playerId)
        s = recorded.first
        rolls += recorded.second
        s = log(
            s,
            "Exposure (${kind.labelEn}): ${face.labelEn} at ${DowBoard.nameFor(survivor.locationId, false)}.",
            "EXPOSURE",
            key = "EXPOSURE_FACE",
            args = listOf(kind.id, face.id, face.symbol.name),
            actorPlayerId = playerId,
        )

        val definition = DowContent.survivorById(s.playerById(playerId)?.survivorById(survivorId)?.cardId)
        val symbol = effectiveExposureSymbol(definition, cause, face.symbol)
        val convertsBiteToWound = definition?.bitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
            definition?.abilityKind == DowAbilityKind.BITE_TO_WOUND
        if (symbol == DowDieSymbol.BITTEN && !convertsBiteToWound && !kdRerollUsed &&
            (cause == DowExposureCause.ATTACK_ZOMBIE || cause == DowExposureCause.MOVE)
        ) {
            val kdEntry = s.allSurvivors().firstOrNull { (_, sv) ->
                sv.cardId == "kd_james" && !sv.isDead && sv.locationId == survivor.locationId
            }
            val kdController = kdEntry?.first?.let { s.playerById(it.id) }
            val bittenPlayer = s.playerById(playerId)
            val medicineId = kdController?.hand?.firstOrNull { DowContent.itemById(it)?.kind == DowItemKind.MEDICINE }
            if (kdController != null && bittenPlayer != null && medicineId != null) {
                val medicineName = DowContent.itemById(medicineId)?.name ?: medicineId
                var next = replacePlayer(s, kdController.copy(hand = kdController.hand - medicineId))
                next = addToWaste(next, medicineId, kdController.isExiled)
                next = log(
                    next,
                    "KD James immediately plays $medicineName without its effect so ${bittenPlayer.name} rerolls the Bite.",
                    "ABILITY",
                    actorPlayerId = kdController.id,
                )
                return resolveExposureInto(next, playerId, survivorId, cause, random, kindOverride, rolls, kdRerollUsed = true)
            }
        }
        return when (symbol) {
            DowDieSymbol.BLANK -> s
            DowDieSymbol.WOUND -> addWoundToSurvivor(s, playerId, survivorId, 1, random)
            DowDieSymbol.FROSTBITE -> {
                if (definition?.frostbitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
                    definition?.abilityKind == DowAbilityKind.FROSTBITE_TO_WOUND
                ) {
                    addWoundToSurvivor(s, playerId, survivorId, 1, random)
                } else {
                    addFrostbiteToken(s, playerId, survivorId, random)
                }
            }
            DowDieSymbol.BITTEN -> {
                if (definition?.bitePolicy == DowSurvivorDef.POLICY_TO_WOUND ||
                    definition?.abilityKind == DowAbilityKind.BITE_TO_WOUND
                ) {
                    addWoundToSurvivor(s, playerId, survivorId, 1, random)
                } else {
                    val locationId = survivor.locationId
                    val spreadKind = DowDiceSystem.spreadKindFor(s.diceProfile, kind.id)
                    // The bite spreads to the lowest-influence survivor that shared the bitten
                    // survivor's location (the destination when bitten immediately after travelling).
                    // Capture candidates before resolve death draws any replacement survivor.
                    val candidates = biteSpreadCandidates(s, locationId)
                        .filter { it.second.instanceId != survivorId }
                    s = killSurvivor(s, playerId, survivorId, random)
                    if (!s.isOver()) {
                        s = startBiteSpreadPending(s, locationId, survivorId, spreadKind, candidates)
                    }
                    s
                }
            }
            DowDieSymbol.PIP, DowDieSymbol.STAR -> s
        }
    }

    private fun effectiveExposureSymbol(
        definition: DowSurvivorDef?,
        cause: DowExposureCause,
        symbol: DowDieSymbol,
    ): DowDieSymbol {
        if (definition == null) return symbol
        val configured = definition.exposureFaceOverride
        if (configured.isEmpty()) return symbol
        val applies = definition.exposureOverrideCause.isBlank() ||
            definition.exposureOverrideCause.equals(cause.name, ignoreCase = true) ||
            definition.exposureOverrideCause.equals("ANY", ignoreCase = true)
        if (!applies) return symbol
        val mapped = configured[symbol.name] ?: return symbol
        return runCatching { DowDieSymbol.valueOf(mapped) }.getOrDefault(symbol)
    }

    private fun addFrostbiteToken(state: DowGameState, playerId: String, survivorId: String, random: Random): DowGameState {
        var s = updateSurvivor(state, playerId, survivorId) { it.copy(frostbite = it.frostbite + 1) }
        s = replacePlayer(
            s,
            s.playerById(playerId)!!.let { it.copy(stats = it.stats.copy(frostbiteTaken = it.stats.frostbiteTaken + 1)) },
        )
        val updated = s.playerById(playerId)?.survivorById(survivorId)
        if (updated != null && !updated.isDead && updated.totalWounds() >= updated.woundLimit.coerceAtLeast(1)) {
            s = killSurvivor(s, playerId, survivorId, random)
        }
        return s
    }

    private fun biteSpreadCandidates(state: DowGameState, locationId: String): List<Pair<DowPlayerState, DowSurvivorState>> =
        state.survivorsAt(locationId)
            .filter { (_, survivor) -> canReceiveSpreadBite(survivor) }
            .sortedBy { (player, survivor) -> survivorInfluence(state, player, survivor) }

    fun canReceiveSpreadBite(survivor: DowSurvivorState): Boolean =
        DowDiceSystem.canReceiveSpread(DowContent.survivorById(survivor.cardId))

    /**
     * Rulebook "Spreading a Bite Effect": when a bitten survivor dies, the bite spreads to the
     * lowest-influence survivor that shared that location. That survivor's controller must choose:
     *  - Option 1: kill the survivor — the chain stops without rolling;
     *  - Option 2: roll the exposure die again — blank saves them and stops the chain, any other
     *    face kills them and the choice passes to the next-lowest-influence survivor.
     */
    private fun startBiteSpreadPending(
        state: DowGameState,
        locationId: String,
        sourceSurvivorId: String,
        sourceKindId: String,
        precomputedCandidates: List<Pair<DowPlayerState, DowSurvivorState>>? = null,
    ): DowGameState {
        if (state.pendingBite != null || state.isOver()) return state
        val candidates = precomputedCandidates
            ?: biteSpreadCandidates(state, locationId).filter { it.second.instanceId != sourceSurvivorId }
        val next = candidates.firstOrNull { (player, survivor) ->
            val current = state.playerById(player.id)?.survivorById(survivor.instanceId)
            current != null && !current.isDead
        } ?: return state
        val pending = DowPendingBite(
            locationId = locationId,
            sourceSurvivorId = sourceSurvivorId,
            sourceKindId = sourceKindId,
            targetPlayerId = next.first.id,
            targetSurvivorId = next.second.instanceId,
            depth = 1,
            waitingForPlayerId = next.first.id,
        )
        var s = state.copy(pendingBite = pending)
        val targetName = DowContent.survivorById(next.second.cardId)?.name ?: "A survivor"
        s = log(
            s,
            "The bite spreads at ${DowBoard.nameFor(locationId, false)} to $targetName. " +
                "${next.first.name} must choose: Kill to stop the chain, or Roll Exposure (blank saves them; any other face kills and spreads again).",
            "BITE",
            key = "BITE_SPREAD_DECISION",
            args = listOf(next.second.instanceId, next.first.id, locationId),
            actorPlayerId = next.first.id,
        )
        return s
    }

    /** Starts a player-facing bite choice for the lowest-influence survivor at a location. */
    fun beginBiteSpread(state: DowGameState, playerId: String, survivorId: String): DowGameState {
        val player = state.playerById(playerId) ?: return state
        val survivor = player.survivorById(survivorId) ?: return state
        val locationId = survivor.locationId
        val exposureKind = exposureKindFor(state, survivor, DowExposureCause.MOVE)
        val spreadKind = DowDiceSystem.spreadKindFor(state.diceProfile, exposureKind)
        return startBiteSpreadPending(state, locationId, survivorId, spreadKind)
    }

    /**
     * The bitten player's choice. KILL stops the chain without a roll; ROLL may stop on a blank or
     * kill and hand the same choice to the next survivor.
     */
    fun chooseBiteSpread(state: DowGameState, choice: DowBiteChoice, random: Random? = null): DowGameState {
        val pending = state.pendingBite ?: return state
        var s = state
        val ownRng = if (random == null) DowRng(state.rng.seed, state.rng.draws) else null
        val rng: Random = random ?: ownRng!!
        when (choice) {
            DowBiteChoice.KILL -> {
                val targetName = DowContent.survivorById(
                    s.playerById(pending.targetPlayerId)?.survivorById(pending.targetSurvivorId)?.cardId,
                )?.name ?: "The bitten survivor"
                s = killSurvivor(s, pending.targetPlayerId, pending.targetSurvivorId, rng)
                s = log(
                    s,
                    "${s.playerById(pending.targetPlayerId)?.name ?: "The controller"} chooses to sacrifice $targetName. The bite chain stops.",
                    "BITE",
                    key = "BITE_CHAIN_STOP",
                    args = listOf(pending.targetSurvivorId),
                    actorPlayerId = pending.targetPlayerId,
                )
                s = s.copy(pendingBite = null)
            }
            DowBiteChoice.ROLL -> {
                val kind = DowDiceSystem.kind(pending.sourceKindId)
                val face = kind.faces[rng.nextInt(kind.sides)]
                val recorded = recordDieRoll(
                    state = s,
                    kind = kind,
                    face = face,
                    label = "Bite spread",
                    survivorId = pending.targetSurvivorId,
                    playerId = pending.targetPlayerId,
                    spreadDepth = pending.depth,
                    targetSurvivorId = pending.targetSurvivorId,
                )
                s = recorded.first
                if (face.symbol == DowDieSymbol.BLANK) {
                    val savedName = DowContent.survivorById(
                        s.playerById(pending.targetPlayerId)?.survivorById(pending.targetSurvivorId)?.cardId,
                    )?.name ?: "The bitten survivor"
                    s = log(
                        s,
                        "The bite roll is blank. $savedName survives and the chain stops at ${DowBoard.nameFor(pending.locationId, false)}.",
                        "BITE",
                        key = "BITE_CHAIN_STOP",
                        args = listOf(pending.targetSurvivorId),
                        actorPlayerId = pending.targetPlayerId,
                    )
                    s = s.copy(pendingBite = null)
                } else {
                    val candidates = biteSpreadCandidates(s, pending.locationId)
                        .filter { it.second.instanceId != pending.targetSurvivorId }
                    val deadName = DowContent.survivorById(
                        s.playerById(pending.targetPlayerId)?.survivorById(pending.targetSurvivorId)?.cardId,
                    )?.name ?: "The bitten survivor"
                    s = killSurvivor(s, pending.targetPlayerId, pending.targetSurvivorId, rng)
                    s = log(
                        s,
                        "The bite roll is ${face.labelEn.lowercase()}. $deadName is killed and the bite spreads again.",
                        "BITE",
                        key = "BITE_SPREAD",
                        args = listOf(pending.targetSurvivorId, pending.depth.toString()),
                        actorPlayerId = pending.targetPlayerId,
                    )
                    val next = candidates.firstOrNull { (player, survivor) ->
                        val current = s.playerById(player.id)?.survivorById(survivor.instanceId)
                        current != null && !current.isDead
                    }
                    s = if (next == null || s.isOver()) {
                        s.copy(pendingBite = null)
                    } else {
                        val nextName = DowContent.survivorById(next.second.cardId)?.name ?: "a survivor"
                        val spreadState = s.copy(
                            pendingBite = pending.copy(
                                sourceSurvivorId = pending.targetSurvivorId,
                                targetPlayerId = next.first.id,
                                targetSurvivorId = next.second.instanceId,
                                depth = pending.depth + 1,
                                waitingForPlayerId = next.first.id,
                            ),
                        )
                        log(
                            spreadState,
                            "The bite now threatens $nextName at ${DowBoard.nameFor(pending.locationId, false)}. ${next.first.name} must choose: Kill to stop the chain, or Roll Exposure.",
                            "BITE",
                            key = "BITE_SPREAD_DECISION",
                            args = listOf(next.second.instanceId, next.first.id, pending.locationId),
                            actorPlayerId = next.first.id,
                        )
                    }
                }
            }
        }
        return if (ownRng != null) s.copy(rng = ownRng.snapshot()) else s
    }

    /** Pure chain resolution for already-rolled faces: blank stops, every other face kills. */
    fun resolveBiteSpread(
        state: DowGameState,
        locationId: String,
        sourceKindId: String,
        faces: List<DowDieResult>,
    ): DowGameState {
        var s = state
        val rng = DowRng(s.rng.seed, s.rng.draws)
        var depth = 1
        for (result in faces) {
            val next = biteSpreadCandidates(s, locationId).firstOrNull() ?: break
            val kind = DowDiceSystem.kind(result.kindId.ifBlank { sourceKindId })
            val face = kind.face(result.faceId) ?: kind.faces.firstOrNull() ?: break
            val recorded = recordDieRoll(
                state = s,
                kind = kind,
                face = face,
                label = "Bite spread",
                survivorId = next.second.instanceId,
                playerId = next.first.id,
                spreadDepth = depth,
                targetSurvivorId = next.second.instanceId,
            )
            s = recorded.first
            if (face.symbol == DowDieSymbol.BLANK) {
                s = log(
                    s,
                    "The chain stops here. ${DowBoard.nameFor(locationId, false)} goes quiet.",
                    "BITE",
                    key = "BITE_CHAIN_STOP",
                    args = listOf(next.second.instanceId),
                )
                break
            }
            s = killSurvivor(s, next.first.id, next.second.instanceId, rng)
            s = log(
                s,
                "The bite spreads to another survivor.",
                "BITE",
                key = "BITE_SPREAD",
                args = listOf(next.second.instanceId, depth.toString()),
            )
            depth++
        }
        return s.copy(rng = rng.snapshot())
    }

    private fun handleChooseBiteSpread(state: DowGameState, action: DowAction, random: Random): DowActionOutcome {
        val pending = state.pendingBite ?: return reject(state, "No bite is spreading.")
        val choice = when (action.biteChoice?.uppercase()) {
            "KILL" -> DowBiteChoice.KILL
            "ROLL" -> DowBiteChoice.ROLL
            else -> return reject(state, "Choose KILL or ROLL for the bite.")
        }
        val next = chooseBiteSpread(state.copy(pendingBite = pending), choice, random)
        return DowActionOutcome(
            state = next,
            rolls = if (choice == DowBiteChoice.ROLL) next.rollFeed.takeLast(1) else emptyList(),
            gameEnded = next.isOver(),
            newLogEntries = next.log.takeLast(4),
        )
    }

    private fun recordDieRoll(
        state: DowGameState,
        kind: DowDieKind,
        face: DowDieFace,
        label: String,
        survivorId: String?,
        playerId: String?,
        spreadDepth: Int = 0,
        targetSurvivorId: String? = null,
    ): Pair<DowGameState, DowDiceRoll> {
        val roll = DowDiceRoll(
            label = label,
            values = listOf(face.rank),
            face = DowDiceSystem.legacyFaceName(face.symbol),
            survivorId = survivorId,
            playerId = playerId,
            dieKind = kind.id,
            sides = kind.sides,
            faceId = face.id,
            rank = face.rank,
            spreadDepth = spreadDepth,
            targetSurvivorId = targetSurvivorId,
        )
        return state.copy(
            nextDieSeq = state.nextDieSeq + 1,
            rollFeed = (state.rollFeed + roll).takeLast(60),
        ) to roll
    }

    private fun removeOneWoundToken(
        state: DowGameState,
        ownerId: String,
        survivorId: String,
        optionIndex: Int = -1,
    ): DowGameState {
        val player = state.playerById(ownerId) ?: return state
        val survivor = player.survivorById(survivorId) ?: return state
        if (survivor.isDead || survivor.totalWounds() <= 0) return state
        fun heal(sv: DowSurvivorState, preferred: Int): DowSurvivorState = when {
            preferred == 1 && sv.frostbite > 0 -> sv.copy(frostbite = sv.frostbite - 1)
            preferred == 2 && sv.despair > 0 -> sv.copy(despair = (sv.despair - 1).coerceAtLeast(0))
            preferred == 0 && sv.wounds > 0 -> sv.copy(wounds = sv.wounds - 1)
            preferred == -1 && sv.wounds > 0 -> sv.copy(wounds = sv.wounds - 1)
            preferred == -1 && sv.frostbite > 0 -> sv.copy(frostbite = sv.frostbite - 1)
            preferred == -1 && sv.despair > 0 -> sv.copy(despair = (sv.despair - 1).coerceAtLeast(0))
            preferred != -1 && sv.wounds > 0 -> sv.copy(wounds = sv.wounds - 1)
            preferred != -1 && sv.frostbite > 0 -> sv.copy(frostbite = sv.frostbite - 1)
            else -> sv.copy(despair = (sv.despair - 1).coerceAtLeast(0))
        }
        var s = updateSurvivor(state, ownerId, survivorId) { heal(it, optionIndex) }
        val after = s.playerById(ownerId)
        if (after != null) {
            s = replacePlayer(s, after.copy(stats = after.stats.copy(woundsHealed = after.stats.woundsHealed + 1)))
        }
        return s
    }

    private fun isBookCard(item: DowItemDef?): Boolean {
        if (item == null) return false
        val name = item.name.lowercase()
        return item.id.lowercase().contains("book") || name.contains("book") || name.contains("manual") ||
            name.contains("journal") || name.contains("guide")
    }

    private fun isOutsiderCard(item: DowItemDef?): Boolean {
        if (item == null) return false
        val name = item.name.lowercase()
        return item.kind == DowItemKind.SURVIVOR || name.contains("refugee") || name.contains("orphan") ||
            name.contains("outsider") || item.id.lowercase().contains("outsider")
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
        if (survivor.cardId == "rohan_patil" && amount > 0) {
            val rohanOwner = s.playerById(playerId)
            val dice = rohanOwner?.let { diceFor(it) }.orEmpty()
            val idx = dice.indices.filter { !dice[it].spent }.minByOrNull { dice[it].rank }
            if (rohanOwner != null && idx != null) {
                val old = dice[idx]
                val kind = DowDiceSystem.kind(old.kindId)
                val face = kind.faces[random.nextInt(kind.faces.size)]
                val rerolled = dice.toMutableList().also { it[idx] = old.copy(faceId = face.id, rank = face.rank) }
                s = replacePlayer(s, withDice(s.playerById(playerId)!!, rerolled))
                s = log(s, "Rohan Patil is wounded and rerolls an action die (${old.rank} → ${face.rank}).", "ABILITY", actorPlayerId = playerId)
            }
        }
        val updated = s.playerById(playerId)?.survivorById(survivorId)
        if (!skipKill && updated != null && updated.totalWounds() >= updated.woundLimit.coerceAtLeast(1)) {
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
            survivors = player.survivors.map {
                if (it.instanceId == survivorId) {
                    it.copy(isDead = true, isLeader = false, equippedItemIds = emptyList())
                } else {
                    it
                }
            },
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
        s = log(
            s,
            "${DowContent.survivorById(survivor.cardId)?.name ?: "A survivor"} is killed at ${DowBoard.nameFor(locationId, false)}.",
            "DEATH",
            actorPlayerId = playerId,
        )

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
                    s = replacement.first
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
                    s = applySurvivorEnteredPlayHook(s, replacement.second)
                    s = log(s, "${player.name} finds a new survivor: ${DowContent.survivorById(replacement.second.cardId)?.name}.", "SURVIVOR")
                } else {
                    s = replacePlayer(s, s.playerById(playerId)!!.copy(isEliminated = true))
                }
            }
        }
        return s
    }

    private fun addZombieToColony(state: DowGameState, random: Random): DowGameState {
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
        s = killLowestInfluenceAt(s, DowBoard.COLONY_ID, null, random)
        return log(s, "The colony is overrun!", "ZOMBIE", key = "OVERRUN")
    }

    private fun addZombieToLocation(state: DowGameState, locationId: String, random: Random): DowGameState {
        if (locationId == DowBoard.COLONY_ID) return addZombieToColony(state, random)
        val location = state.locations[locationId] ?: return state
        if (location.traps > 0) {
            val trapped = state.copy(locations = state.locations + (locationId to location.copy(traps = location.traps - 1)))
            return log(
                trapped,
                "An explosive trap detonates at ${DowBoard.nameFor(locationId, false)} and destroys the entering zombie.",
                "ABILITY",
                key = "TRAP_TRIGGER",
                args = listOf(locationId),
            )
        }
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
        return log(s, "${DowBoard.nameFor(locationId, false)} is overrun!", "ZOMBIE", key = "OVERRUN", args = listOf(locationId))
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
        if (locationId == DowBoard.COLONY_ID && s.colony.inCareCount() > 0) {
            s = removeHelpless(s, 1)
            s = changeMorale(s, -1, "A helpless survivor is lost")
            return log(s, "A helpless survivor is killed at the colony.", "DEATH", key = "HELPLESS_LOST")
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

    private fun inferMoraleSource(reason: String): String {
        val lower = reason.lowercase()
        return when {
            lower.startsWith("crisis") -> DowMoraleSourceTypes.CRISIS
            lower.contains("starvation") -> DowMoraleSourceTypes.STARVATION
            lower.contains("waste") -> DowMoraleSourceTypes.WASTE
            lower.contains("survivor") || lower.contains("helpless") || lower.contains("died") -> DowMoraleSourceTypes.SURVIVOR_DEATH
            lower.contains("crossroads") -> DowMoraleSourceTypes.CROSSROADS
            lower.startsWith("panic") -> DowMoraleSourceTypes.PANIC
            lower.contains("improvement") || lower.contains("radio tower") -> DowMoraleSourceTypes.IMPROVEMENT
            lower.contains("exile") -> DowMoraleSourceTypes.EXILE
            else -> DowMoraleSourceTypes.OTHER
        }
    }

    private fun translateMoraleReasonFa(reason: String, source: String): String = when (source) {
        DowMoraleSourceTypes.STARVATION -> "قحطی و کمبود غذا"
        DowMoraleSourceTypes.WASTE -> "انباشت زباله در مستعمره"
        DowMoraleSourceTypes.SURVIVOR_DEATH -> if (reason.lowercase().contains("helpless")) "از دست رفتن یک بی‌پناه" else "مرگ یک بازمانده"
        DowMoraleSourceTypes.CROSSROADS -> "رویداد چهارراه"
        DowMoraleSourceTypes.PANIC -> "کارت وحشت مستعمره"
        DowMoraleSourceTypes.IMPROVEMENT -> "پیشرفت مستعمره"
        DowMoraleSourceTypes.EXILE -> "تبعید بازیکنان بی‌گناه"
        DowMoraleSourceTypes.CRISIS -> reason
        else -> reason
    }

    private fun changeMorale(
        state: DowGameState,
        delta: Int,
        reason: String,
        source: String? = null,
        reasonFa: String? = null,
    ): DowGameState {
        if (delta == 0 || state.isOver()) return state
        var working = state
        if (delta < 0) {
            val kumar = state.allSurvivors().firstOrNull { (_, sv) ->
                sv.cardId == "kumar_sen" && !sv.isDead && !sv.abilityUsedThisRound
            }
            if (kumar != null) {
                val (owner, sv) = kumar
                val rng = DowRng(state.rng.seed, state.rng.draws)
                val roll = rng.nextInt(1, 7)
                working = state.copy(rng = rng.snapshot())
                working = updateSurvivor(working, owner.id, sv.instanceId) { it.copy(abilityUsedThisRound = true) }
                working = log(working, "Kumar Sen rolls $roll to hold the colony together.", "ABILITY", actorPlayerId = owner.id)
                if (roll >= 4) {
                    return log(
                        working,
                        "Kumar Sen prevents the morale loss from $reason.",
                        "MORALE",
                        actorPlayerId = owner.id,
                    )
                }
            }
        }
        val before = working.colony.morale
        val next = (before + delta).coerceIn(0, 10)
        if (next == before) return working
        val resolvedSource = source ?: inferMoraleSource(reason)
        val resolvedFa = reasonFa ?: translateMoraleReasonFa(reason, resolvedSource)
        val record = DowMoraleEventRecord(
            id = "morale_r${working.round}_${working.nextLogSeq}_${working.moraleHistory.size}",
            round = working.round,
            delta = next - before,
            moraleBefore = before,
            moraleAfter = next,
            source = resolvedSource,
            reasonEn = reason,
            reasonFa = resolvedFa,
        )
        var s = log(
            working.copy(
                colony = working.colony.copy(morale = next),
                moraleHistory = (working.moraleHistory + record).takeLast(60),
            ),
            "$reason (${if (delta > 0) "+" else ""}$delta morale)",
            "MORALE",
        )
        if (next <= 0) s = finishGame(s, DowVictoryType.COLONY_COLLAPSED)
        return s
    }

    /**
     * Automatic Crossroads watch entry point used by the ViewModel after turn and action
     * transitions:
     * - Draws a fresh Crossroads watch card if none is armed (reshuffling discard if empty) when
     *   [drawIfMissing] is true; mid-turn actions pass false so a resolved card never redraws.
     * - Evaluates live tabletop criteria on the armed card; if criteria are already met,
     *   promotes it to `activeCrossroads` so the parchment Event Modal opens immediately.
     */
    fun drawOrEvaluateCrossroadsWatch(
        state: DowGameState,
        selectedSurvivorId: String? = null,
        rng: Random? = null,
        drawIfMissing: Boolean = true,
    ): DowActionOutcome {
        if (!state.settings.crossroadsEnabled) {
            return reject(state, "Crossroads deck is disabled for this match.")
        }
        if (state.activeCrossroads != null) {
            return DowActionOutcome(state = state, triggeredCrossroadsId = state.activeCrossroads.cardId)
        }
        val active = state.activePlayer() ?: return reject(state, "No active player.")
        val random = rng ?: DowRng(state.rng.seed, state.rng.draws)
        var s = state

        if (s.drawnCrossroadsId == null) {
            // Mid-turn actions only re-evaluate the armed card. A fresh watch card is drawn at
            // turn start (or match start), never immediately after a resolved Crossroads.
            if (!drawIfMissing) return DowActionOutcome(state = state)
            if (s.crossroadsDeck.isEmpty() && s.crossroadsDiscard.isNotEmpty()) {
                s = s.copy(
                    crossroadsDeck = s.crossroadsDiscard.shuffled(random),
                    crossroadsDiscard = emptyList(),
                )
            }
            val nextId = s.crossroadsDeck.firstOrNull()
                ?: return reject(state, "No Crossroads cards remain in the deck.")
            s = s.copy(
                crossroadsDeck = s.crossroadsDeck.drop(1),
                drawnCrossroadsId = nextId,
            )
        }

        val armedCard = DowContent.crossroadsById(s.drawnCrossroadsId)
        if (armedCard != null) {
            val eval = DowCrossroadsEngine.evaluateLiveBoardWatch(s, armedCard, selectedSurvivorId)
            if (eval.matched) {
                s = s.copy(
                    activeCrossroads = buildActiveCrossroads(
                        state = s,
                        card = armedCard,
                        playerId = active.id,
                        triggeredByAction = eval.criteria.triggerType.name,
                        triggerSurvivorId = selectedSurvivorId,
                        triggerLocationId = selectedSurvivorId?.let { active.survivorById(it)?.locationId },
                    ),
                )
                s = log(
                    s,
                    if (armedCard.vote) {
                        "Crossroads triggered: ${armedCard.titleEn} by ${active.name}. The table must vote on the outcome."
                    } else {
                        "Crossroads triggered: ${armedCard.titleEn} by ${active.name}. ${active.name} must choose the path."
                    },
                    "CROSSROADS",
                )
            }
        }
        if (random is DowRng) {
            s = s.copy(rng = random.snapshot())
        }
        return DowActionOutcome(
            state = s,
            triggeredCrossroadsId = s.activeCrossroads?.cardId,
            newLogEntries = s.log.takeLast(2),
        )
    }

    private fun triggerCrossroads(state: DowGameState, context: DowCrossroadsTriggerContext): DowGameState {
        if (!state.settings.crossroadsEnabled) return state
        if (state.activeCrossroads != null) return state
        val cardId = state.drawnCrossroadsId ?: return state
        val card = DowContent.crossroadsById(cardId) ?: return state
        val eval = DowCrossroadsEngine.evaluateActionTrigger(state, card, context)
        if (!eval.matched) return state
        val activePlayer = state.activePlayer()
        val activePlayerId = activePlayer?.id ?: ""
        var s = state.copy(
            activeCrossroads = buildActiveCrossroads(
                state = state,
                card = card,
                playerId = activePlayerId,
                triggeredByAction = context.actionType,
                triggerSurvivorId = context.survivorId,
                triggerLocationId = context.locationId,
            ),
        )
        s = log(
            s,
            if (card.vote) {
                "Crossroads: ${card.titleEn} (triggered by ${context.actionType}). The table must vote on the outcome."
            } else {
                "Crossroads: ${card.titleEn} (triggered by ${context.actionType}). ${activePlayer?.name ?: "The active player"} must choose the path."
            },
            "CROSSROADS",
        )
        return s
    }

    private fun buildActiveCrossroads(
        state: DowGameState,
        card: DowCrossroadsDef,
        playerId: String,
        triggeredByAction: String,
        triggerSurvivorId: String? = null,
        triggerLocationId: String? = null,
    ): DowActiveCrossroads {
        val voters = if (card.vote) {
            state.players.filter { !it.isEliminated && !it.isExiled }.map { it.id }
        } else {
            emptyList()
        }
        return DowActiveCrossroads(
            cardId = card.id,
            playerId = playerId,
            triggeredByAction = triggeredByAction,
            waitingFor = voters,
            triggerSurvivorId = triggerSurvivorId,
            triggerLocationId = triggerLocationId,
        )
    }

    private fun handleCastCrossroadsVote(
        state: DowGameState,
        active: DowActiveCrossroads,
        card: DowCrossroadsDef,
        action: DowAction,
        random: Random,
    ): DowActionOutcome {
        val voter = state.playerById(action.senderId)
            ?: return reject(state, "Only a player at the table may vote on this Crossroads.")
        val waiting = state.crossroadsWaitingFor(active)
        if (voter.id !in waiting) {
            return reject(state, "You have already voted on this Crossroads.")
        }
        val optionIndex = action.optionIndex
        if (optionIndex !in card.options.indices) {
            return reject(state, "Choose one of the story options.")
        }
        val votes = active.votes + (voter.id to optionIndex)
        val remaining = waiting - voter.id
        var s = state.copy(
            activeCrossroads = active.copy(votes = votes, waitingFor = remaining),
        )
        val honiahakaDouble = voter.livingSurvivors().any { it.cardId == "honiahaka" } &&
            s.colony.inCareCount() >= 2
        s = log(
            s,
            "${voter.name} cast a vote on Crossroads: ${card.titleEn}." +
                if (honiahakaDouble) " Honiahaka's vote counts as 2 votes." else "",
            "CROSSROADS",
            actorPlayerId = voter.id,
        )
        if (remaining.isNotEmpty()) {
            return DowActionOutcome(
                state = s,
                newLogEntries = s.log.takeLast(2),
            )
        }
        // Tally the table vote; ties are broken by the first player's vote (matching Exile votes).
        val counts = card.options.indices.associateWith { index ->
            votes.entries.filter { it.value == index }.sumOf { (voterId, _) ->
                val voter = s.playerById(voterId)
                val doubleVote = voter != null &&
                    voter.livingSurvivors().any { it.cardId == "honiahaka" } &&
                    s.colony.inCareCount() >= 2
                if (doubleVote) 2 else 1
            }
        }
        val maxVotes = counts.values.maxOrNull() ?: 0
        val tied = counts.filterValues { it == maxVotes }.keys.sorted()
        val firstPlayerId = s.firstPlayer()?.id
        val chosenIndex = if (tied.size == 1) {
            tied.first()
        } else {
            votes[firstPlayerId]?.takeIf { it in tied } ?: tied.firstOrNull() ?: optionIndex
        }
        val voterNames = votes.keys.mapNotNull { id -> s.playerById(id)?.let { id to it.name } }.toMap()
        return handleResolveCrossroads(
            state = s,
            optionIndex = chosenIndex,
            survivorId = active.triggerSurvivorId ?: action.survivorId,
            random = random,
            votes = votes,
            voterNames = voterNames,
            viaVote = true,
        )
    }

    private fun handleResolveCrossroads(
        state: DowGameState,
        optionIndex: Int,
        survivorId: String?,
        random: Random,
        votes: Map<String, Int> = emptyMap(),
        voterNames: Map<String, String> = emptyMap(),
        viaVote: Boolean = false,
    ): DowActionOutcome {
        val active = state.activeCrossroads ?: return reject(state, "No crossroads is active.")
        val card = DowContent.crossroadsById(active.cardId) ?: return reject(state, "The crossroads card is missing.")
        val option = card.options.getOrNull(optionIndex) ?: return reject(state, "Choose one of the story options.")
        var s = state.copy(activeCrossroads = null, drawnCrossroadsId = null, crossroadsDiscard = (state.crossroadsDiscard + card.id).takeLast(40))
        val player = s.playerById(active.playerId) ?: return reject(state, "The active player is gone.")
        val survivor = player.survivorById(active.triggerSurvivorId ?: survivorId) ?: player.livingSurvivors().firstOrNull()
        fun weightedCount(index: Int): Int = votes.entries.filter { it.value == index }.sumOf { (voterId, _) ->
            val voter = s.playerById(voterId)
            val doubleVote = voter != null && voter.livingSurvivors().any { it.cardId == "honiahaka" } &&
                s.colony.inCareCount() >= 2
            if (doubleVote) 2 else 1
        }
        val tallyText = if (viaVote) {
            card.options.indices.joinToString(" · ") { index ->
                val letter = if (index == 0) "A" else "B"
                "$letter ${weightedCount(index)}"
            }
        } else {
            ""
        }
        val resolutionTextEn = if (viaVote) {
            "Crossroads vote resolved: ${card.titleEn} — option ${if (optionIndex == 0) "A" else "B"} (${option.labelEn}) won ($tallyText). ${option.resultEn}"
        } else {
            "${player.name} chose ${option.labelEn} for Crossroads ${card.titleEn}. ${option.resultEn}"
        }
        s = log(s, resolutionTextEn, "CROSSROADS", actorPlayerId = player.id)
        val resolutionRecord = DowCrossroadsResolutionRecord(
            id = "xr_${card.id}_${s.nextLogSeq}",
            round = s.round,
            cardId = card.id,
            actorPlayerId = player.id,
            actorName = player.name,
            optionIndex = optionIndex,
            optionLabelEn = option.labelEn,
            optionLabelFa = option.labelFa,
            resultEn = option.resultEn,
            resultFa = option.resultFa,
            viaVote = viaVote,
            votes = votes,
            voterNames = voterNames,
        )
        s = s.copy(crossroadsHistory = (s.crossroadsHistory + resolutionRecord).takeLast(40))
        option.effects.forEach { effect ->
            s = applyCrossroadsEffect(
                state = s,
                player = player,
                survivor = survivor,
                effect = effect,
                random = random,
                triggerLocationId = active.triggerLocationId,
                cardId = card.id,
            )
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
        triggerLocationId: String? = null,
        cardId: String? = null,
    ): DowGameState {
        var s = state
        val locationId = triggerLocationId ?: survivor?.locationId ?: DowBoard.COLONY_ID
        when (effect.type) {
            DowEffectType.MORALE -> s = changeMorale(s, effect.value, "Crossroads")
            DowEffectType.RAISE_MORALE -> s = changeMorale(s, effect.value, "Crossroads")
            DowEffectType.FOOD -> s = s.copy(colony = s.colony.copy(food = (s.colony.food + effect.value).coerceAtLeast(0)))
            DowEffectType.ZOMBIES_LOCATION -> repeat(effect.value) { s = addZombieToLocation(s, locationId, random) }
            DowEffectType.ZOMBIES_COLONY -> repeat(effect.value) { s = addZombieToColony(s, random) }
            DowEffectType.HELPLESS -> s = addHelpless(s, effect.value, sourceCardId = null, random = random)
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
                    s = resolveExposureInto(s, player.id, survivor.instanceId, DowExposureCause.CROSSROADS, random, null, rolls)
                    s = s.copy(eventFeed = s.eventFeed + rolls)
                }
            }
            DowEffectType.EXPOSURE_ALL -> s.survivorsAt(locationId).forEach { (p, sv) ->
                repeat(effect.value) {
                    val rolls = mutableListOf<DowDiceRoll>()
                    s = resolveExposureInto(s, p.id, sv.instanceId, DowExposureCause.CROSSROADS, random, null, rolls)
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
                if (target != null) s = addDespairToSurvivor(s, player.id, target.instanceId, effect.value, random)
            }
            DowEffectType.NOISE -> {
                if (locationId == DowBoard.COLONY_ID) {
                    s = s.copy(colony = s.colony.copy(noise = (s.colony.noise + effect.value).coerceAtMost(6)))
                } else {
                    s.locations[locationId]?.let { l ->
                        s = s.copy(locations = s.locations + (locationId to l.copy(noise = (l.noise + effect.value).coerceAtMost(3))))
                    }
                }
                s = checkAndArmPanic(s, player.id)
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
                    // Spend the first unspent die in the canonical dice list. Updating only the
                    // legacy unusedDice/usedDice mirrors left `dice` stale, so takeDie() could
                    // later consume a die the UI had already shown as spent.
                    val dice = diceFor(p)
                    val index = dice.indexOfFirst { !it.spent }
                    if (index >= 0) {
                        val spent = dice.toMutableList().also { it[index] = it[index].copy(spent = true) }
                        replacePlayer(s, withDice(p, spent))
                    } else {
                        s
                    }
                }
            }
            DowEffectType.KILL_SURVIVOR -> {
                val target = player.livingSurvivors().randomOrNull(random)
                if (target != null) s = killSurvivor(s, player.id, target.instanceId, random)
            }
            DowEffectType.REMOVE_WASTE -> s = s.copy(colony = s.colony.copy(waste = s.colony.waste.drop(effect.value)))
            DowEffectType.REMOVE_DESPAIR -> {
                val requiredLocationId = when (cardId) {
                    "welcome_home" -> DowBoard.COLONY_ID
                    "dying_wish" -> locationId
                    else -> null
                }
                val target = if (requiredLocationId != null) {
                    player.livingSurvivors().firstOrNull { it.locationId == requiredLocationId && it.despair > 0 }
                } else {
                    player.livingSurvivors().firstOrNull { it.despair > 0 }
                }
                if (target != null) {
                    s = updateSurvivor(s, player.id, target.instanceId) {
                        it.copy(despair = (it.despair - effect.value).coerceAtLeast(0))
                    }
                }
            }
            DowEffectType.EXILE_TARGET -> {
                if (!s.isCoop() && !s.settings.isPrisonersDilemma() && !player.isExiled && !player.isEliminated && s.pendingExile == null) {
                    val initiator = s.players.firstOrNull { !it.isEliminated && !it.isExiled && it.id != player.id }
                    if (initiator != null) {
                        val voters = s.players.filter { !it.isEliminated && !it.isExiled }
                        val votes = mutableMapOf<String, Boolean>()
                        val waiting = mutableListOf<String>()
                        voters.forEach { voter ->
                            if (voter.isBot) {
                                votes[voter.id] = botExileVote(s, voter, player)
                            } else {
                                waiting += voter.id
                            }
                        }
                        s = s.copy(
                            pendingExile = DowPendingExile(
                                targetPlayerId = player.id,
                                initiatorId = initiator.id,
                                votes = votes,
                                waitingFor = waiting,
                                reason = "CROSSROADS_EXILE",
                            ),
                        )
                        s = log(s, "A Crossroads crisis forces an Exile Council vote on ${player.name}.", "VOTE")
                        if (waiting.isEmpty()) s = resolveExileVote(s, random).first
                    }
                }
            }
            DowEffectType.NOTHING -> Unit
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
        val goalMet = when {
            objective.id == "betray_colony_fails" -> state.colony.morale <= 0 && player.livingSurvivors().size >= 2
            objective.id == "secret_clean_waste_2" -> progress < objective.goal.target
            objective.id == "secret_no_wounds" -> player.livingSurvivors().isNotEmpty() && player.livingSurvivors().all { it.totalWounds() == 0 }
            objective.goal.atMost -> progress <= objective.goal.target
            else -> progress >= objective.goal.target
        }
        val mainComplete = evaluateMainObjective(state).complete
        val colonyFailed = state.colony.morale <= 0
        val complete = when {
            objective.isBetrayal -> colonyFailed && goalMet
            objective.goal.type == DowGoalType.COLONY_FAILED ||
                objective.goal.type == DowGoalType.ZOMBIES_LOCATION ||
                objective.goal.type == DowGoalType.WASTE_CARDS ||
                objective.goal.type == DowGoalType.SURVIVOR_DEATHS ||
                objective.goal.type == DowGoalType.CRISIS_FAILURES ||
                objective.goal.type == DowGoalType.FOOD_HELD -> if (objective.requiresMainObjective) goalMet && mainComplete else goalMet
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
                val ids = p.hand + p.livingSurvivors().flatMap { it.equippedItemIds }
                ids.sumOf { id ->
                    val item = DowContent.itemById(id) ?: return@sumOf 0
                    item.symbols.count { it in goal.symbols }
                }
            }
        }
        DowGoalType.SURVIVE_ROUNDS -> state.round
        DowGoalType.POPULATION -> if (isMain) {
            state.survivorsAt(DowBoard.COLONY_ID).size + state.colony.inCareCount()
        } else {
            player?.livingSurvivors()?.size ?: 0
        }
        DowGoalType.SEARCHES -> if (isMain) state.players.sumOf { it.stats.searches } else player?.stats?.searches ?: 0
        DowGoalType.CLEAN_WASTE -> if (isMain) state.players.sumOf { it.stats.wasteCleaned } else player?.stats?.wasteCleaned ?: 0
        DowGoalType.MORALE_AT_LEAST -> state.colony.morale
        DowGoalType.EXILE_BETRAYER -> if (player?.isBetrayer == true) {
            state.players.count { it.isExiled && it.id != player.id }
        } else {
            state.players.count { it.isExiled && it.id != player?.id }
        }
        DowGoalType.COLONY_FAILED -> if (state.colony.morale <= 0) 1 else 0
        DowGoalType.SURVIVOR_DEATHS -> state.totalSurvivorsLost + state.totalHelplessLost
        DowGoalType.CRISIS_FAILURES -> state.crisisFailures
        DowGoalType.WASTE_CARDS -> state.colony.waste.size
        DowGoalType.BETRAYAL_AND_SURVIVE -> if (state.colony.morale <= 0) player?.livingSurvivors()?.size ?: 0 else 0
        DowGoalType.RIVAL_MORALE -> 0
        DowGoalType.MAIN_OBJECTIVE -> if (evaluateMainObjective(state).complete) 1 else 0
        DowGoalType.FOOD_HELD -> player?.hand.orEmpty().count { id ->
            val item = DowContent.itemById(id)
            item != null && (DowSymbol.FOOD in item.symbols || item.kind == DowItemKind.FOOD)
        }
        DowGoalType.ZOMBIES_LOCATION -> state.colony.entranceZombies.sum()
    }

    /** Combat-strength contribution. Warring Colonies standard is +1; Marcus adds +2. */
    fun combatStrength(state: DowGameState, player: DowPlayerState, survivor: DowSurvivorState): Int =
        if (survivor.cardId == "marcus_johnson" && !survivor.isDead) 2 else 1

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

    /**
     * Total card draws already made by [playerId] at [locationId] this turn (the first
     * die-spending search counts as 1), or null when that player has not searched there yet.
     * The UI uses this to show "Draw another (N of 4)" only after a resolved search.
     */
    fun searchDrawsUsedThisTurn(state: DowGameState, playerId: String, locationId: String): Int? =
        state.repeatSearchDraws[searchDrawKey(playerId, locationId)]?.plus(1)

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
        if (def.id == "john_price" && survivor.locationId != DowBoard.COLONY_ID) {
            val copied = state.allSurvivors().filter { (_, sv) ->
                sv.instanceId != survivor.instanceId && !sv.isDead && sv.locationId == survivor.locationId
            }.any { (_, sv) ->
                val other = DowContent.survivorById(sv.cardId) ?: return@any false
                if (other.abilityKind != kind) return@any false
                if (other.abilityCost > 0 || other.abilityNeedsCard) return@any false
                if (requireLocation && other.tags.isNotEmpty()) {
                    val tag = other.tags.first()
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
                    survivor.locationId == expected
                } else true
            }
            if (copied) return true
        }
        if (def.abilityKind != kind) return false
        if (def.abilityCost > 0 || def.abilityNeedsCard) return false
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

    /** Public pre-flight check shared by the bot AI and UI. */
    fun abilityReady(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
        definition: DowSurvivorDef,
    ): Boolean = definition.isManualAbility && !definition.isAbilitySpent(survivor) &&
        abilityCanChange(state, player, survivor, definition)

    /** Pre-flight check so an ability cost is never charged for a no-op. */
    private fun abilityCardEligible(definition: DowSurvivorDef, item: DowItemDef): Boolean {
        val wanted = definition.abilityCardKind
        if (item.kind == DowItemKind.EXPERIMENT) return false
        return when (wanted) {
            null -> true
            else -> item.kind == wanted
        }
    }

    private fun abilityCanChange(
        state: DowGameState,
        player: DowPlayerState,
        survivor: DowSurvivorState,
        definition: DowSurvivorDef,
    ): Boolean {
        if (definition.abilityNeedsCard) {
            val hasCard = player.hand.any { id -> DowContent.itemById(id)?.let { abilityCardEligible(definition, it) } == true }
            if (!hasCard) return false
        }
        if (definition.id == "fernanda_suarez") {
            if (survivor.abilityUsedThisGame || state.colony.morale >= 10) return false
            return diceFor(player).count { !it.spent } >= 2
        }
        val locationId = survivor.locationId
        val location = state.locations[locationId]
        val zombiesHere = if (locationId == DowBoard.COLONY_ID) {
            state.colony.entranceZombies.sum()
        } else {
            (location?.zombies ?: 0) + (location?.specialZombies ?: 0)
        }
        return when (definition.abilityKind) {
            DowAbilityKind.FREE_BARRICADE ->
                if (locationId == DowBoard.COLONY_ID) {
                    state.colony.entranceZombies.indices.any {
                        state.colony.entranceZombies[it] + state.colony.entranceBarricades[it] < 3
                    }
                } else {
                    location != null && location.zombies + location.specialZombies + location.barricades < 3
                }
            DowAbilityKind.KILL_ZOMBIES -> when (definition.id) {
                "bev_russell" -> locationId == DowBoard.COLONY_ID && state.colony.inCareCount() > 0 && zombiesHere > 0
                "maria_lopez" -> locationId == DowBoard.SCHOOL && zombiesHere > 0
                "rosa_rodriguez" -> locationId != DowBoard.COLONY_ID && (zombiesHere > 0 || (location?.bandits ?: 0) > 0)
                "enforcer_the" -> locationId != DowBoard.COLONY_ID && zombiesHere > 0
                "lily_mae" -> locationId != DowBoard.COLONY_ID && location != null && location.traps < 3
                "kevin_jackson" -> state.colony.entranceZombies.sum() > 0 ||
                    state.locations.values.any { it.zombies + it.specialZombies + it.bandits > 0 }
                "anita_wallace" -> zombiesHere > 0 || state.allSurvivors().any { it.second.locationId == locationId && !it.second.isDead }
                "thomas_heart" -> state.colony.entranceZombies.sum() > 0
                else -> zombiesHere > 0
            }
            DowAbilityKind.HEAL_WOUND -> when (definition.id) {
                "derek_yoshida" -> state.colony.food >= 1 && player.livingSurvivors().any { it.totalWounds() > 0 }
                "gia_najjar" -> state.allSurvivors().any {
                    !it.second.isDead && it.second.locationId == DowBoard.COLONY_ID && it.second.totalWounds() > 0
                }
                "olivia_brown" -> state.allSurvivors().any {
                    !it.second.isDead && it.second.locationId == locationId && it.second.totalWounds() > 0
                }
                else -> state.allSurvivors().any {
                    !it.second.isDead && it.second.locationId == locationId && it.second.totalWounds() > 0
                }
            }
            DowAbilityKind.REMOVE_DESPAIR -> when (definition.id) {
                "cole_winters" -> state.allSurvivors().any {
                    it.second.locationId == locationId && !it.second.isDead && it.second.totalWounds() > 0
                }
                "father_fitzpatrick" -> state.allSurvivors().any {
                    it.second.locationId == locationId && !it.second.isDead && it.second.despair > 0
                } && diceFor(player).any { !it.spent && it.rank >= (definition.abilityCost.coerceAtLeast(1)) }
                else -> player.survivors.any { !it.isDead && it.despair > 0 }
            }
            DowAbilityKind.ATTACK_NO_EXPOSURE ->
                if (definition.id == "ruckus_burley") zombiesHere > 0 else true
            DowAbilityKind.GAIN_FOOD -> if (definition.id == "scott_wheeler") {
                state.colony.bullets > 0 || state.colony.food > 0
            } else true
            DowAbilityKind.GAIN_MORALE -> state.colony.morale < 10
            DowAbilityKind.SACRIFICE_MORALE -> !survivor.isDead && state.colony.morale < 10
            DowAbilityKind.EXTRA_MOVE -> if (definition.id == "rodney_smith") {
                survivor.movedThisTurn || zombiesHere > 0
            } else {
                survivor.movedThisTurn
            }
            DowAbilityKind.REROLL_DIE -> {
                val unspent = diceFor(player).filter { !it.spent }
                when (definition.id) {
                    "bernadette_wilson" -> survivor.isLeader && unspent.any { it.rank < DowDiceSystem.maxRank(it.kindId) }
                    "brian_lee" -> unspent.any { it.rank < DowDiceSystem.maxRank(it.kindId) }
                    else -> unspent.isNotEmpty()
                }
            }
            DowAbilityKind.REROLL_DICE -> diceFor(player).any { !it.spent }
            DowAbilityKind.DRAW_ITEM -> when (definition.id) {
                "sophie_robinson" -> state.locations.values.any { it.itemDeck.isNotEmpty() }
                "emma_han", "gabriel_diaz" -> locationId != DowBoard.COLONY_ID && (location?.itemDeck?.isNotEmpty() == true)
                "alfonso_ortega" -> state.colony.food >= 2 &&
                    player.livingSurvivors().any { it.locationId == DowBoard.COLONY_ID } &&
                    state.locations.values.any { loc ->
                        loc.itemDeck.any { id ->
                            val item = DowContent.itemById(id)
                            item != null && (item.kind == DowItemKind.WEAPON || DowSymbol.WEAPON in item.symbols)
                        }
                    }
                else -> locationId != DowBoard.COLONY_ID && (location?.itemDeck?.isNotEmpty() == true)
            }
            DowAbilityKind.CRISIS_STUDY -> if (definition.id == "meryl_wolfe") {
                state.crisisContributions.any { it.itemIds.isNotEmpty() }
            } else {
                state.crisisDeck.isNotEmpty()
            }
            DowAbilityKind.REMOVE_NOISE -> if (definition.id == "elijah_jordan") {
                val noise = location?.noise ?: 0
                locationId != DowBoard.COLONY_ID && noise > 0 && state.locations.keys.any { key ->
                    key != locationId && key != DowBoard.COLONY_ID &&
                        state.locations.getValue(key).noise + noise <= MAX_LOCATION_NOISE
                }
            } else {
                locationId != DowBoard.COLONY_ID && (location?.noise ?: 0) > 0
            }
            DowAbilityKind.CLEAN_WASTE_BONUS -> state.colony.waste.isNotEmpty()
            DowAbilityKind.IMPROVEMENT -> state.colony.improvements.any { !it.completed }
            DowAbilityKind.INSPECT_HAND -> if (definition.id == "annaleigh_chan") {
                state.players.any { it.id != player.id && !it.isEliminated && it.hand.isNotEmpty() }
            } else {
                state.players.any { target ->
                    target.id != player.id && !target.isEliminated && target.hand.isNotEmpty() &&
                        target.livingSurvivors().any { it.locationId == locationId }
                }
            }
            DowAbilityKind.STEAL_CARD -> state.players.any {
                it.id != player.id && !it.isEliminated && !it.isExiled && it.hand.isNotEmpty()
            }
            DowAbilityKind.MOVE_ZOMBIES -> state.locations.any { (srcId, src) ->
                srcId != DowBoard.COLONY_ID && src.zombies > 0 && state.locations.any { (dstId, dst) ->
                    dstId != srcId && dstId != DowBoard.COLONY_ID && !destinationIsFull(state, dstId) &&
                        dst.zombies + dst.specialZombies + dst.barricades < 3
                }
            }
            DowAbilityKind.GIFT_EXCHANGE -> player.hand.any { DowContent.itemById(it)?.kind == DowItemKind.JUNK } &&
                state.players.any { target ->
                    target.id != player.id && !target.isEliminated && !target.isExiled &&
                        target.livingSurvivors().any { it.equippedItemIds.isNotEmpty() }
                }
            else -> true
        }
    }

    /** Food the colony must pay tonight, including completed FOOD_DISCOUNT improvements. */
    fun requiredFood(state: DowGameState): Int {
        val mouths = state.survivorsAt(DowBoard.COLONY_ID).count { it.second.cardId != "kodiak_colby" } +
            state.colony.inCareCount()
        var required = ceil(mouths / 2.0).toInt()
        if (state.allSurvivors().any { it.second.cardId == "rodney_smith" && !it.second.isDead }) required += 1
        state.colony.improvements.filter { it.completed }.forEach { improvement ->
            val def = DowModules.improvementById(improvement.improvementId)
            if (def?.effect == "FOOD_DISCOUNT") required = max(1, required - def.value)
        }
        return required
    }

    /** One good contribution is required from every non-exiled, non-lone-wolf player. */
    fun crisisNeeded(state: DowGameState): Int =
        state.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1)

    /** True when any contributed crisis card is still sealed/redacted for this client. */
    fun hasHiddenCrisisContributions(state: DowGameState): Boolean =
        state.crisisContributions.any { c -> c.itemIds.any { it.startsWith("HIDDEN_CRISIS_") } }

    /** Signed crisis score: matching symbols +1, known non-matching -1, sealed/hidden 0. */
    fun crisisScore(state: DowGameState): Int {
        val crisis = state.currentCrisis() ?: return 0
        return state.crisisContributions.sumOf { contribution ->
            contribution.itemIds.sumOf { id ->
                if (id.startsWith("HIDDEN_CRISIS_")) {
                    0
                } else {
                    val item = DowContent.itemById(id)
                    if (item != null && item.symbols.any { it in crisis.preventSymbols }) 1 else -1
                }
            }
        }
    }

    /** The door the engine will barricade when no entrance index is supplied. */
    fun nextBarricadeDoor(state: DowGameState): Int {
        val zombies = state.colony.entranceZombies
        val barricades = state.colony.entranceBarricades
        val preferred = barricades.indices.maxByOrNull { zombies[it] * 2 - barricades[it] } ?: 0
        return if (zombies[preferred] + barricades[preferred] >= 3) {
            (0 until 6).firstOrNull { zombies[it] + barricades[it] < 3 } ?: preferred
        } else {
            preferred
        }
    }

    private fun placeColonyBarricade(state: DowGameState, entranceIndex: Int): DowGameState {
        val zombies = state.colony.entranceZombies
        val barricades = state.colony.entranceBarricades
        val preferred = entranceIndex.takeIf { it in 0..5 } ?: nextBarricadeDoor(state)
        if (zombies[preferred] + barricades[preferred] >= 3) {
            val fallback = (0 until 6).firstOrNull { zombies[it] + barricades[it] < 3 } ?: return state
            return state.copy(colony = state.colony.copy(entranceBarricades = barricades.toMutableList().also { it[fallback] = it[fallback] + 1 }))
        }
        return state.copy(colony = state.colony.copy(entranceBarricades = barricades.toMutableList().also { it[preferred] = it[preferred] + 1 }))
    }

    private fun addActionDie(state: DowGameState, playerId: String, random: Random): DowGameState {
        val player = state.playerById(playerId) ?: return state
        val kind = DowDiceSystem.kind(DowDiceSystem.profile(state.diceProfile).actionKindId)
        val face = kind.faces[random.nextInt(kind.faces.size)]
        val die = DowDieInstance(
            id = "die_${state.nextDieSeq}",
            kindId = kind.id,
            faceId = face.id,
            rank = face.rank,
            spent = false,
            origin = "CARD_EFFECT",
            ownerSurvivorId = player.livingSurvivors().firstOrNull()?.instanceId,
        )
        val dice = diceFor(player) + die
        return replacePlayer(state.copy(nextDieSeq = state.nextDieSeq + 1), withDice(player, dice))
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
        val survivor = newSurvivorState(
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
        val recruited = replacePlayer(
            draw.first,
            player.copy(
                survivors = player.survivors + survivor,
                stats = player.stats.copy(survivorsRecruited = player.stats.survivorsRecruited + 1),
            ),
        )
        return applySurvivorEnteredPlayHook(recruited, survivor)
    }

    private fun applySurvivorEnteredPlayHook(state: DowGameState, survivor: DowSurvivorState): DowGameState {
        return if (survivor.cardId == "atticus_sanders") {
            state.copy(colony = state.colony.copy(bullets = state.colony.bullets + 3))
        } else {
            state
        }
    }

    private fun addDespairToRandomSurvivor(state: DowGameState, random: Random): DowGameState {
        val entry = state.allSurvivors().filter { !it.second.isDead }.randomOrNull(random) ?: return state
        return addDespairToSurvivor(state, entry.first.id, entry.second.instanceId, 1, random)
    }

    private fun addDespairToSurvivor(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        amount: Int,
        random: Random,
    ): DowGameState {
        val recipient = state.playerById(playerId)?.survivorById(survivorId)
        if (recipient?.cardId == "rohan_patil" && amount > 0) {
            return log(state, "Rohan Patil ignores the despair token.", "ABILITY", actorPlayerId = playerId)
        }
        var s = updateSurvivor(state, playerId, survivorId) { it.copy(despair = it.despair + amount) }
        s = replacePlayer(
            s,
            s.playerById(playerId)!!.let { it.copy(stats = it.stats.copy(despairTaken = it.stats.despairTaken + amount)) },
        )
        val updated = s.playerById(playerId)?.survivorById(survivorId)
        if (updated != null && !updated.isDead && updated.totalWounds() >= updated.woundLimit.coerceAtLeast(1)) {
            s = killSurvivor(s, playerId, survivorId, random)
        }
        return s
    }

    // -----------------------------------------------------------------------
    // Named helpless survivors
    // -----------------------------------------------------------------------

    private fun addHelpless(
        state: DowGameState,
        count: Int,
        sourceCardId: String?,
        random: Random,
    ): DowGameState {
        if (count <= 0) return state
        var s = ensureNamedHelpless(state)
        repeat(count) {
            val inCare = s.survivorsAt(DowBoard.COLONY_ID).size + s.colony.inCareCount()
            if (inCare >= COLONY_HELPLESS_CAPACITY) return s
            val index = s.nextHelplessSeq
            val name = DowHelplessPool.forIndex(index)
            val person = DowHelplessState(
                instanceId = DowHelplessPool.instanceIdFor(index),
                nameEn = name.first,
                nameFa = name.second,
                portraitSeed = DowHelplessPool.portraitSeedFor(index),
                arrivedRound = s.round,
                sourceCardId = sourceCardId,
                status = "IN_CARE",
            )
            s = s.copy(
                colony = s.colony.copy(
                    helpless = s.colony.inCareCount() + 1,
                    helplessPeople = s.colony.helplessPeople + person,
                ),
                nextHelplessSeq = index + 1,
            )
            s = log(s, "${person.nameEn} is taken into the colony's care.", "HELPLESS", key = "HELPLESS_ARRIVED", args = listOf(person.instanceId))
        }
        return s
    }

    /** Synthesizes named tokens for a legacy `helpless: Int` mirror before it is modified. */
    private fun ensureNamedHelpless(state: DowGameState): DowGameState {
        if (state.colony.helplessPeople.isNotEmpty() || state.colony.helpless <= 0) return state
        val people = (0 until state.colony.helpless).map { index ->
            val name = DowHelplessPool.forIndex(index)
            DowHelplessState(
                instanceId = DowHelplessPool.instanceIdFor(index),
                nameEn = name.first,
                nameFa = name.second,
                portraitSeed = DowHelplessPool.portraitSeedFor(index),
                arrivedRound = 1,
                status = "IN_CARE",
            )
        }
        return state.copy(
            colony = state.colony.copy(helplessPeople = people),
            nextHelplessSeq = maxOf(state.nextHelplessSeq, state.colony.helpless),
        )
    }

    private fun removeHelpless(state: DowGameState, count: Int): DowGameState {
        var s = state
        repeat(count.coerceAtLeast(0)) {
            val list = s.colony.helplessPeople.filter { it.status == "IN_CARE" }
            if (list.isEmpty()) {
                if (s.colony.helpless > 0) {
                    s = s.copy(
                        colony = s.colony.copy(helpless = (s.colony.helpless - 1).coerceAtLeast(0)),
                        totalHelplessLost = s.totalHelplessLost + 1,
                    )
                }
                return s
            }
            val victim = list.last()
            s = s.copy(
                colony = s.colony.copy(
                    helpless = (s.colony.inCareCount() - 1).coerceAtLeast(0),
                    helplessPeople = s.colony.helplessPeople - victim,
                ),
                totalHelplessLost = s.totalHelplessLost + 1,
            )
            s = log(s, "${victim.nameEn} is lost to the cold.", "HELPLESS", key = "HELPLESS_LOST", args = listOf(victim.instanceId, victim.nameEn))
        }
        return s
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
                pendingBite = null,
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

    /**
     * Spends one action die. An explicitly requested index or id that cannot pay must be rejected
     * by the caller (return null) rather than silently substituted; index < 0 auto-picks the lowest
     * qualifying die.
     */
    fun takeDie(
        state: DowGameState,
        playerId: String,
        requestedIndex: Int,
        minValue: Int,
        dieId: String? = null,
        autoPick: Boolean = true,
    ): Pair<DowGameState, Int>? {
        val player = state.playerById(playerId) ?: return null
        val dice = diceFor(player)
        val unspentIndices = dice.indices.filter { !dice[it].spent }
        val targetIndex = when {
            dieId != null -> dice.indexOfFirst { it.id == dieId && !it.spent }
            requestedIndex >= 0 -> unspentIndices.getOrNull(requestedIndex) ?: return null
            autoPick -> unspentIndices.filter { dice[it].rank >= minValue }.minByOrNull { dice[it].rank }
            else -> null
        } ?: return null
        val chosen = dice.getOrNull(targetIndex) ?: return null
        if (chosen.spent || chosen.rank < minValue) return null
        val spent = dice.toMutableList().also { it[targetIndex] = chosen.copy(spent = true) }
        val updated = withDice(player, spent)
        return replacePlayer(state, updated) to chosen.rank
    }

    fun canSpendDie(state: DowGameState, playerId: String, dieId: String, threshold: Int): Boolean {
        val player = state.playerById(playerId) ?: return false
        return diceFor(player).any { it.id == dieId && !it.spent && it.rank >= threshold }
    }

    /**
     * Raises one die by [amount], capped at its kind's maximum rank. Returns the state unchanged
     * when no gain is possible (callers turn that into a rejection).
     */
    fun spendFood(state: DowGameState, playerId: String, dieId: String?, amount: Int): DowGameState {
        val player = state.playerById(playerId) ?: return state
        val dice = diceFor(player)
        val index = when {
            dieId != null -> dice.indexOfFirst { it.id == dieId && !it.spent }
            else -> dice.indices.firstOrNull {
                !dice[it].spent && dice[it].rank < DowDiceSystem.maxRank(dice[it].kindId)
            }
        } ?: return state
        if (index < 0) return state
        val die = dice[index]
        val maxRank = DowDiceSystem.maxRank(die.kindId)
        if (die.rank >= maxRank) return state
        if (state.colony.food < amount) return state
        val raised = (die.rank + amount.coerceAtLeast(1)).coerceAtMost(maxRank)
        if (raised == die.rank) return state
        val updatedDice = dice.toMutableList().also {
            it[index] = die.copy(
                rank = raised,
                faceId = DowDiceSystem.faceForRank(die.kindId, raised)?.id ?: die.faceId,
            )
        }
        var s = replacePlayer(state, withDice(player, updatedDice))
        s = s.copy(colony = s.colony.copy(food = s.colony.food - amount))
        return s
    }

    private fun diceFor(player: DowPlayerState): List<DowDieInstance> = DowDiceSystem.legacyDice(player)

    /** Indices explicitly requested for a multi-die reroll, including the legacy single slot. */
    private fun requestedRerollIndices(action: DowAction): List<Int> =
        (action.dieIndices + listOf(action.dieIndex).filter { it >= 0 }).distinct()

    /** Resolve a multi-die reroll request to the concrete unspent dice it names. */
    private fun rerollTargetDieIds(action: DowAction, unspent: List<DowDieInstance>): Set<String> {
        val ids = linkedSetOf<String>()
        action.dieIndices.distinct().forEach { index ->
            unspent.getOrNull(index)?.let { ids += it.id }
        }
        action.dieId?.let { requested ->
            unspent.firstOrNull { it.id == requested }?.let { ids += it.id }
        }
        unspent.getOrNull(action.dieIndex)?.let { ids += it.id }
        return ids
    }

    private fun withDice(player: DowPlayerState, dice: List<DowDieInstance>): DowPlayerState = player.copy(
        dice = dice,
        unusedDice = dice.filter { !it.spent }.map { it.rank },
        usedDice = dice.filter { it.spent }.map { it.rank },
    )

    private fun resolveUnspentDie(
        player: DowPlayerState,
        dieId: String?,
        requestedIndex: Int,
        minimumRank: Int,
    ): DowDieInstance? {
        val dice = diceFor(player)
        return when {
            dieId != null -> dice.firstOrNull { it.id == dieId && !it.spent }
            requestedIndex >= 0 -> dice.filter { !it.spent }.getOrNull(requestedIndex)
            else -> dice.firstOrNull { !it.spent && it.rank >= minimumRank }
        }?.takeIf { it.rank >= minimumRank }
    }


    private fun addNoiseAtLocation(state: DowGameState, locationId: String, amount: Int): DowGameState {
        if (locationId == DowBoard.COLONY_ID) {
            return state.copy(colony = state.colony.copy(noise = (state.colony.noise + amount).coerceAtMost(6)))
        }
        val location = state.locations[locationId] ?: return state
        return state.copy(
            locations = state.locations + (locationId to location.copy(noise = (location.noise + amount).coerceAtMost(MAX_LOCATION_NOISE))),
        )
    }

    private fun skipNoiseForGiggles(state: DowGameState, survivor: DowSurvivorState, locationId: String): DowGameState? {
        if (survivor.cardId != "giggles") return null
        var s = addNoiseAtLocation(state, locationId, 1)
        return log(s, "Giggles' ruckus draws attention (noise +1).", "ABILITY")
    }

    /** Oscar Rios (fuel + leader, 3+) and George Coleman (any card + leader, 6) return a played card. */
    private fun maybeReturnPlayedCard(
        state: DowGameState,
        playerId: String,
        itemId: String,
        item: DowItemDef,
        random: Random,
    ): DowGameState {
        val player = state.playerById(playerId) ?: return state
        if (player.isExiled) return state
        val leader = player.leader()?.let { DowContent.survivorById(it.cardId) } ?: return state
        val isFuel = item.kind == DowItemKind.FUEL || DowSymbol.FUEL in item.symbols || item.playEffect == DowPlayEffect.FUEL_MOVE
        val threshold = when (leader.id) {
            "george_coleman" -> 6
            "oscar_rios" -> if (isFuel) 3 else return state
            else -> return state
        }
        val roll = random.nextInt(1, 7)
        var s = log(
            state,
            "${leader.name} rolls $roll (${if (roll >= threshold) "success" else "no return"}) for ${item.name}.",
            "ABILITY",
            actorPlayerId = playerId,
        )
        if (roll < threshold) return s
        val waste = s.colony.waste.toMutableList()
        val idx = waste.indexOfLast { it == itemId }
        if (idx < 0) return s
        waste.removeAt(idx)
        s = s.copy(colony = s.colony.copy(waste = waste))
        val now = s.playerById(playerId) ?: return s
        s = replacePlayer(s, now.copy(hand = now.hand + itemId))
        return log(s, "${leader.name}'s ability returns ${item.name} to ${player.name}'s hand.", "ABILITY", actorPlayerId = playerId)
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

    private fun log(
        state: DowGameState,
        summary: String,
        category: String = "INFO",
        privateToPlayerId: String? = null,
        key: String? = null,
        args: List<String> = emptyList(),
        actorPlayerId: String? = null,
    ): DowGameState {
        val inferredActor = actorPlayerId ?: state.players
            .filter { it.name.isNotBlank() && summary.contains(it.name, ignoreCase = true) }
            .maxByOrNull { it.name.length }
            ?.id
        val entry = DowLogEntry(
            id = "dlog_${state.nextLogSeq}",
            round = state.round,
            summary = summary,
            category = category,
            privateToPlayerId = privateToPlayerId,
            key = key,
            args = args,
            actorPlayerId = inferredActor,
        )
        return state.copy(
            log = (state.log + entry).takeLast(MAX_LOG),
            nextLogSeq = state.nextLogSeq + 1,
        )
    }

    private fun reject(state: DowGameState, message: String): DowActionOutcome =
        DowActionOutcome(state, accepted = false, errorMessage = message)

    // -----------------------------------------------------------------------
    // Save migration
    // -----------------------------------------------------------------------

    /**
     * Idempotent schema-2 migration. Old saves (schemaVersion 0) gain die instances, an RNG seed,
     * named helpless survivors and snapshotted influence/wound limits. New saves already carry
     * both the instance list and the legacy mirrors, so old app builds still read them.
     */
    fun migrateState(state: DowGameState): DowGameState {
        if (state.schemaVersion >= SCHEMA_VERSION) return state
        var s = state

        s = s.copy(
            players = s.players.map { player ->
                val dice = if (player.dice.isNotEmpty()) player.dice else migrateLegacyDice(player)
                withDice(player, dice)
            },
        )

        val seed = when {
            s.rng.seed != 0L -> s.rng.seed
            s.settings.randomSeed != 0L -> s.settings.randomSeed
            else -> s.sessionId.hashCode().toLong()
        }
        s = s.copy(
            rng = DowRngState(
                seed = seed,
                draws = if (s.rng.seed == seed) s.rng.draws else 0L,
            ),
        )

        if (s.colony.helplessPeople.isEmpty() && s.colony.helpless > 0) {
            s = ensureNamedHelpless(s)
        }

        s = s.copy(
            players = s.players.map { player ->
                player.copy(
                    survivors = player.survivors.map { survivor ->
                        val definition = DowContent.survivorById(survivor.cardId)
                        survivor.copy(
                            influence = definition?.influence ?: survivor.influence,
                            woundLimit = definition?.woundLimit ?: survivor.woundLimit,
                        )
                    },
                )
            },
            schemaVersion = SCHEMA_VERSION,
            pendingBite = null,
        )
        return s
    }

    private fun migrateLegacyDice(player: DowPlayerState): List<DowDieInstance> {
        val kind = DowDiceSystem.kind(DowDiceSystem.ACTION_STANDARD)
        var index = 0
        val unused = player.unusedDice.map { rank ->
            DowDieInstance(
                id = "die_${player.id}_${index++}",
                kindId = kind.id,
                faceId = DowDiceSystem.faceForRank(kind.id, rank)?.id ?: kind.faces.first().id,
                rank = rank,
                spent = false,
                origin = "MIGRATED",
            )
        }
        val used = player.usedDice.map { rank ->
            DowDieInstance(
                id = "die_${player.id}_${index++}",
                kindId = kind.id,
                faceId = DowDiceSystem.faceForRank(kind.id, rank)?.id ?: kind.faces.first().id,
                rank = rank,
                spent = true,
                origin = "MIGRATED",
            )
        }
        return unused + used
    }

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
        if (player.replacedByBotReason == "HOST_KICKED") return state
        if (player.isBot && !player.originalHumanSeat) return state
        if (!player.isBot && player.disconnectedAtEpochMs == null) return state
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
            if (!player.isBot && DisconnectGraceCore.hasGraceExpired(disconnectedAt, nowEpochMs, RECONNECT_GRACE_MS)) {
                s = replacePlayerWithBot(s, player.id, "DISCONNECT_TIMEOUT")
            }
        }
        return s
    }
}
