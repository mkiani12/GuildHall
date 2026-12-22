package com.example.games.deadofwinter.engine

import com.example.games.deadofwinter.data.DowBoard
import com.example.games.deadofwinter.data.DowContent
import com.example.games.deadofwinter.data.DowItems
import com.example.games.deadofwinter.model.*
import kotlin.random.Random

/**
 * Dead of Winter bot.
 *
 * Two personalities share one decision engine:
 *  - loyal survivors prioritise food, morale, waste, crisis prevention and the main objective;
 *  - a betrayer keeps a public cover, quietly withholds help, and only turns openly destructive
 *    when the colony is close to collapse or its personal objective is nearly complete.
 *
 * The bot only proposes normal [DowAction]s. The authoritative host validates them through
 * [DowEngine.applyAction], exactly like a human client.
 */
object DowBotAi {

    private data class Candidate(val action: DowAction, val score: Int)

    fun chooseNextAction(state: DowGameState, random: Random? = null): DowAction? {
        if (state.isOver()) return null
        val rng = random ?: Random(
            state.sessionId.hashCode().toLong() * 31L + state.round * 131L + state.revision,
        )
        if (state.players.isNotEmpty() && state.players.all { it.isEliminated }) {
            return DowAction(senderId = state.players.first().id, actionType = DowActionTypes.END_TURN)
        }
        if (state.activePlayer()?.isEliminated == true) {
            return DowAction(senderId = state.activePlayer()!!.id, actionType = DowActionTypes.END_TURN)
        }

        state.pendingBite?.let { pending ->
            val waiting = pending.waitingForPlayerId ?: pending.targetPlayerId
            val player = state.playerById(waiting) ?: return null
            if (!player.isBot) return null
            val target = player.survivorById(pending.targetSurvivorId)
            val influence = target?.let { DowEngine.survivorInfluence(state, player, it) } ?: 0
            val choice = if (state.colony.morale <= 2 || influence >= 5 || target?.isLeader == true) {
                DowBiteChoice.KILL
            } else {
                DowBiteChoice.ROLL
            }
            return DowAction(
                senderId = waiting,
                actionType = DowActionTypes.CHOOSE_BITE_SPREAD,
                biteChoice = choice.name,
            )
        }

        // A crossroads choice blocks every other action, including a queued panic draw:
        // ending the turn or drawing panic while it is open is rejected by the engine.
        state.activeCrossroads?.let { active ->
            val card = DowContent.crossroadsById(active.cardId) ?: return null
            val voterId = if (card.vote) {
                state.crossroadsWaitingFor(active).firstOrNull { state.playerById(it)?.isBot == true }
            } else {
                active.playerId.takeIf { state.playerById(it)?.isBot == true }
            }
            if (voterId == null) return null
            val voter = state.playerById(voterId) ?: return null
            val optionIndex = bestCrossroadsOption(state, voter, card)
            return DowAction(
                senderId = voter.id,
                actionType = DowActionTypes.RESOLVE_CROSSROADS,
                optionIndex = optionIndex,
                survivorId = voter.livingSurvivors().firstOrNull()?.instanceId,
            )
        }

        state.activePanic?.let { pendingPanic ->
            val actor = state.playerById(pendingPanic.triggeredByPlayerId)?.takeIf { !it.isEliminated }
                ?: state.activePlayer()
                ?: return null
            if (!actor.isBot) return null
            return if (!pendingPanic.drawn) {
                DowAction(
                    senderId = actor.id,
                    actionType = DowActionTypes.DRAW_PANIC_CARD,
                )
            } else {
                DowAction(
                    senderId = actor.id,
                    actionType = DowActionTypes.RESOLVE_PANIC,
                    optionIndex = 0,
                )
            }
        }

        state.pendingSearch?.let { pending ->
            if (state.playerById(pending.playerId)?.isBot != true) return null
            return DowAction(
                senderId = pending.playerId,
                actionType = DowActionTypes.RESOLVE_SEARCH,
                keepIndex = bestSearchKeepIndex(state, pending),
            )
        }

        state.pendingExile?.let { pending ->
            val waitingBot = pending.waitingFor.firstOrNull { state.playerById(it)?.isBot == true }
            if (waitingBot != null) {
                val targetId = pending.targetPlayerId
                val suspicion = state.botMinds[waitingBot]?.suspicions?.get(targetId) ?: 0
                val voter = state.playerById(waitingBot)!!
                return DowAction(
                    senderId = waitingBot,
                    actionType = DowActionTypes.CAST_EXILE_VOTE,
                    voteYes = if (voter.isBetrayer) {
                        // A hidden betrayer never votes to exile on weak evidence early; it only
                        // backs an exile when the colony is already suspicious or collapse looms.
                        suspicion >= 3 || state.colony.morale <= 3 || state.round >= state.maxRounds - 1
                    } else {
                        suspicion >= 4 && state.round >= 2
                    },
                )
            }
            return null
        }

        if (state.phaseEnum() == DowPhase.COLONY_PHASE) {
            if (state.players.none { it.isBot }) return null
            val sender = state.firstPlayer()?.id ?: return null
            return DowAction(senderId = sender, actionType = DowActionTypes.RESOLVE_COLONY_PHASE)
        }

        val active = state.activePlayer() ?: return null
        if (!active.isBot || active.isEliminated) return null
        val difficulty = active.botDifficultyEnum()
        val candidates = mutableListOf<Candidate>()

        val crisis = state.currentCrisis()
        if (crisis != null) {
            crisisContributionCandidate(state, active, crisis, difficulty)?.let { candidates += it }
        }

        playItemCandidate(state, active, difficulty)?.let { candidates += it }
        voteCandidate(state, active, difficulty)?.let { candidates += it }
        buildImprovementCandidate(state, active, difficulty)?.let { candidates += it }
        containRaxxonCandidate(state, active)?.let { candidates += it }
        abilityCandidate(state, active, difficulty)?.let { candidates += it }
        attackCandidate(state, active, difficulty)?.let { candidates += it }
        searchCandidate(state, active, difficulty)?.let { candidates += it }
        cleanWasteCandidate(state, active, difficulty)?.let { candidates += it }
        barricadeCandidate(state, active, difficulty)?.let { candidates += it }
        moveCandidate(state, active, difficulty)?.let { candidates += it }

        if (candidates.isEmpty()) {
            return DowAction(senderId = active.id, actionType = DowActionTypes.END_TURN)
        }
        val jitter = when (difficulty) {
            DowBotDifficulty.EASY -> 6
            DowBotDifficulty.MEDIUM -> 3
            DowBotDifficulty.HARD -> 1
        }
        return candidates.maxByOrNull { it.score + rng.nextInt(0, jitter + 1) }?.action
            ?: DowAction(senderId = active.id, actionType = DowActionTypes.END_TURN)
    }

