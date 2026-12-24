package com.example.games.wingspan.engine

import com.example.games.wingspan.data.WingspanCatalog
import com.example.games.wingspan.model.ActionResult
import com.example.games.wingspan.model.BirdCard
import com.example.games.wingspan.model.BirdPower
import com.example.games.wingspan.model.BonusCard
import com.example.games.wingspan.model.BonusCategory
import com.example.games.wingspan.model.FoodType
import com.example.games.wingspan.model.GamePhase
import com.example.games.wingspan.model.GoalScoringMode
import com.example.games.wingspan.model.Habitat
import com.example.games.wingspan.model.LogTone
import com.example.games.wingspan.model.NestType
import com.example.games.wingspan.model.PlayerScore
import com.example.games.wingspan.model.PlacedBird
import com.example.games.wingspan.model.PowerEffect
import com.example.games.wingspan.model.PowerTrigger
import com.example.games.wingspan.model.RoundGoal
import com.example.games.wingspan.model.RoundGoalResult
import com.example.games.wingspan.model.RoundGoalType
import com.example.games.wingspan.model.SeatConfig
import com.example.games.wingspan.model.WingspanAction
import com.example.games.wingspan.model.WingspanExpansion
import com.example.games.wingspan.model.WingspanLogEntry
import com.example.games.wingspan.model.WingspanMatchState
import com.example.games.wingspan.model.WingspanPlayer
import com.example.games.wingspan.model.WingspanRules
import kotlin.math.floor
import kotlin.math.min
import kotlin.random.Random

enum class WingspanActionKind {
    PLAY_BIRD,
    GAIN_FOOD,
    LAY_EGGS,
    DRAW_CARDS,
}

/**
 * Pure, deterministic rules engine for Wingspan (Base + European, Oceania, Asia, Americas).
 * Every mutation returns a fresh [WingspanMatchState]; randomness is derived from match seed
 * and action counter so tests and bot simulations are fully reproducible.
 */
object WingspanEngine {

    private val REGULAR_FACES = listOf(
        FoodType.INVERTEBRATE, FoodType.SEED, FoodType.FISH,
        FoodType.FRUIT, FoodType.RODENT, FoodType.INVERTEBRATE,
    )
    private val NECTAR_FACES = listOf(
        FoodType.NECTAR, FoodType.NECTAR, FoodType.INVERTEBRATE,
        FoodType.SEED, FoodType.FISH, FoodType.FRUIT,
    )

    // ---------------------------------------------------------------------
    // Setup
    // ---------------------------------------------------------------------

    fun createMatch(
        matchId: String,
        seed: Long,
        expansions: Set<WingspanExpansion>,
        seats: List<SeatConfig>,
    ): WingspanMatchState {
        require(seats.isNotEmpty()) { "At least one seat is required" }
        require(seats.size <= 5) { "Wingspan supports at most 5 players" }
        val rng = Random(seed)
        val pool = WingspanCatalog.allBirdIdsFor(expansions)
        val deck = pool.shuffled(rng).toMutableList()
        val discard = mutableListOf<String>()
        val nectarEnabled = WingspanExpansion.OCEANIA in expansions || WingspanExpansion.AMERICAS in expansions

        fun drawOne(): String {
            if (deck.isEmpty()) {
                if (discard.isNotEmpty()) {
                    deck.addAll(discard.shuffled(rng))
                    discard.clear()
                }
            }
            return if (deck.isNotEmpty()) deck.removeAt(0) else pool.random(rng)
        }

        val bonusPool = WingspanCatalog.bonusPoolFor(expansions)
        val bonusDeck = (bonusPool + bonusPool).shuffled(rng) // allow duplicates for 5 seats
        val players = seats.mapIndexed { index, seat ->
            val hand = List(5) { drawOne() }
            val food = WingspanRules.baseFoodSet().associateWith { 1 }.toMutableMap()
            if (WingspanExpansion.AMERICAS in expansions) {
                food[FoodType.NECTAR] = (food[FoodType.NECTAR] ?: 0) + 1
            }
            WingspanPlayer(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                botLevel = seat.botLevel,
                food = food.toMap(),
                hand = hand,
                bonusCard = bonusDeck[index % bonusDeck.size],
                turnsTakenThisRound = 0,
                roundGoalPoints = 0,
            )
        }

        val traySize = 3 +
            (if (WingspanExpansion.ASIA in expansions) 1 else 0) +
            (if (WingspanExpansion.AMERICAS in expansions) 1 else 0)
        val tray = MutableList(traySize) { drawOne() }
        val goalPool = WingspanCatalog.goalPoolFor(expansions).shuffled(rng)
        val roundGoals = List(4) { idx ->
            val mode = if (rng.nextBoolean()) GoalScoringMode.GREEN_MAJORITY else GoalScoringMode.BLUE_PER_TARGET
            RoundGoal(goalPool[idx % goalPool.size], mode)
        }
        val feeder = rollFullFeeder(nectarEnabled, rng)

        return WingspanMatchState(
            matchId = matchId,
            seed = seed,
            expansions = expansions.toSet(),
            players = players,
            deck = deck.toList(),
            tray = tray.toList(),
            discard = discard.toList(),
            feeder = feeder,
            round = 1,
            roundGoals = roundGoals,
            roundGoalResults = emptyList(),
            firstPlayerIndex = 0,
            currentPlayerIndex = 0,
            actionCounter = 0,
            phase = GamePhase.PLAYING,
            log = listOf(
                WingspanLogEntry(
                    id = 1,
                    round = 1,
                    actorName = "Wingspan",
                    messageEn = "A new expedition begins with ${seats.size} player(s).",
                    messageFa = "سفر جدیدی با ${seats.size} بازیکن آغاز شد.",
                    tone = LogTone.SYSTEM,
                ),
            ),
        )
    }

