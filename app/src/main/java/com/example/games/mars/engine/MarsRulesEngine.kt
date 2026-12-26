package com.example.games.mars.engine

import com.example.core.profile.PlayerNameUtils
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.data.MarsPromptOptionCatalog
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsLogCategory
import com.example.games.mars.model.MarsLogEntry
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPayment
import com.example.games.mars.model.MarsPendingAwardUndo
import com.example.games.mars.model.MarsPendingPrompt
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTag
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.model.MarsVpBreakdown
import java.util.Random

/**
 * Individual funded award placement contributing VP to a player.
 */
data class MarsAwardVpItem(
    val award: MarsAward,
    val placement: Int,
    val metricValue: Int,
    val vp: Int,
)

/**
 * Individual played project card / red event contributing positive or negative VP.
 */
data class MarsCardVpItem(
    val cardId: String,
    val titleEn: String,
    val titleFa: String,
    val vp: Int,
)

/**
 * Rich breakdown backing both live in-match VP displays and the endgame ceremony scoreboard.
 */
data class MarsDetailedVpBreakdown(
    val summary: MarsVpBreakdown,
    val claimedMilestones: List<MarsMilestone>,
    val awardItems: List<MarsAwardVpItem>,
    val ownedCityCount: Int,
    val cardVpItems: List<MarsCardVpItem>,
)

/**
 * Pure, deterministic official Terraforming Mars rules engine (Base Game + Corporate Era + Draft + 14-Gen Solo).
 */
object MarsRulesEngine {

    const val MIN_TEMP = -30
    const val MAX_TEMP = 8
    const val MAX_OXYGEN = 14
    const val MAX_OCEANS = 9
    const val MAX_MILESTONES = 3
    const val MAX_AWARDS = 3
    const val MILESTONE_COST = 8
    val AWARD_COSTS = listOf(8, 14, 20)

    data class CardPlayability(
        val canPlay: Boolean,
        val effectiveCost: Int,
        val reasonEn: String = "",
        val reasonFa: String = "",
        val suggestedPayment: MarsPayment = MarsPayment(),
    )

    // -------------------------------------------------------------------------
    // 1. Match Initialization
    // -------------------------------------------------------------------------

    fun createMatch(
        matchId: String,
        mode: MarsPlayMode,
        seats: List<MarsSeatConfig>,
        corporateEra: Boolean = true,
        draftEnabled: Boolean = true,
        preludeEnabled: Boolean = false,
        bonusExpansionsEnabled: Boolean = false,
        seed: Long = System.currentTimeMillis(),
    ): MarsMatchState {
        require(seats.isNotEmpty() && seats.size <= 5) { "Terraforming Mars supports 1 to 5 players." }
        val isSolo = mode == MarsPlayMode.SOLO_14_GEN || seats.size == 1
        val effectiveCorpEra = if (isSolo) true else corporateEra
        val effectiveDraft = if (isSolo) false else draftEnabled
        val rng = Random(seed)

        // Shuffle full project deck (Base + Corporate Era + optional Prelude + optional Bonus Expansions)
        val deck = MarsCardCatalog.deckForRuleset(effectiveCorpEra, preludeEnabled, bonusExpansionsEnabled)
            .map { it.id }
            .shuffled(rng)
            .toMutableList()

        // Shuffle playable corporations (Base/CorpEra + optional Prelude + optional Bonus Expansions)
        val corpsPool = MarsCorpCatalog.playableCorps(effectiveCorpEra, preludeEnabled, bonusExpansionsEnabled)
            .map { it.id }
            .shuffled(rng)
            .toMutableList()

        // Shuffle Prelude cards separately if Prelude Expansion is active (35 + 5 when Expansions enabled)
        val preludePool = if (preludeEnabled) {
            MarsCardCatalog.preludeDeckForRuleset(bonusExpansionsEnabled)
                .map { it.id }
                .shuffled(rng)
                .toMutableList()
        } else {
            mutableListOf()
        }

        val initialTr = if (isSolo) 14 else 20
        val maxSoloGens = if (isSolo && preludeEnabled) 12 else 14
        val baseProd = if (effectiveCorpEra) MarsResourceBundle() else MarsResourceBundle(1, 1, 1, 1, 1, 1)

        val rawPlayers = seats.mapIndexed { idx, seat ->
            val offeredCorps = buildList {
                repeat(2) {
                    if (corpsPool.isNotEmpty()) add(corpsPool.removeAt(0))
                }
                add(MarsCorpCatalog.BEGINNER)
            }
            val offeredCards = buildList {
                repeat(10) {
                    if (deck.isNotEmpty()) add(deck.removeAt(0))
                }
            }
            val offeredPreludes = buildList {
                if (preludeEnabled) {
                    repeat(4) {
                        if (preludePool.isNotEmpty()) add(preludePool.removeAt(0))
                    }
                }
            }
            MarsPlayerState(
                seatIndex = idx,
                id = seat.id,
                name = seat.name,
                avatarId = seat.avatarId,
                colorHex = seat.colorHex,
                isBot = seat.isBot,
                onlineUid = seat.onlineUid,
                tr = initialTr,
                production = baseProd,
                offeredCorpIds = offeredCorps,
                offeredCardIds = offeredCards,
                offeredPreludeIds = offeredPreludes,
            )
        }
        val players = PlayerNameUtils.deduplicateNames(
            items = rawPlayers,
            nameSelector = { it.name },
            fallbackPrefix = "Corp",
            updater = { player, finalName -> player.copy(name = finalName) },
        )

        val baseHexes = TharsisAtlas.createInitialHexes()
        val hexes = if (isSolo) TharsisAtlas.placeSoloNeutralTiles(baseHexes, seed) else baseHexes

        val preludeSuffixEn = buildString {
            if (preludeEnabled) append(" + Prelude")
            if (bonusExpansionsEnabled) append(" + Expansions")
        }
        val preludeSuffixFa = buildString {
            if (preludeEnabled) append(" + پیش‌درآمد")
            if (bonusExpansionsEnabled) append(" + الحاقی")
        }
        val startLog = if (isSolo) {
            "Gen 1 · ${maxSoloGens}-Gen Solo$preludeSuffixEn Terraforming initialized (TR 14, 2 neutral cities & greeneries placed)."
        } else {
            "Gen 1 · ${players.size} megacorporations entering Tharsis (${if (effectiveCorpEra) "Corporate Era" else "Standard"}$preludeSuffixEn${if (effectiveDraft) " + Draft" else ""})."
        }
        val startEntry = MarsLogEntry(
            id = 1,
            generation = 1,
            category = MarsLogCategory.GENERATION,
            titleEn = "Generation 1 · Mission Initialized",
            titleFa = "نسل ۱ · آغاز ماموریت مریخ",
            detailEn = startLog,
            detailFa = if (isSolo) {
                "ماموریت تک‌نفره ${maxSoloGens} نسلی$preludeSuffixFa (TR ۱۴، ۲ شهر و ۲ فضای سبز بی‌طرف)"
            } else {
                "${players.size} شرکت وارد تارسیس شدند (${if (effectiveCorpEra) "عصر شرکت‌ها" else "استاندارد"}$preludeSuffixFa${if (effectiveDraft) " + درفت" else ""})"
            },
        )

        return MarsMatchState(
            matchId = matchId,
            mode = if (isSolo && mode != MarsPlayMode.ONLINE) MarsPlayMode.SOLO_14_GEN else mode,
            corporateEra = effectiveCorpEra,
            preludeEnabled = preludeEnabled,
            bonusExpansionsEnabled = bonusExpansionsEnabled,
            draftEnabled = effectiveDraft,
            generation = 1,
            maxSoloGenerations = maxSoloGens,
            temperature = MIN_TEMP,
            oxygen = 0,
            oceansPlaced = 0,
            firstPlayerIndex = 0,
            activePlayerIndex = 0,
            phase = MarsPhase.MARS_CORP_SELECT,
            hexes = hexes,
            deckIds = deck,
            discardIds = emptyList(),
            preludeDeckIds = preludePool,
            preludeDiscardIds = emptyList(),
            players = players,
            turnLog = listOf(startLog),
            structuredLog = listOf(startEntry),
            revision = 1,
            seed = seed,
        )
    }

    // -------------------------------------------------------------------------
    // 2. Queries: Tags, Values, Discounts, Requirements, Milestones, Awards
    // -------------------------------------------------------------------------

    fun countPlayerTags(
        player: MarsPlayerState,
        tag: MarsTag,
        includeEvents: Boolean = false,
        includeWild: Boolean = false,
    ): Int {
        var count = MarsCorpCatalog.get(player.corporationId).tags.count { it == tag }
        for (cid in player.playedCardIds) {
            val spec = MarsCardCatalog.get(cid) ?: continue
            if (spec.category == MarsCardCategory.EVENT_RED && !includeEvents) continue
            count += spec.tags.count { it == tag }
        }
        if (includeEvents) {
            for (cid in player.playedEventIds) {
                val spec = MarsCardCatalog.get(cid) ?: continue
                count += spec.tags.count { it == tag }
            }
        }
        if (includeWild && tag != MarsTag.WILD && tag != MarsTag.EVENT) {
            count += countPlayerTags(player, MarsTag.WILD, includeEvents = false, includeWild = false)
        }
        return count
    }

    fun steelValue(player: MarsPlayerState): Int {
        var value = 2
        for (cid in player.playedCardIds) {
            value += MarsCardCatalog.get(cid)?.passive?.steelValueBonus ?: 0
        }
        return value
    }

    fun titaniumValue(player: MarsPlayerState): Int {
        var value = 3
        if (player.corporationId == MarsCorpCatalog.PHOBOLOG) value += 1
        for (cid in player.playedCardIds) {
            value += MarsCardCatalog.get(cid)?.passive?.titaniumValueBonus ?: 0
        }
        return value
    }

    fun plantCostForGreenery(player: MarsPlayerState): Int =
        if (player.corporationId == MarsCorpCatalog.ECOLINE) 7 else 8

    fun globalRequirementTolerance(player: MarsPlayerState): Int {
        var tol = player.specialDesignNextBonus
        if (player.corporationId == MarsCorpCatalog.INVENTRIX) tol += 2
        for (cid in player.playedCardIds) {
            tol += MarsCardCatalog.get(cid)?.passive?.globalRequirementTolerance ?: 0
        }
        return tol
    }

    fun hasProtectedHabitats(player: MarsPlayerState): Boolean =
        player.playedCardIds.any { MarsCardCatalog.get(it)?.passive?.protectPlantsAndMicrobesAndAnimals == true }

    fun effectiveCardCost(player: MarsPlayerState, card: MarsCardSpec): Int {
        var cost = card.cost
        // Corporate discounts
        if (player.corporationId == MarsCorpCatalog.TERACTOR) {
            cost -= 3 * card.tags.count { it == MarsTag.EARTH }
        }
        if (player.corporationId == MarsCorpCatalog.THORGATE && MarsTag.POWER in card.tags) {
            cost -= 3
        }
        if (player.corporationId == MarsCorpCatalog.CHEUNG_SHING_MARS) {
            cost -= 2 * card.tags.count { it == MarsTag.BUILDING }
        }
        if (player.corporationId == MarsCorpCatalog.VALLEY_TRUST) {
            cost -= 2 * card.tags.count { it == MarsTag.SCIENCE }
        }
        // Played passive discounts
        for (cid in player.playedCardIds) {
            val p = MarsCardCatalog.get(cid)?.passive ?: continue
            cost -= p.discountAllCards
            if (p.discountTag != null && p.discountTagAmount > 0) {
                cost -= p.discountTagAmount * card.tags.count { it == p.discountTag }
            }
            if (p.discountCardsWithReq > 0 && card.requirement.hasAnyRequirement()) {
                cost -= p.discountCardsWithReq
            }
            if (p.discountEarthOrJovian > 0) {
                val ejCount = card.tags.count { it == MarsTag.EARTH || it == MarsTag.JOVIAN }
                cost -= p.discountEarthOrJovian * ejCount
            }
        }
        // Indentured Workers one-shot discount
        cost -= player.indenturedWorkersDiscount
        return cost.coerceAtLeast(0)
    }

    fun effectiveStandardProjectCost(player: MarsPlayerState, project: MarsStandardProject): Int {
        var cost = project.baseCost
        if (project == MarsStandardProject.POWER_PLANT && player.corporationId == MarsCorpCatalog.THORGATE) {
            cost -= 3
        }
        return cost.coerceAtLeast(0)
    }

    fun psychrophilesAvailable(player: MarsPlayerState, allowPsychrophiles: Boolean): Int =
        if (allowPsychrophiles && "p39_psychrophiles" in player.playedCardIds) {
            (player.cardResources["p39_psychrophiles"] ?: 0).coerceAtLeast(0)
        } else 0

    fun maxBuyingPower(
        player: MarsPlayerState,
        allowSteel: Boolean,
        allowTitanium: Boolean,
        allowPsychrophiles: Boolean = false,
    ): Int {
        var power = player.resources.mc
        if (player.corporationId == MarsCorpCatalog.HELION) power += player.resources.heat
        if (allowSteel) power += player.resources.steel * steelValue(player)
        if (allowTitanium) power += player.resources.titanium * titaniumValue(player)
        power += psychrophilesAvailable(player, allowPsychrophiles) * 2
        return power
    }

    fun computeOptimalPayment(
        player: MarsPlayerState,
        cost: Int,
        allowSteel: Boolean,
        allowTitanium: Boolean,
        allowPsychrophiles: Boolean = false,
    ): MarsPayment {
        var remaining = cost.coerceAtLeast(0)
        var microbesUsed = 0
        var tiUsed = 0
        var stUsed = 0
        var mcUsed = 0
        var htUsed = 0

        val availMicrobes = psychrophilesAvailable(player, allowPsychrophiles)
        if (availMicrobes > 0 && remaining > 0) {
            microbesUsed = minOf(availMicrobes, remaining / 2)
            remaining -= microbesUsed * 2
        }
        if (allowTitanium && remaining > 0 && player.resources.titanium > 0) {
            val tv = titaniumValue(player)
            tiUsed = minOf(player.resources.titanium, remaining / tv)
            remaining -= tiUsed * tv
        }
        if (allowSteel && remaining > 0 && player.resources.steel > 0) {
            val sv = steelValue(player)
            stUsed = minOf(player.resources.steel, remaining / sv)
            remaining -= stUsed * sv
        }
        if (remaining > 0 && player.resources.mc > 0) {
            mcUsed = minOf(player.resources.mc, remaining)
            remaining -= mcUsed
        }
        if (remaining > 0 && player.corporationId == MarsCorpCatalog.HELION && player.resources.heat > 0) {
            htUsed = minOf(player.resources.heat, remaining)
            remaining -= htUsed
        }
        // If still short, allow slight overpayment with 1 Microbe, Steel, or Titanium
        if (remaining > 0 && microbesUsed < availMicrobes) {
            microbesUsed++
            remaining = (remaining - 2).coerceAtLeast(0)
        }
        if (remaining > 0 && allowSteel && stUsed < player.resources.steel) {
            stUsed++
            remaining = (remaining - steelValue(player)).coerceAtLeast(0)
        }
        if (remaining > 0 && allowTitanium && tiUsed < player.resources.titanium) {
            tiUsed++
            remaining = (remaining - titaniumValue(player)).coerceAtLeast(0)
        }
        return MarsPayment(
            mc = mcUsed,
            steel = stUsed,
            titanium = tiUsed,
            heat = htUsed,
            psychrophilesMicrobes = microbesUsed,
        )
    }

    fun paymentCoversCost(
        player: MarsPlayerState,
        payment: MarsPayment,
        cost: Int,
        allowSteel: Boolean,
        allowTitanium: Boolean,
        allowPsychrophiles: Boolean = false,
    ): Boolean {
        if (payment.mc < 0 || payment.steel < 0 || payment.titanium < 0 || payment.heat < 0 || payment.psychrophilesMicrobes < 0) {
            return false
        }
        if (payment.mc > player.resources.mc) return false
        if (payment.steel > 0 && (!allowSteel || payment.steel > player.resources.steel)) return false
        if (payment.titanium > 0 && (!allowTitanium || payment.titanium > player.resources.titanium)) return false
        if (payment.heat > 0 && (player.corporationId != MarsCorpCatalog.HELION || payment.heat > player.resources.heat)) return false
        val availMicrobes = psychrophilesAvailable(player, allowPsychrophiles)
        if (payment.psychrophilesMicrobes > 0 && payment.psychrophilesMicrobes > availMicrobes) return false
        val total = payment.mc +
            payment.steel * steelValue(player) +
            payment.titanium * titaniumValue(player) +
            payment.heat +
            payment.psychrophilesMicrobes * 2
        return total >= cost
    }

    fun hasNonNegativeVpIcon(card: MarsCardSpec): Boolean =
        card.vpFormula != null && !(card.vpFormula is MarsVpFormula.Fixed && card.vpFormula.vp < 0)

    fun lowestProductionTracks(player: MarsPlayerState): List<MarsResourceType> {
        val minVal = MarsResourceType.entries.minOf { player.production[it] }
        return MarsResourceType.entries.filter { player.production[it] == minVal }
    }

    fun evaluateCardPlayability(
        state: MarsMatchState,
        player: MarsPlayerState,
        card: MarsCardSpec,
        ignoreGlobalRequirements: Boolean = false,
        extraDiscount: Int = 0,
    ): CardPlayability {
        val tol = globalRequirementTolerance(player)
        val req = card.requirement
        val effCost = (effectiveCardCost(player, card) - extraDiscount).coerceAtLeast(0)

        // 1. Global parameters (skipped under Ecology Experts)
        if (!ignoreGlobalRequirements) {
            req.minTemp?.let { minT ->
                if (state.temperature < minT - tol * 2) {
                    return CardPlayability(false, effCost, "Needs ${minT}°C", "نیاز به دمای ${minT}°C")
                }
            }
            req.maxTemp?.let { maxT ->
                if (state.temperature > maxT + tol * 2) {
                    return CardPlayability(false, effCost, "Max ${maxT}°C exceeded", "دما از ${maxT}°C گذشته")
                }
            }
            req.minOxygen?.let { minO ->
                if (state.oxygen < minO - tol) {
                    return CardPlayability(false, effCost, "Needs $minO% O₂", "نیاز به $minO٪ اکسیژن")
                }
            }
            req.maxOxygen?.let { maxO ->
                if (state.oxygen > maxO + tol) {
                    return CardPlayability(false, effCost, "Max $maxO% O₂ exceeded", "اکسیژن از $maxO٪ گذشته")
                }
            }
            req.minOceans?.let { minOc ->
                if (state.oceansPlaced < minOc - tol) {
                    return CardPlayability(false, effCost, "Needs $minOc Oceans", "نیاز به $minOc اقیانوس")
                }
            }
            req.maxOceans?.let { maxOc ->
                if (state.oceansPlaced > maxOc + tol) {
                    return CardPlayability(false, effCost, "Max $maxOc Oceans exceeded", "اقیانوس‌ها از $maxOc گذشته")
                }
            }
        }

        // 2. Tag requirements (Wild tags substitute 1-for-1 when checking your requirements)
        var remainingWild = countPlayerTags(player, MarsTag.WILD)
        for ((tag, needed) in req.requiredTags) {
            val have = countPlayerTags(player, tag)
            if (have < needed) {
                val deficit = needed - have
                if (deficit <= remainingWild) {
                    remainingWild -= deficit
                } else {
                    return CardPlayability(false, effCost, "Needs $needed ${tag.name.lowercase()} tags", "نیاز به $needed نشان ${tag.name}")
                }
            }
        }

        // 3. Min production requirements
        for ((resType, needed) in req.minProduction) {
            if (player.production[resType] < needed) {
                return CardPlayability(false, effCost, "Needs $needed ${resType.name} prod", "نیاز به تولید ${resType.name}")
            }
        }

        // 4. Own production decreases cannot drop below -5 (M€) or 0 (others)
        val pd = card.productionDelta
        if (pd.mc < 0 && player.production.mc + pd.mc < -5) {
            return CardPlayability(false, effCost, "M€ prod min is -5", "حداقل تولید M€ برابر ۵- است")
        }
        if (pd.steel < 0 && player.production.steel + pd.steel < 0) {
            return CardPlayability(false, effCost, "Not enough Steel prod", "تولید فولاد کافی نیست")
        }
        if (pd.titanium < 0 && player.production.titanium + pd.titanium < 0) {
            return CardPlayability(false, effCost, "Not enough Ti prod", "تولید تیتانیوم کافی نیست")
        }
        if (pd.plants < 0 && player.production.plants + pd.plants < 0) {
            return CardPlayability(false, effCost, "Not enough Plant prod", "تولید گیاه کافی نیست")
        }
        if (pd.energy < 0 && player.production.energy + pd.energy < 0) {
            return CardPlayability(false, effCost, "Needs ${-pd.energy} Energy prod", "نیاز به ${-pd.energy} تولید انرژی")
        }
        if (pd.heat < 0 && player.production.heat + pd.heat < 0) {
            return CardPlayability(false, effCost, "Not enough Heat prod", "تولید گرما کافی نیست")
        }

        // 5. Special card gates
        when (card.specialKey) {
            "REQUIRES_1_PLANT" -> if (player.resources.plants < 1) {
                return CardPlayability(false, effCost, "Needs 1 Plant", "نیاز به ۱ گیاه")
            }
            "REQUIRES_2_PLANTS" -> if (player.resources.plants < 2) {
                return CardPlayability(false, effCost, "Needs 2 Plants", "نیاز به ۲ گیاه")
            }
            "REQUIRES_5_HEAT" -> if (player.resources.heat < 5) {
                return CardPlayability(false, effCost, "Needs 5 Heat", "نیاز به ۵ گرما")
            }
            "REQUIRES_2_CITIES" -> if (state.hexes.count { it.isCityTile } < 2) {
                return CardPlayability(false, effCost, "Needs 2 Cities in play", "نیاز به ۲ شهر در بازی")
            }
            "ROBOTIC_WORKFORCE" -> {
                val hasBuildingProd = player.playedCardIds.any { cid ->
                    val sp = MarsCardCatalog.get(cid)
                    sp != null && MarsTag.BUILDING in sp.tags && sp.productionDelta != MarsResourceBundle()
                }
                if (!hasBuildingProd) {
                    return CardPlayability(false, effCost, "No Building card to copy", "کارت ساختمانی برای کپی نیست")
                }
            }
            "ADD_1_TO_ANY_CARD_WITH_RES" -> {
                if (player.cardResources.none { it.value >= 1 }) {
                    return CardPlayability(false, effCost, "No card with resources", "هیچ کارتی منبع ندارد")
                }
            }
            "SOIL_ENRICHMENT" -> {
                val hasMicrobe = player.cardResources.any { (cid, count) ->
                    count >= 1 && (cid == MarsCorpCatalog.RECYCLON || MarsCardCatalog.get(cid)?.cardResourceType == CardResourceType.MICROBE)
                }
                if (!hasMicrobe) {
                    return CardPlayability(false, effCost, "Needs 1 Microbe on a card", "نیاز به ۱ میکروب روی کارت")
                }
            }
            "PROJECT_INSPECTION" -> {
                if (usableActionCardsForRefresh(state, player).isEmpty()) {
                    return CardPlayability(false, effCost, "No used blue action to repeat", "اقدام آبی استفاده‌شده‌ای نیست")
                }
            }
        }

        // 6. Board & tile placement availability
        if (req.requiresAnyCityOnMars && state.hexes.none { !it.isOffBoard && it.isCityTile }) {
            return CardPlayability(false, effCost, "Needs a City on Mars", "نیاز به یک شهر روی مریخ")
        }
        req.minCitiesInPlay?.let { minC ->
            if (state.hexes.count { it.isCityTile } < minC) {
                return CardPlayability(false, effCost, "Needs $minC Cities in play", "نیاز به $minC شهر در بازی")
            }
        }
        req.minOwnGreeneries?.let { minG ->
            if (state.hexes.count { !it.isOffBoard && it.isGreeneryTile && it.ownerId == player.id } < minG) {
                return CardPlayability(false, effCost, "Needs $minG of your Greeneries", "نیاز به $minG فضای سبز خودتان")
            }
        }
        if (req.requiresCityAdjacentToOcean && !TharsisAtlas.hasCityAdjacentToOcean(state.hexes)) {
            return CardPlayability(false, effCost, "Needs a City next to Ocean", "نیاز به شهر همجوار اقیانوس")
        }
        if (req.requiresGreeneryOwned && state.hexes.none { !it.isOffBoard && it.isGreeneryTile }) {
            return CardPlayability(false, effCost, "Needs a Greenery on Mars", "نیاز به فضای سبز روی مریخ")
        }
        if (card.placeTile != null) {
            val validHexes = validHexesForCardTile(state, player.id, card)
            if (validHexes.isEmpty()) {
                return CardPlayability(false, effCost, "No valid board hex", "خانه مجاز روی نقشه نیست")
            }
        }

        // 7. Affordability
        val allowSteel = MarsTag.BUILDING in card.tags
        val allowTitanium = MarsTag.SPACE in card.tags
        val allowPsychrophiles = MarsTag.PLANT in card.tags
        if (maxBuyingPower(player, allowSteel, allowTitanium, allowPsychrophiles) < effCost) {
            return CardPlayability(false, effCost, "Needs $effCost M€", "نیاز به $effCost M€")
        }

        val optimal = computeOptimalPayment(player, effCost, allowSteel, allowTitanium, allowPsychrophiles)
        return CardPlayability(true, effCost, suggestedPayment = optimal)
    }

    fun validHexesForCardTile(state: MarsMatchState, playerId: String, card: MarsCardSpec): List<String> {
        val tile = card.placeTile ?: return emptyList()
        if (card.specialKey == "MANGROVE_ON_OCEAN" || card.specialKey == "GREENERY_ON_OCEAN") {
            return state.hexes.filter { !it.isOffBoard && it.isEmpty && it.isOceanReserved }.map { it.id }
        }
        return TharsisAtlas.validHexIdsForTile(tile, playerId, state.hexes, card.id)
    }

    fun milestoneProgress(state: MarsMatchState, player: MarsPlayerState, milestone: MarsMilestone): Pair<Int, Int> =
        when (milestone) {
            MarsMilestone.TERRAFORMER -> player.tr to 35
            MarsMilestone.MAYOR -> state.hexes.count { !it.isOffBoard && it.isCityTile && it.ownerId == player.id } to 3
            MarsMilestone.GARDENER -> state.hexes.count { !it.isOffBoard && it.isGreeneryTile && it.ownerId == player.id } to 3
            MarsMilestone.BUILDER -> countPlayerTags(player, MarsTag.BUILDING, includeWild = true) to 8
            MarsMilestone.PLANNER -> player.handCardIds.size to 16
        }

    fun canClaimMilestone(state: MarsMatchState, player: MarsPlayerState, milestone: MarsMilestone): Boolean {
        if (state.isSolo) return false
        if (state.claimedMilestones.size >= MAX_MILESTONES) return false
        if (milestone in state.claimedMilestones) return false
        if (maxBuyingPower(player, allowSteel = false, allowTitanium = false) < MILESTONE_COST) return false
        val (cur, req) = milestoneProgress(state, player, milestone)
        return cur >= req
    }

