package com.example.games.monopoly.engine

import com.example.games.monopoly.model.MonopolyAuctionState
import com.example.games.monopoly.model.MonopolyBoardData
import com.example.games.monopoly.model.MonopolyCardDeck
import com.example.games.monopoly.model.MonopolyCardEffect
import com.example.games.monopoly.model.MonopolyColorGroup
import com.example.games.monopoly.model.MonopolyDebtState
import com.example.games.monopoly.model.MonopolyDrawnCard
import com.example.games.monopoly.model.MonopolyGameState
import com.example.games.monopoly.model.MonopolyLogEntry
import com.example.games.monopoly.model.MonopolyMatchConfig
import com.example.games.monopoly.model.MonopolyPhase
import com.example.games.monopoly.model.MonopolyPlayerState
import com.example.games.monopoly.model.MonopolyPropertyState
import com.example.games.monopoly.model.MonopolySpaceType
import com.example.games.monopoly.model.MonopolyToken
import com.example.games.monopoly.model.MonopolyTradeOffer
import com.example.games.monopoly.model.MonopolyTransactionKind
import com.example.games.monopoly.model.MonopolyTransactionRecord
import kotlin.math.max
import kotlin.random.Random

data class MonopolySeatSpec(
    val id: String,
    val name: String,
    val avatarId: Int = 0,
    val isBot: Boolean = false,
    val token: MonopolyToken? = null,
)

/**
 * Pure deterministic Monopoly Classic (Atlantic City) rules engine.
 * All transitions take an immutable [MonopolyGameState] and return a new state.
 */
object MonopolyEngine {

    private const val MAX_LOGS = 80
    private const val MAX_TRANSACTIONS = 80

    fun createMatch(
        seats: List<MonopolySeatSpec>,
        config: MonopolyMatchConfig = MonopolyMatchConfig(),
        matchId: String = "monopoly_${System.currentTimeMillis()}",
        seed: Long = System.currentTimeMillis(),
    ): MonopolyGameState {
        require(seats.size in 2..6) { "Monopoly requires 2 to 6 players." }
        val rng = Random(seed)
        val players = seats.mapIndexed { idx, seat ->
            MonopolyPlayerState(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                seatIndex = idx,
                token = (seat.token ?: MonopolyToken.forSeat(idx)).name,
                isBot = seat.isBot,
                cash = config.startingCash,
            )
        }
        val properties = MonopolyBoardData.spaces
            .filter { it.isBuyable }
            .associate { it.index to MonopolyPropertyState(spaceIndex = it.index) }

        val chanceDeck = MonopolyBoardData.chanceCards.map { it.id }.shuffled(rng)
        val chestDeck = MonopolyBoardData.communityChestCards.map { it.id }.shuffled(rng)

        val initial = MonopolyGameState(
            matchId = matchId,
            config = config,
            players = players,
            properties = properties,
            activePlayerIndex = 0,
            roundNumber = 1,
            phase = MonopolyPhase.ROLL_DICE.name,
            bankHousesRemaining = MonopolyBoardData.MAX_BANK_HOUSES,
            bankHotelsRemaining = MonopolyBoardData.MAX_BANK_HOTELS,
            freeParkingPot = 0,
            chanceDeck = chanceDeck,
            communityChestDeck = chestDeck,
            rngSeed = rng.nextLong(),
            revision = 1,
        )
        val firstName = players.first().name
        return appendLog(
            initial,
            en = "Match opened in Atlantic City. $firstName rolls first!",
            fa = "مسابقه در آتلانتیک سیتی آغاز شد. نوبت تاس انداختن $firstName است!",
            actorId = players.first().id,
        )
    }

    // -------------------------------------------------------------------------
    // Queries & Valuation Helpers
    // -------------------------------------------------------------------------

    fun ownsFullColorGroup(state: MonopolyGameState, playerId: String, group: MonopolyColorGroup): Boolean {
        if (!group.isBuildableStreet()) return false
        val members = MonopolyBoardData.spacesByGroup[group].orEmpty()
        return members.isNotEmpty() && members.all { state.properties[it.index]?.ownerId == playerId }
    }

    fun groupHasAnyMortgaged(state: MonopolyGameState, group: MonopolyColorGroup): Boolean {
        val members = MonopolyBoardData.spacesByGroup[group].orEmpty()
        return members.any { state.properties[it.index]?.mortgaged == true }
    }

    fun groupMaxBuildingLevel(state: MonopolyGameState, group: MonopolyColorGroup): Int {
        val members = MonopolyBoardData.spacesByGroup[group].orEmpty()
        return members.maxOfOrNull { state.properties[it.index]?.buildingLevel ?: 0 } ?: 0
    }

    fun groupMinBuildingLevel(state: MonopolyGameState, group: MonopolyColorGroup): Int {
        val members = MonopolyBoardData.spacesByGroup[group].orEmpty()
        return members.minOfOrNull { state.properties[it.index]?.buildingLevel ?: 0 } ?: 0
    }

    fun ownedSpaces(state: MonopolyGameState, playerId: String): List<MonopolyPropertyState> =
        state.properties.values.filter { it.ownerId == playerId }.sortedBy { it.spaceIndex }

    fun calculateRent(
        state: MonopolyGameState,
        spaceIndex: Int,
        diceTotal: Int,
        doubleRailroadMultiplier: Boolean = false,
        forceUtilityTenTimes: Boolean = false,
    ): Int {
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return 0
        val ownerId = prop.ownerId ?: return 0
        if (prop.mortgaged) return 0

        return when (spec.type) {
            MonopolySpaceType.PROPERTY -> {
                if (prop.buildingLevel > 0) {
                    spec.rents.getOrElse(prop.buildingLevel) { spec.rents.lastOrNull() ?: 0 }
                } else {
                    val base = spec.rents.firstOrNull() ?: 0
                    // Official Hasbro rules: owning all properties in a color group doubles rent on
                    // unimproved lots even if another lot in the group is mortgaged (only building is blocked).
                    if (ownsFullColorGroup(state, ownerId, spec.group)) base * 2 else base
                }
            }
            MonopolySpaceType.RAILROAD -> {
                val ownedCount = MonopolyBoardData.railroadIndices.count {
                    state.properties[it]?.ownerId == ownerId
                }.coerceIn(1, 4)
                val base = 25 * (1 shl (ownedCount - 1))
                if (doubleRailroadMultiplier) base * 2 else base
            }
            MonopolySpaceType.UTILITY -> {
                val ownedCount = MonopolyBoardData.utilityIndices.count {
                    state.properties[it]?.ownerId == ownerId
                }
                val multiplier = if (forceUtilityTenTimes || ownedCount >= 2) 10 else 4
                diceTotal.coerceAtLeast(2) * multiplier
            }
            else -> 0
        }
    }

    fun calculateNetWorth(state: MonopolyGameState, playerId: String): Int {
        val player = state.playerById(playerId) ?: return 0
        if (player.bankrupt) return 0
        var total = player.cash
        for (prop in state.properties.values) {
            if (prop.ownerId != playerId) continue
            val spec = MonopolyBoardData.space(prop.spaceIndex)
            total += if (prop.mortgaged) spec.mortgageValue else spec.price
            if (prop.buildingLevel > 0) {
                total += prop.buildingLevel * spec.houseCost
            }
        }
        return total
    }

    fun calculateLiquidationValue(state: MonopolyGameState, playerId: String): Int {
        val player = state.playerById(playerId) ?: return 0
        if (player.bankrupt) return 0
        var total = player.cash
        for (prop in state.properties.values) {
            if (prop.ownerId != playerId) continue
            val spec = MonopolyBoardData.space(prop.spaceIndex)
            if (prop.buildingLevel > 0) {
                total += prop.buildingLevel * (spec.houseCost / 2)
            }
            if (!prop.mortgaged) {
                total += spec.mortgageValue
            }
        }
        return total
    }

    fun rankPlayers(state: MonopolyGameState): List<MonopolyPlayerState> =
        state.players.sortedWith(
            compareBy<MonopolyPlayerState> { it.bankrupt }
                .thenByDescending { calculateNetWorth(state, it.id) }
                .thenByDescending { it.cash }
                .thenBy { it.seatIndex },
        )

    fun canBuildHouse(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        val phase = state.phaseEnum()
        if (phase == MonopolyPhase.GAME_OVER || phase == MonopolyPhase.AUCTION || phase == MonopolyPhase.DEBT_RECOVERY) return false
        val player = state.playerById(playerId) ?: return false
        if (player.bankrupt) return false
        val spec = MonopolyBoardData.space(spaceIndex)
        if (spec.type != MonopolySpaceType.PROPERTY) return false
        val prop = state.properties[spaceIndex] ?: return false
        if (prop.ownerId != playerId || prop.mortgaged) return false
        if (prop.buildingLevel >= 5) return false
        if (!ownsFullColorGroup(state, playerId, spec.group)) return false
        if (groupHasAnyMortgaged(state, spec.group)) return false
        if (prop.buildingLevel > groupMinBuildingLevel(state, spec.group)) return false
        if (player.cash < spec.houseCost) return false
        return if (prop.buildingLevel == 4) {
            state.bankHotelsRemaining > 0
        } else {
            state.bankHousesRemaining > 0
        }
    }

