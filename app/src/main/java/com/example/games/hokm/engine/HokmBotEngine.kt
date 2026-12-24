package com.example.games.hokm.engine

import com.example.games.hokm.model.HokmCard
import com.example.games.hokm.model.HokmDifficulty
import com.example.games.hokm.model.HokmMatchState
import com.example.games.hokm.model.HokmPlay
import com.example.games.hokm.model.HokmRank
import com.example.games.hokm.model.HokmSuit
import com.example.games.hokm.model.HokmTrumpMode
import kotlin.random.Random

/**
 * Partnership-aware Smart Bot engine for 4-player Persian Hokm with three
 * genuinely distinct difficulty tiers:
 *
 * • Easy: casual, forgiving play with occasional suboptimal trump calls and leads.
 * • Medium: strong club-level partnership play — tracks played cards, unseen trumps,
 *   and inferred voids; feeds partner's void suit for ruffs; applies 2nd-hand-low /
 *   3rd-hand-high discipline; protects honors and creates ruffing voids on discards.
 * • Hard: void-aware PIMC determinization over sampled consistent worlds + 12-card
 *   alpha-beta endgame solver + full Saras/Naras/Baam tactical mastery.
 *   Never inspects hidden opponent/partner hands on live states.
 */
object HokmBotEngine {

    fun chooseTrump(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): HokmTrumpMode {
        val player = state.playerAt(seat) ?: return HokmTrumpMode.SPADES
        val hand = player.hand
        if (hand.isEmpty()) return HokmTrumpMode.SPADES
        val difficulty = player.difficulty

        if (difficulty == HokmDifficulty.EASY && random.nextFloat() < 0.30f) {
            val heldModes = HokmTrumpMode.CLASSIC_SUITS.filter { mode -> hand.any { it.suit == mode.suit } }
            return (heldModes.ifEmpty { HokmTrumpMode.CLASSIC_SUITS }).random(random)
        }

        // Score each classic suit by length (nonlinear bonus for 3-5 card suits) + top honors + connected honors
        val suitScores = HokmSuit.entries.associateWith { suit ->
            val cards = hand.filter { it.suit == suit }
            val ranks = cards.map { it.rank }.toSet()
            val honorScore = cards.sumOf { card ->
                when (card.rank) {
                    HokmRank.ACE -> 16
                    HokmRank.KING -> 11
                    HokmRank.QUEEN -> 8
                    HokmRank.JACK -> 5
                    HokmRank.TEN -> 3
                    else -> 1
                }
            }
            val lengthBonus = when (cards.size) {
                0 -> 0
                1 -> 6
                2 -> 20
                3 -> 40
                4 -> 62
                else -> 88
            }
            val synergy = (if (HokmRank.ACE in ranks && HokmRank.KING in ranks) 8 else 0) +
                (if (HokmRank.KING in ranks && HokmRank.QUEEN in ranks) 5 else 0)
            lengthBonus + honorScore + synergy
        }
        val bestSuit = suitScores.maxByOrNull { it.value }?.key ?: HokmSuit.SPADES
        val bestSuitScore = suitScores[bestSuit] ?: 0

        if (state.rules.allowNoTrumpModes && difficulty != HokmDifficulty.EASY) {
            val aces = hand.count { it.rank == HokmRank.ACE }
            val kings = hand.count { it.rank == HokmRank.KING }
            val queens = hand.count { it.rank == HokmRank.QUEEN }
            val twos = hand.count { it.rank == HokmRank.TWO }
            val threes = hand.count { it.rank == HokmRank.THREE }
            val fours = hand.count { it.rank == HokmRank.FOUR }

            val sarasScore = aces * 18 + kings * 11 + queens * 5
            val narasScore = twos * 18 + threes * 11 + fours * 5

            if (sarasScore >= 44 && (aces >= 2 || (aces >= 1 && kings >= 2)) && bestSuitScore < 56) {
                return HokmTrumpMode.SARAS
            }
            if (narasScore >= 44 && (twos >= 2 || (twos >= 1 && threes >= 2)) && bestSuitScore < 54) {
                return HokmTrumpMode.NARAS
            }
        }

        return HokmTrumpMode.fromSuit(bestSuit)
    }

