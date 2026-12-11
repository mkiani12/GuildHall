package com.example.games.shelem.engine

import com.example.games.shelem.model.ShelemCard
import com.example.games.shelem.model.ShelemDifficulty
import com.example.games.shelem.model.ShelemMatchState
import com.example.games.shelem.model.ShelemPhase
import com.example.games.shelem.model.ShelemPlayer
import com.example.games.shelem.model.ShelemPlayerCount
import com.example.games.shelem.model.ShelemSuit
import kotlin.random.Random

/**
 * Shelem bots with three genuinely distinct difficulty levels:
 *
 * • Easy: forgiving, casual play — occasionally misses point smears or ruffs and bids noisily.
 * • Medium: solid human-like club player — counts boss cards & voids, smears 10s/5s to
 *   a safely winning partner, protects point cards, pulls enemy trumps when declaring,
 *   and banks unprotected 10s/5s into the widow.
 * • Hard: Perfect-Information Monte Carlo (PIMC) determinization with void-aware world
 *   sampling, smart rollout policy (smearing, safe leads, ruff discipline), calibrated
 *   bidding/void-creating widow burial, and a 12-card alpha-beta double-dummy endgame solver.
 *   Never reads hidden opponent hands on live states.
 */
object ShelemBotEngine {

    fun chooseBid(
        state: ShelemMatchState,
        seat: Int,
        random: Random = Random.Default,
    ): Int? {
        val player = state.playerAt(seat) ?: return null
        val bidding = state.bidding ?: return null
        if (state.phase != ShelemPhase.BIDDING || bidding.currentSeat != seat) return null
        val difficulty = player.difficulty
        val estimate = ShelemBotHeuristics.estimatedContractValue(player.hand, state.rules, difficulty)
        val current = bidding.highestBid

        val partnerCurrentlyHighest = when (state.rules.playerCount) {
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

        // In 4P, if partner already showed strength with a bid and opponents overbid,
        // Hard/Medium add partner-support credit to stay competitive for the contract!
        val partnerSupport = if (
            difficulty != ShelemDifficulty.EASY &&
            state.rules.playerCount == ShelemPlayerCount.FOUR &&
            !partnerCurrentlyHighest
        ) {
            val partnerBid = ShelemBotHeuristics.partnerSeats(state, seat)
                .mapNotNull { state.playerAt(it)?.bid }
                .maxOrNull() ?: 0
            if (partnerBid >= state.rules.minimumBid) {
                if (difficulty == ShelemDifficulty.HARD) 15 else 10
            } else {
                0
            }
        } else {
            0
        }

        val noise = when (difficulty) {
            ShelemDifficulty.EASY -> random.nextInt(-18, 19)
            ShelemDifficulty.MEDIUM -> random.nextInt(-5, 6)
            ShelemDifficulty.HARD -> 0
        }
        val freezeBoost = if (state.isSeatFrozen(seat)) 12 else 0
        val adjusted = (estimate + partnerSupport + noise + freezeBoost).coerceIn(0, state.rules.maxBid)

        // Never needlessly outbid a winning partner unless holding a powerhouse hand
        if (partnerCurrentlyHighest) {
            val overtakeMargin = if (difficulty == ShelemDifficulty.HARD) 35 else 25
            if (adjusted < current + overtakeMargin) return null
        }

        if (current == 0) {
            if (adjusted < state.rules.minimumBid) return null
            // Open conservatively (minimum or step above) on Hard/Medium instead of exposing full hand immediately
            val openingTarget = when (difficulty) {
                ShelemDifficulty.HARD -> (state.rules.minimumBid + ((adjusted - state.rules.minimumBid) / 3))
                    .coerceAtMost(adjusted)
                ShelemDifficulty.MEDIUM -> (state.rules.minimumBid + ((adjusted - state.rules.minimumBid) / 2))
                    .coerceAtMost(adjusted)
                ShelemDifficulty.EASY -> adjusted
            }
            val bid = (openingTarget / state.rules.bidStep) * state.rules.bidStep
            return bid.coerceIn(state.rules.minimumBid, state.rules.maxBid)
        }
        if (current >= state.rules.maxBid) return null
        val needed = current + state.rules.bidStep
        val baseRisk = when (difficulty) {
            ShelemDifficulty.EASY -> 18
            ShelemDifficulty.MEDIUM -> 8
            ShelemDifficulty.HARD -> 2
        }
        val risk = if (state.isSeatFrozen(seat)) (baseRisk - 4).coerceAtLeast(0) else baseRisk
        if (adjusted < needed + risk) return null
        // Step up by one increment on Hard/Medium rather than jumping recklessly to ceiling
        val desired = if (difficulty == ShelemDifficulty.EASY) {
            ((adjusted / state.rules.bidStep) * state.rules.bidStep).coerceAtLeast(needed)
        } else {
            needed
        }
        return desired.coerceAtMost(state.rules.maxBid).takeIf { it > current }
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

        if (bot?.difficulty == ShelemDifficulty.HARD && estimate >= state.rules.maxBid - 18) {
            return null
        }

        val previousHighest = state.bidding?.previousHighestBidderSeat
        val recommended = buildList {
            previousHighest?.takeIf { candidate -> eligible.any { it.seat == candidate } }?.let(::add)
            state.players
                .filter { it.seat in eligible.map { p -> p.seat } }
                .sortedByDescending { it.bid }
                .forEach { add(it.seat) }
        }.distinct().filter { candidate -> eligible.any { it.seat == candidate } }

        return when (bot?.difficulty ?: ShelemDifficulty.MEDIUM) {
            ShelemDifficulty.HARD -> recommended.maxByOrNull { candidate ->
                val bid = state.playerAt(candidate)?.bid ?: 0
                val prior = if (candidate == previousHighest) 18 else 0
                bid + prior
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
        val estimate = ShelemBotHeuristics.estimatedContractValue(player.hand, state.rules, player.difficulty)
        val contractBid = state.bidding?.highestBid ?: state.rules.minimumBid
        // Factor in how demanding the declarer's bid is
        val bidPressure = ((contractBid - state.rules.minimumBid) / 3).coerceAtLeast(0)
        val threshold = when (player.difficulty) {
            ShelemDifficulty.EASY -> 110
            ShelemDifficulty.MEDIUM -> 98 + bidPressure / 2
            ShelemDifficulty.HARD -> 92 + bidPressure / 2
        } - if (state.isSeatFrozen(seat)) 14 else 0
        val hesitation = when (player.difficulty) {
            ShelemDifficulty.EASY -> random.nextInt(-12, 13)
            ShelemDifficulty.MEDIUM -> random.nextInt(-4, 5)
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
            difficulty = declarer.difficulty,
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
            ShelemDifficulty.MEDIUM -> mediumCard(state, player, legal).id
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
        if (random.nextFloat() < 0.30f) return legal.random(random)
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, trick.plays)
        val partnerWinning = currentWinner?.let {
            ShelemBotHeuristics.isPartner(state, player.seat, it.seat)
        } == true
        if (partnerWinning) {
            return ShelemBotHeuristics.lowest(legal) ?: legal.first()
        }
        val winners = legal.filter { ShelemBotHeuristics.canWinTrick(state, player.seat, it, trick.plays) }
        if (winners.isNotEmpty() && trick.plays.any { it.card.points > 0 }) {
            return winners.minByOrNull { it.normalStrength } ?: winners.first()
        }
        val nonPoint = legal.filter { it.points == 0 }
        return (if (random.nextFloat() < 0.65f) nonPoint.ifEmpty { legal } else legal).random(random)
    }

    private fun mediumCard(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
    ): ShelemCard {
        val knowledge = ShelemBotKnowledge.fromState(state, player.seat)
        val trick = state.currentTrick
        if (trick == null || trick.plays.isEmpty()) {
            return chooseMediumLead(state, player, legal, knowledge)
        }
        val plays = trick.plays
        val currentWinner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = currentWinner?.let {
            ShelemBotHeuristics.isPartner(state, player.seat, it.seat)
        } == true
        val playedSeats = plays.map { it.seat }.toSet()
        val remainingOpponents = trick.participantSeats.filter {
            it != player.seat && it !in playedSeats && ShelemBotHeuristics.isOpponent(state, player.seat, it)
        }
        val lastToPlay = plays.size >= trick.participantSeats.size - 1
        val points = plays.sumOf { it.card.points }
        val leadSuit = trick.leadSuit
        val trumpsOut = knowledge.unseenCards.any { it.effectiveSuit(state.trumpSuit) == state.trumpSuit }

        if (partnerWinning && currentWinner != null) {
            val winnerIsBoss = ShelemBotHeuristics.isBossInSuit(
                card = currentWinner.card,
                unseenCards = knowledge.unseenCards,
                trumpSuit = state.trumpSuit,
            )
            val opponentKnownVoidInLead = leadSuit != null &&
                leadSuit != state.trumpSuit &&
                remainingOpponents.any { leadSuit in knowledge.voids[it].orEmpty() }
            val partnerSafelyWinning = lastToPlay ||
                remainingOpponents.isEmpty() ||
                (winnerIsBoss && (!opponentKnownVoidInLead || !trumpsOut || currentWinner.card.effectiveSuit(state.trumpSuit) == state.trumpSuit))

            val nonOvertaking = legal.filter {
                !ShelemBotHeuristics.canWinTrick(state, player.seat, it, plays)
            }
            if (partnerSafelyWinning) {
                // Partner has the trick locked! SMEAR 10s and 5s onto partner's winning trick!
                val smearPool = nonOvertaking.ifEmpty { legal }
                return ShelemBotHeuristics.bestPointSmear(smearPool, state.trumpSuit, player.hand)
                    ?: smearPool.first()
            }
            // Partner is winning weakly with opponents still behind: overtake with a boss card if trick has points
            val bossOvertake = legal.filter {
                !it.isSpecial &&
                    ShelemBotHeuristics.canWinTrick(state, player.seat, it, plays) &&
                    ShelemBotHeuristics.isBossInSuit(it, knowledge.unseenCards, state.trumpSuit)
            }.minByOrNull { ShelemBotHeuristics.cardStrength(state, it) }
            if (bossOvertake != null && (points >= 5 || currentWinner.card.normalStrength < 10)) {
                return bossOvertake
            }
            return ShelemBotHeuristics.smartNonPointDiscard(nonOvertaking.ifEmpty { legal }, state.trumpSuit, player.hand)
                ?: legal.first()
        }

        val winners = legal.filter { ShelemBotHeuristics.canWinTrick(state, player.seat, it, plays) }
            .sortedWith(
                compareBy<ShelemCard> { it.isSpecial }
                    .thenBy { ShelemBotHeuristics.cardStrength(state, it) }
                    .thenByDescending { it.points },
            )

        if (winners.isNotEmpty()) {
            // Last to play: win cheaply, or win with a 10/5 to bank extra points!
            if (lastToPlay) {
                val pointWinner = winners.firstOrNull { !it.isSpecial && (it.rank?.id == "10" || it.rank?.id == "5") }
                if (pointWinner != null) return pointWinner
                val nonSpecialWinner = winners.firstOrNull { !it.isSpecial }
                if (nonSpecialWinner != null) return nonSpecialWinner
                if (points >= 10 || player.hand.size <= 3) return winners.first()
            } else {
                // Mid-trick: win with a boss card (3rd hand high), or ruff a point trick cheaply!
                val bossWinner = winners.firstOrNull {
                    !it.isSpecial && ShelemBotHeuristics.isBossInSuit(it, knowledge.unseenCards, state.trumpSuit)
                }
                if (bossWinner != null) return bossWinner

                val voidInLead = leadSuit != null && player.hand.none { it.effectiveSuit(state.trumpSuit) == leadSuit }
                if (voidInLead) {
                    val trumpRuffs = winners.filter { !it.isSpecial && it.effectiveSuit(state.trumpSuit) == state.trumpSuit }
                    if (trumpRuffs.isNotEmpty() && (points >= 5 || (player.teamId == state.declaringTeam && remainingOpponents.size <= 1))) {
                        return trumpRuffs.first()
                    }
                    val specialRuff = winners.firstOrNull { it.isSpecial }
                    if (specialRuff != null && points >= 15) return specialRuff
                } else if (points >= 5) {
                    val nonSpecial = winners.firstOrNull { !it.isSpecial }
                    if (nonSpecial != null) return nonSpecial
                    // If Hokm is led with 10+ points on the table (e.g. declarer leads Ace of Hokm on Trick 1!),
                    // take it with a boss Joker/Barcode when defending or when no higher special remains unseen.
                    val specialWin = winners.firstOrNull { it.isSpecial }
                    if (specialWin != null && leadSuit == state.trumpSuit && points >= 10) {
                        val isTopUnseen = ShelemBotHeuristics.isBossInSuit(specialWin, knowledge.unseenCards, state.trumpSuit)
                        if (isTopUnseen || points >= 15) return specialWin
                    }
                }
            }
        }

        // Cannot safely win: guard 10s/5s/Aces/Specials and shed lowest non-point card (creating voids!)
        return ShelemBotHeuristics.smartNonPointDiscard(legal, state.trumpSuit, player.hand)
            ?: ShelemBotHeuristics.lowestNonPoint(legal)
            ?: legal.first()
    }

    private fun chooseMediumLead(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        knowledge: ShelemBotKnowledge,
    ): ShelemCard {
        if (state.firstLeadPending) {
            val declaredTrump = state.trumpSuit
            if (declaredTrump != null) {
                val regularHokm = legal.filter { !it.isSpecial && it.suit == declaredTrump }
                if (ShelemEngine.canPlaySpecialOnFirstMove(state, player.seat)) {
                    val specials = legal.filter { it.isSpecial }
                    val topSpecial = specials.maxByOrNull { it.specialStrength }
                    val higherSpecialOut = topSpecial != null && knowledge.unseenCards.any {
                        it.isSpecial && it.specialStrength > topSpecial.specialStrength
                    }
                    if (topSpecial != null && !higherSpecialOut) {
                        return topSpecial
                    }
                }
                return ShelemBotHeuristics.highest(regularHokm.ifEmpty { legal }) ?: legal.first()
            }
            val trump = ShelemBotHeuristics.bestTrumpSuit(player.hand)
            return ShelemBotHeuristics.highest(legal.filter { !it.isSpecial && it.suit == trump })
                ?: legal.filter { !it.isSpecial }.maxByOrNull { it.normalStrength }
                ?: legal.first()
        }

        val unseenTrumps = knowledge.unseenCards.count { it.effectiveSuit(state.trumpSuit) == state.trumpSuit }
        val ownTrumps = legal.filter { it.effectiveSuit(state.trumpSuit) == state.trumpSuit && !it.isSpecial }
        val ownSpecials = legal.filter { it.isSpecial }
        val declaring = player.teamId == state.declaringTeam

        // Lead boss Special to pull enemy trumps when declaring or opponents still have trumps
        if (ownSpecials.isNotEmpty() && (declaring || unseenTrumps > 0)) {
            val topSpecial = ownSpecials.maxByOrNull { it.specialStrength }
            if (topSpecial != null && ShelemBotHeuristics.isBossInSuit(topSpecial, knowledge.unseenCards, state.trumpSuit)) {
                if (unseenTrumps > 0 || player.hand.size <= 4) {
                    return topSpecial
                }
            }
        }

        // Declarer pulls remaining trumps with boss trump or non-point high trump
        if (declaring && unseenTrumps > 0 && ownTrumps.isNotEmpty()) {
            val bossTrump = ownTrumps.firstOrNull {
                ShelemBotHeuristics.isBossInSuit(it, knowledge.unseenCards, state.trumpSuit)
            }
            if (bossTrump != null) return bossTrump
            val nonPointTrumps = ownTrumps.filter { it.points == 0 }
            return ShelemBotHeuristics.highest(nonPointTrumps.ifEmpty { ownTrumps }) ?: ownTrumps.first()
        }

        val opponentVoidSuits = knowledge.voids
            .filterKeys { ShelemBotHeuristics.isOpponent(state, player.seat, it) }
            .flatMap { it.value }
            .toSet()

        // Cash TRUE boss side-suit cards (Ace, or promoted King/Queen/10!) ONLY when opponents aren't known void with trumps!
        val bossSideWinners = legal.filter { card ->
            !card.isSpecial &&
                card.effectiveSuit(state.trumpSuit) != state.trumpSuit &&
                ShelemBotHeuristics.isBossInSuit(card, knowledge.unseenCards, state.trumpSuit) &&
                (unseenTrumps == 0 || card.suit !in opponentVoidSuits)
        }.sortedByDescending { it.points * 3 + it.normalStrength }
        bossSideWinners.firstOrNull()?.let { return it }

        // Never lead an unprotected 10 or 5 into unseen higher cards!
        val safeLowLeads = legal.filter { card ->
            val effSuit = card.effectiveSuit(state.trumpSuit)
            !card.isSpecial &&
                card.points == 0 &&
                (declaring || effSuit != state.trumpSuit) &&
                (unseenTrumps == 0 || effSuit !in opponentVoidSuits)
        }
        if (safeLowLeads.isNotEmpty()) {
            // Prefer leading a short suit when defending (to find partner's ruff) or a clean low card
            return safeLowLeads.minWithOrNull(
                compareBy<ShelemCard> {
                    if (!declaring) player.hand.count { c -> !c.isSpecial && c.suit == it.suit } else 0
                }.thenBy { it.normalStrength },
            ) ?: safeLowLeads.first()
        }

        val nonPointAny = legal.filter { !it.isSpecial && it.points == 0 }
        return ShelemBotHeuristics.lowest(nonPointAny.ifEmpty { legal.filter { !it.isSpecial } }.ifEmpty { legal })
            ?: legal.first()
    }

    private fun hardCard(
        state: ShelemMatchState,
        player: ShelemPlayer,
        legal: List<ShelemCard>,
        random: Random,
    ): ShelemCard {
        val knowledge = ShelemBotKnowledge.fromState(state, player.seat)
        val botTeam = player.teamId
        val totalCards = state.players.sumOf { it.hand.size }
        val sampleCount = when {
            totalCards <= 12 -> 24
            legal.size >= 11 -> 18
            legal.size >= 7 -> 26
            else -> 36
        }
        val worlds = buildList {
            repeat(sampleCount) {
                knowledge.sampleWorld(state, random)?.let(::add)
            }
        }
        if (worlds.isEmpty()) {
            return mediumCard(state, player, legal)
        }

        // Exact alpha-beta double-dummy solve over each sampled world for the final 2–3 tricks.
        if (totalCards <= 12) {
            val votes = mutableMapOf<String, Int>()
            worlds.forEach { world ->
                ShelemBotSimulator.solveEndgame(
                    state = world,
                    seat = player.seat,
                    botTeam = botTeam,
                    maxCards = 12,
                )?.id?.let { id -> votes[id] = (votes[id] ?: 0) + 1 }
            }
            val elected = votes.maxByOrNull { it.value }?.key
            legal.firstOrNull { it.id == elected }?.let { return it }
        }

        var bestCard = legal.first()
        var bestScore = Int.MIN_VALUE
        val mediumSignal = legal.associateWith { card ->
            heuristicSignal(state, player, card, knowledge)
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
        knowledge: ShelemBotKnowledge,
    ): Int {
        val trick = state.currentTrick
        val isBoss = ShelemBotHeuristics.isBossInSuit(card, knowledge.unseenCards, state.trumpSuit)
        if (trick == null || trick.plays.isEmpty()) {
            var score = if (isBoss) 32 + card.points * 2 else -card.points * 3
            if (player.teamId == state.declaringTeam && card.effectiveSuit(state.trumpSuit) == state.trumpSuit) {
                score += 18
            }
            if (state.firstLeadPending && card.isSpecial && !ShelemEngine.canPlaySpecialOnFirstMove(state, player.seat)) {
                score -= 120
            }
            return score
        }
        val plays = trick.plays
        val winner = ShelemBotHeuristics.trickWinnerPlay(state, plays)
        val partnerWinning = winner?.let {
            ShelemBotHeuristics.isPartner(state, player.seat, it.seat)
        } == true
        val lastToPlay = plays.size >= trick.participantSeats.size - 1
        val canWin = ShelemBotHeuristics.canWinTrick(state, player.seat, card, plays)

        if (partnerWinning && winner != null) {
            val winnerBoss = ShelemBotHeuristics.isBossInSuit(winner.card, knowledge.unseenCards, state.trumpSuit)
            if (lastToPlay || winnerBoss) {
                var score = if (canWin) -35 else 15
                // Reward smearing 10s/5s onto partner's locked trick, preserve Aces/Specials
                if (!card.isSpecial && card.rank?.id == "10") score += 30
                else if (!card.isSpecial && card.rank?.id == "5") score += 16
                else if (card.isSpecial || card.rank?.id == "A") score -= 25
                return score
            }
        }

        var score = if (canWin) 28 else 0
        if (canWin && lastToPlay && (card.rank?.id == "10" || card.rank?.id == "5")) {
            score += card.points * 2
        } else if (!canWin) {
            score -= card.points * 4
        }
        if (card.isSpecial && plays.sumOf { it.card.points } < 10) {
            score -= 18
        }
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
