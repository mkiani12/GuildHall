package com.example.games.hokm.model

import androidx.compose.runtime.Immutable

/**
 * Classic four-player Persian Hokm (حُکم) domain models.
 *
 * Fixed 2v2 partnerships sit across the table:
 * - Team 0 (Team A): Seats 0 & 2 (South & North)
 * - Team 1 (Team B): Seats 1 & 3 (East & West)
 */
enum class HokmSuit(
    val id: String,
    val symbol: String,
    val nameEn: String,
    val nameFa: String,
    val sortOrder: Int,
) {
    SPADES("S", "♠", "Spades", "پیک", 0),
    HEARTS("H", "♥", "Hearts", "دل", 1),
    CLUBS("C", "♣", "Clubs", "گشنیز", 2),
    DIAMONDS("D", "♦", "Diamonds", "خشت", 3),
    ;

    val isRed: Boolean
        get() = this == HEARTS || this == DIAMONDS

    companion object {
        fun fromId(id: String?): HokmSuit? = entries.firstOrNull { it.id == id }
    }
}

enum class HokmRank(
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

    /** Inverted strength for Naras (نرس — 2 is highest, Ace is lowest). */
    val narasStrength: Int
        get() = 16 - strength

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
        fun fromId(id: String?): HokmRank? = entries.firstOrNull { it.id == id }
    }
}

/**
 * Trump declaration chosen by Hakem from their first 5 cards.
 * Supports the 4 classic suits plus optional Saras (No Trump, Ace High) and Naras (No Trump, 2 High).
 */
enum class HokmTrumpMode(
    val id: String,
    val suit: HokmSuit?,
    val symbol: String,
    val titleEn: String,
    val titleFa: String,
) {
    SPADES("S", HokmSuit.SPADES, "♠", "Spades", "پیک"),
    HEARTS("H", HokmSuit.HEARTS, "♥", "Hearts", "دل"),
    DIAMONDS("D", HokmSuit.DIAMONDS, "♦", "Diamonds", "خشت"),
    CLUBS("C", HokmSuit.CLUBS, "♣", "Clubs", "گشنیز"),
    SARAS("SARAS", null, "↑", "Saras", "سرس"),
    NARAS("NARAS", null, "↓", "Naras", "نرس"),
    ;

    val isNoTrump: Boolean get() = suit == null
    val isNaras: Boolean get() = this == NARAS
    val isSaras: Boolean get() = this == SARAS

    companion object {
        val CLASSIC_SUITS: List<HokmTrumpMode> = listOf(SPADES, HEARTS, CLUBS, DIAMONDS)
        fun fromId(id: String?): HokmTrumpMode? = entries.firstOrNull { it.id == id }
        fun fromSuit(suit: HokmSuit): HokmTrumpMode = when (suit) {
            HokmSuit.SPADES -> SPADES
            HokmSuit.HEARTS -> HEARTS
            HokmSuit.DIAMONDS -> DIAMONDS
            HokmSuit.CLUBS -> CLUBS
        }
    }
}

@Immutable
data class HokmCard(
    val id: String,
    val suit: HokmSuit,
    val rank: HokmRank,
) {
    fun effectiveStrength(trumpMode: HokmTrumpMode?): Int =
        if (trumpMode == HokmTrumpMode.NARAS) rank.narasStrength else rank.strength

    fun accessibilityLabelEn(): String = "${rank.nameEn} of ${suit.nameEn}"

    fun accessibilityLabelFa(): String = "${rank.nameFa} ${suit.nameFa}"

    companion object {
        fun of(suit: HokmSuit, rank: HokmRank): HokmCard =
            HokmCard(id = "${suit.id}_${rank.id}", suit = suit, rank = rank)

        fun fullDeck(): List<HokmCard> = HokmSuit.entries.flatMap { suit ->
            HokmRank.entries.map { rank -> of(suit, rank) }
        }
    }
}

enum class HokmDifficulty(val labelEn: String, val labelFa: String) {
    EASY("Easy", "آسان"),
    MEDIUM("Medium", "متوسط"),
    HARD("Hard", "سخت"),
}

enum class HokmPlayMode {
    PASS_AND_PLAY,
    NEARBY,
    ONLINE,
}

enum class HokmPhase {
    HAKEM_SELECTION,
    TRUMP_SELECTION,
    PLAYING,
    BAAM_DECISION,
    HAND_SUMMARY,
    MATCH_OVER,
}

enum class HokmHandOutcome {
    NORMAL,
    KOT,
    HAKEM_KOTI,
    BAAM,
    PAR_BAAM,
    FAILED_BAAM,
}

@Immutable
data class HokmRules(
    val targetScore: Int = DEFAULT_TARGET_SCORE,
    val allowNoTrumpModes: Boolean = false,
    val allowBaamPush: Boolean = true,
    val botDifficulty: HokmDifficulty = HokmDifficulty.MEDIUM,
    val deckSkinId: String = "GILDED_PARLOR",
) {
    val allowedTrumpModes: List<HokmTrumpMode>
        get() = if (allowNoTrumpModes) {
            HokmTrumpMode.entries
        } else {
            HokmTrumpMode.CLASSIC_SUITS
        }

    companion object {
        const val DEFAULT_TARGET_SCORE = 7
        val TARGET_SCORE_CHOICES = listOf(3, 5, 7)
        val DEFAULT = HokmRules()
    }
}

