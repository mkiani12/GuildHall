package com.example.games.hearts.model

import androidx.compose.runtime.Immutable

/**
 * Classic four-player Hearts (دل / هارتس) domain models.
 *
 * Four individual seats sit around the open Imperial Ruby Crimson carpet:
 * 0 = South, 1 = East, 2 = North, 3 = West (play order counter-clockwise: 0 -> 1 -> 2 -> 3).
 */
enum class HeartsSuit(
    val id: String,
    val symbol: String,
    val nameEn: String,
    val nameFa: String,
    val sortOrder: Int,
) {
    CLUBS("C", "♣", "Clubs", "گشنیز", 0),
    DIAMONDS("D", "♦", "Diamonds", "خشت", 1),
    SPADES("S", "♠", "Spades", "پیک", 2),
    HEARTS("H", "♥", "Hearts", "دل", 3),
    ;

    val isRed: Boolean
        get() = this == HEARTS || this == DIAMONDS

    companion object {
        fun fromId(id: String?): HeartsSuit? = entries.firstOrNull { it.id == id }
    }
}

enum class HeartsVariant(
    val labelEn: String,
    val labelFa: String,
) {
    CLASSIC("Classic Hearts", "هارتس کلاسیک"),
    CANCELLING("Cancelling Hearts", "هارتس حذفی"),
}