    // -----------------------------------------------------------------------
    // Crisis and cover
    // -----------------------------------------------------------------------

    private fun crisisContributionCandidate(
        state: DowGameState,
        bot: DowPlayerState,
        crisis: DowCrisisDef,
        difficulty: DowBotDifficulty,
    ): Candidate? {
        if (bot.isExiled || bot.hand.isEmpty()) return null
        val eligible = state.players.count { !it.isExiled && !it.isEliminated && !it.isLoneWolf }.coerceAtLeast(1)
        val goodContributed = state.crisisContributions.sumOf { contribution ->
            contribution.itemIds.count { id ->
                DowContent.itemById(id)?.symbols?.any { it in crisis.preventSymbols } == true
            }
        }
        val matching = bot.hand.filter { id ->
            DowContent.itemById(id)?.symbols?.any { it in crisis.preventSymbols } == true
        }
        val wrong = bot.hand.filter { id ->
            DowContent.itemById(id)?.let { item -> item.symbols.none { it in crisis.preventSymbols } } == true &&
                DowContent.itemById(id)?.kind != DowItemKind.JUNK
        }
        if (matching.isEmpty() && wrong.isEmpty()) return null

        val sabotageMode = bot.isBetrayer && shouldSabotageNow(state, bot)
        if (sabotageMode) {
            val sacrifice = wrong.sortedBy { DowContent.itemById(it)?.let { item -> DowItems.cardMarketValue(item) } ?: 0 }
            val cards = sacrifice.take(if (goodContributed >= eligible) 2 else 1)
            if (cards.isEmpty()) return null
            return Candidate(
                DowAction(senderId = bot.id, actionType = DowActionTypes.ADD_TO_CRISIS, cardIds = cards),
                score = 90,
            )
        }

        val deficit = eligible - goodContributed
        val needed = when (difficulty) {
            DowBotDifficulty.EASY -> if (deficit > 0) 1 else 0
            DowBotDifficulty.MEDIUM -> when {
                deficit >= 2 -> 2
                deficit == 1 -> 1
                goodContributed < eligible + 2 -> 1
                else -> 0
            }
            DowBotDifficulty.HARD -> when {
                deficit >= 2 -> 2
                deficit == 1 -> 1
                goodContributed < eligible + 2 -> 1
                else -> 0
            }
        }
        if (needed <= 0) {
            // A betrayer occasionally donates a harmless matching card to preserve cover.
            if (bot.isBetrayer && matching.isNotEmpty() && goodContributed < eligible + 1) {
                return Candidate(
                    DowAction(senderId = bot.id, actionType = DowActionTypes.ADD_TO_CRISIS, cardIds = matching.take(1)),
                    score = 45,
                )
            }
            return null
        }
        val cards = matching.sortedBy { DowContent.itemById(it)?.let { item -> DowItems.cardMarketValue(item) } ?: 0 }.take(needed)
        if (cards.isEmpty()) return null
        return Candidate(
            DowAction(senderId = bot.id, actionType = DowActionTypes.ADD_TO_CRISIS, cardIds = cards),
            score = if (deficit > 0) 85 else 40,
        )
    }

