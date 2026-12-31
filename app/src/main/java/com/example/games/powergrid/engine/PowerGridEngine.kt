package com.example.games.powergrid.engine

import com.example.core.theme.PowerGridPalette
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridActionResult
import com.example.games.powergrid.model.PowerGridAuction
import com.example.games.powergrid.model.PowerGridAuctionEvent
import com.example.games.powergrid.model.PowerGridBureaucracyEvent
import com.example.games.powergrid.model.PowerGridBuildEvent
import com.example.games.powergrid.model.PowerGridFabledCard
import com.example.games.powergrid.model.PowerGridLogEntry
import com.example.games.powergrid.model.PowerGridLogTone
import com.example.games.powergrid.model.PowerGridMap
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridOwnedPlant
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlayer
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridResourceEvent
import com.example.games.powergrid.model.PowerGridRules
import com.example.games.powergrid.model.PowerGridSeatConfig
import com.example.games.powergrid.model.PowerGridPlant
import kotlin.random.Random

/**
 * Pure, deterministic Power Grid rules engine. Every action reduces an immutable
 * [PowerGridMatchState] to a new state and reports a bilingual log entry for the UI.
 */
object PowerGridEngine {
    private const val LOG_LIMIT = 80

    fun createMatch(
        matchId: String,
        seed: Long,
        map: PowerGridMap,
        modules: Set<PowerGridModule> = emptySet(),
        seats: List<PowerGridSeatConfig>,
        fabledCardId: String? = null,
        fixedTurnOrder: List<String>? = null,
    ): PowerGridMatchState {
        require(seats.size in PowerGridRules.MIN_PLAYERS..PowerGridRules.MAX_PLAYERS) {
            "Power Grid needs ${PowerGridRules.MIN_PLAYERS}-${PowerGridRules.MAX_PLAYERS} seats"
        }
        val effectiveSeats = seats.toMutableList()
        if (PowerGridModule.ROBOTS in modules && effectiveSeats.size == 2) {
            effectiveSeats += PowerGridSeatConfig(
                id = "powergrid_robot",
                name = "Robot",
                avatarId = 29,
                colorHex = PowerGridPalette.SEAT_COLOR_HEX[5],
                isBot = true,
                botLevel = 3,
            )
        }
        val spec = PowerGridMapCatalog.specFor(map)
        val rules = spec.rules
        val fabledCard: PowerGridFabledCard? = if (PowerGridModule.FABLED in modules) {
            PowerGridPlantCatalog.fabledCardById(fabledCardId)
                ?: PowerGridPlantCatalog.fabledCards[
                    ((seed ushr 1).toInt() and Int.MAX_VALUE) % PowerGridPlantCatalog.fabledCards.size
                ]
        } else {
            null
        }
        val startingMoney = rules.startingMoney + (fabledCard?.startingMoneyDelta ?: 0)
        val players = effectiveSeats.map { seat ->
            PowerGridPlayer(
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                botLevel = seat.botLevel,
                money = startingMoney,
            )
        }
        val deck = PowerGridPlantCatalog.buildDeck(map, modules, seed)
        val workspace = PowerGridMarketWorkspace(
            deck = deck,
            current = emptyList(),
            future = emptyList(),
            step = 1,
            pendingStep3 = false,
            rules = rules,
        )
        workspace.sortAndFill()
        val resourceSlots = PowerGridMarket.initialResourceSlots(map, modules, fabledCard)
        val playerIds = players.map { it.id }
        val turnOrder = fixedTurnOrder
            ?.filter { it in playerIds }
            ?.distinct()
            ?.let { fixed -> fixed + playerIds.filter { it !in fixed } }
            ?: playerIds.shuffled(Random(seed))
        val activeRegions = selectContiguousActiveRegions(map, players.size)
        val base = PowerGridMatchState(
            matchId = matchId,
            seed = seed,
            map = map,
            modules = modules,
            fabledCardId = fabledCard?.id,
            players = players,
            turnOrder = turnOrder,
            round = 1,
            step = workspace.step,
            phase = PowerGridPhase.AUCTION,
            phasePlayerIndex = 0,
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            resourceSlots = resourceSlots,
            pendingStep3 = workspace.pendingStep3,
            activeRegionIndices = activeRegions,
        )
        val withLog = appendLog(
            base,
            "Round 1 opens on ${map.titleEn}.",
            "دور ۱ در نقشه ${map.titleFa} آغاز شد.",
            PowerGridLogTone.SYSTEM,
        )
        return if (fabledCard != null) {
            appendLog(
                withLog,
                "Fabled chapter: ${fabledCard.titleEn}.",
                "فصل افسانه‌ای: ${fabledCard.titleFa}.",
                PowerGridLogTone.SYSTEM,
            )
        } else {
            withLog
        }
    }

    fun activeFabledCard(state: PowerGridMatchState): com.example.games.powergrid.model.PowerGridFabledCard? =
        if (PowerGridModule.FABLED in state.modules) {
            PowerGridPlantCatalog.fabledCardById(state.fabledCardId)
        } else {
            null
        }

    fun minBidFor(state: PowerGridMatchState, plant: PowerGridPlant): Int {
        val rules = PowerGridMapCatalog.specFor(state.map).rules
        val nuclear = if (plant.type == com.example.games.powergrid.model.PowerGridPlantType.URANIUM) {
            rules.nuclearAuctionDiscount
        } else {
            0
        }
        val fabled = activeFabledCard(state)?.auctionDiscount ?: 0
        return (plant.number - nuclear - fabled).coerceAtLeast(1)
    }

