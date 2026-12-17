package com.example.games.wingspan.engine

import com.example.games.wingspan.model.BirdCard
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PowerEffect
import com.example.games.wingspan.model.PowerTrigger
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import kotlin.math.min

/**
 * Heuristic "smart" bot for Wingspan. It evaluates card engine value, bonus cards, round goals,
 * action breakpoints (1/3/5 birds), food affordability, egg capacity and the optional +1 slots.
 */
object WingspanBotAi {

    fun chooseAction(state: WingspanMatchState): WingspanAction? {
        if (state.phase != GamePhase.PLAYING) return null
        val player = state.currentPlayer
        val playable = WingspanEngine.playableOptions(state, player)
        val legalKinds = WingspanEngine.legalActionKinds(state)

        // 1. Best playable bird (with its best habitat).
        var bestPlay: Pair<BirdCard, Habitat>? = null
        var bestPlayScore = Double.NEGATIVE_INFINITY
        for ((card, habitats) in playable) {
            for (habitat in habitats) {
                val score = scorePlayingBird(state, player, card, habitat)
                if (score > bestPlayScore) {
                    bestPlayScore = score
                    bestPlay = card to habitat
                }
            }
        }

        // On the very last turn of the round, prefer eggs if they clearly help the round goal.
        val turnsLeftForPlayer = state.turnsPerPlayerThisRound - player.turnsTakenThisRound
        val lastTurnEggPush = turnsLeftForPlayer <= 1 &&
            WingspanEngine.legalActionKinds(state).contains(WingspanActionKind.LAY_EGGS) &&
            (state.currentRoundGoal.type == RoundGoalType.EGGS_IN_FOREST ||
                state.currentRoundGoal.type == RoundGoalType.EGGS_IN_GRASSLAND ||
                state.currentRoundGoal.type == RoundGoalType.EGGS_IN_WETLAND ||
                state.currentRoundGoal.type == RoundGoalType.BIRDS_WITH_EGGS) &&
            player.totalEggs() < 3

        if (bestPlay != null && !lastTurnEggPush) {
            val (card, habitat) = bestPlay
            return WingspanAction.PlayBird(card.id, habitat)
        }

        // 2. Evaluate non-play actions.
        val canLay = WingspanActionKind.LAY_EGGS in legalKinds
        val handCards = player.hand.distinct().mapNotNull { WingspanEngine.cardOf(it) }
        val targetForFood = handCards
            .filter { card -> card.habitats.any { player.rowCount(it) < WingspanRules.MAX_BIRDS_PER_HABITAT } }
            .maxByOrNull { scoreCardPotential(state, player, it) }
        val foodNeeded = targetForFood?.let { estimateMissingFood(player, it, state.nectarEnabled) } ?: 0
        val eggNeededForTarget = targetForFood?.let { card ->
            card.habitats.filter { player.rowCount(it) < WingspanRules.MAX_BIRDS_PER_HABITAT }
                .minOfOrNull { WingspanRules.eggCostForSlot(player.rowCount(it)) } ?: 0
        } ?: 0
        val lacksEggsForTarget = targetForFood != null && player.totalEggs() < eggNeededForTarget
        val handIsSmall = player.hand.size <= 3
        val hasGoodTrayCard = state.tray.distinct().any { id ->
            val card = WingspanEngine.cardOf(id) ?: return@any false
            scoreCardPotential(state, player, card) >= 22.0 || card.points >= 5
        }

        if (lastTurnEggPush && canLay) return buildLayEggs(state, player)

        if (targetForFood != null && foodNeeded > 0) {
            return buildGainFood(state, player, targetForFood)
        }
        if (lacksEggsForTarget && canLay) {
            return buildLayEggs(state, player)
        }
        if ((handIsSmall || hasGoodTrayCard) && state.tray.isNotEmpty()) {
            return buildDrawCards(state, player)
        }
        if (canLay) {
            return buildLayEggs(state, player)
        }
        if (bestPlay != null) {
            val (card, habitat) = bestPlay
            return WingspanAction.PlayBird(card.id, habitat)
        }
        // Fallback: always legal actions.
        return when {
            handCards.isEmpty() || player.hand.size <= 4 -> buildDrawCards(state, player)
            else -> buildGainFood(state, player, targetForFood)
        }
    }