    fun decideBaam(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): Boolean {
        val player = state.playerAt(seat) ?: return false
        val hand = player.hand
        if (hand.isEmpty()) return false
        val trumpMode = state.trumpMode
        val trumpSuit = trumpMode?.suit
        val knowledge = HokmBotKnowledge.fromState(state, seat)

        val bossCards = hand.count { knowledge.isBossInSuit(it, trumpMode) }
        val myTrumps = if (trumpSuit != null) hand.filter { it.suit == trumpSuit } else emptyList()
        val unseenTrumps = knowledge.unseenTrumpsCount(trumpSuit)
        val bossTrumps = myTrumps.count { knowledge.isBossInSuit(it, trumpMode) }

        // Don't risk throwing away a guaranteed Kot (+2) or Hakem Koti (+3) unless we truly dominate remaining 6 tricks!
        return when (player.difficulty) {
            HokmDifficulty.EASY -> bossCards >= 3 && random.nextFloat() < 0.35f
            HokmDifficulty.MEDIUM -> {
                bossCards >= 4 && (trumpSuit == null || myTrumps.size >= unseenTrumps || bossTrumps >= 2)
            }
            HokmDifficulty.HARD -> {
                val almostGuaranteed = bossCards >= 5 ||
                    (bossCards >= 4 && myTrumps.size >= unseenTrumps) ||
                    (trumpSuit != null && myTrumps.size >= 4 && bossTrumps >= 2 && unseenTrumps <= 2)
                // If taking Kot already wins the whole match, NEVER risk Baam!
                val kotReward = if (seat % 2 == state.hakemTeam) 2 else 3
                val kotWinsMatch = state.teamScore(seat % 2) + kotReward >= state.rules.targetScore
                !kotWinsMatch && almostGuaranteed
            }
        }
    }

    fun chooseCard(
        state: HokmMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): HokmCard? {
        val legal = HokmEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first()

        val player = state.playerAt(seat)
        val difficulty = player?.difficulty ?: HokmDifficulty.MEDIUM

        if (difficulty == HokmDifficulty.EASY) {
            return chooseEasyCard(state, seat, legal, random)
        }

        val knowledge = HokmBotKnowledge.fromState(state, seat)
        if (difficulty == HokmDifficulty.MEDIUM) {
            return chooseTacticalCard(state, seat, legal, knowledge)
        }

        return chooseHardCard(state, seat, legal, knowledge, random)
    }

    private fun chooseEasyCard(
        state: HokmMatchState,
        seat: Int,
        legal: List<HokmCard>,
        random: Random,
    ): HokmCard {
        if (random.nextFloat() < 0.42f) {
            return legal.random(random)
        }
        val trumpMode = state.trumpMode
        val trumpSuit = trumpMode?.suit
        val plays = state.currentTrick?.plays.orEmpty()
        if (plays.isEmpty()) {
            return legal.random(random)
        }
        val currentWinner = state.trickWinner(plays)
        if (currentWinner?.seat == (seat + 2) % HokmMatchState.SEAT_COUNT) {
            return legal.minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
        }
        val beating = legal.filter { cand ->
            state.trickWinner(plays + HokmPlay(seat, cand))?.seat == seat
        }
        if (beating.isNotEmpty()) {
            return beating.minByOrNull { it.effectiveStrength(trumpMode) } ?: beating.first()
        }
        val nonTrumps = legal.filter { it.suit != trumpSuit }
        return (nonTrumps.ifEmpty { legal }).minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
    }