    private fun rollFullFeeder(nectarEnabled: Boolean, rng: Random): List<FoodType> =
        List(5) { index ->
            if (nectarEnabled && index == 0) NECTAR_FACES[rng.nextInt(NECTAR_FACES.size)]
            else REGULAR_FACES[rng.nextInt(REGULAR_FACES.size)]
        }

    private fun rngFor(state: WingspanMatchState, salt: Int = 0): Random =
        Random(state.seed * 31L + state.actionCounter * 1_000_003L + state.round * 97_409L + salt)

    // ---------------------------------------------------------------------
    // Query helpers
    // ---------------------------------------------------------------------

    fun cardOf(cardId: String): BirdCard? = WingspanCatalog.birdsById[cardId]

    fun eggCostToPlay(rowCount: Int): Int = WingspanRules.eggCostForSlot(rowCount)

    fun totalEggs(player: WingspanPlayer): Int = player.totalEggs()

    fun canAffordFood(player: WingspanPlayer, cost: Map<FoodType, Int>, nectarEnabled: Boolean): Boolean =
        computeFoodPayment(player.food, cost, nectarEnabled) != null

    /**
     * Computes which food tokens to spend for [cost]. Uses exact foods first, then Nectar as a
     * wild 1-for-1 food, then any two surplus foods per missing food. Returns null if unaffordable.
     */
    fun computeFoodPayment(
        food: Map<FoodType, Int>,
        cost: Map<FoodType, Int>,
        nectarEnabled: Boolean,
    ): Map<FoodType, Int>? {
        if (cost.isEmpty()) return emptyMap()
        val spend = mutableMapOf<FoodType, Int>()
        val remaining = mutableMapOf<FoodType, Int>()
        fun avail(type: FoodType): Int = food[type] ?: 0

        // 1. Exact matches.
        for ((type, need) in cost) {
            if (need <= 0) continue
            val use = min(need, avail(type))
            if (use > 0) {
                spend[type] = (spend[type] ?: 0) + use
                remaining[type] = need - use
            } else {
                remaining[type] = need
            }
        }
        remaining.entries.removeAll { it.value <= 0 }
        // Recompute available after exact matches (avoid double counting).
        val left = FoodType.entries.associateWith { type -> avail(type) - (spend[type] ?: 0) }.toMutableMap()

        // 2. Nectar wild 1-for-1 for any remaining non-nectar need.
        if (nectarEnabled) {
            for (type in remaining.keys.toList()) {
                if (type == FoodType.NECTAR) continue
                var need = remaining[type] ?: 0
                while (need > 0 && left.getValue(FoodType.NECTAR) > 0) {
                    left[FoodType.NECTAR] = left.getValue(FoodType.NECTAR) - 1
                    spend[FoodType.NECTAR] = (spend[FoodType.NECTAR] ?: 0) + 1
                    need -= 1
                }
                remaining[type] = need
            }
        }
        remaining.entries.removeAll { it.value <= 0 }
        val missing = remaining.values.sum()
        // 3. Two surplus foods substitute for one missing food.
        if (missing > 0) {
            var surplusPairsCost = missing * 2
            val totalSurplus = left.values.sum()
            if (totalSurplus < surplusPairsCost) return null
            // Spend from most abundant foods first; avoid nectar unless nothing else.
            while (surplusPairsCost > 0) {
                val candidate = FoodType.entries
                    .filter { it != FoodType.NECTAR && left.getValue(it) > 0 }
                    .maxByOrNull { left.getValue(it) }
                    ?: FoodType.entries.filter { left.getValue(it) > 0 }.maxByOrNull { left.getValue(it) }
                    ?: return null
                val take = min(left.getValue(candidate), surplusPairsCost)
                left[candidate] = left.getValue(candidate) - take
                spend[candidate] = (spend[candidate] ?: 0) + take
                surplusPairsCost -= take
            }
        }
        // Safety: computeFoodPayment must never overspend.
        for ((type, used) in spend) {
            if (used > (food[type] ?: 0)) return null
        }
        return spend
    }

    fun playableOptions(
        state: WingspanMatchState,
        player: WingspanPlayer,
    ): List<Pair<BirdCard, List<Habitat>>> {
        if (state.phase != GamePhase.PLAYING) return emptyList()
        val result = mutableListOf<Pair<BirdCard, List<Habitat>>>()
        for (cardId in player.hand.distinct()) {
            val card = cardOf(cardId) ?: continue
            val options = card.habitats.filter { habitat ->
                val rowCount = player.rowCount(habitat)
                rowCount < WingspanRules.MAX_BIRDS_PER_HABITAT &&
                    totalEggs(player) >= WingspanRules.eggCostForSlot(rowCount) &&
                    canAffordFood(player, card.foodCost, state.nectarEnabled)
            }
            if (options.isNotEmpty()) result.add(card to options)
        }
        return result
    }

    fun legalActionKinds(state: WingspanMatchState): Set<WingspanActionKind> {
        if (state.phase != GamePhase.PLAYING) return emptySet()
        val player = state.currentPlayer
        val kinds = mutableSetOf(WingspanActionKind.GAIN_FOOD, WingspanActionKind.DRAW_CARDS)
        if (playableOptions(state, player).isNotEmpty()) kinds.add(WingspanActionKind.PLAY_BIRD)
        if (player.allPlaced().any { pb ->
                val card = cardOf(pb.cardId)
                card != null && pb.eggs < card.eggLimit
            }
        ) kinds.add(WingspanActionKind.LAY_EGGS)
        return kinds
    }

    // ---------------------------------------------------------------------
    // Action application
    // ---------------------------------------------------------------------

