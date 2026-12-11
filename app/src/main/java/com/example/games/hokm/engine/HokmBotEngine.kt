package com.example.games.hokm.engine

import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrumpMode
import kotlin.random.Random

/**
 * Deterministic partnership-aware Smart Bot engine for 4-player Persian Hokm.
 * Evaluates 5-card Hokm/Saras/Naras declarations, respects partner trick control,
 * and assesses 7–0 Kot vs 13–0 Baam push viability.
 */
object HokmBotEngine {

    fun chooseTrump(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): HokmTrumpMode {
        val player = state.playerAt(seat) ?: return HokmTrumpMode.SPADES
        val hand = player.hand
        if (hand.isEmpty()) return HokmTrumpMode.SPADES

        if (player.difficulty == HokmDifficulty.EASY && random.nextFloat() < 0.28f) {
            return HokmTrumpMode.CLASSIC_SUITS.random(random)
        }

        // Score each classic suit by length and top honor density
        val suitScores = HokmSuit.entries.associateWith { suit ->
            val cards = hand.filter { it.suit == suit }
            val honorScore = cards.sumOf { card ->
                when (card.rank) {
                    HokmRank.ACE -> 14
                    HokmRank.KING -> 10
                    HokmRank.QUEEN -> 7
                    HokmRank.JACK -> 5
                    HokmRank.TEN -> 3
                    else -> 1
                }
            }
            cards.size * 12 + honorScore
        }
        val bestSuit = suitScores.maxByOrNull { it.value }?.key ?: HokmSuit.SPADES
        val bestSuitScore = suitScores[bestSuit] ?: 0

        if (state.rules.allowNoTrumpModes) {
            val highHonors = hand.count { it.rank == HokmRank.ACE || it.rank == HokmRank.KING }
            val lowHonors = hand.count { it.rank == HokmRank.TWO || it.rank == HokmRank.THREE || it.rank == HokmRank.FOUR }
            if (highHonors >= 3 && bestSuitScore < 42) {
                return HokmTrumpMode.SARAS
            }
            if (lowHonors >= 3 && bestSuitScore < 40) {
                return HokmTrumpMode.NARAS
            }
        }

        return HokmTrumpMode.fromSuit(bestSuit)
    }

    fun decideBaam(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): Boolean {
        val player = state.playerAt(seat) ?: return false
        val hand = player.hand
        if (hand.isEmpty()) return false
        val trumpSuit = state.trumpMode?.suit

        // Count top controlling cards (Aces, Kings, high trumps, or 2s/3s in Naras)
        val strongWinners = hand.count { card ->
            val str = card.effectiveStrength(state.trumpMode)
            str >= 13 || (trumpSuit != null && card.suit == trumpSuit && str >= 10)
        }

        return when (player.difficulty) {
            HokmDifficulty.EASY -> strongWinners >= 4 && random.nextFloat() < 0.35f
            HokmDifficulty.MEDIUM -> strongWinners >= 4
            HokmDifficulty.HARD -> strongWinners >= 4 || (strongWinners >= 3 && hand.count { it.suit == trumpSuit } >= 3)
        }
    }

