package com.example.games.chinatown.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.chinatown.model.ActionTypes
import com.example.games.chinatown.model.BuildingPlacementState
import com.example.games.chinatown.model.BusinessChainSummary
import com.example.games.chinatown.model.BusinessType
import com.example.games.chinatown.model.ChinatownBotDifficulty
import com.example.games.chinatown.model.ChinatownBotPersona
import com.example.games.chinatown.model.GameMode
import com.example.games.chinatown.model.GamePhase
import com.example.games.chinatown.model.GameState
import com.example.games.chinatown.model.LedgerEvent
import com.example.games.chinatown.model.LobbySeat
import com.example.games.chinatown.model.LotState
import com.example.games.chinatown.model.PlayerAction
import com.example.games.chinatown.model.PlayerState
import com.example.games.chinatown.model.StagedBuildPlacement
import com.example.games.chinatown.model.TradeOffer
import com.example.games.chinatown.model.TradeStatus
import kotlin.random.Random

data class RoundQuota(
    val dealLots: Int,
    val keepLots: Int,
    val drawShops: Int,
)

/**
 * Pure, deterministic, host-authoritative Classic 6-Year Chinatown rules engine.
 * Shared identically across Pass-and-Play, Local Nearby (Wi-Fi/Bluetooth), and Live Online modes.
 */
object ChinatownEngine {

    const val STARTING_CASH = 50_000
    const val TOTAL_YEARS = 6

    fun quotaFor(playerCount: Int, year: Int): RoundQuota {
        return when (playerCount.coerceIn(3, 5)) {
            3 -> if (year == 1) RoundQuota(7, 5, 5) else RoundQuota(6, 4, 4)
            4 -> if (year == 1) RoundQuota(6, 4, 4) else RoundQuota(5, 3, 3)
            else -> if (year <= 3) RoundQuota(5, 3, 3) else RoundQuota(4, 2, 2)
        }
    }

    fun payoutFor(businessType: BusinessType, size: Int): Int {
        val clamped = size.coerceIn(1, businessType.maxSize)
        val complete = clamped >= businessType.maxSize
        return if (complete) {
            when (clamped) {
                3 -> 50_000
                4 -> 80_000
                5 -> 110_000
                else -> 140_000
            }
        } else {
            when (clamped) {
                1 -> 10_000
                2 -> 20_000
                3 -> 40_000
                4 -> 60_000
                else -> 80_000
            }
        }
    }

    /**
     * Ensures players entering with the exact same name (case-insensitive) are
     * marked sequentially as "Name 1", "Name 2", ... while leaving unique names unchanged.
     */
    fun deduplicateSeatNames(seats: List<LobbySeat>): List<LobbySeat> =
        PlayerNameUtils.deduplicateNames(
            items = seats,
            nameSelector = { it.name },
            fallbackPrefix = "Player",
            updater = { seat, finalName -> seat.copy(name = finalName) },
        )

    fun rankPlayers(state: GameState): List<PlayerState> = ChinatownDisconnectSupport.rankPlayers(state)