    fun applyAction(state: PowerGridMatchState, action: PowerGridAction): PowerGridActionResult {
        if (state.phase == PowerGridPhase.GAME_OVER) {
            return fail(state, "The match is already over.")
        }
        val player = state.playerById(action.playerId)
            ?: return fail(state, "Unknown player: ${action.playerId}")
        if (state.pendingDiscardPlayerId != null && action !is PowerGridAction.DiscardPlant) {
            return fail(state, "Choose a power plant to discard before continuing.")
        }
        return when (action) {
            is PowerGridAction.StartAuction -> startAuction(state, action)
            is PowerGridAction.RaiseBid -> raiseBid(state, action)
            is PowerGridAction.PassBid -> passBid(state, action)
            is PowerGridAction.PassAuction -> passAuction(state, action)
            is PowerGridAction.DiscardPlant -> discardPlant(state, action)
            is PowerGridAction.BuyResources -> buyResources(state, action)
            is PowerGridAction.SkipBuy -> skipBuy(state, action)
            is PowerGridAction.BuildCity -> buildCity(state, action)
            is PowerGridAction.EndBuildTurn -> endBuildTurn(state, action)
            is PowerGridAction.ResolveBureaucracy -> resolveBureaucracy(state, action.playerId, customPlan = null, fuelBurnByPlant = emptyMap())
            is PowerGridAction.ProduceElectricity -> {
                val (plan, error) = PowerGridNetwork.validateCustomPowerPlan(
                    player = player,
                    activatedPlantIds = action.activatedPlantIds,
                    fuelBurnByPlant = action.fuelBurnByPlant,
                    poweredCitiesOverride = action.poweredCitiesOverride,
                )
                if (plan == null) fail(state, error ?: "Invalid power production selection.")
                else resolveBureaucracy(state, action.playerId, customPlan = plan, fuelBurnByPlant = action.fuelBurnByPlant)
            }
            is PowerGridAction.UseEspionage -> useEspionage(state, player)
            is PowerGridAction.BuySubstation -> buySubstation(state, action)
            is PowerGridAction.BuyStorageToken -> buyStorageToken(state, action)
            is PowerGridAction.BuyShare -> buyShare(state, player)
        }
    }

    private fun selectContiguousActiveRegions(map: PowerGridMap, playerCount: Int): Set<Int> {
        val graph = PowerGridMapGraph.forMap(map)
        val totalRegions = graph.spec.regions.size
        if (totalRegions <= 1) return graph.spec.regions.map { it.index }.toSet()
        val targetCount = when (playerCount) {
            2, 3 -> 3
            4 -> 4
            else -> 5
        }.coerceAtMost(totalRegions)
        if (targetCount >= totalRegions) return graph.spec.regions.map { it.index }.toSet()
        val regionAdj = mutableMapOf<Int, MutableSet<Int>>()
        graph.spec.regions.forEach { regionAdj[it.index] = linkedSetOf() }
        graph.edges.forEach { edge ->
            val ra = graph.cityById[edge.a]?.regionIndex ?: return@forEach
            val rb = graph.cityById[edge.b]?.regionIndex ?: return@forEach
            if (ra != rb) {
                regionAdj.getOrPut(ra) { linkedSetOf() }.add(rb)
                regionAdj.getOrPut(rb) { linkedSetOf() }.add(ra)
            }
        }
        val citiesPerRegion = graph.spec.cities.groupingBy { it.regionIndex }.eachCount()
        val totalMapCities = graph.spec.cities.size
        val minCitiesNeeded = PowerGridRules.END_GAME_CITIES.coerceAtMost(totalMapCities)
        val allRegionIndices = graph.spec.regions.map { it.index }
        // Find connected components so we always start in the largest contiguous component.
        val visitedForComp = mutableSetOf<Int>()
        val components = mutableListOf<List<Int>>()
        for (regionIdx in allRegionIndices) {
            if (!visitedForComp.add(regionIdx)) continue
            val comp = mutableListOf<Int>()
            val q = ArrayDeque<Int>()
            q.addLast(regionIdx)
            while (q.isNotEmpty()) {
                val cur = q.removeFirst()
                comp += cur
                for (nbr in regionAdj[cur].orEmpty().sorted()) {
                    if (visitedForComp.add(nbr)) q.addLast(nbr)
                }
            }
            components += comp
        }
        val sortedComponents = components.sortedWith(
            compareByDescending<List<Int>> { it.size }
                .thenByDescending { comp -> comp.sumOf { citiesPerRegion[it] ?: 0 } }
                .thenBy { it.first() },
        )
        val selected = linkedSetOf<Int>()
        val queue = ArrayDeque<Int>()
        val startRegion = sortedComponents.first().first()
        selected += startRegion
        queue.addLast(startRegion)
        fun selectedCities(): Int = selected.sumOf { citiesPerRegion[it] ?: 0 }
        fun needsMore(): Boolean = selected.size < targetCount || selectedCities() < minCitiesNeeded
        while (needsMore()) {
            if (queue.isEmpty()) {
                // First prefer any unselected region adjacent to already-selected regions;
                // only bridge to the next largest component if the map graph itself is disconnected.
                val adjacentCandidate = selected
                    .flatMap { regionAdj[it].orEmpty() }
                    .distinct()
                    .sorted()
                    .firstOrNull { it !in selected }
                val nextSeed = adjacentCandidate
                    ?: sortedComponents.flatten().firstOrNull { it !in selected }
                    ?: break
                selected += nextSeed
                queue.addLast(nextSeed)
                if (!needsMore()) break
            }
            val cur = queue.removeFirst()
            for (nbr in regionAdj[cur].orEmpty().sorted()) {
                if (!needsMore()) break
                if (selected.add(nbr)) {
                    queue.addLast(nbr)
                }
            }
        }
        return selected
    }

    // -------------------------------------------------------------------------
    // Auction phase
    // -------------------------------------------------------------------------

    private fun startAuction(state: PowerGridMatchState, action: PowerGridAction.StartAuction): PowerGridActionResult {
        if (state.phase != PowerGridPhase.AUCTION) return fail(state, "Auction phase is not active.")
        if (state.auction != null) return fail(state, "Finish the current auction first.")
        val starterId = state.turnOrder.getOrNull(state.phasePlayerIndex)
            ?: return fail(state, "Auction phase has no active starter.")
        if (action.playerId != starterId) return fail(state, "It is $starterId's turn to start an auction.")
        if (action.playerId in state.auctionPassed || action.playerId in state.auctionBought) {
            return fail(state, "You cannot start another auction this round.")
        }
        val plant = PowerGridPlantCatalog.plantById(action.plantId)
            ?: return fail(state, "Unknown power plant.")
        if (plant.isStep3Card || action.plantId !in state.marketCurrent) {
            return fail(state, "That power plant is not in the current market.")
        }
        val player = state.playerById(action.playerId)!!
        val minBid = minBidFor(state, plant)
        if (player.money < minBid) return fail(state, "You need at least $minBid Elektro to open this auction.")
        val auction = PowerGridAuction(
            plantId = action.plantId,
            starterId = action.playerId,
            highBidderId = action.playerId,
            highBid = minBid,
            currentBidderId = action.playerId,
        )
        val nextBidder = nextEligibleBidderId(
            state = state,
            afterPlayerId = action.playerId,
            passed = emptySet(),
            highBidderId = action.playerId,
        )
        return if (nextBidder == null) {
            resolveAuction(state, auction)
        } else {
            val updated = state.copy(auction = auction.copy(currentBidderId = nextBidder))
            val logged = appendLog(
                updated,
                "${player.name} opens ${plant.id} at $minBid Elektro.",
                "${player.name} مزایده ${plant.id} را با $minBid الکترو آغاز کرد.",
                PowerGridLogTone.AUCTION,
            )
            ok(logged, "Auction opened for plant #${plant.number} at $minBid.")
        }
    }

