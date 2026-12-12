package com.example.games.haftkhabis.model

/**
 * Standard 4 French suits used in Haft Khabis Royal (هفت خبیث سلطنتی).
 */
enum class HaftKhabisSuit(
    val symbol: String,
    val titleEn: String,
    val titleFa: String,
    val isRed: Boolean,
) {
    CLUBS("♣", "Clubs", "گشنیز", false),
    DIAMONDS("♦", "Diamonds", "خشت", true),
    SPADES("♠", "Spades", "پیک", false),
    HEARTS("♥", "Hearts", "دل", true),
}

/**
 * Standard 13 ranks with Haft Khabis special powers & classic penalty values for Points Mode.
 */
enum class HaftKhabisRank(
    val code: String,
    val labelEn: String,
    val labelFa: String,
    val sortOrder: Int,
    val penaltyPoints: Int,
) {
    TWO("2", "2", "۲", 2, 10),
    THREE("3", "3", "۳", 3, 3),
    FOUR("4", "4", "۴", 4, 4),
    FIVE("5", "5", "۵", 5, 5),
    SIX("6", "6", "۶", 6, 6),
    SEVEN("7", "7", "۷", 7, 15),
    EIGHT("8", "8", "۸", 8, 10),
    NINE("9", "9", "۹", 9, 9),
    TEN("10", "10", "۱۰", 10, 10),
    JACK("J", "J", "سرباز", 11, 20),
    QUEEN("Q", "Q", "بی‌بی", 12, 10),
    KING("K", "K", "شاه", 13, 10),
    ACE("A", "A", "آس", 14, 10),
    ;

    val isSpecial: Boolean
        get() = this == TWO || this == SEVEN || this == EIGHT || this == TEN || this == JACK || this == ACE

    companion object {
        fun fromCode(code: String): HaftKhabisRank? = entries.firstOrNull { it.code == code }
    }
}

data class HaftKhabisCard(
    val suit: HaftKhabisSuit,
    val rank: HaftKhabisRank,
) {
    val id: String get() = "${suit.name}_${rank.code}"
    val isSpecial: Boolean get() = rank.isSpecial
    val penaltyPoints: Int get() = rank.penaltyPoints

    fun accessibilityLabelEn(): String = "${rank.labelEn} of ${suit.titleEn}"
    fun accessibilityLabelFa(): String = "${rank.labelFa} ${suit.titleFa}"

    companion object {
        fun fullDeck(): List<HaftKhabisCard> = buildList(52) {
            for (suit in HaftKhabisSuit.entries) {
                for (rank in HaftKhabisRank.entries) {
                    add(HaftKhabisCard(suit = suit, rank = rank))
                }
            }
        }

        fun fromId(id: String): HaftKhabisCard? {
            val idx = id.lastIndexOf('_')
            if (idx <= 0 || idx >= id.lastIndex) return null
            val suit = HaftKhabisSuit.entries.firstOrNull { it.name == id.substring(0, idx) } ?: return null
            val rank = HaftKhabisRank.fromCode(id.substring(idx + 1)) ?: return null
            return HaftKhabisCard(suit, rank)
        }
    }
}

enum class HaftKhabisPlayMode {
    PASS_AND_PLAY,
    NEARBY,
    ONLINE,
}

enum class HaftKhabisDifficulty {
    EASY,
    MEDIUM,
    HARD,
}

enum class HaftKhabisMatchMode(val targetPoints: Int) {
    SINGLE_ROUND(0),
    POINTS_100(100),
    POINTS_200(200),
}

enum class HaftKhabisPhase {
    PLAYING,
    CHOOSE_SUIT,
    CHOOSE_TARGET,
    ROUND_SUMMARY,
    MATCH_OVER,
}

enum class HaftKhabisEventKind {
    NONE,
    SEVEN_STACKED,
    SEVEN_PENALTY_DRAWN,
    TWO_TARGETED,
    EIGHT_BONUS,
    TEN_REVERSED,
    ACE_SKIPPED,
    JACK_SUIT_CHANGED,
    TAK_KART_DECLARED,
    TAK_KART_CAUGHT,
    STOCK_RESHUFFLED,
}

data class HaftKhabisLastEvent(
    val kind: HaftKhabisEventKind = HaftKhabisEventKind.NONE,
    val actorSeat: Int? = null,
    val targetSeat: Int? = null,
    val detailValue: Int = 0,
    val chosenSuit: HaftKhabisSuit? = null,
)

