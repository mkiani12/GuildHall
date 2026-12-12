package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsPlay
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import kotlin.random.Random

/**
 * Tactical AI for Classic (2–5P) and Cancelling (4–10P) Hearts with three distinct difficulty levels:
 *
 * • Easy: casual, forgiving play with basic penalty avoidance and occasional mistakes.
 * • Medium: strong club-level Hearts — void-creating 3-card passes, Trick-1 high-Club
 *   sloughing, post-Q♠ awareness, void-aware leads, Omnibus J♦ sniping, duplicate-cancellation
 *   ducking & kitty awareness in Cancelling Hearts, and Moon defense.
 * • Hard: full public card-counting + inferred rival voids, active Shoot-the-Moon offense
 *   when dealt a Moon hand, proactive early Moon disruption, Spade bleeding to flush Q♠,
 *   targeted duplicate cancellation (escaping penalties or triggering withheld kitties),
 *   and expected-risk trick scoring. Never inspects hidden rival hands.
 */
object HeartsBotEngine {

    fun choosePassCards(
        state: HeartsMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): List<String> {
        val player = state.playerAt(seat) ?: return emptyList()
        val hand = player.sortedHand()
        val passCount = state.passCardCount
        if (hand.size <= passCount) return hand.map { it.id }

        val difficulty = player.difficulty
        if (difficulty == HeartsDifficulty.EASY && random.nextFloat() < 0.35f) {
            return hand.shuffled(random).take(passCount).map { it.id }
        }

        val jackBonus = state.rules.jackOfDiamondsBonus

        // Hard bot Moon-shooting pass: if dealt a genuine Shoot-the-Moon hand, KEEP all high Hearts,
        // Q♠/A♠/K♠, and side Aces — pass the lowest weak losing side-suit cards instead!
        if (difficulty == HeartsDifficulty.HARD && HeartsBotKnowledge.isStrongMoonPassHand(hand, state.isCancelling)) {
            return hand.sortedBy { card ->
                var keepValue = card.rank.strength * 4
                if (card.isHeart) keepValue += 30
                if (card.isQueenOfSpades) keepValue += 35
                if (card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) keepValue += 24
                if (card.rank == HeartsRank.ACE) keepValue += 28
                if (card.matchKey == state.openingLeadCardId) keepValue -= 10
                keepValue
            }.take(passCount).map { it.id }
        }

        val suitCounts = hand.groupingBy { it.suit }.eachCount()
        val spadeCount = suitCounts[HeartsSuit.SPADES] ?: 0
        val lowSpadesCount = hand.count { it.suit == HeartsSuit.SPADES && it.rank.strength < HeartsRank.QUEEN.strength }
        val matchKeyCounts = hand.groupingBy { it.matchKey }.eachCount()

        // Medium/Hard: evaluate creating a complete 0-card void in Clubs or Diamonds
        val maxVoidSize = passCount.coerceAtMost(4)
        val voidCandidateSuit = if (difficulty != HeartsDifficulty.EASY && state.seatCount >= 3) {
            listOf(HeartsSuit.CLUBS, HeartsSuit.DIAMONDS)
                .filter { suit ->
                    val cards = hand.filter { it.suit == suit }
                    cards.size in 1..maxVoidSize &&
                        !(jackBonus && suit == HeartsSuit.DIAMONDS && cards.any { it.isJackOfDiamonds }) &&
                        !(spadeCount <= 3 && hand.count { it.suit == HeartsSuit.SPADES && it.rank.strength >= HeartsRank.QUEEN.strength } >= 2 && cards.size >= passCount)
                }
                .minByOrNull { suit ->
                    val cards = hand.filter { it.suit == suit }
                    cards.size * 10 - cards.sumOf { it.rank.strength } / 3
                }
        } else {
            null
        }

        val scored = hand.map { card ->
            var passPriority = card.rank.strength * 2.0

            // High Spades (Q♠ / A♠ / K♠): dump unless heavily cushioned by 4+ low Spades!
            if (card.isQueenOfSpades) {
                passPriority += if (lowSpadesCount <= 3) 65.0 else if (difficulty == HeartsDifficulty.HARD) -5.0 else 30.0
            }
            if (card.suit == HeartsSuit.SPADES && card.rank == HeartsRank.ACE) {
                passPriority += if (lowSpadesCount <= 3) 56.0 else 14.0
            }
            if (card.suit == HeartsSuit.SPADES && card.rank == HeartsRank.KING) {
                passPriority += if (lowSpadesCount <= 3) 48.0 else 10.0
            }

            // High Hearts (A♥ / K♥ / Q♥ / J♥) are huge liabilities when Hearts break
            if (card.isHeart) {
                passPriority += when {
                    card.rank == HeartsRank.ACE -> 38.0
                    card.rank == HeartsRank.KING -> 32.0
                    card.rank == HeartsRank.QUEEN -> 24.0
                    card.rank == HeartsRank.JACK -> 15.0
                    card.rank.strength <= 5 -> -16.0
                    else -> 4.0
                }
            }

            // Protect opening starter card (2♣, 3♣, or 0♣ Black Joker) and 0♦ Red Joker unless voiding
            if (card.matchKey == state.openingLeadCardId && voidCandidateSuit != HeartsSuit.CLUBS) {
                passPriority -= 18.0
            }
            if (card.isJoker) {
                passPriority -= 22.0
            }

            // In Cancelling Hearts, holding BOTH copies of a high card is slightly less dangerous (we can split them),
            // whereas a singleton Ace/King can be trapped — prioritize passing singleton high cards slightly higher.
            if (state.isCancelling && (matchKeyCounts[card.matchKey] ?: 0) >= 2 && card.rank.strength >= HeartsRank.QUEEN.strength && !card.isQueenOfSpades) {
                passPriority += 6.0 // Passing one half of a high pair breaks our risk!
            }

            // Protect Jack of Diamonds (-10) when Omnibus is active
            if (jackBonus && card.isJackOfDiamonds) {
                passPriority -= 50.0
            }

            // Active void-creation bonus in short Clubs/Diamonds on Medium/Hard!
            if (card.suit == voidCandidateSuit) {
                val count = suitCounts[card.suit] ?: 0
                passPriority += when {
                    difficulty == HeartsDifficulty.HARD && count <= 2 -> 34.0
                    difficulty == HeartsDifficulty.HARD && count == 3 -> 24.0
                    count <= 2 -> 20.0
                    else -> 12.0
                }
            } else if (difficulty == HeartsDifficulty.HARD && (card.suit == HeartsSuit.CLUBS || card.suit == HeartsSuit.DIAMONDS)) {
                if (card.rank.strength >= HeartsRank.QUEEN.strength) passPriority += 12.0
            }

            card to passPriority
        }

        return scored
            .sortedByDescending { it.second }
            .take(passCount)
            .map { it.first.id }
    }

