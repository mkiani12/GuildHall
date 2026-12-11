package com.example.games.haftkhabis.engine

import com.example.games.haftkhabis.model.HaftKhabisCard
import com.example.games.haftkhabis.model.HaftKhabisDifficulty
import com.example.games.haftkhabis.model.HaftKhabisMatchState
import com.example.games.haftkhabis.model.HaftKhabisPhase
import com.example.games.haftkhabis.model.HaftKhabisRank
import com.example.games.haftkhabis.model.HaftKhabisSuit
import kotlin.random.Random

/**
 * Tactical Smart Bot AI for Haft Khabis Royal (Easy / Medium / Hard).
 *
 * - Counters Evil-Seven (+N) stacks when holding a 7.
 * - Pre-arms Tak-Kart when holding 2 cards before dropping to 1 (probability scales with difficulty).
 * - Chains 8-bonus plays intelligently and ends bonus cleanly when out of follow-ups.
 * - Picks optimal Jack suit (dominant remaining suit in hand) and optimal 2-target (opponent closest to winning).
 * - Opportunistically catches human/bot players who forget to call Tak-Kart.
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
            val chosen = chooseBestSuit(player.hand, difficulty, rng)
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
                HaftKhabisDifficulty.EASY -> 0.35f
                HaftKhabisDifficulty.MEDIUM -> 0.70f
                HaftKhabisDifficulty.HARD -> 0.92f
            }
            if (rng.nextFloat() < catchChance) {
                return HaftKhabisAction.CatchTakKart(catcherSeat = seat, targetSeat = vulnerable.first().seat)
            }
        }

        if (state.currentSeat != seat) return null

        val legal = HaftKhabisEngine.legalCards(state, seat)

        // 4. Pre-arm Tak-Kart before dropping from 2 cards to 1 card!
        if (player.hand.size == 2 && !player.takKartArmed && legal.isNotEmpty()) {
            val callChance = when (difficulty) {
                HaftKhabisDifficulty.EASY -> 0.55f
                HaftKhabisDifficulty.MEDIUM -> 0.85f
                HaftKhabisDifficulty.HARD -> 0.98f
            }
            if (rng.nextFloat() < callChance) {
                return HaftKhabisAction.DeclareTakKart(seat)
            }
        }

        // 5. After drawing a playable card: play it (almost always optimal) or pass
        val drawnOnly = state.drawnPlayableCardId
        if (drawnOnly != null) {
            val drawnCard = legal.firstOrNull { it.id == drawnOnly }
            return if (drawnCard != null) {
                HaftKhabisAction.PlayCard(seat, drawnCard.id)
            } else {
                HaftKhabisAction.PassAfterDraw(seat)
            }
        }

        // 6. Active 8 bonus turn: play a follow-up if available, else cleanly end bonus
        if (state.bonusPlayActive) {
            if (legal.isEmpty()) return HaftKhabisAction.EndBonusPlay(seat)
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

    private fun chooseBestCard(
        state: HaftKhabisMatchState,
        seat: Int,
        legal: List<HaftKhabisCard>,
        difficulty: HaftKhabisDifficulty,
        rng: Random,
    ): HaftKhabisCard {
        if (legal.size == 1) return legal.first()
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.35f) {
            return legal[rng.nextInt(legal.size)]
        }

        val player = state.playerAt(seat) ?: return legal.first()
        val nextSeat = state.nextSeatFrom(seat, 1)
        val nextPlayer = state.playerAt(nextSeat)
        val nextLowCards = (nextPlayer?.hand?.size ?: 7) <= 2

        val suitCounts = player.hand.groupingBy { it.suit }.eachCount()
        val activeSuit = state.activeSuit
        val activeSuitCount = suitCounts[activeSuit] ?: 0

        return legal.maxByOrNull { card ->
            var score = 0.0

            // Always prefer going out immediately on last card!
            if (player.hand.size == 1) score += 500.0

            // Save wild Jacks for emergencies unless hand is tiny or it sheds high penalty in Points mode
            if (card.rank == HaftKhabisRank.JACK) {
                score -= if (player.hand.size <= 2) -40.0 else 35.0
            }

            // Aggressive disruption if next player is close to winning (<= 2 cards)
            if (nextLowCards) {
                when (card.rank) {
                    HaftKhabisRank.SEVEN -> score += 65.0
                    HaftKhabisRank.ACE -> score += 45.0
                    HaftKhabisRank.TWO -> score += 40.0
                    HaftKhabisRank.TEN -> score += 32.0
                    else -> Unit
                }
            }

            // Playing 8 is great when we have another card of the same suit to chain!
            if (card.rank == HaftKhabisRank.EIGHT) {
                val sameSuitFollowUps = player.hand.count { it.id != card.id && it.suit == card.suit }
                score += if (sameSuitFollowUps > 0) 38.0 else 10.0
            }

            // Respect the active suit currently in play: keep control of activeSuit when we hold
            // follow-ups, and only rank-switch to another suit when that target suit is stronger.
            val targetSuitCount = suitCounts[card.suit] ?: 0
            if (card.rank != HaftKhabisRank.JACK) {
                if (card.suit == activeSuit) {
                    score += 8.0 + (activeSuitCount - 1).coerceAtLeast(0) * 3.0
                } else if (targetSuitCount > activeSuitCount) {
                    score += (targetSuitCount - activeSuitCount) * 6.5
                } else {
                    // Switching into a weaker/singleton suit strands the bot on future turns
                    score -= 6.0
                }
            }

            // Prefer playing from dominant suit and shedding high-point cards (especially in Points mode)
            score += targetSuitCount * 5.5
            score += card.penaltyPoints * (if (state.rules.isPointsMode || difficulty == HaftKhabisDifficulty.HARD) 2.2 else 1.1)

            // Slight jitter on Medium so bot patterns stay lively
            if (difficulty == HaftKhabisDifficulty.MEDIUM) {
                score += rng.nextDouble(-3.5, 3.5)
            }
            score
        } ?: legal.first()
    }

    private fun chooseBestSuit(
        hand: List<HaftKhabisCard>,
        difficulty: HaftKhabisDifficulty,
        rng: Random,
    ): HaftKhabisSuit {
        if (hand.isEmpty()) return HaftKhabisSuit.SPADES
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.25f) {
            return HaftKhabisSuit.entries[rng.nextInt(HaftKhabisSuit.entries.size)]
        }
        val nonJacks = hand.filter { it.rank != HaftKhabisRank.JACK }.ifEmpty { hand }
        return HaftKhabisSuit.entries.maxByOrNull { suit ->
            val suitCards = nonJacks.filter { it.suit == suit }
            suitCards.size * 10 + suitCards.sumOf { it.penaltyPoints }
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
        if (difficulty == HaftKhabisDifficulty.EASY && rng.nextFloat() < 0.3f) {
            return opponents[rng.nextInt(opponents.size)].seat
        }
        // Target opponent with fewest cards (most dangerous), tie-break by lowest cumulative score
        return opponents.minWith(
            compareBy<com.example.games.haftkhabis.model.HaftKhabisPlayer> { it.hand.size }
                .thenBy { it.totalPoints }
                .thenBy { it.seat },
        ).seat
    }
}
