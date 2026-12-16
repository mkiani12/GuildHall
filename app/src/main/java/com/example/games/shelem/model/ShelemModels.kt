package com.example.games.shelem.model

import androidx.compose.runtime.Immutable
import kotlin.math.max

/**
 * Shelem (شلم) — a Persian bidding / trick-taking card game.
 *
 * The standard four-player game is played with a 52-card deck and fixed
 * partnerships. This module also contains the table's custom three-player
 * and five-player variants. Jokers are optional on three- and four-player
 * tables; the five-player table always plays the 55-card deck with both
 * jokers and the Barcode.
 *
 * Card points are A = 10, 10 = 10, 5 = 5; every trick is worth 5 points.
 * The declarer's buried widow cards always count as one extra trick. With
 * two jokers (black 15, red 20) and the custom three-player deal (16 cards
 * each + a six-card widow) the total is 220 points.
 */

enum class ShelemSuit(
    val id: String,
    val symbol: String,
    val nameEn: String,
    val nameFa: String,
) {
    CLUBS("C", "♣", "Clubs", "گشنیز"),
    DIAMONDS("D", "♦", "Diamonds", "خشت"),
    HEARTS("H", "♥", "Hearts", "دل"),
    SPADES("S", "♠", "Spades", "پیک"),
    ;

    val isRed: Boolean
        get() = this == DIAMONDS || this == HEARTS

    companion object {
        fun fromId(id: String?): ShelemSuit? = entries.firstOrNull { it.id == id }
    }
}

enum class ShelemRank(
    val id: String,
    val label: String,
    val strength: Int,
    val points: Int,
) {
    TWO("2", "2", 2, 0),
    THREE("3", "3", 3, 0),
    FOUR("4", "4", 4, 0),
    FIVE("5", "5", 5, 5),
    SIX("6", "6", 6, 0),
    SEVEN("7", "7", 7, 0),
    EIGHT("8", "8", 8, 0),
    NINE("9", "9", 9, 0),
    TEN("10", "10", 10, 10),
    JACK("J", "J", 11, 0),
    QUEEN("Q", "Q", 12, 0),
    KING("K", "K", 13, 0),
    ACE("A", "A", 14, 10),
    ;

    val nameEn: String
        get() = when (this) {
            JACK -> "Jack"
            QUEEN -> "Queen"
            KING -> "King"
            ACE -> "Ace"
            else -> label
        }

    val nameFa: String
        get() = when (this) {
            JACK -> "سرباز"
            QUEEN -> "بی‌بی"
            KING -> "شاه"
            ACE -> "تک"
            else -> label
        }

    companion object {
        fun fromId(id: String?): ShelemRank? = entries.firstOrNull { it.id == id }
    }
}

enum class ShelemCardKind {
    STANDARD,
    JOKER_BLACK,
    JOKER_RED,
    BARCODE,
}

/**
 * A single card. Jokers and the five-player Barcode have no suit and are
 * always "special" trumps: they can be played when void, and they outrank
 * every normal card. Barcode > red joker > black joker > normal trumps.
 */