    private fun raiseBid(state: PowerGridMatchState, action: PowerGridAction.RaiseBid): PowerGridActionResult {
        val auction = state.auction ?: return fail(state, "No auction is active.")
        if (action.playerId != auction.currentBidderId) return fail(state, "It is not your turn to bid.")
        if (action.playerId in auction.passedPlayerIds || action.playerId in state.auctionPassed || action.playerId in state.auctionBought) {
            return fail(state, "You already passed or bought in this auction round.")
        }
        if (action.amount <= auction.highBid) return fail(state, "Bid must be higher than ${auction.highBid}.")
        val player = state.playerById(action.playerId)!!
        if (action.amount > player.money) return fail(state, "You cannot bid more than your cash on hand.")
        val updatedAuction = auction.copy(highBidderId = action.playerId, highBid = action.amount)
        val nextBidder = nextEligibleBidderId(
            state = state,
            afterPlayerId = action.playerId,
            passed = auction.passedPlayerIds,
            highBidderId = action.playerId,
        )
        return if (nextBidder == null) {
            resolveAuction(state, updatedAuction)
        } else {
            val updated = state.copy(auction = updatedAuction.copy(currentBidderId = nextBidder))
            val logged = appendLog(
                updated,
                "${player.name} bids ${action.amount} Elektro for plant #${PowerGridPlantCatalog.plantById(auction.plantId)?.number}.",
                "${player.name} برای نیروگاه ${PowerGridPlantCatalog.plantById(auction.plantId)?.number} مبلغ ${action.amount} الکترو پیشنهاد داد.",
                PowerGridLogTone.AUCTION,
            )
            ok(logged, "Bid raised to ${action.amount}.")
        }
    }

    private fun passBid(state: PowerGridMatchState, action: PowerGridAction.PassBid): PowerGridActionResult {
        val auction = state.auction ?: return fail(state, "No auction is active.")
        if (action.playerId != auction.currentBidderId) return fail(state, "It is not your turn to bid.")
        if (action.playerId == auction.highBidderId) return fail(state, "The highest bidder cannot pass.")
        val passed = auction.passedPlayerIds + action.playerId
        val nextBidder = nextEligibleBidderId(
            state = state,
            afterPlayerId = action.playerId,
            passed = passed,
            highBidderId = auction.highBidderId,
        )
        return if (nextBidder == null) {
            resolveAuction(state, auction.copy(passedPlayerIds = passed))
        } else {
            val updated = state.copy(auction = auction.copy(passedPlayerIds = passed, currentBidderId = nextBidder))
            ok(updated, "Passed bid.")
        }
    }

    private fun passAuction(state: PowerGridMatchState, action: PowerGridAction.PassAuction): PowerGridActionResult {
        if (state.phase != PowerGridPhase.AUCTION) return fail(state, "Auction phase is not active.")
        if (state.auction != null) return fail(state, "Finish the active auction first.")
        val starterId = state.turnOrder.getOrNull(state.phasePlayerIndex)
            ?: return fail(state, "Auction phase has no active starter.")
        if (action.playerId != starterId) return fail(state, "It is not your turn to start an auction.")
        val player = state.playerById(action.playerId)!!
        if (state.round == 1 && player.plants.isEmpty()) {
            val cheapest = state.marketCurrent.mapNotNull { PowerGridPlantCatalog.plantById(it) }
                .minByOrNull { minBidFor(state, it) }
            if (cheapest != null && player.money >= minBidFor(state, cheapest)) {
                return fail(state, "Round 1: every player must buy a power plant.")
            }
        }
        val passed = state.auctionPassed + action.playerId
        val updated = state.copy(auctionPassed = passed)
        val nextIndex = nextEligibleStarterIndex(updated, state.phasePlayerIndex)
        return if (nextIndex == null) {
            finishAuctionPhase(updated)
        } else {
            ok(updated.copy(phasePlayerIndex = nextIndex), "Passed auction.")
        }
    }

    private fun nextEligibleBidderId(
        state: PowerGridMatchState,
        afterPlayerId: String,
        passed: Set<String>,
        highBidderId: String,
    ): String? {
        val order = state.turnOrder
        val startIndex = order.indexOf(afterPlayerId)
        if (startIndex < 0) return null
        for (offset in 1..order.size) {
            val candidate = order[(startIndex + offset) % order.size]
            if (candidate == highBidderId) continue
            if (candidate in passed || candidate in state.auctionPassed || candidate in state.auctionBought) continue
            return candidate
        }
        return null
    }

    private fun nextEligibleStarterIndex(state: PowerGridMatchState, fromIndex: Int): Int? {
        for (index in (fromIndex + 1) until state.turnOrder.size) {
            val id = state.turnOrder[index]
            if (id !in state.auctionPassed && id !in state.auctionBought) return index
        }
        return null
    }