    fun chooseCard(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): HokmCard? {
        val legal = HokmEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val player = state.playerAt(seat)
        val difficulty = player?.difficulty ?: HokmDifficulty.MEDIUM
        val trick = state.currentTrick
        val plays = trick?.plays.orEmpty()
        val trumpMode = state.trumpMode
        val trumpSuit = trumpMode?.suit

        if (difficulty == HokmDifficulty.EASY && random.nextFloat() < 0.45f) {
            return legal.random(random)
        }

        // Leading the trick
        if (plays.isEmpty()) {
            return chooseLeadCard(legal, trumpMode, trumpSuit, state, seat, difficulty)
        }

        val currentWinner = state.trickWinner(plays)
        val partnerSeat = (seat + 2) % HokmMatchState.SEAT_COUNT
        val partnerWinning = currentWinner?.seat == partnerSeat
        val isLastToAct = plays.size == HokmMatchState.SEAT_COUNT - 1

        // If partner is safely winning the trick, play lowest card and save honors/trumps
        if (partnerWinning) {
            val winnerCard = currentWinner.card
            val partnerHasStrongLock = isLastToAct ||
                winnerCard.effectiveStrength(trumpMode) >= 13 ||
                (trumpSuit != null && winnerCard.suit == trumpSuit && winnerCard.suit != plays.first().card.suit)
            if (partnerHasStrongLock) {
                return cheapestDiscard(legal, trumpMode, trumpSuit)
            }
        }

        // Find all legal cards that would take the lead over the current winning card
        val beatingCards = legal.filter { candidate ->
            val simulated = plays + HokmPlay(seat = seat, card = candidate)
            state.trickWinner(simulated)?.seat == seat
        }

        if (beatingCards.isNotEmpty()) {
            // Prefer winning without burning a trump if a led-suit card wins, and pick the cheapest winning card
            val leadSuit = plays.first().card.suit
            val nonTrumpWinners = beatingCards.filter { it.suit == leadSuit || it.suit != trumpSuit }
            val pool = if (nonTrumpWinners.isNotEmpty()) nonTrumpWinners else beatingCards
            return if (isLastToAct || difficulty == HokmDifficulty.HARD) {
                pool.minByOrNull { it.effectiveStrength(trumpMode) } ?: pool.first()
            } else {
                // Mid-trick: play strong enough to hold the trick
                pool.maxByOrNull { it.effectiveStrength(trumpMode) } ?: pool.first()
            }
        }

        // Cannot beat the trick — shed the weakest non-trump card
        return cheapestDiscard(legal, trumpMode, trumpSuit)
    }

    private fun chooseLeadCard(
        legal: List<HokmCard>,
        trumpMode: HokmTrumpMode?,
        trumpSuit: HokmSuit?,
        state: HokmMatchState,
        seat: Int,
        difficulty: HokmDifficulty,
    ): HokmCard {
        val playedIds = state.completedTricks.flatMap { it.plays }.map { it.card.id }.toSet()

        // If we hold the top unplayed card of a non-trump suit, cash it!
        val nonTrumps = legal.filter { it.suit != trumpSuit }
        val cashableNonTrump = nonTrumps.firstOrNull { card ->
            isHighestRemainingInSuit(card, playedIds, trumpMode)
        }
        if (cashableNonTrump != null) return cashableNonTrump

        // If we are Hakem's team and hold strong trumps (>= 4 trumps), pull enemy trumps
        if (trumpSuit != null && difficulty != HokmDifficulty.EASY) {
            val myTrumps = legal.filter { it.suit == trumpSuit }
            if (myTrumps.size >= 4 && seat % 2 == state.hakemTeam) {
                val topTrump = myTrumps.maxByOrNull { it.effectiveStrength(trumpMode) }
                if (topTrump != null) return topTrump
            }
        }

        // In Baam pursuit, lead our strongest available card aggressively
        if (state.baamPursuitActive && seat % 2 == state.baamPursuitTeam) {
            return legal.maxByOrNull { card ->
                val trumpBonus = if (trumpSuit != null && card.suit == trumpSuit) 20 else 0
                card.effectiveStrength(trumpMode) + trumpBonus
            } ?: legal.first()
        }

        // Otherwise lead from longest non-trump suit (highest card if strong, else lowest)
        val pool = if (nonTrumps.isNotEmpty()) nonTrumps else legal
        val longestSuit = pool.groupBy { it.suit }.maxByOrNull { it.value.size }?.value ?: pool
        val topCard = longestSuit.maxByOrNull { it.effectiveStrength(trumpMode) }
        return if (topCard != null && topCard.effectiveStrength(trumpMode) >= 13) {
            topCard
        } else {
            longestSuit.minByOrNull { it.effectiveStrength(trumpMode) } ?: pool.first()
        }
    }

    private fun cheapestDiscard(
        legal: List<HokmCard>,
        trumpMode: HokmTrumpMode?,
        trumpSuit: HokmSuit?,
    ): HokmCard {
        val nonTrumps = legal.filter { it.suit != trumpSuit }
        val pool = if (nonTrumps.isNotEmpty()) nonTrumps else legal
        return pool.minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
    }

    private fun isHighestRemainingInSuit(
        card: HokmCard,
        playedIds: Set<String>,
        trumpMode: HokmTrumpMode?,
    ): Boolean {
        val myStrength = card.effectiveStrength(trumpMode)
        return HokmRank.entries.none { otherRank ->
            val other = HokmCard.of(card.suit, otherRank)
            other.id != card.id &&
                other.id !in playedIds &&
                other.effectiveStrength(trumpMode) > myStrength
        }
    }
}