    private fun chooseTacticalCard(
        state: HokmMatchState,
        seat: Int,
        legal: List<HokmCard>,
        knowledge: HokmBotKnowledge,
    ): HokmCard {
        val trumpMode = state.trumpMode
        val trumpSuit = trumpMode?.suit
        val plays = state.currentTrick?.plays.orEmpty()

        if (plays.isEmpty()) {
            return chooseTacticalLead(state, seat, legal, knowledge, trumpMode, trumpSuit)
        }

        val leadSuit = plays.first().card.suit
        val currentWinner = state.trickWinner(plays)
        val partnerSeat = (seat + 2) % HokmMatchState.SEAT_COUNT
        val opponentSeats = listOf((seat + 1) % 4, (seat + 3) % 4)
        val playedSeats = plays.map { it.seat }.toSet()
        val remainingOpponents = opponentSeats.filter { it !in playedSeats }
        val partnerWinning = currentWinner?.seat == partnerSeat
        val isLastToAct = plays.size == 3
        val unseenTrumps = knowledge.unseenTrumpsCount(trumpSuit)
        val hand = knowledge.ownHand

        // 1. Partner is currently winning the trick
        if (partnerWinning) {
            val partnerCard = currentWinner.card
            val partnerCutWithTrump = trumpSuit != null && partnerCard.suit == trumpSuit && leadSuit != trumpSuit
            val oppVoidInLead = remainingOpponents.any { knowledge.isVoid(it, leadSuit) }
            val partnerCardIsBoss = knowledge.isBossInSuit(partnerCard, trumpMode)
            val partnerSafelyLocked = isLastToAct ||
                (partnerCutWithTrump && (!oppVoidInLead || partnerCardIsBoss || unseenTrumps <= 1)) ||
                (!partnerCutWithTrump && partnerCardIsBoss && (!oppVoidInLead || unseenTrumps == 0))

            if (partnerSafelyLocked) {
                return smartDiscard(legal, hand, trumpMode, trumpSuit, knowledge)
            }

            // Partner played in 1st seat with a non-boss card and 4th seat opponent still acts!
            // Third-hand high: overtake with a true boss card in the lead suit to guarantee the trick,
            // but NEVER waste trump to overtake partner's lead!
            val sameSuitBoss = legal.filter {
                it.suit == leadSuit &&
                    knowledge.isBossInSuit(it, trumpMode) &&
                    state.trickWinner(plays + HokmPlay(seat, it))?.seat == seat
            }.minByOrNull { it.effectiveStrength(trumpMode) }
            if (sameSuitBoss != null && partnerCard.effectiveStrength(trumpMode) < 12) {
                return sameSuitBoss
            }
            return smartDiscard(legal, hand, trumpMode, trumpSuit, knowledge)
        }

        // 2. Opponent is currently winning the trick
        val beatingCards = legal.filter { cand ->
            state.trickWinner(plays + HokmPlay(seat, cand))?.seat == seat
        }

        if (beatingCards.isNotEmpty()) {
            val followingSuit = legal.all { it.suit == leadSuit }
            val nonTrumpWinners = beatingCards.filter { it.suit != trumpSuit }
            val trumpWinners = beatingCards.filter { it.suit == trumpSuit }

            // 4th seat (last to act): win with the absolute cheapest winning card!
            if (isLastToAct) {
                val pool = if (nonTrumpWinners.isNotEmpty()) nonTrumpWinners else trumpWinners
                return pool.minByOrNull { it.effectiveStrength(trumpMode) } ?: pool.first()
            }

            // 2nd seat (opponent led, partner still acts in 4th seat!):
            // Classic "Second-hand low" unless we hold a boss card OR opponent led a strong honor we must ruff!
            if (plays.size == 1) {
                val leadCard = plays.first().card
                if (followingSuit) {
                    val bossInSuit = beatingCards.firstOrNull { knowledge.isBossInSuit(it, trumpMode) }
                    val partnerVoidInLead = knowledge.isVoid(partnerSeat, leadSuit)
                    // Play boss if opponent led a high honor (Q/K/J) or if partner is known void
                    if (bossInSuit != null && (leadCard.effectiveStrength(trumpMode) >= 11 || partnerVoidInLead)) {
                        return bossInSuit
                    }
                    // Otherwise 2nd-hand low! Don't throw King/Queen into 3rd-seat Ace when partner acts last.
                    return legal.minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
                } else if (trumpWinners.isNotEmpty()) {
                    // Void in lead suit in 2nd seat: ruff cheaply if opponent led a boss/strong card (or partner is known void too)
                    val oppLedBoss = knowledge.isBossInSuit(leadCard, trumpMode) || leadCard.effectiveStrength(trumpMode) >= 13
                    if (oppLedBoss || knowledge.isVoid(partnerSeat, leadSuit)) {
                        return trumpWinners.minByOrNull { it.effectiveStrength(trumpMode) } ?: trumpWinners.first()
                    }
                    // If opponent led a tiny card (e.g. 4), partner in 4th seat may win without wasting our trump;
                    // still ruff cheaply if we have plenty of trumps (>= 3)
                    val myTrumps = hand.count { it.suit == trumpSuit }
                    if (myTrumps >= 3) {
                        return trumpWinners.minByOrNull { it.effectiveStrength(trumpMode) } ?: trumpWinners.first()
                    }
                    return smartDiscard(legal, hand, trumpMode, trumpSuit, knowledge)
                }
            }

            // 3rd seat (partner played 1st, 2nd-seat opponent beat partner, 4th-seat opponent still acts):
            // Third-hand high! Win with a boss card or high stopper to lock out 4th seat!
            val pool = if (nonTrumpWinners.isNotEmpty()) nonTrumpWinners else trumpWinners
            val bossWinner = pool.filter { knowledge.isBossInSuit(it, trumpMode) }
                .minByOrNull { it.effectiveStrength(trumpMode) }
            if (bossWinner != null) return bossWinner

            // If ruffing in 3rd seat, ruff with cheapest winning trump (or high enough to avoid easy over-ruff if 4th seat is void)
            if (nonTrumpWinners.isEmpty() && trumpWinners.isNotEmpty()) {
                val fourthSeat = (seat + 1) % 4
                val fourthVoid = knowledge.isVoid(fourthSeat, leadSuit)
                return if (fourthVoid && trumpWinners.size >= 2) {
                    // Play a stronger trump to prevent cheap over-ruff
                    trumpWinners.sortedBy { it.effectiveStrength(trumpMode) }[trumpWinners.size / 2]
                } else {
                    trumpWinners.minByOrNull { it.effectiveStrength(trumpMode) } ?: trumpWinners.first()
                }
            }

            // Following suit in 3rd seat without a boss card: play strong enough to force out 4th seat's honor
            return pool.maxByOrNull { it.effectiveStrength(trumpMode) } ?: pool.first()
        }

        // 3. Cannot beat current trick — smart void-creating discard!
        return smartDiscard(legal, hand, trumpMode, trumpSuit, knowledge)
    }

