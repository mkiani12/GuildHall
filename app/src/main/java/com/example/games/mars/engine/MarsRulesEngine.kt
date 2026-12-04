package com.example.games.mars.engine

import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsCardCategory
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPayment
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
        seed: Long = System.currentTimeMillis(),
    ): MarsMatchState {
        require(seats.isNotEmpty() && seats.size <= 5) { "Terraforming Mars supports 1 to 5 players." }
        val isSolo = mode == MarsPlayMode.SOLO_14_GEN || seats.size == 1
        val effectiveCorpEra = if (isSolo) true else corporateEra
        val effectiveDraft = if (isSolo) false else draftEnabled
        val rng = Random(seed)

        // Shuffle full 208-card deck (or 137 base cards when Corporate Era is off)
        val deck = MarsCardCatalog.deckForRuleset(effectiveCorpEra)
            .map { it.id }
            .shuffled(rng)
            .toMutableList()

        // Shuffle playable corporations (2 offered per seat + Beginner Corp always selectable)
        val corpsPool = MarsCorpCatalog.playableCorps(effectiveCorpEra)
            .map { it.id }
            .shuffled(rng)
            .toMutableList()

        val initialTr = if (isSolo) 14 else 20
        val baseProd = if (effectiveCorpEra) MarsResourceBundle() else MarsResourceBundle(1, 1, 1, 1, 1, 1)

        val players = seats.mapIndexed { idx, seat ->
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
            )
        }

        val baseHexes = TharsisAtlas.createInitialHexes()
        val hexes = if (isSolo) TharsisAtlas.placeSoloNeutralTiles(baseHexes, seed) else baseHexes

        val startLog = if (isSolo) {
            "Gen 1 · 14-Gen Solo Terraforming initialized (TR 14, 2 neutral cities & greeneries placed)."
        } else {
            "Gen 1 · ${players.size} megacorporations entering Tharsis (${if (effectiveCorpEra) "Corporate Era" else "Standard"}${if (effectiveDraft) " + Draft" else ""})."
        }

        return MarsMatchState(
            matchId = matchId,
            mode = if (isSolo) MarsPlayMode.SOLO_14_GEN else mode,
            corporateEra = effectiveCorpEra,
            draftEnabled = effectiveDraft,
            generation = 1,
            maxSoloGenerations = 14,
            temperature = MIN_TEMP,
            oxygen = 0,
            oceansPlaced = 0,
            firstPlayerIndex = 0,
            activePlayerIndex = 0,
            phase = MarsPhase.MARS_CORP_SELECT,
            hexes = hexes,
            deckIds = deck,
            discardIds = emptyList(),
            players = players,
            turnLog = listOf(startLog),
            revision = 1,
            seed = seed,
        )
    }

    // -------------------------------------------------------------------------
    // 2. Queries: Tags, Values, Discounts, Requirements, Milestones, Awards
    // -------------------------------------------------------------------------

    fun countPlayerTags(player: MarsPlayerState, tag: MarsTag, includeEvents: Boolean = false): Int {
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
        // Played passive discounts
        for (cid in player.playedCardIds) {
            val p = MarsCardCatalog.get(cid)?.passive ?: continue
            cost -= p.discountAllCards
            if (p.discountTag != null && p.discountTagAmount > 0) {
                cost -= p.discountTagAmount * card.tags.count { it == p.discountTag }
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

    fun maxBuyingPower(
        player: MarsPlayerState,
        allowSteel: Boolean,
        allowTitanium: Boolean,
    ): Int {
        var power = player.resources.mc
        if (player.corporationId == MarsCorpCatalog.HELION) power += player.resources.heat
        if (allowSteel) power += player.resources.steel * steelValue(player)
        if (allowTitanium) power += player.resources.titanium * titaniumValue(player)
        return power
    }

    fun computeOptimalPayment(
        player: MarsPlayerState,
        cost: Int,
        allowSteel: Boolean,
        allowTitanium: Boolean,
    ): MarsPayment {
        var remaining = cost.coerceAtLeast(0)
        var tiUsed = 0
        var stUsed = 0
        var mcUsed = 0
        var htUsed = 0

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
        // If still short, allow slight overpayment with 1 Steel or 1 Titanium
        if (remaining > 0 && allowSteel && stUsed < player.resources.steel) {
            stUsed++
            remaining = (remaining - steelValue(player)).coerceAtLeast(0)
        }
        if (remaining > 0 && allowTitanium && tiUsed < player.resources.titanium) {
            tiUsed++
            remaining = (remaining - titaniumValue(player)).coerceAtLeast(0)
        }
        return MarsPayment(mc = mcUsed, steel = stUsed, titanium = tiUsed, heat = htUsed)
    }

    fun paymentCoversCost(
        player: MarsPlayerState,
        payment: MarsPayment,
        cost: Int,
        allowSteel: Boolean,
        allowTitanium: Boolean,
    ): Boolean {
        if (payment.mc < 0 || payment.steel < 0 || payment.titanium < 0 || payment.heat < 0) return false
        if (payment.mc > player.resources.mc) return false
        if (payment.steel > 0 && (!allowSteel || payment.steel > player.resources.steel)) return false
        if (payment.titanium > 0 && (!allowTitanium || payment.titanium > player.resources.titanium)) return false
        if (payment.heat > 0 && (player.corporationId != MarsCorpCatalog.HELION || payment.heat > player.resources.heat)) return false
        val total = payment.mc +
            payment.steel * steelValue(player) +
            payment.titanium * titaniumValue(player) +
            payment.heat
        return total >= cost
    }

    fun evaluateCardPlayability(state: MarsMatchState, player: MarsPlayerState, card: MarsCardSpec): CardPlayability {
        val tol = globalRequirementTolerance(player)
        val req = card.requirement
        val effCost = effectiveCardCost(player, card)

        // 1. Global parameters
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

        // 2. Tag requirements
        for ((tag, needed) in req.requiredTags) {
            if (countPlayerTags(player, tag) < needed) {
                return CardPlayability(false, effCost, "Needs $needed ${tag.name.lowercase()} tags", "نیاز به $needed نشان ${tag.name}")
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
        }

        // 6. Board & tile placement availability
        if (req.requiresAnyCityOnMars && state.hexes.none { !it.isOffBoard && it.isCityTile }) {
            return CardPlayability(false, effCost, "Needs a City on Mars", "نیاز به یک شهر روی مریخ")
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
        if (maxBuyingPower(player, allowSteel, allowTitanium) < effCost) {
            return CardPlayability(false, effCost, "Needs $effCost M€", "نیاز به $effCost M€")
        }

        val optimal = computeOptimalPayment(player, effCost, allowSteel, allowTitanium)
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
            MarsMilestone.BUILDER -> countPlayerTags(player, MarsTag.BUILDING) to 8
            MarsMilestone.PLANNER -> player.handCardIds.size to 16
        }

    fun canClaimMilestone(state: MarsMatchState, player: MarsPlayerState, milestone: MarsMilestone): Boolean {
        if (state.mode == MarsPlayMode.SOLO_14_GEN) return false
        if (state.claimedMilestones.size >= MAX_MILESTONES) return false
        if (milestone in state.claimedMilestones) return false
        if (maxBuyingPower(player, allowSteel = false, allowTitanium = false) < MILESTONE_COST) return false
        val (cur, req) = milestoneProgress(state, player, milestone)
        return cur >= req
    }

    fun nextAwardCost(state: MarsMatchState): Int? =
        AWARD_COSTS.getOrNull(state.fundedAwards.size)

    fun canFundAward(state: MarsMatchState, player: MarsPlayerState, award: MarsAward): Boolean {
        if (state.mode == MarsPlayMode.SOLO_14_GEN) return false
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

    fun canActivateCardAction(state: MarsMatchState, player: MarsPlayerState, cardId: String): Boolean {
        if (cardId in player.usedActionCardIds) return false
        if (cardId == MarsCorpCatalog.UNMI) {
            return player.corporationId == MarsCorpCatalog.UNMI &&
                player.trRaisedThisGeneration &&
                maxBuyingPower(player, false, false) >= 3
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
        }
        if (act.addTargetCardResourceType != CardResourceType.NONE) {
            val hasTarget = player.playedCardIds.any { cid ->
                MarsCardCatalog.get(cid)?.cardResourceType == act.addTargetCardResourceType
            }
            if (!hasTarget) return false
        }
        return true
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
            MarsActionKind.PICK_DRAFT_CARD -> handleDraftPick(state, action)
            MarsActionKind.CONFIRM_RESEARCH_BUY -> handleResearchBuy(state, action)
            MarsActionKind.PLAY_PROJECT_CARD -> handlePlayProjectCard(state, action)
            MarsActionKind.ACTIVATE_CARD_ACTION -> handleActivateCardAction(state, action)
            MarsActionKind.USE_STANDARD_PROJECT -> handleStandardProject(state, action)
            MarsActionKind.CONVERT_PLANTS_TO_GREENERY -> handleConvertPlants(state, action)
            MarsActionKind.CONVERT_HEAT_TO_TEMP -> handleConvertHeat(state, action)
            MarsActionKind.CLAIM_MILESTONE -> handleClaimMilestone(state, action)
            MarsActionKind.FUND_AWARD -> handleFundAward(state, action)
            MarsActionKind.RESOLVE_HEX_PROMPT -> handleResolveHexPrompt(state, action)
            MarsActionKind.RESOLVE_TARGET_PLAYER_PROMPT -> handleResolveTargetPlayerPrompt(state, action)
            MarsActionKind.RESOLVE_CARD_PROMPT -> handleResolveCardPrompt(state, action)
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
        var updatedPlayer = player.copy(
            corporationId = corp.id,
            resources = corp.startingResources.copy(mc = corp.startingMc - cardCost),
            production = player.production.plus(corp.startingProduction, mcMin = -5, otherMin = 0),
            handCardIds = keptCards,
            offeredCorpIds = emptyList(),
            offeredCardIds = emptyList(),
            setupConfirmed = true,
        )

        // Saturn Systems own Jovian tag immediately triggers +1 M€ prod
        if (corp.id == MarsCorpCatalog.SATURN_SYSTEMS) {
            updatedPlayer = updatedPlayer.copy(
                production = updatedPlayer.production.add(MarsResourceType.MC, 1, minVal = -5),
            )
        }

        var working = state.copy(
            players = state.players.toMutableList().also { it[pIdx] = updatedPlayer },
            discardIds = state.discardIds + discarded,
            turnLog = (state.turnLog + "${player.name} leads ${corp.nameEn} (${keptCards.size} cards kept).").takeLast(60),
        )

        // Check if Inventrix draws 3 cards immediately
        if (corp.firstActionKey == "DRAW_3") {
            working = drawCardsForPlayer(working, player.id, 3)
        }

        // If all players have confirmed their corporations, enter Action Phase!
        if (working.players.all { it.setupConfirmed }) {
            // Check Saturn Systems triggers for other players' Jovian corps
            working = working.copy(
                phase = MarsPhase.MARS_ACTION,
                activePlayerIndex = working.firstPlayerIndex,
            )
            // If active player is Tharsis Republic, queue mandatory first-action City placement!
            working = checkTharsisOpeningCity(working)
        } else {
            // Advance focus to next unconfirmed player (helpful for Pass & Play)
            val nextUnconfirmed = working.players.indexOfFirst { !it.setupConfirmed }
            if (nextUnconfirmed >= 0) {
                working = working.copy(activePlayerIndex = nextUnconfirmed)
            }
        }
        return Result.success(working)
    }

    private fun checkTharsisOpeningCity(state: MarsMatchState): MarsMatchState {
        val active = state.activePlayer ?: return state
        if (state.generation == 1 &&
            active.corporationId == MarsCorpCatalog.THARSIS_REPUBLIC &&
            state.hexes.none { it.isCityTile && it.ownerId == active.id } &&
            state.pendingPrompt == null
        ) {
            val validHexes = TharsisAtlas.validHexIdsForTile(MarsTileType.CITY, active.id, state.hexes)
            if (validHexes.isNotEmpty()) {
                return state.copy(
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
                turnLog = if (draftComplete) {
                    (working.turnLog + "Gen ${working.generation} · Draft complete! Choose cards to buy (3 M€ each).").takeLast(60)
                } else {
                    working.turnLog
                },
            )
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

        var working = state.copy(
            players = state.players.toMutableList().also { it[pIdx] = updatedPlayer },
            discardIds = state.discardIds + discarded,
            turnLog = (state.turnLog + "${player.name} bought ${buyIds.size} project card(s).").takeLast(60),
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
        if (active.actionsTakenThisTurn >= 2 && state.mode != MarsPlayMode.SOLO_14_GEN) {
            return Result.failure(IllegalStateException("You have already taken 2 actions this turn."))
        }
        return Result.success(active)
    }

    private fun handlePlayProjectCard(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val cardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing cardId."))
        if (cardId !in player.handCardIds) return Result.failure(IllegalArgumentException("Card not in hand."))
        val card = MarsCardCatalog.get(cardId) ?: return Result.failure(IllegalArgumentException("Unknown card."))

        val playability = evaluateCardPlayability(state, player, card)
        if (!playability.canPlay) return Result.failure(IllegalStateException(playability.reasonEn))

        val allowSteel = MarsTag.BUILDING in card.tags
        val allowTitanium = MarsTag.SPACE in card.tags
        val payment = action.payment ?: playability.suggestedPayment
        if (!paymentCoversCost(player, payment, playability.effectiveCost, allowSteel, allowTitanium)) {
            return Result.failure(IllegalArgumentException("Payment does not cover ${playability.effectiveCost} M€."))
        }

        var working = state
        // Spend payment & move card from hand to played tableau/events
        working = updatePlayer(working, player.id) { p ->
            val newHand = p.handCardIds.filterNot { it == cardId }
            val newPlayed = if (card.category != MarsCardCategory.EVENT_RED) p.playedCardIds + cardId else p.playedCardIds
            val newEvents = if (card.category == MarsCardCategory.EVENT_RED) p.playedEventIds + cardId else p.playedEventIds
            val newCardRes = if (card.initialCardResources > 0) {
                p.cardResources + (cardId to ((p.cardResources[cardId] ?: 0) + card.initialCardResources))
            } else p.cardResources
            p.copy(
                resources = spendPayment(p.resources, payment),
                handCardIds = newHand,
                playedCardIds = newPlayed,
                playedEventIds = newEvents,
                cardResources = newCardRes,
                specialDesignNextBonus = 0,
                indenturedWorkersDiscount = 0,
                actionsTakenThisTurn = p.actionsTakenThisTurn + 1,
            )
        }

        // Credicor +4 M€ rebate on basic cost >= 20
        if (player.corporationId == MarsCorpCatalog.CREDICOR && card.cost >= 20) {
            working = updatePlayer(working, player.id) { it.copy(resources = it.resources.add(MarsResourceType.MC, 4)) }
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
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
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
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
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

        working = working.copy(
            turnLog = (working.turnLog + "${player.name} played ${card.nameEn} (${playability.effectiveCost} M€).").takeLast(60),
        )

        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleActivateCardAction(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val cardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing action cardId."))
        if (!canActivateCardAction(state, player, cardId)) {
            return Result.failure(IllegalStateException("Action cannot be activated right now."))
        }

        var working = state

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
            working = working.copy(
                turnLog = (working.turnLog + "${player.name} activated UNMI (-3 M€ → +1 TR).").takeLast(60),
            )
            return Result.success(maybeAutoAdvanceTurn(working))
        }

        val spec = MarsCardCatalog.get(cardId) ?: return Result.failure(IllegalArgumentException("Unknown card."))
        val act = spec.action ?: return Result.failure(IllegalArgumentException("Card has no action."))

        // Pay costs
        val allowSteel = act.specialKey == "PLACE_OCEAN_STEEL"
        val allowTi = act.specialKey == "PLACE_OCEAN_TI"
        val pay = if (act.mcCost > 0) {
            action.payment ?: computeOptimalPayment(player, act.mcCost, allowSteel, allowTi)
        } else MarsPayment()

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
                actionsTakenThisTurn = p.actionsTakenThisTurn + 1,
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
                    if (hit) {
                        working = updatePlayer(working, player.id) { p ->
                            p.copy(cardResources = p.cardResources + (cardId to ((p.cardResources[cardId] ?: 0) + 1)))
                        }
                    }
                    working = working.copy(
                        discardIds = working.discardIds + revealed,
                        turnLog = (working.turnLog + "${player.name} Search For Life revealed ${revSpec?.nameEn}: ${if (hit) "MICROBE FOUND! (+1 Science)" else "no microbe"}.").takeLast(60),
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
                val targetMicrobeCard = cur.playedCardIds.firstOrNull { cid ->
                    cid != cardId && MarsCardCatalog.get(cid)?.cardResourceType == CardResourceType.MICROBE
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
                working = working.copy(
                    pendingPrompt = MarsPendingPrompt(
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
        }

        if (act.specialKey != "SEARCH_FOR_LIFE") {
            working = working.copy(
                turnLog = (working.turnLog + "${player.name} activated ${spec.nameEn}.").takeLast(60),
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

        working = working.copy(
            turnLog = (working.turnLog + "${player.name} used Standard Project: ${project.name.replace('_', ' ')}.").takeLast(60),
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun sellPatentsNow(state: MarsMatchState, player: MarsPlayerState, cardIds: List<String>): Result<MarsMatchState> {
        val valid = cardIds.filter { it in player.handCardIds }.distinct()
        if (valid.isEmpty()) return Result.failure(IllegalArgumentException("Select at least 1 card to sell."))
        val working = updatePlayer(state, player.id) {
            it.copy(
                handCardIds = it.handCardIds.filterNot { cid -> cid in valid },
                resources = it.resources.add(MarsResourceType.MC, valid.size),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }.copy(
            discardIds = state.discardIds + valid,
            pendingPrompt = null,
            turnLog = (state.turnLog + "${player.name} sold ${valid.size} patent(s) for +${valid.size} M€.").takeLast(60),
        )
        return Result.success(maybeAutoAdvanceTurn(working))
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

        val working = updatePlayer(state, player.id) {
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
            turnLog = (state.turnLog + "${player.name} converted $cost Plants into a Greenery.").takeLast(60),
        )
        return Result.success(working)
    }

    private fun handleConvertHeat(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        if (player.resources.heat < 8) return Result.failure(IllegalStateException("Needs 8 Heat."))
        if (state.temperature >= MAX_TEMP) return Result.failure(IllegalStateException("Temperature is already +8°C."))

        var working = updatePlayer(state, player.id) {
            it.copy(
                resources = it.resources.add(MarsResourceType.HEAT, -8),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }
        working = raiseTemperature(working, player.id, 1)
        working = working.copy(
            turnLog = (working.turnLog + "${player.name} converted 8 Heat → +2°C Temperature.").takeLast(60),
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
        val working = updatePlayer(state, player.id) {
            it.copy(
                resources = spendPayment(it.resources, pay),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }.copy(
            claimedMilestones = state.claimedMilestones + (ms to player.id),
            turnLog = (state.turnLog + "${player.name} claimed Milestone: ${ms.name} (5 VP)!").takeLast(60),
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleFundAward(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val player = requireActiveActionTurn(state, action.playerId).getOrElse { return Result.failure(it) }
        val award = action.award ?: return Result.failure(IllegalArgumentException("Missing award."))
        if (!canFundAward(state, player, award)) {
            return Result.failure(IllegalStateException("Cannot fund award ${award.name}."))
        }
        val cost = nextAwardCost(state)!!
        val pay = computeOptimalPayment(player, cost, allowSteel = false, allowTitanium = false)
        val working = updatePlayer(state, player.id) {
            it.copy(
                resources = spendPayment(it.resources, pay),
                actionsTakenThisTurn = it.actionsTakenThisTurn + 1,
            )
        }.copy(
            fundedAwards = state.fundedAwards + award,
            turnLog = (state.turnLog + "${player.name} funded Award: ${award.name} ($cost M€)!").takeLast(60),
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    // -------------------------------------------------------------------------
    // 6. Prompt Resolution Handlers
    // -------------------------------------------------------------------------

    private fun handleResolveHexPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val hexId = action.hexId ?: return Result.failure(IllegalArgumentException("Missing hexId."))
        if (hexId !in prompt.validHexIds) return Result.failure(IllegalArgumentException("Selected hex is not valid."))

        var working = state
        if (prompt.kind == MarsPromptKind.LAND_CLAIM) {
            working = working.copy(
                hexes = working.hexes.map { if (it.id == hexId) it.copy(landClaimedBy = prompt.playerId) else it },
                pendingPrompt = null,
                turnLog = (working.turnLog + "Land Claim marker placed on $hexId.").takeLast(60),
            )
            return Result.success(maybeAutoAdvanceTurn(working))
        }

        val tileType = prompt.tileType ?: MarsTileType.OCEAN
        val wasTharsisOpening = working.mandatoryFirstActionPending && prompt.sourceCardId == MarsCorpCatalog.THARSIS_REPUBLIC
        working = placeTileOnHex(working, prompt.playerId, hexId, tileType, prompt.sourceCardId)

        // Handle multi-ocean placements (e.g., Lake Marineris / Ice Asteroid / Giant Ice Asteroid)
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

        // If we are in Final Greenery phase, check if player can place another or advance
        if (working.phase == MarsPhase.MARS_FINAL_GREENERY) {
            return Result.success(advanceFinalGreeneryIfNeeded(working))
        }

        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleResolveTargetPlayerPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val targetId = action.targetPlayerId ?: return Result.failure(IllegalArgumentException("Missing targetPlayerId."))
        val resType = prompt.targetResourceType ?: return Result.failure(IllegalStateException("No resource type."))

        var working = state
        if (targetId != "neutral") {
            if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE) {
                working = updatePlayer(working, targetId) {
                    it.copy(resources = it.resources.add(resType, -prompt.targetAmount, minVal = 0))
                }
            } else if (prompt.kind == MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION) {
                val minVal = if (resType == MarsResourceType.MC) -5 else 0
                working = updatePlayer(working, targetId) {
                    it.copy(production = it.production.add(resType, -prompt.targetAmount, minVal = minVal))
                }
            }
        }
        working = working.copy(pendingPrompt = null)
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleResolveCardPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        if (prompt.playerId != action.playerId) return Result.failure(IllegalStateException("Prompt belongs to another player."))
        val chosenCardId = action.cardId ?: return Result.failure(IllegalArgumentException("Missing cardId."))
        if (chosenCardId !in prompt.candidateCardIds) return Result.failure(IllegalArgumentException("Invalid card choice."))

        var working = state
        when (prompt.kind) {
            MarsPromptKind.COPY_BUILDING_PRODUCTION -> {
                val spec = MarsCardCatalog.get(chosenCardId)
                if (spec != null) {
                    working = updatePlayer(working, prompt.playerId) {
                        it.copy(production = it.production.plus(spec.productionDelta, mcMin = -5, otherMin = 0))
                    }
                    working = working.copy(
                        turnLog = (working.turnLog + "Robotic Workforce copied ${spec.nameEn} production.").takeLast(60),
                    )
                }
            }
            MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE -> {
                working = updatePlayer(working, prompt.playerId) { p ->
                    p.copy(cardResources = p.cardResources + (chosenCardId to ((p.cardResources[chosenCardId] ?: 0) + prompt.targetAmount)))
                }
            }
            MarsPromptKind.SELECT_CARD_TO_DISCARD_FOR_DRAW -> {
                working = updatePlayer(working, prompt.playerId) { p ->
                    p.copy(handCardIds = p.handCardIds.filterNot { it == chosenCardId })
                }.copy(discardIds = working.discardIds + chosenCardId)
                working = drawCardsForPlayer(working, prompt.playerId, 1)
            }
            else -> Unit
        }
        working = working.copy(pendingPrompt = null)
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleResolveSellPatents(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        val player = state.playerById(prompt.playerId) ?: return Result.failure(IllegalStateException("Unknown player."))
        return sellPatentsNow(state, player, action.cardIds)
    }

    private fun handleResolveElectroCatapult(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.failure(IllegalStateException("No active prompt."))
        val player = state.playerById(prompt.playerId) ?: return Result.failure(IllegalStateException("Unknown player."))
        val choice = action.resourceChoice ?: MarsResourceType.STEEL
        if (choice != MarsResourceType.PLANTS && choice != MarsResourceType.STEEL) {
            return Result.failure(IllegalArgumentException("Choose Plants or Steel."))
        }
        if (player.resources[choice] < 1) return Result.failure(IllegalStateException("Not enough ${choice.name}."))

        val working = updatePlayer(state, player.id) {
            it.copy(
                resources = it.resources
                    .add(choice, -1)
                    .add(MarsResourceType.MC, 7),
            )
        }.copy(
            pendingPrompt = null,
            turnLog = (state.turnLog + "${player.name} sold 1 ${choice.name} via Electro Catapult (+7 M€).").takeLast(60),
        )
        return Result.success(maybeAutoAdvanceTurn(working))
    }

    private fun handleSkipOptionalPrompt(state: MarsMatchState, action: MarsPlayerAction): Result<MarsMatchState> {
        val prompt = state.pendingPrompt ?: return Result.success(state)
        if (prompt.playerId != action.playerId || !prompt.optional) {
            return Result.failure(IllegalStateException("This prompt cannot be skipped."))
        }
        return Result.success(maybeAutoAdvanceTurn(state.copy(pendingPrompt = null)))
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
        val working = updatePlayer(state, active.id) {
            it.copy(passedThisGeneration = true, actionsTakenThisTurn = 0)
        }.copy(
            turnLog = (state.turnLog + "${active.name} passed for Generation ${state.generation}.").takeLast(60),
        )
        return Result.success(advanceToNextActivePlayer(working))
    }

    private fun maybeAutoAdvanceTurn(state: MarsMatchState): MarsMatchState {
        if (state.phase != MarsPhase.MARS_ACTION || state.pendingPrompt != null) return state
        if (state.mode == MarsPlayMode.SOLO_14_GEN) return state // Solo takes unlimited actions until Pass
        val active = state.activePlayer ?: return state
        return if (active.actionsTakenThisTurn >= 2) {
            advanceToNextActivePlayer(state)
        } else state
    }

    private fun advanceToNextActivePlayer(state: MarsMatchState): MarsMatchState {
        val resetCurrent = updatePlayer(state, state.activePlayer!!.id) { it.copy(actionsTakenThisTurn = 0) }
        if (resetCurrent.players.all { it.passedThisGeneration }) {
            return runProductionPhase(resetCurrent)
        }
        val count = resetCurrent.players.size
        for (offset in 1..count) {
            val idx = (resetCurrent.activePlayerIndex + offset) % count
            if (!resetCurrent.players[idx].passedThisGeneration) {
                return checkTharsisOpeningCity(resetCurrent.copy(activePlayerIndex = idx))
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

        val working = state.copy(
            players = producedPlayers,
            turnLog = (state.turnLog + "Gen ${state.generation} Production complete (Energy → Heat, resources collected).").takeLast(60),
        )

        // 2. Check endgame trigger!
        val isSoloEnd = working.mode == MarsPlayMode.SOLO_14_GEN && working.generation >= working.maxSoloGenerations
        val isMultiEnd = working.mode != MarsPlayMode.SOLO_14_GEN && working.isTerraformingComplete

        if (isSoloEnd || isMultiEnd) {
            val soloWon = if (working.mode == MarsPlayMode.SOLO_14_GEN) working.isTerraformingComplete else null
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

        return deckState.copy(
            players = dealtPlayers,
            phase = nextPhase,
            turnLog = (deckState.turnLog + "Generation $nextGen begins — Research Phase (${if (nextPhase == MarsPhase.MARS_RESEARCH_DRAFT) "Draft" else "Buy"}).").takeLast(60),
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
        return state.copy(
            players = markedPlayers,
            phase = MarsPhase.MARS_FINAL_GREENERY,
            activePlayerIndex = firstEligible,
            turnLog = (state.turnLog + "Final Greenery Phase: Convert remaining Plants into Greeneries for VP!").takeLast(60),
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
        val summary = if (state.mode == MarsPlayMode.SOLO_14_GEN) {
            val won = state.soloVictory == true
            if (won) "SOLO VICTORY! Mars terraformed in ${state.generation} gens — Score: ${winner?.totalVp ?: 0} VP."
            else "SOLO MISSION FAILED — Mars not fully terraformed by Gen 14 (${winner?.totalVp ?: 0} VP)."
        } else {
            "Terraforming Complete! Winner: ${winner?.playerName ?: ""} with ${winner?.totalVp ?: 0} VP."
        }
        return state.copy(
            phase = MarsPhase.MARS_GAME_OVER,
            pendingPrompt = null,
            finalStandings = standings,
            turnLog = (state.turnLog + summary).takeLast(60),
        )
    }

    fun calculateVpStandings(state: MarsMatchState): List<MarsVpBreakdown> {
        val awardVpByPlayer = mutableMapOf<String, Int>().withDefault { 0 }
        if (state.mode != MarsPlayMode.SOLO_14_GEN) {
            for (award in state.fundedAwards) {
                val scores = state.players.map { it.id to awardScoreForPlayer(state, it, award) }
                    .sortedByDescending { it.second }
                val topScore = scores.firstOrNull()?.second ?: continue
                val firstPlaceIds = scores.filter { it.second == topScore }.map { it.first }
                for (pid in firstPlaceIds) {
                    awardVpByPlayer[pid] = awardVpByPlayer.getValue(pid) + 5
                }
                // Official rule: in 3+ player games, if only 1 player took 1st, 2nd place gets 2 VP
                if (state.players.size >= 3 && firstPlaceIds.size == 1) {
                    val remaining = scores.filter { it.second < topScore }
                    val secondScore = remaining.firstOrNull()?.second
                    if (secondScore != null) {
                        for ((pid, sc) in remaining) {
                            if (sc == secondScore) {
                                awardVpByPlayer[pid] = awardVpByPlayer.getValue(pid) + 2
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
            val milestoneVp = state.claimedMilestones.values.count { it == p.id } * 5
            val awardVp = awardVpByPlayer.getValue(p.id)
            val greeneryVp = state.hexes.count { !it.isOffBoard && it.isGreeneryTile && it.ownerId == p.id }
            val cityVp = state.hexes
                .filter { !it.isOffBoard && it.isCityTile && it.ownerId == p.id }
                .sumOf { cityHex -> TharsisAtlas.countAdjacentGreeneries(cityHex, state.hexes) }

            val allPlayedCards = p.playedCardIds + p.playedEventIds
            val cardVp = allPlayedCards.sumOf { cid ->
                val spec = MarsCardCatalog.get(cid) ?: return@sumOf 0
                when (val f = spec.vpFormula) {
                    null -> 0
                    is MarsVpFormula.Fixed -> f.vp
                    is MarsVpFormula.PerCardResource -> ((p.cardResources[cid] ?: 0) / f.perResources) * f.vpEach
                    is MarsVpFormula.PerTag -> {
                        val tagCount = if (f.countAllPlayers) {
                            state.players.sumOf { countPlayerTags(it, f.tag) }
                        } else countPlayerTags(p, f.tag)
                        tagCount / f.perTags
                    }
                    is MarsVpFormula.PerCityOnMars -> {
                        val count = if (f.allPlayers) totalAllCities else totalCitiesOnMars
                        count / f.perCities
                    }
                    MarsVpFormula.CapitalOceans -> {
                        val capHex = state.hexes.firstOrNull { it.tileType == MarsTileType.CAPITAL && it.ownerId == p.id }
                        if (capHex != null) TharsisAtlas.countAdjacentOceans(capHex, state.hexes) else 0
                    }
                    MarsVpFormula.CommercialDistrictCities -> {
                        val cdHex = state.hexes.firstOrNull { it.tileType == MarsTileType.COMMERCIAL_DISTRICT && it.ownerId == p.id }
                        if (cdHex != null) TharsisAtlas.countAdjacentCities(cdHex, state.hexes) else 0
                    }
                    MarsVpFormula.SearchForLifeThreeVp -> if ((p.cardResources[cid] ?: 0) >= 1) 3 else 0
                }
            }

            val total = trVp + milestoneVp + awardVp + greeneryVp + cityVp + cardVp
            MarsVpBreakdown(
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
        }

        return raw
            .sortedWith(compareByDescending<MarsVpBreakdown> { it.totalVp }.thenByDescending { it.tieBreakerMc })
            .mapIndexed { idx, item -> item.copy(rank = idx + 1) }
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

        val owner = if (tileType == MarsTileType.OCEAN) null else playerId
        val updatedHex = targetHex.copy(tileType = tileType, ownerId = owner, landClaimedBy = null)
        val newHexes = state.hexes.toMutableList().also { it[hexIdx] = updatedHex }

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

            // 2. Adjacent Ocean +2 M€ rebate
            val adjOceans = TharsisAtlas.countAdjacentOceans(updatedHex, working.hexes)
            if (adjOceans > 0) {
                working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, adjOceans * 2)) }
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
                    // Arctic Algae triggers for ALL players who have it
                    for (p in working.players) {
                        val algaePlants = p.playedCardIds.sumOf { MarsCardCatalog.get(it)?.passive?.oceanGainPlants ?: 0 }
                        if (algaePlants > 0) {
                            working = updatePlayer(working, p.id) { it.copy(resources = it.resources.add(MarsResourceType.PLANTS, algaePlants)) }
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

        return working
    }

    private fun raiseTemperature(state: MarsMatchState, playerId: String, steps: Int): MarsMatchState {
        var working = state
        repeat(steps) {
            if (working.temperature >= MAX_TEMP) return@repeat
            val nextTemp = (working.temperature + 2).coerceAtMost(MAX_TEMP)
            working = working.copy(temperature = nextTemp)
            working = raisePlayerTr(working, playerId, 1)
            // Official Temperature Track Bonuses: -24°C (+1 Heat prod), -20°C (+1 Heat prod), 0°C (free Ocean)
            if (nextTemp == -24 || nextTemp == -20) {
                working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.HEAT, 1)) }
                working = working.copy(turnLog = (working.turnLog + "Temp bonus at ${nextTemp}°C: +1 Heat prod!").takeLast(60))
            } else if (nextTemp == 0 && working.oceansPlaced < MAX_OCEANS) {
                val valid = TharsisAtlas.validHexIdsForTile(MarsTileType.OCEAN, playerId, working.hexes)
                if (valid.isNotEmpty() && working.pendingPrompt == null) {
                    working = working.copy(
                        pendingPrompt = MarsPendingPrompt(
                            kind = MarsPromptKind.PLACE_OCEAN,
                            playerId = playerId,
                            tileType = MarsTileType.OCEAN,
                            validHexIds = valid,
                            titleEn = "0°C Thermal Bonus: Place a Free Ocean!",
                            titleFa = "پاداش دمای ۰ درجه: ۱ اقیانوس رایگان بسازید!",
                        ),
                    )
                }
            }
        }
        return working
    }

    private fun raiseOxygen(state: MarsMatchState, playerId: String, steps: Int): MarsMatchState {
        var working = state
        repeat(steps) {
            if (working.oxygen >= MAX_OXYGEN) return@repeat
            val nextO2 = (working.oxygen + 1).coerceAtMost(MAX_OXYGEN)
            working = working.copy(oxygen = nextO2)
            working = raisePlayerTr(working, playerId, 1)
            // Official Oxygen Track Bonus: 8% O2 grants +1 Temperature step!
            if (nextO2 == 8) {
                working = working.copy(turnLog = (working.turnLog + "8% O₂ Bonus: +1 Temperature step!").takeLast(60))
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

        val actor = working.playerById(actorId) ?: return working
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
            val amt = countPlayerTags(player, tag) * mult
            if (amt > 0) working = updatePlayer(working, playerId) { it.copy(resources = it.resources.add(MarsResourceType.MC, amt)) }
        }
        card.gainMcProdPerTag?.let { (tag, mult) ->
            val amt = countPlayerTags(player, tag) * mult
            if (amt > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, amt, minVal = -5)) }
        }
        if (card.gainMcProdPerAllCities) {
            val cities = working.hexes.count { !it.isOffBoard && it.isCityTile }
            if (cities > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, cities, minVal = -5)) }
        }
        if (card.gainEnergyProdPerPowerTag) {
            val tags = countPlayerTags(player, MarsTag.POWER)
            if (tags > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.ENERGY, tags)) }
        }
        if (card.gainPlantProdPerPlantTag) {
            val tags = countPlayerTags(player, MarsTag.PLANT)
            if (tags > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, tags)) }
        }
        return working
    }

    private fun applySpecialCardLogic(state: MarsMatchState, playerId: String, card: MarsCardSpec): MarsMatchState {
        var working = state
        val player = working.playerById(playerId) ?: return working
        when (card.specialKey) {
            "NITROGEN_RICH_ASTEROID" -> {
                val plantProdGain = if (countPlayerTags(player, MarsTag.PLANT) >= 3) 4 else 1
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
                val gain = countPlayerTags(player, MarsTag.MICROBE) / 2
                if (gain > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.PLANTS, gain)) }
            }
            "MC_PROD_PER_2_BUILDINGS" -> {
                val gain = countPlayerTags(player, MarsTag.BUILDING) / 2
                if (gain > 0) working = updatePlayer(working, playerId) { it.copy(production = it.production.add(MarsResourceType.MC, gain, minVal = -5)) }
            }
            "TR_PER_JOVIAN" -> {
                val jovians = countPlayerTags(player, MarsTag.JOVIAN)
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
        val targets = player.playedCardIds.filter { MarsCardCatalog.get(it)?.cardResourceType == type }
        if (targets.isEmpty()) return state
        val chosen = targets.first()
        return updatePlayer(state, playerId) { p ->
            p.copy(cardResources = p.cardResources + (chosen to ((p.cardResources[chosen] ?: 0) + count)))
        }
    }

    private fun triggerOpponentResourceRemoval(
        state: MarsMatchState,
        actorId: String,
        sourceCardId: String,
        resType: MarsResourceType,
        amount: Int,
    ): MarsMatchState {
        if (state.mode == MarsPlayMode.SOLO_14_GEN) return state // Optional/neutral in Solo
        val targets = state.players.filter { p ->
            p.id != actorId &&
                p.resources[resType] > 0 &&
                !(resType == MarsResourceType.PLANTS && hasProtectedHabitats(p))
        }
        if (targets.isEmpty()) return state
        if (targets.size == 1) {
            val victim = targets.first()
            return updatePlayer(state, victim.id) { it.copy(resources = it.resources.add(resType, -amount, minVal = 0)) }
        }
        // Multiple targets: if no higher-priority placement prompt is active, ask player; otherwise hit highest stockpile
        if (state.pendingPrompt == null) {
            return state.copy(
                pendingPrompt = MarsPendingPrompt(
                    kind = MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE,
                    playerId = actorId,
                    sourceCardId = sourceCardId,
                    targetResourceType = resType,
                    targetAmount = amount,
                    titleEn = "Remove up to $amount ${resType.name.lowercase()} from opponent",
                    titleFa = "حذف حداکثر $amount منبع از یک حریف",
                    optional = true,
                ),
            )
        }
        val topVictim = targets.maxBy { it.resources[resType] }
        return updatePlayer(state, topVictim.id) { it.copy(resources = it.resources.add(resType, -amount, minVal = 0)) }
    }

    private fun triggerOpponentProductionDecrease(
        state: MarsMatchState,
        actorId: String,
        sourceCardId: String,
        resType: MarsResourceType,
        amount: Int,
    ): MarsMatchState {
        if (state.mode == MarsPlayMode.SOLO_14_GEN) return state // Neutral opponent absorbs it in Solo
        val minVal = if (resType == MarsResourceType.MC) -5 else 0
        val targets = state.players.filter { p ->
            p.id != actorId && p.production[resType] - amount >= minVal
        }
        if (targets.isEmpty()) return state
        if (targets.size == 1) {
            val victim = targets.first()
            return updatePlayer(state, victim.id) { it.copy(production = it.production.add(resType, -amount, minVal = minVal)) }
        }
        if (state.pendingPrompt == null) {
            return state.copy(
                pendingPrompt = MarsPendingPrompt(
                    kind = MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION,
                    playerId = actorId,
                    sourceCardId = sourceCardId,
                    targetResourceType = resType,
                    targetAmount = amount,
                    titleEn = "Reduce an opponent's ${resType.name.lowercase()} production by $amount",
                    titleFa = "کاهش $amount تولید از یک حریف",
                ),
            )
        }
        val topVictim = targets.maxBy { it.production[resType] }
        return updatePlayer(state, topVictim.id) { it.copy(production = it.production.add(resType, -amount, minVal = minVal)) }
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

    private fun updatePlayer(
        state: MarsMatchState,
        playerId: String,
        transform: (MarsPlayerState) -> MarsPlayerState,
    ): MarsMatchState = state.copy(
        players = state.players.map { if (it.id == playerId) transform(it) else it },
    )
}
