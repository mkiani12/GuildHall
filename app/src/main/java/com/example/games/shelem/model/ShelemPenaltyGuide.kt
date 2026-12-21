package com.example.games.shelem.model

/**
 * Pure scoring-side and penalty helper for the Shelem score ribbon.
 *
 * The formulas here mirror ShelemEngine.finishHand exactly:
 *  - a simple failed contract loses the bid; a failed Super Shelem (slam)
 *    loses the full table total;
 *  - a double negative doubles that loss again whenever the defending side
 *    earns strictly more than half of all table points (e.g. 105+ out of 200
 *    in 4P Jokers, 85+ out of 165 in 4P Classic, 115+ out of 220 in 3P Jokers,
 *    and 110+ out of 215 in 5P);
 *  - Super Shelem always doubles below half on every table, including 5P Solo;
 *    for other contracts 3P needs a bid of 110+ and 5P Solo stays exempt.
 *
 * This file is deliberately free of Compose/Android imports and of copy:
 * labels live in ShelemStringBundle, so the ribbon stays testable on the JVM.
 */
enum class ShelemSideRole(val labelEn: String, val labelFa: String) {
    DECLARING("Declaring", "حاکم"),
    DEFENDING("Defending", "مدافع"),

    /** Used before a declarer exists: the current highest bidder. */
    LEADING_BID("Leading bid", "تعهد پیشرو"),

    /** Used before a declarer exists: every other seat. */
    FIELD("Field", "میدان"),
}

enum class ShelemPenaltyArmedRule(val labelEn: String, val labelFa: String) {
    NONE("No double", "بدون دوبرابر"),
    DEFENDERS_AT_OR_ABOVE("Defenders at or above", "مدافعان برابر یا بالاتر"),
    DECLARER_BELOW("Declarer below", "حاکم کمتر از"),
}

enum class ShelemPenaltyZoneKind(val labelEn: String, val labelFa: String) {
    SIMPLE("Simple", "ساده"),
    DOUBLE("Double", "دوبرابر"),
}

/**
 * One penalty zone on the ribbon. [amount] is always a positive magnitude;
 * the ribbon draws it with a minus sign.
 */
data class ShelemPenaltyZone(
    val kind: ShelemPenaltyZoneKind,
    val amount: Int,
    val applied: Boolean = false,
) {
    val signedAmount: Int
        get() = -amount
}

/**
 * One half of the score ribbon. In four-player [memberScores] is empty on
 * purpose: both seats share one team score, so only [headline] is shown.
 * In three-/five-player it is aligned with [seats] because each player owns
 * an individual cumulative score.
 */
data class ShelemSideStanding(
    val role: ShelemSideRole?,
    val seats: List<Int>,
    val headline: Int,
    val memberScores: List<Int> = emptyList(),
) {
    val isDeclaring: Boolean
        get() = role == ShelemSideRole.DECLARING

    val isDefending: Boolean
        get() = role == ShelemSideRole.DEFENDING

    /** True when the ribbon should not draw a declaring/defending badge yet. */
    val isNeutral: Boolean
        get() = role == null

    val isEmpty: Boolean
        get() = seats.isEmpty()

    fun scoreFor(seat: Int): Int? {
        val index = seats.indexOf(seat)
        if (index < 0) return null
        return memberScores.getOrNull(index) ?: headline
    }
}

data class ShelemSideLedger(
    val left: ShelemSideStanding,
    val right: ShelemSideStanding,
) {
    val allSeats: List<Int>
        get() = left.seats + right.seats

    val declaringSeats: List<Int>
        get() = when {
            left.isDeclaring -> left.seats
            right.isDeclaring -> right.seats
            else -> emptyList()
        }
}

/**
 * Derived, state-only view of the current hand's penalty ladder.
 *
 * [bid] is the highest bid (0 during the opening). [zones] is empty while
 * nobody has bid. [threshold] is the static card-point limit printed on the
 * ribbon; [thresholdSide] says which half owns it. Nothing here observes
 * live trick points: the marker moves only when the engine scores the hand.
 */
