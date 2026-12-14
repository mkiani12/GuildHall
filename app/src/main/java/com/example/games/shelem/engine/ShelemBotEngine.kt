package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemSuit
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Bots with three deliberately different strengths.
 *
 * • Easy: greedy legal play with human-like mistakes.
 * • Medium: follow/duck/ruff heuristics and void inference.
 * • Hard: Perfect-Information Monte Carlo (PIMC) determinization. It only
 *   knows its own hand, the public trick history, revealed cards and inferred
 *   voids; opponent hands are sampled from the unseen deck. It evaluates each
 *   legal card over many sampled worlds and picks the highest expected team
 *   score. No hidden hand is ever read.
 */
object ShelemBotEngine {

    /**
     * Human-paced auction decision.
     *
     * Bots only use their own hand, the public bid/pass history, the number of
     * live seats, and the public freeze state. A bot does not jump straight to
     * its maximum: low auctions move in one or two steps, and only a high
     * auction or an exceptional hand unlocks a larger jump. The same seed can
     * produce a normal raise, a sandbagged opener or a one-step bluff because
     * every tendency below is a probability, never a fixed rule.
     */
    fun chooseBid(
        state: ShelemMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): Int? {
        val player = state.playerAt(seat) ?: return null
        val bidding = state.bidding ?: return null
        if (state.phase != ShelemPhase.BIDDING || bidding.currentSeat != seat) return null
        // A seat that has passed is out of this auction: never bid again.
        if (bidding.hasPassed(seat)) return null

        val rules = state.rules
        val step = rules.bidStep
        if (step <= 0) return null
        val lowestLegal = ShelemBotHeuristics.alignBidUp(rules.minimumBid, step)
        val highestLegal = ShelemBotHeuristics.alignBidDown(rules.maxBid, step)
        if (lowestLegal > highestLegal) return null

        val current = bidding.highestBid
        if (current >= highestLegal) return null

        val difficulty = player.difficulty
        val profile = ShelemBotHeuristics.bidProfile(difficulty)
        val handEval = ShelemBotHeuristics.evaluateHandForBidding(player.hand, rules, difficulty)
        val signals = ShelemBotHeuristics.analyzeAuctionSignals(state, seat, handEval, difficulty)
        val estimate = handEval.estimatedValue + signals.teamSynergyDelta
        // "Table feel": easy bots are erratic and shade low, hard bots are
        // stable and slightly optimistic. The draw comes from the caller's
        // seeded Random, so replaying a seed replays the same auction.
        val noise = random.nextInt(profile.noiseRange.first, profile.noiseRange.last + 1)
        val comfort = (estimate + noise + profile.comfortBias).coerceIn(0, highestLegal)
        val freezeBoost = when {
            state.isSeatFrozen(seat) -> profile.freezeBoost
            ShelemBotHeuristics.nearFreezeThreshold(state, seat) -> profile.freezeBoost / 2
            else -> 0
        }
        val baseAdjusted = (comfort + freezeBoost).coerceIn(0, highestLegal)
        val activeOpponents = ShelemBotHeuristics.activeOpponentCount(state, seat)
        val trailingPasses = ShelemBotHeuristics.trailingPassCount(bidding)
        // Individual 3P/5P standings change the physics of the auction: a dangerous rival on a
        // cheap contract gets raised, a frozen/near-target bot reaches further, and a clear
        // leader stops gambling. Four-player team play keeps the partnership profile.
        val endgame = ShelemBotHeuristics.endgameBidPlan(
            state = state,
            seat = seat,
            estimate = baseAdjusted,
            current = current,
            step = step,
            trailingPasses = trailingPasses,
        )
        val adjusted = (
            baseAdjusted + endgame.comfortBonusSteps * step -
                if (endgame.protectLead) step else 0
            ).coerceIn(0, highestLegal)

        // Respect partner's live highest bid unless we hold dominant trump control or a
        // substantially stronger hand that should pick Hokm and bury the widow.
        if (signals.partnerCurrentlyHighest) {
            val dominantTakeover = handEval.effectiveTrumpCount >= 6 && adjusted >= current + step * 3
            val powerhouseTakeover = adjusted >= current + step * 5
            if (signals.letPartnerDeclare && !dominantTakeover && !powerhouseTakeover) {
                return null
            }
            if (!dominantTakeover && !powerhouseTakeover) return null
        }

        // A bluff is most attractive with nobody left to punish it, near the
        // freeze line, or after opponents have gone quiet. A showdown adds
        // pressure; a protected lead or an early partner fold removes it.
        val pressure = (if (activeOpponents <= 1) 1 else 0) +
            (if (ShelemBotHeuristics.nearFreezeThreshold(state, seat)) 1 else 0) +
            (if (trailingPasses >= 2) 1 else 0)
        var bluffChance = (profile.bluffBaseChance + pressure * profile.bluffPressureBonus)
            .coerceAtMost(profile.maxBluffChance)
        if (endgame.extraBluffChance > 0f) {
            bluffChance = (bluffChance + endgame.extraBluffChance).coerceAtMost(0.75f)
        }
        if (endgame.protectLead) bluffChance *= 0.4f
        if (signals.partnerPassedWithoutBidding && difficulty != ShelemDifficulty.EASY) {
            bluffChance *= 0.5f
        }
        val bluffing = random.nextFloat() < bluffChance
        // A hard 3P bot that is mathematically out of the race may step aside for a lower
        // third player instead of bidding a contract that only helps the current leader.
        if (difficulty == ShelemDifficulty.HARD && endgame.kingmakerPass) return null

        if (current <= 0) {
            // Weak hands without trump control or partner backing stay out; easy bots
            // reach further and occasionally open anyway.
            val weakShapeWithoutPartner = difficulty != ShelemDifficulty.EASY &&
                signals.partnerPassedWithoutBidding &&
                handEval.effectiveTrumpCount <= 3 &&
                handEval.specialCount == 0
            val openingReach = if (weakShapeWithoutPartner) 0 else profile.openingReachSteps
            if (adjusted + step * openingReach < lowestLegal) return null
            // Deliberate hesitation: a real player sometimes lets the table
            // open instead of starting with every playable hand.
            if (random.nextFloat() < profile.hesitationChance) return null

            val underbidSteps = if (random.nextFloat() < profile.underbidChance) {
                random.nextInt(1, profile.maxUnderbidSteps + 1)
            } else {
                0
            }
            var target = ShelemBotHeuristics.alignBidDown(
                (adjusted - underbidSteps * step).coerceAtLeast(0),
                step,
            ).coerceAtLeast(lowestLegal)
            if (bluffing) target = (target + step).coerceAtMost(highestLegal)
            return target.coerceIn(lowestLegal, highestLegal)
        }

        val needed = maxOf(ShelemBotHeuristics.nextBidAbove(current, step), lowestLegal)
        if (needed > highestLegal) return null

        // Withdraw as soon as the auction is clearly past this hand. Strong combined
        // team trumps + partner signal keep the bot competing one step longer; a weak
        // shape with risky points and a folded partner exits earlier.
        val partnerCompetitionRelief = if (signals.competeForPartner && signals.estimatedTeamTrumps >= 8) 1 else 0
        val unsafeWeakExitPenalty = if (
            difficulty != ShelemDifficulty.EASY &&
            signals.partnerPassedWithoutBidding &&
            handEval.effectiveTrumpCount <= 4 &&
            handEval.pointSafetyScore < 0
        ) {
            1
        } else {
            0
        }
        val withdrawMargin = (
            step * (profile.withdrawBaseSteps + activeOpponents + unsafeWeakExitPenalty) -
                (endgame.withdrawReliefSteps + partnerCompetitionRelief) * step
            ).coerceAtLeast(step)
        val overNeeded = needed - adjusted
        if (!endgame.spoilRival && !endgame.callBluff) {
            if (overNeeded >= withdrawMargin + step) return null
            if (overNeeded >= withdrawMargin && !bluffing) return null
        }

        // Low auctions move one or two steps at a time. A high auction earns
        // a three-step move; only a hand near the table maximum may leap.
        val auctionHigh = current >= lowestLegal + step * 6
        val exceptional = adjusted >= highestLegal - step * 4 ||
            adjusted - current >= step * 6 ||
            (signals.estimatedTeamTrumps >= 9 && adjusted - current >= step * 4)
        val maxJumpSteps = (
            when {
                exceptional -> 4
                auctionHigh -> 3
                else -> 2
            } + endgame.jumpBonus
            ).coerceAtMost(5)
        val desired = ShelemBotHeuristics.alignBidDown(adjusted, step)
            .coerceAtLeast(needed)
        val wantedSteps = ((desired - needed) / step + 1).coerceIn(1, maxJumpSteps)
        val jumpSteps = if (wantedSteps <= 1) {
            1
        } else {
            random.nextInt(1, wantedSteps + 1)
        }
        var bid = (needed + (jumpSteps - 1) * step).coerceAtMost(highestLegal)
        // A bluff is one step more aggressive than the pacing suggests.
        if (bluffing) bid = (bid + step).coerceAtMost(highestLegal)
        // Sandbagging while raising makes the same hand produce a different
        // final contract on another seed without ever bidding below the
        // current auction. A spoiler or partner-support bid never sandbags.
        if (!bluffing && !endgame.spoilRival && !signals.competeForPartner && bid > needed &&
            random.nextFloat() < profile.underbidChance
        ) {
            bid -= step
        }
        return bid.takeIf { it > current && it >= lowestLegal && it % step == 0 }
    }

