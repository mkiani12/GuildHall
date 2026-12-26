package com.example.games.mars.engine

import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPayment
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTileType

enum class MarsLogFilterMode {
    ALL,
    CARDS_PLAYED,
    OTHER_PLAYERS,
}

data class MarsGenerationLogGroup(
    val generation: Int,
    val entries: List<MarsLogEntry>,
    val totalEventsInGen: Int,
    val cardsPlayedInGen: Int,
)

/**
 * Formats detailed telemetry entries for Terraforming Mars actions and maintains synchronized
 * generation-tagged [MarsMatchState.structuredLog] and legacy [MarsMatchState.turnLog].
 */
object MarsTelemetryLogFormatter {

    const val MAX_STRUCTURED_LOG_ENTRIES = 240
    const val MAX_PLAIN_TURN_LOG_ENTRIES = 120

    fun appendLog(
        state: MarsMatchState,
        entry: MarsLogEntry,
        plainLine: String? = null,
    ): MarsMatchState {
        val nextId = (state.structuredLog.lastOrNull()?.id ?: 0) + 1
        val resolvedGen = if (entry.generation > 0) entry.generation else state.generation
        val normalized = entry.copy(id = nextId, generation = resolvedGen)
        val plain = plainLine ?: buildPlainSummary(normalized)
        return state.copy(
            structuredLog = (state.structuredLog + normalized).takeLast(MAX_STRUCTURED_LOG_ENTRIES),
            turnLog = (state.turnLog + plain).takeLast(MAX_PLAIN_TURN_LOG_ENTRIES),
        )
    }

    /**
     * Inserts a primary action entry (such as `CARD_PLAYED` or `CARD_ACTION`) chronologically
     * ahead of synchronous sub-events triggered during its resolution, reassigning sequential IDs.
     */
    fun insertLogBeforeSubEvents(
        state: MarsMatchState,
        structuredStartIndex: Int,
        plainStartIndex: Int,
        entry: MarsLogEntry,
        plainLine: String? = null,
    ): MarsMatchState {
        val resolvedGen = if (entry.generation > 0) entry.generation else state.generation
        val rawStruct = state.structuredLog.toMutableList()
        val safeStructIdx = structuredStartIndex.coerceIn(0, rawStruct.size)
        val baseId = if (safeStructIdx > 0) rawStruct[safeStructIdx - 1].id else 0
        val inserted = entry.copy(id = baseId + 1, generation = resolvedGen)
        rawStruct.add(safeStructIdx, inserted)
        for (i in (safeStructIdx + 1) until rawStruct.size) {
            rawStruct[i] = rawStruct[i].copy(id = rawStruct[i - 1].id + 1)
        }

        val plain = plainLine ?: buildPlainSummary(inserted)
        val rawPlain = state.turnLog.toMutableList()
        val safePlainIdx = plainStartIndex.coerceIn(0, rawPlain.size)
        rawPlain.add(safePlainIdx, plain)

        return state.copy(
            structuredLog = rawStruct.takeLast(MAX_STRUCTURED_LOG_ENTRIES),
            turnLog = rawPlain.takeLast(MAX_PLAIN_TURN_LOG_ENTRIES),
        )
    }

    private fun buildPlainSummary(entry: MarsLogEntry): String {
        val parts = mutableListOf("Gen ${entry.generation} · ${entry.titleEn}")
        if (entry.deltasSummary.isNotBlank()) parts += entry.deltasSummary
        if (entry.detailEn.isNotBlank()) parts += entry.detailEn
        return parts.joinToString(" | ")
    }

    fun formatPaymentBreakdown(
        payment: MarsPayment,
        steelVal: Int,
        titaniumVal: Int,
        isPersian: Boolean = false,
    ): String {
        val parts = mutableListOf<String>()
        if (payment.mc > 0) parts += "${payment.mc} M€"
        if (payment.steel > 0) {
            val label = if (isPersian) "فولاد" else "Steel"
            parts += "${payment.steel} $label (${payment.steel * steelVal} M€)"
        }
        if (payment.titanium > 0) {
            val label = if (isPersian) "تیتان" else "Ti"
            parts += "${payment.titanium} $label (${payment.titanium * titaniumVal} M€)"
        }
        if (payment.heat > 0) {
            val label = if (isPersian) "گرما" else "Heat"
            parts += "${payment.heat} $label"
        }
        if (payment.psychrophilesMicrobes > 0) {
            val label = if (isPersian) "میکروب" else "Microbe"
            parts += "${payment.psychrophilesMicrobes} $label (${payment.psychrophilesMicrobes * 2} M€)"
        }
        return if (parts.isEmpty()) "0 M€" else parts.joinToString(" + ")
    }