data class ShelemPenaltyGuide(
    val playerCount: ShelemPlayerCount,
    val bid: Int,
    val tableTotal: Int,
    val slamBid: Int,
    val slam: Boolean,
    val simplePenalty: Int,
    val doublePenalty: Int,
    val doubleEnabled: Boolean,
    val armedRule: ShelemPenaltyArmedRule,
    val threshold: Int?,
    val thresholdSide: ShelemSideRole?,
    val zones: List<ShelemPenaltyZone> = emptyList(),
) {
    val hasPenalty: Boolean
        get() = bid > 0

    /** Largest zone amount on the track (double when allowed, simple otherwise). */
    val scaleMax: Int
        get() = zones.lastOrNull()?.amount ?: 0

    /** True when this hand is the Super Shelem (all-points) contract. */
    val isSlamContract: Boolean
        get() = slam

    fun appliedZoneKind(doubleNegative: Boolean): ShelemPenaltyZoneKind? {
        if (!hasPenalty) return null
        return if (doubleNegative && doubleEnabled) {
            ShelemPenaltyZoneKind.DOUBLE
        } else {
            ShelemPenaltyZoneKind.SIMPLE
        }
    }

    /** The zone the hand's outcome will land in, or null before any bid. */
    fun zoneFor(doubleNegative: Boolean): ShelemPenaltyZone? {
        val kind = appliedZoneKind(doubleNegative) ?: return null
        return zones.firstOrNull { it.kind == kind }
    }

    fun penaltyMagnitude(doubleNegative: Boolean): Int =
        zoneFor(doubleNegative)?.amount ?: 0

    /** Zones with the `applied` flag set for the given outcome. */
    fun zonesAt(doubleNegative: Boolean): List<ShelemPenaltyZone> {
        val applied = appliedZoneKind(doubleNegative)
        return zones.map { it.copy(applied = it.kind == applied) }
    }

    /**
     * Whether the static card-point condition arms the double. Callers must
     * still require the contract to have failed; [isDoubleNegative] does both.
     */
    fun armsDouble(declaringCardPoints: Int, defendingCardPoints: Int): Boolean {
        if (!hasPenalty || !doubleEnabled) return false
        val limit = threshold ?: return false
        return when (armedRule) {
            ShelemPenaltyArmedRule.NONE -> false
            ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE ->
                defendingCardPoints >= limit
            ShelemPenaltyArmedRule.DECLARER_BELOW ->
                declaringCardPoints < limit
        }
    }

    fun isDoubleNegative(
        contractMade: Boolean,
        declaringCardPoints: Int,
        defendingCardPoints: Int,
    ): Boolean = !contractMade && armsDouble(declaringCardPoints, defendingCardPoints)

    companion object {

        fun derive(
            rules: ShelemRules,
            bid: Int,
            solo: Boolean = false,
        ): ShelemPenaltyGuide {
            val safeBid = bid.coerceAtLeast(0)
            val slam = safeBid > 0 && safeBid == rules.slamBid
            val simple = when {
                safeBid == 0 -> 0
                slam -> rules.totalPoints
                else -> safeBid
            }
            // Super Shelem always doubles below half (including 5P Solo).
            // Other contracts: 4P teams, 5P partnered sides, and 3P bids 110+.
            val doubleEnabled = rules.doubleNegativeEnabled && (
                slam || when (rules.playerCount) {
                    ShelemPlayerCount.FOUR -> true
                    ShelemPlayerCount.THREE -> safeBid >=
                        ShelemRules.THREE_PLAYER_DOUBLE_NEGATIVE_MINIMUM_BID
                    ShelemPlayerCount.FIVE -> !solo
                }
            )
            val double = if (doubleEnabled) simple * 2 else simple
            val zones = when {
                safeBid == 0 -> emptyList()
                doubleEnabled -> listOf(
                    ShelemPenaltyZone(ShelemPenaltyZoneKind.SIMPLE, simple),
                    ShelemPenaltyZone(ShelemPenaltyZoneKind.DOUBLE, double),
                )
                else -> listOf(
                    ShelemPenaltyZone(ShelemPenaltyZoneKind.SIMPLE, simple),
                )
            }
            val armedRule = if (!doubleEnabled) {
                ShelemPenaltyArmedRule.NONE
            } else {
                ShelemPenaltyArmedRule.DEFENDERS_AT_OR_ABOVE
            }
            val threshold = if (!doubleEnabled) {
                null
            } else {
                rules.doubleNegativeDefendingThreshold
            }
            val thresholdSide = if (!doubleEnabled) {
                null
            } else {
                ShelemSideRole.DEFENDING
            }
            return ShelemPenaltyGuide(
                playerCount = rules.playerCount,
                bid = safeBid,
                tableTotal = rules.totalPoints,
                slamBid = rules.slamBid,
                slam = slam,
                simplePenalty = simple,
                doublePenalty = double,
                doubleEnabled = doubleEnabled,
                armedRule = armedRule,
                threshold = threshold,
                thresholdSide = thresholdSide,
                zones = zones,
            )
        }

        fun derive(state: ShelemMatchState): ShelemPenaltyGuide =
            derive(
                rules = state.rules,
                bid = state.bidding?.highestBid ?: 0,
                solo = state.solo,
            )

        /**
         * Builds the two cumulative halves the ribbon shows.
         *
         * Four-player tables always map left to fixed team 0 (seats 0 and 2)
         * and right to fixed team 1 (seats 1 and 3), using [ShelemMatchState.teamScores].
         * Three-/five-player tables rotate sides each hand, so they map the
         * declaring seats left and everyone else right, and use the best
         * individual [ShelemMatchState.seatScores] as each half's headline.
         * Before a declarer exists the highest bidder leads the left half and
         * the field fills the right; no false declaring badge is shown.
         */
        fun sides(state: ShelemMatchState): ShelemSideLedger {
            val rules = state.rules
            val seatCount = state.seatCount
            fun scoreOf(seat: Int): Int = state.seatScore(seat)

            return when (rules.playerCount) {
                ShelemPlayerCount.FOUR -> {
                    val teamZeroSeats = state.players
                        .filter { it.teamId == 0 }
                        .map { it.seat }
                        .sorted()
                    val teamOneSeats = state.players
                        .filter { it.teamId != 0 }
                        .map { it.seat }
                        .sorted()
                    val declaringTeam = state.declaringTeam
                    fun roleFor(team: Int): ShelemSideRole? = when {
                        declaringTeam == null -> null
                        declaringTeam == team -> ShelemSideRole.DECLARING
                        else -> ShelemSideRole.DEFENDING
                    }
                    ShelemSideLedger(
                        left = ShelemSideStanding(
                            role = roleFor(0),
                            seats = teamZeroSeats,
                            headline = state.teamScore(0),
                        ),
                        right = ShelemSideStanding(
                            role = roleFor(1),
                            seats = teamOneSeats,
                            headline = state.teamScore(1),
                        ),
                    )
                }

                ShelemPlayerCount.THREE,
                ShelemPlayerCount.FIVE,
                -> {
                    fun standing(
                        role: ShelemSideRole,
                        seats: List<Int>,
                    ): ShelemSideStanding = ShelemSideStanding(
                        role = role,
                        seats = seats,
                        headline = seats.maxOfOrNull(::scoreOf) ?: 0,
                        memberScores = seats.map(::scoreOf),
                    )

                    val declarerSeat = state.declarerSeat
                    if (declarerSeat != null && declarerSeat in 0 until seatCount) {
                        // The engine leaves every 3p/5p seat on teamId 0 until
                        // the partner accepts (assignPartnership), while the
                        // declarer already owns declaringTeam 0. Reading teamId
                        // here would put all seats on the declaring half.
                        val declaringSeats = buildList {
                            add(declarerSeat)
                            val partner = state.partnerSeat
                            if (!state.solo && partner != null && partner != declarerSeat) {
                                add(partner)
                            }
                        }.sorted()
                        val defendingSeats = (0 until seatCount)
                            .filter { it !in declaringSeats }
                        ShelemSideLedger(
                            left = standing(ShelemSideRole.DECLARING, declaringSeats),
                            right = standing(ShelemSideRole.DEFENDING, defendingSeats),
                        )
                    } else {
                        val leadingBidder = state.bidding?.highestBidderSeat
                            ?.takeIf { it in 0 until seatCount }
                        val leadingSeats = listOfNotNull(leadingBidder)
                        val fieldSeats = (0 until seatCount).filter { it !in leadingSeats }
                        ShelemSideLedger(
                            left = standing(ShelemSideRole.LEADING_BID, leadingSeats),
                            right = standing(ShelemSideRole.FIELD, fieldSeats),
                        )
                    }
                }
            }
        }
    }
}