    private class MutablePlayer(source: WingspanPlayer) {
        val template: WingspanPlayer = source
        val food: MutableMap<FoodType, Int> = source.food.toMutableMap()
        val hand: MutableList<String> = source.hand.toMutableList()
        val birds: MutableMap<Habitat, MutableList<PlacedBird>> =
            Habitat.entries.associateWith { source.row(it).toMutableList() }.toMutableMap()
        val nectarSpent: MutableMap<Habitat, Int> =
            Habitat.entries.associateWith { source.nectarFor(it) }.toMutableMap()
        var turnsTakenThisRound: Int = source.turnsTakenThisRound
        var roundGoalPoints: Int = source.roundGoalPoints
        var extraVp: Int = source.tuckedExtraPoints

        fun addFood(type: FoodType, amount: Int = 1) {
            food[type] = (food[type] ?: 0) + amount
        }

        fun placedBird(birdId: String?): PlacedBird? {
            if (birdId == null) return null
            return birds.values.firstNotNullOfOrNull { list -> list.firstOrNull { it.id == birdId } }
        }

        fun updateBird(birdId: String?, transform: (PlacedBird) -> PlacedBird): Boolean {
            if (birdId == null) return false
            for (habitat in Habitat.entries) {
                val list = birds.getValue(habitat)
                val idx = list.indexOfFirst { it.id == birdId }
                if (idx >= 0) {
                    list[idx] = transform(list[idx])
                    return true
                }
            }
            return false
        }

        fun totalEggs(): Int = birds.values.sumOf { list -> list.sumOf { it.eggs } }

        fun rowCount(habitat: Habitat): Int = birds.getValue(habitat).size

        fun payEggs(amount: Int): Boolean {
            if (amount <= 0) return true
            if (totalEggs() < amount) return false
            var remaining = amount
            // Take eggs from the birds carrying the most first (deterministic).
            while (remaining > 0) {
                var bestHabitat: Habitat? = null
                var bestIndex = -1
                var bestEggs = 0
                for (habitat in Habitat.entries) {
                    val list = birds.getValue(habitat)
                    for (i in list.indices) {
                        if (list[i].eggs > bestEggs) {
                            bestEggs = list[i].eggs
                            bestHabitat = habitat
                            bestIndex = i
                        }
                    }
                }
                if (bestHabitat == null || bestEggs <= 0) return false
                val list = birds.getValue(bestHabitat)
                val take = min(bestEggs, remaining)
                list[bestIndex] = list[bestIndex].copy(eggs = list[bestIndex].eggs - take)
                remaining -= take
            }
            return true
        }

        fun placeEggsAuto(amount: Int, preferBirdId: String? = null): Int {
            if (amount <= 0) return 0
            var remaining = amount
            var placed = 0
            fun tryPlace(list: MutableList<PlacedBird>, index: Int) {
                if (remaining <= 0) return
                val card = cardOf(list[index].cardId) ?: return
                val room = card.eggLimit - list[index].eggs
                if (room > 0) {
                    val add = min(room, remaining)
                    list[index] = list[index].copy(eggs = list[index].eggs + add)
                    remaining -= add
                    placed += add
                }
            }
            if (preferBirdId != null) {
                for (habitat in Habitat.entries) {
                    val list = birds.getValue(habitat)
                    val idx = list.indexOfFirst { it.id == preferBirdId }
                    if (idx >= 0) tryPlace(list, idx)
                }
            }
            for (habitat in Habitat.entries) {
                val list = birds.getValue(habitat)
                for (i in list.indices) {
                    if (remaining <= 0) break
                    if (list[i].id != preferBirdId) tryPlace(list, i)
                }
            }
            return placed
        }

        fun hasEggCapacity(): Boolean = birds.values.any { list ->
            list.any { pb -> val c = cardOf(pb.cardId); c != null && pb.eggs < c.eggLimit }
        }

        fun toPlayer(): WingspanPlayer = template.copy(
            food = food.toMap(),
            hand = hand.toList(),
            birds = Habitat.entries.associateWith { birds.getValue(it).toList() },
            turnsTakenThisRound = turnsTakenThisRound,
            roundGoalPoints = roundGoalPoints,
            nectarSpent = Habitat.entries.associateWith { nectarSpent[it] ?: 0 },
            tuckedExtraPoints = extraVp,
        )
    }