    private fun shouldSabotageNow(state: DowGameState, bot: DowPlayerState): Boolean {
        if (!bot.isBetrayer) return false
        val objective = DowObjectivesSecret(bot, state)
        val objectiveNeedsCollapse = objective?.goal?.type in listOf(
            DowGoalType.COLONY_FAILED,
            DowGoalType.ZOMBIES_LOCATION,
            DowGoalType.WASTE_CARDS,
            DowGoalType.SURVIVOR_DEATHS,
            DowGoalType.CRISIS_FAILURES,
            DowGoalType.FOOD_HELD,
            DowGoalType.BETRAYAL_AND_SURVIVE,
        )
        if (!objectiveNeedsCollapse) return false
        val suspicion = state.botMinds[bot.id]?.suspicions?.values?.maxOrNull() ?: 0
        val endgame = state.round >= state.maxRounds - 1 ||
            (state.round >= state.maxRounds && state.colony.morale <= 4)
        val dire = state.colony.morale <= 3 ||
            state.colony.food == 0 ||
            state.colony.waste.size >= 9 ||
            state.colony.entranceZombies.sum() >= 8
        // Stay hidden and helpful early. Only drop the mask near the end or when the colony is
        // already on the brink — and never while a bot is visibly suspected (suspicion high).
        return endgame || (dire && suspicion < 5)
    }

    private fun DowObjectivesSecret(bot: DowPlayerState, state: DowGameState): DowSecretObjectiveDef? =
        DowContent.secretObjectiveById(if (bot.isExiled) bot.exileObjectiveId else bot.secretObjectiveId)

    // -----------------------------------------------------------------------
    // Item, ability, improvement, containment
    // -----------------------------------------------------------------------

    private fun playItemCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        if (bot.hand.isEmpty()) return null
        val wounded = state.allSurvivors().filter { !it.second.isDead && it.second.totalWounds() >= 2 }
        val foodCards = bot.hand.filter { DowContent.itemById(it)?.playEffect == DowPlayEffect.ADD_FOOD }
        val medicine = bot.hand.filter { DowContent.itemById(it)?.kind == DowItemKind.MEDICINE }
        val weapons = bot.hand.filter { DowContent.itemById(it)?.equippable == true && (DowContent.itemById(it)?.attackBonus ?: 0) > 0 }
        val survivorCards = bot.hand.filter { DowContent.itemById(it)?.playEffect == DowPlayEffect.ADD_SURVIVOR }