    fun chooseCard(
        state: HeartsMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): HeartsCard? {
        val legal = HeartsEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val player = state.playerAt(seat) ?: return legal.first()
        val difficulty = player.difficulty
        if (difficulty == HeartsDifficulty.EASY && random.nextFloat() < 0.34f) {
            return legal[random.nextInt(legal.size)]
        }

        val knowledge = HeartsBotKnowledge.fromState(state, seat)
        val trick = state.currentTrick
        val plays = trick?.plays.orEmpty()
        val jackBonus = state.rules.jackOfDiamondsBonus
        val isFirstTrick = state.completedTricks.isEmpty() && (trick?.index ?: 0) == 0
        val moonThreatSeat = detectMoonThreat(state, seat, difficulty)
        val attemptingMoon = difficulty == HeartsDifficulty.HARD && isAttemptingMoon(state, seat, knowledge)

        if (plays.isEmpty()) {
            return if (attemptingMoon) {
                chooseMoonLeadCard(legal, knowledge)
            } else {
                chooseLeadCard(state, legal, knowledge, difficulty, jackBonus, moonThreatSeat)
            }
        }

        val leadSuit = plays.first().card.suit
        val currentWinner = state.trickWinner(plays)
        val currentHighestStrength = currentWinner?.card?.rank?.strength ?: -1
        val isLastToAct = plays.size == state.seatCount - 1
        val followingSuit = legal.all { it.suit == leadSuit }

        // Combine penalties & J♦ bonuses from BOTH the active trick AND any withheld kitty!
        val kittyQueens = state.withheldCards.count { it.isQueenOfSpades }
        val kittyHearts = state.withheldCards.count { it.isHeart }
        val kittyJacks = if (jackBonus) state.withheldCards.count { it.isJackOfDiamonds } else 0

        val trickHasQueen = plays.any { it.card.isQueenOfSpades } || kittyQueens > 0
        val trickHearts = plays.count { it.card.isHeart } + kittyHearts
        val trickPenaltyPoints = trickHearts + (plays.count { it.card.isQueenOfSpades } + kittyQueens) * 13
        val trickHasPenalty = trickPenaltyPoints > 0
        val trickJacksCount = (if (jackBonus) plays.count { it.card.isJackOfDiamonds } else 0) + kittyJacks
        val trickHasJackDiamonds = trickJacksCount > 0

        // Active Shoot-the-Moon play on Hard: grab every point trick and keep control!
        if (attemptingMoon) {
            return chooseMoonFollowCard(
                state = state,
                seat = seat,
                plays = plays,
                legal = legal,
                followingSuit = followingSuit,
                currentHighestStrength = currentHighestStrength,
                isLastToAct = isLastToAct,
                knowledge = knowledge,
            )
        }

        // Case A: Following the led suit
        if (followingSuit) {
            // 1. TRICK 1 SAFE SLOUGH: On Trick 1 (when no penalties can be played),
            //    dump our highest Club (A♣/K♣/Q♣) safely for 0 points on Medium/Hard!
            if (isFirstTrick && difficulty != HeartsDifficulty.EASY && state.seatCount >= 3 && !trickHasPenalty) {
                val highestSafeClub = legal.filterNot { it.isQueenOfSpades }
                    .maxByOrNull { it.rank.strength }
                if (highestSafeClub != null && highestSafeClub.rank.strength >= HeartsRank.TEN.strength) {
                    return highestSafeClub
                }
            }

            // 2. MOON DEFENSE: If a rival is threatening a Moon sweep and is currently winning a penalty trick,
            //    overtake (or cancel in Cancelling Hearts!) to shatter the Moon!
            if (difficulty != HeartsDifficulty.EASY && moonThreatSeat != null &&
                currentWinner?.seat == moonThreatSeat && trickHasPenalty
            ) {
                val moonPts = state.rules.moonPoints
                val shooter = state.playerAt(moonThreatSeat)
                val shooterRawPoints = (shooter?.capturedHeartsCount ?: 0) + (shooter?.effectiveQueenCount ?: 0) * 13
                val emergencyBlock = shooterRawPoints >= (moonPts - 6)
                val overtaking = legal.filter { c ->
                    val nextWinner = state.trickWinner(plays + HeartsPlay(seat, c))
                    nextWinner?.seat == seat
                }
                if (overtaking.isNotEmpty() && (!trickHasQueen || emergencyBlock)) {
                    return overtaking.minByOrNull { it.rank.strength }
                }
            }

            // 3. OMNIBUS J♦ (-10) SNIPING: If J♦ is on the table (or in withheld kitty!) with favorable net value, win it!
            val netJackValue = trickJacksCount * 10 - trickPenaltyPoints
            if (trickHasJackDiamonds && !trickHasQueen && netJackValue >= 6) {
                val winning = legal.filter { c ->
                    val nextWinner = state.trickWinner(plays + HeartsPlay(seat, c))
                    nextWinner?.seat == seat
                }
                if (winning.isNotEmpty() && (isLastToAct || (difficulty != HeartsDifficulty.EASY && knowledge.remainingSeatsVoidInCount(state, leadSuit) == 0))) {
                    return winning.maxByOrNull { it.rank.strength }
                }
            }

            // 4. SPADES SPECIAL: If A♠ or K♠ is ALREADY winning on the table (and won't be cancelled by us), slip Q♠ safely underneath!
            if (leadSuit == HeartsSuit.SPADES && currentHighestStrength > HeartsRank.QUEEN.strength) {
                val safeQueen = legal.firstOrNull { c ->
                    c.isQueenOfSpades && state.trickWinner(plays + HeartsPlay(seat, c))?.seat != seat
                }
                if (safeQueen != null) return safeQueen
            }

            // 5. CANCELLING HEARTS SMART CANCELLATION & SAFE DUCKING:
            //    Evaluate every candidate using exact post-cancellation trickWinner simulation!
            if (state.isCancelling) {
                // Cards that do NOT leave us as the trick winner after cancellation
                val safeNonWinning = legal.filter { c ->
                    val simulatedWinner = state.trickWinner(plays + HeartsPlay(seat, c))
                    simulatedWinner?.seat != seat
                }

                // Last to act on a clean (zero penalty, zero kitty penalty) trick: slough our HIGHEST non-Q♠ card safely!
                if (isLastToAct && !trickHasPenalty) {
                    val safeSloughPool = legal.filterNot { it.isQueenOfSpades }
                    return safeSloughPool.maxByOrNull { it.rank.strength } ?: legal.maxByOrNull { it.rank.strength }
                }

                if (safeNonWinning.isNotEmpty()) {
                    // Prefer playing a high cancelling duplicate on a penalty trick (sheds a high dangerous card AND avoids winning!)
                    if (trickHasPenalty && difficulty != HeartsDifficulty.EASY) {
                        val safeNonQueen = safeNonWinning.filterNot { it.isQueenOfSpades }.ifEmpty { safeNonWinning }
                        val cancellingCards = safeNonQueen.filter { c -> plays.any { it.card.matchKey == c.matchKey } }
                        if (cancellingCards.isNotEmpty()) {
                            return cancellingCards.maxByOrNull { it.rank.strength }
                        }
                        return safeNonQueen.maxByOrNull { it.rank.strength }
                    }
                    // On clean tricks, duck with highest safe non-Q♠ card (avoiding accidentally triggering a withheld kitty when we'd prefer a rival to win cleanly unless sloughing high)
                    val safeNonQueen = safeNonWinning.filterNot { it.isQueenOfSpades }.ifEmpty { safeNonWinning }
                    return safeNonQueen.maxByOrNull { it.rank.strength }
                }

                // Every card currently makes us win — if last to act, slough highest non-Q♠; else play lowest non-Q♠
                val nonQueen = legal.filterNot { it.isQueenOfSpades }.ifEmpty { legal }
                if (isLastToAct) return nonQueen.maxByOrNull { it.rank.strength }
                return nonQueen.minByOrNull { it.rank.strength }
            }

            // 5b. CLASSIC HEARTS LAST SEAT CLEAN TRICK
            if (isLastToAct && !trickHasPenalty) {
                val safeSloughPool = legal.filterNot { it.isQueenOfSpades }
                return safeSloughPool.maxByOrNull { it.rank.strength } ?: legal.maxByOrNull { it.rank.strength }
            }

            // 6. CLASSIC SAFE DUCKING: Play the highest card strictly below the current winner!
            val duckingCards = legal.filter { it.rank.strength < currentHighestStrength }
            if (duckingCards.isNotEmpty()) {
                return duckingCards.maxByOrNull { it.rank.strength }
            }

            // 7. FORCED TO OVERTAKE
            val nonQueen = legal.filterNot { it.isQueenOfSpades }.ifEmpty { legal }
            if (isLastToAct) {
                return nonQueen.maxByOrNull { it.rank.strength }
            }
            if (difficulty == HeartsDifficulty.HARD) {
                val lowestWinner = nonQueen.minByOrNull { it.rank.strength }!!
                val higherOut = knowledge.cardsHigherUnseen(lowestWinner)
                val remainingVoids = knowledge.remainingSeatsVoidInCount(state, leadSuit)
                val remainingActors = (state.seatCount - 1) - plays.size
                if (higherOut == 0 && remainingVoids == 0 && !trickHasPenalty) {
                    return nonQueen.maxByOrNull { it.rank.strength }
                }
                if (higherOut >= remainingActors.coerceAtLeast(1)) {
                    return lowestWinner
                }
                return lowestWinner
            }
            return nonQueen.minByOrNull { it.rank.strength }
        }

        // Case B: VOID IN LED SUIT — Prime dumping opportunity!
        return chooseVoidDumpCard(
            legal = legal,
            knowledge = knowledge,
            difficulty = difficulty,
            jackBonus = jackBonus,
            moonThreatSeat = moonThreatSeat,
            currentWinnerSeat = currentWinner?.seat,
        )
    }