    fun nextAwardCost(state: MarsMatchState): Int? =
        AWARD_COSTS.getOrNull(state.fundedAwards.size)

    fun hasActionsRemaining(state: MarsMatchState, player: MarsPlayerState): Boolean =
        state.isSolo || player.actionsTakenThisTurn < 2

    fun draftPassTargetPlayer(state: MarsMatchState, playerId: String): MarsPlayerState? {
        val count = state.players.size
        if (count < 2) return null
        val idx = state.players.indexOfFirst { it.id == playerId }
        if (idx < 0) return null
        val passDir = if (state.generation % 2 == 0) 1 else -1
        return state.players[(idx + passDir + count) % count]
    }

    fun orderedRivalsForDraft(state: MarsMatchState, viewingPlayerId: String): List<MarsPlayerState> {
        val count = state.players.size
        if (count < 2) return emptyList()
        val idx = state.players.indexOfFirst { it.id == viewingPlayerId }
        if (idx < 0) return state.players.filter { it.id != viewingPlayerId }
        val passDir = if (state.generation % 2 == 0) 1 else -1
        return (1 until count).map { step ->
            state.players[(idx + passDir * step + count * 2) % count]
        }
    }

    fun canFundAward(state: MarsMatchState, player: MarsPlayerState, award: MarsAward): Boolean {
        if (state.isSolo) return false
        if (award in state.fundedAwards) return false
        val cost = nextAwardCost(state) ?: return false
        return maxBuyingPower(player, allowSteel = false, allowTitanium = false) >= cost
    }

    fun awardScoreForPlayer(state: MarsMatchState, player: MarsPlayerState, award: MarsAward): Int =
        when (award) {
            MarsAward.LANDLORD -> state.hexes.count { !it.isOffBoard && !it.isEmpty && it.ownerId == player.id }
            MarsAward.BANKER -> player.production.mc
            MarsAward.SCIENTIST -> countPlayerTags(player, MarsTag.SCIENCE)
            MarsAward.THERMALIST -> player.resources.heat
            MarsAward.MINER -> player.resources.steel + player.resources.titanium
        }

    private fun usableActionCardsForRefresh(state: MarsMatchState, player: MarsPlayerState): List<String> {
        val cleared = player.copy(usedActionCardIds = emptySet())
        return player.usedActionCardIds.filter { cid ->
            cid != MarsCorpCatalog.VIRON &&
                MarsCardCatalog.get(cid)?.action != null &&
                canActivateCardAction(state, cleared, cid)
        }
    }

    fun canActivateCardAction(state: MarsMatchState, player: MarsPlayerState, cardId: String): Boolean {
        if (cardId in player.usedActionCardIds) return false
        if (cardId == MarsCorpCatalog.UNMI) {
            return player.corporationId == MarsCorpCatalog.UNMI &&
                player.trRaisedThisGeneration &&
                maxBuyingPower(player, false, false) >= 3
        }
        if (cardId == MarsCorpCatalog.ROBINSON_INDUSTRIES) {
            return player.corporationId == MarsCorpCatalog.ROBINSON_INDUSTRIES &&
                maxBuyingPower(player, false, false) >= 4
        }
        if (cardId == MarsCorpCatalog.FACTORUM) {
            return player.corporationId == MarsCorpCatalog.FACTORUM &&
                (player.resources.energy == 0 || maxBuyingPower(player, false, false) >= 3)
        }
        if (cardId == MarsCorpCatalog.VIRON) {
            return player.corporationId == MarsCorpCatalog.VIRON &&
                usableActionCardsForRefresh(state, player).isNotEmpty()
        }
        val spec = MarsCardCatalog.get(cardId) ?: return false
        val act = spec.action ?: return false
        if (player.resources.energy < act.energyCost) return false
        if (player.resources.heat < act.heatCost) return false
        if (player.resources.steel < act.steelCost) return false
        if (player.resources.titanium < act.titaniumCost) return false
        if (player.resources.plants < act.plantCost) return false
        if (act.mcCost > 0) {
            val allowSteel = act.specialKey == "PLACE_OCEAN_STEEL"
            val allowTi = act.specialKey == "PLACE_OCEAN_TI"
            if (maxBuyingPower(player, allowSteel, allowTi) < act.mcCost) return false
        }
        when (act.specialKey) {
            "DECREASE_ENERGY_PROD_1" -> if (player.production.energy < 1) return false
            "ELECTRO_CATAPULT" -> if (player.resources.plants < 1 && player.resources.steel < 1) return false
            "POWER_INFRASTRUCTURE" -> if (player.resources.energy < 1) return false
            "PLACE_OCEAN_STEEL", "PLACE_OCEAN_TI" -> if (state.oceansPlaced >= MAX_OCEANS) return false
            "COMET_AIMING_ACT" -> {
                val ast = player.cardResources[cardId] ?: 0
                val canAdd = player.resources.titanium >= 1
                val canSpend = ast >= 1 && state.oceansPlaced < MAX_OCEANS
                if (!canAdd && !canSpend) return false
            }
            "DIRECTED_IMPACTORS_ACT" -> {
                val ast = player.cardResources[cardId] ?: 0
                val canAdd = maxBuyingPower(player, false, true) >= 6
                val canSpend = ast >= 1 && state.temperature < MAX_TEMP
                if (!canAdd && !canSpend) return false
            }
            "MOHOLE_LAKE_ACT" -> {
                val hasTarget = resourceHolderIds(player).any { cid ->
                    cid != cardId && cardResourceTypeOf(cid) in setOf(CardResourceType.MICROBE, CardResourceType.ANIMAL)
                }
                if (!hasTarget) return false
            }
            "MARTIAN_ZOO_ACT" -> if ((player.cardResources[cardId] ?: 0) < 1) return false
        }
        if (act.addTargetCardResourceType != CardResourceType.NONE) {
            val hasTarget = resourceHolderIds(player).any { cid ->
                cardResourceTypeOf(cid) == act.addTargetCardResourceType
            }
            if (!hasTarget) return false
        }
        if (act.stealCardResourceType != CardResourceType.NONE) {
            if (eligibleStealCardTargets(state, player.id, cardId, act.stealCardResourceType).isEmpty()) {
                return false
            }
        }
        return true
    }

    private fun cardResourceTypeOf(holderId: String): CardResourceType {
        MarsCardCatalog.get(holderId)?.cardResourceType?.let { type ->
            if (type != CardResourceType.NONE) return type
        }
        return when (holderId) {
            MarsCorpCatalog.RECYCLON -> CardResourceType.MICROBE
            MarsCorpCatalog.ARKLIGHT -> CardResourceType.ANIMAL
            else -> CardResourceType.NONE
        }
    }

    private fun resourceHolderIds(player: MarsPlayerState): List<String> =
        if (cardResourceTypeOf(player.corporationId) != CardResourceType.NONE) {
            player.playedCardIds + player.corporationId
        } else {
            player.playedCardIds
        }

    private fun eligibleStealCardTargets(
        state: MarsMatchState,
        actorId: String,
        sourceCardId: String,
        resourceType: CardResourceType,
    ): List<Pair<String, String>> {
        val protectedTypes = setOf(CardResourceType.ANIMAL, CardResourceType.MICROBE)
        val targets = mutableListOf<Pair<String, String>>()
        for (owner in state.players) {
            if (owner.id != actorId && resourceType in protectedTypes && hasProtectedHabitats(owner)) {
                continue
            }
            for ((cid, count) in owner.cardResources) {
                if (count <= 0 || cid == sourceCardId) continue
                if (cardResourceTypeOf(cid) == resourceType) {
                    targets += owner.id to cid
                }
            }
        }
        return targets
    }

    private fun enqueuePrompt(state: MarsMatchState, prompt: MarsPendingPrompt): MarsMatchState =
        if (state.pendingPrompt == null) {
            state.copy(pendingPrompt = prompt)
        } else {
            state.copy(queuedPrompts = state.queuedPrompts + prompt)
        }

    // -------------------------------------------------------------------------
    // 3. Action Reducer (Pure Immutable State Transition)
    // -------------------------------------------------------------------------