    fun replacePlayerWithBot(
        state: GameState,
        playerId: String,
        reason: String? = null,
        difficulty: ChinatownBotDifficulty = ChinatownBotDifficulty.MEDIUM,
        hostKicked: Boolean = false,
    ): GameState {
        val target = state.playerById(playerId) ?: return state
        if (target.isBot && (!hostKicked || target.hostKicked)) return state
        val updatedPlayers = state.players.mapIndexed { idx, p ->
            if (p.id == playerId) {
                val persona = p.botPersona?.let { ChinatownBotPersona.fromNameSafe(it) }
                    ?: ChinatownBotPersona.forSeat(idx, p.id)
                val initialTrust = p.diplomacyTrust.ifEmpty {
                    state.players.filter { it.id != p.id }.associate { it.id to persona.initialTrust }
                }
                val kicked = hostKicked || p.hostKicked
                p.copy(
                    isBot = true,
                    botDifficulty = difficulty.name,
                    botPersona = persona.name,
                    diplomacyTrust = initialTrust,
                    disconnectedAtEpochMs = null,
                    replacedByBotFromHuman = !kicked,
                    hostKicked = kicked,
                )
            } else p
        }
        val summary = reason ?: if (hostKicked) {
            "${target.name} was removed by the host — Smart Bot took over their empire."
        } else {
            "${target.name} left the table — Smart Bot took over their empire."
        }
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "bot_$playerId"),
            year = state.year,
            summary = summary,
            category = "INFO",
        )
        return state.copy(
            revision = state.revision + 1,
            players = updatedPlayers,
            ledger = (state.ledger + event).takeLast(60),
        )
    }

    fun restoreHumanPlayer(
        state: GameState,
        playerId: String,
    ): GameState {
        val target = state.playerById(playerId) ?: return state
        if (target.hostKicked) return state
        val needsRestore = (target.isBot && target.replacedByBotFromHuman) || target.disconnectedAtEpochMs != null
        if (!needsRestore) return state
        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    isBot = false,
                    disconnectedAtEpochMs = null,
                    replacedByBotFromHuman = false,
                )
            } else p
        }
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "restore_$playerId"),
            year = state.year,
            summary = "${target.name} reconnected and resumed control from Smart Bot.",
            category = "INFO",
        )
        return state.copy(
            revision = state.revision + 1,
            players = updatedPlayers,
            ledger = (state.ledger + event).takeLast(60),
        )
    }

    fun createNewGame(
        sessionId: String,
        mode: GameMode,
        seats: List<LobbySeat>,
        seed: Long = System.currentTimeMillis(),
    ): GameState {
        require(seats.size in 3..5) { "Chinatown requires 3 to 5 players." }
        val rng = Random(seed)
        val normalizedSeats = deduplicateSeatNames(seats)

        val shuffledLots = (1..85).toMutableList().apply { shuffle(rng) }
        val shuffledShops = buildList {
            BusinessType.entries.forEach { type ->
                repeat(type.tileCount) { add(type.name) }
            }
        }.toMutableList().apply { shuffle(rng) }

        val boardLots = ChinatownBoardLayout.lots.associate { spec ->
            spec.lotId.toString() to LotState(lotId = spec.lotId)
        }

        val initialPlayers = normalizedSeats.mapIndexed { idx, seat ->
            val persona = if (seat.isBot) ChinatownBotPersona.forSeat(idx, seat.id) else null
            val initialTrust = if (persona != null) {
                normalizedSeats.filter { it.id != seat.id }.associate { it.id to persona.initialTrust }
            } else {
                emptyMap()
            }
            PlayerState(
                id = seat.id,
                name = seat.name,
                colorIndex = seat.colorIndex,
                cash = STARTING_CASH,
                avatarId = seat.avatarId.takeIf { it in 0..29 } ?: (idx % 30),
                isBot = seat.isBot,
                botDifficulty = if (seat.isBot) ChinatownBotDifficulty.fromNameSafe(seat.botDifficulty).name else null,
                botPersona = persona?.name,
                diplomacyTrust = initialTrust,
            )
        }

        val baseState = GameState(
            sessionId = sessionId,
            mode = mode.name,
            year = 1,
            phase = GamePhase.DEAL_LOTS.name,
            revision = 1,
            players = initialPlayers,
            boardLots = boardLots,
            lotDeck = shuffledLots,
            discardLotDeck = emptyList(),
            shopBag = shuffledShops,
            tradeOffers = emptyList(),
            ledger = listOf(
                LedgerEvent(
                    id = deterministicEventId(1, 1, 0, "start_$sessionId"),
                    year = 1,
                    summary = "Year 1 begins on Mott Street. Each family starts with $50,000.",
                    category = "INFO",
                )
            ),
            activeTurnPlayerIndex = 0,
        )
        return dealLotsForYear(baseState, rng)
    }

    private fun dealLotsForYear(state: GameState, rng: Random = Random.Default): GameState {
        val quota = quotaFor(state.players.size, state.year)
        val deck = state.lotDeck.toMutableList()
        val discards = state.discardLotDeck.toMutableList()

        val updatedPlayers = state.players.map { player ->
            val dealt = mutableListOf<Int>()
            repeat(quota.dealLots) {
                if (deck.isEmpty() && discards.isNotEmpty()) {
                    discards.shuffle(rng)
                    deck.addAll(discards)
                    discards.clear()
                }
                if (deck.isNotEmpty()) {
                    dealt.add(deck.removeAt(0))
                }
            }
            player.copy(
                dealtLotIds = dealt.sorted(),
                pendingKeptLotIds = emptyList(),
                lotSelectionDone = false,
                shopsDrawnThisYear = false,
                doneTrading = false,
                doneBuilding = false,
            )
        }

        return state.copy(
            phase = GamePhase.DEAL_LOTS.name,
            players = updatedPlayers,
            lotDeck = deck,
            discardLotDeck = discards,
            tradeOffers = emptyList(),
            activeTurnPlayerIndex = 0,
        )
    }

    fun applyAction(state: GameState, action: PlayerAction, rng: Random = Random.Default): Result<GameState> {
        return when (action.actionType) {
            ActionTypes.KEEP_LOTS -> handleKeepLots(state, action.senderId, action.keptLotIds)
            ActionTypes.DRAW_SHOPS -> handleDrawShops(state, action.senderId)
            ActionTypes.PROPOSE_TRADE -> {
                val offer = action.tradeOffer
                    ?: return Result.failure(IllegalArgumentException("Missing trade offer payload."))
                handleProposeTrade(state, action.senderId, offer)
            }
            ActionTypes.RESPOND_TRADE -> {
                val offerId = action.tradeOfferId
                    ?: return Result.failure(IllegalArgumentException("Missing tradeOfferId."))
                handleRespondTrade(state, action.senderId, offerId, action.acceptTrade)
            }
            ActionTypes.TOGGLE_DONE_TRADING -> handleToggleDoneTrading(state, action.senderId, action.doneFlag)
            ActionTypes.PLACE_SHOP -> {
                val lotId = action.targetLotId
                    ?: return Result.failure(IllegalArgumentException("Missing targetLotId."))
                val shopType = BusinessType.fromNameSafe(action.shopType)
                    ?: return Result.failure(IllegalArgumentException("Invalid shop type."))
                handlePlaceShop(state, action.senderId, lotId, shopType)
            }
            ActionTypes.UNDO_BUILD -> handleUndoBuild(state, action.senderId, action.targetLotId, action.undoAll)
            ActionTypes.TOGGLE_DONE_BUILDING -> handleToggleDoneBuilding(state, action.senderId, action.doneFlag)
            ActionTypes.ADVANCE_INCOME -> handleAdvanceAfterIncome(state, rng)
            else -> Result.failure(IllegalArgumentException("Unknown action type: ${action.actionType}"))
        }.map { next ->
            next.copy(revision = state.revision + 1)
        }
    }

    private fun handleKeepLots(
        state: GameState,
        playerId: String,
        keptLotIds: List<Int>,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.DEAL_LOTS) {
            return Result.failure(IllegalStateException("Lot selection is only valid during Deal Lots."))
        }
        val player = state.playerById(playerId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        if (player.lotSelectionDone) {
            return Result.failure(IllegalStateException("Player already confirmed kept lots."))
        }

        val quota = quotaFor(state.players.size, state.year)
        val requiredKeep = minOf(quota.keepLots, player.dealtLotIds.size)
        val uniqueKept = keptLotIds.distinct()
        if (uniqueKept.size != requiredKeep || !player.dealtLotIds.containsAll(uniqueKept)) {
            return Result.failure(IllegalArgumentException("Select exactly $requiredKeep dealt lots to keep."))
        }

        val sortedKept = uniqueKept.sorted()
        val discarded = player.dealtLotIds.filterNot { it in sortedKept }

        val stagedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    dealtLotIds = emptyList(),
                    pendingKeptLotIds = sortedKept,
                    lotSelectionDone = true,
                )
            } else p
        }

        val allDone = stagedPlayers.all { it.lotSelectionDone }
        if (!allDone) {
            val waitEvent = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "wait_$playerId"),
                year = state.year,
                summary = "${player.name} finalized their plot selection (hidden until all players confirm).",
                category = "INFO",
            )
            val nextIndex = stagedPlayers.indexOfFirst { !it.lotSelectionDone }.coerceAtLeast(0)
            return Result.success(
                state.copy(
                    players = stagedPlayers,
                    discardLotDeck = state.discardLotDeck + discarded,
                    ledger = (state.ledger + waitEvent).takeLast(60),
                    activeTurnPlayerIndex = nextIndex,
                )
            )
        }

        // Simultaneous reveal once every player has finalized their plot selection
        val updatedBoard = state.boardLots.toMutableMap()
        val revealEvents = mutableListOf<LedgerEvent>()
        val revealedPlayers = stagedPlayers.map { p ->
            val picks = p.pendingKeptLotIds.sorted()
            picks.forEach { lotId ->
                val current = updatedBoard[lotId.toString()] ?: LotState(lotId)
                updatedBoard[lotId.toString()] = current.copy(ownerId = p.id)
            }
            if (picks.isNotEmpty()) {
                revealEvents += LedgerEvent(
                    id = deterministicEventId(state.year, state.revision + 1, state.ledger.size + revealEvents.size, "claim_${p.id}"),
                    year = state.year,
                    summary = "${p.name} claimed plots ${picks.joinToString(", ") { "#$it" }}.",
                    category = "INFO",
                )
            }
            p.copy(pendingKeptLotIds = emptyList())
        }

        // Pass-and-Play UX optimization: skip the separate Draw Shop Tiles step and
        // automatically deal each family's business tiles directly into TRADE phase.
        if (state.modeEnum() == GameMode.PASS_AND_PLAY) {
            val bag = state.shopBag.toMutableList()
            val playersWithShops = revealedPlayers.map { p ->
                val drawn = mutableListOf<String>()
                repeat(quota.drawShops) {
                    if (bag.isNotEmpty()) {
                        drawn.add(bag.removeAt(0))
                    }
                }
                p.copy(
                    shopHand = p.shopHand + drawn,
                    shopsDrawnThisYear = true,
                )
            }
            val autoDrawEvent = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size + revealEvents.size, "autodraw"),
                year = state.year,
                summary = "Year ${state.year}: Each family auto-collected ${quota.drawShops} business tiles. Trading begins!",
                category = "INFO",
            )
            return Result.success(
                state.copy(
                    phase = GamePhase.TRADE.name,
                    players = playersWithShops,
                    boardLots = updatedBoard,
                    shopBag = bag,
                    discardLotDeck = state.discardLotDeck + discarded,
                    ledger = (state.ledger + revealEvents + autoDrawEvent).takeLast(60),
                    activeTurnPlayerIndex = 0,
                )
            )
        }

        return Result.success(
            state.copy(
                phase = GamePhase.DRAW_SHOPS.name,
                players = revealedPlayers,
                boardLots = updatedBoard,
                discardLotDeck = state.discardLotDeck + discarded,
                ledger = (state.ledger + revealEvents).takeLast(60),
                activeTurnPlayerIndex = 0,
            )
        )
    }

    private fun handleDrawShops(state: GameState, playerId: String): Result<GameState> {
        if (state.phaseEnum() != GamePhase.DRAW_SHOPS) {
            return Result.failure(IllegalStateException("Can only draw shop tiles during Draw Shops phase."))
        }
        val player = state.playerById(playerId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        if (player.shopsDrawnThisYear) {
            return Result.failure(IllegalStateException("Player already drew shop tiles this year."))
        }

        val quota = quotaFor(state.players.size, state.year)
        val bag = state.shopBag.toMutableList()
        val drawn = mutableListOf<String>()
        repeat(quota.drawShops) {
            if (bag.isNotEmpty()) {
                drawn.add(bag.removeAt(0))
            }
        }

        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    shopHand = p.shopHand + drawn,
                    shopsDrawnThisYear = true,
                )
            } else p
        }

        val allDrawn = updatedPlayers.all { it.shopsDrawnThisYear }
        val nextIndex = updatedPlayers.indexOfFirst { !it.shopsDrawnThisYear }.coerceAtLeast(0)
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "draw_$playerId"),
            year = state.year,
            summary = "${player.name} drew ${drawn.size} shop tiles from the bag.",
            category = "INFO",
        )

        return Result.success(
            state.copy(
                phase = if (allDrawn) GamePhase.TRADE.name else GamePhase.DRAW_SHOPS.name,
                players = updatedPlayers,
                shopBag = bag,
                ledger = (state.ledger + event).takeLast(60),
                activeTurnPlayerIndex = if (allDrawn) 0 else nextIndex,
            )
        )
    }

    private fun handleProposeTrade(
        state: GameState,
        senderId: String,
        rawOffer: TradeOffer,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.TRADE) {
            return Result.failure(IllegalStateException("Trades can only be proposed during Trade Desk phase."))
        }
        if (rawOffer.fromPlayerId != senderId) {
            return Result.failure(IllegalArgumentException("Offer sender mismatch."))
        }
        if (rawOffer.fromPlayerId == rawOffer.toPlayerId) {
            return Result.failure(IllegalArgumentException("Cannot trade with yourself."))
        }
        val existingIds = state.tradeOffers.mapTo(mutableSetOf()) { it.offerId }
        val uniqueOfferId = rawOffer.offerId
            .takeIf { it.isNotBlank() && it !in existingIds }
            ?: deterministicOfferId(state, existingIds, rawOffer.fromPlayerId, rawOffer.toPlayerId)
        val offer = rawOffer.copy(
            offerId = uniqueOfferId,
            status = TradeStatus.PENDING.name,
            createdYear = state.year,
        )
        validateOfferAssets(state, offer).onFailure { return Result.failure(it) }

        val fromPlayer = state.playerById(offer.fromPlayerId)!!
        val toPlayer = state.playerById(offer.toPlayerId)!!

        // Re-open doneTrading flags when a fresh offer hits the table
        val updatedPlayers = state.players.map { p ->
            if (p.id == offer.fromPlayerId || p.id == offer.toPlayerId) {
                p.copy(doneTrading = false)
            } else p
        }

        // Atomically mark the countered incoming offer as COUNTERED only when countering back to its original proposer
        var didCounterOriginal = false
        val updatedExistingOffers = offer.counteringOfferId?.let { targetOfferId ->
            state.tradeOffers.map { existing ->
                if (existing.offerId == targetOfferId &&
                    existing.status == TradeStatus.PENDING.name &&
                    existing.toPlayerId == senderId &&
                    existing.fromPlayerId == offer.toPlayerId
                ) {
                    didCounterOriginal = true
                    existing.copy(status = TradeStatus.COUNTERED.name)
                } else {
                    existing
                }
            }
        } ?: state.tradeOffers

        val summary = if (didCounterOriginal) {
            "${fromPlayer.name} countered ${toPlayer.name}'s offer."
        } else {
            "${fromPlayer.name} proposed a deal to ${toPlayer.name}."
        }
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "propose_$uniqueOfferId"),
            year = state.year,
            summary = summary,
            category = "TRADE",
        )

        return Result.success(
            state.copy(
                players = updatedPlayers,
                tradeOffers = (updatedExistingOffers + offer).takeLast(40),
                ledger = (state.ledger + event).takeLast(60),
            )
        )
    }

    private fun handleRespondTrade(
        state: GameState,
        responderId: String,
        offerId: String,
        accept: Boolean,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.TRADE) {
            return Result.failure(IllegalStateException("Trades can only be resolved during Trade Desk phase."))
        }
        val offer = state.tradeOffers.firstOrNull { it.offerId == offerId }
            ?: return Result.failure(IllegalArgumentException("Trade offer not found."))
        if (offer.status != TradeStatus.PENDING.name) {
            return Result.failure(IllegalStateException("Trade offer is no longer pending."))
        }

        // Sender can cancel their own pending offer; recipient can accept or decline
        if (responderId == offer.fromPlayerId && !accept) {
            val updatedOffers = state.tradeOffers.map {
                if (it.offerId == offerId) it.copy(status = TradeStatus.CANCELLED.name) else it
            }
            val fromName = state.playerById(offer.fromPlayerId)?.name ?: "Player"
            val toName = state.playerById(offer.toPlayerId)?.name ?: "Player"
            val cancelEvent = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "withdraw_$offerId"),
                year = state.year,
                summary = "$fromName withdrew a trade offer to $toName.",
                category = "TRADE",
            )
            return Result.success(
                state.copy(
                    tradeOffers = updatedOffers,
                    ledger = (state.ledger + cancelEvent).takeLast(60),
                ),
            )
        }

        if (responderId != offer.toPlayerId) {
            return Result.failure(IllegalArgumentException("Only the recipient can respond to this offer."))
        }

        if (!accept) {
            val updatedOffers = state.tradeOffers.map {
                if (it.offerId == offerId) it.copy(status = TradeStatus.DECLINED.name) else it
            }
            val updatedPlayers = ChinatownBotDiplomacy.applyTradeDeclinedTrust(state.players, offer)
            val toPlayer = state.playerById(offer.toPlayerId)?.name ?: "Player"
            val fromPlayer = state.playerById(offer.fromPlayerId)?.name ?: "Player"
            val event = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "decline_$offerId"),
                year = state.year,
                summary = "$toPlayer declined $fromPlayer's offer.",
                category = "TRADE",
            )
            return Result.success(
                state.copy(
                    players = updatedPlayers,
                    tradeOffers = updatedOffers,
                    ledger = (state.ledger + event).takeLast(60),
                )
            )
        }

        // Atomic validation & asset transfer on Accept
        validateOfferAssets(state, offer).onFailure { return Result.failure(it) }

        val updatedBoard = state.boardLots.toMutableMap()
        offer.offeredLots.forEach { lotId ->
            val lot = updatedBoard[lotId.toString()] ?: LotState(lotId)
            updatedBoard[lotId.toString()] = lot.copy(ownerId = offer.toPlayerId)
        }
        offer.requestedLots.forEach { lotId ->
            val lot = updatedBoard[lotId.toString()] ?: LotState(lotId)
            updatedBoard[lotId.toString()] = lot.copy(ownerId = offer.fromPlayerId)
        }

        val updatedPlayers = state.players.map { p ->
            when (p.id) {
                offer.fromPlayerId -> {
                    val remainingHand = removeShopsFromHand(p.shopHand, offer.offeredShops)
                    p.copy(
                        cash = p.cash - offer.offeredCash + offer.requestedCash,
                        shopHand = remainingHand + offer.requestedShops,
                        dealsClosed = p.dealsClosed + 1,
                        cashSpentInTrades = p.cashSpentInTrades + offer.offeredCash,
                    )
                }
                offer.toPlayerId -> {
                    val remainingHand = removeShopsFromHand(p.shopHand, offer.requestedShops)
                    p.copy(
                        cash = p.cash - offer.requestedCash + offer.offeredCash,
                        shopHand = remainingHand + offer.offeredShops,
                        dealsClosed = p.dealsClosed + 1,
                        cashSpentInTrades = p.cashSpentInTrades + offer.requestedCash,
                    )
                }
                else -> p
            }
        }

        val trustedPlayers = ChinatownBotDiplomacy.applyTradeAcceptedTrust(
            players = updatedPlayers,
            fromId = offer.fromPlayerId,
            toId = offer.toPlayerId,
        )
        val tempState = state.copy(players = trustedPlayers, boardLots = updatedBoard)

        // Mark this offer accepted and auto-cancel any conflicting pending offers whose assets moved
        var autoCancelledConflicts = 0
        val updatedOffers = state.tradeOffers.map { existing ->
            when {
                existing.offerId == offerId -> existing.copy(status = TradeStatus.ACCEPTED.name)
                existing.status == TradeStatus.PENDING.name &&
                    validateOfferAssets(tempState, existing).isFailure -> {
                    autoCancelledConflicts += 1
                    existing.copy(status = TradeStatus.CANCELLED.name)
                }
                else -> existing
            }
        }

        val fromName = state.playerById(offer.fromPlayerId)?.name ?: "Player"
        val toName = state.playerById(offer.toPlayerId)?.name ?: "Player"
        val dealSummary = buildTradeSummaryText(fromName, toName, offer)
        val newEvents = buildList {
            add(
                LedgerEvent(
                    id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "accept_$offerId"),
                    year = state.year,
                    summary = dealSummary,
                    category = "TRADE",
                )
            )
            if (autoCancelledConflicts > 0) {
                add(
                    LedgerEvent(
                        id = deterministicEventId(state.year, state.revision + 1, state.ledger.size + 1, "autocancel_$offerId"),
                        year = state.year,
                        summary = "$autoCancelledConflicts conflicting pending offer(s) auto-cancelled after assets changed hands.",
                        category = "TRADE",
                    )
                )
            }
        }

        return Result.success(
            tempState.copy(
                tradeOffers = updatedOffers,
                ledger = (state.ledger + newEvents).takeLast(60),
            )
        )
    }

    private fun handleToggleDoneTrading(
        state: GameState,
        playerId: String,
        done: Boolean,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.TRADE) {
            return Result.failure(IllegalStateException("Not in Trade Desk phase."))
        }
        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) p.copy(doneTrading = done) else p
        }
        val allDone = updatedPlayers.all { it.doneTrading }
        val nextIndex = updatedPlayers.indexOfFirst { !it.doneTrading }.coerceAtLeast(0)

        val cancelledPendingCount = if (allDone) {
            state.tradeOffers.count { it.status == TradeStatus.PENDING.name }
        } else 0
        val nextLedger = if (allDone && cancelledPendingCount > 0) {
            val event = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "closetrade"),
                year = state.year,
                summary = "Trade phase closed ($cancelledPendingCount pending offer(s) cancelled).",
                category = "TRADE",
            )
            (state.ledger + event).takeLast(60)
        } else {
            state.ledger
        }

        val nextState = state.copy(
            phase = if (allDone) GamePhase.BUILD.name else GamePhase.TRADE.name,
            players = updatedPlayers,
            tradeOffers = if (allDone) {
                state.tradeOffers.map {
                    if (it.status == TradeStatus.PENDING.name) it.copy(status = TradeStatus.CANCELLED.name) else it
                }
            } else state.tradeOffers,
            ledger = nextLedger,
            activeTurnPlayerIndex = if (allDone) 0 else nextIndex,
            stagedBuilds = if (allDone) emptyList() else state.stagedBuilds,
        )
        return Result.success(nextState)
    }

    fun canPlaceShop(
        state: GameState,
        playerId: String,
        lotId: Int,
        shopType: BusinessType,
    ): Result<Int> {
        val player = state.playerById(playerId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        if (!player.shopHand.contains(shopType.name)) {
            return Result.failure(IllegalArgumentException("You don't have a ${shopType.displayName} tile in hand."))
        }
        val lot = state.lot(lotId)
        if (lot.ownerId != playerId) {
            return Result.failure(IllegalArgumentException("You must own plot #$lotId to build there."))
        }
        if (lot.businessType != null) {
            return Result.failure(IllegalArgumentException("Plot #$lotId already has a shop built."))
        }

        // Simulate placement and verify resulting connected component does not exceed business maxSize
        val simulatedBoard = state.boardLots.toMutableMap()
        simulatedBoard[lotId.toString()] = lot.copy(businessType = shopType.name)
        val clusterSize = connectedClusterForLot(simulatedBoard, lotId).size
        if (clusterSize > shopType.maxSize) {
            return Result.failure(
                IllegalArgumentException(
                    "${shopType.displayName} cannot exceed ${shopType.maxSize} adjacent plots."
                )
            )
        }
        return Result.success(clusterSize)
    }

    private fun handlePlaceShop(
        state: GameState,
        playerId: String,
        lotId: Int,
        shopType: BusinessType,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.BUILD) {
            return Result.failure(IllegalStateException("Shop placement is only valid during Build phase."))
        }
        val check = canPlaceShop(state, playerId, lotId, shopType)
        val newClusterSize = check.getOrElse { return Result.failure(it) }

        val updatedBoard = state.boardLots.toMutableMap()
        val currentLot = state.lot(lotId)
        updatedBoard[lotId.toString()] = currentLot.copy(businessType = shopType.name)

        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(
                    shopHand = removeShopsFromHand(p.shopHand, listOf(shopType.name)),
                    doneBuilding = false,
                )
            } else p
        }

        val playerName = state.playerById(playerId)?.name ?: "Player"
        val completionNote = if (newClusterSize == shopType.maxSize) {
            " — COMPLETE (${formatUsd(payoutFor(shopType, newClusterSize))}/yr)!"
        } else {
            " (size $newClusterSize/${shopType.maxSize})"
        }
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "build_${playerId}_$lotId"),
            year = state.year,
            summary = "$playerName opened ${shopType.displayName} on #$lotId$completionNote",
            category = "BUILD",
        )

        val otherStaged = state.stagedBuilds.filterNot { it.playerId == playerId }
        val updatedPlacementState = state.buildingPlacementStateFor(playerId)
            .recordPlacement(
                StagedBuildPlacement(
                    playerId = playerId,
                    lotId = lotId,
                    businessType = shopType.name,
                )
            )

        return Result.success(
            state.copy(
                players = updatedPlayers,
                boardLots = updatedBoard,
                ledger = (state.ledger + event).takeLast(60),
                stagedBuilds = otherStaged + updatedPlacementState.recentActions,
            )
        )
    }

    private fun handleUndoBuild(
        state: GameState,
        playerId: String,
        targetLotId: Int?,
        undoAll: Boolean,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.BUILD) {
            return Result.failure(IllegalStateException("Undo is only available during the Build phase."))
        }
        val player = state.playerById(playerId)
            ?: return Result.failure(IllegalArgumentException("Unknown player."))
        if (player.doneBuilding) {
            return Result.failure(IllegalStateException("Building is already finalized — resume building to undo."))
        }

        val placementState = state.buildingPlacementStateFor(playerId)
        if (!placementState.canUndo) {
            return Result.failure(IllegalStateException("No unfinalized shop placements to undo."))
        }

        val otherStaged = state.stagedBuilds.filterNot { it.playerId == playerId }
        val (toRevert, nextPlacementState) = when {
            undoAll -> placementState.recentActions.reversed() to placementState.clear()
            targetLotId != null -> {
                val (removed, updated) = placementState.removeForLot(targetLotId)
                if (removed == null) {
                    return Result.failure(IllegalArgumentException("Plot #$targetLotId is not among your last ${BuildingPlacementState.MAX_UNDO_HISTORY} unfinalized builds."))
                }
                listOf(removed) to updated
            }
            else -> {
                val (popped, updated) = placementState.popLast()
                if (popped == null) {
                    return Result.failure(IllegalStateException("No unfinalized shop placements to undo."))
                }
                listOf(popped) to updated
            }
        }

        val updatedBoard = state.boardLots.toMutableMap()
        val returnedShops = mutableListOf<String>()

        for (placement in toRevert) {
            val lot = updatedBoard[placement.lotId.toString()] ?: continue
            if (lot.ownerId == playerId && lot.businessType == placement.businessType) {
                updatedBoard[placement.lotId.toString()] = lot.copy(businessType = null)
                returnedShops.add(placement.businessType)
            }
        }

        if (returnedShops.isEmpty()) {
            return Result.failure(IllegalStateException("Nothing left to undo."))
        }

        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) {
                p.copy(shopHand = p.shopHand + returnedShops)
            } else p
        }

        val summary = if (toRevert.size == 1) {
            val single = toRevert.first()
            val bizName = BusinessType.fromNameSafe(single.businessType)?.displayName ?: single.businessType
            "${player.name} lifted $bizName from plot #${single.lotId} back to hand."
        } else {
            "${player.name} reset ${toRevert.size} staged shop placements back to hand."
        }

        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "undo_$playerId"),
            year = state.year,
            summary = summary,
            category = "BUILD",
        )

        return Result.success(
            state.copy(
                players = updatedPlayers,
                boardLots = updatedBoard,
                stagedBuilds = otherStaged + nextPlacementState.recentActions,
                ledger = (state.ledger + event).takeLast(60),
            )
        )
    }

    private fun handleToggleDoneBuilding(
        state: GameState,
        playerId: String,
        done: Boolean,
    ): Result<GameState> {
        if (state.phaseEnum() != GamePhase.BUILD) {
            return Result.failure(IllegalStateException("Not in Build phase."))
        }
        val updatedPlayers = state.players.map { p ->
            if (p.id == playerId) p.copy(doneBuilding = done) else p
        }
        val allDone = updatedPlayers.all { it.doneBuilding }
        if (!allDone) {
            val nextIndex = updatedPlayers.indexOfFirst { !it.doneBuilding }.coerceAtLeast(0)
            return Result.success(
                state.copy(
                    players = updatedPlayers,
                    activeTurnPlayerIndex = nextIndex,
                )
            )
        }

        // Transition to INCOME phase and credit yearly earnings immediately
        val chains = computeAllBusinessChains(state.boardLots)
        val incomeByPlayer = chains.groupBy { it.ownerId }
            .mapValues { (_, list) -> list.sumOf { it.payout } }

        val creditedPlayers = updatedPlayers.map { p ->
            val earned = incomeByPlayer[p.id] ?: 0
            p.copy(
                cash = p.cash + earned,
                lastRoundIncome = earned,
            )
        }

        val summaryLines = creditedPlayers.joinToString(" · ") { "${it.name} +${formatUsd(it.lastRoundIncome)}" }
        val event = LedgerEvent(
            id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "income_${state.year}"),
            year = state.year,
            summary = "Year ${state.year} Payouts: $summaryLines",
            category = "INCOME",
        )

        return Result.success(
            state.copy(
                phase = GamePhase.INCOME.name,
                players = creditedPlayers,
                ledger = (state.ledger + event).takeLast(60),
                activeTurnPlayerIndex = 0,
                stagedBuilds = emptyList(),
            )
        )
    }

    private fun handleAdvanceAfterIncome(state: GameState, rng: Random = Random.Default): Result<GameState> {
        if (state.phaseEnum() != GamePhase.INCOME) {
            return Result.failure(IllegalStateException("Not currently in Income phase."))
        }
        if (state.year >= TOTAL_YEARS) {
            val winner = rankPlayers(state).firstOrNull()
            val event = LedgerEvent(
                id = deterministicEventId(state.year, state.revision + 1, state.ledger.size, "gameover"),
                year = state.year,
                summary = "Year 6 concluded! ${winner?.name ?: "Champion"} wins with ${formatUsd(winner?.cash ?: 0)}!",
                category = "INCOME",
            )
            return Result.success(
                state.copy(
                    phase = GamePhase.GAME_OVER.name,
                    ledger = (state.ledger + event).takeLast(60),
                )
            )
        }

        val decayedPlayers = ChinatownBotDiplomacy.decayTrustAtYearEnd(state.players)
        val nextYearState = state.copy(year = state.year + 1, players = decayedPlayers)
        return Result.success(dealLotsForYear(nextYearState, rng))
    }

    fun computeAllBusinessChains(boardLots: Map<String, LotState>): List<BusinessChainSummary> {
        val visited = mutableSetOf<Int>()
        val results = mutableListOf<BusinessChainSummary>()

        for (spec in ChinatownBoardLayout.lots) {
            if (spec.lotId in visited) continue
            val lot = boardLots[spec.lotId.toString()] ?: continue
            val owner = lot.ownerId ?: continue
            val type = BusinessType.fromNameSafe(lot.businessType) ?: continue

            val cluster = connectedClusterForLot(boardLots, spec.lotId)
            visited.addAll(cluster)
            val payout = payoutFor(type, cluster.size)
            results.add(
                BusinessChainSummary(
                    ownerId = owner,
                    businessType = type.name,
                    lotIds = cluster.sorted(),
                    blockId = spec.blockId,
                    complete = cluster.size >= type.maxSize,
                    payout = payout,
                )
            )
        }
        return results
    }

    fun connectedClusterForLot(boardLots: Map<String, LotState>, startLotId: Int): Set<Int> {
        val startLot = boardLots[startLotId.toString()] ?: return emptySet()
        val owner = startLot.ownerId ?: return emptySet()
        val biz = startLot.businessType ?: return emptySet()

        val visited = mutableSetOf<Int>()
        val queue = ArrayDeque<Int>()
        queue.add(startLotId)
        visited.add(startLotId)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (neighborId in ChinatownBoardLayout.neighborsOf(current)) {
                if (neighborId in visited) continue
                val nLot = boardLots[neighborId.toString()] ?: continue
                if (nLot.ownerId == owner && nLot.businessType == biz) {
                    visited.add(neighborId)
                    queue.add(neighborId)
                }
            }
        }
        return visited
    }

    fun projectedIncomeForPlayer(state: GameState, playerId: String): Int {
        return computeAllBusinessChains(state.boardLots)
            .filter { it.ownerId == playerId }
            .sumOf { it.payout }
    }

    fun ownedLotsForPlayer(state: GameState, playerId: String): List<LotState> {
        return ChinatownBoardLayout.lots.mapNotNull { spec ->
            val lot = state.lot(spec.lotId)
            if (lot.ownerId == playerId) lot else null
        }
    }

    private fun validateOfferAssets(state: GameState, offer: TradeOffer): Result<Unit> {
        val from = state.playerById(offer.fromPlayerId)
            ?: return Result.failure(IllegalArgumentException("Sender not found."))
        val to = state.playerById(offer.toPlayerId)
            ?: return Result.failure(IllegalArgumentException("Recipient not found."))

        val hasAnyItems = offer.offeredCash > 0 || offer.offeredLots.isNotEmpty() || offer.offeredShops.isNotEmpty() ||
            offer.requestedCash > 0 || offer.requestedLots.isNotEmpty() || offer.requestedShops.isNotEmpty()
        if (!hasAnyItems) {
            return Result.failure(IllegalArgumentException("Add at least one item or cash amount to propose a deal."))
        }
        if (offer.offeredCash < 0 || offer.requestedCash < 0) {
            return Result.failure(IllegalArgumentException("Cash amounts cannot be negative."))
        }
        if (offer.offeredCash > from.cash) {
            return Result.failure(IllegalArgumentException("${from.name} doesn't have ${formatUsd(offer.offeredCash)}."))
        }
        if (offer.requestedCash > to.cash) {
            return Result.failure(IllegalArgumentException("${to.name} doesn't have ${formatUsd(offer.requestedCash)}."))
        }
        if (offer.offeredLots.any { state.lot(it).ownerId != from.id }) {
            return Result.failure(IllegalArgumentException("${from.name} no longer owns one of the offered lots."))
        }
        if (offer.requestedLots.any { state.lot(it).ownerId != to.id }) {
            return Result.failure(IllegalArgumentException("${to.name} no longer owns one of the requested lots."))
        }
        if (!handContainsAll(from.shopHand, offer.offeredShops)) {
            return Result.failure(IllegalArgumentException("${from.name} no longer holds all offered shop tiles."))
        }
        if (!handContainsAll(to.shopHand, offer.requestedShops)) {
            return Result.failure(IllegalArgumentException("${to.name} no longer holds all requested shop tiles."))
        }
        return Result.success(Unit)
    }

    private fun handContainsAll(hand: List<String>, subset: List<String>): Boolean {
        val counts = hand.groupingBy { it }.eachCount().toMutableMap()
        for (item in subset) {
            val left = counts[item] ?: 0
            if (left <= 0) return false
            counts[item] = left - 1
        }
        return true
    }

    private fun removeShopsFromHand(hand: List<String>, toRemove: List<String>): List<String> {
        val remaining = hand.toMutableList()
        for (item in toRemove) {
            val idx = remaining.indexOf(item)
            if (idx >= 0) remaining.removeAt(idx)
        }
        return remaining
    }

    private fun buildTradeSummaryText(fromName: String, toName: String, offer: TradeOffer): String {
        fun describe(cash: Int, lots: List<Int>, shops: List<String>): String {
            val parts = mutableListOf<String>()
            if (cash > 0) parts.add(formatUsd(cash))
            if (lots.isNotEmpty()) parts.add("Lots ${lots.sorted().joinToString(",") { "#$it" }}")
            if (shops.isNotEmpty()) {
                val shopText = shops.mapNotNull { BusinessType.fromNameSafe(it)?.shortCode }.joinToString(",")
                if (shopText.isNotEmpty()) parts.add("Tiles [$shopText]")
            }
            return if (parts.isEmpty()) "nothing" else parts.joinToString(" + ")
        }
        return "DEAL: $fromName gave ${describe(offer.offeredCash, offer.offeredLots, offer.offeredShops)} to $toName for ${describe(offer.requestedCash, offer.requestedLots, offer.requestedShops)}."
    }

    fun formatUsd(amount: Int): String {
        val absStr = kotlin.math.abs(amount).toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()
        return if (amount < 0) "-$$absStr" else "$$absStr"
    }

    /**
     * Strips hidden decks, bot internals, and non-viewer hands/dealt lots so Nearby P2P
     * broadcasts never leak opponents' private tiles or undealt lot/shop order.
     */
    fun redactStateForViewer(state: GameState, viewerPlayerId: String?): GameState {
        val isGameOver = state.phaseEnum() == GamePhase.GAME_OVER
        val redactedPlayers = state.players.map { p ->
            val canSeePrivate = isGameOver || (viewerPlayerId != null && p.id == viewerPlayerId)
            if (canSeePrivate) {
                p.copy(botPersona = null, diplomacyTrust = emptyMap())
            } else {
                p.copy(
                    botPersona = null,
                    diplomacyTrust = emptyMap(),
                    dealtLotIds = emptyList(),
                    pendingKeptLotIds = emptyList(),
                    shopHand = emptyList(),
                )
            }
        }
        val redactedOffers = state.tradeOffers.filter { offer ->
            isGameOver ||
                offer.status != TradeStatus.PENDING.name ||
                (viewerPlayerId != null && (offer.fromPlayerId == viewerPlayerId || offer.toPlayerId == viewerPlayerId))
        }
        return state.copy(
            players = redactedPlayers,
            tradeOffers = redactedOffers,
            lotDeck = emptyList(),
            discardLotDeck = emptyList(),
            shopBag = emptyList(),
        )
    }

    private fun deterministicEventId(year: Int, revision: Int, seq: Int, salt: String): String {
        val hash = salt.hashCode().toUInt().toString(16)
        return "ct_y${year}_r${revision}_s${seq}_$hash"
    }

    private fun deterministicOfferId(
        state: GameState,
        existingIds: Set<String>,
        fromPlayerId: String,
        toPlayerId: String,
    ): String {
        var counter = state.tradeOffers.size
        while (true) {
            val candidate = "ct_offer_y${state.year}_r${state.revision}_${fromPlayerId}_${toPlayerId}_$counter"
            if (candidate !in existingIds) return candidate
            counter += 1
        }
    }
}