@Immutable
data class ShelemCard(
    val id: String,
    val kind: ShelemCardKind,
    val suit: ShelemSuit? = null,
    val rank: ShelemRank? = null,
) {
    val isStandard: Boolean
        get() = kind == ShelemCardKind.STANDARD

    val isSpecial: Boolean
        get() = !isStandard

    val points: Int
        get() = when (kind) {
            ShelemCardKind.STANDARD -> rank?.points ?: 0
            ShelemCardKind.JOKER_BLACK -> BLACK_JOKER_POINTS
            ShelemCardKind.JOKER_RED -> RED_JOKER_POINTS
            ShelemCardKind.BARCODE -> BARCODE_POINTS
        }

    /**
     * Absolute trick strength. Special cards always beat normal cards.
     * Normal cards are compared by rank within the led / trump suit.
     */
    val specialStrength: Int
        get() = when (kind) {
            ShelemCardKind.BARCODE -> 300
            ShelemCardKind.JOKER_RED -> 200
            ShelemCardKind.JOKER_BLACK -> 100
            ShelemCardKind.STANDARD -> 0
        }

    val normalStrength: Int
        get() = rank?.strength ?: 0

    val sortKey: Int
        get() = when (kind) {
            ShelemCardKind.BARCODE -> 10_000
            ShelemCardKind.JOKER_RED -> 9_000
            ShelemCardKind.JOKER_BLACK -> 8_000
            ShelemCardKind.STANDARD -> (suit?.ordinal ?: 0) * 1_000 + normalStrength * 10
        }

    val displayRankEn: String
        get() = when (kind) {
            ShelemCardKind.BARCODE -> "BARCODE"
            ShelemCardKind.JOKER_RED -> "JOKER"
            ShelemCardKind.JOKER_BLACK -> "JOKER"
            ShelemCardKind.STANDARD -> rank?.label ?: ""
        }

    val displayRankFa: String
        get() = when (kind) {
            ShelemCardKind.BARCODE -> "بارکد"
            ShelemCardKind.JOKER_RED -> "جوکر"
            ShelemCardKind.JOKER_BLACK -> "جوکر"
            ShelemCardKind.STANDARD -> rank?.nameFa ?: ""
        }

    val accessibilityLabelEn: String
        get() = when (kind) {
            ShelemCardKind.BARCODE -> "Barcode, 25 points"
            ShelemCardKind.JOKER_RED -> "Red joker, 20 points"
            ShelemCardKind.JOKER_BLACK -> "Black joker, 15 points"
            ShelemCardKind.STANDARD -> "${rank?.nameEn.orEmpty()} of ${suit?.nameEn.orEmpty()}"
        }

    val accessibilityLabelFa: String
        get() = when (kind) {
            ShelemCardKind.BARCODE -> "بارکد، ۲۵ امتیاز"
            ShelemCardKind.JOKER_RED -> "جوکر قرمز، ۲۰ امتیاز"
            ShelemCardKind.JOKER_BLACK -> "جوکر سیاه، ۱۵ امتیاز"
            ShelemCardKind.STANDARD -> "${rank?.nameFa.orEmpty()} ${suit?.nameFa.orEmpty()}"
        }

    companion object {
        const val BLACK_JOKER_POINTS = 15
        const val RED_JOKER_POINTS = 20
        const val BARCODE_POINTS = 25

        fun standard(suit: ShelemSuit, rank: ShelemRank): ShelemCard =
            ShelemCard(
                id = "${suit.id}${rank.id}",
                kind = ShelemCardKind.STANDARD,
                suit = suit,
                rank = rank,
            )

        val JOKER_BLACK = ShelemCard("JOKER_BLACK", ShelemCardKind.JOKER_BLACK)
        val JOKER_RED = ShelemCard("JOKER_RED", ShelemCardKind.JOKER_RED)
        val BARCODE = ShelemCard("BARCODE", ShelemCardKind.BARCODE)

        fun fromId(id: String?): ShelemCard? {
            if (id.isNullOrBlank()) return null
            when (id) {
                JOKER_BLACK.id -> return JOKER_BLACK
                JOKER_RED.id -> return JOKER_RED
                BARCODE.id -> return BARCODE
            }
            if (id.length < 2) return null
            val suit = ShelemSuit.fromId(id.take(1)) ?: return null
            val rank = ShelemRank.fromId(id.drop(1)) ?: return null
            return standard(suit, rank)
        }
    }
}

enum class ShelemPlayerCount(val seats: Int) {
    THREE(3),
    FOUR(4),
    FIVE(5),
    ;

    companion object {
        fun fromSeats(seats: Int): ShelemPlayerCount =
            entries.firstOrNull { it.seats == seats } ?: FOUR
    }
}

enum class ShelemDeckVariant(val labelEn: String, val labelFa: String) {
    CLASSIC("Classic", "کلاسیک"),
    JOKERS("Jokers", "با جوکر"),
}

enum class ShelemDifficulty(val labelEn: String, val labelFa: String) {
    EASY("Easy", "آسان"),
    MEDIUM("Medium", "متوسط"),
    HARD("Hard", "سخت"),
}

enum class ShelemPlayMode {
    PASS_AND_PLAY,
    NEARBY,
    ONLINE,
}

enum class ShelemPhase {
    BIDDING,
    PARTNER_SELECTION,
    PARTNER_RESPONSE,
    WIDOW_DISCARD,
    SOLO_TRUMP,
    PLAYING,
    HAND_SCORING,
    MATCH_OVER,
}

/**
 * Immutable table rules. Derived properties intentionally compute the deck,
 * deal and point totals from the selected mode so every UI reads the same
 * numbers as the engine.
 */
