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

    /** A lead only counts as protected once it is worth more than one small round. */
    private const val LEAD_MARGIN = 100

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

    /**
     * Public standings used only by the individual 3P/5P endgame.
     *
     * Four-player partners share one score, so there is no "other player is about to win"
     * problem there; this returns [individual] = false and callers keep the old behaviour.
     */
    data class EndgameStandings(
        val individual: Boolean,
        val botScore: Int,
        val maxRivalSeat: Int?,
        val maxRivalScore: Int,
        val botFrozen: Boolean,
        val botNearWin: Boolean,
        val botLeading: Boolean,
        val rivalDanger: Boolean,
        val closeRivalSeats: List<Int>,
        val freezeThreshold: Int,
        val targetScore: Int,
        val showdown: Boolean,
    )

    fun endgameStandings(state: ShelemMatchState, seat: Int): EndgameStandings {
        val individual = state.usesIndividualScores()
        if (!individual) {
            return EndgameStandings(
                individual = false,
                botScore = 0,
                maxRivalSeat = null,
                maxRivalScore = 0,
                botFrozen = false,
                botNearWin = false,
                botLeading = false,
                rivalDanger = false,
                closeRivalSeats = emptyList(),
                freezeThreshold = state.rules.freezeThreshold,
                targetScore = state.rules.targetScore,
                showdown = false,
            )
        }
        val scores = state.players.associate { it.seat to state.seatScore(it.seat) }
        val botScore = scores[seat] ?: 0
        val rivals = scores.filterKeys { it != seat }
        val maxRival = rivals.maxByOrNull { it.value }
        val freeze = state.rules.freezeThreshold
        val close = rivals.filterValues { it >= freeze }.keys.sorted()
        val botFrozen = state.isSeatFrozen(seat)
        val botNearWin = botScore >= freeze
        return EndgameStandings(
            individual = true,
            botScore = botScore,
            maxRivalSeat = maxRival?.key,
            maxRivalScore = maxRival?.value ?: 0,
            botFrozen = botFrozen,
            botNearWin = botNearWin,
            botLeading = botScore >= (maxRival?.value ?: 0) + LEAD_MARGIN,
            rivalDanger = maxRival != null && maxRival.value >= freeze,
            closeRivalSeats = close,
            freezeThreshold = freeze,
            targetScore = state.rules.targetScore,
            showdown = botFrozen || botNearWin || (maxRival != null && maxRival.value >= freeze),
        )
    }

    /**
     * How the individual endgame changes an auction decision.
     *
     * The numbers are tendencies, not scripted bids:
     * - a frozen or nearly-out bot must declare to score, so it reaches further;
     * - a dangerous rival holding a low contract gets raised even with a mediocre hand,
     *   because letting that cheap contract stand may hand them the match;
     * - a clear leader protects the lead instead of gambling;
     * - a sudden jump after the table starts folding is treated as a possible bluff and
     *   can be called, rather than automatically believed;
     * - a showdown adds bluff pressure and keeps the bot in the auction a step longer.
     */
    data class EndgameBidPlan(
        val active: Boolean,
        val showdown: Boolean,
        val spoilRival: Boolean,
        val callBluff: Boolean,
        val secureBid: Boolean,
        val protectLead: Boolean,
        /** A 3P bot that cannot catch the leader steps aside for a third player's cheap contract. */
        val kingmakerPass: Boolean,
        val comfortBonusSteps: Int,
        val withdrawReliefSteps: Int,
        val extraBluffChance: Float,
        val jumpBonus: Int,
    )

    fun endgameBidPlan(
        state: ShelemMatchState,
        seat: Int,
        estimate: Int,
        current: Int,
        step: Int,
        trailingPasses: Int,
    ): EndgameBidPlan {
        val inactive = EndgameBidPlan(
            active = false,
            showdown = false,
            spoilRival = false,
            callBluff = false,
            secureBid = false,
            protectLead = false,
            kingmakerPass = false,
            comfortBonusSteps = 0,
            withdrawReliefSteps = 0,
            extraBluffChance = 0f,
            jumpBonus = 0,
        )
        if (step <= 0) return inactive
        val standings = endgameStandings(state, seat)
        if (!standings.individual) return inactive
        val bidding = state.bidding
        val currentBidder = bidding?.highestBidderSeat
        val lowContract = current in 1..(state.rules.totalPoints * 70 / 100).coerceAtLeast(step)
        val canRisk = !standings.botLeading || standings.rivalDanger
        // Any close rival on a cheap contract is worth raising, not only the single highest
        // score: two players can both be one strong round from the target.
        val bidderDanger = currentBidder != null && currentBidder != seat &&
            (state.seatScore(currentBidder) >= standings.freezeThreshold || state.isSeatFrozen(currentBidder))
        val spoilRival = bidderDanger && lowContract && canRisk &&
            current <= state.rules.maxBid - step * 3
        // A bidder who leaps several steps after the table starts folding may be pushing a
        // weak hand. With a live estimate, call it instead of handing over the auction.
        val bidderHistory = bidding?.bids.orEmpty()
            .filter { it.seat == currentBidder && !it.passed && (it.amount ?: 0) > 0 }
            .mapNotNull { it.amount }
        val previousBid = bidderHistory.dropLast(1).lastOrNull() ?: 0
        val suddenJump = current - previousBid >= step * 6 && trailingPasses >= 1
        val callBluff = suddenJump && canRisk &&
            current >= state.rules.minimumBid + step * 4 &&
            estimate >= current - step * 2
        val secureBid = (standings.botFrozen || standings.botNearWin) && !standings.botLeading
        val protectLead = standings.botLeading && !standings.rivalDanger
        // Three-player kingmaking: when even a maximum round cannot catch the leader, the bot
        // may prefer a third player's cheap contract to stand rather than spending its own
        // points to stop it. This is the 3P negative-score scenario: the bot helps the lower
        // player leapfrog the leader instead of fighting a race it has already lost.
        val outOfRace = standings.botScore + state.rules.totalPoints < standings.maxRivalScore
        val thirdPartyLeading = current > 0 && currentBidder != null &&
            currentBidder != seat && currentBidder != standings.maxRivalSeat
        val kingmakerPass = state.rules.playerCount == ShelemPlayerCount.THREE &&
            outOfRace && thirdPartyLeading && current <= state.rules.totalPoints * 70 / 100
        // A negative score is a last-place emergency: the bot has to create a scoring
        // chance instead of waiting for a hand that may never come.
        val desperate = standings.botScore < 0
        val comfortBonus = when {
            spoilRival || callBluff -> 2
            secureBid -> 1
            desperate -> 1
            else -> 0
        }
        val withdrawRelief = when {
            spoilRival -> 2
            callBluff || secureBid || desperate -> 1
            standings.showdown -> 1
            else -> 0
        }
        val extraBluff = when {
            protectLead -> 0f
            spoilRival -> 0.12f
            callBluff -> 0.08f
            desperate -> 0.06f
            standings.showdown -> 0.06f
            else -> 0f
        }
        return EndgameBidPlan(
            active = true,
            showdown = standings.showdown,
            spoilRival = spoilRival,
            callBluff = callBluff,
            secureBid = secureBid,
            protectLead = protectLead,
            kingmakerPass = kingmakerPass,
            comfortBonusSteps = comfortBonus,
            withdrawReliefSteps = withdrawRelief,
            extraBluffChance = extraBluff,
            jumpBonus = if (spoilRival || standings.showdown) 1 else 0,
        )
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

    /**
     * Who actually shares this seat's score.
     *
     * Four-player teams always share. In 3P the two defenders are on the same played
     * "side" but score individually, so the other defender is not an ally. In 5P the
     * recruited partner does share the declaring side's contract result, while the other
     * defenders still score only their own captured cards.
     */
    fun isScoringAlly(state: ShelemMatchState, seat: Int, otherSeat: Int): Boolean {
        if (seat == otherSeat || !isPartner(state, seat, otherSeat)) return false
        if (!state.usesIndividualScores()) return true
        return state.rules.playerCount == ShelemPlayerCount.FIVE &&
            state.playerAt(seat)?.teamId == state.declaringTeam
    }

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
     * True when leading [card] as a cash can donate its points to an opponent.
     *
     * A normal trump Ace or 10 is never "boss" while a joker/Barcode is still
     * unseen: any special outranks every normal trump. An off-suit Ace/10 also
     * becomes unsafe once a known-void opponent still holds a trump with which
     * to ruff. A 10 with an unseen higher card of the same suit is unsafe too.
     */
    fun isCashLeadBeatable(
        state: ShelemMatchState,
        seat: Int,
        card: ShelemCard,
        knowledge: ShelemBotKnowledge,
    ): Boolean {
        if (card.isSpecial || card.suit == null) return true
        val suit = card.suit
        if (knowledge.unseenCards.any { it.suit == suit && it.normalStrength > card.normalStrength }) {
            return true
        }
        if (suit == state.trumpSuit) {
            // Any unseen special beats a normal trump outright.
            return knowledge.unseenCards.any { it.isSpecial }
        }
        val unseenTrumps = knowledge.unseenCards.count {
            it.isSpecial || it.suit == state.trumpSuit
        }
        if (unseenTrumps <= 0) return false
        val opponentVoid = knowledge.voids.any { (otherSeat, suits) ->
            otherSeat != seat &&
                !isScoringAlly(state, seat, otherSeat) &&
                suit in suits
        }
        return opponentVoid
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
