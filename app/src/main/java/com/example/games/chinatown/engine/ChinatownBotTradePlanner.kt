package com.example.games.chinatown.engine

import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.DiplomacyStance
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeOfferIntent
import com.example.games.chinatown.model.TradeStatus

/**
 * Asymmetric portfolio-based trade negotiation engine for Chinatown bots.
 * Generates win-win two-way swaps, multi-asset synergy bundles, strategic sales,
 * coalition deals against table leaders, and rational counter-offers.
 */
object ChinatownBotTradePlanner {

    private const val MAX_BOT_TO_BOT_DEALS_PER_YEAR = 2

    fun evaluateIncomingOffer(
        state: GameState,
        bot: PlayerState,
        offer: TradeOffer,
    ): PlayerAction {
        if (ChinatownBotDiplomacy.isPredatoryOffer(offer)) {
            return ChinatownBotTradeScoring.declineAction(bot.id, offer.offerId)
        }

        val difficulty = bot.botDifficultyEnum()
        val persona = bot.botPersonaEnum()
        val partner = state.playerById(offer.fromPlayerId)
            ?: return ChinatownBotTradeScoring.declineAction(bot.id, offer.offerId)
        val partnerModelDiff = if (difficulty == ChinatownBotDifficulty.HARD) {
            ChinatownBotDifficulty.HARD
        } else {
            ChinatownBotDifficulty.MEDIUM
        }

        val botGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state = state,
            player = bot,
            incomingCash = offer.offeredCash,
            incomingLots = offer.offeredLots,
            incomingShops = offer.offeredShops,
            outgoingCash = offer.requestedCash,
            outgoingLots = offer.requestedLots,
            outgoingShops = offer.requestedShops,
            difficulty = difficulty,
        )
        val partnerGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state = state,
            player = partner,
            incomingCash = offer.requestedCash,
            incomingLots = offer.requestedLots,
            incomingShops = offer.requestedShops,
            outgoingCash = offer.offeredCash,
            outgoingLots = offer.offeredLots,
            outgoingShops = offer.offeredShops,
            difficulty = partnerModelDiff,
        )

        val leaderInfo = ChinatownBotDiplomacy.computeTableLeader(state)
        val isPartnerLeader = leaderInfo.leaderId == partner.id
        val stance = ChinatownBotDiplomacy.resolveStance(state, bot, partner.id)
        val floor = ChinatownBotDiplomacy.acceptanceFloorForIncomingOffer(
            difficulty = difficulty,
            persona = persona,
            stance = stance,
            isPartnerLeader = isPartnerLeader,
            partnerGain = partnerGain,
            totalSurplus = botGain + partnerGain,
        )

        if (botGain >= floor) {
            return PlayerAction(
                actionId = "bot_acc_${ChinatownBotTradeScoring.shortUuid()}",
                senderId = bot.id,
                actionType = ActionTypes.RESPOND_TRADE,
                tradeOfferId = offer.offerId,
                acceptTrade = true,
            )
        }

        val countersSent = state.tradeOffers.count {
            it.createdYear == state.year &&
                it.fromPlayerId == bot.id &&
                it.toPlayerId == partner.id &&
                it.counteringOfferId != null
        }
        val activePendingBetweenPair = state.tradeOffers.any {
            it.status == TradeStatus.PENDING.name &&
                it.fromPlayerId == bot.id &&
                it.toPlayerId == partner.id
        }
        val nearMissThreshold = when (difficulty) {
            ChinatownBotDifficulty.EASY -> -25_000
            ChinatownBotDifficulty.MEDIUM -> -60_000
            ChinatownBotDifficulty.HARD -> -90_000
        }

        if (!activePendingBetweenPair &&
            countersSent < difficulty.maxCountersPerPartnerPerYear &&
            (botGain >= nearMissThreshold || (offer.offeredLots.isEmpty() && offer.offeredShops.isEmpty()))
        ) {
            val counter = buildBestCounterOffer(
                state = state,
                bot = bot,
                partner = partner,
                incoming = offer,
                difficulty = difficulty,
                stance = stance,
                isPartnerLeader = isPartnerLeader,
            )
            if (counter != null) {
                return PlayerAction(
                    actionId = "bot_ctr_prop_${ChinatownBotTradeScoring.shortUuid()}",
                    senderId = bot.id,
                    actionType = ActionTypes.PROPOSE_TRADE,
                    tradeOffer = counter,
                )
            }
        }

        return ChinatownBotTradeScoring.declineAction(bot.id, offer.offerId)
    }

    fun buildSmartProposal(state: GameState, bot: PlayerState): TradeOffer? {
        val difficulty = bot.botDifficultyEnum()
        val persona = bot.botPersonaEnum()
        val proposalsThisYear = state.tradeOffers.count {
            it.createdYear == state.year && it.fromPlayerId == bot.id && it.counteringOfferId == null
        }
        if (proposalsThisYear >= difficulty.maxProposalsPerYear) return null

        val leaderInfo = ChinatownBotDiplomacy.computeTableLeader(state)
        val isBotLeader = leaderInfo.leaderId == bot.id
        val botToBotClosedThisYear = state.tradeOffers.count { offer ->
            offer.createdYear == state.year &&
                offer.status == TradeStatus.ACCEPTED.name &&
                (offer.fromPlayerId == bot.id || offer.toPlayerId == bot.id) &&
                state.playerById(offer.fromPlayerId)?.isBot == true &&
                state.playerById(offer.toPlayerId)?.isBot == true
        }

        val candidates = state.players.filter { partner ->
            if (partner.id == bot.id || partner.doneTrading) return@filter false
            if (partner.isBot && botToBotClosedThisYear >= MAX_BOT_TO_BOT_DEALS_PER_YEAR) return@filter false
            val pairPending = state.tradeOffers.any {
                it.status == TradeStatus.PENDING.name &&
                    ((it.fromPlayerId == bot.id && it.toPlayerId == partner.id) ||
                        (it.fromPlayerId == partner.id && it.toPlayerId == bot.id))
            }
            if (pairPending) return@filter false
            val sentToPartner = state.tradeOffers.count {
                it.createdYear == state.year &&
                    it.fromPlayerId == bot.id &&
                    it.toPlayerId == partner.id
            }
            sentToPartner < difficulty.maxProposalsPerPartnerPerYear
        }
        if (candidates.isEmpty()) return null

        val partnerModelDiff = if (difficulty == ChinatownBotDifficulty.HARD) {
            ChinatownBotDifficulty.HARD
        } else {
            ChinatownBotDifficulty.MEDIUM
        }

        val botPlan = ChinatownBotValuation.analyzePlayerStrategy(state, bot)
        val myVacantLots = ChinatownEngine.ownedLotsForPlayer(state, bot.id)
            .filter { it.businessType == null }
            .map { it.lotId }

        val allScored = mutableListOf<ScoredDeal>()
        for (partner in candidates) {
            val isPartnerLeader = leaderInfo.leaderId == partner.id
            val isCoalition = leaderInfo.leaderId != null && !isBotLeader && !isPartnerLeader
            val stance = ChinatownBotDiplomacy.resolveStance(state, bot, partner.id)
            val targetShare = ChinatownBotDiplomacy.targetBotSurplusShare(
                difficulty = difficulty,
                persona = persona,
                stance = stance,
                isPartnerLeader = isPartnerLeader,
                isCoalition = isCoalition,
            )
            val ctx = DealScoringContext(
                bot = bot,
                partner = partner,
                difficulty = difficulty,
                persona = persona,
                partnerModelDiff = partnerModelDiff,
                stance = stance,
                targetShare = targetShare,
                isPartnerLeader = isPartnerLeader,
                isCoalition = isCoalition,
                rejectedAssetSigs = ChinatownBotTradeScoring.rejectedAssetSignatures(state, bot.id, partner.id),
                triedExactSigs = ChinatownBotTradeScoring.exactSignaturesSent(state, bot.id, partner.id),
            )

            allScored += generatePartnerCandidates(state, ctx, botPlan, myVacantLots)
        }

        return allScored.maxByOrNull { it.score }?.offer
    }

    private fun generatePartnerCandidates(
        state: GameState,
        ctx: DealScoringContext,
        botPlan: PlayerStrategyPlan,
        myVacantLots: List<Int>,
    ): List<ScoredDeal> {
        val partnerVacantLots = ChinatownEngine.ownedLotsForPlayer(state, ctx.partner.id)
            .filter { it.businessType == null }
            .map { it.lotId }

        val wantedLots = partnerVacantLots.mapNotNull { lotId ->
            val dBot = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.bot, 0, listOf(lotId), emptyList(), 0, emptyList(), emptyList(), ctx.difficulty,
            )
            if (dBot > 2_000) lotId to dBot else null
        }.sortedByDescending { it.second }.take(4)

        val wantedShops = ctx.partner.shopHand.distinct().mapNotNull { shop ->
            val dBot = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.bot, 0, emptyList(), listOf(shop), 0, emptyList(), emptyList(), ctx.difficulty,
            )
            if (dBot > 2_000) shop to dBot else null
        }.sortedByDescending { it.second }.take(4)

        val botLotsForPartner = myVacantLots.mapNotNull { lotId ->
            val pGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.partner, 0, listOf(lotId), emptyList(), 0, emptyList(), emptyList(), ctx.partnerModelDiff,
            )
            val bLoss = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.bot, 0, emptyList(), emptyList(), 0, listOf(lotId), emptyList(), ctx.difficulty,
            )
            val net = pGain + bLoss
            if (pGain > 5_000 && net > -8_000) lotId to net else null
        }.sortedByDescending { it.second }.take(4)

        val botShopsForPartner = ctx.bot.shopHand.distinct().mapNotNull { shop ->
            val pGain = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.partner, 0, emptyList(), listOf(shop), 0, emptyList(), emptyList(), ctx.partnerModelDiff,
            )
            val bLoss = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                state, ctx.bot, 0, emptyList(), emptyList(), 0, emptyList(), listOf(shop), ctx.difficulty,
            )
            val net = pGain + bLoss
            if (pGain > 4_000 && net > -6_000) shop to net else null
        }.sortedByDescending { it.second }.take(4)

        val results = mutableListOf<ScoredDeal>()
        fun addDeal(
            offLots: List<Int>,
            offShops: List<String>,
            reqLots: List<Int>,
            reqShops: List<String>,
            intent: TradeOfferIntent,
            synergyBonus: Int = 0,
        ) {
            ChinatownBotTradeScoring.scoreCandidateProposal(
                state, ctx, offLots, offShops, reqLots, reqShops, intent, synergyBonus,
            )?.let { results += it }
        }

        // 1. Two-way Lot <-> Lot Swaps
        for ((reqLot, _) in wantedLots.take(3)) {
            for ((offLot, _) in botLotsForPartner.take(3)) {
                addDeal(listOf(offLot), emptyList(), listOf(reqLot), emptyList(), TradeOfferIntent.WIN_WIN_SWAP)
            }
        }
        // 2. Two-way Shop <-> Shop Swaps
        for ((reqShop, _) in wantedShops.take(3)) {
            for ((offShop, _) in botShopsForPartner.take(3)) {
                if (reqShop != offShop) {
                    addDeal(emptyList(), listOf(offShop), emptyList(), listOf(reqShop), TradeOfferIntent.WIN_WIN_SWAP)
                }
            }
        }
        // 3. Cross-Asset Lot <-> Shop Swaps
        for ((reqLot, _) in wantedLots.take(3)) {
            for ((offShop, _) in botShopsForPartner.take(3)) {
                addDeal(emptyList(), listOf(offShop), listOf(reqLot), emptyList(), TradeOfferIntent.WIN_WIN_SWAP)
            }
        }
        for ((reqShop, _) in wantedShops.take(3)) {
            for ((offLot, _) in botLotsForPartner.take(3)) {
                addDeal(listOf(offLot), emptyList(), emptyList(), listOf(reqShop), TradeOfferIntent.WIN_WIN_SWAP)
            }
        }
        // 4. Complicated Multi-Asset Bundles (Medium & Hard)
        if (ctx.difficulty.enableComplexBundles) {
            if (wantedLots.isNotEmpty() && wantedShops.isNotEmpty()) {
                val reqLot = wantedLots.first().first
                val reqShop = wantedShops.first().first
                when {
                    botLotsForPartner.isNotEmpty() && botShopsForPartner.isNotEmpty() -> addDeal(
                        listOf(botLotsForPartner.first().first),
                        listOf(botShopsForPartner.first().first),
                        listOf(reqLot),
                        listOf(reqShop),
                        TradeOfferIntent.COMPLEX_BUNDLE,
                        11_000,
                    )
                    botLotsForPartner.size >= 2 -> addDeal(
                        botLotsForPartner.take(2).map { it.first },
                        emptyList(),
                        listOf(reqLot),
                        listOf(reqShop),
                        TradeOfferIntent.COMPLEX_BUNDLE,
                        9_500,
                    )
                    botLotsForPartner.isNotEmpty() -> addDeal(
                        listOf(botLotsForPartner.first().first),
                        emptyList(),
                        listOf(reqLot),
                        listOf(reqShop),
                        TradeOfferIntent.COMPLEX_BUNDLE,
                        9_000,
                    )
                }
            }
            if (wantedLots.size >= 2 && botLotsForPartner.isNotEmpty()) {
                addDeal(
                    listOf(botLotsForPartner.first().first),
                    emptyList(),
                    wantedLots.take(2).map { it.first },
                    emptyList(),
                    TradeOfferIntent.COMPLEX_BUNDLE,
                    8_000,
                )
            }
            if (wantedLots.isNotEmpty() && botLotsForPartner.size >= 2) {
                addDeal(
                    botLotsForPartner.take(2).map { it.first },
                    emptyList(),
                    listOf(wantedLots.first().first),
                    emptyList(),
                    TradeOfferIntent.COMPLEX_BUNDLE,
                    8_000,
                )
            }
        }
        // 5. Proactive Strategic Sales (sell key piece partner desperately needs)
        if (ctx.difficulty != ChinatownBotDifficulty.EASY) {
            botLotsForPartner.take(2).forEach { (offLot, net) ->
                if (net >= 12_000 || offLot in botPlan.expendableLotIds) {
                    addDeal(listOf(offLot), emptyList(), emptyList(), emptyList(), TradeOfferIntent.STRATEGIC_SALE)
                }
            }
            botShopsForPartner.take(2).forEach { (offShop, net) ->
                if (net >= 10_000 || offShop in botPlan.expendableShops) {
                    addDeal(emptyList(), listOf(offShop), emptyList(), emptyList(), TradeOfferIntent.STRATEGIC_SALE)
                }
            }
        }
        // 6. Smart Cash Buyouts
        wantedLots.take(2).forEach { (reqLot, _) ->
            addDeal(emptyList(), emptyList(), listOf(reqLot), emptyList(), TradeOfferIntent.CASH_BUYOUT)
        }
        wantedShops.take(2).forEach { (reqShop, _) ->
            addDeal(emptyList(), emptyList(), emptyList(), listOf(reqShop), TradeOfferIntent.CASH_BUYOUT)
        }
        return results
    }

    private fun buildBestCounterOffer(
        state: GameState,
        bot: PlayerState,
        partner: PlayerState,
        incoming: TradeOffer,
        difficulty: ChinatownBotDifficulty,
        stance: DiplomacyStance,
        isPartnerLeader: Boolean,
    ): TradeOffer? {
        val partnerModelDiff = if (difficulty == ChinatownBotDifficulty.HARD) {
            ChinatownBotDifficulty.HARD
        } else {
            ChinatownBotDifficulty.MEDIUM
        }
        val targetShare = ChinatownBotDiplomacy.targetBotSurplusShare(
            difficulty = difficulty,
            persona = bot.botPersonaEnum(),
            stance = stance,
            isPartnerLeader = isPartnerLeader,
            isCoalition = false,
        )

        val baseOffLots = incoming.requestedLots
        val baseOffShops = incoming.requestedShops
        val baseReqLots = incoming.offeredLots
        val baseReqShops = incoming.offeredShops
        val counterCandidates = mutableListOf<Pair<TradeOffer, Int>>()

        fun considerCounter(
            offLots: List<Int>,
            offShops: List<String>,
            reqLots: List<Int>,
            reqShops: List<String>,
        ) {
            val balanced = ChinatownBotTradeScoring.balanceCashForTargetSplit(
                state, bot, partner, offLots, offShops, reqLots, reqShops,
                targetShare, difficulty, partnerModelDiff,
            ) ?: return

            val candidate = TradeOffer(
                offerId = "bot_ctr_${ChinatownBotTradeScoring.shortUuid()}",
                fromPlayerId = bot.id,
                toPlayerId = partner.id,
                offeredCash = balanced.offeredCash,
                offeredLots = offLots.sorted(),
                offeredShops = offShops.sorted(),
                requestedCash = balanced.requestedCash,
                requestedLots = reqLots.sorted(),
                requestedShops = reqShops.sorted(),
                status = TradeStatus.PENDING.name,
                createdYear = state.year,
                offerIntent = TradeOfferIntent.FAIR_COUNTER.name,
                counteringOfferId = incoming.offerId,
            )
            val sameTerms = candidate.offeredCash == incoming.requestedCash &&
                candidate.requestedCash == incoming.offeredCash &&
                candidate.offeredLots == incoming.requestedLots.sorted() &&
                candidate.requestedLots == incoming.offeredLots.sorted() &&
                candidate.offeredShops == incoming.requestedShops.sorted() &&
                candidate.requestedShops == incoming.offeredShops.sorted()
            if (!sameTerms && balanced.botGain >= 4_000 && balanced.partnerGain > 0) {
                counterCandidates += candidate to balanced.botGain
            }
        }

        considerCounter(baseOffLots, baseOffShops, baseReqLots, baseReqShops)

        if (difficulty != ChinatownBotDifficulty.EASY) {
            val extraLot = ChinatownEngine.ownedLotsForPlayer(state, partner.id)
                .filter { it.businessType == null && it.lotId !in baseReqLots }
                .maxByOrNull { lot ->
                    ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                        state, bot, 0, listOf(lot.lotId), emptyList(), 0, emptyList(), emptyList(), difficulty,
                    )
                }?.lotId
            if (extraLot != null) {
                considerCounter(baseOffLots, baseOffShops, baseReqLots + extraLot, baseReqShops)
            }

            val availableExtraShops = partner.shopHand.toMutableList().apply {
                baseReqShops.forEach { remove(it) }
            }.distinct()
            val extraShop = availableExtraShops.maxByOrNull { shop ->
                ChinatownBotValuation.evaluateBundleDeltaForPlayer(
                    state, bot, 0, emptyList(), listOf(shop), 0, emptyList(), emptyList(), difficulty,
                )
            }
            if (extraShop != null) {
                considerCounter(baseOffLots, baseOffShops, baseReqLots, baseReqShops + extraShop)
            }
        }

        return counterCandidates.maxByOrNull { it.second }?.first
    }
}
