package com.example.games.mars.engine

import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCardSpec
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.data.MarsVpFormula
import com.example.games.mars.model.HexBonus
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsHexSpace
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTileType

typealias MarsSmartBotEngine = MarsBotAi

/**
 * Strategic AI opponent for Terraforming Mars.
 * Evaluates corporation synergy, card ROI, draft picks, optimal Tharsis hex positioning,
 * Milestone/Award races, plant/heat conversion timing, and endgame VP maximization.
 */
object MarsBotAi {

    fun chooseNextAction(state: MarsMatchState, botId: String): MarsPlayerAction? {
        val bot = state.playerById(botId) ?: return null

        // 1. Resolve any pending prompt assigned to this bot
        val prompt = state.pendingPrompt
        if (prompt != null && prompt.playerId == botId) {
            return resolvePromptForBot(state, bot, prompt)
        }

        return when (state.phase) {
            MarsPhase.MARS_CORP_SELECT -> chooseStartingCorpAndCards(bot)
            MarsPhase.MARS_PRELUDE -> choosePreludeToPlay(state, bot)
            MarsPhase.MARS_RESEARCH_DRAFT -> chooseDraftCard(state, bot)
            MarsPhase.MARS_RESEARCH_BUY -> chooseResearchBuy(state, bot)
            MarsPhase.MARS_ACTION -> chooseActionPhaseMove(state, bot)
            MarsPhase.MARS_FINAL_GREENERY -> chooseFinalGreeneryMove(state, bot)
            else -> null
        }
    }

    private fun chooseStartingCorpAndCards(bot: MarsPlayerState): MarsPlayerAction {
        val nonBeginner = bot.offeredCorpIds.filter { it != MarsCorpCatalog.BEGINNER }
        val chosenCorpId = nonBeginner.maxByOrNull { cid ->
            val corp = MarsCorpCatalog.get(cid)
            corp.startingMc +
                corp.startingResources.steel * 2 +
                corp.startingResources.titanium * 3 +
                corp.startingResources.plants * 2 +
                corp.startingProduction.mc * 5 +
                corp.startingProduction.plants * 6 +
                corp.startingProduction.titanium * 7 +
                corp.startingProduction.heat * 4
        } ?: MarsCorpCatalog.BEGINNER

        val corp = MarsCorpCatalog.get(chosenCorpId)
        val chosenPreludes = if (bot.offeredPreludeIds.isNotEmpty()) {
            bot.offeredPreludeIds
                .mapNotNull { MarsCardCatalog.get(it) }
                .sortedByDescending { scoreCardValue(it, generation = 1, corpId = chosenCorpId) - it.cost * 0.9 }
                .take(minOf(2, bot.offeredPreludeIds.size))
                .map { it.id }
        } else emptyList()
        val preludeCost = chosenPreludes.sumOf { MarsCardCatalog.get(it)?.cost ?: 0 }
        val maxKeep = if (bot.offeredPreludeIds.isNotEmpty()) {
            ((corp.startingMc - preludeCost - 10) / 3).coerceIn(1, 6)
        } else {
            ((corp.startingMc - 14) / 3).coerceIn(2, 6)
        }
        val rankedCards = bot.offeredCardIds
            .mapNotNull { MarsCardCatalog.get(it) }
            .sortedByDescending { scoreCardValue(it, generation = 1, corpId = chosenCorpId) }
            .take(maxKeep)
            .map { it.id }

        return MarsPlayerAction(
            kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
            playerId = bot.id,
            corporationId = chosenCorpId,
            cardIds = rankedCards,
            preludeIds = chosenPreludes,
        )
    }

    private fun choosePreludeToPlay(state: MarsMatchState, bot: MarsPlayerState): MarsPlayerAction? {
        if (bot.pendingPreludeIds.isEmpty()) return null
        val sorted = bot.pendingPreludeIds.sortedBy { pid ->
            val sp = MarsCardCatalog.get(pid)
            when {
                sp?.specialKey == "PRELUDE_ECOLOGY_EXPERTS" || sp?.specialKey == "PRELUDE_ECCENTRIC_SPONSOR" -> 2
                (sp?.cost ?: 0) > 0 -> 1
                else -> 0
            }
        }
        return MarsPlayerAction(
            kind = MarsActionKind.PLAY_PRELUDE_CARD,
            playerId = bot.id,
            cardId = sorted.first(),
        )
    }