data class HaftKhabisRules(
    val playerCount: Int = HaftKhabisMatchState.DEFAULT_SEAT_COUNT,
    val matchMode: HaftKhabisMatchMode = HaftKhabisMatchMode.SINGLE_ROUND,
    val botDifficulty: HaftKhabisDifficulty = HaftKhabisDifficulty.MEDIUM,
) {
    val isPointsMode: Boolean get() = matchMode != HaftKhabisMatchMode.SINGLE_ROUND
    val targetPoints: Int get() = matchMode.targetPoints

    companion object {
        val DEFAULT = HaftKhabisRules()
        val PLAYER_COUNT_CHOICES = listOf(2, 3, 4, 5)
    }
}

data class HaftKhabisSeatDraft(
    val seat: Int,
    val playerId: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HaftKhabisDifficulty = HaftKhabisDifficulty.MEDIUM,
)

data class HaftKhabisLobbyConfig(
    val mode: HaftKhabisPlayMode,
    val rules: HaftKhabisRules,
    val seats: List<HaftKhabisSeatDraft>,
)

data class HaftKhabisPlayer(
    val seat: Int,
    val playerId: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val difficulty: HaftKhabisDifficulty = HaftKhabisDifficulty.MEDIUM,
    val connected: Boolean = true,
    val botTakeoverActive: Boolean = false,
    val hand: List<HaftKhabisCard> = emptyList(),
    val totalPoints: Int = 0,
    val roundsWon: Int = 0,
    val takKartArmed: Boolean = false,
    val takKartDeclared: Boolean = false,
    val takKartVulnerable: Boolean = false,
    val catchesMade: Int = 0,
    val sevenStacksPlayed: Int = 0,
    val maxSevenPenaltySurvived: Int = 0,
    val jacksPlayed: Int = 0,
    val twosTargeted: Int = 0,
) {
    val effectiveIsBot: Boolean get() = isBot || botTakeoverActive

    fun sortedHand(): List<HaftKhabisCard> =
        hand.sortedWith(compareBy<HaftKhabisCard> { it.suit.ordinal }.thenBy { it.rank.sortOrder })
}

data class HaftKhabisRoundSummary(
    val roundNumber: Int,
    val winnerSeat: Int,
    val roundPenalties: List<Int>,
    val totalsAfter: List<Int>,
    val winningCardId: String?,
    val maxSevenStackReached: Int = 0,
)

data class HaftKhabisMatchState(
    val sessionId: String,
    val mode: HaftKhabisPlayMode,
    val rules: HaftKhabisRules,
    val players: List<HaftKhabisPlayer>,
    val phase: HaftKhabisPhase = HaftKhabisPhase.PLAYING,
    val roundNumber: Int = 1,
    val currentSeat: Int = 0,
    val direction: Int = 1, // +1 clockwise, -1 counter-clockwise
    val drawStock: List<HaftKhabisCard> = emptyList(),
    val discardPile: List<HaftKhabisCard> = emptyList(),
    val activeSuit: HaftKhabisSuit = HaftKhabisSuit.SPADES,
    val pendingDrawPenalty: Int = 0,
    val bonusPlayActive: Boolean = false,
    val drawnPlayableCardId: String? = null,
    val pendingActorSeat: Int? = null,
    val maxSevenStackThisMatch: Int = 0,
    val maxSevenStackThisRound: Int = 0,
    val lastEvent: HaftKhabisLastEvent = HaftKhabisLastEvent(),
    val lastPlayedBySeat: Int? = null,
    val roundHistory: List<HaftKhabisRoundSummary> = emptyList(),
    val lastRoundSummary: HaftKhabisRoundSummary? = null,
    val winnerSeat: Int? = null,
    val stateVersion: Long = 1L,
    val shuffleCounter: Int = 1,
) {
    val seatCount: Int get() = players.size
    val topDiscard: HaftKhabisCard? get() = discardPile.lastOrNull()
    val isClockwise: Boolean get() = direction >= 0

    fun playerAt(seat: Int?): HaftKhabisPlayer? =
        if (seat == null) null else players.getOrNull(seat)

    fun nextSeatFrom(seat: Int, steps: Int = 1): Int {
        val n = seatCount.coerceAtLeast(1)
        val delta = (direction * steps) % n
        return ((seat + delta) % n + n) % n
    }

    /** Standings ranked best-first: lowest cumulative points wins; ties broken by rounds won. */
    fun standingsOrder(): List<HaftKhabisPlayer> =
        players.sortedWith(
            compareBy<HaftKhabisPlayer> { it.totalPoints }
                .thenByDescending { it.roundsWon }
                .thenBy { it.hand.size }
                .thenBy { it.seat },
        )

    companion object {
        const val MIN_PLAYERS = 2
        const val MAX_PLAYERS = 5
        const val DEFAULT_SEAT_COUNT = 4
        const val INITIAL_HAND_SIZE = 7
        const val SEVEN_STACK_INCREMENT = 2
        const val TAK_KART_CATCH_PENALTY = 2
    }
}