    private fun resolveAuction(state: PowerGridMatchState, auction: PowerGridAuction): PowerGridActionResult {
        val plant = PowerGridPlantCatalog.plantById(auction.plantId)
            ?: return fail(state, "Auction plant missing.")
        val winner = state.playerById(auction.highBidderId)
            ?: return fail(state, "Auction winner missing.")
        val workspace = workspaceFor(state)
        workspace.current.remove(auction.plantId)
        workspace.sortAndFill(deferStep3UntilAuctionEnd = true)
        workspace.enforceCityCountDiscard(state.players.maxOfOrNull { it.cityCount } ?: 0, deferStep3UntilAuctionEnd = true)

        val updatedWinner = winner.copy(
            money = winner.money - auction.highBid,
            plants = winner.plants + PowerGridOwnedPlant(plant.id),
        )
        val maxPlants = PowerGridRules.maxPlantsForPlayerCount(state.players.size)
        val needsDiscard = updatedWinner.plants.size > maxPlants
        val updatedPlayers = state.players.map { if (it.id == winner.id) updatedWinner else it }
        val bought = state.auctionBought + winner.id
        val base = state.copy(
            players = updatedPlayers,
            auction = null,
            auctionBought = bought,
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            step = workspace.step,
            pendingStep3 = workspace.pendingStep3,
            pendingDiscardPlayerId = if (needsDiscard) winner.id else null,
            lastAuctionEvent = PowerGridAuctionEvent(
                plantId = plant.id,
                winnerId = winner.id,
                winningBid = auction.highBid,
                discardedPlantId = null,
            ),
        )
        val logged = appendLog(
            base,
            "${winner.name} wins plant #${plant.number} for ${auction.highBid} Elektro.",
            "${winner.name} نیروگاه ${plant.number} را با ${auction.highBid} الکترو برد.",
            PowerGridLogTone.AUCTION,
        )
        if (needsDiscard) {
            return ok(
                logged,
                "Plant #${plant.number} purchased. Choose a plant to discard.",
            )
        }
        val nextIndex = if (winner.id == auction.starterId) {
            nextEligibleStarterIndex(logged, state.phasePlayerIndex)
        } else {
            state.phasePlayerIndex
        }
        return if (nextIndex == null) {
            finishAuctionPhase(logged)
        } else {
            ok(logged.copy(phasePlayerIndex = nextIndex), "Plant #${plant.number} purchased.")
        }
    }

    private fun discardPlant(state: PowerGridMatchState, action: PowerGridAction.DiscardPlant): PowerGridActionResult {
        if (state.phase != PowerGridPhase.AUCTION) {
            return fail(state, "Plant discard is only allowed during the Auction phase.")
        }
        val pendingId = state.pendingDiscardPlayerId
            ?: return fail(state, "No plant discard is currently required.")
        if (action.playerId != pendingId) {
            return fail(state, "Waiting for $pendingId to discard a plant.")
        }
        val player = state.playerById(action.playerId)
            ?: return fail(state, "Player missing.")
        val maxAllowed = PowerGridRules.maxPlantsForPlayerCount(state.players.size)
        if (player.plants.size <= maxAllowed) {
            return fail(state, "You do not exceed the maximum of $maxAllowed power plants.")
        }
        val targetOwned = player.ownedPlant(action.plantId)
            ?: return fail(state, "You do not own plant ${action.plantId}.")
        val targetPlant = PowerGridPlantCatalog.plantById(targetOwned.plantId)
        val remaining = player.plants.filterNot { it.plantId == action.plantId }.toMutableList()
        if (remaining.size > maxAllowed) {
            return fail(state, "Must still discard down to $maxAllowed power plants.")
        }
        // Official Power Grid rule: fuel on the discarded plant may be redistributed to other
        // owned plants with matching fuel type and spare storage capacity.
        val leftoverFuel = targetOwned.stored.toMutableMap()
        for (idx in remaining.indices) {
            val owned = remaining[idx]
            val spec = PowerGridPlantCatalog.plantById(owned.plantId) ?: continue
            if (spec.type.isRenewable) continue
            val maxCap = PowerGridNetwork.maxStorageForPlant(spec, state.modules)
            var currentStored = owned.stored.values.sum()
            if (currentStored >= maxCap) continue
            val updatedStored = owned.stored.toMutableMap()
            for ((res, qty) in leftoverFuel.toList()) {
                if (qty <= 0 || currentStored >= maxCap) continue
                if (!spec.type.accepts(res)) continue
                val move = minOf(qty, maxCap - currentStored)
                if (move > 0) {
                    updatedStored[res] = (updatedStored[res] ?: 0) + move
                    leftoverFuel[res] = qty - move
                    currentStored += move
                }
            }
            remaining[idx] = owned.copy(stored = updatedStored)
        }
        val updatedPlayer = trimPlants(player.copy(plants = remaining), state.modules)
        val updatedPlayers = state.players.map { if (it.id == player.id) updatedPlayer else it }
        val cleared = state.copy(
            players = updatedPlayers,
            pendingDiscardPlayerId = null,
            lastAuctionEvent = state.lastAuctionEvent?.copy(discardedPlantId = action.plantId),
        )
        val numLabel = targetPlant?.number?.toString() ?: action.plantId
        val logged = appendLog(
            cleared,
            "${player.name} retires plant #$numLabel.",
            "${player.name} نیروگاه $numLabel را کنار گذاشت.",
            PowerGridLogTone.AUCTION,
        )
        val currentStarter = logged.turnOrder.getOrNull(logged.phasePlayerIndex)
        val nextIndex = if (currentStarter == null || currentStarter in logged.auctionBought || currentStarter in logged.auctionPassed) {
            nextEligibleStarterIndex(logged, logged.phasePlayerIndex)
        } else {
            logged.phasePlayerIndex
        }
        return if (nextIndex == null) {
            finishAuctionPhase(logged)
        } else {
            ok(logged.copy(phasePlayerIndex = nextIndex), "Plant #$numLabel discarded.")
        }
    }