    fun choosePartnerCandidate(state: ShelemMatchState, seat: Int): Int? {
        val partnerState = state.partnerState ?: return null
        if (state.declarerSeat != seat || state.phase != ShelemPhase.PARTNER_SELECTION) return null
        val eligible = state.players
            .filter { it.seat != seat && partnerState.isEligible(it.seat) }
        if (eligible.isEmpty()) return null

        val bot = state.playerAt(seat)
        val estimate = bot?.let {
            ShelemBotHeuristics.estimatedContractValue(it.hand, state.rules, it.difficulty)
        } ?: 0
        val standings = ShelemBotHeuristics.endgameStandings(state, seat)

        // A monster hand can reasonably go alone, but a partner is usually
        // better in the five-player 3-vs-2 game. In the individual endgame a
        // partner receives the same contract delta as the declarer. Recruiting
        // a frozen rival, or one already ahead who could cross the target this
        // hand, is playing for their win; the shared delta never closes a gap
        // to a rival who is far ahead either.
        val dangerousPartners = eligible.filter { candidate ->
            val score = state.seatScore(candidate.seat)
            val ahead = score > standings.botScore
            val frozen = state.rules.isFrozen(score)
            val couldWinThisHand = score + (state.bidding?.highestBid ?: 0) >= state.rules.targetScore
            frozen || (ahead && (couldWinThisHand || score > standings.botScore + 100))
        }
        val safeEligible = eligible.filterNot { it in dangerousPartners }
        // If every possible partner benefits more than the bot, go alone
        // instead of handing a rival the declaring share.
        if (safeEligible.isEmpty()) return null

        if (bot?.difficulty == ShelemDifficulty.HARD && estimate >= state.rules.maxBid - 20) {
            return null
        }

        val previousHighest = state.bidding?.previousHighestBidderSeat
        val safeSeats = safeEligible.map { it.seat }.toSet()
        val recommended = buildList {
            previousHighest?.takeIf { it in safeSeats }?.let(::add)
            (seat + 1) % state.seatCount
            safeEligible.sortedByDescending { it.bid }.forEach { add(it.seat) }
        }.distinct().filter { it in safeSeats }

        return when (bot?.difficulty ?: ShelemDifficulty.MEDIUM) {
            ShelemDifficulty.HARD -> recommended.maxByOrNull { candidate ->
                val bid = state.playerAt(candidate)?.bid ?: 0
                val prior = if (candidate == previousHighest) 15 else 0
                // A frozen seat behind the bot is safe for the standings, but
                // still a less useful partner than a live hand.
                val frozenRisk = if (state.rules.isFrozen(state.seatScore(candidate))) 30.0 else 0.0
                bid + prior - frozenRisk
            } ?: safeEligible.random().seat
            ShelemDifficulty.MEDIUM -> recommended.maxByOrNull { candidate ->
                val bid = state.playerAt(candidate)?.bid ?: 0
                val prior = if (candidate == previousHighest) 10 else 0
                bid + prior
            } ?: safeEligible.random().seat
            ShelemDifficulty.EASY -> safeEligible.random().seat
        }
    }