    private fun chooseTacticalLead(
        state: HokmMatchState,
        seat: Int,
        legal: List<HokmCard>,
        knowledge: HokmBotKnowledge,
        trumpMode: HokmTrumpMode?,
        trumpSuit: HokmSuit?,
    ): HokmCard {
        val partnerSeat = (seat + 2) % HokmMatchState.SEAT_COUNT
        val oppSeats = listOf((seat + 1) % 4, (seat + 3) % 4)
        val unseenTrumps = knowledge.unseenTrumpsCount(trumpSuit)
        val myTrumps = if (trumpSuit != null) legal.filter { it.suit == trumpSuit } else emptyList()
        val nonTrumps = legal.filter { it.suit != trumpSuit }

        // Baam pursuit: cash boss winners aggressively so opponents never steal a single trick!
        if (state.baamPursuitActive && seat % 2 == state.baamPursuitTeam) {
            val bossTrump = myTrumps.firstOrNull { knowledge.isBossInSuit(it, trumpMode) }
            if (bossTrump != null && unseenTrumps > 0) return bossTrump
            val bossSide = nonTrumps.firstOrNull { card ->
                knowledge.isBossInSuit(card, trumpMode) &&
                    (unseenTrumps == 0 || oppSeats.none { knowledge.isVoid(it, card.suit) })
            }
            if (bossSide != null) return bossSide
            return legal.maxByOrNull {
                it.effectiveStrength(trumpMode) + if (it.suit == trumpSuit) 15 else 0
            } ?: legal.first()
        }

        // 1. Pull enemy trumps when we have trump control & opponents still hold trumps!
        if (trumpSuit != null && unseenTrumps > 0 && myTrumps.isNotEmpty()) {
            val enemiesKnownVoidInTrump = oppSeats.all { knowledge.isVoid(it, trumpSuit) }
            if (!enemiesKnownVoidInTrump) {
                val isHakemTeam = seat % 2 == state.hakemTeam
                val bossTrumps = myTrumps.filter { knowledge.isBossInSuit(it, trumpMode) }
                if ((isHakemTeam && myTrumps.size >= 3) || myTrumps.size >= 4 || (bossTrumps.size >= 2 && myTrumps.size >= 3)) {
                    return bossTrumps.minByOrNull { it.effectiveStrength(trumpMode) }
                        ?: myTrumps.maxByOrNull { it.effectiveStrength(trumpMode) }
                        ?: myTrumps.first()
                }
            }
        }

        // 2. Cash TRUE boss non-trump cards in suits where neither opponent is known void (or trumps are exhausted)!
        val safeBossNonTrumps = nonTrumps.filter { card ->
            knowledge.isBossInSuit(card, trumpMode) &&
                (unseenTrumps == 0 || oppSeats.none { knowledge.isVoid(it, card.suit) })
        }
        if (safeBossNonTrumps.isNotEmpty()) {
            // Prefer cashing from shorter side suits first (less chance of being ruffed!)
            return safeBossNonTrumps.minByOrNull { card ->
                nonTrumps.count { it.suit == card.suit }
            } ?: safeBossNonTrumps.first()
        }

        // 3. Partnership teamwork: if partner is KNOWN VOID in a non-trump suit and still has trumps,
        //    feed a low card of that suit so partner gets a free ruff!
        if (trumpSuit != null && unseenTrumps > 0 && !knowledge.isVoid(partnerSeat, trumpSuit)) {
            val partnerVoidLeads = nonTrumps.filter { card ->
                knowledge.isVoid(partnerSeat, card.suit) &&
                    !knowledge.isBossInSuit(card, trumpMode)
            }
            if (partnerVoidLeads.isNotEmpty()) {
                return partnerVoidLeads.minByOrNull { it.effectiveStrength(trumpMode) }
                    ?: partnerVoidLeads.first()
            }
        }

        // 4. Saras / Naras (no-trump): establish our longest strong suit
        if (trumpSuit == null) {
            val bySuit = legal.groupBy { it.suit }
            val bestRun = bySuit.maxByOrNull { (_, cards) ->
                val strongCount = cards.count { it.effectiveStrength(trumpMode) >= 12 }
                cards.size * 5 + strongCount * 4
            }?.value ?: legal
            val top = bestRun.maxByOrNull { it.effectiveStrength(trumpMode) }
            // Lead top of touching sequence (e.g. K-Q or 3-4 in Naras), else low to protect tenace
            return if (top != null && knowledge.higherUnseenInSuitCount(top, trumpMode) == 0) {
                top
            } else {
                bestRun.minByOrNull { it.effectiveStrength(trumpMode) } ?: legal.first()
            }
        }

        // 5. Avoid leading into an opponent's known void (when trumps remain) or breaking a protected K-x/Q-x!
        val safePool = nonTrumps.filter { card ->
            unseenTrumps == 0 || oppSeats.none { knowledge.isVoid(it, card.suit) }
        }.ifEmpty { nonTrumps }.ifEmpty { legal }

        // Prefer leading a low card from a weak suit or a singleton/doubleton (to set up our own ruffing void!)
        return safePool.minByOrNull { card ->
            val suitCards = safePool.filter { it.suit == card.suit }
            val hasUnprotectedKing = suitCards.size == 2 && suitCards.any { it.effectiveStrength(trumpMode) == 13 }
            val singletonBonus = if (suitCards.size == 1 && myTrumps.isNotEmpty() && card.effectiveStrength(trumpMode) < 12) -10 else 0
            card.effectiveStrength(trumpMode) * 2 + (if (hasUnprotectedKing) 12 else 0) + singletonBonus
        } ?: legal.first()
    }