    fun formatHexLabel(hex: MarsHexSpace): String = when {
        hex.isOffBoard && hex.name.isNotBlank() -> hex.name
        hex.name.isNotBlank() -> "${hex.name} (${hex.row},${hex.col})"
        else -> "Hex (${hex.row},${hex.col})"
    }

    fun formatTileName(tileType: MarsTileType, isPersian: Boolean): String = when (tileType) {
        MarsTileType.OCEAN -> if (isPersian) "اقیانوس" else "Ocean"
        MarsTileType.GREENERY -> if (isPersian) "فضای سبز" else "Greenery"
        MarsTileType.CITY -> if (isPersian) "شهر" else "City"
        MarsTileType.CAPITAL -> if (isPersian) "پایتخت" else "Capital"
        MarsTileType.COMMERCIAL_DISTRICT -> if (isPersian) "منطقه تجاری" else "Commercial District"
        MarsTileType.ECOLOGICAL_ZONE -> if (isPersian) "منطقه بوم‌شناختی" else "Ecological Zone"
        MarsTileType.INDUSTRIAL_CENTER -> if (isPersian) "مرکز صنعتی" else "Industrial Center"
        MarsTileType.LAVA_FLOWS -> if (isPersian) "گدازه‌های آتشفشانی" else "Lava Flows"
        MarsTileType.MINING_AREA -> if (isPersian) "منطقه معدن" else "Mining Area"
        MarsTileType.MINING_RIGHTS -> if (isPersian) "امتیاز معدن" else "Mining Rights"
        MarsTileType.MOHOLE_AREA -> if (isPersian) "ناحیه موهول" else "Mohole Area"
        MarsTileType.NATURAL_PRESERVE -> if (isPersian) "ذخیره‌گاه طبیعی" else "Natural Preserve"
        MarsTileType.NUCLEAR_ZONE -> if (isPersian) "منطقه هسته‌ای" else "Nuclear Zone"
        MarsTileType.RESTRICTED_AREA -> if (isPersian) "منطقه ممنوعه" else "Restricted Area"
    }

    fun formatResourceName(type: MarsResourceType, isPersian: Boolean): String = when (type) {
        MarsResourceType.MC -> "M€"
        MarsResourceType.STEEL -> if (isPersian) "فولاد" else "Steel"
        MarsResourceType.TITANIUM -> if (isPersian) "تیتانیوم" else "Titanium"
        MarsResourceType.PLANTS -> if (isPersian) "گیاه" else "Plants"
        MarsResourceType.ENERGY -> if (isPersian) "انرژی" else "Energy"
        MarsResourceType.HEAT -> if (isPersian) "گرما" else "Heat"
    }

    fun formatStandardProjectName(project: MarsStandardProject, isPersian: Boolean): String = when (project) {
        MarsStandardProject.SELL_PATENTS -> if (isPersian) "فروش اختراع" else "Sell Patents"
        MarsStandardProject.POWER_PLANT -> if (isPersian) "نیروگاه" else "Power Plant"
        MarsStandardProject.ASTEROID -> if (isPersian) "سیارک" else "Asteroid"
        MarsStandardProject.AQUIFER -> if (isPersian) "سفره آب" else "Aquifer"
        MarsStandardProject.GREENERY -> if (isPersian) "فضای سبز" else "Greenery"
        MarsStandardProject.CITY -> if (isPersian) "شهر" else "City"
    }