    fun applyAction(
        state: WingspanMatchState,
        action: WingspanAction,
        playerIndex: Int = state.currentPlayerIndex,
    ): ActionResult {
        if (state.phase != GamePhase.PLAYING) {
            return ActionResult(false, state, error = "The match is already over.")
        }
        if (playerIndex != state.currentPlayerIndex) {
            return ActionResult(false, state, error = "It is not that player's turn.")
        }
        val rng = rngFor(state)
        val pool = WingspanCatalog.allBirdIdsFor(state.expansions)
        val deck = state.deck.toMutableList()
        val discard = state.discard.toMutableList()
        val tray = state.tray.toMutableList()
        val feeder = state.feeder.toMutableList()
        val players = state.players.map { MutablePlayer(it) }.toMutableList()
        val logs = state.log.toMutableList()
        var logCounter = logs.size
        var placedCounter = 0
        val nectarEnabled = state.nectarEnabled

        fun drawFromDeck(): String {
            if (deck.isEmpty()) {
                if (discard.isNotEmpty()) {
                    deck.addAll(discard.shuffled(rng))
                    discard.clear()
                }
            }
            return if (deck.isNotEmpty()) deck.removeAt(0) else pool.random(rng)
        }

        fun log(
            actorName: String,
            messageEn: String,
            messageFa: String = "",
            tone: LogTone = LogTone.INFO,
        ) {
            logCounter += 1
            logs.add(
                WingspanLogEntry(
                    id = logCounter,
                    round = state.round,
                    actorName = actorName,
                    messageEn = messageEn,
                    messageFa = messageFa,
                    tone = tone,
                )
            )
            if (logs.size > 120) {
                while (logs.size > 120) logs.removeAt(0)
            }
        }

        fun chooseAnyFood(pw: MutablePlayer, amount: Int): FoodType {
            val enabledFoods = WingspanRules.allFoods(nectarEnabled)
            val needs = enabledFoods.associateWith { 0 }.toMutableMap()
            for (cardId in pw.hand) {
                val card = cardOf(cardId) ?: continue
                for ((type, qty) in card.foodCost) {
                    if (type in needs) {
                        val missing = (qty - (pw.food[type] ?: 0) - (needs[type] ?: 0)).coerceAtLeast(0)
                        needs[type] = (needs[type] ?: 0) + missing
                    }
                }
            }
            val preferred = enabledFoods.maxByOrNull { type ->
                (needs[type] ?: 0) * 10 - (pw.food[type] ?: 0)
            } ?: FoodType.INVERTEBRATE
            return preferred
        }

        fun applyPower(ownerIdx: Int, targetBirdId: String?, power: BirdPower, sourceName: String) {
            if (power.amount <= 0) return
            val pw = players[ownerIdx]
            val actorName = pw.template.name
            when (power.effect) {
                PowerEffect.GAIN_FOOD -> {
                    repeat(power.amount) {
                        val foodType = power.foodType
                            ?.takeIf { it != FoodType.NECTAR || nectarEnabled }
                            ?: chooseAnyFood(pw, 1)
                        pw.addFood(foodType, 1)
                    }
                    val label = power.foodType?.name?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "food"
                    val faFood = when (power.foodType) {
                        FoodType.INVERTEBRATE -> "بی‌مهره"
                        FoodType.SEED -> "دانه"
                        FoodType.FISH -> "ماهی"
                        FoodType.FRUIT -> "میوه"
                        FoodType.RODENT -> "جونده"
                        FoodType.NECTAR -> "شهد"
                        null -> "غذا"
                    }
                    log(
                        actorName,
                        "$sourceName power: gained ${power.amount} $label.",
                        messageFa = "$sourceName قدرت: ${power.amount} $faFood گرفت.",
                        tone = LogTone.POWER,
                    )
                }
                PowerEffect.LAY_EGG -> {
                    val placed = pw.placeEggsAuto(power.amount, targetBirdId)
                    if (placed > 0) {
                        log(
                            actorName,
                            "$sourceName power: laid $placed egg(s).",
                            messageFa = "$sourceName قدرت: $placed تخم گذاشت.",
                            tone = LogTone.POWER,
                        )
                    }
                }
                PowerEffect.DRAW_CARD -> {
                    repeat(power.amount) { pw.hand.add(drawFromDeck()) }
                    log(
                        actorName,
                        "$sourceName power: drew ${power.amount} card(s).",
                        messageFa = "$sourceName قدرت: ${power.amount} کارت کشید.",
                        tone = LogTone.POWER,
                    )
                }
                PowerEffect.CACHE_FOOD -> {
                    pw.updateBird(targetBirdId) { it.copy(cachedFood = it.cachedFood + power.amount) }
                    log(
                        actorName,
                        "$sourceName power: cached ${power.amount} food (+${power.amount} VP).",
                        messageFa = "$sourceName قدرت: ${power.amount} غذا ذخیره کرد (+${power.amount} امتیاز).",
                        tone = LogTone.POWER,
                    )
                }
                PowerEffect.TUCK_CARD -> {
                    repeat(power.amount) { drawFromDeck() }
                    pw.updateBird(targetBirdId) { it.copy(tuckedCards = it.tuckedCards + power.amount) }
                    log(
                        actorName,
                        "$sourceName power: tucked ${power.amount} card(s) (+${power.amount} VP).",
                        messageFa = "$sourceName قدرت: ${power.amount} کارت جاسازی کرد (+${power.amount} امتیاز).",
                        tone = LogTone.POWER,
                    )
                }
                PowerEffect.SCORE_VP -> {
                    pw.extraVp += power.amount
                    log(
                        actorName,
                        "$sourceName power: gained ${power.amount} VP.",
                        messageFa = "$sourceName قدرت: ${power.amount} امتیاز گرفت.",
                        tone = LogTone.POWER,
                    )
                }
            }
        }

        fun activateRowPowers(ownerIdx: Int, habitat: Habitat) {
            val pw = players[ownerIdx]
            val snapshot = pw.birds.getValue(habitat).toList()
            for (pb in snapshot) {
                val card = cardOf(pb.cardId) ?: continue
                if (card.power.trigger == PowerTrigger.ACTIVATED && card.power.amount > 0) {
                    applyPower(ownerIdx, pb.id, card.power, card.nameEn)
                }
            }
        }

        fun playerName(index: Int): String = players[index].template.name

        // -------------------------------------------------------------
        // Action execution
        // -------------------------------------------------------------
        val actor = players[playerIndex]
        val actorName = actor.template.name
        var successMessage = ""

        when (action) {
            is WingspanAction.PlayBird -> {
                val card = cardOf(action.cardId)
                    ?: return ActionResult(false, state, error = "Unknown bird card.")
                if (action.habitat !in card.habitats) {
                    return ActionResult(false, state, error = "${card.nameEn} cannot live in that habitat.")
                }
                if (card.id !in actor.hand) {
                    return ActionResult(false, state, error = "That bird is not in your hand.")
                }
                val habitat = action.habitat
                val rowCount = actor.rowCount(habitat)
                if (rowCount >= WingspanRules.MAX_BIRDS_PER_HABITAT) {
                    return ActionResult(false, state, error = "That habitat row is full.")
                }
                val eggCost = WingspanRules.eggCostForSlot(rowCount)
                if (actor.totalEggs() < eggCost) {
                    return ActionResult(false, state, error = "You need $eggCost egg(s) to play in that slot.")
                }
                val payment = computeFoodPayment(actor.food, card.foodCost, nectarEnabled)
                    ?: return ActionResult(false, state, error = "You cannot afford the food cost for ${card.nameEn}.")
                // Pay food.
                for ((type, qty) in payment) {
                    actor.food[type] = ((actor.food[type] ?: 0) - qty).coerceAtLeast(0)
                    if (type == FoodType.NECTAR && qty > 0) {
                        actor.nectarSpent[habitat] = (actor.nectarSpent[habitat] ?: 0) + qty
                    }
                }
                // Pay eggs.
                if (!actor.payEggs(eggCost)) {
                    return ActionResult(false, state, error = "Not enough eggs.")
                }
                // Remove from hand and place.
                actor.hand.remove(card.id)
                placedCounter += 1
                val newId = "pb_${state.actionCounter + 1}_${playerIndex}_${placedCounter}_${card.id}"
                actor.birds.getValue(habitat).add(PlacedBird(id = newId, cardId = card.id))
                val costText = card.foodCost.entries.joinToString(" + ") { "${it.value} ${it.key.name.lowercase()}" }
                val faHabitat = when (habitat) {
                    Habitat.FOREST -> "جنگل"
                    Habitat.GRASSLAND -> "چمنزار"
                    Habitat.WETLAND -> "تالاب"
                }
                log(
                    actorName,
                    "Played ${card.nameEn} into ${habitat.name.lowercase()} (cost: $costText${ if (eggCost > 0) ", $eggCost egg" else "" }).",
                    messageFa = "${card.nameEn} را در $faHabitat بازی کرد (هزینه: $costText${ if (eggCost > 0) "، $eggCost تخم" else "" }).",
                    tone = LogTone.ACTION,
                )
                if (card.power.trigger == PowerTrigger.WHEN_PLAYED && card.power.amount > 0) {
                    applyPower(playerIndex, newId, card.power, card.nameEn)
                }
                successMessage = "${card.nameEn} joined your ${habitat.name.lowercase()}."
            }

            is WingspanAction.GainFood -> {
                val rowCount = actor.rowCount(Habitat.FOREST)
                val strength = WingspanRules.actionStrength(rowCount)
                val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
                val discardId = action.discardCardId
                if (discardId != null) {
                    if (!extraAllowed) {
                        return ActionResult(false, state, error = "Discarding for an extra die is only available with 2 or 4 forest birds.")
                    }
                    if (discardId !in actor.hand) {
                        return ActionResult(false, state, error = "That card is not in your hand to discard.")
                    }
                }
                val totalDice = strength + if (discardId != null) 1 else 0
                if (action.dieIndices.size > totalDice) {
                    return ActionResult(false, state, error = "You may take only $totalDice food dice.")
                }
                if (action.dieIndices.distinct().size != action.dieIndices.size) {
                    return ActionResult(false, state, error = "Duplicate food die selected.")
                }
                if (action.dieIndices.any { it < 0 || it >= feeder.size }) {
                    return ActionResult(false, state, error = "Selected food die is no longer in the birdfeeder.")
                }
                if (discardId != null) {
                    actor.hand.remove(discardId)
                    discard.add(discardId)
                }
                val gained = mutableMapOf<FoodType, Int>()
                fun gain(type: FoodType) {
                    actor.addFood(type, 1)
                    gained[type] = (gained[type] ?: 0) + 1
                }
                // Explicit picks reference the feeder snapshot before removals.
                val explicitFaces = action.dieIndices.map { feeder[it] }
                action.dieIndices.sortedDescending().forEach { feeder.removeAt(it) }
                if (feeder.isEmpty()) feeder.addAll(rollFullFeeder(nectarEnabled, rng))
                explicitFaces.forEach { gain(it) }
                var taken = explicitFaces.size
                // Auto-fill remaining dice, choosing foods most useful for the hand.
                while (taken < totalDice) {
                    if (feeder.isEmpty()) feeder.addAll(rollFullFeeder(nectarEnabled, rng))
                    val bestIndex = bestFeederIndexFor(actor, feeder, nectarEnabled)
                    val face = feeder.removeAt(bestIndex)
                    if (feeder.isEmpty()) feeder.addAll(rollFullFeeder(nectarEnabled, rng))
                    gain(face)
                    taken += 1
                }
                val gainedText = gained.entries.joinToString(", ") { "${it.value} ${it.key.name.lowercase()}" }
                log(
                    actorName,
                    "Gained food from the birdfeeder: $gainedText.",
                    messageFa = "از دان‌خوری غذا گرفت: $gainedText.",
                    tone = LogTone.ACTION,
                )
                activateRowPowers(playerIndex, Habitat.FOREST)
                successMessage = "Gained $gainedText."
            }

            is WingspanAction.LayEggs -> {
                val rowCount = actor.rowCount(Habitat.GRASSLAND)
                val strength = WingspanRules.actionStrength(rowCount)
                val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
                val useExtra = action.payFoodForExtra
                if (useExtra) {
                    if (!extraAllowed) {
                        return ActionResult(false, state, error = "Paying food for an extra egg is only available with 2 or 4 grassland birds.")
                    }
                    if (actor.food.values.sum() <= 0) {
                        return ActionResult(false, state, error = "You have no food to pay for an extra egg.")
                    }
                }
                val totalEggs = strength + if (useExtra) 1 else 0
                if (action.allocations.values.any { it < 0 }) {
                    return ActionResult(false, state, error = "Egg allocations cannot be negative.")
                }
                val requestedEggs = action.allocations.values.sum()
                if (requestedEggs > totalEggs) {
                    return ActionResult(false, state, error = "You may place only $totalEggs egg(s).")
                }
                if (action.allocations.isEmpty()) {
                    if (!actor.hasEggCapacity()) {
                        return ActionResult(false, state, error = "None of your birds can hold another egg.")
                    }
                } else {
                    for ((birdId, count) in action.allocations) {
                        if (count == 0) continue
                        val pb = actor.placedBird(birdId)
                            ?: return ActionResult(false, state, error = "Unknown bird for egg placement.")
                        val card = cardOf(pb.cardId)
                            ?: return ActionResult(false, state, error = "Unknown bird card.")
                        if (pb.eggs + count > card.eggLimit) {
                            return ActionResult(false, state, error = "${card.nameEn} can hold at most ${card.eggLimit} egg(s).")
                        }
                    }
                }
                val totalFreeCapacity = actor.birds.values.flatten().sumOf { pb ->
                    val limit = cardOf(pb.cardId)?.eggLimit ?: 0
                    (limit - pb.eggs).coerceAtLeast(0)
                }
                if (action.allocations.isNotEmpty() && requestedEggs == 0 && totalFreeCapacity > 0) {
                    return ActionResult(false, state, error = "Place at least one egg on a bird with free capacity.")
                }
                val willLayCount = if (action.allocations.isEmpty()) minOf(totalEggs, totalFreeCapacity) else requestedEggs
                val actuallyNeedsExtra = useExtra && willLayCount > strength
                if (useExtra && action.allocations.isNotEmpty() && requestedEggs <= strength) {
                    return ActionResult(false, state, error = "Allocate the extra egg (more than $strength) when paying food for an extra egg.")
                }
                if (actuallyNeedsExtra) {
                    // Pay 1 food (choose the most abundant, avoiding nectar when possible).
                    val payType = actor.food.entries
                        .filter { it.value > 0 }
                        .sortedWith(compareBy<Map.Entry<FoodType, Int>> { it.key == FoodType.NECTAR }.thenByDescending { it.value })
                        .firstOrNull()?.key
                        ?: return ActionResult(false, state, error = "No food available.")
                    actor.food[payType] = (actor.food[payType] ?: 0) - 1
                }
                var placedTotal = 0
                if (action.allocations.isEmpty()) {
                    placedTotal = actor.placeEggsAuto(if (actuallyNeedsExtra) totalEggs else strength)
                } else {
                    for ((birdId, count) in action.allocations) {
                        if (count <= 0) continue
                        actor.updateBird(birdId) { it.copy(eggs = it.eggs + count) }
                        placedTotal += count
                    }
                }
                log(actorName, "Laid $placedTotal egg(s).", messageFa = "$placedTotal تخم گذاشت.", tone = LogTone.ACTION)
                activateRowPowers(playerIndex, Habitat.GRASSLAND)
                successMessage = "Laid $placedTotal egg(s)."
            }

            is WingspanAction.DrawCards -> {
                val rowCount = actor.rowCount(Habitat.WETLAND)
                val strength = WingspanRules.actionStrength(rowCount)
                val extraAllowed = WingspanRules.optionalExtraAvailable(rowCount)
                val useExtra = action.discardEggForExtra
                if (useExtra) {
                    if (!extraAllowed) {
                        return ActionResult(false, state, error = "Discarding an egg for an extra card is only available with 2 or 4 wetland birds.")
                    }
                    if (actor.totalEggs() < 1) {
                        return ActionResult(false, state, error = "You have no egg to discard.")
                    }
                }
                val totalCards = strength + if (useExtra) 1 else 0
                if (action.trayCardIds.size > totalCards) {
                    return ActionResult(false, state, error = "You may draw only $totalCards card(s).")
                }
                if (action.trayCardIds.distinct().size != action.trayCardIds.size) {
                    return ActionResult(false, state, error = "Duplicate tray card selected.")
                }
                for (id in action.trayCardIds) {
                    if (id !in tray) {
                        return ActionResult(false, state, error = "That card is not in the bird tray.")
                    }
                }
                if (useExtra) actor.payEggs(1)
                var drawn = 0
                for (id in action.trayCardIds) {
                    tray.remove(id)
                    actor.hand.add(id)
                    drawn += 1
                }
                while (drawn < totalCards) {
                    actor.hand.add(drawFromDeck())
                    drawn += 1
                }
                log(actorName, "Drew $drawn bird card(s).", messageFa = "$drawn کارت پرنده کشید.", tone = LogTone.ACTION)
                activateRowPowers(playerIndex, Habitat.WETLAND)
                successMessage = "Drew $drawn bird card(s)."
            }
        }

        // -------------------------------------------------------------
        // End turn / round / game
        // -------------------------------------------------------------
        actor.turnsTakenThisRound += 1
        var nextRound = state.round
        var nextPhase = state.phase
        var nextFirstPlayer = state.firstPlayerIndex
        var nextCurrentPlayer = state.currentPlayerIndex
        val newGoalResults = state.roundGoalResults.toMutableList()

        val required = state.turnsPerPlayerThisRound
        val roundComplete = players.all { it.turnsTakenThisRound >= required }
        if (roundComplete) {
            // Trigger round-end powers before goal scoring.
            for (idx in players.indices) {
                val pw = players[idx]
                for (habitat in Habitat.entries) {
                    for (pb in pw.birds.getValue(habitat).toList()) {
                        val card = cardOf(pb.cardId) ?: continue
                        if (card.power.trigger == PowerTrigger.ROUND_END && card.power.amount > 0) {
                            applyPower(idx, pb.id, card.power, card.nameEn)
                        }
                    }
                }
            }
            // Score the round goal.
            val goal = state.roundGoals[(state.round - 1).coerceIn(0, state.roundGoals.lastIndex)]
            val workingState = state.copy(
                players = players.map { it.toPlayer() },
                deck = deck.toList(),
                tray = tray.toList(),
                discard = discard.toList(),
                feeder = feeder.toList(),
            )
            val counts = players.associate { pw ->
                pw.template.id to countGoal(workingState, pw.toPlayer(), goal.type)
            }
            val points: Map<String, Int> = when (goal.mode) {
                GoalScoringMode.GREEN_MAJORITY -> rankPoints(counts, WingspanRules.MAJORITY_POINTS)
                GoalScoringMode.BLUE_PER_TARGET -> counts.mapValues { (_, v) -> min(v, WingspanRules.BLUE_GOAL_CAP) }
            }
            for (pw in players) {
                pw.roundGoalPoints += (points[pw.template.id] ?: 0)
            }
            newGoalResults.add(
                RoundGoalResult(
                    round = state.round,
                    goal = goal,
                    countsByPlayer = counts.toMap(),
                    pointsByPlayer = points,
                )
            )
            log(
                "Wingspan",
                "Round ${state.round} ends — goal scored.",
                messageFa = "دور ${state.round} پایان یافت — هدف دور امتیازدهی شد.",
                tone = LogTone.ROUND,
            )
            // Oceania: discard unused nectar at round end.
            if (WingspanExpansion.OCEANIA in state.expansions) {
                for (pw in players) {
                    if ((pw.food[FoodType.NECTAR] ?: 0) > 0) {
                        pw.food[FoodType.NECTAR] = 0
                    }
                }
            }
            // Discard tray & refill.
            discard.addAll(tray)
            tray.clear()
            repeat(state.traySize) { tray.add(drawFromDeck()) }

            if (state.round >= WingspanRules.ROUNDS) {
                nextPhase = GamePhase.GAME_OVER
                nextRound = state.round
                for (pw in players) pw.turnsTakenThisRound = 0
            } else {
                nextRound = state.round + 1
                nextFirstPlayer = (state.firstPlayerIndex + 1) % players.size
                nextCurrentPlayer = nextFirstPlayer
                for (pw in players) pw.turnsTakenThisRound = 0
                log(
                    "Wingspan",
                    "Round $nextRound begins. ${playerName(nextFirstPlayer)} has the first-player token.",
                    messageFa = "دور $nextRound آغاز شد. ${playerName(nextFirstPlayer)} نشانه شروع را دارد.",
                    tone = LogTone.ROUND,
                )
            }
        } else {
            // Advance to the next player who still has turns left this round.
            var candidate = (state.currentPlayerIndex + 1) % players.size
            var guard = 0
            while (players[candidate].turnsTakenThisRound >= required && guard < players.size * 2) {
                candidate = (candidate + 1) % players.size
                guard += 1
            }
            nextCurrentPlayer = candidate
        }

        val newState = state.copy(
            players = players.map { it.toPlayer() },
            deck = deck.toList(),
            tray = tray.toList(),
            discard = discard.toList(),
            feeder = feeder.toList(),
            round = nextRound,
            roundGoalResults = newGoalResults,
            firstPlayerIndex = nextFirstPlayer,
            currentPlayerIndex = nextCurrentPlayer,
            actionCounter = state.actionCounter + 1,
            phase = nextPhase,
            log = logs.toList(),
            roundGoals = state.roundGoals,
        )
        return ActionResult(ok = true, state = newState, message = successMessage)
    }