    fun canSellHouse(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) return false
        val player = state.playerById(playerId) ?: return false
        if (player.bankrupt) return false
        val spec = MonopolyBoardData.space(spaceIndex)
        if (spec.type != MonopolySpaceType.PROPERTY) return false
        val prop = state.properties[spaceIndex] ?: return false
        if (prop.ownerId != playerId || prop.buildingLevel <= 0) return false
        if (prop.buildingLevel < groupMaxBuildingLevel(state, spec.group)) return false
        return true
    }

    fun canMortgage(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) return false
        val player = state.playerById(playerId) ?: return false
        if (player.bankrupt) return false
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return false
        if (prop.ownerId != playerId || prop.mortgaged) return false
        if (spec.group.isBuildableStreet() && groupMaxBuildingLevel(state, spec.group) > 0) return false
        return true
    }

    fun canUnmortgage(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        val player = state.playerById(playerId) ?: return false
        if (player.bankrupt) return false
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return false
        if (prop.ownerId != playerId || !prop.mortgaged) return false
        return player.cash >= spec.unmortgageCost
    }

    fun canTradeProperty(state: MonopolyGameState, playerId: String, spaceIndex: Int): Boolean {
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return false
        if (prop.ownerId != playerId) return false
        if (spec.group.isBuildableStreet() && groupMaxBuildingLevel(state, spec.group) > 0) return false
        return true
    }

    // -------------------------------------------------------------------------
    // Core Turn Actions
    // -------------------------------------------------------------------------

    fun payJailBail(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.ROLL_DICE) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId || !active.inJail || active.cash < MonopolyBoardData.JAIL_BAIL) return state
        var next = updatePlayer(state, playerId) {
            it.copy(cash = it.cash - MonopolyBoardData.JAIL_BAIL, inJail = false, jailTurns = 0)
        }
        if (next.config.freeParkingJackpotEnabled) {
            next = next.copy(freeParkingPot = next.freeParkingPot + MonopolyBoardData.JAIL_BAIL)
        }
        next = appendTransaction(
            state = next,
            kind = MonopolyTransactionKind.FEE_SETTLEMENT,
            actorId = playerId,
            amount = MonopolyBoardData.JAIL_BAIL,
            summaryEn = "${active.name} paid $${MonopolyBoardData.JAIL_BAIL} Jail bail",
            summaryFa = "${active.name} مبلغ ۵۰ دلار وثیقه زندان پرداخت کرد",
            detailEn = "Jail Bail",
            detailFa = "وثیقه زندان",
        )
        next = bumpRevision(next)
        return appendLog(
            next,
            en = "${active.name} paid $${MonopolyBoardData.JAIL_BAIL} bail and left Jail.",
            fa = "${active.name} مبلغ ۵۰ دلار وثیقه پرداخت کرد و از زندان آزاد شد.",
            actorId = playerId,
        )
    }

    fun useJailCard(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.ROLL_DICE) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId || !active.inJail || active.getOutOfJailCards <= 0) return state
        val originDeck = active.jailCardDecks.firstOrNull()
        var next = updatePlayer(state, playerId) {
            it.copy(
                getOutOfJailCards = it.getOutOfJailCards - 1,
                jailCardDecks = if (it.jailCardDecks.isNotEmpty()) it.jailCardDecks.drop(1) else emptyList(),
                inJail = false,
                jailTurns = 0,
            )
        }
        // Return the Get Out of Jail Free card to its exact origin deck when tracked, falling back for legacy saves.
        when (originDeck) {
            MonopolyCardDeck.COMMUNITY_CHEST.name -> {
                if ("cc_jail_free" !in next.communityChestDeck) {
                    next = next.copy(communityChestDeck = next.communityChestDeck + "cc_jail_free")
                }
            }
            MonopolyCardDeck.CHANCE.name -> {
                if ("ch_jail_free" !in next.chanceDeck) {
                    next = next.copy(chanceDeck = next.chanceDeck + "ch_jail_free")
                }
            }
            else -> {
                if ("ch_jail_free" !in next.chanceDeck) {
                    next = next.copy(chanceDeck = next.chanceDeck + "ch_jail_free")
                } else if ("cc_jail_free" !in next.communityChestDeck) {
                    next = next.copy(communityChestDeck = next.communityChestDeck + "cc_jail_free")
                }
            }
        }
        next = bumpRevision(next)
        return appendLog(
            next,
            en = "${active.name} used a Get Out of Jail Free card.",
            fa = "${active.name} از کارت آزادی رایگان از زندان استفاده کرد.",
            actorId = playerId,
        )
    }

    fun rollDice(
        state: MonopolyGameState,
        playerId: String,
        forcedDie1: Int? = null,
        forcedDie2: Int? = null,
    ): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.ROLL_DICE) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId || active.bankrupt) return state

        val rng = Random(state.rngSeed)
        val d1 = (forcedDie1 ?: rng.nextInt(1, 7)).coerceIn(1, 6)
        val d2 = (forcedDie2 ?: rng.nextInt(1, 7)).coerceIn(1, 6)
        val isDoubles = d1 == d2
        val sum = d1 + d2

        var next = state.copy(
            lastDie1 = d1,
            lastDie2 = d2,
            lastRollSeq = state.lastRollSeq + 1,
            extraRollPending = false,
            lastDrawnCard = null,
            rngSeed = rng.nextLong(),
            revision = state.revision + 1,
        )

        // Handle Jail roll
        if (active.inJail) {
            if (isDoubles) {
                next = updatePlayer(next, playerId) { it.copy(inJail = false, jailTurns = 0) }
                next = appendLog(
                    next,
                    en = "${active.name} rolled doubles ($d1+$d2) and escaped Jail!",
                    fa = "${active.name} جفت آورد ($d1+$d2) و از زندان آزاد شد!",
                    actorId = playerId,
                )
                return movePlayerBySteps(next, playerId, sum, allowExtraRoll = false)
            } else {
                val turns = active.jailTurns + 1
                if (turns < 3) {
                    next = updatePlayer(next, playerId) { it.copy(jailTurns = turns) }
                    next = next.copy(phase = MonopolyPhase.MANAGE_TURN.name)
                    return appendLog(
                        next,
                        en = "${active.name} rolled $d1+$d2 and stays in Jail (attempt $turns/3).",
                        fa = "${active.name} عدد $d1+$d2 آورد و در زندان ماند (تلاش $turns از ۳).",
                        actorId = playerId,
                    )
                } else {
                    // 3rd failed attempt -> mandatory $50 bail, then move sum spaces
                    next = updatePlayer(next, playerId) { it.copy(inJail = false, jailTurns = 0) }
                    if (active.cash >= MonopolyBoardData.JAIL_BAIL) {
                        next = updatePlayer(next, playerId) { it.copy(cash = it.cash - MonopolyBoardData.JAIL_BAIL) }
                        if (next.config.freeParkingJackpotEnabled) {
                            next = next.copy(freeParkingPot = next.freeParkingPot + MonopolyBoardData.JAIL_BAIL)
                        }
                        next = appendTransaction(
                            state = next,
                            kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                            actorId = playerId,
                            amount = MonopolyBoardData.JAIL_BAIL,
                            summaryEn = "${active.name} paid mandatory $${MonopolyBoardData.JAIL_BAIL} Jail bail",
                            summaryFa = "${active.name} مبلغ ۵۰ دلار وثیقه اجباری زندان پرداخت کرد",
                            detailEn = "Mandatory Jail Bail",
                            detailFa = "وثیقه اجباری زندان",
                        )
                        next = appendLog(
                            next,
                            en = "${active.name} paid mandatory $50 bail on 3rd turn and moved $sum.",
                            fa = "${active.name} در نوبت سوم ۵۰ دلار وثیقه اجباری پرداخت کرد و $sum خانه حرکت کرد.",
                            actorId = playerId,
                        )
                        return movePlayerBySteps(next, playerId, sum, allowExtraRoll = false)
                    } else {
                        // Enter debt recovery for the $50 bail; preserve pending dice steps so player moves after settling (GAME-03)
                        return enterDebtRecovery(
                            state = next,
                            debtorId = playerId,
                            creditorId = null,
                            amount = MonopolyBoardData.JAIL_BAIL,
                            reasonEn = "Mandatory $50 Jail bail",
                            reasonFa = "وثیقه اجباری ۵۰ دلاری زندان",
                            returnPhase = MonopolyPhase.MANAGE_TURN,
                            pendingMoveSteps = sum,
                        )
                    }
                }
            }
        }

        // Standard roll outside Jail
        val newDoublesCount = if (isDoubles) state.consecutiveDoubles + 1 else 0
        if (newDoublesCount >= 3) {
            next = sendToJail(next, playerId)
            return appendLog(
                next,
                en = "${active.name} rolled 3 consecutive doubles ($d1+$d2) and was sent to Jail!",
                fa = "${active.name} سه جفت پیاپی آورد ($d1+$d2) و به زندان رفت!",
                actorId = playerId,
            )
        }

        next = next.copy(
            consecutiveDoubles = newDoublesCount,
            extraRollPending = isDoubles,
        )
        next = appendLog(
            next,
            en = "${active.name} rolled $d1 + $d2 = $sum" + if (isDoubles) " (Doubles!)" else ".",
            fa = "${active.name} تاس $d1 + $d2 = $sum آورد" + if (isDoubles) " (جفت!)" else ".",
            actorId = playerId,
        )
        return movePlayerBySteps(next, playerId, sum, allowExtraRoll = isDoubles)
    }

    private fun movePlayerBySteps(
        state: MonopolyGameState,
        playerId: String,
        steps: Int,
        allowExtraRoll: Boolean,
    ): MonopolyGameState {
        val player = state.playerById(playerId) ?: return state
        val from = player.position
        val rawTarget = from + steps
        val wrapped = rawTarget >= MonopolyBoardData.BOARD_SIZE
        val to = rawTarget.mod(MonopolyBoardData.BOARD_SIZE)

        var next = updatePlayer(state, playerId) { it.copy(position = to) }.copy(
            movementFromSpace = from,
            movementToSpace = to,
            movementPlayerId = playerId,
            movementSeq = state.movementSeq + 1,
            extraRollPending = allowExtraRoll,
        )

        if (steps > 0 && wrapped) {
            val goBonus = if (to == MonopolyBoardData.GO_SPACE && next.config.doubleGoBonusEnabled) {
                MonopolyBoardData.GO_SALARY * 2
            } else {
                MonopolyBoardData.GO_SALARY
            }
            next = updatePlayer(next, playerId) { it.copy(cash = it.cash + goBonus) }
            next = appendLog(
                next,
                en = if (goBonus == 400) "${player.name} landed exactly on GO and collected $$goBonus!"
                else "${player.name} passed GO and collected $$goBonus.",
                fa = if (goBonus == 400) "${player.name} دقیقاً روی خانه شروع نشست و ۴۰۰ دلار گرفت!"
                else "${player.name} از خانه شروع عبور کرد و ۲۰۰ دلار گرفت.",
                actorId = playerId,
            )
        }
        return resolveLanding(next, playerId, to)
    }

    private fun movePlayerToSpace(
        state: MonopolyGameState,
        playerId: String,
        targetSpace: Int,
        collectGoIfPassing: Boolean,
        doubleRailroadRent: Boolean = false,
        forceUtilityTenTimes: Boolean = false,
    ): MonopolyGameState {
        val player = state.playerById(playerId) ?: return state
        val from = player.position
        val passedGo = collectGoIfPassing && (targetSpace <= from)
        var next = updatePlayer(state, playerId) { it.copy(position = targetSpace) }.copy(
            movementFromSpace = from,
            movementToSpace = targetSpace,
            movementPlayerId = playerId,
            movementSeq = state.movementSeq + 1,
        )
        if (passedGo) {
            val goBonus = if (targetSpace == MonopolyBoardData.GO_SPACE && next.config.doubleGoBonusEnabled) {
                MonopolyBoardData.GO_SALARY * 2
            } else {
                MonopolyBoardData.GO_SALARY
            }
            next = updatePlayer(next, playerId) { it.copy(cash = it.cash + goBonus) }
            next = appendLog(
                next,
                en = "${player.name} collected $$goBonus for passing GO.",
                fa = "${player.name} بابت عبور از خانه شروع $goBonus دلار گرفت.",
                actorId = playerId,
            )
        }
        return resolveLanding(
            state = next,
            playerId = playerId,
            spaceIndex = targetSpace,
            doubleRailroadRent = doubleRailroadRent,
            forceUtilityTenTimes = forceUtilityTenTimes,
        )
    }

    private fun resolveLanding(
        state: MonopolyGameState,
        playerId: String,
        spaceIndex: Int,
        doubleRailroadRent: Boolean = false,
        forceUtilityTenTimes: Boolean = false,
    ): MonopolyGameState {
        val player = state.playerById(playerId) ?: return state
        val spec = MonopolyBoardData.space(spaceIndex)
        val postPhase = if (state.extraRollPending) MonopolyPhase.ROLL_DICE else MonopolyPhase.MANAGE_TURN

        return when (spec.type) {
            MonopolySpaceType.GO, MonopolySpaceType.JAIL -> {
                state.copy(phase = postPhase.name)
            }
            MonopolySpaceType.FREE_PARKING -> {
                var next = state.copy(phase = postPhase.name)
                if (next.config.freeParkingJackpotEnabled && next.freeParkingPot > 0) {
                    val pot = next.freeParkingPot
                    next = updatePlayer(next, playerId) { it.copy(cash = it.cash + pot) }
                        .copy(freeParkingPot = 0)
                    next = appendLog(
                        next,
                        en = "${player.name} claimed the Free Parking jackpot of $$pot!",
                        fa = "${player.name} جایزه پارکینگ آزاد به مبلغ $pot دلار را برد!",
                        actorId = playerId,
                    )
                }
                next
            }
            MonopolySpaceType.GO_TO_JAIL -> {
                val jailed = sendToJail(state, playerId)
                appendLog(
                    jailed,
                    en = "${player.name} landed on Go To Jail!",
                    fa = "${player.name} به خانه برو به زندان افتاد!",
                    actorId = playerId,
                )
            }
            MonopolySpaceType.INCOME_TAX, MonopolySpaceType.LUXURY_TAX -> {
                chargePlayer(
                    state = state,
                    debtorId = playerId,
                    creditorId = null,
                    amount = spec.taxAmount,
                    reasonEn = "${spec.nameEn} ($${spec.taxAmount})",
                    reasonFa = "${spec.nameFa} (${spec.taxAmount} دلار)",
                    returnPhase = postPhase,
                    addToFreeParking = true,
                )
            }
            MonopolySpaceType.CHANCE -> drawCard(state, playerId, MonopolyCardDeck.CHANCE)
            MonopolySpaceType.COMMUNITY_CHEST -> drawCard(state, playerId, MonopolyCardDeck.COMMUNITY_CHEST)
            MonopolySpaceType.PROPERTY, MonopolySpaceType.RAILROAD, MonopolySpaceType.UTILITY -> {
                val prop = state.properties[spaceIndex]
                val ownerId = prop?.ownerId
                when {
                    ownerId == null -> {
                        state.copy(phase = MonopolyPhase.RESOLVE_SPACE.name)
                    }
                    ownerId == playerId -> {
                        state.copy(phase = postPhase.name)
                    }
                    prop.mortgaged -> {
                        appendLog(
                            state.copy(phase = postPhase.name),
                            en = "${spec.nameEn} is mortgaged — no rent owed.",
                            fa = "${spec.nameFa} در رهن است؛ اجاره‌ای پرداخت نمی‌شود.",
                            actorId = playerId,
                        )
                    }
                    else -> {
                        var rentState = state
                        val rentDiceTotal = if (spec.type == MonopolySpaceType.UTILITY && forceUtilityTenTimes) {
                            val rng = Random(rentState.rngSeed)
                            val d1 = rng.nextInt(1, 7)
                            val d2 = rng.nextInt(1, 7)
                            val nextSeed = rng.nextLong()
                            rentState = appendLog(
                                rentState.copy(lastDie1 = d1, lastDie2 = d2, rngSeed = nextSeed),
                                en = "${player.name} rolled $d1 + $d2 = ${d1 + d2} for 10× Utility rent at ${spec.nameEn}.",
                                fa = "${player.name} برای اجاره ۱۰ برابری ${spec.nameFa} تاس $d1 + $d2 = ${d1 + d2} ریخت.",
                                actorId = playerId,
                            )
                            d1 + d2
                        } else {
                            rentState.lastDie1 + rentState.lastDie2
                        }
                        val rent = calculateRent(
                            state = rentState,
                            spaceIndex = spaceIndex,
                            diceTotal = rentDiceTotal,
                            doubleRailroadMultiplier = doubleRailroadRent,
                            forceUtilityTenTimes = forceUtilityTenTimes,
                        )
                        val ownerName = rentState.playerById(ownerId)?.name ?: "Owner"
                        chargePlayer(
                            state = rentState,
                            debtorId = playerId,
                            creditorId = ownerId,
                            amount = rent,
                            reasonEn = "Rent at ${spec.nameEn} to $ownerName",
                            reasonFa = "اجاره ${spec.nameFa} به $ownerName",
                            returnPhase = postPhase,
                            addToFreeParking = false,
                            isRent = true,
                        )
                    }
                }
            }
        }
    }

    private fun drawCard(
        state: MonopolyGameState,
        playerId: String,
        deckType: MonopolyCardDeck,
    ): MonopolyGameState {
        val player = state.playerById(playerId) ?: return state
        val deck = if (deckType == MonopolyCardDeck.CHANCE) state.chanceDeck else state.communityChestDeck
        val cardId = deck.firstOrNull() ?: return state.copy(phase = nextPhaseAfterAction(state).name)
        val remaining = deck.drop(1)
        val spec = MonopolyBoardData.cardById[cardId] ?: return state.copy(phase = nextPhaseAfterAction(state).name)

        // Put card at bottom unless it is a Get Out of Jail Free card held by player
        val updatedDeck = if (spec.effect is MonopolyCardEffect.GetOutOfJailFree) remaining else remaining + cardId
        var next = if (deckType == MonopolyCardDeck.CHANCE) {
            state.copy(chanceDeck = updatedDeck)
        } else {
            state.copy(communityChestDeck = updatedDeck)
        }

        val drawn = MonopolyDrawnCard(
            deck = deckType.name,
            cardId = spec.id,
            titleEn = spec.titleEn,
            titleFa = spec.titleFa,
            bodyEn = spec.bodyEn,
            bodyFa = spec.bodyFa,
            drawnByPlayerId = playerId,
            seq = (state.lastDrawnCard?.seq ?: 0) + 1,
        )
        next = next.copy(lastDrawnCard = drawn)
        next = appendLog(
            next,
            en = "${player.name} drew ${if (deckType == MonopolyCardDeck.CHANCE) "Chance" else "Community Chest"}: ${spec.titleEn}.",
            fa = "${player.name} کارت ${if (deckType == MonopolyCardDeck.CHANCE) "شانس" else "صندوق همگانی"} کشید: ${spec.titleFa}.",
            actorId = playerId,
        )

        val postPhase = nextPhaseAfterAction(next)
        return when (val effect = spec.effect) {
            is MonopolyCardEffect.MoveTo ->
                movePlayerToSpace(next, playerId, effect.targetSpace, effect.collectGoIfPassing)
            is MonopolyCardEffect.MoveBack -> {
                val target = (player.position - effect.steps).mod(MonopolyBoardData.BOARD_SIZE)
                movePlayerToSpace(next, playerId, target, collectGoIfPassing = false)
            }
            MonopolyCardEffect.AdvanceNearestRailroadDoubleRent -> {
                val target = MonopolyBoardData.railroadIndices.firstOrNull { it > player.position }
                    ?: MonopolyBoardData.railroadIndices.first()
                movePlayerToSpace(next, playerId, target, collectGoIfPassing = true, doubleRailroadRent = true)
            }
            MonopolyCardEffect.AdvanceNearestUtilityTenTimes -> {
                val target = MonopolyBoardData.utilityIndices.firstOrNull { it > player.position }
                    ?: MonopolyBoardData.utilityIndices.first()
                movePlayerToSpace(next, playerId, target, collectGoIfPassing = true, forceUtilityTenTimes = true)
            }
            is MonopolyCardEffect.CollectBank -> {
                updatePlayer(next, playerId) { it.copy(cash = it.cash + effect.amount) }
                    .copy(phase = postPhase.name)
            }
            is MonopolyCardEffect.PayBank -> {
                chargePlayer(
                    state = next,
                    debtorId = playerId,
                    creditorId = null,
                    amount = effect.amount,
                    reasonEn = spec.titleEn,
                    reasonFa = spec.titleFa,
                    returnPhase = postPhase,
                    addToFreeParking = true,
                )
            }
            is MonopolyCardEffect.CollectFromEachPlayer -> {
                val others = next.activeNonBankruptPlayers.filter { it.id != playerId }
                var totalCollected = 0
                val shortfallDebtors = mutableListOf<String>()
                for (other in others) {
                    if (other.cash >= effect.amount) {
                        totalCollected += effect.amount
                        next = updatePlayer(next, other.id) { it.copy(cash = it.cash - effect.amount) }
                    } else {
                        shortfallDebtors += other.id
                    }
                }
                if (totalCollected > 0) {
                    val collectorName = next.playerById(playerId)?.name ?: "Player"
                    next = updatePlayer(next, playerId) { it.copy(cash = it.cash + totalCollected) }
                    next = appendTransaction(
                        state = next,
                        kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                        actorId = playerId,
                        amount = totalCollected,
                        summaryEn = "$collectorName collected $$totalCollected from players",
                        summaryFa = "$collectorName مبلغ $totalCollected دلار از بازیکنان دریافت کرد",
                        detailEn = spec.titleEn,
                        detailFa = spec.titleFa,
                    )
                }
                if (shortfallDebtors.isEmpty()) {
                    next.copy(phase = postPhase.name)
                } else {
                    val firstDebtor = shortfallDebtors.first()
                    next.copy(
                        phase = MonopolyPhase.DEBT_RECOVERY.name,
                        pendingDebt = MonopolyDebtState(
                            debtorId = firstDebtor,
                            creditorId = playerId,
                            amount = effect.amount,
                            reasonEn = spec.titleEn,
                            reasonFa = spec.titleFa,
                            returnPhase = postPhase.name,
                            remainingCollectDebtorIds = shortfallDebtors.drop(1),
                        ),
                    )
                }
            }
            is MonopolyCardEffect.PayEachPlayer -> {
                val others = next.activeNonBankruptPlayers.filter { it.id != playerId }
                val totalDue = others.size * effect.amount
                val currentCash = next.playerById(playerId)?.cash ?: 0
                if (currentCash >= totalDue) {
                    val payerName = next.playerById(playerId)?.name ?: "Player"
                    next = updatePlayer(next, playerId) { it.copy(cash = it.cash - totalDue) }
                    for (other in others) {
                        next = updatePlayer(next, other.id) { it.copy(cash = it.cash + effect.amount) }
                    }
                    if (totalDue > 0) {
                        next = appendTransaction(
                            state = next,
                            kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                            actorId = playerId,
                            amount = totalDue,
                            summaryEn = "$payerName paid $${effect.amount} to each player",
                            summaryFa = "$payerName مبلغ ${effect.amount} دلار به هر بازیکن پرداخت کرد",
                            detailEn = spec.titleEn,
                            detailFa = spec.titleFa,
                        )
                    }
                    next.copy(phase = postPhase.name)
                } else {
                    enterDebtRecovery(
                        state = next,
                        debtorId = playerId,
                        creditorId = null,
                        amount = totalDue,
                        reasonEn = spec.titleEn,
                        reasonFa = spec.titleFa,
                        returnPhase = postPhase,
                        payEachOtherAmount = effect.amount,
                    )
                }
            }
            is MonopolyCardEffect.Repairs -> {
                var houses = 0
                var hotels = 0
                for (prop in next.properties.values) {
                    if (prop.ownerId == playerId) {
                        if (prop.buildingLevel == 5) hotels++ else houses += prop.buildingLevel
                    }
                }
                val totalCost = houses * effect.perHouse + hotels * effect.perHotel
                if (totalCost == 0) {
                    next.copy(phase = postPhase.name)
                } else {
                    chargePlayer(
                        state = next,
                        debtorId = playerId,
                        creditorId = null,
                        amount = totalCost,
                        reasonEn = "${spec.titleEn} ($$totalCost)",
                        reasonFa = "${spec.titleFa} ($totalCost دلار)",
                        returnPhase = postPhase,
                        addToFreeParking = true,
                    )
                }
            }
            MonopolyCardEffect.GoToJail -> sendToJail(next, playerId)
            MonopolyCardEffect.GetOutOfJailFree -> {
                updatePlayer(next, playerId) {
                    it.copy(
                        getOutOfJailCards = it.getOutOfJailCards + 1,
                        jailCardDecks = it.jailCardDecks + deckType.name,
                    )
                }.copy(phase = postPhase.name)
            }
        }
    }

    fun buyCurrentProperty(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.RESOLVE_SPACE) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId) return state
        val spaceIndex = active.position
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state
        if (!spec.isBuyable || prop.ownerId != null) return state
        if (active.cash < spec.price) return state

        val updatedProps = state.properties.toMutableMap()
        updatedProps[spaceIndex] = prop.copy(ownerId = playerId)

        var next = updatePlayer(state, playerId) {
            it.copy(cash = it.cash - spec.price, propertiesBought = it.propertiesBought + 1)
        }.copy(
            properties = updatedProps,
            phase = nextPhaseAfterAction(state).name,
            revision = state.revision + 1,
        )
        next = appendLog(
            next,
            en = "${active.name} bought ${spec.nameEn} for $${spec.price}.",
            fa = "${active.name} ملک ${spec.nameFa} را به قیمت ${spec.price} دلار خرید.",
            actorId = playerId,
        )
        return next
    }

    fun declineCurrentProperty(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.RESOLVE_SPACE) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId) return state
        val spaceIndex = active.position
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state
        if (!spec.isBuyable || prop.ownerId != null) return state

        if (!state.config.auctionsEnabled) {
            val next = state.copy(
                phase = nextPhaseAfterAction(state).name,
                revision = state.revision + 1,
            )
            return appendLog(
                next,
                en = "${active.name} passed on buying ${spec.nameEn}.",
                fa = "${active.name} از خرید ${spec.nameFa} صرف‌نظر کرد.",
                actorId = playerId,
            )
        }
        return startAuction(
            state = state,
            spaceIndex = spaceIndex,
            initiatorPlayerId = playerId,
            isBankruptcyLiquidation = false,
            pendingSpaces = emptyList(),
        )
    }

    // -------------------------------------------------------------------------
    // Live Property Auctions
    // -------------------------------------------------------------------------

    private fun startAuction(
        state: MonopolyGameState,
        spaceIndex: Int,
        initiatorPlayerId: String?,
        isBankruptcyLiquidation: Boolean,
        pendingSpaces: List<Int>,
        postLiquidationReturnPhase: String? = null,
        postLiquidationDebtorWasActive: Boolean = true,
        postLiquidationCollectCreditorId: String? = null,
        postLiquidationCollectAmount: Int = 0,
        postLiquidationCollectReasonEn: String = "",
        postLiquidationCollectReasonFa: String = "",
        postLiquidationRemainingCollectDebtorIds: List<String> = emptyList(),
        payEachCreditorBalances: Map<String, Int> = emptyMap(),
    ): MonopolyGameState {
        val bidders = orderedBiddersStartingAfter(state, initiatorPlayerId)
        if (bidders.isEmpty()) {
            return state.copy(phase = nextPhaseAfterAction(state).name, activeAuction = null)
        }
        val spec = MonopolyBoardData.space(spaceIndex)
        val auction = MonopolyAuctionState(
            spaceIndex = spaceIndex,
            highestBid = 0,
            highestBidderId = null,
            activeBidderIds = bidders,
            currentTurnBidderId = bidders.first(),
            initiatorPlayerId = initiatorPlayerId,
            isBankruptcyLiquidation = isBankruptcyLiquidation,
            pendingLiquidationSpaces = pendingSpaces,
            bidHistory = emptyList(),
            postLiquidationReturnPhase = postLiquidationReturnPhase,
            postLiquidationDebtorWasActive = postLiquidationDebtorWasActive,
            postLiquidationCollectCreditorId = postLiquidationCollectCreditorId,
            postLiquidationCollectAmount = postLiquidationCollectAmount,
            postLiquidationCollectReasonEn = postLiquidationCollectReasonEn,
            postLiquidationCollectReasonFa = postLiquidationCollectReasonFa,
            postLiquidationRemainingCollectDebtorIds = postLiquidationRemainingCollectDebtorIds,
            payEachCreditorBalances = payEachCreditorBalances,
        )
        val next = state.copy(
            phase = MonopolyPhase.AUCTION.name,
            activeAuction = auction,
            revision = state.revision + 1,
        )
        return appendLog(
            next,
            en = "Auction opened for ${spec.nameEn} (list $${spec.price})!",
            fa = "مزایده برای ${spec.nameFa} (قیمت پایه ${spec.price} دلار) آغاز شد!",
            actorId = initiatorPlayerId,
        )
    }

    fun placeAuctionBid(state: MonopolyGameState, bidderId: String, amount: Int): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.AUCTION) return state
        val auction = state.activeAuction ?: return state
        if (auction.currentTurnBidderId != bidderId) return state
        if (bidderId !in auction.activeBidderIds) return state
        val bidder = state.playerById(bidderId) ?: return state
        val minBid = if (auction.highestBid == 0) 10 else auction.highestBid + 10
        if (amount < minBid || amount > bidder.cash) return state

        val spec = MonopolyBoardData.space(auction.spaceIndex)
        val nextTurn = nextBidderAfter(auction.activeBidderIds, bidderId)
        val historyEntry = "${bidder.name}: $$amount"
        val updatedAuction = auction.copy(
            highestBid = amount,
            highestBidderId = bidderId,
            currentTurnBidderId = nextTurn,
            bidHistory = (auction.bidHistory + historyEntry).takeLast(12),
        )
        var next = state.copy(activeAuction = updatedAuction, revision = state.revision + 1)
        next = appendTransaction(
            state = next,
            kind = MonopolyTransactionKind.AUCTION_BID,
            actorId = bidderId,
            spaceIndices = listOf(auction.spaceIndex),
            amount = amount,
            summaryEn = "${bidder.name} bid $$amount on ${spec.nameEn}",
            summaryFa = "پیشنهاد ${bidder.name} برای ${spec.nameFa}: $$amount",
            detailEn = "Live auction bid · List $${spec.price}",
            detailFa = "پیشنهاد مزایده زنده · قیمت سند $${spec.price}",
        )

        // If only 1 bidder remains and they just bid, conclude immediately
        if (updatedAuction.activeBidderIds.size == 1) {
            return concludeAuction(next, updatedAuction)
        }
        return next
    }

    fun passAuction(state: MonopolyGameState, bidderId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.AUCTION) return state
        val auction = state.activeAuction ?: return state
        if (auction.currentTurnBidderId != bidderId) return state
        val bidder = state.playerById(bidderId)

        val remaining = auction.activeBidderIds.filter { it != bidderId }
        val nextTurn = nextBidderAfter(auction.activeBidderIds, bidderId)
            ?.takeIf { it in remaining }
            ?: remaining.firstOrNull()

        val historyEntry = "${bidder?.name ?: "Player"}: Pass"
        val updatedAuction = auction.copy(
            activeBidderIds = remaining,
            currentTurnBidderId = nextTurn,
            bidHistory = (auction.bidHistory + historyEntry).takeLast(12),
        )
        val next = state.copy(activeAuction = updatedAuction, revision = state.revision + 1)

        return when {
            remaining.isEmpty() -> concludeAuction(next, updatedAuction)
            remaining.size == 1 && updatedAuction.highestBidderId == remaining.first() ->
                concludeAuction(next, updatedAuction)
            else -> next
        }
    }

    private fun concludeAuction(state: MonopolyGameState, auction: MonopolyAuctionState): MonopolyGameState {
        val spec = MonopolyBoardData.space(auction.spaceIndex)
        var next = state
        val winnerId = auction.highestBidderId
        var remainingPayEachBalances = auction.payEachCreditorBalances
        if (winnerId != null && auction.highestBid > 0) {
            val winner = next.playerById(winnerId)
            if (winner != null && winner.cash >= auction.highestBid) {
                val updatedProps = next.properties.toMutableMap()
                val existingProp = updatedProps[auction.spaceIndex] ?: MonopolyPropertyState(auction.spaceIndex)
                updatedProps[auction.spaceIndex] = existingProp.copy(ownerId = winnerId, mortgaged = false)
                next = updatePlayer(next, winnerId) {
                    it.copy(
                        cash = it.cash - auction.highestBid,
                        auctionsWon = it.auctionsWon + 1,
                        propertiesBought = it.propertiesBought + 1,
                    )
                }.copy(properties = updatedProps)
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.AUCTION_WIN,
                    actorId = winnerId,
                    spaceIndices = listOf(auction.spaceIndex),
                    amount = auction.highestBid,
                    summaryEn = "${winner.name} won ${spec.nameEn} for $${auction.highestBid}",
                    summaryFa = "${winner.name} برنده مزایده ${spec.nameFa} ($$${auction.highestBid})",
                    detailEn = "Auction gavel closed · List $${spec.price}",
                    detailFa = "پایان مزایده · قیمت سند $${spec.price}",
                )
                next = appendLog(
                    next,
                    en = "${winner.name} won ${spec.nameEn} at auction for $${auction.highestBid}!",
                    fa = "${winner.name} ملک ${spec.nameFa} را در مزایده به مبلغ ${auction.highestBid} دلار برنده شد!",
                    actorId = winnerId,
                )
                if (auction.isBankruptcyLiquidation && remainingPayEachBalances.isNotEmpty()) {
                    val (distributedState, updatedBalances, totalDisbursed) = distributePayEachProceeds(
                        state = next,
                        pool = auction.highestBid,
                        creditorBalances = remainingPayEachBalances,
                    )
                    next = distributedState
                    remainingPayEachBalances = updatedBalances
                    if (totalDisbursed > 0) {
                        next = appendTransaction(
                            state = next,
                            kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                            actorId = winnerId,
                            spaceIndices = listOf(auction.spaceIndex),
                            amount = totalDisbursed,
                            summaryEn = "Liquidation proceeds ($$totalDisbursed) paid to owed players",
                            summaryFa = "درآمد مزایده ورشکستگی ($totalDisbursed دلار) به طلبکاران پرداخت شد",
                            detailEn = "Pay-Each creditor settlement from ${spec.nameEn}",
                            detailFa = "تسویه طلبکاران از مزایده ${spec.nameFa}",
                        )
                    }
                }
            }
        } else {
            next = appendLog(
                next,
                en = "No bids placed for ${spec.nameEn}; deed returned to Bank.",
                fa = "هیچ پیشنهادی برای ${spec.nameFa} ثبت نشد؛ سند نزد بانک ماند.",
            )
        }

        if (auction.pendingLiquidationSpaces.isNotEmpty()) {
            val nextSpace = auction.pendingLiquidationSpaces.first()
            return startAuction(
                state = next.copy(activeAuction = null),
                spaceIndex = nextSpace,
                initiatorPlayerId = null,
                isBankruptcyLiquidation = true,
                pendingSpaces = auction.pendingLiquidationSpaces.drop(1),
                postLiquidationReturnPhase = auction.postLiquidationReturnPhase,
                postLiquidationDebtorWasActive = auction.postLiquidationDebtorWasActive,
                postLiquidationCollectCreditorId = auction.postLiquidationCollectCreditorId,
                postLiquidationCollectAmount = auction.postLiquidationCollectAmount,
                postLiquidationCollectReasonEn = auction.postLiquidationCollectReasonEn,
                postLiquidationCollectReasonFa = auction.postLiquidationCollectReasonFa,
                postLiquidationRemainingCollectDebtorIds = auction.postLiquidationRemainingCollectDebtorIds,
                payEachCreditorBalances = remainingPayEachBalances,
            )
        }

        if (auction.isBankruptcyLiquidation) {
            val cleared = next.copy(activeAuction = null)
            val resumedDebt = if (auction.postLiquidationRemainingCollectDebtorIds.isNotEmpty() &&
                auction.postLiquidationCollectCreditorId != null
            ) {
                MonopolyDebtState(
                    debtorId = "",
                    creditorId = auction.postLiquidationCollectCreditorId,
                    amount = auction.postLiquidationCollectAmount,
                    reasonEn = auction.postLiquidationCollectReasonEn,
                    reasonFa = auction.postLiquidationCollectReasonFa,
                    returnPhase = auction.postLiquidationReturnPhase ?: MonopolyPhase.MANAGE_TURN.name,
                    remainingCollectDebtorIds = auction.postLiquidationRemainingCollectDebtorIds,
                )
            } else {
                null
            }
            val afterQueue = advanceCollectFromEachQueue(cleared, resumedDebt)
            if (afterQueue.pendingDebt != null) {
                return afterQueue
            }
            return if (auction.postLiquidationDebtorWasActive) {
                advanceToNextPlayer(afterQueue)
            } else {
                afterQueue.copy(
                    phase = auction.postLiquidationReturnPhase ?: nextPhaseAfterAction(afterQueue).name,
                    revision = afterQueue.revision + 1,
                )
            }
        }

        return next.copy(
            activeAuction = null,
            phase = nextPhaseAfterAction(next).name,
            revision = next.revision + 1,
        )
    }

    // -------------------------------------------------------------------------
    // Building, Selling & Mortgaging
    // -------------------------------------------------------------------------

    fun buildHouse(state: MonopolyGameState, playerId: String, spaceIndex: Int): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        if (!canBuildHouse(state, playerId, spaceIndex)) return state
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state
        val isHotelUpgrade = prop.buildingLevel == 4
        val newLevel = prop.buildingLevel + 1

        val updatedProps = state.properties.toMutableMap()
        updatedProps[spaceIndex] = prop.copy(buildingLevel = newLevel)

        val nextHouses = if (isHotelUpgrade) state.bankHousesRemaining + 4 else state.bankHousesRemaining - 1
        val nextHotels = if (isHotelUpgrade) state.bankHotelsRemaining - 1 else state.bankHotelsRemaining

        var next = updatePlayer(state, playerId) { p ->
            val currentHotels = updatedProps.values.count { it.ownerId == playerId && it.buildingLevel == 5 }
            p.copy(
                cash = p.cash - spec.houseCost,
                highestHotelsOwned = max(p.highestHotelsOwned, currentHotels),
            )
        }.copy(
            properties = updatedProps,
            bankHousesRemaining = nextHouses.coerceAtMost(MonopolyBoardData.MAX_BANK_HOUSES),
            bankHotelsRemaining = nextHotels.coerceAtLeast(0),
            revision = state.revision + 1,
        )
        val playerName = state.playerById(playerId)?.name ?: "Player"
        return appendLog(
            next,
            en = if (isHotelUpgrade) "$playerName built a Hotel on ${spec.nameEn} (-$${spec.houseCost})."
            else "$playerName built House #$newLevel on ${spec.nameEn} (-$${spec.houseCost}).",
            fa = if (isHotelUpgrade) "$playerName در ${spec.nameFa} هتل ساخت (-${spec.houseCost} دلار)."
            else "$playerName خانه شماره $newLevel را در ${spec.nameFa} ساخت (-${spec.houseCost} دلار).",
            actorId = playerId,
        )
    }

    fun sellHouse(state: MonopolyGameState, playerId: String, spaceIndex: Int): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        if (!canSellHouse(state, playerId, spaceIndex)) return state
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state
        val wasHotel = prop.buildingLevel == 5
        val newLevel = if (wasHotel) {
            minOf(4, state.bankHousesRemaining)
        } else {
            prop.buildingLevel - 1
        }
        val levelsSold = (prop.buildingLevel - newLevel).coerceAtLeast(1)
        val refund = levelsSold * (spec.houseCost / 2)
        val housesDelta = if (wasHotel) -newLevel else 1
        val hotelsDelta = if (wasHotel) 1 else 0

        val updatedProps = state.properties.toMutableMap()
        updatedProps[spaceIndex] = prop.copy(buildingLevel = newLevel)

        val next = updatePlayer(state, playerId) { it.copy(cash = it.cash + refund) }.copy(
            properties = updatedProps,
            bankHousesRemaining = (state.bankHousesRemaining + housesDelta).coerceIn(0, MonopolyBoardData.MAX_BANK_HOUSES),
            bankHotelsRemaining = (state.bankHotelsRemaining + hotelsDelta).coerceIn(0, MonopolyBoardData.MAX_BANK_HOTELS),
            revision = state.revision + 1,
        )
        val playerName = state.playerById(playerId)?.name ?: "Player"
        return appendLog(
            next,
            en = "$playerName sold a ${if (wasHotel) "Hotel" else "House"} on ${spec.nameEn} (+$$refund).",
            fa = "$playerName یک ${if (wasHotel) "هتل" else "خانه"} در ${spec.nameFa} فروخت (+$refund دلار).",
            actorId = playerId,
        )
    }

    fun mortgageProperty(state: MonopolyGameState, playerId: String, spaceIndex: Int): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        if (!canMortgage(state, playerId, spaceIndex)) return state
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state

        val updatedProps = state.properties.toMutableMap()
        updatedProps[spaceIndex] = prop.copy(mortgaged = true)

        val next = updatePlayer(state, playerId) {
            it.copy(cash = it.cash + spec.mortgageValue, everMortgaged = true)
        }.copy(
            properties = updatedProps,
            revision = state.revision + 1,
        )
        val playerName = state.playerById(playerId)?.name ?: "Player"
        val withTx = appendTransaction(
            state = next,
            kind = MonopolyTransactionKind.MORTGAGE,
            actorId = playerId,
            spaceIndices = listOf(spaceIndex),
            amount = spec.mortgageValue,
            summaryEn = "$playerName mortgaged ${spec.nameEn} (+$${spec.mortgageValue})",
            summaryFa = "$playerName ملک ${spec.nameFa} را رهن گذاشت (+$${spec.mortgageValue})",
            detailEn = "Unmortgage payoff: $${spec.unmortgageCost}",
            detailFa = "هزینه فک رهن: $${spec.unmortgageCost}",
        )
        return appendLog(
            withTx,
            en = "$playerName mortgaged ${spec.nameEn} (+$${spec.mortgageValue}).",
            fa = "$playerName ملک ${spec.nameFa} را رهن گذاشت (+${spec.mortgageValue} دلار).",
            actorId = playerId,
        )
    }

    fun unmortgageProperty(state: MonopolyGameState, playerId: String, spaceIndex: Int): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        if (!canUnmortgage(state, playerId, spaceIndex)) return state
        val spec = MonopolyBoardData.space(spaceIndex)
        val prop = state.properties[spaceIndex] ?: return state

        val updatedProps = state.properties.toMutableMap()
        updatedProps[spaceIndex] = prop.copy(mortgaged = false)

        val next = updatePlayer(state, playerId) {
            it.copy(cash = it.cash - spec.unmortgageCost)
        }.copy(
            properties = updatedProps,
            revision = state.revision + 1,
        )
        val playerName = state.playerById(playerId)?.name ?: "Player"
        val withTx = appendTransaction(
            state = next,
            kind = MonopolyTransactionKind.UNMORTGAGE,
            actorId = playerId,
            spaceIndices = listOf(spaceIndex),
            amount = spec.unmortgageCost,
            summaryEn = "$playerName unmortgaged ${spec.nameEn} (-$${spec.unmortgageCost})",
            summaryFa = "$playerName ملک ${spec.nameFa} را از رهن خارج کرد (-$${spec.unmortgageCost})",
            detailEn = "Deed restored to active rent",
            detailFa = "سند به دریافت اجاره بازگشت",
        )
        return appendLog(
            withTx,
            en = "$playerName unmortgaged ${spec.nameEn} (-$${spec.unmortgageCost}).",
            fa = "$playerName ملک ${spec.nameFa} را از رهن خارج کرد (-${spec.unmortgageCost} دلار).",
            actorId = playerId,
        )
    }

    // -------------------------------------------------------------------------
    // Tap-on-Board Property Trading
    // -------------------------------------------------------------------------

    fun proposeTrade(
        state: MonopolyGameState,
        fromPlayerId: String,
        toPlayerId: String,
        offerSpaces: List<Int>,
        requestSpaces: List<Int>,
        offerCash: Int,
        requestCash: Int,
        offerJailCards: Int = 0,
        requestJailCards: Int = 0,
    ): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        if (fromPlayerId == toPlayerId) return state
        val from = state.playerById(fromPlayerId) ?: return state
        val to = state.playerById(toPlayerId) ?: return state
        if (from.bankrupt || to.bankrupt) return state

        val cleanOfferSpaces = offerSpaces.distinct().filter { canTradeProperty(state, fromPlayerId, it) }
        val cleanRequestSpaces = requestSpaces.distinct().filter { canTradeProperty(state, toPlayerId, it) }
        val cleanOfferCash = offerCash.coerceIn(0, from.cash)
        val cleanRequestCash = requestCash.coerceIn(0, to.cash)
        val cleanOfferJail = offerJailCards.coerceIn(0, from.getOutOfJailCards)
        val cleanRequestJail = requestJailCards.coerceIn(0, to.getOutOfJailCards)

        val hasAnyAssets = cleanOfferSpaces.isNotEmpty() || cleanRequestSpaces.isNotEmpty() ||
            cleanOfferCash > 0 || cleanRequestCash > 0 || cleanOfferJail > 0 || cleanRequestJail > 0
        if (!hasAnyAssets) return state

        val offer = MonopolyTradeOffer(
            id = "tr_${state.revision + 1}",
            fromPlayerId = fromPlayerId,
            toPlayerId = toPlayerId,
            offerSpaces = cleanOfferSpaces,
            requestSpaces = cleanRequestSpaces,
            offerCash = cleanOfferCash,
            requestCash = cleanRequestCash,
            offerJailCards = cleanOfferJail,
            requestJailCards = cleanRequestJail,
            status = "PENDING",
        )
        val next = state.copy(pendingTrade = offer, revision = state.revision + 1)
        return appendLog(
            next,
            en = "${from.name} proposed a trade to ${to.name}.",
            fa = "${from.name} پیشنهاد معامله به ${to.name} ارسال کرد.",
            actorId = fromPlayerId,
        )
    }

    fun respondToTrade(state: MonopolyGameState, responderId: String, accept: Boolean): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER || state.phaseEnum() == MonopolyPhase.AUCTION) return state
        val trade = state.pendingTrade ?: return state
        if (trade.status != "PENDING") return state
        if (responderId != trade.toPlayerId && responderId != trade.fromPlayerId) return state

        val from = state.playerById(trade.fromPlayerId) ?: return state.copy(pendingTrade = null)
        val to = state.playerById(trade.toPlayerId) ?: return state.copy(pendingTrade = null)

        if (!accept || responderId == trade.fromPlayerId) {
            val next = state.copy(pendingTrade = null, revision = state.revision + 1)
            return appendLog(
                next,
                en = if (responderId == trade.fromPlayerId) "${from.name} withdrew the trade offer."
                else "${to.name} declined ${from.name}'s trade offer.",
                fa = if (responderId == trade.fromPlayerId) "${from.name} پیشنهاد معامله را لغو کرد."
                else "${to.name} پیشنهاد معامله ${from.name} را رد کرد.",
                actorId = responderId,
            )
        }

        // Re-validate assets atomically
        val valid = from.cash >= trade.offerCash &&
            to.cash >= trade.requestCash &&
            from.getOutOfJailCards >= trade.offerJailCards &&
            to.getOutOfJailCards >= trade.requestJailCards &&
            trade.offerSpaces.all { canTradeProperty(state, from.id, it) } &&
            trade.requestSpaces.all { canTradeProperty(state, to.id, it) }
        if (!valid) {
            return state.copy(pendingTrade = null, revision = state.revision + 1)
        }

        val updatedProps = state.properties.toMutableMap()
        for (idx in trade.offerSpaces) {
            val p = updatedProps[idx] ?: continue
            updatedProps[idx] = p.copy(ownerId = to.id)
        }
        for (idx in trade.requestSpaces) {
            val p = updatedProps[idx] ?: continue
            updatedProps[idx] = p.copy(ownerId = from.id)
        }

        val offeredDecks = from.jailCardDecks.take(trade.offerJailCards)
        val requestedDecks = to.jailCardDecks.take(trade.requestJailCards)
        var next = updatePlayer(state, from.id) {
            it.copy(
                cash = it.cash - trade.offerCash + trade.requestCash,
                getOutOfJailCards = it.getOutOfJailCards - trade.offerJailCards + trade.requestJailCards,
                jailCardDecks = it.jailCardDecks.drop(offeredDecks.size) + requestedDecks,
                tradesCompleted = it.tradesCompleted + 1,
            )
        }
        next = updatePlayer(next, to.id) {
            it.copy(
                cash = it.cash - trade.requestCash + trade.offerCash,
                getOutOfJailCards = it.getOutOfJailCards - trade.requestJailCards + trade.offerJailCards,
                jailCardDecks = it.jailCardDecks.drop(requestedDecks.size) + offeredDecks,
                tradesCompleted = it.tradesCompleted + 1,
            )
        }.copy(
            properties = updatedProps,
            pendingTrade = null,
            revision = state.revision + 1,
        )
        val offeredPartsEn = buildList {
            if (trade.offerSpaces.isNotEmpty()) add(trade.offerSpaces.joinToString(", ") { MonopolyBoardData.space(it).nameEn })
            if (trade.offerCash > 0) add("$${trade.offerCash}")
            if (trade.offerJailCards > 0) add("${trade.offerJailCards} Jail Card")
        }.joinToString(" + ").ifEmpty { "—" }
        val requestedPartsEn = buildList {
            if (trade.requestSpaces.isNotEmpty()) add(trade.requestSpaces.joinToString(", ") { MonopolyBoardData.space(it).nameEn })
            if (trade.requestCash > 0) add("$${trade.requestCash}")
            if (trade.requestJailCards > 0) add("${trade.requestJailCards} Jail Card")
        }.joinToString(" + ").ifEmpty { "—" }

        val offeredPartsFa = buildList {
            if (trade.offerSpaces.isNotEmpty()) add(trade.offerSpaces.joinToString("، ") { MonopolyBoardData.space(it).nameFa })
            if (trade.offerCash > 0) add("$${trade.offerCash}")
            if (trade.offerJailCards > 0) add("${trade.offerJailCards} کارت آزادی")
        }.joinToString(" + ").ifEmpty { "—" }
        val requestedPartsFa = buildList {
            if (trade.requestSpaces.isNotEmpty()) add(trade.requestSpaces.joinToString("، ") { MonopolyBoardData.space(it).nameFa })
            if (trade.requestCash > 0) add("$${trade.requestCash}")
            if (trade.requestJailCards > 0) add("${trade.requestJailCards} کارت آزادی")
        }.joinToString(" + ").ifEmpty { "—" }

        val withTx = appendTransaction(
            state = next,
            kind = MonopolyTransactionKind.TRADE,
            actorId = from.id,
            counterpartyId = to.id,
            spaceIndices = (trade.offerSpaces + trade.requestSpaces).distinct(),
            amount = trade.offerCash + trade.requestCash,
            summaryEn = "${from.name} ⇄ ${to.name} trade closed",
            summaryFa = "معامله ${from.name} ⇄ ${to.name} انجام شد",
            detailEn = "$offeredPartsEn ⇄ $requestedPartsEn",
            detailFa = "$offeredPartsFa ⇄ $requestedPartsFa",
        )
        return appendLog(
            withTx,
            en = "Deal closed! ${from.name} and ${to.name} exchanged deeds & cash.",
            fa = "معامله انجام شد! ${from.name} و ${to.name} سند و وجه نقد مبادله کردند.",
            actorId = responderId,
        )
    }

    // -------------------------------------------------------------------------
    // Debt Recovery, Bankruptcy & Turn Progression
    // -------------------------------------------------------------------------

    fun settlePendingDebt(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.DEBT_RECOVERY) return state
        val debt = state.pendingDebt ?: return state
        if (debt.debtorId != playerId) return state
        val debtor = state.playerById(playerId) ?: return state
        val payEachOthers = if (debt.payEachOtherAmount > 0) {
            state.activeNonBankruptPlayers.filter { it.id != playerId }
        } else {
            emptyList()
        }
        val effectiveAmount = if (debt.payEachOtherAmount > 0) {
            payEachOthers.size * debt.payEachOtherAmount
        } else {
            debt.amount
        }
        if (debtor.cash < effectiveAmount) return state

        var next = updatePlayer(state, playerId) { it.copy(cash = it.cash - effectiveAmount) }
        if (debt.payEachOtherAmount > 0) {
            for (other in payEachOthers) {
                next = updatePlayer(next, other.id) {
                    it.copy(cash = it.cash + debt.payEachOtherAmount)
                }
            }
            next = appendTransaction(
                state = next,
                kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                actorId = playerId,
                amount = effectiveAmount,
                summaryEn = "${debtor.name} paid $${debt.payEachOtherAmount} to each player",
                summaryFa = "${debtor.name} مبلغ ${debt.payEachOtherAmount} دلار به هر بازیکن پرداخت کرد",
                detailEn = debt.reasonEn,
                detailFa = debt.reasonFa,
            )
        } else if (debt.creditorId != null) {
            next = updatePlayer(next, debt.creditorId) {
                it.copy(
                    cash = it.cash + effectiveAmount,
                    rentCollected = if (debt.isRentDebt) it.rentCollected + effectiveAmount else it.rentCollected,
                )
            }
            if (!debt.isRentDebt) {
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = playerId,
                    counterpartyId = debt.creditorId,
                    amount = effectiveAmount,
                    summaryEn = "${debtor.name} settled $$effectiveAmount (${debt.reasonEn})",
                    summaryFa = "${debtor.name} مبلغ $effectiveAmount دلار تسویه کرد (${debt.reasonFa})",
                    detailEn = debt.reasonEn,
                    detailFa = debt.reasonFa,
                )
            }
        } else {
            if (next.config.freeParkingJackpotEnabled) {
                next = next.copy(freeParkingPot = next.freeParkingPot + effectiveAmount)
            }
            next = appendTransaction(
                state = next,
                kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                actorId = playerId,
                amount = effectiveAmount,
                summaryEn = "${debtor.name} paid $$effectiveAmount to Bank (${debt.reasonEn})",
                summaryFa = "${debtor.name} مبلغ $effectiveAmount دلار به بانک پرداخت کرد (${debt.reasonFa})",
                detailEn = debt.reasonEn,
                detailFa = debt.reasonFa,
            )
        }
        next = next.copy(
            pendingDebt = null,
            phase = debt.returnPhase,
            revision = state.revision + 1,
        )
        val logged = appendLog(
            next,
            en = "${debtor.name} settled debt of $$effectiveAmount (${debt.reasonEn}).",
            fa = "${debtor.name} بدهی $effectiveAmount دلاری (${debt.reasonFa}) را تسویه کرد.",
            actorId = playerId,
        )
        val afterQueue = advanceCollectFromEachQueue(logged, debt)
        if (afterQueue.pendingDebt != null) {
            return afterQueue
        }
        return if (debt.pendingMoveSteps > 0) {
            movePlayerBySteps(afterQueue, playerId, debt.pendingMoveSteps, allowExtraRoll = false)
        } else {
            afterQueue
        }
    }

    private fun advanceCollectFromEachQueue(
        state: MonopolyGameState,
        completedDebt: MonopolyDebtState?,
    ): MonopolyGameState {
        val debt = completedDebt ?: return state
        val creditorId = debt.creditorId ?: return state
        if (debt.remainingCollectDebtorIds.isEmpty() || state.phaseEnum() == MonopolyPhase.GAME_OVER) return state
        var next = state
        val remaining = debt.remainingCollectDebtorIds.toMutableList()
        while (remaining.isNotEmpty()) {
            val nextDebtorId = remaining.removeAt(0)
            val debtor = next.playerById(nextDebtorId) ?: continue
            if (debtor.bankrupt) continue
            if (debtor.cash >= debt.amount) {
                next = updatePlayer(next, nextDebtorId) { it.copy(cash = it.cash - debt.amount) }
                next = updatePlayer(next, creditorId) { it.copy(cash = it.cash + debt.amount) }
                val creditorName = next.playerById(creditorId)?.name ?: "Player"
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = nextDebtorId,
                    counterpartyId = creditorId,
                    amount = debt.amount,
                    summaryEn = "${debtor.name} paid $${debt.amount} to $creditorName",
                    summaryFa = "${debtor.name} مبلغ ${debt.amount} دلار به $creditorName پرداخت کرد",
                    detailEn = debt.reasonEn,
                    detailFa = debt.reasonFa,
                )
                next = appendLog(
                    next,
                    en = "${debtor.name} paid $${debt.amount} to $creditorName (${debt.reasonEn}).",
                    fa = "${debtor.name} مبلغ ${debt.amount} دلار به $creditorName پرداخت کرد (${debt.reasonFa}).",
                    actorId = nextDebtorId,
                )
            } else {
                return next.copy(
                    phase = MonopolyPhase.DEBT_RECOVERY.name,
                    pendingDebt = MonopolyDebtState(
                        debtorId = nextDebtorId,
                        creditorId = creditorId,
                        amount = debt.amount,
                        reasonEn = debt.reasonEn,
                        reasonFa = debt.reasonFa,
                        returnPhase = debt.returnPhase,
                        remainingCollectDebtorIds = remaining.toList(),
                    ),
                )
            }
        }
        return next
    }

    fun declareBankruptcy(state: MonopolyGameState, playerId: String): MonopolyGameState {
        val currentPhase = state.phaseEnum()
        if (currentPhase == MonopolyPhase.GAME_OVER) return state
        if (currentPhase == MonopolyPhase.AUCTION || state.activeAuction != null) return state
        val debtor = state.playerById(playerId) ?: return state
        if (debtor.bankrupt) return state
        // Bankruptcy requires an active pending debt belonging to this debtor that they cannot pay in cash.
        val debt = state.pendingDebt?.takeIf { it.debtorId == playerId } ?: return state
        val payEachOthers = if (debt.payEachOtherAmount > 0) {
            state.activeNonBankruptPlayers.filter { it.id != playerId }
        } else {
            emptyList()
        }
        val effectiveDebtAmount = if (debt.payEachOtherAmount > 0) {
            payEachOthers.size * debt.payEachOtherAmount
        } else {
            debt.amount
        }
        if (debtor.cash >= effectiveDebtAmount || calculateLiquidationValue(state, playerId) >= effectiveDebtAmount) return state
        val creditorId = debt.creditorId ?: if (debt.payEachOtherAmount > 0 && payEachOthers.size == 1) {
            payEachOthers.first().id
        } else {
            null
        }

        val updatedProps = state.properties.toMutableMap()
        var bankHouses = state.bankHousesRemaining
        var bankHotels = state.bankHotelsRemaining
        var liquidatedCash = debtor.cash.coerceAtLeast(0)
        var mortgageTransferFeeTotal = 0
        val ownedIndices = mutableListOf<Int>()

        for ((idx, prop) in state.properties) {
            if (prop.ownerId != playerId) continue
            ownedIndices.add(idx)
            val spec = MonopolyBoardData.space(idx)
            if (prop.buildingLevel > 0) {
                liquidatedCash += prop.buildingLevel * (spec.houseCost / 2)
                if (prop.buildingLevel == 5) {
                    bankHotels = (bankHotels + 1).coerceAtMost(MonopolyBoardData.MAX_BANK_HOTELS)
                } else {
                    bankHouses = (bankHouses + prop.buildingLevel).coerceAtMost(MonopolyBoardData.MAX_BANK_HOUSES)
                }
            }
            updatedProps[idx] = if (creditorId != null) {
                if (prop.mortgaged) {
                    mortgageTransferFeeTotal += ((spec.mortgageValue * 0.10).toInt()).coerceAtLeast(1)
                }
                prop.copy(ownerId = creditorId, buildingLevel = 0)
            } else {
                // Official Monopoly rules: Bank cancels mortgages before auctioning bankrupted deeds.
                prop.copy(ownerId = null, buildingLevel = 0, mortgaged = false)
            }
        }

        val returnedChanceCards = if (creditorId == null) {
            debtor.jailCardDecks.count { it == MonopolyCardDeck.CHANCE.name }
        } else {
            0
        }
        val returnedChestCards = if (creditorId == null) {
            debtor.jailCardDecks.count { it == MonopolyCardDeck.COMMUNITY_CHEST.name } +
                (debtor.getOutOfJailCards - debtor.jailCardDecks.size).coerceAtLeast(0)
        } else {
            0
        }

        var next = updatePlayer(state, playerId) {
            it.copy(cash = 0, bankrupt = true, inJail = false, getOutOfJailCards = 0, jailCardDecks = emptyList())
        }.copy(
            properties = updatedProps,
            bankHousesRemaining = bankHouses,
            bankHotelsRemaining = bankHotels,
            chanceDeck = if (returnedChanceCards > 0) {
                state.chanceDeck + List(returnedChanceCards) { "ch_jail_free" }
            } else {
                state.chanceDeck
            },
            communityChestDeck = if (returnedChestCards > 0) {
                state.communityChestDeck + List(returnedChestCards) { "cc_jail_free" }
            } else {
                state.communityChestDeck
            },
            pendingDebt = null,
            phase = debt.returnPhase,
            pendingTrade = state.pendingTrade?.takeIf {
                it.fromPlayerId != playerId && it.toPlayerId != playerId
            },
            extraRollPending = false,
            consecutiveDoubles = 0,
            revision = state.revision + 1,
        )

        var remainingPayEachBalances: Map<String, Int> = emptyMap()
        if (creditorId != null) {
            val creditorBefore = next.playerById(creditorId)
            val paidTransferFee = if (creditorBefore != null && mortgageTransferFeeTotal > 0) {
                mortgageTransferFeeTotal.coerceAtMost((creditorBefore.cash + liquidatedCash).coerceAtLeast(0))
            } else {
                0
            }
            next = updatePlayer(next, creditorId) {
                it.copy(
                    cash = (it.cash + liquidatedCash - paidTransferFee).coerceAtLeast(0),
                    getOutOfJailCards = it.getOutOfJailCards + debtor.getOutOfJailCards,
                    jailCardDecks = it.jailCardDecks + debtor.jailCardDecks,
                    rentCollected = if (debt.isRentDebt) it.rentCollected + liquidatedCash else it.rentCollected,
                )
            }
            if (!debt.isRentDebt && liquidatedCash > 0) {
                val creditorName = next.playerById(creditorId)?.name ?: "Creditor"
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = playerId,
                    counterpartyId = creditorId,
                    amount = liquidatedCash,
                    summaryEn = "${debtor.name} bankruptcy settled $$liquidatedCash to $creditorName",
                    summaryFa = "تسویه ورشکستگی ${debtor.name} به مبلغ $liquidatedCash دلار به $creditorName",
                    detailEn = debt.reasonEn,
                    detailFa = debt.reasonFa,
                )
            }
            if (paidTransferFee > 0) {
                if (next.config.freeParkingJackpotEnabled) {
                    next = next.copy(freeParkingPot = next.freeParkingPot + paidTransferFee)
                }
                val creditorName = next.playerById(creditorId)?.name ?: "Creditor"
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = creditorId,
                    counterpartyId = playerId,
                    amount = paidTransferFee,
                    summaryEn = "$creditorName paid $$paidTransferFee mortgage transfer fee",
                    summaryFa = "$creditorName کارمزد انتقال رهن ($paidTransferFee دلار) پرداخت کرد",
                    detailEn = "10% transfer fee on inherited mortgaged deeds",
                    detailFa = "کارمزد ۱۰٪ انتقال اسناد در رهن",
                )
            }
            val creditorName = next.playerById(creditorId)?.name ?: "Creditor"
            next = appendLog(
                next,
                en = if (paidTransferFee > 0) {
                    "${debtor.name} declared bankruptcy! All assets transferred to $creditorName ($$paidTransferFee mortgage transfer fee paid)."
                } else {
                    "${debtor.name} declared bankruptcy! All assets transferred to $creditorName."
                },
                fa = if (paidTransferFee > 0) {
                    "${debtor.name} ورشکست شد! تمام دارایی‌ها به $creditorName منتقل شد (کارمزد انتقال رهن $paidTransferFee دلار)."
                } else {
                    "${debtor.name} ورشکست شد! تمام دارایی‌ها به $creditorName منتقل شد."
                },
                actorId = playerId,
            )
        } else if (debt.payEachOtherAmount > 0 && payEachOthers.isNotEmpty()) {
            val initialBalances = payEachOthers.associate { it.id to debt.payEachOtherAmount }
            val (distributedState, remainingBalances, totalDisbursed) = distributePayEachProceeds(
                state = next,
                pool = liquidatedCash,
                creditorBalances = initialBalances,
            )
            next = distributedState
            remainingPayEachBalances = remainingBalances
            if (totalDisbursed > 0) {
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = playerId,
                    amount = totalDisbursed,
                    summaryEn = "${debtor.name} bankruptcy paid $$totalDisbursed to ${payEachOthers.size} owed players",
                    summaryFa = "ورشکستگی ${debtor.name} مبلغ $totalDisbursed دلار به ${payEachOthers.size} طلبکار پرداخت کرد",
                    detailEn = debt.reasonEn,
                    detailFa = debt.reasonFa,
                )
            }
            next = appendLog(
                next,
                en = if (totalDisbursed > 0) {
                    "${debtor.name} declared bankruptcy! $$totalDisbursed distributed across ${payEachOthers.size} owed players."
                } else {
                    "${debtor.name} declared bankruptcy owing ${payEachOthers.size} players (${debt.reasonEn})."
                },
                fa = if (totalDisbursed > 0) {
                    "${debtor.name} ورشکست شد! مبلغ $totalDisbursed دلار بین ${payEachOthers.size} بازیکن طلبکار تقسیم شد."
                } else {
                    "${debtor.name} در برابر ${payEachOthers.size} بازیکن طلبکار ورشکست شد (${debt.reasonFa})."
                },
                actorId = playerId,
            )
        } else {
            if (liquidatedCash > 0) {
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = playerId,
                    amount = liquidatedCash,
                    summaryEn = "${debtor.name} bankruptcy surrendered $$liquidatedCash to Bank",
                    summaryFa = "ورشکستگی ${debtor.name} مبلغ $liquidatedCash دلار به بانک تسلیم شد",
                    detailEn = debt.reasonEn,
                    detailFa = debt.reasonFa,
                )
            }
            next = appendLog(
                next,
                en = "${debtor.name} declared bankruptcy to the Bank!",
                fa = "${debtor.name} در برابر بانک ورشکست شد!",
                actorId = playerId,
            )
        }

        // Check for last surviving player
        val survivors = next.activeNonBankruptPlayers
        if (survivors.size <= 1) {
            val winner = survivors.firstOrNull()
            next = next.copy(
                phase = MonopolyPhase.GAME_OVER.name,
                winnerId = winner?.id,
            )
            return appendLog(
                next,
                en = "${winner?.name ?: "Tycoon"} stands alone as the Atlantic City Mogul!",
                fa = "${winner?.name ?: "برنده"} به‌عنوان سلطان آتلانتیک سیتی پیروز شد!",
                actorId = winner?.id,
            )
        }

        // If bankrupted to Bank or Pay-Each creditors and properties existed + auctions enabled -> auction them off
        if (creditorId == null && ownedIndices.isNotEmpty() && next.config.auctionsEnabled) {
            val sorted = ownedIndices.sorted()
            return startAuction(
                state = next,
                spaceIndex = sorted.first(),
                initiatorPlayerId = null,
                isBankruptcyLiquidation = true,
                pendingSpaces = sorted.drop(1),
                postLiquidationReturnPhase = debt.returnPhase,
                postLiquidationDebtorWasActive = state.activePlayer?.id == playerId,
                postLiquidationCollectCreditorId = debt.creditorId,
                postLiquidationCollectAmount = debt.amount,
                postLiquidationCollectReasonEn = debt.reasonEn,
                postLiquidationCollectReasonFa = debt.reasonFa,
                postLiquidationRemainingCollectDebtorIds = debt.remainingCollectDebtorIds,
                payEachCreditorBalances = remainingPayEachBalances,
            )
        }

        val afterQueue = advanceCollectFromEachQueue(next, debt)
        if (afterQueue.pendingDebt != null) {
            return afterQueue
        }
        return if (state.activePlayer?.id == playerId) {
            advanceToNextPlayer(afterQueue)
        } else {
            if (afterQueue.phaseEnum() == MonopolyPhase.DEBT_RECOVERY) {
                afterQueue.copy(phase = debt.returnPhase)
            } else {
                afterQueue
            }
        }
    }

    fun endTurn(state: MonopolyGameState, playerId: String): MonopolyGameState {
        if (state.phaseEnum() != MonopolyPhase.MANAGE_TURN) return state
        val active = state.activePlayer ?: return state
        if (active.id != playerId) return state
        return advanceToNextPlayer(state)
    }

    fun concludeMatchByNetWorth(state: MonopolyGameState): MonopolyGameState {
        if (state.phaseEnum() == MonopolyPhase.GAME_OVER) return state
        val ranked = rankPlayers(state)
        val winner = ranked.firstOrNull()
        val next = state.copy(
            phase = MonopolyPhase.GAME_OVER.name,
            winnerId = winner?.id,
            activeAuction = null,
            pendingDebt = null,
            pendingTrade = null,
            revision = state.revision + 1,
        )
        return appendLog(
            next,
            en = "Match concluded! ${winner?.name ?: "Champion"} wins by Net Worth ($${calculateNetWorth(next, winner?.id ?: "")}).",
            fa = "مسابقه پایان یافت! ${winner?.name ?: "قهرمان"} با بیشترین دارایی خالص پیروز شد.",
            actorId = winner?.id,
        )
    }

    // -------------------------------------------------------------------------
    // Internal Helpers
    // -------------------------------------------------------------------------

    private fun distributePayEachProceeds(
        state: MonopolyGameState,
        pool: Int,
        creditorBalances: Map<String, Int>,
    ): Triple<MonopolyGameState, Map<String, Int>, Int> {
        val activeCreditors = creditorBalances.filter { (id, owed) ->
            owed > 0 && state.playerById(id)?.bankrupt == false
        }.toMutableMap()
        if (pool <= 0 || activeCreditors.isEmpty()) {
            return Triple(state, activeCreditors.toMap(), 0)
        }
        var remainingPool = pool
        val payouts = activeCreditors.keys.associateWith { 0 }.toMutableMap()
        while (remainingPool > 0) {
            val needy = activeCreditors.filterValues { it > 0 }.keys.toList()
            if (needy.isEmpty()) break
            val share = (remainingPool / needy.size).coerceAtLeast(1)
            var paidAny = false
            for (cid in needy) {
                if (remainingPool <= 0) break
                val owed = activeCreditors[cid] ?: 0
                val grant = minOf(owed, share, remainingPool)
                if (grant > 0) {
                    payouts[cid] = (payouts[cid] ?: 0) + grant
                    activeCreditors[cid] = owed - grant
                    remainingPool -= grant
                    paidAny = true
                }
            }
            if (!paidAny) break
        }
        var next = state
        var totalDisbursed = 0
        for ((cid, amount) in payouts) {
            if (amount > 0) {
                next = updatePlayer(next, cid) { it.copy(cash = it.cash + amount) }
                totalDisbursed += amount
            }
        }
        return Triple(next, activeCreditors.filterValues { it > 0 }, totalDisbursed)
    }

    private fun chargePlayer(
        state: MonopolyGameState,
        debtorId: String,
        creditorId: String?,
        amount: Int,
        reasonEn: String,
        reasonFa: String,
        returnPhase: MonopolyPhase,
        addToFreeParking: Boolean,
        isRent: Boolean = false,
    ): MonopolyGameState {
        if (amount <= 0) return state.copy(phase = returnPhase.name)
        val debtor = state.playerById(debtorId) ?: return state
        if (debtor.cash >= amount) {
            var next = updatePlayer(state, debtorId) { it.copy(cash = it.cash - amount) }
            if (creditorId != null) {
                next = updatePlayer(next, creditorId) {
                    it.copy(
                        cash = it.cash + amount,
                        rentCollected = if (isRent) it.rentCollected + amount else it.rentCollected,
                    )
                }
            } else if (addToFreeParking && next.config.freeParkingJackpotEnabled) {
                next = next.copy(freeParkingPot = next.freeParkingPot + amount)
            }
            if (creditorId == null || !isRent) {
                next = appendTransaction(
                    state = next,
                    kind = MonopolyTransactionKind.FEE_SETTLEMENT,
                    actorId = debtorId,
                    counterpartyId = creditorId,
                    amount = amount,
                    summaryEn = "${debtor.name} paid $$amount ($reasonEn)",
                    summaryFa = "${debtor.name} مبلغ $amount دلار پرداخت کرد ($reasonFa)",
                    detailEn = reasonEn,
                    detailFa = reasonFa,
                )
            }
            next = next.copy(phase = returnPhase.name)
            return appendLog(
                next,
                en = "${debtor.name} paid $$amount ($reasonEn).",
                fa = "${debtor.name} مبلغ $amount دلار پرداخت کرد ($reasonFa).",
                actorId = debtorId,
            )
        }

        return enterDebtRecovery(
            state = state,
            debtorId = debtorId,
            creditorId = creditorId,
            amount = amount,
            reasonEn = reasonEn,
            reasonFa = reasonFa,
            returnPhase = returnPhase,
            isRentDebt = isRent,
        )
    }

    private fun enterDebtRecovery(
        state: MonopolyGameState,
        debtorId: String,
        creditorId: String?,
        amount: Int,
        reasonEn: String,
        reasonFa: String,
        returnPhase: MonopolyPhase,
        pendingMoveSteps: Int = 0,
        payEachOtherAmount: Int = 0,
        isRentDebt: Boolean = false,
    ): MonopolyGameState {
        val debtor = state.playerById(debtorId)
        val next = state.copy(
            phase = MonopolyPhase.DEBT_RECOVERY.name,
            pendingDebt = MonopolyDebtState(
                debtorId = debtorId,
                creditorId = creditorId,
                amount = amount,
                reasonEn = reasonEn,
                reasonFa = reasonFa,
                returnPhase = returnPhase.name,
                pendingMoveSteps = pendingMoveSteps,
                payEachOtherAmount = payEachOtherAmount,
                isRentDebt = isRentDebt,
            ),
        )
        return appendLog(
            next,
            en = "${debtor?.name ?: "Player"} owes $$amount ($reasonEn) — raise funds or declare bankruptcy!",
            fa = "${debtor?.name ?: "بازیکن"} مبلغ $amount دلار بدهکار شد ($reasonFa) — نقدینگی تأمین کنید یا اعلام ورشکستگی کنید!",
            actorId = debtorId,
        )
    }

    private fun sendToJail(state: MonopolyGameState, playerId: String): MonopolyGameState {
        val player = state.playerById(playerId) ?: return state
        return updatePlayer(state, playerId) {
            it.copy(position = MonopolyBoardData.JAIL_SPACE, inJail = true, jailTurns = 0)
        }.copy(
            consecutiveDoubles = 0,
            extraRollPending = false,
            movementFromSpace = player.position,
            movementToSpace = MonopolyBoardData.JAIL_SPACE,
            movementPlayerId = playerId,
            movementSeq = state.movementSeq + 1,
            phase = MonopolyPhase.MANAGE_TURN.name,
        )
    }

    private fun nextPhaseAfterAction(state: MonopolyGameState): MonopolyPhase =
        if (state.extraRollPending && state.activePlayer?.inJail != true) {
            MonopolyPhase.ROLL_DICE
        } else {
            MonopolyPhase.MANAGE_TURN
        }

    private fun advanceToNextPlayer(state: MonopolyGameState): MonopolyGameState {
        val count = state.players.size
        if (count == 0) return state
        val survivors = state.activeNonBankruptPlayers
        if (survivors.size <= 1) {
            return state.copy(
                phase = MonopolyPhase.GAME_OVER.name,
                winnerId = survivors.firstOrNull()?.id,
                revision = state.revision + 1,
            )
        }
        var nextIdx = (state.activePlayerIndex + 1) % count
        var wrappedRound = nextIdx <= state.activePlayerIndex
        var guard = 0
        while (state.players[nextIdx].bankrupt && guard < count) {
            val prev = nextIdx
            nextIdx = (nextIdx + 1) % count
            if (nextIdx <= prev) wrappedRound = true
            guard++
        }
        val nextRound = if (wrappedRound) state.roundNumber + 1 else state.roundNumber
        return state.copy(
            activePlayerIndex = nextIdx,
            roundNumber = nextRound,
            phase = MonopolyPhase.ROLL_DICE.name,
            consecutiveDoubles = 0,
            extraRollPending = false,
            lastDrawnCard = null,
            revision = state.revision + 1,
        )
    }

    private fun orderedBiddersStartingAfter(state: MonopolyGameState, initiatorPlayerId: String?): List<String> {
        val active = state.players.filter { !it.bankrupt }
        if (active.isEmpty()) return emptyList()
        val initIdx = active.indexOfFirst { it.id == initiatorPlayerId }
        if (initIdx < 0) return active.map { it.id }
        val rotated = active.drop(initIdx + 1) + active.take(initIdx + 1)
        return rotated.map { it.id }
    }

    private fun nextBidderAfter(bidders: List<String>, currentId: String): String? {
        if (bidders.isEmpty()) return null
        val idx = bidders.indexOf(currentId)
        if (idx < 0) return bidders.first()
        return bidders[(idx + 1) % bidders.size]
    }

    private fun updatePlayer(
        state: MonopolyGameState,
        playerId: String,
        transform: (MonopolyPlayerState) -> MonopolyPlayerState,
    ): MonopolyGameState = state.copy(
        players = state.players.map { if (it.id == playerId) transform(it) else it },
    )

    private fun bumpRevision(state: MonopolyGameState): MonopolyGameState =
        state.copy(revision = state.revision + 1)

    private fun appendTransaction(
        state: MonopolyGameState,
        kind: MonopolyTransactionKind,
        actorId: String,
        counterpartyId: String? = null,
        spaceIndices: List<Int> = emptyList(),
        amount: Int = 0,
        summaryEn: String,
        summaryFa: String,
        detailEn: String = "",
        detailFa: String = "",
    ): MonopolyGameState {
        val seq = (state.transactions.lastOrNull()?.seq ?: 0) + 1
        val record = MonopolyTransactionRecord(
            seq = seq,
            round = state.roundNumber,
            kind = kind.name,
            actorId = actorId,
            counterpartyId = counterpartyId,
            spaceIndices = spaceIndices,
            amount = amount,
            summaryEn = summaryEn,
            summaryFa = summaryFa,
            detailEn = detailEn,
            detailFa = detailFa,
        )
        return state.copy(transactions = (state.transactions + record).takeLast(MAX_TRANSACTIONS))
    }

    private fun appendLog(
        state: MonopolyGameState,
        en: String,
        fa: String,
        actorId: String? = null,
    ): MonopolyGameState {
        val seq = (state.logs.lastOrNull()?.seq ?: 0) + 1
        val entry = MonopolyLogEntry(
            seq = seq,
            round = state.roundNumber,
            textEn = en,
            textFa = fa,
            actorId = actorId,
        )
        return state.copy(logs = (state.logs + entry).takeLast(MAX_LOGS))
    }
}
