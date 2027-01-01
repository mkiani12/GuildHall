package com.example.games.powergrid.debug

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.games.powergrid.data.PowerGridMapCatalog
import com.example.games.powergrid.data.PowerGridPlantCatalog
import com.example.games.powergrid.engine.PowerGridMapGraph
import com.example.games.powergrid.engine.PowerGridMarket
import com.example.games.powergrid.engine.PowerGridNetwork
import com.example.games.powergrid.engine.PowerGridScoring
import com.example.games.powergrid.model.PowerGridAction
import com.example.games.powergrid.model.PowerGridActionResult
import com.example.games.powergrid.model.PowerGridMatchState
import com.example.games.powergrid.model.PowerGridModule
import com.example.games.powergrid.model.PowerGridPhase
import com.example.games.powergrid.model.PowerGridPlant
import com.example.games.powergrid.model.PowerGridResource
import com.example.games.powergrid.model.PowerGridRules
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Subsystems that can be filtered independently in the Power Grid debug panel. */
enum class PowerGridDebugCategory(val label: String) {
    ENGINE("Engine"),
    AUCTION("Auction"),
    MARKET("Market"),
    NETWORK("Network"),
    BUREAUCRACY("Bureaucracy"),
    BOT("Bot AI"),
    UI("UI events"),
    SCENARIO("Scenarios"),
    INVARIANT("Invariants"),
}

data class PowerGridDebugEntry(
    val seq: Long,
    val elapsedMs: Long,
    val timestamp: String,
    val category: PowerGridDebugCategory,
    val message: String,
    val details: String = "",
)

data class PowerGridDebugIssue(
    val seq: Long,
    val code: String,
    val message: String,
    val details: String = "",
    val timestamp: String = "",
)

/**
 * In-memory per-subsystem debug logger and invariant watchdog for Power Grid.
 * Mirrors WingspanDebug and DowDebug: category filters, bounded ring buffer, invariant auditing,
 * full-match trace summaries, clipboard/file export, and BuildConfig.DEBUG gating.
 */
object PowerGridDebug {
    private const val TAG = "PowerGridDebug"
    private const val MAX_ENTRIES = 2_000
    private const val MAX_ISSUES = 250
    private val startedAtNanos = System.nanoTime()
    private val clockFormat = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    private val lock = Any()
    private val entries = ArrayDeque<PowerGridDebugEntry>()
    private var nextSeq = 0L

    val isDebugBuild: Boolean get() = BuildConfig.DEBUG

    private val _enabled = MutableStateFlow(BuildConfig.DEBUG)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _categoryStates = MutableStateFlow(PowerGridDebugCategory.entries.associateWith { true })
    val categoryStates: StateFlow<Map<PowerGridDebugCategory, Boolean>> = _categoryStates.asStateFlow()

    private val _verboseState = MutableStateFlow(false)
    val verboseState: StateFlow<Boolean> = _verboseState.asStateFlow()

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private val _panelTabRequest = MutableStateFlow<String?>(null)
    val panelTabRequest: StateFlow<String?> = _panelTabRequest.asStateFlow()