    fun formatMilestoneName(ms: MarsMilestone, isPersian: Boolean): String = when (ms) {
        MarsMilestone.TERRAFORMER -> if (isPersian) "زمینی‌ساز (۳۵ TR)" else "Terraformer"
        MarsMilestone.MAYOR -> if (isPersian) "شهردار (۳ شهر)" else "Mayor"
        MarsMilestone.GARDENER -> if (isPersian) "باغبان (۳ فضای سبز)" else "Gardener"
        MarsMilestone.BUILDER -> if (isPersian) "سازنده (۸ ساختمان)" else "Builder"
        MarsMilestone.PLANNER -> if (isPersian) "برنامه‌ریز (۱۶ کارت)" else "Planner"
    }

    fun formatAwardName(award: MarsAward, isPersian: Boolean): String = when (award) {
        MarsAward.LANDLORD -> if (isPersian) "مالک (بیشترین کاشی)" else "Landlord"
        MarsAward.BANKER -> if (isPersian) "بانکدار (تولید M€)" else "Banker"
        MarsAward.SCIENTIST -> if (isPersian) "دانشمند (علم)" else "Scientist"
        MarsAward.THERMALIST -> if (isPersian) "حرارت‌گر (گرما)" else "Thermalist"
        MarsAward.MINER -> if (isPersian) "معدن‌کار (فولاد/تیتان)" else "Miner"
    }

    fun formatCardResourceType(type: CardResourceType, count: Int, isPersian: Boolean): String {
        val label = when (type) {
            CardResourceType.MICROBE -> if (isPersian) "میکروب" else if (count == 1) "Microbe" else "Microbes"
            CardResourceType.ANIMAL -> if (isPersian) "حیوان" else if (count == 1) "Animal" else "Animals"
            CardResourceType.SCIENCE -> if (isPersian) "علم" else "Science"
            CardResourceType.FIGHTER -> if (isPersian) "جنگنده" else if (count == 1) "Fighter" else "Fighters"
            CardResourceType.ASTEROID -> if (isPersian) "سیارک" else if (count == 1) "Asteroid" else "Asteroids"
            CardResourceType.NONE -> if (isPersian) "نشان" else "Token"
        }
        return "$count $label"
    }

    private fun signed(value: Int): String = if (value > 0) "+$value" else "$value"

    fun summarizeStateDiff(
        beforeState: MarsMatchState,
        afterState: MarsMatchState,
        actorId: String,
        isPersian: Boolean = false,
    ): String {
        val parts = mutableListOf<String>()

        val tempDiff = afterState.temperature - beforeState.temperature
        if (tempDiff != 0) {
            parts += if (isPersian) "${signed(tempDiff)}°C دما" else "${signed(tempDiff)}°C Temp"
        }
        val o2Diff = afterState.oxygen - beforeState.oxygen
        if (o2Diff != 0) {
            parts += "${signed(o2Diff)}% O₂"
        }
        val oceanDiff = afterState.oceansPlaced - beforeState.oceansPlaced
        if (oceanDiff != 0) {
            parts += if (isPersian) "${signed(oceanDiff)} اقیانوس" else "${signed(oceanDiff)} Ocean"
        }

        val beforeActor = beforeState.playerById(actorId)
        val afterActor = afterState.playerById(actorId)
        if (beforeActor != null && afterActor != null) {
            val trDiff = afterActor.tr - beforeActor.tr
            if (trDiff != 0) parts += "${signed(trDiff)} TR"

            for (resType in MarsResourceType.entries) {
                val prodDiff = afterActor.production[resType] - beforeActor.production[resType]
                if (prodDiff != 0) {
                    val resName = formatResourceName(resType, isPersian)
                    parts += if (isPersian) "${signed(prodDiff)} تولید $resName" else "${signed(prodDiff)} $resName prod"
                }
            }
            for (resType in MarsResourceType.entries) {
                val resDiff = afterActor.resources[resType] - beforeActor.resources[resType]
                if (resDiff != 0) {
                    val resName = formatResourceName(resType, isPersian)
                    parts += "${signed(resDiff)} $resName"
                }
            }
            val handDiff = afterActor.handCardIds.size - beforeActor.handCardIds.size
            if (handDiff > 0) {
                parts += if (isPersian) "+$handDiff کارت" else if (handDiff == 1) "+1 card" else "+$handDiff cards"
            }
            for ((cid, countAfter) in afterActor.cardResources) {
                val diff = countAfter - (beforeActor.cardResources[cid] ?: 0)
                if (diff > 0) {
                    val (resType, holderName) = cardResourceHolderInfo(cid, isPersian)
                    val resText = formatCardResourceType(resType, diff, isPersian)
                    val cardTag = holderName?.let { " ($it)" }.orEmpty()
                    parts += "+$resText$cardTag"
                }
            }
        }

        // Capture passive triggers granted to other players (e.g., Saturn Systems, Arctic Algae, Pets, Rover)
        for (afterOther in afterState.players) {
            if (afterOther.id == actorId) continue
            val beforeOther = beforeState.playerById(afterOther.id) ?: continue
            val otherParts = mutableListOf<String>()
            for (resType in MarsResourceType.entries) {
                val pd = afterOther.production[resType] - beforeOther.production[resType]
                if (pd > 0) {
                    val resName = formatResourceName(resType, isPersian)
                    otherParts += if (isPersian) "+$pd تولید $resName" else "+$pd $resName prod"
                }
                val rd = afterOther.resources[resType] - beforeOther.resources[resType]
                if (rd > 0) {
                    otherParts += "+$rd ${formatResourceName(resType, isPersian)}"
                }
            }
            for ((cid, countAfter) in afterOther.cardResources) {
                val diff = countAfter - (beforeOther.cardResources[cid] ?: 0)
                if (diff > 0) {
                    val (resType, holderName) = cardResourceHolderInfo(cid, isPersian)
                    val resText = formatCardResourceType(resType, diff, isPersian)
                    val cardTag = holderName?.let { " ($it)" }.orEmpty()
                    otherParts += "+$resText$cardTag"
                }
            }
            if (otherParts.isNotEmpty()) {
                parts += "${afterOther.name}: ${otherParts.joinToString(", ")}"
            }
        }

        return parts.joinToString(" · ")
    }

