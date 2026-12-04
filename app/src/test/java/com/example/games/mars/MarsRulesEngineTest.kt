package com.example.games.mars

import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsAward
import com.example.games.mars.model.MarsMatchState
import com.example.games.mars.model.MarsMilestone
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.model.MarsStandardProject
import com.example.games.mars.model.MarsTileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarsRulesEngineTest {

    @Test
    fun cardCatalogContainsExact208UniqueProjectCardsAnd12Corporations() {
        val allCards = MarsCardCatalog.allCards
        assertEquals("Expected 208 official Base + Corporate Era cards", 208, allCards.size)
        assertEquals("Card IDs must be unique", 208, allCards.map { it.id }.distinct().size)

        val baseCards = MarsCardCatalog.deckForRuleset(corporateEra = false)
        val corpEraCards = allCards.filter { it.corporateEra }
        assertEquals("Expected 137 non-Corporate-Era base cards", 137, baseCards.size)
        assertEquals("Expected 71 Corporate Era cards", 71, corpEraCards.size)
        assertEquals(208, baseCards.size + corpEraCards.size)

        val playableCorpEra = MarsCorpCatalog.playableCorps(corporateEra = true)
        val playableBase = MarsCorpCatalog.playableCorps(corporateEra = false)
        assertEquals("Expected 12 playable official corporations with Corporate Era", 12, playableCorpEra.size)
        assertEquals("Expected 10 playable official corporations in Standard base game", 10, playableBase.size)
        assertNotNull(MarsCorpCatalog.get(MarsCorpCatalog.BEGINNER))
    }

    @Test
    fun tharsisAtlasHasExact61Hexes12OceansNoctisVolcanicsAndSymmetricNeighbors() {
        val hexes = TharsisAtlas.createInitialHexes()
        val onPlanet = hexes.filter { !it.isOffBoard }
        val offBoard = hexes.filter { it.isOffBoard }

        assertEquals("Tharsis surface must have exactly 61 hexes (5-6-7-8-9-8-7-6-5)", 61, onPlanet.size)
        assertEquals("Expected 2 off-board orbital city spaces (Phobos + Ganymede)", 2, offBoard.size)

        val rowCounts = (0..8).map { row -> onPlanet.count { it.row == row } }
        assertEquals(listOf(5, 6, 7, 8, 9, 8, 7, 6, 5), rowCounts)

        assertEquals("Tharsis must have exactly 12 ocean-reserved spaces", 12, onPlanet.count { it.isOceanReserved })
        assertEquals("Tharsis must have exactly 1 Noctis City space", 1, onPlanet.count { it.isNoctisReserved })
        assertNotNull(hexes.firstOrNull { it.id == TharsisAtlas.NOCTIS_HEX_ID && it.isNoctisReserved })
        assertEquals("Tharsis must have exactly 4 volcanic landmarks", 4, onPlanet.count { it.isVolcanic })

        // Verify axial neighbor symmetry across all 61 surface hexes
        for (h in onPlanet) {
            val neighbors = TharsisAtlas.neighborsOf(h, hexes)
            assertTrue("Each surface hex must have 3..6 neighbors", neighbors.size in 3..6)
            for (n in neighbors) {
                val back = TharsisAtlas.neighborsOf(n, hexes)
                assertTrue("Neighbor link ${h.id} <-> ${n.id} must be symmetric", back.any { it.id == h.id })
            }
        }
    }

    @Test
    fun solo14GenerationSetupPlaces2NeutralCitiesAnd2NeutralGreeneriesAtTr14() {
        val state = MarsRulesEngine.createMatch(
            matchId = "solo_test",
            mode = MarsPlayMode.SOLO_14_GEN,
            seats = listOf(MarsSeatConfig(id = "p1", name = "Commander", isBot = false)),
            corporateEra = true,
            draftEnabled = false,
            seed = 42L,
        )

        assertEquals(MarsPlayMode.SOLO_14_GEN, state.mode)
        assertEquals(1, state.players.size)
        assertEquals(14, state.players.first().tr)
        assertEquals(14, state.maxSoloGenerations)
        assertEquals(-30, state.temperature)
        assertEquals(0, state.oxygen)
        assertEquals(0, state.oceansPlaced)

        val neutralCities = state.hexes.filter { it.ownerId == "neutral" && it.tileType == MarsTileType.CITY }
        val neutralGreeneries = state.hexes.filter { it.ownerId == "neutral" && it.tileType == MarsTileType.GREENERY }
        assertEquals("Solo starts with 2 neutral cities", 2, neutralCities.size)
        assertEquals("Solo starts with 2 neutral greeneries", 2, neutralGreeneries.size)
    }

    @Test
    fun corporationAbilitiesApplyAuthenticDiscountsAndValues() {
        val basePlayer = MarsRulesEngine.createMatch(
            matchId = "corp_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "p1", name = "A"),
                MarsSeatConfig(id = "p2", name = "B"),
            ),
            seed = 7L,
        ).players.first()

        // Ecoline: 7 plants per greenery instead of 8
        assertEquals(7, MarsRulesEngine.plantCostForGreenery(basePlayer.copy(corporationId = MarsCorpCatalog.ECOLINE)))
        assertEquals(8, MarsRulesEngine.plantCostForGreenery(basePlayer.copy(corporationId = MarsCorpCatalog.CREDICOR)))

        // Phobolog: Titanium worth 4 M€ instead of 3 M€
        assertEquals(4, MarsRulesEngine.titaniumValue(basePlayer.copy(corporationId = MarsCorpCatalog.PHOBOLOG)))
        assertEquals(3, MarsRulesEngine.titaniumValue(basePlayer.copy(corporationId = MarsCorpCatalog.CREDICOR)))

        // Helion: Heat counts toward buying power
        val helion = basePlayer.copy(
            corporationId = MarsCorpCatalog.HELION,
            resources = MarsResourceBundle(mc = 10, heat = 7),
        )
        assertEquals(17, MarsRulesEngine.maxBuyingPower(helion, allowSteel = false, allowTitanium = false))

        // Thorgate: Power Plant standard project costs 8 M€ instead of 11 M€
        assertEquals(
            8,
            MarsRulesEngine.effectiveStandardProjectCost(
                basePlayer.copy(corporationId = MarsCorpCatalog.THORGATE),
                MarsStandardProject.POWER_PLANT,
            )
        )
        assertEquals(
            11,
            MarsRulesEngine.effectiveStandardProjectCost(
                basePlayer.copy(corporationId = MarsCorpCatalog.CREDICOR),
                MarsStandardProject.POWER_PLANT,
            )
        )

        // Inventrix: ±2 global parameter requirement tolerance
        assertEquals(2, MarsRulesEngine.globalRequirementTolerance(basePlayer.copy(corporationId = MarsCorpCatalog.INVENTRIX)))
    }

    @Test
    fun milestonesAndAwardsRespectLimitsAndRules() {
        var state = MarsRulesEngine.createMatch(
            matchId = "ms_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "p1", name = "Alice"),
                MarsSeatConfig(id = "p2", name = "Bob"),
            ),
            seed = 99L,
        )
        // Confirm corps for both players
        state = confirmAllBotsOrPlayers(state)
        assertEquals(MarsPhase.MARS_ACTION, state.phase)

        // Boost p1 to TR 35 and 30 M€ -> can claim TERRAFORMER
        val boosted = state.copy(
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(tr = 35, resources = p.resources.copy(mc = 30)) else p
            }
        )
        assertTrue(MarsRulesEngine.canClaimMilestone(boosted, boosted.players[0], MarsMilestone.TERRAFORMER))

        val claimed = MarsRulesEngine.applyAction(
            boosted,
            MarsPlayerAction(kind = MarsActionKind.CLAIM_MILESTONE, playerId = "p1", milestone = MarsMilestone.TERRAFORMER)
        ).getOrThrow()
        assertEquals("p1", claimed.claimedMilestones[MarsMilestone.TERRAFORMER])
        assertEquals(22, claimed.players[0].resources.mc)

        // Fund first Award (8 M€), next award costs 14 M€
        val funded = MarsRulesEngine.applyAction(
            claimed,
            MarsPlayerAction(kind = MarsActionKind.FUND_AWARD, playerId = "p1", award = MarsAward.LANDLORD)
        ).getOrThrow()
        assertTrue(MarsAward.LANDLORD in funded.fundedAwards)
        assertEquals(14, MarsRulesEngine.nextAwardCost(funded))
    }

    @Test
    fun heatConversionTriggersGlobalTemperatureBonusesIncludingFreeOceanAtZeroC() {
        var state = MarsRulesEngine.createMatch(
            matchId = "temp_bonus_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "p1", name = "Alice"),
                MarsSeatConfig(id = "p2", name = "Bob"),
            ),
            seed = 123L,
        )
        state = confirmAllBotsOrPlayers(state)

        // Put temperature at -26°C -> raising to -24°C grants +1 Heat Production
        val nearMinus24 = state.copy(
            temperature = -26,
            players = state.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(resources = p.resources.copy(heat = 16), production = p.production.copy(heat = 0)) else p
            }
        )
        val atMinus24 = MarsRulesEngine.applyAction(
            nearMinus24,
            MarsPlayerAction(kind = MarsActionKind.CONVERT_HEAT_TO_TEMP, playerId = "p1")
        ).getOrThrow()
        assertEquals(-24, atMinus24.temperature)
        assertEquals(1, atMinus24.players[0].production.heat)

        // Put temperature at -2°C -> raising to 0°C creates a free ocean placement prompt
        val nearZero = atMinus24.copy(
            temperature = -2,
            activePlayerIndex = 0,
            players = atMinus24.players.mapIndexed { idx, p ->
                if (idx == 0) p.copy(resources = p.resources.copy(heat = 16), actionsTakenThisTurn = 0) else p
            }
        )
        val atZero = MarsRulesEngine.applyAction(
            nearZero,
            MarsPlayerAction(kind = MarsActionKind.CONVERT_HEAT_TO_TEMP, playerId = "p1")
        ).getOrThrow()
        assertEquals(0, atZero.temperature)
        assertNotNull("Reaching 0°C must prompt for a free ocean tile", atZero.pendingPrompt)
    }

    @Test
    fun fullBotVsBotMultiplayerMatchSimulatesCleanlyToGameOverWithValidStandings() {
        var state = MarsRulesEngine.createMatch(
            matchId = "sim_3p_draft",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig(id = "bot_1", name = "Ares AI", isBot = true),
                MarsSeatConfig(id = "bot_2", name = "Helios AI", isBot = true),
                MarsSeatConfig(id = "bot_3", name = "Tharsis AI", isBot = true),
            ),
            corporateEra = true,
            draftEnabled = true,
            seed = 202501L,
        )

        var steps = 0
        val maxSteps = 5000
        while (state.phase != MarsPhase.MARS_GAME_OVER && steps < maxSteps) {
            val prompt = state.pendingPrompt
            val actorId = when {
                prompt != null -> prompt.playerId
                state.phase == MarsPhase.MARS_CORP_SELECT -> state.players.first { !it.setupConfirmed }.id
                state.phase == MarsPhase.MARS_RESEARCH_DRAFT -> state.players.first { it.draftSubmittedPickId == null }.id
                state.phase == MarsPhase.MARS_RESEARCH_BUY -> state.players.first { !it.researchConfirmed }.id
                state.phase == MarsPhase.MARS_FINAL_GREENERY -> state.players.first { !it.finalGreeneryDone }.id
                else -> state.activePlayer!!.id
            }
            val action = MarsBotAi.chooseNextAction(state, actorId)
            assertNotNull("Bot $actorId must produce a valid action in phase ${state.phase}", action)
            val result = MarsRulesEngine.applyAction(state, action!!)
            assertTrue("Action ${action.kind} failed at step $steps: ${result.exceptionOrNull()?.message}", result.isSuccess)
            state = result.getOrThrow()
            steps++
        }

        assertEquals("Bot simulation must reach MARS_GAME_OVER cleanly", MarsPhase.MARS_GAME_OVER, state.phase)
        assertTrue("Global parameters must be maxed at multiplayer game over", state.isTerraformingComplete)
        assertEquals(3, state.finalStandings.size)
        assertEquals(listOf(1, 2, 3), state.finalStandings.map { it.rank })
        assertTrue("Winner must have positive total VP", state.finalStandings.first().totalVp >= 20)
        assertFalse("Turn log should record match history", state.turnLog.isEmpty())
    }

    private fun confirmAllBotsOrPlayers(initial: MarsMatchState): MarsMatchState {
        var state = initial
        for (p in state.players) {
            state = MarsRulesEngine.applyAction(
                state,
                MarsPlayerAction(
                    kind = MarsActionKind.CONFIRM_CORP_AND_CARDS,
                    playerId = p.id,
                    corporationId = MarsCorpCatalog.BEGINNER,
                    cardIds = p.offeredCardIds,
                )
            ).getOrThrow()
        }
        return state
    }
}
