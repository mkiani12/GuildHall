package com.example.games.hokm.engine

import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPhase
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrick
import com.example.games.hokm.model.HokmTrumpMode
import kotlin.random.Random

/**
 * Public-information tracker and PIMC world sampler for Persian Hokm.
 * Reads ONLY the bot's own hand, completed tricks, current trick plays, and
 * public hand counts — NEVER inspects hidden opponent/partner hands on live states.
 */
internal data class HokmBotKnowledge(
    val seat: Int,
    val ownHand: List<HokmCard>,
    val seenIds: Set<String>,
    val unseenCards: List<HokmCard>,
    val unseenBySuit: Map<HokmSuit, List<HokmCard>>,
    val voids: Map<Int, Set<HokmSuit>>,
    val handCounts: Map<Int, Int>,
) {
    fun unseenTrumpsCount(trumpSuit: HokmSuit?): Int =
        if (trumpSuit == null) 0 else unseenBySuit[trumpSuit]?.size ?: 0

    fun isVoid(otherSeat: Int, suit: HokmSuit): Boolean =
        suit in voids[otherSeat].orEmpty()

    fun isBossInSuit(card: HokmCard, trumpMode: HokmTrumpMode?): Boolean {
        val myStrength = card.effectiveStrength(trumpMode)
        val remainingInSuit = unseenBySuit[card.suit].orEmpty()
        return remainingInSuit.none { it.effectiveStrength(trumpMode) > myStrength }
    }

    fun higherUnseenInSuitCount(card: HokmCard, trumpMode: HokmTrumpMode?): Int {
        val myStrength = card.effectiveStrength(trumpMode)
        return unseenBySuit[card.suit].orEmpty().count { it.effectiveStrength(trumpMode) > myStrength }
    }

    /**
     * Determinizes unseen cards into other seats' hands while honoring exact
     * hand counts and inferred suit voids. Never touches hidden live hands.
     */
    fun sampleWorld(state: HokmMatchState, random: Random): HokmMatchState? {
        val otherSeats = (0 until HokmMatchState.SEAT_COUNT).filter { it != seat }
        val expectedTotal = otherSeats.sumOf { handCounts[it] ?: 0 }
        if (expectedTotal != unseenCards.size) return null

        repeat(10) {
            val allocated = otherSeats.associateWith { mutableListOf<HokmCard>() }
            val pool = unseenCards.shuffled(random)
            var ok = true

            // Assign most-constrained cards first (cards belonging to suits with the most void seats)
            val ordered = pool.sortedByDescending { card ->
                otherSeats.count { s -> card.suit in voids[s].orEmpty() }
            }
            for (card in ordered) {
                val eligible = otherSeats.filter { s ->
                    val target = handCounts[s] ?: 0
                    allocated[s]!!.size < target && card.suit !in voids[s].orEmpty()
                }
                val pick = if (eligible.isNotEmpty()) {
                    // Weight slightly by remaining open slots to keep distribution uniform
                    val totalSlots = eligible.sumOf { (handCounts[it] ?: 0) - allocated[it]!!.size }
                    var roll = random.nextInt(totalSlots.coerceAtLeast(1))
                    var chosen = eligible.first()
                    for (s in eligible) {
                        val slots = (handCounts[s] ?: 0) - allocated[s]!!.size
                        if (roll < slots) {
                            chosen = s
                            break
                        }
                        roll -= slots
                    }
                    chosen
                } else {
                    ok = false
                    break
                }
                allocated[pick]!!.add(card)
            }
            if (ok) {
                val sampledPlayers = state.players.map { player ->
                    if (player.seat == seat) player
                    else player.copy(hand = allocated[player.seat]?.toList().orEmpty())
                }
                return state.copy(players = sampledPlayers)
            }
        }

        // Fallback ignoring void constraints if a rare deadlock occurred
        val fallbackPool = unseenCards.shuffled(random)
        var cursor = 0
        val sampledPlayers = state.players.map { player ->
            if (player.seat == seat) {
                player
            } else {
                val count = handCounts[player.seat] ?: 0
                val slice = fallbackPool.subList(cursor, (cursor + count).coerceAtMost(fallbackPool.size))
                cursor += count
                player.copy(hand = slice)
            }
        }
        return state.copy(players = sampledPlayers)
    }

    companion object {
        fun fromState(state: HokmMatchState, seat: Int): HokmBotKnowledge {
            val ownHand = state.playerAt(seat)?.hand.orEmpty()
            val seenIds = mutableSetOf<String>()
            ownHand.forEach { seenIds += it.id }

            val voids = (0 until HokmMatchState.SEAT_COUNT).associateWith { mutableSetOf<HokmSuit>() }
            val recordTrick: (HokmTrick) -> Unit = { trick ->
                val leadSuit = trick.leadSuit
                trick.plays.forEach { play ->
                    seenIds += play.card.id
                    if (leadSuit != null && play.card.suit != leadSuit) {
                        voids[play.seat]?.add(leadSuit)
                    }
                }
            }
            state.completedTricks.forEach(recordTrick)
            state.currentTrick?.let(recordTrick)

            val unseenCards = HokmCard.fullDeck().filter { it.id !in seenIds }
            val unseenBySuit = HokmSuit.entries.associateWith { suit ->
                unseenCards.filter { it.suit == suit }
            }
            val handCounts = state.players.associate { it.seat to it.hand.size }

            return HokmBotKnowledge(
                seat = seat,
                ownHand = ownHand,
                seenIds = seenIds,
                unseenCards = unseenCards,
                unseenBySuit = unseenBySuit,
                voids = voids.mapValues { it.value.toSet() },
                handCounts = handCounts,
            )
        }
    }
}

