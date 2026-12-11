package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import kotlin.random.Random

/**
 * Tactical AI for 2–5 player Hearts with three genuinely distinct difficulty levels:
 *
 * • Easy: casual, forgiving play with basic penalty avoidance and occasional mistakes.
 * • Medium: strong club-level Hearts — void-creating 3-card passes, Trick-1 high-Club
 *   sloughing, post-Q♠ awareness (stops dumping A♠/K♠ once Q♠ is gone), void-aware leads,
 *   Omnibus J♦ sniping, and Moon defense.
 * • Hard: full public card-counting + inferred rival voids, active Shoot-the-Moon offense
 *   when dealt a Moon hand, proactive early Moon disruption (holding a Heart stopper),
 *   Spade bleeding to flush Q♠, and expected-risk trick scoring.
 *   Never inspects hidden rival hands.
 */
object HeartsBotEngine {

    fun choosePassCards(
        state: HeartsMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): List<String> {
        val player = state.playerAt(seat) ?: return emptyList()
        val hand = player.sortedHand()
        if (hand.size <= 3) return hand.map { it.id }

        val difficulty = player.difficulty
        if (difficulty == HeartsDifficulty.EASY && random.nextFloat() < 0.35f) {
            return hand.shuffled(random).take(3).map { it.id }
        }

        val jackBonus = state.rules.jackOfDiamondsBonus

        // Hard bot Moon-shooting pass: if dealt a genuine Shoot-the-Moon hand, KEEP all high Hearts,
        // Q♠/A♠/K♠, and side Aces — pass the 3 lowest weak losing side-suit cards instead!
        if (difficulty == HeartsDifficulty.HARD && HeartsBotKnowledge.isStrongMoonPassHand(hand)) {
            return hand.sortedBy { card ->
                var keepValue = card.rank.strength * 4
                if (card.isHeart) keepValue += 30
                if (card.isQueenOfSpades) keepValue += 35
                if (card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) keepValue += 24
                if (card.rank == HeartsRank.ACE) keepValue += 28
                if (card.isTwoOfClubs) keepValue -= 10
                keepValue
            }.take(3).map { it.id }
        }

        val suitCounts = hand.groupingBy { it.suit }.eachCount()
        val spadeCount = suitCounts[HeartsSuit.SPADES] ?: 0
        val lowSpadesCount = hand.count { it.suit == HeartsSuit.SPADES && it.rank.strength < HeartsRank.QUEEN.strength }

        // Medium/Hard: evaluate creating a complete 0-card void in Clubs or Diamonds (size 1..3)
        val voidCandidateSuit = if (difficulty != HeartsDifficulty.EASY && state.seatCount >= 3) {
            listOf(HeartsSuit.CLUBS, HeartsSuit.DIAMONDS)
                .filter { suit ->
                    val cards = hand.filter { it.suit == suit }
                    cards.size in 1..3 &&
                        !(jackBonus && suit == HeartsSuit.DIAMONDS && cards.any { it.isJackOfDiamonds }) &&
                        // Only void if we aren't giving up critical Q♠/A♠/K♠ dumping slots
                        !(spadeCount <= 3 && hand.count { it.suit == HeartsSuit.SPADES && it.rank.strength >= HeartsRank.QUEEN.strength } >= 2 && cards.size == 3)
                }
                .minByOrNull { suit ->
                    val cards = hand.filter { it.suit == suit }
                    // Prefer voiding a suit whose cards are higher/more dangerous and small enough to leave room for Spade dumps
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
                    card.rank.strength <= 5 -> -16.0 // Low Hearts are great safe ducks!
                    else -> 4.0
                }
            }

            // Protect 2♣ (free safe lead on trick 1) unless voiding Clubs
            if (card.isTwoOfClubs && voidCandidateSuit != HeartsSuit.CLUBS) {
                passPriority -= 18.0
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
                // High Aces/Kings in long suits are dangerous late-hand trick winners
                if (card.rank.strength >= HeartsRank.QUEEN.strength) passPriority += 12.0
            }

            card to passPriority
        }