    private fun finishAuctionPhase(state: PowerGridMatchState): PowerGridActionResult {
        val prevStep = state.step
        val workspace = workspaceFor(state)
        // Official Power Grid rule: discard lowest plant only when no one bought a plant (after Round 1).
        if (state.round > 1 && state.auctionBought.isEmpty()) {
            workspace.applyDiscardsAtAuctionEnd()
        }
        workspace.applyStep3IfPending()
        workspace.enforceCityCountDiscard(state.players.maxOfOrNull { it.cityCount } ?: 0, deferStep3UntilAuctionEnd = false)
        // Official Round 1 rule: reorder turn order by highest power plant after the first auction.
        val nextTurnOrder = if (state.round == 1) {
            val oldOrder = state.turnOrder.withIndex().associate { it.value to it.index }
            state.players.sortedWith(
                compareByDescending<PowerGridPlayer> { it.highestPlantNumber }
                    .thenBy { oldOrder[it.id] ?: Int.MAX_VALUE },
            ).map { it.id }
        } else {
            state.turnOrder
        }
        val updated = state.copy(
            phase = PowerGridPhase.BUY_RESOURCES,
            phasePlayerIndex = 0,
            turnOrder = nextTurnOrder,
            auction = null,
            auctionPassed = emptySet(),
            auctionBought = emptySet(),
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            step = workspace.step,
            pendingStep3 = workspace.pendingStep3,
        )
        val withStepLog = if (prevStep < 3 && updated.step >= 3) {
            appendLog(
                updated,
                "Step 3 begins: third city slots open (20 Elektro) and market shifts to 6 plants.",
                "مرحله ۳ آغاز شد: جایگاه سوم شهرها باز شد (۲۰ الکترو) و بازار ۶ نیروگاهی شد.",
                PowerGridLogTone.STEP,
            )
        } else {
            updated
        }
        val logged = appendLog(
            withStepLog,
            "Auction closed. Buy fuel in reverse turn order.",
            "مزایده بسته شد. سوخت را به ترتیب معکوس نوبت بخرید.",
            PowerGridLogTone.AUCTION,
        )
        return ok(logged, "Auction closed.")
    }

    private fun trimPlants(player: PowerGridPlayer, modules: Set<PowerGridModule>): PowerGridPlayer {
        var current = player
        var guard = 0
        while (guard < 100) {
            val stored = PowerGridNetwork.storeResources(current, emptyMap(), modules)
            if (stored != null) return stored
            val donor = current.plants.maxByOrNull { it.stored.values.sum() } ?: break
            val resource = donor.stored.entries.maxByOrNull { it.value }?.key ?: break
            val nextStored = donor.stored.toMutableMap()
            val left = (nextStored[resource] ?: 0) - 1
            if (left <= 0) nextStored.remove(resource) else nextStored[resource] = left
            current = current.copy(
                plants = current.plants.map {
                    if (it.plantId == donor.plantId) it.copy(stored = nextStored) else it
                },
            )
            guard++
        }
        return current.copy(plants = current.plants.map { it.copy(stored = emptyMap()) })
    }

    // -------------------------------------------------------------------------
    // Buy resources phase
    // -------------------------------------------------------------------------

    private fun buyResources(state: PowerGridMatchState, action: PowerGridAction.BuyResources): PowerGridActionResult {
        if (state.phase != PowerGridPhase.BUY_RESOURCES) return fail(state, "Fuel purchase phase is not active.")
        val activeId = state.currentPhasePlayerId() ?: return fail(state, "No active buyer.")
        if (action.playerId != activeId) return fail(state, "It is not your turn to buy fuel.")
        val player = state.playerById(action.playerId)!!
        val purchases = action.purchases.filterValues { it > 0 }
        if (purchases.isEmpty()) return fail(state, "Choose at least one fuel unit, or skip.")
        val rules = PowerGridMapCatalog.specFor(state.map).rules
        if (rules.twoResourceMarkets && action.marketChoice !in 0..1) {
            return fail(state, "Choose one of the two resource markets.")
        }
        val storedPlayer = PowerGridNetwork.storeResources(player, purchases, state.modules)
            ?: return fail(state, "Not enough compatible plant storage for that fuel mix.")
        val surcharge = rules.resourcePurchaseSurcharge
        val newSlots = state.resourceSlots.toMutableMap()
        var totalCost = 0
        for ((resource, qty) in purchases) {
            val result = PowerGridMarket.buy(newSlots, resource, qty, surcharge)
                ?: return fail(state, "The market does not have enough ${resource.key}.")
            newSlots[resource] = result.first
            totalCost += result.second
        }
        if (player.money < totalCost) {
            return fail(state, "Not enough Elektro: need $totalCost, have ${player.money}.")
        }
        val updatedPlayer = storedPlayer.copy(money = player.money - totalCost)
        val updated = state.copy(
            players = state.players.map { if (it.id == player.id) updatedPlayer else it },
            resourceSlots = newSlots,
            lastResourceEvent = PowerGridResourceEvent(player.id, purchases, totalCost),
        )
        val logged = appendLog(
            updated,
            "${player.name} buys fuel for $totalCost Elektro.",
            "${player.name} سوخت را با $totalCost الکترو خرید.",
            PowerGridLogTone.RESOURCE,
        )
        return advanceBuyPhase(logged, "Fuel purchased for $totalCost.")
    }

    private fun skipBuy(state: PowerGridMatchState, action: PowerGridAction.SkipBuy): PowerGridActionResult {
        if (state.phase != PowerGridPhase.BUY_RESOURCES) return fail(state, "Fuel purchase phase is not active.")
        val activeId = state.currentPhasePlayerId() ?: return fail(state, "No active buyer.")
        if (action.playerId != activeId) return fail(state, "It is not your turn to buy fuel.")
        return advanceBuyPhase(state, "Skipped fuel purchase.")
    }

    private fun advanceBuyPhase(state: PowerGridMatchState, message: String): PowerGridActionResult {
        val nextIndex = state.phasePlayerIndex + 1
        return if (nextIndex >= state.turnOrder.size) {
            val updated = state.copy(
                phase = PowerGridPhase.BUILD_NETWORK,
                phasePlayerIndex = 0,
                endedBuildPlayers = emptySet(),
            )
            val logged = appendLog(
                updated,
                "Fuel market closed. Build networks in reverse turn order.",
                "بازار سوخت بسته شد. شبکه‌ها را به ترتیب معکوس نوبت بسازید.",
                PowerGridLogTone.BUILD,
            )
            ok(logged, message)
        } else {
            ok(state.copy(phasePlayerIndex = nextIndex), message)
        }
    }

    // -------------------------------------------------------------------------
    // Build network phase
    // -------------------------------------------------------------------------