@Immutable
data class ShelemRules(
    val playerCount: ShelemPlayerCount = ShelemPlayerCount.FOUR,
    val deckVariant: ShelemDeckVariant = ShelemDeckVariant.JOKERS,
    val targetScore: Int = DEFAULT_TARGET_SCORE,
    val doubleNegativeEnabled: Boolean = true,
    val fivePlayerPartnerEnabled: Boolean = true,
    val freezeRuleEnabled: Boolean = false,
    val scoreSpreadWinEnabled: Boolean = false,
    val contractOnlyScoringEnabled: Boolean = false,
    /** Lobby-configured opening bid for 3P and 5P tables; ignored at 4P. */
    val startingBid: Int = MINIMUM_BID,
    val bidStep: Int = DEFAULT_BID_STEP,
    val tableFeltId: String = DEFAULT_TABLE_FELT_ID,
) {
    val seats: Int
        get() = playerCount.seats

    /**
     * Optional Freezing ("Yakh") threshold: once a team (4P) or individual
     * player (3P/5P) reaches `targetScore - 200`, defending points no longer
     * count and they must win the bid (or be chosen as 5P partner) to score.
     */
    val freezeThreshold: Int
        get() = (targetScore - FREEZE_MARGIN).coerceAtLeast(0)

    fun isFrozen(score: Int): Boolean = freezeRuleEnabled && score >= freezeThreshold

    /**
     * Jokers are optional on three- and four-player tables. A five-player
     * table always needs them: its 55-card deck is the only way to deal ten
     * cards each and still leave the required five-card widow.
     */
    val usesJokers: Boolean
        get() = deckVariant == ShelemDeckVariant.JOKERS ||
            playerCount == ShelemPlayerCount.FIVE

    /** The Barcode belongs to the five-player 55-card deck only. */
    val usesBarcode: Boolean
        get() = playerCount == ShelemPlayerCount.FIVE

    val deckSize: Int
        get() = 52 +
            (if (usesJokers) 2 else 0) +
            (if (usesBarcode) 1 else 0)

    /**
     * Three-player custom deal: 54 cards -> 16 each + 6 on the table.
     * Classic 3-player cannot keep a six-card widow without removing cards,
     * so it deals 15 each + 7. Four-player uses 12 + 4/6. Five-player always
     * uses the 55-card joker + Barcode deck: 10 each + 5 on the table.
     */
    val cardsPerPlayer: Int
        get() = when (playerCount) {
            ShelemPlayerCount.THREE -> if (usesJokers) 16 else 15
            ShelemPlayerCount.FOUR -> 12
            ShelemPlayerCount.FIVE -> 10
        }

    val widowSize: Int
        get() = deckSize - cardsPerPlayer * seats

    val totalCardPoints: Int
        get() = 100 +
            (if (usesJokers) ShelemCard.BLACK_JOKER_POINTS + ShelemCard.RED_JOKER_POINTS else 0) +
            (if (usesBarcode) ShelemCard.BARCODE_POINTS else 0)

    /**
     * Every table scores the buried widow as a phantom trick. A custom
     * three-player joker deal therefore carries 17 tricks (16 played + the
     * buried pile): 135 card points + 85 trick points = 220.
     */
    val discardCountsAsTrick: Boolean
        get() = true

    val totalTrickCount: Int
        get() = cardsPerPlayer + if (discardCountsAsTrick) 1 else 0

    val totalPoints: Int
        get() = totalCardPoints + totalTrickCount * 5

    val maxBid: Int
        get() = totalPoints

    /**
     * Four-player tables sync the opening bid to the deck instead of taking a
     * lobby value: 120 with jokers in play, 100 on the classic deck. Three- and
     * five-player tables keep the configurable [startingBid].
     */
    val syncedFourPlayerMinimumBid: Boolean
        get() = playerCount == ShelemPlayerCount.FOUR

    val effectiveMinimumBid: Int
        get() = if (syncedFourPlayerMinimumBid) {
            if (usesJokers) FOUR_PLAYER_JOKER_MINIMUM_BID else MINIMUM_BID
        } else {
            startingBid
        }

    val minimumBid: Int
        get() = effectiveMinimumBid.coerceAtMost(maxBid)

    val validBidAmounts: List<Int>
        get() {
            if (bidStep <= 0) return emptyList()
            val aligned = ((minimumBid + bidStep - 1) / bidStep) * bidStep
            return generateSequence(aligned) { it + bidStep }
                .takeWhile { it <= maxBid }
                .toList()
        }

    /** “Shelem” is a contract for every point on the table. */
    val slamBid: Int
        get() = maxBid

    /**
     * Double Penalty threshold (strictly more than half of total table points):
     * Since all earned points (cards + tricks) are multiples of 5, the lowest
     * defender total strictly exceeding `totalPoints / 2` is:
     *  - 4P Classic (165) -> 85+
     *  - 4P Jokers  (200) -> 105+
     *  - 3P Classic (180) -> 95+ (eligible when the bid is 110+)
     *  - 3P Jokers  (220) -> 115+ (eligible when the bid is 110+)
     *  - 5P (215)         -> 110+ (Partner mode only; 5P Solo exempt)
     */
    val doubleNegativeDefendingThreshold: Int
        get() = ((totalPoints / 2) / 5) * 5 + 5

    /** Legacy alias kept aligned with the defender total-point threshold. */
    val doubleNegativeCardThreshold: Int
        get() = doubleNegativeDefendingThreshold

    val doubleNegativeOpponentThreshold: Int
        get() = doubleNegativeDefendingThreshold

    val fivePlayerCouldPartner: Boolean
        get() = playerCount == ShelemPlayerCount.FIVE && fivePlayerPartnerEnabled

    /**
     * Short / standard / long match targets, scaled to the live points on this table:
     * 2x, 4x and 6x [totalPoints]. A four-player joker table carries 200 points, so its
     * long match lands on 1200; a classic 165-point table lands on 330 / 660 / 990.
     * A five-player table carries 215 points and lands on 430 / 860 / 1290; the
     * custom three-player joker table carries 220 and lands on 440 / 880 / 1320.
     */
    val recommendedTargetScores: List<Int>
        get() = TARGET_TIER_MULTIPLIERS.map { tier -> totalPoints * tier }

    fun tableSummaryEn(): String = buildString {
        append(playerCount.seats)
        append(" players · ")
        append(if (usesJokers) "jokers" else "classic deck")
        if (usesBarcode) append(" · barcode")
        append(" · ")
        append(totalPoints)
        append(" points")
    }

    fun tableSummaryFa(): String = buildString {
        append(when (playerCount) {
            ShelemPlayerCount.THREE -> "۳ نفره"
            ShelemPlayerCount.FOUR -> "۴ نفره"
            ShelemPlayerCount.FIVE -> "۵ نفره"
        })
        append(" · ")
        append(if (usesJokers) "با جوکر" else "دسته کلاسیک")
        if (usesBarcode) append(" · بارکد")
        append(" · ")
        append(ShelemRulesText.toPersianDigits(totalPoints))
        append(" امتیاز")
    }

    companion object {
        const val MINIMUM_BID = 100
        const val FOUR_PLAYER_JOKER_MINIMUM_BID = 120
        /** In 3P, any player bidding this amount or more is susceptible to double negative. */
        const val THREE_PLAYER_DOUBLE_NEGATIVE_MINIMUM_BID = 110
        const val DEFAULT_BID_STEP = 5
        const val DEFAULT_TARGET_SCORE = 1200
        /** Short, standard and long match lengths as multiples of the table's points. */
        val TARGET_TIER_MULTIPLIERS = listOf(2, 4, 6)
        const val FREEZE_MARGIN = 200
        const val DEFAULT_TABLE_FELT_ID = "PERSIAN_EMERALD"

        val DEFAULT = ShelemRules()

        fun safeTargetScore(value: Int): Int =
            value.coerceIn(165, 10_000)
    
        /**
         * Keeps the chosen match length (short / standard / long) when the table's point
         * pool changes. The tier is found in the old table's classic OR joker ladder, so
         * switching 3P classic to jokers moves 360/720/1080 to 440/880/1320 instead of
         * leaving a stale target. A genuinely custom value is returned untouched.
         */
        fun syncedTargetScore(
            currentTarget: Int,
            oldCount: ShelemPlayerCount,
            newCount: ShelemPlayerCount,
            newVariant: ShelemDeckVariant,
        ): Int {
            val oldClassic = ShelemRules(oldCount, ShelemDeckVariant.CLASSIC).recommendedTargetScores
            val oldJokers = ShelemRules(oldCount, ShelemDeckVariant.JOKERS).recommendedTargetScores
            val tierIndex = oldClassic.indexOf(currentTarget)
                .takeIf { it >= 0 }
                ?: oldJokers.indexOf(currentTarget).takeIf { it >= 0 }
                ?: return currentTarget
            return ShelemRules(newCount, newVariant).recommendedTargetScores
                .getOrElse(tierIndex) { currentTarget }
        }
}
}