    private fun scorePlayingBird(
        state: WingspanMatchState,
        player: WingspanPlayer,
        card: BirdCard,
        habitat: Habitat,
    ): Double {
        val rowCount = player.rowCount(habitat)
        val newCount = rowCount + 1
        var score = scoreCardPotential(state, player, card)
        score += card.points * 7.0
        score -= rowCount * 4.0 // egg cost to play in this column
        // Action breakpoints at 1, 3 and 5 birds.
        if (newCount == 1 || newCount == 3 || newCount == 5) score += 11.0
        if (newCount == 2 || newCount == 4) score += 6.0
        // Goal synergy for the chosen habitat.
        val goal = state.currentRoundGoal
        score += when (goal.type) {
            RoundGoalType.BIRDS_IN_FOREST -> if (habitat == Habitat.FOREST) 14.0 else 0.0
            RoundGoalType.BIRDS_IN_GRASSLAND -> if (habitat == Habitat.GRASSLAND) 14.0 else 0.0
            RoundGoalType.BIRDS_IN_WETLAND -> if (habitat == Habitat.WETLAND) 14.0 else 0.0
            RoundGoalType.TOTAL_BIRDS -> 10.0
            RoundGoalType.NEST_BOWL, RoundGoalType.NEST_CAVITY, RoundGoalType.NEST_GROUND,
            RoundGoalType.NEST_PLATFORM, RoundGoalType.NEST_STAR -> {
                val goalNest = goalNestType(goal.type)
                if (goalNest != null && (card.nest == goalNest ||
                        (card.nest == NestType.STAR && WingspanExpansion.OCEANIA in state.expansions && goalNest != NestType.STAR))
                ) 12.0 else 0.0
            }
            RoundGoalType.LARGE_WINGSPAN_BIRDS -> if (card.wingspanCm >= 100) 10.0 else 0.0
            RoundGoalType.BIRDS_WITH_EGGS -> 4.0
            RoundGoalType.EGGS_IN_FOREST -> if (habitat == Habitat.FOREST) 3.0 else 0.0
            RoundGoalType.EGGS_IN_GRASSLAND -> if (habitat == Habitat.GRASSLAND) 3.0 else 0.0
            RoundGoalType.EGGS_IN_WETLAND -> if (habitat == Habitat.WETLAND) 3.0 else 0.0
        }
        // Bonus-card synergy.
        val bonus = player.bonusCard
        if (bonus != null && WingspanEngine.bonusMatches(bonus, card)) {
            score += 14.0 * bonus.pointsPerMatch
        }
        // Slight preference for earlier rounds to build the engine.
        if (state.round == 1) score += 4.0
        return score
    }

    private fun scoreCardPotential(state: WingspanMatchState, player: WingspanPlayer, card: BirdCard): Double {
        var value = card.points * 4.0 + card.eggLimit * 1.2
        value -= card.foodCostTotal * 1.5
        val bonus = player.bonusCard
        if (bonus != null && WingspanEngine.bonusMatches(bonus, card)) {
            value += 12.0 * bonus.pointsPerMatch
        }
        val power = card.power
        val powerValue = when (power.effect) {
            PowerEffect.GAIN_FOOD -> 6.0 * power.amount
            PowerEffect.LAY_EGG -> 6.5 * power.amount
            PowerEffect.DRAW_CARD -> 7.0 * power.amount
            PowerEffect.CACHE_FOOD -> 5.0 * power.amount
            PowerEffect.TUCK_CARD -> 5.5 * power.amount
            PowerEffect.SCORE_VP -> 6.0 * power.amount
        }
        value += when (power.trigger) {
            PowerTrigger.WHEN_PLAYED -> powerValue
            PowerTrigger.ACTIVATED -> powerValue * 1.35
            PowerTrigger.ROUND_END -> powerValue * 1.2
            PowerTrigger.GAME_END -> 0.0
        }
        return value
    }

    private fun estimateMissingFood(player: WingspanPlayer, card: BirdCard, nectarEnabled: Boolean): Int {
        var missing = 0
        var nectar = if (nectarEnabled) player.foodCount(FoodType.NECTAR) else 0
        var surplus = 0
        for (type in WingspanRules.allFoods(nectarEnabled)) {
            val need = card.foodCost[type] ?: 0
            val have = player.foodCount(type)
            if (type == FoodType.NECTAR) continue
            if (have >= need) {
                surplus += have - need
            } else {
                val gap = need - have
                val coveredByNectar = min(gap, nectar)
                nectar -= coveredByNectar
                missing += gap - coveredByNectar
            }
        }
        if (nectarEnabled) surplus += nectar
        val needNectar = card.foodCost[FoodType.NECTAR] ?: 0
        missing += (needNectar - player.foodCount(FoodType.NECTAR)).coerceAtLeast(0)
        val coveredByPairs = min(missing, surplus / 2)
        return missing - coveredByPairs
    }

    private fun buildGainFood(
        state: WingspanMatchState,
        player: WingspanPlayer,
        target: BirdCard?,
    ): WingspanAction.GainFood {
        val rowCount = player.rowCount(Habitat.FOREST)
        val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
        var discardId: String? = null
        if (extraAllowed && player.hand.size > 1) {
            // Discard the least useful card that is not our target.
            val worst = player.hand.distinct()
                .filter { it != target?.id }
                .mapNotNull { id -> WingspanEngine.cardOf(id)?.let { id to scoreCardPotential(state, player, it) } }
                .minByOrNull { it.second }
            if (worst != null && worst.second < 26.0 && player.hand.size >= 4) {
                discardId = worst.first
            }
        }
        return WingspanAction.GainFood(dieIndices = emptyList(), discardCardId = discardId)
    }