    fun formatProductionBreakdown(
        beforePlayers: List<MarsPlayerState>,
        afterPlayers: List<MarsPlayerState>,
        isPersian: Boolean,
    ): String {
        return beforePlayers.zip(afterPlayers).joinToString("\n") { (before, after) ->
            val mcGain = after.resources.mc - before.resources.mc
            val steelGain = after.resources.steel - before.resources.steel
            val tiGain = after.resources.titanium - before.resources.titanium
            val plantGain = after.resources.plants - before.resources.plants
            val enAfter = after.resources.energy
            val heatGain = after.resources.heat - before.resources.heat

            val items = mutableListOf<String>()
            items += "+$mcGain M€ (TR ${before.tr} ${signed(before.production.mc)})"
            if (steelGain != 0) items += "+$steelGain ${formatResourceName(MarsResourceType.STEEL, isPersian)}"
            if (tiGain != 0) items += "+$tiGain ${formatResourceName(MarsResourceType.TITANIUM, isPersian)}"
            if (plantGain != 0) items += "+$plantGain ${formatResourceName(MarsResourceType.PLANTS, isPersian)}"
            if (enAfter != 0) items += "$enAfter⚡"
            if (before.resources.energy > 0) {
                items += if (isPersian) "${before.resources.energy}⚡→گرما" else "${before.resources.energy}⚡→Heat"
            }
            if (heatGain != 0) items += "${signed(heatGain)} ${formatResourceName(MarsResourceType.HEAT, isPersian)}"
            "${after.name}: ${items.joinToString(" · ")}"
        }
    }

    private fun cardResourceHolderInfo(
        holderId: String,
        isPersian: Boolean,
    ): Pair<CardResourceType, String?> {
        MarsCardCatalog.get(holderId)?.let { spec ->
            return spec.cardResourceType to spec.name(isPersian)
        }
        val corp = MarsCorpCatalog.byId[holderId]
        val corpResType = when (holderId) {
            MarsCorpCatalog.ARKLIGHT -> CardResourceType.ANIMAL
            MarsCorpCatalog.RECYCLON -> CardResourceType.MICROBE
            else -> CardResourceType.NONE
        }
        val corpName = corp?.let { if (isPersian) it.nameFa else it.nameEn }
        return corpResType to corpName
    }
}

/**
 * Separates telemetry log entries by Generation, resolves legacy plain-text logs safely,
 * and applies player/card filters cleanly for UI presentation and automated tests.
 */
