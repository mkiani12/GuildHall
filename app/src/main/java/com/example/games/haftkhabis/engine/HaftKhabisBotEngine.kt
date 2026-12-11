package com.example.games.haftkhabis.engine

import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisPlayer
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisSuit
import kotlin.random.Random

/**
 * Tactical Smart Bot AI for Haft Khabis (2–5 players) with three distinct skill tiers:
 *
 * • Easy: casual play — occasional suboptimal moves, frequently forgets Tak-Kart or misses catches.
 * • Medium: solid club-level play — chains 8-bonuses, respects active suit control, checks
 *   10/Ace turn-order threats, preserves Wild Jack at 2 cards, and calls Tak-Kart reliably.
 * • Hard: multi-step same-turn combo planner (chains 8 -> 8 -> finisher and 2P Ace/10 tempo runs),
 *   endgame Wild Jack lock (saves Jack as guaranteed unblockable last card), defensive 7 insurance,
 *   exact 10/Ace direction math (never feeds a 1-card rival), discard-aware suit switching,
 *   and razor-sharp Tak-Kart & Catch reflexes.
 *   Never inspects hidden rival hands or draw stock order.
 */
object HaftKhabisBotEngine {

    fun chooseAction(
        state: HaftKhabisMatchState,
        seat: Int,
        difficulty: HaftKhabisDifficulty = state.playerAt(seat)?.difficulty ?: state.rules.botDifficulty,
        rng: Random = Random.Default,
    ): HaftKhabisAction? {
        val player = state.playerAt(seat) ?: return null

        // 1. Suit selection after playing a wild Jack
        if (state.phase == HaftKhabisPhase.CHOOSE_SUIT && state.pendingActorSeat == seat) {
            val chosen = chooseBestSuit(state, player.hand, difficulty, rng)
            return HaftKhabisAction.ChooseSuit(seat = seat, suit = chosen)
        }

        // 2. Opponent target selection after playing a 2 (in 3-5P)
        if (state.phase == HaftKhabisPhase.CHOOSE_TARGET && state.pendingActorSeat == seat) {
            val target = chooseBestTarget(state, seat, difficulty, rng)
            return HaftKhabisAction.ChooseTarget(seat = seat, targetSeat = target)
        }

        if (state.phase != HaftKhabisPhase.PLAYING) return null

        // 3. Opportunistic Tak-Kart Catch if another seat forgot to declare!
        val vulnerable = HaftKhabisEngine.catchableTargets(state, catcherSeat = seat)
        if (vulnerable.isNotEmpty()) {
            val catchChance = when (difficulty) {
                HaftKhabisDifficulty.EASY -> 0.32f
                HaftKhabisDifficulty.MEDIUM -> 0.74f
                HaftKhabisDifficulty.HARD -> 0.96f
            }
            if (rng.nextFloat() < catchChance) {
                // Catch the most dangerous vulnerable player (lowest cumulative points)
                val topTarget = vulnerable.minByOrNull { it.totalPoints } ?: vulnerable.first()
                return HaftKhabisAction.CatchTakKart(catcherSeat = seat, targetSeat = topTarget.seat)
            }
        }

        if (state.currentSeat != seat) return null

        val legal = HaftKhabisEngine.legalCards(state, seat)

        // 4. Pre-arm Tak-Kart before dropping from 2 cards to 1 card!
        //    (Also save ourselves immediately if somehow vulnerable at 1 card.)
        if (HaftKhabisEngine.canDeclareTakKart(state, seat) && (player.hand.size == 1 || legal.isNotEmpty())) {
            val callChance = when (difficulty) {
                HaftKhabisDifficulty.EASY -> 0.50f
                HaftKhabisDifficulty.MEDIUM -> 0.86f
                HaftKhabisDifficulty.HARD -> 0.99f
            }
            if (rng.nextFloat() < callChance) {
                return HaftKhabisAction.DeclareTakKart(seat)
            }
        }

        // 5. After drawing a playable card: play it unless playing it would blatantly feed a 1-card rival via 10/Ace
        val drawnOnly = state.drawnPlayableCardId
        if (drawnOnly != null) {
            val drawnCard = legal.firstOrNull { it.id == drawnOnly }
            return if (drawnCard != null && shouldPlayDrawnCard(state, seat, player, drawnCard, difficulty)) {
                HaftKhabisAction.PlayCard(seat, drawnCard.id)
            } else {
                HaftKhabisAction.PassAfterDraw(seat)
            }
        }

        // 6. Active 8 bonus turn: play a follow-up if beneficial, else cleanly end bonus
        if (state.bonusPlayActive) {
            if (legal.isEmpty()) return HaftKhabisAction.EndBonusPlay(seat)
            // On Hard/Medium, if our ONLY legal follow-up on an 8-bonus is a Wild Jack AND we have >= 2 cards
            // (and nobody is at 1 card in Points mode), keep our Wild Jack as an unblockable finisher/escape!
            if (difficulty != HaftKhabisDifficulty.EASY &&
                player.hand.size >= 2 &&
                legal.all { it.rank == HaftKhabisRank.JACK }
            ) {
                val rivalAtOne = state.players.any { it.seat != seat && it.hand.size <= 1 }
                if (!rivalAtOne || !state.rules.isPointsMode) {
                    return HaftKhabisAction.EndBonusPlay(seat)
                }
            }
            val chosen = chooseBestCard(state, seat, legal, difficulty, rng)
            return HaftKhabisAction.PlayCard(seat, chosen.id)
        }

        // 7. Standard turn or active Evil-7 stack
        if (legal.isEmpty()) {
            return HaftKhabisAction.DrawFromStock(seat)
        }

        val chosen = chooseBestCard(state, seat, legal, difficulty, rng)
        return HaftKhabisAction.PlayCard(seat, chosen.id)
    }