        return scored
            .sortedByDescending { it.second }
            .take(3)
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
        val currentHighestStrength = currentWinner?.card?.rank?.strength ?: 0
        val isLastToAct = plays.size == state.seatCount - 1
        val followingSuit = legal.all { it.suit == leadSuit }
        val trickHasQueen = plays.any { it.card.isQueenOfSpades }
        val trickHearts = plays.count { it.card.isHeart }
        val trickHasPenalty = trickHasQueen || trickHearts > 0
        val trickHasJackDiamonds = jackBonus && plays.any { it.card.isJackOfDiamonds }

        // Active Shoot-the-Moon play on Hard: grab every point trick and keep control!
        if (attemptingMoon) {
            return chooseMoonFollowCard(
                legal = legal,
                followingSuit = followingSuit,
                currentHighestStrength = currentHighestStrength,
                isLastToAct = isLastToAct,
                trickHasPenalty = trickHasPenalty,
                knowledge = knowledge,
            )
        }

        // Case A: Following the led suit
        if (followingSuit) {
            // 1. TRICK 1 SAFE SLOUGH: On Trick 1 (when no penalties can be played),
            //    dump our highest Club (A♣/K♣/Q♣) safely for 0 points on Medium/Hard!
            if (isFirstTrick && difficulty != HeartsDifficulty.EASY && state.seatCount >= 3) {
                val highestSafeClub = legal.filterNot { it.isQueenOfSpades }
                    .maxByOrNull { it.rank.strength }
                if (highestSafeClub != null && highestSafeClub.rank.strength >= HeartsRank.TEN.strength) {
                    return highestSafeClub
                }
            }

            // 2. MOON DEFENSE: If a rival is threatening a Moon sweep and is currently winning a Heart trick
            //    (without Q♠, unless taking Q♠ is literally our last way to block the Moon!), overtake to shatter the Moon!
            if (difficulty != HeartsDifficulty.EASY && moonThreatSeat != null &&
                currentWinner?.seat == moonThreatSeat && trickHasPenalty
            ) {
                val overtaking = legal.filter { it.rank.strength > currentHighestStrength }
                val shooterRawPoints = (state.playerAt(moonThreatSeat)?.capturedHeartsCount ?: 0) +
                    if (state.playerAt(moonThreatSeat)?.capturedQueenOfSpades == true) 13 else 0
                val emergencyBlock = shooterRawPoints >= 20
                if (overtaking.isNotEmpty() && (!trickHasQueen || emergencyBlock)) {
                    return overtaking.minByOrNull { it.rank.strength }
                }
            }

            // 3. OMNIBUS J♦ (-10) SNIPING: If J♦ is on the table without Q♠ and with <= 2 Hearts, win it!
            if (trickHasJackDiamonds && !trickHasQueen && trickHearts <= 2) {
                val winning = legal.filter { it.rank.strength > currentHighestStrength }
                if (winning.isNotEmpty() && (isLastToAct || (difficulty != HeartsDifficulty.EASY && knowledge.remainingSeatsVoidInCount(state, leadSuit) == 0))) {
                    return if (isLastToAct) {
                        winning.maxByOrNull { it.rank.strength } // Win AND slough highest Diamond!
                    } else {
                        winning.maxByOrNull { it.rank.strength }
                    }
                }
            }

            // 4. SPADES SPECIAL: If A♠ or K♠ is ALREADY on the table, slip Q♠ safely underneath it!!
            if (leadSuit == HeartsSuit.SPADES && currentHighestStrength > HeartsRank.QUEEN.strength) {
                legal.firstOrNull { it.isQueenOfSpades }?.let { return it }
            }

            // 5. LAST SEAT CLEAN TRICK: If last to act and trick has ZERO penalties,
            //    safely slough our HIGHEST card of the suit (never Q♠ unless forced) to shed danger!
            if (isLastToAct && !trickHasPenalty) {
                val safeSloughPool = legal.filterNot { it.isQueenOfSpades }
                    .filterNot {
                        // In Spades, A♠/K♠ are safe to slough in last seat because Q♠ is NOT in this trick!
                        false
                    }
                return safeSloughPool.maxByOrNull { it.rank.strength } ?: legal.maxByOrNull { it.rank.strength }
            }

            // 6. SAFE DUCKING: Play the highest card strictly below the current winner!
            val duckingCards = legal.filter { it.rank.strength < currentHighestStrength }
            if (duckingCards.isNotEmpty()) {
                // On Hard, if ducking in Spades while Q♠ is still out, avoid ducking with K♠ under A♠ if we have Q♠? No, K♠ < A♠ is a GREAT safe dump!
                return duckingCards.maxByOrNull { it.rank.strength }
            }

            // 7. FORCED TO OVERTAKE (every legal card beats the current winner):
            //    - If last to act (even on a penalty trick): we're eating the trick either way -> dump our HIGHEST card (except Q♠) to clear danger!
            //    - If NOT last to act:
            //      * If we are in Spades and Q♠ is still unseen, play the LOWEST non-Q♠ winner (avoiding A♠/K♠ if possible)
            //      * If someone behind is likely to overtake us (higher cards still unseen & not all remaining rivals void), play LOWEST winner so we might still duck!
            //      * If we hold the boss card (`cardsHigherUnseen == 0`) on a clean trick, slough highest non-Q♠!
            val nonQueen = legal.filterNot { it.isQueenOfSpades }.ifEmpty { legal }
            if (isLastToAct) {
                return nonQueen.maxByOrNull { it.rank.strength }
            }
            if (difficulty == HeartsDifficulty.HARD) {
                val lowestWinner = nonQueen.minByOrNull { it.rank.strength }!!
                val higherOut = knowledge.cardsHigherUnseen(lowestWinner)
                val remainingVoids = knowledge.remainingSeatsVoidInCount(state, leadSuit)
                val remainingActors = (state.seatCount - 1) - plays.size
                // If nobody behind can beat even our lowest card, dump highest non-Q♠ card now!
                if (higherOut == 0 && remainingVoids == 0 && !trickHasPenalty) {
                    return nonQueen.maxByOrNull { it.rank.strength }
                }
                // Otherwise if someone behind might still beat us, play lowest non-Q♠ so we hope to slip under them!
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

    /**
     * Smart off-suit dump when void in lead suit:
     * 1. Dump Q♠ immediately (unless feeding a Moon shooter!)
     * 2. Dump A♠ / K♠ ONLY while Q♠ is STILL UNSEEN! (Fixed bug: once Q♠ is gone, dump Hearts first!)
     * 3. Dump highest Heart (keeping 1 high Heart stopper on Hard if a Moon threat is active)
     * 4. Shed high dangerous non-Heart cards — prioritizing short suits to create additional voids!
     */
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

            // 2. Dump A♠ / K♠ ONLY while Q♠ is still a live threat!
            if (knowledge.queenOfSpadesStillThreat) {
                legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.ACE }?.let { return it }
                legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.KING }?.let { return it }
            }

