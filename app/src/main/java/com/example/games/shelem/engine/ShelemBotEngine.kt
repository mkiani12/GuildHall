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
        val estimate = ShelemBotHeuristics.estimatedContractValue(player.hand, rules, difficulty)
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
        // leader stops gambling. Four-player team play keeps the old profile.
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

        // Partnerships only exist during a four-player auction, or after a
        // five-player declarer has recruited a partner. Three-player and
        // five-player bidding before the partner call are individual.
        val partnerCurrentlyHighest = when (rules.playerCount) {
            ShelemPlayerCount.FOUR ->
                bidding.highestBidderSeat?.let {
                    it != seat && ShelemBotHeuristics.isPartner(state, seat, it)
                } == true
            ShelemPlayerCount.FIVE ->
                state.partnerSeat?.let { partner ->
                    partner != seat && bidding.highestBidderSeat == partner
                } == true
            else -> false
        }
        if (partnerCurrentlyHighest && adjusted < current + step * 5) return null

        // A bluff is most attractive with nobody left to punish it, near the
        // freeze line, or after opponents have gone quiet. A showdown adds
        // pressure; a protected lead removes it.
        val pressure = (if (activeOpponents <= 1) 1 else 0) +
            (if (ShelemBotHeuristics.nearFreezeThreshold(state, seat)) 1 else 0) +
            (if (trailingPasses >= 2) 1 else 0)
        var bluffChance = (profile.bluffBaseChance + pressure * profile.bluffPressureBonus)
            .coerceAtMost(profile.maxBluffChance)
        if (endgame.extraBluffChance > 0f) {
            bluffChance = (bluffChance + endgame.extraBluffChance).coerceAtMost(0.75f)
        }
        if (endgame.protectLead) bluffChance *= 0.4f
        val bluffing = random.nextFloat() < bluffChance
        // A hard 3P bot that is mathematically out of the race may step aside for a lower
        // third player instead of bidding a contract that only helps the current leader.
        if (difficulty == ShelemDifficulty.HARD && endgame.kingmakerPass) return null

        if (current <= 0) {
            // Weak hands usually stay out, but easy bots will reach a little
            // further and occasionally open anyway.
            if (adjusted + step * profile.openingReachSteps < lowestLegal) return null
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

        // Withdraw as soon as the auction is clearly past this hand. The
        // margin grows with every opponent still bidding, so a crowded table
        // tolerates a little more competition than a heads-up endgame. A
        // spoiler/call-the-bluff line deliberately stays in below its comfort.
        val withdrawMargin = (
            step * (profile.withdrawBaseSteps + activeOpponents) -
                endgame.withdrawReliefSteps * step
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
            adjusted - current >= step * 6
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
        // current auction. A spoiler bid never sandbags: the point is to make
        // the rival's contract harder, not to make it cheaper.
        if (!bluffing && !endgame.spoilRival && bid > needed &&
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
        // partner who is about to win would share the very points that push
        // them over the target, so a strong enough hand chooses solo instead.
        val dangerousPartners = eligible.filter { candidate ->
            standings.individual && (
                state.seatScore(candidate.seat) >= state.rules.freezeThreshold ||
                    state.seatScore(candidate.seat) > standings.botScore + 100
                )
        }
        if (bot?.difficulty == ShelemDifficulty.HARD) {
            val allPartnersDangerous = dangerousPartners.size == eligible.size
            val soloEscape = standings.individual && allPartnersDangerous &&
                estimate >= state.rules.maxBid - 70
            if (estimate >= state.rules.maxBid - 20 || soloEscape) return null
        }

        val previousHighest = state.bidding?.previousHighestBidderSeat
        val recommended = buildList {
            previousHighest?.takeIf { candidate -> eligible.any { it.seat == candidate } }?.let(::add)
            (seat + 1) % state.seatCount
            state.players
                .filter { it.seat in eligible.map { p -> p.seat } }
                .sortedByDescending { it.bid }
                .forEach { add(it.seat) }
        }.distinct().filter { candidate -> eligible.any { it.seat == candidate } }

        return when (bot?.difficulty ?: ShelemDifficulty.MEDIUM) {
            ShelemDifficulty.HARD -> recommended.maxByOrNull { candidate ->
                val bid = state.playerAt(candidate)?.bid ?: 0
                val prior = if (candidate == previousHighest) 15 else 0
                // Prefer a useful partner who is not already closing on the target.
                val risk = if (!standings.individual) {
                    0.0
                } else {
                    val score = state.seatScore(candidate)
                    when {
                        score >= state.rules.freezeThreshold -> 120.0
                        score > standings.botScore + 100 -> 50.0 + (score - standings.botScore) / 5.0
                        score > standings.botScore -> 15.0 + (score - standings.botScore) / 10.0
                        else -> 0.0
                    }
                }
                bid + prior - risk
            } ?: eligible.random().seat
            ShelemDifficulty.MEDIUM -> recommended.firstOrNull() ?: eligible.random().seat
            ShelemDifficulty.EASY -> eligible.random().seat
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
            return legal.random(random)
        }
        if (random.nextFloat() < 0.28f) return legal.random(random)
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, trick.plays)
        val partnerWinning = currentWinner?.let {
            ShelemBotHeuristics.isScoringAlly(state, player.seat, it.seat)
        } == true
        if (partnerWinning) {
            return ShelemBotHeuristics.lowest(legal) ?: legal.first()
        }
        val winners = legal.filter { ShelemBotHeuristics.canWinTrick(state, player.seat, it, trick.plays) }
        if (winners.isNotEmpty() && trick.plays.any { it.card.points > 0 }) {
            return winners.minByOrNull { it.normalStrength } ?: winners.first()
        }
        val nonPoint = legal.filter { it.points == 0 }
        return (if (random.nextFloat() < 0.7f) nonPoint.ifEmpty { legal } else legal).random(random)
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
            return chooseMediumLead(state, player, legal, knowledge, random)
        }
        val plays = trick.plays
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner?.let {
            ShelemBotHeuristics.isScoringAlly(state, player.seat, it.seat)
        } == true
        val lastToPlay = plays.size >= trick.participantSeats.size - 1
        val points = plays.sumOf { it.card.points }

        if (partnerWinning) {
            val safe = legal.filter {
                !ShelemBotHeuristics.canWinTrick(state, player.seat, it, plays)
            }
            return ShelemBotHeuristics.lowestNonPoint(safe.ifEmpty { legal }) ?: legal.first()
        }

        val winners = legal.filter { ShelemBotHeuristics.canWinTrick(state, player.seat, it, plays) }
            .sortedWith(
                compareBy<ShelemCard> { ShelemBotHeuristics.cardStrength(state, it) }
                    .thenBy { it.points },
            )
        if (winners.isNotEmpty() && (lastToPlay || points > 0 || legal.size == winners.size)) {
            return winners.first()
        }

        // Void in the led suit: a low trump is usually the cheapest ruff.
        // When the led suit is trump, a joker/Barcode follows it, so the hand
        // is not void just because it holds no standard trump.
        val lead = trick.leadSuit
        val specialFollowsTrump = lead != null &&
            state.trumpSuit == lead &&
            player.hand.any { it.isSpecial }
        if (!trick.specialLead && lead != null && !specialFollowsTrump &&
            player.hand.none { !it.isSpecial && it.suit == lead }
        ) {
            val trumps = winners.filter { it.suit == state.trumpSuit }
            if (trumps.isNotEmpty() && points > 0) {
                return trumps.maxByOrNull { it.normalStrength } ?: trumps.first()
            }
        }
        val nonPoint = legal.filter { it.points == 0 }
        return ShelemBotHeuristics.lowestNonPoint(nonPoint.ifEmpty { legal }) ?: legal.first()
    }

    private fun chooseMediumLead(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
        random: Random,
    ): ShelemCard {
        if (state.firstLeadPending) {
            val trump = ShelemBotHeuristics.bestTrumpSuit(player.hand)
            return ShelemBotHeuristics.highest(legal.filter { it.suit == trump })
                ?: legal.filter { !it.isSpecial }.maxByOrNull { it.normalStrength }
                ?: legal.first()
        }
        val trumpsInPlay = knowledge.unseenCards.count { it.suit == state.trumpSuit }
        val ownTrumps = legal.filter { it.suit == state.trumpSuit && !it.isSpecial }
        val declaring = player.teamId == state.declaringTeam
        if (declaring && trumpsInPlay > 0 && ownTrumps.isNotEmpty()) {
            return ShelemBotHeuristics.highest(ownTrumps) ?: ownTrumps.first()
        }
        val avoidSuits = knowledge.voids
            .filterKeys { it != player.seat }
            .flatMap { it.value }
            .toSet()
        // 5P-solo declarer has no partner: every known void here is a
        // defender who can ruff, so skip a blind A/10 cash into those suits
        // and fall through to the void-avoiding low lead below. Uses only
        // the public solo flag and full-history inferred voids, never a
        // hidden hand.
        val isFiveSoloDeclarer = state.rules.playerCount == ShelemPlayerCount.FIVE &&
            state.solo &&
            player.teamId == state.declaringTeam
        // 5P-partnered declaring side faces void-coordinated 3-way defense:
        // skip a blind A/10 cash into a suit where any defender is known void
        // from full trick history, falling through to the void-avoiding low
        // lead. Uses only public teamIds and inferred voids, never a hidden hand.
        val isFivePartneredDeclarer = state.rules.playerCount == ShelemPlayerCount.FIVE &&
            !state.solo &&
            player.teamId == state.declaringTeam
        // 3P solo declarer faces 1-vs-2 void-coordinated ruffs: skip a blind
        // A/10 cash into a suit where any defender is known void from full
        // trick history, falling through to the void-avoiding low lead.
        // Uses only public teamIds and inferred voids, never a hidden hand.
        val isThreeDeclarer = state.rules.playerCount == ShelemPlayerCount.THREE &&
            player.teamId == state.declaringTeam
        val defenderVoidSuits = knowledge.voids
            .filterKeys { seat -> state.playerAt(seat)?.teamId != player.teamId }
            .flatMap { it.value }
            .toSet()
        val isDefender = player.teamId != state.declaringTeam
        val safeAces = legal.filter { it.rank?.id == "A" || it.rank?.id == "10" }
            .filterNot { card ->
                (isFiveSoloDeclarer && card.suit != null && card.suit in avoidSuits) ||
                    (isFivePartneredDeclarer && card.suit != null && card.suit in defenderVoidSuits) ||
                    (isThreeDeclarer && card.suit != null && card.suit in defenderVoidSuits)
            }
            .filter { card ->
                // In an individual game a defender's 10 is only a "safe cash" when no unseen
                // higher card can beat it. Otherwise leading it is a calculated risk handled
                // by the probabilistic branch below, not an automatic donation.
                if (!state.usesIndividualScores() || !isDefender || card.suit == null) {
                    true
                } else {
                    val unseenHigher = knowledge.unseenCards.any { unseen ->
                        unseen.suit == card.suit && unseen.normalStrength > card.normalStrength
                    }
                    // A declaring-side player known void in this suit may ruff the "safe"
                    // cash if any trump is still unseen. That is the risk the defender has
                    // to weigh, not a reason to assume the 10 is unbeatable.
                    val declaringVoid = knowledge.voids.any { (seat, suits) ->
                        state.playerAt(seat)?.teamId == state.declaringTeam && card.suit in suits
                    }
                    val unseenTrumps = knowledge.unseenCards.count { it.suit == state.trumpSuit }
                    val canBeRuffed = card.suit != state.trumpSuit && declaringVoid && unseenTrumps > 0
                    !unseenHigher && !canBeRuffed
                }
            }
        if (safeAces.isNotEmpty()) {
            return safeAces.minByOrNull { it.normalStrength } ?: safeAces.first()
        }
        // An individual defender may take a calculated risk and lead a 5/10/Ace that is
        // not proven safe. It sometimes wins the trick outright, and sometimes it draws
        // a trump or a higher card; doing it every time would just donate points.
        if (state.usesIndividualScores() && isDefender && random.nextFloat() < 0.12f) {
            val riskyPoint = legal.filter { !it.isSpecial && it.points > 0 }
                .maxByOrNull { it.points + it.normalStrength }
            if (riskyPoint != null) return riskyPoint
        }
        val candidates = legal.filter { !it.isSpecial && it.suit !in avoidSuits }
        return ShelemBotHeuristics.lowest(candidates.ifEmpty { legal }) ?: legal.first()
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
        // need denser coverage than the 16/24/36 ladder; +12 uses only the
        // public solo flag and legal size, never a hidden hand.
        val isFiveSolo = state.rules.playerCount == ShelemPlayerCount.FIVE && state.solo
        val sampleCount = when {
            legal.size >= 12 -> 16
            legal.size >= 8 -> 24
            else -> 36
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
        // few tricks. This is still PIMC: the solver only sees a world built
        // from the bot's own hand and public information.
        if (totalCards <= 8) {
            val votes = mutableMapOf<String, Int>()
            worlds.forEach { world ->
                ShelemBotSimulator.solveEndgame(
                    state = world,
                    seat = player.seat,
                    botTeam = botTeam,
                    maxCards = 8,
                )?.id?.let { id -> votes[id] = (votes[id] ?: 0) + 1 }
            }
            val elected = votes.maxByOrNull { it.value }?.key
            legal.firstOrNull { it.id == elected }?.let { return it }
        }

        var bestCard = legal.first()
        var bestScore = Int.MIN_VALUE
        val mediumSignal = legal.associateWith { card ->
            heuristicSignal(state, player, card)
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
                val score = average * 100 + (mediumSignal[card] ?: 0)
                if (score > bestScore) {
                    bestScore = score
                    bestCard = card
                }
            }
        }
        return bestCard
    }

    private fun heuristicSignal(
        state: ShelemMatchState,
        player: ShelemPlayer,
        card: ShelemCard,
    ): Int {
        val trick = state.currentTrick
        if (trick == null || trick.plays.isEmpty()) {
            var score = card.points * 2 + card.normalStrength
            if (card.suit == state.trumpSuit) score += 20
            if (state.firstLeadPending && card.isSpecial) score -= 100
            return score
        }
        val winner = ShelemBotHeuristics.trickWinnerPlay(state, trick.plays)
        val partnerWinning = winner?.let {
            ShelemBotHeuristics.isScoringAlly(state, player.seat, it.seat)
        } == true
        val canWin = ShelemBotHeuristics.canWinTrick(state, player.seat, card, trick.plays)
        var score = if (canWin) 30 else 0
        if (partnerWinning) score -= if (canWin) 40 else 0
        score -= card.points * 2
        score -= card.normalStrength / 3
        return score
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