    /**
     * Intelligent discard when unable to win or when partner has locked the trick:
     * - Protects trumps and boss winners
     * - Preserves guarded honors (K-x, Q-x-x)
     * - Actively sheds low cards from short weak side suits (length 1-2) to CREATE A VOID for future ruffs!
     */
    private fun smartDiscard(
        legal: List<HokmCard>,
        hand: List<HokmCard>,
        trumpMode: HokmTrumpMode?,
        trumpSuit: HokmSuit?,
        knowledge: HokmBotKnowledge,
    ): HokmCard {
        val nonTrumps = legal.filter { it.suit != trumpSuit }
        val pool = nonTrumps.ifEmpty { legal }
        val hasTrumpsToRuff = trumpSuit != null && hand.any { it.suit == trumpSuit }

        return pool.minByOrNull { card ->
            val str = card.effectiveStrength(trumpMode)
            val suitCards = hand.filter { it.suit == card.suit }
            val isBoss = knowledge.isBossInSuit(card, trumpMode)
            var keepScore = str * 3
            if (isBoss) keepScore += 60
            // Guard a King (13) or Queen (12) that has one protector card
            if (suitCards.size == 2 && suitCards.any { it.effectiveStrength(trumpMode) == 13 } && str < 13) {
                keepScore += 22
            }
            // If we have trumps and this is a short suit with NO boss/strong honor, shed it to create a void!
            if (hasTrumpsToRuff && card.suit != trumpSuit && suitCards.size <= 2 && !isBoss && str < 12) {
                keepScore -= 18
            }
            keepScore
        } ?: legal.first()
    }