    private fun buildCity(state: PowerGridMatchState, action: PowerGridAction.BuildCity): PowerGridActionResult {
        if (state.phase != PowerGridPhase.BUILD_NETWORK) return fail(state, "Network building phase is not active.")
        val activeId = state.currentPhasePlayerId() ?: return fail(state, "No active builder.")
        if (action.playerId != activeId) return fail(state, "It is not your turn to build.")
        if (action.playerId in state.endedBuildPlayers) return fail(state, "You already ended your build turn.")
        val player = state.playerById(action.playerId)!!
        val option = PowerGridNetwork.buildOption(state, player, action.cityId, action.startNewNetwork)
        if (!option.legal) return fail(state, option.reason ?: "Cannot build in that city.")
        if (option.newNetwork && !action.startNewNetwork) {
            return fail(state, "Confirm starting a new grid to build there.")
        }
        if (player.money < option.cost) {
            return fail(state, "Not enough Elektro: need ${option.cost}, have ${player.money}.")
        }
        val updatedPlayer = player.copy(
            money = player.money - option.cost,
            cities = player.cities + action.cityId,
        )
        val updatedPlayers = state.players.map { if (it.id == player.id) updatedPlayer else it }
        val maxCities = updatedPlayers.maxOfOrNull { it.cityCount } ?: 0
        val workspace = workspaceFor(state)
        workspace.enforceCityCountDiscard(maxCities)
        val threshold = PowerGridRules.step2Threshold(state.players.size)
        val updated = state.copy(
            players = updatedPlayers,
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            step = workspace.step,
            pendingStep3 = workspace.pendingStep3,
            lastBuildEvent = PowerGridBuildEvent(
                playerId = player.id,
                cityId = action.cityId,
                pathCityIds = option.pathCityIds,
                cost = option.cost,
                newNetwork = option.newNetwork,
            ),
            endGameTriggered = state.endGameTriggered || updatedPlayer.cityCount >= PowerGridRules.END_GAME_CITIES,
            pendingStep2 = state.pendingStep2 || (workspace.step == 1 && updatedPlayer.cityCount >= threshold),
        )
        var logged = appendLog(
            updated,
            "${player.name} connects ${option.cityName} for ${option.cost} Elektro.",
            "${player.name} شهر ${option.cityName} را با ${option.cost} الکترو به شبکه متصل کرد.",
            PowerGridLogTone.BUILD,
        )
        if (state.step < 3 && workspace.step >= 3) {
            logged = appendLog(
                logged,
                "Step 3 begins: third city slots open (20 Elektro) and market shifts to 6 plants.",
                "مرحله ۳ آغاز شد: جایگاه سوم شهرها باز شد (۲۰ الکترو) و بازار ۶ نیروگاهی شد.",
                PowerGridLogTone.STEP,
            )
        }
        return ok(logged, "${option.cityName} connected for ${option.cost} Elektro.")
    }

    private fun endBuildTurn(state: PowerGridMatchState, action: PowerGridAction.EndBuildTurn): PowerGridActionResult {
        if (state.phase != PowerGridPhase.BUILD_NETWORK) return fail(state, "Network building phase is not active.")
        val activeId = state.currentPhasePlayerId() ?: return fail(state, "No active builder.")
        if (action.playerId != activeId) return fail(state, "It is not your turn to finish building.")
        if (action.playerId in state.endedBuildPlayers) return fail(state, "You already ended your build turn.")
        val ended = state.endedBuildPlayers + action.playerId
        val nextIndex = state.phasePlayerIndex + 1
        return if (nextIndex < state.turnOrder.size) {
            ok(state.copy(endedBuildPlayers = ended, phasePlayerIndex = nextIndex), "Build turn ended.")
        } else {
            finishBuildPhase(state.copy(endedBuildPlayers = ended))
        }
    }

    private fun finishBuildPhase(state: PowerGridMatchState): PowerGridActionResult {
        if (state.endGameTriggered) {
            val scores = PowerGridScoring.finalScores(state)
            val updated = state.copy(
                phase = PowerGridPhase.GAME_OVER,
                phasePlayerIndex = 0,
                finalScores = scores,
            )
            val champions = scores.filter { it.rank == 1 }
            val championNames = champions.joinToString(" & ") { it.playerName }.ifBlank { "winner" }
            val logged = appendLog(
                updated,
                "A player reached ${PowerGridRules.END_GAME_CITIES} cities. Final scoring!",
                "یک بازیکن به ${PowerGridRules.END_GAME_CITIES} شهر رسید. امتیازدهی نهایی!",
                PowerGridLogTone.SYSTEM,
            )
            return ok(logged, "Game over: $championNames leads final scoring.")
        }
        var current = state
        if (current.pendingStep2 && current.step < 2) {
            val workspace = workspaceFor(current)
            workspace.discardLowestAndReplace(deferStep3UntilAuctionEnd = false)
            workspace.enforceCityCountDiscard(current.players.maxOfOrNull { it.cityCount } ?: 0, deferStep3UntilAuctionEnd = false)
            val nextStep = maxOf(2, workspace.step)
            current = current.copy(
                step = nextStep,
                pendingStep2 = false,
                plantDeck = workspace.deck,
                marketCurrent = workspace.currentPlants(),
                marketFuture = workspace.future,
                pendingStep3 = workspace.pendingStep3,
            )
            current = if (nextStep >= 3) {
                appendLog(
                    current,
                    "Step 3 begins: third city slots open (20 Elektro) and market shifts to 6 plants.",
                    "مرحله ۳ آغاز شد: جایگاه سوم شهرها باز شد (۲۰ الکترو) و بازار ۶ نیروگاهی شد.",
                    PowerGridLogTone.STEP,
                )
            } else {
                appendLog(
                    current,
                    "Step 2 begins: second city slots open (15 Elektro).",
                    "مرحله ۲ آغاز شد: جایگاه دوم شهرها باز شد (۱۵ الکترو).",
                    PowerGridLogTone.STEP,
                )
            }
        }
        val bureaucracy = current.copy(
            phase = PowerGridPhase.BUREAUCRACY,
            phasePlayerIndex = 0,
            endedBuildPlayers = emptySet(),
        )
        val logged = appendLog(
            bureaucracy,
            "Bureaucracy: power cities and collect income.",
            "بوروکراسی: شهرها را برق‌رسانی کنید و درآمد بگیرید.",
            PowerGridLogTone.BUREAUCRACY,
        )
        return ok(logged, "Bureaucracy phase.")
    }

    // -------------------------------------------------------------------------
    // Bureaucracy phase
    // -------------------------------------------------------------------------

