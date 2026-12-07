package com.example.games.chinatown.engine

import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.ChinatownBotPersona
import com.example.games.chinatown.model.DiplomacyStance
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeOfferIntent
import com.example.games.chinatown.model.TradeStatus
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Result of scoring a candidate trade deal across both counterparties' portfolios.
 */
data class ScoredDeal(
    val offer: TradeOffer,
    val botGain: Int,
    val partnerGain: Int,
    val score: Double,
    val intent: TradeOfferIntent,
)

internal data class CashBalancedResult(
    val offeredCash: Int,
    val requestedCash: Int,
    val botGain: Int,
    val partnerGain: Int,
)

internal data class DealScoringContext(
    val bot: PlayerState,
    val partner: PlayerState,
    val difficulty: ChinatownBotDifficulty,
    val persona: ChinatownBotPersona,
    val partnerModelDiff: ChinatownBotDifficulty,
    val stance: DiplomacyStance,
    val targetShare: Double,
    val isPartnerLeader: Boolean,
    val isCoalition: Boolean,
    val rejectedAssetSigs: Set<String>,
    val triedExactSigs: Set<String>,
)

/**
 * Cash-balancing, multi-dimensional scoring, and deduplication helpers for [ChinatownBotTradePlanner].
 */
internal object ChinatownBotTradeScoring {

    fun scoreCandidateProposal(
        state: GameState,
        ctx: DealScoringContext,
        offLots: List<Int>,
        offShops: List<String>,
        reqLots: List<Int>,
        reqShops: List<String>,
        preferredIntent: TradeOfferIntent,
        bundleSynergyBonus: Int = 0,
    ): ScoredDeal? {
        val assetSig = assetSignature(offLots, offShops, reqLots, reqShops)
        if (assetSig in ctx.rejectedAssetSigs) return null

        val balanced = balanceCashForTargetSplit(
            state = state,
            bot = ctx.bot,
            partner = ctx.partner,
            offeredLots = offLots,
            offeredShops = offShops,
            requestedLots = reqLots,
            requestedShops = reqShops,
            targetShare = ctx.targetShare,
            difficulty = ctx.difficulty,
            partnerModelDiff = ctx.partnerModelDiff,
        ) ?: return null

        val offer = TradeOffer(
            offerId = "bot_deal_${shortUuid()}",
            fromPlayerId = ctx.bot.id,
            toPlayerId = ctx.partner.id,
            offeredCash = balanced.offeredCash,
            offeredLots = offLots.sorted(),
            offeredShops = offShops.sorted(),
            requestedCash = balanced.requestedCash,
            requestedLots = reqLots.sorted(),
            requestedShops = reqShops.sorted(),
            status = TradeStatus.PENDING.name,
            createdYear = state.year,
            offerIntent = preferredIntent.name,
        )
        if (exactSignature(offer) in ctx.triedExactSigs) return null

        val finalIntent = resolveProposalIntent(
            preferredIntent = preferredIntent,
            isPartnerLeader = ctx.isPartnerLeader,
            isCoalition = ctx.isCoalition,
            partnerGain = balanced.partnerGain,
            completesChain = completesAnyChainForPlayer(state, ctx.bot.id, reqLots, reqShops),
        )
        val scoredOffer = offer.copy(offerIntent = finalIntent.name)

        val twoWayBonus = if ((offLots.isNotEmpty() || offShops.isNotEmpty()) &&
            (reqLots.isNotEmpty() || reqShops.isNotEmpty())
        ) {
            (if (ctx.difficulty == ChinatownBotDifficulty.EASY) 3_000.0 else 12_500.0) * ctx.persona.winWinBonusWeight
        } else {
            0.0
        }
        val stanceScore = when (ctx.stance) {
            DiplomacyStance.ALLY -> 6_500.0
            DiplomacyStance.FRIENDLY -> 3_000.0
            DiplomacyStance.NEUTRAL -> 0.0
            DiplomacyStance.WARY -> -2_500.0
            DiplomacyStance.RIVAL -> -5_000.0
        } * ctx.persona.diplomacyMultiplier
        val coalitionBonus = if (ctx.isCoalition && balanced.partnerGain >= 12_000) 4_500.0 else 0.0
        val leaderPenalty = if (ctx.isPartnerLeader && balanced.partnerGain > balanced.botGain) {
            (balanced.partnerGain - balanced.botGain) * 0.45
        } else {
            0.0
        }
        val preferHuman = if (!ctx.partner.isBot) 1_500.0 else 0.0

        val score = balanced.botGain +
            (balanced.partnerGain.coerceAtMost(balanced.botGain) * 0.20) +
            twoWayBonus +
            bundleSynergyBonus +
            stanceScore +
            coalitionBonus +
            preferHuman -
            leaderPenalty

        val minGainRequired = if (ctx.difficulty == ChinatownBotDifficulty.EASY) 2_000 else 5_000
        return if (balanced.botGain >= minGainRequired && balanced.partnerGain > 0) {
            ScoredDeal(scoredOffer, balanced.botGain, balanced.partnerGain, score, finalIntent)
        } else {
            null
        }
    }

