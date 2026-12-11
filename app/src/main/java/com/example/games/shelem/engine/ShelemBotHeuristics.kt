package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemBiddingState
import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSuit
import kotlin.math.roundToInt

internal object ShelemBotHeuristics {

    /** How close to the freeze threshold counts as "near" for bidding pressure. */
    private const val FREEZE_PROXIMITY = 100

    /**
     * Public-information bidding temperament. Every value is a tendency, not
     * a hard rule: the caller mixes it with a seeded draw so the same hand
     * can open, hesitate, sandbag or bluff differently on another seed.
     */
    data class BidProfile(
        val noiseRange: IntRange,
        val comfortBias: Int,
        val underbidChance: Float,
        val maxUnderbidSteps: Int,
        val hesitationChance: Float,
        val bluffBaseChance: Float,
        val bluffPressureBonus: Float,
        val maxBluffChance: Float,
        val withdrawBaseSteps: Int,
        val openingReachSteps: Int,
        val freezeBoost: Int,
    )

    fun bidProfile(difficulty: ShelemDifficulty): BidProfile = when (difficulty) {
        ShelemDifficulty.EASY -> BidProfile(
            noiseRange = -22..8,
            comfortBias = -10,
            underbidChance = 0.32f,
            maxUnderbidSteps = 3,
            hesitationChance = 0.14f,
            bluffBaseChance = 0.22f,
            bluffPressureBonus = 0.12f,
            maxBluffChance = 0.62f,
            withdrawBaseSteps = 0,
            openingReachSteps = 4,
            freezeBoost = 10,
        )
        ShelemDifficulty.MEDIUM -> BidProfile(
            noiseRange = -8..8,
            comfortBias = -3,
            underbidChance = 0.18f,
            maxUnderbidSteps = 2,
            hesitationChance = 0.08f,
            bluffBaseChance = 0.11f,
            bluffPressureBonus = 0.08f,
            maxBluffChance = 0.42f,
            withdrawBaseSteps = 1,
            openingReachSteps = 2,
            freezeBoost = 8,
        )
        ShelemDifficulty.HARD -> BidProfile(
            noiseRange = -3..3,
            comfortBias = 2,
            underbidChance = 0.07f,
            maxUnderbidSteps = 1,
            hesitationChance = 0.03f,
            bluffBaseChance = 0.04f,
            bluffPressureBonus = 0.04f,
            maxBluffChance = 0.18f,
            withdrawBaseSteps = 1,
            openingReachSteps = 1,
            freezeBoost = 6,
        )
    }

    /** Largest multiple of [step] at or below [value]. */
    fun alignBidDown(value: Int, step: Int): Int =
        if (step <= 0) value else (value.coerceAtLeast(0) / step) * step

    /** Smallest multiple of [step] at or above [value]. */
    fun alignBidUp(value: Int, step: Int): Int =
        if (step <= 0) value else ((value.coerceAtLeast(0) + step - 1) / step) * step

    /** Smallest legal multiple of [step] strictly above [current]. */
    fun nextBidAbove(current: Int, step: Int): Int =
        if (step <= 0) current + 1 else alignBidDown(current, step) + step

    /**
     * Opponents who can still act. Partnership only exists at four players
     * during the auction; three- and five-player bidders do not know a partner
     * yet, so every other live seat is treated as an opponent.
     */
    fun activeOpponentCount(state: ShelemMatchState, seat: Int): Int {
        val passed = state.bidding?.passedSeats.orEmpty()
        val partners = when (state.rules.playerCount) {
            ShelemPlayerCount.FOUR -> partnerSeats(state, seat).toSet()
            ShelemPlayerCount.FIVE -> setOfNotNull(state.partnerSeat?.takeIf { it != seat })
            ShelemPlayerCount.THREE -> emptySet()
        }
        return state.players.count { player ->
            player.seat != seat &&
                player.seat !in passed &&
                player.seat !in partners
        }
    }

    /** Consecutive pass entries at the tail of the auction, i.e. a cold table. */
    fun trailingPassCount(bidding: ShelemBiddingState): Int =
        bidding.bids.takeLastWhile { it.passed }.size

    /** Public freeze pressure: already frozen or within reach of the threshold. */
    fun nearFreezeThreshold(state: ShelemMatchState, seat: Int): Boolean {
        val rules = state.rules
        if (!rules.freezeRuleEnabled) return false
        if (state.isSeatFrozen(seat)) return true
        val score = if (state.usesIndividualScores()) {
            state.seatScore(seat)
        } else {
            state.teamScore(state.teamOf(seat))
        }
        return score >= rules.freezeThreshold - FREEZE_PROXIMITY
    }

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
            estimate -= 9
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