            // 3. Dump highest Heart! (On Hard with a Moon threat active elsewhere, save our single highest Heart as a stopper if we have >= 2 Hearts)
            val hearts = legal.filter { it.isHeart }.sortedByDescending { it.rank.strength }
            if (hearts.isNotEmpty()) {
                if (difficulty == HeartsDifficulty.HARD && moonThreatSeat != null && hearts.size >= 2) {
                    return hearts[1] // Keep top Heart stopper to break the Moon later!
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
            // High cards in suits with few cards left are prime void-creators!
            if (difficulty != HeartsDifficulty.EASY && len <= 2 && card.rank.strength >= HeartsRank.NINE.strength) {
                dumpScore += 14.0
            }
            // If Q♠ is still out and we somehow didn't catch A♠/K♠ above (e.g. feeding Moon shooter), still dump A♠/K♠!
            if (knowledge.queenOfSpadesStillThreat && card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) {
                dumpScore += 28.0
            }
            // Avoid dumping low safe escape cards (2/3/4) when high cards exist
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

        // 1. SPADE BLEEDING TO FLUSH Q♠ (Medium/Hard):
        //    When Q♠ is still out and we hold NO A♠/K♠/Q♠, leading our highest Spade < Q♠
        //    safely forces out Q♠/A♠/K♠ from rivals!
        if (difficulty != HeartsDifficulty.EASY && knowledge.queenOfSpadesStillThreat && moonThreatSeat == null) {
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

        // 2. Score every legal lead card by expected safety (card counting + inferred voids!)
        return pool.minByOrNull { card ->
            var risk = card.rank.strength * 3.0
            val higherUnseen = knowledge.cardsHigherUnseen(card)
            val lowerUnseen = knowledge.cardsLowerUnseen(card)
            val rivalsVoid = knowledge.rivalsVoidInCount(state, card.suit)
            val unseenInSuit = knowledge.unseenInSuit(card.suit)

            // Huge bonus if several unseen cards in this suit are HIGHER than ours (we will safely duck!)
            risk -= (higherUnseen.coerceAtMost(4)) * 5.0
            // Big penalty if NOBODY has a higher card (we will win our own lead!)
            if (higherUnseen == 0 && unseenInSuit > 0) risk += 28.0
            // Big penalty for leading a suit where rivals are PROVEN VOID while penalties are still out!
            if (rivalsVoid > 0 && (knowledge.queenOfSpadesStillThreat || knowledge.unseenHeartsCount > 0)) {
                risk += rivalsVoid * 22.0
            }
            // Leading a suit with very few unseen cards left risks opponents dumping Q♠/Hearts on us!
            if (difficulty == HeartsDifficulty.HARD && unseenInSuit in 1..(state.seatCount - 1) && (knowledge.queenOfSpadesStillThreat || knowledge.unseenHeartsCount > 0)) {
                risk += 16.0
            }
            // Don't lead A♠/K♠ while Q♠ is still out!
            if (knowledge.queenOfSpadesStillThreat && card.suit == HeartsSuit.SPADES && card.rank.strength >= HeartsRank.KING.strength) {
                risk += 75.0
            }
            // Leading a low Heart (2♥-5♥) once broken can be VERY safe if higher Hearts remain unseen!
            if (card.isHeart) {
                risk += if (higherUnseen >= 2 && card.rank.strength <= 6 && moonThreatSeat == null) 4.0 else 22.0
            }
            // Protect J♦ when Omnibus is on unless we hold boss Diamonds
            if (jackBonus && card.isJackOfDiamonds) {
                risk += 32.0
            }
            // Avoid giving away free low escape cards when a safer slightly higher duck exists
            if (lowerUnseen == 0 && higherUnseen >= 3) risk -= 4.0

            risk
        } ?: legal.first()
    }

    /**
     * Determines if a Hard bot should actively play to Shoot the Moon this hand.
     * Immediately returns false if ANY other player has captured even 1 penalty card!
     */
    private fun isAttemptingMoon(
        state: HeartsMatchState,
        seat: Int,
        knowledge: HeartsBotKnowledge,
    ): Boolean {
        val self = state.playerAt(seat) ?: return false
        val anyRivalHasPenalty = state.players.any {
            it.seat != seat && (it.capturedHeartsCount > 0 || it.capturedQueenOfSpades)
        }
        if (anyRivalHasPenalty) return false
        val myRawPoints = self.capturedHeartsCount + if (self.capturedQueenOfSpades) 13 else 0
        val bossCount = knowledge.ownHand.count { knowledge.isBossInSuit(it) }
        val highHearts = knowledge.ownHand.count { it.isHeart && it.rank.strength >= HeartsRank.JACK.strength }
        val remainingHandSize = knowledge.ownHand.size
        if (remainingHandSize == 0) return false
        // Already well on the way with dominant control
        if (myRawPoints >= 10 && bossCount >= (remainingHandSize / 2).coerceAtLeast(2)) return true
        // Opening/mid hand with overwhelming Moon control
        return myRawPoints >= 4 && highHearts >= 3 && bossCount >= (remainingHandSize * 2 / 3)
    }

    private fun chooseMoonLeadCard(
        legal: List<HeartsCard>,
        knowledge: HeartsBotKnowledge,
    ): HeartsCard {
        // Lead boss winners to keep the lead and drain rivals, saving Hearts for when broken!
        val bossCards = legal.filter { knowledge.isBossInSuit(it) }
        if (bossCards.isNotEmpty()) {
            // Pull Hearts first if broken and we hold top Hearts, else cash boss side suits
            val bossHearts = bossCards.filter { it.isHeart }
            if (bossHearts.isNotEmpty()) return bossHearts.maxByOrNull { it.rank.strength }!!
            return bossCards.maxByOrNull { it.rank.strength }!!
        }
        return legal.maxByOrNull { it.rank.strength } ?: legal.first()
    }

    private fun chooseMoonFollowCard(
        legal: List<HeartsCard>,
        followingSuit: Boolean,
        currentHighestStrength: Int,
        isLastToAct: Boolean,
        trickHasPenalty: Boolean,
        knowledge: HeartsBotKnowledge,
    ): HeartsCard {
        if (followingSuit) {
            val winners = legal.filter { it.rank.strength > currentHighestStrength }
            if (winners.isNotEmpty()) {
                return if (isLastToAct) {
                    winners.minByOrNull { it.rank.strength }!!
                } else {
                    winners.maxByOrNull { it.rank.strength }!!
                }
            }
            return legal.minByOrNull { it.rank.strength } ?: legal.first()
        }
        // Void while shooting the Moon: NEVER throw away Hearts or Q♠ if we can't win this trick!
        val nonPenalty = legal.filterNot { it.isPenaltyCard }.ifEmpty { legal }
        return nonPenalty.minByOrNull {
            it.rank.strength + if (knowledge.isBossInSuit(it)) 30 else 0
        } ?: legal.first()
    }

    /**
     * Decides whether a Moon-shooting bot should subtract 26 from itself or add 26 to rivals.
     */
    fun shouldSubtractMoonFromSelf(state: HeartsMatchState, shooterSeat: Int): Boolean {
        val shooter = state.playerAt(shooterSeat) ?: return false
        val rivals = state.players.filter { it.seat != shooterSeat }
        val wouldEndWithAdd = rivals.any { it.totalScore + HeartsMatchState.MOON_POINTS >= state.rules.targetScore }
        if (!wouldEndWithAdd) {
            return shooter.totalScore >= state.rules.targetScore - 20
        }
        val minRivalAfterAdd = rivals.minOfOrNull { it.totalScore + HeartsMatchState.MOON_POINTS } ?: Int.MAX_VALUE
        val shooterWinsWithAdd = shooter.totalScore < minRivalAfterAdd
        return !shooterWinsWithAdd
    }

    private fun detectMoonThreat(
        state: HeartsMatchState,
        selfSeat: Int,
        difficulty: HeartsDifficulty,
    ): Int? {
        val scorers = state.players.filter { it.capturedHeartsCount > 0 || it.capturedQueenOfSpades }
        if (scorers.size != 1) return null
        val sole = scorers.first()
        if (sole.seat == selfSeat) return null
        val rawPoints = sole.capturedHeartsCount + if (sole.capturedQueenOfSpades) 13 else 0
        val threshold = when (difficulty) {
            HeartsDifficulty.HARD -> 10
            HeartsDifficulty.MEDIUM -> 14
            HeartsDifficulty.EASY -> 20
        }
        return if (rawPoints >= threshold) sole.seat else null
    }
}