    fun balanceCashForTargetSplit(
        state: GameState,
        bot: PlayerState,
        partner: PlayerState,
        offeredLots: List<Int>,
        offeredShops: List<String>,
        requestedLots: List<Int>,
        requestedShops: List<String>,
        targetShare: Double,
        difficulty: ChinatownBotDifficulty,
        partnerModelDiff: ChinatownBotDifficulty,
    ): CashBalancedResult? {
        val baseBotDelta = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state, bot, 0, requestedLots, requestedShops, 0, offeredLots, offeredShops, difficulty,
        )
        val basePartnerDelta = ChinatownBotValuation.evaluateBundleDeltaForPlayer(
            state, partner, 0, offeredLots, offeredShops, 0, requestedLots, requestedShops, partnerModelDiff,
        )
        val totalSurplus = baseBotDelta + basePartnerDelta
        if (totalSurplus <= 2_000) return null

        val desiredBotGain = (totalSurplus * targetShare).roundToInt()
        val transfer = roundToTenK(desiredBotGain - baseBotDelta)

        fun evaluateAt(cashToBot: Int): CashBalancedResult? {
            val reqCash = cashToBot.coerceAtLeast(0)
            val offCash = (-cashToBot).coerceAtLeast(0)
            if (reqCash > partner.cash || offCash > bot.cash) return null
            if (reqCash == 0 && offCash == 0 &&
                offeredLots.isEmpty() && offeredShops.isEmpty() &&
                requestedLots.isEmpty() && requestedShops.isEmpty()
            ) {
                return null
            }
            return CashBalancedResult(
                offeredCash = offCash,
                requestedCash = reqCash,
                botGain = baseBotDelta + reqCash - offCash,
                partnerGain = basePartnerDelta + offCash - reqCash,
            )
        }

        val candidates = listOfNotNull(
            evaluateAt(transfer),
            evaluateAt(transfer - 10_000),
            evaluateAt(transfer + 10_000),
        )
        return candidates
            .filter { it.botGain > 0 && it.partnerGain > 0 }
            .minByOrNull { abs(it.botGain - desiredBotGain) }
    }

    fun completesAnyChainForPlayer(
        state: GameState,
        playerId: String,
        gainedLots: List<Int>,
        gainedShops: List<String>,
    ): Boolean {
        val player = state.playerById(playerId) ?: return false
        val beforeComplete = ChinatownEngine.computeAllBusinessChains(state.boardLots)
            .count { it.ownerId == playerId && it.complete }
        val postBoard = state.boardLots.toMutableMap()
        gainedLots.forEach { lotId ->
            val current = postBoard[lotId.toString()] ?: return@forEach
            postBoard[lotId.toString()] = current.copy(ownerId = playerId)
        }
        val (_, chainsAfter) = ChinatownBotValuation.simulateBestBuildChains(
            boardLots = postBoard,
            playerId = playerId,
            shopHand = player.shopHand + gainedShops,
        )
        return chainsAfter.count { it.complete } > beforeComplete
    }

    fun resolveProposalIntent(
        preferredIntent: TradeOfferIntent,
        isPartnerLeader: Boolean,
        isCoalition: Boolean,
        partnerGain: Int,
        completesChain: Boolean,
    ): TradeOfferIntent = when {
        preferredIntent == TradeOfferIntent.COMPLEX_BUNDLE -> TradeOfferIntent.COMPLEX_BUNDLE
        completesChain && preferredIntent == TradeOfferIntent.CASH_BUYOUT -> TradeOfferIntent.MONOPOLY_PUSH
        isPartnerLeader && preferredIntent == TradeOfferIntent.STRATEGIC_SALE -> TradeOfferIntent.LEADER_TAX
        isCoalition && partnerGain >= 15_000 && preferredIntent == TradeOfferIntent.WIN_WIN_SWAP -> TradeOfferIntent.ALLIANCE_DEAL
        completesChain -> TradeOfferIntent.MONOPOLY_PUSH
        else -> preferredIntent
    }

    fun rejectedAssetSignatures(state: GameState, botId: String, partnerId: String): Set<String> {
        return state.tradeOffers.filter { offer ->
            offer.createdYear == state.year &&
                offer.fromPlayerId == botId &&
                offer.toPlayerId == partnerId &&
                offer.status == TradeStatus.DECLINED.name
        }.map { assetSignature(it.offeredLots, it.offeredShops, it.requestedLots, it.requestedShops) }.toSet()
    }

    fun exactSignaturesSent(state: GameState, botId: String, partnerId: String): Set<String> {
        return state.tradeOffers.filter { offer ->
            offer.createdYear == state.year &&
                offer.fromPlayerId == botId &&
                offer.toPlayerId == partnerId
        }.map(::exactSignature).toSet()
    }

    fun assetSignature(
        offLots: List<Int>,
        offShops: List<String>,
        reqLots: List<Int>,
        reqShops: List<String>,
    ): String = "${offLots.sorted()}|${offShops.sorted()}|${reqLots.sorted()}|${reqShops.sorted()}"

    fun exactSignature(offer: TradeOffer): String =
        "${assetSignature(offer.offeredLots, offer.offeredShops, offer.requestedLots, offer.requestedShops)}|${offer.offeredCash}|${offer.requestedCash}"

    fun declineAction(botId: String, offerId: String): PlayerAction = PlayerAction(
        actionId = "bot_dec_${shortUuid()}",
        senderId = botId,
        actionType = ActionTypes.RESPOND_TRADE,
        tradeOfferId = offerId,
        acceptTrade = false,
    )

    fun roundToTenK(amount: Int): Int {
        val sign = if (amount < 0) -1 else 1
        return sign * (((abs(amount) + 5_000) / 10_000) * 10_000)
    }

    fun shortUuid(): String = UUID.randomUUID().toString().take(8)
}
