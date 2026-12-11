package com.example.games.hearts.engine

import com.example.games.hearts.model.HeartsCard
import com.example.games.hearts.model.HeartsDifficulty
import com.example.games.hearts.model.HeartsMatchState
import com.example.games.hearts.model.HeartsRank
import com.example.games.hearts.model.HeartsSuit
import kotlin.random.Random

/**
 * Tactical AI opponent for 4-player Hearts supporting Easy, Medium, and Hard difficulty:
 * - Smart 3-card passing (drops A♠/K♠/Q♠ danger cards, creates voids in short suits, protects J♦ when Omnibus is on)
 * - Smart trick avoidance (ducks under current winner, dumps Q♠ and high Hearts when void)
 * - Moon defense (spots a player holding 16+ penalty points alone and takes a cheap Heart to block the Moon!)
 * - Smart Shoot the Moon decision (+26 to rivals vs -26 to self depending on target-score standings)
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

        val suitCounts = hand.groupingBy { it.suit }.eachCount()
        val spadeCount = suitCounts[HeartsSuit.SPADES] ?: 0
        val jackBonus = state.rules.jackOfDiamondsBonus

        val scored = hand.map { card ->
            var passPriority = card.rank.strength.toDouble()
            // Dump Queen/King/Ace of Spades unless heavily protected in Spades
            if (card.isQueenOfSpades && spadeCount <= 4) passPriority += 42.0
            if (card.suit == HeartsSuit.SPADES && card.rank == HeartsRank.ACE && spadeCount <= 4) passPriority += 34.0
            if (card.suit == HeartsSuit.SPADES && card.rank == HeartsRank.KING && spadeCount <= 4) passPriority += 30.0
            // Dump high Hearts (Ace/King/Queen)
            if (card.isHeart && card.rank.strength >= 11) passPriority += 18.0
            // Never pass 2♣ if we want safe early exit, or slight bonus to keep low cards
            if (card.isTwoOfClubs) passPriority -= 12.0
            // Keep Jack of Diamonds (and high Diamonds protection) when Omnibus (-10) is enabled
            if (jackBonus && card.isJackOfDiamonds) passPriority -= 35.0
            // Prefer voiding short non-Heart, non-Spade suits on Hard difficulty
            if (difficulty == HeartsDifficulty.HARD && card.suit != HeartsSuit.HEARTS) {
                val count = suitCounts[card.suit] ?: 0
                if (count in 1..2 && card.rank.strength >= 8) passPriority += 10.0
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
        if (difficulty == HeartsDifficulty.EASY && random.nextFloat() < 0.30f) {
            return legal[random.nextInt(legal.size)]
        }

        val trick = state.currentTrick
        val plays = trick?.plays.orEmpty()
        val jackBonus = state.rules.jackOfDiamondsBonus

        // Leading the trick
        if (plays.isEmpty()) {
            return chooseLeadCard(state, legal, seat, difficulty, jackBonus)
        }

        val leadSuit = plays.first().card.suit
        val currentWinner = state.trickWinner(plays)
        val currentHighestStrength = currentWinner?.card?.rank?.strength ?: 0
        val isLastToAct = plays.size == state.seatCount - 1
        val followingSuit = legal.first().suit == leadSuit

        // Check if someone else is dangerously close to Shooting the Moon
        val moonThreatSeat = detectMoonThreat(state, seat)
        val trickHasPenalty = plays.any { it.card.isPenaltyCard }
        val trickHasJackDiamonds = jackBonus && plays.any { it.card.isJackOfDiamonds }

        // Case A: Following the led suit
        if (followingSuit) {
            // If we need to stop a Moon shooter and trick has Hearts (and no Queen unless necessary), grab a Heart!
            if (difficulty == HeartsDifficulty.HARD && moonThreatSeat != null &&
                currentWinner?.seat == moonThreatSeat && trickHasPenalty
            ) {
                val overtaking = legal.filter { it.rank.strength > currentHighestStrength }
                if (overtaking.isNotEmpty() && !plays.any { it.card.isQueenOfSpades }) {
                    return overtaking.minByOrNull { it.rank.strength }
                }
            }

            // If Omnibus Jack of Diamonds is in the trick and NO Queen of Spades, try to win it safely!
            if (trickHasJackDiamonds && !plays.any { it.card.isQueenOfSpades }) {
                val winning = legal.filter { it.rank.strength > currentHighestStrength }
                if (winning.isNotEmpty() && (isLastToAct || difficulty != HeartsDifficulty.EASY)) {
                    return winning.minByOrNull { it.rank.strength }
                }
            }

            // Standard safe ducking: play the highest card strictly below current winner
            val duckingCards = legal.filter { it.rank.strength < currentHighestStrength }
            if (duckingCards.isNotEmpty()) {
                // Avoid playing Q♠ unless we're safely ducking under A♠/K♠!
                val safeDuck = duckingCards.firstOrNull { it.isQueenOfSpades }
                if (safeDuck != null) return safeDuck
                return duckingCards.maxByOrNull { it.rank.strength }
            }

            // Forced to take the lead (or all cards beat current winner)
            if (isLastToAct && !trickHasPenalty) {
                // Safe trick with 0 penalty points — slough our highest card cleanly (avoid Q♠ if another option exists)
                return legal.filterNot { it.isQueenOfSpades }.maxByOrNull { it.rank.strength } ?: legal.maxByOrNull { it.rank.strength }
            }
            // Otherwise play lowest winning card (and avoid Q♠ if possible)
            return legal.filterNot { it.isQueenOfSpades }.minByOrNull { it.rank.strength } ?: legal.minByOrNull { it.rank.strength }
        }

        // Case B: Void in led suit — prime dumping opportunity!
        // 1. Immediately dump Queen of Spades!
        legal.firstOrNull { it.isQueenOfSpades }?.let { return it }
        // 2. Dump high Spades (Ace / King) before they catch Q♠ later
        legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.ACE }?.let { return it }
        legal.firstOrNull { it.suit == HeartsSuit.SPADES && it.rank == HeartsRank.KING }?.let { return it }
        // 3. Dump highest Heart (unless blocking a Moon shooter who is currently winning!)
        if (moonThreatSeat == null || currentWinner?.seat != moonThreatSeat) {
            legal.filter { it.isHeart }.maxByOrNull { it.rank.strength }?.let { return it }
        }
        // 4. Otherwise shed highest non-J♦ card
        return legal
            .filterNot { jackBonus && it.isJackOfDiamonds }
            .maxByOrNull { it.rank.strength }
            ?: legal.maxByOrNull { it.rank.strength }
    }

    /**
     * Decides whether a Moon-shooting bot should subtract 26 from itself or add 26 to rivals.
     * Prefers subtracting 26 if adding 26 to rivals would end the match while another rival has a lower score!
     */
    fun shouldSubtractMoonFromSelf(state: HeartsMatchState, shooterSeat: Int): Boolean {
        val shooter = state.playerAt(shooterSeat) ?: return false
        val rivals = state.players.filter { it.seat != shooterSeat }
        val wouldEndWithAdd = rivals.any { it.totalScore + HeartsMatchState.MOON_POINTS >= state.rules.targetScore }
        if (!wouldEndWithAdd) {
            // If shooter is already far behind, dropping -26 keeps them competitive; otherwise +26 pushes rivals closer to losing
            return shooter.totalScore >= state.rules.targetScore - 20
        }
        // If adding +26 ends the match, check whether shooter has the sole lowest score after adding +26 to rivals
        val minRivalAfterAdd = rivals.minOfOrNull { it.totalScore + HeartsMatchState.MOON_POINTS } ?: Int.MAX_VALUE
        val shooterWinsWithAdd = shooter.totalScore < minRivalAfterAdd
        return !shooterWinsWithAdd
    }

    private fun chooseLeadCard(
        state: HeartsMatchState,
        legal: List<HeartsCard>,
        seat: Int,
        difficulty: HeartsDifficulty,
        jackBonus: Boolean,
    ): HeartsCard {
        val queenAlreadyPlayed = state.completedTricks.any { t -> t.plays.any { it.card.isQueenOfSpades } }
        val nonQueen = legal.filterNot { it.isQueenOfSpades }
        val pool = nonQueen.ifEmpty { legal }

        // If Q♠ is still out and we have low Spades (< Q), bleeding Spades can flush out Q♠ on Hard!
        if (difficulty == HeartsDifficulty.HARD && !queenAlreadyPlayed) {
            val lowSpades = pool.filter { it.suit == HeartsSuit.SPADES && it.rank.strength < HeartsRank.QUEEN.strength }
            if (lowSpades.isNotEmpty() && pool.none { it.suit == HeartsSuit.SPADES && it.rank.strength > HeartsRank.QUEEN.strength }) {
                return lowSpades.maxByOrNull { it.rank.strength }!!
            }
        }

        // Avoid leading Hearts if possible, and lead lowest safe card
        val preferred = pool.filterNot { it.isHeart }.ifEmpty { pool }
        val avoidJack = if (jackBonus) preferred.filterNot { it.isJackOfDiamonds }.ifEmpty { preferred } else preferred
        return avoidJack.minByOrNull { it.rank.strength } ?: legal.first()
    }

    private fun detectMoonThreat(state: HeartsMatchState, selfSeat: Int): Int? {
        val scorers = state.players.filter { it.capturedHeartsCount > 0 || it.capturedQueenOfSpades }
        if (scorers.size != 1) return null
        val sole = scorers.first()
        if (sole.seat == selfSeat) return null
        val rawPoints = sole.capturedHeartsCount + if (sole.capturedQueenOfSpades) 13 else 0
        return if (rawPoints >= 14) sole.seat else null
    }
}