@Immutable
data class ShelemPlayer(
    val seat: Int,
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: ShelemDifficulty = ShelemDifficulty.MEDIUM,
    val teamId: Int = 0,
    val hand: List<ShelemCard> = emptyList(),
    val captured: List<ShelemCard> = emptyList(),
    val bid: Int = 0,
    val hasPassed: Boolean = false,
    val isDeclarer: Boolean = false,
    val isPartner: Boolean = false,
    val revealedSingletonCardId: String? = null,
    val disconnectedAtEpochMs: Long? = null,
    val replacedByBotFromHuman: Boolean = false,
) {
    val handSize: Int
        get() = hand.size

    val capturedCardPoints: Int
        get() = captured.sumOf { it.points }

    /**
     * Hand sorted cleanly for display: Specials (Barcode -> Red Joker -> Black Joker)
     * first when Hokm is not yet set, then alternating black/red suits (Spades,
     * Hearts, Clubs, Diamonds) with each suit ordered Ace down to 2.
     */
    val sortedHand: List<ShelemCard>
        get() = sortedHandForTrump(trumpSuit = null)

    /**
     * Hand sorted for active play once [trumpSuit] is known:
     * - Before Hokm (`trumpSuit == null`): Specials first, then ♠ ♥ ♣ ♦.
     * - After Hokm (`trumpSuit != null`): Preserves natural alternating suit order
     *   (♠ ♥ ♣ ♦) and moves Jokers & Barcode immediately beside the Hokm suit
     *   (ahead of Hokm Ace) so the full trump power block sits together.
     */
    fun sortedHandForTrump(trumpSuit: ShelemSuit?): List<ShelemCard> {
        if (trumpSuit == null) {
            return hand.sortedWith(
                compareByDescending<ShelemCard> { it.isSpecial }
                    .thenByDescending { it.specialStrength }
                    .thenBy { suitVisualOrder(it.suit) }
                    .thenByDescending { it.normalStrength },
            )
        }
        val trumpOrder = suitVisualOrder(trumpSuit)
        return hand.sortedWith(
            compareBy<ShelemCard> { card ->
                if (card.isSpecial) trumpOrder else suitVisualOrder(card.suit)
            }
                .thenByDescending { it.isSpecial }
                .thenByDescending { it.specialStrength }
                .thenByDescending { it.normalStrength },
        )
    }

    private fun suitVisualOrder(suit: ShelemSuit?): Int = when (suit) {
        ShelemSuit.SPADES -> 0
        ShelemSuit.HEARTS -> 1
        ShelemSuit.CLUBS -> 2
        ShelemSuit.DIAMONDS -> 3
        null -> -1
    }
}

@Immutable
data class ShelemBidEntry(
    val seat: Int,
    val amount: Int? = null,
    val passed: Boolean = false,
    val sequence: Int = 0,
)