    fun respondToPartnerRequest(
        state: ShelemMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): Boolean {
        val player = state.playerAt(seat) ?: return false
        val standings = ShelemBotHeuristics.endgameStandings(state, seat)
        // In the individual endgame, partnering a declarer who is already closing on the
        // target usually pushes that rival over the line first. A hard bot refuses unless
        // it is itself in the same race.
        if (player.difficulty == ShelemDifficulty.HARD && standings.individual) {
            val declarerScore = state.declarerSeat?.let { state.seatScore(it) } ?: 0
            val declarerDanger = declarerScore >= state.rules.freezeThreshold
            if (declarerDanger && declarerScore > standings.botScore + 50) return false
        }
        val estimate = ShelemBotHeuristics.estimatedContractValue(player.hand, state.rules, player.difficulty)
        val threshold = when (player.difficulty) {
            ShelemDifficulty.EASY -> 112
            ShelemDifficulty.MEDIUM -> 102
            ShelemDifficulty.HARD -> 96
        } - if (state.isSeatFrozen(seat)) 12 else 0
        val hesitation = when (player.difficulty) {
            ShelemDifficulty.EASY -> random.nextInt(-12, 13)
            ShelemDifficulty.MEDIUM -> random.nextInt(-5, 6)
            ShelemDifficulty.HARD -> 0
        }
        return estimate + hesitation >= threshold
    }

