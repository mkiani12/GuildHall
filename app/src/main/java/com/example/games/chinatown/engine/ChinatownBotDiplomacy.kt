package com.example.games.chinatown.engine

import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.ChinatownBotPersona
import com.example.games.chinatown.model.DiplomacyStance
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Projected standings snapshot used by Chinatown bots for table-wide diplomacy and leader tax.
 */
data class TableLeaderInfo(
    val leaderId: String?,
    val leadMargin: Int,
    val projectedWealthByPlayer: Map<String, Int>,
)

/**
 * Computes bilateral trust, diplomacy stances, runaway-leader tax, and coalition incentives.
 */
object ChinatownBotDiplomacy {

    /**
     * Returns true when [offer] asks for opponent assets/cash while offering zero compensation,
     * or asks for multiple assets for trivial cash (< $10k) and zero items.
     */
    fun isPredatoryOffer(offer: TradeOffer): Boolean {
        val requestsAnything = offer.requestedLots.isNotEmpty() ||
            offer.requestedShops.isNotEmpty() ||
            offer.requestedCash > 0
        if (!requestsAnything) return false

        val givesZero = offer.offeredCash <= 0 &&
            offer.offeredLots.isEmpty() &&
            offer.offeredShops.isEmpty()
        if (givesZero) return true

        val requestedAssetCount = offer.requestedLots.size + offer.requestedShops.size
        return requestedAssetCount >= 2 &&
            offer.offeredLots.isEmpty() &&
            offer.offeredShops.isEmpty() &&
            offer.offeredCash < 10_000
    }

    /**
     * Projects each player's end-of-game wealth and identifies a runaway table leader from Year 2 onward.
     */
    fun computeTableLeader(state: GameState): TableLeaderInfo {
        val yearsRemaining = (ChinatownEngine.TOTAL_YEARS - state.year + 1).coerceIn(1, 6)
        val wealthMap = state.players.associate { player ->
            val annual = ChinatownEngine.projectedIncomeForPlayer(state, player.id)
            player.id to (player.cash + annual * yearsRemaining)
        }
        val ranked = wealthMap.entries.sortedByDescending { it.value }
        val first = ranked.getOrNull(0)
        val second = ranked.getOrNull(1)
        val margin = if (first != null && second != null) first.value - second.value else 0
        val leaderId = if (state.year >= 2 && first != null && margin >= 25_000) {
            first.key
        } else {
            null
        }
        return TableLeaderInfo(
            leaderId = leaderId,
            leadMargin = margin,
            projectedWealthByPlayer = wealthMap,
        )
    }

    /**
     * Computes [bot]'s live trust in [partnerId], combining stored match trust with immediate
     * penalties for declined predatory offers proposed by [partnerId] in the current year.
     */
    fun effectiveTrust(state: GameState, bot: PlayerState, partnerId: String): Int {
        val persona = bot.botPersonaEnum()
        val stored = bot.diplomacyTrust[partnerId] ?: persona.initialTrust
        val predatoryPenalty = state.tradeOffers.count { offer ->
            offer.createdYear == state.year &&
                offer.fromPlayerId == partnerId &&
                offer.toPlayerId == bot.id &&
                offer.status == TradeStatus.DECLINED.name &&
                isPredatoryOffer(offer)
        } * 10
        return (stored - predatoryPenalty).coerceIn(-100, 100)
    }

    /**
     * Resolves the current diplomatic stance between [bot] and [partnerId].
     */
    fun resolveStance(state: GameState, bot: PlayerState, partnerId: String): DiplomacyStance {
        val trust = effectiveTrust(state, bot, partnerId)
        val leaderInfo = computeTableLeader(state)
        val isRunawayLeader = leaderInfo.leaderId == partnerId &&
            partnerId != bot.id &&
            leaderInfo.leadMargin >= 40_000
        return DiplomacyStance.fromTrust(trust, isRunawayLeader)
    }

    /**
     * Target fraction of total mutual trade surplus the bot aims to capture in proposals and counters.
     */
    fun targetBotSurplusShare(
        difficulty: ChinatownBotDifficulty,
        persona: ChinatownBotPersona,
        stance: DiplomacyStance,
        isPartnerLeader: Boolean,
        isCoalition: Boolean,
    ): Double {
        val stanceAdj = when (stance) {
            DiplomacyStance.ALLY -> -0.07
            DiplomacyStance.FRIENDLY -> -0.03
            DiplomacyStance.NEUTRAL -> 0.0
            DiplomacyStance.WARY -> 0.06
            DiplomacyStance.RIVAL -> 0.12
        } * persona.diplomacyMultiplier

        val leaderTax = if (isPartnerLeader) difficulty.leaderTaxRate else 0.0
        val coalitionRelief = if (isCoalition && !isPartnerLeader) -0.04 else 0.0
        return (difficulty.baseSurplusShare + persona.surplusBias + stanceAdj + leaderTax + coalitionRelief)
            .coerceIn(0.30, 0.78)
    }