@Immutable
data class ShelemBiddingState(
    val currentSeat: Int,
    val highestBid: Int = 0,
    val highestBidderSeat: Int? = null,
    val passedSeats: Set<Int> = emptySet(),
    val bids: List<ShelemBidEntry> = emptyList(),
    val previousHighestBidderSeat: Int? = null,
    val startingSeat: Int = 0,
    val minimumBid: Int = ShelemRules.MINIMUM_BID,
    val bidStep: Int = ShelemRules.DEFAULT_BID_STEP,
) {
    val activeSeats: Set<Int>
        get() = bids.map { it.seat }.toSet() + setOfNotNull(currentSeat, highestBidderSeat)

    fun hasPassed(seat: Int): Boolean = seat in passedSeats

    fun latestBidForSeat(seat: Int): Int? =
        bids.lastOrNull { it.seat == seat && !it.passed && (it.amount ?: 0) > 0 }?.amount

    fun nextBidSequence(): Int = bids.size
}

@Immutable
data class ShelemPartnerState(
    val declarerSeat: Int,
    val pendingCandidateSeat: Int? = null,
    val askedSeats: Set<Int> = emptySet(),
    val declinedSeats: Set<Int> = emptySet(),
    val partnerSeat: Int? = null,
    val solo: Boolean = false,
) {
    val canStillAsk: Boolean
        get() = partnerSeat == null && !solo && pendingCandidateSeat == null

    fun isEligible(seat: Int): Boolean =
        seat != declarerSeat && seat !in declinedSeats && seat != partnerSeat
}

@Immutable
data class ShelemPlay(
    val seat: Int,
    val card: ShelemCard,
)

@Immutable
data class ShelemTrick(
    val index: Int,
    val leaderSeat: Int,
    val participantSeats: List<Int>,
    val plays: List<ShelemPlay> = emptyList(),
    val leadSuit: ShelemSuit? = null,
    val specialLead: Boolean = false,
    val winnerSeat: Int? = null,
    val points: Int = 0,
) {
    val isComplete: Boolean
        get() = participantSeats.isNotEmpty() && plays.size >= participantSeats.size

    val nextSeat: Int?
        get() {
            if (isComplete) return null
            val playedSeats = plays.map { it.seat }.toSet()
            val startIndex = participantSeats.indexOf(leaderSeat).coerceAtLeast(0)
            for (offset in 0 until participantSeats.size) {
                val seat = participantSeats[(startIndex + offset) % participantSeats.size]
                if (seat !in playedSeats) return seat
            }
            return null
        }
}

@Immutable
data class ShelemForcedPlay(
    val seat: Int,
    val card: ShelemCard,
)

@Immutable
data class ShelemRoundSummary(
    val roundNumber: Int,
    val declarerSeat: Int,
    val partnerSeat: Int?,
    val solo: Boolean,
    val bid: Int,
    val trumpSuit: ShelemSuit?,
    val declaringTeam: Int,
    val teamCardPoints: List<Int>,
    val teamTrickCounts: List<Int>,
    val teamEarnedPoints: List<Int>,
    val teamScoreDelta: List<Int>,
    val contractMade: Boolean,
    val slam: Boolean,
    val doubleNegative: Boolean,
    val cumulativeScores: List<Int>,
    val seatScoreDeltas: List<Int> = emptyList(),
    val cumulativeSeatScores: List<Int> = emptyList(),
    val frozenBlockedTeam: Int? = null,
    val frozenBlockedSeats: Set<Int> = emptySet(),
    val endedByScoreSpread: Boolean = false,
    val sweptAllPoints: Boolean = false,
    val contractOnlyCapped: Boolean = false,
)

enum class ShelemLogKind {
    DEAL,
    BID,
    PASS,
    DECLARER,
    PARTNER_ASK,
    PARTNER_ACCEPT,
    PARTNER_DECLINE,
    SOLO,
    REDEAL,
    DISCARD,
    TRUMP_DECLARED,
    FORCED_REVEAL,
    CARD_PLAYED,
    TRICK_WON,
    HAND_SCORING,
    MATCH_OVER,
}

@Immutable
data class ShelemLogEntry(
    val id: String,
    val roundNumber: Int,
    val kind: ShelemLogKind,
    val seat: Int? = null,
    val amount: Int? = null,
    val suit: ShelemSuit? = null,
    val cardId: String? = null,
    val targetSeat: Int? = null,
    val trickIndex: Int? = null,
)