    /**
     * Allocates eggs toward the current round goal when possible:
     * - Eggs-in-habitat goals concentrate eggs in that habitat.
     * - "Birds with eggs" gives one egg to every eggless bird first.
     * - Otherwise it spreads eggs across high-capacity birds.
     */
    fun chooseEggAllocations(
        state: WingspanMatchState,
        player: WingspanPlayer,
        total: Int,
    ): Map<String, Int> {
        if (total <= 0) return emptyMap()
        val result = mutableMapOf<String, Int>()
        var remaining = total
        fun room(pb: com.example.games.wingspan.model.PlacedBird): Int {
            val card = WingspanEngine.cardOf(pb.cardId) ?: return 0
            return (card.eggLimit - pb.eggs - (result[pb.id] ?: 0)).coerceAtLeast(0)
        }
        fun allocateInOrder(candidates: List<Pair<Habitat, com.example.games.wingspan.model.PlacedBird>>) {
            for ((_, pb) in candidates) {
                if (remaining <= 0) break
                val space = room(pb)
                if (space > 0) {
                    val add = min(space, remaining)
                    result[pb.id] = (result[pb.id] ?: 0) + add
                    remaining -= add
                }
            }
        }
        val all = Habitat.entries.flatMap { h -> player.row(h).map { h to it } }
        val goalHabitat = when (state.currentRoundGoal.type) {
            RoundGoalType.EGGS_IN_FOREST -> Habitat.FOREST
            RoundGoalType.EGGS_IN_GRASSLAND -> Habitat.GRASSLAND
            RoundGoalType.EGGS_IN_WETLAND -> Habitat.WETLAND
            else -> null
        }
        if (goalHabitat != null) {
            allocateInOrder(all.filter { it.first == goalHabitat })
            allocateInOrder(all.filter { it.first != goalHabitat })
        } else if (state.currentRoundGoal.type == RoundGoalType.BIRDS_WITH_EGGS) {
            for ((_, pb) in all) {
                if (remaining <= 0) break
                if (pb.eggs == 0 && room(pb) > 0) {
                    result[pb.id] = 1
                    remaining -= 1
                }
            }
            allocateInOrder(all)
        } else {
            allocateInOrder(all.sortedByDescending { (_, pb) -> WingspanEngine.cardOf(pb.cardId)?.eggLimit ?: 0 })
        }
        return result
    }

    private fun buildLayEggs(state: WingspanMatchState, player: WingspanPlayer): WingspanAction.LayEggs {
        val rowCount = player.rowCount(Habitat.GRASSLAND)
        val strength = WingspanRules.actionStrength(rowCount)
        val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
        val capacity = player.allPlaced().sumOf { pb ->
            val card = WingspanEngine.cardOf(pb.cardId)
            ((card?.eggLimit ?: 0) - pb.eggs).coerceAtLeast(0)
        }
        val payExtra = extraAllowed && player.totalFood() >= 3 && capacity >= strength + 1
        val total = strength + if (payExtra) 1 else 0
        return WingspanAction.LayEggs(
            allocations = chooseEggAllocations(state, player, total),
            payFoodForExtra = payExtra,
        )
    }

    private fun buildDrawCards(state: WingspanMatchState, player: WingspanPlayer): WingspanAction.DrawCards {
        val rowCount = player.rowCount(Habitat.WETLAND)
        val strength = WingspanRules.actionStrength(rowCount)
        val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
        val useExtra = extraAllowed && player.totalEggs() >= 2
        val total = strength + if (useExtra) 1 else 0
        val goodTray = state.tray.distinct()
            .mapNotNull { id -> WingspanEngine.cardOf(id)?.let { id to scoreCardPotential(state, player, it) } }
            .sortedByDescending { it.second }
            .filter { it.second >= 20.0 || (WingspanEngine.cardOf(it.first)?.points ?: 0) >= 4 }
            .take(total)
            .map { it.first }
        return WingspanAction.DrawCards(trayCardIds = goodTray, discardEggForExtra = useExtra)
    }

    private fun goalNestType(type: RoundGoalType): NestType? = when (type) {
        RoundGoalType.NEST_BOWL -> NestType.BOWL
        RoundGoalType.NEST_CAVITY -> NestType.CAVITY
        RoundGoalType.NEST_GROUND -> NestType.GROUND
        RoundGoalType.NEST_PLATFORM -> NestType.PLATFORM
        RoundGoalType.NEST_STAR -> NestType.STAR
        else -> null
    }
}