enum class HeartsRank(
    val id: String,
    val label: String,
    val strength: Int,
) {
    ZERO("0", "0", 0),
    TWO("2", "2", 2),
    THREE("3", "3", 3),
    FOUR("4", "4", 4),
    FIVE("5", "5", 5),
    SIX("6", "6", 6),
    SEVEN("7", "7", 7),
    EIGHT("8", "8", 8),
    NINE("9", "9", 9),
    TEN("10", "10", 10),
    JACK("J", "J", 11),
    QUEEN("Q", "Q", 12),
    KING("K", "K", 13),
    ACE("A", "A", 14),
    ;

    val nameEn: String
        get() = when (this) {
            ZERO -> "0"
            JACK -> "Jack"
            QUEEN -> "Queen"
            KING -> "King"
            ACE -> "Ace"
            else -> label
        }

    val nameFa: String
        get() = when (this) {
            ZERO -> "۰"
            JACK -> "سرباز"
            QUEEN -> "بی‌بی"
            KING -> "شاه"
            ACE -> "تک"
            else -> label
        }

    companion object {
        val STANDARD_RANKS: List<HeartsRank> = entries.filter { it != ZERO }
        fun fromId(id: String?): HeartsRank? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
data class HeartsCard(
    val id: String,
    val suit: HeartsSuit,
    val rank: HeartsRank,
    val isJoker: Boolean = false,
) {
    val matchKey: String get() = "${suit.id}_${rank.id}"
    val isTwoOfClubs: Boolean get() = suit == HeartsSuit.CLUBS && rank == HeartsRank.TWO
    val isThreeOfClubs: Boolean get() = suit == HeartsSuit.CLUBS && rank == HeartsRank.THREE
    val isBlackJokerClubZero: Boolean get() = isJoker && suit == HeartsSuit.CLUBS && rank == HeartsRank.ZERO
    val isRedJokerDiamondZero: Boolean get() = isJoker && suit == HeartsSuit.DIAMONDS && rank == HeartsRank.ZERO
    val isHeart: Boolean get() = suit == HeartsSuit.HEARTS
    val isQueenOfSpades: Boolean get() = suit == HeartsSuit.SPADES && rank == HeartsRank.QUEEN
    val isJackOfDiamonds: Boolean get() = suit == HeartsSuit.DIAMONDS && rank == HeartsRank.JACK

    val isPenaltyCard: Boolean get() = isHeart || isQueenOfSpades

    fun penaltyPoints(jackOfDiamondsBonus: Boolean): Int = when {
        isHeart -> 1
        isQueenOfSpades -> 13
        jackOfDiamondsBonus && isJackOfDiamonds -> -10
        else -> 0
    }

    fun accessibilityLabelEn(): String = when {
        isBlackJokerClubZero -> "Black Joker (0 of Clubs)"
        isRedJokerDiamondZero -> "Red Joker (0 of Diamonds)"
        else -> "${rank.nameEn} of ${suit.nameEn}"
    }

    fun accessibilityLabelFa(): String = when {
        isBlackJokerClubZero -> "جوکر سیاه (۰ گشنیز)"
        isRedJokerDiamondZero -> "جوکر قرمز (۰ خشت)"
        else -> "${rank.nameFa} ${suit.nameFa}"
    }

    companion object {
        const val BLACK_JOKER_CLUB_ZERO_ID = "C_0"
        const val RED_JOKER_DIAMOND_ZERO_ID = "D_0"
        const val TWO_OF_CLUBS_ID = "C_2"
        const val THREE_OF_CLUBS_ID = "C_3"
        const val TWO_OF_DIAMONDS_ID = "D_2"
        const val QUEEN_OF_SPADES_ID = "S_Q"
        const val JACK_OF_DIAMONDS_ID = "D_J"

        fun of(suit: HeartsSuit, rank: HeartsRank, copyIndex: Int? = null, isJoker: Boolean = false): HeartsCard {
            val baseId = "${suit.id}_${rank.id}"
            val id = if (copyIndex == null) baseId else "${baseId}_$copyIndex"
            return HeartsCard(id = id, suit = suit, rank = rank, isJoker = isJoker)
        }

        fun blackJoker(copyIndex: Int = 1): HeartsCard =
            of(HeartsSuit.CLUBS, HeartsRank.ZERO, copyIndex = copyIndex, isJoker = true)

        fun redJoker(copyIndex: Int = 1): HeartsCard =
            of(HeartsSuit.DIAMONDS, HeartsRank.ZERO, copyIndex = copyIndex, isJoker = true)

        fun fullDeck(): List<HeartsCard> = HeartsSuit.entries.flatMap { suit ->
            HeartsRank.STANDARD_RANKS.map { rank -> of(suit, rank) }
        }

        fun doubleDeck(): List<HeartsCard> = (1..2).flatMap { copyIdx ->
            HeartsSuit.entries.flatMap { suit ->
                HeartsRank.STANDARD_RANKS.map { rank -> of(suit, rank, copyIndex = copyIdx) }
            }
        }

        /**
         * Builds the exact Cancelling Hearts double-deck composition for 4–10 players:
         * - 4P: 104 cards (26 each), 2♣ starts (2 copies)
         * - 5P: remove both 2♣ & both 2♦ -> 100 cards (20 each), 3♣ starts (2 copies)
         * - 6P: remove one 2♣ & one 2♦ -> 102 cards (17 each), 2♣ starts (1 copy)
         * - 7P: add 1 Black Joker (0♣) -> 105 cards (15 each), 0♣ Black Joker starts (1 copy)
         * - 8P: 104 cards (13 each), 2♣ starts (2 copies)
         * - 9P: add 2 Black Jokers (0♣) & 2 Red Jokers (0♦) -> 108 cards (12 each), 0♣ starts (2 copies)
         * - 10P: remove both 2♣ & both 2♦ -> 100 cards (10 each), 3♣ starts (2 copies)
         */
        fun cancellingDeck(seatCount: Int): List<HeartsCard> {
            val n = seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS_CANCELLING, HeartsMatchState.MAX_PLAYERS)
            val base = doubleDeck()
            return when (n) {
                5, 10 -> base.filterNot { it.matchKey == TWO_OF_CLUBS_ID || it.matchKey == TWO_OF_DIAMONDS_ID }
                6 -> base.filterNot { it.id == "${TWO_OF_CLUBS_ID}_2" || it.id == "${TWO_OF_DIAMONDS_ID}_2" }
                7 -> base + blackJoker(1)
                9 -> base + listOf(blackJoker(1), blackJoker(2), redJoker(1), redJoker(2))
                else -> base // 4P and 8P: exact 104-card double deck
            }
        }

        fun deckFor(variant: HeartsVariant, seatCount: Int): List<HeartsCard> = when (variant) {
            HeartsVariant.CANCELLING -> cancellingDeck(seatCount)
            HeartsVariant.CLASSIC -> when (seatCount) {
                3 -> fullDeck().filterNot { it.id == TWO_OF_DIAMONDS_ID }
                5 -> fullDeck().filterNot { it.id == TWO_OF_CLUBS_ID || it.id == TWO_OF_DIAMONDS_ID }
                else -> fullDeck()
            }
        }

        fun openingMatchKeyFor(variant: HeartsVariant, seatCount: Int): String = when (variant) {
            HeartsVariant.CLASSIC -> if (seatCount == 5) THREE_OF_CLUBS_ID else TWO_OF_CLUBS_ID
            HeartsVariant.CANCELLING -> when (seatCount) {
                5, 10 -> THREE_OF_CLUBS_ID
                7, 9 -> BLACK_JOKER_CLUB_ZERO_ID
                else -> TWO_OF_CLUBS_ID // 4P, 6P, 8P
            }
        }
    }
}

enum class HeartsDifficulty(val labelEn: String, val labelFa: String) {
    EASY("Easy", "آسان"),
    MEDIUM("Medium", "متوسط"),
    HARD("Hard", "سخت"),
}

enum class HeartsPlayMode {
    PASS_AND_PLAY,
    NEARBY,
    ONLINE,
}

enum class HeartsPassDirection(
    val titleEn: String,
    val titleFa: String,
    val arrow: String,
    val stepOffset: Int? = null,
) {
    RIGHT("Pass Right", "پاس به راست", "→", stepOffset = 1),
    LEFT("Pass Left", "پاس به چپ", "←", stepOffset = -1),
    RIGHT_2("Pass 2nd Right", "پاس به دومین راست", "⇢", stepOffset = 2),
    LEFT_2("Pass 2nd Left", "پاس به دومین چپ", "⇠", stepOffset = -2),
    RIGHT_3("Pass 3rd Right", "پاس به سومین راست", "⋙", stepOffset = 3),
    LEFT_3("Pass 3rd Left", "پاس به سومین چپ", "⋘", stepOffset = -3),
    RIGHT_4("Pass 4th Right", "پاس به چهارمین راست", "»", stepOffset = 4),
    LEFT_4("Pass 4th Left", "پاس به چهارمین چپ", "«", stepOffset = -4),
    ACROSS("Pass Across", "پاس به روبه‌رو", "↑", stepOffset = null),
    HOLD("Hold (No Pass)", "بدون پاس (نگه‌داری)", "•", stepOffset = 0),
    ;

    val isRightward: Boolean get() = (stepOffset ?: 0) > 0

    /**
     * Target seat receiving the passed cards around our counter-clockwise table (2–10 seats).
     * Relative to the viewer at South (seat 0):
     * - +k steps counter-clockwise = k-th seat to your RIGHT
     * - -k steps clockwise = k-th seat to your LEFT
     * - ACROSS = +n/2 (opposite seat)
     */
    fun recipientSeat(fromSeat: Int, seatCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT): Int {
        val n = seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
        return when (this) {
            HOLD -> fromSeat
            ACROSS -> (fromSeat + (n / 2).coerceAtLeast(1)) % n
            else -> {
                val offset = stepOffset ?: 0
                if (n == 2 && offset != 0) {
                    (fromSeat + 1) % 2
                } else {
                    ((fromSeat + offset) % n + n) % n
                }
            }
        }
    }

    companion object {
        /**
         * Generalized N-player passing rotation cycle (cycle length == seatCount):
         * - 2P: Across -> Hold
         * - 3P: Right -> Left -> Hold
         * - 4P: Right -> Left -> Across -> Hold
         * - 5P: Right -> Left -> 2nd Right -> 2nd Left -> Hold
         * - 6P: Right -> Left -> 2nd Right -> 2nd Left -> Across -> Hold
         * - 7P–10P: Right, Left, 2nd Right, 2nd Left, ..., Across (if even), Hold.
         */
        fun cycleFor(seatCount: Int): List<HeartsPassDirection> {
            val n = seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
            if (n == 2) return listOf(ACROSS, HOLD)
            val rightSteps = listOf(RIGHT, RIGHT_2, RIGHT_3, RIGHT_4)
            val leftSteps = listOf(LEFT, LEFT_2, LEFT_3, LEFT_4)
            val maxPairs = ((n - 1) / 2).coerceAtMost(rightSteps.size)
            return buildList {
                for (k in 0 until maxPairs) {
                    add(rightSteps[k])
                    add(leftSteps[k])
                }
                if (n % 2 == 0) {
                    add(ACROSS)
                }
                add(HOLD)
            }
        }

        fun forRound(roundNumber: Int, seatCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT): HeartsPassDirection {
            val cycle = cycleFor(seatCount)
            val idx = (roundNumber - 1).coerceAtLeast(0) % cycle.size
            return cycle[idx]
        }
    }
}

enum class HeartsPhase {
    PASSING,
    PLAYING,
    MOON_DECISION,
    HAND_SUMMARY,
    MATCH_OVER,
}

enum class HeartsMoonResolution {
    NONE,
    ADD_TO_RIVALS,
    SUBTRACT_FROM_SELF,
}

@Immutable
data class HeartsRules(
    val playerCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT,
    val targetScore: Int = DEFAULT_TARGET_SCORE,
    val jackOfDiamondsBonus: Boolean = false,
    val botDifficulty: HeartsDifficulty = HeartsDifficulty.MEDIUM,
    val deckSkinId: String = "GILDED_PARLOR",
    val variant: HeartsVariant = HeartsVariant.CLASSIC,
    val queenBreaksHearts: Boolean = false,
) {
    val isCancelling: Boolean get() = variant == HeartsVariant.CANCELLING
    val moonPoints: Int get() = if (isCancelling) HeartsMatchState.CANCELLING_MOON_POINTS else HeartsMatchState.MOON_POINTS
    val totalHeartsInDeck: Int get() = if (isCancelling) 26 else 13
    val totalQueensInDeck: Int get() = if (isCancelling) 2 else 1
    val passCardCount: Int get() = HeartsMatchState.passCardCountFor(variant, playerCount)

    fun minPlayers(): Int = if (isCancelling) HeartsMatchState.MIN_PLAYERS_CANCELLING else HeartsMatchState.MIN_PLAYERS
    fun maxPlayers(): Int = if (isCancelling) HeartsMatchState.MAX_PLAYERS else HeartsMatchState.MAX_PLAYERS_CLASSIC

    companion object {
        const val DEFAULT_TARGET_SCORE = 100
        const val DEFAULT_CANCELLING_TARGET_SCORE = 150
        val PLAYER_COUNT_CHOICES = listOf(2, 3, 4, 5)
        val CANCELLING_PLAYER_COUNT_CHOICES = listOf(4, 5, 6, 7, 8, 9, 10)
        val TARGET_SCORE_CHOICES = listOf(50, 75, 100)
        val CANCELLING_TARGET_SCORE_CHOICES = listOf(50, 100, 150, 200)
        val DEFAULT = HeartsRules()

        fun playerCountChoicesFor(variant: HeartsVariant): List<Int> = when (variant) {
            HeartsVariant.CLASSIC -> PLAYER_COUNT_CHOICES
            HeartsVariant.CANCELLING -> CANCELLING_PLAYER_COUNT_CHOICES
        }

        fun targetScoreChoicesFor(variant: HeartsVariant): List<Int> = when (variant) {
            HeartsVariant.CLASSIC -> TARGET_SCORE_CHOICES
            HeartsVariant.CANCELLING -> CANCELLING_TARGET_SCORE_CHOICES
        }

        fun defaultTargetScoreFor(variant: HeartsVariant): Int = when (variant) {
            HeartsVariant.CLASSIC -> DEFAULT_TARGET_SCORE
            HeartsVariant.CANCELLING -> DEFAULT_CANCELLING_TARGET_SCORE
        }
    }
}

@Immutable
data class HeartsSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HeartsDifficulty = HeartsDifficulty.MEDIUM,
)