    private val _issues = MutableStateFlow<List<PowerGridDebugIssue>>(emptyList())
    val issues: StateFlow<List<PowerGridDebugIssue>> = _issues.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        _enabled.value = enabled
        runCatching { Log.i(TAG, "debug logging ${if (enabled) "enabled" else "disabled"}") }
    }

    fun isEnabled(): Boolean = _enabled.value && isDebugBuild

    fun setCategoryEnabled(category: PowerGridDebugCategory, enabled: Boolean) {
        _categoryStates.value = _categoryStates.value + (category to enabled)
    }

    fun setAllCategories(enabled: Boolean) {
        _categoryStates.value = PowerGridDebugCategory.entries.associateWith { enabled }
    }

    fun setVerboseStateSnapshots(enabled: Boolean) {
        _verboseState.value = enabled
    }

    fun log(category: PowerGridDebugCategory, message: String, details: String = "") {
        if (!isEnabled() || _categoryStates.value[category] == false) return
        val nowNanos = System.nanoTime()
        synchronized(lock) {
            val seq = ++nextSeq
            val entry = PowerGridDebugEntry(
                seq = seq,
                elapsedMs = (nowNanos - startedAtNanos) / 1_000_000L,
                timestamp = clockFormat.format(Date()),
                category = category,
                message = message,
                details = details,
            )
            if (entries.size >= MAX_ENTRIES) entries.removeFirst()
            entries.addLast(entry)
            _version.value = seq
        }
        if (isDebugBuild) {
            val line = "[${category.label}] $message" +
                if (details.isNotBlank()) " | ${details.replace("\n", " || ")}" else ""
            runCatching { Log.d(TAG, line.take(3_800)) }
        }
    }

    fun logUi(event: String, details: String = "") {
        log(PowerGridDebugCategory.UI, event, details)
    }

    fun reportIssue(code: String, message: String, details: String = "") {
        val issue = PowerGridDebugIssue(
            seq = 0L,
            code = code,
            message = message,
            details = details,
            timestamp = clockFormat.format(Date()),
        )
        synchronized(lock) {
            val existing = _issues.value
            if (existing.any { it.code == code && it.message == message }) return
            val seq = (existing.lastOrNull()?.seq ?: 0L) + 1L
            _issues.value = (existing + issue.copy(seq = seq)).takeLast(MAX_ISSUES)
        }
        log(PowerGridDebugCategory.INVARIANT, "ISSUE[$code] $message", details)
        if (isDebugBuild) {
            runCatching { Log.w(TAG, "ISSUE[$code] $message ${details.take(800)}") }
        }
    }

    fun describeAction(action: PowerGridAction): String = when (action) {
        is PowerGridAction.StartAuction -> "StartAuction(plant=${action.plantId})"
        is PowerGridAction.RaiseBid -> "RaiseBid(amount=${action.amount})"
        is PowerGridAction.PassBid -> "PassBid"
        is PowerGridAction.PassAuction -> "PassAuction"
        is PowerGridAction.DiscardPlant -> "DiscardPlant(${action.plantId})"
        is PowerGridAction.BuyResources -> "BuyResources(${action.purchases}, mkt=${action.marketChoice})"
        is PowerGridAction.SkipBuy -> "SkipBuy"
        is PowerGridAction.BuildCity -> "BuildCity(${action.cityId}, newGrid=${action.startNewNetwork})"
        is PowerGridAction.EndBuildTurn -> "EndBuildTurn"
        is PowerGridAction.ResolveBureaucracy -> "ResolveBureaucracy"
        is PowerGridAction.ProduceElectricity -> "ProduceElectricity(plants=${action.activatedPlantIds}, override=${action.poweredCitiesOverride})"
        is PowerGridAction.UseEspionage -> "UseEspionage"
        is PowerGridAction.BuySubstation -> "BuySubstation(${action.plantId})"
        is PowerGridAction.BuyStorageToken -> "BuyStorageToken(${action.plantId})"
        is PowerGridAction.BuyShare -> "BuyShare"
    }

    private fun categoryForAction(action: PowerGridAction): PowerGridDebugCategory = when (action) {
        is PowerGridAction.StartAuction,
        is PowerGridAction.RaiseBid,
        is PowerGridAction.PassBid,
        is PowerGridAction.PassAuction,
        is PowerGridAction.DiscardPlant,
        is PowerGridAction.UseEspionage,
        -> PowerGridDebugCategory.AUCTION

        is PowerGridAction.BuyResources,
        is PowerGridAction.SkipBuy,
        -> PowerGridDebugCategory.MARKET

        is PowerGridAction.BuildCity,
        is PowerGridAction.EndBuildTurn,
        is PowerGridAction.BuySubstation,
        is PowerGridAction.BuyStorageToken,
        -> PowerGridDebugCategory.NETWORK

        is PowerGridAction.ResolveBureaucracy,
        is PowerGridAction.ProduceElectricity,
        is PowerGridAction.BuyShare,
        -> PowerGridDebugCategory.BUREAUCRACY
    }

    fun logAction(
        stateBefore: PowerGridMatchState,
        action: PowerGridAction,
        result: PowerGridActionResult,
        source: String = "ui",
    ) {
        if (!isEnabled()) return
        val actor = stateBefore.playerById(action.playerId)?.name ?: action.playerId
        val status = if (result.ok) "ACCEPTED" else "REJECTED"
        val details = buildString {
            append("source=$source actor=$actor action=${describeAction(action)}")
            if (!result.ok) append("\nerror=${result.error}")
            if (result.ok) {
                if (result.message.isNotBlank()) append("\nresult=${result.message}")
                val after = result.state
                if (after.step != stateBefore.step) {
                    append("\nstepTransition: ${stateBefore.step} -> ${after.step}")
                }
                if (after.round != stateBefore.round) {
                    append("\nroundTransition: ${stateBefore.round} -> ${after.round}")
                }
                if (after.phase == PowerGridPhase.GAME_OVER && stateBefore.phase != PowerGridPhase.GAME_OVER) {
                    val standings = after.finalScores.ifEmpty { PowerGridScoring.finalScores(after) }
                    append("\nGAME_OVER: ")
                    append(standings.joinToString(" | ") { "#${it.rank} ${it.playerName}(pwr=${it.powerableCities},E=${it.money},c=${it.cityCount})" })
                }
                append("\nstate: ").append(stateSummary(after))
                if (_verboseState.value) append("\n").append(stateDetails(after))
            }
        }
        val headline = "$status ${describeAction(action)} — $actor" +
            (result.error?.takeIf { !result.ok }?.let { " — $it" } ?: "")
        log(categoryForAction(action), headline, details)
        if (result.ok) {
            val after = result.state
            if (after.step != stateBefore.step) {
                val rules = PowerGridMapCatalog.specFor(after.map).rules
                val note = if (after.step >= 3 && rules.uraniumStep3PhaseOut) " [Nuclear Phase-Out ACTIVE]" else ""
                log(PowerGridDebugCategory.ENGINE, "Step ${stateBefore.step} -> Step ${after.step} (Round ${after.round})$note")
            }
            if (after.round != stateBefore.round) {
                val coalAvail = PowerGridMarket.availableUnits(after.resourceSlots[PowerGridResource.COAL])
                val uranAvail = PowerGridMarket.availableUnits(after.resourceSlots[PowerGridResource.URANIUM])
                log(
                    PowerGridDebugCategory.BUREAUCRACY,
                    "Round ${stateBefore.round} -> ${after.round} (Step ${after.step})",
                    "coal=$coalAvail uranium=$uranAvail order=${after.turnOrder.mapNotNull { after.playerById(it)?.name }}",
                )
            }
            checkInvariants(after, origin = "after:${describeAction(action)}")
        }
    }

    fun stateSummary(state: PowerGridMatchState): String {
        val coal = PowerGridMarket.availableUnits(state.resourceSlots[PowerGridResource.COAL])
        val oil = PowerGridMarket.availableUnits(state.resourceSlots[PowerGridResource.OIL])
        val garbage = PowerGridMarket.availableUnits(state.resourceSlots[PowerGridResource.GARBAGE])
        val uranium = PowerGridMarket.availableUnits(state.resourceSlots[PowerGridResource.URANIUM])
        val activeName = state.currentPhasePlayerId()?.let { state.playerById(it)?.name } ?: "-"
        return "map=${state.map.id} R${state.round} S${state.step} ${state.phase} actor=$activeName " +
            "act#=${state.actionCounter} deck=${state.plantDeck.size} mkt=${state.marketCurrent.size}+${state.marketFuture.size} " +
            "fuel[C:$coal O:$oil G:$garbage U:$uranium]"
    }

    fun stateDetails(state: PowerGridMatchState): String = buildString {
        val rules = PowerGridMapCatalog.specFor(state.map).rules
        appendLine(stateSummary(state))
        appendLine(
            "rules: nuclearStep3PhaseOut=${rules.uraniumStep3PhaseOut} " +
                "coalExtraSlot=${rules.coalExtraLowSlotCapacity} coalEarlyBonus=${rules.coalEarlyReplenishBonus} " +
                "activeRegions=${state.activeRegionIndices.sorted()}",
        )
        appendLine("marketCurrent=${state.marketCurrent} marketFuture=${state.marketFuture}")
        PowerGridResource.entries.forEach { res ->
            val slots = state.resourceSlots[res].orEmpty().toSortedMap()
            appendLine("  ${res.key}: total=${PowerGridMarket.availableUnits(slots)} slots=$slots")
        }
        state.players.forEachIndexed { idx, p ->
            val plantText = p.plants.joinToString(",") { owned ->
                val fuel = owned.stored.filterValues { it > 0 }.entries.joinToString("+") { "${it.key.key.take(1)}:${it.value}" }
                "${owned.plantId}[${fuel.ifEmpty { "-" }}]"
            }
            appendLine(
                "P$idx ${p.name}${if (p.isBot) "(BOT)" else ""} money=${p.money}E cities=${p.cityCount} " +
                    "plants=[$plantText] shares=${p.shares}",
            )
        }
        if (state.phase == PowerGridPhase.GAME_OVER) {
            val standings = state.finalScores.ifEmpty { PowerGridScoring.finalScores(state) }
            appendLine(
                "standings=" + standings.joinToString(" | ") {
                    "#${it.rank} ${it.playerName} powered=${it.powerableCities} cash=${it.money}E cities=${it.cityCount}"
                },
            )
        }
    }

    /**
     * Validates all core Power Grid state invariants. Returns any violations found and records
     * them into the debug issue collector.
     */
    fun checkInvariants(state: PowerGridMatchState, origin: String): List<String> {
        val violations = mutableListOf<String>()
        fun flag(code: String, message: String, details: String = "") {
            violations += "$code: $message"
            reportIssue(code, message, "origin=$origin $details")
        }

        val graph = PowerGridMapGraph.forMap(state.map)
        val rules = graph.spec.rules
        if (state.players.size !in PowerGridRules.MIN_PLAYERS..PowerGridRules.MAX_PLAYERS) {
            flag("PLAYER_COUNT", "Player count out of range: ${state.players.size}")
        }
        if (state.round < 1) {
            flag("ROUND_RANGE", "Round must be >= 1, got ${state.round}")
        }
        if (state.step !in 1..3) {
            flag("STEP_RANGE", "Step must be 1..3, got ${state.step}")
        }
        val playerIds = state.players.map { it.id }.toSet()
        if (state.turnOrder.toSet() != playerIds || state.turnOrder.size != state.players.size) {
            flag("TURN_ORDER", "turnOrder mismatch: order=${state.turnOrder} players=$playerIds")
        }

        val maxPlants = PowerGridRules.maxPlantsForPlayerCount(state.players.size)
        val seenPlantIds = mutableSetOf<String>()
        val cityOccupants = mutableMapOf<String, Int>()
        state.players.forEach { p ->
            if (p.money < 0) flag("NEGATIVE_MONEY", "${p.name} has negative Elektro: ${p.money}")
            if (p.shares < 0) flag("NEGATIVE_SHARES", "${p.name} has negative shares: ${p.shares}")
            val allowedLimit = if (state.pendingDiscardPlayerId == p.id) maxPlants + 1 else maxPlants
            if (p.plants.size > allowedLimit) {
                flag("PLANT_LIMIT", "${p.name} owns ${p.plants.size}/$allowedLimit plants")
            }
            p.plants.forEach { owned ->
                if (!seenPlantIds.add(owned.plantId)) {
                    flag("DUP_PLANT", "Duplicate plant ${owned.plantId} owned by ${p.name}")
                }
                val spec = PowerGridPlantCatalog.plantById(owned.plantId)
                if (spec == null) {
                    flag("UNKNOWN_PLANT", "${p.name} owns unknown plant ${owned.plantId}")
                } else {
                    val baseCap = if (spec.type.isRenewable) 0 else spec.resourceCost * 2
                    val warehouse = if (PowerGridModule.ROHSTOFFLAGER in state.modules) 2 else 0
                    val maxFuel = (baseCap + warehouse).coerceAtLeast(0)
                    val storedTotal = owned.stored.values.sum()
                    if (storedTotal > maxFuel) {
                        flag("FUEL_OVERFLOW", "${p.name} ${owned.plantId} stores $storedTotal/$maxFuel fuel")
                    }
                    owned.stored.forEach { (res, qty) ->
                        if (qty < 0) flag("NEGATIVE_FUEL", "${p.name} ${owned.plantId} has negative ${res.key}=$qty")
                        if (qty > 0 && !spec.type.accepts(res)) {
                            flag("INCOMPATIBLE_FUEL", "${p.name} ${owned.plantId}(${spec.type}) stores ${res.key}")
                        }
                    }
                }
            }
            p.cities.forEach { cityId ->
                val city = graph.cityById[cityId]
                if (city == null) {
                    flag("UNKNOWN_CITY", "${p.name} owns unknown city $cityId on ${state.map.id}")
                } else {
                    if (state.activeRegionIndices.isNotEmpty() && city.regionIndex !in state.activeRegionIndices) {
                        flag("INACTIVE_REGION_CITY", "${p.name} built in inactive region ${city.regionIndex} ($cityId)")
                    }
                    cityOccupants[cityId] = (cityOccupants[cityId] ?: 0) + 1
                }
            }
        }

        cityOccupants.forEach { (cityId, count) ->
            if (count > state.step || count > 3) {
                flag("CITY_OVERFLOW", "City $cityId has $count houses in Step ${state.step}")
            }
        }

        (state.marketCurrent + state.marketFuture + state.plantDeck).forEach { plantId ->
            if (plantId == PowerGridPlant.STEP3_CARD_ID) return@forEach
            if (!seenPlantIds.add(plantId)) {
                flag("DUP_MARKET_PLANT", "Duplicate plant id $plantId across market/deck/players")
            }
        }

        PowerGridResource.entries.forEach { res ->
            val maxPrice = PowerGridRules.maxFuelPriceSlots(res)
            state.resourceSlots[res].orEmpty().forEach { (price, qty) ->
                val cap = PowerGridMarket.slotCapacity(res, price, rules)
                if (price !in 1..maxPrice) {
                    flag("FUEL_PRICE_RANGE", "${res.key} slot price $price out of 1..$maxPrice")
                }
                if (qty < 0 || qty > cap) {
                    flag("FUEL_SLOT_OVERFLOW", "${res.key} price $price has $qty/$cap units")
                }
            }
        }

        if (state.phase == PowerGridPhase.GAME_OVER && state.finalScores.size != state.players.size) {
            flag("FINAL_SCORES", "GAME_OVER missing finalScores (${state.finalScores.size}/${state.players.size})")
        }
        return violations
    }

    fun snapshot(): List<PowerGridDebugEntry> = synchronized(lock) { entries.toList() }

    fun clear() {
        synchronized(lock) {
            entries.clear()
            _version.value++
        }
        _issues.value = emptyList()
    }

    fun requestPanel(tab: String = "STATE") {
        _panelTabRequest.value = tab
    }

    fun clearPanelRequest() {
        _panelTabRequest.value = null
    }

    fun resetForTests() {
        clear()
        _enabled.value = isDebugBuild
        _categoryStates.value = PowerGridDebugCategory.entries.associateWith { true }
        _verboseState.value = false
        _panelTabRequest.value = null
    }

    fun exportText(): String = buildString {
        appendLine("=== Power Grid Debug Log ===")
        appendLine("exported=${clockFormat.format(Date())} entries=${snapshot().size} issues=${_issues.value.size}")
        snapshot().forEach { e ->
            append("[+${e.elapsedMs}ms][${e.category.label}] ${e.message}")
            if (e.details.isNotBlank()) append(" :: ${e.details.replace("\n", " | ")}")
            appendLine()
        }
        if (_issues.value.isNotEmpty()) {
            appendLine("=== ISSUES ===")
            _issues.value.forEach { i -> appendLine("#${i.seq} [${i.code}] ${i.message} :: ${i.details}") }
        }
    }

    fun writeExportFile(context: Context): File {
        val dir = File(context.getExternalFilesDir(null) ?: context.filesDir, "powergrid_debug").apply { mkdirs() }
        val file = File(dir, "powergrid_debug_${System.currentTimeMillis()}.log")
        file.writeText(exportText())
        return file
    }
}
