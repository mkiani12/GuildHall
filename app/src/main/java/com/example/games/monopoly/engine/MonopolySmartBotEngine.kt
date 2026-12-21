package com.example.games.monopoly.engine

import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyBotDifficulty
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyPlayerState
import com.example.games.monopoly.model.MonopolyTradeOffer

sealed interface MonopolyBotAction {
    data class RollDice(val playerId: String) : MonopolyBotAction
    data class PayJailBail(val playerId: String) : MonopolyBotAction
    data class UseJailCard(val playerId: String) : MonopolyBotAction
    data class BuyProperty(val playerId: String) : MonopolyBotAction
    data class DeclineProperty(val playerId: String) : MonopolyBotAction
    data class PlaceAuctionBid(val playerId: String, val amount: Int) : MonopolyBotAction
    data class PassAuction(val playerId: String) : MonopolyBotAction
    data class BuildHouse(val playerId: String, val spaceIndex: Int) : MonopolyBotAction
    data class SellHouse(val playerId: String, val spaceIndex: Int) : MonopolyBotAction
    data class MortgageProperty(val playerId: String, val spaceIndex: Int) : MonopolyBotAction
    data class UnmortgageProperty(val playerId: String, val spaceIndex: Int) : MonopolyBotAction
    data class RespondTrade(val playerId: String, val accept: Boolean) : MonopolyBotAction
    data class SettleDebt(val playerId: String) : MonopolyBotAction
    data class DeclareBankruptcy(val playerId: String) : MonopolyBotAction
    data class EndTurn(val playerId: String) : MonopolyBotAction
}

/**
 * Deterministic Smart Bot AI for Monopoly Classic.
 * Evaluates color-set synergy, cash reserves, auction valuations, even-building priorities,
 * debt liquidation, and fair trade acceptance.
 */
object MonopolySmartBotEngine {

    fun nextAction(state: MonopolyGameState): MonopolyBotAction? {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) return null

        // 1. Incoming trade addressed to a bot
        val trade = state.pendingTrade
        if (trade != null && trade.status == "PENDING") {
            val recipient = state.playerById(trade.toPlayerId)
            if (recipient != null && isBotControlled(recipient)) {
                val accept = evaluateTradeOffer(state, recipient, trade)
                return MonopolyBotAction.RespondTrade(recipient.id, accept)
            }
            return null // Wait for human trade decision
        }

        // 2. Live Auction turn belonging to a bot
        if (state.phaseEnum() == MonopolyPhase.AUCTION) {
            val auction = state.activeAuction ?: return null
            val bidder = state.playerById(auction.currentTurnBidderId) ?: return null
            if (!isBotControlled(bidder)) return null
            return decideAuctionMove(state, bidder)
        }

        // 3. Debt Recovery belonging to a bot
        if (state.phaseEnum() == MonopolyPhase.DEBT_RECOVERY) {
            val debt = state.pendingDebt ?: return null
            val debtor = state.playerById(debt.debtorId) ?: return null
            if (!isBotControlled(debtor)) return null
            return decideDebtRecovery(state, debtor, debt.amount)
        }

        // 4. Active turn belonging to a bot
        val active = state.activePlayer ?: return null
        if (!isBotControlled(active)) return null

