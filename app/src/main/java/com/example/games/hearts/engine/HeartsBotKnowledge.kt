package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick

/**
 * Public-information card counter and void tracker for Classic (2–5P) and Cancelling (4–10P) Hearts.
 * Inspects ONLY the bot's own hand, completed tricks, withheld kitty, current trick plays, and
 * public match rules — NEVER peeks at hidden rival hands or the draw stock.
 */
internal data class HeartsBotKnowledge(
    val seat: Int,
    val ownHand: List<HeartsCard>,
    val seenIds: Set<String>,
    val unseenCards: List<HeartsCard>,
    val unseenBySuit: Map<HeartsSuit, List<HeartsCard>>,
    val voids: Map<Int, Set<HeartsSuit>>,
    val unseenQueensCount: Int,
    val unseenJacksCount: Int,
    val unseenHeartsCount: Int,
) {
    val queenOfSpadesPlayed: Boolean get() = unseenQueensCount == 0
    val jackOfDiamondsPlayed: Boolean get() = unseenJacksCount == 0

    fun isVoid(otherSeat: Int, suit: HeartsSuit): Boolean =
        suit in voids[otherSeat].orEmpty()

    fun rivalsVoidInCount(state: HeartsMatchState, suit: HeartsSuit): Int =
        state.players.count { it.seat != seat && isVoid(it.seat, suit) }

    fun remainingSeatsVoidInCount(state: HeartsMatchState, suit: HeartsSuit): Int {
        val played = state.currentTrick?.plays?.map { it.seat }?.toSet().orEmpty()
        return state.players.count { it.seat != seat && it.seat !in played && isVoid(it.seat, suit) }
    }

    fun cardsHigherUnseen(card: HeartsCard): Int =
        unseenBySuit[card.suit].orEmpty().count { it.rank.strength > card.rank.strength }

    fun cardsLowerUnseen(card: HeartsCard): Int =
        unseenBySuit[card.suit].orEmpty().count { it.rank.strength < card.rank.strength }

    fun unseenCopiesOf(matchKey: String): Int =
        unseenCards.count { it.matchKey == matchKey }

    fun unseenInSuit(suit: HeartsSuit): Int =
        unseenBySuit[suit]?.size ?: 0

    fun isBossInSuit(card: HeartsCard): Boolean = cardsHigherUnseen(card) == 0

    val queenOfSpadesStillThreat: Boolean
        get() = unseenQueensCount > 0

    companion object {
        fun fromState(state: HeartsMatchState, seat: Int): HeartsBotKnowledge {
            val ownHand = state.playerAt(seat)?.hand.orEmpty()
            val seenIds = mutableSetOf<String>()
            ownHand.forEach { seenIds += it.id }
            state.withheldCards.forEach { seenIds += it.id }

            val voids = (0 until state.seatCount).associateWith { mutableSetOf<HeartsSuit>() }

            val recordTrick: (HeartsTrick) -> Unit = { trick ->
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

            val expectedDeck = HeartsCard.deckFor(state.rules.variant, state.seatCount)
            val unseen = expectedDeck.filter { it.id !in seenIds }
            val unseenBySuit = HeartsSuit.entries.associateWith { suit ->
                unseen.filter { it.suit == suit }
            }

            return HeartsBotKnowledge(
                seat = seat,
                ownHand = ownHand,
                seenIds = seenIds,
                unseenCards = unseen,
                unseenBySuit = unseenBySuit,
                voids = voids.mapValues { it.value.toSet() },
                unseenQueensCount = unseen.count { it.isQueenOfSpades },
                unseenJacksCount = unseen.count { it.isJackOfDiamonds },
                unseenHeartsCount = unseenBySuit[HeartsSuit.HEARTS]?.size ?: 0,
            )
        }

        fun isStrongMoonPassHand(hand: List<HeartsCard>, isCancelling: Boolean = false): Boolean {
            if (isCancelling && hand.size < 14) return false // Almost impossible to sweep 52 pts in 8–10P double-deck
            val hearts = hand.filter { it.isHeart }
            val highHearts = hearts.count { it.rank.strength >= HeartsRank.JACK.strength }
            val hasAceHeart = hearts.any { it.rank == HeartsRank.ACE }
            val hasKingHeart = hearts.any { it.rank == HeartsRank.KING }
            val spades = hand.filter { it.suit == HeartsSuit.SPADES }
            val hasHighSpades = spades.count { it.rank.strength >= HeartsRank.QUEEN.strength } >= 2
            val totalHighControls = hand.count { it.rank.strength >= HeartsRank.QUEEN.strength }
            val minHearts = if (isCancelling) 8 else 5
            val minControls = if (isCancelling) 10 else 6
            return hearts.size >= minHearts &&
                hasAceHeart &&
                (hasKingHeart || highHearts >= 3) &&
                (hasHighSpades || spades.none { it.rank.strength < HeartsRank.TEN.strength }) &&
                totalHighControls >= minControls
        }
    }
}
