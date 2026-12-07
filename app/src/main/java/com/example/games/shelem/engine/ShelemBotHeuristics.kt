package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSuit
import kotlin.math.roundToInt

internal object ShelemBotHeuristics {

    fun highCardPoints(cards: List<ShelemCard>): Int = cards.sumOf { card ->
        when (card.rank) {
            null -> 0
            else -> when (card.rank!!.id) {
                "A" -> 4
                "K" -> 3
                "Q" -> 2
                "J" -> 1
                else -> 0
            }
        }
    }

    fun pointCards(cards: List<ShelemCard>): Int =
        cards.count { it.points > 0 && !it.isSpecial }

    fun suitLengths(cards: List<ShelemCard>): Map<ShelemSuit, Int> =
        ShelemSuit.entries.associateWith { suit -> cards.count { it.suit == suit } }

    fun honorsInSuit(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { it.suit == suit && (it.rank?.strength ?: 0) >= 11 }

    fun topTrumps(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { it.suit == suit && (it.rank?.strength ?: 0) >= 12 }

    /**
     * A stable hand-value estimate used for opening/raising. The scale is
     * deliberately close to Shelem's 100–220 contract range.
     */
    fun estimatedContractValue(
        hand: List<ShelemCard>,
        rules: com.example.games.shelem.model.ShelemRules,
        difficulty: com.example.games.shelem.model.ShelemDifficulty = com.example.games.shelem.model.ShelemDifficulty.MEDIUM,
    ): Int {
        if (hand.isEmpty()) return 0
        val hcp = highCardPoints(hand)
        val lengths = suitLengths(hand)
        val bestSuit = lengths.maxByOrNull { it.value }?.key
        val bestLength = lengths.values.maxOrNull() ?: 0
        val trumpHonors = bestSuit?.let { honorsInSuit(hand, it) } ?: 0
        val points = pointCards(hand)
        val specials = hand.count { it.isSpecial }
        var estimate = 58 +
            (hcp * 2.25).roundToInt() +
            bestLength * 5 +
            trumpHonors * 4 +
            points * 2 +
            specials * 4
        if (rules.playerCount == com.example.games.shelem.model.ShelemPlayerCount.THREE) {
            estimate -= 14
        }
        if (rules.playerCount == com.example.games.shelem.model.ShelemPlayerCount.FIVE) {
            estimate -= 4
        }
        return estimate.coerceIn(0, rules.maxBid)
    }

    fun bestTrumpSuit(hand: List<ShelemCard>): ShelemSuit {
        val lengths = suitLengths(hand)
        return ShelemSuit.entries.maxByOrNull { suit ->
            val length = lengths[suit] ?: 0
            val honors = honorsInSuit(hand, suit)
            val top = topTrumps(hand, suit)
            length * 12 + honors * 7 + top * 10
        } ?: ShelemSuit.SPADES
    }

    fun suitKeepScore(
        hand: List<ShelemCard>,
        card: ShelemCard,
        trumpSuit: ShelemSuit?,
    ): Int {
        if (card.isSpecial) {
            return 120 + card.specialStrength / 3
        }
        val suit = card.suit ?: return 0
        val sameSuit = hand.count { it.suit == suit }
        var score = sameSuit * 6 + card.normalStrength * 2 + card.points * 3
        if (suit == trumpSuit) {
            score += 80 + card.normalStrength * 4
        }
        if (card.rank?.id == "A") score += 45
        if (card.rank?.id == "10") score += 35
        if (card.rank?.id == "5") score += 16
        return score
    }

    fun discardCandidates(
        hand: List<ShelemCard>,
        discardCount: Int,
        trumpSuit: ShelemSuit?,
    ): List<ShelemCard> {
        if (discardCount <= 0) return emptyList()
        return hand.sortedBy { suitKeepScore(hand, it, trumpSuit) }
            .take(discardCount)
    }

    fun trickWinnerPlay(
        state: ShelemMatchState,
        plays: List<ShelemPlay> = state.currentTrick?.plays.orEmpty(),
    ): ShelemPlay? {
        val trick = state.currentTrick
        return ShelemRulesText.trickWinner(
            plays = plays,
            leadSuit = trick?.leadSuit,
            specialLead = trick?.specialLead == true,
            trumpSuit = state.trumpSuit,
        )
    }

    fun currentTrickPoints(plays: List<ShelemPlay>): Int =
        plays.sumOf { it.card.points } + 5

    fun isPartner(state: ShelemMatchState, seat: Int, otherSeat: Int): Boolean =
        seat != otherSeat &&
            state.playerAt(seat)?.teamId == state.playerAt(otherSeat)?.teamId

    fun isOpponent(state: ShelemMatchState, seat: Int, otherSeat: Int): Boolean =
        seat != otherSeat &&
            state.playerAt(seat)?.teamId != state.playerAt(otherSeat)?.teamId

    fun partnerSeats(state: ShelemMatchState, seat: Int): List<Int> =
        state.players.filter { it.seat != seat && it.teamId == state.playerAt(seat)?.teamId }
            .map { it.seat }

    fun winningPlayAmong(
        state: ShelemMatchState,
        candidatePlays: List<ShelemPlay>,
    ): ShelemPlay? = ShelemRulesText.trickWinner(
        plays = candidatePlays,
        leadSuit = state.currentTrick?.leadSuit,
        specialLead = state.currentTrick?.specialLead == true,
        trumpSuit = state.trumpSuit,
    )

    fun cardStrength(
        state: ShelemMatchState,
        card: ShelemCard,
        leadSuit: ShelemSuit? = state.currentTrick?.leadSuit,
        specialLead: Boolean = state.currentTrick?.specialLead == true,
    ): Int = ShelemRulesText.compareTrickCards(
        card = card,
        leadSuit = leadSuit,
        specialLead = specialLead,
        trumpSuit = state.trumpSuit,
    )

    fun canWinTrick(
        state: ShelemMatchState,
        seat: Int,
        card: ShelemCard,
        plays: List<ShelemPlay> = state.currentTrick?.plays.orEmpty(),
    ): Boolean {
        val candidate = plays + ShelemPlay(seat, card)
        val winner = winningPlayAmong(state, candidate)
        return winner?.seat == seat
    }

    fun lowestNonPoint(cards: List<ShelemCard>): ShelemCard? =
        cards.minWithOrNull(
            compareBy<ShelemCard> { it.points }
                .thenBy { it.isSpecial }
                .thenBy { it.normalStrength },
        )

    fun lowest(cards: List<ShelemCard>): ShelemCard? =
        cards.minWithOrNull(
            compareBy<ShelemCard> { it.isSpecial }
                .thenBy { it.normalStrength },
        )

    fun highest(cards: List<ShelemCard>): ShelemCard? =
        cards.maxWithOrNull(
            compareBy<ShelemCard> { it.isSpecial }
                .thenBy { it.specialStrength }
                .thenBy { it.normalStrength },
        )

    fun likelyTrumpLength(player: ShelemPlayer): Int =
        player.hand.filter { !it.isSpecial }
            .groupBy { it.suit }
            .maxByOrNull { it.value.size }
            ?.value
            ?.size
            ?: 0

    fun tablePublicPoints(state: ShelemMatchState): Int =
        state.lastRoundSummary?.let { 0 } ?: 0

    fun handShapeDescription(hand: List<ShelemCard>): String {
        val grouped = hand.groupBy { it.suit }
            .entries
            .filter { it.key != null }
            .joinToString(" ") { (suit, cards) -> "${suit?.id}${cards.size}" }
        return grouped.ifBlank { "specials" }
    }
}
