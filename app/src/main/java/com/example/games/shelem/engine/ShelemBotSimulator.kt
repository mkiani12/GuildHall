package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemRoundSummary
import kotlin.random.Random

/**
 * Fast perfect-information rollout and endgame alpha-beta solver used by the hard
 * bot's PIMC determinization. This is ONLY ever run against sampled worlds built
 * from public knowledge — the live decision code never reads hidden hands.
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
            return chooseLead(state, player, legal)
        }

        val plays = trick!!.plays
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner != null &&
            ShelemBotHeuristics.isPartner(state, seat, currentWinner.seat)
        val playedSeats = plays.map { it.seat }.toSet()
        val remainingSeats = trick.participantSeats.filter { it != seat && it !in playedSeats }
        val lastToPlay = remainingSeats.isEmpty()
        val trickPoints = plays.sumOf { it.card.points }

        val winningCards = legal.filter { card ->
            ShelemBotHeuristics.canWinTrick(state, seat, card, plays)
        }

        if (partnerWinning && currentWinner != null) {
            // In the sampled world, check whether any remaining opponent can beat partner's winning play
            val opponentCanBeatPartner = remainingSeats.any { oppSeat ->
                if (!ShelemBotHeuristics.isOpponent(state, seat, oppSeat)) return@any false
                val oppLegal = ShelemEngine.legalCards(state, oppSeat)
                oppLegal.any { oppCard ->
                    ShelemBotHeuristics.canWinTrick(state, oppSeat, oppCard, plays)
                }
            }
            if (lastToPlay || !opponentCanBeatPartner) {
                // Partner has this trick locked! Smear 10s/5s safely without overtaking partner.
                val nonOvertaking = legal.filter { !ShelemBotHeuristics.canWinTrick(state, seat, it, plays) }
                val smearPool = nonOvertaking.ifEmpty { legal }
                return ShelemBotHeuristics.bestPointSmear(smearPool, state.trumpSuit, player.hand)
                    ?: smearPool.first()
            }
            // Opponent behind CAN beat partner's card: if trick has points or we hold a boss stopper, take over!
            val safeWinners = winningCards.filter { cand ->
                val afterPlays = plays + ShelemPlay(seat, cand)
                remainingSeats.none { oppSeat ->
                    ShelemBotHeuristics.isOpponent(state, seat, oppSeat) &&
                        ShelemEngine.legalCards(state, oppSeat).any { oppCard ->
                            ShelemBotHeuristics.canWinTrick(state, oppSeat, oppCard, afterPlays)
                        }
                }
            }
            if (safeWinners.isNotEmpty() && (trickPoints >= 5 || currentWinner.card.points >= 5)) {
                return safeWinners.minWithOrNull(
                    compareBy<ShelemCard> { it.isSpecial }
                        .thenBy { ShelemBotHeuristics.cardStrength(state, it) },
                ) ?: safeWinners.first()
            }
            val cheap = legal.filter { !ShelemBotHeuristics.canWinTrick(state, seat, it, plays) }
            return ShelemBotHeuristics.smartNonPointDiscard(cheap.ifEmpty { legal }, state.trumpSuit, player.hand)
                ?: legal.first()
        }

        // Opponent is winning: evaluate cheapest winning card that actually holds against seats behind
        if (winningCards.isNotEmpty()) {
            val holdingWinners = if (lastToPlay) {
                winningCards
            } else {
                winningCards.filter { cand ->
                    val afterPlays = plays + ShelemPlay(seat, cand)
                    remainingSeats.none { oppSeat ->
                        ShelemBotHeuristics.isOpponent(state, seat, oppSeat) &&
                            ShelemEngine.legalCards(state, oppSeat).any { oppCard ->
                                ShelemBotHeuristics.canWinTrick(state, oppSeat, oppCard, afterPlays)
                            }
                    }
                }
            }
            if (holdingWinners.isNotEmpty()) {
                // If last to play and we can win with a 10 or 5 (same winning outcome), score those points!
                if (lastToPlay) {
                    val pointWinner = holdingWinners
                        .filter { !it.isSpecial && (it.rank?.id == "10" || it.rank?.id == "5") }
                        .maxByOrNull { it.points }
                    if (pointWinner != null) return pointWinner
                }
                // Don't waste a Joker/Barcode on a 0-point trick unless it's our only choice or endgame
                val nonSpecialWinners = holdingWinners.filter { !it.isSpecial }
                val bestPool = if (nonSpecialWinners.isNotEmpty()) nonSpecialWinners
                else if (trickPoints >= 10 || player.hand.size <= 4) holdingWinners
                else emptyList()
                if (bestPool.isNotEmpty()) {
                    return bestPool.minWithOrNull(
                        compareBy<ShelemCard> { ShelemBotHeuristics.cardStrength(state, it) }
                            .thenByDescending { it.points },
                    ) ?: bestPool.first()
                }
            } else if (trickPoints >= 10) {
                // Force out opponent's higher card with our cheapest non-special winner
                val cheapNonSpecial = winningCards.filter { !it.isSpecial }
                    .minByOrNull { ShelemBotHeuristics.cardStrength(state, it) }
                if (cheapNonSpecial != null) return cheapNonSpecial
            }
        }

        // Cannot safely win: protect 10s/5s/Aces/Specials and shed lowest non-point card.
        return ShelemBotHeuristics.smartNonPointDiscard(legal, state.trumpSuit, player.hand)
            ?: ShelemBotHeuristics.lowestNonPoint(legal)
            ?: legal.first()
    }

    private fun chooseLead(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
    ): ShelemCard {
        val declarerTeam = state.declaringTeam ?: 0
        val botIsDeclaring = player.teamId == declarerTeam
        val enemyCards = state.players
            .filter { it.seat != player.seat && it.teamId != player.teamId }
            .flatMap { it.hand }
        val enemyTrumpsRemaining = enemyCards.count { card ->
            card.effectiveSuit(state.trumpSuit) == state.trumpSuit
        }
        val ownTrumps = legal.filter { it.effectiveSuit(state.trumpSuit) == state.trumpSuit && !it.isSpecial }
        val specials = legal.filter { it.isSpecial }

        if (state.firstLeadPending) {
            if (state.trumpSuit != null) {
                if (ShelemEngine.canPlaySpecialOnFirstMove(state, player.seat) && specials.isNotEmpty()) {
                    val topSpecial = specials.maxByOrNull { it.specialStrength }
                    val higherSpecialStillOut = topSpecial != null && enemyCards.any {
                        it.isSpecial && it.specialStrength > topSpecial.specialStrength
                    }
                    if (topSpecial != null && !higherSpecialStillOut) {
                        return topSpecial
                    }
                }
                return ShelemBotHeuristics.highest(ownTrumps.ifEmpty { legal }) ?: legal.first()
            }
            val trump = ShelemBotHeuristics.bestTrumpSuit(player.hand)
            val candidates = legal.filter { it.suit == trump && !it.isSpecial }
            return ShelemBotHeuristics.highest(candidates.ifEmpty { legal.filter { !it.isSpecial } })
                ?: legal.first()
        }

        // Pull enemy trumps with a boss Special when enemies still hold trumps or high points
        if (specials.isNotEmpty() && (botIsDeclaring || enemyTrumpsRemaining > 0 || legal.size <= 3)) {
            val topSpecial = specials.maxByOrNull { it.specialStrength }
            val higherSpecialStillOut = topSpecial != null && enemyCards.any {
                it.isSpecial && it.specialStrength > topSpecial.specialStrength
            }
            if (topSpecial != null && !higherSpecialStillOut && (enemyTrumpsRemaining > 0 || botIsDeclaring)) {
                return topSpecial
            }
        }

        // Declarer pulls enemy trumps while opponents still have trumps
        if (botIsDeclaring && enemyTrumpsRemaining > 0 && ownTrumps.isNotEmpty()) {
            val bossTrump = ownTrumps.firstOrNull { card ->
                enemyCards.none { opp ->
                    opp.isSpecial || (opp.effectiveSuit(state.trumpSuit) == state.trumpSuit && opp.normalStrength > card.normalStrength)
                }
            }
            if (bossTrump != null) return bossTrump
            // Otherwise lead mid/high non-point trump to draw out opponent honors
            val nonPointTrump = ownTrumps.filter { it.points == 0 }
            return ShelemBotHeuristics.highest(nonPointTrump.ifEmpty { ownTrumps }) ?: ownTrumps.first()
        }

        // Cash a true boss side-suit card where NO opponent can beat it or ruff it!
        val bossSideWinners = legal.filter { card ->
            if (card.isSpecial || card.effectiveSuit(state.trumpSuit) == state.trumpSuit) return@filter false
            val suit = card.suit ?: return@filter false
            state.players.none { opponent ->
                opponent.seat != player.seat &&
                    opponent.teamId != player.teamId &&
                    (
                        opponent.hand.any { oppCard ->
                            !oppCard.isSpecial && oppCard.suit == suit && oppCard.normalStrength > card.normalStrength
                        } || (
                            opponent.hand.none { !it.isSpecial && it.suit == suit } &&
                                opponent.hand.any { it.effectiveSuit(state.trumpSuit) == state.trumpSuit }
                            )
                        )
            }
        }.sortedByDescending { it.points * 3 + it.normalStrength }
        bossSideWinners.firstOrNull()?.let { return it }

        // Avoid leading unprotected 10s/5s or suits where opponents are void with trumps!
        val safeLeads = legal.filter { card ->
            if (card.isSpecial) return@filter false
            val suit = card.suit ?: return@filter false
            if (!botIsDeclaring && suit == state.trumpSuit) return@filter false
            val oppVoidWithTrump = state.players.any { opp ->
                opp.seat != player.seat &&
                    opp.teamId != player.teamId &&
                    opp.hand.none { !it.isSpecial && it.suit == suit } &&
                    opp.hand.any { it.effectiveSuit(state.trumpSuit) == state.trumpSuit }
            }
            !oppVoidWithTrump && card.points == 0
        }
        val pool = safeLeads.ifEmpty { legal.filter { !it.isSpecial && it.points == 0 } }.ifEmpty { legal }
        return ShelemBotHeuristics.lowest(pool) ?: legal.first()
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
        val delta = summary?.teamScoreDelta?.getOrNull(botTeam)
            ?: return Int.MIN_VALUE
        val oppDelta = summary.teamScoreDelta.getOrNull(1 - botTeam) ?: 0
        // Maximize score differential + contract achievement bonus
        val contractBonus = if (summary.contractMade && summary.declaringTeam == botTeam) 18
        else if (!summary.contractMade && summary.declaringTeam != botTeam) 18
        else 0
        return (delta - oppDelta / 2) * 10 + contractBonus
    }

    /**
     * Alpha-beta double-dummy endgame solver for the final 2-3 tricks (up to 12 total cards).
     * Bounded by [maxNodes] so 5-player tables stay instant even on mobile CPUs.
     */
    fun solveEndgame(
        state: ShelemMatchState,
        seat: Int,
        botTeam: Int,
        maxCards: Int = 12,
        maxNodes: Int = 6000,
    ): ShelemCard? {
        val totalCards = state.players.sumOf { it.hand.size }
        if (totalCards > maxCards) return null
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val budget = intArrayOf(maxNodes)
        var bestCard: ShelemCard? = null
        var bestVal = Int.MIN_VALUE
        val orderedRoot = legal.sortedByDescending {
            ShelemBotHeuristics.cardStrength(state, it) + it.points * 2
        }
        for (card in orderedRoot) {
            val after = ShelemEngine.playCard(state, seat, card.id, 0L)
            if (!after.accepted) continue
            val value = minimax(
                state = after.state.copy(log = emptyList()),
                botTeam = botTeam,
                depth = 0,
                alphaIn = Int.MIN_VALUE + 1,
                betaIn = Int.MAX_VALUE - 1,
                budget = budget,
            )
            if (budget[0] <= 0 && bestCard != null) break
            if (value > bestVal) {
                bestVal = value
                bestCard = card
            }
        }
        return bestCard
    }

    private fun minimax(
        state: ShelemMatchState,
        botTeam: Int,
        depth: Int,
        alphaIn: Int,
        betaIn: Int,
        budget: IntArray,
    ): Int {
        budget[0]--
        if (state.phase == ShelemPhase.HAND_SCORING || state.phase == ShelemPhase.MATCH_OVER) {
            val summary = state.lastRoundSummary ?: return 0
            val mine = summary.teamScoreDelta.getOrNull(botTeam) ?: 0
            val opp = summary.teamScoreDelta.getOrNull(1 - botTeam) ?: 0
            return mine * 2 - opp
        }
        if (state.phase != ShelemPhase.PLAYING || depth > 14 || budget[0] <= 0) return 0
        val seat = state.currentSeat ?: return 0
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return 0
        var alpha = alphaIn
        var beta = betaIn
        val maximizing = state.playerAt(seat)?.teamId == botTeam
        var best = if (maximizing) Int.MIN_VALUE + 1 else Int.MAX_VALUE - 1
        val ordered = if (maximizing) {
            legal.sortedByDescending { ShelemBotHeuristics.cardStrength(state, it) }
        } else {
            legal.sortedBy { ShelemBotHeuristics.cardStrength(state, it) }
        }
        for (card in ordered) {
            val after = ShelemEngine.playCard(state, seat, card.id, 0L)
            if (!after.accepted) continue
            val value = minimax(after.state.copy(log = emptyList()), botTeam, depth + 1, alpha, beta, budget)
            if (maximizing) {
                if (value > best) best = value
                if (best > alpha) alpha = best
            } else {
                if (value < best) best = value
                if (best < beta) beta = best
            }
            if (alpha >= beta || budget[0] <= 0) break
        }
        return best
    }
}