    private fun shouldPlayDrawnCard(
        state: HaftKhabisMatchState,
        seat: Int,
        player: HaftKhabisPlayer,
        drawnCard: HaftKhabisCard,
        difficulty: HaftKhabisDifficulty,
    ): Boolean {
        if (player.hand.size <= 2 || difficulty == HaftKhabisDifficulty.EASY) return true
        // In 3–5P, avoid playing a drawn 10/Ace if it hands turn directly to a 1-card rival while next seat had >= 3 cards
        if (difficulty == HaftKhabisDifficulty.HARD && state.seatCount >= 3) {
            val nextSize = state.playerAt(state.nextSeatFrom(seat, 1))?.hand?.size ?: 7
            val prevSize = state.playerAt(state.nextSeatFrom(seat, -1))?.hand?.size ?: 7
            val skipSize = state.playerAt(state.nextSeatFrom(seat, 2))?.hand?.size ?: 7
            if (drawnCard.rank == HaftKhabisRank.TEN && prevSize == 1 && nextSize >= 3) return false
            if (drawnCard.rank == HaftKhabisRank.ACE && skipSize == 1 && nextSize >= 3) return false
        }
        return true
    }

    private fun chooseBestCard(
        state: HaftKhabisMatchState,
        seat: Int,
        legal: List<HaftKhabisCard>,
        difficulty: HaftKhabisDifficulty,
        rng: Random,
    ): HaftKhabisCard {
        if (legal.size == 1) return legal.first()
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.36f) {
            return legal[rng.nextInt(legal.size)]
        }

        val player = state.playerAt(seat) ?: return legal.first()
        val hand = player.hand
        val isTwoPlayer = state.seatCount == 2

        val nextSeat = state.nextSeatFrom(seat, 1)
        val prevSeat = state.nextSeatFrom(seat, -1)
        val skipTargetSeat = state.nextSeatFrom(seat, 2)

        val nextSize = state.playerAt(nextSeat)?.hand?.size ?: 7
        val prevSize = state.playerAt(prevSeat)?.hand?.size ?: 7
        val skipTargetSize = state.playerAt(skipTargetSeat)?.hand?.size ?: 7
        val minOpponentSize = state.players.filter { it.seat != seat }.minOfOrNull { it.hand.size } ?: 7

        val suitCounts = hand.groupingBy { it.suit }.eachCount()
        val activeSuit = state.activeSuit
        val activeSuitCount = suitCounts[activeSuit] ?: 0
        val sevensInHand = hand.count { it.rank == HaftKhabisRank.SEVEN }
        val nonJackLegalExists = legal.any { it.rank != HaftKhabisRank.JACK }

