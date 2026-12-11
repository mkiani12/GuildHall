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

enum class HeartsRank(
    val id: String,
    val label: String,
    val strength: Int,
) {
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
        fun fromId(id: String?): HeartsRank? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
data class HeartsCard(
    val id: String,
    val suit: HeartsSuit,
    val rank: HeartsRank,
) {
    val isTwoOfClubs: Boolean get() = suit == HeartsSuit.CLUBS && rank == HeartsRank.TWO
    val isThreeOfClubs: Boolean get() = suit == HeartsSuit.CLUBS && rank == HeartsRank.THREE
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

    fun accessibilityLabelEn(): String = "${rank.nameEn} of ${suit.nameEn}"

    fun accessibilityLabelFa(): String = "${rank.nameFa} ${suit.nameFa}"

    companion object {
        const val TWO_OF_CLUBS_ID = "C_2"
        const val THREE_OF_CLUBS_ID = "C_3"
        const val TWO_OF_DIAMONDS_ID = "D_2"
        const val QUEEN_OF_SPADES_ID = "S_Q"
        const val JACK_OF_DIAMONDS_ID = "D_J"

        fun of(suit: HeartsSuit, rank: HeartsRank): HeartsCard =
            HeartsCard(id = "${suit.id}_${rank.id}", suit = suit, rank = rank)

        fun fullDeck(): List<HeartsCard> = HeartsSuit.entries.flatMap { suit ->
            HeartsRank.entries.map { rank -> of(suit, rank) }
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
) {
    LEFT("Pass Left", "پاس به چپ", "←"),
    RIGHT("Pass Right", "پاس به راست", "→"),
    ACROSS("Pass Across", "پاس به روبه‌رو", "↑"),
    HOLD("Hold (No Pass)", "بدون پاس (نگه‌داری)", "•"),
    ;

    /**
     * Target seat receiving the 3 passed cards around our counter-clockwise table (2–5 seats).
     */
    fun recipientSeat(fromSeat: Int, seatCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT): Int {
        val n = seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)
        return when (this) {
            HOLD -> fromSeat
            LEFT -> if (n == 2) (fromSeat + 1) % 2 else (fromSeat + n - 1) % n
            RIGHT -> (fromSeat + 1) % n
            ACROSS -> if (n == 2) (fromSeat + 1) % 2 else (fromSeat + 2) % n
        }
    }

    companion object {
        fun forRound(roundNumber: Int, seatCount: Int = HeartsMatchState.DEFAULT_SEAT_COUNT): HeartsPassDirection {
            val idx = (roundNumber - 1).coerceAtLeast(0)
            return when (seatCount.coerceIn(HeartsMatchState.MIN_PLAYERS, HeartsMatchState.MAX_PLAYERS)) {
                2 -> if (idx % 2 == 0) ACROSS else HOLD
                3 -> when (idx % 3) {
                    0 -> LEFT
                    1 -> RIGHT
                    else -> HOLD
                }
                else -> when (idx % 4) {
                    0 -> LEFT
                    1 -> RIGHT
                    2 -> ACROSS
                    else -> HOLD
                }
            }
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
) {
    companion object {
        const val DEFAULT_TARGET_SCORE = 100
        val PLAYER_COUNT_CHOICES = listOf(2, 3, 4, 5)
        val TARGET_SCORE_CHOICES = listOf(50, 75, 100)
        val DEFAULT = HeartsRules()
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
    val roundPenaltyPoints: Int = 0,
    val totalScore: Int = 0,
    val disconnectedBotTakeover: Boolean = false,
) {
    val effectiveIsBot: Boolean get() = isBot || disconnectedBotTakeover
    val hasSubmittedPass: Boolean get() = pendingPassCardIds.size == HeartsMatchState.PASS_CARD_COUNT
    val hasShotTheMoon: Boolean get() = capturedHeartsCount >= 13 && capturedQueenOfSpades

    fun sortedHand(): List<HeartsCard> =
        hand.sortedWith(
            compareBy<HeartsCard> { it.suit.sortOrder }
                .thenBy { it.rank.strength },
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
) {
    val leadSuit: HeartsSuit? get() = plays.firstOrNull()?.card?.suit
    val isComplete: Boolean get() = plays.size >= HeartsMatchState.SEAT_COUNT
    fun isCompleteFor(seatCount: Int): Boolean = plays.size >= seatCount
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
)

@Immutable
data class HeartsMatchState(
    val sessionId: String,
    val mode: HeartsPlayMode,
    val rules: HeartsRules,
    val roundNumber: Int = 1,
    val phase: HeartsPhase = HeartsPhase.PASSING,
    val passDirection: HeartsPassDirection = HeartsPassDirection.LEFT,
    val players: List<HeartsPlayer>,
    val drawStock: List<HeartsCard> = emptyList(),
    val openingLeadCardId: String = HeartsCard.TWO_OF_CLUBS_ID,
    val currentSeat: Int = 0,
    val heartsBroken: Boolean = false,
    val currentTrick: HeartsTrick? = null,
    val completedTricks: List<HeartsTrick> = emptyList(),
    val lastTrick: HeartsTrick? = null,
    val moonShooterSeat: Int? = null,
    val lastRoundSummary: HeartsRoundSummary? = null,
    val roundHistory: List<HeartsRoundSummary> = emptyList(),
    val winnerSeat: Int? = null,
    val revision: Int = 0,
    val updatedAtEpochMs: Long = 0L,
) {
    val seatCount: Int get() = players.size

    val totalTricksPerHand: Int
        get() = when (seatCount) {
            2 -> 26
            3 -> 17
            5 -> 10
            else -> 13
        }

    fun playerAt(seat: Int?): HeartsPlayer? =
        if (seat == null || seat !in players.indices) null else players[seat]

    fun seatOfPlayerId(playerId: String?): Int? =
        if (playerId.isNullOrBlank()) null else players.indexOfFirst { it.id == playerId }.takeIf { it >= 0 }

    fun trickWinner(plays: List<HeartsPlay>): HeartsPlay? {
        if (plays.isEmpty()) return null
        val leadSuit = plays.first().card.suit
        return plays
            .filter { it.card.suit == leadSuit }
            .maxByOrNull { it.card.rank.strength }
    }

    /** Lowest cumulative score leads in Hearts. */
    fun standingsOrder(): List<HeartsPlayer> =
        players.sortedWith(compareBy<HeartsPlayer> { it.totalScore }.thenBy { it.seat })

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 5
        const val DEFAULT_SEAT_COUNT = 4
        const val SEAT_COUNT = 4
        const val CARDS_PER_HAND = 13
        const val PASS_CARD_COUNT = 3
        const val MOON_POINTS = 26
        const val JACK_OF_DIAMONDS_BONUS = -10
    }
}