@Immutable
data class ShelemMatchState(
    val sessionId: String,
    val rules: ShelemRules,
    val mode: ShelemPlayMode,
    val roundNumber: Int = 0,
    val dealerSeat: Int = 0,
    val phase: ShelemPhase = ShelemPhase.BIDDING,
    val players: List<ShelemPlayer>,
    val bidding: ShelemBiddingState? = null,
    val partnerState: ShelemPartnerState? = null,
    val declarerSeat: Int? = null,
    val partnerSeat: Int? = null,
    val solo: Boolean = false,
    val widow: List<ShelemCard> = emptyList(),
    /** The face-down widow exactly as it was dealt. Revealed only on the hand summary. */
    val dealtWidow: List<ShelemCard> = emptyList(),
    /** Dealt-widow cards the declarer picked up and still holds (hand highlight). */
    val widowPickedCardIds: Set<String> = emptySet(),
    val discard: List<ShelemCard> = emptyList(),
    val widowTaken: Boolean = false,
    /** Card IDs currently held in the declarer's hand that came from the picked-up widow. */
    val widowCardIds: List<String> = emptyList(),
    val trumpSuit: ShelemSuit? = null,
    val trumpEstablished: Boolean = false,
    val firstLeadPending: Boolean = false,
    val currentSeat: Int? = null,
    val currentTrick: ShelemTrick? = null,
    val lastTrick: ShelemTrick? = null,
    val completedTricks: List<ShelemTrick> = emptyList(),
    val forcedPlays: List<ShelemForcedPlay> = emptyList(),
    val teamScores: List<Int> = listOf(0, 0),
    val lastRoundSummary: ShelemRoundSummary? = null,
    val roundHistory: List<ShelemRoundSummary> = emptyList(),
    val winnerTeam: Int? = null,
    /** Individual cumulative scores for the rotating 3p/5p sides. */
    val seatScores: List<Int> = emptyList(),
    val winnerSeat: Int? = null,
    val revision: Int = 0,
    val log: List<ShelemLogEntry> = emptyList(),
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val seatCount: Int
        get() = players.size

    val isComplete: Boolean
        get() = phase == ShelemPhase.MATCH_OVER

    val declarer: ShelemPlayer?
        get() = declarerSeat?.let(::playerAt)

    val partner: ShelemPlayer?
        get() = partnerSeat?.let(::playerAt)

    val declaringTeam: Int?
        get() = declarer?.teamId

    val playersWithCards: List<ShelemPlayer>
        get() = players.filter { it.hand.isNotEmpty() }

    val maxHandSize: Int
        get() = players.maxOfOrNull { it.hand.size } ?: 0

    val defendingTeam: Int?
        get() = declaringTeam?.let { 1 - it }

    val humanSeat: Int?
        get() = players.firstOrNull { !it.isBot }?.seat

    fun playerAt(seat: Int?): ShelemPlayer? =
        seat?.let { players.firstOrNull { p -> p.seat == it } }

    fun playerById(id: String): ShelemPlayer? =
        players.firstOrNull { it.id == id }

    fun teamOf(seat: Int): Int = playerAt(seat)?.teamId ?: 0

    fun isDeclaringSeat(seat: Int): Boolean = teamOf(seat) == declaringTeam

    fun teamName(teamId: Int): String = if (teamId == declaringTeam) "declaring" else "defending"

    fun isHandInProgress(): Boolean =
        phase == ShelemPhase.PLAYING ||
            phase == ShelemPhase.WIDOW_DISCARD ||
            phase == ShelemPhase.SOLO_TRUMP ||
            phase == ShelemPhase.PARTNER_SELECTION ||
            phase == ShelemPhase.PARTNER_RESPONSE

    fun totalTricksCaptured(teamId: Int): Int =
        completedTricks.count { trick -> trick.winnerSeat?.let { teamOf(it) == teamId } == true } +
            if (
                declaringTeam == teamId &&
                discard.isNotEmpty() &&
                rules.discardCountsAsTrick
            ) {
                1
            } else {
                0
            }

    fun cardPointsCaptured(teamId: Int): Int =
        players.filter { it.teamId == teamId }.sumOf { it.capturedCardPoints } +
            if (declaringTeam == teamId) 0 else 0

    /**
     * The next seat with cards, moving counter-clockwise. The user's table
     * deliberately runs counter-clockwise; seats are stored in that order.
     */
    fun nextSeatWithCards(fromSeat: Int): Int? {
        if (playersWithCards.isEmpty()) return null
        for (offset in 1..seatCount) {
            val candidate = (fromSeat + offset) % seatCount
            if (playerAt(candidate)?.hand?.isNotEmpty() == true) return candidate
        }
        return null
    }

    fun currentBidder(): ShelemPlayer? = currentSeat?.let(::playerAt)

    fun teamScore(teamId: Int): Int = teamScores.getOrElse(teamId) { 0 }

    fun seatScore(seat: Int): Int = seatScores.getOrElse(seat) { 0 }

    /**
     * Captured points as this viewer may legitimately see them. The declarer's
     * face-down widow is included only for the declarer until the hand is
     * scored and the bury is revealed.
     */
    fun capturedCardPointsVisibleTo(seat: Int, viewerSeat: Int?): Int {
        val player = playerAt(seat) ?: return 0
        val revealed = phase == ShelemPhase.HAND_SCORING || phase == ShelemPhase.MATCH_OVER
        return if (!revealed && seat == declarerSeat && viewerSeat != declarerSeat) {
            (player.capturedCardPoints - discard.sumOf { it.points }).coerceAtLeast(0)
        } else {
            player.capturedCardPoints
        }
    }

    fun usesIndividualScores(): Boolean =
        rules.playerCount == ShelemPlayerCount.THREE ||
            rules.playerCount == ShelemPlayerCount.FIVE

    fun isTeamFrozen(teamId: Int): Boolean =
        !usesIndividualScores() && rules.isFrozen(teamScore(teamId))

    fun isSeatFrozen(seat: Int): Boolean = if (usesIndividualScores()) {
        rules.isFrozen(seatScore(seat))
    } else {
        rules.isFrozen(teamScore(teamOf(seat)))
    }

    /** Public trick points (cards + 5 per trick) won on the table by [teamId] in the current hand. */
    fun liveTrickPointsForTeam(teamId: Int): Int =
        completedTricks.sumOf { trick ->
            if (trick.winnerSeat?.let { teamOf(it) == teamId } == true) trick.points else 0
        }

    /** Live total points collected by the defending side in the current hand (100% public). */
    fun liveDefendingEarned(): Int = defendingTeam?.let(::liveTrickPointsForTeam) ?: 0

    /** Live table trick points collected by the declaring side (excludes face-down widow). */
    fun liveDeclaringTrickPoints(): Int = declaringTeam?.let(::liveTrickPointsForTeam) ?: 0

    /**
     * Live declaring-side points visible to [viewerSeat]. The phantom trick for
     * the buried widow is public once the bury exists, so every viewer starts
     * the declaring side on at least 5. The buried card points are added only
     * for the declarer (or once the hand is scored), so they never leak to
     * defenders during play.
     */
    fun liveDeclaringVisiblePoints(viewerSeat: Int?): Int {
        val base = liveDeclaringTrickPoints()
        val widowTrick = if (discard.isNotEmpty() && rules.discardCountsAsTrick) 5 else 0
        val revealed = phase == ShelemPhase.HAND_SCORING || phase == ShelemPhase.MATCH_OVER
        val canSeeBuried = revealed || (declarerSeat != null && viewerSeat == declarerSeat)
        val buriedCardPoints = if (canSeeBuried && discard.isNotEmpty()) {
            discard.sumOf { it.points }
        } else {
            0
        }
        return base + widowTrick + buriedCardPoints
    }

    /**
     * Lowest defender score in the current hand that breaks the declarer's bid
     * (`defendingEarned > totalPoints - bid`). E.g. 200-pt table, 120 bid -> 85 breaks it.
     */
    fun contractBreakDefendingThreshold(): Int? {
        val bid = bidding?.highestBid ?: 0
        if (bid <= 0) return null
        val allowed = (rules.totalPoints - bid).coerceAtLeast(0)
        return allowed + 5
    }

    fun isContractBrokenLive(): Boolean {
        val bid = bidding?.highestBid ?: 0
        if (bid <= 0 || phase != ShelemPhase.PLAYING) return false
        return liveDefendingEarned() > rules.totalPoints - bid
    }

    fun isDoublePenaltyEligible(): Boolean = rules.doubleNegativeEnabled && when (rules.playerCount) {
        ShelemPlayerCount.FOUR -> true
        // In 3P any player bidding 110 or more is susceptible to double negative.
        ShelemPlayerCount.THREE -> (bidding?.highestBid ?: 0) >=
            ShelemRules.THREE_PLAYER_DOUBLE_NEGATIVE_MINIMUM_BID
        // Only a partnered 5P declaring side can double; 5P solo is a lone declarer.
        ShelemPlayerCount.FIVE -> !solo && partnerSeat != null
    }

    fun isDoublePenaltyLive(): Boolean {
        val bid = bidding?.highestBid ?: 0
        if (bid <= 0 || phase != ShelemPhase.PLAYING || !isDoublePenaltyEligible()) return false
        return liveDefendingEarned() * 2 > rules.totalPoints
    }
}

