package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPlay
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemRules
import com.example.games.shelem.model.ShelemRulesText
import com.example.games.shelem.model.ShelemSuit
import kotlin.math.roundToInt

internal object ShelemBotHeuristics {

    fun highCardPoints(cards: List<ShelemCard>): Int = cards.sumOf { card ->
        when (card.rank?.id) {
            "A" -> 4
            "K" -> 3
            "Q" -> 2
            "J" -> 1
            else -> 0
        }
    }

    fun pointCards(cards: List<ShelemCard>): Int =
        cards.count { it.points > 0 && !it.isSpecial }

    fun suitLengths(cards: List<ShelemCard>): Map<ShelemSuit, Int> =
        ShelemSuit.entries.associateWith { suit -> cards.count { it.suit == suit && !it.isSpecial } }

    fun honorsInSuit(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { !it.isSpecial && it.suit == suit && (it.rank?.strength ?: 0) >= 11 }

    fun topTrumps(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { !it.isSpecial && it.suit == suit && (it.rank?.strength ?: 0) >= 12 }

    /**
     * Hand-value estimate calibrated to Shelem's contract scale (100..maxBid).
     * Easy uses a coarse estimate; Medium/Hard factor in trump control, side Aces,
     * voids/singletons for ruffing power, and Joker/Barcode special values.
     */
    fun estimatedContractValue(
        hand: List<ShelemCard>,
        rules: ShelemRules,
        difficulty: ShelemDifficulty = ShelemDifficulty.MEDIUM,
    ): Int {
        if (hand.isEmpty()) return 0
        val hcp = highCardPoints(hand)
        val lengths = suitLengths(hand)
        val bestSuit = bestTrumpSuit(hand)
        val bestLength = lengths[bestSuit] ?: 0
        val trumpHonors = honorsInSuit(hand, bestSuit)
        val trumpTop = topTrumps(hand, bestSuit)
        val sideAces = hand.count { !it.isSpecial && it.suit != bestSuit && it.rank?.id == "A" }
        val sideProtectedKings = ShelemSuit.entries.count { suit ->
            suit != bestSuit &&
                hand.any { !it.isSpecial && it.suit == suit && it.rank?.id == "K" } &&
                (lengths[suit] ?: 0) >= 2
        }
        val specialsValue = hand.sumOf { card ->
            if (!card.isSpecial) 0
            else when {
                card.points >= 25 -> 16 // Barcode
                card.points >= 20 -> 14 // Big Joker
                else -> 11              // Small Joker
            }
        }
        val voidsAndSingletons = if (bestLength >= 4) {
            ShelemSuit.entries.filter { it != bestSuit }.sumOf { suit ->
                when (lengths[suit] ?: 0) {
                    0 -> 9
                    1 -> 4
                    else -> 0
                }
            }
        } else {
            0
        }

        // Base estimate scaled modestly by deck total points (165 classic vs 200 jokers vs 220 barcode)
        val deckBonus = ((rules.totalPoints - 165) * 0.35).roundToInt().coerceAtLeast(0)

        var estimate = when (difficulty) {
            ShelemDifficulty.EASY -> {
                56 + (hcp * 2.1).roundToInt() + bestLength * 5 + trumpHonors * 3 +
                    hand.count { it.isSpecial } * 6 + deckBonus / 2
            }
            ShelemDifficulty.MEDIUM -> {
                52 + (hcp * 1.9).roundToInt() + bestLength * 6 + trumpTop * 5 + trumpHonors * 3 +
                    sideAces * 7 + specialsValue + (voidsAndSingletons / 2) + deckBonus
            }
            ShelemDifficulty.HARD -> {
                50 + (hcp * 1.85).roundToInt() + bestLength * 6 + trumpTop * 6 + trumpHonors * 3 +
                    sideAces * 8 + sideProtectedKings * 3 + specialsValue + voidsAndSingletons +
                    (if (bestLength >= 5 && trumpTop >= 2) 6 else 0) + deckBonus
            }
        }

        if (rules.playerCount == ShelemPlayerCount.THREE) {
            estimate -= 12
        } else if (rules.playerCount == ShelemPlayerCount.FIVE) {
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
            val suitPts = hand.filter { !it.isSpecial && it.suit == suit }.sumOf { it.points }
            length * 14 + top * 11 + honors * 6 + suitPts / 2
        } ?: ShelemSuit.SPADES
    }

    /**
     * Keep-score for widow burial. Remember: in Shelem, the declarer KEEPS all points
     * of cards buried in the widow! Therefore:
     * - Specials, trumps, and side-suit Aces have very high keep value (win tricks!).
     * - Unprotected side-suit 10s and 5s are PRIME widow burials on Medium/Hard:
     *   burying them locks in +10 / +5 points safely AND shortens side suits toward voids.
     */
    fun suitKeepScore(
        hand: List<ShelemCard>,
        card: ShelemCard,
        trumpSuit: ShelemSuit?,
        difficulty: ShelemDifficulty = ShelemDifficulty.MEDIUM,
    ): Int {
        if (card.isSpecial) {
            return 200 + card.specialStrength / 2
        }
        val suit = card.suit ?: return 0
        val suitCards = hand.filter { !it.isSpecial && it.suit == suit }
        val sameSuit = suitCards.size
        if (suit == trumpSuit) {
            return 140 + card.normalStrength * 4 + sameSuit * 4
        }
        val hasAceInSuit = suitCards.any { it.rank?.id == "A" }
        val hasKingInSuit = suitCards.any { it.rank?.id == "K" }

        if (difficulty == ShelemDifficulty.EASY) {
            var score = sameSuit * 5 + card.normalStrength * 2 + card.points * 2
            if (card.rank?.id == "A") score += 40
            return score
        }

        // Boss side-suit Ace wins a trick + 10 pts + pulls enemy cards: keep it!
        if (card.rank?.id == "A") {
            return 125 + sameSuit * 3
        }
        // Protected King (with Ace or 3+ cards in suit) is strong; naked King is vulnerable.
        if (card.rank?.id == "K") {
            return if (hasAceInSuit) 95 else if (sameSuit >= 3) 68 else 42
        }
        // Unprotected 10 (worth 10 pts!) or 5 (worth 5 pts!): BANK THEM in the widow!
        if (card.rank?.id == "10") {
            return if (hasAceInSuit && sameSuit >= 3) 60 else -18
        }
        if (card.rank?.id == "5") {
            return if (hasAceInSuit && hasKingInSuit) 40 else -10
        }
        // Shorter non-trump suits are better to empty out so we create ruffing voids.
        var score = sameSuit * 9 + card.normalStrength * 2
        if (sameSuit <= 2) score -= 14
        return score
    }

    fun discardCandidates(
        hand: List<ShelemCard>,
        discardCount: Int,
        trumpSuit: ShelemSuit?,
        difficulty: ShelemDifficulty = ShelemDifficulty.MEDIUM,
    ): List<ShelemCard> {
        if (discardCount <= 0) return emptyList()
        if (difficulty == ShelemDifficulty.EASY) {
            return hand.sortedBy { suitKeepScore(hand, it, trumpSuit, difficulty) }
                .take(discardCount)
        }

        // Hard/Medium greedy void-aware burial: iteratively pick the best card to bury,
        // giving a strong bonus when burying completes a non-trump suit void without losing an Ace.
        val remaining = hand.toMutableList()
        val chosen = mutableListOf<ShelemCard>()
        val trumpCount = hand.count { !it.isSpecial && it.suit == trumpSuit }
        val canRuffWell = trumpCount >= 4

        repeat(discardCount.coerceAtMost(remaining.size)) {
            val slotsLeft = discardCount - chosen.size
            val voidableSuits = if (difficulty == ShelemDifficulty.HARD && canRuffWell) {
                ShelemSuit.entries.filter { suit ->
                    if (suit == trumpSuit) return@filter false
                    val cardsInSuit = remaining.filter { !it.isSpecial && it.suit == suit }
                    cardsInSuit.isNotEmpty() &&
                        cardsInSuit.size <= slotsLeft &&
                        cardsInSuit.none { it.rank?.id == "A" }
                }.toSet()
            } else {
                emptySet()
            }

            val next = remaining.minByOrNull { card ->
                var keep = suitKeepScore(remaining, card, trumpSuit, difficulty)
                if (!card.isSpecial && card.suit in voidableSuits) {
                    // Prioritize clearing an entire short side suit to create a void!
                    val suitSize = remaining.count { !it.isSpecial && it.suit == card.suit }
                    keep -= (36 - suitSize * 5)
                    // Prefer banking 10s/5s inside that voided suit first
                    keep -= card.points * 2
                }
                keep
            } ?: return@repeat

            chosen += next
            remaining.remove(next)
        }
        return chosen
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

    /**
     * True when [card] is currently the highest remaining card of its effective suit
     * relative to all [unseenCards] (excluding specials for regular side suits).
     */
    fun isBossInSuit(
        card: ShelemCard,
        unseenCards: List<ShelemCard>,
        trumpSuit: ShelemSuit?,
    ): Boolean {
        if (card.isSpecial) {
            return unseenCards.none { it.isSpecial && it.specialStrength > card.specialStrength }
        }
        val effSuit = card.effectiveSuit(trumpSuit) ?: return false
        if (effSuit == trumpSuit) {
            return unseenCards.none {
                it.isSpecial || (it.effectiveSuit(trumpSuit) == trumpSuit && it.normalStrength > card.normalStrength)
            }
        }
        return unseenCards.none {
            !it.isSpecial && it.effectiveSuit(trumpSuit) == effSuit && it.normalStrength > card.normalStrength
        }
    }

    /**
     * When partner has safely won the trick, SMEAR valuable point cards (10s and 5s)
     * onto partner's trick rather than hoarding them to be captured later!
     * Preserves Specials, trumps (when off-suit), and Aces (which win their own tricks).
     */
    fun bestPointSmear(
        candidates: List<ShelemCard>,
        trumpSuit: ShelemSuit?,
        hand: List<ShelemCard>,
    ): ShelemCard? {
        if (candidates.isEmpty()) return null
        val nonSpecial = candidates.filter { !it.isSpecial }
        val nonTrump = nonSpecial.filter { it.effectiveSuit(trumpSuit) != trumpSuit }
        val pool = nonTrump.ifEmpty { nonSpecial }.ifEmpty { candidates }

        // Priority 1: Non-Ace 10-point cards (10s) — huge free 10 pts banked onto partner!
        val tens = pool.filter { it.rank?.id == "10" }
        if (tens.isNotEmpty()) {
            // Prefer smearing a 10 from a suit where we DON'T hold the Ace or a short suit
            return tens.minByOrNull { card ->
                val suit = card.suit
                val hasAce = hand.any { !it.isSpecial && it.suit == suit && it.rank?.id == "A" }
                val len = hand.count { !it.isSpecial && it.suit == suit }
                (if (hasAce) 20 else 0) + len
            }
        }

        // Priority 2: 5-point cards (5s) — safe 5 pts banked onto partner!
        val fives = pool.filter { it.rank?.id == "5" }
        if (fives.isNotEmpty()) {
            return fives.minByOrNull { card ->
                hand.count { !it.isSpecial && it.suit == card.suit }
            }
        }

        // Otherwise shed lowest non-point card, preferring to empty short weak suits (creating voids!)
        return smartNonPointDiscard(pool, trumpSuit, hand) ?: lowestNonPoint(candidates)
    }

    /**
     * Sheds a low non-point card while avoiding trumps, specials, and protected honors,
     * preferring short weak side suits to create ruffing voids.
     */
    fun smartNonPointDiscard(
        candidates: List<ShelemCard>,
        trumpSuit: ShelemSuit?,
        hand: List<ShelemCard>,
    ): ShelemCard? {
        if (candidates.isEmpty()) return null
        val nonPoint = candidates.filter { it.points == 0 && !it.isSpecial }
        val pool = nonPoint.ifEmpty { candidates.filter { !it.isSpecial } }.ifEmpty { candidates }
        return pool.minByOrNull { card ->
            val isTrump = card.effectiveSuit(trumpSuit) == trumpSuit
            val suitLen = if (card.suit != null) hand.count { !it.isSpecial && it.suit == card.suit } else 6
            val trumpPenalty = if (isTrump) 120 else 0
            val specialPenalty = if (card.isSpecial) 250 else 0
            val pointPenalty = card.points * 10
            val voidBonus = if (!isTrump && suitLen <= 2 && card.normalStrength < 12) -10 else 0
            trumpPenalty + specialPenalty + pointPenalty + card.normalStrength * 2 + voidBonus
        }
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