        if (bot.isBetrayer && shouldSabotageNow(state, bot)) {
            // Withhold food instead of helping.
        } else if (foodCards.isNotEmpty() && state.colony.food <= maxOf(1, DowEngine.requiredFood(state) + 1)) {
            return Candidate(DowAction(senderId = bot.id, actionType = DowActionTypes.PLAY_ITEM, itemId = foodCards.first()), 92)
        } else if (wounded.isNotEmpty() && medicine.isNotEmpty()) {
            val target = wounded.minByOrNull { it.second.totalWounds() }!!
            return Candidate(
                DowAction(
                    senderId = bot.id,
                    actionType = DowActionTypes.PLAY_ITEM,
                    itemId = medicine.first(),
                    targetSurvivorId = target.second.instanceId,
                    targetPlayerId = target.first.id,
                ),
                72,
            )
        }
        if (weapons.isNotEmpty()) {
            val unarmed = bot.livingSurvivors().firstOrNull { sv -> sv.equippedItemIds.none { (DowContent.itemById(it)?.attackBonus ?: 0) > 0 } }
            if (unarmed != null) {
                return Candidate(
                    DowAction(
                        senderId = bot.id,
                        actionType = DowActionTypes.PLAY_ITEM,
                        itemId = weapons.maxByOrNull { DowContent.itemById(it)?.attackBonus ?: 0 }!!,
                        targetSurvivorId = unarmed.instanceId,
                    ),
                    42,
                )
            }
        }
        if (survivorCards.isNotEmpty() && bot.livingSurvivors().size < 3 && state.colony.food >= 2) {
            return Candidate(DowAction(senderId = bot.id, actionType = DowActionTypes.PLAY_ITEM, itemId = survivorCards.first()), 30)
        }
        return null
    }

    private fun abilityCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        val options = bot.livingSurvivors().mapNotNull { survivor ->
            val def = DowContent.survivorById(survivor.cardId) ?: return@mapNotNull null
            if (!DowEngine.abilityReady(state, bot, survivor, def)) return@mapNotNull null
            val abilityCardId = if (def.abilityNeedsCard) {
                bot.hand.firstOrNull { id ->
                    val item = DowContent.itemById(id) ?: return@firstOrNull false
                    item.kind != DowItemKind.EXPERIMENT && (def.abilityCardKind == null || item.kind == def.abilityCardKind)
                } ?: return@mapNotNull null
            } else {
                null
            }
            val canPay = when {
                def.id == "fernanda_suarez" -> bot.unusedDice.size >= 2
                def.abilityCost == 0 -> true
                else -> bot.unusedDice.any { it >= def.abilityCost }
            }
            if (!canPay) return@mapNotNull null
            val zombies = zombiesAt(state, survivor.locationId)
            var chosenDie = -1
            var chosenDice: List<Int> = emptyList()
            val score = when (def.abilityKind) {
                DowAbilityKind.FREE_BARRICADE -> if (state.colony.morale <= 3 || zombies >= 1) 55 else 20
                DowAbilityKind.KILL_ZOMBIES -> if (zombies > 0) 60 + zombies * 3 else 0
                DowAbilityKind.HEAL_WOUND -> if (bot.livingSurvivors().any { it.totalWounds() > 0 } || state.allSurvivors().any { !it.second.isDead && it.second.totalWounds() > 0 && it.second.locationId == DowBoard.COLONY_ID }) 50 else 0
                DowAbilityKind.REMOVE_DESPAIR -> if (state.allSurvivors().any { !it.second.isDead && it.second.despair > 0 && (it.second.locationId == survivor.locationId || it.first.id == bot.id) }) 45 else 0
                DowAbilityKind.GAIN_FOOD -> if (def.id == "scott_wheeler" || state.colony.food <= 3) 55 else 25
                DowAbilityKind.GAIN_MORALE -> if (state.colony.morale <= 5) 55 else 10
                DowAbilityKind.SACRIFICE_MORALE -> if (state.colony.morale <= 3 && bot.livingSurvivors().size > 2) 35 else 0
                DowAbilityKind.EXTRA_MOVE -> if (survivor.movedThisTurn) 35 else 10
                DowAbilityKind.REROLL_DIE -> {
                    // 100 × (P(new >= 4) − P(old >= 4)) using the die's own face table.
                    val threshold = 4
                    val dice = DowDiceSystem.legacyDice(bot).filter { !it.spent }
                    val best = dice.indices.maxByOrNull { index ->
                        DowDiceSystem.pAtLeast(dice[index].kindId, threshold) -
                            if (dice[index].rank >= threshold) 1.0 else 0.0
                    }
                    val gain = best?.let { index ->
                        DowDiceSystem.pAtLeast(dice[index].kindId, threshold) -
                            if (dice[index].rank >= threshold) 1.0 else 0.0
                    } ?: 0.0
                    if (gain > 0.1) {
                        chosenDie = best ?: -1
                        (gain * 100).toInt()
                    } else {
                        0
                    }
                }
                DowAbilityKind.REROLL_DICE -> {
                    // James Meyers may reroll any number: take every die that is below the
                    // useful threshold and leave the good ones alone.
                    val threshold = 4
                    val dice = DowDiceSystem.legacyDice(bot).filter { !it.spent }
                    val weak = dice.indices.filter { dice[it].rank < threshold }
                    if (weak.isNotEmpty()) {
                        chosenDice = weak
                        (weak.size * 8).coerceAtMost(40)
                    } else {
                        0
                    }
                }
                DowAbilityKind.DRAW_ITEM -> when (def.id) {
                    "alfonso_ortega" -> if (state.colony.food >= 2) 44 else 0
                    "sophie_robinson" -> 18
                    else -> if (survivor.locationId != DowBoard.COLONY_ID) 35 else 0
                }
                DowAbilityKind.CRISIS_STUDY -> if (state.currentCrisisId != null || state.crisisContributions.any { it.itemIds.isNotEmpty() }) 15 else 0
                DowAbilityKind.REMOVE_NOISE -> if (survivor.locationId != DowBoard.COLONY_ID) 15 else 0
                DowAbilityKind.CLEAN_WASTE_BONUS -> if (state.colony.waste.size >= 6) 60 else 0
                DowAbilityKind.IMPROVEMENT -> if (state.settings.hasModule(DowModule.IMPROVEMENTS)) 30 else 0
                DowAbilityKind.ATTACK_NO_EXPOSURE -> if (zombies > 0) 45 else 0
                DowAbilityKind.INSPECT_HAND -> 10
                DowAbilityKind.STEAL_CARD -> 24
                DowAbilityKind.MOVE_ZOMBIES -> 22
                DowAbilityKind.GIFT_EXCHANGE -> 16
                else -> 0
            }
            if (def.id == "fernanda_suarez") {
                chosenDice = bot.unusedDice.indices.take(2)
            }
            if (score <= 0) null else Candidate(
                DowAction(
                    senderId = bot.id,
                    actionType = DowActionTypes.USE_ABILITY,
                    survivorId = survivor.instanceId,
                    itemId = abilityCardId,
                    dieIndices = chosenDice,
                    dieIndex = when {
                        def.id == "fernanda_suarez" -> -1
                        def.abilityKind == DowAbilityKind.REROLL_DIE && chosenDie >= 0 -> chosenDie
                        def.abilityCost > 0 -> bot.unusedDice.indexOfFirst { it >= def.abilityCost }
                        else -> -1
                    },
                ),
                score,
            )
        }
        return options.maxByOrNull { it.score }
    }

    private fun buildImprovementCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        if (!state.settings.hasModule(DowModule.IMPROVEMENTS)) return null
        if (state.colony.improvements.none { !it.completed }) return null
        val builder = bot.livingSurvivors().firstOrNull { it.locationId == DowBoard.COLONY_ID } ?: return null
        val die = bot.unusedDice.indexOfFirst { it >= 3 }
        if (die < 0) return null
        return Candidate(
            DowAction(senderId = bot.id, actionType = DowActionTypes.BUILD_IMPROVEMENT, survivorId = builder.instanceId, dieIndex = die),
            if (state.colony.morale <= 4) 42 else 24,
        )
    }

    private fun containRaxxonCandidate(state: DowGameState, bot: DowPlayerState): Candidate? {
        val raxxon = state.raxxon ?: return null
        if (raxxon.placedDice.size >= 2 || raxxon.currentExperimentId == null) return null
        val survivor = bot.livingSurvivors().firstOrNull { it.locationId == DowBoard.RAXXON } ?: return null
        val die = bot.unusedDice.indexOfFirst { it in raxxon.containmentCode }
        if (die < 0) return null
        return Candidate(
            DowAction(senderId = bot.id, actionType = DowActionTypes.CONTAIN_RAXXON, survivorId = survivor.instanceId, dieIndex = die),
            70,
        )
    }

    // -----------------------------------------------------------------------
    // Combat, searching, waste, barricades, movement
    // -----------------------------------------------------------------------

    private fun attackCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        if (bot.isBetrayer && shouldSabotageNow(state, bot)) {
            val objective = DowObjectivesSecret(bot, state)
            if (objective?.goal?.type == DowGoalType.SURVIVOR_DEATHS ||
                objective?.goal?.type == DowGoalType.COLONY_FAILED)
            {
                val target = state.players.filter { it.id != bot.id && !it.isExiled && !it.isEliminated }
                    .flatMap { p -> p.livingSurvivors().map { p to it } }
                    .filter { (_, sv) -> bot.livingSurvivors().any { it.locationId == sv.locationId } }
                    .minByOrNull { (p, sv) -> DowEngine.survivorInfluence(state, p, sv) }
                if (target != null) {
                    val attacker = bot.livingSurvivors().firstOrNull { it.locationId == target.second.locationId }
                    if (attacker != null) {
                        val die = bot.unusedDice.indexOfFirst { it >= DowEngine.effectiveAttack(state, bot, attacker) }
                        if (die >= 0) {
                            return Candidate(
                                DowAction(
                                    senderId = bot.id,
                                    actionType = DowActionTypes.ATTACK_SURVIVOR,
                                    survivorId = attacker.instanceId,
                                    targetPlayerId = target.first.id,
                                    targetSurvivorId = target.second.instanceId,
                                    dieIndex = die,
                                ),
                                65,
                            )
                        }
                    }
                }
            }
            return null
        }
        return bot.livingSurvivors().mapNotNull { survivor ->
            val zombies = zombiesAt(state, survivor.locationId)
            if (zombies <= 0) return@mapNotNull null
            val die = bot.unusedDice.indexOfFirst { it >= DowEngine.effectiveAttack(state, bot, survivor) }
            if (die < 0) return@mapNotNull null
            val atColony = survivor.locationId == DowBoard.COLONY_ID
            val goal = currentGoal(state, bot)
            var score = zombies * 11 + if (atColony) 24 else 0
            if (atColony && state.colony.entranceZombies.sum() >= 4) score += 35
            if (goal?.type == DowGoalType.KILL_ZOMBIES) score += 25
            if (state.colony.morale <= 2) score += 15
            if (!ignoresAttackExposure(survivor)) {
                score -= riskPenalty(state, bot, survivor, DowExposureCause.ATTACK_ZOMBIE, difficulty, survivor.locationId)
            }
            Candidate(
                DowAction(
                    senderId = bot.id,
                    actionType = DowActionTypes.ATTACK_ZOMBIE,
                    survivorId = survivor.instanceId,
                    dieIndex = die,
                ),
                score,
            )
        }.maxByOrNull { it.score }
    }

    private fun searchCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        val goal = currentGoal(state, bot)
        return bot.livingSurvivors().mapNotNull { survivor ->
            val location = state.locations[survivor.locationId] ?: return@mapNotNull null
            if (location.itemDeck.isEmpty()) return@mapNotNull null
            if (survivor.cardId == "danica_walker" && location.zombies > 0) return@mapNotNull null
            val die = bot.unusedDice.indexOfFirst { it >= DowEngine.effectiveSearch(state, bot, survivor) }
            if (die < 0) return@mapNotNull null
            var score = 28
            val roundsLeft = (state.maxRounds - state.round).coerceAtLeast(0)
            if (bot.isExiled) score += 12
            if (goal?.type == DowGoalType.SEARCHES) score += 22 + if (bot.isExiled) 50 else 0
            if (goal?.type == DowGoalType.COLLECT_SYMBOLS && bot.isExiled) score += 25
            if (roundsLeft == 0 && goal != null) score += 8
            if (goal?.type == DowGoalType.COLLECT_SYMBOLS) {
                val wanted = goal.symbols
                val deckMatches = location.itemDeck.take(6).count { id ->
                    DowContent.itemById(id)?.symbols?.any { it in wanted } == true
                }
                score += deckMatches * 4
            }
            if (state.colony.food <= 2 && survivor.locationId == DowBoard.GROCERY) score += 15
            if (state.colony.waste.size >= 8) score += 5
            Candidate(
                DowAction(
                    senderId = bot.id,
                    actionType = DowActionTypes.SEARCH,
                    survivorId = survivor.instanceId,
                    dieIndex = die,
                    noise = 0,
                    useAbilityBonus = true,
                ),
                score,
            )
        }.maxByOrNull { it.score }
    }

    private fun cleanWasteCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        val goal = currentGoal(state, bot)
        val goalWantsWaste = goal?.type == DowGoalType.CLEAN_WASTE || goal?.type == DowGoalType.WASTE_CARDS
        if (state.colony.waste.size < 4 && !goalWantsWaste) return null
        if (bot.isBetrayer && shouldSabotageNow(state, bot)) return null
        val survivor = bot.livingSurvivors().firstOrNull { it.locationId == DowBoard.COLONY_ID } ?: return null
        val die = bot.unusedDice.indexOfFirst { true }
        if (die < 0) return null
        var score = state.colony.waste.size * 5
        if (state.colony.waste.size >= 9) score += 70
        if (state.colony.waste.size >= 7) score += 30
        if (goalWantsWaste) score += if (bot.isExiled) 95 else 60
        return Candidate(
            DowAction(senderId = bot.id, actionType = DowActionTypes.CLEAN_WASTE, survivorId = survivor.instanceId, dieIndex = die),
            score,
        )
    }

    private fun barricadeCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        val goal = currentGoal(state, bot)
        return bot.livingSurvivors().mapNotNull { survivor ->
            val die = bot.unusedDice.indexOfFirst { true }
            if (die < 0) return@mapNotNull null
            val atColony = survivor.locationId == DowBoard.COLONY_ID
            val location = state.locations[survivor.locationId]
            val space = if (atColony) {
                state.colony.entranceZombies.indices.any { state.colony.entranceZombies[it] + state.colony.entranceBarricades[it] < 3 }
            } else {
                location != null && location.zombies + location.specialZombies + location.barricades < 3
            }
            if (!space) return@mapNotNull null
            var score = if (atColony) 24 else 16
            if (goal?.type == DowGoalType.BUILD_BARRICADES) score += 28
            if (atColony && state.colony.entranceZombies.sum() >= 4) score += 20
            if (location != null && location.zombies >= 2) score += 12
            Candidate(
                DowAction(
                    senderId = bot.id,
                    actionType = DowActionTypes.BARRICADE,
                    survivorId = survivor.instanceId,
                    dieIndex = die,
                ),
                score,
            )
        }.maxByOrNull { it.score }
    }

    private fun moveCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        val goal = currentGoal(state, bot)
        val destinations = state.locations.keys.filter { it != DowBoard.LONE_WOLF_DEN }
        val moves = bot.livingSurvivors().filter { !it.movedThisTurn }.flatMap { survivor ->
            val current = survivor.locationId
            destinations.filter { it != current }.mapNotNull { destination ->
                val capacity = DowBoard.locationById(destination)?.survivorCapacity ?: 4
                if (state.occupiedSurvivorSpaces(destination) >= capacity) return@mapNotNull null
                val location = state.locations.getValue(destination)
                var score = 12
                if (goal?.type == DowGoalType.SEARCHES && location.itemDeck.isNotEmpty()) score += 16
                if (goal?.type == DowGoalType.KILL_ZOMBIES && location.zombies > 0) score += 14
                if (goal?.type == DowGoalType.COLLECT_SYMBOLS) {
                    val wanted = goal.symbols
                    val deckMatches = location.itemDeck.take(8).count { id ->
                        DowContent.itemById(id)?.symbols?.any { it in wanted } == true
                    }
                    score += deckMatches * 4
                }
                if (current == DowBoard.COLONY_ID && state.colony.entranceZombies.sum() >= 3 && survivor.locationId == DowBoard.COLONY_ID) {
                    score -= 12
                }
                if (destination == DowBoard.COLONY_ID && (state.colony.food <= 2 || state.colony.waste.size >= 8)) score += 10
                if (bot.isExiled && destination == DowBoard.COLONY_ID && goal?.type == DowGoalType.CLEAN_WASTE && state.colony.waste.isNotEmpty()) score += 45
                if (bot.isExiled && goal?.type == DowGoalType.COLLECT_SYMBOLS && location.itemDeck.isNotEmpty()) score += 12
                if (destination == DowBoard.GROCERY && state.colony.food <= 2) score += 12
                if (destination == DowBoard.HOSPITAL && bot.livingSurvivors().any { it.totalWounds() > 0 }) score += 10
                if (location.zombies >= 2) score -= 4
                if (!ignoresMoveExposure(bot, survivor)) {
                    score -= riskPenalty(state, bot, survivor, DowExposureCause.MOVE, difficulty, destination)
                }
                Candidate(
                    DowAction(
                        senderId = bot.id,
                        actionType = DowActionTypes.MOVE,
                        survivorId = survivor.instanceId,
                        destinationId = destination,
                    ),
                    score,
                )
            }
        }
        return moves.maxByOrNull { it.score }
    }

    private fun voteCandidate(state: DowGameState, bot: DowPlayerState, difficulty: DowBotDifficulty): Candidate? {
        if (state.isCoop() || state.settings.isPrisonersDilemma() || bot.votedThisTurn) return null
        // No exile witch-hunts on turn 1: suspicion has to be earned through play.
        if (state.round <= 1 && state.colony.morale >= 5) return null
        val mind = state.botMinds[bot.id] ?: DowBotMindState()
        if (bot.isBetrayer && state.round < state.maxRounds - 1 && state.colony.morale > 3) return null
        val target = if (bot.isBetrayer) {
            // Frame a trusted innocent late, when the betrayer needs a scapegoat.
            state.players.filter { it.id != bot.id && !it.isExiled && !it.isEliminated }
                .minByOrNull { mind.trust[it.id] ?: 0 }
        } else {
            mind.suspicions.entries
                .filter { (id, value) -> value >= 5 && state.playerById(id)?.let { !it.isExiled && !it.isEliminated } == true }
                .maxByOrNull { it.value }
                ?.let { state.playerById(it.key) }
        } ?: return null
        val score = if (bot.isBetrayer) {
            if (state.colony.morale <= 3) 58 else 30
        } else {
            val s = mind.suspicions[target.id] ?: 0
            if (s >= 8) 75 else 50
        }
        return Candidate(
            DowAction(senderId = bot.id, actionType = DowActionTypes.VOTE_TO_EXILE, targetPlayerId = target.id),
            score,
        )
    }

    // -----------------------------------------------------------------------
    // Crossroads / search resolution
    // -----------------------------------------------------------------------

    private fun bestSearchKeepIndex(state: DowGameState, pending: DowPendingSearch): Int {
        val bot = state.playerById(pending.playerId)
        val goal = bot?.let { currentGoal(state, it) }
        return pending.drawnItemIds.indices.maxByOrNull { index ->
            val item = DowContent.itemById(pending.drawnItemIds[index]) ?: return@maxByOrNull 0
            var score = DowItems.cardMarketValue(item) * 4
            if (goal != null && item.symbols.any { it in goal.symbols }) score += 14
            if (item.kind == DowItemKind.MEDICINE) score += 4
            if (item.kind == DowItemKind.JUNK) score -= 6
            score
        } ?: 0
    }

    private fun bestCrossroadsOption(state: DowGameState, bot: DowPlayerState, card: DowCrossroadsDef): Int {
        val sabotage = bot.isBetrayer && shouldSabotageNow(state, bot)
        return card.options.indices.maxByOrNull { index ->
            val option = card.options[index]
            var score = 0
            option.effects.forEach { effect ->
                val value = when (effect.type) {
                    DowEffectType.MORALE, DowEffectType.RAISE_MORALE -> effect.value * 10
                    DowEffectType.FOOD -> effect.value * 4
                    DowEffectType.ZOMBIES_COLONY, DowEffectType.ZOMBIES_LOCATION -> -effect.value * 8
                    DowEffectType.HELPLESS -> effect.value * 4
                    DowEffectType.WOUND_RANDOM, DowEffectType.WOUND_ALL -> -effect.value * 6
                    DowEffectType.EXPOSURE, DowEffectType.EXPOSURE_ALL -> -effect.value * 5
                    DowEffectType.ADD_ITEM -> effect.value * 6
                    DowEffectType.ADD_SURVIVOR -> 10
                    DowEffectType.REMOVE_ZOMBIES -> effect.value * 7
                    DowEffectType.WASTE -> -3
                    DowEffectType.DESPAIR -> -6
                    DowEffectType.NOISE -> -1
                    DowEffectType.BARRICADE -> effect.value * 3
                    DowEffectType.ACTION_DICE -> effect.value * 5
                    DowEffectType.KILL_SURVIVOR -> -18
                    DowEffectType.REMOVE_WASTE -> effect.value * 3
                    DowEffectType.REMOVE_DESPAIR -> effect.value * 4
                    DowEffectType.EXILE_TARGET -> -10
                    DowEffectType.NOTHING -> 0
                }
                score += if (sabotage) -value else value
            }
            score
        } ?: 0
    }

    private fun currentGoal(state: DowGameState, bot: DowPlayerState): DowGoalDef? {
        val secret = DowContent.secretObjectiveById(if (bot.isExiled) bot.exileObjectiveId else bot.secretObjectiveId)
        if (secret != null && !secret.isBetrayal) return secret.goal
        val main = state.mainObjective()
        return if (state.settings.isHardcore() || state.settings.isCoop()) main.hardcoreGoal else main.goal
    }

    private fun zombiesAt(state: DowGameState, locationId: String): Int =
        if (locationId == DowBoard.COLONY_ID) state.colony.entranceZombies.sum()
        else state.locations[locationId]?.let { it.zombies + it.specialZombies + it.bandits } ?: 0

    // -----------------------------------------------------------------------
    // Exposure risk (same odds for every difficulty; only chains/tolerance differ)
    // -----------------------------------------------------------------------

    private fun ignoresAttackExposure(survivor: DowSurvivorState): Boolean =
        DowContent.survivorById(survivor.cardId)?.abilityKind == DowAbilityKind.ATTACK_NO_EXPOSURE

    private fun ignoresMoveExposure(bot: DowPlayerState, survivor: DowSurvivorState): Boolean =
        bot.freeMoves > 0 ||
            DowContent.survivorById(survivor.cardId)?.abilityKind == DowAbilityKind.MOVE_NO_EXPOSURE

    /**
     * Raw expected deaths for one exposure roll, using the same dice at every difficulty.
     * EASY is a flat 1/12 bite; MEDIUM uses the exact face table without chains; HARD adds the
     * chain expectation and the survivor's wound limit.
     */
    fun exposureRisk(
        state: DowGameState,
        playerId: String,
        survivorId: String,
        cause: DowExposureCause,
        difficulty: DowBotDifficulty,
        locationId: String,
    ): Double {
        val player = state.playerById(playerId) ?: return 0.0
        val survivor = player.survivorById(survivorId) ?: return 0.0
        val definition = DowContent.survivorById(survivor.cardId)
        val kindId = DowEngine.exposureKindFor(state, survivor, cause)
        val basePolicy = DowDiceSystem.policyFor(definition)
        val overrideCause = definition?.exposureOverrideCause
        val overrideApplies = overrideCause.isNullOrBlank() ||
            overrideCause.equals("ANY", ignoreCase = true) ||
            overrideCause.equals(cause.name, ignoreCase = true)
        val policy = if (overrideApplies) basePolicy else basePolicy.copy(faceOverride = emptyMap())
        val others = state.survivorsAt(locationId).count { (_, other) ->
            other.instanceId != survivor.instanceId &&
                DowDiceSystem.canReceiveSpread(DowContent.survivorById(other.cardId))
        }
        return when (difficulty) {
            DowBotDifficulty.EASY -> 1.0 / 12.0
            DowBotDifficulty.MEDIUM -> DowDiceSystem.odds(kindId).pBitten
            DowBotDifficulty.HARD -> DowDiceSystem.expectedDeaths(
                kindId = kindId,
                currentWounds = survivor.totalWounds(),
                othersAtLocation = others,
                policy = policy,
            )
        }
    }

    /**
     * EASY uses a flat 1/12 bite and ignores chains; MEDIUM uses the exact face table but ignores
     * chains; HARD uses the exact table plus chain deaths and morale weighting. No difficulty has
     * different dice.
     */
    private fun riskPenalty(
        state: DowGameState,
        bot: DowPlayerState,
        survivor: DowSurvivorState,
        cause: DowExposureCause,
        difficulty: DowBotDifficulty,
        locationId: String,
    ): Int {
        val risk = exposureRisk(state, bot.id, survivor.instanceId, cause, difficulty, locationId)
        if (risk <= 0.0) return 0
        val influence = DowEngine.survivorInfluence(state, bot, survivor)
        val strategic = risk *
            (1.0 + influence / 4.0 + if (survivor.isLeader) 1.0 else 0.0) *
            (if (state.colony.morale <= 2) 2.0 else 1.0)
        return (strategic * 40).toInt()
    }
}