    fun applyAction(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase == MarsPhase.MARS_GAME_OVER) {
            return Result.failure(IllegalStateException("Match is already finished."))
        }
        val next = when (action.kind) {
            MarsActionKind.CONFIRM_CORP_AND_CARDS -> handleCorpAndCardsConfirm(state, action)
            MarsActionKind.PLAY_PRELUDE_CARD -> handlePlayPreludeCard(state, action)
            MarsActionKind.PICK_DRAFT_CARD -> handleDraftPick(state, action)
            MarsActionKind.CONFIRM_RESEARCH_BUY -> handleResearchBuy(state, action)
            MarsActionKind.PLAY_PROJECT_CARD -> handlePlayProjectCard(state, action)
            MarsActionKind.ACTIVATE_CARD_ACTION -> handleActivateCardAction(state, action)
            MarsActionKind.USE_STANDARD_PROJECT -> handleStandardProject(state, action)
            MarsActionKind.CONVERT_PLANTS_TO_GREENERY -> handleConvertPlants(state, action)
            MarsActionKind.CONVERT_HEAT_TO_TEMP -> handleConvertHeat(state, action)
            MarsActionKind.CLAIM_MILESTONE -> handleClaimMilestone(state, action)
            MarsActionKind.FUND_AWARD -> handleFundAward(state, action)
            MarsActionKind.UNDO_MILESTONE_OR_AWARD -> handleUndoMilestoneOrAward(state, action)
            MarsActionKind.RESOLVE_HEX_PROMPT -> handleResolveHexPrompt(state, action)
            MarsActionKind.RESOLVE_TARGET_PLAYER_PROMPT -> handleResolveTargetPlayerPrompt(state, action)
            MarsActionKind.RESOLVE_CARD_PROMPT -> handleResolveCardPrompt(state, action)
            MarsActionKind.RESOLVE_AWARD_PROMPT -> handleResolveAwardPrompt(state, action)
            MarsActionKind.RESOLVE_PRODUCTION_PROMPT -> handleResolveProductionPrompt(state, action)
            MarsActionKind.RESOLVE_OPTION_PROMPT -> handleResolveOptionPrompt(state, action)
            MarsActionKind.RESOLVE_KEEP_CARDS_PROMPT -> handleResolveKeepCardsPrompt(state, action)
            MarsActionKind.RESOLVE_REFRESH_ACTION_PROMPT -> handleResolveRefreshActionPrompt(state, action)
            MarsActionKind.RESOLVE_SELL_PATENTS -> handleResolveSellPatents(state, action)
            MarsActionKind.RESOLVE_ELECTRO_CATAPULT -> handleResolveElectroCatapult(state, action)
            MarsActionKind.SKIP_OPTIONAL_PROMPT -> handleSkipOptionalPrompt(state, action)
            MarsActionKind.END_TURN -> handleEndTurn(state, action)
            MarsActionKind.PASS_GENERATION -> handlePassGeneration(state, action)
            MarsActionKind.FINISH_FINAL_GREENERY -> handleFinishFinalGreenery(state, action)
        }
        return next.map { updated -> updated.copy(revision = state.revision + 1) }
    }

    // -------------------------------------------------------------------------
    // 4. Phase Handlers: Setup, Research Draft, Research Buy
    // -------------------------------------------------------------------------

    private fun handleCorpAndCardsConfirm(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_CORP_SELECT) {
            return Result.failure(IllegalStateException("Not in corporation selection phase."))
        }
        val pIdx = state.players.indexOfFirst { it.id == action.playerId }
        if (pIdx < 0) return Result.failure(IllegalArgumentException("Unknown player."))
        val player = state.players[pIdx]
        if (player.setupConfirmed) return Result.success(state)

        val corpId = action.corporationId ?: player.offeredCorpIds.firstOrNull()
            ?: return Result.failure(IllegalArgumentException("Corporation required."))
        if (corpId !in player.offeredCorpIds) {
            return Result.failure(IllegalArgumentException("Corporation not offered to this seat."))
        }
        val corp = MarsCorpCatalog.get(corpId)
        val keptCards = if (corp.isBeginner) {
            player.offeredCardIds
        } else {
            action.cardIds.filter { it in player.offeredCardIds }.distinct()
        }
        val cardCost = if (corp.isBeginner) 0 else keptCards.size * 3
        if (cardCost > corp.startingMc) {
            return Result.failure(IllegalArgumentException("Cannot afford ${keptCards.size} starting cards."))
        }

        val discarded = player.offeredCardIds.filterNot { it in keptCards }
        val expectedPreludes = minOf(2, player.offeredPreludeIds.size)
        val chosenPreludes = action.preludeIds.filter { it in player.offeredPreludeIds }.distinct()
        if (expectedPreludes > 0 && chosenPreludes.size != expectedPreludes) {
            return Result.failure(IllegalArgumentException("Choose exactly $expectedPreludes Prelude cards."))
        }
        val discardedPreludes = player.offeredPreludeIds.filterNot { it in chosenPreludes }

        var updatedPlayer = player.copy(
            corporationId = corp.id,
            resources = corp.startingResources.copy(mc = corp.startingMc - cardCost),
            production = player.production.plus(corp.startingProduction, mcMin = -5, otherMin = 0),
            handCardIds = keptCards,
            offeredCorpIds = emptyList(),
            offeredCardIds = emptyList(),
            offeredPreludeIds = emptyList(),
            pendingPreludeIds = chosenPreludes,
            setupConfirmed = true,
        )

        // Saturn Systems own Jovian tag immediately triggers +1 M€ prod
        if (corp.id == MarsCorpCatalog.SATURN_SYSTEMS) {
            updatedPlayer = updatedPlayer.copy(
                production = updatedPlayer.production.add(MarsResourceType.MC, 1, minVal = -5),
            )
        }
        // Manutech gains +1 Steel immediately for its own +1 Steel production
        if (corp.id == MarsCorpCatalog.MANUTECH) {
            updatedPlayer = updatedPlayer.copy(
                resources = updatedPlayer.resources.add(MarsResourceType.STEEL, 1),
            )
        }
        // Arklight starts with 1 Animal on itself; Recyclon starts with 1 Microbe on itself
        if (corp.id == MarsCorpCatalog.ARKLIGHT || corp.id == MarsCorpCatalog.RECYCLON) {
            updatedPlayer = updatedPlayer.copy(
                cardResources = updatedPlayer.cardResources + (corp.id to 1),
            )
        }
        // Splice's own Microbe tag grants +4 M€ (+2 as player + 2 as Splice)
        if (corp.id == MarsCorpCatalog.SPLICE) {
            updatedPlayer = updatedPlayer.copy(
                resources = updatedPlayer.resources.add(MarsResourceType.MC, 4),
            )
        }

        var working = state.copy(
            players = state.players.toMutableList().also { it[pIdx] = updatedPlayer },
            discardIds = state.discardIds + discarded,
            preludeDiscardIds = state.preludeDiscardIds + discardedPreludes,
        )

        // Inventrix draws 3 cards immediately; Point Luna draws 1 card for its own Earth tag
        if (corp.firstActionKey == "DRAW_3") {
            working = drawCardsForPlayer(working, player.id, 3)
        }
        if (corp.id == MarsCorpCatalog.POINT_LUNA) {
            working = drawCardsForPlayer(working, player.id, 1)
        }

        val finalStarting = working.playerById(player.id) ?: updatedPlayer
        val extraEn = buildList {
            if (chosenPreludes.isNotEmpty()) add("Picked ${chosenPreludes.size} Preludes")
            if (corp.firstActionKey == "DRAW_3") add("Inventrix drew 3 cards")
            if (corp.id == MarsCorpCatalog.POINT_LUNA) add("Point Luna drew 1 card (Earth)")
            if (corp.id == MarsCorpCatalog.SATURN_SYSTEMS) add("+1 M€ prod (Jovian)")
        }.joinToString(" · ")
        val extraFa = buildList {
            if (chosenPreludes.isNotEmpty()) add("${chosenPreludes.size} کارت پیش‌درآمد")
            if (corp.firstActionKey == "DRAW_3") add("اینونتریکس ۳ کارت کشید")
            if (corp.id == MarsCorpCatalog.POINT_LUNA) add("پوینت لونا ۱ کارت کشید")
            if (corp.id == MarsCorpCatalog.SATURN_SYSTEMS) add("+۱ تولید M€")
        }.joinToString(" · ")

        working = MarsTelemetryLogFormatter.appendLog(
            working,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CORPORATION,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                corporationId = corp.id,
                paidCostMc = cardCost,
                paymentSummary = if (corp.isBeginner) "0 M€ (Beginner)" else "$cardCost M€ (${keptCards.size} × 3 M€)",
                titleEn = "${player.name} leads ${corp.nameEn}",
                titleFa = "${player.name} شرکت ${corp.nameFa} را هدایت می‌کند",
                detailEn = listOfNotNull(
                    "Kept ${keptCards.size} starting cards · Starting M€: ${finalStarting.resources.mc}",
                    extraEn.ifBlank { null },
                ).joinToString(" · "),
                detailFa = listOfNotNull(
                    "${keptCards.size} کارت اولیه نگه داشت · M€ شروع: ${finalStarting.resources.mc}",
                    extraFa.ifBlank { null },
                ).joinToString(" · "),
            ),
            plainLine = "${player.name} leads ${corp.nameEn} (${keptCards.size} cards kept).",
        )

        // If all players have confirmed their corporations, enter Prelude Phase (if any) or Action Phase!
        if (working.players.all { it.setupConfirmed }) {
            working = if (working.preludeEnabled && working.players.any { it.pendingPreludeIds.isNotEmpty() }) {
                val firstPlayerIdx = (0 until working.players.size)
                    .map { (working.firstPlayerIndex + it) % working.players.size }
                    .firstOrNull { working.players[it].pendingPreludeIds.isNotEmpty() }
                    ?: working.firstPlayerIndex
                MarsTelemetryLogFormatter.appendLog(
                    working.copy(
                        phase = MarsPhase.MARS_PRELUDE,
                        activePlayerIndex = firstPlayerIdx,
                    ),
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.GENERATION,
                        titleEn = "Prelude Phase Begins",
                        titleFa = "آغاز فاز پیش‌درآمد",
                        detailEn = "Players play their 2 Prelude cards in turn order.",
                        detailFa = "بازیکنان ۲ کارت پیش‌درآمد خود را به ترتیب نوبت بازی می‌کنند.",
                    ),
                    plainLine = "Prelude Phase begins — play 2 Prelude cards in turn order.",
                )
            } else {
                checkOpeningCorpAction(
                    working.copy(
                        phase = MarsPhase.MARS_ACTION,
                        activePlayerIndex = working.firstPlayerIndex,
                    ),
                )
            }
        } else {
            // Advance focus to next unconfirmed player (helpful for Pass & Play)
            val nextUnconfirmed = working.players.indexOfFirst { !it.setupConfirmed }
            if (nextUnconfirmed >= 0) {
                working = working.copy(activePlayerIndex = nextUnconfirmed)
            }
        }
        return Result.success(working)
    }

    private fun handlePlayPreludeCard(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_PRELUDE || state.pendingPrompt != null) {
            return Result.failure(IllegalStateException("Not ready to play a Prelude card right now."))
        }
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (active.id != action.playerId) {
            return Result.failure(IllegalStateException("It is ${active.name}'s turn to play Preludes."))
        }
        val cardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing Prelude cardId."))
        if (cardId !in active.pendingPreludeIds) {
            return Result.failure(IllegalArgumentException("Prelude card is not in your pending hand."))
        }

        val withoutCard = updatePlayer(state, active.id) {
            it.copy(pendingPreludeIds = it.pendingPreludeIds.filterNot { pid -> pid == cardId })
        }
        val resolved = resolvePreludeCard(withoutCard, active.id, cardId)
        return Result.success(advanceAfterPromptResolved(resolved))
    }

    private fun resolvePreludeCard(
        state: MarsMatchState,
        playerId: String,
        preludeId: String,
    ): MarsMatchState {
        val player = state.playerById(playerId) ?: return state
        val prelude = MarsCardCatalog.get(preludeId) ?: return state

        // Official Prelude fallback: if a paid Prelude (e.g., Aquifer Turbines, Business Empire, Galilean Mining, Huge Asteroid)
        // cannot be afforded or produces invalid negative prod, discard it and gain +15 M€.
        if ((prelude.cost > 0 && maxBuyingPower(player, false, false) < prelude.cost) ||
            (prelude.productionDelta.mc < 0 && player.production.mc + prelude.productionDelta.mc < -5)
        ) {
            val fallbackState = updatePlayer(state, playerId) {
                it.copy(resources = it.resources.add(MarsResourceType.MC, 15))
            }.copy(preludeDiscardIds = state.preludeDiscardIds + preludeId)
            return MarsTelemetryLogFormatter.appendLog(
                fallbackState,
                MarsLogEntry(
                    generation = fallbackState.generation,
                    category = MarsLogCategory.CARD_PLAYED,
                    actorPlayerId = player.id,
                    actorName = player.name,
                    actorColorHex = player.colorHex,
                    cardId = prelude.id,
                    deltasSummary = "+15 M€ (Prelude discarded)",
                    titleEn = "${player.name} discarded Prelude ${prelude.nameEn}",
                    titleFa = "${player.name} پیش‌درآمد ${prelude.nameFa} را دور انداخت",
                    detailEn = "Unaffordable (${prelude.cost} M€ needed) → gained +15 M€ fallback",
                    detailFa = "عدم امکان پرداخت ← دریافت ۱۵ M€ جایگزین",
                ),
                plainLine = "${player.name} discarded ${prelude.nameEn} for +15 M€.",
            )
        }

        val pay = if (prelude.cost > 0) computeOptimalPayment(player, prelude.cost, allowSteel = false, allowTitanium = false) else MarsPayment()
        var working = updatePlayer(state, playerId) { p ->
            p.copy(
                resources = spendPayment(p.resources, pay),
                playedCardIds = p.playedCardIds + prelude.id,
            )
        }
        val stateAfterPayment = working
        val structStartIdx = stateAfterPayment.structuredLog.size
        val plainStartIdx = stateAfterPayment.turnLog.size

        // Tag triggers (e.g. Point Luna on Earth Preludes, Saturn Systems on Jovian Preludes)
        working = applyTagPlayTriggers(working, playerId, prelude)

        if (prelude.productionDelta != MarsResourceBundle()) {
            working = updatePlayer(working, playerId) {
                it.copy(production = it.production.plus(prelude.productionDelta, mcMin = -5, otherMin = 0))
            }
        }
        if (prelude.resourceDelta != MarsResourceBundle()) {
            working = updatePlayer(working, playerId) {
                it.copy(resources = it.resources.plus(prelude.resourceDelta, mcMin = 0, otherMin = 0))
            }
        }
        if (prelude.trDelta != 0) working = raisePlayerTr(working, playerId, prelude.trDelta)
        if (prelude.tempSteps > 0) working = raiseTemperature(working, playerId, prelude.tempSteps)
        if (prelude.oxygenSteps > 0) working = raiseOxygen(working, playerId, prelude.oxygenSteps)
        if (prelude.drawCards > 0) working = drawCardsForPlayer(working, playerId, prelude.drawCards)

        // Special Prelude deck reveals & choices
        when (prelude.specialKey) {
            "REVEAL_2_PLANT_CARDS" -> {
                working = revealTwoCardsWithTagForPlayer(working, playerId, MarsTag.PLANT)
            }
            "REVEAL_2_SPACE_CARDS" -> {
                working = revealTwoCardsWithTagForPlayer(working, playerId, MarsTag.SPACE)
            }
            "REVEAL_2_MICROBE_CARDS" -> {
                working = revealTwoCardsWithTagForPlayer(working, playerId, MarsTag.MICROBE)
            }
            "REVEAL_2_REQ_CARDS" -> {
                working = revealCardsMatching(working, playerId, 2) { it.requirement.hasAnyRequirement() }
            }
            "PRELUDE_CORPORATE_ARCHIVES" -> {
                val drawn = mutableListOf<String>()
                repeat(7) {
                    val (nextState, cid) = popTopCard(working)
                    working = nextState
                    if (cid != null) drawn += cid
                }
                if (drawn.size <= 2) {
                    working = updatePlayer(working, playerId) { it.copy(handCardIds = it.handCardIds + drawn) }
                } else {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_KEEP_CARDS,
                            playerId = playerId,
                            sourceCardId = prelude.id,
                            remainingCount = 2,
                            candidateCardIds = drawn,
                            titleEn = "Corporate Archives: Pick 2 of 7 cards to keep",
                            titleFa = "بایگانی شرکت: ۲ کارت از ۷ کارت را نگه دارید",
                        ),
                    )
                }
            }
            "PRELUDE_NEW_PARTNER" -> {
                if (working.preludeDeckIds.isNotEmpty()) {
                    val drawn = working.preludeDeckIds.take(2)
                    val remaining = working.preludeDeckIds.drop(drawn.size)
                    working = working.copy(
                        preludeDeckIds = remaining,
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE,
                            playerId = playerId,
                            sourceCardId = prelude.id,
                            candidateCardIds = drawn,
                            titleEn = "New Partner: Choose 1 of 2 Preludes to play",
                            titleFa = "شریک جدید: ۱ پیش‌درآمد از ۲ کارت انتخاب و بازی کنید",
                        ),
                    )
                }
            }
        }

        // Prelude board placements
        if (prelude.placeTile != null) {
            val validHexes = validHexesForCardTile(working, playerId, prelude)
            if (validHexes.isNotEmpty()) {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_TILE,
                        playerId = playerId,
                        sourceCardId = prelude.id,
                        tileType = prelude.placeTile,
                        validHexIds = validHexes,
                        titleEn = "${prelude.nameEn}: Place ${MarsTelemetryLogFormatter.formatTileName(prelude.placeTile, false)}",
                        titleFa = "${prelude.nameFa}: مکان ${MarsTelemetryLogFormatter.formatTileName(prelude.placeTile, true)} را انتخاب کنید",
                    ),
                )
            }
        }
        if (prelude.oceanCount > 0 && working.oceansPlaced < MAX_OCEANS) {
            val oceansToPlace = minOf(prelude.oceanCount, MAX_OCEANS - working.oceansPlaced)
            val validOceans = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, playerId, working.hexes)
            if (validOceans.isNotEmpty()) {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_OCEAN,
                        playerId = playerId,
                        sourceCardId = prelude.id,
                        tileType = MarsTileType.OCEAN,
                        remainingCount = oceansToPlace,
                        validHexIds = validOceans,
                        titleEn = "${prelude.nameEn}: Place $oceansToPlace Ocean tile(s)",
                        titleFa = "${prelude.nameFa}: مکان $oceansToPlace اقیانوس را انتخاب کنید",
                    ),
                )
            }
        }

        // Special Prelude immediate card play (Ecology Experts / Eccentric Sponsor)
        if (prelude.specialKey == "PRELUDE_ECOLOGY_EXPERTS" || prelude.specialKey == "PRELUDE_ECCENTRIC_SPONSOR") {
            val curPlayer = working.playerById(playerId)
            val ignoreGlobal = prelude.specialKey == "PRELUDE_ECOLOGY_EXPERTS"
            val extraDisc = if (prelude.specialKey == "PRELUDE_ECCENTRIC_SPONSOR") 25 else 0
            val candidateIds = curPlayer?.handCardIds?.filter { cid ->
                val spec = MarsCardCatalog.get(cid) ?: return@filter false
                evaluateCardPlayability(
                    working,
                    curPlayer,
                    spec,
                    ignoreGlobalRequirements = ignoreGlobal,
                    extraDiscount = extraDisc,
                ).canPlay
            }.orEmpty()
            if (candidateIds.isNotEmpty() && working.pendingPrompt == null) {
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.PLAY_CARD_FROM_PRELUDE,
                        playerId = playerId,
                        sourceCardId = prelude.id,
                        candidateCardIds = candidateIds,
                        titleEn = if (ignoreGlobal) {
                            "Ecology Experts: Play 1 card ignoring global requirements"
                        } else {
                            "Eccentric Sponsor: Play 1 card (-25 M€)"
                        },
                        titleFa = if (ignoreGlobal) {
                            "متخصصان بوم‌شناسی: ۱ کارت بدون شرط جهانی بازی کنید"
                        } else {
                            "حامی غیرعادی: ۱ کارت با ۲۵ M€ تخفیف بازی کنید"
                        },
                        optional = true,
                    ),
                )
            }
        }

        val payEn = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false)
        val payFa = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, true)
        val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(stateAfterPayment, working, playerId, false)
        val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(stateAfterPayment, working, playerId, true)
        val pendingNoteEn = working.pendingPrompt?.takeIf { it.playerId == playerId }?.let { "Pending: ${it.titleEn}" }
        val pendingNoteFa = working.pendingPrompt?.takeIf { it.playerId == playerId }?.let { "در انتظار: ${it.titleFa}" }
        working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
            state = working,
            structuredStartIndex = structStartIdx,
            plainStartIndex = plainStartIdx,
            entry = MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CARD_PLAYED,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                cardId = prelude.id,
                paidCostMc = prelude.cost.takeIf { it > 0 },
                paymentSummary = payEn,
                deltasSummary = diffEn,
                titleEn = "${player.name} played Prelude: ${prelude.nameEn}",
                titleFa = "${player.name} پیش‌درآمد ${prelude.nameFa} را بازی کرد",
                detailEn = listOfNotNull(if (prelude.cost > 0) "Paid: $payEn" else null, diffEn.ifBlank { null }, pendingNoteEn).joinToString(" · "),
                detailFa = listOfNotNull(if (prelude.cost > 0) "پرداخت: $payFa" else null, diffFa.ifBlank { null }, pendingNoteFa).joinToString(" · "),
            ),
            plainLine = "${player.name} played Prelude ${prelude.nameEn}${if (diffEn.isNotBlank()) " [$diffEn]" else ""}.",
        )
        return working
    }

    private fun revealTwoCardsWithTagForPlayer(
        state: MarsMatchState,
        playerId: String,
        targetTag: MarsTag,
    ): MarsMatchState = revealCardsMatching(state, playerId, 2) { targetTag in it.tags }

    private fun revealCardsMatching(
        state: MarsMatchState,
        playerId: String,
        targetCount: Int,
        predicate: (MarsCardSpec) -> Boolean,
    ): MarsMatchState {
        var working = state
        val matched = mutableListOf<String>()
        val nonMatching = mutableListOf<String>()
        val maxIterations = working.deckIds.size + working.discardIds.size
        var count = 0
        while (matched.size < targetCount && count <= maxIterations) {
            count++
            val (nextState, cid) = popTopCard(working)
            working = nextState
            if (cid == null) break
            val spec = MarsCardCatalog.get(cid)
            if (spec != null && predicate(spec)) {
                matched += cid
            } else {
                nonMatching += cid
            }
        }
        return updatePlayer(
            working.copy(discardIds = working.discardIds + nonMatching),
            playerId,
        ) { p ->
            p.copy(handCardIds = p.handCardIds + matched)
        }
    }

    private fun checkOpeningCorpAction(state: MarsMatchState): MarsMatchState {
        val active = state.activePlayer ?: return state
        if (state.phase != MarsPhase.MARS_ACTION ||
            state.generation != 1 ||
            state.pendingPrompt != null ||
            active.corpFirstActionDone
        ) {
            return state
        }
        when (active.corporationId) {
            MarsCorpCatalog.THARSIS_REPUBLIC -> {
                val validHexes = TharsisAtlas.validHexIdsForTile(MarsTileType.CITY, active.id, state.hexes)
                if (validHexes.isNotEmpty()) {
                    return updatePlayer(state, active.id) { it.copy(corpFirstActionDone = true) }.copy(
                        mandatoryFirstActionPending = true,
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.PLACE_TILE,
                            playerId = active.id,
                            sourceCardId = MarsCorpCatalog.THARSIS_REPUBLIC,
                            tileType = MarsTileType.CITY,
                            validHexIds = validHexes,
                            titleEn = "Tharsis Republic First Action: Place your starting City",
                            titleFa = "اقدام اول جمهوری تارسیس: شهر آغازین خود را بسازید",
                        ),
                    )
                }
            }
            MarsCorpCatalog.VALLEY_TRUST -> {
                if (state.preludeDeckIds.isNotEmpty()) {
                    val drawnPreludes = state.preludeDeckIds.take(3)
                    val remainingDeck = state.preludeDeckIds.drop(drawnPreludes.size)
                    return updatePlayer(state, active.id) { it.copy(corpFirstActionDone = true) }.copy(
                        preludeDeckIds = remainingDeck,
                        mandatoryFirstActionPending = true,
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE,
                            playerId = active.id,
                            sourceCardId = MarsCorpCatalog.VALLEY_TRUST,
                            candidateCardIds = drawnPreludes,
                            titleEn = "Valley Trust First Action: Choose 1 of 3 Preludes to play",
                            titleFa = "اقدام اول تراست ولی: ۱ پیش‌درآمد از ۳ کارت انتخاب و بازی کنید",
                        ),
                    )
                }
            }
            MarsCorpCatalog.VITOR -> {
                if (!state.isSolo && state.fundedAwards.size < MAX_AWARDS) {
                    return updatePlayer(state, active.id) { it.copy(corpFirstActionDone = true) }.copy(
                        mandatoryFirstActionPending = true,
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_FREE_AWARD,
                            playerId = active.id,
                            sourceCardId = MarsCorpCatalog.VITOR,
                            titleEn = "Vitor First Action: Fund an Award for free (0 M€)",
                            titleFa = "اقدام اول ویتور: یک جایزه را رایگان حمایت مالی کنید (۰ M€)",
                        ),
                    )
                }
            }
            MarsCorpCatalog.SPLICE -> {
                val beforeHand = active.handCardIds.size
                var nextState = revealCardsMatching(
                    updatePlayer(state, active.id) {
                        it.copy(corpFirstActionDone = true, actionsTakenThisTurn = it.actionsTakenThisTurn + 1)
                    },
                    active.id,
                    1,
                ) { MarsTag.MICROBE in it.tags }
                val drawn = (nextState.playerById(active.id)?.handCardIds?.size ?: 0) - beforeHand
                nextState = MarsTelemetryLogFormatter.appendLog(
                    nextState,
                    MarsLogEntry(
                        generation = nextState.generation,
                        category = MarsLogCategory.CARD_ACTION,
                        actorPlayerId = active.id,
                        actorName = active.name,
                        actorColorHex = active.colorHex,
                        corporationId = MarsCorpCatalog.SPLICE,
                        deltasSummary = "+$drawn Microbe card",
                        titleEn = "${active.name} revealed a Microbe card (Splice)",
                        titleFa = "${active.name} یک کارت میکروب کشید (اسپلایس)",
                        detailEn = "Splice First Action: Revealed until a Microbe tag card",
                        detailFa = "اقدام اول اسپلایس: کشیدن تا اولین کارت با نشان میکروب",
                    ),
                    plainLine = "${active.name} (Splice) first action drew a Microbe card.",
                )
                return maybeAutoAdvanceTurn(nextState)
            }
        }
        return state
    }

    private fun handleDraftPick(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_RESEARCH_DRAFT) {
            return Result.failure(IllegalStateException("Not in Research Draft phase."))
        }
        val pIdx = state.players.indexOfFirst { it.id == action.playerId }
        if (pIdx < 0) return Result.failure(IllegalArgumentException("Unknown player."))
        val player = state.players[pIdx]
        val pickId = action.cardId ?: return Result.failure(IllegalArgumentException("Draft card required."))
        if (pickId !in player.draftPackIds) {
            return Result.failure(IllegalArgumentException("Card is not in your draft pack."))
        }

        val updatedPlayers = state.players.toMutableList()
        updatedPlayers[pIdx] = player.copy(draftSubmittedPickId = pickId)
        var working = state.copy(players = updatedPlayers)

        // When all players submit their pick, rotate remaining packs
        if (working.players.all { it.draftSubmittedPickId != null || it.draftPackIds.isEmpty() }) {
            val count = working.players.size
            // Even generations pass clockwise (+1), odd generations pass counter-clockwise (-1)
            val passDir = if (working.generation % 2 == 0) 1 else -1
            val remainingPacks = working.players.map { p ->
                p.draftPackIds.filterNot { it == p.draftSubmittedPickId }
            }
            val nextPlayers = working.players.mapIndexed { i, p ->
                val picked = p.draftSubmittedPickId
                val newPicked = if (picked != null) p.draftPickedIds + picked else p.draftPickedIds
                val sourceIdx = (i - passDir + count) % count
                val receivedPack = remainingPacks[sourceIdx]
                // If only 1 card left in received pack, automatically keep it as the 4th drafted card
                if (receivedPack.size == 1) {
                    p.copy(
                        draftPackIds = emptyList(),
                        draftPickedIds = newPicked + receivedPack.first(),
                        draftSubmittedPickId = null,
                        offeredCardIds = newPicked + receivedPack.first(),
                    )
                } else {
                    p.copy(
                        draftPackIds = receivedPack,
                        draftPickedIds = newPicked,
                        draftSubmittedPickId = null,
                    )
                }
            }
            val draftComplete = nextPlayers.all { it.draftPackIds.isEmpty() }
            working = working.copy(
                players = nextPlayers,
                phase = if (draftComplete) MarsPhase.MARS_RESEARCH_BUY else MarsPhase.MARS_RESEARCH_DRAFT,
                activePlayerIndex = working.firstPlayerIndex,
            )
            if (draftComplete) {
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.GENERATION,
                        titleEn = "Gen ${working.generation} · Draft Complete",
                        titleFa = "نسل ${working.generation} · پایان درفت",
                        detailEn = "Select drafted project cards to buy for 3 M€ each.",
                        detailFa = "کارت‌های درفت‌شده را با هزینه ۳ M€ بخرید.",
                    ),
                    plainLine = "Gen ${working.generation} · Draft complete! Choose cards to buy (3 M€ each).",
                )
            }
        } else {
            val nextPicker = working.players.indexOfFirst { it.draftSubmittedPickId == null && it.draftPackIds.isNotEmpty() }
            if (nextPicker >= 0) working = working.copy(activePlayerIndex = nextPicker)
        }
        return Result.success(working)
    }

    private fun handleResearchBuy(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_RESEARCH_BUY) {
            return Result.failure(IllegalStateException("Not in Research Buy phase."))
        }
        val pIdx = state.players.indexOfFirst { it.id == action.playerId }
        if (pIdx < 0) return Result.failure(IllegalArgumentException("Unknown player."))
        val player = state.players[pIdx]
        if (player.researchConfirmed) return Result.success(state)

        val buyIds = action.cardIds.filter { it in player.offeredCardIds }.distinct()
        val totalCost = buyIds.size * 3
        if (maxBuyingPower(player, false, false) < totalCost) {
            return Result.failure(IllegalArgumentException("Not enough M€ to buy ${buyIds.size} cards."))
        }

        val pay = computeOptimalPayment(player, totalCost, allowSteel = false, allowTitanium = false)
        val discarded = player.offeredCardIds.filterNot { it in buyIds }
        val updatedPlayer = player.copy(
            resources = spendPayment(player.resources, pay),
            handCardIds = player.handCardIds + buyIds,
            offeredCardIds = emptyList(),
            draftPickedIds = emptyList(),
            researchConfirmed = true,
        )

        var working = MarsTelemetryLogFormatter.appendLog(
            state.copy(
                players = state.players.toMutableList().also { it[pIdx] = updatedPlayer },
                discardIds = state.discardIds + discarded,
            ),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                paidCostMc = totalCost,
                paymentSummary = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false),
                titleEn = "${player.name} bought ${buyIds.size} project card(s)",
                titleFa = "${player.name} تعداد ${buyIds.size} کارت پروژه خرید",
                detailEn = "Paid ${MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false)} · ${discarded.size} discarded",
                detailFa = "پرداخت: ${MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, true)} · ${discarded.size} دور ریخته شد",
            ),
            plainLine = "${player.name} bought ${buyIds.size} project card(s) ($totalCost M€).",
        )

        if (working.players.all { it.researchConfirmed }) {
            working = working.copy(
                phase = MarsPhase.MARS_ACTION,
                activePlayerIndex = working.firstPlayerIndex,
                players = working.players.map {
                    it.copy(
                        researchConfirmed = false,
                        passedThisGeneration = false,
                        actionsTakenThisTurn = 0,
                    )
                },
            )
        } else {
            val nextBuyer = working.players.indexOfFirst { !it.researchConfirmed }
            if (nextBuyer >= 0) working = working.copy(activePlayerIndex = nextBuyer)
        }
        return Result.success(working)
    }

    // -------------------------------------------------------------------------
    // 5. Action Phase: Play Card, Blue Action, Standard Project, Conversions, Milestones/Awards
    // -------------------------------------------------------------------------

    private fun requireActiveActionTurn(state: MarsMatchState, playerId: String): Result<MarsPlayerState> {
        if (state.phase != MarsPhase.MARS_ACTION) {
            return Result.failure(IllegalStateException("Not in Action Phase."))
        }
        if (state.pendingPrompt != null) {
            return Result.failure(IllegalStateException("Resolve the current placement/target prompt first."))
        }
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (active.id != playerId) {
            return Result.failure(IllegalStateException("It is ${active.name}'s turn."))
        }
        if (active.actionsTakenThisTurn >= 2 && !state.isSolo) {
            return Result.failure(IllegalStateException("You have already taken 2 actions this turn."))
        }
        return Result.success(active)
    }

    private fun handlePlayProjectCard(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val cardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing cardId."))
        return playProjectCardCore(
            state = state,
            playerId = player.id,
            cardId = cardId,
            paymentOverride = action.payment,
            ignoreGlobalRequirements = false,
            extraDiscount = 0,
            consumeActionSlot = true,
        )
    }

    private fun playProjectCardCore(
        state: MarsMatchState,
        playerId: String,
        cardId: String,
        paymentOverride: MarsPayment? = null,
        ignoreGlobalRequirements: Boolean = false,
        extraDiscount: Int = 0,
        consumeActionSlot: Boolean = true,
    ): Result<MarsMatchState> {
        val player = state.playerById(playerId) ?: return Result.failure(IllegalArgumentException("Unknown player."))
        if (cardId !in player.handCardIds) return Result.failure(IllegalArgumentException("Card not in hand."))
        val card = MarsCardCatalog.get(cardId) ?: return Result.failure(IllegalArgumentException("Unknown card."))

        val playability = evaluateCardPlayability(state, player, card, ignoreGlobalRequirements, extraDiscount)
        if (!playability.canPlay) return Result.failure(IllegalStateException(playability.reasonEn))

        val allowSteel = MarsTag.BUILDING in card.tags
        val allowTitanium = MarsTag.SPACE in card.tags
        val allowPsychrophiles = MarsTag.PLANT in card.tags
        val payment = paymentOverride ?: playability.suggestedPayment
        if (!paymentCoversCost(player, payment, playability.effectiveCost, allowSteel, allowTitanium, allowPsychrophiles)) {
            return Result.failure(IllegalArgumentException("Payment does not cover ${playability.effectiveCost} M€."))
        }

        var working = updatePlayer(state, player.id) { p ->
            val newHand = p.handCardIds.filterNot { it == cardId }
            val newPlayed = if (card.category != MarsCardCategory.EVENT_RED) p.playedCardIds + cardId else p.playedCardIds
            val newEvents = if (card.category == MarsCardCategory.EVENT_RED) p.playedEventIds + cardId else p.playedEventIds
            var newCardRes = if (card.initialCardResources > 0) {
                p.cardResources + (cardId to ((p.cardResources[cardId] ?: 0) + card.initialCardResources))
            } else p.cardResources
            if (payment.psychrophilesMicrobes > 0) {
                val curPsychro = newCardRes["p39_psychrophiles"] ?: 0
                newCardRes = newCardRes + ("p39_psychrophiles" to (curPsychro - payment.psychrophilesMicrobes).coerceAtLeast(0))
            }
            p.copy(
                resources = spendPayment(p.resources, payment),
                handCardIds = newHand,
                playedCardIds = newPlayed,
                playedEventIds = newEvents,
                cardResources = newCardRes,
                specialDesignNextBonus = 0,
                indenturedWorkersDiscount = 0,
                actionsTakenThisTurn = if (consumeActionSlot) p.actionsTakenThisTurn + 1 else p.actionsTakenThisTurn,
            )
        }
        val stateAfterPayment = working
        val structStartIdx = stateAfterPayment.structuredLog.size
        val plainStartIdx = stateAfterPayment.turnLog.size

        // Credicor +4 M€ rebate on basic cost >= 20
        if (player.corporationId == MarsCorpCatalog.CREDICOR && card.cost >= 20) {
            working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, 4)) }
        }

        // Vitor +3 M€ rebate on non-negative VP icon
        if (player.corporationId == MarsCorpCatalog.VITOR && hasNonNegativeVpIcon(card)) {
            working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, 3)) }
        }

        // Event rebates (Interplanetary Cinematics, Media Group, Optimal Aerobraking)
        if (card.category == MarsCardCategory.EVENT_RED) {
            val cur = working.playerById(player.id)!!
            var bonusMc = 0
            var bonusHeat = 0
            if (cur.corporationId == MarsCorpCatalog.INTERPLANETARY) bonusMc += 2
            for (cid in cur.playedCardIds) {
                val passive = MarsCardCatalog.get(cid)?.passive ?: continue
                bonusMc += passive.eventRebateMc
                if (MarsTag.SPACE in card.tags) {
                    bonusMc += passive.spaceEventRebateMc
                    bonusHeat += passive.heatOnSpaceEvent
                }
            }
            if (bonusMc > 0 || bonusHeat > 0) {
                working = updatePlayer(working, player.id) {
                    it.copy(
                        resources = it.resources
                            .add(MarsResourceType.MC, bonusMc)
                            .add(MarsResourceType.HEAT, bonusHeat),
                    )
                }
            }
        }

        // Tag-based triggers across players (Saturn Systems Jovian, Ecological Zone, Decomposers, Viral Enhancers, Olympus Conference)
        working = applyTagPlayTriggers(working, player.id, card)

        // Direct production & resource deltas
        if (card.productionDelta != MarsResourceBundle()) {
            working = updatePlayer(working, player.id) {
                it.copy(production = it.production.plus(card.productionDelta, mcMin = -5, otherMin = 0))
            }
        }
        if (card.resourceDelta != MarsResourceBundle()) {
            working = updatePlayer(working, player.id) {
                it.copy(resources = it.resources.plus(card.resourceDelta, mcMin = 0, otherMin = 0))
            }
        }

        // Dynamic tag-scaling production / resource effects
        working = applyDynamicCardScaling(working, player.id, card)

        // TR delta
        if (card.trDelta != 0) {
            working = raisePlayerTr(working, player.id, card.trDelta)
        }

        // Global parameter shifts
        if (card.tempSteps > 0) {
            working = raiseTemperature(working, player.id, card.tempSteps)
        }
        if (card.oxygenSteps > 0) {
            working = raiseOxygen(working, player.id, card.oxygenSteps)
        }

        // Draw cards
        if (card.drawCards > 0) {
            working = drawCardsForPlayer(working, player.id, card.drawCards)
        }

        // Add resources to compatible blue cards automatically or via prompt
        if (card.addResourcesToAnyCardType != CardResourceType.NONE && card.addResourcesToAnyCardCount > 0) {
            working = grantCardResources(working, player.id, card.addResourcesToAnyCardType, card.addResourcesToAnyCardCount)
        }

        // Special card logic
        working = applySpecialCardLogic(working, player.id, card)

        // Interactive opponent attacks (skip or target neutral in Solo)
        card.removeOpponentResource?.let { (resType, amount) ->
            working = triggerOpponentResourceRemoval(working, player.id, card.id, resType, amount)
        }
        card.decreaseOpponentProduction?.let { (resType, amount) ->
            working = triggerOpponentProductionDecrease(working, player.id, card.id, resType, amount)
        }

        // Tile placement prompt
        if (card.placeTile != null) {
            val validHexes = validHexesForCardTile(working, player.id, card)
            if (validHexes.size == 1 && (card.id == "c021_phobos_space_haven" || card.id == "c081_ganymede_colony" || card.id == "c017_noctis_city")) {
                // Auto-place single deterministic orbital/Noctis slot immediately!
                working = placeTileOnHex(working, player.id, validHexes.first(), card.placeTile, card.id)
            } else if (validHexes.isNotEmpty()) {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_TILE,
                        playerId = player.id,
                        sourceCardId = card.id,
                        tileType = card.placeTile,
                        validHexIds = validHexes,
                        titleEn = "Place ${card.nameEn} tile",
                        titleFa = "مکان کاشی ${card.nameFa} را انتخاب کنید",
                    ),
                )
            }
        }

        // Ocean placement prompt (if oceans remain)
        if (card.oceanCount > 0 && working.oceansPlaced < MAX_OCEANS) {
            val oceansToPlace = minOf(card.oceanCount, MAX_OCEANS - working.oceansPlaced)
            val validOceans = if (card.specialKey == "OCEAN_ON_LAND") {
                working.hexes.filter { !it.isOffBoard && it.isEmpty && !it.isOceanReserved && !it.isNoctisReserved }.map { it.id }
            } else {
                TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, player.id, working.hexes)
            }
            if (validOceans.isNotEmpty()) {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_OCEAN,
                        playerId = player.id,
                        sourceCardId = card.id,
                        tileType = MarsTileType.OCEAN,
                        remainingCount = oceansToPlace,
                        validHexIds = validOceans,
                        titleEn = "Place $oceansToPlace Ocean tile(s)",
                        titleFa = "مکان $oceansToPlace اقیانوس را انتخاب کنید",
                    ),
                )
            }
        }

        val steelVal = steelValue(player)
        val tiVal = titaniumValue(player)
        val payEn = MarsTelemetryLogFormatter.formatPaymentBreakdown(payment, steelVal, tiVal, isPersian = false)
        val payFa = MarsTelemetryLogFormatter.formatPaymentBreakdown(payment, steelVal, tiVal, isPersian = true)
        val discEn = if (playability.effectiveCost < card.cost) " (base ${card.cost} M€, discounted)" else ""
        val discFa = if (playability.effectiveCost < card.cost) " (پایه ${card.cost} M€، با تخفیف)" else ""
        val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(stateAfterPayment, working, player.id, isPersian = false)
        val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(stateAfterPayment, working, player.id, isPersian = true)
        val pendingNoteEn = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "Pending: ${it.titleEn}" }
        val pendingNoteFa = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "در انتظار: ${it.titleFa}" }

        val cardEntry = MarsLogEntry(
            generation = working.generation,
            category = MarsLogCategory.CARD_PLAYED,
            actorPlayerId = player.id,
            actorName = player.name,
            actorColorHex = player.colorHex,
            cardId = card.id,
            paidCostMc = playability.effectiveCost,
            paymentSummary = payEn,
            deltasSummary = diffEn,
            titleEn = "${player.name} played ${card.nameEn}",
            titleFa = "${player.name} کارت ${card.nameFa} را بازی کرد",
            detailEn = listOfNotNull("Paid: $payEn$discEn", diffEn.ifBlank { null }, pendingNoteEn).joinToString(" · "),
            detailFa = listOfNotNull("پرداخت: $payFa$discFa", diffFa.ifBlank { null }, pendingNoteFa).joinToString(" · "),
        )
        working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
            state = working,
            structuredStartIndex = structStartIdx,
            plainStartIndex = plainStartIdx,
            entry = cardEntry,
            plainLine = "${player.name} played ${card.nameEn} (${playability.effectiveCost} M€)${if (diffEn.isNotBlank()) " [$diffEn]" else ""}.",
        )

        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleActivateCardAction(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val cardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing action cardId."))
        if (!canActivateCardAction(state, player, cardId)) {
            return Result.failure(IllegalStateException("Action cannot be activated right now."))
        }

        var working = state

        // Special case: Robinson Industries Corporation Action (-4 M€ -> +1 lowest production track)
        if (cardId == MarsCorpCatalog.ROBINSON_INDUSTRIES) {
            val pay = computeOptimalPayment(player, 4, allowSteel = false, allowTitanium = false)
            working = updatePlayer(working, player.id) {
                it.copy(
                    resources = spendPayment(it.resources, pay),
                    usedActionCardIds = it.usedActionCardIds + cardId,
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }
            val lowest = lowestProductionTracks(working.playerById(player.id)!!)
            if (lowest.size == 1) {
                val chosenTrack = lowest.first()
                working = updatePlayer(working, player.id) {
                    it.copy(production = it.production.add(chosenTrack, 1, minVal = -5))
                }
                val trackEn = MarsTelemetryLogFormatter.formatResourceName(chosenTrack, false)
                val trackFa = MarsTelemetryLogFormatter.formatResourceName(chosenTrack, true)
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.CARD_ACTION,
                        actorPlayerId = player.id,
                        actorName = player.name,
                        actorColorHex = player.colorHex,
                        corporationId = MarsCorpCatalog.ROBINSON_INDUSTRIES,
                        paidCostMc = 4,
                        paymentSummary = "4 M€",
                        deltasSummary = "+1 $trackEn prod",
                        titleEn = "${player.name} activated Robinson Industries",
                        titleFa = "${player.name} اقدام صنایع رابینسون را فعال کرد",
                        detailEn = "Paid 4 M€ → +1 $trackEn production (lowest track)",
                        detailFa = "پرداخت ۴ M€ ← +۱ تولید $trackFa",
                    ),
                    plainLine = "${player.name} activated Robinson Industries (-4 M€ → +1 $trackEn prod).",
                )
                return Result.success(maybeAutoAdvanceTurn(working))
            }
            working = working.copy(
                pendingPrompt = MarsPendingPrompt(
                    kind = MarsPromptKind.CHOOSE_ROBINSON_PRODUCTION,
                    playerId = player.id,
                    sourceCardId = MarsCorpCatalog.ROBINSON_INDUSTRIES,
                    titleEn = "Robinson Industries: Increase one of your lowest production tracks",
                    titleFa = "صنایع رابینسون: یکی از کمترین خطوط تولید را ۱ پله افزایش دهید",
                ),
            )
            return Result.success(working)
        }

        // Special case: UNMI Corporation Action
        if (cardId == MarsCorpCatalog.UNMI) {
            val pay = computeOptimalPayment(player, 3, allowSteel = false, allowTitanium = false)
            working = updatePlayer(working, player.id) {
                it.copy(
                    resources = spendPayment(it.resources, pay),
                    usedActionCardIds = it.usedActionCardIds + cardId,
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }
            working = raisePlayerTr(working, player.id, 1)
            val newTr = working.playerById(player.id)?.tr ?: (player.tr + 1)
            working = MarsTelemetryLogFormatter.appendLog(
                working,
                MarsLogEntry(
                    generation = working.generation,
                    category = MarsLogCategory.CARD_ACTION,
                    actorPlayerId = player.id,
                    actorName = player.name,
                    actorColorHex = player.colorHex,
                    corporationId = MarsCorpCatalog.UNMI,
                    paidCostMc = 3,
                    paymentSummary = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false),
                    deltasSummary = "+1 TR (now TR $newTr)",
                    titleEn = "${player.name} activated UNMI",
                    titleFa = "${player.name} اقدام شرکت UNMI را فعال کرد",
                    detailEn = "Paid ${MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false)} → +1 TR (TR $newTr)",
                    detailFa = "پرداخت ${MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, true)} ← +۱ TR (TR $newTr)",
                ),
                plainLine = "${player.name} activated UNMI (-3 M€ → +1 TR).",
            )
            return Result.success(maybeAutoAdvanceTurn(working))
        }

        // Special case: Factorum Corporation Action
        if (cardId == MarsCorpCatalog.FACTORUM) {
            working = updatePlayer(working, player.id) {
                it.copy(
                    usedActionCardIds = it.usedActionCardIds + cardId,
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }
            val options = buildList {
                if (player.resources.energy == 0) add("FACTORUM_ENERGY_PROD")
                if (maxBuyingPower(player, false, false) >= 3) add("FACTORUM_DRAW_BUILDING")
            }
            return if (options.size == 1) {
                Result.success(maybeAutoAdvanceTurn(applyOptionChoice(working, player.id, MarsCorpCatalog.FACTORUM, options.first())))
            } else {
                Result.success(
                    working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_OPTION,
                            playerId = player.id,
                            sourceCardId = MarsCorpCatalog.FACTORUM,
                            candidateCardIds = options,
                            titleEn = "Factorum: Choose corporate action",
                            titleFa = "فکتوروم: یک اقدام شرکتی انتخاب کنید",
                        ),
                    ),
                )
            }
        }

        // Special case: Viron Corporation Action (repeat used blue card action)
        if (cardId == MarsCorpCatalog.VIRON) {
            val candidates = usableActionCardsForRefresh(working, player)
            working = updatePlayer(working, player.id) {
                it.copy(
                    usedActionCardIds = it.usedActionCardIds + cardId,
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }
            return if (candidates.size == 1) {
                val targetCid = candidates.first()
                val refreshed = updatePlayer(working, player.id) {
                    it.copy(usedActionCardIds = it.usedActionCardIds - targetCid)
                }
                executeBlueCardAction(refreshed, refreshed.playerById(player.id)!!, targetCid, paymentOverride = null, consumeActionSlot = false)
            } else {
                Result.success(
                    working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_REFRESH_ACTION_CARD,
                            playerId = player.id,
                            sourceCardId = MarsCorpCatalog.VIRON,
                            candidateCardIds = candidates,
                            titleEn = "Viron: Choose a used blue action card to repeat",
                            titleFa = "ویرون: یک کارت آبی استفاده‌شده برای تکرار انتخاب کنید",
                        ),
                    ),
                )
            }
        }

        return executeBlueCardAction(working, player, cardId, action.payment, consumeActionSlot = true)
    }

    private fun executeBlueCardAction(
        state: MarsMatchState,
        player: MarsPlayerState,
        cardId: String,
        paymentOverride: MarsPayment?,
        consumeActionSlot: Boolean,
    ): Result<MarsMatchState> {
        var working = state
        val spec = MarsCardCatalog.get(cardId) ?: return Result.failure(IllegalArgumentException("Unknown card."))
        val act = spec.action ?: return Result.failure(IllegalArgumentException("Card has no action."))
        val beforeActionState = working
        val structStartIdx = working.structuredLog.size
        val plainStartIdx = working.turnLog.size
        var searchRevealedCardId: String? = null
        var searchHit = false

        // Pay costs
        val allowSteel = act.specialKey == "PLACE_OCEAN_STEEL"
        val allowTi = act.specialKey == "PLACE_OCEAN_TI"
        val pay = if (act.mcCost > 0) {
            if (paymentOverride != null) {
                if (!paymentCoversCost(player, paymentOverride, act.mcCost, allowSteel, allowTi)) {
                    return Result.failure(IllegalArgumentException("Invalid or insufficient payment for card action."))
                }
                paymentOverride
            } else {
                computeOptimalPayment(player, act.mcCost, allowSteel, allowTi)
            }
        } else MarsPayment()

        // Steal 1 Animal / Microbe from another eligible card (Predators / Ants)
        if (act.stealCardResourceType != CardResourceType.NONE) {
            val stealTargets = eligibleStealCardTargets(working, player.id, cardId, act.stealCardResourceType)
            if (stealTargets.isEmpty()) {
                return Result.failure(IllegalStateException("No eligible card resource to steal."))
            }
            // Prefer targeting an opponent's card with the highest resource count
            val chosenTarget = stealTargets.sortedWith(
                compareBy<Pair<String, String>> { if (it.first == player.id) 1 else 0 }
                    .thenByDescending { (ownerId, cid) -> working.playerById(ownerId)?.cardResources?.get(cid) ?: 0 }
                    .thenBy { it.first }
                    .thenBy { it.second },
            ).first()
            val (victimId, victimCardId) = chosenTarget
            working = updatePlayer(working, victimId) { victim ->
                val nextCount = ((victim.cardResources[victimCardId] ?: 1) - 1).coerceAtLeast(0)
                victim.copy(cardResources = victim.cardResources + (victimCardId to nextCount))
            }
        }

        working = updatePlayer(working, player.id) { p ->
            var r = spendPayment(p.resources, pay)
            if (act.energyCost > 0) r = r.add(MarsResourceType.ENERGY, -act.energyCost)
            if (act.heatCost > 0) r = r.add(MarsResourceType.HEAT, -act.heatCost)
            if (act.steelCost > 0) r = r.add(MarsResourceType.STEEL, -act.steelCost)
            if (act.titaniumCost > 0) r = r.add(MarsResourceType.TITANIUM, -act.titaniumCost)
            if (act.plantCost > 0) r = r.add(MarsResourceType.PLANTS, -act.plantCost)
            r = r.plus(act.gainResources)

            var cr = p.cardResources
            if (act.addSelfCardResources > 0) {
                cr = cr + (cardId to ((cr[cardId] ?: 0) + act.addSelfCardResources))
            }
            p.copy(
                resources = r,
                cardResources = cr,
                usedActionCardIds = p.usedActionCardIds + cardId,
                actionsTakenThisTurn = if (consumeActionSlot) p.actionsTakenThisTurn + 1 else p.actionsTakenThisTurn,
            )
        }

        if (act.drawCards > 0) working = drawCardsForPlayer(working, player.id, act.drawCards)
        if (act.gainTr > 0) working = raisePlayerTr(working, player.id, act.gainTr)
        if (act.raiseTemp > 0) working = raiseTemperature(working, player.id, act.raiseTemp)
        if (act.raiseOxygen > 0) working = raiseOxygen(working, player.id, act.raiseOxygen)

        if (act.addTargetCardResourceType != CardResourceType.NONE && act.addTargetCardResourceCount > 0) {
            working = grantCardResources(working, player.id, act.addTargetCardResourceType, act.addTargetCardResourceCount)
        }

        // Special action keys
        when (act.specialKey) {
            "SEARCH_FOR_LIFE" -> {
                val (nextState, revealed) = popTopCard(working)
                working = nextState
                if (revealed != null) {
                    val revSpec = MarsCardCatalog.get(revealed)
                    val hit = revSpec != null && MarsTag.MICROBE in revSpec.tags
                    searchRevealedCardId = revealed
                    searchHit = hit
                    if (hit) {
                        working = updatePlayer(working, player.id) { p ->
                            p.copy(cardResources = p.cardResources + (cardId to ((p.cardResources[cardId] ?: 0) + 1)))
                        }
                    }
                    working = working.copy(
                        discardIds = working.discardIds + revealed,
                    )
                }
            }
            "GAIN_MC_PER_CITY_ON_MARS" -> {
                val cities = working.hexes.count { !it.isOffBoard && it.isCityTile }
                working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, cities)) }
            }
            "DECREASE_ENERGY_PROD_1" -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.ENERGY, -1)) }
            }
            "INC_ENERGY_PROD_1" -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.ENERGY, 1)) }
            }
            "INC_STEEL_PROD_1" -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.STEEL, 1)) }
            }
            "INC_HEAT_PROD_2" -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.HEAT, 2)) }
            }
            "MICROBE_OR_OXYGEN_2" -> {
                val cur = working.playerById(player.id)!!
                val count = cur.cardResources[cardId] ?: 0
                if (count >= 2 && working.oxygen < MAX_OXYGEN) {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count - 2))) }
                    working = raiseOxygen(working, player.id, 1)
                } else {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count + 1))) }
                }
            }
            "MICROBE_OR_TEMP_2" -> {
                val cur = working.playerById(player.id)!!
                val count = cur.cardResources[cardId] ?: 0
                if (count >= 2 && working.temperature < MAX_TEMP) {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count - 2))) }
                    working = raiseTemperature(working, player.id, 1)
                } else {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count + 1))) }
                }
            }
            "MICROBE_OR_TR_3" -> {
                val cur = working.playerById(player.id)!!
                val count = cur.cardResources[cardId] ?: 0
                if (count >= 3) {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count - 3))) }
                    working = raisePlayerTr(working, player.id, 1)
                } else {
                    working = updatePlayer(working, player.id) { it.copy(cardResources = it.cardResources + (cardId to (count + 1))) }
                }
            }
            "EXTREME_COLD_FUNGUS" -> {
                val cur = working.playerById(player.id)!!
                val targetMicrobeCard = resourceHolderIds(cur).firstOrNull { cid ->
                    cid != cardId && cardResourceTypeOf(cid) == CardResourceType.MICROBE
                }
                if (targetMicrobeCard != null) {
                    working = updatePlayer(working, player.id) { p ->
                        p.copy(cardResources = p.cardResources + (targetMicrobeCard to ((p.cardResources[targetMicrobeCard] ?: 0) + 2)))
                    }
                } else {
                    working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, 1)) }
                }
            }
            "ELECTRO_CATAPULT" -> {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.ELECTRO_CATAPULT_SELL,
                        playerId = player.id,
                        sourceCardId = cardId,
                        titleEn = "Electro Catapult: Sell 1 Plant or 1 Steel for 7 M€",
                        titleFa = "منجنیق: ۱ گیاه یا ۱ فولاد برای ۷ M€ بفروشید",
                    ),
                )
            }
            "POWER_INFRASTRUCTURE" -> {
                val energyAmt = working.playerById(player.id)?.resources?.energy ?: 0
                if (energyAmt > 0) {
                    working = updatePlayer(working, player.id) {
                        it.copy(
                            resources = it.resources
                                .add(MarsResourceType.ENERGY, -energyAmt)
                                .add(MarsResourceType.MC, energyAmt),
                        )
                    }
                }
            }
            "PLACE_OCEAN_STEEL", "PLACE_OCEAN_TI" -> {
                val validOceans = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, player.id, working.hexes)
                if (validOceans.isNotEmpty()) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.PLACE_OCEAN,
                            playerId = player.id,
                            sourceCardId = cardId,
                            tileType = MarsTileType.OCEAN,
                            validHexIds = validOceans,
                            titleEn = "${spec.nameEn}: Place 1 Ocean",
                            titleFa = "${spec.nameFa}: مکان ۱ اقیانوس را انتخاب کنید",
                        ),
                    )
                }
            }
            "ORBITAL_CLEANUP_ACT" -> {
                val cur = working.playerById(player.id)!!
                val sci = countPlayerTags(cur, MarsTag.SCIENCE, includeWild = true)
                if (sci > 0) {
                    working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, sci)) }
                }
            }
            "ASTEROID_HOLLOWING_ACT" -> {
                working = updatePlayer(working, player.id) { p ->
                    p.copy(
                        cardResources = p.cardResources + (cardId to ((p.cardResources[cardId] ?: 0) + 1)),
                        production = p.production.add(MarsResourceType.MC, 1, minVal = -5),
                    )
                }
            }
            "COMET_AIMING_ACT" -> {
                val cur = working.playerById(player.id)!!
                val options = buildList {
                    if (cur.resources.titanium >= 1) add("COMET_ADD_ASTEROID")
                    if ((cur.cardResources[cardId] ?: 0) >= 1 && working.oceansPlaced < MAX_OCEANS) add("COMET_PLACE_OCEAN")
                }
                if (options.size == 1) {
                    working = applyOptionChoice(working, player.id, cardId, options.first())
                } else if (options.isNotEmpty()) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_OPTION,
                            playerId = player.id,
                            sourceCardId = cardId,
                            candidateCardIds = options,
                            titleEn = "${spec.nameEn}: Choose action option",
                            titleFa = "${spec.nameFa}: یک گزینه انتخاب کنید",
                        ),
                    )
                }
            }
            "DIRECTED_IMPACTORS_ACT" -> {
                val cur = working.playerById(player.id)!!
                val options = buildList {
                    if (maxBuyingPower(cur, false, true) >= 6) add("IMPACTOR_ADD_ASTEROID")
                    if ((cur.cardResources[cardId] ?: 0) >= 1 && working.temperature < MAX_TEMP) add("IMPACTOR_RAISE_TEMP")
                }
                if (options.size == 1) {
                    working = applyOptionChoice(working, player.id, cardId, options.first())
                } else if (options.isNotEmpty()) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_OPTION,
                            playerId = player.id,
                            sourceCardId = cardId,
                            candidateCardIds = options,
                            titleEn = "${spec.nameEn}: Choose action option",
                            titleFa = "${spec.nameFa}: یک گزینه انتخاب کنید",
                        ),
                    )
                }
            }
            "MOHOLE_LAKE_ACT" -> {
                working = grantCardResourcesAcrossTypes(
                    state = working,
                    playerId = player.id,
                    types = setOf(CardResourceType.MICROBE, CardResourceType.ANIMAL),
                    count = 1,
                    excludeCardId = cardId,
                    sourceCardId = cardId,
                )
            }
            "BIO_PRINTING_ACT" -> {
                val cur = working.playerById(player.id)!!
                val hasAnimalTarget = resourceHolderIds(cur).any { cid ->
                    cid != cardId && cardResourceTypeOf(cid) == CardResourceType.ANIMAL
                }
                if (hasAnimalTarget) {
                    working = enqueuePrompt(
                        working,
                        MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_OPTION,
                            playerId = player.id,
                            sourceCardId = cardId,
                            candidateCardIds = listOf("BIOPRINT_PLANTS", "BIOPRINT_ANIMAL"),
                            titleEn = "${spec.nameEn}: Choose 2 Plants or +1 Animal",
                            titleFa = "${spec.nameFa}: ۲ گیاه یا +۱ حیوان را انتخاب کنید",
                        ),
                    )
                } else {
                    working = applyOptionChoice(working, player.id, cardId, "BIOPRINT_PLANTS")
                }
            }
            "DIRECTED_HEAT_ACT" -> {
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.CHOOSE_OPTION,
                        playerId = player.id,
                        sourceCardId = cardId,
                        candidateCardIds = listOf("HEAT_TO_MC", "HEAT_TO_PLANTS"),
                        titleEn = "${spec.nameEn}: Gain 4 M€ or 2 Plants",
                        titleFa = "${spec.nameFa}: ۴ M€ یا ۲ گیاه را انتخاب کنید",
                    ),
                )
            }
            "MARTIAN_ZOO_ACT" -> {
                val animals = working.playerById(player.id)?.cardResources?.get(cardId) ?: 0
                if (animals > 0) {
                    working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, animals)) }
                }
            }
        }

        if (act.specialKey == "SEARCH_FOR_LIFE") {
            val revSpec = searchRevealedCardId?.let { MarsCardCatalog.get(it) }
            val resultEn = if (searchHit) "MICROBE FOUND! (+1 Science)" else "No Microbe tag"
            val resultFa = if (searchHit) "میکروب پیدا شد! (+۱ علم)" else "نشان میکروب نداشت"
            val revNameEn = revSpec?.nameEn ?: "Deck Empty"
            val revNameFa = revSpec?.nameFa ?: "دسته خالی"
            working = MarsTelemetryLogFormatter.appendLog(
                working,
                MarsLogEntry(
                    generation = working.generation,
                    category = MarsLogCategory.CARD_ACTION,
                    actorPlayerId = player.id,
                    actorName = player.name,
                    actorColorHex = player.colorHex,
                    cardId = spec.id,
                    secondaryCardId = searchRevealedCardId,
                    paidCostMc = act.mcCost,
                    deltasSummary = if (searchHit) "+1 Science (${spec.nameEn})" else resultEn,
                    titleEn = "${player.name} activated ${spec.nameEn}",
                    titleFa = "${player.name} کارت ${spec.nameFa} را فعال کرد",
                    detailEn = "Revealed $revNameEn · $resultEn (-1 M€)",
                    detailFa = "کارت رو شده: $revNameFa · $resultFa (-۱ M€)",
                ),
                plainLine = "${player.name} Search For Life revealed $revNameEn: $resultEn.",
            )
        } else {
            val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(beforeActionState, working, player.id, false)
            val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(beforeActionState, working, player.id, true)
            val pendingEn = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "Pending: ${it.titleEn}" }
            val pendingFa = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "در انتظار: ${it.titleFa}" }
            working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
                working,
                structStartIdx,
                plainStartIdx,
                MarsLogEntry(
                    generation = working.generation,
                    category = MarsLogCategory.CARD_ACTION,
                    actorPlayerId = player.id,
                    actorName = player.name,
                    actorColorHex = player.colorHex,
                    cardId = spec.id,
                    paidCostMc = if (act.mcCost > 0) act.mcCost else null,
                    paymentSummary = if (pay.mc > 0 || pay.steel > 0 || pay.titanium > 0 || pay.heat > 0) {
                        MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, steelValue(player), titaniumValue(player), false)
                    } else "",
                    deltasSummary = diffEn,
                    titleEn = "${player.name} activated ${spec.nameEn}",
                    titleFa = "${player.name} کارت ${spec.nameFa} را فعال کرد",
                    detailEn = listOfNotNull(act.labelEn, diffEn.ifBlank { null }, pendingEn).joinToString(" · "),
                    detailFa = listOfNotNull(act.labelFa, diffFa.ifBlank { null }, pendingFa).joinToString(" · "),
                ),
                plainLine = "${player.name} activated ${spec.nameEn}${if (diffEn.isNotBlank()) " ($diffEn)" else ""}.",
            )
        }
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleStandardProject(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val project = action.standardProject ?: return Result.failure(IllegalArgumentException("Missing standardProject."))

        if (project == MarsStandardProject.SELL_PATENTS) {
            if (player.handCardIds.isEmpty()) {
                return Result.failure(IllegalStateException("No cards in hand to sell."))
            }
            // If cardIds already supplied, sell immediately; otherwise open prompt
            if (action.cardIds.isNotEmpty()) {
                return sellPatentsNow(state, player, action.cardIds)
            }
            return Result.success(
                state.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.SELL_PATENTS,
                        playerId = player.id,
                        candidateCardIds = player.handCardIds,
                        titleEn = "Sell Patents: Discard cards for 1 M€ each",
                        titleFa = "فروش اختراع: کارت‌ها را با ۱ M€ بفروشید",
                        optional = true,
                    ),
                ),
            )
        }

        val cost = effectiveStandardProjectCost(player, project)
        if (maxBuyingPower(player, false, false) < cost) {
            return Result.failure(IllegalStateException("Needs $cost M€."))
        }
        if (project == MarsStandardProject.ASTEROID && state.temperature >= MAX_TEMP) {
            return Result.failure(IllegalStateException("Temperature is already maxed."))
        }
        if (project == MarsStandardProject.AQUIFER && state.oceansPlaced >= MAX_OCEANS) {
            return Result.failure(IllegalStateException("All 9 oceans are already placed."))
        }
        if (project == MarsStandardProject.GREENERY &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, player.id, state.hexes).isEmpty()
        ) {
            return Result.failure(IllegalStateException("No valid land hex for Greenery."))
        }
        if (project == MarsStandardProject.CITY &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.CITY, player.id, state.hexes).isEmpty()
        ) {
            return Result.failure(IllegalStateException("No valid land hex for City."))
        }

        val pay = computeOptimalPayment(player, cost, allowSteel = false, allowTitanium = false)
        val beforeStdState = state
        val structStartIdx = state.structuredLog.size
        val plainStartIdx = state.turnLog.size
        var working = updatePlayer(state, player.id) { p ->
            var r = spendPayment(p.resources, pay)
            // Standard Technology +3 M€ rebate
            val stdTechBonus = p.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.discountStandardProjects ?: 0 }
            if (stdTechBonus > 0) r = r.add(MarsResourceType.MC, stdTechBonus)
            // Credicor +4 M€ rebate on Greenery (23) and City (25)
            if (p.corporationId == MarsCorpCatalog.CREDICOR && project.baseCost >= 20) {
                r = r.add(MarsResourceType.MC, 4)
            }
            p.copy(resources = r, actionsTakenThisTurn = p.actionsTakenThisTurn + 1)
        }

        when (project) {
            MarsStandardProject.POWER_PLANT -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.ENERGY, 1)) }
            }
            MarsStandardProject.ASTEROID -> {
                working = raiseTemperature(working, player.id, 1)
            }
            MarsStandardProject.AQUIFER -> {
                val valid = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, player.id, working.hexes)
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_OCEAN,
                        playerId = player.id,
                        tileType = MarsTileType.OCEAN,
                        validHexIds = valid,
                        titleEn = "Aquifer: Place 1 Ocean",
                        titleFa = "سفره آب: مکان اقیانوس را انتخاب کنید",
                    ),
                )
            }
            MarsStandardProject.GREENERY -> {
                val valid = TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, player.id, working.hexes)
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_TILE,
                        playerId = player.id,
                        tileType = MarsTileType.GREENERY,
                        validHexIds = valid,
                        titleEn = "Standard Greenery: Select hex",
                        titleFa = "فضای سبز استاندارد: خانه را انتخاب کنید",
                    ),
                )
            }
            MarsStandardProject.CITY -> {
                working = updatePlayer(working, player.id) { it.copy(production = it.production.add(MarsResourceType.MC, 1, minVal = -5)) }
                val valid = TharsisAtlas.validHexIdsForTile(MarsTileType.CITY, player.id, working.hexes)
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_TILE,
                        playerId = player.id,
                        tileType = MarsTileType.CITY,
                        validHexIds = valid,
                        titleEn = "Standard City (+1 M€ prod): Select hex",
                        titleFa = "شهر استاندارد (+۱ تولید M€): خانه را انتخاب کنید",
                    ),
                )
            }
            MarsStandardProject.SELL_PATENTS -> Unit
        }

        val projEn = MarsTelemetryLogFormatter.formatStandardProjectName(project, isPersian = false)
        val projFa = MarsTelemetryLogFormatter.formatStandardProjectName(project, isPersian = true)
        val payEn = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, isPersian = false)
        val payFa = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, isPersian = true)
        val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(beforeStdState, working, player.id, isPersian = false)
        val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(beforeStdState, working, player.id, isPersian = true)
        val pendingEn = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "Select hex on map" }
        val pendingFa = working.pendingPrompt?.takeIf { it.playerId == player.id }?.let { "انتخاب خانه روی نقشه" }
        working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
            working,
            structStartIdx,
            plainStartIdx,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.STANDARD_PROJECT,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                paidCostMc = cost,
                paymentSummary = payEn,
                deltasSummary = diffEn,
                titleEn = "${player.name} used Standard Project: $projEn",
                titleFa = "${player.name} پروژه استاندارد $projFa را اجرا کرد",
                detailEn = listOfNotNull("Paid $payEn", diffEn.ifBlank { null }, pendingEn).joinToString(" · "),
                detailFa = listOfNotNull("پرداخت $payFa", diffFa.ifBlank { null }, pendingFa).joinToString(" · "),
            ),
            plainLine = "${player.name} used Standard Project: ${project.name.replace('_', ' ')} ($payEn).",
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun sellPatentsNow(state: MarsMatchState, player: MarsPlayerState, cardIds: List<String>): Result<MarsMatchState> {
        val valid = cardIds.filter { it in player.handCardIds }.distinct()
        if (valid.isEmpty()) return Result.failure(IllegalArgumentException("Select at least 1 card to sell."))
        val updated = updatePlayer(state, player.id) {
            it.copy(
                handCardIds = it.handCardIds.filterNot { cid -> cid in valid },
                resources = it.resources.add(MarsResourceType.MC, valid.size),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }.copy(
            discardIds = state.discardIds + valid,
            pendingPrompt = null,
        )
        val working = MarsTelemetryLogFormatter.appendLog(
            updated,
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.STANDARD_PROJECT,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                deltasSummary = "+${valid.size} M€",
                titleEn = "${player.name} sold ${valid.size} patent(s)",
                titleFa = "${player.name} تعداد ${valid.size} اختراع فروخت",
                detailEn = "Discarded ${valid.size} card(s) from hand → +${valid.size} M€",
                detailFa = "${valid.size} کارت دور انداخت ← +${valid.size} M€",
            ),
            plainLine = "${player.name} sold ${valid.size} patent(s) for +${valid.size} M€.",
        )
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleConvertPlants(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val isFinalPhase = state.phase == MarsPhase.MARS_FINAL_GREENERY
        val player = if (isFinalPhase) {
            val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
            if (active.id != action.playerId) return Result.failure(IllegalStateException("Not your turn."))
            active
        } else {
            requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        }

        val cost = plantCostForGreenery(player)
        if (player.resources.plants < cost) {
            return Result.failure(IllegalStateException("Needs $cost Plants."))
        }
        val validHexes = TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, player.id, state.hexes)
        if (validHexes.isEmpty()) {
            return Result.failure(IllegalStateException("No available land hex for Greenery."))
        }

        val updated = updatePlayer(state, player.id) {
            it.copy(
                resources = it.resources.add(MarsResourceType.PLANTS, -cost),
                actionsTakenThisTurn = if (isFinalPhase) it.actionsTakenThisTurn else it.actionsTakenThisTurn + 1,
            )
        }.copy(
            pendingPrompt = MarsPendingPrompt(
                kind = MarsPromptKind.PLACE_TILE,
                playerId = player.id,
                sourceCardId = if (isFinalPhase) "FINAL_GREENERY" else "PLANT_CONVERSION",
                tileType = MarsTileType.GREENERY,
                validHexIds = validHexes,
                titleEn = "Place Greenery (-$cost Plants)",
                titleFa = "ساخت فضای سبز (-$cost گیاه)",
            ),
        )
        val working = MarsTelemetryLogFormatter.appendLog(
            updated,
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.CONVERSION,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                deltasSummary = "-$cost Plants → Greenery",
                titleEn = "${player.name} converted $cost Plants to Greenery",
                titleFa = "${player.name} تعداد $cost گیاه را به فضای سبز تبدیل کرد",
                detailEn = "Spent $cost Plants · Placing Greenery tile",
                detailFa = "$cost گیاه خرج شد · در حال کاشت فضای سبز",
            ),
            plainLine = "${player.name} converted $cost Plants into a Greenery.",
        )
        return Result.success(working)
    }

    private fun handleConvertHeat(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        if (player.resources.heat < 8) return Result.failure(IllegalStateException("Needs 8 Heat."))
        if (state.temperature >= MAX_TEMP) return Result.failure(IllegalStateException("Temperature is already +8°C."))

        val structStartIdx = state.structuredLog.size
        val plainStartIdx = state.turnLog.size
        var working = updatePlayer(state, player.id) {
            it.copy(
                resources = it.resources.add(MarsResourceType.HEAT, -8),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }
        working = raiseTemperature(working, player.id, 1)
        val newTr = working.playerById(player.id)?.tr ?: (player.tr + 1)
        working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
            working,
            structStartIdx,
            plainStartIdx,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CONVERSION,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                deltasSummary = "-8 Heat · +2°C Temp (${working.temperature}°C) · +1 TR (TR $newTr)",
                titleEn = "${player.name} converted Heat → +2°C Temp",
                titleFa = "${player.name} ۸ گرما را به +۲°C دما تبدیل کرد",
                detailEn = "Spent 8 Heat · Mars now ${working.temperature}°C · +1 TR (now TR $newTr)",
                detailFa = "۸ گرما خرج شد · دمای مریخ ${working.temperature}°C · +۱ TR (اکنون $newTr)",
            ),
            plainLine = "${player.name} converted 8 Heat → +2°C Temperature (${working.temperature}°C).",
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleClaimMilestone(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val ms = action.milestone ?: return Result.failure(IllegalArgumentException("Missing milestone."))
        if (!canClaimMilestone(state, player, ms)) {
            return Result.failure(IllegalStateException("Cannot claim milestone ${ms.name}."))
        }
        val pay = computeOptimalPayment(player, MILESTONE_COST, allowSteel = false, allowTitanium = false)
        val msEn = MarsTelemetryLogFormatter.formatMilestoneName(ms, false)
        val msFa = MarsTelemetryLogFormatter.formatMilestoneName(ms, true)
        val payEn = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false)
        val payFa = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, true)
        val plainLine = "${player.name} claimed Milestone: $msEn ($MILESTONE_COST M€, 5 VP)!"
        val logged = MarsTelemetryLogFormatter.appendLog(
            updatePlayer(state, player.id) {
                it.copy(
                    resources = spendPayment(it.resources, pay),
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }.copy(
                claimedMilestones = state.claimedMilestones + (ms to player.id),
            ),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.MILESTONE_AWARD,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                paidCostMc = MILESTONE_COST,
                paymentSummary = payEn,
                deltasSummary = "+5 VP (${state.claimedMilestones.size + 1}/$MAX_MILESTONES claimed)",
                titleEn = "${player.name} claimed Milestone: $msEn",
                titleFa = "${player.name} نشان افتخار $msFa را ثبت کرد",
                detailEn = "Paid $payEn · Worth 5 VP at endgame",
                detailFa = "پرداخت $payFa · ارزش ۵ امتیاز در پایان بازی",
            ),
            plainLine = plainLine,
        )
        val addedLogId = logged.structuredLog.lastOrNull()?.id ?: 0
        val withUndo = logged.copy(
            pendingTurnAwardUndos = logged.pendingTurnAwardUndos + MarsPendingAwardUndo(
                playerId = player.id,
                milestone = ms,
                payment = pay,
                logEntryId = addedLogId,
                plainLogLine = plainLine,
            ),
        )
        // Human players hold turn until pressing Undo or End Turn; bots auto-advance normally.
        return Result.success(if (player.isBot) maybeAutoAdvanceTurn(withUndo) else withUndo)
    }

    private fun handleFundAward(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val award = action.award ?: return Result.failure(IllegalArgumentException("Missing award."))
        if (!canFundAward(state, player, award)) {
            return Result.failure(IllegalStateException("Cannot fund award ${award.name}."))
        }
        val cost = nextAwardCost(state)!!
        val pay = computeOptimalPayment(player, cost, allowSteel = false, allowTitanium = false)
        val awEn = MarsTelemetryLogFormatter.formatAwardName(award, false)
        val awFa = MarsTelemetryLogFormatter.formatAwardName(award, true)
        val payEn = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, false)
        val payFa = MarsTelemetryLogFormatter.formatPaymentBreakdown(pay, 0, 0, true)
        val plainLine = "${player.name} funded Award: $awEn ($cost M€)!"
        val logged = MarsTelemetryLogFormatter.appendLog(
            updatePlayer(state, player.id) {
                it.copy(
                    resources = spendPayment(it.resources, pay),
                    actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
                )
            }.copy(
                fundedAwards = state.fundedAwards + award,
            ),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.MILESTONE_AWARD,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                paidCostMc = cost,
                paymentSummary = payEn,
                deltasSummary = "Funded (${state.fundedAwards.size + 1}/$MAX_AWARDS · 5/2 VP)",
                titleEn = "${player.name} funded Award: $awEn",
                titleFa = "${player.name} جایزه $awFa را حمایت مالی کرد",
                detailEn = "Paid $payEn · Endgame 5 VP (1st) / 2 VP (2nd)",
                detailFa = "پرداخت $payFa · ۵ امتیاز نفر اول / ۲ امتیاز نفر دوم",
            ),
            plainLine = plainLine,
        )
        val addedLogId = logged.structuredLog.lastOrNull()?.id ?: 0
        val withUndo = logged.copy(
            pendingTurnAwardUndos = logged.pendingTurnAwardUndos + MarsPendingAwardUndo(
                playerId = player.id,
                award = award,
                payment = pay,
                logEntryId = addedLogId,
                plainLogLine = plainLine,
            ),
        )
        return Result.success(if (player.isBot) maybeAutoAdvanceTurn(withUndo) else withUndo)
    }

    private fun handleUndoMilestoneOrAward(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_ACTION || state.pendingPrompt != null) {
            return Result.failure(IllegalStateException("Undo is only available during your Action Phase."))
        }
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (active.id != action.playerId) {
            return Result.failure(IllegalStateException("It is ${active.name}'s turn."))
        }
        val targetIdx = when {
            action.milestone != null -> state.pendingTurnAwardUndos.indexOfLast {
                it.playerId == action.playerId && it.milestone == action.milestone
            }
            action.award != null -> state.pendingTurnAwardUndos.indexOfLast {
                it.playerId == action.playerId && it.award == action.award
            }
            else -> state.pendingTurnAwardUndos.indexOfLast { it.playerId == action.playerId }
        }
        if (targetIdx < 0) {
            return Result.failure(IllegalStateException("Nothing to undo in Milestones/Awards this turn."))
        }

        val target = state.pendingTurnAwardUndos[targetIdx]
        val nextMilestones: Map<MarsMilestone, String>
        val nextAwards: List<MarsAward>
        val refundPay: MarsPayment
        val nextPendingUndos: List<MarsPendingAwardUndo>

        if (target.milestone != null) {
            refundPay = target.payment
            nextMilestones = state.claimedMilestones - target.milestone
            nextAwards = state.fundedAwards
            nextPendingUndos = state.pendingTurnAwardUndos.filterIndexed { i, _ -> i != targetIdx }
        } else if (target.award != null) {
            val sameTurnAwardIndices = state.pendingTurnAwardUndos.indices.filter { idx ->
                val entry = state.pendingTurnAwardUndos[idx]
                entry.playerId == action.playerId && entry.award != null
            }
            val targetAwardPos = sameTurnAwardIndices.indexOf(targetIdx)
            if (targetAwardPos < 0 || targetAwardPos == sameTurnAwardIndices.lastIndex) {
                refundPay = target.payment
                nextPendingUndos = state.pendingTurnAwardUndos.filterIndexed { i, _ -> i != targetIdx }
            } else {
                // Refund highest same-turn tier and shift later award entries down one payment tier.
                val lastAwardIdx = sameTurnAwardIndices.last()
                refundPay = state.pendingTurnAwardUndos[lastAwardIdx].payment
                val mutable = state.pendingTurnAwardUndos.toMutableList()
                for (k in sameTurnAwardIndices.lastIndex downTo targetAwardPos + 1) {
                    val curIdx = sameTurnAwardIndices[k]
                    val prevIdx = sameTurnAwardIndices[k - 1]
                    mutable[curIdx] = mutable[curIdx].copy(payment = mutable[prevIdx].payment)
                }
                mutable.removeAt(targetIdx)
                nextPendingUndos = mutable
            }
            nextMilestones = state.claimedMilestones
            nextAwards = state.fundedAwards.filterNot { it == target.award }
        } else {
            return Result.failure(IllegalStateException("Nothing to undo in Milestones/Awards this turn."))
        }

        val updatedStructured = if (target.logEntryId > 0) {
            state.structuredLog.filterNot { it.id == target.logEntryId }
        } else {
            state.structuredLog
        }
        val updatedPlain = if (target.plainLogLine.isNotBlank()) {
            val removeIdx = state.turnLog.lastIndexOf(target.plainLogLine)
            if (removeIdx >= 0) {
                state.turnLog.filterIndexed { i, _ -> i != removeIdx }
            } else {
                state.turnLog
            }
        } else {
            state.turnLog
        }

        val restored = updatePlayer(state, action.playerId) { p ->
            p.copy(
                resources = refundPayment(p.resources, refundPay),
                actionsTakenThisTurn = (p.actionsTakenThisTurn - 1).coerceAtLeast(0),
            )
        }.copy(
            claimedMilestones = nextMilestones,
            fundedAwards = nextAwards,
            pendingTurnAwardUndos = nextPendingUndos,
            structuredLog = updatedStructured,
            turnLog = updatedPlain,
        )
        return Result.success(restored)
    }

    // -------------------------------------------------------------------------
    // 6. Prompt Resolution Handlers
    // -------------------------------------------------------------------------

    private fun handleResolveHexPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind !in setOf(MarsPromptKind.LAND_CLAIM, MarsPromptKind.PLACE_TILE, MarsPromptKind.PLACE_OCEAN)) {
            return Result.failure(IllegalStateException("Active prompt ${prompt.kind} does not accept a hex choice."))
        }
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val hexId = action.hexId ?: return Result.failure(IllegalArgumentException("Missing hexId."))
        if (hexId !in prompt.validHexIds) return Result.failure(IllegalArgumentException("Selected hex is not valid."))

        var working = state
        if (prompt.kind == MarsPromptKind.LAND_CLAIM) {
            val targetHex = working.hexById(hexId)
            val hexLabel = if (targetHex != null) MarsTelemetryLogFormatter.formatHexLabel(targetHex) else hexId
            val actor = working.playerById(prompt.playerId)
            val srcSpec = MarsCardCatalog.get(prompt.sourceCardId)
            working = working.copy(
                hexes = working.hexes.map { if (it.id == hexId) it.copy(landClaimedBy = prompt.playerId) else it },
                pendingPrompt = null,
            )
            working = MarsTelemetryLogFormatter.appendLog(
                working,
                MarsLogEntry(
                    generation = working.generation,
                    category = MarsLogCategory.TILE_PLACED,
                    actorPlayerId = actor?.id ?: prompt.playerId,
                    actorName = actor?.name.orEmpty(),
                    actorColorHex = actor?.colorHex ?: 0xFFD27D46L,
                    cardId = srcSpec?.id,
                    hexLabel = hexLabel,
                    titleEn = "${actor?.name ?: "Player"} placed Land Claim marker",
                    titleFa = "${actor?.name ?: "بازیکن"} نشانگر تملک زمین قرار داد",
                    detailEn = "Reserved $hexLabel",
                    detailFa = "خانه $hexLabel رزرو شد",
                ),
                plainLine = "${actor?.name ?: "Player"} placed Land Claim marker on $hexLabel.",
            )
            return Result.success(advanceAfterPromptResolved(working))
        }

        val tileType = prompt.tileType ?: MarsTileType.OCEAN
        val wasTharsisOpening = working.mandatoryFirstActionPending && prompt.sourceCardId == MarsCorpCatalog.THARSIS_REPUBLIC
        working = placeTileOnHex(working, prompt.playerId, hexId, tileType, prompt.sourceCardId)

        // Handle multi-ocean placements (e.g., Lake Marineris / Ice Asteroid / Giant Ice Asteroid / Great Aquifer)
        val remaining = prompt.remainingCount - 1
        if (prompt.kind == MarsPromptKind.PLACE_OCEAN && remaining > 0 && working.oceansPlaced < MAX_OCEANS) {
            val nextValid = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, prompt.playerId, working.hexes)
            if (nextValid.isNotEmpty()) {
                working = working.copy(
                    pendingPrompt = prompt.copy(remainingCount = remaining, validHexIds = nextValid),
                )
                return Result.success(working)
            }
        }

        working = working.copy(pendingPrompt = null, mandatoryFirstActionPending = false)

        if (wasTharsisOpening) {
            // Mandatory opening city counts as 1st action of Gen 1 turn 1
            working = updatePlayer(working, prompt.playerId) { it.copy(actionsTakenThisTurn = it.actionsTakenThisTurn + 1) }
        }

        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveTargetPlayerPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind !in setOf(MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE, MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION)) {
            return Result.failure(IllegalStateException("Active prompt ${prompt.kind} does not accept a target player choice."))
        }
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val targetId = action.targetPlayerId ?: return Result.failure(IllegalArgumentException("Missing targetPlayerId."))
        val resType = prompt.targetResourceType ?: return Result.failure(IllegalStateException("No resource type."))

        var working = state
        if (targetId == "neutral") {
            if (!prompt.optional && !working.isSolo) {
                return Result.failure(IllegalArgumentException("A target opponent must be selected."))
            }
        } else {
            if (targetId == prompt.playerId) {
                return Result.failure(IllegalArgumentException("Cannot target yourself."))
            }
            val actor = working.playerById(prompt.playerId)
            val victim = working.playerById(targetId)
                ?: return Result.failure(IllegalArgumentException("Unknown target player."))
            if (prompt.candidateCardIds.isNotEmpty() && targetId !in prompt.candidateCardIds) {
                return Result.failure(IllegalArgumentException("Selected player is not an eligible target."))
            }
            val srcCard = MarsCardCatalog.get(prompt.sourceCardId)
            val resEn = MarsTelemetryLogFormatter.formatResourceName(resType, false)
            val resFa = MarsTelemetryLogFormatter.formatResourceName(resType, true)
            if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE) {
                if (resType == MarsResourceType.PLANTS && hasProtectedHabitats(victim)) {
                    return Result.failure(IllegalStateException("Target player's plants are protected by Protected Habitats."))
                }
                if (victim.resources[resType] <= 0) {
                    return Result.failure(IllegalArgumentException("Target player has no $resEn to remove."))
                }
                working = updatePlayer(working, targetId) {
                    it.copy(resources = it.resources.add(resType, -prompt.targetAmount, minVal = 0))
                }
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.ATTACK,
                        actorPlayerId = actor?.id ?: prompt.playerId,
                        actorName = actor?.name.orEmpty(),
                        actorColorHex = actor?.colorHex ?: 0xFFE05263L,
                        cardId = srcCard?.id,
                        targetPlayerName = victim.name,
                        deltasSummary = "${victim.name}: -${prompt.targetAmount} $resEn",
                        titleEn = "${actor?.name ?: "Player"} targeted ${victim.name}",
                        titleFa = "${actor?.name ?: "بازیکن"} منابع ${victim.name} را هدف گرفت",
                        detailEn = "${srcCard?.nameEn ?: "Card"} removed up to ${prompt.targetAmount} $resEn",
                        detailFa = "${srcCard?.nameFa ?: "کارت"} تا ${prompt.targetAmount} $resFa را حذف کرد",
                    ),
                    plainLine = "${actor?.name ?: "Player"} removed ${prompt.targetAmount} $resEn from ${victim.name}.",
                )
            } else if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION) {
                val minVal = if (resType == MarsResourceType.MC) -5 else 0
                if (victim.production[resType] - prompt.targetAmount < minVal) {
                    return Result.failure(IllegalArgumentException("Target player's $resEn production cannot be reduced further."))
                }
                working = updatePlayer(working, targetId) {
                    it.copy(production = it.production.add(resType, -prompt.targetAmount, minVal = minVal))
                }
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.ATTACK,
                        actorPlayerId = actor?.id ?: prompt.playerId,
                        actorName = actor?.name.orEmpty(),
                        actorColorHex = actor?.colorHex ?: 0xFFE05263L,
                        cardId = srcCard?.id,
                        targetPlayerName = victim.name,
                        deltasSummary = "${victim.name}: -${prompt.targetAmount} $resEn prod",
                        titleEn = "${actor?.name ?: "Player"} reduced ${victim.name}'s $resEn prod",
                        titleFa = "${actor?.name ?: "بازیکن"} تولید $resFa ${victim.name} را کاهش داد",
                        detailEn = "${srcCard?.nameEn ?: "Card"}: -${prompt.targetAmount} $resEn production",
                        detailFa = "${srcCard?.nameFa ?: "کارت"}: -${prompt.targetAmount} تولید $resFa",
                    ),
                    plainLine = "${actor?.name ?: "Player"} reduced ${victim.name}'s $resEn production by ${prompt.targetAmount}.",
                )
            }
        }
        working = working.copy(pendingPrompt = null)
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveCardPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val chosenCardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing cardId."))
        if (chosenCardId !in prompt.candidateCardIds) return Result.failure(IllegalArgumentException("Invalid card choice."))

        var working = state
        val actor = working.playerById(prompt.playerId)
        when (prompt.kind) {
            MarsPromptKind.PLAY_CARD_FROM_PRELUDE -> {
                val ignoreGlobal = prompt.sourceCardId == "p10_ecology_experts"
                val extraDiscount = if (prompt.sourceCardId == "p11_eccentric_sponsor") 25 else 0
                return playProjectCardCore(
                    state = working.copy(pendingPrompt = null),
                    playerId = prompt.playerId,
                    cardId = chosenCardId,
                    paymentOverride = action.payment,
                    ignoreGlobalRequirements = ignoreGlobal,
                    extraDiscount = extraDiscount,
                    consumeActionSlot = false,
                )
            }
            MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE -> {
                val discardedPreludes = prompt.candidateCardIds.filterNot { it == chosenCardId }
                val inActionPhase = working.phase == MarsPhase.MARS_ACTION
                working = updatePlayer(
                    working.copy(
                        pendingPrompt = null,
                        mandatoryFirstActionPending = false,
                        preludeDiscardIds = working.preludeDiscardIds + discardedPreludes,
                    ),
                    prompt.playerId,
                ) { if (inActionPhase) it.copy(actionsTakenThisTurn = it.actionsTakenThisTurn + 1) else it }
                working = resolvePreludeCard(working, prompt.playerId, chosenCardId)
                return Result.success(advanceAfterPromptResolved(working))
            }
            MarsPromptKind.COPY_BUILDING_PRODUCTION -> {
                val spec = MarsCardCatalog.get(chosenCardId)
                if (spec != null) {
                    val beforeCopy = working
                    working = updatePlayer(working, prompt.playerId) {
                        it.copy(production = it.production.plus(spec.productionDelta, mcMin = -5, otherMin = 0))
                    }
                    val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(beforeCopy, working, prompt.playerId, false)
                    val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(beforeCopy, working, prompt.playerId, true)
                    working = MarsTelemetryLogFormatter.appendLog(
                        working,
                        MarsLogEntry(
                            generation = working.generation,
                            category = MarsLogCategory.CARD_ACTION,
                            actorPlayerId = actor?.id ?: prompt.playerId,
                            actorName = actor?.name.orEmpty(),
                            actorColorHex = actor?.colorHex ?: 0xFF2B82C9L,
                            cardId = prompt.sourceCardId.ifBlank { null },
                            secondaryCardId = spec.id,
                            deltasSummary = diffEn,
                            titleEn = "${actor?.name ?: "Player"} Robotic Workforce copied ${spec.nameEn}",
                            titleFa = "${actor?.name ?: "بازیکن"} با نیروی رباتیک ${spec.nameFa} را کپی کرد",
                            detailEn = diffEn.ifBlank { "Copied ${spec.nameEn} production" },
                            detailFa = diffFa.ifBlank { "تولید ${spec.nameFa} کپی شد" },
                        ),
                        plainLine = "Robotic Workforce copied ${spec.nameEn} production ($diffEn).",
                    )
                }
            }
            MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE -> {
                val chosenSpec = MarsCardCatalog.get(chosenCardId)
                val chosenCorp = if (chosenSpec == null) MarsCorpCatalog.byId[chosenCardId] else null
                val targetNameEn = chosenSpec?.nameEn ?: chosenCorp?.nameEn ?: chosenCardId
                val targetNameFa = chosenSpec?.nameFa ?: chosenCorp?.nameFa ?: chosenCardId
                val resolvedResType = cardResourceTypeOf(chosenCardId)
                working = updatePlayer(working, prompt.playerId) { p ->
                    p.copy(cardResources = p.cardResources + (chosenCardId to ((p.cardResources[chosenCardId] ?: 0) + prompt.targetAmount)))
                }
                val resTextEn = MarsTelemetryLogFormatter.formatCardResourceType(
                    resolvedResType,
                    prompt.targetAmount,
                    false,
                )
                val resTextFa = MarsTelemetryLogFormatter.formatCardResourceType(
                    resolvedResType,
                    prompt.targetAmount,
                    true,
                )
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.CARD_ACTION,
                        actorPlayerId = actor?.id ?: prompt.playerId,
                        actorName = actor?.name.orEmpty(),
                        actorColorHex = actor?.colorHex ?: 0xFF2B82C9L,
                        cardId = prompt.sourceCardId.ifBlank { null },
                        secondaryCardId = chosenCardId,
                        deltasSummary = "+$resTextEn → $targetNameEn",
                        titleEn = "${actor?.name ?: "Player"} added +$resTextEn",
                        titleFa = "${actor?.name ?: "بازیکن"} +$resTextFa اضافه کرد",
                        detailEn = "Target: $targetNameEn",
                        detailFa = "کارت هدف: $targetNameFa",
                    ),
                    plainLine = "${actor?.name ?: "Player"} added +$resTextEn to $targetNameEn.",
                )
            }
            MarsPromptKind.SELECT_CARD_TO_DISCARD_FOR_DRAW -> {
                working = updatePlayer(working, prompt.playerId) { p ->
                    p.copy(handCardIds = p.handCardIds.filterNot { it == chosenCardId })
                }.copy(discardIds = working.discardIds + chosenCardId)
                working = drawCardsForPlayer(working, prompt.playerId, 1)
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.CARD_ACTION,
                        actorPlayerId = actor?.id ?: prompt.playerId,
                        actorName = actor?.name.orEmpty(),
                        actorColorHex = actor?.colorHex ?: 0xFF2B82C9L,
                        cardId = prompt.sourceCardId.ifBlank { null },
                        deltasSummary = "1 discarded · +1 card drawn",
                        titleEn = "${actor?.name ?: "Player"} cycled 1 card",
                        titleFa = "${actor?.name ?: "بازیکن"} ۱ کارت تعویض کرد",
                        detailEn = "Discarded 1 card from hand → drew 1 replacement",
                        detailFa = "۱ کارت دور انداخت ← ۱ کارت جدید کشید",
                    ),
                    plainLine = "${actor?.name ?: "Player"} discarded 1 card and drew 1 replacement.",
                )
            }
            else -> return Result.failure(IllegalStateException("Active prompt ${prompt.kind} does not accept a card choice."))
        }
        working = working.copy(pendingPrompt = null)
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveAwardPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.CHOOSE_FREE_AWARD) {
            return Result.failure(IllegalStateException("No free award prompt active."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Prompt belongs to another player."))
        }
        val award = action.award ?: return Result.failure(IllegalArgumentException("Missing award."))
        if (award in state.fundedAwards || state.fundedAwards.size >= MAX_AWARDS) {
            return Result.failure(IllegalStateException("Award cannot be funded."))
        }
        val actor = state.playerById(prompt.playerId)
        val awEn = MarsTelemetryLogFormatter.formatAwardName(award, false)
        val awFa = MarsTelemetryLogFormatter.formatAwardName(award, true)
        var working = updatePlayer(
            state.copy(
                fundedAwards = state.fundedAwards + award,
                pendingPrompt = null,
                mandatoryFirstActionPending = false,
            ),
            prompt.playerId,
        ) { it.copy(actionsTakenThisTurn = it.actionsTakenThisTurn + 1) }

        working = MarsTelemetryLogFormatter.appendLog(
            working,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.MILESTONE_AWARD,
                actorPlayerId = actor?.id ?: prompt.playerId,
                actorName = actor?.name.orEmpty(),
                actorColorHex = actor?.colorHex ?: 0xFFC23685L,
                corporationId = MarsCorpCatalog.VITOR,
                paidCostMc = 0,
                paymentSummary = "0 M€ (Vitor Free Action)",
                deltasSummary = "Funded $awEn free",
                titleEn = "${actor?.name ?: "Player"} funded $awEn for free (Vitor)",
                titleFa = "${actor?.name ?: "بازیکن"} جایزه $awFa را رایگان حمایت کرد (ویتور)",
                detailEn = "Vitor First Action: Funded $awEn at 0 M€ cost",
                detailFa = "اقدام اول ویتور: حمایت رایگان جایزه $awFa",
            ),
            plainLine = "${actor?.name ?: "Player"} (Vitor) funded Award: $awEn for free!",
        )
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveProductionPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.CHOOSE_ROBINSON_PRODUCTION) {
            return Result.failure(IllegalStateException("No production prompt active."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Prompt belongs to another player."))
        }
        val player = state.playerById(prompt.playerId) ?: return Result.failure(IllegalArgumentException("Unknown player."))
        val choice = action.resourceChoice ?: return Result.failure(IllegalArgumentException("Missing resourceChoice."))
        val lowest = lowestProductionTracks(player)
        if (choice !in lowest) {
            return Result.failure(IllegalArgumentException("Choose one of your lowest production tracks."))
        }

        var working = updatePlayer(state.copy(pendingPrompt = null), player.id) {
            it.copy(production = it.production.add(choice, 1, minVal = -5))
        }
        val trackEn = MarsTelemetryLogFormatter.formatResourceName(choice, false)
        val trackFa = MarsTelemetryLogFormatter.formatResourceName(choice, true)
        working = MarsTelemetryLogFormatter.appendLog(
            working,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CARD_ACTION,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                corporationId = MarsCorpCatalog.ROBINSON_INDUSTRIES,
                paidCostMc = 4,
                paymentSummary = "4 M€",
                deltasSummary = "+1 $trackEn prod",
                titleEn = "${player.name} activated Robinson Industries",
                titleFa = "${player.name} اقدام صنایع رابینسون را فعال کرد",
                detailEn = "Paid 4 M€ → +1 $trackEn production (lowest track)",
                detailFa = "پرداخت ۴ M€ ← +۱ تولید $trackFa",
            ),
            plainLine = "${player.name} activated Robinson Industries (-4 M€ → +1 $trackEn prod).",
        )
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveOptionPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.CHOOSE_OPTION) {
            return Result.failure(IllegalStateException("No option prompt active."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Prompt belongs to another player."))
        }
        val optionKey = action.cardId ?: return Result.failure(IllegalArgumentException("Missing option key."))
        if (optionKey !in prompt.candidateCardIds) {
            return Result.failure(IllegalArgumentException("Invalid option choice: $optionKey"))
        }
        val cleared = state.copy(pendingPrompt = null)
        val working = applyOptionChoice(cleared, prompt.playerId, prompt.sourceCardId, optionKey)
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun applyOptionChoice(
        state: MarsMatchState,
        playerId: String,
        sourceCardId: String,
        optionKey: String,
    ): MarsMatchState {
        var working = state
        when (optionKey) {
            "LUNAR_PLANTS" -> {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, 2)) }
            }
            "LUNAR_MC" -> {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, 5, minVal = -5)) }
            }
            "RECYCLON_ADD_MICROBE" -> {
                working = updatePlayer(working, playerId) { p ->
                    p.copy(cardResources = p.cardResources + (MarsCorpCatalog.RECYCLON to ((p.cardResources[MarsCorpCatalog.RECYCLON] ?: 0) + 1)))
                }
            }
            "RECYCLON_SPEND_2_PLANT_PROD" -> {
                working = updatePlayer(working, playerId) { p ->
                    val cur = p.cardResources[MarsCorpCatalog.RECYCLON] ?: 0
                    p.copy(
                        cardResources = p.cardResources + (MarsCorpCatalog.RECYCLON to (cur - 2).coerceAtLeast(0)),
                        production = p.production.add(MarsResourceType.PLANTS, 1),
                    )
                }
            }
            "FACTORUM_ENERGY_PROD" -> {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.ENERGY, 1)) }
            }
            "FACTORUM_DRAW_BUILDING" -> {
                val p = working.playerById(playerId) ?: return working
                val pay = computeOptimalPayment(p, 3, allowSteel = false, allowTitanium = false)
                working = updatePlayer(working, playerId) { it.copy(resources = spendPayment(it.resources, pay)) }
                working = revealCardsMatching(working, playerId, 1) { MarsTag.BUILDING in it.tags }
            }
            "COMET_ADD_ASTEROID" -> {
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.TITANIUM, -1)) }
                working = grantCardResources(working, playerId, CardResourceType.ASTEROID, 1)
            }
            "COMET_PLACE_OCEAN" -> {
                working = updatePlayer(working, playerId) { p ->
                    p.copy(cardResources = p.cardResources + (sourceCardId to ((p.cardResources[sourceCardId] ?: 1) - 1).coerceAtLeast(0)))
                }
                if (working.oceansPlaced < MAX_OCEANS) {
                    val validOceans = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, playerId, working.hexes)
                    if (validOceans.isNotEmpty()) {
                        val cardNameEn = MarsCardCatalog.get(sourceCardId)?.nameEn ?: "Comet Aiming"
                        val cardNameFa = MarsCardCatalog.get(sourceCardId)?.nameFa ?: "هدایت دنباله‌دار"
                        working = working.copy(
                            pendingPrompt = MarsPendingPrompt(
                                kind = MarsPromptKind.PLACE_OCEAN,
                                playerId = playerId,
                                sourceCardId = sourceCardId,
                                tileType = MarsTileType.OCEAN,
                                validHexIds = validOceans,
                                titleEn = "$cardNameEn: Place 1 Ocean",
                                titleFa = "$cardNameFa: مکان ۱ اقیانوس را انتخاب کنید",
                            ),
                        )
                    }
                }
            }
            "IMPACTOR_ADD_ASTEROID" -> {
                val p = working.playerById(playerId) ?: return working
                val pay = computeOptimalPayment(p, 6, allowSteel = false, allowTitanium = true)
                working = updatePlayer(working, playerId) { it.copy(resources = spendPayment(it.resources, pay)) }
                working = grantCardResources(working, playerId, CardResourceType.ASTEROID, 1)
            }
            "IMPACTOR_RAISE_TEMP" -> {
                working = updatePlayer(working, playerId) { p ->
                    p.copy(cardResources = p.cardResources + (sourceCardId to ((p.cardResources[sourceCardId] ?: 1) - 1).coerceAtLeast(0)))
                }
                working = raiseTemperature(working, playerId, 1)
            }
            "BIOPRINT_PLANTS" -> {
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, 2)) }
            }
            "BIOPRINT_ANIMAL" -> {
                working = grantCardResourcesAcrossTypes(
                    state = working,
                    playerId = playerId,
                    types = setOf(CardResourceType.ANIMAL),
                    count = 1,
                    excludeCardId = sourceCardId,
                    sourceCardId = sourceCardId,
                )
            }
            "HEAT_TO_MC" -> {
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, 4)) }
            }
            "HEAT_TO_PLANTS" -> {
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, 2)) }
            }
        }
        val actor = working.playerById(playerId)
        val optEn = MarsPromptOptionCatalog.label(optionKey, false)
        val optFa = MarsPromptOptionCatalog.label(optionKey, true)
        val srcSpec = MarsCardCatalog.get(sourceCardId)
        val corpSpec = MarsCorpCatalog.byId[sourceCardId]
        return MarsTelemetryLogFormatter.appendLog(
            working,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CARD_ACTION,
                actorPlayerId = playerId,
                actorName = actor?.name.orEmpty(),
                actorColorHex = actor?.colorHex ?: 0xFF2B82C9L,
                cardId = srcSpec?.id,
                corporationId = corpSpec?.id,
                deltasSummary = optEn,
                titleEn = "${actor?.name ?: "Player"} chose $optEn",
                titleFa = "${actor?.name ?: "بازیکن"} گزینه $optFa را انتخاب کرد",
                detailEn = srcSpec?.nameEn ?: corpSpec?.nameEn.orEmpty(),
                detailFa = srcSpec?.nameFa ?: corpSpec?.nameFa.orEmpty(),
            ),
            plainLine = "${actor?.name ?: "Player"} (${srcSpec?.nameEn ?: corpSpec?.nameEn ?: sourceCardId}): $optEn.",
        )
    }

    private fun handleResolveKeepCardsPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.CHOOSE_KEEP_CARDS) {
            return Result.failure(IllegalStateException("No card keep prompt active."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Prompt belongs to another player."))
        }
        val chosen = action.cardIds.filter { it in prompt.candidateCardIds }.distinct()
        if (chosen.size != prompt.remainingCount.coerceAtMost(prompt.candidateCardIds.size)) {
            return Result.failure(IllegalArgumentException("Select exactly ${prompt.remainingCount} cards."))
        }
        val discarded = prompt.candidateCardIds.filterNot { it in chosen }
        val actor = state.playerById(prompt.playerId)
        var working = updatePlayer(
            state.copy(pendingPrompt = null, discardIds = state.discardIds + discarded),
            prompt.playerId,
        ) { it.copy(handCardIds = it.handCardIds + chosen) }
        val srcSpec = MarsCardCatalog.get(prompt.sourceCardId)
        working = MarsTelemetryLogFormatter.appendLog(
            working,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.CARD_ACTION,
                actorPlayerId = prompt.playerId,
                actorName = actor?.name.orEmpty(),
                actorColorHex = actor?.colorHex ?: 0xFFC23685L,
                cardId = srcSpec?.id,
                deltasSummary = "Kept ${chosen.size}, discarded ${discarded.size}",
                titleEn = "${actor?.name ?: "Player"} kept ${chosen.size} cards (${srcSpec?.nameEn ?: "Prelude"})",
                titleFa = "${actor?.name ?: "بازیکن"} ${chosen.size} کارت نگه داشت (${srcSpec?.nameFa ?: "پیش‌درآمد"})",
                detailEn = "Kept ${chosen.size} of ${prompt.candidateCardIds.size} revealed cards",
                detailFa = "${chosen.size} از ${prompt.candidateCardIds.size} کارت نگهداری شد",
            ),
            plainLine = "${actor?.name ?: "Player"} kept ${chosen.size} cards from ${srcSpec?.nameEn ?: prompt.sourceCardId}.",
        )
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleResolveRefreshActionPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.CHOOSE_REFRESH_ACTION_CARD) {
            return Result.failure(IllegalStateException("No refresh action prompt active."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Prompt belongs to another player."))
        }
        val targetCardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing cardId."))
        if (targetCardId !in prompt.candidateCardIds) {
            return Result.failure(IllegalArgumentException("Card is not eligible for repeat."))
        }
        val refreshed = updatePlayer(state.copy(pendingPrompt = null), prompt.playerId) {
            it.copy(usedActionCardIds = it.usedActionCardIds - targetCardId)
        }
        val updatedPlayer = refreshed.playerById(prompt.playerId)!!
        return executeBlueCardAction(refreshed, updatedPlayer, targetCardId, action.payment, consumeActionSlot = false)
            .map { advanceAfterPromptResolved(it) }
    }

    private fun handleResolveSellPatents(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.SELL_PATENTS) {
            return Result.failure(IllegalStateException("Active prompt is not Sell Patents."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Only the prompt owner can resolve Sell Patents."))
        }
        val player = state.playerById(prompt.playerId) ?: return Result.failure(IllegalStateException("Unknown player."))
        return sellPatentsNow(state, player, action.cardIds)
    }

    private fun handleResolveElectroCatapult(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.kind != MarsPromptKind.ELECTRO_CATAPULT_SELL) {
            return Result.failure(IllegalStateException("Active prompt is not Electro Catapult."))
        }
        if (prompt.playerId != action.playerId) {
            return Result.failure(IllegalStateException("Only the prompt owner can resolve Electro Catapult."))
        }
        val player = state.playerById(prompt.playerId) ?: return Result.failure(IllegalStateException("Unknown player."))
        val choice = action.resourceChoice ?: MarsResourceType.STEEL
        if (choice != MarsResourceType.PLANTS && choice != MarsResourceType.STEEL) {
            return Result.failure(IllegalArgumentException("Choose Plants or Steel."))
        }
        if (player.resources[choice] < 1) return Result.failure(IllegalStateException("Not enough ${choice.name}."))

        val resEn = MarsTelemetryLogFormatter.formatResourceName(choice, false)
        val resFa = MarsTelemetryLogFormatter.formatResourceName(choice, true)
        val updated = updatePlayer(state, player.id) {
            it.copy(
                resources = it.resources
                    .add(choice, -1)
                    .add(MarsResourceType.MC, 7),
            )
        }.copy(pendingPrompt = null)
        val working = MarsTelemetryLogFormatter.appendLog(
            updated,
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.CARD_ACTION,
                actorPlayerId = player.id,
                actorName = player.name,
                actorColorHex = player.colorHex,
                cardId = prompt.sourceCardId.ifBlank { null },
                deltasSummary = "-1 $resEn → +7 M€",
                titleEn = "${player.name} sold 1 $resEn (Electro Catapult)",
                titleFa = "${player.name} ۱ $resFa فروخت (منجنیق الکتریکی)",
                detailEn = "-1 $resEn → +7 M€",
                detailFa = "-۱ $resFa ← +۷ M€",
            ),
            plainLine = "${player.name} sold 1 ${choice.name} via Electro Catapult (+7 M€).",
        )
        return Result.success(advanceAfterPromptResolved(working))
    }

    private fun handleSkipOptionalPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.success(state)
        if (prompt.playerId != action.playerId || !prompt.optional) {
            return Result.failure(IllegalStateException("This prompt cannot be skipped."))
        }
        return Result.success(advanceAfterPromptResolved(state.copy(pendingPrompt = null)))
    }

    // -------------------------------------------------------------------------
    // 7. Turn Passing, Production Phase, Final Greeneries & Endgame VP Scoring
    // -------------------------------------------------------------------------

    private fun handleEndTurn(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (state.phase != MarsPhase.MARS_ACTION || active.id != action.playerId || state.pendingPrompt != null) {
            return Result.failure(IllegalStateException("Cannot end turn right now."))
        }
        if (active.actionsTakenThisTurn < 1) {
            return Result.failure(IllegalStateException("Take at least 1 action or Pass Generation."))
        }
        return Result.success(advanceToNextActivePlayer(state))
    }

    private fun handlePassGeneration(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (state.phase != MarsPhase.MARS_ACTION || active.id != action.playerId || state.pendingPrompt != null) {
            return Result.failure(IllegalStateException("Cannot pass generation right now."))
        }
        val updated = updatePlayer(state, active.id) {
            it.copy(passedThisGeneration = true, actionsTakenThisTurn = 0)
        }
        val working = MarsTelemetryLogFormatter.appendLog(
            updated,
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.RESEARCH_PASS,
                actorPlayerId = active.id,
                actorName = active.name,
                actorColorHex = active.colorHex,
                titleEn = "${active.name} passed Generation ${state.generation}",
                titleFa = "${active.name} از نسل ${state.generation} عبور کرد",
                detailEn = "TR ${active.tr} · M€ ${active.resources.mc} · Hand ${active.handCardIds.size}",
                detailFa = "TR ${active.tr} · M€ ${active.resources.mc} · دست ${active.handCardIds.size}",
            ),
            plainLine = "${active.name} passed for Generation ${state.generation}.",
        )
        return Result.success(advanceToNextActivePlayer(working))
    }

    private fun advanceAfterPromptResolved(state: MarsMatchState): MarsMatchState {
        if (state.pendingPrompt != null) return state
        if (state.queuedPrompts.isNotEmpty()) {
            var remaining = state.queuedPrompts
            while (remaining.isNotEmpty()) {
                val head = remaining.first()
                remaining = remaining.drop(1)
                if (head.kind == MarsPromptKind.PLACE_OCEAN) {
                    if (state.oceansPlaced >= MAX_OCEANS) continue
                    val refreshedHexes = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, head.playerId, state.hexes)
                    if (refreshedHexes.isEmpty()) continue
                    return state.copy(
                        pendingPrompt = head.copy(validHexIds = refreshedHexes),
                        queuedPrompts = remaining,
                    )
                }
                if (head.kind == MarsPromptKind.PLACE_TILE) {
                    val refreshedHexes = head.sourceCardId?.let { MarsCardCatalog.get(it) }?.let { cardSpec ->
                        validHexesForCardTile(state, head.playerId, cardSpec)
                    } ?: head.tileType?.let { tileType ->
                        TharsisAtlas.validHexIdsForTile(tileType, head.playerId, state.hexes)
                    } ?: head.validHexIds.filter { hid ->
                        val hex = state.hexes.firstOrNull { it.id == hid }
                        hex != null && hex.tileType == null && (hex.landClaimedBy == null || hex.landClaimedBy == head.playerId)
                    }
                    if (refreshedHexes.isEmpty()) continue
                    return state.copy(
                        pendingPrompt = head.copy(validHexIds = refreshedHexes),
                        queuedPrompts = remaining,
                    )
                }
                if (head.kind == MarsPromptKind.LAND_CLAIM) {
                    val refreshedHexes = state.hexes
                        .filter { !it.isOffBoard && !it.isOceanReserved && !it.isNoctisReserved && it.tileType == null && it.landClaimedBy == null }
                        .map { it.id }
                    if (refreshedHexes.isEmpty()) continue
                    return state.copy(
                        pendingPrompt = head.copy(validHexIds = refreshedHexes),
                        queuedPrompts = remaining,
                    )
                }
                return state.copy(
                    pendingPrompt = head,
                    queuedPrompts = remaining,
                )
            }
            return advanceAfterPromptResolved(state.copy(queuedPrompts = emptyList()))
        }
        return when (state.phase) {
            MarsPhase.MARS_PRELUDE -> {
                val active = state.activePlayer
                if (active != null && active.pendingPreludeIds.isNotEmpty()) {
                    state
                } else {
                    val count = state.players.size
                    val nextIdx = (0 until count)
                        .map { (state.firstPlayerIndex + it) % count }
                        .firstOrNull { state.players[it].pendingPreludeIds.isNotEmpty() }
                    if (nextIdx != null) {
                        state.copy(activePlayerIndex = nextIdx)
                    } else {
                        val actionStarted = MarsTelemetryLogFormatter.appendLog(
                            state.copy(
                                phase = MarsPhase.MARS_ACTION,
                                activePlayerIndex = state.firstPlayerIndex,
                            ),
                            MarsLogEntry(
                                generation = state.generation,
                                category = MarsLogCategory.GENERATION,
                                titleEn = "Generation 1 · Action Phase Begins",
                                titleFa = "نسل ۱ · آغاز فاز اقدام",
                                detailEn = "All Prelude cards resolved. First player begins Generation 1 actions.",
                                detailFa = "همه پیش‌درآمدها اجرا شدند. بازیکن اول فاز اقدام را شروع می‌کند.",
                            ),
                            plainLine = "All Prelude cards resolved — Generation 1 Action Phase begins.",
                        )
                        checkOpeningCorpAction(actionStarted)
                    }
                }
            }
            MarsPhase.MARS_FINAL_GREENERY -> advanceFinalGreeneryIfNeeded(state)
            else -> maybeAutoAdvanceTurn(state)
        }
    }

    private fun maybeAutoAdvanceTurn(state: MarsMatchState): MarsMatchState {
        if (state.pendingPrompt == null && state.queuedPrompts.isNotEmpty()) {
            return advanceAfterPromptResolved(state)
        }
        if (state.phase != MarsPhase.MARS_ACTION || state.pendingPrompt != null) return state
        if (state.isSolo) return state // Solo takes unlimited actions until Pass
        val active = state.activePlayer ?: return state
        return if (active.actionsTakenThisTurn >= 2) {
            advanceToNextActivePlayer(state)
        } else state
    }

    private fun advanceToNextActivePlayer(state: MarsMatchState): MarsMatchState {
        val resetCurrent = updatePlayer(state, state.activePlayer!!.id) {
            it.copy(actionsTakenThisTurn = 0)
        }.copy(pendingTurnAwardUndos = emptyList())
        if (resetCurrent.players.all { it.passedThisGeneration }) {
            return runProductionPhase(resetCurrent)
        }
        val count = resetCurrent.players.size
        for (offset in 1..count) {
            val idx = (resetCurrent.activePlayerIndex + offset) % count
            if (!resetCurrent.players[idx].passedThisGeneration) {
                return checkOpeningCorpAction(resetCurrent.copy(activePlayerIndex = idx))
            }
        }
        return runProductionPhase(resetCurrent)
    }

    private fun runProductionPhase(state: MarsMatchState): MarsMatchState {
        // 1. Official Production Phase: unspent Energy -> Heat, then add TR + all 6 productions
        val producedPlayers = state.players.map { p ->
            val convertedHeat = p.resources.heat + p.resources.energy
            val nextRes = MarsResourceBundle(
                mc = (p.resources.mc + p.tr + p.production.mc).coerceAtLeast(0),
                steel = (p.resources.steel + p.production.steel).coerceAtLeast(0),
                titanium = (p.resources.titanium + p.production.titanium).coerceAtLeast(0),
                plants = (p.resources.plants + p.production.plants).coerceAtLeast(0),
                energy = p.production.energy.coerceAtLeast(0),
                heat = (convertedHeat + p.production.heat).coerceAtLeast(0),
            )
            p.copy(
                resources = nextRes,
                usedActionCardIds = emptySet(),
                passedThisGeneration = false,
                trRaisedThisGeneration = false,
                specialDesignNextBonus = 0,
                indenturedWorkersDiscount = 0,
                actionsTakenThisTurn = 0,
            )
        }

        val working = MarsTelemetryLogFormatter.appendLog(
            state.copy(players = producedPlayers, pendingTurnAwardUndos = emptyList()),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.GENERATION,
                titleEn = "Gen ${state.generation} Production Complete",
                titleFa = "پایان فاز تولید نسل ${state.generation}",
                detailEn = MarsTelemetryLogFormatter.formatProductionBreakdown(state.players, producedPlayers, false),
                detailFa = MarsTelemetryLogFormatter.formatProductionBreakdown(state.players, producedPlayers, true),
            ),
            plainLine = "Gen ${state.generation} Production complete (Energy → Heat, resources collected).",
        )

        // 2. Check endgame trigger!
        val isSoloEnd = working.isSolo && (working.isTerraformingComplete || working.generation >= working.maxSoloGenerations)
        val isMultiEnd = !working.isSolo && working.isTerraformingComplete

        if (isSoloEnd || isMultiEnd) {
            val soloWon = if (working.isSolo) working.isTerraformingComplete else null
            return beginFinalGreeneryPhase(working.copy(soloVictory = soloWon))
        }

        // 3. Advance to next Generation & Research Phase (4 cards each)
        val nextGen = working.generation + 1
        val nextFirst = (working.firstPlayerIndex + 1) % working.players.size
        var deckState = working.copy(
            generation = nextGen,
            firstPlayerIndex = nextFirst,
            activePlayerIndex = nextFirst,
        )

        val dealtPlayers = mutableListOf<MarsPlayerState>()
        for (p in deckState.players) {
            val drawn = mutableListOf<String>()
            repeat(4) {
                val (s2, cid) = popTopCard(deckState)
                deckState = s2
                if (cid != null) drawn += cid
            }
            dealtPlayers += if (deckState.draftEnabled && deckState.players.size >= 2) {
                p.copy(
                    draftPackIds = drawn,
                    draftPickedIds = emptyList(),
                    draftSubmittedPickId = null,
                    offeredCardIds = emptyList(),
                    researchConfirmed = false,
                )
            } else {
                p.copy(
                    offeredCardIds = drawn,
                    draftPackIds = emptyList(),
                    draftPickedIds = emptyList(),
                    researchConfirmed = false,
                )
            }
        }

        val nextPhase = if (deckState.draftEnabled && deckState.players.size >= 2) {
            MarsPhase.MARS_RESEARCH_DRAFT
        } else {
            MarsPhase.MARS_RESEARCH_BUY
        }
        val firstName = dealtPlayers.getOrNull(nextFirst)?.name.orEmpty()
        val phaseEn = if (nextPhase == MarsPhase.MARS_RESEARCH_DRAFT) "Draft" else "Buy"
        val phaseFa = if (nextPhase == MarsPhase.MARS_RESEARCH_DRAFT) "درفت" else "خرید کارت"

        return MarsTelemetryLogFormatter.appendLog(
            deckState.copy(
                players = dealtPlayers,
                phase = nextPhase,
            ),
            MarsLogEntry(
                generation = nextGen,
                category = MarsLogCategory.GENERATION,
                titleEn = "Generation $nextGen Begins",
                titleFa = "آغاز نسل $nextGen",
                detailEn = "First Player: $firstName · Research Phase ($phaseEn) · 4 cards dealt",
                detailFa = "بازیکن اول: $firstName · فاز پژوهش ($phaseFa) · ۴ کارت توزیع شد",
            ),
            plainLine = "Generation $nextGen begins — Research Phase ($phaseEn).",
        )
    }

    private fun beginFinalGreeneryPhase(state: MarsMatchState): MarsMatchState {
        val markedPlayers = state.players.map { p ->
            val canConvert = p.resources.plants >= plantCostForGreenery(p) &&
                TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, p.id, state.hexes).isNotEmpty()
            p.copy(finalGreeneryDone = !canConvert)
        }
        val firstEligible = (0 until markedPlayers.size)
            .map { (state.firstPlayerIndex + it) % markedPlayers.size }
            .firstOrNull { !markedPlayers[it].finalGreeneryDone }

        if (firstEligible == null) {
            return finalizeMatch(state.copy(players = markedPlayers))
        }
        return MarsTelemetryLogFormatter.appendLog(
            state.copy(
                players = markedPlayers,
                phase = MarsPhase.MARS_FINAL_GREENERY,
                activePlayerIndex = firstEligible,
            ),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.GENERATION,
                titleEn = "Final Greenery Phase",
                titleFa = "فاز پایانی فضای سبز",
                detailEn = "Convert remaining Plants into Greeneries for endgame VP.",
                detailFa = "گیاهان باقی‌مانده را برای امتیاز پایانی به فضای سبز تبدیل کنید.",
            ),
            plainLine = "Final Greenery Phase: Convert remaining Plants into Greeneries for VP!",
        )
    }

    private fun handleFinishFinalGreenery(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        if (state.phase != MarsPhase.MARS_FINAL_GREENERY) {
            return Result.failure(IllegalStateException("Not in Final Greenery phase."))
        }
        val active = state.activePlayer ?: return Result.failure(IllegalStateException("No active player."))
        if (active.id != action.playerId) return Result.failure(IllegalStateException("Not your turn."))
        val working = updatePlayer(state, active.id) { it.copy(finalGreeneryDone = true) }
        return Result.success(advanceFinalGreeneryIfNeeded(working))
    }

    private fun advanceFinalGreeneryIfNeeded(state: MarsMatchState): MarsMatchState {
        val active = state.activePlayer ?: return finalizeMatch(state)
        val canPlaceMore = active.resources.plants >= plantCostForGreenery(active) &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, active.id, state.hexes).isNotEmpty()
        val working = if (!canPlaceMore && !active.finalGreeneryDone) {
            updatePlayer(state, active.id) { it.copy(finalGreeneryDone = true) }
        } else state

        if (!working.activePlayer!!.finalGreeneryDone) return working

        val nextIdx = (0 until working.players.size)
            .map { (working.firstPlayerIndex + it) % working.players.size }
            .firstOrNull { !working.players[it].finalGreeneryDone }

        return if (nextIdx != null) {
            working.copy(activePlayerIndex = nextIdx)
        } else {
            finalizeMatch(working)
        }
    }

    fun finalizeMatch(state: MarsMatchState): MarsMatchState {
        val standings = calculateVpStandings(state)
        val winner = standings.firstOrNull()
        val summary = if (state.isSolo) {
            val won = state.soloVictory == true
            if (won) "SOLO VICTORY! Mars terraformed in ${state.generation} gens — Score: ${winner?.totalVp ?: 0} VP."
            else "SOLO MISSION FAILED — Mars not fully terraformed by Gen ${state.maxSoloGenerations} (${winner?.totalVp ?: 0} VP)."
        } else {
            "Terraforming Complete! Winner: ${winner?.playerName ?: ""} with ${winner?.totalVp ?: 0} VP."
        }
        val summaryFa = if (state.isSolo) {
            val won = state.soloVictory == true
            if (won) "پیروزی تک‌نفره در نسل ${state.generation} با امتیاز ${winner?.totalVp ?: 0} VP."
            else "پایان نسل ${state.maxSoloGenerations} — ماموریت تک‌نفره ناتمام ماند (${winner?.totalVp ?: 0} VP)."
        } else {
            "زمینی‌سازی مریخ تکمیل شد! برنده: ${winner?.playerName ?: ""} با ${winner?.totalVp ?: 0} VP."
        }
        val standingsLine = standings.joinToString(" · ") { "#${it.rank} ${it.playerName}: ${it.totalVp} VP" }
        return MarsTelemetryLogFormatter.appendLog(
            state.copy(
                phase = MarsPhase.MARS_GAME_OVER,
                pendingPrompt = null,
                pendingTurnAwardUndos = emptyList(),
                finalStandings = standings,
            ),
            MarsLogEntry(
                generation = state.generation,
                category = MarsLogCategory.GENERATION,
                titleEn = "Mission Complete · Final Standings",
                titleFa = "پایان ماموریت · جدول رده‌بندی",
                detailEn = "$summary ($standingsLine)",
                detailFa = "$summaryFa ($standingsLine)",
            ),
            plainLine = summary,
        )
    }

    fun calculateVpStandings(state: MarsMatchState): List<MarsVpBreakdown> =
        calculateDetailedVpStandings(state).map { it.summary }

    fun calculateCardVp(
        state: MarsMatchState,
        player: MarsPlayerState,
        cardId: String,
        totalCitiesOnMars: Int = state.hexes.count { !it.isOffBoard && it.isCityTile },
        totalAllCities: Int = state.hexes.count { it.isCityTile },
    ): Int {
        val spec = MarsCardCatalog.get(cardId) ?: return 0
        return when (val f = spec.vpFormula) {
            null -> 0
            is MarsVpFormula.Fixed -> f.vp
            is MarsVpFormula.PerCardResource -> ((player.cardResources[cardId] ?: 0) / f.perResources) * f.vpEach
            is MarsVpFormula.PerTag -> {
                val tagCount = if (f.countAllPlayers) {
                    state.players.sumOf { countPlayerTags(it, f.tag) }
                } else {
                    countPlayerTags(player, f.tag)
                }
                tagCount / f.perTags
            }
            is MarsVpFormula.PerCityOnMars -> {
                val count = if (f.allPlayers) totalAllCities else totalCitiesOnMars
                count / f.perCities
            }
            MarsVpFormula.CapitalOceans -> {
                val capHex = state.hexes.firstOrNull { it.tileType == MarsTileType.CAPITAL && it.ownerId == player.id }
                if (capHex != null) TharsisAtlas.countAdjacentOceans(capHex, state.hexes) else 0
            }
            MarsVpFormula.CommercialDistrictCities -> {
                val cdHex = state.hexes.firstOrNull { it.tileType == MarsTileType.COMMERCIAL_DISTRICT && it.ownerId == player.id }
                if (cdHex != null) TharsisAtlas.countAdjacentCities(cdHex, state.hexes) else 0
            }
            MarsVpFormula.SearchForLifeThreeVp -> if ((player.cardResources[cardId] ?: 0) >= 1) 3 else 0
        }
    }

    fun calculateDetailedVpStandings(state: MarsMatchState): List<MarsDetailedVpBreakdown> {
        val awardVpByPlayer = mutableMapOf<String, Int>().withDefault { 0 }
        val awardItemsByPlayer = mutableMapOf<String, MutableList<MarsAwardVpItem>>()
        if (!state.isSolo) {
            for (award in state.fundedAwards) {
                val scores = state.players.map { it to awardScoreForPlayer(state, it, award) }
                    .sortedByDescending { it.second }
                val topScore = scores.firstOrNull()?.second ?: continue
                val firstPlace = scores.filter { it.second == topScore }
                for ((p, sc) in firstPlace) {
                    awardVpByPlayer[p.id] = awardVpByPlayer.getValue(p.id) + 5
                    awardItemsByPlayer.getOrPut(p.id) { mutableListOf() }
                        .add(MarsAwardVpItem(award = award, placement = 1, metricValue = sc, vp = 5))
                }
                // Official rule: in 3+ player games, if only 1 player took 1st, 2nd place gets 2 VP
                if (state.players.size >= 3 && firstPlace.size == 1) {
                    val remaining = scores.filter { it.second < topScore }
                    val secondScore = remaining.firstOrNull()?.second
                    if (secondScore != null) {
                        for ((p, sc) in remaining) {
                            if (sc == secondScore) {
                                awardVpByPlayer[p.id] = awardVpByPlayer.getValue(p.id) + 2
                                awardItemsByPlayer.getOrPut(p.id) { mutableListOf() }
                                    .add(MarsAwardVpItem(award = award, placement = 2, metricValue = sc, vp = 2))
                            }
                        }
                    }
                }
            }
        }

        val totalCitiesOnMars = state.hexes.count { !it.isOffBoard && it.isCityTile }
        val totalAllCities = state.hexes.count { it.isCityTile }

        val raw = state.players.map { p ->
            val trVp = p.tr
            val playerMilestones = if (state.isSolo) {
                emptyList()
            } else {
                MarsMilestone.entries.filter { state.claimedMilestones[it] == p.id }
            }
            val milestoneVp = playerMilestones.size * 5
            val awardVp = awardVpByPlayer.getValue(p.id)
            val playerAwardItems = awardItemsByPlayer[p.id]?.toList().orEmpty()
            val greeneryVp = state.hexes.count { !it.isOffBoard && it.isGreeneryTile && it.ownerId == p.id }
            val ownedCities = state.hexes.filter { !it.isOffBoard && it.isCityTile && it.ownerId == p.id }
            val cityVp = ownedCities.sumOf { cityHex -> TharsisAtlas.countAdjacentGreeneries(cityHex, state.hexes) }

            val allPlayedCards = p.playedCardIds + p.playedEventIds
            val cardItems = (allPlayedCards.mapNotNull { cid ->
                val vp = calculateCardVp(state, p, cid, totalCitiesOnMars, totalAllCities)
                if (vp == 0) return@mapNotNull null
                val spec = MarsCardCatalog.get(cid)
                MarsCardVpItem(
                    cardId = cid,
                    titleEn = spec?.nameEn ?: cid,
                    titleFa = spec?.nameFa ?: spec?.nameEn ?: cid,
                    vp = vp,
                )
            } + listOfNotNull(
                if (p.corporationId == MarsCorpCatalog.ARKLIGHT) {
                    val arkVp = (p.cardResources[MarsCorpCatalog.ARKLIGHT] ?: 0) / 2
                    if (arkVp > 0) {
                        val corp = MarsCorpCatalog.get(MarsCorpCatalog.ARKLIGHT)
                        MarsCardVpItem(
                            cardId = MarsCorpCatalog.ARKLIGHT,
                            titleEn = corp.nameEn,
                            titleFa = corp.nameFa,
                            vp = arkVp,
                        )
                    } else null
                } else null,
            )).sortedWith(
                compareByDescending<MarsCardVpItem> { kotlin.math.abs(it.vp) }
                    .thenByDescending { it.vp }
                    .thenBy { it.titleEn },
            )
            val cardVp = cardItems.sumOf { it.vp }

            val total = trVp + milestoneVp + awardVp + greeneryVp + cityVp + cardVp
            val summary = MarsVpBreakdown(
                playerId = p.id,
                playerName = p.name,
                corporationId = p.corporationId,
                colorHex = p.colorHex,
                trVp = trVp,
                milestoneVp = milestoneVp,
                awardVp = awardVp,
                greeneryVp = greeneryVp,
                cityVp = cityVp,
                cardVp = cardVp,
                totalVp = total,
                tieBreakerMc = p.resources.mc,
                rank = 1,
            )
            MarsDetailedVpBreakdown(
                summary = summary,
                claimedMilestones = playerMilestones,
                awardItems = playerAwardItems,
                ownedCityCount = ownedCities.size,
                cardVpItems = cardItems,
            )
        }

        return raw
            .sortedWith(compareByDescending<MarsDetailedVpBreakdown> { it.summary.totalVp }.thenByDescending { it.summary.tieBreakerMc })
            .mapIndexed { idx, item -> item.copy(summary = item.summary.copy(rank = idx + 1)) }
    }

    // -------------------------------------------------------------------------
    // 8. Core Mechanics Helpers (Tile Placement, Global Tracks, Triggers)
    // -------------------------------------------------------------------------

    private fun placeTileOnHex(
        state: MarsMatchState,
        playerId: String,
        hexId: String,
        tileType: MarsTileType,
        sourceCardId: String,
    ): MarsMatchState {
        val hexIdx = state.hexes.indexOfFirst { it.id == hexId }
        if (hexIdx < 0) return state
        val targetHex = state.hexes[hexIdx]
        if (targetHex.tileType != null) return state
        if (targetHex.landClaimedBy != null && targetHex.landClaimedBy != playerId) return state

        val owner = if (tileType == MarsTileType.OCEAN) null else playerId
        val updatedHex = targetHex.copy(tileType = tileType, ownerId = owner, landClaimedBy = null)
        val newHexes = state.hexes.toMutableList().also { it[hexIdx] = updatedHex }

        val beforeTileState = state
        val structStartIdx = state.structuredLog.size
        val plainStartIdx = state.turnLog.size
        var working = state.copy(hexes = newHexes)

        // 1. Placement bonuses printed on the hex (skip for off-board)
        var gotSteelOrTitaniumBonus = false
        if (!targetHex.isOffBoard) {
            for (bonus in targetHex.bonuses) {
                when (bonus) {
                    HexBonus.STEEL -> {
                        gotSteelOrTitaniumBonus = true
                        working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.STEEL, 1)) }
                    }
                    HexBonus.TITANIUM -> {
                        gotSteelOrTitaniumBonus = true
                        working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.TITANIUM, 1)) }
                    }
                    HexBonus.PLANT -> {
                        working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, 1)) }
                    }
                    HexBonus.CARD -> {
                        working = drawCardsForPlayer(working, playerId, 1)
                    }
                }
            }

            // 2. Adjacent Ocean +2 M€ rebate (+3 M€ for Lakefront Resorts)
            val adjOceans = TharsisAtlas.countAdjacentOceans(updatedHex, working.hexes)
            if (adjOceans > 0) {
                val perOceanMc = if (working.playerById(playerId)?.corporationId == MarsCorpCatalog.LAKEFRONT_RESORTS) 3 else 2
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, adjOceans * perOceanMc)) }
            }

            // 3. Mining Guild: +1 Steel prod when gaining steel or titanium placement bonus
            if (gotSteelOrTitaniumBonus && working.playerById(playerId)?.corporationId == MarsCorpCatalog.MINING_GUILD) {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.STEEL, 1)) }
            }

            // 4. Mining Area / Mining Rights: +1 Steel or Titanium prod matching bonus on that hex
            if (tileType == MarsTileType.MINING_AREA || tileType == MarsTileType.MINING_RIGHTS) {
                val resType = if (HexBonus.TITANIUM in targetHex.bonuses) MarsResourceType.TITANIUM else MarsResourceType.STEEL
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(resType, 1)) }
            }
        }

        // 5. Tile-type specific global effects & triggers
        when (tileType) {
            MarsTileType.OCEAN -> {
                if (working.oceansPlaced < MAX_OCEANS) {
                    working = working.copy(oceansPlaced = working.oceansPlaced + 1)
                    working = raisePlayerTr(working, playerId, 1)
                    // Arctic Algae triggers for ALL players who have it; Lakefront Resorts gains +1 M€ prod
                    for (p in working.players) {
                        val algaePlants = p.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.oceanGainPlants ?: 0 }
                        if (algaePlants > 0) {
                            working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, algaePlants)) }
                        }
                        if (p.corporationId == MarsCorpCatalog.LAKEFRONT_RESORTS) {
                            working = updatePlayer(working, p.id) { it.copy(production = it.production.add(MarsResourceType.MC, 1, minVal = -5)) }
                        }
                    }
                }
            }

            MarsTileType.GREENERY -> {
                // Greenery raises Oxygen 1% (except during Final Greenery phase where O2 is already maxed or Solo Gen 14 ended)
                if (sourceCardId != "FINAL_GREENERY") {
                    working = raiseOxygen(working, playerId, 1)
                }
                // Herbivores trigger: +1 Animal when you place a Greenery
                val ownerState = working.playerById(playerId)
                if (ownerState != null && "c147_herbivores" in ownerState.playedCardIds) {
                    working = updatePlayer(working, playerId) { p ->
                        p.copy(cardResources = p.cardResources + ("c147_herbivores" to ((p.cardResources["c147_herbivores"] ?: 0) + 1)))
                    }
                }
            }

            MarsTileType.CITY, MarsTileType.CAPITAL -> {
                for (p in working.players) {
                    // Tharsis Republic: +1 M€ prod when ANY city is placed ON MARS; +3 M€ when YOU place a city
                    if (p.corporationId == MarsCorpCatalog.THARSIS_REPUBLIC) {
                        if (!targetHex.isOffBoard) {
                            working = updatePlayer(working, p.id) { it.copy(production = it.production.add(MarsResourceType.MC, 1, minVal = -5)) }
                        }
                        if (p.id == playerId) {
                            working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, 3)) }
                        }
                    }
                    // Rover Construction: +2 M€ whenever ANY city is placed
                    val roverMc = p.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.cityGainMc ?: 0 }
                    if (roverMc > 0) {
                        working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, roverMc)) }
                    }
                    // Immigrant City: +1 M€ prod whenever ANY city is placed (except placing Immigrant City itself already accounts for -2 + 1)
                    if ("c200_immigrant_city" in p.playedCardIds) {
                        working = updatePlayer(working, p.id) { it.copy(production = it.production.add(MarsResourceType.MC, 1, minVal = -5)) }
                    }
                    // Pets: +1 Animal whenever ANY city is placed
                    if ("c172_pets" in p.playedCardIds) {
                        working = updatePlayer(working, p.id) { pl ->
                            pl.copy(cardResources = pl.cardResources + ("c172_pets" to ((pl.cardResources["c172_pets"] ?: 0) + 1)))
                        }
                    }
                }
            }

            else -> Unit
        }

        val actor = working.playerById(playerId)
        val tileEn = MarsTelemetryLogFormatter.formatTileName(tileType, false)
        val tileFa = MarsTelemetryLogFormatter.formatTileName(tileType, true)
        val hexLabel = MarsTelemetryLogFormatter.formatHexLabel(updatedHex)
        val sourceSpec = MarsCardCatalog.get(sourceCardId)
        val diffEn = MarsTelemetryLogFormatter.summarizeStateDiff(beforeTileState, working, playerId, false)
        val diffFa = MarsTelemetryLogFormatter.summarizeStateDiff(beforeTileState, working, playerId, true)
        val tileSourceEn = sourceSpec?.nameEn
        val tileSourceFa = sourceSpec?.nameFa

        working = MarsTelemetryLogFormatter.insertLogBeforeSubEvents(
            working,
            structStartIdx,
            plainStartIdx,
            MarsLogEntry(
                generation = working.generation,
                category = MarsLogCategory.TILE_PLACED,
                actorPlayerId = actor?.id ?: playerId,
                actorName = actor?.name.orEmpty(),
                actorColorHex = actor?.colorHex ?: 0xFFD27D46L,
                cardId = sourceSpec?.id,
                corporationId = if (sourceCardId == MarsCorpCatalog.THARSIS_REPUBLIC) sourceCardId else null,
                hexLabel = hexLabel,
                deltasSummary = diffEn,
                titleEn = "${actor?.name ?: "Player"} placed $tileEn",
                titleFa = "${actor?.name ?: "بازیکن"} کاشی $tileFa ساخت",
                detailEn = listOfNotNull("Hex: $hexLabel", tileSourceEn?.let { "From $it" }, diffEn.ifBlank { null }).joinToString(" · "),
                detailFa = listOfNotNull("مکان: $hexLabel", tileSourceFa?.let { "از $it" }, diffFa.ifBlank { null }).joinToString(" · "),
            ),
            plainLine = "${actor?.name ?: "Player"} placed $tileEn on $hexLabel${if (diffEn.isNotBlank()) " ($diffEn)" else ""}.",
        )

        return working
    }

    private fun raiseTemperature(state: MarsMatchState, playerId: String, steps: Int): MarsMatchState {
        var working = state
        val actorName = state.playerById(playerId)?.name.orEmpty()
        val actorColor = state.playerById(playerId)?.colorHex ?: 0xFFD27D46L
        repeat(steps) {
            if (working.temperature >= MAX_TEMP) return@repeat
            val nextTemp = (working.temperature + 2).coerceAtMost(MAX_TEMP)
            working = working.copy(temperature = nextTemp)
            working = raisePlayerTr(working, playerId, 1)
            // Official Temperature Track Bonuses: -24°C (+1 Heat prod), -20°C (+1 Heat prod), 0°C (free Ocean)
            if (nextTemp == -24 || nextTemp == -20) {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.HEAT, 1)) }
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.GLOBAL_BONUS,
                        actorPlayerId = playerId,
                        actorName = actorName,
                        actorColorHex = actorColor,
                        deltasSummary = "+1 Heat prod",
                        titleEn = "Temp Bonus (${nextTemp}°C) · $actorName",
                        titleFa = "پاداش دما (${nextTemp}°C) · $actorName",
                        detailEn = "$actorName gained +1 Heat production",
                        detailFa = "$actorName +۱ تولید گرما دریافت کرد",
                    ),
                    plainLine = "Temp bonus at ${nextTemp}°C ($actorName): +1 Heat prod!",
                )
            } else if (nextTemp == 0 && working.oceansPlaced < MAX_OCEANS) {
                val valid = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, playerId, working.hexes)
                if (valid.isNotEmpty()) {
                    val oceanPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.PLACE_OCEAN,
                        playerId = playerId,
                        tileType = MarsTileType.OCEAN,
                        validHexIds = valid,
                        titleEn = "0°C Thermal Bonus: Place a Free Ocean!",
                        titleFa = "پاداش دمای ۰ درجه: ۱ اقیانوس رایگان بسازید!",
                    )
                    working = if (working.pendingPrompt == null) {
                        working.copy(pendingPrompt = oceanPrompt)
                    } else {
                        working.copy(queuedPrompts = working.queuedPrompts + oceanPrompt)
                    }
                    working = MarsTelemetryLogFormatter.appendLog(
                        working,
                        MarsLogEntry(
                            generation = working.generation,
                            category = MarsLogCategory.GLOBAL_BONUS,
                            actorPlayerId = playerId,
                            actorName = actorName,
                            actorColorHex = actorColor,
                            deltasSummary = "Free Ocean bonus",
                            titleEn = "0°C Thermal Bonus · $actorName",
                            titleFa = "پاداش دمای ۰°C · $actorName",
                            detailEn = "$actorName unlocked a free Ocean tile placement!",
                            detailFa = "$actorName یک اقیانوس رایگان باز کرد!",
                        ),
                        plainLine = "Temp bonus at 0°C ($actorName): Free Ocean unlocked!",
                    )
                }
            }
        }
        return working
    }

    private fun raiseOxygen(state: MarsMatchState, playerId: String, steps: Int): MarsMatchState {
        var working = state
        val actorName = state.playerById(playerId)?.name.orEmpty()
        val actorColor = state.playerById(playerId)?.colorHex ?: 0xFFD27D46L
        repeat(steps) {
            if (working.oxygen >= MAX_OXYGEN) return@repeat
            val nextO2 = (working.oxygen + 1).coerceAtMost(MAX_OXYGEN)
            working = working.copy(oxygen = nextO2)
            working = raisePlayerTr(working, playerId, 1)
            // Official Oxygen Track Bonus: 8% O2 grants +1 Temperature step!
            if (nextO2 == 8) {
                working = MarsTelemetryLogFormatter.appendLog(
                    working,
                    MarsLogEntry(
                        generation = working.generation,
                        category = MarsLogCategory.GLOBAL_BONUS,
                        actorPlayerId = playerId,
                        actorName = actorName,
                        actorColorHex = actorColor,
                        deltasSummary = "+2°C Temp + 1 TR",
                        titleEn = "8% O₂ Milestone Bonus · $actorName",
                        titleFa = "پاداش ۸٪ اکسیژن · $actorName",
                        detailEn = "$actorName raised Temperature +1 step (+2°C)!",
                        detailFa = "$actorName دما را ۱ گام (+۲°C) بالا برد!",
                    ),
                    plainLine = "8% O₂ Bonus ($actorName): +1 Temperature step!",
                )
                working = raiseTemperature(working, playerId, 1)
            }
        }
        return working
    }

    private fun raisePlayerTr(state: MarsMatchState, playerId: String, delta: Int): MarsMatchState {
        if (delta == 0) return state
        return updatePlayer(state, playerId) {
            it.copy(
                tr = (it.tr + delta).coerceAtLeast(0),
                trRaisedThisGeneration = it.trRaisedThisGeneration || delta > 0,
            )
        }
    }

    private fun applyTagPlayTriggers(state: MarsMatchState, actorId: String, card: MarsCardSpec): MarsMatchState {
        var working = state
        // 1. Saturn Systems: ANY player plays a Jovian tag -> Saturn Systems gets +1 M€ prod
        val jovianTags = card.tags.count { it == MarsTag.JOVIAN }
        if (jovianTags > 0) {
            for (p in working.players) {
                if (p.corporationId == MarsCorpCatalog.SATURN_SYSTEMS) {
                    working = updatePlayer(working, p.id) { it.copy(production = it.production.add(MarsResourceType.MC, jovianTags, minVal = -5)) }
                }
            }
        }
        // 1a. Splice: ANY player plays a Microbe tag -> actor gains 2 M€ & Splice gains 2 M€ per Microbe tag
        val microbeTags = card.tags.count { it == MarsTag.MICROBE }
        if (microbeTags > 0) {
            val splicePlayers = working.players.filter { it.corporationId == MarsCorpCatalog.SPLICE }
            if (splicePlayers.isNotEmpty()) {
                working = updatePlayer(working, actorId) { it.copy(resources = it.resources.add(MarsResourceType.MC, microbeTags * 2)) }
                for (sp in splicePlayers) {
                    working = updatePlayer(working, sp.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, microbeTags * 2)) }
                }
            }
        }

        val actor = working.playerById(actorId) ?: return working
        // 1b. Point Luna: whenever YOU play an Earth tag, draw 1 card
        if (actor.corporationId == MarsCorpCatalog.POINT_LUNA) {
            val earthTags = card.tags.count { it == MarsTag.EARTH }
            if (earthTags > 0) {
                working = drawCardsForPlayer(working, actorId, earthTags)
            }
        }
        // 1c. Arklight: whenever YOU play a Plant or Animal tag, add 1 Animal to Arklight
        if (actor.corporationId == MarsCorpCatalog.ARKLIGHT) {
            val bioTags = card.tags.count { it == MarsTag.PLANT || it == MarsTag.ANIMAL }
            if (bioTags > 0) {
                working = updatePlayer(working, actorId) { p ->
                    p.copy(cardResources = p.cardResources + (MarsCorpCatalog.ARKLIGHT to ((p.cardResources[MarsCorpCatalog.ARKLIGHT] ?: 0) + bioTags)))
                }
            }
        }
        // 1d. Recyclon: whenever YOU play a Building tag, add 1 Microbe to Recyclon or spend 2 for +1 Plant prod
        if (actor.corporationId == MarsCorpCatalog.RECYCLON && MarsTag.BUILDING in card.tags) {
            val curMicrobes = working.playerById(actorId)?.cardResources?.get(MarsCorpCatalog.RECYCLON) ?: 0
            val cardHasOwnPrompt = card.placeTile != null || card.oceanCount > 0 ||
                card.specialKey in setOf("ROBOTIC_WORKFORCE", "LAND_CLAIM", "LUNAR_EXPORTS", "PROJECT_INSPECTION") ||
                card.removeOpponentResource != null || card.decreaseOpponentProduction != null
            if (curMicrobes >= 2 && working.pendingPrompt == null && !cardHasOwnPrompt) {
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
                        kind = MarsPromptKind.CHOOSE_OPTION,
                        playerId = actorId,
                        sourceCardId = MarsCorpCatalog.RECYCLON,
                        candidateCardIds = listOf("RECYCLON_ADD_MICROBE", "RECYCLON_SPEND_2_PLANT_PROD"),
                        titleEn = "Recyclon: Add 1 Microbe or spend 2 Microbes for +1 Plant prod",
                        titleFa = "ریسایکلون: افزودن ۱ میکروب یا پرداخت ۲ میکروب برای +۱ تولید گیاه",
                    ),
                )
            } else {
                working = updatePlayer(working, actorId) { p ->
                    p.copy(cardResources = p.cardResources + (MarsCorpCatalog.RECYCLON to ((p.cardResources[MarsCorpCatalog.RECYCLON] ?: 0) + 1)))
                }
            }
        }
        // 1e. Advertising (+1 M€ prod) & Spin-off Department (Draw 1) when playing a 20+ M€ basic cost card
        if (card.cost >= 20) {
            val curActor = working.playerById(actorId) ?: actor
            var prodBonus = 0
            var drawBonus = 0
            for (cid in curActor.playedCardIds) {
                if (cid == card.id) continue
                val p = MarsCardCatalog.get(cid)?.passive ?: continue
                prodBonus += p.cost20PlusMcProd
                drawBonus += p.cost20PlusDrawCards
            }
            if (prodBonus > 0) {
                working = updatePlayer(working, actorId) { it.copy(production = it.production.add(MarsResourceType.MC, prodBonus, minVal = -5)) }
            }
            if (drawBonus > 0) {
                working = drawCardsForPlayer(working, actorId, drawBonus)
            }
        }
        // 1f. Martian Zoo (Earth tag -> +1 Animal) & Soil Bacteria (Plant or Microbe tag -> +1 Plant)
        val earthTagCount = card.tags.count { it == MarsTag.EARTH }
        val plantOrMicrobeTagCount = card.tags.count { it == MarsTag.PLANT || it == MarsTag.MICROBE }
        for (cid in (working.playerById(actorId)?.playedCardIds ?: emptyList())) {
            val p = MarsCardCatalog.get(cid)?.passive ?: continue
            if (p.earthTagAddSelfAnimal && earthTagCount > 0 && cid != card.id) {
                working = updatePlayer(working, actorId) { pl ->
                    pl.copy(cardResources = pl.cardResources + (cid to ((pl.cardResources[cid] ?: 0) + earthTagCount)))
                }
            }
            if (p.plantOrMicrobeTagGainPlant && plantOrMicrobeTagCount > 0) {
                working = updatePlayer(working, actorId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, plantOrMicrobeTagCount)) }
            }
        }
        // 2. Ecological Zone: +1 Animal per Animal/Plant tag played
        if ("c128_ecological_zone" in actor.playedCardIds) {
            val bioTags = card.tags.count { it == MarsTag.ANIMAL || it == MarsTag.PLANT }
            if (bioTags > 0) {
                working = updatePlayer(working, actorId) { p ->
                    p.copy(cardResources = p.cardResources + ("c128_ecological_zone" to ((p.cardResources["c128_ecological_zone"] ?: 0) + bioTags)))
                }
            }
        }
        // 3. Decomposers: +1 Microbe per Animal/Plant/Microbe tag played
        if ("c131_decomposers" in actor.playedCardIds) {
            val bioTags = card.tags.count { it == MarsTag.ANIMAL || it == MarsTag.PLANT || it == MarsTag.MICROBE }
            if (bioTags > 0) {
                working = updatePlayer(working, actorId) { p ->
                    p.copy(cardResources = p.cardResources + ("c131_decomposers" to ((p.cardResources["c131_decomposers"] ?: 0) + bioTags)))
                }
            }
        }
        // 4. Viral Enhancers: +1 Plant per Animal/Plant/Microbe tag played
        if ("c074_viral_enhancers" in actor.playedCardIds) {
            val bioTags = card.tags.count { it == MarsTag.ANIMAL || it == MarsTag.PLANT || it == MarsTag.MICROBE }
            if (bioTags > 0) {
                working = updatePlayer(working, actorId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, bioTags)) }
            }
        }
        // 5. Olympus Conference: alternate +1 Science / spend 1 Science to draw 1 card on Science tag
        if ("c185_olympus_conference" in actor.playedCardIds && MarsTag.SCIENCE in card.tags) {
            val sciTags = card.tags.count { it == MarsTag.SCIENCE }
            repeat(sciTags) {
                val cur = working.playerById(actorId)!!
                val tokens = cur.cardResources["c185_olympus_conference"] ?: 0
                if (tokens >= 1) {
                    working = updatePlayer(working, actorId) { p ->
                        p.copy(cardResources = p.cardResources + ("c185_olympus_conference" to (tokens - 1)))
                    }
                    working = drawCardsForPlayer(working, actorId, 1)
                } else {
                    working = updatePlayer(working, actorId) { p ->
                        p.copy(cardResources = p.cardResources + ("c185_olympus_conference" to 1))
                    }
                }
            }
        }
        return working
    }

    private fun applyDynamicCardScaling(state: MarsMatchState, playerId: String, card: MarsCardSpec): MarsMatchState {
        var working = state
        val player = working.playerById(playerId) ?: return working
        card.gainMcPerTag?.let { (tag, mult) ->
            val amt = countPlayerTags(player, tag, includeWild = true) * mult
            if (amt > 0) working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, amt)) }
        }
        card.gainMcProdPerTag?.let { (tag, mult) ->
            val amt = countPlayerTags(player, tag, includeWild = true) * mult
            if (amt > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, amt, minVal = -5)) }
        }
        if (card.gainMcProdPerAllCities) {
            val cities = working.hexes.count { !it.isOffBoard && it.isCityTile }
            if (cities > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, cities, minVal = -5)) }
        }
        if (card.gainEnergyProdPerPowerTag) {
            val tags = countPlayerTags(player, MarsTag.POWER, includeWild = true)
            if (tags > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.ENERGY, tags)) }
        }
        if (card.gainPlantProdPerPlantTag) {
            val tags = countPlayerTags(player, MarsTag.PLANT, includeWild = true)
            if (tags > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, tags)) }
        }
        return working
    }

    private fun applySpecialCardLogic(state: MarsMatchState, playerId: String, card: MarsCardSpec): MarsMatchState {
        var working = state
        val player = working.playerById(playerId) ?: return working
        when (card.specialKey) {
            "NITROGEN_RICH_ASTEROID" -> {
                val plantProdGain = if (countPlayerTags(player, MarsTag.PLANT, includeWild = true) >= 3) 4 else 1
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, plantProdGain)) }
            }
            "GAIN_PLANTS_PER_CITY" -> {
                val cities = working.hexes.count { it.isCityTile }
                if (cities > 0) working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, cities)) }
            }
            "ENERGY_PROD_PER_CITY" -> {
                val cities = working.hexes.count { it.isCityTile }
                if (cities > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.ENERGY, cities)) }
            }
            "MC_PROD_PER_OPPONENT_SPACE" -> {
                val oppSpace = working.players.filter { it.id != playerId }.sumOf { countPlayerTags(it, MarsTag.SPACE) }
                if (oppSpace > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, oppSpace, minVal = -5)) }
            }
            "GAIN_MC_PER_ALL_EVENTS" -> {
                val events = working.players.sumOf { it.playedEventIds.size }
                if (events > 0) working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, events)) }
            }
            "PLANT_PROD_PER_2_MICROBES" -> {
                val gain = countPlayerTags(player, MarsTag.MICROBE, includeWild = true) / 2
                if (gain > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, gain)) }
            }
            "MC_PROD_PER_2_BUILDINGS" -> {
                val gain = countPlayerTags(player, MarsTag.BUILDING, includeWild = true) / 2
                if (gain > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, gain, minVal = -5)) }
            }
            "TR_PER_JOVIAN" -> {
                val jovians = countPlayerTags(player, MarsTag.JOVIAN, includeWild = true)
                if (jovians > 0) working = raisePlayerTr(working, playerId, jovians)
            }
            "SPECIAL_DESIGN" -> {
                working = updatePlayer(working, playerId) { it.copy(specialDesignNextBonus = 2) }
            }
            "INDENTURED_WORKERS" -> {
                working = updatePlayer(working, playerId) { it.copy(indenturedWorkersDiscount = 8) }
            }
            "INSULATION_HEAT_TO_MC_PROD" -> {
                val shift = (player.production.heat + 1) / 2
                if (shift > 0) {
                    working = updatePlayer(working, playerId) {
                        it.copy(
                            production = it.production
                                .add(MarsResourceType.HEAT, -shift)
                                .add(MarsResourceType.MC, shift, minVal = -5),
                        )
                    }
                }
            }
            "ARTIFICIAL_PHOTOSYNTHESIS" -> {
                if (player.production.energy == 0) {
                    working = updatePlayer(working, playerId) {
                        it.copy(production = it.production.add(MarsResourceType.PLANTS, -1).add(MarsResourceType.ENERGY, 2))
                    }
                }
            }
            "HIRED_RAIDERS" -> {
                val victim = working.players.filter { it.id != playerId }.maxByOrNull { it.resources.mc }
                if (victim != null) {
                    val stolen = minOf(3, victim.resources.mc)
                    working = updatePlayer(working, victim.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, -stolen)) }
                    working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, stolen)) }
                    if (stolen > 0) {
                        working = MarsTelemetryLogFormatter.appendLog(
                            working,
                            MarsLogEntry(
                                generation = working.generation,
                                category = MarsLogCategory.ATTACK,
                                actorPlayerId = player.id,
                                actorName = player.name,
                                actorColorHex = player.colorHex,
                                cardId = card.id,
                                targetPlayerName = victim.name,
                                deltasSummary = "${victim.name}: -$stolen M€ → ${player.name}: +$stolen M€",
                                titleEn = "${player.name} raided ${victim.name} for $stolen M€",
                                titleFa = "${player.name} $stolen M€ از ${victim.name} دزدید",
                                detailEn = "${card.nameEn}: stole $stolen M€ from ${victim.name}",
                                detailFa = "${card.nameFa}: سرقت $stolen M€ از ${victim.name}",
                            ),
                            plainLine = "${player.name} (${card.nameEn}) stole $stolen M€ from ${victim.name}.",
                        )
                    }
                } else {
                    // Solo neutral opponent gives 3 M€
                    working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, 3)) }
                }
            }
            "IMPORTED_NITROGEN_ANIMALS" -> {
                working = grantCardResources(working, playerId, CardResourceType.ANIMAL, 2)
            }
            "ADD_1_TO_ANY_CARD_WITH_RES" -> {
                val candidates = player.cardResources.filter { it.value >= 1 }.keys.toList()
                if (candidates.size == 1) {
                    val cid = candidates.first()
                    working = updatePlayer(working, playerId) { p ->
                        p.copy(cardResources = p.cardResources + (cid to ((p.cardResources[cid] ?: 0) + 1)))
                    }
                } else if (candidates.size > 1) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE,
                            playerId = playerId,
                            sourceCardId = card.id,
                            targetAmount = 1,
                            candidateCardIds = candidates,
                            titleEn = "CEO's Favorite Project: Add +1 resource to card",
                            titleFa = "پروژه محبوب مدیرعامل: ۱ منبع به یک کارت بیفزایید",
                        ),
                    )
                }
            }
            "ROBOTIC_WORKFORCE" -> {
                val candidates = player.playedCardIds.filter { cid ->
                    val sp = MarsCardCatalog.get(cid)
                    sp != null && MarsTag.BUILDING in sp.tags && sp.productionDelta != MarsResourceBundle()
                }
                if (candidates.size == 1) {
                    val sp = MarsCardCatalog.get(candidates.first())!!
                    working = updatePlayer(working, playerId) {
                        it.copy(production = it.production.plus(sp.productionDelta, mcMin = -5, otherMin = 0))
                    }
                } else if (candidates.size > 1) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.COPY_BUILDING_PRODUCTION,
                            playerId = playerId,
                            sourceCardId = card.id,
                            candidateCardIds = candidates,
                            titleEn = "Robotic Workforce: Choose Building card to copy",
                            titleFa = "نیروی رباتیک: یک کارت ساختمانی برای کپی تولید انتخاب کنید",
                        ),
                    )
                }
            }
            "LAND_CLAIM" -> {
                val valid = working.hexes.filter { !it.isOffBoard && it.isEmpty && !it.isOceanReserved && !it.isNoctisReserved && it.landClaimedBy == null }.map { it.id }
                if (valid.isNotEmpty()) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.LAND_CLAIM,
                            playerId = playerId,
                            sourceCardId = card.id,
                            validHexIds = valid,
                            titleEn = "Land Claim: Reserve a Mars hex",
                            titleFa = "تملک زمین: یک خانه روی مریخ رزرو کنید",
                        ),
                    )
                }
            }
            "INTERPLANETARY_TRADE" -> {
                val distinctNonWild = buildSet {
                    addAll(MarsCorpCatalog.get(player.corporationId).tags.filter { it != MarsTag.WILD && it != MarsTag.EVENT })
                    for (cid in player.playedCardIds) {
                        val sp = MarsCardCatalog.get(cid) ?: continue
                        addAll(sp.tags.filter { it != MarsTag.WILD && it != MarsTag.EVENT })
                    }
                }.size
                val wildCount = countPlayerTags(player, MarsTag.WILD)
                val gain = (distinctNonWild + wildCount).coerceAtMost(10)
                if (gain > 0) {
                    working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, gain, minVal = -5)) }
                }
            }
            "STANFORD_TORUS" -> {
                if (working.hexById(TharsisAtlas.STANFORD_HEX_ID) == null) {
                    val stanfordHex = TharsisAtlas.createStanfordTorusHex(playerId)
                    working = working.copy(hexes = working.hexes + stanfordHex)
                    for (p in working.players) {
                        if (p.corporationId == MarsCorpCatalog.THARSIS_REPUBLIC && p.id == playerId) {
                            working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, 3)) }
                        }
                        val roverMc = p.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.cityGainMc ?: 0 }
                        if (roverMc > 0) {
                            working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, roverMc)) }
                        }
                        if ("c200_immigrant_city" in p.playedCardIds) {
                            working = updatePlayer(working, p.id) { it.copy(production = it.production.add(MarsResourceType.MC, 1, minVal = -5)) }
                        }
                        if ("c172_pets" in p.playedCardIds) {
                            working = updatePlayer(working, p.id) { pl ->
                                pl.copy(cardResources = pl.cardResources + ("c172_pets" to ((pl.cardResources["c172_pets"] ?: 0) + 1)))
                            }
                        }
                    }
                    working = MarsTelemetryLogFormatter.appendLog(
                        working,
                        MarsLogEntry(
                            generation = working.generation,
                            category = MarsLogCategory.TILE_PLACED,
                            actorPlayerId = player.id,
                            actorName = player.name,
                            actorColorHex = player.colorHex,
                            cardId = card.id,
                            hexLabel = "Stanford Torus",
                            deltasSummary = "Orbital City placed",
                            titleEn = "${player.name} placed Stanford Torus",
                            titleFa = "${player.name} شهر مداری توروس استنفورد ساخت",
                            detailEn = "Off-board orbital City tile",
                            detailFa = "کاشی شهر مداری خارج از مریخ",
                        ),
                        plainLine = "${player.name} placed Stanford Torus orbital City.",
                    )
                }
            }
            "PROJECT_INSPECTION" -> {
                val cur = working.playerById(playerId) ?: player
                val candidates = usableActionCardsForRefresh(working, cur)
                if (candidates.size == 1) {
                    val targetCid = candidates.first()
                    val refreshed = updatePlayer(working, playerId) { it.copy(usedActionCardIds = it.usedActionCardIds - targetCid) }
                    working = executeBlueCardAction(refreshed, refreshed.playerById(playerId)!!, targetCid, paymentOverride = null, consumeActionSlot = false)
                        .getOrDefault(working)
                } else if (candidates.size > 1) {
                    working = enqueuePrompt(
                        working,
                        MarsPendingPrompt(
                            kind = MarsPromptKind.CHOOSE_REFRESH_ACTION_CARD,
                            playerId = playerId,
                            sourceCardId = card.id,
                            candidateCardIds = candidates,
                            titleEn = "Project Inspection: Choose a used blue action card to repeat",
                            titleFa = "بازرسی پروژه: یک کارت آبی استفاده‌شده برای تکرار انتخاب کنید",
                        ),
                    )
                }
            }
            "BACTOVIRAL_RESEARCH" -> {
                val sci = countPlayerTags(working.playerById(playerId) ?: player, MarsTag.SCIENCE, includeWild = true)
                if (sci > 0) {
                    working = grantCardResources(working, playerId, CardResourceType.MICROBE, sci)
                }
            }
            "ROBOT_POLLINATORS" -> {
                val plants = countPlayerTags(working.playerById(playerId) ?: player, MarsTag.PLANT, includeWild = true)
                if (plants > 0) {
                    working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, plants)) }
                }
            }
            "SOIL_ENRICHMENT" -> {
                val cur = working.playerById(playerId) ?: player
                val donor = cur.cardResources.entries.firstOrNull { (cid, cnt) ->
                    cnt >= 1 && (cid == MarsCorpCatalog.RECYCLON || MarsCardCatalog.get(cid)?.cardResourceType == CardResourceType.MICROBE)
                }?.key
                if (donor != null) {
                    working = updatePlayer(working, playerId) { p ->
                        p.copy(
                            cardResources = p.cardResources + (donor to ((p.cardResources[donor] ?: 1) - 1).coerceAtLeast(0)),
                            resources = p.resources.add(MarsResourceType.PLANTS, 5),
                        )
                    }
                }
            }
            "COMMUNITY_SERVICES" -> {
                val cur = working.playerById(playerId) ?: player
                val noTagCards = cur.playedCardIds.count { cid ->
                    MarsCardCatalog.get(cid)?.tags?.isEmpty() == true
                } + if (MarsCorpCatalog.get(cur.corporationId).tags.isEmpty()) 1 else 0
                if (noTagCards > 0) {
                    working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, noTagCards, minVal = -5)) }
                }
            }
            "CONSCRIPTION" -> {
                working = updatePlayer(working, playerId) { it.copy(indenturedWorkersDiscount = it.indenturedWorkersDiscount + 16) }
            }
            "GALILEAN_WAYSTATION" -> {
                val totalJovians = working.players.sumOf { countPlayerTags(it, MarsTag.JOVIAN) }
                if (totalJovians > 0) {
                    working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, totalJovians, minVal = -5)) }
                }
            }
            "LUNAR_EXPORTS" -> {
                working = enqueuePrompt(
                    working,
                    MarsPendingPrompt(
                        kind = MarsPromptKind.CHOOSE_OPTION,
                        playerId = playerId,
                        sourceCardId = card.id,
                        candidateCardIds = listOf("LUNAR_PLANTS", "LUNAR_MC"),
                        titleEn = "Lunar Exports: +2 Plant prod OR +5 M€ prod",
                        titleFa = "صادرات قمری: +۲ تولید گیاه یا +۵ تولید M€",
                    ),
                )
            }
            "SOLAR_PROBE" -> {
                val cur = working.playerById(playerId) ?: player
                val sciIncludingThis = countPlayerTags(cur, MarsTag.SCIENCE, includeWild = true) + card.tags.count { it == MarsTag.SCIENCE }
                val draws = sciIncludingThis / 3
                if (draws > 0) {
                    working = drawCardsForPlayer(working, playerId, draws)
                }
            }
        }
        return working
    }

    private fun grantCardResources(
        state: MarsMatchState,
        playerId: String,
        type: CardResourceType,
        count: Int,
    ): MarsMatchState {
        val player = state.playerById(playerId) ?: return state
        val targets = resourceHolderIds(player).filter { cardResourceTypeOf(it) == type }
        if (targets.isEmpty()) return state
        val chosen = targets.first()
        return updatePlayer(state, playerId) { p ->
            p.copy(cardResources = p.cardResources + (chosen to ((p.cardResources[chosen] ?: 0) + count)))
        }
    }

    private fun grantCardResourcesAcrossTypes(
        state: MarsMatchState,
        playerId: String,
        types: Set<CardResourceType>,
        count: Int,
        excludeCardId: String = "",
        sourceCardId: String = "",
    ): MarsMatchState {
        val player = state.playerById(playerId) ?: return state
        val targets = resourceHolderIds(player).filter { cid ->
            cid != excludeCardId && cardResourceTypeOf(cid) in types
        }
        if (targets.isEmpty()) return state
        if (targets.size == 1) {
            val chosen = targets.first()
            return updatePlayer(state, playerId) { p ->
                p.copy(cardResources = p.cardResources + (chosen to ((p.cardResources[chosen] ?: 0) + count)))
            }
        }
        val srcSpec = MarsCardCatalog.get(sourceCardId)
        return enqueuePrompt(
            state,
            MarsPendingPrompt(
                kind = MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE,
                playerId = playerId,
                sourceCardId = sourceCardId,
                targetAmount = count,
                candidateCardIds = targets,
                titleEn = "${srcSpec?.nameEn ?: "Action"}: Choose card to receive +$count resource",
                titleFa = "${srcSpec?.nameFa ?: "اقدام"}: کارت دریافت‌کننده +$count منبع را انتخاب کنید",
            ),
        )
    }

    private fun triggerOpponentResourceRemoval(
        state: MarsMatchState,
        actorId: String,
        sourceCardId: String,
        resType: MarsResourceType,
        amount: Int,
    ): MarsMatchState {
        if (state.isSolo) return state // Optional/neutral in Solo
        val targets = state.players.filter { p ->
            p.id != actorId &&
                p.resources[resType] > 0 &&
                !(resType == MarsResourceType.PLANTS && hasProtectedHabitats(p))
        }
        if (targets.isEmpty()) return state
        val actor = state.playerById(actorId)
        val srcCard = MarsCardCatalog.get(sourceCardId)
        val resEn = MarsTelemetryLogFormatter.formatResourceName(resType, false)
        val resFa = MarsTelemetryLogFormatter.formatResourceName(resType, true)
        if (targets.size == 1) {
            val victim = targets.first()
            val removed = minOf(amount, victim.resources[resType])
            val updated = updatePlayer(state, victim.id) { it.copy(resources = it.resources.add(resType, -amount, minVal = 0)) }
            return MarsTelemetryLogFormatter.appendLog(
                updated,
                MarsLogEntry(
                    generation = state.generation,
                    category = MarsLogCategory.ATTACK,
                    actorPlayerId = actor?.id ?: actorId,
                    actorName = actor?.name.orEmpty(),
                    actorColorHex = actor?.colorHex ?: 0xFFE05263L,
                    cardId = srcCard?.id,
                    targetPlayerName = victim.name,
                    deltasSummary = "${victim.name}: -$removed $resEn",
                    titleEn = "${actor?.name ?: "Player"} removed $removed $resEn from ${victim.name}",
                    titleFa = "${actor?.name ?: "بازیکن"} $removed $resFa از ${victim.name} حذف کرد",
                    detailEn = srcCard?.nameEn.orEmpty(),
                    detailFa = srcCard?.nameFa.orEmpty(),
                ),
                plainLine = "${actor?.name ?: "Player"} (${srcCard?.nameEn}) removed $removed $resEn from ${victim.name}.",
            )
        }
        // Multiple targets: queue interactive target prompt so placement prompts never overwrite it
        return enqueuePrompt(
            state,
            MarsPendingPrompt(
                kind = MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE,
                playerId = actorId,
                sourceCardId = sourceCardId,
                targetResourceType = resType,
                targetAmount = amount,
                candidateCardIds = targets.map { it.id },
                titleEn = "Remove up to $amount ${resType.name.lowercase()} from opponent",
                titleFa = "حذف حداکثر $amount منبع از یک حریف",
                optional = true,
            ),
        )
    }

    private fun triggerOpponentProductionDecrease(
        state: MarsMatchState,
        actorId: String,
        sourceCardId: String,
        resType: MarsResourceType,
        amount: Int,
    ): MarsMatchState {
        if (state.isSolo) return state // Neutral opponent absorbs it in Solo
        val minVal = if (resType == MarsResourceType.MC) -5 else 0
        val targets = state.players.filter { p ->
            p.id != actorId && p.production[resType] - amount >= minVal
        }
        if (targets.isEmpty()) return state
        val actor = state.playerById(actorId)
        val srcCard = MarsCardCatalog.get(sourceCardId)
        val resEn = MarsTelemetryLogFormatter.formatResourceName(resType, false)
        val resFa = MarsTelemetryLogFormatter.formatResourceName(resType, true)
        if (targets.size == 1) {
            val victim = targets.first()
            val updated = updatePlayer(state, victim.id) { it.copy(production = it.production.add(resType, -amount, minVal = minVal)) }
            return MarsTelemetryLogFormatter.appendLog(
                updated,
                MarsLogEntry(
                    generation = state.generation,
                    category = MarsLogCategory.ATTACK,
                    actorPlayerId = actor?.id ?: actorId,
                    actorName = actor?.name.orEmpty(),
                    actorColorHex = actor?.colorHex ?: 0xFFE05263L,
                    cardId = srcCard?.id,
                    targetPlayerName = victim.name,
                    deltasSummary = "${victim.name}: -$amount $resEn prod",
                    titleEn = "${actor?.name ?: "Player"} reduced ${victim.name}'s $resEn prod",
                    titleFa = "${actor?.name ?: "بازیکن"} تولید $resFa ${victim.name} را کاهش داد",
                    detailEn = "${srcCard?.nameEn.orEmpty()} (-$amount $resEn prod)",
                    detailFa = "${srcCard?.nameFa.orEmpty()} (-$amount تولید $resFa)",
                ),
                plainLine = "${actor?.name ?: "Player"} (${srcCard?.nameEn}) reduced ${victim.name}'s $resEn production by $amount.",
            )
        }
        return enqueuePrompt(
            state,
            MarsPendingPrompt(
                kind = MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION,
                playerId = actorId,
                sourceCardId = sourceCardId,
                targetResourceType = resType,
                targetAmount = amount,
                candidateCardIds = targets.map { it.id },
                titleEn = "Reduce an opponent's ${resType.name.lowercase()} production by $amount",
                titleFa = "کاهش $amount تولید از یک حریف",
            ),
        )
    }

    private fun popTopCard(state: MarsMatchState): Pair<MarsMatchState, String?> {
        if (state.deckIds.isNotEmpty()) {
            return state.copy(deckIds = state.deckIds.drop(1)) to state.deckIds.first()
        }
        if (state.discardIds.isEmpty()) return state to null
        val reshuffled = state.discardIds.shuffled(Random(state.seed xor state.revision.toLong()))
        return state.copy(deckIds = reshuffled.drop(1), discardIds = emptyList()) to reshuffled.first()
    }

    private fun drawCardsForPlayer(state: MarsMatchState, playerId: String, count: Int): MarsMatchState {
        var working = state
        val drawn = mutableListOf<String>()
        repeat(count) {
            val (next, cid) = popTopCard(working)
            working = next
            if (cid != null) drawn += cid
        }
        if (drawn.isEmpty()) return working
        return updatePlayer(working, playerId) { it.copy(handCardIds = it.handCardIds + drawn) }
    }

    private fun spendPayment(resources: MarsResourceBundle, pay: MarsPayment): MarsResourceBundle =
        MarsResourceBundle(
            mc = (resources.mc - pay.mc).coerceAtLeast(0),
            steel = (resources.steel - pay.steel).coerceAtLeast(0),
            titanium = (resources.titanium - pay.titanium).coerceAtLeast(0),
            plants = resources.plants,
            energy = resources.energy,
            heat = (resources.heat - pay.heat).coerceAtLeast(0),
        )

    private fun refundPayment(resources: MarsResourceBundle, pay: MarsPayment): MarsResourceBundle =
        MarsResourceBundle(
            mc = resources.mc + pay.mc,
            steel = resources.steel + pay.steel,
            titanium = resources.titanium + pay.titanium,
            plants = resources.plants,
            energy = resources.energy,
            heat = resources.heat + pay.heat,
        )

    private fun updatePlayer(
        state: MarsMatchState,
        playerId: String,
        transform: (MarsPlayerState) -> MarsPlayerState,
    ): MarsMatchState = state.copy(
        players = state.players.map { before ->
            if (before.id != playerId) {
                before
            } else {
                var after = transform(before)
                // Manutech: every production step increase grants that resource immediately
                if (after.corporationId == MarsCorpCatalog.MANUTECH && after.production != before.production) {
                    val gainBundle = MarsResourceBundle(
                        mc = (after.production.mc - before.production.mc).coerceAtLeast(0),
                        steel = (after.production.steel - before.production.steel).coerceAtLeast(0),
                        titanium = (after.production.titanium - before.production.titanium).coerceAtLeast(0),
                        plants = (after.production.plants - before.production.plants).coerceAtLeast(0),
                        energy = (after.production.energy - before.production.energy).coerceAtLeast(0),
                        heat = (after.production.heat - before.production.heat).coerceAtLeast(0),
                    )
                    if (gainBundle != MarsResourceBundle()) {
                        after = after.copy(resources = after.resources.plus(gainBundle, mcMin = 0, otherMin = 0))
                    }
                }
                // Topsoil Contract (Microbes -> +1 M€) & Meat Industry (Animals -> +2 M€)
                if (after.cardResources != before.cardResources) {
                    val mcPerMicrobe = after.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.microbeGainMc ?: 0 }
                    val mcPerAnimal = after.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.animalGainMc ?: 0 }
                    if (mcPerMicrobe > 0 || mcPerAnimal > 0) {
                        var extraMc = 0
                        for ((cid, newCount) in after.cardResources) {
                            val diff = newCount - (before.cardResources[cid] ?: 0)
                            if (diff <= 0) continue
                            val rType = when (cid) {
                                MarsCorpCatalog.RECYCLON -> CardResourceType.MICROBE
                                MarsCorpCatalog.ARKLIGHT -> CardResourceType.ANIMAL
                                else -> MarsCardCatalog.get(cid)?.cardResourceType ?: CardResourceType.NONE
                            }
                            if (rType == CardResourceType.MICROBE) extraMc += diff * mcPerMicrobe
                            if (rType == CardResourceType.ANIMAL) extraMc += diff * mcPerAnimal
                        }
                        if (extraMc > 0) {
                            after = after.copy(resources = after.resources.add(MarsResourceType.MC, extraMc))
                        }
                    }
                }
                after
            }
        },
    )

    fun markPlayerDisconnected(state: MarsMatchState, playerId: String, nowMs: Long = System.currentTimeMillis()): MarsMatchState =
        MarsDisconnectManager.markPlayerDisconnected(state, playerId, nowMs)

    fun markPlayerReconnected(state: MarsMatchState, playerId: String): MarsMatchState =
        MarsDisconnectManager.markPlayerReconnected(state, playerId)

    fun replacePlayerWithBot(state: MarsMatchState, playerId: String, reasonEn: String? = null, reasonFa: String? = null): MarsMatchState =
        MarsDisconnectManager.replacePlayerWithBot(state, playerId, reasonEn, reasonFa)

    fun reclaimSeatFromBot(state: MarsMatchState, playerId: String): MarsMatchState =
        MarsDisconnectManager.reclaimSeatFromBot(state, playerId)

    fun processExpiredDisconnects(state: MarsMatchState, nowMs: Long = System.currentTimeMillis()): MarsMatchState =
        MarsDisconnectManager.processExpiredDisconnects(state, nowMs)
}
