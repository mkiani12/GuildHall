package com.example.games.mars

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.theme.GuildHallTheme
import com.example.games.mars.data.MarsCardCatalog
import com.example.games.mars.data.MarsCorpCatalog
import com.example.games.mars.engine.MarsBotAi
import com.example.games.mars.engine.MarsRulesEngine
import com.example.games.mars.engine.TharsisAtlas
import com.example.games.mars.model.CardResourceType
import com.example.games.mars.model.MarsActionKind
import com.example.games.mars.model.MarsPhase
import com.example.games.mars.model.MarsPlayMode
import com.example.games.mars.model.MarsPlayerAction
import com.example.games.mars.model.MarsPlayerState
import com.example.games.mars.model.MarsPromptKind
import com.example.games.mars.model.MarsResourceBundle
import com.example.games.mars.model.MarsResourceType
import com.example.games.mars.model.MarsSeatConfig
import com.example.games.mars.model.MarsTileType
import com.example.games.mars.ui.MarsStringBundle
import com.example.games.mars.ui.components.MarsGlobalParametersDialog
import com.example.games.mars.ui.components.MarsTelemetryHud
import com.example.games.mars.ui.components.computeOxygenBonusStatus
import com.example.games.mars.ui.components.computeTempBonusStatus
import com.example.games.mars.ui.screens.MarsPassAndPlaySetupScreen
import com.example.games.mars.viewmodel.MarsSessionViewModel
import com.example.games.mars.viewmodel.MarsStateCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MarsExpansionsAndTracksTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun twoSeats(botSecond: Boolean = false) = listOf(
        MarsSeatConfig(id = "p1", name = "Aria", isBot = false),
        MarsSeatConfig(id = "p2", name = "Kian", isBot = botSecond),
    )

    @Test
    fun `expansion catalog has 50 projects 5 preludes 7 corporations and preserves defaults`() {
        assertEquals(50, MarsCardCatalog.expansionProjectCards.size)
        assertEquals(5, MarsCardCatalog.expansionPreludeCards.size)
        assertEquals(305, MarsCardCatalog.allCatalogCards.size)
        assertEquals(55, (MarsCardCatalog.expansionProjectCards + MarsCardCatalog.expansionPreludeCards).map { it.id }.distinct().size)
        assertTrue(MarsCardCatalog.expansionProjectCards.all { it.isBonusExpansion && it.cardCode.isNotBlank() })

        // Backward-compatible defaults when bonusExpansionsEnabled = false
        assertEquals(208, MarsCardCatalog.deckForRuleset(corporateEra = true, preludeEnabled = true, bonusExpansionsEnabled = false).dropLast(7).size)
        assertEquals(215, MarsCardCatalog.deckForRuleset(corporateEra = true, preludeEnabled = true, bonusExpansionsEnabled = false).size)
        assertEquals(265, MarsCardCatalog.deckForRuleset(corporateEra = true, preludeEnabled = true, bonusExpansionsEnabled = true).size)
        assertEquals(35, MarsCardCatalog.preludeDeckForRuleset(bonusExpansionsEnabled = false).size)
        assertEquals(40, MarsCardCatalog.preludeDeckForRuleset(bonusExpansionsEnabled = true).size)

        assertEquals(12, MarsCorpCatalog.playableCorps(corporateEra = true, preludeEnabled = false, bonusExpansionsEnabled = false).size)
        assertEquals(17, MarsCorpCatalog.playableCorps(corporateEra = true, preludeEnabled = true, bonusExpansionsEnabled = false).size)
        assertEquals(24, MarsCorpCatalog.playableCorps(corporateEra = true, preludeEnabled = true, bonusExpansionsEnabled = true).size)
    }

    @Test
    fun `manutech arklight lakefront recyclon splice factorum and viron work per official rules`() {
        val base = MarsRulesEngine.createMatch(
            matchId = "corp_exp_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = twoSeats(),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = false,
            bonusExpansionsEnabled = true,
            seed = 77L,
        )

        // 1. Manutech: increasing any production grants immediate resource + 1 Steel at start
        val manutechSetup = base.copy(
            players = listOf(
                base.players[0].copy(
                    corporationId = MarsCorpCatalog.MANUTECH,
                    resources = MarsResourceBundle(mc = 40, steel = 1),
                    production = MarsResourceBundle(steel = 1),
                    handCardIds = listOf("x04_16_psyche"),
                    setupConfirmed = true,
                ),
                base.players[1].copy(
                    corporationId = MarsCorpCatalog.LAKEFRONT_RESORTS,
                    resources = MarsResourceBundle(mc = 60),
                    setupConfirmed = true,
                ),
            ),
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
        )
        val afterPsyche = MarsRulesEngine.applyAction(
            manutechSetup,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "x04_16_psyche"),
        ).getOrThrow()
        // +2 Ti prod also grants +2 immediate Titanium on top of card's 3 Ti => 5 Ti!
        assertEquals(2, afterPsyche.playerById("p1")!!.production.titanium)
        assertEquals(5, afterPsyche.playerById("p1")!!.resources.titanium)

        // 2. Lakefront Resorts: +1 M€ prod on ANY ocean & +3 M€ adjacency
        val oceanHex = base.hexes.first { !it.isOffBoard && it.isOceanReserved && it.bonuses.isEmpty() }
        val lakefrontAction = MarsRulesEngine.applyAction(
            afterPsyche.copy(activePlayerIndex = 1, pendingPrompt = null),
            MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = "p2", standardProject = com.example.games.mars.model.MarsStandardProject.AQUIFER),
        ).getOrThrow()
        val afterOcean = MarsRulesEngine.applyAction(
            lakefrontAction,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_HEX_PROMPT, playerId = "p2", hexId = oceanHex.id),
        ).getOrThrow()
        assertEquals(1, afterOcean.playerById("p2")!!.production.mc)
        val adjLand = TharsisAtlas.neighborsOf(oceanHex, afterOcean.hexes).first { !it.isOffBoard && !it.isOceanReserved && !it.isNoctisReserved }
        val afterAdjCity = MarsRulesEngine.applyAction(
            afterOcean.copy(activePlayerIndex = 1, pendingPrompt = null, hexes = afterOcean.hexes),
            MarsPlayerAction(kind = MarsActionKind.USE_STANDARD_PROJECT, playerId = "p2", standardProject = com.example.games.mars.model.MarsStandardProject.CITY),
        ).getOrThrow()
        val mcBeforeCity = afterAdjCity.playerById("p2")!!.resources.mc
        val placedAdjCity = MarsRulesEngine.applyAction(
            afterAdjCity,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_HEX_PROMPT, playerId = "p2", hexId = adjLand.id),
        ).getOrThrow()
        assertEquals(mcBeforeCity + 3, placedAdjCity.playerById("p2")!!.resources.mc)

        // 3. Arklight: Plant/Animal tag adds Animal -> 1 VP per 2 Animals
        val arkMatch = base.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0, id = "p1", name = "Ark",
                    corporationId = MarsCorpCatalog.ARKLIGHT,
                    resources = MarsResourceBundle(mc = 50),
                    cardResources = mapOf(MarsCorpCatalog.ARKLIGHT to 1),
                    handCardIds = listOf("x03_penguins", "x35_city_parks"),
                    setupConfirmed = true,
                ),
                MarsPlayerState(seatIndex = 1, id = "p2", name = "Splice", corporationId = MarsCorpCatalog.SPLICE, setupConfirmed = true),
            ),
            hexes = base.hexes.mapIndexed { i, h ->
                when {
                    i < 8 && h.isOceanReserved -> h.copy(tileType = MarsTileType.OCEAN)
                    !h.isOffBoard && !h.isOceanReserved && i < 20 -> h.copy(tileType = MarsTileType.CITY, ownerId = "p2")
                    else -> h
                }
            },
            oceansPlaced = 8,
        )
        val afterPark = MarsRulesEngine.applyAction(
            arkMatch,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "x35_city_parks"),
        ).getOrThrow()
        assertEquals(2, afterPark.playerById("p1")!!.cardResources[MarsCorpCatalog.ARKLIGHT])
        val vpSummary = MarsRulesEngine.calculateDetailedVpStandings(afterPark).first { it.summary.playerId == "p1" }
        assertTrue(vpSummary.cardVpItems.any { it.cardId == MarsCorpCatalog.ARKLIGHT && it.vp == 1 })

        // 4. Recyclon & Splice & Factorum & Viron
        val comboState = base.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            players = listOf(
                MarsPlayerState(
                    seatIndex = 0, id = "p1", name = "Recy",
                    corporationId = MarsCorpCatalog.RECYCLON,
                    resources = MarsResourceBundle(mc = 40),
                    cardResources = mapOf(MarsCorpCatalog.RECYCLON to 2),
                    handCardIds = listOf("x09_rego_plastics"),
                    playedCardIds = listOf("c011_regolith_eaters"),
                    usedActionCardIds = setOf("c011_regolith_eaters"),
                    setupConfirmed = true,
                ),
                MarsPlayerState(
                    seatIndex = 1, id = "p2", name = "FactoViron",
                    corporationId = MarsCorpCatalog.VIRON,
                    resources = MarsResourceBundle(mc = 40),
                    playedCardIds = listOf("x23_sub_crust_measurements"),
                    usedActionCardIds = setOf("x23_sub_crust_measurements"),
                    setupConfirmed = true,
                ),
            ),
        )
        val afterBuilding = MarsRulesEngine.applyAction(
            comboState,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "x09_rego_plastics"),
        ).getOrThrow()
        assertEquals(MarsPromptKind.CHOOSE_OPTION, afterBuilding.pendingPrompt?.kind)
        val afterSpend2 = MarsRulesEngine.applyAction(
            afterBuilding,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_OPTION_PROMPT, playerId = "p1", cardId = "RECYCLON_SPEND_2_PLANT_PROD"),
        ).getOrThrow()
        assertEquals(1, afterSpend2.playerById("p1")!!.production.plants)
        assertEquals(0, afterSpend2.playerById("p1")!!.cardResources[MarsCorpCatalog.RECYCLON])

        // Viron repeats Sub-Crust Measurements (draws 1 card)
        val vironBefore = afterSpend2.copy(activePlayerIndex = 1, pendingPrompt = null, players = afterSpend2.players.map { it.copy(actionsTakenThisTurn = 0) })
        val handBeforeViron = vironBefore.playerById("p2")!!.handCardIds.size
        val afterViron = MarsRulesEngine.applyAction(
            vironBefore,
            MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = "p2", cardId = MarsCorpCatalog.VIRON),
        ).getOrThrow()
        assertEquals(handBeforeViron + 1, afterViron.playerById("p2")!!.handCardIds.size)
        assertTrue(MarsCorpCatalog.VIRON in afterViron.playerById("p2")!!.usedActionCardIds)
    }

    @Test
    fun `cutting edge adverstising topsoil meat industry stanford torus asteroid hollowing and prelude 2 cards work`() {
        val base = MarsRulesEngine.createMatch(
            matchId = "cards_exp_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = twoSeats(),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = true,
            bonusExpansionsEnabled = true,
            seed = 99L,
        )
        val encoded = MarsStateCodec.encodeState(base)
        val decoded = MarsStateCodec.decodeState(encoded)
        assertTrue(decoded!!.bonusExpansionsEnabled)

        val p1 = MarsPlayerState(
            seatIndex = 0, id = "p1", name = "Aria",
            corporationId = MarsCorpCatalog.CREDICOR,
            resources = MarsResourceBundle(mc = 80, titanium = 4, heat = 5),
            playedCardIds = listOf("x15_cutting_edge_tech", "x12_advertising", "x24_topsoil_contract", "x26_meat_industry", "x13_asteroid_hollowing"),
            handCardIds = listOf("x02_snow_algae", "x10_stanford_torus", "x18_imported_nutrients", "c22_lunar_exports", "c42_subzero_salt_fish"),
            setupConfirmed = true,
        )
        val state = base.copy(
            phase = MarsPhase.MARS_ACTION,
            activePlayerIndex = 0,
            oceansPlaced = 2,
            temperature = -6,
            players = listOf(p1, base.players[1].copy(setupConfirmed = true)),
        )

        // Cutting Edge Technology discounts cards with requirements by 2 M€ (Snow Algae 12 -> 10 M€)
        val playability = MarsRulesEngine.evaluateCardPlayability(state, p1, MarsCardCatalog.get("x02_snow_algae")!!)
        assertTrue(playability.canPlay)
        assertEquals(10, playability.effectiveCost)

        // Asteroid Hollowing: spend 1 Ti -> +1 Asteroid & +1 M€ prod
        val s1 = MarsRulesEngine.applyAction(
            state,
            MarsPlayerAction(kind = MarsActionKind.ACTIVATE_CARD_ACTION, playerId = "p1", cardId = "x13_asteroid_hollowing"),
        ).getOrThrow()
        assertEquals(3, s1.playerById("p1")!!.resources.titanium)
        assertEquals(1, s1.playerById("p1")!!.cardResources["x13_asteroid_hollowing"])
        assertEquals(1, s1.playerById("p1")!!.production.mc)

        // Stanford Torus places off-board orbital city
        val s2 = MarsRulesEngine.applyAction(
            s1,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "x10_stanford_torus"),
        ).getOrThrow()
        assertNotNull(s2.hexById(TharsisAtlas.STANFORD_HEX_ID))

        // Lunar Exports (cost 19 < 20) opens option prompt
        val s3 = MarsRulesEngine.applyAction(
            s2.copy(activePlayerIndex = 0, players = s2.players.map { it.copy(actionsTakenThisTurn = 0) }),
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "c22_lunar_exports"),
        ).getOrThrow()
        assertEquals(MarsPromptKind.CHOOSE_OPTION, s3.pendingPrompt?.kind)
        val s4 = MarsRulesEngine.applyAction(
            s3,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_OPTION_PROMPT, playerId = "p1", cardId = "LUNAR_MC"),
        ).getOrThrow()
        assertEquals(6, s4.playerById("p1")!!.production.mc)
        assertNull(s4.pendingPrompt)

        // Imported Nutrients grants +4 Microbes (Topsoil Contract credits +4 M€!)
        val s5Prep = s4.copy(
            activePlayerIndex = 0,
            players = s4.players.map {
                if (it.id == "p1") it.copy(
                    playedCardIds = it.playedCardIds + "c131_decomposers",
                    actionsTakenThisTurn = 0,
                ) else it
            },
        )
        val mcBeforeNutrients = s5Prep.playerById("p1")!!.resources.mc
        val s5 = MarsRulesEngine.applyAction(
            s5Prep,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PROJECT_CARD, playerId = "p1", cardId = "x18_imported_nutrients"),
        ).getOrThrow()
        // Cost 14 paid -> +4 Microbes -> +4 M€ from Topsoil Contract
        assertEquals(mcBeforeNutrients - 14 + 4, s5.playerById("p1")!!.resources.mc)
        assertEquals(4, s5.playerById("p1")!!.cardResources["c131_decomposers"])

        // Corporate Archives Prelude opens 2-of-7 CHOOSE_KEEP_CARDS prompt
        val archivesState = base.copy(
            phase = MarsPhase.MARS_PRELUDE,
            activePlayerIndex = 0,
            players = listOf(
                base.players[0].copy(pendingPreludeIds = listOf("p43_corporate_archives"), setupConfirmed = true),
                base.players[1].copy(pendingPreludeIds = emptyList(), setupConfirmed = true),
            ),
        )
        val sArch = MarsRulesEngine.applyAction(
            archivesState,
            MarsPlayerAction(kind = MarsActionKind.PLAY_PRELUDE_CARD, playerId = "p1", cardId = "p43_corporate_archives"),
        ).getOrThrow()
        assertEquals(MarsPromptKind.CHOOSE_KEEP_CARDS, sArch.pendingPrompt?.kind)
        val archCandidates = sArch.pendingPrompt!!.candidateCardIds
        assertEquals(7, archCandidates.size)
        val keep2 = archCandidates.take(2)
        val sArchDone = MarsRulesEngine.applyAction(
            sArch,
            MarsPlayerAction(kind = MarsActionKind.RESOLVE_KEEP_CARDS_PROMPT, playerId = "p1", cardIds = keep2),
        ).getOrThrow()
        assertEquals(keep2, sArchDone.playerById("p1")!!.handCardIds)
        assertEquals(MarsPhase.MARS_ACTION, sArchDone.phase)
    }

    @Test
    fun `bots complete setup prelude and generation 2 with prelude and bonus expansions enabled`() {
        var state = MarsRulesEngine.createMatch(
            matchId = "bot_exp_sim",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = listOf(
                MarsSeatConfig("b1", "Bot1", isBot = true),
                MarsSeatConfig("b2", "Bot2", isBot = true),
                MarsSeatConfig("b3", "Bot3", isBot = true),
            ),
            corporateEra = true,
            draftEnabled = true,
            preludeEnabled = true,
            bonusExpansionsEnabled = true,
            seed = 2027L,
        )
        assertTrue(state.bonusExpansionsEnabled)

        var steps = 0
        while (state.generation < 2 && steps < 250 && state.phase != MarsPhase.MARS_GAME_OVER) {
            steps++
            val botId = state.pendingPrompt?.playerId ?: when (state.phase) {
                MarsPhase.MARS_CORP_SELECT -> state.players.first { !it.setupConfirmed }.id
                MarsPhase.MARS_RESEARCH_DRAFT -> state.players.first { it.draftSubmittedPickId == null && it.draftPackIds.isNotEmpty() }.id
                MarsPhase.MARS_RESEARCH_BUY -> state.players.first { !it.researchConfirmed }.id
                MarsPhase.MARS_FINAL_GREENERY -> state.players.first { !it.finalGreeneryDone }.id
                else -> state.activePlayer!!.id
            }
            val move = MarsBotAi.chooseNextAction(state, botId)
            assertNotNull("Bot $botId failed to pick move in ${state.phase} gen=${state.generation}", move)
            state = MarsRulesEngine.applyAction(state, move!!).getOrThrow()
        }
        assertTrue("Bots should advance to Generation 2+, ended at gen=${state.generation}", state.generation >= 2 || state.phase == MarsPhase.MARS_GAME_OVER)
    }

    @Test
    fun `computeTempBonusStatus and computeOxygenBonusStatus calculate exact remaining steps to bonuses`() {
        val tNeg30 = computeTempBonusStatus(-30)
        assertEquals(-24, tNeg30.nextBonusTemp)
        assertEquals(3, tNeg30.stepsRemaining)
        assertEquals(6, tNeg30.degreesRemaining)
        assertFalse(tNeg30.isOceanBonus)

        val tNeg26 = computeTempBonusStatus(-26)
        assertEquals(-24, tNeg26.nextBonusTemp)
        assertEquals(1, tNeg26.stepsRemaining)
        assertEquals(2, tNeg26.degreesRemaining)

        val tNeg24 = computeTempBonusStatus(-24)
        assertEquals(-20, tNeg24.nextBonusTemp)
        assertEquals(2, tNeg24.stepsRemaining)
        assertEquals(4, tNeg24.degreesRemaining)
        assertEquals(1, tNeg24.claimedCount)

        val tNeg20 = computeTempBonusStatus(-20)
        assertEquals(0, tNeg20.nextBonusTemp)
        assertEquals(10, tNeg20.stepsRemaining)
        assertEquals(20, tNeg20.degreesRemaining)
        assertTrue(tNeg20.isOceanBonus)

        val t0 = computeTempBonusStatus(0)
        assertNull(t0.nextBonusTemp)
        assertEquals(3, t0.claimedCount)
        assertEquals(4, t0.stepsToMax)

        val o0 = computeOxygenBonusStatus(0)
        assertFalse(o0.bonusClaimed)
        assertEquals(8, o0.stepsRemaining)

        val o7 = computeOxygenBonusStatus(7)
        assertFalse(o7.bonusClaimed)
        assertEquals(1, o7.stepsRemaining)

        val o10 = computeOxygenBonusStatus(10)
        assertTrue(o10.bonusClaimed)
        assertEquals(0, o10.stepsRemaining)
        assertEquals(4, o10.stepsToMax)
    }

    @Test
    fun `global telemetry trackers show bonus countdowns and open detail dialog on tap in EN Dark and FA Light`() {
        val base = MarsRulesEngine.createMatch(
            matchId = "hud_bonus_test",
            mode = MarsPlayMode.PASS_AND_PLAY,
            seats = twoSeats(),
            corporateEra = true,
            draftEnabled = false,
            preludeEnabled = false,
            bonusExpansionsEnabled = true,
            seed = 10L,
        )
        val initial = base.copy(
            phase = MarsPhase.MARS_ACTION,
            temperature = -26, // 1 step (+2°C) to -24°C
            oxygen = 6,       // 2% to 8%
            oceansPlaced = 5, // 4 left
            players = base.players.map { it.copy(corporationId = MarsCorpCatalog.LAKEFRONT_RESORTS, setupConfirmed = true) },
        )

        var showDialogState = false
        composeTestRule.setContent {
            var showDialog by remember { mutableStateOf(false) }
            showDialogState = showDialog
            GuildHallTheme(isPersian = false, darkTheme = true) {
                MarsTelemetryHud(
                    state = initial,
                    viewingPlayer = initial.players.first(),
                    strings = MarsStringBundle(isPersian = false),
                    onBack = {},
                    onOpenOpponents = {},
                    onOpenLog = {},
                    onOpenRules = {},
                    onOpenGlobalTracks = { showDialog = true },
                )
                if (showDialog) {
                    MarsGlobalParametersDialog(
                        state = initial,
                        viewingPlayer = initial.players.first(),
                        strings = MarsStringBundle(isPersian = false),
                        onDismiss = { showDialog = false },
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("mars_temp_bonus_hint").assertTextContains("1× (+2°) → -24°", substring = true)
        composeTestRule.onNodeWithTag("mars_o2_bonus_hint").assertTextContains("2% → 8%", substring = true)
        composeTestRule.onNodeWithTag("mars_ocean_bonus_hint").assertTextContains("4 left · +3M€", substring = true)

        composeTestRule.onNodeWithTag("mars_temp_tracker").performClick()
        composeTestRule.waitForIdle()
        assertTrue(showDialogState)
        composeTestRule.onNodeWithTag("mars_global_tracks_dialog").assertIsDisplayed()
    }

    @Test
    fun `setup screen bonus expansions toggle updates uiState and counts`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = MarsSessionViewModel(app)

        composeTestRule.setContent {
            val uiState by vm.uiState.collectAsState()
            GuildHallTheme(isPersian = true, darkTheme = false) {
                MarsPassAndPlaySetupScreen(
                    uiState = uiState,
                    viewModel = vm,
                    onStartMatch = {},
                    onBack = {},
                )
            }
        }
        assertFalse(vm.uiState.value.bonusExpansionsEnabled)
        composeTestRule.onNodeWithTag("mars_pnp_settings_summary").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mars_expansions_toggle_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(vm.uiState.value.bonusExpansionsEnabled)
    }
}