    /**
     * Minimum marginal NPV gain [botGain] required for [bot] to accept an incoming offer outright.
     */
    fun acceptanceFloorForIncomingOffer(
        difficulty: ChinatownBotDifficulty,
        persona: ChinatownBotPersona,
        stance: DiplomacyStance,
        isPartnerLeader: Boolean,
        partnerGain: Int,
        totalSurplus: Int,
    ): Int {
        if (difficulty == ChinatownBotDifficulty.EASY) {
            return if (partnerGain > 60_000) 0 else -10_000
        }

        val share = targetBotSurplusShare(
            difficulty = difficulty,
            persona = persona,
            stance = stance,
            isPartnerLeader = isPartnerLeader,
            isCoalition = false,
        )

        val stanceOffset = when (stance) {
            DiplomacyStance.ALLY -> -5_000
            DiplomacyStance.FRIENDLY -> -2_500
            DiplomacyStance.NEUTRAL -> 0
            DiplomacyStance.WARY -> 4_000
            DiplomacyStance.RIVAL -> 8_000
        }

        if (difficulty == ChinatownBotDifficulty.MEDIUM) {
            val proportionalFloor = max(0, (totalSurplus * 0.28).roundToInt())
            val leaderExtra = if (isPartnerLeader && partnerGain >= 40_000) {
                (partnerGain * difficulty.leaderTaxRate).roundToInt()
            } else {
                0
            }
            return max(-2_000, proportionalFloor + stanceOffset + leaderExtra)
        }

        // HARD difficulty: guards against asymmetric giveaways and taxes runaway leaders heavily
        val proportionalFloor = max(5_000, (totalSurplus * share * 0.80).roundToInt())
        val leaderFloor = if (isPartnerLeader && partnerGain >= 45_000) {
            (partnerGain * (1.0 + difficulty.leaderTaxRate * 0.5)).roundToInt()
        } else {
            0
        }
        return maxOf(proportionalFloor + stanceOffset, leaderFloor)
    }

    /**
     * Updates mutual trust (+14) for both families after closing a deal.
     */
    fun applyTradeAcceptedTrust(
        players: List<PlayerState>,
        fromId: String,
        toId: String,
    ): List<PlayerState> {
        return players.map { p ->
            when (p.id) {
                fromId -> adjustTrust(p, toId, +14)
                toId -> adjustTrust(p, fromId, +14)
                else -> p
            }
        }
    }

    /**
     * Updates trust after a declined trade offer (-16 recipient penalty for predatory lowballs).
     */
    fun applyTradeDeclinedTrust(
        players: List<PlayerState>,
        offer: TradeOffer,
    ): List<PlayerState> {
        val predatory = isPredatoryOffer(offer)
        val recipientDelta = if (predatory) -16 else -3
        val proposerDelta = -5
        return players.map { p ->
            when (p.id) {
                offer.toPlayerId -> adjustTrust(p, offer.fromPlayerId, recipientDelta)
                offer.fromPlayerId -> adjustTrust(p, offer.toPlayerId, proposerDelta)
                else -> p
            }
        }
    }

    /**
     * Softly decays extreme trust values 15% back toward neutral at each year transition.
     */
    fun decayTrustAtYearEnd(players: List<PlayerState>): List<PlayerState> {
        return players.map { p ->
            if (p.diplomacyTrust.isEmpty()) {
                p
            } else {
                val decayed = p.diplomacyTrust.mapValues { (_, score) ->
                    (score * 0.85).roundToInt().coerceIn(-100, 100)
                }
                p.copy(diplomacyTrust = decayed)
            }
        }
    }

    private fun adjustTrust(player: PlayerState, partnerId: String, delta: Int): PlayerState {
        val current = player.diplomacyTrust[partnerId] ?: player.botPersonaEnum().initialTrust
        val next = (current + delta).coerceIn(-100, 100)
        val updated = player.diplomacyTrust.toMutableMap().apply { put(partnerId, next) }
        return player.copy(diplomacyTrust = updated)
    }
}