    private fun bestFeederIndexFor(
        player: MutablePlayer,
        feeder: List<FoodType>,
        nectarEnabled: Boolean,
    ): Int {
        val enabled = WingspanRules.allFoods(nectarEnabled).toSet()
        val needs = mutableMapOf<FoodType, Int>()
        for (cardId in player.hand) {
            val card = cardOf(cardId) ?: continue
            for ((type, qty) in card.foodCost) {
                if (type in enabled) {
                    needs[type] = (needs[type] ?: 0) + qty
                }
            }
        }
        var bestIdx = 0
        var bestScore = Int.MIN_VALUE
        feeder.forEachIndexed { index, face ->
            val needScore = ((needs[face] ?: 0) - (player.food[face] ?: 0)) * 10
            val scarcity = 5 - (player.food[face] ?: 0).coerceAtMost(5)
            val score = needScore + scarcity
            if (score > bestScore) {
                bestScore = score
                bestIdx = index
            }
        }
        return bestIdx
    }

    // ---------------------------------------------------------------------
    // Scoring
    // ---------------------------------------------------------------------

    fun countGoal(state: WingspanMatchState, player: WingspanPlayer, type: RoundGoalType): Int {
        val all = player.allPlaced().mapNotNull { pb -> cardOf(pb.cardId)?.let { it to pb } }
        return when (type) {
            RoundGoalType.BIRDS_IN_FOREST -> player.rowCount(Habitat.FOREST)
            RoundGoalType.BIRDS_IN_GRASSLAND -> player.rowCount(Habitat.GRASSLAND)
            RoundGoalType.BIRDS_IN_WETLAND -> player.rowCount(Habitat.WETLAND)
            RoundGoalType.EGGS_IN_FOREST -> player.row(Habitat.FOREST).sumOf { it.eggs }
            RoundGoalType.EGGS_IN_GRASSLAND -> player.row(Habitat.GRASSLAND).sumOf { it.eggs }
            RoundGoalType.EGGS_IN_WETLAND -> player.row(Habitat.WETLAND).sumOf { it.eggs }
            RoundGoalType.BIRDS_WITH_EGGS -> player.allPlaced().count { it.eggs > 0 }
            RoundGoalType.NEST_BOWL -> all.count { nestMatchesGoal(it.first.nest, NestType.BOWL, state) }
            RoundGoalType.NEST_CAVITY -> all.count { nestMatchesGoal(it.first.nest, NestType.CAVITY, state) }
            RoundGoalType.NEST_GROUND -> all.count { nestMatchesGoal(it.first.nest, NestType.GROUND, state) }
            RoundGoalType.NEST_PLATFORM -> all.count { nestMatchesGoal(it.first.nest, NestType.PLATFORM, state) }
            RoundGoalType.NEST_STAR -> all.count { it.first.nest == NestType.STAR }
            RoundGoalType.TOTAL_BIRDS -> player.totalBirds()
            RoundGoalType.LARGE_WINGSPAN_BIRDS -> all.count { it.first.wingspanCm >= 100 }
        }
    }