        return legal.maxByOrNull { card ->
            var score = 0.0
            val remainingAfter = hand.filterNot { it.id == card.id }

            // 1. Instant round victory on last card!
            if (remainingAfter.isEmpty()) return@maxByOrNull 10_000.0

            // 2. Hard/Medium Multi-Card Same-Turn Combo Lookahead!
            //    Detects guaranteed same-turn wins (e.g., 8 -> 8 -> finisher, or 2P Ace -> 10 -> last card)
            //    and deep multi-card shedding chains!
            if (difficulty != HaftKhabisDifficulty.EASY) {
                val chain = evaluateSameTurnChain(
                    playedCard = card,
                    remainingHand = remainingAfter,
                    isTwoPlayer = isTwoPlayer,
                    maxDepth = if (difficulty == HaftKhabisDifficulty.HARD) 4 else 2,
                )
                if (chain.emptiesHand) {
                    return@maxByOrNull 8_000.0 + chain.cardsPlayed * 50.0
                }
                if (chain.cardsPlayed > 1) {
                    val weight = if (difficulty == HaftKhabisDifficulty.HARD) 34.0 else 22.0
                    score += (chain.cardsPlayed - 1) * weight + chain.pointsShed * 0.9
                }
            }

            // 3. Active Evil-7 Counter-Stacking: when forced to play a 7, pick the 7 matching our strongest remaining suit!
            if (state.pendingDrawPenalty > 0 && card.rank == HaftKhabisRank.SEVEN) {
                val remainingInSuit = remainingAfter.count { it.suit == card.suit }
                score += remainingInSuit * 14.0
            }

            // 4. Wild Jack Discipline & Endgame Unblockable Lock!
            if (card.rank == HaftKhabisRank.JACK) {
                when {
                    // Endgame Lock: at 2 cards when a normal card is legal, SAVE THE JACK as an unblockable final winning card!
                    hand.size == 2 && nonJackLegalExists -> {
                        score -= if (difficulty == HaftKhabisDifficulty.HARD) 95.0 else 65.0
                    }
                    // At 2 cards when Jack is our only play or needed to unlock, it's great (will be picked by legal.size == 1 or high score)
                    hand.size == 2 -> score += 25.0
                    // Points Mode emergency: rival is at 1 card and we're stuck holding a 20-pt Jack!
                    state.rules.isPointsMode && minOpponentSize == 1 && difficulty != HaftKhabisDifficulty.EASY -> {
                        score += 28.0
                    }
                    else -> {
                        // Save Wild Jack for real deadlocks rather than wasting it early
                        score -= if (difficulty == HaftKhabisDifficulty.HARD) 52.0 else 36.0
                    }
                }
            }

            // 5. Evil-Seven (7) Offensive Strike vs Defensive Insurance!
            if (card.rank == HaftKhabisRank.SEVEN && state.pendingDrawPenalty == 0) {
                when {
                    nextSize <= 2 -> {
                        // Hit an imminent winner with +2 (and break their Tak-Kart)!
                        score += if (nextSize == 1) 92.0 else 68.0
                    }
                    state.rules.isPointsMode && minOpponentSize == 1 -> {
                        // Shed 15-pt liability before someone else goes out
                        score += 24.0
                    }
                    sevensInHand == 1 && nextSize >= 4 && hand.size >= 3 -> {
                        // Hold a lone 7 as defensive insurance against enemy 7-stacks!
                        score -= if (difficulty == HaftKhabisDifficulty.HARD) 26.0 else 10.0
                    }
                    else -> score += 6.0
                }
            }

            // 6. Card 10 (Reverse) — Exact Turn-Order Math!
            if (card.rank == HaftKhabisRank.TEN) {
                if (isTwoPlayer) {
                    // Acts as an immediate extra turn in 2P!
                    score += if (difficulty == HaftKhabisDifficulty.HARD) 48.0 else 32.0
                } else {
                    when {
                        // Reverse AWAY from a 1-2 card next player onto a safer previous player!
                        nextSize <= 2 && prevSize > nextSize -> score += if (nextSize == 1) 66.0 else 44.0
                        // NEVER reverse straight into a 1-card previous player when next player was safe!
                        prevSize == 1 && nextSize >= 2 -> score -= if (difficulty == HaftKhabisDifficulty.HARD) 85.0 else 50.0
                        prevSize <= 2 && nextSize >= 4 -> score -= if (difficulty == HaftKhabisDifficulty.HARD) 42.0 else 20.0
                    }
                }
            }

            // 7. Ace (Skip) — Exact Turn-Order Math!
            if (card.rank == HaftKhabisRank.ACE) {
                if (isTwoPlayer) {
                    // Immediate extra turn in 2P!
                    score += if (difficulty == HaftKhabisDifficulty.HARD) 50.0 else 34.0
                } else {
                    when {
                        // Skip a 1-2 card threat onto a safer seat!
                        nextSize <= 2 && skipTargetSize > nextSize -> score += if (nextSize == 1) 78.0 else 52.0
                        // NEVER skip past a safe seat straight onto a 1-card leader!
                        skipTargetSize == 1 && nextSize >= 2 -> score -= if (difficulty == HaftKhabisDifficulty.HARD) 80.0 else 45.0
                        skipTargetSize <= 2 && nextSize >= 4 -> score -= if (difficulty == HaftKhabisDifficulty.HARD) 36.0 else 18.0
                    }
                }
            }

            // 8. Card 2 (Targeted +1 Draw): strongest when ANY opponent is down to 1-2 cards!
            if (card.rank == HaftKhabisRank.TWO) {
                score += when {
                    minOpponentSize == 1 -> 74.0
                    minOpponentSize == 2 -> 42.0
                    else -> 8.0
                }
            }

            // 9. Card 8 (Bonus Turn): strong when we have follow-up cards of its suit or another 8
            if (card.rank == HaftKhabisRank.EIGHT) {
                val followUps = remainingAfter.count { it.suit == card.suit || it.rank == HaftKhabisRank.EIGHT }
                score += if (followUps > 0) 26.0 + followUps * 6.0 else 4.0
            }

            // 10. Active Suit Control & Rank-Switch Intelligence
            if (card.rank != HaftKhabisRank.JACK) {
                val targetSuitRemaining = remainingAfter.count { it.suit == card.suit }
                val activeSuitRemaining = remainingAfter.count { it.suit == activeSuit }
                if (card.suit == activeSuit) {
                    score += 8.0 + activeSuitRemaining * 3.5
                } else if (targetSuitRemaining > activeSuitRemaining) {
                    // Switching into a suit where we hold MORE follow-ups!
                    score += (targetSuitRemaining - activeSuitRemaining) * 7.5
                } else if (targetSuitRemaining == 0 && remainingAfter.none { it.rank == HaftKhabisRank.JACK }) {
                    // Switching into a suit we have zero follow-ups in strands us unless it's an attack card
                    score -= 9.0
                }
                // Bonus for keeping multi-suit flexibility (avoiding stranding a singleton high-point card late)
                score += (suitCounts[card.suit] ?: 1) * 4.0
            }

            // 11. Points-Mode & General High-Card Shedding (heavier when any opponent is low on cards!)
            val urgencyMultiplier = when {
                minOpponentSize <= 2 && state.rules.isPointsMode -> 3.4
                state.rules.isPointsMode -> 2.4
                difficulty == HaftKhabisDifficulty.HARD -> 1.6
                else -> 1.1
            }
            // Don't double-reward Jack/7 penalty points if we're intentionally saving them
            if (card.rank != HaftKhabisRank.JACK && !(card.rank == HaftKhabisRank.SEVEN && sevensInHand == 1 && nextSize >= 4)) {
                score += card.penaltyPoints * urgencyMultiplier
            }

            // Slight jitter on Medium so bot play feels organic while Hard stays razor-sharp
            if (difficulty == HaftKhabisDifficulty.MEDIUM) {
                score += rng.nextDouble(-2.5, 2.5)
            }
            score
        } ?: legal.first()
    }

    private data class ChainResult(
        val cardsPlayed: Int,
        val pointsShed: Int,
        val emptiesHand: Boolean,
    )

    /**
     * Simulates guaranteed same-turn follow-up chains starting from [playedCard]:
     * - Card 8 grants an immediate bonus play (same suit, another 8, or Jack).
     * - In 2-player mode, Ace and 10 also grant an immediate extra turn (same suit, same rank, or Jack).
     */
    private fun evaluateSameTurnChain(
        playedCard: HaftKhabisCard,
        remainingHand: List<HaftKhabisCard>,
        isTwoPlayer: Boolean,
        maxDepth: Int,
    ): ChainResult {
        if (remainingHand.isEmpty()) {
            return ChainResult(cardsPlayed = 1, pointsShed = playedCard.penaltyPoints, emptiesHand = true)
        }
        if (maxDepth <= 1) {
            return ChainResult(cardsPlayed = 1, pointsShed = playedCard.penaltyPoints, emptiesHand = false)
        }

        val followUps: List<HaftKhabisCard> = when {
            playedCard.rank == HaftKhabisRank.EIGHT -> {
                remainingHand.filter { next ->
                    next.suit == playedCard.suit ||
                        next.rank == HaftKhabisRank.EIGHT ||
                        (next.rank == HaftKhabisRank.JACK && remainingHand.size == 1)
                }
            }
            isTwoPlayer && (playedCard.rank == HaftKhabisRank.ACE || playedCard.rank == HaftKhabisRank.TEN) -> {
                remainingHand.filter { next ->
                    next.suit == playedCard.suit ||
                        next.rank == playedCard.rank ||
                        (next.rank == HaftKhabisRank.JACK && remainingHand.size == 1)
                }
            }
            else -> emptyList()
        }

        if (followUps.isEmpty()) {
            return ChainResult(cardsPlayed = 1, pointsShed = playedCard.penaltyPoints, emptiesHand = false)
        }

        var best = ChainResult(cardsPlayed = 1, pointsShed = playedCard.penaltyPoints, emptiesHand = false)
        for (next in followUps) {
            val sub = evaluateSameTurnChain(
                playedCard = next,
                remainingHand = remainingHand.filterNot { it.id == next.id },
                isTwoPlayer = isTwoPlayer,
                maxDepth = maxDepth - 1,
            )
            val candidate = ChainResult(
                cardsPlayed = 1 + sub.cardsPlayed,
                pointsShed = playedCard.penaltyPoints + sub.pointsShed,
                emptiesHand = sub.emptiesHand,
            )
            if (candidate.emptiesHand && !best.emptiesHand) {
                return candidate
            }
            if (candidate.cardsPlayed > best.cardsPlayed ||
                (candidate.cardsPlayed == best.cardsPlayed && candidate.pointsShed > best.pointsShed)
            ) {
                best = candidate
            }
        }
        return best
    }

    private fun chooseBestSuit(
        state: HaftKhabisMatchState,
        hand: List<HaftKhabisCard>,
        difficulty: HaftKhabisDifficulty,
        rng: Random,
    ): HaftKhabisSuit {
        if (hand.isEmpty()) return HaftKhabisSuit.SPADES
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.28f) {
            return HaftKhabisSuit.entries[rng.nextInt(HaftKhabisSuit.entries.size)]
        }
        val nonJacks = hand.filter { it.rank != HaftKhabisRank.JACK }.ifEmpty { hand }
        // Public card counting on Hard: count how many cards of each suit are already buried in the discard pile!
        // A suit with MORE cards already discarded is harder for rivals to match!
        val discardedBySuit = if (difficulty == HaftKhabisDifficulty.HARD) {
            state.discardPile.groupingBy { it.suit }.eachCount()
        } else {
            emptyMap()
        }

        return HaftKhabisSuit.entries.maxByOrNull { suit ->
            val suitCards = nonJacks.filter { it.suit == suit }
            if (suitCards.isEmpty()) return@maxByOrNull -100.0
            val comboBonus = suitCards.sumOf { card ->
                when (card.rank) {
                    HaftKhabisRank.EIGHT -> if (suitCards.size >= 2) 10 else 3
                    HaftKhabisRank.SEVEN, HaftKhabisRank.TWO, HaftKhabisRank.ACE -> 5
                    else -> 0
                }
            }
            val scarcityBonus = (discardedBySuit[suit] ?: 0) * 1.5
            suitCards.size * 14.0 + suitCards.sumOf { it.penaltyPoints } * 0.9 + comboBonus + scarcityBonus
        } ?: HaftKhabisSuit.SPADES
    }

    private fun chooseBestTarget(
        state: HaftKhabisMatchState,
        actorSeat: Int,
        difficulty: HaftKhabisDifficulty,
        rng: Random,
    ): Int {
        val opponents = state.players.filter { it.seat != actorSeat }
        if (opponents.isEmpty()) return (actorSeat + 1) % state.seatCount
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.32f) {
            return opponents[rng.nextInt(opponents.size)].seat
        }
        val nextSeat = state.nextSeatFrom(actorSeat, 1)
        // Prioritize opponent with fewest cards; break ties by Tak-Kart declared, then acting next, then lowest cumulative score!
        return opponents.minWith(
            compareBy<HaftKhabisPlayer> { it.hand.size }
                .thenBy { if (it.takKartDeclared) 0 else 1 }
                .thenBy { if (it.seat == nextSeat) 0 else 1 }
                .thenBy { it.totalPoints }
                .thenBy { it.seat },
        ).seat
    }
}