        return when (state.phaseEnum()) {
            MonopolyPhase.ROLL_DICE -> decideRollOrJail(state, active)
            MonopolyPhase.RESOLVE_SPACE -> decideBuyOrDecline(state, active)
            MonopolyPhase.MANAGE_TURN -> decideManageOrEndTurn(state, active)
            else -> null
        }
    }

    fun applyAction(state: MonopolyGameState, action: MonopolyBotAction): MonopolyGameState =
        when (action) {
            is MonopolyBotAction.RollDice -> MonopolyEngine.rollDice(state, action.playerId)
            is MonopolyBotAction.PayJailBail -> MonopolyEngine.payJailBail(state, action.playerId)
            is MonopolyBotAction.UseJailCard -> MonopolyEngine.useJailCard(state, action.playerId)
            is MonopolyBotAction.BuyProperty -> MonopolyEngine.buyCurrentProperty(state, action.playerId)
            is MonopolyBotAction.DeclineProperty -> MonopolyEngine.declineCurrentProperty(state, action.playerId)
            is MonopolyBotAction.PlaceAuctionBid -> MonopolyEngine.placeAuctionBid(state, action.playerId, action.amount)
            is MonopolyBotAction.PassAuction -> MonopolyEngine.passAuction(state, action.playerId)
            is MonopolyBotAction.BuildHouse -> MonopolyEngine.buildHouse(state, action.playerId, action.spaceIndex)
            is MonopolyBotAction.SellHouse -> MonopolyEngine.sellHouse(state, action.playerId, action.spaceIndex)
            is MonopolyBotAction.MortgageProperty -> MonopolyEngine.mortgageProperty(state, action.playerId, action.spaceIndex)
            is MonopolyBotAction.UnmortgageProperty -> MonopolyEngine.unmortgageProperty(state, action.playerId, action.spaceIndex)
            is MonopolyBotAction.RespondTrade -> MonopolyEngine.respondToTrade(state, action.playerId, action.accept)
            is MonopolyBotAction.SettleDebt -> MonopolyEngine.settlePendingDebt(state, action.playerId)
            is MonopolyBotAction.DeclareBankruptcy -> MonopolyEngine.declareBankruptcy(state, action.playerId)
            is MonopolyBotAction.EndTurn -> MonopolyEngine.endTurn(state, action.playerId)
        }

    fun isBotControlled(player: MonopolyPlayerState): Boolean =
        !player.bankrupt && (player.isBot || player.disconnectedBotTakeover)

    private fun decideRollOrJail(state: MonopolyGameState, player: MonopolyPlayerState): MonopolyBotAction {
        if (player.inJail) {
            // Early game: leave Jail quickly to buy properties; late game when opponents have hotels: stay in Jail!
            val unownedCount = state.properties.values.count { it.ownerId == null }
            val highDanger = state.properties.values.any { it.ownerId != null && it.ownerId != player.id && it.buildingLevel >= 3 }
            if (unownedCount > 8 || !highDanger) {
                if (player.getOutOfJailCards > 0) return MonopolyBotAction.UseJailCard(player.id)
                if (player.cash >= 260) return MonopolyBotAction.PayJailBail(player.id)
            }
        }
        return MonopolyBotAction.RollDice(player.id)
    }

    private fun decideBuyOrDecline(state: MonopolyGameState, player: MonopolyPlayerState): MonopolyBotAction {
        val spec = MonopolyBoardData.space(player.position)
        val reserve = safetyReserve(state, player)
        val completesSet = wouldCompleteGroup(state, player.id, spec.index)
        val blocksOpponent = wouldBlockOpponentMonopoly(state, player.id, spec.index)
        val effectiveReserve = when {
            completesSet -> 30
            blocksOpponent -> 60
            else -> reserve
        }
        return if (player.cash - spec.price >= effectiveReserve) {
            MonopolyBotAction.BuyProperty(player.id)
        } else {
            MonopolyBotAction.DeclineProperty(player.id)
        }
    }

    private fun decideAuctionMove(state: MonopolyGameState, bidder: MonopolyPlayerState): MonopolyBotAction {
        val auction = state.activeAuction ?: return MonopolyBotAction.PassAuction(bidder.id)
        val maxWilling = evaluatePropertyValue(state, bidder, auction.spaceIndex)
        val minBid = if (auction.highestBid == 0) 10 else auction.highestBid + 10
        val reserve = if (wouldCompleteGroup(state, bidder.id, auction.spaceIndex)) 25 else 80
        val cap = minOf(maxWilling, bidder.cash - reserve)

        return if (minBid <= cap && minBid <= bidder.cash) {
            // Jump modestly on strategic deeds, otherwise bid minimum increment
            val jump = if (cap - minBid >= 80 && state.config.botDifficultyEnum() == MonopolyBotDifficulty.TYCOON) 30 else 0
            val bidAmount = (minBid + jump).coerceAtMost(cap).coerceAtMost(bidder.cash)
            MonopolyBotAction.PlaceAuctionBid(bidder.id, bidAmount)
        } else {
            MonopolyBotAction.PassAuction(bidder.id)
        }
    }

    private fun decideManageOrEndTurn(state: MonopolyGameState, player: MonopolyPlayerState): MonopolyBotAction {
        val reserve = safetyReserve(state, player)

        // 1. Unmortgage high-value deeds if flush with cash
        val mortgagedOwned = MonopolyEngine.ownedSpaces(state, player.id)
            .filter { it.mortgaged && MonopolyEngine.canUnmortgage(state, player.id, it.spaceIndex) }
            .sortedByDescending { MonopolyBoardData.space(it.spaceIndex).price }
        for (prop in mortgagedOwned) {
            val cost = MonopolyBoardData.space(prop.spaceIndex).unmortgageCost
            if (player.cash - cost >= reserve + 80) {
                return MonopolyBotAction.UnmortgageProperty(player.id, prop.spaceIndex)
            }
        }

        // 2. Build houses/hotels evenly on completed monopolies (prefer orange/red/yellow/dark-blue)
        val buildCandidates = MonopolyEngine.ownedSpaces(state, player.id)
            .filter { MonopolyEngine.canBuildHouse(state, player.id, it.spaceIndex) }
            .sortedWith(
                compareByDescending<com.example.games.monopoly.model.MonopolyPropertyState> {
                    groupBuildPriority(MonopolyBoardData.space(it.spaceIndex).group)
                }.thenBy { it.buildingLevel },
            )
        for (prop in buildCandidates) {
            val spec = MonopolyBoardData.space(prop.spaceIndex)
            val buildReserve = if (prop.buildingLevel < 3) reserve else reserve + 100
            if (player.cash - spec.houseCost >= buildReserve) {
                return MonopolyBotAction.BuildHouse(player.id, prop.spaceIndex)
            }
        }

        return MonopolyBotAction.EndTurn(player.id)
    }

    private fun decideDebtRecovery(
        state: MonopolyGameState,
        debtor: MonopolyPlayerState,
        amountDue: Int,
    ): MonopolyBotAction {
        if (debtor.cash >= amountDue) {
            return MonopolyBotAction.SettleDebt(debtor.id)
        }

        // 1. Mortgage non-monopoly properties first
        val nonMonopolyMortgage = MonopolyEngine.ownedSpaces(state, debtor.id)
            .filter {
                MonopolyEngine.canMortgage(state, debtor.id, it.spaceIndex) &&
                    !MonopolyEngine.ownsFullColorGroup(state, debtor.id, MonopolyBoardData.space(it.spaceIndex).group)
            }
            .minByOrNull { MonopolyBoardData.space(it.spaceIndex).price }
        if (nonMonopolyMortgage != null) {
            return MonopolyBotAction.MortgageProperty(debtor.id, nonMonopolyMortgage.spaceIndex)
        }

        // 2. Sell houses/hotels (lowest value group first)
        val sellable = MonopolyEngine.ownedSpaces(state, debtor.id)
            .filter { MonopolyEngine.canSellHouse(state, debtor.id, it.spaceIndex) }
            .minByOrNull { MonopolyBoardData.space(it.spaceIndex).houseCost }
        if (sellable != null) {
            return MonopolyBotAction.SellHouse(debtor.id, sellable.spaceIndex)
        }

        // 3. Mortgage remaining properties
        val anyMortgage = MonopolyEngine.ownedSpaces(state, debtor.id)
            .firstOrNull { MonopolyEngine.canMortgage(state, debtor.id, it.spaceIndex) }
        if (anyMortgage != null) {
            return MonopolyBotAction.MortgageProperty(debtor.id, anyMortgage.spaceIndex)
        }

        // 4. Cannot raise enough -> Declare Bankruptcy
        return MonopolyBotAction.DeclareBankruptcy(debtor.id)
    }

    fun evaluateTradeOffer(
        state: MonopolyGameState,
        bot: MonopolyPlayerState,
        offer: MonopolyTradeOffer,
    ): Boolean {
        val incomingValue = offer.offerCash +
            offer.offerJailCards * 50 +
            offer.offerSpaces.sumOf { evaluatePropertyValue(state, bot, it) }

        val outgoingValue = offer.requestCash +
            offer.requestJailCards * 50 +
            offer.requestSpaces.sumOf { spaceIdx ->
                val base = evaluatePropertyValue(state, bot, spaceIdx)
                // Protect against handing opponent a monopoly cheaply
                val givesOpponentMonopoly = wouldCompleteGroup(state, offer.fromPlayerId, spaceIdx)
                if (givesOpponentMonopoly) (base * 1.45).toInt() else base
            }

        val fairnessRatio = when (state.config.botDifficultyEnum()) {
            MonopolyBotDifficulty.CASUAL -> 0.90
            MonopolyBotDifficulty.STRATEGIC -> 1.02
            MonopolyBotDifficulty.TYCOON -> 1.12
        }
        return incomingValue >= (outgoingValue * fairnessRatio).toInt()
    }

    fun evaluatePropertyValue(
        state: MonopolyGameState,
        player: MonopolyPlayerState,
        spaceIndex: Int,
    ): Int {
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex]
        var value = spec.price.toDouble()
        if (prop?.mortgaged == true) value *= 0.6
        if (wouldCompleteGroup(state, player.id, spaceIndex)) value *= 1.45
        if (wouldBlockOpponentMonopoly(state, player.id, spaceIndex)) value *= 1.25
        if (spec.group == MonopolyColorGroup.ORANGE || spec.group == MonopolyColorGroup.RED) value *= 1.12
        if (spec.group == MonopolyColorGroup.RAILROAD) {
            val owned = MonopolyBoardData.railroadIndices.count { state.properties[it]?.ownerId == player.id }
            value *= (1.0 + owned * 0.15)
        }
        val diffScale = when (state.config.botDifficultyEnum()) {
            MonopolyBotDifficulty.CASUAL -> 0.85
            MonopolyBotDifficulty.STRATEGIC -> 1.0
            MonopolyBotDifficulty.TYCOON -> 1.15
        }
        return (value * diffScale).toInt().coerceAtLeast(20)
    }

    private fun wouldCompleteGroup(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        val spec = MonopolyBoardData.space(spaceIndex)
        if (!spec.group.isBuildableStreet()) return false
        val members = MonopolyBoardData.spacesByGroup[spec.group].orEmpty()
        return members.all { it.index == spaceIndex || state.properties[it.index]?.ownerId == playerId }
    }

    private fun wouldBlockOpponentMonopoly(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        val spec = MonopolyBoardData.space(spaceIndex)
        if (!spec.group.isBuildableStreet()) return false
        val members = MonopolyBoardData.spacesByGroup[spec.group].orEmpty()
        val others = members.filter { it.index != spaceIndex }
        val otherOwners = others.mapNotNull { state.properties[it.index]?.ownerId }.distinct()
        return otherOwners.size == 1 && otherOwners.first() != playerId &&
            others.all { state.properties[it.index]?.ownerId == otherOwners.first() }
    }

    private fun safetyReserve(state: MonopolyGameState, player: MonopolyPlayerState): Int =
        when (state.config.botDifficultyEnum()) {
            MonopolyBotDifficulty.CASUAL -> 100
            MonopolyBotDifficulty.STRATEGIC -> 160
            MonopolyBotDifficulty.TYCOON -> if (state.roundNumber <= 4) 110 else 220
        }

    private fun groupBuildPriority(group: MonopolyColorGroup): Int = when (group) {
        MonopolyColorGroup.ORANGE -> 8
        MonopolyColorGroup.RED -> 7
        MonopolyColorGroup.YELLOW -> 6
        MonopolyColorGroup.DARK_BLUE -> 5
        MonopolyColorGroup.LIGHT_BLUE -> 4
        MonopolyColorGroup.PINK -> 3
        MonopolyColorGroup.GREEN -> 2
        MonopolyColorGroup.BROWN -> 1
        else -> 0
    }
}