    private fun chooseDraftCard(state: MarsMatchState, bot: MarsPlayerState): MarsPlayerAction? {
        if (bot.draftSubmittedPickId != null || bot.draftPackIds.isEmpty()) return null
        val best = bot.draftPackIds
            .mapNotNull { MarsCardCatalog.get(it) }
            .maxByOrNull { scoreCardValue(it, state.generation, bot.corporationId) }
            ?.id ?: bot.draftPackIds.first()
        return MarsPlayerAction(kind = MarsActionKind.PICK_DRAFT_CARD, playerId = bot.id, cardId = best)
    }

    private fun chooseResearchBuy(state: MarsMatchState, bot: MarsPlayerState): MarsPlayerAction {
        val maxAffordable = (MarsRulesEngine.maxBuyingPower(bot, false, false) / 3).coerceAtMost(bot.offeredCardIds.size)
        val scored = bot.offeredCardIds
            .mapNotNull { MarsCardCatalog.get(it) }
            .sortedByDescending { scoreCardValue(it, state.generation, bot.corporationId) }
        val chosen = scored
            .filter { scoreCardValue(it, state.generation, bot.corporationId) >= 12 }
            .take(minOf(maxAffordable, 3))
            .map { it.id }
        return MarsPlayerAction(kind = MarsActionKind.CONFIRM_RESEARCH_BUY, playerId = bot.id, cardIds = chosen)
    }

    private fun chooseActionPhaseMove(state: MarsMatchState, bot: MarsPlayerState): MarsPlayerAction {
        // 1. Claim an eligible Milestone immediately (5 VP for 8 M€ is best ROI in game!)
        for (ms in MarsMilestone.entries) {
            if (MarsRulesEngine.canClaimMilestone(state, bot, ms)) {
                return MarsPlayerAction(kind = MarsActionKind.CLAIM_MILESTONE, playerId = bot.id, milestone = ms)
            }
        }

        // 2. Convert Plants into Greenery ASAP to protect from asteroids
        if (bot.resources.plants >= MarsRulesEngine.plantCostForGreenery(bot) &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, bot.id, state.hexes).isNotEmpty()
        ) {
            return MarsPlayerAction(kind = MarsActionKind.CONVERT_PLANTS_TO_GREENERY, playerId = bot.id)
        }

        // 3. Convert Heat into Temperature if not maxed
        if (bot.resources.heat >= 8 && state.temperature < MarsRulesEngine.MAX_TEMP) {
            return MarsPlayerAction(kind = MarsActionKind.CONVERT_HEAT_TO_TEMP, playerId = bot.id)
        }