    private fun nestMatchesGoal(nest: NestType, goalNest: NestType, state: WingspanMatchState): Boolean {
        if (nest == goalNest) return true
        if (nest == NestType.STAR && WingspanExpansion.OCEANIA in state.expansions && goalNest != NestType.STAR) return true
        return false
    }

    /**
     * Majority ranking with tie splitting: tied players split the points for their place and the
     * next place(s), rounding down; following places are skipped. Zero counts never score.
     */
    fun rankPoints(counts: Map<String, Int>, schedule: List<Int>): Map<String, Int> {
        val result = counts.keys.associateWith { 0 }.toMutableMap()
        val positive = counts.filterValues { it > 0 }
        if (positive.isEmpty()) return result
        val sortedCounts = positive.values.distinct().sortedDescending()
        var place = 1
        for (count in sortedCounts) {
            val tied = positive.filterValues { it == count }.keys
            val groupSize = tied.size
            var sum = 0
            for (p in place until place + groupSize) {
                if (p - 1 < schedule.size) sum += schedule[p - 1]
            }
            val each = floor(sum.toDouble() / groupSize).toInt()
            for (id in tied) result[id] = each
            place += groupSize
            if (place > schedule.size) break
        }
        return result
    }

    fun bonusMatches(bonus: BonusCard, card: BirdCard): Boolean = when (bonus.category) {
        BonusCategory.FOREST_BIRDS -> Habitat.FOREST in card.habitats
        BonusCategory.GRASSLAND_BIRDS -> Habitat.GRASSLAND in card.habitats
        BonusCategory.WETLAND_BIRDS -> Habitat.WETLAND in card.habitats
        BonusCategory.CAVITY_NESTS -> card.nest == NestType.CAVITY
        BonusCategory.BOWL_NESTS -> card.nest == NestType.BOWL
        BonusCategory.PLATFORM_NESTS -> card.nest == NestType.PLATFORM
        BonusCategory.GROUND_NESTS -> card.nest == NestType.GROUND
        BonusCategory.STAR_NESTS -> card.nest == NestType.STAR
        BonusCategory.LARGE_WINGSPAN -> card.wingspanCm >= 100
        BonusCategory.SMALL_WINGSPAN -> card.wingspanCm <= 40
        BonusCategory.HIGH_EGG_LIMIT -> card.eggLimit >= 4
        BonusCategory.FIVE_EGG_BIRDS -> card.eggLimit >= 5
    }

