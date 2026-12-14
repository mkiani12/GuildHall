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
        ShelemSuit.entries.associateWith { suit -> cards.count { it.suit == suit } }

    fun honorsInSuit(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { it.suit == suit && (it.rank?.strength ?: 0) >= 11 }

    fun topTrumps(cards: List<ShelemCard>, suit: ShelemSuit): Int =
        cards.count { it.suit == suit && (it.rank?.strength ?: 0) >= 12 }

    /**
     * Structured public-information hand evaluation used for Shelem bidding.
     * Separately tracks trump count/control, point card safety (protected vs
     * unguarded 10s/5s, Joker exposure, widow burial budget), and expected team
     * trump count so the auction engine can weigh each factor explicitly.
     */
    data class HandBidEvaluation(
        val bestTrumpSuit: ShelemSuit,
        val ownTrumpCount: Int,
        val effectiveTrumpCount: Int,
        val expectedTeamTrumpCount: Int,
        val trumpControlScore: Int,
        val pointSafetyScore: Int,
        val unguardedPointCards: Int,
        val specialCount: Int,
        val estimatedValue: Int,
    )

    /**
     * Public auction signals inferred strictly from `state.bidding` (never from
     * hidden hands): partner's strength/weakness bids, opponent aggression,
     * adjusted team trump expectation, and whether to defer to a partner's bid.
     */
    data class PartnerAuctionSignals(
        val partnerCurrentlyHighest: Boolean,
        val partnerMaxBid: Int,
        val partnerPassedWithoutBidding: Boolean,
        val partnerJumped: Boolean,
        val opponentMaxBid: Int,
        val estimatedTeamTrumps: Int,
        val teamSynergyDelta: Int,
        val letPartnerDeclare: Boolean,
        val competeForPartner: Boolean,
    )

    /**
     * Evaluates a hand for Shelem bidding by weighing:
     * 1) Trump length, top trump honors, specials-as-trumps, and short-suit voids
     *    that turn trump length into ruffing tricks;
     * 2) Point card safety: protected Aces & guarded 10s vs vulnerable unguarded
     *    off-suit 10s/5s beyond the widow burial budget, plus Joker/Barcode exposure;
     * 3) Expected team trump count for 4P partnerships vs 3P/5P individual tables.
     */
    fun evaluateHandForBidding(
        hand: List<ShelemCard>,
        rules: com.example.games.shelem.model.ShelemRules,
        difficulty: com.example.games.shelem.model.ShelemDifficulty = com.example.games.shelem.model.ShelemDifficulty.MEDIUM,
    ): HandBidEvaluation {
        val fallbackSuit = ShelemSuit.SPADES
        if (hand.isEmpty()) {
            return HandBidEvaluation(
                bestTrumpSuit = fallbackSuit,
                ownTrumpCount = 0,
                effectiveTrumpCount = 0,
                expectedTeamTrumpCount = 0,
                trumpControlScore = 0,
                pointSafetyScore = 0,
                unguardedPointCards = 0,
                specialCount = 0,
                estimatedValue = 0,
            )
        }

        val bestTrump = bestTrumpSuit(hand)
        val lengths = suitLengths(hand)
        val ownTrumpCount = lengths[bestTrump] ?: 0
        val specials = hand.filter { it.isSpecial }
        val specialCount = specials.size
        val effectiveTrumps = ownTrumpCount + specialCount

        // Expected combined team trump count before observing partner's auction calls:
        // In 4P, partner holds ~1/3 of the remaining unseen cards in our trump suit.
        val unseenTrumpsInSuit = (13 - ownTrumpCount).coerceAtLeast(0)
        val baselinePartnerTrumps = when (rules.playerCount) {
            ShelemPlayerCount.FOUR -> (unseenTrumpsInSuit / 3.0).roundToInt()
            ShelemPlayerCount.FIVE -> (unseenTrumpsInSuit / 4.0).roundToInt()
            ShelemPlayerCount.THREE -> 0
        }
        val expectedTeamTrumps = effectiveTrumps + baselinePartnerTrumps

        // 1. Trump control & shape evaluation
        val trumpCards = hand.filter { !it.isSpecial && it.suit == bestTrump }
        val trumpHonors = honorsInSuit(hand, bestTrump)
        val trumpTop = topTrumps(hand, bestTrump)
        val sideSuits = ShelemSuit.entries.filter { it != bestTrump }
        val sideVoids = sideSuits.count { (lengths[it] ?: 0) == 0 }
        val sideSingletons = sideSuits.count { (lengths[it] ?: 0) == 1 }

        var trumpControl = ownTrumpCount * 5 + trumpHonors * 4 + trumpTop * 2
        // Trump majority / shortage curve: 6+ effective trumps dominate play; <=3 struggles to hold control.
        trumpControl += when {
            effectiveTrumps >= 7 -> 14
            effectiveTrumps == 6 -> 9
            effectiveTrumps == 5 -> 4
            effectiveTrumps <= 3 -> -8
            else -> 0
        }
        // Short side suits generate extra ruffing tricks when backed by real trump length.
        if (effectiveTrumps >= 4) {
            trumpControl += sideVoids * 6 + sideSingletons * 3
        }
        // Team trump majority bonus in 4P when combined expected trumps hit 8+.
        if (rules.playerCount == ShelemPlayerCount.FOUR) {
            trumpControl += when {
                expectedTeamTrumps >= 9 -> 6
                expectedTeamTrumps == 8 -> 3
                expectedTeamTrumps <= 5 -> -5
                else -> 0
            }
        }

        // 2. Point card safety & Joker/Barcode exposure
        val hasRedJoker = specials.any { it.kind == com.example.games.shelem.model.ShelemCardKind.JOKER_RED }
        val hasBlackJoker = specials.any { it.kind == com.example.games.shelem.model.ShelemCardKind.JOKER_BLACK }
        val hasBarcode = specials.any { it.kind == com.example.games.shelem.model.ShelemCardKind.BARCODE }

        var pointSafety = 0
        // Special cards: huge trick + point security, discounted when a higher special is still out.
        if (hasBarcode) pointSafety += 22
        if (hasRedJoker) {
            pointSafety += if (!rules.usesBarcode || hasBarcode) 18 else 14
        }
        if (hasBlackJoker) {
            val topProtected = (!rules.usesBarcode || hasBarcode) && hasRedJoker
            pointSafety += if (topProtected) 14 else 9
        }
        // Zero-special exposure in Joker/Barcode games: 35–60 pts of unbeatable trumps sit elsewhere.
        if (rules.usesJokers && specialCount == 0) {
            pointSafety -= if (rules.usesBarcode) 8 else 6
        }

        // Trump point cards: Ace is boss in Classic or when we hold specials, vulnerable to Jokers otherwise.
        val hasTrumpAce = trumpCards.any { it.rank?.id == "A" }
        val hasTrumpKing = trumpCards.any { it.rank?.id == "K" }
        val hasTrumpTen = trumpCards.any { it.rank?.id == "10" }
        val hasTrumpFive = trumpCards.any { it.rank?.id == "5" }
        if (hasTrumpAce) {
            pointSafety += when {
                !rules.usesJokers -> 9
                hasBarcode || (hasRedJoker && !rules.usesBarcode) -> 9
                specialCount > 0 -> 6
                else -> 3 // Exposed to enemy Jokers until flushed!
            }
        }
        if (hasTrumpTen) {
            pointSafety += if (hasTrumpAce || hasTrumpKing || ownTrumpCount >= 5) 5 else 1
        }
        if (hasTrumpFive) {
            pointSafety += if (ownTrumpCount >= 4) 2 else 0
        }

        // Side-suit Aces, guarded 10s, and unguarded 10s/5s vs widow burial capacity.
        var unguardedTens = 0
        var unguardedFives = 0
        sideSuits.forEach { suit ->
            val suitCards = hand.filter { !it.isSpecial && it.suit == suit }
            val len = suitCards.size
            val hasA = suitCards.any { it.rank?.id == "A" }
            val hasK = suitCards.any { it.rank?.id == "K" }
            val hasTen = suitCards.any { it.rank?.id == "10" }
            val hasFive = suitCards.any { it.rank?.id == "5" }
            if (hasA) {
                // Very long side suit (5+ cards) has higher first-round ruff risk if trumps aren't drawn.
                pointSafety += if (len >= 5) 5 else 8
            }
            if (hasTen) {
                if (hasA && (hasK || len >= 3)) {
                    pointSafety += 4
                } else {
                    unguardedTens++
                }
            }
            if (hasFive) {
                if (hasA && hasK) {
                    pointSafety += 2
                } else {
                    unguardedFives++
                }
            }
        }

        // Declarer can bury up to `widowSize` vulnerable off-suit 10s/5s for guaranteed points,
        // but any excess unguarded point cards stay trapped in hand as liabilities.
        val burialSlots = (rules.widowSize - 1).coerceAtLeast(1)
        val buriedTens = unguardedTens.coerceAtMost(burialSlots)
        val excessTens = (unguardedTens - buriedTens).coerceAtLeast(0)
        val remainingSlots = (burialSlots - buriedTens).coerceAtLeast(0)
        val buriedFives = unguardedFives.coerceAtMost(remainingSlots)
        val excessFives = (unguardedFives - buriedFives).coerceAtLeast(0)
        pointSafety += buriedTens * 3 + buriedFives * 1
        pointSafety -= excessTens * 7 + excessFives * 3

        val hcp = highCardPoints(hand)
        // Scale advanced safety precision by difficulty: Hard weighs safety sharply, Easy is noisier.
        val safetyWeight = when (difficulty) {
            ShelemDifficulty.HARD -> 1.0f
            ShelemDifficulty.MEDIUM -> 0.85f
            ShelemDifficulty.EASY -> 0.45f
        }
        val weightedSafety = (pointSafety * safetyWeight).roundToInt()

        var estimate = 50 +
            (hcp * 1.9).roundToInt() +
            trumpControl +
            weightedSafety
        if (rules.playerCount == ShelemPlayerCount.THREE) {
            estimate -= 12
        }
        if (rules.playerCount == ShelemPlayerCount.FIVE) {
            estimate -= 8
        }
        return HandBidEvaluation(
            bestTrumpSuit = bestTrump,
            ownTrumpCount = ownTrumpCount,
            effectiveTrumpCount = effectiveTrumps,
            expectedTeamTrumpCount = expectedTeamTrumps,
            trumpControlScore = trumpControl,
            pointSafetyScore = pointSafety,
            unguardedPointCards = unguardedTens + unguardedFives,
            specialCount = specialCount,
            estimatedValue = estimate.coerceIn(0, rules.maxBid),
        )
    }

    /**
     * Reads public auction history to infer partner's hand strength/weakness,
     * combined team trump expectation, and opponent bidding pressure.
     */
    fun analyzeAuctionSignals(
        state: ShelemMatchState,
        seat: Int,
        handEval: HandBidEvaluation,
        difficulty: ShelemDifficulty,
    ): PartnerAuctionSignals {
        val bidding = state.bidding
        val rules = state.rules
        val step = rules.bidStep.coerceAtLeast(1)
        val minBid = rules.minimumBid
        val current = bidding?.highestBid ?: 0

        val partnerSet = when (rules.playerCount) {
            ShelemPlayerCount.FOUR -> partnerSeats(state, seat).toSet()
            ShelemPlayerCount.FIVE -> setOfNotNull(state.partnerSeat?.takeIf { it != seat })
            ShelemPlayerCount.THREE -> emptySet()
        }
        val entries = bidding?.bids.orEmpty()
        val passedSeats = bidding?.passedSeats.orEmpty()
        val partnerCurrentlyHighest = bidding?.highestBidderSeat?.let { it in partnerSet } == true

        val partnerBids = entries.filter { it.seat in partnerSet && !it.passed && (it.amount ?: 0) > 0 }
        val partnerMaxBid = partnerBids.maxOfOrNull { it.amount ?: 0 } ?: 0
        val partnerPassed = partnerSet.isNotEmpty() && partnerSet.all { it in passedSeats }
        val partnerPassedWithoutBidding = partnerPassed && partnerMaxBid == 0

        // Detect whether partner ever jumped 2+ bid steps above the prior bid in the auction.
        var partnerJumped = false
        var runningHigh = 0
        var opponentJumped = false
        entries.forEach { entry ->
            val amt = entry.amount ?: 0
            if (!entry.passed && amt > 0) {
                val base = if (runningHigh > 0) runningHigh else minBid - step
                val jumpSteps = (amt - base) / step
                if (entry.seat in partnerSet && jumpSteps >= 2) {
                    partnerJumped = true
                }
                if (entry.seat != seat && entry.seat !in partnerSet && jumpSteps >= 3) {
                    opponentJumped = true
                }
                if (amt > runningHigh) runningHigh = amt
            }
        }

        val opponentBids = entries.filter {
            it.seat != seat && it.seat !in partnerSet && !it.passed && (it.amount ?: 0) > 0
        }
        val opponentMaxBid = opponentBids.maxOfOrNull { it.amount ?: 0 } ?: 0

        // Estimate combined team trump count using partner's public auction call.
        var teamTrumps = handEval.expectedTeamTrumpCount
        var rawSynergy = 0
        if (partnerSet.isNotEmpty()) {
            when {
                partnerMaxBid > 0 -> {
                    // Partner actively entered the auction: signals real cards/trumps/Aces.
                    teamTrumps += if (partnerJumped || partnerMaxBid >= minBid + step * 3) 2 else 1
                    rawSynergy += 6
                    if (partnerMaxBid >= minBid + step * 2) rawSynergy += 5
                    if (partnerJumped) rawSynergy += 4
                    // Long trumps in our hand + active partner = strong combined playing power!
                    if (handEval.effectiveTrumpCount >= 5) rawSynergy += 5
                    if (teamTrumps >= 8) rawSynergy += 3
                    rawSynergy = rawSynergy.coerceAtMost(20)
                }
                partnerPassedWithoutBidding -> {
                    // Partner folded without a single bid: do not expect strong trump or Ace support.
                    teamTrumps = (teamTrumps - 1).coerceAtLeast(handEval.effectiveTrumpCount)
                    rawSynergy -= if (handEval.effectiveTrumpCount <= 4 && handEval.specialCount == 0) 10 else 6
                }
            }
        }

        // Opponent strength warning: heavy enemy bidding while we lack specials or have risky points.
        if (opponentMaxBid >= minBid + step * 3 || opponentJumped) {
            if (rules.usesJokers && handEval.specialCount == 0) {
                rawSynergy -= 5
            }
            if (handEval.unguardedPointCards >= 3) {
                rawSynergy -= 4
            }
        }

        val signalWeight = when (difficulty) {
            ShelemDifficulty.HARD -> 1.0f
            ShelemDifficulty.MEDIUM -> 0.78f
            ShelemDifficulty.EASY -> 0.30f
        }
        val weightedSynergy = (rawSynergy * signalWeight).roundToInt()

        // Don't steal the bid from a partner who is already winning unless our hand has
        // decisively superior trump control or towers far above their current contract.
        val adjustedEstimate = (handEval.estimatedValue + weightedSynergy).coerceIn(0, rules.maxBid)
        val hasDominantTrumps = handEval.effectiveTrumpCount >= 6 && adjustedEstimate >= current + step * 3
        val towersOverPartner = adjustedEstimate >= current + step * 5
        val letPartnerDeclare = partnerCurrentlyHighest && !hasDominantTrumps && !towersOverPartner

        // Compete to reclaim the contract if partner signaled strength and an opponent overcalled.
        val competeForPartner = partnerSet.isNotEmpty() &&
            !partnerCurrentlyHighest &&
            partnerMaxBid > 0 &&
            !partnerPassed &&
            opponentMaxBid >= partnerMaxBid &&
            adjustedEstimate >= current + step

        return PartnerAuctionSignals(
            partnerCurrentlyHighest = partnerCurrentlyHighest,
            partnerMaxBid = partnerMaxBid,
            partnerPassedWithoutBidding = partnerPassedWithoutBidding,
            partnerJumped = partnerJumped,
            opponentMaxBid = opponentMaxBid,
            estimatedTeamTrumps = teamTrumps,
            teamSynergyDelta = weightedSynergy,
            letPartnerDeclare = letPartnerDeclare,
            competeForPartner = competeForPartner,
        )
    }

    /**
     * A stable hand-value estimate used for opening/raising. The scale is
     * deliberately close to Shelem's 100–220 contract range.
     */
    fun estimatedContractValue(
        hand: List<ShelemCard>,
        rules: com.example.games.shelem.model.ShelemRules,
        difficulty: com.example.games.shelem.model.ShelemDifficulty = com.example.games.shelem.model.ShelemDifficulty.MEDIUM,
    ): Int = evaluateHandForBidding(hand, rules, difficulty).estimatedValue

    fun bestTrumpSuit(hand: List<ShelemCard>): ShelemSuit {
        val lengths = suitLengths(hand)
        return ShelemSuit.entries.maxByOrNull { suit ->
            val length = lengths[suit] ?: 0
            val honors = honorsInSuit(hand, suit)
            val top = topTrumps(hand, suit)
            val hasAce = if (hand.any { it.suit == suit && it.rank?.id == "A" }) 8 else 0
            val hasTen = if (hand.any { it.suit == suit && it.rank?.id == "10" }) 4 else 0
            length * 12 + honors * 7 + top * 10 + hasAce + hasTen
        } ?: ShelemSuit.SPADES
    }

    /**
     * Higher score = keep in hand; lower score = bury into the declarer's widow.
     *
     * In Shelem every card buried in the widow counts as immediately captured by
     * the declarer! Burying unguarded off-suit 10s (10 pts) and 5s (5 pts) both
     * banks guaranteed points and creates short-suit voids for ruffing, whereas
     * Specials, trumps, and side Aces win future tricks and should be kept.
     */
    fun suitKeepScore(
        hand: List<ShelemCard>,
        card: ShelemCard,
        trumpSuit: ShelemSuit?,
    ): Int {
        if (card.isSpecial) {
            return 1_000 + card.specialStrength
        }
        val suit = card.suit ?: return 0
        val sameSuitCards = hand.filter { !it.isSpecial && it.suit == suit }
        val sameSuit = sameSuitCards.size
        if (suit == trumpSuit) {
            return 520 + card.normalStrength * 6 + if (card.points > 0) 20 else 0
        }
        val hasAce = sameSuitCards.any { it.rank?.id == "A" }
        val hasKing = sameSuitCards.any { it.rank?.id == "K" }
        return when (card.rank?.id) {
            // Side Aces are trick-winning entries worth 15+ pts when cashed cleanly.
            "A" -> 340 + sameSuit * 4
            // Unguarded 10 is a huge liability in play and instant +10 guaranteed pts in the widow!
            "10" -> when {
                !hasAce -> 14 + sameSuit * 3
                !hasKing -> 70 + sameSuit * 4
                else -> 130 + sameSuit * 5
            }
            // Off-suit 5 is instant +5 guaranteed pts in the widow and helps create a void.
            "5" -> if (!hasAce) 26 + sameSuit * 3 else 48 + sameSuit * 4
            // Guarded Kings can win or force out Aces; bare Kings are weak.
            "K" -> if (hasAce) 220 + sameSuit * 5 else if (sameSuit >= 3) 170 + sameSuit * 5 else 68 + sameSuit * 4
            "Q" -> if (hasAce && hasKing) 185 + sameSuit * 4 else if (sameSuit >= 3) 125 + sameSuit * 4 else 62 + sameSuit * 4
            else -> {
                // Short non-Ace suits are prime candidates to void so declarer can ruff!
                val voidBonus = if (!hasAce && sameSuit <= 2) -32 else 0
                85 + sameSuit * 8 + card.normalStrength * 2 + voidBonus
            }
        }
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

    /** True when any unseen Joker/Barcode outranks [card]. */
    fun hasHigherUnseenSpecial(
        card: ShelemCard,
        knowledge: ShelemBotKnowledge,
    ): Boolean = knowledge.unseenCards.any {
        it.isSpecial && it.specialStrength > card.specialStrength
    }

    /** Seats that still have to play AFTER [seat] in the current trick and do not share our score. */
    fun remainingNonAllySeats(
        state: ShelemMatchState,
        seat: Int,
        plays: List<ShelemPlay>,
    ): List<Int> {
        val trick = state.currentTrick ?: return emptyList()
        val alreadyPlayed = plays.map { it.seat }.toSet()
        return trick.participantSeats.filter { other ->
            other != seat &&
                other !in alreadyPlayed &&
                !isScoringAlly(state, seat, other)
        }
    }

    /**
     * True when a non-ally opponent can likely ruff a lead of [suit] (either proven
     * void in [suit] or pigeonhole-short while unseen trumps/specials remain).
     */
    fun isLikelyRuffable(
        state: ShelemMatchState,
        seat: Int,
        suit: ShelemSuit,
        knowledge: ShelemBotKnowledge,
        strictForPointCard: Boolean = false,
    ): Boolean {
        if (suit == state.trumpSuit) return false
        val unseenTrumpsAndSpecials = knowledge.unseenCards.count {
            it.isSpecial || it.suit == state.trumpSuit
        }
        if (unseenTrumpsAndSpecials <= 0) return false
        val nonAllySeats = state.players
            .map { it.seat }
            .filter { it != seat && !isScoringAlly(state, seat, it) }
        val knownVoidOpponent = nonAllySeats.any { other ->
            knowledge.isVoid(other, suit) &&
                (knowledge.remainingSpecialCount() > 0 || state.trumpSuit == null || !knowledge.isVoid(other, state.trumpSuit))
        }
        if (knownVoidOpponent) return true

        val unseenOfSuit = knowledge.cardsOfSuitRemaining(suit)
        if (unseenOfSuit < nonAllySeats.size) return true
        // When cashing an Ace/10 while trumps/jokers are still live, a thin remaining suit
        // (or a suit already led once) carries serious ruff risk.
        if (strictForPointCard && unseenOfSuit <= nonAllySeats.size + 1) {
            return true
        }
        return false
    }

    /**
     * True when leading [card] as a cash can donate its points to an opponent.
     *
     * A normal trump Ace or 10 is never "boss" while a joker/Barcode is still
     * unseen: any special outranks every normal trump. An off-suit Ace/10 also
     * becomes unsafe once a known-void opponent (or pigeonhole-short table)
     * still holds a trump/special with which to ruff. A 10 with an unseen higher
     * card of the same suit is unsafe too.
     */
    fun isCashLeadBeatable(
        state: ShelemMatchState,
        seat: Int,
        card: ShelemCard,
        knowledge: ShelemBotKnowledge,
    ): Boolean {
        if (card.isSpecial) {
            return hasHigherUnseenSpecial(card, knowledge)
        }
        val suit = card.suit ?: return true
        if (knowledge.unseenCards.any { it.suit == suit && it.normalStrength > card.normalStrength }) {
            return true
        }
        if (suit == state.trumpSuit) {
            // Any unseen special beats a normal trump outright.
            return knowledge.unseenCards.any { it.isSpecial }
        }
        return isLikelyRuffable(
            state = state,
            seat = seat,
            suit = suit,
            knowledge = knowledge,
            strictForPointCard = card.points > 0,
        )
    }

    /**
     * True when [card] beats all current [plays] AND cannot be safely beaten by
     * any non-ally opponent still left to act in this trick.
     */
    fun isSafeTrickWinnerNow(
        state: ShelemMatchState,
        seat: Int,
        card: ShelemCard,
        plays: List<ShelemPlay>,
        knowledge: ShelemBotKnowledge,
    ): Boolean {
        if (!canWinTrick(state, seat, card, plays)) return false
        val remainingOpponents = remainingNonAllySeats(state, seat, plays)
        if (remainingOpponents.isEmpty()) return true
        if (card.isSpecial) {
            return !hasHigherUnseenSpecial(card, knowledge)
        }
        val suit = card.suit ?: return false
        if (suit == state.trumpSuit) {
            if (knowledge.remainingSpecialCount() > 0) return false
            val higherUnseenTrump = knowledge.unseenCards.any {
                it.suit == state.trumpSuit && it.normalStrength > card.normalStrength
            }
            if (!higherUnseenTrump) return true
            return remainingOpponents.all { knowledge.isVoid(it, suit) }
        }
        // Off-suit lead follow: must be boss in suit and not facing a likely ruff from remaining opponents.
        val higherUnseen = knowledge.unseenCards.any {
            it.suit == suit && it.normalStrength > card.normalStrength
        }
        if (higherUnseen) return false
        val unseenTrumpsAndSpecials = knowledge.unseenCards.count {
            it.isSpecial || it.suit == state.trumpSuit
        }
        if (unseenTrumpsAndSpecials <= 0) return true
        if (remainingOpponents.any { knowledge.isVoid(it, suit) }) return false
        return knowledge.cardsOfSuitRemaining(suit) >= remainingOpponents.size + 1
    }

    /**
     * True when a scoring ally currently holds the winning play AND remaining
     * non-ally opponents cannot realistically take the trick away.
     */
    fun isPartnerSafelyWinning(
        state: ShelemMatchState,
        seat: Int,
        plays: List<ShelemPlay>,
        knowledge: ShelemBotKnowledge,
    ): Boolean {
        val currentWinner = trickWinnerPlay(state, plays) ?: return false
        if (!isScoringAlly(state, seat, currentWinner.seat)) return false
        val remainingOpponents = remainingNonAllySeats(state, seat, plays)
        if (remainingOpponents.isEmpty()) return true
        val card = currentWinner.card
        if (card.isSpecial) {
            return !hasHigherUnseenSpecial(card, knowledge)
        }
        val suit = card.suit ?: return false
        if (suit == state.trumpSuit) {
            if (knowledge.remainingSpecialCount() > 0) return false
            val higherUnseenTrump = knowledge.unseenCards.any {
                it.suit == state.trumpSuit && it.normalStrength > card.normalStrength
            }
            return !higherUnseenTrump || remainingOpponents.all { knowledge.isVoid(it, suit) }
        }
        val higherUnseen = knowledge.unseenCards.any {
            it.suit == suit && it.normalStrength > card.normalStrength
        }
        if (higherUnseen) return false
        val unseenTrumpsAndSpecials = knowledge.unseenCards.count {
            it.isSpecial || it.suit == state.trumpSuit
        }
        if (unseenTrumpsAndSpecials <= 0) return true
        if (remainingOpponents.any { knowledge.isVoid(it, suit) }) return false
        return knowledge.cardsOfSuitRemaining(suit) >= remainingOpponents.size + 2
    }

    /**
     * Best point card to feed (schmear) onto a partner's safely won trick.
     * Prioritizes vulnerable 10s (10 pts), then 5s (5 pts), then endangered Aces
     * (never wasting a safe boss Ace or a Joker/Barcode).
     */
    fun chooseBestPointFeed(
        state: ShelemMatchState,
        seat: Int,
        safeCandidates: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard? {
        val feedable = safeCandidates.filter { !it.isSpecial && it.points > 0 }
        if (feedable.isEmpty()) return null
        return feedable.mapNotNull { card ->
            val suit = card.suit
            val isTrump = suit != null && suit == state.trumpSuit
            val beatable = isCashLeadBeatable(state, seat, card, knowledge)
            val score = when (card.rank?.id) {
                "10" -> when {
                    !isTrump && beatable -> 120
                    !isTrump -> 95
                    beatable -> 88 // Vulnerable trump 10 safely banked on partner's boss!
                    else -> 40
                }
                "5" -> when {
                    !isTrump -> 72
                    beatable -> 58
                    else -> 30
                }
                "A" -> {
                    // Only feed an Ace if it is genuinely endangered (ruffable or Joker-threatened);
                    // otherwise keep it to cash its own 15+ point trick later!
                    if (beatable) 64 else null
                }
                else -> null
            }
            score?.let { card to it }
        }.maxByOrNull { it.second }?.first
    }

    /**
     * Best card to shed when losing a trick: strictly protects point cards (A, 10, 5,
     * Jokers, Barcode) whenever any 0-point card is legal, preserves trumps, and
     * prefers shedding low weak-suit cards (or creating a ruffing void).
     */
    fun chooseBestDiscardOnLostTrick(
        state: ShelemMatchState,
        seat: Int,
        candidates: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard {
        val nonPoint = candidates.filter { it.points == 0 && !it.isSpecial }
        if (nonPoint.isNotEmpty()) {
            val nonTrump = nonPoint.filter { it.suit != state.trumpSuit }
            val pool = nonTrump.ifEmpty { nonPoint }
            val ownHand = knowledge.ownHand
            val hasTrumpsToRuff = ownHand.any { it.isSpecial || it.suit == state.trumpSuit }
            return pool.minWithOrNull(
                compareBy<ShelemCard> { card ->
                    val suit = card.suit
                    val suitCards = ownHand.filter { !it.isSpecial && it.suit == suit }
                    // Creating a void with a low non-honor singleton when holding trumps is valuable.
                    val singletonVoidBonus = if (
                        hasTrumpsToRuff &&
                        suit != state.trumpSuit &&
                        suitCards.size == 1 &&
                        card.normalStrength <= 9
                    ) {
                        -20
                    } else {
                        0
                    }
                    // Keep guards for our 10/K/Q in a suit when another disposable suit exists.
                    val guardsPointCard = if (
                        suitCards.size == 2 &&
                        suitCards.any { it.points > 0 && it.rank?.id != "A" }
                    ) {
                        12
                    } else {
                        0
                    }
                    // Prefer shedding low useless cards over K/Q/J honors.
                    card.normalStrength * 3 + singletonVoidBonus + guardsPointCard
                }.thenBy { it.normalStrength },
            ) ?: pool.first()
        }
        // Only point cards are legal: shed lowest points first (5 before 10 before A before Jokers).
        return candidates.minWithOrNull(
            compareBy<ShelemCard> { it.points }
                .thenBy { it.isSpecial }
                .thenBy { it.specialStrength }
                .thenBy { if (it.suit == state.trumpSuit) 1 else 0 }
                .thenBy { if (it.rank?.id == "A") 1 else 0 }
                .thenBy { it.normalStrength },
        ) ?: candidates.first()
    }

    /**
     * Opening lead when [ShelemMatchState.firstLeadPending] is true.
     *
     * CRITICAL SHELEM RULE: When any Joker/Barcode is unseen in the deck, NEVER
     * open with the Ace, 10, or 5 of trump if a 0-point trump is available —
     * otherwise an enemy Joker steals 15–35 points on Trick 1! Lead a low 0-point
     * trump to establish Hokm and flush out enemy Jokers at zero point risk.
     */
    fun chooseOpeningLead(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard {
        val trump = state.trumpSuit ?: bestTrumpSuit(player.hand)
        val trumpCards = legal.filter { !it.isSpecial && it.suit == trump }
        val pool = trumpCards.ifEmpty { legal.filter { !it.isSpecial } }.ifEmpty { legal }
        val jokerThreat = knowledge.remainingSpecialCount() > 0

        if (jokerThreat) {
            val zeroPointTrumps = pool.filter { it.points == 0 }
            if (zeroPointTrumps.isNotEmpty()) {
                // Prefer a low 0-point trump (2..9) so we keep K/Q/J AND A/10 safe while flushing Jokers.
                val smallZero = zeroPointTrumps.filter { it.normalStrength <= 9 }
                return (smallZero.ifEmpty { zeroPointTrumps }).minByOrNull { it.normalStrength }
                    ?: zeroPointTrumps.first()
            }
            // Only point trumps in the chosen suit: risk the cheapest one (5 before 10 before A).
            return pool.minWithOrNull(
                compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength },
            ) ?: pool.first()
        }

        // No unseen Joker/Barcode (Classic deck or bot holds ALL specials!):
        // Cash the Ace of trump immediately if held; it is 100% unbeatable!
        pool.firstOrNull { it.rank?.id == "A" }?.let { return it }
        // Without the Ace of trump, don't lead a 10 or 5 into the enemy's Ace of trump.
        val zeroPoint = pool.filter { it.points == 0 }
        if (zeroPoint.isNotEmpty()) {
            val hasKQ = zeroPoint.any { it.rank?.id == "K" } && zeroPoint.any { it.rank?.id == "Q" }
            if (hasKQ) {
                return zeroPoint.first { it.rank?.id == "K" }
            }
            return zeroPoint.minByOrNull { it.normalStrength } ?: zeroPoint.first()
        }
        return pool.minWithOrNull(compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength })
            ?: pool.first()
    }

    /**
     * Strong point- and joker-aware lead selector for Medium bots and Hard rollouts.
     */
    fun chooseSmartLead(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
        random: kotlin.random.Random,
        allowIndividualRiskyLead: Boolean = false,
    ): ShelemCard {
        if (state.firstLeadPending) {
            return chooseOpeningLead(state, player, legal, knowledge)
        }
        val trumpSuit = state.trumpSuit
        val declaring = player.teamId == state.declaringTeam
        val unseenSpecials = knowledge.remainingSpecialCount()
        val unseenNormalTrumps = if (trumpSuit != null) {
            knowledge.unseenCards.count { !it.isSpecial && it.suit == trumpSuit }
        } else {
            0
        }
        val ownTrumps = legal.filter { !it.isSpecial && it.suit == trumpSuit }
        val ownBossSpecial = legal
            .filter { it.isSpecial && !hasHigherUnseenSpecial(it, knowledge) }
            .maxByOrNull { it.specialStrength }

        // 1. Endgame or contract-clinching boss Special lead (never dump a non-boss Special!).
        if (ownBossSpecial != null && player.hand.size <= 3) {
            return ownBossSpecial
        }

        // 2. Declarer trump-drawing: safe against Jokers!
        if (declaring && (unseenNormalTrumps > 0 || unseenSpecials > 0) && ownTrumps.isNotEmpty()) {
            if (unseenSpecials > 0) {
                // NEVER lead Ace/10/5 of trump while a Joker/Barcode is unseen!
                val safeTrumpDraws = ownTrumps.filter { it.points == 0 }
                if (safeTrumpDraws.isNotEmpty()) {
                    val smallDraw = safeTrumpDraws.filter { it.normalStrength <= 9 }
                    return (smallDraw.ifEmpty { safeTrumpDraws }).minByOrNull { it.normalStrength }
                        ?: safeTrumpDraws.first()
                }
            } else {
                // No unseen Jokers! Cash the boss trump if we hold it, otherwise draw with a 0-pt trump.
                val bossTrump = ownTrumps.firstOrNull { !isCashLeadBeatable(state, player.seat, it, knowledge) }
                if (bossTrump != null) return bossTrump
                val zeroTrumps = ownTrumps.filter { it.points == 0 }
                if (zeroTrumps.isNotEmpty()) {
                    return zeroTrumps.minByOrNull { it.normalStrength } ?: zeroTrumps.first()
                }
            }
        }

        // 3. Cash strictly safe boss winners (both off-suit and trump once Jokers are gone).
        val safeBossCards = legal.filter { card ->
            !card.isSpecial && !isCashLeadBeatable(state, player.seat, card, knowledge)
        }
        if (safeBossCards.isNotEmpty()) {
            // If trumps/specials are still out, prefer cashing a 0-point boss (K/Q/J) or
            // safe trump boss before exposing an off-suit Ace/10; otherwise cash Aces/10s cleanly!
            val trumpsStillOut = unseenNormalTrumps + unseenSpecials > 0
            return safeBossCards.maxWithOrNull(
                compareBy<ShelemCard> { card ->
                    when {
                        card.suit == trumpSuit && unseenSpecials == 0 -> 100 + card.points
                        trumpsStillOut && card.points == 0 -> 90 + card.normalStrength
                        else -> 70 + card.points * 2 + card.normalStrength
                    }
                },
            ) ?: safeBossCards.first()
        }

        // 4. Individual defender calculated risk (keeps 3P/5P individual variance without risking Aces).
        val isDefender = player.teamId != state.declaringTeam
        if (allowIndividualRiskyLead && state.usesIndividualScores() && isDefender && random.nextFloat() < 0.12f) {
            val riskyPoint = legal.filter {
                !it.isSpecial && it.points > 0 && it.rank?.id != "A"
            }.maxByOrNull { it.points + it.normalStrength }
            if (riskyPoint != null) return riskyPoint
        }

        // 5. Partner-void attack: if a scoring ally is known void in a non-trump suit and
        // non-ally opponents are NOT known void, feed partner a low 0-point ruff lead!
        val partnerVoidSuits = state.players
            .map { it.seat }
            .filter { isScoringAlly(state, player.seat, it) }
            .flatMap { knowledge.voids[it].orEmpty() }
            .toSet()
        val opponentVoidSuits = state.players
            .map { it.seat }
            .filter { it != player.seat && !isScoringAlly(state, player.seat, it) }
            .flatMap { knowledge.voids[it].orEmpty() }
            .toSet()
        val ruffFeedLeads = legal.filter {
            !it.isSpecial &&
                it.points == 0 &&
                it.suit != trumpSuit &&
                it.suit in partnerVoidSuits &&
                it.suit !in opponentVoidSuits
        }
        if (ruffFeedLeads.isNotEmpty()) {
            return ruffFeedLeads.minByOrNull { it.normalStrength } ?: ruffFeedLeads.first()
        }

        // 6. Safe 0-point probing lead: avoid opponent voids, avoid leading trumps as defender,
        // and avoid breaking our own A-10 / K-10 tenaces when neutral suits exist.
        val zeroPointLeads = legal.filter { !it.isSpecial && it.points == 0 }
        if (zeroPointLeads.isNotEmpty()) {
            return zeroPointLeads.minWithOrNull(
                compareBy<ShelemCard> { card ->
                    val suit = card.suit
                    var penalty = 0
                    if (suit == trumpSuit && isDefender) penalty += 45
                    if (suit != null && suit in opponentVoidSuits) penalty += 35
                    // Don't break a suit where we hold an unprotected 10 or Ace+10 tenace if possible.
                    val suitCards = player.hand.filter { !it.isSpecial && it.suit == suit }
                    if (suitCards.any { it.rank?.id == "10" || it.rank?.id == "A" }) penalty += 14
                    // Leading a low card (2..9) is much safer than leading K/Q/J into an Ace.
                    penalty + card.normalStrength * 2
                }.thenBy { it.normalStrength },
            ) ?: zeroPointLeads.first()
        }

        // 7. No 0-point non-special card left: cash a boss Special if held, otherwise shed cheapest risk.
        if (ownBossSpecial != null) return ownBossSpecial
        val nonSpecial = legal.filter { !it.isSpecial }
        if (nonSpecial.isNotEmpty()) {
            return nonSpecial.minWithOrNull(
                compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength },
            ) ?: nonSpecial.first()
        }
        return legal.minByOrNull { it.specialStrength } ?: legal.first()
    }

    /**
     * Strong point- and joker-aware mid-trick play selector (follow, schmear/feed,
     * safe ruff, high-point capture, and disciplined special usage).
     */
    fun chooseSmartFollow(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard {
        val trick = state.currentTrick ?: return legal.first()
        val plays = trick.plays
        val currentWinner = trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner?.let {
            isScoringAlly(state, player.seat, it.seat)
        } == true
        val remainingOpponents = remainingNonAllySeats(state, player.seat, plays)
        val lastToPlay = remainingOpponents.isEmpty()
        val cardPointsOnTable = plays.sumOf { it.card.points }
        val trickPoints = cardPointsOnTable + 5
        val trumpSuit = state.trumpSuit
        val leadSuit = trick.leadSuit

        // --- Branch A: Partner is currently winning ---
        if (partnerWinning) {
            val safeNonOvertake = legal.filter { !canWinTrick(state, player.seat, it, plays) }
            val partnerSafe = isPartnerSafelyWinning(state, player.seat, plays, knowledge)
            if (partnerSafe) {
                // Feed vulnerable 10s / 5s (or endangered Aces) to partner's guaranteed trick!
                chooseBestPointFeed(
                    state = state,
                    seat = player.seat,
                    safeCandidates = safeNonOvertake.ifEmpty { legal },
                    knowledge = knowledge,
                )?.let { return it }
                return chooseBestDiscardOnLostTrick(
                    state = state,
                    seat = player.seat,
                    candidates = safeNonOvertake.ifEmpty { legal },
                    knowledge = knowledge,
                )
            }
            // Partner's card can still be beaten by an opponent behind us.
            // If huge points (>= 10 card pts) are on the table and we hold a safe lock card, overtake!
            if (cardPointsOnTable >= 10) {
                val safeLock = legal
                    .filter { isSafeTrickWinnerNow(state, player.seat, it, plays, knowledge) }
                    .filter { !it.isSpecial || cardPointsOnTable >= 15 }
                    .minWithOrNull(
                        compareBy<ShelemCard> { it.isSpecial }
                            .thenBy { it.suit == trumpSuit }
                            .thenBy { it.normalStrength },
                    )
                if (safeLock != null) return safeLock
            }
            // Otherwise do NOT feed points into a remaining opponent's hand — duck cleanly!
            return chooseBestDiscardOnLostTrick(
                state = state,
                seat = player.seat,
                candidates = safeNonOvertake.ifEmpty { legal },
                knowledge = knowledge,
            )
        }

        // --- Branch B: Opponent is currently winning ---
        val winners = legal.filter { canWinTrick(state, player.seat, it, plays) }
        if (winners.isEmpty()) {
            return chooseBestDiscardOnLostTrick(state, player.seat, legal, knowledge)
        }

        val suitWinners = winners.filter { !it.isSpecial && it.suit != trumpSuit }
        val trumpWinners = winners.filter { !it.isSpecial && it.suit == trumpSuit }
        val specialWinners = winners.filter { it.isSpecial }

        // --- Sub-branch B1: Last to act against opponents (100% guaranteed win!) ---
        if (lastToPlay) {
            // 1) Normal led-suit winner: ALWAYS win! Prefer banking vulnerable 10/5 over spending K/A.
            if (suitWinners.isNotEmpty()) {
                return pickBestGuaranteedWinner(state, player.seat, suitWinners, knowledge)
            }
            // 2) Trump winner (following trump or ruffing void):
            if (trumpWinners.isNotEmpty()) {
                val followingTrump = !trick.specialLead && leadSuit == trumpSuit
                // On last seat, ruffing any point trick (>= 5 card pts) or following trump to win is great.
                // Even on a 0-card-point trick, ruff if we have a vulnerable trump 10/5 or cheap small trump.
                val hasVulnerablePointTrump = trumpWinners.any {
                    it.points > 0 && it.rank?.id != "A" && isCashLeadBeatable(state, player.seat, it, knowledge)
                }
                val hasLowZeroTrump = trumpWinners.any { it.points == 0 && it.normalStrength <= 10 }
                if (followingTrump || cardPointsOnTable >= 5 || hasVulnerablePointTrump || hasLowZeroTrump || player.hand.size <= 5) {
                    return pickBestGuaranteedWinner(state, player.seat, trumpWinners, knowledge)
                }
            }
            // 3) Special winner on last seat (100% guaranteed capture!):
            if (specialWinners.isNotEmpty()) {
                val nonBossSpecial = specialWinners
                    .filter { hasHigherUnseenSpecial(it, knowledge) }
                    .minByOrNull { it.specialStrength }
                val bossSpecial = specialWinners
                    .filterNot { hasHigherUnseenSpecial(it, knowledge) }
                    .minByOrNull { it.specialStrength }
                // Escaping safely with Black Joker (when Red Joker/Barcode is unseen) on last seat
                // guarantees +15 + trickPoints instead of risking losing Black Joker to enemy Red Joker!
                if (nonBossSpecial != null && (cardPointsOnTable >= 5 || player.hand.size <= 6)) {
                    return nonBossSpecial
                }
                // Smash any meaningful point trick (>= 10 card pts) or endgame trick with a boss Special!
                if (cardPointsOnTable >= 10 || player.hand.size <= 3) {
                    return nonBossSpecial ?: bossSpecial ?: specialWinners.first()
                }
                // Don't waste Red Joker/Barcode on an empty 5-pt trick early if we have a 0-pt discard!
                val zeroDiscard = legal.filter { it.points == 0 && !it.isSpecial }
                if (zeroDiscard.isNotEmpty()) {
                    return chooseBestDiscardOnLostTrick(state, player.seat, zeroDiscard, knowledge)
                }
                return nonBossSpecial ?: bossSpecial ?: specialWinners.first()
            }
            return chooseBestDiscardOnLostTrick(state, player.seat, legal, knowledge)
        }

        // --- Sub-branch B2: Opponents STILL remain to play after us! ---
        val unseenSpecials = knowledge.remainingSpecialCount()

        // 1) Normal led-suit winners (non-trump)
        if (suitWinners.isNotEmpty()) {
            val safeSuitWinners = suitWinners.filter {
                isSafeTrickWinnerNow(state, player.seat, it, plays, knowledge)
            }
            if (safeSuitWinners.isNotEmpty()) {
                // Safe boss win! Prefer 0-point boss (K/Q/J) or safe Ace/10.
                return safeSuitWinners.minWithOrNull(
                    compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength },
                ) ?: safeSuitWinners.first()
            }
            // Not strictly guaranteed: NEVER expose a beatable 10 or 5 on seat 2/3!
            // Prefer a 0-point high winner (J/Q/K) if the trick has points or to force out enemy's Ace.
            val zeroSuitWinners = suitWinners.filter { it.points == 0 }
            if (zeroSuitWinners.isNotEmpty()) {
                return if (cardPointsOnTable >= 5) {
                    zeroSuitWinners.maxByOrNull { it.normalStrength } ?: zeroSuitWinners.first()
                } else {
                    zeroSuitWinners.minByOrNull { it.normalStrength } ?: zeroSuitWinners.first()
                }
            }
            // Only point suit winners (A, 10, 5): ONLY play Ace if higher cards don't beat it and
            // trick has real points (>= 10) AND ruff risk is low! Never donate a beatable 10/5!
            val aceWinner = suitWinners.firstOrNull {
                it.rank?.id == "A" && !isLikelyRuffable(state, player.seat, it.suit!!, knowledge, strictForPointCard = true)
            }
            if (aceWinner != null && cardPointsOnTable >= 10) {
                return aceWinner
            }
            return chooseBestDiscardOnLostTrick(state, player.seat, legal, knowledge)
        }

        // 2) Trump winners (either following a trump lead or ruffing a side suit)
        if (trumpWinners.isNotEmpty()) {
            val followingTrump = !trick.specialLead && leadSuit == trumpSuit
            val safeTrumpWinners = trumpWinners.filter {
                isSafeTrickWinnerNow(state, player.seat, it, plays, knowledge)
            }
            if (safeTrumpWinners.isNotEmpty() && (cardPointsOnTable >= 5 || followingTrump)) {
                return safeTrumpWinners.minWithOrNull(
                    compareBy<ShelemCard> { it.points }.thenBy { it.normalStrength },
                ) ?: safeTrumpWinners.first()
            }
            // CRITICAL: When unseen Jokers exist, NEVER throw trump A or trump 10 into an
            // opponent who still acts after us! Use a 0-point trump instead.
            val zeroTrumps = trumpWinners.filter { it.points == 0 }
            if (zeroTrumps.isNotEmpty()) {
                if (cardPointsOnTable >= 10) {
                    // Big points on table -> ruff/overtrump decisively with a strong 0-pt trump (K/Q/J or highest 0-pt)
                    return zeroTrumps.maxByOrNull { it.normalStrength } ?: zeroTrumps.first()
                }
                if (cardPointsOnTable >= 5 || (!followingTrump && trickPoints >= 5 && player.hand.count { it.suit == trumpSuit } >= 3)) {
                    // Small point trick or plenty of trumps -> ruff cheaply with lowest 0-pt trump
                    return zeroTrumps.minByOrNull { it.normalStrength } ?: zeroTrumps.first()
                }
            }
            // Only point trumps can win and Jokers are unseen -> DO NOT donate trump A/10 to a Joker!
            if (unseenSpecials == 0 && cardPointsOnTable >= 10) {
                val safeBossTrump = trumpWinners.firstOrNull { !isCashLeadBeatable(state, player.seat, it, knowledge) }
                if (safeBossTrump != null) return safeBossTrump
            }
            val nonWinningSafe = legal.filter { it !in winners }
            if (nonWinningSafe.isNotEmpty()) {
                return chooseBestDiscardOnLostTrick(state, player.seat, nonWinningSafe, knowledge)
            }
        }

        // 3) Special winners (Jokers / Barcode) with opponents still behind us:
        // NEVER play a non-boss Special (e.g. Black Joker) while a higher Special is unseen!
        val bossSpecials = specialWinners.filterNot { hasHigherUnseenSpecial(it, knowledge) }
        if (bossSpecials.isNotEmpty()) {
            // Smash big point tricks (enemy Ace + 5, enemy 10 + 5, or enemy Black Joker = 15+ card pts!)
            if (cardPointsOnTable >= 15 || (cardPointsOnTable >= 10 && player.hand.size <= 6)) {
                return bossSpecials.minByOrNull { it.specialStrength } ?: bossSpecials.first()
            }
        }
        // Otherwise save the Special and duck cheaply with a 0-point card!
        val nonSpecialDiscard = legal.filter { !it.isSpecial }
        if (nonSpecialDiscard.isNotEmpty()) {
            return chooseBestDiscardOnLostTrick(state, player.seat, nonSpecialDiscard, knowledge)
        }
        return specialWinners.minByOrNull { it.specialStrength } ?: legal.first()
    }

    /**
     * Among guaranteed winners on the last seat (or when no non-ally can beat us),
     * prefer banking our own vulnerable 10 or 5 (locking in +10/+5 points cleanly!)
     * while preserving higher control honors (A, K, Q) for future tricks.
     */
    private fun pickBestGuaranteedWinner(
        state: ShelemMatchState,
        seat: Int,
        winners: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard {
        val vulnerableTen = winners.firstOrNull {
            it.rank?.id == "10" && isCashLeadBeatable(state, seat, it, knowledge)
        }
        if (vulnerableTen != null) return vulnerableTen
        val vulnerableFive = winners.firstOrNull {
            it.rank?.id == "5" && isCashLeadBeatable(state, seat, it, knowledge)
        }
        if (vulnerableFive != null) return vulnerableFive
        val zeroPointWinner = winners.filter { it.points == 0 }.minByOrNull { it.normalStrength }
        if (zeroPointWinner != null) return zeroPointWinner
        // Prefer 10 or 5 over spending an Ace if both win!
        return winners.minWithOrNull(
            compareBy<ShelemCard> { if (it.rank?.id == "A") 1 else 0 }
                .thenByDescending { it.points }
                .thenBy { it.normalStrength },
        ) ?: winners.first()
    }

    /**
     * Tactical score used by the Hard bot as a point- and joker-aware tie-breaker
     * and guidance signal alongside PIMC Monte Carlo rollouts.
     */
    fun evaluateTacticalMoveSignal(
        state: ShelemMatchState,
        player: ShelemPlayer,
        card: ShelemCard,
        knowledge: ShelemBotKnowledge,
    ): Int {
        val trick = state.currentTrick
        val trumpSuit = state.trumpSuit
        val unseenSpecials = knowledge.remainingSpecialCount()

        if (trick == null || trick.plays.isEmpty()) {
            if (state.firstLeadPending) {
                val preferredTrump = trumpSuit ?: bestTrumpSuit(player.hand)
                var score = 0
                if (card.isSpecial) return -500
                if (card.suit == preferredTrump) score += 60
                if (unseenSpecials > 0) {
                    // Heavy penalty for throwing Ace/10/5 of trump into unseen Jokers on Trick 1!
                    score -= card.points * 9
                    if (card.points == 0 && card.normalStrength <= 9) score += 25
                } else {
                    if (card.rank?.id == "A" && card.suit == preferredTrump) score += 50
                    else if (card.points > 0) score -= card.points * 4
                }
                return score
            }
            var score = 0
            if (card.isSpecial) {
                if (hasHigherUnseenSpecial(card, knowledge)) return -180
                return if (player.hand.size <= 3) 45 else -25
            }
            val beatable = isCashLeadBeatable(state, player.seat, card, knowledge)
            if (!beatable) {
                score += 42 + card.points * 2
            } else {
                // Penalize leading beatable point cards (especially Aces/10s into unseen Jokers/ruffs).
                score -= card.points * 7
                if (card.suit == trumpSuit && unseenSpecials > 0 && card.points > 0) score -= 50
                if (card.points == 0) score += 18 - card.normalStrength
            }
            if (player.teamId == state.declaringTeam && card.suit == trumpSuit && card.points == 0) {
                val unseenTrumps = knowledge.unseenCards.count { it.isSpecial || it.suit == trumpSuit }
                if (unseenTrumps > 0) score += 22
            }
            return score
        }

        val plays = trick.plays
        val currentWinner = trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner?.let { isScoringAlly(state, player.seat, it.seat) } == true
        val remainingOpponents = remainingNonAllySeats(state, player.seat, plays)
        val lastToPlay = remainingOpponents.isEmpty()
        val cardPointsOnTable = plays.sumOf { it.card.points }
        val canWin = canWinTrick(state, player.seat, card, plays)

        if (partnerWinning) {
            val partnerSafe = isPartnerSafelyWinning(state, player.seat, plays, knowledge)
            if (partnerSafe) {
                if (card.isSpecial) return -140
                if (canWin) return -55
                val feedPick = chooseBestPointFeed(state, player.seat, listOf(card), knowledge)
                return if (feedPick != null) 45 + card.points * 3 else 15 - card.points * 2 - card.normalStrength / 2
            }
            // Partner winning unsafely: protect points unless locking huge points safely.
            if (canWin && cardPointsOnTable >= 10 && isSafeTrickWinnerNow(state, player.seat, card, plays, knowledge)) {
                return 35 - if (card.isSpecial) 20 else 0
            }
            return -card.points * 6 - (if (card.isSpecial) 120 else 0) - card.normalStrength / 2
        }

        if (!canWin) {
            return -card.points * 8 - (if (card.isSpecial) 160 else 0) - card.normalStrength
        }

        // Opponent winning and this card can win:
        if (lastToPlay) {
            var score = 40 + cardPointsOnTable * 3
            if (card.isSpecial) {
                val nonBoss = hasHigherUnseenSpecial(card, knowledge)
                score += if (cardPointsOnTable >= 10 || nonBoss) 15 else -55
            } else {
                if ((card.rank?.id == "10" || card.rank?.id == "5") && isCashLeadBeatable(state, player.seat, card, knowledge)) {
                    score += 24 // Bank vulnerable 10/5 cleanly!
                }
                if (card.rank?.id == "A") score -= 8
            }
            return score
        }

        // Opponents still behind us:
        val safeWin = isSafeTrickWinnerNow(state, player.seat, card, plays, knowledge)
        if (card.isSpecial) {
            if (hasHigherUnseenSpecial(card, knowledge)) return -180
            return if (cardPointsOnTable >= 15) 65 else if (cardPointsOnTable >= 10) 15 else -85
        }
        var score = if (safeWin) 36 + cardPointsOnTable * 2 else 10 + cardPointsOnTable
        if (!safeWin && card.points > 0) {
            // Exposing an Ace/10/5 to opponents still acting behind us is dangerous!
            score -= card.points * 6
            if (card.suit == trumpSuit && unseenSpecials > 0) score -= 45
        }
        return score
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
