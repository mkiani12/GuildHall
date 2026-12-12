package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemRoundSummary
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRulesText
import kotlin.random.Random

/**
 * Fast perfect-information rollout used by the hard bot's determinization.
 * This is only ever run against sampled worlds. The real bot decision code
 * does not use this policy on the live hidden hands.
 */
internal object ShelemBotSimulator {

    fun simulateToEnd(
        state: ShelemMatchState,
        random: Random,
        maxActions: Int = 320,
    ): ShelemRoundSummary? {
        var current = state
        repeat(maxActions) {
            when (current.phase) {
                ShelemPhase.HAND_SCORING,
                ShelemPhase.MATCH_OVER,
                -> return current.lastRoundSummary ?: return null

                ShelemPhase.PLAYING -> {
                    val seat = current.currentSeat ?: return null
                    val card = fastCard(current, seat, random) ?: return null
                    val played = ShelemEngine.playCard(
                        state = current,
                        seat = seat,
                        cardId = card.id,
                        nowEpochMs = 0L,
                    )
                    if (!played.accepted) return null
                    current = played.state.copy(log = emptyList())
                }

                else -> return null
            }
        }
        return current.lastRoundSummary
    }

    fun fastCard(
        state: ShelemMatchState,
        seat: Int,
        random: Random,
    ): ShelemCard? {
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val player = state.playerAt(seat) ?: return legal.random(random)
        val trick = state.currentTrick
        val leading = trick == null || trick.plays.isEmpty()

        if (leading) {
            return chooseLead(state, player, legal, random)
        }

        val plays = trick!!.plays
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner != null &&
            ShelemBotHeuristics.isScoringAlly(state, seat, currentWinner.seat)
        val lastToPlay = plays.size >= trick.participantSeats.size - 1
        val trickHasPoints = plays.any { it.card.points > 0 }

        val winningCards = legal.filter { card ->
            ShelemBotHeuristics.canWinTrick(state, seat, card, plays)
        }
        val cheapestWinner = winningCards.minWithOrNull(
            compareBy<ShelemCard> { ShelemBotHeuristics.cardStrength(state, it) }
                .thenBy { it.points }
                .thenBy { it.normalStrength },
        )

        if (partnerWinning) {
            if (lastToPlay) {
                return ShelemBotHeuristics.lowestNonPoint(legal) ?: legal.first()
            }
            val safe = legal.filter { card ->
                !ShelemBotHeuristics.canWinTrick(state, seat, card, plays)
            }
            return ShelemBotHeuristics.lowestNonPoint(safe.ifEmpty { legal }) ?: legal.first()
        }

        if (cheapestWinner != null) {
            if (lastToPlay || trickHasPoints || winningCards.size < legal.size) {
                return cheapestWinner
            }
        }

        // Partner has already played but is not winning: prefer a cheap card,
        // and never throw a point card unless it is the only option.
        val nonPoint = legal.filter { it.points == 0 }
        val safeDiscard = (nonPoint.ifEmpty { legal }).minWithOrNull(
            compareBy<ShelemCard> { it.isSpecial }
                .thenBy { it.normalStrength },
        )
        return safeDiscard ?: legal.first()
    }

    private fun chooseLead(
        state: ShelemMatchState,
        player: com.example.games.shelem.model.ShelemPlayer,
        legal: List<ShelemCard>,
        random: Random,
    ): ShelemCard {
        val declarerTeam = state.declaringTeam ?: 0
        val botIsDeclaring = player.teamId == declarerTeam
        val trumpsRemaining = state.players.sumOf { it.hand.count { card -> card.suit == state.trumpSuit } }
        val ownTrumps = player.hand.filter { it.suit == state.trumpSuit && !it.isSpecial }
        val specials = legal.filter { it.isSpecial }

        if (state.firstLeadPending) {
            val trump = ShelemBotHeuristics.bestTrumpSuit(player.hand)
            val candidates = legal.filter { it.suit == trump && !it.isSpecial }
            return ShelemBotHeuristics.highest(candidates.ifEmpty { legal.filter { !it.isSpecial } })
                ?: legal.first()
        }

        if (specials.isNotEmpty() && (botIsDeclaring || legal.size == 1)) {
            // A special lead is unanswerable except by a higher special.
            val higherSpecialStillOut = state.players
                .filter { it.seat != player.seat }
                .flatMap { it.hand }
                .count { it.isSpecial && it.specialStrength > specials.maxOf { s -> s.specialStrength } }
            if (higherSpecialStillOut == 0) {
                return specials.maxByOrNull { it.specialStrength } ?: specials.first()
            }
        }

        if (botIsDeclaring && trumpsRemaining > 0 && ownTrumps.isNotEmpty()) {
            return ShelemBotHeuristics.highest(ownTrumps) ?: ownTrumps.first()
        }

        // Cash a top card only when the sampled world shows no way to beat it:
        // no higher card in the suit, no unseen joker over a normal trump, and
        // no void opponent who can ruff an off-suit cash.
        val topCards = legal.filter { !it.isSpecial && it.points > 0 }
            .sortedByDescending { it.points + it.normalStrength }
        topCards.firstOrNull { card ->
            val suit = card.suit ?: return@firstOrNull false
            val opponents = state.players.filter {
                it.seat != player.seat && it.teamId != player.teamId
            }
            if (opponents.any { opponent ->
                    opponent.hand.any { it.suit == suit && it.normalStrength > card.normalStrength }
                }
            ) {
                return@firstOrNull false
            }
            opponents.none { opponent ->
                if (suit == state.trumpSuit) {
                    opponent.hand.any { it.isSpecial }
                } else {
                    opponent.hand.none { it.suit == suit } &&
                        opponent.hand.any { it.isSpecial || it.suit == state.trumpSuit }
                }
            }
        }?.let { return it }

        // Long-suit low lead in the sampled perfect-information world.
        val preferred = legal
            .filter { !it.isSpecial }
            .groupBy { it.suit }
            .maxByOrNull { (_, cards) ->
                cards.size * 3 + cards.count { it.points > 0 }
            }?.value
        return ShelemBotHeuristics.lowest(preferred ?: legal) ?: legal.first()
    }