@Immutable
data class HeartsLobbyConfig(
    val rules: HeartsRules = HeartsRules.DEFAULT,
    val seats: List<HeartsSeatDraft>,
    val mode: HeartsPlayMode = HeartsPlayMode.PASS_AND_PLAY,
)

@Immutable
data class HeartsPlayer(
    val seat: Int,
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HeartsDifficulty = HeartsDifficulty.MEDIUM,
    val hand: List<HeartsCard> = emptyList(),
    val pendingPassCardIds: List<String> = emptyList(),
    val receivedPassCardIds: List<String> = emptyList(),
    val capturedHeartsCount: Int = 0,
    val capturedQueenOfSpades: Boolean = false,
    val capturedJackOfDiamonds: Boolean = false,
    val capturedQueenOfSpadesCount: Int = 0,
    val capturedJackOfDiamondsCount: Int = 0,
    val roundPenaltyPoints: Int = 0,
    val totalScore: Int = 0,
    val disconnectedBotTakeover: Boolean = false,
) {
    val effectiveIsBot: Boolean get() = isBot || disconnectedBotTakeover
    val hasSubmittedPass: Boolean get() = pendingPassCardIds.isNotEmpty()
    fun hasSubmittedPassFor(requiredCount: Int): Boolean = pendingPassCardIds.size == requiredCount
    val effectiveQueenCount: Int get() = if (capturedQueenOfSpadesCount > 0) capturedQueenOfSpadesCount else if (capturedQueenOfSpades) 1 else 0
    val effectiveJackCount: Int get() = if (capturedJackOfDiamondsCount > 0) capturedJackOfDiamondsCount else if (capturedJackOfDiamonds) 1 else 0
    val hasShotTheMoon: Boolean get() = capturedHeartsCount >= 13 && effectiveQueenCount >= 1

    fun hasShotTheMoonFor(variant: HeartsVariant): Boolean = when (variant) {
        HeartsVariant.CLASSIC -> capturedHeartsCount >= 13 && effectiveQueenCount >= 1
        HeartsVariant.CANCELLING -> capturedHeartsCount >= 26 && effectiveQueenCount >= 2
    }

    fun sortedHand(): List<HeartsCard> =
        hand.sortedWith(
            compareBy<HeartsCard> { it.suit.sortOrder }
                .thenBy { it.rank.strength }
                .thenBy { it.id },
        )
}