    fun chooseDiscard(state: ShelemMatchState, seat: Int): List<String> {
        val declarer = state.playerAt(seat) ?: return emptyList()
        val trump = ShelemBotHeuristics.bestTrumpSuit(declarer.hand)
        return ShelemBotHeuristics.discardCandidates(
            hand = declarer.hand,
            discardCount = state.rules.widowSize,
            trumpSuit = trump,
        ).map { it.id }
    }

    fun chooseSoloTrump(state: ShelemMatchState, seat: Int): ShelemSuit {
        val player = state.playerAt(seat) ?: return ShelemSuit.SPADES
        val preferred = ShelemBotHeuristics.bestTrumpSuit(player.hand)
        if (player.hand.any { !it.isSpecial && it.suit == preferred }) {
            return preferred
        }
        return player.hand.firstOrNull { !it.isSpecial }?.suit ?: preferred
    }

    fun chooseCard(
        state: ShelemMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): String? {
        val player = state.playerAt(seat) ?: return null
        if (state.phase != ShelemPhase.PLAYING || state.currentSeat != seat) return null
        val legal = ShelemEngine.legalCards(state, seat)
        if (legal.isEmpty()) return null
        if (legal.size == 1) return legal.first().id

        return when (player.difficulty) {
            ShelemDifficulty.EASY -> easyCard(state, player, legal, random).id
            ShelemDifficulty.MEDIUM -> mediumCard(state, player, legal, random).id
            ShelemDifficulty.HARD -> hardCard(state, player, legal, random).id
        }
    }

