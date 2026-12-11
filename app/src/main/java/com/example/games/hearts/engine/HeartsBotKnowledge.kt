package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import com.example.games.hearts.model.HeartsTrick

/**
 * Public-information card counter and void tracker for 2–5 player Hearts.
 * Inspects ONLY the bot's own hand, completed tricks, current trick plays, and
 * public match rules — NEVER peeks at hidden rival hands or the draw stock.
 */
internal data class HeartsBotKnowledge(
    val seat: Int,
    val ownHand: List<HeartsCard>,
    val seenIds: Set<String>,
    val unseenCards: List<HeartsCard>,
    val unseenBySuit: Map<HeartsSuit, List<HeartsCard>>,
    val voids: Map<Int, Set<HeartsSuit>>,
    val queenOfSpadesPlayed: Boolean,
    val jackOfDiamondsPlayed: Boolean,
    val unseenHeartsCount: Int,
) {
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

    fun unseenInSuit(suit: HeartsSuit): Int =
        unseenBySuit[suit]?.size ?: 0

    fun isBossInSuit(card: HeartsCard): Boolean = cardsHigherUnseen(card) == 0

    val queenOfSpadesStillThreat: Boolean
        get() = !queenOfSpadesPlayed && ownHand.none { it.isQueenOfSpades }

    companion object {
        fun fromState(state: HeartsMatchState, seat: Int): HeartsBotKnowledge {
            val ownHand = state.playerAt(seat)?.hand.orEmpty()
            val seenIds = mutableSetOf<String>()
            ownHand.forEach { seenIds += it.id }

            // Account for cards removed from the deck in 3P (2♦) and 5P (2♣, 2♦)
            val removedIds = when (state.seatCount) {
                3 -> setOf(HeartsCard.TWO_OF_DIAMONDS_ID)
                5 -> setOf(HeartsCard.TWO_OF_CLUBS_ID, HeartsCard.TWO_OF_DIAMONDS_ID)
                else -> emptySet()
            }
            seenIds.addAll(removedIds)

            val voids = (0 until state.seatCount).associateWith { mutableSetOf<HeartsSuit>() }
            var queenPlayed = false
            var jackDiamondsPlayed = false

            val recordTrick: (HeartsTrick) -> Unit = { trick ->
                val leadSuit = trick.leadSuit
                trick.plays.forEach { play ->
                    seenIds += play.card.id
                    if (play.card.isQueenOfSpades) queenPlayed = true
                    if (play.card.isJackOfDiamonds) jackDiamondsPlayed = true
                    if (leadSuit != null && play.card.suit != leadSuit) {
                        voids[play.seat]?.add(leadSuit)
                    }
                }
            }
            state.completedTricks.forEach(recordTrick)
            state.currentTrick?.let(recordTrick)

            val unseen = HeartsCard.fullDeck().filter { it.id !in seenIds }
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
                queenOfSpadesPlayed = queenPlayed,
                jackOfDiamondsPlayed = jackDiamondsPlayed,
                unseenHeartsCount = unseenBySuit[HeartsSuit.HEARTS]?.size ?: 0,
            )
        }

        fun isStrongMoonPassHand(hand: List<HeartsCard>): Boolean {
            val hearts = hand.filter { it.isHeart }
            val highHearts = hearts.count { it.rank.strength >= HeartsRank.JACK.strength }
            val hasAceHeart = hearts.any { it.rank == HeartsRank.ACE }
            val hasKingHeart = hearts.any { it.rank == HeartsRank.KING }
            val spades = hand.filter { it.suit == HeartsSuit.SPADES }
            val hasHighSpades = spades.count { it.rank.strength >= HeartsRank.QUEEN.strength } >= 2
            val totalHighControls = hand.count { it.rank.strength >= HeartsRank.QUEEN.strength }
            return hearts.size >= 5 &&
                hasAceHeart &&
                (hasKingHeart || highHearts >= 3) &&
                (hasHighSpades || spades.none { it.rank.strength < HeartsRank.TEN.strength }) &&
                totalHighControls >= 6
        }
    }
}