@Immutable
data class HeartsPlay(
    val seat: Int,
    val card: HeartsCard,
)

@Immutable
data class HeartsTrick(
    val index: Int,
    val leaderSeat: Int,
    val plays: List<HeartsPlay> = emptyList(),
    val winnerSeat: Int? = null,
    val wasAllCancelled: Boolean = false,
    val sweptKittyCount: Int = 0,
) {
    val leadSuit: HeartsSuit? get() = plays.firstOrNull()?.card?.suit
    val isComplete: Boolean get() = plays.size >= HeartsMatchState.SEAT_COUNT
    fun isCompleteFor(seatCount: Int): Boolean = plays.size >= seatCount

    /**
     * Indices into [plays] that cancelled each other out as identical (suit, rank) pairs in Cancelling Hearts.
     */
    fun cancelledIndices(isCancelling: Boolean): Set<Int> {
        if (!isCancelling || plays.size < 2) return emptySet()
        val grouped = mutableMapOf<String, MutableList<Int>>()
        plays.forEachIndexed { idx, play ->
            grouped.getOrPut(play.card.matchKey) { mutableListOf() }.add(idx)
        }
        val cancelled = mutableSetOf<Int>()
        grouped.values.forEach { indices ->
            val pairCount = (indices.size / 2) * 2
            for (i in 0 until pairCount) {
                cancelled += indices[i]
            }
        }
        return cancelled
    }

    fun survivingPlays(isCancelling: Boolean): List<HeartsPlay> {
        val cancelled = cancelledIndices(isCancelling)
        if (cancelled.isEmpty()) return plays
        return plays.filterIndexed { idx, _ -> idx !in cancelled }
    }
}