data class ShelemSeatDraft(
    val id: String = "",
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: ShelemDifficulty = ShelemDifficulty.MEDIUM,
)

data class ShelemLobbyConfig(
    val rules: ShelemRules = ShelemRules.DEFAULT,
    val seats: List<ShelemSeatDraft>,
    val mode: ShelemPlayMode,
)

object ShelemDeck {
    val standardCards: List<ShelemCard> = buildList {
        ShelemSuit.entries.forEach { suit ->
            ShelemRank.entries.forEach { rank ->
                add(ShelemCard.standard(suit, rank))
            }
        }
    }

    fun cardsFor(rules: ShelemRules): List<ShelemCard> = buildList {
        addAll(standardCards)
        if (rules.usesJokers) {
            add(ShelemCard.JOKER_BLACK)
            add(ShelemCard.JOKER_RED)
        }
        if (rules.usesBarcode) {
            add(ShelemCard.BARCODE)
        }
    }

    fun totalCardPoints(rules: ShelemRules): Int = cardsFor(rules).sumOf { it.points }

    fun specialCards(rules: ShelemRules): List<ShelemCard> =
        cardsFor(rules).filter { it.isSpecial }

    fun highestSpecial(cards: List<ShelemCard>): ShelemCard? =
        cards.filter { it.isSpecial }.maxByOrNull { it.specialStrength }
}

/** Public table metadata used by the lobby, rules sheet and match HUD. */
object ShelemRulesText {
    fun cardValueLinesEn(): List<String> = listOf(
        "Ace and ten = 10 points",
        "Five = 5 points",
        "Every trick = 5 points",
        "The buried widow counts as one trick",
    )

    fun cardValueLinesFa(): List<String> = listOf(
        "تک و ده = ۱۰ امتیاز",
        "پنج = ۵ امتیاز",
        "هر دست = ۵ امتیاز",
        "کارت‌های دفن‌شده حاکم یک دست حساب می‌شوند",
    )

