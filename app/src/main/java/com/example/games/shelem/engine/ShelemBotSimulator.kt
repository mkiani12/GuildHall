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
        if (trick == null || trick.plays.isEmpty()) {
            return chooseLead(state, player, legal)
        }

        val plays = trick.plays
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner != null &&
            ShelemBotHeuristics.isScoringAlly(state, seat, currentWinner.seat)
        val remainingOpponents = ShelemBotHeuristics.remainingNonAllySeats(state, seat, plays)
            .mapNotNull { state.playerAt(it) }
        val lastToPlay = remainingOpponents.isEmpty()
        val cardPoints = plays.sumOf { it.card.points }
        val trumpSuit = state.trumpSuit

        // Helper in this sampled world: can any remaining non-ally opponent legally beat [card]?
        fun canRemainingOpponentBeat(card: ShelemCard): Boolean {
            if (remainingOpponents.isEmpty()) return false
            val strength = ShelemBotHeuristics.cardStrength(state, card)
            return remainingOpponents.any { opp ->
                val oppLegal = ShelemRulesText.legalFollowCards(
                    hand = opp.hand,
                    leadSuit = trick.leadSuit,
                    specialLead = trick.specialLead,
                    trumpSuit = trumpSuit,
                )
                oppLegal.any { ShelemBotHeuristics.cardStrength(state, it) > strength }
            }
        }

        if (partnerWinning) {
            val safeNonOvertake = legal.filter { !ShelemBotHeuristics.canWinTrick(state, seat, it, plays) }
            val partnerCard = currentWinner.card
            val partnerSafe = lastToPlay || !canRemainingOpponentBeat(partnerCard)
            val pool = safeNonOvertake.ifEmpty { legal }
            if (partnerSafe) {
                // Feed vulnerable 10s / 5s to partner's guaranteed trick!
                val feedTen = pool.firstOrNull { !it.isSpecial && it.rank?.id == "10" }
                if (feedTen != null) return feedTen
                val feedFive = pool.firstOrNull { !it.isSpecial && it.rank?.id == "5" }
                if (feedFive != null) return feedFive
                return ShelemBotHeuristics.lowestNonPoint(pool) ?: legal.first()
            }
            // Partner can be beaten: lock if huge points (>= 10) are on table and we have an unbeatable winner.
            if (cardPoints >= 10) {
                val lockWinner = legal.filter {
                    ShelemBotHeuristics.canWinTrick(state, seat, it, plays) &&
                        !canRemainingOpponentBeat(it) &&
                        (!it.isSpecial || cardPoints >= 15)
                }.minByOrNull { ShelemBotHeuristics.cardStrength(state, it) }
                if (lockWinner != null) return lockWinner
            }
            return ShelemBotHeuristics.lowestNonPoint(pool) ?: legal.first()
        }

        val winningCards = legal.filter { card ->
            ShelemBotHeuristics.canWinTrick(state, seat, card, plays)
        }
        if (winningCards.isEmpty()) {
            return cheapestSafeDiscard(legal, trumpSuit)
        }

        // Winners that actually hold against all remaining opponents in this sampled world.
        val holdingWinners = winningCards.filter { !canRemainingOpponentBeat(it) }
        val nonSpecialHolding = holdingWinners.filter { !it.isSpecial }
        val specialHolding = holdingWinners.filter { it.isSpecial }

        if (nonSpecialHolding.isNotEmpty()) {
            // Bank our own vulnerable 10 or 5 when winning cleanly!
            nonSpecialHolding.firstOrNull { it.rank?.id == "10" }?.let { return it }
            nonSpecialHolding.firstOrNull { it.rank?.id == "5" }?.let { return it }
            return nonSpecialHolding.minWithOrNull(
                compareBy<ShelemCard> { it.suit == trumpSuit && trick.leadSuit != trumpSuit }
                    .thenBy { it.points }
                    .thenBy { it.normalStrength },
            ) ?: nonSpecialHolding.first()
        }

        if (specialHolding.isNotEmpty()) {
            // Smash point tricks (>= 10 card pts, e.g. enemy Ace/10/Black Joker) or endgame with Special!
            val escapingNonBoss = specialHolding.firstOrNull { special ->
                state.players.any { other ->
                    other.seat != seat &&
                        !ShelemBotHeuristics.isScoringAlly(state, seat, other.seat) &&
                        other.hand.any { it.isSpecial && it.specialStrength > special.specialStrength }
                }
            }
            if (escapingNonBoss != null && (cardPoints >= 5 || player.hand.size <= 5)) {
                return escapingNonBoss
            }
            if (cardPoints >= 10 || player.hand.size <= 3) {
                return specialHolding.minByOrNull { it.specialStrength } ?: specialHolding.first()
            }
        }

        // If no winner strictly holds, only contest with a 0-point winner (never donate A/10/5/Joker!).
        val zeroPointWinner = winningCards.filter { !it.isSpecial && it.points == 0 }
            .minByOrNull { it.normalStrength }
        if (zeroPointWinner != null && (cardPoints >= 5 || lastToPlay)) {
            return zeroPointWinner
        }

        return cheapestSafeDiscard(legal, trumpSuit)
    }

    private fun cheapestSafeDiscard(
        legal: List<ShelemCard>,
        trumpSuit: com.example.games.shelem.model.ShelemSuit?,
    ): ShelemCard {
        val nonPoint = legal.filter { it.points == 0 && !it.isSpecial }
        if (nonPoint.isNotEmpty()) {
            val nonTrump = nonPoint.filter { it.suit != trumpSuit }
            return (nonTrump.ifEmpty { nonPoint }).minByOrNull { it.normalStrength } ?: nonPoint.first()
        }
        return legal.minWithOrNull(
            compareBy<ShelemCard> { it.points }
                .thenBy { it.isSpecial }
                .thenBy { it.specialStrength }
                .thenBy { if (it.rank?.id == "A") 1 else 0 }
                .thenBy { it.normalStrength },
        ) ?: legal.first()
    }

    private fun chooseLead(
        state: ShelemMatchState,
        player: com.example.games.shelem.model.ShelemPlayer,
        legal: List<ShelemCard>,
    ): ShelemCard {
        val declarerTeam = state.declaringTeam ?: 0
        val botIsDeclaring = player.teamId == declarerTeam
        val opponents = state.players.filter {
            it.seat != player.seat && !ShelemBotHeuristics.isScoringAlly(state, player.seat, it.seat)
        }
        val opponentsHoldSpecial = opponents.any { opp -> opp.hand.any { it.isSpecial } }
        val trumpsRemaining = opponents.sumOf { opp -> opp.hand.count { card -> card.suit == state.trumpSuit } }
        val ownTrumps = legal.filter { it.suit == state.trumpSuit && !it.isSpecial }
        val specials = legal.filter { it.isSpecial }

        if (state.firstLeadPending) {
            val trump = state.trumpSuit ?: ShelemBotHeuristics.bestTrumpSuit(player.hand)
            val candidates = legal.filter { it.suit == trump && !it.isSpecial }
                .ifEmpty { legal.filter { !it.isSpecial } }
                .ifEmpty { legal }
            if (opponentsHoldSpecial) {
                // NEVER open with Ace/10/5 of trump into an opponent's Joker!
                val zero = candidates.filter { it.points == 0 }
                if (zero.isNotEmpty()) {
                    val small = zero.filter { it.normalStrength <= 9 }
                    return (small.ifEmpty { zero }).minByOrNull { it.normalStrength } ?: zero.first()
                }
                return candidates.minWithOrNull(
                    compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength },
                ) ?: candidates.first()
            }
            candidates.firstOrNull { it.rank?.id == "A" }?.let { return it }
            val zero = candidates.filter { it.points == 0 }
            return zero.minByOrNull { it.normalStrength } ?: candidates.first()
        }

        // Boss Special lead only in endgame (<= 3 cards) or when forced; never waste early!
        val bossSpecial = specials.filter { special ->
            opponents.none { opp -> opp.hand.any { it.isSpecial && it.specialStrength > special.specialStrength } }
        }.maxByOrNull { it.specialStrength }
        if (bossSpecial != null && player.hand.size <= 3) {
            return bossSpecial
        }

        // Declarer drawing trumps: draw with 0-pt trump while enemy holds a Special!
        if (botIsDeclaring && (trumpsRemaining > 0 || opponentsHoldSpecial) && ownTrumps.isNotEmpty()) {
            if (opponentsHoldSpecial) {
                val safeDraw = ownTrumps.filter { it.points == 0 }
                if (safeDraw.isNotEmpty()) {
                    return safeDraw.minByOrNull { it.normalStrength } ?: safeDraw.first()
                }
            } else {
                val topOwn = ShelemBotHeuristics.highest(ownTrumps)
                if (topOwn != null && opponents.none { opp ->
                        opp.hand.any { it.suit == state.trumpSuit && it.normalStrength > topOwn.normalStrength }
                    }
                ) {
                    return topOwn
                }
                val safeDraw = ownTrumps.filter { it.points == 0 }
                if (safeDraw.isNotEmpty()) {
                    return safeDraw.minByOrNull { it.normalStrength } ?: safeDraw.first()
                }
            }
        }

        // Cash a top card only when the sampled world shows no opponent can beat or ruff it.
        val topCards = legal.filter { !it.isSpecial }
            .sortedWith(compareByDescending<ShelemCard> { it.points }.thenByDescending { it.normalStrength })
        topCards.firstOrNull { card ->
            val suit = card.suit ?: return@firstOrNull false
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
                    opponent.hand.none { !it.isSpecial && it.suit == suit } &&
                        opponent.hand.any { it.isSpecial || it.suit == state.trumpSuit }
                }
            }
        }?.let { return it }

        // Safe 0-point low lead avoiding suits opponents can ruff.
        val zeroLeads = legal.filter { !it.isSpecial && it.points == 0 }
        if (zeroLeads.isNotEmpty()) {
            val safeZero = zeroLeads.filter { card ->
                val suit = card.suit
                suit != state.trumpSuit && opponents.none { opp -> opp.hand.none { !it.isSpecial && it.suit == suit } }
            }
            return (safeZero.ifEmpty { zeroLeads }).minByOrNull { it.normalStrength } ?: zeroLeads.first()
        }

        if (bossSpecial != null) return bossSpecial
        return cheapestSafeDiscard(legal, state.trumpSuit)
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
        return delta * 10 + if (round.contractMade && round.declaringTeam == botTeam) 2 else 0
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
        maxCards: Int = 10,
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
        if (state.phase != ShelemPhase.PLAYING || depth > 14) return 0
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