        // 4. Activate high-value Blue Card actions, UNMI, Robinson, Factorum & Viron
        if (MarsRulesEngine.canActivateCardAction(state, bot, MarsCorpCatalog.UNMI)) {
            return MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = bot.id, cardId = MarsCorpCatalog.UNMI)
        }
        if (MarsRulesEngine.canActivateCardAction(state, bot, MarsCorpCatalog.ROBINSON_INDUSTRIES)) {
            return MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = bot.id, cardId = MarsCorpCatalog.ROBINSON_INDUSTRIES)
        }
        if (MarsRulesEngine.canActivateCardAction(state, bot, MarsCorpCatalog.FACTORUM)) {
            return MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = bot.id, cardId = MarsCorpCatalog.FACTORUM)
        }
        val readyBlueAction = bot.playedCardIds.firstOrNull { cid ->
            MarsRulesEngine.canActivateCardAction(state, bot, cid)
        }
        if (readyBlueAction != null) {
            return MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = bot.id, cardId = readyBlueAction)
        }
        if (MarsRulesEngine.canActivateCardAction(state, bot, MarsCorpCatalog.VIRON)) {
            return MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = bot.id, cardId = MarsCorpCatalog.VIRON)
        }

        // 5. Play best playable project card in hand
        val bestCard = bot.handCardIds
            .mapNotNull { MarsCardCatalog.get(it) }
            .map { spec -> spec to MarsRulesEngine.evaluateCardPlayability(state, bot, spec) }
            .filter { (_, p) -> p.canPlay }
            .maxByOrNull { (spec, p) -> scoreCardValue(spec, state.generation, bot.corporationId) - p.effectiveCost * 0.45 }

        if (bestCard != null) {
            val (spec, playability) = bestCard
            return MarsPlayerAction(
                kind = MarsActionKind.PLAY_PROJECT_CARD,
                playerId = bot.id,
                cardId = spec.id,
                payment = playability.suggestedPayment,
            )
        }

        // 6. Fund an Award if bot is solidly leading it in mid/late game
        if (state.generation >= 5) {
            val leadAward = MarsAward.entries.firstOrNull { aw ->
                MarsRulesEngine.canFundAward(state, bot, aw) && isBotLeadingAward(state, bot, aw)
            }
            if (leadAward != null) {
                return MarsPlayerAction(kind = MarsActionKind.FUND_AWARD, playerId = bot.id, award = leadAward)
            }
        }

        // 7. Use Standard Projects when flush with M€
        val cash = MarsRulesEngine.maxBuyingPower(bot, false, false)
        if (cash >= 25 && state.generation >= 4 &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.CITY, bot.id, state.hexes).isNotEmpty()
        ) {
            return MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = bot.id, standardProject = MarsStandardProject.CITY)
        }
        if (cash >= 23 && TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, bot.id, state.hexes).isNotEmpty()) {
            return MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = bot.id, standardProject = MarsStandardProject.GREENERY)
        }
        if (cash >= 18 && state.oceansPlaced < MarsRulesEngine.MAX_OCEANS) {
            return MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = bot.id, standardProject = MarsStandardProject.AQUIFER)
        }
        if (cash >= 14 && state.temperature < MarsRulesEngine.MAX_TEMP && state.generation >= 7) {
            return MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = bot.id, standardProject = MarsStandardProject.ASTEROID)
        }

        // 8. End turn if already took 1 action, otherwise Pass Generation
        return if (bot.actionsTakenThisTurn >= 1) {
            MarsPlayerAction(kind = MarsActionKind.END_TURN, playerId = bot.id)
        } else {
            MarsPlayerAction(kind = MarsActionKind.PASS_GENERATION, playerId = bot.id)
        }
    }

    private fun chooseFinalGreeneryMove(state: MarsMatchState, bot: MarsPlayerState): MarsPlayerAction {
        return if (bot.resources.plants >= MarsRulesEngine.plantCostForGreenery(bot) &&
            TharsisAtlas.validHexIdsForTile(MarsTileType.GREENERY, bot.id, state.hexes).isNotEmpty()
        ) {
            MarsPlayerAction(kind = MarsActionKind.CONVERT_PLANTS_TO_GREENERY, playerId = bot.id)
        } else {
            MarsPlayerAction(kind = MarsActionKind.FINISH_FINAL_GREENERY, playerId = bot.id)
        }
    }

    private fun resolvePromptForBot(
        state: MarsMatchState,
        bot: MarsPlayerState,
        prompt: com.example.games.mars.model.MarsPendingPrompt,
    ): MarsPlayerAction {
        return when (prompt.kind) {
            MarsPromptKind.PLACE_TILE, MarsPromptKind.PLACE_OCEAN, MarsPromptKind.LAND_CLAIM -> {
                val bestHex = prompt.validHexIds
                    .mapNotNull { state.hexById(it) }
                    .maxByOrNull { scoreHexPlacement(state, bot, it, prompt.tileType) }
                    ?.id ?: prompt.validHexIds.first()
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_HEX_PROMPT, playerId = bot.id, hexId = bestHex)
            }
            MarsPromptKind.CHOOSE_TARGET_PLAYER_RESOURCE -> {
                val res = prompt.targetResourceType ?: MarsResourceType.PLANTS
                val victim = state.players.filter { it.id != bot.id }.maxByOrNull { it.resources[res] }
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_TARGET_PLAYER_PROMPT, playerId = bot.id, targetPlayerId = victim?.id ?: "neutral")
            }
            MarsPromptKind.CHOOSE_TARGET_PLAYER_PRODUCTION -> {
                val res = prompt.targetResourceType ?: MarsResourceType.MC
                val victim = state.players.filter { it.id != bot.id }.maxByOrNull { it.production[res] }
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_TARGET_PLAYER_PROMPT, playerId = bot.id, targetPlayerId = victim?.id ?: "neutral")
            }
            MarsPromptKind.COPY_BUILDING_PRODUCTION, MarsPromptKind.CHOOSE_CARD_FOR_RESOURCE, MarsPromptKind.SELECT_CARD_TO_DISCARD_FOR_DRAW -> {
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = bot.id, cardId = prompt.candidateCardIds.first())
            }
            MarsPromptKind.SELL_PATENTS -> {
                MarsPlayerAction(kind = MarsActionKind.SKIP_OPTIONAL_PROMPT, playerId = bot.id)
            }
            MarsPromptKind.ELECTRO_CATAPULT_SELL -> {
                val choice = if (bot.resources.steel >= 1) MarsResourceType.STEEL else MarsResourceType.PLANTS
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_ELECTRO_CATAPULT, playerId = bot.id, resourceChoice = choice)
            }
            MarsPromptKind.PLAY_CARD_FROM_PRELUDE, MarsPromptKind.CHOOSE_VALLEY_TRUST_PRELUDE -> {
                val bestCard = prompt.candidateCardIds
                    .mapNotNull { MarsCardCatalog.get(it) }
                    .maxByOrNull { scoreCardValue(it, state.generation, bot.corporationId) - it.cost * 0.35 }
                    ?.id ?: prompt.candidateCardIds.firstOrNull()
                if (bestCard != null) {
                    MarsPlayerAction(kind = MarsActionKind.RESOLVE_CARD_PROMPT, playerId = bot.id, cardId = bestCard)
                } else {
                    MarsPlayerAction(kind = MarsActionKind.SKIP_OPTIONAL_PROMPT, playerId = bot.id)
                }
            }
            MarsPromptKind.CHOOSE_FREE_AWARD -> {
                val unfunded = MarsAward.entries.filter { it !in state.fundedAwards }
                val bestAward = unfunded.maxByOrNull { MarsRulesEngine.awardScoreForPlayer(state, bot, it) }
                    ?: MarsAward.LANDLORD
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_AWARD_PROMPT, playerId = bot.id, award = bestAward)
            }
            MarsPromptKind.CHOOSE_ROBINSON_PRODUCTION -> {
                val lowest = MarsRulesEngine.lowestProductionTracks(bot)
                val priority = listOf(
                    MarsResourceType.TITANIUM,
                    MarsResourceType.PLANTS,
                    MarsResourceType.STEEL,
                    MarsResourceType.MC,
                    MarsResourceType.ENERGY,
                    MarsResourceType.HEAT,
                )
                val pick = priority.firstOrNull { it in lowest } ?: lowest.firstOrNull() ?: MarsResourceType.MC
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_PRODUCTION_PROMPT, playerId = bot.id, resourceChoice = pick)
            }
            MarsPromptKind.CHOOSE_OPTION -> {
                val preferred = listOf(
                    "RECYCLON_SPEND_2_PLANT_PROD",
                    "LUNAR_MC",
                    "FACTORUM_ENERGY_PROD",
                    "COMET_PLACE_OCEAN",
                    "IMPACTOR_RAISE_TEMP",
                    "BIOPRINT_ANIMAL",
                    "HEAT_TO_MC",
                ).firstOrNull { it in prompt.candidateCardIds } ?: prompt.candidateCardIds.first()
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_OPTION_PROMPT, playerId = bot.id, cardId = preferred)
            }
            MarsPromptKind.CHOOSE_KEEP_CARDS -> {
                val chosen = prompt.candidateCardIds
                    .sortedByDescending { cid ->
                        MarsCardCatalog.get(cid)?.let { scoreCardValue(it, state.generation, bot.corporationId) - it.cost * 0.35 } ?: 0.0
                    }
                    .take(prompt.remainingCount.coerceAtMost(prompt.candidateCardIds.size))
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_KEEP_CARDS_PROMPT, playerId = bot.id, cardIds = chosen)
            }
            MarsPromptKind.CHOOSE_REFRESH_ACTION_CARD -> {
                MarsPlayerAction(kind = MarsActionKind.RESOLVE_REFRESH_ACTION_PROMPT, playerId = bot.id, cardId = prompt.candidateCardIds.first())
            }
        }
    }

    private fun scoreCardValue(card: MarsCardSpec, generation: Int, corpId: String): Double {
        val lateFactor = (generation / 10.0).coerceIn(0.1, 1.2)
        val prodWeight = (1.35 - lateFactor * 0.85).coerceAtLeast(0.35)
        var score = 0.0
        val p = card.productionDelta
        score += (p.mc * 3.5 + p.steel * 5.0 + p.titanium * 7.5 + p.plants * 6.5 + p.energy * 4.5 + p.heat * 3.2) * prodWeight
        val r = card.resourceDelta
        score += r.mc * 0.9 + r.steel * 1.8 + r.titanium * 2.8 + r.plants * 2.2 + r.heat * 0.9
        score += (card.trDelta + card.tempSteps + card.oxygenSteps + card.oceanCount) * 8.5
        score += card.drawCards * 5.0
        if (card.placeTile != null) score += 9.0
        if (card.passive != null) score += 11.0 * prodWeight
        if (card.action != null) score += 9.5 * prodWeight
        when (val f = card.vpFormula) {
            is MarsVpFormula.Fixed -> score += f.vp * (4.0 + lateFactor * 5.0)
            null -> Unit
            else -> score += 8.0 + lateFactor * 8.0
        }
        if (corpId == MarsCorpCatalog.CREDICOR && card.cost >= 20) score += 4.0
        return score
    }

    private fun scoreHexPlacement(
        state: MarsMatchState,
        bot: MarsPlayerState,
        hex: MarsHexSpace,
        tileType: MarsTileType?,
    ): Double {
        var score = TharsisAtlas.countAdjacentOceans(hex, state.hexes) * 2.5
        for (b in hex.bonuses) {
            score += when (b) {
                HexBonus.CARD -> 4.0
                HexBonus.TITANIUM -> if (bot.corporationId == MarsCorpCatalog.MINING_GUILD) 9.0 else 3.5
                HexBonus.STEEL -> if (bot.corporationId == MarsCorpCatalog.MINING_GUILD) 8.0 else 2.2
                HexBonus.PLANT -> 2.4
            }
        }
        val neighbors = TharsisAtlas.neighborsOf(hex, state.hexes)
        when (tileType) {
            MarsTileType.CITY, MarsTileType.CAPITAL -> {
                score += neighbors.count { it.isGreeneryTile } * 6.0
                if (tileType == MarsTileType.CAPITAL) {
                    score += neighbors.count { it.isOceanTile } * 5.0
                }
            }
            MarsTileType.GREENERY -> {
                score += neighbors.count { it.isCityTile && it.ownerId == bot.id } * 7.0
                score -= neighbors.count { it.isCityTile && it.ownerId != bot.id } * 3.0
            }
            MarsTileType.COMMERCIAL_DISTRICT -> {
                score += neighbors.count { it.isCityTile } * 5.5
            }
            else -> Unit
        }
        return score
    }

    private fun isBotLeadingAward(state: MarsMatchState, bot: MarsPlayerState, award: MarsAward): Boolean {
        val myScore = MarsRulesEngine.awardScoreForPlayer(state, bot, award)
        val bestOpponent = state.players
            .filter { it.id != bot.id }
            .maxOfOrNull { MarsRulesEngine.awardScoreForPlayer(state, it, award) } ?: 0
        return myScore >= bestOpponent + 2 && myScore > 0
    }
}