    private fun resolveBureaucracy(
        state: PowerGridMatchState,
        playerId: String,
        customPlan: com.example.games.powergrid.model.PowerGridPowerPlan?,
        fuelBurnByPlant: Map<String, Map<PowerGridResource, Int>>,
    ): PowerGridActionResult {
        if (state.phase != PowerGridPhase.BUREAUCRACY) return fail(state, "Bureaucracy phase is not active.")
        val activeId = state.currentPhasePlayerId() ?: return fail(state, "No active player.")
        if (playerId != activeId) return fail(state, "It is not your turn to collect income.")
        val player = state.playerById(playerId)!!
        val plan = customPlan ?: PowerGridNetwork.powerPlan(state, player)
        val updatedPlayer = PowerGridNetwork.applyPowerPlan(player, plan, state.modules, fuelBurnByPlant)
        val updated = state.copy(
            players = state.players.map { if (it.id == player.id) updatedPlayer else it },
            lastBureaucracyEvent = PowerGridBureaucracyEvent(
                playerId = player.id,
                poweredCities = plan.poweredCities,
                payout = updatedPlayer.lastIncome,
                burned = plan.resourcesToBurn,
            ),
        )
        val logged = appendLog(
            updated,
            "${player.name} powers ${plan.poweredCities} cities and collects ${updatedPlayer.lastIncome} Elektro.",
            "${player.name} به ${plan.poweredCities} شهر برق رساند و ${updatedPlayer.lastIncome} الکترو گرفت.",
            PowerGridLogTone.BUREAUCRACY,
        )
        val nextIndex = state.phasePlayerIndex + 1
        return if (nextIndex < state.turnOrder.size) {
            ok(logged.copy(phasePlayerIndex = nextIndex), "Collected ${updatedPlayer.lastIncome} Elektro.")
        } else {
            endBureaucracy(logged)
        }
    }

    private fun endBureaucracy(state: PowerGridMatchState): PowerGridActionResult {
        val fabled = activeFabledCard(state)
        val counts = PowerGridMarket.replenishCounts(state.map, state.players.size, state.step, fabled)
        var current = state.copy(resourceSlots = PowerGridMarket.replenish(state.resourceSlots, counts))
        if (PowerGridModule.STEUEREINTREIBER in state.modules && state.round == 4) {
            val richest = current.players.maxByOrNull { it.money }
            if (richest != null && richest.money > 0) {
                val tax = richest.money / 5
                if (tax > 0) {
                    current = current.copy(
                        players = current.players.map {
                            if (it.id == richest.id) it.copy(money = it.money - tax) else it
                        },
                    )
                    current = appendLog(
                        current,
                        "Steuereintreiber levies $tax Elektro from ${richest.name}.",
                        "مأمور مالیات $tax الکترو از ${richest.name} گرفت.",
                        PowerGridLogTone.BUREAUCRACY,
                    )
                }
            }
        }
        val stepBeforeRefresh = current.step
        val workspace = workspaceFor(current)
        workspace.refreshAtBureaucracyEnd()
        val oldOrder = state.turnOrder.withIndex().associate { it.value to it.index }
        val newOrder = current.players.sortedWith(
            compareByDescending<PowerGridPlayer> { it.cityCount }
                .thenByDescending { it.highestPlantNumber }
                .thenBy { oldOrder[it.id] ?: Int.MAX_VALUE },
        ).map { it.id }
        var nextRound = current.copy(
            round = state.round + 1,
            phase = PowerGridPhase.AUCTION,
            phasePlayerIndex = 0,
            turnOrder = newOrder,
            auction = null,
            auctionPassed = emptySet(),
            auctionBought = emptySet(),
            endedBuildPlayers = emptySet(),
            pendingStep2 = false,
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            step = workspace.step,
            pendingStep3 = workspace.pendingStep3,
        )
        if (stepBeforeRefresh < 3 && workspace.step >= 3) {
            nextRound = appendLog(
                nextRound,
                "Step 3 begins: third city slots open (20 Elektro) and market shifts to 6 plants.",
                "مرحله ۳ آغاز شد: جایگاه سوم شهرها باز شد (۲۰ الکترو) و بازار ۶ نیروگاهی شد.",
                PowerGridLogTone.STEP,
            )
        }
        val logged = appendLog(
            nextRound,
            "Round ${nextRound.round} begins. First player: ${nextRound.playerById(newOrder.first())?.name}.",
            "دور ${nextRound.round} آغاز شد. بازیکن اول: ${nextRound.playerById(newOrder.first())?.name}.",
            PowerGridLogTone.SYSTEM,
        )
        return ok(logged, "Round ${nextRound.round} begins.")
    }

    // -------------------------------------------------------------------------
    // Optional module actions
    // -------------------------------------------------------------------------

    private fun useEspionage(state: PowerGridMatchState, player: PowerGridPlayer): PowerGridActionResult {
        if (PowerGridModule.INDUSTRIESSPIONAGE !in state.modules) return fail(state, "Industriesspionage module is not enabled.")
        if (state.phase != PowerGridPhase.BUY_RESOURCES && state.phase != PowerGridPhase.BUILD_NETWORK) {
            return fail(state, "Espionage can be used during the fuel or build phase.")
        }
        if (player.id != state.currentPhasePlayerId()) return fail(state, "It is not your turn.")
        if (player.hasUsedEspionage) return fail(state, "Espionage was already used this match.")
        if (player.money < PowerGridRules.ESPIONAGE_COST) return fail(state, "Espionage costs ${PowerGridRules.ESPIONAGE_COST} Elektro.")
        val workspace = workspaceFor(state)
        workspace.discardLowestAndReplace()
        workspace.enforceCityCountDiscard(state.players.maxOfOrNull { it.cityCount } ?: 0)
        val updated = state.copy(
            players = state.players.map {
                if (it.id == player.id) it.copy(money = it.money - PowerGridRules.ESPIONAGE_COST, hasUsedEspionage = true) else it
            },
            plantDeck = workspace.deck,
            marketCurrent = workspace.currentPlants(),
            marketFuture = workspace.future,
            step = workspace.step,
            pendingStep3 = workspace.pendingStep3,
        )
        val logged = appendLog(
            updated,
            "${player.name} uses Industriesspionage to cycle the market.",
            "${player.name} از جاسوسی صنعتی برای چرخش بازار استفاده کرد.",
            PowerGridLogTone.AUCTION,
        )
        return ok(logged, "Market plant cycled.")
    }