@Immutable
data class HeartsRoundSummary(
    val roundNumber: Int,
    val passDirection: HeartsPassDirection,
    val roundDeltas: List<Int>,
    val totalsAfter: List<Int>,
    val queenOfSpadesSeat: Int?,
    val jackOfDiamondsSeat: Int?,
    val moonShooterSeat: Int?,
    val moonResolution: HeartsMoonResolution = HeartsMoonResolution.NONE,
    val tieBreakerTriggered: Boolean = false,
    val queenOfSpadesSeats: List<Int> = emptyList(),
    val jackOfDiamondsSeats: List<Int> = emptyList(),
    val moonPoints: Int = HeartsMatchState.MOON_POINTS,
)

@Immutable
data class HeartsMatchState(
    val sessionId: String,
    val mode: HeartsPlayMode,
    val rules: HeartsRules,
    val roundNumber: Int = 1,
    val phase: HeartsPhase = HeartsPhase.PASSING,
    val passDirection: HeartsPassDirection = HeartsPassDirection.RIGHT,
    val players: List<HeartsPlayer>,
    val drawStock: List<HeartsCard> = emptyList(),
    val openingLeadCardId: String = HeartsCard.TWO_OF_CLUBS_ID,
    val currentSeat: Int = 0,
    val heartsBroken: Boolean = false,
    val currentTrick: HeartsTrick? = null,
    val completedTricks: List<HeartsTrick> = emptyList(),
    val lastTrick: HeartsTrick? = null,
    val withheldCards: List<HeartsCard> = emptyList(),
    val withheldTrickCount: Int = 0,
    val lastTrickWinnerSeat: Int? = null,
    val moonShooterSeat: Int? = null,
    val lastRoundSummary: HeartsRoundSummary? = null,
    val roundHistory: List<HeartsRoundSummary> = emptyList(),
    val winnerSeat: Int? = null,
    val revision: Int = 0,
    val updatedAtEpochMs: Long = 0L,
) {
    val seatCount: Int get() = players.size
    val isCancelling: Boolean get() = rules.isCancelling
    val passCardCount: Int get() = passCardCountFor(rules.variant, seatCount)

    val totalTricksPerHand: Int
        get() = if (isCancelling) {
            when (seatCount) {
                4 -> 26
                5 -> 20
                6 -> 17
                7 -> 15
                8 -> 13
                9 -> 12
                10 -> 10
                else -> 13
            }
        } else {
            when (seatCount) {
                2 -> 26
                3 -> 17
                5 -> 10
                else -> 13
            }
        }

    fun playerAt(seat: Int?): HeartsPlayer? =
        if (seat == null || seat !in players.indices) null else players[seat]

    fun seatOfPlayerId(playerId: String?): Int? =
        if (playerId.isNullOrBlank()) null else players.indexOfFirst { it.id == playerId }.takeIf { it >= 0 }

    /**
     * Resolves the winning play of a trick.
     * In Classic Hearts, the highest card of the led suit wins.
     * In Cancelling Hearts, identical (suit, rank) pairs cancel each other out first;
     * if NO uncancelled led-suit card survives, returns null (trick is withheld!).
     */
    fun trickWinner(plays: List<HeartsPlay>): HeartsPlay? {
        if (plays.isEmpty()) return null
        val leadSuit = plays.first().card.suit
        if (!isCancelling) {
            return plays
                .filter { it.card.suit == leadSuit }
                .maxByOrNull { it.card.rank.strength }
        }
        val trick = HeartsTrick(index = 0, leaderSeat = plays.first().seat, plays = plays)
        val surviving = trick.survivingPlays(isCancelling = true)
        return surviving
            .filter { it.card.suit == leadSuit }
            .maxByOrNull { it.card.rank.strength }
    }

    /** Lowest cumulative score leads in Hearts. */
    fun standingsOrder(): List<HeartsPlayer> =
        players.sortedWith(compareBy<HeartsPlayer> { it.totalScore }.thenBy { it.seat })

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS_CLASSIC = 5
        const val MIN_PLAYERS_CANCELLING = 4
        const val MAX_PLAYERS = 10
        const val DEFAULT_SEAT_COUNT = 4
        const val SEAT_COUNT = 4
        const val CARDS_PER_HAND = 13
        const val PASS_CARD_COUNT = 3
        const val MOON_POINTS = 26
        const val CANCELLING_MOON_POINTS = 52
        const val JACK_OF_DIAMONDS_BONUS = -10

        /**
         * Initial dealt hand size per player for any Hearts variant and player count.
         */
        fun dealtHandSizeFor(variant: HeartsVariant, seatCount: Int): Int = when (variant) {
            HeartsVariant.CLASSIC -> when (seatCount.coerceIn(MIN_PLAYERS, MAX_PLAYERS_CLASSIC)) {
                2 -> CARDS_PER_HAND // 13 dealt each (+ 26 in Draw Stock)
                3 -> 17             // 51 cards (2♦ removed)
                5 -> 10             // 50 cards (2♣ & 2♦ removed)
                else -> 13          // 4P: 52 cards
            }
            HeartsVariant.CANCELLING -> when (seatCount.coerceIn(MIN_PLAYERS_CANCELLING, MAX_PLAYERS)) {
                4 -> 26  // 104 cards
                5 -> 20  // 100 cards
                6 -> 17  // 102 cards
                7 -> 15  // 105 cards
                8 -> 13  // 104 cards
                9 -> 12  // 108 cards
                10 -> 10 // 100 cards
                else -> 13
            }
        }

        /**
         * Universal 23% pass-count formula extrapolated from classic 4-player Hearts (3 / 13 ≈ 23.1%)
         * to every Classic (2–5P) and Cancelling (4–10P) table size using half-up rounding:
         *   roundHalfUp(handSize * 0.23) = (handSize * 23 + 50) / 100
         *
         * Classic:    2P(13)->3, 3P(17, 3.91)->4, 4P(13, 2.99)->3, 5P(10, 2.30)->2
         * Cancelling: 4P(26, 5.98)->6, 5P(20, 4.60)->5, 6P(17, 3.91)->4,
         *             7P(15, 3.45)->3, 8P(13, 2.99)->3, 9P(12, 2.76)->3, 10P(10, 2.30)->2
         */
        fun passCardCountFor(variant: HeartsVariant, seatCount: Int): Int {
            val handSize = dealtHandSizeFor(variant, seatCount)
            return (((handSize * 23) + 50) / 100).coerceAtLeast(1)
        }
    }
}