@Immutable
data class HokmSeatDraft(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HokmDifficulty = HokmDifficulty.MEDIUM,
)

@Immutable
data class HokmLobbyConfig(
    val rules: HokmRules = HokmRules.DEFAULT,
    val seats: List<HokmSeatDraft>,
    val mode: HokmPlayMode = HokmPlayMode.PASS_AND_PLAY,
)

@Immutable
data class HokmPlayer(
    val seat: Int,
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HokmDifficulty = HokmDifficulty.MEDIUM,
    val teamId: Int = seat % 2,
    val hand: List<HokmCard> = emptyList(),
    val disconnectedBotTakeover: Boolean = false,
) {
    val effectiveIsBot: Boolean get() = isBot || disconnectedBotTakeover

    fun sortedHand(trumpMode: HokmTrumpMode?): List<HokmCard> =
        hand.sortedWith(
            compareBy<HokmCard> { it.suit.sortOrder }
                .thenByDescending { it.effectiveStrength(trumpMode) },
        )
}

@Immutable
data class HokmAceDrawCard(
    val seat: Int,
    val card: HokmCard,
)

@Immutable
data class HokmPlay(
    val seat: Int,
    val card: HokmCard,
)

@Immutable
data class HokmTrick(
    val index: Int,
    val leaderSeat: Int,
    val plays: List<HokmPlay> = emptyList(),
    val winnerSeat: Int? = null,
) {
    val leadSuit: HokmSuit? get() = plays.firstOrNull()?.card?.suit
    val isComplete: Boolean get() = plays.size >= 4
}

@Immutable
data class HokmRoundSummary(
    val roundNumber: Int,
    val hakemSeat: Int,
    val trumpMode: HokmTrumpMode,
    val winningTeam: Int,
    val teamATricks: Int,
    val teamBTricks: Int,
    val outcome: HokmHandOutcome,
    val pointsAwarded: Int,
    val teamAScoreAfter: Int,
    val teamBScoreAfter: Int,
    val nextHakemSeat: Int,
)

@Immutable
data class HokmMatchState(
    val sessionId: String,
    val mode: HokmPlayMode,
    val rules: HokmRules,
    val roundNumber: Int = 1,
    val phase: HokmPhase = HokmPhase.HAKEM_SELECTION,
    val players: List<HokmPlayer>,
    val hakemSeat: Int = 0,
    val currentSeat: Int = 0,
    val trumpMode: HokmTrumpMode? = null,
    val hakemDrawCards: List<HokmAceDrawCard> = emptyList(),
    val pendingDealHands: List<List<HokmCard>> = emptyList(),
    val currentTrick: HokmTrick? = null,
    val completedTricks: List<HokmTrick> = emptyList(),
    val lastTrick: HokmTrick? = null,
    val teamTricks: List<Int> = listOf(0, 0),
    val teamScores: List<Int> = listOf(0, 0),
    val baamPursuitActive: Boolean = false,
    val baamPursuitTeam: Int? = null,
    val baamDecisionSeat: Int? = null,
    val lastRoundSummary: HokmRoundSummary? = null,
    val roundHistory: List<HokmRoundSummary> = emptyList(),
    val winnerTeam: Int? = null,
    val revision: Int = 0,
    val updatedAtEpochMs: Long = 0L,
) {
    val seatCount: Int get() = players.size
    val hakem: HokmPlayer? get() = players.getOrNull(hakemSeat)
    val hakemTeam: Int get() = hakemSeat % 2

    fun playerAt(seat: Int?): HokmPlayer? =
        if (seat == null || seat !in players.indices) null else players[seat]

    fun seatOfPlayerId(playerId: String?): Int? =
        if (playerId.isNullOrBlank()) null else players.indexOfFirst { it.id == playerId }.takeIf { it >= 0 }

    fun teamScore(teamId: Int): Int = teamScores.getOrElse(teamId) { 0 }
    fun teamTrickCount(teamId: Int): Int = teamTricks.getOrElse(teamId) { 0 }

    fun trickWinner(plays: List<HokmPlay>): HokmPlay? {
        if (plays.isEmpty()) return null
        val leadSuit = plays.first().card.suit
        val trumpSuit = trumpMode?.suit
        return plays.maxWithOrNull(
            compareBy<HokmPlay> { play ->
                val c = play.card
                when {
                    trumpSuit != null && c.suit == trumpSuit -> 500 + c.effectiveStrength(trumpMode)
                    c.suit == leadSuit -> 100 + c.effectiveStrength(trumpMode)
                    else -> 0
                }
            },
        )
    }

    companion object {
        const val SEAT_COUNT = 4
        const val INITIAL_DEAL_CARDS = 5
        const val FULL_HAND_CARDS = 13
        const val TRICKS_TO_WIN_HAND = 7
        const val TOTAL_TRICKS_IN_HAND = 13
        const val NORMAL_WIN_POINTS = 1
        const val KOT_POINTS = 2
        const val HAKEM_KOTI_POINTS = 3
    }
}