/**
 * Fast rollout and endgame solver run ONLY on sampled Hokm worlds (never live hidden hands).
 */
internal object HokmBotSimulator {

    fun evaluateCandidate(
        world: HokmMatchState,
        seat: Int,
        card: HokmCard,
        botTeam: Int,
        maxRolloutTricks: Int = 7,
    ): Int {
        val after = HokmEngine.reduce(world, HokmAction.PlayCard(seat, card.id))
        if (!after.accepted) return Int.MIN_VALUE
        var current = after.state
        val startTricks = current.completedTricks.size
        var guard = 0
        while (current.phase == HokmPhase.PLAYING &&
            current.completedTricks.size - startTricks < maxRolloutTricks &&
            guard++ < 56
        ) {
            val turnSeat = current.currentSeat
            val nextCard = fastWorldCard(current, turnSeat) ?: break
            val step = HokmEngine.reduce(current, HokmAction.PlayCard(turnSeat, nextCard.id))
            if (!step.accepted) break
            current = step.state
        }
        return scoreWorldOutcome(current, botTeam)
    }

    fun solveEndgame(
        world: HokmMatchState,
        seat: Int,
        botTeam: Int,
        maxCards: Int = 12,
        maxNodes: Int = 4500,
    ): HokmCard? {
        val totalCards = world.players.sumOf { it.hand.size }
        if (totalCards > maxCards) return null
        val legal = HokmEngine.legalCards(world, seat)
        if (legal.size <= 1) return legal.firstOrNull()

        val budget = intArrayOf(maxNodes)
        var bestCard: HokmCard? = null
        var bestScore = Int.MIN_VALUE
        val ordered = legal.sortedByDescending { it.effectiveStrength(world.trumpMode) }
        for (card in ordered) {
            val after = HokmEngine.reduce(world, HokmAction.PlayCard(seat, card.id))
            if (!after.accepted) continue
            val value = minimax(after.state, botTeam, 0, Int.MIN_VALUE + 1, Int.MAX_VALUE - 1, budget)
            if (budget[0] <= 0 && bestCard != null) break
            if (value > bestScore) {
                bestScore = value
                bestCard = card
            }
        }
        return bestCard
    }

    private fun minimax(
        state: HokmMatchState,
        botTeam: Int,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        budget: IntArray,
    ): Int {
        budget[0]--
        if (state.phase != HokmPhase.PLAYING || depth > 14 || budget[0] <= 0) {
            return scoreWorldOutcome(state, botTeam)
        }
        val seat = state.currentSeat
        val legal = HokmEngine.legalCards(state, seat)
        if (legal.isEmpty()) return scoreWorldOutcome(state, botTeam)
        val maximizing = (seat % 2) == botTeam
        var alpha = alphaIn
        var beta = betaIn
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE - 1
        val ordered = if (maximizing) {
            legal.sortedByDescending { it.effectiveStrength(state.trumpMode) }
        } else {
            legal.sortedBy { it.effectiveStrength(state.trumpMode) }
        }
        for (card in ordered) {
            val after = HokmEngine.reduce(state, HokmAction.PlayCard(seat, card.id))
            if (!after.accepted) continue
            val v = minimax(after.state, botTeam, depth + 1, alpha, beta, budget)
            if (maximizing) {
                if (v > best) best = v
                if (best > alpha) alpha = best
            } else {
                if (v < best) best = v
                if (best < beta) beta = best
            }
            if (alpha >= beta || budget[0] <= 0) break
        }
        return best
    }