    private fun buySubstation(state: PowerGridMatchState, action: PowerGridAction.BuySubstation): PowerGridActionResult {
        if (PowerGridModule.UMSPANNWERK !in state.modules) return fail(state, "Umspannwerk module is not enabled.")
        if (state.phase != PowerGridPhase.BUY_RESOURCES && state.phase != PowerGridPhase.BUILD_NETWORK) {
            return fail(state, "Substations can be bought during the fuel or build phase.")
        }
        if (action.playerId != state.currentPhasePlayerId()) return fail(state, "It is not your turn.")
        val player = state.playerById(action.playerId)!!
        val owned = player.ownedPlant(action.plantId) ?: return fail(state, "You do not own that plant.")
        if (owned.umspannwerkBonus > 0) return fail(state, "That plant already has a substation.")
        if (player.money < PowerGridRules.SUBSTATION_COST) return fail(state, "Substation costs ${PowerGridRules.SUBSTATION_COST} Elektro.")
        val updatedPlayer = player.copy(
            money = player.money - PowerGridRules.SUBSTATION_COST,
            plants = player.plants.map {
                if (it.plantId == action.plantId) it.copy(umspannwerkBonus = it.umspannwerkBonus + 1) else it
            },
        )
        val updated = state.copy(players = state.players.map { if (it.id == player.id) updatedPlayer else it })
        val logged = appendLog(
            updated,
            "${player.name} installs an Umspannwerk on plant ${action.plantId}.",
            "${player.name} پست برق را روی نیروگاه ${action.plantId} نصب کرد.",
            PowerGridLogTone.BUILD,
        )
        return ok(logged, "+1 city capacity installed.")
    }

    private fun buyStorageToken(state: PowerGridMatchState, action: PowerGridAction.BuyStorageToken): PowerGridActionResult {
        if (PowerGridModule.SPEICHERKRAFTWERK !in state.modules) return fail(state, "Speicherkraftwerk module is not enabled.")
        if (state.phase != PowerGridPhase.BUY_RESOURCES && state.phase != PowerGridPhase.BUILD_NETWORK) {
            return fail(state, "Pumped storage can be bought during the fuel or build phase.")
        }
        if (action.playerId != state.currentPhasePlayerId()) return fail(state, "It is not your turn.")
        val player = state.playerById(action.playerId)!!
        val owned = player.ownedPlant(action.plantId) ?: return fail(state, "You do not own that plant.")
        val totalTokens = player.plants.sumOf { it.storageTokens }
        if (totalTokens >= 2) return fail(state, "Each player may own at most two pumped-storage tokens.")
        if (player.money < PowerGridRules.STORAGE_TOKEN_COST) return fail(state, "Storage token costs ${PowerGridRules.STORAGE_TOKEN_COST} Elektro.")
        val updatedPlayer = player.copy(
            money = player.money - PowerGridRules.STORAGE_TOKEN_COST,
            plants = player.plants.map {
                if (it.plantId == action.plantId) it.copy(storageTokens = it.storageTokens + 1) else it
            },
        )
        val updated = state.copy(players = state.players.map { if (it.id == player.id) updatedPlayer else it })
        val logged = appendLog(
            updated,
            "${player.name} adds a pumped-storage token to plant ${action.plantId}.",
            "${player.name} یک نشان ذخیره‌سازی پمپی به نیروگاه ${action.plantId} افزود.",
            PowerGridLogTone.BUILD,
        )
        return ok(logged, "+1 city capacity from pumped storage.")
    }

    private fun buyShare(state: PowerGridMatchState, player: PowerGridPlayer): PowerGridActionResult {
        if (PowerGridModule.STOCK_COMPANIES !in state.modules) return fail(state, "The Stock Companies module is not enabled.")
        if (state.phase != PowerGridPhase.BUY_RESOURCES && state.phase != PowerGridPhase.BUILD_NETWORK) {
            return fail(state, "Shares can be bought during the fuel or build phase.")
        }
        if (player.id != state.currentPhasePlayerId()) return fail(state, "It is not your turn.")
        if (player.money < PowerGridRules.SHARE_COST) return fail(state, "A share costs ${PowerGridRules.SHARE_COST} Elektro.")
        if (player.shares >= 10) return fail(state, "Share limit reached.")
        val updatedPlayer = player.copy(money = player.money - PowerGridRules.SHARE_COST, shares = player.shares + 1)
        val updated = state.copy(players = state.players.map { if (it.id == player.id) updatedPlayer else it })
        val logged = appendLog(
            updated,
            "${player.name} buys a Grid Corp share.",
            "${player.name} یک سهم شرکت شبکه خرید.",
            PowerGridLogTone.BUREAUCRACY,
        )
        return ok(logged, "Share purchased.")
    }

    // -------------------------------------------------------------------------
    // Shared helpers
    // -------------------------------------------------------------------------

    private fun workspaceFor(state: PowerGridMatchState): PowerGridMarketWorkspace =
        PowerGridMarketWorkspace(
            deck = state.plantDeck,
            current = state.marketCurrent,
            future = state.marketFuture,
            step = state.step,
            pendingStep3 = state.pendingStep3,
            rules = PowerGridMapCatalog.specFor(state.map).rules,
            seed = state.seed,
            shuffleNonce = state.actionCounter,
        )

    private fun appendLog(
        state: PowerGridMatchState,
        en: String,
        fa: String,
        tone: PowerGridLogTone,
    ): PowerGridMatchState {
        val nextId = (state.log.maxOfOrNull { it.id } ?: 0) + 1
        val entry = PowerGridLogEntry(
            id = nextId,
            round = state.round,
            step = state.step,
            messageEn = en,
            messageFa = fa,
            tone = tone,
        )
        return state.copy(log = (state.log + entry).takeLast(LOG_LIMIT))
    }

    private fun ok(state: PowerGridMatchState, message: String): PowerGridActionResult =
        PowerGridActionResult(
            ok = true,
            state = state.copy(actionCounter = state.actionCounter + 1),
            message = message,
        )

    private fun fail(state: PowerGridMatchState, error: String): PowerGridActionResult =
        PowerGridActionResult(ok = false, state = state, error = error)
}