    private fun chooseVoidDumpCard(
        legal: List<HeartsCard>,
        knowledge: HeartsBotKnowledge,
        difficulty: HeartsDifficulty,
        jackBonus: Boolean,
        moonThreatSeat: Int?,
        currentWinnerSeat: Int?,
    ): HeartsCard {
        val feedingMoonShooter = moonThreatSeat != null && currentWinnerSeat == moonThreatSeat

        if (!feedingMoonShooter) {
            // 1. Always dump Queen of Spades!
            legal.firstOrNull { it.isQueenOfSpades }?.let { return it }

            // 2. Dump A♠ / K♠ ONLY while at least one Q♠ is still a live unseen threat!
            if (knowledge.queenOfSpadesStillThreat) {
                legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.ACE }?.let { return it }
                legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.KING }?.let { return it }
            }

            // 3. Dump highest Heart! (On Hard with a Moon threat active elsewhere, save our single highest Heart as a stopper if we have >= 2 Hearts)
            val hearts = legal.filter { it.isHeart }.sortedByDescending { it.rank.strength }
            if (hearts.isNotEmpty()) {
                if (difficulty == HeartsDifficulty.HARD && moonThreatSeat != null && hearts.size >= 2) {
                    return hearts[1]
                }
                return hearts.first()
            }
        }

        // 4. Shed dangerous high non-Hearts, protecting J♦ (if Omnibus) and creating voids in short suits!
        val suitCounts = knowledge.ownHand.groupingBy { it.suit }.eachCount()
        val pool = legal
            .filterNot { feedingMoonShooter && it.isPenaltyCard }
            .ifEmpty { legal }
            .filterNot { jackBonus && it.isJackOfDiamonds }
            .ifEmpty { legal }

        return pool.maxByOrNull { card ->
            var dumpScore = card.rank.strength * 3.0
            val len = suitCounts[card.suit] ?: 4
            if (difficulty != HeartsDifficulty.EASY && len <= 2 && card.rank.strength >= HeartsRank.NINE.strength) {
                dumpScore += 14.0
            }
            if (knowledge.queenOfSpadesStillThreat && card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) {
                dumpScore += 28.0
            }
            if (card.rank.strength <= 4) dumpScore -= 12.0
            dumpScore
        } ?: legal.first()
    }

    private fun chooseLeadCard(
        state: HeartsMatchState,
        legal: List<HeartsCard>,
        knowledge: HeartsBotKnowledge,
        difficulty: HeartsDifficulty,
        jackBonus: Boolean,
        moonThreatSeat: Int?,
    ): HeartsCard {
        val nonQueen = legal.filterNot { it.isQueenOfSpades }
        val pool = nonQueen.ifEmpty { legal }

        val kittyHasPenalty = state.withheldCards.any { it.isPenaltyCard }

        // 1. SPADE BLEEDING TO FLUSH Q♠ (Medium/Hard) when no dangerous penalty kitty is sitting in the center
        if (difficulty != HeartsDifficulty.EASY && !kittyHasPenalty && knowledge.queenOfSpadesStillThreat && moonThreatSeat == null) {
            val mySpades = pool.filter { it.suit == HeartsSuit.SPADES }
            val hasDangerSpade = knowledge.ownHand.any {
                it.suit == HeartsSuit.SPADES && it.rank.strength >= HeartsRank.QUEEN.strength
            }
            if (!hasDangerSpade && mySpades.isNotEmpty() && knowledge.unseenInSuit(HeartsSuit.SPADES) >= 2) {
                val safeFlush = mySpades.filter { it.rank.strength < HeartsRank.QUEEN.strength }
                if (safeFlush.isNotEmpty()) {
                    return safeFlush.maxByOrNull { it.rank.strength }!!
                }
            }
        }

        // 2. Score every legal lead card by expected safety (card counting + inferred voids + kitty danger!)
        return pool.minByOrNull { card ->
            var risk = card.rank.strength * 3.0
            val higherUnseen = knowledge.cardsHigherUnseen(card)
            val lowerUnseen = knowledge.cardsLowerUnseen(card)
            val rivalsVoid = knowledge.rivalsVoidInCount(state, card.suit)
            val unseenInSuit = knowledge.unseenInSuit(card.suit)

            risk -= (higherUnseen.coerceAtMost(4)) * 5.0
            if (higherUnseen == 0 && unseenInSuit > 0) risk += if (kittyHasPenalty) 46.0 else 28.0
            if (rivalsVoid > 0 && (knowledge.queenOfSpadesStillThreat || knowledge.unseenHeartsCount > 0)) {
                risk += rivalsVoid * 22.0
            }
            if (difficulty == HeartsDifficulty.HARD && unseenInSuit in 1..(state.seatCount - 1) && (knowledge.queenOfSpadesStillThreat || knowledge.unseenHeartsCount > 0)) {
                risk += 16.0
            }
            // In Cancelling Hearts, leading a card whose twin copy is STILL unseen gives a small safety bonus
            // because a rival might cancel our lead!
            if (state.isCancelling && difficulty == HeartsDifficulty.HARD && knowledge.unseenCopiesOf(card.matchKey) > 0) {
                risk -= 4.0
            }
            if (knowledge.queenOfSpadesStillThreat && card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) {
                risk += 75.0
            }
            if (card.isHeart) {
                risk += if (higherUnseen >= 2 && card.rank.strength <= 6 && moonThreatSeat == null && !kittyHasPenalty) 4.0 else 22.0
            }
            if (jackBonus && card.isJackOfDiamonds) {
                risk += 32.0
            }
            if (lowerUnseen == 0 && higherUnseen >= 3) risk -= 4.0

            risk
        } ?: legal.first()
    }

    private fun isAttemptingMoon(
        state: HeartsMatchState,
        seat: Int,
        knowledge: HeartsBotKnowledge,
    ): Boolean {
        val self = state.playerAt(seat) ?: return false
        val anyRivalHasPenalty = state.players.any {
            it.seat != seat && (it.capturedHeartsCount > 0 || it.effectiveQueenCount > 0)
        }
        if (anyRivalHasPenalty) return false
        val myRawPoints = self.capturedHeartsCount + self.effectiveQueenCount * 13
        val bossCount = knowledge.ownHand.count { knowledge.isBossInSuit(it) }
        val highHearts = knowledge.ownHand.count { it.isHeart && it.rank.strength >= HeartsRank.JACK.strength }
        val remainingHandSize = knowledge.ownHand.size
        if (remainingHandSize == 0) return false
        val minPts = if (state.isCancelling) 20 else 10
        if (myRawPoints >= minPts && bossCount >= (remainingHandSize / 2).coerceAtLeast(2)) return true
        return myRawPoints >= (if (state.isCancelling) 10 else 4) &&
            highHearts >= 3 &&
            bossCount >= (remainingHandSize * 2 / 3)
    }

    private fun chooseMoonLeadCard(
        legal: List<HeartsCard>,
        knowledge: HeartsBotKnowledge,
    ): HeartsCard {
        val bossCards = legal.filter { knowledge.isBossInSuit(it) }
        if (bossCards.isNotEmpty()) {
            val bossHearts = bossCards.filter { it.isHeart }
            if (bossHearts.isNotEmpty()) return bossHearts.maxByOrNull { it.rank.strength }!!
            return bossCards.maxByOrNull { it.rank.strength }!!
        }
        return legal.maxByOrNull { it.rank.strength } ?: legal.first()
    }

    private fun chooseMoonFollowCard(
        state: HeartsMatchState,
        seat: Int,
        plays: List<HeartsPlay>,
        legal: List<HeartsCard>,
        followingSuit: Boolean,
        currentHighestStrength: Int,
        isLastToAct: Boolean,
        knowledge: HeartsBotKnowledge,
    ): HeartsCard {
        if (followingSuit) {
            val winners = legal.filter { c ->
                if (state.isCancelling) {
                    state.trickWinner(plays + HeartsPlay(seat, c))?.seat == seat
                } else {
                    c.rank.strength > currentHighestStrength
                }
            }
            if (winners.isNotEmpty()) {
                return if (isLastToAct) {
                    winners.minByOrNull { it.rank.strength }!!
                } else {
                    winners.maxByOrNull { it.rank.strength }!!
                }
            }
            return legal.minByOrNull { it.rank.strength } ?: legal.first()
        }
        val nonPenalty = legal.filterNot { it.isPenaltyCard }.ifEmpty { legal }
        return nonPenalty.minByOrNull {
            it.rank.strength + if (knowledge.isBossInSuit(it)) 30 else 0
        } ?: legal.first()
    }

    /**
     * Decides whether a Moon-shooting bot should subtract 26/52 from itself or add 26/52 to rivals.
     */
    fun shouldSubtractMoonFromSelf(state: HeartsMatchState, shooterSeat: Int): Boolean {
        val shooter = state.playerAt(shooterSeat) ?: return false
        val moonPts = state.rules.moonPoints
        val rivals = state.players.filter { it.seat != shooterSeat }
        val wouldEndWithAdd = rivals.any { it.totalScore + moonPts >= state.rules.targetScore }
        if (!wouldEndWithAdd) {
            return shooter.totalScore >= state.rules.targetScore - (moonPts - 6)
        }
        val minRivalAfterAdd = rivals.minOfOrNull { it.totalScore + moonPts } ?: Int.MAX_VALUE
        val shooterWinsWithAdd = shooter.totalScore < minRivalAfterAdd
        return !shooterWinsWithAdd
    }

    private fun detectMoonThreat(
        state: HeartsMatchState,
        selfSeat: Int,
        difficulty: HeartsDifficulty,
    ): Int? {
        val scorers = state.players.filter { it.capturedHeartsCount > 0 || it.effectiveQueenCount > 0 }
        if (scorers.size != 1) return null
        val sole = scorers.first()
        if (sole.seat == selfSeat) return null
        val rawPoints = sole.capturedHeartsCount + sole.effectiveQueenCount * 13
        val scale = if (state.isCancelling) 2 else 1
        val threshold = when (difficulty) {
            HeartsDifficulty.HARD -> 10 * scale
            HeartsDifficulty.MEDIUM -> 14 * scale
            HeartsDifficulty.EASY -> 20 * scale
        }
        return if (rawPoints >= threshold) sole.seat else null
    }
}