    fun evaluateCandidate(
        world: ShelemMatchState,
        seat: Int,
        card: ShelemCard,
        botTeam: Int,
        random: Random,
    ): Int {
        val after = ShelemEngine.playCard(
            state = world,
            seat = seat,
            cardId = card.id,
            nowEpochMs = 0L,
        )
        if (!after.accepted) return Int.MIN_VALUE
        val summary = if (after.state.phase == ShelemPhase.HAND_SCORING || after.state.phase == ShelemPhase.MATCH_OVER) {
            after.state.lastRoundSummary
        } else {
            simulateToEnd(after.state, random)
        }
        // 3P/5P scores are individual: optimize this seat's own delta, not a pooled
        // defending total. Four-player summaries store the team delta in every seat.
        val round = summary ?: return Int.MIN_VALUE
        val delta = round.seatScoreDeltas.getOrNull(seat)
            ?: round.teamScoreDelta.getOrNull(botTeam)
            ?: return Int.MIN_VALUE
        // Prefer keeping the contract alive when the raw deltas are close.
        return delta * 10 + if (round.contractMade && round.declaringTeam == botTeam) 1 else 0
    }

    /**
     * A small exhaustive solve for the final tricks. With few cards left the
     * sample tree is cheap enough to be exact, which materially improves the
     * hard bot's closure.
     */
    fun solveEndgame(
        state: ShelemMatchState,
        seat: Int,
        botTeam: Int,
        maxCards: Int = 8,
    ): ShelemCard? {
        val totalCards = state.players.sumOf { it.hand.size }
        if (totalCards > maxCards) return null
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        val best = legal.maxByOrNull { card ->
            val after = ShelemEngine.playCard(state, seat, card.id, 0L)
            if (!after.accepted) Int.MIN_VALUE else {
                minimax(after.state, seat, botTeam, 0, Int.MIN_VALUE + 1, Int.MAX_VALUE - 1)
            }
        } ?: return null
        return best
    }

    private fun minimax(
        state: ShelemMatchState,
        heroSeat: Int,
        botTeam: Int,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
    ): Int {
        if (state.phase == ShelemPhase.HAND_SCORING || state.phase == ShelemPhase.MATCH_OVER) {
            val summary = state.lastRoundSummary
            return summary?.seatScoreDeltas?.getOrNull(heroSeat)
                ?: summary?.teamScoreDelta?.getOrNull(botTeam)
                ?: 0
        }
        if (state.phase != ShelemPhase.PLAYING || depth > 12) return 0
        val seat = state.currentSeat ?: return 0
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return 0
        var alpha = alphaIn
        var beta = betaIn
        val hero = state.playerAt(heroSeat)
        val actor = state.playerAt(seat)
        val individual = state.usesIndividualScores()
        // Only the hero maximizes in 3P. In 5P the declaring partner shares the contract
        // and is an ally; every other seat, including the second defender in an individual
        // game, is maximizing its own score and is treated as an opponent here.
        val maximizing = if (individual) {
            seat == heroSeat || (
                state.rules.playerCount == ShelemPlayerCount.FIVE &&
                    hero?.teamId == state.declaringTeam &&
                    actor?.teamId == hero?.teamId
                )
        } else {
            actor?.teamId == botTeam
        }
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE - 1
        val ordered = if (maximizing) {
            legal.sortedByDescending { ShelemBotHeuristics.cardStrength(state, it) }
        } else {
            legal.sortedBy { ShelemBotHeuristics.cardStrength(state, it) }
        }
        for (card in ordered) {
            val after = ShelemEngine.playCard(state, seat, card.id, 0L)
            if (!after.accepted) continue
            val value = minimax(after.state, heroSeat, botTeam, depth + 1, alpha, beta)
            if (maximizing) {
                if (value > best) best = value
                if (best > alpha) alpha = best
            } else {
                if (value < best) best = value
                if (best < beta) beta = best
            }
            if (alpha >= beta) break
        }
        return best
    }
}