    fun scoreMatch(state: WingspanMatchState): List<PlayerScore> {
        val playerCount = state.players.size
        val duetEligible = WingspanExpansion.ASIA in state.expansions &&
            playerCount == 2 &&
            state.players.all { it.hasBirdInAllHabitats() }

        val nectarPointsByPlayer: Map<String, Int> = if (state.nectarMajorityScoringEnabled) {
            val totals = state.players.associate { it.id to 0 }.toMutableMap()
            for (habitat in Habitat.entries) {
                val counts = state.players.associate { it.id to it.nectarFor(habitat) }
                val points = rankPoints(counts, WingspanRules.NECTAR_MAJORITY_POINTS)
                for ((id, pts) in points) totals[id] = (totals[id] ?: 0) + pts
            }
            totals
        } else {
            state.players.associate { it.id to 0 }
        }

        val raw = state.players.map { player ->
            val placedCards = player.allPlaced().mapNotNull { pb -> cardOf(pb.cardId)?.let { it to pb } }
            val birdPoints = placedCards.sumOf { it.first.points }
            val eggPoints = player.totalEggs()
            val cachedPoints = player.totalCachedFood()
            val tuckedPoints = player.totalTucked()
            val bonus = player.bonusCard
            val bonusPoints = if (bonus == null) 0 else {
                placedCards.count { bonusMatches(bonus, it.first) } * bonus.pointsPerMatch
            }
            val gameEndVp = placedCards
                .filter { it.first.power.trigger == PowerTrigger.GAME_END && it.first.power.effect == PowerEffect.SCORE_VP }
                .sumOf { it.first.power.amount }
            val extra = player.tuckedExtraPoints + gameEndVp
            val nectar = nectarPointsByPlayer[player.id] ?: 0
            val duet = if (duetEligible) 3 else 0
            val total = birdPoints + eggPoints + cachedPoints + tuckedPoints + bonusPoints +
                player.roundGoalPoints + nectar + duet + extra
            PlayerScore(
                playerId = player.id,
                playerName = player.name,
                birdPoints = birdPoints,
                eggPoints = eggPoints,
                cachedFoodPoints = cachedPoints,
                tuckedPoints = tuckedPoints,
                bonusPoints = bonusPoints,
                roundGoalPoints = player.roundGoalPoints,
                nectarPoints = nectar,
                duetBonus = duet,
                extraPoints = extra,
                total = total,
                unusedFood = player.totalFood(),
            )
        }

        val sorted = raw.sortedWith(
            compareByDescending<PlayerScore> { it.total }.thenByDescending { it.unusedFood }
        )
        val ranked = mutableListOf<PlayerScore>()
        var lastTotal: Int? = null
        var lastFood: Int? = null
        var lastRank = 1
        sorted.forEachIndexed { index, score ->
            val rank = if (score.total == lastTotal && score.unusedFood == lastFood) lastRank else index + 1
            ranked.add(score.copy(rank = rank))
            lastTotal = score.total
            lastFood = score.unusedFood
            lastRank = rank
        }
        return ranked
    }

    // Explicit debugging helpers used by tests.
    fun requiredTurns(round: Int): Int = WingspanRules.requiredTurnsForRound(round)
    fun actionStrength(birdCount: Int): Int = WingspanRules.actionStrength(birdCount)
    fun optionalExtraAvailable(birdCount: Int): Boolean = WingspanRules.optionalExtraAvailable(birdCount)
}