object MarsLogGroupingHelper {

    private val LEGACY_GEN_REGEX = Regex("(?:Gen|Generation)\\s+(\\d+)")
    private val LEGACY_PLAYED_REGEX = Regex(
        "^(?:(?:Gen|Generation)\\s+\\d+\\s*[:\\-—•]\\s*)?(.+?) played (.+?) (?:\\((\\d+) M€\\)|for (\\d+) M€)\\.?$"
    )

    fun resolveEntries(state: MarsMatchState): List<MarsLogEntry> {
        if (state.structuredLog.isNotEmpty()) {
            return state.structuredLog.sortedBy { it.id }
        }
        var currentGen = 1
        return state.turnLog.mapIndexed { idx, line ->
            val genMatch = LEGACY_GEN_REGEX.find(line)
            if (genMatch != null) {
                val parsed = genMatch.groupValues[1].toIntOrNull()
                if (parsed != null && parsed >= 1) currentGen = parsed
            }
            val playedMatch = LEGACY_PLAYED_REGEX.matchEntire(line.trim())
            if (playedMatch != null) {
                val actorName = playedMatch.groupValues[1].trim()
                val cardName = playedMatch.groupValues[2].trim()
                val costMc = (playedMatch.groupValues[3].ifBlank { playedMatch.groupValues[4] }).toIntOrNull()
                val actor = state.players.firstOrNull { it.name == actorName }
                val spec = MarsCardCatalog.allCardsIncludingPrelude.firstOrNull {
                    it.nameEn.equals(cardName, ignoreCase = true) || it.nameFa == cardName
                }
                MarsLogEntry(
                    id = idx + 1,
                    generation = currentGen,
                    category = MarsLogCategory.CARD_PLAYED,
                    actorPlayerId = actor?.id,
                    actorName = actorName,
                    actorColorHex = actor?.colorHex ?: 0xFFD27D46L,
                    titleEn = line,
                    titleFa = line,
                    cardId = spec?.id,
                    paidCostMc = costMc,
                )
            } else {
                MarsLogEntry(
                    id = idx + 1,
                    generation = currentGen,
                    category = MarsLogCategory.GENERATION,
                    titleEn = line,
                    titleFa = line,
                )
            }
        }
    }

    fun availableGenerations(entries: List<MarsLogEntry>): List<Pair<Int, Int>> =
        entries
            .groupBy { it.generation }
            .entries
            .sortedByDescending { it.key }
            .map { (gen, list) -> gen to list.size }

    fun groupByGeneration(
        state: MarsMatchState,
        viewingPlayerId: String?,
        filterMode: MarsLogFilterMode = MarsLogFilterMode.ALL,
        selectedGeneration: Int? = null,
        newestFirstWithinGen: Boolean = true,
    ): List<MarsGenerationLogGroup> {
        val entries = resolveEntries(state)
        if (entries.isEmpty()) return emptyList()

        return entries
            .groupBy { it.generation }
            .entries
            .sortedByDescending { it.key }
            .mapNotNull { (gen, rawGenEntries) ->
                if (selectedGeneration != null && gen != selectedGeneration) return@mapNotNull null
                val sortedChrono = rawGenEntries.sortedBy { it.id }
                val totalEvents = sortedChrono.size
                val cardsPlayedCount = sortedChrono.count { it.category == MarsLogCategory.CARD_PLAYED }

                val filtered = when (filterMode) {
                    MarsLogFilterMode.ALL -> sortedChrono
                    MarsLogFilterMode.CARDS_PLAYED -> sortedChrono.filter { it.category == MarsLogCategory.CARD_PLAYED }
                    MarsLogFilterMode.OTHER_PLAYERS -> sortedChrono.filter {
                        it.actorPlayerId != null && it.actorPlayerId != viewingPlayerId
                    }
                }
                if (filtered.isEmpty()) return@mapNotNull null

                MarsGenerationLogGroup(
                    generation = gen,
                    entries = if (newestFirstWithinGen) filtered.asReversed() else filtered,
                    totalEventsInGen = totalEvents,
                    cardsPlayedInGen = cardsPlayedCount,
                )
            }
    }
}