    private fun scoreWorldOutcome(state: HokmMatchState, botTeam: Int): Int {
        val myTricks = state.teamTrickCount(botTeam)
        val oppTricks = state.teamTrickCount(1 - botTeam)
        var score = (myTricks - oppTricks) * 20 + myTricks * 4
        if (state.phase == HokmPhase.HAND_SUMMARY || state.phase == HokmPhase.MATCH_OVER || state.phase == HokmPhase.BAAM_DECISION) {
            val summary = state.lastRoundSummary
            if (summary != null) {
                val pts = if (summary.winningTeam == botTeam) summary.pointsAwarded else -summary.pointsAwarded
                score += pts * 120
            } else if (state.phase == HokmPhase.BAAM_DECISION) {
                score += if (myTricks >= 7) 260 else -260
            }
        }
        return score
    }

    private fun fastWorldCard(state: HokmMatchState, seat: Int): HokmCard? {
        val legal = HokmEngine.legalCards(state, seat)
        if (legal.size <= 1) return legal.firstOrNull()
        val trumpMode = state.trumpMode
        val trumpSuit = trumpMode?.suit
        val plays = state.currentTrick?.plays.orEmpty()
        val partnerSeat = (seat + 2) % HokmMatchState.SEAT_COUNT
        val enemyCards = state.players.filter { it.teamId != seat % 2 }.flatMap { it.hand }

        if (plays.isEmpty()) {
            // Pull trumps if we hold boss trump and enemies have trumps
            if (trumpSuit != null) {
                val enemyTrumps = enemyCards.count { it.suit == trumpSuit }
                val ownTrumps = legal.filter { it.suit == trumpSuit }
                if (enemyTrumps > 0 && ownTrumps.size >= 3 && seat % 2 == state.hakemTeam) {
                    return ownTrumps.maxByOrNull { it.effectiveStrength(trumpMode) } ?: ownTrumps.first()
                }
            }
            // Cash safe boss side-suit winner
            val nonTrumps = legal.filter { it.suit != trumpSuit }
            val safeBoss = nonTrumps.firstOrNull { card ->
                val oppHasHigher = enemyCards.any { it.suit == card.suit && it.effectiveStrength(trumpMode) > card.effectiveStrength(trumpMode) }
                val oppCanRuff = trumpSuit != null && state.players.any { opp ->
                    opp.teamId != seat % 2 && opp.hand.none { it.suit == card.suit } && opp.hand.any { it.suit == trumpSuit }
                }
                !oppHasHigher && !oppCanRuff
            }
            if (safeBoss != null) return safeBoss
            return (nonTrumps.ifEmpty { legal }).minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
        }

        val currentWinner = state.trickWinner(plays)
        val partnerWinning = currentWinner?.seat == partnerSeat
        val isLast = plays.size == 3
        val playedSeats = plays.map { it.seat }.toSet()
        val remainingOpps = (0 until 4).filter { it != seat && it !in playedSeats && (it % 2) != (seat % 2) }

        if (partnerWinning && currentWinner != null) {
            val oppCanBeat = remainingOpps.any { oppSeat ->
                HokmEngine.legalCards(state, oppSeat).any { oppCard ->
                    state.trickWinner(plays + HokmPlay(oppSeat, oppCard))?.seat == oppSeat
                }
            }
            if (isLast || !oppCanBeat) {
                return cheapestWorldDiscard(legal, trumpMode, trumpSuit)
            }
        }

        val beating = legal.filter { cand ->
            state.trickWinner(plays + HokmPlay(seat, cand))?.seat == seat
        }
        if (beating.isNotEmpty()) {
            val holding = if (isLast) beating else beating.filter { cand ->
                val after = plays + HokmPlay(seat, cand)
                remainingOpps.none { oppSeat ->
                    HokmEngine.legalCards(state, oppSeat).any { oppCard ->
                        state.trickWinner(after + HokmPlay(oppSeat, oppCard))?.seat == oppSeat
                    }
                }
            }
            if (holding.isNotEmpty()) {
                val nonTrumps = holding.filter { it.suit != trumpSuit }
                return (nonTrumps.ifEmpty { holding }).minByOrNull { it.effectiveStrength(trumpMode) }
            }
            if (plays.size == 2) {
                // 3rd seat: force out 4th seat's top honor
                val nonTrumps = beating.filter { it.suit != trumpSuit }
                if (nonTrumps.isNotEmpty()) {
                    return nonTrumps.maxByOrNull { it.effectiveStrength(trumpMode) }
                }
            }
        }
        return cheapestWorldDiscard(legal, trumpMode, trumpSuit)
    }

    private fun cheapestWorldDiscard(
        legal: List<HokmCard>,
        trumpMode: HokmTrumpMode?,
        trumpSuit: HokmSuit?,
    ): HokmCard {
        val nonTrumps = legal.filter { it.suit != trumpSuit }
        val pool = nonTrumps.ifEmpty { legal }
        return pool.minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
    }
}