    fun totalPointsNoteEn(rules: ShelemRules): String =
        "${rules.totalPoints} points are live on this table " +
            "(${rules.totalCardPoints} card points + ${rules.totalTrickCount} tricks × 5)."

    fun totalPointsNoteFa(rules: ShelemRules): String =
        "در این میز ${toPersianDigits(rules.totalPoints)} امتیاز در جریان است " +
            "(${toPersianDigits(rules.totalCardPoints)} امتیاز کارت + ${toPersianDigits(rules.totalTrickCount)} دست × ۵)."

    fun toPersianDigits(value: Int): String = value.toString().map { ch ->
        when (ch) {
            '0' -> '۰'; '1' -> '۱'; '2' -> '۲'; '3' -> '۳'; '4' -> '۴'
            '5' -> '۵'; '6' -> '۶'; '7' -> '۷'; '8' -> '۸'; '9' -> '۹'
            else -> ch
        }
    }.joinToString("")

    fun teamDisplayName(teamId: Int, declaringTeam: Int, isPersian: Boolean): String {
        val declaring = teamId == declaringTeam
        return when {
            isPersian && declaring -> "تیم حاکم"
            isPersian -> "تیم مدافع"
            declaring -> "Declaring team"
            else -> "Defending team"
        }
    }

    fun maxHandSizeForRules(rules: ShelemRules): Int = rules.cardsPerPlayer

    fun compareTrickCards(
        card: ShelemCard,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit?,
    ): Int {
        if (card.isSpecial) return 1_000 + card.specialStrength
        if (specialLead) return 0
        if (trumpSuit != null && card.suit == trumpSuit) {
            return 500 + card.normalStrength
        }
        if (leadSuit != null && card.suit == leadSuit) {
            return 100 + card.normalStrength
        }
        return 0
    }

    /**
     * True when the hand must follow the led suit. A special-led trick has no
     * led suit at all, so anything may be played.
     *
     * Jokers and the Barcode are trumps. When the trick is led in the trump
     * suit they are cards of that suit: holding only a special still forces a
     * trump follow. Against any other lead they never satisfy the led suit.
     */
    fun mustFollowSuit(
        hand: List<ShelemCard>,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit? = null,
    ): Boolean {
        if (specialLead || leadSuit == null) return false
        if (specialFollowsLead(leadSuit, trumpSuit)) {
            return hand.any { it.isSpecial || it.suit == leadSuit }
        }
        return hand.any { !it.isSpecial && it.suit == leadSuit }
    }

    /**
     * Whether a special card counts as the led suit. Jokers and the Barcode are
     * the highest trumps, so they follow a trick led in the trump suit; against
     * any other lead they are still illegal while the hand can follow suit.
     */
    private fun specialFollowsLead(
        leadSuit: ShelemSuit?,
        trumpSuit: ShelemSuit?,
    ): Boolean = leadSuit != null && trumpSuit != null && leadSuit == trumpSuit

    /** Cards the hand may legally play while following the trick's lead. */
    fun legalFollowCards(
        hand: List<ShelemCard>,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit? = null,
    ): List<ShelemCard> {
        if (!mustFollowSuit(hand, leadSuit, specialLead, trumpSuit)) return hand
        val specialsFollow = specialFollowsLead(leadSuit, trumpSuit)
        return hand.filter { card ->
            if (card.isSpecial) specialsFollow else card.suit == leadSuit
        }
    }

    /**
     * Whether [card] may be played into a trick that already has a lead.
     * A holder of the led suit must play that suit; specials only satisfy it
     * when the led suit is trump. A decoded state can give a special a stray
     * suit id, which never makes it a suit card.
     */
    fun canPlayOnLedTrick(
        card: ShelemCard,
        hand: List<ShelemCard>,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit? = null,
    ): Boolean {
        if (!mustFollowSuit(hand, leadSuit, specialLead, trumpSuit)) return true
        if (card.isSpecial) return specialFollowsLead(leadSuit, trumpSuit)
        return card.suit == leadSuit
    }

    /**
     * Opening-lead rule after burial:
     *  - Five-player solo: Hokm was declared up front, so lead it when held;
     *    a declarer void in Hokm may open with anything (including specials).
     *  - Every other table: Hokm is not declared yet, so only a suit card can
     *    open the hand; its suit becomes trump.
     */
    fun canLeadOpening(
        card: ShelemCard,
        hand: List<ShelemCard>,
        declaredTrumpSuit: ShelemSuit?,
    ): Boolean {
        if (declaredTrumpSuit == null) return !card.isSpecial
        val holdsDeclaredTrump = hand.any { !it.isSpecial && it.suit == declaredTrumpSuit }
        if (!holdsDeclaredTrump) return true
        return !card.isSpecial && card.suit == declaredTrumpSuit
    }

    fun trickWinner(
        plays: List<ShelemPlay>,
        leadSuit: ShelemSuit?,
        specialLead: Boolean,
        trumpSuit: ShelemSuit?,
    ): ShelemPlay? {
        if (plays.isEmpty()) return null
        return plays.maxWithOrNull(
            compareBy<ShelemPlay> {
                compareTrickCards(it.card, leadSuit, specialLead, trumpSuit)
            }.thenBy { -max(0, it.seat) },
        )
    }
}