    /**
     * Hard Hokm AI: void-aware PIMC determinization + 12-card alpha-beta endgame solver.
     * Samples consistent worlds from [knowledge] (never reading hidden live hands!) and
     * combines expected rollout outcome with tactical heuristic tie-breaking.
     */
    private fun chooseHardCard(
        state: HokmMatchState,
        seat: Int,
        legal: List<HokmCard>,
        knowledge: HokmBotKnowledge,
        random: Random,
    ): HokmCard {
        val botTeam = seat % 2
        val totalCards = state.players.sumOf { it.hand.size }
        val sampleCount = when {
            totalCards <= 12 -> 20
            legal.size >= 8 -> 14
            legal.size >= 5 -> 20
            else -> 26
        }

        val worlds = buildList {
            repeat(sampleCount) {
                knowledge.sampleWorld(state, random)?.let(::add)
            }
        }
        if (worlds.isEmpty()) {
            return chooseTacticalCard(state, seat, legal, knowledge)
        }

        // Exact alpha-beta endgame solve for the last 3 tricks (<= 12 total cards)!
        if (totalCards <= 12) {
            val votes = mutableMapOf<String, Int>()
            worlds.forEach { world ->
                HokmBotSimulator.solveEndgame(world, seat, botTeam, maxCards = 12)
                    ?.id
                    ?.let { id -> votes[id] = (votes[id] ?: 0) + 1 }
            }
            val elected = votes.maxByOrNull { it.value }?.key
            legal.firstOrNull { it.id == elected }?.let { return it }
        }

        val tacticalChoice = chooseTacticalCard(state, seat, legal, knowledge)
        var bestCard = tacticalChoice
        var bestScore = Int.MIN_VALUE

        legal.forEach { card ->
            var sum = 0
            var valid = 0
            worlds.forEach { world ->
                val eval = HokmBotSimulator.evaluateCandidate(
                    world = world,
                    seat = seat,
                    card = card,
                    botTeam = botTeam,
                    maxRolloutTricks = 6,
                )
                if (eval != Int.MIN_VALUE) {
                    sum += eval
                    valid++
                }
            }
            if (valid > 0) {
                val avg = sum / valid
                val tacticalTieBreak = if (card.id == tacticalChoice.id) 6 else 0
                val totalScore = avg * 10 + tacticalTieBreak
                if (totalScore > bestScore) {
                    bestScore = totalScore
                    bestCard = card
                }
            }
        }
        return bestCard
    }
}