    private fun easyCard(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        random: Random,
    ): ShelemCard {
        val trick = state.currentTrick
        if (trick == null || trick.plays.isEmpty()) {
            // Even an easy bot avoids throwing a 5/10/Ace into unseen jokers on
            // the opening lead when a 0-point suit card is available.
            if (state.firstLeadPending) {
                val knowledge = ShelemBotKnowledge.fromState(state, player.seat)
                val trump = state.trumpSuit ?: ShelemBotHeuristics.bestTrumpSuit(player.hand)
                val suitCards = legal.filter { !it.isSpecial && it.suit == trump }
                val zeroPool = (suitCards.ifEmpty { legal }).filter { !it.isSpecial && it.points == 0 }
                if (zeroPool.isNotEmpty() && (knowledge.remainingSpecialCount() > 0 || random.nextFloat() < 0.85f)) {
                    return zeroPool.random(random)
                }
            }
            val nonPoint = legal.filter { it.points == 0 && !it.isSpecial }
            val pool = if (nonPoint.isNotEmpty() && random.nextFloat() < 0.85f) nonPoint else legal
            return pool.random(random)
        }
        if (random.nextFloat() < 0.28f) {
            // Keep the sloppy-trick chance, but bias it to non-point cards so
            // an easy bot looks careless rather than actively generous.
            val nonPoint = legal.filter { it.points == 0 && !it.isSpecial }
            val pool = if (nonPoint.isNotEmpty() && random.nextFloat() < 0.8f) nonPoint else legal
            return pool.random(random)
        }
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, trick.plays)
        val partnerWinning = currentWinner?.let {
            ShelemBotHeuristics.isScoringAlly(state, player.seat, it.seat)
        } == true
        if (partnerWinning) {
            return ShelemBotHeuristics.lowestNonPoint(legal) ?: legal.first()
        }
        val winners = legal.filter { ShelemBotHeuristics.canWinTrick(state, player.seat, it, trick.plays) }
        val nonSpecialWinners = winners.filter { !it.isSpecial }
        val trickCardPoints = trick.plays.sumOf { it.card.points }
        if (nonSpecialWinners.isNotEmpty() && trickCardPoints > 0) {
            return nonSpecialWinners.minByOrNull { it.normalStrength } ?: nonSpecialWinners.first()
        }
        if (winners.isNotEmpty() && trickCardPoints >= 10) {
            return winners.minByOrNull { ShelemBotHeuristics.cardStrength(state, it) } ?: winners.first()
        }
        val nonPoint = legal.filter { it.points == 0 && !it.isSpecial }
        return (if (random.nextFloat() < 0.75f) nonPoint.ifEmpty { legal } else legal).random(random)
    }

    private fun mediumCard(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        random: Random,
    ): ShelemCard {
        val knowledge = ShelemBotKnowledge.fromState(state, player.seat)
        val trick = state.currentTrick
        if (trick == null || trick.plays.isEmpty()) {
            return ShelemBotHeuristics.chooseSmartLead(
                state = state,
                player = player,
                legal = legal,
                knowledge = knowledge,
                random = random,
                allowIndividualRiskyLead = true,
            )
        }
        return ShelemBotHeuristics.chooseSmartFollow(
            state = state,
            player = player,
            legal = legal,
            knowledge = knowledge,
        )
    }

    private fun hardCard(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        random: Random,
    ): ShelemCard {
        val knowledge = ShelemBotKnowledge.fromState(state, player.seat)
        val botTeam = player.teamId
        // 5P-solo faces 4 unteamed defenders, so rare void/singleton layouts
        // need denser coverage than the 20/28/40 ladder; +12 uses only the
        // public solo flag and legal size, never a hidden hand.
        val isFiveSolo = state.rules.playerCount == ShelemPlayerCount.FIVE && state.solo
        val sampleCount = when {
            legal.size >= 12 -> 20
            legal.size >= 8 -> 28
            else -> 40
        } + if (isFiveSolo) 12 else 0
        val totalCards = state.players.sumOf { it.hand.size }
        val worlds = buildList {
            repeat(sampleCount) {
                knowledge.sampleWorld(state, random)?.let(::add)
            }
        }
        if (worlds.isEmpty()) {
            return mediumCard(state, player, legal, random)
        }

        // Exact double-dummy solve over each sampled world for the final
        // tricks. This is still PIMC: the solver only sees a world built
        // from the bot's own hand and public information.
        if (totalCards <= 10) {
            val votes = mutableMapOf<String, Int>()
            worlds.forEach { world ->
                ShelemBotSimulator.solveEndgame(
                    state = world,
                    seat = player.seat,
                    botTeam = botTeam,
                    maxCards = 10,
                )?.id?.let { id -> votes[id] = (votes[id] ?: 0) + 1 }
            }
            val elected = votes.maxByOrNull { it.value }?.key
            legal.firstOrNull { it.id == elected }?.let { return it }
        }

        var bestCard = legal.first()
        var bestScore = Int.MIN_VALUE
        val tacticalSignal = legal.associateWith { card ->
            ShelemBotHeuristics.evaluateTacticalMoveSignal(state, player, card, knowledge)
        }
        legal.forEach { card ->
            var total = 0
            var valid = 0
            worlds.forEach { world ->
                val value = ShelemBotSimulator.evaluateCandidate(
                    world = world,
                    seat = player.seat,
                    card = card,
                    botTeam = botTeam,
                    random = random,
                )
                if (value != Int.MIN_VALUE) {
                    total += value
                    valid++
                }
            }
            if (valid > 0) {
                val average = total / valid
                val score = average * 100 + (tacticalSignal[card] ?: 0)
                if (score > bestScore) {
                    bestScore = score
                    bestCard = card
                }
            }
        }
        return bestCard
    }

    /** Human-readable strength label used by the lobby / debugging tests. */
    fun describeHandStrength(state: ShelemMatchState, seat: Int): Int {
        val player = state.playerAt(seat) ?: return 0
        return ShelemBotHeuristics.estimatedContractValue(player.hand, state.rules, player.difficulty)
    }

    fun isSupportedPlayerCount(count: Int): Boolean =
        ShelemPlayerCount.entries.any { it.seats == count }

    fun partnerSeatFor(state: ShelemMatchState, seat: Int): Int? =
        state.players
            .firstOrNull { it.seat != seat && it.teamId == state.playerAt(seat)?.teamId }
            ?.seat

    fun shouldBotAct(state: ShelemMatchState, seat: Int): Boolean =
        state.playerAt(seat)?.isBot == true && ShelemEngine.canAct(state, seat)

    fun bidForBotIfNeeded(
        state: ShelemMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): ShelemAction? {
        if (!shouldBotAct(state, seat)) return null
        return when (state.phase) {
            ShelemPhase.BIDDING -> chooseBid(state, seat, random)?.let {
                ShelemAction.Bid(seat, it)
            } ?: ShelemAction.Pass(seat)
            ShelemPhase.PARTNER_SELECTION -> choosePartnerCandidate(state, seat)?.let {
                ShelemAction.ProposePartner(seat, it)
            } ?: ShelemAction.GoSolo(seat)
            ShelemPhase.PARTNER_RESPONSE -> ShelemAction.RespondPartner(
                seat,
                respondToPartnerRequest(state, seat, random),
            )
            ShelemPhase.WIDOW_DISCARD -> ShelemAction.DiscardWidow(
                seat,
                chooseDiscard(state, seat),
            )
            ShelemPhase.SOLO_TRUMP -> ShelemAction.DeclareTrump(
                seat,
                chooseSoloTrump(state, seat),
            )
            ShelemPhase.PLAYING -> chooseCard(state, seat, random)?.let {
                ShelemAction.PlayCard(seat, it)
            }
            else -> null
        }
    }
}
